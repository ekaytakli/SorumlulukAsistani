# Firebase kurulumu — henüz entegrasyon yok
1. Kullanıcının sahip olduğu Firebase projesine Android paketini com.sorumlulukasistani.app olarak kaydedin.
2. Gerçek google-services.json dosyasını app dizinine indirin; sahte dosya oluşturmayın.
3. Authentication e-posta/şifre ve Google sağlayıcılarını açın. Gerçek debug/release SHA-1 ve SHA-256 parmak izlerini kaydedin.
4. Credential Manager için doğru Web OAuth client ID ve Firebase token akışını yapılandırın.
5. SDK/BOM ve koşullu google-services eklentisi entegrasyon aşamasında eklenecek; dosya yokken misafir çalışma korunacak.
6. Firestore bölgesi/maliyetlerini kullanıcı ile kararlaştırın. Bu oturumda proje, veritabanı veya ücretli servis açılmadı.
7. Rules ve Emulator testleri tamamlanmadan üretime dağıtmayın. Kullanıcı verileri users/{uid} altında; merkezi katalog ayrı.
8. Yönetici custom claim yalnızca güvenilir Admin SDK ortamından verilir; istemciye servis hesabı anahtarı konmaz.

Senkronizasyon tasarımı: açık misafir aktarım onayı, hesap başına yerel veri alanı, tombstone, revision tabanlı çakışma ve kullanıcıya görünür çözüm. Sessiz last-write-wins veri kaybı kabul edilmez.
E-posta doğrulama/sıfırlama, yeniden kimlik doğrulamalı hesap silme, offline outbox ve retry henüz uygulanmadı.
