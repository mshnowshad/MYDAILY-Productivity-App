package com.example.core.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {

    const val DEFAULT_ACCOUNT_ID = "account_main"
    const val LEGACY_PERSON_ID = "person_legacy"

    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Upgrade transactions table in place without losing any existing rows
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `accountId` TEXT NOT NULL DEFAULT '$DEFAULT_ACCOUNT_ID'")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `personId` TEXT")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `relatedDueId` TEXT")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `relatedSettlementId` TEXT")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_personId` ON `transactions` (`personId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_relatedDueId` ON `transactions` (`relatedDueId`)")

            // 2. Create accounts, persons, categories, receivables, payables, settlements tables
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `accounts` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `openingBalancePaisa` INTEGER NOT NULL,
                    `currencyCode` TEXT NOT NULL,
                    `isDefault` INTEGER NOT NULL,
                    `isArchived` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `persons` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `phoneOrNote` TEXT NOT NULL,
                    `isArchived` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `categories` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `iconKey` TEXT NOT NULL,
                    `isDefault` INTEGER NOT NULL,
                    `isArchived` INTEGER NOT NULL,
                    `sortOrder` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_categories_type_isArchived` ON `categories` (`type`, `isArchived`)"
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `receivables` (
                    `id` TEXT NOT NULL,
                    `originTransactionId` TEXT NOT NULL,
                    `personId` TEXT NOT NULL,
                    `accountId` TEXT NOT NULL,
                    `originalAmountPaisa` INTEGER NOT NULL,
                    `totalCollectedPaisa` INTEGER NOT NULL,
                    `remainingDuePaisa` INTEGER NOT NULL,
                    `status` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `createdDateMillis` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_receivables_originTransactionId` ON `receivables` (`originTransactionId`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_receivables_personId` ON `receivables` (`personId`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_receivables_status` ON `receivables` (`status`)"
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `payables` (
                    `id` TEXT NOT NULL,
                    `originTransactionId` TEXT NOT NULL,
                    `personId` TEXT NOT NULL,
                    `accountId` TEXT NOT NULL,
                    `originalAmountPaisa` INTEGER NOT NULL,
                    `totalRepaidPaisa` INTEGER NOT NULL,
                    `remainingDuePaisa` INTEGER NOT NULL,
                    `status` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `createdDateMillis` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_payables_originTransactionId` ON `payables` (`originTransactionId`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_payables_personId` ON `payables` (`personId`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_payables_status` ON `payables` (`status`)"
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `settlements` (
                    `id` TEXT NOT NULL,
                    `dueRecordId` TEXT NOT NULL,
                    `settlementType` TEXT NOT NULL,
                    `transactionId` TEXT NOT NULL,
                    `amountPaisa` INTEGER NOT NULL,
                    `settlementDateMillis` INTEGER NOT NULL,
                    `accountId` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_settlements_dueRecordId` ON `settlements` (`dueRecordId`)"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_settlements_transactionId` ON `settlements` (`transactionId`)"
            )

            // 3. Seed default account and the exact 12 default categories (idempotent)
            seedDefaultsSql(db)

            // 4. Preserve existing custom categories from v1 transactions
            val now = System.currentTimeMillis()
            db.execSQL(
                """
                INSERT OR IGNORE INTO `categories` (
                    `id`, `name`, `type`, `iconKey`, `isDefault`, `isArchived`, `sortOrder`, `createdAt`, `updatedAt`
                )
                SELECT DISTINCT
                    `categoryKey`,
                    COALESCE(NULLIF(TRIM(`customCategoryName`), ''), `categoryKey`),
                    UPPER(`type`),
                    CASE WHEN UPPER(`type`) = 'INCOME' THEN 'payments' ELSE 'category' END,
                    0,
                    0,
                    100,
                    $now,
                    $now
                FROM `transactions`
                WHERE LOWER(`categoryKey`) != 'due'
                  AND `categoryKey` NOT IN (
                    'tutoring', 'freelance', 'salary', 'business', 'gift', 'other_income',
                    'education', 'food', 'transport', 'shopping', 'bills', 'other_expense', 'health'
                  )
                  AND TRIM(`categoryKey`) != ''
                """.trimIndent()
            )

            // 5. Migrate legacy INCOME + categoryKey='due' rows safely into BORROW + PayableEntity
            db.execSQL(
                """
                INSERT OR IGNORE INTO `persons` (`id`, `name`, `phoneOrNote`, `isArchived`, `createdAt`, `updatedAt`)
                SELECT '$LEGACY_PERSON_ID', 'Personal Contact', '', 0, $now, $now
                WHERE EXISTS (
                    SELECT 1 FROM `transactions`
                    WHERE UPPER(`type`) = 'INCOME' AND LOWER(`categoryKey`) = 'due'
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT OR IGNORE INTO `payables` (
                    `id`, `originTransactionId`, `personId`, `accountId`,
                    `originalAmountPaisa`, `totalRepaidPaisa`, `remainingDuePaisa`,
                    `status`, `note`, `createdDateMillis`, `createdAt`, `updatedAt`
                )
                SELECT
                    'payable_' || `id`,
                    `id`,
                    '$LEGACY_PERSON_ID',
                    '$DEFAULT_ACCOUNT_ID',
                    `amountPaisa`,
                    0,
                    `amountPaisa`,
                    'UNSETTLED',
                    `note`,
                    `transactionDateMillis`,
                    `createdAt`,
                    `updatedAt`
                FROM `transactions`
                WHERE UPPER(`type`) = 'INCOME' AND LOWER(`categoryKey`) = 'due'
                """.trimIndent()
            )
            db.execSQL(
                """
                UPDATE `transactions`
                SET `type` = 'BORROW',
                    `categoryKey` = '',
                    `personId` = '$LEGACY_PERSON_ID',
                    `relatedDueId` = 'payable_' || `id`
                WHERE UPPER(`type`) = 'INCOME' AND LOWER(`categoryKey`) = 'due'
                """.trimIndent()
            )
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tasks` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `dueDateMillis` INTEGER NOT NULL,
                    `priority` TEXT,
                    `isCompleted` INTEGER NOT NULL,
                    `completedAtMillis` INTEGER,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_tasks_isCompleted_dueDateMillis` ON `tasks` (`isCompleted`, `dueDateMillis`)"
            )
        }
    }

    val MIGRATION_3_5 = object : Migration(3, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Schema matches v3 tables; preserve all existing records untouched.
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Clean up temporary bokeya_records table from prior v4 preview without touching any existing user records.
            db.execSQL("DROP TABLE IF EXISTS `bokeya_records`")
        }
    }

    fun seedDefaultsSql(db: SupportSQLiteDatabase, now: Long = System.currentTimeMillis()) {
        db.execSQL(
            """
            INSERT OR IGNORE INTO `accounts` (
                `id`, `name`, `openingBalancePaisa`, `currencyCode`, `isDefault`, `isArchived`, `createdAt`, `updatedAt`
            ) VALUES (
                '$DEFAULT_ACCOUNT_ID', 'Main Account', 0, 'BDT', 1, 0, $now, $now
            )
            """.trimIndent()
        )

        val defaultCategories = listOf(
            // 6 Default Income Categories
            Triple("tutoring", "Tutoring", "school"),
            Triple("freelance", "Freelancing", "work"),
            Triple("salary", "Job / Salary", "account_balance"),
            Triple("business", "Business", "storefront"),
            Triple("gift", "Gift", "card_giftcard"),
            Triple("other_income", "Others", "payments")
        )
        defaultCategories.forEachIndexed { index, (id, name, iconKey) ->
            db.execSQL(
                """
                INSERT OR IGNORE INTO `categories` (
                    `id`, `name`, `type`, `iconKey`, `isDefault`, `isArchived`, `sortOrder`, `createdAt`, `updatedAt`
                ) VALUES (
                    '$id', '$name', 'INCOME', '$iconKey', 1, 0, $index, $now, $now
                )
                """.trimIndent()
            )
        }

        val defaultExpenseCategories = listOf(
            // 6 Default Expense Categories
            Triple("education", "Education", "school"),
            Triple("food", "Food", "restaurant"),
            Triple("transport", "Transport", "directions_bus"),
            Triple("shopping", "Shopping", "shopping_bag"),
            Triple("bills", "Bills & Utilities", "receipt_long"),
            Triple("other_expense", "Others", "category")
        )
        defaultExpenseCategories.forEachIndexed { index, (id, name, iconKey) ->
            db.execSQL(
                """
                INSERT OR IGNORE INTO `categories` (
                    `id`, `name`, `type`, `iconKey`, `isDefault`, `isArchived`, `sortOrder`, `createdAt`, `updatedAt`
                ) VALUES (
                    '$id', '$name', 'EXPENSE', '$iconKey', 1, 0, $index, $now, $now
                )
                """.trimIndent()
            )
        }
    }
}
