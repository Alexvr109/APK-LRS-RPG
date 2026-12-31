package de.lrspenandpaper.app

private fun roll(label: String, keys: String, attr: String, skill: String?, sg: Int, ok: String, fail: String,
                 damage: Int = 3, item: String? = null, flag: String? = null) =
    Option(label, keys, attr, skill, sg, ok, fail, damage, item, flag)

/** Sicherer Weg ohne Würfel, damit niemand stecken bleibt. */
private fun safe(label: String, keys: String, text: String, damage: Int = 2) =
    Option(label, keys, null, null, 0, text, damage = damage)

object Content {
    val attributes = linkedMapOf("KR" to "Kraft", "GE" to "Geschick", "KO" to "Konstitution",
        "VE" to "Verstand", "SI" to "Sinne", "AU" to "Ausstrahlung")

    private const val CLIMB = "Klettern & Stemmen"
    private const val FIGHT = "Nahkampf"
    private const val SNEAK = "Schleichen & Verstecken"
    private const val HANDS = "Fingerfertigkeit"
    private const val DODGE = "Balance & Ausweichen"
    private const val TOUGH = "Zähigkeit"
    private const val TRACK = "Fährtenlesen & Spähen"
    private const val HERBS = "Kräuter & Versorgung"
    private const val FISH = "Angeln & Sammeln"
    private const val RUNES = "Rätsel & Runen"
    private const val MECH = "Mechanik & Fallen"
    private const val SMITH = "Schmieden & Werkstoff"
    private const val TRADE = "Verhandeln & Feilschen"
    private const val CALM = "Beruhigen & Tierbund"
    private const val RHYTHM = "Rhythmus & Ablenken"

    val skills = listOf(
        Skill(CLIMB, listOf("KR")), Skill(FIGHT, listOf("KR", "GE")), Skill(SNEAK, listOf("GE")),
        Skill(HANDS, listOf("GE")), Skill(DODGE, listOf("GE", "KO")), Skill(TOUGH, listOf("KO")),
        Skill(TRACK, listOf("SI")), Skill(HERBS, listOf("SI", "VE")), Skill(FISH, listOf("SI", "GE")),
        Skill(RUNES, listOf("VE")), Skill(MECH, listOf("VE", "GE")), Skill(SMITH, listOf("KR", "VE")),
        Skill(TRADE, listOf("AU")), Skill(CALM, listOf("AU", "SI")), Skill(RHYTHM, listOf("AU", "GE")))

    val archetypes = listOf(
        Archetype("Krieger", 24, listOf(FIGHT, CLIMB), "Garnison", 2,
            listOf("Langschwert", "Kettenhemd", "Schild", "Wetzstein", "Verband"), "Ehrenanhänger"),
        Archetype("Magier", 16, listOf(RUNES, HERBS), "Turmzimmer", 0,
            listOf("Wanderstab", "Kreide", "Notizrolle", "Verband"), "Symbol-Amulett"),
        Archetype("Kleriker", 20, listOf(CALM, TOUGH), "Pilgerhof", 2,
            listOf("Kriegshammer", "Weste", "Symbol", "Verband", "Verband"), "Siegel-Medaillon"),
        Archetype("Waldläufer", 20, listOf(TRACK, FISH), "Waldhütte", 1,
            listOf("Jagdbogen", "Jagdmesser", "Seil", "Proviant", "Verband"), "Jagd-Kompass"),
        Archetype("Kundschafter", 16, listOf(SNEAK, HANDS), "Hafengasthaus", 1,
            listOf("Kurzschwert", "Dolch", "Dietrich-Draht", "Kompass", "Verband"), "Hafen-Münze"),
        Archetype("Barde", 16, listOf(TRADE, RHYTHM), "Gasthaus", 1,
            listOf("Kurzschwert", "Flöte", "Tausch-Münze", "Verband"), "kleines Musikinstrument"),
        Archetype("Mönch", 24, listOf(DODGE, TOUGH), "Bergkloster", 0,
            listOf("Wanderstab", "Tee-Dose", "Proviant", "Verband"), "Meditations-Kugel"),
        Archetype("Druide", 24, listOf(HERBS, CALM), "Baumhaus", 1,
            listOf("Wanderstab", "Sichel", "Kräuterbeutel", "Proviant", "Verband"), "Naturzeichen"),
        Archetype("Tüftler", 20, listOf(MECH, HANDS), "Werkstatt am Mühlbach", 1,
            listOf("Schleuder", "Schraub-Axt", "Ölfläschchen", "Zange", "Verband"), "mechanische Taschenuhr"))

    private val river = Adventure("river", "Der reißende Fluss",
        "Du rutschst am Ufer ab. Der Fluss reißt deinen Rucksack weg. Weit unten kommst du an Land.",
        listOf("Jagdmesser", "Nasser Zunderbeutel", "Kurzer Seilrest"),
        listOf(
            Scene("Nasses Ufer", "Du bist nass und frierst. Im Schilf liegt etwas. Am Hang führt ein Weg nach oben.", listOf(
                roll("Treibgut heranziehen", "treibgut stock ziehen holen angeln", "SI", FISH, 11,
                    "Du fischst ein Bündel aus dem Wasser. Darin ist ein Verband.", "Du rutschst ins kalte Wasser.", item = "Verband"),
                roll("Den Hang hochklettern", "hang klettern hoch steigen berg", "KR", CLIMB, 12,
                    "Du ziehst dich nach oben und siehst Felsen.", "Der Boden gibt nach. Du fällst."),
                safe("Langsam am Ufer entlang gehen", "gehen laufen ufer weg", "Der Umweg ist lang und kalt. Doch du kommst an."))),
            Scene("Trockener Unterstand", "Ein Fels schützt dich vor dem Wind. Hier liegen Reisig, Rinde und Kräuter.", listOf(
                roll("Ein Feuer machen", "feuer zunder anzuenden waermen reisig", "GE", HANDS, 11,
                    "Die Flamme brennt. Du wirst warm und trocken.", "Der Zunder raucht nur. Du frierst."),
                roll("Kräuter suchen", "kraeuter pflanze sammeln silberblatt heilen", "VE", HERBS, 10,
                    "Du erkennst das Silberblatt. Es heilt Wunden.", "Du greifst in Dornen.", 2, "Silberblatt-Kraut"),
                safe("Kurz ausruhen und weiter", "ausruhen rasten schlafen warten weiter", "Du ruhst dich aus und gehst weiter.", 1))),
            Scene("Schilf-Riff", "Eine Fluss-Nixe bewacht ihren Laichplatz im Schilf. Sie schaut dich wütend an.", listOf(
                roll("Freundlich grüßen", "gruessen reden sprechen freundlich nixe", "AU", CALM, 11,
                    "Die Nixe nickt. Sie zeigt dir eine sichere Furt.", "Sie spritzt dich nass und zischt.", 2),
                roll("Über flache Steine gehen", "steine springen balancieren furt umgehen", "GE", DODGE, 12,
                    "Du kommst trocken an ihr vorbei.", "Du rutschst von einem Stein."),
                roll("Die Nixe vertreiben", "kaempfen angreifen vertreiben messer", "KR", FIGHT, 15,
                    "Die Nixe taucht ab. Der Weg ist frei.", "Ein Wasserstoß wirft dich um.", 6),
                safe("Weit um das Schilf herum", "zurueck umweg fliehen weglaufen", "Du gehst einen weiten Bogen.", 3))),
            Scene("Kobold-Pfad", "Drei Kobolde sitzen am Feuer. Neben ihnen liegen Sachen aus deinem Rucksack.", listOf(
                roll("Einen Tausch anbieten", "tauschen handeln reden geben", "AU", TRADE, 12,
                    "Die Kobolde freuen sich. Du bekommst Proviant zurück.", "Sie lachen und werfen mit Zapfen.", 2, "Proviant"),
                roll("Leise heranschleichen", "schleichen verstecken leise stehlen", "GE", SNEAK, 12,
                    "Du holst dir deinen Proviant und bist weg.", "Ein Ast knackt. Die Kobolde jagen dich.", 4, "Proviant"),
                roll("Lärm als Ablenkung machen", "laerm ablenken werfen rufen", "AU", RHYTHM, 11,
                    "Die Kobolde rennen zum Lärm. Du gehst vorbei.", "Sie merken den Trick und werfen Steine."),
                safe("Einen Umweg durch den Wald", "umweg wald fliehen weg", "Dornen kratzen dich, doch du bist sicher.", 3))),
            Scene("Alte Steinbrücke", "Ein Moos-Troll versperrt die Brücke. Er brummt: Wer hier geht, gibt etwas ab.", listOf(
                roll("Mit dem Troll feilschen", "feilschen reden raetsel handeln troll", "AU", TRADE, 12,
                    "Der Troll lacht und lässt dich durch.", "Der Troll brüllt und stampft.", 2),
                roll("Unter der Brücke klettern", "klettern ranken pfeiler unter", "KR", CLIMB, 14,
                    "Du hangelst dich an den Ranken hinüber.", "Eine Ranke reißt."),
                roll("Gegen den Troll kämpfen", "kaempfen angreifen schlagen", "KR", FIGHT, 16,
                    "Der Troll weicht zurück und gibt auf.", "Der Troll stößt dich weg.", 8),
                safe("Am Ufer einen Umweg suchen", "umweg ufer zurueck", "Du findest weit unten eine Furt.", 3)))),
        "Endlich siehst du dein Zuhause. Du bist müde, aber froh.")

    private val map = Adventure("map", "Die vergilbte Schatzkarte",
        "Eine alte Karte zeigt den Weg zu einem Erbstück deiner Familie. Du stehst am Rand der Dünen.",
        listOf("Vergilbte Schatzkarte"),
        listOf(
            Scene("Dünenrand", "Auf der Karte liegen zwei Linien fast übereinander. Der Wind hat die Dünen verändert.", listOf(
                roll("Die Karte genau lesen", "karte lesen vergleichen linien", "VE", RUNES, 10,
                    "Die zwei Linien zeigen einen doppelten Boden. Merke dir das!", "Du liest die Karte falsch herum und läufst im Kreis.", 2, flag = "hinweis"),
                roll("Wind und Wellen beobachten", "wind wellen gezeiten horchen riechen", "SI", TRACK, 12,
                    "Du erkennst den richtigen Weg zur Bucht.", "Du verpasst den Pfad und gerätst in Treibsand."),
                safe("Einfach am Strand entlang", "strand gehen laufen", "Es dauert lange, aber du kommst an."))),
            Scene("Muschel-Bucht", "Eine Riesen-Krabbe klappert mit den Scheren. Im Treibholz liegt ein Ankerhaken mit Leine.", listOf(
                roll("Leise zum Haken schleichen", "schleichen haken leise holen", "GE", SNEAK, 11,
                    "Du hast den Haken. Die Krabbe merkt nichts.", "Die Krabbe zwickt dich.", item = "Ankerhaken mit Leine"),
                roll("Die Krabbe ablenken", "ablenken futter werfen rhythmus", "AU", RHYTHM, 11,
                    "Die Krabbe folgt dem Geräusch. Du nimmst den Haken.", "Die Krabbe kommt auf dich zu.", item = "Ankerhaken mit Leine"),
                roll("Die Krabbe verjagen", "kaempfen angreifen verjagen", "KR", FIGHT, 14,
                    "Die Krabbe flieht ins Meer. Der Haken ist dein.", "Die Schere trifft dich.", 6, "Ankerhaken mit Leine"),
                safe("Ohne Haken vorbeigehen", "vorbei umgehen fliehen", "Du kletterst mühsam über die Felsen."))),
            Scene("Schiffswrack", "Zwischen alten Planken steht eine Kiste. Das Holz ist rutschig.", listOf(
                roll("Die Kiste aufbrechen", "kiste oeffnen aufbrechen", "KR", SMITH, 12,
                    "In der Kiste liegt ein Heiltrank.", "Ein Splitter trifft deine Hand.", item = "Heiltrank"),
                roll("Über die Planken balancieren", "planken balancieren gehen seil", "GE", DODGE, 12,
                    "Du kommst sicher auf die andere Seite.", "Eine Planke bricht."),
                safe("Außen um das Wrack waten", "waten umgehen wasser", "Das Wasser ist eiskalt."))),
            Scene("Irrlicht-Klippe", "Im Nebel tanzen Lichter. Sie zeigen in verschiedene Richtungen.", listOf(
                roll("Auf andere Sinne achten", "horchen hoeren fuehlen sinne augen zu", "SI", TRACK, 13,
                    "Du hörst die Brandung und findest den echten Weg.", "Du folgst einem Irrlicht und stolperst."),
                roll("Die Irrlichter bannen", "bannen zauber rufen licht spiegel", "VE", RUNES, 14,
                    "Die Lichter verlöschen. Der Weg ist klar.", "Die Lichter blenden dich."),
                safe("Abstand halten und langsam gehen", "abstand langsam warten", "Du tastest dich Schritt für Schritt voran."))),
            Scene("Gezeiten-Tor", "Ein steinernes Tor steht im Wasser. Darauf sind Zeichen zum Drehen.", listOf(
                roll("Die Stein-Zeichen drehen", "zeichen drehen stein raetsel", "VE", RUNES, 12,
                    "Es klickt. Das Tor öffnet sich.", "Falsche Reihenfolge! Wasser schießt heraus."),
                roll("Das Gitter hochstemmen", "gitter heben stemmen tor druecken", "KR", CLIMB, 13,
                    "Du hebst das Gitter an und schlüpfst durch.", "Das Gitter fällt zurück."),
                roll("Durch den Spalt zwängen", "spalt kriechen tauchen schwimmen", "GE", DODGE, 13,
                    "Du passt genau hindurch.", "Du bleibst kurz stecken."),
                safe("Auf die Ebbe warten", "warten ebbe pause", "Nach langer Zeit ist der Durchgang frei."))),
            Scene("Versteckkammer", "Ein mechanischer Wächter steht vor dem Versteck. Der Boden klingt hohl.", listOf(
                roll("Den doppelten Boden finden", "boden klopfen suchen platten", "VE", RUNES, 13,
                    "Unter der Platte liegt das Erbstück!", "Du trittst auf eine Falle.", 4),
                roll("Den Wächter blockieren", "waechter blockieren mechanismus zahnrad", "GE", MECH, 13,
                    "Die Zahnräder stehen still. Du nimmst das Erbstück.", "Der Wächter schlägt nach dir.", 5),
                safe("Vorsichtig jede Platte prüfen", "vorsichtig pruefen langsam", "Es dauert sehr lange. Dann hältst du das Erbstück.", 3)))),
        "Zu Hause legst du das Erbstück auf den Tisch. Deine Familie hat ein Stück Geschichte zurück.")

    private val mine = Adventure("mine", "Die vergessene Grube",
        "Aus dem Berg klopft es wie ein Hammer. Du folgst den rostigen Schienen.",
        listOf("Kopflampe", "Ersatzlicht"),
        listOf(
            Scene("Stolleneingang", "Die Balken sind morsch. Staub rieselt von der Decke.", listOf(
                roll("Auf das Klopfen horchen", "horchen klopfen takt hoeren luft", "SI", TRACK, 10,
                    "Das Klopfen ist ein Hilferuf! Du kennst jetzt die Richtung.", "Fledermäuse flattern dir ins Gesicht.", 2),
                roll("Die Balken abstützen", "balken stuetzen sichern holz", "KR", CLIMB, 11,
                    "Der Eingang ist nun sicher.", "Ein Balken fällt auf deinen Fuß."),
                safe("Vorsichtig hineingehen", "gehen hinein weiter", "Geröll fällt, aber du kommst durch."))),
            Scene("Weichenhalle", "Die Gleise teilen sich. Links geht es schnell, rechts liegt eine Werkzeugkammer.", listOf(
                roll("Die Weiche umstellen", "weiche stellen hebel links", "KR", SMITH, 12,
                    "Der Hauptweg ist frei.", "Der Hebel schnappt zurück."),
                roll("Die Werkzeugkammer durchsuchen", "werkzeug kammer suchen rechts", "VE", MECH, 11,
                    "Du findest Werkzeug und einen Verband.", "Ein Regal kippt um.", item = "Verband"),
                roll("Leise am Kobold vorbei", "leise schleichen kobold vorbei", "GE", SNEAK, 11,
                    "Der Kobold-Späher schläft weiter.", "Der Kobold wirft einen Stein.", 3),
                safe("Den Weg markieren und langsam gehen", "markieren zeichen langsam", "Du verläufst dich kurz, dann passt es."))),
            Scene("Einsturz", "Eine Lore steckt im Geröll. Dahinter ruft ein verletzter Bergmann.", listOf(
                roll("Die Lore wegschieben", "lore schieben retten helfen bergmann", "KR", CLIMB, 13,
                    "Der Bergmann ist frei. Er dankt dir sehr.", "Steine rutschen nach.", 4, flag = "gerettet"),
                roll("Durch die Lücke kriechen", "kriechen luecke verband versorgen retten", "GE", DODGE, 12,
                    "Du versorgst den Bergmann. Er zeigt dir einen alten Ausgang.", "Du schürfst dir die Arme auf.", 3, flag = "gerettet"),
                safe("Weitergehen und später Hilfe holen", "weiter spaeter hilfe gehen", "Du merkst dir die Stelle gut.", 1))),
            Scene("Schmiedekammer", "Ein Klopfer-Geist sitzt an der alten Schmiede. Er ist nicht böse.", listOf(
                roll("Seinen Takt nachklopfen", "takt klopfen rhythmus antworten", "VE", RHYTHM, 12,
                    "Er freut sich und zeigt dir das Wartungs-Signal.", "Dein Takt ist falsch. Er wirft Funken.", 2, flag = "signal"),
                roll("Höflich mit ihm reden", "reden hoeflich sprechen handeln geist", "AU", TRADE, 11,
                    "Er verrät dir das Wartungs-Signal.", "Er ist gekränkt und pustet Ruß.", 2, flag = "signal"),
                safe("Mit Abstand weitergehen", "abstand weiter vorbei", "Du gehst still an ihm vorbei.", 0))),
            Scene("Kristallkluft", "Ein Glut-Salamander bewacht die warme Spalte. Von der Wand tropft Wasser.", listOf(
                roll("Wasser auf die Glut lenken", "wasser lenken kuehlen loeschen", "VE", MECH, 13,
                    "Es zischt. Der Salamander zieht sich zurück.", "Heißer Dampf trifft dich.", 4),
                roll("Schnell ausweichen", "ausweichen rennen springen", "GE", DODGE, 12,
                    "Du bist flink genug.", "Die Glut streift dich.", 4),
                roll("Den Salamander beruhigen", "beruhigen tier erz geschenk", "AU", CALM, 12,
                    "Er rollt sich ein und lässt dich durch.", "Er faucht Funken.", 3),
                safe("Weit am Rand entlang", "rand umgehen langsam", "Die Hitze macht dich müde.", 4))),
            Scene("Tiefster Stollen", "Ein Stein-Golem bewacht die Erz-Ader. An der Wand ist ein Hebel.", listOf(
                roll("Das Wartungs-Signal geben", "signal klopfen golem wartung", "VE", RUNES, 14,
                    "Der Golem setzt sich hin. Du nimmst ein Stück Erz.", "Der Golem versteht dich nicht.", 2, "Erzstück"),
                roll("Den Hebel ziehen", "hebel ziehen ablenken", "GE", MECH, 13,
                    "Eine Glocke lenkt ihn ab. Du holst das Erz.", "Der Hebel klemmt. Der Golem stampft.", 5, "Erzstück"),
                roll("Gegen den Golem kämpfen", "kaempfen angreifen schlagen", "KR", FIGHT, 16,
                    "Der Golem geht in die Knie. Das Erz ist dein.", "Seine Faust trifft dich.", 8, "Erzstück"),
                safe("Sicher zurückgehen", "zurueck rueckweg fliehen", "Du gehst ohne Erz. Sicher ist sicher.", 1)))),
        "Du trittst ins Freie. Bald siehst du dein Zuhause.")

    val adventures = listOf(river, map, mine)
}
