# Backend

The API, in Java 25 with Spring Boot 4.2. How to start it is on the [homepage](../README.md#quick-start).

| Folder in `src/main/java/com/parkinggarage` | What it does | Start reading at |
| --- | --- | --- |
| `layout` | Floors, bays and spots | [LayoutService](src/main/java/com/parkinggarage/layout/LayoutService.java) |
| `parking` | Check-in, check-out, history | [ParkingService](src/main/java/com/parkinggarage/parking/ParkingService.java) |
| `payment` | Prices, charging once, the dummy gateway | [CheckOut](src/main/java/com/parkinggarage/payment/CheckOut.java) |
| `security` | Login, roles, request limits | [SecurityConfig](src/main/java/com/parkinggarage/security/SecurityConfig.java) |
| `audit` | Who did what, and when | [AuditTrail](src/main/java/com/parkinggarage/audit/AuditTrail.java) |
| `common` | One error format, pages of lists, the API guide | [ApiExceptionHandler](src/main/java/com/parkinggarage/common/ApiExceptionHandler.java) |

The database changes, in order, are in [db/migration](src/main/resources/db/migration). The tests are in [src/test](src/test/java/com/parkinggarage).

More: [Architecture](../docs/ARCHITECTURE.md), [API](../docs/API.md), [Database](../docs/DATABASE.md), [Testing](../docs/TESTING.md).
