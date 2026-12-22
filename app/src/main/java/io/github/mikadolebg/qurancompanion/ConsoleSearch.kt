package io.github.mikadolebg.qurancompanion

import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** A console whose remote control answers at [address]:[port]. */
data class Console(val name: String, val address: String, val port: Int) {
    val url get() = "http://$address:$port/"
}

/**
 * Looks once for the consoles of [subnet] whose remote control is on: asks every PS4 to name
 * itself, then each one for Quran's page on the ports its service takes one of.
 */
class ConsoleSearch(
    private val subnet: Subnet,
    private val wire: Wire,
    private val listener: Listener,
    private val discoveryPort: Int = Discovery.PORT,
    private val pagePorts: IntRange = 8080..8089,
) {
    /** What the search sends through; both throw an IOException once the network is gone. */
    interface Wire {
        fun datagrams(): DatagramSocket
        fun connection(url: URL): HttpURLConnection
    }

    /** Called from the search's threads; not after [stop] returned, but for a call under way. */
    interface Listener {
        fun onFound(console: Console)

        /** The search is over; [silent] names the consoles that are on without their remote control. */
        fun onEnd(silent: List<String>)
    }

    @Volatile private var stopped = false
    @Volatile private var socket: DatagramSocket? = null
    private val visits = Executors.newCachedThreadPool()
    private val silent = ConcurrentLinkedQueue<String>()

    fun start() {
        thread(name = "console-search") {
            try {
                wire.datagrams().use {
                    socket = it
                    if (!stopped) listen(it)
                }
            } catch (_: IOException) {
                // The network went, or stop() closed the socket: what was heard so far stands.
            }
            visits.shutdown()
            visits.awaitTermination(VISIT_MS + ANSWER_MS, TimeUnit.MILLISECONDS)
            if (!stopped) listener.onEnd(silent.sorted())
        }
    }

    fun stop() {
        stopped = true
        socket?.close()
        visits.shutdownNow()
    }

    /** Sends the requests when they are due and, until the end, visits each console that answers. */
    private fun listen(socket: DatagramSocket) {
        socket.broadcast = true
        val start = System.nanoTime()
        fun elapsed() = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start)
        val heard = HashSet<InetAddress>()
        val packet = DatagramPacket(ByteArray(2048), 2048)
        var sent = 0
        while (elapsed() < LISTEN_MS) {
            if (sent < REQUESTS_MS.size && elapsed() >= REQUESTS_MS[sent]) {
                // Some access points drop broadcasts: the last time, each address is asked.
                val last = ++sent == REQUESTS_MS.size
                request(socket, if (last) subnet.others else listOf(subnet.broadcast))
            }
            val next = REQUESTS_MS.getOrElse(sent) { LISTEN_MS }
            socket.soTimeout = (next - elapsed()).coerceAtLeast(1).toInt()
            packet.length = packet.data.size
            try {
                socket.receive(packet)
            } catch (_: SocketTimeoutException) {
                continue
            }
            val name = Discovery.consoleName(String(packet.data, 0, packet.length, Charsets.UTF_8)) ?: continue
            val address = packet.address
            if (heard.add(address)) {
                try {
                    visits.execute { visit(name, address) }
                } catch (_: RejectedExecutionException) {
                    return // stop() came between the answer and its visit
                }
            }
        }
    }

    private fun request(socket: DatagramSocket, addresses: List<InetAddress>) {
        for (address in addresses) {
            try {
                socket.send(DatagramPacket(Discovery.REQUEST, Discovery.REQUEST.size, address, discoveryPort))
            } catch (e: IOException) {
                // An address without a route does not keep the others from being asked.
                if (stopped) throw e
            }
        }
    }

    private fun visit(name: String, address: InetAddress) {
        val end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(VISIT_MS)
        val host = address.hostAddress ?: return
        val port = pagePorts.firstOrNull { !stopped && System.nanoTime() < end && hasPage(host, it) }
        if (stopped) return
        if (port != null) listener.onFound(Console(name, host, port)) else silent.add(name)
    }

    private fun hasPage(host: String, port: Int): Boolean {
        var connection: HttpURLConnection? = null
        return try {
            connection = wire.connection(URL("http", host, port, "/api/status")).apply {
                connectTimeout = ANSWER_MS.toInt()
                readTimeout = ANSWER_MS.toInt()
                useCaches = false
                instanceFollowRedirects = false
            }
            connection.responseCode == HttpURLConnection.HTTP_OK && Discovery.isQuran(firstChars(connection))
        } catch (_: IOException) {
            false
        } finally {
            connection?.disconnect()
        }
    }

    /** The start of the answer, much longer than a status: another server may send without end. */
    private fun firstChars(connection: HttpURLConnection): String = connection.inputStream.reader().use { reader ->
        val chars = CharArray(STATUS_MAX)
        var length = 0
        while (length < chars.size) {
            val n = reader.read(chars, length, chars.size - length)
            if (n < 0) break
            length += n
        }
        String(chars, 0, length)
    }

    private companion object {
        /** When the requests go out: a datagram may be lost, over Wi-Fi above all. */
        val REQUESTS_MS = longArrayOf(0, 300, 800)
        const val LISTEN_MS = 2000L
        const val ANSWER_MS = 1500L
        const val VISIT_MS = 4000L
        const val STATUS_MAX = 16 * 1024
    }
}
