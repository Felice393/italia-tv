package com.italiatv.app.playlist

import com.italiatv.app.epg.XmltvParser
import org.junit.Assert.assertEquals
import org.junit.Test

class XmltvTest {
    @Test fun legge_solo_i_canali_noti_con_orari_corretti() {
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
            <tv>
              <channel id="Rai.1.HD.it"><display-name>Rai 1 HD</display-name></channel>
              <channel id="Altro.it"><display-name>Altro</display-name></channel>
              <programme start="20261213200000 +0100" stop="20261213210000 +0100" channel="Rai.1.HD.it">
                <title>Telegiornale</title><desc>Notizie</desc>
              </programme>
              <programme start="20261213200000 +0100" stop="20261213210000 +0100" channel="Altro.it">
                <title>Ignorato</title>
              </programme>
            </tv>"""
        val result = XmltvParser.parse(xml.byteInputStream(), mapOf("rai1" to "rai1"), 0, Long.MAX_VALUE)
        assertEquals(1, result.size)
        assertEquals("Telegiornale", result[0].title)
        assertEquals(1797188400000L, result[0].start)
    }
}
