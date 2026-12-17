package com.valry.app.domain.update

import androidx.compose.runtime.Immutable
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val apkFileName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val sha256Hex: String?,
    val htmlUrl: String,
)

object AppVersionHelper {

    fun normalizeVersion(versionOrTag: String): String {
        return versionOrTag.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
            .trim()
    }

    fun parseNumericSegments(versionOrTag: String): List<Int> {
        val core = normalizeVersion(versionOrTag)
        if (core.isBlank()) return listOf(0)
        return core.split(".").map { part ->
            val digits = part.takeWhile { it.isDigit() }
            digits.toIntOrNull() ?: 0
        }
    }

    fun isRemoteNewer(
        currentVersion: String,
        remoteVersionOrTag: String,
    ): Boolean {
        val current = parseNumericSegments(currentVersion)
        val remote = parseNumericSegments(remoteVersionOrTag)
        val maxLen = maxOf(current.size, remote.size)
        for (i in 0 until maxLen) {
            val c = current.getOrElse(i) { 0 }
            val r = remote.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    fun cleanReleaseNotes(rawBody: String): String {
        val normalized = rawBody.replace("\r\n", "\n")
        val withoutInstallGuide = normalized
            .substringBefore("### Direct APK Installation")
            .substringBefore("### Direct APK")
            .trim()

        val lines = withoutInstallGuide.lines()
        val cleanedLines = mutableListOf<String>()
        var previousBlank = false

        lines.forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trim()
            if (index == 0 && trimmed.startsWith("## ")) {
                return@forEachIndexed
            }
            if (trimmed.isEmpty()) {
                if (cleanedLines.isNotEmpty() && !previousBlank) {
                    cleanedLines += ""
                    previousBlank = true
                }
                return@forEachIndexed
            }
            previousBlank = false

            val sanitized = trimmed
                .replace('\u2014', '-')
                .replace('\u2013', '-')
                .replace("**", "")
                .replace("`", "")

            val formatted = when {
                sanitized.startsWith("### ") -> sanitized.removePrefix("### ").trim()
                sanitized.startsWith("## ") -> sanitized.removePrefix("## ").trim()
                sanitized.startsWith("- ") -> "• ${sanitized.removePrefix("- ").trim()}"
                sanitized.startsWith("* ") -> "• ${sanitized.removePrefix("* ").trim()}"
                else -> sanitized
            }
            if (formatted.isNotEmpty()) {
                cleanedLines += formatted
            }
        }

        return cleanedLines.joinToString("\n").trim()
    }

    fun formatFileSize(bytes: Long): String {
        val idLocale = Locale.forLanguageTag("id-ID")
        return when {
            bytes <= 0L -> "APK"
            bytes < 1_000L -> "$bytes B"
            bytes < 1_000_000L -> "${(bytes / 1_000.0).roundToInt()} KB"
            else -> String.format(idLocale, "%.1f MB", bytes / 1_000_000.0)
        }
    }
}
