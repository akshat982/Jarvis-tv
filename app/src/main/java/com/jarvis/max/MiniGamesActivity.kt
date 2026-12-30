package com.jarvis.max

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import java.util.Collections

/** Small offline mini-games bundled inside the APK. No network, ads, accounts or purchases. */
class MiniGamesActivity:Activity(){
 private val bg=Color.rgb(10,7,13)
 private val accent=Color.rgb(255,55,78)
 private lateinit var root:LinearLayout
 private lateinit var memoryTiles:Array<Button>
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);showMenu()}
 private fun text(s:String,size:Float=16f,color:Int=Color.WHITE,bold:Boolean=false)=TextView(this).apply{text=s;textSize=size;setTextColor(color);gravity=Gravity.CENTER;setPadding(10,8,10,8);if(bold)typeface=Typeface.DEFAULT_BOLD}
 private fun button(s:String,fn:()->Unit)=Button(this).apply{text=s;isFocusable=true;isAllCaps=false;setOnClickListener{fn()}}
 private fun frame(title:String,subtitle:String){
  root=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER_HORIZONTAL;setPadding(22,18,22,20);setBackgroundColor(bg)}
  root.addView(text("J.A.R.V.I.S. MAX  •  OFFLINE PLAY",11f,accent,true))
  root.addView(text(title,27f,Color.WHITE,true))
  root.addView(text(subtitle,13f,Color.LTGRAY))
  setContentView(ScrollView(this).apply{addView(root)})
 }
 private fun showMenu(){
  frame("NATIVE MINI-GAMES","Three lightweight games included in the APK. They work without internet.")
  listOf("TIC-TAC-TOE" to "Two-player local grid game","MEMORY MATCH" to "Find matching pairs","SCIENCE QUIZ" to "Five-question knowledge challenge").forEachIndexed{index,pair->
   root.addView(button(pair.first+"\n"+pair.second){when(index){0->ticTacToe();1->memory();else->quiz()}},LinearLayout.LayoutParams(-1,76).apply{bottomMargin=12})
  }
  root.addView(button("MORE NATIVE GAMES"){startActivity(android.content.Intent(this,MoreGamesActivity::class.java))})
  root.addView(button("BACK TO J.A.R.V.I.S. MAX"){finish()})
 }
 private fun header(title:String,subtitle:String):LinearLayout{frame(title,subtitle);return root}
 private fun ticTacToe(){
  val host=header("TIC-TAC-TOE","Two players • X goes first")
  val cells=Array(9){""};var turn="X";var done=false
  val status=text("PLAYER X — YOUR TURN",17f,accent,true);host.addView(status)
  val grid=GridLayout(this).apply{columnCount=3;rowCount=3}
  val buttons=Array(9){i->Button(this).apply{
   text=" ";textSize=30f;setTextColor(accent);minHeight=88;isAllCaps=false;isFocusable=true
   setOnClickListener{if(!done&&cells[i].isEmpty()){
    cells[i]=turn;text=turn;isEnabled=false
    val wins=listOf(listOf(0,1,2),listOf(3,4,5),listOf(6,7,8),listOf(0,3,6),listOf(1,4,7),listOf(2,5,8),listOf(0,4,8),listOf(2,4,6))
    if(wins.any{line->line.all{cells[it]==turn}}){status.text="PLAYER "+turn+" WINS";done=true}
    else if(cells.all{it.isNotEmpty()}){status.text="DRAW — WELL PLAYED";done=true}
    else{turn=if(turn=="X")"O" else "X";status.text="PLAYER "+turn+" — YOUR TURN"}
   }}
  }}
  buttons.forEach{grid.addView(it,GridLayout.LayoutParams().apply{width=0;height=92;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(4,4,4,4)})}
  host.addView(grid);host.addView(button("NEW ROUND"){ticTacToe()});host.addView(button("GAME MENU"){showMenu()})
 }
 private fun memory(){
  val host=header("MEMORY MATCH","Find all eight matching pairs")
  val faces=listOf("★","☀","☾","♣","♦","♥","♠","✿")
  val deck=(faces+faces).toMutableList();Collections.shuffle(deck)
  val opened=mutableSetOf<Int>();val matched=mutableSetOf<Int>();var moves=0;var busy=false
  val status=text("PAIRS FOUND: 0 / 8   •   MOVES: 0",15f,accent,true);host.addView(status)
  val grid=GridLayout(this).apply{columnCount=4;rowCount=4}
  memoryTiles=Array(16){i->Button(this).apply{
   text="?";textSize=23f;minHeight=68;isAllCaps=false;isFocusable=true
   setOnClickListener{if(!busy&&i !in opened&&i !in matched){
    opened.add(i);text=deck[i]
    if(opened.size==2){moves++;val pair=opened.toList();if(deck[pair[0]]==deck[pair[1]]){matched.addAll(pair);opened.clear();status.text="PAIRS FOUND: "+(matched.size/2)+" / 8   •   MOVES: "+moves;if(matched.size==16)status.text="YOU WON! • MOVES: "+moves}
    else{busy=true;status.text="NOT A MATCH — TRY AGAIN";android.os.Handler(mainLooper).postDelayed({pair.forEach{memoryTiles[it].text="?";opened.remove(it)};busy=false;status.text="PAIRS FOUND: "+(matched.size/2)+" / 8   •   MOVES: "+moves},850)}
    }
   }}
  }}
  memoryTiles.forEach{grid.addView(it,GridLayout.LayoutParams().apply{width=0;height=72;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(3,3,3,3)})}
  host.addView(grid);host.addView(button("SHUFFLE & RESTART"){memory()});host.addView(button("GAME MENU"){showMenu()})
 }
 private fun quiz(){
  val host=header("SCIENCE QUIZ","Five questions • offline • no timer")
  val questions=listOf(
   Triple("Which planet is known as the Red Planet?",listOf("Mars","Venus","Neptune"),0),
   Triple("What is the centre of an atom called?",listOf("Electron","Nucleus","Orbit"),1),
   Triple("Which gas do plants absorb during photosynthesis?",listOf("Oxygen","Nitrogen","Carbon dioxide"),2),
   Triple("What force pulls objects toward Earth?",listOf("Gravity","Friction","Magnetism"),0),
   Triple("Which star is closest to Earth?",listOf("Sirius","The Sun","Polaris"),1)
  )
  var index=0;var score=0
  val progress=text("",14f,accent,true);host.addView(progress)
  val question=text("",20f,Color.WHITE,true);host.addView(question)
  val choices=LinearLayout(this).apply{orientation=1};host.addView(choices)
  fun render(){
   choices.removeAllViews()
   if(index>=questions.size){progress.text="QUIZ COMPLETE";question.text="YOUR SCORE: "+score+" / 5";choices.addView(button("PLAY AGAIN"){quiz()});choices.addView(button("GAME MENU"){showMenu()});return}
   val q=questions[index];progress.text="QUESTION "+(index+1)+" OF 5   •   SCORE "+score;question.text=q.first
   q.second.forEachIndexed{choice,label->choices.addView(button(label){if(choice==q.third)score++;index++;render()},LinearLayout.LayoutParams(-1,56).apply{bottomMargin=7})}
  }
  render();host.addView(button("GAME MENU"){showMenu()})
 }
}
