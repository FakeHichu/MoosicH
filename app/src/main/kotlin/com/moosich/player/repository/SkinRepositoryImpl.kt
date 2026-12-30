package com.moosich.player.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.moosich.player.model.SkinConfig
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext

private val Context.skinStore by preferencesDataStore("skin_studio_v1")

class SkinRepositoryImpl(context: Context) : SkinRepository {
    private val app = context.applicationContext
    private val store = app.skinStore
    private val reduced = androidx.datastore.preferences.core.booleanPreferencesKey("reduce_motion")
    private val active = stringPreferencesKey("active_skin_id")
    private fun config(id: String) = stringPreferencesKey("custom_$id")
    private fun font(id: String) = stringPreferencesKey("font_$id")

    override fun getBuiltInPresets() = SkinPresets.all

    private fun Preferences.lookup(id: String): SkinConfig? {
        SkinPresets.all.find { it.id == id }?.let { return it }
        val raw = get(config(id)) ?: return null
        return runCatching { SkinPackage.decode(raw).copy(localFont = get(font(id))) }
            .getOrNull()?.takeIf { it.id == id }
    }

    private val data = store.data.catch { error ->
        if (error !is IOException) throw error
        emit(androidx.datastore.preferences.core.emptyPreferences())
    }

    override val reduceMotion = data.map { it[reduced] ?: false }.distinctUntilChanged()
    override suspend fun setReduceMotion(reduce: Boolean) {
        store.edit { it[reduced] = reduce }
    }

    private val paused = androidx.datastore.preferences.core.booleanPreferencesKey("rules_paused")
    private fun target(rule: SkinRule) = stringPreferencesKey("rule_${rule.name}")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override val skinSelection = data.flatMapLatest { prefs ->
        val manual = prefs[active]?.let { prefs.lookup(it) } ?: SkinPresets.obsidian
        val targets = SkinRule.entries.mapNotNull { rule ->
            prefs[target(rule)]?.let { prefs.lookup(it) }?.let { rule to it }
        }.toMap()
        val ids = targets.mapValues { it.value.id }
        val stopped = prefs[paused] == true && targets.isNotEmpty()
        val clock = if (!stopped && targets.keys.any { it != SkinRule.Headphones }) app.localHour() else flowOf(0)
        val devices = if (!stopped && SkinRule.Headphones in ids) app.headphonesConnected() else flowOf(false)
        combine(clock, devices) { hour, connected ->
            val rule = selectSkinRule(hour, connected, ids, stopped)
            SkinSelection(rule?.let { targets[it] } ?: manual, ids, stopped, rule,
                usesDefault = rule == null && prefs[active] == null)
        }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override fun observeActiveSkin() = skinSelection.map { it.skin }.distinctUntilChanged()

    override suspend fun setSkinTarget(rule: SkinRule, skinId: String?) {
        store.edit { prefs ->
            if (skinId == null) prefs.remove(target(rule)) else {
                require(prefs.lookup(skinId) != null)
                prefs[target(rule)] = skinId
            }
            if (SkinRule.entries.none { prefs[target(it)] != null }) prefs.remove(paused)
        }
    }

    override suspend fun pauseSkinRules(paused: Boolean) {
        store.edit { it[this.paused] = paused }
    }

    override fun observeCustomSkins() = data.map { prefs ->
        prefs.asMap().keys.filter { it.name.startsWith("custom_") }
            .mapNotNull { prefs.lookup(it.name.removePrefix("custom_")) }
            .sortedBy { it.name.lowercase() }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun setActiveSkin(skinId: String) {
        store.edit {
            require(it.lookup(skinId) != null)
            it[active] = skinId
            if (SkinRule.entries.any { rule -> it[target(rule)] != null }) it[paused] = true
        }
    }

    override suspend fun saveCustomSkin(skin: SkinConfig) {
        require(!skin.isBuiltIn && SkinPresets.all.none { it.id == skin.id })
        val json = SkinPackage.encode(skin)
        SkinPackage.decode(json)
        store.edit {
            it[config(skin.id)] = json
            if (skin.localFont == null) it.remove(font(skin.id)) else it[font(skin.id)] = skin.localFont
        }
    }

    override suspend fun deleteCustomSkin(skinId: String) {
        require(SkinPresets.all.none { it.id == skinId })
        store.edit {
            for (rule in SkinRule.entries) {
                if (it[target(rule)] == skinId) it.remove(target(rule))
            }
            if (SkinRule.entries.none { rule -> it[target(rule)] != null }) it.remove(paused)
            it.remove(config(skinId))
            it.remove(font(skinId))
            if (it[active] == skinId) it.remove(active)
        }
    }

    override suspend fun importPreview(uri: String): SkinConfig = withContext(Dispatchers.IO) {
        val src = requireNotNull(app.contentResolver.openInputStream(Uri.parse(uri)))
        // Imports never own the source ID, including when reimporting our own export.
        src.use(SkinPackage::read).copy(id = UUID.randomUUID().toString())
    }

    override suspend fun exportSkin(skin: SkinConfig, uri: String) = withContext(Dispatchers.IO) {
        requireNotNull(app.contentResolver.openOutputStream(Uri.parse(uri), "wt")).use {
            SkinPackage.write(skin, it)
        }
    }

    override suspend fun exportLegacySkin(skin: SkinConfig, uri: String) = withContext(Dispatchers.IO) {
        requireNotNull(app.contentResolver.openOutputStream(Uri.parse(uri), "wt")).use {
            SkinPackage.writeLegacy(skin, it)
        }
    }

    override suspend fun attachFont(uri: String): String = withContext(Dispatchers.IO) {
        val source = Uri.parse(uri)
        require(source.scheme == "content")
        requireNotNull(SkinFont.load(app, uri))
        app.contentResolver.takePersistableUriPermission(source, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        uri
    }
}
