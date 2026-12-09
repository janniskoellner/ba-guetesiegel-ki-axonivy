# Axon Ivy 14 – Development Best Practices

Researched 2026-12-08 from the official 14.0 docs (entry: https://developer.axonivy.com/doc/14.0/en/; there is no `designer-guide` section in 14). Companion: [plattform-migration](plattform-migration.md).

**Projects & processes** (getting-productive/process-modeling/)
- Reuse functionality through project dependencies. When two dependencies provide the same artifact, the order of the direct references decides which one wins. Export stable artifacts as `.iar`.
- Use callable sub processes for reusable logic (own data class, so map the parameters in and out). Test them with `subProcess`.
- Wrapping elements into an embedded sub process can break older process versions (task switch, wait events).
- Web service processes must not contain user interaction.
- Treat calling a User Dialog like calling a callable process.

**Data** (getting-productive/data-modeling/)
- Use composition to split large data classes. Global data classes can be reused across dependent projects; dialog data classes are visible only in their own dialog.
- Pick storage by use case: CMS (multilingual static content), Variables (config), Business Data, Database/JPA. The DB schema is managed outside Ivy. Store per-user settings as IUser properties.

**UI**: Use User Dialogs (JSF/PrimeFaces) for workflow forms and static JSF pages for views that need no task data. Put static web files next to the dialog or in `webContent`.

**Error handling** (reference/process/error-handling.html)
- Separate technical errors from business errors and give each an error code. Refine codes with colons (`custom:error` = `custom:error:*`).
- Catch errors as narrowly as possible (Error Boundary Event on the activity). An empty code catches everything, so use it deliberately.
- Leave the happy path via an Error End event. From script use `BpmError.create("code").throwError()`.
- Add a project error process (its name starts with `Error`) as the catch-all.
- Errors in HTML dialogs are not propagated to the caller, so handle them in the dialog logic. To exit, use an Error End in the page's (not a component's) logic.

**Config & variables** (reference/configuration/variables.html)
- Edit variables with the Variables Editor. `variables.yaml` has exactly one top-level key, `Variables`.
- Variables named `*password*`/`*secret*` are treated as secrets; set the metadata explicitly where it matters.
- Prefer `ivy.var.my_namespace_myVariable` over `ivy.var.get("...")`, because it is validated.
- Override hosts and credentials of connector projects by importing their variables.

**REST clients** (reference/configuration/rest-clients.html)
- Check the Axon Ivy Market for a connector first. Generate clients for large APIs from OpenAPI 3.
- Mark sensitive properties as passwords (stored encrypted). Make values environment-specific with `${ivy.var.x}`.
- Raise `jersey.client.pool.maxConnections` (default 5) when the pool is saturated.
- This page still says "reference by UUID", but the 14 migration notes deprecate the UUID in favor of the name/YAML key. Follow the migration notes.

**Roles & security** (reference/configuration/roles-users.html, engine-guide/security/)
- Role names must be unique within a security context, or deployment fails.
- Keep the organizational role tree separate from the permission role tree and link them via Member Roles.
- Test users and the Developer user exist only in the Designer.
- Engine: run behind a WAF/reverse proxy with no direct engine port, use HTTPS only, give system and DB users minimal rights, automate the setup, back up daily.

**Application lifecycle**: Organize applications around features with their own release cycle. Versions allow breaking changes without affecting running cases.

**CMS**: Use it for multilingual texts and files. Write runtime content to the application CMS (highest priority). Override base-project content by defining the same path in the dependent project.

**Testing & CI** (getting-productive/ci-testing/)
- Build on CI with `mvn clean verify` (project-build-plugin). Each pom sets its own `groupId` and qualified `version` (`5.0.0-SNAPSHOT`, not `5-SNAPSHOT`). Keep `<packaging>iar</packaging>`.
- Put tests in separate projects (e.g. `crm`, `crmTests`, `crmIntegrationTests`).
- Process tests (`@IvyProcessTest`): mock dialogs, mock whole elements or only their UI/call part.
- Unit tests: use `@IvyTest`. `AppFixture` changes reset automatically.
- Web tests (`@IvyWebTest`, headless in CI) cover the happy path. `WebAppFixture` changes do NOT reset automatically.
- Build production and test projects as one Maven multi-module build at the workspace root.
