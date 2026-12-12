package com.italiatv.app.playlist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class PlaylistTest {
    @get:Rule val folder = TemporaryFolder()

    private val sample = """
        #EXTM3U
        #EXTINF:-1 tvg-id="Rai1.it" tvg-logo="http://x/a,b.png" group-title="General",Rai 1 (1080p)
        #EXTVLCOPT:http-user-agent=Agente/1.0
        https://example.org/rai1.m3u8
        #EXTINF:-1,Altro
        https://example.org/altro.m3u8
        #EXTINF:-1,Doppione
        https://example.org/altro.m3u8
    """.trimIndent()

    @Test fun legge_attributi_opzioni_ed_elimina_i_doppioni() {
        val entries = M3uParser.parse(sample)
        assertEquals(2, entries.size)
        assertEquals("Rai 1 (1080p)", entries[0].name)
        assertEquals("http://x/a,b.png", entries[0].logo)
        assertEquals("Agente/1.0", entries[0].userAgent)
        assertEquals(null, entries[1].userAgent)
    }

    @Test fun un_download_errato_non_sostituisce_la_copia() {
        val store = PlaylistStore(folder.root, minEntries = 2)
        store.save(sample)
        assertThrows(IOException::class.java) { store.save("<html>errore</html>") }
        assertEquals(2, store.entries().size)
    }
}
