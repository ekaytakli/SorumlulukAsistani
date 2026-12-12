# Yerel veri katmanı — şema v1
Aşama 4: Room şeması, 10 tablo ve AssetDetails JSON v1 sözleşmesi değişmedi. Migration gerekmiyor. Formlar mevcut modellerin adaptörüdür; plaka ve muafiyet-bilgisi bayrağı gibi formda sorulmayan mevcut alanlar düzenlemede korunur.
Varlık ekleme, eksik yaşam kategorisini ekleme ve iki kaydın metadata değişiklikleri tek transaction içindedir. Aynı UUID ve birebir aynı payload ile oluşturma isteği tekrarı etkisizdir; farklı UUID ile aynı isim serbesttir. Farklı içerikli aynı kimlik üzerine yazılmaz. Düzenleme eski updatedAt korumasını kullanır; form geri yüklenirken beklenen sürüm güncel kayıtla sessizce değiştirilmez.
İsteğe bağlı bilinmeyen tutar/tarih null kalır. Mevcut v1 modelinde zorunlu olan sözleşme/abonelik/belge/taksit tarihleri ve borç planı tutarları kullanıcı tarafından verilmeden kayıt tamamlanmaz; varsayılan tarih/sıfır tutar oluşturulmaz. Bu alanları nullable yapmak ileride açık veri sözleşmesi geçişi gerektirir.
Aşama 2, 10.12.2026. Room 2.8.5, KSP, Hilt; veritabanı assistant.db. İlk kez oluşturulan gerçek şema app/schemas/com.sorumlulukasistani.app.core.database.AssistantDatabase/1.json altında dışa aktarılır. Şema yalnızca yapı metadatasıdır; kullanıcı verisi içermez ve Git'e dahil edilmelidir.

## Tablolar ve ilişkiler
- users: UUID, isteğe bağlı görünen ad, oluşturma zamanı.
- life_categories: (ownerId, category) birincil anahtar; kullanıcıya FK.
- assets: (ownerId, id) birincil anahtar; kategori, ad, tipli ayrıntı JSON'u, detailsVersion=1, kira geliri için linkedPropertyId, zamanlar ve deletedAt.
- responsibilities: (ownerId, id); varlığa bileşik FK. (ownerId, occurrenceKey) unique; kural versiyonu unique anahtara dahil değildir. Başlık/açıklama/neden, tarih türü, nullable tarih/tutar, durum/öncelik, kaynak ve tamamlanma/erteleme zamanları.
- payments: sorumluluğa bileşik FK; gerçekleşen tutar ve zaman. Tamamlanma kaydından ayrıdır.
- completions: sorumluluk başına bir unique kullanıcı beyanı; FK geçmişi korur.
- notifications: (ownerId, responsibilityId, offsetDays) unique; yalnızca kayıt altyapısıdır, bildirim planlaması/gönderimi yoktur.
- rules: (id, version) anahtarı; izinli koşul alanları, tarih stratejisi, yıl, kaynak, yayın durumu.
- official_schedules: sürümlü kurala FK; dönem, kaynak ve yayın durumu.
- sync_metadata: (ownerId, recordType, recordId); yerel revizyon, uzak revizyon alanı, pending/conflict/synced ve silme işareti. Henüz senkronizasyon çalışmaz.

Tüm kişisel sorgular ownerId ile sınırlandırılır. Varlık/sorumluluk/ödeme ilişkilerinin FK'lerinde ownerId bulunur; başka kullanıcıdaki aynı UUID ile ilişki kurulamaz. FK silme davranışı RESTRICT; geçmiş için CASCADE veya INSERT REPLACE kullanılmaz.
Kategori/silme, durum/tarih, ödeme tarihi, ilişki ve benzersizlik indeksleri eklidir.

## Tipli ayrıntılar
11 sealed AssetDetails türü desteklenir: VehicleDetails, PropertyDetails, RentalIncomeDetails, TenancyDetails, BusinessDetails, MilitaryServiceDetails, EducationDetails, InstallmentPlan, Subscription, PersonalDocumentDetails ve OfficialObligationDetails.
Subscription ve InstallmentPlan ayrı kimlik/sahiplik tablosu tekrar etmez; Asset içinde tipli ayrıntılardır. Listeleme kimliği Asset UUID'sidir.
Kategoriye özgü nadiren sorgulanan alanlar tek sürümlü JSON sütununda tutulur; aranan kategori ve ilişki alanları SQL sütunlarıdır. Böylece 11 ayrı boş ayrıntı tablosu kurulmaz. Sealed tür listesi dışında JSON tipi kabul edilmez; bilinmeyen alan/veri sürümü hata verir. JSON ayracı kind'dır. Sınıf/alan adları ve ayrıntı sürümü veri sözleşmesidir; değişiklikleri migration gerektirir. Mapper kategori ve FK ile payload tutarlılığını doğrular.
Kira geliri yalnızca aynı kullanıcıdaki aktif gayrimenkule bağlanabilir. Bağımlı aktif kira geliri varsa üst gayrimenkul silinmez; önce bağımlı varlık kaldırılmalıdır.

## İşlem güvenliği
Repository çok adımlı değişiklikleri IO dispatcher üzerinde Room transaction ile uygular:
- Varlık ekleme/güncelleme ve aynı transaction'da yerel sync revizyonu.
- Düzenlemede eski updatedAt karşılaştırması; eski kopyayla sessiz üzerine yazma reddedilir.
- Varlık kaldırmada tombstone; gelecekteki/belirsiz sorumlulukları iptal etme ve bekleyen bildirim kayıtlarını kaldırma. Tamamlanan ve geçmiş tarihli sorumluluklar, ödemeler ve tamamlanma kayıtları kalır.
- Tamamlama idempotenttir; tamamlanma kaydı ekler, ödeme yaratmaz. Erteleme dueDate'i değiştirmez.
- Silinen bekleyen bildirimlerin metadata kaydına tombstone yazılır. İletilmiş bildirim geçmişi korunur.
- Mükerrer dönem/ödeme kimliği ABORT ile reddedilir; başarısız işlem metadata değişikliğini de geri alır.
Merkezi kataloğa ait kayıtlar kişisel veriyle karışmaz. Henüz resmi veri, kural motoru veya bulut bağlantısı yoktur.

## Para ve zaman
Money: Long minor + ISO currency. TRY kuruş, JPY tam birim gibi ISO basamak sayısı kullanılır. BigDecimal girişinde hassasiyet kaybı ve taşma hata verir. Bilinmeyen tutar null; farklı para birimleri ayrı toplanır.
Room tutarı minor/currency iki sütununda saklar. LocalDate epochDay Long; Instant sabit 9 basamak kesirli UTC metni (nanosaniye kaybı yok); UUID kanonik metin. İşlem günü Europe/Istanbul Clock üzerinden hesaplanır.

## DataStore
user_preferences.preferences_pb: tema, onboarding tamamlanması, rastgele misafir UUID, bildirim tercihleri/günleri/saati ve haftanın başlangıcı.
Bu küçük cihaz tercihleri Room'da yinelenmez. Aşama 3'te mevcut DataStore UUID'si saveGuestLifeProfile ile UserProfile'a bağlanır. UserProfile ve kategori değişiklikleri aynı Room transaction'ında, tamamlandı işareti daha sonra DataStore'da yazılır. Eksik kullanıcı oluşturulur; mevcut oluşturma zamanı/ad değiştirilmez. Aynı seçim tekrarında metadata revizyonu artırılmaz. null kategori (atlama/kurtarma) mevcut seçimleri korur; boş set yalnızca açık kayıtta kategorileri kaldırır, varlıkları silmez. Şema v1 ve 10 tablo değişmedi; migration gerekmedi.
Bozuk/okunamayan DataStore sessizce sıfırlanmaz; yeni misafir kimliği atayıp veriyi sahipsiz bırakmak yerine UI hata ve yeniden dene gösterir.

## Migration politikası
v1 ilk gerçek şemadır; v0 veya hayali eski şema migration testi yoktur. fallbackToDestructiveMigration ve ana iş parçacığında sorgu izni kullanılmaz.
İlk v2 değişikliğinde v1 JSON korunacak, açık Migration(1,2) veya doğrulanmış AutoMigration yazılacak; gerçek eski şemadan Room MigrationTestHelper ile veri/indeks/FK ve geçmiş koruma test edilecektir. Şema JSON'u elle yeniden yazılmaz.
Android DAO/repository testleri androidTest içinde hazırdır; cihaz yokken çalıştırılmış sayılmaz. Sonuçlar TESTING.md içindedir.
