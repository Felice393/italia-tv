package com.italiatv.app.playlist

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class SourceListTest {
    @Test fun ignora_commenti_righe_vuote_e_doppioni() {
        val text = "# nota\n\n https://a/x.m3u \nhttps://a/x.m3u\nciao\nhttp://b/y.m3u"
        assertEquals(listOf("https://a/x.m3u", "http://b/y.m3u"), SourceList.parse(text))
    }

    @Test fun il_file_incluso_contiene_le_due_liste() {
        assertEquals(2, SourceList.parse(File("src/main/assets/liste.txt").readText()).size)
    }
}
