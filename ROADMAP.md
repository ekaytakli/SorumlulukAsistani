# Ürün geliştirme planı
Her aşamanın çıkış kapısı: derleme, ilgili anlamlı testler, hata düzeltme ve durum güncellemesi.
1. Altyapı: ortam incelemesi, version catalog, Hilt, beş sekmeli Navigation Compose, tasarım sistemi ve temalar.
2. Veri: domain modelleri, Room DAO/ilişkiler/indeksler, repository/use case, şema export ve migration testleri, DataStore tercihleri.
3. Onboarding: misafir başlangıcı, 11 yaşam kategorisi, koşullu sorular, atlama ve profil güncelleme.
4. Varlıklar: çoklu araç/gayrimenkul ve diğer dokuz kategori; doğrulamalı formlar, CRUD, geçmişi koruyan silme.
5. Kurallar: tip güvenli veri şeması, uygulanabilirlik, takvim/tekrar/taksit, idempotent üretim ve regresyon testleri.
6. Ana ekranlar: gerçek Room akışlarıyla dashboard, takvim/filtreler, ödeme istatistikleri, detaylar ve erişilebilir grafik.
7. Bildirim: izin/kanal, WorkManager 30/7/1 gün, tekrar önleme, erteleme/iptal, detay bağlantısı.
8. Firebase: Credential Manager + e-posta, doğrulama/sıfırlama, aktarım onayı, kullanıcı izolasyonu, katalog cache, çakışma/tombstone ve Emulator testleri.
9. Yönetim: ayrı admin-panel dizininde güvenli kural editörü; taslak, önizleme, yayımlama, geçmiş/geri alma; sunucu claims ve rules.
10. Yayın: gerçek cihaz/UI/migration/security testleri, erişilebilirlik, ikon, release optimizasyonu, gizlilik metinleri ve Play kontrolü.

## Öncelikli sonraki iş
Aşama 4 varlık yönetimi kodu eklendi; gerçek doğrulama sonuçları DEVELOPMENT_STATUS.md ve TESTING.md içinde tutulur. Bir sonraki ürün kapsamı Aşama 5 kural motorudur; ayrıca talimat olmadan başlanmaz.
