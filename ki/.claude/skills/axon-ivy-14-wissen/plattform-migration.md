# Axon Ivy 14 – Plattform & Migration

Researched 2026-12-08 from developer.axonivy.com (14.0 docs). Companion: [best-practices](best-practices.md).

**Release**: Ivy 14.0 LTS released 2026-09-25; updates 14.0.1 (2026-10-23), 14.0.2 (2026-11-27, security fixes → install it), 14.0.3 upcoming.

**Stack**: Java 25 (Temurin recommended), Jakarta EE 11, Tomcat 11, MyFaces + PrimeFaces 15, Hibernate 7 / Jakarta Persistence 3.2, Jackson 3, Apache HttpClient 5, Jersey 4, CXF 4.2.

**Tooling**: Eclipse Designer is removed → VS Code extension `axonivy.vscode-designer-14` (PRO Designer). Smart Core integrates with Copilot/Claude Code. Unified Validation (incl. pom.xml) can run in CI.

**Code migration rules**
- `javax.*` → `jakarta.*`. No `@ManagedBean`: use CDI `@Named` + scope; session/view-scoped beans must be `Serializable`.
- `@FacesConverter`/`@FacesValidator` need `managed = true` + scope (manual fix).
- Jackson imports: `com.fasterxml.jackson` → `tools.jackson` (except `com.fasterxml.jackson.annotation`).
- REST/SOAP clients: migrate to HttpClient 5 connectors; HttpClient 4 REST connector removed; NTLM deprecated.
- REST client UUID / WS GUID replaced by YAML key; `ivy.rest.client(UUID)` deprecated → use `ivy.rest.client("name")`.
- Folders renamed: `processes`→`process`, `dataclasses`→`dataclass`, `src_hd`→`dialog`; generated code in `target`. `.classpath` gone: local JARs → Maven system-scoped deps.
- `IBpmnElementExtension` removed → Program Elements.
- Roles on sessions removed → assign roles directly to users.
- Case scope overriding removed → Strict Overriding. Serenity themes removed → `freya-ivy`.
- Tasks: multiple responsibles → `ITask.responsibles()`, `ITask.expiry()` replace the activator APIs.
- Mail: prefer the E-Mail activity or the new Mail Public API over Jakarta Mail.
- Avoid deprecated public APIs (list: https://developer.axonivy.com/doc/14.0/public-api/deprecated-list.html).
- Tools: Project Conversion (projects) and Migration Wizard (engine). Manual-steps log: https://github.com/axonivy-market/market-up2date-keeper/blob/master/doc/MIGRATE14.md

**Engine / deployment**
- Application Versions replace per-project Process Model Versions; deploy with security context + app name + app version (or `new`/`released`). The pom version has no runtime effect.
- Upgrade only from Engine ≥ 10.0; only RELEASED PMVs are migrated; new license is required.
- Always put a schema header in `ivy.yaml`/`app.yaml` (without one there is no auto-migration). HTTP header filters belong in `ivy.yaml`, not `web.xml`.
- Logger names: `runtime.<secCtx>.<category>.<app>.<project>` → update custom log4j2.xml.
- Since 14.0.3 IvyContentServlet macro expansion is off by default.
- Review deployment scripts and CI/CD when moving to 14.

Sources: https://developer.axonivy.com/news/14.0 · https://developer.axonivy.com/doc/14.0/en/technical-info/release-notes/ · https://developer.axonivy.com/doc/14.0/en/technical-info/migration/migration-notes-120-140.html · .../migration-notes-132-140.html
