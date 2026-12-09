# P07 KI-Support-Anfrage – Steckbrief

| | |
|---|---|
| Referenzprojekt | `referenz/smart-workflow-demo-14-0-0` |
| Herkunft | Axon Ivy AG (öffentlich, GitHub axonivy-market/smart-workflow) |
| Axon Ivy | 14.0.0 (Projektformat `140023`) |
| Übernommen | 09.12.2026 aus der Testumgebung `Ivytest` (ohne `target/`) |
| Start in der Dev-Workflow-UI | „7 KI-Support-Anfrage“ |
| KI-Variante | `ki/p07-ki-support` (wird beim Vibecoding angelegt) |
| Größe | mittel |

## Fachliche Aufgabe

KI-Agent beantwortet die Anfrage und legt bei Bedarf eine Aufgabe für das Support-Team an

Ivy-Muster: Smart Workflow / KI-Agent

## Abgrenzung des Prüfobjekts

Bewertet und gemessen wird nur:

- **Prozess:** `process/Business/AxonIvySupport.p.json`
- **Dialoge:** `AxonIvySupportForm, AxonIvySupportTaskForm (com.axonivy.utils.smart.workflow.demo) inkl. der genutzten Agenten/Tools`
- Datenklassen und Java-Klassen, soweit von diesen Prozessen und Dialogen genutzt

Alles Übrige im Projekt gehört nicht zum Prüfobjekt.

## Voraussetzungen

smart-workflow-14-0-0, smart-workflow-openai-14-0-0, smart-workflow-opensearch-rag-14-0-0. OpenAI-Schlüssel nur als Engine-Variable, nie im Repo. Bewertet wird die gleiche Funktionalität, nicht die gleiche KI-Antwort.

## Änderungen gegenüber dem Original

| # | Datum | Datei | Änderung | Grund | Urheber |
|---|---|---|---|---|---|
| 1 | *nachtragen* | Prozessdatei | Startname „7 KI-Support-Anfrage“ für die Studienumgebung | Einheitliche Nummerierung der Studienprozesse | *nachtragen* |
