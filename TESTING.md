# Test ve doğrulama kaydı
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
