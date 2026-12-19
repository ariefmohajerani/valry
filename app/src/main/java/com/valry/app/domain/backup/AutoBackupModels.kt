package com.valry.app.domain.backup

import java.net.URLDecoder

enum class AutoBackupFrequency(
    val code: String,
    val intervalMillis: Long,
) {
    DAILY("daily", 24L * 60L * 60L * 1000L),
    WEEKLY("weekly", 7L * 24L * 60L * 60L * 1000L),
    ;

    companion object {
        fun fromCode(raw: String?): AutoBackupFrequency {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: DAILY
        }
    }
}

data class AutoBackupSettings(
    val enabled: Boolean = false,
    val frequency: AutoBackupFrequency = AutoBackupFrequency.DAILY,
    val folderUriString: String = "",
    val folderDisplayName: String = "",
    val lastBackupAtMillis: Long = 0L,
    val lastBackupStatus: String = "",
    val lastBackupError: String = "",
) {
    val hasFolder: Boolean
        get() = folderUriString.isNotBlank()
}

data class AutoBackupRotationPlan(
    val staleTempFilesToDelete: List<String>,
    val deletePrevBeforeRotate: Boolean,
    val renameLatestToPrev: Boolean,
    val tempFileName: String = AutoBackupPolicy.TEMP_BACKUP_FILENAME,
    val latestFileName: String = AutoBackupPolicy.LATEST_BACKUP_FILENAME,
    val prevFileName: String = AutoBackupPolicy.PREV_BACKUP_FILENAME,
)

object AutoBackupPolicy {
    const val LATEST_BACKUP_FILENAME = "valry-backup-latest.json"
    const val PREV_BACKUP_FILENAME = "valry-backup-prev.json"
    const val TEMP_BACKUP_FILENAME = "valry-backup-writing.tmp"
    const val MAX_RETAINED_BACKUPS = 2

    fun isBackupDue(
        settings: AutoBackupSettings,
        nowMillis: Long,
    ): Boolean {
        if (!settings.enabled || !settings.hasFolder) return false
        if (settings.lastBackupAtMillis <= 0L) return true
        return (nowMillis - settings.lastBackupAtMillis) >= settings.frequency.intervalMillis
    }

    fun buildRotationPlan(existingFileNames: Set<String>): AutoBackupRotationPlan {
        val staleTemps = existingFileNames
            .filter { it == TEMP_BACKUP_FILENAME }
            .sorted()
        val hasLatest = LATEST_BACKUP_FILENAME in existingFileNames
        val hasPrev = PREV_BACKUP_FILENAME in existingFileNames
        return AutoBackupRotationPlan(
            staleTempFilesToDelete = staleTemps,
            deletePrevBeforeRotate = hasLatest && hasPrev,
            renameLatestToPrev = hasLatest,
        )
    }

    fun formatFolderDisplayName(treeUriString: String): String {
        if (treeUriString.isBlank()) return ""
        val decoded = runCatching {
            URLDecoder.decode(treeUriString, Charsets.UTF_8.name())
        }.getOrDefault(treeUriString)
        val afterTree = decoded.substringAfter("/tree/", decoded)
        val withoutPrimary = afterTree.substringAfter("primary:", afterTree)
        val cleaned = withoutPrimary.substringAfter(':', withoutPrimary).trim('/')
        return cleaned.ifBlank { afterTree }
    }
}
