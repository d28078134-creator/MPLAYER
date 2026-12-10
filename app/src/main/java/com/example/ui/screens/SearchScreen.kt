package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Song
import com.example.player.PlayerUiState
import com.example.player.SearchUiState
import com.example.ui.components.SongItemRow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SurfaceContainer

data class BrowseCategory(val title: String, val searchQuery: String, val color1: Color, val color2: Color)

@Composable
fun SearchScreen(
    searchQuery: String,
    searchState: SearchUiState,
    playerState: PlayerUiState,
    onQueryChange: (String) -> Unit,
    onSongClick: (Song, List<Song>) -> Unit,
    onSongMoreClick: (Song) -> Unit,
    onLoadMore: () -> Unit = {},
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val quickArtists = remember {
        listOf("Anirudh", "A.R. Rahman", "Yuvan Shankar Raja", "Sid Sriram", "Harris Jayaraj", "Ilaiyaraaja", "Santhosh Narayanan", "GV Prakash")
    }

    val categories = remember {
        listOf(
            BrowseCategory("Tamil Hits 2024", "Tamil Hits 2024", Color(0xFFE11D48), Color(0xFFBE123C)),
            BrowseCategory("Anirudh Mass", "Anirudh Ravichander", Color(0xFF7C3AED), Color(0xFF4C1D95)),
            BrowseCategory("A.R. Rahman Classics", "A.R. Rahman Tamil Hits", Color(0xFF0D9488), Color(0xFF115E59)),
            BrowseCategory("Tamil Melodies", "Tamil Melody Songs", Color(0xFFDB2777), Color(0xFF9D174D)),
            BrowseCategory("Tamil 90s Hits", "Tamil 90s Hits", Color(0xFFEA580C), Color(0xFF9A3412)),
            BrowseCategory("Love Duets", "Tamil Love Duets", Color(0xFFCA8A04), Color(0xFF854D0E)),
            BrowseCategory("Synthwave & Indie", "Tamil Indie", Color(0xFF059669), Color(0xFF065F46)),
            BrowseCategory("Workout & Mass", "Tamil Workout Anthems", Color(0xFF2563EB), Color(0xFF1E40AF))
        )
    }

    val listState = rememberLazyListState()

    // Detect when user scrolls near the bottom (at 75% or within last 4 items)
    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisibleItem >= (totalItems * 0.75).toInt().coerceAtLeast(totalItems - 4)
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore &&
            !searchState.isLoading &&
            !searchState.isLoadingMore &&
            searchState.hasMore &&
            searchState.loadMoreErrorMessage == null &&
            searchState.results.isNotEmpty()
        ) {
            onLoadMore()
        }
    }

    // Scroll to top when user starts a fresh search
    LaunchedEffect(searchState.query) {
        if (searchState.query.isNotBlank() && searchState.currentPage == 1) {
            listState.scrollToItem(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF131313))
            .statusBarsPadding()
            .testTag("search_screen")
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        // Search Input Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            placeholder = { Text("Search songs, artists, Tamil albums...", color = SecondaryText) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = SecondaryText
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear",
                            tint = SecondaryText
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceContainer,
                unfocusedContainerColor = SurfaceContainer,
                focusedBorderColor = PrimaryGreen,
                unfocusedBorderColor = GlassStroke,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("search_input_field")
        )

        // Quick Artist Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickArtists) { artist ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, GlassStroke, RoundedCornerShape(16.dp))
                        .clickable { onQueryChange(artist) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = SecondaryText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (searchQuery.isNotBlank()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp, start = 8.dp, end = 8.dp)
            ) {
                if (searchState.isLoading) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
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
                                text = "Searching songs...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SecondaryText
                            )
                        }
                    }
                } else if (searchState.errorMessage != null && searchState.results.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = searchState.errorMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SecondaryText,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onRetry,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SurfaceContainer,
                                    contentColor = PrimaryGreen
                                )
                            ) {
                                Text("Try Again", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    val results = searchState.results
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val totalText = if (searchState.totalResults > results.size) " of ${searchState.totalResults}" else ""
                            Text(
                                text = "Results (${results.size}$totalText)",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = SecondaryText
                            )
                            if (searchState.isLoadingMore) {
                                Text(
                                    text = "Loading more...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryGreen
                                )
                            }
                        }
                    }

                    if (results.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "No results found",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Try another song, artist, or album.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SecondaryText
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = results,
                            key = { it.id }
                        ) { song ->
                            val isActive = playerState.currentSong?.id == song.id
                            SongItemRow(
                                song = song,
                                isActive = isActive,
                                isPlaying = playerState.isPlaying,
                                showDuration = true,
                                onClick = { onSongClick(song, results) },
                                onMoreClick = { onSongMoreClick(song) }
                            )
                        }

                        // Bottom Pagination Loading Indicator
                        if (searchState.isLoadingMore) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        color = PrimaryGreen,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Loading more songs...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryText
                                    )
                                }
                            }
                        }

                        // Bottom Pagination Retry State (preserves existing songs)
                        if (searchState.loadMoreErrorMessage != null) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SurfaceContainer)
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = searchState.loadMoreErrorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryText
                                    )
                                    TextButton(onClick = onLoadMore) {
                                        Text("Retry", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // End of results indicator
                        if (!searchState.hasMore && results.isNotEmpty() && !searchState.isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "All results loaded (${results.size} songs)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp, start = 16.dp, end = 16.dp)
            ) {
                item {
                    Text(
                        text = "Browse Categories",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (i in categories.indices step 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val cat1 = categories[i]
                                CategoryCard(
                                    cat = cat1,
                                    onClick = { onQueryChange(cat1.searchQuery) },
                                    modifier = Modifier.weight(1f)
                                )
                                if (i + 1 < categories.size) {
                                    val cat2 = categories[i + 1]
                                    CategoryCard(
                                        cat = cat2,
                                        onClick = { onQueryChange(cat2.searchQuery) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    cat: BrowseCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(96.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(cat.color1, cat.color2)
                )
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(
            text = cat.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            ),
            color = Color.White,
            modifier = Modifier.align(Alignment.TopStart)
        )
    }
}
