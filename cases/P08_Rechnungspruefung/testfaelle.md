# P08 Rechnungsprüfung Bau – Testfälle

Fachliche Black-Box-Testfälle. Sie werden **identisch** gegen `p08-reference` und `p08-generated` ausgeführt. Sie beschreiben nur sichtbares Verhalten, keine Datei-, Klassen- oder Prozessnamen.

| # | Ausgangslage | Schritte | Erwartetes Ergebnis | Referenz | KI |
|---|---|---|---|---|---|
| T1 | Prozess gestartet | Sachliche Prüfung ansehen | Rechnungsdaten, Prüfhinweise und Rechnungsdokument werden angezeigt | ✅ 02.12. | |
| T2 | Sachliche Prüfung offen | Ablehnen ohne Begründung | Hinweis, dass eine Begründung Pflicht ist; Rechnung bleibt offen | ✅ 02.12. | |
| T3 | Sachliche Prüfung offen | Mit Begründung ablehnen | Rechnung ist abgelehnt, es folgt kein weiterer Prüfschritt | ❌ 02.12. (weiter zu Schritt 2) | |
| T4 | Fachliche Prüfung offen | Menge einer Position ändern | Gesamtpreis wird neu berechnet, Position als geändert markiert | ✅ 02.12. | |
| T5 | wie T4 | Ohne Grund freigeben | Hinweis, dass für die geänderte Position ein Grund fehlt | ✅ 02.12. | |
| T6 | T4 mit Grund freigegeben | Zweite fachliche Prüfung öffnen | Ergebnis der ersten Prüfung zeigt die geänderte Position | ❌ 02.12. (feste Werte) | |
| T7 | Materialrechnung | Prüfung durchlaufen | Schritte für Subunternehmerrechnungen entfallen | ❌ 02.12. | |
| T8 | Schritt 1 abgeschlossen | Aufgabenliste der zuständigen Rolle öffnen | Der nächste Schritt erscheint als Aufgabe der zuständigen Rolle | ❌ 02.12. (keine Aufgaben) | |
| T9 | Vorkontierung offen | Vorkontierung abschließen | Abschluss wird bestätigt | ❌ 02.12. (Weiterleitung auf Login) | |

Testdaten: im Projekt hinterlegt (Mock), keine Anmeldung nötig.
