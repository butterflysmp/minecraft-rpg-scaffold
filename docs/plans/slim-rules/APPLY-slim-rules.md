# Applying the slim rules — notes for Claude Code

**These are drafts from an outside audit on 2026-12-02, measured at `master` `35023596`, and
revised the same day after the seat's review (its seven points). Ben approved the three items
that needed his word; see below.** `master` was still `35023596` when he did.

## What is in the bundle

| file | goes to | replaces |
|---|---|---|
| `verification.md` | `.claude/rules/verification.md` | the current file (25,967 words) |
| `gate-rows.md` | `.claude/rules/gate-rows.md` | new; seven sections moved out of `verification.md` |
| `gate-tiers.md` | `.claude/rules/gate-tiers.md` | new rule; approved by Ben 2026-12-02 |

## What Ben has ruled

**Ben, 2026-12-02: "1, 2 and 3 have my approval".** The three were:

1. `gate-tiers.md` as a whole, and its FULL list (section 1).
2. `gate-tiers.md` section 2, *Review and merge of a LIGHT PR*: one review after the boot, and
   his "good to merge" kept.
3. `gate-rows.md`, *A FAILED CLAUSE IS RE-RUN ONLY WHEN THE GAME WAS WRONG OR THE ROW WAS VOID*.

Still open: the seat has not reviewed the audit's one addition to 3 (the note must name its
source), the pad rules are not drafted, and the rule-by-rule table of step 2 is not made.
Record the ruling where standing rulings are kept, with its date and his words.

## Steps, on one docs branch

1. **Archive the accounts first, word for word.** Copy the current
   `.claude/rules/verification.md` to `docs/accounts/verification-accounts.md`. Remove only its
   five-line `paths:` front matter. Check the copy: `git diff --no-index` between the two shows
   only those five lines.
2. **The rule-by-rule table, BEFORE the swap** (the seat's point 7). List every rule in the old
   file, one row each: its section, the rule in a few words, and either the file and line that
   carries it in the drafts or the word **dropped**. A rule is any sentence that tells the reader
   to do or not do something, including those inside blockquotes. **The seat reviews the table.
   Nothing is swapped until it has.** A row marked dropped is restored or accepted by name.
3. **The pad rules** (the seat's point 6). The seat drafts a `### THE PAD RULES` section for
   `gate-rows.md` from its briefs: on the pad, nothing asked of Ben's hands, one ask, bounded
   cleanups, named lines and named absences, and the rest. Same form as the other sections:
   what to do, one line each. Its reasons and instances go to the archive.
4. Replace `.claude/rules/verification.md` with the draft, and add `gate-rows.md`.
5. **Check no heading was lost.** Every `###` heading in the archive must appear exactly once
   across `verification.md` and `gate-rows.md`. The archive has 22. The drafts add three (`THE
   GATE-FILE CONVENTIONS`, the failed-clause rule, and the MOVED list at the foot of
   `verification.md`), and the pad rules will make four.
6. **Update the pointers:**
   - `CLAUDE.md`, *VERIFICATION — THE NAMES*: the account is now
     `docs/accounts/verification-accounts.md`; the rules files are the checklist. The last seven
     rows of the index live in `gate-rows.md`, which loads with gate and selftest files.
   - `CLAUDE.md`, line 127's mention of the split that `verification.md` uses.
   - `.claude/skills/merge-procedure/SKILL.md` line 19 and `.claude/rules/booting.md` line 23:
     both cite an account, so point them at the archive.
   - Frozen gates and plans that cite `verification.md` are not edited. The file and its
     headings still exist, and the MOVED list covers the seven that moved.
7. Add `gate-tiers.md`, add one always-loaded line to `CLAUDE.md` ("Before
   planning a PR, decide its tier: `.claude/rules/gate-tiers.md`"), and create an empty
   `docs/PLAYTEST.md`.
8. Report the before and after word counts of everything under `.claude/rules/`.

## What was dropped, so it can be challenged

Nothing was deleted: every dated account, worked example and measurement stays in the archive.
What no longer loads automatically (the table of step 2 is the full list; this is the summary):

- the blockquoted instances (1,455 of the old file's 2,138 lines);
- the reasoning for why each rule is shaped as it is;
- the standing-debt entry about `CLAUDE.md`'s own length;
- the HOLLOW FIXTURE section's list of accounts in `NEXT.md` and old gates.

Three standing-debt items were promoted to rules instead of dropped: the test-count
instrument, reasoning from `origin/<ref>`, and the gate-file conventions with the game mode.

## What changed after the seat's review

| the seat's point | where it landed |
|---|---|
| 1. four more FULL paths | `gate-tiers.md` section 1; the measured split is now 91 / 74 / 16 |
| 2. review and merge of a LIGHT stack | `gate-tiers.md` section 2 |
| 3. the seat recommends a lowering, Ben rules | `gate-tiers.md` section 1, last paragraph |
| 4. failed clauses | `gate-rows.md`, new section, proposed |
| 5. frozen from the seat's boot approval | `gate-rows.md`, *THE GATE-FILE CONVENTIONS* |
| 6. the pad rules | step 3 above; the seat drafts it |
| 7. the rule-by-rule table | step 2 above |
