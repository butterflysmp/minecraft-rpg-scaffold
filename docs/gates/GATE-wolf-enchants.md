# GATE — THE WOLF AND THE ENCHANTS, RE-RUN: EVERY STAGED BODY PLACED, EVERY TICK ANCHORED, ONE BITE, HIS OWN HANDS (2026-12-10)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The re-run
gate of the seat's brief of 2026-12-10 (PART D). It carries GATE-rideable-wolf-R's five rows (all voided on `ffd9cb72`, the
seat's rulings 2 to 4 there) and GATE-summon-enchants's five rows (NOT RUN: its boot was withdrawn), clause for clause,
under the seat's five corrections **G1 to G5** below. **Every prediction below was written before any boot.** No boot
without the seat's approval from origin and Ben's own "ready".

The scenario is `paper/src/main/resources/selftest/GATE-wolf-enchants.yml`. Two tests hold it:
- `GateWolfEnchantsCommandTest`: the queue, the lint, the prelude, G1's shape, G2's document, G5's list, SAFETY's shape,
  the press rule, no teleport in a saddle, and the parse table.
- `GateWolfEnchantsNumbersTest`: every BINDING number, EXECUTED on the SHIPPED content (the real summon, weapon and
  enchant loaders) and on the scenario's OWN waits, placing lines and staging, parsed from the file, never typed; G1's
  distances; G3's anchor and its guard.

**`GATE-rideable-wolf-R.md`, `GATE-summon-enchants.md` and their scenarios are untouched by this branch** (their status
lines were appended on their own branches, lines added only). **No frozen gate or old scenario is edited.**

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each row names its writers, here or in the gate
it carries (by section).

**GAME MODE: SURVIVAL, every row.**
- RW1R2, RW2R2, RW4R2, RW5R2 and SE1 to SE5 are AUTO: driven, a reading of the server, never of the client.
- RW7R2 is Ben's own hands, the seat's explicit per-gate exception, LAST.
- **ONE ASK**, the gate's last step, in RW7R2.
- **THREE HITS ARE AIMED AT HIM** (SE3, SE4, SE5; SAFETY: 7.550 at the worst, every term executed). **One row predicts a
  `HURT` line: SE3.**

**THE STACK, made one line by the brief's PART C** (each on the one above): `master` `8e1ee981`; #501 to #513; #514
`ride/m-gate-r` `6a6d55b3`; #515 `ench/a-empower-thick-skin`; #516 `ench/b-soul-bond`; #517 `ench/d-gate`; #518
`str/a-strength`; #519 `str/b-jump-attack`; #520 `str/c-probes`; #521 `str/d-gate`; this branch, **`rr/a-gate`**. Its rows
carry FULL PRs' rows (#510 to #512, #515, #516). This branch adds no main source: this document, its R0b script, its
scenario and index line, two tests, the shared tests' counts, and `docs/accounts/strength-reads.md`'s section `SG3A`.

## THE FIVE CORRECTIONS (the seat's, 2026-12-10; each the seat's correction of its own error, each held by a test)

- **G1. NO STAGED BODY RIDES ON HIS STAND.** He read 0.045 off his block's centre after every prelude (cause NOT READ).
  Every mob a row stages is summoned as before and then placed on its exact point, ONE TICK LATER, by
  `execute align xz positioned ~<dx+0.5> ~ ~<dz+0.5> run tp @e[tag=<its tag>,distance=..16,limit=1] ~ ~ ~ 90 0`,
  with (dx, dz) its place from F in the old gates' coordinate tables. Its place is bound from a `probe_at` AFTER the
  placing, never from `MOBSEED`'s `at=`. Held by `GateWolfEnchantsCommandTest.g1_everyStagedBodyIsPlacedOneTickAfterItsSummon_andProbedAfter`
  (every body has exactly one placing line, one tick after its summon, and a probe after it; a body with no placing line
  is red) and `GateWolfEnchantsNumbersTest.g1_everyPlacedBody_itsLevelDistanceFromW_andItsAtLine` (each body's level
  distance from W and its `AT` line, executed from the parsed line).
- **G2. THE FIRST PROBE BINDS ONLY WHAT A NUMBER NEEDS** (THE PRELUDE, below). Held by
  `GateWolfEnchantsCommandTest.g2_everyVoidClauseNamesTheBoundNumberItProtects_himAndYawOnlyReported`.
- **G3. EVERY TICK CLAUSE IS ANCHORED TO A LINE'S OWN `tick=`**, in a stretch with no kill between the anchor and the
  read (a kill settles for as long as a body is dying: `SETTLED dying=0 ticks=20 first=1` read in RW4R). No clause counts
  waits across a kill. Every count in the numbers test goes through `GateWolfEnchantsNumbersTest.anchored`, which refuses
  a span with a `kill` in it; `g3_aCountAcrossAKillIsRefused` watches it refuse the old RW4R count.
- **G4. RW1R2 READS ONE BITE.** Its window ends before B + 40 (`rw1r2_oneBite_threeBodies_theWindowEndsBeforeTheClock`).
- **G5. A PREDICTION THAT READ DIFFERENT IN A BOOT IS REWRITTEN ONLY FROM AN EXECUTED TEST OR A READ, named beside it.** A
  clause that read SAME keeps its text. Every restated clause is in *THE RESTATED CLAUSES*, old and new
  (`GateWolfEnchantsCommandTest.g5_everyRestatedClauseNamesItsSource`).

**THE PRELUDE**, GATE-rideable-wolf-R's word for word (`GateRideableWolfRCommandTest.PRELUDE`, asserted by
`lintClean_everyWhistleRowOpensWithThePrelude_andItsProbeIsTheFirst`); the SE whistle rows insert their enchants between
`rpg mana refill` and `return`, as GATE-summon-enchants placed them. SE2 casts the lantern and has none. The row's FIRST
probe of any kind is the prelude's `probe_ride`. Its line, `RIDEPROBE … vehicle=none …`, is read by three fields:
- BOUND: `body_at=<X+2>.500 201.000 <Z>.500`, where X and Z are his block's corner (`floor` of the `PAD stood at=` line's x and z). It read so five times of five on `ffd9cb72` (`body_at=106.500 201.000 -3.500`).
- REPORTED, never bound: `him=` (his stand; it read `.453` and `.455`, not `.500`, on `ffd9cb72`).
- REPORTED, never bound: `body_yaw=` (it read `-5.00` on `ffd9cb72`; nothing of ours holds an idle wolf's yaw, the seat's ruling 3).
- **A row is VOID (protects `body_at=`) only if the prelude's `body_at=` reads otherwise than the bound figure,**
- **or VOID (protects `X` and `Z`, the frame of every `AT` line) if floor of his x or z in that line's `him=` (otherwise REPORTED) is not the stand's block.**
- W = F + (2, 0, 0). Every body's place is then read from its own `AT` line, never from his stand.

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

By reference, unchanged: `GATE-rideable-wolf-R.md`, *UNREAD HERE* (the sweep drawn, the cast never blocked beyond RW5R2's
recast, the whistle's group, the off-hand click, the flight's other ends, W1's band and edges, W2's required key), and
`GATE-summon-enchants.md`, *UNREAD HERE* (S4's other sorts, S7's void tick, the pools, E2 and T2 on the golem, E3, the
tooltips). This gate adds none.

## THE CLOCK (READ)

The lines `GATE-rideable-wolf-R.md` *THE CLOCK* and `GATE-summon-enchants.md` *THE CLOCK* list, with their writers, are
unchanged in format on this branch (it adds no main source). Two more are read here:
- **`AT tag=<t> <uuid> x=<x> y=<y> z=<z>`** (`SelfTestBeam.atLine`, written by `SelfTestDrivers.probeAt` for `probe_at`):
  each living entity carrying the tag within 48 blocks of him (`SelfTestBeam.REACH`), nearest first, its location on the
  main thread at three decimals. **It carries no `tick=`; no tick clause is anchored to it.**
- **`SETTLED dying=<n> ticks=<k> first=<f>`** (`SelfTestRun.settle`, after any step beginning `kill `, polling up to
  `SETTLE_CAP_TICKS` 40): the ticks a kill adds that no `wait` names. G3's reason.

**THE SWEEP'S PREDICTION** is GATE-rideable-wolf-R's: k ticks after the bite that started the clock, `item = clock = 40 −
k` (INFERRED; the binding clause is `item = clock`). **Every k in this gate is counted from a line's own `tick=` with no
kill between** (G3).

**HIS HURT LINE** (`SelfTestRun`'s `HURT before= after= …`) is predicted in SE3 only.

## WHAT BEN TYPES

**Nothing, until "R0 PASSED".** Then he logs in, stands anywhere, and types ONE command:
**`/rpg selftest wolf-enchants`**. Its setup takes him to the pad.

He watches RW1R2 to SE5. **At RW4R2 and again at SE4 a gold line tells him to keep his hands off his mouse and keys** (in
a saddle his client sends his yaw every tick, and the driven ride steers by it): "The next two rows ride your wolf for
you: keep your hands off your mouse and keys until I ask you to ride it yourself." (Each covers its two driven rows:
RW4R2 and RW5R2; SE4 and SE5.)

**At RW7R2 a gold line asks for his hands** (SEAT PLACEHOLDER wording, carried): "Ride it yourself. Right-click your wolf
with an empty hand. Ride with W A S D. Switch to the Bone Whistle, left-click, and watch the whistle in your hotbar.
Press Space. Then press Shift to get off before the time ends." He has **1200 ticks (60 seconds)**.

At the very end he answers **ONE question** in chat, yes or no: **"After a bite, did the Bone Whistle in your hotbar show
the cooldown sweep?"** (1200 ticks to answer). Then `/stop`, and nothing else.

What the rows change, and what the run puts back: his class mage, RPG level 2, max summons reset; the whistle or the
lantern at score 100, with the SE row's enchants; armour slots emptied; night, clear weather, difficulty normal; the run's
restore puts each back. No row builds a block. **Three rows aim a hit at him** (SAFETY); in SE4 and SE5 the wolf takes it.

**What appears on the pad:** his wolf, his blaze (SE2), NoAI zombies, one NoAI cow, and two NoAI wither skeletons at the
Knell's scale. Not one can move or attack him; the three `damage` lines that name him are the only hits he can take.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate from origin (the seat diffs it before any boot: it carries FULL stacks' rows); Ben's
   own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #501 to #521 and `rr/a-gate`, each EQUAL to what the seat
   diffed; CI green on each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing; `git
   rev-parse HEAD` equals `rr/a-gate`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
   named for the boot's date and `-pre-wolf-enchants`, with file and copy counts. Also:
   - his profile file's bytes and SHA-256, **recorded, not predicted to read the same after** (the seat's ruling 4 on
     `GATE-strength.md`: `lastSeenEpochMillis` is written every session, and health and mana are saved live at the stop);
   - his `.dat`'s `playerGameType` (**0**, SURVIVAL), read by the server jar's own `NbtIo` from a scratchpad copy (run
     from the scratchpad, never from `run/`);
   - `run\logs\latest.log` copied to the scratchpad, its `[Rpg] Build:` line quoted (R0e's reference: the boot of
     `dbc4276a`). **If it is not that boot's, say which build it was.**
5. The world's saved difficulty, time and weather, before and after (the setup sets each; the restore puts it back).
6. Config `dev-pack-on-join: true`; no `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
   mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
9. R0 read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is read**;
   his first `joined the game` time beside it.
10. **Ben types `/rpg selftest wolf-enchants`, once.** He answers RW7R2's one question in chat. Then `/stop`.
11. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile file and the world read again against the backup; every field that
    moved is named.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; no line naming `26.1.2`.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; no line names `2.13.0`.
- **R0c:** `[Rpg] Build: <sha>`, `rr/a-gate`'s head, shortened, and the tree it was built from named in the report. Not
  `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs/gates/GATE-wolf-enchants-r0b.ps1` (a FORWARD-slash path) on the
  DEPLOYED jar. **PREDICTED: 14 `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`, 0 `PRESENT`; then 4 `PRESENT`; 21 lines.** The
  absent needle's control is the third block's first line: `ConeShell` in `CastExecutor.class`. The script was run on
  this branch's local build (the PR body quotes its output).
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and
  `Catalogue:` line, timestamps stripped and sorted, `diff`ed against the log of carried state 4 (the boot of
  `dbc4276a`). **PREDICTED: NO LINE MOVES**, and so the `Loaded …` line reads, field for field, as that boot read it:
  `[Rpg] Loaded 13 abilities, 67 visuals, 5 statuses, 7 elements, 43 enchants, 4 pools, 8 fragments, 7 aspects, 32
  weapons, 1 shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`
  (`GATE-strength.md`, its R0e reading). **What moves: no field.** `git diff --name-status dbc4276a HEAD --
  paper/src/main/resources/content` prints nothing (executed on this branch): the rebase of PART C moved three gate
  files only, and this branch adds no content. **If the reference log is not that boot's, say which build it was.**
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 825 scenarios across 94 gates […,
  summon-enchants, strength, wolf-enchants]`: 815 across 93 before it (R0f on `dbc4276a`), plus this gate's 10 rows
  (`SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`, executed: 919 keys less 94 setups).
- **R0g:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO.
- **R0h, NAMED ABSENCES, read before his join:** **0** `[Rpg]` lines at WARN or above; **0** stack traces naming our
  package; **0** each of `Refusing`, `Skipping`. This branch adds no content and no main source, so no WARN it could cause.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** each of `RIDE `, `SUMMON `, `BITESWEEP `, `HURT `, `AT tag=` lines.
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT ONLY**: every command of the table below fed to the
  console as written there, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (82
  console lines between the brackets). **PREDICTED, by COUNT:** 2 `[Server]` lines (`PARSECHECK BEGIN`,
  `PARSECHECK END`); **exactly 1 parse reply** in the log after `Done`, the control's (`Expected double`); the 17 `rpg`
  rows reply as refusals of the console, **0** of them a parse error. **New to any boot:** the 14 placing lines of G1
  (`execute align xz positioned ~<dx> ~ ~<dz> run tp @e[tag=<t>,distance=..16,limit=1] ~ ~ ~ 90 0`: the prelude's
  parsed form with a tag selector, offsets such as `~3.7`, `~-0.7` and `~-2.5`, and a yaw of 90). Under the guard
  nothing executes: from the console `@s` is no entity.
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (81), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-wolf-enchants.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 81 (64 vanilla, 17 `rpg`;
`GateWolfEnchantsCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 81).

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
| 8 | `execute align xz positioned ~3.7 ~ ~-0.7 run tp @e[tag=t1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~3.7 ~ ~-0.7 run tp @e[tag=t1,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 9 | `execute align xz positioned ~4 ~ ~0.5 run tp @e[tag=a1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4 ~ ~0.5 run tp @e[tag=a1,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 10 | `execute align xz positioned ~4 ~ ~0.5 run tp @e[tag=s1a,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4 ~ ~0.5 run tp @e[tag=s1a,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 11 | `execute align xz positioned ~4 ~ ~1.5 run tp @e[tag=a2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4 ~ ~1.5 run tp @e[tag=a2,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 12 | `execute align xz positioned ~5 ~ ~0 run tp @e[tag=w1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~5 ~ ~0 run tp @e[tag=w1,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 13 | `execute align xz positioned ~5 ~ ~0.5 run tp @e[tag=c4,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~5 ~ ~0.5 run tp @e[tag=c4,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 14 | `execute align xz positioned ~6.5 ~ ~-2.5 run tp @e[tag=p3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~-2.5 run tp @e[tag=p3,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 15 | `execute align xz positioned ~6.5 ~ ~-2.5 run tp @e[tag=p5,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~-2.5 run tp @e[tag=p5,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 16 | `execute align xz positioned ~6.5 ~ ~3.5 run tp @e[tag=q3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~3.5 run tp @e[tag=q3,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 17 | `execute align xz positioned ~6.5 ~ ~3.5 run tp @e[tag=q4,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~3.5 run tp @e[tag=q4,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 18 | `execute align xz positioned ~6.5 ~ ~3.5 run tp @e[tag=q5,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~3.5 run tp @e[tag=q5,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 19 | `execute align xz positioned ~8.5 ~ ~-2.5 run tp @e[tag=r7z,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~8.5 ~ ~-2.5 run tp @e[tag=r7z,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 20 | `execute align xz positioned ~8.5 ~ ~3.5 run tp @e[tag=r7t,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~8.5 ~ ~3.5 run tp @e[tag=r7t,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 21 | `execute align xz positioned ~9.5 ~ ~0.5 run tp @e[tag=b1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~9.5 ~ ~0.5 run tp @e[tag=b1,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 22 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 23 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 24 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 25 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 26 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 27 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 28 | `kill @e[tag=a1,distance=..48]` | `execute if entity @s run kill @e[tag=a1,distance=..48]` |
| 29 | `kill @e[tag=a2,distance=..48]` | `execute if entity @s run kill @e[tag=a2,distance=..48]` |
| 30 | `kill @e[tag=b1,distance=..48]` | `execute if entity @s run kill @e[tag=b1,distance=..48]` |
| 31 | `kill @e[tag=c4,distance=..48]` | `execute if entity @s run kill @e[tag=c4,distance=..48]` |
| 32 | `kill @e[tag=p3,distance=..48]` | `execute if entity @s run kill @e[tag=p3,distance=..48]` |
| 33 | `kill @e[tag=p5,distance=..48]` | `execute if entity @s run kill @e[tag=p5,distance=..48]` |
| 34 | `kill @e[tag=q3,distance=..48]` | `execute if entity @s run kill @e[tag=q3,distance=..48]` |
| 35 | `kill @e[tag=q4,distance=..48]` | `execute if entity @s run kill @e[tag=q4,distance=..48]` |
| 36 | `kill @e[tag=q5,distance=..48]` | `execute if entity @s run kill @e[tag=q5,distance=..48]` |
| 37 | `kill @e[tag=r7t,distance=..48]` | `execute if entity @s run kill @e[tag=r7t,distance=..48]` |
| 38 | `kill @e[tag=r7z,distance=..48]` | `execute if entity @s run kill @e[tag=r7z,distance=..48]` |
| 39 | `kill @e[tag=s1a,distance=..48]` | `execute if entity @s run kill @e[tag=s1a,distance=..48]` |
| 40 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 41 | `kill @e[tag=t1,distance=..48]` | `execute if entity @s run kill @e[tag=t1,distance=..48]` |
| 42 | `kill @e[tag=w1,distance=..48]` | `execute if entity @s run kill @e[tag=w1,distance=..48]` |
| 43 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 44 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 45 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 46 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 47 | `rotate @s -90 0` | `execute if entity @s run rotate @s -90 0` |
| 48 | `rpg enchant active 0 0` | `rpg enchant active 0 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 49 | `rpg enchant active 1 0` | `rpg enchant active 1 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 50 | `rpg enchant candidate 0 empower` | `rpg enchant candidate 0 empower`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 51 | `rpg enchant candidate 0 soul_bond` | `rpg enchant candidate 0 soul_bond`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 52 | `rpg enchant candidate 1 thick_skin` | `rpg enchant candidate 1 thick_skin`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 53 | `rpg enchant clear` | `rpg enchant clear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 54 | `rpg enchant level 0 0 1` | `rpg enchant level 0 0 1`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 55 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 56 | `rpg enchant level 1 0 3` | `rpg enchant level 1 0 3`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 57 | `rpg enchant show` | `rpg enchant show`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 58 | `rpg gearscore set 100` | `rpg gearscore set 100`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 59 | `rpg give blaze_lantern` | `rpg give blaze_lantern`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 60 | `rpg give bone_whistle` | `rpg give bone_whistle`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 61 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 62 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 63 | `rpg maxsummons reset` | `rpg maxsummons reset`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 64 | `rpg playerxp set @s 2 levels` | `rpg playerxp set @s 2 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 65 | `summon cow ~4.5 ~ ~-0.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["w1","selftest"]}` | `execute if entity @s run summon cow ~4.5 ~ ~-0.5 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["w1","selftest"]}` |
| 66 | `summon wither_skeleton ~3.2 ~ ~-1.2 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["t1","selftest"],attributes:[{id:"minecraft:scale",base:1.6},{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon wither_skeleton ~3.2 ~ ~-1.2 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["t1","selftest"],attributes:[{id:"minecraft:scale",base:1.6},{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 67 | `summon wither_skeleton ~8 ~ ~3 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["r7t","selftest"],attributes:[{id:"minecraft:scale",base:1.6},{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon wither_skeleton ~8 ~ ~3 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["r7t","selftest"],attributes:[{id:"minecraft:scale",base:1.6},{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 68 | `summon zombie ~3.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 69 | `summon zombie ~3.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["s1a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["s1a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 70 | `summon zombie ~3.5 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~3.5 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["a2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 71 | `summon zombie ~4.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~4.5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 72 | `summon zombie ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p3","selftest"],attributes:[{id:"minecraft:attack_damage",base:2.0}]}` | `execute if entity @s run summon zombie ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p3","selftest"],attributes:[{id:"minecraft:attack_damage",base:2.0}]}` |
| 73 | `summon zombie ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p5","selftest"],attributes:[{id:"minecraft:attack_damage",base:35.4}]}` | `execute if entity @s run summon zombie ~6 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p5","selftest"],attributes:[{id:"minecraft:attack_damage",base:35.4}]}` |
| 74 | `summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q3","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.002}]}` | `execute if entity @s run summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q3","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.002}]}` |
| 75 | `summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q4","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.1}]}` | `execute if entity @s run summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q4","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.1}]}` |
| 76 | `summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q5","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.2}]}` | `execute if entity @s run summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["q5","selftest"],attributes:[{id:"minecraft:attack_damage",base:0.2}]}` |
| 77 | `summon zombie ~8 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r7z","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~8 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r7z","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 78 | `summon zombie ~9 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~9 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 79 | `time set 18000` | `execute if entity @s run time set 18000` |
| 80 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 81 | `weather clear` | `execute if entity @s run weather clear` |

<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

**Frame:** F is his feet at each row's stand, the pad's `/rpg selftest` stand, at y 201 (`FLOOR_Y` 200 + 1); X and Z are
his block's corner. x is east and z is south. **W = F + (2, 0, 0)**, the prelude's wolf, read as `body_at=<X+2>.500 201.000
<Z>.500`. A placing line's `~dx ~ ~dz` is from his block's corner, so a body stands at (X + dx, Z + dz), whatever his
offset inside the block. The preflighted box is `-2 -12 24 12`: x −2..24, z −12..12 from F. The pad's interior is x
−2..45, z −13..13. Distances are LEVEL, feet to feet, from W. Every figure: `GateWolfEnchantsNumbersTest`
(`g1_everyPlacedBody_itsLevelDistanceFromW_andItsAtLine` unless named).

| what | where, from F | from W | its `AT` line, BOUND | in the preflight box and the pad |
|---|---|---|---|---|
| his stand, every row | (0, 0), his `him=` REPORTED | — | — | yes |
| W, every whistle row | (2, 0) | — | — (`body_at=<X+2>.500 201.000 <Z>.500`) | yes |
| a1, RW1R2 | (3.5, 0) | 1.500 | `x=<X+4>.000 y=201.000 z=<Z+0>.500` | yes |
| t1, RW1R2, a NoAI wither skeleton at scale 1.6 | (3.2, −1.2) | 1.697, 45 degrees north of the facing | `x=<X+3>.700 y=201.000 z=<Z-1>.300` | yes |
| a2, RW1R2 | (3.5, 1) | 1.803 | `x=<X+4>.000 y=201.000 z=<Z+1>.500` | yes |
| w1, RW1R2, A1's NoAI cow | (4.5, −0.5) | 2.550 | `x=<X+5>.000 y=201.000 z=<Z+0>.000` | yes |
| b1, RW2R2 | (9, 0) | 7.000 | `x=<X+9>.500 y=201.000 z=<Z+0>.500` | yes |
| c4, RW4R2 | (4.5, 0) | 2.500 | `x=<X+5>.000 y=201.000 z=<Z+0>.500` | yes |
| s1a, SE1 | (3.5, 0) | 1.500 | `x=<X+4>.000 y=201.000 z=<Z+0>.500` | yes |
| p3 (SE3), p5 (SE5) | (6, −3) | 5.000 | `x=<X+6>.500 y=201.000 z=<Z-3>.500` | yes |
| q3, q4, q5 (SE3, SE4, SE5) | (6, 3) | 5.000 | `x=<X+6>.500 y=201.000 z=<Z+3>.500` | yes |
| r7z, RW7R2, a NoAI zombie | (8, −3) | 6.708 | `x=<X+8>.500 y=201.000 z=<Z-3>.500` | yes |
| r7t, RW7R2, a NoAI wither skeleton at scale 1.6 | (8, 3) | 6.708 | `x=<X+8>.500 y=201.000 z=<Z+3>.500` | yes |
| the bites (ACTS, from the wolf; reach 3.0, arc 120 on the level) | x ≤ 5.0 from W, or ≤ 3.0 beyond the wolf after a leap | — | — | yes |
| RW2R2's leap end at its farthest (W + 15 × 0.3929) | x ≤ 7.89 | — | — | yes (`rw2r2_…`) |
| RW4R2's saddle leap at its farthest (W + 15 × 0.5 + 0.48) | x ≤ 9.98 | — | — | yes (`rw4r2_…`, `< 24`) |
| the `damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest]` selector | a radius of 8 about F that only SELECTS; the one body it acts on is his wolf | — | — | yes |
| **RW7R2, his own ride** | wherever he steers it, inside the pad's interior | — | — | **bounded by the PAD'S BARRIER RIM**, as the first gate ruled (step 1.000 + apex 1.709 < 4, `rw7r2_…`) |

The y of every `AT` line is the pad's floor, 201.000: the placing tp keeps the `~` y of his feet, and he stands on the
floor at each placing (no row places a body while he is seated).

## SAFETY — THE SUM THAT PRICES DAMAGE TO BEN: 7.550 AT THE WORST, EVERY TERM EXECUTED

**Three steps aim a hit at him**, each a scripted melee of a NoAI zombie (`damage @s 0.2 minecraft:mob_attack by
@e[tag=<q>,limit=1]`), priced from the zombie's SEEDED attack (READ, `GATE-summon-enchants.md` *SAFETY*). **S-1, executed
on this file** (`GateWolfEnchantsNumbersTest.safety_theWorstSumIs7Point550_everyFallIs0`, parsing each `attack_damage`
and each `damage @s` from GATE-wolf-enchants.yml):

| term | attack | at score 100 (the pad's, READ) | **at the WORST: score 500 (S-3), the bond failing, defence 0** |
|---|---|---|---|
| SE3, q3 (on foot: his by S7) | 0.002 | 0.010 | **0.050** |
| SE4, q4 (seated: the wolf's by S4) | 0.1 | 0.500 | **2.500** |
| SE5, q5 (seated: the wolf's by S4) | 0.2 | 1.000 | **5.000** |
| his falls: RW4R2's ridden leap (apex 1.709), off a wolf on the floor (1.310), off at the apex (3.019) | — | 0 | **0** (control: a four-block fall deals 1) |
| **THE SUM** | | 1.510 | **7.550 ≤ 20.000** |

- **The two hits on the WOLF** (p3, p5) name it by `type=minecraft:wolf` and cannot reach him: not terms.
- **Every mob is NoAI and tagged:** ten zombies (a1, a2, b1, c4, s1a, p3, q3, q4, p5, q5), one cow (w1), two wither
  skeletons at scale 1.6 (t1, r7t) and one more zombie (r7z): 14 bodies. None moves or attacks; a NoAI wither skeleton's
  wither never reaches him. His wolf and his blaze never harm him (`MobHostility.harms(SUMMON, PLAYER, …)` false,
  executed). Spawning is off; the four vanilla hostile types are killed in the setup.
- **No staged death of his:** the worst sum is 7.550 of his 100. The one staged death is the WOLF's, in SE5.
- `GateWolfEnchantsCommandTest.safety_threeHitsAtHim_everyMobNoAI_oneAskAtTheEnd` holds the shape. **A `HURT` line other
  than SE3's is a finding.**

### RW1R2 — ON ITS OWN, ONE BITE, THREE BODIES (W1; A1; G4). AUTO, SURVIVAL

**Staging:** the prelude; a1, a2, the cow w1 and t1 (NoAI, scale 1.6, max health 200) summoned as RW1R summoned them,
then each placed one tick later (G1) and read by `probe_at`; `probe_body t1`; his order on a1: `aim: a1`, then `reload`
(the whistle's left click, `direct()`). The row's first kill is 30 ticks after the order.
- **VOID (protects `body_at=`) by THE PRELUDE's two clauses; no other clause of this row makes it void.**

**Lines, from the order (R) to the read at R + 30** (`SummonBites.bite`, `SummonTrace`):
- `AT tag=a1 … x=<X+4>.000 y=201.000 z=<Z+0>.500`, `AT tag=t1 … x=<X+3>.700 y=201.000 z=<Z-1>.300`, `AT tag=a2 …
  x=<X+4>.000 y=201.000 z=<Z+1>.500`, `AT tag=w1 … x=<X+5>.000 y=201.000 z=<Z+0>.000`.
- `BODY tag=t1 <id> type=wither_skeleton … scale=1.600 height=3.840 …` (`probe_body`, before the order).
- `SUMMON target … why=directed … reason=acquired:directed tick=`.
- **`SUMMON bite <identity> ridden=false yaw=-90.00 hits=3 tick=<B>`**, B ≥ R + 1 (a1 is in the goal's reach at once).
- At tick B, three `SUMMON hit … authored=23.000 score=100 sent=23.000 crit=none class=0 level=0 element=kinetic` lines,
  **nearest first by LEVEL distance: `victim=<a1>` (1.500), `victim=<t1>` (1.697), `victim=<a2>` (1.803)**.
- **NAMED ABSENCE (A1): no `SUMMON hit` line whose `victim=` is w1** in the window.
- **G4: exactly ONE `SUMMON bite` line in the window.** The window ends at R + 30 (the first kill), before B + 40: the bite's
  clock is 40 and B ≥ R. A later bite, after the window, is REPORTED.
- **Executed:** `GateWolfEnchantsNumbersTest.rw1r2_oneBite_threeBodies_theWindowEndsBeforeTheClock` (zombie sight 0.01,
  1.74, 1.95; t1 at the Knell's eye 3.360; the window 30 < 40).
- **What it reads if W1 is deleted:** `hits=2`, and no `SUMMON hit` on t1 (GATE-rideable-wolf-R, executed there). Without
  A1: a hit on w1. **Without G1:** a1's `AT` line off `<X+4>.000` by his stand's offset (`MOBSEED … at=107.95` on `ffd9cb72`).

### RW2R2 — ON ITS OWN, A LEAP TO CLOSE IN, b1 EXACTLY 7.000 AWAY (F1). AUTO, SURVIVAL

**Staging:** the prelude; b1, NoAI, summoned as RW2R summoned it, placed one tick later at (9, 0) and read by `probe_at`:
**7.000 from W**. His order on b1.
- **VOID (protects `body_at=`) by THE PRELUDE's two clauses only.**

**Lines:**
- `AT tag=b1 … x=<X+9>.500 y=201.000 z=<Z+0>.500`.
- `SUMMON target … reason=acquired:directed`.
- `SUMMON leap <identity at W> ridden=false yaw=-90.00 travel=5.500 ticks=14 speed=0.3929 tick=<L>`.
- `SUMMON leap-end <identity> travelled=<t> reason=landed tick=<E>`, **t ∈ [5.107, 5.893]** (14 ∓ 1 ticks × 0.3929; a
  tick either way, CC'S CALL as in the first gate).
- Then a `SUMMON bite … ridden=false … hits=1` and its hit of 23 on b1.
- **Executed:** `rw2r2_theLeapAtExactly7_travel5Point5_14Ticks`. **On `ffd9cb72` this clause read `travel=5.455
  speed=0.3897` with b1 placed by his stand; the prediction is kept as written (the brief's), its staging now G1's.**
- **Deleted:** with no autonomous leap, no `SUMMON leap` line. **Without G1:** the travel off 5.500 by his stand's offset.

### RW4R2 — DRIVEN, THE SADDLE'S BITE AND ITS SWEEP, ITS REFUSAL, THE LEAP, SHIFT (F1, S1, S3; G3). AUTO, SURVIVAL

**Staging:** the prelude; c4, NoAI, placed one tick after its summon at (4.5, 0) and read by `probe_at`; his hand
emptied, the hands-off TELL, `tp @s ~ ~ ~ -90 0`, one tick, `mount`; the whistle in his hand in the saddle. Then, with
`rotate @s -90 0` one tick before each press: a click (C); a second 21 ticks later; c4 killed; Space (J) and its release
two ticks later; RIDEPROBE 32 after J; a third click (T3) 33 after J; Shift 3 after T3.
- **VOID (protects `body_at=`) by THE PRELUDE's two clauses only.**

**Lines, by named fields.** **Before c4's kill, k = ticks after C's own `SUMMON bite … tick=`; after it, every tick is
counted from J, the `DRIVE ride_input … jump=true tick=` line, or from T3, the third click's `SUMMON bite … tick=`. No
count crosses the kill** (G3; `GateWolfEnchantsNumbersTest.rw4r2_everyTickClauseAnchoredOnItsSideOfTheKill`).
- `AT tag=c4 … x=<X+5>.000 y=201.000 z=<Z+0>.500`.
- **The mount:** `DRIVE mount … cancelled=true vehicle=<wolf>`; `RIDE mount … result=mounted`; `RIDEPROBE … vehicle=<wolf>
  … step=1.000`.
- **C:** `SUMMON bite <identity> ridden=true yaw=-90.00 hits=1 tick=<C>`, then `SUMMON hit … victim=<c4> … sent=23.000 …
  element=kinetic`. No `SUMMON target … why=directed`.
- **k = 2:** `BITESWEEP … item=38 clock=38 cadence=40 body=<wolf> vehicle=<wolf>`.
- **k = 21:** `SUMMON bite-refused <identity> remaining=19 tick=<C+21>`.
- **k = 23:** `BITESWEEP … item=17 clock=17 …`: **unchanged by the refusal** (item = clock; a refused click shows
  nothing new, S1).
- **Space, at J:** `DRIVE ride_input … jump=true tick=<J>`; `RIDE input … jump=true tick=<J>`; `SUMMON leap <identity>
  ridden=true yaw=-90.00 travel=7.000 ticks=14 speed=0.5000 tick=<J>`; `SUMMON leap-end … travelled=<t> reason=landed`,
  **t ∈ [6.500, 7.500]** (F1). `J − C` is REPORTED.
- **Still aboard:** the `RIDEPROBE` at J + 32 shows `vehicle=<wolf>`.
- **T3 = J + 33:** `SUMMON bite … ridden=true … hits=0 tick=<T3>` (c4 is gone), a bite and not a `bite-refused` (CC'S
  CALL, below: the clock of C has run out, a bound and not a count).
- **T3 + 3:** `BITESWEEP … item=37 clock=37 …`.
- **Shift, T3 + 3:** `DRIVE sneak on=true read=true tick=<T3+3>`; `RIDE dismount rider=<him> body=<wolf> reason=sneak tick=<T3+3>`.
- **T3 + 7:** `RIDEPROBE … vehicle=none`; **`BITESWEEP … item=0 clock=33 … vehicle=none`**: S3 cleared the sweep at the
  dismount while the bite's clock still runs.
- **NO `HURT` line.**
- **Deleted:** without S1 every BITESWEEP reads `item=0`; without S3's clear the last reads `item=33`; without F1 the
  leap-end reads `travelled=0.000` on the launch tick. **Without G3:** the post-kill clauses miss by the settle (20 on
  `ffd9cb72`).

### RW5R2 — DRIVEN, THE RECAST UNDER A SWEEP (S4). AUTO, SURVIVAL

**Staging:** RW5R's, unchanged (it stages no mob, and no `kill` lies inside it before its last probe): the prelude;
mounted as in RW4R2, with the whistle in his hand. **The whistle's own cooldown (400) is waited out IN the saddle** (its
two `use` steps are 400 ticks apart, executed). Then a click (R, nothing ahead), and the right-click recast at R + 15,
inside the bite's clock (25 left). R is the click's own `SUMMON bite … tick=`.
- **VOID (protects `body_at=`) by THE PRELUDE's two clauses only.**

**Lines:**
- `SUMMON bite … ridden=true yaw=-90.00 hits=0 tick=<R>`.
- `BITESWEEP … item=36 clock=36 …` at R + 4, and `item=26 clock=26` at R + 14: the sweep is running at the recast.
- **At R + 15, in no bound order among them:** `RIDE dismount … reason=replace`; `SUMMON removed <where> cause=replace`;
  `SUMMON spawn <identity at=<x> 201.00 <z>> summon=bone_whistle_wolf score=100 health=160.000 damage=23.000`: **the sweep
  did not block "Call the Wolf"**, and the new body is on the pad's floor.
- **At R + 20:** `RIDEPROBE … vehicle=none`; one summon of his (`probe_summon 8`); `BITESWEEP … item=0 clock=0
  body=<the NEW wolf> vehicle=none`.
- **Executed:** `rw5r2_theRecastUnderASweep_400Apart_withinTheClock`.
- **Deleted:** if the sweep blocked the cast, no `SUMMON spawn` line, and the last BITESWEEP names the OLD body.

### SE1 — EMPOWER III AND THICK SKIN III ON THE WHISTLE: THE SPAWN, THEN A BITE (E2, T2). AUTO, SURVIVAL

**Staging:** the prelude with Empower III in slot 0 and Thick Skin III in slot 1 (`rpg enchant show` prints both); s1a,
NoAI, placed one tick after its summon at (3.5, 0) and read by `probe_at`; his order on s1a: `aim: s1a`, then `reload`.
- **VOID (protects `body_at=`) by THE PRELUDE's two clauses only.**

**The sum:** a summon's hit carries no class, level, charge or crit (the line's `class=0 level=0 crit=none`); `sent =
damage = 23 × 100/100 × (1 + 15/100)` = **26.450** (Empower III, the only damage enchant active), executed. Its health:
`160 × (1 + 60/100)` = **256.000**, executed.

**Lines** (`GateWolfEnchantsNumbersTest.se1_se2_theSpawnLines`):
- At the cast: **`SUMMON spawn … weapon=bone_whistle … summon=bone_whistle_wolf score=100 health=256.000 damage=26.450`**.
- The prelude's probes, then **`SUMMONPROBE weapon=bone_whistle … alive=true health=256.000/256.000 …`**.
- `AT tag=s1a … x=<X+4>.000 y=201.000 z=<Z+0>.500`.
- From the order to the read 60 ticks later: a `SUMMON bite … hits=1`, and its **`SUMMON hit … victim=<s1a> authored=23.000
  score=100 sent=26.450 crit=none class=0 level=0 element=kinetic`**. A second bite in the window (40 ticks apart) is
  REPORTED, each with the same `sent=`.
- **Deleted:** without E2, `damage=23.000` and `sent=23.000`; without T2, `health=160.000` (the control in the same test).

### SE2 — EMPOWER III ON THE BLAZE LANTERN (E2 on a second summon). AUTO, SURVIVAL

**Staging:** SE2's, unchanged (no prelude, no mob): the lantern given, held, at score 100, Empower III in slot 0; the
view set; `use`.
- **No VOID clause (protects `body_at=` in every other row):** SE2 has no prelude and binds no place; its lines are read as written.

**Lines** (`se1_se2_theSpawnLines`):
- **`SUMMON spawn … weapon=blaze_lantern … summon=blaze_lantern_blaze score=100 health=160.000 damage=34.500`**: 1.15 ×
  its file's `damage: 30` at score 100 (30.000), executed; its health is its file's, unchanged.
- `SUMMONPROBE weapon=blaze_lantern … alive=true health=160.000/160.000 … entity=blaze …`.
- **Deleted:** `damage=30.000`.

### SE3 — SOUL BOND III, NOT RIDING: A MOB'S HIT ON THE WOLF, THEN ONE ON HIM (S3, S4, S7). AUTO, SURVIVAL

**Staging:** the prelude with Soul Bond III in slot 0; p3 (`attack_damage` 2.0) and q3 (0.002), NoAI, each placed one
tick after its summon, at (6, −3) and (6, 3), and read by `probe_at`. A probe of the wolf and of him; p3's scripted melee
on the WOLF; a probe; q3's scripted melee on HIM; a probe.
- **VOID (protects `body_at=`) by THE PRELUDE's two clauses only.**

**Lines** (`GateWolfEnchantsNumbersTest.se3_se4_se5_theBond`):
- `AT tag=p3 … x=<X+6>.500 y=201.000 z=<Z-3>.500`; `AT tag=q3 … x=<X+6>.500 y=201.000 z=<Z+3>.500`.
- `SUMMON spawn … health=160.000 damage=23.000`; `SUMMONPROBE … health=160.000/160.000`.
- The `damage` reply is REPORTED (on a summon it reads `Target is invulnerable to the given damage type`, and the hit still
  lands: gate-rows).
- **`SUMMON bond-reduced owner=<him> weapon=bone_whistle body=<wolf> at=… percent=30 in=10.000 out=7.000 tick=<t>`**.
- **`SUMMONPROBE … health=153.000/160.000`** (night: nothing else moves it; GATE-summon-enchants's READ).
- Then q3 on him, on foot: **`HURT before=0.010 after=<a> defense=<d> dealer=<q3> dealerType=zombie`**, `after=` and
  `defense=` REPORTED. **NAMED ABSENCE: no `RIDE bond` line in the row.**
- **Deleted:** without S3, `out=` is absent and the probe reads `150.000/160.000`; with the redirect applying on foot, no
  `HURT` line and a `RIDE bond` line.

### SE4 — DRIVEN, SOUL BOND III, RIDING: A MOB'S HIT ON HIM IS THE WOLF'S (S4, S5, S8). AUTO, SURVIVAL

**Staging:** the prelude with Soul Bond III; q4 (`attack_damage` 0.1), NoAI, placed one tick after its summon at (6, 3)
and read by `probe_at`; his hand emptied, the hands-off TELL, `tp @s ~ ~ ~ -90 0`, one tick, `mount`. In the saddle:
probes of the ride, the wolf and him; q4's scripted melee on HIM; the same probes; Shift.
- **VOID (protects `body_at=`) by THE PRELUDE's two clauses only.**

**Lines** (`se3_se4_se5_theBond`):
- `AT tag=q4 … x=<X+6>.500 y=201.000 z=<Z+3>.500`.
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

**Staging:** the prelude with Soul Bond I; p5 (`attack_damage` 35.4) and q5 (0.2), NoAI, each placed one tick after its
summon, at (6, −3) and (6, 3), and read by `probe_at`; mounted as in SE4. In the saddle: p5's scripted melee on the WOLF;
probes; q5's scripted melee on HIM; probes. **GATE-summon-enchants's CC'S CALL is carried, STOP-flagged for the seat as
there:** p5's hit, which names the WOLF, first leaves it at 0.700; then q5's hit on him empties it.
- **VOID (protects `body_at=`) by THE PRELUDE's two clauses only.**

**Lines** (`se3_se4_se5_theBond`):
- `AT tag=p5 … x=<X+6>.500 y=201.000 z=<Z-3>.500`; `AT tag=q5 … x=<X+6>.500 y=201.000 z=<Z+3>.500`.
- p5 on the wolf: **`SUMMON bond-reduced … percent=10 in=177.000 out=159.300`**; `SUMMONPROBE … health=0.700/160.000`.
  `SELF customHP=<h>/<m>`.
- q5 on him, all on ONE tick `t`: **`SUMMON bond-reduced … percent=10 in=1.000 out=0.900 tick=<t>`**; the wolf's death:
  **`RIDE dismount rider=<him> body=<wolf> reason=death tick=<t>`** and **`SUMMON removed … cause=death`**; and
  **`RIDE bond rider=<him> body=<wolf> in=1.000 took=0.900 source=mob tick=<t>`**. Their order is REPORTED.
- **`took=0.900`, not 0.700:** the emptying hit is absorbed whole and nothing carries over to him (S6).
- **NAMED ABSENCE: no `HURT` line in the row.** After: `SELF customHP=<h>/<m>`, the same figure; `SUMMONPROBE none …`;
  `RIDEPROBE … vehicle=none`.
- **Deleted:** with a carry-over, a `HURT` line in the row; without the redirect, `HURT before=1.000` and the wolf alive at
  `0.700/160.000`.

### RW7R2 — REAL HANDS (the seat's per-gate exception), LAST. BEN, SURVIVAL

**Staging:** the prelude; r7z (a NoAI zombie) and r7t (a NoAI wither skeleton at scale 1.6), each placed one tick after
its summon, at (8, −3) and (8, 3), and read by `probe_at`; his held slot emptied (`HELDID slot=1 item=empty`); the TELL;
a window of **1200 ticks** (executed: nothing driven inside it). After it, a driven Shift makes sure he is off, a
RIDEPROBE, the kills, and THE ONE ASK.
- **VOID (protects `body_at=`) by THE PRELUDE's two clauses only.**

**Binds, each read AT LEAST ONCE inside the window. A clause he did not reach is NOT READ, never a failure:**
- `AT tag=r7z … x=<X+8>.500 y=201.000 z=<Z-3>.500`; `AT tag=r7t … x=<X+8>.500 y=201.000 z=<Z+3>.500` (before the window).
- `RIDE mount … result=mounted` (his real right click: the ONLY witness of `PlayerInteractAtEntityEvent`);
- `RIDE input … forward=true`;
- `SUMMON bite … ridden=true`;
- `SUMMON leap … ridden=true`, whose `SUMMON leap-end` reads **`travelled=` above 0.000** (the unobstructed band [6.500,
  7.500] reported beside it, not bound);
- `RIDE dismount … reason=sneak` **from his own Shift**, inside the window.

**NAMED ABSENCE (H1): no `RIDE mount` line with `result=refused:hand`** in the window.

**The last RIDEPROBE:** `vehicle=none`. **Executed:** `rw7r2_theWindowIs1200_twoBodiesToBite_insideTheRim`.

## THE ONE ASK — the gate's last step, in RW7R2

**"After a bite, did the Bone Whistle in your hotbar show the cooldown sweep?"** Yes or no, in chat, within 1200 ticks.
It is his alone: the sweep is drawn by his client. (His "yes" on `ffd9cb72` stands recorded there; the ask is asked again
with its row, the seat's ruling 5.)

## THE RESTATED CLAUSES (G5): EVERY CLAUSE WHOSE TEXT CHANGED, OLD AND NEW, AND ITS SOURCE

The SE rows' clauses read nothing in any boot and keep their text; only their staging gains G1's placing. A clause not
listed here keeps its old gate's text.

<!-- RESTATED-BEGIN -->
| row | old | new | source |
|---|---|---|---|
| every row | the prelude's `RIDEPROBE` binds `him=<X>.500` (now REPORTED) | REPORTED; the only void on his stand is floor of x or z not the stand's block | READ: the five `RIDEPROBE` lines on `ffd9cb72` (`him=104.453`, `104.455`) |
| every row | the prelude's `RIDEPROBE` binds `body_yaw=-90.00` (now REPORTED) | REPORTED, never bound | READ: the five `RIDEPROBE` lines on `ffd9cb72` (`body_yaw=-5.00`); the seat's ruling 3 |
| every row | "a row whose first probe reads otherwise" voids it | it is void only if `body_at=` or his block reads otherwise (G2) | READ: `body_at=106.500 201.000 -3.500`, five of five on `ffd9cb72`; test `g2_everyVoidClauseNamesTheBoundNumberItProtects_himAndYawOnlyReported` |
| RW1R2 | each body at its place, staged by its `summon` from his feet | placed one tick after its summon, bound from its `AT` line | READ: a1's `MOBSEED … at=107.95` on `ffd9cb72`; test `g1_everyPlacedBody_itsLevelDistanceFromW_andItsAtLine` |
| RW1R2 | the read at R + 60; at most two bites, each `hits=3` | the read at R + 30; exactly ONE bite in the window; a later bite REPORTED | READ: the second bite `hits=2 tick=7238` (B + 40) on `ffd9cb72`; test `rw1r2_oneBite_threeBodies_theWindowEndsBeforeTheClock` |
| RW2R2 | b1 staged by its `summon`, "7.000 from W" | b1 placed one tick after its summon, 7.000 from W, bound from its `AT` line | READ: `travel=5.455` on `ffd9cb72`; test `rw2r2_theLeapAtExactly7_travel5Point5_14Ticks` |
| RW4R2 | Space at k = 29 | Space at J, its own `DRIVE ride_input … jump=true tick=` | READ: `jump=true tick=7612`, k = 49, and `SETTLED … ticks=20` on `ffd9cb72`; test `rw4r2_everyTickClauseAnchoredOnItsSideOfTheKill` |
| RW4R2 | the RIDEPROBE at k = 61 | the RIDEPROBE at J + 32 | READ: `RIDEPROBE … tick=7644` on `ffd9cb72` (7612 + 32); test `rw4r2_everyTickClauseAnchoredOnItsSideOfTheKill` |
| RW4R2 | k = 62: the third click, `hits=0` | T3 = J + 33: the third click, `hits=0` | READ: `SUMMON bite … hits=0 tick=7645` on `ffd9cb72`; test `rw4r2_everyTickClauseAnchoredOnItsSideOfTheKill` |
| RW4R2 | k = 65: `BITESWEEP … item=37 clock=37`, and Shift | T3 + 3: the sweep, and Shift | READ: `BITESWEEP … tick=7648`, `DRIVE sneak … tick=7648` on `ffd9cb72`; test `rw4r2_everyTickClauseAnchoredOnItsSideOfTheKill` |
| RW4R2 | k = 69: `RIDEPROBE … vehicle=none`, `BITESWEEP … item=0 clock=33` | T3 + 7: the same two lines | READ: `RIDEPROBE … tick=7652`, `BITESWEEP … tick=7652` on `ffd9cb72`; test `rw4r2_everyTickClauseAnchoredOnItsSideOfTheKill` |
| RW4R2 | c4 staged by its `summon` | placed one tick after its summon, bound from its `AT` line | test `g1_everyPlacedBody_itsLevelDistanceFromW_andItsAtLine` |
| RW7R2 | a window of 1800 ticks | a window of 1200 ticks (the brief's) | test `rw7r2_theWindowIs1200_twoBodiesToBite_insideTheRim` |
| RW7R2 | r7z and r7t staged by their `summon` | placed one tick after their summon, bound from their `AT` lines | test `g1_everyPlacedBody_itsLevelDistanceFromW_andItsAtLine` |
| SE1 | s1a staged by its `summon` | placed one tick after its summon, bound from its `AT` line | test `g1_everyPlacedBody_itsLevelDistanceFromW_andItsAtLine` |
| SE3 | p3 and q3 staged by their `summon` | placed one tick after their summon, bound from their `AT` lines | test `g1_everyPlacedBody_itsLevelDistanceFromW_andItsAtLine` |
| SE4 | q4 staged by its `summon` | placed one tick after its summon, bound from its `AT` line | test `g1_everyPlacedBody_itsLevelDistanceFromW_andItsAtLine` |
| SE5 | p5 and q5 staged by their `summon` | placed one tick after their summon, bound from their `AT` lines | test `g1_everyPlacedBody_itsLevelDistanceFromW_andItsAtLine` |
<!-- RESTATED-END -->

**Clauses that read DIFFERENT and are kept as written:** RW2R2's `travel=5.500 speed=0.3929` (the brief gives them; the
row's staging is what G1 corrects). RW1R2's `hits=3` of its first bite read SAME and keeps its text.

## SEAT PLACEHOLDERS AND CC'S CALLS IN THIS GATE

Each is the seat's or CC's, dated 2026-12-10, never Ben's:

- **The row names** (RW1R2 … RW7R2; SE1 to SE5 kept): row names are scoped per gate (`SelfTestGateList` keys a row as
  `gate.row`), and two gates already share names (`slingshot-r` re-uses SL1 to SL9). So the SE names are kept; the RW names
  take the `R2` suffix of a re-run, as the failed-clause rule names a re-run row. Not a CC'S CALL by the brief's test.
- **G1's wait split:** each old `wait: 5` after a summon becomes `wait: 1`, the placing, `wait: 4`, the `probe_at`s: the
  row's own timing is unchanged. The alternative, a wait added, would move every later tick of the row.
- **RW1R2's window, 30:** CC'S CALL. It ends before B + 40 with ten ticks of margin on the clock. The alternative, 39,
  leaves one.
- **RW4R2's third click is a bite, not refused: a BOUND across the kill, not a count.** The clock of C (40) has run out:
  the waits from C to T3 sum 62, and a kill's settle only adds ticks. G3's guard refuses this as a count, so it is stated
  here and not in the test. The alternative, a sweep probe placed after the kill, would bind a clock figure that is itself
  derived from C.
- **The two TELLs, one wording** ("The next two rows ride your wolf for you: … until I ask you to ride it yourself."):
  GATE-rideable-wolf-R's RW4R text, now also at SE4. GATE-summon-enchants's SE4 text ended "until the test ends", which is
  false here, where RW7R2 follows. CC's wording.
- **RW7R2's TELL** and **`vertical: 1.0`**: SEAT PLACEHOLDERS, carried.
- **SE5's pre-wound of the wolf:** GATE-summon-enchants's CC'S CALL, carried, **still STOP-flagged for the seat**.
- **The tolerances, a tick either way** (RW2R2, RW4R2): CC'S CALL, carried.
- **t1 at (3.2, −1.2)**, **the third click in RW4R2**, **the cadence as the probe's argument**, **RW7R2's held slot**,
  **RW7R2's driven Shift**, **RW5R2's bite with nothing ahead**, **the zombies at (6, ±3)**, **SE2 reads the spawn line
  only**: carried from the two gates, each as reasoned there.

## THE BOOT'S READINGS (CC, 2026-12-10, `b72733cc`, tree `71666e72`; appended, nothing above edited)

**Every clause is marked SAME, DIFFERENT, NOT READ or VOID by CC, as read, with its log line. CC rules no DIFFERENT, VOID
or NOT READ clause and does not interpret his answer: the seat does.** The log is `run\logs\latest.log` of this boot,
copied before any after-run check (239,917 bytes); lines are quoted without their `[hh:mm:ss] [Server thread/INFO]:
[Rpg] SELFTEST wolf-enchants <row>` prefix, `owner=`/`player=` UUIDs dropped, his UUID written `HIM`.

### CARRIED STATE, AS TICKED

1. The seat's approval (2026-12-10, from origin); Ben's own "ready" in CC's context, before any step.
2. The heads, `git ls-remote origin`, each EQUAL to the seat's list: master `8e1ee981`, #501 `116e05fc`, #502 to #513
   (`7608b39d` `d728fb12` `15236d22` `93753a47` `a9524212` `50634718` `75c0bb34` `1fb2ccf0` `3a8e8027` `85d8204b`
   `1d9ff4f8` `6d5f90d0`), #514 `6a6d55b3`, #515 `652df410`, #516 `88ba1bf9`, #517 `260bbf76`, #518 `6eade1a8`, #519
   `73c3a031`, #520 `4b1313a9`, #521 `5aba71c8`, #522 `rr/a-gate` `b72733cc`. CI (`gh run list --commit`): a `success` on
   every head. `1fb2ccf0` (#509) also shows a `push` run `failure` (48129473983: `wget: Failed to fetch
   …apache-maven-3.9.9-bin.zip`, before any build) beside its `pull_request` `success`, as at the boots before;
   `93753a47`, `a9524212`, `50634718`, `88ba1bf9`, `73c3a031`, `4b1313a9` each show one `cancelled` beside their
   successes. `git status --porcelain`: 0 lines. `git rev-parse HEAD` = `b72733cc553b06dce1b7e9144c0dbf0f250eaa0d` =
   origin's; tree `71666e723e017146f87a19773ea97075c183999d`.
2a. `./scripts/check-crlf.sh`: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a
   mixed text fixture still flagged; the sweep is not blind` and `CLEAN -- no file in the sweep is mixed.` (2518 files,
   0 MIXED, exit 0).
3. No JVM: `java.exe` count 0.
4. The backup: `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-10-pre-wolf-enchants` (NEW). `run\world` 196 files,
   196 copied; `run\plugins\Rpg` 260 files, 260 copied.
   - His profile file: 389 bytes, SHA-256 `BD4829BD7987250BA1918C64852C6638B454444D56E19EA411F53B3700B30528` (live and
     backup equal). Recorded, not predicted.
   - His `.dat`: `playerGameType=0`, read by the server jar's `NbtIo` from a scratchpad copy, the reader's working
     directory the scratchpad (`latest.log` 102,664 bytes and 447 `.gz` before and after the read).
   - **R0e's reference (ND):** `latest.log`, copied to the scratchpad, 102,664 bytes, `[20:27:41] … [Rpg] Build:
     dbc4276a`: **the boot of `dbc4276a`**, so no rolled log was needed.
5. The world before: `difficulty_settings={difficulty:"normal",hardcore:0b,locked:0b}`; overworld `world_clocks.dat`
   `total_ticks:25000L`; `weather.dat` `raining:0b`, `thundering:0b` (`rain_time:25674`, `thunder_time:103566`).
6. `dev-pack-on-join: true`; no `run\rpgfight`.
7. "BOOTING NOW", with "Ben: do NOT log in until I tell you R0 passed.", sent in its own message, which ended CC's
   turn; the boot command was sent only in the next turn, after Ben's "ok".
8. The boot, its console fed from a file: the start mark (the feed file) 22:26:52.38; the deployed jar
   (`run\plugins\rpg-0.1.0-SNAPSHOT.jar`) 22:28:50.44, NEWER than the mark; `latest.log`'s first line `[22:28:51]`,
   after the jar. `[22:28:59] Done (8.633s)!`.
9. R0 read with 0 players online, R0k included. **"R0 PASSED" sent in its own message; the last R0 line read by
   22:29:32** (a `date` taken with `joined the game` count 0). **Ben's first `joined the game`: `[22:32:13]`**, after it.
10. `[22:32:18] BaronVonYeetus issued server command: /rpg selftest wolf-enchants`, once. His answer in chat. `[22:34:48]
    … issued server command: /stop`.
11. See *AFTER HIS /stop*, below.

### R0

- **R0a: SAME.** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API
  version 26.3.build.273-stable)`, once; 0 lines naming `26.1.2`.
- **R0b: SAME.** `[packetevents] Loading server plugin packetevents v2.14.0`; 0 lines naming `2.13.0`.
- **R0c: SAME.** `[22:28:58] [Rpg] Build: b72733cc`, once: `rr/a-gate`'s head, tree `71666e72`. Not `-dirty`, not
  `unknown`.
- **R0d: SAME.** `powershell -NoProfile -File docs/gates/GATE-wolf-enchants-r0b.ps1` on the deployed jar (its default
  `run\plugins\rpg-0.1.0-SNAPSHOT.jar`), exit 0: 14 `PRESENT`, `--- absent`, 1 `ABSENT` (`core SummonBite.class … 'ConeShell'`),
  `--- controls`, 4 `PRESENT` (the first `core CastExecutor.class … 'ConeShell'`); 21 lines.
- **R0e: SAME.** The 12 `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and `Catalogue:` lines,
  timestamps stripped and sorted, `diff`ed against the reference of carried state 4: empty. `[Rpg] Loaded 13 abilities,
  67 visuals, 5 statuses, 7 elements, 43 enchants, 4 pools, 8 fragments, 7 aspects, 32 weapons, 1 shields, 32 armor, 29
  tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`.
- **R0f: SAME.** Exactly one `[Rpg] Selftest: dev server, 825 scenarios across 94 gates [… summon-enchants, strength,
  wolf-enchants]`.
- **R0g: SAME.** Exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO.
- **R0h: SAME.** 0 `[Rpg]` lines at WARN or above (0 WARN or ERROR lines in the whole log); 0 stack traces naming our
  package; 0 `Refusing`; 0 `Skipping`.
- **R0i: SAME.** `[Rpg] FIGHTWORLD sweep path=C:\Users\Neb91\IdeaProjects\minecraft-rpg-scaffold\run\world\dimensions\rpgfight
  folders=0`; 0 `deleting`, 0 `orphan`.
- **R0j: SAME.** Before his join: 0 each of `RIDE `, `SUMMON `, `BITESWEEP `, `HURT `, `AT tag=`.
- **R0k: SAME, by count.** The 84-line block (`say PARSECHECK BEGIN`, the CONTROL, the 81 console lines of the table,
  `say PARSECHECK END`: 82 between the brackets) appended to the feed file at 22:29:05. 2 `[Server]` lines (`[Not
  Secure] [Server] PARSECHECK BEGIN`, `… PARSECHECK END`); **exactly 1 parse reply** after `Done`, the control's:
  `System chat: Expected double` / `...ft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]<--[HERE]`; the 17 `rpg` rows answered
  as refusals of the console (15 `Players only.`, 1 `Run this as a player.`, 1 `No player was found`), 0 of them a
  parse error. Reported: in the log the 18 replies stand BEFORE the two `[Server]` bracket lines, all at `[22:29:05]`;
  the count was taken over every line after `Done` (22 lines).
- The feed's 81 commands were checked against the scenario before the boot: the table's console lines, guard stripped,
  sorted and unique, `diff`ed against the gate's own count command on `GATE-wolf-enchants.yml`: identical (81).

### THE RUN: `SELFTEST RUN START wolf-enchants rows=10 selftest=b72733cc`; every row `START` and `DONE`

- Setup: `PAD stood at=104.50 201.00 -3.50 yaw=-90.000 pitch=0.000`: **the stand's block is (104, −4), so NA's sums
  hold as the seat wrote them.** `PREFLIGHT ok box=-2..24 east -12..12 south air=1350/1350 floor solid=675/675`;
  `DIFFICULTY found=NORMAL set=NORMAL`; `DONE ticks=48`.
- **Every prelude RIDEPROBE read the same three fields** (body and tick per row below):
  `RIDEPROBE weapon=bone_whistle body=<wolf> vehicle=none passengers=[] him=104.455 201.000 -3.500 body_at=106.500 201.000
  -3.500 body_yaw=-5.00 step=0.600 on_ground=true tick=<t>`. `body_at=` BOUND: SAME (106.500 = X + 2 + 0.500, Z = −4,
  −3.500 = Z + 0.500). `him=` REPORTED: 104.455 201.000 −3.500, his block floor (104, −4), the stand's: no void.
  `body_yaw=` REPORTED: −5.00.

| row | the prelude's wolf | its tick |
|---|---|---|
| RW1R2 | `b623bd4b-c2ce-4bce-bf6f-b27c4123bcfe` | 4076 |
| RW2R2 | `b61af44c-08fd-461a-8d55-d5af92072223` | 4256 |
| RW4R2 | `3dd7d932-d223-4c4d-98c3-7ea5cf5662d8` | 4406 |
| RW5R2 | `cb797a31-9a40-4336-b083-04629f7ce034` | 4571 |
| SE1 | `38f56e4c-0dfe-4a90-8dc8-03eeb822af2c` | 5028 |
| SE2 | (no prelude, as written) | — |
| SE3 | `0b298f75-12db-4e88-93e1-285d0762ae99` | 5235 |
| SE4 | `47135203-848c-4213-9dbf-ee183126a6e9` | 5347 |
| SE5 | `b0b556f8-e5f3-4b52-adce-00d816d019e4` | 5446 |
| RW7R2 | `fc78bedf-d041-49d6-995f-00932444882d` | 5563 |

- **Every `AT` line against NA: SAME, each of 14.** `a1 x=108.000 y=201.000 z=-3.500`; `t1 x=107.700 y=201.000
  z=-4.700`; `a2 x=108.000 y=201.000 z=-2.500`; `w1 x=109.000 y=201.000 z=-4.000`; `b1 x=113.500 y=201.000 z=-3.500`;
  `c4 x=109.000 y=201.000 z=-3.500`; `s1a x=108.000 y=201.000 z=-3.500`; `p3 x=110.500 y=201.000 z=-6.500`; `q3
  x=110.500 y=201.000 z=-0.500`; `q4 x=110.500 y=201.000 z=-0.500`; `p5 x=110.500 y=201.000 z=-6.500`; `q5 x=110.500
  y=201.000 z=-0.500`; `r7z x=112.500 y=201.000 z=-6.500`; `r7t x=112.500 y=201.000 z=-0.500`.

### RW1R2 (`DONE ticks=180`)

- VOID clauses: not met (the prelude, above).
- `AT` lines a1, t1, a2, w1: SAME (above).
- `BODY tag=t1 074b0bdd-fc27-4774-bc80-f7f35e6b114c type=wither_skeleton mob=- stage=- scale=1.600 height=3.840 …`, before
  the order: SAME.
- `SUMMON target … target=4d59389a-… why=directed reason=acquired:directed tick=4084`: SAME. **R = 4084** (the order's
  target line, as NB reads it; the driven `reload`'s `COOLDOWN start … key=bone_whistle/left_click … tick=4083`).
- `SUMMON bite … ridden=false yaw=-90.00 hits=3 tick=4084`: SAME. **B = 4084 = R; B ≥ R** (NB's bound).
- At 4084 three `SUMMON hit … authored=23.000 score=100 sent=23.000 crit=none class=0 level=0 element=kinetic tick=4084`,
  in order `victim=4d59389a…` (a1), `victim=074b0bdd…` (t1), `victim=ead2394a…` (a2): SAME.
- NAMED ABSENCE (A1): no `SUMMON hit` with `victim=82d2c79e…` (w1) in the run: SAME.
- G4: one `SUMMON bite` in the window R to R + 30 (the window ends at the first kill; its line `SUMMON target … dropped=dead
  … tick=4114`, R + 30): SAME.
- REPORTED, after the window: `SUMMON bite … ridden=false yaw=-160.66 hits=1 tick=4124` (B + 40) and its hit on t1; `…
  yaw=-138.14 hits=1 tick=4164` and its hit on t1. At the kill of w1, 16 `MOBREMOVE` lines, one of them w1's
  (`82d2c79e`), 15 naming no body of this row.

### RW2R2 (`DONE ticks=150`)

- VOID clauses: not met.
- `AT tag=b1 130639bd-9001-495b-b55c-fc66c3b79b42 x=113.500 y=201.000 z=-3.500`: SAME.
- `SUMMON target … why=directed reason=acquired:directed tick=4263`: SAME.
- `SUMMON leap … at=106.50 201.00 -3.50 ridden=false yaw=-90.00 travel=5.500 ticks=14 speed=0.3929 tick=4263` (L = 4263):
  **SAME** (on `ffd9cb72` it read 5.455 / 0.3897).
- `SUMMON leap-end … at=112.00 201.00 -3.50 travelled=5.500 reason=landed tick=4277` (E = L + 14): t = 5.500 ∈ [5.107,
  5.893]: SAME.
- `SUMMON bite … ridden=false yaw=-90.00 hits=1 tick=4277` and `SUMMON hit … victim=130639bd… sent=23.000 …`: SAME.
- REPORTED: a second bite `hits=1 tick=4317` and its hit on b1.

### RW4R2 (`DONE ticks=165`)

- VOID clauses: not met.
- `AT tag=c4 00baec29-20f7-43e6-86ce-b9acea747443 x=109.000 y=201.000 z=-3.500`: SAME.
- The mount: `DRIVE mount … cancelled=true vehicle=3dd7d932… tick=4414`; `RIDE mount rider=HIM body=3dd7d932…
  summon=bone_whistle_wolf result=mounted tick=4414`; `RIDEPROBE … vehicle=3dd7d932… … him=106.400 201.710 -3.500
  body_at=106.500 201.000 -3.500 body_yaw=-80.00 step=1.000 on_ground=true tick=4416`: SAME.
- **C = 4419:** `SUMMON bite … ridden=true yaw=-90.00 hits=1 tick=4419`; `SUMMON hit … victim=00baec29… sent=23.000 …
  element=kinetic tick=4419`: SAME. No `SUMMON target … why=directed` in the row: SAME.
- C + 2 (4421): `BITESWEEP … item=38 clock=38 cadence=40 body=3dd7d932… vehicle=3dd7d932…`: SAME.
- C + 21 (4440): `SUMMON bite-refused … remaining=19 tick=4440`: SAME.
- C + 23 (4442): `BITESWEEP … item=17 clock=17 …`: SAME.
- The kill of c4: `SETTLED dying=0 ticks=20 first=1`. REPORTED: a `RIDEPROBE … vehicle=3dd7d932… tick=4467` before Space.
- **J = 4468:** `DRIVE ride_input … jump=true tick=4468`; `RIDE input … jump=true tick=4468`; `SUMMON leap … ridden=true
  yaw=-90.00 travel=7.000 ticks=14 speed=0.5000 tick=4468`: SAME. **J − C = 49** (REPORTED).
- J + 2 (4470): the release, `jump=false`. `SUMMON leap-end … at=113.50 201.00 -3.50 travelled=7.000 reason=landed
  tick=4482` (J + 14): t = 7.000 ∈ [6.500, 7.500]: SAME.
- J + 32 (4500): `RIDEPROBE … vehicle=3dd7d932… … him=113.855 201.710 -3.500 body_at=113.955 201.000 -3.500 …`: SAME.
- **T3 = 4501 = J + 33:** `SUMMON bite … at=113.96 201.00 -3.50 ridden=true yaw=-90.00 hits=0 tick=4501`, a bite, not
  refused: SAME.
- T3 + 3 (4504): `BITESWEEP … item=37 clock=37 …`; `DRIVE sneak on=true read=true tick=4504`; `RIDE dismount rider=HIM
  body=3dd7d932… reason=sneak tick=4504`: SAME.
- T3 + 7 (4508): `RIDEPROBE … vehicle=none … him=113.500 201.000 -2.500 …`; `BITESWEEP … item=0 clock=33 cadence=40
  body=3dd7d932… vehicle=none tick=4508`: SAME.
- NO `HURT` line in the row: SAME.

### RW5R2 (`DONE ticks=457`)

- VOID clauses: not met. Mounted as in RW4R2 (`RIDE mount … result=mounted tick=4574`). The first `use` at
  `COOLDOWN start … right_click … tick=4560`; the recast at `tick=4960`: 400 apart.
- **R = 4945:** `SUMMON bite … ridden=true yaw=-90.00 hits=0 tick=4945`: SAME.
- R + 4 (4949) `BITESWEEP … item=36 clock=36 …`; R + 14 (4959) `item=26 clock=26`: SAME.
- At R + 15 (4960): `SUMMON spawn … body=3959f182-2619-4d5b-b76c-902917c8e3a9 at=106.50 201.00 -3.50
  summon=bone_whistle_wolf score=100 health=160.000 damage=23.000`; `RIDE dismount rider=HIM body=cb797a31…
  reason=replace tick=4960`; `SUMMON removed … body=cb797a31… cause=replace`: SAME (order as listed, REPORTED).
- At R + 20 (4965): `RIDEPROBE body=3959f182… vehicle=none …`; one summon, `SUMMONPROBE … body=3959f182… alive=true
  health=160.000/160.000 …`; `BITESWEEP … item=0 clock=0 cadence=40 body=3959f182… vehicle=none tick=4965`: SAME.

### SE1 (`DONE ticks=150`)

- VOID clauses: not met. `rpg enchant show`: `Slot 0: [*empower III]`, `Slot 1: [*thick_skin III]`, `raw:
  v1;empower=3:0;thick_skin=3:0`.
- `SUMMON spawn weapon=bone_whistle body=38f56e4c… … summon=bone_whistle_wolf score=100 health=256.000 damage=26.450`:
  SAME.
- `SUMMONPROBE … alive=true health=256.000/256.000 …`: SAME.
- `AT tag=s1a 6ebf9c22-7bb7-4057-a6c7-ffb60ccf95ef x=108.000 y=201.000 z=-3.500`: SAME.
- The order (`SUMMON target … why=directed … tick=5036`); `SUMMON bite … hits=1 tick=5036`; `SUMMON hit … victim=6ebf9c22…
  authored=23.000 score=100 sent=26.450 crit=none class=0 level=0 element=kinetic tick=5036`: SAME.
- REPORTED: a second bite `hits=1 tick=5076`, its hit `sent=26.450`.

### SE2 (`DONE ticks=57`)

- `SUMMON spawn weapon=blaze_lantern body=188fbdad-27c7-4146-86c3-bac60c9e300b at=104.50 202.50 -5.50
  summon=blaze_lantern_blaze score=100 health=160.000 damage=34.500`: SAME.
- `SUMMONPROBE weapon=blaze_lantern … alive=true health=160.000/160.000 … entity=blaze scale=0.500`: SAME.

### SE3 (`DONE ticks=112`)

- VOID clauses: not met. `raw: v1;soul_bond=3:0`.
- `AT tag=p3 b6180a6e… x=110.500 y=201.000 z=-6.500`; `AT tag=q3 27e219bb… x=110.500 y=201.000 z=-0.500`: SAME.
- `SUMMON spawn … health=160.000 damage=23.000`; `SUMMONPROBE … health=160.000/160.000`: SAME.
- The reply, REPORTED: `"Target is invulnerable to the given damage type" [red]`.
- `SUMMON bond-reduced weapon=bone_whistle body=0b298f75… at=106.50 201.00 -3.50 percent=30 in=10.000 out=7.000
  tick=5240`: SAME (`owner=` is his UUID).
- `SUMMONPROBE … health=153.000/160.000 …`: SAME.
- **`HURT before=0.010 after=0.010 defense=0.000 dealer=27e219bb-7466-48dc-be8b-031eb272bd4a dealerType=zombie`**: SAME
  (`after=` and `defense=` REPORTED). Its `MOBHIT cause=ENTITY_ATTACK direct=zombie causing=zombie difficulty=NORMAL
  raw=0.002 vanilla=0.002 gs=100 from=DIRECT custom=false applied=0.010 ratio=5.000 victimMax=105.0`.
- NAMED ABSENCE: no `RIDE bond` line in the row: SAME.
- REPORTED: after the hit on him, `SUMMON target … target=27e219bb… why=damaged reason=acquired:damaged tick=5243`, a
  `SUMMON leap … ridden=false … travel=3.500 … tick=5243`, its `leap-end … travelled=3.500 … tick=5257`, and a bite `hits=1
  tick=5257` with its hit on q3; `SELF customHP=104.990/105.000 … onGround=false fall=0.000`; `HEALED amount=0.010
  after=105.000/105.000 dealer=self`.

### SE4 (`DONE ticks=99`)

- VOID clauses: not met. `raw: v1;soul_bond=3:0`.
- `AT tag=q4 c07de67a… x=110.500 y=201.000 z=-0.500`: SAME.
- `RIDE mount … result=mounted tick=5355`; `RIDEPROBE … vehicle=47135203… … step=1.000 … tick=5357`: SAME.
- Before the hit: `SUMMONPROBE … health=160.000/160.000`; `SELF customHP=105.000/105.000 at=106.40 201.71 -3.50
  onGround=false fall=0.000`: SAME.
- At the hit, both at tick 5358: `SUMMON bond-reduced … body=47135203… percent=30 in=0.500 out=0.350 tick=5358`, then
  `RIDE bond rider=HIM body=47135203… in=0.500 took=0.350 source=mob tick=5358`: SAME.
- NAMED ABSENCE: no `HURT` line in the row: SAME. After: `SELF customHP=105.000/105.000`, the same figure: SAME;
  `SUMMONPROBE … health=159.650/160.000`: SAME; `RIDEPROBE … vehicle=47135203… tick=5359`: SAME.
- Shift: `RIDE dismount rider=HIM body=47135203… reason=sneak tick=5359`: SAME.

### SE5 (`DONE ticks=117`)

- VOID clauses: not met. `raw: v1;soul_bond=1:0`. NC: the pre-wound, accepted by the seat 2026-12-08.
- `AT tag=p5 f4b07ecb… x=110.500 y=201.000 z=-6.500`; `AT tag=q5 c19bf7b5… x=110.500 y=201.000 z=-0.500`: SAME.
- p5 on the wolf: `SUMMON bond-reduced … percent=10 in=177.000 out=159.300 tick=5456`; `SUMMONPROBE … health=0.700/160.000`;
  `SELF customHP=105.000/105.000`: SAME.
- q5 on him, all at tick 5459: `SUMMON bond-reduced … percent=10 in=1.000 out=0.900 tick=5459`; `RIDE dismount rider=HIM
  body=b0b556f8… reason=death tick=5459`; `SUMMON removed … body=b0b556f8… cause=death`; `RIDE bond rider=HIM
  body=b0b556f8… in=1.000 took=0.900 source=mob tick=5459`: SAME. **`took=0.900`**: SAME. Their order, REPORTED:
  bond-reduced; `SUMMON drops_cleared … stacks=0 xp=0 tick=5459`; dismount; removed; the vanilla line `Named entity
  Wolf['BaronVonYeetus's Wolf'/60 …] died`; RIDE bond.
- NAMED ABSENCE: no `HURT` line in the row: SAME. After: `SELF customHP=105.000/105.000`, the same figure; `SUMMONPROBE
  none store=0`; `RIDEPROBE none weapon=bone_whistle vehicle=none`: SAME.

### RW7R2, HIS HANDS (`DONE ticks=1442`)

- VOID clauses: not met. `AT tag=r7z ca0ca5a1… x=112.500 y=201.000 z=-6.500`; `AT tag=r7t 49604225… x=112.500 y=201.000
  z=-0.500`: SAME. `HELDID slot=1 item=empty offhand=empty`. The TELL at `[22:33:38]`; the driven Shift `DRIVE sneak
  on=true read=true tick=6770` at `[22:34:38]`.
- `RIDE mount rider=HIM body=fc78bedf… summon=bone_whistle_wolf result=mounted tick=5725`: SAME (his right click).
- `RIDE input … forward=true …`: SAME, 40 lines, the first `forward=true backward=false left=false right=true jump=false
  tick=5810`.
- `SUMMON bite … ridden=true …`: SAME; the first `at=105.53 201.00 -2.20 ridden=true yaw=-81.37 hits=0 tick=5941`. Ridden
  bites with hits: on r7t at 5993, 6382, 6430; on r7z at 6189, 6235, 6275, 6512 (each `sent=23.000`). Refused: 5972,
  6218, 6256, 6357, 6411, 6458.
- `SUMMON leap … ridden=true …`: SAME; the first `yaw=-91.84 travel=7.000 ticks=14 speed=0.5000 tick=6047`, its
  `SUMMON leap-end … travelled=7.000 reason=landed tick=6062`: above 0.000, SAME (in the band [6.500, 7.500], REPORTED).
  Four ridden leaps in all (6047, 6115, 6300, 6473), each `travelled=7.000`; `leap-refused … reason=cooldown` at 6092,
  6100.
- `RIDE dismount rider=HIM body=fc78bedf… reason=sneak tick=6579`, from his own Shift (no `DRIVE sneak` at 6579; the
  driven one is at 6770): SAME, inside the window.
- NAMED ABSENCE (H1): 0 `refused:hand` lines in the log: SAME.
- The last RIDEPROBE: `RIDEPROBE … vehicle=none passengers=[] him=117.680 201.000 -4.758 body_at=112.976 201.000 -6.227
  body_yaw=119.82 step=0.600 on_ground=true tick=6774`: SAME.
- REPORTED: after his dismount the wolf targeted r7z on its own (`why=targeting … tick=6581`), leapt `ridden=false`
  (`travel=3.766`) and bit it five times (6595 to 6755); at the kill of r7z it targeted r7t and leapt (`travel=4.218`).

**THE ONE ASK.** `RW7R2 ASK 1 question="After a bite, did the Bone Whistle in your hotbar show the cooldown sweep?"
answer="yes" ticks=128`. His words, verbatim: **`<BaronVonYeetus> yes`** (`[22:34:46]`).

### EVERY HURT LINE IN THE RUN

One: `[22:33:21] … SE3 HURT before=0.010 after=0.010 defense=0.000 dealer=27e219bb-7466-48dc-be8b-031eb272bd4a
dealerType=zombie`. The one predicted.

### AFTER HIS /stop

- `[22:34:47] [Rpg] SELFTEST RUN FINISHED`; `SELFTEST RUN RESTORED … gamemode=SURVIVAL … time=1000 weather=clear … difficulty=NORMAL
  health=180.000 …`; `SELFTEST RUN PAD tickets released=12 cause=end`; `SELFTEST RUN HEALTH saved=180.000
  customHP=180.000/350.000 wrote=180.000`.
- The clean stop: `[22:34:48] Stopping server`, `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`, `Saving players`, `Saving worlds`,
  `[22:34:49] All RegionFile I/O tasks to complete`. The boot command exited 0.
- The log copied to the scratchpad before any after-run check: 239,917 bytes, `Build: b72733cc`.
- `java.exe`: 0. The booter ran no `tail` of his own; the console feeder: 1 before the kill, **0** after.
- **His profile file: moved, as read.** Now 390 bytes, SHA-256
  `A98A308F57C81491EFA3E704C26833D60159F33AD2C2E0EE7B06A2AF779BDACB`, against the backup's `BD4829BD…B30528`. Three
  fields moved: `lastSeenEpochMillis` 1796952909267 → 1796960088502, `health` 172.0 → 182.0, `mana` 82.3 → 88.05
  (written at the stop: `HEALTH SAVE … state=live current=182.000 writes=182.000 tick=6974`, `MANA SAVE … current=88.050
  writes=88.050 tick=6974`). No other field moved.
- The world after (NbtIo on scratchpad copies, its working directory the scratchpad; `latest.log` 239,917 bytes and 448
  `.gz` before and after the read): `difficulty:"normal"`; overworld `total_ticks:25000L`; `raining:0b`, `thundering:0b`;
  `playerGameType=0`: each as before. Moved, named: `level.dat` `Time` 21771704 → 21778678; `weather.dat` `rain_time`
  25674 → 21678, `thunder_time` 103566 → 99570.

### THE SEAT'S NOTES, MADE AT APPROVAL (2026-12-10), VERBATIM

NA. THE FIGURES OF THIS WORLD. "<X+a>.ddd" is a SUM, X + a + 0.ddd, never digits set side by side. The stand's
    block read (104, -4) in both boots ("PAD stood at=104.50 201.00 -3.50"), so, with every y 201.000:
    body_at=106.500 201.000 -3.500 | a1 x=108.000 z=-3.500 | t1 x=107.700 z=-4.700 | a2 x=108.000 z=-2.500 |
    w1 x=109.000 z=-4.000 | b1 x=113.500 z=-3.500 | c4 x=109.000 z=-3.500 | s1a x=108.000 z=-3.500 |
    p3, p5 x=110.500 z=-6.500 | q3, q4, q5 x=110.500 z=-0.500 | r7z x=112.500 z=-6.500 | r7t x=112.500 z=-0.500.
    If "PAD stood" reads another block, take the sums from it and say so.

NB. RW1R2's bite: the bound is B >= R, as G4's own line states. The bullet's "B >= R + 1" is not bound: on ffd9cb72
    the order's target line and the bite both read tick 7198.

NC. SE5's pre-wound of the wolf was accepted by the seat on 2026-12-08. It is no longer STOP-flagged.

ND. R0e's reference is the boot of dbc4276a. If latest.log is not that boot's, use the rolled log that carries
    "[Rpg] Build: dbc4276a" and name it.

**Status, appended 2026-12-10: RUN 2026-12-10 on b72733cc (tree 71666e72). As read by CC: every R0 clause and every
clause of every row SAME; none DIFFERENT, VOID or NOT READ; his answer "yes". The seat rules.**

## THE SEAT'S RULING ON THE BOOT OF b72733cc, 2026-12-10 (verbatim; appended, nothing above edited)

PART 1. THE SEAT'S RULING ON THE BOOT OF b72733cc (GATE-wolf-enchants)
1. The readings commit cbcab4e2 is accepted: the seat read it from origin (GATE-wolf-enchants.md and
   GATE-strength.md only; 281 lines added, 0 removed, 0 carriage returns; a fast-forward of b72733cc).
2. Every R0 clause and every clause of every row read SAME. None is DIFFERENT, VOID or NOT READ. No row is void:
   body_at read 106.500 201.000 -3.500 nine times of nine, and all 14 AT lines equal note NA.
3. Ben's answer, "yes", is a yes.
4. The boot's five CC'S CALLs are accepted (the red push run of 1fb2ccf0 beside its green pull_request run; the
   parse replies counted after Done; R as the target line's tick; the CRLF append; the re-armed wait).
5. GATE-wolf-enchants: PASSED. GATE-strength: PASSED (note NE). With them: the first wolf gate's behaviour failure
   (the ridden leap) and its void ask, GATE-rideable-wolf-R's five void rows, and GATE-summon-enchants's five rows
   are each re-run or run, and passed, on b72733cc.
6. The fix a8bf545a is accepted: the seat read it from origin (GateWolfEnchantsCommandTest.java only; G2 reads the
   gate as approved, above "## THE BOOT'S READINGS"). From the booted head b72733cc to a8bf545a the diff is that
   test file and the two gate documents' appended lines: no main source and no resource. Its CC'S CALLs are accepted.

**Status, appended 2026-12-10: RUN on b72733cc. PASSED.**

## NOTES AFTER THE MERGE OF #501 TO #522, 2026-12-11 (dated notes; appended; nothing above is edited)

### THE MERGE RECORD

**Merge approved 2026-12-10:** the seat's merge approval of #501 to #522 and its amendments 1 to 3, and Ben's own "good
to merge" in the merging context. Bottom-up, each a squash, by `.claude/skills/merge-procedure`. **Master `5e3893fb`,
tree `a5b8ad87bd1df2e544376c5fcc66bb499cb98e3b`, EQUAL to the seat's required final tree** (the booted code, its
readings, and the one scoped test).

- Every original tip was read from the wire before the first squash and was EQUAL to the seat's list.
- #501 was squashed as it stood. Every later PR was rebased `--onto origin/master` from the ORIGINAL tip of the PR below
  it. Each rebase read equal commit counts, every range-diff line "=", and the tree EQUAL to the original head's. Each
  was pushed with its lease pinned to its original head, and the wire was read before and after.
- Each squash was taken with `--match-head-commit`, after both CI runs on that exact head read completed success, and
  the PR's checks, bound to that head, read `build COMPLETED SUCCESS` twice. Each squash's parent read as the previous
  master, its tree EQUAL to the head's, its subject the one checked, and its body on master EQUAL to its file.
- Each next PR was moved onto master before its base was deleted, and read back `OPEN base=master`. Each
  `check-absorbed` verdict read `control: PASS` and `ABSORBED at <the squash>`, and is posted in its PR's
  conversation. The wire read 1 ref before each delete and 0 after.
- **Re-runs (amendment 2):** run 48716371522 (#504, pull_request) went green on attempt 2. Run 48720204266 (#510, push)
  went green on attempt 3. Each failed attempt's log read `wget: Failed to fetch
  https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip`, then exit 1,
  before any build.
- **Three STOPs, each ruled by the seat:**
  - before #502: the rebase script wrote its range-diff to a path with the branch's slash in it (amendment 1);
  - at #504: the red Maven-download run (amendment 2);
  - after #511's squash: the chain's STOP match also caught the subject's own "P1 STOPPED" (amendment 3).

| PR | squash | head squashed (rebased from) | range-diff | tree | CI runs (push, pull_request) |
|---|---|---|---|---|---|
| #501 | `2c53b7ad` | `116e05fc` (no rebase) | n/a | `ad33ef57` | 48013001263, 48013009294 |
| #502 | `929f9e23` | `2be8f588` (`7608b39d`) | 1 "=" | `0a55fed0` | 48715665721, 48715672059 |
| #503 | `0da3454c` | `63f33dc4` (`d728fb12`) | 1 "=" | `f3ec33a2` | 48716029801, 48716036659 |
| #504 | `4a793ba2` | `a924b8f0` (`15236d22`) | 2 "=" | `a05f294c` | 48716365973, 48716371522 (attempt 2) |
| #505 | `0d50e674` | `933baf55` (`93753a47`) | 1 "=" | `f552786d` | 48718552980, 48718560757 |
| #506 | `bb4cbee5` | `1b8d7d01` (`a9524212`) | 2 "=" | `b6514cd0` | 48718853028, 48718859444 |
| #507 | `5cf736d6` | `90e93869` (`50634718`) | 2 "=" | `ceca3220` | 48719188366, 48719193173 |
| #508 | `5e62c58b` | `bd29ebde` (`75c0bb34`) | 4 "=" | `3c7939a7` | 48719531438, 48719536299 |
| #509 | `ae0ceac3` | `c6ec3933` (`1fb2ccf0`) | 1 "=" | `c64f4dc6` | 48719860150, 48719865712 |
| #510 | `235d8092` | `4e76166f` (`3a8e8027`) | 1 "=" | `8136f9ca` | 48720204266 (attempt 3), 48720210644 |
| #511 | `c21e5e99` | `b8ff73a6` (`85d8204b`) | 1 "=" | `43b9435a` | 48720878592, 48720886187 |
| #512 | `8af2c935` | `e29e7d93` (`1d9ff4f8`) | 1 "=" | `bd613597` | 48721444515, 48721450555 |
| #513 | `77ca4f12` | `cdac81e6` (`6d5f90d0`) | 1 "=" | `2aac8cfa` | 48721749954, 48721756763 |
| #514 | `ec438d56` | `f74ae217` (`6a6d55b3`) | 4 "=" | `88c2ef75` | 48722091826, 48722097687 |
| #515 | `b5bf89c9` | `b9a9eb39` (`652df410`) | 1 "=" | `0e8921f6` | 48722401690, 48722407814 |
| #516 | `824e36ea` | `6213fd29` (`88ba1bf9`) | 1 "=" | `83fe9f4c` | 48722762136, 48722770175 |
| #517 | `5fd44c67` | `1bffcfed` (`260bbf76`) | 2 "=" | `899645b1` | 48723115403, 48723119905 |
| #518 | `5a8d6bde` | `69bce0e5` (`6eade1a8`) | 1 "=" | `78608ea8` | 48723451561, 48723456077 |
| #519 | `05e5f76f` | `ae10a9c3` (`73c3a031`) | 2 "=" | `4d44fd8a` | 48723808003, 48723814834 |
| #520 | `493b8752` | `6d12902d` (`4b1313a9`) | 2 "=" | `ade199f1` | 48724148838, 48724154608 |
| #521 | `682d4dd1` | `d90d983d` (`5aba71c8`) | 7 "=" | `738bfa3e` | 48724404464, 48724411117 |
| #522 | `5e3893fb` | `b3d34a38` (`a8bf545a`) | 3 "=" | `a5b8ad87` | 48724763442, 48724769762 |

Five titles said NOT RUN (#508, #514, #517, #521, #522). Each was squashed under a subject given in other words, and
each passed the subject check.

### OWED (recorded, not acted on)

- **ScenarioLint's `LIFT_ATTACK_WINDOW_TICKS` javadoc cites a 3-block fall; the gate's lift is 2.15** (GATE-strength's
  A4).
- **The cause of his 0.045 offset after the wolf is called onto his feet is NOT READ** (INFERRED: his client).
- **A rule for every later gate:** a test that reads a gate document reads it AS APPROVED, above its readings heading;
  and a readings commit's CI is read and reported before the seat rules on it.

### OPEN FOR BEN: THE SEAT PLACEHOLDERS AND THE SEAT'S ASSUMPTIONS OF FOUR GATES, ONE LIST

Each is the seat's, never Ben's, as its gate lists it. CC's own wording and CC'S CALLs are not on this list.

- **GATE-rideable-wolf-R** (section `## SEAT PLACEHOLDERS AND CC'S CALLS IN THIS GATE`):
  - the RW7R TELL's wording (the gold line that asks for his hands);
  - the bite's `vertical: 1.0` (amendment 2, W2).
- **GATE-summon-enchants** (the same section, and its table of what the client draws):
  - the icons and tooltip words of all three enchants, Empower, Thick Skin and Soul Bond (#515, #516).
- **GATE-strength** (section `## OPEN FOR BEN (SEAT PLACEHOLDERS AND THE SEAT'S ASSUMPTIONS, 2026-12-08)`):
  - SG4's tell wording, including its throw sentence (2026-12-09);
  - the ⚔ glyph and its LIGHT_PURPLE colour, and the "Jump Attack" label;
  - Fracture's description, "A falling strike: +50% damage, and it hurls the target back." (K3);
  - Fracture's visual (POOF, `block.bone_block.break`);
  - Fracture's `knockback 2.3` (K2): the level speed of vanilla's Knockback V on a grounded body with no resistance,
    2.700;
  - Fracture throws a resistant mob as far as any other: our push ignores knockback resistance. At resistance 0.5,
    vanilla's Knockback V gives 1.350 and Fracture 2.500.
  - **The seat's assumptions:**
    - any melee swing, hit or miss, restarts the 5 s;
    - short of Strength, a falling hit is a normal hit and nothing is spent;
    - every falling hit with enough Strength casts;
    - the bar shows only while a melee weapon is held;
    - he starts full at login, and Strength is not saved;
    - Fracture still costs 10.
- **GATE-wolf-enchants** (section `## SEAT PLACEHOLDERS AND CC'S CALLS IN THIS GATE`):
  - RW7R2's TELL and `vertical: 1.0`, carried; they are the same two as GATE-rideable-wolf-R's, listed once above.
