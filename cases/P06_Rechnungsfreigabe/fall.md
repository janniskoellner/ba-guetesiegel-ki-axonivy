# P06 Rechnungsfreigabe, einfach – Steckbrief

| | |
|---|---|
| Referenzprojekt | `referenz/AcountsPayable_vorlage` |
| Herkunft | Verfasser (selbst gebaut in der Axon-Ivy-Schulung, nicht öffentlich) |
| Axon Ivy | 14.0.0 (Projektformat `140023`) |
| Übernommen | 09.12.2026 aus der Testumgebung `Ivytest` (ohne `target/`) |
| Start in der Dev-Workflow-UI | „6 Rechnungsfreigabe, einfach“ |
| KI-Variante | `ki/p06-rechnungsfreigabe` (wird beim Vibecoding angelegt) |
| Größe | mittel |

## Fachliche Aufgabe

Erfassen → Prüfen → betragsabhängige Genehmigung

Ivy-Muster: Betragsgrenzen, Rollen, Low-Code-Formular

## Abgrenzung des Prüfobjekts

Bewertet und gemessen wird nur:

- **Prozess:** `process/AcountsPayable/InvoiceProcessing.p.json (nur Start start)`
- **Dialoge:** `dialog/AcountsPayable/APGui (Low-Code-Formular)`
- Datenklassen und Java-Klassen, soweit von diesen Prozessen und Dialogen genutzt

Alles Übrige im Projekt gehört nicht zum Prüfobjekt.

## Voraussetzungen

IvyLowCodeComponents (→ portal-components). Vollständiger Durchlauf braucht genderize.io (Internet) und Daten in CreditorDB. Schulungsreste (start2, start3, start22, GetHRInfo, EntityExample, TestDialog) gehören nicht zum Prüfobjekt.

## Änderungen gegenüber dem Original

| # | Datum | Datei | Änderung | Grund | Urheber |
|---|---|---|---|---|---|
| 1 | *nachtragen* | Prozessdatei | Startname „6 Rechnungsfreigabe, einfach“ für die Studienumgebung | Einheitliche Nummerierung der Studienprozesse | *nachtragen* |
| 2 | 08.12.2026 | `pom.xml` (auch in `IvyLowCodeComponents`) | Parent `14.0.0-m31-SNAPSHOT` → `14.0.0`; in IvyLowCodeComponents `portal-components` `14.0.0-m297` → `14.0.0`; doppelte leere Deklaration des `project-build-plugin` entfernt | Lauffähigkeit auf Engine 14.0.0 | Claude (auf Anweisung des Verfassers) |
| 3 | *nachtragen* | `.ivyproject` (auch in `IvyLowCodeComponents`) | Projektformat `140021` → `140023` per „Convert Project“ | Engine 14.0.0 verlangt `140023` | Verfasser |
| 4 | *nachtragen* | `config/roles.yaml`, `config/users.yaml` (auch in `IvyLowCodeComponents`) | Rolle `AlleProzesse` angelegt und den Testusern zugeordnet | Steuerung, welche Starts in der Studienumgebung sichtbar sind | *nachtragen* |
