package com.beyond.companion.domain.model

data class PathProgressSummary(
    val pathType: WatchPathType,
    val totalTitles: Int,
    val completedTitles: Int,
    val inProgressTitles: Int,
    val unwatchedTitles: Int,
    val completionPercent: Float,
    val estimatedMinutesWatched: Int,
    val estimatedMinutesRemaining: Int
)

data class BreakdownStat(
    val label: String,
    val completed: Int,
    val total: Int,
    val percent: Float
)

data class MonthlyActivityPoint(
    val yearMonth: String,
    val label: String,
    val completions: Int
)

data class AnalyticsSummary(
    val selectedPathSummary: PathProgressSummary,
    val essentialPathSummary: PathProgressSummary,
    val catalogueWideSummary: PathProgressSummary,
    val completedEpisodes: Int,
    val totalReleasedEpisodes: Int,
    val phaseBreakdown: List<BreakdownStat>,
    val sagaBreakdown: List<BreakdownStat>,
    val universeBreakdown: List<BreakdownStat>,
    val franchiseBreakdown: List<BreakdownStat>,
    val formatBreakdown: List<BreakdownStat>,
    val tierBreakdown: List<BreakdownStat>,
    val monthlyActivity: List<MonthlyActivityPoint>,
    val mostExploredUniverse: String?,
    val mostCompletedFormat: String?,
    val averagePersonalRating: Float?,
    val highestRatedItems: List<Pair<ContentItem, Float>>,
    val recentlyCompleted: List<Pair<ContentItem, Long>>
)
