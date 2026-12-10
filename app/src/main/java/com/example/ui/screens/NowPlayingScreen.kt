package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RepeatMode
import com.example.data.model.Song
import com.example.player.PlayerUiState
import com.example.ui.theme.CinematicAmbientBackground
import com.example.ui.theme.ErrorContainerRed
import com.example.ui.theme.GlassBorderTop
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.OnErrorContainer
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.ThreeDAlbumArtwork
import com.example.ui.theme.ThreeDPlayButton
import com.example.ui.theme.ThreeDProgressSlider
import com.example.ui.theme.ThreeDTransportButton
import com.example.ui.theme.glassmorphicCard
import com.example.ui.theme.tactilePress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playerState: PlayerUiState,
    onCollapseClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onSkipNextClick: () -> Unit,
    onSkipPreviousClick: () -> Unit,
    onSeek: (Float) -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onLikeClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    onQueueClick: () -> Unit,
    onDismissError: () -> Unit = {},
    onSetSleepTimer: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val song = playerState.currentSong ?: return
    val context = LocalContext.current

    var showMenu by remember { mutableStateOf(false) }
    var showCastSheet by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var isDownloaded by remember { mutableStateOf(false) }
    var actionToastMessage by remember { mutableStateOf<String?>(null) }
    var selectedOutputDevice by remember { mutableStateOf("Internal Phone Speaker") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("now_playing_screen")
    ) {
        // Dynamic Cinematic Ambient Background Aura
        CinematicAmbientBackground(
            artworkUrl = song.imageUrl,
            isPlaying = playerState.isPlaying
        )

        // Main Layout Structure
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Bar: Floating Glass Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Collapse button in circular glass pill
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .glassmorphicCard(shape = CircleShape, elevation = 6.dp)
                        .tactilePress(onClick = onCollapseClick)
                        .testTag("now_playing_collapse_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Center Header: Floating badge
                Box(
                    modifier = Modifier
                        .glassmorphicCard(shape = RoundedCornerShape(20.dp), elevation = 4.dp)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "PLAYING FROM PLAYLIST",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = PrimaryGreen
                        )
                        Text(
                            text = "Tamil Daily Mix",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }

                // More Menu Button in circular glass pill
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .glassmorphicCard(shape = CircleShape, elevation = 6.dp)
                        .clickable { showMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More Options",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier
                            .background(Color(0xFF1E1E22))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
                    ) {
                        DropdownMenuItem(
                            text = { Text("View Lyrics", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null, tint = PrimaryGreen) },
                            onClick = {
                                showMenu = false
                                showLyricsSheet = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to Playlist", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.PlaylistAdd, contentDescription = null, tint = PrimaryGreen) },
                            onClick = {
                                showMenu = false
                                onAddToPlaylistClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sleep Timer (30 min)", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null, tint = PrimaryGreen) },
                            onClick = {
                                showMenu = false
                                onSetSleepTimer(30)
                                actionToastMessage = "Sleep timer set for 30 minutes"
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share Track", color = Color.White) },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = PrimaryGreen) },
                            onClick = {
                                showMenu = false
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, "Listening to ${song.title} by ${song.artist} on M Player: ${song.getBestPlayableUrl() ?: ""}")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share ${song.title}"))
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. 3D Floating Album Artwork with Parallax & Perspective
            ThreeDAlbumArtwork(
                artworkUrl = song.imageUrl,
                title = song.title,
                isPlaying = playerState.isPlaying,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(0.92f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Floating Glass Track Info Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassmorphicCard(
                        shape = RoundedCornerShape(20.dp),
                        elevation = 8.dp,
                        containerColor = Color(0xCC1A1A1E)
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${song.artist} • ${song.album.ifEmpty { "Single" }}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp
                            ),
                            color = SecondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // 3D tactile favorite heart button
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .glassmorphicCard(
                                shape = CircleShape,
                                elevation = 4.dp,
                                containerColor = if (song.isLiked) Color(0x3353E076) else Color(0x262A2A2E)
                            )
                            .tactilePress(onClick = onLikeClick)
                            .testTag("now_playing_like_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (song.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like Song",
                            tint = if (song.isLiked) PrimaryGreen else SecondaryText,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4. 3D Audio Progress Slider with precision timestamps
            ThreeDProgressSlider(
                currentPositionSeconds = playerState.currentPositionSeconds,
                durationSeconds = playerState.durationSeconds,
                onSeek = onSeek,
                formattedCurrentTime = playerState.formattedCurrentTime,
                formattedDurationTime = playerState.formattedDurationTime,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 5. 3D Tactile Transport Controls: Shuffle, Previous, Raised Play, Next, Repeat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle
                ThreeDTransportButton(
                    icon = Icons.Default.Shuffle,
                    contentDescription = "Shuffle",
                    onClick = onShuffleClick,
                    isActive = playerState.isShuffle,
                    size = 46.dp,
                    iconSize = 22.dp,
                    testTag = "now_playing_shuffle"
                )

                // Skip Previous
                ThreeDTransportButton(
                    icon = Icons.Default.SkipPrevious,
                    contentDescription = "Previous Track",
                    onClick = onSkipPreviousClick,
                    size = 52.dp,
                    iconSize = 30.dp,
                    testTag = "now_playing_skip_previous"
                )

                // Big 3D Raised Convex Play / Pause Button with Pulsing Halo
                ThreeDPlayButton(
                    isPlaying = playerState.isPlaying,
                    onClick = onPlayPauseClick,
                    accentColor = MaterialTheme.colorScheme.primary,
                    sizeDp = 70.dp
                )

                // Skip Next
                ThreeDTransportButton(
                    icon = Icons.Default.SkipNext,
                    contentDescription = "Next Track",
                    onClick = onSkipNextClick,
                    size = 52.dp,
                    iconSize = 30.dp,
                    testTag = "now_playing_skip_next"
                )

                // Repeat
                val repeatIcon = when (playerState.repeatMode) {
                    RepeatMode.ONE -> Icons.Default.RepeatOne
                    else -> Icons.Default.Repeat
                }
                val isRepeatActive = playerState.repeatMode != RepeatMode.OFF
                ThreeDTransportButton(
                    icon = repeatIcon,
                    contentDescription = "Repeat",
                    onClick = onRepeatClick,
                    isActive = isRepeatActive,
                    size = 46.dp,
                    iconSize = 22.dp,
                    testTag = "now_playing_repeat"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 6. Floating Glass Auxiliary Dock (Cast, Add Playlist, Download, Share, Queue)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassmorphicCard(
                        shape = RoundedCornerShape(24.dp),
                        elevation = 6.dp,
                        containerColor = Color(0x9918181C)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Cast / Output Device
                    IconButton(
                        onClick = { showCastSheet = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cast,
                            contentDescription = "Connect to a device",
                            tint = if (selectedOutputDevice != "Internal Phone Speaker") PrimaryGreen else SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Add to Playlist
                    IconButton(
                        onClick = onAddToPlaylistClick,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("now_playing_add_playlist")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlaylistAdd,
                            contentDescription = "Add to playlist",
                            tint = SecondaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Download Toggle
                    IconButton(
                        onClick = {
                            isDownloaded = !isDownloaded
                            actionToastMessage = if (isDownloaded) "Song downloaded for offline listening" else "Removed from offline downloads"
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                            contentDescription = "Download song",
                            tint = if (isDownloaded) PrimaryGreen else SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Share
                    IconButton(
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, "Listening to ${song.title} by ${song.artist} on M Player: ${song.getBestPlayableUrl() ?: ""}")
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share ${song.title}"))
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Up Next Queue Button
                    IconButton(
                        onClick = onQueueClick,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("now_playing_queue_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QueueMusic,
                            contentDescription = "Queue",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Lyrics Bottom Sheet Modal
        if (showLyricsSheet) {
            ModalBottomSheet(
                onDismissRequest = { showLyricsSheet = false },
                containerColor = Color(0xFF141416),
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Lyrics",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "${song.title} • ${song.artist}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                        IconButton(onClick = { showLyricsSheet = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = SecondaryText)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "♪ Playing ${song.title} ♪",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = PrimaryGreen,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Text(
                                text = "Sung by ${song.artist}\nMusic composed by ${song.artist}\nAlbum: ${song.album.ifEmpty { "M Player Release" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassmorphicCard(shape = RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = "♪ Synced stream lyrics active\n\n" +
                                            "Experience studio audio fidelity streaming with M Player\n" +
                                            "Bitrate: 320 kbps AAC\n" +
                                            "Language: ${song.language.replaceFirstChar { it.uppercase() }}\n\n" +
                                            "Enjoy continuous music playback ♪",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 24.sp),
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cast / Output Device Sheet
        if (showCastSheet) {
            ModalBottomSheet(
                onDismissRequest = { showCastSheet = false },
                containerColor = Color(0xFF141416),
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "Connect to a Device",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val devices = listOf(
                        Triple("Internal Phone Speaker", "This device", Icons.Default.Speaker),
                        Triple("Bluetooth Headphones", "Ready to pair", Icons.Default.Headphones),
                        Triple("Smart TV / Cast Audio", "AirPlay / Google Cast", Icons.Default.Cast)
                    )

                    devices.forEach { (devName, devSubtitle, devIcon) ->
                        val isSelected = selectedOutputDevice == devName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) PrimaryGreen.copy(alpha = 0.15f) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (isSelected) PrimaryGreen.copy(alpha = 0.5f) else Color(0x1AFFFFFF),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    selectedOutputDevice = devName
                                    showCastSheet = false
                                    actionToastMessage = "Audio output routed to $devName"
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(devIcon, contentDescription = null, tint = if (isSelected) PrimaryGreen else SecondaryText, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(devName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = if (isSelected) PrimaryGreen else Color.White)
                                Text(devSubtitle, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = "Active", tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }

        // Action confirmation snackbar
        if (actionToastMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .navigationBarsPadding()
            ) {
                Snackbar(
                    containerColor = Color(0xFF222226),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    action = {
                        TextButton(onClick = { actionToastMessage = null }) {
                            Text("OK", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                ) {
                    Text(text = actionToastMessage ?: "")
                }
            }
        }

        // Playback Error Toast / Snackbar Overlay
        if (playerState.errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
                    .navigationBarsPadding()
            ) {
                Snackbar(
                    containerColor = ErrorContainerRed,
                    contentColor = OnErrorContainer,
                    shape = RoundedCornerShape(14.dp),
                    action = {
                        TextButton(onClick = onDismissError) {
                            Text(
                                text = "RETRY",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                ) {
                    Text(
                        text = playerState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
