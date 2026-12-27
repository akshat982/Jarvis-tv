package com.jarvis.max

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import android.text.*
import org.json.JSONArray

private data class Entry(val name:String,val url:String,val category:String,val pricing:String,val description:String)

class MainActivity:Activity(){
 private val bg=Color.rgb(4,9,18); private val cyan=Color.rgb(64,222,255); private val muted=Color.rgb(151,174,197); private val card=Color.rgb(16,30,48)
 private lateinit var content:LinearLayout
 private var activeSection="HOME"
 private val navControls=linkedMapOf<String,TextView>()
 private var server:RemoteServer?=null; private var code=""
 private val entries by lazy{loadEntries()}
 private val subjects=listOf("All Subjects","Mathematics","Science","English","Social Studies","Computer Science","Geography","Books & Reading","Design & Making")
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.statusBarColor=bg;window.navigationBarColor=bg;shell();home()}
 override fun onDestroy(){server?.stopServer();server=null;super.onDestroy()}
 private fun box(c:Int=card)=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(c,Color.rgb(maxOf(0,Color.red(c)-4),maxOf(0,Color.green(c)-5),maxOf(0,Color.blue(c)-7)))).apply{cornerRadius=18f;setStroke(1,Color.argb(34,100,210,240))}
 private fun label(s:String,n:Float=14f,c:Int=Color.WHITE,b:Boolean=false)=TextView(this).apply{text=s;textSize=n;setTextColor(c);if(b)typeface=Typeface.DEFAULT_BOLD;setPadding(0,3,0,3);includeFontPadding=true}
 private fun button(s:String,selected:Boolean=false,fn:()->Unit)=TextView(this).apply{text=s;textSize=13f;gravity=Gravity.CENTER_VERTICAL;setPadding(14,0,10,0);setTextColor(if(selected)Color.WHITE else muted);background=box(if(selected)Color.rgb(12,76,101) else Color.rgb(14,27,44));isFocusable=true;isClickable=true;minHeight=48;setElevation(1.5f);setOnClickListener{fn()};setOnFocusChangeListener{v,f->v.background=box(if(f)Color.rgb(18,94,121) else if(selected)Color.rgb(12,76,101) else Color.rgb(14,27,44));v.setElevation(if(f)5f else 1.5f)}}
 private fun shell(){
  navControls.clear()
  val root=LinearLayout(this).apply{orientation=1;setPadding(26,18,26,18);setBackgroundColor(bg)}
  val top=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(3,0,3,14)}
  val orb=TextView(this).apply{text="◉";textSize=31f;setTextColor(cyan);gravity=Gravity.CENTER;background=box(Color.rgb(9,49,68));setPadding(11,5,11,5)}
  top.addView(orb,LinearLayout.LayoutParams(55,55).apply{rightMargin=14})
  val brand=LinearLayout(this).apply{orientation=1}
  brand.addView(label("J.A.R.V.I.S.  /  MAX",25f,cyan,true))
  brand.addView(label("PERSONAL COMMAND ENVIRONMENT     •     TELEVISION EDITION",10f,muted,true))
  top.addView(brand,LinearLayout.LayoutParams(0,-2,1f))
  val status=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(12,8,14,8);background=box(Color.rgb(10,42,39))}
  status.addView(label("●",10f,Color.rgb(93,232,175),true))
  status.addView(label("  LOCAL SYSTEM",10f,Color.rgb(171,232,210),true))
  top.addView(status)
  root.addView(top,LinearLayout.LayoutParams(-1,-2))
  val rule=android.view.View(this).apply{setBackgroundColor(Color.rgb(24,61,82))}
  root.addView(rule,LinearLayout.LayoutParams(-1,1).apply{bottomMargin=15})
  val body=LinearLayout(this).apply{orientation=0}
  val navPanel=LinearLayout(this).apply{orientation=1;setPadding(0,4,15,0)}
  navPanel.addView(label("COMMAND DECK",10f,cyan,true),LinearLayout.LayoutParams(-1,30).apply{bottomMargin=8})
  val names=listOf("⌂   OVERVIEW","▤   STUDY CENTRE","◈   GAMES LIBRARY","◎   WEBVERSE","⌘   TABLET REMOTE","◉   VOICE","▦   COMMAND CENTRE","⚙   SETTINGS")
  val keys=listOf("HOME","STUDY","GAMES","WEBVERSE","REMOTE","VOICE","COMMAND","SETTINGS")
  keys.forEachIndexed{i,k->
   val item=button(names[i],k==activeSection){open(k)}
   navControls[k]=item
   navPanel.addView(item,LinearLayout.LayoutParams(205,53).apply{bottomMargin=7})
  }
  navPanel.addView(android.view.View(this).apply{setBackgroundColor(Color.rgb(24,61,82))},LinearLayout.LayoutParams(-1,1).apply{topMargin=12;bottomMargin=10})
  navPanel.addView(label("BUILD  •  PHASE 9",9f,muted,true))
  body.addView(navPanel,LinearLayout.LayoutParams(220,-1))
  content=LinearLayout(this).apply{orientation=1;setPadding(22,20,22,18);background=box(Color.rgb(10,20,34))}
  body.addView(content,LinearLayout.LayoutParams(0,-1,1f))
  root.addView(body,LinearLayout.LayoutParams(-1,0,1f))
  val footer=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(4,11,4,0)}
  footer.addView(label("J.A.R.V.I.S. MAX",9f,muted,true),LinearLayout.LayoutParams(0,-2,1f))
  footer.addView(label("TV-FIRST  •  LOCAL-FIRST  •  TEST BUILD",9f,Color.rgb(88,141,164),true))
  root.addView(footer)
  setContentView(root)
 } private fun open(s:String){val target=if(s=="BACK")"HOME" else s;activeSection=target;navControls.forEach{(key,view)->view.background=box(if(key==activeSection)Color.rgb(12,76,101) else Color.rgb(14,27,44))};when(target){"HOME"->home();"STUDY"->study("All Subjects");"GAMES"->games();"WEBVERSE"->webverse();"REMOTE"->remote();"VOICE"->voice();"COMMAND"->command();"SETTINGS"->settings()}}
 private fun clear(t:String,sub:String){content.removeAllViews();content.addView(label(t,23f,Color.WHITE,true));content.addView(label(sub,12f,muted),LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=15})}
 private fun section(s:String){content.addView(label(s.uppercase(),11f,cyan,true),LinearLayout.LayoutParams(-1,-2).apply{topMargin=10;bottomMargin=8})}
 private fun card(t:String,d:String,tag:String=""){val v=LinearLayout(this).apply{orientation=1;setPadding(14,11,14,11);background=box()};val row=LinearLayout(this).apply{orientation=0};row.addView(label(t,16f,cyan,true),LinearLayout.LayoutParams(0,-2,1f));if(tag.isNotEmpty())row.addView(label(tag.uppercase(),9f,Color.rgb(116,226,181),true));v.addView(row);v.addView(label(d,12f,muted));content.addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=8})}
 private fun scrollList(parent:LinearLayout):LinearLayout{val l=LinearLayout(this).apply{orientation=1};val sc=ScrollView(this);sc.addView(l);parent.addView(sc,LinearLayout.LayoutParams(-1,0,1f));return l}
 private fun home(){
  clear("COMMAND OVERVIEW","A focused launch point for learning, discovery and entertainment.")
  val hero=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(24,22,24,22);background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(Color.rgb(7,56,78),Color.rgb(10,28,49))).apply{cornerRadius=22f;setStroke(1,Color.rgb(36,118,147))}}
  val left=LinearLayout(this).apply{orientation=1}
  left.addView(label("INTELLIGENCE. AT YOUR COMMAND.",22f,Color.WHITE,true))
  left.addView(label("One destination for your games, learning and connected experience.",13f,Color.rgb(185,220,235)))
  left.addView(label("J.A.R.V.I.S. MAX   /   PHASE 9",10f,cyan,true))
  hero.addView(left,LinearLayout.LayoutParams(0,-2,1f))
  hero.addView(label("◉",48f,cyan,true))
  content.addView(hero,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=16})
  section("QUICK LAUNCH")
  val grid=GridLayout(this).apply{columnCount=2}
  listOf("STUDY CENTRE" to "STUDY","GAMES LIBRARY" to "GAMES","WEBVERSE DIRECTORY" to "WEBVERSE","TABLET REMOTE" to "REMOTE").forEachIndexed{index,p->
   val tile=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER_VERTICAL;setPadding(17,10,13,10);background=box(Color.rgb(16,37,56));isFocusable=true;isClickable=true;setOnClickListener{open(p.second)};setOnFocusChangeListener{v,f->v.background=box(if(f)Color.rgb(17,75,100) else Color.rgb(16,37,56));v.setElevation(if(f)5f else 1f)}}
    addView(label(listOf("01","02","03","04")[index],10f,cyan,true))
    addView(label(p.first,15f,Color.WHITE,true))
    addView(label("OPEN MODULE   ↗",9f,muted,true))
   }
   grid.addView(tile,GridLayout.LayoutParams().apply{width=0;height=94;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(0,0,12,12)})
  }
  content.addView(grid)
  section("SYSTEM SNAPSHOT")
  val stats=GridLayout(this).apply{columnCount=3}
  fun metric(value:String,caption:String):LinearLayout=LinearLayout(this).apply{orientation=1;setPadding(14,11,10,11);background=box(Color.rgb(15,29,46));addView(label(value,20f,cyan,true));addView(label(caption,10f,muted,true))}
  stats.addView(metric(entries.size.toString(),"DIRECTORY ITEMS"),GridLayout.LayoutParams().apply{width=0;height=-2;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(0,0,9,0)})
  stats.addView(metric(entries.count{it.category in listOf("Games","Puzzle & Logic","Board & Strategy","Geography & Trivia","Word & Quiz","Casual & Arcade","Learning Games","Game Platforms")}.toString(),"GAME LISTINGS"),GridLayout.LayoutParams().apply{width=0;height=-2;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(0,0,9,0)})
  stats.addView(metric(if(server!=null)"ONLINE" else "READY","TABLET LINK"),GridLayout.LayoutParams().apply{width=0;height=-2;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f)})
  content.addView(stats)
  section("TRANSPARENT FEATURE STATUS")
  card("Games & Web Directory","Curated third-party web resources. Individual sites may contain ads, paid features or age restrictions.","CATALOGUE")
  card("Tablet remote","Local Wi-Fi navigation of J.A.R.V.I.S. sections. It is not a full Sony TV remote.","LOCAL LINK")
  card("AI and hand gestures","Not implemented in this build. No hidden camera or microphone monitoring is active.","NOT ENABLED")
 } private fun searchField(h:String)=EditText(this).apply{hint=h;setSingleLine(true);setTextColor(Color.WHITE);setHintTextColor(muted);setPadding(14,0,14,0);background=box(Color.rgb(25,39,56))}
 private fun study(group:String){
  clear("STUDY CENTRE","Choose a clearly labelled subject and explore its learning resources.")
  val search=searchField("Search subject, topic or resource");content.addView(search,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=10})
  val body=LinearLayout(this).apply{orientation=0};content.addView(body,LinearLayout.LayoutParams(-1,0,1f))
  val sideItems=LinearLayout(this).apply{orientation=1};subjects.forEach{g->sideItems.addView(button(g,g==group){study(g)},LinearLayout.LayoutParams(170,48).apply{bottomMargin=6})}
  val sideScroll=ScrollView(this);sideScroll.addView(sideItems);body.addView(sideScroll,LinearLayout.LayoutParams(182,-1))
  val results=scrollList(body)
  val categoryMap=mapOf("Mathematics" to listOf("Maths"),"Science" to listOf("Science"),"English" to listOf("English"),"Social Studies" to listOf("History","Civics","Social Studies"),"Computer Science" to listOf("Coding"),"Geography" to listOf("Geography"),"Books & Reading" to listOf("Books"),"Design & Making" to listOf("Design"))
  fun render(q:String){results.removeAllViews();val found=entries.filter{it.category !in listOf("Games","Puzzle & Logic","Board & Strategy","Geography & Trivia","Word & Quiz","Casual & Arcade","Learning Games","Game Platforms")&&(group=="All Subjects"||it.category in (categoryMap[group]?: emptyList()))&&(it.name.contains(q,true)||it.description.contains(q,true)||it.category.contains(q,true))};results.addView(label(group+"  •  "+found.size+" RESOURCES",12f,cyan,true));if(found.isEmpty())results.addView(label("No resources found yet. Try another subject or search.",14f,muted));found.forEach{entryCard(results,it)}}
  search.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){render(s.toString())};override fun afterTextChanged(e:Editable?){}});render("")
 }
 private fun games(){
  clear("GAMES LIBRARY","A larger catalogue of browser games, brain challenges, quizzes and board games. Each listing opens its own website.")
  val search=searchField("Search titles, genres or game platforms")
  content.addView(search,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=10})
  val body=LinearLayout(this).apply{orientation=0}
  content.addView(body,LinearLayout.LayoutParams(-1,0,1f))
  val categories=listOf("All Games","Puzzle & Logic","Board & Strategy","Geography & Trivia","Word & Quiz","Casual & Arcade","Learning Games","Game Platforms","Classic Games")
  var selected="All Games"
  var renderGames:(String)->Unit = {}
  val side=LinearLayout(this).apply{orientation=1}
  side.addView(label("EXPLORE BY TYPE",10f,cyan,true),LinearLayout.LayoutParams(-1,30))
  categories.forEach{c->side.addView(button(c,c==selected){selected=c;renderGames(search.text.toString())},LinearLayout.LayoutParams(176,47).apply{bottomMargin=5})}
  val sideScroll=ScrollView(this);sideScroll.addView(side)
  body.addView(sideScroll,LinearLayout.LayoutParams(185,-1))
  val results=scrollList(body)
  fun matches(e:Entry):Boolean{
   if(selected=="All Games")return true
   val legacy=(e.name+" "+e.description).lowercase()
   return when(selected){
    "Classic Games"->listOf("chess","sudoku","minesweeper","2048","tetris","solitaire","checkers","mahjong","crossword").any{legacy.contains(it)}
    else->e.category.equals(selected,true)||(e.category=="Games"&&when(selected){
     "Puzzle & Logic"->listOf("puzzle","sudoku","minesweeper","nonogram","jigsaw","2048","logic","kakuro").any{legacy.contains(it)}
     "Board & Strategy"->listOf("chess","strategy","board","checkers","othello","reversi").any{legacy.contains(it)}
     "Geography & Trivia"->listOf("geography","map","worldle","globle","seterra","trivia","quiz","flagle").any{legacy.contains(it)}
     "Word & Quiz"->listOf("word","quiz","crossword","spelling","nerdle","mathler").any{legacy.contains(it)}
     "Casual & Arcade"->listOf("casual","arcade","gamepix","miniclip","2048","alchemy","tetris","dino").any{legacy.contains(it)}
     "Learning Games"->listOf("learning","math","educational","arcademics","coolmath","toy theater","abcya").any{legacy.contains(it)}
     "Game Platforms"->listOf("platform","itch.io","crazygames","poki","armor games","kongregate","y8","kizi","friv").any{legacy.contains(it)}
     else->false
    })}
  }
  renderGames = { q ->
   results.removeAllViews()
   val found=entries.filter{(it.category=="Games"||it.category in categories.drop(1))&&matches(it)&&(it.name.contains(q,true)||it.description.contains(q,true)||it.category.contains(q,true))}
   results.addView(label(found.size.toString()+" LISTINGS  •  "+selected.uppercase(),11f,cyan,true))
   results.addView(label("Curated web destinations, not installed native games. Availability, ads and age ratings belong to each destination.",10f,muted))
   if(found.isEmpty())results.addView(label("No matching listings. Try another category or search term.",14f,muted))
   found.forEach{entryCard(results,it)}
  }
  search.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){renderGames(s.toString())};override fun afterTextChanged(e:Editable?){}})
  renderGames("")
 }
 private fun webverse(){
  clear("WEBVERSE DIRECTORY","A searchable library of learning, creative and entertainment websites.")
  val search=searchField("Search by website, category or purpose")
  content.addView(search,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=10})
  val body=LinearLayout(this).apply{orientation=0}
  content.addView(body,LinearLayout.LayoutParams(-1,0,1f))
  val categories=listOf("All Categories","Study","Science","Maths","English","Books","Coding","Design","Geography","History","Social Studies","Games","Puzzle & Logic","Board & Strategy","Geography & Trivia","Word & Quiz","Casual & Arcade","Learning Games","Game Platforms")
  var selected="All Categories"
  var renderDirectory:(String)->Unit = {}
  val side=LinearLayout(this).apply{orientation=1}
  side.addView(label("CATEGORIES",10f,cyan,true),LinearLayout.LayoutParams(-1,30))
  categories.forEach{c->side.addView(button(c,c==selected){selected=c;renderDirectory(search.text.toString())},LinearLayout.LayoutParams(166,46).apply{bottomMargin=5})}
  val sideScroll=ScrollView(this);sideScroll.addView(side)
  body.addView(sideScroll,LinearLayout.LayoutParams(176,-1))
  val results=scrollList(body)
  renderDirectory = { q ->
   results.removeAllViews()
   val found=entries.filter{(selected=="All Categories"||it.category.equals(selected,true))&&(it.name.contains(q,true)||it.category.contains(q,true)||it.description.contains(q,true))}
   results.addView(label(found.size.toString()+" VERIFIED-LISTING CANDIDATES  •  "+selected.uppercase(),11f,cyan,true))
   if(found.isEmpty())results.addView(label("No matching websites. Choose another category or search term.",14f,muted))
   found.forEach{entryCard(results,it)}
  }
  search.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){renderDirectory(s.toString())};override fun afterTextChanged(e:Editable?){}})
  renderDirectory("")
 }
 private fun entryCard(parent:LinearLayout,e:Entry){
  val v=LinearLayout(this).apply{orientation=1;setPadding(15,13,15,13);background=box(Color.rgb(15,30,48))}
  val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL};row.addView(label(e.name,16f,cyan,true),LinearLayout.LayoutParams(0,-2,1f));row.addView(label(e.pricing.uppercase(),9f,Color.rgb(140,226,190),true));v.addView(row);v.addView(label(e.category+"  •  "+e.description,12f,muted))
  v.addView(button("OPEN WEBSITE  ↗"){try{val uri=Uri.parse(e.url);if(uri.scheme !in listOf("https","http")||uri.host.isNullOrBlank())throw IllegalArgumentException("Invalid website address");startActivity(Intent(Intent.ACTION_VIEW,uri))}catch(_:Exception){Toast.makeText(this,"Could not open this website. Check the address or browser.",Toast.LENGTH_LONG).show()}},LinearLayout.LayoutParams(190,42).apply{topMargin=9})
  parent.addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=9})
 }
 private fun remote(){
  clear("REALME PAD REMOTE","Pair your tablet and use it as a wireless J.A.R.V.I.S. section controller.")
  if(server==null){code=java.security.SecureRandom().nextInt(900000).plus(100000).toString();server=RemoteServer(code){a->runOnUiThread{open(a)}};if(server?.start()!=true){server=null;card("REMOTE UNAVAILABLE","The local server could not start. Check that Wi-Fi is enabled and retry.","ERROR");content.addView(button("RETRY CONNECTION"){remote()});return}}
  val address="http://"+RemoteServer.ip()+":8765/"
  card("1  •  OPEN THIS ADDRESS",address,"LOCAL WI-FI")
  card("2  •  PAIRING CODE",code,"PRIVATE CODE")
  card("3  •  CONNECT","Connect your Realme Pad to the same home Wi-Fi. Open the address in Chrome and enter the six-digit code.","PAIRING")
  card("AVAILABLE CONTROLS","Open Overview, Study Centre, Games Library, Webverse, Voice, Command Centre and Settings from the tablet.","APP NAVIGATION")
  card("SECURITY & LIMITS","This local HTTP test remote accepts only fixed J.A.R.V.I.S. section commands. Use trusted home Wi-Fi only. Do not share the pairing code or expose port 8765 to the internet. It does not control TV volume, channels or other Sony system features.","IMPORTANT")
  content.addView(button("REVOKE CODE & STOP REMOTE"){server?.stopServer();server=null;code="";remote()})
 }
 private fun voice(){clear("VOICE INTERFACE","Push-to-talk navigation. Speech service availability depends on the TV.");card("SUPPORTED COMMANDS","Try saying: home, study, games, webverse, remote or settings.");content.addView(button("◉   START LISTENING"){try{val i=Intent("android.speech.action.RECOGNIZE_SPEECH").putExtra("android.speech.extra.LANGUAGE_MODEL","free_form").putExtra("android.speech.extra.PROMPT","Say a JARVIS section command");startActivityForResult(i,41)}catch(_:Exception){Toast.makeText(this,"Speech recognition unavailable",Toast.LENGTH_LONG).show()}})}
 @Deprecated("Legacy result API retained for broad Android compatibility.")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==41&&resultCode==RESULT_OK){val s=data?.getStringArrayListExtra("android.speech.extra.RESULTS")?.firstOrNull()?.lowercase().orEmpty();val target=when{"study" in s->"STUDY";"game" in s->"GAMES";"web" in s->"WEBVERSE";"remote" in s->"REMOTE";"setting" in s->"SETTINGS";"home" in s->"HOME";else->""};if(target.isNotEmpty())open(target)else Toast.makeText(this,"Command not recognized: "+s,Toast.LENGTH_LONG).show()}}
 private fun command(){clear("COMMAND CENTRE","Local application diagnostics and connection status.");card("Application version","2.0.0 • redesign candidate","BUILD");card("Directory size",entries.size.toString()+" starter entries bundled","LOCAL");card("Tablet remote",if(server!=null)"Running on port 8765" else "Stopped","NETWORK");card("Feature status","AI provider, gesture recognition and full TV-wide controls are not implemented.","INFO")}
 private fun settings(){clear("SYSTEM SETTINGS","Application preferences and privacy information.");card("Interface","Dark command theme with cyan accents and TV focus navigation.");card("AI provider","Not configured. No API key is embedded.");card("Privacy","No analytics, always-on microphone recording or camera streaming is included.");content.addView(button("STOP TABLET REMOTE"){server?.stopServer();server=null;settings()})}
 private fun loadEntries():List<Entry> = try{val a=JSONArray(assets.open("catalog.json").bufferedReader().use{it.readText()});(0 until a.length()).mapNotNull{index->try{val o=a.getJSONObject(index);val name=o.getString("name").trim();val url=o.getString("url").trim();if(name.isBlank()||!url.startsWith("https://"))null else Entry(name,url,o.optString("category","Other"),o.optString("pricing","Check site"),o.optString("description",""))}catch(_:Exception){null}}.distinctBy{it.url.lowercase()}}catch(_:Exception){emptyList()}
}
