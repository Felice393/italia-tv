package com.italiatv.app.playlist

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

/** Copia locale della playlist: viene sostituita solo da un testo valido. */
class PlaylistStore(
    private val directory: File,
    private val minEntries: Int = 20,
    private val fileName: String = "playlist.m3u",
) {
    private val file = File(directory, fileName)

    fun entries(): List<PlaylistEntry> = if (file.exists()) M3uParser.parse(file.readText()) else emptyList()

    fun lastUpdated(): Long? = file.takeIf { it.exists() }?.lastModified()

    fun save(text: String): Int {
        val count = M3uParser.parse(text).size
        if (!text.trimStart('﻿', ' ', '\n', '\r').startsWith("#EXTM3U") || count < minEntries) {
            throw IOException("Playlist non valida ($count canali): resta la copia precedente")
        }
        val temporary = File(directory, "$fileName.tmp")
        temporary.writeText(text)
        Files.move(temporary.toPath(), file.toPath(), REPLACE_EXISTING, ATOMIC_MOVE)
        return count
    }
}
