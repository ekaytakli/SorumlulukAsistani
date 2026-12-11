# Test ve doğrulama kaydı

## Aşama 3 — 12.12.2026, son doğrulama
- Kullanıcının Device Manager Cold Boot işlemi sonrasında adb devices emulator-5554 device gösterdi. Veri silme/Wipe Data yapılmadı.
- Son birleşik komut: connectedDebugAndroidTest, assembleDebug, testDebugUnitTest, lintDebug, assembleDebugAndroidTest (--console=plain). Exit 0, BUILD SUCCESSFUL, 4m46s; 94 görev (10 çalıştı, 84 güncel). Gereksiz tekrar çalıştırma yapılmadı.
- JVM: 24 başarılı, 0 başarısız. Önceki kararlı çalışmada gerçekten yürütüldü; son birleşik çalışmada testDebugUnitTest UP-TO-DATE idi. Eski 18 + 6 LifeProfileTest; Room/DataStore yazma sırası/hata/yeniden deneme, aynı misafir kimliği, boş seçim, atlamada koruma, eksik Room profili kurtarma, eşzamanlı tamamlama, SavedStateHandle taslağı.
- Android: 16 test içeren paket son kaynakla connectedDebugAndroidTest üzerinde başarılı: Navigation 1, RoomRepository 8, ThemeStartup 2, Onboarding 4, şablon 1. Görev başarısızlığı yok. HTML raporunu IDE ile açma çağrısı sonuçlandırılamadığından ayrı HTML özetindeki atlanan test sayısı doğrulanmadı; sayı kaynak test envanterine dayanır.
- RoomRepositoryTest kullanıcı izolasyonu, foreign key/unique kısıtları, transaction rollback, geçmiş ödeme/tamamlama koruması ve idempotent misafir profili/kategori kaldırırken varlığı korumayı kapsar.
- OnboardingTest gerçek yerel Room + geçici DataStore üzerinde ilk açılış, 11 kategori, çoklu seçim/kaldırma, koşullu özet, boş seçim/geri, kayıt/yeniden açma, atlama ve tercih yazma hatası sonrası UI yeniden denemesini kapsar.
- ThemeStartupTest eski tema/başlangıç/sistem çubuğu beklentilerini korur. İlk açılışta gerçek atlama kullanılır; ikinci açılış onboarding gösterirse test başarısız olur. Ek test yatay rotasyon/Activity recreate sırasında taslağı doğrular.
- Ara derleme hataları: NavigationTest trailing lambda uyumluluğu ve testte PreferencesRepository alıcı gölgelemesi düzeltildi. Son pakette bu hatalar yoktur.
- Manuel: uygulama emülatöre dağıtıldı; karşılama, kategori seçimi/kaydırma, seçili etiketi, koşullu özet, kayıt sonrası ana sayfa, gerçek profil kategorisi, koyu tema ve koyu onboarding ekranı görüldü. Metin/butonların sistem çubuklarıyla örtüşmesi gözlenmedi.
- adb force-stop ardından am start -W: Status ok, LaunchState COLD. Onboarding tekrarlanmadı; Profilde aynı kategori ve Koyu tema • Seçili korundu.
- Sınırlar: tek API 37 emülatörü; fiziksel cihaz, diğer API/ekran boyutları, TalkBack oturumu, büyütülmüş yazı, canlı sistem teması değişiminin iki yönü ve gerçek backup/D2D transferi test edilmedi. Force-stop sonrası kaydedilmemiş taslak garantisi verilmez.
- Şema v1/10 tablo değişmedi; gerçek olmayan migration testi eklenmedi. Gizli bilgi desen taraması ve belge yol/e-posta taraması eşleşme vermedi.
Aşağıdaki kayıtlar önceki oturumlara aittir.


## Aşama 1–2 emülatör doğrulaması — 10.12.2026
- adb devices: emulator-5554 device; Medium_Phone_API_37.0, Android 17 emülatörü.
- İlk connectedDebugAndroidTest: 9 test, 1 başarısız NavigationTest, 7 RoomRepositoryTest ve şablon testi başarılı. Doğrudan instrument çıktısı Espresso 3.5.1'in InputManager.getInstance metodunu bulamadığını gösterdi. am instrument komutunun exit 0 dönmesi testlerin geçtiği anlamına gelmedi; runner FAILURES çıktısı esas alındı.
- Test bağımlılıkları kararlı Espresso 3.7.0 ve AndroidX JUnit 1.3.0'a yükseltildi.
- ThemeStartupTest eklendi: gerçek MainActivity/Hilt/DataStore başlangıcı; açık/koyu arka planların farklı olması; sistem temasının mevcut sistem ayarıyla eşleşmesi; Activity kapatılıp yeniden açılınca koyu tema ve seçili etiketin korunması.
- Birleşik connectedDebugAndroidTest + assembleDebug + testDebugUnitTest + lintDebug düzeltme sonrası exit 0 (1m48s). HTML raporu: 10 test, 0 başarısız, 0 atlanan (Navigation 1, Room 7, tema/başlangıç 1, şablon 1).
- Görsel kontrolde sistem açıkken uygulama koyu temaya geçince durum çubuğu simgeleri siyah kaldı. MainActivity artık etkin temaya göre SystemBarStyle.auto ile enableEdgeToEdge'i günceller. ThemeStartupTest açık/koyu ve yeniden açılışta durum çubuğu simge bayrağını da doğrular.
- Son kaynak koduyla komut: assembleDebug, testDebugUnitTest --rerun, lintAnalyzeDebug --rerun, lintAnalyzeDebugAndroidTest --rerun, lintAnalyzeDebugUnitTest --rerun, lintDebug, connectedDebugAndroidTest. Sonuç exit 0, BUILD SUCCESSFUL, 2m10s, 94 görev (29 çalıştı, 65 güncel).
- Son çalışmada 18 JVM testi yeniden yürütülüp PASSED oldu. Son cihaz testi görevi de başarılı; başarısız test kalmadı.
- Ayrı manuel kontrol: debug APK kuruldu, uygulama başlangıcı ekranda görüldü; koyu tema seçildi. adb am force-stop ardından am start -W: Status ok, LaunchState COLD. Profilde Koyu tema • Seçili ve koyu görünüm korundu. Bu kontrol durum çubuğu düzeltmesinden önce aynı DataStore akışı üzerinde yapıldı; düzeltmeden sonra Activity yeniden açılışı ve simge görünümü cihaz testiyle yeniden doğrulandı.
- Room testleri emülatörde kullanıcı scope/bileşik FK, mükerrer dönem, transaction rollback, stale update, kira ilişkisi, yaşam profili, tamamlanma/ödeme ayrımı, erteleme ve silmede geçmiş korumayı doğruladı.
- Ara lint çalışmasında eski sürüm önerisine ait SARIF quick-fix önbellek hatası görüldü; son lint analizleri --rerun ile yeniden üretildi ve bu hata tekrarlanmadı. Protobuf/JDK Unsafe uyarıları devam ediyor; görevler başarılı.
- Sınır: tek API 37 emülatörü; fiziksel cihaz, diğer API seviyeleri, TalkBack ve gerçek backup/D2D aktarım denemesi bu çalışmada yapılmadı. Sistem temasında mevcut sistem ayarı test edildi; sistem ayarını canlı değiştirerek iki yönlü geçiş test edilmedi.
- Yeni ürün özelliği eklenmedi; Aşama 3'e geçilmedi. Commit/push yok.

Aşağıdaki bölümler önceki çalışmaların tarihsel kayıtlarıdır.


## Aşama 2 — 10.12.2026
Başlangıç: temiz Git ağacı, son commit 6149e8c. Mevcut assembleDebug + testDebugUnitTest + lintDebug başarılı (5s; testler UP-TO-DATE). adb devices çıktısında bağlı cihaz yoktu; cihaz testi başlatılmadı.

Son çalıştırılan komut:
```
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest --console=plain
```
Sonuç: exit 0, BUILD SUCCESSFUL (5m17s; 93 görev, 28 çalıştı/65 güncel).
- 18 JVM testi ayrı ayrı PASSED: önceki 2 tarih testi ve 1 şablon test + Aşama 2'de eklenen 15 test.
- StorageModelTest (10): kesin kuruş/decimal, ISO basamakları, negatif/taşma/geçersiz para, farklı para birimi toplamı ve null tutar, epochDay/Instant nanosaniye/UUID dönüşümü, 11 tipli ayrıntı ve mapper round-trip, geçersiz kategori/sürüm/alanlar, resmi kaynak olmadan kesin tarih oluşturmayı reddetme, tamamlanma tutarlılığı, doğrulanmış kaynak gerekliliği ve tercih sınırları.
- PreferencesRepositoryTest (4): gerçek geçici dosya ile tema/onboarding/bildirim/hafta ayarları ve misafir kimliğinin DataStore scope kapatılıp yeni instance ile yeniden açılmasında korunması; eşzamanlı gözlemciler; geçersiz yazmada eski verinin korunması; bozuk dosyanın sessizce sıfırlanmaması.
- AppViewModelPreferencesTest (1): kaydedilen temanın Ready durumuna yansıması, yazma hatası, hata sonrası tekrar okuma; domain use case bağlantısı.
- İlk denemede 17 testten 2'si JSON tür ayracı type ile kategori ayrıntısının type alanı çakıştığı için başarısızdı. Ayracın kind yapılmasıyla düzeltildi; son çalışmada başarısız JVM testi kalmadı.
- Debug ve Android test APK'ları derlendi. RoomRepositoryTest (7) ve mevcut Compose NavigationTest hazırdır ancak cihaz/emülatör olmadığından ÇALIŞTIRILMADI.
- Room testleri: owner filtreleri/bileşik FK, versiyon değişse de occurrence unique, geçmiş ödeme/tamamlama/overdue korunması, bildirim kaydı iptali ve tombstone, ertelemenin tarihi koruması, tamamlamanın ödeme yaratmaması, duplicate rollback/revizyon, eski varlık güncellemesi, kira ilişkisi ve yaşam profili.
- İlk şema v1 dışa aktarıldı. Gerçekte olmayan v0 migration testi yazılmadı.
- JDK üzerinde DataStore'un transitif protobuf Unsafe kullanımı uyarısı görüldü; testler geçti. Native debug sembol strip uyarısı görüldü; paketleme başarılı. Lint görev başarısı sıfır uyarı olarak sunulmaz.
- Gerçek cihazda soğuk başlangıç, tema görsel geçişi, rotasyon ve backup/D2D davranışı henüz doğrulanmadı. JVM dosya kalıcılığı testi bu cihaz doğrulamalarının yerine geçmez.
- Firebase, kural motoru ve bildirim gönderimi bu aşamaya dahil değildir; bunların testleri çalıştırılmadı.

Cihaz hazır olduğunda: .\gradlew.bat :app:connectedDebugAndroidTest
İlk v2 değişikliğinde gerçek v1 şeması üzerinde MigrationTestHelper + veri koruma testi gereklidir.

## Önceki aşama kaydı
09.12.2026 — Aşama 1

## Çalıştırılanlar
- gradlew --version: başarılı; Gradle 9.6, launcher JVM 26.0.1, daemon kriteri Java 25.
- gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --console=plain: exit 0, BUILD SUCCESSFUL, 4 dakika 16 saniye, 60 görev.
- Bu çalışmada ekli GetTodayLabelTest İstanbul yıl geçişi ve 29 Şubat biçimi senaryolarını içerir. Projedeki şablon ExampleUnitTest ürün mantığı testi sayılmaz.
- Eski Icons.Filled.List uyarısı AutoMirrored ile düzeltildi; son kod assembleDebug ile yeniden derlendi.
- Native graphics kitaplığının debug sembollerinin strip edilememesi uyarısı görüldü; debug paketleme başarılı.
- İlk şablon GreetingPreview render denemesi ThemeKt ClassNotFoundException ile başarısız oldu; görsel doğrulama yapılmış sayılmaz.
- app/build raporları IDE AI exclude politikasıyla okunamadı. Bu engel aşılmadı; test görev sonucu terminal çıkışından kaydedildi.

Son bağımsız kontrol: assembleDebug + testDebugUnitTest + lintDebug exit 0, BUILD SUCCESSFUL (6s; 2 görev çalıştı, 58 güncel). Testler bu son komutta UP-TO-DATE; önceki çalışmadaki PASSED sonuçları kullanıldı. Lint görevinin geçmesi sıfır uyarı garantisi olarak sunulmaz; ayrıntılı build raporu exclude nedeniyle okunamadı.

## Eklenen UI testi
NavigationTest: profil sekmesi, tema seçimi, takvim ve profile dönüş. Android test APK derlendi. connectedDebugAndroidTest çalıştırma denemesi exit 1: No connected devices! UI testleri çalışmadı; başarılı sayılmaz.
İkinci çalışmada terminalde iki GetTodayLabelTest ve şablon ExampleUnitTest ayrı ayrı PASSED çıktı. Ürün için anlamlı eklenen test sayısı 2.
Ayrı adb devices sorgusu araç katmanında 300 saniye zaman aşımına uğradı; Gradle cihaz hatası esas alındı.
IDE Gradle sync başarılı. Navigasyon incelemesinde hata/uyarı bulunmadı; weak-warning incelemesi zaman aşımına uğradı.

## Henüz doğrulanmayanlar
Room/DAO/migration, kural motoru, para, WorkManager, Firebase Auth/Rules/sync ve ürün UI akışları henüz uygulanmadığı için bunların testleri yok.
TalkBack, büyük yazı, gerçek tema kontrastı, process death, cihaz rotasyonu ve release cihaz testleri sonraki kalite kapılarıdır.

## Tekrar çalıştırma
README içindeki Gradle komutlarını kullanın. unitTests testLogging geçti/atlandı/başarısız olaylarını terminale yazar.
Cihaz testleri için bağlı ve kilidi açık Android cihaz/emülatör gerekir. Firebase testleri daha sonra Emulator Suite üzerinde, gerçek üretim verisi olmadan yapılmalıdır.
