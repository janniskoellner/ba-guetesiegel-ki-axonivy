# P04 Bestellabwicklung mit Lager – Steckbrief

| | |
|---|---|
| Repository | axonivy/demo-projects (https://github.com/axonivy/demo-projects) |
| Tag / Release | `v14.0.2` |
| Commit | `d843b61784e5996a619bf724b935e618decda8ec` (2026-11-26) |
| Lizenz | Apache License 2.0 |
| Entwickelt von | Axon Ivy AG (Dritte, nicht vom Verfasser) |
| Kopiert am | 01.12.2026, unverändert (ohne `target/` und `.git/`) |
| Referenzprojekt im Repo | `reference/error-handling-demos` (Testprojekte des Originals nicht übernommen, über den Commit abrufbar) |
| KI-Variante im Repo | `generated/p04-bestellabwicklung` (wird beim Vibecoding angelegt) |
| Engine-Applikationen | `p04-reference` und `p04-generated` (Deploy: `scripts/deploy.sh P04 reference` bzw. `generated`) |

## Abgrenzung des Prüfobjekts

Das Ivy-Projekt enthält weitere Demos. Bewertet und gemessen wird nur:

- **Prozesse:** `process/Order/Order.p.json`
- **Dialoge:** `dialog/error/handling/demo/` RegisterOrder, OrderShipped
- **Datenklassen:** `dataclass/error/handling/demo/` Order, StockItem, Data
- **Nicht Teil:** Booking, Factory, Approval, ErrorHandler und andere Fehlerbehandlungs-Demos.

Alle übrigen Prozesse, Dialoge und Klassen des Projekts gehören nicht zum Prüfobjekt.

## Voraussetzungen

Keine externe Datenbank: Das Lager nutzt eine In-Memory-HSQLDB (`stock`, `jdbc:hsqldb:mem:StockDb` in `config/databases.yaml`). Die Tabelle wird beim Start im Prozess angelegt.
