package com.example.core.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.screens.tools.tasbih.data.TasbihPresetSeed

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

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Existing tables and user data remain completely untouched.
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tasbih_items` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `arabicText` TEXT,
                    `pronunciation` TEXT,
                    `translation` TEXT,
                    `description` TEXT,
                    `targetCount` INTEGER,
                    `isCustom` INTEGER NOT NULL,
                    `isFavorite` INTEGER NOT NULL,
                    `isPreset` INTEGER NOT NULL,
                    `defaultName` TEXT,
                    `defaultArabicText` TEXT,
                    `defaultPronunciation` TEXT,
                    `defaultTranslation` TEXT,
                    `defaultDescription` TEXT,
                    `defaultTargetCount` INTEGER,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasbih_items_isPreset` ON `tasbih_items` (`isPreset`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasbih_items_isFavorite` ON `tasbih_items` (`isFavorite`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasbih_items_name` ON `tasbih_items` (`name`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tasbih_sessions` (
                    `id` TEXT NOT NULL,
                    `tasbihId` TEXT,
                    `tasbihNameSnapshot` TEXT NOT NULL,
                    `arabicTextSnapshot` TEXT,
                    `selectedTarget` INTEGER NOT NULL,
                    `currentCount` INTEGER NOT NULL,
                    `sessionDate` TEXT NOT NULL,
                    `startedAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `completedAt` INTEGER,
                    `status` TEXT NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`tasbihId`) REFERENCES `tasbih_items`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasbih_sessions_tasbihId` ON `tasbih_sessions` (`tasbihId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasbih_sessions_sessionDate` ON `tasbih_sessions` (`sessionDate`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasbih_sessions_status` ON `tasbih_sessions` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasbih_sessions_tasbihId_status` ON `tasbih_sessions` (`tasbihId`, `status`)")

            ensureTasbihTriggersSql(db)
            TasbihPresetSeed.seedSql(db)
        }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `tasbih_items` ADD COLUMN `lastUsedAt` INTEGER DEFAULT NULL")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasbih_items_lastUsedAt` ON `tasbih_items` (`lastUsedAt`)")
            // Backfill existing rows from their latest session activity without touching session rows.
            db.execSQL(
                """
                UPDATE `tasbih_items`
                SET `lastUsedAt` = (
                    SELECT MAX(`updatedAt`)
                    FROM `tasbih_sessions`
                    WHERE `tasbih_sessions`.`tasbihId` = `tasbih_items`.`id`
                )
                """.trimIndent()
            )
        }
    }

    /**
     * Database-level triggers enforcing at most ONE ACTIVE session per non-null `tasbihId`.
     * Triggers are used instead of a partial unique index because Room's TableInfo validator
     * does not model SQLite partial index WHERE clauses.
     */
    fun ensureTasbihTriggersSql(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS `trg_tasbih_sessions_one_active_insert`
            BEFORE INSERT ON `tasbih_sessions`
            WHEN NEW.`status` = 'ACTIVE' AND NEW.`tasbihId` IS NOT NULL
            BEGIN
                SELECT RAISE(ABORT, 'Tasbih already has an ACTIVE session')
                WHERE EXISTS (
                    SELECT 1 FROM `tasbih_sessions`
                    WHERE `tasbihId` = NEW.`tasbihId` AND `status` = 'ACTIVE'
                );
            END
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS `trg_tasbih_sessions_one_active_update`
            BEFORE UPDATE ON `tasbih_sessions`
            WHEN NEW.`status` = 'ACTIVE' AND NEW.`tasbihId` IS NOT NULL
            BEGIN
                SELECT RAISE(ABORT, 'Tasbih already has an ACTIVE session')
                WHERE EXISTS (
                    SELECT 1 FROM `tasbih_sessions`
                    WHERE `tasbihId` = NEW.`tasbihId`
                      AND `status` = 'ACTIVE'
                      AND `id` != NEW.`id`
                );
            END
            """.trimIndent()
        )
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
