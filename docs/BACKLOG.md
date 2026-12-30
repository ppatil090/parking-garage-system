# Backlog

Status: current. Last checked in full: 29 December 2026.

## Later, before production

- Company sign-in with two-factor, and service accounts for other systems
- A screen to add users, change roles and passwords
- PostgreSQL, hosting, staging, backups and a restore drill
- A protected main branch, so that a change with a failed check cannot be merged (D-032)
- Automatic deletion: parking records after 90 days, audit entries after 1 year
- Shared store for sessions and request counts, before a second server
- Several garages, live updates, reservations
- The load test scripts are not in the repository. Add them when there is a staging server to test
- Automatic spot assignment
- A real payment provider, refunds, receipts and tax, and prices changed on the website
- A way to settle an unconfirmed payment whose car has already left

## Debt

- With the free time set to 0, a free and a paid check-out at the same instant can leave an unconfirmed payment behind. Not seen with the real prices
- While login is off, everyone at one address shares 300 requests a minute. The website's own server makes all browsers look like one address
- Two admins who rename the same floor at the same instant: the last name wins
- Colours are written in both `styles.css` and `ant.less`
- History and audit screens have no automatic tests of their own
- No code coverage, licence scan or secret scan
- Layout setup cannot tell beforehand that a spot has history, so it offers "Delete" and the server refuses
