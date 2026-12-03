# GATE — RIFTS AND PYLONS (PY1 TO PY6, RF1) (2026-12-03)

> **ONE PLAYER IS ONLINE FOR THIS GATE, SO NO BOOT OF IT READS A RULE THAT NEEDS TWO. UNREAD, each held by a unit test:**
>
> | rule | held by |
> |---|---|
> | an ally sees and uses the owner's pylon (allied AT THE MOMENT OF USE, by the Allegiance port) | `WaypointBookTest.anAllyAtTheMomentOfUseMayUseItAndLeavingRemovesNothing`, `theListIsRiftsFirstThenPylonsEachHeMayUse` |
> | an outsider is refused, uses left or not | `WaypointBookTest.anOutsiderIsRefusedEvenWithUsesLeft`, `aSoloPlayerUsesHisOwnAndNobodyElses` |
> | the Rift used by a second party member | `WaypointBookTest.theRiftAbidesByThePylonRules` |
> | two travellers and one use left: the second is refused and keeps nothing spent | `WaypointBookTest.twoTravellersAndOneUseLeft_theSecondIsRefusedAndKeepsNothing`, `aUseHeldThenReleasedComesBackForTheNextTraveller` |
> | leaving, a kick or a disband removes no pylon | `WaypointBookTest.anAllyAtTheMomentOfUseMayUseItAndLeavingRemovesNothing` |
> | the notices fall at 5 minutes and 1 minute left, once each | `WaypointBookTest.theTwoNoticesFallAtFiveMinutesAndOneMinuteLeftOnce` (PY5's 40-tick staging reaches neither) |
> | an instance's end takes its Rift and no other | `WaypointBookTest.theInstanceEndingTakesTheRiftAndNoOtherInstanceDoes`, `FightRiftSourceTest.anInstanceEndingByAnyRouteTellsTheWaypointsFirst` |
> | a refused Rift arrival spends nothing | `FightRiftSourceTest.theRiftSpendsItsUseOnlyWhenEnterTookHimIn`, `WaypointBookTest.aReleasedUseIsNotSpent` |
> | death and a quit end a channel | `WaypointPaperTest.damageDeathAndQuitAreWired`, `ChannelBookTest.damageDeathAndQuitCancelFromOutside` |
> | a marker is never saved (READ-M1) | `WaypointPaperTest.theMarkerIsNeverSaved`; READ-M1 in `WaypointMarkers`' javadoc |

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves it.** The one gate for the Rifts-and-Pylons stack (the
seat's brief "RIFTS AND PYLONS" of 2026-12-03 and its ruling (b) on the Rift), on #420 `docs/catalogue-merge-notes`:
`feat/waypoint-book` (W1, W3 pure; LIGHT), `feat/pylons` (W2, W3, W5 to W7; FULL), `feat/rift` (W4; FULL) and this
branch, `feat/pylons-gate` (the restore's field, the probe's Rift fields, this gate; LIGHT). **The stack's LIGHT PRs:
`feat/waypoint-book` and `feat/pylons-gate`** (numbers in the PR bodies). The scenario is
`paper/src/main/resources/selftest/GATE-pylons.yml`. **Every prediction below was written before any boot.** No boot
without the seat's approval from origin and Ben's own "ready". The queue, the lint, SAFETY's shape, the one ask, RF1's
order and the parse table are held by `PylonsGateCommandTest`. Every BINDING figure is EXECUTED in
`PylonsGateArithmeticTest` (the fight test package), on the shipped classes and content and on the scenario's own literals
and waits.

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each is named below. **A row binds its NAMED
lines and NAMED ABSENCES of a stated kind.**

**GAME MODE: SURVIVAL**, every row. **Every row is AUTO** (a reading of the server, never of the client) **except the one
ask at the end of PY6**, whose answer is Ben's: how the pylon LOOKS (the frame, its lit and moving face, its size, the name
above it) is the ask's, never the instrument's. The instrument reads that ONE frame and ONE name stand there.

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest pylons
```

- Typed ALONE, as one command. Its setup takes him to the pad.
- **He presses nothing.** Every screen click is the instrument's. At the end of PY6 the run asks him one question in chat,
  standing 3 blocks west of his pylon and facing it; he answers it. Then `/stop`.
- **He is taken into the Dragon Fight's own world once (RF1), WITHOUT the dragon**, for 16 ticks, and brought back to the
  pad by the fight's own leave. Nothing there can hurt him in that time (SAFETY).
- Rows set his level (1), his mana (37 in PY1), empty his inventory, place and remove pylons, and wound him once (15, PY3,
  healed at once). The run's restore puts back his inventory, levels, mana, accessories, builds, time and weather, and
  removes any pylon, Rift or channel of his (`waypoints=`).

**THE GATE'S TOTAL TICKS: 1457 of waits** (setup 40, PY1 46, PY2 354, PY3 98, PY4 354, PY5 88, RF1 426, PY6 51; EXECUTED,
`PylonsGateArithmeticTest.theTotalTicks_1457`), **at most 1457 + 200 = 1657 with every settle** (5 kill steps in the
setup, up to 40 each), the row-start CLEANs not counted, **plus the ask's window, up to 3600 ticks**, ended by his answer.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, y up from his feet. **Every row begins at F, facing east.**
The interior is **x −2 .. 45, z −13 .. 13**, the setup's `preflight: "-2 -13 45 13"`.

| row | where he is put | his pylon | interior? | preflight? |
|---|---|---|---|---|
| PY1, PY5 | F | F | yes | yes |
| PY2, PY4 | F, then F + (20, 0), then sent to F | F | yes | yes |
| PY3 | F, then F + (10, 0), then F + (10.6, 0) | F | yes | yes |
| PY6 | F, then F + (3, 0), then F | F, then F + (3, 0) | yes | yes |
| RF1 | F, then the fight world's C (`entry (0.0, 0.0)`, on its floor), then F (his saved way back) | none; the Rift has no place until he arrives, then C | F: yes. C: **off the pad, by the brief** (the fight world's rules, below) | F: yes. C: not covered |

No reach acts by radius in any row. The setup's `preflight_void: "-28 -28 48 28 -8 8"` is GATE-catalogue's box, kept.

**THE FIGHT WORLD, RF1 (the brief: "restate the landing and SAFETY rules the existing fight gates used for that world").**
- **Landing:** enter's own path puts him at C + `entry_offset_blocks` = C + (0, 0), at C's ground, the generated arena's
  floor top + 1 (READ, `FightFixtures.join`; `ArenaSite`'s centre is `groundY`; `GATE-fight-end` read `arena built … floor
  y 64`, so he stands at y 65 on end stone). The floor is a 56-block disc; he never moves on it.
- **What can hurt him there, READ from the frozen arena gates:** the ring's STRIKE (first at fight tick 40, every 40;
  `GATE-fight-arena` AE3R2 read `STRIKE t=40`; inside the border it is `k=0 … damage=0.000 inside`, AE2R2), a Mage (only
  after `rpg fight land`: none here) and the dragon (`nodragon`: none). **No mob spawns there: `FightWorlds.create` sets
  `SPAWN_MOBS` false (READ).**
- **His time inside: 16 fight ticks** (he arrives 300 + 4 ticks after the click; the row's 320-tick wait ends and he leaves
  in that tick), **so no STRIKE falls at all: 16 < 40** (EXECUTED, `PylonsGateArithmeticTest.rf1_noStrikeFallsWhileHeIsInside`,
  on the shipped `dragon.yml`'s `strike_interval_ticks` and `FightFixtures.END_CHECK_DELAY_TICKS`).

## SAFETY — 15.000 (S-1 TO S-3), EVERY TERM EXECUTED

- **S-1, THE ONE WOUND: PY3's `rpg damage 15`.** EXECUTED, `PylonsGateArithmeticTest.safety_theOneWound_15`: the store's
  player base 100, level 1's max-health bonus 0, `stats.damage(him, 15, him, true)` at defence 0 (naked): **`before=15.000
  after=15.000`**, he reads **85.000/100.000**; healed by the row's next `rpg heal 1000000`. `safety_theSum_is15`: one
  `rpg damage` in the file.
- **S-2: he is wounded only by that execution.** No mob is summoned in any row (`PylonsGateCommandTest.safety_theOneWound_inPy3`).
  **RF1: 0.000** — no STRIKE can fall in his 16 ticks (EXECUTED, above), no dragon, no landing, no mob.
- **S-3: the pad's worst score.** No mob is seeded; nothing priced by a score reaches him.
- **THE SUM: 15.000** (≤ 20.000).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #420 and the four branches, each equal to what the seat diffed;
   CI green on each by `headSha`. `git status --porcelain` prints nothing; `git rev-parse HEAD` equals
   `feat/pylons-gate`'s.
2a. **THE LINE-ENDING SWEEP, BEFORE THE BACKUP:** `./scripts/check-crlf.sh`, its `control:` line and its `CLEAN` line
   quoted. Anything else is a STOP.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-pylons`: `run\world`,
   `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes; his profile's `lifetimeXp`.
5. **The world's saved difficulty, time and weather**, before and after.
6. **Config:** `dev-pack-on-join: true` (the pack carries the marker's models: without it he sees the missing-model cube,
   READ-M2, and the ask cannot be answered). **No `run\rpgfight` folder** and no `dimensions\rpgfight` folder (R0e).
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a), the feed file created before the boot command as the start
   mark; the deployed jar's mtime NEWER than the mark, then `latest.log`'s first-line time, all three recorded BEFORE any
   other line.
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message the moment the last R0 line is read.** His
   first `joined the game` time reported beside R0's.
10. After his `/stop`: the clean-stop lines, no `java` process; the feeder stopped and counted (step 9a); **no
    `dimensions\rpgfight\fight_*` folder left** (RF1's world deleted).

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/pylons-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-pylons-r0b.ps1` **30 `PRESENT`, 0 `ABSENT`; then 4 `ABSENT`, 0
  `PRESENT`; then 4 `PRESENT`** (40 lines). **READ OFFLINE**: see *THE OFFLINE R0b* at the end of this file.
- **The snapshot's lines:** `CAPTURED` and `RESTORED`, no `NOT-RESTORED`. **NEW FIELD: `RESTORED … waypoints=pylon`**
  (PY6's pylon still stands at the run's end; writer `SelfTestRun.end` → `WaypointService.clearFor`, READ: `channel`,
  `pylon`, `rift` comma-joined in that order, or `none`), beside `party=none`.
- **R0c (no content count moves):** every `Loaded …` line as GATE-catalogue read it. **NEW: exactly one `[Rpg] Pylon
  command /pylon registered as [<labels>]`, the labels `pylon` and `rpg:pylon` in either order** (writer `RpgPlugin`'s
  COMMANDS handler); **exactly one `[Rpg] Screen command /rifts registered as [<labels>]`, `rifts` and `rpg:rifts`**;
  **exactly one `[Rpg] WAYPOINT marker sweep at enable removed=0`** (READ-M1: no marker was ever saved). **0** `WARN]:
  [Rpg]`; none of `Refusing`, `Skipping`, `SEVERE`, `Exception`.
- **R0d, RECOUNTED:** exactly one **`[Rpg] Selftest: dev server, 721 scenarios across 79 gates [melee-cell, …, catalogue,
  pylons]`**. 79 gates (`grep -cE '^  - ' index.yml`), 800 top-level keys over their files, 79 setups, so 721. Control:
  GATE-catalogue's 792 + this gate's 8 (its setup, PY1 to PY6, RF1) = 800 (`SelfTestScenariosTest`). Controls: `714
  scenarios` ABSENT, `78 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK:** as GATE-catalogue's R0f, over this gate's table. **PREDICTED:** the control row alone fails to
  parse (`Expected double` … `<--[HERE]`); the 20 wrapped vanilla lines print nothing; our 16 reply from the console as
  console refusals (`Players only.` from `/pylon`, `/rifts`, `/party` and every `/rpg` node; not predicted one by one).
  **Never parsed by a boot: `rifts`, `pylon place`, `pylon remove`, `rpg fight rift nodragon`, `rpg fight rift remove`,
  `rpg waypoint probe`, `rpg waypoint uses pylon 1`, `rpg waypoint ticks pylon 40`, `rpg mana set 37`, and the four `tp`
  forms not read before (`~0.6`, `~10`, `~20`, `~3`, `~-3`).**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (36), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-pylons.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 36 (20 vanilla, 16 of ours; `PylonsGateCommandTest`
asserts the 36; the rows generated from the same list).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 2 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 3 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 4 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 5 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 6 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 7 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 8 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 9 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 10 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 11 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 12 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 13 | `party leave` | `party leave`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 14 | `pylon place` | `pylon place`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 15 | `pylon remove` | `pylon remove`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 16 | `rifts` | `rifts`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 17 | `rpg damage 15` | `rpg damage 15`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 18 | `rpg fight leave` | `rpg fight leave`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 19 | `rpg fight probe` | `rpg fight probe`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 20 | `rpg fight rift nodragon` | `rpg fight rift nodragon`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 21 | `rpg fight rift remove` | `rpg fight rift remove`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 22 | `rpg fight worlds` | `rpg fight worlds`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 23 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 24 | `rpg mana set 37` | `rpg mana set 37`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 25 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 26 | `rpg waypoint probe` | `rpg waypoint probe`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 27 | `rpg waypoint ticks pylon 40` | `rpg waypoint ticks pylon 40`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 28 | `rpg waypoint uses pylon 1` | `rpg waypoint uses pylon 1`, as it is: a player command; its reply is predicted in R0f, only that it carries no parse error |
| 29 | `time set 18000` | `execute if entity @s run time set 18000` |
| 30 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 31 | `tp @s ~-3 ~ ~ -90 0` | `execute if entity @s run tp @s ~-3 ~ ~ -90 0` |
| 32 | `tp @s ~0.6 ~ ~ -90 0` | `execute if entity @s run tp @s ~0.6 ~ ~ -90 0` |
| 33 | `tp @s ~10 ~ ~ -90 0` | `execute if entity @s run tp @s ~10 ~ ~ -90 0` |
| 34 | `tp @s ~20 ~ ~ -90 0` | `execute if entity @s run tp @s ~20 ~ ~ -90 0` |
| 35 | `tp @s ~3 ~ ~ -90 0` | `execute if entity @s run tp @s ~3 ~ ~ -90 0` |
| 36 | `weather clear` | `execute if entity @s run weather clear` |

<!-- PARSE-TABLE-END -->

## THE CLOCK

- **The waypoint tick** (`RpgPlugin`'s `waypointTick`, every tick on the global scheduler): the book's clock, then each
  channel's step. **A channel started at tick C completes at C + 300** (`ChannelBook.CHANNEL_TICKS`), the first step with
  300 elapsed; its countdown is said at C + 20 … C + 280 (14 down to 1). A cancel by a move is read by the first step after
  it: **at the move's tick or the next**. A cancel by damage is synchronous, **in the wound's own tick** (the store's seam).
- **A pylon arrival** completes `teleportAsync` within the pad's loaded chunks; the use is SPENT in its completion,
  scheduled on his own thread (`scheduler.onEntity`): **at C + 300 or C + 301**.
- **A staged closing tick** (`/rpg waypoint ticks pylon 40` at T): gone at **T + 40 exactly** (EXECUTED,
  `PylonsGateArithmeticTest.py5_theTimerFallsInsideTheWait`).
- **The Rift's arrival:** C + 300, then the END world's check `END_CHECK_DELAY_TICKS` = 4 later (enter's own path).
- **A marker** is spawned on the tick AFTER its waypoint is placed or its Rift starts (`ensureSoon`, `onRegion`).

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST pylons <row> START` and its `DONE`. **THE WRITERS, READ:**
- **`WAYPOINT <event> id=<n> kind=<pylon|rift> owner=<name> at=<world x y z, 3 places | none> uses=<u> held=<h>
  ticks_left=<t> instance=<uuid|none> dragon=<bool> tick=<k>`** → `WaypointService.traceLine`, one per book change; the
  events `placed`, `rift_opened`, `rift_started`, `spent`, `staged`, `gone_replaced`, `gone_removed`, `gone_used_up`,
  `gone_expired`, `gone_instance_ended` (a `gone_*` line carries the waypoint as it was).
- **`PYLON placed player= id= mana_before=<3 places> mana_after=<3 places> replaced=<id|none>`** → `WaypointService.place`.
- **`CHANNEL start player= waypoint= kind= at= replaced= tick=`**, **`CHANNEL bar player= text="<the line>" tick=`** (every
  action-bar line, verbatim), **`CHANNEL cancel player= waypoint= why=<MOVED|DAMAGED|…> tick=`**, **`CHANNEL complete
  player= waypoint= kind= held=1 tick=`**, **`CHANNEL sent player= waypoint= to=<world x y z> [instance=<uuid>] tick=`**,
  **`CHANNEL failed … spent=no`** → `WaypointService`.
- **`MARKER spawned id= kind= frame=<uuid> label=<uuid> at=<world x y z> model=rpg:waypoint/<pylon|rift> persistent=false
  tick=`**, **`MARKER removed id= entities=<n> tick=`** → `WaypointMarkers`.
- **`WAYPOINTPROBE player= pylon= uses= ticks_left= at= frames= labels= frames_all= rift= rift_uses= rift_instance=
  rift_dragon= rift_at= rift_frames= rift_labels= channel= mana= tick=`** → `WaypointDevCommand.probe`; frames and labels
  are COUNTED OFF THE WORLD (entities carrying the tag), never off the book.
- **`WAYPOINTDEV <uses|ticks> pylon id= n= done=true tick=`** → `WaypointDevCommand`. **`RIFT open player= dragon=
  reply="<the reply>" tick=`**, **`RIFT remove player= reply= tick=`** → `WaypointService`.
- Chat replies and notices are the instrument's `REPLY` lines. `F` below is his pad stand's x y z.

**NAMED ABSENCES, EVERY ROW:** no `CHANNEL failed` line; no `CHANNEL refused` line; no `WARN]: [Rpg]` line.

### PY1 — PLACING (SURVIVAL)

1. `rpg mana set 37` → `REPLY Mana set to 37.`
2. `pylon place`, in the same tick: **`WAYPOINT placed id=<a> kind=pylon owner=BaronVonYeetus at=world <F> uses=6 held=0
   ticks_left=24000 instance=none dragon=false tick=P`**; **`REPLY BaronVonYeetus deployed a Pylon.`** (the old game's
   notice, to him: he is allied with himself); **`PYLON placed player=BaronVonYeetus id=<a> mana_before=37.000
   mana_after=0.000 replaced=none`**; **`REPLY Pylon placed. It used all your mana.`**
3. **`MARKER spawned id=<a> kind=pylon … at=world <F + (0, 1.2, 0)> model=rpg:waypoint/pylon persistent=false tick=P+1`.**
4. The probe (P + 3): **`pylon=<a> uses=6 ticks_left=23997 at=world <F> frames=1 labels=1 frames_all=1 rift=none
   channel=none`** (EXECUTED, `py1_theProbesFigures`). Its `mana=` is NOT bound (it carries 3 ticks of regeneration).
5. `rifts`, the dump: **`SCREEN RiftsAndPylonsMenu`**; **`SLOT 0 CRYING_OBSIDIAN name=BaronVonYeetus's Pylon lore=[Where:
   world <F's blocks>, Time left: 20:00, Uses left: 6, Click to travel: stand still for 15 s]`**; `SLOT 18` Back, **`SLOT
   21 AMETHYST_CLUSTER name=Place my Pylon here lore=[Uses all your mana., Replaces your Pylon at world <F's blocks>.]`**,
   **`SLOT 23 BARRIER name=Remove my Pylon`**, `SLOT 26` Close.

*If the rule is deleted:* no mana write reads `mana_after=37.000`; a marker not spawned reads `frames=0`.

### PY2 — TRAVEL (SURVIVAL)

1. `pylon place` at F: `WAYPOINT placed id=<b>`, `PYLON placed … replaced=none`, `MARKER spawned id=<b>`.
2. `tp @s ~20 ~ ~ -90 0`; **`SELF … at=<F + (20, 0, 0)>`**.
3. The click: **`CHANNEL start player=BaronVonYeetus waypoint=<b> kind=pylon at=world <F + (20, 0, 0)> replaced=none
   tick=C`** and **`CHANNEL bar … text="Channeling teleport — stand still!" tick=C`**.
4. **Fourteen `CHANNEL bar … text="Teleporting in <n>s — stand still"`**, n = 14 down to 1, at **C + 20, C + 40, … C +
   280** (`ChannelBookTest.theCountdownIsAnnouncedOnceASecond_14Down_to_1`).
5. **`CHANNEL complete player=BaronVonYeetus waypoint=<b> kind=pylon held=1 tick=C+300`**; then, at C + 300 or C + 301:
   **`WAYPOINT spent id=<b> … uses=5 held=0`**, **`CHANNEL bar … text="Teleported to BaronVonYeetus's Pylon"`**,
   **`CHANNEL sent … to=world <F>`**.
6. **`SELF … at=<F>`**; the probe: **`pylon=<b> uses=5 … frames=1 labels=1 frames_all=1 channel=none`**.

**Named absence:** no `CHANNEL cancel` line in the row. *If the channel's end is deleted:* he reads F + (20, 0, 0), uses 6.

### PY3 — IT CANCELS (SURVIVAL; one wound, 15)

1. `pylon place` at F (`id=<c>`); `tp @s ~10 ~ ~ -90 0`.
2. **(a) The move:** the click, `CHANNEL start … waypoint=<c> … at=world <F + (10, 0, 0)> tick=C1`; 20 ticks on, `tp @s
   ~0.6 ~ ~ -90 0` at M; **`CHANNEL bar … text="Teleport cancelled — you moved." tick=t`** and **`CHANNEL cancel
   player=BaronVonYeetus waypoint=<c> why=MOVED tick=t`**, **M ≤ t ≤ M + 1**. **`SELF … at=<F + (10.6, 0, 0)>`**; the
   probe **`uses=6 … channel=none`**.
3. **(b) The wound:** the click, `CHANNEL start … at=world <F + (10.6, 0, 0)> replaced=none tick=C2`; 20 ticks on, `rpg
   damage 15` at D: **`HURT before=15.000 after=15.000 defense=0.000`** (S-1), **`CHANNEL bar … text="Teleport cancelled —
   you took damage." tick=D`**, **`CHANNEL cancel … why=DAMAGED tick=D`**. **`SELF … at=<F + (10.6, 0, 0)>`**; the probe
   **`uses=6 … channel=none`**.

**Named absences:** no `CHANNEL complete`, no `WAYPOINT spent`, no `CHANNEL sent` in the row. *If either cancel is
deleted:* a complete at C + 300 cannot fall (the row ends first), but `channel=` reads the waypoint, not `none`.

### PY4 — THE LAST USE (SURVIVAL)

1. `pylon place` at F (`id=<d>`); `rpg waypoint uses pylon 1`: **`WAYPOINTDEV uses pylon id=<d> n=1 done=true`**,
   **`WAYPOINT staged id=<d> … uses=1 held=0`**.
2. `tp @s ~20 ~ ~ -90 0`; the click; the channel as PY2's (3) to (5) to **`CHANNEL complete … waypoint=<d> … tick=C+300`**.
3. Then, in the arrival: **`WAYPOINT spent id=<d> … uses=0 held=0`**, **`WAYPOINT gone_used_up id=<d> … uses=0`**,
   **`MARKER removed id=<d> entities=2`**, **`REPLY BaronVonYeetus's Pylon has no uses left and has closed.`**, **`CHANNEL
   bar … text="Teleported to BaronVonYeetus's Pylon"`**, **`CHANNEL sent … to=world <F>`**.
4. **`SELF … at=<F>`**; the probe: **`pylon=none uses=none … frames=0 labels=0 frames_all=0`**.

### PY5 — THE TIMER (SURVIVAL)

1. `pylon place` at F (`id=<e>`); `rpg waypoint ticks pylon 40` at T: **`WAYPOINTDEV ticks pylon id=<e> n=40 done=true
   tick=T`**, **`WAYPOINT staged id=<e> … ticks_left=40 … tick=T`**.
2. **`WAYPOINT gone_expired id=<e> … uses=6 held=0 ticks_left=0 … tick=T+40`**, **`MARKER removed id=<e> entities=2
   tick=T+40`**, **`REPLY BaronVonYeetus's Pylon has closed.`**
3. The probe (T + 45): **`pylon=none … frames=0 labels=0 frames_all=0`**.

**Named absences:** no `REPLY … expires in 5 minutes.` and no `… expires in 1 minute.` (staged to 40 left, neither tick
falls). *If the clock is deleted:* `pylon=<e>` at T + 45.

### RF1 — THE RIFT (SURVIVAL; into the fight world without the dragon, 16 ticks)

1. `rpg fight rift remove`: **`RIFT remove … reply="No Rift is open."`**, `REPLY No Rift is open.`
2. `rpg fight rift nodragon`: **`WAYPOINT rift_opened id=<r> kind=rift owner=BaronVonYeetus at=none uses=6 held=0
   ticks_left=24000 instance=none dragon=false`**; **`RIFT open player=BaronVonYeetus dragon=false reply="Rift opened for
   BaronVonYeetus, without the dragon: 6 uses, 20 minutes. The fight begins at the first arrival."`** and its REPLY.
3. **NO INSTANCE RUNS:** `rpg fight probe` → **`REPLY No fight fixture is running.`**; **`FIGHTWORLDS loaded=0 folders=0
   marked=0 you=world`**; the probe **`rift=<r> rift_uses=6 rift_instance=none rift_dragon=false rift_at=none rift_frames=0
   rift_labels=0`**.
4. The dump: **`SLOT 0 END_PORTAL_FRAME name=BaronVonYeetus's Rift lore=[Where: the Dragon Fight (it begins at the first
   arrival), Time left: 20:00, Uses left: 6, Click to travel: stand still for 15 s]`**.
5. The click: `CHANNEL start … waypoint=<r> kind=rift … tick=C`, the 14 countdown bars, **`CHANNEL complete … waypoint=<r>
   kind=rift held=1 tick=C+300`**.
6. **The fight's own entry lines** (enter's path, READ `FightFixtures.enterPath` and `finishEndStart`; as GATE-fight-end
   read them): **`REPLY Preparing an End world for the fight; you enter once vanilla's dragon fight is checked inert.`**
   (C + 300); `FIGHTWORLD end-config …`, `FIGHTWORLD created name=<w> … environment=THE_END`; four ticks later
   **`FIGHTWORLD end-check name=<w> inert=true …`**, `FIGHTWORLD arena built name=<w> …`, **`FIGHT start world=<w> … site=arena`**
   with **no `FIGHT dragon spawned` line**, **`FIGHTWORLD entered player=BaronVonYeetus world=<w> return=world <F, 2 places>
   mode=SURVIVAL`**; then **`WAYPOINT rift_started id=<r> … at=<w> 0.500 65.000 0.500 uses=6 held=1 instance=<i>`**,
   **`WAYPOINT spent id=<r> … uses=5 held=0 … instance=<i>`**, **`CHANNEL bar … text="Teleported to BaronVonYeetus's
   Rift"`**, **`CHANNEL sent … to=<w> 0.500 65.000 0.500 instance=<i>`**, **`REPLY Entered the fight in <w>.`**; and the
   next tick **`MARKER spawned id=<r> kind=rift … at=<w> 0.500 66.200 0.500 model=rpg:waypoint/rift persistent=false`**.
7. He is inside (C + 320): **`FIGHTWORLDS loaded=1 folders=1 marked=1 you=<w>`**; the probe **`rift=<r> rift_uses=5
   rift_instance=<i> rift_dragon=false rift_at=<w> 0.500 65.000 0.500 rift_frames=1 rift_labels=1`**; **`SELF … at=0.50
   65.00 0.50`**.
8. **A SECOND OPEN IS REFUSED:** **`RIFT open … reply="A Dragon Fight is running or being prepared; no Rift opened."`** and
   its REPLY; no second `WAYPOINT rift_opened` line.
9. **The fight's existing leave:** `FIGHTWORLD left player=BaronVonYeetus world=<w> why=leave`, **`FIGHTWORLD returned
   player=BaronVonYeetus to=world <F, 2 places> why=left`**, `REPLY You left the fight.`; the next loop tick **`FIGHT nobody
   inside t=<k> outcome=RUNNING`**, `FIGHT ended reason=nobody-inside-RUNNING`, then (its end, before the world goes)
   **`WAYPOINT gone_instance_ended id=<r> … uses=5 … instance=<i>`**, **`MARKER removed id=<r> entities=2`**, then
   `ARENAPROBE when=end …`, `FIGHTWORLD unloaded`, `deleting`, `deleted`.
10. After 60: **`FIGHTWORLDS loaded=0 folders=0 marked=0 you=world`**; the probe **`rift=none … frames_all=0`**; the dump
    **`SLOT 4 BARRIER name=No Rift or Pylon you can use`**, no `SLOT 0`.

**Named absences:** no `STRIKE` line and no `HURT` line in the row (S-2); no `FIGHT dragon spawned`; no `FIGHT land`.
*If ruling (b)'s door is deleted:* `CHANNEL failed … why=no-door spent=no`, `rift_uses=6`, and he never leaves F.

### PY6 — REPLACING, THEN THE ONE ASK (SURVIVAL)

1. `pylon place` at F: `WAYPOINT placed id=<g>`, `MARKER spawned id=<g> … at=world <F + (0, 1.2, 0)>`.
2. `tp @s ~3 ~ ~ -90 0`; `pylon place`: **`WAYPOINT gone_replaced id=<g>`**, **`MARKER removed id=<g> entities=2`**,
   **`WAYPOINT placed id=<h> … at=world <F + (3, 0, 0)>`**, `REPLY BaronVonYeetus deployed a Pylon.`, **`PYLON placed …
   id=<h> … replaced=<g>`**, **`REPLY Pylon moved here. It used all your mana.`**; then **`MARKER spawned id=<h> … at=world
   <F + (3, 1.2, 0)>`**.
3. The probe: **`pylon=<h> uses=6 … at=world <F + (3, 0, 0)> frames=1 labels=1 frames_all=1`**: **exactly one marker, at the
   new place.**
4. `tp @s ~-3 ~ ~ -90 0`: he stands at F facing east, the pylon 3 blocks in front of him. **THE ONE ASK: "Does the pylon
   look like a small glowing portal?"** (`yesno`, up to 3600 ticks). His answer, verbatim.

## LINES FOR `docs/PLAYTEST.md`

- Open the Nexus and click **Rifts and Pylons** (or type `/rifts`). Place a pylon, walk away, click it in the list and stand
  still for 15 seconds. Try moving, or taking a hit, during the countdown.
- Join a party with someone and check that you each see the other's pylon in the list.
- With the pack off (`dev-pack-on-join: false`), look at a pylon: you should see a stretched purple-and-black cube.

## THE OFFLINE R0b

Run on a jar built by `./mvnw clean package` from this branch's committed head, from the repo root:
`powershell -File docs\gates\GATE-pylons-r0b.ps1 -JarPath paper\target\<the jar>`. That reading is of a jar this boot
does not deploy; the boot's own reading is the R0b.

**READ 2026-12-03, AS PREDICTED,** on the jar `./mvnw clean package -DskipTests` built from `7930d47e` with a clean tree
(`git status --porcelain` printed nothing), `paper\target\rpg-0.1.0-SNAPSHOT.jar`: **40 lines; before `--- absent` 30
`PRESENT`, 0 `ABSENT`; between `--- absent` and `--- controls` 4 `ABSENT`, 0 `PRESENT`; after `--- controls` 4
`PRESENT`.** The counts were taken by PowerShell off the script's own output, split at its two separators. This commit adds
only this paragraph, so the jar of the branch's head carries the same bytes the script reads (the gate document is not in
the jar).

## THE BOOT OF `1133a459`, 2026-12-03 — READ

**FROZEN from the seat's approval of this boot.** Nothing above is edited; below are the readings, each beside its
prediction by row, and the dated notes. Every line was read on this boot's `run/logs/latest.log` (first line 07:24:02).

### THE BOOTER'S CHECKLIST, AS RUN

- **1.** The seat's approval of `1133a45977f9`; Ben's "ready", in his own words, twice (the second after the seat's ruling
  on step 2a's ordering).
- **2.** `git ls-remote --heads origin`: master `4c5b8be9…`, `docs/catalogue-merge-notes` `0cefd96a…`, `feat/waypoint-book`
  `5ad5752d…`, `feat/pylons` `fc7fe1bd…`, `feat/rift` `e321e6dc…`, `feat/pylons-gate` `1133a459…`: each as the seat diffed.
  CI `build`, push and pull_request, **success** on each by its own head SHA. `git status --porcelain`: nothing; `HEAD`
  `1133a45977f9973a8712d191696eae2176b1d853`.
- **2a.** `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still
  flagged; the sweep is not blind`; `swept 2270 files … 70 LF, 2200 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is
  mixed.` **The ordering, as it happened:** the sweep was started just before the backup; the backup folder was created at
  07:17:14; the sweep's verdict was written at 07:22:14 and read before anything after the backup. The seat ruled it sound
  (the sweep reads the repo, the backup copies run data).
- **3.** No JVM: `java.exe` count 0. Backup `rpg-run-backups\2026-12-03-pre-pylons`: `run\world` 194 files, copy 194;
  `run\plugins\Rpg` 240, copy 240. His player file `b6ae27e9-….dat` 6780 bytes; his profile `archetypeId mage`,
  `lifetimeXp 712641`, **no `fightReturn`**.
- **5.** The world's saved state before: `level.dat` `difficulty_settings` `difficulty "normal"`, `locked 0`, `hardcore 0`;
  `world_clocks.dat` sha256 `D8E475E3EEC0978A`; the overworld's `weather.dat` `thundering 0`, `raining 0`,
  `clear_weather_time 42966`.
- **6.** `dev-pack-on-join: true`. No `run\rpgfight`. **`run\world\dimensions\rpgfight` EXISTS, EMPTY** (0 entries, last
  written 2026-11-24): see the dated note.
- **7.** "BOOTING NOW" sent in its own message, with "Ben: do NOT log in until I tell you R0 passed."
- **8.** The start mark (the feed file) 07:22:46; the deployed jar 07:24:00, newer; `latest.log`'s first line 07:24:02,
  newer than the jar. `Done (7.419s)` at 07:24:08 in that log.
- **9.** R0 read; **"R0 PASSED" sent in its own message, at 07:25:13**; his first `joined the game` at **07:30:30**, after it.
- **10.** His `/stop` at 07:32:36; `java.exe` count 0 after; no `NOT-RESTORED` line in the log. **The feeder (9a):** no
  `tail` of CC's own ran; `ps -e | awk '$NF=="/usr/bin/tail"' | wc -l` read **1** before the kill and **0** after.
  `dimensions\rpgfight` again EMPTY (0 entries): **RF1's world folder is not left.**

### R0, READ

- **R0a: AS PREDICTED.** `[Rpg] Build: 1133a459` (07:24:07).
- **R0b: AS PREDICTED.** On the deployed `run\plugins\rpg-0.1.0-SNAPSHOT.jar`: 40 lines; 30 `PRESENT`, 0 `ABSENT`; then 4
  `ABSENT`, 0 `PRESENT`; then 4 `PRESENT`.
- **The snapshot's lines: AS PREDICTED.** `CAPTURED` (07:30:38) and `RESTORED` (07:32:17), **0 `NOT-RESTORED`**;
  `RESTORED … party=none waypoints=pylon drag_tick=false`, with `difficulty=NORMAL time=1000 weather=clear`.
- **R0c: AS PREDICTED.** The `Loaded 13 abilities`, `Mint-on-craft`, `Loaded smithing`, `Convert-on-arrival`, `Loaded 3
  summon(s)`, `Custom recipes`, `Catalogue:` and `Loaded fight 'dragon'` lines each **EQUAL, whole, to the boot of
  `b6f98fc2`'s** (`run/logs/2026-12-03-2.log.gz`). Exactly one each: **`[Rpg] Pylon command /pylon registered as [pylon,
  rpg:pylon]`**, **`[Rpg] Screen command /rifts registered as [rifts, rpg:rifts]`**, **`[Rpg] WAYPOINT marker sweep at
  enable removed=0`**. 0 `WARN]: [Rpg]` in the whole log; 0 `Refusing`, `Skipping`, `SEVERE`, `Exception`.
- **R0d: AS PREDICTED.** `[Rpg] Selftest: dev server, 721 scenarios across 79 gates [melee-cell, …, parties, catalogue,
  pylons]`; `714 scenarios` and `78 gates` ABSENT.
- **R0e: AS PREDICTED.** `FIGHTWORLD sweep path=…\run\world\dimensions\rpgfight folders=0`; no `deleting`, no `orphan`.
- **R0f: AS PREDICTED in what it binds; the brackets' order is a note.** All 39 console lines in the tick 07:24:16. **The
  control alone failed to parse** (`Expected double`, `…dx=5,dy=3,dz=4]<--[HERE]`); no other parse error. The 20 wrapped
  vanilla lines printed nothing. Ours: 15 `Players only.` and one `No player was found` (the 13th of the sorted list, `rpg
  playerxp set @s 1 levels`: the selector parsed and found no player from the console, a run-time reply, not a parse
  error). See the note on the brackets.

### THE ROWS, READ (`SELFTEST pylons <row> START` … `DONE`; F = world 104.500 201.000 −3.500)

- **PY1 (SURVIVAL): AS PREDICTED.** `WAYPOINT placed id=1 … at=world 104.500 201.000 -3.500 uses=6 held=0 ticks_left=24000
  … tick=7878`; `REPLY BaronVonYeetus deployed a Pylon.` [gold]; **`PYLON placed … id=1 mana_before=37.000 mana_after=0.000
  replaced=none`**; `REPLY Pylon placed. It used all your mana.` [green]; **`MARKER spawned id=1 kind=pylon … at=world
  104.500 202.200 -3.500 model=rpg:waypoint/pylon persistent=false tick=7879`** (P+1); the probe at 7881 (P+3) **`pylon=1
  uses=6 ticks_left=23997 at=world 104.500 201.000 -3.500 frames=1 labels=1 frames_all=1 rift=none … channel=none`**. The
  dump: `SCREEN RiftsAndPylonsMenu`; **`SLOT 0 CRYING_OBSIDIAN name="BaronVonYeetus's Pylon" … lore=["Where: world 104 201
  -4"; "Time left: 20:00"; "Uses left: 6"; "Click to travel: stand still for 15 s"]`**; `SLOT 21 AMETHYST_CLUSTER name="Place
  my Pylon here" lore=["Uses all your mana."; "Replaces your Pylon at world 104 201 -4."]`; `SLOT 23 BARRIER name="Remove my
  Pylon"`; SLOT 18 Back; SLOT 26 Close.
- **PY2 (SURVIVAL): AS PREDICTED.** `placed id=2` (7930), `MARKER spawned id=2` (7931); `SELF … at=124.50 201.00 -3.50`; the
  click: **`CHANNEL start … waypoint=2 kind=pylon at=world 124.500 201.000 -3.500 replaced=none tick=7939`** and the
  "Channeling teleport — stand still!" bar at 7939; **fourteen "Teleporting in <n>s — stand still" bars, n 14 to 1, at 7959,
  7979, … 8219** (C+20 … C+280); **`CHANNEL complete … held=1 tick=8239`** (C+300); at **8240** (C+301): **`WAYPOINT spent
  id=2 … uses=5 held=0`**, the "Teleported to BaronVonYeetus's Pylon" bar, **`CHANNEL sent … to=world 104.500 201.000
  -3.500`**; `SELF … at=104.50 201.00 -3.50`; the probe **`pylon=2 uses=5 … frames=1 labels=1 frames_all=1 channel=none`**.
  No `CHANNEL cancel`. Unnamed by the row and expected from its staging: the row-start `pylon remove` took PY1's pylon
  (`MARKER removed id=1 entities=2`, `WAYPOINT gone_removed id=1`, `REPLY Your Pylon was removed.`), as each later row's
  took the one before.
- **PY3 (SURVIVAL; one wound): AS PREDICTED in every named field; the tick clauses are a note.** `placed id=3` (8290).
  (a) **`CHANNEL start … at=world 114.500 201.000 -3.500 … tick=8299`**; **`CHANNEL bar … "Teleport cancelled — you moved."
  tick=8320`**, **`CHANNEL cancel … waypoint=3 why=MOVED tick=8320`**; `SELF … at=115.10 201.00 -3.50`; the probe **`uses=6
  … channel=none`**. (b) **`CHANNEL start … at=world 115.100 201.000 -3.500 … tick=8325`**; **`HURT before=15.000
  after=15.000 defense=0.000 dealer=self dealerType=self`**; **`CHANNEL bar … "Teleport cancelled — you took damage."
  tick=8345`**, **`CHANNEL cancel … why=DAMAGED tick=8345`**; `SELF customHP=85.000/100.000 at=115.10 201.00 -3.50`; the
  probe **`uses=6 … channel=none`**. No `CHANNEL complete`, `WAYPOINT spent` or `CHANNEL sent` in the row.
- **PY4 (SURVIVAL): AS PREDICTED.** `placed id=4` (8394); **`WAYPOINT staged id=4 … uses=1 held=0 … tick=8397`**,
  **`WAYPOINTDEV uses pylon id=4 n=1 done=true tick=8397`**; `CHANNEL start … at=world 124.500 … tick=8403`; fourteen
  countdown bars, 8423 … 8683; **`CHANNEL complete … tick=8703`**; at 8704: **`WAYPOINT spent id=4 … uses=0 held=0`**,
  **`MARKER removed id=4 entities=2`**, **`WAYPOINT gone_used_up id=4 … uses=0`**, the Teleported bar, **`CHANNEL sent …
  to=world 104.500 201.000 -3.500`**; **`REPLY BaronVonYeetus's Pylon has no uses left and has closed.`** [gold]; `SELF …
  at=104.50 201.00 -3.50`; the probe **`pylon=none uses=none … frames=0 labels=0 frames_all=0`**.
- **PY5 (SURVIVAL): AS PREDICTED.** `placed id=5` (8754); **`WAYPOINT staged id=5 … ticks_left=40 … tick=8757`**,
  **`WAYPOINTDEV ticks pylon id=5 n=40 done=true tick=8757`** (T); **`MARKER removed id=5 entities=2 tick=8797`**, **`WAYPOINT
  gone_expired id=5 … uses=6 held=0 ticks_left=0 … tick=8797`** (T+40 exactly); **`REPLY BaronVonYeetus's Pylon has
  closed.`**; the probe at 8802 (T+45) **`pylon=none … frames=0 labels=0 frames_all=0`**. No "expires in" line.
- **RF1 (SURVIVAL): AS PREDICTED, (1) to (10).** (1) `RIFT remove … reply="No Rift is open."`. (2) **`WAYPOINT rift_opened
  id=6 kind=rift owner=BaronVonYeetus at=none uses=6 held=0 ticks_left=24000 instance=none dragon=false tick=8848`**;
  **`RIFT open … dragon=false reply="Rift opened for BaronVonYeetus, without the dragon: 6 uses, 20 minutes. The fight begins
  at the first arrival."`**. (3) **`REPLY No fight fixture is running.`**; **`FIGHTWORLDS loaded=0 folders=0 marked=0
  you=world`**; the probe **`rift=6 rift_uses=6 rift_instance=none rift_dragon=false rift_at=none rift_frames=0
  rift_labels=0`**. (4) **`SLOT 0 END_PORTAL_FRAME name="BaronVonYeetus's Rift" … lore=["Where: the Dragon Fight (it begins at
  the first arrival)"; "Time left: 20:00"; "Uses left: 6"; …]`**. (5) `CHANNEL start … waypoint=6 kind=rift … tick=8851`;
  fourteen countdown bars, 8871 … 9131; **`CHANNEL complete … waypoint=6 kind=rift held=1 tick=9151`**. (6) **`REPLY
  Preparing an End world for the fight; you enter once vanilla's dragon fight is checked inert.`**; `FIGHTWORLD end-config …
  fight_7fbe92fb …`; **`FIGHTWORLD created name=rpgfight_fight_7fbe92fb … environment=THE_END`**; **`FIGHTWORLD end-check
  … inert=true …`**; `FIGHTWORLD arena built … blocks=30615 end_stone=29535 obsidian=1080`; **`FIGHT start
  world=rpgfight_fight_7fbe92fb centre=0.5 65.0 0.5 … site=arena`**, no `FIGHT dragon spawned`; **`FIGHTWORLD entered
  player=BaronVonYeetus world=rpgfight_fight_7fbe92fb return=world 104.50 201.00 -3.50 mode=SURVIVAL`**; at **9155**
  (C+300+4): **`WAYPOINT rift_started id=6 … at=rpgfight_fight_7fbe92fb 0.500 65.000 0.500 uses=6 held=1 …
  instance=ec859aea-…`**, **`WAYPOINT spent id=6 … uses=5 held=0`**, the "Teleported to BaronVonYeetus's Rift" bar,
  **`CHANNEL sent … to=rpgfight_fight_7fbe92fb 0.500 65.000 0.500 instance=ec859aea-…`**; **`REPLY Entered the fight in
  rpgfight_fight_7fbe92fb.`**; **`MARKER spawned id=6 kind=rift … at=rpgfight_fight_7fbe92fb 0.500 66.200 0.500
  model=rpg:waypoint/rift persistent=false tick=9156`**. (7) **`FIGHTWORLDS loaded=1 folders=1 marked=1
  you=rpgfight_fight_7fbe92fb`**; the probe **`rift_uses=5 rift_instance=ec859aea-… rift_at=rpgfight_fight_7fbe92fb 0.500
  65.000 0.500 rift_frames=1 rift_labels=1`**; **`SELF … at=0.50 65.00 0.50`**. (8) **`RIFT open … reply="A Dragon Fight is
  running or being prepared; no Rift opened." tick=9171`**; no second `rift_opened`. (9) `FIGHTWORLD left … why=leave`,
  **`FIGHTWORLD returned … to=world 104.50 201.00 -3.50 why=left`**, `REPLY You left the fight.`; **`FIGHT nobody inside t=17
  outcome=RUNNING`**, `FIGHT ended reason=nobody-inside-RUNNING`, **`MARKER removed id=6 entities=2 tick=9172`**, **`WAYPOINT
  gone_instance_ended id=6 … uses=5 …`**, `ARENAPROBE when=end … crystals=0 dragons=0`, `FIGHTWORLD unloaded`, `deleting`,
  **`deleted … fight_7fbe92fb entries=17`**. (10) **`FIGHTWORLDS loaded=0 folders=0 marked=0 you=world`**; the probe
  **`rift=none … frames_all=0`**; **`SLOT 4 BARRIER name="No Rift or Pylon you can use"`**, no SLOT 0. **Named absences: 0
  `STRIKE`, 0 `HURT`, 0 `FIGHT dragon spawned`, 0 `FIGHT land` in the row.** He was inside from fight tick 0 to 16 (9155 to
  9171), as `PylonsGateArithmeticTest.rf1_noStrikeFallsWhileHeIsInside` executed.
- **PY6 (SURVIVAL): AS PREDICTED.** `placed id=7 … at=world 104.500 …` (9280), `MARKER spawned id=7 … 202.200 …` (9281);
  after `tp ~3`, at 9285: **`MARKER removed id=7 entities=2`**, **`WAYPOINT gone_replaced id=7`**, **`WAYPOINT placed id=8 …
  at=world 107.500 201.000 -3.500`**, `REPLY BaronVonYeetus deployed a Pylon.`, **`PYLON placed … id=8 mana_before=0.250
  mana_after=0.000 replaced=7`**, **`REPLY Pylon moved here. It used all your mana.`**; **`MARKER spawned id=8 … at=world
  107.500 202.200 -3.500 …`** (9286); the probe **`pylon=8 uses=6 ticks_left=23997 at=world 107.500 201.000 -3.500 frames=1
  labels=1 frames_all=1`**: one marker, at the new place.
- **THE ONE ASK (Ben's reading), verbatim:** `ASK 1 question="Does the pylon look like a small glowing portal?" answer="yes but
  it rotates with the player, that's not how ravenguards works" ticks=482`.

### THE NAMED ABSENCES OF EVERY ROW: READ

0 `CHANNEL failed`, 0 `CHANNEL refused`, 0 `WARN]: [Rpg]` in the whole log.

### AFTER THE RUN (the seat's three reports)

- **No marker is left in the world.** The restore took PY6's pylon (`waypoints=pylon`); its removal is the book's
  (`WaypointService.clearFor` → `removePylon` → `changed` → `WaypointMarkers.remove`), untraced because the restore had
  already put tracing back off. **Read off the saved world after the `/stop`:** every region file under `run\world` (143
  files, 38888 chunks) decoded and searched: **`waypoint_marker` in 0 chunks; `minecraft:item_display` 0;
  `minecraft:text_display` 0.** Controls, the same instrument: `DataVersion` 38888, `Entities` 1317, `rpg:` 283 (our own tags
  on saved things are seen).
- **No fight world folder is left:** `run\world\dimensions\rpgfight` holds 0 entries (`deleted … fight_7fbe92fb
  entries=17` at 07:31:47).
- **His FightReturn is cleared:** his profile carries no `fightReturn` after the run, as before it (READ, `FightFixtures.
  returnPlayer` clears it on `leave`); `lifetimeXp 712641` and `archetypeId mage`, unchanged.
- The world's saved state after: `difficulty "normal"`; `world_clocks.dat` sha256 `D8E475E3EEC0978A`, unchanged; `weather.dat`
  `thundering 0`, `raining 0`, `clear_weather_time 34794` (the run's `weather clear` set a new spell; `RESTORED …
  weather=clear`).

### DATED NOTES, 2026-12-03 (CC)

1. **CARRIED STATE 6 WAS WRONG ABOUT AN EMPTY FOLDER.** It said "no `dimensions\rpgfight` folder"; the namespace folder
   exists, EMPTY (0 entries since 2026-11-24), the fight's own (`FightWorlds.namespaceDir`). R0e's `folders=0` counts its
   children and read as predicted. CC's prediction error; nothing was deleted.
2. **PY3's TICK CLAUSES NAME TICKS NO LINE CARRIES.** "M ≤ t ≤ M + 1" binds against M, the `tp`'s tick, and "in the wound's
   own tick" against D; the CMD and HURT lines carry no tick. Against lines that do: t = 8320 = the start's 8299 + 21, and t =
   8345 = the start's 8325 + 20, which the rows' 20-tick waits give (M = 8319, D = 8345 by the waits, not by a line). The
   cancels' facts (why, the bar, no use spent, not sent) read as written. **For the seat to rule.** CC's error in writing
   the clause (gate-rows: a tick bound is written only against a line that carries a tick).
3. **A MARKER'S `removed` LINE PRECEDES ITS WAYPOINT'S `gone_*` LINE in the same tick** (PY2 to PY6, RF1). READ:
   `WaypointService.changed` removes the marker before it writes the trace. No clause bound the order.
4. **R0f's brackets were logged after the replies**, all in the tick 07:24:16: the replies to the 37 lines stand just above
   `PARSECHECK BEGIN`, not between it and END. The `say` lines prove the console was read; the control spoke. A fact about the
   instrument, for the next gate's R0f.
5. **Ben's answer goes against a call of CC's:** the frame turns to face each viewer (`Display.Billboard.VERTICAL`,
   `WaypointMarkers.ensure`); Ben: "that's not how ravenguards works". OPEN FOR BEN AND THE SEAT: a fixed facing (which way)
   instead.

## NOTES AFTER THE MERGE, 2026-12-03 (CC)

### THE SEAT'S RULINGS ON THE BOOT OF `1133a459`

1. **PY1, PY2, PY4, PY5, PY6, RF1: PASS, every clause.**
2. **PY3: PASS.** Note 2 (tick clauses bound to lines that carry no tick) is **a wrong prediction, the game right**, by the
   readings against lines that do carry a tick (the cancels at start + 21 and start + 20, which the file's 20-tick waits
   give) and the executed channel tests. **Closed by the dated note; no new row.** `gate-rows.md` already says a tick
   bound is written only against a line that carries a tick.
3. **Notes 1, 3 and 4:** recorded; no clause bound them; nothing to re-run.
4. **Ben's answer**, verbatim: "yes but it rotates with the player, that's not how ravenguards works". The ask is answered
   yes. **THE FRAME TURNING TO FACE THE VIEWER IS RULED OUT BY BEN.** A fixed facing follows in its own PR (N2).

### THE MERGE RECORD

On Ben's "good to merge" and the seat's approval, 2026-12-03, bottom-up by `.claude/skills/merge-procedure`. The subject
check's control ran first (every STOP case printed STOP; a real title passed). Each PR: its checks read bound to its head;
its subject built inside the repo and printed; `--match-head-commit`; `check-absorbed.sh` after the squash, its verdict
posted in the PR's conversation; the next PR retargeted to master BEFORE its base was deleted; rebased `--onto` master
from the base's ORIGINAL tip, patch ids and tree equal; CI waited on the new head commit itself.

| PR | head squashed | its tree | squash | `check-absorbed.sh` |
|---|---|---|---|---|
| #420 | `0cefd96acf9d` | `eacfe90f0738…` | `9471827063328bef263aea6250dade1877a12296` | `ABSORBED at 94718270…` (control PASS) |
| #421 | `f6b7eb831250` (rebased from `5ad5752d`) | `ad031a210a95…` | `7b3757a22b0a585646dde3d4e2b751871a594e3e` | `ABSORBED at 7b3757a2…` (control PASS) |
| #422 | `b45c29b635be` (from `fc7fe1bd`) | `88ba2836296e…` | `38beb3bd9951b807e7aab93c7bcfb93e7690460e` | `ABSORBED at 38beb3bd…` (control PASS) |
| #423 | `6733befe6934` (from `e321e6dc`) | `cdc13433add8…` | `4cd052d281575595c1a7bb7e1c696bbaab38ccba` | `ABSORBED at 4cd052d2…` (control PASS) |
| #424 | `111c85c64595` (from `c77ea009`; three commits) | `bb08b9c4134e…` | `a813edd3d544fedaa317f9bb6d101811f2aa76f9` | `ABSORBED at a813edd3…` (control PASS) |

- **Master is `a813edd3d544`, tree `bb08b9c4134e091b9b8f6956c7ed9105c2aff547`, equal to the tree the seat named.** Every
  stack branch is deleted on the wire (`git ls-remote --heads origin` empty for each after its delete).
- **#424's subject was given explicitly** (its title says "(NOT RUN)"; the title's own check refused it): "GATE-pylons: PY1
  to PY6 and RF1, booted on 1133a459, every row read as predicted, Ben's answer recorded (#424)".
- **One CI re-run, #424's `push` build on `111c85c6`:** it died fetching Maven itself (`wget: Failed to fetch …
  apache-maven-3.9.9-bin.zip`), before any test ran; its one re-run (attempt 2) passed. Its `pull_request` build passed
  first time.
- **THE SLIP, AND THE STOP AFTER #420** (the seat's ruling: nothing redone). Rule: `verification.md`, *the file passed to
  `-F` or `--body-file` is written by a file tool; no `printf`, `echo` or heredoc anywhere in the chain.* Done instead: #420's
  verdict comment was posted from a file built with `echo` and `sed`. The posted text was read back from the remote and
  is the verdict, whole. CC stopped before the next step and reported; the seat ruled the comment stays. From #421 on,
  every such file was written by the Write tool and read back from the remote after posting (equal but for a trailing
  newline the read adds).

### OWED

- **A TWO-PLAYER GATE** for parties (GATE-parties' list) AND for shared pylons and the Rift: an ally seeing and using the
  owner's pylon, an outsider refused, the Rift used by a second member, two travellers and one use left, a leave or a kick
  removing no pylon, the notices reaching every ally.
- **The seat's request, awaiting Ben's word:** add `paper/**/fight/**` to `gate-tiers.md` list 1 (#423 touched no list-1
  path and was raised to FULL by hand).
- **The fixed facing** (Ben's ruling): N2, on top of this PR.

### OPEN FOR BEN

- The art (the frame, the lit face, the Rift's tint).
- 0 mana placing a pylon (built: any amount, 0 included).
- The Rift's 20 minutes from its OPENING (built) or from the fight's start (his "2. A").
- The 0.5-block movement bound.
- `/rifts` and hub slot 24; the icons (crying obsidian, an end portal frame).
- The missing-model cube a player without the pack sees.
- Every SEAT PLACEHOLDER word (`WaypointWords`; the Rift command's replies; the screen's lines; the notices "has closed"
  and "has no uses left and has closed").

## NOTES AFTER THE MERGE OF #425 AND #426, AND BEN'S RULINGS, 2026-12-03 (CC)

### THE MERGE RECORD OF #425 AND #426

On Ben's "good to merge" and the seat's approval, 2026-12-03, bottom-up by `.claude/skills/merge-procedure`. Read back
from the remote on 2026-12-03 for this note: each PR's head, its merge commit, and the `check-absorbed.sh` verdict posted
in its conversation.

| PR | head squashed | its tree | squash | `check-absorbed.sh` |
|---|---|---|---|---|
| #425 | `65c8717c0569` | `896d9eedec50…` | `170ec952cf3647740ed830ff66e5a2f088a05d5f` | `ABSORBED at 170ec952…` (control PASS) |
| #426 | `df7fef52de63` (rebased `--onto` master from #425's original tip `65c8717c`; patch id and tree equal) | `80be3efa43f7…` | `3bd464004fcb2a650919857774bbd03fdfbf56d2` | `ABSORBED at 3bd46400…` (control PASS) |

- **Master is `3bd464004fcb`, tree `80be3efa43f75777a08f0cd3ab46718d3aa3d2b8`, equal to the tree the seat named.** Both
  branches are gone from the wire: `git ls-remote --heads origin` printed `master` alone on 2026-12-03.
- **One CI re-run, #426's `pull_request` build on `df7fef52`:** it died fetching Maven itself (`wget: Failed to fetch …
  apache-maven-3.9.9-bin.zip`), before any test ran; its one re-run (attempt 2) passed.

### BEN'S WORDS, VERBATIM

The seat asked four things: a pylon's facing (the exact angle, as built, or snapped to a compass direction); "Ranged
Weapon" or "Ranger Weapon" on tooltips; whether to add the fight's code folder to the FULL list; the Rift's 20 minutes
(from when it opens, as built, or from the first entry). Ben:

> "Pylon Facing. Exact angle
> Ranger Weapon
> The rift, from when it opens"

The seat then asked "may I add the fight's code folder to the list of paths that always get a full gate?" Ben: **"sure"**.

The seat told him mage weapons say "Magic Weapon" and would stay so until he said otherwise. Ben: **"Also change it to
Mage Weapon"**.

Then, reversing both: **"I've already sent CC these blocks but i've changed my mine on Ranger and Mage, keep Ranged and
Magic"**.

### CLOSED

1. **A pylon's yaw: EXACT, AS BUILT** (#426: the placer's yaw at the placing, unsnapped). Ben: "Pylon Facing. Exact angle".
2. **The Rift's 20 minutes run FROM ITS OPENING, AS BUILT.** Ben: "The rift, from when it opens". This closes the item
   "The Rift's 20 minutes from its OPENING (built) or from the fight's start" in the list above.
3. **`paper/**/fight/**` IS IN `gate-tiers.md` LIST 1**, added by this PR. Ben: "sure". This closes the OWED item "the
   seat's request, awaiting Ben's word" above.
4. **THE FOOTER'S WORDS: CLOSED AS THEY ARE ON MASTER `3bd464004fcb`** — "Ranged Weapon", "Magic Weapon". His three
   statements, in order: "Ranger Weapon"; "Also change it to Mage Weapon"; "I've already sent CC these blocks but i've
   changed my mine on Ranger and Mage, keep Ranged and Magic". **So nothing changed:** the footer PR was withdrawn by the
   seat before any of it was written (no branch, no commit, no edit to `GearLore.footerNoun`, a test or the golden file).
   The Catalogue's category words (Melee, Ranged, Magic, Summon) therefore already agree with the footers; that is not
   open.

The fixed facing (the OWED item "N2" above) is #426, merged.

### STILL OPEN FOR BEN

- **The Rift's facing** (built: its arrival's yaw, 0, so south; SEAT PLACEHOLDER).
- **The portal's thickness edge-on** (built: a thin dark sliver of about 0.15 x 2.4 blocks).

The other items of the OPEN FOR BEN list above are not touched by this note.
