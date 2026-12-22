package io.github.mikadolebg.qurancompanion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryTest {
    /** What a PS4 on 10.50 answers, its host-id left out. */
    private val answer = """
        HTTP/1.1 200 Ok
        host-type:PS4
        host-name:PS4-470
        host-request-port:997
        device-discovery-protocol-version:00020020
        system-version:10508011
        running-app-name:Quran
        running-app-titleid:QRAN00001
    """.trimIndent() + "\n"

    @Test
    fun `a console that is on gives its name`() {
        assertEquals("PS4-470", Discovery.consoleName(answer))
        assertEquals("Salon: PS4", Discovery.consoleName(answer.replace("PS4-470", "Salon: PS4")))
        assertEquals("PS4-470", Discovery.consoleName(answer.replace("\n", "\r\n")))
    }

    @Test
    fun `a console in rest mode, or something else, does not count`() {
        assertNull(Discovery.consoleName(answer.replace("200 Ok", "620 Server Standby")))
        assertNull(Discovery.consoleName(answer.replace("host-type:PS4", "host-type:PS5")))
        assertNull(Discovery.consoleName(""))
        assertNull(Discovery.consoleName("SRCH * HTTP/1.1\ndevice-discovery-protocol-version:00020020\n\n"))
    }

    @Test
    fun `a name is shown short, without control characters`() {
        assertEquals("AB", Discovery.consoleName(answer.replace("PS4-470", "A\u0007B")))
        assertEquals(64, Discovery.consoleName(answer.replace("PS4-470", "x".repeat(500)))?.length)
        assertEquals("PS4", Discovery.consoleName(answer.replace("PS4-470", "")))
    }

    @Test
    fun `Quran's status is told from another app's`() {
        assertTrue(Discovery.isQuran("""{"state":"stopped","surah":0,"recitation":"","volume":95}"""))
        assertFalse(Discovery.isQuran("""{"state":"stopped","title":"song.mp3","volume":95}"""))
        assertFalse(Discovery.isQuran("<!DOCTYPE html><title>Something else</title>"))
        assertFalse(Discovery.isQuran(""))
    }
}
