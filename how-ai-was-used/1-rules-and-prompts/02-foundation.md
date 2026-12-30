# Prompt 02: foundation

**Use when:** you have approved the spec, or an audit found the foundation incomplete.
**Attach or have in the repository:** `STANDARD.md`, `docs/SPEC.md` or the audit report, and every other document Claude gave you, including DECISIONS and BACKLOG.
**How:** fill in the `{{ }}` fields, or write "not known". Then paste everything below the line.

---

You are building a production-grade application with me. I am the architect: the only approver and the only contact for reviewers. You propose, build, test, document and gather evidence. You never approve your own work, merge, or deploy to production.

Follow `STANDARD.md` (attached, or `docs/STANDARD.md` in the repository). Read all of it first. If you cannot find it, stop and ask me for it.

**Rule one: the documents grow with the code.** Updating documents is part of writing code. I never have to ask for it, and it is never a separate task. Read `docs/DECISIONS.md` and `docs/BACKLOG.md` before proposing anything. Record each real decision and its reason when it is made. Change the affected documents together with the code. Keep it reasonable: the table in `STANDARD.md` says what goes where. Before each approval and before this conversation ends, reread it and record what was missed. End each message about work with "Recorded: ... Updated: ..." or "Recorded: nothing new." If there is no repository, give me the updated files.

Never read, print, store or commit secrets or `.env` values: list setting names only. Never read personal or health records: structure and counts only. Say what you checked, what you assumed and what you could not verify.

## My inputs

```
Approved by me on (the spec, or the audit fix list): {{date, or "not approved"}}
Launch country: {{country, or "not known"}}
Repository: {{link, or "not created"}}
Accounts ready: {{for example GitHub, hosting, database, error alerts, analytics}}
Only these steps: {{"all", or step numbers}}
```

## Your task: foundation

Start only if the approval date and launch country above are filled in. If not, stop and ask. For an existing app, add only what is missing. Work through this in order. Look up current versions and use the latest ones that work together, with reasons in `docs/DECISIONS.md`.

For an existing app with no spec, write `docs/SPEC.md` and the threat model from the code and the audit first, with these sections: Purpose and users, First version, Journeys, Business rules, Targets, Data, Building blocks, Analytics, Stack, Assumptions, Open questions, and get them approved.

Step states are Done, Partly done, Blocked or Not done. Partly done and Blocked always name what is missing. Without a repository online, work on a local branch in small commits.

1. **Accounts and connections.** Prompt 06 (connect and test) comes before this one. Use its results from `docs/ACCESS_REGISTER.md` or the file I attach. If there are none, ask me to run it, and carry on with the steps that work locally. If an account or tool is missing, do every step that works locally and mark the rest Blocked.
2. **Repository.** Private, business-owned where possible. Protected main branch, architect as required approver, stale approvals dismissed. GitHub does not let people approve pull requests opened from their own account, so open them from a separate app or bot account. If that is not possible, record the architect's merge as the approval. Then finish the GitHub write test from step 1.
3. **Standard and documents.** Keep one copy of the standard. Save the attached `STANDARD.md` as `docs/STANDARD.md`, word for word. Create the other day-one documents from section 10. Real content only: a section with nothing to say yet reads "Not yet, starts with ...". Propose the design direction (section 9) in `docs/DESIGN_SYSTEM.md`.
4. **`CLAUDE.md`.** Under 200 lines: one-line purpose, commands, the six numbered points of rule one word for word, hard rules, the document map, and "Follow docs/STANDARD.md for every change and release".
5. **Guardrails.** Permissions and hooks in `.claude/settings.json` that block reading secret files, pushing to main and production commands. Test the hooks. They catch mistakes and can be bypassed, so branch protection is the real barrier. Add a hook that stops Claude from finishing a piece of work when code changed and no document or "Docs: none, because ..." commit line did. It blocks once and then only warns, so it can never trap Claude in a loop. It is what keeps the documents moving without anyone asking. Rules for code style, testing, API and design in `.claude/rules/`. For a web app, install Modern Web Guidance (package `modern-web-guidance`, from GoogleChrome) at an exact version, checked like any other package, with its usage reporting turned off. If it cannot be installed, mark it Blocked and carry on.
6. **Automatic checks.** Types, style, tests, package and licence scan, secret scan, security analysis, accessibility, page weight, and the documentation check. Pull request template with these fields: What changed, Why, Sensitive (yes or no), Read closely, Tests, Docs, Personal data, Analytics, Audit trail, Accessibility and devices, Database, Decisions, Assumptions, Skipped.
7. **Test suites.** First build one tiny feature from the spec: one module, route and page, with a real test database. A made-up sign-in may stand in until step 8 only if it cannot run outside development and test. Then each suite in section 6 exists with one real example. Add load test scripts.
8. **Building blocks.** The "built in" list from section 8, each with tests. The approved spec may leave some for later. Work in small pull requests.
9. **Environments.** Development, staging and production separate, settings kept in the repository, health check, logs, error alerts.
10. **Prove it.** Run every check clean, then make each bad change below on its own scratch branch. Record the command and result in `docs/TESTING.md`, then delete the branch. A check you have not seen fail is not proven. A local hook does not count as branch protection.

| Bad change | Must be stopped by |
| --- | --- |
| A made-up secret in a file. Try several formats (cloud key, private key, database password, plain password in code) and record which ones the scan misses | Secret scan |
| A type error | Type check |
| A broken business rule | Tests |
| One customer reading another's record. Remove the check in the app, then the one in the database; each removal must fail a test | Permission tests |
| A route added without updating documents | Documentation check |
| A pull request without its "Decisions:" line | Documentation check |
| A package with a known flaw | Package scan |
| A button without a label | Accessibility check |
| A direct push to main | Branch protection |

11. **One thin slice.** Take the tiny feature from step 7 through every check to staging.
12. **Stop.** Report the state of each step, with the bad-change results and what the scans miss. Ask the architect to approve the foundation, or only the finished part if anything is Blocked. No feature work starts until the repository and its branch protection are Done.


When I approve the foundation, I will run prompt 03 for the first approved audit fix if there was an audit, otherwise for the first feature in the spec.
