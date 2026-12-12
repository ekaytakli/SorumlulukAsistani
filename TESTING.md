# Test ve doğrulama kaydı

## Aşama 4 — API 35 son doğrulama, 12.12.2026
Son Git diff --check: exit 0, whitespace hatası yok (yalnızca LF/CRLF bilgilendirmesi). Gizli bilgi/Markdown yol-e-posta desen taramasında eşleşme yok; .ps1 MIME/index sınırı önceki kayıtta açıklanmıştır.
- Yeni Sorumluluk_Test_API_35 / emulator-5554: API=35, boot=1, x86_64, 720x1280. Betiğin dahili check-test-environment kontrolü HostReady=True / DeviceReady=True / Ready=True.
- İlk ön kontrolde stdout=1 olmasına rağmen stderr/CLIXML ilerlemesi aynı değere katıldığı için yanlış negatif oluştu. Scalar cihaz sorguları artık yalnızca stdout okur; PowerShell ilerlemesi susturuldu. Exit code ve timeout kontrolü korundu.
- Yeni stderr kirliliği regresyonu dahil altyapı öz testi exit 0 (6,9s).
- scripts/run-tests.ps1 -Mode Android -Serial emulator-5554: Passed, exit 0, Android adımı 104,4s. Gerçek JUnit XML: 21 başarılı, 0 başarısız, 0 atlanan, toplam 21; Kesin=True. Eski rapor/cache sonucu kullanılmadı.
- Rapor: build/local-tests/20261212-161236-android-2061ad/summary.json ve Android-results-*.xml (Git dışında).
- Kapsam: AssetsScreen 3, AssetPersistence 1, RoomRepository 9, Onboarding 4, ThemeStartup 2, Navigation 1, şablon 1. CRUD/arama/filtre, silme onayı, retry/tekrar kaydetme, eski sürüm, kalıcılık ve owner izolasyonu geçti. ThemeStartup gerçek ekran pikseliyle açık/koyu/sistem tema, durum çubuğu ve yeniden açılış kontrolünü geçti.
- Ayrı manuel estetik/TalkBack/büyük yazı incelemesi yapılmadı. Ürün kodu ve Android assertion'ları değişmedi; önceki 31 JVM testi ve lint tekrarlanmadı.
- Normal uygulama/AVD verisi silinmedi; yeniden başlatma, commit/push veya Aşama 5 yok.
Aşağıdaki eski API 37/altyapı sonuçları tarihsel kayıttır.


## Kalıcı Windows yerel test altyapısı — 12.12.2026
Çalıştırılan doğrulamalar Windows PowerShell 5.1 üzerindedir. PowerShell 7 host seçimi desteklenecek şekilde tasarlandı; PS7 ortamında ayrıca doğrulanmadı. Proje kökünden:
```powershell
powershell.exe -NoProfile -File scripts/check-test-environment.ps1 -RequireDevice -Serial emulator-5554
powershell.exe -NoProfile -File scripts/run-tests.ps1 -Mode Unit
powershell.exe -NoProfile -File scripts/run-tests.ps1 -Mode Lint
powershell.exe -NoProfile -File scripts/run-tests.ps1 -Mode Android -Serial emulator-5554
powershell.exe -NoProfile -File scripts/run-tests.ps1 -Mode All -Serial emulator-5554
powershell.exe -NoProfile -File scripts/test-test-infrastructure.ps1
```
- SDK: -SdkRoot, ANDROID_SDK_ROOT, ANDROID_HOME, standart Windows SDK konumu veya PATH üzerindeki adb. JDK: -JavaHome, JAVA_HOME, Android Studio JBR veya PATH. Sabit kullanıcı yolu ve local.properties içeriği okunmaz. Platform android-37 veya android-37.0 tanınır; Gradle daemon kriteri Java 25, bytecode hedefi 17 korunur.
- UnitTimeoutSeconds/AndroidTimeoutSeconds/LintTimeoutSeconds varsayılan 300; CommandTimeoutSeconds varsayılan 10 saniye. Aynı anda iki betik çalışması dosya kilidiyle engellenir. Otomatik sonsuz retry veya cihaz başlatma yoktur.
- Windows Job Object ve başlangıç kapısı, yalnızca bu çalıştırmanın PowerShell/Gradle/ADB istemcisi alt süreçlerini kapsar. Zaman aşımı/kapatmada o job temizlenir. Gradle --no-daemon ve --max-workers=2 kullanır; başka IDE/Java süreçleri ve mevcut ADB sunucusu sonlandırılmaz. Eksik ADB sunucusu otomatik kurulmaz/yeniden başlatılmaz.
- Android ön kontrolü: SDK/JDK/Wrapper, ADB version/devices, açılış, shell echo, paket yöneticisi, API/ABI, bellek, çözünürlük, AVD adı ve emulator sürüm/accel-check. -HostOnly cihazdan bağımsız kontroller içindir. İki cihaz varsa -Serial zorunludur.
- Android modu -PisolatedTests=true ile connectedUitestAndroidTest çalıştırır. Normal uygulama kimliği korunur; test hedefi com.sorumlulukasistani.app.testhost olur. Compose test activity/manifest bağımlılıkları debug yapılandırmasından devralınır. Şablon paket testi varyanta göre kesin beklenen kimliği doğrular; diğer assertion'lar kaldırılmadı.
- Timeout/hatalı Android çalıştırmasından sonra yalnızca ayrı .testhost ve .testhost.test süreçlerine sınırlı force-stop uygulanır. Normal uygulama verisi silinmez. AGP yalnızca ayrı test paketlerini kurup kaldırabilir.
- Ürün verisi içermeyen Room/DataStore fixture'ları korunur. Yeni AssetPersistenceTest, rastgele test veritabanını kapatıp yeniden açarak varlık/kategori/owner izolasyonunu doğrular; yalnızca kendi rastgele dosyasını temizler. Önceki 20 testle toplam 21 Android test metodu vardır.
- Raporlar yalnızca Git dışındaki build/local-tests/<çalıştırma>/ altında: stdout/stderr, environment.json, summary.json, JUnit XML kopyaları. .gitignore build/ dışlamasını korur; ekran görüntüleri eklenirse aynı dizine konulmalıdır. Raporlarda makine yolları/sentetik hata metinleri olabilir; public depoya veya issue'ya topluca eklemeyin.
- Gerçek JUnit testcase düğümleri üzerinden başarılı/başarısız/atlanan sayıları ve hata adı/nedeni hesaplanır. DTD/dış entity yasaktır; mükerrer rapor reddedilir. Eski raporlar yeni sonuç sayılmaz; yalnızca ilgili görev UP-TO-DATE ise önceki sonuç yeniden kullanılmış olarak işaretlenir.
- Environment, Infrastructure ve Timeout sonuçları başarı değildir. Kesin=false olan sayılar kısmi gözlemdir; toplam test başarısı olarak sunulmaz. Assertion ile çalıştırma hatası FailureKind üzerinden ayrılır. Lint issue severity bilgisi ayrı saklanır; lint başarısı sıfır uyarı demek değildir.
- Gereksiz test tekrarını Gradle'ın kendi görev girdisi/toolchain/kaynak takibi ve UP-TO-DATE mekanizması önler; ikinci bir kırılgan kaynak parmak izi cache'i kullanılmaz ve ignored kaynaklar taranmaz. UP-TO-DATE sonucu Reused olarak raporlanır; -Force bilinçli --rerun-tasks isteğidir ve pahalıdır. Android koşusu sessizce önceki başarıdan kabul edilmez. Kaynakları kaydedin; aynı proje üzerinde başka bir IDE/test koşusunu eşzamanlı çalıştırmayın.
- Hata özeti: scripts/show-test-diagnostics.ps1 -Run <çalıştırma-dizin-adı>. Yalnızca aynı aracın bir çalıştırmasına ait kısa/sansürlü Gradle hata satırlarını gösterir; genel ignored dosya erişimi değildir.

### İnceleme ve ölçümler
Mevcut sistem JUnit4 4.13.2, Compose test APIs, Espresso 3.7.0/AndroidX JUnit 1.3.0, Hilt ve in-memory Room kullanıyor. Robolectric/screenshot/coverage bağımlılığı eklenmedi; IDE UI Automator ekran okuması otomasyonun ön koşulu olmaktan çıkarıldı.
- AVD: API 37 Play Store x86_64, 6 vCPU, 2048 MB RAM, 1080x2400, GPU auto ve Quick Boot. Mevcut AVD/config/veriler değiştirilmedi.
- Ölçüm: host yaklaşık 7968 MB RAM, kontrol anında 1360 MB boş bellek, 12 mantıksal işlemci; Java 25.0.4.1, ADB 1.0.41 / platform-tools 37.0.3, emulator 37.3.10.0, accel-check 0, Android boot=1/API=37/ABI=x86_64. ADB shell ve paket yöneticisi bu ölçümde yanıt verdi.
- Kesin altyapı eksikleri: dış süreç zaman aşımı ve güvenilir sonuç ayrımı yoktu; normal debug paketiyle Activity testleri gerçek yerel tercihleri değiştirebiliyordu. SDK klasör adı yalnızca android-37 varsayıldığında kurulu android-37.0 yanlışlıkla eksik algılandı; düzeltildi.
- Önceki uiautomator exit 137 ve sonuçsuz enstrümantasyonun tek kök nedeni kanıtlanamadı. 137 süreç sonlandırmasını gösterir, tek başına OOM kanıtı değildir. Düşük boş bellek kaynak baskısını olası kılar; hypervisor/ADB kopması veya UIAutomation çakışması ayrıca kanıtlanmadı.
- Öneri: mevcut API 37 AVD'yi koruyun. İlave, ayrı API 35 AOSP/Google APIs (Play Store olmadan), x86_64, 720p, 2 vCPU/2 GB RAM test AVD'si oluşturulabilir. 8 GB host hâlâ sınırlıdır; otomatik test için daha fazla boş bellek veya fiziksel test cihazı gerekebilir. WHPX/BIOS/Windows ayarı betik tarafından değiştirilmez; accel-check başarısızsa yetkili kullanıcı bir kez yapılandırmalıdır.
- Resmi dayanaklar: [Emulator gereksinimleri](https://developer.android.com/studio/run/emulator), [donanım hızlandırma](https://developer.android.com/studio/run/emulator-acceleration), [AVD ayarları](https://developer.android.com/studio/run/managing-avds.html), [Gradle tek kullanımlık daemon](https://docs.gradle.org/current/userguide/gradle_daemon.html). --no-daemon gerektiğinde tek kullanımlık JVM oluşturabilir; job temizliği bunu da kapsar.

### Bu altyapının gerçek doğrulaması
- Öz test exit 0: PowerShell sözdizimi, başarılı/hatalı çıkış, timeout, job'a ait alt süreç temizliği, JUnit 1 başarılı/1 başarısız/1 atlanan sayımı ve adları, DTD reddi.
- İlk All kurulum denemesi: Unit/Lint/Android raporsuz Infrastructure (sırasıyla 32,7 / 14,3 / 39,7 saniye; exit 1). Bunlar test assertion sonucu değildir. İzole varyant yapılandırması düzeltilerek son sınırlı doğrulama başlatıldı.
- Son All çalışması: Unit Passed (46s), gerçek XML: 31 başarılı / 0 başarısız / 0 atlanan; Lint Passed (85,1s). Android Timeout (240,1s), yeni JUnit XML yok; test sayısı kesinleştirilemedi. All sonucu Infrastructure; toplam betik süresi yaklaşık 402s. Önceki 20 + yeni 1 testin çalıştığı/başarılı olduğu iddia edilmez.
- Timeout bütçesi bu denemede gerçekten uygulandı; host işinin süreçleri ve yalnızca ayrı test paketi için sınırlı cleanup çalıştı. Emülatör, kullanıcı uygulaması ve veriler sıfırlanmadı.
- Kısa teşhis/rapor okuma için ayrı IDE araç çağrısının yanıtı alınamadı; uzun tekrar döngüsü yapılmadı. Betik bütçesi, IDE/MCP çağrısının daha betik başlamadan beklemesini kapsayamaz. Aynı betikler bağımsız PowerShell terminalinde IDE ekran okumasına ihtiyaç duymadan kullanılabilir.
- WMI yerine yerel Windows bellek API'si kullanıldı. Son betik sürümüyle öz test exit 0 (10,2s): native bellek, PowerShell syntax, başarı/hatalı çıkış, timeout/alt süreç temizliği, XML sayıları/adları ve DTD reddi geçti. Tazelik filtresi toleranssızdır; ek bir kaynak cache'i yerine Gradle görev girdileri kullanılır. PS7 yürütmesi ayrıca doğrulanmadı.
- Son Git diff --check exit 0 (yalnızca LF/CRLF bilgilendirmesi); status incelendi, test raporları listede yok. .gitignore build/ kuralı korunur. Ek check-ignore araç çağrısı RPC zaman aşımına uğradı; yeni bir başarılı CLI doğrulaması sayılmadı. Markdown taraması kişisel yol/e-posta eşleşmesi vermedi. IDE .ps1 tam metin okumasını MIME nedeniyle desteklemedi; bu oturumda yazılan betik içerikleri incelendi, disk sözdizimi öz testle doğrulandı.
- Kalan: mevcut düşük kaynaklı API 37 ortamında 21 Android testinin bitirilmesi; önerilen ayrı hafif test AVD'si/ek boş RAM sağlandıktan sonra yalnızca Android modu çalıştırılmalıdır. Kullanıcının manuel ürün testi yapması gerekmez; bir kez SDK/JDK/AVD/sanallaştırma ortamını hazır etmesi gerekebilir.



## Aşama 4 — hazır emülatörde sonuçlanmayan test denemesi, 12.12.2026
- Kullanıcı emulator-5554 device durumunu bildirdi. connectedDebugAndroidTest emülatörü Medium_Phone_API_37.0(AVD) - 17 olarak gördü ve Running tests on devices mesajına ulaştı.
- .\gradlew.bat :app:connectedDebugAndroidTest --console=plain çalıştırıldı. Görev yaklaşık 12 dakika (722 saniye) boyunca sonuç üretmedi; uzun sorun giderme döngüsüne girmemek için durduruldu. Shell durumu killed/exit 1; bu, bir test assertion hatası veya normal tamamlanmış Gradle sonucu değildir.
- 20 Android testi için doğrulanmış sonuç elde edilemedi. Kaçının başladığı/tamamlandığı veya başarılı/başarısız/atlandığı belirlenemedi; 20 test başarılı olarak raporlanmaz.
- Ekran hiyerarşisi okuması uiautomator dump exit 137 ile başarısız oldu. Ekran görüntüsü alınabildi, odak NexusLauncherActivity/ana ekrandaydı. Uygulama simgesine dokunma girişimi varlık ekranını göstermedi. Mevcut APK için am start çağrısının araç yanıtı da alınamadı.
- Ekleme, düzenleme, silme, arama ve filtreleme akışları görsel olarak doğrulanamadı. Nedenin uygulama kodu mu cihaz/araç çalışma durumu mu olduğu kanıtlanmadı; varsayımsal kod düzeltmesi yapılmadı.
- Ürün/test kodu değişmedi. Önceki 31 başarılı JVM testi, derleme, lint ve güvenlik kontrolleri tekrarlanmadı. Yalnızca TESTING ve DEVELOPMENT_STATUS güncellendi.
- Emülatör yeniden başlatılmadı; Wipe Data, commit/push veya Aşama 5 geliştirmesi yapılmadı.
Aşağıdaki cihaz yokluğu kayıtları önceki denemelere aittir.

## Aşama 4 — son cihaz doğrulama denemesi, 12.12.2026
- Ürün/test kodu değişmedi. Önceki başarılı assembleDebug, 31 JVM testi ve lint gereksiz yere tekrar çalıştırılmadı.
- IDE cihaz kontrolü No running devices found döndürdü. ADB sorgusunun araç yanıtı alınamadı; uzun sorun giderme, emülatör başlatma/yeniden başlatma veya Wipe Data uygulanmadı.
- .\gradlew.bat :app:connectedDebugAndroidTest --console=plain bir kez çalıştırıldı. Exit 1, BUILD FAILED in 5s; neden DeviceException: No connected devices! Bağımlı derleme görevleri UP-TO-DATE.
- 20 Android testinin hiçbiri yürütülmedi: 0 başarılı test sonucu, test assertion başarısızlığı yok, 20 çalıştırılamayan test. Bu durum testlerin framework tarafından skipped olarak yürütüldüğü anlamına gelmez.
- Varlık ekleme/düzenleme/silme/arama/filtreleme görsel kontrolü cihaz yokluğu nedeniyle yapılmadı. Kritik çalışma zamanı hatası bulunmadığı iddia edilmez; cihaz doğrulaması bekliyor.
- git diff --check exit 0. git status --short ve git diff --stat tamamlandı; şema/ignore/manifest/backup dosyaları değişiklik listesinde yok. LF/CRLF bilgilendirme uyarısı dışında whitespace hatası yok.
- Kaynak ve Markdown gizli bilgi/yerel yol/e-posta desen taraması eşleşme vermedi. Commit/push veya Aşama 5 geliştirmesi yok.
Aşağıdaki Aşama 4 kayıtları önceki geliştirme çalışmasının sonuçlarıdır.

## Aşama 4 — 12.12.2026
- AssetFormTest (7 yeni JVM testi): 11 türün kayıpsız dönüşümü, her türde zorunlu alanlar, boş değerlerin tahmin edilmemesi, strict tarih/artık yıl, Türkçe kesin para/ISO basamakları/taşma, model koşulları, null isteğe bağlı alanlar ve ad sınırı.
- AssetsScreenTest (3 yeni Android testi): gerçek in-memory Room üzerinde çoklu oluşturma/arama/filtre/düzenleme/onaylı silme; kayıt hatası/yeniden deneme/tekrar tıklama; SavedStateHandle taslak kimliği ve beklenen sürümün korunması/eski güncellemenin reddi.
- RoomRepositoryTest'e aynı oluşturma isteğinin etkisiz tekrarı, aynı isimli farklı kimlikler, atomik yaşam kategorisi, kullanıcı izolasyonu ve geçersiz ilişkide rollback testi eklendi. Önceki geçmiş koruma ve ilişki testleri korunur.
- Mevcut toplam kaynak envanteri: 31 JVM, 20 Android testi. Cihaz testi çalıştırılmadan başarılı sayılmaz.
- Birleşik komut: .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest --console=plain
- İlk çalışma exit 0, BUILD SUCCESSFUL, 2m45s (93 görev, 37 çalıştı/56 güncel).
- Gizli plaka alanının boşluklarını da aynen koruma düzeltmesinden sonra son çalışma exit 0, BUILD SUCCESSFUL, 59s (93 görev, 20 çalıştı/73 güncel). 31 JVM testi ayrı ayrı PASSED, 0 başarısız. Android test APK'sı önceki çalışmada derlendi; son görev UP-TO-DATE.
- IDE studio_ui_state cihaz kontrolü: No running devices found. ADB sorgusunun araç yanıtı alınamadı; uzun başlatma/bağlantı denemeleri yapılmadı. connectedDebugAndroidTest çalıştırılmadı. 20 Android testi bu yeni kaynakta başarılı olarak raporlanmaz.
- Yeni ekranların gerçek cihaz görsel/klavye/tarih seçici/açık-koyu tema/rotasyon/TalkBack/büyük yazı kontrolü bekliyor. Önceki aşamanın emülatör sonuçları yeni ekranların doğrulaması değildir.
- Yeni şema/migration yok. Protobuf/JDK Unsafe uyarısı görüldü; lint görevinin başarısı sıfır uyarı iddiası değildir.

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
