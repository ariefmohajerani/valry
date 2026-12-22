package com.valry.app

import com.valry.app.data.local.DefaultCategories
import com.valry.app.data.local.DefaultWallets
import com.valry.app.data.local.entity.BudgetEntity
import com.valry.app.data.local.entity.CategoryEntity
import com.valry.app.data.local.entity.PlannedBillEntity
import com.valry.app.data.local.entity.SavingGoalEntity
import com.valry.app.data.local.entity.SyncAction
import com.valry.app.data.local.entity.SyncEntityType
import com.valry.app.data.local.entity.TransactionEntity
import com.valry.app.data.local.entity.WalletEntity
import com.valry.app.data.remote.GuestCloudMergePlanner
import com.valry.app.data.repository.AuthStage
import com.valry.app.data.repository.AuthenticatedUserProfile
import com.valry.app.data.repository.shouldOfferSampleDataForStage
import com.valry.app.data.repository.shouldShowGuestOnboarding
import com.valry.app.data.repository.shouldSkipGoogleOnboardingAfterGuestUpgrade
import com.valry.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuestModeMigrationTest {

    @Test
    fun summarizeLocalData_returnsEmptyWhenOnlyUnmodifiedSeedsExist() {
        val summary = GuestCloudMergePlanner.summarizeLocalData(
            categories = DefaultCategories.initialSeeds,
            wallets = DefaultWallets.initialSeeds,
            transactions = emptyList(),
            budgets = emptyList(),
            bills = emptyList(),
            goals = emptyList(),
        )

        assertFalse(summary.hasAnyUserData)
        assertEquals(0, summary.transactionCount)
        assertEquals(0, summary.customOrModifiedWalletCount)
        assertEquals(0, summary.customOrModifiedCategoryCount)
        assertEquals(0, summary.planningItemCount)
    }

    @Test
    fun summarizeLocalData_detectsModifiedSeedWalletCustomItemsAndPlanning() {
        val modifiedSeedCash = DefaultWallets.initialSeeds.first().copy(initialBalance = 250_000L)
        val customWallet = WalletEntity(
            id = 1_766_000_001_000L,
            name = "Tabungan Liburan",
            iconKey = "wallet",
            colorKey = "cobalt",
            initialBalance = 500_000L,
            sortOrder = 4,
        )
        val customCategory = CategoryEntity(
            id = 1_766_000_002_000L,
            name = "Hobi Musik",
            type = TransactionType.EXPENSE,
            iconKey = "movie",
            colorKey = "plum",
            isDefault = false,
            sortOrder = 13,
        )
        val tx = TransactionEntity(
            id = 1_766_000_003_000L,
            amount = 45_000L,
            type = TransactionType.EXPENSE,
            categoryId = 1L,
            walletId = modifiedSeedCash.id,
            note = "Makan siang",
            epochDay = 20_441L,
            createdAtMillis = 1_766_000_003_000L,
        )
        val budget = BudgetEntity(id = 1_766_000_004_000L, yearMonth = "2026-12", categoryId = null, limitAmount = 3_000_000L)
        val bill = PlannedBillEntity(
            id = 1_766_000_005_000L,
            title = "WiFi",
            amount = 350_000L,
            categoryId = 5L,
            dueEpochDay = 20_445L,
        )
        val goal = SavingGoalEntity(
            id = 1_766_000_006_000L,
            title = "Laptop",
            targetAmount = 12_000_000L,
            currentAmount = 1_000_000L,
            iconKey = "flag",
            colorKey = "indigo",
            createdAtMillis = 1_766_000_006_000L,
        )

        val summary = GuestCloudMergePlanner.summarizeLocalData(
            categories = DefaultCategories.initialSeeds + customCategory,
            wallets = listOf(modifiedSeedCash, DefaultWallets.initialSeeds[1], DefaultWallets.initialSeeds[2], customWallet),
            transactions = listOf(tx),
            budgets = listOf(budget),
            bills = listOf(bill),
            goals = listOf(goal),
        )

        assertTrue(summary.hasAnyUserData)
        assertEquals(1, summary.transactionCount)
        assertEquals(2, summary.customOrModifiedWalletCount)
        assertEquals(1, summary.customOrModifiedCategoryCount)
        assertEquals(3, summary.planningItemCount)
    }

    @Test
    fun resolveUpgradedDisplayName_preservesCustomGuestNameOrFallsBackToCloudAndGoogle() {
        assertEquals(
            "Arief",
            GuestCloudMergePlanner.resolveUpgradedDisplayName(
                currentLocalDisplayName = "  ",
                cloudDisplayName = "Arief",
                googleDefaultNickname = "Mohajerani",
            ),
        )
        assertEquals(
            "Budi",
            GuestCloudMergePlanner.resolveUpgradedDisplayName(
                currentLocalDisplayName = "Budi",
                cloudDisplayName = null,
                googleDefaultNickname = "Arief",
            ),
        )
        assertEquals(
            "Arief",
            GuestCloudMergePlanner.resolveUpgradedDisplayName(
                currentLocalDisplayName = "Tamu Valry",
                cloudDisplayName = "",
                googleDefaultNickname = "Arief",
            ),
        )
        assertEquals(
            "Arief",
            GuestCloudMergePlanner.resolveUpgradedDisplayName(
                currentLocalDisplayName = "Guest",
                cloudDisplayName = null,
                googleDefaultNickname = "Arief",
            ),
        )
    }

    @Test
    fun buildGuestToExistingCloudMergePlan_mergesSeedWalletsAdditivelyAndDeduplicatesBudgets() {
        val localCash = DefaultWallets.initialSeeds[0].copy(initialBalance = 300_000L)
        val localBankUntouched = DefaultWallets.initialSeeds[1]
        val localEWalletUsedInTx = DefaultWallets.initialSeeds[2]
        val localCustomWallet = WalletEntity(
            id = 1_766_100_000_001L,
            name = "Dompet Tamu",
            iconKey = "wallet",
            colorKey = "jade",
            initialBalance = 150_000L,
            sortOrder = 4,
        )

        val remoteCash = DefaultWallets.initialSeeds[0].copy(initialBalance = 1_000_000L)
        val remoteBank = DefaultWallets.initialSeeds[1].copy(name = "BCA Utama", initialBalance = 5_000_000L)
        val remoteArchivedEWallet = DefaultWallets.initialSeeds[2].copy(isArchived = true)

        val guestCustomCat = CategoryEntity(
            id = 1_766_100_000_002L,
            name = "Langganan",
            type = TransactionType.EXPENSE,
            iconKey = "receipt",
            colorKey = "coral",
            sortOrder = 13,
        )

        val guestTx = TransactionEntity(
            id = 1_766_100_000_003L,
            amount = 50_000L,
            type = TransactionType.EXPENSE,
            categoryId = guestCustomCat.id,
            walletId = localEWalletUsedInTx.id,
            note = "Musik",
            epochDay = 20_441L,
            createdAtMillis = 1_766_100_000_003L,
        )
        val cloudTx = TransactionEntity(
            id = 1_765_900_000_001L,
            amount = 20_000L,
            type = TransactionType.EXPENSE,
            categoryId = 1L,
            walletId = 1L,
            note = "Kopi Cloud",
            epochDay = 20_440L,
            createdAtMillis = 1_765_900_000_001L,
        )

        val guestDuplicateBudget = BudgetEntity(
            id = 1_766_100_000_004L,
            yearMonth = "2026-12",
            categoryId = null,
            limitAmount = 2_000_000L,
        )
        val guestUniqueBudget = BudgetEntity(
            id = 1_766_100_000_005L,
            yearMonth = "2026-12",
            categoryId = guestCustomCat.id,
            limitAmount = 400_000L,
        )
        val cloudOverallBudget = BudgetEntity(
            id = 1_765_900_000_002L,
            yearMonth = "2026-12",
            categoryId = null,
            limitAmount = 4_500_000L,
        )

        val now = 1_766_200_000_000L
        val plan = GuestCloudMergePlanner.buildGuestToExistingCloudMergePlan(
            localCategories = DefaultCategories.initialSeeds + guestCustomCat,
            localWallets = listOf(localCash, localBankUntouched, localEWalletUsedInTx, localCustomWallet),
            localTransactions = listOf(guestTx),
            localBudgets = listOf(guestDuplicateBudget, guestUniqueBudget),
            localBills = emptyList(),
            localGoals = emptyList(),
            remoteCategories = DefaultCategories.initialSeeds,
            remoteWallets = listOf(remoteCash, remoteBank, remoteArchivedEWallet),
            remoteTransactions = listOf(cloudTx),
            remoteBudgets = listOf(cloudOverallBudget),
            remoteBills = emptyList(),
            remoteGoals = emptyList(),
            nowMillis = now,
        )

        // Modified seed cash wallet merges balances additively (1_000_000 + 300_000) and queues upsert
        val mergedCashLocal = plan.walletsToUpsertLocally.first { it.id == 1L }
        assertEquals(1_300_000L, mergedCashLocal.initialBalance)
        assertTrue(plan.outboxOps.any { it.entityType == SyncEntityType.WALLET && it.entityId == 1L && it.action == SyncAction.UPSERT })

        // Untouched guest Bank keeps Cloud's custom name & balance (5_000_000) without clobbering Cloud
        val keptBank = plan.walletsToUpsertLocally.first { it.id == 2L }
        assertEquals("BCA Utama", keptBank.name)
        assertEquals(5_000_000L, keptBank.initialBalance)
        assertFalse(plan.outboxOps.any { it.entityType == SyncEntityType.WALLET && it.entityId == 2L })

        // Archived remote E-Wallet unarchives automatically because a Guest transaction points to it
        val unarchivedEWallet = plan.walletsToUpsertLocally.first { it.id == 3L }
        assertFalse(unarchivedEWallet.isArchived)
        assertTrue(plan.outboxOps.any { it.entityType == SyncEntityType.WALLET && it.entityId == 3L })

        // Custom wallet, category, and guest transaction queue for Cloud upload, while Cloud tx pulls locally
        assertTrue(plan.outboxOps.any { it.entityType == SyncEntityType.WALLET && it.entityId == localCustomWallet.id })
        assertTrue(plan.outboxOps.any { it.entityType == SyncEntityType.CATEGORY && it.entityId == guestCustomCat.id })
        assertTrue(plan.outboxOps.any { it.entityType == SyncEntityType.TRANSACTION && it.entityId == guestTx.id })
        assertEquals(listOf(cloudTx), plan.transactionsToUpsertLocally)

        // Duplicate monthly overall budget keeps Cloud budget and marks local Guest duplicate ID for removal
        assertEquals(listOf(guestDuplicateBudget.id), plan.obsoleteLocalBudgetIdsToDelete)
        assertEquals(listOf(cloudOverallBudget), plan.budgetsToUpsertLocally)
        assertTrue(plan.outboxOps.any { it.entityType == SyncEntityType.BUDGET && it.entityId == guestUniqueBudget.id })
    }

    @Test
    fun shouldOfferSampleDataForStage_returnsTrueOnlyForPureLocalGuest() {
        val googleProfile = AuthenticatedUserProfile(
            uid = "uid-123",
            email = "user@gmail.com",
            displayName = "Arief",
            googleDefaultNickname = "Arief",
            photoUrl = "",
            onboardingCompleted = true,
        )

        assertTrue(
            shouldOfferSampleDataForStage(
                AuthStage.Authenticated(profile = null, isLocalOfflineGuest = true),
            ),
        )
        assertFalse(
            shouldOfferSampleDataForStage(
                AuthStage.Authenticated(profile = googleProfile, isLocalOfflineGuest = false),
            ),
        )
        assertFalse(
            shouldOfferSampleDataForStage(
                AuthStage.Authenticated(profile = googleProfile, isLocalOfflineGuest = true),
            ),
        )
        assertFalse(
            shouldOfferSampleDataForStage(
                AuthStage.Authenticated(profile = null, isLocalOfflineGuest = false),
            ),
        )
        assertFalse(
            shouldOfferSampleDataForStage(
                AuthStage.Onboarding(profile = googleProfile),
            ),
        )
        assertFalse(
            shouldOfferSampleDataForStage(
                AuthStage.Onboarding(profile = null, isLocalOfflineGuest = true),
            ),
        )
        assertFalse(
            shouldOfferSampleDataForStage(
                AuthStage.Unauthenticated(canContinueLocalOffline = true),
            ),
        )
    }

    @Test
    fun guestOnboardingDecision_showsOnlyOnceOnCleanInstallAndPreventsDuplicateAfterUpgrade() {
        assertTrue(
            shouldShowGuestOnboarding(
                guestOnboardingCompleted = false,
                hasExistingLocalData = false,
            ),
        )
        assertFalse(
            shouldShowGuestOnboarding(
                guestOnboardingCompleted = true,
                hasExistingLocalData = false,
            ),
        )
        assertFalse(
            shouldShowGuestOnboarding(
                guestOnboardingCompleted = false,
                hasExistingLocalData = true,
            ),
        )
        assertFalse(
            shouldShowGuestOnboarding(
                guestOnboardingCompleted = true,
                hasExistingLocalData = true,
            ),
        )

        assertFalse(
            shouldSkipGoogleOnboardingAfterGuestUpgrade(
                wasInGuestMode = false,
                carryOverLocal = false,
                guestOnboardingCompleted = false,
            ),
        )
        assertTrue(
            shouldSkipGoogleOnboardingAfterGuestUpgrade(
                wasInGuestMode = true,
                carryOverLocal = true,
                guestOnboardingCompleted = false,
            ),
        )
        assertTrue(
            shouldSkipGoogleOnboardingAfterGuestUpgrade(
                wasInGuestMode = true,
                carryOverLocal = false,
                guestOnboardingCompleted = true,
            ),
        )
        assertFalse(
            shouldSkipGoogleOnboardingAfterGuestUpgrade(
                wasInGuestMode = true,
                carryOverLocal = false,
                guestOnboardingCompleted = false,
            ),
        )
    }
}
