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
  val math=Regex("(?:calculate|solve|what is|what's)\\s*(-?\\d+(?:\\.\\d+)?)\\s*([+*/×÷]|-)\\s*(-?\\d+(?:\\.\\d+)?)").find(q)
  if(math!=null){
   val left=math.groupValues[1].toDoubleOrNull()?:0.0
   val right=math.groupValues[3].toDoubleOrNull()?:0.0
   val result:Double?=when(math.groupValues[2]){"+"->left+right;"-"->left-right;"*" ,"×"->left*right;"/","÷"->if(right==0.0)null else left/right;else->null}
   if(result==null)return "Division by zero is undefined. Please use a non-zero divisor."
   val formatted=if(result%1.0==0.0)result.toLong().toString() else result.toString()
   return "The answer is "+formatted
  }
  return when {
   q.isBlank()->"Please type a question."
   listOf("what can you do","help","your features","who are you").any{q.contains(it)}->"I can navigate J.A.R.V.I.S. MAX, search Webverse and Games, open Study Centre, Science Research, Settings and Device Remote, and launch thirteen offline mini-games. I can also answer a curated set of science, space, computing and maths questions. I am a lightweight local helper, not an open-ended generative AI model."
   "webverse" in q->"Webverse is the bundled website directory. Search by topic or task, choose a collection, and use SAVE to keep a destination. Webverse contains 450 curated destinations across study, science, coding, AI, design, creator tools, business, productivity and games."
   "game" in q||"play" in q->"Open Games for browser destinations, or Native Mini-Games for thirteen offline games: Tic-Tac-Toe, Memory Match, Science Quiz, 2048, Simon Sequence, Math Sprint, Word Scramble, Reaction Test, Space Dodger, Connect Four, Word Hangman, Space Quiz and Number Hunt."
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
   "ram and rom" in q||"difference between ram" in q->"RAM is fast, temporary working memory used while apps run. ROM is non-volatile storage traditionally used for firmware. Modern devices use several types of flash storage, so this is a simplified distinction."
   "cpu" in q||"processor" in q->"The CPU is the central processing unit. It executes instructions, performs calculations and coordinates work across a computer. Its performance depends on architecture, clock speed, cores, cache and workload."
   "gpu" in q||"graphics card" in q->"A GPU is designed for many parallel operations, especially graphics. It can also accelerate video processing, scientific computing and some AI workloads."
   "algorithm" in q->"An algorithm is a clear sequence of steps for solving a problem. A good algorithm should be correct, understandable and reasonably efficient."
   "database" in q->"A database stores organised information so an app can add, find, update and remove records. Tables are common in relational databases."
   "computer" in q->"A computer takes input, processes data using instructions, stores information and produces output. Main parts include a processor, memory, storage and input/output devices."
   "microcontroller" in q||"esp32" in q->"A microcontroller is a small computer on a chip that reads sensors and controls outputs. ESP32 boards are popular for learning electronics, Wi-Fi and Bluetooth projects."
   "sensor" in q->"A sensor detects a physical condition such as distance, light, temperature or motion and converts it into a signal a device can process."
   "magnet" in q||"magnetism" in q->"Magnetism is a force associated with magnetic fields. Magnets can attract certain materials, and changing magnetic fields can induce electric current."
   "light" in q->"Light is electromagnetic radiation visible to human eyes. In a vacuum it travels at about 300,000 kilometres per second."
   "sound" in q->"Sound is a vibration that travels through a medium such as air, water or solids. It cannot travel through a perfect vacuum."
   "water cycle" in q->"The water cycle moves water through evaporation, condensation, precipitation and collection. Energy from the Sun drives much of this cycle."
   "ecosystem" in q->"An ecosystem includes living organisms and the non-living environment interacting in one area. Energy flows through food chains and food webs."
   "climate" in q->"Climate describes the typical weather patterns of a place over long periods. Weather describes short-term atmospheric conditions."
   "fraction" in q->"A fraction represents part of a whole. Its numerator is the top number and denominator is the bottom number; the denominator cannot be zero."
   "algebra" in q->"Algebra uses symbols such as x to represent unknown or changing values. You solve equations by keeping both sides balanced while isolating the unknown."
   "geometry" in q->"Geometry studies shapes, sizes, angles and positions. Important ideas include points, lines, triangles, circles, area and volume."
   "perimeter" in q->"Perimeter is the total distance around a 2D shape. Add the lengths of all its outer sides."
   "area" in q->"Area measures the surface covered by a 2D shape. For a rectangle, area equals length multiplied by width."
   "orbit" in q->"An orbit is the curved path of an object moving under gravity around another object. Satellites and planets follow orbits."
   "eclipse" in q->"A solar eclipse happens when the Moon passes between Earth and the Sun. A lunar eclipse happens when Earth’s shadow falls on the Moon."
   "telescope" in q->"A telescope collects light or other electromagnetic signals to help observe distant objects. Space telescopes can observe wavelengths blocked by Earth’s atmosphere."
   "rocket" in q->"A rocket moves by expelling propellant in one direction, producing thrust in the opposite direction. It can operate in space without air."
   "satellite" in q->"A satellite is an object that orbits a larger body. Artificial satellites support communication, navigation, weather monitoring and scientific research."
   "universe" in q->"The universe includes all space, time, matter and energy. Current evidence indicates that it has been expanding for about 13.8 billion years."
   "moon" in q->"The Moon is Earth’s natural satellite. Its changing visible phases happen because we see different portions of its sunlit half as it orbits Earth."
   "star" in q->"A star is a hot, luminous sphere of plasma held together by gravity. Most stars produce energy through nuclear fusion in their cores."
   "javascript" in q->"JavaScript adds behaviour to websites, such as interactive controls and dynamic content. It can run in browsers and on servers."
   "css" in q->"CSS controls how web pages look, including colours, spacing, layouts, typography and responsive design."
   "kotlin" in q->"Kotlin is a modern programming language commonly used for Android development. It works with Java libraries and supports concise, null-safe code."
   "android" in q->"Android is a mobile operating system. Android apps are commonly built with Kotlin or Java and packaged as APK or Android App Bundle files."
   "cybersecurity" in q||"online safety" in q->"Cybersecurity protects devices, accounts and information from misuse. Use unique passwords, multi-factor authentication, software updates and caution with unexpected links."
   "weather" in q->"Weather describes short-term conditions such as temperature, rain, wind and clouds. I am offline and cannot provide a live forecast."
   else->"I do not have a reliable offline answer for that yet. Try asking clearly, such as “explain gravity”, “difference between RAM and ROM”, “what is a GPU”, “solve 24 × 6”, or “how does a rocket work”. I can answer from curated offline knowledge; unfamiliar or current questions may need a web search or a larger AI model."
  }
 }
}
