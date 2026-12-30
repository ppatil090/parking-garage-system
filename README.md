# Parking Garage Management System

A web application to run a parking garage: see every spot, check cars in and out, and keep the full history. Two cars can never get the same spot, because the database itself refuses it.

[![Tests](https://github.com/ppatil090/parking-garage-system/actions/workflows/tests.yml/badge.svg?branch=main)](https://github.com/ppatil090/parking-garage-system/actions/workflows/tests.yml) ![Java 25](https://img.shields.io/badge/Java-25-blue) ![Spring Boot 4.2](https://img.shields.io/badge/Spring_Boot-4.2-blue) ![Angular 22](https://img.shields.io/badge/Angular-22-blue) ![TypeScript 6](https://img.shields.io/badge/TypeScript-6-blue) [![Release 0.6.0](https://img.shields.io/badge/release-0.6.0-blue)](../../releases/latest)

[Quick start](#quick-start) | [Architecture](#architecture) | [API](docs/API.md) | [Testing](#testing) | [Documentation](#documentation) | [Presentation (PDF)](docs/presentation/Technical-Walkthrough.pdf)

![The garage page: the floor plan, with check-in and check-out beside it](screenshots/1-garage.png)

> [!NOTE]
> Version 0.6.0 is a tested demonstration for one computer, with made-up data. It is not ready for real licence plates or payments. [What is missing](#roadmap-to-production) is written down.

## Features

- **Garage layout:** add, rename and delete floors, bays and spots on the floor plan
- **Live status:** every spot by floor and bay, a filter for free ones, and a change by hand
- **Check-in and check-out:** both times recorded, and a history to search by plate
- **JSON API:** everything the website does, open to other systems, with a guide to try each call

Extras, switched off at first:

- **Login:** two roles, attendant and admin, with an audit log that never holds a plate
- **Payments:** priced by the hour, through a dummy gateway that never charges twice

<details>
<summary>More screenshots</summary>

| History | Payments |
| --- | --- |
| ![Parking history](screenshots/2-history.png) | ![Payments](screenshots/3-payments.png) |
| **Layout setup** | **API guide** |
| ![Layout setup](screenshots/4-layout-setup.png) | ![API guide](screenshots/5-api-guide.png) |

</details>

## Quick start

You need [Java 21 or newer](https://adoptium.net).

1. Download **Parking Garage System.zip** from the [latest release](../../releases/latest) and unpack it.
2. Double-click **Start on Mac.command** or **Start on Windows.bat**. The application opens in your browser. If your computer warns you, the README in the ZIP says what to click.
3. Check a car in, then try the same plate again. It is refused, and the message says where the car is.

To see the extras, switch on **Login** (user `attendant` or `admin`, made-up password `park-demo-2026`) or **Payments**. The [walkthrough](docs/WALKTHROUGH.md) shows the rest.

<details>
<summary>Run it from the source code</summary>

You need Java 25, Node 26 and an internet connection for the first start. On Windows, use `mvnw.cmd` in place of `sh ./mvnw`.

```bash
# Terminal 1: the API, on port 8080
cd backend
sh ./mvnw spring-boot:run
```

```bash
# Terminal 2: the website, on http://localhost:4200
cd frontend
npm ci
npx ng serve
```

```bash
# The tests
cd backend && sh ./mvnw verify
cd frontend && npx ng test --watch=false
```

On a Mac, `./start-backend.sh`, `./start-frontend.sh` and `./check.sh` do the same. To begin with fresh sample data, stop the API and delete `backend/data`.

</details>

## Architecture

```mermaid
flowchart TB
    web["Website<br/>Angular"] -->|JSON| guards
    other["Other systems"] -.->|JSON| guards
    subgraph app["Spring Boot API"]
        guards["Guards<br/>host, session, limit, page token, role"] --> controllers["Controllers<br/>check the input"]
        controllers --> services["Services<br/>business rules, one transaction"]
        services --> repositories["Repositories<br/>queries"]
        services -. events .-> audit["Audit log"]
        services --> gateway["Dummy payment gateway"]
    end
    repositories --> db[("Database<br/>unique and check rules")]
    audit --> db
```

| Part | Built with |
| --- | --- |
| API | Java 25, Spring Boot 4.2, Spring Security, Spring Data JPA, Flyway |
| Website | Angular 22, TypeScript, Ant Design, Tailwind |
| Database | H2 now, so there is nothing to install. PostgreSQL is planned |
| API guide | OpenAPI and Swagger UI, made from the code |
| Tests | JUnit and Vitest |

More: [Architecture](docs/ARCHITECTURE.md), and [nine diagrams](docs/DIAGRAMS.md) from the path of one request to the tables.

### How double booking is prevented

Two attendants can choose the same free spot at the same moment. Both checks say it is free, so checking first is not enough. The database has the last word:

```mermaid
sequenceDiagram
    participant A as Car A
    participant S as API
    participant D as Database
    participant B as Car B
    A->>S: Check in to spot 5
    B->>S: Check in to spot 5
    Note over S: Spot 5 is free for both
    S->>D: Save car A
    D-->>S: Saved
    S-->>A: 201 checked in
    S->>D: Save car B
    D-->>S: Refused, spot 5 is taken
    S-->>B: 409 choose another spot
```

The rule is two unique columns in [V1__create_garage.sql](backend/src/main/resources/db/migration/V1__create_garage.sql). They are filled while a car is parked and empty afterwards, so the history can still grow:

```sql
CONSTRAINT uq_one_car_per_spot UNIQUE (active_spot_id),
CONSTRAINT uq_one_spot_per_car UNIQUE (active_plate),
```

You can [send six cars to one spot yourself](docs/API.md#try-the-race-yourself): one gets in, five are refused.

### Main decisions

| Chosen | Instead of | Because | Until |
| --- | --- | --- | --- |
| Unique rules in the database | Locking the row | They hold even if the code has a bug | A spot must be held for minutes, as in a reservation |
| Events inside the application | Kafka | One application, one listener | A second system must react |
| A saved payment with a key | A saga | A lost answer never charges twice | One step needs several outside systems |
| A session cookie | JWT | Scripts cannot read it, and signing out ends it at once | Company sign-in, or a second server |

All 33 decisions, with who made them, are in the [decision log](docs/DECISIONS.md).

## Testing

| What | Result on 0.6.0 |
| --- | --- |
| Automatic tests | 197 passed: 162 for the API, 35 for the website |
| Rules broken on purpose, to test the tests | 21 of 21 noticed |
| 50 users fighting for 5 spots | 229,154 requests, 0 double bookings |
| 200 users, about 170,000 past visits | 95% answered within 365 ms, 0 failed. Before the fixes: 3,795 ms, 5.5% failed |
| Attacks by AI agents | About 1,700 SQL injection attempts and 60 forged changes, none worked. 0 critical, 0 high, 4 medium problems, all fixed |

GitHub [runs all 197 tests](https://github.com/ppatil090/parking-garage-system/actions/workflows/tests.yml) for every change. Load and attacks were measured by hand on one Mac, in short runs. This is not an independent penetration test. Method, limits and what was not covered: [Testing](docs/TESTING.md). Threats and defences: [Security](docs/SECURITY_COMPLIANCE.md).

## Roadmap to production

- [x] Everything in the brief, tested under load and attack
- [x] Every check runs on GitHub for each change, and a failed one blocks the merge
- [ ] **Ground:** a test site, all tests passing on PostgreSQL
- [ ] **Safe for people:** company sign-in, HTTPS, deletion of old plates
- [ ] **Proven:** a real load test, a rehearsed restore, an outside penetration test
- [ ] **Live, slowly:** one garage first, with alerts and someone on call

The 16 release checks and the plan for growth are in [Going live](docs/GOING_LIVE.md).

## Built with AI, under written rules

Pooja Patil designed and directed the work: the scope, the stack, the rules and the decisions. AI wrote the code, tests and documents, and had to stop for approval at the plan and at each version. Separate AI agents attacked the application, and a fresh one reviewed the fixes.

The rules, prompts, requests and mistakes are all in [How AI was used](how-ai-was-used/README.md).

## Documentation

| Topic | Documents |
| --- | --- |
| Product | [Requirements](docs/PRD.md), [Specification](docs/SPEC.md), [Design system](docs/DESIGN_SYSTEM.md) |
| Engineering | [Architecture](docs/ARCHITECTURE.md), [Diagrams](docs/DIAGRAMS.md), [API](docs/API.md), [Database](docs/DATABASE.md) |
| Quality | [Testing](docs/TESTING.md), [Security and compliance](docs/SECURITY_COMPLIANCE.md), [Engineering standard](docs/STANDARD.md) |
| Reasons | [Design choices](docs/DESIGN_CHOICES.md), [Decision log](docs/DECISIONS.md), [Questions and answers](docs/WALKTHROUGH.md#questions-and-answers) |
| Plan | [Going live](docs/GOING_LIVE.md), [Backlog](docs/BACKLOG.md), [Changelog](docs/CHANGELOG.md) |

```
backend/            API: layout, parking, payment, security, audit
frontend/           Website, one folder per screen
docs/               Documents and diagrams
how-ai-was-used/    Rules, prompts, skills and test agents
demo/               The double-click start
```
