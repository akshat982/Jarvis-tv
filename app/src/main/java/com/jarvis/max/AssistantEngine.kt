package com.jarvis.max

/** Offline intent routing for voice navigation and in-app directory search. */
internal data class AssistantIntent(val action:String,val query:String="",val response:String="")
internal object AssistantEngine {
 fun interpret(phrase:String,currentSection:String):AssistantIntent {
  val text=phrase.lowercase().trim().replace(Regex("\\s+")," ")
  if(text.isBlank())return AssistantIntent("UNKNOWN")
  if(listOf("stop listening","pause voice","mute voice").any{text.contains(it)})return AssistantIntent("PAUSE",response="Voice listening paused.")
  if(listOf("start listening","resume voice").any{text.contains(it)})return AssistantIntent("RESUME",response="Voice listening resumed.")
  val web=extract(text,listOf("search webverse for ","search web verse for ","find website for ","find websites for ","search websites for "))
  if(web.isNotBlank())return AssistantIntent("SEARCH_WEBVERSE",web,"Searching Webverse.")
  val games=extract(text,listOf("search games for ","find games for ","find game for ","search game for "))
  if(games.isNotBlank())return AssistantIntent("SEARCH_GAMES",games,"Searching games.")
  val target=when {
   "study" in text||"learning" in text->"STUDY"
   "game" in text||"play area" in text->"GAMES"
   "webverse" in text||"web verse" in text||"website" in text->"WEBVERSE"
   "device remote" in text||"remote" in text->"REMOTE"
   "voice" in text||"microphone" in text->"VOICE"
   "command deck" in text||"command centre" in text||"command center" in text->"COMMAND"
   "science" in text||"research" in text||"nasa" in text||"space news" in text->"SCIENCE"
   "about" in text||"creator profile" in text->"ABOUT"
   "setting" in text->"SETTINGS"
   "overview" in text||"home" in text||"dashboard" in text->"HOME"
   "back" in text->"BACK"
   else->""
  }
  if(target.isBlank())return AssistantIntent("UNKNOWN")
  val response=when(target){"STUDY"->"Opening Study Centre.";"GAMES"->"Opening Games.";"WEBVERSE"->"Opening Webverse.";"REMOTE"->"Opening Device Remote.";"VOICE"->"Opening Voice Controls.";"COMMAND"->"Opening Command Centre.";"SCIENCE"->"Opening Science Research.";"ABOUT"->"Opening About.";"SETTINGS"->"Opening Settings.";"HOME"->"Opening the dashboard.";else->"Going back."}
  return AssistantIntent(target,response=response)
 }
 private fun extract(text:String,prefixes:List<String>):String {
  val prefix=prefixes.firstOrNull{text.startsWith(it)}?:return ""
  return text.removePrefix(prefix).trim().take(90)
 }

 fun reply(question:String):String {
  val q=question.lowercase().trim()
  return when {
   q.isBlank()->"Please type a question."
   listOf("what can you do","help","your features","who are you").any{q.contains(it)}->"I can navigate J.A.R.V.I.S. MAX, search Webverse and Games, open Study Centre, Science Research, Settings and Device Remote, and launch nine offline mini-games. I can also answer a curated set of science, space, computing and maths questions. I am a lightweight local helper, not an open-ended generative AI model."
   "webverse" in q->"Webverse is the bundled website directory. Search by topic or task, choose a collection, and use SAVE to keep a destination. Webverse contains 450 curated destinations across study, science, coding, AI, design, creator tools, business, productivity and games."
   "game" in q||"play" in q->"Open Games for browser destinations, or Native Mini-Games for nine offline games: Tic-Tac-Toe, Memory Match, Science Quiz, 2048, Simon Sequence, Math Sprint, Word Scramble, Reaction Test and Space Dodger."
   "voice" in q||"microphone" in q->"Microphone input needs Android speech recognition and microphone permission. If unavailable, use the text command box in Voice. Spoken replies need Android TextToSpeech."
   "remote" in q||"tablet" in q->"Open Device Remote on the TV and connect a tablet browser on the same trusted Wi-Fi using the HTTPS address and pairing code. The tablet can send local camera hand gestures; camera frames stay on the tablet. The remote controls this app only."
   "gravity" in q->"Gravity is the attractive force between objects with mass. Earth's gravity pulls objects toward its centre and gives them weight."
   "photosynthesis" in q->"Photosynthesis is how plants use light, water and carbon dioxide to make sugars, releasing oxygen as a by-product."
   "atom" in q->"An atom has a nucleus containing protons and usually neutrons, with electrons occupying regions around the nucleus."
   "planet" in q->"A planet is a large, nearly round body that orbits a star and has cleared most other objects from its orbital neighbourhood. The Solar System has eight recognised planets."

   "solar system" in q||"sun" in q->"The Solar System contains the Sun and the objects gravitationally bound to it, including eight planets, dwarf planets, moons, asteroids and comets."
   "black hole" in q->"A black hole is a region of spacetime where gravity is so strong that nothing, not even light, can escape from within its event horizon."
   "electricity" in q||"current" in q->"Electric current is the rate of flow of electric charge. It is measured in amperes (A)."
   "circuit" in q->"An electric circuit is a closed path through which current can flow. A basic circuit can include a cell, wires, a switch and a lamp."
   "force" in q->"A force is a push or pull that can change an object's motion or shape. The SI unit is the newton (N)."
   "newton" in q->"Newton's second law states that net force equals mass multiplied by acceleration: F = ma."
   "speed" in q->"Average speed is total distance travelled divided by total time taken. Its SI unit is metres per second (m/s)."
   "energy" in q->"Energy is the capacity to do work or cause change. Forms include kinetic, potential, thermal, chemical, electrical and light energy."
   "robot" in q||"robotics" in q->"Robotics combines mechanical design, electronics and programming to build machines that sense their environment and perform tasks."
   "programming" in q||"coding" in q->"Programming is writing instructions that a computer can execute. Learn variables, conditions, loops and functions, then build small projects."
   "html" in q->"HTML structures web pages using headings, paragraphs, links, images and forms. CSS controls presentation, while JavaScript adds behaviour."
   "python" in q->"Python is a general-purpose programming language known for readable syntax. It is used in automation, data analysis, web development and AI."
   "artificial intelligence" in q||"machine learning" in q->"Artificial intelligence is a broad field of systems performing tasks that normally require human-like reasoning. Machine learning is a branch where systems learn patterns from data."
   "internet" in q||"offline" in q->"Navigation, mini-games and this helper work locally. Web destinations, live science feeds and update downloads need internet."
   else->"I do not have a reliable offline answer for that yet. I can help with app features, Webverse, games, voice, tablet remote, school science, space, basic computing and maths. I work from curated offline knowledge, so unfamiliar open-ended questions may still need a web search or a larger AI model."
  }
 }
}
