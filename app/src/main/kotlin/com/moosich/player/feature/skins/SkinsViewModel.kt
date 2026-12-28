package com.moosich.player.feature.skins

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moosich.player.model.SkinConfig
import com.moosich.player.repository.SkinRepository
import com.moosich.player.repository.SkinPackage
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal class SkinsViewModel(private val repository: SkinRepository) : ViewModel() {
    private val model = MutableStateFlow(SkinsUiState())
    val state = model.asStateFlow()
    private var exporting: Pair<SkinConfig, Boolean>? = null
    val custom = repository.observeCustomSkins().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun runTask(failure: String, task: suspend () -> Unit) {
        if (model.value.busy) return
        model.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                task()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                model.update { it.copy(message = failure) }
            } finally {
                model.update { it.copy(busy = false) }
            }
        }
    }

    fun edit(skin: SkinConfig, duplicate: Boolean = false) {
        val initial = if (duplicate || skin.isBuiltIn) skin.copy(
            id = UUID.randomUUID().toString(), name = (skin.name.take(43) + " copy"), isBuiltIn = false
        ) else skin
        model.value = SkinsUiState(initial, initial)
    }

    fun change(skin: SkinConfig, group: String? = null) = model.update {
        if (it.busy) it else it.change(skin, group)
    }

    fun finishGesture() = model.update { it.copy(gesture = null) }
    fun undo() = model.update { if (it.busy) it else it.previous() }
    fun redo() = model.update { if (it.busy) it else it.next() }
    fun reset(section: StudioSection? = null) = model.update { if (it.busy) it else it.reset(section) }
    fun close() { model.value = SkinsUiState() }
    fun dismissMessage() = model.update { it.copy(message = null) }

    fun applySkin(skin: SkinConfig) = runTask("Couldn’t apply this skin") {
        repository.setActiveSkin(skin.id)
        model.update { it.copy(message = "Applied ${skin.name}") }
    }

    fun save(skin: SkinConfig, asCopy: Boolean = false) = runTask("Check the name and colours, then try again") {
        val ready = skin.copy(
            id = if (asCopy) UUID.randomUUID().toString() else skin.id,
            name = if (asCopy && skin.name == model.value.original?.name) skin.name.take(43) + " copy"
                else skin.name.trim()
        )
        require(SkinPackage.legible(ready))
        repository.saveCustomSkin(ready)
        try {
            repository.setActiveSkin(ready.id)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            model.value = SkinsUiState(message = "Saved ${ready.name}. Tap Apply to try activating it again.")
            return@runTask
        }
        model.value = SkinsUiState(message = "Applied ${ready.name}")
    }

    fun delete(skin: SkinConfig) = runTask("Couldn’t delete this skin") { repository.deleteCustomSkin(skin.id) }
    fun importFile(uri: String) = runTask("Can’t open this file. Choose a valid v1 or v2 .mooskin package.") {
        edit(repository.importPreview(uri))
    }
    fun prepareExport(skin: SkinConfig, legacy: Boolean) { exporting = skin to legacy }

    fun export(uri: String) = runTask("Couldn’t write the skin file") {
        val (skin, legacy) = requireNotNull(exporting)
        exporting = null
        if (legacy) repository.exportLegacySkin(skin, uri) else repository.exportSkin(skin, uri)
        model.update { it.copy(message = "Skin exported with its system font fallback") }
    }

    fun font(uri: String) = runTask("Choose a readable TTF or OTF file up to 4 MB") {
        val grant = repository.attachFont(uri)
        model.update { it.change(it.draft?.copy(localFont = grant) ?: return@update it) }
    }
}
