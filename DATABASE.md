# Yerel veri tasarımı — henüz uygulanmadı
Room şema v1 planı:
- UserProfile/LifeProfile: yerel sahiplik alanı ve seçili kategoriler.
- Asset: UUID, sahip kimliği, kategori, ad, updatedAt, tombstone. Tür özellikleri doğrulanmış tipli ayrıntı tablolarında.
- Responsibility: deterministik occurrenceKey unique index; assetId ilişkisi, ruleId/version, dueDate nullable, durum, snoozedUntil ve kaynak doğrulama alanları.
- Payment: sorumluluk ilişkisi, gerçekleşen tutar Long minor + currency, tarih; tamamlanma kaydından ayrıdır.
- CompletionRecord: kullanıcının beyan ettiği tamamlanma zamanı.
- Rule/OfficialSchedule: kişisel veri içermeyen doğrulanmış katalog önbelleği.
- NotificationRecord: occurrence + offset benzersizliği.
- SyncMetadata: sahip, remote revision, bekleyen işlem ve tombstone.
Varlık silme gelecekteki işlemleri iptal eder; ödeme/geçmiş cascade silinmez.
Şema export sürüm kontrolüne alınacak. Destructive migration kullanılmayacak. İlk migration ancak şema değişince gerçek önceki şema ile test edilecek.
Şu anda veritabanı açılmıyor ve kişisel veri kaydı yok.
