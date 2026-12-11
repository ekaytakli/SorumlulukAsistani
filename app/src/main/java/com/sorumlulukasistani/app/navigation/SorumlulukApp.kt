package com.sorumlulukasistani.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.sorumlulukasistani.app.domain.model.ThemeMode
import com.sorumlulukasistani.app.feature.onboarding.presentation

private enum class Destination(val label: String, val icon: ImageVector) {
    HOME("Ana Sayfa", Icons.Default.Home),
    CALENDAR("Takvim", Icons.Default.DateRange),
    PAYMENTS("Ödemeler", Icons.AutoMirrored.Filled.List),
    ASSETS("Varlıklarım", Icons.Default.Place),
    PROFILE("Profil", Icons.Default.AccountCircle)
}

/** Altyapı ekranı; gerçek veri işlevleri tamamlanana kadar ürün verisi göstermez. */
@Composable
fun SorumlulukApp(today: String, theme: ThemeMode,
    categories: Set<com.sorumlulukasistani.app.domain.model.AssetCategory> = emptySet(), onEditProfile: (() -> Unit)? = null,
    onThemeChange: (ThemeMode) -> Unit) {
    val controller = rememberNavController()
    val entry by controller.currentBackStackEntryAsState()
    Scaffold(
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = entry?.destination?.route == destination.name,
                        onClick = {
                            controller.navigate(destination.name) {
                                popUpTo(controller.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(controller, startDestination = Destination.HOME.name, modifier = Modifier.padding(padding)) {
            Destination.entries.forEach { destination ->
                composable(destination.name) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Text("Sorumluluk Asistanı", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary)
                        Text(destination.label, style = MaterialTheme.typography.headlineMedium)
                        when (destination) {
                            Destination.HOME -> {
                                Text("Merhaba! • $today")
                                ElevatedCard(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("Hayatın sorumlulukları, tek yerde", style = MaterialTheme.typography.titleLarge)
                                        Text("Araçlarınız, eviniz ve günlük yaşamınız için kişisel takip alanınız.")
                                    }
                                }
                                Text("Geliştirme aşaması", style = MaterialTheme.typography.titleMedium)
                                Text("Yaşam profilin kaydedildi. Ayrıntılı varlık ekranları ve otomatik sorumluluk üretimi sonraki aşamalarda eklenecek.")
                            }
                            Destination.CALENDAR -> Text("Takvim ve güne ait sorumluluklar, yerel veri katmanı tamamlandığında burada gösterilecek.")
                            Destination.PAYMENTS -> Text("Ödeme kaydı ve istatistikler henüz hazır değil. Uygulama gerçek ödeme işlemi gerçekleştirmeyecek.")
                            Destination.ASSETS -> Text("Çoklu araç, gayrimenkul ve diğer yaşam kategorilerinin ekleme formları sonraki aşamada geliştirilecek.")
                            Destination.PROFILE -> {
                                Text("Yerel başlangıç • Hesap bağlantısı yok")
                                Text("Tercihler ve rastgele yerel misafir kimliği yalnızca bu cihazda saklanır. Bulut bağlantısı yok.")
                                Text("Misafir kullanıcı", style = MaterialTheme.typography.titleMedium)
                                Text("Yaşam profilin: ${categories.size} kategori")
                                categories.sortedBy { it.ordinal }.forEach { category ->
                                    Text(category.presentation().title)
                                }
                                if (onEditProfile != null) Button(onClick = onEditProfile) { Text("Yaşam profilini düzenle") }
                                Text("Kategori kaldırmak varlıklarını veya geçmiş kayıtlarını silmez.")
                                Text("Görünüm", style = MaterialTheme.typography.titleLarge)
                                listOf(
                                    ThemeMode.SYSTEM to "Sistem teması",
                                    ThemeMode.LIGHT to "Açık tema",
                                    ThemeMode.DARK to "Koyu tema"
                                ).forEach { (mode, label) ->
                                    OutlinedButton(onClick = { onThemeChange(mode) }, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (mode == theme) "$label • Seçili" else label)
                                    }
                                }
                                Text("Tema seçiminiz cihazda saklanır ve uygulamayı yeniden açtığınızda korunur.")
                            }
                        }
                        HorizontalDivider()
                        Text("Resmi yükümlülükler yalnızca kaynağı ve geçerlilik dönemi doğrulandığında gösterilecek.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
