package com.moosich.player.data.backup

import com.moosich.player.repository.*
import kotlinx.serialization.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.*
import java.util.zip.*

@Serializable
data class SavedSettings(val skin: String, val sort: Sort, val descending: Boolean, val grid: Boolean)

data class Backup(
    val collection: CollectionSnapshot, val ratings: Map<String, Int>, val skins: List<String>,
    val settings: SavedSettings?, val skipped: List<String> = emptyList()
)

@Serializable
private data class Manifest(val schemaVersion: Int, val appVersion: String, val timestamp: Long)

@Serializable
private data class Section<T>(val schemaVersion: Int, val data: T)

object BackupArchive {
    private const val LIMIT = 8 * 1024 * 1024
    private val names = setOf("manifest", "playlists", "favorites", "play_history", "ratings", "custom_skins", "settings")
    private val json = Json { ignoreUnknownKeys = true }

    fun write(out: OutputStream, backup: Backup, version: String) {
        val parts = mapOf(
            "manifest" to json.encodeToString(Manifest(1, version, System.currentTimeMillis())),
            "playlists" to json.encodeToString(Section(1, backup.collection.playlists)),
            "favorites" to json.encodeToString(Section(1, backup.collection.favorites)),
            "play_history" to json.encodeToString(Section(1, backup.collection.history)),
            "ratings" to json.encodeToString(Section(1, backup.ratings)),
            "custom_skins" to json.encodeToString(Section(1, backup.skins)),
            "settings" to json.encodeToString(Section(1, requireNotNull(backup.settings)))
        )
        require(parts.values.sumOf { it.toByteArray().size.toLong() } <= LIMIT)
        ZipOutputStream(out).use { zip ->
            parts.forEach { (key, value) ->
                zip.putNextEntry(ZipEntry("$key.json"))
                zip.write(value.toByteArray())
                zip.closeEntry()
            }
        }
    }

    fun read(input: InputStream): Backup {
        val parts = mutableMapOf<String, String>()
        var total = 0
        ZipInputStream(input).use { zip ->
            val buffer = ByteArray(8192)
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name.removeSuffix(".json")
                require(name in names && name !in parts && entry.name == "$name.json")
                val output = ByteArrayOutputStream()
                while (true) {
                    val count = zip.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= LIMIT)
                    output.write(buffer, 0, count)
                }
                parts[name] = output.toString("UTF-8")
            }
        }
        require(json.decodeFromString<Manifest>(parts.getValue("manifest")).schemaVersion == 1)
        val skipped = mutableListOf<String>()
        fun <T> read(name: String, serializer: KSerializer<T>, check: (T) -> Boolean): T? = try {
            val section = json.decodeFromString(Section.serializer(serializer), parts.getValue(name))
            require(section.schemaVersion == 1 && check(section.data))
            section.data
        } catch (_: Exception) {
            skipped.add(name)
            null
        }
        fun local(uri: String) = uri.startsWith("content://") && uri.length in 11..4096 && uri.none(Char::isISOControl)
        val lists = read("playlists", serializer<List<SavedList>>()) { items ->
            items.all { it.name.isNotBlank() && it.name.length <= 128 && it.uris.all(::local) }
        }
        val favorites = read("favorites", serializer<Map<String, Long>>()) { it.keys.all(::local) }
        val history = read("play_history", serializer<List<PlayEvent>>()) { items ->
            items.size <= 1000 && items.all { local(it.uri) }
        }
        val ratings = read("ratings", serializer<Map<String, Int>>()) { values ->
            values.all { local(it.key) && it.value in 1..5 }
        }
        val skins = read("custom_skins", serializer<List<String>>()) { items ->
            val ids = SkinPresets.all.mapTo(hashSetOf()) { it.id }
            items.all { ids.add(SkinPackage.decode(it).id) }
        }
        val settings = read("settings", serializer<SavedSettings>()) { it.skin.length <= 64 }
        return Backup(CollectionSnapshot(lists.orEmpty(), favorites.orEmpty(), history.orEmpty()),
            ratings.orEmpty(), skins.orEmpty(), settings, skipped)
    }
}
