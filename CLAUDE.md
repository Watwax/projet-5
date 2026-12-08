# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

MDD — an OpenClassrooms full-stack project: a developer social network where users follow topics and read/write posts and comments. The repo holds two independent apps:

- `back/` — Spring Boot 4.2 REST API (Java 21, Maven wrapper 3.9, Spring Data JPA / Hibernate 7, Spring Security, MySQL 8), package `com.openclassrooms.mddapi`
- `front/` — Angular 22 client (standalone, zoneless, TypeScript 6), unit tests with Jest, E2E with Cypress

Status: environment set up (dependencies, configuration, model layer, Swagger, test tooling). Done: **registration + login** end to end (step 3: `POST /api/auth/register`, `POST /api/auth/login`, JWT filter, Angular auth service/interceptor/guards, home/register/login pages styled from the mockup screenshot, desktop + mobile). Done: **step 5** — every MVP feature end to end, with functional (minimal) styling only: topics + subscribe/unsubscribe, feed with sort, post creation, post detail + comments, profile view/edit, shared logged-in header (`shared/components/main-layout`, logout there). Logged-in landing page is `/feed` (`LOGGED_IN_HOME`). Done: **step 6** — every screen styled from the mockups (desktop + mobile, burger menu + drawer on mobile), basic accessibility (skip link, visible focus, ARIA labels on icon buttons, `aria-current`, per-route `title`, errors linked with `aria-describedby`), security checked (headers + no-CORS integration tests). Done: **step 7** — full test campaign (results in `docs/RAPPORT_TESTS.md`), technical review (`docs/REVUE_TECHNIQUE.md`, remaining items = post-MVP recommendations), technical doc (`docs/DOCUMENTATION_TECHNIQUE.md`), user FAQ (`docs/FAQ.md`), README with every endpoint, 70 % coverage enforced by `jacoco:check` and Jest `coverageThreshold`. Keep these docs in sync when code changes. Done: **step 8** — finalisation: JavaDoc clean under `javadoc -Xdoclint:all` (only Lombok default-constructor warnings left), JSDoc on components' template handlers, `back/.editorconfig` (tabs for Java/XML). Remaining for the user: commit, merge `etape8` → `develop` → `main`, tag `v1.0.0` and create `release/1.0.0`.

## Working mode: step-by-step

- If a step contradicts a convention here (naming, library, structure…), follow the step, point out the conflict, and offer to update this file.
- If a step's instructions are ambiguous, ask before coding.
- At the end, say which parts of the step are done and what the user still has to do themselves (e.g. a deliverable or a manual check).

## Commands

### Backend (run from `back/`)

```bash
./mvnw spring-boot:run                                   # start the API (always use this) → http://localhost:9000
./mvnw verify                                            # build + all tests + JaCoCo report (target/site/jacoco/index.html)
./mvnw test                                              # all tests
./mvnw test -Dtest=MddApiApplicationTests                # single test class
./mvnw test -Dtest=MddApiApplicationTests#contextLoads   # single test method
```

Running the API needs **Docker** (decided: MySQL 8.4 in a container, `back/compose.yaml`, published on host port **3307** to avoid clashing with a local MySQL on 3306). The `spring-boot-docker-compose` module (runtime, optional) starts the container on `spring-boot:run`, waits for its healthcheck, provides the JDBC connection details (so `DB_URL` is only a fallback), and stops it when the API stops; `docker compose up -d` / `down -v` from `back/` manage it by hand. Docker Compose reads `back/.env` too: `DB_USERNAME` (must not be `root`) and `DB_PASSWORD` create the MySQL user. A `back/.env` file is required (git-ignored; template `back/.env.example`) providing `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_MS`. It is loaded by `spring.config.import=optional:file:.env[.properties]`, relative to the working directory, so start the API from `back/`.

Tests do **not** need Docker, MySQL nor `.env` (Docker Compose support is skipped in tests): `src/test/resources/application.properties` replaces the main config with H2 in MySQL mode and a test JWT key.

Swagger UI: `http://localhost:9000/api/swagger` (OpenAPI JSON: `/api/openapi`).

### Frontend (run from `front/`)

Requires Node ≥ 24.15 (or ≥ 22.22.3) — Angular 22 refuses older versions. The system default `node` is v12; use `export PATH="$HOME/.nvm/versions/node/v24.22.3/bin:$PATH"` (or `nvm use 24`) before any npm/ng command. npm 11 blocks install scripts, so after a fresh `npm install` run `npx cypress install` once.

```bash
npm install
npm run start                     # dev server (always use this) → http://localhost:4200, proxies /api → :9000
npm run build                     # output in dist/
npm test                          # Jest unit tests
npx jest src/app/topic            # specs of a single folder/file
npm run test:coverage             # Jest + coverage (coverage/jest/index.html)
npm run e2e                       # Cypress headless (needs API + dev server running)
npm run cypress:open              # Cypress UI
```

No linter is configured.

## Architecture

### Backend layering

`controller` → `service` (interface `IXxxService` + implementation `XxxService`) → `repository` (Spring Data `JpaRepository`) → `model` (JPA entities).

- Controllers depend on the service **interface**, injected via constructor (no field `@Autowired`).
- Service implementations must be annotated `@Service` to be injected. Services: `AuthService`, `TopicService` (topics + idempotent subscriptions), `PostService` (feed, create, detail), `CommentService`, `UserService` (profile). Controllers: `AuthController`, `TopicController`, `PostController`, `CommentController` (`/api/posts/{postId}/comments`), `UserController` (`/api/users/me`).
- Repositories load relations with `@EntityGraph` (no N+1): `PostRepository.findByTopicIdIn(ids, Sort)` / `findWithTopicAndAuthorById`, `CommentRepository.findByPostIdOrderByCreatedAtAscIdAsc`, `UserRepository.findWithSubscriptionsById`.
- Model (done, Lombok `@Getter/@Setter/@NoArgsConstructor`): `User` (`users`: email/username unique, BCrypt password, `@ManyToMany subscriptions` via join table `subscriptions`), `Topic` (`topics`: unique name, description), `Post` (`posts`: title, TEXT content, `created_at` via `@CreationTimestamp`, LAZY `topic` + `author`), `Comment` (`comments`: TEXT content, `created_at`, LAZY `post` + `author`). PK columns are `<entity>_id`.
- `config/SecurityConfiguration`: stateless, CSRF/basic/form login disabled, `/api/auth/**`, Swagger paths and `/error` public, everything else authenticated, 401 answered as ProblemDetail JSON (serialized with the `JsonMapper` bean), `BCryptPasswordEncoder` bean. `security/JwtAuthenticationFilter` (built in the config, deliberately **not** a `@Component` to avoid double registration) puts the user id (`Long`) as principal: read it with `@AuthenticationPrincipal Long userId`. Since there is no `UserDetailsService`, Boot logs a "generated security password" warning: harmless.
- Errors: `exception/GlobalExceptionHandler` (extends `ResponseEntityExceptionHandler`) answers ProblemDetail with default titles, a French `detail`, `instance` = request path, and an `errors` map for 400 validation errors. Business exceptions: `BadRequestException` (400), `InvalidCredentialsException` (401), `UnknownUserException` (401: valid token whose user no longer exists, e.g. after a DB reset → the client logs out), `ResourceNotFoundException` (404, use the `topic()` / `post()` factories), `ConflictException` (409); any other exception → generic 500 ProblemDetail. Errors raised by Spring MVC itself (malformed JSON, non-numeric id, missing parameter, 404 route, 405, 415…) go through the overridden `handleExceptionInternal`, which replaces Spring's English `detail` with a French one (never echoing the submitted value) and sets `instance`. Every 4xx is logged at WARN (method, path, status, detail) — including the 401 of the security entry point — every 5xx at ERROR with stack trace; services log creations/subscriptions at INFO.
- `config/OpenApiConfiguration`: API info + Bearer JWT scheme for Swagger UI.
- Spring Boot 4 specifics: starters are `spring-boot-starter-webmvc` and per-module test starters (`spring-boot-starter-webmvc-test`, `-data-jpa-test`, `-security-test`); test annotations moved, e.g. `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` / `AutoConfigureMockMvc` and `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest`; Jackson 3 (`tools.jackson.*`) is the default JSON library.

### Database

`spring.jpa.hibernate.ddl-auto=create` — Hibernate creates the schema from the entities and **drops it on every startup** (decided for the MVP, data loss accepted; Flyway is a post-MVP evolution). `src/main/resources/data.sql` then seeds the 8 topics (`spring.jpa.defer-datasource-initialization=true`, `spring.sql.init.mode=always`). Only topics are seeded — test accounts, posts and comments are created by hand through the app.

### Frontend

Standalone and zoneless (no zone.js): `main.ts` → `bootstrapApplication(AppComponent, appConfig)`; `app.config.ts` provides the router (`withComponentInputBinding`) and `provideHttpClient(withInterceptors([]))` — register functional interceptors there. Routes live in `app.routes.ts`: guest pages (`/`, `/login`, `/register`, `guestGuard`) and, under a parent route with `authGuard` + `MainLayoutComponent`, `/feed`, `/topics`, `/posts/new`, `/posts/:id`, `/me` (all lazy). HTTP services in `core/services` (`auth`, `topic`, `post`, `user`), models mirroring the DTOs in `core/models`, API errors turned into user messages by `core/utils/api-error.ts`. `proxy.conf.json` forwards `/api` to `http://localhost:9000`. Jest uses `jest-preset-angular` with `setupZonelessTestEnv()` (`setup-jest.ts`); Cypress specs live in `cypress/e2e/`. `src/styles.css` holds the design tokens taken from the mockups (`--color-brand` #7451EB logo, `--color-primary` #7763C5 buttons, borders, radius, spacing, `--form-width`) plus shared `.btn` / `.btn-primary` / `.form-field` / `.field-error` classes; mobile layout below **768px**. Also shared: `.card` / `.card-grid` (grey cards, 2 columns → 1 on mobile), `.form-column`, `.form-outlined` (purple fields of the logged-in forms, labels visually hidden + placeholders), `.icon-btn` (44px icon-only button), `.auth-form` (login/register forms), `.page-title`, `.skip-link`; and `shared/components/back-link` (long back arrow, `link` + accessible `label`). `shared/components/main-layout` holds the logged-in header (inline links on desktop, burger + drawer on mobile closed by Escape/backdrop/navigation). `features/auth/components/auth-layout` is the shared frame of login/register (logo header on desktop, back arrow + big logo on mobile). `src/assets/logo.svg` is a **provisional** redraw: replace it with the Figma export.

## Target conventions (decided)

New code follows these; existing code is migrated when touched:

- **Back**: DTOs (Java records) in `dto/request` (input) and `dto/response` (output) + hand-written `@Component` mapper classes (no MapStruct or other mapping library) — never expose JPA entities; Lombok (no `@Data` on entities); Spring Security with stateless JWT (jjwt 0.13), all routes under `/api` and authenticated except `/api/auth/**` and the Swagger paths; Bean Validation (`spring-boot-starter-validation`) for request DTOs; errors as business exceptions in `exception/` turned into **ProblemDetail** (RFC 9457) by a single `@RestControllerAdvice`; API documented with **springdoc-openapi** (Swagger UI at `/api/swagger`, OpenAPI JSON at `/api/openapi`); secrets in `.env`; **JavaDoc** on every public method of services and controllers.
- **Back tests**: JUnit 5 + Mockito for services and mappers, `@WebMvcTest` + MockMvc for controllers, `@SpringBootTest` integration tests on **H2 in MySQL mode** (test scope, no MySQL needed), coverage with **JaCoCo**.
- **Front**: standalone components (default: never write `standalone: true`), signals + new control flow (`@if`/`@for`), functional interceptors/guards, relative `/api/...` URLs through the dev proxy. No UI library — hand-written styles, shared design tokens as CSS custom properties on `:root` in `src/styles.css`. Tests with Jest (`jest.fn()` mocks) + Cypress E2E for sensitive flows.

## Product scope (MVP) — source: `docs/`

`docs/` holds, next to the project docs, the client's specs (ORION): `specificationsFonctionnelles.pdf`, `contraintesTechniques.pdf`, `transcriptionVideoPresentationProduit.pdf` and the deliverable template `JustificationsDesChoix.docx`. Re-read them (`pdftotext -layout <file> -`) when a requirement is unclear.

**Imposed constraints**: separate front/back communicating through a secured API; SOLID; Spring Core IoC/DI, and always prefer a Spring module (Spring Data JPA, Spring Security, validation…) over a third-party lib; Angular best practices incl. the Angular security guide (no `bypassSecurityTrust*`, no `[innerHTML]` with user content); one Git repo for everything.

**Domain** (glossary: User, Topic, Post, Subscription, Feed, Comment):
- User: email, username (both unique), password (BCrypt). Subscribes to many Topics (join table `subscriptions`).
- Topic: name, description. Topics are seeded data — there is no UI to create them.
- Post: title, content, topic, author, createdAt. Comment: content, post, author, createdAt — flat, one post, **no replies**.
- Feed: posts of the user's subscribed topics, newest first by default, sortable asc/desc.

**Business rules**:
- Register with email + username + password; log in with **email or username** + password; login must **persist across browser sessions** (token in `localStorage`, long-enough expiry). Logout is client-side.
- Password: ≥ 8 chars with at least one digit, one lowercase, one uppercase and one special character, **at most 64 chars** (BCrypt rejects > 72 bytes; the service also checks the byte length) — validated on **both** front and back (`^(?=.*\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z\d]).{8,}$`; back `dto/request/PasswordRules` + `UsernameRules`, front `core/validators/password.validator.ts`, which also exports the shared `USERNAME_VALIDATORS` / `EMAIL_VALIDATORS` / `PASSWORD_VALIDATORS`).
- Username: 3–50 chars, **no space nor `@`** (otherwise a username could equal another account's email and break the email-or-username login); email ≤ 255 chars. Same rules front and back.
- Author and date of posts and comments are set by the server (current user + `@CreationTimestamp`), never sent by the client.
- Profile: view email, username and subscriptions; edit email, username and password; unsubscribe **from the profile page**. Subscribe **from the topics page**, where the button then becomes disabled and reads « Déjà abonné ».
- Since email and username are editable, the JWT subject is the **user id**.
- Every screen is responsive (mobile + desktop). No back-office/admin, and nothing beyond the spec (no post edit/delete, no nested comments, no likes…).

**Target REST API** (keep front and back in sync with this table):

| Method & path | Body → Response |
|---|---|
| `POST /api/auth/register` | `{email, username, password}` → `201 {token}` |
| `POST /api/auth/login` | `{identifier, password}` (email or username) → `{token}` |
| `GET /api/users/me` | → `{id, email, username, subscriptions: Topic[]}` |
| `PUT /api/users/me` | `{email, username, password?}` → profile |
| `GET /api/topics` | → `[{id, name, description, subscribed}]` |
| `POST` / `DELETE /api/topics/{id}/subscription` | → `204` |
| `GET /api/posts?sort=desc\|asc` | → feed `[{id, title, content, createdAt, topicName, authorUsername}]` (empty without subscriptions) |
| `POST /api/posts` | `{topicId, title (≤255), content (≤10 000)}` → `201` post (any topic, not only subscribed ones) |
| `GET /api/posts/{id}` | → post + `comments: [{id, content, createdAt, authorUsername}]` (oldest first) |
| `POST /api/posts/{id}/comments` | `{content (≤2 000)}` → `201` comment |

Errors: `400` validation, `401` unauthenticated, `404` unknown resource, `409` email/username already used.

**Screens** (per the product video): public home with links to login/register → register → login → feed (home when logged in, sort toggle, "create post" button) → topics → post detail with comment form → create-post form → profile (edit form + subscriptions with unsubscribe). Mockups (desktop + mobile) are in Figma: https://www.figma.com/design/Rflr3TVBog35BNMnn0DF09/Maquettes-MDD--desktop-et-mobile-?node-id=0-1&p=f — read them through the Figma MCP tools when available; otherwise ask the user for a screenshot/export of the screen before designing it.

**Deliverable**: `JustificationsDesChoix.docx` must list every technical choice with objective pros and cons, the endpoint table, the test strategy **with coverage**, and the tasks delegated to AI and how they were verified. Work summaries should provide that material. Sections 1 and 2 (architecture, choices, API) are drafted; several choices reuse or fix those of the author's previous OpenClassrooms projects (`../../Projet3/chatop`, `../../Projet4/Testez-et-am-liorez-une-application-full-stack`) — look there for working examples (jjwt service, security config, `.env`, Swagger config, Jest/Cypress setup).

## Project skills and agents

- `/back-feature <description>` — `.claude/skills/back-feature/SKILL.md`: step-by-step recipe for a server feature (entity → DTO/hand-written mapper → service → controller → tests).
- `/front-feature <description>` — `.claude/skills/front-feature/SKILL.md`: recipe for a client feature (model → HTTP service → standalone components → routes → tests).
- `reviewer` agent (read-only) — reviews the current diff against these conventions and the MVP spec.
- `tester` agent — writes and runs tests; only edits test files and reports production bugs instead of fixing them.
