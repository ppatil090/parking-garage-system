# How AI was used

The engineer set the scope, the stack and the rules, approved a written spec before any code, and approved each version. Claude proposed the design, wrote the code, tests and documents, and could not approve its own work. [DECISIONS.md](../docs/DECISIONS.md) shows who decided what.

| Read in this order | What it is |
| --- | --- |
| `1-rules-and-prompts` | The standard, and one prompt for each stage from idea to release. `STANDARD.md` is the rulebook. `documentation-harness.md` is the earlier prompt that the documentation rules grew from |
| `2-skills` | The same rules as four skills that Claude Code loads by itself: start, connect, build, release |
| [CLAUDE.md](../CLAUDE.md) | The rules in force for this project |
| `3-build-requests.md` | What the engineer asked for, in order |
| `4-test-agents` | The instructions given to the agents that tested, attacked, fixed and reviewed the application |

Not everything in the standard was used here. This was a short exercise on one computer, so the process was reduced on purpose, in writing (D-004). The connect and release skills are part of the method, but nothing was connected or released.
