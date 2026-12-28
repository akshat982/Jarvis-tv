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
import java.util.concurrent.ExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Local-network section remote. Deliberately exposes only fixed in-app navigation.
 * This is an HTTP prototype for a trusted home LAN, not an internet-facing service.
 */
class RemoteServer(private val pairingCode: String, private val onCommand: (String, Float, Float) -> Unit) {
    @Volatile private var socket: ServerSocket? = null
    private val running = AtomicBoolean(false)
    @Volatile private var clients: ExecutorService? = null
    private val failures = ConcurrentHashMap<String, MutableList<Long>>()

    fun start(): Boolean {
        if (running.get()) return true
        return try {
        val pool = Executors.newFixedThreadPool(4)
        clients = pool
        val server = ServerSocket()
        server.reuseAddress = true
        server.bind(java.net.InetSocketAddress("0.0.0.0", 8765), 12)
        socket = server
        running.set(true)
        Thread({
            while (running.get()) {
                try {
                    val client = server.accept()
                    pool.execute { serve(client) }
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
        val navigation = setOf("HOME", "STUDY", "GAMES", "WEBVERSE", "REMOTE", "VOICE", "COMMAND", "SETTINGS", "BACK", "UP", "DOWN", "LEFT", "RIGHT", "SELECT")
        val pointer = setOf("POINTER_MOVE", "POINTER_TAP", "POINTER_DOWN", "POINTER_UP")
        if (action !in navigation && action !in pointer) {
            return reply(400, "{\"ok\":false,\"error\":\"Unsupported command\"}", "application/json")
        }
        val x = params["x"]?.toFloatOrNull() ?: 0f
        val y = params["y"]?.toFloatOrNull() ?: 0f
        if (action in pointer && (!x.isFinite() || !y.isFinite() || x !in 0f..1f || y !in 0f..1f)) {
            return reply(400, "{\"ok\":false,\"error\":\"Invalid pointer coordinates\"}", "application/json")
        }
        try {
            onCommand(action, x, y)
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
.dpad{display:grid;grid-template-columns:repeat(3,1fr);grid-template-rows:64px 64px 64px;gap:8px;max-width:360px;margin:auto}.dpad button{min-height:58px;font-size:21px}.dpad small{display:block;font-size:9px;letter-spacing:1px}.up{grid-column:2;grid-row:1}.left{grid-column:1;grid-row:2}.ok{grid-column:2;grid-row:2;background:linear-gradient(135deg,#17617b,#10435d)}.right{grid-column:3;grid-row:2}.down{grid-column:2;grid-row:3}#pad{height:230px;position:relative;border:1px solid #28627d;border-radius:16px;background:radial-gradient(ellipse at center,#15374c,#071321);overflow:hidden;touch-action:none;user-select:none}#cross{position:absolute;left:50%;top:50%;transform:translate(-50%,-50%);font-size:28px;color:#64e2ff;pointer-events:none}.padlabel{position:absolute;left:0;right:0;bottom:18px;text-align:center;font-size:10px;line-height:1.7;color:#779bb0;pointer-events:none}.mousebuttons{margin-top:10px}.note{font-size:12px;line-height:1.55;color:#8daabd}.pill{display:inline-block;border:1px solid #26584c;border-radius:99px;padding:6px 10px;color:#9be6c7;font-size:10px;letter-spacing:1px}
@media(min-width:560px){.grid{grid-template-columns:repeat(3,minmax(0,1fr))}body{padding:30px}}
</style></head><body>
<header><div class="orb">◉</div><div><h1>J.A.R.V.I.S. MAX</h1><p>WIRELESS TABLET CONTROL  /  LOCAL NETWORK</p></div></header>
<section class="panel"><div class="kicker">01 / SECURE PAIRING</div><input id="code" inputmode="numeric" autocomplete="one-time-code" maxlength="6" placeholder="••••••" aria-label="Six digit pairing code"><p id="msg" role="status">Connect to the same trusted Wi-Fi, then enter the code shown on your TV.</p></section>
<section class="panel"><div class="kicker">02 / COMMAND DECK</div><div class="grid">
<button onclick="send('HOME')">⌂ &nbsp; OVERVIEW</button><button onclick="send('STUDY')">▤ &nbsp; STUDY CENTRE</button><button onclick="send('GAMES')">◈ &nbsp; GAMES LIBRARY</button>
<button onclick="send('WEBVERSE')">◎ &nbsp; WEBVERSE</button><button onclick="send('VOICE')">◉ &nbsp; VOICE</button><button onclick="send('COMMAND')">▦ &nbsp; COMMAND CENTRE</button>
<button onclick="send('SETTINGS')">⚙ &nbsp; SETTINGS</button><button onclick="send('BACK')">← &nbsp; BACK</button><button onclick="send('REMOTE')">⌘ &nbsp; REMOTE INFO</button>
</div></section>
<section class="panel"><div class="kicker">03 / DIRECTIONAL CONTROL</div><div class="dpad"><button class="up" onclick="send('UP')">▲<small>UP</small></button><button class="left" onclick="send('LEFT')">◀<small>LEFT</small></button><button class="ok" onclick="send('SELECT')">OK<small>SELECT</small></button><button class="right" onclick="send('RIGHT')">▶<small>RIGHT</small></button><button class="down" onclick="send('DOWN')">▼<small>DOWN</small></button></div><p class="note">Move focus between J.A.R.V.I.S. tiles, lists and buttons. Press OK to activate.</p></section><section class="panel"><div class="kicker">04 / TOUCHPAD MOUSE</div><div id="pad"><span id="cross">⊕</span><span class="padlabel">MOVE POINTER HERE<br>Tap to click • Hold and move to drag</span></div><div class="grid mousebuttons"><button onclick="send('POINTER_TAP',lastX,lastY)">TAP / CLICK</button><button id="drag" onclick="toggleDrag()">HOLD TO DRAG</button></div><p class="note">Move the pointer over the TV app, tap to click, or hold drag mode while moving.</p></section><section class="panel"><span class="pill">LIMITED LOCAL CONTROL</span><p class="note">This remote switches J.A.R.V.I.S. MAX sections only. It is not a full Sony TV remote and does not control volume, channels, power or other TV system functions. Keep the pairing code private and use trusted home Wi-Fi only.</p></section>
<script>
let lastX=.5,lastY=.5,dragging=false,lastMove=0;
async function send(action,x,y){
 const code=document.getElementById('code').value.trim(),msg=document.getElementById('msg');
 if(!/^\d{6}$/.test(code)){msg.textContent='Enter the six-digit pairing code from your TV.';return;}
 const coords=x===undefined?'':'&x='+encodeURIComponent(x)+'&y='+encodeURIComponent(y);
 try{const response=await fetch('/cmd?code='+encodeURIComponent(code)+'&action='+encodeURIComponent(action)+coords,{cache:'no-store'});let data={};try{data=await response.json()}catch(e){}
 if(!response.ok||!data.ok)msg.textContent=data.error||('Request failed ('+response.status+').');
 else if(action!=='POINTER_MOVE')msg.textContent='Connected • '+action;
 }catch(e){msg.textContent='Cannot reach the TV app. Check Wi-Fi and confirm the app is open.';}
}
const pad=document.getElementById('pad'),cross=document.getElementById('cross');
function locate(e){const b=pad.getBoundingClientRect();lastX=Math.max(0,Math.min(1,(e.clientX-b.left)/b.width));lastY=Math.max(0,Math.min(1,(e.clientY-b.top)/b.height));cross.style.left=(lastX*100)+'%';cross.style.top=(lastY*100)+'%';}
pad.addEventListener('pointerdown',e=>{e.preventDefault();pad.setPointerCapture(e.pointerId);locate(e);send(dragging?'POINTER_DOWN':'POINTER_TAP',lastX,lastY);});
pad.addEventListener('pointermove',e=>{if(e.buttons||e.pointerType==='touch'||e.pointerType==='pen'){locate(e);const now=Date.now();if(now-lastMove>55){lastMove=now;send('POINTER_MOVE',lastX,lastY);}}});
pad.addEventListener('pointerup',e=>{if(dragging)send('POINTER_UP',lastX,lastY);});
function toggleDrag(){dragging=!dragging;document.getElementById('drag').textContent=dragging?'RELEASE DRAG':'HOLD TO DRAG';send(dragging?'POINTER_DOWN':'POINTER_UP',lastX,lastY);}

</script></body></html>"""
        return reply(200, body, "text/html")
    }

    fun stopServer() {
        running.set(false)
        try { socket?.close() } catch (_: Exception) {}
        socket = null
        val pool = clients
        clients = null
        pool?.shutdownNow()
        try { pool?.awaitTermination(250, TimeUnit.MILLISECONDS) } catch (_: Exception) {}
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
