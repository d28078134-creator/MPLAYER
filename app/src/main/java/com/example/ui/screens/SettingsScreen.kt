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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import android.widget.Toast
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.spotify.model.SpotifyUser
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.PrimaryGreen
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SurfaceContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    streamingQuality: String = "High (320 kbps AAC)",
    equalizerPreset: String = "Bass Boost + Clear Vocals",
    normalizeVolume: Boolean = true,
    pureBlackEnabled: Boolean = true,
    crossfadeEnabled: Boolean = false,
    userName: String = "Tamil Music Enthusiast",
    userEmail: String = "user@mplayer.audio",
    isLoggedIn: Boolean = false,
    sleepTimerMinutesLeft: Int? = null,
    sleepTimerFormattedRemaining: String? = null,
    spotifyUser: SpotifyUser? = null,
    isSpotifyConnected: Boolean = false,
    onConnectSpotify: () -> Unit = {},
    onDisconnectSpotify: () -> Unit = {},
    onQualityChanged: (String) -> Unit = {},
    onEqualizerChanged: (String) -> Unit = {},
    onNormalizeChanged: (Boolean) -> Unit = {},
    onPureBlackChanged: (Boolean) -> Unit = {},
    onCrossfadeChanged: (Boolean) -> Unit = {},
    onProfileUpdated: (String, String) -> Unit = { _, _ -> },
    onOpenAuth: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSetSleepTimer: (Int) -> Unit = {},
    onSetCustomSleepTimer: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onNavigateToCustomize: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToAddSong: () -> Unit = {},
    onOpenWebPage: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showQualityDialog by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showCustomTimerDialog by remember { mutableStateOf(false) }
    var customHoursText by remember { mutableStateOf("") }
    var customMinutesText by remember { mutableStateOf("") }
    var customSecondsText by remember { mutableStateOf("") }
    var customTimerError by remember { mutableStateOf<String?>(null) }
    var cacheClearedToast by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF131313))
            .statusBarsPadding()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(bottom = 120.dp, start = 16.dp, end = 16.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }

        // Account Profile Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceContainer)
                    .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                    .clickable { onNavigateToProfile() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Profile",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$userEmail • View Profile & Cloud Sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }

                IconButton(onClick = { onNavigateToProfile() }) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Profile",
                        tint = SecondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (isLoggedIn) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSignOut)
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                        .testTag("settings_logout_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = "Log Out",
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Log Out",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFFF5252)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PrimaryGreen.copy(alpha = 0.12f))
                        .border(1.dp, PrimaryGreen.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenAuth)
                        .padding(vertical = 12.dp, horizontal = 14.dp)
                        .testTag("settings_sign_in_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Sign In",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sign In with Google",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = PrimaryGreen
                        )
                        Text(
                            text = "Sync playlists and liked songs to the cloud",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        // Section: Connected Services
        item {
            SettingsSectionHeader("CONNECTED SERVICES")
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, GlassStroke, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1DB954).copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = "Spotify",
                                tint = Color(0xFF1DB954),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Spotify",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                if (isSpotifyConnected) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF1DB954))
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Connected",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF1DB954)
                                    )
                                }
                            }
                            if (isSpotifyConnected) {
                                Text(
                                    text = spotifyUser?.displayName ?: "Spotify User",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            } else {
                                Text(
                                    text = "Connect your Spotify account for metadata and search integration.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isSpotifyConnected) {
                        OutlinedButton(
                            onClick = onDisconnectSpotify,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Disconnect Spotify", color = Color(0xFFFF5252), fontSize = 13.sp)
                        }
                    } else {
                        Button(
                            onClick = onConnectSpotify,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Connect Spotify", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Google Account Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceContainer)
                    .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF4285F4).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Google",
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Google",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        if (isLoggedIn) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1DB954))
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Connected",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1DB954)
                            )
                        }
                    }
                    Text(
                        text = if (isLoggedIn) userEmail else "Not connected",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            SettingsItemRow(
                icon = Icons.Default.CloudUpload,
                title = "Upload Song to Cloud",
                subtitle = "Upload audio & artwork to Cloudinary and sync to Firestore",
                onClick = onNavigateToAddSong
            )

            Spacer(modifier = Modifier.height(20.dp))
        }

        // Section: Audio Quality & Playback
        item {
            SettingsSectionHeader("AUDIO QUALITY & PLAYBACK")
        }

        item {
            SettingsItemRow(
                icon = Icons.Default.Headphones,
                title = "Streaming Quality",
                subtitle = streamingQuality,
                onClick = { showQualityDialog = true }
            )
            SettingsItemRow(
                icon = Icons.Default.Equalizer,
                title = "Hardware Equalizer & DSP",
                subtitle = equalizerPreset,
                onClick = { showEqualizerSheet = true }
            )
            SettingsSwitchRow(
                icon = Icons.Default.GraphicEq,
                title = "Audio Normalization",
                subtitle = "Match volume levels across tracks automatically",
                checked = normalizeVolume,
                onCheckedChange = onNormalizeChanged
            )
            SettingsSwitchRow(
                icon = Icons.Default.Tune,
                title = "Seamless Crossfade",
                subtitle = "Transition smoothly between songs without silence",
                checked = crossfadeEnabled,
                onCheckedChange = onCrossfadeChanged
            )
            SettingsItemRow(
                icon = Icons.Default.Timer,
                title = "Sleep Timer",
                subtitle = when {
                    sleepTimerMinutesLeft == -1 -> "End of current song"
                    sleepTimerFormattedRemaining != null -> "$sleepTimerFormattedRemaining remaining"
                    sleepTimerMinutesLeft != null -> "$sleepTimerMinutesLeft minutes remaining"
                    else -> "Turn off audio after duration"
                },
                onClick = { showSleepTimerDialog = true }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Section: Storage & Theme
        item {
            SettingsSectionHeader("STORAGE & DISPLAY")
        }

        item {
            SettingsItemRow(
                icon = Icons.Default.Palette,
                title = "Customize M Player",
                subtitle = "Themes, accent colors, home sections, player styles",
                onClick = onNavigateToCustomize
            )
            SettingsItemRow(
                icon = Icons.Default.SdCard,
                title = "Offline Storage & Cache",
                subtitle = if (cacheClearedToast) "Cache Cleared (0 MB used)" else "142 MB cached • Fast Local Storage",
                onClick = { showStorageDialog = true }
            )
            SettingsSwitchRow(
                icon = Icons.Default.DarkMode,
                title = "Pure AMOLED Black",
                subtitle = "Deep contrast high-efficiency dark theme",
                checked = pureBlackEnabled,
                onCheckedChange = onPureBlackChanged
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Section: About
        item {
            SettingsSectionHeader("ABOUT & ENGINE")
        }

        item {
            SettingsItemRow(
                icon = Icons.Default.Info,
                title = "M Player Audio Engine",
                subtitle = "v2.0 • Media3 ExoPlayer • Tamil Hi-Res Audio"
            )
            SettingsItemRow(
                icon = Icons.Default.Language,
                title = "Web Music Portal",
                subtitle = "Browse web music sources with pull-to-refresh",
                onClick = { onOpenWebPage("https://www.jiosaavn.com", "JioSaavn Web Music") }
            )
        }
    }

    // Streaming Quality Dialog
    if (showQualityDialog) {
        val qualities = listOf(
            "High (320 kbps AAC)" to "Ultra high-fidelity acoustic streaming",
            "Normal (160 kbps MP3)" to "Balanced audio quality and data usage",
            "Data Saver (96 kbps)" to "Optimized for mobile data networks",
            "Automatic" to "Adapts dynamically to network speed"
        )
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = {
                Text(
                    text = "Streaming Audio Quality",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    qualities.forEach { (quality, desc) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onQualityChanged(quality)
                                    showQualityDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = streamingQuality == quality,
                                onClick = {
                                    onQualityChanged(quality)
                                    showQualityDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = PrimaryGreen,
                                    unselectedColor = SecondaryText
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = quality,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) {
                    Text("DONE", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = Color(0xFF1E1E1E)
        )
    }

    // Sleep Timer Dialog
    if (showSleepTimerDialog) {
        val timerOptions = listOf(
            0 to "Turn Off Timer",
            15 to "15 Minutes",
            30 to "30 Minutes",
            45 to "45 Minutes",
            60 to "1 Hour",
            -1 to "End of Current Song"
        )
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            title = {
                Text(
                    text = "Sleep Timer",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    timerOptions.forEach { (mins, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onSetSleepTimer(mins)
                                    showSleepTimerDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (sleepTimerMinutesLeft == mins) || (mins == 0 && sleepTimerMinutesLeft == null),
                                onClick = {
                                    onSetSleepTimer(mins)
                                    showSleepTimerDialog = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = PrimaryGreen,
                                    unselectedColor = SecondaryText
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val presetMinutes = listOf(15, 30, 45, 60, -1)
                    val isCustomActive = sleepTimerMinutesLeft != null && sleepTimerMinutesLeft !in presetMinutes && sleepTimerMinutesLeft > 0

                    // Custom Sleep Timer option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                showSleepTimerDialog = false
                                customHoursText = ""
                                customMinutesText = ""
                                customSecondsText = ""
                                customTimerError = null
                                showCustomTimerDialog = true
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isCustomActive,
                            onClick = {
                                showSleepTimerDialog = false
                                customHoursText = ""
                                customMinutesText = ""
                                customSecondsText = ""
                                customTimerError = null
                                showCustomTimerDialog = true
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = PrimaryGreen,
                                unselectedColor = SecondaryText
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isCustomActive && sleepTimerFormattedRemaining != null) "Custom ($sleepTimerFormattedRemaining remaining)" else "Custom Sleep Timer...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isCustomActive) PrimaryGreen else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepTimerDialog = false }) {
                    Text("DONE", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = Color(0xFF1E1E1E)
        )
    }

    // Custom Sleep Timer Input Dialog
    if (showCustomTimerDialog) {
        AlertDialog(
            onDismissRequest = { showCustomTimerDialog = false },
            title = {
                Text(
                    text = "Custom Sleep Timer",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Enter duration to automatically turn off audio:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customHoursText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() }) {
                                    customHoursText = input
                                    customTimerError = null
                                }
                            },
                            label = { Text("Hours") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                unfocusedBorderColor = Color(0xFF333333),
                                focusedLabelColor = PrimaryGreen,
                                unfocusedLabelColor = SecondaryText,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = PrimaryGreen
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customMinutesText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() }) {
                                    customMinutesText = input
                                    customTimerError = null
                                }
                            },
                            label = { Text("Mins") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                unfocusedBorderColor = Color(0xFF333333),
                                focusedLabelColor = PrimaryGreen,
                                unfocusedLabelColor = SecondaryText,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = PrimaryGreen
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customSecondsText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() }) {
                                    customSecondsText = input
                                    customTimerError = null
                                }
                            },
                            label = { Text("Secs") },
                            placeholder = { Text("0") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                unfocusedBorderColor = Color(0xFF333333),
                                focusedLabelColor = PrimaryGreen,
                                unfocusedLabelColor = SecondaryText,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = PrimaryGreen
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (customTimerError != null) {
                        Text(
                            text = customTimerError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val hours = customHoursText.trim().toIntOrNull() ?: 0
                        val minutes = customMinutesText.trim().toIntOrNull() ?: 0
                        val seconds = customSecondsText.trim().toIntOrNull() ?: 0

                        val isAllBlank = customHoursText.isBlank() && customMinutesText.isBlank() && customSecondsText.isBlank()

                        if (isAllBlank) {
                            val errorMsg = "Please enter hours, minutes, or seconds"
                            customTimerError = errorMsg
                            Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }

                        if (hours < 0 || minutes < 0 || seconds < 0) {
                            val errorMsg = "Duration cannot be negative"
                            customTimerError = errorMsg
                            Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }

                        if (hours == 0 && minutes == 0 && seconds == 0) {
                            val errorMsg = "Duration must be greater than 0"
                            customTimerError = errorMsg
                            Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }

                        onSetCustomSleepTimer(hours, minutes, seconds)
                        showCustomTimerDialog = false

                        val parts = mutableListOf<String>()
                        if (hours > 0) parts.add("$hours hr")
                        if (minutes > 0) parts.add("$minutes min")
                        if (seconds > 0) parts.add("$seconds sec")
                        val formattedDuration = parts.joinToString(" ")
                        Toast.makeText(context, "Sleep timer set for $formattedDuration", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("START", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimerDialog = false }) {
                    Text("CANCEL", color = SecondaryText)
                }
            },
            containerColor = Color(0xFF1E1E1E)
        )
    }

    // Equalizer Bottom Sheet
    if (showEqualizerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEqualizerSheet = false },
            containerColor = Color(0xFF181818),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            EqualizerBottomSheetContent(
                currentPreset = equalizerPreset,
                onPresetSelected = { preset ->
                    onEqualizerChanged(preset)
                },
                onClose = { showEqualizerSheet = false }
            )
        }
    }

    // Profile Edit Dialog
    if (showProfileDialog) {
        var tempName by remember { mutableStateOf(userName) }
        var tempEmail by remember { mutableStateOf(userEmail) }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = {
                Text(
                    text = "Edit User Profile",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        label = { Text("Display Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryGreen,
                            unfocusedBorderColor = GlassStroke,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tempEmail,
                        onValueChange = { tempEmail = it },
                        label = { Text("Email Address") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryGreen,
                            unfocusedBorderColor = GlassStroke,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onProfileUpdated(tempName.ifBlank { "User" }, tempEmail.ifBlank { "user@mplayer.audio" })
                        showProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("SAVE", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text("CANCEL", color = SecondaryText)
                }
            },
            containerColor = Color(0xFF1E1E1E)
        )
    }

    // Storage / Cache Dialog
    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            title = {
                Text(
                    text = "Storage & Cache Manager",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "M Player stores audio metadata and cached album artworks locally for instant browsing. You can clear the cache anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        cacheClearedToast = true
                        showStorageDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Icon(
                        imageVector = Icons.Default.CleaningServices,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("CLEAR CACHE", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStorageDialog = false }) {
                    Text("CLOSE", color = SecondaryText)
                }
            },
            containerColor = Color(0xFF1E1E1E)
        )
    }
}

@Composable
private fun EqualizerBottomSheetContent(
    currentPreset: String,
    onPresetSelected: (String) -> Unit,
    onClose: () -> Unit
) {
    val presets = listOf(
        "Bass Boost + Clear Vocals",
        "Acoustic & Melody",
        "Mass Beats & Punch",
        "Classical & Carnatic",
        "Club / Party Anthems",
        "Flat / Studio Monitor"
    )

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
            Text(
                text = "Equalizer Presets",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = SecondaryText)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        presets.forEach { preset ->
            val isSelected = currentPreset == preset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) PrimaryGreen.copy(alpha = 0.15f) else Color.Transparent)
                    .clickable { onPresetSelected(preset) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = if (isSelected) PrimaryGreen else SecondaryText,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = preset,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            fontSize = 11.sp
        ),
        color = SecondaryText,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp, start = 4.dp)
    )
}

@Composable
private fun SettingsItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryGreen,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryGreen,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = PrimaryGreen,
                uncheckedThumbColor = SecondaryText,
                uncheckedTrackColor = SurfaceContainer
            )
        )
    }
}
