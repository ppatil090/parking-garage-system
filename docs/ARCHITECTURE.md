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

Entities never leave the service. The JSON shapes are separate records in `LayoutDtos.java` and `ParkingDtos.java`, so the tables can change without breaking callers.

`layout` and `parking` know each other: a check-in changes a spot, and a spot asks whether a car is parked in it (`LayoutService.changeSpot`). That is acceptable in one small application. Splitting them would need an interface between the two.

**Check-in, step by step** (`ParkingService.checkIn`): find the spot, refuse if the car is already parked, refuse if the spot is occupied, mark the spot occupied, save the record. If two requests pass the checks together, the spot's version number or a unique rule stops the second one, everything it did is undone, and the caller gets a 409.

**Errors** (`common/ApiExceptionHandler.java`): every refusal has the RFC 9457 shape with a `code`, a `detail` in plain words, and `errors` for input fields. Unexpected errors are logged and answered without internal detail.

**Settings** (`application.properties`): `app.sample-data` fills an empty database, `spring.datasource.*` chooses the database, `server.address` keeps the API on this computer. No secrets exist.

## Frontend

| Part | Job |
| --- | --- |
| `shared/garage-api.ts` | The only file that calls the API. 10-second limit on each call |
| `garage/` | Floor plan, filters, check-in, check-out, status by hand |
| `history/` | Search and pages of records |
| `setup/` | Floors, bays and spots |

State is held in Angular signals inside each screen. After each change the garage screen reads the data again, so it always shows what the database holds. Screens do not update by themselves when someone else makes a change.

Changing a spot's number is possible in the API but has no button yet.

## How it would be deployed (Proposal)

1. Put both behind one HTTPS address: Angular's built files from a CDN or web server, `/api` to Spring Boot.
2. Change the database to managed PostgreSQL. The API keeps no user state, so more copies can run side by side.
3. Build once in CI, deploy the same build to staging, then production. Flyway updates the tables at start.
4. Watch `/health`, errors and response times. Go back to the previous build if errors rise.
