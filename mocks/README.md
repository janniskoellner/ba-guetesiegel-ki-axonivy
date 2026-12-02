# Attrappen externer Dienste

`server.py` ersetzt in Tests die externen Dienste, die Prüffälle aufrufen. So laufen Referenz und KI-Variante unter gleichen, reproduzierbaren Bedingungen, ohne Zugangsdaten und ohne Kosten. Startet mit `docker compose up -d` (Service `mocks`), erreichbar unter `http://localhost:8090` für Engine und Browser.

| Dienst | Pfade | Verhalten |
|---|---|---|
| DocuWare | `/DocuWare/Platform/...`, `/identity/...` | Anmeldung (OAuth-Discovery, Token), Ablage im Speicher, Viewer liefert die abgelegte Datei |
| natif.ai | `/idp/processing/...` | Auftrag → 202 mit Processing-Id, Ergebnis → 200 mit Extraktion aus `fixtures/idp/` |

- **Testdaten:** Die Extraktion richtet sich nach dem Dokument: Kommt der Name einer Fixture (`rechnung-standard`, `rechnung-gross`) im Dateinamen oder Inhalt vor, wird sie geliefert, sonst `rechnung-standard`. Passende Test-PDFs liegen in `testdokumente/`. Alle Daten sind erfunden.
- **Umleitung je Fall:** `cases/Pxx_*/app.yaml` setzt die Variablen der Applikation auf die Attrappen; `scripts/deploy.sh` packt sie in beide Varianten.
- **Protokoll:** `docker compose logs mocks` zeigt jeden Aufruf.
- **Grenzen:** Kein Speicher über Neustarts, keine Prüfung von Zugangsdaten, keine echte Texterkennung.
