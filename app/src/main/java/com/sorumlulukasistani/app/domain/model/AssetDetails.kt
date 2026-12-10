@file:kotlinx.serialization.UseSerializers(
    com.sorumlulukasistani.app.domain.model.DateSerializer::class,
    com.sorumlulukasistani.app.domain.model.UuidSerializer::class
)
package com.sorumlulukasistani.app.domain.model

import java.time.LocalDate
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object DateSerializer : KSerializer<LocalDate> {
    override val descriptor = PrimitiveSerialDescriptor("LocalDate", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDate) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.parse(decoder.decodeString())
}
object UuidSerializer : KSerializer<UUID> {
    override val descriptor = PrimitiveSerialDescriptor("UUID", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: UUID) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): UUID = UUID.fromString(decoder.decodeString())
}
enum class AssetCategory { VEHICLE, PROPERTY, RENTAL_INCOME, TENANCY, BUSINESS, MILITARY, EDUCATION, DEBT, SUBSCRIPTION, DOCUMENT, OFFICIAL }
@Serializable enum class Period { MONTHLY, YEARLY }
@Serializable enum class VehicleType { CAR, MOTORCYCLE, COMMERCIAL, OTHER }
@Serializable enum class PropertyType { HOME, WORKPLACE, LAND, OTHER }
@Serializable enum class RentalType { RESIDENTIAL, COMMERCIAL }
@Serializable enum class MilitaryStatus { DEFERRED, COMPLETED, EXEMPT, OTHER }
@Serializable enum class DocumentType { PASSPORT, DRIVER_LICENSE, RESIDENCE_PERMIT, CERTIFICATE, OTHER }

@Serializable
sealed interface AssetDetails {
    val category: AssetCategory
}
@Serializable
data class VehicleDetails(
    val type: VehicleType, val modelYear: Int, val plate: String? = null,
    val inspectionUntil: LocalDate? = null, val insuranceUntil: LocalDate? = null,
    val cascoUntil: LocalDate? = null, val maintenanceDate: LocalDate? = null
) : AssetDetails {
    init { require(modelYear in 1886..2200); require(plate == null || plate.length in 1..20) }
    override val category get() = AssetCategory.VEHICLE
}
@Serializable
data class PropertyDetails(
    val type: PropertyType, val province: String, val district: String,
    val purpose: String, val rented: Boolean, val daskUntil: LocalDate? = null
) : AssetDetails {
    init { require(province.isNotBlank() && district.isNotBlank() && purpose.isNotBlank()) }
    override val category get() = AssetCategory.PROPERTY
}
@Serializable
data class RentalIncomeDetails(
    val propertyId: UUID, val type: RentalType, val taxYear: Int,
    val monthlyIncome: Money?, val annualIncome: Money?, val exemptionInformationComplete: Boolean = false
) : AssetDetails {
    init { require(taxYear in 1900..9999); require(monthlyIncome == null || annualIncome == null || monthlyIncome.currency == annualIncome.currency) }
    override val category get() = AssetCategory.RENTAL_INCOME
}
@Serializable
data class TenancyDetails(
    val paymentDay: Int, val rent: Money?, val contractStart: LocalDate, val renewal: LocalDate?
) : AssetDetails {
    init { require(paymentDay in 1..31); require(renewal == null || renewal >= contractStart) }
    override val category get() = AssetCategory.TENANCY
}
@Serializable
data class BusinessDetails(val businessType: String, val taxpayerType: String, val knownDeadline: LocalDate? = null) : AssetDetails {
    init { require(businessType.isNotBlank() && taxpayerType.isNotBlank()) }
    override val category get() = AssetCategory.BUSINESS
}
@Serializable
data class MilitaryServiceDetails(val status: MilitaryStatus, val defermentUntil: LocalDate?, val knownActionDate: LocalDate? = null) : AssetDetails {
    override val category get() = AssetCategory.MILITARY
}
@Serializable
data class EducationDetails(val institution: String, val educationType: String, val academicTerm: String, val registrationDate: LocalDate? = null, val fee: Money? = null) : AssetDetails {
    init { require(institution.isNotBlank() && educationType.isNotBlank() && academicTerm.isNotBlank()) }
    override val category get() = AssetCategory.EDUCATION
}
@Serializable
data class InstallmentPlan(
    val total: Money, val installment: Money, val count: Int, val firstPayment: LocalDate,
    val period: Period, val paidCount: Int = 0
) : AssetDetails {
    init {
        require(count in 1..1200 && paidCount in 0..count)
        require(total.currency == installment.currency && installment.minor > 0)
        require(total.minor > 0 && Math.multiplyExact(installment.minor, (count - 1).toLong()) < total.minor)
        require(Math.multiplyExact(installment.minor, count.toLong()) >= total.minor)
    }
    override val category get() = AssetCategory.DEBT
}
@Serializable
data class Subscription(
    val serviceCategory: String, val amount: Money?, val started: LocalDate,
    val nextPayment: LocalDate, val period: Period, val active: Boolean = true
) : AssetDetails {
    init { require(serviceCategory.isNotBlank()); require(nextPayment >= started) }
    override val category get() = AssetCategory.SUBSCRIPTION
}
@Serializable
data class PersonalDocumentDetails(val type: DocumentType, val validUntil: LocalDate) : AssetDetails {
    override val category get() = AssetCategory.DOCUMENT
}
@Serializable
data class OfficialObligationDetails(val description: String, val userKnownDate: LocalDate? = null) : AssetDetails {
    init { require(description.isNotBlank()) }
    override val category get() = AssetCategory.OFFICIAL
}
