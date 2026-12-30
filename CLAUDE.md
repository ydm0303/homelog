# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

家记 (HomeLog / "Jiaji") is a private, modular family-record web app — families collaboratively manage medications, todos, notes, and ID documents. Slogan: "家里的事，都记在这里". Backend is Spring Boot 2.7 + Java 8; frontend is Vue 3 + Vite + TypeScript.

This is a two-part monorepo (no root package manager or workspace tooling):

- `homelog-backend/` — Spring Boot 2.7.18, Java 8, Maven, MyBatis-Plus, MySQL 8, JWT auth, SpringDoc OpenAPI
- `homelog-frontend/` — Vue 3 (Composition API), Element Plus, Pinia, Vue Router, Axios

Reference docs (authoritative for setup and API surface): `README.md`, `DEVELOPMENT_GUIDE.md`, `docs/`.

Local development is on **Windows 11** (Git Bash / PowerShell). Commands below are shell-agnostic; the local CI script is PowerShell (`./scripts/ci.ps1`).

## Common commands

### Backend (`homelog-backend/`, run from that dir)

```bash
mvn spring-boot:run                                  # run (active profile = "local" by default)
mvn spring-boot:run -Dspring-boot.run.profiles=prod  # run another profile
mvn clean package -DskipTests                        # build executable jar
mvn test                                             # run tests (currently none — CI uses -DskipTests)
mvn test -Dtest=ClassName#methodName                 # run a single test
```

### Frontend (`homelog-frontend/`, run from that dir)

**Use pnpm only** — `pnpm-lock.yaml` is the single lockfile (`packageManager` is pinned in `package.json`, CI and Docker both use pnpm). Do not run `npm install` here; `package-lock.json` is gitignored, and `pnpm install --frozen-lockfile` is what CI verifies against.

```bash
pnpm install                  # or pnpm install --frozen-lockfile (CI-equivalent)
pnpm dev            # dev server at :5173, proxies /api → :8080
pnpm build          # production build (vite build only — does NOT type-check)
pnpm type-check     # vue-tsc --noEmit
pnpm lint           # eslint + style guard (node scripts/lint-styles.mjs)
pnpm lint:fix       # eslint --fix only
pnpm format         # prettier on src/**
pnpm test           # vitest run
npx vitest run src/path/to/file.spec.ts   # single test file (or: pnpm vitest run ...)
pnpm test:watch     # vitest watch
```

### Local CI self-check (PowerShell, repo root)

```bash
./scripts/ci.ps1                        # full check (backend package + frontend lint + build)
./scripts/ci.ps1 -Target frontend       # frontend only
./scripts/ci.ps1 -StrictLint -RunTests  # strict lint + backend tests
```

## Architecture

### Core data model: per-module tables (去 EAV 化)

The project has **no custom-module/custom-field feature** and no metadata-driven (EAV) store anymore. The 5 built-in modules are fixed and each has its own strongly-typed table (all columns common to modules live in `BaseRecord`):

| moduleKey | 名称 | 表 | 主要字段 |
|---|---|---|---|
| `drug` | 药品档案 | `homelog_drug` | drug_name, expire_date, location, usage_dosage, indications, contraindication, purchase_date, quantity, unit, min_stock, member_id |
| `todo` | 家庭待办 | `homelog_todo` | due_date, assignee_id, priority, repeat_rule, remark, checked |
| `note` | 生活记事相册 | `homelog_note` | content, images(JSON), shoot_date, location |
| `idoc` | 证件档案 | `homelog_idoc` | doc_type, doc_number(私密字段), holder_id, issue_date, expire_date, issue_authority, remark, images(JSON) |
| `sidejob` | 副业 | `homelog_sidejob` | category, status, start_date, income, cost, settle_cycle, client, owner_id, remark, images(JSON) |

Common columns: `id, space_id, title, creator_id, is_private, tags, remind_date, created_at, updated_at`. Images are stored as JSON arrays of relative `/uploads/{moduleKey}/{recordId}/...` paths. Adding a new feature = write normal code (entity/service/controller + frontend form/columns), not data rows.

- Database migrations: `homelog-backend/src/main/resources/db/migration/` (Flyway V1–V9; V8 created the 5 tables and migrated `homelog_record.data_json`, V9 dropped the EAV tables). The root `db/migration/` is a legacy copy — do not treat it as the source of truth.
- Backend abstraction: `BaseRecord` (entity base) → `Drug/Todo/Note/Idoc/Sidejob`; `BaseModuleService<E,V>` (list filters, privacy, permissions, paging) → 5 module services; `ModuleRegistry` / `ModuleServiceView` enumerate the 5 modules for cross-module aggregation (search, dashboard, reminders, member cleanup).
- Frontend: `src/config/modules.ts` hardcodes module definitions (list columns / form fields / options); forms are fixed components in `src/components/forms/*Form.vue`; `src/stores/module.ts` is a purely static registry (no HTTP).

### Multi-tenancy: the "Space" model

All data is scoped by `space_id`. `homelog_space` (family space) + `homelog_space_member` (role: `1=owner`, `2=admin`, `3=member`, `4=readonly`; see `Role.java`). The current space is resolved from the `X-Space-Id` header via `SpaceContextResolver` and `CurrentUserService` (multi-space supported); route current-user/space/role resolution through `CurrentUserService` rather than hardcoding `userId`/`spaceId`.

Privacy is record-level `is_private` flags (admin-only visibility), plus one field-level private column (`idoc.doc_number`, stripped from non-admin VOs), not encryption.

### Backend layering (`com.homelog`)

`controller` → `service` → `mapper` (MyBatis-Plus `BaseMapper`, no XML mappers). `entity`/`dto`/`vo` are separated; responses wrap in `PageResult`/`*VO`. Cross-cutting pieces:

- `security/` — JWT: `JwtAuthenticationFilter` → `JwtTokenProvider`, `CurrentUserService`, `UserDetailsServiceImpl`. Roles map to `ROLE_ADMIN`/`ROLE_EDIT` via `getCurrentRole()`.
- `config/` — `SecurityConfig` (permit-all paths, CORS), `GlobalExceptionHandler`, `OpenApiConfig`.
- `task/` — scheduled jobs (`RemindTask` email reminders, `DBTask`).
- `service/` — `BaseModuleService` + `DrugService`/`TodoService`/`NoteService`/`IdocService`/`SidejobService`, `ModuleRegistry`, `DashboardService`, `SearchService`, `ImportService`/`ExportService` (CSV/Excel), `FileStorageService`, `MailService`, `MessageService`.
- `controller/` — per-module CRUD controllers `DrugController`/`TodoController`/`NoteController`/`IdocController`/`SidejobController` (paths `/api/{moduleKey}/list|detail|tags|create|update|delete`), plus dashboard/search/import/export/message/space/auth/file/push controllers. There is no `MetaController`/`RecordController`.

### Frontend layering (`homelog-frontend/src/`)

- `api/index.ts` — single Axios instance; request interceptor injects `Authorization: Bearer`, response interceptor auto-refreshes the access token on 401 and normalizes error toasts. All API groups are exported here (`authApi`, `getModuleApi`/`drugApi`/`todoApi`/`noteApi`/`idocApi`/`sidejobApi`, `dashboardApi`, `searchApi`, `spaceApi`, `messageApi`, etc.).
- `config/modules.ts` — hardcoded per-module definitions (columns/fields/options); `stores/` — Pinia (`auth.ts` holds JWT + user + role, `module.ts` is a static module registry).
- `router/index.ts` — route guard restores auth on refresh (`initAuth`) and enforces `requiresAuth`/`requiresAdmin`.
- `views/` — pages (`Dashboard`, `ModuleList`, `RecordDetail`, `RecordEdit`, `Settings`, `MessageCenter`, `GlobalSearch`); `RecordEdit` dispatches to fixed forms under `components/forms/`.
- `layouts/` — `DefaultLayout` (authenticated shell) vs `AuthLayout` (login/register).
- Components auto-register via `unplugin-vue-components` + Element Plus resolver (`vite.config.ts`); `@` aliases to `src`.

## Configuration & environment

Spring profile files live in `homelog-backend/src/main/resources/`:

- `application.yml` — only sets `spring.profiles.active: local`.
- `application-local.yml` — full local config (committed). **Note:** it contains a hardcoded MySQL password (tracked in git); DB name is `homelog` (Flyway V1 creates `homelog`).
- `application-prod.yml` — full prod config, driven by env vars (`DB_URL`/`DB_USER`/`DB_PASS`, `JWT_SECRET`, `MAIL_USERNAME`/`MAIL_PASSWORD`, `OSS_*`).

`.gitignore` lists `application-local.yml`/`application-dev.yml`/`application-prod.yml` as ignored, but `application-local.yml` and `application-prod.yml` are already tracked in git (committed before the ignore rule). There is no committed `application-dev.yml`; the README's `--spring.profiles.active=dev` reference has no backing file — use `local` instead.

Dev-server endpoints: backend `:8080` (API context `/api`, actuator `/actuator` without the `/api` prefix, Swagger UI `/swagger-ui.html`); frontend `:5173` proxying `/api` → `:8080`.

## Tests & CI

- Frontend unit tests use Vitest + `@vue/test-utils` + jsdom, colocated in `src/**/__tests__/*.spec.ts` (`vite.config.ts`/`vitest.config.ts`).
- Backend has `spring-boot-starter-test` wired but no tests yet.
- GitHub Actions (`.github/workflows/`): `ci.yml` builds backend jar + frontend dist (with `-DskipTests`), `frontend-quality.yml` runs `type-check` + `vitest` + `lint`. Active branches: `main`, `develop`, `codex/**`.

## Team agent workflow

`.claude/agents/` defines 13 role subagents (PM, BA, UX, architect, DDD, API designer, DBA, backend/frontend/fullstack dev, reviewer, test, docs) with a documented collaboration flow (see `.claude/agents/README.md`). Deliverables land under `docs/{prd,ba,ux,arch,ddd,api,dba,review,test}`.
