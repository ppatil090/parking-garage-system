# Diagrams

Status: current. Drawn from the code and the database migrations: 30 December 2026.

GitHub shows these as pictures. They are kept as text, so they change in the same commits as the code. The words behind them are in [ARCHITECTURE.md](ARCHITECTURE.md) and [DATABASE.md](DATABASE.md).

1. [The whole system](#1-the-whole-system)
2. [Inside the API](#2-inside-the-api)
3. [The path of one request](#3-the-path-of-one-request)
4. [Check-in, and two people wanting one spot](#4-check-in-and-two-people-wanting-one-spot)
5. [Check-out with a payment](#5-check-out-with-a-payment)
6. [The life of a payment](#6-the-life-of-a-payment)
7. [Signing in](#7-signing-in)
8. [The database](#8-the-database)
9. [How it would be hosted (Proposal)](#9-how-it-would-be-hosted-proposal)

## 1. The whole system

Everything runs on one computer. The payment gateway is a dummy inside the API, so no money moves.

```mermaid
flowchart LR
    person["Attendant or admin"] --> web["Website<br/>Angular<br/>localhost:4200"]
    web -->|"JSON, /api/v1"| api["API<br/>Java, Spring Boot<br/>127.0.0.1:8080"]
    api --> db[("H2 database<br/>a file on this computer")]
    api --> pay["Dummy payment gateway<br/>inside the API"]
```

## 2. Inside the API

Each box is a folder in `backend/src/main/java/com/parkinggarage`. An arrow means "uses". The dotted arrows are notices: a part says that something happened, and the audit log writes it down in the same transaction.

```mermaid
flowchart TB
    security["security<br/>login, roles, request limits"]
    payment["payment<br/>prices, charging, check-out"]
    parking["parking<br/>check-in, check-out, history"]
    layout["layout<br/>floors, bays, spots"]
    audit["audit<br/>who did what, and when"]
    payment --> parking
    parking <--> layout
    security -.-> audit
    payment -.-> audit
    parking -.-> audit
    layout -.-> audit
```

`common`, which every part uses, holds the error format, the paging and the API guide. `parking` knows nothing about money.

## 3. The path of one request

The page token and the role count only while login is on. The audit log is the exception: it always needs an admin.

```mermaid
flowchart TB
    request["Request"] --> host{"A host name<br/>we answer to?"}
    host -->|no| refused["400"]
    host -->|yes| session["Find the session"]
    session --> limit{"Within the<br/>request limit?"}
    limit -->|no| many["429"]
    limit -->|yes| token{"Page token right?<br/>changes only"}
    token -->|no| forbidden["403"]
    token -->|yes| role{"Signed in,<br/>with the right role?"}
    role -->|"not signed in"| unknown["401"]
    role -->|"wrong role"| forbidden
    role -->|yes| controller["Controller<br/>checks the input"]
    controller --> service["Service<br/>business rules, one transaction"]
    service --> repository["Repository<br/>queries"]
    repository --> database[("Database<br/>unique and check rules")]
```

## 4. Check-in, and two people wanting one spot

Both people pass the friendly checks at the same moment. The database still lets only one through (D-006).

```mermaid
sequenceDiagram
    actor A as Attendant A
    actor B as Attendant B
    participant S as ParkingService
    participant D as Database
    A->>S: Check in car 1 to spot 5
    B->>S: Check in car 2 to spot 5
    S->>D: A: is spot 5 free?
    D-->>S: Yes
    S->>D: B: is spot 5 free?
    D-->>S: Yes
    S->>D: A: mark occupied, save the record
    D-->>S: Saved
    S-->>A: Checked in
    S->>D: B: mark occupied, save the record
    D-->>S: Refused by the spot's version or a unique rule
    Note over S,D: Everything B's request did is undone
    S-->>B: 409, choose another spot
```

## 5. Check-out with a payment

With payments off, or when the stay is free, the car is checked out at once. Otherwise there are three steps, and the gateway is called while no transaction is open (D-022).

```mermaid
sequenceDiagram
    actor U as Attendant
    participant C as CheckOut
    participant P as Payments
    participant G as Gateway
    U->>C: Check out, with the agreed amount
    C->>P: 1. Open
    alt The agreed amount is missing or no longer right
        P-->>U: 402, with the amount due
    else The amount is right
        P->>P: Save a pending payment with a new key
        C->>G: 2. Charge, with that key
        alt Approved
            G-->>C: Approved
            C->>P: 3. Settle
            P->>P: Save the payment and the check-out together
            P-->>U: Checked out
        else Declined
            G-->>C: Declined
            C->>P: 3. Settle
            P-->>U: 402, the car stays checked in
        else No answer
            C-->>U: 503, the payment stays pending
            Note over U,G: The next check-out uses the same key, so the driver is not charged twice
        end
    end
```

## 6. The life of a payment

```mermaid
flowchart LR
    start(["Payment starts"]) -->|"saved before the<br/>gateway is called"| pending["Pending"]
    pending -->|"approved"| approved["Approved<br/>the car is checked out too"]
    pending -->|"declined"| declined["Declined<br/>the car stays, try another card"]
    pending -->|"no answer"| again["Ask again<br/>with the same key"]
    again --> pending
```

One stay can have many declined payments, but only one that is pending or approved. A unique rule in the database sees to that.

## 7. Signing in

```mermaid
sequenceDiagram
    actor U as User
    participant W as Website
    participant S as SessionController
    participant D as Database
    U->>W: User name and password
    W->>S: POST /api/v1/session
    S->>S: At most 5 tries a minute for one name
    S->>D: Find the user
    S->>S: Check the password with Argon2id, at most 8 at once
    alt Right
        S->>S: New session number and new page token
        S->>D: Audit log: signed in
        S-->>W: Session cookie that scripts cannot read
        W-->>U: The pages for this role
    else Wrong
        S->>D: Audit log: sign-in failed
        S-->>W: 401, the same answer for a wrong name or password
    end
```

A session ends after 30 minutes without use, or at once when the user signs out.

## 8. The database

```mermaid
erDiagram
    floor ||--o{ bay : has
    bay ||--o{ spot : has
    spot ||--o{ parking_record : "is used in"
    parking_record ||--o{ payment : "is paid by"
    floor {
        bigint id PK
        varchar name UK
    }
    bay {
        bigint id PK
        bigint floor_id FK
        varchar name "unique on its floor"
    }
    spot {
        bigint id PK
        bigint bay_id FK
        varchar spot_number "unique in its bay"
        varchar status "AVAILABLE or OCCUPIED"
        bigint version
    }
    parking_record {
        bigint id PK
        varchar license_plate
        bigint spot_id FK
        timestamp checked_in_at
        timestamp checked_out_at "empty while parked"
        bigint active_spot_id UK "one car per spot"
        varchar active_plate UK "one spot per car"
    }
    payment {
        bigint id PK
        bigint parking_record_id FK
        bigint active_record_id UK "one charge per stay"
        varchar idempotency_key UK
        bigint amount_paise
        varchar method
        varchar status "PENDING, APPROVED or DECLINED"
        timestamp created_at
        timestamp settled_at
        bigint version
    }
    app_user {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar role "ATTENDANT or ADMIN"
    }
    audit_event {
        bigint id PK
        timestamp happened_at
        varchar username "copied, not linked"
        varchar role
        varchar action
        varchar subject
    }
    login_setting {
        int id PK "one row only"
        boolean login_required
    }
    payment_setting {
        int id PK "one row only"
        boolean payment_required
    }
```

The two `active_` columns in `parking_record` are filled while the car is parked and empty afterwards. A unique column accepts many empty values, so history can grow while a second active record is refused.

## 9. How it would be hosted (Proposal)

Not built. It is one way to take the application live, and [BACKLOG.md](BACKLOG.md) lists what is missing first.

```mermaid
flowchart LR
    user["Browser"] -->|HTTPS| edge["One web address"]
    edge -->|"pages"| files["Built website<br/>CDN or web server"]
    edge -->|"/api"| api["Spring Boot API"]
    api --> db[("Managed PostgreSQL")]
    api --> provider["Real payment provider"]
    api -.-> watch["Health, errors, response times"]
```
