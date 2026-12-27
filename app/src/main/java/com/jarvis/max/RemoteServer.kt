package com.jarvis.max

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Local-network section remote. Deliberately exposes only fixed in-app navigation.
 * This is an HTTP prototype for a trusted home LAN, not an internet-facing service.
 */
class RemoteServer(private val pairingCode: String, private val onCommand: (String) -> Unit) {
    @Volatile private var socket: ServerSocket? = null
    private val running = AtomicBoolean(false)
    private val clients = Executors.newFixedThreadPool(4)
    private val failures = ConcurrentHashMap<String, MutableList<Long>>()

    fun start(): Boolean {
        if (running.get()) return true
        return try {
        val server = ServerSocket()
        server.reuseAddress = true
        server.bind(java.net.InetSocketAddress("0.0.0.0", 8765), 12)
        socket = server
        running.set(true)
        Thread({
            while (running.get()) {
                try {
                    val client = server.accept()
                    clients.execute { serve(client) }
                } catch (_: Exception) {
                    if (!running.get()) break
                }
            }
        }, "jarvis-remote-accept").apply { isDaemon = true }.start()
        true
    } catch (_: Exception) {
        stopServer()
        false
        }
    }

    private fun serve(client: Socket) {
        client.use { c ->
            try {
                c.soTimeout = 3500
                val reader = BufferedReader(InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))
                val requestLine = reader.readLine()?.take(2048) ?: return
                var headerCount = 0
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    headerCount++
                    if (headerCount > 32 || line.length > 4096) return
                }
                val parts = requestLine.split(" ")
                if (parts.size < 2 || parts[0] != "GET") {
                    writeResponse(c, 405, "{\"ok\":false,\"error\":\"GET only\"}", "application/json")
                    return
                }
                val requestTarget = parts[1]
                val response = when {
                    requestTarget == "/" || requestTarget == "/remote" -> html()
                    requestTarget.startsWith("/cmd?") -> command(requestTarget, c.inetAddress.hostAddress ?: "unknown")
                    else -> reply(404, "{\"ok\":false}", "application/json")
                }
                c.getOutputStream().write(response.toByteArray(StandardCharsets.UTF_8))
                c.getOutputStream().flush()
            } catch (_: Exception) {
                // Client disconnects and malformed requests should not terminate the server.
            }
        }
    }

    private fun command(path: String, clientIp: String): String {
        val now = System.currentTimeMillis()
        val attempts = failures.computeIfAbsent(clientIp) { mutableListOf() }
        synchronized(attempts) {
            attempts.removeAll { now - it > 60_000L }
            if (attempts.size >= 10) {
                return reply(429, "{\"ok\":false,\"error\":\"Too many attempts. Wait one minute.\"}", "application/json")
            }
        }
        val params = try {
            path.substringAfter("?").split("&").mapNotNull { item ->
                val pair = item.split("=", limit = 2)
                if (pair.size == 2) URLDecoder.decode(pair[0], "UTF-8") to URLDecoder.decode(pair[1], "UTF-8") else null
            }.toMap()
        } catch (_: Exception) {
            return reply(400, "{\"ok\":false,\"error\":\"Invalid request\"}", "application/json")
        }
        val supplied = params["code"].orEmpty()
        val accepted = MessageDigest.isEqual(
            supplied.toByteArray(StandardCharsets.UTF_8),
            pairingCode.toByteArray(StandardCharsets.UTF_8)
        )
        if (!accepted) {
            synchronized(attempts) { attempts.add(now) }
            return reply(403, "{\"ok\":false,\"error\":\"Pairing code rejected\"}", "application/json")
        }
        failures.remove(clientIp)
        val action = params["action"].orEmpty().uppercase()
        val allowed = setOf("HOME", "STUDY", "GAMES", "WEBVERSE", "REMOTE", "VOICE", "COMMAND", "SETTINGS", "BACK")
        if (action !in allowed) {
            return reply(400, "{\"ok\":false,\"error\":\"Unsupported command\"}", "application/json")
        }
        try {
            onCommand(action)
        } catch (_: Exception) {
            return reply(500, "{\"ok\":false,\"error\":\"Command could not be delivered\"}", "application/json")
        }
        return reply(200, "{\"ok\":true,\"action\":\"$action\"}", "application/json")
    }

    private fun reply(statusCode: Int, body: String, type: String): String {
        val status = when (statusCode) {
            200 -> "200 OK"
            400 -> "400 Bad Request"
            403 -> "403 Forbidden"
            405 -> "405 Method Not Allowed"
            429 -> "429 Too Many Requests"
            500 -> "500 Internal Server Error"
            else -> "404 Not Found"
        }
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        return "HTTP/1.1 $status\r\nContent-Type: $type; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\nConnection: close\r\n\r\n$body"
    }

    private fun writeResponse(socket: Socket, statusCode: Int, body: String, type: String) {
        socket.getOutputStream().write(reply(statusCode, body, type).toByteArray(StandardCharsets.UTF_8))
        socket.getOutputStream().flush()
    }

    private fun html(): String {
        val body = """<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<meta name="theme-color" content="#07111f"><title>J.A.R.V.I.S. MAX Remote</title>
<style>
:root{color-scheme:dark;font-family:Inter,system-ui,Arial,sans-serif;background:#060d18;color:#eaf8ff}
*{box-sizing:border-box}body{margin:0;padding:22px;max-width:760px;margin:auto;background:radial-gradient(ellipse at 12% 0%,#12364c 0%,#081424 48%,#050a13 100%);min-height:100vh}
header{display:flex;align-items:center;gap:14px;margin:12px 0 24px}.orb{width:52px;height:52px;border:1px solid #38d8ff;border-radius:50%;display:grid;place-items:center;color:#51ddff;font-size:27px;box-shadow:0 0 24px #0c9bc455}
h1{font-size:20px;letter-spacing:2px;margin:0;color:#63e2ff}header p{font-size:10px;letter-spacing:1.5px;color:#88a9bd;margin:5px 0 0}
.panel{border:1px solid #24465a;background:#0b1a2aee;border-radius:18px;padding:17px;margin:12px 0;box-shadow:0 12px 35px #0004}
.kicker{color:#5fddff;font-weight:700;font-size:10px;letter-spacing:1.6px;margin-bottom:10px}
input{display:block;width:100%;background:#07111f;border:1px solid #31546a;border-radius:12px;padding:15px;color:#fff;font-size:19px;letter-spacing:7px;text-align:center;outline:none}
input:focus{border-color:#4edfff;box-shadow:0 0 0 3px #2bb8df28}
#msg{font-size:13px;color:#9cc2d5;min-height:20px;margin:12px 2px 0}
.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}
button{border:1px solid #28627d;border-radius:12px;background:linear-gradient(135deg,#12435b,#0e2a40);color:#eafaff;min-height:58px;font-size:13px;font-weight:700;letter-spacing:.5px;padding:10px;cursor:pointer;touch-action:manipulation}
button:active{background:#176584;transform:scale(.98)}button:focus-visible{outline:3px solid #55defe;outline-offset:2px}
.note{font-size:12px;line-height:1.55;color:#8daabd}.pill{display:inline-block;border:1px solid #26584c;border-radius:99px;padding:6px 10px;color:#9be6c7;font-size:10px;letter-spacing:1px}
@media(min-width:560px){.grid{grid-template-columns:repeat(3,minmax(0,1fr))}body{padding:30px}}
</style></head><body>
<header><div class="orb">◉</div><div><h1>J.A.R.V.I.S. MAX</h1><p>WIRELESS TABLET CONTROL  /  LOCAL NETWORK</p></div></header>
<section class="panel"><div class="kicker">01 / SECURE PAIRING</div><input id="code" inputmode="numeric" autocomplete="one-time-code" maxlength="6" placeholder="••••••" aria-label="Six digit pairing code"><p id="msg" role="status">Connect to the same trusted Wi-Fi, then enter the code shown on your TV.</p></section>
<section class="panel"><div class="kicker">02 / COMMAND DECK</div><div class="grid">
<button onclick="send('HOME')">⌂ &nbsp; OVERVIEW</button><button onclick="send('STUDY')">▤ &nbsp; STUDY CENTRE</button><button onclick="send('GAMES')">◈ &nbsp; GAMES LIBRARY</button>
<button onclick="send('WEBVERSE')">◎ &nbsp; WEBVERSE</button><button onclick="send('VOICE')">◉ &nbsp; VOICE</button><button onclick="send('COMMAND')">▦ &nbsp; COMMAND CENTRE</button>
<button onclick="send('SETTINGS')">⚙ &nbsp; SETTINGS</button><button onclick="send('BACK')">← &nbsp; BACK</button><button onclick="send('REMOTE')">⌘ &nbsp; REMOTE INFO</button>
</div></section>
<section class="panel"><span class="pill">LIMITED LOCAL CONTROL</span><p class="note">This remote switches J.A.R.V.I.S. MAX sections only. It is not a full Sony TV remote and does not control volume, channels, power or other TV system functions. Keep the pairing code private and use trusted home Wi-Fi only.</p></section>
<script>
async function send(action){
 const code=document.getElementById('code').value.trim(),msg=document.getElementById('msg');
 if(!/^\d{6}$/.test(code)){msg.textContent='Enter the six-digit pairing code from your TV.';return;}
 msg.textContent='Sending '+action+'…';
 try{const response=await fetch('/cmd?code='+encodeURIComponent(code)+'&action='+encodeURIComponent(action),{method:'GET',cache:'no-store'});let data={};try{data=await response.json()}catch(e){}
 if(response.ok&&data.ok){msg.textContent='Connected  •  '+action+' opened on J.A.R.V.I.S. MAX';}
 else{msg.textContent=data.error||('Request failed ('+response.status+').');}
 }catch(e){msg.textContent='Cannot reach the TV app. Check Wi-Fi and confirm the app is open.';}
}
</script></body></html>"""
        return reply(200, body, "text/html")
    }

    fun stopServer() {
        running.set(false)
        try { socket?.close() } catch (_: Exception) {}
        socket = null
        clients.shutdownNow()
        try { clients.awaitTermination(250, TimeUnit.MILLISECONDS) } catch (_: Exception) {}
    }

    companion object {
        fun ip(): String = try {
            val interfaces = NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback }
            val addresses = interfaces.flatMap { network ->
                network.inetAddresses.toList().filterIsInstance<Inet4Address>()
                    .filter { !it.isLoopbackAddress && !it.isLinkLocalAddress && it.isSiteLocalAddress }
                    .map { network.name.lowercase() to it.hostAddress }
            }
            addresses.sortedBy { (name, _) ->
                when {
                    name.startsWith("wlan") || name.contains("wifi") -> 0
                    name.startsWith("eth") -> 1
                    else -> 2
                }
            }.firstOrNull()?.second ?: "TV-IP-ADDRESS"
        } catch (_: Exception) {
            "TV-IP-ADDRESS"
        }
    }
}
