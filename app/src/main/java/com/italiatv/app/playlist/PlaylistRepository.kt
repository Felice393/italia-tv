package com.italiatv.app.playlist

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class PlaylistRepository(private val context: Context) {
    private val sources = SourceList(context)

    /** Una copia locale per ogni indirizzo, nell'ordine di preferenza. */
    private fun stores() = sources.load().map { url ->
        url to PlaylistStore(context.filesDir, minEntries = 1, fileName = "lista-${url.hashCode()}.m3u")
    }

    suspend fun entries() = withContext(Dispatchers.IO) {
        stores().flatMap { (_, store) -> store.entries() }.distinctBy { it.url }
    }

    fun lastUpdated() = stores().mapNotNull { (_, store) -> store.lastUpdated() }.maxOrNull()

    fun isComplete() = stores().all { (_, store) -> store.lastUpdated() != null }

    /**
     * Rilegge l'elenco delle liste e le scarica; quelle che falliscono mantengono la copia salvata.
     * Restituisce quelle fallite e lancia un'eccezione se falliscono tutte.
     */
    suspend fun refresh(): List<String> = lock.withLock {
        withContext(Dispatchers.IO) {
            try {
                sources.save(download(SourceList.REMOTE))
            } catch (_: IOException) {
                // Senza l'elenco online si usa l'ultimo disponibile.
            }
            val stores = stores()
            var error: IOException? = null
            val failed = stores.mapNotNull { (url, store) ->
                try {
                    store.save(download(url))
                    null
                } catch (e: IOException) {
                    error = e
                    url.substringAfter("://").substringBefore('/') + "/.../" + url.substringAfterLast('/')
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

    private companion object {
        val lock = Mutex()
    }
}
