package com.jarvis.max

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Locale
import android.speech.SpeechRecognizer
import android.speech.RecognizerIntent
import android.speech.RecognitionListener
import android.net.Uri
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.*
import android.text.*
import org.json.JSONArray

private data class Entry(val name:String,val url:String,val category:String,val pricing:String,val description:String)

class MainActivity:Activity(){
 private val bg=Color.rgb(5,9,16); private val cyan=Color.rgb(42,216,255); private val ironRed=Color.rgb(174,30,39); private val ironGold=Color.rgb(255,190,66); private val muted=Color.rgb(159,177,194); private val card=Color.rgb(18,27,39)
 private lateinit var content:LinearLayout
 private lateinit var rootFrame:FrameLayout
 private lateinit var remoteCursor:TextView
 private var remotePointerDown=false
 private lateinit var contentScroll:ScrollView
 private var activeSection="HOME"
 private val navControls=linkedMapOf<String,TextView>()
 private var server:RemoteServer?=null; private var code=""
 private var voiceEnabled=true
 private var voiceListening=false
 private var speechOutput:TextToSpeech?=null
 private var pendingWebverseQuery=""
 private var pendingGamesQuery=""
 private var appActive=false
 private var speechRecognizer:SpeechRecognizer?=null
 private var voiceStatusText:TextView?=null
 private var voiceHeaderStatus:TextView?=null
 private val voiceHandler=Handler(Looper.getMainLooper())
 private val voiceRestart=Runnable{startVoiceLoop()}
 private val entries by lazy{loadEntries()}
 private val prefs by lazy{getSharedPreferences("jarvis_max_v3",MODE_PRIVATE)} // Preserve V3 favourites and history
 private fun savedUrls():Set<String> = prefs.getStringSet("saved_urls", emptySet())?.toSet() ?: emptySet()
 private fun recentUrls():List<String> = try{val a=JSONArray(prefs.getString("recent_urls","[]"));(0 until a.length()).map{a.getString(it)}}catch(_:Exception){emptyList()}
 private fun toggleSaved(url:String){val saved=savedUrls().toMutableSet();if(!saved.add(url))saved.remove(url);prefs.edit().putStringSet("saved_urls",saved).apply()}
 private fun recordOpened(e:Entry){val next=(listOf(e.url)+recentUrls().filterNot{it==e.url}).take(12);val a=JSONArray();next.forEach{a.put(it)};prefs.edit().putString("recent_urls",a.toString()).apply()}
 private fun openEntry(e:Entry){try{val uri=Uri.parse(e.url);if(uri.scheme !in listOf("https","http")||uri.host.isNullOrBlank())throw IllegalArgumentException("Invalid website address");startActivity(Intent(Intent.ACTION_VIEW,uri));recordOpened(e)}catch(_:Exception){Toast.makeText(this,"Could not open this website. Check the address or browser.",Toast.LENGTH_LONG).show()}}
 private val subjects=listOf("All Subjects","Saved Resources","Mathematics","Physics & Experiments","Science","English","Social Studies","Geography","Computer Science","AI & Robotics","Exam & Textbooks","Books & Reading","Design & Making")
 private val gameCategories=setOf("Games","Puzzle & Logic","Board & Strategy","Geography & Trivia","Word & Quiz","Casual & Arcade","Learning Games","Game Platforms")
 private val nonStudyCategories=setOf("Creator Tools","Business & Crafts")
 private val categoryMap:Map<String,List<String>> = mapOf(
  "Mathematics" to listOf("Maths"),
  "Physics & Experiments" to listOf("Science"),
  "Science" to listOf("Science"),
  "English" to listOf("English"),
  "Social Studies" to listOf("Social Studies","History","Geography"),
  "Geography" to listOf("Geography"),
  "Computer Science" to listOf("Coding"),
  "AI & Robotics" to listOf("Coding","Science"),
  "Exam & Textbooks" to listOf("Study","Books","English","Maths","Science"),
  "Books & Reading" to listOf("Books","English"),
  "Design & Making" to listOf("Design","Creator Tools")
 )
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  window.statusBarColor=bg;window.navigationBarColor=bg
  voiceEnabled=prefs.getBoolean("voice_enabled",true)
  speechOutput=TextToSpeech(this){status->if(status==TextToSpeech.SUCCESS){speechOutput?.language=Locale("en","IN")}}
  shell();home();Handler(Looper.getMainLooper()).postDelayed({UpdateChecker.check(this,false)},2500L)
  if(voiceEnabled&&!hasMicPermission()&&android.os.Build.VERSION.SDK_INT>=23){
   requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),90)
  }
 }
 override fun onResume(){super.onResume();appActive=true;if(voiceEnabled)startVoiceLoop()}
 override fun onPause(){appActive=false;stopVoiceLoop();super.onPause()}
 override fun onDestroy(){stopVoiceLoop();speechRecognizer?.destroy();speechRecognizer=null;speechOutput?.stop();speechOutput?.shutdown();speechOutput=null;server?.stopServer();server=null;super.onDestroy()}
 private fun hasMicPermission():Boolean=android.os.Build.VERSION.SDK_INT<23||checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
 override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
  super.onRequestPermissionsResult(requestCode,permissions,grantResults)
  if(requestCode==90){
   if(grantResults.firstOrNull()==PackageManager.PERMISSION_GRANTED){voiceEnabled=true;startVoiceLoop()}
   else{voiceEnabled=false;prefs.edit().putBoolean("voice_enabled",false).apply();setVoiceStatus("Microphone permission not granted. Enable it in Settings to use voice.")}
  }
 }
 private fun setVoiceStatus(message:String){
  voiceStatusText?.text=message
  voiceHeaderStatus?.text=when{
   !voiceEnabled->"  MIC PAUSED"
   "UNAVAILABLE" in message||"ERROR" in message||"PERMISSION" in message->"  MIC CHECK"
   "LISTENING" in message||"HEARING" in message->"  MIC LIVE"
   else->"  MIC READY"
  }
 }
 private fun stopVoiceLoop(){
  voiceHandler.removeCallbacks(voiceRestart)
  voiceListening=false
  try{speechRecognizer?.cancel()}catch(_:Exception){}
 }
 private fun queueVoiceRestart(delay:Long=900L){
  voiceHandler.removeCallbacks(voiceRestart)
  if(voiceEnabled&&appActive)voiceHandler.postDelayed(voiceRestart,delay)
 }
 private fun startVoiceLoop(){
  if(!voiceEnabled||!appActive||isFinishing||!hasMicPermission())return
  if(voiceListening)return
  if(!SpeechRecognizer.isRecognitionAvailable(this)){
   setVoiceStatus("VOICE UNAVAILABLE • No compatible speech-recognition service is available on this TV.")
   return
  }
  try{
   if(speechRecognizer==null){
    speechRecognizer=SpeechRecognizer.createSpeechRecognizer(this).also{recognizer->
     recognizer.setRecognitionListener(object:RecognitionListener{
      override fun onReadyForSpeech(params:Bundle?){voiceListening=true;setVoiceStatus("● LISTENING • Say a section name or command.")}
      override fun onBeginningOfSpeech(){setVoiceStatus("● HEARING YOU • Listening for a command.")}
      override fun onRmsChanged(rmsdB:Float){}
      override fun onBufferReceived(buffer:ByteArray?){}
      override fun onEndOfSpeech(){setVoiceStatus("PROCESSING • Checking your command…")}
      override fun onError(error:Int){
       voiceListening=false
       if(error==SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS){
        voiceEnabled=false;prefs.edit().putBoolean("voice_enabled",false).apply()
        setVoiceStatus("MICROPHONE PERMISSION REQUIRED • Enable it in Android app settings.")
       }else{
        setVoiceStatus("VOICE READY • Reconnecting to speech service…")
        queueVoiceRestart(if(error==SpeechRecognizer.ERROR_RECOGNIZER_BUSY)1400L else 1000L)
       }
      }
      override fun onResults(results:Bundle?){
       voiceListening=false
       val phrase=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
       if(phrase.isNotBlank())handleVoicePhrase(phrase)
       queueVoiceRestart()
      }
      override fun onPartialResults(partialResults:Bundle?){val partial=partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull();if(!partial.isNullOrBlank())setVoiceStatus("HEARING • "+partial.take(55))}
      override fun onEvent(eventType:Int,params:Bundle?){}
     })
    }
   }
   val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-IN")
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,"en-IN")
    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,false)
    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3)
    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE,packageName)
   }
   setVoiceStatus("VOICE STARTING • Waiting for microphone…")
   speechRecognizer?.startListening(intent)
   voiceListening=true
  }catch(_:Exception){
   voiceListening=false
   setVoiceStatus("VOICE SERVICE ERROR • Check microphone permission and speech services.")
   queueVoiceRestart(1800L)
  }
 }
 private fun handleVoicePhrase(phrase:String){
  val intent=AssistantEngine.interpret(phrase,activeSection)
  when(intent.action){
   "PAUSE"->{voiceEnabled=false;prefs.edit().putBoolean("voice_enabled",false).apply();stopVoiceLoop();setVoiceStatus("VOICE PAUSED • Microphone listening is off.");speakResponse("Voice listening paused.")}
   "RESUME"->{voiceEnabled=true;prefs.edit().putBoolean("voice_enabled",true).apply();setVoiceStatus("VOICE STARTING…");speakResponse("Voice listening resumed.");startVoiceLoop()}
   "SEARCH_WEBVERSE"->{pendingWebverseQuery=intent.query;open("WEBVERSE");speakResponse("Searching Webverse for "+intent.query)}
   "SEARCH_GAMES"->{pendingGamesQuery=intent.query;open("GAMES");speakResponse("Searching games for "+intent.query)}
   "UNKNOWN"->{setVoiceStatus("DID NOT MATCH • Heard: "+phrase.take(70)+". Try “search Webverse for science” or “find chess games”.");speakResponse("I did not understand that command.")}
   else->{setVoiceStatus("COMMAND • "+phrase.take(70));speakResponse(intent.response);open(intent.action)}
  }
 }
 private fun speakResponse(message:String){
  try{speechOutput?.speak(message,TextToSpeech.QUEUE_FLUSH,null,"jarvis-voice-response")}catch(_:Exception){}
 }
 private fun toggleVoice(){
  if(voiceEnabled){
   voiceEnabled=false;prefs.edit().putBoolean("voice_enabled",false).apply();stopVoiceLoop()
   setVoiceStatus("VOICE PAUSED • Microphone listening is off.")
  }else{
   voiceEnabled=true;prefs.edit().putBoolean("voice_enabled",true).apply()
   if(!hasMicPermission()&&android.os.Build.VERSION.SDK_INT>=23)requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),90)
   else startVoiceLoop()
  }
 }
 private fun box(c:Int=card)=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(c,Color.rgb(maxOf(0,Color.red(c)-8),maxOf(0,Color.green(c)-9),maxOf(0,Color.blue(c)-10)))).apply{cornerRadius=15f;setStroke(1,Color.argb(90,42,216,255))}
 private fun label(s:String,n:Float=14f,c:Int=Color.WHITE,b:Boolean=false)=TextView(this).apply{text=s;textSize=n;setTextColor(c);if(b)typeface=Typeface.DEFAULT_BOLD;setPadding(0,3,0,3);includeFontPadding=true}
 private fun button(s:String,selected:Boolean=false,fn:()->Unit)=TextView(this).apply{text=s;textSize=12f;gravity=Gravity.CENTER;setPadding(15,0,15,0);setTextColor(if(selected)Color.WHITE else muted);background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(if(selected)Color.rgb(105,24,35) else Color.rgb(15,25,38),Color.rgb(8,15,25))).apply{cornerRadius=12f;setStroke(if(selected)2 else 1,if(selected)ironGold else Color.rgb(42,76,98))};isFocusable=true;isClickable=true;minHeight=48;minWidth=112;setElevation(1.5f);setOnClickListener{fn()};setOnFocusChangeListener{v,f->v.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(if(f)Color.rgb(135,37,43) else if(selected)Color.rgb(105,24,35) else Color.rgb(15,25,38),Color.rgb(8,15,25))).apply{cornerRadius=12f;setStroke(if(f)3 else if(selected)2 else 1,if(f)cyan else if(selected)ironGold else Color.rgb(42,76,98))};v.setElevation(if(f)7f else 1.5f)}}
 private fun shell(){
  navControls.clear()
  val root=LinearLayout(this).apply{orientation=1;setPadding(24,16,24,14);setBackgroundColor(bg)}
  val top=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(4,2,4,12)}
  val reactor=FrameLayout(this).apply{background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(100,20,27),Color.rgb(24,15,25))).apply{shape=GradientDrawable.OVAL;setStroke(2,ironGold)}}
  val core=TextView(this).apply{text="✦";textSize=29f;gravity=Gravity.CENTER;setTextColor(cyan);setShadowLayer(12f,0f,0f,cyan)}
  reactor.addView(core,FrameLayout.LayoutParams(-1,-1))
  top.addView(reactor,LinearLayout.LayoutParams(58,58).apply{rightMargin=14})
  val brand=LinearLayout(this).apply{orientation=1}
  brand.addView(label("STARK  /  J.A.R.V.I.S. MAX",23f,ironGold,true))
  brand.addView(label("TACTICAL INTERFACE  •  SYSTEMS ONLINE  •  V32 HUD",10f,muted,true))
  top.addView(brand,LinearLayout.LayoutParams(0,-2,1f))
  val status=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER;setPadding(14,7,14,7);background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(16,45,51),Color.rgb(9,23,33))).apply{cornerRadius=10f;setStroke(1,Color.rgb(34,130,145))}}
  status.addView(label("●  SYSTEM STATUS",9f,cyan,true))
  voiceHeaderStatus=label("MIC READY",10f,Color.rgb(181,230,222),true)
  status.addView(voiceHeaderStatus)
  top.addView(status)
  root.addView(top,LinearLayout.LayoutParams(-1,-2))
  val navShell=LinearLayout(this).apply{orientation=1;setPadding(0,7,0,9);background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(23,18,25),Color.rgb(10,18,29))).apply{cornerRadius=14f;setStroke(1,Color.rgb(107,54,49))}}
  navShell.addView(label("  COMMAND DECK     /     SELECT A SYSTEM",9f,ironGold,true),LinearLayout.LayoutParams(-1,22))
  val navScroll=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;overScrollMode=android.view.View.OVER_SCROLL_NEVER}
  val navRow=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(7,3,7,3)}
  val names=listOf("⌂  OVERVIEW","▤  STUDY LAB","◈  GAMES ARENA","◎  WEBVERSE","⌘  DEVICE HUB","◉  VOICE","▦  COMMAND","✦  SCIENCE","☷  ABOUT","⚙  SETTINGS")
  val keys=listOf("HOME","STUDY","GAMES","WEBVERSE","REMOTE","VOICE","COMMAND","SCIENCE","ABOUT","SETTINGS")
  keys.forEachIndexed{i,k->
   val item=button(names[i],k==activeSection){open(k)}
   navControls[k]=item
   navRow.addView(item,LinearLayout.LayoutParams(-2,46).apply{rightMargin=7})
  }
  navScroll.addView(navRow)
  navShell.addView(navScroll,LinearLayout.LayoutParams(-1,55))
  root.addView(navShell,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=12})
  val contentPanel=LinearLayout(this).apply{orientation=1;background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(13,24,37),Color.rgb(7,13,22))).apply{cornerRadius=16f;setStroke(1,Color.rgb(35,82,105))}}
  content=LinearLayout(this).apply{orientation=1;setPadding(22,20,22,24);setBackgroundColor(Color.TRANSPARENT)}
  contentScroll=ScrollView(this).apply{isFillViewport=true;clipToPadding=false;overScrollMode=ScrollView.OVER_SCROLL_IF_CONTENT_SCROLLS;isVerticalScrollBarEnabled=false}
  contentScroll.addView(content,FrameLayout.LayoutParams(-1,-1))
  contentPanel.addView(contentScroll,LinearLayout.LayoutParams(-1,0,1f))
  root.addView(contentPanel,LinearLayout.LayoutParams(-1,0,1f))
  val footer=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(5,9,5,0)}
  footer.addView(label("ARC REACTOR  /  LOCAL-FIRST SYSTEM",9f,muted,true),LinearLayout.LayoutParams(0,-2,1f))
  footer.addView(label("RED  •  GOLD  •  ENERGY BLUE",9f,ironGold,true))
  root.addView(footer)
  rootFrame=FrameLayout(this)
  rootFrame.addView(root,FrameLayout.LayoutParams(-1,-1))
  remoteCursor=TextView(this).apply{text="⊕";textSize=28f;setTextColor(cyan);gravity=Gravity.CENTER;visibility=android.view.View.GONE;isClickable=false;isFocusable=false;setShadowLayer(8f,0f,0f,cyan)}
  rootFrame.addView(remoteCursor,FrameLayout.LayoutParams(34,34,Gravity.TOP or Gravity.LEFT))
  setContentView(rootFrame)
 }
 private fun remoteInput(action:String,x:Float=0f,y:Float=0f){
  when(action){
   "UP","DOWN","LEFT","RIGHT","SELECT","BACK"->{
    remoteCursor.visibility=android.view.View.GONE
    val key=when(action){"UP"->KeyEvent.KEYCODE_DPAD_UP;"DOWN"->KeyEvent.KEYCODE_DPAD_DOWN;"LEFT"->KeyEvent.KEYCODE_DPAD_LEFT;"RIGHT"->KeyEvent.KEYCODE_DPAD_RIGHT;"SELECT"->KeyEvent.KEYCODE_DPAD_CENTER;else->KeyEvent.KEYCODE_BACK}
    dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN,key));dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP,key))
   }
   "POINTER_MOVE","POINTER_TAP","POINTER_DOWN","POINTER_UP"->{
    if(!::rootFrame.isInitialized||rootFrame.width<=0||rootFrame.height<=0)return
    val px=(x.coerceIn(0f,1f)*rootFrame.width).coerceIn(1f,(rootFrame.width-1).toFloat())
    val py=(y.coerceIn(0f,1f)*rootFrame.height).coerceIn(1f,(rootFrame.height-1).toFloat())
    remoteCursor.visibility=android.view.View.VISIBLE
    remoteCursor.translationX=(px-17f).coerceAtLeast(0f);remoteCursor.translationY=(py-17f).coerceAtLeast(0f)
    val now=android.os.SystemClock.uptimeMillis()
    fun inject(kind:Int){val ev=MotionEvent.obtain(now,android.os.SystemClock.uptimeMillis(),kind,px,py,0);dispatchTouchEvent(ev);ev.recycle()}
    when(action){"POINTER_TAP"->{inject(MotionEvent.ACTION_DOWN);inject(MotionEvent.ACTION_UP)};"POINTER_DOWN"->{remotePointerDown=true;inject(MotionEvent.ACTION_DOWN)};"POINTER_UP"->{if(remotePointerDown)inject(MotionEvent.ACTION_UP);remotePointerDown=false};"POINTER_MOVE"->{if(remotePointerDown)inject(MotionEvent.ACTION_MOVE)}}
   }
  }
 } private fun open(s:String){val target=if(s=="BACK")"HOME" else s;activeSection=target;navControls.forEach{(key,view)->val selected=key==activeSection;view.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(if(selected)Color.rgb(105,24,35) else Color.rgb(15,25,38),Color.rgb(8,15,25))).apply{cornerRadius=12f;setStroke(if(selected)2 else 1,if(selected)ironGold else Color.rgb(42,76,98))}};when(target){"HOME"->home();"STUDY"->study("All Subjects");"GAMES"->games();"WEBVERSE"->webverse();"REMOTE"->remote();"VOICE"->voice();"COMMAND"->command();"SCIENCE"->scienceResearch();"ABOUT"->about();"SETTINGS"->settings()}}
 private fun clear(t:String,sub:String){content.removeAllViews();content.addView(label("SYSTEM MODULE  /  "+activeSection,9f,ironGold,true));content.addView(label(t,26f,Color.WHITE,true));content.addView(label(sub,12f,muted),LinearLayout.LayoutParams(-1,-2).apply{topMargin=5;bottomMargin=16})}
 private fun section(s:String){val line=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL};line.addView(android.view.View(this).apply{setBackgroundColor(ironRed)},LinearLayout.LayoutParams(4,18).apply{rightMargin=9});line.addView(label(s.uppercase(),11f,ironGold,true));content.addView(line,LinearLayout.LayoutParams(-1,-2).apply{topMargin=13;bottomMargin=9})}
 private fun card(t:String,d:String,tag:String=""){
  val v=LinearLayout(this).apply{orientation=0;setPadding(0,0,0,0);background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(25,29,38),Color.rgb(10,20,32))).apply{cornerRadius=13f;setStroke(1,Color.rgb(70,79,91))}}
  val accent=android.view.View(this).apply{setBackground(GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,intArrayOf(ironRed,ironGold,cyan)))}
  v.addView(accent,LinearLayout.LayoutParams(3,-1))
  val inner=LinearLayout(this).apply{orientation=1;setPadding(16,14,17,15)}
  val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
  row.addView(label(t,16f,ironGold,true),LinearLayout.LayoutParams(0,-2,1f))
  if(tag.isNotEmpty()){
   val chip=TextView(this).apply{text=tag.uppercase();textSize=8f;typeface=Typeface.DEFAULT_BOLD;setTextColor(Color.rgb(145,238,213));setPadding(9,5,9,5);background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(Color.rgb(12,54,59),Color.rgb(13,42,54))).apply{cornerRadius=18f}}
   row.addView(chip)
  }
  inner.addView(row)
  inner.addView(label(d,12f,muted),LinearLayout.LayoutParams(-1,-2).apply{topMargin=8})
  v.addView(inner,LinearLayout.LayoutParams(0,-2,1f))
  content.addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=11})
 }
 private fun scrollList(parent:LinearLayout):LinearLayout{
  val l=LinearLayout(this).apply{orientation=1}
  val sc=ScrollView(this).apply{isFillViewport=true;isNestedScrollingEnabled=true;overScrollMode=ScrollView.OVER_SCROLL_IF_CONTENT_SCROLLS}
  sc.addView(l,FrameLayout.LayoutParams(-1,-2))
  val lp=if(parent.orientation==LinearLayout.HORIZONTAL)LinearLayout.LayoutParams(0,-1,1f)else LinearLayout.LayoutParams(-1,0,1f)
  parent.addView(sc,lp)
  return l
 }
 private fun home(){
  clear("STARK COMMAND DECK","Your mission console for learning, games, Webverse, connected devices, voice control and science. Select a system from the command deck above.")
  val hero=LinearLayout(this).apply{
   orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(24,22,24,22)
   background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(112,12,34),Color.rgb(31,23,43),Color.rgb(8,22,42))).apply{cornerRadius=26f;setStroke(2,Color.rgb(255,55,78))}
  }
  val heroText=LinearLayout(this).apply{orientation=1}
  heroText.addView(label("WELCOME TO YOUR GAMING COMMAND HUB",10f,Color.rgb(255,145,160),true))
  heroText.addView(label("LEARN. PLAY.\nCONNECT.",29f,Color.WHITE,true),LinearLayout.LayoutParams(-1,-2).apply{topMargin=5})
  heroText.addView(label("Study tools, games, creative resources and device controls — together in one place.",13f,Color.rgb(211,232,243)))
  heroText.addView(label("J.A.R.V.I.S. MAX  •  V31.0",10f,cyan,true),LinearLayout.LayoutParams(-1,-2).apply{topMargin=8})
  hero.addView(heroText,LinearLayout.LayoutParams(0,-2,1f))
  val emblem=TextView(this).apply{text="◉";textSize=56f;gravity=Gravity.CENTER;setTextColor(cyan);background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(14,91,121),Color.rgb(7,31,52))).apply{shape=GradientDrawable.OVAL;setStroke(2,Color.rgb(65,208,241))}}
  hero.addView(emblem,LinearLayout.LayoutParams(104,104).apply{leftMargin=18})
  content.addView(hero,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=14})

  val hour=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
  val greeting=when(hour){in 5..11->"GOOD MORNING";in 12..16->"GOOD AFTERNOON";in 17..21->"GOOD EVENING";else->"WELCOME BACK"}
  heroText.getChildAt(0).let{(it as? TextView)?.text=greeting+" • YOUR WORKSPACE"}
  heroText.getChildAt(3).let{(it as? TextView)?.text="J.A.R.V.I.S. MAX  •  V31.0"}

  section("SMART COMMAND BAR  /  SEARCH YOUR WORKSPACE")
  card("ONE SEARCH • MANY DESTINATIONS","Search for a workspace or describe what you want to do. J.A.R.V.I.S. matches local app sections and the bundled Webverse catalogue on this device. No cloud AI or API key is required.","LOCAL COMMAND")
  val commandSearch=searchField("Try: study, science experiments, thumbnail, coding…")
  content.addView(commandSearch,LinearLayout.LayoutParams(-1,50).apply{bottomMargin=7})
  val commandResults=LinearLayout(this).apply{orientation=1}
  content.addView(commandResults,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=12})
  fun renderSmartCommand(raw:String){
   commandResults.removeAllViews()
   val query=raw.lowercase().trim().replace(Regex("\\b(open|go|to|show|find|search|launch|start|for|please)\\b")," ").replace(Regex("\\s+")," ").trim()
   if(query.isBlank()){
    commandResults.addView(label("TRY: OPEN STUDY  •  SCIENCE EXPERIMENTS  •  THUMBNAIL  •  CODING  •  GAMES",10f,muted,true))
    return
   }
   val tokens=query.split(Regex("\\s+")).filter{it.isNotBlank()}
   val destinations=listOf(
    Triple("STUDY CENTRE","STUDY","study centre learning school maths mathematics science physics experiments english geography history books textbook exam"),
    Triple("GAMES LIBRARY","GAMES","games library game play puzzle arcade strategy quiz"),
    Triple("WEBVERSE","WEBVERSE","webverse directory websites website resources tools creator thumbnail video editing animation coding design business craft favourites saved recent"),
    Triple("DEVICE REMOTE","REMOTE","remote device tablet phone controller connect pairing wifi"),
    Triple("VOICE ASSISTANT","VOICE","voice assistant microphone speech listening"),
    Triple("COMMAND CENTRE","COMMAND","command centre diagnostics status system"),
    Triple("SETTINGS","SETTINGS","settings privacy preferences reset"),
    Triple("OVERVIEW","HOME","home overview dashboard workspace")
   )
   val matches=destinations.filter{item->tokens.all{token->item.third.contains(token)}}
   matches.take(3).forEach{item->commandResults.addView(button("OPEN  "+item.first+"   →"){open(item.second)},LinearLayout.LayoutParams(-1,44).apply{bottomMargin=5})}
   val resources=entries.filter{relevanceScore(it,query)>=0}.sortedByDescending{relevanceScore(it,query)}.take(4)
   if(resources.isNotEmpty()){
    commandResults.addView(label("WEBVERSE MATCHES  •  "+resources.size,10f,cyan,true),LinearLayout.LayoutParams(-1,-2).apply{topMargin=7;bottomMargin=6})
    resources.forEach{entryCard(commandResults,it)}
   }
   if(matches.isEmpty()&&resources.isEmpty())commandResults.addView(label("NO LOCAL MATCH YET • Try a shorter topic such as science, maths, thumbnail, video or coding.",12f,muted))
  }
  commandSearch.addTextChangedListener(object:TextWatcher{
   override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){}
   override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){renderSmartCommand(s.toString())}
   override fun afterTextChanged(e:Editable?){}
  })
  renderSmartCommand("")

  section("YOUR THREE WORLDS  /  SELECT A WORLD TO OPEN IT")
  val worlds=GridLayout(this).apply{columnCount=if(resources.configuration.screenWidthDp>=1100)3 else if(resources.configuration.screenWidthDp>=720)2 else 1;useDefaultMargins=false}
  fun world(icon:String,title:String,detail:String,accent:Int,target:String):LinearLayout=LinearLayout(this).apply{
   orientation=1;gravity=Gravity.CENTER_VERTICAL;setPadding(17,14,15,14)
   background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(accent,Color.rgb(10,25,42))).apply{cornerRadius=20f;setStroke(1,Color.rgb(47,106,136))}
   isFocusable=true;isClickable=true;contentDescription="$title. $detail. Open $target."
   setOnClickListener{open(target)}
   setOnFocusChangeListener{view,focused->view.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(if(focused)Color.rgb(22,99,129) else accent,Color.rgb(10,25,42))).apply{cornerRadius=20f;setStroke(if(focused)2 else 1,if(focused)cyan else Color.rgb(47,106,136))};view.setElevation(if(focused)6f else 1f)}
   addView(label(icon,35f,Color.WHITE,true))
   addView(label(title,15f,cyan,true),LinearLayout.LayoutParams(-1,-2).apply{topMargin=5})
   addView(label(detail,10f,muted),LinearLayout.LayoutParams(-1,-2).apply{topMargin=4})
   addView(label("OPEN $target  →",9f,Color.rgb(151,235,255),true),LinearLayout.LayoutParams(-1,-2).apply{topMargin=7})
  }
  listOf(
   world("✏️  📐  🧭","STUDY LAB","Pencil • ruler • compass • learning tools",Color.rgb(23,62,77),"STUDY"),
   world("🖥️  🎮  🏓","PLAY ARENA","PC gaming • game library • table games",Color.rgb(35,49,78),"GAMES"),
   world("📱  ⌨️  📡","DEVICE HUB","Phone • tablet • laptop • TV remote",Color.rgb(25,57,70),"REMOTE")
  ).forEach{v->worlds.addView(v,GridLayout.LayoutParams().apply{width=0;height=-2;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(0,0,9,9)})}
  content.addView(worlds)

  section("MISSION CONTROL  /  TV-REMOTE FRIENDLY QUICK LAUNCH")
  val modules=listOf(
   Triple("✏️  01","STUDY CENTRE","STUDY"),
   Triple("🎮  02","GAMES LIBRARY","GAMES"),
   Triple("🌐  03","WEBVERSE","WEBVERSE"),
   Triple("📱  04","DEVICE REMOTE","REMOTE"),
   Triple("🎙️  05","VOICE ASSISTANT","VOICE"),
   Triple("⚙️  06","COMMAND CENTRE","COMMAND")
  )
  val grid=GridLayout(this).apply{columnCount=if(resources.configuration.screenWidthDp>=720)2 else 1;useDefaultMargins=false}
  modules.forEachIndexed{index,m->
   val tile=LinearLayout(this).apply{
    orientation=1;gravity=Gravity.CENTER_VERTICAL;setPadding(18,14,16,14)
    background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(18,49,72),Color.rgb(10,26,44))).apply{cornerRadius=18f;setStroke(1,Color.rgb(39,110,142))}
    isFocusable=true;isClickable=true;setOnClickListener{open(m.third)}
    setOnFocusChangeListener{v,focused->v.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(if(focused)Color.rgb(22,99,129) else Color.rgb(18,49,72),if(focused)Color.rgb(13,51,76) else Color.rgb(10,26,44))).apply{cornerRadius=18f;setStroke(if(focused)2 else 1,if(focused)cyan else Color.rgb(39,110,142))};v.setElevation(if(focused)7f else 1f)}
    addView(label(m.first,11f,cyan,true))
    addView(label(m.second,16f,Color.WHITE,true),LinearLayout.LayoutParams(-1,-2).apply{topMargin=4})
    addView(label("OPEN WORKSPACE   →",9f,muted,true),LinearLayout.LayoutParams(-1,-2).apply{topMargin=6})
   }
   grid.addView(tile,GridLayout.LayoutParams().apply{width=0;height=96;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(0,0,if(index%2==0)9 else 0,9)})
  }
  content.addView(grid)

  section("LOCAL LIBRARY  /  LIVE COUNTS")
  val stats=GridLayout(this).apply{columnCount=3}
  fun metric(value:String,caption:String)=LinearLayout(this).apply{orientation=1;setPadding(14,13,10,13);background=box(Color.rgb(14,34,53));addView(label(value,22f,cyan,true));addView(label(caption,9f,muted,true))}
  val gameCount=entries.count{it.category in gameCategories}
  listOf(metric(entries.size.toString(),"WEB RESOURCES"),metric(gameCount.toString(),"GAME LINKS"),metric(if(!voiceEnabled)"VOICE PAUSED" else if(!hasMicPermission()||!SpeechRecognizer.isRecognitionAvailable(this))"VOICE CHECK" else "AUTO VOICE ON","VOICE MODE")).forEach{stats.addView(it,GridLayout.LayoutParams().apply{width=0;height=-2;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(0,0,8,0)})}
  content.addView(stats)

  section("YOUR FAVOURITES  /  QUICK RETURN")
  val favouriteEntries=savedUrls().mapNotNull{url->entries.firstOrNull{it.url==url}}.take(4)
  if(favouriteEntries.isEmpty()){
   card("YOUR SHORTLIST STARTS HERE","Save a website with the SAVE button in Study Centre or Webverse. Your favourite destinations will appear here for quick access on this TV.","LOCAL COLLECTION")
  }else{
   favouriteEntries.forEach{entry->content.addView(button("★  "+entry.name+"   •   "+entry.category){openEntry(entry)},LinearLayout.LayoutParams(-1,46).apply{bottomMargin=6})}
   content.addView(button("OPEN ALL SAVED RESOURCES"){open("WEBVERSE")},LinearLayout.LayoutParams(-1,42).apply{bottomMargin=8})
  }

  section("SCIENCE READING LIST  /  QUICK RESUME")
  val dashboardResearch=savedResearch()
  if(dashboardResearch.length()==0){
   card("YOUR RESEARCH DESK IS READY","Save a NASA Science, NASA News or NASA JPL story in Science Research. Your reading list will appear here for a quick return.","LOCAL READING LIST")
  }else{
   card("CONTINUE READING",dashboardResearch.length().toString()+" stories saved on this TV. Open a saved story directly or visit the full research desk.","SCIENCE")
   for(i in 0 until minOf(3,dashboardResearch.length())){
    val item=dashboardResearch.optJSONObject(i)?:continue
    val title=item.optString("title","Saved NASA story")
    val link=item.optString("link","")
    content.addView(button("↗  "+title.take(62)){try{val uri=Uri.parse(link);if(uri.scheme=="https"&&!uri.host.isNullOrBlank())startActivity(Intent(Intent.ACTION_VIEW,uri))else throw IllegalArgumentException("Invalid research link")}catch(_:Exception){Toast.makeText(this,"Could not open the saved research link.",Toast.LENGTH_SHORT).show()}},LinearLayout.LayoutParams(-1,46).apply{bottomMargin=6})
   }
   content.addView(button("OPEN SCIENCE RESEARCH DESK  →"){open("SCIENCE")},LinearLayout.LayoutParams(-1,42).apply{bottomMargin=8})
  }

  section("STUDY PROGRESS  /  QUICK RESUME")
  val dashboardGoals=listOf("Maths practice","Science & experiments","Physics concepts","Coding & AI","Exam preparation","Reading")
  val dashboardDone=prefs.getStringSet("study_plan_done",emptySet())?.toSet()?:emptySet()
  val doneCount=dashboardGoals.count{it in dashboardDone}
  card("YOUR STUDY PLAN", "$doneCount of ${dashboardGoals.size} learning pathways completed on this TV. Your progress is saved locally and is ready when you return.", "LOCAL PROGRESS")
  val studyProgressBar=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{
   max=dashboardGoals.size
   progress=doneCount
   progressTintList=android.content.res.ColorStateList.valueOf(cyan)
   progressBackgroundTintList=android.content.res.ColorStateList.valueOf(Color.rgb(29,48,65))
  }
  content.addView(studyProgressBar,LinearLayout.LayoutParams(-1,9).apply{bottomMargin=8})
  content.addView(button("CONTINUE STUDY PLAN  →"){open("STUDY")},LinearLayout.LayoutParams(-1,42).apply{bottomMargin=8})

  section("RECENT ACTIVITY  /  PICK UP WHERE YOU LEFT OFF")
  val recentEntries=recentUrls().mapNotNull{url->entries.firstOrNull{it.url==url}}.take(3)
  if(recentEntries.isEmpty()){
   card("YOUR RECENT LIST IS READY","When you open a Webverse destination, it will appear here for a quick return. Your activity is stored locally on this device.","PERSONAL SPACE")
  }else{
   recentEntries.forEach{entry->content.addView(button("↗  "+entry.name+"   •   "+entry.category){openEntry(entry)},LinearLayout.LayoutParams(-1,46).apply{bottomMargin=6})}
  }
  section("QUICK STATUS")
  card("Voice assistant",if(voiceEnabled)"Automatic listening is enabled while J.A.R.V.I.S. MAX is open and active, subject to microphone permission and speech-service support." else "Voice listening is paused. Open Voice to resume it.","VOICE")
  card("Device Remote","Open Device Remote on the TV, then enter its local address in a browser on another device connected to the same Wi-Fi.","SECOND SCREEN")
  card("Games & study","The libraries open curated web destinations. They are not native games or offline lessons installed inside the APK.","LIBRARIES")
 }
 private fun searchField(h:String)=EditText(this).apply{hint=h;setSingleLine(true);setTextColor(Color.WHITE);setHintTextColor(muted);setPadding(14,0,14,0);background=box(Color.rgb(25,39,56))}
 private fun study(group:String){
  clear("STUDY CENTRE","Choose a subject, search by topic, and open curated learning destinations. Saved resources stay on this device.")
  val search=searchField("Search a topic — e.g. algebra, planets, Python, grammar");content.addView(search,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=8})
  section("QUICK LEARNING PATHWAYS")
  val pathScroll=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;overScrollMode=android.view.View.OVER_SCROLL_NEVER}
  val pathRow=LinearLayout(this).apply{orientation=0}
  listOf("Maths practice" to "Mathematics","Science experiments" to "Science","Physics" to "Physics & Experiments","Coding & AI" to "AI & Robotics","Exam preparation" to "Exam & Textbooks","Reading" to "Books & Reading").forEach{(title,target)->
   pathRow.addView(button(title){study(target)},LinearLayout.LayoutParams(-2,42).apply{rightMargin=7})
  }
  pathScroll.addView(pathRow)
  content.addView(pathScroll,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=8})
  card("MY STUDY COLLECTION",savedUrls().size.toString()+" saved destinations are available in Saved Resources. Save useful websites from any resource card and return to them here.","PERSONAL LEARNING")
  section("MY STUDY PLAN  /  TRACK YOUR LEARNING")
  val studyGoals=listOf("Maths practice","Science & experiments","Physics concepts","Coding & AI","Exam preparation","Reading")
  val completed=prefs.getStringSet("study_plan_done",emptySet())?.toMutableSet()?:mutableSetOf()
  val progressLabel=label(completed.size.toString()+" / "+studyGoals.size+" pathways completed on this TV",11f,cyan,true)
  content.addView(progressLabel,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=5})
  val progressBar=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{
   max=studyGoals.size
   progress=completed.size
   progressTintList=android.content.res.ColorStateList.valueOf(cyan)
   progressBackgroundTintList=android.content.res.ColorStateList.valueOf(Color.rgb(31,49,68))
  }
  content.addView(progressBar,LinearLayout.LayoutParams(-1,8).apply{bottomMargin=7})
  studyGoals.forEach{goal->
   val check=CheckBox(this).apply{
    text=goal
    isChecked=goal in completed
    setTextColor(Color.WHITE)
    textSize=13f
    buttonTintList=android.content.res.ColorStateList.valueOf(cyan)
    contentDescription="Mark $goal as completed"
    setPadding(8,4,8,4)
    setOnCheckedChangeListener{_,checked->
     if(checked)completed.add(goal) else completed.remove(goal)
     prefs.edit().putStringSet("study_plan_done",completed.toSet()).apply()
     progressLabel.text=completed.size.toString()+" / "+studyGoals.size+" pathways completed on this TV"
     progressBar.progress=completed.size
    }
   }
   content.addView(check,LinearLayout.LayoutParams(-1,40))
  }
  content.addView(button("RESET STUDY PLAN PROGRESS"){completed.clear();prefs.edit().remove("study_plan_done").apply();study(group)},LinearLayout.LayoutParams(-1,40).apply{bottomMargin=10})

  val categoryScroll=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;overScrollMode=android.view.View.OVER_SCROLL_NEVER}
  val categoryRow=LinearLayout(this).apply{orientation=0}
  subjects.forEach{g->
   val count=entries.count{it.category !in gameCategories&&it.category !in nonStudyCategories&&(g=="All Subjects"||(g=="Saved Resources"&&it.url in savedUrls())||it.category in (categoryMap[g]?:emptyList()))}
   categoryRow.addView(button(g+" · "+count,g==group){study(g)},LinearLayout.LayoutParams(-2,44).apply{rightMargin=7})
  }
  categoryScroll.addView(categoryRow)
  content.addView(categoryScroll,LinearLayout.LayoutParams(-1,52).apply{bottomMargin=10})
  val resultsHost=LinearLayout(this).apply{orientation=1}
  content.addView(resultsHost,LinearLayout.LayoutParams(-1,(resources.configuration.screenHeightDp-430).coerceAtLeast(240)))
  val results=scrollList(resultsHost)
    fun render(q:String){
   results.removeAllViews()
   val tokens=q.trim().lowercase().split(Regex("\\s+")).filter{it.isNotBlank()}
   val found=entries.filter{it.category !in gameCategories&&it.category !in nonStudyCategories&&((group=="Saved Resources"&&it.url in savedUrls())||(group!="Saved Resources"&&(group=="All Subjects"||it.category in (categoryMap[group]?: emptyList()))))&&tokens.all{token->(it.name+" "+it.description+" "+it.category+" "+it.url).lowercase().contains(token)}}
   val ordered=if(tokens.isEmpty())found.sortedBy{it.name.lowercase()} else found.sortedByDescending{entry->tokens.sumOf{token->(if(entry.name.contains(token,true))12 else 0)+(if(entry.category.contains(token,true))8 else 0)+(if(entry.description.contains(token,true))4 else 0)+(if(entry.url.contains(token,true))1 else 0)}}
   results.addView(label(group.uppercase()+"  /  "+ordered.size+" RESOURCES",12f,cyan,true))
   results.addView(label(when(group){"All Subjects"->"Browse the full learning collection. Choose a subject to narrow the list.";"Saved Resources"->"Your saved study destinations on this device.";"Physics & Experiments"->"Explore science explainers, simulations and practical learning resources.";"AI & Robotics"->"Find coding documentation, AI learning tools and interactive experiments.";"Exam & Textbooks"->"Reference and textbook destinations. Check each site's syllabus and access terms.";else->"Subject resources selected from the Webverse catalogue."},10f,muted))
   if(ordered.isEmpty())results.addView(label(if(group=="Saved Resources")"No saved study resources yet. Use SAVE on a resource to keep it here." else "No resources matched. Try a broader topic or another subject.",14f,muted))
   ordered.forEach{entryCard(results,it)}
  }
  search.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){render(s.toString())};override fun afterTextChanged(e:Editable?){}});render("")
 }
 private fun games(){
  clear("GAMES ARENA  /  GAME ON","A bigger browser-game hub with puzzle, strategy, arcade, word, geography and creative game destinations.")
  card("YOUR PLAY ARENA","Explore the expanded game directory. Search titles and genres, save favourites and launch games in your browser. Online games need internet; some sites show ads or offer optional purchases.","LIBRARY GUIDE")
  card("NATIVE OFFLINE GAMES","Thirteen native mini-games are built into this APK. They need no browser, internet connection, account or purchase.","BUILT IN")
  content.addView(button("OPEN FIRST THREE MINI-GAMES  →"){startActivity(Intent(this,MiniGamesActivity::class.java))},LinearLayout.LayoutParams(-1,48).apply{bottomMargin=7})
  content.addView(button("OPEN TEN MORE NATIVE GAMES  →"){startActivity(Intent(this,MoreGamesActivity::class.java))},LinearLayout.LayoutParams(-1,48).apply{bottomMargin=12})
  val search=searchField("Search games — e.g. chess, space puzzle, geography quiz")
  content.addView(search,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=9})
   if(pendingGamesQuery.isNotBlank()){search.setText(pendingGamesQuery);search.setSelection(search.text.length);pendingGamesQuery=""}
  val categories=listOf("All Games","Saved Games","Puzzle & Logic","Board & Strategy","Geography & Trivia","Word & Quiz","Casual & Arcade","Learning Games","STEM & Learning","Game Platforms","Classic Games")
  var renderGames:(String)->Unit = {}
  var selected=prefs.getString("games_category","All Games")?.takeIf{it in categories} ?: "All Games"
  val quick=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;overScrollMode=android.view.View.OVER_SCROLL_NEVER}
  val quickRow=LinearLayout(this).apply{orientation=0}
  val quickButtons=linkedMapOf<String,TextView>()
  listOf("All Games","Saved Games","STEM & Learning","Classic Games").forEach{group->
   val chip=button(group,group==selected){
    selected=group;prefs.edit().putString("games_category",selected).apply()
    renderGames(search.text.toString())
   }
   quickButtons[group]=chip
   chip.setOnFocusChangeListener{view,focused->view.background=box(if(focused)Color.rgb(18,94,121) else if(group==selected)Color.rgb(12,76,101) else Color.rgb(14,27,44))}
   quickRow.addView(chip,LinearLayout.LayoutParams(-2,42).apply{rightMargin=7})
  }
  quick.addView(quickRow)
  content.addView(quick,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=8})
  val body=LinearLayout(this).apply{orientation=0}
  content.addView(body,LinearLayout.LayoutParams(-1,(resources.configuration.screenHeightDp-270).coerceAtLeast(300)))
  val side=LinearLayout(this).apply{orientation=1}
  side.addView(label("EXPLORE BY TYPE",10f,cyan,true),LinearLayout.LayoutParams(-1,30))
  val categoryButtons=linkedMapOf<String,TextView>()
  fun belongs(e:Entry,group:String):Boolean{
   val legacy=(e.name+" "+e.description+" "+e.category+" "+e.url).lowercase()
   return when(group){
    "All Games"->true
    "Saved Games"->e.url in savedUrls()
    "Classic Games"->listOf("chess","sudoku","minesweeper","2048","tetris","solitaire","checkers","mahjong","crossword","snake").any{it in legacy}
    "STEM & Learning"->e.category=="Learning Games"||listOf("science","space","nasa","math","learning","robotics","physics").any{it in legacy}
    else->e.category.equals(group,true)||(e.category=="Games"&&when(group){
     "Puzzle & Logic"->listOf("puzzle","sudoku","minesweeper","nonogram","jigsaw","2048","logic","kakuro","brain").any{it in legacy}
     "Board & Strategy"->listOf("chess","strategy","board","checkers","othello","reversi","go game").any{it in legacy}
     "Geography & Trivia"->listOf("geography","map","worldle","globle","seterra","trivia","quiz","flagle","country").any{it in legacy}
     "Word & Quiz"->listOf("word","quiz","crossword","spelling","nerdle","mathler","wordle").any{it in legacy}
     "Casual & Arcade"->listOf("casual","arcade","gamepix","miniclip","2048","alchemy","tetris","dino","runner").any{it in legacy}
     "Learning Games"->listOf("learning","math","educational","arcademics","coolmath","toy theater","abcya","school").any{it in legacy}
     "Game Platforms"->listOf("platform","itch.io","crazygames","poki","armor games","kongregate","y8","kizi","friv").any{it in legacy}
     else->false
    })
   }
  }
  categories.forEach{group->
   val count=entries.count{it.category in gameCategories&&belongs(it,group)}
   val labelText=if(group=="Saved Games")group+"  ·  "+savedUrls().count{url->entries.any{it.url==url&&it.category in gameCategories}} else group+"  ·  "+count
   val item=button(labelText,group==selected){
    selected=group;prefs.edit().putString("games_category",selected).apply()
    renderGames(search.text.toString())
   }
   categoryButtons[group]=item
   item.setOnFocusChangeListener{view,focused->view.background=box(if(focused)Color.rgb(18,94,121) else if(group==selected)Color.rgb(12,76,101) else Color.rgb(14,27,44))}
   side.addView(item,LinearLayout.LayoutParams(if(resources.configuration.screenWidthDp>=900)196 else 164,47).apply{bottomMargin=5})
  }
  val sideScroll=ScrollView(this).apply{isFocusable=false}
  sideScroll.addView(side)
  body.addView(sideScroll,LinearLayout.LayoutParams(if(resources.configuration.screenWidthDp>=900)210 else 176,-1))
  val results=scrollList(body)
  renderGames = { raw ->
   val q=raw.trim().lowercase()
   val tokens=q.split(Regex("\\s+")).filter{it.isNotBlank()}
   val found=entries.filter{it.category in gameCategories&&belongs(it,selected)&&tokens.all{token->(it.name+" "+it.description+" "+it.category+" "+it.url).contains(token)}}
   fun score(e:Entry):Int{
    val name=e.name.lowercase();val category=e.category.lowercase();val description=e.description.lowercase();val url=e.url.lowercase()
    var total=0
    tokens.forEach{token->if(name.contains(token))total+=14;if(category.contains(token))total+=9;if(description.contains(token))total+=5;if(url.contains(token))total+=2}
    if(q.isNotBlank()&&name==q)total+=30 else if(q.isNotBlank()&&name.startsWith(q))total+=18
    return total
   }
   val ordered=if(tokens.isEmpty())found.sortedBy{it.name.lowercase()} else found.sortedWith(compareByDescending<Entry>{score(it)}.thenBy{it.name.lowercase()})
   results.removeAllViews()
   categoryButtons.forEach{(group,view)->view.background=box(if(group==selected)Color.rgb(12,76,101) else Color.rgb(14,27,44))}
   quickButtons.forEach{(group,view)->view.background=box(if(group==selected)Color.rgb(12,76,101) else Color.rgb(14,27,44))}
   results.addView(label(ordered.size.toString()+" MATCHING GAMES  •  "+selected.uppercase(),12f,cyan,true))
   results.addView(label("Search checks every word across game names, descriptions, genres and website addresses. Saved Games is stored locally on this TV.",10f,muted),LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=8})
   if(ordered.isEmpty()){
    results.addView(label(if(selected=="Saved Games")"No saved games yet. Use SAVE on any game listing to add it here." else "No games matched every search word. Try a shorter search or choose another genre.",14f,muted),LinearLayout.LayoutParams(-1,-2).apply{topMargin=12})
    results.addView(button("SHOW ALL GAMES"){selected="All Games";prefs.edit().putString("games_category",selected).apply();search.setText("")},LinearLayout.LayoutParams(-1,46).apply{topMargin=8})
   }else ordered.forEach{entryCard(results,it)}
  }
  search.addTextChangedListener(object:TextWatcher{
   override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){}
   override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){renderGames(s.toString())}
   override fun afterTextChanged(e:Editable?){}
  })
  renderGames("")
 }
  private fun relevanceScore(e:Entry,query:String):Int{
  val q=query.trim().lowercase()
  if(q.isBlank())return 0
  val tokens=q.split(Regex("\\s+")).filter{it.isNotBlank()}
  val name=e.name.lowercase();val category=e.category.lowercase();val description=e.description.lowercase();val url=e.url.lowercase()
  val all="$name $category $description $url"
  if(tokens.any{!all.contains(it)})return -1
  var score=0
  tokens.forEach{token->if(name.contains(token))score+=12;if(category.contains(token))score+=8;if(description.contains(token))score+=5;if(url.contains(token))score+=2}
  if(name==q)score+=30 else if(name.startsWith(q))score+=18 else if(name.contains(q))score+=12
  if(description.contains(q))score+=8
  return score
 }
private fun webverse(){
  clear("WEBVERSE  /  DISCOVERY ENGINE","Discover resources by purpose, search by name or task, and keep useful destinations in Favourites and Recently Opened.")
  card("HOW TO USE WEBVERSE","Choose a collection on the left, search by a tool name or what you want to do, then open a site in your TV browser. Save useful sites to Favourites. Recently Opened shows the latest destinations launched from this app.","QUICK GUIDE")
  card("WEBVERSE • 450 DESTINATIONS",entries.size.toString()+" curated destinations across learning, science, coding, AI, design, video, thumbnails, animation, business, productivity and games. Use the access filter to distinguish fully free listings from free tiers or variable terms.","LIBRARY STATUS")
  card("SMART DISCOVERY","Search by a tool name, website, subject or task. Results are ranked by relevance, grouped by purpose, and can be saved to Favourites or reopened from your history.","SEARCH ENGINE")
  val search=searchField("Search by name, topic or task — e.g. make a thumbnail")
  content.addView(search,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=8})
  if(pendingWebverseQuery.isNotBlank()){search.setText(pendingWebverseQuery);search.setSelection(search.text.length);pendingWebverseQuery=""}
  val taskScroll=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;overScrollMode=android.view.View.OVER_SCROLL_NEVER}
  val taskRow=LinearLayout(this).apply{orientation=0}
  listOf("Make a thumbnail" to "thumbnail","Edit a video" to "video","Create animation" to "animation","Learn coding" to "coding","Study science" to "science","Plan a business" to "business").forEach{(title,query)->
   taskRow.addView(button(title){search.setText(query);search.setSelection(search.text.length)},LinearLayout.LayoutParams(-2,42).apply{rightMargin=7})
  }
  taskScroll.addView(taskRow)
  content.addView(taskScroll,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=6})
  var accessFilter=prefs.getString("webverse_access_filter","All Access")?.takeIf{it in setOf("All Access","Free","Free tier / varies")} ?: "All Access"
  var renderDirectory:((String)->Unit)? = null
  val filterScroll=HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;overScrollMode=android.view.View.OVER_SCROLL_NEVER}
  val filterRow=LinearLayout(this).apply{orientation=0}
  val filterButtons=linkedMapOf<String,TextView>()
  listOf("All Access","Free","Free tier / varies").forEach{filter->
   val chip=button(filter,filter==accessFilter){
    accessFilter=filter
    prefs.edit().putString("webverse_access_filter",accessFilter).apply()
    filterButtons.forEach{(key,view)->view.background=box(if(key==accessFilter)Color.rgb(12,76,101) else Color.rgb(14,27,44))}
    renderDirectory?.invoke(search.text.toString())
   }
   chip.setOnFocusChangeListener{view,focused->view.background=box(if(focused)Color.rgb(18,94,121) else if(filter==accessFilter)Color.rgb(12,76,101) else Color.rgb(14,27,44))}
   filterButtons[filter]=chip
   filterRow.addView(chip,LinearLayout.LayoutParams(-2,40).apply{rightMargin=7})
  }
  filterScroll.addView(filterRow)
  content.addView(filterScroll,LinearLayout.LayoutParams(-1,44).apply{bottomMargin=8})
  val body=LinearLayout(this).apply{orientation=0}
  content.addView(body,LinearLayout.LayoutParams(-1,(resources.configuration.screenHeightDp-235).coerceAtLeast(320)))
  val categories=listOf("All Websites","Favourites","Recently Opened","Student Learning","Science & Experiments","Maths & Practice","Reading & English","Coding & AI","Design & Editing","Video & Editing","Thumbnails & Graphics","Script & Planning","Creator Tools","Business & Crafts","Geography & History","Games & Puzzles","AI & Research","Robotics & Electronics","3D & Animation","Audio & Music","Productivity & Planning","Other Resources")
  var selected=prefs.getString("webverse_collection","All Websites")?.takeIf{it in categories} ?: "All Websites"
  val categoryButtons=linkedMapOf<String,TextView>()
  val side=LinearLayout(this).apply{orientation=1}
  side.addView(label("DISCOVER BY PURPOSE",10f,cyan,true),LinearLayout.LayoutParams(-1,34))
  categories.forEach{c->
   val item=button(c,c==selected){
    selected=c
    prefs.edit().putString("webverse_collection",selected).apply()
    categoryButtons.forEach{(key,view)->view.background=box(if(key==selected)Color.rgb(12,76,101) else Color.rgb(14,27,44))}
    renderDirectory?.invoke(search.text.toString())
   }
   item.setOnFocusChangeListener{view,focused->view.background=box(if(focused)Color.rgb(18,94,121) else if(c==selected)Color.rgb(12,76,101) else Color.rgb(14,27,44))}
   categoryButtons[c]=item
   side.addView(item,LinearLayout.LayoutParams(if(resources.configuration.screenWidthDp>=900)190 else 158,48).apply{bottomMargin=5})
  }
  val sideScroll=ScrollView(this).apply{isFocusable=false}
  sideScroll.addView(side)
  body.addView(sideScroll,LinearLayout.LayoutParams(if(resources.configuration.screenWidthDp>=900)202 else 168,-1))
  val results=scrollList(body)
  fun belongs(e:Entry,group:String):Boolean{
   val hay=(e.name+" "+e.description+" "+e.category).lowercase()
   return when(group){
    "All Websites"->true
    "Favourites"->e.url in savedUrls()
    "Recently Opened"->e.url in recentUrls()
    "Student Learning"->e.category in listOf("Study","Science","Maths","English","Books","Social Studies","History","Geography")
    "Science & Experiments"->e.category=="Science"||listOf("experiment","simulation","physics","chemistry","biology").any{it in hay}
    "Maths & Practice"->e.category=="Maths"||listOf("math","algebra","geometry","arithmetic").any{it in hay}
    "Reading & English"->e.category in listOf("English","Books")||listOf("reading","grammar","writing","literature","dictionary").any{it in hay}
    "Coding & AI"->e.category=="Coding"||listOf("artificial intelligence","machine learning","code","programming","developer","github").any{it in hay}
    "Design & Editing"->e.category=="Design"||listOf("photo","image editor","video editor","design","3d","graphic","vector").any{it in hay}
    "Video & Editing"->e.category=="Creator Tools"||listOf("video editor","video editing","edit videos","audio editor","davinci","audacity").any{it in hay}
    "Thumbnails & Graphics"->e.category=="Design"||listOf("thumbnail","graphic","photo editor","image editor","fonts","graphics").any{it in hay}
    "Script & Planning"->listOf("script","story","planning","creator academy","content creator","audio library").any{it in hay}
    "Creator Tools"->e.category in listOf("Creator Tools","Design")||listOf("thumbnail","script","animation","video","creator","youtube","audio","presentation").any{it in hay}
    "Business & Crafts"->e.category=="Business & Crafts"||listOf("business","craft","candle","shop","entrepreneur","invoice","marketing","small business").any{it in hay}
    "Geography & History"->e.category in listOf("Geography","History","Social Studies")||listOf("map","country","history","culture","geography").any{it in hay}
    "Games & Puzzles"->e.category in listOf("Games","Geography & Trivia","Learning Games","Word & Quiz","Casual & Arcade","Puzzle & Logic","Board & Strategy","Game Platforms")
    "AI & Research"->listOf("artificial intelligence","machine learning","ai model","research","dataset","academic","arxiv","hugging face").any{it in hay}
    "Robotics & Electronics"->listOf("robot","arduino","raspberry pi","electronics","circuit","esp32","microcontroller").any{it in hay}
    "3D & Animation"->listOf("3d","animation","blender","model","rigging","render","sprite").any{it in hay}
    "Audio & Music"->listOf("audio","music","sound","podcast","voice","recording","midi").any{it in hay}
    "Productivity & Planning"->listOf("productivity","planning","task","notes","calendar","mind map","whiteboard","timer").any{it in hay}
    "Other Resources"->e.category !in listOf("Study","Science","Maths","English","Books","Social Studies","History","Geography","Coding","Design","Creator Tools","Business & Crafts","Games","Geography & Trivia","Learning Games","Word & Quiz","Casual & Arcade","Puzzle & Logic","Board & Strategy","Game Platforms")
    else->true
   }
  }
  renderDirectory = { q ->
   results.removeAllViews()
   val found=entries.filter{belongs(it,selected)&&(q.isBlank()||relevanceScore(it,q)>=0)&&(accessFilter=="All Access"||(accessFilter=="Free"&&it.pricing.equals("Free",true))||(accessFilter=="Free tier / varies"&&!it.pricing.equals("Free",true)))}
   val ordered=when{selected=="Recently Opened"->found.sortedBy{val i=recentUrls().indexOf(it.url);if(i<0)Int.MAX_VALUE else i};q.isNotBlank()->found.sortedByDescending{relevanceScore(it,q)};else->found.sortedBy{it.name.lowercase()}}
   results.addView(label(ordered.size.toString()+" MATCHING DESTINATIONS  •  "+selected.uppercase()+"  •  "+accessFilter.uppercase(),12f,cyan,true))
   results.addView(label(when(selected){
    "Favourites"->"Your saved destinations on this device."
    "Recently Opened"->"Latest websites opened from J.A.R.V.I.S. MAX."
    "Creator Tools","Video & Editing","Thumbnails & Graphics","Script & Planning"->"Resources for making and editing videos, graphics, thumbnails and creator content. Check each listing for free-plan limits and account requirements."
    "Business & Crafts"->"Discovery resources for planning, design and small-business work. Check each site's pricing and terms."
    else->"Purpose-based matches from the bundled catalogue. Search also checks descriptions and website addresses."
   },10f,muted))
   if(ordered.isEmpty())results.addView(label("Nothing matched this collection. Try a broader search or another purpose.",14f,muted))
   ordered.forEach{entryCard(results,it)}
  }
  search.addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){renderDirectory?.invoke(s.toString())};override fun afterTextChanged(e:Editable?){}})
  renderDirectory?.invoke("")
 }
 private fun entryCard(parent:LinearLayout,e:Entry){
  val v=LinearLayout(this).apply{orientation=1;setPadding(16,14,16,14);background=box(Color.rgb(15,30,48));contentDescription=e.name+"; "+e.category+"; "+e.pricing}
  val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
  row.addView(label(e.name,16f,Color.rgb(220,245,255),true),LinearLayout.LayoutParams(0,-2,1f))
  val price=TextView(this).apply{text=e.pricing.uppercase();textSize=8f;typeface=Typeface.DEFAULT_BOLD;setTextColor(if(e.pricing.equals("Free",true))Color.rgb(140,226,190) else Color.rgb(255,205,130));setPadding(8,5,8,5);background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(Color.rgb(17,49,57),Color.rgb(18,37,52))).apply{cornerRadius=14f}}
  row.addView(price);v.addView(row)
  v.addView(label(e.category+"  •  "+e.description,12f,muted),LinearLayout.LayoutParams(-1,-2).apply{topMargin=5})
  v.addView(label(Uri.parse(e.url).host.orEmpty()+"  •  Pricing and access can change; check the destination before relying on a feature.",10f,Color.rgb(112,151,174)),LinearLayout.LayoutParams(-1,-2).apply{topMargin=5})
  val actions=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL}
  lateinit var saveButton:TextView
  saveButton=button(if(e.url in savedUrls())"★ SAVED" else "☆ SAVE"){toggleSaved(e.url);saveButton.text=if(e.url in savedUrls())"★ SAVED" else "☆ SAVE";Toast.makeText(this,if(e.url in savedUrls())"Saved to Favourites" else "Removed from Favourites",Toast.LENGTH_SHORT).show()}
  actions.addView(saveButton,LinearLayout.LayoutParams(0,46,1f).apply{rightMargin=8;topMargin=9})
  actions.addView(button("OPEN WEBSITE  ↗"){openEntry(e)},LinearLayout.LayoutParams(0,46,1.4f).apply{topMargin=9})
  v.addView(actions)
  parent.addView(v,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=9})
 }
 private fun remote(){
  clear("DEVICE REMOTE","Use a phone, tablet, laptop or other browser-enabled device as a wireless controller for J.A.R.V.I.S. MAX.")
  if(server==null){code=java.security.SecureRandom().nextInt(900000).plus(100000).toString();server=RemoteServer(this,code){action,x,y->runOnUiThread{if(action in setOf("HOME","STUDY","GAMES","WEBVERSE","REMOTE","VOICE","COMMAND","SETTINGS","BACK"))open(action)else remoteInput(action,x,y)}};if(server?.start()!=true){server=null;card("REMOTE UNAVAILABLE","The local server could not start. Check that Wi-Fi is enabled and retry.","ERROR");content.addView(button("RETRY CONNECTION"){remote()});return}}
  val address="https://"+RemoteServer.ip()+":8765/"
  card("01  •  OPEN ON ANY DEVICE",address,"LOCAL NETWORK")
  content.addView(button("COPY ADDRESS",true){try{(getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("J.A.R.V.I.S. Device Remote",address));Toast.makeText(this,"Remote address copied",Toast.LENGTH_SHORT).show()}catch(_:Exception){Toast.makeText(this,"Could not copy address",Toast.LENGTH_SHORT).show()}})
  card("02  •  PAIRING CODE",code,"PRIVATE • SIX DIGITS")
  card("03  •  CONNECT","Keep this app open on the TV. On your tablet, open the HTTPS address, accept the local self-signed certificate warning on your trusted Wi-Fi, then enter the six-digit code. Camera gesture mode runs on the tablet.","START HERE")
  card("SUPPORTED CONTROLLERS","Phones • tablets • laptops • desktop computers • any modern browser on the same local Wi-Fi. Camera gestures require HTTPS and camera permission.","MULTI-DEVICE")
  card("WHAT IT CONTROLS","Navigate J.A.R.V.I.S. sections, use the directional pad, select focused tiles and use the touchpad pointer where the TV supports pointer input.","IN-APP CONTROL")
  card("IMPORTANT LIMITS","This is not a universal TV remote. It controls J.A.R.V.I.S. only. The HTTPS local server uses a temporary self-signed certificate; accept the browser warning only on your own trusted Wi-Fi. Never expose port 8765 to the internet.","LOCAL NETWORK")
  content.addView(button("REVOKE CODE & STOP REMOTE"){server?.stopServer();server=null;code="";remote()})
 }
 private fun voice(){
  clear("VOICE CONTROL","Speak in English (India) to navigate. Keep the app in the foreground and ensure the TV or connected microphone is capturing audio.")
  val status=label("VOICE STARTING…",14f,Color.rgb(151,235,196),true)
  voiceStatusText=status
  content.addView(status,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=12})
  card("HOW IT WORKS","Voice listens for short navigation commands while this app is in the foreground. It does not run as a hidden background recorder. Leaving the app pauses recognition; returning to J.A.R.V.I.S. resumes it if enabled.","MICROPHONE")
  card("SAY A COMMAND","Try “open games”, “open study centre”, “open Webverse”, “open science”, “open settings”, “go home” or “stop listening”.","COMMANDS")
  card("VOICE TROUBLESHOOTING","If LISTENING never appears, check microphone permission and connect a supported microphone. If it listens but hears nothing, check the TV microphone mute/input and Android speech-recognition service. Some TV remotes have no microphone.","DEVICE CHECK")
  content.addView(button(if(voiceEnabled)"PAUSE AUTOMATIC LISTENING" else "RESUME AUTOMATIC LISTENING"){toggleVoice()})
  content.addView(button("START LISTENING NOW"){if(android.os.Build.VERSION.SDK_INT>=23&&!hasMicPermission())requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO),90)else{voiceEnabled=true;prefs.edit().putBoolean("voice_enabled",true).apply();setVoiceStatus("VOICE STARTING • Speak a command after the listening indicator appears.");startVoiceLoop()}})
  section("TEXT COMMAND FALLBACK  /  WORKS WITHOUT SPEECH SERVICE")
  val typed=searchField("Type a command, e.g. open games or search Webverse for science")
  content.addView(typed,LinearLayout.LayoutParams(-1,48).apply{topMargin=6;bottomMargin=6})
  content.addView(button("RUN TEXT COMMAND"){val phrase=typed.text.toString().trim();if(phrase.isBlank())Toast.makeText(this,"Type a command first.",Toast.LENGTH_SHORT).show() else handleVoicePhrase(phrase)},LinearLayout.LayoutParams(-1,46))
  card("SPEECH SERVICE NOTE","Android speech recognition is still required for microphone input. Text commands work without it. Spoken replies use Android TextToSpeech when available.","HONEST LIMITATION")

  if(!voiceEnabled)setVoiceStatus("VOICE PAUSED • Microphone listening is off.")
  else if(!hasMicPermission())setVoiceStatus("MICROPHONE PERMISSION NEEDED • Allow microphone access when Android asks.")
  else if(!SpeechRecognizer.isRecognitionAvailable(this))setVoiceStatus("VOICE SERVICE UNAVAILABLE • Enable a compatible speech-recognition service on this TV.")
  else if(voiceListening)setVoiceStatus("● LISTENING • Say a section name or command.")
  else setVoiceStatus("VOICE READY • Waiting for the speech service.")
 }

 private fun assistantChat(){
  clear("J.A.R.V.I.S. CHAT  /  OFFLINE HELPER","Ask about the app, science, space, computing, robotics, maths or simple calculations.")
  card("ABOUT THIS MODE","This is a lightweight offline assistant with expanded study knowledge and simple arithmetic. It is not a full generative AI model and does not need a paid API.","LOCAL MODE")
  val transcript=LinearLayout(this).apply{orientation=1}
  val scroll=ScrollView(this).apply{addView(transcript)}
  content.addView(scroll,LinearLayout.LayoutParams(-1,0,1f).apply{bottomMargin=8})
  fun addLine(who:String,message:String){
   transcript.addView(label(who,10f,cyan,true))
   transcript.addView(label(message,13f,Color.WHITE),LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=10})
   scroll.post{scroll.fullScroll(android.view.View.FOCUS_DOWN)}
  }
  addLine("J.A.R.V.I.S.","Hello. I can explain app features, answer more science, space and computing questions, and solve simple sums. Try: What is a GPU? Explain the water cycle. What is an orbit? Calculate 48 × 12.")
  val input=searchField("Ask J.A.R.V.I.S. a question…")
  content.addView(input,LinearLayout.LayoutParams(-1,48).apply{bottomMargin=6})
  content.addView(button("SEND MESSAGE"){val q=input.text.toString().trim();if(q.isNotBlank()){addLine("YOU",q);val answer=AssistantEngine.reply(q);addLine("J.A.R.V.I.S.",answer);speakResponse(answer);input.setText("")}},LinearLayout.LayoutParams(-1,46))
  content.addView(button("CLEAR CHAT"){assistantChat()},LinearLayout.LayoutParams(-1,42).apply{topMargin=6})
 }
 private fun command(){
  clear("COMMAND CENTRE","A live overview of app features, local library activity and connection status, with useful shortcuts.")
  card("BUILD & VERSION","J.A.R.V.I.S. MAX V31.0 • Android TV / Google TV app • versionCode 31.","APPLICATION")
  card("WEBVERSE LIBRARY",entries.size.toString()+" bundled website destinations. Search, category filters, favourites and recent history are available. This is not yet a 2,000+ catalogue.","DIRECTORY")
  card("SAVED RESOURCES",savedUrls().size.toString()+" favourites stored locally on this TV. Open Webverse or Study Centre to manage them.","PERSONAL")
  card("RECENT DESTINATIONS",recentUrls().size.toString()+" recently opened websites stored locally.","HISTORY")
  card("DEVICE REMOTE",if(server!=null)"ACTIVE • local server on port 8765 • address http://"+RemoteServer.ip()+":8765/" else "STOPPED • open Device Remote to start the local browser controller.","NETWORK")
  card("VOICE ASSISTANT",when{!voiceEnabled->"PAUSED • press Resume in Voice to enable listening.";!hasMicPermission()->"WAITING FOR MICROPHONE PERMISSION.";!SpeechRecognizer.isRecognitionAvailable(this)->"NO COMPATIBLE SPEECH SERVICE DETECTED ON THIS DEVICE.";voiceListening->"LISTENING • foreground voice navigation is active.";else->"ENABLED • waiting for speech service."},"VOICE")
  card("NATIVE MINI-GAMES","Thirteen built-in offline games: Tic-Tac-Toe, Memory Match, Science Quiz, 2048, Simon Sequence, Math Sprint, Word Scramble, Reaction Test, Space Dodger, Connect Four, Word Hangman, Space Quiz and Number Hunt.","GAMES")
  content.addView(button("OPEN FIRST THREE OFFLINE MINI-GAMES"){startActivity(Intent(this,MiniGamesActivity::class.java))},LinearLayout.LayoutParams(-1,46))
  content.addView(button("OPEN TEN MORE OFFLINE GAMES"){startActivity(Intent(this,MoreGamesActivity::class.java))},LinearLayout.LayoutParams(-1,46))
  content.addView(button("OPEN OFFLINE ASSISTANT CHAT"){assistantChat()},LinearLayout.LayoutParams(-1,46).apply{topMargin=6})

  card("TV INPUT","D-pad navigation and OK/Back are supported. Touchpad pointer injection depends on TV firmware. Camera gestures are processed by the paired tablet browser and send only gesture commands to this app.","REMOTE INPUT")
  card("WHAT IS NOT INCLUDED","No cloud AI provider is configured. Camera hand tracking runs locally on the paired tablet browser; it does not upload camera video. Universal TV power, volume and channel control are not included.","SCOPE")
  section("QUICK ACTIONS")
  val actions=LinearLayout(this).apply{orientation=0}
  listOf("DEVICE REMOTE" to "REMOTE","VOICE" to "VOICE","WEBVERSE" to "WEBVERSE","SETTINGS" to "SETTINGS").forEach{(title,target)->actions.addView(button(title){open(target)},LinearLayout.LayoutParams(0,48,1f).apply{rightMargin=6})}
  content.addView(actions)
 }

 private data class ScienceStory(val title:String,val link:String,val summary:String,val published:String,val source:String)
 private fun scienceResearch(){
  clear("SCIENCE RESEARCH  /  NASA & SPACE UPDATES","A live reading desk for science, astronomy, missions and discoveries. Stories are fetched from official NASA and NASA JPL feeds; J.A.R.V.I.S. does not invent headlines.")
  card("LIVE SOURCE FEEDS","NASA Science • NASA News • NASA Jet Propulsion Laboratory. Internet access is required. Updates are fetched when you open this page and when you press refresh; publishers control when new stories appear.","OFFICIAL FEEDS")
  val status=label("Checking NASA feeds…",12f,Color.rgb(151,235,196),true)
  content.addView(status,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=8})
  val results=LinearLayout(this).apply{orientation=1}
  content.addView(results,LinearLayout.LayoutParams(-1,-2))
  fun refresh(){
   status.text="CONNECTING • Fetching the latest published stories…"
   results.removeAllViews()
   results.addView(label("Loading official feed entries. This can take a few seconds on a TV connection.",12f,muted))
   Thread {
    val stories=mutableListOf<ScienceStory>()
    val feeds=listOf(Triple("NASA SCIENCE","https://science.nasa.gov/feed/","science.nasa.gov"),Triple("NASA NEWS","https://www.nasa.gov/feed/","www.nasa.gov"),Triple("NASA JPL","https://www.jpl.nasa.gov/feeds/news/","www.jpl.nasa.gov"))
    var failures=0
    feeds.forEach{(source,url,host)->
     try{
      val connection=(java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply{
       requestMethod="GET";connectTimeout=9000;readTimeout=12000;setRequestProperty("User-Agent","JARVIS-MAX-ScienceResearch/20.0");setRequestProperty("Accept","application/rss+xml, application/atom+xml, application/xml, text/xml")
      }
      try{
       if(connection.responseCode !in 200..299)throw java.io.IOException("Feed HTTP "+connection.responseCode)
       val xml=connection.inputStream.bufferedReader(Charsets.UTF_8).use{it.readText().take(2_000_000)}
       val factory=javax.xml.parsers.DocumentBuilderFactory.newInstance()
       try{factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);factory.setFeature("http://xml.org/sax/features/external-general-entities",false);factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);factory.isXIncludeAware=false;factory.isExpandEntityReferences=false}catch(_:Exception){}
       val doc=factory.newDocumentBuilder().parse(org.xml.sax.InputSource(java.io.StringReader(xml)))
       val nodes=doc.getElementsByTagName("item")
       val list=if(nodes.length>0)nodes else doc.getElementsByTagName("entry")
       for(i in 0 until minOf(list.length,12)){
        val node=list.item(i)
        fun field(tag:String)=node.childNodes.let{children->(0 until children.length).map{children.item(it)}.firstOrNull{it.nodeName.substringAfter(":").equals(tag,true)}?.textContent?.trim().orEmpty()}
        val title=field("title").replace(Regex("\\s+")," ").take(180)
        val rawLink=field("link")
        val atomLink=if(rawLink.isBlank())(0 until node.childNodes.length).map{node.childNodes.item(it)}.firstOrNull{it.nodeName.substringAfter(":")=="link"}?.attributes?.getNamedItem("href")?.nodeValue.orEmpty() else rawLink
        val parsed=android.net.Uri.parse(atomLink)
        val valid=parsed.scheme=="https"&&(parsed.host?.endsWith("nasa.gov")==true||parsed.host?.endsWith("jpl.nasa.gov")==true)
        val summary=field("description").ifBlank{field("summary")}.replace(Regex("<[^>]*>")," ").replace("&nbsp;"," ").replace("&amp;","&").replace(Regex("\\s+")," ").take(260)
        if(title.isNotBlank()&&valid)stories.add(ScienceStory(title,atomLink,summary,field("pubDate").ifBlank{field("published")}.ifBlank{field("updated")},source))
       }
      }finally{connection.disconnect()}
     }catch(_:Exception){failures++}
    }
    val unique=stories.distinctBy{it.link}.take(24)
    runOnUiThread{
     if(isFinishing)return@runOnUiThread
     results.removeAllViews()
     if(unique.isEmpty()){
      status.text="COULD NOT LOAD • Check the TV internet connection and try again."
      results.addView(label("No feed entries could be loaded. The source links below still open NASA directly.",13f,muted))
     }else{
      val now=java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a",java.util.Locale.getDefault()).format(java.util.Date())
      prefs.edit().putString("science_last_refresh",now).apply()
      status.text="UPDATED $now  •  ${unique.size} STORIES"+if(failures>0)"  •  SOME FEEDS UNAVAILABLE" else "  •  ALL FEEDS RESPONDED"
      unique.forEach{story->
       card(story.title,story.summary.ifBlank{"Open the original NASA story to read the full report."}+"\n\n"+story.published+"\nSOURCE: "+story.source,"NASA UPDATE")
       val actions=LinearLayout(this).apply{orientation=0}
       actions.addView(button("READ STORY  ↗"){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(story.link)))}catch(_:Exception){Toast.makeText(this,"No browser is available.",Toast.LENGTH_SHORT).show()}},LinearLayout.LayoutParams(0,44,1f).apply{rightMargin=6})
       actions.addView(button(if(isResearchSaved(story.link))"SAVED ✓" else "☆ SAVE"){saveResearch(story);Toast.makeText(this,if(isResearchSaved(story.link))"Research item saved on this TV." else "Saved.",Toast.LENGTH_SHORT).show();scienceResearch()},LinearLayout.LayoutParams(0,44,1f))
       results.addView(actions,LinearLayout.LayoutParams(-1,44).apply{bottomMargin=10})
      }
     }
    }
   }.start()
  }
  content.addView(button("↻  REFRESH NASA UPDATES",true){refresh()},LinearLayout.LayoutParams(-1,48).apply{bottomMargin=12})
  renderSavedResearch()
  section("OFFICIAL RESEARCH SOURCES")
  content.addView(button("NASA SCIENCE  ↗"){startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://science.nasa.gov/")))})
  content.addView(button("NASA NEWS  ↗"){startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.nasa.gov/news/")))})
  content.addView(button("NASA JPL  ↗"){startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.jpl.nasa.gov/news/")))})
  card("EDITORIAL NOTE","J.A.R.V.I.S. MAX displays headlines and short feed summaries supplied by NASA/JPL. It links to original articles for full context. It is an automated feed reader, not a NASA service, and does not claim NASA endorsement.","TRANSPARENCY")
  refresh()
 }
 private fun savedResearch():JSONArray=try{JSONArray(prefs.getString("saved_science_research","[]")?: "[]")}catch(_:Exception){JSONArray()}
 private fun isResearchSaved(link:String):Boolean{val a=savedResearch();return (0 until a.length()).any{a.optJSONObject(it)?.optString("link")==link}}
 private fun saveResearch(story:ScienceStory){
  val a=savedResearch()
  val index=(0 until a.length()).firstOrNull{a.optJSONObject(it)?.optString("link")==story.link}
  if(index!=null){val rebuilt=JSONArray();for(i in 0 until a.length())if(i!=index)rebuilt.put(a.getJSONObject(i));prefs.edit().putString("saved_science_research",rebuilt.toString()).apply();return}
  val item=org.json.JSONObject().put("title",story.title).put("link",story.link).put("summary",story.summary).put("published",story.published).put("source",story.source)
  a.put(item);prefs.edit().putString("saved_science_research",a.toString()).apply()
 }
 private fun renderSavedResearch(){
  section("MY SAVED RESEARCH  /  STORED ON THIS TV")
  val items=savedResearch()
  if(items.length()==0){card("YOUR READING LIST IS EMPTY","Use ☆ SAVE beside any NASA story to keep it here for later. Saved links remain on this device and open the original publisher page.","PERSONAL LIBRARY");return}
  card("SAVED ITEMS",items.length().toString()+" NASA/JPL stories saved locally on this device.","PERSONAL LIBRARY")
  for(i in 0 until items.length()){
   val item=items.optJSONObject(i)?:continue
   val title=item.optString("title","NASA research")
   val link=item.optString("link","")
   card(title,item.optString("summary","")+"\n\n"+item.optString("published","")+"\nSOURCE: "+item.optString("source","NASA"),"SAVED RESEARCH")
   val actions=LinearLayout(this).apply{orientation=0}
   actions.addView(button("OPEN ORIGINAL  ↗"){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(link)))}catch(_:Exception){Toast.makeText(this,"No browser is available.",Toast.LENGTH_SHORT).show()}},LinearLayout.LayoutParams(0,44,1f).apply{rightMargin=6})
   actions.addView(button("REMOVE"){saveResearch(ScienceStory(title,link,"","",""));scienceResearch()},LinearLayout.LayoutParams(0,44,1f))
   content.addView(actions,LinearLayout.LayoutParams(-1,44).apply{bottomMargin=9})
  }
 }

 private fun about(){
  clear("ABOUT  /  THE CREATOR","Meet the creator behind this J.A.R.V.I.S. MAX gaming and learning workspace.")
  card("AKSHAT ARORA","Creator of J.A.R.V.I.S. MAX. A student builder exploring games, software, AI, science, creative tools and practical technology projects.","PROFILE")
  section("INTERESTS & CURIOSITY")
  card("SCIENCE & SPACE","Exploring physics, mathematics, science discoveries, astronomy, planets, missions and the wider universe.","INTEREST")
  card("CODING, AI & TECHNOLOGY","Interested in software, artificial intelligence, automation, useful websites and creating tools that solve real problems.","INTEREST")
  card("ROBOTICS & MAKING","Enjoys planning hands-on builds, experimenting with components and learning how hardware and software work together.","INTEREST")
  card("GAMES & CREATIVE WORK","Enjoys games, digital creativity, storytelling, video ideas and designing polished interfaces.","INTEREST")
  section("PROJECTS & BUILDER MINDSET")
  card("J.A.R.V.I.S. MAX","A personal Android TV workspace bringing study resources, games, Webverse discovery, device controls and a NASA-powered Science Research desk together.","PROJECT")
  card("WEBVERSE","A growing directory concept for useful websites across learning, creative work, coding and everyday projects.","PROJECT")
  card("ASTRA & ROVER-X","Ideas exploring personal AI assistance and a budget-friendly student robotics build.","PROJECT")
  card("PROFILE PRIVACY","This page describes interests and projects shared in the project context. It leaves out private contact details, school information and other personal identifiers.","PRIVACY")
 }

 private fun settings(){
  clear("SYSTEM SETTINGS","Personal controls for local search, saved Webverse data, voice privacy and connected features.")
  card("TV COMPATIBILITY","Targets Android TV and Google TV devices with Leanback launcher support and D-pad navigation, including compatible Xiaomi Mi TV models. Exact TV firmware and hardware still need physical testing.","ANDROID TV")
  card("INTERFACE","V31.0 Final Candidate System Edition refines the dark interface with red highlights and restrained electric-blue details.")
  card("LOCAL WEBVERSE DATA",savedUrls().size.toString()+" saved favourites • "+recentUrls().size.toString()+" recent destinations. This data stays in this app's local storage.","ON THIS DEVICE")
  card("VOICE PRIVACY","Microphone recognition runs only while the app is in the foreground and automatic listening is enabled. Pause it at any time from Voice. Android microphone permission is required.")
  card("SMART COMMAND SEARCH","Matches workspace names and the bundled catalogue locally. It is a lightweight search assistant, not a generative AI model; no cloud provider or API key is configured.")
  card("PERMANENT TV APK DOWNLOAD","This direct address always points to the newest published J.A.R.V.I.S. MAX release: https://github.com/akshat982/Jarvis-tv/releases/latest/download/JARVIS-MAX-latest.apk. The same link is kept for V17, V18, V19, V20 and later versions.","STABLE LINK")
  card("AUTOMATIC UPDATE CHECK","J.A.R.V.I.S. checks GitHub Releases when the app opens and can notify you when a newer APK is published. Android still asks you to confirm installation.","UPDATE CENTRE")
  content.addView(button("CHECK FOR UPDATES NOW"){UpdateChecker.check(this,true)})
  content.addView(button("DOWNLOAD LATEST TV APK"){UpdateChecker.downloadLatest(this)})
    card("DEVICE REMOTE","Browser controllers work over the same trusted local Wi-Fi. They control J.A.R.V.I.S. only, not TV system functions.")
  content.addView(button(if(voiceEnabled)"PAUSE VOICE ASSISTANT" else "ENABLE VOICE ASSISTANT"){toggleVoice();settings()})
  content.addView(button("CLEAR WEBVERSE FAVOURITES & HISTORY"){
   android.app.AlertDialog.Builder(this)
    .setTitle("Clear saved Webverse data?")
    .setMessage("This removes saved favourites, recently opened destinations and the remembered Webverse collection/access filters from this device. It does not delete the catalogue or change microphone settings.")
    .setNegativeButton("CANCEL",null)
    .setPositiveButton("CLEAR DATA"){_,_->prefs.edit().remove("saved_urls").remove("recent_urls").remove("webverse_collection").remove("webverse_access_filter").apply();Toast.makeText(this,"Saved Webverse data cleared.",Toast.LENGTH_SHORT).show();settings()}
    .show()
  })
  content.addView(button("STOP DEVICE REMOTE"){server?.stopServer();server=null;settings()})
 }
 private fun loadEntries():List<Entry> = try{val a=JSONArray(assets.open("catalog.json").bufferedReader().use{it.readText()});(0 until a.length()).mapNotNull{index->try{val o=a.getJSONObject(index);val name=o.getString("name").trim();val url=o.getString("url").trim();if(name.isBlank()||!url.startsWith("https://"))null else Entry(name,url,o.optString("category","Other"),o.optString("pricing","Check site"),o.optString("description",""))}catch(_:Exception){null}}.distinctBy{it.url.lowercase()}}catch(_:Exception){emptyList()}
}
