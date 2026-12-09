# Mimari
Tek app modülü, feature tabanlı paketler. Bu aşamada gereksiz boş modül oluşturulmadı.
- MainActivity: Android giriş noktası ve lifecycle-aware StateFlow koleksiyonu.
- navigation: beş sekmeli NavHost, singleTop, saveState/restoreState.
- feature/profile/AppViewModel: tema oturum durumu; SavedStateHandle.
- domain/model: ThemeMode; domain/usecase: Clock üzerinden test edilebilir tarih biçimleme.
- di: singleton İstanbul Clock sağlayıcısı.
- ui/theme: mevcut tema paketi, mavi Material 3 açık/koyu paletleri.
Domain yalnızca Kotlin/Java ve javax.inject kullanır. Room/Firebase bağımlılığı yoktur.
Veri katmanı sonraki aşamada repository sözleşmelerini uygulayacaktır. ViewModel veritabanı veya Firebase bilmeyecektir.
Hilt kurulumu: https://dagger.dev/hilt/gradle-setup
KSP: https://dagger.dev/dev-guide/ksp.html
