package com.beyond.companion

import com.beyond.companion.domain.engine.WatchPathEngine
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.WatchPathType
import com.beyond.companion.domain.model.WatchSortMode
import com.beyond.companion.domain.model.WatchStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchPathEngineTest {

    @Test
    fun essentialPath_excludesOptionalItemsAndTracksUnwatchedPrerequisites() {
        val loki = TestFixtures.sampleFilm(id = "mcu_loki", title = "Loki", order = 1, essential = true, expanded = true)
        val doomsday = TestFixtures.sampleFilm(
            id = "mcu_avengers_doomsday",
            title = "Avengers: Doomsday",
            order = 2,
            essential = true,
            expanded = true,
            prerequisites = listOf("mcu_loki")
        )
        val bonus = TestFixtures.sampleFilm(
            id = "bonus_1",
            title = "Bonus Film",
            order = 3,
            tier = RelevanceTier.TIER_4_BONUS_COMPLETIONIST,
            essential = false,
            expanded = false
        )

        val entries = WatchPathEngine.buildOrderedEntries(
            catalog = listOf(bonus, doomsday, loki),
            pathType = WatchPathType.ESSENTIAL,
            sortMode = WatchSortMode.RECOMMENDED,
            progressMap = emptyMap(),
            episodeMap = emptyMap()
        )

        assertEquals(2, entries.size)
        assertEquals("mcu_loki", entries[0].item.id)
        assertEquals(listOf("Loki"), entries[1].unwatchedPrerequisiteTitles)

        val next = WatchPathEngine.nextRecommendedMission(
            catalog = listOf(bonus, doomsday, loki),
            pathType = WatchPathType.ESSENTIAL,
            progressMap = mapOf("mcu_loki" to UserProgress("mcu_loki", WatchStatus.WATCHED)),
            episodeMap = emptyMap()
        )
        assertEquals("mcu_avengers_doomsday", next?.item?.id)
    }
}
