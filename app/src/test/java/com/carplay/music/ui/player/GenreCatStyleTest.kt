package com.carplay.music.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class GenreCatStyleTest {

    @Test
    fun mapsCommonGenres() {
        assertEquals(GenreCatStyle.Pop, catDanceStyleFor("Synth Pop"))
        assertEquals(GenreCatStyle.HipHop, catDanceStyleFor("Hip-Hop"))
        assertEquals(GenreCatStyle.Rock, catDanceStyleFor("Indie Rock"))
        assertEquals(GenreCatStyle.Jazz, catDanceStyleFor("Smooth Jazz"))
        assertEquals(GenreCatStyle.Ambient, catDanceStyleFor("Ambient"))
        assertEquals(GenreCatStyle.Default, catDanceStyleFor("Bluetooth"))
        assertEquals(GenreCatStyle.Default, catDanceStyleFor(null))
        assertEquals(GenreCatStyle.Default, catDanceStyleFor("  "))
    }
}
