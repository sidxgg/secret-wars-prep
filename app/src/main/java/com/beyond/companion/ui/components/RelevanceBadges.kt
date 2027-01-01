package com.beyond.companion.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.beyond.companion.domain.model.EvidenceConfidence
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.WatchStatus
import com.beyond.companion.ui.theme.tierAccentColor

@Composable
fun RelevanceTierBadge(
    tier: RelevanceTier,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = tierAccentColor(tier)
    val icon = when (tier) {
        RelevanceTier.TIER_1_ESSENTIAL -> Icons.Rounded.Star
        RelevanceTier.TIER_2_STRONGLY_RECOMMENDED -> Icons.Rounded.AutoAwesome
        RelevanceTier.TIER_3_OPTIONAL_CONTEXT -> Icons.Rounded.Info
        RelevanceTier.TIER_4_BONUS_COMPLETIONIST -> Icons.Rounded.Explore
    }
    Row(
        modifier = modifier
            .background(accent.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = if (compact) tier.displayName else "${tier.shortLabel} · ${tier.displayName}",
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}

@Composable
fun EvidenceConfidenceBadge(
    confidence: EvidenceConfidence,
    modifier: Modifier = Modifier
) {
    val (color, icon) = when (confidence) {
        EvidenceConfidence.OFFICIALLY_CONFIRMED -> Color(0xFF34D399) to Icons.Rounded.Verified
        EvidenceConfidence.STRONGLY_SUPPORTED -> Color(0xFF60A5FA) to Icons.Rounded.CheckCircle
        EvidenceConfidence.CONTEXTUAL -> Color(0xFF94A3B8) to Icons.Rounded.Info
        EvidenceConfidence.SPECULATIVE_UNCONFIRMED -> Color(0xFFFBBF24) to Icons.Rounded.HelpOutline
    }
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
            .border(1.dp, color.copy(alpha = 0.30f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = confidence.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun WatchStatusPill(
    status: WatchStatus,
    modifier: Modifier = Modifier
) {
    val color = when (status) {
        WatchStatus.WATCHED -> Color(0xFF34D399)
        WatchStatus.IN_PROGRESS, WatchStatus.REWATCHING -> Color(0xFF38BDF8)
        WatchStatus.PLANNED -> Color(0xFFA78BFA)
        WatchStatus.PAUSED -> Color(0xFFFBBF24)
        WatchStatus.NOT_STARTED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val icon = if (status == WatchStatus.WATCHED) Icons.Rounded.CheckCircle else Icons.Rounded.BookmarkBorder
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
        Text(
            text = status.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
