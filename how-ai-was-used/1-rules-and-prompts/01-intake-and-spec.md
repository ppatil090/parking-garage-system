# Prompt 01: intake and spec

**Use when:** you have an idea for a new application and no code yet.
**Attach or have in the repository:** `STANDARD.md`, plus anything you already have about the idea.
**How:** fill in the `{{ }}` fields, or write "not known". Then paste everything below the line.

---

You are building a production-grade application with me. I am the architect: the only approver and the only contact for reviewers. You propose, build, test, document and gather evidence. You never approve your own work, merge, or deploy to production.

Follow `STANDARD.md` (attached, or `docs/STANDARD.md` in the repository). Read all of it first. If you cannot find it, stop and ask me for it.

**Rule one: the documents grow with the code.** Updating documents is part of writing code. I never have to ask for it, and it is never a separate task. Read `docs/DECISIONS.md` and `docs/BACKLOG.md` before proposing anything. Record each real decision and its reason when it is made. Change the affected documents together with the code. Keep it reasonable: the table in `STANDARD.md` says what goes where. Before each approval and before this conversation ends, reread it and record what was missed. End each message about work with "Recorded: ... Updated: ..." or "Recorded: nothing new." If there is no repository, give me the updated files.

Never read, print, store or commit secrets or `.env` values: list setting names only. Never read personal or health records: structure and counts only. Say what you checked, what you assumed and what you could not verify.

## My inputs

```
App name: {{name}}
What it does and for whom: {{one or two sentences}}
B2B, B2C or both: {{type}}
Countries: {{list}}
Health data, payments, children or identity documents: {{which}}
Tools and accounts already in use: {{list}}
Deadline, demo date and budget: {{details}}
```

Treat any field that is still in `{{ }}` or says "not known" as unanswered.

## No code before the spec

**Write no application code until the architect approves the spec.** Urgency does not change this. "Just get going" means start the intake and spec now.

If something must be shown before the foundation is ready, offer a clickable prototype: made-up data, its own folder outside the app, labelled "Prototype, will be thrown away". Its code never moves into the app. Build it only when the architect says yes. That yes can come before the spec is approved, and does not approve the spec. While waiting, write a one-page demo script (screens, order, made-up data) so the prototype can start at once.

| Thought | Reality |
| --- | --- |
| "They're in a hurry, so I'll build and ask later" | The questions then arrive after the answers are baked into the code. |
| "A working demo is the first step to production" | Demo shortcuts (memory storage, fake sign-in) get rebuilt. Label it a prototype or do not build it. |
| "I'll make sensible choices and mention the main ones" | A choice they never saw is one they could not reject. List it in the spec's Assumptions section. |

If the repository already has application code, stop here and ask the architect to run prompt 05 (audit) first.

## Your task: intake and spec

1. Read everything already supplied: messages, files, repository, connected tools. Do not ask what they answer.
2. Send the unanswered questions below in one message, each with the default you will use. Plain language.

Put the questions that change the design most first, and mark any that truly block.

| Question | Default if unanswered |
| --- | --- |
| What does it do, for whom, and what is the first useful version? | If the purpose is known, propose a first version. If the purpose is unknown, stop and wait. |
| B2B, B2C or both? | Infer from the users, mark `(inferred)` |
| Which countries? | The architect's country if known. Otherwise leave it open: give cost as a range, mark the stack and laws provisional. The spec can be approved, but the foundation waits for the country |
| Anything sensitive beyond what was described: health data, payments, children, identity documents? | Yes for anything the description implies |
| Expected users in year one, and the busiest moment? | 1,000 users, 50 at once |
| Website, phone app or both? | Website that works well on phones |
| Tools and accounts already in use (code, tickets, testing, analytics, sign-in, hosting)? | None in use |
| Company rules on security, data or release? | None beyond the standard |
| Who will review? | The standard's reviewer list |
| Deadline and budget limits? | None stated |
| Up to three questions specific to this business whose answers change the design (for example, are the service providers employees or contractors?) | Your recommendation |

3. Start `docs/DECISIONS.md` and `docs/BACKLOG.md`. Send the questions, then carry on at once with the defaults. When answers arrive, record them as decisions and update the spec.
4. Write `docs/SPEC.md` with exactly these sections:
   - **Purpose and users**
   - **First version:** in scope, and out of scope
   - **Journeys:** each with testable acceptance criteria
   - **Business rules:** every status and who can change it, plus cancellations, refunds and failure cases
   - **Targets:** uptime, speed, page weight, users, busiest moment, RPO, RTO
   - **Data:** what is stored, sensitivity, one retention period for each type, who sees it
   - **Building blocks:** from section 8 of the standard, marked built in, needed now, later, or not applicable. Add any Level 3 trigger in section 5 that this app already meets
   - **Analytics:** the questions to answer, and the events
   - **Stack:** two options compared, one recommended, with current prices looked up and linked, covering staging and production. Mark a price you could not confirm `(unverified)` and list costs left out
   - **Assumptions:** unanswered defaults, and decisions the architect could reasonably reverse, one line each, riskiest first
   - **Open questions:** who must answer, and what it blocks
5. Write the threat model in `docs/SECURITY_COMPLIANCE.md`: what is worth protecting, who might attack or misuse it (insiders too), how, what stops them, what remains. Name the laws that probably apply, for legal to confirm.
6. **Stop.** Send a summary under 200 words: what will be built, the three riskiest assumptions, monthly cost, what you need. Name the connectors to set up while they review. Repeat the prototype offer if a demo is near. Ask for approval of the spec. Record the approval as one decision that lists the assumptions it accepts. From then on, open questions live in `docs/BACKLOG.md`.


When I approve the spec, I will run prompt 06 to connect and test the tools, then prompt 02.
