# P05 Urlaubsantrag mit Nebenschritten – Steckbrief

| | |
|---|---|
| Repository | axonivy-market/portal (https://github.com/axonivy-market/portal), Ordner Showcase |
| Tag / Release | `14.0.2` |
| Commit | `d0f25376e81af59b4016dc6f85bac8e723163cd6` (2026-11-30) |
| Lizenz | Apache License 2.0 |
| Entwickelt von | Axon Ivy AG (Dritte, nicht vom Verfasser) |
| Kopiert am | 01.12.2026, unverändert (ohne `target/` und `.git/`) |
| Referenzprojekt im Repo | `reference/portal-developer-examples` (Testprojekte des Originals nicht übernommen, über den Commit abrufbar) |
| KI-Variante im Repo | `generated/p05-urlaubsantrag` (wird beim Vibecoding angelegt) |
| Engine-Applikationen | `p05-reference` und `p05-generated` (Deploy: `scripts/deploy.sh P05 reference` bzw. `generated`) |

## Abgrenzung des Prüfobjekts

Das Ivy-Projekt enthält weitere Demos. Bewertet und gemessen wird nur:

- **Prozesse:** `process/Start Processes/LeaveRequestWithSideStep.p.json` und die aufgerufenen Nebenschritt-Prozesse
- **Dialoge:** `dialog/com/axonivy/portal/developerexamples/customization/sidestep/` (LeaveRequestCreation, LeaveRequestApproval, LeaveRequestSummary, LeaveRequestBusinessDetailsPage, SideStep*)
- **Datenklassen:** zugehörige Klassen unter `dataclass/`
- **Nicht Teil:** Alle übrigen Portal-Anpassungsbeispiele.

Alle übrigen Prozesse, Dialoge und Klassen des Projekts gehören nicht zum Prüfobjekt.

## Voraussetzungen

Axon Ivy Portal 14.0.2 (Abhängigkeit `portal-components` 14.0.2) muss in der Engine deployt sein.
