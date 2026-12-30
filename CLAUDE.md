# Parking Garage Management System

Spring Boot API in `backend`, Angular site in `frontend`. Exercise version, Level 1.

Commands: `./start-backend.sh`, `./start-frontend.sh`, `./check.sh`. Run `source env.sh` before using `java`, `npm` or `ng` directly.

Follow `docs/STANDARD.md` for every change, as reduced by D-004.

## Rule one: the documents grow with the code

1. **Read first.** Before proposing or changing anything, read `docs/DECISIONS.md` and `docs/BACKLOG.md`, including on branches not merged yet. If a request goes against an earlier decision, say so once with its number, then follow the architect's new decision.
2. **Record a decision when it is made,** before the next piece of work, even if no code changes.
3. **Change the documents in the same commits as the code.** They describe the app as it will be once that branch is merged, and name the file or folder where each thing lives. If a document has to merge before its code, mark that part "Agreed, not built".
4. **Never rewrite history.** A new decision gets a new number. Mark the old one "Replaced by D-...", or "Partly replaced by D-..." and say what still stands. While the branch is not merged yet, change the entry itself and note the earlier value ("was 5 MB").
5. **Never invent a reason.** Write "not given" and ask once. An unanswered reason goes in the backlog and is listed once more in the pull request.
6. **Close the loop.** Before each pull request, at each approval, and before a conversation ends, reread the conversation and record anything missed. End each message about work with one line: "Recorded: D-012. Updated: SPEC, DATABASE." or "Recorded: nothing new." Name any decision still waiting on an unmerged branch.

## Hard rules

- Work on a branch. The architect merges. Push only the cleaned copy, and only when the architect asks (D-031). On GitHub, every change goes through a pull request (D-033).
- Made-up licence plates only. Never write a plate to a log.
- Never edit a migration that has been merged. Add a new one.
- A rule about double parking belongs in the database as well as in the code (D-006).
