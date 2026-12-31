# LRS Pen & Paper – Android, Version 1.0 (noch nicht getestet)

## Inhalt
- Figur erstellen: 9 Archetypen, 60 Punkte, 2 feste und 2 freie Fähigkeiten
- 3 Abenteuer mit W20-Proben; jede Szene hat auch einen Weg ohne Würfel
- Freie Texteingabe, die kleine Schreibfehler verzeiht
- Inventar mit Heilung, Tagebuch, Karte, Vorlesen
- 3 Spielstände mit automatischem Speichern (nur auf dem Gerät)
- Schriftgröße, Zeilenabstand, Hell, Dunkel, Hoher Kontrast

## APK bauen
### Weg A: GitHub (ohne Android Studio)
1. Neues Repository anlegen und den INHALT dieses Ordners hochladen, auch den versteckten Ordner `.github`.
2. Reiter "Actions" öffnen, "APK bauen" wählen, "Run workflow".
3. Nach dem Lauf unten "LRS-Pen-and-Paper-APK" herunterladen und entpacken.
4. `app-debug.apk` aufs Handy kopieren und installieren (Android ab 8.0).

### Weg B: Android Studio
Ordner öffnen, Gradle-Sync abwarten, dann Build > Build APK(s).

Die APK ist eine Debug-Version zum Testen. Für den Play Store braucht es eine signierte Release-Version.

## Selbst festgelegte Regeln (bitte prüfen)
Diese Punkte waren in den Spieldaten offen oder sind vereinfacht:
- Feste Fähigkeiten je Archetyp: wie in Version 0.2
- Kampf nutzt die Regel-Engine aus v0.3 (Angriff gegen Verteidigung, Streifschaden, Waffenschaden, Rüstung)
- Gegnerwerte, Waffenklasse je Archetyp und Schildbonus sind selbst gewählt; du greifst zuerst an; Rückzug ist jederzeit möglich
- Magier: Funkenstrahl (3 pro Kampf, 2+W3, ignoriert Rüstung)
- Barde: Spottlied (1x, -3 für 3 Runden), Schlaflied (2x, betäubt bei Erfolg); besiegte Gegner werden Begleiter (immer nur einer)
- Kundschafter: unsichtbar (2x, 2 Runden); Angriff aus dem Versteck +2 auf den Wurf und +3 Schaden
- Gezeiten: Jede Aktion ändert den Wasserstand; bei Hochwasser 2 mehr Schaden
- Starker Erfolg: 2 LP zurück
- Am Fluss ist die Startausrüstung verloren (nur Messer, Zunder, Seil); Rüstung zählt trotzdem
- Heimweg: ein Abschlusstext mit dem Zuhause der Figur
- Tiere und Zufallsgegner aus den Daten sind nicht eingebaut
- Keine Silbentrennung und keine fett markierten Schlüsselwörter
