package com.sorumlulukasistani.app.domain.model

import java.math.BigDecimal
import java.util.Currency
import kotlinx.serialization.Serializable

/** Non-negative planned or actual amount in the ISO currency's minor unit. Unknown is null. */
@Serializable
data class Money(val minor: Long, val currency: String = "TRY") {
    init {
        require(minor >= 0) { "Tutar negatif olamaz." }
        require(currency.matches(Regex("[A-Z]{3}"))) { "ISO para birimi gerekli." }
        require(Currency.getInstance(currency).defaultFractionDigits in 0..3) { "Desteklenmeyen para birimi." }
    }
    operator fun plus(other: Money): Money {
        require(currency == other.currency) { "Farklı para birimleri toplanamaz." }
        return copy(minor = Math.addExact(minor, other.minor))
    }
    fun decimal(): BigDecimal = BigDecimal.valueOf(minor, Currency.getInstance(currency).defaultFractionDigits)
    companion object {
        fun fromDecimal(value: BigDecimal, currency: String = "TRY"): Money {
            val digits = Currency.getInstance(currency).defaultFractionDigits
            require(digits in 0..3)
            return Money(value.movePointRight(digits).longValueExact(), currency)
        }
        fun totals(amounts: Iterable<Money?>): Map<String, Money> =
            amounts.filterNotNull().groupBy { it.currency }.mapValues { (_, values) -> values.reduce { a, b -> a + b } }
    }
}
