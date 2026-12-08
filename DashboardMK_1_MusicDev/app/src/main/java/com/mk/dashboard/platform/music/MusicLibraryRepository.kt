package com.mk.dashboard.platform.music

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object MusicLibrarySignals {
    private val _revision = MutableStateFlow(0)
    val revision = _revision.asStateFlow()
    fun requestRefresh() { _revision.value += 1 }
}

class MusicLibraryRepository(private val context: Context) {
    /** Loads the full indexed music collection. Optional SAF folder URIs restrict results to chosen folders. */
    fun load(folderUris: List<String> = emptyList()): List<MusicTrack> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.RELATIVE_PATH
        )
        val sort = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val folderPaths = folderUris.mapNotNull(::relativeFolderPath).map { normalize(it) }.filter { it.isNotEmpty() }
        // With chosen folders, include every audio item in those folders even if Android's IS_MUSIC flag is wrong.
        // With no chosen folders, keep the IS_MUSIC filter to avoid surfacing recordings from all storage.
        val selection = if (folderPaths.isEmpty()) "${MediaStore.Audio.Media.IS_MUSIC} != 0" else null
        val result = mutableListOf<MusicTrack>()
        context.contentResolver.query(collection, projection, selection, null, sort)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val pathCol = c.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            while (c.moveToNext()) {
                val relativePath = if (pathCol >= 0 && !c.isNull(pathCol)) normalize(c.getString(pathCol)) else ""
                if (folderPaths.isNotEmpty() && folderPaths.none { relativePath == it || relativePath.startsWith("$it/") }) continue
                val id = c.getLong(idCol)
                val albumId = c.getLong(albumIdCol)
                val artwork = Uri.parse("content://media/external/audio/albumart/$albumId")
                result += MusicTrack(id, c.getString(titleCol) ?: "Unknown title",
                    c.getString(artistCol)?.takeUnless { it == "<unknown>" } ?: "Unknown artist",
                    c.getString(albumCol) ?: "Unknown album", c.getLong(durationCol),
                    ContentUris.withAppendedId(collection, id), artwork)
            }
        }
        return result
    }

    private fun relativeFolderPath(rawUri: String): String? = runCatching {
        val tree = Uri.parse(rawUri)
        val documentId = DocumentsContract.getTreeDocumentId(tree)
        documentId.substringAfter(':', "").trim('/').takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun normalize(path: String): String = path.trim().trim('/').replace('\\', '/').lowercase()
}
