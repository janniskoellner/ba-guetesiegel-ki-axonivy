# P04 Ticket-Freigabe – Steckbrief

| | |
|---|---|
| Referenzprojekt | `referenz/approval-decision-utils-demo-14-0-0` |
| Herkunft | Axon Ivy AG (öffentlich, GitHub axonivy-market/approval-decision-utils, Branch dev/14.0, Commit 55d93c2c5c9c7be160dd0c8d032bcce0db5b6848) |
| Axon Ivy | 14.0.0 (Projektformat `140023`) |
| Übernommen | 09.12.2026 aus der Testumgebung `Ivytest` (ohne `target/`) |
| Start in der Dev-Workflow-UI | „4 Ticket-Freigabe“ |
| KI-Variante | `ki/p04-ticket-freigabe` (wird beim Vibecoding angelegt) |
| Größe | mittel |

## Fachliche Aufgabe

Ticket beantragen → Review → Bestätigung → Ergebnis

Ivy-Muster: User Tasks, mehrstufige Freigabe, Entscheidungshistorie

## Abgrenzung des Prüfobjekts

Bewertet und gemessen wird nur:

- **Prozess:** `process/Business Processes/TicketProcess.p.json (nur Start ticketRequest)`
- **Dialoge:** `dialog/com/axonivy/utils/approvaldecision/demo/ (RequestTicketForm, ReviewTicketRequest, ConfirmTicketRequest, ResultTicketRequest, component/TicketInformation)`
- Datenklassen und Java-Klassen, soweit von diesen Prozessen und Dialogen genutzt

Alles Übrige im Projekt gehört nicht zum Prüfobjekt.

## Voraussetzungen

approval-decision-utils-14-0-0. Die Starts extendedTicketRequest und simpleRequest gehören nicht zum Prüfobjekt.

## Änderungen gegenüber dem Original

| # | Datum | Datei | Änderung | Grund | Urheber |
|---|---|---|---|---|---|
| 1 | *nachtragen* | Prozessdatei(en), `config/roles.yaml`/`users.yaml` | Startname „4 Ticket-Freigabe“ und Startberechtigung (Rolle `Studie`) für die Studienumgebung | Nur die Studienprozesse sollen für den Studiennutzer sichtbar sein | *nachtragen* |
