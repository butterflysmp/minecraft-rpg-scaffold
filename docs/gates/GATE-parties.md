# GATE — THE SIDEBAR, AND PARTIES ON TOP OF IT (SB1, SB2, PT1, PT2, PT3), AND THE OWED TL1AR (2026-12-02)

> **ONE PLAYER IS ONLINE FOR THIS GATE, SO NO BOOT OF IT READS A RULE THAT NEEDS TWO.** Immunity between members, a heal
> withheld from an outsider, a summon defending a member, an invite, a join, a kick, the cap of 6, a promotion and an
> offline removal are NOT read here. **They are held by unit tests** (`PartyBookTest`, `PvpAlliedTwinTest`,
> `AllegianceTest`, `RadiantPulseTest.a5_…`, `SummonFeedsTest.damagedAnyAt…`, `AllegianceWiringTest`) **and are OWED to a
> two-player gate.** Ben: "No i don't, I will defer this test for a few days".

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves it.** The one gate for the sidebar-and-parties stack
(the seat's brief of 2026-12-02, "THE SIDEBAR, THEN PARTIES ON TOP OF IT"), all on #401 `docs/tools-merge-notes`: #402
`docs/party-owed-rules` (P1, rules and skill files only), #403 `fix/party-owed-code` (P2), #404 `feat/sidebar` (S1-S3),
#405 `feat/party-book` (P-1 to P-6), #406 `feat/party-command` (C, the lifecycle), #407 `feat/party-allegiance` (A1-A7), and
this branch, `feat/parties-gate` (#408: the sidebar's XP reading, the selftest tooling, this gate). The scenario is
`paper/src/main/resources/selftest/GATE-parties.yml`. **Every prediction below was written before any boot.** No boot
without the seat's approval from origin and Ben's own "ready". The queue, the lint, SAFETY's shape, the one ask, the party
exits and the parse table are held by `PartiesGateCommandTest`. Every BINDING figure is EXECUTED in
`PartiesGateArithmeticTest` (the selftest package), on the shipped classes and content and on the scenario's own literals and
waits. **No frozen gate is edited**; the lines of them this stack moves are restated below (R0c, R0d).

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each row names the writer. **A row binds its NAMED
lines and NAMED ABSENCES of a stated kind**, never a blanket over the world's noise (the seat's ruling 1 on GATE-tools).

**GAME MODE: SURVIVAL.** **Every row is AUTO** (an AUTO reading is a reading of the server, never of the client) **except
the one ask at the end of PT3**, whose answer is Ben's. `probe_sidebar` reads what the server last SENT his sidebar
(`SidebarService.lastSent`), never what his client draws: **how the client renders it (the order on screen, the colours as
seen, the 15-line cut) is the ask's, not the instrument's.**

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest parties
```

- Typed ALONE, as one command. Its setup takes him to the pad. He may stand anywhere when he types it.
- **He presses nothing.** At the end of PT3 the run asks him one question in chat; he answers it. Then `/stop`.
- Rows set his RPG level (SB1, SB2: level 13 part-way; TL1AR: 3, for the Crafting screen; the rest: 1), his vanilla XP bar
  (5 levels, then 7 in SB2), empty his inventory, and make and end parties of one. PT3 sets his class (mage), saturation 0,
  his max summons (reset), whistles a wolf, and wounds him once (15). The run's restore puts back his inventory, class,
  levels, vanilla XP, summons cap, accessories, builds, time and weather, and takes him out of any party a row left him in.
- **Two zombies appear in PT3**, both NoAI; his wolf appears beside him.

**How long it runs (an ESTIMATE, the sum of this scenario's `wait:` steps, not a measurement;
`tr -d '\r' < GATE-parties.yml | awk '/^  - wait:/{s+=$3} END{print s}'`, 2026-12-02; `PartiesGateArithmeticTest.theTotalTicks_666`):**
**THE GATE'S TOTAL TICKS: 666 of waits** (setup 40, SB1 40, SB2 84, PT1 46, PT2 50, TL1AR 52, PT3 354; the parts add to
666), **at most 666 + 280 = 946 with every settle** (7 kill steps, `grep -c '^  - cmd: "kill '`, up to 40 each), the
row-start CLEANs not counted, **plus the ask's window, up to 3600 ticks**, ended by his answer.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, y up from his feet. **Every row begins at F, facing east.** The
interior is **x −2 .. 45, z −13 .. 13**, the setup's `preflight: "-2 -13 45 13"`. PT3 works at H = F + (10, 0).

| row | his stand | the mobs (feet, from his feet) | the summon's box | interior? | preflight? |
|---|---|---|---|---|---|
| SB1, SB2, PT1, PT2, TL1AR | F | none | none | yes | yes |
| PT3 | H (10, 0) | pz H + (4, 0), NoAI, max 200; tw H + (4, 3), NoAI, attack 10 | his wolf, within its give-up range 72 of HIM, read at 8 and 16 (`probe_summon`); it walks to pz 4 east and back | yes | yes |

The wolf shoots nothing (a guard bites). **The setup's `preflight_void: "-28 -28 48 28 -8 8"`** is GATE-tools' box, kept.

## SAFETY — 15.000 (S-1 TO S-3), EVERY TERM EXECUTED

- **S-1, THE ONE WOUND: PT3's `rpg damage 15`.** EXECUTED, `PartiesGateArithmeticTest.safety_theOneWound_15`: the store's
  player base 100, level 1's max-health bonus 0, `stats.damage(him, 15, him, true)` at defence 0 (naked): **`before=15.000
  after=15.000`**, he reads **85.000/100.000**. `safety_theSum_is15`: one `rpg damage` in the file.
- **S-2: he is wounded only by that execution.** PT3's two zombies are NoAI (asserted, `PartiesGateCommandTest`): pz is made
  to TARGET him (`mob_target`), and a NoAI mob neither moves nor attacks; tw hits only his WOLF, through the one `damage`
  command, whose target is a wolf by type. **His wolf cannot hurt him**: `MobHostility.summonHarms(PLAYER, …)` is false
  (`PvpAlliedTwinTest.noOtherCellReadsAllegiance`).
- **S-3: the pad's worst score.** No mob is seeded to hit him; the NoAI zombies' scores price nothing that reaches him.
- **THE SUM: 15.000** (≤ 20.000).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #401 and #402 to #408, each equal to what the seat diffed; CI
   green on each by `headSha`. `git status --porcelain` prints nothing; `git rev-parse HEAD` equals `feat/parties-gate`'s.
2a. **THE LINE-ENDING SWEEP, BEFORE THE BACKUP:** `./scripts/check-crlf.sh`, its `control:` line and its `CLEAN` line quoted.
   Anything else is a STOP.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-parties`: `run\world`,
   `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes and what he wears; his build and
   accessory files' bytes and hash; his profile's `archetypeId`, element, `souls` and `lifetimeXp`; his XP bar (`XpLevel`,
   `XpP`).
5. **The world's saved difficulty, time and weather** (`level.dat`; the dimension's `world_clocks.dat`; `weather.dat`), before
   and after.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`. `--refresh-content` (`radiant_pulse.yml`'s comment moved).
6a. **THE DATE SB1 READS:** the New York date at the boot, `[TimeZoneInfo]::ConvertTimeBySystemTimeZoneId([DateTime]::Now,
   'Eastern Standard Time').ToString('MMM d, yyyy', [Globalization.CultureInfo]::GetCultureInfo('en-US'))`, written in the
   report before the boot; and again at his `/stop` (a midnight in New York between the two is named, not guessed).
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a), **the feed file created before the boot command as the start
   mark**; the deployed jar's mtime NEWER than the mark, then `latest.log`'s first-line time, **all three recorded BEFORE any
   other line** (#402's step 5).
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message the moment the last R0 line is read.** His
   first `joined the game` time reported beside R0's.
10. After his `/stop`: the clean-stop lines, no `java` process; the feeder stopped and counted (step 9a); his files and the
    world read again.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/parties-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-parties-r0b.ps1` **26 `PRESENT`, 0 `ABSENT`; then 4 `ABSENT`, 0
  `PRESENT`; then 4 `PRESENT`** (36 lines). **READ OFFLINE**: see *THE OFFLINE R0b* at the end of this file.
- **The snapshot's lines:** `CAPTURED` and `RESTORED`, `accessories=`, `builds=`, `souls=`, `time=` and `weather=` EQUAL,
  `summons=` as the run left it, no `NOT-RESTORED`. **NEW FIELD: `RESTORED … party=none`** (every row takes him out; `left`
  would say a row did not; writer `SelfTestRun.end`, READ).
- **R0c (no content count moves; GATE-tools' R0c reading stands for every figure):** `Loaded 13 abilities, …, 29 tools, 10
  accessories, …`, `Mint-on-craft: 62 indexed, 62 claiming, of 89 gear definitions`, the smithing line whole, the
  convert-on-arrival line whole, `Loaded 3 summon(s)`, `Custom recipes: 9 registered …`, each AS GATE-tools READ THEM.
  **NEW: exactly one `[Rpg] Party command /party registered as [<labels>]`, the labels `party` and `rpg:party` in either
  order** (writer `RpgPlugin`'s COMMANDS handler; the screen commands' set printed both orders on the boot of `36dd94e4`).
  **0** `WARN]: [Rpg]`; none of `Refusing`, `Skipping`, `SEVERE`, `Exception`, `declares behaviour:`, `Dev-only accessories
  not loaded`.
- **R0d, RECOUNTED:** exactly one **`[Rpg] Selftest: dev server, 708 scenarios across 77 gates [melee-cell, …, tools,
  parties]`**. 77 gates (`grep -cE '^  - ' index.yml`), 785 top-level keys over their files, 77 setups, so 708. Control:
  GATE-tools' 778 + this gate's 7 (its setup, SB1, SB2, PT1, PT2, TL1AR, PT3) = 785 (`SelfTestScenariosTest`). Controls:
  `702 scenarios` ABSENT, `76 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK:** as GATE-tools' R0f, over this gate's table. **PREDICTED:** the control row alone fails to parse
  (`Expected double` … `<--[HERE]`); the 25 wrapped vanilla lines print nothing; our 21 reply from the console: **bare
  `party` with the usage line** (`PartyCommand`: `say`, to the sender), **the other eight `party …` with `Players only.`**
  (`PartyCommand.as`), and the twelve others as console refusals, as GATE-tools read them (`recipes` and the `/rpg`
  commands; not predicted one by one). **Never parsed by a boot: every `party …` line, `xp set …`, `xp add …`, and `rpg
  playerxp set @s 21214 xp`.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (46), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-parties.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 46 (25 vanilla, 21 of ours: 9 `/party`, 11 `/rpg`, and
`recipes`; `PartiesGateCommandTest` asserts the 46; the rows generated from the same list).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw,limit=1]` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..12,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=tw,limit=1]` |
| 2 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 3 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 4 | `give @s minecraft:cobblestone 3` | `execute if entity @s run give @s minecraft:cobblestone 3` |
| 5 | `give @s minecraft:stick 2` | `execute if entity @s run give @s minecraft:stick 2` |
| 6 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 7 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 8 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 9 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 10 | `kill @e[tag=pz,distance=..16]` | `execute if entity @s run kill @e[tag=pz,distance=..16]` |
| 11 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 12 | `kill @e[tag=tw,distance=..16]` | `execute if entity @s run kill @e[tag=tw,distance=..16]` |
| 13 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 14 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 15 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 16 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 17 | `party` | `party`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 18 | `party create` | `party create`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 19 | `party disband` | `party disband`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 20 | `party invite BaronVonYeetus` | `party invite BaronVonYeetus`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 21 | `party invite Nobody` | `party invite Nobody`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 22 | `party join BaronVonYeetus` | `party join BaronVonYeetus`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 23 | `party kick BaronVonYeetus` | `party kick BaronVonYeetus`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 24 | `party kick Nobody` | `party kick Nobody`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 25 | `party leave` | `party leave`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 26 | `recipes` | `recipes`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 27 | `rpg damage 15` | `rpg damage 15`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 28 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 29 | `rpg give boltor` | `rpg give boltor`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 30 | `rpg give bone_whistle` | `rpg give bone_whistle`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 31 | `rpg give healing_tome` | `rpg give healing_tome`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 32 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 33 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 34 | `rpg maxsummons reset` | `rpg maxsummons reset`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 35 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 36 | `rpg playerxp set @s 21214 xp` | `rpg playerxp set @s 21214 xp`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 37 | `rpg playerxp set @s 3 levels` | `rpg playerxp set @s 3 levels`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 38 | `summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["pz","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["pz","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 39 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw","selftest"],attributes:[{id:"minecraft:attack_damage",base:10.0}]}` |
| 40 | `time set 18000` | `execute if entity @s run time set 18000` |
| 41 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 42 | `tp @s ~10 ~ ~ -90 0` | `execute if entity @s run tp @s ~10 ~ ~ -90 0` |
| 43 | `weather clear` | `execute if entity @s run weather clear` |
| 44 | `xp add @s 36 points` | `execute if entity @s run xp add @s 36 points` |
| 45 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
| 46 | `xp set @s 5 levels` | `execute if entity @s run xp set @s 5 levels` |
<!-- PARSE-TABLE-END -->


## THE CLOCK

- **The sidebar's refresh runs every 20 ticks** (`SidebarService.PERIOD_TICKS`, the global scheduler), each player's on his
  own thread (one tick later at most), so a change is SENT within **21 ticks** of it. **A party change refreshes at once**:
  the book's listener calls `refreshSoon`, `scheduler().onEntity`, the next tick. Every `probe_sidebar` follows a `wait`.
- **The pulse's clock** (PT3): GATE-tomes TH4's, unchanged: equipped at E, `PULSE start … tick=T0`, T0 ≤ E + 5; it fires at
  T0 + 240 (≤ E + 245), read at E + 255 (its sidebar read one tick later).
- **A kill step settles** up to 40 ticks until no dying body is left (`SelfTestRun`).

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST parties <row> START` and its `DONE`. **THE WRITERS, READ:** `probe_sidebar` →
`SelfTestDrivers.sidebarLine` (`SIDEBAR lines=<n> l<i>="<text>" [<colour>[ bold], ...]`, one colour per span, left to right;
a blank line reads `"" []`); the sidebar's trace → `SidebarDiff.traceLine` (`SIDEBAR sent player=<name> lines=<n>
changed=[rows] removed=[rows] tick=<t>`, rows 0-based from the date, written only when a row was SENT); the party trace →
`PartyService.traceLine` (`PARTY <kind> party=<id> subject=<name> leader=<name|none> members=[names] promoted=<name|none>
tick=<t>`, one per book change); a `/party` reply → `PartyWords`, logged as the instrument's `REPLY`. **The date row `l0`
reads the New York date of the boot (carried state 6a), "MMM d, yyyy", in gray**; written `<date>` below.

### SB1 — THE SIDEBAR, NO PARTY, EVERY LINE

Staged: lifetime **21214** (EXECUTED: level 13's threshold 19980 + 1234; level 13, **1234 into 2770**, a bar of
**floor(10 x 1234 / 2770) = 4**); his vanilla XP **5 levels, 0 points = 55** (`XpCurve.totalPoints(5, 0)`, the sidebar's own
reading, #408); nothing worn or held that carries a score: **Gear Score 0** (six EMPTY slots, `GearScore.averageOf`).

1. **`SIDEBAR lines=9 l0="<date>" [gray] l1="" [] l2="Level" [white bold] l3="Lv: 13 1,234/2,770" [aqua, gray]
   l4="■■■■■■■■■■" [aqua, dark_gray] l5="Gear Score: 0" [light_purple, white] l6="" [] l7="Resources" [white bold]
   l8="XP: 55" [white, green]`** (EXECUTED whole at a fixed date, `PartiesGateArithmeticTest.sb1_theWholeLine`; the bar's
   first span is four squares, the second six).
2. **Named absences:** no line whose text contains `Coins`; no line `Party`.

### SB2 — IT FOLLOWS HIM

SB1's staging, read; then the Boltor given, held and set to score 100; read 21 ticks on; then `xp add @s 36 points`; read 21
ticks on.

1. The first `SIDEBAR` line: **SB1's line, exactly.**
2. After the weapon: **the same line with `l5="Gear Score: 16"` and every other field EQUAL** (EXECUTED: 100 / 6 floored).
   Between the two readings, **at least one `SIDEBAR sent … changed=[5] removed=[]` line**, each naming row 5 alone (the
   give's own rolled score may be sent before the `set`; REPORTED).
3. After the 36 points: **the same line with `l8="XP: 91"` and every other field EQUAL** (EXECUTED: 5 → 6 costs 17, 6 → 7
   costs 19, so level 7 at 0, `XpCurve.totalPoints(7, 0)` = 91 = 55 + 36), **and exactly one `SIDEBAR sent … changed=[8]
   removed=[] tick=t`, t no more than 21 after the `xp add`'s `CMD` tick.**
4. **Named absence:** no `SIDEBAR sent` line in the row whose `changed=` names a row other than 5 or 8, after the first
   reading.

### PT1 — /party create

1. Before: `SIDEBAR lines=9 …` (level 1: **`l3="Lv: 1 0/1,000" [aqua, gray] l4="■■■■■■■■■■" [dark_gray]`**, `l8="XP:
   55"`).
2. `party create`: **`REPLY` `Party created. Use /party invite <player> to invite members.`** (green, `PartyWords.create`);
   **`PARTY created party=<n> subject=BaronVonYeetus leader=BaronVonYeetus members=[BaronVonYeetus] promoted=none
   tick=c`**; **`SIDEBAR sent player=BaronVonYeetus lines=12 changed=[9,10,11] removed=[] tick=s`, s − c ≤ 1** (EXECUTED:
   the create moves exactly the three party rows, `pt1_theLineAfterTheCreate`).
3. **`SIDEBAR lines=12 … l9="" [] l10="Party" [white bold] l11="★ BaronVonYeetus ❤100/100" [gold, white, red, white]`**,
   l0 to l8 as step 1 (EXECUTED whole; his health 100/100: the store's player base 100, level 1's bonus 0, healed).
4. The second `party create`: **`REPLY` `You are already in a party.`** (red); **no second `PARTY created` line.**
5. `party disband`: **`REPLY` `The party has been disbanded.`**; **`PARTY disbanded party=<n> subject=BaronVonYeetus
   leader=none members=[] promoted=none`**; **`SIDEBAR lines=9 …`**, the step-1 line exactly, and a `SIDEBAR sent …
   removed=[9,10,11]`.

### PT2 — ALONE, THE REFUSALS BY WORD; LEAVE AND DISBAND EACH END A PARTY

The `REPLY` lines, in this order (P-R1: a reply belongs to the earliest unanswered command whose text it answers):

1. `party` → **`Usage: /party <create|invite|join|leave|disband|kick>`** (yellow).
2. `party join BaronVonYeetus` → **`No active invite from BaronVonYeetus.`** (no party, no invite).
3. `party kick BaronVonYeetus` → **`Only the party leader can kick members.`** (in no party, he is no leader).
4. `party leave` → **`You are not in a party.`**
5. `party invite Nobody` → **`Player not found: Nobody`**.
6. `party create` → the created reply and one `PARTY created`.
7. `party invite BaronVonYeetus` → **`You can't invite yourself.`**
8. `party kick BaronVonYeetus` → **`Use /party disband to dissolve your own party.`**
9. `party kick Nobody` → **`No party member named 'Nobody'.`**
10. `SIDEBAR lines=12 … l11="★ BaronVonYeetus ❤<h>/100" …`, h his health, read (REPORTED).
11. `party leave` → **`You left the party.`** (yellow); **`PARTY left party=<n> subject=BaronVonYeetus leader=none
    members=[] promoted=none`** (alone: the party is gone, `LEFT_DISBANDED`); **`SIDEBAR lines=9 …`**.
12. `party create` → created; **`SIDEBAR lines=12 …`**; `party disband` → **`The party has been disbanded.`**; **`SIDEBAR
    lines=9 …`**.

**Named absences:** no `PARTY joined`, `kicked` or `went_offline` line in the row; no `PARTY` line for any refusal (steps 1 to
5 and 7 to 9: the book notifies a change only, `PartyBookTest.aRefusalNotifiesNothing`); exactly two `PARTY created`.

### TL1AR — THE STONE PICKAXE CRAFT AGAIN, NAMED ABSENCES ONLY (OWED, GATE-tools ruling 1)

As GATE-tools TL1A, at level 3. The writers as TL1A's (READ there).

1. **`INVENTORY stone_pickaxe slots=[]`**, then **`slots=[<one slot>x1]`**.
2. **Exactly one `SLOT` line whose name begins `"Stone Pickaxe"`, its lore ENDING `"Uses items from your inventory"
   [dark_gray]; "" []; "Common Pickaxe" [white]]`: ONE blank before the footer** (#403, RULING L at the menu's writer;
   EXECUTED, `tl1ar_theSlotsTail_oneBlank`; TL1A read two).
3. **Named absence: no `CRAFT minted` line** (a tool; `InventoryCraft` logs it for a weapon only, READ in GATE-tools).
4. Held: **`HELD stone_pickaxe STONE_PICKAXE x1 name="Stone Pickaxe" [white] italic lore=["" []; "Common Pickaxe"
   [white]]`**, TL1A's line exactly.

### PT3 — A PARTY OF ONE CHANGES NOTHING HE FIGHTS WITH; THE ONE ASK

At H, level 1, mage, saturation 0, healed. `party create` (its reply and `PARTY created` as PT1's).

1. **His wolf still defends him** (GATE-held-target S2's line, A6's builder with the defended set {him}): the whistle's
   `SUMMONPROBE … alive=true …`; pz 4 east; **`DRIVE mob_target <pz> tag=pz …`**; within a tick **`SUMMON target …
   target=<pz> why=targeting reason=acquired:targeting`**; `SUMMONPROBE … target=<pz> tier=targeting`. Then the kill;
   pz's death drops the target (REPORTED).
2. The wolf wounded (GATE-tomes TH3's hit, EXECUTED there and re-run in `TomesGateArithmeticTest.theWolf_100_woundedTo50`):
   reply **`Target is invulnerable to the given damage type`** (expected, verification.md); **`SUMMONPROBE … health=50.000/100.000`**.
3. **The Healing Tome still heals him and his summon** (TH3's and TH4's lines, at their waits exactly,
   `pt3_theHealWaitsAreTh4s`): equipped at E, **`PULSE start … interval=240 tick=T0`**; at E + 10 `rpg damage 15`:
   **`HURT before=15.000 after=15.000`** (SAFETY's one wound); `REGEN … customHP=85.000/100.000`. At **T0 + 240**: **`PULSE
   fire player=BaronVonYeetus interval=240 ally=10 self=10 healed=2 tick=T0+240`**; **`PULSE heal
   target=BaronVonYeetus kind=self amount=10.000 before=b after=b+10.000`**, b from 85.000 to 87.400 (TH4's band); **`PULSE
   heal target=BaronVonYeetus's Wolf kind=summon amount=10.000 before=w after=w+10.000`**, w ≥ 50.000 (EXECUTED at b = 85 and
   w = 50 in a party of one, and EQUAL to no party: `pt3_aPartyOfOne_thePulseHealsHimAndHisWolfAsBefore`).
4. **`SIDEBAR lines=12 … l10="Party" [white bold] l11="★ BaronVonYeetus ❤<h>/100" [gold, white, red, white]`**, h an
   integer, his health rounded at the last send (REPORTED).
5. **THE ONE ASK: "Is there a sidebar on the right with your level, gear score, XP and a Party list with your name?"** (3600
   ticks). Ben's answer is the row's Ben half and the gate's only client reading.
6. `party leave` → **`You left the party.`**; `PARTY left … members=[] …`; **`SIDEBAR lines=9 …`**.

**Named absences:** no `ALLY refused` line in the row (no vanilla hit between two players: he is the only one); no `PULSE
heal` of any target but him and his wolf.

## WHAT THIS GATE DOES NOT READ (OWED OR OPEN)

- **OWED TO A TWO-PLAYER GATE:** every rule in the box at the top.
- **OPEN FOR BEN (from #407):** damage no guard sees between allies (TNT he lit, lava he poured, fire he started), a
  potion's EFFECTS on an ally, a status already ticking when two players become allies, and whether XP is shared (NOT
  STATED: not shared).
- **What a player sees that the brief did not cover, listed by #404 and #407:** a party of 5 or 6 drops the sidebar's
  blanks to fit the client's 15 rows; a spared ray or shot ends on an ally, unhurt, as it ends on a spared player today.

## THE OFFLINE R0b

**READ OFFLINE, 2026-12-02**, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this branch's working tree (`./mvnw clean package -DskipTests`, before the gate's commit): **26 `PRESENT`, 0 `ABSENT`; then 4 `ABSENT`, 0 `PRESENT`; then 4 `PRESENT`; 36 lines**, exactly as predicted (counted by a PowerShell filter over the script's own output). That reading is of a jar this boot does not deploy; the boot's own reading is the R0b. Rules and skill files (#402) are not in a jar and are read from origin by the seat.


## THE BOOT OF `c09e402f`, 2026-12-02 (dated readings; appended; nothing above is edited)

**The seat's boot approval of `c09e402f9052` (2026-12-02); Ben's own "ready", then "ok" to the boot.** The readings are
CC's, from `run/logs/latest.log`; the seat verifies them from origin.

### THE CHECKLIST, TICKED

1. The seat's approval and Ben's "ready", both in this context.
2. Heads, `git ls-remote --heads origin`: master `368be7de187f`, #401 `534faa48006e`, #402 `a23681bb28ea`, #403
   `dee7a40f30cb`, #404 `d5cb691c13bc`, #405 `703242775857`, #406 `7d3089a9633e`, #407 `9510280aa698`, #408
   `c09e402f9052`: each EQUAL to the seat's. CI by `headSha`: on each head a `push` and a `pull_request` run, `completed
   success`. `git status --porcelain` printed nothing; `git rev-parse HEAD` = `c09e402f905254d283ebb22442bed12a1753c21a` =
   the wire. #404's PR BODY corrected (the XP line) as the seat asked; its head read `d5cb691c` before and after.
2a. `./scripts/check-crlf.sh`: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed
   text fixture still flagged; the sweep is not blind`; `swept 2198 files … 64 LF, 2134 CRLF, 0 MIXED`; **`CLEAN -- no file
   in the sweep is mixed.`**
3. `java.exe` count: **0**.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-02-pre-parties` (a new folder): `run\world` **194 files, 194
   copied**; `run\plugins\Rpg` **239 files, 239 copied**. His `.dat` 6796 bytes `2F176435FB30095A…` (SHA-256), **no
   `equipment` compound**, `XpLevel 98`, `XpP 0.9433703`, `XpTotal 6152`; build file 775 bytes `ECE78D65EC2486CB…`;
   accessory file 95 bytes `FF48C3A3E4FB4DD8…`; profile 354 bytes `238E309589CE9552…`, `archetypeId=mage elementId=fire
   souls=0 lifetimeXp=712641`. (NBT read by the pinned server jar's own `NbtIo`, from copies in the scratchpad; its control:
   the XP figures equal GATE-tools' after-run reading.)
5. Difficulty `normal` (`level.dat` `difficulty_settings`); `world_clocks.dat` `total_ticks=25000` and `20417`;
   `weather.dat` `raining=0 thundering=0 clear_weather_time=74531`.
6. `config line 12:   dev-pack-on-join: true`; no `run\rpgfight`. 6a. **The New York date: `Dec 2, 2026`** (09:02), and
   `Dec 2` at his stop.
7. "BOOTING NOW", in its own message, with "Ben: do NOT log in until I tell you R0 passed."; the boot ran on Ben's next
   message ("ok").
8. The start mark, the feed file, created **09:37:11.87**; boot as `tail -n +1 -f <feed> | ./scripts/dev-server.sh
   --refresh-content`. **Deployed jar `run/plugins/rpg-0.1.0-SNAPSHOT.jar` 09:38:19.73, NEWER than the mark; `latest.log`
   first line `[09:38:21]`, after the jar**; read before any other line. `Done (6.188s)` at 09:38:26.
9. R0 read by **09:39:08** (R0f's END), with **0** `joined the game` lines before, between and after the R0 reads; **"R0
   PASSED" sent in its own message before he logged in. His first join: 09:59:47.**
10. His `/stop` at 10:01:05: `Stopping server`, `Saving players`, `All dimensions are saved`, through `Awaiting
    termination of I/O pool`; `java.exe` count **0**. Step 9a: **`2`** `tail` live, killed, **`0`** after. **NOT AS THE
    STEP EXPECTS: the second `tail` was CC's own milestone monitor (`tail -F latest.log`)**, which the `/usr/bin/tail`
    count cannot tell from the feeder. After: build file 775 bytes `ECE78D65EC2486CB…` and accessory file 95 bytes
    `FF48C3A3E4FB4DD8…`, **byte-identical** to step 4; profile 354 bytes `20F5FFDFCC4B36C2…` (differs in its hash;
    `archetypeId`, `elementId`, `souls=0`, `lifetimeXp=712641` EQUAL); his `.dat` 6789 bytes, **no `equipment` compound**,
    `XpLevel 98`, `XpP 0.9433703` EQUAL, **`XpTotal 6188` (was 6152: +36, SB2's `xp add @s 36 points`; the run's restore
    puts back level and bar, never this field)**. Difficulty `normal`; `total_ticks=25000` and `20417` EQUAL; `raining=0
    thundering=0` EQUAL (`clear_weather_time=48251`, counted down).

### R0 — PASS

- **R0a:** `[Rpg] Build: c09e402f`.
- **R0b**, on the deployed jar: **26 `PRESENT`, 0 `ABSENT`; then 4 `ABSENT`, 0 `PRESENT`; then 4 `PRESENT`** (36 lines).
- **The snapshot's lines:** `CAPTURED` and `RESTORED`: `accessories=[-,-,-,-]`, `builds=[…]`, `souls=0`, `time=1000`,
  `weather=clear`, each **EQUAL**; `summons=0`; **`party=none`**; **0** `NOT-RESTORED`. **He was left in no party after the
  run.**
- **R0c:** the `Loaded 13 abilities …`, `Mint-on-craft`, `Loaded smithing`, `Convert-on-arrival`, `Custom recipes` and
  `Loaded 3 summon(s)` lines each **EQUAL, whole, to the boot of `36dd94e4`'s** (compared line by line against
  `run/logs/2026-12-02-2.log.gz`). **`[Rpg] Party command /party registered as [rpg:party, party]`**, exactly one. **0**
  `WARN]: [Rpg]`; 0 each of `Refusing`, `Skipping`, `SEVERE`, `Exception`, `declares behaviour:`, `Dev-only accessories not
  loaded`.
- **R0d:** exactly one `[Rpg] Selftest: dev server, 708 scenarios across 77 gates [melee-cell, …, mini-golem, tools,
  parties]`; `702 scenarios` and `76 gates` ABSENT.
- **R0e:** `FIGHTWORLD sweep path=…\rpgfight folders=0`; 0 `deleting`, 0 `orphan`.
- **R0f, THE PARSE CHECK** (49 lines fed): between `Done` and `[Server] PARSECHECK END` (09:39:08): **one** `<--[HERE]`,
  the control's `…dx=5,dy=3,dz=4]<--[HERE]`; our 21 replied: **1 `Usage: /party …`** (bare `party`), **16 `Players only.`**,
  1 `Run this as a player.`, 3 `No player was found` (1 + 16 + 1 + 3 = 21); the 25 wrapped vanilla lines printed nothing.

### THE ROWS (`SELFTEST RUN START parties rows=6 selftest=c09e402f`; every row START to DONE; `RUN FINISHED` 10:00:42)

| row | verdict | the lines, by named fields |
|---|---|---|
| SB1 | AS PREDICTED | **`SIDEBAR lines=9 l0="Dec 2, 2026" [gray] l1="" [] l2="Level" [white bold] l3="Lv: 13 1,234/2,770" [aqua, gray] l4="■■■■■■■■■■" [aqua, dark_gray] l5="Gear Score: 0" [light_purple, white] l6="" [] l7="Resources" [white bold] l8="XP: 55" [white, green]`**, word for word. No `Coins`; no `Party`. (The `playerxp` reply: `Set 21214 XP for BaronVonYeetus (now level 13, 1234/2770 into it, 21214 lifetime).`) |
| SB2 | **AS PREDICTED; ONE CLAUSE NOT READABLE AS WRITTEN** | The first `SIDEBAR`: SB1's line exactly. Then **one** `SIDEBAR sent … lines=9 changed=[5] removed=[] tick=25980`; **`l5="Gear Score: 16"`**, every other field EQUAL. Then **one** `SIDEBAR sent … changed=[8] removed=[] tick=26000`; **`l8="XP: 91"`**, every other field EQUAL. No send in the row named a row other than 5 or 8 after the first reading (the next, `changed=[3,4,5,8] tick=26020`, is after `PT1 START`). **NOT READ AS WRITTEN: "t no more than 21 after the `xp add`'s `CMD` tick". The instrument's `CMD` line carries no tick** (`CMD /xp add @s 36 points`, at 10:00:05), so the bound has no reading. The send's tick 26000 is the next 20-tick refresh after the send of 25980 (REPORTED). |
| PT1 | AS PREDICTED | Before: `SIDEBAR lines=9 … l3="Lv: 1 0/1,000" [aqua, gray] l4="■■■■■■■■■■" [dark_gray] … l8="XP: 55"`. **`Party created. Use /party invite <player> to invite members.`** [green]; **`PARTY created party=1 subject=BaronVonYeetus leader=BaronVonYeetus members=[BaronVonYeetus] promoted=none tick=26058`**; **`SIDEBAR sent … lines=12 changed=[9,10,11] removed=[] tick=26059`** (s − c = 1); **`SIDEBAR lines=12 … l9="" [] l10="Party" [white bold] l11="★ BaronVonYeetus ❤100/100" [gold, white, red, white]`**, l0 to l8 as before. **`You are already in a party.`** [red], no second `PARTY created`. **`The party has been disbanded.`** [yellow]; **`PARTY disbanded party=1 … leader=none members=[] promoted=none tick=26062`**; `SIDEBAR sent … changed=[] removed=[9,10,11] tick=26063`; `SIDEBAR lines=9`, the first line exactly. |
| PT2 | AS PREDICTED | The replies, in order: **`Usage: /party <create\|invite\|join\|leave\|disband\|kick>`** [yellow]; **`No active invite from BaronVonYeetus.`**; **`Only the party leader can kick members.`**; **`You are not in a party.`**; **`Player not found: Nobody`**; the created reply; **`You can't invite yourself.`**; **`Use /party disband to dissolve your own party.`**; **`No party member named 'Nobody'.`**; `SIDEBAR lines=12 … l11="★ BaronVonYeetus ❤100/100"` (h = 100, REPORTED); **`You left the party.`** [yellow] with **`PARTY left party=2 … leader=none members=[] promoted=none tick=26114`** and `SIDEBAR lines=9`; created (`party=3`), `SIDEBAR lines=12`; **`The party has been disbanded.`**, `SIDEBAR lines=9`. Exactly two `PARTY created`; no `PARTY` line for any refusal; no `joined`, `kicked` or `went_offline`. |
| TL1AR | AS PREDICTED | `INVENTORY stone_pickaxe slots=[]`; exactly one `SLOT` named `"Stone Pickaxe"` (slot 3): **`lore=["Craft 1 more" [gray]; "Needs:" [gray]; "  3x Cobblestone or Blackstone or Cobbled Deepslate" [dark_gray]; "  2x Stick" [dark_gray]; "Uses items from your inventory" [dark_gray]; "" []; "Common Pickaxe" [white]]`**, ONE blank before the footer (TL1A read two); **no `CRAFT minted`**; `INVENTORY stone_pickaxe slots=[0x1]`; **`HELD stone_pickaxe STONE_PICKAXE x1 name="Stone Pickaxe" [white] italic lore=["" []; "Common Pickaxe" [white]]`**, TL1A's line exactly. |
| PT3 | AS PREDICTED | `PARTY created party=4 …`. The whistle's `SUMMONPROBE … alive=true health=100.000/100.000`; **`DRIVE mob_target <pz> tag=pz tick=26242`**; **`SUMMON target … why=targeting reason=acquired:targeting tick=26242`** (the same tick); `SUMMONPROBE … tier=targeting`; the kill: `dropped:dead tick=26246`. **`Target is invulnerable to the given damage type`**; **`SUMMONPROBE … health=50.000/100.000`**. **`PULSE start … interval=240 tick=26319`**; **`HURT before=15.000 after=15.000 defense=0.000 dealer=self`**; `REGEN … customHP=85.000/100.000`. At **26559 = T0 + 240**: **`PULSE fire player=BaronVonYeetus interval=240 ally=10 self=10 healed=2`**; **`PULSE heal target=BaronVonYeetus kind=self amount=10.000 before=87.200 after=97.200`** (b inside 85.000 to 87.400); **`PULSE heal target=BaronVonYeetus's Wolf kind=summon amount=10.000 before=50.000 after=60.000`**; `SUMMONPROBE … health=60.000/100.000`. `SIDEBAR lines=12 … l11="★ BaronVonYeetus ❤97/100"` (h = 97, REPORTED). **THE ASK, verbatim: `ASK 1 question="Is there a sidebar on the right with your level, gear score, XP and a Party list with your name?" answer="YES" ticks=148`.** `You left the party.`, `PARTY left party=4 …`, `SIDEBAR lines=9`. No `ALLY refused`; no `PULSE heal` of any other target. One `HURT` in the whole run. |

### WHAT IT FOUND (for the seat)

1. **SB2's tick bound is not readable as written**: the instrument's `CMD` line carries no tick. Every predicted line read;
   the bound itself has no reading. Owed in a next gate: a bound against a line that carries a tick, or a `CMD` line that
   carries one.
2. **The run leaves his vanilla `XpTotal` moved** (6152 → 6188, +36): the restore puts back `XpLevel` and `XpP` only. The
   sidebar reads neither this field nor anything derived from it (#408); nothing shown to Ben moved. Not fixed.
3. **Step 9a's `tail` count read 2**: one was CC's own log monitor, which the rule's count cannot separate from the feeder.
   Both stopped; 0 after.

## NOTES AFTER THE MERGE OF #401 TO #408, 2026-12-02 (dated notes; appended; nothing above is edited)

### THE SEAT'S RULINGS ON THE BOOT OF `c09e402f` (2026-12-02), AS GIVEN

The seat verified `feat/parties-gate` at `2ca6c6ea4a7d` (tree `ea04c3fbafd5f6418b625dc1221efb171f70ab2f`) from origin:
`c09e402f9052` its ancestor, one commit, one file, `docs/gates/GATE-parties.md` +84/−0, 0 carriage returns, 0 deleted
words, every other head unchanged. **The log lines are CC's reading; the seat says so to Ben.**

1. **SB1, PT1, PT2, PT3, TL1AR: PASS. TL1's rule is CLOSED.** Ben's answer to the ask: "YES".
2. **SB2: PASS on every predicted line; ONE CLAUSE NOT READ** (the 21-tick bound from the command: the `CMD` line carries no
   tick). Not a failure of the game: the seat approved a bound against a line with no tick, which is the seat's miss.
   **Re-predicted as SB2R in the next gate, against a line that carries a tick.**
3. **The two-player rules remain UNREAD BY ANY BOOT**, as the gate says.

### THE MERGE RECORD

**Merge approved 2026-12-02: Ben, in his own words, "good to merge"; the seat's merge approval of #401 to #408, bottom-up,
by `.claude/skills/merge-procedure` as #402 amends it.** The squash-subject check's control was run first, inside the repo
(three STOPs, a real title passes). Each PR's checks were read on the head squashed (`--match-head-commit`), every one
`build COMPLETED SUCCESS`, and each rebased head's own `push` and `pull_request` runs were waited on, `completed success`.
Each next PR was retargeted to master before its base was deleted, and rebased `--onto origin/master` from its base's
ORIGINAL tip (given explicitly), its patch ids and its tree EQUAL to the original's. `delete_branch_on_merge` is `false`;
every deletion was `git push origin --delete`. No CI run died; none was re-run.

| PR | squash | ABSORBED (each: `control: PASS -- known-present tree found at <squash>; the search is not blind`) | head squashed | its original tip |
|---|---|---|---|---|
| #401 | `6ac568330b90` | `ABSORBED at 6ac568330b90dd8dc71581c4cb64fd327a9c534d` | `534faa48006e` (not rebased) | `534faa48006e` |
| #402 | `06065d27d735` | `ABSORBED at 06065d27d73529f48a6e08effc4448f47d01e8d0` | `1dfcbbf2dc5a` | `a23681bb28ea` |
| #403 | `ed113813d9f8` | `ABSORBED at ed113813d9f88e0a77b356820f5668f120509988` | `9db3560380a7` | `dee7a40f30cb` |
| #404 | `5f4426aecfb9` | `ABSORBED at 5f4426aecfb9e5ec0b7490dc6116762ec9291cdd` | `74f9ec8e4a5a` | `d5cb691c13bc` |
| #405 | `09852a541112` | `ABSORBED at 09852a54111272c4f66ca69c771928d572a9263a` | `19bb5d46b982` | `703242775857` |
| #406 | `7df59da09de8` | `ABSORBED at 7df59da09de864429ebba08dac007b7fef6a8849` | `5771fff4a28a` | `7d3089a9633e` |
| #407 | `42dec54b4446` | `ABSORBED at 42dec54b4446fad9c6b1a14478e813fb039cd5b1` | `9ef96c1ef5ee` | `9510280aa698` |
| #408 | `35023596ebeb` | `ABSORBED at 35023596ebebe4347d15797f30a7698bbacb8d13` | `148b570f19f3` | `2ca6c6ea4a7d` |

**Master's head `35023596ebebe4347d15797f30a7698bbacb8d13`, tree `ea04c3fbafd5f6418b625dc1221efb171f70ab2f`: EQUAL to the
tree the seat named.** Every merged branch deleted; `git ls-remote --heads origin` read `refs/heads/master` alone after.
#408's subject was given explicitly, since its PR title carried `(NOT RUN)`.

**A STEP NOT AS WRITTEN, AT #406: A MANGLED SUBJECT.** Squash `7df59da09de864429ebba08dac007b7fef6a8849` landed with the
subject **`C:/Program Files/Git/party and the party lifecycle (#406)`**; **the true title is `/party and the party
lifecycle`**. The cause was upstream of the merge: #406 was created from Git Bash with `--title "/party and the party
lifecycle"`, and MSYS path conversion rewrote the leading `/` into a Windows path before `gh` saw it; CC reported the
title from memory and never read it back. The subject check copied the PR title and passed it (neither empty, nor only
`(#N)`, nor `(NOT RUN)`). **STOPPED and reported before the next step.** The seat's ruling: the STOP was right; **master's
history is not rewritten** (no force-push to master, ever, for a subject line); the squash's body and its tree are right.
**#406's PR title was corrected on GitHub** (`MSYS_NO_PATHCONV=1 gh pr edit 406 --title …`, read back from the remote:
`/party and the party lifecycle`). For #407 and #408 the squash script also refused a subject carrying a drive path (its
control: the mangled subject STOPs, the true one passes), and each title was read from the remote before its squash.

### OWED FOR THE NEXT GATE (a NEW gate file)

- **SB2R:** the sidebar's refresh bound, predicted against a line that carries a tick (ruling 2).

### OWED RULES, THE FIRST PR OF THE NEXT STACK (not this notes branch)

- **The merge-procedure skill:** the subject check also refuses a subject containing a drive path (`Program Files`, or a
  letter, a colon and a slash); a PR title that starts with `/` is created with `MSYS_NO_PATHCONV=1`; **every PR title is
  read back from the remote after creation and again before its squash**; and **a report states a title only as read
  from the remote, never from memory** (the seat's addition).
- **`booting.md` step 9a:** the count is of the console feeder alone, or the booter names his own log monitor and stops it
  first (this boot read `2`, the second CC's own `tail -F`).

### OWED TOOLING

- **The run's restore puts back his vanilla `XpTotal`** as well as his level and bar (this run left it +36).
- **A block-click driver**, then MG3 (carried).

### OWED: A TWO-PLAYER GATE

For immunity between members, a heal withheld from an outsider, a summon defending a member, invite, join, kick, the cap of
6, promotion and offline removal. Ben has deferred it "for a few days".

### OWED CODE, CARRIED

- The void check's height (`SelfTestVoid` reads ±8 of his feet).
- The snap-back's free-space check.
- Tooltips unscaled by gear score: the lantern's, the seeds', the whistle's.
- Peaceful and the Blaze.

### OPEN FOR BEN

- **The sidebar's Gear Score rule** (one definition, `GearScore.averageOf`: a lone score-100 weapon shows 16).
- **The sidebar's 15-row limit** (a party of 5 or 6 drops the blanks from the bottom).
- **Damage no guard sees between allies** (TNT, lava, fire he lit).
- **A potion's effects on an ally.**
- **A status ticking when two players become allies.**
- **Whether XP is shared.**
- **The three new messages' wording** (full, promoted, removed for being offline).
- The items already open in GATE-tools's notes.
