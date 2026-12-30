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

/** Ten additional lightweight games. All logic runs locally without accounts or network. */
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
  val host=page("MORE NATIVE GAMES","Ten additional games • offline • no accounts or purchases")
  val games=listOf("2048 NUMBER MERGE" to "Slide and combine matching numbers","SIMON SEQUENCE" to "Remember and repeat the pattern","MATH SPRINT" to "Quick mental maths challenge","WORD SCRAMBLE" to "Unscramble science and space words","REACTION TEST" to "Test your response timing","SPACE DODGER" to "Choose safe lanes and avoid obstacles","CONNECT FOUR" to "Two-player strategy game","WORD HANGMAN" to "Guess the hidden science word","SPACE QUIZ" to "Ten space and astronomy questions","NUMBER HUNT" to "Find the secret number with clues")
  games.forEachIndexed{i,p->host.addView(btn(p.first+"\n"+p.second){when(i){0->game2048();1->simon();2->mathSprint();3->wordScramble();4->reaction();5->spaceDodger();6->connectFour();7->hangman();8->spaceQuiz();else->numberHunt()}},LinearLayout.LayoutParams(-1,66).apply{bottomMargin=8})}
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

 private fun connectFour(){
  val host=page("CONNECT FOUR","Two players • connect four discs in a row.")
  val board=IntArray(42);var player=1;var finished=false
  val status=label("PLAYER 1 • RED",15f).apply{setTextColor(accent)}
  val grid=GridLayout(this).apply{columnCount=7;rowCount=6}
  val cells=Array(42){Button(this).apply{text="·";textSize=21f;isAllCaps=false}}
  fun win(r:Int,c:Int,p:Int):Boolean{
   val dirs=listOf(0 to 1,1 to 0,1 to 1,1 to -1)
   return dirs.any{(dr,dc)->
    var count=1
    for(sign in listOf(-1,1)){var rr=r+dr*sign;var cc=c+dc*sign
     while(rr in 0..5&&cc in 0..6&&board[rr*7+cc]==p){count++;rr+=dr*sign;cc+=dc*sign}
    };count>=4
   }
  }
  fun render(){board.forEachIndexed{i,v->cells[i].text=when(v){1->"●";2->"○";else->"·"};cells[i].setTextColor(if(v==1)accent else Color.rgb(70,210,255))}}
  cells.forEachIndexed{i,cell->cell.setOnClickListener{
   if(finished)return@setOnClickListener
   val col=i%7;val row=(5 downTo 0).firstOrNull{board[it*7+col]==0}
   if(row==null){status.text="COLUMN FULL • CHOOSE ANOTHER";return@setOnClickListener}
   board[row*7+col]=player;render()
   if(win(row,col,player)){status.text="PLAYER "+player+" WINS!";finished=true}
   else if(board.none{it==0}){status.text="DRAW • START A NEW ROUND";finished=true}
   else{player=3-player;status.text="PLAYER "+player+" • "+if(player==1)"RED" else "BLUE"}
  };grid.addView(cell,GridLayout.LayoutParams().apply{width=0;height=49;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(1,1,1,1)})}
  host.addView(status);host.addView(grid)
  host.addView(btn("NEW ROUND"){connectFour()});host.addView(btn("GAME MENU"){menu()})
 }
 private fun hangman(){
  val host=page("WORD HANGMAN","Guess the hidden science and space word. Six misses allowed.")
  val words=listOf("GALAXY","PLANET","ROCKET","NEBULA","GRAVITY","CIRCUIT","ROBOT","SATELLITE")
  val word=words.random();val guessed=mutableSetOf<Char>();var misses=0;var done=false
  val status=label("MISSES: 0 / 6",15f).apply{setTextColor(accent)}
  val puzzle=label("",26f)
  val letters=GridLayout(this).apply{columnCount=7}
  fun render(){
   puzzle.text=word.map{if(it in guessed)it else '＿'}.joinToString(" ")
   status.text="MISSES: "+misses+" / 6"
   if(word.all{it in guessed}){status.text="WORD SOLVED • WELL DONE";done=true}
   if(misses>=6){status.text="ROUND OVER • WORD: "+word;done=true}
   letters.removeAllViews()
   ('A'..'Z').forEach{ch->
    val key=btn(ch.toString()){if(done||ch in guessed)return@btn;guessed.add(ch);if(ch !in word)misses++;render()}
    key.isEnabled=ch !in guessed
    letters.addView(key,GridLayout.LayoutParams().apply{width=0;height=43;columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);setMargins(1,1,1,1)})
   }
  }
  host.addView(status);host.addView(puzzle);host.addView(letters);render()
  host.addView(btn("NEW WORD"){hangman()});host.addView(btn("GAME MENU"){menu()})
 }
 private fun spaceQuiz(){
  val host=page("SPACE QUIZ","Ten questions about planets, stars and astronomy.")
  val qs=listOf(
   Triple("Which planet is known as the Red Planet?","Mars",listOf("Venus","Mars","Jupiter","Mercury")),
   Triple("What is the star at the centre of our Solar System?","The Sun",listOf("Sirius","The Sun","Polaris","Vega")),
   Triple("Which planet has the most prominent ring system?","Saturn",listOf("Earth","Mars","Saturn","Neptune")),
   Triple("What galaxy contains our Solar System?","Milky Way",listOf("Andromeda","Milky Way","Whirlpool","Sombrero")),
   Triple("What is Earth's natural satellite?","The Moon",listOf("Europa","Titan","The Moon","Phobos")),
   Triple("Which planet is largest in our Solar System?","Jupiter",listOf("Earth","Jupiter","Neptune","Saturn")),
   Triple("What do astronauts use to travel into space?","Spacecraft",listOf("Submarine","Spacecraft","Glider","Train")),
   Triple("What is a group of stars forming a pattern called?","Constellation",listOf("Comet","Constellation","Asteroid","Crater")),
   Triple("Which planet is closest to the Sun?","Mercury",listOf("Venus","Earth","Mercury","Mars")),
   Triple("What force keeps planets in orbit around the Sun?","Gravity",listOf("Friction","Magnetism","Gravity","Sound"))
  )
  var index=0;var score=0
  val status=label("",15f).apply{setTextColor(accent)};val prompt=label("",20f);val options=LinearLayout(this).apply{orientation=1}
  host.addView(status);host.addView(prompt);host.addView(options)
  fun render(){
   options.removeAllViews()
   if(index>=qs.size){status.text="QUIZ COMPLETE • SCORE "+score+" / "+qs.size;prompt.text="Great exploring!";options.addView(btn("PLAY AGAIN"){spaceQuiz()});return}
   val q=qs[index];status.text="QUESTION "+(index+1)+" / "+qs.size+" • SCORE "+score;prompt.text=q.first
   q.third.shuffled().forEach{choice->options.addView(btn(choice){if(choice==q.second)score++;index++;render()})}
  }
  render();host.addView(btn("GAME MENU"){menu()})
 }
 private fun numberHunt(){
  val host=page("NUMBER HUNT","Find the secret number from 1 to 100.")
  val target=Random.nextInt(1,101);var tries=0;var done=false
  val status=label("ENTER A NUMBER",15f).apply{setTextColor(accent)}
  val entry=EditText(this).apply{hint="1 to 100";inputType=android.text.InputType.TYPE_CLASS_NUMBER;setSingleLine(true)}
  host.addView(status);host.addView(entry)
  host.addView(btn("CHECK GUESS"){if(done)return@btn
   val guess=entry.text.toString().toIntOrNull()
   if(guess==null||guess !in 1..100){status.text="ENTER A NUMBER FROM 1 TO 100";return@btn}
   tries++;status.text=when{guess==target->{done=true;"CORRECT • SOLVED IN "+tries+" GUESSES"};guess<target->"TOO LOW • TRY A HIGHER NUMBER";else->"TOO HIGH • TRY A LOWER NUMBER"}
   entry.setText("")
  })
  host.addView(btn("NEW NUMBER"){numberHunt()});host.addView(btn("GAME MENU"){menu()})
 }

}
