package com.beyond.companion.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.WatchPathType
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    repository: BeyondRepository,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedPath by remember { mutableStateOf(WatchPathType.ESSENTIAL) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "BEYOND",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Text(
                text = "Prepare for Avengers: Secret Wars without the overwhelm.",
                style = MaterialTheme.typography.displaySmall
            )

            Text(
                text = "Discover what connects across the multiverse, follow a curated watch path, and track every film and episode at your own pace.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose your starting watch path",
                    style = MaterialTheme.typography.titleMedium
                )
                WatchPathType.entries.forEach { path ->
                    val selected = path == selectedPath
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surface,
                                RoundedCornerShape(16.dp)
                            )
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { selectedPath = path }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (path == WatchPathType.ESSENTIAL) "${path.displayName} (Recommended)" else path.displayName,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = path.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = {
                    scope.launch {
                        isSigningIn = true
                        errorMessage = null
                        repository.updatePreferences {
                            it.copy(onboardingCompleted = true, preferredWatchPath = selectedPath)
                        }
                        val res = repository.signInWithGoogleAndMigrate(context)
                        isSigningIn = false
                        if (res.isSuccess) {
                            onFinished()
                        } else {
                            errorMessage = res.exceptionOrNull()?.message
                                ?: "Google sign-in unavailable. You can continue in Guest Mode and sign in later."
                        }
                    }
                },
                enabled = !isSigningIn,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                } else {
                    Text("Continue with Google")
                }
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        repository.updatePreferences {
                            it.copy(onboardingCompleted = true, preferredWatchPath = selectedPath)
                        }
                        onFinished()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Continue as Guest (Local Offline Mode)")
            }

            Text(
                text = "Unofficial fan-made companion. Not affiliated with Marvel Studios or Disney. Guest progress migrates automatically if you sign in later.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
