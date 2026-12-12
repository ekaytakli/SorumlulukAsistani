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
- Yerel testleri scripts/run-tests.ps1 ile yürütün: -Mode Unit|Android|Lint|All. Android için -Serial ile tek cihaz seçin. Önce scripts/check-test-environment.ps1 -RequireDevice kullanın; ortam hazır değilse uzun tekrar döngüsüne girmeyin.
- Test altyapısı değiştiğinde scripts/test-test-infrastructure.ps1 öz testlerini çalıştırın. Yeni test bağımlılığı eklemek yerine mevcut JUnit/Compose/Room altyapısını koruyun.
- Betikler ayrı uitest varyantını (.testhost paketi) kullanır. Kullanıcının normal uygulamasında test/pm clear/uninstall yapmayın. Wipe Data, kill-server, global Java süreçlerini öldürme ve emülatör yeniden başlatma uygulamayın. AGP yalnızca ayrı test paketi ve sentetik fixture dosyalarını yönetebilir.
- build/local-tests altındaki summary.json ve JUnit XML gerçek sonuç kaynağıdır. Timeout/Environment/Infrastructure sonucu test başarısı değildir; kısmi sayıları nihai toplam olarak göstermeyin. Cache ile kullanılan sonucu yeniden çalıştırılmış gibi raporlamayın; -Force yalnızca gerekçeli tekrar içindir.
- Rapor, ekran görüntüsü ve yerel günlükleri yalnızca Git dışındaki build/local-tests altında tutun. TESTING.md ve DEVELOPMENT_STATUS.md sonuçlarını güncelleyin; IDE ekran okumasını test doğrulamasının ön koşulu yapmayın.
- Canlı dağıtım ve ücretli hizmet için kullanıcı onayı gerekir.
