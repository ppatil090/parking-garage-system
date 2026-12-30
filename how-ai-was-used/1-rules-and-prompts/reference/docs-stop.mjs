// Claude Code runs this when Claude is about to finish. Exit code 2 sends Claude back to work.
// It blocks when code is newer than the last document change or "Docs: none, because ..." commit line.
// It cannot see decisions that changed no code, or judge whether a document is right.
import { execFileSync } from "node:child_process";
import { readFileSync } from "node:fs";

const isCode = (file) =>
  /^(src|migrations|scripts|public)\//.test(file) ||
  /^(package\.json|next\.config\.\w+)$/.test(file) ||
  /^\.(claude|githooks|github)\/.*(hooks|workflows|settings)/.test(file);
// A changelog line alone is not a document change (docs/STANDARD.md section 10).
const isDocument = (file) =>
  /^(README\.md|CLAUDE\.md|docs\/.+\.(md|yaml))$/.test(file) && file !== "docs/CHANGELOG.md";
const isNote = (message) => /^(?:\* )?Docs: none, because (?!\.\.\.)\S.{9,}$/m.test(message);

/** A problem with this hook must never trap Claude, so it warns the person and lets go. */
const letGo = (warning) => {
  process.stdout.write(JSON.stringify({ systemMessage: `docs-stop.mjs: ${warning}` }));
  process.exit(0);
};

let input;
try {
  input = JSON.parse(readFileSync(0, "utf8"));
} catch {
  letGo("the hook input could not be read, so documents were not checked.");
}

const git = (...args) =>
  execFileSync("git", args, {
    cwd: process.env.CLAUDE_PROJECT_DIR ?? input.cwd ?? process.cwd(),
    encoding: "utf8",
    stdio: ["ignore", "pipe", "ignore"],
  });
const names = (text) => text.split("\0").filter(Boolean);

/** Where this branch left main. Without a main branch only uncommitted work is checked. */
function branchStart() {
  for (const base of [process.env.DOCS_BASE, "origin/main", "main"].filter(Boolean)) {
    try {
      return git("merge-base", base, "HEAD").trim();
    } catch {
      // Try the next name.
    }
  }
  return git("rev-parse", "HEAD").trim();
}

let waiting = [];
try {
  const uncommitted = [
    ...names(git("diff", "--name-only", "--no-renames", "--relative", "-z", "HEAD")),
    ...names(git("ls-files", "--others", "--exclude-standard", "-z")),
  ];
  if (!uncommitted.some(isDocument)) {
    waiting = uncommitted.filter(isCode);
    // Newest first, back to the last commit that brought a document or a note.
    const commits = git("rev-list", "--no-merges", `${branchStart()}..HEAD`).split("\n");
    for (const commit of commits.filter(Boolean)) {
      const files = names(
        git("diff-tree", "--no-commit-id", "--name-only", "--no-renames", "-r", "-z", commit),
      );
      if (files.some(isDocument) || isNote(git("log", "-1", "--format=%B", commit))) break;
      waiting.push(...files.filter(isCode));
    }
  }
} catch {
  letGo("git could not be read, so documents were not checked.");
}

if (waiting.length === 0) process.exit(0);

const list = [...new Set(waiting)];
const shown = list.slice(0, 5).join(", ") + (list.length > 5 ? ` and ${list.length - 5} more` : "");

// Already sent back once for this answer: tell the person instead of looping.
if (input.stop_hook_active) letGo(`finished with undocumented code: ${shown}`);

process.stderr.write(
  `Blocked by .claude/hooks/docs-stop.mjs: code changed after the last document change: ${shown}.
Update the documents for that code (docs/STANDARD.md section 10) and record any decision in docs/DECISIONS.md.
If no document is affected, put this line in the commit: Docs: none, because <real reason>\n`,
);
process.exit(2);
