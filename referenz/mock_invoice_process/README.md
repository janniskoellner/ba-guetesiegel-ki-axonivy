# mock_invoice_process

Demo des Rechnungseingangs in Axon Ivy 14.0: alle Dialoge des Prozesses lassen sich mit
vorbereiteten Rechnungen durchklicken. DocuWare, Stammdaten / ERP, Buchhaltung / ERP und das BZSt sind simuliert, das
Projekt braucht keine anderen Projekte und keine Verbindung nach außen.

## Starten

1. Projekt im Designer öffnen und die Engine starten.
2. Prozessstart **„Demo: Rechnungseingang starten"** (`DemoStart/start.ivp`) aufrufen.
3. Festlegen, ob das **Rollenkonzept** gelten soll (Haken „Rollenkonzept anwenden", vorbelegt):
   mit Haken gehen die Aufgaben an die Rollen und Bauleiter aus der Tabelle unten; ohne Haken
   gehen alle Aufgaben an die Rolle `Everybody`, sodass ein Benutzer den ganzen Ablauf allein
   durchklickt. Die Wahl gilt für alle Fälle, die mit diesem Start entstehen.
4. Rechnungen markieren und „Markierte starten" wählen, oder „Alle starten". Je Rechnung
   entsteht ein eigener Fall; eine Rechnung kann mehrfach gestartet werden.
5. Die Aufgaben aus der Aufgabenliste öffnen; mit Rollenkonzept vorher als der Benutzer
   anmelden, bei dem die nächste Aufgabe liegt.

## Benutzer

Passwort für alle: `test`. Die Zuordnung gilt mit Rollenkonzept; ohne darf jeder dieser Benutzer
jede Aufgabe bearbeiten.

| Benutzer | Rolle | Aufgaben |
|---|---|---|
| `verwaltung` | Verwaltung | Sachliche Prüfung, Übergabe an Stammdaten / ERP wiederholen |
| `bauleiter1`, `bauleiter2` | Bauleiter | Fachliche Prüfung (je nach Projekt der Rechnung) |
| `geschaeftsfuehrung` | Geschaeftsfuehrung | Prüfung Freistellung, 2. fachliche Prüfung |
| `buchhaltung` | Buchhaltung | Vorkontierung |

## Szenarien

Jede Rechnung hat ein festes Szenario. Der „erwartete Weg" gilt, wenn in den Dialogen jeweils
freigegeben wird; ablehnen, neu zuweisen oder direkt freigeben ist in jedem Fall möglich.

| Nr. | Rechnung | Besonderheit | Erwarteter Weg |
|---|---|---|---|
| 01 | Nachunternehmer, Stundenlohn, § 13b | alles in Ordnung | Fachliche Prüfung (bauleiter2) → 2. fachliche Prüfung → Vorkontierung |
| 02 | Nachunternehmer, Schlussrechnung | Freistellung abgelaufen, BZSt bestätigt das | Prüfung Freistellung → Fachliche Prüfung (bauleiter1) → 2. fachliche Prüfung → Vorkontierung |
| 03 | Nachunternehmer, Abschlagsrechnung | IBAN nicht in den Stammdaten; Freistellung laut Stammdaten abgelaufen, BZSt meldet Folgebescheinigung | Sachliche Prüfung → Prüfung Freistellung → Fachliche Prüfung (bauleiter2) → 2. fachliche Prüfung → Vorkontierung |
| 04 | Gerüstbau, Abschlagsrechnung mit Aufmaß | erste Übergabe an Stammdaten / ERP scheitert | Fachliche Prüfung (bauleiter1) → 2. fachliche Prüfung → „Übergabe an Stammdaten / ERP wiederholen" (verwaltung) → Vorkontierung |
| 05 | Material mit Skonto | alles in Ordnung | Fachliche Prüfung (bauleiter1) → Vorkontierung |
| 06 | Material, Sammelrechnung | Bestellwert überschritten; erste Übergabe an Buchhaltung / ERP scheitert | Sachliche Prüfung → Fachliche Prüfung (bauleiter1) → Vorkontierung → nach dem Fehler Vorkontierung erneut abschließen |
| 07 | Werkstatt, HU als durchlaufender Posten | kein Projekt, keine Bestellung, Anschrift weicht ab | Sachliche Prüfung: direkte Freigabe → Vorkontierung; oder Projekt und Bauleiter wählen → Fachliche Prüfung |
| 08 | Gerätemiete | Dublette (Rechnungsnummer schon erfasst) | Sachliche Prüfung: ablehnen |
| 09 | Mobilfunk, Sammelrechnung | kein Projekt, keine Bestellung, Lastschrift | Sachliche Prüfung: direkte Freigabe → Vorkontierung; oder Projekt und Bauleiter wählen → Fachliche Prüfung |
| 10 | Warengutschrift | an eine fremde Firma adressiert | Sachliche Prüfung: ablehnen |

In der sachlichen Prüfung steht das Panel „Zuordnung" mit Projekt und Bauleiter (Auswahl aus den
simulierten Stammdaten). „Weiter" verlangt einen Bauleiter; direkte Freigabe und Ablehnung nicht.
Rechnungen ohne Projekt (07, 09) lassen sich so auch einem Projekt und Bauleiter zuordnen und
gehen dann in die fachliche Prüfung. Dieses Panel gibt es nur in der Demo, nicht im echten
Rechnungseingang.

## Aufbau

- `process/mock_invoice_process/DemoStart.p.json` — Hilfsprozess: Startdialog, dann je Rechnung
  ein Fall.
- `process/mock_invoice_process/InvoiceProcessing.p.json` — Ablauf der Dialoge wie im echten
  Rechnungseingang; die Systemschritte sind Skripte.
- `src/mock_invoice_process/demo/DemoRechnungen.java` — die zehn Rechnungen und die Stammdaten.
- `src/mock_invoice_process/demo/DemoSysteme.java` — Antworten der simulierten Systeme
  (Bestellabgleich, BZSt, Stammdaten / ERP, Buchhaltung / ERP).
- `webContent/documents/` — die zehn Rechnungen als PDF (erfundene Firmen, Personen und Nummern).
- Texte der Szenarien: `cms/cms_de.yaml` und `cms_en.yaml` unter `/Demo`.

Build: `mvn clean verify`
