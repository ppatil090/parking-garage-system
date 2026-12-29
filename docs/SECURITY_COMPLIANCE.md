# Security and compliance

Status: Approved with the spec (D-009). Written 29 December 2026.

## What is worth protecting

1. **Licence plates with times.** They show where a person was and when.
2. **Correct occupancy.** Wrong data sends drivers to full spots or loses a car.
3. **Availability.** If the app stops, the entrance stops.

## Threats

| Who and how | Exercise version | Before production | What remains |
| --- | --- | --- | --- |
| Anyone on the network calls the API | Listens only on this laptop | Sign-in for people, service accounts with limited scopes for other systems, HTTPS | A stolen account, limited by two-factor sign-in |
| An attendant looks up a person's movements | Made-up plates only | Roles, audit trail of plate searches, 90-day deletion | Misuse by someone with a valid reason to look |
| An attendant hides a car by freeing its spot | Refused while a car is checked in (D-005) | Audit trail of manual changes | Collusion |
| SQL injection through a plate or name | Database queries never include raw input. Plates allow only letters and digits | Same, plus security scan | Low |
| Script planted in a floor or bay name (XSS) | Shown as text, never as HTML. Content security policy | Same | Low |
| Another website calls the API from a user's browser | No cross-site access is allowed. JSON only | Same, plus CSRF protection with cookie sign-in | Low |
| Two people take one spot | Unique database rules (D-006) | Same | None known |
| A flood of requests | Not covered | Rate limits, firewall, DDoS protection from hosting | Large attacks |
| Plates leak through logs | Plates are not logged. Current limit: a plate search puts the plate in the web address, so access logs leave out the query | Search by POST, or redaction at the hosting provider | Low |
| Errors reveal internals | One error format, no internal detail | Same | Low |
| A poisoned package | Few packages, exact versions with a lock file | Scans on every change, parts list per release | New, unknown flaws |

## Where the current defences are

| Defence | Where | Checked |
| --- | --- | --- |
| Reachable from this computer only | `application.properties`, `server.address` | By hand |
| Input rules | `LayoutDtos.java`, `ParkingDtos.java` | Tests |
| No raw input in queries | Repositories use named values only | By reading |
| Names shown as text; only our own scripts run | Angular templates; policy in `frontend/src/index.html` | By reading |
| Other websites refused | No cross-site headers; JSON only (415 otherwise) | By hand |
| Plates kept out of logs | `application.properties`, `logging.level.org.hibernate.orm.jdbc.error` | Tests |
| Lists limited to 500 rows | `PageResponse.java` | By hand |

The policy in `index.html` allows inline styles and `ws:` for Angular's development server. Tighten both when it is hosted.

## What to say about security in production

In order: (1) OAuth 2.0 sign-in through the company's identity provider, with short-lived tokens; (2) roles for attendant and manager, and a separate narrow scope for each connected system; (3) HTTPS and an API gateway if the company already runs one; (4) rate limits; (5) an audit trail; (6) encrypted PostgreSQL with backups and a restore drill; (7) scans on every change and an outside penetration test.

Target: OWASP ASVS Level 2.

## Laws, for legal to confirm

None apply to made-up data. With real plates, privacy law depends on the country, for example the DPDP Act in India, GDPR in the EU, and state privacy laws in the US `(unverified)`.
