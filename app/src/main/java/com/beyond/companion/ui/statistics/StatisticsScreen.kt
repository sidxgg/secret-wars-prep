package com.beyond.companion.ui.statistics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beyond.companion.data.repository.BeyondRepository
import com.beyond.companion.domain.model.BreakdownStat
import com.beyond.companion.domain.model.MonthlyActivityPoint
import com.beyond.companion.ui.components.AnimatedProgressRing
import com.beyond.companion.ui.components.EmptyStateCard
import com.beyond.companion.ui.components.formatMinutesReadable
import com.beyond.companion.ui.theme.TabularStatStyle

@Composable
fun StatisticsScreen(
    repository: BeyondRepository,
    onOpenDetail: (String) -> Unit
) {
    val vm: StatisticsViewModel = viewModel(factory = StatisticsViewModel.factory(repository))
    val stats by vm.summary.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text("Analytics & Progress", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Calculated live from your tracked films and released episodes. Comics are tracked separately.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val s = stats ?: return@LazyColumn

        // Overall Rings: Essential vs Selected Path vs Catalogue
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Preparation Overview", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AnimatedProgressRing(
                            progress = s.essentialPathSummary.completionPercent,
                            label = "Essential",
                            accentColor = MaterialTheme.colorScheme.secondary
                        )
                        AnimatedProgressRing(
                            progress = s.selectedPathSummary.completionPercent,
                            label = "Your Path",
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                        AnimatedProgressRing(
                            progress = s.catalogueWideSummary.completionPercent,
                            label = "All Titles",
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatTile("Completed", "${s.selectedPathSummary.completedTitles}/${s.selectedPathSummary.totalTitles}")
                        StatTile("Episodes", "${s.completedEpisodes}/${s.totalReleasedEpisodes}")
                        StatTile("Est. Watched", formatMinutesReadable(s.catalogueWideSummary.estimatedMinutesWatched))
                    }
                    Text(
                        text = "Est. time remaining on ${s.selectedPathSummary.pathType.displayName}: ${formatMinutesReadable(s.selectedPathSummary.estimatedMinutesRemaining)} (based on verified runtimes)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (s.catalogueWideSummary.completedTitles == 0 && s.completedEpisodes == 0) {
            item {
                EmptyStateCard(
                    title = "No viewing activity yet",
                    subtitle = "Mark your first film or episode watched to unlock monthly charts, universe insights, and personal rating analytics.",
                    icon = Icons.Rounded.AutoGraph
                )
            }
        }

        // Insights
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Personal Highlights", style = MaterialTheme.typography.titleLarge)
                    Text("Most Explored Universe: ${s.mostExploredUniverse ?: "Not yet started"}", style = MaterialTheme.typography.bodyMedium)
                    Text("Most Completed Format: ${s.mostCompletedFormat ?: "Not yet started"}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Average Personal Rating: " + (s.averagePersonalRating?.let { "%.2f / 5.0".format(it) } ?: "No ratings yet"),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Monthly Activity Bar Chart
        if (s.monthlyActivity.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Monthly Watching Activity", style = MaterialTheme.typography.titleLarge)
                        MonthlyBarChart(s.monthlyActivity)
                    }
                }
            }
        }

        // Breakdowns
        item { BreakdownCard("Progress by MCU Phase", s.phaseBreakdown) }
        item { BreakdownCard("Progress by Relevance Tier", s.tierBreakdown) }
        item { BreakdownCard("Progress by Universe", s.universeBreakdown) }
        item { BreakdownCard("Progress by Saga", s.sagaBreakdown) }
        item { BreakdownCard("Progress by Content Format", s.formatBreakdown) }

        if (s.highestRatedItems.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Your Highest-Rated Titles", style = MaterialTheme.typography.titleLarge)
                        s.highestRatedItems.forEach { (item, rating) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenDetail(item.id) }.padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text("%.1f ★".format(rating), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun StatTile(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = TabularStatStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BreakdownCard(title: String, stats: List<BreakdownStat>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            stats.forEach { row ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(row.label, style = MaterialTheme.typography.bodyMedium)
                        Text("${row.completed}/${row.total}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    LinearProgressIndicator(
                        progress = { row.percent },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyBarChart(points: List<MonthlyActivityPoint>) {
    val maxCount = (points.maxOfOrNull { it.completions } ?: 1).coerceAtLeast(1)
    val barColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val slotWidth = size.width / points.size
            val barWidth = (slotWidth * 0.52f).coerceAtMost(48f)
            points.forEachIndexed { idx, pt ->
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                val h = size.height * (pt.completions.toFloat() / maxCount.toFloat())
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(pt.completions.toString(), style = MaterialTheme.typography.labelSmall)
                    Text(pt.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
