package com.valry.app

import com.valry.app.core.util.GreetingHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun greetingWithNameAndAvatarInitialHandleEmptyAndPopulatedNames() {
        val morning = LocalTime.of(8, 30)
        assertEquals("Selamat pagi", GreetingHelper.greetingWithName("   ", morning))
        assertEquals("Selamat pagi, Arief", GreetingHelper.greetingWithName(" Arief ", morning))
        assertNull(GreetingHelper.avatarInitial("   "))
        assertEquals("A", GreetingHelper.avatarInitial("arief"))
    }
}
