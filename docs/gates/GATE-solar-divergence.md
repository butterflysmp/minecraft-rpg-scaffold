# GATE — SOLAR DIVERGENCE: THE WINDOW, THE REDUCTION, HIS OWN LAUNCH AND HIS OWN ATTACK, AND ONE ASK (2026-12-17)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of Solar Divergence, Fire Melee's ultimate (the seat's gate brief of 2026-12-17, "SOLAR DIVERGENCE'S ONE GATE"). **Every
prediction below was written before any boot.** No boot without the seat's approval from origin and Ben's own "ready".

**Ben's word on it (2026-12-17, to the seat):** *"The ability is yes but it's not been seen ingame and is likely requiring
polish"*. So this is the first time any of it is seen in a game. The gate binds what the server's lines can show, lets him
use the ability with his own hands, and asks him one thing. Feel and polish come back afterwards as ordinary changes; the
gate does not judge them.

**THE STACK** (each on the one above): `master` `17153337`; #565 `docs/second-update-notes`; #559 `melee/d-ultimate-reads`;
#560 `melee/e-ultimate-groundwork`; #561 `melee/f-window`; #562 `melee/g-launch-float`; #563 `melee/h-solar-divergence`;
this branch, **`gate/solar-divergence`**. It adds this document, its scenario and index line, its two tests and the four
shared tests' counts, and the brief's G4: **the crash's blast names Solar Flare's burst as its visual** (`attack.crash.pulse:
solar_flare_burst`, a dated SEAT PLACEHOLDER, OPEN FOR BEN; until now the blast had no visual at all), and
`content/builds/melee_fire.yml`'s header comment corrected to what the file holds (a comment only). **No other main source,
and no code of any kind (G6 was not needed: RD1's hit is the vanilla `damage` command's, GATE-armor-sets AS18's form).**

The scenario is `paper/src/main/resources/selftest/GATE-solar-divergence.yml`. Tests hold it:
- `GateSolarDivergenceCommandTest`: the queue, the lint (clean), the setup, every row's pick, every body (by vanilla
  `summon`, placed by G1 and probed after), WN1's presses and RD1's hits in order, the two real-hands rows, the only hits
  aimed at him, the one ask, and the parse table.
- `GateSolarDivergenceNumbersTest`: every binding number, EXECUTED on the shipped content and the file's own waits (named
  beside each clause below).

**THE SEAT'S G1 TO G5 (`GATE-wolf-enchants.md`, its section THE FIVE CORRECTIONS) APPLY.** G1: each body is placed on its
exact point one tick after its summon and read by `probe_at` after the placing. G2: a first probe binds only what a number
needs; every VOID clause names the number it protects. G3: **no clause counts ticks**; no bound clause reads a `tick=`
field, and order is the log's. G4 does not arise (no bite). G5: no clause is restated from another gate; first-update's
body, AS18's hit and SF12's pick are cited.

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each clause names its writer.

**GAME MODE.** PART A: no player, no game mode. PART B: SURVIVAL. WN1 and RD1 are AUTO, readings of the server, never of
the client. LF1 and AT1 are REAL HANDS (the seat's per-gate exception: the selftest has no driver for the jump key, and
the launch depends on his client). ASK1 is Ben's own eyes. **SAFETY: PLANNED 1.200** (RD1 alone; see SAFETY).

**HIS LEVEL IS 50, READ** (his dev profile, `run/plugins/Rpg/players/b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`, 402
bytes, SHA-256 `b48f5027ab737de1144f3411efc95f2032e115884fe5d1839c624284d11fc9f0`, `lifetimeXp` 712585, READ 2026-12-17,
after GATE-second-update's boot; `GateSolarDivergenceNumbersTest.him_level50_critChance0_20_defense10_max350`). His crit
chance is 0.20, his Defense at the staged state 10 (his level's alone: armour emptied, accessories cleared, the cell's
fragments empty), his custom maximum 350. **His class as READ: `archetypeId` mage, `elementId` fire.** **His builds file**
(`run/plugins/Rpg/builds/b6ae27e9-….json`, 775 bytes, SHA-256
`ece78d65ec2486cb78307b519524c80bb94c588a5f330c442928e0a245d7658b`, READ 2026-12-17) **holds a SAVED melee/fire cell whose
ultimate is `ultimate_placeholder_melee`**, so a class switch alone would leave Solar Divergence off his Q: every row picks
it on the Build screen (below). The run's snapshot puts his cell and builds back.

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH (the brief's list)

- **Another player's hit being cut** (no second player on the pad): `DamageReductionTest.a2_aMobsHitAndAnotherPlayersHitAreCut`
  and `UltimateReductionWiringTest.a1_theCutReadsSoulBondsSort_andHisLiveReduction`. RD1 reads the MOB sort only.
- **The Storm and the fight's powered kill never being cut:** `DamageReductionTest.a3_theStormIsUncutWhoeverItsDealerIs`
  and `UltimateReductionWiringTest.a3_theStormAndThePoweredKillAloneAreDeclaredEnvironmental_andTheAdapterCarriesTheOriginToTheSeam`
  (exactly two `HitOrigin.DECLARED_ENVIRONMENT` sites in main).
- **Death, quit and disable ending the window and everything it holds:** `UltimateWindowsTest.w3_everyEndClosesTheReductionAndRemovesTheBar`,
  `UltimateWindowTest.anExitEndsItAtOnce`, `UltimateWindowWiringTest.w2_deathAndQuitEndTheWindow` (the stone's death and
  quit hooks and `RpgPlugin.onDisable`), `LaunchControlTest.l7_everyEndOfTheWindowLeavesNothingOnHim`,
  `WindowAttacksTest.theWindowsEndDropsTheAttack`, `UltimateReductionWiringTest.a7_theStateIsClearedOnQuitAndOnDeath`.
- **A teleport, a change of world, a glide and a mount:** the float, `LaunchControlTest.l5_aTeleportEndsTheFloat_andTheLandingStillCounts`,
  `LaunchFlightTest.l5_anInterruptionEndsTheFloat_andTheLandingIsStillRead` and `LaunchWiringTest.l5_theInterruptionsReachTheLaunchWithTheirReasons`
  (teleport, world change, glide); the attack, `WindowAttacksTest.r10_aTeleportWorldChangeOrPassengerEndsItWithNoBlast` and
  `AttackWiringTest.r10_theInterruptionsReachTheAttackWithTheirReasons` (teleport, world change, mount). **A mount during the
  launch or the float (before any attack) has no test and no handler: the float's end reasons are `float_ticks`, `landed`,
  `teleport`, `world_change`, `glide`, `window_end` and `crash` (READ, `LaunchControl`, `LaunchFlight`).** Recorded for the
  seat; no row is written for it.
- **A ceiling:** `LaunchFlightTest.l4_aCeilingBeginsTheFloatEarly`.
- **Jump Boost and a sprint: NO TEST HOLDS EITHER.** READ: `LaunchPhysics`'s javadoc names vanilla's `jumpBoostPower` as a
  term of the jump and the sprint's air speed as an input, and no test in `core/…/ultimate` or `paper/…/ultimate` stages
  either (searched `jump.?boost|sprint`, case-blind, in both test trees: 0 test methods). Recorded for the seat; no row.
- **Water:** the crash coming to rest in water is `WindowAttacksTest.r10_aFallWaterAbsorbsBlastsWhereItStopped`. **A launch
  from water, or a float into water, has no test.** Recorded for the seat; no row.
- **What the client draws** (the bar's look, the launch's feel, the fireball and the blast): ASK1 asks about the bar alone.
  The bar's text and fill are `UltimateWindowTest.w5_theBarsTextAndFill`; its look `UltimateWindowWiringTest.w5_theBarsLook`.

**R2: NOTHING DROPPED.** Every row the brief names is built. LF1 and AT1 are droppable (his hands): one that cannot be read
is recorded UNREAD with its tests (LF1: `LaunchControlTest`, `LaunchFlightTest`, `LaunchPhysicsTest`; AT1:
`WindowAttacksTest`, `AttackWiringTest`, `SolarDivergenceCastTest`).

## THE CLOCK (READ)

- **Every wait is a real wait on his own scheduler** (`SelfTestRun`'s class javadoc), and a row's ticks are the file's own
  waits (`GateSolarDivergenceNumbersTest.clock`).
- **No line a clause binds carries a bound tick.** `WINDOW open`, `WINDOW end` (`UltimateWindows`), `REDUCTION`
  (`DamageReduction.traceLine`), `HURT` (`SelfTestBlast.hurtLine`), `PLAYERHIT` (`TracedHit`), `ATTACK fire`, `ATTACK burst`,
  `CRASH begin`, `CRASH carry_end`, `CRASH end` (`WindowAttacks`) carry no tick. `LAUNCH` carries none; `FLOAT begin` and
  `FLOAT end` carry `t=`, ticks of his flight, REPORTED only. `STRENGTH current=…` (`SelfTestDrivers.strengthLine`),
  `STRENGTH stamp …` (`MeleeStrength.stampLine`) and `COOLDOWN start …` (`CooldownReduction.Start.line`) end in `tick=`,
  never bound. **Order is the log's.** "For the press" means between the row's `DRIVE` line (or, in a real-hands row, its
  first `TELL`) and its `DONE`.

## WHAT BEN TYPES

**PART A needs nothing from Ben, and he is not online for it.**

**PART B: nothing, until "R0 PASSED".** Then:
1. **He logs in and types ONE command:** **`/rpg selftest solar-divergence`**. Its setup takes him to the pad.
2. **WN1 and RD1 run themselves** (about 40 seconds). In RD1 he is hit twice, for a sliver of health each (SAFETY).
3. **At LF1 a line asks him** to press the Ability Stone's ultimate key once, then Space once, and touch nothing until he is
   back on the ground and the next message appears. **At AT1 a line asks him** to do the same, and while in the air to look
   at the three zombies and right-click with the stone, up to three times. Thirty and sixty seconds are given, then ten
   seconds' hands-off.
4. **At ASK1 a gold line asks him:** *"While Solar Divergence was active, did a red bar at the top of your screen show your
   charges and count the seconds down? Answer: yes, or no."* He answers in chat in his own words.
5. Then `/stop`, and nothing else.

What the rows change, and what the run puts back: his inventory (cleared, then the stone), his worn armour and off hand
(emptied in the setup), his accessory slots (cleared), **his Build cell (set to Fire Melee with Solar Divergence on Q;
his cell is mage/fire)**, his Strength, his health (healed); night, clear weather, difficulty normal. The run's snapshot
puts each back.

**What appears on the pad:** four zombies, each NoAI with movement speed 0: r1 (attack damage 0.2, RD1) and a1, a2, a3
(attack damage 0, max health 1000, AT1).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

C1. The seat's approval of this gate from origin; Ben's own "ready".
C2. **The heads:** `git ls-remote --heads origin` for master `17153337`, #565 `docs/second-update-notes` `965a4fd3`, #559
    `melee/d-ultimate-reads` `80283b0e`, #560 `melee/e-ultimate-groundwork` `e8646912`, #561 `melee/f-window` `c2be0b3e`,
    #562 `melee/g-launch-float` `19c2f298`, #563 `melee/h-solar-divergence` `ee5ef139`, and `gate/solar-divergence`, each
    EQUAL to what the seat diffed; CI green on each head by its head commit. `git status --porcelain` prints nothing; `git
    rev-parse HEAD` equals `gate/solar-divergence`'s.
C3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
C4. **No JVM:** the `java.exe` count is 0; `tail` 0.
C5. **R0i's BASELINE, copied before the boot rotates it:** `run/logs/latest.log` to the scratchpad, sizes equal, its
    `[Rpg] Build:` line quoted. **PREDICTED: 168294 bytes, 1220 lines, `Build: 719349ed`** (the boot of GATE-second-update,
    2026-12-17; READ 2026-12-17). **Why it stands for master's own boot:** `git diff --stat 719349ed 17153337 -- core/src/main
    storage/src/main paper/src/main pom.xml core/pom.xml paper/pom.xml storage/pom.xml` prints nothing (EXECUTED 2026-12-17,
    exit 0): `17153337` is that head's squash, with the same main sources. **What this stack moves:** `git diff --stat
    17153337 ee5ef139 --` the same paths prints `44 files changed, 2397 insertions(+), 24 deletions(-)` (EXECUTED
    2026-12-17), the last three lines of which are content (`solar_divergence.yml`, `melee.yml`, `melee_fire.yml`); this
    branch adds G4's two content files and the selftest files. Its count of lines matching `WARN]|Refusing|Skipping|SEVERE`:
    **0** (EXECUTED 2026-12-17 on the whole log; control: `INFO]` 1217). If its Build line is not `719349ed`, find that boot
    in `run/logs/*.gz` by its Build line, and name the file used.
C6. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-solar-divergence`, with file and copy counts. His profile file's bytes, SHA-256,
    `lastSeenEpochMillis` and `lifetimeXp`. **PREDICTED SHA-256 `b48f5027…fc9f0` and `lifetimeXp` 712585**; if either
    differs, his level is re-read (`PlayerLevel.levelFor`) and named before the boot. **His builds file's SHA-256, PREDICTED
    `ece78d65…7658b`**, and its melee/fire cell's `ultimate`, PREDICTED `ultimate_placeholder_melee`, both read again after
    the run (the snapshot's D2 puts the builds back).
C7. The world's saved difficulty, time and weather, before and after.
C8. **REPORTED, not bound:** `mining.dev-pack-on-join` in `run/plugins/Rpg/config.yml`. ASK1 does not depend on the pack:
    the bar is vanilla's boss bar with plain text (`UltimateWindowService.show`, READ). And no `run\rpgfight`.
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
    mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read, its clock time recorded**; his first `joined the game` time beside it.
C12. **Ben types the command, once.** Then `/stop`.
C13. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile file, his builds file and the world read again against the backup; every
    field that moved is named.

## PART A — THE DEV BOOT, NOBODY ONLINE. IF ANY R0 FAILS, STOP

**The R0 clauses GATE-second-update uses, restated for this head, predicted from that gate's readings (the boot of
`719349ed`, 2026-12-17) as moved by #559 to #563 and this branch.**

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)` (the baseline's line, READ again 2026-12-17; no pom changes from `17153337` to this head: the C5
  diff names no pom).
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`.
- **R0c:** `[Rpg] Build: <sha>`, `gate/solar-divergence`'s head, shortened, and the tree it was built from named. Not
  `-dirty`, not `unknown`. **Not predictable before the commit that carries this line; the booter reads it against C2.**
- **R0d, THE JAR'S BYTES** (`unzip -p` of the DEPLOYED jar `run/plugins/rpg-0.1.0-SNAPSHOT.jar`, listed by `ls`, piped to
  `sha256sum`), **PREDICTED EQUAL** in each pair (the figures themselves are read at the boot):
  - `io/github/butterflysmp/rpg/paper/ultimate/AttackService.class` and `paper/target/classes/io/github/butterflysmp/rpg/paper/ultimate/AttackService.class`
    (#563's class; master's jar has no `ultimate` package);
  - `content/abilities/solar_divergence.yml` and the checked-out `paper/src/main/resources/content/abilities/solar_divergence.yml`
    (G4's crash pulse);
  - `selftest/GATE-solar-divergence.yml` and the checked-out `paper/src/main/resources/selftest/GATE-solar-divergence.yml`.
- **R0e, THE CONTENT LINES, ON A DEV BOOT.** The main `Loaded` line, `[Rpg] ` and the timestamp stripped, **EQUAL** to
  `GateSolarDivergenceNumbersTest.MAIN_DEV` (`r0e_theDevOnMainLoadedLine_35Abilities`, executed through
  `LiveLoadedLinesTest`'s own boot with the dev flag ON):
  `Loaded 35 abilities, 67 visuals, 5 statuses, 7 elements, 46 enchants, 28 pools, 8 fragments, 7 aspects, 42 weapons, 1
  shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`.
  **The stack moves ONE figure on it: 34 abilities became 35** (solar_divergence, #563). **Every other line of
  `LiveLoadedLinesTest.LIVE_LINES` EQUAL, but the loot line**, which on a dev boot ends **`; 1 sources
  [dev_example_not_a_drop]`** (`GateSecondUpdateNumbersTest.a1_a3_theDevOnLoadedLines`, unchanged by this stack: only its
  main line moved, #563's own edit). **Reported, not bound:** the `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:`
  and `Catalogue:` lines.
- **A3, THREE LINES, EACH EXACTLY ONCE, and 0 `Refusing` lines for any of them:** the punch's, the spear charge's and the
  world drops' lines, each **word for word as GATE-second-update's A3 bound them and its boot read them** (nothing in this
  stack touches their sources; the C5 diff names none of their files).
- **NO `Refusing ability` LINE** (#560's B1: an ability costing Strength outside a melee pool is refused at load).
  Predicted 0: `SolarDivergenceContentTest` loads the shipped file with no warning, and the shipped pools offer it only in
  melee_fire.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 849 scenarios across 98 gates [melee-cell, …,
  second-update, solar-divergence]`: 844 across 97 before it, plus this gate's 5 rows (`SelfTestScenariosTest`, executed).
- **R0g, THE PACK ON A DEV SERVER:** `[Rpg] PACK file=pack/rpg-pack.zip sha1=382ea14fc7708d369098c1f8b902b1c74f0febef
  bytes=31826` (`GateSolarDivergenceNumbersTest.r0g_thePackLine`, executed through `PackBytes.fromJar`; no resourcepack
  file moved in the stack); `[Rpg] PACK server=none required=false hash=absent`; **0** `[Rpg]` WARNING lines beginning `PACK`.
- **R0h, CONTENT ON A DEV SERVER:** **0** `CONTENT ` lines, and no `plugins/Rpg/content/.shipped` after the boot.
- **R0i, NAMED ABSENCES, read before his join, against C5's BASELINE:** **0** lines matching `WARN]|Refusing|Skipping|SEVERE`
  (the baseline's count is 0, so every such line is one master's own boot does not print); **0** stack traces naming our
  package; **0** `PLAYERHIT`, **0** `WINDOW`, **0** `REDUCTION`, **0** `HURT` lines. **This is a prediction no test executes:
  only the boot reads whether #559 to #563's new wiring logs anything at enable.**
- **R0j:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT**: every command of the table below fed to the console as
  written there, IN THE TABLE'S ORDER, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row
  (33 console lines between the brackets, 35 in all). **PREDICTED, by COUNT:** 2 `[Server]` lines; **exactly 1 parse
  reply** after `Done`, the control's (`Expected double`); **0** of the 4 rows of ours (`build`, `rpg heal 1000000`, `rpg
  mana refill`, `rpg strength set 100`) a parse error. Their replies are REPORTED (refusals of the console: `Players
  only.`, `Run this as a player.` and their like), not bound. **From the console nothing under the guard executes, so
  `damage @s …` hurts nobody.**
  **New to any boot (14, marked in the table):** vanilla `damage @s 0.2 minecraft:mob_attack by @e[tag=r1,distance=..16,limit=1]`
  (AS18's form with a distance bound and a new tag), the four summons (first-update's body with new tags, offsets and
  attribute values), the five placings and the four kills with new tags.
  **No row may be dropped for a parse error but LF1 and AT1** (droppable): a parse error on `kill @e[tag=a1,…]`, a2's or
  a3's, their summons, placings or AT1's stand makes AT1 NOT RUN, recorded UNREAD with its tests, and Ben is told the
  command that leaves it out (`solar-divergence.WN1.RD1.LF1.ASK1`). **A parse error on any form WN1 or RD1 sends is an R0
  failure: STOP, no row runs, Ben is told not to log in.**
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (32), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-solar-divergence.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 32 (28 vanilla, 4 ours;
`GateSolarDivergenceCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 32). The table is in
that sort's order. "NEW TO ANY BOOT" means no other scenario file in this tree sends the string (`comm -23` against all 97
others, 1338 strings, EXECUTED 2026-12-17).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `build` | `build` (ours; from the console: never a parse error) |
| 2 | `damage @s 0.2 minecraft:mob_attack by @e[tag=r1,distance=..16,limit=1]` | `execute if entity @s run damage @s 0.2 minecraft:mob_attack by @e[tag=r1,distance=..16,limit=1]` — **NEW TO ANY BOOT** |
| 3 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 4 | `execute align xz positioned ~12.5 ~ ~-1.5 run tp @e[tag=a1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~12.5 ~ ~-1.5 run tp @e[tag=a1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 5 | `execute align xz positioned ~12.5 ~ ~0.5 run tp @e[tag=a2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~12.5 ~ ~0.5 run tp @e[tag=a2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 6 | `execute align xz positioned ~12.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~12.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 7 | `execute align xz positioned ~12.5 ~ ~2.5 run tp @e[tag=a3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~12.5 ~ ~2.5 run tp @e[tag=a3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 8 | `execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=r1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=r1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 9 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 10 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 11 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 12 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 13 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 14 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 15 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 16 | `kill @e[tag=a1,distance=..64]` | `execute if entity @s run kill @e[tag=a1,distance=..64]` — **NEW TO ANY BOOT** |
| 17 | `kill @e[tag=a2,distance=..64]` | `execute if entity @s run kill @e[tag=a2,distance=..64]` — **NEW TO ANY BOOT** |
| 18 | `kill @e[tag=a3,distance=..64]` | `execute if entity @s run kill @e[tag=a3,distance=..64]` — **NEW TO ANY BOOT** |
| 19 | `kill @e[tag=r1,distance=..16]` | `execute if entity @s run kill @e[tag=r1,distance=..16]` — **NEW TO ANY BOOT** |
| 20 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 21 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 22 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 23 | `rpg heal 1000000` | `rpg heal 1000000` (ours; from the console: never a parse error) |
| 24 | `rpg mana refill` | `rpg mana refill` (ours; from the console: never a parse error) |
| 25 | `rpg strength set 100` | `rpg strength set 100` (ours; from the console: never a parse error) |
| 26 | `summon zombie ~12 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~12 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 27 | `summon zombie ~12 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~12 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 28 | `summon zombie ~12 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~12 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 29 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.2},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.2},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 30 | `time set 18000` | `execute if entity @s run time set 18000` |
| 31 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 32 | `weather clear` | `execute if entity @s run weather clear` |

<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

The pad's preflighted box is `-2 -13 45 13` (the setup's `preflight`: the pad's whole interior, dx -2 to 45, dz -13 to 13,
`SelfTestPadShape`). The pad's floor is at Y 200, its air and rim reach 4 above it, and **nothing is built above** (READ,
`SelfTestPadShape`: `RIM_HEIGHT` 4, `kindAt` returns no cell above it). F is his stand after `execute align xz positioned
~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`; S is AT1's after `execute align xz positioned ~12.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`.

| what | where | inside the box and the pad interior |
|---|---|---|
| his stand, WN1, RD1, LF1 | F | yes |
| r1 (RD1) | F + (3, 0, 0) | yes |
| his stand, AT1 | S = F + (12, 0, 0) | yes |
| a1, a2, a3 (AT1) | S + (12, 0, -2), S + (12, 0, 0), S + (12, 0, 2) = F + (24, 0, -2 to 2) | yes |
| his launch over F or S (LF1, AT1) | up to 8 blocks above his feet, his head 9.8 (`LaunchPhysics.apexBlocks`, 8.000) | the column is READ before each tell: `probe_blocks: "AIR 0 0 0 0 10 0"` |
| the fireball's reach (AT1, ACTS on hostile mobs by radius 5) | up to 20 blocks from his eye along his look | **CANNOT FIT THE PAD: FOR THE SEAT** (below) |
| the crash's blast (AT1, ACTS on hostile mobs by radius 8) | at his feet where he comes to rest | **as the fireball's, for the seat** |

**THE OPEN SKY (the brief):** each real-hands row reads his column, from his feet block up 10 more, before its tell:
**`BLOCKS AIR count=11 box=0 0 0 0 10 0`** (`SelfTestDrivers.probeBlocks`, READ). The launch's apex puts his head below the
11th block (`GateSolarDivergenceNumbersTest.lf1_at1_hisColumnIsAirToTheApex`: floor(8.000 + 1.8) = 9, so blocks 0 to 10
cover it). A count below 11 makes that row VOID (it protects LF1's apex and the 0-HURT clause: a block over his head ends
the rise, `LaunchFlightTest.l4_aCeilingBeginsTheFloatEarly`).

**THE REACH THAT CANNOT FIT (gate-rows, THE PAD RULES: "the seat rules it for that gate").** A 20-block fireball from the
apex over S can burst beyond the pad's rim (west of dx -2 only if he turns round; beyond dz ±13 if he looks to the side;
above the rim if he looks up), and the crash then carries him to that point (`WindowAttacks`, READ: toward the burst at
1.5 blocks a tick, his feet where he comes to rest). **What follows off the pad is read, not tested:** a crash whose carry
ends in the air over the void below the pad leaves him falling from Y 200 or more, and the safe landing armed for the
crash (`armLanding`) is the only thing between that fall and its damage (`melee-ultimate-reads.md` Q4: the mark "clears
early if the fall distance returns to 0 mid-air"). The tell aims him at three bodies 12 ahead of S, inside the pad, and S is
12 east of F so the pad runs 14 blocks behind him. **The seat rules this before any boot** (SAFETY, below).

The bursts and the blast strike hostile mobs only, never a player (`solar_divergence.yml`'s header, READ: by Solar
Flare's own path). Every kill is bounded to a row's tag (`distance=..16`; a1 to a3 `..64`, since he may have moved) or to
`selftest`.

## SAFETY — PLANNED 1.200 (RD1), AND ONE FIGURE OUTSIDE THE SUM FOR THE SEAT

**THE PLANNED SUM (S-1, S-3): 1.200**, every term EXECUTED in `GateSolarDivergenceNumbersTest.safety_thePlannedSum_1_200`
with RD1's exact inputs, at the pad's WORST score and his WORST Defense:
- **The control's hit:** r1's attack attribute 0.2 (parsed from RD1's summon), seeded by `MobScaling.attackDamage(0.2, false,
  true, 100)` = **1.000** (vanilla x 5 x score/100; READ, `MobNameplateManager.seed`; priced from that seed by
  `RpgListeners.onMobMeleeAttack`, AS18's reading `HURT before=0.010` for an attribute of 0.002). **The pad's worst score is
  100: the overworld's at every distance** (READ, `DimensionGearScore`, OVERWORLD 100; executed at distance 0 and 1000000).
  Through `Defense.applyDefense(1.000, 0)` = 1.000.
- **The window's hit:** the same 1.000, cut by melee.yml's 0.80 (the real pool loader) to **0.200**; through Defense 0,
  0.200.
- **Sum: 1.200, at most 12.000** (the brief's cap). At his staged Defense 10: 0.909 + 0.182. RD1's two `damage` commands are
  the only commands in the gate aimed at him (`GateSolarDivergenceCommandTest.safety_onlyRd1AimsAtHim_oneAskLast`); no `rpg
  damage`, no `kill @s`. Every other body is NoAI with attack damage 0.

**OUTSIDE THE PLANNED SUM, FOR THE SEAT TO RULE BEFORE ANY BOOT (the brief):**
- **ONE UNABSORBED FALL FROM THE LAUNCH'S APEX** (the failure case of LF1 and AT1 if a safe landing did not hold), EXECUTED
  in `GateSolarDivergenceNumbersTest.safety_oneUnabsorbedFallFromTheApex`: the apex 8.000 blocks (`LaunchPhysics.apexBlocks`
  of the shipped launch); vanilla's fall rule `floor(fall + 1e-6 - 3)` (READ, javap of the 26.3 server jar,
  `LivingEntity.calculateFallDamage` and `calculateFallPower`; `SummonLeap.fallDamage`) = **5**; rerouted as a FALL by
  `RerouteDamagePrice.of` (no mob source; his bar puppeted, so 5 x 350 / 20) = **87.500**; through his Defense 10, 79.545.
- **THE TELLS ASK FOR UP TO FOUR LAUNCHES** (LF1 one; AT1 up to three). Four unabsorbed falls: **350.000 at Defense 0, his
  whole maximum** (318.182 at Defense 10). The 0-HURT clauses of LF1 and AT1 are what read whether the landings held.
- **THE OFF-PAD CRASH** (THE COORDINATE TABLE): a fall from the pad's height is not priced here, because no figure from the
  apex bounds it; it is the same safe-landing mark's to absorb.

## PART B — THE ROWS. BEN ONLINE, SURVIVAL

**Writers (READ):** `drop: selected` is `SelfTestDrivers`' drop of the held item (`DRIVE drop HumanEntity#dropItem(false)
item=stone …`), the stone's ultimate key; `swing: HAND` is a synthetic `PlayerArmSwingEvent` (`DRIVE swing
PlayerArmSwingEvent HAND item=stone`), the stone's Left. The cast goes through `StoneCaster.cast`: **the window's takeover
first** (`WindowTakeover.decide`: closed, PASS; open, SWALLOW every input but a right click that may fire), then the
loadout. A window cast is spent and its cooldown started by `AbilityService.cast`, then `UltimateWindowService.open`.
`probe_strength` writes `STRENGTH current=<c> max=<m> tick=<t>`; `probe` writes `PROBE tag=<t> <uuid> <type>
customHP=<c>/<m> …`; `probe_at` writes `AT tag=<t> <uuid> x=… y=… z=…`; `expect_cell` writes `CELL class=<c> element=<e>`
and stops the row unless it reads the cell named.

**THE PICK, EVERY ROW BUT ASK1** (SF12's clicks, GATE-solar-flare-3, with Melee and Solar Divergence): `/build`, Class,
Melee, Element, Fire, `Q: `, Solar Divergence, close, each 3 ticks apart; then **`CELL class=melee element=fire`** (a row
whose CELL reads otherwise does not run: VOID, protecting every line below). The witness that his Q is Solar Divergence is
the `WINDOW open … ability=solar_divergence` line.

**Every row begins from a cleared cooldown** (`clear_state`; the ultimate's 7200 ticks would otherwise refuse every row
after WN1).

### WN1 — THE WINDOW. AUTO, SURVIVAL

**Staging:** back to the stand; clear inventory, state and accessories; the pick; his stand F facing +x; the stone, held;
20 ticks; `rpg mana refill` (so the Left could cast Sunder if the takeover were not there); `rpg strength set 100`; 2 ticks;
`probe_strength`; the view one tick before; **`drop: selected` (the cast)**; 5 ticks; `probe_strength`; the view; **`swing:
HAND`**; 5 ticks; the view; **`drop: selected` (a second ultimate press)**; 240 ticks.

**Bound:**
- **WN1a:** exactly **1** `WINDOW open player=BaronVonYeetus ability=solar_divergence charges=3` in the row
  (`UltimateWindows.open`, READ; `GateSolarDivergenceNumbersTest.wn1_theWindowLines_charges3_andItEndsAtItsDuration`).
- **WN1b, THE 70 STRENGTH:** the probe before the cast reads **`STRENGTH current=100.000 max=100.000`**, the probe after it
  **`STRENGTH current=30.000 max=100.000`** (`wn1_strength100_then30`, on the plugin's own Strength constants and the
  file's waits: the probe is 5 ticks after the spend, inside the 100-tick idle a spend starts, so no regeneration lands
  between; CONTROL, the cost deleted: 100.000).
- **WN1c:** exactly **1** `COOLDOWN start player=BaronVonYeetus key=solar_divergence base=7200 reduction=0 ticks=7200
  kind=ultimate tick=…` in the row (`CooldownReduction.Start.line`; `wn1_theCooldownLine_7200_unreduced`).
- **WN1d, THE TAKEOVER SWALLOWS, NAMED ABSENCES** between the row's `DRIVE swing` and its `DONE`: **0** `COOLDOWN start`
  lines (what a Left that cast Sunder would write, or a second cast); **0** `WINDOW open` lines; **0** `REPLY actionbar`
  lines containing ` -- ready in ` or ` -- needs ` (what a refused press writes: `StoneNotice.onCooldown` and
  `notEnoughMana`, READ). **What it reads if the takeover is deleted:** the Left casts Sunder (`COOLDOWN start …
  key=sunder …`) or is refused for mana (` -- needs `), and the second Q is refused on its cooldown (`Solar Divergence --
  ready in …`). The stats bar's own action-bar lines (`StatsBarSystem`) are neither, and are not counted.
- **WN1e:** exactly **1** `WINDOW end player=BaronVonYeetus ability=solar_divergence charges=3 reason=duration` in the row,
  after WN1a (`UltimateWindows`, READ; the window ends on its 200th tick, and the file waits 252 after the cast, `wn1_theWindowLines_charges3_andItEndsAtItsDuration`).

### RD1 — THE REDUCTION, THE GATE'S SAFETY ROW. AUTO, SURVIVAL

**Staging:** back to the stand; clear inventory, state and accessories; the pick; the stone, held; `rpg heal 1000000`; 20
ticks; his stand F; **r1** at F + (3, 0, 0), NoAI, attack damage 0.2, placed by G1; 40 ticks; `probe`, `probe_at`; **THE
CONTROL HIT, no window open:** `damage @s 0.2 minecraft:mob_attack by @e[tag=r1,distance=..16,limit=1]` (AS18's form,
READ: vanilla's `mob_attack` from a living non-player reaches `RpgListeners.onMobMeleeAttack` as ENTITY_ATTACK, priced from
r1's seed, and through `ShieldExchange` to `BukkitCombatant.applyNow`, where `SoulBond.classify` sorts it MOB); 40 ticks;
heal; `rpg strength set 100`; 2 ticks; the view; **`drop: selected` (the window)**; 5 ticks; **THE SAME HIT, the window
open**; 40 ticks; heal; 200 ticks (the window ends); r1 killed.

**Bound** (`GateSolarDivergenceNumbersTest.rd1_theReductionLine_andBothHurtLines`; the clock, `rd1_theClock_…`):
- **RD1a, THE CONTROL:** after the first `CMD damage` and before the `DRIVE drop`: exactly **1** `HURT before=1.000
  after=0.909 defense=10.000 dealer=<r1's uuid> dealerType=zombie`, and **0** `REDUCTION` lines.
- **RD1b:** exactly **1** `WINDOW open player=BaronVonYeetus ability=solar_divergence charges=3` after the `DRIVE drop`.
- **RD1c, THE CUT:** after the second `CMD damage`: exactly **1** `REDUCTION victim=BaronVonYeetus source=mob in=1.000
  out=0.200` (`DamageReduction.traceLine`; `SoulBond.Source.MOB.token()` is `mob`), and exactly **1** `HURT before=0.200
  after=0.182 defense=10.000 dealer=<r1's uuid> dealerType=zombie` after it.
- **RD1d:** exactly **1** `WINDOW end player=BaronVonYeetus ability=solar_divergence charges=3 reason=duration` after RD1c.
- **What it reads if the cut is deleted:** RD1c's `REDUCTION` line is absent and its `HURT` reads `before=1.000`, the
  control's figure. **What it reads if the window never opened:** RD1b is absent, and RD1c reads as RD1a.
- **VOID** if r1's first `PROBE … customHP=` is not its maximum, or its `AT` line is not on F + (3, 0, 0) (each protects
  that r1 is the dealer RD1a and RD1c name).
- **REPORTED:** the `MOBHIT` lines the trace writes for each hit; the two `damage` commands' replies.

### LF1 — HIS OWN LAUNCH AND FLOAT. REAL HANDS (the seat's per-gate exception), SURVIVAL. DROPPABLE

**Staging:** back to the stand; clear inventory, state and accessories; the pick; his stand F; the stone, held; heal;
Strength 100; 20 ticks; **`probe_blocks: "AIR 0 0 0 0 10 0"`** (THE OPEN SKY); **`tell`**: *"Your turn now. Press the
Ability Stone's ultimate key once. Then press Space once and let go. Touch nothing until you are back on the ground and the
next message appears."*; 600 ticks; **`tell`**: *"Hands off now. The next part begins in about ten seconds."*; 220 ticks
(longer than the window, so a cast at the last moment has ended before AT1).

**Bound, FOR EACH line logged after the first `TELL`** (`GateSolarDivergenceNumbersTest.lf1_theLaunchAndTheFloat`, the
shipped launch: 8 blocks, 30 ticks, sink 2, steer 2):
- **LF1a:** every `LAUNCH player=BaronVonYeetus …` reads **`strength=1.1848 apex_ticks=14 charges=3`** (`LaunchControl`'s
  own format: `strength=%.4f apex_ticks=%d charges=%d`; `LaunchPlan.of`).
- **LF1b:** every `FLOAT begin player=BaronVonYeetus …` reads **`gravity=0.00386 air_drag=2.968 ticks=30`** (`%.5f`,
  `%.3f`, `%d`). **Its `t=` is REPORTED, never bound:** 14 means the whole rise was seen; a lower figure is a ceiling or
  packet jitter, a finding for the seat, not a failed clause.
- **LF1c:** every `FLOAT end player=BaronVonYeetus …`: its `reason=` and `float_ticks=` are REPORTED.
- **LF1d:** **0** `HURT` lines in the row (the launch's own fall is absorbed by its safe landing). One appearing is a failed
  clause.
- **REPORTED:** `WINDOW open` and `WINDOW end` (its `reason=`), `COOLDOWN start`.
- **PRE-RULED:** no `LAUNCH` line at all is UNREAD (his hands, or his client never sent the jump input), not failed. A second
  cast or a second jump is not a failure; every line it logs is held to the same clauses. **VOID** if the `BLOCKS AIR`
  line reads a count other than 11 (it protects LF1a's apex and LF1d).

### AT1 — HIS OWN ATTACK. REAL HANDS (the same exception), SURVIVAL. DROPPABLE

**Staging:** back to the stand; clear inventory, state and accessories; the pick; the stone, held; heal; Strength 100; 20
ticks; **his stand S = F + (12, 0, 0)**; **a1, a2, a3** at S + (12, 0, -2), S + (12, 0, 0), S + (12, 0, 2), NoAI, attack
damage 0, movement speed 0, max health 1000 (seeded 5000), placed by G1; 40 ticks; `probe` and `probe_at` of each;
`probe_blocks: "AIR 0 0 0 0 10 0"`; **`tell`**: *"Your turn now. Three zombies stand 12 blocks in front of you. Press the
Ability Stone's ultimate key once. Then press Space once: you are thrown up. While you are in the air, look at the zombies
and right-click with the stone: a fireball flies at them, and you crash down where it lands. You may do that up to three
times, pressing Space again from the ground each time. Then take your hands off until the next message."*; 1200 ticks;
`probe` of each (reach 64); **`tell`**: *"Hands off now. The last part begins in about ten seconds."*; 220 ticks; each
killed. **Reach:** from the apex over S, his eye is 15.380 blocks from a body's feet (`at1_theBodiesAreInsideTheFireballsReachFromTheApex`,
INFERRED eye height 1.62), inside the fireball's 20. **The bodies outlive three attacks that all crit on all three**
(2760 of 5000, `at1_theBodiesOutliveThreeCritAttacks`); Scorch's ticks are REPORTED.

**THE SUM FOR EVERY HIT** (gate-rows, *A DAMAGE PREDICTION NAMES EVERY TERM*; READ, `EffectApplier`'s Damage arm):
`sent = dealt(hitBase(scaledDamage(amount, triggerScore), enchant%, class), chargeScale, crit)`. amount 200 (the burst) or
260 (the blast); **triggerScore 100** (`CastExecutor.commit` reads the held item's score; the stone carries none and
`GearScore.orAbsent` gives 100; an empty hand the same); enchant% 0 (no weapon in hand); class 0 (accessories cleared, no
class weapon); chargeScale 1.0 (`Caster.of`); no level term (removed 2026-12-12). **Crit: his 0.20, rolled on each cast's
snapshot (`BukkitCombatant.snapshot`), so the crit's figure is the second allowed reading.**

**Bound, FOR EACH line logged after the first `TELL`** (`at1_theAttackLines`, `at1_theBurst200or400_theBlast260or520`):
- **AT1a:** the `ATTACK fire player=BaronVonYeetus …` lines read **`range=20.0`**, and their `charges=` read **2, then 1,
  then 0**, in the log's order (the charges left after each fire).
- **AT1b:** every `ATTACK burst player=BaronVonYeetus cause=<c> at=…`: `cause` is one of **`mob`, `block`, `range`** (READ,
  `CastExecutor.fireBursting`); `at=` is REPORTED.
- **AT1c:** every `CRASH begin player=BaronVonYeetus …` reads **`speed=1.50`**; `from=`, `to=`, `dist=` and `bound=` are
  REPORTED.
- **AT1d:** every `CRASH carry_end` and `CRASH end` line: `reason=` and `blast=` are REPORTED. **Every `CRASH end …
  blast=true` is IMMEDIATELY PRECEDED by a `STRENGTH stamp player=BaronVonYeetus weapon=solar_divergence:blast …` line;
  every `ATTACK burst` line is IMMEDIATELY FOLLOWED by one with `weapon=solar_divergence:burst`** (READ, `WindowAttacks`:
  the blast, then `restamp("blast")`, then the `CRASH end` trace; the `ATTACK burst` trace, then `restamp("burst")`). Their
  `value=` and `tick=` are REPORTED.
- **AT1e, THE HITS:** every `PLAYERHIT caster=<his uuid> source=solar_divergence target=<a1, a2 or a3's uuid> zombie
  element=fire` reads **`sent=200.000 crit=false`** or **`sent=400.000 crit=true`**, `triggerScore=100`; every one with
  `source=solar_divergence_crash` reads **`sent=260.000 crit=false`** or **`sent=520.000 crit=true`**, `triggerScore=100`.
  **REPORTED:** the `DOTTICK <uuid> zombie status=scorch …` lines (Scorch follows by the fire element; `DotTick`, READ), and
  the `SOLAR_DIVERGENCE_CRASH` pulse lines (`PulseLine`).
- **AT1f:** if three `ATTACK fire` lines are logged: exactly **1** `WINDOW end player=BaronVonYeetus
  ability=solar_divergence charges=0 reason=charges_spent`. Otherwise the `WINDOW end` line's fields are REPORTED.
- **AT1g:** **0** `HURT` lines in the row.
- **PRE-RULED:** no `ATTACK fire` line at all is UNREAD, not failed. A fireball that hits no zombie is not a failure: its
  hit clauses are UNREAD. **VOID** as LF1, on its own `BLOCKS AIR` line; and VOID for AT1e if a body's first `PROBE … customHP=`
  is not its maximum (it protects that the bodies are the ones staged).

### ASK1 — THE ONE ASK, BEN'S OWN EYES, LAST

`ask: "1 3600 words …"`, the seat's words: *"While Solar Divergence was active, did a red bar at the top of your screen
show your charges and count the seconds down? Answer: yes, or no."* His answer is recorded verbatim. The bar is a vanilla
boss bar, red (`bar_color: red`, a SEAT PLACEHOLDER of 2026-12-15), its text `<left>/<charges> Charges   <s>s`
(`UltimateWindow.barText`, READ), re-sent every second tick.

## SEAT PLACEHOLDERS AND CC'S CALLS

- **SEAT PLACEHOLDER 2026-12-17, OPEN FOR BEN (G4):** the crash's blast shows **Solar Flare's burst**
  (`attack.crash.pulse: solar_flare_burst`). Until this branch the blast had no visual at all.
- **CC'S CALL, the pick in every row:** his saved melee/fire cell names `ultimate_placeholder_melee` (READ, his builds
  file), so `class: melee` would leave the placeholder on Q; each row picks Solar Divergence on the Build screen, SF12's way.
- **CC'S CALL, WN1b's instrument:** `probe_strength` before and 5 ticks after the cast, inside the 100-tick idle a spend
  starts, so the second read is the spend alone (executed); the alternative, a line that states the spend, does not exist
  (no Strength spend line is written for a cast).
- **CC'S CALL, WN1d's named kinds:** `COOLDOWN start`, `WINDOW open`, and action-bar replies carrying a refusal's own text;
  a bare "0 `REPLY actionbar`" would be red on the stats bar's own lines.
- **CC'S CALL, RD1's amount:** attack damage 0.2, so 1.000 and 0.200, the two HURT figures five times apart; and the hits
  40 ticks apart (vanilla's i-frames are 20).
- **CC'S CALL, AT1's stand:** S = F + (12, 0, 0), so the pad runs 14 blocks behind him rather than 2, and the bodies 12
  ahead of S (24 from F). Their health 1000 (seeded 5000), so no attack kills one.
- **CC'S CALL, the hands-off tells:** each real-hands row ends with a second tell and 220 ticks, longer than the window, so a
  cast at the first wait's last tick has ended before the next row's pick.
- **CC'S CALL, the open sky:** `probe_blocks` of his column, 11 blocks from his feet, as a VOID condition; the pad itself
  guarantees air only to 4 above its floor.
- **FOR THE SEAT, NOT CALLED HERE:** the unabsorbed-fall figure and the off-pad crash (SAFETY); a mount during the float,
  Jump Boost, a sprint and a launch from water, which no test holds (UNREAD).

## THE BOOT'S READINGS

*(Empty. The gate is NOT RUN.)*
