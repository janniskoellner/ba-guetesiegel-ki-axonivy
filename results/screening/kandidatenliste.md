# Kandidatenliste Referenzprojekte (Sichtung 01.12.2026)

Vollständige Sichtung aller öffentlich verfügbaren Axon-Ivy-Projekte als Grundlage für die Auswahl. Die frühere Shortlist (die frühere Shortlist) ist darin aufgegangen.

## 1. Durchsuchte Quellen

| Quelle | Umfang | Ergebnis |
|---|---|---|
| Axon Ivy Market (market.axonivy.com), alle Einträge | ca. 100 Produkte: 9 Demos, ca. 35 Utils, ca. 55 Connectoren | Katalog vollständig gelesen |
| GitHub `axonivy/demo-projects` (offizielle Demos, Apache 2.0) | 6 Demo-Projekte | Tag `v14.0.2` passt zur eigenen Engine |
| GitHub `axonivy-market` (Quellcode aller Market-Produkte) | 95 aktive Repositories, 80 davon mit Demo-Unterprojekt | Alle geklont und vermessen |
| GitHub `axonivy-market/portal` → `Showcase` | 5 Projekte | Vermessen |
| GitHub `axonivy` (übrige Repos) | 60 Repositories, fast nur Werkzeuge und Editoren | Nur `extension-demos` und `project-build-examples` enthalten Ivy-Projekte, beide technisch |
| GitHub-weite Suche (Code- und Repo-Suche nach Ivy-Projektdateien, Topics „axonivy“) | ca. 15 Treffer von Dritten | Vermessen, meist alte Versionen |
| Archivierte Market-Repos | 17 (z. B. hubspot, dmn-decision-table, basic-workflow-ui) | Nicht berücksichtigt (veraltet) |

**Nicht gefunden:** Den Quellcode zum Market-Eintrag „Rule Engine Demos“ gibt es nicht öffentlich. Bei Bedarf Konrad fragen.

**Rohdaten:** `sichtung_rohdaten.tsv` (217 Ivy-Projekte). Das Messskript liegt in `scripts/sichtung_messung.sh`.

## 2. Legende

- **E:** BPMN-Elemente im Prozess, ohne Kommentare und Gateway-Pfade
- **H:** Human-Elemente (User Tasks, Dialogaufrufe, Task-Wechsel)
- **Java:** Java-Zeilen ohne Leerzeilen. Das ist ein Wert pro Ivy-Projekt, nicht pro Prozess.
- **UI:** Dialoge (xhtml + Form-Editor)
- **IF:** Schnittstellen (REST, SOAP, DB, E-Mail)
- **Tests:** Anzahl der vorhandenen Testklassen im Projekt
- **Ext.:** Externe Abhängigkeit für die Ausführung (Konto, API-Key, Lizenz)
- **Version:** 14.x = direkt lauffähig, 13.x = kleine Migration nötig, ≤12 = größere Migration nötig

Prüfobjekt ist jeweils ein fachlich abgeschlossener Prozess mit seinen Dialogen, Datenklassen und Java-Klassen.

**Erste Einschätzung:**
- **++** sehr geeignet
- **+** geeignet
- **o** bedingt geeignet
- **–** eher nicht geeignet

## 3. Kandidaten

### A. Fachprozesse aus offiziellen Demos, ohne externe Abhängigkeit

| ID | Arbeitstitel | Quelle / Pfad | Ver. | E | H | Java | UI | IF | Tests | Einsch. | Bemerkung |
|---|---|---|---|---|---|---|---|---|---|---|---|
| K01 | Beschaffungsantrag (parallel) | demo-projects/workflow-demos `Humantask/ProcurementRequestParallel` | 14 | 13 | 7 | gering | 5 | E-Mail | ja | ++ | Varianten: `…UserTask` (E9), `…Dynamic` (E22). Eignet sich für Schwierigkeitsstufen. |
| K02 | Mitarbeiter-Onboarding/-Austritt | workflow-demos `Signal/NewEmployee`, `KeyCardDelivery`, `QuitEmployee` | 14 | 31 | 6 | gering | 2 | – | ja | ++ | Signale, mehrere Rollen |
| K03 | Bestellung mit Benachrichtigung | workflow-demos `BusinessNotification/OrderProcess` | 14 | 17 | 9 | gering | 5 | – | ja | + | Klarer Geschäftsfall |
| K04 | Kreditantrag (CaseMap) | workflow-demos `CaseMap/*` (11 Prozesse) | 14 | ca. 30 | 3 | gering | ja | – | ja | o | Spezialfeature CaseMap, komplex |
| K05 | Business Data / Verifizierung | workflow-demos `BusinessData/BusinessData`, `VerificationProcess` | 14 | 24 | 5 | gering | ja | Persistenz | ja | + | Datenhaltung im Prozess |
| K06 | Aufgaben mit Ablauffrist | workflow-demos `Expiry/Expiry` | 14 | 13 | 3 | gering | ja | – | ja | o | Eskalation per Zeit |
| K07 | Agile BPM / Ad-hoc-Aufgaben | workflow-demos `AgileBPM/AgileBPM`, `FlowPatterns` | 14 | 31/33 | 6/3 | gering | ja | – | ja | o | Eher Musterkatalog |
| K08 | Bestellabwicklung mit Lager | demo-projects/error-handling-demos `Order/Order` | 14 | 26 | 2 | – | 2 | DB (8×) | – | ++ | Fehlerpfade, Datenbank |
| K09 | Reisebuchung (Flug + Auto) | error-handling-demos `Booking/Booking`, `Service/Flight`, `Service/Car` | 14 | 24 | 1 | – | ja | – | – | + | Subprozesse, Fehlerbehandlung |
| K10 | Fertigung | error-handling-demos `Factory/Factory`, `Production` | 14 | 15 | 0 | – | – | System | – | o | Ohne Dialoge |
| K11 | Genehmigung per REST | demo-projects/connectivity-demos `rest/approval`, `createApproval` + Java-Service | 14 | 15 | 1 | mittel | 1 | REST | ja | ++ | Einziger Fall mit Java + REST + BPMN |
| K12 | Personenverwaltung REST/SOAP | connectivity-demos `rest/callOwnPersonRestService`, `soap/service/personService`, `soap/client/personClient` | 14 | 31 | 1 | mittel | ja | REST, SOAP | ja | + | Schnittstellen-Schwerpunkt |
| K13 | Datei-Upload | connectivity-demos `rest/fileUpload` | 14 | 16 | 1 | mittel | ja | REST | ja | o | |
| K14 | Spielerverwaltung (DB-CRUD) | demo-projects/db-demos `activity/playerDemo`, `CRUDuserProperties` | 14 | 29 | 1 | 57 | 4 | DB | ja | + | Klassisches CRUD |
| K15 | Quick-Start-Tutorial | demo-projects/quick-start-tutorial | 14 | 4 | 1 | – | 1 | – | – | Pretest | Zum Testen von Prompt-Protokoll und Bewertungsbogen |

### B. Fachprozesse aus Market-Utils (Version 13.x / 14.x)

| ID | Arbeitstitel | Quelle / Pfad | Ver. | E | H | Java | UI | IF | Tests | Einsch. | Bemerkung |
|---|---|---|---|---|---|---|---|---|---|---|---|
| K16 | Bestellanforderung mit Zahlung | case-process-viewer-utils-demo `PurcharseRequestDemo` | 13.2 | 36 | 13 | 33 | 4 | – | 6 | ++ | Mehrstufige Freigabe (Einkauf, Buchhaltung) |
| K17 | Flugbuchung | process-analyser-demo `FlightBookingDemo` | 13.2 | 48 | 14 | 293* | 8* | E-Mail | 10* | + | Groß; Teile sind Dummy-Schritte für die Analyse |
| K18 | Flugplanung | process-analyser-demo `FlightPlanningDemo` | 13.2 | 38 | 13 | * | * | – | * | o | Zusammen mit K17/K19 als Paket möglich |
| K19 | Flugzahlung | process-analyser-demo `FlightPaymentDemo` | 13.2 | 34 | 6 | * | * | – | * | o | |
| K20 | Hotelbuchung | process-analyser-demo `AutomicHotelBooking` | 13.2 | 13 | 6 | * | * | – | * | o | |
| K21 | Visumsvalidierung | process-analyser-demo `demo/VisaValidation` | 13.2 | 17 | 2 | * | * | REST, DB | * | + | Systemprozess mit Retry |
| K22 | Hypothek Immobilienkauf | process-analyser-demo `MortgagePurchaseProperty` | 13.2 | 8 | 5 | * | 0 | – | * | – | Ohne Dialoge, nur Skelett |
| K23 | Freigabe mit Entscheidungshistorie | approval-decision-utils-demo | 13.2 | 16 | 10 | 741 | 11 | – | 2 | ++ | Java- und UI-lastig |
| K24 | DSGVO-konforme Löschung | gdpr-utils-demo | 13.2 | 15 | 4 | 117 | – | DB | 3 | + | |
| K25 | Mails zum Fall | case-mail-component-utils-demo | 14.0 | 16 | 2 | 132 | 2 | E-Mail | 1 | o | |
| K26 | Einladung externer Nutzer | anonymous-user-demos `anonymous-demos-open` + `core` | 13.1 | 31 | 5 | 19 | 3 | E-Mail | 0 | + | Token-basierter Zugriff ohne Registrierung |
| K27 | Persistenz (DAO) | persistence-utils-demo | 14.0 | 9 | 2 | 2178 | 3 | DB | 49 | + | Sehr gut für Java-Metriken, viele Tests |
| K28 | Master-Detail-Ansicht | master-detail-utils | 13.2 | 10 | 3 | 2132 | 3 | – | 1 | o | UI-Muster |
| K29 | Stateful Datatable | stateful-datatable-demo | 13.1 | 10 | 1 | 2435 | 1 | DB | 1 | o | Reine UI-Komponente |
| K30 | Form-Editor-Demos | formeditor-demos | 13.2 | 13 | 6 | – | 3 Formen | – | 4 | + | Neuer Form-Editor (f.json), relevant für KI-generierte Formulare |
| K31 | Dokumente erzeugen | doc-factory-demos | 14.0 | 94 | 6 | 780 | 5 | – | 47 | o | Aspose-Bibliothek, technischer Fokus |
| K32 | Mehrstufige Eskalation | pattern-demos-multi-stage-escalation | 14.0 | 15 | 2 | 74 | 0 | – | – | o | Musterbeispiel |
| K33 | Parallele Aufgaben | pattern-demos-paralleltasks | 14.0 | 11 | 2 | 137 | 1 | – | – | o | |
| K34 | Sperren (Lock) | pattern-demos-lock | 14.0 | 14 | 4 | 341 | 1 | DB | – | o | |
| K35 | Hintergrund-Job | pattern-demos-job | 14.0 | 13 | 3 | 1065 | 1 | DB | – | o | Java-lastig |
| K36 | Admin-Task / Validierung | pattern-demos-admintask, -validation | 14.0 | 6 | 2 | 122/214 | 1–2 | – | – | – | Zu klein |

\* Werte gelten für das ganze Projekt process-analyser-demo.

### C. Portal-Showcase (Version 14.0.2, setzt Axon Ivy Portal voraus)

| ID | Arbeitstitel | Pfad | E | H | Einsch. | Bemerkung |
|---|---|---|---|---|---|---|
| K37 | Urlaubsantrag mit Nebenschritten | portal-developer-examples `LeaveRequestWithSideStep` | 19 | 7 | + | Klassischer Geschäftsfall; Portal muss mit deployt werden |
| K38 | Urlaubsantrag (einfach) | portal-user-examples / components-examples `LeaveRequest` | 6 | 3 | o | Klein |
| K39 | Firmenanlage | portal-components-examples `CreateCompanyExample` | 13 | 2 | o | Signale |
| K40 | Business Details | portal-components-examples `BusinessDetails` | 27 | 4 | o | Portal-spezifisch |
| K41 | Internal Support (Testprozesse) | InternalSupport `TestTaskFlow` u. a. | 182 | 44 | – | Testdaten-Generatoren, kein Fachprozess |

### D. Mit KI oder externen Diensten

| ID | Arbeitstitel | Quelle | Ver. | E | Java | UI | Tests | Ext. | Einsch. | Bemerkung |
|---|---|---|---|---|---|---|---|---|---|---|
| K42 | Lieferanten-Onboarding mit KI-Agenten | smart-workflow `demo/smart-workflow-supplier-demo` | 14.0 | 103 | 6276 | 26 | 45 | LLM-API-Key | + | Größter und realistischster Fachprozess; passt thematisch (KI); evtl. zu groß |
| K43 | Shopping / Support mit KI | smart-workflow-demo `Business/*` | 14.0 | 7–17 je Prozess | 2890* | 18* | 161* | LLM-API-Key | o | |
| K44 | Dokumentenverarbeitung (IDP) | idp-utils-demo `IDPDemo` | 14.0 | 24 | 367 | 4 | 7 | IDP-Service | o | |

### E. Connector-Demos (Schwerpunkt Schnittstellen, meist Konto oder API-Key nötig)

Die meisten Connector-Demos sind sehr klein (3–7 Elemente, 1 Dialog). Größere oder ohne Konto testbare Demos:

| ID | Connector-Demo | Ver. | E | Java | Tests | Ext. | Einsch. |
|---|---|---|---|---|---|---|---|
| K45 | Coffee Machine (Onboarding-Tutorial, lokale Services) | 14.0 | 7 | 20 | 1 | keine | + als Pretest |
| K46 | DocuWare (mit Server-Mockup) | 14.0 | 37 | 573 | 15 | Mockup vorhanden | + |
| K47 | Jira | 14.0 | 32 | – | 4 | Jira-Konto | o |
| K48 | Salesforce | 13.2 | 30 | 470 | 9 | Konto | o |
| K49 | Microsoft 365 (Kalender, Mail, To Do) | 14.0 | 8–10 | 0–89 | – | Azure-App | o |
| K50 | DocuSign / Skribble / Sproof (E-Signatur) | 13.2–14.0 | 6–17 | bis 182 | 3–6 | Konto | o |
| K51 | Threema / Slack / Mattermost | 13.2 | 6–14 | bis 270 | 1–8 | Konto | o |
| K52 | UPS / SBB / Stripe | 13.2 | 6–12 | bis 216 | 4–11 | API-Key | o |
| K53 | IBM MQ / Kafka | 13.2 | 15–16 | ca. 1120 | 1–5 | Broker (Docker möglich) | o |
| K54 | Currency Converter / Genderize / OpenWeather | 13.2 | 3–4 | bis 621 | 1–8 | frei bzw. Key | – zu klein |

Weitere ca. 25 Connector-Demos haben nur 3 Elemente und 1 Dialog: Adobe Sign, Alfresco, Amazon, Asana, A-Trust, Azure, Cells, DeepL, Docker, Excel, Google, Keycloak, LDAP, OnlyOffice, PDF, RTF, SFTP, Snowflake, Tel-Search, UiPath, VertexAI, Words u. a. Sie sind als Prüfobjekt **nicht geeignet**.

### F. Projekte von Dritten (Community, Schulungen)

| ID | Projekt | Ver. | Inhalt | Lizenz | Einsch. |
|---|---|---|---|---|---|
| K55 | `mnhnam/axon-ivy-linkedin-demos` (Financial Tracker 1–3, Decision Maker) | 12.0 | Kleine Apps, Java 100–670 Zeilen | Apache 2.0 | o (Migration auf 14 nötig) |
| K56 | `fan-axonivy/ivy-examples` (Mail-Attachment, Persistence, Validation Form) | 12.0 | Technische Beispiele | Apache 2.0 | o |
| K57 | `timothyganskow95-stack/Axon-Ivy-Tutorial` | 10.0 | Kleine App mit DB, E8 | keine | – (Lizenz, alt) |
| K58 | Pizza-Store-Schulungsprojekte (`hoang-le-mesoneer/pizza-store`, `phat-vu-meso/ivy-pizza-store`, `y-tran-mesoneer/kata-piza`) | 6.3–8.0 | Bestellprozess Pizzeria, Java 280–430, 6–7 Dialoge | keine | – (sehr alt, keine Lizenz) |
| K59 | `thanglequoc/imotorbike-training` | ca. 6 (2017) | Schulungsprojekt Motorradverleih | keine | – |
| K60 | `axonivy-market/mobileapp` → `mobile-demo` | 11.2 | Showcase-Prozesse, E157 | Apache 2.0 | – (Testdaten-Generatoren) |

**Ohne Lizenzangabe** gilt „alle Rechte vorbehalten“. Diese Projekte dürfen ohne Zustimmung nicht als Referenz in der Arbeit verwendet werden.

### G. Ausgeschlossen (Begründung)

- **Reine Bibliotheken:** Connector-Kernprojekte, Utils-Kernprojekte, `smart-workflow` Modelle/RAG. Sie enthalten keinen Prozess.
- **Reine UI-/Technik-Showcases:** `html-dialog-demos` (49 Dialoge zu Komponenten), `pattern-demos-components/-pdfviewer/-placeholder/-primefacesextensions/-zip`, `cms-live-editor`, `jsf-formarchive-util`, `captcha-utils`, `html-dialog-utils`, `process-inspector-demo` (abstrakte Testflüsse).
- **Werkzeuge der Plattform:** Repos in `axonivy` wie Editoren, Docker-/Kubernetes-Samples, `extension-demos`, `project-build-examples`.
- **Testprojekte:** `*-test`, `*-webtest`, `process-miner-viewer/tests`.
- **Veraltet/deprecated:** Einträge im Market (AI Assistant, Express, DMN, ChatGPT u. a.) und archivierte Repos.

## 4. Beobachtungen für die Auswahl

1. **Java-Anteil:** Fachlich gute Prozesse (K01–K09) haben kaum Java. Java-lastige Kandidaten sind K11, K12, K23, K27, K42 und K46. Für die Wartbarkeitsmetrik (statische Codeanalyse) sollten mindestens 2 davon dabei sein.
2. **Größte Fachanwendung:** K42 (Lieferanten-Onboarding) ist die einzige Anwendung nahe an einem echten Kundenprojekt. Sie braucht einen LLM-Key und ist für eine Vibecoding-Sitzung wahrscheinlich zu groß. Eine Option wäre ein Teilprozess.
3. **Versionen:** 14.x-Kandidaten laufen direkt. Die 13.x-Kandidaten (B) müssten vor der Messung auf 14 migriert werden; das ist meist nur die Parent-Version im pom.
4. **Testbarkeit:** Offline testbar sind A, B und C. D und E brauchen Konten. Ausnahmen sind K45 und K46, die lokale Services bzw. ein Mockup mitbringen.
5. **Data Contamination:** Das gilt für alle öffentlichen Projekte. Kandidaten mit wenig Verbreitung (Utils-Demos, B) sind evtl. weniger betroffen als die offiziellen Demo-Projekte.
6. **Mögliche Ergänzung:** Interne Wertschöpfer-Projekte (anonymisiert) mit Konrad klären. Sie wären frei von Data Contamination.

## 5. Entscheidung: nur Version 14.x (01.12.2026)

Für die Auswahl kommen nur Projekte infrage, die bereits auf Version 14.x vorliegen. Alle Kandidaten mit Version 13.x oder älter fallen weg.

**Begründung:**
- **Gleiche Struktur:** Ab Version 14 ist die Projektstruktur anders als in 13.x (u. a. `process/` statt `processes/`, `dialog/` statt `src_hd/`, `dataclass/` statt `dataclasses/`). Nur mit gleicher Struktur sind die Metriken zwischen den Projekten vergleichbar.
- **Blindbewertung:** Die KI erzeugt die Lösungen auf der 14er-Engine. Eine 13er-Referenz würde sich allein durch ihre Struktur von der KI-Variante unterscheiden. Die Entwickler könnten die Herkunft daran erkennen, und die Blindbewertung wäre nicht mehr blind.
- **Keine Migration:** Es gibt keinen eigenen Migrationseingriff in den Referenzcode, der das Original verändern würde.

**Verbleibende Kandidaten:**

| Kategorie | Kandidaten |
|---|---|
| A | K01–K15 (alle) |
| B | K25, K27, K31, K32–K36 |
| C | K37–K41 |
| D | K42–K44 |
| E | K45, K46, K47, K49 sowie DocuSign und DeepL (14.0.1) |

**Weggefallen:** K16–K24, K26, K28–K30, die übrigen 13.x-Connector-Demos und alle Projekte von Dritten (K55–K60).

## 6. Einschränkung: vollwertige, einsetzbare Prozesse (01.12.2026)

**Kriterium:** Ein durchgängiger Geschäftsprozess, der so eingesetzt werden könnte: Start, mehrere fachliche Schritte mit Rollen, echte Eingabedialoge und ein fachliches Ergebnis. Connectoren, Feature-Demos und Attrappen zählen nicht.

Geprüft wurden alle verbleibenden 14.x-Kandidaten, jeweils mit den Elementtypen und den Feldern der aufgerufenen Dialoge.

| ID | Prozess | Ergebnis | Begründung |
|---|---|---|---|
| K01 | Beschaffungsantrag | **erfüllt** | Antrag erfassen (Formular), Prüfung und Freigabe in parallelen Rollen, E-Mail an den Antragsteller |
| K02 | Mitarbeiter-Onboarding/-Austritt | **erfüllt** | Mitarbeiter anlegen (Formular), Folgeaufgaben für IT und Facility per Signal, Austritt bricht Aufgaben ab |
| K03 | Bestellung mit Benachrichtigung | **erfüllt** | Bestellung erfassen, bearbeiten, Zahlung, Lieferung, Rechnung; die späteren Schritte sind nur Bestätigungen |
| K08 | Bestellabwicklung mit Lager | **erfüllt** | Bestellung erfassen, Lagerbestand in der DB prüfen, nachproduzieren, versenden |
| K37 | Urlaubsantrag mit Nebenschritten | **erfüllt**, setzt Portal voraus | Antrag, Genehmigung, Zusammenfassung |
| K42 | Lieferanten-Onboarding mit KI-Agenten | **erfüllt**, setzt LLM-Key voraus | Anfrage, Registrierung, Dublettenprüfung, Klärung, Freigabe oder Ablehnung |
| K04 | Kreditantrag (CaseMap) | bedingt | Vollständiger Ablauf, aber Bonitätsprüfung und Vertragserstellung sind Attrappen (2–3 Elemente) |
| K11 | Genehmigung per REST | bedingt | Echter Freigabeschritt, wird aber nur per REST von außen angestoßen |
| K12 | Personenverwaltung REST/SOAP | bedingt | Kleine CRUD-Anwendung, kein Workflow |
| K09 | Reisebuchung | nein | Flug- und Autobuchung sind Skripte, die nur Logs schreiben (Demo für Fehlerbehandlung) |
| K05, K06, K07, K10, K13, K14 | Workflow-/DB-Features | nein | Technik-Demos ohne durchgängigen Fachfall bzw. ohne Eingabedialoge |
| K15 | Quick-Start | nein | Bleibt Pretest |
| K25, K27, K31–K36, K38–K41, K43, K44 | Utils, Muster, Portal-Beispiele | nein | Zeigen ein Feature, keinen Geschäftsprozess |
| K45–K47, K49 u. a. | Connector-Demos | nein | Connectoren ausgeschlossen |

**Ergebnis:**
- **4 Prozesse erfüllen das Kriterium ohne Zusatzvoraussetzung:** K01, K02, K03, K08.
- **2 weitere erfüllen es mit Zusatzvoraussetzung:** K37 (Portal) und K42 (LLM-Key).
- **3 sind Grenzfälle:** K04, K11, K12.

## 7. Auswahl (01.12.2026)

Gewählt werden die 6 Prozesse, die das Kriterium erfüllen, einschließlich der beiden mit Zusatzvoraussetzung.

| Neue ID | Kandidat | Prozess | Quelle (Release-Stand) | Voraussetzung |
|---|---|---|---|---|
| P01 | K01 | Beschaffungsantrag | `axonivy/demo-projects` Tag `v14.0.2`, workflow-demos | – |
| P02 | K02 | Mitarbeiter-Onboarding/-Austritt | `axonivy/demo-projects` Tag `v14.0.2`, workflow-demos | – |
| P03 | K03 | Bestellung mit Benachrichtigung | `axonivy/demo-projects` Tag `v14.0.2`, workflow-demos | – |
| P04 | K08 | Bestellabwicklung mit Lager | `axonivy/demo-projects` Tag `v14.0.2`, error-handling-demos | Datenbank (Postgres aus compose.yaml) |
| P05 | K37 | Urlaubsantrag mit Nebenschritten | `axonivy-market/portal` Tag `14.0.2`, Showcase/portal-developer-examples | Axon Ivy Portal 14.0.2 in der Engine |
| P06 | K42 | Lieferanten-Onboarding mit KI-Agenten | `axonivy-market/smart-workflow` Tag `v14.0.0`, demo/smart-workflow-supplier-demo | Smart Workflow + LLM-Key; Anthropic-Modul vorhanden, Claude wäre möglich |

**Pretest:** K15 Quick-Start-Tutorial (`v14.0.2`).

**Grenzfälle in Reserve:** K04, K11, K12.

**Risiken:**
- **P05:** Der Prozess hängt am Portal (Komponenten, Seitenlayout). Bei der Aufgabenbeschreibung muss klar sein, ob die KI das Portal nutzen soll; sonst sind die Varianten nicht vergleichbar.
- **P06 Größe:** Das Projekt ist deutlich größer als die anderen (ca. 100 Elemente, über 6.000 Java-Zeilen, 26 Dialoge). Eventuell nur einen Teilprozess nachbauen lassen.
- **P06 Kosten:** LLM-Kosten zur Laufzeit. Den Key über Wertschöpfer klären.
- **P06 Funktionstest:** Die Ergebnisse der KI-Agenten sind nicht deterministisch. Der Funktionstest muss das berücksichtigen.
- **Statistik:** 6 Projekte sind eine kleine Stichprobe. Das gehört in die Limitationen und lässt sich durch mehrere Bewerter pro Projekt abfedern.

## 8. Nächster Schritt

Gemeinsam auswählen: verbindliche Auswahlkriterien und Gewichtung festlegen, dann 5–8 Prüfobjekte und ein Pretest-Projekt aus den Kandidaten mit ++ und + bestimmen.
