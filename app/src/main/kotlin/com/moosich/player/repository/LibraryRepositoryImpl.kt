package com.moosich.player.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.moosich.player.data.library.ArtworkRevision
import com.moosich.player.data.library.MediaStoreSource
import com.moosich.player.data.library.SafFolderSource
import com.moosich.player.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.librarySettings by preferencesDataStore("library_v1")

class LibraryRepositoryImpl(
    context: Context,
    private val invalidateArtwork: (Set<String>?) -> Unit = {}
) : LibraryRepository {
    private val app = context.applicationContext
    private val media = MediaStoreSource(app)
    private val saf = SafFolderSource(app)
    private val store = app.librarySettings
    private val settings = store.data.catch {
        if (it !is IOException) throw it
        problem.value = "Could not read library settings"
        emit(emptyPreferences())
    }
    private val tracks = MutableStateFlow<List<Track>>(emptyList())
    private val busy = MutableStateFlow(false)
    private val problem = MutableStateFlow<String?>(null)
    private val lock = Mutex()
    override val changes = media.changes
    override val observeTracks = tracks.asStateFlow()
    override val loading = busy.asStateFlow()
    override val error = problem.asStateFlow()

    private object Keys {
        val folders = stringSetPreferencesKey("folders")
        val hidden = stringSetPreferencesKey("hidden")
        val sort = stringPreferencesKey("sort")
        val descending = booleanPreferencesKey("descending")
        val grid = booleanPreferencesKey("grid")
        val homeOrder = stringPreferencesKey("homeOrder")
        val hiddenHome = stringSetPreferencesKey("hiddenHome")
        val otherGrids = stringSetPreferencesKey("otherGrids")
        val recent = stringPreferencesKey("recent")
        val dismissed = booleanPreferencesKey("dismissed")
        const val RATING = "rating/"
    }

    private fun Preferences.options() = LibraryOptions(
        Sort.entries.find { it.name == get(Keys.sort) } ?: Sort.Title,
        get(Keys.descending) ?: false,
        get(Keys.grid) ?: true,
        get(Keys.recent).orEmpty().split('\n').filter(String::isNotBlank),
        get(Keys.dismissed) ?: false,
        homeOrder = HomeSection.restoreOrder(get(Keys.homeOrder).orEmpty().split(',')),
        hiddenHome = HomeSection.entries.filter { it.name in get(Keys.hiddenHome).orEmpty() }.toSet(),
        otherGrids = Category.entries.filter { it.name in get(Keys.otherGrids).orEmpty() }.toSet()
    )

    override val options = settings.map { it.options() }.distinctUntilChanged()
    override suspend fun updateOptions(update: (LibraryOptions) -> LibraryOptions) {
        store.edit {
            val options = update(it.options())
            it[Keys.sort] = options.sort.name
            it[Keys.descending] = options.descending
            it[Keys.grid] = options.grid
            it[Keys.homeOrder] = options.homeOrder.joinToString(",") { section -> section.name }
            it[Keys.hiddenHome] = options.hiddenHome.map { section -> section.name }.toSet()
            it[Keys.otherGrids] = options.otherGrids.map { category -> category.name }.toSet()
            it[Keys.recent] = options.recent.joinToString("\n")
            it[Keys.dismissed] = options.suggestedDismissed
        }
    }

    override val observeFolders = settings.map { it[Keys.folders].orEmpty().sorted() }.distinctUntilChanged()
    override val observeExcludedFolders = settings.map { it[Keys.hidden].orEmpty().sorted() }.distinctUntilChanged()
    override val ratings = settings.map { values ->
        values.asMap().mapNotNull { (key, value) ->
            if (key.name.startsWith(Keys.RATING) && value is Int)
                key.name.removePrefix(Keys.RATING) to value else null
        }.toMap()
    }.distinctUntilChanged().flowOn(Dispatchers.Default)
    override val observeRating: (String) -> Flow<Int> = { uri ->
        settings.map { it[intPreferencesKey(Keys.RATING + uri)] ?: 0 }.distinctUntilChanged()
    }

    override suspend fun setRating(uri: String, rating: Int) {
        val key = intPreferencesKey(Keys.RATING + uri)
        store.edit { if (rating <= 0) it.remove(key) else it[key] = LibraryOptions.rating(rating) }
    }

    private var previous = emptyMap<String, ArtworkRevision>()

    override suspend fun scan(refreshArtwork: Boolean) = withContext(Dispatchers.IO) {
        lock.withLock {
            busy.value = true
            problem.value = null
            try {
                val all = mutableListOf<Track>()
                val revisions = mutableMapOf<String, ArtworkRevision>()
                try {
                    all.addAll(media.scan(revisions))
                } catch (_: Exception) {
                    currentCoroutineContext().ensureActive()
                    problem.value = "Device audio is unavailable. Check access and refresh."
                }
                val indexed = all.mapTo(hashSetOf(), Track::mediaUri)
                for (folder in observeFolders.first()) {
                    try {
                        saf.scan(Uri.parse(folder), indexed, all, revisions)
                    } catch (_: Exception) {
                        currentCoroutineContext().ensureActive()
                        problem.value = "A selected folder is unavailable. Reconnect it in Settings."
                    }
                }
                val excluded = observeExcludedFolders.first()
                val visible = all.distinctBy(Track::mediaUri).filterNot { it.excluded(excluded) }
                revisions.keys.retainAll(visible.mapTo(hashSetOf(), Track::mediaUri))
                val changed = if (refreshArtwork) null else ArtworkRevision.changed(previous, revisions)
                currentCoroutineContext().ensureActive()
                invalidateArtwork(changed)
                previous = revisions
                tracks.value = visible
            } finally {
                busy.value = false
            }
        }
    }

    private fun groups(category: Category) =
        tracks.map { list -> list.distinctBy { it.groupKey(category) }.sortedBy { it.group(category) } }
            .flowOn(Dispatchers.Default)

    override val observeAlbums = groups(Category.Albums)
    override val observeArtists = groups(Category.Artists)
    override val observeGenres = groups(Category.Genres)
    override suspend fun scanAlbums() = scan()
    override suspend fun scanArtists() = scan()
    override suspend fun scanGenres() = scan()

    override suspend fun addFolder(uri: String) = withContext(Dispatchers.IO) {
        try {
            app.contentResolver.takePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
            store.edit { it[Keys.folders] = it[Keys.folders].orEmpty() + uri }
            scan()
        } catch (_: SecurityException) {
            problem.value = "This folder provider did not allow persistent access"
        }
    }

    override suspend fun removeFolder(uri: String) = withContext(Dispatchers.IO) {
        store.edit { it[Keys.folders] = it[Keys.folders].orEmpty() - uri }
        runCatching {
            app.contentResolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        scan()
    }

    override suspend fun addExcludedFolder(path: String) {
        store.edit { it[Keys.hidden] = it[Keys.hidden].orEmpty() + path }
        scan()
    }

    override suspend fun removeExcludedFolder(path: String) {
        store.edit { it[Keys.hidden] = it[Keys.hidden].orEmpty() - path }
        scan()
    }

    override suspend fun search(query: String) = withContext(Dispatchers.Default) {
        tracks.value.filter { it.matches(query.trim()) }
    }
}
