package com.italiatv.app.playlist

import android.content.Context
import java.io.File

/** Elenco delle liste: quello su GitHub se scaricato, altrimenti quello incluso nell'app. */
class SourceList(private val context: Context) {
    private val downloaded = File(context.filesDir, "liste.txt")

    fun load(): List<String> {
        val remote = if (downloaded.exists()) parse(downloaded.readText()) else emptyList()
        return remote.ifEmpty { parse(context.assets.open("liste.txt").bufferedReader().use { it.readText() }) }
    }

    /** Salva il file scaricato solo se contiene almeno un indirizzo. */
    fun save(text: String) {
        if (parse(text).isNotEmpty()) downloaded.writeText(text)
    }

    companion object {
        const val REMOTE = "https://raw.githubusercontent.com/Felice393/italia-tv/main/app/src/main/assets/liste.txt"

        fun parse(text: String) = text.lineSequence().map { it.trim() }
            .filter { it.startsWith("https://") || it.startsWith("http://") }
            .distinct().toList()
    }
}
