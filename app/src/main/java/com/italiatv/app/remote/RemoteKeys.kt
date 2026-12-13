package com.italiatv.app.remote

import android.view.KeyEvent

sealed interface RemoteAction {
    data class Zap(val step: Int) : RemoteAction
    data class Digit(val value: Int) : RemoteAction
    data object PlayPause : RemoteAction
    data object Menu : RemoteAction
    data object Guide : RemoteAction
    data object ShowControls : RemoteAction
    data object ShowList : RemoteAction
}

object RemoteKeys {
    /** Null: il tasto segue la normale navigazione (frecce tra gli elementi, OK per premere). */
    fun action(key: Int, fullscreen: Boolean, controls: Boolean): RemoteAction? = when (key) {
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> RemoteAction.PlayPause
        KeyEvent.KEYCODE_MENU -> RemoteAction.Menu
        KeyEvent.KEYCODE_GUIDE -> RemoteAction.Guide
        KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> RemoteAction.Zap(1)
        KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_MEDIA_REWIND -> RemoteAction.Zap(-1)
        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> RemoteAction.Digit(key - KeyEvent.KEYCODE_0)
        KeyEvent.KEYCODE_DPAD_UP -> RemoteAction.Zap(1).takeIf { fullscreen }
        KeyEvent.KEYCODE_DPAD_DOWN -> RemoteAction.Zap(-1).takeIf { fullscreen }
        KeyEvent.KEYCODE_DPAD_LEFT -> RemoteAction.ShowList.takeIf { fullscreen && !controls }
        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER ->
            RemoteAction.ShowControls.takeIf { fullscreen && !controls }
        else -> null
    }
}
