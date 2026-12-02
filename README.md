# ba-guetesiegel-ki-axonivy

Studienmaterial zur Bachelorarbeit „Konzeption eines Gütesiegels für KI-generierte Prozessanwendungen am Beispiel von Axon Ivy“. Für jeden Prüffall gibt es eine **Referenzlösung** (von Dritten entwickelt) und eine **KI-Variante** (per Vibecoding mit Claude erzeugt). Beide werden gleich gebaut, gleich deployt, gleich getestet und gleich gemessen.

## Aufbau

```
cases/       Unterlagen je Prüffall (P00 Pretest, P01–P08)
               fall.md        Steckbrief: Quelle, Commit, Lizenz, Abgrenzung, Voraussetzungen
               aufgabe.md     Aufgabenbeschreibung für das Vibecoding
               protokoll.md   Prompts, Modell, Datum, manuelle Eingriffe
               testfaelle.md  fachliche Testfälle, identisch für beide Varianten
reference/   Originale (Referenzlösungen) als Ivy-Projekte, je Projekt genau einmal, unverändert
generated/   KI-Varianten, ein Ivy-Projekt je Prüffall
results/     screening/ (Projektsichtung) · measurements/ · ratings/ (Blindbewertung) · analysis/
mocks/       Attrappen externer Dienste (DocuWare, natif.ai) mit Testdaten und Test-PDFs
scripts/     deploy.sh (Bauen + Deployen), sichtung_messung.sh
```

## Prüffälle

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

```bash
docker compose up -d                 # Engine 14.0.2 starten
scripts/deploy.sh P01 reference      # → Applikation p01-reference
scripts/deploy.sh P01 generated      # → Applikation p01-generated
```

- **Eine Applikation je Fall und Variante:** z. B. `p01-reference` und `p01-generated`. Dadurch gibt es keine Konflikte bei Projekt-IDs, Rollen oder Abhängigkeiten, und beide Varianten laufen unter gleichen Bedingungen.
- **Was das Skript macht:** Es baut das Projekt mit Maven, packt abhängige Projekte (Portal, Smart Workflow) mit dazu und legt alles ins Deploy-Verzeichnis der Engine. Ein erneuter Aufruf erzeugt eine neue Version.
- **Wo die Anwendungen laufen:** Prozesse unter `http://localhost:8080/<application>/`, Verwaltung im Engine Cockpit unter `http://localhost:8080/system/engine-cockpit`.
- **Externe Dienste:** werden in Tests durch die Attrappen in `mocks/` ersetzt (`http://localhost:8090`). Die Umleitung steht in `cases/Pxx_*/app.yaml` und gilt für beide Varianten.
- **Demo-Modus:** Die Engine läuft im Demo-Modus. Nach einem Neustart sind alle Applikationen und Daten weg; dann neu deployen.

## Entwickeln (VS Code)

- **Immer nur ein Projekt öffnen:** z. B. `generated/p01-beschaffungsantrag`, nie `reference/` und `generated/` zusammen.
- **Eigene Projekt-IDs:** KI-Projekte bekommen eine eigene `groupId`/`artifactId` (z. B. `de.wertschoepfer.ba` / `p01-beschaffungsantrag`).
- **Originale unverändert lassen:** Die Projekte in `reference/` werden nicht verändert.

## Regeln für die Studie

- **Gleiche Bedingungen:** gleiche Engine-Version, gleiches Build- und Deploy-Verfahren, gleiche Testfälle und gleiche Messkonfiguration für beide Varianten.
- **Nachvollziehbarkeit:** Jede KI-Variante entsteht nur aus `aufgabe.md`. Jeder Prompt und jeder manuelle Eingriff steht in `protokoll.md`.
- **Keine Geheimnisse ins Repository:** API-Keys (z. B. LLM-Key für P06) nur als Variable in der Engine setzen. Die Zuordnung der Blindbewertung (`results/ratings/zuordnung`) bleibt intern.
