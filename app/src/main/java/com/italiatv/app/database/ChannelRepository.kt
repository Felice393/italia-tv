package com.italiatv.app.database

import android.content.Context
import com.italiatv.app.lcn.ChannelBuilder
import com.italiatv.app.lcn.LcnSource
import com.italiatv.app.playlist.PlaylistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Unisce numerazione e playlist e scrive il risultato nel database. */
class ChannelRepository(context: Context) {
    private val dao = ChannelDatabase.get(context).dao()
    private val playlist = PlaylistRepository(context)
    private val lcn = LcnSource(context)

    val channels = dao.channels()
    val categories = dao.categories()

    suspend fun streams(channelId: String) = dao.streams(channelId)

    fun lastUpdated() = playlist.lastUpdated()

    suspend fun rebuild() {
        val (data, built) = withContext(Dispatchers.IO) {
            val data = lcn.load()
            data to ChannelBuilder.build(data, playlist.entries())
        }
        dao.replace(
            built.mapIndexed { i, c ->
                ChannelEntity(c.id, i, c.number, c.name, c.categories.joinToString("|", "|", "|"), c.logo, c.streams.size)
            },
            built.flatMap { c -> c.streams.mapIndexed { i, s -> StreamEntity(c.id, i, s.url, s.userAgent, s.referrer) } },
            data.categories.mapIndexed { i, k -> CategoryEntity(k.id, i, k.name) },
        )
    }

    fun hasAllSources() = playlist.isComplete()

    suspend fun refresh(): List<String> {
        // Se la numerazione online non risponde si tiene quella che c'e' gia'.
        withContext(Dispatchers.IO) { try { lcn.update() } catch (_: IOException) { } }
        val failed = playlist.refresh()
        rebuild()
        return failed
    }
}
