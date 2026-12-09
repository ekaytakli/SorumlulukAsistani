package com.sorumlulukasistani.app.domain.usecase

import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

class GetTodayLabel @Inject constructor(private val clock: Clock) {
    operator fun invoke(): String =
        LocalDate.now(clock).format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.forLanguageTag("tr-TR")))
}
