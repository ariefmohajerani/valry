package com.valry.app.core.util

import com.valry.app.core.i18n.ValryLanguage
import java.time.LocalTime

object GreetingHelper {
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
}
