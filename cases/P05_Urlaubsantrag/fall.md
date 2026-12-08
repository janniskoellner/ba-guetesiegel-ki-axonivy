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

## Bereinigung der Referenz (02.12.2026)

Auf Entscheidung des Verfassers wurden aus `reference/portal-developer-examples/process/` alle Prozesse gelöscht, die nicht zum Prüfobjekt eines Falls gehören. Sie waren Beispielprozesse des Herstellers und hätten im Portal neben den Prüfprozessen gestanden. Behalten wurden die Nebenschritt-Prozesse `Signal/LeaveRequestSideStep1–3` und `Signal/GetSecurityMembersForSideStep`. Mit den gelöschten `Functional Processes` entfallen die Portal-Anpassungen des Beispielprojekts (z. B. eigene Logout-Seite); in der App gilt dann das Standard-Portal.

- **Gelöscht:** `Functional Processes/CustomCalculateTaskDelegate`, `Functional Processes/CustomChangePassword`, `Functional Processes/CustomExtendTaskLeave`, `Functional Processes/CustomLoadSubMenuItems`, `Functional Processes/CustomLogoutPage`, `Functional Processes/CustomPageHeaderAndFooter`, `Functional Processes/CustomProcessInformation`, `Functional Processes/CustomResetPassword`, `Functional Processes/CustomSendPasswordResetEmail`, `Functional Processes/HideSystemCase`, `Functional Processes/SetBusinessEntityId`, `Start Processes/CaseDetailsCustomWidgetExample`, `Start Processes/CreateTestData`, `Start Processes/CustomAction`, `Start Processes/CustomCaseInfomationForTaskTemplate`, `Start Processes/CustomParamForTaskTemplates`, `Start Processes/GlobalGrowl`, `Start Processes/HideTechnicalStuff`, `Start Processes/IFrameExample`, `Start Processes/PhotoLibraryOfDefaultProcessImageExample`, `Start Processes/ProcessSortingByIndex`, `Start Processes/ProcessViewerPermission`, `Start Processes/TaskDetailsCustomWidgetExample`
- **Nicht verändert:** die Prozesse des Prüfobjekts, alle Dialoge, Datenklassen und Java-Klassen
- **Wiederherstellbar:** Originalstand im Git-Commit `478ef70`
- **Folge für die Messung:** keine für das Prüfobjekt; projektweite Kennzahlen (z. B. Anzahl Prozesse) beziehen sich auf den bereinigten Stand

## Abgrenzung des Prüfobjekts

Das Ivy-Projekt enthält weitere Demos. Bewertet und gemessen wird nur:

- **Prozesse:** `process/Start Processes/LeaveRequestWithSideStep.p.json` und die aufgerufenen Nebenschritt-Prozesse
- **Dialoge:** `dialog/com/axonivy/portal/developerexamples/customization/sidestep/` (LeaveRequestCreation, LeaveRequestApproval, LeaveRequestSummary, LeaveRequestBusinessDetailsPage, SideStep*)
- **Datenklassen:** zugehörige Klassen unter `dataclass/`
- **Nicht Teil:** Alle übrigen Portal-Anpassungsbeispiele.

Alle übrigen Prozesse, Dialoge und Klassen des Projekts gehören nicht zum Prüfobjekt.

## Voraussetzungen

Axon Ivy Portal 14.0.2 (Abhängigkeit `portal-components` 14.0.2) muss in der Engine deployt sein.
