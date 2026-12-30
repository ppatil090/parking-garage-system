# Where each slide comes from

Status: current. Checked against the presentation of 30 December 2026, which describes version 0.6.0.

This page belongs to the [presentation](presentation/Technical-Walkthrough.pdf) (PDF, 40 slides). Each slide names its source at the bottom; this page links to it, so that every claim can be checked.

| Slide | About | Source |
| --- | --- | --- |
| 2 | Executive summary | [TESTING](TESTING.md), [DECISIONS](DECISIONS.md) |
| 3 | The brief | [SPEC](SPEC.md) |
| 4 | Live demo | [WALKTHROUGH](WALKTHROUGH.md) |
| 5 | Architecture | [ARCHITECTURE](ARCHITECTURE.md), [DIAGRAMS](DIAGRAMS.md) |
| 6, 7 | Checking a car in, and the code | [ParkingService.java](../backend/src/main/java/com/parkinggarage/parking/ParkingService.java), [V1__create_garage.sql](../backend/src/main/resources/db/migration/V1__create_garage.sql), [ParkingApiTests.java](../backend/src/test/java/com/parkinggarage/ParkingApiTests.java) |
| 8 | The data | [V1__create_garage.sql](../backend/src/main/resources/db/migration/V1__create_garage.sql), [ParkingRecord.java](../backend/src/main/java/com/parkinggarage/parking/ParkingRecord.java), D-006 in [DECISIONS](DECISIONS.md) |
| 9 | Trade-offs | [DESIGN_CHOICES](DESIGN_CHOICES.md); D-006, D-014 and D-022 in [DECISIONS](DECISIONS.md) |
| 10 to 12 | The 111 practices | [STANDARD](STANDARD.md), sections 2, 5 and 9. In short: [How AI was used](../how-ai-was-used/README.md) |
| 13 | The practices in this application | [STANDARD](STANDARD.md), [TESTING](TESTING.md) |
| 14 | The method | [STANDARD](STANDARD.md), [CLAUDE.md](../CLAUDE.md), [How AI was used](../how-ai-was-used/README.md) |
| 15 | One change, traced | D-021 to D-025 in [DECISIONS](DECISIONS.md), [TESTING](TESTING.md), and the commits [0298acf](https://github.com/ppatil090/parking-garage-system/commit/0298acf), [3ccbb49](https://github.com/ppatil090/parking-garage-system/commit/3ccbb49) and [1be031d](https://github.com/ppatil090/parking-garage-system/commit/1be031d) |
| 16 | What went wrong | D-027 and D-028 in [DECISIONS](DECISIONS.md), [TESTING](TESTING.md) |
| 17 | Automatic tests | [TESTING](TESTING.md#the-197-tests-by-area) |
| 18, 19 | Attack and load tests | [TESTING](TESTING.md) |
| 20, 22 | The release checks, and is it ready | [GOING_LIVE](GOING_LIVE.md), [STANDARD](STANDARD.md) section 4, [BACKLOG](BACKLOG.md) |
| 21 | Scaling | [GOING_LIVE](GOING_LIVE.md), [ARCHITECTURE](ARCHITECTURE.md), [BACKLOG](BACKLOG.md) |
| 24 | The stack | [pom.xml](../backend/pom.xml), [package.json](../frontend/package.json), [DECISIONS](DECISIONS.md) |
| 25 | Skills and coding standards | [The four skills](../how-ai-was-used/2-skills), [STANDARD](STANDARD.md), [TESTING](TESTING.md), [check.sh](../check.sh) |
| 26 | The data model | [db/migration](../backend/src/main/resources/db/migration), [DATABASE](DATABASE.md), [DIAGRAMS](DIAGRAMS.md) |
| 27 | Paying at check-out | [CheckOut.java](../backend/src/main/java/com/parkinggarage/payment/CheckOut.java), [Payments.java](../backend/src/main/java/com/parkinggarage/payment/Payments.java), [V4__add_payments.sql](../backend/src/main/resources/db/migration/V4__add_payments.sql), D-022 in [DECISIONS](DECISIONS.md) |
| 28 | Main decisions | [DESIGN_CHOICES](DESIGN_CHOICES.md), [DECISIONS](DECISIONS.md) |
| 29 | Security design | [SecurityConfig.java](../backend/src/main/java/com/parkinggarage/security/SecurityConfig.java), [SECURITY_COMPLIANCE](SECURITY_COMPLIANCE.md) |
| 30 | Compliance | [SECURITY_COMPLIANCE](SECURITY_COMPLIANCE.md) |
| 31 | The decision record | [DECISIONS](DECISIONS.md), [CHANGELOG](CHANGELOG.md), [all commits](https://github.com/ppatil090/parking-garage-system/commits/main) |
| 32 to 34 | The test agents, the attacks, testing the tests | [TESTING](TESTING.md), [the instructions for each agent](../how-ai-was-used/4-test-agents) |
| 35 | The live setup | [ARCHITECTURE](ARCHITECTURE.md), [DIAGRAMS](DIAGRAMS.md) |
| 36 | The order of work | [GOING_LIVE](GOING_LIVE.md), [PRD](PRD.md) section 8, [BACKLOG](BACKLOG.md) |
| 37, 38 | Questions | [WALKTHROUGH](WALKTHROUGH.md#questions-and-answers), [DECISIONS](DECISIONS.md), [TESTING](TESTING.md) |
| 39 | The API | [API](API.md), [SPEC](SPEC.md), and the page `/api-docs` in the running application |
| 40 | Looking back | [How AI was used](../how-ai-was-used/README.md), [TESTING](TESTING.md), [BACKLOG](BACKLOG.md) |

Slides 1 and 23 are the title and the contents of the appendix.

## Where this repository has moved on

| The presentation says | Here |
| --- | --- |
| 29 decisions (slide 2) | 33. D-030 to D-033 came later and are about sharing the project and checking its changes |
| Commit numbers on slide 15 | The commits are the same, but have other numbers here (D-031). The links above are the right ones |
| The code stays on one computer (slides 14, 31 and 38) | It is on GitHub since D-031, and the checks run there since D-032. The main branch is protected since D-033 |
