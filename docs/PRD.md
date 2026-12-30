# Product requirements: Parking Garage Management System

Status: Approved by the architect (D-020, and D-025 for payments). Items marked (proposal) still need the client's answer. Describes version 0.6.0. Last checked in full against the code and tests: 29 December 2026.

This document says **why** the product exists, **what** it must do and **how we know it works**. The exact behaviour, with acceptance criteria for each journey, is in `SPEC.md`. If the two disagree about behaviour, `SPEC.md` wins.

Where a statement comes from:

- **[brief]** the client's written request
- **[architect]** asked for later by the architect
- **(proposal)** our suggestion, or a guess not yet confirmed by the client

## 1. In short

The client owns a parking garage and needs a web API and a website to manage its spots and to track cars as they come and go **[brief]**.

Version 0.6.0 does everything the brief requires. It also adds history, optional sign-in with two roles, an audit log, and optional payment at check-out through a dummy gateway. It runs on one computer with made-up data, and it is **not ready for real use**: section 8 lists what must come first.

## 2. The problem

The brief states the need but not the pain behind it, so this table is a (proposal) to confirm with the client.

| Who | Problem | What it costs |
| --- | --- | --- |
| Attendant | Cannot see at a glance which spots are free | Drivers circle or are sent to a taken spot |
| Attendant | Cannot tell quickly where a car is | Slow answers at the exit |
| Owner | No reliable record of who parked where and when | Disputes cannot be settled |
| Other internal systems | Nothing to connect to | Work is typed twice |

## 3. Users

| User | Wants to | Status |
| --- | --- | --- |
| **Attendant** | Find a free spot, check cars in and out, take payment, find a car | Served |
| **Admin** | Set up the garage, see who did what, control sign-in | Served |
| **Other internal systems** | Read and change the same data through the API **[brief]** | API ready and documented. Secure access comes later |
| **Driver** | Park without delay, pay the right amount once | Not a user of this product. Pays through the attendant |

## 4. Goals and how we measure them

**Goals of this version**

| # | Goal | Measure | Result |
| --- | --- | --- | --- |
| G1 | Occupancy is always right | No spot ever holds two cars, and no car two spots, even at the same moment | Passed: simultaneous check-ins, exactly one wins every time |
| G2 | The API and the website both cover the whole brief | Every **[brief]** requirement in section 6 works in both | Passed |
| G3 | It feels immediate | 95% of API answers within 500 ms | Passed on the architect's Mac: 95% within 28 ms with 50 users and 500 spots, and within 104 ms with 170,000 records of history. Not tested on a server |
| G4 | Pages stay light | Under 250 KB of compressed script | Passed: 141 KB on the garage page, at most 196 KB elsewhere |
| G5 | Everyone can use it | No WCAG A or AA failure found by an automatic scan, and usable on a phone | Passed. Not tested with a screen reader |

**Measures once it is in real use** (proposal). The client must confirm them, and today's figures must be known first.

| Question | Measure | First target |
| --- | --- | --- |
| Is it quick at the entrance? | Time from opening the garage page to a finished check-in | 15 seconds for half of all check-ins |
| Can the numbers be trusted? | Spots whose status differs from a walk through the garage | Fewer than 1 in 100 |
| Is it really used? | Occupied spots with a car on record, not marked by hand | More than 95 in 100 |

## 5. Not in this product yet

These are choices, not oversights. Each can come later if the client needs it.

- Real money: a real payment provider, refunds, receipts, tax, and prices changed on the website
- Reservations
- More than one garage
- Types of spot or vehicle, such as electric or disabled parking
- Number plate cameras and barriers
- Choosing the spot for the driver automatically
- Screens that refresh when someone else makes a change
- A phone app. The website works on phones

## 6. What it must do

**Must** is required by the brief. **Should** was added because the product is weaker without it, or because the architect asked. Everything listed is built. "Proof" names an automatic test unless it says otherwise.

### Garage layout

| # | Requirement | Priority | Proof |
| --- | --- | --- | --- |
| R1 | Add, list, rename and delete floors, and bays within a floor | Must [brief] | `floorsBaysAndSpotsCanBeRenamed`, `deletingWorksFromTheInsideOut` |
| R2 | Add, list, rename and delete spots, each with a unique ID | Must [brief] | `aNewSpotIsAvailableAndCarriesEveryRequiredField`, `aSpotNumberIsUniqueInItsBayOnly` |
| R3 | Nothing disappears by surprise: a floor with bays, a bay with spots, or a spot with history cannot be deleted | Should (proposal) | `deletingWorksFromTheInsideOut`, `aSpotWithHistoryCannotBeDeleted` |
| R4 | The setup page explains how to add, rename and delete | Should [architect] | `setup.spec.ts` |

### Spots

| # | Requirement | Priority | Proof |
| --- | --- | --- | --- |
| R5 | List all spots with their status, available or occupied | Must [brief] | `spotsCanBeListedByStatus` |
| R6 | List only the available spots | Must [brief] | `spotsCanBeListedByStatus`, `garage.spec.ts` |
| R7 | Mark a spot occupied or available by hand | Must [brief] | `statusCanBeChangedByHandUnlessACarIsParked` |
| R8 | A spot with a checked-in car cannot be marked available by hand | Should (proposal, D-005) | Same test |

### Cars

| # | Requirement | Priority | Proof |
| --- | --- | --- | --- |
| R9 | Check a car in to an available spot, and record the time | Must [brief] | `checkInOccupiesTheSpotAndCheckOutFreesIt` |
| R10 | Check a car out, free its spot, and record the time | Must [brief] | Same test |
| R11 | Refuse a taken spot or a car that is already parked, and say why | Should (proposal) | `anOccupiedSpotIsRefusedAndNothingChanges`, `aParkedCarIsRefusedAndTheMessageNamesItsSpot` |
| R12 | Keep past visits, searchable by plate | Should (proposal) | API: `platesAreTheSameHoweverTheyAreTyped`. History page: by hand |

### Access and accountability

| # | Requirement | Priority | Proof |
| --- | --- | --- | --- |
| R13 | Sign-in can be switched on or off for the whole application. Off at first, because the brief asks for none | Should [architect, D-011] | `withLoginOffEverythingWorksExceptTheAuditLog`, `anyoneSwitchesLoginOnButOnlyAnAdminSwitchesItOff` |
| R14 | While it is on, attendants run the garage day to day. Only admins change the layout, read the audit log and switch sign-in off | Should [architect, D-012] | `everyCallAsksForASignInAndTheRightRole` |
| R15 | While it is on, record who did what, without any licence plate | Should [architect] | `theAuditLogSaysWhoDidWhatButNeverThePlate` |

### Payment

| # | Requirement | Priority | Proof |
| --- | --- | --- | --- |
| R18 | Drivers pay at check-out: 15 minutes free, then ₹50 for each started hour, at most ₹400 a day. A declined payment keeps the car checked in | Should [architect, D-021] | `everyStartedHourCostsUpToTheDailyLimit`, `anApprovedPaymentChecksTheCarOut`, `aDeclinedPaymentChangesNothingAndAnotherCardWorks` |
| R19 | Payment can be switched on or off. Off at first, because the brief asks for none. While sign-in is on, only an admin can switch it | Should [architect, D-021] | `withPaymentsOffCheckOutIsFree`, `everyCallAsksForASignInAndTheRightRole` |
| R20 | Nobody is charged twice, or an amount they did not see | Should (proposal, D-022) | `payingManyTimesAtOnceChargesOnce`, `aLostAnswerIsAskedForAgainWithTheSameKey`, `aPriceThatHasGoneUpIsShownBeforeAnythingIsCharged` |

### For other systems

| # | Requirement | Priority | Proof |
| --- | --- | --- | --- |
| R16 | A web API that takes and returns JSON, and does everything the website does | Must [brief] | All API tests. The website uses only this API |
| R17 | A page that explains the API and every parameter, with a way to try it | Should [architect] | `everythingIsDescribed` |

**Required data** [brief]. Spot: ID, floor, bay, number, status. Car: licence plate, spot ID, check-in time. All are stored and returned, and so is the check-out time.

## 7. How well it must do it

| Quality | Requirement | Now |
| --- | --- | --- |
| Correct | A check-in or check-out happens completely or not at all | Built and tested |
| Clear | Every refusal says in plain words what is wrong, on screen too | Built and tested |
| Steady | Every wait ends within 5 seconds, and nothing is half saved | Built and tested |
| Protected | Limits on requests and sign-in attempts. Typed text can never become a database command | Built and tested |
| Private | Licence plates never reach the application's log or the audit log | Built and tested |
| Accessible | WCAG 2.2 AA | Automatic scan clean. Checks by hand are incomplete |
| Available | 99.5% a month in real use (proposal) | Not applicable yet: runs on one computer |

Details: `SPEC.md` (targets), `SECURITY_COMPLIANCE.md` (threats and defences), `TESTING.md` (evidence and gaps).

## 8. Release plan

| Stage | What it means | Contents |
| --- | --- | --- |
| **Now: 0.6.0** | Demonstration on one computer, made-up data | Sections 6 and 7 |
| **Next: real use in one garage** (proposal) | Real plates and real staff. All of it is needed first | Sign-in always on, through the company's own accounts with two-factor. A way to manage users. PostgreSQL, hosting, backups and a tested restore. Automatic deletion of old records. Legal advice on licence plates. Independent security test. If drivers pay: a real provider, refunds, receipts and tax advice |
| **Then: connected systems** (proposal) | Other internal systems use the API | A separate account with narrow rights for each system. Agreed limits and notice of changes |
| **Later, if needed** (proposal) | Growth | Items from section 5, chosen from what the client learns in use |

No dates are set. The full list of work is in `BACKLOG.md`.

## 9. Risks

| Risk | Effect | What we do |
| --- | --- | --- |
| The demonstration is used with real plates | Personal data without proper protection | The README forbids it. Section 8 comes first |
| Staff forget to check cars in or out | The screen no longer matches the garage | Marking by hand corrects it. Measure it after launch. Cameras are a later option |
| Sign-in is left switched off | Anyone who can reach the app can change everything except the audit log | One setting removes the switch. Required before real use |
| Someone types a real card number | Card data where it must not be | There is no field for one, and the API accepts only the names of three test cards |
| The payment service stays away | Cars that owe money cannot leave | An admin switches payments off. Unconfirmed payments stay on the list |
| One admin has both the layout and the sign-in switch | One person holds much power | While sign-in is on, both are recorded, and the app cannot change or delete those entries |
| The code is on GitHub (D-031), but no check runs there and main is not protected | A mistake could reach main unnoticed | All checks run with one command before each release. Checks on a server come first in section 8 |

## 10. Questions for the client

The answers would change the product the most, in this order.

1. Is there one garage, or will there be several?
2. Which internal systems will use the API, and will they only read or also make changes?
3. Does the attendant choose the spot, or should the system suggest one?
4. How long may plates and times be kept, and in which country is the garage?
5. How many spots and cars, and when is the busiest hour?
6. Are the prices and the free 15 minutes right, and which payment provider will be used?

Questions for the architect are in `BACKLOG.md`.
