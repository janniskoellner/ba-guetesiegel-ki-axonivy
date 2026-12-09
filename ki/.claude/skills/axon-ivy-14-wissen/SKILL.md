---
name: axon-ivy-14-wissen
description: Überblickswissen zu Axon Ivy 14.0 aus der offiziellen Dokumentation – Best Practices (Projekte, Prozesse, Daten, UI, Fehlerbehandlung, Variablen, REST, Rollen, CMS, Tests/CI) sowie Plattform-Stack und Migrationsregeln auf 14 (Jakarta, Jackson 3, HttpClient 5, Ordnernamen, Application Versions). Nutzen beim Erstellen, Prüfen oder Migrieren von Axon-Ivy-14-Projekten und wenn unklar ist, ob eine API oder ein Muster in 14 noch gilt.
---

# Axon Ivy 14 – Wissen

Recherchiert am 08.12.2026 aus developer.axonivy.com (Doku 14.0). Ergänzt die spezialisierten `axon-ivy-*`-Skills um einen Gesamtüberblick und die 14-spezifischen Änderungen.

## Wann welche Datei lesen

- **[best-practices.md](best-practices.md)** – beim Entwerfen oder Prüfen eines Projekts: Projektabhängigkeiten, Callable Sub Processes, Datenklassen und Speicherort, User Dialogs, Fehlerbehandlung, Variablen, REST-Clients, Rollen, CMS, Tests und CI.
- **[plattform-migration.md](plattform-migration.md)** – bei Java-Code, Abhängigkeiten und Konfiguration: Stack (Java 25, Jakarta EE 11, PrimeFaces 15, Jackson 3, HttpClient 5), Migrationsregeln von älteren Versionen, Engine und Deployment.

## Wichtigste Regeln in Kürze

- `jakarta.*` statt `javax.*`; CDI `@Named` + Scope statt `@ManagedBean`.
- Jackson-Imports `tools.jackson` (Ausnahme: `com.fasterxml.jackson.annotation`).
- REST-Clients über den YAML-Namen ansprechen: `ivy.rest.client("name")`, nicht per UUID.
- Ordner heißen `process`, `dataclass`, `dialog`; generierter Code liegt in `target`.
- Variablen typisiert nutzen: `ivy.var.namespace_variable` statt `ivy.var.get("...")`.
- Fehler gezielt per Error Boundary Event fangen; fachliche und technische Fehler mit eigenen Codes trennen.
- Veraltete Public APIs meiden (Liste in plattform-migration.md).
