package com.italiatv.app.playlist

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Una sorgente della playlist. L'ordine in [PlaylistRepository.SOURCES] e' l'ordine di preferenza. */
data class PlaylistSource(val name: String, val fileName: String, val url: String)

class PlaylistRepository(context: Context) {
    private val stores = SOURCES.map { it to PlaylistStore(context.filesDir, fileName = it.fileName) }

    suspend fun entries() = withContext(Dispatchers.IO) {
        stores.flatMap { (_, store) -> store.entries() }.distinctBy { it.url }
    }

    fun lastUpdated() = stores.mapNotNull { (_, store) -> store.lastUpdated() }.maxOrNull()

    fun isComplete() = stores.all { (_, store) -> store.lastUpdated() != null }

    /**
     * Scarica tutte le sorgenti; quelle che falliscono mantengono la copia salvata.
     * Restituisce i nomi delle sorgenti fallite e lancia un'eccezione se falliscono tutte.
     */
    suspend fun refresh(): List<String> = lock.withLock {
        withContext(Dispatchers.IO) {
            var error: IOException? = null
            val failed = stores.mapNotNull { (source, store) ->
                try {
                    store.save(download(source.url))
                    null
                } catch (e: IOException) {
                    error = e
                    source.name
                }
            }
            if (failed.size == stores.size) throw error!!
            failed
        }
    }

    private fun download(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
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
        val SOURCES = listOf(
            PlaylistSource(
                "Tundrak", "tundrak.m3u",
                "https://raw.githubusercontent.com/Tundrak/IPTV-Italia/main/iptvitaplus.m3u",
            ),
            PlaylistSource("iptv-org", "playlist.m3u", "https://iptv-org.github.io/iptv/countries/it.m3u"),
        )
        private val lock = Mutex()
    }
}
