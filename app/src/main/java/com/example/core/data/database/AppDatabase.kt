package com.example.core.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.data.models.AccountEntity
import com.example.core.data.models.CategoryEntity
import com.example.core.data.models.PayableEntity
import com.example.core.data.models.PersonEntity
import com.example.core.data.models.ReceivableEntity
import com.example.core.data.models.SettlementEntity
import com.example.core.data.models.TransactionEntity
import com.example.screens.tools.tasbih.data.TasbihDao
import com.example.screens.tools.tasbih.data.TasbihEntity
import com.example.screens.tools.tasbih.data.TasbihPresetSeed
import com.example.screens.tools.tasbih.data.TasbihSessionDao
import com.example.screens.tools.tasbih.data.TasbihSessionEntity
import com.example.screens.tools.task_manager.data.TaskDao
import com.example.screens.tools.task_manager.data.TaskEntity

@Database(
    entities = [
        TransactionEntity::class,
        AccountEntity::class,
        PersonEntity::class,
        CategoryEntity::class,
        ReceivableEntity::class,
        PayableEntity::class,
        SettlementEntity::class,
        TaskEntity::class,
        TasbihEntity::class,
        TasbihSessionEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun accountDao(): AccountDao
    abstract fun personDao(): PersonDao
    abstract fun categoryDao(): CategoryDao
    abstract fun receivableDao(): ReceivableDao
    abstract fun payableDao(): PayableDao
    abstract fun settlementDao(): SettlementDao
    abstract fun taskDao(): TaskDao
    abstract fun tasbihDao(): TasbihDao
    abstract fun tasbihSessionDao(): TasbihSessionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mydaily_offline.db"
                )
                    .addMigrations(
                        DatabaseMigrations.MIGRATION_1_2,
                        DatabaseMigrations.MIGRATION_2_3,
                        DatabaseMigrations.MIGRATION_3_5,
                        DatabaseMigrations.MIGRATION_4_5,
                        DatabaseMigrations.MIGRATION_5_6,
                        DatabaseMigrations.MIGRATION_6_7
                    )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            DatabaseMigrations.seedDefaultsSql(db)
                            DatabaseMigrations.ensureTasbihTriggersSql(db)
                            TasbihPresetSeed.seedSql(db)
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            DatabaseMigrations.seedDefaultsSql(db)
                            DatabaseMigrations.ensureTasbihTriggersSql(db)
                            TasbihPresetSeed.seedSql(db)
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
