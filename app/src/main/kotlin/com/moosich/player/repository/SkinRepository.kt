package com.moosich.player.repository

import com.moosich.player.model.SkinConfig
import kotlinx.coroutines.flow.Flow

interface SkinRepository {
    val reduceMotion: Flow<Boolean>
    suspend fun setReduceMotion(reduce: Boolean)
    val skinSelection: Flow<SkinSelection>
    suspend fun setSkinTarget(rule: SkinRule, skinId: String?)
    suspend fun pauseSkinRules(paused: Boolean)
    suspend fun exportLegacySkin(skin: SkinConfig, uri: String)
    fun observeActiveSkin(): Flow<SkinConfig>
    suspend fun setActiveSkin(skinId: String)
    fun observeCustomSkins(): Flow<List<SkinConfig>>
    suspend fun saveCustomSkin(skin: SkinConfig)
    suspend fun deleteCustomSkin(skinId: String)
    fun getBuiltInPresets(): List<SkinConfig>
    suspend fun importPreview(uri: String): SkinConfig
    suspend fun exportSkin(skin: SkinConfig, uri: String)
    suspend fun attachFont(uri: String): String
}