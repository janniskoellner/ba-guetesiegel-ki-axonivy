# P08 Rechnungseingang, komplex – Steckbrief

| | |
|---|---|
| Referenzprojekt | `referenz/mock_invoice_process` |
| Herkunft | intern (nicht öffentlich); Herkunft/Urheber *nachtragen* |
| Axon Ivy | 14.0.0 (Projektformat `140023`) |
| Übernommen | 09.12.2026 aus der Testumgebung `Ivytest` (ohne `target/`) |
| Start in der Dev-Workflow-UI | „8 Rechnungseingang, komplex“ |
| KI-Variante | `ki/p08-rechnungseingang` (wird beim Vibecoding angelegt) |
| Größe | groß |

## Fachliche Aufgabe

Automatische Prüfung → sachliche Prüfung → Freistellung → fachliche Prüfung → 2. fachliche Prüfung → Vorkontierung → ERP-Übergabe

Ivy-Muster: 5+1 Aufgaben, Regeln, simulierte Fremdsysteme

## Abgrenzung des Prüfobjekts

Bewertet und gemessen wird nur:

- **Prozess:** `process/mock_invoice_process/DemoStart.p.json`
- **Prozess:** `process/mock_invoice_process/InvoiceProcessing.p.json`
- **Dialoge:** `dialog/mock_invoice_process/ (DemoStart, SachlichPruefen, PruefungFreistellung, FachlichePruefung, ZweiteFachlichePruefung, Vorkontierung, ui)`
- Datenklassen und Java-Klassen, soweit von diesen Prozessen und Dialogen genutzt

Alles Übrige im Projekt gehört nicht zum Prüfobjekt.

## Voraussetzungen

Keine; DocuWare, Stammdaten/ERP, Buchhaltung/ERP und BZSt sind im Projekt simuliert. Testuser siehe README des Projekts. Wird vollständig nachgebaut (Entscheidung 09.12.2026).

## Änderungen gegenüber dem Original

| # | Datum | Datei | Änderung | Grund | Urheber |
|---|---|---|---|---|---|
| 1 | *nachtragen* | Prozessdatei | Startname „8 Rechnungseingang, komplex“ für die Studienumgebung | Einheitliche Nummerierung der Studienprozesse | *nachtragen* |
