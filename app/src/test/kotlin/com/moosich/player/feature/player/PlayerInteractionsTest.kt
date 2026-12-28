package com.moosich.player.feature.player

import com.moosich.player.model.Shortcut
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerInteractionsTest {
    private fun radians(degrees: Int) = (degrees * PI / 180).toFloat()

    @Test fun crossingAngleBoundaryKeepsDirectionAndDistance() {
        assertEquals(.55f, rimProgress(.5f, radians(171), radians(-171)), .0001f)
        assertEquals(.45f, rimProgress(.5f, radians(-171), radians(171)), .0001f)
    }

    @Test fun draggingThroughTopClampsAtEitherEnd() {
        assertEquals(1f, rimProgress(.99f, radians(-99), radians(-81)), .0001f)
        assertEquals(0f, rimProgress(.01f, radians(-81), radians(-99)), .0001f)
    }

    @Test fun quarterTurnSeeksQuarterTrackRelativeToExistingPosition() {
        assertEquals(.45f, rimProgress(.2f, radians(-90), radians(0)), .0001f)
    }

    @Test fun defaultToolsKeepLegacyOrderAndEveryAction() {
        val tools = pinnedTools(emptyList())
        assertEquals(Shortcut.LYRICS, tools.first())
        assertEquals(Shortcut.SPEED, tools.last())
        assertEquals(Shortcut.entries.toSet(), tools.toSet())
    }

    @Test fun pinsAreDistinctBoundedAndOrdered() {
        val requested = listOf(Shortcut.SPEED, Shortcut.QUEUE, Shortcut.SPEED, Shortcut.AUDIO, Shortcut.STOP_AFTER)
        assertEquals(listOf(Shortcut.SPEED, Shortcut.QUEUE, Shortcut.AUDIO), pinnedTools(requested))
    }
}
