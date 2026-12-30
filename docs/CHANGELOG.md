# Changelog

## Demo folder, 30 December 2026

- `build-demo.sh` makes a folder that starts the finished application with a double-click and needs only Java 21 (D-030). The application itself is unchanged
- Recorded that the project is shared as a GitHub repository (D-031)
- GitHub runs every check for each change, and the homepage shows the result (D-032). The main branch is protected: a failed check blocks the merge (D-033)
- Added `DIAGRAMS.md`, `DESIGN_CHOICES.md` and `GOING_LIVE.md`
- Added the presentation as a PDF, in `docs/presentation/Technical-Walkthrough.pdf` (D-031)
- Rebuilt the homepage: quick start, architecture, the main problem, results and the road to production. Added `API.md` with real answers, a guide in `backend` and `frontend`, a summary at the top of the main documents, and an index of the decisions
- Added a contents page for the documents, the sources of each slide, and the tests by area. Brought back the questions and answers in `WALKTHROUGH.md`

## 0.6.0, 29 December 2026

Load, attack and penetration tests, and fixes for what they found.

- Only our own host names are answered, so another website cannot reach the API by pointing its name here
- A broken plate search, a broken cookie or an unexpected error can no longer put a plate or a cookie in the log
- Lists stay fast with a long history
- At most 8 passwords are checked at once, so a crowd of sign-ins cannot use up the memory
- Input is taken literally: spot 4.9 is refused, not turned into 4. JSON only, at most 1 MB
- Names cannot hold invisible characters. A plate with ß is refused, not turned into SS
- Every refusal by our code has the same shape. Far pages and broken characters answer 400, not 500
- Fixed a rare database deadlock when one car is checked out several times at once

## 0.5.0, 29 December 2026

- A more modern look on every page: light floors, a lamp over each bay, cars with their plate, rounded panels, and a header that stays in view
- Floors are chosen with buttons instead of a menu, and a bar shows how much of the garage is free
- While a payment is open, the check-in form steps aside so the Pay button stays in view
- Shorter header on phones

## 0.4.0, 29 December 2026

- Payment at check-out through a dummy gateway, with three test cards. It can be switched on and off, and is off at first
- Prices: 15 minutes free, then ₹50 for each started hour, at most ₹400 for each 24 hours
- Payments page with prices, the switch and every payment
- Nobody is charged twice, also when the gateway's answer is lost
- New look of controls and icons: Ant Design, with Tailwind for the styles. The garage colours stay
- Pop-ups moved to the bottom left, where they cover no buttons

## Documents only, 29 December 2026

- Product requirements document, `docs/PRD.md`
- Recorded that the repository stays local (D-019)

## 0.3.0, 29 December 2026

- Layout setup explains how to add, rename and delete, and works on the floor plan
- Spots can be renamed on the website
- While login is on, only an admin can change the layout. The manager role and its made-up user are removed
- The garage page shows free spots per floor, marks spots taken by hand, and moves to the right form when a spot is chosen
- The API page has a guide, and describes every call, parameter, field and error. It also works while login is on

## 0.2.0, 29 December 2026

- Login that can be switched on and off, with attendant, manager and admin roles
- Audit log for the admin while login is on
- Limits on requests and sign-in attempts, and an end to every wait
- Reads are tried again when the service is away for a moment
- Pop-up messages for results and problems
- Fixed in review: a page stuck on sign-in after login was switched off elsewhere, a database problem at sign-in reported as a wrong sign-in, and request counts reset by a late request
- Fixed: a wrong filter value was answered with a technical message that repeated the input

## 0.1.0, 29 December 2026

- Floors, bays and spots: add, list, rename, delete, change status
- Check-in, check-out and parking history
- Website with garage, history and layout setup screens
- Sample data, API documentation page, health check, 27 automatic tests
