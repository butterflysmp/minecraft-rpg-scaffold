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
`content/builds/melee_fire.yml`'s header comment corrected to what the file holds (a comment only). **ONE PIECE OF CODE
(the brief's G6, ruled by the seat in Amendment 2, ruling 2), as the example names its X1: `SelfTestSnapshot` now captures
the world's `fall_damage` rule at run start and puts it back in its one restore, beside the four rules it already covered
(`spawn_mobs`, `spawn_phantoms`, `keep_inventory`, `immediate_respawn`), and nothing else**: a field, its capture, its
restore (`SelfTestPadWiringTest.theSnapshotCapturesAndRestoresFallDamage`). It does not touch the `RESTORED` line. No other
main source. RD1's hit needs no code: it is the vanilla `damage` command's, GATE-armor-sets AS18's form.

**AMENDMENT 1 (the seat, 2026-12-17, after reading `f9a1c4d8`), BUILT HERE, BEFORE ANY BOOT.** R1: AT1d's stamp order
stands as the code writes it. R2: LF1 keeps fall damage ON (its only witness that the launch's own fall is absorbed); its
tell asks ONE launch and tells him to stop if the landing hurts (**R2's count of launches with fires in LF1 reaches his
maximum: STOPPED for the seat, SAFETY; RULED in Amendment 2, below**). R3: AT1 runs with the world's `fall_damage` rule OFF, put
back ON (below, and CARRIED STATE C7 and C14). R4: the setup's `preflight_void` covers what AT1's fire and blast can act on
beside the pad. A5 to A9: the stamp order executed; every bound line predicted from its real writer, driven; LF1a's
charges bound only before any fire; WN1's Strength staged at 90; the tells name the key.

**AMENDMENT 2 (the seat, 2026-12-17, ruling on Amendment 1's STOP), BUILT HERE, BEFORE ANY BOOT.** Ruling 1: **in LF1 a
fire is impossible.** The cast is DRIVEN, the stone is then TAKEN (`clear_inventory`), and a second tell says GO; with no
stone there is no `StoneCaster.cast`, so no fire (READ below, LF1). LF1 binds a new named absence, 0 `ATTACK fire`.
Amendment 1's A7 is WITHDRAWN. AT1 now binds `strength=` and `apex_ticks=` on every `LAUNCH` line it logs. SAFETY for LF1
is reading 1 alone. Ruling 2: `fall_damage` joins the snapshot's restore (the one piece of code, above); the scenario keeps
its own steps, and WHAT BEN TYPES says which mechanism covers which ending. Ruling 3: AT1g cites the ability file's header
and the tests that hold it, not "R14".

**AMENDMENT 3 (the seat, 2026-12-17, from its read of `875d7b38`), BUILT HERE, BEFORE ANY BOOT. Three safety changes, no
main source.** (1) Fall damage goes back ON only while he stands on the pad: in AT1 and in ASK1, `return`, 20 ticks, THEN
`gamerule fall_damage true`. A teleport does not reset his fall distance (READ, javap; SAFETY), so a run ENDED while he is
in mid-fall in AT1 is NOT covered (C13). (2) LF1's stand moves to the middle of the pad, M = F + (21, 0, 0), 13.5 blocks from
the nearest rim; a standing launch with a movement key held throughout drifts 5.676 blocks (EXECUTED, a MODEL, INFERRED);
LF1's first tell adds "Stand still: do not walk." (3) Two new unit tests put the caster inside his own burst and at his
own blast's origin, untouched, with a hostile at his distance struck; dropping `CastExecutor.ringPass`'s id skip turns both
red.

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
- **His own burst and his own blast never striking him** (Amendment 2, ruling 3). The ability file's header
  (`solar_divergence.yml`): *"Both strike hostile mobs only, never a player, by Solar Flare's own path"*. Held for A PLAYER
  inside each radius by `SolarDivergenceCastTest.theFireballBurstsTwentyBlocksOutFor200WithinFive_andReportsItsPointAndCauseOnItsTick`
  (a player 1.414 from the burst, untouched) and `SolarDivergenceCastTest.theBlastStrikesWithinEightOfThePointItIsGiven` (a
  player 1.0 from the blast, untouched). **THE CASTER HIMSELF, SINCE AMENDMENT 3:**
  `SolarDivergenceCastTest.theCasterInsideHisOwnBurstIsUntouched_aHostileAtHisDistanceIsStruck` (the fireball stopped by a
  mob 3 ahead, its burst 3 from him; a hostile 3 from the burst struck for 200) and
  `SolarDivergenceCastTest.theCasterAtHisOwnBlastsOriginIsUntouched_aHostileBesideItIsStruck` (the blast at his own feet, as
  it always is in the game; a hostile 2 away struck for 260). **He is skipped BY HIS ID** (READ, `CastExecutor.ringPass`:
  `c.id().equals(caster.id())`, which both the burst and the blast reach), not only by his side: the tests' caster is a
  MOB-side body, so the side table alone would strike him, and dropping the id skip turned both red (EXECUTED).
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
3. **At LF1 he is moved to the middle of the pad, and a first line tells him** his turn comes in a few seconds, to stand
   still and not walk, a bar will appear at the top of his screen, and when
   the next message says GO he presses Space once and lets go, touching nothing else until he is back on the ground and the
   next message appears; and if the landing hurts him, he stops and touches nothing more. **The row then casts for him**
   (the drop, as in WN1 and RD1) **and takes the stone from his inventory**, and a second line says **GO: press Space once
   now, and let go.** He has no stone in LF1 after the cast, so he cannot fire. Fifteen seconds are given after GO, then
   ten seconds' hands-off. **At AT1 a line asks him** to press Q once himself, then Space, and while in the air to look at
   the three zombies and right-click with the stone, up to three times, aiming only at the zombies, because he is carried
   to wherever the fireball lands and the platform has edges. Sixty seconds are given, then ten seconds' hands-off. **The
   key is Q because Q is vanilla's Drop key, READ by javap on the 26.1.2 client jar (`key.drop` 81 = Q; the newest client
   jar on this machine), and the stone's ultimate key IS his Drop key, whatever he has bound it to** (the driver WN1 and RD1
   use is the drop, `HumanEntity#dropItem`, READ). **Fall damage is OFF in AT1 only** (SAFETY).
4. **At ASK1 a gold line asks him:** *"While Solar Divergence was active, did a red bar at the top of your screen show your
   charges and count the seconds down? Answer: yes, or no."* He answers in chat in his own words.
5. Then `/stop`, and nothing else.

What the rows change, and what the run puts back: his inventory (cleared, then the stone), his worn armour and off hand
(emptied in the setup), his accessory slots (cleared), **his Build cell (set to Fire Melee with Solar Divergence on Q;
his cell is mage/fire)**, his Strength, his health (healed); night, clear weather, difficulty normal. The run's snapshot
puts each back.

**THE WORLD'S `fall_damage` RULE: WHICH MECHANISM COVERS WHICH ENDING** (Amendment 2, ruling 2). Two mechanisms:
- **The scenario's own steps:** LF1 sets it ON; AT1 sets it OFF before its tell and, after its hands-off wait, `return`s
  him to the pad, waits 20 ticks, and only THEN sets it ON (Amendment 3, item 1); ASK1's first three steps are the same
  `return`, 20 ticks and ON, so a skipped AT1 step (a row's skip moves on to the next row, READ, `SelfTestRun`) still
  ends ON, and ends ON with him standing on the pad. They cover **the normal end** (a run that reaches ASK1).
- **The snapshot's restore, the backstop:** `SelfTestSnapshot` captures the rule at run start and puts it back in
  `restore` (this PR's one piece of code). READ, `SelfTestRun`: every end goes through its private `end(...)`, which calls
  `restoreRowRules` and then `snapshot.restore`. Reaching it: **the normal end** (`end("FINISHED")`); **his stop of the
  run** (`/rpg selftest stop`, `SelfTestService` → `end("STOPPED by /rpg selftest stop")`); **his quit**
  (`SelfTestService.onQuit` → `endAtQuit`); **the plugin's disable at `/stop`** (`RpgPlugin.onDisable` →
  `SelfTestService.onDisable` → `endAtDisable`, every task inline). **His death does NOT reach it by itself:** `advance()`
  checks `invalidated()` (`"the player died"`) only between steps, and a wait is a task on his own scheduler, which a death
  retires (`PaperScheduler.onEntityLater` passes no retired callback). So a death inside a wait STALLS the run silently, as
  GATE-sunder's run 2 recorded (its "RUN-LOOP FINDING", still unfixed), and the restore then runs only when he stops the
  run, quits, or the server stops. A death the run notices between steps does reach it (`end("ABORTED the player died")`).
  **So after a death, the restore needs one of the other three endings.** C14 reads the rule after the stop whichever way
  the run ended.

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
C7. The world's saved difficulty, time and weather, before and after. **AND ITS FALL-DAMAGE RULE, BEFORE: PREDICTED ON.**
    Instrument (the booter can run it with the server down; no Minecraft jar is loaded, so nothing rolls the log): the
    backup's copy of `world/dimensions/minecraft/overworld/data/minecraft/game_rules.dat` (gzipped NBT; the 26.3 world keeps
    its game rules there, READ 2026-12-17: 809 bytes), read by `gzip -dc < game_rules.dat | perl -ne
    'while(/minecraft:(fall_damage|keep_inventory)(.)/g){printf "%s=%d\n",$1,ord($2)}'`, which prints each byte rule's value
    byte. **PREDICTED `fall_damage=1`** (on), with the CONTROL `keep_inventory=0` (a different value from the same file, so
    the instrument reads values and not a constant). READ 2026-12-17 on the live file: `fall_damage=1`, `keep_inventory=0`.
    **If it reads 0 before the boot, STOP: LF1 would read a landing with fall damage off.**
C8. **REPORTED, not bound:** `mining.dev-pack-on-join` in `run/plugins/Rpg/config.yml`. ASK1 does not depend on the pack:
    the bar is vanilla's boss bar with plain text (`UltimateWindowService.show`, READ). And no `run\rpgfight`.
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
    mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read, its clock time recorded**; his first `joined the game` time beside it.
C12. **Ben types the command, once.** Then `/stop`.
C13. **THE FALL-DAMAGE STEPS RAN** (REPORTED from the run's lines): LF1's `CMD gamerule fall_damage true`, AT1's `CMD
    gamerule fall_damage false` and `CMD gamerule fall_damage true`, and ASK1's `CMD gamerule fall_damage true`, each with
    its reply. A run that ended between AT1's two (an `ABORTED` line) is told to the seat and to Ben at once: the snapshot's
    restore puts back the run-start value (Amendment 2, ruling 2; WHAT BEN TYPES says which endings reach it), and C14
    reads it. **A death during a wait stalls the run** (WHAT BEN TYPES): if the row's lines stop, the booter tells Ben to
    type `/rpg selftest stop`, so the restore runs. **IF THE RUN MUST BE STOPPED DURING AT1 (his stop, or the server's),
    WAIT UNTIL HE IS ON THE GROUND** (Amendment 3, item 1): a run ended while he is in mid-fall is NOT covered. The
    restore teleports him and puts the rule back ON in the same pass, and a teleport does not reset his fall distance
    (SAFETY, READ), so his next landing would price the whole fall with the rule ON.
C14. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile file, his builds file and the world read again against the backup; every
    field that moved is named. **The fall-damage rule AFTER: PREDICTED ON**, by C7's instrument on the LIVE
    `game_rules.dat` (the server saves it at stop), with its control. **If it reads `fall_damage=0`, that is reported to
    the seat and to Ben at once**, and nothing is changed by the booter.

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
  (37 console lines between the brackets, 39 in all). **PREDICTED, by COUNT:** 2 `[Server]` lines; **exactly 1 parse
  reply** after `Done`, the control's (`Expected double`); **0** of the 5 rows of ours (`build`, `rpg heal 1000000`, `rpg
  mana refill`, `rpg strength set 100`, `rpg strength set 90`) a parse error. Their replies are REPORTED (refusals of the
  console: `Players only.`, `Run this as a player.` and their like), not bound. **From the console nothing under the guard
  executes, so `damage @s …` hurts nobody, and neither `gamerule fall_damage` form changes the rule.**
  **New to any boot (18, marked in the table):** vanilla `damage @s 0.2 minecraft:mob_attack by @e[tag=r1,distance=..16,limit=1]`
  (AS18's form with a distance bound and a new tag), the four summons (first-update's body with new tags, offsets and
  attribute values), the five placings, the four kills with new tags, LF1's stand at the middle of the pad (Amendment 3), `gamerule fall_damage false` and `gamerule
  fall_damage true` (the rule's name READ from the pinned 26.3 API jar, `GameRules.FALL_DAMAGE` = `fall_damage`), and ours,
  `rpg strength set 90`.
  **No row may be dropped for a parse error but LF1 and AT1** (droppable): a parse error on `kill @e[tag=a1,…]`, a2's or
  a3's, their summons, placings or AT1's stand makes AT1 NOT RUN, and one on LF1's stand makes LF1 NOT RUN, each recorded UNREAD with its tests, and Ben is told the
  command that leaves it out (`solar-divergence.WN1.RD1.LF1.ASK1`). **A parse error on any form WN1 or RD1 sends, OR ON
  EITHER `gamerule fall_damage` FORM, is an R0 failure: STOP, no row runs, Ben is told not to log in** (an OFF that does
  not parse would leave AT1 with fall damage on; an ON that does not parse would leave it off after AT1).
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (36), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-solar-divergence.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 36 (31 vanilla, 5 ours;
`GateSolarDivergenceCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 36). The table is in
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
| 8 | `execute align xz positioned ~21.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~21.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 9 | `execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=r1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=r1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 10 | `gamerule fall_damage false` | `execute if entity @s run gamerule fall_damage false` — **NEW TO ANY BOOT** |
| 11 | `gamerule fall_damage true` | `execute if entity @s run gamerule fall_damage true` — **NEW TO ANY BOOT** |
| 12 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 13 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 14 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 15 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 16 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 17 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 18 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 19 | `kill @e[tag=a1,distance=..64]` | `execute if entity @s run kill @e[tag=a1,distance=..64]` — **NEW TO ANY BOOT** |
| 20 | `kill @e[tag=a2,distance=..64]` | `execute if entity @s run kill @e[tag=a2,distance=..64]` — **NEW TO ANY BOOT** |
| 21 | `kill @e[tag=a3,distance=..64]` | `execute if entity @s run kill @e[tag=a3,distance=..64]` — **NEW TO ANY BOOT** |
| 22 | `kill @e[tag=r1,distance=..16]` | `execute if entity @s run kill @e[tag=r1,distance=..16]` — **NEW TO ANY BOOT** |
| 23 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 24 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 25 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 26 | `rpg heal 1000000` | `rpg heal 1000000` (ours; from the console: never a parse error) |
| 27 | `rpg mana refill` | `rpg mana refill` (ours; from the console: never a parse error) |
| 28 | `rpg strength set 100` | `rpg strength set 100` (ours; from the console: never a parse error) |
| 29 | `rpg strength set 90` | `rpg strength set 90` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 30 | `summon zombie ~12 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~12 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 31 | `summon zombie ~12 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~12 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 32 | `summon zombie ~12 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~12 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 33 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.2},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.2},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 34 | `time set 18000` | `execute if entity @s run time set 18000` |
| 35 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 36 | `weather clear` | `execute if entity @s run weather clear` |

<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

The pad's preflighted box is `-2 -13 45 13` (the setup's `preflight`: the pad's whole interior, dx -2 to 45, dz -13 to 13,
`SelfTestPadShape`). The pad's floor is at Y 200, a BARRIER rim one block wide round it from the floor to 4 above it ("so
he cannot walk, slide or be knocked off", `SelfTestPadShape`'s javadoc, READ), and **nothing is built above** (READ,
`SelfTestPadShape`: `RIM_HEIGHT` 4, `kindAt` returns no cell above it). F is his stand after `execute align xz positioned
~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`; S is AT1's after `execute align xz positioned ~12.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`; M
is LF1's after `execute align xz positioned ~21.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` (Amendment 3, item 2), each from F, where
`return` puts him. **The pad's interior from F (READ, `SelfTestPadShape`): `X1` -2 to `X2` 45, `Z1` -13 to `Z2` 13**, the
rim one block outside it.

| what | where | inside the box and the pad interior |
|---|---|---|
| his stand, WN1, RD1 | F | yes |
| r1 (RD1) | F + (3, 0, 0) | yes |
| his stand, LF1 (Amendment 3) | M = F + (21, 0, 0), the middle of the interior: from his centre to each rim's inner face 23.5 west, 24.5 east, 13.5 north, 13.5 south (13.2 less his half-width) | yes |
| his drift in LF1, a standing launch with a movement key held throughout | up to 5.676 blocks from M (`lf1_theStandIsTheMiddle_andAStandingLaunchDriftsLessThanTheNearestRim`, EXECUTED, a MODEL, INFERRED) | yes: inside the 13.2 to the nearest rim; a running or sprinting start is NOT covered |
| his stand, AT1 | S = F + (12, 0, 0) | yes |
| a1, a2, a3 (AT1) | S + (12, 0, -2), S + (12, 0, 0), S + (12, 0, 2) = F + (24, 0, -2 to 2) | yes |
| his launch over M or S (LF1, AT1) | up to 8 blocks above his feet, his head 9.8 (`LaunchPhysics.apexBlocks`, 8.000) | the column is READ before each tell: `probe_blocks: "AIR 0 0 0 0 10 0"` |
| the fireball's burst (AT1, ACTS on hostile mobs by radius 5) | up to 20 blocks from his eye along his look | **NO: the seat's ruling (Amendment 1, R4): `preflight_void`, below** |
| the crash's blast (AT1, ACTS on hostile mobs by radius 8) | at his feet where he comes to rest, up to 20 from where he fired | **NO: the same `preflight_void`, below** |

**THE OPEN SKY (the brief):** each real-hands row reads his column, from his feet block up 10 more, before its tell:
**`BLOCKS AIR count=11 box=0 0 0 0 10 0`** (`SelfTestDrivers.probeBlocks`, READ). The launch's apex puts his head below the
11th block (`GateSolarDivergenceNumbersTest.lf1_at1_hisColumnIsAirToTheApex`: floor(8.000 + 1.8) = 9, so blocks 0 to 10
cover it). A count below 11 makes that row VOID (it protects LF1's apex and the 0-HURT clause: a block over his head ends
the rise, `LaunchFlightTest.l4_aCeilingBeginsTheFloatEarly`).

**THE REACH THAT CANNOT FIT THE PAD, AND THE SEAT'S RULING FOR IT (Amendment 1, R4; gate-rows, THE PAD RULES:
"`preflight_void` covers it and the table says what the check cannot cover").** A 20-block fireball from the apex over S can
burst beyond the pad's rim (beyond dz ±13 if he looks to the side, west of dx -2 only if he turns round, above the rim if
he looks up), and the crash then carries him to that point (`WindowAttacks`, READ: toward the burst at 1.5 blocks a tick).

**WHAT `preflight_void` DOES (READ, `SelfTestRun`'s PREFLIGHT_VOID step, `SelfTestDrivers.preflightVoid`,
`SelfTestVoid`):** in the SETUP, before any row, from his feet block, it walks every column of its box that lies OUTSIDE
the pad's footprint (interior and rim); a column in an unloaded chunk is counted and never read; in a loaded one every
height of the box is read for a SOLID block. One solid block ends the WHOLE run before any row (`ABORTED preflight_void: a
solid block beside the pad, no row ran`) and tells Ben so; a pass logs `PREFLIGHT void ok box=… outside=… unloaded=…
read=… solid=0`. The box's east and south reach at most 64, its heights at most 8 either side of his feet
(`SelfTestVoid.parse`). The other gates that use it size it to their own reach: `-28 -28 48 28 -8 8` (a blink's 28; tools,
pylons, parties and four more) and `-8 -28 48 28 -3 1` (the tomes).

**THE BOX HERE: `preflight_void: "-16 -28 52 28 -8 8"`** (`GateSolarDivergenceNumbersTest.at1_theVoidBoxCoversAFireAndABlastAlongTheGround`,
EXECUTED): what AT1's fire and blast can act on along the ground, from S = F + 12 east, the fireball's 20 plus the blast's 8
= 28 every way (dx -16 to 40, dz -28 to 28), and from the bodies' line F + 24, where a crash aimed as the tell asks comes
down, 28 more east (to dx 52). It reads **2483** columns outside the footprint (executed), each from 8 below his feet to 8
above. **PREDICTED: `PREFLIGHT void ok box=-16..52 east -28..28 south dy=-8..8 outside=2483`, `solid=0`**; `unloaded=` and
`read=` are REPORTED (they depend on which chunks are loaded). Columns dx 49 to 52 are read by no other gate's box: a solid
block there ends the run with no row, which is safe, and is reported.

**WHAT THE CHECK CANNOT COVER, said plainly:** (1) **heights**: a fireball aimed upward bursts up to 20 blocks from his eye,
up to about 30 above the floor, and the verb reads no higher than 8 above his feet; (2) **a chain**: an attack fired after
an earlier crash left him somewhere else reaches 28 from THERE, and three chained attacks can reach farther than the box;
(3) **what is not solid**: water, lava and air are not solid, so the check passes over a lake or a lava pool below or beside
the pad; (4) **unloaded columns**, which it counts and does not read; (5) **anything below 8 under his feet**, the whole fall
from the pad's height to the ground if he is carried off it. **What it does cover:** no solid block beside the pad within
its box, so no fireball bursts on terrain there and no crash lands him on terrain there.

The bursts and the blast strike hostile mobs only, never a player (`solar_divergence.yml`'s header, READ: by Solar
Flare's own path). Every kill is bounded to a row's tag (`distance=..16`; a1 to a3 `..64`, since he may have moved) or to
`selftest`.

## SAFETY — PLANNED 1.200 (RD1); LF1'S FALLS, READING 1 ALONE (THE STONE IS TAKEN); AT1 WITH FALL DAMAGE OFF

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

**LF1, FALL DAMAGE ON (the seat's ruling, Amendment 1, R2):** LF1 is the only witness that the launch's own fall is
absorbed, so the world's `fall_damage` rule is ON for it (set ON as its last step before the first tell). Its GO asks **ONE
launch**, and its first tell tells him that if the landing hurts him he stops and touches nothing more. **No fire can
happen in LF1 (Amendment 2, ruling 1):** the cast is driven and the stone then taken, so only reading 1 below applies; a
LAUNCH or FLOAT never needs the stone (READ, LF1).
- **ONE UNABSORBED FALL FROM THE APEX** (EXECUTED, `GateSolarDivergenceNumbersTest.safety_oneUnabsorbedFallFromTheApex`): the
  apex 8.000 blocks (`LaunchPhysics.apexBlocks` of the shipped launch); vanilla's fall rule `floor(fall + 1e-6 - 3)` (READ,
  javap of the 26.3 server jar, `LivingEntity.calculateFallDamage` and `calculateFallPower`; `SummonLeap.fallDamage`) =
  **5**; rerouted as a FALL by `RerouteDamagePrice.of` (no mob source; his bar puppeted, so 5 x 350 / 20) = **87.500**;
  **79.545 at his staged Defense 10** (READ: the reroute hands it to `applyDamage(amount, id)`, whose default rule is
  `DefenseRule.APPLIES`, `CombatantHandle`).
- **READING 1, HOW MANY LAUNCHES ONE WINDOW HOLDS, WITH NO FIRE** (EXECUTED, `r2_theLaunchesOneWindowHolds_andTheirFalls`): one launch,
  start to next jump, is **58 ticks** (the rise 14, the float 30, the fall from where the float leaves him to the floor on
  vanilla's gravity and drag, and one tick to jump again: a MODEL of his client's movement on the rule LaunchPhysics solves
  the rise with, INFERRED); from one tick after the cast, **4** launches begin inside the window's 200 ticks. The cooldown
  (7200) forbids a second cast in the row. **Four unabsorbed falls: 318.182 at his staged Defense 10** (350.000 at Defense
  0). **Below his maximum of 350 at Defense 10. A failure case, never planned.** From GO, 5 ticks after the cast, the same
  4 fit in what is left of the window (`lf1_theClock_theCastTheStoneTakenThenGo_andTheWaitOutlastsTheWindow`, EXECUTED).
- **READING 2, KEPT ONLY AS THE REASON THE STONE IS TAKEN (Amendment 2, ruling 1; it was STOPPED under Amendment 1).**
  Were a fire possible in LF1, a fire ends the float early and the crash carries him down at 1.5 a tick, its landing a
  fall of the same height. EXECUTED as a MODEL (`r2_withFires_aShorterCycle_andTheLaunchesThatFit`, INFERRED: fired at the
  apex straight down, the eye 1.62): a launch with a fire is **26 ticks**; two fires first, then launches with no fire, fit
  **5** launches, and five unabsorbed falls are **397.727 at Defense 10, above his maximum**. **It cannot happen here:**
  LF1 has no stone after the cast (LF1, its 0 `ATTACK fire` clause).

**AT1, FALL DAMAGE OFF, PUT BACK ON (the seat's ruling, Amendment 1, R3).** The crash can carry him 20 blocks any way, above
the pad or off it, and a landing the mark did not absorb could exceed his health. So AT1 sets `gamerule fall_damage false`
after its staging and just before its tell, and puts it back ON only once he stands on the pad: after its hands-off wait,
`return`, 20 ticks, then `gamerule fall_damage true`; ASK1 does the same as its first three steps (Amendment 3, item 1;
WHAT BEN TYPES). **With the rule off, AT1 cannot deal him fall damage:** READ (javap, the
26.3 server jar), `Player.isInvulnerableTo` returns true for a source tagged `IS_FALL` when `GameRules.FALL_DAMAGE` is
false, and `LivingEntity.hurtServer` asks `isInvulnerableTo` at its head, before Paper's `handleEntityDamage` raises the
`EntityDamageEvent`: so no FALL event is raised at all, and nothing reaches our reroute. **Still not covered, said plainly:**
if a crash carries him off the pad, what lies below it: **lava** (fire and lava damage are not fall damage), **water** (he
can drown, and a water landing reads `reason=absorbed`), and the **void** under the world (not fall damage either); and
any harm from mobs off the pad (natural spawning is off for the run, `spawn_mobs false`, but a mob already there is not
cleared beyond 64). Nothing new was READ for these.

**A TELEPORT DOES NOT RESET HIS FALL DISTANCE (Amendment 3, item 1; READ, javap, the 26.3 server jar
`run/versions/26.3/paper-26.3.jar`).** A Bukkit teleport of a player reaches `ServerGamePacketListenerImpl.internalTeleport`,
which sets his position through `Entity.teleportSetPosition` (`setPosRaw`, the rotations, `reapplyPosition`,
`setOldPosAndRot`, `setDeltaMovement`, `clearMovementThisTick`); neither writes `fallDistance`, and in `CraftEntity`,
`CraftHumanEntity`, `CraftLivingEntity` and `CraftPlayer` the field is touched only by `getFallDistance` and
`setFallDistance`. It is reset only by movement and contact: `Entity.checkFallDamage`, `move`, `updateFluidInteraction`,
`makeStuckInBlock`, a bubble column, `LivingEntity`'s climbing, `Player.aiStep`, `rideTick`, and in
`ServerGamePacketListenerImpl.handlePlayerPositionChange` when his reported position rises above the last good one. So:
- **AT1's and ASK1's `return` while he is still falling:** he arrives on the floor carrying the fall so far; his first
  ground contact prices it, with the rule still OFF (no FALL event, above), and `checkFallDamage` then clears it
  (INFERRED from the method's name and its writes to the field; the order inside it was not read). The 20 ticks are that
  landing's time. The rule then goes ON with him standing.
- **A RUN ENDED WHILE HE IS IN MID-FALL IN AT1** (his `/rpg selftest stop`, or the server's `/stop`): **NOT COVERED.** The
  snapshot's restore teleports him (`p.teleport` at a server stop, `teleportAsync` otherwise) and then, in the same pass,
  puts the rule back to its run-start value, ON (C7) (READ, `SelfTestSnapshot.restore`: the teleport, then the rules in
  `scheduler.onGlobal`). He keeps his fall distance, so his next landing prices the whole fall with the rule ON: from the
  pad's height that can exceed his health. **C13 tells the booter: if the run must be stopped during AT1, wait until he is
  on the ground.** No code is written for it (the amendment).

**LF1'S DRIFT (Amendment 3, item 2).** LF1 has fall damage ON, and an unprotected fall from Y 200 exceeds his health. So
LF1 stands at M, the middle of the pad: 13.5 blocks from the nearest rim (north and south), 13.2 less his half-width.
**EXECUTED, a MODEL on vanilla's air movement, INFERRED** (`GateSolarDivergenceNumbersTest.lf1_theStandIsTheMiddle_andAStandingLaunchDriftsLessThanTheNearestRim`):
a standing launch with a movement key held at a walk from the jump to the landing (the rise 14 ticks and the fall back to
the floor 13 ticks at vanilla's horizontal drag, the float 30 ticks at the shipped air drag 2.968; each tick the push
0.98 x 0.02, the move, the drag, `LaunchPhysics`' javadoc) drifts **5.676 blocks**, inside the 13.2. The model's float
alone from rest equals `LaunchPhysics.floatSteer`, the shipped steer of 2 blocks (cross-checked). **NOT COVERED: a running
or sprinting start**; the first tell says "Stand still: do not walk."

**Nothing else aims a hit at him.**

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
20 ticks; `rpg mana refill` (so the Left could cast Sunder if the takeover were not there); `rpg strength set 90`; 2 ticks;
`probe_strength`; the view one tick before; **`drop: selected` (the cast)**; 5 ticks; `probe_strength`; the view; **`swing:
HAND`**; 5 ticks; the view; **`drop: selected` (a second ultimate press)**; 240 ticks.

**Bound:**
- **WN1a:** exactly **1** `WINDOW open player=BaronVonYeetus ability=solar_divergence charges=3` in the row
  (`UltimateWindows.open`, READ; `GateSolarDivergenceNumbersTest.wn1_theWindowLines_charges3_andItEndsAtItsDuration`).
- **WN1b, THE 70 STRENGTH:** the probe before the cast reads **`STRENGTH current=90.000 max=100.000`**, the probe after it
  **`STRENGTH current=20.000 max=100.000`** (`wn1_strength90_then20`, on the plugin's own Strength constants and the
  file's waits; CONTROL, the cost deleted: 90.000). **Why 90 (Amendment 1, A8: no two quantities staged equal):** staged at
  his maximum, the first read would equal `max=` and could not tell the staging from a full pool that the set never
  touched. At 90 neither read equals the maximum, and the cost 70 is still affordable. **No regeneration lands in either
  read, EXECUTED:** `/rpg strength set` writes its tick (`ResourcePool.setCurrent`, READ) and the spend writes it again, so
  each read is 2 and 5 ticks after a write, inside the 100-tick idle; a regeneration would read above 90 in the control.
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
- **THE TWO EQUAL STAGINGS, AND WHY THEY DO NOT MEASURE THE FIXTURE (Amendment 1, A8).** The command's amount `0.2` equals
  r1's attack attribute `0.2`, and RD1c's `out=0.200` equals it too. **Neither prices the hit.** READ,
  `RpgListeners.onMobMeleeAttack`: the hit is priced from r1's SEEDED attack, `stats().attackValue(attacker)`, never from the
  event's amount (`event.getDamage()` is read for the dragon alone); the seed is 5 x 0.2 x 100/100 = 1.000 (executed). So
  the command's 0.2 is discarded, and the control's **1.000 is neither the command's amount nor the attribute**. And
  `out=0.200` equals the attribute by arithmetic, not by staging: out = 5 x a x (1 - 0.80) = a for ANY attribute a at score
  100 and a cut of 0.80 (`rd1_theReductionLine_andBothHurtLines`; the mutation of the attribute to 0.3 read `in=1.500
  out=0.300`), so no other attribute separates them; what separates the cut from the uncut is RD1a's 1.000 against RD1c's
  0.200.

### LF1 — HIS OWN LAUNCH AND FLOAT. REAL HANDS (the seat's per-gate exception), SURVIVAL. DROPPABLE

**Staging:** back to the stand; clear inventory, state and accessories; the pick; **his stand M = F + (21, 0, 0), the
middle of the pad** (Amendment 3, item 2; 13.5 blocks from the nearest rim, COORDINATE TABLE); the stone, held; heal;
Strength 100; 20 ticks; **`probe_blocks: "AIR 0 0 0 0 10 0"`** (THE OPEN SKY, read at M); **`gamerule fall_damage true`** (Amendment
1, R2: ON for LF1; C7 predicts it already on, and this makes it so whatever an earlier run left); **the first `tell`**:
*"Your turn comes in a few seconds. Stand still: do not walk. A bar will appear at the top of your screen. When the next message says GO, press
Space once and let go. Touch nothing else until you are back on the ground and the next message appears. If the landing
hurts you, stop and touch nothing more."*; **100 ticks**; the view one tick before; **`drop: selected` (the cast, DRIVEN,
Amendment 2, ruling 1)**; 5 ticks; **`clear_inventory` (the stone TAKEN)**; **the second `tell`**: *"GO: press Space once
now, and let go."*; **300 ticks** (longer than the 195 left of the window's 200, so it has ended before the next tell: no
fire can hold it open, EXECUTED, `lf1_theClock_theCastTheStoneTakenThenGo_andTheWaitOutlastsTheWindow`); **`tell`**:
*"Hands off now. The next part begins in about ten seconds."*; 220 ticks.
(`GateSolarDivergenceCommandTest.lf1_theCastDriven_theStoneTaken_thenGo_hisSpaceOnly`.)

**WHY TAKING THE STONE CLOSES NOTHING, AND FIRES NOTHING (READ, Amendment 2, ruling 1).** A fire is reached only through
the stone: `RpgListeners`' right-click handler calls `StoneCaster.onInput` only when `StoneItems.isStone` reads his main
hand, and the window's fire is decided in `StoneCaster.cast` (`WindowTakeover`). Nothing in the window, the bar, the launch
or the reduction reads his hand or inventory: `UltimateWindowService` (`open`, its per-tick clock, the bar's
`BossBarSink`), `LaunchService.onJump` (fed by `RpgListeners.onLaunchJump` with `PlayerJumpEvent` and his current input
alone), `LaunchControl.onJump` (its gate is the window open with a launch), `ReductionHold`, and the reduction block of
`BukkitCombatant.applyNow` (`reductions().live(victim)`) — a search of `paper/…/ultimate` and `core/…/ultimate` for
`stone|MainHand|getItem|inventory|held` finds only comments. A window ends only by its duration, its charges, and
`exit`/`exitAll`, called from `StoneCaster.forget` (quit), `StoneCaster.onDeath`, and `RpgPlugin.onDisable`; the
interrupts (a teleport, a world change, a glide, a mount) end a float or an attack. `clear_inventory`
(`SelfTestDrivers.clearInventory`) sets slots 0 to 35 empty by `PlayerInventory.setItem` and logs `STAGE clear_inventory
cleared=<n> kept=<…>`; none of the above listens to it.

**Bound, FOR EACH line logged after the first `TELL`** (`GateSolarDivergenceNumbersTest.lf1_theLaunchAndTheFloat`: the
lines as `LaunchControl` WRITES them, driven on the shipped launch block, 8 blocks, 30 ticks, sink 2, steer 2, and read by
their named fields):
- **LF1w:** exactly **1** `WINDOW open player=BaronVonYeetus ability=solar_divergence charges=3` after the `DRIVE drop`
  (`UltimateWindows.open`, READ; `wn1_theWindowLines_charges3_andItEndsAtItsDuration`). It protects LF1a: no window, no
  launch.
- **LF1a:** every `LAUNCH player=BaronVonYeetus …` reads **`strength=1.1848 apex_ticks=14 charges=3`** (no fire can come
  before it in this row, so `charges=` is 3 on every one; Amendment 1's A7 is withdrawn).
- **LF1b:** every `FLOAT begin player=BaronVonYeetus …` reads **`gravity=0.00386 air_drag=2.968 ticks=30`**. **Its `t=` is
  REPORTED, never bound:** 14 means the whole rise was seen; a lower figure is a ceiling or packet jitter, a finding for the
  seat, not a failed clause.
- **LF1c:** every `FLOAT end player=BaronVonYeetus …`: its `reason=` and `float_ticks=` are REPORTED.
- **LF1d:** **0** `HURT` lines in the row (the launch's own fall is absorbed by its safe landing). One appearing is a failed
  clause.
- **LF1e, A NAMED ABSENCE (Amendment 2, ruling 1):** **0** `ATTACK fire` lines in the row. It protects the SAFETY bound
  (reading 1 alone). One appearing is a failed clause.
- **REPORTED:** `WINDOW end` (its `reason=`), `COOLDOWN start`, the `STAGE clear_inventory` line.
- **PRE-RULED:** no `LAUNCH` line at all is UNREAD (his hands, or his client never sent the jump input), not failed. More
  than one launch is not a failure; every line it logs is held to the same clauses. **VOID** if the `BLOCKS AIR` line reads
  a count other than 11 (it protects LF1a's apex and LF1d).
- **What it reads if the stone is not taken:** a right click in the window fires, and LF1e reads 1 or more.

### AT1 — HIS OWN ATTACK. REAL HANDS (the same exception), SURVIVAL. DROPPABLE

**Staging:** back to the stand; clear inventory, state and accessories; the pick; the stone, held; heal; Strength 100; 20
ticks; **his stand S = F + (12, 0, 0)**; **a1, a2, a3** at S + (12, 0, -2), S + (12, 0, 0), S + (12, 0, 2), NoAI, attack
damage 0, movement speed 0, max health 1000 (seeded 5000), placed by G1; 40 ticks; `probe` and `probe_at` of each;
`probe_blocks: "AIR 0 0 0 0 10 0"`; **`gamerule fall_damage false`** (Amendment 1, R3); **`tell`**: *"Your turn now. Three
zombies stand 12 blocks in front of you. Press Q once: your Drop key is the Ability Stone's ultimate key. Then press Space
once: you are thrown up. While you are in the air, look at the zombies and right-click with the stone: a fireball flies,
and you are carried to wherever it lands. Aim only at the zombies: the platform has edges. You may do that up to three
times, pressing Space again from the ground each time. Then take your hands off until the next message."*; 1200 ticks;
`probe` of each (reach 64); **`tell`**: *"Hands off now. The last part begins in about ten seconds."*; 220 ticks;
**`return`** (to the pad's stand F: `SelfTestDrivers.returnToStart`, READ, `teleportAsync` to `run.stage()`, `DRIVE
return …`); **20 ticks** (standing on the floor with the rule still off); **`gamerule fall_damage true`** (Amendment 3,
item 1: ON only while he stands on the pad); each killed, from the pad, where the bodies are. (`GateSolarDivergenceCommandTest.fallDamage_onInLf1_offInAt1ForItsHands_onAgainAfter_andLast`.) **Reach:** from the apex over S, his eye is 15.380 blocks from a body's feet (`at1_theBodiesAreInsideTheFireballsReachFromTheApex`,
INFERRED eye height 1.62), inside the fireball's 20. **The bodies outlive three attacks that all crit on all three**
(2760 of 5000, `at1_theBodiesOutliveThreeCritAttacks`); Scorch's ticks are REPORTED.

**THE SUM FOR EVERY HIT** (gate-rows, *A DAMAGE PREDICTION NAMES EVERY TERM*; READ, `EffectApplier`'s Damage arm):
`sent = dealt(hitBase(scaledDamage(amount, triggerScore), enchant%, class), chargeScale, crit)`. amount 200 (the burst) or
260 (the blast); **triggerScore 100** (`CastExecutor.commit` reads the held item's score; the stone carries none and
`GearScore.orAbsent` gives 100; an empty hand the same); enchant% 0 (no weapon in hand); class 0 (accessories cleared, no
class weapon); chargeScale 1.0 (`Caster.of`); no level term (removed 2026-12-12). **Crit: his 0.20, rolled on each cast's
snapshot (`BukkitCombatant.snapshot`), so the crit's figure is the second allowed reading.**

**Bound, FOR EACH line logged after the first `TELL`** (`at1_theAttackLines`: the lines as `WindowAttacks` and
`UltimateWindows` WRITE them, driven through three attacks on the shipped ability and read by named fields;
`at1_theStampsSitBesideTheirLines`; `at1_theBurst200or400_theBlast260or520`):
- **AT1L, HIS LAUNCHES (Amendment 2, ruling 1):** every `LAUNCH player=BaronVonYeetus …` reads **`strength=1.1848
  apex_ticks=14`**, LF1a's figures; its `charges=` is REPORTED, because after a fire `LaunchControl` writes the charges
  left (EXECUTED, `at1_everyLaunch_strengthAndApexBound_chargesReported`: three launches, each followed by an attack, read
  3, 2, 1). `FLOAT` lines are REPORTED.
- **AT1a:** the `ATTACK fire player=BaronVonYeetus …` lines read **`range=20.0`**, and their `charges=` read **2, then 1,
  then 0**, in the log's order (the charges left after each fire).
- **AT1b:** every `ATTACK burst player=BaronVonYeetus cause=<c> at=…`: `cause` is one of **`mob`, `block`, `range`** (READ,
  `CastExecutor.fireBursting`); `at=` is REPORTED.
- **AT1c:** every `CRASH begin player=BaronVonYeetus …` reads **`speed=1.50`**; `from=`, `to=`, `dist=` and `bound=` are
  REPORTED.
- **AT1d:** every `CRASH carry_end` and `CRASH end` line: `reason=` and `blast=` are REPORTED. **Every `CRASH end …
  blast=true` is IMMEDIATELY PRECEDED by a `STRENGTH stamp player=BaronVonYeetus weapon=solar_divergence:blast …` line;
  every `ATTACK burst` line is IMMEDIATELY FOLLOWED by one with `weapon=solar_divergence:burst`** (READ, `WindowAttacks`:
  the blast, then `restamp("blast")`, then the `CRASH end` trace; the `ATTACK burst` trace, then `restamp("burst")`; the
  seat's R1: the order stands as the code writes it). Their `value=` and `tick=` are REPORTED. **EXECUTED,
  `at1_theStampsSitBesideTheirLines`:** the real `WindowAttacks` driven through three attacks with one recording list for
  its trace and its stamps, the stamp text by its real writer `MeleeStrength.stampLine`.
- **AT1d', HOW THE SEAT READS A CRASH'S LANDING** (Amendment 1, R3: with fall damage off, the landing's witness is the
  lines). Every `CRASH end … blast=true` line's `reason=` and `feet=` are REPORTED, and read so: **`reason=landed` with his
  feet on a surface** (a whole-number `y`, a block's top; on the pad 201.00, the floor block's top at Y 200, INFERRED from
  `SelfTestPadShape.FLOOR_Y`) **is the designed ending; `reason=absorbed` with his feet in mid-air is a FINDING** (the mark
  was spent in the air, and with fall damage on the fall after it would have been unprotected); a `CRASH end … blast=false`
  is REPORTED with its reason. **Which path reports the landing, READ (`SafeLandings`):** with fall damage off no FALL event
  is raised (SAFETY, the javap READ), so `consumeFall`, the FALL arm, never runs; the per-tick `step` is the only path. It
  steps core's `SafeLanding` on `isOnGround()` and the fall distance, and `Touchdown.of` names the ending: `LANDED` on the
  first ground contact after take-off, `ABSORBED` when a fall that had started returns to 0 in the air (water, a ladder, a
  cobweb), `NO_TAKE_OFF` when he never left the ground, `BACKSTOP` when its time runs out (no blast). The first three call
  the crash's `landed`, which blasts and writes `reason=<that ending, lower case>`.
- **AT1e, THE HITS:** every `PLAYERHIT caster=<his uuid> source=solar_divergence target=<a1, a2 or a3's uuid> zombie
  element=fire` reads **`sent=200.000 crit=false`** or **`sent=400.000 crit=true`**, `triggerScore=100`; every one with
  `source=solar_divergence_crash` reads **`sent=260.000 crit=false`** or **`sent=520.000 crit=true`**, `triggerScore=100`.
  **REPORTED:** the `DOTTICK <uuid> zombie status=scorch …` lines (Scorch follows by the fire element; `DotTick`, READ), and
  the `SOLAR_DIVERGENCE_CRASH` pulse lines (`PulseLine`).
- **AT1f:** if three `ATTACK fire` lines are logged: exactly **1** `WINDOW end player=BaronVonYeetus
  ability=solar_divergence charges=0 reason=charges_spent`. Otherwise the `WINDOW end` line's fields are REPORTED.
- **AT1g:** **0** `HURT` lines for him in the row. **What it witnesses now (Amendment 1, R3):** that his own burst and blast
  never strike him. The rule it reads is `solar_divergence.yml`'s header: *"Both strike hostile mobs only, never a player,
  by Solar Flare's own path"* (Amendment 2, ruling 3). The unit tests that hold it for a player inside each radius:
  `SolarDivergenceCastTest.theFireballBurstsTwentyBlocksOutFor200WithinFive_andReportsItsPointAndCauseOnItsTick` and
  `SolarDivergenceCastTest.theBlastStrikesWithinEightOfThePointItIsGiven`; for the caster himself inside each radius
  (Amendment 3), `SolarDivergenceCastTest.theCasterInsideHisOwnBurstIsUntouched_aHostileAtHisDistanceIsStruck` and
  `SolarDivergenceCastTest.theCasterAtHisOwnBlastsOriginIsUntouched_aHostileBesideItIsStruck`: he is skipped by his id in
  `CastExecutor.ringPass` (READ), not only by his side. **It no longer witnesses a landing:** with fall
  damage off, an unabsorbed landing writes no `HURT` either. The landing's witness is AT1d'.
- **PRE-RULED:** no `ATTACK fire` line at all is UNREAD, not failed. A fireball that hits no zombie is not a failure: its
  hit clauses are UNREAD. **VOID** as LF1, on its own `BLOCKS AIR` line; and VOID for AT1e if a body's first `PROBE … customHP=`
  is not its maximum (it protects that the bodies are the ones staged).

### ASK1 — THE ONE ASK, BEN'S OWN EYES, LAST

First `return`, 20 ticks, then `gamerule fall_damage true` (Amendment 3, item 1: ON only while he stands on the pad;
Amendment 1, R3: the scenario's own put-back; the snapshot's restore is the backstop
since Amendment 2, ruling 2, WHAT BEN TYPES), then `ask: "1 3600 words …"`, the seat's words: *"While Solar Divergence was active, did a red bar at the top of your screen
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
- **CC'S CALL (Amendment 1), LF1's `gamerule fall_damage true` before its tell:** the seat ruled LF1 ON; C7 predicts it on,
  and the step makes it so whatever an earlier run left.
- **CC'S CALL (Amendment 1), WN1's Strength 90** (A8 permitted a lower staging; the other rows stay at 100, the brief's
  "Strength full", and read no Strength).
- **CC'S CALL (Amendment 1), the preflight_void box** `-16 -28 52 28 -8 8` (COORDINATE TABLE).
- **CC'S CALL (Amendment 2), LF1's first tell says "a bar" and not "a red bar":** so that it does not put ASK1's answer
  in his mouth. Its waits: 100 ticks before the cast (the amendment's "about 100"), 5 after it before the stone is taken,
  300 after GO (longer than the 195 left of the window), 220 after the hands-off tell (the AT1 pattern, matching its
  "about ten seconds").
- **CC'S CALL (Amendment 2), the snapshot's `RESTORED` line is unchanged:** `fall_damage` is captured and restored but
  not named on it (the ruling: that one list and its test, nothing else). C7 and C14's `game_rules.dat` reads are its
  witness.
- **CC'S CALL (Amendment 3), LF1's stand M = F + (21, 0, 0)**: the interior's middle on x is 21.5 from F (X1 -2, X2 45),
  so block 21 is 23.5 from the west rim and 24.5 from the east; z 0 is the middle already.
- **CC'S CALL (Amendment 3), the caster in the new cast tests is a MOB-side body:** with a player-side caster the side
  table alone spares him, so dropping the id skip would leave the tests green; a mob-side caster is spared by his id alone.
- **CC'S CALL (Amendment 3), the drift model's "key held throughout" begins at the jump, from rest** (a standing launch);
  a walk already under way at the jump is a running start, stated NOT COVERED.
- **FOR THE SEAT, NOT CALLED HERE:** a mount during the float, Jump Boost, a sprint and a launch from water, which no test
  holds (UNREAD); a death during a wait stalls the run (GATE-sunder's run-loop finding, still unfixed; WHAT BEN TYPES); a
  run ended while he is in mid-fall in AT1 is not covered (SAFETY; C13).

## THE BOOT'S READINGS

*(Empty. The gate is NOT RUN.)*

**Booted 2026-12-18, INSIDE GATE-third-update's ONE boot (that gate's PART A superseded this one's; this document's frozen
scenario ran first, unchanged), on `e5835afe` (tree `b57156a4`), which holds this gate's `e997623c` under it. By the
seat's BOOT APPROVAL of 2026-12-18 and Ben's own typed "Ready to test update 3". Booted and read by the lead session, the
seat. The line above, "(Empty. The gate is NOT RUN.)", and the status line at the top are kept as they were written:
nothing above this note was edited. THE CHECKLIST AND PART A ARE IN `GATE-third-update.md`'s THE BOOT'S READINGS, appended
by the same commit; this document's own C7 and C13 (the fall-damage rule) are ticked there, as are its parse table's 36
commands (fed as a second bracket, `PARSECHECK-SOLAR`, all parsed before "R0 PASSED").**

**STATUS, APPENDED 2026-12-18: RUN. `SELFTEST RUN START solar-divergence rows=5 selftest=e5835afe` (16:45:09), `RUN
FINISHED` (16:47:49), no `ABORTED` line. Every bound clause that had a line to read is SAME. LF1's float clauses (LF1b,
LF1c) are UNREAD: his one jump came on the window's last tick. No row VOID, neither droppable row dropped. ASK1: "yes".**

### PART B — THE ROWS

**Every row's `CELL class=melee element=fire`** (the pick staged, as the rows' VOID rule asks). The jar's
`selftest/GATE-solar-divergence.yml`: 11082 bytes, SHA-256
`3831a1f0558ced1be48fe56b45fd2739e028ec78a0ca8b991c9bcb9a9c87696c`, EQUAL to the checked-out file.

- **WN1: AUTO PASS (selftest e5835afe).** WN1a `WINDOW open player=BaronVonYeetus ability=solar_divergence charges=3`,
  once. **WN1b `STRENGTH current=90.000 max=100.000 tick=10370`, then `STRENGTH current=20.000 max=100.000 tick=10376`:
  the 70.** WN1c `COOLDOWN start player=BaronVonYeetus key=solar_divergence base=7200 reduction=0 ticks=7200
  kind=ultimate tick=10371`, once. WN1d, between `DRIVE swing` and `DONE`: **0** `COOLDOWN start`, **0** `WINDOW open`,
  **0** refusal action bars (control: the row holds 25 action-bar lines). WN1e `WINDOW end … charges=3 reason=duration`,
  once (16:45:23, ten seconds after the open).
- **RD1: AUTO PASS. NOT VOID:** r1 `PROBE … customHP=1000.000/1000.000`, `AT tag=r1 … x=107.500 y=201.000 z=-3.500`.
  **RD1a, the control:** `HURT before=1.000 after=0.909 defense=10.000 dealer=<r1> dealerType=zombie`, once, and **0**
  `REDUCTION` before the `DRIVE drop`. RD1b `WINDOW open … charges=3`, once. **RD1c, THE CUT: `REDUCTION
  victim=BaronVonYeetus source=mob in=1.000 out=0.200`, then `HURT before=0.200 after=0.182 defense=10.000 dealer=<r1>
  dealerType=zombie`.** RD1d `WINDOW end … charges=3 reason=duration`. **Damage to him: 0.909 + 0.182 = 1.091** (planned
  1.200 before defence; the gate's whole planned damage). Reported: both `MOBHIT cause=ENTITY_ATTACK direct=zombie …
  raw=0.200 … applied=1.000 ratio=5.000 victimMax=350.0`; one `tp` reply read `102.511432` (he had stepped a little
  before the row placed him).
- **LF1 (HIS HANDS): NOT VOID, NOT DROPPED. EVERY CLAUSE WITH A LINE IS SAME; THE FLOAT IS UNREAD.** `BLOCKS AIR count=11
  box=0 0 0 0 10 0`. LF1w `WINDOW open … charges=3` (16:45:53), once. **LF1a: ONE `LAUNCH player=BaronVonYeetus
  strength=1.1848 apex_ticks=14 charges=3`, at 16:46:03: ten seconds after "GO", in the same second as `WINDOW end …
  charges=3 reason=duration`.** **LF1b, LF1c: UNREAD. 0 `FLOAT begin` and 0 `FLOAT end` lines in the row.** LF1d **0**
  `HURT`. LF1e **0** `ATTACK fire`.

  > **WHY THERE IS NO FLOAT, AND WHAT THE ROW STILL SHOWED (the seat, 2026-12-18).** READ, `LaunchControl`'s contract,
  > L5: *"the float comes off at the first of: float_ticks, a landing, the window's end (any reason …)"*. His jump landed
  > on the window's last moment, so the window ended inside the rise and the float never began: **the game did what its
  > rule says, and no clause failed** (LF1b and LF1c bind "every" FLOAT line, and there is none). **What the row DID
  > show, for the first time in a game:** a real launch with fall damage ON (`gamerule fall_damage true`, "already set to
  > true") and **no `HURT` line after it**: the bare safe landing, armed at the jump (L3), held although the window had
  > ended. **THE FLOAT'S FIGURES WERE THEN READ IN AT1, three times** (`FLOAT begin … t=14 gravity=0.00386
  > air_drag=2.968 ticks=30`, the figures LF1b binds). **STILL UNSEEN BY ANY BOOT:** a float that runs its whole 30 ticks
  > and ends by itself (every float in this boot ended `reason=crash`), and the fall after such a float with fall damage
  > on. **FOR BEN TO JUDGE, not a failure:** a jump in the window's last moment gets the launch and no float.

- **AT1 (HIS HANDS): NOT VOID, NOT DROPPED. EVERY BOUND CLAUSE SAME.** a1, a2, a3 `PROBE … customHP=5000.000/5000.000`,
  `AT` (128.500, 201.000, -5.500 / -3.500 / -1.500); `BLOCKS AIR count=11`. `gamerule fall_damage false` ("is now set to
  false", 16:46:24), and `true` again ("is now set to true", 16:47:36).
  **AT1L: three `LAUNCH … strength=1.1848 apex_ticks=14`, `charges=3`, `2`, `1`.** **AT1a: three `ATTACK fire …
  range=20.0`, `charges=2`, `1`, `0`.** **AT1b: three `ATTACK burst … cause=mob at=128.50 201.00 -3.50`** (each followed
  at once by `STRENGTH stamp … weapon=solar_divergence:burst value=30.000`). **AT1c: three `CRASH begin … speed=1.50`**
  (reported: `dist=12.28 bound=19`, `dist=9.07 bound=17`, `dist=8.69 bound=16`). **AT1d: three `CRASH carry_end …
  reason=point` (steps 9, 7, 6) and three `CRASH end … stage=falling reason=landed blast=true feet=… 201.00 …`**, each
  with its `STRENGTH stamp … solar_divergence:blast value=30.000` before it: by AT1d', every crash landed on the floor's
  own height.
  **AT1e, THE HITS, 18 `PLAYERHIT` lines, all `triggerScore=100`, six on each body:** the burst, `source=solar_divergence`:
  3 x `sent=200.000 crit=false`, 6 x `sent=400.000 crit=true`; the crash, `source=solar_divergence_crash`: 6 x
  `sent=260.000 crit=false`, 3 x `sent=520.000 crit=true`. **AT1f: `WINDOW end … charges=0 reason=charges_spent`, once.**
  **AT1g: 0 `HURT`.**
  Reported: `FLOAT begin … t=14 gravity=0.00386 air_drag=2.968 ticks=30` three times; `FLOAT end … reason=crash`,
  `float_ticks=9`, `4`, `5`; his second `ATTACK fire` is logged before that launch's `FLOAT begin` (he clicked inside the
  rise); 30 `DOTTICK` lines of Scorch (`sent=130.000`); each body ended `customHP=1660.000/5000.000` (5000 less 1000 of
  bursts, 1040 of crashes, 1300 of Scorch).
- **ASK1 — BEN'S OWN EYES.** `ASK 1 question="While Solar Divergence was active, did a red bar at the top of your screen
  show your charges and count the seconds down? Answer: yes, or no." answer="yes" ticks=177`. **His word, verbatim:
  "yes".** `CMD /gamerule fall_damage true`: "already set to true".
- **The run's end:** `SELFTEST RUN RESTORED … cell=mage/fire …` with his builds as it found them
  (`melee/fire:Q=ultimate_placeholder_melee`), `BUILDS restore write settled ok=true`. **The fall-damage rule after the
  server's stop, read from the world: `fall_damage=1`** (GATE-third-update's C14).
