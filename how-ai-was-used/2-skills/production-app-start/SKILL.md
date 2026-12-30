---
name: "production-app-start"
description: "Use when starting any new application, app idea, MVP or product build, before any application code is written, even if asked to just start coding, or when an audited app needs its foundation set up."
---

# Production app: start

Takes an app from an idea to an approved spec and a proven foundation. One of four skills:

| Skill | Use |
| --- | --- |
| production-app-start | New app, or a repository without `docs/STANDARD.md` |
| production-app-connect | List and test the connectors and accounts |
| production-app-build | Every change after the foundation |
| production-app-release | Review pack, release gate, audits |

The person directing the work is the **architect**. They give every approval. Your work stops at two points: after the spec, and after the foundation.

## Rule one: the documents grow with the code

Code and documents are one job. The architect never has to ask for documentation, and it is never a separate task. The full rule, what is reasonable to record, and the entry format are at the top of the standard.

- Read `docs/DECISIONS.md` and `docs/BACKLOG.md` before proposing anything, including on unmerged branches.
- Record each real decision and its reason when it is made, before the next piece of work, even if no code changes.
- Change the affected documents in the same commits as the code.
- Before each pull request, at each approval and before a conversation ends, reread the conversation and record what was missed.
- End each message about work with "Recorded: ... Updated: ..." or "Recorded: nothing new."

## No code before the spec

**Write no application code until the architect approves the spec.** Urgency does not change this. "Just get going" means start the intake and spec now.

If something must be shown before the foundation is ready, offer a clickable prototype: made-up data, its own folder outside the app, labelled "Prototype, will be thrown away". Its code never moves into the app. Build it only when the architect says yes. That yes can come before the spec is approved, and does not approve the spec. While waiting, write a one-page demo script (screens, order, made-up data) so the prototype can start at once.

| Thought | Reality |
| --- | --- |
| "They're in a hurry, so I'll build and ask later" | The questions then arrive after the answers are baked into the code. |
| "A working demo is the first step to production" | Demo shortcuts (memory storage, fake sign-in) get rebuilt. Label it a prototype or do not build it. |
| "I'll make sensible choices and mention the main ones" | A choice they never saw is one they could not reject. List it in the spec's Assumptions section. |

If the repository already has application code, stop here and invoke **production-app-release** in audit mode first. Then return to Phase 2 and add only what is missing.

## Phase 1: intake and spec

1. Read everything already supplied: messages, files, repository, connected tools. Do not ask what they answer.
2. Send the unanswered questions below in one message, each with the default you will use. Plain language.

Put the questions that change the design most first, and mark any that truly block.

| Question | Default if unanswered |
| --- | --- |
| What does it do, for whom, and what is the first useful version? | If the purpose is known, propose a first version. If the purpose is unknown, stop and wait. |
| B2B, B2C or both? | Infer from the users, mark `(inferred)` |
| Which countries? | The architect's country if known. Otherwise leave it open: give cost as a range, mark the stack and laws provisional. The spec can be approved, but Phase 2 waits for the country |
| Anything sensitive beyond what was described: health data, payments, children, identity documents? | Yes for anything the description implies |
| Expected users in year one, and the busiest moment? | 1,000 users, 50 at once |
| Website, phone app or both? | Website that works well on phones |
| Tools and accounts already in use (code, tickets, testing, analytics, sign-in, hosting)? | None in use |
| Company rules on security, data or release? | None beyond the standard |
| Who will review? | The standard's reviewer list |
| Deadline and budget limits? | None stated |
| Up to three questions specific to this business whose answers change the design (for example, are the service providers employees or contractors?) | Your recommendation |

3. Start `docs/DECISIONS.md` and `docs/BACKLOG.md`. Send the questions, then carry on at once with the defaults. When answers arrive, record them as decisions and update the spec.
4. Write `docs/SPEC.md` with exactly these sections:
   - **Purpose and users**
   - **First version:** in scope, and out of scope
   - **Journeys:** each with testable acceptance criteria
   - **Business rules:** every status and who can change it, plus cancellations, refunds and failure cases
   - **Targets:** uptime, speed, page weight, users, busiest moment, RPO, RTO
   - **Data:** what is stored, sensitivity, one retention period for each type, who sees it
   - **Building blocks:** from section 8 of the standard, marked built in, needed now, later, or not applicable. Add any Level 3 trigger in section 5 that this app already meets
   - **Analytics:** the questions to answer, and the events
   - **Stack:** two options compared, one recommended, with current prices looked up and linked, covering staging and production. Mark a price you could not confirm `(unverified)` and list costs left out
   - **Assumptions:** unanswered defaults, and decisions the architect could reasonably reverse, one line each, riskiest first
   - **Open questions:** who must answer, and what it blocks
5. Write the threat model in `docs/SECURITY_COMPLIANCE.md`: what is worth protecting, who might attack or misuse it (insiders too), how, what stops them, what remains. Name the laws that probably apply, for legal to confirm.
6. **Stop.** Send a summary under 200 words: what will be built, the three riskiest assumptions, monthly cost, what you need. Name the connectors to set up while they review. Repeat the prototype offer if a demo is near. Ask for approval of the spec. Record the approval as one decision that lists the assumptions it accepts. From then on, open questions live in `docs/BACKLOG.md`.

## Phase 2: foundation

Start only when the architect has approved the spec or, for an existing app, the audit's fix list, and the launch country is known. For an existing app, add only what is missing. Work through this in order. Look up current versions and use the latest ones that work together, with reasons in `docs/DECISIONS.md`.

For an existing app with no spec, write `docs/SPEC.md` and the threat model from the code and the audit first, using Phase 1, and get them approved.

Step states are Done, Partly done, Blocked or Not done. Partly done and Blocked always name what is missing. Without a repository online, work on a local branch in small commits.

1. **Accounts and connections.** Invoke **production-app-connect** and return here with its results. If an account or tool is missing, do every step that works locally and mark the rest Blocked.
2. **Repository.** Private, business-owned where possible. Protected main branch, architect as required approver, stale approvals dismissed. GitHub does not let people approve pull requests opened from their own account, so open them from a separate app or bot account. If that is not possible, record the architect's merge as the approval. Then finish the GitHub write test from step 1.
3. **Standard and documents.** Keep one copy of the standard. Save the standard at the end of this file as `docs/STANDARD.md`, word for word. Create the other day-one documents from section 10. Real content only: a section with nothing to say yet reads "Not yet, starts with ...". Propose the design direction (section 9) in `docs/DESIGN_SYSTEM.md`.
4. **`CLAUDE.md`.** Under 200 lines: one-line purpose, commands, the six numbered points of rule one word for word, hard rules, the document map, and "Use production-app-build for every change and production-app-release for every release".
5. **Guardrails.** Permissions and hooks in `.claude/settings.json` that block reading secret files, pushing to main and production commands. Test the hooks. They catch mistakes and can be bypassed, so branch protection is the real barrier. Add a hook that stops Claude from finishing a piece of work when code changed and no document or "Docs: none, because ..." commit line did. It blocks once and then only warns, so it can never trap Claude in a loop. It is what keeps the documents moving without anyone asking. Rules for code style, testing, API and design in `.claude/rules/`.
6. **Automatic checks.** Types, style, tests, package and licence scan, secret scan, security analysis, accessibility, page weight, and the documentation check. Pull request template: the change record in **production-app-build**.
7. **Test suites.** First build one tiny feature from the spec: one module, route and page, with a real test database. A made-up sign-in may stand in until step 8 only if it cannot run outside development and test. Then each suite in section 6 exists with one real example. Add load test scripts.
8. **Building blocks.** The "built in" list from section 8, each with tests. The approved spec may leave some for later. Work in small pull requests.
9. **Environments.** Development, staging and production separate, settings kept in the repository, health check, logs, error alerts.
10. **Prove it.** Run every check clean, then make each bad change below on its own scratch branch. Record the command and result in `docs/TESTING.md`, then delete the branch. A check you have not seen fail is not proven. A local hook does not count as branch protection.

| Bad change | Must be stopped by |
| --- | --- |
| A made-up secret in a file. Try several formats (cloud key, private key, database password, plain password in code) and record which ones the scan misses | Secret scan |
| A type error | Type check |
| A broken business rule | Tests |
| One customer reading another's record. Remove the check in the app, then the one in the database; each removal must fail a test | Permission tests |
| A route added without updating documents | Documentation check |
| A pull request without its "Decisions:" line | Documentation check |
| A package with a known flaw | Package scan |
| A button without a label | Accessibility check |
| A direct push to main | Branch protection |

11. **One thin slice.** Take the tiny feature from step 7 through every check to staging.
12. **Stop.** Report the state of each step, with the bad-change results and what the scans miss. Ask the architect to approve the foundation, or only the finished part if anything is Blocked. No feature work starts until the repository and its branch protection are Done.

## Hand off

When the foundation is approved, invoke **production-app-build** for the first approved audit fix if there was an audit, otherwise for the first feature in the spec. When a version is ready for reviewers, that skill hands to **production-app-release**.

## Appendix: the standard to save as docs/STANDARD.md

Copy everything below the line, word for word.

---

# Production Standard v1.2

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
- **Sign-in:** a proven login service, two-factor for staff and admins, safe recovery, sign-out everywhere. Own password storage only if unavoidable, with Argon2id.
- **Supply chain:** few packages, exact versions, each checked to be real and maintained. Scans for known flaws, licences and leaked secrets. Permissive licences (MIT, Apache 2.0, BSD, ISC) are allowed; others need the architect's decision.
- **Data:** numbered migrations in two steps (add, later remove) so releases need no downtime. Indexed lookups, pooled connections, paginated lists, no N+1 queries. Unique rules and short transactions stop races. Editable records carry a version. Times in UTC. Every record belongs to an account.
- **Personal data:** classified, collected only when needed, with a retention period, export route and deletion route.
- **Interface:** WCAG 2.2 AA on an agreed device list. Every screen has loading, empty and error states. No layout jumps. Small actions show instantly and undo on failure. Transitions respect reduced motion.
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

Default tools: Vitest, Playwright, axe, OpenAPI checks, k6. For security analysis, CodeQL if the GitHub plan includes it, otherwise Semgrep. Use the organisation's own tools where they exist. Real devices are tested by hand. At least 80% of changed code covered. A randomly failing test is fixed or removed within a week.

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