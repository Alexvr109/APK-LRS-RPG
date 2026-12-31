package de.lrspenandpaper.app

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale.GERMANY) ?: TextToSpeech.LANG_NOT_SUPPORTED
                ttsReady = result >= TextToSpeech.LANG_AVAILABLE
                tts?.setSpeechRate(0.85f)
            }
        }
        val prefs = getSharedPreferences("lrs", Context.MODE_PRIVATE)
        val speak = { text: String ->
            if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "text")
            else Toast.makeText(this, "Vorlesen ist auf diesem Gerät nicht verfügbar.", Toast.LENGTH_SHORT).show()
            Unit
        }
        // Symbole in Status- und Navigationsleiste passend zum Farbschema.
        val bars = { dark: Boolean ->
            val style = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            enableEdgeToEdge(style, style)
        }
        setContent { LrsApp(prefs, speak, bars) }
    }

    override fun onStop() { tts?.stop(); super.onStop() }
    override fun onDestroy() { tts?.shutdown(); super.onDestroy() }
}

private enum class Screen { HOME, SLOTS, CHARACTER, ADVENTURE, GAME, SETTINGS }
private const val SLOTS = 3

private data class Settings(val fontScale: Float, val lineSpacing: Float, val theme: String)

private fun load(prefs: SharedPreferences, slot: Int) = SaveCodec.decode(prefs.getString("slot$slot", null))

private val contrast = darkColorScheme(
    primary = Color.Yellow, onPrimary = Color.Black, secondaryContainer = Color.Yellow,
    onSecondaryContainer = Color.Black, background = Color.Black, onBackground = Color.White,
    surface = Color.Black, onSurface = Color.White, surfaceVariant = Color.Black,
    onSurfaceVariant = Color.White, surfaceContainer = Color.Black, surfaceContainerHigh = Color.Black,
    surfaceContainerHighest = Color.Black, surfaceContainerLow = Color.Black,
    outline = Color.White, error = Color(0xFFFF8A80)
)

@Composable
private fun AppTheme(settings: Settings, content: @Composable () -> Unit) {
    val colors = when (settings.theme) {
        "Dunkel" -> darkColorScheme()
        "Hoher Kontrast" -> contrast
        else -> lightColorScheme()
    }
    val base = Typography()
    val line = settings.lineSpacing.em
    val typography = base.copy(
        headlineMedium = base.headlineMedium.copy(lineHeight = line),
        headlineSmall = base.headlineSmall.copy(lineHeight = line),
        titleLarge = base.titleLarge.copy(lineHeight = line),
        titleMedium = base.titleMedium.copy(lineHeight = line),
        bodyLarge = base.bodyLarge.copy(lineHeight = line),
        bodyMedium = base.bodyMedium.copy(lineHeight = line),
        bodySmall = base.bodySmall.copy(lineHeight = line),
        labelLarge = base.labelLarge.copy(lineHeight = line)
    )
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * settings.fontScale)) {
        MaterialTheme(colorScheme = colors, typography = typography, content = content)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LrsApp(prefs: SharedPreferences, speak: (String) -> Unit, bars: (Boolean) -> Unit) {
    var screen by remember { mutableStateOf(Screen.HOME) }
    var settings by remember { mutableStateOf(Settings(
        prefs.getFloat("font", 1.1f), prefs.getFloat("line", 1.5f), prefs.getString("theme", "Hell") ?: "Hell")) }
    var slot by remember { mutableIntStateOf(prefs.getInt("lastSlot", 1)) }
    var game by remember { mutableStateOf(load(prefs, slot)) }
    var hero by remember { mutableStateOf<Hero?>(null) }

    // Automatisches Speichern: jede Änderung geht sofort in den aktiven Platz.
    fun save(state: GameState) {
        game = state
        prefs.edit().putString("slot$slot", SaveCodec.encode(state)).putInt("lastSlot", slot).apply()
    }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    LaunchedEffect(settings.theme) { bars(settings.theme != "Hell") }

    AppTheme(settings) {
        Scaffold(topBar = {
            TopAppBar(title = { Text("LRS Pen & Paper") }, navigationIcon = {
                if (screen != Screen.HOME) TextButton(onClick = { screen = Screen.HOME }) { Text("Zurück") }
            })
        }) { padding ->
            key(screen, game?.scene, game?.turns) {
                Column(
                    Modifier.padding(padding).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (screen) {
                        Screen.HOME -> {
                            Text("Willkommen im Abenteuer!", style = MaterialTheme.typography.headlineMedium)
                            if (game != null) BigButton("Weiterspielen: ${game!!.hero.name}") { screen = Screen.GAME }
                            BigButton("Neues Spiel / Spielstände") { screen = Screen.SLOTS }
                            BigButton("Einstellungen") { screen = Screen.SETTINGS }
                        }
                        Screen.SLOTS -> SlotScreen(prefs,
                            onLoad = { n -> slot = n; game = load(prefs, n)
                                prefs.edit().putInt("lastSlot", n).apply(); screen = Screen.GAME },
                            onNew = { n -> slot = n; game = null; screen = Screen.CHARACTER },
                            onDelete = { n -> prefs.edit().remove("slot$n").apply(); if (n == slot) game = null })
                        Screen.CHARACTER -> CharacterScreen { hero = it; screen = Screen.ADVENTURE }
                        Screen.ADVENTURE -> {
                            val chosen = hero ?: game?.hero
                            Text("Wähle ein Abenteuer", style = MaterialTheme.typography.headlineMedium)
                            Content.adventures.forEach { adventure ->
                                BigButton(adventure.title) {
                                    if (chosen != null) { val friend = game?.takeIf { it.hero == chosen }?.companion ?: ""
                                        save(Engine.start(chosen, adventure.id, friend)); hero = null; screen = Screen.GAME }
                                }
                            }
                        }
                        Screen.GAME -> game?.let { state ->
                            GameScreen(state, ::save, speak) { hero = state.hero; screen = Screen.ADVENTURE }
                        }
                        Screen.SETTINGS -> SettingsScreen(settings) {
                            settings = it
                            prefs.edit().putFloat("font", it.fontScale).putFloat("line", it.lineSpacing)
                                .putString("theme", it.theme).apply()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BigButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Info(title: String, text: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (text.isNotEmpty()) Text(text)
        }
    }
}

@Composable
private fun SlotScreen(prefs: SharedPreferences, onLoad: (Int) -> Unit, onNew: (Int) -> Unit, onDelete: (Int) -> Unit) {
    var version by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf<Int?>(null) }
    Text("Spielstände", style = MaterialTheme.typography.headlineMedium)
    Text("Dein Spiel wird von selbst gespeichert.")
    for (n in 1..SLOTS) {
        val state = remember(n, version) { load(prefs, n) }
        if (state == null) {
            BigButton("Platz $n: Neues Spiel") { onNew(n) }
        } else {
            Info("Platz $n: ${state.hero.name}",
                "${state.hero.archetype} · ${Engine.adventure(state).title} · Szene ${state.scene + 1}")
            BigButton("Platz $n laden") { onLoad(n) }
            TextButton(onClick = { confirm = n }) { Text("Platz $n löschen") }
        }
    }
    confirm?.let { n ->
        AlertDialog(onDismissRequest = { confirm = null },
            title = { Text("Wirklich löschen?") },
            text = { Text("Platz $n ist dann leer.") },
            confirmButton = { TextButton(onClick = { onDelete(n); version++; confirm = null }) { Text("Löschen") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Behalten") } })
    }
}

@Composable
private fun CharacterScreen(onDone: (Hero) -> Unit) {
    var name by remember { mutableStateOf("") }
    var archetype by remember { mutableStateOf(Content.archetypes.first()) }
    var attributes by remember { mutableStateOf(Content.attributes.keys.associateWith { 10 }) }
    var free by remember { mutableStateOf(emptySet<String>()) }
    val remaining = 60 - attributes.values.sum()

    Text("Deine Figur", style = MaterialTheme.typography.headlineMedium)
    OutlinedTextField(name, { name = it.take(20) }, label = { Text("Name") }, singleLine = true,
        modifier = Modifier.fillMaxWidth())

    Text("Wer bist du?", style = MaterialTheme.typography.titleLarge)
    Content.archetypes.forEach { a ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = a == archetype, onClick = { archetype = a; free = emptySet() })
            Column {
                Text(a.name, style = MaterialTheme.typography.titleMedium)
                Text("Kann gut: ${a.fixed.joinToString()}")
            }
        }
    }

    Text("Punkte verteilen", style = MaterialTheme.typography.titleLarge)
    Text(if (remaining == 0) "Alle 60 Punkte sind verteilt." else "Noch frei: $remaining Punkte. Du brauchst genau 60.")
    Content.attributes.forEach { (id, label) ->
        val value = attributes.getValue(id)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$label: $value", Modifier.weight(1f))
            OutlinedButton(onClick = { attributes = attributes + (id to value - 1) }, enabled = value > 6) { Text("−") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = { attributes = attributes + (id to value + 1) },
                enabled = value < 15 && remaining > 0) { Text("+") }
        }
    }

    Text("Wähle 2 Fähigkeiten", style = MaterialTheme.typography.titleLarge)
    Content.skills.filter { it.name !in archetype.fixed }.forEach { skill ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = skill.name in free, enabled = skill.name in free || free.size < 2,
                onCheckedChange = { free = if (it) free + skill.name else free - skill.name })
            Text(skill.name)
        }
    }

    val ready = name.isNotBlank() && remaining == 0 && free.size == 2
    BigButton("Fertig", ready) { onDone(Hero(name.trim(), archetype.name, attributes, archetype.fixed + free)) }
    if (!ready) Text("Es fehlt noch: Name, 60 Punkte oder 2 Fähigkeiten.", color = MaterialTheme.colorScheme.error)
}

@Composable
private fun GameScreen(state: GameState, update: (GameState) -> Unit, speak: (String) -> Unit, onNext: () -> Unit) {
    var tab by remember { mutableStateOf("Spiel") }
    var input by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf(emptyList<Int>()) }
    val adventure = Engine.adventure(state)
    val scene = adventure.scenes[state.scene]

    fun choose(index: Int) {
        input = ""; hint = ""; suggestions = emptyList()
        update(Engine.choose(state, index))
    }

    Text("${state.hero.name} · LP ${state.lp} von ${Engine.maxLp(state.hero)}", style = MaterialTheme.typography.titleMedium)
    // Zwei Reihen, damit auch bei großer Schrift alles sichtbar bleibt.
    listOf(listOf("Spiel", "Inventar"), listOf("Tagebuch", "Karte")).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { label -> FilterChip(selected = tab == label, onClick = { tab = label }, label = { Text(label) }) }
        }
    }

    when (tab) {
        "Spiel" -> {
            Text(adventure.title, style = MaterialTheme.typography.titleLarge)
            if (state.finished) {
                val rescued = if ("gerettet" in state.flags) "\nDer Bergmann ist in Sicherheit. Du hast ihm geholfen!" else ""
                val heirloom = if (adventure.id == "map") "\nDein Erbstück: ${Engine.archetype(state).heirloom}." else ""
                val text = "${state.message}\n\n${adventure.ending}\nOrt: ${Engine.archetype(state).home}.$heirloom$rescued"
                Text(text)
                OutlinedButton(onClick = { speak(text) }) { Text("Vorlesen") }
                BigButton("Nächstes Abenteuer", onClick = onNext)
                return
            }
            Text("Ort: ${scene.place}" + if (adventure.id == "map") " · Wasser: ${tides[state.turns % 3]}" else "")
            Info("Was ist passiert?", state.message)
            Text(scene.text, style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = { speak("${state.message} ${scene.text}") }) { Text("Vorlesen") }
            if (state.enemyLp > 0) {
                val enemy = enemies.getValue(scene.options[state.fight].label)
                Info("Kampf: ${enemy.name}", "Gegner: ${state.enemyLp} von ${enemy.lp} LP")
                if (state.companion.isNotEmpty()) Text("Dein Begleiter: ${state.companion}")
                if (state.hidden > 0) Text("Du bist unsichtbar.")
                if (state.weakened > 0) Text("Der Gegner ist geschwächt.")
                BigButton(if (state.hidden > 0) "Überraschungsangriff" else "Angreifen") { update(Engine.act(state, "attack")) }
                powers[state.hero.archetype].orEmpty().forEach { power ->
                    val left = Engine.usesLeft(state, power)
                    BigButton("${power.label} (noch $left)", left > 0) { update(Engine.act(state, power.id)) }
                    Text(power.help)
                }
                OutlinedButton(onClick = { update(Engine.flee(state)) }) { Text("Zurückziehen") }
                return
            }
            scene.options.forEachIndexed { index, option ->
                val detail = if (option.label in enemies) "Kampf"
                    else if (option.attr == null) "ohne Würfel"
                    else "${Content.attributes[option.attr]}, Ziel ${option.sg}, Bonus ${Engine.bonus(state, option)}"
                BigButton("${option.label}\n($detail)", index !in state.blocked) { choose(index) }
            }
            OutlinedTextField(input, { input = it }, label = { Text("Oder schreibe, was du tust") },
                modifier = Modifier.fillMaxWidth())
            OutlinedButton(enabled = input.isNotBlank(), onClick = {
                suggestions = Engine.match(input, scene.options).filter { it !in state.blocked }
                hint = if (suggestions.isEmpty()) "Das habe ich nicht verstanden. Versuche andere Wörter oder tippe auf eine Wahl."
                    else "Meinst du das? Tippe zum Bestätigen."
            }) { Text("Prüfen") }
            if (hint.isNotEmpty()) Text(hint)
            suggestions.forEach { i -> OutlinedButton(onClick = { choose(i) }) { Text("Ja: ${scene.options[i].label}") } }
        }
        "Inventar" -> {
            if (state.items.isEmpty()) Text("Dein Inventar ist leer.")
            state.items.groupingBy { it }.eachCount().forEach { (item, count) ->
                val heal = healing[item]
                Info("$item × $count", heal?.let { "Heilt $it LP." } ?: "")
                if (heal != null && !state.finished) OutlinedButton(
                    enabled = state.lp < Engine.maxLp(state.hero),
                    onClick = { update(Engine.useItem(state, item)); tab = "Spiel" }
                ) { Text("$item benutzen") }
            }
        }
        "Tagebuch" -> state.journal.asReversed().forEach { Info(it, "") }
        "Karte" -> adventure.scenes.forEachIndexed { i, s ->
            val known = i <= state.scene
            Info(if (known) s.place else "Noch unbekannter Ort",
                if (i == state.scene) "Du bist hier." else if (known) "Besucht" else "")
        }
    }
}

@Composable
private fun SettingsScreen(settings: Settings, change: (Settings) -> Unit) {
    Text("Einstellungen", style = MaterialTheme.typography.headlineMedium)
    Text("Schriftgröße: ${(settings.fontScale * 100).toInt()} %")
    Slider(settings.fontScale, { change(settings.copy(fontScale = it)) }, valueRange = 0.9f..1.6f)
    Text("Zeilenabstand: ${String.format(Locale.GERMANY, "%.1f", settings.lineSpacing)}")
    Slider(settings.lineSpacing, { change(settings.copy(lineSpacing = it)) }, valueRange = 1.3f..2.0f)
    Text("Farben", style = MaterialTheme.typography.titleLarge)
    listOf("Hell", "Dunkel", "Hoher Kontrast").forEach { theme ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = settings.theme == theme, onClick = { change(settings.copy(theme = theme)) })
            Text(theme)
        }
    }
    Info("Beispiel", "Der Fluss rauscht. Du gehst langsam zum Ufer. Dort liegt ein Seil.")
}
