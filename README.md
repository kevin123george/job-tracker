# Job Tracker

A self-hosted job application tracker: log companies/roles you're applying to, track their status
through the pipeline (saved → applied → phone screen → interview → offer/rejected), and use a
**local AI model** to extract the key skills and a plain-language summary from a pasted job
description — nothing about the postings you're tracking is sent anywhere but your own machine.

## Stack

- **Backend**: Micronaut 5 (Java 25) + Micronaut Data JDBC against Postgres, Flyway migrations,
  JWT auth (multi-user, each user only ever sees their own applications)
- **AI**: [Ollama](https://ollama.com) running locally (`llama3.2:3b`) — the JDK's own `HttpClient`
  calls `http://localhost:11434`, no cloud API, no API key
- **Frontend**: a single static HTML/JS page (`src/main/resources/public/index.html`) — no build step

## Getting started

```bash
docker compose up -d                     # Postgres on localhost:5434
export JAVA_HOME=/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home
./gradlew run                             # http://localhost:8080, runs Flyway automatically
./gradlew test                            # runs against the same real Postgres
```

Requires [Ollama](https://ollama.com) running locally with `llama3.2:3b` pulled
(`ollama pull llama3.2:3b`) for the "Analyze with AI" feature — everything else works without it.

Then open **http://localhost:8080** — register an account, add an application, paste a job
description in, and hit "Analyze with AI" once it's saved.

## What's here

- `applications/` — `JobApplication` (Micronaut Data entity), `JobApplicationRepository`,
  `JobApplicationController` (CRUD, scoped per authenticated user), `JobDescriptionAnalyzer`
  (the Ollama integration)
- `users/` — registration, JWT login (`POST /login` is built into `micronaut-security-jwt` once an
  `AuthenticationProvider` bean exists — see `UserPasswordAuthenticationProvider`), and a hand-rolled
  PBKDF2 `PasswordHasher` since this Micronaut version doesn't ship a `PasswordEncoder` bean
- `db/migration/` — Flyway SQL: `users` + `job_applications` (FK, cascade delete)
- `src/main/resources/public/` — `index.html` (the app) and `dashboard.html` (health/metrics,
  same pattern as the sibling `micronaut-basics` learning project)
- Tests hit a real embedded server against the real Postgres container — including one that proves
  two different users never see each other's applications, and one that proves you can't fetch
  another user's application by guessing its id (404, not 403 — doesn't even confirm it exists)

## A real bug this surfaced (worth knowing if you extend this)

Micronaut Data treats non-primitive record fields as **NOT NULL by default**. `JobApplication` has
several genuinely-nullable columns (`jobDescription`, `jobUrl`, `notes`, `aiSummary`, `aiKeySkills`,
`appliedDate`) — missing `@Nullable` on any of them makes every read of a row where that column is
actually `NULL` throw `Internal Server Error: Null value read for non-null constructor argument`.
If you add a new nullable field, mark it `@Nullable` (`io.micronaut.core.annotation.Nullable`) on
both the entity **and** any request DTO that can omit it.

## Before this touches anything beyond your laptop

- Set `JWT_GENERATOR_SIGNATURE_SECRET` to a real random value via env var — `application.yml` falls
  back to a hardcoded placeholder, safe only because nothing outside your machine depends on it.
- The management endpoints (`/health`, `/info`, `/metrics`, `/loggers`) are open (`sensitive: false`)
  — fine on `localhost`, not fine on the internet.
- The Postgres password in `docker-compose.yml` is a local-dev default.

## Things to try next

- An `Interview` sub-entity for tracking multiple rounds per application, with dates/notes per round.
- A "Draft a cover letter opening" AI action alongside "Analyze" — same `JobDescriptionAnalyzer`
  pattern, different prompt.
- Reminders/follow-up dates (e.g. "check back in 2 weeks if no response").

---

## Micronaut 5.1.0 Documentation

- [User Guide](https://docs.micronaut.io/5.1.0/guide/index.html)
- [API Reference](https://docs.micronaut.io/5.1.0/api/index.html)
- [Configuration Reference](https://docs.micronaut.io/5.1.0/guide/configurationreference.html)
- [Micronaut Guides](https://guides.micronaut.io/index.html)
---

- [Micronaut Gradle Plugin documentation](https://micronaut-projects.github.io/micronaut-gradle-plugin/latest/)
- [GraalVM Gradle Plugin documentation](https://graalvm.github.io/native-build-tools/latest/gradle-plugin.html)
- [Shadow Gradle Plugin](https://gradleup.com/shadow/)
## Feature micronaut-aot documentation


- [Micronaut AOT documentation](https://micronaut-projects.github.io/micronaut-aot/latest/guide/)


## Feature serialization-jackson documentation


- [Micronaut Serialization Jackson Core documentation](https://micronaut-projects.github.io/micronaut-serialization/latest/guide/)


