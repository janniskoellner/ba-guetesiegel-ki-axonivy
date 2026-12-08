# P01 Beschaffungsantrag – Steckbrief

| | |
|---|---|
| Repository | axonivy/demo-projects (https://github.com/axonivy/demo-projects) |
| Tag / Release | `v14.0.2` |
| Commit | `d843b61784e5996a619bf724b935e618decda8ec` (2026-11-26) |
| Lizenz | Apache License 2.0 |
| Entwickelt von | Axon Ivy AG (Dritte, nicht vom Verfasser) |
| Kopiert am | 01.12.2026, unverändert (ohne `target/` und `.git/`) |
| Referenzprojekt im Repo | `reference/workflow-demos` (Testprojekte des Originals nicht übernommen, über den Commit abrufbar) |
| KI-Variante im Repo | `generated/p01-beschaffungsantrag` (wird beim Vibecoding angelegt) |
| Engine-Applikationen | `p01-reference` und `p01-generated` (Deploy: `scripts/deploy.sh P01 reference` bzw. `generated`) |

## Bereinigung der Referenz (02.12.2026)

Auf Entscheidung des Verfassers wurden aus `reference/workflow-demos/process/` alle Prozesse gelöscht, die nicht zum Prüfobjekt eines Falls gehören. Sie waren Beispielprozesse des Herstellers und hätten im Portal neben den Prüfprozessen gestanden. Das Projekt wird von P01, P02 und P03 gemeinsam genutzt; behalten wurden die Prozesse aller drei Fälle.

- **Gelöscht:** `AgileBPM/AgileBPM`, `AgileBPM/FlowPatterns`, `BusinessCaseData/Workflow`, `BusinessData/BusinessData`, `BusinessData/ConcurrentModification`, `BusinessData/MigrateData`, `BusinessData/VerificationProcess`, `CaseMap/AbortRequest`, `CaseMap/ApproveLevel1`, `CaseMap/ApproveLevel2`, `CaseMap/CheckCompanyRegister`, `CaseMap/CollectPersonalData`, `CaseMap/ContractCreation`, `CaseMap/ExternalSolvencyService`, `CaseMap/InternalSolvencyCheck`, `CaseMap/ResumeRequest`, `CaseMap/VerifyPersonalData`, `Expiry/Expiry`, `Humantask/ProcurementRequestDynamic`, `Humantask/ProcurementRequestUserTask`, `Maintenance/HouseKeeper`, `Signal/PatternMatching`, `Trigger/NewEmployee`, `Trigger/ParkingLotReservation`, `WorkflowSystemEvent/WorkflowSystemEventListeners`
- **Nicht verändert:** die Prozesse des Prüfobjekts, alle Dialoge, Datenklassen und Java-Klassen
- **Wiederherstellbar:** Originalstand im Git-Commit `478ef70`
- **Folge für die Messung:** keine für das Prüfobjekt; projektweite Kennzahlen (z. B. Anzahl Prozesse) beziehen sich auf den bereinigten Stand

## Abgrenzung des Prüfobjekts

Das Ivy-Projekt enthält weitere Demos. Bewertet und gemessen wird nur:

- **Prozesse:** `process/Humantask/ProcurementRequestParallel.p.json`
- **Dialoge:** `dialog/workflow/humantask/` (EnterRequest, VerifyRequest, AcceptRequest, RequestDetails, RequestLog)
- **Datenklassen:** `dataclass/workflow/humantask/` (ProcurementRequest, LogEntry, User, Data)
- **Nicht Teil:** Die Varianten `ProcurementRequestUserTask` und `ProcurementRequestDynamic` nutzen dieselben Dialoge, werden aber nicht bewertet.

Alle übrigen Prozesse, Dialoge und Klassen des Projekts gehören nicht zum Prüfobjekt.

## Voraussetzungen

Keine (E-Mail-Versand läuft ohne Mailserver ins Leere bzw. ins Log).
