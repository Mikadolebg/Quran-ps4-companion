package io.github.mikadolebg.qurancompanion

import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.URL
import java.util.concurrent.CountDownLatch
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The search over real sockets, with consoles made up on the loopback's addresses. */
class ConsoleSearchTest {
    private val closing = mutableListOf<() -> Unit>()

    @After
    fun close() = closing.forEach { it() }

    private val loopback = Subnet(InetAddress.getByName("127.0.0.1") as Inet4Address, 29)

    private val wire = object : ConsoleSearch.Wire {
        override fun datagrams() = DatagramSocket()
        override fun connection(url: URL) = url.openConnection() as HttpURLConnection
    }

    private class Result : ConsoleSearch.Listener {
        val found = CopyOnWriteArrayList<Console>()
        @Volatile var silent: List<String>? = null
        val end = CountDownLatch(1)

        override fun onFound(console: Console) {
            found += console
        }

        override fun onEnd(silent: List<String>) {
            this.silent = silent
            end.countDown()
        }
    }

    /** A console at [address] that answers the discovery, from another port as a PS4 does. */
    private fun console(address: String, port: Int, answer: String) {
        val socket = DatagramSocket(InetSocketAddress(address, port))
        closing += socket::close
        thread(isDaemon = true) {
            val packet = DatagramPacket(ByteArray(512), 512)
            runCatching {
                while (true) {
                    socket.receive(packet)
                    val bytes = answer.toByteArray()
                    DatagramSocket(InetSocketAddress(address, 0)).use {
                        it.send(DatagramPacket(bytes, bytes.size, packet.socketAddress))
                    }
                }
            }
        }
    }

    /** A page at [address]:[port] whose status is [status]. */
    private fun page(address: String, port: Int, status: String) {
        val server = ServerSocket().apply { bind(InetSocketAddress(address, port)) }
        closing += server::close
        thread(isDaemon = true) {
            runCatching {
                while (true) server.accept().use { client ->
                    val request = client.getInputStream().bufferedReader()
                    val ok = request.readLine() == "GET /api/status HTTP/1.1"
                    while (!request.readLine().isNullOrEmpty()) Unit
                    val head = "HTTP/1.1 ${if (ok) "200 OK" else "404 Not Found"}\r\nContent-Length: ${status.length}"
                    client.getOutputStream().write("$head\r\nConnection: close\r\n\r\n$status".toByteArray())
                }
            }
        }
    }

    private fun answer(name: String, status: String = "200 Ok") = "HTTP/1.1 $status\nhost-type:PS4\nhost-name:$name\n"

    /** A port free on every address of the loopback used, and the [count] after it. */
    private fun freePorts(count: Int): Int = generateSequence(20000 + (System.nanoTime() % 20000).toInt()) { it + 50 }
        .first { base ->
            (base..base + count).all { port ->
                runCatching { DatagramSocket(port).close(); ServerSocket(port).close() }.isSuccess
            }
        }

    @Test
    fun `finds the consoles whose remote control is on, on whichever port`() {
        val base = freePorts(3)
        val pages = base + 1..base + 3
        val quran = """{"state":"stopped","surah":0,"recitation":""}"""
        // One with the page; one with another app's page on the first port; one without; one asleep.
        console("127.0.0.2", base, answer("Salon"))
        page("127.0.0.2", base + 1, quran)
        console("127.0.0.3", base, answer("Chambre"))
        page("127.0.0.3", base + 1, """{"title":"song.mp3"}""")
        page("127.0.0.3", base + 2, quran)
        console("127.0.0.4", base, answer("Bureau"))
        console("127.0.0.5", base, answer("Endormie", "620 Server Standby"))

        val result = Result()
        ConsoleSearch(loopback, wire, result, base, pages).start()
        assertTrue(result.end.await(10, TimeUnit.SECONDS))
        assertEquals(
            setOf(Console("Salon", "127.0.0.2", base + 1), Console("Chambre", "127.0.0.3", base + 2)),
            result.found.toSet(),
        )
        assertEquals("each console once", 2, result.found.size)
        assertEquals(listOf("Bureau"), result.silent)
        assertEquals("http://127.0.0.3:${base + 2}/", result.found.first { it.name == "Chambre" }.url)
    }

    @Test
    fun `a network gone while a console is visited ends the search as any other`() {
        val base = freePorts(2)
        console("127.0.0.2", base, answer("Salon"))
        val gone = object : ConsoleSearch.Wire by wire {
            override fun connection(url: URL): HttpURLConnection = throw IOException("no network")
        }
        val result = Result()
        ConsoleSearch(loopback, gone, result, base, base + 1..base + 2).start()
        assertTrue(result.end.await(10, TimeUnit.SECONDS))
        assertTrue(result.found.isEmpty())
        assertEquals(listOf("Salon"), result.silent)
    }

    @Test
    fun `a search stopped at any moment says nothing more`() {
        val base = freePorts(1)
        console("127.0.0.2", base, answer("Salon"))
        val crashes = CopyOnWriteArrayList<Throwable>()
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> crashes += e }
        closing += { Thread.setDefaultUncaughtExceptionHandler(before) }
        // Stopped before its first request, while the answer comes, and after.
        val results = (0L..40L).map { ms ->
            Result().also {
                val search = ConsoleSearch(loopback, wire, it, base, base + 1..base + 1)
                search.start()
                Thread.sleep(ms / 4)
                search.stop()
            }
        }
        assertFalse(results.last().end.await(3, TimeUnit.SECONDS))
        assertTrue(results.all { it.found.isEmpty() && it.silent == null })
        assertEquals(emptyList<Throwable>(), crashes)
    }
}
