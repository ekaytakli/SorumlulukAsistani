package com.sorumlulukasistani.app

import com.sorumlulukasistani.app.core.database.DateConverters
import com.sorumlulukasistani.app.data.mapper.*
import com.sorumlulukasistani.app.domain.model.*
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class StorageModelTest {
    private fun fails(block: () -> Unit) { assertThrows(IllegalArgumentException::class.java, block) }
    @Test fun moneyUsesExactMinorUnitsAndRejectsFractions() {
        assertEquals(Money(12345), Money.fromDecimal(BigDecimal("123.45")))
        assertEquals(BigDecimal("123.45"), Money(12345).decimal())
        assertThrows(ArithmeticException::class.java) { Money.fromDecimal(BigDecimal("1.001")) }
        assertEquals(Money(4, "JPY"), Money.fromDecimal(BigDecimal("4"), "JPY"))
    }
    @Test fun moneyRejectsNegativeInvalidCurrencyAndOverflow() {
        fails { Money(-1) }; fails { Money(1, "try") }; fails { Money(1, "XXX") }
        assertThrows(ArithmeticException::class.java) { Money(Long.MAX_VALUE) + Money(1) }
    }
    @Test fun totalsSeparateCurrenciesAndUnknownValues() {
        val totals = Money.totals(listOf(Money(120), null, Money(80), Money(500, "USD")))
        assertEquals(mapOf("TRY" to Money(200), "USD" to Money(500, "USD")), totals)
        assertTrue(Money.totals(listOf(null)).isEmpty())
        fails { Money(1) + Money(1, "USD") }
    }
    @Test fun datesUuidsAndNanosecondInstantsRoundTrip() {
        val converters = DateConverters()
        for (date in listOf(LocalDate.of(2028,2,29), LocalDate.of(2026,12,31), LocalDate.of(1970,1,1))) {
            assertEquals(date, converters.longToDate(converters.dateToLong(date)))
        }
        val at = Instant.parse("2026-12-31T21:00:00.123456789Z")
        assertEquals(at, converters.stringToInstant(converters.instantToString(at)))
        val id = UUID.randomUUID()
        assertEquals(id, converters.stringToUuid(converters.uuidToString(id)))
        assertNull(converters.longToDate(null)); assertNull(converters.stringToInstant(null))
    }
    @Test fun allElevenDetailsRoundTripWithCategoryAndNullableAmounts() {
        val date = LocalDate.of(2028,2,29)
        val details = listOf(
            VehicleDetails(VehicleType.CAR, 2020),
            PropertyDetails(PropertyType.HOME, "Test ili", "Test ilçesi", "Test kullanım", false),
            RentalIncomeDetails(UUID.randomUUID(), RentalType.RESIDENTIAL, 2028, null, null),
            TenancyDetails(31, null, date, null),
            BusinessDetails("Test tür", "Test mükellefiyet"),
            MilitaryServiceDetails(MilitaryStatus.OTHER, null),
            EducationDetails("Test kurumu", "Test tür", "Test dönem"),
            InstallmentPlan(Money(250), Money(100), 3, date, Period.MONTHLY),
            Subscription("Test hizmet", null, date, date, Period.YEARLY),
            PersonalDocumentDetails(DocumentType.CERTIFICATE, date),
            OfficialObligationDetails("Test açıklaması")
        )
        assertEquals(AssetCategory.entries.toSet(), details.map { it.category }.toSet())
        details.forEach { detail ->
            assertEquals(detail, AssetDetailsCodec.decode(AssetDetailsCodec.encode(detail)))
            val asset = Asset(ownerId = UUID.randomUUID(), name = "Test varlığı", details = detail)
            assertEquals(asset, asset.toEntity().toDomain())
        }
    }
    @Test fun invalidDetailsAndMismatchFailClosed() {
        fails { VehicleDetails(VehicleType.CAR, 1000) }
        fails { TenancyDetails(32, null, LocalDate.now(), null) }
        fails { InstallmentPlan(Money(500), Money(100), 3, LocalDate.now(), Period.MONTHLY) }
        val asset = Asset(ownerId = UUID.randomUUID(), name = "Test", details = VehicleDetails(VehicleType.CAR, 2020))
        fails { asset.toEntity().copy(category = AssetCategory.PROPERTY).toDomain() }
        fails { asset.toEntity().copy(detailsVersion = 2).toDomain() }
        fails { asset.copy(name = " ") }
    }
    @Test fun unconfirmedOfficialDatesCannotMasqueradeAsConfirmed() {
        val owner = UUID.randomUUID()
        fails { Responsibility(ownerId=owner, assetId=UUID.randomUUID(), occurrenceKey="test", title="Test",
            description="", reason="", category=AssetCategory.VEHICLE, dateType=DateType.FIXED_OFFICIAL_DATE,
            dueDate=LocalDate.of(2028,1,1)) }
        fails { Responsibility(ownerId=owner, assetId=UUID.randomUUID(), occurrenceKey="test", title="Test",
            description="", reason="", category=AssetCategory.VEHICLE, dateType=DateType.UNCONFIRMED_DATE,
            dueDate=LocalDate.of(2028,1,1)) }
    }
    @Test fun completedStatusRequiresCompletionTime() {
        fails { Responsibility(ownerId=UUID.randomUUID(), assetId=UUID.randomUUID(), occurrenceKey="test", title="Test",
            description="", reason="", category=AssetCategory.DOCUMENT, dateType=DateType.USER_SPECIFIC_DATE,
            dueDate=LocalDate.of(2028,1,1), status=ResponsibilityStatus.COMPLETED) }
    }
    @Test fun publishedRuleRequiresVerifiedSource() {
        fails { ResponsibilityRule(UUID.randomUUID(),1,"Test","",AssetCategory.OFFICIAL,2028,emptySet(),
            DateMethod.FIXED,null,LocalDate.of(2028,1,1),null,null,null,true,PublicationStatus.PUBLISHED) }
        fails { OfficialSource("http://example.invalid", Instant.EPOCH, LocalDate.of(2028,1,1),LocalDate.of(2028,12,31)) }
    }
    @Test fun preferencesRejectInvalidReminderParameters() {
        fails { UserPreferences(reminderHour=24) }
        fails { UserPreferences(reminderDays=setOf(-1)) }
    }
}
