package com.jarvis.max

import java.net.ServerSocket
import java.net.Socket
import java.net.NetworkInterface
import java.net.Inet4Address
import java.net.URLDecoder
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean

/** Local-network test remote. Only fixed app-section commands are accepted. */
class RemoteServer(private val pairingCode:String, private val onCommand:(String)->Unit) {
    @Volatile private var socket:ServerSocket?=null
    private val running=AtomicBoolean(false)
    fun start():Boolean=try{
        socket=ServerSocket(8765,8,java.net.InetAddress.getByName("0.0.0.0"));running.set(true)
        Thread { while(running.get()){try{val client=socket?.accept()?:break;Thread{serve(client)}.start()}catch(_:Exception){if(!running.get())break}} }.start();true
    }catch(_:Exception){stopServer();false}
    private fun serve(client:Socket){client.use{c->try{c.soTimeout=4000;val r=BufferedReader(InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8));val first=r.readLine()?:return;while(true){val l=r.readLine()?:break;if(l.isEmpty())break};val path=first.split(" ").getOrNull(1)?:"/";val response=when{path=="/"->html();path.startsWith("/cmd?")->command(path);else->reply(404,"{\"ok\":false}","application/json")};c.getOutputStream().write(response.toByteArray(StandardCharsets.UTF_8));c.getOutputStream().flush()}catch(_:Exception){}}}
    private fun command(path:String):String{val params=path.substringAfter("?").split("&").mapNotNull{val p=it.split("=",limit=2);if(p.size==2)URLDecoder.decode(p[0],"UTF-8") to URLDecoder.decode(p[1],"UTF-8") else null}.toMap();if(params["code"]!=pairingCode)return reply(403,"{\"ok\":false,\"error\":\"Pairing code rejected\"}","application/json");val action=params["action"].orEmpty().uppercase();val allowed=setOf("HOME","STUDY","GAMES","WEBVERSE","REMOTE","VOICE","COMMAND","SETTINGS","BACK");if(action !in allowed)return reply(400,"{\"ok\":false,\"error\":\"Unsupported command\"}","application/json");onCommand(action);return reply(200,"{\"ok\":true}","application/json")}
    private fun reply(code:Int,body:String,type:String):String{val status=when(code){200->"200 OK";400->"400 Bad Request";403->"403 Forbidden";else->"404 Not Found"};return "HTTP/1.1 $status\r\nContent-Type: $type; charset=utf-8\r\nContent-Length: ${body.toByteArray().size}\r\nConnection: close\r\n\r\n$body"}
    private fun html():String{val body="""<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"><title>JARVIS Remote</title><style>body{background:#07101d;color:#eafaff;font-family:Arial;padding:22px}h2{color:#37d6ff}input,button{font-size:17px;border:0;border-radius:10px;padding:14px;margin:5px}input{width:90%;box-sizing:border-box;background:#172a40;color:white}button{background:#15516b;color:white;min-width:90px}.grid{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;max-width:430px}#msg{color:#8be9ff}</style></head><body><h2>J.A.R.V.I.S. MAX</h2><p>Tablet Remote</p><input id="code" inputmode="numeric" maxlength="6" placeholder="6-digit pairing code"><p id="msg">Enter the code shown on your TV.</p><div class="grid"><button onclick="send('HOME')">HOME</button><button onclick="send('STUDY')">STUDY</button><button onclick="send('GAMES')">GAMES</button><button onclick="send('WEBVERSE')">WEBVERSE</button><button onclick="send('REMOTE')">REMOTE</button><button onclick="send('VOICE')">VOICE</button><button onclick="send('COMMAND')">COMMAND</button><button onclick="send('SETTINGS')">SETTINGS</button><button onclick="send('BACK')">BACK</button></div><script>async function send(a){let c=document.getElementById('code').value,m=document.getElementById('msg');if(!/^\d{6}$/.test(c)){m.textContent='Enter the 6-digit code first.';return;}try{let r=await fetch('/cmd?code='+encodeURIComponent(c)+'&action='+a),j=await r.json();m.textContent=j.ok?'Sent: '+a:(j.error||'Command failed')}catch(e){m.textContent='Connection error. Check Wi-Fi and TV app.'}}</script></body></html>""";return reply(200,body,"text/html")}
    fun stopServer(){running.set(false);try{socket?.close()}catch(_:Exception){};socket=null}
    companion object{fun ip():String=try{NetworkInterface.getNetworkInterfaces().toList().flatMap{it.inetAddresses.toList()}.firstOrNull{it is Inet4Address&&!it.isLoopbackAddress}?.hostAddress?:"TV-IP-ADDRESS"}catch(_:Exception){"TV-IP-ADDRESS"}}
}
