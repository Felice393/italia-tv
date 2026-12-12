package com.italiatv.app.lcn

import android.content.Context
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Usa la numerazione inclusa nell'app, o quella scaricata da GitHub se piu' recente. */
class LcnSource(private val context: Context) {
    private val downloaded = File(context.filesDir, "lcn.json")

    fun load(): LcnData {
        val bundled = LcnData.parse(context.assets.open("lcn.json").bufferedReader().use { it.readText() })
        val remote = runCatching { LcnData.parse(downloaded.readText()) }.getOrNull()
        return if (remote != null && remote.version > bundled.version) remote else bundled
    }

    fun update() {
        val connection = URL(URL_LCN).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 15_000
        try {
            if (connection.responseCode != 200) throw IOException("Numerazione: errore ${connection.responseCode}")
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            if (runCatching { LcnData.parse(text).channels.isNotEmpty() }.getOrDefault(false)) downloaded.writeText(text)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val URL_LCN = "https://raw.githubusercontent.com/Felice393/italia-tv/main/app/src/main/assets/lcn.json"
    }
}
