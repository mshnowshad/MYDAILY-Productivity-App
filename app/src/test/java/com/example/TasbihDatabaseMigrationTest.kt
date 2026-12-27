package com.example

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.database.AppDatabase
import com.example.core.data.database.DatabaseMigrations
import com.example.screens.tools.tasbih.data.TasbihPresetSeed
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric migration & SQLite constraint test code for AppDatabase v5 -> v6.
 *
 * Verifies:
 * 1. MIGRATION_5_6 upgrades an existing v5 database cleanly and passes Room schema validation.
 * 2. Existing v5 transactions and tasks data remain untouched.
 * 3. All 8 presets are seeded idempotently with no duplicates.
 * 4. Deleting a custom Tasbih keeps past session rows with tasbihId = NULL (ON DELETE SET NULL).
 * 5. SQLite triggers abort inserting/updating a second ACTIVE session for the same Tasbih.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Keep pinned to 36; Robolectric 4.16.1 does not support API 37
class TasbihDatabaseMigrationTest {

    @Test
    fun migration5To6_keepsExistingData_seedsPresets_andEnforcesConstraints() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "tasbih_migration_test.db"
        context.deleteDatabase(dbName)

        // 1. Create a v5 database with existing financial and task records
        val v5Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createV5Schema(db)
                        db.execSQL(
                            """
                            INSERT INTO `accounts` (
                                `id`, `name`, `openingBalancePaisa`, `currencyCode`,
                                `isDefault`, `isArchived`, `createdAt`, `updatedAt`
                            ) VALUES (
                                'acc_keep_1', 'Savings', 100000, 'BDT',
                                0, 0, 1765000000000, 1765000000000
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `persons` (
                                `id`, `name`, `phoneOrNote`, `isArchived`, `createdAt`, `updatedAt`
                            ) VALUES (
                                'person_keep_1', 'Rahim', 'Friend', 0, 1765000000000, 1765000000000
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `categories` (
                                `id`, `name`, `type`, `iconKey`, `isDefault`, `isArchived`, `sortOrder`, `createdAt`, `updatedAt`
                            ) VALUES (
                                'cat_keep_1', 'Books', 'EXPENSE', 'book', 0, 0, 50, 1765000000000, 1765000000000
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `transactions` (
                                `id`, `type`, `amountPaisa`, `currencyCode`, `categoryKey`,
                                `customCategoryName`, `note`, `transactionDateMillis`,
                                `createdAt`, `updatedAt`, `accountId`, `personId`,
                                `relatedDueId`, `relatedSettlementId`
                            ) VALUES (
                                'tx_keep_1', 'EXPENSE', 5000, 'BDT', 'food',
                                NULL, 'Lunch before migration', 1765000000000,
                                1765000000000, 1765000000000, 'account_main', NULL,
                                NULL, NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `receivables` (
                                `id`, `originTransactionId`, `personId`, `accountId`,
                                `originalAmountPaisa`, `totalCollectedPaisa`, `remainingDuePaisa`,
                                `status`, `note`, `createdDateMillis`, `createdAt`, `updatedAt`
                            ) VALUES (
                                'rec_keep_1', 'tx_lend_1', 'person_keep_1', 'account_main',
                                20000, 5000, 15000, 'PARTIAL', 'Lent cash', 1765000000000,
                                1765000000000, 1765000000000
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `payables` (
                                `id`, `originTransactionId`, `personId`, `accountId`,
                                `originalAmountPaisa`, `totalRepaidPaisa`, `remainingDuePaisa`,
                                `status`, `note`, `createdDateMillis`, `createdAt`, `updatedAt`
                            ) VALUES (
                                'pay_keep_1', 'tx_borrow_1', 'person_keep_1', 'account_main',
                                15000, 0, 15000, 'UNSETTLED', 'Borrowed cash', 1765000000000,
                                1765000000000, 1765000000000
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `settlements` (
                                `id`, `dueRecordId`, `settlementType`, `transactionId`,
                                `amountPaisa`, `settlementDateMillis`, `accountId`, `note`,
                                `createdAt`, `updatedAt`
                            ) VALUES (
                                'set_keep_1', 'rec_keep_1', 'RECEIVE_DUE', 'tx_set_1',
                                5000, 1765000000000, 'account_main', 'Partial return',
                                1765000000000, 1765000000000
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `tasks` (
                                `id`, `title`, `note`, `dueDateMillis`, `priority`,
                                `isCompleted`, `completedAtMillis`, `createdAt`, `updatedAt`
                            ) VALUES (
                                'task_keep_1', 'Existing Task', 'Still here', 1765000000000, 'HIGH',
                                0, NULL, 1765000000000, 1765000000000
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v5Helper.writableDatabase.close()

        // 2. Open with Room v7 + MIGRATION_5_6 + MIGRATION_6_7 (no destructive fallback)
        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(DatabaseMigrations.MIGRATION_5_6, DatabaseMigrations.MIGRATION_6_7)
            .allowMainThreadQueries()
            .build()

        try {
            // Existing v5 records survived untouched across ALL existing tables
            val oldTx = db.transactionDao().getById("tx_keep_1")
            assertNotNull(oldTx)
            assertEquals("Lunch before migration", oldTx?.note)
            assertEquals(5000L, oldTx?.amountPaisa)

            val oldAccount = db.accountDao().getById("acc_keep_1")
            assertNotNull(oldAccount)
            assertEquals("Savings", oldAccount?.name)
            assertEquals(100000L, oldAccount?.openingBalancePaisa)

            val oldPerson = db.personDao().getById("person_keep_1")
            assertNotNull(oldPerson)
            assertEquals("Rahim", oldPerson?.name)

            val oldCategory = db.categoryDao().getById("cat_keep_1")
            assertNotNull(oldCategory)
            assertEquals("Books", oldCategory?.name)

            val oldReceivable = db.receivableDao().getById("rec_keep_1")
            assertNotNull(oldReceivable)
            assertEquals(15000L, oldReceivable?.remainingDuePaisa)

            val oldPayable = db.payableDao().getById("pay_keep_1")
            assertNotNull(oldPayable)
            assertEquals(15000L, oldPayable?.remainingDuePaisa)

            val oldSettlement = db.settlementDao().getById("set_keep_1")
            assertNotNull(oldSettlement)
            assertEquals(5000L, oldSettlement?.amountPaisa)

            val oldTask = db.taskDao().getById("task_keep_1")
            assertNotNull(oldTask)
            assertEquals("Existing Task", oldTask?.title)

            // Verify columns, indexes, foreign keys, and triggers on new Tasbih tables
            val schemaDb = db.openHelper.writableDatabase
            val itemCols = querySingleColumnSet(schemaDb, "PRAGMA table_info(`tasbih_items`)", "name")
            assertTrue(itemCols.containsAll(setOf(
                "id", "name", "arabicText", "pronunciation", "translation", "description",
                "targetCount", "isCustom", "isFavorite", "isPreset",
                "defaultName", "defaultArabicText", "defaultPronunciation", "defaultTranslation",
                "defaultDescription", "defaultTargetCount", "lastUsedAt", "createdAt", "updatedAt"
            )))

            val sessionCols = querySingleColumnSet(schemaDb, "PRAGMA table_info(`tasbih_sessions`)", "name")
            assertTrue(sessionCols.containsAll(setOf(
                "id", "tasbihId", "tasbihNameSnapshot", "arabicTextSnapshot",
                "selectedTarget", "currentCount", "sessionDate",
                "startedAt", "updatedAt", "completedAt", "status"
            )))

            val itemIndexes = querySingleColumnSet(schemaDb, "PRAGMA index_list(`tasbih_items`)", "name")
            assertTrue(itemIndexes.containsAll(setOf(
                "index_tasbih_items_isPreset",
                "index_tasbih_items_isFavorite",
                "index_tasbih_items_name",
                "index_tasbih_items_lastUsedAt"
            )))

            val sessionIndexes = querySingleColumnSet(schemaDb, "PRAGMA index_list(`tasbih_sessions`)", "name")
            assertTrue(sessionIndexes.containsAll(setOf(
                "index_tasbih_sessions_tasbihId",
                "index_tasbih_sessions_sessionDate",
                "index_tasbih_sessions_status",
                "index_tasbih_sessions_tasbihId_status"
            )))

            schemaDb.query("PRAGMA foreign_key_list(`tasbih_sessions`)").use { cursor ->
                assertTrue("Expected FK on tasbih_sessions", cursor.moveToFirst())
                assertEquals("tasbih_items", cursor.getString(cursor.getColumnIndexOrThrow("table")))
                assertEquals("tasbihId", cursor.getString(cursor.getColumnIndexOrThrow("from")))
                assertEquals("id", cursor.getString(cursor.getColumnIndexOrThrow("to")))
                assertEquals("SET NULL", cursor.getString(cursor.getColumnIndexOrThrow("on_delete")))
            }

            val triggers = querySingleColumnSet(
                schemaDb,
                "SELECT name FROM sqlite_master WHERE type = 'trigger' AND tbl_name = 'tasbih_sessions'",
                "name"
            )
            assertTrue(triggers.containsAll(setOf(
                "trg_tasbih_sessions_one_active_insert",
                "trg_tasbih_sessions_one_active_update"
            )))

            // Seeded presets exist and re-seeding creates no duplicates
            val presets = db.tasbihDao().getAllSnapshot()
            assertEquals(TasbihPresetSeed.presets.size, presets.size)
            assertEquals(8, presets.size)
            TasbihPresetSeed.seedSql(schemaDb)
            assertEquals(8, db.tasbihDao().getAllSnapshot().size)

            // Trigger enforces at most ONE ACTIVE session per non-null tasbihId
            val writable = db.openHelper.writableDatabase
            writable.execSQL(
                """
                INSERT INTO `tasbih_items` (
                    `id`, `name`, `arabicText`, `pronunciation`, `translation`, `description`, `targetCount`,
                    `isCustom`, `isFavorite`, `isPreset`,
                    `defaultName`, `defaultArabicText`, `defaultPronunciation`, `defaultTranslation`,
                    `defaultDescription`, `defaultTargetCount`,
                    `createdAt`, `updatedAt`
                ) VALUES (
                    'custom_1', 'My Dhikr', 'سُبْحَانَ اللَّهِ', NULL, NULL, NULL, 33,
                    1, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, 1000, 1000
                )
                """.trimIndent()
            )
            writable.execSQL(
                """
                INSERT INTO `tasbih_sessions` (
                    `id`, `tasbihId`, `tasbihNameSnapshot`, `arabicTextSnapshot`,
                    `selectedTarget`, `currentCount`, `sessionDate`,
                    `startedAt`, `updatedAt`, `completedAt`, `status`
                ) VALUES (
                    'sess_1', 'custom_1', 'My Dhikr', 'سُبْحَانَ اللَّهِ',
                    33, 5, '2026-01-10', 1000, 1000, NULL, 'ACTIVE'
                )
                """.trimIndent()
            )

            try {
                writable.execSQL(
                    """
                    INSERT INTO `tasbih_sessions` (
                        `id`, `tasbihId`, `tasbihNameSnapshot`, `arabicTextSnapshot`,
                        `selectedTarget`, `currentCount`, `sessionDate`,
                        `startedAt`, `updatedAt`, `completedAt`, `status`
                    ) VALUES (
                        'sess_2', 'custom_1', 'My Dhikr', 'سُبْحَانَ اللَّهِ',
                        33, 0, '2026-01-10', 2000, 2000, NULL, 'ACTIVE'
                    )
                    """.trimIndent()
                )
                fail("Expected SQLite trigger to reject a second ACTIVE session for custom_1")
            } catch (_: SQLiteException) {
                // Expected
            }

            // FK ON DELETE SET NULL keeps past session history when deleting custom Tasbih
            val deletedRows = db.tasbihDao().deleteCustomById("custom_1")
            assertEquals(1, deletedRows)
            val keptSession = db.tasbihSessionDao().getById("sess_1")
            assertNotNull(keptSession)
            assertNull(keptSession?.tasbihId)
            assertEquals("My Dhikr", keptSession?.tasbihNameSnapshot)
            assertEquals(5, keptSession?.currentCount)
            assertTrue(keptSession?.arabicTextSnapshot == "سُبْحَانَ اللَّهِ")
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun migration6To7_preservesExistingData_andBackfillsLastUsedAt() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "tasbih_migration_6_7_test.db"
        context.deleteDatabase(dbName)

        // 1. Build a v6 database with existing Tasbih items and sessions (no lastUsedAt column yet).
        val v6Helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        createV5Schema(db)
                        DatabaseMigrations.MIGRATION_5_6.migrate(db)
                        db.execSQL(
                            """
                            INSERT INTO `tasbih_items` (
                                `id`, `name`, `arabicText`, `pronunciation`, `translation`, `description`, `targetCount`,
                                `isCustom`, `isFavorite`, `isPreset`,
                                `defaultName`, `defaultArabicText`, `defaultPronunciation`, `defaultTranslation`,
                                `defaultDescription`, `defaultTargetCount`,
                                `createdAt`, `updatedAt`
                            ) VALUES (
                                'custom_recent', 'Recent Wird', 'سُبْحَانَ اللَّهِ', NULL, NULL, NULL, 33,
                                1, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, 1000, 1000
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `tasbih_sessions` (
                                `id`, `tasbihId`, `tasbihNameSnapshot`, `arabicTextSnapshot`,
                                `selectedTarget`, `currentCount`, `sessionDate`,
                                `startedAt`, `updatedAt`, `completedAt`, `status`
                            ) VALUES (
                                'sess_old_1', 'preset_durood', 'Durood', NULL,
                                100, 10, '2026-12-18', 2000, 2500, NULL, 'COMPLETED'
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `tasbih_sessions` (
                                `id`, `tasbihId`, `tasbihNameSnapshot`, `arabicTextSnapshot`,
                                `selectedTarget`, `currentCount`, `sessionDate`,
                                `startedAt`, `updatedAt`, `completedAt`, `status`
                            ) VALUES (
                                'sess_recent_1', 'custom_recent', 'Recent Wird', 'سُبْحَانَ اللَّهِ',
                                33, 5, '2026-12-19', 3000, 5000, NULL, 'ACTIVE'
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO `tasbih_sessions` (
                                `id`, `tasbihId`, `tasbihNameSnapshot`, `arabicTextSnapshot`,
                                `selectedTarget`, `currentCount`, `sessionDate`,
                                `startedAt`, `updatedAt`, `completedAt`, `status`
                            ) VALUES (
                                'sess_recent_older', 'custom_recent', 'Recent Wird', 'سُبْحَانَ اللَّهِ',
                                33, 33, '2026-12-17', 1000, 1500, 1500, 'COMPLETED'
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        v6Helper.writableDatabase.close()

        // 2. Open with Room v7 + MIGRATION_6_7 (no destructive fallback).
        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(DatabaseMigrations.MIGRATION_6_7)
            .allowMainThreadQueries()
            .build()

        try {
            val recent = db.tasbihDao().getById("custom_recent")
            assertNotNull(recent)
            assertEquals("Recent Wird", recent?.name)
            assertEquals(5000L, recent?.lastUsedAt)

            val durood = db.tasbihDao().getById("preset_durood")
            assertNotNull(durood)
            assertEquals(2500L, durood?.lastUsedAt)

            val unused = db.tasbihDao().getById("preset_subhanallah")
            assertNotNull(unused)
            assertNull(unused?.lastUsedAt)

            // All old sessions remain untouched.
            assertEquals(3, db.tasbihSessionDao().getAllSnapshot().size)
            assertEquals(5, db.tasbihSessionDao().getById("sess_recent_1")?.currentCount)

            // Sorting places most recently used first, then unused items below.
            val sortedIds = db.tasbihDao().getAllSnapshot().map { it.id }
            assertEquals("custom_recent", sortedIds[0])
            assertEquals("preset_durood", sortedIds[1])
            assertTrue(sortedIds.drop(2).contains("preset_subhanallah"))
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    private fun querySingleColumnSet(
        db: SupportSQLiteDatabase,
        sql: String,
        columnName: String
    ): Set<String> {
        val result = mutableSetOf<String>()
        db.query(sql).use { cursor ->
            val idx = cursor.getColumnIndexOrThrow(columnName)
            while (cursor.moveToNext()) {
                result.add(cursor.getString(idx))
            }
        }
        return result
    }

    private fun createV5Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `transactions` (
                `id` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `amountPaisa` INTEGER NOT NULL,
                `currencyCode` TEXT NOT NULL,
                `categoryKey` TEXT NOT NULL,
                `customCategoryName` TEXT,
                `note` TEXT NOT NULL,
                `transactionDateMillis` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                `accountId` TEXT NOT NULL,
                `personId` TEXT,
                `relatedDueId` TEXT,
                `relatedSettlementId` TEXT,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_transactionDateMillis` ON `transactions` (`transactionDateMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_type` ON `transactions` (`type`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_categoryKey` ON `transactions` (`categoryKey`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_personId` ON `transactions` (`personId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_relatedDueId` ON `transactions` (`relatedDueId`)")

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
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_categories_type_isArchived` ON `categories` (`type`, `isArchived`)")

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
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_receivables_originTransactionId` ON `receivables` (`originTransactionId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_receivables_personId` ON `receivables` (`personId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_receivables_status` ON `receivables` (`status`)")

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
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_payables_originTransactionId` ON `payables` (`originTransactionId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payables_personId` ON `payables` (`personId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_payables_status` ON `payables` (`status`)")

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
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_settlements_dueRecordId` ON `settlements` (`dueRecordId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_settlements_transactionId` ON `settlements` (`transactionId`)")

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
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_isCompleted_dueDateMillis` ON `tasks` (`isCompleted`, `dueDateMillis`)")
        DatabaseMigrations.seedDefaultsSql(db)
    }
}
