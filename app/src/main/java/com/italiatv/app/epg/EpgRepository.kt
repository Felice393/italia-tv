package com.italiatv.app.epg

import android.content.Context
import com.italiatv.app.database.ChannelDatabase
import com.italiatv.app.database.ProgrammeEntity
import com.italiatv.app.lcn.ChannelBuilder
import com.italiatv.app.lcn.LcnSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

class EpgRepository(private val context: Context) {
    private val dao = ChannelDatabase.get(context).dao()
    private val prefs = context.getSharedPreferences("guida", Context.MODE_PRIVATE)

    fun programmesFrom(time: Long) = dao.programmesFrom(time)

    /** La guida si riscarica se ha piu' di 12 ore. */
    fun isStale() = System.currentTimeMillis() - prefs.getLong("aggiornata", 0) > 12 * HOUR

    fun lastUpdated(): Long? = prefs.getLong("aggiornata", 0).takeIf { it > 0 }

    /** Scarica la guida; in caso di errore lancia IOException e resta quella precedente. */
    suspend fun refresh() = lock.withLock {
        withContext(Dispatchers.IO) {
            val names = LcnSource(context).load().channels.flatMap { channel ->
                (listOf(channel.name) + channel.aliases).map { ChannelBuilder.key(it) to channel.id }
            }.toMap()
            val now = System.currentTimeMillis()
            val connection = URL(SOURCE).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            val programmes = try {
                if (connection.responseCode != 200) throw IOException("errore del server ${connection.responseCode}")
                GZIPInputStream(connection.inputStream).use {
                    XmltvParser.parse(it, names, now - 3 * HOUR, now + 48 * HOUR)
                }
            } catch (e: org.xml.sax.SAXException) {
                throw IOException("guida non leggibile", e)
            } finally {
                connection.disconnect()
            }
            if (programmes.isEmpty()) throw IOException("nessun programma per i canali dell'app")
            dao.replaceProgrammes(
                programmes.map { ProgrammeEntity(it.channelId, it.start, it.stop, it.title, it.description) },
            )
            prefs.edit().putLong("aggiornata", now).apply()
        }
    }

    private companion object {
        const val SOURCE = "https://epgshare01.online/epgshare01/epg_ripper_IT1.xml.gz"
        const val HOUR = 60 * 60 * 1000L
        val lock = Mutex()
    }
}
