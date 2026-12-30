# Going live

Status: the readings are current, the plan is a Proposal. Checked against version 0.6.0: 30 December 2026.

**The application does what the brief asks, but it is not ready for real plates or real money.** None of the 16 release checks is fully passed yet.

## Why not yet

| Why | What it needs |
| --- | --- |
| The application has only run on one computer. Its tests also run on GitHub | A test site on a real server, with PostgreSQL |
| Login can be switched off | Company sign-in, always on |
| Only our own AI agents have attacked it | A penetration test by outside people |
| No backup has been restored, and there are no alerts | Backups, monitoring and a named person on call |

## The 16 release checks

From section 4 of [STANDARD.md](STANDARD.md). This is an early reading by the build team, not a formal release review.

| Passed | Partly met | Not started |
| --- | --- | --- |
| 0 | 6 | 10 |

| Check | Reading |
| --- | --- |
| 1. Architecture and code | Partly met |
| 2. Product acceptance | Not started |
| 3. Quality | Partly met |
| 4. Security | Partly met |
| 5. Penetration test | Not started |
| 6. Performance | Partly met |
| 7. Recovery | Not started |
| 8. Reliability | Partly met |
| 9. Release control | Not started |
| 10. Monitoring | Not started |
| 11. Analytics | Not started |
| 12. Operations | Not started |
| 13. Rebuildable | Not started |
| 14. Legal and privacy | Not started |
| 15. Accessibility | Partly met |
| 16. Suppliers and accounts | Not started |

Most of the ten need a hosted system first: nobody can rehearse a restore without one. **The rule:** no real plates or money until every check has evidence, or a written exception with an owner and an end date.

## The order of work (Proposal)

```mermaid
flowchart LR
    ground["1. Ground<br/>A protected main branch,<br/>a test site on PostgreSQL"] --> safe["2. Safe for people<br/>Company sign-in, HTTPS,<br/>deletion after 90 days"]
    safe --> proven["3. Proven<br/>Real load test, a restore,<br/>an outside penetration test"]
    proven --> live["4. Live, slowly<br/>One garage first,<br/>alerts, someone on call"]
```

| Stage | It ends when |
| --- | --- |
| 1. Ground | All tests pass on PostgreSQL |
| 2. Safe for people | The demo switch is gone and login is always on |
| 3. Proven | All 16 checks have evidence |
| 4. Live, slowly | A person signs the release |

There are no dates, because key answers are missing: which country, whose sign-in, one garage or several, which payment provider, and how long to keep plates.

## How it would grow (Proposal)

One step at a time, and only when a measurement asks for it. Only the first step exists today.

| Step | What is added | When |
| --- | --- | --- |
| 1. One server | Fast queries, indexes and limits. 200 users at once, tested on one Mac | Today |
| 2. Several servers | Sessions and request counts move to a shared store, then servers are added | One server is too busy, or must never be down |
| 3. A stronger database | A bigger machine, read copies, old history split off | The database is the slowest part, after tuning |
| 4. Several garages | Every record belongs to a garage, with tests that keep them apart | A second garage signs up |
| 5. Connected systems | The events that already exist go to a message broker | Barriers, signs or billing must react |

**Why it can grow:** the main rule lives in the database, not in one server's memory, so it still holds with several servers.

The hosting picture is in [DIAGRAMS.md](DIAGRAMS.md#9-how-it-would-be-hosted-proposal), and the open work is in [BACKLOG.md](BACKLOG.md).
