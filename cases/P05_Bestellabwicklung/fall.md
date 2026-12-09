# P05 Bestellabwicklung – Steckbrief

| | |
|---|---|
| Referenzprojekt | `referenz/workflow-demos-14-0-0` |
| Herkunft | Axon Ivy AG (öffentlich, GitHub axonivy/demo-projects) |
| Axon Ivy | 14.0.0 (Projektformat `140023`) |
| Übernommen | 09.12.2026 aus der Testumgebung `Ivytest` (ohne `target/`) |
| Start in der Dev-Workflow-UI | „5 Bestellabwicklung“ |
| KI-Variante | `ki/p05-bestellabwicklung` (wird beim Vibecoding angelegt) |
| Größe | mittel |

## Fachliche Aufgabe

Bestellung → Bearbeitung → Lieferung → Rechnung → Zahlung

Ivy-Muster: 5 sequenzielle Aufgaben mit Benachrichtigungen

## Abgrenzung des Prüfobjekts

Bewertet und gemessen wird nur:

- **Prozess:** `process/BusinessNotification/OrderProcess.p.json`
- **Dialoge:** `dialog/workflow/order/ (InputOrder, ProcessOrder, DeliverOrder, SendInvoice, BookPayment)`
- Datenklassen und Java-Klassen, soweit von diesen Prozessen und Dialogen genutzt

Alles Übrige im Projekt gehört nicht zum Prüfobjekt.

## Voraussetzungen

Keine.

## Änderungen gegenüber dem Original

| # | Datum | Datei | Änderung | Grund | Urheber |
|---|---|---|---|---|---|
| 1 | *nachtragen* | Prozessdatei | Startname „5 Bestellabwicklung“ für die Studienumgebung | Einheitliche Nummerierung der Studienprozesse | *nachtragen* |
