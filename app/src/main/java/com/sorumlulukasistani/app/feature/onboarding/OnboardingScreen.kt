package com.sorumlulukasistani.app.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sorumlulukasistani.app.domain.model.AssetCategory

data class CategoryPresentation(val title: String, val description: String, val icon: ImageVector, val color: Color)
fun AssetCategory.presentation(): CategoryPresentation = when(this) {
    AssetCategory.VEHICLE -> CategoryPresentation("Araç sahipliği", "Muayene, MTV ve trafik sigortası takip edilebilir. Kasko ve bakım isteğe bağlıdır.", Icons.Default.Place, Color(0xFF185ABD))
    AssetCategory.PROPERTY -> CategoryPresentation("Gayrimenkul sahipliği", "Emlak vergisi ve durumunuza uygulanabilir sigorta yenilemelerini takip edebilirsiniz.", Icons.Default.Home, Color(0xFF28734B))
    AssetCategory.RENTAL_INCOME -> CategoryPresentation("Kira geliri", "Beyan gerekliliği geliriniz, istisnalar ve ilgili yılın mevzuatına bağlıdır.", Icons.Default.Info, Color(0xFF77519B))
    AssetCategory.TENANCY -> CategoryPresentation("Kiracılık", "Kira ödeme ve sözleşme yenileme tarihlerini takip edebilirsiniz.", Icons.Default.Home, Color(0xFF77519B))
    AssetCategory.BUSINESS -> CategoryPresentation("İşletme sahipliği", "Beyan ve ödeme takibi işletme türüne bağlıdır. Mali müşavirinizle doğrulayın.", Icons.Default.AccountCircle, Color(0xFF946000))
    AssetCategory.MILITARY -> CategoryPresentation("Askerlik", "Size özel bilinen tecil ve işlem tarihlerini takip edebilirsiniz.", Icons.Default.Info, Color(0xFF61702C))
    AssetCategory.EDUCATION -> CategoryPresentation("Eğitim", "Kayıt yenileme ve ücretler için kurumunuzun resmi takvimi esas alınır.", Icons.Default.DateRange, Color(0xFF5255A1))
    AssetCategory.DEBT -> CategoryPresentation("Borçlar ve taksitler", "Kişisel borç ve taksit planlarınızı takip edebilirsiniz.", Icons.Default.DateRange, Color(0xFF886000))
    AssetCategory.SUBSCRIPTION -> CategoryPresentation("Abonelikler ve faturalar", "Aylık ve yıllık hizmet ödemelerini takip edebilirsiniz.", Icons.Default.Refresh, Color(0xFF007878))
    AssetCategory.DOCUMENT -> CategoryPresentation("Kişisel belgeler", "Pasaport ve sertifika gibi belgelerin geçerliliğini takip edebilirsiniz.", Icons.Default.Info, Color(0xFF9B4777))
    AssetCategory.OFFICIAL -> CategoryPresentation("Vergiler ve resmi yükümlülükler", "Yalnızca doğrulanmış kaynak ve size uygulanabilir koşullar esas alınır.", Icons.Default.Info, Color(0xFF99501D))
}

@Composable
fun OnboardingScreen(step: Int, selected: Set<AssetCategory>, editing: Boolean, saving: Boolean,
    error: Boolean, onMove: (Int)->Unit, onToggle: (AssetCategory)->Unit,
    onSave: ()->Unit, onSkip: ()->Unit, onCancel: ()->Unit) {
    BackHandler(enabled = editing || step > 0 || saving) {
        if (!saving) { if (step > 1) onMove(step-1) else if(editing) onCancel() else onMove(0) }
    }
    Scaffold { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("onboarding_list"), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                Text("Sorumluluk Asistanı", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Text("Adım ${step + 1} / 3", style = MaterialTheme.typography.labelLarge)
                LinearProgressIndicator(progress = { (step+1)/3f }, modifier = Modifier.fillMaxWidth())
            }
            if(step == 0) {
                item {
                    Icon(Icons.Default.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                    Text("Hayatına biraz kolaylık kat", style = MaterialTheme.typography.headlineLarge)
                    Text("Yaşamına uygun sorumluluklarını tek yerde takip et. Önemli ödeme ve işlem tarihlerini unutma.")
                    Text("Araç, ev, abonelik ve diğer sorumluluklarını yönet. Hesap oluşturmadan kullan; bilgilerin cihazında kalsın.")
                }
                item { Button(onClick = { onMove(1) }, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text("Misafir olarak devam et") } }
            } else {
                item { Text(if(step == 1) "Yaşamında neler var?" else "Profilin hazır", style = MaterialTheme.typography.headlineLarge) }
                item { Text(if(step == 1) "İstediğin kadar kategori seç. Seçim yapmadan da devam edebilirsin." else "Seçimlerin: ${selected.size} kategori. Ayrıntılı varlık bilgilerini daha sonra ekleyebilirsin. Henüz otomatik sorumluluk oluşturulmaz.") }
                if(step == 1) {
                    items(AssetCategory.entries, key = { it.name }) { category ->
                        val info = category.presentation()
                        OutlinedCard(Modifier.fillMaxWidth().toggleable(value = category in selected, enabled = !saving, role = Role.Checkbox, onValueChange = { onToggle(category) })) {
                            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(color = info.color.copy(alpha = 0.15f), shape = MaterialTheme.shapes.medium) {
                                    Icon(info.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(12.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(info.title, style = MaterialTheme.typography.titleMedium)
                                    Text(info.description)
                                    Text(if(category in selected) "Seçili" else "Seçili değil", style = MaterialTheme.typography.labelLarge)
                                }
                                Checkbox(checked = category in selected, onCheckedChange = null)
                            }
                        }
                    }
                    item { Button(onClick = { onMove(2) }, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text("Seçimleri gözden geçir") } }
                } else {
                    if(selected.isEmpty()) item { Text("Henüz kategori seçmedin. Dilediğinde Profil ekranından ekleyebilirsin.") }
                    items(selected.sortedBy { it.ordinal }, key = { it.name }) { category ->
                        val info = category.presentation()
                        ElevatedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp)) { Text(info.title, style = MaterialTheme.typography.titleLarge); Text(info.description) } }
                    }
                    item { Button(onClick = onSave, enabled = !saving, modifier = Modifier.fillMaxWidth()) { Text("Yaşam profilini kaydet") } }
                }
                item { OutlinedButton(onClick = { if(step == 2) onMove(1) else if(editing) onCancel() else onMove(0) }, enabled = !saving) { Text("Geri") } }
            }
            if(error) item { Text("Profil kaydedilemedi. Seçimlerin korunuyor; yeniden deneyebilirsin.", color = MaterialTheme.colorScheme.error); Button(onClick = onSave, enabled = !saving) { Text("Yeniden dene") } }
            if(saving) item { CircularProgressIndicator(); Text("Profil kaydediliyor…") }
            item { TextButton(onClick = if(editing) onCancel else onSkip, enabled = !saving) { Text(if(editing) "Düzenlemeden vazgeç" else "Kurulumu atla") } }
            item { Text("Resmi tarihler ve yükümlülükler doğrulanmadan kesin bilgi olarak gösterilmez.", style = MaterialTheme.typography.bodySmall) }
        }
    }
}
