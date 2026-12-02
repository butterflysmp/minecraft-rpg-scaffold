---
paths:
  - "docs/gates/**"
  - "paper/src/main/resources/selftest/**"
---

## GATE ROWS — writing and reading a `GATE-*.md`

**This is the checklist: what to do.** The accounts are in `docs/accounts/verification-accounts.md`,
under the same headings. Which PRs need rows at all: `gate-tiers.md`. How to boot: `booting.md`.

### THE GATE-FILE CONVENTIONS

*(New heading, 2026-12-02. Until now these were a standing-debt entry, stated in each gate's
header and nowhere central.)*

- A gate is `Status: NOT RUN` until it is booted.
- Every prediction is written before the boot.
- **A gate is editable until the seat approves its boot, and FROZEN from that approval.** After
  it, no prediction or row is edited: readings are written beside their predictions, and
  anything else is a dated note.
- The gate declares its game mode in the header and per row.

### THE PAD RULES

*(New heading, 2026-12-02: the seat's wording. Its instances are the frozen gates of 2026-11-22 to
2026-12-02.)*

- A gate runs on the selftest pad, in SURVIVAL, typed by Ben as ONE command; the gate says it.
- A row asks nothing of Ben's ground, position, inventory, builds, armour or accessories. It
  stages itself, and the run's snapshot puts him back. What the restore leaves moved is a
  finding.
- A row asks nothing of his hands. Every press, click and craft is driven; he only watches.
- At most ONE ask per gate, at the end: a yes or no about what only he can see or feel.
- Every coordinate a row puts him on, and every reach that ACTS on a body by radius (damage,
  heal, status), lies inside the preflighted box and the pad interior. The coordinate table
  lists each with a plain yes. A radius that only READS is stated, not forbidden.
- Where a reach cannot fit the pad, the seat rules it for that gate: `preflight_void` covers
  it and the table says what the check cannot cover.
- A cleanup is bounded to the pad's box or to the row's own tag.
- A trigger belongs to the row: the mob is summoned at its step, and he is at his stand first.
- A mob that must not hurt him is NoAI. One that must target him keeps its AI with
  attack_damage 0 and movement_speed 0.
- The view is set one tick before every cast or press. No probe in a use's own tick.
- A click label names exactly one cell.
- A row binds its NAMED lines and NAMED absences of a stated kind of line. Never "nothing else
  writes".
- For every wait, list each line of the kinds the row names that the wait can reach.
- A trace line is predicted only from a READ of the code that writes it. A tick bound is
  written only against a line that carries a tick.
- Every binding number is EXECUTED in a test on the shipped content and the file's own waits.
- No two quantities a row reads are staged equal, expected values included.
- Ask of every row: what does it read if the rule it checks is deleted? "The same" means it
  measures its fixture.
- A stacked gate restates every content-derived line the stack moves, rows included.
- A row after one that left souls predicts the clamp line, or zeroes souls first.
- Lines are read by NAMED FIELDS. THE GATE GOVERNS: a clause that does not read as written is
  reported as it read, never explained away.
- A rule the gate cannot stage (a second player, a block click) is listed as UNREAD at the
  top with the unit test that holds it. Never a hollow row.

### R0: THE DEPLOYED BUILD CARRIES THIS STACK

*(New heading, 2026-12-02, restored by the seat from the account under THE CREATIVE-DIVERGENCE
REGISTER. The order of the boot's steps is `booting.md`.)*

- Every gate's first row is R0.
- Its instruments: the startup line `[Rpg] Build:` compared to the branch tip, AND the deployed
  jar's own bytes by `unzip -p`. Never an mtime, `git status` or a grep of the jar.
- R0 names the tree the jar was built from.
- `-dirty` or `unknown` in the Build line means the jar is UNBOUND.
- The class-scan rows stand beside the Build line; neither replaces the other.
- The Loaded row searches `Refusing`, `Skipping`, `SEVERE`, `WARN` and exceptions, and predicts
  NO `[Rpg]` WARN.
- If R0 fails, STOP. No other row is readable.

### A FAILED CLAUSE IS RE-RUN ONLY WHEN THE GAME WAS WRONG OR THE ROW WAS VOID

**Proposed by the seat and APPROVED by Ben, 2026-12-02: "1, 2 and 3 have my approval" (his 3).**

The seat rules every failed clause as one of three:

- **A behaviour failure** (the game was wrong): fixed, and re-run in a new row with an `R` suffix.
- **A void row** (the condition never arrived, or the instrument failed): re-run the same way.
- **A wrong prediction** (the game was right): **closed by a dated note** beside the reading. The
  note gives what was predicted, what was read, and the source that shows the game right: a READ
  of the code or an executed test. **No new row and no `R` suffix.**

A wrong prediction with no such source is not closed by a note. It is re-run. *(The audit's
addition, in the draft Ben approved; reviewed and accepted by the seat, 2026-12-02.)*

### THE CREATIVE-DIVERGENCE REGISTER — THE BENCH IS NOT THE GAME

- A creative reading certifies creative only. Ask "can this row be read in creative?" before
  the boot, not after.
- The register lists only the divergences that were measured. Add a row when one is found.

| in creative | effect | account |
|---|---|---|
| `hasInfiniteMaterials()` skips the bow's ammunition check | the Plume's draw always starts and its arrow is never consumed | `GATE-plume-draw.md`, `GATE-plume-release.md` |
| the own-inventory screen splits a gesture into single-slot writes (`InventoryCreativeEvent`) | a slot guard sees half a gesture; it duplicated the Nexus star | `GATE-nexus.md` Row 8 |
| `MenuRouting` refuses `CLONE_STACK` | our refusal, not vanilla's; losing it is an economy hole | `GATE-crafting.md` S10 |

### AN AUTO READING IS A READING OF THE SERVER, NEVER OF THE CLIENT

1. An AUTO reading witnesses only what its driver reaches: from the Bukkit event, the command
   dispatcher or `Player.attack` down. It never witnesses the input decode, reach or minimum
   charge, what the client renders, or feel.
2. An AUTO half never makes a row PASS alone. A row that predicts any of those is AUTO-PARTIAL;
   its Ben half is read by Ben or stays NOT READ.
3. A row's witness changes from Ben to AUTO only by a dated amendment committed BEFORE the boot,
   naming each row's AUTO half and Ben half. A reading by an instrument the gate did not name
   before its predictions were committed belongs to a different row.
4. The instrument never prints PASS or FAIL. A person judges each row from the lines between
   its `SELFTEST <gate> <row> START` and `DONE`, against the committed prediction.

- Record it as `**AUTO PASS** (selftest <sha>): <the lines>`; Ben's reading is `**PASS**`.
- **What the drivers skip:** `Player#attack` skips the reach check, the minimum-charge gate and
  the arm-swing packet. A synthetic `PlayerInteractEvent` skips everything before the event.
  `performCommand` skips `PlayerCommandPreprocessEvent`. A row that depends on what a real
  click does and the driver skips is NOT witnessed by the instrument, however clean its lines.
- **P-R1:** within a row, a REPLY belongs to the earliest unanswered command whose text it
  answers, never to "the CMD above it". Replies keep their order.
- **Never predict a fraction in a vanilla reply's argument.** The reader cuts it to an integer.
  Read the quantity on the server (`probe_attribute`).
- **A scripted mob hit on a summon replies `Target is invulnerable to the given damage type`,
  and the hit still landed.** Read it by the summon's lines, never by the reply.
- **A resource read after a swing waits at least one tick.** A mana read a tick later carries
  regeneration: predict the executed figure.
- **A level-gated screen is a staging hazard.** Stage the level before the step
  (`rpg playerxp set @s <n> levels`); `ScenarioLint` rule `LEVEL_GATED_MENU` checks commands, not
  hub clicks.

| command | level |
|---|---|
| `/craft`, `/recipes` | 3 |
| `/anvil` | 7 |
| `/enchanting` | 10 |
| `/grindstone` | 13 |
| `/vault` | 20 (pages 2 to 7: 25, 30, 35, 40, 45, 50) |

### PREDICT DAMAGE AGAINST THE HURT LINE, NEVER AGAINST A HEALTH FIGURE THAT REGENERATION CAN MOVE

- Predict what a hit does to a player in the `HURT before=<x> after=<a> defense=<Dp>` line.
  Never in a later `SELF customHP=` or `Custom HP:` figure, and never as a difference of two.
- A health figure can witness that he is alive, or that a heal reached his maximum. Only the
  HURT line witnesses what the hit did.

### A ROW THAT READS A MOB'S HEALTH IN DAYLIGHT NEEDS NIGHT, A HELMET, OR A CONTROL

- A NoAI zombie burns at noon, and `time set 6000` is noon.
- A row that reads a mob's health under open sky does one of three things and says which: sets
  a night time; puts a helmet on the mob; or takes two reads before the hit, predicted EQUAL.
  If the two reads differ, say so; do not read the fall as the hit's.

### A DAMAGE PREDICTION NAMES EVERY TERM OF THE SUM

Write the sum out, with each term's staged value beside it, and stage every term you can:

```
sent    = hitBase x chargeScale x critMultiplier
hitBase = (amount x score/100) x enchantMultiplier + classDamageBonus + weaponLevelDamage
```

- **score:** stage it (`rpg gearscore set 100`).
- **enchantMultiplier:** 1.0 with no damage enchant active; say which could roll and that none is.
- **classDamageBonus:** 0 unless something grants it; say so.
- **weaponLevelDamage:** applies to EVERY weapon hit. Stage the level
  (`rpg playerxp set @s 1 levels`, then wait 40) and write the value down.
- **chargeScale and critMultiplier:** 1.0 off a melee charge; a crit (`x 2.0`) is the second
  allowed reading.

### A ROW BEGINS FROM A CLEARED COOLDOWN, OR SAYS WHY NOT

- A row that presses a weapon starts with a `wait:` of at least the weapon's `cooldown_ticks`
  since the previous row's last press of that ability, counted in its prediction. Or it says,
  in its own prediction, why it does not.
- The cooldown is per player and ability, not per item. A fresh `rpg give` does not reset it.

### SAFETY: EVERY TERM OF A SUM THAT PRICES DAMAGE TO BEN IS EXECUTED, NOT DERIVED

- **S-1.** Every term of a SAFETY sum is EXECUTED: run the pricing function in a test or jshell
  with the row's exact inputs (the dealer's type, its attack attribute, the event's amount, the
  difficulty, the score) and quote the output. A term nobody executed counts at its worst READ
  bound.
- **S-2.** No row deals Ben scripted or mob damage without S-1's execution. Prefer rows that
  read a TARGET or a LINE over rows that wound him.
- **S-3.** Restate the sum at the dealer's WORST score the pad can seed, READ, not at 100.
