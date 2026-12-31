package de.lrspenandpaper.app

import kotlin.random.Random

data class Archetype(
    val name: String, val baseLp: Int, val fixed: List<String>, val home: String,
    val armor: Int, val equipment: List<String>, val heirloom: String
)

data class Skill(val name: String, val attributes: List<String>)

/** Eine Wahlmöglichkeit. attr == null bedeutet: ohne Würfelwurf. */
data class Option(
    val label: String, val keywords: String,
    val attr: String?, val skill: String?, val sg: Int,
    val success: String, val failure: String = "",
    val damage: Int = 0, val item: String? = null, val flag: String? = null
)

data class Scene(val place: String, val text: String, val options: List<Option>)
data class Adventure(val id: String, val title: String, val intro: String,
                     val startItems: List<String>, val scenes: List<Scene>, val ending: String)

data class Hero(val name: String, val archetype: String, val attributes: Map<String, Int>, val skills: List<String>)

data class GameState(
    val hero: Hero, val adventure: String, val scene: Int, val lp: Int,
    val items: List<String>, val journal: List<String>, val flags: Set<String>,
    val blocked: Set<Int>, val checkpointLp: Int, val checkpointItems: List<String>,
    val message: String, val turns: Int, val finished: Boolean,
    val enemyLp: Int = 0, val fight: Int = -1,
    val used: List<String> = emptyList(), val hidden: Int = 0, val weakened: Int = 0,
    val companion: String = ""
)

/** Sonderfähigkeit im Kampf. uses = Einsätze pro Kampf. */
data class Power(val id: String, val label: String, val uses: Int, val help: String)

val powers = mapOf(
    "Magier" to listOf(Power("spell", "Zauber: Funkenstrahl", 3, "Schaden 2+W3, Rüstung schützt nicht.")),
    "Barde" to listOf(
        Power("mock", "Spottlied", 1, "Gegner ist 3 Runden schwächer (-3)."),
        Power("lull", "Schlaflied", 2, "Kann den Gegner für eine Runde betäuben.")),
    "Kundschafter" to listOf(Power("vanish", "Unsichtbar werden", 2,
        "2 Runden nicht zu treffen. Dein Angriff aus dem Versteck macht +3 Schaden."))
)

/** Gegnerwerte: nicht in den Spieldaten festgelegt, hier gewählt. */
data class Enemy(val name: String, val lp: Int, val attribute: Int, val skill: Int,
                 val weapon: RulesEngine.DamageType, val armor: Int)

val enemies = mapOf(
    "Die Nixe vertreiben" to Enemy("Fluss-Nixe", 8, 0, 2, RulesEngine.DamageType.LIGHT, 0),
    "Gegen den Troll kämpfen" to Enemy("Moos-Troll", 10, 0, 1, RulesEngine.DamageType.MEDIUM, 0),
    "Die Krabbe verjagen" to Enemy("Riesen-Krabbe", 8, 0, 0, RulesEngine.DamageType.LIGHT, 1),
    "Gegen den Golem kämpfen" to Enemy("Stein-Golem", 11, 0, 1, RulesEngine.DamageType.MEDIUM, 1)
)

val healing = mapOf("Silberblatt-Kraut" to 5, "Verband" to 6, "Heiltrank" to 10)
val tides = listOf("Ebbe", "Die Flut steigt", "Hochwasser")

fun modifier(value: Int) = RulesEngine.modifierFor(value)

object Engine {
    fun archetype(state: GameState) = Content.archetypes.first { it.name == state.hero.archetype }
    fun adventure(state: GameState) = Content.adventures.first { it.id == state.adventure }
    fun maxLp(hero: Hero): Int {
        val base = Content.archetypes.first { it.name == hero.archetype }.baseLp
        return maxOf(10, base + modifier(hero.attributes.getValue("KO")) * 3)
    }

    fun start(hero: Hero, adventureId: String, companion: String = ""): GameState {
        val adventure = Content.adventures.first { it.id == adventureId }
        val gear = Content.archetypes.first { it.name == hero.archetype }.equipment
        // Am Fluss ist der Rucksack weg, die Ausrüstung also noch nicht verfügbar.
        val items = if (adventureId == "river") adventure.startItems else gear + adventure.startItems
        val lp = maxLp(hero)
        return GameState(hero, adventureId, 0, lp, items, listOf("Start: ${adventure.title}"),
            emptySet(), emptySet(), lp, items, adventure.intro, 0, false, companion = companion)
    }

    fun bonus(state: GameState, option: Option): Int {
        val attr = option.attr ?: return 0
        val skill = if (option.skill != null && option.skill in state.hero.skills) 2 else 0
        // Frühere Entdeckungen helfen beim passenden Rätsel.
        val clue = when {
            "signal" in state.flags && option.label == "Das Wartungs-Signal geben" -> 3
            "hinweis" in state.flags && option.label == "Den doppelten Boden finden" -> 2
            else -> 0
        }
        return modifier(state.hero.attributes.getValue(attr)) + skill + clue
    }

    fun choose(state: GameState, index: Int, random: Random = Random.Default): GameState {
        if (state.finished || state.enemyLp > 0) return state
        val adventure = adventure(state)
        val option = adventure.scenes[state.scene].options.getOrNull(index) ?: return state
        if (index in state.blocked) return state
        enemies[option.label]?.let { enemy ->
            return state.copy(enemyLp = enemy.lp, fight = index, used = emptyList(), hidden = 0, weakened = 0,
                message = "Kampf gegen: ${enemy.name}. Du bist zuerst dran.")
        }
        val roll = if (option.attr == null) 0 else random.nextInt(1, 21)
        val total = roll + bonus(state, option)
        val success = option.attr == null || roll == 20 || (roll != 1 && total >= option.sg)
        val dice = if (option.attr == null) "" else
            "Würfel: $roll, Bonus: ${bonus(state, option)}, zusammen: $total. Ziel: ${option.sg}.\n"
        val turns = state.turns + 1

        if (success) {
            val strong = option.attr != null && (roll == 20 || total >= option.sg + 5)
            return advance(state, option, dice, strong)
        }

        val tideExtra = if (state.adventure == "map" && tides[state.turns % 3] == "Hochwasser") 2 else 0
        val damage = if (option.damage == 0) 0 else maxOf(1, option.damage + tideExtra - archetype(state).armor)
        val lp = state.lp - damage
        if (lp <= 0) return state.copy(
            lp = state.checkpointLp, items = state.checkpointItems, blocked = emptySet(), turns = turns,
            message = dice + option.failure + "\nDeine Kraft ist am Ende. Du beginnst diese Szene neu."
        )
        return state.copy(
            lp = lp, blocked = state.blocked + index, turns = turns,
            message = dice + option.failure + (if (damage > 0) "\nDu verlierst $damage LP." else "") +
                "\nVersuche einen anderen Weg."
        )
    }

    /** Aktion gelungen: Belohnung geben und zur nächsten Szene gehen. */
    private fun advance(state: GameState, option: Option, info: String, strong: Boolean): GameState {
        val adventure = adventure(state)
        var items = state.items
        option.item?.let { items = items + it }
        var lp = state.lp
        if (option.attr == null) lp = maxOf(1, lp - option.damage)
        if (strong) lp = minOf(maxLp(state.hero), lp + 2)
        val next = state.scene + 1
        val done = next >= adventure.scenes.size
        val message = info + option.success +
            (if (strong) "\nStark gemacht! Du fühlst dich besser (+2 LP)." else "") +
            (option.item?.let { "\nNeu im Inventar: $it" } ?: "")
        return state.copy(
            scene = if (done) state.scene else next, lp = lp, items = items,
            journal = state.journal + "${adventure.scenes[state.scene].place}: ${option.label}",
            flags = option.flag?.let { state.flags + it } ?: state.flags,
            blocked = emptySet(), checkpointLp = lp, checkpointItems = items,
            message = message, turns = state.turns + 1, finished = done, enemyLp = 0, fight = -1, used = emptyList(), hidden = 0, weakened = 0
        )
    }

    fun weapon(state: GameState) = when {
        state.adventure == "river" -> RulesEngine.DamageType.LIGHT // nur das Jagdmesser
        state.hero.archetype == "Kleriker" -> RulesEngine.DamageType.HEAVY
        state.hero.archetype in setOf("Krieger", "Waldläufer", "Tüftler") -> RulesEngine.DamageType.MEDIUM
        else -> RulesEngine.DamageType.LIGHT
    }

    private fun shield(state: GameState) = if (state.adventure == "river") 0 else when (state.hero.archetype) {
        "Krieger" -> 2
        "Kleriker", "Druide" -> 1
        else -> 0
    }

    fun usesLeft(state: GameState, power: Power) = power.uses - state.used.count { it == power.id }

    /** Eine Kampfrunde: deine Aktion, dann Begleiter, dann der Gegner. action = "attack" oder Power.id */
    fun act(state: GameState, action: String, random: Random = Random.Default): GameState {
        if (state.enemyLp <= 0) return state
        if (action != "attack") {
            val power = powers[state.hero.archetype]?.firstOrNull { it.id == action } ?: return state
            if (usesLeft(state, power) <= 0) return state
        }
        val option = adventure(state).scenes[state.scene].options[state.fight]
        val enemy = enemies.getValue(option.label)
        fun mod(id: String) = modifier(state.hero.attributes.getValue(id))
        fun skill(name: String) = if (name in state.hero.skills) RulesEngine.skillBonus(1) else 0

        var enemyLp = state.enemyLp
        var hidden = state.hidden
        var weakened = state.weakened
        var stunned = false
        val used = if (action == "attack") state.used else state.used + action
        fun debuff() = if (weakened > 0) -3 else 0
        fun defender(armor: Int) = RulesEngine.Defender(enemy.name, enemy.attribute, enemy.skill,
            stateModifier = debuff(), armorReduction = armor)

        val text = StringBuilder()
        when (action) {
            "attack" -> {
                val surprise = hidden > 0
                val hit = RulesEngine.rollAttack(
                    RulesEngine.Attackant(state.hero.name, maxOf(mod("KR"), mod("GE")), skill("Nahkampf"),
                        if (surprise) 2 else 0),
                    defender(enemy.armor), weapon(state), random)
                val extra = if (surprise && hit.result == RulesEngine.AttackResult.HIT) 3 else 0
                enemyLp = RulesEngine.applyDamage(enemyLp, hit.finalDamage + extra)
                text.append("Dein Angriff: ${hit.attackTotal} gegen ${hit.defenseTotal}. ${hit.explanation}")
                if (extra > 0) text.append(" Überraschung: +$extra Schaden!")
                if (surprise) hidden = 0
            }
            "spell" -> {
                val hit = RulesEngine.rollAttack(
                    RulesEngine.Attackant(state.hero.name, mod("VE"), RulesEngine.skillBonus(1)),
                    defender(0), RulesEngine.DamageType.LIGHT, random)
                // Zauber: 2+W3, also etwas stärker als eine leichte Waffe.
                val damage = if (hit.result == RulesEngine.AttackResult.HIT) 2 + random.nextInt(1, 4) else hit.finalDamage
                enemyLp = RulesEngine.applyDamage(enemyLp, damage)
                text.append("Funkenstrahl: ${hit.attackTotal} gegen ${hit.defenseTotal}. " +
                    if (damage > 0) "$damage Schaden." else "Abgewehrt.")
            }
            "mock" -> { weakened = 3; text.append("Dein Spottlied ärgert ${enemy.name}. Der Gegner wird schwächer.") }
            "lull" -> {
                val check = RulesEngine.rollCheck(
                    RulesEngine.CheckInput(mod("AU"), skill("Rhythmus & Ablenken"), 0, 11), random)
                stunned = check.total >= 11 && check.die != 1 || check.die == 20
                text.append("Schlaflied: ${check.total} (Ziel 11). " +
                    if (stunned) "${enemy.name} ist betäubt." else "Das Lied wirkt nicht.")
            }
            "vanish" -> { hidden = 2; text.append("Du bist jetzt unsichtbar.") }
        }

        if (enemyLp > 0 && state.companion.isNotEmpty()) {
            val help = RulesEngine.rollAttack(RulesEngine.Attackant(state.companion, 0, 2),
                defender(enemy.armor), RulesEngine.DamageType.LIGHT, random)
            enemyLp = RulesEngine.applyDamage(enemyLp, help.finalDamage)
            text.append("\nDein Begleiter ${state.companion} macht ${help.finalDamage} Schaden.")
        }

        if (enemyLp == 0) {
            val won = advance(state, option, "$text\n${enemy.name} ist besiegt.\n", false)
            // Der Barde gewinnt die besiegte Kreatur für sich.
            return if (state.hero.archetype != "Barde") won else won.copy(
                companion = enemy.name, message = won.message + "\n${enemy.name} folgt jetzt deiner Musik und kämpft für dich.")
        }

        var lp = state.lp
        when {
            stunned -> {}
            hidden > 0 -> { hidden--; text.append("\n${enemy.name} findet dich nicht.") }
            else -> {
                val theirs = RulesEngine.rollAttack(
                    RulesEngine.Attackant(enemy.name, enemy.attribute, enemy.skill, debuff()),
                    RulesEngine.Defender(state.hero.name, mod("GE"), skill("Balance & Ausweichen"),
                        armorBonus = shield(state), armorReduction = archetype(state).armor),
                    enemy.weapon, random)
                lp = RulesEngine.applyDamage(lp, theirs.finalDamage)
                text.append("\n${enemy.name} greift an: ${theirs.attackTotal} gegen ${theirs.defenseTotal}. ${theirs.explanation}")
            }
        }
        if (weakened > 0 && action != "mock") weakened--
        if (lp == 0) return state.copy(
            lp = state.checkpointLp, items = state.checkpointItems, blocked = emptySet(),
            enemyLp = 0, fight = -1, used = emptyList(), hidden = 0, weakened = 0, turns = state.turns + 1,
            message = "$text\nDeine Kraft ist am Ende. Du beginnst diese Szene neu.")
        return state.copy(lp = lp, enemyLp = enemyLp, used = used, hidden = hidden, weakened = weakened,
            message = text.toString(), turns = state.turns + 1)
    }

    fun flee(state: GameState): GameState = if (state.enemyLp <= 0) state else state.copy(
        enemyLp = 0, fight = -1, turns = state.turns + 1,
        message = "Du ziehst dich zurück. Wähle einen anderen Weg.")

    fun useItem(state: GameState, name: String): GameState {
        val heal = healing[name] ?: return state
        val max = maxLp(state.hero)
        if (name !in state.items || state.lp >= max) return state
        val lp = minOf(max, state.lp + heal)
        return state.copy(lp = lp, items = state.items - name,
            message = "Du benutzt: $name. Du hast jetzt $lp LP.")
    }

    /** Findet die passenden Wahlen zu freiem Text, auch mit Schreibfehlern. */
    fun match(input: String, options: List<Option>): List<Int> {
        val words = normalize(input).split(" ").filter { it.length > 2 }
        val scores = options.map { option ->
            val keys = normalize(option.keywords + " " + option.label).split(" ").filter { it.length > 2 }.toSet()
            words.count { word -> keys.any { distance(word, it) <= if (word.length > 5) 2 else if (word.length > 3) 1 else 0 } }
        }
        val best = scores.maxOrNull() ?: 0
        return if (best == 0) emptyList() else scores.indices.filter { scores[it] == best }
    }

    private val stopWords = setOf("der", "die", "das", "den", "dem", "ich", "und", "mit", "ein", "eine", "einen", "will", "zum", "zur")

    private fun normalize(text: String) = text.lowercase()
        .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
        .replace(Regex("[^a-z ]"), " ").split(" ").filter { it !in stopWords }.joinToString(" ")

    private fun distance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val current = IntArray(b.length + 1)
            current[0] = i
            for (j in 1..b.length) current[j] = minOf(
                previous[j] + 1, current[j - 1] + 1, previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            previous = current
        }
        return previous[b.length]
    }
}

/** Speicherformat: eine Zeile pro Feld, Listen mit Trennzeichen. */
object SaveCodec {
    private const val SEP = "\u001F"
    private fun esc(s: String) = s.replace("\\", "\\\\").replace("\n", "\\n")
    private fun unesc(s: String) = Regex("""\\(.)""").replace(s) { if (it.groupValues[1] == "n") "\n" else it.groupValues[1] }
    private fun join(list: Iterable<Any>) = list.joinToString(SEP)
    private fun split(s: String) = if (s.isEmpty()) emptyList() else s.split(SEP)

    fun encode(s: GameState): String = listOf(
        "3", s.hero.name, s.hero.archetype, join(s.hero.attributes.map { "${it.key}=${it.value}" }),
        join(s.hero.skills), s.adventure, s.scene.toString(), s.lp.toString(), join(s.items), join(s.journal),
        join(s.flags), join(s.blocked), s.checkpointLp.toString(), join(s.checkpointItems), s.message,
        s.turns.toString(), s.finished.toString(), s.enemyLp.toString(), s.fight.toString(),
        join(s.used), s.hidden.toString(), s.weakened.toString(), s.companion
    ).joinToString("\n") { esc(it) }

    /** Gibt null zurück, wenn der Spielstand fehlt oder beschädigt ist. */
    fun decode(text: String?): GameState? = runCatching {
        val f = text!!.split("\n").map { unesc(it) }
        require(f.size == 23 && f[0] == "3")
        val attributes = split(f[3]).associate { it.substringBefore("=") to it.substringAfter("=").toInt() }
        val state = GameState(Hero(f[1], f[2], attributes, split(f[4])), f[5], f[6].toInt(), f[7].toInt(),
            split(f[8]), split(f[9]), split(f[10]).toSet(), split(f[11]).map { it.toInt() }.toSet(),
            f[12].toInt(), split(f[13]), f[14], f[15].toInt(), f[16].toBoolean(),
            f[17].toInt(), f[18].toInt(), split(f[19]), f[20].toInt(), f[21].toInt(), f[22])
        require(state.scene in Engine.adventure(state).scenes.indices)
        Engine.archetype(state)
        state
    }.getOrNull()
}
