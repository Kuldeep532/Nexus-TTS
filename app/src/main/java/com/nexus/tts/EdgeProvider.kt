package com.nexus.tts

import okhttp3.*
import okio.ByteString
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Online Microsoft neural voices through the Edge "Read Aloud" service (no API key).
 * This is an unofficial endpoint: Microsoft can change it at any time.
 */
class EdgeProvider(private val voiceName: () -> String) : VoiceProvider {
    private val client = OkHttpClient.Builder().readTimeout(30, TimeUnit.SECONDS).build()
    private val token = "6A5AA1D4EAFF4E9FB37E23D68491D6F4"

    private fun gec(): String {
        var ticks = System.currentTimeMillis() / 1000 + 11644473600L
        ticks -= ticks % 300
        val src = "${ticks * 10_000_000L}$token"
        return MessageDigest.getInstance("SHA-256").digest(src.toByteArray(Charsets.US_ASCII))
            .joinToString("") { "%02X".format(it) }
    }

    private fun pct(v: Float) = "%+d%%".format(((v - 1f) * 100).toInt())

    override fun synthesize(text: String, lang: String, rate: Float, pitch: Float, volume: Float,
                            sink: PcmSink, isCancelled: () -> Boolean): Boolean {
        val voice = voiceName()
        val url = "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1" +
            "?TrustedClientToken=$token&Sec-MS-GEC=${gec()}&Sec-MS-GEC-Version=1-130.0.2849.68" +
            "&ConnectionId=${UUID.randomUUID().toString().replace("-", "")}"
        val req = Request.Builder().url(url)
            .header("Origin", "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold")
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0")
            .build()
        val done = CountDownLatch(1)
        var ok = false
        var started = false
        val esc = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='${voice.take(5)}'>" +
            "<voice name='$voice'><prosody pitch='${"%+d".format(((pitch - 1f) * 50).toInt())}Hz' rate='${pct(rate)}' volume='${pct(volume)}'>$esc</prosody></voice></speak>"
        val ts = java.util.Date().toString()
        val ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(w: WebSocket, r: Response) {
                w.send("X-Timestamp:$ts\r\nContent-Type:application/json; charset=utf-8\r\nPath:speech.config\r\n\r\n" +
                    "{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":{\"sentenceBoundaryEnabled\":\"false\",\"wordBoundaryEnabled\":\"false\"},\"outputFormat\":\"raw-24khz-16bit-mono-pcm\"}}}}\r\n")
                w.send("X-RequestId:${UUID.randomUUID().toString().replace("-", "")}\r\nContent-Type:application/ssml+xml\r\nX-Timestamp:$ts\r\nPath:ssml\r\n\r\n$ssml")
            }
            override fun onMessage(w: WebSocket, text: String) {
                if (text.contains("Path:turn.end")) { ok = true; w.close(1000, null); done.countDown() }
            }
            override fun onMessage(w: WebSocket, bytes: ByteString) {
                val b = bytes.toByteArray()
                if (b.size < 2) return
                val hl = ((b[0].toInt() and 0xFF) shl 8) or (b[1].toInt() and 0xFF)
                if (b.size < 2 + hl) return
                if (!String(b, 2, hl).contains("Path:audio")) return
                val len = b.size - 2 - hl
                if (len <= 0) return
                if (!started) { started = true; sink.start(24000, 1) }
                sink.write(b, 2 + hl, len)
            }
            override fun onFailure(w: WebSocket, t: Throwable, r: Response?) { done.countDown() }
            override fun onClosed(w: WebSocket, code: Int, reason: String) { done.countDown() }
        })
        while (!done.await(100, TimeUnit.MILLISECONDS)) {
            if (isCancelled()) { ws.cancel(); return false }
        }
        return ok
    }
}
