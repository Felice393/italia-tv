package com.italiatv.app.playlist

import com.italiatv.app.settings.UpdateFrequency
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateFrequencyTest {
    @Test fun le_scelte_si_alternano_in_ciclo() {
        assertEquals(0, UpdateFrequency.next(24))
        assertEquals(6, UpdateFrequency.next(0))
        assertEquals(12, UpdateFrequency.next(6))
        assertEquals("solo manuale", UpdateFrequency.label(0))
    }
}
