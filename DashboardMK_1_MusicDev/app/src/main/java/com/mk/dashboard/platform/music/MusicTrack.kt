package com.mk.dashboard.platform.music

import android.net.Uri

data class MusicTrack(
    val id: Long, val title: String, val artist: String, val album: String,
    val durationMs: Long, val uri: Uri, val artworkUri: Uri?
)

data class MusicUiState(
    val title: String = "Nothing playing", val artist: String = "Choose a track",
    val album: String = "", val artworkUri: Uri? = null, val isPlaying: Boolean = false,
    val positionMs: Long = 0L, val durationMs: Long = 0L, val connected: Boolean = false, val volume: Float = 1f,
    val currentMediaId: String? = null
)
