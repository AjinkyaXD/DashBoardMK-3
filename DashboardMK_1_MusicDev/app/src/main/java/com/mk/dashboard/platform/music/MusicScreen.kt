package com.mk.dashboard.platform.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.mk.dashboard.DashboardApp
import com.mk.dashboard.data.settings.DashboardSettings
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.concurrent.TimeUnit

@Composable
fun MusicScreen() {
    val context = LocalContext.current
    val repository = remember { MusicLibraryRepository(context.applicationContext) }
    val app = context.applicationContext as DashboardApp
    val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = DashboardSettings())
    val folders = remember(settings.musicFolderUris) { settings.musicFolderUris.split("\n").filter { it.isNotBlank() } }
    val state by MusicPlayback.state.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    var tracks by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var permissionGranted by remember { mutableStateOf(hasAudioPermission(context)) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val updated = (folders + uri.toString()).distinct()
            coroutineScope.launch { app.settingsRepository.update { it.copy(musicFolderUris = updated.joinToString("\n")) } }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        if (granted) MusicLibrarySignals.requestRefresh()
    }
    LaunchedEffect(Unit) { MusicPlayback.initialize(context.applicationContext) }
    LaunchedEffect(permissionGranted, settings.musicFolderUris) {
        if (permissionGranted) {
            loading = true
            tracks = withContext(Dispatchers.IO) { repository.load(folders) }
            loading = false
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("MUSIC", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text("LOCAL LIBRARY · MEDIA3 PLAYER", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        NowPlayingCard(state)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("YOUR LIBRARY", style = MaterialTheme.typography.titleMedium)
            Row {
                TextButton(onClick = { folderPicker.launch(null) }) { Text("ADD FOLDER") }
                TextButton(onClick = { if (permissionGranted) { MusicLibrarySignals.requestRefresh(); coroutineScope.launch { loading = true; tracks = withContext(Dispatchers.IO) { repository.load(folders) }; loading = false } } else permissionLauncher.launch(audioPermission()) }) { Text("REFRESH") }
            }
        }
        if (folders.isNotEmpty()) {
            Text("SOURCES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            folders.forEach { folder ->
                val label = runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(folder)).substringAfter(':') }.getOrDefault(folder)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = {
                        runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(folder), android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                        val updated = folders.filterNot { it == folder }
                        coroutineScope.launch { app.settingsRepository.update { it.copy(musicFolderUris = updated.joinToString("\n")) } }
                    }) { Text("REMOVE") }
                }
            }
        } else {
            Text("All indexed music is included. Add folders to exclude unrelated recordings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when {
            !permissionGranted -> Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Allow audio access to browse music stored on this phone.")
                Spacer(Modifier.height(8.dp)); Button(onClick = { permissionLauncher.launch(audioPermission()) }) { Text("GRANT ACCESS") }
            }
            loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            tracks.isEmpty() -> Text("No local music found. Add audio files to your device and refresh.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                    val isCurrent = state.currentMediaId == track.id.toString()
                    ListItem(
                        headlineContent = { Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal) },
                        supportingContent = { Text("${if (isCurrent && state.isPlaying) "♫ PLAYING · " else ""}${track.artist} · ${formatDuration(track.durationMs)}", maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                        leadingContent = { Surface(shape = RoundedCornerShape(8.dp), color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant) { Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) { Text(if (isCurrent && state.isPlaying) "♫" else "♪", style = MaterialTheme.typography.headlineSmall, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) } } },
                        colors = ListItemDefaults.colors(containerColor = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.09f) else Color.Transparent),
                        modifier = Modifier.clickable { MusicPlayback.playQueue(tracks, index) }
                    )
                }
            }
        }
    }
}

@Composable
fun NowPlayingCard(state: MusicUiState) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp)) {
            Text("NOW PLAYING", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(state.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(state.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            Slider(value = if (state.durationMs > 0) state.positionMs.toFloat().coerceIn(0f, state.durationMs.toFloat()) else 0f,
                onValueChange = { MusicPlayback.seekTo(it.toLong()) }, valueRange = 0f..state.durationMs.coerceAtLeast(1L).toFloat(), enabled = state.durationMs > 0)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(state.positionMs), style = MaterialTheme.typography.labelSmall)
                Text(formatDuration(state.durationMs), style = MaterialTheme.typography.labelSmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = MusicPlayback::previous) { Text("|◀") }
                FilledTonalButton(onClick = MusicPlayback::toggle, enabled = state.connected) { Text(if (state.isPlaying) "PAUSE" else "PLAY") }
                TextButton(onClick = MusicPlayback::next) { Text("▶|") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("VOL", style = MaterialTheme.typography.labelSmall)
                Slider(value = state.volume, onValueChange = MusicPlayback::setVolume, modifier = Modifier.weight(1f))
            }
            if (!state.connected) Text("Connecting to playback service…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

fun audioPermission(): String = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
fun hasAudioPermission(context: android.content.Context): Boolean = ContextCompat.checkSelfPermission(context, audioPermission()) == PackageManager.PERMISSION_GRANTED
fun formatDuration(ms: Long): String = String.format("%d:%02d", TimeUnit.MILLISECONDS.toMinutes(ms), TimeUnit.MILLISECONDS.toSeconds(ms) % 60)
