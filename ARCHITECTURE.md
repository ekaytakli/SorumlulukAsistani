# Mimari
Aşama 4: feature/assets altında AssetForm (tipli model adaptörü/doğrulama), AssetsViewModel ve AssetsScreen bulunur. ViewModel yalnızca ObserveAssetWorkspace/AddAsset/UpdateAsset/DeleteAsset use case'lerini çağırır. Workspace akışı DataStore misafir kimliği üzerinden Room varlık ve yaşam profili akışlarını birleştirir; kimlik değişirse eski form kapanır. Profil sekmesi güncel Room kategorilerini gösterir, düzenlemeye de bu seçimler aktarılır.
Form kimliği, sahibi, ilk oluşturma/beklenen updatedAt, alanlar, arama, filtre ve ekran durumu SavedStateHandle'da korunur. Başarısız kayıt taslağı silmez. Ekran rotasyonu/Activity restore desteklenir; force-stop veya görev silmede kaydedilmemiş taslak garantisi yoktur. Kaydedilmemiş değişiklikler için geri ve sekme değiştirme onayı, kayıt sırasında tekrar tıklama/ayrılma koruması vardır.
Aşama 3 — 12.12.2026: feature/onboarding altında OnboardingViewModel, OnboardingHost ve kaydırılabilir karşılama/seçim/koşullu özet ekranları eklendi. Profil sekmesi gerçek kategori listesini gösterir.
ManageLifeProfile mevcut repository'leri koordine eder; Hilt singleton Mutex eşzamanlı kayıtları sıraya alır. Room transaction önce, DataStore tamamlandı bayrağı sonra yazılır. İkinci yazma hatasında Room verisi korunur, yeniden deneme idempotenttir. Bayrak true/Room profil eksikse aynı UUID ile eksik profil güvenle oluşturulur; mevcut kategoriler silinmez.
Onboarding tamamlanması ayrı UI dalıdır; eski wizard geri yığınında tutulmaz. Düzenleme sırasında beş sekmeli navigasyon SaveableStateHolder ile saklanır.
Taslak seçim, adım ve düzenleme modu SavedStateHandle'dadır: rotasyon/Activity yeniden oluşturulmasında korunur; sistem saved-state verdiğinde süreç yeniden oluşturulmasında da geri gelebilir. Force-stop/görev silme gibi saved-state garantisi olmayan kapanışlarda kaydedilmemiş taslak garanti edilmez. Kalıcı Room seçimleri başlangıçta tekrar okunur.
Saklama/geri yükleme hatasında teknik istisna kullanıcıya gösterilmez; hata ve tekrar dene vardır. Tema için mevcut AppViewModel ve sistem çubuğu düzeltmesi korunmuştur.

Tek app modülü, feature tabanlı katmanlar. Aşama 2 (10.12.2026).
- domain/model: doğrulamalı modeller, Long/ISO Money, 11 sealed AssetDetails, katalog ve yerel tercihler. Android/Room/Firebase bağımlılığı yoktur; Kotlin/Java, coroutines Flow, javax.inject ve tipli serialization kullanılır.
- domain/repository: RecordsRepository, CatalogRepository, PreferencesRepository sözleşmeleri.
- domain/usecase: varlık ekle/güncelle/sil/listele; tercih izle/tema kaydet; İstanbul tarihi.
- core/database: Room entities, RecordsDao, DateConverters ve AssistantDatabase v1.
- data/mapper: domain–entity dönüşümü ve sürümlü/izinli AssetDetails JSON codec.
- data/repository: yerel transaction, kullanıcı scope, geçmiş koruma, yerel revizyon/tombstone. Katalog yalnızca yerel depolama.
- data/local: singleton DataStore üzerinde atomik tercih işlemleri.
- di: singleton Room, DataStore/repository bağları ve İstanbul Clock.
- feature/profile/AppViewModel: use case ile Loading/Ready/Error, tekrar deneme, tema kaydı. Doğrudan Room/DataStore veya Firebase çağırmaz.
- MainActivity: lifecycle-aware StateFlow koleksiyonu; tercihler okunmadan ana ekranı göstermeme, hata halinde veri sıfırlamadan yeniden deneme.
- navigation: mevcut beş sekmeli NavHost, saveState/restoreState.
- ui/theme: mevcut mavi Material 3 açık/koyu paletleri.

Room kişisel kayıtların, DataStore cihaz tercihlerinin tek yerel doğruluk kaynağıdır. UI kopyası StateFlow'dan türetilir. IO işlemleri Room suspend API/IO dispatcher veya DataStore'un kendi scope'u üzerinde çalışır.
Kişisel repository API'leri owner UUID ister; bileşik FK ve owner filtreleri farklı kullanıcı ilişkilerini engeller. Bu cihaz içi veri kapsamlamasıdır; gelecekte Firebase güvenlik kurallarının yerine geçmez.
DAO'lar data/DI ve testler içindir; presentation katmanı bunları kullanmamalıdır. Doğrulama domain/mapper/repository sınırında yapılır. ham SQL'e doğrudan dış girdi gönderilmez.
Kayıt bazlı optimistic güncelleme ve sync metadata gelecekteki senkronizasyon için temeldir; henüz outbox ağ gönderimi, çakışma birleştirme veya hesap geçişi uygulanmadı.

Veri modelindeki tipli JSON tercihinin gerekçesi ve migration sözleşmesi DATABASE.md içinde. Hilt/KSP korunur; Room şema konumu KSP room.schemaLocation ile app/schemas olarak belirlenir.
Kullanılan kararlı Room/DataStore/coroutines sürümleri sürüm sorgusuyla seçildi. Serialization 1.9.0 mevcut 2.2.10 compiler plugin ile uyumlu sürüm olarak sabitlendi; yeni sürüm zorunluluğu olmadan Kotlin araç zinciri değiştirilmedi.

Kaynaklar:
- https://dagger.dev/hilt/gradle-setup
- https://developer.android.com/training/data-storage/room/migrating-db-versions
- https://developer.android.com/topic/libraries/architecture/datastore

Kapsam dışı: otomatik kural değerlendirme, WorkManager bildirimi, Firebase ve yönetici paneli. Bu aşamadaki entity ve katalog modelleri bu işlevlerin uygulanmış olduğu anlamına gelmez.
