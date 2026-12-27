package com.moosich.player.data.backup

import android.content.ContentResolver
import android.net.Uri
import com.moosich.player.BuildConfig
import com.moosich.player.repository.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class BackupManager(
    private val resolver: ContentResolver,
    private val collection: PlaylistRepositoryImpl,
    private val library: LibraryRepository,
    private val skins: SkinRepository
) {
    suspend fun export(uri: Uri) = withContext(Dispatchers.IO) {
        require(uri.scheme == "content")
        val options = library.options.first()
        val data = Backup(collection.snapshot(), library.ratings.first(),
            skins.observeCustomSkins().first().map(SkinPackage::encode),
            SavedSettings(skins.observeActiveSkin().first().id, options.sort, options.descending, options.grid))
        requireNotNull(resolver.openOutputStream(uri, "wt")).use { BackupArchive.write(it, data, BuildConfig.VERSION_NAME) }
    }

    suspend fun restore(uri: Uri, replace: Boolean): List<String> = withContext(Dispatchers.IO) {
        require(uri.scheme == "content")
        val data = requireNotNull(resolver.openInputStream(uri)).use(BackupArchive::read)
        require(!replace || data.skipped.isEmpty())
        val existing = skins.observeCustomSkins().first().associateBy { it.id }
        val imported = data.skins.map(SkinPackage::decode).associateBy { it.id }
        val ratings = library.ratings.first()
        collection.restore(data.collection, replace)
        if (replace) {
            (ratings.keys - data.ratings.keys).forEach { library.setRating(it, 0) }
            (existing.keys - imported.keys).forEach { skins.deleteCustomSkin(it) }
        }
        for ((id, skin) in imported) {
            if (id !in existing || replace) skins.saveCustomSkin(skin)
        }
        data.ratings.forEach { (uri, rating) ->
            if (replace || uri !in ratings) library.setRating(uri, rating)
        }
        data.settings?.let { settings ->
            library.updateOptions { it.copy(sort = settings.sort, descending = settings.descending, grid = settings.grid) }
            if (settings.skin in imported || skins.getBuiltInPresets().any { it.id == settings.skin }) {
                skins.setActiveSkin(settings.skin)
            }
        }
        data.skipped
    }
}
