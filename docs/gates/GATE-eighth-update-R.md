# GATE — THE EIGHTH UPDATE, RE-RUN: BF3R, THE REVENANT REPEATER'S SOUL, WITH A SOUL TO SPEND (2026-12-24)

**Status: RUN 2026-12-25 on `4087ee38`: BF3R ran, and every clause read the same as predicted.** Written 2026-12-24 on `gate/eighth-update-r`, before any boot, from the seat's ruling 4 on
GATE-eighth-update's readings (BF3: a VOID row, re-run as BF3R). Editable until the seat approves its boot; FROZEN from that
approval (`gate-rows.md`). No boot without the seat's approval from origin and Ben's own "ready". The scenario is
`paper/src/main/resources/selftest/GATE-eighth-update-r.yml`; **Ben types `/rpg selftest eighth-update-r`**.
`GATE-eighth-update.md` stays as history, with its readings and the seat's rulings; its scenario stays in the index.

**Game mode: SURVIVAL** (the run refuses any other, `SelfTestGuard`, READ). **One player online. Typed alone. NO ASK. One
row, driven. PLANNED DAMAGE TO BEN: 0.000** (SAFETY). Every reading is a reading of the SERVER. **Every number the row binds
is EXECUTED** in `GateEighthUpdateRNumbersTest`, on the shipped content and this scenario's own steps and waits. A line is
predicted only from a READ of the code that writes it.

**THE STACK:** GATE-eighth-update's, unchanged; then `gate/eighth-update` (#699, its readings and the seat's rulings,
`ee469c82`); then this branch: LIGHT (this document, its scenario and index line, and tests; no main source, no content).

| row | re-runs | what it reads |
|---|---|---|
| **BF3R** | BF3, VOID (the condition never arrived) | #692: the Revenant Repeater still costs one soul a shot |

**WHAT THIS BRANCH ADDS:** this document; the scenario and its `index.yml` entry; `GateEighthUpdateRCommandTest` and
`GateEighthUpdateRNumbersTest`; the shared tests' counts (104 to 105 gates, 1036 to 1037 scenarios) in
`GateDocumentSectionsTest`, `ScenarioFileCaseTest`, `SelfTestScenariosTest` and `UnboundedKillLintTest`; and
`r0_theSelftestCount` in `GateFifthUpdateNumbersTest`, `GateSixthUpdateNumbersTest`, `GateSeventhUpdateNumbersTest` and
`GateEighthUpdateNumbersTest`, which read the LIVE count (their documents keep their own, as run).

## THE CAUSE OF BF3's VOID, READ

- **He never held a soul.** On the boot of `33d99b71` the three replies of BF3 read `SOULS player=<name> current=0 max=0
  harvesting=1 seeded=true`, the one after `rpg souls set 1` included. READ, `RpgCommand.soulsSet` and
  `SoulsService.set`: the number asked for is written through the pool, which clamps it to 0..max. With a maximum of 0, a set
  of 1 leaves 0.
- **Why his maximum was 0.** READ, `PlayerHealthSystem`'s reconcile loop: max souls is every WORN piece's Soul Bank, and the
  Soul Vessel fragment if one is slotted. BF3 emptied his armour slots and put on none, and his Fire Ranger build holds no
  Soul Vessel (`RUN CAPTURED … ranger/fire: … frag=fragment_ember_cache|-|-|-`). The Repeater itself gives harvesting, not a
  maximum (`revenant_repeater.yml`).
- **So both presses were presses at 0 souls**, both were refused, and the first press's absences lost their control.
  **EXECUTED:** BF3's own steps, walked through the shipped souls store and the shipped cost, read the same three replies and
  two refusals (`GateEighthUpdateRNumbersTest.control_bf3sOwnStepsReadTheVoidTheBootRead`).
- **What BF3R does about it:** it puts on an iron chestplate with Soul Bank III first, staged as GATE-revenant-repeater's RR2
  stages it, and binds the reply that shows he holds the soul BEFORE it reads what a shot costs.

## WHAT THIS GATE DOES NOT RE-READ

- **The other 33 rows of GATE-eighth-update:** read as predicted, or closed by the seat's rulings, on the boot of `33d99b71`.
- **Its list `## UNREAD HERE, AND WHAT HOLDS EACH`** stays as it stands.
- The Repeater's tooltip, its homing, held fire and a kill's soul: GATE-revenant-repeater's rows, read on the boot of
  `32238adb`.

## WHAT BEN TYPES

**Nothing, until "R0 PASSED".** Then he logs in, accepts the resource pack if his client asks, and types ONE command:
**`/rpg selftest eighth-update-r`**. A line tells him to keep his hands off and that there is no question. The row puts a
chestplate on him, gives him a crossbow, and tries to shoot a zombie east of him three times; only the second try shoots. A
last line says the gate is done. Then he types **`/stop`**, and nothing else.

## WHAT THE RUN LEAVES MOVED

- **HIS OWN ARMOUR COMES BACK, AND THE ROW'S CHESTPLATE DOES NOT STAY.** The setup empties his four armour slots and the row
  puts its own iron chestplate in the chest slot, then takes it off. READ, in this order:
  1. `SelfTestRun.start` takes the snapshot before the first step. `SelfTestSnapshot` keeps a COPY of his whole inventory and,
     by name, of his helmet, chestplate, leggings, boots and off hand (`SelfTestWornSlots.capture`).
  2. Every end of a run goes through the one `SelfTestRun.end`: the finish, an abort, his quit (`endAtQuit`) and a server
     stop (`endAtDisable`). It calls `SelfTestSnapshot.restore`, which writes the whole inventory back, then writes each of
     the five slots by name (his piece, or EMPTY where he wore none, so the row's piece cannot stay), then READS each slot
     back and compares it with the copy.
  3. The rule is executed by `SelfTestWornSlotsTest.fourDistinctPiecesAndAnOffHandComeBackAfterRowsReplaceAllFive` and
     `SelfTestWornSlotsTest.aCapturedEmptySlotComesBackEmptyAndTheRowsPieceIsRemoved`; that the snapshot and the run call it,
     by `GateEighthUpdateRCommandTest.hisOwnArmourIsCapturedBeforeTheFirstStep_andWrittenBackAtEveryEnd`.
  - **THE LINE THAT SHOWS IT, bound in C15:** `SELFTEST RUN CAPTURED armour=<n> offhand=<o> …` at the start, and at the end
    `SELFTEST RUN RESTORED … armour=<n> offhand=<o> …` with **no `NOT-RESTORED=` anywhere on that line**. The `armour=` on
    the second line is the captured count printed again, so it proves nothing by itself; **`NOT-RESTORED=CHEST` is what a
    chest slot that did not read back would print**
    (`SelfTestWornSlotsTest.aSlotThatDoesNotReadBackAsCapturedIsNamed`). On the boot of `33d99b71` both lines read `armour=4
    offhand=0`, with no `NOT-RESTORED`.
  - **The second witness:** his saved player data's equipment, before and after (C6, C14).
  - **What this does not cover:** the server's process KILLED in the middle of the run (not a `/stop`). Nothing is restored
    then, as in every gate; the backup (C6) holds his armour.
- **Put back by the same restore (READ):** level and Lifetime XP, inventory, accessories, class and element, builds, mana,
  souls, saturation, health, max-summons base, the trace switch, time, weather, difficulty and the two gamerules the setup
  sets.
- **NOT put back:** his food level and exhaustion; his vanilla statistics; his cooldowns (cleared at the row's start); a
  party he was in (the setup's `p leave`; parties are held in memory). His quiver is neither captured nor touched by this
  row; it refills itself as always. A vanilla recipe unlocked by holding the iron chestplate or the crossbow would stay:
  REPORTED if one is.
- **Saved schemas: nothing changes** (this branch has no main source).

## THE CLOCK (READ)

- **The waits sum to 164 ticks (8.20 s): 20 in the setup and 144 in BF3R.** **THE RUN'S UPPER BOUND, 414 ticks (20.70 s):**
  the waits, plus 6 `kill` steps at the settle's cap of 40 ticks (240), plus 2 scenarios at 5 ticks each (10) for the
  row-start and row-end waits (EXECUTED, `GateEighthUpdateRNumbersTest.theClock_theWaitsAndTheUpperBound`). Not in the bound,
  and it has no cap: the teleport back to the stand at a row's start.
- **The settle after the row's one `kill`** (`SelfTestRun`, a poll once a tick until no dying body is within 48 blocks) comes
  at the row's last step, so it falls inside no reading.
- **The night:** the setup sets 18000; with `advance_time` on, it ends by 18414, before 23000.
- **The souls loop.** His maximum reaches the pool at the next pass of a loop that runs every 5 ticks (`PlayerHealthSystem`,
  `RECONCILE_PERIOD_TICKS`). The row waits 10 after he puts the chestplate on, and 10 again after the Repeater is ready,
  before the first `rpg souls set`.
- **Ben's time:** the run is under half a minute; with his login and the typing, about 2 minutes (an ESTIMATE; the bound is
  executed).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

C1. The seat's approval of this gate from origin; Ben's own "ready".
C2. **The heads:** `git ls-remote --heads origin` for `gate/eighth-update` and `gate/eighth-update-r`, each EQUAL to what the
    seat diffed; CI green on each head by its head commit. `git status --porcelain` prints nothing; `git rev-parse HEAD`
    equals `gate/eighth-update-r`'s.
C3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
C4. **No JVM:** the `java.exe` count is 0; `tail` 0.
C5. **The baseline log** copied before the boot rotates it, sizes equal, its `[Rpg] Build:` line quoted.
C6. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-eighth-update-r`, with file and copy counts; his profile file's SHA-256, its
    `schemaVersion` (6), `souls` and `lifetimeXp`; his builds file's SHA-256 and `schemaVersion` (5). **HIS SAVED PLAYER
    DATA'S EQUIPMENT, all four armour slots and the off hand, read and kept,** to be compared after.
C7. **The world's saved difficulty, time and weather, and `advance_time`, before and after.** If the difficulty is peaceful,
    set it before the run. The row needs night; a zombie seen burning VOIDS it.
C8. **The boot command is `./scripts/dev-server.sh --refresh-content`**, so the content is the jar's.
C8b. **NOT NEEDED, and not read:** the first gate read `dev-pack-on-join` because its ask was about a picture the pack holds.
    This gate asks nothing and no clause reads his client.
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed
    jar's mtime NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read**; his first `joined the game` time beside it.
C12. **His level, class, armour, souls and gear score are the scenario's, never asked of him.** He must be an operator (every
    `rpg` staging command needs it). **His Fire Ranger build must hold no Soul Vessel**, which would add to the maximum clause
    1 predicts: read `ranger/fire: … frag=` on the `RUN CAPTURED` line. *(It held `fragment_ember_cache` alone on the boot of
    `33d99b71`.)* If it holds one, clause 1's `max=30` does not apply; `current=1` still decides the row.
C13. Ben types the one command.
C14. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile, builds and the world read again against the backup; every field that moved is
    named. **His saved equipment read again: PREDICTED the same four pieces, their enchants and wear, and the same off hand.**
    **EXPECTED TO MOVE, named, not findings:** `lastSeenEpochMillis`, `mana`, `health`, `quiver`; his food level, exhaustion
    and vanilla statistics.
C15. **THE WHOLE-RUN CLAUSE, read from the log after `/stop`, over every line from `SELFTEST eighth-update-r setup START` to
    the run's last line:**
    - **0** lines matching `LOOP stopped name=.* dead=false`; **0** beginning `REGEN untracked player=`; **0** beginning
      `REGEN unpaid player=`; **0** containing `reached the engine`; **0** holding `HURT` (SAFETY).
    - **THE POSITIVE CONTROLS:** the same search, run for `SELFTEST eighth-update-r ` and `START`, must find exactly 2 lines
      (the setup and BF3R). Each pattern above, run on a scratch file holding one made-up line of its form, must read 1; and
      `HURT` must read 2 in `run/logs/2026-12-18-1.log.gz`, as it did for the first gate. A search that finds fewer is blind,
      and the absences are VOID.
    - **HIS ARMOUR:** `SELFTEST RUN CAPTURED armour=<n> offhand=<o>`, then one `SELFTEST RUN RESTORED` line with the same
      `armour=<n> offhand=<o>` and **0** `NOT-RESTORED` on it. **The control:** the same search for `NOT-RESTORED`, on a
      scratch line ending `armour=4 offhand=0 NOT-RESTORED=CHEST`, must read 1.
    *(The first gate's three `SUMMON` patterns are not restated: this row casts no summon.)*

## PART A — THE DEV BOOT, NOBODY ONLINE. IF ANY R0 FAILS, STOP

- **R0c:** `[Rpg] Build: <sha>`, `gate/eighth-update-r`'s head, shortened, and the tree it was built from named. Not
  `-dirty`, not `unknown`. **Not predictable before the commit that carries this line; read against C2.**
- **R0d, THE JAR'S BYTES** (`unzip -p` of the DEPLOYED jar, piped to `sha256sum`, beside the built file), **PREDICTED EQUAL**
  in each pair: `selftest/GATE-eighth-update-r.yml`; and the first gate's ten classes, which say the jar still holds the stack
  this row belongs to, beside `core/target/classes` or `paper/target/classes`:
  `io/github/butterflysmp/rpg/core/ability/RapidFire.class`, `io/github/butterflysmp/rpg/core/ability/RapidFires.class`,
  `io/github/butterflysmp/rpg/paper/rapidfire/RapidFireService.class`, `io/github/butterflysmp/rpg/core/ability/CastSpec.class`,
  `io/github/butterflysmp/rpg/core/fight/FightStats.class`, `io/github/butterflysmp/rpg/core/combat/Hazes.class`,
  `io/github/butterflysmp/rpg/paper/haze/HazeService.class`, `io/github/butterflysmp/rpg/core/weapon/QuiverRefill.class`,
  `io/github/butterflysmp/rpg/paper/weapon/QuiverRefillSystem.class` and
  `io/github/butterflysmp/rpg/core/summon/SummonVanguard.class`. A path the jar does not hold is an R0 failure.
- **R0e, THE CONTENT LINES, ON A DEV BOOT: the same 14 as the first gate's** (no content moved between the two heads), restated
  in full and EXECUTED at this head (`GateEighthUpdateRNumbersTest.r0_theContentLines_atThisHead`, which also finds each in the
  first gate's text). Each line below, `[Rpg] ` and the timestamp stripped, **EQUAL** to what the boot prints, each once:
  `PACK file=pack/rpg-pack.zip sha1=4725ee412d558d1c06e3980fe278d5e9139d440b bytes=33263`
  `Loaded 6 summon(s)`
  `Loaded 8 ammo type(s) covering 23 item(s)`
  `Loaded enchant candidates: 3 at 40.00% (truly 40.000%), 2 at 70.00% (truly 42.000%), 1 at 100.00% (truly 18.000%)`
  `Loaded loot 'cascade': default exotic 1.00% (truly 1.000%), legendary 3.00% (truly 2.970%), epic 8.00% (truly 7.682%), rare 12.00% (truly 10.602%), uncommon 20.00% (truly 15.549%), common 40.00% (truly 24.879%), nothing truly 37.318%; 2 sources [dragon_fight, dev_example_not_a_drop]`
  `Loaded fight 'dragon': border 48.0, mage ring 12.0, v_fast 3.80, v_slow 0.60, e_kill 1.00, 10 crystals every 240 ticks, a strike every 40 ticks from 20.0, the Mage lands 16.0 to 36.0 blocks from C; ring dust (170,0,255) size 1.60 every 1.00 blocks at [0.2, 1.7, 3.2, 4.7, 6.2, 7.7], row shift 0.25, turn 1.00/s alternating, every 4 ticks; mage 'dark_mage' refused item.shield.block, landing lightning on; crystals at 40.0, 12.0 up, lit block.beacon.power_select; participants within 128.0; arena at (0, 0) floor y 64, disc 56 x 3, 10 pillars 3 wide on 40.0 to +12, time 18000, entry (0.0, 0.0), environment end, all down 5 s; dragon 'ender_dragon' Mages below [0.8, 0.6, 0.4, 0.2], win return 200 ticks, bar purple, bite 80.0, wing 40.0, breath 30.0/s, one contact hit per 20 ticks; revive within 1.50 blocks for 3 s at 0.50 of max, no limit, label '{player} is down: sneak on them for {seconds} seconds to revive'; waves from first_slow_close at GS 350: 5 groups [scouts 2/5, bells 2/4, wall 4/4, riders 2/5, host 5/7] (counting/all), the next at 0.25 left, at most 24 alive, 40 ticks apart, within 40.0 blocks; fodder enderman, 1 every 100 ticks, at most 12 alive; hunt every 20 ticks holding 88.0 blocks, staged members at their last stage; reward from 'dragon_fight'`
  `Loaded world damage: void takes 0.10 of a player's maximum health per void tick, defence bypassed; mobs unchanged`
  `Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in hand`
  `Loaded spear charge: one full-bar jab at 6.00 blocks a second of closing speed, never more than 3.00 jabs; one jab on a part of a multi-part body`
  `Loaded smithing: 10 upgrades [diamond_sword + netherite_upgrade_smithing_template + netherite_ingot -> netherite_sword, diamond_spear + netherite_upgrade_smithing_template + netherite_ingot -> netherite_spear, diamond_pickaxe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_pickaxe, diamond_axe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_axe, diamond_shovel + netherite_upgrade_smithing_template + netherite_ingot -> netherite_shovel, diamond_hoe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_hoe, diamond_helmet + netherite_upgrade_smithing_template + netherite_ingot -> netherite_helmet, diamond_chestplate + netherite_upgrade_smithing_template + netherite_ingot -> netherite_chestplate, diamond_leggings + netherite_upgrade_smithing_template + netherite_ingot -> netherite_leggings, diamond_boots + netherite_upgrade_smithing_template + netherite_ingot -> netherite_boots]`
  `Loaded 35 abilities, 85 visuals, 5 statuses, 7 elements, 64 enchants, 24 pools, 9 fragments, 7 aspects, 49 weapons, 2 shields, 37 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`
  `Loaded durability: common 596 uncommon 988 rare 1365 epic 2051 legendary 3862 exotic 5680`
  `Loaded repair: 9 families, 6 items, 24 materials`
  `Loaded world drops 'drops': 17 rules for 17 sources [barter, chest:bastion_bridge, chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure, chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply, chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:bee, mob_death:blaze, mob_death:piglin_brute, mob_death:skeleton]`

  **0 `Skipping malformed` lines.** And four lines the walk does not print, READ from the code that writes them: `Loaded 1 key
  item(s) [eye_of_enderman]`; `Smelting Touch: <n> smelting inputs read, …`, `Friends: loaded …` and `Friend command /friend
  registered as <labels>` (all three REPORTED).
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 1037 scenarios across 105 gates [melee-cell, …,
  eighth-update, eighth-update-r]`: 1036 across 104 before it, plus this gate's one row (its setup is not a scenario;
  `GateEighthUpdateRNumbersTest.r0_theSelftestCount`, EXECUTED).
- **R0g, THE PACK:** `[Rpg] ` then the PACK line above; `[Rpg] PACK server=none required=false hash=absent`.
- **R0i, NAMED ABSENCES, before his join:** **0** lines matching `WARN]|Refusing|Skipping|SEVERE`; **0** `[Rpg]` WARN; **0**
  stack traces naming our package; **0** `COOLDOWN start`, `PLAYERHIT` or `SOULS player=` lines. **THE CONTROLS:** the same
  search over the lines after his join must find `COOLDOWN start` 1 or more, `PLAYERHIT` 1 or more and `SOULS player=` 4 or
  more, all written by BF3R; if it finds none of one of them, that absence is VOID. For the warnings, the line `Refusing
  scorch.yml 'share': it must be a finite number above 0, was -1; using the default 0.3 instead.` (EXECUTED by
  `GateSixthUpdateNumbersTest.r0_theRefusingSearchsControl`), pasted into a scratch file, must read 1 hit before the boot's 0 is
  read. This branch adds no refusal and no warning.
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT**: every command of the table below, in its order,
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (35 console lines between the brackets,
  37 in all). **PREDICTED:** 2 `[Server]` lines; **exactly 1 parse reply** after `Done`, the control's (`Expected double`);
  **0** of our rows a parse error (their replies REPORTED: each that needs a player answers `Players only.` or its like).
  *(The count binds, not the order: on the boot of `33d99b71` both bracket lines were logged after every reply.)* **A parse
  error on any form is an R0 failure: STOP.**
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (34), AND HOW EACH IS CHECKED

`GateEighthUpdateRCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim_andNoneIsNewToABoot` asserts the count and
every row. **NONE IS NEW:** 31 are GATE-eighth-update's own, letter for letter, and the boot of `33d99b71` parsed all 128 of
those (its R0k). The other 3 (marked **RR**) are in GATE-revenant-repeater's table, and the boot of `32238adb` parsed that
whole table ("the control alone failed to parse", READ in its readings). They are fed again all the same.

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 2 | `execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=rr,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=rr,distance=..48,limit=1] ~ ~ ~ 90 0` |
| 3 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 4 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 5 | `item replace entity @s armor.chest from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.chest from entity @s weapon.mainhand` — **RR** |
| 6 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 7 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 8 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 9 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 10 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 11 | `item replace entity @s weapon.offhand from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s weapon.offhand from entity @s weapon.mainhand` |
| 12 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 13 | `kill @e[tag=rr,distance=..48]` | `execute if entity @s run kill @e[tag=rr,distance=..48]` |
| 14 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 15 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 16 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 17 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 18 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 19 | `p leave` | `p leave` (ours; from the console its reply is REPORTED, never a parse error) |
| 20 | `rpg critchance -1` | `rpg critchance -1` (ours; from the console its reply is REPORTED, never a parse error) |
| 21 | `rpg enchant active 0 0` | `rpg enchant active 0 0` (ours; from the console its reply is REPORTED, never a parse error) |
| 22 | `rpg enchant candidate 0 soul_bank` | `rpg enchant candidate 0 soul_bank` (ours; from the console its reply is REPORTED, never a parse error) — **RR** |
| 23 | `rpg enchant clear` | `rpg enchant clear` (ours; from the console its reply is REPORTED, never a parse error) |
| 24 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3` (ours; from the console its reply is REPORTED, never a parse error) |
| 25 | `rpg gearscore set 100` | `rpg gearscore set 100` (ours; from the console its reply is REPORTED, never a parse error) |
| 26 | `rpg give iron_chestplate` | `rpg give iron_chestplate` (ours; from the console its reply is REPORTED, never a parse error) — **RR** |
| 27 | `rpg give revenant_repeater` | `rpg give revenant_repeater` (ours; from the console its reply is REPORTED, never a parse error) |
| 28 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels` (ours; from the console its reply is REPORTED, never a parse error) |
| 29 | `rpg souls` | `rpg souls` (ours; from the console its reply is REPORTED, never a parse error) |
| 30 | `rpg souls set 0` | `rpg souls set 0` (ours; from the console its reply is REPORTED, never a parse error) |
| 31 | `rpg souls set 1` | `rpg souls set 1` (ours; from the console its reply is REPORTED, never a parse error) |
| 32 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rr","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rr","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` |
| 33 | `time set 18000` | `execute if entity @s run time set 18000` |
| 34 | `weather clear` | `execute if entity @s run weather clear` |
<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

The pad, the box and the frame are GATE-eighth-update's (READ, `SelfTestPadShape`; the setup's `preflight: "-2 -13 45 13"`). F
is the pad's middle block, his stand, facing east; "(dx, dz)" is the block dx east and dz south of F, the body at its centre.
**No block is placed.** (`GateEighthUpdateRCommandTest.theCoordinateTableNamesTheStandAndTheBody_insideTheBox`.)

| row | his stand | bodies | shot lines and acting radii, against each body | inside |
|---|---|---|---|---|
| BF3R | F (0, 0) | rr (10, 0) | one wisp east along z 0.5, 32.5 at most, stopped by rr (it seeks within 6 blocks of its path; rr is the only body) | yes |

## SAFETY — PLANNED DAMAGE TO BEN: 0.000; THE RISKS, AND WHAT KEEPS EACH OFF HIM

**PLANNED: 0.000.** The row deals him none and needs none. The scenario sends no `damage` command, no `kill @s`, no block, no
lava, no fire, no lightning, no water and no effect (`GateEighthUpdateRCommandTest.safety_oneNoAiZombie_noDamageCommand_noBlock`).

- **rr, the one mob summoned:** NoAI, 10 blocks away. It has no goals: it cannot walk, target or swing. **Price 0.** His hit on
  it sets him as its target, as every hit does (the seat's ruling 2 on the first gate); a NoAI body does nothing with one.
- **The night's own mobs:** `spawn_mobs` and `spawn_phantoms` are false, and the setup removes any zombie, skeleton, spider or
  creeper within 64. **Price 0.**
- **His own shots:** one wisp, east, away from him; no cast of his strikes its caster (READ, `PaperCombatWorld`: "the caster
  never is"). **Price 0.**
- **A fall or a push:** nothing moves him. The return, the aligned tp and `aim` turn him in place on the pad's floor. Fall damage
  is therefore left as the world has it.
- **The armour changes:** a chestplate put on or taken off moves his Defense, not his health. His level is staged at 1, so his
  maximum is 100 until the restore, which raises him back and never lowers him (READ, `SelfTestSnapshot.healthToRestore`).
- **States left on him:** none is given. No haze, no summon, no menu, no mount, no effect.

**HOW THE 0 IS READ:** 0 lines holding `HURT` in the run (C15). The line's name is READ: `SelfTestBlast.hurtLine`, which
`SelfTestDamageTap` writes for every damage change to a player. The control is C15's.

## PART B — THE ROW (AUTO, SURVIVAL, ON THE PAD, TYPED ALONE)

`<name>` is his player name. `SOULS` and `COOLDOWN start` print it; `PLAYERHIT` prints his id. **Lines are read by named fields; a
field not named is not bound.** WITNESS: the server log.

### BF3R — THE REVENANT REPEATER STILL COSTS A SOUL, WITH A SOUL TO SPEND (#692; re-runs BF3, VOID)

Ben, 2026-12-23: *"Revenant Repeater keeps costing 1 soul per shot."*

- **Staging:** from a cleared cooldown, level 1, his armour slots emptied, class ranger; NoAI rr at (10, 0), seeded 5000.000, so no
  hit kills it; the crit charm in his off hand. **An iron chestplate, Defense 16,** given into his empty hand and read there; at
  score 100, its enchants cleared, then Soul Bank III and nothing else; worn; read on him. The Revenant Repeater at score 100, its
  enchants cleared. Then three presses, each aimed at rr one tick before it, each followed by 30 ticks.
- **0. THE CHESTPLATE IS ON HIM:** `HELDID … item=iron_chestplate` before the `item replace` that wears it, then `ARMOR slot=CHEST
  item=iron_chestplate … broken=false`; then `HELDID … item=revenant_repeater`.
- **1. THE STAGING'S OWN WITNESS:** the reply to `rpg souls set 0` reads `SOULS player=<name> current=0 max=30 harvesting=1
  seeded=true`; the reply to `rpg souls set 1` reads `SOULS player=<name> current=1 max=30 harvesting=1 seeded=true`. **If that
  second reply does not read `current=1`, THIS ROW IS VOID AGAIN: say so, and read nothing below as a result.**
- **2. THE FIRST PRESS, AT 0 SOULS, FIRES NOTHING.** The refusal is silent (READ), so **named absences**, from the row's START to the
  reply of `rpg souls set 1`: no `COOLDOWN start … key=revenant_repeater/right_click` and no `PLAYERHIT`. The control is clause 3's
  press, which writes both. That the press was made: one `DRIVE use … item=revenant_repeater`.
- **3. THE SECOND PRESS, AT 1 SOUL, FIRES ONCE AND TAKES IT.** `COOLDOWN start player=<name> key=revenant_repeater/right_click base=16
  reduction=0 ticks=16 kind=weapon …`; **one** `PLAYERHIT` on rr with `source=revenant_repeater/right_click element=undead sent=38.000
  crit=false triggerScore=100`; then `rpg souls` reads `SOULS player=<name> current=0 max=30 harvesting=1 seeded=true`.
  - **Every term:** the weapon's 38 x score 100/100, x (1 + enchant percent 0/100), + class bonus 0, x charge 1, x crit 1 (level 1's
    chance less the charm's 1.0 is below 0). **THE WORN CHESTPLATE MOVES NONE OF THEM (EXECUTED,
    `GateEighthUpdateRNumbersTest.bf3r_theHit_andTheChestplateMovesNoTerm`):** Soul Bank III gives max souls and no other effect, and
    his attack, class, enchant, crit, attack speed and cooldown reduction read the same with it and without. The piece's own Defense
    is a term of damage dealt TO him. READ: the enchant percent is taken from the MAIN HAND only (`DamageEnchantItems`), and one
    piece is no armour set.
- **4. THE THIRD PRESS, AT 0 AGAIN, FIRES NOTHING.** It comes 33 ticks after the second, by the waits, so the 16-tick cooldown is over
  and cannot be what refuses it (EXECUTED: the walk's refusal is for want of a soul). **Named absences,** from clause 3's last reply to
  the row's DONE: no second `COOLDOWN start … key=revenant_repeater/right_click` and no second `PLAYERHIT`. The control: clause 3's
  own two lines. The last `rpg souls` reads `current=0` again. So, over the whole row: three `DRIVE use`, **one** `COOLDOWN start` with
  that key, **one** `PLAYERHIT`.
- **The waits:** 10 blocks at 1.25 a tick is 8 ticks, and a shot lives at most 26 ticks, so 30 ticks after a press any shot it made has
  landed or ended, and no press can answer for another's hit (`GateEighthUpdateRNumbersTest.bf3r_theWaits`).
- **If the rule is deleted:** the first press fires, at 0 souls, and so do the other two (EXECUTED,
  `GateEighthUpdateRNumbersTest.ifTheRuleIsDeleted_theFirstPressFires`).

*(The three clauses' replies, refusals and cooldown line are one walk of this file's own steps through the shipped souls store, cost
and cooldown: `GateEighthUpdateRNumbersTest.bf3r_theRowWalked_onTheShippedContent`.)*

## CC'S CALLS

1. **The chestplate is read twice, in his hand and on him,** which RR2 did not do for the chest slot: the void being re-run was a
   staging no line had shown to have failed.
2. **30 ticks after every press, not BF3's 20:** the shot can live 26, so 20 was not past every shot a press could make.
3. **The chestplate comes off before the last `kill`,** so the row ends on its settle and no reading follows one.
4. **`fall_damage` is not touched:** the first gate turned it off for the Recall's dash, and nothing here moves him.

## THE BOOT'S READINGS

### THE BOOT OF `4087ee38`, 2026-12-25: RUN. BF3R RAN, AND EVERY CLAUSE (0 TO 4) READ THE SAME AS PREDICTED; 0 DAMAGE TO BEN

**Which boot is read: the one of 2026-12-25, booted 00:30 on `4087ee38a50731992d5dc6fda4c39eea6a6041d1`.** An earlier boot of the
same head, on 2026-12-24 at 23:40, read nothing: the server received the first gate's command (EXECUTED by the reader on that
boot's whole log, `boot10\whole-log.txt`: `issued server command: /rpg selftest eighth-update` at line 131, and 0 lines holding
`SELFTEST eighth-update-r`). Ruling R-1, below.

The seat booted it; Ben typed the one command and `/stop`. These readings were written by a helper of the seat, not by the booter.
Above the heading `## THE BOOT'S READINGS` only the status sentence was changed; the other lines there that speak of a run to come
were true until this boot.

**Whose word each claim is.** C1 to C14 are **the seat's record** (`BOOTER-RECORD.md`, kept with the boot's evidence) unless a line
says otherwise. BF3R, C15 and what is marked READER are **READ or EXECUTED by the reader** on the saved log, `final-log.txt` (52030
bytes, 384 lines); every line number below is that file's. In a quoted line `<name>` and `<uuid>` stand for his name and id, a body's
id is cut to its first eight characters, and `…` marks a cut.

#### CARRIED STATE, C1 to C15

- **C1:** approved by the seat from origin; Ben typed "ready" again for this boot (the seat's record).
- **C2:** `gate/eighth-update` `ee469c82`, `gate/eighth-update-r` `4087ee38`, each as diffed; CI green on both heads (READER: read again
  with `gh`, push and pull_request success on each); HEAD equal, status 0 lines.
- **C3:** `crlf.txt`: `control: PASS -- MIXED flagged, CRLF and LF both passed; …`; `swept 3263 files …: 69 LF, 3194 CRLF, 0 MIXED`;
  `CLEAN -- no file in the sweep is mixed.`
- **C4:** `java.exe` 0, `tail` 0.
- **C5:** the baseline log copied, 393771 bytes each. It is the part of the previous boot's log after midnight and holds no `Build:`
  line; that boot's, `[Rpg] Build: 4087ee38`, is in the rolled `run/logs/2026-12-24-2.log.gz`.
- **C6:** a new backup folder, `2026-12-25-pre-eighth-update-r-2`: world 196 files, plugin data 373, copies the same. Profile SHA-256
  `bb4867d2…`, builds `260870da…` (READER: both computed again on the saved copies, equal); `schemaVersion` 6 and 5; `souls` 0,
  `lifetimeXp` 712711. His equipment kept in `equipment-before.txt` (300 lines): four golden pieces, no off hand.
- **C7:** difficulty normal; `advance_time` 0b before and after, the overworld clock's `total_ticks` 25000 before and after (READER, from
  the saved reads); raining before the run, and the restore put `weather=rain` back (line 345).
- **C8:** `./scripts/dev-server.sh --refresh-content`. **C8b:** not needed, not read.
- **C9:** "BOOTING NOW" in its own message, 40 s before the boot command.
- **C10:** start mark 00:27:07.017; deployed jar 00:30:32.304; the log's first line 00:30:33; `Done (7.128s)!` 00:30:39.
- **C11:** R0 read at 00:30:54 with 0 joined, "R0 PASSED" after a second read at 00:30:57; his first `joined the game` 00:32:17
  (READER: line 119, the only one).
- **C12:** he is an operator. READER: his Fire Ranger build on the `RUN CAPTURED` line (133) reads `frag=fragment_ember_cache|-|-|-`: no Soul
  Vessel, so clause 1's `max=30` applies.
- **C13:** READER: line 131, `[00:32:23] <name> issued server command: /rpg selftest eighth-update-r`.
- **C14:** `/stop` 00:32:35 (line 348); `java.exe` 0, the feeder stopped, `tail` 0. **READER, EXECUTED on the before and after reads:** his
  saved equipment identical (300 lines), the same four pieces and no off hand; inventory identical (502 lines); builds
  byte-identical; the profile moved `lastSeenEpochMillis` and `mana` (230.0 to 110.26) and nothing else; food level, exhaustion,
  `Score` and `Health` the same; his recipe book the same 396 recipes, in another order; the world moved `LastPlayed`, `Data.Time`
  and the two weather timers. The restore wrote `mana=230.0` and the save two seconds later `current=110.260`: not traced, as on
  the first gate's boot.
- **C15, READER, EXECUTED over lines 134 (setup START) to 347 (the run's last line):**

  | what | read | the control |
  |---|---|---|
  | `LOOP stopped name=.* dead=false` | 0 | 1 on a made-up line |
  | `REGEN untracked player=` | 0 | 1 on a made-up line |
  | `REGEN unpaid player=` | 0 | 1 on a made-up line |
  | `reached the engine` | 0 | 1 on a made-up line |
  | `HURT` | 0 | 1 on a made-up line; 2 in `run/logs/2026-12-18-1.log.gz` |
  | `NOT-RESTORED` | 0 | 1 on a made-up line |
  | `SELFTEST eighth-update-r ` and `START` | 2 (lines 134 and 202) | it is the control |

  **His armour: SAME.** `SELFTEST RUN CAPTURED armour=4 offhand=0 …` (133), then one `SELFTEST RUN RESTORED … armour=4 offhand=0 …` (345).

#### PART A, R0 (the seat's reads, `r0-output.txt`; the log to line 115)

- **R0c: SAME.** `[Rpg] Build: 4087ee38`, once; tree `87ebd15e47b870e2694cf3199fbdedfd95211997` (READER: the same from `git rev-parse`).
- **R0d: SAME.** 11 pairs EQUAL: the scenario (4750 bytes) and the ten classes.
- **R0e: SAME.** 14 lines, each once; 0 `Skipping malformed`. REPORTED: key item 1; `163 smelting inputs read`; `loaded 0 friendships, 0
  waiting requests, 1 known names`; `/friend registered as [friend, rpg:friend, f, rpg:f]`.
- **R0f: SAME.** One line, `1037 scenarios across 105 gates [melee-cell, …, eighth-update, eighth-update-r]`.
- **R0g: SAME.** The PACK line, and `PACK server=none required=false hash=absent`.
- **R0i: SAME.** 0 of each kind before his join. The controls speak: after his join `COOLDOWN start` 1, `PLAYERHIT` 1, `SOULS player=` 4
  (READER, EXECUTED); the `Refusing` line reads 1.
- **R0k: SAME.** 2 `[Server]` lines, 1 parse reply, the control's `Expected double` (line 99); 0 of our rows a parse error.

#### PART B, BF3R (READER; lines 202, START, to 337, `DONE ticks=170`)

**0. THE CHESTPLATE IS ON HIM: SAME.**
- 261: `HELDID slot=0 item=iron_chestplate offhand=gold_nugget`, before the `item replace` that wears it (272).
- 281: `ARMOR slot=CHEST item=iron_chestplate damage=0 max=0 broken=false`.
- 289: `HELDID slot=0 item=revenant_repeater offhand=gold_nugget`.
- Beside it: his action bar at 287, before any soul was set, reads `⛨ 16` and `☠ 0/30`.

**1. THE STAGING'S OWN WITNESS: SAME. THE ROW IS NOT VOID.**
- 297, the reply to `rpg souls set 0` (296): `SOULS player=<name> current=0 max=30 harvesting=1 seeded=true`.
- 305, the reply to `rpg souls set 1` (304): `SOULS player=<name> current=1 max=30 harvesting=1 seeded=true`.

**2. THE FIRST PRESS, AT 0 SOULS, FIRES NOTHING: SAME.**
- The press was made. 299: `DRIVE use PlayerInteractEvent RIGHT_CLICK_AIR HAND item=revenant_repeater …`.
- **The absences' window, lines 202 to 305:** 0 `COOLDOWN start`, 0 `PLAYERHIT`. **The control:** the same search over lines 305 to 316
  finds one of each (clause 3).

**3. THE SECOND PRESS, AT 1 SOUL, FIRES ONCE AND TAKES IT: SAME.**
- 307: `DRIVE use … item=revenant_repeater …`.
- 308: `COOLDOWN start player=<name> key=revenant_repeater/right_click base=16 reduction=0 ticks=16 kind=weapon tick=2168`.
- 311: `PLAYERHIT caster=<uuid> source=revenant_repeater/right_click target=cbafb491 zombie element=undead sent=38.000 crit=false
  triggerScore=100`. `cbafb491` is rr (243, `MOBSEED cbafb491 zombie gs=100 source=rolled max=5000`).
- 316, the reply to `rpg souls` (315): `SOULS player=<name> current=0 max=30 harvesting=1 seeded=true`.
- **The ticks:** the cooldown line carries `tick=2168`. The `PLAYERHIT` line carries none; the line before it (310, `HOMING hit
  shooter=<name> victim=zombie …`) carries `tick=2176`, 8 ticks after the press, the flight the gate gives.

**4. THE THIRD PRESS, AT 0 AGAIN, FIRES NOTHING: SAME.**
- 319: `DRIVE use … item=revenant_repeater …`.
- **The absences' window, lines 316 to 337:** 0 `COOLDOWN start`, 0 `PLAYERHIT`. **The control:** clause 3's own two lines.
- 325, the reply to the last `rpg souls` (324): `SOULS player=<name> current=0 max=30 harvesting=1 seeded=true`.

**OVER THE ROW (EXECUTED, lines 202 to 337): 3 `DRIVE use`, 1 `COOLDOWN start`, 1 `PLAYERHIT`,** as predicted.

**SAFETY, as executed:** planned 0.000, read 0 (`HURT`, C15). A second witness: from his level 1 staging to the row's end all 15 action
bars read `100/100`; at the end `SELFTEST RUN HEALTH saved=620.000 customHP=620.000/620.000 wrote=620.000` (347).

**WHAT COULD NOT BE READ:**
- **The ticks between the presses.** Only the second press wrote a line with a tick. The file's own waits put the third 33 ticks after it;
  the log shows only its seconds, 00:32:27, 00:32:28 and 00:32:30 for the three presses.
- **Why the first and third presses were refused.** The refusal is silent, as the gate says; the reason (no soul) is the executed walk's,
  not a line's.
- **Whether rr burned.** The run's lines hold no word of burning, but no control for such a line exists, so that 0 is weak. rr stood
  until the row's own `kill` (329, `Killed Zombie` at 331), and no clause reads its health.
- **One line in the row is not the row's:** 278, a `MOBSEED` for a stored drowned 237.75 blocks from his stand.

### THE SEAT'S RULINGS ON THIS BOOT

**R-1.** THE BOOT OF 2026-12-24 (23:40) IS NOT A READING OF THIS GATE. The server received `/rpg selftest eighth-update`,
the first gate's command, and no line of this gate's scenario was written. Nothing is read from that run for either gate:
nobody approved a second run of GATE-eighth-update, its one ask was not answered, and its BF3 is the same void row. R0 of
that boot was as predicted. Ben was unhurt and his saved profile, builds, equipment and inventory were unchanged but for
`lastSeenEpochMillis` and `mana`. (The seat, 2026-12-25.)

**R-2.** THE NIGHT MARGIN IS UNTESTED HERE TOO: the world's `advance_time` read OFF (0b) before and after, so the clock stood
at the setup's 18000 for the whole run. No zombie burned (0 lines). (The seat, 2026-12-25.)
