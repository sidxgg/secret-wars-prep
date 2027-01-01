package com.beyond.companion.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beyond.companion.R
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.ThemeMode
import com.beyond.companion.domain.model.WatchPathType
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    repository: BeyondRepository,
    onBack: () -> Unit
) {
    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(repository))
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = vm.generateJsonBackup()
                context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray()) }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = vm.generateCsvBackup()
                context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray()) }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (raw != null) vm.importJson(raw)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back")
                }
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
            }
        }

        state.statusMessage?.let { msg ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(msg, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Appearance
        item {
            SettingsCard("Appearance & Accessibility") {
                Text("Theme", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.preferences.themeMode == mode,
                            onClick = { vm.setThemeMode(mode) },
                            label = { Text(mode.displayName) }
                        )
                    }
                }
                ToggleRow(
                    title = "Material You Dynamic Colour",
                    checked = state.preferences.useDynamicColor,
                    onCheckedChange = vm::setDynamicColor
                )
                ToggleRow(
                    title = "Reduced Motion",
                    checked = state.preferences.reducedMotionOverride,
                    onCheckedChange = vm::setReducedMotion
                )
            }
        }

        // Preferred Watch Path
        item {
            SettingsCard("Preferred Watch Path") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WatchPathType.entries.forEach { path ->
                        FilterChip(
                            selected = state.preferences.preferredWatchPath == path,
                            onClick = { vm.setPreferredPath(path) },
                            label = { Text(path.displayName) }
                        )
                    }
                }
            }
        }

        // Google Account & Cloud Sync
        item {
            SettingsCard("Account & Cloud Synchronisation") {
                Text(
                    text = if (state.auth.isSignedIn) {
                        "Signed in as ${state.auth.displayName ?: state.auth.email}"
                    } else {
                        "Guest Mode (local offline tracking)"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Sync status: ${state.syncStatus.name.replace('_', ' ')}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.auth.isSignedIn) {
                        Button(onClick = vm::triggerSync) { Text("Sync Now") }
                        OutlinedButton(onClick = { vm.signOut(context) }) { Text("Sign Out") }
                    } else {
                        Button(onClick = { vm.signInWithGoogle(context) }) { Text("Sign in with Google") }
                    }
                }
            }
        }

        // Data Portability
        item {
            SettingsCard("Backup, Export & Import") {
                Text(
                    "Your watch progress belongs to you. Export a full JSON backup or readable CSV spreadsheet at any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { exportJsonLauncher.launch("beyond_backup.json") }) {
                        Text("Export JSON")
                    }
                    OutlinedButton(onClick = { exportCsvLauncher.launch("beyond_progress.csv") }) {
                        Text("Export CSV")
                    }
                }
                OutlinedButton(onClick = { importJsonLauncher.launch(arrayOf("application/json")) }) {
                    Text("Restore from JSON Backup")
                }
                TextButton(
                    onClick = { showDeleteDialog = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All Personal Data / Delete Account")
                }
            }
        }

        // About, Verification & TMDB Attribution
        item {
            SettingsCard("About & Data Attribution") {
                Text("BEYOND — A Multiverse Saga Watch Companion", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Catalogue Version: ${repository.catalogMetadata.catalogueVersion} · Verified ${repository.catalogMetadata.lastVerifiedDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(stringResource(R.string.unofficial_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.tmdb_attribution), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete all tracking data?") },
            text = { Text("This permanently deletes your local and cloud watch progress, notes, ratings, and viewing history. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        vm.deleteAllData(deleteAccount = state.auth.isSignedIn)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
