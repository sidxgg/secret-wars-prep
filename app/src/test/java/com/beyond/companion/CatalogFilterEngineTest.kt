package com.beyond.companion

import com.beyond.companion.domain.engine.CatalogFilterEngine
import com.beyond.companion.domain.engine.CatalogFilterState
import com.beyond.companion.domain.model.McuPhase
import com.beyond.companion.domain.model.RelevanceTier
import com.beyond.companion.domain.model.Universe
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogFilterEngineTest {

    @Test
    fun globalSearchAndCombinedFiltersWorkTogether() {
        val doomsday = TestFixtures.sampleFilm(id = "d", title = "Avengers: Doomsday", phase = McuPhase.PHASE_6)
        val xmen = TestFixtures.sampleFilm(
            id = "x",
            title = "X-Men",
            phase = null,
            universe = Universe.FOX_XMEN,
            tier = RelevanceTier.TIER_2_STRONGLY_RECOMMENDED,
            essential = false
        )

        val byChar = CatalogFilterEngine.filter(
            catalog = listOf(doomsday, xmen),
            state = CatalogFilterState(query = "victor von doom", phases = setOf(McuPhase.PHASE_6)),
            progressMap = emptyMap(),
            episodeMap = emptyMap()
        )
        assertEquals(1, byChar.size)
        assertEquals("d", byChar.first().id)

        val byUniverse = CatalogFilterEngine.filter(
            catalog = listOf(doomsday, xmen),
            state = CatalogFilterState(universes = setOf(Universe.FOX_XMEN)),
            progressMap = emptyMap(),
            episodeMap = emptyMap()
        )
        assertEquals(1, byUniverse.size)
        assertEquals("x", byUniverse.first().id)
    }
}
