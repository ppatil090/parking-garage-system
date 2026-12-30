# Production prompts

Six prompts that set up and run a production-grade application build. They share one rulebook, `STANDARD.md`, which is kept in [docs](../../docs/STANDARD.md) here. Its first rule applies to every prompt: the documents grow with the code. You never run a separate documentation prompt.

| Order | Prompt | Use it | Ends when |
| --- | --- | --- | --- |
| 1 | `01-intake-and-spec.md` | New idea, no code yet | You approve the spec |
| 2 | `06-connect-and-test.md` | Spec approved, before every release, or when a connection fails | Every needed connection has a tested result |
| 3 | `02-foundation.md` | Spec approved, or an audit found the foundation incomplete | You approve the foundation |
| 4 | `03-build-change.md` | Every feature, change and fix | You approve and merge the change |
| 5 | `04-review-and-release.md` | A version is ready for reviewers | You approve the release |
| Any time | `05-audit.md` | An app that already exists, or a regular check | You choose what to fix |

## How to use

1. Start a new conversation and attach `STANDARD.md`, plus the documents Claude gave you last time. After prompt 02 they all live in the repository, so you no longer attach them.
2. Open the prompt and fill in the `{{ }}` fields. "Not known" is a fine answer.
3. Paste everything below the line.
4. Claude stops at each approval point. Reply with your approval or changes, then use the next prompt.

## Prompts or skills?

Both follow the same rules. With the four skills saved (`production-app-start`, `production-app-connect`, `production-app-build`, `production-app-release`), describe what you want and Claude picks the right one and moves between them. Use the prompts where the skills are not available, such as a colleague's account.

## Changing a rule

The rulebook is in four places: `STANDARD.md`, the one-file kit `APP-BUILD-KIT.md`, the end of the `production-app-start` skill, and `docs/STANDARD.md` in each app. Change the first three together, and raise the version number at the top. Existing apps keep their version until you ask to upgrade them. Each app's `CLAUDE.md` repeats rule one, and every prompt and skill has a short version of it. The connector list is in two places: `06-connect-and-test.md` and the `production-app-connect` skill.
