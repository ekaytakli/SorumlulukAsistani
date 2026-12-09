# Gizlilik ve güvenlik
Mevcut altyapı: hesap, ağ istemcisi, kişisel veri toplama ve analitik içermez. Geçici tema tercihi uygulama state'inde tutulur.
Planlanan ürün: minimum veri, yerel Room, açık onayla hesap senkronizasyonu. T.C. kimlik numarası, kart/banka şifresi ve belge görseli istenmez.
Aşama 2'den önce kişisel veritabanı ve DataStore için Android bulut/cihaz aktarım yedekleme dışlamaları yapılmalı; mevcut şablon henüz kişisel veri saklamıyor.
Firebase rules, kullanıcı sahiplik kontrolü, sunucu yönetici claim, TLS, log redaksiyonu, yeniden doğrulamalı hesap silme ve tombstone zorunludur.
Bildirimlerde kilit ekranı içeriği özel tutulmalı. Exact alarm izni istenmemeli.
## Gizlilik politikası taslağı
Sorumluluk Asistanı yaşam profiliniz ve eklediğiniz varlıklarla takip kayıtları oluşturmayı amaçlar. Misafir verileri cihazda, hesap senkronizasyonunu seçenlerin verileri ilgili bulut hesabında saklanacaktır. Reklam ve analitik paylaşımı yapılmayacaktır. Yerel silme ile bulut hesabı silme ayrı işlemlerdir.
## Kullanım koşulları taslağı
Uygulama takip aracıdır. Tamamlanma ve ödeme işaretleri kullanıcının beyanıdır; kurum işlemini doğrulamaz. Bildirim teslimi ve kesin saati garanti edilmez. Resmi kaynağı ve kişisel uygulanabilirliği kontrol edin.
Bu metinler üretim politikası değildir. Veri sorumlusu/iletişim, saklama süresi, yurtdışı aktarım ve KVKK başvuru süreçleri gerçek işletme bilgileriyle hukuk uzmanı tarafından tamamlanmalıdır.
