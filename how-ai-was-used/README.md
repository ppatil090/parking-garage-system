# How AI was used

**The engineer led and AI built.** The engineer set the scope, the stack and the rules, approved a written plan before any code, and approved each version. Claude proposed the design and wrote the code, tests and documents. It could not approve its own work. [DECISIONS.md](../docs/DECISIONS.md) shows who decided what.

## Three stops that AI could not pass alone

```mermaid
flowchart LR
    scope["Engineer<br/>scope, stack, rules"] --> plan["AI<br/>writes the plan,<br/>asks questions"]
    plan --> stop1{"Stop 1<br/>Engineer approves<br/>the plan"}
    stop1 --> build["AI<br/>code, tests, documents"]
    build --> stop2{"Stop 2<br/>Engineer tries it,<br/>redirects, approves"}
    stop2 --> fix["AI<br/>fixes, records decisions"]
    fix --> stop3{"Stop 3<br/>Engineer approves<br/>a release"}
```

Stop 3 has not been used, because nothing is released.

**What AI must never do:** approve its own work, invent a reason (it writes "not given" instead), publish code without being asked, or put a licence plate in a log.

Most of these rules were instructions and local checks, not a server that enforces them (D-004).

## The ground rules: 111 engineering practices

Before any code, the standard says when each practice comes in. The list and the seven groups are our own, not an industry standard. The full list is in section 5 of [STANDARD.md](../docs/STANDARD.md).

| Group | Practices | What it protects |
| --- | --- | --- |
| Security | 16 | Only the right people get in, and see only what they may |
| Correct data | 14 | Every record stays true, even when two people act at once |
| Surviving failure | 13 | When one part breaks, nothing is lost |
| Seeing problems | 13 | We notice a fault before users have to tell us |
| Speed | 23 | Pages answer quickly, even on the busiest day |
| Safe changes | 16 | A new version can be undone |
| Connecting the parts | 16 | Separate parts pass work on without losing any |

| When | How many | Example |
| --- | --- | --- |
| From day one | 34 | Safe input, database rules, timeouts |
| Before real users | 33 | Backups, alerts, quick rollback |
| When a need is measured | 17 | Caching, queues, live updates |
| Only by written decision | 20 | Kubernetes, sharding, sagas |
| Background knowledge | 7 | CAP theorem |

Of the 34 for day one, 22 are built here. The others wait for real hosting, or do not apply yet.

## One change, from request to test

1. **Request:** "Add a payment module and a dummy gateway."
2. **Questions from AI:** how to charge, when, always on, which currency?
3. **Decisions:** D-021 to D-025. A price for each started hour, a payment saved first, a key against double charging.
4. **Build:** code, tests and documents in the same commits.
5. **Check by hand:** a pop-up covered the pay button. Fixed.
6. **Approval:** merged as version 0.4.0.

## What went wrong, and who caught it

| What we believed | What was true | Caught by | What changed |
| --- | --- | --- | --- |
| Other websites are shut out | A hostile site could get in through a DNS trick while login was off | Attack agent | Only our own host names are answered (D-027) |
| Plates never reach a log | A broken search wrote the plate into the error log | Attack agent | Errors are logged without their message (D-028) |
| The lists are fast | 3.8 seconds with 200 users and a long history | Load agent | The query starts at the newest records: 0.4 seconds |
| The fix for hidden characters is right | It refused correct Marathi and Persian names | Review agent | The joiners that those spellings need are allowed |

The engineer also corrected AI: Java instead of Python, two roles instead of three, and a clearer page for the garage layout.

## Separate agents for testing

```mermaid
flowchart LR
    attack["Three agents attack<br/>load, injection, access"] --> fix["One agent fixes"]
    fix --> review["A fresh agent reviews<br/>and tries to break the fixes"]
    review --> repeat["The lead session repeats<br/>load and main attacks"]
    repeat --> decide{"The engineer<br/>decides"}
```

They worked on throwaway copies with made-up data. **The limit:** all five are the same AI and can share a blind spot, so people from outside must still test it. The results are in [TESTING.md](../docs/TESTING.md).

## What we would do differently

| What happened | Next time |
| --- | --- |
| All tests ran on H2, a small built-in database | Test on PostgreSQL from the first day. The main rule lives there |
| The slow lists were found only in the last version | Load a long history early. Speed problems hide while there is little data |
| Only the last version had a separate reviewer | Review every version with fresh eyes |
| The checks run only when somebody starts them | Run them on a server from the first day. Done on GitHub since D-032 |

## The files in this folder

| Read in this order | What it is |
| --- | --- |
| [STANDARD.md](../docs/STANDARD.md) | The rulebook that every prompt and skill follows |
| [1-rules-and-prompts](1-rules-and-prompts) | One prompt for each stage from idea to release. `documentation-harness.md` is the earlier prompt that the documentation rules grew from |
| [2-skills](2-skills) | The same rules as four skills that Claude Code loads by itself: start, connect, build, release |
| [CLAUDE.md](../CLAUDE.md) | The rules in force for this project |
| [3-build-requests.md](3-build-requests.md) | What the engineer asked for, in order |
| [4-test-agents](4-test-agents) | The instructions given to the agents that tested, attacked, fixed and reviewed the application |

Not everything in the standard was used here. This was a short exercise on one computer, so the process was reduced on purpose, in writing (D-004). The connect and release skills are part of the method, but nothing was connected or released.
