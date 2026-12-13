package com.italiatv.app.epg

import com.italiatv.app.lcn.ChannelBuilder
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import javax.xml.parsers.SAXParserFactory

data class Programme(val channelId: String, val start: Long, val stop: Long, val title: String, val description: String?)

object XmltvParser {
    /**
     * Legge una guida XMLTV tenendo solo i programmi dei canali noti e compresi tra [from] e [to].
     * [channels] associa la chiave di un nome (vedi ChannelBuilder.key) all'id del canale dell'app.
     */
    fun parse(input: InputStream, channels: Map<String, String>, from: Long, to: Long): List<Programme> {
        val guideIds = mutableMapOf<String, String>() // id nella guida -> id nell'app
        val result = mutableListOf<Programme>()
        val format = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)

        fun time(value: String?): Long? {
            if (value == null || value.length < 14) return null
            val text = if (value.length > 14) value else "$value +0000"
            return runCatching { format.parse(text)?.time }.getOrNull()
        }

        fun match(guideId: String, name: String) {
            channels[ChannelBuilder.key(name)]?.let { guideIds.putIfAbsent(guideId, it) }
        }

        val handler = object : DefaultHandler() {
            private val text = StringBuilder()
            private var channel: String? = null
            private var start: Long? = null
            private var stop: Long? = null
            private var title: String? = null
            private var description: String? = null

            override fun startElement(uri: String?, localName: String?, qName: String, attributes: Attributes) {
                text.setLength(0)
                when (qName) {
                    "channel" -> {
                        channel = attributes.getValue("id")
                        channel?.let { match(it, it.removeSuffix(".it").replace('.', ' ')) }
                    }
                    "programme" -> {
                        channel = attributes.getValue("channel")
                        start = time(attributes.getValue("start"))
                        stop = time(attributes.getValue("stop"))
                        title = null
                        description = null
                    }
                }
            }

            override fun characters(ch: CharArray, offset: Int, length: Int) {
                text.append(ch, offset, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String) {
                val value = text.toString().trim()
                when (qName) {
                    "display-name" -> channel?.let { match(it, value) }
                    "title" -> if (title == null) title = value
                    "desc" -> if (description == null) description = value
                    "programme" -> {
                        val id = guideIds[channel]
                        val begin = start
                        val end = stop
                        val name = title
                        if (id != null && begin != null && end != null && !name.isNullOrEmpty() && end > from && begin < to) {
                            result += Programme(id, begin, end, name, description?.ifEmpty { null })
                        }
                    }
                }
                text.setLength(0)
            }
        }
        SAXParserFactory.newInstance().newSAXParser().parse(input, handler)
        // Se piu' voci della guida corrispondono allo stesso canale si tiene un solo programma per orario.
        return result.distinctBy { it.channelId to it.start }
    }
}

