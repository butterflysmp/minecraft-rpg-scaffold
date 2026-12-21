---
paths:
  - "docs/gates/**"
  - "docs/plans/**"
  - "paper/src/main/resources/selftest/**"
---

## GATE TIERS — which PRs get gate rows

**Status: APPROVED by Ben, 2026-12-02: "1, 2 and 3 have my approval". His 1 is this rule and
its FULL list; his 2 is the review and merge of a LIGHT PR. It lands by `APPLY-slim-rules.md`.**

A gate costs a predictions file, a selftest scenario, a review and a boot with Ben present.
That is worth paying where a mistake corrupts saved data, misprices damage or breaks threading.
It is not worth paying for a new recipe. So each PR is given a tier, and only FULL PRs get rows.

**The tier is per PR, not per stack.** Measured on the 181 PRs merged 2026-11-22 to 2026-12-02
(29 stacks): list 1 below marks 91 PRs FULL, 74 LIGHT and 16 with no main sources. Applied per
stack it would mark 27 of the 29 stacks FULL and change almost nothing. *(Revised 2026-12-02
after the seat's review added four paths; the first draft's list marked 75, 90 and 16.)* *(A
reading of 2026-12-02, taken before `paper/**/fight/**` was added on 2026-12-03; not recomputed.)*

### 1. Decide the tier from the PR's own diff

Run `git diff --name-only <the PR's base>...HEAD` (in a stack, the base is the PR below, not
`master`). The PR is **FULL** if any of these is true:

1. It touches main sources under any of:
   - `storage/**`
   - `core/**/combat/**`, `core/**/mob/**`, `core/**/ability/**`, `core/**/summon/**`
   - `core/**/progression/LevelBonus.java`
   - `paper/**/health/**`, `paper/**/scheduler/**`, `paper/**/packet/**`
   - `paper/**/adapter/**`, `paper/**/summon/**`
   - `paper/**/profile/**`, `paper/**/vault/**`
   - `paper/**/fight/**` *(added 2026-12-03 on Ben's word, "sure", after #423 had to be raised
     to FULL by hand: the fight's entry path saves `FightReturn`)*
   - `paper/**/listener/RpgListeners.java`, `paper/**/menu/MenuRouting.java`
2. It changes the shape of a player's saved data, or adds a migration.
3. It adds a PacketEvents listener, or schedules work off the main thread, anywhere.
4. It creates, copies, moves or deletes items in a way no shipped code does yet.
5. It is the first use of a mechanism: an effect type, loader key, summon kind or screen that
   no content on `master` uses.
6. Checking it means wounding Ben in a selftest (SAFETY applies).

Otherwise it is **LIGHT**.

Anyone may raise a PR to FULL, with one line saying why. **To lower one, the seat recommends it
with its reason and Ben rules it**, dated, in the PR body. Ben is not asked to judge the code.

### 1a. A pure number change gets no gate rows, on any path

**Ben, 2026-12-20: "Skip gates for pure number changes".**

A PR is a **pure number change** when all it changes in the game is the VALUE of numbers that
already exist: a range, a chance, a radius, a damage or health figure, a duration, a cooldown.
It adds no behaviour, no key, no item and no code path.

- **It gets no gate rows and waits for no gate boot, even when the number lives under a path on
  list 1** (a table in `LevelBonus.java`, for example). Its first body line is
  `Tier: LIGHT (number change)`, and it needs what section 2 asks of any LIGHT PR.
- **A unit test pins every new value** on the shipped file or table. That test stands where the
  row would have been.
- **It is NOT a pure number change, and section 1 decides its tier, when** the new value turns
  something on or off (a 0 that disables, a first non-zero); a loader or the code refuses or
  clamps it; it moves saved player data; or it needs any change beyond the value, its comment,
  a tooltip's figure and the tests that pin it. *(These four limits are the seat's wording of
  Ben's rule, 2026-12-20, and his to change.)*
- **A row that wounds Ben is still bound by SAFETY** (`gate-rows.md`) whenever a later gate
  stages one with the new number.

*In update 5 this would have covered #619, #622, #624, #625 and #626. The gate carried MR1 to
MR6, BF1, CB1, LH1, LH2 and the range clause of BL2 for them, and no row of that gate failed.*

### 2. What a LIGHT PR needs

- CI green on the PR's head: the build, `check-jar.sh`, `check-tests.sh`.
- Unit tests for any Java it adds, `core/` first, as `CLAUDE.md` already says.
- **One boot per stack, with nobody logged in**, read for three things and quoted in the PR body:
  - `[Rpg] Build:` names the head;
  - the `Loaded …` lines show the new content counted;
  - no `Skipping malformed` line, and no warning the stack could have caused.
- A PR that touches only docs, rules or tests needs no boot.
- **No gate file, no predictions, no selftest scenario, and no review before the boot.**
- If there is something to see or feel, add one line to `docs/PLAYTEST.md` saying what to try.
  Ben tries it when he is next on. What he reports comes back as an ordinary change.

**Review and merge of a LIGHT PR** *(the seat's suggestion; approved by Ben, 2026-12-02)*:

- **One review, after the boot.** CC reports each PR's number and head with the boot's three
  lines. The seat diffs them from origin once and answers once.
- **Ben's "good to merge" is still required.** Nothing merges on CI and the seat's diff alone.
- `merge-procedure` applies unchanged.
- In a stack that also has FULL PRs, the LIGHT PRs are reviewed in the same pass as the gate.

### 3. What a FULL PR needs

Everything it needs today (`booting.md`, `gate-rows.md`), with four limits on the gate's size:

- **The stack's gate has rows only for its FULL PRs.** Its LIGHT PRs are listed by number on one
  line.
- **A rule held by a unit test gets no row.** Name the test.
- **A row exists for what only a running server can show:** wiring, timing, threads, saved data
  across a restart, and what Ben must see or feel.
- **Arithmetic lives in the executed test.** The gate cites the test and its figure; it does not
  restate the working in prose.

### 4. The record, and the review of this rule

- The first line of every PR body is `Tier: LIGHT`, `Tier: LIGHT (number change)` or
  `Tier: FULL (reason <n>)`.
- **After ten stacks, count the defects found in game that a LIGHT PR let through.** For each,
  add the path it lived in to list 1. If there are none, this rule stands; if LIGHT PRs keep
  leaking, widen list 1 until they stop.
