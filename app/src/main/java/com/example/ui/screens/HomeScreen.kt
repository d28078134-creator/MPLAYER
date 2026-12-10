package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import coil.compose.AsyncImage
import com.example.data.model.Playlist
import com.example.data.model.Song
import com.example.player.HomeDataState
import com.example.player.PlayerUiState
import com.example.ui.components.SongItemRow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SurfaceContainer

import com.example.data.auth.UserProfile
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    playerState: PlayerUiState,
    homeState: HomeDataState,
    allSongs: List<Song>,
    recentlyPlayed: List<Song>,
    allPlaylists: List<Playlist>,
    onSongClick: (Song, List<Song>) -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
    onViewAllHistory: () -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onRefresh: () -> Unit = {},
    userProfile: UserProfile? = null,
    currentUser: FirebaseUser? = null,
    onProfileClick: () -> Unit = {},
    onAddSongClick: () -> Unit = {},
    showRecentlyPlayed: Boolean = true,
    showTamilHits: Boolean = true,
    showMelodies: Boolean = true,
    showMass: Boolean = true,
    showRomantic: Boolean = true,
    show90s: Boolean = true,
    showPlaylists: Boolean = true,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val pullToRefreshState = rememberPullToRefreshState()
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Keep refreshing state synced with external homeState.isLoading
    LaunchedEffect(homeState.isLoading) {
        if (!homeState.isLoading) {
            isRefreshing = false
        }
    }

    var selectedCategoryChip by remember { mutableStateOf("All") }
    val categories = listOf("All", "Trending", "Melodies", "Mass Anthems", "Love", "90s Hits")

    val heroPlaylist = homeState.heroPlaylist ?: allPlaylists.firstOrNull()

    val avatarUrl = userProfile?.getAvatarUrl()?.ifBlank { null } ?: currentUser?.photoUrl?.toString()?.ifBlank { null }
    val displayName = userProfile?.displayName?.ifBlank { null } ?: currentUser?.displayName?.ifBlank { null } ?: "MP"
    val initials = remember(displayName) {
        val parts = displayName.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercase()}${parts[1].first().uppercase()}"
            parts.size == 1 && parts[0].isNotEmpty() -> parts[0].take(2).uppercase()
            else -> "MP"
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing || homeState.isLoading,
        onRefresh = {
            isRefreshing = true
            onRefresh()
            coroutineScope.launch {
                delay(1500)
                if (!homeState.isLoading) {
                    isRefreshing = false
                }
            }
        },
        state = pullToRefreshState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullToRefreshState,
                isRefreshing = isRefreshing || homeState.isLoading,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp),
                color = PrimaryGreen,
                containerColor = SurfaceContainer
            )
        }
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen"),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
        // Top App Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Logo brand
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_mplayer_logo),
                        contentDescription = "M Player Logo",
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "M Player",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            letterSpacing = 1.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onAddSongClick,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("home_upload_song_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.UploadFile,
                            contentDescription = "Upload Song",
                            tint = SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("home_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = SecondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // User Profile Avatar
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                            .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .clickable(onClick = onProfileClick)
                            .testTag("home_profile_avatar_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "Profile",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Greeting
        item {
            Text(
                text = "Good Day 👋",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Quick Category Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    val isSelected = selectedCategoryChip == category
                    Box(
                        modifier = Modifier
                            .shadow(
                                elevation = if (isSelected) 8.dp else 2.dp,
                                shape = RoundedCornerShape(20.dp),
                                spotColor = if (isSelected) PrimaryGreen.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.4f)
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) {
                                    Brush.verticalGradient(listOf(PrimaryGreen, Color(0xFF38B258)))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xE626262B), Color(0xCC18181B)))
                                }
                            )
                            .border(
                                1.dp,
                                if (isSelected) Color(0x80FFFFFF) else Color(0x1FFFFFFF),
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { selectedCategoryChip = category }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("filter_chip_$category")
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            ),
                            color = if (isSelected) Color(0xFF04210B) else Color.White
                        )
                    }
                }
            }
        }

        // Hero Card "MADE FOR YOU" / "TAMIL DAILY MIX"
        if (heroPlaylist != null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "FEATURED SPOTLIGHT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = PrimaryGreen,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = RoundedCornerShape(20.dp),
                                spotColor = Color.Black.copy(alpha = 0.75f),
                                ambientColor = Color.Black.copy(alpha = 0.4f)
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(Color(0x66FFFFFF), Color(0x14FFFFFF), Color(0x3353E076))
                                ),
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { onPlaylistClick(heroPlaylist) }
                            .testTag("hero_playlist_card")
                    ) {
                        // Artwork background
                        AsyncImage(
                            model = heroPlaylist.coverUrl
                                ?: "https://lh3.googleusercontent.com/aida-public/AB6AXuCAASNXPXUTzPLirS2MqBpqBb1WNBMD7DZeyT3Un1w-0Kq4OqFmkUAzcSGbfwGYCi_1QBIXdSwjWxT_5XMx6dOhgtB11C-BRwigb8Snj9lG5LKnaPBc-PfONdNzFMl4c-g2IZJPY7sDyxjMwx1yLXzXuyS67pcCrqU5rpbKmrTQe1IGPtf7fczuNrmk_giwU5jtOk7PIGCRZo4DI4Hn7JED5mt2R2RC5Ma49XLwLACB9vP3GPUSibYH",
                            contentDescription = heroPlaylist.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // 3D Glass Gradient Scrim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x22000000),
                                            Color(0xAA121216),
                                            Color(0xF50F0F12)
                                        )
                                    )
                                )
                        )

                        // Card Content
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = heroPlaylist.name,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 21.sp
                                        ),
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = heroPlaylist.description,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
                                        ),
                                        color = SecondaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                // 3D Convex Play Button with glow
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .shadow(10.dp, CircleShape, spotColor = PrimaryGreen.copy(alpha = 0.6f))
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    PrimaryGreen,
                                                    PrimaryGreen.copy(alpha = 0.88f),
                                                    Color(0xFF0D5E24)
                                                )
                                            )
                                        )
                                        .border(1.dp, Color(0x80FFFFFF), CircleShape)
                                        .clickable {
                                            heroPlaylist.songs.firstOrNull()?.let { onSongClick(it, heroPlaylist.songs) }
                                                ?: onPlaylistClick(heroPlaylist)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play Playlist",
                                        tint = Color(0xFF04210B),
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Loading indicator if fetching home sections
        if (homeState.isLoading) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = PrimaryGreen,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Loading Tamil music feeds...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                }
            }
        }

        // Recently Played Section
        val recentDisplay = recentlyPlayed.ifEmpty { allSongs.take(4) }.take(4)
        if (showRecentlyPlayed && recentDisplay.isNotEmpty() && (selectedCategoryChip == "All" || selectedCategoryChip == "Trending")) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recently Played",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .clickable(onClick = onViewAllHistory)
                            .testTag("view_all_history_button")
                    )
                }
            }

            items(recentDisplay) { song ->
                val isActive = playerState.currentSong?.id == song.id
                SongItemRow(
                    song = song,
                    isActive = isActive,
                    isPlaying = playerState.isPlaying,
                    showDuration = true,
                    onClick = { onSongClick(song, recentlyPlayed.ifEmpty { allSongs }) },
                    onMoreClick = { onSongMoreClick(song) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        // Section: Tamil Trending Hits (Horizontal Cards)
        val trendingSongs = homeState.tamilHits.ifEmpty { allSongs }
        if (showTamilHits && trendingSongs.isNotEmpty() && (selectedCategoryChip == "All" || selectedCategoryChip == "Trending")) {
            item {
                Text(
                    text = "Trending Tamil Hits 🔥",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(trendingSongs) { song ->
                        val isActive = playerState.currentSong?.id == song.id
                        SongCardItem(
                            song = song,
                            isActive = isActive,
                            isPlaying = playerState.isPlaying,
                            onClick = { onSongClick(song, trendingSongs) }
                        )
                    }
                }
            }
        }

        // Section: Tamil Melodies
        val melodies = homeState.tamilMelody
        if (showMelodies && melodies.isNotEmpty() && (selectedCategoryChip == "All" || selectedCategoryChip == "Melodies")) {
            item {
                Text(
                    text = "Soulful Tamil Melodies ✨",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(melodies) { song ->
                        val isActive = playerState.currentSong?.id == song.id
                        SongCardItem(
                            song = song,
                            isActive = isActive,
                            isPlaying = playerState.isPlaying,
                            onClick = { onSongClick(song, melodies) }
                        )
                    }
                }
            }
        }

        // Section: Tamil Mass / Anirudh Hits
        val massSongs = homeState.tamilMass
        if (showMass && massSongs.isNotEmpty() && (selectedCategoryChip == "All" || selectedCategoryChip == "Mass Anthems")) {
            item {
                Text(
                    text = "Mass Anthems & Anirudh Beats ⚡",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
                )
            }

            items(massSongs) { song ->
                val isActive = playerState.currentSong?.id == song.id
                SongItemRow(
                    song = song,
                    isActive = isActive,
                    isPlaying = playerState.isPlaying,
                    showDuration = true,
                    onClick = { onSongClick(song, massSongs) },
                    onMoreClick = { onSongMoreClick(song) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        // Section: Romantic & Love Duets
        val loveSongs = homeState.tamilLove
        if (showRomantic && loveSongs.isNotEmpty() && (selectedCategoryChip == "All" || selectedCategoryChip == "Love")) {
            item {
                Text(
                    text = "Romantic & Love Duets 💖",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(loveSongs) { song ->
                        val isActive = playerState.currentSong?.id == song.id
                        SongCardItem(
                            song = song,
                            isActive = isActive,
                            isPlaying = playerState.isPlaying,
                            onClick = { onSongClick(song, loveSongs) }
                        )
                    }
                }
            }
        }

        // Section: Tamil 90s Classics
        val songs90s = homeState.tamil90s
        if (show90s && songs90s.isNotEmpty() && (selectedCategoryChip == "All" || selectedCategoryChip == "90s Hits")) {
            item {
                Text(
                    text = "Evergreen Tamil 90s Classics 📻",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
                )
            }

            items(songs90s) { song ->
                val isActive = playerState.currentSong?.id == song.id
                SongItemRow(
                    song = song,
                    isActive = isActive,
                    isPlaying = playerState.isPlaying,
                    showDuration = true,
                    onClick = { onSongClick(song, songs90s) },
                    onMoreClick = { onSongMoreClick(song) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        // Section: Recommendations ("You May Also Like")
        val recs = homeState.recommendations
        if (recs.isNotEmpty() && selectedCategoryChip == "All") {
            item {
                Text(
                    text = "Recommended for You 🎧",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp)
                )
            }

            items(recs) { song ->
                val isActive = playerState.currentSong?.id == song.id
                SongItemRow(
                    song = song,
                    isActive = isActive,
                    isPlaying = playerState.isPlaying,
                    showDuration = true,
                    onClick = { onSongClick(song, recs) },
                    onMoreClick = { onSongMoreClick(song) },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        // Playlists Section
        val tamilPlaylists = allPlaylists.filter { it.id in listOf("tamil_daily_mix", "tamil_hits", "tamil_melodies", "tamil_love_songs") }
            .ifEmpty { allPlaylists.take(4) }

        if (showPlaylists && tamilPlaylists.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Curated Playlists",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(tamilPlaylists) { pl ->
                        Column(
                            modifier = Modifier
                                .width(140.dp)
                                .shadow(8.dp, RoundedCornerShape(16.dp), spotColor = Color.Black.copy(alpha = 0.6f))
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onPlaylistClick(pl) }
                                .testTag("tamil_playlist_${pl.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(140.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(Color(0x40FFFFFF), Color(0x10FFFFFF))
                                        ),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .background(Color(0xFF1E1E22))
                            ) {
                                if (pl.coverUrl != null) {
                                    AsyncImage(
                                        model = pl.coverUrl,
                                        contentDescription = pl.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pl.description,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp
                                ),
                                color = SecondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
fun SongCardItem(
    song: Song,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(136.dp)
            .shadow(
                elevation = if (isActive) 12.dp else 6.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = if (isActive) PrimaryGreen.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.6f)
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("song_card_${song.id}")
    ) {
        Box(
            modifier = Modifier
                .size(136.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(
                    1.dp,
                    if (isActive) {
                        Brush.verticalGradient(listOf(PrimaryGreen, Color(0x3353E076)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0x40FFFFFF), Color(0x0FFFFFFF)))
                    },
                    RoundedCornerShape(16.dp)
                )
                .background(Color(0xFF1C1C20)),
            contentAlignment = Alignment.Center
        ) {
            if (song.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = song.imageUrl,
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = if (isActive) PrimaryGreen else SecondaryText,
                    modifier = Modifier.size(36.dp)
                )
            }

            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x66000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(8.dp, CircleShape, spotColor = PrimaryGreen.copy(alpha = 0.6f))
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        PrimaryGreen,
                                        Color(0xFF0F6E2C)
                                    )
                                )
                            )
                            .border(1.dp, Color(0x80FFFFFF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color(0xFF04210B),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = song.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 14.sp
            ),
            color = if (isActive) PrimaryGreen else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp
            ),
            color = SecondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
