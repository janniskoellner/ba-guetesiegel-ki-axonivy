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

## Bereinigung der Referenz (02.12.2026)

Auf Entscheidung des Verfassers wurden aus `reference/error-handling-demos/process/` alle Prozesse gelöscht, die nicht zum Prüfobjekt eines Falls gehören. Sie waren Beispielprozesse des Herstellers und hätten im Portal neben den Prüfprozessen gestanden. Behalten wurde außerdem `ErrorHandler.p.json`: Er fängt als projektweite Fehlerbehandlung (`ivy:error`) Fehler aus `Order.p.json` ab, die der Prozess nicht selbst behandelt.

- **Gelöscht:** `Approval`, `Booking/Booking`, `Booking/Service/Car`, `Booking/Service/Flight`, `Factory/Factory`, `Factory/Production`, `Misc/CancelDialog`, `System`
- **Nicht verändert:** die Prozesse des Prüfobjekts, alle Dialoge, Datenklassen und Java-Klassen
- **Wiederherstellbar:** Originalstand im Git-Commit `478ef70`
- **Folge für die Messung:** keine für das Prüfobjekt; projektweite Kennzahlen (z. B. Anzahl Prozesse) beziehen sich auf den bereinigten Stand

## Abgrenzung des Prüfobjekts

Das Ivy-Projekt enthält weitere Demos. Bewertet und gemessen wird nur:

- **Prozesse:** `process/Order/Order.p.json`
- **Dialoge:** `dialog/error/handling/demo/` RegisterOrder, OrderShipped
- **Datenklassen:** `dataclass/error/handling/demo/` Order, StockItem, Data
- **Nicht Teil:** Booking, Factory, Approval, ErrorHandler und andere Fehlerbehandlungs-Demos.

Alle übrigen Prozesse, Dialoge und Klassen des Projekts gehören nicht zum Prüfobjekt.

## Voraussetzungen

Keine externe Datenbank: Das Lager nutzt eine In-Memory-HSQLDB (`stock`, `jdbc:hsqldb:mem:StockDb` in `config/databases.yaml`). Die Tabelle wird beim Start im Prozess angelegt.
