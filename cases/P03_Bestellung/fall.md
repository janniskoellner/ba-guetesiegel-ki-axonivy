# P03 Bestellung mit Benachrichtigung – Steckbrief

| | |
|---|---|
| Repository | axonivy/demo-projects (https://github.com/axonivy/demo-projects) |
| Tag / Release | `v14.0.2` |
| Commit | `d843b61784e5996a619bf724b935e618decda8ec` (2026-11-26) |
| Lizenz | Apache License 2.0 |
| Entwickelt von | Axon Ivy AG (Dritte, nicht vom Verfasser) |
| Kopiert am | 01.12.2026, unverändert (ohne `target/` und `.git/`) |
| Referenzprojekt im Repo | `reference/workflow-demos` (Testprojekte des Originals nicht übernommen, über den Commit abrufbar) |
| KI-Variante im Repo | `generated/p03-bestellung` (wird beim Vibecoding angelegt) |
| Engine-Applikationen | `p03-reference` und `p03-generated` (Deploy: `scripts/deploy.sh P03 reference` bzw. `generated`) |

## Abgrenzung des Prüfobjekts

Das Ivy-Projekt enthält weitere Demos. Bewertet und gemessen wird nur:

- **Prozesse:** `process/BusinessNotification/OrderProcess.p.json`
- **Dialoge:** `dialog/workflow/order/` (InputOrder, ProcessOrder, BookPayment, DeliverOrder, SendInvoice)
- **Datenklassen:** `dataclass/workflow/order/` (Order, OrderData, Person)


Alle übrigen Prozesse, Dialoge und Klassen des Projekts gehören nicht zum Prüfobjekt.

## Voraussetzungen

Rollen aus `config/roles.yaml`.
