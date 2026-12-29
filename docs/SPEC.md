# Specification: Parking Garage Management System

Status: Approved (D-009). Login, roles and audit log added at the architect's request (D-011), with details waiting for approval (D-012 to D-016). Written 29 December 2026 under App build kit 1.3.

Source: the written brief. Items marked **[brief]** are required by it. Everything else is our proposal.

## Purpose and users

A garage owner needs to manage parking spots and track cars as they enter and leave **[brief]**.

- **Attendant:** checks cars in and out, and sees what is free.
- **Garage manager:** the same as an attendant while login is on, until the architect decides what else (Q5).
- **Admin:** sets up floors, bays and spots, switches login on and off, and reads the audit log.
- **Other internal systems:** will call the API later **[brief]**. Not connected in this version.

Business type: B2B, one client with one garage `(inferred)`.

The build session is 2 hours, followed by a 1-hour conversation in which the architect must explain every decision **[brief]**. Small and explainable therefore beats large.

## First version

**In scope**

1. A JSON REST API **[brief]**
2. A web front end that uses only that API **[brief]**
3. Floors, bays and spots: add, list, rename, delete **[brief: "manage"]**
4. Spots: list all with status, list only available, change status **[brief]**
5. Cars: check in to an available spot, check out, both times recorded **[brief]**
6. Parking history, searchable by licence plate
7. Made-up sample data, so the demo starts with a filled garage
8. Automated tests, API documentation page that describes every call, parameter and field, health check
9. Login that can be switched on and off for the whole application, with three roles
10. Audit log while login is on, for the admin
11. Pop-up messages for results and problems

**Out of scope:** adding users, changing passwords and two-factor sign-in, payments and pricing, reservations, several garages, vehicle or spot types, number plate cameras, live screen updates, hosting. How we would add hosting is written down for the conversation.

**API** (all under `/api/v1`)

| Method and path | Does | Main refusals |
| --- | --- | --- |
| GET, POST `/floors` | List, add | 409 name already used |
| PATCH, DELETE `/floors/{id}` | Rename, delete | 409 floor still has bays |
| GET, POST `/floors/{id}/bays` | List, add | 409 name already used on this floor |
| PATCH, DELETE `/bays/{id}` | Rename, delete | 409 bay still has spots |
| GET `/spots?status=&floorId=&bayId=` | List. `status=available` gives only free spots | |
| POST `/bays/{id}/spots` | Add a spot | 409 number already used in this bay |
| GET `/spots/{id}` | One spot | 404 |
| PATCH `/spots/{id}` | Change number or status | 409 a car is parked there |
| DELETE `/spots/{id}` | Delete | 409 occupied, or has parking history |
| POST `/check-ins` | Park a car: plate and spot ID | 409 spot taken, or car already parked |
| POST `/check-outs` | Release a car by plate | 404 car is not parked here |
| GET `/parking-records?plate=&active=` | Current and past parking | |
| GET, POST, DELETE `/session` | Who is signed in and whether login is on, sign in, sign out | 401 wrong name or password, 409 login is off |
| PUT `/login-setting` | Switch login on or off | 403 not an admin, 409 login is always on here |
| GET `/audit-events?username=&action=` | Who did what, newest first | 401 or 403 unless an admin is signed in |
| GET `/health` (outside `/api/v1`) | App and database are working | 503 |

Lists are paginated. Every error has one format (RFC 9457 problem details): a stable code, a plain message and the field at fault. While login is on, any call can also answer 401 (sign in) or 403 (role not allowed, or page out of date). At any time: 429 (too many requests) and 503 (busy, nothing saved), both saying when to try again.

## Journeys

**J1. Set up the garage.** The admin (anyone while login is off) adds a floor, a bay in it and spots in the bay.
- The page explains how to add, rename and delete before anything is chosen.
- Floors, bays and spots can be renamed. A renamed spot keeps its status and history.
- A new spot has a unique ID and is available.
- The same spot number can exist in two bays, but not twice in one bay.
- Deleting a floor with bays, or a bay with spots, is refused with a reason.

**J2. See what is free.** The attendant opens the garage view.
- Every spot shows its floor, bay, number and status, in words as well as colour.
- "Available only" shows no occupied spot.
- Counts of available and occupied spots match the list.

**J3. Check a car in.** The attendant picks an available spot and types a plate.
- The spot becomes occupied, and the record holds the plate, spot ID and check-in time.
- An occupied spot is refused, and nothing changes.
- A plate that is already parked is refused, and the message names its spot.
- If two people take the same spot at the same moment, exactly one succeeds.

**J4. Check a car out.** The attendant finds the car by plate or by spot.
- The spot becomes available, and the check-out time is recorded.
- The record stays in history. Checking out twice is refused and changes nothing.

**J5. Change a spot's status by hand.** For example, a spot is blocked or a car was never registered.
- Available to occupied works without a car on record.
- Occupied to available works only if no checked-in car is there. Otherwise the reply says to check the car out.

**J6. Switch login on and off.**
- Off: every page works without signing in, except the audit log, which is hidden and closed.
- On: every page and call asks for a sign-in, and the server refuses what the role does not allow.
- Anyone can switch it on. Only an admin can switch it off.
- Someone whose session has ended signs in and returns to the page they were on.

**J7. See who did what.** The admin opens the audit log and filters by user or action.
- Every sign-in, failed sign-in, sign-out, refusal, check-in, check-out, status change, plate search, layout change and switch of login is there.
- No entry holds a licence plate or a password.
- A change whose entry cannot be written does not happen.

## Business rules

| Role | May do |
| --- | --- |
| Attendant | See the garage, check in and out, change a spot's status, search history |
| Manager | The same as an attendant at present (D-012) |
| Admin | Also add, rename and delete floors, bays and spots, read the audit log and switch login off |

| Status | Meaning | Who changes it |
| --- | --- | --- |
| Spot: available | Can take a car | Check-out, or by hand |
| Spot: occupied | Holds a car, or was marked by hand | Check-in, or by hand |
| Record: active | Checked in, no check-out time | Check-in |
| Record: closed | Has a check-out time | Check-out. Never reopened |

- One spot holds one car. One car is in one spot. The database enforces both, not only the code.
- Plates are saved in capitals without spaces or hyphens, so "ab 12-cd" and "AB12CD" are the same car. 2 to 12 letters and digits.
- The server sets all times, in UTC. The screen shows local time.
- A check-in or check-out changes the spot and the record together, or not at all.
- A spot with history cannot be deleted, so records never point at nothing.
- **Cancellation:** a wrong check-in is corrected by checking out. **Refunds:** not applicable, no money is taken.

## Targets

| Target | Exercise | If it moved to production (proposal) |
| --- | --- | --- |
| Uptime | Runs on the architect's laptop | 99.5% a month |
| API speed, p95 | 500 ms | 500 ms |
| Main content visible | 2.5 s | 2.5 s |
| Script per page | Under 250 KB compressed | Same |
| Size | 500 spots | 1,000 users, 50 at once `(default)` |
| RPO, RTO (data loss, downtime) | None. Sample data can be recreated | 24 hours, 4 hours |

## Data

| Data | Fields | Sensitivity | Kept for | Who sees it |
| --- | --- | --- | --- | --- |
| Floor | ID, name | Low | Until deleted | Everyone using the app |
| Bay | ID, floor, name | Low | Until deleted | Same |
| Spot | **Spot ID, floor, bay, spot number, status** [brief] | Low | Until deleted | Same |
| Parking record | ID, **licence plate, assigned spot ID, check-in time** [brief], check-out time [brief] | **Personal.** A plate with times shows a person's movements | Proposal: 90 days after check-out. Automatic deletion is not in the exercise | Same. Signed-in people only, while login is on |
| User | User name, password hash, role | **Personal.** The password itself is never stored | Until deleted | Nobody, through the app |
| Audit entry | Time, user name, role, action, which record | **Personal:** what staff did | Proposal: 1 year. No automatic deletion yet | Admin |

Only made-up plates are used in this version.

## Building blocks

| Block | Position |
| --- | --- |
| Error pages | Built in |
| Sign-in, roles, audit trail | Built in, switchable (D-011) |
| Admin console for users, consent with export and deletion | Later, before any real user or connected system |
| Notifications, feature flags, analytics module, language support | Later |
| Customer separation, team management | Later, if there is more than one client |
| Customer API | Needed now. Service accounts for other systems come later |
| Payments, file uploads, B2C blocks | Not applicable |

**Level 3 trigger met:** people compete for the same spot. The standard suggests pessimistic locking. We propose unique rules in the database instead, because they give the same guarantee with less to go wrong. See D-006.

**Event-driven architecture and distributed transactions** are on the standard's "not by default" list. The audit log uses events inside the application (D-014). One database needs no distributed transaction (D-015).

## Analytics

Questions the owner would ask: how full is the garage, when is it busiest, how long do cars stay? The parking records already answer these. No tracking events are built.

## Stack

Chosen by the architect on 29 December 2026 (D-003).

| Part | Choice | Version |
| --- | --- | --- |
| Backend | Java, Spring Boot (web, data, validation, health), Maven | Java 25 LTS, Spring Boot 4.2.1 |
| API documentation | springdoc OpenAPI, with a page to try each call | 3.2.1 |
| Database | H2 in a local file now, PostgreSQL in production. Flyway runs numbered changes | From Spring Boot |
| Frontend | Angular with TypeScript | Angular 22.3.4, Node 26.15.1, TypeScript 6.0.3 |
| Tests | JUnit for the backend, Vitest for the frontend | From Spring Boot, 5.1.2 |

Exact versions are in `backend/pom.xml` and `frontend/package-lock.json`.

**How they connect:** the browser runs Angular, which calls the Spring Boot API with JSON. In development Angular passes `/api` calls to the backend, so no cross-site access is opened.

| | A. Spring Boot and Angular (chosen) | B. Python with FastAPI |
| --- | --- | --- |
| For | Named in the brief (Spring Boot). Common in large organisations. Strict types on both sides. Clear layers to explain | Less code, one process |
| Against | Two applications to run, and more code to write and explain in two hours | Front end harder to grow |
| Exercise cost | $0 | $0 |

**Production and staging, monthly:** about $39: two services at $7, databases at $6 and $19 `(unverified)`, plus storage at $0.30 per GB and a $25 team workspace if wanted. [Render prices](https://render.com/pricing). Java may need a larger service than the smallest one, and a container (Docker), which would need its own decision `(unverified)`. Not included: point-in-time recovery, monitoring, off-site backup, penetration test, legal fees, tax.

## Assumptions

Riskiest first. Accepted with the spec (D-009).

1. Two applications fit in the 2-hour session. If not, layout setup is shown on the API documentation page instead of in Angular.
2. This is an exercise with made-up data, so the reduced process in D-004 is enough. It is never described as production ready.
3. One garage. A second one would need a garage table and a link from each floor.
4. A spot with a checked-in car cannot be marked available by hand. The brief does not cover this case.
5. Marking a spot occupied by hand does not ask for a plate.
6. The attendant chooses the spot. The app does not assign one.
7. Check-out is by plate, because a car can only be in one spot.
8. Deleting is refused rather than cascading, so nothing disappears by surprise.
9. The website works on phones, but there is no phone app.

## Open questions

See `BACKLOG.md`. None block the build.
