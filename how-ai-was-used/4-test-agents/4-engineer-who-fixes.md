# Fix the confirmed findings

You are the engineer fixing findings from a security test of a small parking garage app owned by the user, who asked for this. Repo: <repository>, branch build/security-and-load (already checked out; stay on it). Spring Boot 4.2.1 API (Java 25, Jackson 3, Spring Security 7, H2, springdoc 3) in backend, Angular 22 in frontend. You are the only writer now; a reviewer will check your diff afterwards. Do NOT commit, push, switch branches or edit anything in docs/, README.md or CLAUDE.md (the lead does documents and commits). Do not touch the running demo on ports 8080/4200 or its database backend/data.

Read first: CLAUDE.md (hard rules: never write a plate to a log; made-up plates only; never edit a merged migration), docs/DECISIONS.md, then backend/src/main/java/com/parkinggarage/{security,common,layout,parking,payment} and the existing tests, and match their style: small classes, plain-English comments that say why, plain-English messages, no em dashes. Keep the diff small and explainable; the owner must be able to explain every line. No new dependencies.

IMPORTANT TIMING: a load test is measuring on this machine on port 8091. Read and write code and tests now, but before running any Maven, Java or npm command wait until nothing listens on it: until ! lsof -nP -iTCP:8091 -sTCP:LISTEN >/dev/null; do sleep 5; done   (it restarts its copy once or twice, so require it to be free for about 60 seconds in a row). If it is still busy after 10 minutes, go ahead.
Commands: source <repository>/env.sh in each new shell (zsh); (cd backend; sh ./mvnw -o -q -B verify) for all, add -Dtest=ClassName for one; frontend: export NG_CLI_ANALYTICS=false CI=1; npx prettier --check src; npx ng test --watch=false; npx ng build.

Work test-first: for each item write a failing test, see it fail for the right reason, fix, see it pass. Findings were reproduced on a running copy, so where MockMvc bypasses the layer in question (Tomcat, firewall), test over real HTTP on a random port, as SessionCookieTests does.

FIX:
M1. Any Host header is accepted, so DNS rebinding defeats the cross-site protection while login is off. Add an allow-list of host names (StrictHttpFirewall.setAllowedHostnames or equivalent) from a property app.allowed-hosts with default localhost, 127.0.0.1 and [::1]. Verify what form getServerName gives for IPv6 and case differences. Refusal must be a clean 4xx in our problem format. The Angular dev proxy (forwards Host localhost:4200), /health and /api-docs must keep working.
M2. A plate search can reach the log. (a) GET /parking-records?plate=ZZ92PCT%zz (or %ff) gives 500 and logs the plate through Tomcat's InvalidParameterException in ApiExceptionHandler's catch-all; answer 400 and never log the message. Also consider whether the catch-all can log other exceptions whose messages hold request input. (b) A raw | in the query makes Tomcat's Http11Processor log the request line at INFO; logging.level.org.apache.coyote.http11.Http11Processor=WARN was verified to stop it.
L1. 500s that must be 400: page so large that page*size exceeds Integer.MAX_VALUE, on all six lists (common/PageResponse.java); broken percent-encoding in any parameter (same as M2a); an unpaired surrogate in the sign-in password or user name.
L2. Requests refused by Spring's firewall (;x=1, //, %252e, odd methods) and the /error path answer in a different JSON shape and echo the path (direct /error gives status 999). Use our problem shape for both. Pages from Tomcat itself (%00, %2f, header too large) are accepted as they are.
L3. Floor and bay names accept control, invisible and surrogate characters, so blank or look-alike names are possible. Refuse them with a plain message; ordinary letters of any language must still work.
L4. JSON numbers are silently converted: spotId 4.9 parks in spot 4, {"required":-1} switches login on, {"name":true} makes a floor called "true". Refuse with 400.
L5. The API accepts and returns YAML; make it JSON only. /v3/api-docs and the API page must keep working.
L6. Plates: ß, ı, ſ and ﬁ become other letters when capitalised. Only a-z may be converted; the rest must be refused. The stated rule stays: spaces and hyphens are ignored. Also refuse line breaks inside a plate rather than removing them.
Hardening, only if each is a few lines: Referrer-Policy (plates travel in web addresses) on API answers and the website's index.html; form-action in the website's content policy; SameSite=Strict on the XSRF-TOKEN cookie; a limit of about 1 MB on JSON bodies (for example Jackson's document length constraint) with a clean 4xx.

DO NOT change: last-name-wins on simultaneous floor renames, HEAD/OPTIONS needing admin, sessions surviving a login off/on cycle, the documented dev-only ws: in the policy, business rules, or the look of the site.
The load tester may send more findings later through the lead.

If a finding turns out to be wrong or a fix would be out of proportion, say so instead of forcing it. Finish with the full backend verify and the frontend checks. Final message: per item, what you changed (file:line), the test that proves it and that you saw it fail first; anything not fixed and why; any behaviour change an API caller could notice; exact test totals.

## Sent later, when the load test had finished

The load test is finished: port 8091 is free, so you may run builds now. Add these three confirmed findings to your list, same rules (small diff, test first where a test is meaningful).

P1. Lists slow down with long history. At 157,000 records GET /parking-records took 68 ms alone and p95 971 ms with 50 users; /payments is worse. Cause (H2 query plan): the generated inner joins make H2 start at floor, join every record and then sort. Fix without migration: left join fetch from the record outwards (r.spot, bay, floor) in the search queries of parking/ParkingRecordRepository.java and payment/PaymentRepository.java, with a separate countQuery. In plain SQL this brought 45 ms down to 0.06 ms. Not yet proven through Hibernate: look at the SQL it generates and at EXPLAIN, and measure before/after on a throwaway H2 FILE database with about 100,000 made-up records in your scratch folder <scratch folder>/sec/fix. Do the plate search and active=true too if the "(:plate is null or ...)" condition keeps the index from being used, but only if the code stays simple; otherwise report the figures and leave it. Results, order and totals must stay the same.

P2. 50 simultaneous sign-ins with different names ran a 512 MB server out of memory (Argon2 needs about 16 MB each) and gave 500. Limit how many password checks run at once (for example a Semaphore of 8 around the check in security/SessionController.java), always released, with a short wait and then our normal 503 with Retry-After. It must not reveal whether a user exists.

P3. Rare deadlock when one car is checked out several times at once (spot and parking_record updated in different orders). spring.jpa.properties.hibernate.order_updates=true gave 0 deadlocks in 546,494 requests. Add it with a one-line reason.

Do NOT change: the pending payment left behind when a free and a paid check-out overlap (goes to the backlog), or the 300 requests a minute shared by one address while login is off.

Include these in your final report in the same form.
