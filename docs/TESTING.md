# Testing

Status: current. Last checked in full: 29 December 2026.

**In short:** 197 automatic tests pass on 0.6.0. When 15 protections and six fixes were removed on purpose, each in a copy, the matching test failed every time. Under load and attack, no spot was booked twice and no critical or high problem was found. Four medium problems were found and fixed.

| Read about | |
| --- | --- |
| What the tests cover | [The 197 tests by area](#the-197-tests-by-area) |
| Load and attacks | [Results of 0.6.0](#load-attack-and-penetration-tests-of-060) |
| Do the tests notice a broken rule? | [The removed protections](#do-the-tests-notice-a-broken-rule) |
| What was not tested | [Not covered](#not-covered) |

## Every suite

`./check.sh` runs everything automatic on a Mac. GitHub runs the same checks for every change, on Linux (D-032): [see the runs](https://github.com/ppatil090/parking-garage-system/actions/workflows/tests.yml). The steps are in [tests.yml](../.github/workflows/tests.yml).

| Suite | Where | Result on 0.6.0 |
| --- | --- | --- |
| API with a real in-memory database: every rule in the spec | `backend/src/test`, 162 tests | Passed |
| Simultaneous requests: 6 cars for one spot, one car for 6 spots, 10 rounds each | `ParkingApiTests` | Passed, exactly one wins each time |
| Roles: every API call as nobody, attendant and admin | `LoginApiTests`. A new call without a role fails the test | Passed |
| Sign-in with real cookies | `SessionCookieTests` | Passed |
| API page: every call, parameter, field and error is described, and nothing is filled in beforehand | `ApiDescriptionTests` | Passed |
| Prices: free time, started hours, daily limit, several days | `PricesTests`, 14 tests | Passed |
| Payments: declined, price gone up, lost answer, failure after the charge, 6 payments at once for 10 rounds, only test cards | `PaymentApiTests`, 15 tests | Passed |
| Input rules and strange requests, partly over real HTTP | `InputRulesApiTests`, `RawRequestTests`, `ApiExceptionHandlerTests` | Passed |
| A crowd of sign-ins | `SignInLoadTests` | Passed |
| Garage screen, with payment | `garage.spec.ts`, 15 tests | Passed |
| Payments screen | `payments.spec.ts`, 3 tests | Passed |
| Layout setup screen | `setup.spec.ts`, 7 tests | Passed |
| Pages by role, ended session, retries, pop-ups | `session.spec.ts`, 10 tests | Passed |
| Upgrade of a database already in use | `RemoveManagerRoleTests` for V3: users and history from before are kept. By hand: V2, V3 and V4 on the demo database, nothing else lost | Passed |
| Load, up to 200 users | By hand, see below | Passed on the architect's Mac. Not tested on a server |
| Known flaws, frontend packages | `npm audit` | Passed, none |
| Known flaws, 97 Java packages in the built app | OSV database, by hand | Passed, none |
| All journeys in the browser | By hand, in the app's built-in browser | Passed |
| Accessibility | axe 4.14.1 WCAG A and AA rules on every page, by hand | Passed, no failures. Repeated for 0.5.0 on all six pages, with a payment open |
| Phone width, 375 pixels | By hand | Passed on 0.5.0, no sideways scrolling on any page |
| Script per page | Build report: 141 KB on the garage page, at most 196 KB on others, limit 250 KB | Passed |

## The 197 tests by area

Counted from the test reports of 0.6.0.

| Area | Tests | Where |
| --- | --- | --- |
| Strange or wrong input | 87 | `InputRulesApiTests` 56, `RawRequestTests` 30, `ApiExceptionHandlerTests` 1 |
| Website screens | 35 | `garage.spec.ts` 15, `session.spec.ts` 10, `setup.spec.ts` 7, `payments.spec.ts` 3 |
| Payments and prices | 29 | `PaymentApiTests` 15, `PricesTests` 14 |
| Parking and layout | 19 | `ParkingApiTests` 11, `LayoutApiTests` 8 |
| Login and roles | 15 | `LoginApiTests` 12, `AlwaysOnTests`, `SessionCookieTests` and `SignInLoadTests` 1 each |
| Limits and failures | 8 | `ResilienceApiTests` 4, `RateLimiterTests` 3, `RateLimitApiTests` 1 |
| API page, upgrade, sample data | 4 | `ApiDescriptionTests` 2, `RemoveManagerRoleTests` 1, `SampleDataTests` 1 |

## Load, attack and penetration tests of 0.6.0

Done on 29 December 2026 by AI agents on throwaway copies of the app: one for load, one for injection and cross-site attacks, one for access and payments. A fourth fixed what they found, a fifth reviewed and corrected the fixes. The lead then repeated the load runs and the main attacks on the final build. **This is not an independent penetration test,** which production still needs.

**Load.** 500 spots, database in a file, no pause between requests, request limit lifted, load made on the same Mac. Target: 95% within 500 ms, under 1% failed.

| Run | 95% within, before | After | Failed, before | After |
| --- | --- | --- | --- | --- |
| 50 users, short history | 86 ms | 28 ms | 0 | 0 |
| 50 users, 157,000 to 170,000 records | 971 ms | 104 ms | 0 | 0 |
| 200 users, 157,000 to 170,000 records | 3,795 ms | 365 ms | 5.5% | 0 |
| 50 users fighting for 5 spots with 8 cars, payments on | | 10 ms | | 0 of 229,154 |

The runs before and after used similar data, not the same data. After every fight: no spot with two cars, no car in two spots, no stay charged twice.

**Attacks.** About 1,700 SQL injection attempts, 60 forged changes, planted scripts, every call with every role, about 36 ways around the address rules, 10 payments at once, cheating on amounts, stolen and old sessions: all refused or harmless.

**Found and fixed.** None critical or high.

| Level | Found | Proof of the fix |
| --- | --- | --- |
| Medium | Any host name was answered (D-027) | `anyOtherHostNameIsRefused` |
| Medium | A broken plate search wrote the plate to the log (D-028) | `aBrokenPlateSearchNeverReachesTheLog` |
| Medium | Lists slowed down with a long history | Load runs above. No automatic speed test |
| Medium | 50 sign-ins at once used up 512 MB (D-029) | `SignInLoadTests` |
| Low | Bad input answered 500 or was quietly changed, invisible names, YAML accepted, uneven error shape | `InputRulesApiTests`, `RawRequestTests` |
| Low | Rare deadlock at check-out | Load runs: 0 in 751,700 requests. No automatic test |

**Known and left:** three small points under Debt in BACKLOG.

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

## Do the tests notice a broken rule?

Each protection was removed in a copy, and exactly the matching test failed:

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
| 0.6.0: host names, two log rules, the sign-in limit, the list of parked cars and its total | The matching test each time |
| Limit of the free time | `everyStartedHourCostsUpToTheDailyLimit` |

**Does the run on GitHub notice one too?** On 30 December 2026, two rules were removed on a trial branch: one spot per car in the database, and the second try after a lost answer on the website. Both halves of the run failed, and only the two matching tests: `whenOneCarTakesManySpotsAtOnceExactlyOneWins` and "tries reading again when the service is away for a moment". On main, all 197 passed. The trial branch is deleted.

## Reviews of each version

**0.6.0:** reviewed by a separate agent, which corrected five points, and read by the lead.

**0.5.0:** read twice by its author. Using it by hand found a Pay button below the edge of a small screen and a phone header four rows high, both fixed. The API did not change. No second reviewer has read it.

**0.4.0:** read twice by its author, for bugs and for security. Using it by hand found faults the tests cannot see, all fixed: dark headings on the dark floor, a pop-up over the pay button, menus lower than 44 pixels. No second reviewer has read it.

**0.3.0:** read twice by its author, for bugs and for security. Using the API page by hand found two traps, both now covered by a test: a sample that would have renamed a spot, and fields filled in beforehand.

**0.2.0:** the login change was read twice after it was built, once for bugs and once for security. It found three faults, each now fixed with a test. No second reviewer has read it.

## Not covered

Automatic tests for the history and audit screens, automatic full journeys, other browsers, screen readers, load on a server or for more than a minute, PostgreSQL, code coverage, licence and secret scans.

## Which documents a change affects

| Code | Documents |
| --- | --- |
| `db/migration` | DATABASE, DIAGRAMS |
| `payment` | SPEC (rules, J8), ARCHITECTURE, DIAGRAMS, SECURITY_COMPLIANCE |
| `security`, `audit` | SECURITY_COMPLIANCE, SPEC (roles), ARCHITECTURE, DIAGRAMS |
| Controllers and `*Dtos.java` | SPEC (API table), API, ARCHITECTURE |
| A feature added, removed or given another priority | PRD, SPEC |
| Services | SPEC (business rules) |
| `frontend/src` | ARCHITECTURE, DESIGN_SYSTEM |
| `application.properties` | ARCHITECTURE, SECURITY_COMPLIANCE |
