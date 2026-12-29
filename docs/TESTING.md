# Testing

Status: current. Last checked in full: 29 December 2026.

`./check.sh` runs everything automatic.

| Suite | Where | Result on 0.5.0 |
| --- | --- | --- |
| API with a real in-memory database: every rule in the spec | `backend/src/test`, 71 tests | Passed |
| Simultaneous requests: 6 cars for one spot, one car for 6 spots, 10 rounds each | `ParkingApiTests` | Passed, exactly one wins each time |
| Roles: every API call as nobody, attendant and admin | `LoginApiTests`. A new call without a role fails the test | Passed |
| Sign-in with real cookies | `SessionCookieTests` | Passed |
| API page: every call, parameter, field and error is described, and nothing is filled in beforehand | `ApiDescriptionTests` | Passed |
| Prices: free time, started hours, daily limit, several days | `PricesTests`, 14 tests | Passed |
| Payments: declined, price gone up, lost answer, failure after the charge, 6 payments at once for 10 rounds, only test cards | `PaymentApiTests`, 15 tests | Passed |
| Garage screen, with payment | `garage.spec.ts`, 15 tests | Passed |
| Payments screen | `payments.spec.ts`, 3 tests | Passed |
| Layout setup screen | `setup.spec.ts`, 7 tests | Passed |
| Pages by role, ended session, retries, pop-ups | `session.spec.ts`, 10 tests | Passed |
| Upgrade of a database already in use | `RemoveManagerRoleTests` for V3: users and history from before are kept. By hand: V2, V3 and V4 on the demo database, nothing else lost | Passed |
| Speed of reads, one user, 49 spots | By hand, 60 calls each to three lists on the architect's Mac: slowest 95% mark 3.7 ms | Stale: measured on 0.3.0. No load test |
| Known flaws, frontend packages | `npm audit` | Passed, none |
| Known flaws, 109 Java packages | OSV database, by hand | Passed, none |
| All journeys in the browser | By hand, in the app's built-in browser | Passed |
| Accessibility | axe 4.14.1 WCAG A and AA rules on every page, by hand | Passed, no failures. Repeated for 0.5.0 on all six pages, with a payment open |
| Phone width, 375 pixels | By hand | Passed on 0.5.0, no sideways scrolling on any page |
| Script per page | Build report: 141 KB on the garage page, at most 196 KB on others, limit 250 KB | Passed |

## The API, checked point by point

| Concern | What the app does | Proof |
| --- | --- | --- |
| Rate limiting | 300 requests a minute per person or address, 5 sign-ins a minute per name. Then 429 with the seconds to wait | `RateLimiterTests`, `RateLimitApiTests` |
| SQL injection | Input is only ever a value, never part of a query | `sqlInInputIsOnlyEverText`, three attacks on searches, filters and names |
| Event-driven architecture | Events inside the application feed the audit log. No message broker: one application, one listener | `theAuditLogSaysWhoDidWhatButNeverThePlate`, D-014 |
| Distributed transactions | None. A change and its audit entry succeed or fail together. A payment is saved first and repeated with the same key | `aFailingAuditEntryUndoesTheCheckIn`, `aFailureAfterTheChargeIsRepairedByTheNextTry`, D-015, D-022 |
| Timeouts | Every wait ends within 5 seconds and nothing is saved | `aWaitThatTakesTooLongEndsAndSavesNothing` |
| Retries | The website repeats reads, never changes. A repeated check-in or check-out is refused, so it has no second effect | `session.spec.ts`, D-016 |
| Error messages | One format with a code and plain words. No input or internals repeated | `everyRefusalHasTheSameShape`, and by hand on screen |

**Do the tests notice a broken rule?** Each protection was removed in a copy, and exactly the matching test failed:

| Removed | Failed test |
| --- | --- |
| Unique rule: one spot per car | `whenOneCarTakesManySpotsAtOnceExactlyOneWins` |
| Unique rule: one car per spot, and the spot version | `whenManyCarsTakeOneSpotAtOnceExactlyOneWins` |
| Refusal to free a spot with a car in it | `statusCanBeChangedByHandUnlessACarIsParked` |
| Setting that keeps plates out of the log | `whenOneCarTakesManySpotsAtOnceExactlyOneWins` |
| Admin needed to delete layout | `everyCallAsksForASignInAndTheRightRole` |
| Audit log closed while login is off | `withLoginOffEverythingWorksExceptTheAuditLog` |
| Page token | `aChangeWithoutThePageTokenIsRefused` |
| New session at sign-in | `signingInReplacesTheSessionAndTheTokenWorksAtOnce` |
| Request limit | `aCallerOverTheLimitIsToldWhenToComeBack` |
| Audit entry in the same transaction | `aFailingAuditEntryUndoesTheCheckIn` |
| Clear answer when the database is busy | `aWaitThatTakesTooLongEndsAndSavesNothing` |
| Same key for a repeated payment | `aLostAnswerIsAskedForAgainWithTheSameKey` and two others |
| Unique rule: one charge per stay | `payingManyTimesAtOnceChargesOnce` |
| Amount compared with the price | `aPriceThatHasGoneUpIsShownBeforeAnythingIsCharged` |
| Limit of the free time | `everyStartedHourCostsUpToTheDailyLimit` |

**Review of 0.5.0:** read twice by its author. Using it by hand found a Pay button below the edge of a small screen and a phone header four rows high, both fixed. The API did not change. No second reviewer has read it.

**Review of 0.4.0:** read twice by its author, for bugs and for security. Using it by hand found faults the tests cannot see, all fixed: dark headings on the dark floor, a pop-up over the pay button, menus lower than 44 pixels. No second reviewer has read it.

**Review of 0.3.0:** read twice by its author, for bugs and for security. Using the API page by hand found two traps, both now covered by a test: a sample that would have renamed a spot, and fields filled in beforehand.

**Review of 0.2.0:** the login change was read twice after it was built, once for bugs and once for security. It found three faults, each now fixed with a test. No second reviewer has read it.

**Not covered:** automatic tests for the history and audit screens, automatic full journeys, other browsers, screen readers, load, PostgreSQL, code coverage, licence and secret scans.

## Which documents a change affects

| Code | Documents |
| --- | --- |
| `db/migration` | DATABASE |
| `payment` | SPEC (rules, J8), ARCHITECTURE, SECURITY_COMPLIANCE |
| `security`, `audit` | SECURITY_COMPLIANCE, SPEC (roles), ARCHITECTURE |
| Controllers and `*Dtos.java` | SPEC (API table), ARCHITECTURE |
| A feature added, removed or given another priority | PRD, SPEC |
| Services | SPEC (business rules) |
| `frontend/src` | ARCHITECTURE, DESIGN_SYSTEM |
| `application.properties` | ARCHITECTURE, SECURITY_COMPLIANCE |
