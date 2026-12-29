# Parking Garage Management System

A JSON web API (Java, Spring Boot) and a website (Angular) to manage a garage's floors, bays and spots, and to check cars in and out.

Level: 1, Foundation. Made-up data on one computer only. There is no sign-in, so never connect it to real data or another system (`docs/DECISIONS.md`, D-002 and D-004).

## Run it

Needs Java 25 and Node 26. On the architect's Mac, both are already installed and the scripts find them.

1. In one terminal: `./start-backend.sh`
2. In a second terminal: `./start-frontend.sh`
3. Open http://localhost:4200

| Address | What it is |
| --- | --- |
| http://localhost:4200 | The website |
| http://127.0.0.1:8080/api-docs | Every API call, with a button to try it |
| http://127.0.0.1:8080/health | Health check |

The first start fills the garage with sample cars. To start again from the sample data, stop the backend and delete `backend/data`.

## Check it

`./check.sh` runs every test, both builds and the package check.

## Find your way

| Folder | Holds |
| --- | --- |
| `backend/src/main/java/com/parkinggarage/layout` | Floors, bays, spots |
| `backend/src/main/java/com/parkinggarage/parking` | Check-in, check-out, history |
| `backend/src/main/java/com/parkinggarage/common` | Error format, paging |
| `backend/src/main/resources/db/migration` | Database tables and rules |
| `frontend/src/app` | One folder per screen, and `shared` for API calls |
| `docs` | Spec, architecture, decisions, security, tests, walkthrough |
