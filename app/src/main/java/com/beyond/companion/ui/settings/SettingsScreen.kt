package com.beyond.companion.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.BrowseLayoutMode
import com.beyond.companion.domain.model.ThemeMode
import com.beyond.companion.domain.model.WatchPathType

enum class SettingsCategory(val title: String) {
    APPEARANCE("Appearance"),
    WATCH("Watch Experience"),
    MEDIA("Media & TMDB"),
    ACCOUNT("Account & Cloud Sync"),
    DATA("Data & Backup"),
    ABOUT("About BEYOND")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSubScreen(
    category: SettingsCategory,
    repository: BeyondRepository,
    onBack: () -> Unit
) {
    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(repository))
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val auth by vm.authState.collectAsStateWithLifecycle()
    val syncStatus by vm.syncStatus.collectAsStateWithLifecycle()
    val statusMsg by vm.statusMessage.collectAsStateWithLifecycle()
    val enrichedCount by vm.tmdbEnrichedCount.collectAsStateWithLifecycle()
    val isEnriching by vm.isEnrichingTmdb.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pendingExportContent by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val createJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val content = pendingExportContent ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) } }
        }
        pendingExportContent = null
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val content = pendingExportContent ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) } }
        }
        pendingExportContent = null
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!raw.isNullOrBlank()) vm.importJson(raw)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(category.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            statusMsg?.let { msg ->
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        )
                    }
                }
            }

            when (category) {
                SettingsCategory.APPEARANCE -> {
                    item {
                        SettingsGroupCard("Theme") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = prefs.themeMode == mode,
                                        onClick = { vm.setThemeMode(mode) },
                                        label = { Text(mode.displayName) },
                                        shape = CircleShape
                                    )
                                }
                            }
                        }
                    }
                    item {
                        SettingsGroupCard("Visuals & Motion") {
                            SettingsToggleRow(
                                title = "Pitch-Black AMOLED Dark Mode",
                                subtitle = "Use true #000000 black whenever Dark or System Dark is active",
                                checked = prefs.amoledBlack,
                                onCheckedChange = vm::setAmoledBlack
                            )
                            SettingsToggleRow(
                                title = "Material You Dynamic Colour",
                                subtitle = "Adapt accents to your Android wallpaper",
                                checked = prefs.useDynamicColor,
                                onCheckedChange = vm::setDynamicColor
                            )
                            SettingsToggleRow(
                                title = "Comfortable Spacing",
                                subtitle = "Generous breathing room on cards and lists",
                                checked = prefs.comfortDensity,
                                onCheckedChange = vm::setComfortDensity
                            )
                            SettingsToggleRow(
                                title = "High-Contrast Borders",
                                subtitle = "Crisper card outlines on OLED screens",
                                checked = prefs.highContrastBorders,
                                onCheckedChange = vm::setHighContrastBorders
                            )
                            SettingsToggleRow(
                                title = "Reduced Motion",
                                subtitle = "Minimize transition animations across tabs",
                                checked = prefs.reducedMotionOverride,
                                onCheckedChange = vm::setReducedMotion
                            )
                        }
                    }
                }

                SettingsCategory.WATCH -> {
                    item {
                        SettingsGroupCard("Preferred Watch Path") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                WatchPathType.entries.forEach { path ->
                                    FilterChip(
                                        selected = prefs.preferredWatchPath == path,
                                        onClick = { vm.setPreferredWatchPath(path) },
                                        label = { Text(path.displayName) },
                                        shape = CircleShape
                                    )
                                }
                            }
                        }
                    }
                    item {
                        SettingsGroupCard("Default Explore View") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                BrowseLayoutMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = prefs.defaultExploreLayout == mode,
                                        onClick = { vm.setDefaultExploreLayout(mode) },
                                        label = { Text(mode.displayName) },
                                        shape = CircleShape
                                    )
                                }
                            }
                        }
                    }
                    item {
                        SettingsGroupCard("Tracking Preferences") {
                            SettingsToggleRow(
                                title = "Spoiler Shield",
                                subtitle = "Hide spoiler notes on title pages until tapped",
                                checked = prefs.spoilerShieldEnabled,
                                onCheckedChange = vm::setSpoilerShield
                            )
                            SettingsToggleRow(
                                title = "Show Unreleased Titles",
                                subtitle = "Include upcoming Phase 6 projects in catalogue",
                                checked = prefs.showUnreleasedTitles,
                                onCheckedChange = vm::setShowUnreleased
                            )
                            SettingsToggleRow(
                                title = "Auto-Advance Episodes",
                                subtitle = "Highlight the next episode right after checking one off",
                                checked = prefs.autoAdvanceEpisode,
                                onCheckedChange = vm::setAutoAdvanceEpisode
                            )
                        }
                    }
                }

                SettingsCategory.MEDIA -> {
                    item {
                        var tmdbInput by remember { mutableStateOf(prefs.userTmdbApiKey) }
                        LaunchedEffect(prefs.userTmdbApiKey) {
                            if (tmdbInput.isEmpty() && prefs.userTmdbApiKey.isNotEmpty()) {
                                tmdbInput = prefs.userTmdbApiKey
                            }
                        }

                        SettingsGroupCard("Official Posters & Trailers (TMDB)") {
                            Text(
                                text = "Paste your free TMDB v3 API key below to instantly load official posters, ratings, and official YouTube trailers for all 62 movies & series—no app rebuild required.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = tmdbInput,
                                onValueChange = { tmdbInput = it },
                                label = { Text("TMDB API Key (v3)") },
                                singleLine = true,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { vm.saveTmdbKeyAndSync(tmdbInput) },
                                    enabled = !isEnriching,
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isEnriching) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Text("Save & Fetch All Posters")
                                    }
                                }
                            }
                            Text(
                                text = "Currently synced: $enrichedCount / 62 titles",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                SettingsCategory.ACCOUNT -> {
                    item {
                        var nameInput by remember { mutableStateOf(prefs.localDisplayName) }
                        LaunchedEffect(prefs.localDisplayName) {
                            if (nameInput.isEmpty() && prefs.localDisplayName.isNotEmpty()) {
                                nameInput = prefs.localDisplayName
                            }
                        }

                        SettingsGroupCard("Local Profile Name") {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                label = { Text("Display Name") },
                                singleLine = true,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { vm.saveLocalDisplayName(nameInput) },
                                shape = CircleShape
                            ) {
                                Text("Save Name")
                            }
                        }
                    }

                    item {
                        SettingsGroupCard("Google Sign-In & Cloud Sync") {
                            Text(
                                text = if (auth.isSignedIn) {
                                    "Signed in as ${auth.displayName ?: auth.email}"
                                } else {
                                    "Guest Mode · Tracking stored privately on this device."
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Sync status: ${syncStatus.name.replace("_", " ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (auth.isSignedIn) {
                                    Button(onClick = { vm.syncNow() }, shape = CircleShape) {
                                        Text("Sync Now")
                                    }
                                    OutlinedButton(onClick = { vm.signOut(context) }, shape = CircleShape) {
                                        Text("Sign Out")
                                    }
                                } else {
                                    Button(
                                        onClick = { vm.signInWithGoogle(context) },
                                        shape = CircleShape
                                    ) {
                                        Text("Sign in with Google")
                                    }
                                }
                            }
                        }
                    }

                    if (!auth.isFirebaseConfigured) {
                        item {
                            SettingsGroupCard("How to Enable Google Sign-In") {
                                Text(
                                    text = "App SHA-1 Fingerprint: " + vm.getAppSha1() + "\n\n" +
                                        "1. In Firebase Console, add Android app com.beyond.companion with the SHA-1 above and enable Google Sign-In.\n" +
                                        "2. Download google-services.json, base64-encode it, and save it as GitHub Secret GOOGLE_SERVICES_JSON_BASE64.\n" +
                                        "3. Copy your Web Client ID from Firebase Auth → Google and save it as GitHub Secret GOOGLE_WEB_CLIENT_ID.\n" +
                                        "4. Re-run the GitHub Actions APK build.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                SettingsCategory.DATA -> {
                    item {
                        SettingsGroupCard("Export & Restore") {
                            Text(
                                text = "Your watch progress belongs to you. Export a full JSON backup or CSV spreadsheet anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        vm.exportJson { json ->
                                            pendingExportContent = json
                                            createJsonLauncher.launch("beyond-backup.json")
                                        }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Export JSON")
                                }
                                OutlinedButton(
                                    onClick = {
                                        vm.exportCsv { csv ->
                                            pendingExportContent = csv
                                            createCsvLauncher.launch("beyond-progress.csv")
                                        }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Export CSV")
                                }
                            }
                            Button(
                                onClick = { importJsonLauncher.launch(arrayOf("application/json")) },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Restore from JSON Backup")
                            }
                        }
                    }
                    item {
                        SettingsGroupCard("Reset & Danger Zone") {
                            OutlinedButton(
                                onClick = { vm.resetProgressOnly() },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Reset Watch Progress Only")
                            }
                            Button(
                                onClick = { showDeleteDialog = true },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Delete All Local Data")
                            }
                        }
                    }
                }

                SettingsCategory.ABOUT -> {
                    item {
                        SettingsGroupCard("BEYOND v2.0") {
                            Text(
                                text = "A Multiverse Saga Watch Companion designed to guide your preparation for Avengers: Secret Wars (officially scheduled for December 17, 2027).",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = repository.catalogMetadata.tmdbAttribution,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = repository.catalogMetadata.unofficialNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete all local data?") },
            text = { Text("This permanently clears all watch progress, ratings, notes, and settings on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteAllData(deleteCloud = false)
                        showDeleteDialog = false
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
