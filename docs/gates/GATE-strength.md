# GATE — STRENGTH, THE JUMP ATTACK AND THE BONE CLUB'S FRACTURE (2026-12-08)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The gate
of the seat's brief of 2026-12-08, "STRENGTH, THE JUMP ATTACK, AND THE BONE CLUB'S FRACTURE (BUILD)", PR str/d-gate.
**Every prediction below was written before any boot.** No boot without the seat's approval from origin and Ben's own
"ready". **AMENDED 2026-12-09, before any boot, by the seat's AMENDMENT 1 (FR3 RULED, K1 to K4):** Fracture now throws
the target back, and K4 binds SG2's displacement; every K4 change is marked *(K4)* below. **AMENDED 2026-12-09, before
any boot, by the seat's AMENDMENT 4 (its ruling on the U2 STOP):** every lift is 2.15 blocks and every lift's wait to
its witness and attack is 5 ticks; every figure that moved is marked *(A4)* below. The scenario is `paper/src/main/resources/selftest/GATE-strength.yml`. Two tests hold it:
- `GateStrengthCommandTest`: the queue, the lint, the pad at night, SAFETY's shape, each attack's witness in its own
  tick, SG1's empty-hand control, SG4's window and THE ONE ASK last, the parse table, and *(A4)* every lift keeping his
  whole box inside the air the pad builds (`everyLift_keepsHisWholeBoxInsideThePadsAir`).
- `GateStrengthNumbersTest`: every BINDING number, EXECUTED on the SHIPPED content (the real weapon loader, the plugin's
  own Strength constants) and on the scenario's OWN staging (its score, level, `rpg strength set` amounts, waits,
  zombies' `max_health`, falls), parsed from the file, never typed.

**No frozen gate or old scenario is edited.** #501 to #517 are not touched.

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** THE CLOCK names each writer.

**GAME MODE: SURVIVAL, every row.** SG1 to SG3 are AUTO: driven, a reading of the server, never of the client. **SG4 is
REAL HANDS, the seat's explicit per-gate exception** (only his client can jump, only his eyes see the bar), and it ends
on **THE ONE ASK**. **NO ROW AIMS A HIT AT HIM.** Three driven falls of 2.15 blocks each price 0 (SAFETY, executed) *(A4)*.

**THE STACK**, each PR on the one below, on `ench/d-gate` `ef841212` (#517):
- **#518 `str/a-strength`** `32b85dfa` (ST1-ST5): FULL, reason 1 (`core/**/combat/**`, `core/**/ability/**`,
  `RpgListeners.java`).
- **#519 `str/b-jump-attack`** `a3a488b0` (JA1-JA6, FR1-FR6, C1; and K1-K3, the seat's 2026-12-09): FULL, reason 1
  (`core/**/ability/**`, `core/**/combat/**`, `paper/**/adapter/**`, `RpgListeners.java`); also reason 5 (the
  `jump_attack` input and the `multiplier` key are new). **FR3 is RULED** (K1: a melee push leaves the attacker; K2:
  `knockback 2.3`; K3: the description).
- **#520 `str/c-probes`** `c227d805` (rebased onto `a3a488b0`, unchanged): LIGHT (the probe verb and the dev command).
- This branch, **`str/d-gate`**: LIGHT. This document, its R0b script, its scenario and index line, two tests, the shared
  tests' counts and `docs/PLAYTEST.md`.

**LIGHT PRs, listed and not rowed:** #520 `str/c-probes`, `str/d-gate`.

**EVERY ROW BEGINS FROM A CLEARED COOLDOWN:** its `clear_state` clears every cooldown of his (READ,
`SelfTestDrivers.clearState`). The Bone Club's left click and Fracture carry no cooldown (`cooldown=0`, C1). **Every
attack waits past its weapon's FULL CHARGE** since the last `hold` or `reset_charge` (`20 / attack_speed` ticks; the club
0.8 gives 25, the iron sword 1.6 gives 12.5; every row waits 40), so chargeScale is 1.0
(`GateStrengthNumbersTest.everyAttack_waitsPastItsWeaponsFullCharge`).

**NIGHT:** `time set 18000` in the setup, so no zombie burns while its health is read.

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

| rule | why it is not read here | held by |
|---|---|---|
| **ST5: a Strength cost refused on every trigger but a melee weapon's** | a load refusal; no shipped file carries one | `StrengthCostParseTest.anyCostButAWeaponTriggersRefusesStrengthByName`, `MeleeStrengthTest.aStrengthCostIsRefusedOnEveryClassButMeleeByName` |
| **JA1: the jump attack's load refusals** (a non-melee class, a left click that is not a melee hit, a jump attack that is not one, a mana cost) | a load refusal; no shipped file carries one | `JumpAttackTest.itIsRefusedOnEveryOtherClassByName`, `itIsRefusedWhenTheLeftClickIsNotAMeleeHit`, `itIsRefusedWhenItIsNotAMeleeHitItself`, `itIsRefusedWhenItCostsMana` |
| **ST1: full at a join and at a respawn** | the gate does not log him out or kill him | `StrengthWiringTest.heArrivesFullAtAJoinAndAtARespawn`, `StrengthRegenTest.anOwnerWithNoEntryIsFullAndAStampWritesFull` |
| **The bar's ABSENCE with a non-melee weapon in hand** | the client draws it | `StrengthBarTextTest.withoutAMeleeWeaponTheBarIsTheBarBeforeStrength`; his eyes: `docs/PLAYTEST.md` (one line) |
| **K1: a melee push leaves the ATTACKER, on the level; the coincident case is his level facing; never zero; every other push keeps position minus origin** | the gate stages one line, him to the body; the coincident and last-resort cases need a body on his feet | `MeleeKnockbackDirectionTest.aMeleeKnockbackPushesFromTheAttackersFeetToTheVictimsOnTheLevel`, `whenTheFeetCoincideOnTheLevelItIsTheAttackersLevelFacing`, `theLastResortIsNeverZero`, `aProjectilesKnockbackKeepsPositionMinusTheImpactPoint` *(K4)* |
| **K2: the throw against a real Knockback V** (2.700 level speed, both; resistance ignored by ours) | no shipped weapon carries Knockback V | `FractureThrowTest.fracturesThrowLeavesTheLevelSpeedOfVanillasKnockbackFive`, `theStrengthIsAuthoredForTheOrderRead`, `ourPushIgnoresKnockbackResistance`; his eyes: `docs/PLAYTEST.md` (one line) *(K4)* |
| **JA4: vanilla's own x1.5 reaches nothing of ours** | it lands on the token, which the listener replaces | `JumpAttackWiringTest.theVerdictIsVanillasOwnPassedFromTheDamageEvent`, `FractureDamageTest.fractureSendsSixtySixWhereThePlainHitSendsFortyFour` |
| **The tooltip's Jump Attack block** (SEAT PLACEHOLDER label and description) | the client draws it | `BoneClubTooltipGateTest`, `TrueTooltipsConsistencyTest`, `GoldenLoreTest` |

## THE READS THIS GATE STANDS ON

- **Vanilla's critical verdict is the client's movement, judged by the server** (READ, javap, the 26.3 server jar,
  2026-12-08): `ServerGamePacketListenerImpl.handleMovePlayer` passes the packet's `isOnGround()` to
  `handlePlayerPositionChange`, which writes `ServerPlayer.onGround` from it and calls `doCheckFallDamage` (the fall
  distance). `Player.attack` judges critical when `getAttackStrengthScale(0.5) > 0.9` AND `canCriticalAttack`
  (`fallDistance > 0`, not `onGround`, not climbing, not in water, not mobility-restricted, not a passenger, a living
  target, not sprinting) AND `disablePlayerCrits` is off (strength-reads.md, JA2).
- **The witness reads the same two fields** (READ, 26.3): `CraftEntity.isOnGround` is `Entity.onGround()` (CraftPlayer
  does not override it) and `CraftEntity.getFallDistance` is `Entity.fallDistance`. So the `SELF … onGround=<b>
  fall=<f>` line in the attack's own tick is the verdict's own inputs, read on the server.
- **Our charge is vanilla's verdict's charge** (READ, 26.3): `CraftHumanEntity.getAttackCooldown()` is
  `Player.getAttackStrengthScale(0.5f)`, and `onPrePlayerAttack` stashes it at the start of the same `attack` call. So a
  critical hit carries a charge above 0.9 (SG4's band).
- **The falls** (READ, 26.3): `calculateFallDamage = floor((d + 1.0E-6 - safe_fall_distance) x f x
  fall_damage_multiplier)`; `Attributes` registers `safe_fall_distance` 3.0 and `fall_damage_multiplier` 1.0; and
  `causeFallDamage` hurts only above 0.
- ***(A4)* The driven fall's timing is a MODEL, not a binding:** he carries his client's grounded speed of −0.0784
  through the lift (READ, strength-reads.md T1); under gravity 0.08 and drag `(double) 0.98f` a 2.15 fall has covered
  2.1096 after 7 fall-ticks and lands on **fall-tick 8** (EXECUTED on the file's own lift and wait,
  `GateStrengthNumbersTest.theLiftsClock_landsOnFallTickEight_andTheAttackIsMidFall_onTheFilesLiftAndWait`). The row
  binds its witness, never this.
- ***(K4)* A NoAI mob does not move under a velocity** (READ, javap, 26.3; strength-reads.md, K4): `LivingEntity.aiStep`
  calls `travel` only when `canSimulateMovement()` and `isEffectiveAi()`, and `Mob.isEffectiveAi` is false under NoAI;
  every `Entity.move` call in `LivingEntity` lies under a `travel*` method, and `Mob` and the zombie's class chain call
  none. **So the three bodies a hit must THROW (j2, j3a, j4) keep their AI**, with `attack_damage` 0 and
  `movement_speed` 0 (the pad rule).
- ***(K4)* The throw's travel** (READ, 26.3): `travelInAir` multiplies the level velocity by `0.6f × 0.91f` on a tick that
  began on the ground (block friction 0.6f, the `BlockBehaviour$Properties` default, stone included) and `0.91f` in the
  air, and the vertical by `(v − 0.08) × 0.98`; vanilla's `knockback` is `old/2 + s` on the level and `min(0.4, old/2 + s)`
  upward on the ground, with `s` 0.4 for a melee hit (`dealDefaultKnockback`). **Our push lands AFTER vanilla's** (READ,
  K2); **whether it lands before the body's first move is READ for a packet attack (yes) and NOT READ for the DRIVEN
  attack**, which runs in his entity scheduler's pass, so the model carries both orders
  (`GateStrengthNumbersTest.throwModel`). Collision is swept: `Entity.collide` gathers its colliders over the box
  `expandTowards` the move (READ).

## THE CLOCK (READ)

The lines the rows bind, each with its writer (READ):
- **`STRENGTH stamp player=<name> weapon=<id> value=<v> tick=<t>`** (`MeleeStrength.stampLine`, written by
  `StrengthStamps.onSwing` on a main-hand swing while he holds a `class: melee` weapon, **under the trace switch only**).
  `value` is his Strength at the stamp, unchanged by it. **A swing with no melee weapon in hand writes nothing.**
- **`STRENGTH current=<c> max=<m> tick=<t>`** (`SelfTestDrivers.strengthLine`, the `probe_strength` verb). It never
  judges.
- **`JUMPATTACK cast player=<name> weapon=<w> ability=<display name> cost=<c> before=<b> after=<a> victim=<uuid>
  tick=<t>`** and **`JUMPATTACK refused player=<name> weapon=<w> needed=<n> had=<h> tick=<t>`** (`JumpAttack.castLine`
  and `refusedLine`, written by `WeaponFire.landVanillaMelee` at INFO, **NOT under the trace switch**, before the hit
  lands).
- **`PLAYERHIT caster=<uuid> source=<w>/<input> target=<uuid> <type> element=<e> sent=<s> crit=<b>
  triggerScore=<n>`** (`TracedHit.line`, under trace). `source` is the trigger's synthesized id, `<weapon>/<input>`
  (READ, `WeaponLoader`, `id + "/" + input`): **`bone_club/jump_attack`** for Fracture, **`bone_club/left_click`** and
  **`iron_sword/left_click`** for the plain hits. `crit` is OUR roll (0.15, x2.0), not vanilla's verdict.
  `triggerScore` is REPORTED.
- **`DRIVE attack Player#attack target=<uuid> <type> d=<d> charge=<c> attack_damage=<a>`**, **`DRIVE swing
  PlayerArmSwingEvent HAND item=<i>`**, **`DRIVE reset_charge HumanEntity#resetCooldown cooldown=<a>-><b>`**
  (`SelfTestDrivers`). **`Player#attack` raises no arm swing** (gate-rows, *what the drivers skip*), so a DRIVEN attack
  writes no `STRENGTH stamp` line; the stamp is SG1's, by the `swing` verb.
- **`SELF customHP=<h> at=<x y z> onGround=<b> fall=<f>`** (`SelfTestDrivers.probeSelf`; `at` is `%.2f`, world
  coordinates).
- ***(K4)* `POSITIONS ZOMBIE n=<n> at=[<dx> <dy> <dz>; …] radius=64`** (`SelfTestDrivers.probePositions`): every zombie
  within 64 of his feet, each as its offset FROM HIS FEET, `%.2f`. It only READS. With one zombie alive in the row,
  **`n=1`**; the body's place is the `SELF` line's `at` plus this offset, both written in the same tick (no wait between
  them).
- The `probe: <tag>` lines (a mob's health and place) and the `STREAK … result=plain` line a Bone Club hit writes under
  trace are **REPORTED**, never bound.

**THE TICKS:** a probe is judged against its OWN line's `tick=`, never against a count of waits. SG1's A is the `tick=` of
its `STRENGTH stamp` line.

***(A4)* THE CLOCK OF EACH LIFT (SG2, SG3 b, SG3 c), in server ticks from the lift's tick (0), from the file's waits:**
the lift at 0; the witness (`probe_self`) and the `attack` at **5**; `reset_charge` in that tick; the Strength probe and
the mob probe at **7**; SG2's `probe_self` and `POSITIONS` (P1), and SG3 (b)'s and (c)'s `probe_self`, at **27**, 22 after
the attack. The MODEL (above, EXECUTED): the earliest tick at which he can read falling is **1**, and a 2.15 fall lands
at **8**; one tick of client lag moves both one later (2 and 9). The 27 read is 19 ticks after the landing (18 with lag).

## WHAT BEN TYPES

**Nothing, until "R0 PASSED".** Then he logs in, stands anywhere, and types ONE command: **`/rpg selftest strength`**. Its
setup takes him to the pad.

He watches SG1 to SG3: the dev commands set his Strength, and three times the test lifts him 2.15 blocks *(A4)* and strikes the
zombie in front of him as he falls. **At SG4 a gold line asks for his hands** (SEAT PLACEHOLDER wording, 2026-12-08):
"Hold the Bone Club. Jump and hit the zombie on your way down, three or four times, and watch the Strength bar above your
hotbar. Each jump attack throws the zombie back, and it stays where it lands: walk to it for the next. Then stop
attacking and watch it refill." *(K4: the throw sentence, 2026-12-09.)* He has 1200 ticks (one minute). Then **THE ONE ASK**, answered in chat:
"When your jump attack hit, did the Strength bar above your hotbar drop by 10?" Then `/stop`, and nothing else.

What the rows change, and what the run puts back: his RPG level 1; his inventory (the Bone Club, then the Iron Sword) at
score 100 with no enchant; his Strength; armour slots emptied; night, clear weather, difficulty normal. The run's restore
puts each back. No row builds a block.

**What appears on the pad:** five zombies, one at a time. Two are NoAI (j3b, j3c). Three keep their AI so a hit can
throw them (j2, j3a, j4, *K4*): each has `attack_damage` 0 and `movement_speed` 0, so it cannot walk, and a hit from one
prices 0.000 (SAFETY). Thrown, they slide away from him and stop, at the latest at the pad's barrier rim.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #501 to #520 and `str/d-gate`, each EQUAL to what the seat
   diffed; CI green on each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing; `git
   rev-parse HEAD` equals `str/d-gate`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
   named for the boot's date and `-pre-strength`, with file and copy counts. Also:
   - his profile file's bytes and SHA-256 (Strength is never saved: the file must read the same after the run);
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
10. **Ben types `/rpg selftest strength`, once.** Then `/stop`.
11. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile file and the world read again against the backup.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; no line naming `26.1.2`.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; no line names `2.13.0`.
- **R0c:** `[Rpg] Build: <sha>`, `str/d-gate`'s head, shortened, and the tree it was built from named in the report.
  Not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs/gates/GATE-strength-r0b.ps1` (a FORWARD-slash path) on the DEPLOYED
  jar. **PREDICTED: 17 `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`; 23 lines.** *(K4: three
  needles added for K1 to K3, 14 to 17: `applyAllLandedByMelee` in `CastExecutor.class` and `EffectApplier.class`, and
  the description's `hurls the target back` in `bone_club.yml`.)* The absent needle (the melee path's old signature,
  without vanilla's verdict and the purse) has two controls: the third block's first line (the same class, the same
  descriptor form, the new signature), and a run on the jar of `50fa5119`, which read it **PRESENT** (2026-12-08, on
  `run\plugins` before this branch's boot). Every needle was read on this branch's local build by the script itself:
  14, 1 and 3 on 2026-12-08; 17, 1 and 3 on 2026-12-09 (the K4 build), as predicted. The three K4 needles' control:
  on the jar in `run\plugins` (mtime 2026-12-08 12:53, before this stack), all three read **ABSENT** (2026-12-09).
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and
  `Catalogue:` line, timestamps stripped and sorted, `diff`ed against the log of carried state 4 (the boot of `50fa5119`).
  **PREDICTED: ONE LINE MOVES, the `Loaded …` line, and only two of its fields: `66 visuals` becomes `67 visuals` (+1,
  `bone_club_fracture.yml`, this stack) and `40 enchants` becomes `43 enchants` (+3, `empower.yml`, `thick_skin.yml`,
  `soul_bond.yml`: #515 and #516, which no boot has read yet).** `32 weapons` does not move: the Bone Club gained a
  trigger, not a file. `git diff --name-status 50fa5119 HEAD -- paper/src/main/resources/content` reads four `A` (those
  four) and two `M` (`bone_whistle_wolf.yml`, #512; `bone_club.yml`, this stack). The reference's line, quoted
  2026-12-08: `Loaded 13 abilities, 66 visuals, 5 statuses, 7 elements, 40 enchants, 4 pools, 8 fragments, 7 aspects, 32
  weapons, 1 shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`
  (`GateStrengthNumbersTest.r0e_theVisualsAre67`). **If the reference log is not that boot's, say which build it was.**
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 815 scenarios across 93 gates […,
  summon-enchants, strength]`: 811 across 92 before it, plus this gate's 4 rows
  (`SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`). The reference boot read 801 across 90.
- **R0g:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO.
- **R0h, NAMED ABSENCES, read before his join:** **0** `[Rpg]` lines at WARN or above; **0** stack traces naming our
  package; **0** each of `Refusing`, `Skipping`. **The WARNs this stack could cause, READ:** a weapon file the loader
  refuses (a `jump_attack` that fails JA1, or a `multiplier` at or below 0): the shipped files load through the real
  loader with 0 warnings (`FractureContentTest.theLoadersOutput`); a visual refused: `bone_club_fracture` loads (C1).
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `JUMPATTACK ` and **0** `STRENGTH ` lines.
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT ONLY**: every command of the table below fed to the
  console as written there, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row.
  **PREDICTED, by COUNT:** 2 `[Server]` lines (`PARSECHECK BEGIN`, `PARSECHECK END`); **exactly 1 parse reply** in the log
  after `Done`, the control's (`Expected double`); the 9 `rpg` rows reply as refusals of the console, **0** of them a
  parse error. **New to any boot:** `tp @s ~ ~2.15 ~ -90 0` (*A4*: a fraction in a relative `y`) and `rpg strength set <n>`; *(K4)* the AI summon form with
  `attack_damage` and `movement_speed` in its `attributes` list (rows 29 to 31), and the `..64` tagged kills. Under the guard nothing executes:
  from the console `@s` is no entity.
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (35), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-strength.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 35 (26 vanilla, 9 `rpg`;
`GateStrengthCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 35).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 2 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 3 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 4 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 5 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 6 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 7 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 8 | `kill @e[tag=j2,distance=..64]` | `execute if entity @s run kill @e[tag=j2,distance=..64]` |
| 9 | `kill @e[tag=j3a,distance=..64]` | `execute if entity @s run kill @e[tag=j3a,distance=..64]` |
| 10 | `kill @e[tag=j3b,distance=..8]` | `execute if entity @s run kill @e[tag=j3b,distance=..8]` |
| 11 | `kill @e[tag=j3c,distance=..8]` | `execute if entity @s run kill @e[tag=j3c,distance=..8]` |
| 12 | `kill @e[tag=j4,distance=..64]` | `execute if entity @s run kill @e[tag=j4,distance=..64]` |
| 13 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 14 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 15 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 16 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 17 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 18 | `rpg enchant clear` | `rpg enchant clear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 19 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 20 | `rpg give bone_club` | `rpg give bone_club`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 21 | `rpg give iron_sword` | `rpg give iron_sword`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 22 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 23 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 24 | `rpg strength set 0` | `rpg strength set 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 25 | `rpg strength set 100` | `rpg strength set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg strength set 5` | `rpg strength set 5`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j3b","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j3b","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 28 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j3c","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j3c","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 29 | `summon zombie ~2 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` |
| 30 | `summon zombie ~2 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j3a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j3a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` |
| 31 | `summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["j4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` |
| 32 | `time set 18000` | `execute if entity @s run time set 18000` |
| 33 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 34 | `tp @s ~ ~2.15 ~ -90 0` | `execute if entity @s run tp @s ~ ~2.15 ~ -90 0` |
| 35 | `weather clear` | `execute if entity @s run weather clear` |

<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

**Frame:** F is his feet at each row's stand, the pad's `/rpg selftest` stand, centred on its block by each row's
`execute align`, at y 201 (`FLOOR_Y` 200 + 1). x is east and z is south. The preflighted box is `-2 -4 6 4`: x −2..6,
z −4..4 from F. The pad's interior is x −2..45, z −13..13.

| what | where, from F | in the preflight box and the pad | source |
|---|---|---|---|
| his stand, every row | (0, 0) | yes | the row's `execute align` |
| his driven lift (SG2, SG3 b and c) *(A4)* | (0, 0), 2.15 blocks up, falling back to (0, 0): his feet at dy 3.15, his eyes at dy 4.77, the top of his box at dy 4.95, from the floor | yes (the same column); **and in height, inside the air the pad builds (dy 1 to `RIM_HEIGHT` 4, whose top face is dy 5.0)** | `tp @s ~ ~2.15 ~ -90 0`; `GateStrengthCommandTest.everyLift_keepsHisWholeBoxInsideThePadsAir` (his box 1.8, READ: `Avatar.STANDING_DIMENSIONS`) |
| j2, j3a, j3b, j3c, one at a time (j3b, j3c NoAI; j2, j3a with AI, *K4*) | (2, 0) | yes | the rows' `summon` |
| j4 (SG4), with AI *(K4)* | (3, 0) | yes | SG4's `summon` |
| the melee hits (driven and his) | act on the ONE victim the hit names | yes | `Player#attack` names its target; Fracture's damage and push land on that victim (`landBasicMelee`) |
| ***(K4)* j3a's resting place after the plain hit** | (2 + 1.994, 0), MODEL | **yes** (x 3.99 ≤ 6) | `GateStrengthNumbersTest.k4_sg2sBodyTravelsFartherThanSg3a_…` |
| ***(K4)* j2's resting place after Fracture** | (2 + 13.459, 0) or (2 + 18.780, 0) at 22 ticks, MODEL; at most (2 + 18.782, 0) at rest | **NO: outside the preflight box, BOUNDED BY THE PAD'S RIM**, inside its interior (x ≤ 45) | the same test; `k4_everyRestingPlaceIsInsideThePadsRim` |
| ***(K4)* j4's resting places (SG4, his own hits, any direction)** | anywhere he throws it | **NO: BOUNDED BY THE PAD'S RIM** on all four sides | `k4_everyRestingPlaceIsInsideThePadsRim` |
| SG4: where his own feet go | his own; he is told to jump, hit the zombie, and walk to it | inside the pad's rim; the run's restore puts him back | SG4's tell |

***(K4)* WHY A THROWN BODY CANNOT LEAVE THE PAD, EXECUTED:** the rim is a BARRIER wall one block wide on all four sides,
`RIM_HEIGHT` 4 blocks above the floor (READ, `SelfTestPadShape`). No push lifts a body more than vanilla's ground clamp,
0.4 upward (READ, `knockback`'s `min(0.4, …)`); ours lifts none (K1: a melee push is level). From that clamp the feet
rise **1.153** at most (EXECUTED, `k4_everyRestingPlaceIsInsideThePadsRim`), under the rim's 4, so no body passes over
it; and collision is swept (`Entity.collide` over the box `expandTowards` the move, READ), so no tick steps through it.
The preflight checked only `-2 -4 6 4`; **beyond it the pad's interior is the stone floor and air the pad builds itself
(`SelfTestPadShape`), which no check of this gate reads.**

**No step acts by radius except the bounded kills**, each the row's own tag: `kill @e[tag=<row's>,distance=..8]` (j3b,
j3c) and `..64` (j2, j3a, j4, *K4*: a thrown body can rest up to the rim), and the setup's tagged sweeps. *(K4)* The
`probe: <tag> 64` and `probe_positions zombie 64` reaches only READ.

## SAFETY — NOTHING MAY WOUND HIM: THE SUM IS 0, EVERY TERM EXECUTED

- **No step aims a hit at him:** no `damage`, no `rpg damage`, no `kill @s`
  (`GateStrengthCommandTest.safety_noHitAtHim_thrownBodiesHarmless_restNoAI_threeDrivenFalls`).
- **Every mob is tagged `selftest`:** five zombies. j3b and j3c are NoAI. Spawning is off; the four vanilla hostile types
  are killed in the setup.
- ***(K4)* THE THREE THROWN BODIES (j2, j3a, j4) KEEP THEIR AI, each priced at its worst READ bound, EXECUTED**
  (`GateStrengthNumbersTest.k4Safety_theThrownBodies_dealZeroAtTheWorstScore_andTwoOfThreeCannotReach`):

| term | the guard | executed | damage |
|---|---|---|---|
| j2's hit (SG2) | `attack_damage` 0 and an empty hand (the NBT summon skips `finalizeSpawn`, READ): `MobScaling.attackDamage(MeleeSeed.attack(0.0, []).attack(), false, true, score)`; AND it stands 2 east, beyond the contact reach 1.428 (READ in GATE-tomes), `movement_speed` 0, thrown only away | **0.000** at score 100 and at `MobGearScore.CAP` 500 | **0** |
| j3a's hit (SG3 a) | the same | **0.000** at 100 and at 500 | **0** |
| j4's hit (SG4) | the same pricing; **he walks up to it, so its reach is NOT a guard here** | **0.000** at 100 and at 500 | **0** |
| **THE SUM, the three with the falls below** | | | **0.000, at most 20.000** |

  The pricing's control: a vanilla zombie's 3.0 at the cap prices above 0 (the same test), so it is not blind.
  **A `HURT` line in SG4 whose dealer is j4 is REPORTED** (it can happen, if one is written at all for a 0.000 hit,
  which is NOT READ); it must read `before=0.000 after=0.000`. Any other figure, and any `HURT` line in SG1 to SG3, is a
  finding.
- **THE DRIVEN FALLS, priced by the fall function, EXECUTED**
  (`GateStrengthNumbersTest.safety_theThreeFalls_eachPricedByTheFallFunction_sumZero`, parsing each `tp` from the file):

| term | fall d | floor((d + 1.0E-6 − 3.0) × 1.0 × 1.0) | damage |
|---|---|---|---|
| SG2 *(A4)* | 2.15 | −1 | **0** |
| SG3 (b) *(A4)* | 2.15 | −1 | **0** |
| SG3 (c) *(A4)* | 2.15 | −1 | **0** |
| **THE SUM** | | | **0** |

- **His own jumps in SG4:** a fall of 3 blocks or less prices 0 (the same test, at exactly 3: floor(1.0E-6) = 0); the pad
  is flat.
- The control in the same test: a 5-block fall prices 2, so the function is not blind.
- **A `HURT` line anywhere in the run is a finding**, except SG4's from j4 as above *(K4)*.

### SG1 — THE REGEN FROM THE STAMP (ST2, ST3). AUTO, SURVIVAL

**Staging:** the Bone Club held; `rpg strength set 0`; a turn; `probe_strength`; `swing` (the stamp, tick A). Then 50
ticks, an EMPTY HAND, a turn, `swing` (the CONTROL, at about A + 52), the club held again, and probes at about A + 95,
A + 150, A + 200.

**Lines** (`GateStrengthNumbersTest.sg1_theRegenGrid_onTheFilesWaits`, on the plugin's own constants and the file's
waits):
- `STRENGTH current=0.000 max=100.000 tick=<A0>` before the swing.
- `DRIVE swing PlayerArmSwingEvent HAND item=bone_club`, then **`STRENGTH stamp player=<him> weapon=bone_club
  value=0.000 tick=<A>`**.
- `DRIVE swing PlayerArmSwingEvent HAND item=empty`, and **NAMED ABSENCE: no second `STRENGTH stamp` line in the row.**
- The three probes, each judged against ITS OWN `tick=` `t`: **`current = min(100, max(0, t − A − 100) × 1.000)`**. At
  the file's offsets, **`0.000` at A + 95, `50.000` at A + 150, `100.000` at A + 200**.
- **Deleted:** with passive regen (no idle), A + 95 reads above 0 (executed: 97 off the set); with the empty-hand swing
  stamping (the control broken), A + 150 reads `0.000`, not `50.000` (executed).

### SG2 — THE CAST: A FALLING HIT WITH THE BONE CLUB (JA2, JA3, FR2). AUTO, SURVIVAL

**Staging:** the Bone Club at score 100, no enchant, level 1; j2 (`max_health` 200, so 1000.000 at the pad's score,
executed) at (2, 0), WITH ITS AI (*K4*: `attack_damage` 0, `movement_speed` 0); `rpg strength set 100`; 40 ticks (full
charge); probes of j2, his Strength, himself and **the zombie's place (P0)**; **`tp @s ~ ~2.15 ~ -90 0`, 5 ticks *(A4)*,
`probe_self` (THE WITNESS), `attack: j2`** in that tick; `reset_charge`; probes; 20 ticks; `probe_self` and **the
zombie's place (P1)**, 22 ticks after the attack; `probe: j2 64`.

**THE WITNESS, the condition the row needs:** the `SELF` line in the attack's own tick reads **`onGround=false`** and
**`fall=` above `0.000`**. **IF IT READS `onGround=true` OR `fall=0.000`, THE ROW IS VOID** (the client had not yet
reported its fall: the verdict was never asked), whatever else it reads. ***(A4)* The margins, EXECUTED** (THE CLOCK OF
EACH LIFT, above): the attack at tick 5 is **4 ticks after the earliest falling tick and 3 before the landing** with no
lag, **3 and 4** with one tick of client lag.

**The sum** (every term named; `GateStrengthNumbersTest.sg2AndSg3_theSentFigures_onTheShippedWeapons_atTheRowsScore`):
`attack_damage` 44 × 100/100 × enchant 1.0 + class 0 + level 0 = 44; × charge 1.0 × our crit (1.0, or 2.0 on its roll) ×
Fracture's 1.5.

**Lines:**
- `DRIVE attack Player#attack target=<j2> zombie … charge=1.000 …`.
- **`JUMPATTACK cast player=<him> weapon=bone_club ability=Fracture cost=10.000 before=100.000 after=90.000
  victim=<j2> tick=<t>`** (`GateStrengthNumbersTest.theCastTheRefusalAndThePlainHits_onTheShippedTrigger`), then
- **`PLAYERHIT caster=<him> source=bone_club/jump_attack target=<j2> zombie element=kinetic sent=66.000 crit=false`**, or
  **`sent=132.000 crit=true`**, the second allowed reading.
- **`STRENGTH current=90.000 max=100.000`** two ticks after (the spend writes its tick; 100 ticks idle).
- **NAMED ABSENCES:** no `JUMPATTACK refused` line; no `PLAYERHIT … source=bone_club/left_click` line in the row.
- The `SELF` line 20 ticks after: `onGround=true` (landed); a `HURT` line: none (SAFETY).
- ***(K4)* THE ZOMBIE'S DISPLACEMENT: BOUND.** *(Until 2026-12-09 this clause read "REPORTED, NOT BOUND. HELD BY THE
  FR3 STOP"; the seat's K4 ruled it bound.)* Each place is the `SELF` line's `at=<x y z>` plus the
  `POSITIONS ZOMBIE n=1 at=[<dx> <dy> <dz>]` line written in the same tick: **P0** before the lift, **P1** 22 ticks
  after the attack (the file's waits, `GateStrengthCommandTest.displacementTicks`). With **Δx = P1.x − P0.x** and
  **Δz = P1.z − P0.z**, it binds, by named fields:
  1. **`n=1`** in both `POSITIONS` lines (j2 is the row's only zombie).
  2. **AWAY FROM HIM, ALONG THE LINE FROM HIM TO IT: the +x axis (east;** he faces yaw −90, j2 stands 2 east on his z)**:
     Δx > 0, and |Δz| ≤ 0.05 across it** (CC'S CALL: the lines print `%.2f`, so four rounded terms err by 0.02 at most;
     K1's direction has no z part on this staging, executed in `MeleeKnockbackDirectionTest`).
  3. **FARTHER THAN SG3 (a)'s PLAIN HIT MOVED ITS BODY IN THE SAME 22 TICKS: SG2's Δx > SG3 (a)'s Δx**, both figures
     quoted in the reading.
  - **The distance is REPORTED, not bound.** The MODEL (`GateStrengthNumbersTest.k4_sg2sBodyTravelsFartherThanSg3a_…`,
    on the shipped `knockback 2.3` and constants READ from the jar): SG2's Δx **13.459** if our push lands before the
    body's first move, **18.780** if after one; SG3 (a)'s **1.994**. Which order the DRIVEN attack takes is NOT READ;
    the comparison holds under both.
  - **Deleted** (Fracture without its knockback): SG2's body takes vanilla's push alone, the MODEL's 1.994, and reads
    the same as SG3 (a)'s: clause 3 fails (the same test, its last line). The row measures the rule, not its fixture.
    K1 deleted is held by its unit tests (the UNREAD table), not by this row.
- **Deleted:** without JA2 (the verdict not passed), no cast line and `source=bone_club/left_click sent=44.000`; without
  FR2 (the multiplier dropped), `sent=44.000` under the jump attack's source.

**SG2 IS DRIVEN, NOT FALLEN TO SG4.** The READs above show the verdict is computed from his client's own movement packets,
which a driven `tp` makes his client send. Whether the timing lands inside the fall is the witness's to say: a VOID row
is re-run (gate-rows, *A FAILED CLAUSE*); SG4 then carries the cast.

### SG3 — THE CONTROLS (JA1, JA3, JA4). AUTO, SURVIVAL

Each on its own zombie at (2, 0), `max_health` 200 (1000.000): j3b and j3c NoAI; j3a WITH ITS AI (*K4*: `attack_damage`
0, `movement_speed` 0), because its displacement is SG2's comparison.

**(a) The same attack from the ground** (j3a, Strength 100): `probe_self` and the zombie's place (P0); a turn,
`probe_self`, `attack`; 2 ticks; probes; 20 ticks; `probe_self` and the zombie's place (P1), 22 ticks after the attack.
- *(K4)* **`n=1`** in both `POSITIONS` lines; **Δx > 0 and |Δz| ≤ 0.05**, as SG2's; **its Δx is QUOTED** for SG2's
  clause 3 (the MODEL: 1.994, REPORTED).
- `SELF … onGround=true fall=0.000` in the attack's tick (the ground, so vanilla does not call it critical).
- **`PLAYERHIT … source=bone_club/left_click target=<j3a> zombie element=kinetic sent=44.000 crit=false`**, or `88.000
  crit=true`.
- **NAMED ABSENCE: no `JUMPATTACK` line.** `STRENGTH current=100.000` before and after.

**(b) A falling hit with Strength set to 5** (j3b): the lift, 5 ticks *(A4)*, the witness, `attack`.
- The witness as SG2's (VOID the same way).
- **`JUMPATTACK refused player=<him> weapon=bone_club needed=10.000 had=5.000 tick=<t>`**.
- **`PLAYERHIT … source=bone_club/left_click target=<j3b> … sent=44.000 crit=false`** (or `88.000 crit=true`).
- **`STRENGTH current=5.000`** after (nothing spent; the set's tick is under 100 ticks old: the probe is 47 ticks after it by the file's waits, 40 + 5 + 2, *A4*).
- **NAMED ABSENCE: no `JUMPATTACK cast` line.**

**(c) A falling hit with an Iron Sword** (j3c, Strength 100): the sword given and held at score 100; the lift, 5 ticks *(A4)*,
the witness, `attack`.
- The witness as SG2's (VOID the same way).
- **`PLAYERHIT … source=iron_sword/left_click target=<j3c> … sent=23.000 crit=false`** (or `46.000 crit=true`):
  `attack_damage` 23, every other term as SG2's.
- **NAMED ABSENCE: no `JUMPATTACK` line** (the sword has no jump attack: Plain, executed). `STRENGTH current=100.000`
  after.

**No two figures a row reads are staged equal:** 66/132 against 44/88 (executed, four values), 100 against 90 against 5.

### SG4 — REAL HANDS: HIS OWN JUMP ATTACKS, AND THE BAR (the seat's explicit per-gate exception). SURVIVAL

**Staging:** the Bone Club at score 100, no enchant; `rpg strength set 100`; j4 (`max_health` 1000, so 5000.000) at
(3, 0), WITH ITS AI (*K4*: `attack_damage` 0, `movement_speed` 0), so each Fracture throws it and it stays where it lands,
inside the pad's rim (THE COORDINATE TABLE). Its probes and kill reach 64. It outlives 37 of his worst hits, 132.000 each (executed,
`GateStrengthNumbersTest.theZombiesHealth_andSg4sOutlivesThirtySevenOfHisWorstHits`); the tell asks for three or four.
The tell (SEAT PLACEHOLDER), then **a window of 1200 ticks with a `probe_strength` every 50** (24 reads), a probe of j4,
its kill, and **THE ONE ASK**, the gate's last step.

**It binds, each at least once. A clause he did not reach is NOT READ, never a failure:**
1. **The cast from his own hit:** a `JUMPATTACK cast player=<him> weapon=bone_club ability=Fracture cost=10.000
   before=<b> after=<b − 10> victim=<j4>` line.
2. **That hit's `sent` is 1.5 × its left-click figure,** from the `PLAYERHIT … source=bone_club/jump_attack target=<j4>`
   line that follows it: `sent = 44 (attack_damage at score 100) × enchant 1.0 + class 0 + level 0, × chargeScale ×
   our crit × 1.5`. **No line logs a real hit's charge**, so the clause binds a BAND: vanilla called the hit critical, so
   its charge was above 0.9, and **`sent` lies in (55.968, 66.000] with `crit=false`, or (111.936, 132.000] with
   `crit=true`** (`sent / 1.5` in (37.312, 44.000], the left-click figure at that charge). Exactly `66.000` (or
   `132.000`) at full charge (`GateStrengthNumbersTest.sg4_theCastsBand_fromTheChargeVanillaRequires`).
3. **The refill:** a `STRENGTH current=` probe after his LAST hit (by the log's order) reading MORE than the first
   probe after that hit.

His real swings write `STRENGTH stamp` lines (REPORTED; each restarts the 100-tick wait). A `JUMPATTACK refused` line is
REPORTED (he ran short). A `PLAYERHIT … source=bone_club/left_click` line is REPORTED (a hit vanilla did not call
critical).

## THE ONE ASK

**"When your jump attack hit, did the Strength bar above your hotbar drop by 10?"** Asked once, at the end of SG4, with
1200 ticks to answer. His answer is logged verbatim and never interpreted by the instrument.

## OPEN FOR BEN (SEAT PLACEHOLDERS AND THE SEAT'S ASSUMPTIONS, 2026-12-08)

- SG4's tell wording (its throw sentence, 2026-12-09); the ⚔ glyph and its LIGHT_PURPLE colour; the "Jump Attack" label;
  Fracture's description, now "A falling strike: +50% damage, and it hurls the target back." (K3, SEAT PLACEHOLDER
  2026-12-09); its visual (POOF, `block.bone_block.break`).
- **Fracture's `knockback 2.3`** (K2, SEAT PLACEHOLDER 2026-12-09): the level speed of vanilla's Knockback V on a
  grounded body with no resistance, 2.700 (`FractureThrowTest`).
- **Fracture throws a resistant mob as far as any other:** our push ignores knockback resistance; at resistance 0.5
  vanilla's Knockback V gives 1.350 and Fracture 2.500 (EXECUTED, `FractureThrowTest.ourPushIgnoresKnockbackResistance`).
- The seat's assumptions: any melee swing, hit or miss, restarts the 5 s; short of Strength a falling hit is a normal hit
  and nothing is spent; every falling hit with enough Strength casts; the bar shows only while a melee weapon is held; he
  starts full at login and Strength is not saved; Fracture still costs 10.
- **FR3, the throw:** RULED by the seat, 2026-12-09 (K1 to K4; strength-reads.md, K1 and K2). *(Until then: "STOPPED
  for the seat".)*

## READINGS — THE BOOT OF `dbc4276a`, 2026-12-10 (appended after Ben's /stop; nothing above is edited)

**The boot:** ONE boot of `str/d-gate` at `dbc4276a` (tree `ae20d26c`), on the seat's approval of 2026-12-10 (evening),
its amendment of the same day, and Ben's own "ready". The readings are quoted from a scratchpad copy of this boot's
`latest.log` (102,664 bytes, first line `[20:27:36]`, `[Rpg] Build: dbc4276a`), copied and size-checked before any
after-run check. **Each clause below is marked as read: SAME, DIFFERENT, NOT READ or VOID. CC rules none of them; the
seat does.**

### THE CHECKLIST (CARRIED STATE), AS TICKED

1. The seat's approval and its amendment; Ben's "ready", in the booter's context.
2. The heads: `git ls-remote origin`, 22 of 22 EQUAL to the seat's list (master `8e1ee981`, #501 to #520, `ride/m-gate-r`
   `a016c4ca`, `str/d-gate` `dbc4276a`). CI by head commit (`gh run list --commit`): each head has a `completed/success`
   run. `1fb2ccf0` (#509) shows `push:completed/failure` beside `pull_request:completed/success`, the call the seat
   accepted at boot 1; `93753a47`, `a9524212` and `50634718` each show one `cancelled` run beside their successes.
   `git status --porcelain`: 0 lines. `git rev-parse HEAD` = `dbc4276a7dd032d112148237f67219759cefa816` = origin's.
2a. `./scripts/check-crlf.sh`: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a
   mixed text fixture still flagged; the sweep is not blind` and `CLEAN -- no file in the sweep is mixed.` (2513 files,
   0 MIXED, exit 0).
3. No JVM: `java.exe` count 0.
4. The backup: `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-10-pre-strength-2` (NEW; the 02:52 folder
   `2026-12-10-pre-strength`, made by the lost context, is untouched and is not this boot's backup). `run\world` 194
   files, 194 copied; `run\plugins\Rpg` 256 files, 256 copied; 450 in all.
   - His profile file: 389 bytes, SHA-256 `9797BA80C53DC7985D1DE7B62FA045786156B2C13DD05BE860B9AF6C21889126` (live and
     backup equal).
   - His `.dat`: `playerGameType=0`, read by the server jar's `NbtIo` from a scratchpad copy, the reader's working
     directory the scratchpad (`latest.log` not rolled: 447 `.gz` before and after).
   - **R0e's reference:** the decompressed `run\logs\2026-12-10-1.log.gz`, 199,988 bytes, `[02:20:01] [Rpg] Build:
     ffd9cb72`: **the boot of `ffd9cb72`, not `50fa5119`** (N3; the seat's ruling 3 of the amendment). `latest.log` was
     0 bytes at the start (rolled at 02:30:58 on 2026-12-10, after boot 1's stop; cause NOT READ).
5. The world before: `difficulty_settings={difficulty:"normal",hardcore:0b,locked:0b}`; overworld `world_clocks.dat`
   `total_ticks:25000L` (time of day 1000); `weather.dat` `raining:0b`, `thundering:0b`.
6. `dev-pack-on-join: true`; no `run\rpgfight`.
7. "BOOTING NOW", with "Ben: do NOT log in until I tell you R0 passed.", sent in its own message before the boot command.
8. The boot, its console fed from a file: the start mark (the feed file) 20:26:06.89; the deployed jar
   (`run\plugins\rpg-0.1.0-SNAPSHOT.jar`) 20:27:35.38, NEWER than the mark; `latest.log`'s first line `[20:27:36]`,
   after the jar. `[20:27:42] Done (6.852s)!`.
9. R0 read with 0 players online, R0k included. **"R0 PASSED" sent in its own message; the last R0 line read by
   20:28:46** (a `date` taken with `joined the game` count 0). **Ben's first `joined the game`: `[20:33:21]`**, after it.
10. `[20:33:25] BaronVonYeetus issued server command: /rpg selftest strength`, once. `[20:35:09] ... /stop`.
11. After the stop: see AFTER THE RUN.

### R0 — ALL READ BEFORE HIS JOIN

- **R0a: SAME.** `[20:27:39] This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z)
  (Implementing API version 26.3.build.273-stable)`; lines naming `26.1.2`: 0.
- **R0b: SAME.** `[20:27:40] [packetevents] Loading server plugin packetevents v2.14.0`; lines naming `2.13.0`: 0.
- **R0c: SAME.** `[20:27:41] [Rpg] Build: dbc4276a`, built from tree `ae20d26cc57185fb3f150ad3bd4b664edd7cdd7c`; not
  `-dirty`, not `unknown`.
- **R0d: SAME.** `powershell -File docs/gates/GATE-strength-r0b.ps1` on the deployed jar: 17 `PRESENT`, 0 `ABSENT`;
  then `ABSENT  WeaponFire.class (str/b: the melee path without the verdict is gone)`, 0 `PRESENT`; then 3 `PRESENT`
  (the controls); 23 lines.
- **R0e: SAME.** 12 lines in each log (timestamps stripped, sorted); `diff` moves ONE line, the `Loaded …` line. Against
  the gate's quoted reference line, field by field: 18 fields, 16 the same; `66 visuals -> 67 visuals`, `40 enchants
  -> 43 enchants`. The booted line: `[Rpg] Loaded 13 abilities, 67 visuals, 5 statuses, 7 elements, 43 enchants, 4
  pools, 8 fragments, 7 aspects, 32 weapons, 1 shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10
  recipes, 1 ores, 4 vein sizes`. The reference log is the boot of `ffd9cb72` (N3).
- **R0f: SAME.** Exactly 1: `[Rpg] Selftest: dev server, 815 scenarios across 93 gates [… rideable-wolf-r,
  summon-enchants, strength]`.
- **R0g: SAME.** `[20:27:42] [Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`.
- **R0h: SAME.** `[Rpg]` lines at WARN or above: 0 (lines at WARN or above of any kind: 0; the pattern's control, INFO
  lines: 94); stack frames naming our package: 0 (any `at` frame: 0); `Refusing`: 0; `Skipping`: 0.
- **R0i: SAME.** `[20:27:42] [Rpg] FIGHTWORLD sweep path=C:\Users\Neb91\IdeaProjects\minecraft-rpg-scaffold\run\world\dimensions\rpgfight
  folders=0`; `deleting` or `orphan`: 0.
- **R0j: SAME.** `JUMPATTACK `: 0; `STRENGTH `: 0.
- **R0k: SAME, by count.** 36 console lines fed (the CONTROL and the 35 rows, extracted from the table's third column),
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`. In the log after `Done`: 2 `[Server]` lines
  (`[20:27:58] [Not Secure] [Server] PARSECHECK BEGIN`, `... PARSECHECK END`); exactly 1 parse reply, the control's
  (`[20:27:58] System chat: Expected double` / `...ft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]<--[HERE]`); the 9 `rpg`
  rows' replies: 7 `Players only.`, 1 `Run this as a player.`, 1 `No player was found`, 0 parse errors. **As read:
  both `say` lines were written AFTER the 10 replies in the log's order**, all 13 lines at `[20:27:58]`.

### SG1 — SAME, every clause

- `[20:33:28] SELFTEST strength SG1 STRENGTH current=0.000 max=100.000 tick=6917` (A0 = 6917).
- `[20:33:28] SELFTEST strength SG1 DRIVE swing PlayerArmSwingEvent HAND item=bone_club`, then
  `[20:33:28] STRENGTH stamp player=BaronVonYeetus weapon=bone_club value=0.000 tick=6917` (A = 6917).
- `[20:33:31] SELFTEST strength SG1 DRIVE swing PlayerArmSwingEvent HAND item=empty`; NAMED ABSENCE: `STRENGTH stamp`
  lines in the row: 1 (no second).
- The probes, each against its own `tick=`: `tick=7012` (A + 95) `current=0.000`; `tick=7067` (A + 150)
  `current=50.000`; `tick=7117` (A + 200) `current=100.000`. Predicted 0.000, 50.000, 100.000.

### SG2 — THE CAST

- **THE WITNESS, the `SELF` line before the attack, with no wait between them** (the line carries no `tick=`; the lift's
  tick is the Strength probe's 7167 and the cast's is 7172, 5 later): `[20:33:41] SELFTEST strength SG2 SELF
  customHP=100.000/100.000 at=104.50 202.00 -3.50 onGround=false fall=1.145`. **Neither `onGround=true` nor
  `fall=0.000`.**
- **P0:** `[20:33:41] SELFTEST strength SG2 SELF customHP=100.000/100.000 at=104.50 201.00 -3.50 onGround=true
  fall=0.000` and `[20:33:41] SELFTEST strength SG2 POSITIONS ZOMBIE n=1 at=[2.00 0.00 0.00] radius=64`: P0 = (106.50,
  201.00, −3.50).
- **SAME:** `[20:33:41] SELFTEST strength SG2 DRIVE attack Player#attack target=aa69f5b1-c263-41ef-8d8d-9dce23d90dcc
  zombie d=2.238 charge=1.000 attack_damage=44.000`.
- **SAME:** `[20:33:41] JUMPATTACK cast player=BaronVonYeetus weapon=bone_club ability=Fracture cost=10.000
  before=100.000 after=90.000 victim=aa69f5b1-c263-41ef-8d8d-9dce23d90dcc tick=7172`.
- **SAME:** `[20:33:41] PLAYERHIT caster=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 source=bone_club/jump_attack
  target=aa69f5b1-c263-41ef-8d8d-9dce23d90dcc zombie element=kinetic sent=66.000 crit=false triggerScore=100`.
- **SAME:** `[20:33:41] SELFTEST strength SG2 STRENGTH current=90.000 max=100.000 tick=7174` (two ticks after 7172).
- **NAMED ABSENCES, SAME:** `JUMPATTACK refused` in the row: 0; `source=bone_club/left_click` in the row: 0.
- **SAME:** 20 ticks after: `SELF customHP=100.000/100.000 at=104.50 201.00 -3.50 onGround=true fall=0.000`; `HURT` in
  the row: 0.
- **P1:** `[20:33:42] SELFTEST strength SG2 SELF customHP=100.000/100.000 at=104.50 201.00 -3.50 onGround=true
  fall=0.000` and `[20:33:42] SELFTEST strength SG2 POSITIONS ZOMBIE n=1 at=[20.78 0.00 0.00] radius=64`: P1 = (125.28,
  201.00, −3.50).
- **K4 displacement:** **Δx = +18.78, Δz = 0.00.** Clause 1 (`n=1` both): SAME. Clause 2 (Δx > 0, |Δz| ≤ 0.05): SAME.
  Clause 3 (SG2's Δx 18.78 > SG3 (a)'s Δx 1.99): SAME. The distance, REPORTED: 18.78 (the MODEL's "after one move"
  figure, 18.780).
- REPORTED: `[20:33:41] STREAK n=0 step=0 chance=0.150 charged=true result=plain`; `DRIVE reset_charge
  HumanEntity#resetCooldown cooldown=0.0200->0.0200`; j2 `customHP=934.000/1000.000` after the hit.

### SG3 — THE CONTROLS

**(a) from the ground (j3a):**
- **P0:** `[20:33:45] SELFTEST strength SG3 SELF customHP=100.000/100.000 at=104.50 201.00 -3.50 onGround=true
  fall=0.000` and `[20:33:45] SELFTEST strength SG3 POSITIONS ZOMBIE n=1 at=[2.00 0.00 0.00] radius=64`: P0 = (106.50,
  201.00, −3.50).
- **THE SELF LINE IN THE ATTACK'S TICK: DIFFERENT, as read.** Predicted `onGround=true fall=0.000`; read `[20:33:45]
  SELFTEST strength SG3 SELF customHP=100.000/100.000 at=104.50 201.00 -3.50 onGround=false fall=0.000`, written after
  the row's turn (`CMD /tp @s ~ ~ ~ -90 0`) and before `DRIVE attack … d=2.000 charge=1.000 attack_damage=44.000`.
  `fall=0.000` as predicted; `onGround` is not. **For the seat.**
- **SAME:** `[20:33:45] PLAYERHIT caster=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 source=bone_club/left_click
  target=ec061d41-9980-430e-ba20-cd6ec8a8158d zombie element=kinetic sent=44.000 crit=false triggerScore=100`.
- **NAMED ABSENCE, SAME:** `JUMPATTACK` in (a): 0. **SAME:** `STRENGTH current=100.000 … tick=7264` before,
  `current=100.000 … tick=7267` after.
- **P1:** `[20:33:47] SELFTEST strength SG3 SELF customHP=100.000/100.000 at=104.50 201.00 -3.50 onGround=true
  fall=0.000` and `[20:33:47] SELFTEST strength SG3 POSITIONS ZOMBIE n=1 at=[3.99 0.00 0.00] radius=64`: P1 = (108.49,
  201.00, −3.50). **Δx = +1.99, Δz = 0.00**: `n=1` both, SAME; Δx > 0 and |Δz| ≤ 0.05, SAME. QUOTED for SG2's clause 3
  (MODEL 1.994).

**(b) Strength 5 (j3b):**
- **THE WITNESS** (no `tick=`; the lift's tick is the probe's 7347 and the refusal's 7352, 5 later): `[20:33:50]
  SELFTEST strength SG3 SELF customHP=100.000/100.000 at=104.50 202.00 -3.50 onGround=false fall=1.145`. **Neither
  `onGround=true` nor `fall=0.000`.**
- **SAME:** `[20:33:50] JUMPATTACK refused player=BaronVonYeetus weapon=bone_club needed=10.000 had=5.000 tick=7352`.
- **SAME:** `[20:33:50] PLAYERHIT caster=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 source=bone_club/left_click
  target=467fdd56-fedf-4fd8-bab0-0c5bbf95efec zombie element=kinetic sent=44.000 crit=false triggerScore=100`.
- **SAME:** `[20:33:50] SELFTEST strength SG3 STRENGTH current=5.000 max=100.000 tick=7354`.
- **NAMED ABSENCE, SAME:** `JUMPATTACK cast` in (b): 0.

**(c) the Iron Sword (j3c):**
- **THE WITNESS** (no `tick=`; the lift's tick is the probe's 7438; the after-probe's 7445 is the attack's + 2):
  `[20:33:54] SELFTEST strength SG3 SELF customHP=100.000/100.000 at=104.50 202.00 -3.50 onGround=false fall=1.145`.
  **Neither `onGround=true` nor `fall=0.000`.**
- **SAME:** `[20:33:54] PLAYERHIT caster=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 source=iron_sword/left_click
  target=da3c8196-ce9b-4aa9-86cf-4ec2565c2556 zombie element=kinetic sent=23.000 crit=false triggerScore=100`.
- **NAMED ABSENCE, SAME:** `JUMPATTACK` in (c): 0. **SAME:** `[20:33:54] SELFTEST strength SG3 STRENGTH current=100.000
  max=100.000 tick=7445`.

### SG4 — HIS HANDS

- Staging: `[20:33:57] SELFTEST strength SG4 STRENGTH current=100.000 max=100.000 tick=7500`; the TELL as worded in the
  gate; 24 window probes (25 `SG4 STRENGTH current` lines with the staging probe).
- **Clause 1, the cast from his own hit: SAME** (reached 10 times). The first: `[20:34:04] JUMPATTACK cast
  player=BaronVonYeetus weapon=bone_club ability=Fracture cost=10.000 before=100.000 after=90.000
  victim=dc465bc1-ab8f-455f-8ded-9136a7369080 tick=7631` (j4 is `dc465bc1`, its `MOBSEED` line). The ten casts step
  100→90→80→70→60→50→40→30→20→10→0.
- **Clause 2, the band: SAME.** The first cast's hit: `[20:34:04] PLAYERHIT caster=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5
  source=bone_club/jump_attack target=dc465bc1-ab8f-455f-8ded-9136a7369080 zombie element=kinetic sent=59.854
  crit=false triggerScore=100`, inside (55.968, 66.000]. The other nine read `sent=66.000 crit=false`.
- **Clause 3, the refill: SAME.** His last hit by the log's order: `[20:34:48] PLAYERHIT … source=bone_club/left_click
  target=dc465bc1-… sent=44.000 crit=false` (stamp `tick=8506`). The first probe after it: `tick=8550 current=0.000`;
  later: `tick=8650 current=44.000`, `tick=8700 current=94.000`.
- REPORTED: `JUMPATTACK refused` 2 (`had=0.000`, ticks 8438 and 8481); `source=bone_club/left_click` hits 13 (sent
  44.000 ×10, 20.641, 34.834, and `88.000 crit=true`); `STRENGTH stamp` lines 24. j4 at the end: `customHP=3762.671/5000.000
  … d=2.408`.
- **THE ONE ASK, his answer VERBATIM:** `[20:35:02] <BaronVonYeetus> yes`, logged as `SELFTEST strength SG4 ASK 1
  question="When your jump attack hit, did the Strength bar above your hotbar drop by 10?" answer="yes" ticks=83`. Not
  interpreted.

### EVERY HURT LINE IN THE RUN (2; `PLAYERHIT` lines, the count's control: 27)

- `[20:34:09] [Rpg] SELFTEST strength SG4 HURT before=0.000 after=0.000 defense=0.000 dealer=dc465bc1-ab8f-455f-8ded-9136a7369080 dealerType=zombie`
- `[20:34:27] [Rpg] SELFTEST strength SG4 HURT before=0.000 after=0.000 defense=0.000 dealer=dc465bc1-ab8f-455f-8ded-9136a7369080 dealerType=zombie`

Both from j4, in SG4, `before=0.000 after=0.000` (the SAFETY case the gate allows). In SG1 to SG3: 0.

### AFTER THE RUN

- `[20:35:02] [Rpg] SELFTEST RUN FINISHED`; `SELFTEST RUN RESTORED … gamemode=SURVIVAL … time=1000 weather=clear …
  difficulty=NORMAL …`; `SELFTEST RUN PAD tickets released=12 cause=end`.
- The clean stop: `[20:35:09] Stopping server`, `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`, `Saving players`, `Saving worlds`,
  three `Saved … chunks` lines, `[20:35:10] All RegionFile I/O tasks to complete`. The boot command exited 0.
- `java.exe`: 0. The booter ran no `tail` of his own; the console feeder: 1 before the kill, **0** after.
- **His profile file: DIFFERENT from the backup, as read.** Now 389 bytes, SHA-256
  `BD4829BD7987250BA1918C64852C6638B454444D56E19EA411F53B3700B30528`, against the backup's `9797BA80…889126`. Three
  fields moved: `lastSeenEpochMillis` 1796887754342 → 1796952909267, `health` 152.0 → 172.0, `mana` 71.8 → 82.3
  (written at the stop: `[Rpg] HEALTH SAVE … state=live current=172.000 writes=172.000`, `MANA SAVE … current=82.300
  writes=82.300`). Neither file has a Strength key. **For the seat** (carried state 4 predicted the file reads the same).
- The world after (NbtIo on scratchpad copies, its working directory the scratchpad; `latest.log` 102,664 bytes and 447
  `.gz` before and after): `difficulty:"normal"`; overworld `total_ticks:25000L`; `raining:0b`, `thundering:0b`;
  `playerGameType=0`.

### THE SEAT'S NOTES, MADE AT APPROVAL (2026-12-10), VERBATIM

N1. THE STACK names #520 at c227d805. Its head is b9259107: it gained the lint's one named exception (amendment 3,
    U1). Its tier, LIGHT, does not change.
N2. CARRIED STATE 2: every head equals the list above; ride/m-gate-r is a016c4ca. Any difference is a STOP.
N3. R0e's reference log is the boot of ffd9cb72, not 50fa5119. Name the build it is. R0e binds the BOOTED "Loaded"
    line: equal to the reference line the gate quotes, field by field, except "67 visuals" and "43 enchants".

### CC'S CALLS ON THIS BOOT

- R0e's reference is the decompressed `2026-12-10-1.log` (the seat's ruling 3). *Alternative: STOP for a reference.*
- The backup is a fresh `2026-12-10-pre-strength-2` (the seat's ruling 4). *Alternative: the lost context's 02:52 folder.*
- The witnesses carry no `tick=`; each is placed in the attack's tick by the file's step order (no wait between
  `probe_self` and `attack`) and by the 5-tick gap between the lift's probe and the cast or refusal line.
  *Alternative: mark each witness NOT READ for its tick.*
- R0k's extraction took each table row's FIRST backticked span of the third column (the `rpg` rows' text after the
  span is prose). *Alternative: hand-copy the 36 lines.*

**Status, appended 2026-12-10: RUN on `dbc4276a`. R0 SAME on every clause. SG1, SG2, SG3 (b), SG3 (c) and SG4 read as
predicted on every clause; SG3 (a)'s ground `SELF` line read `onGround=false` (DIFFERENT, as read); his profile file's
SHA-256 moved (health, mana, last seen). Both for the seat. His answer: "yes".**

## PART A's READ: SG3 (a)'s `onGround=false` after an in-place tp (2026-12-10, appended; nothing above is edited)

READ by `javap -c -p` on `run/versions/26.3/paper-26.3.jar` (manifest `26.3-273-f9a9898`) and, where marked CLIENT, Ben's
`.minecraft/versions/26.3/26.3.jar`. The account is `docs/accounts/strength-reads.md`, section `SG3A`, added on `rr/a-gate`. **NOT SOURCED.**

- **False, sourced:** the tp writes `onGround` true (`TeleportCommand.performTeleport` 247, after zeroing his vertical speed at 233 to 242); his acknowledgement writes it false (`handleAcceptTeleportPacket` 178 passes `false` to `handlePlayerPositionChange`, which stores it at 1171 to 1173; CLIENT `ClientPacketListener.handleMovePlayer` 45 to 76 sends the acknowledgement alone); the one `doTick` between the tp and the probe writes nothing (`Entity.move` 641 to 668 skips its write on a move of zero y, a player being client-authoritative).
- **"Nothing writes it true before his next movement packet": not shown, and the READ points the other way.** From the second `doTick` after the tp (`ServerGamePacketListenerImpl.tickPlayer` 50, `Player.tick`, `LivingEntity.aiStep` 616 to 632, `travelInAir` with gravity at 125 to 128), `Entity.move` 729 stores `verticalCollisionBelow`, true for a move of non-zero y into the floor. The non-zero y of that move is INFERRED: no write of his speed was found on the acknowledgement's path.

**SG3 (a): OPEN, the READ did not source it.**

## THE SEAT'S RULINGS ON THE BOOT OF `dbc4276a` (2026-12-10), VERBATIM, appended 2026-12-10

1. The readings commit 1985aff7 is accepted: the seat read it from origin (one file, 214 lines added, 0 removed, 0
   carriage returns). Your CC'S CALLs (each witness placed in its attack's tick by the file's step order; R0k's
   extraction) are accepted.
2. R0: passed as read. SG1, SG2, SG3 (b), SG3 (c), SG4: every clause SAME. Ben's answer, "yes", is a yes.
3. SG3 (a), the SELF line's onGround=false:
   - IF PART A IS SOURCED: WRONG PREDICTION WHERE THE GAME WAS RIGHT. Source: your READ, named with its method and
     offsets. The control's point holds: fall=0.000, so vanilla judged no critical, and the row read a left_click
     hit of 44.000 and no JUMPATTACK line.
   - IF NOT SOURCED: write "SG3 (a): OPEN, the READ did not source it" and report it as a STOP of this item only.
     Do everything else in this brief.
4. HIS PROFILE FILE'S SHA-256: WRONG PREDICTION WHERE THE GAME WAS RIGHT. Carried state 4 said the file reads the
   same; it cannot: lastSeenEpochMillis is written every session, and health and mana are saved live at the stop
   (your HEALTH SAVE and MANA SAVE lines). Source: the seat's READ of origin at dbc4276a: storage/src/main/java
   holds no "strength" in any case (0 lines), and PlayerProfile has no such field. Your reading: neither file has a
   Strength key. Closed.
5. The status, appended: with 3 sourced, "RUN 2026-12-10 on dbc4276a. PASSED: every row as predicted but two wrong
   predictions, each closed by a dated note above." With 3 open, the same line with "SG3 (a) OPEN" in place of PASSED.

*Note, CC, 2026-12-10:* the readings commit `1985aff7` is `a46193d7` on origin after the stack was rebased onto
`ride/m-gate-r` `6a6d55b3` (the seat's brief, PART C; `git range-diff`: every commit `=`).

**Status, appended 2026-12-10: RUN 2026-12-10 on dbc4276a. SG3 (a) OPEN: every row as predicted but two wrong
predictions, each closed by a dated note above.**

### THE SEAT'S NOTE NE, MADE AT ITS APPROVAL OF GATE-wolf-enchants (2026-12-10), VERBATIM (appended by CC in that boot's readings commit)

"THE SEAT'S RULING 3, 2026-12-10.
SG3 (a), the SELF line's onGround=false: WRONG PREDICTION WHERE THE GAME WAS RIGHT. Source: CC's READ of
2026-12-10 (strength-reads.md, SG3A, steps 1 to 4): TeleportCommand.performTeleport 246 to 247 writes onGround
true; his acknowledgement writes it false (handleAcceptTeleportPacket 178 to 180 into
handlePlayerPositionChange 1171 to 1173); the one doTick between the tp and the probe writes nothing
(Entity.move 641 to 668). The probe was one tick after the tp. The seat's test for SOURCED named a mechanism
the READ shows is not the game's and that the reading does not need: the error is the seat's. The control's
point holds: fall=0.000, vanilla judged no critical, a left_click hit of 44.000, no JUMPATTACK line. CLOSED.
Status, appended: RUN 2026-12-10 on dbc4276a. PASSED: every row as predicted but two wrong predictions (SG3
(a)'s onGround; the profile file's SHA-256), each closed by a dated note. The status line above this one said
more than was true while SG3 (a) was open (CC's flag, accepted)."

**Status, appended 2026-12-10 (the seat's NE, above): RUN 2026-12-10 on dbc4276a. PASSED: every row as predicted but two
wrong predictions (SG3 (a)'s onGround; the profile file's SHA-256), each closed by a dated note.**
