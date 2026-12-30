package com.moosich.player.data.library

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.MediaStore
import com.moosich.player.model.SourceType
import com.moosich.player.model.Track
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class SafFolderSource(private val context: Context) {
    suspend fun scan(tree: Uri, indexed: Set<String>, output: MutableList<Track>,
                     revisions: MutableMap<String, ArtworkRevision>) {
        val root = DocumentsContract.getTreeDocumentId(tree)
        val pending = ArrayDeque<Pair<String, String>>()
        pending.add(root to root.substringAfter(':').ifBlank { root })
        val seen = hashSetOf<String>()
        val projection = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE, Document.COLUMN_LAST_MODIFIED)
        while (pending.isNotEmpty()) {
            val (parent, folder) = pending.removeFirst()
            if (!seen.add(parent)) continue
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
            val cursor = context.contentResolver.query(children, projection, null, null, null)
                ?: error("Folder unavailable")
            cursor.use {
                while (it.moveToNext()) {
                    currentCoroutineContext().ensureActive()
                    val id = it.getString(0) ?: continue
                    val name = it.getString(1) ?: continue
                    val mime = it.getString(2) ?: continue
                    if (mime == Document.MIME_TYPE_DIR) pending.add(id to "$folder/$name")
                    else if (mime.startsWith("audio/") && !mime.contains("mpegurl")) {
                        val uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)
                        // Skip documents already returned by the platform audio index.
                        if (Build.VERSION.SDK_INT >= 29) {
                            val canonical = runCatching { MediaStore.getMediaUri(context, uri) }.getOrNull()
                            if (canonical?.toString() in indexed) continue
                        }
                        val modified = if (it.isNull(3)) null else it.getLong(3)
                        document(uri, name, folder, (modified ?: 0L) / 1000L)?.let { track ->
                            revisions[track.mediaUri] = ArtworkRevision(track.artworkUri, modified)
                            output.add(track)
                        }
                    }
                }
            }
        }
    }

    private fun document(uri: Uri, name: String, folder: String, modified: Long): Track? {
        val reader = MediaMetadataRetriever()
        fun tag(key: Int) = reader.extractMetadata(key)
        try {
            reader.setDataSource(context, uri)
            return TrackMapper(
                uri.toString().hashCode().toLong(), uri.toString(), name,
                tag(MediaMetadataRetriever.METADATA_KEY_TITLE), tag(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                tag(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                tag(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull(), folder, modified,
                albumArtist = tag(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST),
                genre = tag(MediaMetadataRetriever.METADATA_KEY_GENRE),
                year = tag(MediaMetadataRetriever.METADATA_KEY_YEAR)?.toIntOrNull(),
                number = tag(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)?.substringBefore('/')?.toIntOrNull(),
                disc = tag(MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER)?.substringBefore('/')?.toIntOrNull(),
                composer = tag(MediaMetadataRetriever.METADATA_KEY_COMPOSER),
                source = SourceType.SAF_FOLDER
            ).track()
        } catch (_: Exception) {
            return null
        } finally {
            runCatching { reader.release() }
        }
    }
}
