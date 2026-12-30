package com.jarvis.max

import android.content.Context
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.GeneralName
import org.bouncycastle.asn1.x509.GeneralNames
import org.bouncycastle.asn1.x509.Extension
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocket
import java.util.Date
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
class RemoteServer(private val context: Context, private val pairingCode: String, private val onCommand: (String, Float, Float) -> Unit) {
    @Volatile private var socket: ServerSocket? = null
    private val running = AtomicBoolean(false)
    @Volatile private var clients: ExecutorService? = null
    private val failures = ConcurrentHashMap<String, MutableList<Long>>()

    fun start(): Boolean {
        if (running.get()) return true
        return try {
        val pool = Executors.newFixedThreadPool(4)
        clients = pool
        val server = createSecureServerSocket()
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
                    requestTarget == "/health" -> reply(200, "{\"ok\":true,\"service\":\"jarvis-max-remote\"}", "application/json")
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
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="theme-color" content="#07111f"><title>J.A.R.V.I.S. MAX • Device Remote</title>
<style>
:root{color-scheme:dark;font-family:Inter,ui-sans-serif,system-ui,-apple-system,Segoe UI,Arial,sans-serif;background:#050b15;color:#eaf8ff;--cyan:#5be1ff;--muted:#91adbf;--line:#24516a}
*{box-sizing:border-box}body{margin:0;min-height:100vh;background:radial-gradient(ellipse at 12% 0%,#174b63 0%,#0b1b2c 38%,#050b15 78%);padding:clamp(14px,3vw,32px)}
main{width:min(1120px,100%);margin:0 auto}header{display:flex;align-items:center;gap:14px;margin:8px 0 22px}.orb{width:54px;height:54px;flex:none;border:1px solid var(--cyan);border-radius:50%;display:grid;place-items:center;color:var(--cyan);font-size:28px;background:#0a2a3d;box-shadow:0 0 25px #27cfff33}h1{font-size:clamp(18px,3vw,25px);letter-spacing:2px;color:var(--cyan);margin:0}header p{font-size:10px;letter-spacing:1.4px;color:var(--muted);margin:5px 0 0}.online{margin-left:auto;border:1px solid #28614f;background:#0c2b27;color:#9de9ca;border-radius:30px;padding:8px 12px;font-size:10px;letter-spacing:1px;white-space:nowrap}
.hero,.panel{border:1px solid #24465a;background:linear-gradient(145deg,#10263aee,#091625f5);border-radius:20px;padding:clamp(15px,2.5vw,22px);margin:12px 0;box-shadow:0 15px 38px #0003}.hero{display:grid;grid-template-columns:1fr auto;gap:15px;align-items:center}.eyebrow{font-size:10px;letter-spacing:1.7px;font-weight:800;color:var(--cyan);margin-bottom:8px}.hero h2{font-size:clamp(20px,4vw,31px);line-height:1.1;margin:0 0 8px}.hero p,.note{font-size:12px;line-height:1.6;color:var(--muted);margin:0}.hero-icon{font-size:clamp(40px,7vw,68px);padding:8px 14px;color:var(--cyan)}
.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:9px}.grid.three{grid-template-columns:repeat(3,minmax(0,1fr))}
.panel-title{display:flex;align-items:center;gap:9px;margin-bottom:13px;color:var(--cyan);font-size:11px;letter-spacing:1.5px;font-weight:800}.num{display:grid;place-items:center;width:25px;height:25px;border:1px solid #2d718d;border-radius:8px;background:#0d3448}
input{display:block;width:100%;background:#07111f;border:1px solid #31546a;border-radius:13px;padding:15px;color:#fff;font-size:20px;letter-spacing:9px;text-align:center;outline:none}input:focus{border-color:var(--cyan);box-shadow:0 0 0 3px #2bb8df28}
button{border:1px solid #28627d;border-radius:13px;background:linear-gradient(135deg,#164b64,#0e2a40);color:#eafaff;min-height:52px;font-size:12px;font-weight:800;letter-spacing:.45px;padding:11px;cursor:pointer;touch-action:manipulation;transition:transform .12s,filter .12s}button:active{filter:brightness(1.35);transform:scale(.98)}button:focus-visible{outline:3px solid var(--cyan);outline-offset:2px}.primary{background:linear-gradient(135deg,#16718e,#10425b);border-color:#4bc8e8}.subtle{background:#0a1b2b;border-color:#24465a;color:#b7d2df}
#msg{font-size:12px;color:#a8c8d8;min-height:20px;margin:10px 2px 0}.pill{display:inline-block;border:1px solid #28614f;border-radius:99px;padding:6px 10px;color:#9de9ca;font-size:10px;letter-spacing:1px}
.dpad{display:grid;grid-template-columns:repeat(3,1fr);grid-template-rows:62px 62px 62px;gap:8px;max-width:370px;margin:0 auto}.dpad button{min-height:58px;font-size:19px}.dpad small{display:block;font-size:9px;letter-spacing:1px;margin-top:2px}.up{grid-column:2;grid-row:1}.left{grid-column:1;grid-row:2}.ok{grid-column:2;grid-row:2;background:linear-gradient(135deg,#16718e,#10425b)}.right{grid-column:3;grid-row:2}.down{grid-column:2;grid-row:3}
#pad{height:clamp(190px,30vh,280px);position:relative;border:1px solid #28627d;border-radius:17px;background:radial-gradient(ellipse at center,#183d53,#071321);overflow:hidden;touch-action:none;user-select:none}#cross{position:absolute;left:50%;top:50%;transform:translate(-50%,-50%);font-size:28px;color:var(--cyan);pointer-events:none;text-shadow:0 0 14px var(--cyan)}.padlabel{position:absolute;left:0;right:0;bottom:15px;text-align:center;font-size:10px;line-height:1.7;color:#89aabd;pointer-events:none}.foot{font-size:11px;line-height:1.6;color:#7896a9;margin-top:12px}
@media(min-width:760px){.grid{grid-template-columns:repeat(3,minmax(0,1fr))}.control-layout{display:grid;grid-template-columns:1fr 1fr;gap:12px}.control-layout .panel{margin:12px 0}}
@media(max-width:420px){.grid.three{grid-template-columns:repeat(2,minmax(0,1fr))}.hero{grid-template-columns:1fr}.hero-icon{display:none}.online{font-size:9px;padding:7px 8px}}
</style></head><body><main>
<header><div class="orb">◉</div><div><h1>J.A.R.V.I.S. MAX</h1><p>DEVICE REMOTE / LOCAL NETWORK CONTROL</p></div><span class="online">● TV LINK READY</span></header>
<section class="hero"><div><div class="eyebrow">SECOND SCREEN • MULTI-DEVICE</div><h2>Your device.<br>Your command.</h2><p>Use this page from a phone, tablet, laptop or desktop browser connected to the same Wi-Fi as the TV.</p></div><div class="hero-icon">⌘</div></section>
<section class="panel"><div class="panel-title"><span class="num">01</span> PAIR WITH YOUR TV</div><input id="code" inputmode="numeric" autocomplete="one-time-code" maxlength="6" placeholder="••••••" aria-label="Six digit pairing code"><p id="msg" role="status">Enter the six-digit code displayed in J.A.R.V.I.S. MAX → Device Remote.</p><p class="foot" id="device">Browser device detected • Local connection</p></section>
<section class="panel"><div class="panel-title"><span class="num">02</span> QUICK NAVIGATION</div><div class="grid three">
<button onclick="send('HOME')">⌂ &nbsp; OVERVIEW</button><button onclick="send('STUDY')">✎ &nbsp; STUDY CENTRE</button><button onclick="send('GAMES')">🎮 &nbsp; GAMES</button>
<button onclick="send('WEBVERSE')">◎ &nbsp; WEBVERSE</button><button onclick="send('VOICE')">◉ &nbsp; VOICE</button><button onclick="send('COMMAND')">▦ &nbsp; COMMAND DECK</button>
<button onclick="send('SETTINGS')">⚙ &nbsp; SETTINGS</button><button onclick="send('BACK')">← &nbsp; BACK</button><button onclick="send('REMOTE')">⌘ &nbsp; REMOTE INFO</button>
</div></section>
<div class="control-layout">
<section class="panel"><div class="panel-title"><span class="num">03</span> DIRECTIONAL CONTROL</div><div class="dpad"><button class="up" onclick="send('UP')">▲<small>UP</small></button><button class="left" onclick="send('LEFT')">◀<small>LEFT</small></button><button class="ok" onclick="send('SELECT')">OK<small>SELECT</small></button><button class="right" onclick="send('RIGHT')">▶<small>RIGHT</small></button><button class="down" onclick="send('DOWN')">▼<small>DOWN</small></button></div><p class="foot">Move focus between app buttons and tiles. Press OK to activate the selected item.</p></section>
<section class="panel"><div class="panel-title"><span class="num">04</span> TOUCHPAD POINTER</div><div id="pad"><span id="cross">⊕</span><span class="padlabel">MOVE POINTER HERE<br>Tap to click • Enable drag to hold and move</span></div><div class="grid" style="margin-top:10px"><button class="primary" onclick="send('POINTER_TAP',lastX,lastY)">TAP / CLICK</button><button class="subtle" id="drag" onclick="toggleDrag()">ENABLE DRAG</button></div><p class="foot">Pointer injection depends on the TV firmware. If it does not respond, use the directional pad and OK button.</p></section>
</div>
<section class="panel"><div class="panel-title"><span class="num">05</span> CAMERA HAND-GESTURE CONTROL</div><p class="note">Your tablet camera is processed locally in this browser. The video is not uploaded or sent to the TV. Keep the tablet on the same trusted Wi-Fi.</p><div class="grid" style="margin-top:12px"><button class="btn primary" id="startCamera">START CAMERA GESTURES</button><button class="btn" id="stopCamera" disabled>STOP CAMERA</button></div><video id="gestureVideo" autoplay playsinline muted style="width:100%;max-height:220px;object-fit:cover;border-radius:14px;background:#020812;margin-top:10px;display:none"></video><div class="pill" id="gestureStatus" style="margin-top:10px">CAMERA OFF • TAP START TO ENABLE</div><p class="note" style="margin-top:8px">Open palm = activate • Fist = Back • Pinch = Select • Thumbs up = Home • Thumbs down = Settings • One finger = Study • V sign = Webverse • Three fingers = Games • Two open palms = Home • Swipe = directional navigation. Hold each pose briefly. Allow camera access; MediaPipe loads from a public CDN.</p></section>
<section class="panel"><div class="panel-title"><span class="num">06</span> CONNECTION & SAFETY</div><span class="pill" id="connection">CHECKING TV CONNECTION…</span><p class="note" style="margin-top:10px">Keep J.A.R.V.I.S. MAX open on the TV. Both devices must be on the same trusted Wi-Fi network. This remote controls the J.A.R.V.I.S. app only; it does not control TV power, volume, channels or other installed apps. Do not share your pairing code or expose this port to the internet.</p></section>
</main>
<script src="https://cdn.jsdelivr.net/npm/@mediapipe/hands/hands.js"></script><script src="https://cdn.jsdelivr.net/npm/@mediapipe/camera_utils/camera_utils.js"></script>
<script>
let lastX=.5,lastY=.5,dragging=false,pointerActive=false,lastMove=0;
const msg=document.getElementById('msg');
document.getElementById('device').textContent='Connected controller: '+navigator.userAgent.slice(0,90);
async function checkConnection(){const badge=document.getElementById('connection');try{const response=await fetch('/health',{cache:'no-store'});const data=await response.json();badge.textContent=response.ok&&data.ok?'TV LINK ACTIVE • LOCAL WI-FI':'TV LINK CHECK FAILED';}catch(e){badge.textContent='TV LINK LOST • CHECK WI-FI';}}
checkConnection();setInterval(checkConnection,10000);
async function send(action,x,y){
 const code=document.getElementById('code').value.trim();
 if(!/^\d{6}$/.test(code)){msg.textContent='Enter the six-digit pairing code shown on the TV.';return;}
 const coords=x===undefined?'':'&x='+encodeURIComponent(x)+'&y='+encodeURIComponent(y);
 try{
  const response=await fetch('/cmd?code='+encodeURIComponent(code)+'&action='+encodeURIComponent(action)+coords,{cache:'no-store'});
  let data={};try{data=await response.json()}catch(e){}
  if(!response.ok||!data.ok)msg.textContent=data.error||('Command failed ('+response.status+').');
  else if(action!=='POINTER_MOVE')msg.textContent='TV connected • '+action.replaceAll('_',' ');
 }catch(e){msg.textContent='Cannot reach the TV. Check that J.A.R.V.I.S. is open and both devices share the same Wi-Fi.';}
}
const pad=document.getElementById('pad'),cross=document.getElementById('cross');
function locate(e){const b=pad.getBoundingClientRect();lastX=Math.max(0,Math.min(1,(e.clientX-b.left)/b.width));lastY=Math.max(0,Math.min(1,(e.clientY-b.top)/b.height));cross.style.left=(lastX*100)+'%';cross.style.top=(lastY*100)+'%';}
pad.addEventListener('pointerdown',e=>{e.preventDefault();pad.setPointerCapture(e.pointerId);pointerActive=true;locate(e);send(dragging?'POINTER_DOWN':'POINTER_TAP',lastX,lastY);});
pad.addEventListener('pointermove',e=>{if(pointerActive){locate(e);const now=Date.now();if(now-lastMove>65){lastMove=now;send('POINTER_MOVE',lastX,lastY);}}});
pad.addEventListener('pointerup',e=>{if(pointerActive&&dragging)send('POINTER_UP',lastX,lastY);pointerActive=false;});
pad.addEventListener('pointercancel',e=>{if(pointerActive&&dragging)send('POINTER_UP',lastX,lastY);pointerActive=false;});
function toggleDrag(){dragging=!dragging;document.getElementById('drag').textContent=dragging?'DRAG ENABLED • TAP TO STOP':'ENABLE DRAG';if(!dragging&&pointerActive)send('POINTER_UP',lastX,lastY);}
document.addEventListener('keydown',e=>{const map={ArrowUp:'UP',ArrowDown:'DOWN',ArrowLeft:'LEFT',ArrowRight:'RIGHT',Enter:'SELECT',Escape:'BACK'};if(map[e.key]){e.preventDefault();send(map[e.key]);}});
let gestureCamera=null,gestureStream=null,gestureActive=false,lastGestureAt=0,lastPalmX=null,lastPalmY=null,palmStartAt=0,lastShape=null;
const gestureStatus=document.getElementById('gestureStatus'),gestureVideo=document.getElementById('gestureVideo');
function gestureSay(s){gestureStatus.textContent=s;}
function gestureCooldown(){const now=Date.now();if(now-lastGestureAt<700)return false;lastGestureAt=now;return true;}
function gestureDistance(a,b){return Math.hypot(a.x-b.x,a.y-b.y);}
document.getElementById('startCamera').addEventListener('click',async()=>{
 try{
  if(!window.isSecureContext){gestureSay('SECURE HTTPS REQUIRED • Open the TV HTTPS remote address.');return;}
  if(typeof Hands==='undefined'||typeof Camera==='undefined'){gestureSay('HAND TRACKER NOT READY • Check internet and reload.');return;}
  gestureStream=await navigator.mediaDevices.getUserMedia({video:{facingMode:'user',width:{ideal:640},height:{ideal:480}},audio:false});
  gestureVideo.srcObject=gestureStream;gestureVideo.style.display='block';await gestureVideo.play();
  const hands=new Hands({locateFile:file=>'https://cdn.jsdelivr.net/npm/@mediapipe/hands/'+file});
  hands.setOptions({maxNumHands:2,modelComplexity:0,minDetectionConfidence:.65,minTrackingConfidence:.6});
  hands.onResults(results=>{
   const detected=results.multiHandLandmarks||[];
   if(!detected.length){lastPalmX=null;lastPalmY=null;lastShape=null;return;}
   const now=Date.now();
   const openHand=detected.find(hand=>[[8,6],[12,10],[16,14],[20,18]].filter(([tip,pip])=>hand[tip].y<hand[pip].y-.025).length>=4);
   const lm=openHand||detected[0],palm=lm[9],thumb=lm[4],index=lm[8];
   const fingers=[[8,6],[12,10],[16,14],[20,18]].map(([tip,pip])=>lm[tip].y<lm[pip].y-.025);
   const extended=fingers.filter(Boolean).length;
   const pinch=gestureDistance(thumb,index)<.055;
   const thumbUp=lm[4].y<lm[3].y-.055;
   const thumbDown=lm[4].y>lm[3].y+.055;
   const bothOpen=detected.length>=2&&detected.slice(0,2).every(hand=>[[8,6],[12,10],[16,14],[20,18]].filter(([tip,pip])=>hand[tip].y<hand[pip].y-.025).length>=4);
   let shape='OTHER';
   if(pinch)shape='PINCH';
   else if(extended===0&&thumbUp)shape='THUMBS_UP';
   else if(extended===0&&thumbDown)shape='THUMBS_DOWN';
   else if(extended===1&&fingers[0])shape='POINT';
   else if(extended===2&&fingers[0]&&fingers[1])shape='PEACE';
   else if(extended===3&&fingers[0]&&fingers[1]&&fingers[2])shape='THREE';
   else if(extended>=4)shape='OPEN';
   else if(extended===0)shape='FIST';
   if(bothOpen)shape='TWO_PALMS';
   if(shape==='OPEN'&&!gestureActive){gestureActive=true;lastShape='OPEN';gestureSay('OPEN PALM • GESTURES ACTIVE');lastPalmX=null;lastPalmY=null;return;}
   if(!gestureActive)return;
   if(shape!==lastShape){
    const actions={PINCH:['SELECT','PINCH • SELECT'],THUMBS_UP:['HOME','THUMBS UP • HOME'],THUMBS_DOWN:['SETTINGS','THUMBS DOWN • SETTINGS'],POINT:['STUDY','ONE FINGER • STUDY'],PEACE:['WEBVERSE','V SIGN • WEBVERSE'],THREE:['GAMES','THREE FINGERS • GAMES'],TWO_PALMS:['HOME','TWO OPEN PALMS • HOME']};
    if(actions[shape]){
     if(gestureCooldown()){lastShape=shape;send(actions[shape][0]);gestureSay(actions[shape][1]);lastPalmX=null;lastPalmY=null;return;}
    }else if(shape==='FIST'){
     if(gestureCooldown()){lastShape=shape;send('BACK');gestureActive=false;gestureSay('FIST • BACK • SHOW OPEN PALM TO RESUME');lastPalmX=null;lastPalmY=null;return;}
    }else lastShape=shape;
   }
   if(shape==='OPEN'||shape==='OTHER'||shape==='FIST') {
    if(lastPalmX===null){lastPalmX=palm.x;lastPalmY=palm.y;palmStartAt=now;}
    else if(now-palmStartAt>260){
     const dx=palm.x-lastPalmX,dy=palm.y-lastPalmY;
     if(Math.abs(dx)>.16||Math.abs(dy)>.16){
      if(gestureCooldown()){const action=Math.abs(dx)>Math.abs(dy)?(dx<0?'RIGHT':'LEFT'):(dy<0?'DOWN':'UP');send(action);gestureSay('SWIPE • '+action);}
      lastPalmX=null;lastPalmY=null;return;
     }
     if(now-palmStartAt>900){lastPalmX=palm.x;lastPalmY=palm.y;palmStartAt=now;}
    }
   } else {lastPalmX=null;lastPalmY=null;}
  });
  gestureCamera=new Camera(gestureVideo,{onFrame:async()=>{await hands.send({image:gestureVideo});},width:640,height:480});
  await gestureCamera.start();
  document.getElementById('startCamera').disabled=true;document.getElementById('stopCamera').disabled=false;
  gestureSay('CAMERA LIVE • HAND TRACKING ON THIS TABLET');
 }catch(e){gestureSay('CAMERA FAILED • Allow camera permission and check browser support.');}
});
document.getElementById('stopCamera').addEventListener('click',()=>{
 try{gestureCamera&&gestureCamera.stop();}catch(e){}
 if(gestureStream)gestureStream.getTracks().forEach(t=>t.stop());
 gestureStream=null;gestureCamera=null;gestureActive=false;gestureVideo.srcObject=null;gestureVideo.style.display='none';
 document.getElementById('startCamera').disabled=false;document.getElementById('stopCamera').disabled=true;gestureSay('CAMERA OFF');
});
</script></body></html>"""
        return reply(200, body, "text/html")
    }


    private fun createSecureServerSocket(): SSLServerSocket {
        val generator = KeyPairGenerator.getInstance("RSA")
        generator.initialize(2048, SecureRandom())
        val pair = generator.generateKeyPair()
        val address = ip()
        val subject = X500Name("CN=$address, O=JARVIS MAX Local Remote")
        val now = System.currentTimeMillis()
        val builder = JcaX509v3CertificateBuilder(
            subject, BigInteger(64, SecureRandom()), Date(now - 60_000L),
            Date(now + 365L * 24 * 60 * 60 * 1000), subject, pair.public
        )
        builder.addExtension(Extension.subjectAlternativeName, false,
            GeneralNames(GeneralName(GeneralName.iPAddress, address)))
        val signer = JcaContentSignerBuilder("SHA256withRSA").build(pair.private)
        val certificate: X509Certificate = JcaX509CertificateConverter().getCertificate(builder.build(signer))
        certificate.checkValidity(Date())
        certificate.verify(pair.public)
        val store = KeyStore.getInstance("PKCS12")
        store.load(null, null)
        val password = "jarvis-local-${pair.public.hashCode()}".toCharArray()
        store.setKeyEntry("jarvis-remote", pair.private, password, arrayOf(certificate))
        val managers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
        managers.init(store, password)
        val ssl = SSLContext.getInstance("TLS")
        ssl.init(managers.keyManagers, null, SecureRandom())
        val server = ssl.serverSocketFactory.createServerSocket() as SSLServerSocket
        server.enabledProtocols = server.supportedProtocols.filter { it == "TLSv1.2" || it == "TLSv1.3" }.toTypedArray()
        return server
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
