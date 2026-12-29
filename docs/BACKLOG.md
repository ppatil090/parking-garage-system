# Backlog

Status: current. Last checked in full: 29 December 2026.

## Later, before production

- Company sign-in with two-factor, and service accounts for other systems
- A screen to add users, change roles and passwords
- PostgreSQL, hosting, staging, backups and a restore drill
- GitHub with protected main branch and automatic checks
- Automatic deletion: parking records after 90 days, audit entries after 1 year
- Shared store for sessions and request counts, before a second server
- Several garages, live updates, reservations, pricing
- Automatic spot assignment

## Debt

- History, setup and audit screens have no automatic tests of their own
- A spot's number can be changed in the API but not on the website
- On a phone, the forms come before the floor plan, so choosing a spot by tapping needs scrolling back up
- No code coverage, licence scan or secret scan
- While login is on, the API documentation page can read but not change, because it does not send the page token
