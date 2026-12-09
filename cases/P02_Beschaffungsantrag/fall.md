# P02 Beschaffungsantrag – Steckbrief

| | |
|---|---|
| Referenzprojekt | `referenz/workflow-demos-14-0-0` |
| Herkunft | Axon Ivy AG (öffentlich, GitHub axonivy/demo-projects) |
| Axon Ivy | 14.0.0 (Projektformat `140023`) |
| Übernommen | 09.12.2026 aus der Testumgebung `Ivytest` (ohne `target/`) |
| Start in der Dev-Workflow-UI | „2 Beschaffungsantrag“ |
| KI-Variante | `ki/p02-beschaffungsantrag` (wird beim Vibecoding angelegt) |
| Größe | klein |

## Fachliche Aufgabe

Antrag erfassen → Prüfung → Freigabe → Benachrichtigung per Mail

Ivy-Muster: User Tasks, Verzweigung, E-Mail

## Abgrenzung des Prüfobjekts

Bewertet und gemessen wird nur:

- **Prozess:** `process/Humantask/ProcurementRequestUserTask.p.json`
- **Dialoge:** `dialog/workflow/humantask/ (EnterRequest, VerifyRequest, AcceptRequest)`
- Datenklassen und Java-Klassen, soweit von diesen Prozessen und Dialogen genutzt

Alles Übrige im Projekt gehört nicht zum Prüfobjekt.

## Voraussetzungen

Keine; E-Mail ohne Mailserver nur im Log. Reserve-Variante: ProcurementRequestParallel.

## Änderungen gegenüber dem Original

| # | Datum | Datei | Änderung | Grund | Urheber |
|---|---|---|---|---|---|
| 1 | *nachtragen* | Prozessdatei(en), `config/roles.yaml`/`users.yaml` | Startname „2 Beschaffungsantrag“ und Startberechtigung (Rolle `Studie`) für die Studienumgebung | Nur die Studienprozesse sollen für den Studiennutzer sichtbar sein | *nachtragen* |
