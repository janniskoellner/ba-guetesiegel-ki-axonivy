# P01 Urlaubsantrag – Steckbrief

| | |
|---|---|
| Referenzprojekt | `referenz/portal-user-examples-14-0-0` |
| Herkunft | Axon Ivy AG (öffentlich, GitHub axonivy-market/portal) |
| Axon Ivy | 14.0.0 (Projektformat `140023`) |
| Übernommen | 09.12.2026 aus der Testumgebung `Ivytest` (ohne `target/`) |
| Start in der Dev-Workflow-UI | „1 Urlaubsantrag“ |
| KI-Variante | `ki/p01-urlaubsantrag` (wird beim Vibecoding angelegt) |
| Größe | klein |

## Fachliche Aufgabe

Antrag erfassen → Genehmigung → Zusammenfassung

Ivy-Muster: 3 User Tasks, linear

## Abgrenzung des Prüfobjekts

Bewertet und gemessen wird nur:

- **Prozess:** `process/Start Processes/LeaveRequest.p.json`
- **Dialoge:** `dialog/com/axonivy/portal/userexamples/leaverequest/ (LeaveRequestCreation, LeaveRequestApproval, LeaveRequestSummary)`
- Datenklassen und Java-Klassen, soweit von diesen Prozessen und Dialogen genutzt

Alles Übrige im Projekt gehört nicht zum Prüfobjekt.

## Voraussetzungen

portal-14-0-0, portal-components-14-0-0. Im Projekt sind keine Testuser angelegt.

## Änderungen gegenüber dem Original

| # | Datum | Datei | Änderung | Grund | Urheber |
|---|---|---|---|---|---|
| 1 | *nachtragen* | Prozessdatei | Startname „1 Urlaubsantrag“ für die Studienumgebung | Einheitliche Nummerierung der Studienprozesse | *nachtragen* |
