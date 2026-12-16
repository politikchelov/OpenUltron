package ai.openultron.app

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

private val Ink = Color(0xFF05070B)
private val Panel = Color(0xFF0B1018)
private val Panel2 = Color(0xFF101722)
private val Blue = Color(0xFF3478F6)
private val Cyan = Color(0xFF8AAFFF)
private val Muted = Color(0xFF8993A4)
private val White = Color(0xFFF2F4F8)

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
private data class Project(val name: String, val subtitle: String, val symbol: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UltronApp(onSpeak: (String) -> Unit) {
    val appContext = LocalContext.current
    val preferences = remember { appContext.getSharedPreferences("openultron_settings", android.content.Context.MODE_PRIVATE) }
    var server by remember { mutableStateOf(preferences.getString("backend_url", "http://10.0.2.2:8000") ?: "http://10.0.2.2:8000") }
    var draft by remember { mutableStateOf("") }
    var task by remember { mutableStateOf("") }
    var useMemory by remember { mutableStateOf(true) }
    var page by remember { mutableStateOf("home") }
    var showSettings by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var toolResult by remember { mutableStateOf<String?>(null) }
    var newProject by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }
    val projects = remember { mutableStateListOf(
        Project("Miraku", "Веб-проект · 2 ч назад", "M"),
        Project("ULTRON CORE", "AI-система · 1 д назад", "U")
    ) }
    val history = remember { mutableStateListOf(ChatLine("assistant", "Система активна. Чем займёмся?")) }
    val scope = rememberCoroutineScope()
    val api = remember(server) { OpenUltronApi(server) }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { draft = it }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Blue, background = Ink, surface = Panel, onSurface = White,
        onBackground = White, secondary = Cyan
    )) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF080D18), Ink, Color(0xFF07090E))))) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (showSettings) {
                        SettingsScreen(server, { value -> server = value; preferences.edit().putString("backend_url", value.trim()).apply() }, { showSettings = false })
                    } else {
                        when (page) {
                            "home" -> HomeScreen(projects, onNew = { newProject = true }, onProject = { page = "chat" }, onAgent = { page = "agent" })
                            "projects" -> ProjectsScreen(projects, onProject = { page = "chat" }, onNew = { newProject = true })
                            "chat" -> ChatScreen(history, draft, { draft = it }, busy, error, useMemory,
                                { useMemory = it }, onSpeak, onVoice = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                                    }
                                    runCatching { voiceLauncher.launch(intent) }.onFailure { error = "Голосовой ввод недоступен" }
                                }, onSend = {
                                    val prompt = draft.trim()
                                    if (prompt.isNotBlank() && !busy) {
                                        draft = ""; history.add(ChatLine("user", prompt)); busy = true; error = null
                                        scope.launch {
                                            try { history.add(ChatLine("assistant", api.chat(history.map { it.role to it.text }, useMemory))) }
                                            catch (e: Exception) { error = e.message ?: "Нет соединения с backend" }
                                            finally { busy = false }
                                        }
                                    }
                                })
                            "agent" -> AgentScreen(task, { task = it }, busy, toolResult, error, onRun = {
                                if (task.isNotBlank() && !busy) {
                                    busy = true; error = null; toolResult = null
                                    scope.launch {
                                        try { toolResult = api.plan(task) }
                                        catch (e: Exception) { error = e.message ?: "Нет соединения с backend" }
                                        finally { busy = false }
                                    }
                                }
                            })
                            else -> ProfileScreen(onSettings = { showSettings = true })
                        }
                    }
                }
                BottomBar(page, { key -> showSettings = false; page = key })
            }
            if (newProject) {
                AlertDialog(
                    onDismissRequest = { newProject = false },
                    containerColor = Panel2,
                    title = { Text("Новый проект", color = White) },
                    text = {
                        OutlinedTextField(value = projectName, onValueChange = { projectName = it },
                            placeholder = { Text("Название проекта") }, singleLine = true)
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            if (projectName.isNotBlank()) projects.add(0, Project(projectName.trim(), "Новый проект · только что", "✦"))
                            projectName = ""; newProject = false
                        }) { Text("Создать") }
                    },
                    dismissButton = { TextButton(onClick = { newProject = false }) { Text("Отмена") } }
                )
            }
            if (!showSettings) {
                IconButton(onClick = { showSettings = true }, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                    Icon(Icons.Default.Settings, "Настройки", tint = Muted)
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(projects: List<Project>, onNew: () -> Unit, onProject: () -> Unit, onAgent: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 58.dp, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UltronMark(34.dp)
            Spacer(Modifier.width(10.dp))
            Text("Open", color = White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("Ultron", color = Blue, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("✦", color = Color(0xFFFFC86A), fontSize = 23.sp)
        }
        Spacer(Modifier.height(34.dp))
        Text("Добрый вечер.", color = White, fontSize = 29.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp)
        Spacer(Modifier.height(5.dp))
        Text("Чем займёмся сегодня?", color = Muted, fontSize = 15.sp)
        Spacer(Modifier.height(22.dp))
        Row(
            Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(17.dp))
                .background(Brush.horizontalGradient(listOf(Blue, Color(0xFF2860D9))))
                .clickable { onNew() }.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Add, null, tint = White)
            Spacer(Modifier.width(8.dp))
            Text("Новый проект", color = White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(30.dp))
        SectionHeading("Недавние проекты", "Все")
        Spacer(Modifier.height(12.dp))
        projects.take(3).forEach { project ->
            ProjectCard(project, onProject)
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(18.dp))
        SectionHeading("Активность", "Сегодня")
        Spacer(Modifier.height(15.dp))
        ActivityRow("Обновление API", "Задача завершена", "19:47", Icons.Default.Code)
        Spacer(Modifier.height(17.dp))
        ActivityRow("OpenUltron", "Создан проект", "15:20", Icons.Default.SmartToy)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).clickable { onAgent() }.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Code, null, tint = Cyan)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Coding Agent", color = White, fontWeight = FontWeight.SemiBold)
                Text("Перейти к задачам разработки", color = Muted, fontSize = 12.sp)
            }
            Icon(Icons.Default.ArrowForward, null, tint = Muted)
        }
    }
}

@Composable
private fun ProjectsScreen(projects: List<Project>, onProject: () -> Unit, onNew: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp).padding(top = 50.dp)) {
        Text("Проекты", color = White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Твои идеи и разработки в одном месте", color = Muted)
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel2).clickable { onNew() }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Add, null, tint = Cyan); Spacer(Modifier.width(10.dp)); Text("Создать проект", color = White)
        }
        Spacer(Modifier.height(16.dp))
        projects.forEach { ProjectCard(it, onProject); Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun ProjectCard(project: Project, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Panel).border(1.dp, Color(0xFF202B3D), RoundedCornerShape(17.dp))
        .clickable { onClick() }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(58.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Color(0xFF203B68), Color(0xFF111C30)))),
            contentAlignment = Alignment.Center) {
            if (project.symbol == "U") UltronMark(32.dp) else Text(project.symbol, color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(project.name, color = White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Text(project.subtitle, color = Muted, fontSize = 12.sp)
        }
        Icon(Icons.Default.ArrowForward, null, tint = Muted, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun SectionHeading(title: String, action: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Text(action, color = Blue, fontSize = 13.sp)
    }
}

@Composable
private fun ActivityRow(title: String, subtitle: String, time: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF142B50)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Cyan, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        Text(time, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun ChatScreen(
    history: List<ChatLine>, draft: String, onDraft: (String) -> Unit, busy: Boolean, error: String?,
    useMemory: Boolean, onMemory: (Boolean) -> Unit, onSpeak: (String) -> Unit,
    onVoice: () -> Unit, onSend: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(top = 50.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFF17294C)), contentAlignment = Alignment.Center) {
                Text("✦", color = Blue, fontSize = 20.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text("Gemini", color = White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text("  ▾", color = Blue)
            Spacer(Modifier.weight(1f))
            Text("ПАМЯТЬ", color = Muted, fontSize = 10.sp)
            Switch(checked = useMemory, onCheckedChange = onMemory)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(history) { line ->
                val user = line.role == "user"
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (user) Alignment.End else Alignment.Start) {
                    if (!user) Text("OPENULTRON", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Box(Modifier.widthIn(max = 310.dp).clip(RoundedCornerShape(18.dp))
                        .background(if (user) Color(0xFF1A263A) else Panel2)
                        .border(1.dp, Color(0xFF25334A), RoundedCornerShape(18.dp)).padding(15.dp)) {
                        Text(line.text, color = White, fontSize = 14.sp, lineHeight = 21.sp)
                    }
                    if (!user) TextButton(onClick = { onSpeak(line.text) }) { Text("▶ Озвучить", color = Cyan, fontSize = 12.sp) }
                }
            }
            if (busy) item { CircularProgressIndicator(color = Blue, modifier = Modifier.size(22.dp)) }
            error?.let { item { Text(it, color = Color(0xFFFF7777), fontSize = 12.sp) } }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp).clip(RoundedCornerShape(20.dp))
            .background(Panel2).border(1.dp, Color(0xFF26344B), RoundedCornerShape(20.dp)).padding(7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVoice) { Icon(Icons.Default.Mic, null, tint = Cyan) }
            BasicTextField(value = draft, onValueChange = onDraft, modifier = Modifier.weight(1f).padding(horizontal = 7.dp),
                textStyle = LocalTextStyle.current.copy(color = White, fontSize = 14.sp),
                decorationBox = { inner -> if (draft.isEmpty()) Text("Написать сообщение…", color = Muted, fontSize = 14.sp); inner() })
            IconButton(onClick = onSend, enabled = draft.isNotBlank() && !busy,
                modifier = Modifier.clip(RoundedCornerShape(13.dp)).background(Blue)) {
                Icon(Icons.Default.Send, null, tint = White)
            }
        }
    }
}

@Composable
private fun AgentScreen(task: String, onTask: (String) -> Unit, busy: Boolean, result: String?, error: String?, onRun: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp).padding(top = 58.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Агент", color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF142A4F)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.SmartToy, null, tint = Cyan)
            }
        }
        Spacer(Modifier.height(28.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Panel).padding(22.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(116.dp).border(2.dp, Brush.sweepGradient(listOf(Blue, Cyan, Blue)), CircleShape).padding(13.dp)
                    .border(1.dp, Color(0xFF263E70), CircleShape), contentAlignment = Alignment.Center) { UltronMark(54.dp) }
                Spacer(Modifier.height(18.dp))
                Text(if (busy) "OpenUltron работает…" else "Готов к работе", color = White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Text("Планирование задач разработки", color = Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(22.dp))
        AgentStep("Анализ задачи", "Подготовка плана", true)
        AgentStep("Изменение файлов", "Требует отдельного подтверждения", busy)
        AgentStep("Проверка тестов", "После применения изменений", false)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(value = task, onValueChange = onTask, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Опиши задачу для Coding Agent") }, minLines = 2, shape = RoundedCornerShape(15.dp))
        Spacer(Modifier.height(10.dp))
        Button(onClick = onRun, enabled = task.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(15.dp)) { Text(if (busy) "Анализирую…" else "Запустить агента") }
        result?.let { Text(it, color = White, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp)) }
        error?.let { Text(it, color = Color(0xFFFF7777), fontSize = 12.sp) }
    }
}

@Composable
private fun AgentStep(title: String, subtitle: String, active: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(if (active) Blue else Panel2), contentAlignment = Alignment.Center) {
            if (active) Icon(Icons.Default.Check, null, tint = White, modifier = Modifier.size(17.dp))
            else Box(Modifier.size(8.dp).clip(CircleShape).background(Muted))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ProfileScreen(onSettings: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp).padding(top = 58.dp)) {
        Text("Профиль", color = White, fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(28.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Panel).border(1.dp, Color(0xFF202A39), RoundedCornerShape(22.dp)).padding(vertical = 26.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(88.dp).clip(CircleShape).background(Panel2).border(1.dp, Color(0xFF34445D), CircleShape), contentAlignment = Alignment.Center) { UltronMark(52.dp) }
                Spacer(Modifier.height(15.dp))
                Text("OpenUltron", color = White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text("Персональный AI-ассистент", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Text("OPEN SOURCE  ·  GEMINI", color = Cyan, fontSize = 10.sp, letterSpacing = 1.4.sp)
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("ПРИЛОЖЕНИЕ", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(9.dp))
        ProfileRow("Настройки", "Подключение и параметры", Icons.Default.Settings, onSettings)
        ProfileRow("О приложении", "Версия и лицензия MIT", Icons.Default.Check, onSettings)
    }
}

@Composable
private fun ProfileRow(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(15.dp)).background(Panel).clickable { onClick() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Cyan, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        Icon(Icons.Default.ArrowForward, null, tint = Muted, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun SettingsScreen(server: String, onServer: (String) -> Unit, onDone: () -> Unit) {
    var showKeyHelp by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(top = 34.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDone) { Icon(Icons.Default.ArrowBack, null, tint = White) }
            Spacer(Modifier.width(6.dp))
            Column {
                Text("Настройки", color = White, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
                Text("Подключение и параметры", color = Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("ПОДКЛЮЧЕНИЕ", color = Cyan, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).border(1.dp, Color(0xFF202A39), RoundedCornerShape(18.dp)).padding(16.dp)) {
            Text("Адрес OpenUltron Backend", color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = server, onValueChange = onServer, modifier = Modifier.fillMaxWidth(),
                singleLine = true, label = { Text("Backend URL") }, placeholder = { Text("https://your-server.com") })
            Spacer(Modifier.height(8.dp))
            Text("Эмулятор: http://10.0.2.2:8000\nТелефон: IP компьютера в той же Wi-Fi сети. Для удалённого сервера используй HTTPS.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.height(18.dp))
        Text("МОДЕЛЬ И API", color = Cyan, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).border(1.dp, Color(0xFF202A39), RoundedCornerShape(18.dp)).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Gemini API", color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text("Провайдер модели на сервере", color = Muted, fontSize = 11.sp)
                }
                Text("GEMINI", color = Cyan, fontSize = 10.sp, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text("API-ключ и модель задаются в конфигурации backend:", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Text("MODEL_BASE_URL\nMODEL_API_KEY\nMODEL_NAME", color = White, fontSize = 12.sp, lineHeight = 19.sp,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Panel2).padding(12.dp))
            TextButton(onClick = { showKeyHelp = !showKeyHelp }) {
                Text(if (showKeyHelp) "Скрыть инструкцию" else "Как добавить API-ключ?", color = Cyan)
            }
            if (showKeyHelp) {
                Text("Открой настройки backend-хостинга и добавь MODEL_API_KEY как Secret/Environment Variable. Не вставляй секретный ключ в публичный код или GitHub. После сохранения перезапусти backend.", color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) { Text("Сохранить и вернуться") }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun BottomBar(page: String, onPage: (String) -> Unit) {
    val items = listOf(
        Triple("home", "Главная", Icons.Default.Home),
        Triple("projects", "Проекты", Icons.Default.FolderOpen),
        Triple("chat", "Gemini", Icons.Default.SmartToy),
        Triple("agent", "Агент", Icons.Default.Code),
        Triple("profile", "Профиль", Icons.Default.Person)
    )
    Row(Modifier.fillMaxWidth().background(Color(0xFF070A10)).border(1.dp, Color(0xFF151D2A)).padding(horizontal = 4.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
        items.forEach { (key, label, icon) ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { onPage(key) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, tint = if (page == key) Blue else Muted, modifier = Modifier.size(21.dp))
                Spacer(Modifier.height(3.dp))
                Text(label, color = if (page == key) Blue else Muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun UltronMark(size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val outer = Path().apply {
            moveTo(w * .18f, h * .20f); lineTo(w * .37f, h * .09f); lineTo(w * .37f, h * .65f)
            lineTo(w * .50f, h * .78f); lineTo(w * .63f, h * .65f); lineTo(w * .63f, h * .09f)
            lineTo(w * .82f, h * .20f); lineTo(w * .82f, h * .73f); lineTo(w * .50f, h * .96f)
            lineTo(w * .18f, h * .73f); close()
        }
        drawPath(outer, Brush.linearGradient(listOf(Color(0xFFEAF5FF), Color(0xFF3478FF), Color(0xFF8AD8FF))))
        val core = Path().apply {
            moveTo(w * .50f, h * .02f); lineTo(w * .66f, h * .12f); lineTo(w * .66f, h * .61f)
            lineTo(w * .50f, h * .74f); lineTo(w * .34f, h * .61f); lineTo(w * .34f, h * .12f); close()
        }
        drawPath(core, Brush.verticalGradient(listOf(Color(0xFF2670FF), Color(0xFF0750D8))))
        val cut = Path().apply {
            moveTo(w * .50f, h * .18f); lineTo(w * .57f, h * .23f); lineTo(w * .57f, h * .55f)
            lineTo(w * .50f, h * .61f); lineTo(w * .43f, h * .55f); lineTo(w * .43f, h * .23f); close()
        }
        drawPath(cut, Color(0xFF0A1425))
    }
}
