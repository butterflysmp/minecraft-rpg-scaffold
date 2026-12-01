# PLAN — TOMES-2: THE RE-READ AFTER THE BOOT OF `45b93314`, AND TWO DRIVER RULES (`feat/tomes-gate`, 2026-12-01)

From the review seat's brief of 2026-12-01, after GATE-tomes' readings (`8e115d1d`) were accepted: R1 (GATE-tomes-2), R2 (a
click names its cell), R3 (a trigger the row controls), R4 (SAFETY 0.000). The gate is `docs/gates/GATE-tomes-2.md`.

## 1. WHAT THE BOOT FOUND, AND WHOSE MISS EACH WAS

- **TB3 VOID: a click label that also matched the input item.** `click: "Blink"` matched `"Blink Tome"` (slot 4) before
  `"Blink I"` (slot 10). CC wrote it; **the seat read TB3's steps and missed it** (the seat's words, 2026-12-01).
- **TB2 to TB5: a trigger that could fire before `mob_target`.** Each trigger zombie had its AI from its summon, before the
  tome went on, so it could choose him by itself; a blink of up to 16 could then take him farther than `mob_target`'s
  16-block search. TB3 skipped on exactly that (he landed 17 from it). CC wrote it; **the seat read it and missed it** (the
  seat's words).
- **TH6c's `before=` bound was estimated, not executed.** CC's. Executed now: the frozen readings of TH4, TH5 and TH6c all
  lie inside the bounds computed from their own steps (`TomesGate2ArithmeticTest.theFrozenReadings_…`).
- **TB5's mana spend had no instrument.** CC's: only `probe_mana` writes a `MANA` line.

## 2. R2 — A CLICK NAMES ITS CELL

**READ:** `click:` matched by `plain(effectiveName()).startsWith(label)` and clicked the first match in raw order
(`SelfTestDrivers`' CLICK arm). **BUILT:** `SelfTestClick.ambiguity` (pure, tested first: `SelfTestClickTest`);
`SelfTestDrivers.clickNamed` refuses a label more than one slot starts with, logs `DRIVE click AMBIGUOUS …` naming every
slot, and the row is SKIPPED. **The lint:** `ScenarioLint.clickLabels`, rule `CLICK_LABEL_PREFIX`, over every shipped gate
in `ClickLabelLintTest`: it flags GATE-tomes TB3 (twice) and nothing else; `iron_helmet` is not judged (named).

## 3. R3 — A TRIGGER THE ROW CONTROLS

**READ:** `mob_target` searches 16 blocks for the nearest living tagged mob and SKIPS the row loudly when there is none; the
Blink fires only for a hostile mob targeting him within 5. **THE CONTROL:** every trigger is summoned at its trigger step,
targeted in the same tick, after the tome is on and the previous trigger is killed, with him back at (20, 0) after every
blink (`TomesGate2CommandTest.r3_…`). A blink can therefore happen only in [M, M + 5].

## 4. OWED

GATE-tomes is frozen: TB3 is re-read as TB3R; nothing in it is edited. The seat's dated note for `verification.md` (the
reach rule binds what ACTS by radius) goes in the docs branch after the merge.
