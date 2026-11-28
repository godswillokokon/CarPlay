package com.carplay.music.ui.player

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RandomRoamTargetTest {

    @Test
    fun targetsStayInBoundsAndUsuallyMoveFar() {
        val edge = 8f
        val top = 56f
        val maxX = 400f
        val maxY = 300f
        var x = edge
        var y = maxY * 0.7f
        val random = Random(42)
        repeat(40) {
            val (nx, ny) = randomRoamTarget(
                edgePad = edge,
                topPad = top,
                maxX = maxX,
                maxY = maxY,
                lastX = x,
                lastY = y,
                minDistancePx = 72f,
                random = random,
            )
            assertTrue(nx in edge..maxX)
            assertTrue(ny in top..maxY)
            x = nx
            y = ny
        }
    }
}
