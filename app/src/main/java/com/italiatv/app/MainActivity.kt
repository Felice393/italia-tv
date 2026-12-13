package com.italiatv.app

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.italiatv.app.database.ChannelRepository
import com.italiatv.app.playlist.PlaylistUpdateWorker
import com.italiatv.app.ui.MainScreen

class MainActivity : ComponentActivity() {
    /** Impostato dalla schermata: restituisce true se ha usato il tasto. */
    var onRemoteKey: ((Int) -> Boolean)? = null
    private val consumed = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PlaylistUpdateWorker.schedule(applicationContext)
        val repository = ChannelRepository(applicationContext)
        setContent { MainScreen(repository) }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (onRemoteKey?.invoke(event.keyCode) == true) {
                consumed += event.keyCode
                return true
            }
        } else if (event.action == KeyEvent.ACTION_UP && consumed.remove(event.keyCode)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}
