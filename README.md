# Parking Garage Management System

A web application to run a parking garage: floors, bays and spots, cars checking in and out, and their history. **Two cars can never get the same spot, because the database itself refuses it.**

Java and Spring Boot for the API, Angular for the website. Designed and directed by Pooja Patil, built with AI.

![The garage page: the floor plan, with check-in and check-out beside it](screenshots/1-garage.png)

| | |
| --- | --- |
| Double bookings under load | 0 in 229,154 requests, with 50 users fighting for 5 spots |
| Automatic tests | 197, all passing on version 0.6.0 |
| Speed | 95% of answers within 0.4 seconds, with 200 users at once and a long history |
| Attack tests | No critical or high problem. Four medium problems found, all fixed |

These were measured on one computer with made-up data. Details are in [TESTING.md](docs/TESTING.md).

## How it works

```mermaid
flowchart LR
    person["Attendant or admin"] --> web["Website<br/>Angular"]
    web -->|"JSON"| api["API<br/>Java, Spring Boot"]
    api --> db[("Database<br/>refuses a second car<br/>in one spot")]
    api --> pay["Dummy payment gateway"]
```

The main choices:

| Chosen | Instead of | Why |
| --- | --- | --- |
| Unique rules in the database | Locking the row | Holds even if the code has a bug |
| Events inside the application | Kafka or another broker | One application, one listener. A change and its audit entry are saved together |
| A pending payment with a key | A saga | A lost answer never charges a driver twice |
| A session cookie | JWT tokens | Scripts cannot read it, and signing out ends it at once |

What was rejected and what would change each choice is in [Design choices](docs/DESIGN_CHOICES.md). Nine diagrams, from the request path to the database, are in [Diagrams](docs/DIAGRAMS.md).

## Try it with a double-click

1. Download **Parking Garage System.zip** from the [latest release](../../releases/latest), and unpack it.
2. Install Java 21 or newer if you do not have it. It is free at https://adoptium.net
3. Double-click **Start on Mac.command** or **Start on Windows.bat**. The home page opens in your browser.

Your computer may warn you the first time. The README in the ZIP says what to click. It runs on your computer only, and every start is fresh. All cars are made up: please do not enter real licence plates or card numbers.

**What to try**

1. Check a car in, then try the same plate again. It is refused, and the message says where the car is.
2. Check it out, and find both times under History.
3. Switch on **Login** at the top right, and sign in as `attendant` or `admin`. Both use the made-up password `park-demo-2026`.
4. Switch on **Payments** on the Payments page, and check out a sample car with a test card. No money moves.
5. Open the API guide at `/api-docs`, and try a call.

Login and payments are extras. They are off at first, and the application then does what the brief asks. The full tour is in [WALKTHROUGH.md](docs/WALKTHROUGH.md).

## Run it from the code

Needs Java 25, Node 26 and an internet connection for the first start. Use two terminals, both starting in this folder.

| | Mac or Linux | Windows |
| --- | --- | --- |
| 1. API | `cd backend`, then `sh ./mvnw spring-boot:run` | `cd backend`, then `mvnw.cmd spring-boot:run` |
| 2. Website | `cd frontend`, then `npm ci`, then `npx ng serve` | the same |

Then open http://localhost:4200. On a Mac, `./start-backend.sh`, `./start-frontend.sh` and `./check.sh` do the same and run every check. The first start fills the garage with sample cars. To begin again, stop the API and delete `backend/data`.

The tests run with `sh ./mvnw verify` in `backend` and `npx ng test --watch=false` in `frontend`. `./build-demo.sh <new folder>` makes the double-click version.

## Where to find an answer

Start with the [presentation](docs/presentation/Technical-Walkthrough.pdf) (PDF, 40 slides): the executive summary is slide 2, and the appendix starts at slide 23. To check a slide, see [where each slide comes from](docs/PRESENTATION_SOURCES.md). All documents, by subject, are listed in [docs](docs/README.md).

| Question | Read |
| --- | --- |
| Why does it exist, and what must it do? | [PRD](docs/PRD.md) |
| How exactly does it behave? | [Spec](docs/SPEC.md) |
| How is it built? | [Diagrams](docs/DIAGRAMS.md), then [Architecture](docs/ARCHITECTURE.md) |
| How is the data kept? | [Database](docs/DATABASE.md) |
| Why is it built this way? | [Design choices](docs/DESIGN_CHOICES.md), the short version. Every decision, and who made it: [Decisions](docs/DECISIONS.md) |
| How does it look, and why? | [Design system](docs/DESIGN_SYSTEM.md) |
| How is it protected, and what is missing? | [Security and compliance](docs/SECURITY_COMPLIANCE.md) |
| How was it tested? | [Testing](docs/TESTING.md) |
| What would it take to go live? | [Going live](docs/GOING_LIVE.md). Open work: [Backlog](docs/BACKLOG.md) |
| What changed in each version? | [Changelog](docs/CHANGELOG.md) |
| How was AI used and kept in check? | [How AI was used](how-ai-was-used/README.md) |

## Where to start in the code

| Look at | For |
| --- | --- |
| [ParkingService.java](backend/src/main/java/com/parkinggarage/parking/ParkingService.java) | Check-in and check-out |
| [V1__create_garage.sql](backend/src/main/resources/db/migration/V1__create_garage.sql) | The database rules that stop double bookings |
| [ParkingApiTests.java](backend/src/test/java/com/parkinggarage/ParkingApiTests.java) | The test that sends six cars to one spot at once |
| [SecurityConfig.java](backend/src/main/java/com/parkinggarage/security/SecurityConfig.java) | Who may do what |
| [CheckOut.java](backend/src/main/java/com/parkinggarage/payment/CheckOut.java) | How a driver is never charged twice |
| [frontend/src/app](frontend/src/app) | The website, one folder per screen |

## How ready is it?

It does what the brief asks, and it is tested. It is not ready for real plates or real money: it has only run on one computer, with made-up data. Login can be switched off by design, so never connect it to real data or another system. What it needs, and in which order, is in [Going live](docs/GOING_LIVE.md).

## More screens

| History | Payments |
| --- | --- |
| ![Parking history](screenshots/2-history.png) | ![Payments](screenshots/3-payments.png) |
| **Layout setup** | **API guide** |
| ![Layout setup](screenshots/4-layout-setup.png) | ![API guide](screenshots/5-api-guide.png) |
