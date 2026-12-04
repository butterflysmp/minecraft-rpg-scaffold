# notes.md — GATE-paper-26.3 (DRAFT), every number, every source row, what could not be done

Scratch: the drafting session's scratchpad. The repo was not edited; nothing was
committed, pushed or booted; `run\` was only listed.

## 0. THE TREE EVERYTHING BELOW WAS EXECUTED ON

- `git archive fix/phage-readfor-26.3` (`f46600a3523ea835b0b48b1da0edc3d32ccfcf1c`) extracted to `scratchpad\tree\`.
- `./mvnw -o -q clean install` there: **EXIT 0**. Surefire totals (summed from `*/target/surefire-reports/*.txt`):
  **core 3151 run, 0 fail, 0 error, 1 skipped; storage 124, 0/0/0; paper 3041, 0/0/0.** (paper 3041 = the account's 3034 at
  #436 + `PhageReadForTest` 3 + `WeaponLeftClickListenerTest` 3 + `WeaponLeftClickWiringTest` 4 − `WeaponSwingListenerTest`
  3.) **Every test cited below ran green in that run** — "green on this head" in the gate means this run.
- `install` also wrote the rpg-core/storage/paper SNAPSHOT artifacts into `~/.m2` (outside the repo). Noted because it
  is a side effect; the repo's own build uses the reactor.
- **The working tree moved while this draft was written:** it was on `fix/phage-readfor-26.3`; it is now on
  `fix/particle-force-26.3` (`d38d8bc0`, P1) above `b51146fd` (`docs/reads-26.3-step1b`, PR E), both by another session.
  The archive above is unaffected. Reads of `docs/accounts/reads-26.3.md` early in this draft were of the #439 version
  (1127 lines); the hand-read S7 verdicts the damage rows cite are from the step-1b version (1558 lines), as the research
  agent read them.

## 1. EVERY BOUND NUMBER, AND THE EXECUTION IT COMES FROM

| row | figure | executed by | the figure as executed |
|---|---|---|---|
| R0d | 6/0, 4/0, 3 PRESENT (15 lines) | `GATE-paper-26.3-r0b.ps1` (PowerShell) on `tree\paper\target\rpg-0.1.0-SNAPSHOT.jar` | as predicted (output in §6) |
| R0f | 737 scenarios, 81 gates | the loader's count in bash over `tree\…\selftest\index.yml` + each `GATE-<g>.yml` (top-level keys − setups) | `gates=81 keys=818 rows=737`; CONTROL on the unchanged repo files: `gates=80 rows=728` (= GATE-login-health R0d's reading); `SelfTestScenariosTest` (tree copy, this gate added) loaded with `refusals == []` |
| AR1 | M 350.0, V 300.0 | NOT re-executed here (his files are under `run\`, not readable in this task); GATE-login-health's carried state 5 executed it on 2026-12-03 and the boot re-read it equal; the gate's carried state 6 re-executes it at the boot | — |
| AR1 | `result=300.000` | jshell, `HealthArrival.arrival(OptionalDouble.of(300.0), 350.0, 0.0)` on `tree\core\target\classes` | `arrival=300.000` |
| AR1 | vanillaMax 26.000 | jshell, `HeartScale.heartCount(350.0)` | `hearts=13` (× 2 = 26) |
| AR1 | vanillaHealth 22.286 | jshell, `HeartScale.filledHearts(300.0, 350.0) * 2`, cast to float and back | `filled2=22.285714285714285 asFloat=22.285715103149414 fmt=22.286` |
| AR1 | the whole line | jshell, `HealthArrival.line("BaronVonYeetus", JOIN, 300, 350, 0, 300, 0)` | `HEALTH ARRIVAL player=BaronVonYeetus cause=join target=300.000 max=350.000 net=0.000 result=300.000 tick=0` |
| LC1 | `damage 249` | `DurabilityTest.clampNeverReachesTheMaximumSoAWeaponCanNeverBeDestroyed` | `assertEquals(249, Durability.clamp(9999, IRON_SWORD))`, `IRON_SWORD = 250` |
| LC1/LC2 | the notice's text | **no test**: READ, `BrokenNotice.notify` (`"Your weapon is broken -- repair it before using it."`, GRAY); read by GATE-vanilla-bows VX5R2 as `REPLY "Your weapon is broken -- repair it before using it." [gray]` | — (a READ, and a prior reading) |
| LC1 | throttle 40 | READ, `BrokenNotice.THROTTLE_TICKS = 40` | — |
| DM1 | `sent=23.000`, `27.000/50.000`, `50.000` | `UndeadMeleeGateArithmeticTest.theSwingOnTheCow`, `.theBodiesMaxes`, `.hisMaxAndLevelAtOne` | `assertEquals(23.0, sent)`; `assertEquals(27.0, 50.0 - sent)`; `assertEquals(50.0, MobScaling.maxHealth(10.0, false, false, 100))`; `assertEquals(0.0, LevelBonus.at(1).weaponDamage())` |
| DM2 / S-1 | `before=0.010 after=0.010` | jshell (S-1 allows it) on `tree\core\target\classes`, `exec-s1.jsh` | `attack@100=0.01`, `after@100=0.01`, `fmt=0.010` |
| DM2 / S-3 | 0.050 at the worst score | the same jshell: `MobScaling.attackDamage(0.002, false, true, 500)`, `Defense.applyDefense(·, 0)`; 500 = `GearScore.HARD_CAP` (READ) | `attack@500=0.05`, `after@500=0.05`. (A probe at 1000 threw in `MobScaling.gsFactor`: above the cap, as the cap says.) |
| SM1 | the offer line, 137/2031, 137/1561, `v1;unbreaking=2:0`, names and lore | `ToolsGateArithmeticTest.tl3_theOfferWhole_theCarryAsEquality_andThePlainControl` | per the research agent's quotes: `Decision(UPGRADE, "netherite_pickaxe")`, `NOT_OURS` for the plain, `"v1;unbreaking=2:0"`, `"Netherite Pickaxe"`, the lore string, `Durability.clamp(137, 2031) == 137`; 1561/2031 are typed READ constants |
| SU1 | A ∈ [S, S+1]; shots A, +4, +8, +50, +54, +58; 730.000/1000.000; 36.000; 18.000 | `ToolsGateArithmeticTest.bl3rar_everyShotTheWaitsReach_andTheHealthWithScorch`, `ToolsGateScorchScheduleTest.threeBurnsBeforeTheRead_theFourthAfter_atEveryFlightAndBothParities` | as quoted in the agent's report; **these tests read GATE-tools.yml's waits; SU1's 21 steps were diffed EQUAL to BL3RAR's (§4)**, so the file's own waits are the same waits. The every-other-tick premise is the helper's `t += 2`, not a measurement |
| SU1 | the parity clause | **UNBOUND by a test**: it is the READ premise (GATE-blaze-lantern notes) and BL3RAR's reading (16375 … 16449, all odd). The clause is a prediction of the reading, not a figure a test produced | — |
| WR1 | 295, 90, 500, P1 + 300, S + 40 ≤ P1 ≤ S + 44 | `GateWitherRotArithmeticTest.wr2_420_then295_then215_then90`, `.theGs500ZombieHas500`, `.theCooldownsAreMultiplesOfThePassSoStrikesAreExactlyACooldownApart` | `295`, `215`, `90`; `500`; `300 % 5 == 0`. The 5-tick period itself is READ (`RECONCILE_PERIOD_TICKS`), asserted by no test |
| CG1 | slot 14; `1 / 97`; `0 / 97`; the chat text | `CatalogueGateArithmeticTest.ct3_theIronHelmetIsSlot14_andOneFoundIs1Of93` (asserts `Discovered 1 / 97` despite its name), `.ct2_93Listed_threePages_theFirstIs45` (asserts 97, `Discovered 0 / 97`), `CatalogueDiscoverTest.theChatLine_namesTheItem` | per the agent's quotes |
| PY1 | XP 55 → 91 | `CatalogueGateArithmeticTest.sb2r_55Then91` | `XpCurve.totalPoints(5, 0.0) == 55`, `(7, 0.0) == 91` |
| PY1 | `lines=9`, `changed=[8]` | **UNBOUND by a test**: SB2R's READING (boot `8f8b2720`); `core/hud/Sidebar.java` unchanged since #404 (`git log`), before that boot | — |
| PY1 | `ticks_left=23997`, `uses=6` | `PylonsGateArithmeticTest.py1_theProbesFigures` | `23997 == LIFE_TICKS − 3`; `USES == 6`. Its `waits("PY1") == [40, 3, 3]` is GATE-pylons.yml's; this gate's PY1 also probes 3 after the place, but no test reads THIS file's waits |
| PY1 | `yaw=-90.000` | `WaypointBookTest` (`assertEquals(-90f, …yaw(), "a new placing, a new yaw")`) for the book; `WaypointPaperTest` (source-shape: `setRotation(yaw, 0f)`, the yaw off the waypoint); the −90 itself is the row's `tp … -90 0` | **The read-back through 26.3's `Display.getLocation().getYaw()` is UNBOUND (no test can run it)** — it is the new reading |
| PY1 | `billboard=FIXED` | `WaypointPaperTest` (the frame's FIXED billboard, source-shape) | READ; the printed enum name `FIXED` is `Display.Billboard.FIXED.toString()`, INFERRED |

**Owed on the gate branch (not done: no repo edit):** a `PaperGateArithmeticTest` that reads THIS file's waits (as
`ToolsGateArithmeticTest` reads GATE-tools.yml's), so SU1's, WR1's and PY1's figures are executed on the gate's own
file, not on an identical copy.

## 2. EVERY ROW'S SOURCE ROW

| row | source | its PASS | changes from the source |
|---|---|---|---|
| AR1 | GATE-login-health **LH1**, clauses 1 to 4 | "Status, appended 2026-12-03: PASS (the seat's ruling, LH1 every clause)" | read before the run; the named absences end at `SELFTEST RUN START` (the run saves his profile) |
| LC1 | **no passed row reads a left_click by his hand through the swing path.** Shape: the Breacher's Ben rows (`tell:` + a stated wait; GATE-breacher / breacher-rework) and GATE-dragon-shot's `watch_swings` rows | — | new row (the seat's per-gate ruling) |
| LC2 | the `reload:` presses of GATE-blaze-lantern BL6, GATE-mini-golem MG7, GATE-held-target S4 (the family of GATE-tools BL3RAR's gate) | GATE-tools PASS (the seat's rulings on `36dd94e4`) for the driver's family | a broken sword instead of a summon order |
| DM1 | GATE-undead-melee **UM3**, its aimed swing | "UM3 PASS" (the seat's ruling, 2026-11-29, boot `1f93b036`) | cow east at 3, facing east; Build/Hunger steps not copied |
| DM2 | GATE-summoner **SM3AR**, its HURT half | "READ AS PREDICTED" (boot `732c4e02`, 2026-11-25) | no Bone Whistle; `PersistenceRequired`, `Silent`; difficulty normal (not a term) |
| SM1 | GATE-tools **TL3** | "TL1B, TL2, TL3, TL4, TL5, TL6, BL3RAR: PASS" (rulings on `36dd94e4`; the gate's header still says NOT RUN) | none (27 steps EQUAL) |
| SU1 | GATE-tools **BL3RAR** (both the goal's tick read and the burst spacing: no newer passed row reads either) | as SM1's | none (21 steps EQUAL) |
| WR1 | GATE-wither-rot **WR2** | "PASS, every row (WR1 to WR6, WR-LOOK)" | one line added, `rpg playerxp set @s 1 levels` (ScenarioLint LEVEL_UNSTAGED after SU1) |
| CG1 | GATE-catalogue **CT3** | GATE-catalogue-2's rulings: "SB2R, CT1, CT2, CT3, CT4, CT5, CT7 PASS" | its ask removed; 93 → 97 |
| PY1 | GATE-catalogue **SB2R** (sidebar) + GATE-pylons **PY1** (pylon) + the seat's ask | SB2R as CG1's; PY1: "PY1, PY2, PY4, PY5, PY6, RF1: PASS, every clause" | placed at F + 4; `billboard=`/`yaw=` read (added by #426, never read in a passed row) |

## 3. THE LEFT-CLICK: THE RULING THAT COULD NOT BE FOLLOWED AS WORDED

- **"It binds the cast's trace line"**: an unbroken sword's left-click in air writes NO line. READ, `WeaponFire.attempt`:
  `cadence.record(…, INPUT, …)` (unlogged; `/rpg firerate` reports `right_click` only) → broken gate → quiver gate →
  `if (BasicMelee.isVanillaDriven(binding.get().ability())) return Optional.empty();`. Every sword (`wooden` to
  `netherite`, `copper`) authors `left_click: cast: melee` + `on_hit: weapon_damage`: vanilla-driven. So the gate stages
  the sword BROKEN and binds `BrokenNotice`'s REPLY, the one server line the listener body writes for a sword in air.
  Alternatives for the seat are in LC1's prose.
- **"LOGS … how many arm-swing events arrived in the window and their ticks"**: the count is logged (`watch_swings` →
  `SWING kind=arm shot=none`, one per `PlayerArmSwingEvent`, via `RpgListeners.onShotWatchArm` at MONITOR); **their ticks
  are not**: `SelfTestStrike.swingLine` carries no tick. Logging them needs a code change (a tick on the SWING line).
- **A question for the seat, not a row:** step 1b reads that 26.3's `handleUseItem` and `handleInteract` call
  `swingAndResetAttackStrength`. **Whether that path raises `PlayerArmSwingEvent`** (which would make a RIGHT-click fire a
  weapon's `left_click` through #437's listener) was not read here. #437's javadoc says the event is raised by
  `handlePunch`; a READ of `swingAndResetAttackStrength` on the 26.3 server jar settles it. No row of this gate presses a
  real right-click.

## 4. THE COPIES, DIFFED

`awk` extraction of each row's step lines (CR stripped), then `diff`: **SM1 = TL3 (27 lines each), SU1 = BL3RAR (21
each), WR1 = WR2 plus one line (`rpg playerxp set @s 1 levels`), CG1 = CT3 minus its `ask:` line.** Positive control: the
extraction printed 27, 27, 21, 21, 39 lines for TL3, SM1, BL3RAR, SU1, WR2 (non-empty; an empty extraction would have
diffed equal against another empty one).

## 5. THE SCENARIO, VALIDATED IN THE TREE COPY

Copied into `tree\paper\src\main\resources\selftest\`, `  - paper-26.3` appended to `index.yml`, the gate document into
`tree\docs\gates\`; then `./mvnw -o -q -pl paper test -Dtest=SelfTestScenariosTest,GateDocumentSectionsTest,AskWindowLintTest,
ClickLabelLintTest,ViewUnsetLintTest,UnboundedKillLintTest,PadFirstLintTest,SwingTickReadLintTest`:

- **Loaded with no refusal**; every scenario key pairs with a `### <id> ` heading (`everyScenarioNamesARowOfItsGate` green).
- **ScenarioLint findings for this gate: 3, all `SELF_STAGED` on WR1** (`probe wr2t: no mob of that tag was summoned in
  the row`): the source WR2's own, because the mob comes from `rpg spawn` + `data merge`, which the lint cannot see.
  GATE-wither-rot carries the same findings, reported, not failing. The first run also found `LEVEL_UNSTAGED` on WR1;
  fixed by the added level line.
- **Five failures, every one a REGISTRATION the gate branch must make** (exact lists and counts that name the shipped
  gates): `SelfTestScenariosTest.everyShippedScenarioLoadsWithNoRefusal` (the 80-gate list: add `paper-26.3`),
  `.theEnchantColumnsSetupStandsOnThePadThenPreflights` (the setups list: add `paper-26.3#setup`),
  `.theScenariosAreExactlyTheCoreRows` (`728` → `737`, and its expected-rows map), `GateDocumentSectionsTest.
  everyShippedGateDocumentHasBothOrIsGrandfathered` (its 80-gate control → 81), `UnboundedKillLintTest.
  everyShippedGate_butTheKnownOnes` (its 80 control → 81). Nothing else failed.

## 6. THE OFFLINE R0b, AS PRINTED

```
PRESENT WeaponLeftClickListener.class (S1: the event it handles) 'PlayerArmSwingEvent'
PRESENT WeaponLeftClickListener.class (S1: the trigger it fires) 'left_click'
PRESENT RpgPlugin.class (S1: built and registered) 'io/github/butterflysmp/rpg/paper/listener/WeaponLeftClickListener'
PRESENT PhageFuser.class (S3: READ_FOR) 'V_26_3'
PRESENT pack.mcmeta (S2: min) '"min_format": [97, 1]'
PRESENT pack.mcmeta (S2: max) '"max_format": [97, 1]'
--- absent
ABSENT  packet/WeaponSwingListener.class (S1: the packet listener is deleted; the class is gone) 'ANIMATION'
ABSENT  RpgPlugin.class (S1: no longer built) 'io/github/butterflysmp/rpg/paper/packet/WeaponSwingListener'
ABSENT  PhageFuser.class (S3: the 26.1 name is gone) 'V_26_1'
ABSENT  pack.mcmeta (S2: the 26.1.2 format is gone) '"min_format": 84'
--- controls
PRESENT RpgListeners.class (the event needle finds the stone's own handler, untouched) 'PlayerArmSwingEvent'
PRESENT PhageFuser.class (the self-check's text, untouched) 'Phage swell packet: index='
PRESENT pack.mcmeta (the pack needle reads the file) '"description"'
```

**NOT RUN: the old-jar control** (the deployed `run\plugins\rpg-0.1.0-SNAPSHOT.jar`, `c8cda11b`): reading a file under
`run\` was outside this task. It is the gate's carried state 9, with its prediction (0/6, 4/0, 3).

## 7. THE PARSE TABLE (R0k): EVERY DISTINCT COMMAND THE SCENARIO SENDS (67), GENERATED

`grep '^  - cmd: ' GATE-paper-26.3.yml`, the YAML quoting removed, `sort -u`. Each is fed as `execute if entity @s run
<command>`; then the two controls.

```
1 catalogue
2 damage @s 0.2 minecraft:mob_attack by @e[tag=dm2z,limit=1]
3 data merge entity @e[type=zombie,tag=!selftest,sort=nearest,limit=1] {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["wr2t","selftest"]}
4 execute positioned ~-1 ~-1 ~-4 run kill @e[type=minecraft:experience_orb,dx=5,dy=3,dz=8]
5 execute positioned ~-1 ~-1 ~-4 run kill @e[type=minecraft:item,dx=5,dy=3,dz=8]
6 gamerule spawn_mobs false
7 gamerule spawn_phantoms false
8 item replace entity @s armor.chest from entity @s weapon.mainhand
9 item replace entity @s armor.chest with minecraft:air
10 item replace entity @s armor.feet with minecraft:air
11 item replace entity @s armor.head from entity @s weapon.mainhand
12 item replace entity @s armor.head with minecraft:air
13 item replace entity @s armor.legs with minecraft:air
14 item replace entity @s weapon.mainhand with minecraft:air
15 item replace entity @s weapon.offhand from entity @s weapon.mainhand
16 item replace entity @s weapon.offhand with minecraft:air
17 kill @e[tag=b3a,distance=..48]
18 kill @e[tag=dm2z]
19 kill @e[tag=selftest,distance=..64]
20 kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]
21 kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]
22 kill @e[type=minecraft:spider,distance=..64,tag=!selftest]
23 kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]
24 party leave
25 pylon place
26 pylon remove
27 rpg catalogue clear
28 rpg catalogue list
29 rpg critchance -1
30 rpg durability set 137
31 rpg durability set 9999
32 rpg enchant active 0 0
33 rpg enchant candidate 0 unbreaking
34 rpg enchant clear
35 rpg enchant level 0 0 2
36 rpg enchant show
37 rpg fight rift remove
38 rpg gearscore set 100
39 rpg gearscore set 120
40 rpg give blaze_lantern
41 rpg give diamond_pickaxe
42 rpg give iron_helmet
43 rpg give iron_sword
44 rpg give wither_rot_chestplate
45 rpg give wither_rot_helmet
46 rpg heal 1000000
47 rpg mana refill
48 rpg mana set 37
49 rpg maxsummons reset
50 rpg playerxp set @s 1 levels
51 rpg playerxp set @s 2 levels
52 rpg spawn zombie 500
53 rpg strike ready 0
54 rpg strike ready 40
55 rpg waypoint probe
56 summon cow ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Tags:["dm1c","selftest"]}
57 summon minecraft:zombie ~3 ~ ~ {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["selftest","dm2z"],attributes:[{id:"minecraft:attack_damage",base:0.002}]}
58 summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}
59 time set 18000
60 tp @e[tag=wr2t,limit=1] ~5 ~ ~0
61 tp @s ~ ~ ~ -90 -20
62 tp @s ~ ~ ~ -90 0
63 tp @s ~4 ~ ~ -90 0
64 weather clear
65 xp add @s 36 points
66 xp set @s 0 points
67 xp set @s 5 levels
CONTROL 1  kill @e[type=minecraft:zombie,x=~-1]
CONTROL 2  rpg nosuchverb
```

**A deviation to rule:** booting.md 5a feeds "every distinct command … that no boot has parsed"; GATE-wither-rot fed OUR
commands bare. This draft feeds ours under the guard too, with CONTROL 2, because a 26.3 dispatcher has parsed none of
them. **That `execute … run rpg …` reaches our Brigadier nodes is INFERRED** (they are registered through
`LifecycleEvents.COMMANDS` into the server's dispatcher), not READ; CONTROL 2 is what shows it either way. If the seat
prefers precedent, feed ours bare (some act from the console: `rpg fight rift remove` would remove a live Rift; check each
handler's console branch first).

## 8. WHAT COULD NOT BE DONE, AND WHY

- **His files were not read** (`run\` was listing-only): M and V are carried from GATE-login-health's execution, and the
  boot re-executes them (carried state 6).
- **No 26.3 server line was read**: the Paper version line's and PacketEvents' exact wording on 26.3 are bound by named
  fields only (R0a, R0b).
- **The swing ticks** (LC1 5): no tooling (§3).
- **"The cast's trace line" for an unbroken sword**: none exists (§3).
- **The old-jar R0b control** (§6).
- **The PR bodies' Tier lines** were not read (no `gh` call); tiers are computed from the diffs.
- **26.3-specific facts no account row covers**, marked in the rows: `containerMenu.broadcastChanges` (CG1), targeting and
  the DOTTICK clock (WR1), `TransmuteRecipe.createWithOriginalComponents` (SM1), the iron sword's maximum 250 on 26.3
  (LC1), the `Display` yaw read-back (PY1).
- **`j-rows.md`** was present when this draft finished (written by another session at 14:34); its five candidates are
  listed in section j as written, not turned into rows.

## 9. THE NOTE FOR THE FUTURE TWO-PLAYER GATE (the seat's; not a row)

26.3's command-spam kick (`detectCommandRateSpam`; `command-spam-threshold-seconds`, default 10; kicks with
`disconnect.spam`) **applies to a NON-OP second player**; an op is exempt (`PlayerList.isOp`, then
`isSingleplayerOwner`, checked first: READ, reads-26.3.md D6, and step 1b's *FOR THE TWO-PLAYER GATE*). Ben is op. The
two-player gate makes the second player op, paces his commands, or reads the throttler's counting path first.

## 10. TIMINGS (the scenario's own waits)

setup 40; LC1 344; LC2 50; DM1 82; DM2 47; SM1 18; SU1 127; WR1 659; CG1 56; PY1 72 → **1495 ticks (about 75 s)**, plus
one tick or less per other step, LC1's press (inside its 300) and the ask (timeout 3600).
