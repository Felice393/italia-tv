package com.italiatv.app.playlist

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class PlaylistRepository(context: Context) {
    private val store = PlaylistStore(context.filesDir)

    suspend fun entries() = withContext(Dispatchers.IO) { store.entries() }

    fun lastUpdated() = store.lastUpdated()

    /** Scarica la playlist. In caso di errore lancia un'eccezione e non tocca la copia salvata. */
    suspend fun refresh(): Int = lock.withLock {
        withContext(Dispatchers.IO) { store.save(download()) }
    }

    private fun download(): String {
        val connection = URL(SOURCE).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        try {
            if (connection.responseCode != 200) throw IOException("Errore del server: ${connection.responseCode}")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val SOURCE = "https://iptv-org.github.io/iptv/countries/it.m3u"
        private val lock = Mutex()
    }
}
