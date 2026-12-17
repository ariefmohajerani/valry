package com.valry.app.core.util

import java.time.LocalTime

object GreetingHelper {
    fun greetingForHour(hour: Int): String {
        val normalized = ((hour % 24) + 24) % 24
        return when (normalized) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..17 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }

    fun greetingWithName(
        displayName: String,
        time: LocalTime = LocalTime.now(),
    ): String {
        val base = greetingForHour(time.hour)
        val trimmed = displayName.trim()
        return if (trimmed.isEmpty()) base else "$base, $trimmed"
    }

    fun avatarInitial(displayName: String): String? {
        val trimmed = displayName.trim()
        return trimmed.firstOrNull()?.uppercaseChar()?.toString()
    }
}
