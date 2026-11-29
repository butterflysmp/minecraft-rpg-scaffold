# GATE — RECOVERY AND CHRONOS, TWO ARMOR ENCHANTS (2026-11-28)

**Status: NOT RUN.** The plan is `docs/plans/PLAN-recovery-chronos.md`. The scenario is
`paper/src/main/resources/selftest/GATE-recovery-chronos.yml`. The stack, bottom up: #346 `feat/ultimates-3` (its two
gates frozen, NOT RUN), #347 `feat/recovery`, #348 `feat/chronos`, and this, the ONE gate branch at the top,
`feat/recovery-chronos-gate`. **Every prediction below was written before any boot, and is frozen from the seat's
approval.** No boot without Ben's own "ready" and the seat's approval of the code AND this gate from origin. The queue,
the lint, the one wound and the staging are held by `RecoveryChronosGateCommandTest`; every figure below is EXECUTED in
`RecoveryChronosGateArithmeticTest` (and the core tables it cites).

**GAME MODE: SURVIVAL.** Every row is AUTO. **This gate asks NOTHING.**

## WHAT BEN TYPES — ONE COMMAND, FOR THE -3 GATES AND THIS ONE

```
/rpg selftest smolder-3+solar-flare-3+recovery-chronos
```

- `smolder-3` and `solar-flare-3` exactly as `GATE-smolder-3.md` and `GATE-solar-flare-3.md` list them (their rows and
  predictions unchanged): **he answers their TWO questions, SM8's and SF12's.** This gate adds none.
- `recovery-chronos`, this whole gate, **LAST**: its setup, then RC1 to RC6 and CH1 to CH8. It runs after both asks, so
  nothing it stages touches a row of the -3 gates.
- He types it on the pad's server, standing anywhere; each setup takes him to the pad.
- **Two rows pick into his Fire Mage cell** (CH5 picks Solar Lance into Right, CH6 Smolder into Q; SM8 already picks
  Smolder there). **The run puts his stored builds back whole at its end** (D2, as SM8 and SF12 rely on).

**How long it runs (an ESTIMATE from the scenarios' `wait:` steps, not a measurement):** this gate's waits sum to **1125
ticks** (setup 40; RC1 16, RC2 34, RC3 268, RC4 48, RC5 84, RC6 58, CH1 20, CH2 84, CH3 48, CH4 51, CH5 62, CH6 178,
CH7 71, CH8 63; `awk` over the file's `- wait:` lines per row, 2026-11-28), about a minute, with each row's CLEAN about a
minute more in all. With the -3 gates' 358 ticks and their two answers: **about two and a half minutes, plus two
answers.**

## SAFETY — 8.000 FOR THE WHOLE COMMAND; THE ONE WOUND EXECUTED (S-1 TO S-3)

- **ONE row wounds him: RC3, by `/rpg damage 8`, the engine's own self-damage path** (READ, `RpgCommand.damageSelf`:
  `stats.damage(id, W, id, true)`, as `GATE-healing-tome.md` reads it). The dealer is HE: no mob, no attack attribute, no
  event amount, no difficulty, no score (S-3 has no dealer's score to seed). The only other term is his DEFENCE.
- **His defence is STAGED to 0 at the hit:** every armour slot and his off hand emptied (`item replace … with air`; the
  run puts his own back), his accessory slots cleared (`accessory: clear`; the run puts his own back), level 2, whose
  defence is 0 (EXECUTED, `LevelBonus.at(2).defense()` = 0). **The Recovery chestplate is in his HAND at the hit, and
  worn only after it** (asserted: `RecoveryChronosGateCommandTest.noAsk_oneWoundOfEight_noMob`). The HURT line reads it
  (`defense=`). His fragments are his own and are not staged; a defence above 0 only LOWERS what goes through.
- **EXECUTED through the store** (`RecoveryChronosGateArithmeticTest.rc3_theWound_thePayments_andTheSafetySum`: his store
  at level 2, full, then `CombatantStats.damage(id, 8, id, true)`): **max 105.000; `HURT before=8.000 after=8.000`; his
  health 97.000/105.000, above half his max (52.5).** The row ends with `rpg heal 1000000` and a REGEN reading at full.
- **No Chronos row wounds him.** No row summons or spawns a mob; no other `rpg damage`, `damage`, `kill @s` (asserted).
  The Blast Fungus throws are spared for players (`PvpPath.FUSED_BURST`, EXECUTED in `GATE-blast-fungus.md`'s SAFETY), a
  Solar Lance ray skips its caster, and Smolder's pulses spare players (`PvpPath.PULSE`, EXECUTED in
  `UltimatesTwoGateArithmeticTest`).
- **THE SUM: smolder-3 0.000 + solar-flare-3 0.000 + this gate 8.000 = 8.000, at or under 20.000** (EXECUTED, the same
  test).

## CARRIED STATE — THE BOOTER'S CHECKLIST FOR THE WHOLE COMMAND, IN THIS ORDER (`.claude/rules/booting.md`)

**This replaces `GATE-smolder-3.md`'s checklist for this boot, and carries its steps 4 and 10 as written there.**

1. The seat's approval of the code AND this gate (and the frozen -3 gates) from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for `feat/ultimates-3`, `feat/recovery`, `feat/chronos` and
   `feat/recovery-chronos-gate`, each equal to what the seat diffed; CI green on each, bound by `headSha`. `git status
   --porcelain` prints nothing and `git rev-parse HEAD` equals `feat/recovery-chronos-gate`'s head.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-recovery-chronos`: `run\world`,
   `run\plugins\Rpg` with their file counts and copy counts, his player `.dat` with its bytes, **his build file's bytes and
   hash, his accessory file's bytes and hash, and his profile's `archetypeId` and element quoted before the boot.** SM8,
   CH5 and CH6 pick into his mage/fire cell and SF12 into his ranger/fire cell: **the run puts his stored builds back
   whole** (`CAPTURED … builds=[…]` and `RESTORED … builds=[…]` equal, no `NOT-RESTORED=builds(…)`); **his build file's
   bytes before the boot EQUAL its bytes after /stop.**
5. **The world's saved difficulty,** read from the decompressed `level.dat`, before and after the run.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. `./scripts/dev-server.sh --refresh-content`; the `Done` matched to a log newer than the deployed jar.
9. R0 read on this boot's log; **"R0 PASSED" in its own message, before he logs in.** His first `joined the game` time
   reported beside R0's.
10. After his `/stop`: the clean-stop lines, no `java` process left; his build file, accessory file and profile read
    again (step 4).

**His saturation is CAPTURED at run start and put back** (`saturation=` on the RESTORED line; RC3 stages it to 0).
**Weather is not captured by the run** (READ: `SelfTestSnapshot` has no weather field); no row changes it.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/recovery-chronos-gate`'s head as `git ls-remote --heads origin
  feat/recovery-chronos-gate` prints it, shortened. Not `-dirty`, not `unknown`.
- **R0b:** BOTH scripts on the DEPLOYED jar.
  - `docs/gates/GATE-recovery-chronos-r0b.ps1`: before `'--- absent'` **14 `PRESENT`, 0 `ABSENT`**; between `'--- absent'`
    and `'--- controls'` **4 `ABSENT`, 0 `PRESENT`**; after `'--- controls'` **2 `PRESENT`, 0 `ABSENT`**.
  - `docs/gates/GATE-smolder-3-r0b.ps1`: **9 / 0, 5 / 0, 2 / 0**, unchanged.
  - **Run before commit on a jar built from this tree: the bottom of this file.**
- **D2's lines:** `SELFTEST RUN CAPTURED … builds=[…]` and `SELFTEST RUN RESTORED … builds=[…]`, the two `builds=`
  fields EQUAL, no `NOT-RESTORED=builds(…)`.
- **R0c:** `Loaded 11 abilities, 52 visuals, 5 statuses, 7 elements, 30 enchants, 3 pools, 6 fragments, 6 aspects, 27
  weapons, 1 shields, 28 armor, 5 tools, 8 accessories, …` (**30 enchants**, was 28: + `recovery`, + `chronos`;
  recounted, `ls content/enchants/*.yml | wc -l` = 30; every other count unchanged from `GATE-smolder-3.md`'s R0c) and
  `Mint-on-craft: 42 indexed, 42 claiming, of 61 gear definitions`, unchanged (an enchant is not a gear definition).
  **0** `WARN]: [Rpg]` (control: `INFO]: [Rpg] Loaded` reads 1 or more); none of `Refusing`, `Skipping`, `SEVERE`,
  `Exception`.
- **R0d:** exactly one **`[Rpg] Selftest: dev server, 596 scenarios across 64 gates [melee-cell, …, smolder-3,
  solar-flare-3, recovery-chronos]`**. Recount: 64 files, 660 keys (`cat GATE-*.yml | grep -cE '^[A-Za-z0-9_-]+:'`), 64
  setups, so 596. Control: 645 + 15 (this gate's setup and fourteen rows) = 660. Controls: `582 scenarios` ABSENT, `63
  gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.

## THE COORDINATE TABLE (pad coordinates from the stand column F = (0, 0): x east, z south)

| what | where | inside the preflight `-2 -12 30 12` (GATE-smolder-3's) |
|---|---|---|
| him, RC1 to RC6, CH1 to CH5, CH7, CH8 | F (0, 0), block-centred, facing east where a row presses | yes |
| Blast Fungus throws (CH2, CH3, CH4, CH7, CH8) | from F, east, as `GATE-blast-fungus.md` BF3's throw from the same stand; its chunks rest within x 0 .. 8 | yes |
| Solar Lance's ray (CH5) | from F's eye, east, range 30: x 0 .. 30, z 0 | yes, its far end on the edge |
| him, CH6 | G = F + (10, 0), facing east (SM8's stand) | yes |
| Smolder's four pulses (CH6) | from G, radius 12: x −2 .. 22, z −12 .. 12 | yes (GATE-smolder-3's table) |

No row moves him otherwise; no mob is placed.

## THE CLOCK

**The server tick.** A `wait: N` resumes exactly N ticks later, and steps with no wait between them run in one tick
(READ, `SelfTestRun.advance`). **P** is the tick of a row's first press (its `DRIVE use` or `DRIVE drop` line). The
`COOLDOWN start` line's `tick=` is `Bukkit.getCurrentTick()` at the start, which is the press's tick: the cooldown is
started INLINE in the press, on his own thread, before any hop (READ, `AbilityService.resolve`, `WeaponFire.attempt`,
`StoneCaster.cast`). A refusal reply is computed in the press's tick from the tracker's stored end tick (READ,
`CooldownTracker.ticksRemaining`): **remaining = ticks − (press tick − P)**, shown as `%.1f` seconds.

**A REPLY is ordered by P-R1** (the account: `verification.md`): it belongs to the earliest unanswered command whose text
it answers, and a press's chat reply (`On cooldown for …`) may be logged under a later step's line.

## THE TRACE LINE (T8)

`COOLDOWN start player=<him> key=<the tracker's key> base=<ticks after flat changes> reduction=<percent APPLIED>
ticks=<started> kind=<weapon|active|ultimate|accessory|other> tick=<t>`, for EVERY cooldown the engine starts while trace
is on (the setup turns it on). **`reduction=` is the percent APPLIED**: an ultimate under Chronos III reads `reduction=0`.
A weapon's key is `<weapon>/<input>` (READ, `CastTunes.castId`, the trigger ability's id); a stone ability's is its id.

## THE ROWS

Each row's lines are those between `SELFTEST recovery-chronos <row> START` and its `DONE`. **Every row is AUTO, SURVIVAL,
on the pad, and stages itself**: its level (1, RC3 2), `clear_inventory`, `clear_state` (`STAGE clear_state
cooldowns=cleared …`: every cooldown cleared, so every row presses from a cleared cooldown), `accessory: clear`
(`STAGE accessory clear cleared=0`), a mage (`class: mage`, or the Build screen's pick in CH5 and CH6), and his four
armour slots emptied before it puts on its own. A worn piece is read by `ARMOR slot=<s> item=<id> damage=<d> max=<m>
broken=<b>`. **Every sheet figure is the `rpg stats` reply's line**, read 10 ticks after a wear (two reconcile passes).
**Every press's `DRIVE` line reads `yaw=-90.000 pitch=0.000`** (his view set one tick before; a different yaw or pitch
on the line is the reading that he moved his mouse in that tick).

**THE BASELINE b:** RC2, RC4 and RC5 each read the bare sheet first. **Predicted `Health Regen 1.00/5s`** (his base 0.2
per second, level 1 adds none: EXECUTED, `LevelBonus.at(1).healthRegenPerSecond()` = 0). **If the bare line reads
another figure (his fragments are his own), every Recovery figure below is that figure plus the stated amount**, and the
row is read on the amounts.

### RC1 — RECOVERY'S TOOLTIP, WHOLE, AND THE POOL OVER 500 ROLLS (R4, R5)

- `HELDID slot=<n> item=iron_helmet`.
- The DUMP of its lore, **whole, as EXECUTED** (`rc1AndCh1_theTwoTooltipsWhole`, score 100, Recovery III active):
  **`Recovery III`, `""`, `Gear Score: 100`, `Defense: 10`, `Health Regen: +3/5s`, `""`, `Set Bonus (4 pieces):`, `+100
  Max Health`, `""`, `Honest plate. It has no opinion about who wears it.`, `""`, `Common Helmet`.** The `Health Regen`
  value in the health colour (`StatsBarText.HEALTH_COLOR`, asserted in `RecoveryTest`).
- `rpg enchant show`: `"Iron Helmet -- 1 slot(s)"`, **`  Slot 0: [*recovery III]`**, **`  active: recovery III (+3 Health
  Regen/5s)`**, `  raw: …`.
- `rpg enchant pool`: **`Pool: growth, mana_bank, mana_battery, protection, recovery, unbreaking`**, **`Unique pool: `**,
  **`Weapon pool: `** (a helmet's slot 0: nothing).
- `rpg enchant rollstats 500`: **`ROLLSTATS iron_helmet element=none rolls=500 weaponPool=0 uniquePool=0 normalPool=6`**;
  **`slot 0 (weapon): 0=500 1=0 2=0 3=0 4=0`**, **`slot 1 (unique): 0=500 1=0 2=0 3=0 4=0`**; slots 2 and 3 `0=0 1=<a>
  2=<b> 3=<c> 4=<d>`, summing to 500, each inside its ±3σ band (EXECUTED, `ManaBatteryGateArithmeticTest.mb1_theRollBands`:
  the same cascade, and a pool of six already fills its largest tier): **a ∈ [57, 105], b ∈ [157, 221], c ∈ [148, 212],
  d ∈ [30, 70]**; `ROLLSTATS true odds (before the pool cap): 4=10.000% 3=36.000% 2=37.800% 1=16.200%`.

### RC2 — THE SHEET: BASELINE, THEN ONE PIECE AT III (R3, R4)

- Bare: **`Health Regen 1.00/5s`** (b).
- The iron chestplate with Recovery III worn: `ARMOR slot=CHEST item=iron_chestplate damage=0 max=240 broken=false`;
  **`Health Regen 4.00/5s`** = b + 3.00, the number on the tooltip (EXECUTED, `theSheetsFigures`).

### RC3 — THE REAL HEAL, WITH ITS CONTROL, EVERY TERM NAMED (R3)

**The staging, as `GATE-healing-tome.md`'s rows:** level 2, armour and off hand off, `accessory: clear`, a mage,
**`saturation: 0`** (`STAGE saturation found=<s> set=0.0`: the UNSATURATED tier, ×1, READ `HealthRegen
.UNSATURATED_MULTIPLIER`), 40 ticks, `rpg heal 1000000`, then **`REGEN rate=0.200 saturation=0.0
customHP=105.000/105.000`** (r0 = 0.2: base, level 2 adds none, EXECUTED).

**HIS REGENERATION, EVERY TERM.** READ, `HealthRegenSystem`: his own per-player loop pays `HealthRegen.healAmount(rate,
saturated, 20, current, max)` every 20 ticks, on its own phase, through `CombatantStats.heal`, so **every payment is a
`HEALED amount=<a> after=<c>/105.000 dealer=self` line.** The rate is the stat (READ, `stats.healthRegenValue`), base plus
every modifier. Worn: r0 + Recovery III's 0.6 (`HealthRegen.perSecondFromPerFiveSeconds(3)`) = **0.800**; off: **0.200**.
Each payment is the rate × 1 × 1 s: **0.800** worn, **0.200** off (EXECUTED, `healAmount(0.8, false, 20, 97, 105)` =
0.8). **In any 100 ticks there are EXACTLY five payments**, the two reads being taken at the same phase of a tick.

| step | tick | prediction (r0 = 0.200) |
|---|---|---|
| the chestplate, Recovery III, in his HAND | | four `ARMOR` lines, each **`item=empty`** (READ, `SelfTestDrivers.itemId`: nothing worn, defence 0) |
| `rpg damage 8` | W | **`HURT before=8.000 after=8.000 defense=0.000 dealer=self`** (EXECUTED); his health 97.000/105.000 |
| worn, the hand emptied | W | |
| `probe_armor`, `probe_regen` (**A**) | W + 10 | `ARMOR slot=CHEST item=iron_chestplate … broken=false`; **`REGEN rate=0.800 saturation=0.0 customHP=<A>/105.000`**, A ∈ {97.000, 97.200, 97.800} (0 or 1 payment, at either rate, in the 10-tick settle) |
| `probe_regen` (**A + 100**) | W + 110 | **`REGEN rate=0.800 … customHP=<A + 4.000>/105.000`**, and between them **five `HEALED amount=0.800` lines** |
| off | W + 110 | |
| `probe_regen` (**B**) | W + 120 | **`REGEN rate=0.200 … customHP=<B>/105.000`**, B ∈ A + 4.000 + {0, 0.200, 0.800} |
| `probe_regen` (**B + 100**) | W + 220 | **`REGEN rate=0.200 … customHP=<B + 1.000>/105.000`**, and between them **five `HEALED amount=0.200` lines** |
| `rpg heal 1000000`, then `probe_regen` | | **`REGEN rate=0.200 saturation=0.0 customHP=105.000/105.000`** |

- **The piece adds exactly 3.000 over 100 ticks** (4.000 against the control's 1.000: 3 health per 5 seconds over 5
  seconds). Every allowed reading, EXECUTED at every settle count: 97.000 → 101.000, then 101.000 .. 102.600 → +1.000; he
  never reaches 105 before the heal, so no payment is capped.
- **If the first REGEN line reads another rate r0 (his fragments are his own), every figure is restated at r0:** worn
  r0 + 0.6, the worn gain 5 × (r0 + 0.6), the control's 5 × r0; the difference is still exactly 3.000. **A row whose
  readings then reach 105 before the heal is VOID, not a pass.**

### RC4 — LEVELS I AND II

- Bare **`1.00/5s`** (b); at I: **`Health Regen 2.00/5s`** (b + 1.00); taken to the hand, set to II, worn again:
  **`Health Regen 3.00/5s`** (b + 2.00).

### RC5 — STACKING, AND THE LEATHER SET

- Bare **`1.00/5s`**. Iron chestplate at III and iron leggings at II: `ARMOR` CHEST and LEGS, `broken=false`; **`Health
  Regen 6.00/5s`** (b + 3 + 2).
- A leather full set, its chestplate at III and its leggings at II: four leather `ARMOR` lines; **`Health Regen
  8.00/5s`** (b + the enchants' 5 + the set's 2: the set's `health_regen 2` per five seconds, through the SAME conversion,
  `ArmorSetBonus.engineValue` -> `HealthRegen.perSecondFromPerFiveSeconds`, EXECUTED).
- The leather boots swapped for untagged iron boots (the set off: its control): **`Health Regen 6.00/5s`** (the two
  enchants alone, equal to this row's first reading by construction).

### RC6 — CARRIED, NOT WORN; BROKEN; REPAIRED

- The piece at III in his HAND, nothing worn: **`Health Regen 1.00/5s`** (b: a carried piece adds nothing).
- `rpg durability set 100000` in the hand (`1/240 uses left (damage 239) -- BROKEN`), then worn: **`ARMOR slot=CHEST
  item=iron_chestplate damage=239 max=240 broken=true`** (`Durability.clamp` holds damage at max − 1, READ, as MB6 read);
  **`Health Regen 1.00/5s`** (a broken piece adds nothing).
- Back to the hand, `rpg durability set 0` (`240/240 uses left (damage 0)`), worn again: **`ARMOR … damage=0 …
  broken=false`**; **`Health Regen 4.00/5s`** (the control: the same piece, unbroken).

### CH1 — CHRONOS'S TOOLTIP, WHOLE, AND THE SLOT-0 POOLS OVER 500 ROLLS (T1, T7)

- `HELDID slot=<n> item=iron_chestplate`.
- The DUMP of its lore, **whole, as EXECUTED** (`rc1AndCh1_theTwoTooltipsWhole`): **`Chronos III`, `""`, `Gear Score:
  100`, `Defense: 16`, `Cooldown Reduction: 30%`, `""`, `Set Bonus (4 pieces):`, `+100 Max Health`, `""`, `Honest plate.
  It has no opinion about who wears it.`, `""`, `Common Chestplate`.** The `Cooldown Reduction` value in AQUA (asserted
  in `ChronosTest`).
- `rpg enchant show`: `"Iron Chestplate -- 1 slot(s)"`, **`  Slot 0: [*chronos III]`**, **`  active: chronos III (-30%
  Cooldowns)`**, `  raw: …`.
- `rpg enchant pool`: **`Pool: growth, mana_bank, mana_battery, protection, recovery, unbreaking`**, **`Unique pool: `**,
  **`Weapon pool: chronos`** (a chestplate's slot 0: Chronos alone).
- `rpg enchant rollstats 500`: **`ROLLSTATS iron_chestplate element=none rolls=500 weaponPool=1 uniquePool=0
  normalPool=6`**; **`slot 0 (weapon): 0=0 1=500 2=0 3=0 4=0`** (every roll offers it: a one-candidate pool always
  offers, T1's READ, EXECUTED `ChronosTest.fiveHundredRolls_everyChestplateOffersIt_noHelmetDoes`); **`slot 1 (unique):
  0=500 …`**; slots 2 and 3 in RC1's bands; the same true-odds line.
- **The control, an iron helmet:** `HELDID … item=iron_helmet`; **`Weapon pool: `**; **`ROLLSTATS iron_helmet element=none
  rolls=500 weaponPool=0 uniquePool=0 normalPool=6`**, **`slot 0 (weapon): 0=500 …`**.

### CH2 — A WEAPON'S COOLDOWN, AND ITS CONTROL (T3, T4 (i), T6)

- The chestplate at III worn: `ARMOR slot=CHEST item=iron_chestplate damage=0 max=240 broken=false`; the sheet's last
  stat line **`Cooldown Reduction30%`** (after `Crit Damage`; the label is wider than the column, so unpadded).
- `HELDID … item=blast_fungus`. At P (from F, facing east): **`COOLDOWN start player=<him> key=blast_fungus/right_click
  base=140 reduction=30 ticks=98 kind=weapon tick=P`** (EXECUTED: `reduce(140, 30)` = 98).
- At P + 20, the press refused: **`REPLY "On cooldown for 3.9s"`** (98 − 20 = 78 ticks, EXECUTED through the engine's
  format) [gray], and **no second `COOLDOWN start` line.**
- `STAGE clear_state cooldowns=cleared …` (its `fused=` counts the throw's chunks, removed unexploded; not a reading of
  this gate). The chestplate off: the sheet with **no `Cooldown Reduction` line** (shown only above 0).
- At P2: **`COOLDOWN start … key=blast_fungus/right_click base=140 reduction=0 ticks=140 kind=weapon tick=P2`**; at
  P2 + 20: **`REPLY "On cooldown for 6.0s"`** (120 ticks).

### CH3 — LEVELS I AND II

- At I: the sheet **`Cooldown Reduction10%`**; **`COOLDOWN start … base=140 reduction=10 ticks=126 kind=weapon`**.
- Cleared; the chestplate to the hand, set to II, worn: **`Cooldown Reduction20%`**; **`COOLDOWN start … base=140
  reduction=20 ticks=112 kind=weapon`**.

### CH4 — THE ORDER: FLAT FIRST, THEN THE PERCENT (T5)

- Blast Fungus with Fast and Fungal III: `rpg enchant show` **`  active: fast_and_fungal III (-3s cooldown)`**.
- At P: **`COOLDOWN start … key=blast_fungus/right_click base=80 reduction=30 ticks=56 kind=weapon tick=P`** ((140 − 60)
  × 0.7 = 56, EXECUTED twice: `ChronosCooldownTableTest.theOrder_flatFirstThenThePercent` over the shipped files and
  `AbilityServiceChronosTest.theOrder_inResolve` through the engine). **The other order would read 38.**
- At P + 20: **`REPLY "On cooldown for 1.8s"`** (36 ticks).

### CH5 — AN ACTIVE (T4 (ii)): SOLAR LANCE, FROM THE STONE'S RIGHT CLICK

**Why Solar Lance (the brief: "the cheapest to stage safely on the pad with no mob"):** a RAY (`cast: ray`, range 30, no
movement, no blast, no area), so its press moves nothing and it hits nothing on the empty pad; its base, 100, is moved by
no aspect (READ: `cinder_wake` targets `ember_step`, `lingering_sun` `solar_grenade`), so `base=` is the file's. Ember
Step is a dash (it moves him), Solar Grenade throws a burst and an area. **Mage has no class-wide active** (READ:
`content/builds/` holds `melee.yml` and `ranger.yml` only), so the build's Actives are the only actives a mage has.

- The pick: `CELL class=mage element=fire` (`expect_cell`); any other cell, the row stops there, `SKIPPED`.
- The chestplate at III worn. At P (the stone's right click, his Right slot): **`COOLDOWN start player=<him>
  key=solar_lance base=100 reduction=30 ticks=70 kind=active tick=P`**. The `kind=active` is the slot's (READ,
  `StoneCaster`: `Kind.ofSlot(slot)`), never the id's.
- At P + 20, refused: **no second `COOLDOWN start` line.** His action bar reads `Solar Lance -- ready in 2.5s` (50 ticks,
  EXECUTED through `StoneNotice`'s format): **his screen's, not read by this instrument** (AUTO reads the server).

### CH6 — AN ULTIMATE IS LEFT ALONE (T4 (iii))

- The pick (SM8's): `CELL class=mage element=fire`. The chestplate at III worn. He stands at G.
- At P (Q): **`COOLDOWN start player=<him> key=smolder base=6000 reduction=0 ticks=6000 kind=ultimate tick=P`** — the
  cooldown read at 6000 (T8's form: the percent APPLIED is 0). Then, as SM8: `SMOLDER cast … tick=C`, C = P + 1, and
  `SMOLDER pulse n=1..4` at C, C + 30, C + 60, C + 90, each `origin=` G; **no `SMOLDER hit` line.**
- At P + 20, Q again: **no second `COOLDOWN start` line and no second `SMOLDER cast` line.** The row waits out the four
  pulses (to P + 120, past C + 105 = P + 106).

### CH7 — TAKEN AT THE START, NEVER RECOMPUTED (T3)

- At P, worn at III: **`COOLDOWN start … base=140 reduction=30 ticks=98 kind=weapon tick=P`**.
- At P + 9 the chestplate off; at P + 19 the sheet: **no `Cooldown Reduction` line** (the stat is 0 now).
- At P + 40, refused: **`REPLY "On cooldown for 2.9s"`** (98 − 40 = 58 ticks). **A recompute at his armour now would read
  `5.0s`** (140 − 40 = 100): the two differ, so the row can tell them apart. **No second `COOLDOWN start` line.**

### CH8 — BROKEN, REPAIRED, CARRIED (T2)

- **Broken, worn:** `1/240 uses left (damage 239) -- BROKEN`; **`ARMOR slot=CHEST item=iron_chestplate damage=239
  max=240 broken=true`**; the sheet: **no `Cooldown Reduction` line**; at P: **`COOLDOWN start … base=140 reduction=0
  ticks=140 kind=weapon`**.
- **Repaired, worn (the control):** `240/240 uses left (damage 0)`; **`ARMOR … damage=0 … broken=false`**;
  **`Cooldown Reduction30%`**; **`COOLDOWN start … base=140 reduction=30 ticks=98 kind=weapon`**.
- **Carried, not worn** (taken into an empty hotbar slot; the fungus re-selected): **`ARMOR slot=CHEST item=empty …`** (READ, `SelfTestDrivers.itemId`);
  **no `Cooldown Reduction` line**; **`COOLDOWN start … base=140 reduction=0 ticks=140 kind=weapon`**.

### OWED: THE BLINK TOME'S COOLDOWN UNREDUCED (T4 (iv))

**Not a row:** staging a blink needs a mob targeting him (`GATE-blink-tome.md`), and this gate stages no mob. The rule is
held by the unit table (`CooldownReductionTest.whatItReduces`: `ACCESSORY` is not reduced;
`ChronosCooldownTableTest.theStonesAbilities`: 1200 stays 1200) and the wiring (`BlinkTomesWiringTest`: the tome's start
is an `ACCESSORY` start of its own length, through the seam). **OWED to the next gate that stages a blink:** its
`COOLDOWN start … key=accessory:blink … reduction=0 … kind=accessory` line with Chronos III worn.

## CC'S CALLS (this gate's)

1. **Solar Lance for CH5** (above: a ray, no movement, no blast, no aspect on it).
2. **The refusal reply as the reading of the remaining time** (CH2, CH4, CH7): the engine's own words, at a stated tick;
   no new dev command. The alternative, a `rpg cooldown` readout, would be an instrument the engine does not have.
3. **CH7's second press at P + 40, not P + 20**, so its reading (2.9 s) differs from CH2's (3.9 s) and from a recompute
   (5.0 s).
4. **CH8 runs broken → repaired → carried**, the piece moved by `item replace` between the chest slot and an empty hand:
   `hold:` cannot re-select a chestplate by id (READ, `SelfTestDrivers.hold`: weapon and accessory ids only).
5. **RC5 uses the leather set** (Recovery's own stat; the leather set's bonus is health regen), as MB5 used the golden set.

## OPEN FOR BEN (every placeholder in this stack, in one list)

- **Recovery's icon** (`glistering_melon_slice`), **its stat line** (`Health Regen: +3/5s`) and **its effect suffix**
  (`(+3 Health Regen/5s)`).
- **Chronos's icon** (`clock`), **its stat line** (`Cooldown Reduction: 30%`), **its effect suffix** (`(-30% Cooldowns)`)
  and **the sheet's line** (`Cooldown Reduction` + `30%`, shown only above 0, AQUA).
- **The Blink Tome's 60-second cooldown under Chronos: left unreduced** (he did not say).
- **The Build screen's Cooldown figures: left at the base** (not the reduced value).
- **The 4-tick floor** under any reduced cooldown (a guard).
- **For the seat and Ben, a FINDING (plan 2.9):** under the 4-tick held-input grid fit, a HELD fast weapon keeps much of
  its cadence (the Boltor's 16 reduces to 14 / 13 / 11, held at 16 / 16 / 12). Clicked presses and the stone are not on
  the grid.

## WHAT ONLY THE BOOT CAN SHOW

- That the engine's start lines read as predicted on his own character (his fragments, his build) on the real server.
- That the throw, the ray and the Q are refused on the real tracker at the stated ticks (the replies).
- **What the boot cannot show either, and stays owed:** the action bar's `ready in` (his screen); the Blink Tome's start
  (no mob); held fire under Chronos (the grid finding, a reading of the client).

## R0b, RUN BEFORE COMMIT

On `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this tree (2026-11-28 16:20, `./mvnw -q package -DskipTests`, before
the commit): **`GATE-recovery-chronos-r0b.ps1` 14 `PRESENT` / 0 `ABSENT`, then 4 `ABSENT` / 0 `PRESENT`, then 2
`PRESENT`, as predicted; `GATE-smolder-3-r0b.ps1` 9 / 0, 5 / 0, 2 / 0.** **Its control, the jar the last boot deployed
(`run/plugins`, 01:08):** 14 `ABSENT`, 4 `ABSENT`, 2 `ABSENT` (none of the new files exists there, so the controls,
which read the new files, read ABSENT too). **One needle was corrected while running it:** the trace needle first read
`CooldownReduction.class` and was ABSENT on this tree; `line()` lives in the nested record, so the string is in
`CooldownReduction$Start.class`. And one edit of the script no-opped silently (a `perl` substitution with `$` in it) and
was redone with an editor; the second run is the one quoted. This is a reading of jars on this machine, not of the
deployed one: R0b proper is the deployed jar's.
