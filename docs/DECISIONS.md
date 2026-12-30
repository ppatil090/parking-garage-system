# Decisions

Status: current. Last checked in full: 29 December 2026.

**33 decisions, by subject.** Each entry says who decided, and gives the reason or "not given". A decision that changed is marked, never deleted.

| Subject | Decisions |
| --- | --- |
| Correct data | D-005 a parked car blocks "mark as free", **D-006 unique rules instead of locks** |
| Stack and look | D-003 Java and Angular, D-007 H2 now and PostgreSQL later, D-008 where the tools are installed, D-024 Ant Design with Tailwind, D-026 the modern look |
| Login and audit | D-002 no login (replaced), D-011 login can be switched, D-012 two roles, D-013 session cookie, D-014 audit entries through an event |
| Payments | D-021 pay at check-out, **D-022 saved first and repeated with the same key**, D-023 a dummy gateway |
| Failure and security | D-015 no distributed transactions, D-016 retry reading only, D-027 only our own host names, D-028 input taken literally, D-029 a limit on password checks |
| Product and documents | D-001 scope, D-017 layout setup on the floor plan, D-020 a product requirements document |
| Process and approvals | D-004 a reduced process, D-009 the spec, D-025 version 0.4.0 |
| Sharing the code | D-010, D-018 and D-019 local or remote, D-030 one folder, D-031 GitHub, D-032 checks run on GitHub, D-033 a protected main branch |

## Standing decisions (from App build kit 1.3)

| # | Decision | Why | Decided by |
| --- | --- | --- | --- |
| S-01 | Production grade is the baseline, against enterprise standards | The setup exists to build production applications, not demos | Architect |
| S-02 | The architect gives every approval | They are the interface to the organisation | Architect |
| S-03 | Eight groups review and advise | A whole organisation reviews the work | Architect |
| S-04 | Quality, analytics and common building blocks are part of the foundation | They cannot be added later. Reduced here by D-004 | Architect |
| S-05 | Rule one: the documents grow with the code | Documentation is never a separate task | Architect |
| S-08 | Connectors are tested with a real call | Connected does not mean working. None are used here | Architect |
| S-10 | Claude has no production access, never opens secrets or personal records, cannot merge or release | Limits the damage of a mistake | Architect and Claude |
| S-11 | Spec before any code | Otherwise questions come too late | Claude |
| S-12 | The organisation's own tools replace the defaults | Fewer new suppliers | Claude |
| S-13 | Default stack is Next.js, Vercel and Supabase | Few accounts. Replaced for this app by D-003 | Claude |
| S-14 | GitHub or equivalent is not optional | Lasting history and enforced approval. Reduced here by D-004 | Claude |
| S-15 | Documents are created when their subject exists | Avoids empty files | Claude |
| S-16 | Design list applied as never, always, only with a reason | A ban would create a different sameness | Claude |
| S-17 | Security, recovery and review are never postponed; extra machinery is | Production grade is what can be proven | Claude |
| S-18 | Modern Web Guidance for interface code, reporting off | AI tools write old code. Not installed yet: a foundation step | Architect's material |

## App decisions

### D-001: Build the parking garage system with App build kit 1.3, scope from the brief
2026-12-29, Accepted. Decided by: architect
Why: not given
Source: `APP-BUILD-KIT.md` and the written brief

### D-002: No sign-in in this version
2026-12-29, Replaced by D-011. Decided by: the brief
Why: the brief says authentication is not required. It asks us to be ready to explain what we would add
Where: `SECURITY_COMPLIANCE.md`

### D-003: Java with Spring Boot for the backend, Angular for the frontend
2026-12-29, Accepted (was proposed as Python with FastAPI). Decided by: architect
Why: the brief allows any language or framework and suggests the one you are most fluent in. The architect's work experience is in Java, Spring Boot and Angular (not given at first; given by the architect on 29 December 2026)
Options considered: Python with FastAPI, Claude's proposal; Next.js with Supabase, the kit's default
Where: `backend/pom.xml`, `frontend/package.json`

### D-004: Exception, a reduced process for the exercise
2026-12-29, Partly replaced by D-031 and D-032: the code is on GitHub and the checks run there. The rest stands. Accepted. Decided by: architect, with the spec (D-009)
Why: two hours, made-up data, one laptop and no real users. The full foundation would leave no time for what the brief asks
What is reduced: local Git instead of GitHub; no hosting, staging or connectors; analytics not built (accounts, roles and audit trail were on this list too, until D-011); checks run with one local command instead of on a server; one approval of the finished build instead of one per change
What stays: spec first, tests with the code, documents with the code, database rules, honest reporting
Owner: architect
End date: when the exercise ends. After that, the full standard applies before anyone else uses the app
Risk: no enforced approval and no off-site copy. Never connect it to real data or another system in this state

### D-005: A car parked in a spot blocks marking that spot available
2026-12-29, Accepted. Decided by: architect, with the spec (D-009)
Why: otherwise the spot shows as free while a car is still recorded in it
Options considered: check the car out automatically. Rejected because a status edit would silently end someone's parking record

### D-006: Unique database rules prevent double parking, not locks
2026-12-29, Accepted. Decided by: architect, with the spec (D-009)
Why: one active record per spot and per plate is guaranteed even if the code has a bug
How: a parking record has an "active spot" and an "active plate" column, each unique, filled while the car is parked and emptied at check-out. A second rule keeps them in step with the check-out time
Options considered: a unique index on active records only. H2 does not support it (tested 2026-12-29). Pessimistic locking, the standard's Level 3 suggestion: more to explain, and it protects only code that remembers to lock

### D-007: H2 file database for the exercise, PostgreSQL in production
2026-12-29, Accepted. Decided by: architect, with the spec (D-009)
Why: PostgreSQL is not installed here, and H2 runs inside the app with nothing to set up. Flyway changes are written to suit both
Risk: Flyway warns that this H2 version is newer than the one it was checked with. It started correctly in our test. PostgreSQL itself is not tested

### D-008: Java and Node are installed in the architect's home folder
2026-12-29, Accepted. Decided by: architect asked for the downloads; the location is Claude's choice
Why: needs no admin password and changes no terminal settings. `source env.sh` turns them on
Where: `~/Library/Java/JavaVirtualMachines/temurin-25.jdk`, `~/.local/share/node-v26.15.1`, Maven packages in `~/.m2`

### D-009: The spec is approved
2026-12-29, Accepted. Decided by: architect
Accepts: the nine assumptions in `SPEC.md` and decisions D-004 to D-007

### D-010: The repository stays on the architect's Mac and is never pushed
2026-12-29, Replaced by D-030 and D-031. Accepted. Decided by: architect
Why: it is only for local use
Where: `~/Desktop/parking-garage`, with no remote
Risk: no copy exists outside this Mac

### D-011: Login can be switched on and off, for the whole application
2026-12-29, Accepted. Decided by: architect
Why: for demonstration only. Login is not part of the brief. The switch lets the application be shown in the scope of the brief, with login off, and with the extra, with login on (not given at first; given by the architect on 29 December 2026)
How: a switch on the website changes a setting that the server stores and enforces. On: every page and call needs a signed-in user with the right role. Off: the application works without login, as before
Replaces: D-002
Where: `security/LoginSwitch.java`, `security/SecurityConfig.java`
Risk: while login is off, anyone who can reach the app can do everything except read the audit log. `app.login.always-on=true` removes the switch, and must be set before any real use

### D-012: Two roles, attendant and admin. Only an admin can change the layout, switch login off or read the audit log
2026-12-29, Accepted. Decided by: architect, that only an admin changes the layout, which includes renaming spots (was manager and admin), and that the manager role goes (was three roles)
Why: attendants use the layout all day but rarely need to change it, and one mistake affects everyone, so only an admin can (not given at first; worded by Claude and accepted by the architect on 30 December 2026). With that rule, a manager could do no more than an attendant
How: attendant parks cars, changes a status and searches history. Admin also changes the layout, reads the audit log and has the switch. Anyone can switch login on, because while it is off nobody is known
Risk: the person who changes the layout can also switch login off. Both are recorded, and the app cannot change or delete entries.
Where: `security/SecurityConfig.java`, `db/migration/V3__remove_manager_role.sql`, which turns any other manager into an attendant

### D-013: Sign-in with a session cookie and our own accounts
2026-12-29, Accepted with the merge of 0.3.0. Decided by: architect
Why: the app runs on one laptop with no company identity provider. A cookie that scripts cannot read is safer in a browser than a token kept by the page, and signing out ends it at once
Options considered: JWT tokens, which stay valid after sign-out unless they are tracked; a company provider with OpenID Connect, which is the right choice for production
Where: `security/`. Passwords are stored as Argon2id. Sessions end after 30 minutes without use
Risk: sessions live in the server's memory, so a restart signs everyone out and a second copy of the server would need shared sessions

### D-014: Audit entries are written through an event, in the same transaction as the change
2026-12-29, Accepted with the merge of 0.3.0. Decided by: architect
Why: the services announce what happened and do not know about auditing. Same transaction means there is never a change without its entry, or an entry without its change
Options considered: a message broker such as Kafka (event-driven architecture, "not by default" in the standard): one application with one listener has nobody to send messages to. Writing the entry after the commit: a crash in between would lose it
Where: `audit/AuditTrail.java`

### D-015: No distributed transactions
2026-12-29, Partly replaced by D-022: check-out with a payment is three steps. Everything else stays one transaction. Accepted with the merge of 0.3.0. Decided by: architect
Why: every change touches one database, so an ordinary transaction already makes it all or nothing. A test proves that a failing audit entry undoes the check-in
What would change this: a second system in the same step, such as a payment. Then an outbox table with safe repeats comes before a saga or two-phase commit

### D-016: Reading is retried, changing is not
2026-12-29, Accepted with the merge of 0.3.0. Decided by: architect
Why: repeating a read is harmless. After a change that gets no answer, only a person can tell whether it should be sent again, so the website says so and shows the current state
How: up to two more tries, after 0.5 and 1 second, only when the service could not be reached or was busy
Where: `frontend/src/app/shared/garage-api.ts`

### D-017: Layout setup works on the floor plan, and spots can be renamed there
2026-12-29, Accepted with the merge of 0.3.0. Decided by: architect, who asked for clearer instructions to add, delete and rename; the design was Claude's proposal
Why: the old page was a long list of the same buttons, and had no way to rename a spot. The plan is the one people know from the garage page
How: choose a floor, bay or spot, then change it in the panel beside the plan. Dashed outlines add something new. If something cannot be deleted, the panel says why
Where: `frontend/src/app/setup/`. The shared look moved from `shared/plan.css` to `frontend/src/styles.css` (D-024)

### D-018: The code is to be pushed to a remote repository
2026-12-29, Partly replaced by D-019. The approval to merge 0.1.0 to 0.3.0 into main stands; the push was never done. Decided by: architect
Why: not given
Replaces: D-010, once there is a remote. Until then the repository is still only on the architect's Mac
Open: which remote, and who can see it (Q7)

### D-019: The repository stays local after all
2026-12-29, Replaced by D-031. Accepted. Decided by: architect, when asked where to push
Why: not given. D-010 says it is only for local use
Replaces: the push in D-018. D-010 stands, with its risk: no copy exists outside this Mac

### D-020: A product requirements document beside the spec
2026-12-29, Accepted, with the content of `PRD.md`. Decided by: architect; its split from the spec was Claude's proposal
Why: not given
How: `PRD.md` holds the problem, users, goals, priorities, release plan and questions for the client. `SPEC.md` holds exact behaviour, and wins if they disagree about it

### D-021: Drivers pay at check-out, and payments can be switched off
2026-12-29, Accepted. Decided by: architect. Payments were out of scope in the spec and the PRD until now
Why: an extra feature, added by the architect. Payments are not part of the brief. The switch has the same purpose as in D-011: with payments off, check-out works as the brief describes (not given at first; given by the architect on 29 December 2026)
How: the first 15 minutes are free. After that ₹50 for each started hour, counted from check-in, and at most ₹400 for each 24 hours. The amounts are settings. A declined payment leaves the car checked in. Payments are off at first, so check-out works as the brief describes. While login is on, only an admin can switch them
Options considered: a price per hour without a limit; one flat price; paying before check-out, as at a pay station; paying at check-in; payments always on
Where: `payment/`, `app.payment.*` in `application.properties`

### D-022: A payment is saved before the gateway is called, and is repeated with the same key
2026-12-29, Accepted with the approval of 0.4.0. Decided by: architect, on Claude's proposal
Why: the gateway and our database cannot change in one transaction. Without this, a lost answer could charge a driver twice, or let a car out unpaid
How: (1) save the payment as pending, with its own key; (2) call the gateway, with no database transaction open; (3) save the result and free the spot together. If the answer is lost, the next check-out sends the same key, and the gateway answers with the first result. A unique database rule allows one pending or approved payment for each stay
Replaces: D-015 in part. There is still no distributed transaction, but there is now a second system. D-015 suggested an outbox: the pending payment does that work, and the attendant's next try takes the place of a background job
Risk: if the gateway stays away, cars that owe money cannot be checked out. An admin can then switch payments off, and the pending payment stays on the list to be settled by hand
Where: `payment/CheckOut.java`, `payment/Payments.java`, `db/migration/V4__add_payments.sql`

### D-023: A dummy payment gateway, with named test cards only
2026-12-29, Accepted with the approval of 0.4.0. Decided by: architect, who asked for a dummy gateway; the test cards were Claude's proposal
Why: no money may move in this version, and a field for card numbers would invite real ones. Handling card numbers brings the card industry's security rules (PCI DSS)
How: the website offers three test cards: approved, declined, and no answer the first time. The API refuses anything else. A real gateway takes the place of one class, and its own page would collect the card
Where: `payment/PaymentGateway.java`, `payment/DummyGateway.java`

### D-024: Ant Design for components and icons, Tailwind for CSS
2026-12-29, Accepted. Decided by: architect
Why: Ant Design gives ready-made controls and icons, and Tailwind handles spacing and layout, so the look became consistent quickly without building every control ourselves (not given at first; worded by Claude and accepted by the architect on 30 December 2026)
How: NG-ZORRO 22.2.1, the Angular edition of Ant Design, with its icons, and Tailwind 4.3.5. Both are MIT and support Angular 22. The garage colours (partly replaced by D-026) and sign lettering stay as the theme of both. Less, a build tool (Apache 2.0), is needed to colour Ant. Only the Ant parts in use are loaded: 25 KB of styles instead of about 65
Exceptions: Ant's drop-down menu and switch do not tell screen readers what they are, which breaks our accessibility target. The browser's own menu and our own switch are used instead, with Ant's look
Replaces: the hand-written styles and controls described in DESIGN_SYSTEM
Where: `frontend/src/ant.less`, `frontend/src/styles.css`, `frontend/src/app/shared/icons.ts`

### D-025: Payments and the new look are approved (0.4.0)
2026-12-29, Accepted. Decided by: architect, who merges `build/payments`
Why: not given
Accepts: D-021 to D-024, and these assumptions: attendants can see the list of payments; pop-ups are at the bottom left; refunds, receipts and a way to settle an unconfirmed payment whose car has left come later
Known gaps at approval: no load test, no other browsers, no second reviewer

### D-026: A more modern look: a new-build garage instead of an old one
2026-12-29, Accepted, with the design, as 0.5.0. Decided by: architect, who asked for it and merges `build/modern-look`; the design was Claude's proposal
Why: not given
How: light floors instead of dark slabs, a lamp over each bay as in new garages, cars seen from above with their plate, rounded panels, a light page header that stays in view, and buttons instead of a menu to choose a floor. While a payment is open it has the panel to itself, so the Pay button stays in view. The words and the rules stay the same
Replaces: "The garage colours and sign lettering stay" in D-024, for the colours only. Ant Design, Tailwind and the sign lettering stay
Where: `frontend/src/styles.css`, `frontend/src/ant.less`, `docs/DESIGN_SYSTEM.md`

### D-027: Only our own host names are answered
2026-12-29, Accepted with the approval of 0.6.0. Decided by: architect, on Claude's proposal
Why: another website can point its own name at this computer (DNS rebinding). The browser then treats our answers as that website's own, which got past "other websites refused" while login is off
How: `app.allowed-hosts` lists the names: localhost, 127.0.0.1 and [::1]. Any other name gets 400
What would change this: hosting. The real name must then be added, or nobody can reach the API
Where: `security/SecurityConfig.java`, `application.properties`

### D-028: Input is taken literally, and unexpected errors are logged without their message
2026-12-29, Accepted with the approval of 0.6.0. Decided by: architect, on Claude's proposal
Why: guessing turned spot 4.9 into spot 4, and -1 into "switch login on". An error message can repeat what was typed, and that is how a plate reached the log
How: JSON only, with the right kind of value, and at most 1 MB. Invisible characters are refused in names, except the joiners that Hindi, Persian and similar spellings need. Emoji that carry an invisible mark are refused too. Only a to z become capitals in a plate. The log says which error it was and where in the code, never its message
Risk: the log helps a little less when looking for a fault
Where: `common/WebConfig.java`, `common/ApiExceptionHandler.java`, `layout/LayoutDtos.java`, `parking/LicensePlate.java`

### D-029: At most eight passwords are checked at the same time
2026-12-29, Accepted with the approval of 0.6.0. Decided by: architect, on Claude's proposal
Why: each check needs about 16 MB on purpose, to make guessing expensive. Fifty at once used up a server with 512 MB
How: the ninth waits up to 2 seconds, then gets 503 and can try again
Where: `security/SessionController.java`

### D-030: A copy of the project is shared as one folder, and starts with a double-click
2026-12-30, Accepted. Decided by: architect. How it starts was Claude's proposal
Why: so that people can read the code and try the application, beside the presentation, for the discussion
How: the folder holds the code, documents, prompts, skills and a finished build. The start file runs the API and the built website under one address, on that computer only. It needs Java 21 or newer, but not Node or Maven. Data is kept in memory, so each start is fresh. The repository's history is not included, because it holds an email address
Options considered: asking people to install Java 25 and Node 26 and start two programs, which is still possible from the code; putting Java itself in the folder, which needs one large copy for each kind of computer
Replaces: D-010 in part
Risk: once shared, a copy cannot be taken back. It must hold made-up data only
Where: `demo/`, `build-demo.sh`

### D-031: The project is shared as a GitHub repository
2026-12-30, Accepted. Decided by: architect. The separate copy was Claude's proposal
Why: a repository with a proper README is a better way to share the project than a folder alone. The folder in D-030 stays as a second way
How: a separate copy is published. It has the same commits, without an email address and personal notes, so its commit numbers differ from this repository's
Added the same day: the presentation as a PDF, asked for by the architect. Claude proposed keeping the file in the repository instead of only linking to it, so that the link cannot break
Replaces: D-010 and D-019
Risk: what has been public cannot be taken back. Made-up data only
Where: `README.md`, `docs/presentation`

### D-032: GitHub runs every check for each change
2026-12-30, Accepted. Decided by: architect. Claude's proposal
Why: a change can no longer reach the public repository without its checks being run, and a visitor can see the result
How: the same checks as `check.sh`, in two parts at the same time. The run can only read the code, and each outside step is fixed to one exact version
Partly replaces: D-004, where it says that checks run with one local command instead of on a server. The local command still works
Risk: a failed run was shown but did not block the change. Closed the same day by D-033
Where: `.github/workflows/tests.yml`, `docs/TESTING.md`

### D-033: The main branch on GitHub is protected
2026-12-30, Accepted. Decided by: architect. Claude's proposal
Why: a change with a failed test must not reach main
How: every change goes through a pull request, both test runs must pass on the latest main, and main cannot be deleted or rewritten. No second approval is asked for, because GitHub does not let people approve their own pull request. The architect's merge is the approval
Exception: the owner can merge a pull request with a failed check in an emergency. Nobody can push straight to main
Risk: a flaw newly found in a package fails the check without any change of ours, and blocks merging until the package is updated
Where: the repository's settings on GitHub, under Rules, "Protect main"
