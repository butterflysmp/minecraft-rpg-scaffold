# GATE — SOULS, SOUL BANK, THE SOUL KNIFE (2026-11-28)

**Status: NOT RUN.** The plan is `docs/plans/PLAN-souls.md`. The scenario is
`paper/src/main/resources/selftest/GATE-souls.yml`. The stack, bottom up: #346 `feat/ultimates-3`, #347 `feat/recovery`,
#348 `feat/chronos`, #349 `feat/recovery-chronos-gate` (all four FROZEN, NOT RUN), then `feat/souls`, `feat/soul-bank`,
`feat/soul-knife`, and this, the ONE gate branch at the top, `feat/souls-gate`. **Every prediction below was written
before any boot, and is frozen from the seat's approval.** No boot without Ben's own "ready" and the seat's approval of
the code AND this gate from origin. The queue, the lint, the ask and the staging are held by `SoulsGateCommandTest`; every
figure below is EXECUTED in `SoulsGateArithmeticTest` (and the unit tables it cites).

**GAME MODE: SURVIVAL.** Every row is AUTO but one: **SO3 asks ONE question.**

## WHAT BEN TYPES — ONE COMMAND, FOR THE -3 GATES, RECOVERY-CHRONOS AND THIS ONE

```
/rpg selftest smolder-3+solar-flare-3+recovery-chronos+souls
```

- `smolder-3`, `solar-flare-3` and `recovery-chronos` exactly as their own gate files list them (their rows and
  predictions unchanged): **he answers their TWO questions, SM8's and SF12's.**
- `souls`, this whole gate, **LAST**: its setup, then SO1 to SO8. **He answers ONE question, SO3's** (below). It runs after
  every other row, so nothing it stages touches a row of the earlier gates.
- He types it on the pad's server, standing anywhere; each setup takes him to the pad.
- **No row picks into a build**, and none asks anything of his ground, position, inventory, builds or accessories: every
  row stages and the run's restore puts back what it changed (his souls included: `souls=` on CAPTURED and RESTORED).

**How long it runs (an ESTIMATE from the scenario's `wait:` steps, not a measurement):** this gate's waits sum to **645
ticks** (setup 40; SO1 68, SO2 104, SO3 82, SO4 82, SO5 128, SO6 48, SO7 77, SO8 16; `awk` over the file's `- wait:` lines
per row, 2026-11-28), about half a minute, with each row's CLEAN about half a minute more, plus his one answer.

## SAFETY — 8.000 FOR THE WHOLE COMMAND; THIS GATE ADDS 0.000 (S-1 TO S-3)

- **NO row of this gate wounds him.** No `rpg damage`, no `damage`, no `kill @s`, no SPAWN (asserted:
  `SoulsGateCommandTest.oneAsk_noWound_everyMobFrozen`).
- **Every mob is a frozen zombie it summons itself**: six `summon zombie ~2 ~ ~0 {NoAI:1b, ... Tags:[..., "selftest"]}`
  (asserted, all six), two blocks east of him. **A NoAI mob runs no goals, so it never attacks** (the same staging, and
  the same reading, as `GATE-bone-club.md`'s SAFETY: "NO row deals him damage"). At night (18000) none burns; a burning
  zombie would not damage him either. No zombie lives past its row (each kill row kills it; SO7 removes its own with `kill @e[tag=selftest,distance=..64]`, the other rows' form: D2, 2026-11-28).
- **No S-1 term to execute**: no dealer prices damage to him. S-3 has no dealer's score to seed.
- **THE SUM: smolder-3 0.000 + solar-flare-3 0.000 + recovery-chronos 8.000 + souls 0.000 = 8.000, at or under 20.000**
  (`SoulsGateArithmeticTest.safety_theWholeCommand`; recovery-chronos's 8.000 is its RC3 wound, EXECUTED in its own file).

## CARRIED STATE — THE BOOTER'S CHECKLIST FOR THE WHOLE COMMAND, IN THIS ORDER (`.claude/rules/booting.md`)

**This REPLACES `GATE-recovery-chronos.md`'s (and so `GATE-smolder-3.md`'s) checklist and R0 for a boot of THIS branch's
head**, and carries their steps as written there. The loaded counts and the scenario totals change; each new figure is
stated in R0 with how it was recounted.

1. The seat's approval of the code AND this gate (and the frozen earlier gates) from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for `feat/ultimates-3`, `feat/recovery`, `feat/chronos`,
   `feat/recovery-chronos-gate`, `feat/souls`, `feat/soul-bank`, `feat/soul-knife` and `feat/souls-gate`, each equal to
   what the seat diffed; CI green on each, bound by `headSha`. `git status --porcelain` prints nothing and `git rev-parse
   HEAD` equals `feat/souls-gate`'s head.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-souls`: `run\world`,
   `run\plugins\Rpg` with their file counts and copy counts, his player `.dat` with its bytes, **his build file's bytes
   and hash, his accessory file's bytes and hash, and his profile's `archetypeId`, element and `souls` key (absent, or
   its value) quoted before the boot.** The run puts his stored builds back whole (`CAPTURED … builds=[…]` and `RESTORED
   … builds=[…]` equal); **his build file's bytes before the boot EQUAL its bytes after /stop.**
5. **The world's saved difficulty,** read from the decompressed `level.dat`, before and after the run.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. `./scripts/dev-server.sh --refresh-content`; the `Done` matched to a log newer than the deployed jar.
9. R0 read on this boot's log; **"R0 PASSED" in its own message, before he logs in.** His first `joined the game` time
   reported beside R0's.
10. After his `/stop`: the clean-stop lines, no `java` process left; his build file, accessory file and profile read
    again (step 4), **his profile's `souls` key equal to step 4's** (S5: kept through a stop).

**His saturation and souls are CAPTURED at run start and put back** (`saturation=` and `souls=` on the RESTORED line).
**Weather is not captured by the run** (READ: `SelfTestSnapshot` has no weather field); no row changes it.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/souls-gate`'s head as `git ls-remote --heads origin feat/souls-gate` prints it,
  shortened. Not `-dirty`, not `unknown`.
- **R0b:** ALL THREE scripts on the DEPLOYED jar.
  - `docs/gates/GATE-souls-r0b.ps1`: before `'--- absent'` **22 `PRESENT`, 0 `ABSENT`**; between `'--- absent'` and
    `'--- controls'` **6 `ABSENT`, 0 `PRESENT`**; after `'--- controls'` **2 `PRESENT`, 0 `ABSENT`**. 32 lines in all.
  - `docs/gates/GATE-recovery-chronos-r0b.ps1`: **14 / 0, 4 / 0, 2 / 0**, unchanged.
  - `docs/gates/GATE-smolder-3-r0b.ps1`: **9 / 0, 5 / 0, 2 / 0**, unchanged.
  - **Run before commit on a jar built from this tree: the bottom of this file.**
- **D2's lines:** `SELFTEST RUN CAPTURED … builds=[…] souls=<s>` and `SELFTEST RUN RESTORED … souls=<s> …`, the two
  `builds=` fields EQUAL, **the two `souls=` fields EQUAL** (row 9 of the brief), no `NOT-RESTORED=`. **<s> is his stored
  souls at run start**: predicted **0** (his element is not undead and no Soul Bank item existed before this stack; if
  step 4 quoted another value, <s> is that value).
- **R0c:** `Loaded 11 abilities, 52 visuals, 5 statuses, 7 elements, 31 enchants, 3 pools, 6 fragments, 6 aspects, 28
  weapons, 1 shields, 28 armor, 5 tools, 8 accessories, …` (**31 enchants**, was 30: + `soul_bank`, recounted `ls
  paper/src/main/resources/content/enchants/*.yml | wc -l` = 31; **28 weapons**, was 27: + `soul_knife`, recounted `ls
  .../content/weapons/*.yml | wc -l` = 28, held by `BootCountLinesTest`; every other count unchanged from
  `GATE-recovery-chronos.md`'s R0c) and **`Mint-on-craft: 42 indexed, 42 claiming, of 62 gear definitions`** (was 61:
  the knife is a gear definition that claims no craft; EXECUTED, `BootCountLinesTest.mintOnCraftIsMeasured`). **0**
  `WARN]: [Rpg]` (control: `INFO]: [Rpg] Loaded` reads 1 or more); none of `Refusing`, `Skipping`, `SEVERE`, `Exception`.
- **R0d:** exactly one **`[Rpg] Selftest: dev server, 604 scenarios across 65 gates [melee-cell, …, recovery-chronos,
  souls]`**. Recount: 65 files, 669 keys (`cat GATE-*.yml | grep -cE '^[A-Za-z0-9_-]+:'`), 65 setups, so 604. Control:
  660 + 9 (this gate's setup and SO1 to SO8) = 669 (held by `SelfTestScenariosTest`). Controls: `596 scenarios` ABSENT,
  `64 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.

## THE COORDINATE TABLE (pad coordinates from the stand column F = (0, 0): x east, z south)

| what | where | inside the preflight `-2 -12 30 12` (GATE-recovery-chronos's) |
|---|---|---|
| him, every row | F (0, 0), block-centred, facing east (yaw −90, pitch 0) where a row swings | yes |
| every zombie (`k`, `m`, `t`) | F + (2, 0), its feet at his feet's height | yes |
| a swing's reach | the knife's and the sword's melee, 3.0 blocks, arc 120: the zombie at 2 | yes |
| a dead zombie's drops (an item, an orb) | at F + (2, 0); each removed by the row with a BOUNDED volume, `x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4` from his feet at F: x −0.5 .. 5.5, dy 0 .. 4 (floor to four above), z −1.5 .. 3.5 (the selector's box is its corner plus d + 1 on each axis) | yes: inside the pad's cleanup box x −3 .. 46, z −14 .. 14, dy −1 .. 16 (the seat's D1) |

No row moves him otherwise; no row places a block.

## THE CLOCK

**The server tick.** A `wait: N` resumes exactly N ticks later, and steps with no wait between them run in one tick
(READ, `SelfTestRun.advance`). **K** is the tick of a row's `attack:` (its `DRIVE attack` line). The melee hit reaches
the store through `ctx.scheduler().onEntity(entity, …)` (READ, `BukkitCombatant.applyDamage`), which may run in the
next tick, so **the `PLAYERHIT`, the death and the `SOULS gain` line carry K or K + 1** (a RANGE, not a control: the
rows read the gain by its other fields). Inside that one store call the whole death chain runs synchronously on the
mob's thread (READ, `applyNow`, `MobDeathSystem.onChange`), and the gain runs inline there (`SoulKills`, CC'S CALL, no
hop), so **the `SOULS gain` line carries the same tick as the hit's `PLAYERHIT`**.
A `SOULS clamp` line is written by the reconcile loop's first pass after the piece changes: **within 5 ticks** of the
`item replace` (READ, `PlayerHealthSystem.RECONCILE_PERIOD_TICKS` = 5), so its `tick=` is one of the five after it; every
row reads it after a `wait: 10`. A `REPLY` is ordered by P-R1 (`verification.md`): it belongs to the earliest unanswered
command whose text it answers.

## THE LINES (all written while trace is on: the setup turns it on)

- **`SOULS gain player=<him> victim=zombie harvesting=<h> before=<b> after=<a> max=<m> tick=<K>`**: every credited kill
  of a non-player, non-summon victim; a refusal reads `after == before`.
- **`SOULS clamp player=<him> before=<b> after=<a> max=<m> tick=<t>`**: his stored souls lowered to a fallen max, once.
- **`SOULS skip player=<him> victim=<type> reason=<player_victim|summon_victim|summon_kill> tick=<t>`**: a credited kill
  refused before the harvesting check (CC'S CALL). **No row of this gate stages one** (no summon: OWED, below).
- **The dev reply** (`rpg souls`, `rpg souls set <n>`): **`REPLY "SOULS player=<him> current=<c> max=<m> harvesting=<h>
  seeded=true"`**, whole numbers, read by its named fields.

## THE ROWS

Each row's lines are those between `SELFTEST souls <row> START` and its `DONE`. **Every row is SURVIVAL, on the pad, and
stages itself**: level 1 (`rpg playerxp set @s 1 levels`), `clear_inventory`, `clear_state`, `accessory: clear`, a mage
(`class: mage`), his four armour slots and his off hand emptied, a full heal, and a 10-tick settle (two reconcile
passes) before its first read. **His souls at every row start are 0**: the previous row's last step takes its pieces off
(max 0, so any souls are clamped to 0) and SO1's first read checks it. A worn piece is enchanted in his HAND and moved to
its slot by `item replace`, as `GATE-recovery-chronos.md` does, and read by `ARMOR slot=<s> item=<id> damage=<d> max=<m>
broken=<b>`. **Every sheet figure is the `rpg stats` reply's line.** **Every swing has his view set one tick before it**
(`tp @s ~ ~ ~ -90 0`, `wait: 1`) after a full charge: the knife's attack speed 0.6 needs 34 ticks (`20 / 0.6` = 33.3,
the rule `GATE-bone-club.md` READ as 25 ticks at 0.8; DERIVED here, not read again), and every row waits 40 after the
weapon is held.

**THE KILL ZOMBIE:** `max_health 1.0`, hostile, score 100: **custom max 5** (EXECUTED, `MobScaling.maxHealth(1.0, false,
true, 100)` = 5.0), read by **`PROBE tag=k <uuid> zombie customHP=5.000/5.000 …`** before the swing. One hit of the knife
(71 at score 100) or the iron sword (23) kills it, crit or not, through any zombie defence. **The death is the engine's
credited kill**: the hit is his (`dealerIsPlayer`), so `MobDeathSystem` resolves him as the killer and hands him to the
gain.

### SO1 — MAX 0: THE KNIFE IN HAND, A KILL, NOTHING GAINED (S2, S3, S4, S8)

- At the start, nothing worn: **`REPLY "SOULS player=<him> current=0 max=0 harvesting=0 seeded=true"`**; the sheet has
  **no `Max Souls` and no `Soul Harvesting` line** (its last line is `Crit Damage`'s; at max 0 and harvesting 0 the
  sheet is today's eight lines).
- `HELDID … item=soul_knife`. After 40: **`REPLY "SOULS … current=0 max=0 harvesting=1 seeded=true"`** (the knife in
  his main hand, not broken: S3); the sheet's LAST line **`☠ Soul Harvesting1`** (the skull leads it because the Max
  Souls line is absent), no `Max Souls` line.
- The kill: `PROBE tag=k … customHP=5.000/5.000`; at K a `PLAYERHIT … source=soul_knife/left_click … element=undead …`
  line, then **`SOULS gain player=<him> victim=zombie harvesting=1 before=0 after=0 max=0 tick=K`** (max 0: nothing).
- After: **`REPLY "SOULS … current=0 max=0 harvesting=1 seeded=true"`**.
- **The bar's souls field is ABSENT at max 0**: his screen, not read by this instrument; held by
  `SoulsBarAndSheetTest.atMaxZero_theBarIsTodaysChildForChild` (all four layouts). **OWED as a screen reading** (below).

### SO2 — SOUL BANK I, II, III; TWO PIECES SUM; BROKEN GIVES NONE (S2, S6, S8)

- At the start: **`REPLY "SOULS … current=0 max=0 …"`**.
- The iron chestplate with Soul Bank I worn: `ARMOR slot=CHEST item=iron_chestplate damage=0 max=240 broken=false`;
  the sheet's last line **`☠ Max Souls    10`**; **`REPLY "SOULS … current=0 max=10 harvesting=0 …"`**.
- Taken to the hand, set to II, worn: **`☠ Max Souls    20`**; **`max=20`**. Then III: **`☠ Max Souls    30`**;
  **`max=30`**. **No `SOULS clamp` line in any of these** (his souls are 0: nothing is above any max).
- The iron helmet with Soul Bank II worn beside it: `ARMOR slot=HEAD item=iron_helmet … broken=false` and `ARMOR
  slot=CHEST … broken=false`; **`☠ Max Souls    50`**; **`max=50`** (the two pieces sum: 30 + 20).
- The helmet off; the chestplate broken in the hand (`rpg durability set 100000`) and worn alone: **`ARMOR slot=CHEST
  item=iron_chestplate damage=239 max=240 broken=true`**; **no `Max Souls` line**; **`max=0`** (a broken piece gives
  none).
- Repaired in the hand (`rpg durability set 0`) and worn: **`ARMOR … damage=0 … broken=false`**; **`max=30`** (the
  control: the same piece, unbroken).
- **The gear score does not move it** (S6: flat): unit-held, `SoulBankTest.theTooltip_addsOneMaxSoulsLine_flatAtEveryScore`
  (the same +30 at 100 and 500), and the scan has no score term (`SoulBankModifierItemsTest`). **Carried gives none**:
  unit-held (the scan walks the four armour slots only, `SoulBankModifierItemsTest`); no row carries a Soul Bank piece.

### SO3 — THE GAIN, AND THE ONE ASK (S2, S3, S4, S8)

- Soul Bank III worn, the knife in hand, after 40: `ARMOR slot=CHEST … broken=false`; **`REPLY "SOULS … current=0
  max=30 harvesting=1 …"`**.
- The kill: `PROBE tag=k … customHP=5.000/5.000`; at K **`SOULS gain player=<him> victim=zombie harvesting=1 before=0
  after=1 max=30 tick=K`**. After: **`REPLY "SOULS … current=1 max=30 …"`**.
- **THE ASK, 3600 ticks, while the piece is still worn and his bar shows the counter:** *"Is there a soul counter (a
  skull) at the end of your action bar, and does it read 1/30? (yes / no / not sure)"* **PREDICTED: yes.** His bar then
  reads, left to right, `❤ <hp>/<max>`, `⛨ <d>` (the chestplate's 16 at score 100, plus any of his own), `✦
  <mana>/<max>`, and LAST **`☠ 1/30`** in dark green (the glyph and colour SEAT PLACEHOLDERS). The
  AUTO half (the gain, before 0 after 1) is the line above; the screen half is his answer.
- The piece taken off after his answer: within 5 ticks **`SOULS clamp player=<him> before=1 after=0 max=0 tick=<t>`**;
  **`REPLY "SOULS … current=0 max=0 harvesting=1 …"`**.

### SO4 — THE CONTROL: ANOTHER MELEE WEAPON IN HAND, NO GAIN (S3, S4)

- Soul Bank III worn, an **iron sword** in hand (harvesting 0), after 40: **`REPLY "SOULS … current=0 max=30
  harvesting=0 …"`**.
- The kill (the sword's 23 kills the 5-health zombie): at K **`SOULS gain player=<him> victim=zombie harvesting=0
  before=0 after=0 max=30 tick=K`** (the refusal reached the harvesting check). After: **`current=0 max=30`**.
- The piece off: **no `SOULS clamp` line** (his souls are 0).
- **SO3 and SO4 differ in exactly one staged term** (the weapon in the main hand), and read `after=1` against `after=0`.

### SO5 — THE CAP (S4)

- Soul Bank I worn (max 10), the knife in hand; **`rpg souls set 9`**: **`REPLY "SOULS … current=9 max=10 harvesting=1
  …"`**.
- First kill (`k`): **`SOULS gain … harvesting=1 before=9 after=10 max=10 tick=K1`**; **`REPLY "SOULS … current=10
  max=10 …"`**.
- Second kill (`m`, after a fresh 40-tick charge): **`SOULS gain … harvesting=1 before=10 after=10 max=10 tick=K2`** (at
  max: no gain past it); **`REPLY "SOULS … current=10 max=10 …"`**.
- The piece off: **`SOULS clamp … before=10 after=0 max=0`**.

### SO6 — THE CLAMP (S2)

- Soul Bank III worn; **`rpg souls set 25`**: **`REPLY "SOULS … current=25 max=30 harvesting=0 …"`**.
- A second iron chestplate at Soul Bank I made in the hand, then **put in the chest slot in ONE command** (the III piece
  replaced: max 30 to 10 in one change): `ARMOR slot=CHEST … broken=false`; within 5 ticks **`SOULS clamp player=<him>
  before=25 after=10 max=10 tick=<t>`** (ONE line); **`REPLY "SOULS … current=10 max=10 …"`**.
- The piece taken off (max 10 to 0): **`SOULS clamp … before=10 after=0 max=0`**; **`REPLY "SOULS … current=0 max=0
  …"`**.
- **That the clamp STAYS** (putting a higher piece back returns nothing): unit-held,
  `SoulsTransitionTest.theClampStays_aRiseAfterItReturnsNothing` (MS2 kills it).

### SO7 — THE KNIFE'S TOOLTIP WHOLE, AND ITS HIT (S7)

- **The crit staged away (CC'S CALL):** `rpg critchance -1` mints a `crit_chance_boost_TEMP` of −1, moved to his OFF
  hand; the crit-chance stat is then his base 0.15, plus any of his own sources, minus 1, which `Crit.chance` clamps to
  **0**, and a chance of 0 crits on no roll (EXECUTED, `SoulsGateArithmeticTest.so7_theHitSum_andTheCritStagedAway`,
  through the real store). The sheet's **`  Crit Chance  0%`**. (The command's floor was 0; it is −1 from this branch:
  dev tooling only.)
- `HELDID … item=soul_knife`; the DUMP of its lore, **whole, as EXECUTED** (`so7_theKnifesTooltipWhole`, score 100, no
  enchant): **`Undead`, `Gear Score: 100`, `""`, `Melee Damage: 71`, `Attack Speed: 0.6`, `+1 Soul Harvesting`, `""`,
  `Thin, cold, and patient.`, `What it cuts, it keeps.`, `""`, `Rare Melee Weapon`.** (`Undead` and `+1 Soul Harvesting`
  in dark green.)
- **THE SUM, every term:** `sent = ((71 x score/100) x enchantMultiplier + classDamageBonus + weaponLevelDamage) x
  chargeScale x critMultiplier = ((71 x 100/100) x 1.0 + 0 + 0) x 1.0 x 1` = **71.000**: enchantMultiplier 1.0 (`rpg
  enchant clear`; Sharpness could roll and is not active); classDamageBonus 0 (nothing worn, inventory cleared, his
  accessory slots cleared); weaponLevelDamage 0 (level 1, EXECUTED `LevelBonus.at(1).weaponDamage()` = 0.0);
  chargeScale 1.0 (a full charge, 40 ≥ 34, EXECUTED `AttackCharge.scale(FULL_CHARGE)` = 1.0); critMultiplier 1 (crit
  staged to 0). **No second reading is allowed.**
- The hit zombie `t` (max_health 200: **1000**, EXECUTED): two probes before the swing, 5 ticks apart, **EQUAL**
  (`customHP=1000.000/1000.000` twice: the control that nothing else moves it; night, NoAI). At K: **`PLAYERHIT
  caster=<him> source=soul_knife/left_click target=<t> zombie element=undead sent=71.000 crit=false triggerScore=100`**.
  The probe after reads below 1000 (the zombie's own defence takes its share; not predicted to the point).
- **No status line:** no `DOTTICK` and no `SCORCH` line naming `t` in the row (undead applies no status: BEN; held by
  `SoulKnifeContentTest.undeadDamageAppliesNoStatus`).
- **IF his own fragments add melee damage or crit damage** (they are his own and not staged), `sent=` reads 71 plus that
  term; the sheet's `Damage` line read before the swing names it. The crit cannot return: −1 covers any chance up to 1.

### SO8 — SOUL BANK'S TOOLTIP WHOLE, AND THE POOL OVER 500 ROLLS (S6)

- `HELDID slot=<n> item=iron_helmet`.
- The DUMP of its lore, **whole, as EXECUTED** (`so8_soulBanksTooltipWhole`, score 100, Soul Bank III active): **`Soul
  Bank III`, `""`, `Gear Score: 100`, `Defense: 10`, `Max Souls: +30`, `""`, `Set Bonus (4 pieces):`, `+100 Max Health`,
  `""`, `Honest plate. It has no opinion about who wears it.`, `""`, `Common Helmet`.** The `Max Souls` value in dark
  green (asserted in `SoulBankTest`).
- `rpg enchant show`: `"Iron Helmet -- 1 slot(s)"`, **`  Slot 0: [*soul_bank III]`**, **`  active: soul_bank III (+30
  Max Souls)`**, `  raw: …`.
- `rpg enchant pool`: **`Pool: growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking`**,
  **`Unique pool: `**, **`Weapon pool: `** (a helmet's slot 0: nothing).
- `rpg enchant rollstats 500`: **`ROLLSTATS iron_helmet element=none rolls=500 weaponPool=0 uniquePool=0 normalPool=7`**;
  **`slot 0 (weapon): 0=500 1=0 2=0 3=0 4=0`**, **`slot 1 (unique): 0=500 1=0 2=0 3=0 4=0`**; slots 2 and 3 `0=0 1=<a>
  2=<b> 3=<c> 4=<d>`, summing to 500, each inside its ±3σ band: **a ∈ [57, 105], b ∈ [157, 221], c ∈ [148, 212], d ∈
  [30, 70]** (the shipped cascade's largest tier is 4, so a pool of seven fills it as six did: GATE-mana-battery MB1's
  bands, EXECUTED there, re-read by `so8_theRollBands_areTheShippedCascadesOwn`); `ROLLSTATS true odds (before the pool
  cap): 4=10.000% 3=36.000% 2=37.800% 1=16.200%`.

### ROW 9 OF THE BRIEF — HIS SOULS CAPTURED AND RESTORED, EQUAL

Not a row: the run's own lines (R0's D2 bullet). **`SELFTEST RUN CAPTURED … souls=<s>`** at the run's start and
**`SELFTEST RUN RESTORED … souls=<s>`** at its end, **equal**, no `NOT-RESTORED`. The restore writes his profile's cache
and the loop re-seeds his pool from it on its next pass, against the max his restored armour gives (`SoulsService
.restore`; held by `SoulsServiceTest.theSelftestRestore_reseedsFromTheCapture`). A quit mid-run keeps the restored value
(`aQuitWhileLoadedButUnseeded_keepsTheProfilesValue`).

## OWED — WHAT A BOOT OF THIS GATE CANNOT SHOW

- **KEPT through death, logout and restart (S5):** unit-held (`SoulsProfileTest` round trip, `SoulsServiceTest` quit and
  stop saves, `SoulsTransitionTest.aFreshStatsRegistration_losesNothing` for respawn). Carried-state step 10 reads his
  profile's `souls` key after `/stop`, which this run restores to <s>; **a death with souls held, a relog and a restart
  with souls held are OWED to a later boot** (no row dies, quits or restarts).
- **The base 20 for an Undead player (S2):** no row can set element undead (PLAN-souls.md S2's READ). **OWED to the first
  Undead build.** Unit-held.
- **The bar at max 0 (no souls field):** his screen; unit-held (`SoulsBarAndSheetTest`), not asked (one ask only).
- **A summon's kill, a summon victim (S4's placeholder):** no row stages a summon. Unit-held (`SoulKillRule`,
  `SummonBlowsTest`, the wiring). OWED to the next gate that stages a summon kill.
- **A kill that finishes after the knife is put away, a Scorch burn's kill:** not staged (PLAN-souls.md S4's consequence).

- **THE LINT THAT NOW HOLDS D1 (the seat's D3, 2026-11-28): `UNBOUNDED_KILL`.** After a pad step, a `kill @e[...]` that
  names a `type=` with no `tag=` and no volume (`dx=`/`dy=`/`dz=`) is a finding (`ScenarioLint.unboundedKill`,
  `UnboundedKillLintTest`). The lint did not catch D1 before it. Run over every shipped gate it flags ONE other:
  **`summoner#SM8C`, `kill @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest]`**, frozen, listed by name in
  `KILL_RULE_PREDATES` and OWED to the seat's ruling. The setups' `tag=!selftest` mob sweeps at `distance=..64` carry a
  tag and are not this rule's (they too reach past the pad's box: a question for the seat, not built here).

## CC'S CALLS (this gate's)

1. **Kill zombies of `max_health 1.0` (5 custom health)** so any weapon's one hit kills, crit or not, and the iron-sword
   control kills as the knife does.
2. **The crit staged away by a −1 `crit_chance_boost_TEMP` in the off hand**; `rpg critchance`'s floor lowered from 0
   to −1 for it (dev tooling only).
3. **The ask placed after SO3's kill and before the piece comes off**, so the counter he is asked about is on his bar
   while he answers.
4. **SO6 swaps III for I in ONE `item replace`**, so the max falls 30 to 10 without passing through 0.
5. **Each kill row removes the dead zombie's item and orb inside a volume bounded to the pad's box** (`x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4`, the coordinate table). **CORRECTED 2026-11-28 (the seat's D1):** the first form was a sphere of 8 from F (`distance=..8`), which reaches x −8 and 8 below the floor, outside the pad's box. The row-start CLEAN cannot do it instead (READ, `SelfTestRun`): it removes selftest-TAGGED entities only (`SelfTestStaging.removedAtRowStart`), and the dropped-item clear (`clearDroppedItems`) is the PAD step's own, once per setup, and takes items, never orbs. **An orb may reach him before it is removed** (an orb is drawn to a player within a few blocks, and the zombie dies two blocks away): his XP is restored by the run's snapshot and every row sets his level, so it changes no reading.

## OPEN FOR BEN (every placeholder in this stack, in one list)

- **A kill by his summon: does NOT count** (SEAT PLACEHOLDER); and the edge it leaves: a status his summon applied that
  later kills is credited through the status and DOES count (PLAN-souls.md S4).
- **Soul Bank's icon** (`soul_lantern`), **its stat line** (`Max Souls: +30`) and **its effect suffix** (`(+30 Max
  Souls)`).
- **The Soul Knife's reach and arc** (the swords' 3.0 and 120), **its flavor** (two lines), **its tooltip line** (`+1
  Soul Harvesting`).
- **The action bar's souls field:** the skull glyph `☠` and dark green (the Undead element's), LAST after mana, shown
  only above max 0.
- **The stats sheet's two lines** (`Max Souls`, `Soul Harvesting`), each shown only above 0, LAST.

## R0b, RUN BEFORE COMMIT

On `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this tree (2026-11-28 21:20, `./mvnw -o -q package -DskipTests`,
before the commit): **`GATE-souls-r0b.ps1` 22 `PRESENT` / 0 `ABSENT`, then 6 `ABSENT` / 0 `PRESENT`, then 2 `PRESENT`
(32 lines), as predicted; `GATE-recovery-chronos-r0b.ps1` 14 / 0, 4 / 0, 2 / 0; `GATE-smolder-3-r0b.ps1` 9 / 0, 5 / 0,
2 / 0.** **Its control, the jar the last boot deployed (`run/plugins`, 2026-11-28 01:08):** 22 `ABSENT`, 6 `ABSENT`, 2
`ABSENT` (none of the new files exists there, so the controls, which read the new files, read ABSENT too). **Two defects
in the script were found and fixed while writing it:** the Slot-0 needle first matched `soul_bank.yml`'s own comment
("NO armor_slot:", a false presence; anchored to line start before any run), and the line-start needles printed a raw
newline into their own output line (fixed to print `\n`; the second run, 32 lines, is the one quoted). This is a reading
of jars on this machine, not of the deployed one: R0b proper is the deployed jar's.

## THE BOOT OF 08e7d273, 2026-11-28: READINGS FOR ALL FOUR GATES (written after the boot; nothing above is edited)

**The run ABORTED in SO1** at its first drop kill (`SELFTEST RUN ABORTED in selftest/GATE-souls.yml#SO1:
org.bukkit.command.CommandException: Unhandled exception executing 'kill
@e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]'`). **SO2 to SO8 did not run.** Every row of smolder-3,
solar-flare-3 and recovery-chronos ran. The readings of the frozen gates are recorded HERE, on this branch, because their
own files sit on frozen heads.

### THE CHECKLIST, TICKED

1. The seat's approval of #346 to #353 from origin; Ben's own "ready" (both in the conversation, 2026-11-28).
2. Heads on origin equal the seat's nine; CI `push=success pull_request=success` on each of the eight branch heads by
   commit; `git status --porcelain` empty; `HEAD` = `08e7d273159ba747b42642e5ebed0537e42481e5`.
3. `java.exe count: 0`.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-11-28-pre-souls`: `run\world files=193 copy=193`,
   `run\plugins\Rpg files=197 copy=197`; his player `.dat` (`run\world\players\data\b6ae27e9-….dat`, this server's
   layout, not `playerdata`) 5803 bytes; build file 775 bytes sha256 `ECE78D65EC2486CB…`; accessory file 95 bytes
   `FF48C3A3E4FB4DD8…`; profile 340 bytes `2419C02417B45609…`, `archetypeId=mage elementId=fire`, **no `souls` key**.
5. Saved difficulty (decompressed `level.dat`, `difficulty_settings` → `difficulty`): `normal` before and after.
6. `line 12:   dev-pack-on-join: true`; `rpgfight exists: False`.
7. "Booting now" sent in its own message before the boot; the boot command ran on Ben's next message.
8. Boot 22:59:18; deployed jar 23:00:00; `latest.log` first line 23:00:01 (after the deploy); `Done (7.198s)` at 23:00:08.
   **A first wait matched the PREVIOUS boot's `Done` (log 01:12, jar 01:08) and was discarded before any reading**: the
   trap step 5 of `booting.md` names, caught by reading the mtimes.
9. R0 read at 23:00:25 with 0 `joined the game` lines; "R0 passed" sent in its own message. **His first join:
   23:01:13**, after R0.
10. After `/stop` (23:03:17, clean-stop lines through `Awaiting termination of I/O pool`): `java.exe count: 0`; build file
    775 bytes `ECE78D65EC2486CB…` and accessory file 95 bytes `FF48C3A3E4FB4DD8…`, **both byte-identical** to step 4;
    profile 340 bytes, hash `E0344D2A2A11B286…` (changed: its last-seen time), `archetypeId=mage elementId=fire`, **no
    `souls` key** (absent reads 0: equal to step 4).

### R0 — PASS

- R0a `[Rpg] Build: 08e7d273`.
- R0b on the deployed jar (23:00:00): `GATE-souls-r0b.ps1` 22 PRESENT / 6 ABSENT / 2 PRESENT (32 lines);
  `GATE-recovery-chronos-r0b.ps1` 14 / 4 / 2 (22 lines); `GATE-smolder-3-r0b.ps1` 9 / 5 / 2 (18 lines).
- R0c `Loaded 11 abilities, 52 visuals, 5 statuses, 7 elements, 31 enchants, 3 pools, 6 fragments, 6 aspects, 28 weapons,
  1 shields, 28 armor, 5 tools, 8 accessories, 7 mobs, …`; `Mint-on-craft: 42 indexed, 42 claiming, of 62 gear
  definitions`; `WARN]: [Rpg]` 0 (control `INFO]: [Rpg] Loaded` 7); `Refusing` 0, `Skipping` 0, `SEVERE` 0, `Exception` 0.
- R0d one `[Rpg] Selftest: dev server, 604 scenarios across 65 gates [… recovery-chronos, souls]`; `596 scenarios` 0,
  `64 gates` 0.
- R0e `FIGHTWORLD sweep path=…\rpgfight folders=0`; `deleting` 0, `orphan` 0.
- D2's lines: `CAPTURED … builds=[ranger/fire:…;melee/fire:…] souls=0` and `RESTORED … souls=0 … builds=[…]`, both
  fields EQUAL, no `NOT-RESTORED` (the restore ran on the ABORT path; `BUILDS restore write settled ok=true`).

### SMOLDER-3 SM8 — PASS (AUTO lines and Ben's answer)

`CELL class=mage element=fire`; `DRIVE drop … yaw=-90.000 pitch=0.000`; `SMOLDER cast … tick=1586` (C); `SMOLDER pulse
n=1 tick=1586 origin=114.500 201.000 -3.500` (G), `n=2 tick=1616`, `n=3 tick=1646`, `n=4 tick=1676`, each
`origin=122.500 201.000 -3.500` (G + 8); no `SMOLDER hit` line. **ASK 1, verbatim: `answer="yes"`** to "Did nine spiral
arms of fire wind out from your feet, and are there enough particles now?". The ask's tick (P + 130) is not printed by
the instrument: NOT READ.

### SOLAR-FLARE-3 SF12 — PASS (AUTO lines and Ben's answer)

`CELL class=ranger element=fire`; `DRIVE drop … yaw=-90.000 pitch=0.000`; `SOLAR_FLARE cast … tick=1908` (C); `shot n=1
dir=-90.000 0.000 tick=1908`, `n=2 … tick=1918`, `n=3 … tick=1928`; `burst n=1 cause=range origin=141.500 202.620
-3.500 tick=1923`, `n=2 … tick=1933`, `n=3 … tick=1943` (H = 109.5 201 −3.5, so H + (32, 1.620, 0); C + 15, + 25,
+ 35); no `SOLAR_FLARE hit` line. **ASK 1, verbatim: `answer="yes"`** to "Was each burst all orange, with a deep boom in
place of the firework sound?". The ask's tick is NOT READ.

### RECOVERY-CHRONOS

- **RC1 — FAIL AS WRITTEN (two lines), the rest as predicted.** HELD lore whole: `Recovery III`, ``, `Gear Score: 100`,
  `Defense: 10`, `Health Regen: +3/5s` [gray, red], ``, `Set Bonus (4 pieces):`, `+100 Max Health`, ``, `Honest plate…`,
  ``, `Common Helmet`; `  Slot 0: [*recovery III]`; `  active: recovery III (+3 Health Regen/5s)`; `Unique pool: `;
  `Weapon pool: `; slots 0 and 1 `0=500`; slot 2 `1=66 2=204 3=183 4=47`, slot 3 `1=73 2=193 3=186 4=48`, all inside
  the bands; the odds line as predicted. **MISSED: `Pool: growth, mana_bank, mana_battery, protection, recovery,
  soul_bank, unbreaking`** (predicted without `soul_bank`) and **`normalPool=7`** (predicted 6). The cause is the stack:
  this boot carries #351's `soul_bank`, an armor normal. **This gate's SO8 predicts the seven, but `GATE-souls.md` did
  not restate RC1's and CH1's pool lines for this boot; that omission is CC's.**
- **RC2 — PASS.** Bare `  Health Regen 1.00/5s` (b = 1.00); `ARMOR slot=CHEST item=iron_chestplate damage=0 max=240
  broken=false`; `  Health Regen 4.00/5s`.
- **RC3 — PASS.** `STAGE saturation found=0.0 set=0.0`; `REGEN rate=0.200 saturation=0.0 customHP=105.000/105.000`;
  `ARMOR slot=CHEST item=empty`; `HURT before=8.000 after=8.000 defense=0.000 dealer=self`; worn: `REGEN rate=0.800 …
  customHP=97.000/105.000` (A = 97.000); five `HEALED amount=0.800` (97.800 … 101.000); `REGEN rate=0.800 …
  101.000` (A + 4.000); off: `REGEN rate=0.200 … 101.800` (B = A + 4.000 + 0.800); five `HEALED amount=0.200` (102.000 …
  102.800); `REGEN rate=0.200 … 102.800` (B + 1.000); full heal `REGEN rate=0.200 … 105.000/105.000`. Recorded, not
  predicted: the worn chestplate read `damage=1`; **Ben typed `/weather clear` at 23:01:57, inside RC3** (no row reads
  the weather).
- **RC4 — PASS.** `1.00/5s`, I `2.00/5s`, II `3.00/5s`.
- **RC5 — PASS.** `1.00/5s`; iron III + II: CHEST and LEGS `broken=false`, `6.00/5s`; the leather set: four leather
  `ARMOR` lines, `8.00/5s`; the boots swapped for iron: `6.00/5s`.
- **RC6 — PASS.** Carried `1.00/5s`; `1/240 uses left (damage 239) -- BROKEN`, `ARMOR … damage=239 max=240 broken=true`,
  `1.00/5s`; `240/240 uses left (damage 0)`, `ARMOR … damage=0 … broken=false`, `4.00/5s`.
- **CH1 — FAIL AS WRITTEN (two pool lines, both tables), the rest as predicted.** HELD lore whole: `Chronos III`, ``,
  `Gear Score: 100`, `Defense: 16`, `Cooldown Reduction: 30%` [gray, aqua], …, `Common Chestplate`; `  Slot 0: [*chronos
  III]`; `  active: chronos III (-30% Cooldowns)`; `Weapon pool: chronos`; `weaponPool=1`; slot 0 `0=0 1=500`; slot 1
  `0=500`; slots 2 and 3 inside the bands (`1=86 2=185 3=180 4=49`, `1=80 2=176 3=200 4=44`); the helmet control
  `Weapon pool: `, `weaponPool=0`, slot 0 `0=500`, slots inside the bands. **MISSED, as RC1: `Pool: …, recovery,
  soul_bank, unbreaking` and `normalPool=7`**, for both the chestplate and the helmet.
- **CH2 — PASS.** `ARMOR slot=CHEST … broken=false`; `  Cooldown Reduction30%`; `COOLDOWN start … key=blast_fungus/
  right_click base=140 reduction=30 ticks=98 kind=weapon tick=2711`; `On cooldown for 3.9s`, no second start; off: no
  `Cooldown Reduction` line; `base=140 reduction=0 ticks=140 … tick=2744`; `On cooldown for 6.0s`.
- **CH3 — PASS.** `Cooldown Reduction10%`, `reduction=10 ticks=126`; `Cooldown Reduction20%`, `reduction=20 ticks=112`.
- **CH4 — PASS.** `  active: fast_and_fungal III (-3s cooldown)`; `base=80 reduction=30 ticks=56 kind=weapon`; `On
  cooldown for 1.8s`.
- **CH5 — PASS.** `CELL class=mage element=fire`; `COOLDOWN start … key=solar_lance base=100 reduction=30 ticks=70
  kind=active tick=2923`; no second start. The action bar's `ready in 2.5s` is his screen: NOT READ, as the gate says.
- **CH6 — PASS.** `CELL class=mage element=fire`; `COOLDOWN start … key=smolder base=6000 reduction=0 ticks=6000
  kind=ultimate tick=3009`; `SMOLDER cast … tick=3010` (P + 1); pulses n=1..4 at 3010, 3040, 3070, 3100, each `origin=114.500
  201.000 -3.500` (G); no `SMOLDER hit`; the second Q: no second `COOLDOWN start` and no second `SMOLDER cast`.
- **CH7 — PASS.** `base=140 reduction=30 ticks=98 … tick=3164`; the sheet after the piece came off: no `Cooldown
  Reduction` line; `On cooldown for 2.9s` (not the 5.0s a recompute would read); no second start.
- **CH8 — PASS.** Broken: `1/240 … BROKEN`, `ARMOR … damage=239 … broken=true`, no sheet line, `reduction=0 ticks=140`;
  repaired: `240/240 …`, `ARMOR … damage=0 … broken=false`, `Cooldown Reduction30%`, `reduction=30 ticks=98`; carried:
  `ARMOR slot=CHEST item=empty`, no sheet line, `reduction=0 ticks=140`.

### SOULS

- **SO1 — VOID: THE ROW ABORTED** after its kill, at its first drop kill. **What it read before the abort, all as
  predicted:** `REPLY "SOULS player=BaronVonYeetus current=0 max=0 harvesting=0 seeded=true"`; the sheet with no souls
  line (its last line `  Crit Damage  2.00x`); `HELDID … item=soul_knife`; `… current=0 max=0 harvesting=1 …`; the sheet's
  last line `☠ Soul Harvesting1` [dark_green, gray, dark_green]; `PROBE tag=k … zombie customHP=5.000/5.000`; `DRIVE
  attack … charge=1.000 attack_damage=71.000`; `PLAYERHIT … source=soul_knife/left_click … zombie element=undead
  sent=71.000 crit=false triggerScore=100`; **`SOULS gain player=BaronVonYeetus victim=zombie harvesting=1 before=0
  after=0 max=0 tick=3393`**; then (logged after the abort line, P-R1) `… current=0 max=0 harvesting=1 …`.
- **SO2 to SO8 — NOT RUN.** SO3's ask was never asked.

### WHAT IT FOUND

1. **THE D1 FIX IS NOT A VALID COMMAND (CC's defect; approved by the seat from the diff; no instrument offline could
   see it).** READ, `javap -c -p net.minecraft.commands.arguments.selector.options.EntitySelectorOptions` on the
   deployed server jar (`run/versions/26.1.2/paper-26.1.2.jar`): every position and volume option (`x`, `y`, `z`, `dx`,
   `dy`, `dz`) reads `StringReader.readDouble()`. **A selector takes no `~`.** So `x=~-1` cannot parse, and the run's
   command step aborts on it. The bounded volume needs another form, for the seat to rule; for example the volume's
   corner set by the command's position: `execute positioned ~-1 ~-1 ~-2 run kill
   @e[type=minecraft:item,dx=5,dy=3,dz=4]` (the same box). **Not built: the gate is frozen.**
2. **RC1 AND CH1 MISS THEIR FROZEN POOL PREDICTIONS BY THE STACK'S OWN `soul_bank`.** Every other line of both rows read
   as predicted. A boot of a stacked head changes the earlier gates' content-derived lines; `GATE-souls.md`'s R0
   restated the counts that moved and **not these two row lines**. CC's omission.
3. Every other line of every row that ran read as predicted. Two of the three questions were answered, both "yes" (SM8, SF12); SO3's was never asked.
