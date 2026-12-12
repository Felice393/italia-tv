package com.italiatv.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.italiatv.app.playlist.PlaylistRepository
import com.italiatv.app.playlist.PlaylistUpdateWorker
import com.italiatv.app.ui.PlaylistScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PlaylistUpdateWorker.schedule(applicationContext)
        val repository = PlaylistRepository(applicationContext)
        setContent { PlaylistScreen(repository) }
    }
}
