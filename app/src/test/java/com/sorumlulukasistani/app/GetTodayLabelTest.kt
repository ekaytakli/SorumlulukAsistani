package com.sorumlulukasistani.app

import com.sorumlulukasistani.app.domain.usecase.GetTodayLabel
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class GetTodayLabelTest {
    private fun label(instant: String): String =
        GetTodayLabel(Clock.fixed(Instant.parse(instant), ZoneId.of("Europe/Istanbul")))()

    @Test fun istanbulDateCrossesYearBeforeUtc() {
        assertEquals("01.01.2027", label("2026-12-31T21:30:00Z"))
    }

    @Test fun leapDayUsesTurkishDateFormat() {
        assertEquals("29.02.2028", label("2028-02-29T09:00:00Z"))
    }
}
