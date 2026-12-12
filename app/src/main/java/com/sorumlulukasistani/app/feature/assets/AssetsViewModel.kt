package com.sorumlulukasistani.app.feature.assets

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class AssetsState(val workspace: AssetWorkspace? = null, val loading: Boolean = true,
    val saving: Boolean = false, val error: String? = null, val message: String? = null)

@HiltViewModel
class AssetsViewModel @Inject constructor(
    private val observe: ObserveAssetWorkspace, private val add: AddAsset,
    private val update: UpdateAsset, private val delete: DeleteAsset,
    private val clock: Clock, private val saved: SavedStateHandle
) : ViewModel() {
    private val mutable = MutableStateFlow(AssetsState())
    val state = mutable.asStateFlow()
    val page = saved.getStateFlow("asset_page","list")
    val draft = saved.getStateFlow("asset_draft",hashMapOf<String,String>())
    val query = saved.getStateFlow("asset_query","")
    val filter = saved.getStateFlow("asset_filter","")
    val selected = saved.getStateFlow("asset_selected","")
    val dirty = saved.getStateFlow("asset_dirty",false)
    val confirmExit = saved.getStateFlow("asset_exit",false)
    val confirmDelete = saved.getStateFlow("asset_delete",false)
    private var observation: Job? = null
    init { retry() }
    fun retry() {
        observation?.cancel()
        mutable.value = mutable.value.copy(loading=true,error=null)
        observation = viewModelScope.launch {
            try {
                observe().collect { workspace ->
                    if(mutable.value.workspace?.owner?.let { it!=workspace.owner } == true ||
                        draft.value["_owner"]?.let { it!=workspace.owner.toString() } == true) close()
                    mutable.value = mutable.value.copy(workspace=workspace,loading=false)
                }
            } catch(c:CancellationException) { throw c }
            catch(_:Exception) { mutable.value = AssetsState(loading=false,error="Varlıklar okunamadı. Verileriniz sıfırlanmadı; yeniden deneyin.") }
        }
    }
    fun search(value:String) { saved["asset_query"]=value }
    fun filter(value:String) { saved["asset_filter"]=value }
    fun choose() { if(!state.value.saving) { saved["asset_page"]="choose"; mutable.value=state.value.copy(error=null,message=null) } }
    fun begin(category:AssetCategory) {
        val owner=state.value.workspace?.owner ?: return
        val now=clock.instant().toString()
        saved["asset_draft"]=HashMap(AssetForm.initial(category)+mapOf("category" to category.name,"name" to "",
            "_id" to UUID.randomUUID().toString(),"_owner" to owner.toString(),"_created" to now,"_updated" to now,"_edit" to "false"))
        saved["asset_dirty"]=false; saved["asset_page"]="form"
        mutable.value=state.value.copy(error=null,message=null)
    }
    fun detail(id:UUID) { saved["asset_selected"]=id.toString(); saved["asset_page"]="detail"; mutable.value=state.value.copy(error=null,message=null) }
    fun edit(asset:Asset) {
        if(asset.ownerId!=state.value.workspace?.owner) return
        saved["asset_draft"]=HashMap(AssetForm.values(asset.details)+mapOf("category" to asset.category.name,"name" to asset.name,
            "_id" to asset.id.toString(),"_owner" to asset.ownerId.toString(),"_created" to asset.createdAt.toString(),
            "_updated" to asset.updatedAt.toString(),"_edit" to "true"))
        saved["asset_dirty"]=false; saved["asset_page"]="form"
        mutable.value=state.value.copy(error=null,message=null)
    }
    fun field(key:String,value:String) {
        if(state.value.saving) return
        saved["asset_draft"]=HashMap(draft.value+ (key to value))
        saved["asset_dirty"]=true; mutable.value=state.value.copy(error=null)
    }
    fun requestExit() { if(!state.value.saving) { if(page.value=="form" && dirty.value) saved["asset_exit"]=true else close() } }
    fun keepEditing() { saved["asset_exit"]=false }
    fun close() {
        saved["asset_page"]="list";saved["asset_draft"]=hashMapOf<String,String>();saved["asset_dirty"]=false
        saved["asset_exit"]=false;saved["asset_delete"]=false
        mutable.value=state.value.copy(error=null)
    }
    fun save() {
        val workspace=state.value.workspace ?: return
        if(state.value.saving || page.value!="form") return
        val values=draft.value.toMap()
        val asset = try {
            check(values["_owner"]==workspace.owner.toString())
            Asset(UUID.fromString(values["_id"]),workspace.owner,AssetForm.name(values["name"].orEmpty()),
                AssetForm.details(AssetCategory.valueOf(requireNotNull(values["category"])),values),
                Instant.parse(values["_created"]),Instant.parse(values["_updated"]))
        } catch(p:FormProblem) { mutable.value=state.value.copy(error=p.message); return }
        catch(_:Exception) { mutable.value=state.value.copy(error="Form geri yüklenemedi. Listeye dönüp kaydı yeniden açın."); return }
        mutable.value=state.value.copy(saving=true,error=null,message=null)
        viewModelScope.launch {
            try {
                if(values["_edit"]=="true") update(asset) else add(asset)
                close()
                mutable.value=state.value.copy(saving=false,message="Varlık kaydedildi.")
            } catch(c:CancellationException) { throw c }
            catch(_:Exception) { mutable.value=state.value.copy(saving=false,error="Kaydedilemedi. Formunuz korunuyor. Kayıt başka bir işlemde değişmiş veya ilişkili gayrimenkul kaldırılmış olabilir. Yeniden deneyin ya da listeye dönüp güncel kaydı açın.") }
        }
    }
    fun askDelete() { if(!state.value.saving) saved["asset_delete"]=true }
    fun cancelDelete() { saved["asset_delete"]=false }
    fun deleteSelected() {
        val workspace=state.value.workspace ?: return
        val asset=workspace.assets.find { it.id.toString()==selected.value } ?: return
        if(state.value.saving) return
        mutable.value=state.value.copy(saving=true,error=null)
        saved["asset_delete"]=false
        viewModelScope.launch {
            try {
                delete(workspace.owner,asset.id); close()
                mutable.value=state.value.copy(saving=false,message="Varlık kaldırıldı. Geçmiş kayıtlar korundu.")
            } catch(c:CancellationException) { throw c }
            catch(_:Exception) { mutable.value=state.value.copy(saving=false,error="Varlık kaldırılamadı. Aktif kira geliri bağlıysa önce o kaydı kaldırın. Ardından yeniden deneyin.") }
        }
    }
}
