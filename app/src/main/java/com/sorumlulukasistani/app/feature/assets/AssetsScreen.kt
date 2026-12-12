@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.sorumlulukasistani.app.feature.assets

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.feature.onboarding.presentation
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

@Composable
fun AssetsScreen(vm: AssetsViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val page by vm.page.collectAsStateWithLifecycle()
    val draft by vm.draft.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val exit by vm.confirmExit.collectAsStateWithLifecycle()
    val delete by vm.confirmDelete.collectAsStateWithLifecycle()
    val workspace=state.workspace
    val assets=workspace?.assets.orEmpty()
    val category=draft["category"]?.let(AssetCategory::valueOf)
    BackHandler(enabled=page!="list" || state.saving) { vm.requestExit() }
    if(exit) AlertDialog(onDismissRequest=vm::keepEditing,title={ Text("Değişiklikler kaydedilmedi") },
        text={ Text("Formdan ayrılırsanız kaydedilmemiş değişiklikler bırakılacak.") },
        confirmButton={ TextButton(onClick=vm::close) { Text("Değişiklikleri bırak") } },
        dismissButton={ TextButton(onClick=vm::keepEditing) { Text("Düzenlemeye devam et") } })
    if(delete) AlertDialog(onDismissRequest=vm::cancelDelete,title={ Text("Varlık kaldırılsın mı?") },
        text={ Text("Varlık listeden kaldırılır. Geçmiş ödeme ve tamamlanma kayıtları korunur. Bu işlem gerçek kurum işlemi yapmaz.") },
        confirmButton={ TextButton(onClick=vm::deleteSelected) { Text("Varlığı kaldır") } },
        dismissButton={ TextButton(onClick=vm::cancelDelete) { Text("Vazgeç") } })
    LazyColumn(Modifier.fillMaxSize().imePadding().testTag("assets_list"),contentPadding=PaddingValues(24.dp),
        verticalArrangement=Arrangement.spacedBy(16.dp)) {
        item { Text("Varlıklarım",style=MaterialTheme.typography.headlineMedium) }
        if(state.loading) item { CircularProgressIndicator(); Text("Varlıklar yükleniyor…") }
        state.error?.let { error -> item { Text(error,color=MaterialTheme.colorScheme.error,modifier=Modifier.testTag("asset_error"))
            if(workspace==null) Button(onClick=vm::retry) { Text("Yeniden dene") } } }
        state.message?.let { message -> item { Text(message,modifier=Modifier.testTag("asset_message")) } }
        if(workspace!=null && !state.loading) when(page) {
            "list" -> {
                item { Button(onClick=vm::choose,modifier=Modifier.fillMaxWidth()) { Text("Yeni varlık ekle") } }
                item { OutlinedTextField(query,vm::search,label={ Text("Varlık ara") },singleLine=true,modifier=Modifier.fillMaxWidth().testTag("asset_search")) }
                item { LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    item { FilterChip(selected=filter.isEmpty(),onClick={vm.filter("")},label={Text("Tümü (${assets.size})")}) }
                    items(AssetCategory.entries,key={it.name}) { c ->
                        val count=assets.count { it.category==c }
                        FilterChip(selected=filter==c.name,onClick={vm.filter(if(filter==c.name) "" else c.name)},
                            label={ Text("${c.presentation().title} ($count)") })
                    }
                } }
                val locale=Locale.forLanguageTag("tr-TR")
                val visible=assets.filter { (filter.isEmpty()||it.category.name==filter) && it.name.lowercase(locale).contains(query.trim().lowercase(locale)) }
                if(visible.isEmpty()) item { Text(if(assets.isEmpty()) "Henüz varlık eklemedin. İlk varlığını ekleyerek başlayabilirsin." else "Aramana veya kategorine uygun varlık bulunamadı.") }
                items(visible,key={it.id}) { asset -> CategoryCard(asset.category,asset.name,{vm.detail(asset.id)}) }
            }
            "choose" -> {
                item { Text("Kategori seç",style=MaterialTheme.typography.titleLarge); Text("Yaşam profilindeki kategoriler önce gösterilir. Diğer kategorilerden de ekleyebilirsin.") }
                items(AssetCategory.entries.sortedWith(compareBy<AssetCategory> { it !in workspace.categories }.thenBy { it.ordinal }),key={it.name}) { c ->
                    CategoryCard(c,c.presentation().title,{vm.begin(c)})
                }
                item { OutlinedButton(onClick=vm::requestExit) { Text("Vazgeç") } }
            }
            "form" -> if(category!=null) {
                item { Text(category.presentation().title,style=MaterialTheme.typography.titleLarge)
                    Text("Yıldızlı alanlar bu kayıt türü için gereklidir. Diğer bilinmeyen tarih ve tutarları boş bırakın. Resmi tarih veya sorumluluk oluşturulmaz.") }
                item { OutlinedTextField(draft["name"].orEmpty(),{vm.field("name",it)},enabled=!state.saving,label={Text("Varlık adı *")},modifier=Modifier.fillMaxWidth().testTag("field_name"),singleLine=true) }
                items(AssetForm.fields(category),key={it.key}) { field ->
                    AssetInput(field,draft[field.key].orEmpty(),assets.filter { it.category==AssetCategory.PROPERTY },!state.saving) { vm.field(field.key,it) }
                }
                item { Button(onClick=vm::save,enabled=!state.saving,modifier=Modifier.fillMaxWidth().testTag("asset_save")) { Text(if(state.saving) "Kaydediliyor…" else "Kaydet") } }
                if(state.error!=null) item { Text("Form korunuyor. Alanları kontrol edip Kaydet ile yeniden deneyebilirsin.") }
                item { OutlinedButton(onClick=vm::requestExit,enabled=!state.saving) { Text("Vazgeç") } }
            }
            "detail" -> {
                val asset=assets.find { it.id.toString()==selected }
                if(asset==null) item { Text("Bu varlık artık listede bulunmuyor."); TextButton(onClick=vm::close) { Text("Listeye dön") } }
                else {
                    item { CategoryCard(asset.category,asset.name,null) }
                    val values=AssetForm.values(asset.details)
                    items(AssetForm.fields(asset.category),key={it.key}) { field ->
                        val raw=values[field.key].orEmpty()
                        val value=when(field.kind) {
                            FieldKind.CHOICE -> field.choices.find { it.first==raw }?.second
                            FieldKind.PROPERTY -> assets.find { it.id.toString()==raw }?.name
                            FieldKind.MONEY -> raw.takeIf { it.isNotBlank() }?.let { "$it ${values["currency"]}" }
                            else -> raw.takeIf { it.isNotBlank() }
                        } ?: "Bilinmiyor"
                        Column { Text(field.label,style=MaterialTheme.typography.labelLarge); Text(value) }
                    }
                    item { Button(onClick={vm.edit(asset)},enabled=!state.saving) { Text("Varlığı düzenle") } }
                    item { OutlinedButton(onClick=vm::askDelete,enabled=!state.saving) { Text("Varlığı kaldır") } }
                    item { Text("Otomatik sorumluluk üretimi henüz devrede değil. Tarihler kullanıcı tarafından verilen bilgilerdir.") }
                    item { TextButton(onClick=vm::requestExit,enabled=!state.saving) { Text("Listeye dön") } }
                }
            }
        }
        if(state.saving) item { CircularProgressIndicator() }
    }
}

@Composable
private fun CategoryCard(category:AssetCategory,title:String,onClick:(()->Unit)?) {
    val info=category.presentation()
    val content: @Composable ()->Unit = {
        Row(Modifier.fillMaxWidth().padding(16.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Surface(color=info.color.copy(alpha=0.15f),shape=MaterialTheme.shapes.medium) {
                Icon(info.icon,null,modifier=Modifier.padding(12.dp),tint=MaterialTheme.colorScheme.onSurface)
            }
            Column(Modifier.weight(1f)) { Text(title,style=MaterialTheme.typography.titleMedium);if(title!=info.title) Text(info.title,style=MaterialTheme.typography.bodySmall) }
        }
    }
    if(onClick!=null) OutlinedCard(onClick=onClick,modifier=Modifier.fillMaxWidth()) { content() }
    else OutlinedCard(Modifier.fillMaxWidth()) { content() }
}

@Composable
private fun AssetInput(field:AssetField,value:String,properties:List<Asset>,enabled:Boolean,onChange:(String)->Unit) {
    val label=field.label+if(field.required) " *" else ""
    var expanded by rememberSaveable(field.key) { mutableStateOf(false) }
    var calendar by rememberSaveable(field.key) { mutableStateOf(false) }
    if(field.kind==FieldKind.CHOICE || field.kind==FieldKind.PROPERTY) {
        val options=if(field.kind==FieldKind.PROPERTY) properties.map { it.id.toString() to it.name } else field.choices
        Column {
            Text(label,style=MaterialTheme.typography.labelLarge)
            Box {
                OutlinedButton(onClick={expanded=true},enabled=enabled,modifier=Modifier.fillMaxWidth().testTag("field_${field.key}")) {
                    Text(options.find { it.first==value }?.second ?: "Seçiniz")
                }
                DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
                    options.forEach { (id,title) -> DropdownMenuItem(text={Text(title)},onClick={onChange(id);expanded=false}) }
                }
            }
            if(field.kind==FieldKind.PROPERTY && properties.isEmpty()) Text("Önce aynı kullanıcı için bir gayrimenkul ekleyin.")
        }
    } else {
        OutlinedTextField(value,onChange,enabled=enabled,label={Text(label)},singleLine=true,
            placeholder=if(field.kind==FieldKind.DATE) {{Text("gg.aa.yyyy")}} else null,
            keyboardOptions=KeyboardOptions(keyboardType=when(field.kind) { FieldKind.NUMBER -> KeyboardType.Number; FieldKind.MONEY -> KeyboardType.Decimal; else -> KeyboardType.Text }),
            modifier=Modifier.fillMaxWidth().testTag("field_${field.key}"))
        if(field.kind==FieldKind.DATE) {
            Row { TextButton(onClick={calendar=true},enabled=enabled) { Text("Takvimden seç") }
                if(!field.required && value.isNotEmpty()) TextButton(onClick={onChange("")},enabled=enabled) { Text("Tarihi temizle") } }
        }
    }
    if(calendar) {
        val config=Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag("tr-TR")) }
        CompositionLocalProvider(LocalConfiguration provides config) {
            val initial=try { AssetForm.parseDate(value)?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli() } catch(_:FormProblem) { null }
            val picker=rememberDatePickerState(initialSelectedDateMillis=initial)
            DatePickerDialog(onDismissRequest={calendar=false},
                confirmButton={TextButton(onClick={
                    picker.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().format(AssetForm.dateFormat)) };calendar=false
                },enabled=picker.selectedDateMillis!=null) { Text("Tarihi seç") }},
                dismissButton={TextButton(onClick={calendar=false}) { Text("Vazgeç") }}) {
                DatePicker(state=picker,title={Text("Bilinen tarihi seç",modifier=Modifier.padding(16.dp))},showModeToggle=false)
            }
        }
    }
}
