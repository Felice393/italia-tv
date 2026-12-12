package com.italiatv.app.playlist

import com.italiatv.app.player.RetryPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetryPolicyTest {
    @Test fun riprova_poi_passa_al_flusso_di_riserva_poi_si_ferma() {
        val policy = RetryPolicy(streamCount = 2)
        assertTrue(policy.next()); assertEquals(0, policy.stream)
        assertTrue(policy.next()); assertEquals(1, policy.stream)
        assertTrue(policy.next()); assertEquals(1, policy.stream)
        assertFalse(policy.next())
    }
}
