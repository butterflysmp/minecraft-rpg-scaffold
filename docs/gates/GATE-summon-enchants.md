# GATE — THE FIRST SUMMONER WEAPON ENCHANTS: EMPOWER, THICK SKIN, SOUL BOND (2026-12-08)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The gate
of the seat's brief of 2026-12-08, "THE FIRST SUMMONER WEAPON ENCHANTS: EMPOWER, THICK SKIN, SOUL BOND (BUILD)", PR d.
**Every prediction below was written before any boot.** No boot without the seat's approval from origin and Ben's own
"ready". The scenario is `paper/src/main/resources/selftest/GATE-summon-enchants.yml`. Two tests hold it:
- `GateSummonEnchantsCommandTest`: the queue, the lint, the prelude and where the enchants go in it, SAFETY's shape, the
  press rule, no teleport in a saddle, and the parse table.
- `GateSummonEnchantsNumbersTest`: every BINDING number, EXECUTED on the SHIPPED content (the real enchant, weapon and
  summon loaders) and on the scenario's OWN staging (its score, its enchant levels, each zombie's `attack_damage`), parsed
  from the file, never typed.

**No frozen gate or old scenario is edited.** `GATE-rideable-wolf-R.md` and its scenario are untouched; this gate reads
its PRELUDE as a list (`GateRideableWolfRCommandTest.PRELUDE`) and does not copy it by hand.

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each row names its writers.

**GAME MODE: SURVIVAL, every row.** Every row is AUTO: driven, a reading of the server, never of the client. **NO ASK.**
**THREE ROWS WOUND HIM, OR WOULD IF THE BOND FAILED** (SE3, SE4, SE5), within SAFETY (below): 7.550 at the worst, executed.

**THE STACK**, each PR on the one below, on `ride/m-gate-r` `ffd9cb72` (#514):
- **#515 `ench/a-empower-thick-skin`** `041ba093` (C1-C4, E1-E3, T1-T2): FULL, reason 1 (`core/**/summon/**`,
  `paper/**/summon/**`); also reason 5 (a new effect each).
- **#516 `ench/b-soul-bond`** `78b505e1` (S1-S8): FULL, reason 1 (`core/**/summon/**`, `paper/**/adapter/**`,
  `paper/**/summon/**`, `RpgListeners.java`); also reasons 5 and 6.
- **No `ench/c-probes`:** every line the rows bind already has a writer (THE CLOCK).
- This branch, **`ench/d-gate`**: LIGHT. This document, its R0b script, its scenario and index line, two tests, the shared
  tests' counts and `docs/PLAYTEST.md`.

**LIGHT PRs, listed and not rowed:** `ench/d-gate`.

**THE PRELUDE** is GATE-rideable-wolf-R's, word for word, in the four whistle rows (SE1, SE3, SE4, SE5), **with ONE
insertion (CC'S CALL):** the row's `rpg enchant` lines, after `rpg mana refill` and before `return`. All three enchants are
captured AT THE CAST (C2), so they must be on the whistle before its `use`. The insertion is `rpg enchant clear`, then each
enchant's `candidate`, `level` and `active` (slot 0, then slot 1: after `clear` the dev command opens only the next slot),
then `rpg enchant show`. The alternative is enchanting after the prelude and casting again, which puts a second cast and
a `replace` in every row. **PREDICTED, every whistle row:** the prelude's `RIDEPROBE … vehicle=none … him=<X>.500 201.000
<Z>.500 body_at=<X+2>.500 201.000 <Z>.500 …`; **a row whose first probe reads otherwise is VOID**. W = F + (2, 0, 0).
`GateSummonEnchantsCommandTest.lintClean_everyWhistleRowOpensWithThePrelude_theEnchantsBeforeTheCast`.

**EVERY ROW BEGINS FROM A CLEARED COOLDOWN:** its `clear_state` clears every cooldown of his (`SelfTestDrivers.clearState`,
`cooldowns.clear`, READ), so the whistle's call (400) is not waited out between rows.

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

| rule | why it is not read here | held by |
|---|---|---|
| **S4: another PLAYER's hit stays his** | a second player | `SoulBondTest.s4_whatHisSummonTakes` (the 20-line table), `s4_theSortReadsTheVoidFirst…` |
| **S4: a SUMMON's hit on him stays his** | no shipped summon harms its owner (`MobHostility.harms(SUMMON, PLAYER, …)` false) | `SoulBondTest.s4_whatHisSummonTakes` |
| **S4: a heal, or a zero, stays his** | no row heals him seated | `SoulBondTest.s4_aHealOrAZeroStaysHis` |
| **S4: a world or self hit (a fall, fire) seated is the summon's** | no row stages one; the brief's rows are mob hits | `SoulBondTest.s4_whatHisSummonTakes`, `s4_theSortReadsTheVoidFirst…`; `SoulBondWiringTest` |
| **S4: seated on SOMEONE ELSE'S bonded summon stays his** | a second player | `SoulBondWiringTest.s5_theRedirectAsksTheStoreTheVehicleAndTheRule…` (`seatedOnOwn`, mutation `s5owner`) |
| **S7: the void tick stays his; `/kill` never reaches the seam** | the pad is not the void; nothing kills him | `SoulBondWiringTest.s7_onlyTheVoidTickIsToldItIsTheVoid`; `SoulBondTest` (VOID first) |
| **S7: an unbonded summon is never reduced** | SE1 and SE2 cast unbonded summons and no row hits them | `SoulBondTest.s3_theReductionIsOneMultiplication` (0 percent) |
| **S2 and C3: the pools** (Soul Bond only on the whistle; the three on each summoner weapon) | a roll is random | `SoulBondContentTest.c3_…`, `c4_…`; `EmpowerThickSkinContentTest.c3_…`, `c4_…`; `EnchantQuantityGateTest` |
| **E2 and T2 on the Mini Golem; T2 on the lantern** | the rows read the whistle and one lantern spawn | `EmpowerThickSkinContentTest.e2_…`, `t2_…` |
| **E3: Empower adds no wielder hit; Kinetic Tremors stays barred** | no row presses a melee | `EmpowerThickSkinContentTest.e3_…` |
| **The tooltips** (SEAT PLACEHOLDER wording) | the client draws them | `EmpowerThickSkinContentTest.c1_…`, `SoulBondContentTest`, `TrueTooltipsConsistencyTest` |

## THE CLOCK (READ)

The lines the rows bind, each with its writer (READ):
- **`SUMMON spawn owner=<him> weapon=<w> body=<b> at=<x y z> summon=<id> score=<s> health=<h> damage=<d>`**
  (`SummonTrace.spawn`, written by `SummonService` after the store places the summon).
- **`SUMMON hit owner=… weapon=… body=… at=… victim=<v> authored=<a> score=<s> sent=<d> crit=none class=0 level=0
  element=<e> tick=<t>`** (`SummonTrace.hit`, `SummonBites.bite`): `sent=` is the stored `damage`.
- **`SUMMON bond-reduced owner=… weapon=… body=… at=… percent=<p> in=<i> out=<o> tick=<t>`** (#516, `SummonTrace.bondReduced`,
  written in `BukkitCombatant.Handle.applyNow` once per hit that reaches a bonded summon's health, before the store).
- **`RIDE bond rider=<him> body=<b> in=<i> took=<t> source=<mob|world_or_self> tick=<t>`** (#516, `SummonTrace.rideBond`,
  written by `takenByBond` AFTER the hit on the body returns). `took=` is that hit's `DamageOutcome.dealt()`, the amount
  that landed, **not capped at what the body had left** (executed, SE5).
- **`RIDE dismount rider=<him> body=<b> reason=death tick=<t>`** (`SummonRides.dismounted`, via `SummonRemovals.remove`'s
  `eject` with `SummonRide.of(DEATH)`), then **`SUMMON removed … cause=death`** (`SummonRemovals`), from
  `onSummonBodyDeath`. The summon's death is reached INSIDE the hit: `MobDeathSystem.onChange` calls `setHealth(0)`, and
  on 26.3 `CraftLivingEntity.setHealth(0)` calls `LivingEntity.die` in the same call (READ, javap, bytecode 111-131). That
  `die` fires `EntityDeathEvent` before it returns is INFERRED. **So the binding clause is the TICK: `RIDE dismount`'s
  tick equals `RIDE bond`'s;** the order of the lines is REPORTED.
- **`HURT before=<b> after=<a> defense=<d> dealer=<id> dealerType=<type>`** (`SelfTestBlast.hurtLine`, fed by
  `SelfTestDamageTap` from the health store's DAMAGE changes **to a player only**). A redirected hit never changes his
  health, so it writes NO `HURT` line: that absence is S5's witness.
- **`SUMMONPROBE weapon=<w> body=<b> alive=<bool> health=<cur>/<max> …`** (`SelfTestDrivers.probeSummon`), `SELF
  customHP=<cur>/<max> …` (`probeSelf`), `RIDEPROBE …` (`SelfTestRide`). They never judge.

**HIS HEALTH FIGURE** (`SELF customHP=`) witnesses only that it did not move between two probes around a redirected hit
(SE4, SE5), never what a hit did to him: only `HURT` does that, in SE3.

## WHAT BEN TYPES

**Nothing, until "R0 PASSED".** Then he logs in, stands anywhere, and types ONE command:
**`/rpg selftest summon-enchants`**. Its setup takes him to the pad.

He watches SE1 to SE5. **At SE4 a gold line tells him to keep his hands off his mouse and keys** (in a saddle his client
sends his yaw every tick, and the driven ride steers by it): "The next two rows ride your wolf for you: keep your hands
off your mouse and keys until the test ends." (CC's wording.) **There is no question at the end.** Then `/stop`, and
nothing else.

What the rows change, and what the run puts back: his class mage, RPG level 2, max summons reset; the whistle or the
lantern at score 100 with the row's enchants; armour slots emptied; night, clear weather, difficulty normal; the run's
restore puts each back. No row builds a block. **Three rows aim a hit at him** (SAFETY); in SE4 and SE5 the wolf takes it.

**What appears on the pad:** his wolf, his blaze (SE2), and six NoAI zombies. Not one can move or attack him; the three
`damage` lines that name him are the only hits he can take.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #501 to #516 and `ench/d-gate`, each EQUAL to what the seat
   diffed; CI green on each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing; `git
   rev-parse HEAD` equals `ench/d-gate`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
   named for the boot's date and `-pre-summon-enchants`, with file and copy counts. Also:
   - his profile file's bytes and SHA-256;
   - his `.dat`'s `playerGameType` (**0**, SURVIVAL), read by the server jar's own `NbtIo` from a scratchpad copy;
   - `run\logs\latest.log` copied to the scratchpad, its `[Rpg] Build:` line quoted (R0e's reference: the last boot, of
     `50fa5119`, read 2026-12-08 when this gate was written; **if it is another build's by the boot, say which**).
5. The world's saved difficulty, time and weather, before and after.
6. Config `dev-pack-on-join: true`; no `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
   mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
9. R0 read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is read**;
   his first `joined the game` time beside it.
10. **Ben types `/rpg selftest summon-enchants`, once.** Then `/stop`.
11. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile file and the world read again against the backup.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; no line naming `26.1.2`.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; no line names `2.13.0`.
- **R0c:** `[Rpg] Build: <sha>`, `ench/d-gate`'s head, shortened, and the tree it was built from named in the report.
  Not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs/gates/GATE-summon-enchants-r0b.ps1` (a FORWARD-slash path) on the
  DEPLOYED jar. **PREDICTED: 12 `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`; 18 lines.** The
  absent needle's control is the third block's first line: the same class and the same message's start. Each needle was
  read on this branch's local build by the script itself (the report quotes its output).
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and
  `Catalogue:` line, timestamps stripped and sorted, `diff`ed against the log of carried state 4 (the boot of `50fa5119`).
  **PREDICTED: ONE LINE MOVES, the `Loaded …` line, and only its `40 enchants` becomes `43 enchants`** (+3 enchant files:
  `empower.yml`, `thick_skin.yml`, `soul_bond.yml`). `git diff --name-status 50fa5119 HEAD -- paper/src/main/resources/content`
  reads three `A` (those three) and one `M` (`bone_whistle_wolf.yml`, by #512's `vertical` key and comments: a key, not a
  file). The reference's line, quoted 2026-12-08: `Loaded 13 abilities, 66 visuals, 5 statuses, 7 elements, 40 enchants,
  4 pools, 8 fragments, 7 aspects, 32 weapons, 1 shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10
  recipes, 1 ores, 4 vein sizes`. **If the reference log is not that boot's, say which build it was.**
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 811 scenarios across 92 gates […,
  rideable-wolf-r, summon-enchants]`: 806 across 91 before it, plus this gate's 5 rows
  (`SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`). The reference boot read 801 across 90 (it predates
  `rideable-wolf-r`).
- **R0g:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO.
- **R0h, NAMED ABSENCES, read before his join:** **0** `[Rpg]` lines at WARN or above; **0** stack traces naming our
  package; **0** each of `Refusing`, `Skipping`. **The WARNs this stack could cause, READ:** an enchant file the loader
  refuses (`Skipping malformed enchant`, `EnchantLoader`): the three load through the real loader
  (`EmpowerThickSkinContentTest.c4_…`, `SoulBondContentTest.c4_…`), so 0.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `RIDE `, **0** `SUMMON ` and **0** `HURT ` lines.
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT ONLY**: every command of the table below fed to the
  console as written there, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row.
  **PREDICTED, by COUNT:** 2 `[Server]` lines (`PARSECHECK BEGIN`, `PARSECHECK END`); **exactly 1 parse reply** in the log
  after `Done`, the control's (`Expected double`); the 17 `rpg` rows reply as refusals of the console, **0** of them a
  parse error. **New to any boot:** the `damage @e[type=minecraft:wolf,…] … by @e[tag=…,limit=1]` form, the `damage @s
  … by @e[tag=…,limit=1]` form, and `summon zombie … attributes:[{id:"minecraft:attack_damage",…}]`. Under the guard
  nothing executes: from the console `@s` is no entity.
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (50), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-summon-enchants.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 50 (33 vanilla, 17 `rpg`;
`GateSummonEnchantsCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 50).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=p3,limit=1]` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=p3,limit=1]` |
| 2 | `damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=p5,limit=1]` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=p5,limit=1]` |
| 3 | `damage @s 0.2 minecraft:mob_attack by @e[tag=q3,limit=1]` | `execute if entity @s run damage @s 0.2 minecraft:mob_attack by @e[tag=q3,limit=1]` |
| 4 | `damage @s 0.2 minecraft:mob_attack by @e[tag=q4,limit=1]` | `execute if entity @s run damage @s 0.2 minecraft:mob_attack by @e[tag=q4,limit=1]` |
| 5 | `damage @s 0.2 minecraft:mob_attack by @e[tag=q5,limit=1]` | `execute if entity @s run damage @s 0.2 minecraft:mob_attack by @e[tag=q5,limit=1]` |
| 6 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 7 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` |
| 8 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 9 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 10 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 11 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 12 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 13 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 14 | `kill @e[tag=p3,distance=..48]` | `execute if entity @s run kill @e[tag=p3,distance=..48]` |
| 15 | `kill @e[tag=p5,distance=..48]` | `execute if entity @s run kill @e[tag=p5,distance=..48]` |
| 16 | `kill @e[tag=q3,distance=..48]` | `execute if entity @s run kill @e[tag=q3,distance=..48]` |
| 17 | `kill @e[tag=q4,distance=..48]` | `execute if entity @s run kill @e[tag=q4,distance=..48]` |
| 18 | `kill @e[tag=q5,distance=..48]` | `execute if entity @s run kill @e[tag=q5,distance=..48]` |
| 19 | `kill @e[tag=s1a,distance=..48]` | `execute if entity @s run kill @e[tag=s1a,distance=..48]` |
| 20 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 21 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 22 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 23 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 24 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 25 | `rpg enchant active 0 0` | `rpg enchant active 0 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg enchant active 1 0` | `rpg enchant active 1 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `rpg enchant candidate 0 empower` | `rpg enchant candidate 0 empower`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 28 | `rpg enchant candidate 0 soul_bond` | `rpg enchant candidate 0 soul_bond`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 29 | `rpg enchant candidate 1 thick_skin` | `rpg enchant candidate 1 thick_skin`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 30 | `rpg enchant clear` | `rpg enchant clear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 31 | `rpg enchant level 0 0 1` | `rpg enchant level 0 0 1`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 32 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 33 | `rpg enchant level 1 0 3` | `rpg enchant level 1 0 3`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 34 | `rpg enchant show` | `rpg enchant show`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 35 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 36 | `rpg give blaze_lantern` | `rpg give blaze_lantern`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 37 | `rpg give bone_whistle` | `rpg give bone_whistle`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 38 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 39 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 40 | `rpg maxsummons reset` | `rpg maxsummons reset`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 41 | `rpg playerxp set @s 2 levels` | `rpg playerxp set @s 2 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 42 | `summon zombie ~3.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["s1a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["s1a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 43 | `summon zombie ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p3","selftest"],attributes:[{id:"minecraft:attack_damage",base:2.0}]}` | `execute if entity @s run summon zombie ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p3","selftest"],attributes:[{id:"minecraft:attack_damage",base:2.0}]}` |
| 44 | `summon zombie ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p5","selftest"],attributes:[{id:"minecraft:attack_damage",base:35.4}]}` | `execute if entity @s run summon zombie ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p5","selftest"],attributes:[{id:"minecraft:attack_damage",base:35.4}]}` |
| 45 | `summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q3","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.002}]}` | `execute if entity @s run summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q3","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.002}]}` |
| 46 | `summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q4","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.1}]}` | `execute if entity @s run summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q4","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.1}]}` |
| 47 | `summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q5","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.2}]}` | `execute if entity @s run summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q5","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.2}]}` |
| 48 | `time set 18000` | `execute if entity @s run time set 18000` |
| 49 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 50 | `weather clear` | `execute if entity @s run weather clear` |

<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

**Frame:** F is his feet at each row's stand, the pad's `/rpg selftest` stand, centred on its block by the prelude, at
y 201 (`FLOOR_Y` 200 + 1). x is east and z is south. **W = F + (2, 0, 0)**, the prelude's wolf. The preflighted box is
`-2 -12 24 12`: x −2..24, z −12..12 from F. The pad's interior is x −2..45, z −13..13.

| what | where, from F | in the preflight box and the pad | source |
|---|---|---|---|
| his stand, every row | (0, 0) | yes | the prelude |
| the wolf's place, W (SE1, SE3, SE4, SE5; in SE4 and SE5 he sits on it there) | (2, 0) | yes | the prelude |
| s1a, SE1, a NoAI zombie | (3.5, 0): 1.500 from W | yes | `GateSummonEnchantsNumbersTest.se1_…` |
| SE1's bite (ACTS: 26.450 to each body bitten; reach 3.0, arc 120, from W) | x ≤ 5.0, \|z\| ≤ 3.0 | yes | the shipped wolf (`GateRideableWolfRNumbersTest`) |
| SE2's blaze (hovers 1.5 above his feet, 2.0 beside him: the lantern's file) | within 2.0 of F | yes | `blaze_lantern_blaze.yml` |
| p3 (SE3) and p5 (SE5), NoAI zombies, `attack_damage` 2.0 and 35.4 | (6, −3) | yes | `se3_…`, `se5_…` |
| q3, q4, q5 (SE3, SE4, SE5), NoAI zombies, `attack_damage` 0.002, 0.1 and 0.2 | (6, 3) | yes | `se3_…`, `se4_…`, `se5_…`, `safety_…` |
| a wolf bite on p or q, if the hit makes it target one (REPORTED, not predicted) | within 3.0 of (6, ±3): x 3..9, z −6..6 | yes | the shipped bite's reach |
| the `damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest]` selector | a radius of 8 about F that only SELECTS; the one body it acts on is his wolf at W | yes (W) | the prelude puts the wolf at W |

**Every `damage` acts on ONE body named by the command:** him (`@s`) or the nearest wolf. It is not a radius that acts.

## SAFETY — THE SUM THAT PRICES DAMAGE TO BEN: 7.550 AT THE WORST, EVERY TERM EXECUTED

**Three steps aim a hit at him**, each a scripted melee of a NoAI zombie (`damage @s 0.2 minecraft:mob_attack by
@e[tag=<q>,limit=1]`). Its price is the zombie's SEEDED attack, not the command's 0.2 (READ: `onMobMeleeAttack` prices an
`ENTITY_ATTACK` from `stats().attackValue` of the dealer, seeded `MobScaling.attackDamage(attribute, false, true, score)`),
then his defence. **S-1, executed** (`GateSummonEnchantsNumbersTest.safety_threeHitsAimedAtHim_theirWorstSumIs7Point550`,
parsing each `attack_damage` and each `damage @s` from the file):

| term | attack | at score 100 (the pad's, READ) | **at the WORST: score 500 (S-3), the bond failing, defence 0** |
|---|---|---|---|
| SE3, q3 (on foot: his by S7) | 0.002 | 0.010 | **0.050** |
| SE4, q4 (seated: the wolf's by S4) | 0.1 | 0.500 | **2.500** |
| SE5, q5 (seated: the wolf's by S4) | 0.2 | 1.000 | **5.000** |
| **THE SUM** | | 1.510 | **7.550 ≤ 20.000** |

- **S-3, READ:** a vanilla-summoned pad zombie with no stored score rolls `DimensionGearScore.of(OVERWORLD, d)` = **100 at
  every distance** (re-read on this branch, 2026-12-08). The worst is priced at `MobGearScore.CAP` 500 all the same.
- **The bond failing** is the worst: every term counted as his. His defence is counted 0 (`Defense.applyDefense` only
  lowers).
- **The two hits on the WOLF** (p3, p5) name it by `type=minecraft:wolf` and cannot reach him: they are not terms.
- **Every mob is NoAI and tagged:** six zombies (s1a, p3, q3, q4, p5, q5). None moves or attacks. His wolf and his blaze
  never harm him (`MobHostility.harms(SUMMON, PLAYER, …)` false). Spawning is off; the four vanilla hostile types are
  killed in the setup. **A `HURT` line other than SE3's is a finding.**
- `GateSummonEnchantsCommandTest.safety_threeHitsAtHim_theRestAtTheWolf_everyMobNoAI_noAsk` holds the shape: exactly those
  three `damage @s`, two on the wolf, no `rpg damage`, no `kill @s`, every summon a NoAI tagged zombie.

### SE1 — EMPOWER III AND THICK SKIN III ON THE WHISTLE: THE SPAWN, THEN A BITE (E2, T2). AUTO, SURVIVAL

**Staging:** the prelude with Empower III in slot 0 and Thick Skin III in slot 1 (`rpg enchant show` prints both); then
s1a at (3.5, 0), NoAI; his order on s1a: `aim: s1a`, then `reload` (the whistle's left click).

**The sum** (gate-rows, *A DAMAGE PREDICTION NAMES EVERY TERM*): a summon's hit carries no class, level, charge or crit
(the line's `class=0 level=0 crit=none`); `sent = damage = 23 × 100/100 × (1 + 15/100)` = **26.450** (Empower III, the only
damage enchant active), executed. Its health: `160 × (1 + 60/100)` = **256.000**, executed.

**Lines** (`se1_empowerAndThickSkinIII_onTheWhistle_256And26Point450`):
- At the cast: **`SUMMON spawn … weapon=bone_whistle … summon=bone_whistle_wolf score=100 health=256.000 damage=26.450`**.
- The prelude's probes, then **`SUMMONPROBE weapon=bone_whistle … alive=true health=256.000/256.000 …`**.
- From the order to the read 60 ticks later: a `SUMMON bite … hits=1`, and its **`SUMMON hit … victim=<s1a> authored=23.000
  score=100 sent=26.450 crit=none class=0 level=0 element=kinetic`**. A second bite in the window (40 ticks apart) is
  REPORTED, each with the same `sent=`.
- **Deleted:** without E2, `damage=23.000` and `sent=23.000`; without T2, `health=160.000` (the control in the same test).

### SE2 — EMPOWER III ON THE BLAZE LANTERN (E2 on a second summon). AUTO, SURVIVAL

**Staging:** the lantern given, held, at score 100, Empower III in slot 0; the view set; `use`.

**Lines** (`se2_empowerIII_onTheLantern_1Point15TimesItsFile`):
- **`SUMMON spawn … weapon=blaze_lantern … summon=blaze_lantern_blaze score=100 health=160.000 damage=34.500`**: 1.15 ×
  its file's `damage: 30` at score 100 (30.000), executed; its health is its file's, unchanged (no Thick Skin).
- `SUMMONPROBE weapon=blaze_lantern … alive=true health=160.000/160.000 … entity=blaze …`.
- **Deleted:** `damage=30.000`.

### SE3 — SOUL BOND III, NOT RIDING: A MOB'S HIT ON THE WOLF, THEN ONE ON HIM (S3, S4, S7). AUTO, SURVIVAL

**Staging:** the prelude with Soul Bond III in slot 0; p3 (`attack_damage` 2.0) at (6, −3) and q3 (0.002) at (6, 3), NoAI.
A probe of the wolf and of him; p3's scripted melee on the WOLF; a probe; q3's scripted melee on HIM; a probe.

**Lines** (`se3_notRiding_theWolfTakes7OfTen_hisOwnHitIsHis`):
- `SUMMON spawn … health=160.000 damage=23.000`; `SUMMONPROBE … health=160.000/160.000`.
- The `damage` reply is REPORTED (on a summon it reads `Target is invulnerable to the given damage type`, and the hit still
  lands: gate-rows).
- **`SUMMON bond-reduced owner=<him> weapon=bone_whistle body=<wolf> at=… percent=30 in=10.000 out=7.000 tick=<t>`**: p3's
  melee priced 10.000 (2.0 × 5 at score 100, `SummonHitPrice.of`'s melee arm), × 0.7 once.
- **`SUMMONPROBE … health=153.000/160.000`** (night: nothing else moves it. A summon's health is our store's, and READ:
  `HealthRegenSystem` starts per player only, `onJoin` and `onRespawn`; on 26.3 `Wolf.class` calls no heal, only
  taming's `setHealth(getMaxHealth)`).
- Then q3 on him, on foot: **`HURT before=0.010 after=<a> defense=<d> dealer=<q3> dealerType=zombie`**, `after=` and
  `defense=` REPORTED. **NAMED ABSENCE: no `RIDE bond` line in the row.**
- **Deleted:** without S3, `out=` is absent and the probe reads `150.000/160.000`; with the redirect applying on foot, no
  `HURT` line and a `RIDE bond` line.

### SE4 — DRIVEN, SOUL BOND III, RIDING: A MOB'S HIT ON HIM IS THE WOLF'S (S4, S5, S8). AUTO, SURVIVAL

**Staging:** the prelude with Soul Bond III; q4 (`attack_damage` 0.1) at (6, 3), NoAI; his hand emptied, the hands-off
TELL, `tp @s ~ ~ ~ -90 0`, one tick, `mount`. In the saddle: probes of the ride, the wolf and him; q4's scripted melee on
HIM; the same probes; Shift.

**Lines** (`se4_riding_theWolfTakes0Point350_ofHis0Point500`):
- `RIDE mount … result=mounted` and `RIDEPROBE … vehicle=<wolf>`.
- Before the hit: `SUMMONPROBE … health=160.000/160.000`; `SELF customHP=<h>/<m>`.
- At the hit, both on the hit's tick: **`SUMMON bond-reduced … body=<wolf> … percent=30 in=0.500 out=0.350 tick=<t>`**,
  then **`RIDE bond rider=<him> body=<wolf> in=0.500 took=0.350 source=mob tick=<t>`** (the same `t`).
- **NAMED ABSENCE: no `HURT` line in the row.** After the hit: **`SELF customHP=<h>/<m>`, the same figure** as before it;
  **`SUMMONPROBE … health=159.650/160.000`**; `RIDEPROBE … vehicle=<wolf>` (still aboard).
- Shift: `RIDE dismount … reason=sneak`.
- **Deleted:** without the redirect (S5), a `HURT before=0.500` line and no `RIDE bond`; without S3 inside it, `took=0.500`
  and `159.500/160.000`.

### SE5 — DRIVEN, SOUL BOND I, RIDING: THE HIT THAT EMPTIES THE WOLF (S6). AUTO, SURVIVAL

**Staging:** the prelude with Soul Bond I; p5 (`attack_damage` 35.4) at (6, −3) and q5 (0.2) at (6, 3), NoAI; mounted as in
SE4. In the saddle: p5's scripted melee on the WOLF; probes; q5's scripted melee on HIM; probes.
**CC'S CALL (a STOP-flagged deviation from the brief's literal row):** the wolf's least health at score 100 is 160
(`GearScore.MIN` 100, no Thick Skin), so a hit AIMED AT HIM that empties a whole wolf cannot fit SAFETY's 20 (executed: the
worst q5 is 5.000, 0.9 of it is far below 160). So p5's hit, which names the WOLF, first leaves it at 0.700; then q5's hit
on him empties it. The alternative is a hit on him over 177.778, which SAFETY refuses.

**Lines** (`se5_bondI_theHitThatEmptiesTheWolf_isAbsorbedWhole`):
- p5 on the wolf: **`SUMMON bond-reduced … percent=10 in=177.000 out=159.300`**; `SUMMONPROBE … health=0.700/160.000`.
  `SELF customHP=<h>/<m>`.
- q5 on him, all on ONE tick `t`: **`SUMMON bond-reduced … percent=10 in=1.000 out=0.900 tick=<t>`**; the wolf's death:
  **`RIDE dismount rider=<him> body=<wolf> reason=death tick=<t>`** and **`SUMMON removed … cause=death`**; and
  **`RIDE bond rider=<him> body=<wolf> in=1.000 took=0.900 source=mob tick=<t>`**. Their order is REPORTED (THE CLOCK).
- **`took=0.900`, not 0.700:** the emptying hit is absorbed whole and nothing carries over to him (S6). `dealt` is the
  amount that landed, uncapped (executed).
- **NAMED ABSENCE: no `HURT` line in the row.** After: `SELF customHP=<h>/<m>`, the same figure; `SUMMONPROBE none …`
  (the store let it go); `RIDEPROBE … vehicle=none`.
- **Deleted:** with a carry-over, a `HURT` line in the row (its figure depends on how the carry-over is written, so it
  is not predicted); without the redirect, `HURT before=1.000` and the wolf alive at `0.700/160.000`.

## SEAT PLACEHOLDERS AND CC'S CALLS IN THIS GATE

Each is the seat's or CC's, dated 2026-12-08, never Ben's:

- **The enchant lines inside the prelude** (THE PRELUDE): CC'S CALL. The alternative is a second cast after the prelude.
- **SE5's pre-wound of the wolf** (SE5): CC'S CALL, **STOP-flagged for the seat**: the brief's "a hit empties the wolf" is
  read as "the hit on him that empties it", staged after a hit on the wolf that never names him.
- **SE4's TELL text:** CC's wording.
- **The zombies at (6, ±3)**: CC'S CALL, so that any bite the hit provokes stays inside the preflight box.
- **SE2 reads the lantern's spawn line only**; no bolt is fired (its damage is the stored figure, as the whistle's bite
  shows in SE1). The alternative is a bolt row, which needs a target in the blaze's sight.
- **No row stages a world hit seated** (a fall): the brief's rows are mob hits; `SoulBondTest` holds the sort.
- **Icons and tooltip words of all three enchants** are the seat's PLACEHOLDERS (#515, #516), unread here.

**Status, appended 2026-12-10: NOT RUN. The boot was withdrawn by the seat (its prelude's clause voided
GATE-rideable-wolf-R's rows). Its rows are carried, with a corrected prelude, by GATE-wolf-enchants.**

Status, appended 2026-12-10: its rows SE1 to SE5 ran in GATE-wolf-enchants on b72733cc, and passed there.
