# GATE — THE SECOND UPDATE: HEAVY SHOTS, PIERCING, THE SLINGSHOT'S WEAR, A COOLDOWN LINE, THE PIGLIN BELT, NO KNOCK-OFF, THE LOOT, HIS OWN SPEAR, AND ONE ASK (2026-12-15)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of the second update (the seat's gate brief of 2026-12-15, "THE SECOND UPDATE'S ONE GATE", and its Amendment 1, the same
day). **Every prediction below was written before any boot.** No boot without the seat's approval from origin and Ben's
own "ready".

**THE STACK** (each on the one above): `master` `9e1b9125`; #539 `docs/first-update-notes`; #540 `ranger/a-gilded`; #541
`ranger/b-pierce-and-wear`; #542 `hud/a-notice-holds`; #543 `hud/b-cooldown-lines`; #544 `acc/a-piglin-belt`; #545
`hud/c-strength-colour`; #546 `pack/a-fire-icon`; #547 `pack/b-gilded-bow-skin`; #548 `pack/c-gilded-crossbow-skin`; #549
`pack/d-fire-flame-art`; #550 `pack/e-slingshot-rest`; #551 `melee/a-spear-reads`; #552 `melee/b-spears`; #553
`ench/b-lunge`; #554 `melee/c-spear-charge`; #555 `summon/a-no-knock-off`; #556 `loot/a-reads`; #557 `loot/b-world-drops`;
this branch, **`gate/second-update`**. It adds this document, its scenario and index line, its two tests, the four shared
tests' counts, D1's lines in `docs/PLAYTEST.md`, and **X1, the one piece of code: the dev-only `rpg loot force on|off`**
(`WorldDropService`'s switch, `LootDevCommand`'s node, `RpgPlugin`'s one argument; `WorldDropForceTest`, and
`WorldDropWiringSignatureTest`'s three hook pins re-pinned under M5a). PART A is the one boot every LIGHT PR in the stack
owes.

The scenario is `paper/src/main/resources/selftest/GATE-second-update.yml`. Tests hold it:
- `GateSecondUpdateCommandTest`: the queue, the lint (clean), the setup, every body (first-update's, by vanilla `summon`,
  placed by G1 and probed after), each row's own hand, SW1's, CL1's, KO1's, LT1's and LT2's order, the two real-hands rows,
  nothing aimed at him, the one ask, and the parse table.
- `GateSecondUpdateNumbersTest`: every binding number, EXECUTED on the shipped content and the file's own waits (named
  beside each clause below). `WorldDropForceTest`: the switch, and LT1's and LT2's WORLDDROP lines through their writer.

**THE SEAT'S G1 TO G5 (`GATE-wolf-enchants.md`, its section THE FIVE CORRECTIONS) APPLY.** G1: each body is placed on its
exact point one tick after its summon and read by `probe_at` after the placing. G2: a first probe binds only what a number
needs; every VOID clause names the number it protects. G3: **no clause counts ticks**; no line a row binds carries a
`tick=` that is bound (CL1's `until - start` is the length the code wrote in one line, M2), and order is the log's. G4 does
not arise (no bite). G5: no clause is restated from another gate; first-update's body and wolf-enchants' mount are cited.

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each clause names its writer.

**GAME MODE.** PART A: no player, no game mode. PART B: SURVIVAL. HS1 to LT2 and FI1 are AUTO, readings of the server,
never of the client. SJ1 and SC1 are REAL HANDS (the seat's per-gate exception). ASK1 is Ben's own eyes. **SAFETY: 0.000.**

**HIS LEVEL IS 50, READ** (his dev profile, `run/plugins/Rpg/players/b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`, SHA-256
`19021c245f0af1796abe740103ab99b601641c30f098c6622cf8a67f01e0be20`, `lifetimeXp` 712580, 2026-12-15;
`GateSecondUpdateNumbersTest.hisLevelIs50_andHisCritChanceIs0_20`). **His class as READ: `archetypeId` mage, `elementId`
fire.** His crit chance is 0.20, so **every weapon hit has TWO allowed readings: the plain figure with `crit=false`, or the
crit's with `crit=true`. Any other amount is a failed clause for the seat.**

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH (the seat's R5)

- **The chest and barter hooks in play** (#557): held by `WorldDropWiringSignatureTest` (each hook's exact line, the
  player rule) and `WorldDropServiceTest`. LT1 lands through the command, LT2 through the REAL death hook.
- **The furnace guard** (#541): held by `FuelGuardTest`.
- **The 1.5 s notices and the live countdown on a client** (#542, #543): held by `ActionBarHoldsTest`, `CooldownLineTest`
  and `ActionBarNoticesTest`. CL1 reads the server's hold-end line, never what the client draws.
- **The Strength colour** (#545): held by `StrengthBarTextTest`.
- **The three skins and the slingshot's picture** (#547, #548, #550): held by `GildedWeaponsContentTest` (the pack's sha1)
  `BowModelsTest` and `WeaponModelsPackTest`.
- **Lunge's throw and its costs** (#553): held by `LungeContentTest`, `CarriedVanillaLungeTest` and `VanillaLungeWiringSignatureTest`.
- **A spear mob's charge against a rider** (#552, #555): held by `SummonNoKnockOffTest` and `NoKnockOffWiringTest`.
- **The bow's and crossbow's new numbers in play, the Gilded weapons' numbers in play** (#540): held by
  `GildedWeaponsContentTest` and `TrueTooltipsConsistencyTest`. HS1 and PI1 read the crossbow at 37 in play.

**R2: NOTHING DROPPED.** Every row the brief names is built. SW1, CL1, KO1, SJ1 and SC1 stay droppable: if one cannot be
read it is recorded UNREAD with its test (SW1: `SlingshotDurabilityTest`; CL1: `CooldownLineTest`; KO1: `SummonNoKnockOffTest`;
SJ1, SC1: `SpearJabTest`, `SpearChargeTest`, `SpearWiringSignatureTest`).

## THE CLOCK (READ)

- **Every wait is a real wait on his own scheduler** (`SelfTestRun`'s class javadoc), and a row's ticks are the file's own
  waits (`GateSecondUpdateNumbersTest.ticksOf`).
- **`PLAYERHIT` carries no tick.** READ, `TracedHit.line`: `PLAYERHIT caster=… source=… target=<uuid> <type> element=…
  sent=… crit=… triggerScore=…`. "For the press" means **between the row's press line (`DRIVE use`, `DRIVE attack`, or for
  a real-hands row its `TELL`) and its `DONE`. Its order is the log's.**
- **`WORLDDROP` carries no tick.** READ, `WorldDropService.traceLine`: `WORLDDROP kind=… key=… item=… player=… found=…
  chance=…`, written once per landed rule with trace on (the setup's).
- **A `REPLY` line carries no tick.** READ, `SelfTestRun`: `REPLY "<plain text>" [<colours>]`. **P-R1:** a reply belongs to
  the earliest unanswered command whose text it answers.

## WHAT BEN TYPES

**PART A needs nothing from Ben, and he is not online for it.**

**PART B: nothing, until "R0 PASSED".** Then:
1. **He logs in and types ONE command:** **`/rpg selftest second-update`**. Its setup takes him to the pad. **If his client
   asks about the server's resource pack when he joins, he accepts it** (Amendment 2's F6).
   **If R0k reads a parse error on a form only a droppable row sends (R4), CC tells him instead the command that leaves
   that row out** (`second-update.` and the other rows' names, dot-separated, in order).
2. **At SJ1 a line asks him to left-click a zombie ONCE with the spear**, with a full attack bar. **At SC1 a line asks him
   to hold right click and sprint into a zombie at the far end of the pad.** Thirty and sixty seconds are given.
3. **At ASK1 a gold line asks him:** *"A moment ago your Flint Staff hit a zombie. Did the damage number show your flame in
   front of it? Answer: flame, or box."* He answers in chat in his own words.
4. Then `/stop`, and nothing else.

What the rows change, and what the run puts back: his inventory (cleared, then given weapons and items of ours, nuggets and
loot), his worn armour and off hand (emptied in SW1 and LT1), his accessory slots (cleared), his class (set to mage, which
it is), his mount (KO1); night, clear weather, difficulty normal. The run's snapshot puts each back. **Nothing aims a hit
at him** (SAFETY).

**What appears on the pad:** zombies, one skeleton and one stray, each NoAI, attack damage 0 and movement speed 0; his Bone
Whistle wolf in KO1, killed at its end.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

C1. The seat's approval of this gate from origin; Ben's own "ready".
C2. **The heads:** `git ls-remote --heads origin` for master, #539 to #557 and `gate/second-update`, each EQUAL to what the
    seat diffed; CI green on each head by its head commit. `git status --porcelain` prints nothing; `git rev-parse HEAD`
    equals `gate/second-update`'s.
C3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
C4. **No JVM:** the `java.exe` count is 0; `tail` 0.
C5. **A4's BASELINE, copied before the boot rotates it:** `run/logs/latest.log` (65425 bytes on 2026-12-15) to the
    scratchpad, sizes equal, its `[Rpg] Build:` line quoted. **PREDICTED: `Build: aa370c79`** (the boot of
    GATE-first-update, 2026-12-12). Why it stands for master's own boot: `git diff --stat aa370c79 9e1b9125 -- core/src/main
    storage/src/main paper/src/main pom.xml core/pom.xml paper/pom.xml storage/pom.xml` prints nothing (executed 2026-12-15;
    the control `git diff --stat 9e1b9125 HEAD -- paper/src/main` prints 105 files). Its count of lines matching
    `WARN]|Refusing|Skipping|SEVERE`: **0** (executed 2026-12-15 on the whole log). If its Build line is not `aa370c79`,
    find that boot in `run/logs/*.gz` by its Build line, and name the file used.
C6. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-second-update`, with file and copy counts. His profile file's bytes, SHA-256,
    `lastSeenEpochMillis` and `lifetimeXp`. **PREDICTED SHA-256 `19021c24…e0be20` and `lifetimeXp` 712580**; if either
    differs, his level is re-read (`PlayerLevel.levelFor`) and named before the boot.
C7. The world's saved difficulty, time and weather, before and after.
C8. **BOUND (Amendment 2's F6):** `mining.dev-pack-on-join` in `run/plugins/Rpg/config.yml` READ and quoted, **PREDICTED
    `true`** (GATE-first-update's reading; line 12, `  dev-pack-on-join: true`, under `mining:`, READ again 2026-12-15).
    **IF IT IS NOT `true`: STOP BEFORE THE BOOT and report;** ASK1 cannot be answered by a client without the pack. CC does
    not change Ben's config. And no `run\rpgfight`.
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
    mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read, its clock time recorded**; his first `joined the game` time beside it.
C12. **Ben types the command, once.** Then `/stop`.
C13. **THE FORCE SWITCH IS OFF AT THE END (the brief's LT2).** The LAST `WORLDDROP force=` line of the whole log reads
    **`WORLDDROP force=off`**. It is off at every boot regardless (a new service per `onEnable`, `WorldDropForceTest.
    aNewServiceIsOff`); this is read so that no hook rolled forced after LT2.
C14. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile file and the world read again against the backup; every field that moved
    is named.

## PART A — THE DEV BOOT, NOBODY ONLINE (the brief's A1 to A5). IF ANY R0 FAILS, STOP

**A1, the R0 clauses GATE-first-update uses, restated for this head.**

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)` (the baseline's line; no pom changes from `9e1b9125` to this head).
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`.
- **R0c:** `[Rpg] Build: <sha>`, `gate/second-update`'s head, shortened, and the tree it was built from named. Not
  `-dirty`, not `unknown`.
- **R0d, THE JAR'S BYTES** (`unzip -p` of the DEPLOYED jar `run/plugins/rpg-0.1.0-SNAPSHOT.jar`, listed by `ls`, piped to
  `sha256sum`), **PREDICTED EQUAL** in each pair:
  - `io/github/butterflysmp/rpg/paper/loot/WorldDropService.class` and `paper/target/classes/io/github/butterflysmp/rpg/paper/loot/WorldDropService.class`
    (X1's switch; master's jar has no such class);
  - `selftest/GATE-second-update.yml` and the checked-out `paper/src/main/resources/selftest/GATE-second-update.yml`.
- **R0e, THE CONTENT LINES, ON A DEV BOOT.** The main `Loaded` line, `[Rpg] ` and the timestamp stripped, **EQUAL** to
  `GateSecondUpdateNumbersTest.MAIN_DEV` (`a1_a3_theDevOnLoadedLines`, executed 2026-12-15 through
  `LiveLoadedLinesTest`'s own boot with the dev flag ON):
  `Loaded 34 abilities, 67 visuals, 5 statuses, 7 elements, 46 enchants, 28 pools, 8 fragments, 7 aspects, 42 weapons, 1
  shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`.
  **Every other line of `LiveLoadedLinesTest.LIVE_LINES` EQUAL, but the loot line (RN1)**, which on a dev boot ends
  **`; 1 sources [dev_example_not_a_drop]`** (the same test: exactly two lines move with the flag, this and the main line).
  **Reported, not bound:** the `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and `Catalogue:` lines.
- **A3, THREE LINES, EACH EXACTLY ONCE, and 0 `Refusing` lines for any of them:**
  - `[Rpg] Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in hand` (the same test);
  - `[Rpg] Loaded spear charge: one full-bar jab at 6.00 blocks a second of closing speed, never more than 3.00 jabs; one
    jab on a part of a multi-part body` (the same test);
  - `[Rpg] Loaded world drops 'drops': 15 rules for 15 sources [barter, chest:bastion_bridge, chest:bastion_hoglin_stable,
    chest:bastion_other, chest:bastion_treasure, chest:buried_treasure, chest:desert_pyramid, chest:end_city_treasure,
    chest:shipwreck_map, chest:shipwreck_supply, chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library,
    mob_death:piglin_brute, mob_death:skeleton]` (`WorldDropContentTest.theShippedFileIsTheSeatsFifteenRules`, executed
    2026-12-15).
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 844 scenarios across 97 gates [melee-cell, …,
  first-update, second-update]`: 832 across 96 before it, plus this gate's 12 rows (`SelfTestScenariosTest`, executed).
- **A2 = R0g, THE PACK ON A DEV SERVER:** `[Rpg] PACK file=pack/rpg-pack.zip sha1=382ea14fc7708d369098c1f8b902b1c74f0febef
  bytes=31826` (`GateSecondUpdateNumbersTest.a2_thePackLine`, executed 2026-12-15 through `PackBytes.fromJar` and
  `PackBytes.line`; the same sha1 as `GildedWeaponsContentTest.PACK_SHA1`); `[Rpg] PACK server=none required=false
  hash=absent`; **0** `[Rpg]` WARNING lines beginning `PACK`.
- **R0h, CONTENT ON A DEV SERVER:** **0** `CONTENT ` lines, and no `plugins/Rpg/content/.shipped` after the boot.
- **R0i = A4, NAMED ABSENCES, read before his join, against C5's BASELINE:** **0** lines matching
  `WARN]|Refusing|Skipping|SEVERE` (the baseline's count is 0, so every such line is one master's own boot does not
  print); **0** stack traces naming our package; **0** `PLAYERHIT` lines; **0** `WORLDDROP kind=` lines.
- **R0j:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0k = A5, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT**: every command of the table below fed to the
  console as written there, IN THE TABLE'S ORDER, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the
  CONTROL row (77 console lines between the brackets, 79 in all). **PREDICTED, by COUNT:** 2 `[Server]` lines; **exactly 1
  parse reply** after `Done`, the control's (`Expected double`); **0** of the 29 `rpg` rows a parse error; **exactly 2**
  `[Rpg] WORLDDROP force=` lines, **`force=on` then `force=off`** (rows 58 and 59: from the console the force pair is not
  refused, it runs; `WorldDropService.force`, READ: any sender the dev node admits). The other 27 `rpg` rows' replies are
  REPORTED (refusals of the console: `Players only.`, `Run this as a player.`, `Only a player can land loot: it is minted
  for him.` and their like), not bound.
  **New to any boot (37, marked in the table):** our forms `rpg loot force on`, `rpg loot force off` (X1) and `rpg loot
  land chest desert_pyramid` (#557), `rpg mobdamage 990`, `rpg durability repair 1`, `rpg enchant candidate 0 heavy_shots`,
  `rpg enchant candidate 0 piercing`, `rpg gearscore set 350`, `rpg gearscore set 400`, `rpg give iron_spear`; vanilla
  `ride @s dismount`, the wolf's kill box, the summons (first-update's body with new tags; the skeleton's and stray's with
  `DeathLootTable:"minecraft:empty"`, a new key in the grammar every parsed summon's `id:"minecraft:…"` already uses), and
  the placings and kills with new tags.
  **R4, AS THE BRIEF RULES IT:** a parse error on a form ONLY a droppable row sends makes that row NOT RUN, recorded UNREAD
  with its test (R2), and Ben is told the command that leaves it out: `ride @s dismount` and the wolf's kill box (KO1);
  `rpg durability repair 1` and `item replace entity @s hotbar.3 with minecraft:iron_nugget 3` (SW1); `rpg give
  iron_spear`, `j1`'s and `c1`'s summons, placings and kills (SJ1, SC1). **A parse error on any form LT1, LT2, HS1, PI1, PB1
  or FI1 sends is an R0 failure: STOP, no row runs, Ben is told not to log in.** (CC'S CALLS: those rows may not be
  dropped, and three of their forms cannot have been parsed before, X1's own among them.)
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (76), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-second-update.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 76 (47 vanilla, 29 `rpg`;
`GateSecondUpdateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 76). The table is in
that sort's order **except rows 58 and 59, `force on` before `force off`**, so the console leaves the switch off. "NEW TO
ANY BOOT" means no other scenario file in this tree sends the string (`comm -23` against all 96 others, 1301 strings).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 2 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=k1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=k1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 3 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=k2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=k2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 4 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` |
| 5 | `execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=j1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=j1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 6 | `execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=q1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=q1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 7 | `execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=f1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=f1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 8 | `execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=h1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=h1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 9 | `execute align xz positioned ~40.5 ~ ~0.5 run tp @e[tag=c1,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~40.5 ~ ~0.5 run tp @e[tag=c1,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 10 | `execute align xz positioned ~5.5 ~ ~0.5 run tp @e[tag=q2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~5.5 ~ ~0.5 run tp @e[tag=q2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 11 | `execute align xz positioned ~7.5 ~ ~0.5 run tp @e[tag=q3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~7.5 ~ ~0.5 run tp @e[tag=q3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 12 | `execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:item,dx=5,dy=3,dz=4]` | `execute if entity @s run execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:item,dx=5,dy=3,dz=4]` |
| 13 | `execute positioned ~-2 ~-1 ~-4 run kill @e[type=minecraft:wolf,dx=8,dy=4,dz=8]` | `execute if entity @s run execute positioned ~-2 ~-1 ~-4 run kill @e[type=minecraft:wolf,dx=8,dy=4,dz=8]` — **NEW TO ANY BOOT** |
| 14 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 15 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 16 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 17 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 18 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 19 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 20 | `item replace entity @s hotbar.3 with minecraft:iron_nugget 3` | `execute if entity @s run item replace entity @s hotbar.3 with minecraft:iron_nugget 3` |
| 21 | `item replace entity @s inventory.0 from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s inventory.0 from entity @s weapon.mainhand` |
| 22 | `item replace entity @s inventory.1 from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s inventory.1 from entity @s weapon.mainhand` |
| 23 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 24 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 25 | `kill @e[tag=c1,distance=..48]` | `execute if entity @s run kill @e[tag=c1,distance=..48]` — **NEW TO ANY BOOT** |
| 26 | `kill @e[tag=f1,distance=..16]` | `execute if entity @s run kill @e[tag=f1,distance=..16]` — **NEW TO ANY BOOT** |
| 27 | `kill @e[tag=h1,distance=..16]` | `execute if entity @s run kill @e[tag=h1,distance=..16]` — **NEW TO ANY BOOT** |
| 28 | `kill @e[tag=j1,distance=..16]` | `execute if entity @s run kill @e[tag=j1,distance=..16]` — **NEW TO ANY BOOT** |
| 29 | `kill @e[tag=q1,distance=..16]` | `execute if entity @s run kill @e[tag=q1,distance=..16]` — **NEW TO ANY BOOT** |
| 30 | `kill @e[tag=q2,distance=..16]` | `execute if entity @s run kill @e[tag=q2,distance=..16]` — **NEW TO ANY BOOT** |
| 31 | `kill @e[tag=q3,distance=..16]` | `execute if entity @s run kill @e[tag=q3,distance=..16]` — **NEW TO ANY BOOT** |
| 32 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 33 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 34 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 35 | `ride @s dismount` | `execute if entity @s run ride @s dismount` — **NEW TO ANY BOOT** |
| 36 | `rpg durability damage 1` | `rpg durability damage 1` (from the console: never a parse error) |
| 37 | `rpg durability repair 1` | `rpg durability repair 1` (from the console: never a parse error) — **NEW TO ANY BOOT** |
| 38 | `rpg enchant active 0 0` | `rpg enchant active 0 0` (from the console: never a parse error) |
| 39 | `rpg enchant candidate 0 heavy_shots` | `rpg enchant candidate 0 heavy_shots` (from the console: never a parse error) — **NEW TO ANY BOOT** |
| 40 | `rpg enchant candidate 0 piercing` | `rpg enchant candidate 0 piercing` (from the console: never a parse error) — **NEW TO ANY BOOT** |
| 41 | `rpg enchant clear` | `rpg enchant clear` (from the console: never a parse error) |
| 42 | `rpg enchant level 0 0 1` | `rpg enchant level 0 0 1` (from the console: never a parse error) |
| 43 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3` (from the console: never a parse error) |
| 44 | `rpg enchant show` | `rpg enchant show` (from the console: never a parse error) |
| 45 | `rpg gearscore set 100` | `rpg gearscore set 100` (from the console: never a parse error) |
| 46 | `rpg gearscore set 350` | `rpg gearscore set 350` (from the console: never a parse error) — **NEW TO ANY BOOT** |
| 47 | `rpg gearscore set 400` | `rpg gearscore set 400` (from the console: never a parse error) — **NEW TO ANY BOOT** |
| 48 | `rpg gearscore show` | `rpg gearscore show` (from the console: never a parse error) |
| 49 | `rpg give bone_whistle` | `rpg give bone_whistle` (from the console: never a parse error) |
| 50 | `rpg give clump_of_gold` | `rpg give clump_of_gold` (from the console: never a parse error) |
| 51 | `rpg give crossbow` | `rpg give crossbow` (from the console: never a parse error) |
| 52 | `rpg give flint_staff` | `rpg give flint_staff` (from the console: never a parse error) |
| 53 | `rpg give iron_chestplate` | `rpg give iron_chestplate` (from the console: never a parse error) |
| 54 | `rpg give iron_spear` | `rpg give iron_spear` (from the console: never a parse error) — **NEW TO ANY BOOT** |
| 55 | `rpg give iron_sword` | `rpg give iron_sword` (from the console: never a parse error) |
| 56 | `rpg give lapis_staff` | `rpg give lapis_staff` (from the console: never a parse error) |
| 57 | `rpg give slingshot` | `rpg give slingshot` (from the console: never a parse error) |
| 58 | `rpg loot force on` | `rpg loot force on` (from the console: never a parse error) — **NEW TO ANY BOOT** |
| 59 | `rpg loot force off` | `rpg loot force off` (from the console: never a parse error) — **NEW TO ANY BOOT** |
| 60 | `rpg loot land chest desert_pyramid` | `rpg loot land chest desert_pyramid` (from the console: never a parse error) — **NEW TO ANY BOOT** |
| 61 | `rpg mana refill` | `rpg mana refill` (from the console: never a parse error) |
| 62 | `rpg maxsummons reset` | `rpg maxsummons reset` (from the console: never a parse error) |
| 63 | `rpg mobdamage 990` | `rpg mobdamage 990` (from the console: never a parse error) — **NEW TO ANY BOOT** |
| 64 | `rpg rounds 1` | `rpg rounds 1` (from the console: never a parse error) |
| 65 | `summon skeleton ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,DeathLootTable:"minecraft:empty",Tags:["k1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon skeleton ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,DeathLootTable:"minecraft:empty",Tags:["k1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 66 | `summon stray ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,DeathLootTable:"minecraft:empty",Tags:["k2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon stray ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,DeathLootTable:"minecraft:empty",Tags:["k2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 67 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 68 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 69 | `summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["f1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["f1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 70 | `summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["h1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["h1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 71 | `summon zombie ~40 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~40 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 72 | `summon zombie ~5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 73 | `summon zombie ~7 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q3","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~7 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q3","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 74 | `time set 18000` | `execute if entity @s run time set 18000` |
| 75 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 76 | `weather clear` | `execute if entity @s run weather clear` |

<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

The pad's preflighted box is `-2 -4 42 4` (dx from -2 to 42, dz from -4 to 4; the setup's `preflight`), inside the pad's
interior (dx -2 to 45, dz -13 to 13, `SelfTestPadShape`). F is his stand after `execute align xz positioned ~0.5 ~ ~0.5 run
tp @s ~ ~ ~ -90 0`, taken before each body.

| what | where | inside the box and the pad interior |
|---|---|---|
| his stand, every row | F | yes |
| k1, k2 (LT2); the wolf, placed (KO1) | F + (2, 0, 0) | yes |
| q1 (PI1), j1 (SJ1) | F + (3, 0, 0) | yes |
| h1 (HS1), f1 (FI1) | F + (4, 0, 0) | yes |
| q2, q3 (PI1) | F + (5, 0, 0), F + (7, 0, 0) | yes |
| c1 (SC1), and his run to it | F + (40, 0, 0); the run F to F + (40, 0, 0) | yes |
| LT2's item kill (ACTS) | dx -1..4, dy -1..2, dz -2..2 from his block | yes |
| KO1's wolf kill (ACTS) | dx -2..6, dy -1..3, dz -4..4 from his block | yes |

NoAI: no body moves under a hit's push but by its knockback (the crossbow's 0.1), which binds nothing. Every other kill is
bounded to a row's tag (`distance=..16`, c1's `..48`) or to `selftest`. **The reach of a press is not a term** (R3): no
clause binds where he or a body stands; each `AT` line and each `PROBE … d=` is REPORTED. **SC1's clear run** (the brief's
measurement): 40 blocks east from F to c1, on the pad's floor, with air at feet and head the whole way (the preflight reads
it; `GateSecondUpdateNumbersTest.sc1_thePadsClearRunIs40_insideTheInterior`). The closing speed a charge needs to log at
all is vanilla's floor, **4.6 blocks a second** (the iron spear's `min_relative_speed` 4.6f, READ in `SpearChargeTest`
K3); a sprint is above it.

## SAFETY — 0.000

Nothing aims a hit at him: no `damage @s`, no `rpg damage`, no `kill @s`
(`GateSecondUpdateCommandTest.safety_nothingAimsAtHim_oneAskLast`). Every body is NoAI, with attack damage 0. The wolf is
his own summon.

## PART B — THE ROWS. BEN ONLINE, SURVIVAL

**Writers (READ):** `use` is `SelfTestDrivers`' synthetic right-click (`DRIVE use …`); `attack` is `Player#attack`
(`DRIVE attack Player#attack target=<uuid> <type> d=… charge=… attack_damage=…`); `release: 12` winds and lets go of the
slingshot (`DRIVE release …`). A landed weapon hit writes `PLAYERHIT` (`PaperCombatWorld.traceHit`). `probe` writes `PROBE
tag=<t> <uuid> <type> customHP=<c>/<m> …`; `probe_at` writes `AT tag=<t> <uuid> x=… y=… z=…`; `probe_held` writes
`HELDID slot=<n> item=<id> offhand=<id>`; `dump: held` writes `HELD <id> <MATERIAL> x<n> name="<plain>" [<colours>] lore=…`;
`probe_entities: "<type> <r>"` writes `ENTITIES <TYPE> count=… radius=… dying=… types=[<material> x<n>, …]`; `probe_ride`
writes `RIDEPROBE weapon=… body=… vehicle=… passengers=… tick=…`.

**Every crit figure is the crit rule's own** (`Crit.multiplier` at his 0.20, a draw that misses and one that lands;
`GateSecondUpdateNumbersTest.twoReadings`). Every row with a press clears his cooldowns first (`clear_state`), so each
press begins from a cleared cooldown.

### HS1 — HEAVY SHOTS (#540). AUTO, SURVIVAL

**Staging:** clear inventory, state and accessories; `rpg give crossbow`, held; `rpg enchant clear`, Heavy Shots in slot 0
at level 3, active; score 100; `rpg rounds 1` (one round in its own magazine); `rpg enchant show` and `probe_held`
(REPORTED). His stand F facing +x; h1 at F + (4, 0, 0), placed by G1; 40 ticks; `probe`, `probe_at`; the view set one tick
before the press; `use`; 20 ticks; `probe`.

**Bound:**
- **HS1a:** `HELDID … item=crossbow`.
- **HS1b:** exactly **1** `PLAYERHIT caster=<his uuid> source=… target=<h1's uuid> zombie element=kinetic sent=49.000
  crit=false …` **or** `… sent=98.000 crit=true …` after the row's `DRIVE use`
  (`GateSecondUpdateNumbersTest.hs1_heavyShotsIII_theBoltSends49_or98`: (37 + 12) x 100/100, no class term, a crossbow's
  force 1).
- **HS1c:** h1's second `customHP` less its first equals HS1b's `sent`.
**VOID** if h1's first `customHP` is not its maximum (it protects HS1c's drop).

### PI1 — PIERCING (#541). AUTO, SURVIVAL

**Staging:** as HS1, with Piercing at level 1 in slot 0; q1, q2, q3 at F + (3, 0, 0), (5, 0, 0), (7, 0, 0), each placed by
G1, on his line of fire; one bolt.

**Bound:**
- **PI1a:** exactly **2** `PLAYERHIT` lines after the row's `DRIVE use`: one on q1's uuid, one on q2's; **the same `sent=`
  and the same `crit=` on both**: `sent=37.000 crit=false` or `sent=74.000 crit=true`
  (`GateSecondUpdateNumbersTest.pi1_piercingI_twoBodies_each37_or74`: one body after the first; one crit roll per cast,
  frozen in the caster's snapshot).
- **PI1b:** **0** `PLAYERHIT` lines on q3's uuid; q3's second `customHP` EQUAL to its first.
**VOID** if any body's first `customHP` is not its maximum (it protects PI1a's drops, reported beside it).

### SW1 — THE SLINGSHOT WEARS (#541, M3). AUTO, SURVIVAL. DROPPABLE (R2)

**Staging:** clear inventory and state; `rpg give slingshot`, held; `rpg enchant clear` (no Unbreaking); off hand emptied;
three iron nuggets in hotbar slot 3 (GATE-slingshot-r2 SL6R's forms); `probe_held`, `probe_items: iron_nugget`; `rpg
durability repair 1`; the view set; `release: 12`; 10 ticks; `probe_held`, `probe_items: iron_nugget`; `rpg durability
damage 1`.

**Bound** (the reply's writer: `RpgCommand`'s durability node, READ, `"%d/%d uses left (damage %d)%s"`):
- **SW1a:** the reply to `rpg durability repair 1` reads **`384/384 uses left (damage 0)`**.
- **SW1b:** the reply to `rpg durability damage 1` reads **`382/384 uses left (damage 2)`**: the shot wore 1. **`383/384 …
  (damage 1)` is a failed clause** (the shot wore nothing)
  (`GateSecondUpdateNumbersTest.sw1_384_andOneShotWearsOne_theTwoReplies`: its own 384; level 0 always consumes; the
  command's own +1).
- **SW1c, the control that a shot was taken:** the second `probe_items: iron_nugget` count is the first's less 1. Whether
  the shot hits anything is not bound.

### CL1 — A COOLDOWN LINE'S HOLD (#543, M2). AUTO, SURVIVAL. DROPPABLE (R2)

**Staging:** clear inventory and state; `rpg give lapis_staff`, held; no enchant; score 100; mana refilled; the view set;
`use` (Lapis Beam casts); the view set again; `use` two ticks after the first (on its 24-tick cooldown); 40 ticks.

**Bound** (writer: `StatsBarSystem` on a hold's end, `ActionBarHolds.endLine`, READ: `HUD hold-end player=%s reason=%s
start=%d until=%d tick=%d`; the hold made by `WeaponCooldownNotice.onCooldown` through `ActionBarHolds.holdCountdown`,
whose `until` is `start + CooldownLine.holdTicks(remaining)`, fixed when it is made):
- **CL1a:** exactly **1** `HUD hold-end player=<his name> reason=weapon_cooldown …` line after the second `DRIVE use`, and in
  it **`until − start` is at least 1 and at most 10** (`GateSecondUpdateNumbersTest.cl1_theHoldIsAtMost10_atEveryRemaining`:
  22 remain at the second press, 10 held; every remaining from 1 to 24 holds 1 to 10). **NOT bound:** its `tick=`, and when
  it appears.
- **CL1b:** **0** `REPLY` lines that are chat after the second `DRIVE use`, read as GATE-first-update read a missing
  `REPLY`. (An action-bar copy, `REPLY actionbar …`, is the notice itself and is REPORTED.)

### PB1 — THE PIGLIN BELT'S NAME (#544). AUTO, SURVIVAL

**Staging:** clear inventory and state; an empty hand; `rpg give clump_of_gold`, which lands in it; `probe_held`; `dump:
held`.

**Bound:**
- **PB1a:** `HELDID … item=clump_of_gold`.
- **PB1b:** `HELD clump_of_gold RAW_GOLD x1 name="Piglin Belt" …`: the name's plain text is **`Piglin Belt`**
  (`GateSecondUpdateNumbersTest.pb1_theShippedNameIsPiglinBelt`). Its colours and lore are REPORTED.

### KO1 — NO KNOCK-OFF (#555). AUTO, SURVIVAL. DROPPABLE (R2)

**Staging:** GATE-wolf-enchants' prelude (`GateRideableWolfRCommandTest.PRELUDE`) without its level line (his level stays
50): clear inventory, state and accessories; class mage; `rpg maxsummons reset`; `rpg give bone_whistle`, held; score 100;
mana refilled; his stand; `use` calls the wolf; the wolf placed at F + (2, 0, 0); `probe_ride`. Then wolf-enchants' mount:
an empty hand, a `tell`, the view set, `mount: bone_whistle`, `probe_ride`. Then **`ride @s dismount`, sent as him**;
`probe_ride`; then his Shift, driven (`sneak: "on"`, `sneak: "off"`); `probe_ride`; the wolf killed inside the box.

**Bound** (writers: `SummonTrace.rideRefused`, READ: `RIDE dismount-refused rider=%s body=%s summon=%s tick=%d`;
`SummonTrace`'s dismount line, `RIDE dismount rider=… body=… reason=sneak tick=…`):
- **KO1a:** the `RIDEPROBE` after `mount` shows him on the wolf (`vehicle=` the wolf's uuid).
- **KO1b:** exactly **1** `RIDE dismount-refused rider=<his uuid> …` after `CMD /ride @s dismount`, and the next
  `RIDEPROBE` still shows him on the wolf.
- **KO1c:** after the Shift, exactly **1** `RIDE dismount … reason=sneak …`, and the last `RIDEPROBE` shows no vehicle: our
  own means are allowed.
**NOT bound:** any `tick=` on these lines.

### LT1 — THE LOOT'S MINT (#557, M1). AUTO, SURVIVAL

**Staging:** clear inventory and state; his armour and off hand emptied; an Iron Sword stamped 400 copied to storage slot 9
(`inventory.0`) and an Iron Chestplate stamped 350 to slot 10 (`inventory.1`), the hand emptied after each (GATE-first-update
GS1's forms); `probe_inventory: iron_sword`, `probe_items: iron_chestplate`, `probe_armor`, `probe_held`; **`rpg gearscore
show`** (the band); **`rpg loot land chest desert_pyramid`**; `probe_inventory: soul_knife`, `probe_items: lapis_lazuli`;
`hold: soul_knife`, `probe_held`, `rpg gearscore show`; `hold: mana_necklace`, `probe_held`, `rpg gearscore show`.

**Bound** (writers: `GearScoreDevCommand.show`, READ; `WorldDropService.landForCommand` and `traceLine`, READ):
- **LT1a, the seats:** the first show's replies read `Seats: [0, 350, 0, 0, 400] …`, `Gear Score: 150  over 5 seats` and
  **`Next drop rolls in: 145..165 …`** (`GateSecondUpdateNumbersTest.lt1_theSeatsAre150_theBand145to165`).
- **LT1b, the land:** the reply `Landed 2 at chest desert_pyramid.` and, after `CMD /rpg loot land chest desert_pyramid`,
  exactly these **2** `WORLDDROP` lines, in this order (`WorldDropForceTest.theGatesWorldDropLines`, executed):
  `WORLDDROP kind=chest key=desert_pyramid item=soul_knife player=<his name> found=command chance=0.2` and
  `WORLDDROP kind=chest key=desert_pyramid item=mana_necklace player=<his name> found=command chance=0.2`.
- **LT1c, the knife is stamped:** `HELDID … item=soul_knife`, and the show's `Held: <n>` with **n from 145 to 165**.
- **LT1d, THE NECKLACE IS NOT, BY RULE (Ruling A4):** `HELDID … item=mana_necklace`, and the show's line reads **`Held: no
  stamp (reads 100)`**, the form `GearScoreDevCommand.show` prints for an unstamped item (READ). Executed both halves:
  `GateSecondUpdateNumbersTest.lt1_theKnifeCarriesAScore_theNecklaceDoesNot_byRuleA4`, through
  `GearScore.carriesScore(GearItems.gearClassOf(def), declaredUnscored(def))`, the call the mint makes. This is the gate's
  proof that an accessory from the world is minted unscored BY RULE, not by a missing player.
- **LT1e:** `INVENTORY soul_knife` reports 1; the `lapis_lazuli` probe reports 1 (the necklace's material).
**VOID** if LT1a's band is not 145..165 (it protects LT1c's bound).

### LT2 — THE REAL DEATH HOOK, FORCED (#557, M4, X1). AUTO, SURVIVAL

**Staging:** back to the stand; clear inventory, state and accessories; `rpg give iron_sword`, held; no enchant; score 100;
**`rpg loot force on`**. **The bodies (M4e):** each summoned by vanilla `summon` (`summon skeleton …`, `summon stray …`),
which writes no `mob_id` of ours (only `MobSpawner.stampCustom` does, READ); first-update's body without `IsBaby` and with
`DeathLootTable:"minecraft:empty"`, so vanilla's own drop is nothing and the only `bone` is ours. For each: placed by G1 at
F + (2, 0, 0); 40 ticks; `probe`, `probe_at`; `aim`; **`rpg mobdamage 990`** (the looked-at mob, credited to him: 1000 to
10); `probe`; `aim`, one tick, **one `attack`**; 30 ticks; `probe_entities` of its type and of `item` within 8 (after the
skeleton's, `probe_inventory: bone_club`, Amendment 2's F2); the item kill, bounded. Then **`rpg loot force off`**.

**Bound** (writers: `WorldDropService.onDeath` → `land` → `traceLine`, READ; `probe_entities`, READ):
- **LT2a, the skeleton died:** the `ENTITIES SKELETON` line after its `attack` reports `count=0` or `dying=1`. Its killing
  hit's amount is NOT bound (M4a). (`GateSecondUpdateNumbersTest.lt2_1000_less990_is10_underTheSwordsHit`: 1000, 10 left,
  under the sword's 23.)
- **LT2b:** exactly **1** `WORLDDROP kind=mob_death key=skeleton item=bone_club player=<his name> found=named chance=0.025`
  between k1's `DRIVE attack` and the stray's summon (`WorldDropForceTest.theGatesWorldDropLines`: `chance=` is the RULE's,
  printed as authored, whatever drew).
- **LT2c (LOOSENED, Amendment 2's F2, G2):** the Bone Club is read **exactly once in all**: the first `ENTITIES ITEM`
  line's `types=` includes **`bone x1`** (the Bone Club's material, `bone`, `GateSecondUpdateNumbersTest.lt2_…`), **OR**
  the `INVENTORY bone_club` line after it reports slots totalling **1**. Any OTHER entry in `types=` is REPORTED, not bound
  (a body may drop what it carries). Nothing is asked of his feet or hands (M4d).
- **LT2d, the stray:** it died as LT2a; **0** `WORLDDROP` lines between k2's `DRIVE attack` and `CMD /rpg loot force off`
  (`WorldDropForceTest.forcedTheSkeletonLandsTheBoneClub_theStrayNothing`: the rule is exactly its type).
- **LT2e:** exactly **1** `WORLDDROP force=on` and **1** `WORLDDROP force=off` in the row, in that order; C13 reads the
  last.
**VOID** if `rpg mobdamage 990`'s reply does not read `… damaged: 10/1000 custom HP` (it protects LT2a's kill).

### SJ1 — HIS OWN JAB (#552). REAL HANDS (the seat's per-gate exception), SURVIVAL. DROPPABLE (R2)

**Staging:** back to the stand; clear inventory, state and accessories; `rpg give iron_spear`, held; no enchant; score 100;
j1 at F + (3, 0, 0), placed by G1; `probe`, `probe_at`; **`tell`**: *"Your turn now. A zombie stands 3 blocks in front of
you. Wait until your attack bar is full, then left-click it ONCE with the spear. Then take your hands off until the next
message."*; 600 ticks; `probe`.

**Bound:**
- **SJ1a (LOOSENED, Amendment 2's F3):** **at least 1** `PLAYERHIT … target=<j1's uuid> zombie …` after the `TELL`, and
  **EVERY** `PLAYERHIT` on j1 in the window reads `sent=15.000 crit=false` **or** `sent=30.000 crit=true`
  (`GateSecondUpdateNumbersTest.sj1_theJabIs15_or30`), with **0** `SPEARHIT kind=charge` lines. A second click is not a
  failure.
- **PRE-RULED:** no `PLAYERHIT` at all in the window is recorded UNREAD (his hands), not failed. A `PLAYERHIT` at any
  other amount is a failed clause.

### SC1 — HIS OWN CHARGE (#554). REAL HANDS, SURVIVAL. DROPPABLE (R2)

**Staging:** back to the stand; the same spear; c1 at F + (40, 0, 0), placed by G1 (reach 48); `probe: "c1 48"`, `probe_at`;
**`tell`** (Amendment 2's F4a; #551's read: the iron spear's damage window is 225 ticks after a 12-tick delay, counted from
the press): *"Your turn now. A zombie stands far ahead of you, at the end of the pad. Press and hold right click with the
spear and start sprinting straight at it in the same moment. Keep holding until you run into it. The charge only counts
for about ten seconds after you press, so if nothing happens, let go and try once more. Then take your hands off until
the next message."*; 1200 ticks; `probe`.

**Bound, FOR EACH `SPEARHIT kind=charge attacker=<his uuid> victim=<c1's uuid> weapon=iron_spear speed=<s> factor=<f>`
logged** (writer: `SpearCharge.chargeLine`, READ, after the landing whose `PLAYERHIT` comes from the same seam):
- **SC1a:** its `speed=` and `factor=` are a pair in the table below, and the `PLAYERHIT` before it on c1 reads that row's
  plain `sent=` with `crit=false` or its crit `sent=` with `crit=true`. The table is EVERY line the iron spear can log
  (`GateSecondUpdateNumbersTest.sc1_everyChargeLineTheIronSpearCanLog`, executed: vanilla's amount floored to a whole step,
  its speed the middle of the step, never below 4.6; factor = speed / 6.0, never above 3.0; sent = the full-bar jab 15 x
  factor, x 2 on a crit). **A line whose `speed=` is above the table's last (Amendment 2's F4b):** BOUND are
  `factor=3.000` and `sent=45.000` or `90.000`; its `speed=` is REPORTED.

| speed= | factor= | sent= (crit=false) | sent= (crit=true) |
|---|---|---|---|
| 4.600 | 0.767 | 11.500 | 23.000 |
| 4.737 | 0.789 | 11.842 | 23.684 |
| 5.789 | 0.965 | 14.474 | 28.947 |
| 6.842 | 1.140 | 17.105 | 34.211 |
| 7.895 | 1.316 | 19.737 | 39.474 |
| 8.947 | 1.491 | 22.368 | 44.737 |
| 10.000 | 1.667 | 25.000 | 50.000 |
| 11.053 | 1.842 | 27.632 | 55.263 |
| 12.105 | 2.018 | 30.263 | 60.526 |
| 13.158 | 2.193 | 32.895 | 65.789 |
| 14.211 | 2.368 | 35.526 | 71.053 |
| 15.263 | 2.544 | 38.158 | 76.316 |
| 16.316 | 2.719 | 40.789 | 81.579 |
| 17.368 | 2.895 | 43.421 | 86.842 |
| 18.421 | 3.000 | 45.000 | 90.000 |

- **PRE-RULED:** no charge line at all is recorded UNREAD, not failed. A jab on c1 (a `PLAYERHIT` with no charge line) is
  REPORTED.

### FI1 — A FIRE HIT, FOR THE ASK (#546, #549). AUTO, SURVIVAL

**Staging:** back to the stand; clear inventory, state and accessories; `rpg give flint_staff`, held; no enchant; score 100;
mana refilled; f1 at F + (4, 0, 0), placed by G1; `probe`, `probe_at`; **`tell`** (Amendment 2's F5, so that he is
watching when the number shows): *"Hands off, and watch the zombie in front of you. Your Flint Staff is about to hit it:
look at the damage number that pops up."*; 60 ticks; `aim` one tick before; `use` (Fire Bolt); 20 ticks; `probe`.

**Bound:**
- **FI1a:** exactly **1** `PLAYERHIT … target=<f1's uuid> zombie element=fire sent=20.000 crit=false` **or** `sent=40.000
  crit=true` after the `DRIVE use` (`GateSecondUpdateNumbersTest.fi1_theFireBoltSends20_or40_elementFire`: the bolt's
  authored 20 of element fire, x 100/100). What the client draws is the ask's.

### ASK1 — THE ONE ASK, BEN'S OWN EYES, LAST

`ask: "1 3600 words …"`, the brief's words: *"A moment ago your Flint Staff hit a zombie. Did the damage number show your
flame in front of it? Answer: flame, or box."* His answer is recorded verbatim. "flame" is the pack's glyph drawn; "box"
is a missing glyph.

## SEAT PLACEHOLDERS AND CC'S CALLS

- **CC'S CALL, R4:** LT1 and LT2 may not be dropped, and three of their forms are new to any boot: `rpg loot force on|off`
  (X1's own, which no boot can have parsed) and `rpg loot land chest desert_pyramid` (#557, never booted); the skeleton's
  and stray's summons add `DeathLootTable`. The gate does not leave them at the row: a parse error on any is an R0 failure
  and the boot STOPS before Ben logs in, so no row that may not be dropped runs half-way. The alternative, an earlier boot
  of #557 to parse them, costs a boot.
- **CC'S CALL, LT2's body:** `DeathLootTable:"minecraft:empty"` on both bodies, so the one `bone` item is the Bone Club's
  (the club's material is `bone`, as a skeleton's own drop is). The alternative binds `bone` at 1 to 3 and cannot tell ours
  from vanilla's.
- **CC'S CALL, LT1's seats:** 400 and 350, an average of 150 and a band of 145..165, wholly above 100, so no stamp in the
  band reads like an unstamped item. The alternative (first-update's 300 and 200) averages 100.
- **CC'S CALL, the pre-wound:** `rpg mobdamage 990` while he looks at the body (it hits the looked-at mob and credits him,
  READ), so his one sword hit kills.
- **CC'S CALL, M1's executed half:** `GearScoreItems.declaredUnscored` is private; the test restates its one expression and
  pins both lines of the source exactly, rather than widen it (the brief allows no code but X1).
- **CC'S CALL, A1:** the dev-on lines are read through `LiveLoadedLinesTest`'s own private `boot(true)` and `LIVE_LINES`,
  by reflection, rather than edit that test (the brief allows no other test edit).
- **CC'S CALL, KO1's cleanup:** the wolf is killed inside the preflighted box (dx -2..6, dz -4..4), a new form in the
  grammar of the parsed item box; the parsed wolf box reached dx -8, off the pad.
- **CC'S CALL, the force pair's order:** the parse table feeds `on` before `off`, against the sort, because from the
  console the pair runs.
- **CC'S CALL, X1's tests:** the switch's cases live in the new `WorldDropForceTest`; `LootDevCommandTest` is unchanged (it
  calls no `build`, and its ban list passes with the new node).

## THE BOOT'S READINGS

*(Empty. The gate is NOT RUN.)*
