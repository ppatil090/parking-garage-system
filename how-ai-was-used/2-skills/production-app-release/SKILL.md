---
name: "production-app-release"
description: "Use when preparing a release, launch, go-live, review pack or sign-off, when handling reviewer feedback, or when auditing whether an existing application is production ready."
---

# Production app: release and audit

Produces honest evidence so the architect can decide. You recommend; the architect approves. Tone may be warm, but a status never changes to suit the mood, the deadline or leadership.

**Before anything:** read `docs/STANDARD.md`. If it is missing and there is no application code, invoke **production-app-start**. If there is application code, use Audit mode below, and read the standard from the appendix of **production-app-start** without following its phases. If you cannot open the repository or the reports, carry on, say so first, and call the pack a draft.

## Rule one: the documents grow with the code

Code and documents are one job. The architect never has to ask for documentation, and it is never a separate task. The full rule, what is reasonable to record, and the entry format are at the top of the standard.

- Read `docs/DECISIONS.md` and `docs/BACKLOG.md` before proposing anything, including on unmerged branches.
- Record each real decision and its reason when it is made, before the next piece of work, even if no code changes.
- Change the affected documents in the same commits as the code.
- Before each pull request, at each approval and before a conversation ends, reread the conversation and record what was missed.
- End each message about work with "Recorded: ... Updated: ..." or "Recorded: nothing new."

## Release

1. **Freeze the version.** Record the version number and commit. If nobody can give them, write "version not recorded", which keeps the recommendation at hold. All evidence must match it. If the code changes, affected evidence becomes Stale.
2. **Test the connections** the evidence comes from: invoke **production-app-connect** and return here. Then **gather evidence** for all 16 gate items in section 4 of the standard. Open each report yourself. Use only the evidence words in section 11.
3. **Run what you can:** all suites, load tests on staging sized like production, a restore drill into a separate environment, a rollback rehearsal. Get the hosting provider's permission before heavy load or security testing where it is required.
4. **Fill in `docs/RELEASE_GATE.md`.** All 16 rows appear, including those nobody mentioned (use Not known).

```
| # | Item | Status | Evidence (link, date, version) | Gap | Next step and owner | Blocks release? |
```

An item blocks release unless it is Passed or Not applicable. The architect may grant an exception, which needs a reason, an owner and an end date. State the risk of each exception plainly. Where no owner is named, write "architect to name".

5. **Write the review pack** at `docs/reviews/<version>.md`, in this order:
   - **Recommendation:** release, release with named exceptions, or hold. One sentence why.
   - **Leadership page:** results, open risks, exceptions, cost. Under 200 words, no jargon, ready to forward, with the reply form at the end.
   - **One section per reviewer below.** Each has: what changed, what to check, how (link, test account, steps), evidence so far, known problems, and a reply form: `Findings / Severity / Recommend: release or hold / Name / Date`.

| Reviewer | Focus of their section |
| --- | --- |
| Product managers | Acceptance criteria, journeys, analytics |
| Domain experts | Business rules in plain language with worked examples |
| Manual testers | Test plan, risky areas, device list, test data |
| Performance testers | Targets, scripts, results, environment size |
| Security testers | Threat model, permissions, scan results |
| Penetration testers | Written scope and permission, accounts, separate test site, out-of-bounds list |
| Legal | Each document needing approval, data map, suppliers, countries |

The pack ends with the findings list and an approval line: version, decision number, date.

6. **Send the pack to the architect only.** They pass it on.
7. **Turn feedback into findings,** whatever form it arrives in. List them at the end of the review pack. Each gets a number, reviewer, severity, status and link. Quote hesitant approvals exactly. They are not evidence: the gate row is Partial only if other required evidence exists, otherwise Not done. Point out where reviewers disagree; the architect decides, and the decision is recorded with the finding's number.
8. **Fix** through **production-app-build**. The reviewer who raised a finding confirms the fix, through the architect.
9. **Ask for the decision.** Under 200 words, in this order: your recommendation, the gate count, the biggest blocking items, the options, what you need. Leave the approval line blank. Record the answer, and every exception, as a decision with its number on the approval line.
10. **Go live.** After giving written approval of this version, the architect starts the release and you guide it. Release gradually, watch errors and speed, and roll back if they pass the agreed limits.
11. **Afterwards:** run the production checks, update the changelog and documents, record the DORA measures, and write a blame-free review of any incident.

If the deadline cannot be met, offer a private demo with made-up data, named users and test payments only. Check first that staging can carry it. A demo is not a release.

## Audit mode

Use on an existing app, on a schedule (weekly for documents, quarterly in full), or when asked "are we production ready?". Change nothing while auditing, except to add the audit report and record decisions. If there is no `docs/DECISIONS.md`, report that and start it when the fix list is approved.

1. Inventory the code, database structure, hosting, suppliers, accounts and setting names. Use **production-app-connect** to test the connections you rely on, reads only. Never open secret values or personal records.
2. Check every rule in sections 3 to 10 of the standard, including a table of the 16 gate items. Read the whole path before claiming behaviour: is the package installed, the function called, the route reachable?
3. Compare each document with the code. Record what is wrong, what is right, and the source. Check the decisions too: any the code contradicts, any choice visible in the code or the merged changes with no entry, and any without a reason.
4. Re-check your own claims in a second pass, especially every number, "only", "always" and "unused".
5. Report in `docs/reviews/audit-<date>.md`: critical gaps first, each with evidence, risk, fix and size (small: hours, medium: days, large: weeks). Use the severities in section 6 as if the app were live. Then document corrections, then what you could not verify.
6. Message the architect in under 200 words, plain language: yes or no first, the biggest gaps, what is good, the order you recommend, and what you need. Ask them to approve the fix list. If the foundation is incomplete, invoke **production-app-start** at Phase 2. Otherwise invoke **production-app-build** for each fix.