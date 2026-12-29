# Security and compliance

Status: Approved with the spec (D-009). Login, roles, audit log and limits added in 0.2.0 and approved with the merge of 0.3.0. Last checked in full: 29 December 2026.

## What is worth protecting

1. **Licence plates with times.** They show where a person was and when.
2. **Correct occupancy.** Wrong data sends drivers to full spots or loses a car.
3. **Availability.** If the app stops, the entrance stops.

## Threats

| Who and how | Exercise version | Before production | What remains |
| --- | --- | --- | --- |
| Anyone on the network calls the API | Listens only on this laptop. Sign-in and roles when login is on (D-011) | Login always on, company sign-in for people, service accounts with limited scopes for other systems, HTTPS | A stolen account, limited by two-factor sign-in |
| An attendant looks up a person's movements | Made-up plates only. Each plate search is in the audit log | 90-day deletion | Misuse by someone with a valid reason to look |
| An attendant hides a car by freeing its spot | Refused while a car is checked in (D-005). Manual changes are in the audit log | Same | Collusion |
| SQL injection through a plate or name | Database queries never include raw input. Plates allow only letters and digits | Same, plus security scan | Low |
| Script planted in a floor or bay name (XSS) | Shown as text, never as HTML. Content security policy | Same | Low |
| Another website calls the API from a user's browser | No cross-site access is allowed. JSON only. While login is on, each change needs a page token and the cookie is SameSite=Strict | Same | Low |
| Someone guesses a password | 5 tries a minute per user name, the same answer for a wrong name | Two-factor sign-in, alerts | Someone can block another person's sign-in for a minute by guessing |
| Someone switches login off | Only an admin can, and it is recorded | `app.login.always-on=true` | None |
| A stranger switches login on | Possible while it is off. It locks people out until they sign in | Same setting | None |
| Someone changes the audit log | The app can only add and read entries | A database user without rights to change it, and a copy elsewhere | A database administrator |
| Two people take one spot | Unique database rules (D-006) | Same | None known |
| A flood of requests | 300 a minute per person or address | Shared counter for several servers, firewall, DDoS protection from hosting | Large attacks |
| Plates leak through logs | Plates are not logged. Current limit: a plate search puts the plate in the web address, so access logs leave out the query | Search by POST, or redaction at the hosting provider | Low |
| Errors reveal internals | One error format, no internal detail | Same | Low |
| A poisoned package | Few packages, exact versions with a lock file | Scans on every change, parts list per release | New, unknown flaws |

## Where the current defences are

| Defence | Where | Checked |
| --- | --- | --- |
| Reachable from this computer only | `application.properties`, `server.address` | By hand |
| Input rules | `LayoutDtos.java`, `ParkingDtos.java` | Tests |
| No raw input in queries | Repositories and `LoginSwitch.java` use named values only | Tests with three attacks, and by reading |
| Role checked on every call; a call without a rule needs an admin | `security/SecurityConfig.java` | Tests go through every call and role |
| Passwords stored as Argon2id | `SecurityConfig.passwords` | By reading |
| New session at sign-in; cookie hidden from scripts | `SecurityConfig.atSignIn`, `application.properties` | Test over real HTTP |
| Page token (CSRF) while login is on | `SecurityConfig.rules` | Test |
| Request and sign-in limits | `security/RateLimiter.java` | Tests |
| Every wait ends | `application.properties` | Test with a locked row |
| Who did what | `audit/AuditTrail.java` | Tests |
| Names shown as text; only our own scripts run | Angular templates; policy in `frontend/src/index.html` | By reading |
| Other websites refused | No cross-site headers; JSON only (415 otherwise) | By hand |
| Plates kept out of logs | `application.properties`, `logging.level.org.hibernate.orm.jdbc.error` | Tests |
| Lists limited to 500 rows | `PageResponse.java` | By hand |

**Before any real use of login:** set `app.login.always-on=true`, `app.sample-users=false` and the cookie to `secure`. The sample password is in the project's settings on purpose, because the accounts are made up. The API documentation page stays open to everyone while login is on.

The policy in `index.html` allows inline styles and `ws:` for Angular's development server. Tighten both when it is hosted.

## What to say about security in production

In order: (1) replace our own accounts with OAuth 2.0 sign-in through the company's identity provider, with short-lived tokens; (2) roles for attendant and admin, and a separate narrow scope for each connected system; (3) HTTPS and an API gateway if the company already runs one; (4) rate limits shared by all servers; (5) the audit trail copied to a separate store; (6) encrypted PostgreSQL with backups and a restore drill; (7) scans on every change and an outside penetration test.

Target: OWASP ASVS Level 2.

## Laws, for legal to confirm

None apply to made-up data. With real plates, privacy law depends on the country, for example the DPDP Act in India, GDPR in the EU, and state privacy laws in the US `(unverified)`.
