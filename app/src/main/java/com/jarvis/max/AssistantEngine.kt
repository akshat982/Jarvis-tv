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
   listOf("what can you do","help","your features","who are you").any{q.contains(it)}->"I can navigate J.A.R.V.I.S. MAX, search Webverse and Games, open Study Centre, Science Research, Settings and Device Remote, and launch three offline mini-games. I am a compact offline helper, not a full generative AI."
   "webverse" in q->"Webverse is the bundled website directory. Search by topic or task, choose a collection, and use SAVE to keep a destination. The current directory has 232 entries."
   "game" in q||"play" in q->"Open Games for browser destinations, or Native Mini-Games for offline Tic-Tac-Toe, Memory Match and Science Quiz."
   "voice" in q||"microphone" in q->"Microphone input needs Android speech recognition and microphone permission. If unavailable, use the text command box in Voice. Spoken replies need Android TextToSpeech."
   "remote" in q||"tablet" in q->"Open Device Remote on the TV and connect a browser on the same trusted Wi-Fi using the displayed address and pairing code. It controls this app only."
   "gravity" in q->"Gravity is the attractive force between objects with mass. Earth's gravity pulls objects toward its centre and gives them weight."
   "photosynthesis" in q->"Photosynthesis is how plants use light, water and carbon dioxide to make sugars, releasing oxygen as a by-product."
   "atom" in q->"An atom has a nucleus containing protons and usually neutrons, with electrons occupying regions around the nucleus."
   "planet" in q->"A planet is a large, nearly round body that orbits a star and has cleared most other objects from its orbital neighbourhood."
   "internet" in q||"offline" in q->"Navigation, mini-games and this helper work locally. Web destinations, live science feeds and update downloads need internet."
   else->"I do not have a reliable offline answer for that yet. I can help with app features, Webverse, games, voice, tablet remote, gravity, atoms and photosynthesis. Full open-ended AI requires a model running on the device or an external AI service."
  }
 }
}
