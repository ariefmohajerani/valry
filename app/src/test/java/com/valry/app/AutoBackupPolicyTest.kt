package com.valry.app

import com.valry.app.domain.backup.AutoBackupFrequency
import com.valry.app.domain.backup.AutoBackupPolicy
import com.valry.app.domain.backup.AutoBackupSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupPolicyTest {

    @Test
    fun frequencyFromCodeFallsBackToDaily() {
        assertEquals(AutoBackupFrequency.DAILY, AutoBackupFrequency.fromCode("daily"))
        assertEquals(AutoBackupFrequency.WEEKLY, AutoBackupFrequency.fromCode("WEEKLY"))
        assertEquals(AutoBackupFrequency.DAILY, AutoBackupFrequency.fromCode("unknown"))
        assertEquals(AutoBackupFrequency.DAILY, AutoBackupFrequency.fromCode(null))
    }

    @Test
    fun isBackupDueRespectsEnabledFolderAndInterval() {
        val baseTime = 1_766_100_000_000L
        assertFalse(AutoBackupPolicy.isBackupDue(AutoBackupSettings(), baseTime))
        assertFalse(
            AutoBackupPolicy.isBackupDue(
                AutoBackupSettings(enabled = true, folderUriString = ""),
                baseTime,
            ),
        )
        assertTrue(
            AutoBackupPolicy.isBackupDue(
                AutoBackupSettings(enabled = true, folderUriString = "content://tree/1", lastBackupAtMillis = 0L),
                baseTime,
            ),
        )
        assertFalse(
            AutoBackupPolicy.isBackupDue(
                AutoBackupSettings(
                    enabled = true,
                    frequency = AutoBackupFrequency.DAILY,
                    folderUriString = "content://tree/1",
                    lastBackupAtMillis = baseTime - 3_600_000L,
                ),
                baseTime,
            ),
        )
        assertTrue(
            AutoBackupPolicy.isBackupDue(
                AutoBackupSettings(
                    enabled = true,
                    frequency = AutoBackupFrequency.DAILY,
                    folderUriString = "content://tree/1",
                    lastBackupAtMillis = baseTime - AutoBackupFrequency.DAILY.intervalMillis,
                ),
                baseTime,
            ),
        )
        assertFalse(
            AutoBackupPolicy.isBackupDue(
                AutoBackupSettings(
                    enabled = true,
                    frequency = AutoBackupFrequency.WEEKLY,
                    folderUriString = "content://tree/1",
                    lastBackupAtMillis = baseTime - AutoBackupFrequency.DAILY.intervalMillis * 3,
                ),
                baseTime,
            ),
        )
        assertTrue(
            AutoBackupPolicy.isBackupDue(
                AutoBackupSettings(
                    enabled = true,
                    frequency = AutoBackupFrequency.WEEKLY,
                    folderUriString = "content://tree/1",
                    lastBackupAtMillis = baseTime - AutoBackupFrequency.WEEKLY.intervalMillis,
                ),
                baseTime,
            ),
        )
    }

    @Test
    fun buildRotationPlanHandlesFirstSecondAndSubsequentRuns() {
        val firstRun = AutoBackupPolicy.buildRotationPlan(emptySet())
        assertTrue(firstRun.staleTempFilesToDelete.isEmpty())
        assertFalse(firstRun.deletePrevBeforeRotate)
        assertFalse(firstRun.renameLatestToPrev)

        val secondRun = AutoBackupPolicy.buildRotationPlan(
            setOf(AutoBackupPolicy.LATEST_BACKUP_FILENAME),
        )
        assertFalse(secondRun.deletePrevBeforeRotate)
        assertTrue(secondRun.renameLatestToPrev)

        val thirdRun = AutoBackupPolicy.buildRotationPlan(
            setOf(
                AutoBackupPolicy.LATEST_BACKUP_FILENAME,
                AutoBackupPolicy.PREV_BACKUP_FILENAME,
                AutoBackupPolicy.TEMP_BACKUP_FILENAME,
            ),
        )
        assertEquals(listOf(AutoBackupPolicy.TEMP_BACKUP_FILENAME), thirdRun.staleTempFilesToDelete)
        assertTrue(thirdRun.deletePrevBeforeRotate)
        assertTrue(thirdRun.renameLatestToPrev)
    }

    @Test
    fun formatFolderDisplayNameDecodesSafTreeUri() {
        val uri = "content://com.android.externalstorage.documents/tree/primary%3ADocuments%2FValry%20Backup"
        assertEquals("Documents/Valry Backup", AutoBackupPolicy.formatFolderDisplayName(uri))
        assertEquals("", AutoBackupPolicy.formatFolderDisplayName(""))
    }
}
