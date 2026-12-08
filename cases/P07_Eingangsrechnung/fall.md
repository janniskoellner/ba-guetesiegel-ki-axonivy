# P07 Eingangsrechnungsverarbeitung – Steckbrief

| | |
|---|---|
| Herkunft | Interner Proof of Concept der Wertschöpfer IT GmbH für einen Kunden (Maschinenbau, Vertrieb/Service EMEA); in der Arbeit anonymisiert als „Kunde A“ |
| Quelle | Projektarchiv `ivy-poc-kitamura-main.zip` (Stand 02.12.2026), SHA-256 `4d3de41d89a8cf260267ef87139e982e03700ebddf28e6bc2ef2284d7cbbba5d` |
| Entwickelt von | Entwicklern der Wertschöpfer IT GmbH, manuell (nicht KI-generiert; Auskunft J. Köllner, 02.12.2026), nicht vom Verfasser |
| Öffentlich | Nein → keine Data Contamination möglich |
| Axon Ivy | 14.0.0 (Projektformat `140023`; zuvor nach Konvertierung `140200` für 14.0.2, siehe Änderung 7) |
| Referenzprojekt im Repo | `reference/kitamura` (nur das Fachprojekt; die mitgelieferte Kopie des Axon Ivy Portal ist nicht übernommen) |
| KI-Variante im Repo | `generated/p07-eingangsrechnung` (wird beim Vibecoding angelegt) |
| Engine-Applikationen | `p07-reference` und `p07-generated` (Deploy: `scripts/deploy.sh P07 reference` bzw. `generated`) |
| Änderungen am Original | siehe Abschnitt „Änderungen gegenüber dem Archiv“ |

## Änderungen gegenüber dem Archiv

Das Archiv ließ sich auf der Engine 14.0.2 nicht deployen (Projektformat `140019`, Engine verlangt mindestens `140022`) und hatte Java-Kompilierfehler. Damit die Referenz lauffähig ist, wurde sie am 02.12.2026 angepasst. Alle Änderungen sind einzeln nachvollziehbar (Vergleich mit dem Archiv, SHA-256 oben):

| # | Änderung | Urheber | Prüfobjekt betroffen |
|---|---|---|---|
| 1 | Automatische Projektkonvertierung durch die Axon-Ivy-Extension in VS Code („Convert Project“): Projektformat `140019 → 140200`, Schema-Verweise `14.0-dev → 14.0`, PrimeFaces-Namespaces in allen Dialogen (`http://primefaces.org/ui → primefaces`), Parent im pom `14.0.0-SNAPSHOT → 14.0.2` | Werkzeug (durch den Verfasser ausgelöst) | ja, rein technisch |
| 2 | `src/kitamura/idp/InvoiceExtractionMapper.java`: Behebung eines Kompilierfehlers. Datumswerte aus der Extraktion (Text, ISO-Format) werden über die neue Methode `toDate()` in `java.util.Date` umgewandelt, wie es die Datenklasse `IncomingInvoice` verlangt; nicht lesbare Werte bleiben leer. | Verfasser, manuell | **ja** (Datenübernahme aus der Extraktion) |
| 3 | `src/kitamura/dealer/DashboardCharts.java` und der zugehörige Dialog: Diagramme von den entfallenen PrimeFaces-Chart-Modellen auf Chart.js-JSON umgestellt (PrimeFaces 15) | Verfasser, manuell | nein (Händler-Dashboard) |
| 4 | `config/variables.yaml`: drei Geheimnisse (DocuWare-Passwort, IDP-API-Key, Mailbox-Passwort) durch `''` ersetzt | Verfasser | nein (Konfiguration) |
| 5 | `dialog/kitamura/UploadIncomingInvoiceDialog/UploadIncomingInvoiceDialog.xhtml`: Attribut `sizeLimit="10485760"` → `sizeLimit="#{10485760}"`. PrimeFaces 15 lehnt den festen Wert ab („Component property sizeLimit is not writable“), der Upload-Dialog öffnete nicht. Wert unverändert (10 MB). | Verfasser (mit Claude) | ja, rein technisch |
| 6 | `dialog/kitamura/InitialInvoiceReview/InitialInvoiceReview.xhtml`: `p:selectOneRadio` (Abbruchgrund) `layout="grid"` → `layout="responsive"`. PrimeFaces 15 kennt `grid` nicht mehr; das Rendern brach ab und jede Aktion in der Prüfmaske endete mit „View expired“. | Verfasser (mit Claude) | ja, rein technisch |
| 7 | Rückstufung auf die Engine 14.0.0 des Dev Containers (08.12.2026): `.ivyproject` `version=140200 → 140023`, `pom.xml` Parent `ivy-project-parent` `14.0.2 → 14.0.0`. Sonst keine Dateien geändert; Schema-Verweise (`14.0`) und PrimeFaces-Namespaces entsprechen bereits den 14.0.0-Projekten (z. B. workflow-demos 14.0.0). Build gegen Engine 14.0.0: BUILD SUCCESS, 0 Fehler, 37 Warnungen. | Claude (auf Anweisung des Verfassers) | ja, rein technisch |

**Bewertung für die Studie:** Änderungen 5 und 6 passen nur Attributwerte an PrimeFaces 15 an. Änderung 2 ist ein kleiner Eingriff (3 Zeilen + Hilfsmethode), der nur die Lauffähigkeit herstellt und die fachliche Logik nicht ändert. Bei der Messung von P07 wird er als Limitation genannt. Messwerte der Referenz beziehen sich auf den angepassten Stand. Die Kompilierfehler des Archivs sind ebenfalls festgehalten (68 Meldungen, Log vom 02.12.2026).

## Funktionstest (02.12.2026, mit Attrappen)

Durchlauf in `p07-reference` mit Testnutzer `backoffice`, externe Dienste über `mocks/` (siehe `app.yaml` in diesem Ordner), Testdokument `mocks/testdokumente/rechnung-gross.pdf`:

| Schritt | Ergebnis |
|---|---|
| Upload-Dialog, Ablage in DocuWare, Vorschau | funktioniert |
| Extraktion (natif.ai: Auftrag 202, Ergebnis per Polling) | funktioniert, Daten werden in die Prüfmaske übernommen |
| Fachliche Prüfung „Review invoice“ (Prüfhinweise, Freigabe) | funktioniert |
| Technische Freigabe „Technical approval“ | **bricht ab:** UserTask ohne Dialog („There is no Dialog configured“); `technicalApprovalDecision` wird nie gesetzt, das folgende Gateway endet mit „In the alternative all conditions evaluate to false“ |
| Freigabe Geschäftsführung, Ablage am Ende | nicht erreichbar |

**Befunde am Original (nicht behoben, Teil der Bewertung):**

1. Die UserTasks „Technical approval“ und „Management approval“ haben keinen Dialog und keine Aufgabenbezeichnung; der Prozess ist nach der fachlichen Freigabe unvollständig (PoC-Stand).
2. Gateway `sumLimit`: Die Bedingung `grossAmount >= 1000 → no approval required` steht vor `grossAmount > 1000 → approval required`. Da die erste zutreffende Bedingung gewinnt, wird die Freigabe durch die Geschäftsführung nie verlangt. Die Variable `Accounting.InvoiceManagementApprovalLimit` wird nicht genutzt.
3. Der Empfängerabgleich prüft nur, ob der Name „kitamura“ enthält (`InvoiceValidator`, als PoC gekennzeichnet).

## Bereinigung der Referenz (02.12.2026)

Auf Entscheidung des Verfassers wurden aus `reference/kitamura/process/` alle Prozesse gelöscht, die nicht zum Prüfobjekt eines Falls gehören. Sie waren Beispielprozesse des Herstellers und hätten im Portal neben den Prüfprozessen gestanden. Gelöscht wurden nur Prozesse außerhalb des Prüfobjekts (Händlerportal, automatischer Mail-Eingang). Die zugehörigen Dialoge und Java-Klassen bleiben unverändert im Projekt.

- **Gelöscht:** `kitamura/MailPoller`, `kitamura/dealer/DashboardProcess`, `kitamura/dealer/OrderProcess`, `kitamura/dealer/PriceListProcess`, `kitamura/dealer/ServiceTicketOverviewInternalProcess`, `kitamura/dealer/ServiceTicketOverviewProcess`, `kitamura/dealer/ServiceTicketProcess`
- **Nicht verändert:** die Prozesse des Prüfobjekts, alle Dialoge, Datenklassen und Java-Klassen
- **Wiederherstellbar:** Originalstand im Git-Commit `478ef70`
- **Folge für die Messung:** keine für das Prüfobjekt; projektweite Kennzahlen (z. B. Anzahl Prozesse) beziehen sich auf den bereinigten Stand

## Abgrenzung des Prüfobjekts

**Eingegrenzt am 02.12.2026:** Der PoC ist nur bis zur fachlichen Prüfung lauffähig (siehe Funktionstest). Bewertet und gemessen wird deshalb nur der Teil von der Rechnungserfassung bis zur fachlichen Freigabe. Dieser Teil ist in sich abgeschlossen und funktioniert.

- **Ablauf:** Rechnung hochladen und in DocuWare ablegen → Daten extrahieren (IDP) → fachliche Prüfung mit automatischen Prüfhinweisen → Entscheidung (freigeben, zurück an Absender, stornieren mit Grund)
- **Prozesse:** in `process/kitamura/IncomingInvoiceProcess.p.json` der Pfad vom Start „manual“ bis einschließlich des Gateways nach der fachlichen Freigabe, dazu der Teilprozess `IncomingInvoiceExtract.p.json`
- **Dialoge:** `dialog/kitamura/UploadIncomingInvoiceDialog`, `dialog/kitamura/InitialInvoiceReview`
- **Java:** `src/kitamura/idp`, `src/kitamura/docuware`, `src/kitamura/review`
- **Nicht Teil:**
  - technische Freigabe, Freigabe durch die Geschäftsführung (Gateway `sumLimit`) und alles danach, weil diese Schritte im PoC unvollständig sind; die Befunde dazu sind oben festgehalten
  - Händlerportal (`process/kitamura/dealer/*`, `dialog/kitamura/dealer`)
  - automatischer Mail-Eingang (Start „auto“, `MailPoller`, `src/kitamura/mail`)
- **Folge für die KI-Variante:** Die Aufgabenbeschreibung umfasst nur denselben Ausschnitt, damit beide Varianten denselben Funktionsumfang haben.
- **Folge für die Arbeit:** als Limitation nennen. P07 ist der einzige Fall, bei dem nur ein Teilprozess bewertet wird.

## Voraussetzungen

- **Externe Dienste:** IDP-Dienst natif.ai für die Extraktion und DocuWare für die Ablage. Beide brauchen Zugangsdaten, die als Variablen in der Engine gesetzt werden. Für Tests werden beide über die Attrappen in `mocks/` ersetzt (Testkonfiguration `cases/P07_Eingangsrechnung/app.yaml`). Ohne Zugangsdaten oder Attrappen laufen Extraktion und Ablage auf einen Fehler. Getestet am 02.12.2026: Das Dokument wird schon beim Hochladen in DocuWare abgelegt. Ohne `DocuWare.Password` endet der Prozess deshalb im ersten Schritt mit „The document could not be stored in DocuWare“ (Log: `missingVariables=DocuWare.Password`).
- **Gleiche Bedingungen:** Für vergleichbare Tests müssen beide Varianten dieselben Dienste oder dieselben Attrappen verwenden.
- **Rollen und Testnutzer:** aus `config/roles.yaml` und `config/users.yaml`.
