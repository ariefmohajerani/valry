package com.valry.app

import com.valry.app.core.i18n.ValryLanguage
import com.valry.app.core.util.GreetingHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class GreetingHelperTest {

    @Test
    fun greetingForHourMapsIndonesianTimeBands() {
        assertEquals("Selamat pagi", GreetingHelper.greetingForHour(5))
        assertEquals("Selamat pagi", GreetingHelper.greetingForHour(10))
        assertEquals("Selamat siang", GreetingHelper.greetingForHour(11))
        assertEquals("Selamat siang", GreetingHelper.greetingForHour(14))
        assertEquals("Selamat sore", GreetingHelper.greetingForHour(15))
        assertEquals("Selamat sore", GreetingHelper.greetingForHour(17))
        assertEquals("Selamat malam", GreetingHelper.greetingForHour(18))
        assertEquals("Selamat malam", GreetingHelper.greetingForHour(23))
        assertEquals("Selamat malam", GreetingHelper.greetingForHour(2))
    }

    @Test
    fun greetingForHourMapsEnglishTimeBands() {
        assertEquals("Good morning", GreetingHelper.greetingForHour(5, ValryLanguage.ENGLISH))
        assertEquals("Good morning", GreetingHelper.greetingForHour(11, ValryLanguage.ENGLISH))
        assertEquals("Good afternoon", GreetingHelper.greetingForHour(12, ValryLanguage.ENGLISH))
        assertEquals("Good afternoon", GreetingHelper.greetingForHour(17, ValryLanguage.ENGLISH))
        assertEquals("Good evening", GreetingHelper.greetingForHour(18, ValryLanguage.ENGLISH))
        assertEquals("Good evening", GreetingHelper.greetingForHour(2, ValryLanguage.ENGLISH))
    }

    @Test
    fun greetingWithNameAndAvatarInitialHandleEmptyAndPopulatedNames() {
        val morning = LocalTime.of(8, 30)
        assertEquals("Selamat pagi", GreetingHelper.greetingWithName("   ", morning))
        assertEquals("Selamat pagi, Arief", GreetingHelper.greetingWithName(" Arief ", morning))
        assertEquals(
            "Good morning",
            GreetingHelper.greetingWithName("   ", morning, ValryLanguage.ENGLISH),
        )
        assertEquals(
            "Good morning, Arief",
            GreetingHelper.greetingWithName(" Arief ", morning, ValryLanguage.ENGLISH),
        )
        assertNull(GreetingHelper.avatarInitial("   "))
        assertEquals("A", GreetingHelper.avatarInitial("arief"))
    }

    @Test
    fun isValidGmailAddress_acceptsGmailDomainsAndRejectsOthers() {
        assertTrue(GreetingHelper.isValidGmailAddress("user@gmail.com"))
        assertTrue(GreetingHelper.isValidGmailAddress("  User.Name@GOOGLEMAIL.COM "))
        assertFalse(GreetingHelper.isValidGmailAddress("user@yahoo.com"))
        assertFalse(GreetingHelper.isValidGmailAddress("user@outlook.com"))
        assertFalse(GreetingHelper.isValidGmailAddress("   "))
        assertFalse(GreetingHelper.isValidGmailAddress(null))
    }

    @Test
    fun extractDefaultNickname_derivesCleanFirstNameOrEmailPrefix() {
        assertEquals("Arief", GreetingHelper.extractDefaultNickname("Arief Mohajerani", "arief@gmail.com"))
        assertEquals("Budi", GreetingHelper.extractDefaultNickname("Dr. Budi Santoso", "budi@gmail.com"))
        assertEquals("Sinta", GreetingHelper.extractDefaultNickname(null, "sinta_98.dev@gmail.com"))
        assertEquals("Raka", GreetingHelper.extractDefaultNickname("   ", "raka2026@gmail.com"))
    }
}
