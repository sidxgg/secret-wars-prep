package com.beyond.companion.ui.comics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.ui.components.EvidenceConfidenceBadge
import com.beyond.companion.ui.components.RelevanceTierBadge
import kotlinx.coroutines.launch

@Composable
fun ComicsScreen(
    repository: BeyondRepository,
    onBack: () -> Unit
) {
    val comics by repository.comics.collectAsStateWithLifecycle()
    val progressMap by repository.comicProgressMap.collectAsStateWithLifecycle(initialValue = emptyMap())
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Navigate back")
                }
                Column {
                    Text("Secret Wars Source Comics", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Optional comic reading guide. Never affects movie & TV completion stats.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(comics, key = { it.id }) { comic ->
            val isRead = progressMap[comic.id]?.isRead == true
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(comic.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${comic.creators} · ${comic.issueRange}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Checkbox(
                            checked = isRead,
                            onCheckedChange = { checked ->
                                scope.launch { repository.toggleComicRead(comic.id, checked) }
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RelevanceTierBadge(tier = comic.relevanceTier, compact = true)
                        EvidenceConfidenceBadge(confidence = comic.evidenceConfidence)
                    }
                    Text(comic.description, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Secret Wars Connection: ${comic.secretWarsConnection}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
