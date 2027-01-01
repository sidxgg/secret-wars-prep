package com.beyond.companion

import com.beyond.companion.domain.engine.SyncConflictResolver
import com.beyond.companion.domain.model.UserProgress
import com.beyond.companion.domain.model.WatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncConflictResolverTest {

    @Test
    fun mergeProgress_prefersNewerTimestampWhilePreservingNotesAndGuestItems() {
        val local = listOf(
            UserProgress("mcu_loki", WatchStatus.WATCHED, personalRating = 5f, notes = "Incredible finale", updatedAtMillis = 2000L),
            UserProgress("guest_only", WatchStatus.IN_PROGRESS, isFavourite = true, updatedAtMillis = 1500L)
        )
        val remote = listOf(
            UserProgress("mcu_loki", WatchStatus.IN_PROGRESS, personalRating = null, notes = "", updatedAtMillis = 1000L),
            UserProgress("cloud_only", WatchStatus.WATCHED, updatedAtMillis = 3000L)
        )

        val merged = SyncConflictResolver.mergeProgress(local, remote).associateBy { it.contentId }
        assertEquals(3, merged.size)
        assertEquals(WatchStatus.WATCHED, merged["mcu_loki"]?.status)
        assertEquals("Incredible finale", merged["mcu_loki"]?.notes)
        assertTrue(merged.containsKey("guest_only"))
        assertTrue(merged.containsKey("cloud_only"))
    }
}
