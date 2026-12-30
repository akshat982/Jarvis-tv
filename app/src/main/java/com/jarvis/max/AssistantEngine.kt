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
}
