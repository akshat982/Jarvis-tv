package com.jarvis.tv

import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread

class RemoteServer(private val port: Int = 8765) {
    private var server: ServerSocket? = null
    val commands = LinkedBlockingQueue<String>()
    @Volatile var running = false
        private set

    fun start() {
        if (running) return
        running = true
        thread(name = "JarvisRemoteServer", isDaemon = true) {
            try {
                server = ServerSocket(port)
                while (running) {
                    val client = server?.accept() ?: break
                    thread(isDaemon = true) { handle(client) }
                }
            } catch (_: Exception) {
                running = false
            }
        }
    }

    private fun handle(socket: Socket) {
        socket.use { s ->
            try {
                s.soTimeout = 2500
                val input = s.getInputStream().bufferedReader()
                val first = input.readLine() ?: return
                while (input.readLine()?.isNotEmpty() == true) { }
                val path = first.split(" ").getOrNull(1) ?: "/"
                val response = if (path.startsWith("/cmd?")) {
                    val raw = path.substringAfter("cmd?", "")
                    val cmd = raw.split("&").firstOrNull()?.substringAfter("v=", "") ?: ""
                    val decoded = URLDecoder.decode(cmd, StandardCharsets.UTF_8.name())
                    if (decoded in listOf("HOME","STUDY","GAMES","WEBVERSE","BACK","UP","DOWN","LEFT","RIGHT","OK","VOICE")) {
                        commands.offer(decoded)
                    }
                    "OK"
                } else REMOTE_PAGE
                val bytes = response.toByteArray(Charsets.UTF_8)
                val type = if (path.startsWith("/cmd?")) "text/plain" else "text/html; charset=utf-8"
                val out = s.getOutputStream()
                out.write("HTTP/1.1 200 OK\r\nContent-Type: $type\r\nContent-Length: ${bytes.size}\r\nAccess-Control-Allow-Origin: *\r\nConnection: close\r\n\r\n".toByteArray())
                out.write(bytes)
                out.flush()
            } catch (_: Exception) { }
        }
    }

    fun stop() {
        running = false
        try { server?.close() } catch (_: Exception) { }
        server = null
    }

    companion object {
        private val REMOTE_PAGE = """<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><title>JARVIS Remote</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#07101f;color:#eaf8ff;font:18px system-ui;text-align:center;padding:22px}
h1{color:#42d9f5;letter-spacing:3px;font-size:25px}p{color:#9db2c8;font-size:14px}
.grid{max-width:440px;margin:24px auto;display:grid;grid-template-columns:repeat(3,1fr);gap:12px}
button{border:1px solid #28718a;background:#102b40;color:#fff;border-radius:17px;min-height:76px;font-size:22px;font-weight:700;touch-action:manipulation}
button:active{background:#17617a;transform:scale(.97)}.wide{grid-column:span 3;min-height:62px;font-size:17px}
small{color:#8ca8bd}
</style></head><body><h1>J.A.R.V.I.S.</h1><p>TABLET REMOTE · SAME WI-FI NETWORK</p>
<div class="grid">
<button onclick="send('UP')">▲</button><button onclick="send('OK')">OK</button><button onclick="send('BACK')">↩</button>
<button onclick="send('LEFT')">◀</button><button onclick="send('DOWN')">▼</button><button onclick="send('RIGHT')">▶</button>
<button class="wide" onclick="send('HOME')">⌂ HOME</button>
<button class="wide" onclick="send('STUDY')">STUDY ZONE</button>
<button class="wide" onclick="send('GAMES')">GAMES ZONE</button>
<button class="wide" onclick="send('WEBVERSE')">WEBVERSE</button>
<button class="wide" onclick="send('VOICE')">🎙 VOICE</button>
</div><small>Keep J.A.R.V.I.S. TV open while using this remote.</small>
<script>function send(v){fetch('/cmd?v='+encodeURIComponent(v)).catch(()=>alert('Cannot reach TV. Check Wi-Fi and keep the TV app open.'))}</script>
</body></html>"""
}
