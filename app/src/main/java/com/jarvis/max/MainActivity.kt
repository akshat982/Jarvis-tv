package com.jarvis.max

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import org.json.JSONArray

private data class Entry(val name:String,val url:String,val category:String,val pricing:String,val description:String)

class MainActivity : Activity() {
    private val bg=Color.rgb(7,12,22); private val panel=Color.rgb(16,27,43); private val cyan=Color.rgb(55,214,255)
    private lateinit var content: LinearLayout
    private var server: RemoteServer?=null; private var code=""
    private val entries by lazy { loadEntries() }
    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); window.statusBarColor=bg; window.navigationBarColor=bg; build(); home() }
    override fun onDestroy(){ server?.stopServer(); super.onDestroy() }
    private fun build(){
        val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(22,18,22,18);setBackgroundColor(bg)}
        val head=TextView(this).apply{text="J.A.R.V.I.S.  //  MAX";textSize=26f;setTextColor(cyan);typeface=Typeface.DEFAULT_BOLD}
        root.addView(head)
        root.addView(TextView(this).apply{text="PERSONAL AI INTERFACE  •  PHASE 9 / VERSION 1.0";textSize=10f;setTextColor(Color.LTGRAY);setPadding(0,4,0,12)})
        val body=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        val nav=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(0,0,12,0)}
        listOf("HOME","STUDY","GAMES","WEBVERSE","REMOTE","VOICE","COMMAND","SETTINGS").forEach { s -> nav.addView(btn(s){open(s)},LinearLayout.LayoutParams(145,48).apply{bottomMargin=5}) }
        body.addView(nav)
        content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(16,12,12,12);setBackgroundColor(panel)}
        body.addView(content,LinearLayout.LayoutParams(0,-1,1f)); root.addView(body,LinearLayout.LayoutParams(-1,0,1f)); setContentView(root)
    }
    private fun btn(label:String, action:()->Unit)=Button(this).apply{
        text=label;isAllCaps=false;textSize=12f;setTextColor(Color.WHITE);setBackgroundColor(Color.rgb(24,68,91));isFocusable=true
        setOnClickListener{action()};setOnFocusChangeListener{v,focus->v.setBackgroundColor(if(focus) Color.rgb(20,115,145) else Color.rgb(24,68,91))}
    }
    private fun open(s:String){when(s){"HOME"->home();"STUDY"->catalogue("Study");"GAMES"->catalogue("Games");"WEBVERSE"->catalogue("All");"REMOTE"->remote();"VOICE"->voice();"COMMAND"->command();"SETTINGS"->settings()}}
    private fun heading(s:String){content.removeAllViews();content.addView(TextView(this).apply{text=s;textSize=12f;setTextColor(cyan);typeface=Typeface.DEFAULT_BOLD;setPadding(0,0,0,12)})}
    private fun line(s:String,size:Float=14f,color:Int=Color.LTGRAY,bold:Boolean=false){content.addView(TextView(this).apply{text=s;textSize=size;setTextColor(color);if(bold)typeface=Typeface.DEFAULT_BOLD;setPadding(0,5,0,5)})}
    private fun home(){heading("WELCOME BACK");line("Your personal command interface",24f,cyan,true);line("A TV-first dashboard designed for Sony Google TV.");val rows=listOf(listOf("STUDY","GAMES","WEBVERSE"),listOf("REMOTE","VOICE","COMMAND"));rows.forEach{r->val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};r.forEach{s->row.addView(btn("✦  $s"){open(s)},LinearLayout.LayoutParams(0,76,1f).apply{rightMargin=8;bottomMargin=8})};content.addView(row)};line("This is an initial working source build. AI and TV-wide controls need separate integration and testing.",13f)}
    private fun catalogue(filter:String){heading(if(filter=="All")"WEBVERSE DIRECTORY" else "$filter CENTRE");val search=EditText(this).apply{hint="Search resources";setSingleLine(true);setTextColor(Color.WHITE);setHintTextColor(Color.GRAY);setBackgroundColor(Color.rgb(28,42,60))};content.addView(search,LinearLayout.LayoutParams(-1,48));val list=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};val scroll=ScrollView(this);scroll.addView(list);content.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));fun render(q:String){list.removeAllViews();entries.filter{(filter=="All" || it.category.equals(filter,true) || (filter=="Study" && it.category!="Games"))&&(it.name.contains(q,true)||it.description.contains(q,true)||it.category.contains(q,true))}.forEach{e->val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(10,8,10,8);setBackgroundColor(Color.rgb(23,38,57))};card.addView(TextView(this).apply{text="${e.name}  •  ${e.pricing}";textSize=16f;setTextColor(cyan);typeface=Typeface.DEFAULT_BOLD});card.addView(TextView(this).apply{text="${e.category} — ${e.description}";textSize=12f;setTextColor(Color.LTGRAY)});card.addView(btn("OPEN WEBSITE"){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(e.url)))}catch(_:Exception){Toast.makeText(this@MainActivity,"No browser available",Toast.LENGTH_LONG).show()}},LinearLayout.LayoutParams(170,42));list.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=8})};if(list.childCount==0)line("No matching entries. Try another search.")};search.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){render(s?.toString().orEmpty())};override fun afterTextChanged(e:android.text.Editable?){}});render("")}
    private fun remote(){heading("TABLET REMOTE");line("Pair your Realme Pad on the same trusted Wi-Fi network.");if(server==null){code=(100000..999999).random().toString();server=RemoteServer(code){action->runOnUiThread{open(action)}};if(server?.start()!=true){server=null;line("Could not start remote server. Check network settings.",14f,Color.YELLOW);return}};line("REMOTE ADDRESS",12f,cyan,true);line("http://${RemoteServer.ip()}:8765",22f,Color.WHITE,true);line("PAIRING CODE",12f,cyan,true);line(code,32f,Color.WHITE,true);line("Open the address in Chrome on your tablet and enter this code.");line("Trusted home Wi-Fi only. This remote controls J.A.R.V.I.S. sections, not all TV functions.",12f,Color.YELLOW);content.addView(btn("REVOKE PAIRING"){server?.stopServer();server=null;remote()})}
    private fun voice(){heading("VOICE INTERFACE");line("Push-to-talk voice control",22f,cyan,true);line("Uses the Android speech service available on this device. Availability and language support vary.");content.addView(btn("START LISTENING"){try{val i=Intent("android.speech.action.RECOGNIZE_SPEECH").putExtra("android.speech.extra.LANGUAGE_MODEL","free_form").putExtra("android.speech.extra.PROMPT","Say a JARVIS section command");startActivityForResult(i,41)}catch(_:Exception){line("Speech recognition is unavailable.",14f,Color.YELLOW)}});line("Try: home, study, games, webverse, remote, settings.")}
    @Deprecated("Legacy result API retained for broad Android compatibility.") override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==41&&resultCode==RESULT_OK){val s=data?.getStringArrayListExtra("android.speech.extra.RESULTS")?.firstOrNull()?.lowercase().orEmpty();val target=when{ "study" in s->"STUDY";"game" in s->"GAMES";"web" in s->"WEBVERSE";"remote" in s->"REMOTE";"setting" in s->"SETTINGS";"home" in s->"HOME";else->""};if(target.isNotEmpty())open(target)else line("I heard: $s. Try a supported section command.",13f,Color.YELLOW)}}
    private fun command(){heading("COMMAND CENTRE");line("Application diagnostics",22f,cyan,true);line("App version: 1.0.0 (debug candidate)");line("Catalogue entries: ${entries.size}");line("Remote: ${if(server!=null)"RUNNING" else "STOPPED"}");line("Network address: ${RemoteServer.ip()}");line("Only allowlisted J.A.R.V.I.S. app navigation commands are enabled.",13f,Color.YELLOW)}
    private fun settings(){heading("SETTINGS");line("J.A.R.V.I.S. MAX preferences",22f,cyan,true);line("Version 1.0.0");line("AI provider: not configured");line("No AI key is embedded in this build.");line("No analytics or always-on microphone recording is included.");content.addView(btn("STOP TABLET REMOTE"){server?.stopServer();server=null;settings()})}
    private fun loadEntries():List<Entry> = try{val a=JSONArray(assets.open("catalog.json").bufferedReader().use{it.readText()});(0 until a.length()).map{val o=a.getJSONObject(it);Entry(o.getString("name"),o.getString("url"),o.getString("category"),o.getString("pricing"),o.getString("description"))}}catch(_:Exception){emptyList()}
}
