# GATE — THE TOMES REWORKED INTO ENCHANTS: THE HEALING TOME AND THE BLINK TOME, AND AN OLD TOME'S TOOLTIP (2026-12-01)

**Status: NOT RUN.** The ONE gate for the stack, from the review seat's briefs of 2026-12-01: #379
`feat/healing-tome-enchants` (T1 to T8: TH1 to TH8), #380 `feat/blink-tome-enchants` (B1 to B8 and F1: TB1 to TB6, and
F1's half of TH1). The stack, each on the one before: master, #378 (the notes), #379 `b7fa389c`, #380 `1b8a42fa`, and this
gate's branch, `feat/tomes-gate`, last. The scenario is `paper/src/main/resources/selftest/GATE-tomes.yml`. **Every
prediction below was written before any boot.** No boot without Ben's own "ready" and the seat's approval of this gate from
origin. The queue, the lint, SAFETY's shape, the one ask, the landing's staging, F1c's store reads and the parse table are
held by `TomesGateCommandTest`; every printed figure is EXECUTED in `TomesGateArithmeticTest` (on the SHIPPED content),
the tooltips at mint also in `HealingTomeEnchantsGateArithmeticTest` and `HealingTomeEnchantsTest`. Plans:
`PLAN-healing-tome-enchants.md` (its section 6 held these rows' first predictions; this file supersedes it),
`PLAN-blink-tome-enchants.md`.

Ben, verbatim: *"1. Radiant Pulse - Heals 10/20/30 HP to each ally in an 8 Block Radius every 12s / 2. Read #1 / 3. Column
2: Pulsar - Decreases the cooldown of Radiant Pulse by 1s/2s/3s; Column 3: Overflow - Increases Healing Output by 5/10/15
HP; Column 4: Refund - Self Heals for an extra 5/10/15 every pulse / 4. Yes it's the same. Don't forget it should heal
friendly summons too"*; *"1. Levels 2 and 3 add one extra charge to it for a total of 3 (change the invisibility time to
6s) / 2. Column 2: Mirage - Increases invisibility time by 2s/4s/6s; Column 3: … Increases the range of Blink by 4/8/12
blocks"*; *"Use Displacement instead"*.

**GAME MODE: SURVIVAL.** **Every row is AUTO**: every click, press, equip and hit is driven; he presses nothing. **TH5 asks
ONE question**, of what he watched.

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest tomes
```

- Typed ALONE. Its setup takes him to the pad; he may stand anywhere when he types it.
- **He presses nothing.** In TH5 a gold TELL line says when to watch himself and his wolf; then he answers **ONE question**
  (3600 ticks to answer). Then `/stop`.
- Rows set his class, his RPG level, his vanilla XP bar, his saturation, his accessory slots and (TB5) his Build cell; the
  setup empties his armour slots. The run's restore puts back his builds, class, souls, accessories (with their stored
  levels), XP bar, inventory, saturation, the time of day and the weather. Nothing is asked of his ground, position,
  inventory, builds, accessories or hands.
- **Zombies, a cow and his own wolf appear on the pad.** The Blink rows' zombies keep their AI and cannot move or hurt him
  (SAFETY). The Healing rows and TB1 step him 10 blocks east (G); the Blink rows step him 20 blocks east; a blink moves him
  up to 28 blocks, always onto the pad's floor (THE LANDING); TB5 casts Smolder at G.

**How long it runs (an ESTIMATE, the sum of the scenario's `wait:` steps, 7104 ticks, not a measurement;
`tr -d '\r' < GATE-tomes.yml | awk '/^  - wait:/{s+=$3} END{print s}'`, 2026-12-01):** about six minutes, plus each row's
CLEAN and his one answer.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, in blocks, F the stand point's block centre (READ:
`SelfTestPad.standLocation`, block + 0.5, feet at the floor + 1). **Every row begins at F** (the row-start clean teleports
him to the stand). The pad's INTERIOR is **x −2 .. 45, z −13 .. 13** in whole blocks (`SelfTestPadShape`), so **x −2.5 ..
45.5, z −13.5 .. 13.5 from his feet**; the setup's `preflight: "-2 -13 45 13"` is **the whole interior**. THE STANDING
RULES: every cell a row puts him on, and **every area reach** (a ring, a burst, a pulse, any check that selects by radius),
is inside the preflighted box AND the pad's interior (D3, from GATE-smolder). `TomesGateCommandTest.theLandingsStaging`
holds the blink rows' steps; `d1_everyAreaCastIsPinnedAtG_…` and `areaReach_everyTomeWornAtFIsWornAtG` hold the places the
reaches are centred on; `TomesGateArithmeticTest.areaReach_*` executes each reach from the shipped content's own radius.

**G = F + (10, 0)**, where GATE-smolder-3 casts. The Healing rows and TB1 are moved there by `tp @s ~10 ~ ~ -90 0` right after
their staging, before anything is summoned or worn; TB5 reaches it from wherever the blink landed him by the run's `return`
to F and the same command.

**What the preflight reads** (setup, once, after `pad`; 48 x 27 = 1296 columns, two body cells each):
**`PREFLIGHT ok box=-2..45 east -13..13 south air=2592/2592 floor solid=1296/1296`**. Any other line ends the run before a
row (`ABORTED preflight`).

**What the void preflight reads** (setup, once, after the preflight; NEW, `SelfTestVoid`): every column of
**x −8 .. 48, z −28 .. 28** OUTSIDE the pad's footprint (the interior and its one-block rim, x −3 .. 46, z −14 .. 14), at
**dy −3 .. 1 from his feet**: 57 x 57 − 50 x 29 = **1799** columns, 5 blocks each. **PREDICTED:**
**`PREFLIGHT void ok box=-8..48 east -28..28 south dy=-3..1 outside=1799 unloaded=0 read=8995 solid=0`** (`unloaded=0`
INFERRED: every chunk within his view distance is loaded; an unloaded column is never read and can never be chosen, so
`unloaded=U` with `read=(1799 − U) x 5` and `solid=0` is also a pass). **Any `solid=` above 0 ends the run before a row**
(`ABORTED preflight_void: a solid block beside the pad, no row ran`), with a `first=<material> at dx dy dz`.

| row | what | where, from F | interior? | preflight? |
|---|---|---|---|---|
| all | him, at each row's start | F (0, 0) | yes | yes |
| TH1-TH8, TB1 | him, stepped after the staging, for the whole row | **G (10, 0)** | yes | yes |
| TH3, TH5, TH6a-c | his wolf (whistled at G, facing east) | near G, read by `probe_summon: "16"` | its own (it moves) | — |
| TH3, TH5, TH6a-c | the NoAI zombie that hits the wolf by selector | (14, 3) | yes | yes |
| TH7 | NoAI zombie `tz7`; NoAI cow `tc7` | (13, 0); (10, 3) | yes | yes |
| TB2-TB6 | him, stepped (and after each `return`, stepped again, but TB5's last) | **(20, 0)** | yes | yes |
| TB2-TB6 | the trigger zombie (TB2-TB5 WITH its AI; TB6 NoAI) | **(23, 0)**, 3 east of him | yes | yes |
| TB2-TB6 | him, after a blink: any spot the search can choose | THE LANDING, below | yes, every one | yes, every one |
| TB5 | him, for the refused press and the whistle | where the blink landed him (neither has an area reach) | yes (THE LANDING) | yes |
| TB5 | him, for the accepted Smolder press and its 105 ticks | **G (10, 0)**, by `return` then `tp @s ~10 ~ ~ -90 0` | yes | yes |
| TB5 | his wolf, whistled at the landing | near the landing; never struck by Smolder (READ: `harms(PLAYER, SUMMON)` is false) | its own | — |

**THE AREA REACHES** (EXECUTED, `TomesGateArithmeticTest.areaReach_*`, each radius read from its shipped content file;
from his feet, x .. x, z .. z):

| row | what selects by radius | radius (content) | centred on | reach | interior? | preflight? |
|---|---|---|---|---|---|---|
| **TB5** | **Smolder's four rings** (4 pulses, 30 apart, 15 of travel: the last front ends **105** ticks after the cast) | 12 (`smolder.yml` `cast.radius`) | **G (10, 0)**, where he stands through all 105 ticks | **x −2 .. 22, z −12 .. 12** | **yes** | **yes** |
| TH1-TH8 | Radiant Pulse's heal | 8 (`radiant_pulse.yml` `radiant_pulse.radius`) | G (10, 0) | x 2 .. 18, z −8 .. 8 | yes | yes |
| TB2-TB6 | the Blink's trigger, before a blink | 5 (`blink.yml` `trigger_radius`) | (20, 0) | x 15 .. 25, z −5 .. 5 | yes | yes |
| TB1 | the Blink's trigger (the old-form tome, worn) | 5 | G (10, 0) | x 5 .. 15, z −5 .. 5 | yes | yes |
| TB2-TB6 | **the Blink's trigger after a landing, and its clear check around each spot it weighs** | 5 (`trigger_radius`, `clear_radius`) | a pad floor cell, x −2 .. 45, z −13 .. 13 | **x −7 .. 50, z −18 .. 18** | **NO** | **NO** |

- **The trigger zombie at (23, 0) is 13 from G, outside Smolder's 12** (executed): no ring reaches a body, so TB5 predicts
  **no hit line**. His wolf is inside but is never struck (READ, above).
- **The controls:** Smolder at F reaches x −12, the pulse at F x −8, the trigger at F x −5: none is inside, which is why the
  rows that wear a tome or cast move to G first (executed, the same test).
- **THE LAST ROW IS NOT INSIDE, AND IT IS STATED, NOT HIDDEN** (`areaReach_theBlinksChecksAroundALanding_reachPastThePad`,
  executed over the range-28 search's own 1213 spots). Both checks only READ hostile mobs: the clear check refuses a spot,
  and the trigger needs a hostile mob already targeting him. Neither acts on anything, and neither can move him off the pad
  (THE LANDING). What they could read past the pad is emptied by the setup's four stray-hostile kills (64 blocks) and no
  natural spawns, so `safe=` is as predicted. A hostile out there could only LOWER `safe=` or start a blink that lands on
  the pad. **This is the seat's to rule** (OPEN FOR THE SEAT, below): `clear_radius` and `trigger_radius` are content, and
  the pad's edge cells are spots the search may choose.
- The instruments that read by radius (`probe_summon: "16"`, `probe: "<tag> 8"`, `probe_target`'s 16) read only his own
  summon or a tagged body; they act on nothing and are not area reaches.

### THE LANDING (the seat's rule: every spot a blink could choose is inside the preflighted box AND the pad's interior)

**The search** (READ, `Blinks.search`, #380's `BlinkPadLandingTest`): every column within the range of his feet, at five
heights (his feet's y, ± `VERTICAL_REACH` 2); a spot needs a SOLID floor under two clear body cells, in a LOADED chunk,
inside the border, more than 5 blocks (`clear_radius`) from every hostile; **no line of sight**. So at range 28 from (20, 0)
its disc reaches x −8 .. 48, z −28 .. 28: far past the pad's 4-high rim. Blockers cannot close that; **the void preflight
does**: at every height a chosen spot's FLOOR could take (feet y −1 ± 2, so dy −3 .. 1 from his feet at F), no column
outside the footprint holds a solid block, so no spot there has a floor.

**EXECUTED, `TomesGateArithmeticTest.landing_*`:** the real decision on THE GROUND AS THE RUN HAS PROVED IT (the pad's own
cells; outside the footprint, every floor at those heights NOT solid, as the void preflight read; everything else at its
WORST: a safe floor and a clear body), from his feet at (20.5, 1, 0.5) with the trigger at (23.5, 1, 0.5):

| range | the levels that give it | spots the search can choose (`safe=`) | each one |
|---|---|---|---|
| 16 | Displacement 0 | **662** | on the interior's floor (y 1), inside the box, more than 5 from the trigger |
| 20 | Displacement I | **910** | the same |
| 24 | Displacement II | **1124** | the same |
| 28 | Displacement III (TB4) | **1213** | the same |

- **The box holds the whole disc at 28:** every column within 28 of (20, 0) outside the footprint lies in x −8 .. 48,
  z −28 .. 28 (`landing_theVoidBoxCoversTheWholeDiscAt28`, with its control that the disc does reach past the rim).
- **THE CONTROL:** with the same decision and NO void read (the cells outside at their worst), range 28 offers spots off the
  pad (`landing_theControl_withoutTheVoidReadSpotsOffThePadAreChoosable`). So the preflight is what closes it, not the model.
- **The rows only ever use 16 (TB2, TB3, TB5, TB6) and 28 (TB4).** 20 and 24 are executed because the rule says "up to 28".
- Because every chosen spot is a pad cell the pad step builds and the preflight reads, the real `safe=` equals the table's
  (INFERRED: the pad is its shape; the pad step repairs it and the preflight reads its air and floor).

## SAFETY — 15.000 (S-1 TO S-3)

- **S-1, every term EXECUTED (`TomesGateArithmeticTest.safety_*`):**
  - **The ONE wound to him: TH4's `rpg damage 15`.** READ: `RpgCommand.damageSelf` calls `stats.damage(id, 15, id, true)`;
    no score, attack attribute or difficulty term reaches it. EXECUTED: **`before=15.000 after=15.000`**, his health
    **`85.000/100.000`** (`safety_theOneWound_15`).
  - **The Blink's trigger zombies (TB2 to TB5) keep their AI, as the brief asks, and cannot hurt him.** Summoned WITH an NBT
    argument: READ (javap, `SummonCommand`) that form skips `Mob.finalizeSpawn`, so **no weapon**. **No reach:**
    `Mob.DEFAULT_ATTACK_REACH` READ as `Math.sqrt(2.04f) − 0.6f`; executed with both bodies 0.6 wide it touches at
    **1.428** blocks; the zombie stands **3** east, with **`movement_speed` 0**, so it never closes. **No damage:**
    **`attack_damage` 0**; a melee hit is priced at the dealer's SEEDED attack (READ: `MobNameplateManager` seeds
    `MobScaling.attackDamage(MeleeSeed.attack(base, main hand))`), executed at base 0 and the overworld's score 100:
    **0.000** (`safety_theBlinksTrigger_cannotReach_andWouldDeal0`). Two independent guards.
  - **A blink cannot put him anywhere he can fall or suffocate:** THE LANDING.
  - **THE SUM FOR THE WHOLE COMMAND: 15.000, under 20.000.**
- **S-2: nothing else wounds him.** TH5 (level 9), TH6c and TH8 (level 5) hurt him by RAISING HIS MAX, which is no wound
  (EXECUTED in #379: no DAMAGE change, `100.000/140.000` and `100.000/120.000`). Every other `damage` the gate sends lands
  on a mob by selector: the five wolf hits (`by` a NoAI zombie) and TH7's two (a NoAI zombie and a NoAI cow). No `kill @s`,
  no SPAWN. TB5's Smolder cannot strike him: READ, `CastExecutor.ringPass` skips the caster (`c.id().equals(caster.id())`).
  `TomesGateCommandTest.safety_*` asserts the shape: the ONE `rpg damage`, every AI zombie unarmed and still and 3 east,
  every wolf-hitter NoAI, every kill tagged and bounded.
- **S-3: the pad's score is the overworld's, 100, its worst and only** (READ: `DimensionGearScore.of(OVERWORLD, d)` is 100
  at every distance; executed in `safety_theBlinksTrigger_*`). The wolf-hitters' price is at that score (THE WOLF, below).
- **The kills:** the setup's four stray-hostile kills (`kill @e[type=minecraft:<zombie|skeleton|spider|creeper>,
  distance=..64,tag=!selftest]`, as GATE-smolder-3's) and `kill @e[tag=selftest,distance=..64]`; each body's own
  `kill @e[tag=<its tag>,distance=..16]` or `..48`.

### THE WOLF: ITS WOUND, AN EXECUTED TERM THOUGH IT IS NOT HIS HEALTH (the seat's F2)

- **His wolf:** `bone_whistle` at `rpg gearscore set 100`: **max 100** (READ `bone_whistle_wolf.yml` `health: 100` x 100/100;
  EXECUTED `GearScore.scaledDamage(100, 100)`). A mage can whistle (F2, accepted).
- **The hit:** a NoAI zombie with **`attack_damage` 10** in its NBT, `damage <the wolf> 1 minecraft:mob_attack by <it>`.
  READ: `RpgListeners.onSummonDamaged` cancels the vanilla event on a mob hit and prices it on the store by
  `SummonHitPrice` at the dealer's SEEDED attack; seeded as above. **EXECUTED (`theWolf_100_woundedTo50`): 5 x 10 x 100/100 =
  `50.000`; the wolf `100.000 → 50.000`.** The command's own reply is **`Target is invulnerable to the given damage type`**,
  and that is expected (`.claude/rules/verification.md`, AN AUTO READING …: a cancelled event makes `hurtServer` false).
  Read the hit by the `SUMMONPROBE … health=50.000/100.000` line, never by the reply.
- **Its missing 50 covers every heal a row predicts on it** (45 is the largest), and 50 never kills it.
- **UNVERIFIED: whether a summon regenerates on the store.** So every heal on the wolf is predicted from the `before=` its
  own `PULSE heal` line prints: **`after = before + amount`**, with `before` at least 50.000.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for #378's, #379's, #380's and this branch, and master, equal to what the
   seat diffed; CI green on each by `headSha`. `git status --porcelain` prints nothing; `git rev-parse HEAD` equals
   `feat/tomes-gate`'s.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-tomes`: `run\world`,
   `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes; **his build file's and accessory
   file's bytes and hash; his profile's `archetypeId`, element and `souls` key.** His build file's and accessory file's
   bytes before the boot EQUAL their bytes after /stop.
5. **The world's saved difficulty**, read from the decompressed `level.dat`, before and after; **and its time and weather**
   (`DayTime`, `raining`, `thundering`), before and after.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a): `tail -n +1 -f <scratchpad>/console.txt |
   ./scripts/dev-server.sh --refresh-content`. **The deployed jar's mtime and `run/logs/latest.log`'s first-line time are
   read and recorded BEFORE any other line** (the first precedes the second); the `Done` is read in that log.
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message, the moment the last R0 line is read, before
   any tally, and before he logs in.** His first `joined the game` time reported beside R0's; a join before ANY R0 line
   voids R0.
10. After his `/stop`: the clean-stop lines, no `java` process left; **the feeder stopped and read stopped (step 9a)**;
    his build file, accessory file and profile read again; `level.dat`'s difficulty, time and weather read again.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/tomes-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-tomes-r0b.ps1` **21 `PRESENT`, 0 `ABSENT`; then 4 `ABSENT`, 0 `PRESENT`;
  then 2 `PRESENT`** (29 lines, the two separators included). Read offline before commit: see *R0b, RUN BEFORE COMMIT*.
- **The snapshot's lines:** `SELFTEST RUN CAPTURED … accessories=[…] builds=[…] souls=<s> time=<t> weather=<w>` and
  `SELFTEST RUN RESTORED …`; the `accessories=`, `builds=`, `souls=`, `time=` and `weather=` fields EQUAL between the two
  lines, no `NOT-RESTORED`. An enchantable accessory prints with EVERY declared enchant's stored level; **a tome he carries
  in a slot prints as `healing_tome(radiant_pulse=<n>,pulsar=<m>,overflow=<k>,refund=<j>)` or
  `blink_tome(blink=<n>,mirage=<m>,blink_range=<k>)`** (READ: `SelfTestSnapshot.accessoryName`, through
  `AccessoryItems.honoured`: an old tome reads at its mint, `…=1,…=0`).
- **R0c, RECOUNTED** (`ls content/<d>/*.yml | wc -l`, 2026-12-01: the stack adds SEVEN content files, `radiant_pulse`,
  `pulsar`, `overflow`, `refund` (#379), `blink`, `mirage`, `blink_range` (#380), all in `content/enchants/`):
  `Loaded 13 abilities, 58 visuals, 5 statuses, 7 elements, 39 enchants, …, 10 accessories, 7 mobs, …` (**`39 enchants`,
  was 32**; every other count as GATE-accessory-stack's boot read them) and `Mint-on-craft: 42 indexed, 42 claiming, of 63
  gear definitions`, UNCHANGED (no gear definition is added). **0** `WARN]: [Rpg]` (control: `INFO]: [Rpg] Loaded` 1 or
  more); none of `Refusing`, `Skipping`, `SEVERE`, `Exception`. **A line naming `declares behaviour:` is an R0 failure**
  (#380's `AccessoryLoader.refuseBehaviour`: no shipped accessory declares one). On a dev server **no** `Dev-only
  accessories not loaded` line.
- **R0d:** exactly one **`[Rpg] Selftest: dev server, 668 scenarios across 72 gates [melee-cell, …, accessory-stack,
  tomes]`**. Recount: 72 files, 740 keys (`cat GATE-*.yml | tr -d '\r' | grep -cE '^[A-Za-z0-9_-]+:'`), 72 setups, so 668.
  Control: accessory-stack's 723 + this gate's 17 (its setup, TH1 to TH8 with TH6a, TH6b and TH6c, TB1 to TB6) = 740.
  Controls: `652 scenarios` ABSENT, `71 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK (`booting.md` step 5a, W3's VERBATIM form):** with **0 players online**, after `Done` and BEFORE
  "R0 passed", every line of the console column below is appended to the console file, in order, between `say
  PARSECHECK BEGIN` and `say PARSECHECK END`. **PREDICTED:** `[Server] PARSECHECK BEGIN` and `END` both in the log; **the
  control row alone produces a parse error** (`Expected double` at the `~`, with `<--[HERE]`); no other line between BEGIN
  and END carries a parse error's tells (`Unknown or incomplete command`, `Incorrect argument`, `Expected`, `Invalid`,
  `<--[HERE]`). **Any parse error but the control's is an R0 failure: STOP, and Ben does not log in.** The wrapped vanilla
  rows print nothing (a `summon`'s NBT and a `damage`'s selectors are parsed under the guard, nothing executes); the player
  rows reply as a refusal of the console, a pass when it is no parse error. **A parse proves a command can be read, never
  that it does what its row intends.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (67), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-tomes.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //; s/^\"(.*)\"$/\1/;
s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 67 (51 vanilla, 16 of ours: 13 `/rpg`, `build`, `enchanting` and `gear`;
`TomesGateCommandTest` asserts the 67, and generated this table's rows from the same list). **New to this stack:** every
`summon zombie …` with this gate's tags (the wolf-hitters' `attack_damage` 10, the triggers' 0 and `movement_speed` 0), the
five `damage @e[type=minecraft:wolf,…] … by @e[tag=…]` forms, TH7's two `damage` forms, `tp @s ~20 ~ ~`, `rpg refresh`,
`rpg mana set 0`, `tp @s ~10 ~ ~ -90 0` (the move to G: GATE-smolder-3 parsed `tp @s ~ ~ ~ -90 0`, not this form) and `xp set @s 16|25|40 levels` (the last as GATE-accessory-stack's).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `build` | `build`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 2 | `damage @e[tag=tc7,distance=..8,limit=1] 2 minecraft:generic` | `execute if entity @s run damage @e[tag=tc7,distance=..8,limit=1] 2 minecraft:generic` |
| 3 | `damage @e[tag=tz7,distance=..8,limit=1] 4 minecraft:generic` | `execute if entity @s run damage @e[tag=tz7,distance=..8,limit=1] 4 minecraft:generic` |
| 4 | `damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw,limit=1]` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw,limit=1]` |
| 5 | `damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw5,limit=1]` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw5,limit=1]` |
| 6 | `damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw6,limit=1]` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw6,limit=1]` |
| 7 | `damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw7,limit=1]` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw7,limit=1]` |
| 8 | `damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw8,limit=1]` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw8,limit=1]` |
| 9 | `enchanting` | `enchanting`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 10 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 11 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 12 | `gear` | `gear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 13 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 14 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 15 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 16 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 17 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 18 | `kill @e[tag=tb2,distance=..48]` | `execute if entity @s run kill @e[tag=tb2,distance=..48]` |
| 19 | `kill @e[tag=tb3,distance=..48]` | `execute if entity @s run kill @e[tag=tb3,distance=..48]` |
| 20 | `kill @e[tag=tb4,distance=..48]` | `execute if entity @s run kill @e[tag=tb4,distance=..48]` |
| 21 | `kill @e[tag=tb5,distance=..48]` | `execute if entity @s run kill @e[tag=tb5,distance=..48]` |
| 22 | `kill @e[tag=tb6,distance=..48]` | `execute if entity @s run kill @e[tag=tb6,distance=..48]` |
| 23 | `kill @e[tag=tc7,distance=..16]` | `execute if entity @s run kill @e[tag=tc7,distance=..16]` |
| 24 | `kill @e[tag=tw,distance=..16]` | `execute if entity @s run kill @e[tag=tw,distance=..16]` |
| 25 | `kill @e[tag=tw5,distance=..16]` | `execute if entity @s run kill @e[tag=tw5,distance=..16]` |
| 26 | `kill @e[tag=tw6,distance=..16]` | `execute if entity @s run kill @e[tag=tw6,distance=..16]` |
| 27 | `kill @e[tag=tw7,distance=..16]` | `execute if entity @s run kill @e[tag=tw7,distance=..16]` |
| 28 | `kill @e[tag=tw8,distance=..16]` | `execute if entity @s run kill @e[tag=tw8,distance=..16]` |
| 29 | `kill @e[tag=tz7,distance=..16]` | `execute if entity @s run kill @e[tag=tz7,distance=..16]` |
| 30 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 31 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 32 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 33 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 34 | `rpg damage 15` | `rpg damage 15`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 35 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 36 | `rpg give blink_tome` | `rpg give blink_tome`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 37 | `rpg give bone_whistle` | `rpg give bone_whistle`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 38 | `rpg give healing_tome` | `rpg give healing_tome`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 39 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 40 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 41 | `rpg mana set 0` | `rpg mana set 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 42 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 43 | `rpg playerxp set @s 10 levels` | `rpg playerxp set @s 10 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 44 | `rpg playerxp set @s 5 levels` | `rpg playerxp set @s 5 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 45 | `rpg playerxp set @s 9 levels` | `rpg playerxp set @s 9 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 46 | `rpg refresh` | `rpg refresh`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 47 | `summon cow ~0 ~ ~3 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["tc7","selftest"]}` | `execute if entity @s run summon cow ~0 ~ ~3 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["tc7","selftest"]}` |
| 48 | `summon zombie ~23 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb6","selftest"]}` | `execute if entity @s run summon zombie ~23 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb6","selftest"]}` |
| 49 | `summon zombie ~23 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb2","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~23 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb2","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 50 | `summon zombie ~23 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb3","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~23 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb3","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 51 | `summon zombie ~23 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb4","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~23 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb4","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 52 | `summon zombie ~23 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb5","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` | `execute if entity @s run summon zombie ~23 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb5","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}]}` |
| 53 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tz7","selftest"]}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tz7","selftest"]}` |
| 54 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` |
| 55 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw5","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw5","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` |
| 56 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw6","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw6","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` |
| 57 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw7","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw7","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` |
| 58 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw8","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw8","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` |
| 59 | `time set 18000` | `execute if entity @s run time set 18000` |
| 60 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 61 | `tp @s ~10 ~ ~ -90 0` | `execute if entity @s run tp @s ~10 ~ ~ -90 0` |
| 62 | `tp @s ~20 ~ ~` | `execute if entity @s run tp @s ~20 ~ ~` |
| 63 | `xp query @s levels` | `execute if entity @s run xp query @s levels` |
| 64 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
| 65 | `xp set @s 16 levels` | `execute if entity @s run xp set @s 16 levels` |
| 66 | `xp set @s 25 levels` | `execute if entity @s run xp set @s 25 levels` |
| 67 | `xp set @s 40 levels` | `execute if entity @s run xp set @s 40 levels` |
<!-- PARSE-TABLE-END -->

## THE CLOCK

The server tick; a `wait: N` resumes exactly N ticks later; steps with no wait between them run in one tick. **E** is the
tick of an `accessory: equip 0` step (`STAGE accessory equip slot=0 … tick=E`). **The reconcile pass runs every 5 ticks**
(READ: `PlayerHealthSystem.RECONCILE_PERIOD_TICKS = 5`), so **the pulse's anchor T0 ∈ [E, E + 5]**, printed by the clock
itself (`PULSE start … tick=T0`), and **its steps are T0 + I·k** (I the interval; T5: a step fires whether or not anyone is
hurt, and pulses only if someone is). **The Blink's check runs on the same 5-tick pass**; **M** is the tick of a
`mob_target` step. A trigger zombie WITH its AI may choose him by itself before M (it stands 3 blocks away at night), so a
blink lands in **[E, M + 5]**; every Blink prediction below holds across that whole window (the waits were set for it). A
charge comes back **1200 ticks after it was spent** (READ: `BlinkTomes.recharge` passes reduction 0.0 as ACCESSORY, so
nothing shortens it), logged at the first check that sees it, at most 5 ticks later, **stamped with the tick it came
back**. A `REPLY` belongs to the earliest unanswered command whose text it answers (P-R1).

## THE LINES (trace is on: the setup turns it on)

- **`HELD <id> <MATERIAL> x<n> name=<styled> lore=[<styled>; …]`** (`dump: held`): predicted styled, in order.
- **`SCREEN <Menu> …`, then `SLOT <raw> <MATERIAL> name=… lore=[…]`** (`dump: menu`). The Equipment screen's accessory
  slots are raw **10, 19, 28, 37** (READ: `EquipmentMenuLayout.ACCESSORY_SLOTS`); slot 0 is raw 10. The table's columns'
  first cells are raw 10, 12, 14, 16.
- **`STAGE old_form id=<id> enchant_state=<none|present> lore=[…]`** (NEW): the hand's tome made old-form, as every tome
  minted before 2026-12-01 is (no enchant state, no rolled mark, its lore one line).
- **`ACCSTORE slot=<s> empty`** or **`ACCSTORE slot=<s> bytes=<n> crc=<8 hex>`** (`probe_accessories`, NEW): his stored slot
  text measured, never decoded, never written.
- **`STAGE accessory equip slot=0 id=<id> tick=E stored=<name>`**: `stored=` names EVERY declared enchant, a locked one at 0.
- **`PULSE start player=<him> accessory=healing_tome slot=0 interval=<I> tick=T0`**, **`PULSE fire player=<him> interval=<I>
  ally=<a> self=<s> healed=<n> tick=<t>`**, **`PULSE heal target=<name> kind=<self|player|summon> amount=<x> before=<b>
  after=<b + x> tick=<t>`**, **`PULSE stop player=<him> reason=<inactive|ended|interval> tick=<t>`**, **`PULSE look …`**.
- **`BLINK START wearer=<him> accessory=blink_tome slot=0 …`**, **`BLINK wearer=<him> tick=<t> trigger=<uuid> dist=<d>
  from=<x y z> to=<x y z> safe=<n> forgot=<n> charges=<after>/<max> range=<blocks> invisibility=<ticks>`**, **`BLINK
  recharge player=<him> charges=<n>/<max> tick=<t>`**, **`BLINK END wearer=<him> tick=<t> reason=<expired|cast|melee|…>`**,
  `BLINK NONE-SAFE …`, `BLINK REFUSED-TARGET …`, **`COOLDOWN start … accessory:blink …`** when a recharge starts.
- **`INVIS present=<b> ticks=<remaining> amp=<a> particles=<b> blinked=<b>`** (`probe_invisibility`).
- **`TARGET tag=<t> <uuid> type=zombie target=<self|none|…> dead=<b>`** (`probe_target`).
- **`SUMMONPROBE weapon=bone_whistle body=<u> alive=<b> health=<cur>/<max> …`** (`probe_summon`).
- **`REGEN rate=<r> saturation=<s> customHP=<cur>/<max>`** (`probe_regen`): his health as the store holds it.
- **`HURT before=<x> after=<a> defense=<Dp> …`**: what a hit did to him (`.claude/rules/verification.md`: the HURT line, never
  a later health figure).
- **The table's chat replies** (REPLY), READ `EnchantMenu.feedbackFor`: `Unlocked <E> I and made it active for <c> XP.
  (<effect>)` and `<E> is now <N> for <c> XP. (<effect>)`; `<effect>` is `EnchantEffectLine.of` at the new level.

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST tomes <row> START` and its `DONE`. **Every row stages itself**: his RPG level,
`clear_inventory`, `clear_state` (it drops his Blink charges: READ, `SelfTestDrivers`, `attacked(… CLEARED)`),
`accessory: clear`, `class: mage`, `saturation: 0` and, where his health matters, `rpg heal 1000000` and a wait of 40.
**Night (18000), difficulty normal, no natural spawns** (the setup), so no zombie burns (`.claude/rules/verification.md`,
A ROW THAT READS A MOB'S HEALTH IN DAYLIGHT). His armour slots were emptied by the setup.

**THE TOOLTIPS (EXECUTED):**
- **H(1,0,0,0), the Healing Tome at mint** (`HealingTomeEnchantsGateArithmeticTest.he1_theHeldLine_atMint`): name
  `"Healing Tome" [blue]`; lore `"Radiant Pulse I" [gray]`, `"" []`, `"Heals allies within 8 blocks for 10 every 12s"
  [gold]`, `"Mage class accessory" [gray]`, `"" []`, `"Rare Accessory" [blue]`.
- **H(3,3,3,3)** (`TomesGateArithmeticTest.th5_theHeldLine_allIII`): `"Radiant Pulse III" [gray]`, `"Pulsar III" [gray]`,
  `"Overflow III" [gray]`, `"Refund III" [gray]`, `"" []`, `"Heals allies within 8 blocks for 45 every 9s" [gold]`, `"and
  heals you for 60" [gold]`, `"-3s Radiant Pulse cooldown" [gold]`, `"+15 Radiant Pulse healing" [gold]`, `"+15 Radiant
  Pulse self-heal" [gold]`, `"Mage class accessory" [gray]`, `"" []`, `"Rare Accessory" [blue]`.
- **B(1,0,0), the Blink Tome at mint** (`TomesGateArithmeticTest.tb1_theHeldLine_atMint`): name `"Blink Tome" [blue]`; lore
  `"Blink I" [gray]`, `"" []`, `"When a hostile mob targeting you comes within 5 blocks," [gold]`, `"you teleport up to 16
  blocks to safety and turn invisible for 6s." [gold]`, `"Casting or attacking ends the invisibility." [gold]`, `"1 charge,
  back 60s after use" [gold]`, `"Mage class accessory" [gray]`, `"" []`, `"Rare Accessory" [blue]`.
- **B(1,3,3)** (`tb4_theHeldLine_blinkI_mirageIII_displacementIII`): `"Blink I"`, `"Mirage III"`, `"Displacement III"` [gray],
  `"" []`, the first sentence [gold], **`"you teleport up to 28 blocks to safety and turn invisible for 12s."`** [gold], `"Casting
  or attacking ends the invisibility."`, `"1 charge, back 60s after use"`, `"+6s Blink invisibility"`, `"+12 blocks Blink
  range"` [gold], `"Mage class accessory" [gray]`, `"" []`, `"Rare Accessory" [blue]`.
- **OLD** = `["(old form)" []]` (what `old_form` writes).

**THE TABLE'S REPLIES (EXECUTED, `theTablesReplies_effectText`, through `feedbackFor`'s own `EnchantEffectLine.of`), at
bookshelf power 0, each wallet staged at 0 points (EXECUTED in GATE-accessory-stack: 16 levels = 352, 25 = 910, 40 = 2920),
so `xp query` reads 0 after each:** the effect at each level is

| enchant | I | II | III |
|---|---|---|---|
| Radiant Pulse | Heals allies within 8 blocks for 10 every 12s | … for 20 every 12s | … for 30 every 12s |
| Pulsar | -1s Radiant Pulse cooldown | -2s … | -3s … |
| Overflow | +5 Radiant Pulse healing | +10 … | +15 … |
| Refund | +5 Radiant Pulse self-heal | +10 … | +15 … |
| Blink | 1 charge, back 60s after use | 2 charges, each back 60s after use | 3 charges, each back 60s after use |
| Mirage | +2s Blink invisibility | +4s … | +6s … |
| Displacement | +4 blocks Blink range | +8 … | +12 … |

### TH1 — THE HEALING TOME WHOLE AT MINT, TWICE; AN OLD-FORM TOME CARRIED AND REFRESHED; AN OLD-FORM TOME EQUIPPED (T6, T8, F1)

1. Two `HELD healing_tome BOOK x1`, each **name and lore H(1,0,0,0)**, **identical**. Ben half: what renders (NOT asked; NOT
   READ by this gate).
2. **F1a, carried, its trigger `/rpg refresh` (the join's own call: READ, `RpgListeners` and `/rpg refresh` both call
   `GearRefresher.refresh`):** `STAGE old_form id=healing_tome enchant_state=none lore=["(old form)" []]`; `HELD … lore=OLD`;
   then the reply `Refreshed <n> item(s) from current content.` (n INFERRED 1); **`HELD … lore` H(1,0,0,0)**.
3. **F1b, equipped, its trigger the /gear screen's read (`AccessoryItems.fromStore`):** a second `STAGE old_form …
   enchant_state=none`; `STAGE accessory equip slot=0 id=healing_tome tick=E stored=healing_tome(radiant_pulse=1,pulsar=0,
   overflow=0,refund=0)` (READ: through `honoured`); **`PULSE start … interval=240 tick=T0`, T0 ∈ [E, E + 5]** (the old tome
   pulses as Radiant Pulse I: READ, `Accessories.decode` reads a missing state as minted).
4. **F1c, "the store's bytes are unchanged by merely looking":** `ACCSTORE slot=0 bytes=<n> crc=<c>` before `/gear`;
   `SCREEN EquipmentMenu …` with **`SLOT 10 BOOK name="Healing Tome" [blue] lore=` H(1,0,0,0)** (the re-mint, not OLD); then
   **`ACCSTORE slot=0 bytes=<n> crc=<c>`, the SAME n and c**; slots 1 to 3 `empty` both times.
5. Shift-clicked out (`DRIVE shift-click … top slot=10 healing_tome`): `ACCESSORY menu unequip player=<him> slot=0
   item=healing_tome tick=<t>`; `PULSE stop … reason=inactive`; **`HELD healing_tome … lore` H(1,0,0,0)** (the unequip goes
   through `fromStore`).

### TH2 — NOBODY HURT (T5)

Level 1, `REGEN … customHP=100.000/100.000`, equipped, nobody else near. **Exactly one `PULSE start … interval=240`; NO
`PULSE fire` and NO `PULSE heal`** over E .. E + 500 (two steps, T0 + 240 and T0 + 480 ≤ E + 485). `REGEN …
customHP=100.000/100.000`.

### TH3 — LEVEL I, HIS SUMMON HURT (T3, T4)

1. The whistle: `SUMMONPROBE weapon=bone_whistle … alive=true health=100.000/100.000`.
2. The hit (THE WOLF): reply `Target is invulnerable to the given damage type`; **`SUMMONPROBE … health=50.000/100.000`**.
3. Equipped at E: `PULSE start … interval=240 tick=T0`. At **T0 + 240** (≤ E + 245, read at E + 250): **`PULSE fire
   player=<him> interval=240 ally=10 self=10 healed=1 tick=T0+240`**; **`PULSE heal target=<his wolf> kind=summon
   amount=10.000 before=b after=b+10.000`**, b ≥ 50.000 (EXECUTED at b = 50: `50.000->60.000`). **No `kind=self` line** (he
   is full); `REGEN … customHP=100.000/100.000`. The last `SUMMONPROBE … health=` equals that line's `after`.

### TH4 — HE IS HURT, THE GATE'S ONE WOUND (T3, T5)

1. Equipped at E: `PULSE start … tick=T0`. At E + 10 (T0 ≤ E + 5, so after the clock starts): `rpg damage 15`: **`HURT
   before=15.000 after=15.000`**; `REGEN … customHP=85.000/100.000`.
2. At **T0 + 240**: **`PULSE fire … ally=10 self=10 healed=1`**; **`PULSE heal target=<him> kind=self amount=10.000 before=b
   after=b+10.000`**, b from 85.000 to 87.400 (at most 12 payments of 0.2 at saturation 0, #379's figure). `REGEN …
   customHP=<b + 10 + any payments since>`.

### TH5 — AT THE TABLE, FOUR COLUMNS; THEN ALL AT III, WORN; THE ONE ASK (T7, T3, T4, T8)

1. Level 10 (the table's level, `LEVEL_GATED_MENU`). Into the table: `SCREEN EnchantMenu …`; `SLOT 4 BOOK name="Healing
   Tome"`, lore H(1,0,0,0); **four columns: SLOT 10 `"Radiant Pulse I"`, active, `"Click to raise its level -- 910 XP."`;
   SLOT 12 `"Pulsar"`, 14 `"Overflow"`, 16 `"Refund"`, each `"Locked. Click to unlock at I -- 352 XP."`**.
2. The eleven clicks, in order: `Radiant Pulse is now II for 910 XP. (Heals allies within 8 blocks for 20 every 12s)`;
   `Radiant Pulse is now III for 2920 XP. (… for 30 every 12s)`; then for Pulsar, Overflow and Refund each: `Unlocked <E> I
   and made it active for 352 XP. (<I>)`, `<E> is now II for 910 XP. (<II>)`, `<E> is now III for 2920 XP. (<III>)` (the
   effects from the table above). **Total 16376 XP** (EXECUTED in #379). The second `dump: menu`: SLOT 10, 12, 14, 16 at
   `III`, no price line. `xp query` **0**.
3. Closed: **`HELD healing_tome … lore` H(3,3,3,3)**.
4. Level 1, healed, then level 9: **`REGEN … customHP=100.000/140.000`** (a max raise, no wound). The wolf whistled and hit:
   **`SUMMONPROBE … health=50.000/100.000`**.
5. Equipped at E: **`PULSE start … interval=180 tick=T0`**. At **T0 + 180**: **`PULSE fire … interval=180 ally=45 self=60
   healed=2`**; **`PULSE heal target=<him> kind=self amount=<140 − b> before=b after=140.000`**, b from 100.000 to 102.400
   (missing 37.6 to 40, under 60, so he is filled; EXECUTED at both ends); **`PULSE heal target=<his wolf> kind=summon
   amount=45.000 before=w after=w+45.000`** (EXECUTED at w = 50: `50.000->95.000`). At **T0 + 360** (≤ E + 365, read at
   E + 370): a second `PULSE fire … interval=180`, **180 after the first**, healing the wolf by `min(45, 100 − its before)`
   (EXECUTED at 95: `5.000`, `95.000->100.000`) and him only if he is below 140.
6. **THE ONE ASK: "Did you see the pulse heal you and your wolf?"** (3600 ticks). Ben's answer is the row's Ben half.

### TH6a — PULSAR I ALONE MOVES ONLY THE INTERVAL (T3)

`Unlocked Pulsar I and made it active for 352 XP. (-1s Radiant Pulse cooldown)`. Wolf at 50. **`PULSE start …
interval=220`; two `PULSE fire … interval=220 ally=10 self=10`, 220 apart** (T0 + 220 and T0 + 440 ≤ E + 445, read at
E + 450), each **`PULSE heal … kind=summon amount=10.000`** (EXECUTED: `50.000->60.000`, `60.000->70.000` with no regen).

### TH6b — OVERFLOW I ALONE MOVES BOTH HEALS (T3)

`Unlocked Overflow I … (+5 Radiant Pulse healing)`. **`PULSE start … interval=240`; at T0 + 240 `PULSE fire … interval=240
ally=15 self=15 healed=1`; `PULSE heal … kind=summon amount=15.000`** (EXECUTED: `50.000->65.000`).

### TH6c — REFUND I ALONE MOVES ONLY HIS (T3)

`Unlocked Refund I … (+5 Radiant Pulse self-heal)`. Level 5: max 120, he at 100 (no wound). **`PULSE start …
interval=240`; at T0 + 240 `PULSE fire … interval=240 ally=10 self=15 healed=2`; `PULSE heal target=<him> kind=self
amount=15.000 before=b after=b+15.000`**, b from 100.000 to 102.600 (missing 17.4 to 20, over 15; EXECUTED at both ends);
**`PULSE heal … kind=summon amount=10.000`**.

### TH7 — A FROZEN ZOMBIE AND A COW, HURT, IN RANGE: NEVER HEALED (T4)

Night. The two `damage` replies; the control pair: **each mob's two `PROBE` health readings, 20 ticks apart, before the
tome, EQUAL**. Equipped: one `PULSE start`, **no `PULSE fire`** over 500 ticks (he is full; no summon); **each mob's custom
health after equals its control reading**. If a control pair differs, the row is VOID, not a pass.

### TH8 — TAKEN OFF BEFORE ITS FIRST STEP (T5)

Level 5 (100 of 120, no wound). Equipped at E: `PULSE start … tick=T0`. Cleared at E + 100 (< T0 + 240): **`PULSE stop
player=<him> reason=inactive tick=<t>`, t within 5 ticks of the clear**; **no `PULSE fire`** after it, over 300 ticks,
though he is hurt (`REGEN … customHP` below 120).

### TB1 — THE BLINK TOME WHOLE AT MINT, TWICE; AN OLD-FORM TOME CARRIED AND REFRESHED; AN OLD-FORM TOME EQUIPPED (B7, B8, F1)

As TH1, with B(1,0,0) and `blink_tome`: two identical mints; `STAGE old_form id=blink_tome enchant_state=none lore=OLD`,
refreshed to B(1,0,0); the equip's `stored=blink_tome(blink=1,mirage=0,blink_range=0)` and **`BLINK START wearer=<him>
accessory=blink_tome slot=0 …`**; **`ACCSTORE slot=0` the same bytes and crc before and after the look**; `SLOT 10 BOOK
name="Blink Tome" [blue]` lore B(1,0,0); shift-clicked out, `HELD blink_tome … lore` B(1,0,0). **No `BLINK wearer=` line**
(no mob).

### TB2 — LEVEL I: ONE BLINK, THEN NONE INSIDE 1200 TICKS, THEN ONE AFTER THE RECHARGE (B2, B3, B6)

1. Him at (20, 0), the trigger (AI, unarmed, still) at (23, 0). Equipped at E: `BLINK START …`. **ONE `BLINK wearer=<him>
   tick=B trigger=<its uuid> dist=3.000 from=<stand + (20.5, 1, 0.5)> to=<a pad floor cell> safe=662 forgot=1
   charges=0/1 range=16 invisibility=120`**, B ∈ [E, M + 5]; `COOLDOWN start … accessory:blink …`; `BLINK feedback …`.
   `to=`: y the stand's feet y, x in stand −2 .. 45 (+0.5), z in −13 .. 13 (+0.5), more than 5 from the trigger.
2. At M + 8: **`INVIS present=true ticks=<120 − (M + 8 − B)> blinked=true`**; **`TARGET tag=tb2 … target=none`** (it forgot
   him: B6 unchanged).
3. At M + 138: **`BLINK END … reason=expired`** before it, at B + 120; `INVIS present=false ticks=0 blinked=false`.
4. Back at (20, 0), targeted again (`mob_target`): at M + 162 **`TARGET tag=tb2 … target=self`** and **NO second `BLINK
   wearer=` line** (no charge, B ∈ the window, M + 162 < B + 1200).
5. **`BLINK recharge player=<him> charges=1/1 tick=B+1200`**, then, at the same check or the next, **a second `BLINK
   wearer=… charges=0/1 range=16 invisibility=120`** (the zombie still targets him at 3 blocks); at M + 1222 **`INVIS
   present=true … blinked=true`** (B + 1200 ≤ M + 1205; the blink by M + 1215).

### TB3 — LEVEL III: THREE BLINKS, A FOURTH REFUSED, THEN ONE CHARGE BACK, NOT THREE (B2)

1. The table (level 10): SLOT 10 `"Blink I"`, `"Click to raise its level -- 910 XP."`; `Blink is now II for 910 XP. (2 charges,
   each back 60s after use)`; `Blink is now III for 2920 XP. (3 charges, each back 60s after use)`; SLOT 10 `"Blink III"`.
2. Worn: **three `BLINK wearer=` lines, `charges=2/3`, `1/3`, `0/3`, each `range=16 invisibility=120 safe=662`**, about 134
   ticks apart (each after the last one's `BLINK END … reason=expired`); **one `COOLDOWN start … accessory:blink`**, at the
   first (a blink that leaves a recharge running starts none: #380's CC's call 3).
3. The fourth trigger (M4 = M1 + 402): at M4 + 20 **`TARGET tag=tb3 … target=self`** and **no fourth `BLINK wearer=` line**.
4. **ONE `BLINK recharge player=<him> charges=1/3 tick=B1+1200`** (B1 the first blink), then **a `BLINK wearer=…
   charges=0/3`**; at M1 + 1222 `INVIS present=true … blinked=true`. **No `charges=2/3` or `3/3` recharge line in the row**
   (the next charge would come back at B1 + 2400, after the row).

### TB4 — MIRAGE III AND DISPLACEMENT III: 240 TICKS, RANGE 28 (B3)

1. The six clicks: `Unlocked Mirage I … (+2s Blink invisibility)`, `Mirage is now II … (+4s …)`, `… III … (+6s …)`; the same
   for Displacement (`+4`, `+8`, `+12 blocks Blink range`). Closed: **`HELD blink_tome … lore` B(1,3,3)**.
2. Worn: **`BLINK wearer=… safe=1213 … charges=0/1 range=28 invisibility=240`**, its `to=` on the pad's interior floor
   (THE LANDING), possibly up to 28 blocks from (20, 0).
3. At M + 8 **`INVIS present=true ticks=<240 − (M + 8 − B)> blinked=true`**; at M + 248 (≥ B + 243) **`BLINK END …
   reason=expired`** before it and `INVIS present=false`.

### TB5 — WHILE BLINKED: A REFUSED CAST DOES NOT END IT; THE WHISTLE DOES NOT; AN ACCEPTED CAST ENDS IT IN ITS TICK (B4)

**Restated in full for the seat's D1 (2026-12-01): the accepted press is made at G, not where the blink landed him.**

**The steps** (the scenario, in order; **E** the equip's tick, **M** the `mob_target`'s, M = E + 10):

| # | step | tick | where he is |
|---|---|---|---|
| 1 | staging (level 1, inventory, state, slots, class mage, saturation 0) | — | F |
| 2 | `build`; click Class, Mage, Element, Fire, `Q: `, Smolder (3 ticks apart); `close`; `expect_cell: "mage fire"` | — | F |
| 3 | `rpg heal 1000000`, wait 40; the trigger zombie at `~23 ~ ~0`; `tp @s ~20 ~ ~` | — | (20, 0) |
| 4 | `rpg give bone_whistle`, held, `rpg gearscore set 100`; `stone`; `rpg give blink_tome`, held, `accessory: equip 0` | E | (20, 0) |
| 5 | wait 10, `mob_target: tb5`, wait 8, `probe_invisibility` | M, M + 8 | the landing |
| 6 | hold the stone, `rpg mana set 0`, `tp @s ~ ~ ~ -90 0`, wait 1, `drop: selected` (**the refused press**), wait 2, `probe_invisibility` | M + 9, M + 11 | the landing |
| 7 | hold the whistle, `rpg mana refill`, `tp @s ~ ~ ~ -90 0`, wait 1, `use` (**the whistle**), wait 2, `probe_invisibility` | M + 12, M + 14 | the landing |
| 8 | hold the stone, `rpg mana refill`, **`return`**, wait 2 | M + 16 | F |
| 9 | **`tp @s ~10 ~ ~ -90 0`**, wait 1, **`probe_invisibility`** | M + 17 | **G** |
| 10 | **`drop: selected` (the accepted press)**, wait 2, `probe_invisibility` | C = M + 17, M + 19 | G |
| 11 | **wait 110** (covers the last front: C + 105 = M + 122 ≤ M + 129) | M + 129 | G |
| 12 | `accessory: clear`, wait 6, `clear_state`, `kill @e[tag=tb5,distance=..48]` | M + 129 .. | G |

**The predictions:**
1. The cell: the Build screen's lines as GATE-smolder-3 SM8 read them; **`expect_cell` passes** (a row whose cell did not
   take is SKIPPED, not read).
2. Blinked: **`BLINK wearer=<him> … dist=3.000 … safe=662 forgot=1 charges=0/1 range=16 invisibility=120`**, B ∈ [E, M + 5];
   at M + 8 **`INVIS present=true … blinked=true`**. His invisibility ends no earlier than B + 120 ≥ M + 110, after every read
   below (THE CLOCK).
3. **The REFUSED press** (mana 0; Smolder costs 80): Smolder's refusal for mana, **no `MANA` spend and no `COOLDOWN start`**
   (a refusal starts no cooldown); **no `BLINK END`**; at M + 11 **`INVIS present=true … blinked=true`**. No area reach.
4. **The whistle** (accepted, a summon: `CastSpec.endsBlink()` false): the wolf's `SUMMON` line; **no `BLINK END`**; at
   M + 14 **`INVIS present=true … blinked=true`**. No area reach.
5. **The move:** `DRIVE return <F's x y z>`; the teleport's reply `Teleported <him> to <F.x + 10> <F.y> <F.z>` (its
   decimals as the reply prints them); at M + 17, **after the move and before the press, `INVIS present=true …
   blinked=true` and no `BLINK END`**: a command teleport, and the run's return, are not casts.
6. **The ACCEPTED press at G:** Smolder's **`MANA` spend of 80** and **`COOLDOWN start`** at the cast tick C, and **`BLINK
   END wearer=<him> tick=C reason=cast`** (READ: `AbilityService` calls `CastAccepted` in `resolve`, in the cast's own
   tick). At M + 19 **`INVIS present=false … blinked=false`**. So the invisibility ended at the CAST, not at the move.
7. **Smolder's four pulses**, at C, C + 30, C + 60, C + 90, each from his position, **G**, its front out to 12 over 15
   ticks: **reach x −2 .. 22, z −12 .. 12** (THE AREA REACHES). **No hit line**: the trigger zombie at (23, 0) is 13 from G,
   outside 12 (executed); his wolf is never struck (READ: `harms(PLAYER, SUMMON)` is false). The last front ends at
   C + 105; the row's clean comes at M + 129.

### TB6 — A HOSTILE NOT TARGETING HIM BLINKS NOTHING; TARGETING HIM, IT DOES (B6, UNCHANGED)

The zombie is NoAI here (CC'S CALL 4): it holds no target of its own. Equipped: over 40 ticks **no `BLINK wearer=`**;
`TARGET tag=tb6 … target=none`; `INVIS present=false`. Then `mob_target`: **`BLINK wearer=… charges=0/1 range=16
safe=662 forgot=1`**; at M + 8 `TARGET … target=none` (forgot), `INVIS present=true … blinked=true`.

## WHAT ONLY THE BOOT CAN SHOW

- That the pulse's light reaches what he sees (the ONE ask).
- That a real AI zombie's choice of him triggers the blink, and that the landing is on the floor the search chose.
- That the void preflight reads the real world around the pad as empty.
- That the store's bytes do not move when the /gear screen draws an old tome.

## OWED (a boot cannot stage these here; unit-held, listed, not skipped)

- **Another player's heal, and another player's summon** (#379): no second player on a boot.
- **A relog refilling his charges** (OPEN FOR BEN): a boot cannot relog him inside a run; unit-held (`BlinkTomesWiringTest`).
- **A death, a quit, and a class change with a blink running** (#380): unit-held.
- **Raising Pulsar while worn takes effect after the pulse already due** (T5's CC'S CALL): unit-held (`TomePulsesWiringTest`).
- **A boss as a trigger** (*"Bosses are NOT exempt"*): no boss on the pad; unit-held.
- **The melee path ending a blink** (`reason=melee`, the melee rule, its own): unchanged by this stack; GATE-blink-tome's rows.

## THE STACK'S EARLIER GATES: WHAT THIS STACK MOVES THAT THEY READ (the stacked-gate rule)

- **`GATE-healing-tome` and `GATE-blink-tome` (frozen):** every row that reads the tomes' behaviour reads lines this stack
  replaced (`TOMEPULSE …` became `PULSE …`; the Blink's cooldown became charges, its `BLINK` line gained `charges= range=
  invisibility=`), and every tooltip row reads lore this stack replaced (H(1,0,0,0) and B(1,0,0) above). **This gate's TH and
  TB rows supersede them.** Nothing in either is edited.
- **`GATE-accessory-stack` (frozen), MM5 (2):** it predicted the Healing Tome's `HELD` lore *"byte-identical to
  `golden-lore.txt` at this branch (no enchant, no "Dev item")"*. At this head the tome carries Radiant Pulse I: a re-run
  reads **H(1,0,0,0)**, which `golden-lore.txt` at this head carries (#379 regenerated it). The *"no enchant"* half is false
  here. Its R0c reads **39 enchants** at this head, not 32.
- **`GATE-held-target` and `GATE-mana-battery` (frozen):** any row of theirs that wears a tome reads the lines above in place
  of the old ones. Nothing in either is edited.

## READS (READ / INFERRED / UNVERIFIED)

- **READ:** the stand at block + 0.5, feet at the floor + 1 (`SelfTestPad.standLocation`); `return` goes to the run's stage
  point (`SelfTestDrivers.returnToStart`).
- **READ:** `PlayerHealthSystem.RECONCILE_PERIOD_TICKS = 5`, so T0 ∈ [E, E + 5].
- **READ:** `BlinkTomes.recharge` passes reduction 0.0 as ACCESSORY; 1200 is exact.
- **READ:** `clear_state` drops his charges (`attacked(… CLEARED)`).
- **READ:** `/rpg refresh` and the join call the same `GearRefresher.refresh`.
- **READ:** `Accessories.decode` and `SelfTestSnapshot.accessoryName` both read through `AccessoryItems.honoured`: a missing
  state reads as minted, so an old tome pulses and blinks at I.
- **READ:** the Equipment screen's render and its unequip both go through `AccessoryItems.fromStore`; a shift-click unequips
  to the inventory.
- **READ:** `EnchantMenu.feedbackFor`'s reply text.
- **READ:** `CastExecutor.ringPass` skips the caster; Smolder costs 80 mana, cooldown 6000.
- **READ:** a summon's mob hit is priced at the dealer's seeded attack (`SummonHitPrice`), seeded `MobScaling.attackDamage(
  MeleeSeed.attack(base, main hand))`, score 100 in the overworld.
- **INFERRED:** every chunk the void box touches is loaded (his view distance). An unloaded one is still safe (never read,
  never chosen).
- **INFERRED:** the `/rpg refresh` reply's count is 1 (one tome carried; the Nexus item is not gear).
- **UNVERIFIED:** whether a summon regenerates on the store (the wolf's heals are predicted from their own `before=`).
- **UNVERIFIED:** the wolf may bite the NoAI zombie in the 2 ticks before the scripted hit; nothing the rows read depends on
  the zombie's health.

## CC'S CALLS

1. **One gate, both tomes**, rows TH1 to TH8 (TH6 as three rows, one modifier each) and TB1 to TB6; the ask is TH5's.
2. **The landing is kept by a new preflight, `preflight_void`**, which reads the world beside the pad at run time, rather
  than by blockers (a 4-high rim cannot stop a search with no line of sight) or by a smaller range (the brief asks for 28).
3. **F1c's witness is a new read-only probe, `probe_accessories`**: each stored slot's length and CRC-32, read without
  decoding. Before and after each look, the same.
4. **TB6's zombie is NoAI:** the negative control needs a hostile mob that is NOT targeting him, and a zombie with its AI 3
  blocks away at night targets him by itself. Every other trigger keeps its AI, as the brief asks.
5. **The wolf's wound is one hit priced at 50** (a NoAI zombie with `attack_damage` 10), so every heal on it is visible.
6. **TB5 stages his cell through the Build screen** (as GATE-smolder-3), not by trusting his own cell; the run restores
  his builds.
7. **The old-form instrument, `old_form`**, writes what every pre-2026-12-01 tome carries (the id, no enchant state, one
  line of lore), so the rows can show F1's two triggers without a tome minted on old code.
8. **The setup strips his armour and kills stray vanilla hostiles** (as GATE-smolder-3), so no armour moves his health and no
  natural zombie triggers a blink.
9. **(The seat's D1, 2026-12-01.)** TB5's refused press and its whistle stay where the blink landed him: neither has an area
  reach. Only the accepted Smolder moves to G.
10. **(Found while restating the area reaches for D1.)** Radiant Pulse's 8 from F reached x −8, and the Blink trigger's 5
  from F (TB1) reached x −5: both past the interior's −2.5. **The Healing rows and TB1 now stand at G** (`tp @s ~10 ~ ~ -90
  0` after their staging, before anything is summoned or worn). Their bodies move with him (every summon is relative to
  him); no prediction's figure moves.

## OPEN FOR THE SEAT

- **The Blink's checks around a landing reach past the pad** (THE AREA REACHES, its last row: x −7 .. 50, z −18 .. 18).
  They only read hostile mobs and act on nothing; the setup empties the area of them. Keeping them inside both boxes would
  need a smaller `clear_radius` and `trigger_radius` (content) or spots kept 5 from the interior's edge (not what the
  search does). Not changed; the seat's to rule.

## OPEN FOR BEN (every placeholder, one list)

From #379: every wording of the Healing Tome's lines, and the four icons; other players' summons are healed (until parties);
raising Pulsar takes effect after the pulse already due. From #380: **a relog refills his charges** (the old cooldown's
rule; death, unequip and re-equip do not); charges come back one at a time, 60 s each, the next starting at once; nothing
shows his charges; every wording of the Blink Tome's lines, and the three icons.

## R0b, RUN BEFORE COMMIT

On the jar `./mvnw package` built from this tree: `powershell -File docs/gates/GATE-tomes-r0b.ps1 -JarPath
paper/target/<jar>`. Its reading is recorded here and in this branch's report.

**READ OFFLINE, 2026-12-01, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this tree (`./mvnw clean package`, the
suite green: 2927 core (1 skipped), 108 storage, 2700 paper; re-read after the seat's D1 fix, the needles unchanged):** `GATE-tomes-r0b.ps1` printed **21 PRESENT, 0 ABSENT; then 4
ABSENT, 0 PRESENT; then 2 PRESENT** (29 lines). As predicted.

## THE BRANCH'S MUTATIONS (2026-12-01, on the working tree; restored by `cp`, `cmp` identical)

Each: one edit (the first match only), its marker counted present and its original counted gone, its line delta measured
against the copy taken before it (1 line each), the three gate test classes run, the file restored by `cp`, `cmp`
identical.

| mutation | rule | edit | red |
|---|---|---|---|
| MV-FOOTPRINT | the landing's instrument | `SelfTestVoid.outsideFootprint`: `X2 + 1` → `X2 + 2` (one column east of the rim no longer read) | `SelfTestVoidTest.onlyColumnsOutsideTheFootprintAreRead` *"east of the rim"*; `landing_everySpotAtEveryRange…` *"range 28: Spot[x=47, y=-1, z=-7] not in the interior"* |
| MV-OK | the landing's verdict | `Tally.ok`: `solid == 0` → `solid >= 0` | `SelfTestVoidTest.theVerdictAndTheLine` |
| MV-BOX | the landing's staging | the scenario's `preflight_void` z to `27` | `theLandingsStaging` *"the void beside it, every floor a landing could take"* |
| MS-WOUND | SAFETY S-1 | TH4's `rpg damage 15` → `18` | `safety_…` *"the ONE wound to him … expected <[rpg damage 15]>"*; the parse table |
| MS-TRIGGER | SAFETY S-1 and the landing | TB3's trigger at `~22` | `safety_…` *"three east of his stand"*; `theLandingsStaging` *"TB3: its trigger three east of (20, 0)"*; the parse table |
| MS-WOLFBASE | F2: the wolf's executed price | TH6a's wolf-hitter `base:10.0` → `12.0` | `safety_…` *"a wolf-hitter is NoAI with attack_damage 10, the executed price's base"*; the parse table |
| MF1C | F1c | TH1's first `probe_accessories` → `probe_self` (marker 1 → 2, original 4 → 3: a first-match edit beside an existing `probe_self`) | `f1c_theStoreReadAroundEachLook` *"TH1: read before the look"* |
| MSTORE | F1c's instrument | `storeLine`: CRC over no bytes | `theStoreLine` *"crc=352441c2 but was crc=00000000"* |
| MASK | ONE ASK, 3600 | TH5's ask at `1200` | `safety_…` *"expected <1 3600 Did you see …>"* |
| **MD1-TELEPORT** (the seat's) | D1: an area cast is pinned at G | TB5's `tp @s ~10 ~ ~ -90 0` → `tp @s ~ ~ ~ -90 0` (the teleport removed, the view kept) | `d1_everyAreaCastIsPinnedAtG_…` *"TB5: the press at G, his view set one tick before, the invisibility read after the move"*; `theLandingsStaging` |
| MD1-WAIT | D1: nothing moves him until the last front ends | TB5's `wait: 110` → `100` | `d1_…` *"TB5: 102 ticks after the cast before the row's clean, under the last front"* |
| MREACH-TH3 | the pulse's reach inside both boxes | TH3's move to G → `tp @s ~ ~ ~ -90 0` | `areaReach_everyTomeWornAtFIsWornAtG` *"TH3: moved to G before the tome goes on"* |

**MV-BOX reddens only the staging row**, because `TomesGateArithmeticTest` holds its own copy of the box: the staging row is
what binds the scenario's box to the one the landing was executed on.

## READINGS — THE BOOT OF `45b93314`, 2026-12-01 (written after the run; nothing above this heading was edited)

The seat's boot approval of `45b9331408cd` (2026-12-01); Ben's own word, "ready", then "ok" for the boot. Every line below
is from `run/logs/latest.log` of this boot. F, the stand point, is **(104.5, 201, −3.5)** in the world (`DRIVE return
104.50 201.00 -3.50`); G is (114.5, 201, −3.5).

### FIRST: EVERY HURT LINE NAMING BEN

**One, TH4's:** `HURT before=15.000 after=15.000 defense=0.000 dealer=self dealerType=self`. No other `HURT` line in the
run. SAFETY 15.000, as predicted.

### FOUND OUTSIDE THE RUN: HIS SOUL BANK CHESTPLATE CAME OFF BEFORE THE RUN, AND HIS SOULS WENT 9 → 0

- The backup (taken before the boot) has an iron chestplate carrying **Soul Bank III** in his chest slot, and his profile
  reads `souls=9`.
- **`SELFTEST RUN CAPTURED` (03:30:05) already read `armour=0` and `souls=0`**, eleven seconds after his join (03:29:54),
  before the setup's armour strip ran. `RESTORED` read `armour=0 … souls=0`: **the run captured and restored them equal.**
- After `/stop`: the chestplate is in his inventory, **slot 18** (READ, the `.dat`), and his profile reads `souls=0`.
- **INFERRED:** he took the chestplate off between joining and typing the command; with no Soul Bank piece his maximum souls
  is 0, and the Soul Bank clamp (ruling A) took his souls to 0. Trace was off at the join, so no `SOULS` line exists.
  **UNVERIFIED: whether he moved it, or something at the join did.** Nothing in the log between 03:29:54 and 03:30:05 but the
  pack lines and his `/gamemode survival`.

### THE CHECKLIST, TICKED

1. The seat's boot approval of `45b9331408cd`; Ben's own "ready".
2. The heads on origin equal the seat's list: master `6fcc2eb7`, #378 `2698c12d`, #379 `b7fa389c`, #380 `1b8a42fa`, #381
   `45b93314`; CI success on each by commit (push, and pull_request on the four branches). `git status --porcelain` empty;
   `HEAD` = `45b9331408cd03f97987752492025185430bd8a5`.
3. `java.exe count: 0`.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-01-pre-tomes` (a new folder): `run\world files=194 copy=194`,
   `run\plugins\Rpg files=217 copy=217`; his player `.dat` 6481 bytes `D8442D41788A5EB8…`; build file 775 bytes
   `ECE78D65EC2486CB…`; accessory file 95 bytes `FF48C3A3E4FB4DD8…` (`"entries": []`); profile 354 bytes
   `B2B73DCEC43E3EAC…`, `archetypeId=mage elementId=fire souls=9 lifetimeXp=712611`. His XP bar (the `.dat`): `XpLevel 98`,
   `XpP 0.9019337`, `XpTotal 6122`.
5. Saved difficulty `normal`; overworld `total_ticks=25000`; `raining=0 thundering=0 rain_time=1 thunder_time=1
   clear_weather_time=141312`.
6. `config line 12:   dev-pack-on-join: true`; no `run\rpgfight`.
7. "Booting now" sent in its own message, with "do NOT log in until I tell you R0 passed"; the boot ran on Ben's next
   message ("ok").
8. Boot as `tail -n +1 -f <scratchpad>/console.txt | ./scripts/dev-server.sh --refresh-content`, sent 03:14:31; **deployed
   jar 03:15:26** (3161453 bytes), **`latest.log` first line 03:15:28**, read first; `Done (7.727s)` at 03:15:35.
9. R0 read by 03:16:24 with 0 `joined the game` lines; **"R0 PASSED" sent in its own message before he logged in. His
   first join: 03:29:54.**
10. After `/stop` (03:35:24; `Saving players` 03:35:24, `All dimensions are saved` 03:35:25, through `Awaiting termination
    of I/O pool`): `java.exe count: 0`. Step 9a: one `tail` before the kill, **`0`** after. Build file 775 bytes
    `ECE78D65EC2486CB…` and accessory file 95 bytes `FF48C3A3E4FB4DD8…`, **both byte-identical** to step 4. Profile 354 bytes
    `1B9E54180200D613…`; it differs from the backup in `lastSeenEpochMillis` and **`souls` 9 → 0** (see FOUND OUTSIDE THE
    RUN). Difficulty `normal`; `total_ticks=25000`, EQUAL; `raining=0 thundering=0`, EQUAL (`clear_weather_time=123821`,
    counted down). **His XP bar after: `XpLevel 98`, `XpP 0.9019337`, `XpTotal 6122`, EQUAL.**

### R0 — PASS

- **R0a:** `[Rpg] Build: 45b93314`.
- **R0b:** on the deployed jar, `GATE-tomes-r0b.ps1` **21 PRESENT, 0 ABSENT; 4 ABSENT, 0 PRESENT; 2 PRESENT** (29 lines).
- **R0c:** `Loaded 13 abilities, 58 visuals, 5 statuses, 7 elements, 39 enchants, 4 pools, 8 fragments, 7 aspects, 29
  weapons, 1 shields, 28 armor, 5 tools, 10 accessories, 7 mobs, …`; `Mint-on-craft: 42 indexed, 42 claiming, of 63 gear
  definitions`. `WARN]: [Rpg]` **0** (control: `INFO]: [Rpg] Loaded` 7). `Refusing` 0, `Skipping` 0, `SEVERE` 0,
  `Exception` 0, `declares behaviour:` 0, `Dev-only accessories not loaded` 0.
- **R0d:** `Selftest: dev server, 668 scenarios across 72 gates [… tomes]`; `652 scenarios` 0, `71 gates` 0.
- **R0e:** `FIGHTWORLD sweep path=…\rpgfight folders=0`; `deleting` 0, `orphan` 0.
- **R0f:** 68 console lines (the control and the 67) between the two `say` lines. **The control alone failed to parse:**
  `Expected double`, `...ft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]<--[HERE]`. The 16 player commands replied as refusals of
  the console (11 `Players only.`, 4 `No player was found`, 1 `Run this as a player.`); the 51 wrapped vanilla lines printed
  nothing. **The replies are logged at 03:16:23, BEFORE the `[Server] PARSECHECK BEGIN` line** (a `say` broadcast is logged
  after the command replies), so the window read is every line from 03:16:23 to END (log lines 86 to 105), not only the
  lines between the markers.

### THE RUN'S OWN LINES

- `SELFTEST RUN START tomes rows=16 selftest=45b93314`.
- **PREFLIGHT:** `PREFLIGHT ok box=-2..45 east -13..13 south air=2592/2592 floor solid=1296/1296`; **`PREFLIGHT void ok
  box=-8..48 east -28..28 south dy=-3..1 outside=1799 unloaded=0 read=8995 solid=0`**. Both as predicted, `unloaded=0`
  included.
- **CAPTURED** `armour=0 offhand=0 class=mage accessories=[-,-,-,-] builds=[ranger/fire:…;melee/fire:…] souls=0 time=1000
  weather=clear`; **RESTORED** `… time=1000 weather=clear … difficulty=NORMAL health=122.000 vanilla_xp=98+0.902 …
  saturation=0.0 souls=0 accessories=[-,-,-,-] builds=[…the same…] armour=0 offhand=0 summons=0 fused=0 blink=none`.
  `accessories=`, `builds=`, `souls=`, `time=` and `weather=` EQUAL; no `NOT-RESTORED`.
- 15 rows DONE, **TB3 SKIPPED**; `SELFTEST RUN FINISHED` 03:35:20.
- **Ben's answer to the ONE ask (TH5), verbatim: "Yes".**

### THE ROWS

**THREE DEFECTS IN HOW THE GATE WAS WRITTEN, FOUND BY THE READINGS (none is in the code):**
1. **TB3's clicks.** `click: "Blink"` matched slot 4, the INPUT `"Blink Tome"`, before the cell `"Blink I"` (slot 10):
   `DRIVE click … PICKUP_ALL slot=4 "Blink Tome"`, twice. The tome stayed at Blink I and the row SKIPPED (below).
   **TB2, TB4 and TB5 carry the same latent hazard:** an AI trigger chooses him by itself at the equip, he blinks before
   `mob_target`, and `mob_target`'s 16-block search finds no zombie if he landed farther than 16 from it. They read only
   because their landings were within 16.
2. **TH6c's `before=` range.** I predicted 100.000 to 102.600 (at most 13 regeneration payments of 0.2); it read
   **103.000** (15 payments). The bound was estimated, never executed.
3. **TB5's `MANA` spend.** I predicted a `MANA` line; only `probe_mana` writes one, and TB5 has no `probe_mana`. NOT READ.

And one in the written form of a prediction, not in any reading: **the `HELD` and `SLOT` names print as `"Healing Tome"
[white, blue] italic`** (the `effectiveName` wrapper), where I wrote `"Healing Tome" [blue]`. The text and the blue are as
predicted; the earlier gates predicted names as plain text.

**The two UNVERIFIED items, read:** **summons do not regenerate on the store** (TH3's wolf held exactly 50.000 for 240
ticks: `before=50.000` at the heal); **the wolf never bit the NoAI zombie before the scripted hit** (0 `SUMMON hit` lines in
TH3, TH5, TH6a, TH6b, TH6c; every wound priced exactly 50).

**TH1 — PASS.** Two `HELD healing_tome BOOK x1`, each H(1,0,0,0) WHOLE (lore), identical. `STAGE old_form id=healing_tome
enchant_state=none lore=["(old form)" []]`; `HELD` OLD WHOLE; `Refreshed 1 item(s) from current content.`; `HELD`
H(1,0,0,0). Second `old_form`, `HELD` OLD; `STAGE accessory equip slot=0 id=healing_tome tick=17511
stored=healing_tome(radiant_pulse=1,pulsar=0,overflow=0,refund=0)`; `PULSE start … interval=240 tick=17513` (E + 2). **F1c:
`ACCSTORE slot=0 bytes=296 crc=b8681b72` before the look and `bytes=296 crc=b8681b72` after**, slots 1 to 3 `empty` both
times; `SLOT 10 BOOK` H(1,0,0,0) WHOLE. `ACCESSORY menu unequip … slot=0 item=healing_tome tick=17524`; `PULSE stop …
reason=inactive tick=17528`; `HELD` H(1,0,0,0) WHOLE.

**TH2 — PASS.** `PULSE start … interval=240 tick=17588` (E 17584 + 4); **no `PULSE fire`, no `PULSE heal`** to E + 500;
`REGEN rate=0.200 saturation=0.0 customHP=100.000/100.000`.

**TH3 — PASS.** `SUMMON spawn … health=100.000`; `SUMMONPROBE … health=100.000/100.000`; the hit's reply `Target is
invulnerable to the given damage type`; **`SUMMONPROBE … health=50.000/100.000`**. `PULSE start … interval=240 tick=18183`
(E 18179 + 4); **`PULSE fire … interval=240 ally=10 self=10 healed=1 tick=18423`** (T0 + 240); **`PULSE heal target=…'s Wolf
kind=summon amount=10.000 before=50.000 after=60.000 tick=18424`**; no `kind=self`; `SUMMONPROBE … 60.000/100.000`; `REGEN
… 100.000/100.000`.

**TH4 — PASS.** `PULSE start … tick=18488` (E 18483 + 5); **`HURT before=15.000 after=15.000 defense=0.000`**; `REGEN …
85.000/100.000`; **`PULSE fire … ally=10 self=10 healed=1 tick=18728`** (T0 + 240); **`PULSE heal target=… kind=self
amount=10.000 before=87.200 after=97.200`** (b in 85.000 .. 87.400); `REGEN … 97.400/100.000`.

**TH5 — PASS.** The table (level 10): `SLOT 4` H(1,0,0,0); `SLOT 10 BEACON "Radiant Pulse I"` … `"Click to raise its level
-- 910 XP."`; `SLOT 12 "Pulsar"`, `14 "Overflow"`, `16 "Refund"`, each `"Locked. Click to unlock at I -- 352 XP."`. Each
wallet staged by `xp set @s <16|25|40> levels` and `xp set @s 0 points` before its click (352, 910, 2920 points); the eleven
replies **verbatim as predicted**: `Radiant Pulse is now II for 910 XP. (Heals allies within 8 blocks for 20 every 12s)`,
`… III for 2920 XP. (… for 30 every 12s)`; `Unlocked Pulsar I and made it active for 352 XP. (-1s Radiant Pulse cooldown)`,
`Pulsar is now II for 910 XP. (-2s …)`, `… III for 2920 XP. (-3s …)`; the same for Overflow (`+5`, `+10`, `+15 Radiant Pulse
healing`) and Refund (`+5`, `+10`, `+15 Radiant Pulse self-heal`). The second dump: SLOT 10, 12, 14, 16 at III, no price
line. **`xp query`: `has 0 experience levels`.** `HELD` **H(3,3,3,3) WHOLE**. `REGEN … 100.000/140.000`; `SUMMONPROBE …
50.000/100.000`. `PULSE start … interval=180 tick=18853` (E 18848 + 5); **`PULSE fire … interval=180 ally=45 self=60
healed=2 tick=19033`** (T0 + 180); **`PULSE heal target=… kind=self amount=37.600 before=102.400 after=140.000`** (b at the
top of 100.000 .. 102.400); **`PULSE heal target=…'s Wolf kind=summon amount=45.000 before=50.000 after=95.000`**; **the
second `PULSE fire … healed=1 tick=19213`**, 180 after, **wolf `amount=5.000 before=95.000 after=100.000`**. `SUMMONPROBE
… 100.000/100.000`; `REGEN … 140.000/140.000`. **ASK: "Yes".**

**TH6a — PASS.** `Unlocked Pulsar I and made it active for 352 XP. (-1s Radiant Pulse cooldown)`. `PULSE start …
interval=220 tick=19403`; **`PULSE fire … interval=220 ally=10 self=10 healed=1` at 19623 and 19843** (T0 + 220, + 440);
wolf **`amount=10.000 before=50.000 after=60.000`**, then **`before=60.000 after=70.000`**; `SUMMONPROBE … 70.000/100.000`.

**TH6b — PASS.** `Unlocked Overflow I … (+5 Radiant Pulse healing)`. `PULSE start … interval=240 tick=19933`; **`PULSE fire
… interval=240 ally=15 self=15 healed=1 tick=20173`**; wolf **`amount=15.000 before=50.000 after=65.000`**.

**TH6c — FAIL AS WRITTEN, ONE FIELD (defect 2 above).** `Unlocked Refund I … (+5 Radiant Pulse self-heal)`. `PULSE start …
interval=240 tick=20273`; **`PULSE fire … interval=240 ally=10 self=15 healed=2 tick=20513`** as predicted; **`PULSE heal
target=… kind=self amount=15.000 before=103.000 after=118.000`**: the amount and `after = before + 15` as predicted, **the
`before=` outside the predicted 100.000 .. 102.600**; wolf **`amount=10.000 before=50.000 after=60.000`** as predicted;
`REGEN … 118.000/120.000`.

**TH7 — PASS.** The control pairs: `PROBE tag=tz7 … customHP=80.000/100.000` twice, `PROBE tag=tc7 … customHP=40.000/50.000`
twice, 20 ticks apart, EQUAL. `PULSE start … tick=20618`; **no `PULSE fire`**; after: tz7 `80.000/100.000`, tc7
`40.000/50.000`, EQUAL to the controls.

**TH8 — PASS.** `PULSE start … tick=21218` (E 21217 + 1); cleared at E + 100: **`PULSE stop … reason=inactive tick=21318`**;
**no `PULSE fire`** after; `REGEN … 104.000/120.000` (hurt).

**TB1 — PASS.** Two `HELD blink_tome` B(1,0,0) WHOLE, identical; `STAGE old_form id=blink_tome enchant_state=none` OLD;
`HELD` OLD; `Refreshed 1 item(s) from current content.`; `HELD` B(1,0,0); second `old_form`, OLD; `STAGE accessory equip …
stored=blink_tome(blink=1,mirage=0,blink_range=0)`; **`BLINK START wearer=BaronVonYeetus accessory=blink_tome slot=0
tick=21673`**. **F1c: `ACCSTORE slot=0 bytes=288 crc=c94af17a` before and after the look**; `SLOT 10 BOOK` B(1,0,0) WHOLE;
`ACCESSORY menu unequip … item=blink_tome`; `HELD` B(1,0,0) WHOLE. No `BLINK wearer=` line. (Not predicted: `BLINK STOP …
reason=ended` at the unequip.)

**TB2 — PASS.** Trigger `MOBSEED … zombie gs=100 … at=127.50 201.00 -3.50`; him at (124.5, −3.5) = F + (20, 0). E 21742;
M 21752. **`BLINK wearer=BaronVonYeetus tick=21753 trigger=zombie … dist=3.000 from=124.500 201.000 -3.500 to=133.500 201.000
-9.500 safe=662 forgot=1 charges=0/1 range=16 invisibility=120`**: **the landing is (29, −6) from F, inside the interior**;
`COOLDOWN start … key=accessory:blink … ticks=1200 … tick=21753`. At M + 8 **`INVIS present=true ticks=113 … blinked=true`**
(120 − 7); **`TARGET tag=tb2 … target=none`**. **`BLINK END … tick=21873 reason=expired`** (B + 120); `INVIS present=false
ticks=0 … blinked=false`. Back at F + (20, 0), `mob_target` at 21894: **`TARGET … target=self`**, **no second `BLINK
wearer=`**. **`BLINK recharge player=BaronVonYeetus charges=1/1 tick=22953`** (B + 1200); **`BLINK wearer=… tick=22953 …
to=117.500 201.000 9.500 safe=662 forgot=1 charges=0/1 range=16 invisibility=120`**: **the landing is (13, 13) from F,
inside the interior** (z 13 is its edge row); **`INVIS present=true ticks=99 … blinked=true`**.

**TB3 — VOID: SKIPPED by a gate defect (defect 1 above), NOT READ.** The table read `SLOT 10 ENDER_PEARL "Blink I"` …
`"Click to raise its level -- 910 XP."`; both clicks went to slot 4, the input; the second dump still reads `"Blink I"`.
Worn at Blink I: `BLINK START … tick=23028`; the AI zombie chose him at once: **`BLINK wearer=… tick=23033 … from=124.500
201.000 -3.500 to=110.500 201.000 -5.500 safe=662 forgot=1 charges=0/1 range=16 invisibility=120`** (the landing (6, −2)
from F, inside the interior); then `DRIVE mob_target tag=tb3 none within 16 blocks` (he stood 17 from it) and `SKIPPED no
mob tagged tb3 within 16 blocks`. **Level III's three charges, the refused fourth and the one-charge recharge are UNREAD.**

**TB4 — PASS.** The six replies verbatim: `Unlocked Mirage I and made it active for 352 XP. (+2s Blink invisibility)`,
`Mirage is now II for 910 XP. (+4s …)`, `… III for 2920 XP. (+6s …)`; `Unlocked Displacement I … (+4 blocks Blink range)`,
`… II … (+8 …)`, `… III … (+12 blocks Blink range)`. `HELD` **B(1,3,3) WHOLE**. `stored=blink_tome(blink=1,mirage=3,
blink_range=3)`. The AI zombie chose him at the equip: **`BLINK wearer=… tick=23073 … dist=3.000 from=124.500 201.000 -3.500
to=133.500 201.000 -12.500 safe=1213 forgot=1 charges=0/1 range=28 invisibility=240`**: **the landing is (29, −9) from F,
inside the interior**; the later `mob_target` was refused (`BLINK REFUSED-TARGET mob=zombie … tick=23075`). **`INVIS
present=true ticks=230 … blinked=true`**; **`BLINK END … tick=23313 reason=expired`** (B + 240); `INVIS present=false`.

**TB5 — PASS (its mana spend NOT READ: defect 3).** The Build screen: `Class: Mage`, `Mage`, `Element: Fire`, `Fire`, `Q:
Smolder`, `Smolder`, `Saved: Q = Smolder`; `expect_cell` passed (the row ran). **`BLINK wearer=… tick=23428 … to=125.500
201.000 -16.500 safe=662 forgot=1 charges=0/1 range=16 invisibility=120`**: **the landing is (21, −13) from F, inside the
interior** (its edge row); `mob_target` refused (`BLINK REFUSED-TARGET … tick=23432`). `INVIS present=true ticks=108 …
blinked=true`. **The refused press** at the landing: `Mana set to 0.`; `actionbar "Smolder -- needs 80 mana, you have 0"`;
no Smolder `COOLDOWN start`, **no `BLINK END`**; `INVIS present=true ticks=105 … blinked=true`. **The whistle** at the
landing: `COOLDOWN start … key=bone_whistle/right_click`; `SUMMON spawn … at=125.50 201.00 -16.50`; **no `BLINK END`**;
`INVIS present=true ticks=102 … blinked=true`. **The move:** `Mana refilled to 100.`; `DRIVE return 104.50 201.00 -3.50`;
**`Teleported BaronVonYeetus to 114.500000, 201.000000, -3.500000`** (G); **`INVIS present=true ticks=99 … blinked=true`,
no `BLINK END`**. **The accepted press at G:** **`COOLDOWN start … key=smolder base=6000 … kind=ultimate tick=23449`** and
**`BLINK END wearer=BaronVonYeetus tick=23449 reason=cast`**, the same tick; `INVIS present=false ticks=0 … blinked=false`.
**Smolder:** `SMOLDER cast … tick=23450`; **`SMOLDER pulse n=1..4` at 23450, 23480, 23510, 23540, every one
`origin=114.500 201.000 -3.500`** (G); **no ring hit line**. The last front ends at 23555; the row's clean at 23563 (`BLINK
STOP … tick=23563`). Not predicted: **his wolf bit the trigger zombie three times** (`SUMMON hit … victim=<the trigger>
sent=20.000`, its own AI), which no prediction read.

**TB6 — PASS.** Over 40 ticks: no `BLINK wearer=`; **`TARGET tag=tb6 … target=none`**; **`INVIS present=false`**.
`mob_target` at 23675: **`BLINK wearer=… tick=23678 … to=122.500 201.000 -11.500 safe=662 forgot=1 charges=0/1 range=16
invisibility=120`**: **the landing is (18, −8) from F, inside the interior**; **`TARGET … target=none`** (forgot); `INVIS
present=true ticks=115 … blinked=true`.

**EVERY LANDING, FROM F:** TB2 (29, −6) and (13, 13); TB3 (6, −2); TB4 (29, −9); TB5 (21, −13); TB6 (18, −8). **All seven
inside the interior** (x −2 .. 45, z −13 .. 13), on its floor (y 201, the feet's).

**TALLY: 14 PASS (TH1 to TH5, TH6a, TH6b, TH7, TH8, TB1, TB2, TB4, TB5, TB6), 1 FAIL AS WRITTEN on one field (TH6c), 1 VOID
(TB3, a gate defect).** OWED to the next boot: TB3 re-read (its clicks on the cell, not the input; its triggers safe from a
self-chosen early blink); TH6c's `before=` re-predicted from an executed bound; TB5's mana spend with a `probe_mana`.
