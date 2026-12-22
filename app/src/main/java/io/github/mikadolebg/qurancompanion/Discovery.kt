package io.github.mikadolebg.qurancompanion

import org.json.JSONException
import org.json.JSONObject

/**
 * The PS4's own discovery, which Remote Play finds consoles with: a console that is on answers a
 * datagram to its port 987 with a few lines, its name among them.
 */
object Discovery {
    const val PORT = 987

    val REQUEST = "SRCH * HTTP/1.1\ndevice-discovery-protocol-version:00020020\n\n".toByteArray()

    private const val NAME_MAX = 64

    /** The name of the PS4 that sent [answer]; null for one in rest mode or anything else. */
    fun consoleName(answer: String): String? {
        val lines = answer.lines()
        if (!Regex("HTTP/1\\.\\d 200\\b.*").matches(lines.first())) return null
        val fields = lines.drop(1).filter { ':' in it }
            .associate { it.substringBefore(':').trim().lowercase() to it.substringAfter(':').trim() }
        if (fields["host-type"] != "PS4") return null
        return fields["host-name"].orEmpty().filterNot(Char::isISOControl).take(NAME_MAX).ifBlank { "PS4" }
    }

    /**
     * [status], what /api/status answers, is Quran's: another app of the console may have a page
     * on the same ports, with a status of its own.
     */
    fun isQuran(status: String): Boolean = try {
        JSONObject(status).run { has("recitation") && has("surah") }
    } catch (_: JSONException) {
        false
    }
}
