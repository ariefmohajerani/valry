package com.valry.app

import com.valry.app.data.local.entity.BudgetEntity
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.data.local.entity.SavingGoalEntity
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity
import com.valry.app.domain.backup.BackupBudget
import com.valry.app.domain.backup.BackupCategory
import com.valry.app.domain.backup.BackupPlannedBill
import com.valry.app.domain.backup.BackupSavingGoal
import com.valry.app.domain.backup.BackupTransaction
import com.valry.app.domain.backup.BackupWallet
import com.valry.app.domain.backup.ValryBackupPayload
import com.valry.app.domain.backup.ValryBackupRestorePlanner
import com.valry.app.domain.backup.ValryJsonBackupCodec
import com.valry.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonBackupTest {

    private fun samplePayload(): ValryBackupPayload = ValryBackupPayload(
        appVersion = "1.9.5",
        exportedAtMillis = 1_766_100_000_000L,
        categories = listOf(
            BackupCategory(
                id = 1L,
                name = "Makan & Minum",
                type = "EXPENSE",
                iconKey = "restaurant",
                colorKey = "coral",
                isDefault = true,
                isArchived = false,
                sortOrder = 1,
            ),
            BackupCategory(
                id = 2L,
                name = "Gaji",
                type = "INCOME",
                iconKey = "payments",
                colorKey = "emerald",
                isDefault = true,
                isArchived = false,
                sortOrder = 2,
            ),
        ),
        wallets = listOf(
            BackupWallet(
                id = 1L,
                name = "Tunai",
                iconKey = "wallet",
                colorKey = "indigo",
                initialBalance = 250_000L,
                isArchived = false,
                sortOrder = 1,
            ),
        ),
        transactions = listOf(
            BackupTransaction(
                id = 10L,
                amount = 25_000L,
                type = "EXPENSE",
                categoryId = 1L,
                walletId = 1L,
                note = "Kopi susu",
                epochDay = 20_440L,
                createdAtMillis = 1_766_090_000_000L,
            ),
        ),
        budgets = listOf(
            BackupBudget(
                id = 5L,
                yearMonth = "2026-12",
                categoryId = 1L,
                limitAmount = 1_500_000L,
            ),
        ),
        plannedBills = listOf(
            BackupPlannedBill(
                id = 7L,
                title = "Internet",
                amount = 350_000L,
                categoryId = 1L,
                dueEpochDay = 20_450L,
                isPaid = true,
                paidTransactionId = 10L,
            ),
        ),
        savingGoals = listOf(
            BackupSavingGoal(
                id = 9L,
                title = "Dana Darurat",
                targetAmount = 10_000_000L,
                currentAmount = 2_000_000L,
                iconKey = "savings",
                colorKey = "emerald",
                targetEpochDay = 20_800L,
                createdAtMillis = 1_765_000_000_000L,
            ),
        ),
    )

    @Test
    fun encodeAndDecodeRoundTripPreservesAllTablesAndSummary() {
        val original = samplePayload()
        val raw = ValryJsonBackupCodec.encode(original)
        val decoded = ValryJsonBackupCodec.decodeAndValidate(raw).getOrThrow()

        assertEquals(original, decoded)
        val summary = ValryJsonBackupCodec.summarize(decoded)
        assertEquals(2, summary.categoriesCount)
        assertEquals(1, summary.walletsCount)
        assertEquals(1, summary.transactionsCount)
        assertEquals(1, summary.budgetsCount)
        assertEquals(1, summary.billsCount)
        assertEquals(1, summary.goalsCount)
        assertEquals(7, summary.totalRecords)
    }

    @Test
    fun decodeRejectsCorruptFormatVersionAndBrokenReferences() {
        assertTrue(ValryJsonBackupCodec.decodeAndValidate("").isFailure)
        assertTrue(ValryJsonBackupCodec.decodeAndValidate("{bad json").isFailure)
        assertTrue(
            ValryJsonBackupCodec.decodeAndValidate("""{"format":"other","schemaVersion":1}""").isFailure,
        )
        assertTrue(
            ValryJsonBackupCodec.decodeAndValidate(
                ValryJsonBackupCodec.encode(samplePayload().copy(schemaVersion = 99)),
            ).isFailure,
        )
        assertTrue(
            ValryJsonBackupCodec.decodeAndValidate(
                ValryJsonBackupCodec.encode(
                    samplePayload().copy(
                        transactions = listOf(
                            BackupTransaction(1L, 1000L, "EXPENSE", 999L, 1L, "", 20_440L, 1L),
                        ),
                    ),
                ),
            ).isFailure,
        )
        assertTrue(
            ValryJsonBackupCodec.decodeAndValidate(
                ValryJsonBackupCodec.encode(
                    samplePayload().copy(
                        wallets = listOf(
                            BackupWallet(1L, "Tunai", "wallet", "indigo", -500L),
                        ),
                    ),
                ),
            ).isFailure,
        )
        assertTrue(
            ValryJsonBackupCodec.decodeAndValidate(
                ValryJsonBackupCodec.encode(
                    samplePayload().copy(
                        transactions = listOf(
                            BackupTransaction(1L, 1000L, "EXPENSE", 1L, 777L, "", 20_440L, 1L),
                        ),
                    ),
                ),
            ).isFailure,
        )
    }

    @Test
    fun mergePlanDeduplicatesCategoriesAndWalletsAndAvoidsTxIdCollision() {
        val existingCat = CategoryEntity(
            id = 100L,
            name = "makan & minum",
            type = TransactionType.EXPENSE,
            iconKey = "restaurant",
            colorKey = "coral",
            isDefault = true,
            isArchived = true,
            sortOrder = 1,
        )
        val existingWallet = WalletEntity(
            id = 200L,
            name = "tunai",
            iconKey = "wallet",
            colorKey = "indigo",
            initialBalance = 100_000L,
            isArchived = false,
            sortOrder = 1,
        )
        val collidingTx = TransactionEntity(
            id = 10L,
            amount = 50_000L,
            type = TransactionType.EXPENSE,
            categoryId = 100L,
            walletId = 200L,
            note = "Existing tx",
            epochDay = 20_439L,
            createdAtMillis = 1_760_000_000_000L,
        )
        val existingBudget = BudgetEntity(
            id = 300L,
            yearMonth = "2026-12",
            categoryId = 100L,
            limitAmount = 1_000_000L,
        )

        var seq = 1_000_000_100L
        val plan = ValryBackupRestorePlanner.buildMergePlan(
            payload = samplePayload(),
            existingCategories = listOf(existingCat),
            existingWallets = listOf(existingWallet),
            existingTransactions = listOf(collidingTx),
            existingBudgets = listOf(existingBudget),
            existingBills = emptyList(),
            existingGoals = emptyList(),
            allocateId = { seq++ },
        )

        // Matching archived category should be unarchived without duplicating; new income category inserted.
        val unarchived = plan.categoriesToUpsert.first { it.id == 100L }
        assertEquals(false, unarchived.isArchived)
        assertTrue(plan.categoriesToUpsert.any { it.name == "Gaji" })
        // Existing wallet matched by name -> no duplicate wallet created.
        assertTrue(plan.walletsToUpsert.isEmpty())
        // Colliding transaction gets a fresh ID while keeping remapped categoryId & walletId.
        val importedTx = plan.transactionsToUpsert.single()
        assertTrue(importedTx.id != 10L)
        assertEquals(100L, importedTx.categoryId)
        assertEquals(200L, importedTx.walletId)
        // Existing budget updated in place for matching (yearMonth, remappedCategoryId).
        val mergedBudget = plan.budgetsToUpsert.single()
        assertEquals(300L, mergedBudget.id)
        assertEquals(1_500_000L, mergedBudget.limitAmount)
        // Paid bill remaps both categoryId and paidTransactionId to the newly allocated tx ID.
        val mergedBill = plan.billsToUpsert.single()
        assertEquals(100L, mergedBill.categoryId)
        assertEquals(importedTx.id, mergedBill.paidTransactionId)
        // Merge never deletes existing records.
        assertTrue(plan.deletedTransactionIds.isEmpty())
        assertTrue(plan.deletedWalletIds.isEmpty())
        assertTrue(plan.deletedCategoryIds.isEmpty())
    }

    @Test
    fun replacePlanTracksDeletedIdsAndDropsDanglingPaidTransactionRef() {
        val payload = samplePayload().copy(
            plannedBills = listOf(
                BackupPlannedBill(
                    id = 7L,
                    title = "Internet",
                    amount = 350_000L,
                    categoryId = 1L,
                    dueEpochDay = 20_450L,
                    isPaid = true,
                    paidTransactionId = 999_999L,
                ),
            ),
        )
        val plan = ValryBackupRestorePlanner.buildReplacePlan(
            payload = payload,
            existingCategories = listOf(
                CategoryEntity(50L, "Old", TransactionType.EXPENSE, "tag", "indigo"),
            ),
            existingWallets = listOf(
                WalletEntity(60L, "Old Wallet", "wallet", "indigo", 0L),
            ),
            existingTransactions = listOf(
                TransactionEntity(70L, 10_000L, TransactionType.EXPENSE, 50L, 60L, "", 20_400L, 1L),
            ),
            existingBudgets = listOf(BudgetEntity(80L, "2026-11", null, 500_000L)),
            existingBills = listOf(PlannedBillEntity(90L, "Old Bill", 10_000L, 50L, 20_400L)),
            existingGoals = listOf(SavingGoalEntity(95L, "Old Goal", 100_000L, 0L, "flag", "indigo", null, 1L)),
        )

        assertEquals(listOf(50L), plan.deletedCategoryIds)
        assertEquals(listOf(60L), plan.deletedWalletIds)
        assertEquals(listOf(70L), plan.deletedTransactionIds)
        assertEquals(listOf(80L), plan.deletedBudgetIds)
        assertEquals(listOf(90L), plan.deletedBillIds)
        assertEquals(listOf(95L), plan.deletedGoalIds)
        assertNull(plan.billsToUpsert.single().paidTransactionId)
    }
}
