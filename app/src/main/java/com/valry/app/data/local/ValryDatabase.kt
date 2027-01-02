package com.valry.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.valry.app.data.local.dao.CategoryDao
import com.valry.app.data.local.dao.DetectedDraftDao
import com.valry.app.data.local.dao.PendingSyncDao
import com.valry.app.data.local.dao.PlanningDao
import com.valry.app.data.local.dao.TransactionDao
import com.valry.app.data.local.dao.WalletDao
import com.valry.app.data.local.entity.BudgetEntity
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.DetectedDraftEntity
import com.valry.app.data.local.entity.PendingSyncEntity
import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.data.local.entity.SavingGoalEntity
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity

@Database(
    entities = [
        CategoryEntity::class,
        WalletEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        PlannedBillEntity::class,
        SavingGoalEntity::class,
        PendingSyncEntity::class,
        DetectedDraftEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class ValryDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun walletDao(): WalletDao
    abstract fun transactionDao(): TransactionDao
    abstract fun planningDao(): PlanningDao
    abstract fun pendingSyncDao(): PendingSyncDao
    abstract fun detectedDraftDao(): DetectedDraftDao
}

object ValryMigrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `wallets` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `iconKey` TEXT NOT NULL,
                    `colorKey` TEXT NOT NULL,
                    `initialBalance` INTEGER NOT NULL,
                    `isArchived` INTEGER NOT NULL DEFAULT 0,
                    `sortOrder` INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO `wallets` (`id`, `name`, `iconKey`, `colorKey`, `initialBalance`, `isArchived`, `sortOrder`)
                VALUES (1, 'Tunai', 'wallet', 'indigo', 0, 0, 1)
                """.trimIndent(),
            )

            // Rebuild transactions so walletId FK + index match Room's v2 schema without losing rows.
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transactions_new` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `amount` INTEGER NOT NULL,
                    `type` TEXT NOT NULL,
                    `categoryId` INTEGER NOT NULL,
                    `walletId` INTEGER,
                    `note` TEXT NOT NULL,
                    `epochDay` INTEGER NOT NULL,
                    `createdAtMillis` INTEGER NOT NULL,
                    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`walletId`) REFERENCES `wallets`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO `transactions_new` (`id`, `amount`, `type`, `categoryId`, `walletId`, `note`, `epochDay`, `createdAtMillis`)
                SELECT `id`, `amount`, `type`, `categoryId`, 1, `note`, `epochDay`, `createdAtMillis` FROM `transactions`
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE `transactions`")
            db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_epochDay` ON `transactions` (`epochDay`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_walletId` ON `transactions` (`walletId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `budgets` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `yearMonth` TEXT NOT NULL,
                    `categoryId` INTEGER,
                    `limitAmount` INTEGER NOT NULL,
                    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_yearMonth` ON `budgets` (`yearMonth`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_categoryId` ON `budgets` (`categoryId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `planned_bills` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `amount` INTEGER NOT NULL,
                    `categoryId` INTEGER NOT NULL,
                    `dueEpochDay` INTEGER NOT NULL,
                    `isPaid` INTEGER NOT NULL DEFAULT 0,
                    `paidTransactionId` INTEGER,
                    FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_bills_categoryId` ON `planned_bills` (`categoryId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_bills_dueEpochDay` ON `planned_bills` (`dueEpochDay`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `saving_goals` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `title` TEXT NOT NULL,
                    `targetAmount` INTEGER NOT NULL,
                    `currentAmount` INTEGER NOT NULL,
                    `iconKey` TEXT NOT NULL,
                    `colorKey` TEXT NOT NULL,
                    `targetEpochDay` INTEGER,
                    `createdAtMillis` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `pending_sync_ops` (
                    `entityType` TEXT NOT NULL,
                    `entityId` INTEGER NOT NULL,
                    `action` TEXT NOT NULL,
                    `updatedAtMillis` INTEGER NOT NULL,
                    PRIMARY KEY(`entityType`, `entityId`)
                )
                """.trimIndent(),
            )
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `detected_transaction_drafts` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `fingerprint` TEXT NOT NULL,
                    `sourceAppKey` TEXT NOT NULL,
                    `sourceAppName` TEXT NOT NULL,
                    `sourcePackage` TEXT NOT NULL,
                    `amount` INTEGER NOT NULL,
                    `type` TEXT NOT NULL,
                    `merchantOrTitle` TEXT NOT NULL,
                    `suggestedNote` TEXT NOT NULL,
                    `suggestedCategoryId` INTEGER,
                    `suggestedWalletId` INTEGER,
                    `detectedAtMillis` INTEGER NOT NULL,
                    `epochDay` INTEGER NOT NULL,
                    `status` TEXT NOT NULL,
                    `isSimulation` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_detected_transaction_drafts_status` ON `detected_transaction_drafts` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_detected_transaction_drafts_detectedAtMillis` ON `detected_transaction_drafts` (`detectedAtMillis`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_detected_transaction_drafts_fingerprint` ON `detected_transaction_drafts` (`fingerprint`)")
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `planned_bills` ADD COLUMN `recurrence` TEXT NOT NULL DEFAULT 'ONCE'")
            db.execSQL("ALTER TABLE `planned_bills` ADD COLUMN `reminderDaysBefore` INTEGER NOT NULL DEFAULT -1")
        }
    }
}
