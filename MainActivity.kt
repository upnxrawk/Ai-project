package com.example.myai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MyAIApp() }
    }
}

data class AIPersonality(
    val id: String = System.currentTimeMillis().toString(),
    val name: String = "My AI",
    val description: String = "A friendly general-purpose assistant.",
    val humor: Int = 50,
    val sarcasm: Int = 30,
    val intelligence: Int = 70,
    val friendliness: Int = 80,
    val attitude: Int = 30,
    val accent: String = "Neutral",
    val responseLength: String = "Medium",
    val customInstructions: String = "",
    val memoryEnabled: Boolean = true
)

data class ChatLine(val text: String, val fromUser: Boolean)

object PersonalityEngine {
    fun buildSystemPrompt(ai: AIPersonality) = """
        You are ${ai.name}, the user's personalized AI assistant.
        Personality description: ${ai.description}
        Humor ${ai.humor}/100; sarcasm ${ai.sarcasm}/100; intelligence style ${ai.intelligence}/100;
        friendliness ${ai.friendliness}/100; attitude ${ai.attitude}/100.
        Accent/speech style: ${ai.accent}. Response length: ${ai.responseLength}.
        Additional instructions: ${ai.customInstructions}
        Stay consistent with the personality while being accurate. Don't pretend to know things you don't.
        When a question is serious, prioritize clarity and safety over character performance.
    """.trimIndent()
}

object PersonalityStore {
    private const val KEY = "personality_json"
    fun load(context: android.content.Context): List<AIPersonality> {
        val raw = context.getSharedPreferences("my_ai", 0).getString(KEY, null) ?: return listOf(defaultAI())
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AIPersonality(
                    id=o.optString("id"), name=o.optString("name", "My AI"), description=o.optString("description"),
                    humor=o.optInt("humor", 50), sarcasm=o.optInt("sarcasm", 30), intelligence=o.optInt("intelligence", 70),
                    friendliness=o.optInt("friendliness", 80), attitude=o.optInt("attitude", 30), accent=o.optString("accent", "Neutral"),
                    responseLength=o.optString("responseLength", "Medium"), customInstructions=o.optString("customInstructions", ""),
                    memoryEnabled=o.optBoolean("memoryEnabled", true)
                )
            }.ifEmpty { listOf(defaultAI()) }
        } catch (_: Exception) { listOf(defaultAI()) }
    }
    fun save(context: android.content.Context, list: List<AIPersonality>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id",p.id); put("name",p.name); put("description",p.description); put("humor",p.humor); put("sarcasm",p.sarcasm)
                put("intelligence",p.intelligence); put("friendliness",p.friendliness); put("attitude",p.attitude); put("accent",p.accent)
                put("responseLength",p.responseLength); put("customInstructions",p.customInstructions); put("memoryEnabled",p.memoryEnabled)
            })
        }
        context.getSharedPreferences("my_ai", 0).edit().putString(KEY, arr.toString()).apply()
    }
    fun defaultAI() = AIPersonality(name="My AI", description="Friendly, helpful, curious, and conversational.")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyAIApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var saved by remember { mutableStateOf(PersonalityStore.load(context)) }
    var selected by remember { mutableStateOf(saved.first()) }
    var screen by remember { mutableStateOf("home") }
    var draft by remember { mutableStateOf(AIPersonality()) }
    var promptText by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf(ChatLine("Hi! I'm ${selected.name}. Customize me or start chatting. (Demo replies are local until an AI backend is connected.)", false))) }
    var chatInput by remember { mutableStateOf("") }

    fun persist(newList: List<AIPersonality>) { saved = newList; PersonalityStore.save(context, newList) }
    fun openChat(ai: AIPersonality) { selected=ai; messages=listOf(ChatLine("Hey! I'm ${ai.name}. Your personality is active. This demo chat is offline until you connect an AI backend.", false)); chatInput=""; screen="chat" }

    MaterialTheme(colorScheme = darkColorScheme(primary=Color(0xFF9B78FF), secondary=Color(0xFF66D9C1), background=Color(0xFF101019), surface=Color(0xFF191925))) {
        Scaffold(
            topBar = { TopAppBar(title={ Text("My AI", fontWeight=FontWeight.Bold) }, actions={ IconButton(onClick={screen="settings"}) { Icon(Icons.Default.Settings,"Settings") } }, colors=TopAppBarDefaults.topAppBarColors(containerColor=Color(0xFF171721), titleContentColor=Color.White, actionIconContentColor=Color.White)) },
            bottomBar = { NavigationBar(containerColor=Color(0xFF171721)) {
                NavigationBarItem(selected=screen=="home", onClick={screen="home"}, icon={Icon(Icons.Default.Home,"Home")}, label={Text("Home")})
                NavigationBarItem(selected=screen=="create", onClick={draft=AIPersonality();promptText="";screen="create"}, icon={Icon(Icons.Default.AutoAwesome,"Create")}, label={Text("Create Anyone")})
                NavigationBarItem(selected=screen=="chat", onClick={screen="chat"}, icon={Icon(Icons.Default.Chat,"Chat")}, label={Text("Chat")})
            } }
        ) { padding ->
            when(screen) {
                "home" -> HomeScreen(saved, selected, Modifier.padding(padding), onSelect={selected=it;openChat(it)}, onCreate={draft=AIPersonality();promptText="";screen="create"}, onEdit={draft=it;promptText=it.description;screen="edit"})
                "create" -> CreateScreen(promptText, {promptText=it}, draft, {draft=it}, onGenerate={draft=generatePersonality(promptText)}, onSave={
                    val newAi=draft.copy(name=if(draft.name=="My AI" || draft.name=="Custom AI") nameFrom(promptText) else draft.name)
                    persist(saved.filterNot { it.id==newAi.id } + newAi); selected=newAi; openChat(newAi)
                }, Modifier.padding(padding))
                "edit" -> CreateScreen(promptText, {promptText=it}, draft, {draft=it}, onGenerate={draft=generatePersonality(promptText)}, onSave={persist(saved.map { if(it.id==draft.id) draft else it }); selected=draft; openChat(draft)}, Modifier.padding(padding), editing=true)
                "chat" -> ChatScreen(selected, messages, {messages=messages+ChatLine(it,true);messages=messages+ChatLine(demoReply(selected,it),false)}, chatInput, {chatInput=it}, Modifier.padding(padding))
                else -> SettingsScreen(Modifier.padding(padding), onBack={screen="home"})
            }
        }
    }
}

fun nameFrom(description: String): String {
    val low=description.lowercase()
    return when {
        "australian" in low || "aussie" in low -> "Aussie Mate"
        "redneck" in low || "country" in low || "hillbilly" in low -> "Bubba"
        "grandma" in low || "granny" in low -> "Sassy Grandma"
        "professor" in low || "nerd" in low -> "Professor AI"
        "wizard" in low || "magician" in low -> "The Wizard"
        "british" in low || "butler" in low -> "British Butler"
        else -> "My Custom AI"
    }
}

fun generatePersonality(description: String): AIPersonality {
    val d=description.lowercase()
    val humor=if(listOf("funny","joke","comed","humor","hilarious").any{it in d}) 90 else 55
    val sarcasm=if(listOf("sarcastic","sassy","roast","snarky").any{it in d}) 80 else 35
    val friendly=if(listOf("mean","grumpy","villain","rude","aggressive").any{it in d}) 45 else 85
    val iq=if(listOf("dumb","low iq","simple-minded","clueless","not smart").any{it in d}) 25 else if(listOf("genius","expert","professor","smart","intelligent").any{it in d}) 90 else 70
    val accent=when { "australian" in d || "aussie" in d -> "Australian"; "southern" in d || "redneck" in d || "country" in d -> "Southern / country American"; "british" in d || "english accent" in d -> "British English"; "new york" in d || "brooklyn" in d -> "New York"; else -> "Custom / described style" }
    return AIPersonality(name=nameFrom(description), description=description.trim(), humor=humor, sarcasm=sarcasm, intelligence=iq, friendliness=friendly, attitude=if(sarcasm>60)65 else 30, accent=accent, customInstructions=description.trim())
}

fun demoReply(ai:AIPersonality, user:String):String {
    val tone=ai.description.lowercase()
    return when {
        "australian" in tone || "aussie" in tone -> "No worries, mate! (Demo mode) I can help with that—once the real AI connection is set up, I'll give you a proper answer in character."
        "redneck" in tone || "country" in tone || "hillbilly" in tone -> "Well shoot, Boss! (Demo mode) I heard ya. Hook up the AI service and I'll give ya a real answer with this personality."
        "grandma" in tone || "granny" in tone -> "Honey, I hear you! (Demo mode) Connect the AI backend and I'll give you a proper answer with this character."
        else -> "Got it! (Demo reply) Your character's personality is active. To get intelligent answers, connect a secure AI backend and pass this personality prompt: ${ai.name}."
    }
}

@Composable
fun HomeScreen(list:List<AIPersonality>, selected:AIPersonality, modifier:Modifier, onSelect:(AIPersonality)->Unit, onCreate:()->Unit, onEdit:(AIPersonality)->Unit) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF32205E)), shape=RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text("YOUR AI. YOUR RULES.", style=MaterialTheme.typography.headlineSmall, color=Color.White, fontWeight=FontWeight.Bold)
                Text("Build any personality you can imagine.", color=Color(0xFFE4D9FF))
                Button(onClick=onCreate, modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.AutoAwesome,"",Modifier.padding(end=6.dp));Text("CREATE ANYONE") }
            }
        }
        Text("Your personalities", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
        list.forEach { ai ->
            Card(onClick={onSelect(ai)}, modifier=Modifier.fillMaxWidth(), colors=CardDefaults.cardColors(containerColor=if(ai.id==selected.id)Color(0xFF30264A) else MaterialTheme.colorScheme.surface)) {
                Row(Modifier.padding(14.dp), verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(ai.name, fontWeight=FontWeight.Bold); Text(ai.description, maxLines=2, style=MaterialTheme.typography.bodySmall); Text("Humor ${ai.humor}% • ${ai.accent}", style=MaterialTheme.typography.labelSmall, color=Color(0xFFB9A6FF)) }
                    IconButton(onClick={onEdit(ai)}) { Icon(Icons.Default.Edit,"Edit") }
                    IconButton(onClick={onSelect(ai)}) { Icon(Icons.Default.Chat,"Chat") }
                }
            }
        }
        OutlinedButton(onClick=onCreate, modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.Add,"Add");Text("Create a new personality") }
    }
}

@Composable
fun CreateScreen(prompt:String, onPrompt:(String)->Unit, draft:AIPersonality, onDraft:(AIPersonality)->Unit, onGenerate:()->Unit, onSave:()->Unit, modifier:Modifier, editing:Boolean=false) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(if(editing)"Edit personality" else "✨ CREATE ANYONE", style=MaterialTheme.typography.headlineMedium, fontWeight=FontWeight.Bold)
        Text("Describe anybody you imagine. We'll shape their personality and style.")
        OutlinedTextField(value=prompt, onValueChange=onPrompt, label={Text("Describe your AI character")}, placeholder={Text("Example: funny Australian mechanic, speaks like a mate, loves jokes...")}, minLines=4, modifier=Modifier.fillMaxWidth())
        Button(onClick=onGenerate, enabled=prompt.isNotBlank(), modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.AutoAwesome,"Generate",Modifier.padding(end=8.dp));Text("GENERATE MY AI") }
        Divider()
        Text("Personality settings", style=MaterialTheme.typography.titleLarge)
        OutlinedTextField(value=draft.name, onValueChange={onDraft(draft.copy(name=it))}, label={Text("AI name")}, modifier=Modifier.fillMaxWidth())
        OutlinedTextField(value=draft.description, onValueChange={onDraft(draft.copy(description=it))}, label={Text("Personality description")}, minLines=3, modifier=Modifier.fillMaxWidth())
        SliderField("Humor",draft.humor){onDraft(draft.copy(humor=it))}
        SliderField("Sarcasm",draft.sarcasm){onDraft(draft.copy(sarcasm=it))}
        SliderField("Intelligence style",draft.intelligence){onDraft(draft.copy(intelligence=it))}
        SliderField("Friendliness",draft.friendliness){onDraft(draft.copy(friendliness=it))}
        SliderField("Attitude",draft.attitude){onDraft(draft.copy(attitude=it))}
        OutlinedTextField(value=draft.accent, onValueChange={onDraft(draft.copy(accent=it))}, label={Text("Accent / speech style")}, modifier=Modifier.fillMaxWidth())
        OutlinedTextField(value=draft.customInstructions, onValueChange={onDraft(draft.copy(customInstructions=it))}, label={Text("Extra instructions")}, minLines=3, modifier=Modifier.fillMaxWidth())
        Button(onClick=onSave, modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.Save,"Save");Text(" SAVE & START CHAT") }
    }
}

@Composable
fun SliderField(label:String,value:Int,onChange:(Int)->Unit) {
    Column { Row { Text(label,Modifier.weight(1f));Text("$value%", color=Color(0xFFB9A6FF)) }; Slider(value=value.toFloat(), onValueChange={onChange(it.toInt())}, valueRange=0f..100f) }
}

@Composable
fun ChatScreen(ai:AIPersonality, messages:List<ChatLine>, send:(String)->Unit, input:String, onInput:(String)->Unit, modifier:Modifier) {
    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(Color(0xFF252238)).padding(14.dp), verticalAlignment=Alignment.CenterVertically) { Column { Text(ai.name, fontWeight=FontWeight.Bold);Text("Personality active • ${ai.accent}", style=MaterialTheme.typography.bodySmall, color=Color(0xFFB9A6FF)) } }
        LazyColumn(modifier=Modifier.weight(1f).fillMaxWidth().padding(12.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
            items(messages) { line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement=if(line.fromUser)Arrangement.End else Arrangement.Start) {
                    Surface(color=if(line.fromUser)Color(0xFF57418B) else Color(0xFF242432), shape=RoundedCornerShape(18.dp), modifier=Modifier.widthIn(max=320.dp)) { Text(line.text, Modifier.padding(12.dp)) }
                }
            }
        }
        Row(Modifier.padding(10.dp), verticalAlignment=Alignment.CenterVertically) {
            OutlinedTextField(value=input, onValueChange=onInput, placeholder={Text("Message ${ai.name}...")}, modifier=Modifier.weight(1f), maxLines=4)
            IconButton(onClick={if(input.isNotBlank()){send(input.trim());onInput("")}}) { Icon(Icons.Default.Send,"Send") }
        }
        Text("Demo mode: connect a secure AI backend for real responses.", style=MaterialTheme.typography.labelSmall, color=Color.Gray, modifier=Modifier.padding(horizontal=12.dp, vertical=4.dp))
    }
}

@Composable
fun SettingsScreen(modifier:Modifier,onBack:()->Unit) {
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("Settings",style=MaterialTheme.typography.headlineLarge)
        Text("My AI is a starter project. For real AI chat, add a backend API URL and connect the app through that backend. Never place provider secret keys directly in an Android APK.")
        Text("Planned integrations",style=MaterialTheme.typography.titleMedium)
        Text("• AI model API / secure backend\n• Speech-to-text and text-to-speech\n• Internet search\n• Photo and file understanding\n• Memory management")
        Button(onClick=onBack){Text("Back")}
    }
}
