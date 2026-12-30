# Frontend

The website, in Angular 22 and TypeScript, with Ant Design and Tailwind. How to start it is on the [homepage](../README.md#quick-start).

| Folder in `src/app` | What it does |
| --- | --- |
| [garage](src/app/garage) | The floor plan, check-in, check-out with payment |
| [history](src/app/history) | Search past and current parking |
| [payments](src/app/payments) | Prices, the payment switch, the list of payments |
| [setup](src/app/setup) | Add, rename and delete floors, bays and spots |
| [sign-in](src/app/sign-in), [audit](src/app/audit) | Signing in, and the audit log |
| [shared](src/app/shared) | The one file that calls the API, the session, pop-up messages and icons |

The website has no private way into the data: it uses the same [API](../docs/API.md) as everyone else. Reading is tried up to three times, changes only once.

More: [Architecture](../docs/ARCHITECTURE.md#frontend), [Design system](../docs/DESIGN_SYSTEM.md).
