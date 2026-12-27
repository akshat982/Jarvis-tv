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
 private val bg=Color.rgb(5,10,19); private val cyan=Color.rgb(55,218,255); private val muted=Color.rgb(153,174,194); private val card=Color.rgb(19,34,53)
 private lateinit var content:LinearLayout
 private var server:RemoteServer?=null; private var code=""
 private val entries by lazy{loadEntries()}
 private val subjects=listOf("All Subjects","Mathematics","Science","English","Social Studies","Computer Science","Geography","Books & Reading","Design & Making")
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.statusBarColor=bg;window.navigationBarColor=bg;shell();home()}
 override fun onDestroy(){server?.stopServer();super.onDestroy()}
 private fun box(c:Int=card)=GradientDrawable().apply{setColor(c);cornerRadius=18f}
 private fun label(s:String,n:Float=14f,c:Int=Color.WHITE,b:Boolean=false)=TextView(this).apply{text=s;textSize=n;setTextColor(c);if(b)typeface=Typeface.DEFAULT_BOLD;setPadding(0,3,0,3)}
 private fun button(s:String,selected:Boolean=false,fn:()->Unit)=TextView(this).apply{text=s;textSize=13f;gravity=Gravity.CENTER_VERTICAL;setPadding(14,0,10,0);setTextColor(if(selected)Color.WHITE else muted);background=box(if(selected)Color.rgb(15,91,119) else Color.rgb(17,31,48));isFocusable=true;isClickable=true;minHeight=46;setOnClickListener{fn()};setOnFocusChangeListener{v,f->v.background=box(if(f)Color.rgb(20,105,135) else if(selected)Color.rgb(15,91,119) else Color.rgb(17,31,48))}}
 private fun shell(){
  val root=LinearLayout(this).apply{orientation=1;setPadding(22,16,22,16);setBackgroundColor(bg)}
  val top=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
  val brand=LinearLayout(this).apply{orientation=1};brand.addView(label("J.A.R.V.I.S.  /  MAX",25f,cyan,true));brand.addView(label("PERSONAL COMMAND ENVIRONMENT  •  TV EDITION",10f,muted,true))
  top.addView(brand,LinearLayout.LayoutParams(0,-2,1f));top.addView(label("● SYSTEM READY",11f,Color.rgb(94,226,174),true));root.addView(top,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=16})
  val body=LinearLayout(this).apply{orientation=0}
  val nav=LinearLayout(this).apply{orientation=1;setPadding(0,0,14,0)}
  val names=listOf("⌂   OVERVIEW","▤   STUDY CENTRE","◈   GAMES LIBRARY","◎   WEBVERSE","⌘   TABLET REMOTE","◉   VOICE","▦   COMMAND CENTRE","⚙   SETTINGS")
  val keys=listOf("HOME","STUDY","GAMES","WEBVERSE","REMOTE","VOICE","COMMAND","SETTINGS")
  keys.forEachIndexed{i,k->nav.addView(button(names[i]){open(k)},LinearLayout.LayoutParams(190,52).apply{bottomMargin=7})}
  body.addView(nav)
  content=LinearLayout(this).apply{orientation=1;setPadding(20,18,20,18);background=box(Color.rgb(13,23,38))}
  body.addView(content,LinearLayout.LayoutParams(0,-1,1f));root.addView(body,LinearLayout.LayoutParams(-1,0,1f));setContentView(root)
 }
 private fun open(s:String){when(s){"HOME"->home();"STUDY"->study("All Subjects");"GAMES"->games();"WEBVERSE"->webverse();"REMOTE"->remote();"VOICE"->voice();"COMMAND"->command();"SETTINGS"->settings()}}
 private fun clear(t:String,sub:String){content.removeAllViews();content.addView(label(t,23f,Color.WHITE,true));content.addView(label(sub,12f,muted),LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=15})}
 private fun section(s:String){content.addView(label(s.uppercase(),11f,cyan,true),LinearLayout.LayoutParams(-1,-2).apply{topMargin=10;bottomMargin=8})}
 private fun card(t:String,d:String,tag:String=""){val v=LinearLayout(this).apply{orientation=1;setPadding(14,11,14,11);background=box()};val row=LinearLayout(this).apply{orientation=0};row.addView(label(t,16f,cyan,true),LinearLayout.LayoutParams(0,-2,1f));if(tag.isNotEmpty())row.addView(label(tag.uppercase(),9f,Color.rgb(116,226,181),true));v.addView(row);v.addView(label(d,12f,muted));content.addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=8})}
 private fun scrollList(parent:LinearLayout):LinearLayout{val l=LinearLayout(this).apply{orientation=1};val sc=ScrollView(this);sc.addView(l);parent.addView(sc,LinearLayout.LayoutParams(-1,0,1f));return l}
 private fun home(){
  clear("COMMAND OVERVIEW","A focused launch point for learning, discovery and entertainment.")
  val hero=LinearLayout(this).apply{orientation=1;setPadding(22,18,22,18);background=box(Color.rgb(9,43,62))}
  hero.addView(label("YOUR WORLD. ONE INTERFACE.",22f,Color.WHITE,true));hero.addView(label("Study smarter  •  Discover useful websites  •  Explore games",13f,Color.rgb(180,226,240)));hero.addView(label("J.A.R.V.I.S. MAX  /  REDESIGN CANDIDATE",10f,cyan,true))
  content.addView(hero,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=14});section("QUICK ACCESS")
  val grid=GridLayout(this).apply{columnCount=2}
  listOf("STUDY CENTRE" to "STUDY","GAMES LIBRARY" to "GAMES","WEBVERSE DIRECTORY" to "WEBVERSE","TABLET REMOTE" to "REMOTE").forEach{p->grid.addView(button("✦   "+p.first){open(p.second)},GridLayout.LayoutParams().apply{width=0;height=60;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(0,0,10,10)})}
  content.addView(grid);section("SYSTEM SNAPSHOT");card("Directory catalogue",entries.size.toString()+" starter resources currently bundled","LOCAL");card("Feature status","AI integration, gesture input and full TV-wide control still require separate implementation.","IN DEVELOPMENT")
 }
 private fun searchField(h:String)=EditText(this).apply{hint=h;setSingleLine(true);setTextColor(Color.WHITE);setHintTextColor(muted);setPadding(14,0,14,0);background=box(Color.rgb(25,39,56))}
 private fun study(group:String){
  clear("STUDY CENTRE","Choose a clearly labelled subject and explore its learning resources.")
  val search=searchField("Search subject, topic or resource");content.addView(search,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=10})
  val body=LinearLayout(this).apply{orientation=0};content.addView(body,LinearLayout.LayoutParams(-1,0,1f))
  val sideItems=LinearLayout(this).apply{orientation=1};subjects.forEach{g->sideItems.addView(button(g,g==group){study(g)},LinearLayout.LayoutParams(170,48).apply{bottomMargin=6})}
  val sideScroll=ScrollView(this);sideScroll.addView(sideItems);body.addView(sideScroll,LinearLayout.LayoutParams(182,-1))
  val results=scrollList(body)
  val categoryMap=mapOf("Mathematics" to listOf("Maths"),"Science" to listOf("Science"),"English" to listOf("English"),"Social Studies" to listOf("History","Civics","Social Studies"),"Computer Science" to listOf("Coding"),"Geography" to listOf("Geography"),"Books & Reading" to listOf("Books"),"Design & Making" to listOf("Design"))
  fun render(q:String){results.removeAllViews();val found=entries.filter{it.category!="Games"&&(group=="All Subjects"||it.category in (categoryMap[group]?: emptyList()))&&(it.name.contains(q,true)||it.description.contains(q,true)||it.category.contains(q,true))};results.addView(label(group+"  •  "+found.size+" RESOURCES",12f,cyan,true));if(found.isEmpty())results.addView(label("No resources found yet. Try another subject or search.",14f,muted));found.forEach{entryCard(results,it)}}
  search.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){render(s.toString())};override fun afterTextChanged(e:Editable?){}});render("")
 }
 private fun games(){
  clear("GAMES LIBRARY","A browsable directory of free and free-to-try browser games. Review each site's age guidance and ads.")
  val search=searchField("Search games, puzzles or platforms")
  content.addView(search,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=10})
  val body=LinearLayout(this).apply{orientation=0}
  content.addView(body,LinearLayout.LayoutParams(-1,0,1f))
  val categories=listOf("All Games","Puzzle & Logic","Chess & Strategy","Geography","Casual Games","Game Platforms")
  var selected="All Games"
  lateinit var renderGames:(String)->Unit
  val side=LinearLayout(this).apply{orientation=1}
  side.addView(label("GAME TYPES",10f,cyan,true),LinearLayout.LayoutParams(-1,30))
  categories.forEach{c->side.addView(button(c,c==selected){selected=c;renderGames(search.text.toString())},LinearLayout.LayoutParams(166,48).apply{bottomMargin=5})}
  val sideScroll=ScrollView(this);sideScroll.addView(side)
  body.addView(sideScroll,LinearLayout.LayoutParams(176,-1))
  val results=scrollList(body)
  fun matches(e:Entry):Boolean{
   val text=(e.name+" "+e.description).lowercase()
   return when(selected){
    "All Games"->true
    "Puzzle & Logic"->listOf("puzzle","sudoku","minesweeper","nonogram","jigsaw","2048","logic").any{text.contains(it)}
    "Chess & Strategy"->listOf("chess","strategy","tactics").any{text.contains(it)}
    "Geography"->listOf("geography","map","worldle","globle","seterra").any{text.contains(it)}
    "Casual Games"->listOf("coolmath","poki","casual","gamepix","miniclip").any{text.contains(it)}
    else->listOf("itch.io","crazygames","armorgames","kongregate","game platform").any{text.contains(it)}
   }
  }
  renderGames = { q ->
   results.removeAllViews()
   val found=entries.filter{it.category=="Games"&&matches(it)&&(it.name.contains(q,true)||it.description.contains(q,true))}
   results.addView(label(found.size.toString()+" LISTINGS  •  "+selected.uppercase(),11f,cyan,true))
   if(found.isEmpty())results.addView(label("No matching listings yet. Try another game type or search.",14f,muted))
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
  val categories=listOf("All Categories","Study","Science","Maths","English","Books","Coding","Design","Geography","History","Social Studies","Games")
  var selected="All Categories"
  lateinit var renderDirectory:(String)->Unit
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
  val v=LinearLayout(this).apply{orientation=1;setPadding(13,10,13,10);background=box()}
  val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL};row.addView(label(e.name,16f,cyan,true),LinearLayout.LayoutParams(0,-2,1f));row.addView(label(e.pricing.uppercase(),9f,Color.rgb(116,226,181),true));v.addView(row);v.addView(label(e.category+"  •  "+e.description,12f,muted))
  v.addView(button("OPEN RESOURCE  ↗"){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(e.url)))}catch(_:Exception){Toast.makeText(this,"No browser available",Toast.LENGTH_LONG).show()}},LinearLayout.LayoutParams(170,40).apply{topMargin=8})
  parent.addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=8})
 }
 private fun remote(){
  clear("TABLET REMOTE","Connect a browser on the same trusted Wi-Fi network.")
  if(server==null){code=(100000..999999).random().toString();server=RemoteServer(code){a->runOnUiThread{open(a)}};if(server?.start()!=true){server=null;card("Remote unavailable","Could not start the local server. Check network permissions.","ERROR");return}}
  card("REMOTE ADDRESS","http://"+RemoteServer.ip()+":8765/remote","LOCAL");card("SIX-DIGIT PAIRING CODE",code,"PAIR");card("HOW TO CONNECT","Open the address in Chrome on your Realme Pad or another device on the same Wi-Fi, then enter the code.","HELP");card("SCOPE & SAFETY","This test remote navigates J.A.R.V.I.S. sections only. It does not control every TV function. Keep it on trusted home Wi-Fi.","NOTICE")
  content.addView(button("REVOKE PAIRING"){server?.stopServer();server=null;remote()})
 }
 private fun voice(){clear("VOICE INTERFACE","Push-to-talk navigation. Speech service availability depends on the TV.");card("SUPPORTED COMMANDS","Try saying: home, study, games, webverse, remote or settings.");content.addView(button("◉   START LISTENING"){try{val i=Intent("android.speech.action.RECOGNIZE_SPEECH").putExtra("android.speech.extra.LANGUAGE_MODEL","free_form").putExtra("android.speech.extra.PROMPT","Say a JARVIS section command");startActivityForResult(i,41)}catch(_:Exception){Toast.makeText(this,"Speech recognition unavailable",Toast.LENGTH_LONG).show()}})}
 @Deprecated("Legacy result API retained for broad Android compatibility.")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==41&&resultCode==RESULT_OK){val s=data?.getStringArrayListExtra("android.speech.extra.RESULTS")?.firstOrNull()?.lowercase().orEmpty();val target=when{"study" in s->"STUDY";"game" in s->"GAMES";"web" in s->"WEBVERSE";"remote" in s->"REMOTE";"setting" in s->"SETTINGS";"home" in s->"HOME";else->""};if(target.isNotEmpty())open(target)else Toast.makeText(this,"Command not recognized: "+s,Toast.LENGTH_LONG).show()}}
 private fun command(){clear("COMMAND CENTRE","Local application diagnostics and connection status.");card("Application version","2.0.0 • redesign candidate","BUILD");card("Directory size",entries.size.toString()+" starter entries bundled","LOCAL");card("Tablet remote",if(server!=null)"Running on port 8765" else "Stopped","NETWORK");card("Feature status","AI provider, gesture recognition and full TV-wide controls are not implemented.","INFO")}
 private fun settings(){clear("SYSTEM SETTINGS","Application preferences and privacy information.");card("Interface","Dark command theme with cyan accents and TV focus navigation.");card("AI provider","Not configured. No API key is embedded.");card("Privacy","No analytics, always-on microphone recording or camera streaming is included.");content.addView(button("STOP TABLET REMOTE"){server?.stopServer();server=null;settings()})}
 private fun loadEntries():List<Entry> = try{val a=JSONArray(assets.open("catalog.json").bufferedReader().use{it.readText()});(0 until a.length()).map{val o=a.getJSONObject(it);Entry(o.getString("name"),o.getString("url"),o.getString("category"),o.getString("pricing"),o.getString("description"))}}catch(_:Exception){emptyList()}
}
