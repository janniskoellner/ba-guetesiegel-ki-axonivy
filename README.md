# ba-guetesiegel-ki-axonivy

Studienmaterial zur Bachelorarbeit „Konzeption eines Gütesiegels für KI-generierte Prozessanwendungen am Beispiel von Axon Ivy“. Für jeden Prüffall gibt es eine **Referenzlösung** (von Dritten entwickelt) und eine **KI-Variante** (per Vibecoding mit Claude erzeugt). Beide werden gleich gebaut, gleich deployt, gleich getestet und gleich gemessen.

## Aufbau

```
.devcontainer/ Entwicklungsumgebung: Dev Container mit Axon Ivy Engine 14.0.0, Java 25, Maven, Claude Code
cases/       Unterlagen je Prüffall (Stand alte Auswahl P00–P08, wird neu aufgesetzt)
               fall.md        Steckbrief: Quelle, Commit, Lizenz, Abgrenzung, Voraussetzungen
               aufgabe.md     Aufgabenbeschreibung für das Vibecoding
               protokoll.md   Prompts, Modell, Datum, manuelle Eingriffe
               testfaelle.md  fachliche Testfälle, identisch für beide Varianten
reference/   Originale (Referenzlösungen) als Ivy-Projekte, je Projekt genau einmal, unverändert
               *-14-0-0       öffentliche Projekte der Axon Ivy AG (übernommen aus der Testumgebung Ivytest)
               kitamura       interner PoC (P07, Kunde A)
generated/   KI-Varianten, ein Ivy-Projekt je Prüffall
results/     screening/ (Projektsichtung) · measurements/ · ratings/ (Blindbewertung) · analysis/
mocks/       Attrappen externer Dienste (DocuWare, natif.ai) mit Testdaten und Test-PDFs (für P07)
scripts/     sichtung_messung.sh
archive/     docker-compose/: frühere Umgebung (compose.yaml, ivy.yaml, deploy.sh, launcher.zip), nicht mehr in Gebrauch
```

## Prüffälle

> Veraltet: Die Tabelle zeigt die alte Auswahl. Die Referenzen von P00–P06 und P08 sind aus `reference/` entfernt (in der Git-Historie bis Commit c0e4cd9).

| Fall | Prozess | Referenz (`reference/…`) | KI-Variante (`generated/…`) |
|---|---|---|---|
| P00 | Pretest Quick-Start | `quick-start-tutorial` | `p00-pretest` |
| P01 | Beschaffungsantrag | `workflow-demos` | `p01-beschaffungsantrag` |
| P02 | Mitarbeiter-Onboarding/-Austritt | `workflow-demos` | `p02-onboarding` |
| P03 | Bestellung mit Benachrichtigung | `workflow-demos` | `p03-bestellung` |
| P04 | Bestellabwicklung mit Lager | `error-handling-demos` | `p04-bestellabwicklung` |
| P05 | Urlaubsantrag mit Nebenschritten | `portal-developer-examples` (+ Portal) | `p05-urlaubsantrag` |
| P06 | Lieferanten-Onboarding mit KI-Agenten | `smart-workflow-supplier-demo` (+ Smart Workflow) | `p06-lieferanten-onboarding` |
| P07 | Eingangsrechnung bis zur fachlichen Freigabe (intern, Kunde A) | `kitamura` (+ IDP, DocuWare) | `p07-eingangsrechnung` |
| P08 | Rechnungsprüfung Bau, Klick-Prototyp (intern, Kunde B) | `pvb_rechnungseingang` | `p08-rechnungspruefung` |

P00–P06 sind öffentliche Projekte der Axon Ivy AG. P07 und P08 sind interne Projekte der Wertschöpfer IT GmbH (vertraulich, Sperrvermerk); P08 ist ein Klick-Prototyp ohne durchgängige Prozesslogik. P01–P03 teilen sich ein Referenzprojekt. Bei P07 wird nur ein Teilprozess bewertet, weil der PoC danach unvollständig ist. Was genau zum Prüfobjekt gehört, steht in `cases/Pxx/fall.md`.

## Ausführen

Das Repository in VS Code öffnen und „Reopen in Container“ wählen. Der Dev Container installiert die Axon Ivy Engine 14.0.0 und die Axon-Ivy-Extension; die Extension startet die Engine und deployt alle Ivy-Projekte im Workspace in die Entwickler-Applikation.

- **Prozesse starten:** Dev-Workflow-UI unter `http://localhost:8080/~Developer-<workspace>/dev-workflow-ui/faces/home.xhtml` (Port 8080 wird weitergeleitet).
- **Verwaltung:** Engine Cockpit unter `http://localhost:8080/system/engine-cockpit`.
- **Engine-Konfiguration:** `.devcontainer/setup-engine-config.sh` (läuft nach jedem Container-Rebuild, schaltet die PrimeFaces-CSP ab).
- **Claude-Hooks:** `.claude/hooks/protect-ivy-versions.py` verhindert Änderungen an Ivy-Versionen, `.claude/hooks/report-file-changes.py` meldet jede geänderte Datei.
- **Externe Dienste (P07):** Die Attrappen in `mocks/` laufen im Dev Container noch nicht automatisch.

Die frühere Umgebung mit `docker compose` (Engine 14.0.2, eine Applikation je Fall und Variante, Startseite `launcher`) liegt unter `archive/docker-compose/`.

## Entwickeln (VS Code)

- **Immer nur ein Projekt öffnen:** z. B. `generated/p01-beschaffungsantrag`, nie `reference/` und `generated/` zusammen.
- **Eigene Projekt-IDs:** KI-Projekte bekommen eine eigene `groupId`/`artifactId` (z. B. `de.wertschoepfer.ba` / `p01-beschaffungsantrag`).
- **Originale unverändert lassen:** Die Projekte in `reference/` werden nicht verändert.

## Regeln für die Studie

- **Gleiche Bedingungen:** gleiche Engine-Version, gleiches Build- und Deploy-Verfahren, gleiche Testfälle und gleiche Messkonfiguration für beide Varianten.
- **Nachvollziehbarkeit:** Jede KI-Variante entsteht nur aus `aufgabe.md`. Jeder Prompt und jeder manuelle Eingriff steht in `protokoll.md`.
- **Keine Geheimnisse ins Repository:** API-Keys (z. B. LLM-Key für P06) nur als Variable in der Engine setzen. Die Zuordnung der Blindbewertung (`results/ratings/zuordnung`) bleibt intern.
