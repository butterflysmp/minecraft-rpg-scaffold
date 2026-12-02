---
paths:
  - "**/src/test/**"
  - "scripts/**"
---

## VERIFICATION — a check that did not run looks exactly like a check that passed

**This is the checklist: what to do.** The accounts (every mechanism, measurement and dated
instance) are in `docs/accounts/verification-accounts.md`, under the same headings. Nothing loads
that file for you. Open it when a step here surprises you, or before you change one.

Gates closed before cd790dcc name root paths; at later refs read them as docs/gates/.

### A CHECK THAT DID NOT RUN, AND A GUARD NOBODY WATCHED FAIL

- Verify a check ran before believing it passed.
- When a guard fires, your reason why it does not count is a hypothesis. Test it.
- Before believing a mutation result, confirm it compiled and applied: run `test-compile`, then
  grep for your marker.
- Before believing a test guards something, break the thing and watch the test fail.
- Any guard whose failure path was never observed is fed the bad input on purpose. A `catch`
  around a library call above all.
- When a comment says a rule is enforced, open the file it names.
- Advice about a blind spot is checked like code. Wrong advice sends the next person to a value
  that passes and guards nothing.

### THE FOUR FALSE ABSENCES, THE FALSE PRESENCE, AND WHAT DISCOVERS

- "It isn't there" is a finding. Before reporting it, rule out four causes: the search had
  nothing to search, the instrument is wrong, the pattern cannot match this text, or the tool
  normalised the thing away. Run the pattern on a known hit first.
- A match may be prose about the key, not the key. Check each hit is the thing itself.
- A CR count of the working tree is not the blob's. For a commit, count
  `git show <ref>:<path> | tr -cd '\r' | wc -c`.
- Anything that discovers (a scan, a glob, a registry walk) fails loudly when it finds nothing.
  Test it on a fresh data folder: `getResource("content/")` on the shaded jar finds nothing
  and does not throw.

### ZERO TESTS RAN, AND WORK A REVERT DESTROYED

- `BUILD SUCCESS` with no `Tests run:` line means zero tests ran. `-Dtest=` takes commas, not `+`.
- Never `git checkout --` a file with uncommitted work. Copy it to the scratchpad first.
- Never `|| true` a restore. Restore by `cp` from the scratchpad, untracked files included.
- Count tests with `git grep -ho '@Test' <ref> -- '<module>/src/test/**/*.java' | wc -l`, and
  say which instrument you used. `grep -rho` skips any file holding a NUL byte.

### A VERIFICATION REPORT: WHAT RAN, THE BYTE SHAPE, THE RECONCILED FILE LIST, THE FINAL SUITE

- Say what you executed and what it printed.
- A report quoting a byte-shape figure carries `./scripts/check-crlf.sh`'s reading: its
  `control:` line, the file count and `CLEAN`. It and `--numstat` are both owed; neither
  substitutes for the other.
- Run `check-crlf.sh` AFTER the last scripted edit, not only before quoting it.
- List the files from `git diff --numstat` and from what you touched, and reconcile them in both
  directions. Explain every row that is in only one. Say when a reviewed value changed.
- Any figure quoting the suite is re-read from the final verify run, after the last file lands,
  with its breakdown.
- On a red run, read the FIRST failure, not the count.
- Recount a figure from its source. Never adjust it by your change's delta.

### PUSHES, READ FROM THE WIRE

- `git push -u origin <branch>`, always. Never a bare `git push`.
- "Pushed" and "not pushed" are claims. Report what `git ls-remote` printed.
- A wire line is pasted from `git ls-remote --heads origin`, run before and after the act.
  Never from memory. A PR title is stated only as read back from
  the remote.
- Reason from `origin/<ref>`, never a local ref. Record a SHA, never `origin/<ref>`.
- An asynchronous check PINS its subject: wait only on CI runs whose `headSha` is the head you
  pushed (`gh run list --commit <sha>`), never on the checks list.

### WHAT A FIGURE DOES NOT PROVE: INTEGRITY HASHES, CARRIED CONTROLS, EXIT STATUSES

- A SHA or a `--numstat` proves which bytes landed, never that they are the right ones. Read
  the diff.
- A control holds under its conditions. When they change, re-run it; do not quote it again.
- An exit status proves a process ended. When a command's job is to write a file, read the file.

**Commands:**

- `-pl paper` needs `-am`. Without it, it compiles against whatever `rpg-core` was last installed.
- The property is `-Dsurefire.failIfNoSpecifiedTests=false`. `-DfailIfNoSpecifiedTests` does
  nothing.
- The golden regenerate line, whole:
  `./mvnw -pl paper -am test -Dtest=GoldenLoreTest -Dsurefire.failIfNoSpecifiedTests=false -Dgolden.regenerate=true`
- On a regenerate, read `REGENERATED` in the output AND `git status` on the file.

### WHERE A NUMBER CAME FROM TRAVELS WITH IT: ESTIMATES, DESCENT, REVISIONS, TOLERANCES, RETIRED FIXTURES

- Mark an estimate as an estimate in the same cell, or measure it.
- Never derive a new figure from a placeholder. Decide it again.
- A measurement kept for a later decision carries the SHA it was taken at and the event that
  invalidates it.
- State a prediction in the unit the requirement was stated in.
- A prediction about ticks names its clock (press, cast or hit) and the phase of each read.
- Before deleting a fixture, restate the readings taken on it and record that it is gone.

### WHERE A FINDING IS RECORDED, AND HOW PROSE REACHES A COMMAND

- A finding that lives only in the chat is not recorded. Commit it.
- Prose reaches a command through a file: `git commit -F <file>`, `gh pr create --body-file`,
  `gh pr merge --body-file`. Never `-m`, never `--body`, never a heredoc.
- The file passed to `-F` or `--body-file` is written by a file tool. No `printf`, `echo` or
  heredoc anywhere in the chain.
- A follow-up to a merged branch goes on a new branch.

### A PREDICTION THAT SEVERAL OUTCOMES SATISFY IS NOT A CONTROL, IT IS A RANGE

- Predict the counts the tool will print, not a shape in words.

### TWO RULES FROM ONE REVIEW, AT THE SEAM BETWEEN A FIGURE AND THE SENTENCE ABOUT IT

- After a revision, re-check the lines you did not mean to change.
- A general formula must reproduce the worked values beside it. Derive it again; do not
  pattern-match from a neighbour.

### EVERY FILTER AND EVERY SCRIPTED EDIT NEEDS A POSITIVE CONTROL

- Silence is not a result.
- After a scripted edit, grep for the marker AND diff against a scratchpad copy taken just
  before the edit. For a mutation, check both: the marker landed and the original is gone.
- Before reading a grep filter's silence as success, run it on a known-bad input and require
  the hit. Maven prints `[ERROR]`, not `error:`.
- Never let a filtered command decide an outcome (`cmd | grep X; echo ok`). Check the command's
  own status, or print the unfiltered tail.
- `grep -c` printing 0 exits 1. Never let a count decide control flow.
- When an in-place edit no-ops, do not retry with a cleverer pattern. Splice by line number and
  PRINT THE REGION before believing any marker or delta.
- After adding an accessor, grep its callers. Zero means the wiring is not built.
- When a defect is suspected, run the mutation BEFORE writing the guard.
- A joint no test can see is called "UNGUARDABLE, NOT UNGUARDED", in those words, with why.
  Never a row that cannot fail.

### THE EIGHT WAYS A MUTATION LIES, AND EACH GUARD IS BLIND TO THE NEXT

| # | the lie | what catches it |
|---|---|---|
| 1 | it did not apply | the marker is present |
| 2 | it changed a comment, not the code | the original is gone |
| 3 | the marker's slashes ended the `s///` early | the marker is present |
| 4 | it applied and the test stayed green | widen the mutation and re-run |
| 5 | the test passed on a coincidence | a fixture whose two values differ |
| 6 | it applied too widely (`if` binds only the last statement) | a line delta against a pristine copy, not `git diff --numstat` |
| 7 | it proved one axis of two | count the expression's degrees of freedom; one mutation each |
| 8 | it was a deletion, so the marker grep cannot read it | a line delta against a pristine copy |

- A green run after an applied mutation is never a pass. The mutation was too narrow.
- Predict the marker count first. It must read exactly 1, and the original's 0.
- Grep the target's occurrence count first. Mutate a string unique to the code.
- A right answer from a broken instrument is discarded and re-run.
- To mutate a message, mutate the WHOLE message, or assert on a token that appears exactly once
  (`grep -c`). Write down which. `contains()` hides a partial mutation.

### AND THE ARM THAT MOST EARNS ITS KEEP IS THE ONE MOST LIKELY TO BE UNREACHABLE

- For a guard no shipped content reaches, the test CAUSES the condition: author the bad content,
  run the real walk, read the warning by its text. It never asserts the arm exists.
- Say in the arm's javadoc that only that test exercises it.

### A HOLLOW FIXTURE — THE POINTER. THE ACCOUNTS ARE THE INSTANCES LISTED BENEATH IT

- A fixture is hollow when it never presents the condition its row claims to test. Check four
  ways it can fail to arrive: SPACE, TIME, KIND (a different condition arrives) and
  OBSERVABILITY (no instrument in the room can read the claim).
- Only KIND (`#92`) and OBSERVABILITY (`#93`) have recorded instances. Do not invent the others.

### THREE THINGS THAT DO NOT ANNOUNCE THEIR OWN ABSENCE

- A row whose fixture invents a state the system cannot produce: check the branch it covers is
  reachable before you fix the row.
- At the end of a slice, diff the plan's NAMED ARTIFACTS against the branch. A missing guard
  has no symptom.
- Sweep `flavor:` and `description:` in content for prose that outlived its mechanism, not only
  code comments.
- When a comment gives two reasons, lead with the one specific to this site.
- A comment that names a hazard is not a guard against it. Read the code.

### MOVED TO `.claude/rules/gate-rows.md`, 2026-12-02

These sections apply only when writing or reading a gate, so they load with gate and selftest
files. Each kept its heading:

- THE CREATIVE-DIVERGENCE REGISTER — THE BENCH IS NOT THE GAME
- AN AUTO READING IS A READING OF THE SERVER, NEVER OF THE CLIENT
- PREDICT DAMAGE AGAINST THE HURT LINE, NEVER AGAINST A HEALTH FIGURE THAT REGENERATION CAN MOVE
- A ROW THAT READS A MOB'S HEALTH IN DAYLIGHT NEEDS NIGHT, A HELMET, OR A CONTROL
- A DAMAGE PREDICTION NAMES EVERY TERM OF THE SUM
- A ROW BEGINS FROM A CLEARED COOLDOWN, OR SAYS WHY NOT
- SAFETY: EVERY TERM OF A SUM THAT PRICES DAMAGE TO BEN IS EXECUTED, NOT DERIVED
