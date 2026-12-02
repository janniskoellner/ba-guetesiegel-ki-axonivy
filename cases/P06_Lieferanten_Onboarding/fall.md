# P06 Lieferanten-Onboarding mit KI-Agenten – Steckbrief

| | |
|---|---|
| Repository | axonivy-market/smart-workflow (https://github.com/axonivy-market/smart-workflow), Ordner demo |
| Tag / Release | `v14.0.0` |
| Commit | `9181a9535d857440e17a853bb99008033da17504` (2026-10-29) |
| Lizenz | Apache License 2.0 |
| Entwickelt von | Axon Ivy AG (Dritte, nicht vom Verfasser) |
| Kopiert am | 01.12.2026, unverändert (ohne `target/` und `.git/`) |
| Referenzprojekt im Repo | `reference/smart-workflow-supplier-demo` (Testprojekte des Originals nicht übernommen, über den Commit abrufbar) |
| KI-Variante im Repo | `generated/p06-lieferanten-onboarding` (wird beim Vibecoding angelegt) |
| Engine-Applikationen | `p06-reference` und `p06-generated` (Deploy: `scripts/deploy.sh P06 reference` bzw. `generated`) |

## Abgrenzung des Prüfobjekts

Das Ivy-Projekt enthält weitere Demos. Bewertet und gemessen wird nur:

- **Prozesse:** `process/smart/workflow/supplier/demo/SupplierOnboarding.p.json`, `agents/SupplierAssistantAgent.p.json`, `agents/SupplierValidationAgent.p.json`
- **Dialoge:** alle unter `dialog/` (Supplier*, StartDemo, EndDemo)
- **Datenklassen:** alle unter `dataclass/`
- **Hinweis:** Das ganze Projekt ist das Prüfobjekt. Ob nur ein Teilprozess nachgebaut wird, ist noch offen.

Alle übrigen Prozesse, Dialoge und Klassen des Projekts gehören nicht zum Prüfobjekt.

## Voraussetzungen

Smart Workflow (Abhängigkeit `smart-workflow`) und ein LLM-Provider mit API-Key (z. B. `smart-workflow-anthropic`). Den Key nur als Variable in der Engine setzen, nie ins Repository.
