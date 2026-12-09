# P03 Mitarbeiter-Onboarding – Steckbrief

| | |
|---|---|
| Referenzprojekt | `referenz/workflow-demos-14-0-0` |
| Herkunft | Axon Ivy AG (öffentlich, GitHub axonivy/demo-projects) |
| Axon Ivy | 14.0.0 (Projektformat `140023`) |
| Übernommen | 09.12.2026 aus der Testumgebung `Ivytest` (ohne `target/`) |
| Start in der Dev-Workflow-UI | „3 Mitarbeiter-Onboarding“ |
| KI-Variante | `ki/p03-onboarding` (wird beim Vibecoding angelegt) |
| Größe | klein |

## Fachliche Aufgabe

Neuen Mitarbeiter erfassen → Folgeprozess Parkplatzreservierung → Info-Mail

Ivy-Muster: Trigger auf Folgeprozess, E-Mail

## Abgrenzung des Prüfobjekts

Bewertet und gemessen wird nur:

- **Prozess:** `process/Trigger/NewEmployee.p.json`
- **Prozess:** `process/Trigger/ParkingLotReservation.p.json`
- **Dialoge:** `dialog/workflow/trigger/ (CreateNewEmployee, ReserveParkingLot)`
- Datenklassen und Java-Klassen, soweit von diesen Prozessen und Dialogen genutzt

Alles Übrige im Projekt gehört nicht zum Prüfobjekt.

## Voraussetzungen

Keine; E-Mail ohne Mailserver nur im Log. Reserve-Variante: Signal/NewEmployee + KeyCardDelivery.

## Änderungen gegenüber dem Original

| # | Datum | Datei | Änderung | Grund | Urheber |
|---|---|---|---|---|---|
| 1 | *nachtragen* | Prozessdatei(en), `config/roles.yaml`/`users.yaml` | Startname „3 Mitarbeiter-Onboarding“ und Startberechtigung (Rolle `Studie`) für die Studienumgebung | Nur die Studienprozesse sollen für den Studiennutzer sichtbar sein | *nachtragen* |
