package com.valry.app.core.util

import com.valry.app.core.i18n.ValryLanguage
import java.time.LocalTime
import java.util.Locale

object GreetingHelper {
    private val honorificTokens = setOf("mr", "mrs", "ms", "dr", "ir", "prof", "hj", "h", "m", "muh")

    fun greetingForHour(
        hour: Int,
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): String {
        val normalized = ((hour % 24) + 24) % 24
        return when (language) {
            ValryLanguage.INDONESIAN -> when (normalized) {
                in 4..10 -> "Selamat pagi"
                in 11..14 -> "Selamat siang"
                in 15..17 -> "Selamat sore"
                else -> "Selamat malam"
            }
            ValryLanguage.ENGLISH -> when (normalized) {
                in 4..11 -> "Good morning"
                in 12..17 -> "Good afternoon"
                else -> "Good evening"
            }
        }
    }

    fun greetingWithName(
        displayName: String,
        time: LocalTime = LocalTime.now(),
        language: ValryLanguage = ValryLanguage.INDONESIAN,
    ): String {
        val base = greetingForHour(time.hour, language)
        val trimmed = displayName.trim()
        return if (trimmed.isEmpty()) base else "$base, $trimmed"
    }

    fun avatarInitial(displayName: String): String? {
        val trimmed = displayName.trim()
        return trimmed.firstOrNull()?.uppercaseChar()?.toString()
    }

    fun isValidGmailAddress(email: String?): Boolean {
        val normalized = email?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalized.isEmpty()) return false
        return normalized.endsWith("@gmail.com") || normalized.endsWith("@googlemail.com")
    }

    fun extractDefaultNickname(
        googleDisplayName: String?,
        email: String?,
    ): String {
        val words = googleDisplayName
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.filter { it.isNotBlank() }
            .orEmpty()

        if (words.isNotEmpty()) {
            val firstClean = words.first().trim('.', ',', '-')
            val picked = if (
                words.size > 1 &&
                (words.first().endsWith(".") || firstClean.length <= 2 || firstClean.lowercase(Locale.ROOT) in honorificTokens)
            ) {
                words[1].trim('.', ',', '-')
            } else {
                firstClean
            }
            if (picked.isNotBlank()) {
                return picked.take(40)
            }
        }

        val localPart = email?.trim()?.substringBefore('@').orEmpty()
        val firstToken = localPart
            .split(Regex("[._-]+"))
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
            .let { raw ->
                val withoutTrailingDigits = raw.replace(Regex("\\d+$"), "")
                if (withoutTrailingDigits.length >= 3) withoutTrailingDigits else raw
            }

        return firstToken
            .lowercase(Locale.ROOT)
            .replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
            }
            .take(40)
    }
}
