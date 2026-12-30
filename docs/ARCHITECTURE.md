# Architecture

Status: current. Last checked in full against the code: 29 December 2026.

**In short:** one website, one API and one database, in clear layers. Each request passes the same guards, each business rule lives in one service, and the database has the last word.

```mermaid
flowchart LR
    web["Website<br/>Angular"]
    other["Other systems"]
    subgraph app["Spring Boot API"]
        direction LR
        guards["Guards<br/>host, session, limit,<br/>page token, role"] --> controllers["Controllers<br/>check the input"]
        controllers --> services["Services<br/>business rules,<br/>one transaction"]
        services --> repositories["Repositories<br/>queries"]
        services -. events .-> audit["Audit log"]
    end
    web -->|JSON| guards
    other -.->|JSON| guards
    repositories --> db[("Database<br/>unique and<br/>check rules")]
    services --> gateway["Dummy payment<br/>gateway"]
```

| What matters | How the design gives it | Its limit today |
| --- | --- | --- |
| Correct | Unique and check rules in the database, one transaction for each change | Tested on H2, not yet on PostgreSQL |
| Fast | Queries that start at the newest records, indexes, lists in pages | Tested on one Mac with up to 200 users |
| Fails safely | Every wait ends within 5 seconds, and nothing is half saved | One server |
| Secure | Seven gates for each request, and a call without a rule needs an admin | Login can be switched off for the demonstration |
| Easy to change | One folder for each subject. A real payment provider replaces one class | `layout` and `parking` know each other |

Drawn step by step in [DIAGRAMS.md](DIAGRAMS.md). Reasons in [DESIGN_CHOICES.md](DESIGN_CHOICES.md).

## Where it runs

The website is on `localhost:4200`, the API on `127.0.0.1:8080`, and the H2 database is a file in `backend/data`.

In development the Angular server passes `/api/v1` to the API (`frontend/proxy.conf.json`), so the browser sees one address and no cross-site access is opened.

## Backend

Each request goes through the same layers:

| Layer | Job | Example |
| --- | --- | --- |
| Controller | Web addresses, status codes, input checks | `parking/ParkingController.java` |
| Service | Business rules. One method is one transaction | `parking/ParkingService.java` |
| Repository | Database queries | `parking/ParkingRecordRepository.java` |
| Database | Last line of defence: unique and check rules | `db/migration/V1__create_garage.sql` |

Before a controller is reached, `security/SecurityConfig.java` runs these steps: refuse a strange address or host name, find the session, count the request (`RateLimitFilter`), check the page token, check the role. The last two apply only while login is on.

Entities never leave the service. The JSON shapes are separate records in `LayoutDtos.java`, `ParkingDtos.java` and `PaymentDtos.java`, so the tables can change without breaking callers.

`layout` and `parking` know each other: a check-in changes a spot, and a spot asks whether a car is parked in it (`LayoutService.changeSpot`). That is acceptable in one small application. Splitting them would need an interface between the two.

**Check-in, step by step** (`ParkingService.checkIn`): find the spot, refuse if the car is already parked, refuse if the spot is occupied, mark the spot occupied, save the record. If two requests pass the checks together, the spot's version number or a unique rule stops the second one, everything it did is undone, and the caller gets a 409.

**Check-out with a payment, step by step** (`payment/CheckOut.checkOut`). With payments off, it goes straight to `ParkingService.checkOut`. With payments on:

1. `Payments.open`, one transaction: work out the price. Free: check out. Not the amount the driver agreed to: answer 402 with the amount. Otherwise save a pending payment with a new key.
2. `PaymentGateway.charge`, no transaction open, so a slow gateway never holds the database.
3. `Payments.settle`, one transaction: save the answer. If approved, close the record and free the spot in the same transaction.

If step 2 or 3 fails, the payment stays pending and the answer is 503. The next check-out finds it and repeats step 2 with the same key, so the gateway returns its first result instead of charging again (D-022).

`payment` uses `parking`; `parking` knows nothing about money. That is why the check-out address is in `payment/CheckOutController.java`. A real provider replaces `DummyGateway` and must answer or fail within 5 seconds.

**Login** (`security/`). `LoginSwitch` reads the setting from the database on each request, so a change counts at once. If it cannot be read, the request is refused. Signing in checks the password, replaces the session and records it (`SessionController`). Sessions are kept in memory and end after 30 minutes without use.

**Events and the audit log.** A service publishes an `AuditNotice` when something happened, without knowing who listens. `audit/AuditTrail.java` hears it in the same transaction and writes the entry with the user's name. If the entry fails, the change is undone (D-014).

**Transactions.** One service method, one database, one transaction. Check-out with a payment is the one exception: three steps, described above (D-022).

**Waiting.** 2 seconds for a locked row, 3 for a free connection, 5 for a whole change. Then the answer is 503 and nothing is saved. The website waits 10 seconds, so the server answers first.

**Long lists.** The search queries use left joins, so the database starts at the newest records and looks up their spots. With ordinary joins it sorted the whole history for every page. A plate search and the cars parked now have their own queries, so each can use its index (`parking/ParkingRecordRepository.java`).

**Errors** (`common/ApiExceptionHandler.java`): every refusal has the RFC 9457 shape with a `code`, a `detail` in plain words, and `errors` for input fields. Unexpected errors are answered without internal detail, and logged without their message, because it can repeat a plate. `common/ErrorPage.java` gives the same shape to failures outside our code. Tomcat answers a few unreadable requests itself, with a plain page.

**Settings** (`application.properties`): `app.sample-data` fills an empty database, `spring.datasource.*` chooses the database, `server.address` keeps the API on this computer, `app.allowed-hosts` lists the names the API answers to, `app.login.always-on` removes the login switch, `app.sample-users` creates the made-up users, `app.rate-limit.*` sets the limits, `app.payment.*` sets the prices. No secrets exist.

## Frontend

| Part | Job |
| --- | --- |
| `shared/garage-api.ts` | The only file that calls the API. Reads are tried up to three times, changes once (D-016) |
| `shared/session.ts` | Who is signed in, which pages open for them, and what happens when a session ends |
| `shared/toasts.ts` | Pop-up messages |
| `shared/page-parts.ts`, `shared/switch.ts` | Loading, load problem, pages of a list, and the on/off switch |
| `shared/icons.ts` | The Ant Design icons in use, built in so that none is fetched |
| `sign-in/`, `audit/` | Sign-in form, audit log |
| `garage/` | Floor plan, filters, check-in, check-out with payment, status by hand |
| `history/` | Search and pages of records |
| `payments/` | Prices, payment switch, list of payments |
| `setup/` | Add, rename and delete floors, bays and spots on the plan |

State is held in Angular signals inside each screen. After each change the garage screen reads the data again, so it always shows what the database holds. Screens do not update by themselves when someone else makes a change.

**Look.** Tailwind classes in the templates; colours, type and the floor plan's shared classes in `src/styles.css`; Ant Design's parts and its colours in `src/ant.less`. Components have no style files of their own. A new Ant component needs its style line in `ant.less`.

## API page

`/api-docs` is made from the code, so it cannot fall behind. The guide at the top and the errors every call shares are in `common/Docs.java`. Each call and parameter is described beside its method in the controllers, and each field in the `*Dtos.java` files. A new one without a description fails `ApiDescriptionTests`.

## Demo folder

`build-demo.sh` makes a folder for people who only want to try the application (D-030). `demo/StartDemo.java` starts the API on a free port with a database in memory, serves the built website on port 4200, or another free one, passes API calls on as the Angular development server does, and opens the browser. It listens on 127.0.0.1 only. It is for demonstrations, not for hosting.

## How it would be deployed (Proposal)

1. Put both behind one HTTPS address: Angular's built files from a CDN or web server, `/api` to Spring Boot.
2. Change the database to managed PostgreSQL. Sessions and request counts are in memory, so a second copy needs a shared store first, or company sign-in with tokens.
3. Build once in CI, deploy the same build to staging, then production. Flyway updates the tables at start.
4. Watch `/health`, errors and response times. Go back to the previous build if errors rise.
