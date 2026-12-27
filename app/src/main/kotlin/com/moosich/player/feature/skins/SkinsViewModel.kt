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

internal data class SkinsUiState(
    val original: SkinConfig? = null,
    val draft: SkinConfig? = null,
    val undo: List<SkinConfig> = emptyList(),
    val message: String? = null,
    val busy: Boolean = false
)

internal class SkinsViewModel(private val repository: SkinRepository) : ViewModel() {
    private val model = MutableStateFlow(SkinsUiState())
    val state = model.asStateFlow()
    var exporting: SkinConfig? = null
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

    fun change(skin: SkinConfig) = model.update { state ->
        val previous = state.draft ?: return@update state
        state.copy(draft = skin, undo = state.undo.takeLast(31) + previous)
    }

    fun undo() = model.update { it.copy(draft = it.undo.lastOrNull() ?: it.draft, undo = it.undo.dropLast(1)) }
    fun reset() = model.update { it.copy(draft = it.original, undo = emptyList()) }
    fun close() { model.value = SkinsUiState() }
    fun dismissMessage() = model.update { it.copy(message = null) }

    fun applySkin(skin: SkinConfig) = runTask("Couldn’t apply this skin") {
        repository.setActiveSkin(skin.id)
        model.update { it.copy(message = "Applied ${skin.name}") }
    }

    fun save(skin: SkinConfig) = runTask("Check the name and colours, then try again") {
        val ready = skin.copy(name = skin.name.trim())
        require(SkinPackage.legible(ready))
        repository.saveCustomSkin(ready)
        repository.setActiveSkin(ready.id)
        model.value = SkinsUiState(message = "Applied ${ready.name}")
    }

    fun delete(skin: SkinConfig) = runTask("Couldn’t delete this skin") { repository.deleteCustomSkin(skin.id) }
    fun importFile(uri: String) = runTask("Can’t open this file. Choose a valid version 1 .mooskin package.") {
        edit(repository.importPreview(uri))
    }
    fun export(uri: String) = runTask("Couldn’t write the skin file") {
        repository.exportSkin(requireNotNull(exporting), uri)
        model.update { it.copy(message = "Skin exported with its system font fallback") }
    }

    fun font(uri: String) = runTask("Choose a readable TTF or OTF file up to 4 MB") {
        val grant = repository.attachFont(uri)
        model.value.draft?.let { change(it.copy(localFont = grant)) }
    }
}
