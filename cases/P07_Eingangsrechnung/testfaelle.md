# P07 Eingangsrechnungsverarbeitung – Testfälle

Fachliche Black-Box-Testfälle. Sie werden **identisch** gegen `p07-reference` und `p07-generated` ausgeführt. Sie beschreiben nur sichtbares Verhalten, keine Datei-, Klassen- oder Prozessnamen.

| # | Ausgangslage | Schritte | Erwartetes Ergebnis | Referenz | KI |
|---|---|---|---|---|---|
| T1 | Angemeldet als Back Office | Prozess „Eingangsrechnung erfassen“ starten, `mocks/testdokumente/rechnung-standard.pdf` hochladen | Vorschau des Dokuments erscheint, Weiter ist möglich | ✅ 02.12. | |
| T2 | wie T1 | Eine Datei mit nicht erlaubtem Typ (z. B. `.txt`) hochladen | Hinweis auf ungültigen Dateityp, kein Upload | | |
| T3 | T1 abgeschlossen | Weiter, danach Aufgabenliste öffnen | Prüfaufgabe ist angelegt; Rechnungsnummer, Lieferant und Bruttobetrag entsprechen dem Dokument | ✅ 02.12. | |
| T4 | Prüfaufgabe geöffnet, keine Abteilung eingetragen | Prüfhinweise ansehen | Hinweis, dass keine empfangende Abteilung angegeben ist | ✅ 02.12. | |
| T5 | Prüfaufgabe geöffnet | Abteilung eintragen, Rechnung freigeben | Prüfaufgabe ist erledigt, der Fall läuft zum nächsten Schritt weiter | ✅ 02.12. | |
| T6 | Prüfaufgabe geöffnet | Stornieren, Grund wählen, bestätigen | Prüfaufgabe ist erledigt, Rechnung ist storniert | | |
| T7 | Prüfaufgabe geöffnet | Zurück an Absender | Prüfaufgabe ist erledigt, Rechnung geht an den Absender zurück | | |

Testdaten: Attrappen in `mocks/` (`docker compose up -d`), Testnutzer aus der Projektkonfiguration. Der Bereich nach der fachlichen Freigabe ist nicht Teil des Prüfobjekts (siehe `fall.md`).
