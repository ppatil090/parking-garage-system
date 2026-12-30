# Parking Garage Management System

**Run a parking garage from the browser, with one promise: two cars can never get the same spot, because the database itself refuses it.**

![Java 25](https://img.shields.io/badge/Java-25-0B2545) ![Spring Boot 4.2](https://img.shields.io/badge/Spring_Boot-4.2-0B2545) ![Angular 22](https://img.shields.io/badge/Angular-22-0B2545) ![TypeScript 6](https://img.shields.io/badge/TypeScript-6-0B2545) ![Version 0.6.0](https://img.shields.io/badge/version-0.6.0-0B6E99)

[Presentation](docs/presentation/Technical-Walkthrough.pdf) | [Try it](#try-it) | [Architecture](docs/ARCHITECTURE.md) | [API](docs/API.md) | [Decisions](docs/DECISIONS.md) | [Testing](docs/TESTING.md) | [Security](docs/SECURITY_COMPLIANCE.md) | [Going live](docs/GOING_LIVE.md)

![The garage page: the floor plan, with check-in and check-out beside it](screenshots/1-garage.png)

Designed and directed by Pooja Patil, built with AI under written rules. Every decision is on record, with who made it.

## At a glance

| | Result | Proof |
| --- | --- | --- |
| **Correct** | 0 double bookings in 229,154 requests, with 50 users fighting for 5 spots | [Load tests](docs/TESTING.md#load-attack-and-penetration-tests-of-060) |
| **Tested** | 197 automatic tests, all passing. 21 of 21 rules broken on purpose were noticed | [Tests by area](docs/TESTING.md#the-197-tests-by-area) |
| **Fast** | 95% of requests answered within 365 ms, with 200 users and about 170,000 past visits | [Load tests](docs/TESTING.md#load-attack-and-penetration-tests-of-060) |
| **Attacked** | About 1,700 SQL injection attempts and 60 forged changes, none worked. Four medium problems found and fixed | [Attack tests](docs/TESTING.md#load-attack-and-penetration-tests-of-060) |
| **Explained** | 31 decisions, each with the reason or "not given", and who decided | [Decisions](docs/DECISIONS.md) |
| **Honest** | Ready to demonstrate. Not ready for real plates or money: 0 of 16 release checks are fully passed | [Going live](docs/GOING_LIVE.md) |

Measured on one Mac with made-up data, version 0.6.0. The attackers were AI agents, not an outside company.

## What it does

| Asked for in the brief | Added as extras, off at first |
| --- | --- |
| Manage floors, bays and spots | Login with two roles, attendant and admin |
| List spots, filter the free ones, change a status by hand | An audit log of who did what, never with a plate |
| Check cars in and out, with both times recorded | Payment at check-out through a dummy gateway |
| A JSON API that other systems can use | |
| A website that uses only that API | |

With the extras off, the application does what the brief asks. The full behaviour is in the [spec](docs/SPEC.md), and the reasons are in the [product requirements](docs/PRD.md).

## The problem worth solving

Two attendants choose the same free spot at the same moment. Both checks say it is free, because it is. Code that only checks first lets both cars in.

![Two cars want one spot. Both pass the check, the database rule saves one and undoes the other, which is told why with a 409](docs/images/one-spot-two-cars.png)

So the last word belongs to the database, in [V1__create_garage.sql](backend/src/main/resources/db/migration/V1__create_garage.sql):

```sql
active_spot_id BIGINT,        -- filled while the car is parked, empty afterwards
active_plate   VARCHAR(12),
CONSTRAINT uq_one_car_per_spot UNIQUE (active_spot_id),
CONSTRAINT uq_one_spot_per_car UNIQUE (active_plate),
```

A unique column accepts many empty values, so the history grows freely while a second active car is refused. And a test sends six cars to one spot at once, ten times over, in [ParkingApiTests.java](backend/src/test/java/com/parkinggarage/ParkingApiTests.java):

```java
assertThat(together(attempts)).containsOnlyOnce(201).containsOnly(201, 409);
```

One car gets in, five are told why not. You can [repeat this yourself](docs/API.md#try-the-race-yourself) with one command.

## How it is built

![A browser and other systems call one Spring Boot application. Guards check each request, then controllers, services and repositories handle layout, parking and payment. The database has its own rules](docs/images/architecture.png)

| Part | Built with | Why |
| --- | --- | --- |
| API | Java 25, Spring Boot 4.2, Spring Security, Spring Data JPA | One framework for rules, security and data |
| Website | Angular 22, TypeScript, Ant Design, Tailwind | Typed screens, ready controls, one look |
| Database | H2 now, PostgreSQL planned. Flyway for changes | Runs with nothing to install |
| API guide | OpenAPI and Swagger UI | Made from the code, so it cannot fall behind |
| Tests | JUnit and Vitest | 162 for the API, 35 for the website |

Nine more diagrams, from the path of one request to the database, are in [Diagrams](docs/DIAGRAMS.md).

## Choices, and what would change them

The rule behind all of them: choose the smallest design that keeps the promise, and write down what would change it.

| Chosen | Instead of | Why | It changes when |
| --- | --- | --- | --- |
| Unique rules in the database | Locking the row | Holds even if the code has a bug | A step must hold a spot for minutes, such as a reservation |
| Events inside the application | Kafka or another broker | One application, one listener. A change and its audit entry are saved together | A second system must react, such as barriers or signs |
| A pending payment with a key | A saga or two-phase commit | A lost answer never charges a driver twice | One step needs several outside systems |
| A session cookie | JWT tokens | Scripts cannot read it, and signing out ends it at once | Company sign-in, or a second server |
| Retry reading only | Retrying every call | After a lost answer, a person must see the current state first | Every change carries its own key |

No Kubernetes, microservices, cache or message broker: each solves a problem that has not been measured here. More in [Design choices](docs/DESIGN_CHOICES.md).

## Proof under load

![95% of requests answered within, before and after the fixes. 50 users with a short history: 86 to 28 ms. 50 users with a long history: 971 to 104 ms. 200 users with a long history: 3,795 to 365 ms. Failed requests went from 5.5% to 0](docs/images/load-tests.png)

The slowdown showed only with about 160,000 past visits. With ordinary joins, the database sorted the whole history for every page. The query now starts at the newest records.

## Security

A request passes seven gates before it can change anything: host name, session, request limit, page token, role, input rules and database rules. The page token and the role count while login is on, as in real use. The [threat model](docs/SECURITY_COMPLIANCE.md) lists 21 threats, what stops each one today, and what production still needs.

| Found by the attack and load agents | What changed |
| --- | --- |
| A hostile website could get in through a DNS trick while login was off | Only our own host names are answered |
| A broken search wrote a licence plate into the error log | Errors are logged without their message |
| Lists slowed down as the history grew | The query starts at the newest records |
| 50 sign-ins at once used up a small server's memory | At most eight passwords are checked at once |

## How AI was used, and kept in check

The engineer set the scope, the stack and the rules, and made the decisions. AI proposed the design and wrote the code, tests and documents. It had to stop for approval three times: at the plan, at each version, and at a release.

- **Separate agents checked the work.** Three attacked, one fixed, and a fresh one reviewed the fixes and corrected five points.
- **The engineer corrected AI:** Java instead of Python, two roles instead of three, a clearer page for the garage layout.
- **AI may not invent a reason.** Where none was given, the record says "not given".
- **The limit:** all the agents are the same AI and can share a blind spot. People from outside must still test it.

The rules, prompts, skills and agent instructions are all here: [How AI was used](how-ai-was-used/README.md).

## Is it ready to go live?

**No, and the gap is written down.** It has run on one computer only, with made-up data, and login can be switched off by design.

| Stage | What it adds | It ends when |
| --- | --- | --- |
| 1. Ground | Checks on a server, a test site on PostgreSQL | All tests pass on PostgreSQL |
| 2. Safe for people | Company sign-in, HTTPS, deletion of old plates | Login is always on |
| 3. Proven | A real load test, a rehearsed restore, an outside penetration test | All 16 release checks have evidence |
| 4. Live, slowly | One garage first, alerts, someone on call | A person signs the release |

This is a proposal without dates. The checks, and how the application would grow to several servers and garages, are in [Going live](docs/GOING_LIVE.md).

## Try it

**With a double-click.** Needs Java 21 or newer, free at https://adoptium.net

1. Download **Parking Garage System.zip** from the [latest release](../../releases/latest), and unpack it.
2. Double-click **Start on Mac.command** or **Start on Windows.bat**. The home page opens in your browser. If your computer warns you the first time, the README in the ZIP says what to click.
3. Check a car in, then try the same plate again. It is refused, and the message says where the car is.
4. Switch on **Login** at the top right, and sign in as `attendant` or `admin`. Both use the made-up password `park-demo-2026`.
5. Switch on **Payments** on the Payments page, and check out a sample car with a test card. No money moves.

It runs on your computer only, and every start is fresh. Please do not enter real licence plates or card numbers. The full tour is in the [walkthrough](docs/WALKTHROUGH.md).

<details>
<summary><b>Run it from the code</b></summary>

Needs Java 25, Node 26 and an internet connection for the first start. Use two terminals, both starting in this folder.

| | Mac or Linux | Windows |
| --- | --- | --- |
| 1. API | `cd backend`, then `sh ./mvnw spring-boot:run` | `cd backend`, then `mvnw.cmd spring-boot:run` |
| 2. Website | `cd frontend`, then `npm ci`, then `npx ng serve` | the same |
| Tests | `sh ./mvnw verify` in `backend`, `npx ng test --watch=false` in `frontend` | `mvnw.cmd verify`, and the same |

Then open http://localhost:4200. On a Mac, `./start-backend.sh`, `./start-frontend.sh` and `./check.sh` do the same and run every check. The first start fills the garage with sample cars. To begin again, stop the API and delete `backend/data`. `./build-demo.sh <new folder>` makes the double-click version.

</details>

<details>
<summary><b>More screens</b></summary>

| History | Payments |
| --- | --- |
| ![Parking history](screenshots/2-history.png) | ![Payments](screenshots/3-payments.png) |
| **Layout setup** | **API guide** |
| ![Layout setup](screenshots/4-layout-setup.png) | ![API guide](screenshots/5-api-guide.png) |

</details>

## Find your way around

```
backend/            the API: layout, parking, payment, security, audit
frontend/           the website, one folder per screen
docs/               the documents, the diagrams and the presentation
how-ai-was-used/    the rules, prompts, skills and test agents
demo/               the double-click start
screenshots/        the screens shown here
```

| If you have | Read |
| --- | --- |
| 5 minutes | This page, and slide 2 of the [presentation](docs/presentation/Technical-Walkthrough.pdf) |
| 20 minutes | [Design choices](docs/DESIGN_CHOICES.md), [Diagrams](docs/DIAGRAMS.md) and [Going live](docs/GOING_LIVE.md) |
| An hour, as an engineer | [ParkingService.java](backend/src/main/java/com/parkinggarage/parking/ParkingService.java), [CheckOut.java](backend/src/main/java/com/parkinggarage/payment/CheckOut.java), [SecurityConfig.java](backend/src/main/java/com/parkinggarage/security/SecurityConfig.java) and [Testing](docs/TESTING.md) |
| A question | [Questions and answers](docs/WALKTHROUGH.md#questions-and-answers), or [all documents by subject](docs/README.md) |
