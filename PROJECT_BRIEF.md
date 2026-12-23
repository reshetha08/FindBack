# Findback: Project Brief for the AI coding assistant

Read this whole file before doing anything. It is the single source of truth for the project.
If something here conflicts with your own idea, follow this file and ask me.

---

## 0. How you must work with me (most important)

I am a 3rd-year CSE (AIML) student. Java is my main language. I will be asked about every
part of this project in job interviews, so **I must understand every line**. You are my
engineer and my teacher at the same time.

Rules:

1. **Work in the numbered steps of section 9, one step at a time.** Never start the next
   step until I write `approved`. Never write code for a later step.
2. At the start of each step, show a short plan: which files you will create or change and
   what each one is for. Then implement it in the same reply.
3. At the end of each step, give me ONLY these 4 things, keep them short, then STOP:
   1. What was built (3 lines)
   2. Files created or changed
   3. How to run and test it (exact commands)
   4. Suggested git commit messages
   Do NOT write concept explanations or interview questions. Only explain
   something if I ask "explain <file or concept>".
4. Keep code **simple and explicit**. No clever abstractions, no Lombok, no MapStruct, no
   reflection tricks. If a simpler way exists, use it. Comment only where the reason is not obvious.
5. Do not create or update docs/INTERVIEW_NOTES.md. I keep my own notes.
   Ignore every other mention of INTERVIEW_NOTES.md in this file.
6. Do not copy code from any other repository. Do not read folders outside this project.
7. Everything must be free to run. No paid APIs, no paid services.
8. If a step is too big to finish well, tell me and split it. Never skip a requirement silently.
9. If something is unclear, ask one short question before coding.
10. Never commit secrets. Use environment variables and a `.env.example`.

---

## 1. What Findback is

A campus lost-and-found web app for my college. Only **found items** are posted (no "lost"
reports). A finder posts the item and **hands it to a college desk** (library desk, security
gate, a department office). An owner searches, claims by answering private questions, **desk
staff** verify the claim, and the owner collects the item at the desk with a college ID card.

The people who run each desk are the existing staff of that place (library staff, department
office staff). There is no separate lost-and-found team.

Design goals: real-world safe, simple to operate, strong enough to explain in interviews, free to deploy.

---

## 2. Roles

| Role | Who | Can do |
|---|---|---|
| `USER` | Anyone with a verified college email (student or staff) | Post found items, search, claim, withdraw a claim |
| `DESK_STAFF` | A person assigned to exactly one desk | For their own desk only: receive items, review claims, hand over items, transfer items, cancel items |
| `COORDINATOR` | One trusted person (me at first) | Create desks, approve and assign desk staff, block or unblock users |

Visitors (parents, guests) have no accounts. They give items to a desk, and desk staff can
post on their behalf (use the `finder_note` field).

Desk staff can only see and act on items and claims of **their own desk**. This must be
enforced in the service layer, not only in the UI.

---

## 3. Core rules (business rules)

### 3.1 Risk levels by category
Every category has a `risk_level`. The **finder never chooses it**: the category decides.

| Risk | Examples | Public listing shows | Private questions the finder adds |
|---|---|---|---|
| `LOW` | Water bottle, umbrella, notebook, lunch box | Public photo (required), colour, brand | None |
| `MEDIUM` | Earphones, calculator, keys, charger | Public photo (finder hides the identifying part), generic description | At least 2 |
| `HIGH` | Phone, wallet, laptop, bag, documents | Generic text only (category, place, date, desk). No public photo | At least 3, and at least 1 marked `hard_to_guess` |

Special category `ID_CARD` (HIGH, identity): the finder enters the owner's **reg no** instead
of questions. The system looks up that user and emails them directly. ID card items never
appear in public search.

### 3.2 Public vs private information
Every item has two layers:
- **Public layer** (any logged-in user can see): category, place, found date, holding desk, public description, public photo (LOW and MEDIUM only).
- **Private layer** (staff of the holding desk and, for photos, the accepted claimant): private description (colour, brand, details), private photo, the finder's answers to the questions.

Search may use the private layer to **rank and filter**, but responses must **only return public fields**.
Use separate response DTOs: `PublicItemResponse`, `FinderItemResponse`, `StaffItemResponse`.
Never return JPA entities from controllers.

### 3.3 Claims
- One claim per user per item (database unique constraint).
- A user cannot claim their own found item.
- The claimant answers **all** questions of the item once. They see the questions, never the finder's answers, never any score.
- LOW items have no questions: the claim is created with no answers and staff decide at the desk.
- ID_CARD items: only the user whose reg no matches can claim; no questions.
- Daily limit: max 3 new claims per user per 24 hours (configurable property).
- The claimant can withdraw a `PENDING` claim.
- Unverified or blocked users cannot post or claim.

### 3.4 Staff review and handover
- Staff see the claimant's answers side by side with the finder's answers, then **accept** or **decline** (decline needs a reason).
- Accept: item becomes `CLAIM_ACCEPTED`, that claim becomes `ACCEPTED`, all other `PENDING` claims on that item become `NOT_SELECTED`, and the claimant gets an email telling them which desk to visit with their college ID card.
- Handover: staff search the accepted claim by the claimant's **reg no**, check the college ID card photo and name, then mark the item `RETURNED` (saves staff id and time).
- If the owner has no ID card, staff may still return it with `idVerified=false` and a required `exceptionReason`. This goes into the audit log.
- There is **no handover code**.

### 3.5 Statuses
- Item: `PENDING_DROP` -> `OPEN` -> `CLAIM_ACCEPTED` -> `RETURNED`; also `CANCELLED` and `EXPIRED`.
- Claim: `PENDING` -> `ACCEPTED` | `DECLINED` | `NOT_SELECTED` | `WITHDRAWN`.
- Only legal transitions are allowed. Put the transition rules in one place (e.g. methods on the enum or a small state-rule class) and unit test them.

### 3.6 Scheduled jobs (Spring `@Scheduled`, run nightly)
- `PENDING_DROP` older than 3 days -> `CANCELLED`.
- `CLAIM_ACCEPTED` not collected: reminder email at 7 days; at 14 days the claim is cancelled and the item goes back to `OPEN`.
- `OPEN` older than 30 days -> `EXPIRED`.
- 30 days after `RETURNED` (or after `CANCELLED`/`EXPIRED`): delete private data (private description, private photo, item answers, claim answers). Keep a thin record: category, desk, dates, status.
- All thresholds are configurable properties, not hard-coded.

### 3.7 Edge cases to support
- Desk transfer: staff of a desk can move an item to another desk (logged).
- Staff post on behalf of a visitor (`finder_note`).
- Owner does not know the place: place is an optional search filter.
- Block and unblock users (coordinator).
- Every state change writes a row to `audit_log`.

---

## 4. Tech stack

| Layer | Choice |
|---|---|
| Backend | Java 21, Spring Boot (latest stable release; tell me which version you used), Maven wrapper |
| Spring modules | Web, Security, Data JPA, Validation, Mail, Actuator (health only) |
| Auth | JWT (access token), BCrypt password hashing, role checks |
| Database | PostgreSQL 16. Local: Docker Compose. Cloud: Neon free plan |
| Migrations | Flyway (never edit an applied migration; add a new one) |
| Photos | Cloudinary free plan (upload from backend, store URLs) |
| Email | SMTP (Gmail app password in dev), behind an `EmailService` interface |
| API docs | springdoc OpenAPI (Swagger UI) |
| Tests | JUnit 5, Mockito, and Testcontainers (PostgreSQL) for the claim rules |
| Frontend | React + Vite, JavaScript (JSX), Tailwind CSS, React Router, Axios |
| AI search (Step 13, later) | Python FastAPI service with `sentence-transformers` `all-MiniLM-L6-v2` |
| DevOps | Docker, GitHub Actions |
| Hosting | Frontend on Vercel, backend on Render (Docker), database on Neon |

Configuration:
- Profiles `dev` and `prod`.
- Time: store `timestamptz` (UTC); the app timezone is `Asia/Kolkata`.
- Property `app.allowed-email-domains` (a list). In `dev`, domain checking is off. The real
  college domain will be put in `prod` later (use a placeholder now).
- All secrets come from environment variables. Provide `.env.example`.

---

## 5. Architecture

### 5.1 Repository layout (monorepo)

```
findback/
  backend/
  frontend/
  ai-service/            (Step 13)
  docs/
    INTERVIEW_NOTES.md
    ARCHITECTURE.md
  .github/workflows/
  docker-compose.yml     (local PostgreSQL)
  PROJECT_BRIEF.md
  README.md
```

### 5.2 Backend structure: package by feature, same layers inside each

```
backend/src/main/java/com/findback/
  FindbackApplication.java
  common/
    config/          (security, CORS, scheduling, Cloudinary, OpenAPI)
    exception/       (custom exceptions, GlobalExceptionHandler -> ProblemDetail)
    audit/           (AuditLog entity, repository, AuditService)
    mail/            (EmailService interface + SMTP implementation)
    storage/         (PhotoStorage interface + Cloudinary implementation)
  auth/              controller, service, dto, jwt (JwtService, JwtFilter)
  user/              entity, repository, service, dto
  desk/              entity, repository, service, controller, dto
  place/             entity, repository, controller
  category/          entity, repository, controller (categories + question templates)
  item/              entity, repository, service, controller, dto, ItemStatus
  claim/             entity, repository, service, controller, dto, ClaimStatus
  handover/          service, controller, dto
  jobs/              scheduled jobs
backend/src/main/resources/
  db/migration/      V1__..., V2__... (Flyway)
  application.yml, application-dev.yml, application-prod.yml
```

Layer rules:
- **Controller**: HTTP only (parse, validate, call service, return DTO). No business logic.
- **Service**: all business rules, transactions (`@Transactional`), authorization of desk scope.
- **Repository**: Spring Data JPA, queries only.
- **Entity**: maps to a table. Never leaves the service layer.
- **DTO**: Java `record`s with Bean Validation annotations.
- Constructor injection only. One class, one job. Methods stay short.
- Errors: throw custom exceptions (`NotFoundException`, `ForbiddenActionException`, `RuleViolationException`...), and one `GlobalExceptionHandler` converts them to RFC 7807 `ProblemDetail` JSON with correct HTTP codes.
- API base path: `/api/v1`.

### 5.3 Frontend structure

```
frontend/src/
  api/          (axios instance with JWT interceptor, one file per backend module)
  auth/         (AuthContext, ProtectedRoute, role guards)
  components/   (small reusable UI parts)
  features/
    auth/ items/ claims/ desk/ admin/
  pages/
  App.jsx, main.jsx
```

### 5.4 Request flow (every request)
React page -> `api/` function -> Spring controller -> JwtFilter sets the user -> service (rules + desk-scope check) -> repository -> PostgreSQL. The response is a DTO, never an entity.

---

## 6. Database design

Rules: table names are plural snake_case, `BIGINT` identity ids, `timestamptz` for times,
enums stored as `VARCHAR` with `CHECK` constraints, foreign keys everywhere, indexes on
columns used in filters.

| Table | Main columns |
|---|---|
| `desks` | id, name (unique), location_note, active |
| `users` | id, email (unique), password_hash, full_name, reg_no (unique, nullable), phone (nullable), role, desk_id (FK desks, only for DESK_STAFF), email_verified, status (`ACTIVE`/`BLOCKED`), created_at |
| `email_verification_tokens` | id, user_id, token_hash, expires_at, used_at |
| `places` | id, name (unique), active |
| `categories` | id, name (unique), risk_level, is_id_card, min_questions, requires_public_photo |
| `question_templates` | id, category_id, question_text, hard_to_guess, active |
| `items` | id, reference_code (unique, like F-1042), finder_id, finder_note, category_id, place_id, desk_id (holding desk), found_date, public_description, private_description, public_photo_url, private_photo_url, id_card_reg_no (nullable), status, received_by, received_at, returned_by, returned_at, accepted_claim_id (nullable), created_at, updated_at |
| `item_answers` | id, item_id, template_id (nullable), custom_question_text (nullable), answer_text |
| `claims` | id, item_id, claimant_id, status, decided_by, decided_at, decline_reason, created_at. **Unique (item_id, claimant_id)** |
| `claim_answers` | id, claim_id, item_answer_id, answer_text |
| `audit_log` | id, actor_id, action, entity_type, entity_id, details (jsonb), created_at |

Indexes: `items(status, category_id, desk_id)`, `items(found_date)`, `claims(claimant_id, created_at)`, `users(reg_no)`.

Seed data (Flyway `V2`): categories with risk levels and question templates, a starter list
of places, and 3 desks. Examples:
- LOW: Water bottle, Umbrella, Notebook or books, Lunch box
- MEDIUM: Earphones, Calculator, Keys, Charger or power bank
- HIGH: Phone, Wallet, Laptop or tablet, Bag, Documents, ID card (`is_id_card = true`)
- Phone questions: back case colour; lock screen wallpaper (`hard_to_guess`); any sticker, crack or scratch; brand and model
- Wallet questions: colour; a card inside (which one, `hard_to_guess`); a note or photo inside (`hard_to_guess`)
- Earphones questions: brand and colour; case colour; any mark or scratch
- Places: Library, Canteen, Main gate, Parking, Ground, Auditorium, Block A, Block B (I will edit these)
- Desks: Library desk, Main gate security desk, one department office

---

## 7. API (all under `/api/v1`)

**Auth**: `POST /auth/register`, `GET /auth/verify?token=`, `POST /auth/login`, `GET /me`

**Reference data (any logged-in user)**: `GET /categories` (with risk level and question templates), `GET /places`, `GET /desks`

**Coordinator**: `POST /admin/desks`, `PATCH /admin/desks/{id}`, `GET /admin/users?role=&pending=`, `PATCH /admin/users/{id}/assign-desk`, `PATCH /admin/users/{id}/status`

**Items (user)**: `POST /items`, `POST /items/{id}/photos` (multipart, public or private), `GET /items/mine`, `POST /items/{id}/cancel` (own item while `PENDING_DROP`), `GET /items` (search, public view), `GET /items/{id}` (public view)

**Claims (user)**: `GET /items/{id}/questions` (questions only), `POST /items/{id}/claims`, `GET /claims/mine`, `POST /claims/{id}/withdraw`

**Desk staff (own desk only)**: `GET /desk/items?status=`, `POST /desk/items/{id}/receive`, `POST /desk/items/{id}/cancel`, `POST /desk/items/{id}/transfer`, `GET /desk/claims?status=PENDING`, `POST /desk/claims/{id}/accept`, `POST /desk/claims/{id}/decline`, `GET /desk/handover?regNo=`, `POST /desk/items/{id}/return`

Search filters on `GET /items`: `categoryId`, `placeId` (optional), `deskId`, `from`, `to`, `q` (keyword), `page`, `size`. Results are paginated. Keyword search may look at private text but must return public fields only.

---

## 8. Security and quality requirements

- Passwords: BCrypt. JWT secret from env, short expiry (e.g. 1 hour).
- Every endpoint is protected by role, **and** the service re-checks ownership and desk scope.
- Validate all input with Bean Validation. Reject unknown categories, wrong question counts, missing public photo for LOW or MEDIUM.
- CORS: allow only the frontend origin (property).
- Never log private answers or passwords.
- Rate-limit login and search per user or IP (simple in-memory limiter is enough).
- Tests that must exist: status transition rules, one-claim-per-user, daily claim limit, desk-scope authorization, accept locks other claims, public DTO never contains private fields.
- Formatting and naming: standard Java conventions; one concept per file.

---

## 9. Build steps (one at a time, wait for `approved` after each)

**Day 1**
- **Step 0: Scaffold.** Monorepo folders, `.gitignore`, `docker-compose.yml` (PostgreSQL), Spring Boot app that starts, `/actuator/health`, dev profile, README skeleton, `docs/INTERVIEW_NOTES.md`.
- **Step 1: Database.** Flyway `V1` (all tables, constraints, indexes) and `V2` (seed data). Explain tables, primary keys, foreign keys, and why each constraint exists. Entities and repositories for all tables.
- **Step 2: Auth.** Register (domain check by property), email verification link, login, JWT filter, roles, `GET /me`, global exception handler, `EmailService` (log to console in dev).
- **Step 3: Reference and admin.** Categories, places, desks endpoints; coordinator endpoints (create desk, assign staff, block users); `AuditService`.

**Day 2**
- **Step 4: Items.** Create item with all validation by risk level, answers, `PENDING_DROP`, reference code, photo upload to Cloudinary, finder's own list, finder cancel, desk staff receive, cancel and transfer.
- **Step 5: Search and views.** Search with filters and pagination, the three DTO views, ID_CARD items excluded from search plus direct email to the owner by reg no.
- **Step 6: Claims.** Questions endpoint, create claim with all rules, daily limit, withdraw, staff claim queue.
- **Step 7: Review and handover.** Accept and decline, locking the other claims, emails, handover lookup by reg no, return with ID check and exception reason.

**Day 3**
- **Step 8: Status rules and audit.** Central transition rules, audit entries for every change, tests for them.
- **Step 9: Scheduled jobs and notifications.** All jobs from 3.6 with configurable thresholds, emails for accepted, reminder, cancelled.
- **Step 10: Hardening.** Test suite from section 8, rate limiting, springdoc, error-case review.

**Day 4**
- **Step 11: Frontend** (sub-steps, each needs my approval): 11a setup, auth pages, route guards; 11b finder screens (report form with category-driven questions, my items); 11c search and claim screens; 11d desk staff screens (receive, claim review side by side, handover); 11e coordinator screens.

**Day 5**
- **Step 12: Docker and CI/CD.** Backend Dockerfile, GitHub Actions (build and test backend, build frontend), deployment notes for Render, Vercel and Neon, production env vars.
- **Step 13: AI search.** FastAPI embedding service, store a vector per item (plain column, no pgvector), cosine similarity in Java, rank search results by meaning, **keyword search as fallback** when the service is down, an explainable reason for each result. Evaluation: 30-40 test searches with known right answers, compare keyword search vs. AI search (right item in top 3), and report the two percentages. Use a separate set to choose any weights, and report on the held-out set.
- **Step 14: Docs.** README (problem, architecture diagram, stack, how to run, screenshots, the measured result), `docs/ARCHITECTURE.md`, and 4-5 resume bullet points.

---

## 10. Start now

Begin with **Step 0 only**. Before coding, confirm in 5 lines that you understood this brief
and list anything that is unclear or conflicting. Then do Step 0 and stop for my `approved`.