package com.italiatv.app.playlist

import com.italiatv.app.player.RetryPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetryPolicyTest {
    @Test fun un_flusso_mai_partito_viene_saltato_subito() {
        val policy = RetryPolicy(streamCount = 2)
        assertTrue(policy.next()); assertEquals(1, policy.stream)
        assertFalse(policy.next())
    }

    @Test fun un_flusso_che_funzionava_viene_riprovato_una_volta() {
        val policy = RetryPolicy(streamCount = 2)
        policy.succeeded()
        assertTrue(policy.next()); assertEquals(0, policy.stream)
        assertTrue(policy.next()); assertEquals(1, policy.stream)
    }
}
