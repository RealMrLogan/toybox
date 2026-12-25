package io.github.realmrlogan.flapjack

import org.junit.Assert.assertEquals
import org.junit.Test

class MixTest {
    @Test fun endsAreTheInputs() {
        assertEquals(0xFF2B2360.toInt(), mix(0xFF2B2360.toInt(), 0xFFFFFFFF.toInt(), 0f))
        assertEquals(0xFFFFFFFF.toInt(), mix(0xFF2B2360.toInt(), 0xFFFFFFFF.toInt(), 1f))
    }
    @Test fun halfway() = assertEquals(0xFF7F7F7F.toInt(), mix(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0.5f))
}
