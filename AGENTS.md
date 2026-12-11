# Geliştirme kuralları
Önce DEVELOPMENT_STATUS.md ve ROADMAP.md okuyun.
- Türkçe, tr-TR, Europe/Istanbul, TRY kullanın.
- Git commit mesajları Türkçe olmalıdır; Conventional Commits ön ekleri korunabilir.
- Tek app modülünde feature paketleri; presentation → domain, data → domain. Domain Android, Room ve Firebase içermez.
- ViewModel doğrudan Room/Firebase çağırmaz. Repository ve use case kullanın.
- Room kişisel verilerin yerel doğruluk kaynağı olacaktır. Hilt ve lifecycle-aware Flow kullanın.
- Para: Long kuruş ve ISO para birimi; bilinmeyen tutar null. Farklı para birimlerini toplamayın.
- Kural kimlikleri deterministik; yeniden üretimde tamamlanan geçmiş ve ödemeler korunur.
- Resmi tarih uydurmayın veya eski yılı taşımayın; kaynak, geçerlilik ve doğrulama gereklidir.
- Misafir verilerini aktarım onayı olmadan buluta göndermeyin. Hesap değişiminde izolasyon sağlayın.
- Sahte anahtar, kişisel demo veri, destructive migration ve hassas log eklemeyin.
- IDE read/write araçlarıyla kullanıcı değişikliklerini koruyun.
- Her aşamada derleme, ilgili test ve lint çalıştırın; gerçek sonucu durum belgelerine yazın.
- Canlı dağıtım ve ücretli hizmet için kullanıcı onayı gerekir.
