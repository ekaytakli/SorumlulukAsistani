# ResponsibilityRuleEngine — uygulanacak sözleşme
UI/Room/Firebase'den bağımsız deterministik domain servisi.
Girdi: yaşam profili, tipli varlıklar, kullanıcı tarihleri, yıl, yayımlanmış doğrulanmış kurallar ve mevcut geçmiş.
Tarih türleri: FIXED_OFFICIAL_DATE, USER_SPECIFIC_DATE, RECURRING_DATE, CONDITIONAL_DATE, UNCONFIRMED_DATE.
Katalog şeması: id/version, kategori, geçerlilik yılı, izin verilen koşul operatörleri, tarih stratejisi, başlangıç/son tarih, tutar yöntemi, tekrar, kaynak URL, doğrulama tarihi, aktiflik ve yayın durumu.
Uzaktan çalıştırılabilir kod kabul edilmez. Bilinmeyen operatör ve geçersiz tarih reddedilir.
Kimlik: varlık + kuralın sabit kimliği + dönem. Versiyon kimliğe dahil edilmez; gelecekteki aynı kayıt güncellenir, tamamlanan korunur.
Eksik veri NEEDS_INFORMATION; doğrulanmamış resmi tarih UNCONFIRMED olur, kesin tarih bildirimi üretilmez.
Ay sonu tekrarları ilk plan tarihine sabitlenir; 31 Ocak → Şubat sonu → 31 Mart. Yıl geçişi ve artık yıl test edilir.
Kira/işletme muafiyetleri doğrulanmış ilgili yıl kuralları olmadan kesin yükümlülük oluşturmaz.
Bu oturumda motor veya üretim kural verisi eklenmedi.
