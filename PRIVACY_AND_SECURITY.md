# Gizlilik ve güvenlik
Aşama 3 (12.12.2026): hesap, Firebase, ağ istemcisi ve analitik yoktur. Tema, uygulama tercihleri ve rastgele yerel misafir UUID'si DataStore'da saklanır. Aşama 3'te yaşam kategorileri aynı yerel UUID üzerinden Room'da saklanır; kapsamlı varlık giriş ekranları henüz bulunmaz. Veriler cihaz dışına gönderilmez ve hassas kayıtlar loglanmaz.
Planlanan ürün: minimum veri, yerel Room, açık onayla hesap senkronizasyonu. T.C. kimlik numarası, kart/banka şifresi ve belge görseli istenmez.
AndroidManifest allowBackup=false. backup_rules.xml ve data_extraction_rules.xml içinde tüm standart/cihaz korumalı root/file/database/sharedpref ve external veri alanları hem bulut hem cihaz aktarımı için dışlandı; Room WAL/SHM ve files/datastore tercihleri de kapsanır. Köklenmiş cihaz veya üreticiye özgü aktarım araçları için mutlak koruma iddia edilmez; gerçek cihaz backup/D2D denemesi henüz yapılmadı.
Room/DataStore Android uygulama özel depolama alanını kullanır; uygulama düzeyinde ek veritabanı şifrelemesi eklenmedi. Bozuk tercih dosyası sessizce yenilenmez, UI hata ve tekrar dene gösterir. Varlık silme geçmişi koruyan mantıksal silmedir; tüm kişisel verileri silme özelliği değildir. Uygulamayı kaldırma veya sistemden veriyi temizleme yerel verileri kaybettirir.
Kullanıcı izolasyonu owner filtreleri ve bileşik FK ile desteklenir. API caller'ı owner UUID'sini doğru kapsamlamalıdır; bu yerel temel gelecekte sunucu kimlik doğrulaması ve Firestore rules yerine geçmez. Bulut aktarımı, hesap değiştirme ve kullanıcı onay akışı henüz uygulanmadı.
Firebase rules, kullanıcı sahiplik kontrolü, sunucu yönetici claim, TLS, log redaksiyonu, yeniden doğrulamalı hesap silme ve tombstone zorunludur.
Bildirimlerde kilit ekranı içeriği özel tutulmalı. Exact alarm izni istenmemeli.
## Gizlilik politikası taslağı
Sorumluluk Asistanı yaşam profiliniz ve eklediğiniz varlıklarla takip kayıtları oluşturmayı amaçlar. Misafir verileri cihazda, hesap senkronizasyonunu seçenlerin verileri ilgili bulut hesabında saklanacaktır. Reklam ve analitik paylaşımı yapılmayacaktır. Yerel silme ile bulut hesabı silme ayrı işlemlerdir.
## Kullanım koşulları taslağı
Uygulama takip aracıdır. Tamamlanma ve ödeme işaretleri kullanıcının beyanıdır; kurum işlemini doğrulamaz. Bildirim teslimi ve kesin saati garanti edilmez. Resmi kaynağı ve kişisel uygulanabilirliği kontrol edin.
Bu metinler üretim politikası değildir. Veri sorumlusu/iletişim, saklama süresi, yurtdışı aktarım ve KVKK başvuru süreçleri gerçek işletme bilgileriyle hukuk uzmanı tarafından tamamlanmalıdır.
