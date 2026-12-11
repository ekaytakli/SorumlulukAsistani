# Sorumluluk Asistanı
Türkiye'deki kişisel, idari ve finansal sorumlulukları yaşam profiline göre takip etmeyi amaçlayan ücretsiz, reklamsız Android uygulaması.

## Mevcut kapsam
Bu sürüm Aşama 3 onboarding ve yaşam profili akışını, ayrıca Aşama 2 veri altyapısını içerir: Hilt, beş sekmeli Navigation Compose, kalıcı açık/koyu/sistem teması, Room v1, DataStore, tipli domain modelleri ve repository/use case katmanları. Ürün henüz kullanıma/yayına hazır değildir. Ekranlar geliştirme durumunu açıkça gösterir; sahte varlık veya ödeme içermez.
Varlık yönetimi ekranları, kural motoru, bildirim gönderimi, hesap ve bulut senkronizasyonu henüz uygulanmadı. Tam durum: DEVELOPMENT_STATUS.md.

## Ortam ve çalıştırma
Android Studio'da kök dizini açın, Gradle sync yapın, Android SDK 37'yi kurun. Gradle JDK ayarı gradle/gradle-daemon-jvm.properties ile uyumlu olmalıdır.
İncelenen ortam: Windows 11, Gradle 9.6.0, AGP 9.5.3, launcher JDK 26.0.1; daemon kriteri Java 25. JVM bytecode hedefi 17.
Minimum SDK 26: java.time desteği ve bağımlılıklarla uyumlu sade tarih altyapısı için mevcut değer korundu. Android 8 öncesi cihazlar desteklenmez.
Version catalog bağımlılıkları tek yerde yönetir. AGP'nin yerleşik Kotlin desteği korunur; ayrıca kotlin-android uygulanmaz.
Run > app ile cihazda çalıştırın. Firebase dosyası olmadan altyapı açılır. Cihazda rastgele misafir UUID'si ve tercihler saklanır. Room veri erişim API'leri hazırdır; yaşam profili ilk açılışta oluşturulur; ayrıntılı varlık giriş ekranları Aşama 4'te gelecektir. Veri cihaz dışına gönderilmez.

## Kontroller
PowerShell:
```
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```
Son komut bağlı cihaz/emülatör gerektirir. Gerçek sonuçlar TESTING.md içinde tutulur.

## Public repository güvenliği
Yerel SDK yolu içeren local.properties, ortam dosyaları, Firebase yapılandırmaları ve imzalama anahtarları Git dışında tutulur. Kendi SDK yolunuzu Android Studio ile oluşturun. Gradle Wrapper ve kaynak dosyaları depoda kalmalıdır.
İnceleme sonucu ve erişilemeyen dosyalar SECURITY_REVIEW.md içinde açıklanmıştır. .gitignore önceden izlenen dosyaları veya Git geçmişini temizlemez. İlk commit öncesinde staged dosya adlarını ve içeriğini yerel olarak inceleyin; gizli değerleri rapor veya issue içine yapıştırmayın.

## Dış kurulum
Firebase ve OAuth adımları FIREBASE_SETUP.md içindedir. Yönetici paneli henüz uygulanmadı; ADMIN_PANEL.md tasarım ve kurulum gereksinimlerini açıklar.
Üretim resmi kural verisi bulunmaz. DATA_SOURCES.md doğrulama politikasını tanımlar.
Tema DataStore'da kalıcı saklanır. Okuma/yazma hatası veri sıfırlamadan kullanıcıya gösterilir. Room v1 şeması app/schemas altında sürüm kontrolüne dahil edilmelidir; destructive migration yoktur. Para Long minor/ISO, zaman LocalDate/Instant ve Europe/Istanbul ile modellenir. Ayrıntılar DATABASE.md içindedir.
Android yedekleme ve cihaz aktarımı tüm uygulama veri alanları için dışlandı; uygulamayı kaldırmak yerel verileri kaybettirir. Firebase bağlantısı henüz bulunmaz.
