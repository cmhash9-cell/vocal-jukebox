@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.vj

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri,
    val folderName: String = "Music",
    val folderPath: String = "Music"
)

enum class LoopMode { OFF, ALL, ONE }

private val BgDark = Color(0xFF090D16)
private val CardDark = Color(0xFF131B2C)
private val CardActive = Color(0xFF1A2D42)
private val NeonCyan = Color(0xFF22D3EE)
private val NeonIndigo = Color(0xFF818CF8)
private val NeonAmber = Color(0xFFFBBF24)
private val NeonRose = Color(0xFFFB7185)
private val TextMain = Color(0xFFF1F5F9)
private val TextSub = Color(0xFF94A3B8)

private val EQ_PRESETS: Map<String, List<Float>> = linkedMapOf(
    "Flat" to listOf(0f, 0f, 0f, 0f, 0f),
    "Vocal Boost" to listOf(-0.25f, 0.1f, 0.55f, 0.45f, 0.2f),
    "Bass Boost" to listOf(0.8f, 0.55f, 0.1f, 0f, 0f),
    "Treble Crisp" to listOf(0f, 0f, 0.15f, 0.5f, 0.75f),
    "Ghazal/Acoustic" to listOf(0.15f, 0.25f, 0.35f, 0.25f, 0.15f)
)

private fun scanDeviceMusic(context: Context): List<Song> {
    val result = mutableListOf<Song>()
    val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val projList = mutableListOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATA
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        projList.add(MediaStore.Audio.Media.RELATIVE_PATH)
    }
    val projection = projList.toTypedArray()
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
    val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

    context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
        val relCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
        } else -1

        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val duration = cursor.getLong(durCol)
            if (duration < 1000L) continue
            val rawRel = if (relCol >= 0) cursor.getString(relCol)?.trim()?.trim('/') else null
            val rawData = if (dataCol >= 0) cursor.getString(dataCol) else null
            val folderPath = when {
                !rawRel.isNullOrBlank() -> rawRel
                !rawData.isNullOrBlank() && rawData.contains('/') -> rawData.substringBeforeLast('/').trimEnd('/')
                else -> "Internal Storage"
            }
            val folderName = folderPath.substringAfterLast('/').ifBlank { "Internal Storage" }
            result.add(
                Song(
                    id = id,
                    title = cursor.getString(titleCol) ?: "Unknown Track",
                    artist = cursor.getString(artistCol) ?: "Unknown Artist",
                    album = cursor.getString(albumCol) ?: "Single",
                    durationMs = duration,
                    uri = ContentUris.withAppendedId(collection, id),
                    folderName = folderName,
                    folderPath = folderPath
                )
            )
        }
    }
    return result
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}

private fun loadPlaylists(context: Context): Map<String, Set<Long>> {
    val prefs = context.getSharedPreferences("vj_prefs", Context.MODE_PRIVATE)
    val names = prefs.getStringSet("playlist_names", emptySet()) ?: emptySet()
    val map = linkedMapOf<String, Set<Long>>()
    names.sorted().forEach { name ->
        val ids = prefs.getStringSet("pl_$name", emptySet())
            ?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
        map[name] = ids
    }
    return map
}

private fun savePlaylists(context: Context, playlists: Map<String, Set<Long>>) {
    val prefs = context.getSharedPreferences("vj_prefs", Context.MODE_PRIVATE)
    val editor = prefs.edit()
    val oldNames = prefs.getStringSet("playlist_names", emptySet()) ?: emptySet()
    oldNames.filter { it !in playlists.keys }.forEach { editor.remove("pl_$it") }
    editor.putStringSet("playlist_names", playlists.keys.toSet())
    playlists.forEach { (name, ids) ->
        editor.putStringSet("pl_$name", ids.map { it.toString() }.toSet())
    }
    editor.apply()
}

class MainActivity : ComponentActivity() {
    private lateinit var player: ExoPlayer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BgDark,
                    surface = CardDark,
                    primary = NeonCyan,
                    secondary = NeonIndigo,
                    onBackground = TextMain,
                    onSurface = TextMain
                )
            ) {
                JukeboxApp(player = player)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        player.release()
    }
}

@Composable
fun JukeboxApp(player: ExoPlayer) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("vj_prefs", Context.MODE_PRIVATE) }

    val requiredPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, requiredPerm) == PackageManager.PERMISSION_GRANTED
        )
    }

    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var favoriteIds by remember {
        mutableStateOf(
            prefs.getStringSet("favs", emptySet())?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet()
        )
    }
    var playlists by remember { mutableStateOf(loadPlaylists(context)) }
    // activeFilter: "__ALL__", "__FAV__", or a playlist name
    var activeFilter by remember { mutableStateOf("__ALL__") }
    var searchQuery by remember { mutableStateOf("") }
    var playbackQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var consecutiveErrors by remember { mutableIntStateOf(0) }
    var currentIndex by remember { mutableIntStateOf(-1) }
    var isPlaying by remember { mutableStateOf(false) }
    var posMs by remember { mutableLongStateOf(0L) }
    var durMs by remember { mutableLongStateOf(0L) }
    var shuffle by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(LoopMode.ALL) }

    // Dialog states
    var selectedFolders by remember {
        mutableStateOf(prefs.getStringSet("selected_folders", emptySet())?.toSet() ?: emptySet())
    }
    var showFoldersDialog by remember { mutableStateOf(false) }
    var showEqDialog by remember { mutableStateOf(false) }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var songForPlaylist by remember { mutableStateOf<Song?>(null) }

    // Equalizer & BassBoost state
    var equalizerRef by remember { mutableStateOf<Equalizer?>(null) }
    var bassBoostRef by remember { mutableStateOf<BassBoost?>(null) }
    var boundSessionId by remember { mutableIntStateOf(0) }
    var eqEnabled by remember { mutableStateOf(true) }
    var eqBandLevels by remember { mutableStateOf(listOf(0f, 0f, 0f, 0f, 0f)) } // -1f..1f
    var eqBandLabels by remember { mutableStateOf(listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")) }
    var eqActivePreset by remember { mutableStateOf("Flat") }
    var bassStrength by remember { mutableStateOf(0f) } // 0f..1f

    fun applyEqToHardware() {
        val eq = equalizerRef ?: return
        try {
            eq.enabled = eqEnabled
            val range = eq.bandLevelRange
            val minMb = range[0].toFloat()
            val maxMb = range[1].toFloat()
            val count = eq.numberOfBands.toInt()
            for (i in 0 until count) {
                val frac = eqBandLevels.getOrElse(i) { 0f }.coerceIn(-1f, 1f)
                val targetMb = if (frac >= 0f) frac * maxMb else (-frac) * minMb
                eq.setBandLevel(i.toShort(), targetMb.toInt().toShort())
            }
        } catch (_: Exception) { }

        val bb = bassBoostRef ?: return
        try {
            bb.enabled = eqEnabled && bassStrength > 0.01f
            bb.setStrength((bassStrength * 1000f).toInt().coerceIn(0, 1000).toShort())
        } catch (_: Exception) { }
    }

    fun attachAudioFx(sessionId: Int) {
        if (sessionId <= 0 || sessionId == boundSessionId) return
        try {
            equalizerRef?.release()
            bassBoostRef?.release()
            val eq = Equalizer(0, sessionId)
            val bands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val labels = (0 until bands).map { idx ->
                val hz = eq.getCenterFreq(idx.toShort()) / 1000
                if (hz >= 1000) "${"%.1f".format(hz / 1000f)}k" else "${hz}Hz"
            }
            eqBandLabels = labels
            if (eqBandLevels.size != bands) {
                eqBandLevels = List(bands) { eqBandLevels.getOrElse(it) { 0f } }
            }
            val bb = BassBoost(0, sessionId)
            equalizerRef = eq
            bassBoostRef = bb
            boundSessionId = sessionId
            applyEqToHardware()
        } catch (_: Exception) { }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { equalizerRef?.release() } catch (_: Exception) { }
            try { bassBoostRef?.release() } catch (_: Exception) { }
        }
    }

    fun toggleFavorite(songId: Long) {
        val next = if (songId in favoriteIds) favoriteIds - songId else favoriteIds + songId
        favoriteIds = next
        prefs.edit().putStringSet("favs", next.map { it.toString() }.toSet()).apply()
    }

    fun createPlaylist(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty() || name in playlists.keys) return
        val next = LinkedHashMap(playlists)
        next[name] = emptySet()
        playlists = next
        savePlaylists(context, next)
        activeFilter = name
    }

    fun deletePlaylist(name: String) {
        val next = LinkedHashMap(playlists)
        next.remove(name)
        playlists = next
        savePlaylists(context, next)
        if (activeFilter == name) activeFilter = "__ALL__"
    }

    fun toggleSongInPlaylist(playlistName: String, songId: Long) {
        val current = playlists[playlistName] ?: emptySet()
        val updated = if (songId in current) current - songId else current + songId
        val next = LinkedHashMap(playlists)
        next[playlistName] = updated
        playlists = next
        savePlaylists(context, next)
    }

    fun updateSelectedFolders(next: Set<String>) {
        selectedFolders = next
        prefs.edit().putStringSet("selected_folders", next.toSet()).apply()
    }

    val availableFolders = remember(songs) {
        songs.groupBy { it.folderPath }
            .map { (path, list) -> Triple(path, list.first().folderName, list.size) }
            .sortedBy { it.second.lowercase() }
    }

    val folderSongs = remember(songs, selectedFolders) {
        if (selectedFolders.isEmpty()) songs
        else songs.filter { it.folderPath in selectedFolders }
    }

    val visibleSongs = remember(songs, folderSongs, favoriteIds, playlists, activeFilter, searchQuery) {
        val base = when (activeFilter) {
            "__ALL__" -> folderSongs
            "__FAV__" -> folderSongs.filter { it.id in favoriteIds }
            else -> songs.filter { it.id in (playlists[activeFilter] ?: emptySet()) }
        }
        val cleanQuery = searchQuery.trim().lowercase()
            .replace(Regex("[_\\-]+"), " ")
            .replace(Regex("\\s+"), " ")
        if (cleanQuery.isEmpty()) {
            base
        } else {
            val tokens = cleanQuery.split(" ").filter { it.isNotEmpty() }
            fun normalize(text: String): String {
                val lower = text.trim().lowercase()
                if (lower == "<unknown>" || lower == "unknown" || lower == "unknown artist") return ""
                return lower.replace(Regex("[_\\-]+"), " ").replace(Regex("\\s+"), " ")
            }
            base.mapNotNull { song ->
                val titleNorm = normalize(song.title)
                val artistNorm = normalize(song.artist)
                val albumNorm = normalize(song.album)
                val combined = "$titleNorm $artistNorm $albumNorm"
                val allMatch = tokens.all { token -> combined.contains(token) }
                if (!allMatch) {
                    null
                } else {
                    val rank = when {
                        titleNorm.startsWith(cleanQuery) -> 0
                        titleNorm.contains(cleanQuery) -> 1
                        tokens.all { titleNorm.contains(it) } -> 2
                        tokens.all { artistNorm.contains(it) } -> 3
                        else -> 4
                    }
                    rank to song
                }
            }.sortedWith(compareBy({ it.first }, { it.second.title.lowercase() }))
                .map { it.second }
        }
    }

    fun playAt(index: Int, newQueue: List<Song>? = null) {
        if (index !in songs.indices) return
        if (newQueue != null) {
            playbackQueue = newQueue.toList()
        } else if (playbackQueue.isEmpty()) {
            playbackQueue = if (visibleSongs.isNotEmpty()) visibleSongs.toList() else songs.toList()
        }
        val s = songs[index]
        currentIndex = index
        player.setMediaItem(MediaItem.fromUri(s.uri))
        player.prepare()
        player.play()
        isPlaying = true
        durMs = s.durationMs
        posMs = 0L
        attachAudioFx(player.audioSessionId)
    }

    fun playNext() {
        val pool = when {
            playbackQueue.isNotEmpty() -> playbackQueue
            visibleSongs.isNotEmpty() -> visibleSongs
            else -> songs
        }
        if (pool.isEmpty()) return
        val curSong = songs.getOrNull(currentIndex)
        val poolIdx = if (curSong != null) pool.indexOfFirst { it.id == curSong.id } else -1
        val nextSong = when {
            shuffle && pool.size > 1 -> {
                var candidate = pool.random()
                while (candidate.id == curSong?.id) candidate = pool.random()
                candidate
            }
            poolIdx + 1 < pool.size -> pool[poolIdx + 1]
            repeatMode == LoopMode.ALL -> pool.first()
            else -> return
        }
        val realIdx = songs.indexOfFirst { it.id == nextSong.id }
        if (realIdx >= 0) playAt(realIdx)
    }

    fun playPrev() {
        val pool = when {
            playbackQueue.isNotEmpty() -> playbackQueue
            visibleSongs.isNotEmpty() -> visibleSongs
            else -> songs
        }
        if (pool.isEmpty()) return
        if (player.currentPosition > 3000L) {
            player.seekTo(0L)
            return
        }
        val curSong = songs.getOrNull(currentIndex)
        val poolIdx = if (curSong != null) pool.indexOfFirst { it.id == curSong.id } else -1
        val prevSong = when {
            shuffle && pool.size > 1 -> {
                var candidate = pool.random()
                while (candidate.id == curSong?.id) candidate = pool.random()
                candidate
            }
            poolIdx > 0 -> pool[poolIdx - 1]
            else -> pool.last()
        }
        val realIdx = songs.indexOfFirst { it.id == prevSong.id }
        if (realIdx >= 0) playAt(realIdx)
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) songs = scanDeviceMusic(context)
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) songs = scanDeviceMusic(context)
    }

    val currentPlayNext by rememberUpdatedState { playNext() }
    val currentRepeatMode by rememberUpdatedState(repeatMode)
    val currentQueueSize by rememberUpdatedState(if (playbackQueue.isNotEmpty()) playbackQueue.size else visibleSongs.size)

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) {
                    consecutiveErrors = 0
                    attachAudioFx(player.audioSessionId)
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY && player.duration > 0L) {
                    durMs = player.duration
                } else if (state == Player.STATE_ENDED) {
                    if (currentRepeatMode == LoopMode.ONE) {
                        player.seekTo(0L)
                        player.play()
                    } else {
                        currentPlayNext()
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val maxSkips = currentQueueSize.coerceAtLeast(1)
                if (consecutiveErrors < maxSkips) {
                    consecutiveErrors += 1
                    currentPlayNext()
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            attachAudioFx(player.audioSessionId)
            posMs = player.currentPosition.coerceAtLeast(0L)
            val d = player.duration
            if (d > 0L) durMs = d
            delay(250L)
        }
    }

    val spin = rememberInfiniteTransition(label = "vinyl")
    val angle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )

    val currentSong = songs.getOrNull(currentIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header with EQ & New Playlist buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("VocalJukebox", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (selectedFolders.isEmpty()) "${songs.size} songs · All folders" else "${folderSongs.size} songs · ${selectedFolders.size} folder${if (selectedFolders.size > 1) "s" else ""}",
                    color = TextSub,
                    fontSize = 12.sp
                )
            }
            if (hasPermission) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showFoldersDialog = true }) {
                        Icon(
                            Icons.Default.Folder,
                            contentDescription = "Select Folders",
                            tint = if (selectedFolders.isNotEmpty()) NeonCyan else Color.White
                        )
                    }
                    IconButton(onClick = { showEqDialog = true }) {
                        Icon(
                            Icons.Default.Equalizer,
                            contentDescription = "Equalizer",
                            tint = if (eqEnabled && (eqActivePreset != "Flat" || bassStrength > 0.05f)) NeonCyan else Color.White
                        )
                    }
                    IconButton(onClick = { newPlaylistName = ""; showNewPlaylistDialog = true }) {
                        Icon(Icons.Default.PlaylistAdd, contentDescription = "New Playlist", tint = NeonAmber)
                    }
                    IconButton(onClick = { songs = scanDeviceMusic(context) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Rescan", tint = NeonCyan)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (!hasPermission) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(CardDark)
                    .border(1.dp, Color(0xFF26354E), RoundedCornerShape(22.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(60.dp))
                    Spacer(Modifier.height(14.dp))
                    Text("Allow Music Access", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tap below so VocalJukebox can scan and play the audio files saved on your phone.",
                        color = TextSub,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { permLauncher.launch(requiredPerm) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = BgDark)
                    ) {
                        Text("Grant Permission", fontWeight = FontWeight.Bold)
                    }
                }
            }
            return@Column
        }

        // Now Playing Vinyl Jukebox Deck
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF17243D), Color(0xFF101725))))
                .border(1.dp, Color(0xFF293B5E), RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .rotate(if (isPlaying) angle else 0f)
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(NeonCyan, NeonIndigo, Color(0xFF0F172A), NeonAmber, NeonCyan)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(BgDark)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentSong?.title ?: "Select a song to play",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentSong?.let { "${it.artist} · ${it.album}" } ?: "Offline Jukebox Player",
                            color = TextSub,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (currentSong != null) {
                        val isFav = currentSong.id in favoriteIds
                        IconButton(onClick = { toggleFavorite(currentSong.id) }) {
                            Icon(
                                if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFav) NeonAmber else TextSub
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Slider(
                    value = posMs.toFloat(),
                    onValueChange = { posMs = it.toLong() },
                    onValueChangeFinished = { player.seekTo(posMs) },
                    valueRange = 0f..(durMs.coerceAtLeast(1L).toFloat()),
                    colors = SliderDefaults.colors(
                        thumbColor = NeonCyan,
                        activeTrackColor = NeonCyan,
                        inactiveTrackColor = Color(0xFF283752)
                    )
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatMs(posMs), color = TextSub, fontSize = 11.sp)
                    Text("EQ: ${if (eqEnabled) eqActivePreset else "Off"}", color = NeonCyan, fontSize = 11.sp, modifier = Modifier.clickable { showEqDialog = true })
                    Text(formatMs(durMs), color = TextSub, fontSize = 11.sp)
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { shuffle = !shuffle }) {
                        Icon(Icons.Default.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) NeonCyan else TextSub)
                    }
                    IconButton(onClick = { playPrev() }) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(NeonCyan)
                            .clickable {
                                when {
                                    currentSong == null && visibleSongs.isNotEmpty() -> {
                                        val target = if (shuffle && visibleSongs.size > 1) visibleSongs.random() else visibleSongs.first()
                                        val idx = songs.indexOfFirst { it.id == target.id }
                                        if (idx >= 0) playAt(idx, newQueue = visibleSongs)
                                    }
                                    isPlaying -> player.pause()
                                    else -> player.play()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = BgDark,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = { playNext() }) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = {
                        repeatMode = when (repeatMode) {
                            LoopMode.OFF -> LoopMode.ALL
                            LoopMode.ALL -> LoopMode.ONE
                            LoopMode.ONE -> LoopMode.OFF
                        }
                    }) {
                        Icon(
                            if (repeatMode == LoopMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            contentDescription = "Repeat",
                            tint = if (repeatMode != LoopMode.OFF) NeonCyan else TextSub
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Scrollable Filter Chips: All, Favorites, + Custom Playlists
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChipBox(
                label = if (selectedFolders.isEmpty()) "All (${folderSongs.size})" else "Folders (${selectedFolders.size})",
                active = selectedFolders.isNotEmpty() && activeFilter == "__ALL__",
                onClick = { showFoldersDialog = true }
            )
            FilterChipBox(
                label = "Songs (${folderSongs.size})",
                active = activeFilter == "__ALL__",
                onClick = { activeFilter = "__ALL__" }
            )
            FilterChipBox(
                label = "Favorites (${favoriteIds.size})",
                active = activeFilter == "__FAV__",
                onClick = { activeFilter = "__FAV__" }
            )
            playlists.forEach { (plName, ids) ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (activeFilter == plName) NeonCyan else CardDark)
                        .border(1.dp, if (activeFilter == plName) NeonCyan else Color(0xFF26354E), RoundedCornerShape(10.dp))
                        .clickable { activeFilter = plName }
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$plName (${ids.size})",
                        color = if (activeFilter == plName) BgDark else TextMain,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Delete playlist",
                        tint = if (activeFilter == plName) BgDark else TextSub,
                        modifier = Modifier
                            .size(15.dp)
                            .clickable { deletePlaylist(plName) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A253A))
                    .border(1.dp, NeonAmber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .clickable { newPlaylistName = ""; showNewPlaylistDialog = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("New", color = NeonAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search songs, artists, albums...", color = TextSub, fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSub) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSub)
                    }
                }
            } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = Color(0xFF26354E),
                focusedContainerColor = CardDark,
                unfocusedContainerColor = CardDark,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        Spacer(Modifier.height(10.dp))

        // Song List
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (visibleSongs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            when {
                                songs.isEmpty() -> "No music files found on your phone."
                                searchQuery.isNotBlank() -> "No songs matching \"${searchQuery.trim()}\"."
                                activeFilter == "__FAV__" -> "No favorites yet — tap the heart icon on any song."
                                activeFilter != "__ALL__" -> "Playlist \"$activeFilter\" is empty — tap + on any song to add it."
                                else -> "No matching tracks."
                            },
                            color = TextSub,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                itemsIndexed(visibleSongs, key = { _, s -> s.id }) { idx, song ->
                    val realIdx = songs.indexOfFirst { it.id == song.id }
                    val active = realIdx == currentIndex
                    val isFav = song.id in favoriteIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) CardActive else CardDark)
                            .border(
                                1.dp,
                                if (active) NeonCyan.copy(alpha = 0.7f) else Color(0xFF223048),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { playAt(realIdx, newQueue = visibleSongs) }
                            .padding(start = 12.dp, top = 7.dp, bottom = 7.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) NeonCyan else Color(0xFF1F2A40)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                color = if (active) BgDark else TextSub,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                color = if (active) NeonCyan else Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${song.artist} · ${formatMs(song.durationMs)}",
                                color = TextSub,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { songForPlaylist = song }) {
                            Icon(Icons.Default.PlaylistAdd, contentDescription = "Add to playlist", tint = TextSub, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { toggleFavorite(song.id) }) {
                            Icon(
                                if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFav) NeonAmber else TextSub,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Equalizer Dialog
    if (showEqDialog) {
        AlertDialog(
            onDismissRequest = { showEqDialog = false },
            containerColor = CardDark,
            titleContentColor = Color.White,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Audio Equalizer", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Switch(
                        checked = eqEnabled,
                        onCheckedChange = { eqEnabled = it; applyEqToHardware() },
                        colors = SwitchDefaults.colors(checkedThumbColor = BgDark, checkedTrackColor = NeonCyan)
                    )
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    // Presets Row
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EQ_PRESETS.forEach { (name, vals) ->
                            FilterChipBox(
                                label = name,
                                active = eqActivePreset == name,
                                onClick = {
                                    eqActivePreset = name
                                    eqBandLevels = List(eqBandLabels.size) { vals.getOrElse(it) { 0f } }
                                    eqEnabled = true
                                    applyEqToHardware()
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    // Band Sliders
                    eqBandLabels.forEachIndexed { idx, label ->
                        val v = eqBandLevels.getOrElse(idx) { 0f }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(label, color = TextSub, fontSize = 11.sp, modifier = Modifier.width(46.dp))
                            Slider(
                                value = v,
                                onValueChange = { nv ->
                                    val copy = eqBandLevels.toMutableList()
                                    while (copy.size <= idx) copy.add(0f)
                                    copy[idx] = nv
                                    eqBandLevels = copy
                                    eqActivePreset = "Custom"
                                    applyEqToHardware()
                                },
                                valueRange = -1f..1f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                            )
                            Text(
                                "${if (v > 0.02f) "+" else ""}${(v * 12).toInt()}dB",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                modifier = Modifier.width(38.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    // Bass Boost
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Bass", color = NeonAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(46.dp))
                        Slider(
                            value = bassStrength,
                            onValueChange = { bassStrength = it; applyEqToHardware() },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = NeonAmber, activeTrackColor = NeonAmber)
                        )
                        Text("${(bassStrength * 100).toInt()}%", color = NeonAmber, fontSize = 11.sp, modifier = Modifier.width(38.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEqDialog = false }) {
                    Text("Done", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // New Playlist Dialog
    if (showNewPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            containerColor = CardDark,
            titleContentColor = Color.White,
            title = { Text("Create Playlist", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("e.g. Ghazals, Favorites, Road Trip", color = TextSub) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = Color(0xFF26354E),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    createPlaylist(newPlaylistName)
                    showNewPlaylistDialog = false
                }) {
                    Text("Create", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewPlaylistDialog = false }) {
                    Text("Cancel", color = TextSub)
                }
            }
        )
    }

    // Add Song to Playlist Dialog
    songForPlaylist?.let { targetSong ->
        AlertDialog(
            onDismissRequest = { songForPlaylist = null },
            containerColor = CardDark,
            titleContentColor = Color.White,
            title = {
                Text(
                    "Add \"${targetSong.title}\"",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (playlists.isEmpty()) {
                        Text("No playlists yet. Create one first!", color = TextSub, fontSize = 13.sp)
                    } else {
                        playlists.forEach { (plName, ids) ->
                            val included = targetSong.id in ids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (included) CardActive else BgDark)
                                    .clickable { toggleSongInPlaylist(plName, targetSong.id) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(plName, color = Color.White, fontWeight = FontWeight.Medium)
                                if (included) {
                                    Icon(Icons.Default.Check, contentDescription = "Added", tint = NeonCyan, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Default.Add, contentDescription = "Add", tint = TextSub, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    songForPlaylist = null
                    if (playlists.isEmpty()) {
                        newPlaylistName = ""
                        showNewPlaylistDialog = true
                    }
                }) {
                    Text(if (playlists.isEmpty()) "New Playlist" else "Done", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Select Folders Dialog
    if (showFoldersDialog) {
        AlertDialog(
            onDismissRequest = { showFoldersDialog = false },
            containerColor = CardDark,
            titleContentColor = Color.White,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Folders", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    TextButton(onClick = { updateSelectedFolders(emptySet()) }) {
                        Text("All", color = if (selectedFolders.isEmpty()) NeonCyan else TextSub, fontSize = 13.sp)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (availableFolders.isEmpty()) {
                        Text("No music folders found.", color = TextSub, fontSize = 13.sp)
                    } else {
                        Text(
                            if (selectedFolders.isEmpty()) "Showing all storage folders. Tap any folder to play only from it."
                            else "Showing only checked folders.",
                            color = TextSub,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        availableFolders.forEach { (path, name, count) ->
                            val isSelected = path in selectedFolders
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) CardActive else BgDark)
                                    .border(
                                        1.dp,
                                        if (isSelected) NeonCyan.copy(alpha = 0.7f) else Color(0xFF223048),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        val next = if (isSelected) selectedFolders - path else selectedFolders + path
                                        updateSelectedFolders(next)
                                        activeFilter = "__ALL__"
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = name,
                                        color = if (isSelected) NeonCyan else Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$path · $count songs",
                                        color = TextSub,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    if (isSelected) Icons.Default.Check else Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = if (isSelected) NeonCyan else TextSub,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFoldersDialog = false }) {
                    Text("Done", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun FilterChipBox(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) NeonCyan else CardDark)
            .border(1.dp, if (active) NeonCyan else Color(0xFF26354E), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (active) BgDark else TextMain,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
