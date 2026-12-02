package com.davi.dev.scannermlkit.domain.date

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class DateUtilTest {
    private val timeZone = TimeZone.getDefault()
    private val locale = Locale.getDefault()

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        Locale.setDefault(Locale.ENGLISH)
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(timeZone)
        Locale.setDefault(locale)
    }

    @Test
    fun formatDate_usesDayMonthAndTime() {
        // 2026-12-02T10:30:00Z
        assertEquals("02 de December 10:30", DateUtil.formatDate(1_796_207_400_000L))
    }
}
