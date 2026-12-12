package com.italiatv.app.playlist

data class PlaylistEntry(
    val name: String,
    val url: String,
    val tvgId: String?,
    val logo: String?,
    val group: String?,
    val userAgent: String?,
    val referrer: String?,
)

object M3uParser {
    private val attribute = Regex("""([\w-]+)="([^"]*)"""")

    /** Legge il formato M3U esteso; ignora le voci senza nome o senza indirizzo http(s). */
    fun parse(text: String): List<PlaylistEntry> {
        val result = mutableListOf<PlaylistEntry>()
        var name: String? = null
        var attrs = emptyMap<String, String>()
        val options = mutableMapOf<String, String>()

        for (raw in text.lineSequence()) {
            val line = raw.trim().removePrefix("﻿")
            when {
                line.startsWith("#EXTINF") -> {
                    attrs = attribute.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    name = titleOf(line)
                    options.clear()
                }
                line.startsWith("#EXTVLCOPT:") -> {
                    val option = line.removePrefix("#EXTVLCOPT:")
                    if ('=' in option) options[option.substringBefore('=').lowercase()] = option.substringAfter('=')
                }
                line.isEmpty() || line.startsWith("#") -> Unit
                else -> {
                    val title = name
                    if (!title.isNullOrBlank() && (line.startsWith("http://") || line.startsWith("https://"))) {
                        fun value(vararg keys: String) =
                            keys.firstNotNullOfOrNull { (options[it] ?: attrs[it])?.takeIf(String::isNotBlank) }
                        result += PlaylistEntry(
                            name = title,
                            url = line,
                            tvgId = value("tvg-id"),
                            logo = value("tvg-logo"),
                            group = value("group-title"),
                            userAgent = value("http-user-agent", "user-agent"),
                            referrer = value("http-referrer", "referrer"),
                        )
                    }
                    name = null
                    options.clear()
                }
            }
        }
        return result.distinctBy { it.url }
    }

    /** Il titolo segue la prima virgola che non si trova tra virgolette. */
    private fun titleOf(line: String): String? {
        var quoted = false
        line.forEachIndexed { i, c ->
            if (c == '"') quoted = !quoted
            if (c == ',' && !quoted) return line.substring(i + 1).trim()
        }
        return null
    }
}
