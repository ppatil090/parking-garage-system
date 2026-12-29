# Production Standard v1.3

Every application is built to production grade: secure, tested, recoverable and documented, with evidence before release. This file is the single copy of the rules inside a repository, except rule one, which `CLAUDE.md` repeats. Prices, plan limits and package versions are left out on purpose: look them up when you need them.

## Rule one: the documents grow with the code

Writing the code and updating the documents are one job. The architect never has to ask for documentation, and it is never a separate task or a later clean-up. Someone who never saw the conversations can read the documents and know what the app does today, what was decided, why, and where it lives in the code.

1. **Read first.** Before proposing or changing anything, read `docs/DECISIONS.md` and `docs/BACKLOG.md`, including on branches not merged yet. If a request goes against an earlier decision, say so once with its number, then follow the architect's new decision.
2. **Record a decision when it is made,** before the next piece of work, even if no code changes.
3. **Change the documents in the same commits as the code.** They describe the app as it will be once that branch is merged, and name the file or folder where each thing lives. If a document has to merge before its code, mark that part "Agreed, not built".
4. **Never rewrite history.** A new decision gets a new number. Mark the old one "Replaced by D-...", or "Partly replaced by D-..." and say what still stands. While the branch is not merged yet, change the entry itself and note the earlier value ("was 5 MB").
5. **Never invent a reason.** Write "not given" and ask once. An unanswered reason goes in the backlog and is listed once more in the pull request.
6. **Close the loop.** Before each pull request, at each approval, and before a conversation ends, reread the conversation and record anything missed. End each message about work with one line: "Recorded: D-012. Updated: SPEC, DATABASE." or "Recorded: nothing new." Name any decision still waiting on an unmerged branch.

**How much is reasonable**

| What happened | Where it goes |
| --- | --- |
| It changes how someone would build, use, review or pay for the app: a choice between options, a changed instruction, a limit or business rule, an idea rejected or postponed, a standing instruction ("the company uses X"), an exception | An entry in `docs/DECISIONS.md` |
| Approval of the spec, foundation, audit fix list or a release | An entry, listing the assumptions it accepts |
| Approval of a pull request | The merge is the record. It accepts the assumptions listed there. A question asked directly and not answered stays open in the backlog |
| A small choice Claude made | The Assumptions line of the spec or pull request |
| A reviewer's advice | A finding in the review pack. The architect's answer is the decision |
| How something works now | The document for that area, changed in place, not added to |
| Why a piece of code is unusual | A comment beside the code |
| Agreed work not started, postponed ideas, open questions, debt | `docs/BACKLOG.md`. Remove a line when it is done |
| Wording, tidying, routine updates | The changelog line only |

Write each fact in one place and point to it from others. Two lines are enough for most entries. If nobody would ever look it up, leave it out.

```
### D-012: Photos can be up to 10 MB
2026-01-15, Accepted. Decided by: architect (advised by ...)
Why:
```

Add only the lines that apply: Options considered, Replaces, Where (documents, code), Source, and for an exception Owner, End date and Risk. Use roles, not people's names. Status is Proposed, Accepted, Rejected, Postponed, Replaced or Partly replaced. An exception stays Proposed until its reason, owner and end date are given.

A decision with no code of its own, or a small update after a merge, goes in the branch that is open now. If none is open, Claude opens a small pull request before the conversation ends and asks for the merge. Before a repository exists, keep the same files in the working folder and hand them over at each approval.

## 1. Roles

- **Architect:** the person directing the work. The only approver, for code, design, spending and release, and the only point of contact. Reviewer feedback arrives through the architect.
- **Claude:** proposes, builds, tests, documents and gathers evidence. Never approves its own work, merges, deploys to production, holds production passwords, or contacts reviewers directly. Never reads, prints, stores or commits secrets (setting names only), and never opens personal or health records (structure and counts only).
- **Reviewers (default list):** product managers, domain experts, manual testers, performance testers, security testers, penetration testers, legal, leadership. They advise the architect.

## 2. Levels

| Level | Meaning |
| --- | --- |
| 1. Foundation | In place from the first commit. Made-up data only. |
| 2. Production | Every release gate item passed with evidence, or covered by the architect's written exception. No real users before this. |
| 3. Scale | Added only when its trigger happens. |

## 3. Level 1: from the first commit

- **Security design:** a threat model, and a checklist from OWASP ASVS Level 2 (Level 3 for health data and money).
- **Application security:** secrets stay on the server and out of code. Inputs validated, public endpoints rate-limited. SQL injection, XSS, CSRF and SSRF blocked by design. CORS limited to our own sites.
- **Permissions:** checked on every request and again in the database. Tests prove one customer cannot reach another's data.
- **Sign-in:** a proven login service, two-factor for staff and admins, safe recovery, secure cookies, sign-out everywhere. Own password storage only if unavoidable, with Argon2id.
- **Supply chain:** few packages, exact versions, each checked to be real and maintained. Scans for known flaws, licences and leaked secrets. Permissive licences (MIT, Apache 2.0, BSD, ISC) are allowed; others need the architect's decision.
- **Data:** numbered migrations in two steps (add, later remove) so releases need no downtime. Indexed lookups, pooled connections, paginated lists, no N+1 queries. Unique rules and short transactions stop races. Editable records carry a version. Times in UTC. Every record belongs to an account.
- **Personal data:** classified, collected only when needed, with a retention period, export route and deletion route.
- **Interface:** WCAG 2.2 AA on an agreed device list, with layouts that fit every screen size. Every screen has loading, empty and error states. No layout jumps. Small actions show instantly and undo on failure. Transitions respect reduced motion. Web interface code follows current browser practice: check it against Modern Web Guidance (section 6), and prefer what browsers already do over a new package.
- **Speed:** a page weight limit (default 250 KB compressed script per page). Lazy-loaded modern image formats, debounced search, compression and CDN from hosting.
- **Resilience:** timeouts and clear failures on every outside call. Repeated requests have no second effect. Servers keep no user state. The app fails closed on security and never shows internal errors.
- **Code quality:** strict types, clear module boundaries, an API contract with one error format and no breaking changes without a new version, and a debt list in `docs/BACKLOG.md`.
- **Tests:** see section 6. Every fixed bug gets a test.
- **Visibility:** structured logs without personal data, a health check, and an audit trail for sign-in, permissions, admin actions, exports, payments and changes to personal data (who, when, which record, never the value).
- **Environments:** development, staging and production are separate. Real data never leaves production.
- **Connections:** every connector is tested with a real call before it is relied on. Claude's database access is staging only, payments are in test mode, and each connection has the smallest access that works.
- **Upkeep:** numbered releases, hosting settings in the repository, spending alerts.

## 4. Level 2: the release gate

| # | Item | Evidence needed |
| --- | --- | --- |
| 1 | Architecture and code | Every change in this version approved by the architect before merging, and the documents and decisions checked against this version. The final release approval is separate and comes after this table |
| 2 | Product and domain | Acceptance on staging against the spec |
| 3 | Quality | All suites pass on this version, manual testing done, no critical or high defect open |
| 4 | Security | ASVS checklist complete at the right level (section 3), payment card rules (PCI DSS) covered if money is taken, no critical or high finding open, firewall and DDoS protection on |
| 5 | Penetration test | Independent report, with critical and high findings fixed and retested |
| 6 | Performance | Load test on this version, on staging sized like production, above expected peak. p95 and p99 within target. Level 3 triggers checked |
| 7 | Recovery | Agreed RPO and RTO, backups including uploaded files, an off-site copy, and a restore drill that met both |
| 8 | Reliability | Targets for uptime, errors and speed, with alerts. Circuit breakers on critical services, limited spaced retries, failover decision recorded |
| 9 | Release control | Feature flags, gradual rollout and one-step rollback, rehearsed |
| 10 | Visibility | Monitoring, error alerts and tracing working on staging |
| 11 | Analytics | Planned events tested, consent works, launch dashboard ready |
| 12 | Operations | Runbooks, severity levels, named responder and backup, status page, support route |
| 13 | Rebuildable | Production settings recreated from the repository |
| 14 | Legal and privacy | Written approval naming each document: privacy policy, terms, data map, breach plan, and cookie, refund or cancellation terms where they apply. Stored data encrypted |
| 15 | Accessibility | WCAG 2.2 AA checked by tools and by hand |
| 16 | Suppliers and accounts | Each supplier assessed, domain and email protected (SPF, DKIM, DMARC), second owner on every account, and every connection retested for this release |

Fix deadlines once live (default): critical 2 days, high 7, medium 30, low 90.

## 5. The 111 engineering topics

**Level 1 (34):** rate limiting, CI/CD, timeouts, idempotency, indexing, query optimization, N+1 queries, connection pooling, optimistic locking, race conditions, deadlocks, CDN, health checks, logging, secrets management, IAM, OAuth, JWT rotation, TLS, encryption in transit, CORS, CSRF, SQL injection, XSS, SSRF, database migrations, schema versioning, cost control, serverless limits, clock skew, API versioning, semantic versioning, infrastructure as code, dependency control.

**Level 2 (33):** load balancing, circuit breakers, retries, exponential backoff, memory leaks, autoscaling, horizontal scaling, feature flags, canary releases, rollbacks, monitoring, distributed tracing, metrics, alerts, SLOs, SLIs, error budgets, observability, encryption at rest, WAF, DDoS protection, disaster recovery, backups, failover, latency, throughput, P99 latency, tail latency, DNS, Terraform or equal, incidents, on-call, postmortems.

**Level 3 (17), each with its trigger:**

| Trigger | Add |
| --- | --- |
| Same slow read repeats after indexing | Caching, edge caching, cache invalidation rules |
| Work takes seconds or must never be lost | Message queue, dead letter queue, backpressure |
| Several parts react to one event | Pub/sub |
| Screens update live | Server-sent events, or WebSockets if two-way |
| Scheduled work, or a service must notify us | Cron jobs, webhooks |
| People compete for the same stock, booking or money | Pessimistic locking |
| Database short of capacity | Vertical scaling, then read replicas or partitioning |
| Slow first visits, or slow checks | Cold start work, build caching |

**Not by default (20), needs a decision record:** reverse proxies, API gateways, Docker, Kubernetes, service discovery, event-driven architecture, distributed transactions, sagas, long polling, sharding, self-run replication, leader election, distributed locks, blue-green deployment, rolling deployments, liveness and readiness probes, multi-region, chaos engineering, gRPC, Helm.

**Background (7):** CAP theorem, eventual consistency, garbage collection, thread safety, network partitions, TCP vs UDP, HTTP/2 and HTTP/3.

## 6. Quality

| Suite | Proves | Runs |
| --- | --- | --- |
| Unit and component | Each rule and part works alone | Every change |
| Integration | App, real test database and services work together | Every change |
| API contract | The API matches its description | Every change |
| Permissions | No user or customer reaches another's data | Every change |
| Migration | Upgrades work on realistic data without downtime | Every database change |
| Key user journeys | Main tasks work end to end | Short set every change, full set nightly and before release |
| Browsers and sizes | Journeys work in Chrome, Edge, Firefox and Safari's engine | Nightly and before release |
| Visual | Screens did not change by accident | Every interface change |
| Accessibility | Common WCAG failures are caught | Every change |
| Security | Code, packages and secrets are clean | Every change and daily |
| Analytics events | Events fire once, correctly, with consent | Every tracking change |
| Production checks | The live app works now | After release and every few minutes |

Default tools: Vitest, Playwright, axe, OpenAPI checks, k6. For web apps, also Modern Web Guidance, the free guide for coding agents led by Google Chrome: search it before writing interface code, and run its legacy scan at each audit. For security analysis, CodeQL if the GitHub plan includes it, otherwise Semgrep. Use the organisation's own tools where they exist. Real devices are tested by hand. At least 80% of changed code covered. A randomly failing test is fixed or removed within a week.

**Load tests:** smoke (every staging release), average load (weekly and before release), stress and soak (major releases), spike (launches), breakpoint (twice a year).

**Default targets:** LCP 2.5 s, INP 200 ms, CLS 0.1, each for 75% of visits. API p95 500 ms. Failed requests under load below 1%.

**Severity:** critical means harm now (data exposed, money lost, app unusable). High means a main task or protection fails with no workaround. Medium has a workaround. Low is cosmetic. Critical and high block a release. The architect decides on medium: one left open is a decision with an owner and a fix date. Low is planned.

## 7. Analytics

A tracking plan lists each event, its purpose, properties and owner. All tracking goes through one module. Nothing optional loads before consent where the law requires it. Personal data (names, emails, phone numbers, health data, search terms) never goes to analytics. The server records revenue. Test traffic is kept apart. B2B also measures by customer account.

## 8. Building blocks

**Built in for every app:** accounts and sessions, organisations and roles, admin console, audit trail, email and notification preferences, consent with data export and deletion, feature flags, analytics module, language and region support, error and maintenance pages. B2B adds customer separation and team management. B2C adds self-service cancel, delete and export.

**Designed for, built when needed:** payments, file uploads with malware scan, help and support. B2B: SSO, SCIM, custom roles, plans and limits, customer API and webhooks, bulk import and export, buyer assurance pack. B2C: social or one-time-code sign-up, onboarding funnel, bot protection, search and sharing metadata, subscriptions, messaging, user content moderation, age and consumer rules.

## 9. Design

Set a design direction (colour, type, spacing, tone) before the first screen.

- **Never:** fake testimonials, emojis as icons, em dashes, "it is not X, it's Y" copy, neon or rainbow colour, purple on black, glowing orbs, dot grids, liquid glass, sparkle icons, animated arrows, coloured left stripes, decorative terminal windows.
- **Only with a reason:** gradients, shadows, rounded corners, three-card rows, bento grids, three pricing tiers, hover effects, checkmark bullets, pastels, Inter, Geist or Space Grotesk, Lucide icons, pure white backgrounds.
- **Always:** loading states, real product screens, privacy policy and terms once live.

## 10. Documentation

| Document | Created | Update when this changes |
| --- | --- | --- |
| `README.md` | Day one | Setup, commands, level |
| `CLAUDE.md` (under 200 lines) | Day one | Working rules |
| `docs/STANDARD.md` | Day one | This standard |
| `docs/SPEC.md` | Day one | Scope, targets, behaviour, statuses |
| `docs/ARCHITECTURE.md` | Day one | Routes, services, settings, outside calls |
| `docs/SECURITY_COMPLIANCE.md` | Day one | Sign-in, permissions, personal data, suppliers |
| `docs/TESTING.md` | Day one | Suites, environments, known gaps |
| `docs/RELEASE_GATE.md` | Day one | Evidence for section 4 |
| `docs/DECISIONS.md` | First conversation | A decision is made (see rule one) |
| `docs/BACKLOG.md` | First conversation | Work is agreed, postponed, questioned or finished |
| `docs/CHANGELOG.md` | Day one | Every merged change |
| `docs/ACCESS_REGISTER.md` | Day one | Accounts, connections and their last test, owners, suppliers |
| `docs/DESIGN_SYSTEM.md` | First screen | Shared components, colours, type |
| `docs/DATABASE.md` | First table | Tables, fields, indexes |
| `docs/ANALYTICS.md` | First feature | Events |
| `docs/OPERATIONS.md` | First staging release | Runbooks, alerts, recovery |
| `docs/reviews/<version>.md` | Each release | Review pack, findings, approval |

Describe what is, and label unapproved plans "Proposal". Claims about behaviour cite the file and function. Mark guesses `(inferred)` or `(unverified)`. Each document except this one shows, under its title, its status and the date it was last checked in full against the code. An audit changes that date; ordinary edits do not, because git already records them. Never write secrets or personal records. No em dashes.

A change is not done until its documents are updated in the same pull request. `docs/TESTING.md` maps code folders to documents. An automatic check fails when mapped code changes with neither a document change nor a "Docs: none, because ..." line in the commit or the pull request description. The same check fails when the "Decisions:" line is missing: it lists the decision numbers, or says "Decisions: none, because ...". A changelog line alone does not count as the document change. A "Docs: none" line never excuses an undocumented route.

## 11. Evidence words

Use only these: **Passed** (current evidence, on this version), **Failed**, **Stale** (evidence is older than a relevant change), **Partial** (some of the required evidence exists), **Not done** (known to be missing), **Not known** (nobody has said), **Not applicable** (with a reason). Use Failed before anything else, then Stale, then Partial. Not done means none of the required evidence exists. For a small change, only the evidence it could plausibly affect becomes Stale; the suites always run again on the release version. Evidence you were told about but could not open is never Passed: write "reported" in the evidence column, and use Not known if there is nothing else. A booking, a plan or a hesitant "looks fine" is not evidence.
