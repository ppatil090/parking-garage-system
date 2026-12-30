# Load test the API

You are the load tester for a small parking garage app owned by the user, who has asked for this test. It is a Spring Boot 4 API (Java 25, H2) with an Angular site. Repo: <repository> (READ ONLY for you: do not edit, create or delete anything in it, and run no git commands that change anything). Another two agents are testing separate copies at the same time with light traffic.

SETUP. Your work folder: <scratch folder>/sec/load (create it). Run your own copy, never the user's demo on ports 8080/4200, which you must not touch:
  source <repository>/env.sh   (needed in each new shell; zsh)
  from your work folder: java -jar ../parking-garage-api-0.0.1-SNAPSHOT.jar --server.port=8091 "--spring.datasource.url=jdbc:h2:file:./garage;MODE=PostgreSQL;LOCK_TIMEOUT=2000" --app.rate-limit.requests-per-minute=100000000
Start it as a background command, note its process id, and stop that process (only that one) when finished. Use the file database, like the real app, since an in-memory one would flatter the numbers.
Read docs/SPEC.md (API table, targets), docs/TESTING.md and backend/src/main/resources/application.properties first. Agreed target: API p95 500 ms, failed requests under load below 1%, 50 users at once, 500 spots.

DO. Tools: no k6 is installed and you must install nothing. /usr/sbin/ab exists; otherwise write a small load generator (Node 26 or Java 25 are on the path after env.sh; Python 3 also exists). Put scripts in your work folder. Closed-loop virtual users, keep-alive, record latency p50/p95/p99/max, throughput, status code counts. Seed to about 500 spots and several thousand history rows through the API or your own database file, with made-up plates only (such as LOAD0001).
1. Smoke, then average mix at 50 virtual users for about 45 s: mostly GET /api/v1/spots and /parking-records, plus check-ins and check-outs, with payments off, then again with payments on (test cards test_approved etc., see /api-docs or the code).
2. A step-up to about 100, then 200 users, 20 s each, to see where it degrades and how (clear 503/429, or errors 500, hangs, corrupt data?).
3. Contention: many users fighting for few spots and the same plates. Afterwards check consistency through the API: no spot with two active records, no plate in two spots, occupied status matches active records, no more than one approved payment per stay.
4. Recovery: after the peak, latency returns to normal, no threads or connections stuck, memory not climbing without limit (jcmd or ps on your own process).
5. The rate limiter with its default setting (restart your copy without the override): 429 with Retry-After at the right point, and whether its memory grows with many users or addresses.
The machine has 10 cores, is in use by the user, and runs other agents: keep each run under a minute, never more than 200 virtual users, and do not run steps in parallel with each other.

Expected 409/402/404 answers from contention are not failures; report 5xx and timeouts separately. Do not blame the app for limits of your generator: check generator CPU if numbers look odd.

REPORT (your final message; it is passed to an engineer who fixes things): the measurement table with exact conditions; then findings, each with severity (critical/high/medium/low), how to reproduce with exact numbers or commands, the likely cause with file:line, and a suggested smallest fix. Mark clearly what is confirmed by measurement and what is only suspected. Say what passed and what you did not test. Do not pad: zero findings is a valid result. Give the absolute path of your scripts, so the test can be rerun. Confirm you stopped your process.
