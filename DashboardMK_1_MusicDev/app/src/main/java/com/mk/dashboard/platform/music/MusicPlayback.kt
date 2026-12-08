package com.mk.dashboard.platform.music

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.core.content.ContextCompat
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** App-wide Media3 controller. The service owns playback; UI/widgets only issue commands here. */
object MusicPlayback {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    @Volatile private var controller: MediaController? = null
    private val _state = MutableStateFlow(MusicUiState())
    val state: StateFlow<MusicUiState> = _state.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerStarted = false
    private val listener = object : Player.Listener {
        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) = publish()
        override fun onIsPlayingChanged(isPlaying: Boolean) = publish()
        override fun onPlaybackStateChanged(playbackState: Int) = publish()
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = publish()
    }

    @Synchronized fun initialize(context: Context) {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                controller = future.get().also { it.addListener(listener); publish() }
                startTicker()
            } catch (_: Exception) {
                _state.value = MusicUiState(connected = false)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun playQueue(tracks: List<MusicTrack>, startIndex: Int = 0) {
        val c = controller ?: return
        if (tracks.isEmpty()) return
        val items = tracks.map { track ->
            MediaItem.Builder().setMediaId(track.id.toString()).setUri(track.uri)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(track.title).setArtist(track.artist)
                    .setAlbumTitle(track.album).setArtworkUri(track.artworkUri).build()).build()
        }
        c.setMediaItems(items, startIndex.coerceIn(items.indices), 0L)
        c.prepare(); c.play()
        publish()
    }
    fun toggle() { controller?.let { if (it.isPlaying) it.pause() else it.play() }; publish() }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.seekToPreviousMediaItem() }
    fun seekTo(positionMs: Long) { controller?.seekTo(positionMs.coerceAtLeast(0L)) }
    fun seekBy(deltaMs: Long) { controller?.let { it.seekTo((it.currentPosition + deltaMs).coerceIn(0L, it.duration.coerceAtLeast(0L))) } }
    fun setVolume(value: Float) { controller?.volume = value.coerceIn(0f, 1f); publish() }

    private fun startTicker() {
        if (tickerStarted) return
        tickerStarted = true
        scope.launch { while (isActive) { if (controller?.isPlaying == true) publish(); delay(500L) } }
    }

    private fun publish() {
        val c = controller ?: return
        val m = c.mediaMetadata
        _state.value = MusicUiState(
            title = m.title?.toString() ?: "Nothing playing",
            artist = m.artist?.toString() ?: "Choose a track",
            album = m.albumTitle?.toString().orEmpty(), artworkUri = m.artworkUri,
            isPlaying = c.isPlaying, positionMs = c.currentPosition.coerceAtLeast(0L),
            durationMs = c.duration.takeIf { it > 0L } ?: 0L, connected = true, volume = c.volume,
            currentMediaId = c.currentMediaItem?.mediaId
        )
    }
}
