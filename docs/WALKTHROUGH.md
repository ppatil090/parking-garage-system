# Walkthrough

A short tour of the application, then the questions that come up most.

## Nine-minute demo

Check first that login and payments are both off. Steps 1 to 4 and 7 show the scope of the brief. Steps 5 and 6 are extras.

1. **Garage page.** 40 spots free, 8 taken. Tick "Available only".
2. **Check in** a car to a free spot. Try the same plate again: refused, and the message names the spot.
3. **Check out** by clicking the car. Open **History**: both times are there.
4. **Mark a spot occupied** by hand, then try to do the reverse on a spot with a car. There is no button, and the API refuses too.
5. **Switch login on.** Sign in as `attendant`: no layout page. Sign in as `admin`: open layout setup and the audit log, then switch login off.
6. **Payments.** On the Payments page, switch them on. Check out a parked car: the amount appears. Pay with "Declined", then "No answer the first time" twice. The list shows one declined and one paid. Switch payments off again.
7. **API page** (`/api-docs`). Follow the four steps at its top. The website uses exactly these calls.

Files worth having open: `ParkingService.java`, `V1__create_garage.sql`, `ParkingApiTests.java`.

## Questions and answers

**Why Java, Spring Boot and Angular?** The brief allows any language and suggests the one you are most fluent in. The architect's work experience is in Java, Spring Boot and Angular (D-003).

**What if two people take the same spot at once?** The service checks first, to give a clear message. If both pass the check, the database lets only one through: each spot has a version, and the active spot and active plate are unique. The test sends six requests at the same moment, ten times, and one wins each time.

**Why not lock the row?** Locking works only where the code remembers to lock. A unique rule holds whatever the code does.

**Why store the status? Could you work it out from the records?** The brief asks to change it by hand, so a spot can be occupied with no car on record. The cost is two facts that must agree, so they change in one transaction.

**What happens if someone marks a spot available while a car is in it?** Refused, with advice to check the car out. The brief does not cover this. Doing it silently would leave a car recorded in a free spot.

**Why check-ins as their own address, not an update to the spot?** A check-in creates a record with its own time and history. Changing a spot's status does not.

**The brief said no login. Why is it there?** It is an extra, for demonstration only, and not part of the brief (D-011). It is off by default. With login and payments both off, the application does what the brief asks and nothing more is needed to use it. Only the Login switch and the Payments page still show that the extras exist.

**Is a login switch safe?** For a demo, yes. In real use it is a hole, so one setting removes the switch. While it is off, the audit log stays closed.

**Where are permissions checked?** On the server, in one list in `SecurityConfig.java`. The website only hides what would be refused. A call nobody wrote a rule for needs an admin. A test goes through every call with every role.

**Why a session cookie and not a JWT?** Scripts cannot read the cookie, and signing out ends it at once. A JWT stays valid until it runs out. The price is memory on the server, which a second server would have to share.

**Is this event-driven?** Inside the application, yes: services announce what happened and the audit log listens. There is no Kafka, because there is one listener. A second system that must react would change that.

**What about distributed transactions?** One database needs one ordinary transaction. Payment adds a second system, which cannot join it. So the payment is saved as pending first, then the gateway is called, then the result and the check-out are saved together. If anything fails in between, the next try sends the same key and nobody pays twice.

**The brief has no payments. Why are they there?** They are an extra feature, added by the architect (D-021). They are off by default, and check-out then works exactly as the brief describes.

**What if the payment works but the check-out fails?** The payment stays pending and the car stays in. Checking out again asks the gateway with the same key, gets the first answer and lets the car out. A test does exactly this.

**How would you connect a real provider?** Replace one class, `DummyGateway`. The provider's page collects the card, so numbers never reach us. Refunds, receipts and messages from the provider would come with it.

**What is retried?** Reading, up to three times. Never a check-in: without an answer, nobody knows whether it was saved, so the website says so and shows the current state.

**What would you add for security?** Sign-in through the company's identity provider with two-factor, a separate account with narrow rights for each connected system, HTTPS, and deletion of old plates. A plate with times is personal data. See `SECURITY_COMPLIANCE.md`.

**Did you test it under load and attack it?** Yes, with AI agents, on copies. 200 users at once with 170,000 past visits: 95% of answers within 0.4 seconds, none failed. The attacks found four medium problems, now fixed. Good example: a hostile website could have reached the app through a DNS trick while login is off. It is not an outside penetration test, which is still needed.

**How would you deploy it?** See the end of `ARCHITECTURE.md`. First changes: PostgreSQL instead of H2, and a test site.

**Why H2?** Nothing to install for a two-hour exercise. The tables are written to suit PostgreSQL, but that has not been tested.

**What are the weak points?** No screen to manage users. Sessions and limits work for one server only. Screens do not refresh when someone else makes a change. The history and audit screens have no automatic tests. One garage only.

**Why not Ant's own drop-down menu and switch?** They do not tell screen readers what they are. The browser's menu does, so it is used with Ant's look.

**How did you use AI?** The architect set the scope, the stack and the rules, and approved a written spec before any code. Claude proposed the design, wrote the code and tests, and checked the tests by breaking the code on purpose. `DECISIONS.md` shows who decided what. More in [how AI was used](../how-ai-was-used/README.md).

**Can AI test its own work?** Only in part. Separate agents help, and so do tests that were seen to fail when a rule was broken on purpose. An outside test is still needed.

**What if the payment service is down?** Cars that owe money cannot leave. An admin can switch payments off, and the open payment stays on the list to be settled by hand.

**What comes first on the way to real use?** Tests on PostgreSQL. The checks already run on GitHub, and a failed one blocks the merge (D-032, D-033). The full order is in [GOING_LIVE.md](GOING_LIVE.md).
