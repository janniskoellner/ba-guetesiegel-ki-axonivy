# P08 Rechnungsprüfung Bau – Steckbrief

| | |
|---|---|
| Herkunft | Interner Prototyp der Wertschöpfer IT GmbH für einen Kunden (Bauwesen); in der Arbeit anonymisiert als „Kunde B“ |
| Quelle | Projektexport `pvb_rechnungseingang.iar` (02.12.2026), SHA-256 `24ff6a7f9dcb942ac1e2148e6d63c6e7273fb576620cbdd6d2ed0e2bc047644e` |
| Entwickelt von | Entwicklern der Wertschöpfer IT GmbH, manuell (nicht KI-generiert; Auskunft J. Köllner, 02.12.2026), nicht vom Verfasser |
| Öffentlich | Nein → keine Data Contamination möglich |
| Axon Ivy | 14.0 (Projektformat `140023`, Parent `ivy-project-parent 14.0.0`) |
| Referenzprojekt im Repo | `reference/pvb_rechnungseingang`, unverändert |
| KI-Variante im Repo | `generated/p08-rechnungspruefung` (wird beim Vibecoding angelegt) |
| Engine-Applikationen | `p08-reference` und `p08-generated` (Deploy: `scripts/deploy.sh P08 reference` bzw. `generated`) |
| Start | ohne Anmeldung: `http://localhost:8080/p08-reference/pro/pvb_rechnungseingang/1A1F2F9708CFA78B/start.ivp` |

## Charakter des Projekts

Klick-Prototyp (Oberflächen-Mock) einer mehrstufigen Prüfung von Eingangsrechnungen im Bau: sachliche Prüfung (Verwaltung) → Prüfung der Freistellungsbescheinigung (Geschäftsführung) → fachliche Prüfung der Positionen (Bauleiter) → zweite fachliche Prüfung (Geschäftsführung) → Vorkontierung (Buchhaltung). Alle Daten kommen aus einer Mock-Klasse; Anbindungen (eGECKO, pds, Archiv, E-Mail) fehlen.

## Funktionstest (02.12.2026)

Gebaut und deployt ohne Änderung (0 Fehler, 16 Warnungen „Managed bean not found“ für CDI-Beans, zur Laufzeit ohne Folgen). Ein vollständiger Durchlauf über alle 5 Schritte läuft ohne Fehler im Engine-Log.

| Bereich | Ergebnis |
|---|---|
| Dialoge, PDF-Vorschau, Prüfhinweise | funktionieren |
| Neuberechnung geänderter Positionen, Pflichtfelder (Begründung bei Ablehnung, Grund bei geänderter Position) | funktionieren |
| Entscheidungen (Ablehnen, Zurückstellen, Neu zuweisen, Zurück an Bauleiter) | **ohne Wirkung:** Der Prozess ist eine feste Kette ohne Verzweigung; nach „Ablehnen“ in Schritt 1 geht es mit Schritt 2 weiter (getestet) |
| Datenweitergabe zwischen den Schritten | **fehlt:** Die Prozessdaten sind leer, Dialogergebnisse werden nicht übernommen; Änderungen aus Schritt 3 erscheinen nicht in Schritt 4 (dort feste Mock-Werte). „Prüfung Freistellung“ erwartet 9 Eingabewerte und bekommt keinen. |
| Aufgaben, Rollen | **fehlen:** keine UserTasks, `roles.yaml`/`users.yaml` leer; eine Person klickt alle Schritte in einer Sitzung, ohne Anmeldung, nichts erscheint in der Aufgabenliste |
| Fallunterscheidung Rechnungsart | **fehlt:** Schritte 2 und 4 (laut Text nur für Subunternehmerrechnungen) laufen immer; die Rechnungsart ist je Dialog fest im CMS hinterlegt und wechselt zwischen den Schritten |
| Abschluss | keine Abschlussseite, Weiterleitung auf eine Login-Seite |
| Texte | Meldung verlangt „Kürzungsgrund“ auch bei einer Erhöhung |

**Bewertung für die Studie:** Das Projekt erfüllt das Auswahlkriterium „vollwertiger, einsetzbarer Prozess“ nicht; es wird bewusst als Prüffall aufgenommen (Entscheidung J. Köllner, 02.12.2026) und als Prototyp gekennzeichnet. In der Arbeit als Limitation bzw. Sonderfall nennen. Die Befunde oben werden nicht behoben; sie sind Teil der Bewertung.

## Abgrenzung des Prüfobjekts

Das ganze Projekt:

- **Prozess:** `process/pvb_rechnungseingang/BusinessProcess.p.json`
- **Dialoge:** `dialog/SachlichPruefen`, `PruefungFreistellung`, `FachlichePruefung`, `ZweiteFachlichePruefung`, `Vorkontierung`, `ui/StepProgress`
- **Datenklassen:** `dataclass/pvb_rechnungseingang/*` und die Datenklassen der Dialoge
- **Java:** `src/pvb_rechnungseingang/*` (inklusive `mock/MockDaten.java`)
- **Oberfläche:** `webContent/layouts`, `webContent/resources`

## Voraussetzungen

Keine. Alle Daten sind im Projekt hinterlegt (Mock), externe Dienste werden nicht aufgerufen.

## Vertraulichkeit

`webContent/documents/` enthält Rechnungs-PDFs mit Firmenlogos; die Mock-Daten enthalten reale Firmennamen und Bankverbindungen. Das Repository ist privat (Sperrvermerk). In der Arbeit keine Namen, Belege oder Screenshots mit diesen Daten zeigen; Kunde und Lieferanten anonymisieren.
