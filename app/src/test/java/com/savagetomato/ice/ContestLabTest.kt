package com.savagetomato.ice

import com.savagetomato.ice.ui.settings.DebugRun
import com.savagetomato.ice.ui.settings.Scenario
import com.savagetomato.ice.ui.settings.resetTests
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ContestLabTest {
    @Test
    fun fullRunUsesOneBoundaryThenRollsOverAndRestores() {
        val run = DebugRun(Scenario.FULL, 100L, 60)
        assertEquals(0f, run.progress(30), 0f)
        assertEquals(0.5f, run.progress(70), 0.001f)
        assertEquals(25, run.secondsLeft(105))
        assertEquals(0.5f, run.progress(115), 0.001f)
        assertEquals(1f, run.progress(161), 0f)
        assertEquals("Round 2", run.phase(100))
        assertEquals("No upcoming rounds", run.phase(130))
        assertEquals("Test window ended", run.phase(160))
    }

    @Test
    fun resetRetriesIndependentlyAfterAnError() = runBlocking {
        var restored = false
        val failures = resetTests(
            "alerts" to { error("blocked") },
            "widget" to { restored = true }
        )
        assertEquals(listOf("alerts"), failures)
        assertEquals(true, restored)
        assertEquals(emptyList<String>(), resetTests("widget" to { restored = true }))
    }
}
