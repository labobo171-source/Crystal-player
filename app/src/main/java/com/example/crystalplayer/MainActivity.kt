package com.example.crystalplayer

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

data class Track(val id: Long, val title: String, val artist: String, val uri: android.net.Uri)
data class PlayerTheme(val name: String, val background: Color, val surface: Color, val accent: Color, val glow: Color)

private val themes = listOf(
    PlayerTheme("بهار", Color(0xFF071F20), Color(0xFF103B38), Color(0xFF62E6B5), Color(0xFFB5FFE4)),
    PlayerTheme("تابستان", Color(0xFF07182D), Color(0xFF12385B), Color(0xFFFFC45C), Color(0xFFFFE7A8)),
    PlayerTheme("پاییز", Color(0xFF24100C), Color(0xFF4A2117), Color(0xFFFF8A43), Color(0xFFFFC08A)),
    PlayerTheme("زمستان", Color(0xFF081B2A), Color(0xFF173B55), Color(0xFF8DE5FF), Color(0xFFD8F7FF)),
    PlayerTheme("نئون", Color(0xFF100B25), Color(0xFF241747), Color(0xFFB58CFF), Color(0xFFE1C9FF)),
    PlayerTheme("مشکی طلایی", Color(0xFF090909), Color(0xFF24211A), Color(0xFFD8B45A), Color(0xFFFFE7A0))
)

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private var tracks by mutableStateOf<List<Track>>(emptyList())
    private var permissionGranted by mutableStateOf(false)
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        if (granted) loadTracks()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        permissionGranted = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        if (permissionGranted) loadTracks()
        setContent {
            CrystalPlayerScreen(
                tracks = tracks,
                onRequestPermission = { permissionLauncher.launch(permission) },
                onPlay = { index -> playTrack(index) },
                onPrevious = { player?.seekToPreviousMediaItem() },
                onNext = { player?.seekToNextMediaItem() },
                onToggle = { if (player?.isPlaying == true) player?.pause() else player?.play() },
                player = player
            )
        }
    }

    private fun loadTracks() {
        val found = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST)
        contentResolver.query(collection, projection, MediaStore.Audio.Media.IS_MUSIC + "!= 0", null, MediaStore.Audio.Media.DATE_ADDED + " DESC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                found.add(Track(id, cursor.getString(titleCol) ?: "بدون عنوان", cursor.getString(artistCol) ?: "هنرمند ناشناس", ContentUris.withAppendedId(collection, id)))
            }
        }
        tracks = found
    }

    private fun playTrack(index: Int) {
        val list = tracks
        if (index !in list.indices) return
        val exo = player ?: return
        exo.setMediaItems(list.map { MediaItem.fromUri(it.uri) }, index, 0L)
        exo.prepare()
        exo.play()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}

@Composable
private fun CrystalPlayerScreen(
    tracks: List<Track>,
    onRequestPermission: () -> Unit,
    onPlay: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggle: () -> Unit,
    player: ExoPlayer?
) {
    var themeIndex by remember { mutableIntStateOf(0) }
    var selectedTab by remember { mutableStateOf("آهنگ‌ها") }
    var expandedThemes by remember { mutableStateOf(false) }
    var currentTitle by remember { mutableStateOf("آهنگی انتخاب نشده") }
    val theme = themes[themeIndex]
    val isPlaying by remember { derivedStateOf { player?.isPlaying == true } }

    MaterialTheme(colorScheme = darkColorScheme(primary = theme.accent, background = theme.background, surface = theme.surface)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(theme.background, theme.surface, theme.background)))) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("CRYSTAL", color = theme.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Text("PLAYER", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                    }
                    Box {
                        IconButton(onClick = { expandedThemes = true }) { Icon(Icons.Default.Palette, "انتخاب تم", tint = theme.accent) }
                        DropdownMenu(expanded = expandedThemes, onDismissRequest = { expandedThemes = false }) {
                            themes.forEachIndexed { index, item ->
                                DropdownMenuItem(text = { Text(item.name) }, onClick = { themeIndex = index; expandedThemes = false }, leadingIcon = { Box(Modifier.size(12.dp).clip(CircleShape).background(item.accent)) })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Box(Modifier.fillMaxWidth().weight(0.9f), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(236.dp).clip(CircleShape).background(Brush.radialGradient(listOf(theme.glow.copy(alpha = 0.42f), theme.accent.copy(alpha = 0.12f), Color.Transparent))), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(194.dp).clip(CircleShape).background(Brush.linearGradient(listOf(theme.surface, theme.background))).padding(3.dp), contentAlignment = Alignment.Center) {
                            Box(Modifier.fillMaxSize().clip(CircleShape).background(theme.surface), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Album, null, tint = theme.accent.copy(alpha = 0.9f), modifier = Modifier.size(82.dp))
                            }
                        }
                    }
                }
                Text(currentTitle, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("Crystal Player", color = theme.accent.copy(alpha = 0.8f), fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 5.dp))
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                    FilledIconButton(onClick = onToggle, modifier = Modifier.size(58.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = theme.accent, contentColor = theme.background)) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null, modifier = Modifier.size(34.dp))
                    }
                    IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("آهنگ‌ها", "علاقه‌مندی").forEach { tab ->
                        Surface(color = if (selectedTab == tab) theme.accent.copy(alpha = 0.2f) else Color.Transparent, shape = RoundedCornerShape(20.dp), modifier = Modifier.clickable { selectedTab = tab }) {
                            Text(tab, color = if (selectedTab == tab) theme.accent else Color.LightGray, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp), fontSize = 13.sp)
                        }
                    }
                }
                if (tracks.isEmpty()) {
                    Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("برای نمایش موسیقی‌های گوشی، دسترسی فایل صوتی لازم است.", color = Color.LightGray)
                        TextButton(onClick = onRequestPermission) { Text("اعطای دسترسی", color = theme.accent) }
                    }
                } else {
                    LazyColumn(Modifier.weight(1f).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        itemsIndexed(tracks) { index, track ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { currentTitle = track.title; onPlay(index) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MusicNote, null, tint = theme.accent)
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(track.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(track.artist, color = Color.LightGray, fontSize = 12.sp, maxLines = 1)
                                }
                                IconButton(onClick = { currentTitle = track.title; onPlay(index) }) { Icon(Icons.Default.PlayArrow, null, tint = theme.accent) }
                            }
                        }
                    }
                }
            }
        }
    }
}
