package com.sorumlulukasistani.app.feature.assets

import com.sorumlulukasistani.app.domain.model.*
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import java.util.UUID

enum class FieldKind { TEXT, NUMBER, MONEY, DATE, CHOICE, PROPERTY }
data class AssetField(val key: String, val label: String, val kind: FieldKind = FieldKind.TEXT,
    val required: Boolean = false, val choices: List<Pair<String, String>> = emptyList())
class FormProblem(message: String) : IllegalArgumentException(message)

/** UI form adapter only; persisted AssetDetails and their versioned payload remain unchanged. */
object AssetForm {
    val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.uuuu", Locale.forLanguageTag("tr-TR")).withResolverStyle(ResolverStyle.STRICT)
    private fun text(key: String, label: String, required: Boolean = true) = AssetField(key,label,required=required)
    private fun number(key: String, label: String) = AssetField(key,label,FieldKind.NUMBER,true)
    private fun date(key: String, label: String, required: Boolean = false) = AssetField(key,label,FieldKind.DATE,required)
    private fun amount(key: String, label: String, required: Boolean = false) = AssetField(key,label,FieldKind.MONEY,required)
    private fun choice(key: String, label: String, vararg options: Pair<String,String>) = AssetField(key,label,FieldKind.CHOICE,true,options.toList())
    private val period = choice("period","Ödeme periyodu","MONTHLY" to "Aylık","YEARLY" to "Yıllık")
    private val currency = text("currency","Para birimi (ISO: TRY, USD, EUR…)")
    fun fields(category: AssetCategory): List<AssetField> = when(category) {
        AssetCategory.VEHICLE -> listOf(choice("type","Araç türü","CAR" to "Otomobil","MOTORCYCLE" to "Motosiklet","COMMERCIAL" to "Ticari","OTHER" to "Diğer"),
            number("modelYear","Model yılı"), date("inspection","Muayene geçerliliği"),date("insurance","Trafik sigortası bitişi"),date("casco","Kasko bitişi"),date("maintenance","Bakım tarihi"))
        AssetCategory.PROPERTY -> listOf(choice("type","Gayrimenkul türü","HOME" to "Konut","WORKPLACE" to "İş yeri","LAND" to "Arsa","OTHER" to "Diğer"),
            text("province","İl"),text("district","İlçe"),text("purpose","Kullanım amacı"),choice("rented","Kirada mı?","false" to "Hayır","true" to "Evet"),date("dask","DASK geçerliliği"))
        AssetCategory.RENTAL_INCOME -> listOf(AssetField("propertyId","İlişkili gayrimenkul",FieldKind.PROPERTY,true),
            choice("type","Kira türü","RESIDENTIAL" to "Konut","COMMERCIAL" to "İş yeri"),number("taxYear","Gelirin takvim yılı"),
            currency,amount("monthly","Aylık gelir"),amount("annual","Yıllık elde edilen gelir"))
        AssetCategory.TENANCY -> listOf(number("paymentDay","Kira ödeme günü (1–31)"),currency,amount("rent","Aylık kira"),date("start","Sözleşme başlangıcı",true),date("renewal","Sözleşme yenileme"))
        AssetCategory.BUSINESS -> listOf(text("businessType","İşletme türü"),text("taxpayerType","Mükellefiyet türü"),date("deadline","Bilinen işlem tarihi"))
        AssetCategory.MILITARY -> listOf(choice("status","Askerlik durumu","DEFERRED" to "Tecilli","COMPLETED" to "Tamamlandı","EXEMPT" to "Muaf","OTHER" to "Diğer"),
            date("deferment","Tecil bitişi"),date("action","Bilinen işlem tarihi"))
        AssetCategory.EDUCATION -> listOf(text("institution","Eğitim kurumu"),text("educationType","Eğitim türü"),text("term","Akademik dönem"),date("registration","Kayıt yenileme"),currency,amount("fee","Eğitim ücreti"))
        AssetCategory.DEBT -> listOf(currency,amount("total","Toplam borç",true),amount("installment","Taksit tutarı",true),number("count","Taksit sayısı"),
            number("paidCount","Ödenen taksit sayısı"),date("firstPayment","İlk ödeme tarihi",true),period)
        AssetCategory.SUBSCRIPTION -> listOf(text("service","Hizmet kategorisi (internet, telefon, Netflix…)"),currency,amount("amount","Ücret"),
            date("start","Başlangıç tarihi",true),date("nextPayment","Sonraki ödeme",true),period,choice("active","Abonelik durumu","true" to "Aktif","false" to "Pasif"))
        AssetCategory.DOCUMENT -> listOf(choice("type","Belge türü","PASSPORT" to "Pasaport","DRIVER_LICENSE" to "Sürücü belgesi","RESIDENCE_PERMIT" to "Oturma izni","CERTIFICATE" to "Sertifika","OTHER" to "Diğer"),
            date("validUntil","Geçerlilik bitişi",true))
        AssetCategory.OFFICIAL -> listOf(text("description","Tür / açıklama"),date("knownDate","Kullanıcı tarafından bilinen tarih"))
    }
    fun initial(category: AssetCategory): Map<String,String> = buildMap {
        if(fields(category).any { it.key=="currency" }) put("currency","TRY")
        // No date, amount, legal status, type or paid count is guessed.
    }
    fun parseDate(value: String): LocalDate? = if(value.isBlank()) null else try {
        LocalDate.parse(value.trim(),dateFormat).also { if(it.year !in 1..9999) throw FormProblem("Tarih yılı 1–9999 arasında olmalı.") }
    } catch (_: java.time.DateTimeException) { throw FormProblem("Tarihi gg.aa.yyyy biçiminde ve geçerli bir gün olarak girin.") }
    fun parseMoney(value: String, currency: String): Money? {
        if(value.isBlank()) return null
        val cleaned = value.trim()
        if(!cleaned.matches(Regex("(?:[0-9]+|[0-9]{1,3}(?:\\.[0-9]{3})+)(?:,[0-9]{1,3})?")))
            throw FormProblem("Tutarı 1.234,56 biçiminde, negatif işareti olmadan girin.")
        return try { Money.fromDecimal(BigDecimal(cleaned.replace(".","").replace(',','.')),currency.trim()) }
        catch (_: Exception) { throw FormProblem("Tutar veya ISO para birimi geçersiz; basamak sayısını ve üst sınırı kontrol edin.") }
    }
    fun name(value: String): String = value.trim().also { if(it.isBlank() || it.length>120) throw FormProblem("Varlık adı 1–120 karakter olmalı.") }
    fun details(category: AssetCategory, values: Map<String,String>): AssetDetails {
        val specs=fields(category)
        for(f in specs) if(f.required && values[f.key].isNullOrBlank()) throw FormProblem("${f.label} alanını doldurun.")
        fun s(key:String)=values[key].orEmpty().trim()
        fun n(key:String)=s(key).toIntOrNull() ?: throw FormProblem("Sayısal alanları tam sayı olarak girin.")
        fun d(key:String)=parseDate(s(key))
        fun m(key:String)=parseMoney(s(key),s("currency"))
        for(f in specs) if(f.kind==FieldKind.CHOICE && f.choices.none { it.first==s(f.key) }) throw FormProblem("${f.label} için bir seçenek belirleyin.")
        return try { when(category) {
            AssetCategory.VEHICLE -> VehicleDetails(VehicleType.valueOf(s("type")),n("modelYear"),plate=values["plate"],inspectionUntil=d("inspection"),insuranceUntil=d("insurance"),cascoUntil=d("casco"),maintenanceDate=d("maintenance"))
            AssetCategory.PROPERTY -> PropertyDetails(PropertyType.valueOf(s("type")),s("province"),s("district"),s("purpose"),s("rented").toBooleanStrict(),d("dask"))
            AssetCategory.RENTAL_INCOME -> RentalIncomeDetails(UUID.fromString(s("propertyId")),RentalType.valueOf(s("type")),n("taxYear"),m("monthly"),m("annual"),s("exemptionComplete")=="true")
            AssetCategory.TENANCY -> TenancyDetails(n("paymentDay"),m("rent"),requireNotNull(d("start")),d("renewal"))
            AssetCategory.BUSINESS -> BusinessDetails(s("businessType"),s("taxpayerType"),d("deadline"))
            AssetCategory.MILITARY -> MilitaryServiceDetails(MilitaryStatus.valueOf(s("status")),d("deferment"),d("action"))
            AssetCategory.EDUCATION -> EducationDetails(s("institution"),s("educationType"),s("term"),d("registration"),m("fee"))
            AssetCategory.DEBT -> InstallmentPlan(requireNotNull(m("total")),requireNotNull(m("installment")),n("count"),requireNotNull(d("firstPayment")),Period.valueOf(s("period")),n("paidCount"))
            AssetCategory.SUBSCRIPTION -> Subscription(s("service"),m("amount"),requireNotNull(d("start")),requireNotNull(d("nextPayment")),Period.valueOf(s("period")),s("active").toBooleanStrict())
            AssetCategory.DOCUMENT -> PersonalDocumentDetails(DocumentType.valueOf(s("type")),requireNotNull(d("validUntil")))
            AssetCategory.OFFICIAL -> OfficialObligationDetails(s("description"),d("knownDate"))
        } } catch(p:FormProblem) { throw p }
        catch(_:Exception) { throw FormProblem("Alanları kontrol edin: yıl, ödeme günü, tarih sırası ve taksit toplamları birbiriyle uyumlu olmalı.") }
    }
    fun values(details: AssetDetails): Map<String,String> = buildMap {
        fun v(k:String, value:Any?) { if(value!=null) put(k,when(value) { is LocalDate -> value.format(dateFormat); is Money -> value.decimal().toPlainString().replace('.',','); else -> value.toString() }) }
        fun money(k:String, value:Money?) { v(k,value); if(value!=null) v("currency",value.currency) }
        when(details) {
            is VehicleDetails -> { v("type",details.type);v("modelYear",details.modelYear);v("inspection",details.inspectionUntil);v("insurance",details.insuranceUntil);v("casco",details.cascoUntil);v("maintenance",details.maintenanceDate);v("plate",details.plate) }
            is PropertyDetails -> { v("type",details.type);v("province",details.province);v("district",details.district);v("purpose",details.purpose);v("rented",details.rented);v("dask",details.daskUntil) }
            is RentalIncomeDetails -> { v("propertyId",details.propertyId);v("type",details.type);v("taxYear",details.taxYear);money("monthly",details.monthlyIncome);money("annual",details.annualIncome);v("exemptionComplete",details.exemptionInformationComplete) }
            is TenancyDetails -> { v("paymentDay",details.paymentDay);money("rent",details.rent);v("start",details.contractStart);v("renewal",details.renewal) }
            is BusinessDetails -> { v("businessType",details.businessType);v("taxpayerType",details.taxpayerType);v("deadline",details.knownDeadline) }
            is MilitaryServiceDetails -> { v("status",details.status);v("deferment",details.defermentUntil);v("action",details.knownActionDate) }
            is EducationDetails -> { v("institution",details.institution);v("educationType",details.educationType);v("term",details.academicTerm);v("registration",details.registrationDate);money("fee",details.fee) }
            is InstallmentPlan -> { money("total",details.total);money("installment",details.installment);v("count",details.count);v("paidCount",details.paidCount);v("firstPayment",details.firstPayment);v("period",details.period) }
            is Subscription -> { v("service",details.serviceCategory);money("amount",details.amount);v("start",details.started);v("nextPayment",details.nextPayment);v("period",details.period);v("active",details.active) }
            is PersonalDocumentDetails -> { v("type",details.type);v("validUntil",details.validUntil) }
            is OfficialObligationDetails -> { v("description",details.description);v("knownDate",details.userKnownDate) }
        }
        if(!containsKey("currency") && fields(details.category).any { it.key=="currency" }) put("currency","TRY")
    }
}
