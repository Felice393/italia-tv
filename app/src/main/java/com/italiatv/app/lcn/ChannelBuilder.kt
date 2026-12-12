package com.italiatv.app.lcn

import com.italiatv.app.playlist.PlaylistEntry
import java.text.Normalizer

/** Un canale dell'app con i suoi flussi, in ordine di preferenza. number e' null se non ha un LCN. */
data class BuiltChannel(
    val id: String,
    val number: Int?,
    val name: String,
    val categories: List<String>,
    val logo: String?,
    val streams: List<PlaylistEntry>,
)

object ChannelBuilder {
    private val tags = Regex("""\([^)]*\)|\[[^\]]*]""")
    private val quality = Regex("""\s+(hd|fhd|sd)\s*$""", RegexOption.IGNORE_CASE)
    private val accents = Regex("\\p{M}")
    private val official = listOf(
        "rai.it", "mediaset.net", "mediaset-it.akamaized.net",
        "skycdn-it.akamaized.net", "amagi.tv",
    )

    fun key(name: String): String {
        val clean = name.replace(tags, "").trim().replace(quality, "")
        return Normalizer.normalize(clean, Normalizer.Form.NFD).replace(accents, "")
            .lowercase().filter { it.isLetterOrDigit() }
    }

    fun build(lcn: LcnData, entries: List<PlaylistEntry>): List<BuiltChannel> {
        val byKey = entries.groupBy { key(it.name) }.toMutableMap()

        val numbered = lcn.channels.mapNotNull { channel ->
            val keys = (listOf(channel.name) + channel.aliases).map(::key).distinct()
            val streams = sort(keys.flatMap { byKey.remove(it).orEmpty() })
            if (streams.isEmpty() && channel.onlyWithStream) null
            else BuiltChannel(
                channel.id, channel.number, channel.name, channel.categories,
                streams.firstNotNullOfOrNull { it.logo }, streams,
            )
        }.sortedBy { it.number }

        // Tutto cio' che resta nella playlist rimane disponibile, senza numero inventato.
        val locals = lcn.localNames.map(::key).toSet()
        val others = byKey.map { (key, group) ->
            val streams = sort(group)
            val name = streams.first().name.replace(tags, "").trim().replace(quality, "")
            val genre = streams.first().group.orEmpty().lowercase()
            val categories = buildList {
                if (key in locals) add("locali")
                if (key.startsWith("rai")) add("rai")
                if ("news" in genre) add("news")
                if ("sport" in genre) add("sport")
                if (isEmpty()) add("altri")
            }
            BuiltChannel("extra-$key", null, name, categories, streams.firstNotNullOfOrNull { it.logo }, streams)
        }.sortedBy { it.name.lowercase() }

        return numbered + others
    }

    /** Prima i server ufficiali riconosciuti, poi l'ordine della playlist. */
    private fun sort(streams: List<PlaylistEntry>) = streams.sortedBy { stream ->
        val host = stream.url.substringAfter("://").substringBefore('/').substringBefore(':')
        if (official.any { host == it || host.endsWith(".$it") || host.endsWith("-$it") }) 0 else 1
    }
}
