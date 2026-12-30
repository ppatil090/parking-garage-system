# Design choices

Status: current. Written from DECISIONS.md and the code of version 0.6.0: 30 December 2026.

The short version of why the application is built this way. Every decision, with who made it and what was rejected, is in [DECISIONS.md](DECISIONS.md); the numbers below lead there. "The architect" is the person who directed the work.

**The rule behind all of them: choose the smallest design that keeps the promise, and write down what would change it.**

## The one that matters most: the database refuses the second car

Two people can ask for the same free spot at the same moment. Both see it as free, because it is. Code that only checks first will then let both in.

So the promise is kept in the database (D-006). A parking record has two extra columns, `active_spot_id` and `active_plate`. They are filled while the car is parked and emptied when it leaves, and both are unique.

| What happens | `spot_id` | `active_spot_id` | Result |
| --- | --- | --- | --- |
| Car A parks in spot 5 | 5 | 5 | Saved |
| Car B tries spot 5 | 5 | 5 | Refused by the database |
| Car A leaves | 5 | empty | History is kept |
| Car B parks in spot 5 | 5 | 5 | Saved |

- **Why not lock the row?** A lock protects only the code that remembers to use it. A unique rule always holds, even if the code has a bug.
- **What it costs:** two columns must agree with each other. A check rule in the database makes sure they do.
- **The proof:** 229,154 requests from 50 users fighting for 5 spots, and no spot with two cars.

See it in [the check-in diagram](DIAGRAMS.md#4-check-in-and-two-people-wanting-one-spot).

## The main choices

| Chosen | Instead of | Why | What would change it |
| --- | --- | --- | --- |
| Unique rules in the database (D-006) | Locking the row | Holds even if the code has a bug | A step that must hold a spot for minutes, such as a reservation |
| Java, Spring Boot and Angular (D-003) | Python with FastAPI, which AI proposed; Next.js | The architect's work experience is in them | Not given |
| H2 now, PostgreSQL later (D-007) | PostgreSQL from the start | Runs with nothing to install | Any real use |
| A session cookie (D-013) | JWT tokens | Scripts cannot read it, and signing out ends it at once | Company sign-in, or a second server |
| Events inside the application (D-014) | Kafka or another broker | One application with one listener. The change and its audit entry are saved together | A second system that must react, such as barriers or signs |
| A pending payment with a key (D-015, D-022) | A saga or two-phase commit | One outside system. A repeated call returns the first result | One step that needs several outside systems |
| Retry reading only (D-016) | Retrying every call | After a change with a lost answer, a person must see the current state first | Every change carries its own key |
| A dummy gateway with named test cards (D-023) | A field for card numbers | No real card data can enter | Real money: the provider's own page collects the card |
| Ant Design with Tailwind (D-024) | Hand-written controls | Ready controls and icons, one consistent look | Not given |

**Left out on purpose:** Kubernetes, microservices, a cache and a message broker. Each solves a problem that has not been measured here.

## Choices about the product

- **Login and payments are extras, and off at first** (D-011, D-021). The brief did not ask for them. With both off, the application works as the brief describes.
- **Two roles, not three** (D-012). A manager role was built, then removed: once only an admin could change the layout, a manager could do no more than an attendant.
- **A parked car blocks "mark as free"** (D-005). Otherwise the spot would show as free with a car still recorded in it.
- **A spot's status is stored, not worked out.** Staff can mark a spot by hand, so a spot can be taken with no car on record.

## Short answers

**What if the payment works but the check-out fails?** The payment stays pending and the car stays in. The next try sends the same key and gets the first answer, so the driver pays once.

**What if the payment service is down?** Cars that owe money cannot leave. An admin can switch payments off, and the open payment stays on the list to be settled by hand.

**Is it event driven?** Inside the application, yes. A service says what happened, and the audit log listens.

**What are the weakest points today?** It runs on one server only, there is no screen to manage users, and screens do not update by themselves when someone else makes a change. More in [GOING_LIVE.md](GOING_LIVE.md).
