package com.jarvis.max

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import kotlin.random.Random

/** Six additional lightweight games. All logic runs locally without accounts or network. */
class MoreGamesActivity:Activity(){
 private lateinit var root:LinearLayout
 private val accent=Color.rgb(255,75,95)
 private fun label(s:String,n:Float=16f)=TextView(this).apply{text=s;textSize=n;setTextColor(Color.WHITE);gravity=Gravity.CENTER;setPadding(8,10,8,10)}
 private fun btn(s:String,fn:()->Unit)=Button(this).apply{text=s;isAllCaps=false;setOnClickListener{fn()}}
 private fun page(title:String,sub:String):LinearLayout{
  root=LinearLayout(this).apply{orientation=1;gravity=Gravity.CENTER_HORIZONTAL;setPadding(18,14,18,20);setBackgroundColor(Color.rgb(10,7,13))}
  root.addView(label("J.A.R.V.I.S. MAX • OFFLINE PLAY",11f).apply{setTextColor(accent)})
  root.addView(label(title,25f));root.addView(label(sub,13f))
  setContentView(ScrollView(this).apply{addView(root)})
  return root
 }
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);menu()}
 private fun menu(){
  val host=page("MORE NATIVE GAMES","Six additional games • offline • no accounts or purchases")
  val games=listOf("2048 NUMBER MERGE" to "Slide and combine matching numbers","SIMON SEQUENCE" to "Remember and repeat the pattern","MATH SPRINT" to "Quick mental maths challenge","WORD SCRAMBLE" to "Unscramble science and space words","REACTION TEST" to "Test your response timing","SPACE DODGER" to "Choose safe lanes and avoid obstacles")
  games.forEachIndexed{i,p->host.addView(btn(p.first+"\n"+p.second){when(i){0->game2048();1->simon();2->mathSprint();3->wordScramble();4->reaction();else->spaceDodger()}},LinearLayout.LayoutParams(-1,66).apply{bottomMargin=8})}
  host.addView(btn("BACK TO FIRST THREE GAMES"){finish()})
 }
 private fun game2048(){
  val host=page("2048 NUMBER MERGE","Use direction buttons to combine equal tiles.")
  val values=IntArray(16);var score=0
  val status=label("SCORE: 0",15f).apply{setTextColor(accent)};host.addView(status)
  val grid=GridLayout(this).apply{columnCount=4;rowCount=4}
  val tiles=Array(16){Button(this).apply{textSize=20f;isAllCaps=false}}
  tiles.forEach{grid.addView(it,GridLayout.LayoutParams().apply{width=0;height=68;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(2,2,2,2)})}
  fun spawn(){val empty=values.indices.filter{values[it]==0};if(empty.isNotEmpty())values[empty.random()]=if(Random.nextInt(10)==0)4 else 2}
  fun render(){values.forEachIndexed{i,v->tiles[i].text=if(v==0)"" else v.toString()};status.text="SCORE: "+score}
  fun move(direction:Int){
   val before=values.copyOf()
   for(line in 0..3){
    val ids=(0..3).map{step->when(direction){0->line*4+step;1->line*4+3-step;2->step*4+line;else->(3-step)*4+line}}
    val nums=ids.map{values[it]}.filter{it!=0};val merged=mutableListOf<Int>();var i=0
    while(i<nums.size){if(i+1<nums.size&&nums[i]==nums[i+1]){merged.add(nums[i]*2);score+=nums[i]*2;i+=2}else{merged.add(nums[i]);i++}}
    while(merged.size<4)merged.add(0);ids.forEachIndexed{j,id->values[id]=merged[j]}
   }
   if(!before.contentEquals(values))spawn();render()
   if(values.any{it>=2048})status.text="2048 REACHED • SCORE "+score
  }
  spawn();spawn();render();host.addView(grid)
  listOf("LEFT","RIGHT","UP","DOWN").forEachIndexed{i,n->host.addView(btn(n){move(i)})}
  host.addView(btn("NEW GAME"){game2048()});host.addView(btn("GAME MENU"){menu()})
 }
 private fun simon(){
  val host=page("SIMON SEQUENCE","Remember the growing sequence and repeat it.")
  val sequence=mutableListOf<Int>();var position=0;var round=0
  val names=listOf("CYAN","RED","GOLD","GREEN")
  val status=label("Press START",15f).apply{setTextColor(accent)};host.addView(status)
  fun next(){sequence.add(Random.nextInt(4));position=0;round++;status.text="WATCH: "+sequence.joinToString(" → "){names[it]}+" • THEN REPEAT"}
  names.forEachIndexed{i,n->host.addView(btn(n){if(sequence.isEmpty())return@btn
   if(sequence[position]!=i){status.text="SEQUENCE MISSED • ROUND "+round;sequence.clear();position=0;round=0}
   else{position++;if(position==sequence.size){status.text="PERFECT • PRESS NEXT ROUND"}}
  })}
  host.addView(btn("START / NEXT ROUND"){if(sequence.isEmpty()||position==sequence.size)next()else status.text="Finish the current sequence first."})
  host.addView(btn("RESET"){sequence.clear();position=0;round=0;status.text="Press START"})
  host.addView(btn("GAME MENU"){menu()})
 }
 private fun mathSprint(){
  val host=page("MATH SPRINT","Ten quick questions. Choose the correct answer.")
  var index=0;var score=0
  val status=label("",15f).apply{setTextColor(accent)};val prompt=label("",23f)
  val options=LinearLayout(this).apply{orientation=1};host.addView(status);host.addView(prompt);host.addView(options)
  fun render(){
   options.removeAllViews()
   if(index>=10){status.text="COMPLETE • SCORE "+score+" / 10";prompt.text="Nice work!";options.addView(btn("PLAY AGAIN"){mathSprint()});return}
   val a=Random.nextInt(2,31);val b=Random.nextInt(2,21);val plus=index%2==0;val answer=if(plus)a+b else a*b
   status.text="QUESTION "+(index+1)+" / 10 • SCORE "+score;prompt.text=a.toString()+(if(plus)" + " else " × ")+b+" = ?"
   listOf(answer,answer+Random.nextInt(1,6),(answer-Random.nextInt(1,5)).coerceAtLeast(1)).distinct().shuffled().forEach{v->options.addView(btn(v.toString()){if(v==answer)score++;index++;render()})}
  }
  render();host.addView(btn("GAME MENU"){menu()})
 }
 private fun wordScramble(){
  val host=page("WORD SCRAMBLE","Unscramble science, technology and space words.")
  val words=listOf("PLANET","ROBOTICS","GALAXY","GRAVITY","CIRCUIT","NEBULA","PYTHON","SATELLITE")
  var current=words.random();var score=0;var round=1
  val status=label("",15f).apply{setTextColor(accent)};val puzzle=label("",25f)
  val answer=EditText(this).apply{hint="Type the correct word";setSingleLine(true);setTextColor(Color.WHITE)}
  host.addView(status);host.addView(puzzle);host.addView(answer)
  fun next(){current=words.filter{it!=current}.random();puzzle.text=current.toList().shuffled().joinToString(" ");answer.setText("");status.text="ROUND "+round+" • SCORE "+score}
  next()
  host.addView(btn("CHECK ANSWER"){if(answer.text.toString().trim().equals(current,true)){score++;round++;next();Toast.makeText(this,"Correct!",Toast.LENGTH_SHORT).show()}else Toast.makeText(this,"Try again.",Toast.LENGTH_SHORT).show()})
  host.addView(btn("SKIP WORD"){round++;next()});host.addView(btn("GAME MENU"){menu()})
 }
 private fun reaction(){
  val host=page("REACTION TEST","Tap only after the status changes to NOW.")
  val status=label("Press START when ready.",17f).apply{setTextColor(accent)};host.addView(status)
  var waiting=false;var ready=false;var readyAt=0L
  lateinit var tap:Button
  tap=btn("START TEST"){
   if(!waiting&&!ready){waiting=true;tap.text="WAIT…";status.text="WAIT FOR NOW";Handler(Looper.getMainLooper()).postDelayed({if(waiting){ready=true;readyAt=SystemClock.elapsedRealtime();tap.text="TAP NOW";status.text="NOW! TAP THE BUTTON"}},Random.nextLong(1300,3500))}
   else if(waiting&&!ready){waiting=false;tap.text="START TEST";status.text="Too early. Try again."}
   else if(ready){val elapsed=SystemClock.elapsedRealtime()-readyAt;ready=false;waiting=false;tap.text="TRY AGAIN";status.text="YOUR REACTION: "+elapsed+" ms"}
  }
  host.addView(tap);host.addView(btn("GAME MENU"){menu()})
 }
 private fun spaceDodger(){
  val host=page("SPACE DODGER","Choose a lane. Avoid the incoming space obstacles.")
  var round=0;var lives=3;var obstacle=Random.nextInt(3)
  val status=label("ROUND 0 • LIVES 3",16f).apply{setTextColor(accent)}
  val board=label("•       •       •",28f)
  host.addView(status);host.addView(board)
  fun choose(lane:Int){
   if(lives<=0)return
   if(lane==obstacle)lives-- else round++
   if(lives<=0){status.text="MISSION OVER • SURVIVED "+round+" ROUNDS";return}
   obstacle=Random.nextInt(3);board.text=(0..2).joinToString("       "){if(it==obstacle)"☄" else "•"}
   status.text="ROUND "+round+" • LIVES "+lives
  }
  listOf("LEFT LANE","CENTRE LANE","RIGHT LANE").forEachIndexed{i,n->host.addView(btn(n){choose(i)})}
  host.addView(btn("RESTART"){spaceDodger()});host.addView(btn("GAME MENU"){menu()})
 }
}
