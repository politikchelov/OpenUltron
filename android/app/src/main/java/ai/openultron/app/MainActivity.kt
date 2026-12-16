package ai.openultron.app

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var speaker: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speaker = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) speaker?.language = Locale("ru")
        }
        setContent { UltronApp(onSpeak = { speaker?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "ultron-reply") }) }
    }

    override fun onDestroy() {
        speaker?.shutdown()
        super.onDestroy()
    }
}

private data class ChatLine(val role: String, val text: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UltronApp(onSpeak: (String) -> Unit) {
    var server by remember { mutableStateOf("http://10.0.2.2:8000") }
    var draft by remember { mutableStateOf("") }
    var task by remember { mutableStateOf("") }
    var useMemory by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var toolResult by remember { mutableStateOf<String?>(null) }
    val history = remember { mutableStateListOf(ChatLine("assistant", "Система активна. Ожидаю задачу.")) }
    val scope = rememberCoroutineScope()
    val api = remember(server) { OpenUltronApi(server) }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) draft = spoken
    }

    MaterialTheme(
        colorScheme = androidx.compose.material3.darkColorScheme(
            primary = Color(0xFF62E6FF),
            background = Color(0xFF080D16),
            surface = Color(0xFF111B2A),
            onSurface = Color(0xFFEAF5FF)
        )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("OPENULTRON", fontWeight = FontWeight.Black)
                            Text("PERSONAL INTELLIGENCE SYSTEM", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    actions = {
                        IconButton(onClick = { showTools = !showTools }) { Icon(Icons.Default.Settings, "Инструменты") }
                    }
                )
            },
            containerColor = Color(0xFF080D16)
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).background(
                    Brush.verticalGradient(listOf(Color(0xFF101E32), Color(0xFF080D16)))
                ).padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("● ONLINE INTERFACE", color = Color(0xFF62E6FF), style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.weight(1f))
                    Text("GEMINI CORE", color = Color(0xFF9AAFC5), style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.height(12.dp))

                if (showSettings) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111B2A))) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Подключение к backend", fontWeight = FontWeight.Bold)
                            OutlinedTextField(server, { server = it }, label = { Text("Backend URL") }, modifier = Modifier.fillMaxWidth())
                            Text("Эмулятор: http://10.0.2.2:8000 · Телефон: IP компьютера в Wi-Fi", style = MaterialTheme.typography.bodySmall)
                            Button(onClick = { showSettings = false }) { Text("Готово") }
                        }
                    }
                } else if (showTools) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111B2A))) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("CODING TOOLS", fontWeight = FontWeight.Bold, color = Color(0xFF62E6FF))
                            Text("Планировщик задач подключён к /v1/agent/plan. Изменения файлов требуют отдельного подтверждения.")
                            OutlinedTextField(task, { task = it }, label = { Text("Опиши задачу для Coding Agent") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                            Button(enabled = !busy && task.isNotBlank(), onClick = {
                                busy = true; error = null; toolResult = null
                                scope.launch {
                                    try { toolResult = api.plan(task) }
                                    catch (e: Exception) { error = e.message ?: "Не удалось связаться с backend" }
                                    finally { busy = false }
                                }
                            }) { Text("Составить план") }
                            toolResult?.let { Text(it) }
                            Button(onClick = { showTools = false; showSettings = true }) { Text("Настройки сервера") }
                            Button(onClick = { showTools = false }) { Text("Назад к чату") }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ПАМЯТЬ", style = MaterialTheme.typography.labelSmall)
                        Switch(checked = useMemory, onCheckedChange = { useMemory = it })
                        Spacer(Modifier.weight(1f))
                        Text("VOICE READY", color = Color(0xFF62E6FF), style = MaterialTheme.typography.labelSmall)
                    }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(history) { line ->
                            val isAssistant = line.role == "assistant"
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isAssistant) Color(0xFF14263B) else Color(0xFF20374A)
                                )
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(if (isAssistant) "ULTRON" else "YOU", color = Color(0xFF62E6FF), style = MaterialTheme.typography.labelSmall)
                                    Spacer(Modifier.height(5.dp))
                                    Text(line.text)
                                    if (isAssistant) {
                                        Text("Озвучить", color = Color(0xFF62E6FF), modifier = Modifier.padding(top = 8.dp))
                                        Button(onClick = { onSpeak(line.text) }) { Text("▶ Голос") }
                                    }
                                }
                            }
                        }
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (busy) CircularProgressIndicator()
                    HorizontalDivider(color = Color(0xFF26384D))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Задай вопрос системе…") },
                            maxLines = 4
                        )
                        IconButton(onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                            }
                            runCatching { voiceLauncher.launch(intent) }.onFailure { error = "Голосовой ввод недоступен на этом устройстве" }
                        }) { Icon(Icons.Default.Mic, "Голосовой ввод", tint = Color(0xFF62E6FF)) }
                        IconButton(enabled = !busy && draft.isNotBlank(), onClick = {
                            val prompt = draft.trim()
                            draft = ""
                            history.add(ChatLine("user", prompt))
                            busy = true; error = null
                            scope.launch {
                                try {
                                    val answer = api.chat(history.map { it.role to it.text }, useMemory)
                                    history.add(ChatLine("assistant", answer))
                                } catch (e: Exception) {
                                    error = e.message ?: "Не удалось связаться с backend"
                                } finally { busy = false }
                            }
                        }) { Icon(Icons.Default.Send, "Отправить", tint = Color(0xFF62E6FF)) }
                    }
                    Text("Open-source · Gemini backend · Actions require approval", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8096AD))
                }
            }
        }
    }
}
