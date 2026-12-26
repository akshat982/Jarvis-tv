package com.jarvis.tv

import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URL

private val BG = Color(0xFF070D18)
private val PANEL = Color(0xFF102033)
private val CYAN = Color(0xFF42D9F5)
private val MUTED = Color(0xFF9DB2C8)

data class Site(val category:String, val title:String, val url:String, val description:String, val tags:String)

class MainActivity : ComponentActivity() {
    private val remote = RemoteServer()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        remote.start()
        setContent { JarvisApp(remote) }
    }
    override fun onDestroy() {
        remote.stop()
        super.onDestroy()
    }
}

private fun localIp(): String {
    return try {
        NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>().firstOrNull { !it.isLoopbackAddress }?.hostAddress ?: "Find TV IP in network settings"
    } catch (_: Exception) { "Find TV IP in network settings" }
}

@Composable
fun JarvisApp(remote: RemoteServer) {
    var page by remember { mutableStateOf("HOME") }
    var status by remember { mutableStateOf("J.A.R.V.I.S. is ready.") }
    var query by remember { mutableStateOf("") }
    var sites by remember { mutableStateOf<List<Site>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var catalogueLoaded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ip = remember { localIp() }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            status = "You said: $spoken"
            val s = spoken.lowercase()
            page = when { "study" in s -> "STUDY"; "game" in s -> "GAMES"; "webverse" in s || "website" in s -> "WEBVERSE"; else -> page }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val cmd = remote.commands.poll()
            if (cmd != null) {
                page = when(cmd) {
                    "HOME" -> "HOME"; "STUDY" -> "STUDY"; "GAMES" -> "GAMES"; "WEBVERSE" -> "WEBVERSE"
                    "VOICE" -> { status = "Use the TV remote microphone if available."; page }
                    else -> page
                }
            }
            delay(180)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(background = BG, surface = PANEL, primary = CYAN)) {
        Row(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(BG, Color(0xFF0C2033), BG))).padding(24.dp)) {
            Column(Modifier.width(205.dp).fillMaxHeight()) {
                Text("J.A.R.V.I.S.", color=CYAN, fontSize=25.sp, fontWeight=FontWeight.Black)
                Text("TV COMMAND CENTER", color=MUTED, fontSize=10.sp, letterSpacing=2.sp)
                Spacer(Modifier.height(24.dp))
                listOf("HOME","STUDY","GAMES","WEBVERSE","REMOTE").forEach { item ->
                    val active = page == item
                    Button(onClick={ page=item }, modifier=Modifier.fillMaxWidth().padding(vertical=3.dp),
                        colors=ButtonDefaults.buttonColors(containerColor=if(active) Color(0xFF17435A) else PANEL)) {
                        Text(item, color=if(active) CYAN else Color.White)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("LOCAL CONTROL", color=CYAN, fontSize=11.sp, fontWeight=FontWeight.Bold)
                Text("No cloud account needed", color=MUTED, fontSize=10.sp)
            }
            Spacer(Modifier.width(22.dp))
            Column(Modifier.fillMaxSize()) {
                Text(when(page){"HOME"->"YOUR TV. YOUR COMMAND."; "STUDY"->"STUDY ZONE";"GAMES"->"GAMES ZONE";"WEBVERSE"->"WEBVERSE DISCOVERY";else->"TABLET REMOTE"},
                    color=Color.White,fontSize=28.sp,fontWeight=FontWeight.Bold)
                Text(status,color=MUTED,fontSize=13.sp)
                Spacer(Modifier.height(14.dp))
                when(page) {
                    "HOME" -> {
                        Feature("STUDY ZONE","Learning links, reference libraries and revision resources.") { page="STUDY" }
                        Feature("GAMES ZONE","Family-friendly browser game portals and brain-game links.") { page="GAMES" }
                        Feature("WEBVERSE","Search a large catalogue of learning and creative resources.") { page="WEBVERSE" }
                        Feature("TABLET REMOTE","Open http://$ip:8765 on your tablet while both devices share Wi-Fi.") { page="REMOTE" }
                    }
                    "REMOTE" -> {
                        Text("On your tablet, open:", color=CYAN, fontSize=18.sp)
                        Text("http://$ip:8765", color=Color.White, fontSize=23.sp, fontWeight=FontWeight.Bold)
                        Text("Keep this TV app open and connect both devices to the same Wi-Fi. The remote controls J.A.R.V.I.S. sections and navigation, not the TV's entire operating system.", color=MUTED)
                        Button(onClick={status="Remote server is listening on port 8765."}) { Text("CHECK REMOTE STATUS") }
                    }
                    "STUDY" -> {
                        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            items(studyResources) { (name,url,desc) -> ResourceCard(name,desc,url) }
                        }
                    }
                    "GAMES" -> {
                        Text("Curated family-friendly game portals and brain games. Individual sites have their own rules and may show ads.", color=MUTED)
                        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            items(gameResources) { (name,url,desc) -> ResourceCard(name,desc,url) }
                        }
                    }
                    "WEBVERSE" -> {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            BasicTextField(value=query,onValueChange={query=it},modifier=Modifier.weight(1f).background(Color(0xFF172B40),RoundedCornerShape(12.dp)).padding(14.dp),singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(color=Color.White,fontSize=16.sp),decorationBox={inner->if(query.isEmpty())Text("Search websites, subjects, tools…",color=MUTED);inner()})
                            Spacer(Modifier.width(8.dp))
                            Button(onClick={
                                scope.launch {
                                    loading=true
                                    status="Loading the public resource catalogue…"
                                    try {
                                        val loaded=withContext(Dispatchers.IO) {
                                            val raw=URL("https://raw.githubusercontent.com/sazardev/awesome-free-resources/main/all.js").readText()
                                            val start=raw.indexOf('['); val end=raw.lastIndexOf(']')
                                            require(start>=0 && end>start)
                                            val arr=JSONArray(raw.substring(start,end+1))
                                            (0 until arr.length()).mapNotNull { i ->
                                                val o=arr.optJSONObject(i) ?: return@mapNotNull null
                                                Site(o.optString("c"),o.optString("t"),o.optString("u"),o.optString("d"),o.optJSONArray("g")?.let { a -> (0 until a.length()).joinToString(" ") { a.optString(it) } } ?: "")
                                            }.distinctBy { it.url.lowercase() }
                                        }
                                        sites=loaded; catalogueLoaded=true
                                        status="Loaded ${loaded.size} unique resource links. Free tiers and access conditions vary by site."
                                    } catch(e:Exception) { status="Could not load catalogue. Check internet and try again." }
                                    loading=false
                                }
                            },enabled=!loading) { Text(if(loading)"LOADING…" else if(catalogueLoaded)"REFRESH" else "LOAD LIBRARY") }
                        }
                        Text(if(catalogueLoaded) "${sites.size} unique resources loaded" else "Tap LOAD LIBRARY to fetch the public 3,500+ resource collection. Internet is required for the first load.",color=CYAN,fontSize=12.sp)
                        val filtered=sites.filter { listOf(it.title,it.category,it.description,it.tags,it.url).any { s -> s.contains(query,true) } }.take(300)
                        LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                            items(filtered) { site -> ResourceCard(site.title,"${site.category} • ${site.description}",site.url) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Feature(title:String, desc:String, action:()->Unit) {
    Surface(onClick=action,color=PANEL,shape=RoundedCornerShape(16.dp),border=BorderStroke(1.dp,Color(0xFF24506A)),modifier=Modifier.fillMaxWidth().padding(vertical=6.dp)) {
        Column(Modifier.padding(17.dp)) { Text(title,color=CYAN,fontWeight=FontWeight.Bold,fontSize=17.sp); Text(desc,color=MUTED,fontSize=13.sp) }
    }
}
@Composable
private fun ResourceCard(title:String,desc:String,url:String) {
    Surface(color=PANEL,shape=RoundedCornerShape(12.dp),border=BorderStroke(1.dp,Color(0xFF263D55)),modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(title,color=Color.White,fontWeight=FontWeight.Bold,fontSize=15.sp)
            Text(desc,color=MUTED,fontSize=11.sp)
            TextButton(onClick={ /* URL is displayed for use with the TV browser; opening external activities is a later integration. */ }) { Text(url,color=CYAN,fontSize=10.sp) }
        }
    }
}

private val studyResources = listOf(
    Triple("Khan Academy","https://www.khanacademy.org/","Free lessons and practice across school subjects."),
    Triple("CK-12","https://www.ck12.org/","Free STEM lessons, simulations and practice."),
    Triple("PhET Interactive Simulations","https://phet.colorado.edu/","Interactive science and mathematics simulations."),
    Triple("NASA STEM","https://www.nasa.gov/learning-resources/","Space and science learning resources."),
    Triple("National Geographic Education","https://education.nationalgeographic.org/","Geography, science and world knowledge."),
    Triple("BBC Bitesize","https://www.bbc.co.uk/bitesize","School-level learning and revision resources."),
    Triple("Wolfram MathWorld","https://mathworld.wolfram.com/","Mathematics reference and explanations."),
    Triple("Desmos","https://www.desmos.com/","Graphing calculator and classroom activities."),
    Triple("GeoGebra","https://www.geogebra.org/","Interactive mathematics tools."),
    Triple("Project Gutenberg","https://www.gutenberg.org/","Free public-domain books."),
    Triple("OpenStax","https://openstax.org/","Free, openly licensed textbooks."),
    Triple("Tinkercad","https://www.tinkercad.com/","Beginner-friendly 3D design and circuits."),
    Triple("Scratch","https://scratch.mit.edu/","Create interactive stories, animations and games."),
    Triple("Code.org","https://code.org/","Beginner computer science activities."),
    Triple("Philosophy for Children","https://www.plato-philosophy.org/","Thinking and discussion resources.")
)
private val gameResources = listOf(
    Triple("itch.io — Free Games","https://itch.io/games/free","Independent games; check each game's age rating."),
    Triple("Poki","https://poki.com/","Browser games; advertising and availability vary."),
    Triple("CrazyGames","https://www.crazygames.com/","Browser games; check age suitability and site ads."),
    Triple("Chess.com Puzzles","https://www.chess.com/puzzles","Chess puzzles and practice."),
    Triple("Lichess","https://lichess.org/","Free chess play and training."),
    Triple("Coolmath Games","https://www.coolmathgames.com/","Logic, puzzle and learning games."),
    Triple("CodeCombat","https://codecombat.com/","Learn programming through game-like challenges."),
    Triple("CheckiO","https://checkio.org/","Programming puzzles and coding practice."),
    Triple("Wordwall","https://wordwall.net/","Educational quiz and classroom games."),
    Triple("Jigsaw Explorer","https://www.jigsawexplorer.com/","Online jigsaw puzzles."),
    Triple("Seterra","https://www.geoguessr.com/seterra","Geography quizzes and map practice."),
    Triple("NASA Eyes","https://eyes.nasa.gov/","Explore space missions and planets interactively."),
    Triple("National Geographic Kids","https://kids.nationalgeographic.com/","Games, quizzes and learning activities.")
)
