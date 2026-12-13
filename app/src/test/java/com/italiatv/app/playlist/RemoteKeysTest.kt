package com.italiatv.app.playlist

import android.view.KeyEvent
import com.italiatv.app.remote.RemoteAction
import com.italiatv.app.remote.RemoteKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteKeysTest {
    @Test fun le_frecce_cambiano_canale_solo_a_schermo_intero() {
        assertEquals(RemoteAction.Zap(1), RemoteKeys.action(KeyEvent.KEYCODE_DPAD_UP, true, false))
        assertEquals(RemoteAction.Zap(-1), RemoteKeys.action(KeyEvent.KEYCODE_DPAD_DOWN, true, true))
        assertEquals(null, RemoteKeys.action(KeyEvent.KEYCODE_DPAD_UP, false, true))
    }

    @Test fun ok_preme_i_pulsanti_quando_sono_visibili() {
        assertEquals(RemoteAction.ShowControls, RemoteKeys.action(KeyEvent.KEYCODE_DPAD_CENTER, true, false))
        assertEquals(null, RemoteKeys.action(KeyEvent.KEYCODE_DPAD_CENTER, true, true))
    }
}
