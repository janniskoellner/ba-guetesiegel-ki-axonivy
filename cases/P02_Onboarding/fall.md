# P02 Mitarbeiter-Onboarding/-Austritt – Steckbrief

| | |
|---|---|
| Repository | axonivy/demo-projects (https://github.com/axonivy/demo-projects) |
| Tag / Release | `v14.0.2` |
| Commit | `d843b61784e5996a619bf724b935e618decda8ec` (2026-11-26) |
| Lizenz | Apache License 2.0 |
| Entwickelt von | Axon Ivy AG (Dritte, nicht vom Verfasser) |
| Kopiert am | 01.12.2026, unverändert (ohne `target/` und `.git/`) |
| Referenzprojekt im Repo | `reference/workflow-demos` (Testprojekte des Originals nicht übernommen, über den Commit abrufbar) |
| KI-Variante im Repo | `generated/p02-onboarding` (wird beim Vibecoding angelegt) |
| Engine-Applikationen | `p02-reference` und `p02-generated` (Deploy: `scripts/deploy.sh P02 reference` bzw. `generated`) |

## Abgrenzung des Prüfobjekts

Das Ivy-Projekt enthält weitere Demos. Bewertet und gemessen wird nur:

- **Prozesse:** `process/Signal/NewEmployee.p.json`, `KeyCardDelivery.p.json`, `QuitEmployee.p.json`
- **Dialoge:** `dialog/workflow/signal/` (CreateUser, TaskForm, QuitUser, QuitSignalSent)
- **Datenklassen:** `dataclass/workflow/signal/` (User, CreateUserProcess, FacilityManagementData, QuitUserEvent, QuitUserProcess)
- **Nicht Teil:** `Signal/PatternMatching.p.json` (technische Demo).

Alle übrigen Prozesse, Dialoge und Klassen des Projekts gehören nicht zum Prüfobjekt.

## Voraussetzungen

Rollen HR Manager, IT Manager, Office Manager in der Engine (aus `config/roles.yaml`).
