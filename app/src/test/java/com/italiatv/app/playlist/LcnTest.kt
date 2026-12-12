package com.italiatv.app.playlist

import com.italiatv.app.lcn.ChannelBuilder
import com.italiatv.app.lcn.LcnData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LcnTest {
    private val lcn = LcnData.parse(File("src/main/assets/lcn.json").readText())

    private fun entry(name: String, url: String) = PlaylistEntry(name, url, null, null, null, null, null)

    @Test fun la_numerazione_non_dipende_dalla_playlist() {
        val built = ChannelBuilder.build(
            lcn,
            listOf(
                entry("Rai 3 Friuli Venezia Giulia (408p)", "https://a/fvg"),
                entry("Canale 5 HD", "https://a/c5"),
                entry("Rai 1 (1080p)", "https://a/r1"),
                entry("Rai 1 (576p) [Geo-blocked]", "https://mediapolis.rai.it/r1"),
            ),
        )
        assertEquals(listOf("Rai 1", "Rai 2", "Rai 3", "Rete 4", "Canale 5"), built.take(5).map { it.name })
        assertEquals("https://mediapolis.rai.it/r1", built[0].streams.first().url)
        assertEquals(2, built[0].streams.size)
        // La versione di un'altra regione non sostituisce mai il canale 3.
        assertTrue(built[2].streams.isEmpty())
        assertEquals(null, built.first { it.name.startsWith("Rai 3 Friuli") }.number)
    }

    @Test fun gli_identificativi_sono_unici() {
        assertEquals(lcn.channels.size, lcn.channels.map { it.id }.toSet().size)
    }
}
