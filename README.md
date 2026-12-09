# ba-guetesiegel-ki-axonivy

Studienmaterial zur Bachelorarbeit „Konzeption eines Gütesiegels für KI-generierte Prozessanwendungen am Beispiel von Axon Ivy“. Für jeden Prüffall gibt es eine **Referenzlösung** (von Hand entwickelt) und eine **KI-Variante** (per Vibecoding mit Claude erzeugt). Beide werden gleich gebaut, gleich deployt, gleich getestet und gleich gemessen.

## Aufbau

```
referenz/     Originale (Referenzlösungen) als Ivy-Projekte, je Projekt genau einmal; Änderungen nur dokumentiert in fall.md
               .devcontainer/           eigener Dev Container (Engine 14.0.0, Java 25, Maven, Claude Code)
               .claude/                 Claude-Einstellungen, Hooks und Skills
               *-14-0-0                 öffentliche Projekte der Axon Ivy AG
               AcountsPayable_vorlage   eigenes Schulungsprojekt (P06), braucht IvyLowCodeComponents
               mock_invoice_process     internes Projekt (P08), Fremdsysteme simuliert
               (alle übernommen aus der Testumgebung Ivytest)
ki/          KI-Varianten, ein Ivy-Projekt je Prüffall
               .devcontainer/, .claude/ identisch zu referenz/
cases/       Unterlagen je Prüffall P01–P08
               fall.md        Steckbrief: Herkunft, Abgrenzung, Voraussetzungen, Änderungen am Original
               aufgabe.md     Aufgabenbeschreibung für das Vibecoding
               protokoll.md   Prompts, Modell, Datum, manuelle Eingriffe
               testfaelle.md  fachliche Testfälle, identisch für beide Varianten
results/     screening/ (Projektsichtung) · measurements/ · ratings/ (Blindbewertung) · analysis/
scripts/     sichtung_messung.sh
```

## Prüffälle

Verbindliche Auswahl vom 09.12.2026. Die Nummer entspricht dem Startnamen in der Dev-Workflow-UI.

| Fall | Prozess | Referenz (`referenz/…`) | Prozessdatei | Größe | Quelle |
|---|---|---|---|---|---|
| P01 | Urlaubsantrag | `portal-user-examples-14-0-0` | `Start Processes/LeaveRequest` | klein | öffentlich |
| P02 | Beschaffungsantrag | `workflow-demos-14-0-0` | `Humantask/ProcurementRequestUserTask` | klein | öffentlich |
| P03 | Mitarbeiter-Onboarding | `workflow-demos-14-0-0` | `Trigger/NewEmployee` + `Trigger/ParkingLotReservation` | klein | öffentlich |
| P04 | Ticket-Freigabe | `approval-decision-utils-demo-14-0-0` | `Business Processes/TicketProcess` | mittel | öffentlich |
| P05 | Bestellabwicklung | `workflow-demos-14-0-0` | `BusinessNotification/OrderProcess` | mittel | öffentlich |
| P06 | Rechnungsfreigabe, einfach | `AcountsPayable_vorlage` | `AcountsPayable/InvoiceProcessing` | mittel | eigen |
| P07 | KI-Support-Anfrage | `smart-workflow-demo-14-0-0` | `Business/AxonIvySupport` | mittel | öffentlich |
| P08 | Rechnungseingang, komplex | `mock_invoice_process` | `DemoStart` + `InvoiceProcessing` | groß | intern |

**Reserve**, falls Zeit für 10 Fälle bleibt: `Humantask/ProcurementRequestParallel` (Beschaffung mit parallelen Aufgaben) und `Signal/NewEmployee` + `Signal/KeyCardDelivery` (Onboarding per Signal), beide in `workflow-demos-14-0-0`.

Öffentlich verfügbare Projekte können in den Trainingsdaten des KI-Modells enthalten sein. Das wird in der Arbeit als Einschränkung genannt. Was genau zum Prüfobjekt gehört, steht in `cases/Pxx/fall.md`. Frühere Auswahlen (u. a. Kitamura, pvb_rechnungseingang, Attrappen in `mocks/`) sind nur noch in der Git-Historie (bis Commit 2e959cb).

## Ausführen

`referenz/` und `ki/` haben je einen eigenen, identischen Dev Container. Den jeweiligen Ordner (nicht das ganze Repository) in VS Code öffnen und „Reopen in Container“ wählen. Der Container sieht nur diesen Ordner; `cases/`, `results/` und der andere Ordner sind darin nicht vorhanden. Git läuft deshalb nur außerhalb der Container. Der Dev Container installiert die Axon Ivy Engine 14.0.0 und die Axon-Ivy-Extension; die Extension startet die Engine und deployt alle Ivy-Projekte im Ordner in die Entwickler-Applikation.

- **Prozesse starten:** Dev-Workflow-UI unter `http://localhost:<port>/~Developer-referenz/dev-workflow-ui/faces/home.xhtml` bzw. `~Developer-ki/…`. Der erste Container bekommt Port 8080, ein zweiter gleichzeitig laufender einen anderen (z. B. 8081); der tatsächliche Port steht im Reiter „Ports“.
- **Verwaltung:** Engine Cockpit unter `http://localhost:<port>/system/engine-cockpit`.
- **Engine-Konfiguration:** `.devcontainer/setup-engine-config.sh` (läuft nach jedem Container-Rebuild, schaltet die PrimeFaces-CSP ab).
- **Claude-Hooks:** `.claude/hooks/protect-ivy-versions.py` verhindert Änderungen an Ivy-Versionen, `.claude/hooks/report-file-changes.py` meldet jede geänderte Datei.
- **Claude-Konfiguration:** Beide Container nutzen dasselbe Docker-Volume `axonivy-claude-config` (Anmeldung, Einstellungen, Verlauf).
- **Externe Dienste:** P07 braucht einen OpenAI-Schlüssel als Engine-Variable; P06 braucht für einen vollständigen Durchlauf Internet (genderize.io) und Daten in CreditorDB. P08 simuliert alle Fremdsysteme selbst.

Die frühere Umgebung mit `docker compose` (Engine 14.0.2) ist nur noch in der Git-Historie.

## Entwickeln (VS Code)

- **Nie beide Ordner zusammen öffnen:** `referenz/` und `ki/` immer getrennt, jeweils in ihrem eigenen Container.
- **Eigene Projekt-IDs:** KI-Projekte bekommen eine eigene `groupId`/`artifactId` (z. B. `de.wertschoepfer.ba` / `p01-beschaffungsantrag`).
- **Originale nur dokumentiert ändern:** Jede Änderung an `referenz/` steht mit Grund und Urheber in `cases/Pxx/fall.md`.

## Regeln für die Studie

- **Gleiche Bedingungen:** gleiche Engine-Version, gleiches Build- und Deploy-Verfahren, gleiche Testfälle und gleiche Messkonfiguration für beide Varianten.
- **Nachvollziehbarkeit:** Jede KI-Variante entsteht nur aus `aufgabe.md`. Jeder Prompt und jeder manuelle Eingriff steht in `protokoll.md`.
- **Keine Geheimnisse ins Repository:** API-Keys (z. B. OpenAI-Schlüssel für P07) nur als Variable in der Engine setzen. Die Zuordnung der Blindbewertung (`results/ratings/zuordnung`) bleibt intern.
