# The rule-by-rule table — step 2 of `APPLY-slim-rules.md`, for the seat's review

**Status: REVIEWED by the seat, 2026-12-02, and applied.** Its ruling is the dated note at the
foot. 49 rows are marked **restored**, with the line that now carries each. Every other row stands
as marked: **dropped** stays dropped, and **partial** stands as carried.

**What is compared.** The OLD file is `docs/accounts/verification-accounts.md`, the word-for-word
archive of `.claude/rules/verification.md` at `48f57567` (step 1; `git diff --no-index` between the two
shows only the five front-matter lines). "archive line(s)" are that file's line numbers; add 5 for the
same line in the old `.claude/rules/verification.md` at `48f57567`. "carried by" cites line numbers
in the files as they land: `.claude/rules/verification.md`, `gate-rows.md` and `gate-tiers.md`.
*(Until 2026-12-02 it cited the drafts that were then in this folder. Every citation was re-mapped
mechanically, by the draft-to-rules diff, when the drafts moved and the restored rules went in.)*

**The definition used**, from `APPLY-slim-rules.md`: *"A rule is any sentence that tells the
reader to do or not do something, including those inside blockquotes."* One row per instruction;
a sentence with two instructions has two rows; an instruction restated in several places has one row
listing each place.

**How it was made, so its errors can be looked for in the right place.** Four agents each read one
range of the archive in full and all three drafts in full, and classified every rule in their range:
lines 1-451, 452-1150, 1151-1836 and 1837-2133. Ranges begin on section headings, so no section
is split between two agents. **A classification is a judgement, not a measurement.** What was checked
mechanically: each of the 105 distinct draft lines cited exists and is not blank (control: the blank
`verification.md:6` is flagged by the same loop). What was NOT checked: that each cited line carries
its rule, and that no rule in a range was missed.

## Totals

| archive lines | rows | carried | partial | dropped |
|---|---|---|---|---|
| 1-451 | 51 | 23 | 16 | 12 |
| 452-1150 | 73 | 21 | 15 | 37 |
| 1151-1836 | 79 | 30 | 8 | 41 |
| 1837-2133 | 49 | 33 | 9 | 7 |
| **all** | **252** | **107** | **48** | **97** |

**After the seat's ruling:** 106 carried, 32 partial (standing as carried), 65 dropped (accepted),
49 restored. The 49 restored were 1 carried, 16 partial and 32 dropped.

Nothing in lines 1-1150 is carried by `gate-rows.md` or `gate-tiers.md`, and `gate-tiers.md`
carries nothing in any range.

## Calls the seat should re-judge

**Rows where the agent doubted its own call:**

- **106:** the quoted `NEXT.md` rule (when a comment claims a rule is enforced, open the file it
  names) is marked carried by `verification.md:177`, which is in another section and worded for a
  comment that names a hazard.
- **57-59, 74, 77-78:** these are folded into one row. The re-grep after restoring has its own
  partial row.
- **317-320:** marked partial. Both obligations are present, but "neither substitutes for the other"
  is not stated.
- **600-617:** carried. The draft says "placeholder", not "dev weapon"; `CLAUDE.md` still carries
  the dev-weapon wording.
- **620-640:** carried. The draft omits "head the section … in those words" and "an event, not a date".
- **977-981, 1017-1019:** dropped. These are editorial rules about the archived catalogue's own
  structure ("do not add a fourth/fifth row").
- **985-987:** dropped. The source states this as a benefit, not as an order.
- **1623:** dropped. The source strikes it as paid under *Squash-merge bodies*. The
  `merge-procedure` skill may carry it; that was not checked.
- **1698-1699 and 1701-1702:** the superseded R0c `volley_stone` clause and its replacement are
  listed as separate rows. The superseded one may not need carrying.
- **1832-1834:** dropped ("`NEXT.md` revived or succeeded is Ben's decision"). It may be moot now
  that `docs/accounts/` exists.
- **1904-1906, 1929-1930, 1959-1961:** dropped, and borderline as rules at all:
  - 1904-1906: the "two quantities set, one renders" shape;
  - 1929-1930: an unnamed instrument's reading is a different row's;
  - 1959-1961: P-R2's row-end drain.

**Dropped rules that sit outside the drafts but may be carried elsewhere.** On R0 and the jar/CI
binding block (1641-1756), `.claude/rules/booting.md` still carries the `[Rpg] Build:` read and
STOP-on-R0. None of these is carried anywhere the agent looked:

- the `unzip -p` instrument;
- R0 naming the tree the jar was built from;
- `-dirty`/`unknown` meaning unbound;
- R0c predicting no `[Rpg]` WARN;
- an asynchronous verification pinning its subject (the CI `headSha` filter).

**Sentences left OUT of the table as not instructions.** A reviewer may disagree with each:

- 111, 215-217, 231-237, 439-441
- 495-496, 695-698, 808-809, 896-901, 1046-1048, 1117-1118
- 1501-1506, 1522-1524, 1545-1548, 1722-1725
- the register's data at 1541-1543: "S10 is its sole witness", the `MenuRouting` section pointer,
  and "R-N1's condition cannot be produced at all". These are reproduced only in part at
  `gate-rows.md:100-102`.

## The table

| archive line(s) | section (short name) | the rule, in a few words | carried by | note |
|---|---|---|---|---|
| 4 | VERIFICATION (top) | read root-path gate names at later refs as `docs/gates/` | verification.md:13 | |
| 8 | CHECK DID NOT RUN | verify a check ran before believing it passed | verification.md:17 | |
| 10-11 | CHECK DID NOT RUN | when a guard fires, your explanation for dismissing it is a hypothesis: test it | verification.md:18 | |
| 25-26 | CHECK DID NOT RUN | ask what the row does if the rule it checks is deleted; "the same thing" means it measures the fixture | **partial** verification.md:21 | v:21 says it for a test, not for a gate row or a control that passes for the wrong reason |
| 24-25, 29-33, 37-38 | CHECK DID NOT RUN | stage so no two quantities a row reads are equal, expected values included, so a transposition cannot hide | **partial** verification.md:143 | only as mutation-lie 5 ("a fixture whose two values differ"); expected values and transposition not stated, nor as a staging rule for gate rows |
| 57-59, 74, 77-78 | CHECK DID NOT RUN | before believing (or reporting) a mutation result, confirm it compiled and applied: `test-compile`, then grep the marker | verification.md:19-20 | "or do not report the result" is softened to "before believing" |
| 77-78 | CHECK DID NOT RUN | grep the marker again after restoring (`markers left: 0`) | **partial** verification.md:121-122 | v:121-122 greps after a scripted edit; no re-grep after the restore |
| 80 | CHECK DID NOT RUN | when an in-place edit no-ops, do not retry it with a cleverer pattern | **restored** `verification.md:128-129` | (was dropped, restored by the seat 2026-12-02) |
| 80-81 | CHECK DID NOT RUN | instead splice by line number (`head`/`sed -n`/`tail`) and re-grep | **restored** `verification.md:128-129` | (was dropped, restored by the seat 2026-12-02) |
| 83-86, 88-90, 99-100 | CHECK DID NOT RUN | compute the class of blind values, do not characterise it from examples; enumerate the set over a range | **partial** verification.md:25-26 | v:25 says advice is "checked like code"; no "compute, don't characterise" and no enumerate-over-a-range method |
| 102-103 | CHECK DID NOT RUN | before believing a test guards something, break the thing and watch it fail | verification.md:21 | |
| 106 | CHECK DID NOT RUN | (quoted `NEXT.md` rule) when a comment claims a rule is enforced, open the file it names | **restored** `verification.md:24` | (was carried, restored by the seat 2026-12-02) carried in THREE THINGS section ("read the code"), worded for a comment naming a hazard |
| 124, 128-130 | CHECK DID NOT RUN | for any guard whose failure path was never observed, feed it the bad input on purpose and watch it fire (especially a `catch` around a library call) | **restored** `verification.md:22-23` | (was partial, restored by the seat 2026-12-02) v:157 covers only guards no shipped content reaches; the library-`catch` case and "never observed" scope missing |
| 144-147 | FALSE ABSENCES | search by content (number, identifier, quoted figure), and treat a null on a word you chose as no result at all | **partial** verification.md:30-32 | the four-cause list and known-hit control are there; "search by content, not your own vocabulary" is not |
| 157-158 | FALSE ABSENCES | when an instrument is wrong about checkable facts, say "unverified" and name the instrument | **partial** verification.md:30-31 | v:30 lists "the instrument is wrong" as a cause to rule out; does not say to report "unverified" and name it |
| 171-172 | FALSE ABSENCES | search ONE TOKEN, never a phrase | **partial** verification.md:31-32 | "the pattern cannot match this text" is named as a cause; the one-token remedy is not |
| 185-188 | FALSE ABSENCES | when testing for something a tool may normalise, test through something that cannot normalise it | **partial** verification.md:31 | cause named ("tool normalised the thing away"); the instruction to switch instrument is missing |
| 190-193 | FALSE ABSENCES | count bytes not lines: `tr -cd '\r' \| wc -c` for CRLF, `cmp`/`od -c` for whitespace, `git diff --numstat` for a change said not to happen | **dropped** | |
| 195-221 | FALSE ABSENCES | say what a CR count proves (working tree only); to see history use `git show <ref>:<path> \| tr -cd '\r' \| wc -c` or `--numstat` | **restored** `verification.md:34-35` | (was dropped, restored by the seat 2026-12-02) |
| 223-225 | FALSE ABSENCES | before reporting an absence, ask what it would look like if present and the search wrong; for the fourth, ask if the tool may throw the thing away | verification.md:30-32 | |
| 227-230 | FALSE PRESENCE | check a hit is the key, not prose naming the key | verification.md:33 | |
| 245-247 | FALSE PRESENCE | anchor the match to syntax (`^key:`, `^\s+key:`), not the word | **partial** verification.md:33 | no anchoring technique |
| 249-251 | WHAT DISCOVERS | anything that discovers must fail loudly when it finds nothing | verification.md:36 | |
| 253-254 | WHAT DISCOVERS | only a fresh data folder exposes the empty `getResource("content/")` | verification.md:37-38 | |
| 258 | ZERO TESTS RAN | `BUILD SUCCESS` with no `Tests run:` line means zero tests ran | verification.md:42 | |
| 259 | ZERO TESTS RAN | `-Dtest=` takes commas, not `+` | verification.md:42 | |
| 260-261 | ZERO TESTS RAN | never `git checkout --` a file with uncommitted work to undo a mutation; copy to scratchpad first and restore from there | verification.md:43 | |
| 268-270, 279 | ZERO TESTS RAN | never `\|\| true` a restore | **restored** `verification.md:44` | (was dropped, restored by the seat 2026-12-02) |
| 279-281 | ZERO TESTS RAN | prefer `cp` from the scratchpad for every mutated file, untracked included | **restored** `verification.md:44` | (was partial, restored by the seat 2026-12-02) v:43 covers files "with uncommitted work"; untracked files and `cp` as the restore not stated |
| 285 | REPORT | say what you executed and what it printed | verification.md:50 | |
| 286-288 | REPORT | a report quoting a byte-shape figure carries `./scripts/check-crlf.sh`'s reading: `control:` line, file count, `CLEAN` | verification.md:51-52 | |
| 296-297 | REPORT | run `check-crlf.sh` AFTER the scripted edits, not only before quoting | **restored** `verification.md:54` | (was dropped, restored by the seat 2026-12-02) |
| 317-320 | REPORT | a report needs both `--numstat` and the CR byte count, for different claims; neither substitutes | **restored** `verification.md:51-53` | (was partial, restored by the seat 2026-12-02) both obligations present; "neither substitutes for the other" not stated |
| 322-325 | REPORT | quote the `control:` line with the verdict, never a bare CLEAN | verification.md:51-52 | |
| 326, 334-338 | REPORT | report the file list from `git diff --numstat` AND from what you touched, and reconcile them | verification.md:55-56 | |
| 327-328 | REPORT | account for every row in both directions | verification.md:55-56 | |
| 331-332 | REPORT | say when a reviewed value changed, even where the reason is good | verification.md:56 | |
| 344-346 | REPORT | for a new or moved file use `git status --porcelain` or `git diff --cached --numstat --diff-filter=A` | **dropped** | |
| 348-349, 376-377 | REPORT | re-read any suite figure from the final verify run, after the last file lands | verification.md:57-58 | |
| 349-350 | REPORT | quote the suite breakdown with the total | verification.md:57-58 | |
| 352 | REPORT | on the red side, read the first failure, not the count | **restored** `verification.md:59` | (was dropped, restored by the seat 2026-12-02) |
| 359-361 | REPORT | prefer factory methods to `static final` fixtures | **dropped** | |
| 384, 386 | REPORT | recount a figure from its source, never adjust it by your change's delta | **restored** `verification.md:60` | (was dropped, restored by the seat 2026-12-02) |
| 385, 390-393 | REPORT | write the command that produces a measurement beside it, or it is a claim | **partial** verification.md:93-94 | only the SHA-and-event form, and only for a measurement "kept for a later decision"; no command |
| 405-406 | REPORT | with no single command, name the tree/revision and the invalidating event; never a bare number | **partial** verification.md:93-94 | scoped to measurements kept for later decisions; "no bare number" missing |
| 408 | REPORT | a fraction says what unit each side counts | **dropped** | |
| 409-411 | REPORT | prefer naming the items to counting them where the list is short | **dropped** | |
| 420-422 | PUSHES | `git push -u origin <branch>`, always; no bare `git push` | verification.md:64 | |
| 424-426 | PUSHES | report `git ls-remote`'s output, not your belief about it | verification.md:65 | |
| 428-431 | PUSHES | state a wire line from `ls-remote` in the same breath you run it, never from memory | **restored** `verification.md:66-68` | (was partial, restored by the seat 2026-12-02) timing (same breath, after the act) missing |
| 449-450 | PUSHES | paste the `git ls-remote --heads origin` line for the ref, before and after | **restored** `verification.md:66-68` | (was partial, restored by the seat 2026-12-02) exact command and before-and-after missing |
| 454-456 | WHAT A FIGURE DOES NOT PROVE | An integrity figure (wire/tree/blob SHA, `--numstat`) proves which bytes, not the right ones: read the diff | verification.md:75 | |
| 458-460 | WHAT A FIGURE DOES NOT PROVE | A hash must say what it hashed (working tree or blob, which line endings) | **dropped** | |
| 468-471 | WHAT A FIGURE DOES NOT PROVE | Prefer the absence: cite a file's absence from `git diff --numstat`, not its hash | **dropped** | |
| 486-488 | WHAT A FIGURE DOES NOT PROVE | After any splice, print the region (`sed -n '1,12p'` or `git diff` on the hunk) before believing the marker grep or byte delta | **restored** `verification.md:128-129` | (was dropped, restored by the seat 2026-12-02) |
| 490-491 | WHAT A FIGURE DOES NOT PROVE | When a figure is given alongside its parts, add the parts up | **dropped** | |
| 498-500 | WHAT A FIGURE DOES NOT PROVE | State a commit count as `git rev-list --count A..B` or the line count of the pasted log, never a number formed by looking at the range (`A..B` excludes `A`) | **dropped** | |
| 508-510 | WHAT A FIGURE DOES NOT PROVE | A control carried past its precondition stops being a control; do not keep quoting it | verification.md:77 | |
| 522-524 | WHAT A FIGURE DOES NOT PROVE | State the precondition WITH the control, in one breath | **partial** verification.md:77 | draft says re-run when conditions change; does not require writing the precondition beside the control |
| 524-525 | WHAT A FIGURE DOES NOT PROVE | When there ARE deletions, read them (`git diff --cached \| grep "^-"`) | **dropped** | |
| 527-529 | WHAT A FIGURE DOES NOT PROVE | An exit status proves a process ended; when a command writes a file, check the artefact, not the invocation | verification.md:78 | |
| 546-548 | WHAT A FIGURE DOES NOT PROVE | After a command whose output is a file, run `git status --porcelain <path>`, deciding beforehand which answer you expect (after changing an input, *unmodified* is the alarm) | **partial** verification.md:78 | no `git status --porcelain`, no advance expectation, no "unmodified is the alarm" |
| 555-556 | WHAT A FIGURE DOES NOT PROVE | The surefire property is `-Dsurefire.failIfNoSpecifiedTests=false`, not `-DfailIfNoSpecifiedTests=false` | **restored** `verification.md:83-84` | (was dropped, restored by the seat 2026-12-02) |
| 561-562 | WHAT A FIGURE DOES NOT PROVE | Golden regenerate line: `./mvnw -pl paper -am test -Dtest=GoldenLoreTest -Dsurefire.failIfNoSpecifiedTests=false -Dgolden.regenerate=true` | **restored** `verification.md:85-86` | (was dropped, restored by the seat 2026-12-02) |
| 564-566 | WHAT A FIGURE DOES NOT PROVE | On a golden regenerate, read `REGENERATED` in the output AND `git status` on the file; neither alone is enough | **restored** `verification.md:87` | (was partial, restored by the seat 2026-12-02) draft covers reading the file; not the `REGENERATED` log line that shows the module ran |
| 568-574, 1003-1007 | WHAT A FIGURE DOES NOT PROVE / POSITIVE CONTROL | `-pl paper` without `-am` compiles against the last installed jar; failures at import lines in untouched files are fixed with `-am` (or full-reactor `./mvnw test`), not investigated | **restored** `verification.md:82` | (was dropped, restored by the seat 2026-12-02) |
| 578-580, 597-598 | WHERE A NUMBER CAME FROM | An estimate next to measurements: measure it, or mark it as an estimate in the same cell (`~20 (est.)`), never in a footnote | verification.md:91 | |
| 594-595 | WHERE A NUMBER CAME FROM | Naming a probe someone can run beats supplying a number nobody can check (decline to estimate) | **dropped** | |
| 600-602, 616-617 | WHERE A NUMBER CAME FROM | Do not derive a new figure from a placeholder; never derive a new weapon's numbers from a dev weapon's | verification.md:92 | draft says "placeholder", not "dev weapon"; CLAUDE.md Standing decisions also carries the dev-weapon form |
| 615-616 | WHERE A NUMBER CAME FROM | When reaching for a precedent, ask what it was itself derived from, and stop at the first number nobody ruled | **partial** verification.md:92 | draft forbids deriving from a placeholder but not the walk back up the chain |
| 617-618 | WHERE A NUMBER CAME FROM | If a figure must be inherited, say whose ruling it descends from | **dropped** | |
| 620-623, 637-640 | WHERE A NUMBER CAME FROM | A measurement taken for a later decision carries the revision and the invalidating event (an event, not a date), heading its section | verification.md:93-94 | draft omits "head the section … in those words" and "event, not a date" |
| 625-628, 637-638 | WHERE A NUMBER CAME FROM | Sort every figure under DURABLE or PERISHABLE | **dropped** | |
| 626-628 | WHERE A NUMBER CAME FROM | PERISHABLE figures must be re-measured before use | **dropped** | |
| 661-663 | WHERE A NUMBER CAME FROM | Before writing a figure, ask what it is a function of; if that varies, quote a range with its anchor, not a point | **dropped** | |
| 661-664 | WHERE A NUMBER CAME FROM | If more than one thing could answer to a figure's name, name the one (e.g. `emberblade`'s swing) | **dropped** | |
| 667-668, 686-687 | WHERE A NUMBER CAME FROM | State a prediction in the unit the requirement was stated in (copy the unit verbatim; a tighter tolerance is not the remedy) | verification.md:95 | |
| 687-688 | WHERE A NUMBER CAME FROM | Where a second axis is useful, predict BOTH and report BOTH | **dropped** | |
| 700-701 | WHERE A NUMBER CAME FROM | A prediction about ticks names its clock (press, cast or hit) and the phase of each read; reads in different ticks/phases are not one interval | verification.md:96 | draft omits the "not one interval" sentence |
| 709-710 | WHERE A NUMBER CAME FROM | A resource reading after a swing waits at least 1 tick (a swing's cast lands one tick after the press) | **restored** `gate-rows.md:128` | (was dropped, restored by the seat 2026-12-02) not in verification.md or gate-rows.md |
| 711-712 | WHERE A NUMBER CAME FROM | A mana reading a tick later carries regeneration: predict the executed figure, not "30 less" | **restored** `gate-rows.md:128-129` | (was dropped, restored by the seat 2026-12-02) |
| 714-717 | WHERE A NUMBER CAME FROM | Restate a reading before removing the fixture it was taken on | verification.md:97 | |
| 729-731 | WHERE A NUMBER CAME FROM | Each restated reading carries the fixture, the date, and the note that the fixture was deleted, in one place | **partial** verification.md:97 | date and "in one place" not stated |
| 736-738 | WHERE A FINDING IS RECORDED | A finding only in the conversation is not recorded; commit it | verification.md:101 | |
| 750-752 | WHERE A FINDING IS RECORDED | A finding too late for its commit gets its own commit now, not "next time that file is touched" | **partial** verification.md:101 | "now" / own commit not stated |
| 752-754 | WHERE A FINDING IS RECORDED | If the branch is already merged, the follow-up goes on a new branch | **restored** `verification.md:106` | (was dropped, restored by the seat 2026-12-02) |
| 756-758 | WHERE A FINDING IS RECORDED | Prose reaching a command goes through a file (`git commit -F`, `gh pr create --body-file`, `gh pr merge --body-file`); never `-m`, `--body`, or a heredoc | verification.md:102-103 | |
| 785-788 | WHERE A FINDING IS RECORDED | Write the whole file with a file tool, then pass it; no `printf`, `echo` or heredoc anywhere in the chain that builds it | **restored** `verification.md:104-105` | (was partial, restored by the seat 2026-12-02) draft does not say the file itself must not be built by shell quoting |
| 793-794, 807-808 | A PREDICTION … IS A RANGE | Predict the counts (expected `insertions / deletions`) before running, and compare numbers to numbers | verification.md:110 | |
| 816-818 | A PREDICTION … IS A RANGE | Self-describing lines (totals, version strings, stamps, `=== N items ===`) get predicted twice: as value and as diff hunk | **dropped** | |
| 834-835 | TWO RULES FROM ONE REVIEW | Diff a revision against the draft it replaced, not only against the defect list | **partial** verification.md:114 | draft says re-check untouched lines; does not name diffing against the previous draft |
| 835-836 | TWO RULES FROM ONE REVIEW | Prefer targeted edits to rewrites | **dropped** | |
| 838-847 | TWO RULES FROM ONE REVIEW | A general form must reproduce the worked values it sits above; rederive, do not pattern-match; substitute a row back | verification.md:115-116 | |
| 873-876 | POSITIVE CONTROL | A scripted edit is followed by a marker grep AND a line/byte delta against a scratchpad copy taken just before; zero-exit is not evidence; a mutation asserts marker landed and original gone | verification.md:121-122 | |
| 888 | POSITIVE CONTROL (perl traps) | Delimiter trap: use `s{...}{...}`, and `s#...#...#` when the replacement contains a brace; a marker with no punctuation | **partial** verification.md:141 | mutation table names the lie and its catcher, not the remedy |
| 889 | POSITIVE CONTROL (perl traps) | `$` anchor on a CRLF file: match on inner text, or splice by line number and print the region afterwards | **dropped** | |
| 890 | POSITIVE CONTROL (perl traps) | `\Q...\E` with an embedded `\n`: keep newlines outside `\Q...\E`, or splice by line number | **dropped** | |
| 891 | POSITIVE CONTROL (perl traps) | Backslash escape inside `\Q...\E`: write the character plainly | **dropped** | |
| 892 | POSITIVE CONTROL (perl traps) | Do not use `\Q...\E` on text containing `@`; use a literal-match editor or splice by line number | **dropped** | |
| 915-919 | POSITIVE CONTROL | Marker grep and line delta are not alternatives: run both (grep cannot see overreach) | verification.md:121-122, :110 | |
| 921-944 | POSITIVE CONTROL | A mutation's delta is taken against the pre-mutation scratchpad copy, not `git diff --numstat`; `diff … \| grep -c '^<'` must equal the lines you meant to change | **partial** verification.md:121-122, :110 | baseline carried; "must equal the lines you meant to change" (a predicted count) not stated |
| 946-949 | POSITIVE CONTROL | `--numstat` stays correct for the file-list reconciliation and byte-identity argument; do not "fix" those sites | **partial** verification.md:55 | draft keeps `--numstat` at :47 but has no warning against changing it |
| 950-952 | POSITIVE CONTROL | A grep filter over tool output must hit a known-bad input before its silence counts as success | verification.md:123-124 | |
| 953-955, 1007-1008 | POSITIVE CONTROL | Never let a filtered command decide an outcome; check the command's own status or print the unfiltered tail; the filter is never the witness | verification.md:125-126 | |
| 957-958 | POSITIVE CONTROL | Silence is not a result | verification.md:120 | |
| 962-965, 1069-1070 | POSITIVE CONTROL (needle) | A needle is a filter: run it over a scope known to contain the thing and require the hit | verification.md:32 | |
| 1070-1071 | POSITIVE CONTROL (needle) | Read the hits rather than counting them | verification.md:33 | |
| 977-981 | POSITIVE CONTROL (needle) | Do not add a fourth instance row anywhere (editorial, about the archive) | **dropped** | rule about the archived document's own structure; the catalogue is not in the drafts |
| 985-987 | POSITIVE CONTROL (needle) | Write a count down in the file whose figure it is, so a second source can disagree (count stated twice is a self-running control) | **dropped** | stated as a benefit more than an imperative |
| 991-1001 | POSITIVE CONTROL (zero) | `grep -c` returning 0 exits 1: use `\|\| true` on the count, or capture and compare; never let a count decide control flow | **restored** `verification.md:127` | (was partial, restored by the seat 2026-12-02) draft has the general filtered-command rule, not the `grep -c` zero-exit hazard or `\|\| true` |
| 1017-1019 | POSITIVE CONTROL (grep count catalogue) | Do not add a fifth row to the catalogue (editorial, about the archive) | **dropped** | rule about the archived document's own structure |
| 1031-1032 | POSITIVE CONTROL (grep count catalogue) | After adding an accessor, grep its callers before moving on; zero means the wiring is not built | **restored** `verification.md:130` | (was dropped, restored by the seat 2026-12-02) |
| 1037-1039 | POSITIVE CONTROL (grep count catalogue) | A round-trip row asserts BOTH answers (true and false) | **dropped** | mutation table row 5 (two differing values) is about coincidence, not round trips |
| 1041-1043 | POSITIVE CONTROL (grep count catalogue) | Anchor a signature needle at both ends (closing paren or semicolon) | **dropped** | |
| 1029, 1066-1067 | POSITIVE CONTROL (grep count catalogue) | Anchor a needle to syntax only where the instances carry it; where not, filter commentary out instead of loosening the needle | **partial** verification.md:33 | draft says check each hit is the thing; no anchoring guidance |
| 1082 | POSITIVE CONTROL (line delta) | Do not drop the line delta and do not trust it alone | verification.md:121-122 | |
| 1082-1083 | POSITIVE CONTROL (line delta) | A splice's real check is reading the region and compiling | **restored** `verification.md:128-129` | (was dropped, restored by the seat 2026-12-02) |
| 1083 | POSITIVE CONTROL (line delta) | A substitution's real check is a count predicted before running | **dropped** | |
| 1087-1088 | POSITIVE CONTROL (line delta) | Print the target line before a line-number splice | **restored** `verification.md:128-129` | (was dropped, restored by the seat 2026-12-02) |
| 1106-1108 | POSITIVE CONTROL (identity value) | A row staging a chain factor at its neutral value (`0.0` addend, `1.0` multiplier) is blind to its position: count the axes and ask which each fixture can see | **partial** verification.md:141, :111 | table rows 5 and 7 cover differing values and degrees of freedom; the neutral-value staging trap is not named |
| 1115-1117 | POSITIVE CONTROL (identity value) | Call an unguardable joint "UNGUARDABLE, NOT UNGUARDED" in those words, rather than writing rows that cannot fail | **restored** `verification.md:132-133` | (was dropped, restored by the seat 2026-12-02) |
| 1120-1131 | POSITIVE CONTROL (mutation as probe) | When a defect is suspected, run the mutation before writing the guard (first run measures, second is the receipt) | **restored** `verification.md:131` | (was dropped, restored by the seat 2026-12-02) verification.md:21 has only the receipt run |
| 1133-1141 | POSITIVE CONTROL (compile-enforced) | A compile-enforced rule's control is a deliberate violation that must fail to build, then removed byte-identical | **partial** verification.md:21 | draft's "break the thing and watch the test fail" assumes a test; no compile-failure control or byte-identical removal |
| 1146-1148 | POSITIVE CONTROL (compile-enforced) | Prefer the compile error to the scanner (e.g. abstract method over `default`) | **dropped** | |
| 1161-1162 | Eight mutation lies | Rows 1-6 (broken edits): fix the edit and re-run it | **dropped** | The draft table (`verification.md:137-146`) says what catches each lie; it does not give the per-part response "fix the edit, re-run" |
| 1163-1164, 1232, 1246-1247 | Eight mutation lies | Row 7: run more mutations; count the axes in the expression before counting mutations | `verification.md:145` | |
| 1165-1166 | Eight mutation lies | Row 8: use a different instrument (care with `perl` or more mutations does not reach it) | `verification.md:146` | |
| 1171 | Eight mutation lies | "Didn't apply" is caught by the marker grep's "marker present" half | `verification.md:139` | |
| 1172 | Eight mutation lies | Edit landing in prose instead of code is caught by the "original gone" half, and only that half | `verification.md:140` | |
| 1173 | Eight mutation lies | A marker that broke the edit is caught by the "marker present" half | `verification.md:141` | |
| 1174 | Eight mutation lies | "Applied, no bite": only reading for the red you expected, and not getting it, catches it | `verification.md:142` | The draft gives the remedy (widen, re-run) instead of the detection; together with `verification.md:148` the effect is the same |
| 1175 | Eight mutation lies | "Applied, wrong side": design the fixture so the two values differ | `verification.md:143` | |
| 1176 | Eight mutation lies | Overreach: measure line/byte delta against a pristine copy taken before the edit, NOT `git diff --numstat` | `verification.md:144`; `verification.md:121-122` | |
| 1178 | Eight mutation lies | Deletion mutation: only a line delta against a pristine copy taken before the edit | `verification.md:146` | |
| 1218-1219 | Eight mutation lies (row 6 sub-block) | Predict BOTH marker-grep figures before running; only `1` and `0` mean a single-site edit landed | **restored** `verification.md:149` | (was partial, restored by the seat 2026-12-02) The draft says check both halves; it does not say predict the figures first, or that "marker present" must be exactly `1` (an `N` reports overreach) |
| 1219-1220 | Eight mutation lies (row 6 sub-block) | Then take the line delta against the pristine copy | `verification.md:121-122` | |
| 1274-1276 | Eight mutation lies (row 8 block) | Before mutating, ask whether the replacement is a SUBSTRING of what it replaces; if so, drop the marker grep and use the line delta as the whole verification | **partial** `verification.md:146` | The draft gives the instrument for a deletion; it drops the instruction to check for the substring case before mutating |
| 1276-1277 | Eight mutation lies (row 8 block) | Prefer deleting a line by splicing it out and printing the region | **dropped** | |
| 1286-1287 | Eight mutation lies (corollary of row 7) | The map from row to guarantee must be measured (coverage is what a mutation kills, not what a test is named after) | **dropped** | |
| 1303-1305 | Eight mutation lies (corollary of row 7) | When a mutation kills fewer rows than expected, ask which row is now the only holder of that behaviour, and say so in that row's javadoc | **dropped** | |
| 1309-1310 | Eight mutation lies (the inverse) | A row with no unique kill is not thereby removable; ask what is lost if it goes | **dropped** | |
| 1328-1329 | Eight mutation lies (the inverse) | Mark each sole-guard row and each record row in its own row, not only in the class header | **dropped** | |
| 1331-1340 | Eight mutation lies (rows 2 and 3) | Run both halves of the marker grep; a one-directional grep is not enough | `verification.md:122` | |
| 1342-1346 | Eight mutation lies (rows 2 and 3) | A right answer from a broken instrument is not evidence: discard it and re-run; do not keep it because it looks right | **restored** `verification.md:151` | (was dropped, restored by the seat 2026-12-02) |
| 1348 | Eight mutation lies (rows 2 and 3) | Never put `/`, or the delimiter in use, inside the replacement text | **partial** `verification.md:141` | The draft names the lie (slashes ended the `s///`) but gives no instruction about delimiters |
| 1349 | Eight mutation lies (rows 2 and 3) | Use `s{...}{...}`, and prefer a marker with no punctuation | **dropped** | |
| 1354-1355 | Eight mutation lies (rows 2 and 3) | Grep the mutation target for its occurrence count before mutating | **restored** `verification.md:150` | (was dropped, restored by the seat 2026-12-02) |
| 1355-1356 | Eight mutation lies (rows 2 and 3) | Mutate a string unique to the code, not one also in a comment | **restored** `verification.md:150` | (was dropped, restored by the seat 2026-12-02) |
| 1358-1360 | Eight mutation lies (after table) | A green run after a confirmed-applied mutation is not a pass; widen the mutation and re-run before reporting anything | `verification.md:148`; `verification.md:142` | |
| 1367-1373 | Eight mutation lies (messages) | To mutate a message: mutate the WHOLE message, or assert on a token that appears exactly once (verified with `grep -c`) | `verification.md:152-153` | |
| 1367 | Eight mutation lies (messages) | Write down which of the two was done | `verification.md:153` | |
| 1375-1376 | Eight mutation lies (messages) | Choose whole-message when the message is being rewritten anyway; single-token for a standing assertion | **dropped** | |
| 1380-1381 | Unreachable arm | Apply the rule before writing a guard, not after | **partial** `verification.md:157` | The draft states the rule without the timing (before writing the guard) |
| 1394-1395 | Unreachable arm | For a guard no shipped content reaches, the test CAUSES the condition: author bad content, run the real walk, observe the warning by its text | `verification.md:157-158` | |
| 1395 | Unreachable arm | Never write the test to assert the arm is present | `verification.md:158` | |
| 1396-1398 | Unreachable arm | Say in the arm's javadoc that no bundled content reaches it and its only exercise is that test | `verification.md:159` | The draft's "only that test exercises it" implies "no bundled content reaches it" |
| 1403-1404 | Hollow fixture | A fixture is hollow when it never presents the condition the row claims to test; it can fail in SPACE, TIME, KIND or OBSERVABILITY | `verification.md:163-165` | |
| 1410 | Hollow fixture | SPACE and TIME have no recorded instance: say so; do not invent one | `verification.md:166` | |
| 1433 | Hollow fixture (hollow measurement) | One command cannot be its own control | **partial** `verification.md:32` | "Run the pattern on a known hit first" is the general control; the specific warning (a command printing its own label beside its output is not a control) is gone |
| 1439-1440 | Hollow fixture (hollow measurement) | A command that measures a byte must first be shown able to EXPRESS that byte (e.g. `printf '%s' $'\x00' \| wc -c`) | **partial** `verification.md:31-32` | The draft covers "the instrument is wrong" and a known-hit control, but not the byte/NUL expressiveness check or its example |
| 1460-1462 | Hollow fixture (second instance) | When a scheme depends on a property holding for every value, sweep the AUTHORED values, then read the DEFAULT (in code) | **dropped** | |
| 1497-1499 | Hollow fixture (version scoping) | Scope a claim to the builds you MEASURED, and to no fewer (no over-scoping) | **dropped** | |
| 1531-1533 | Creative register | Every creative reading certifies creative only; answer "can this row be read in creative?" before the boot | `gate-rows.md:94-95` | |
| 1536-1537 | Creative register | The register records only measured divergences | `gate-rows.md:96` | The draft adds "add a row when one is found" |
| 1550-1553 | Creative register | When adding a divergence, look for creative removing a cost (a row reading "the thing is still there" passes for free) | **dropped** | |
| 1559-1561 | Standing debt: test count | Count tests with `git grep -ho '@Test' <ref> -- '<module>/src/test/**/*.java' \| wc -l`, and say which instrument | `verification.md:45-46` | |
| 1568-1570 | Standing debt: test count | A count of a file's own text cannot be a live literal: give the command and no live figure | **dropped** | |
| 1572-1575 | Standing debt: test count | Quoted historical numbers are allowed; the ban is only on a number the reader would check against the current file | **dropped** | |
| 1576-1579 | Standing debt: test count | `grep -rho` is not equivalent: it skips any file holding a NUL byte | `verification.md:46` | |
| 1581 | Standing debt: test count | State the mechanism of the `grep -rho` gap, not its magnitude | **dropped** | |
| 1598-1606 | Standing debt: test count (version) | Scope every version-dependent claim to its version, in the sentence itself | **dropped** | |
| 1605-1606 | Standing debt: test count (version) | Print `--version` beside the reading, not in a footnote | **dropped** | |
| 1607-1608, 1615-1621 | Standing debt: remote ref | Reason from `origin/<ref>`, never a local ref; record a SHA, never `origin/<ref>` | `verification.md:69` | |
| 1611-1612 | Standing debt: remote ref | Omit counts of this file's own text (see 1568-1570) | **dropped** | Same rule as row 1568-1570 |
| 1623 | Standing debt: squash bodies (struck, PAID) | A squash body carries the DEFECTS FOUND, not only what worked | **dropped** | Struck in the source as "now stated under *Squash-merge bodies*" (outside this range); no draft carries it, the `merge-procedure` skill may |
| 1624-1626 | Standing debt: squash bodies | A paid debt is struck, not deleted, so the list records that it was paid | **dropped** | |
| 1627 | Standing debt: gate conventions | A gate is `Status: NOT RUN` until booted | `gate-rows.md:17` | |
| 1627 | Standing debt: gate conventions | Every prediction is written before the boot | `gate-rows.md:18` | |
| 1628 | Standing debt: gate conventions | The reading is written beside the prediction | `gate-rows.md:20` | |
| 1628 | Standing debt: gate conventions | A prediction is not edited once a row has been read | `gate-rows.md:19-21` | The draft freezes earlier (from the seat's boot approval), which still covers this one |
| 1634-1636 | Gate conventions: rows vs each other | When two rows touch one mechanism from different sides, write down what their conjunction implies, in one of the two rows | **dropped** | |
| 1641-1643 | Gate conventions: R0 | Every gate file's first row is R0: the deployed build carries this slice | **restored** `gate-rows.md:67` | (was dropped, restored by the seat 2026-12-02) Not a draft, but `.claude/rules/booting.md:65` reads R0 |
| 1654-1659 | Gate conventions: R0 | R0's instrument is the deployed jar's own bytes (`unzip -p … \| grep -c`), not an mtime or `git status`; never `grep` the jar itself | **restored** `gate-rows.md:68-69` | (was dropped, restored by the seat 2026-12-02) |
| 1662-1664 | Gate conventions: R0 | R0 states which tree the jar was built from | **restored** `gate-rows.md:70` | (was dropped, restored by the seat 2026-12-02) |
| 1666-1678 | Gate conventions: R0 | R0's first instrument is the startup line `grep -m1 "\[Rpg\] Build:" run/logs/latest.log`; compare it to the branch tip | **restored** `gate-rows.md:68` | (was partial, restored by the seat 2026-12-02) Only for a LIGHT boot (names the head); no FULL/gate-row equivalent in the drafts. `booting.md:65` (not a draft) carries it |
| 1679-1680 | Gate conventions: R0 | `<hash>-dirty` or `unknown -- NOT built by dev-server.sh` means the jar is unbound | **restored** `gate-rows.md:71` | (was dropped, restored by the seat 2026-12-02) |
| 1682-1684 | Gate conventions: R0 | Class-scan rows are still owed beside the Build line (both are needed) | **restored** `gate-rows.md:72` | (was dropped, restored by the seat 2026-12-02) |
| 1692 | Gate conventions: R0 | If R0 fails, STOP: no other row is readable | **restored** `gate-rows.md:75` | (was dropped, restored by the seat 2026-12-02) Not a draft, but `.claude/rules/booting.md:66` says STOP |
| 1694-1696 | Gate conventions: R0c | The Loaded row searches `Refusing`, `Skipping`, `SEVERE`, `WARN` and exceptions | **restored** `gate-rows.md:73-74` | (was partial, restored by the seat 2026-12-02) LIGHT boot only, and names only `Skipping malformed` plus "no warning the stack could have caused" |
| 1698-1699 | Gate conventions: R0c | Copy the R0c clause; do not re-derive it; remove it in the same commit that fixes `volley_stone` | **dropped** | Superseded by 1701-1702 (the clause went with `volley_stone`) |
| 1701-1702 | Gate conventions: R0c | From `feat/volley-stone-deleted` on, R0c predicts NO `[Rpg]` WARN at all; a gate still carving out the pair is wrong | **restored** `gate-rows.md:73-74` | (was dropped, restored by the seat 2026-12-02) |
| 1727-1729 | Gate conventions: R0 (character class) | Feed the instrument an input known to contain the thing, and require the hit | `verification.md:32`; `verification.md:123-124` | |
| 1740-1741 | Gate conventions: binding | Every asynchronous verification must PIN its subject, not merely request it | **restored** `verification.md:70-71` | (was dropped, restored by the seat 2026-12-02) |
| 1754-1756 | Gate conventions: binding | For CI: `gh run list --json databaseId,headSha` and wait only on runs whose `headSha` is the head you pushed | **restored** `verification.md:70-71` | (was dropped, restored by the seat 2026-12-02) |
| 1765-1767 | Gate conventions: stacked boot | A gate for a stacked boot restates every content-derived line of earlier gates the stack moves, rows included, not only R0's counts | **dropped** | |
| 1775-1776 | Gate conventions: stacked boot | For each later branch, list what it changes that a row reads, grep the earlier gates for it, restate each hit in the new gate | **dropped** | |
| 1777 | Standing debt: game mode | A gate file declares its game mode, in the header and per row | `gate-rows.md:22` | |
| 1786-1788 | Standing debt: game mode | Re-derive the owed count by opening each `GATE-*.md` and reading its header, not by a token sweep | **dropped** | |
| 1793 | Standing debt: game mode | The candidate `grep -lE` over-reports and must not be pasted as the answer | **dropped** | |
| 1796 | Standing debt: game mode | State this count with its method | **dropped** | |
| 1809-1814 | Standing debt: file length | Re-derive both ends in lines of `CLAUDE.md` (`wc -l`, `git show 0dd9bbe:CLAUDE.md \| wc -l`); subtract nothing by hand | **dropped** | |
| 1816-1817 | Standing debt: file length | Write no current figure and no delta in that entry | **dropped** | |
| 1832-1834 | Standing debt: file length | Whether `NEXT.md` is revived or succeeded is Ben's decision, not a cleanup; do not fix it inside any PR | **dropped** | May be moot now that `docs/accounts/` exists; not for this table to decide |
| 1846-1847 | THREE THINGS / unreachable branch | when a row's fixture had to invent a state the system cannot produce, check the branch it covers before fixing the row | `verification.md:170-171` | |
| 1853 | THREE THINGS / guards fail to land | the remedy is not "plan less" (do not respond by planning less) | **dropped** | short negative instruction; no draft line |
| 1853-1855 | THREE THINGS / guards fail to land | at the end of a slice, diff the plan's NAMED ARTIFACTS against what exists on the branch | `verification.md:172-173` | |
| 1858-1859 | THREE THINGS / flavour line | the sweep for prose that outlived its mechanism covers `flavor:` and `description:` in content, not only code comments | `verification.md:174-175` | |
| 1867 | THREE THINGS / emphasis | when a comment gives two reasons for one construct, lead with the one specific to this site | `verification.md:176` | |
| 1867-1868 | THREE THINGS / emphasis | a reason shared with every sibling goes second, or in the shared place | **partial** `verification.md:176` | "goes second" is implied; "or in the shared place" is missing |
| 1868-1869 | THREE THINGS / emphasis | when auditing, look for a construct on one path and not its sibling, justified by a reason true of both | **dropped** | the audit tell is not in any draft |
| 1872-1875, 1911-1912 | THREE THINGS / comment names a hazard | a comment that names a hazard (or never states the outcome) must not be read as a guard / as claiming the bug is fixed | **partial** `verification.md:177` | draft says "not a guard against it. Read the code."; the "never states the outcome" form is missing |
| 1908-1911 | THREE THINGS / comment names a hazard | ask of a comment: does it DESCRIBE the mechanism, or assert an OUTCOME? (only an outcome is checkable) | **dropped** | the practical test is not in any draft |
| 1904-1906 | THREE THINGS / comment names a hazard | look for the shape: two quantities set, only one renders, and the comment discusses the one that was set | **dropped** | borderline: stated as "named so it can be looked for", not an imperative |
| 1922-1925 | AUTO reading | an AUTO reading witnesses only what its driver reaches; never the input decode, reach or minimum charge, client rendering, or feel | `gate-rows.md:106-108` | the draft drops the parenthesised examples (click, hand, cadence; colour, tooltip order, particles, sound, swirl) |
| 1926 | AUTO reading | an AUTO half never makes a row PASS on its own | `gate-rows.md:109` | |
| 1926-1927 | AUTO reading | a row whose prediction includes any of those is AUTO-PARTIAL; its Ben half is read by Ben or stays NOT READ | `gate-rows.md:109-110` | |
| 1928-1929 | AUTO reading | the witness changes from Ben to AUTO only by a dated amendment committed BEFORE the boot, in the gate, naming each row's AUTO and Ben halves | **partial** `gate-rows.md:111-112` | "in the gate" (where the amendment lives) is missing |
| 1929-1930 | AUTO reading | a reading by an instrument the gate did not name when its predictions were committed is a reading of a different row (do not count it for this row) | **restored** `gate-rows.md:112-113` | (was dropped, restored by the seat 2026-12-02) consequence stated as fact, but it prescribes how to treat such a reading |
| 1931 | AUTO reading | the instrument never prints PASS or FAIL; it prints what it drove and what it read | `gate-rows.md:114` | "prints what it drove and what it read" omitted |
| 1931-1933 | AUTO reading | a person judges each row from the real witness lines between `SELFTEST <gate> <row> START` and `DONE`, against the committed prediction | **restored** `gate-rows.md:114-115` | (was partial, restored by the seat 2026-12-02) "against the committed prediction" and the named witness lines (PLAYERHIT, DOTTICK, MOBSEED, CMD, REPLY, SLOT, PROBE) are missing |
| 1936-1937 | AUTO reading | record as `**AUTO PASS** (selftest <sha>): <the lines>` beside the prediction; Ben's reading is `**PASS**` | `gate-rows.md:117` | "beside the prediction" omitted here, covered generally by `gate-rows.md:21` |
| 1941-1949 | AUTO reading / drivers | a row that depends on something a real click does and the instrument skips is not witnessed by the instrument, however clean its lines | **restored** `gate-rows.md:120-121` | (was partial, restored by the seat 2026-12-02) the draft lists what the drivers skip but does not state the consequence; also drops rotation snap, `checkLimit` and the "issued server command" line |
| 1953-1954 | AUTO reading / P-R1 | within a row, a REPLY belongs to the earliest unanswered command whose text it answers, never to "the CMD above it" | `gate-rows.md:122-123` | |
| 1955 | AUTO reading / P-R1 | replies keep their order (one FIFO reader queue from one channel) | `gate-rows.md:123` | |
| 1959-1961 | AUTO reading / P-R2 | a row ends with a drain, one tick and a second drain before `DONE` | **dropped** | borderline: describes built instrument behaviour (`SelfTestRowEndDrainTest`) more than it instructs; also its limit (narrows, cannot close the window) is not carried |
| 1967 | AUTO reading / reply integers | never predict a fraction in a vanilla reply's argument | `gate-rows.md:124` | |
| 1967-1968 | AUTO reading / reply integers | read the quantity on the server instead (`probe_attribute` for an attribute) | `gate-rows.md:125` | |
| 1970, 1976-1977 | AUTO reading / summon hit | the `Target is invulnerable…` reply to a scripted mob hit on a summon is expected; read the hit by the summon's lines (`SUMMON removed … cause=death`, `SUMMONPROBE`), never by the command's reply | `gate-rows.md:126-127` | the draft does not name the two lines |
| 1993-1995 | AUTO reading / level-gated screen | a row that opens a level-gated COMMAND runs at a staged level (`rpg playerxp set @s <n> levels`, before the step, in the row or carried) at least the screen's | `gate-rows.md:130-140` | "in the row or carried" omitted |
| 1992, 1995 | AUTO reading / level-gated screen | a hub click is not linted: name that when a row clicks a station (hub stations are gated alike) | **partial** `gate-rows.md:131-132` | the draft says the lint skips hub clicks but not the instruction to name it, nor that hub clicks are gated alike |
| 2002-2004 | HURT line | a row predicting what a hit does to a PLAYER predicts it in the `HURT before=<x> after=<a> defense=<Dp>` line | `gate-rows.md:144` | |
| 2005-2006 | HURT line | never in a later `SELF customHP=` or `Custom HP:` figure, and never as a difference of two of them | `gate-rows.md:144-145` | |
| 2014-2016 | HURT line | a health figure may witness he is alive, or that a heal reached his maximum (read from the heal's own `Custom HP: <M>/<M>` reply); only the HURT line witnesses the hit | `gate-rows.md:146-147` | "read from the heal's own reply" omitted |
| 2023-2025 | daylight mob | a row reading a mob's health under open sky in daylight does one of three (night, helmet, control) and says which | `gate-rows.md:152-153` | |
| 2025, 2030 | daylight mob | night means a night time, not `time set 6000`, which is noon | `gate-rows.md:151` | |
| 2027-2028 | daylight mob | control: two reads of the same mob over a few ticks before the hit, predicted EQUAL; if they differ, the row says so instead of reading the fall as the hit's | **restored** `gate-rows.md:153-154` | (was partial, restored by the seat 2026-12-02) "if they differ, say so and do not read the fall as the hit's" is missing |
| 2040 | daylight mob | a frozen (NoAI) mob is not exempt | `gate-rows.md:151` | |
| 2047-2048 | damage sum | a row predicting a player's hit (`sent=`) writes the sum out, every term with its staged value beside it | `gate-rows.md:158` | |
| 2048 | damage sum | stage each term it can | `gate-rows.md:158` | |
| 2057 | damage sum | stage the score in the row (`rpg gearscore set 100`) | `gate-rows.md:165` | |
| 2058 | damage sum | enchantMultiplier 1.0 with none active; say which enchant could roll and that none is active | `gate-rows.md:166` | |
| 2059 | damage sum | classDamageBonus 0 unless something grants it; say so | `gate-rows.md:167` | |
| 2060-2062 | damage sum | weaponLevelDamage applies on every weapon hit: stage the level (`rpg playerxp set @s 1 levels`), wait for the stats to reconcile, write the value beside the prediction | `gate-rows.md:168-169` | the draft says "wait 40" flat; the source says wait for stats to reconcile, citing WD1's 40 as the instance |
| 2063-2064 | damage sum | chargeScale 1.0 off a melee charge; crit (`x 2.0`) predicted as the second allowed reading | `gate-rows.md:170-171` | |
| 2082-2084 | cooldown | a row pressing a weapon begins with a `wait:` at least the weapon's `cooldown_ticks` after the previous row's last press of that ability, written in the row and counted in its prediction | `gate-rows.md:175-177` | |
| 2084 | cooldown | or the row says, in its own prediction, why it does not (it means to read the carried cooldown) | **restored** `gate-rows.md:176-177` | (was partial, restored by the seat 2026-12-02) "in its own prediction" (where it says so) is missing |
| 2099-2100 | cooldown / souls | a row that follows one which left souls predicts the `SOULS clamp … max=0` line, or the row's own end sets souls to 0 first | **dropped** | no draft mentions souls crossing the seam |
| 2108-2115 | SAFETY S-1 | every term of a SAFETY sum pricing damage to Ben is executed: run the pricing function in a test or jshell with the row's exact inputs (type, attack attribute, event amount, difficulty, score) and quote the output | `gate-rows.md:182-185` | |
| 2116 | SAFETY S-1 | a term nobody executed is UNVERIFIED and counts at its worst READ bound | `gate-rows.md:184-185` | the "UNVERIFIED" label is omitted; the effect is kept |
| 2117 | SAFETY S-2 | no row deals Ben scripted or mob damage unless S-1's execution exists for it | `gate-rows.md:186` | |
| 2117-2118 | SAFETY S-2 | prefer rows that read a TARGET or a LINE over rows that wound him | `gate-rows.md:186-187` | |
| 2119 | SAFETY S-3 | re-state the sum at the dealer's WORST score the pad can seed, READ, not at 100 | **restored** `gate-rows.md:188` | (was partial, restored by the seat 2026-12-02) "READ" (the worst score must be read, not assumed) is missing |

## The seat's ruling, 2026-12-02

The seat read every dropped and partial row and ruled from origin (`docs/slim-rules` at `4ffc78bf`,
on #409 at `48f57567`).

- **Accepted as marked:** every row not named below. Dropped stays dropped; partial stands as carried.
- **Restored, each as one line in the form of its neighbours** (archive lines):
  - **into `verification.md`:** 80-81, 486-488 and 1082-1088 (splice and print the region);
    190-221 (the blob's CR count); 268-270 and 279-281; 296-297; 317-320; 352; 384-386; 428-431
    and 449-450, plus one addition from 2026-12-02: a PR title is stated only as read back from
    the remote; 555-574 and 1003-1007 (a short Commands block); 752-754; 785-788; 991-1001;
    1031-1032; 1115-1117; 1120-1131; 1218-1219; 1342-1346; 1354-1356; 124-130; 1740-1756; 106.
  - **into `gate-rows.md`, a new section `### R0: THE DEPLOYED BUILD CARRIES THIS STACK`:**
    1641-1702, leaving out the superseded `volley_stone` clause at 1698-1699.
  - **into existing `gate-rows.md` sections:** 1929-1930, 1931-1933, 1941-1949, 709-712,
    2027-2028, 2084, 2119.
- **The audit's addition to the failed-clause rule** (the note names its source; without one,
  re-run) is reviewed and accepted.
- **Step 3:** `### THE PAD RULES` is the seat's wording, added after THE GATE-FILE CONVENTIONS.
  Its instances are the frozen gates of 2026-11-22 to 2026-12-02.

**Three rows the ruling's ranges touch, recorded as they landed:**

- **190-193** (count bytes not lines: `tr -cd '\r'`, `cmp`/`od -c`, `--numstat`) lies inside the
  restored range 190-221. The restored line carries only 195-221's working-tree-versus-blob rule,
  so 190-193 stays **dropped**.
- **1082-1083** (a splice's real check is reading the region AND compiling) is marked restored by the
  splice line. Compiling is not restated there.
- **1698-1699** stays **dropped**, as ruled.
