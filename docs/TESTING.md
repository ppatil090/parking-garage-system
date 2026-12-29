# Testing

Status: current. Last checked in full: 29 December 2026.

`./check.sh` runs everything automatic.

| Suite | Where | Result on 0.1.0 |
| --- | --- | --- |
| API with a real in-memory database: every rule in the spec | `backend/src/test`, 19 tests | Passed |
| Simultaneous requests: 6 cars for one spot, one car for 6 spots, 10 rounds each | `ParkingApiTests` | Passed, exactly one wins each time |
| Garage screen | `garage.spec.ts`, 8 tests | Passed |
| Known flaws, frontend packages | `npm audit` | Passed, none |
| Known flaws, 102 Java packages | OSV database, by hand | Passed, none |
| All journeys in the browser | By hand, in the app's built-in browser | Passed |
| Accessibility | axe 4.14.1 WCAG A and AA rules on all three pages, by hand | Passed, no failures |
| Phone width, 375 pixels | By hand | Passed, no sideways scrolling |

**Do the tests notice a broken rule?** Each protection was removed in a copy, and exactly the matching test failed:

| Removed | Failed test |
| --- | --- |
| Unique rule: one spot per car | `whenOneCarTakesManySpotsAtOnceExactlyOneWins` |
| Unique rule: one car per spot, and the spot version | `whenManyCarsTakeOneSpotAtOnceExactlyOneWins` |
| Refusal to free a spot with a car in it | `statusCanBeChangedByHandUnlessACarIsParked` |
| Setting that keeps plates out of the log | `whenOneCarTakesManySpotsAtOnceExactlyOneWins` |

**Not covered:** automatic tests for the history and setup screens, automatic full journeys, other browsers, screen readers, load, PostgreSQL, code coverage, licence and secret scans.

## Which documents a change affects

| Code | Documents |
| --- | --- |
| `db/migration` | DATABASE |
| Controllers and `*Dtos.java` | SPEC (API table), ARCHITECTURE |
| Services | SPEC (business rules) |
| `frontend/src` | ARCHITECTURE, DESIGN_SYSTEM |
| `application.properties` | ARCHITECTURE, SECURITY_COMPLIANCE |
