package com.ankitsudegora.rozmora

import com.ankitsudegora.feature.voiceparser.LocalTaskParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun testVoiceParserHabit() {
        val result = LocalTaskParser.parse("roz subah yoga karna hai")
        assertTrue(result.isHabit)
        assertEquals("yoga karna hai", result.title)
        assertEquals(8, result.extractedHour)
        assertEquals(0, result.extractedMinute)
    }

    @Test
    fun testVoiceParserTask() {
        val result = LocalTaskParser.parse("finish homework at 5:30 PM")
        assertTrue(!result.isHabit)
        assertEquals("finish homework", result.title)
        assertEquals(17, result.extractedHour)
        assertEquals(30, result.extractedMinute)
    }
}
