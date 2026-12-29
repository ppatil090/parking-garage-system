# Architecture

Status: current. Last checked in full against the code: 29 December 2026.

```
Browser (Angular)  --JSON-->  Spring Boot API  -->  H2 database file
localhost:4200                127.0.0.1:8080        backend/data
```

In development the Angular server passes `/api/v1` to the API (`frontend/proxy.conf.json`), so the browser sees one address and no cross-site access is opened.

## Backend

Each request goes through the same layers:

| Layer | Job | Example |
| --- | --- | --- |
| Controller | Web addresses, status codes, input checks | `parking/ParkingController.java` |
| Service | Business rules. One method is one transaction | `parking/ParkingService.java` |
| Repository | Database queries | `parking/ParkingRecordRepository.java` |
| Database | Last line of defence: unique and check rules | `db/migration/V1__create_garage.sql` |

Before a controller is reached, `security/SecurityConfig.java` runs these steps: find the session, count the request (`RateLimitFilter`), check the page token, check the role. The last two apply only while login is on.

Entities never leave the service. The JSON shapes are separate records in `LayoutDtos.java` and `ParkingDtos.java`, so the tables can change without breaking callers.

`layout` and `parking` know each other: a check-in changes a spot, and a spot asks whether a car is parked in it (`LayoutService.changeSpot`). That is acceptable in one small application. Splitting them would need an interface between the two.

**Check-in, step by step** (`ParkingService.checkIn`): find the spot, refuse if the car is already parked, refuse if the spot is occupied, mark the spot occupied, save the record. If two requests pass the checks together, the spot's version number or a unique rule stops the second one, everything it did is undone, and the caller gets a 409.

**Login** (`security/`). `LoginSwitch` reads the setting from the database on each request, so a change counts at once. If it cannot be read, the request is refused. Signing in checks the password, replaces the session and records it (`SessionController`). Sessions are kept in memory and end after 30 minutes without use.

**Events and the audit log.** A service publishes an `AuditNotice` when something happened, without knowing who listens. `audit/AuditTrail.java` hears it in the same transaction and writes the entry with the user's name. If the entry fails, the change is undone (D-014).

**Transactions.** One service method, one database, one transaction. Nothing is distributed (D-015).

**Waiting.** 2 seconds for a locked row, 3 for a free connection, 5 for a whole change. Then the answer is 503 and nothing is saved. The website waits 10 seconds, so the server answers first.

**Errors** (`common/ApiExceptionHandler.java`): every refusal has the RFC 9457 shape with a `code`, a `detail` in plain words, and `errors` for input fields. Unexpected errors are logged and answered without internal detail.

**Settings** (`application.properties`): `app.sample-data` fills an empty database, `spring.datasource.*` chooses the database, `server.address` keeps the API on this computer, `app.login.always-on` removes the login switch, `app.sample-users` creates the made-up users, `app.rate-limit.*` sets the limits. No secrets exist.

## Frontend

| Part | Job |
| --- | --- |
| `shared/garage-api.ts` | The only file that calls the API. Reads are tried up to three times, changes once (D-016) |
| `shared/session.ts` | Who is signed in, which pages open for them, and what happens when a session ends |
| `shared/toasts.ts` | Pop-up messages |
| `sign-in/`, `audit/` | Sign-in form, audit log |
| `garage/` | Floor plan, filters, check-in, check-out, status by hand |
| `history/` | Search and pages of records |
| `setup/` | Add, rename and delete floors, bays and spots on the plan |

State is held in Angular signals inside each screen. After each change the garage screen reads the data again, so it always shows what the database holds. Screens do not update by themselves when someone else makes a change.

The garage and setup pages share the look of the floor plan in `shared/plan.css`.

## API page

`/api-docs` is made from the code, so it cannot fall behind. The guide at the top and the errors every call shares are in `common/Docs.java`. Each call and parameter is described beside its method in the controllers, and each field in the `*Dtos.java` files. A new one without a description fails `ApiDescriptionTests`.

## How it would be deployed (Proposal)

1. Put both behind one HTTPS address: Angular's built files from a CDN or web server, `/api` to Spring Boot.
2. Change the database to managed PostgreSQL. Sessions and request counts are in memory, so a second copy needs a shared store first, or company sign-in with tokens.
3. Build once in CI, deploy the same build to staging, then production. Flyway updates the tables at start.
4. Watch `/health`, errors and response times. Go back to the previous build if errors rise.
