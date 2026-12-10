package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.player.MusicPlayerViewModel
import com.example.ui.theme.BackgroundDark
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh

data class AccentColorOption(
    val key: String,
    val name: String,
    val color: Color
)

@Composable
fun CustomizeScreen(
    viewModel: MusicPlayerViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeMode by viewModel.themeMode.collectAsState()
    val accentColor by viewModel.accentColor.collectAsState()
    val homeRecentlyPlayed by viewModel.homeShowRecentlyPlayed.collectAsState()
    val homeTamilHits by viewModel.homeShowTamilHits.collectAsState()
    val homeMelodies by viewModel.homeShowMelodies.collectAsState()
    val homeMass by viewModel.homeShowMass.collectAsState()
    val homeRomantic by viewModel.homeShowRomantic.collectAsState()
    val home90s by viewModel.homeShow90s.collectAsState()
    val homePlaylists by viewModel.homeShowPlaylists.collectAsState()
    val miniPlayerEnabled by viewModel.miniPlayerEnabled.collectAsState()
    val miniPlayerArtwork by viewModel.miniPlayerArtwork.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val largerText by viewModel.largerText.collectAsState()
    val reducedMotion by viewModel.reducedMotion.collectAsState()

    val isAudioNormalization by viewModel.isAudioNormalizationEnabled.collectAsState()
    val isCrossfade by viewModel.isCrossfadeEnabled.collectAsState()

    var showResetDialog by remember { mutableStateOf(false) }

    val accentOptions = remember {
        listOf(
            AccentColorOption("green", "Emerald", Color(0xFF53E076)),
            AccentColorOption("ocean", "Ocean Blue", Color(0xFF38BDF8)),
            AccentColorOption("purple", "Amethyst", Color(0xFFA855F7)),
            AccentColorOption("red", "Ruby Red", Color(0xFFEF4444)),
            AccentColorOption("orange", "Sunset", Color(0xFFF97316)),
            AccentColorOption("amber", "Golden Amber", Color(0xFFF59E0B))
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = SurfaceContainerHigh,
            title = {
                Text("Reset Customization", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            },
            text = {
                Text(
                    "This will restore your theme, accent color, and home sections to default settings. Your saved playlists and liked songs will remain untouched.",
                    color = SecondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetCustomization()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = SecondaryText)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("customize_screen")
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.testTag("customize_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Customize M Player",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Appearance & Themes
            item {
                SectionHeader(title = "Appearance", icon = Icons.Default.Contrast)
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Theme Mode",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeChoiceChip(
                                label = "Dark",
                                isSelected = themeMode == "dark",
                                onClick = { viewModel.setThemeMode("dark") },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeChoiceChip(
                                label = "AMOLED",
                                isSelected = themeMode == "amoled",
                                onClick = { viewModel.setThemeMode("amoled") },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeChoiceChip(
                                label = "Light",
                                isSelected = themeMode == "light",
                                onClick = { viewModel.setThemeMode("light") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Accent Color
            item {
                SectionHeader(title = "Accent Color", icon = Icons.Default.ColorLens)
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Select primary neon highlight",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(accentOptions) { opt ->
                                val isSelected = accentColor.equals(opt.key, ignoreCase = true)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clickable { viewModel.setAccentColor(opt.key) }
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(opt.color)
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) Color.White else GlassStroke,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = Color.Black,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = opt.name,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else SecondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Home Screen Sections
            item {
                SectionHeader(title = "Home Screen Sections", icon = Icons.Default.Home)
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                        .padding(vertical = 8.dp)
                ) {
                    Column {
                        CustomizeSwitchRow(
                            title = "Recently Played",
                            subtitle = "Show your recently listened tracks",
                            checked = homeRecentlyPlayed,
                            onCheckedChange = { viewModel.setHomeSectionVisibility("recently_played", it) }
                        )
                        CustomizeDivider()
                        CustomizeSwitchRow(
                            title = "Tamil Hits 2024",
                            subtitle = "Top charts & trending Kollywood releases",
                            checked = homeTamilHits,
                            onCheckedChange = { viewModel.setHomeSectionVisibility("tamil_hits", it) }
                        )
                        CustomizeDivider()
                        CustomizeSwitchRow(
                            title = "Melodies & Indie",
                            subtitle = "Soulful Tamil melody tracks",
                            checked = homeMelodies,
                            onCheckedChange = { viewModel.setHomeSectionVisibility("melodies", it) }
                        )
                        CustomizeDivider()
                        CustomizeSwitchRow(
                            title = "Mass & Workout",
                            subtitle = "High energy gym and mass beats",
                            checked = homeMass,
                            onCheckedChange = { viewModel.setHomeSectionVisibility("mass", it) }
                        )
                        CustomizeDivider()
                        CustomizeSwitchRow(
                            title = "Romantic Duets",
                            subtitle = "Classic & contemporary love songs",
                            checked = homeRomantic,
                            onCheckedChange = { viewModel.setHomeSectionVisibility("romantic", it) }
                        )
                        CustomizeDivider()
                        CustomizeSwitchRow(
                            title = "Tamil 90s Classics",
                            subtitle = "Golden 90s hits and nostalgic classics",
                            checked = home90s,
                            onCheckedChange = { viewModel.setHomeSectionVisibility("tamil_90s", it) }
                        )
                        CustomizeDivider()
                        CustomizeSwitchRow(
                            title = "Your Playlists",
                            subtitle = "Show created & customized playlists on Home",
                            checked = homePlaylists,
                            onCheckedChange = { viewModel.setHomeSectionVisibility("playlists", it) }
                        )
                    }
                }
            }

            // Player Customization
            item {
                SectionHeader(title = "Player Preferences", icon = Icons.Default.PlayCircle)
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                        .padding(vertical = 8.dp)
                ) {
                    Column {
                        CustomizeSwitchRow(
                            title = "Persistent Mini Player",
                            subtitle = "Show docked bottom bar when browsing",
                            checked = miniPlayerEnabled,
                            onCheckedChange = { viewModel.setMiniPlayerEnabled(it) }
                        )
                        CustomizeDivider()
                        CustomizeSwitchRow(
                            title = "Mini Player Artwork",
                            subtitle = "Show album cover art inside mini player",
                            checked = miniPlayerArtwork,
                            onCheckedChange = { viewModel.setMiniPlayerArtwork(it) }
                        )
                        CustomizeDivider()
                        CustomizeSwitchRow(
                            title = "Audio Normalization",
                            subtitle = "Keep balanced volume across all songs",
                            checked = isAudioNormalization,
                            onCheckedChange = { viewModel.setAudioNormalization(it) }
                        )
                        CustomizeDivider()
                        CustomizeSwitchRow(
                            title = "Crossfade Transitions",
                            subtitle = "Smooth gapless fade between tracks",
                            checked = isCrossfade,
                            onCheckedChange = { viewModel.setCrossfade(it) }
                        )
                    }
                }
            }

            // Notifications & Lock Screen
            item {
                SectionHeader(title = "Notifications & Lock Screen", icon = Icons.Default.Notifications)
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Media Notification & Lock Screen",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "M Player uses official Android MediaSession foreground services to guarantee uninterrupted background playback and real-time interactive lock screen controls.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Language Selection
            item {
                SectionHeader(title = "Language", icon = Icons.Default.Language)
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeChoiceChip(
                                label = "System",
                                isSelected = appLanguage == "system",
                                onClick = { viewModel.setAppLanguage("system") },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeChoiceChip(
                                label = "English",
                                isSelected = appLanguage == "en",
                                onClick = { viewModel.setAppLanguage("en") },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeChoiceChip(
                                label = "தமிழ்",
                                isSelected = appLanguage == "ta",
                                onClick = { viewModel.setAppLanguage("ta") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Accessibility
            item {
                SectionHeader(title = "Accessibility", icon = Icons.Default.FormatSize)
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                        .padding(vertical = 8.dp)
                ) {
                    Column {
                        CustomizeSwitchRow(
                            title = "Larger Text",
                            subtitle = "Increase font scales for titles and metadata",
                            checked = largerText,
                            onCheckedChange = { viewModel.setLargerText(it) }
                        )
                        CustomizeDivider()
                        CustomizeSwitchRow(
                            title = "Reduced Motion",
                            subtitle = "Minimize animations and visual transitions",
                            checked = reducedMotion,
                            onCheckedChange = { viewModel.setReducedMotion(it) }
                        )
                    }
                }
            }

            // Reset to Default Button
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { showResetDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .border(1.dp, GlassStroke, RoundedCornerShape(12.dp))
                        .testTag("customize_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reset All Customizations to Default",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ThemeChoiceChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primary else SurfaceContainerHigh)
            .border(
                1.dp,
                if (isSelected) MaterialTheme.colorScheme.primary else GlassStroke,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CustomizeSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = SecondaryText
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = SecondaryText,
                uncheckedTrackColor = SurfaceContainerHigh
            )
        )
    }
}

@Composable
private fun CustomizeDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(GlassStroke.copy(alpha = 0.5f))
    )
}
