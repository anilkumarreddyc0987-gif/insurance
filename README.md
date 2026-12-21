# Insurance Agent Desktop

A browser-based insurance management application for agents: customer workspace, eligibility checks,
vehicle claims, service providers and customer interaction history.

Java 21 · Spring Boot 3.5 · Spring MVC · Thymeleaf · Spring Security · Spring Data JPA / Hibernate · MySQL 8 · Flyway · Bootstrap 5

> **All data, names, numbers and business rules are synthetic and for demonstration only.**
> The eligibility rules do not represent any real insurer's underwriting policy.

## Run locally

Prerequisites: Java 21 and MySQL 8 running on `localhost:3306`. Maven is not needed: use the wrapper.

```powershell
cd insurance-agent-app
.\mvnw.cmd clean test            # 83 tests
.\mvnw.cmd spring-boot:run       # http://localhost:8080
```

The database `insurance_db` is created automatically and Flyway applies the migrations in
`src/main/resources/db/migration` (schema + synthetic sample data) on every start.

Database settings are in `application.properties` and default to `root` / `root` for local development.
Override with the environment variables `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`.

### Sample users

Run `docs/sample_users.sql` once (after the first start):

| Username | Password | Role |
|---|---|---|
| `admin` | `Admin@12345` | ADMIN |
| `agent` | `Agent@12345` | AGENT |

Change these passwords (User management) before using the system for anything but local testing.
A `SUPERVISOR` can be created from User management.

## Modules

| Module | URL | Notes |
|---|---|---|
| Dashboard | `/dashboard` | Live counts, expiring policies, "My open claims" and "My follow-ups due", charts, recent activity |
| Workspace | `/workspace` | Search by customer ID, name, policy, mobile, email, vehicle registration. Register and edit customers, add vehicles. Views and searches are audited |
| Eligibility | `/eligibility` | Configurable demo rules: `app.eligibility.*` |
| Claims | `/claims` | Register (eligibility checked automatically, duplicates refused), search, status workflow with history, documents, remarks, assignment. Approval is capped by the cumulative policy limit and shows the net payable after the deductible. Concurrent edits are detected (optimistic locking) |
| Providers | `/providers` | Search by city, postal code, location, category; admins add/edit/deactivate |
| Interactions | `/interactions` | Concerns, comments (AJAX), follow-ups, escalation, resolution, full history |
| Reports | `/reports` | Supervisor/admin: claims and interactions summaries, CSV export |
| Users | `/users` | Admin only |
| Master data | `/admin/master-data` | Admin only. Insurance catalogue (vehicle, health, life, home, travel products) plus bulk CSV upload of products, customers, vehicles and policies with templates, a validation step and all-or-nothing import. Policies are matched by `policy_number` (or customer, dates and vehicles when blank): new ones are added, changed ones updated, identical ones skipped |

Roles: `ADMIN` (everything; the only role that can insert master data: customers, vehicles and policies), `SUPERVISOR` (can approve/reject claims, reports), `AGENT` (day-to-day work).

## Phase 2 changes

* Migration `V5__claim_eligibility_and_locking.sql` adds `service_type`, `eligibility_result` and `version` to `claims`.
  Claims registered before this migration have no cover type or eligibility result and show a dash.
* The same demonstration `EligibilityEngine` now runs when a claim is registered: a failing rule blocks registration with the reason,
  a review result registers the claim and flags it.
* Interface refresh: grouped navigation, responsive sidebar, KPI tiles, status-coloured charts, customer profile header.

## Insurance catalogue

The company defines its insurance **types** and **products** as master data (migration `V6`, seeded with synthetic products;
upload more on the Master Data page). When an administrator registers a customer, the form lists the active products grouped by
type and says how many are provided. Ticking a product issues a policy with the product's terms copied onto it. Only vehicle
insurance needs a vehicle. Claims and eligibility checks currently support vehicle insurance only.

## Architecture

`Thymeleaf pages -> controller -> service (interface + impl) -> Spring Data repository -> Hibernate -> MySQL`

* Controllers only handle HTTP, validation and views. Business rules live in services.
* Entities never reach templates: services map to DTOs (`dto/Views`, form classes).
* `GlobalExceptionHandler` (`@ControllerAdvice`) turns errors into friendly messages / JSON for AJAX calls.
* `audit_logs` records logins, claim/interaction changes, uploads, exports and user administration (no personal data).

## Security

BCrypt passwords, CSRF on every POST (including AJAX), role checks with `@PreAuthorize`, validation on every form,
parameterised queries only, Thymeleaf output escaping, one session per user, upload allow-list (PDF/JPG/PNG,
5 MB, content-signature check, random stored names, stored outside the web root), CSV formula-injection protection.

## Configuration

| Property | Purpose |
|---|---|
| `app.eligibility.max-open-claims` | Open claims at or above this send the check to review |
| `app.eligibility.expiry-warning-days` | Policies expiring within this many days need review |
| `app.upload.dir` / `UPLOAD_DIR` | Where claim documents are stored (default `./uploads`) |
| `SPRING_PROFILES_ACTIVE` | `dev` (default) or `prod` |

## Build an executable JAR

```powershell
.\mvnw.cmd clean package
java -jar target\insurance-agent-desktop-0.1.0-SNAPSHOT.jar --spring.profiles.active=prod
```

For production set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (a least-privilege MySQL user, not root) and `UPLOAD_DIR`,
and serve the application over HTTPS (the prod profile marks the session cookie `Secure`).
