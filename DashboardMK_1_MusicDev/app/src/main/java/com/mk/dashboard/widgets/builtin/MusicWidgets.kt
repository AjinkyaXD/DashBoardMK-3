package com.mk.dashboard.widgets.builtin

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mk.dashboard.DashboardApp
import com.mk.dashboard.data.settings.DashboardSettings
import com.mk.dashboard.platform.music.MusicLibraryRepository
import com.mk.dashboard.platform.music.MusicLibrarySignals
import com.mk.dashboard.platform.music.MusicPlayback
import com.mk.dashboard.platform.music.MusicTrack
import com.mk.dashboard.platform.music.MusicUiState
import com.mk.dashboard.platform.music.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MusicWidget(type: String) {
    val state by MusicPlayback.state.collectAsState()
    val context = LocalContext.current
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxSize()) {
        when (type) {
            "music_library" -> {
                var tracks by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
                val app = context.applicationContext as DashboardApp
                val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = DashboardSettings())
                val folders = remember(settings.musicFolderUris) { settings.musicFolderUris.split("\n").filter { it.isNotBlank() } }
                val refreshRevision by MusicLibrarySignals.revision.collectAsState()
                LaunchedEffect(settings.musicFolderUris, refreshRevision) {
                    tracks = withContext(Dispatchers.IO) { runCatching { MusicLibraryRepository(context).load(folders) }.getOrDefault(emptyList()) }
                }
                Column(Modifier.padding(8.dp)) {
                    Text("MUSIC LIBRARY · ${tracks.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    if (tracks.isEmpty()) Text("Open MUSIC to grant audio access or add a music folder", style = MaterialTheme.typography.bodySmall)
                    else LazyColumn { items(tracks, key = { it.id }) { track ->
                        val isCurrent = state.currentMediaId == track.id.toString()
                        Column(
                            Modifier.fillMaxWidth()
                                .background(if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent, RoundedCornerShape(7.dp))
                                .clickable { MusicPlayback.playQueue(tracks, tracks.indexOf(track)) }
                                .padding(horizontal = 6.dp, vertical = 5.dp)
                        ) {
                            Text(if (isCurrent && state.isPlaying) "♫  ${track.title}" else track.title,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal)
                            Text(track.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } }
                }
            }
            "music_artwork" -> ArtworkPlayer(state)
            "music_controls" -> Column(Modifier.fillMaxSize().padding(8.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("PLAYER CONTROLS", style = MaterialTheme.typography.labelSmall)
                PlayerButtons(state)
            }
            "music_expanded" -> Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Column {
                    Text(state.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(state.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    LinearProgressIndicator(progress = { progress(state) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                }
                PlayerButtons(state)
            }
            else -> Row(Modifier.fillMaxSize().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(state.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(state.artist, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = MusicPlayback::toggle) { Text(if (state.isPlaying) "Ⅱ" else "▶") }
                TextButton(onClick = MusicPlayback::next) { Text("»") }
            }
        }
    }
}

@Composable
private fun ArtworkPlayer(state: MusicUiState) {
    val context = LocalContext.current
    val bitmap = remember(state.artworkUri) {
        state.artworkUri?.let { uri -> runCatching { context.contentResolver.openInputStream(uri)?.use(BitmapFactory::decodeStream) }.getOrNull() }
    }
    Row(Modifier.fillMaxSize().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (bitmap != null) Image(bitmap.asImageBitmap(), null, Modifier.size(62.dp))
        else Surface(Modifier.size(62.dp), color = MaterialTheme.colorScheme.surface) { Box(contentAlignment = Alignment.Center) { Text("♪", style = MaterialTheme.typography.headlineLarge) } }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(state.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            Text(state.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
            PlayerButtons(state)
        }
    }
}

@Composable
private fun PlayerButtons(state: MusicUiState) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        TextButton(onClick = MusicPlayback::previous) { Text("|◀") }
        FilledTonalButton(onClick = MusicPlayback::toggle, enabled = state.connected) { Text(if (state.isPlaying) "Ⅱ" else "▶") }
        TextButton(onClick = MusicPlayback::next) { Text("▶|") }
    }
}

private fun progress(state: MusicUiState): Float = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
