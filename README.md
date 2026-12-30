# Parking Garage Management System

A JSON web API (Java, Spring Boot) and a website (Angular) to manage a garage's floors, bays and spots, and to check cars in and out.

Level: 1, Foundation. Made-up data on one computer only. Login can be switched off by design, so never connect it to real data or another system (`docs/DECISIONS.md`, D-004 and D-011).

## Run it

Needs Java 25 and Node 26. On the architect's Mac, both are already installed and the scripts find them.

1. In one terminal: `./start-backend.sh`
2. In a second terminal: `./start-frontend.sh`
3. Open http://localhost:4200

| Address | What it is |
| --- | --- |
| http://localhost:4200 | The website |
| http://127.0.0.1:8080/api-docs | How to use the API, with every call and parameter explained and a button to try each one |
| http://127.0.0.1:8080/health | Health check |

The first start fills the garage with sample cars. To start again from the sample data, stop the backend and delete `backend/data`.

## Share it

`./build-demo.sh <new folder>` makes a folder that starts with a double-click and needs only Java 21 or newer (D-030).

## Login

Login starts switched off. The switch at the top right turns it on for everyone. Only an admin can turn it off again.

| User name | Can do |
| --- | --- |
| `attendant` | Park cars, take payments, change a status, search history |
| `admin` | Also change the layout, read the audit log, switch payments, and switch login off |

These are made-up users. Their shared password is `app.sample-users.password` in `backend/src/main/resources/application.properties`.

## Payments

Payments start switched off, and check-out is free. Switch them on at the top of the Payments page. The gateway is a dummy: no money moves, and you choose a test card. Never enter a real card number anywhere. Prices are `app.payment.*` in `backend/src/main/resources/application.properties`.

## Check it

`./check.sh` runs every test, both builds and the package check.

## Find your way

| Folder | Holds |
| --- | --- |
| `backend/src/main/java/com/parkinggarage/layout` | Floors, bays, spots |
| `backend/src/main/java/com/parkinggarage/parking` | Check-in, check-out, history |
| `backend/src/main/java/com/parkinggarage/payment` | Prices, payment at check-out, dummy gateway |
| `backend/src/main/java/com/parkinggarage/security` | Login switch, roles, sessions, request limits |
| `backend/src/main/java/com/parkinggarage/audit` | Audit log |
| `backend/src/main/java/com/parkinggarage/common` | Error format, paging |
| `backend/src/main/resources/db/migration` | Database tables and rules |
| `frontend/src/app` | One folder per screen, and `shared` for API calls |
| `demo` | The double-click start for a shared copy |
| `docs` | Product requirements (start with `PRD.md`), spec, architecture, decisions, security, tests, walkthrough |
