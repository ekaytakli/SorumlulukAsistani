package com.sorumlulukasistani.app

import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.feature.assets.*
import java.time.LocalDate
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class AssetFormTest {
    private val day=LocalDate.of(2028,2,29)
    private fun examples(): List<AssetDetails> = listOf(
        VehicleDetails(VehicleType.CAR,2020," TEST ",day),
        PropertyDetails(PropertyType.HOME,"Test ili","Test ilçesi","Test",true,day),
        RentalIncomeDetails(UUID.randomUUID(),RentalType.RESIDENTIAL,2028,Money(12345),null,true),
        TenancyDetails(31,null,day,day.plusYears(1)),BusinessDetails("Test","Test",day),
        MilitaryServiceDetails(MilitaryStatus.DEFERRED,day,day),
        EducationDetails("Test","Test","Test",day,Money(500,"USD")),
        InstallmentPlan(Money(250),Money(100),3,day,Period.YEARLY,1),
        Subscription("Test",null,day,day.plusMonths(1),Period.MONTHLY,false),
        PersonalDocumentDetails(DocumentType.CERTIFICATE,day),OfficialObligationDetails("Test",null))
    @Test fun allElevenFormsRoundTripWithoutDroppingExistingFields() {
        val details=examples()
        assertEquals(AssetCategory.entries.toSet(),details.map { it.category }.toSet())
        details.forEach { assertEquals(it,AssetForm.details(it.category,AssetForm.values(it))) }
    }
    @Test fun everyCategoryRequiresExplicitInputAndNeverGuessesDatesOrAmounts() {
        AssetCategory.entries.forEach { category ->
            assertThrows(FormProblem::class.java) { AssetForm.details(category,AssetForm.initial(category)) }
            assertTrue(AssetForm.initial(category).keys.all { it=="currency" })
        }
    }
    @Test fun missingRequiredFieldsAreRejectedForEveryForm() {
        examples().forEach { detail ->
            AssetForm.fields(detail.category).filter { it.required }.forEach { required ->
                assertThrows(FormProblem::class.java) { AssetForm.details(detail.category,AssetForm.values(detail)-required.key) }
            }
        }
    }
    @Test fun datesAreStrictAndUnknownIsNull() {
        assertEquals(day,AssetForm.parseDate("29.02.2028"));assertNull(AssetForm.parseDate(""))
        listOf("29.02.2027","31.04.2028","2028-02-29","00.01.2028").forEach { assertThrows(FormProblem::class.java) { AssetForm.parseDate(it) } }
    }
    @Test fun turkishMoneyIsExactSeparatesCurrenciesAndRejectsAmbiguity() {
        assertEquals(Money(123456),AssetForm.parseMoney("1.234,56","TRY"))
        assertEquals(Money(123,"USD"),AssetForm.parseMoney("1,23","USD"));assertNull(AssetForm.parseMoney("","TRY"))
        listOf("-1","12.34","1e3","1,001","999999999999999999999999999").forEach { assertThrows(FormProblem::class.java) { AssetForm.parseMoney(it,"TRY") } }
        assertThrows(FormProblem::class.java) { AssetForm.parseMoney("1","XXX") }
        assertThrows(FormProblem::class.java) { AssetForm.parseMoney("1,1","JPY") }
    }
    @Test fun invalidModelCombinationsAndUnknownChoicesAreRejected() {
        val details=examples()
        assertThrows(FormProblem::class.java) { AssetForm.details(AssetCategory.VEHICLE,AssetForm.values(details[0])+("modelYear" to "1000")) }
        assertThrows(FormProblem::class.java) { AssetForm.details(AssetCategory.TENANCY,AssetForm.values(details[3])+("paymentDay" to "32")) }
        assertThrows(FormProblem::class.java) { AssetForm.details(AssetCategory.DEBT,AssetForm.values(details[7])+("count" to "1")) }
        assertThrows(FormProblem::class.java) { AssetForm.details(AssetCategory.DOCUMENT,AssetForm.values(details[9])+("type" to "UNKNOWN")) }
    }
    @Test fun optionalFieldsRemainNullAndNamesAreValidated() {
        val vehicle=AssetForm.details(AssetCategory.VEHICLE,mapOf("type" to "CAR","modelYear" to "2020")) as VehicleDetails
        assertNull(vehicle.inspectionUntil);assertNull(vehicle.insuranceUntil)
        assertEquals("Test",AssetForm.name("  Test "))
        assertThrows(FormProblem::class.java) { AssetForm.name(" ") }
        assertThrows(FormProblem::class.java) { AssetForm.name("a".repeat(121)) }
    }
}
