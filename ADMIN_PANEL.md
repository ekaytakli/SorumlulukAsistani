# Yönetici paneli — tasarım, uygulama yok
Aşama 9'da ayrı admin-panel dizininde TypeScript + React + Vite önerilir: tipli form doğrulama, küçük dağıtım ve Firebase SDK uyumu.
Şu anda çalıştırılabilir panel veya sunucu bulunmaz.
Plan: Firebase Auth giriş, sunucu tarafından atanmış admin claim, taslak editörü, kaynak/yıl/doğrulama zorunluluğu, önizleme, yayın, pasifleştirme, değişmez versiyon geçmişi ve yeni versiyon olarak geri alma.
Yayın işlemi güvenilir sunucu transaction'ı ile yetki/şema doğrulaması ve audit kaydı oluşturmalı.
Firestore rules istemcinin yayımlanmış kataloğa doğrudan yazmasını engellemeli; UI yetki kontrolü tek başına yeterli değildir.
Panel kişisel users alt koleksiyonlarına erişmeyecek.
Kurulum dış gereksinimleri: gerçek Firebase projesi, OAuth sağlayıcı, güvenilir sunucu yetkisi, Emulator Suite; üretim dağıtımı ayrı kullanıcı onayına tabidir.
