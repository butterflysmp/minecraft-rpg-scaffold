# GATE — THE PLAYER'S QUIVER, RE-RUN: THE CHAINMAIL SET HELD BEFORE IT IS WORN, AND HIS 11 RE-ASKED (2026-12-07)

**Status: NOT RUN.** Written 2026-12-07 on `quiver/k-gate-r`, before any boot, from the seat's rulings on
GATE-player-quiver's readings ("BRIEF FROM THE SEAT, 2026-12-07: RULINGS ON GATE-player-quiver's READINGS, AND ITS
RE-RUN GATE"). Editable until the seat approves its boot; FROZEN from that approval (`gate-rows.md`). The scenario is
`paper/src/main/resources/selftest/GATE-player-quiver-r.yml`; **Ben types `/rpg selftest player-quiver-r`**.
`GATE-player-quiver.md` stays as history, with its readings and the seat's rulings appended; its scenario stays in the
index.

**Game mode: SURVIVAL**, both rows (his `.dat`'s `playerGameType` is read in carried state 4). **One player online. Typed
alone. ONE ask, in PQ7R. No mob, no shot, no real-hands row. Nothing wounds Ben** (SAFETY: nothing deals damage). **Every
number a row binds is EXECUTED** in `GatePlayerQuiverRNumbersTest` (one test per row, on the shipped content and this
scenario's own steps and waits) or in the test named beside it. **A trace line is predicted only from a READ of the code
that writes it**: the lines and their writers are GATE-player-quiver's `## THE CLOCK (READ)`, unchanged by this branch.

**THE STACK**, each branch on the one before, on #487 (`docs/ammotip-notes`): #488 to #495 (`quiver/a-slingshot-speed` to
`quiver/h-chainmail`), #497 (`quiver/i-wording`), #496 (`quiver/j-gate`), all ACCEPTED as they stand at the seat's list of
2026-12-07, and this branch, `quiver/k-gate-r`: LIGHT (this document, its scenario and index line, tests, one test
comment; no main source).

| row | re-runs | the FULL PR it reads |
|---|---|---|
| **PQ6R** | PQ6, VOID (the instrument failed) | `quiver/h-chainmail` (Player quiver 8: `reload_time_percent`, the set's cut) |
| **PQ7R** | PQ7's ask, VOID | `quiver/e-paper-wiring` (Player quiver 5: his quiver, the stats bar and the Nexus mirror) |

**LIGHT PRs, listed and not rowed:** `quiver/a-slingshot-speed`, `quiver/b-dev-bow`, `quiver/i-wording`, `quiver/j-gate`,
and this branch.

## WHAT THIS GATE DOES NOT RE-READ

- **PQ1 to PQ5 and PQ7's other clauses** read as predicted, or were closed by the seat's ruling, on the boot of `95c910f7`
  (GATE-player-quiver's readings and the seat's rulings, appended there). They are not re-run.
- **His join and his stop are not rows here.** They are read for the seat and bound by nothing (`## FOR THE SEAT`).
- **The rules GATE-player-quiver lists as UNREAD** stay unread, each held by the unit test named in that file's table
  `## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH`.
- **What his client draws:** the AUTO readings are of the server only (`gate-rows.md`, AN AUTO READING). PQ7R's ask is
  the one client reading.

## THE CAUSE OF PQ6's VOID, READ (the seat's K2)

- **`rpg give` places the item by `addItem`, never into his hand.** READ, `RpgCommand` (the give's tail: `if
  (player.getInventory().firstEmpty() == -1)` refuses a full inventory, then `player.getInventory().addItem(item)`).
  READ, javap of `org.bukkit.craftbukkit.inventory.CraftInventory` in `run/versions/26.3/paper-26.3.jar`: `addItem` asks
  `firstPartial` first, then `firstEmpty`; both walk `getStorageContents()` from index 0 and return the first index that
  fits. A minted piece stacks to 1 (`meta.setMaxStackSize(1)`, CLAUDE.md's standing decision), so `firstPartial` finds
  no partial stack, and **the piece lands in the lowest empty storage slot, whatever slot he holds.**
- **`clear_inventory` leaves his held slot where it was.** READ, `SelfTestDrivers.clearInventory`: it calls only
  `inv.setItem(slot, null)` for each slot of `SelfTestStaging.clearPlan`, and logs `STAGE clear_inventory cleared=<n>
  kept=<nexus@k|none>`; it never calls `setHeldItemSlot`.
- **`hold: empty` selects the lowest empty HOTBAR slot.** READ, `SelfTestDrivers.hold`: `case "empty" -> item -> item ==
  null || item.isEmpty()`, then `for (int i = 0; i < 9 && slot < 0; i++)` takes the first match; if that is not the held
  slot it fires `PlayerItemHeldEvent` and calls `setHeldItemSlot`, and it always logs `DRIVE hold
  PlayerItemHeldEvent+setHeldItemSlot <previous>-><slot> item=<id>`. After `clear_inventory` the hotbar's lowest empty
  slot is also the lowest empty storage slot (storage index 0 to 8 IS the hotbar), **so the give lands in the slot
  `hold: empty` just selected: in his hand.**
- **What happened in PQ6, on the boot of `95c910f7`, read from that boot's lines:** PQ5's last hold left him on slot 1
  (`DRIVE hold PlayerItemHeldEvent+setHeldItemSlot 0->1 item=crossbow`); PQ6's `clear_inventory` (`cleared=2
  kept=nexus@8`) left him there; the helmet went to slot 0, so `item replace entity @s armor.head from entity @s
  weapon.mainhand` copied his empty slot 1 (`ARMOR slot=HEAD item=empty`); each later piece found slot 0 taken by the
  helmet and landed in slot 1, his hand, so CHEST, LEGS and FEET were worn. PQ7's `clear_inventory` read `cleared=2`:
  the helmet in slot 0 and PQ6's Bow. **The cause is the one the seat ruled.**
- **This gate's guard against it:** each piece is staged as `GATE-recovery-chronos.yml` stages a worn piece (`hold:
  empty`, the give, `wait: 2`, `probe_held`), and the `HELDID` line naming the piece is PREDICTED before its `item
  replace`. `GatePlayerQuiverRNumbersTest.pq6r_eachPieceIsHeldBeforeItIsWorn` checks this scenario's staging, with the old
  PQ6 as its control (all four pieces flagged). A mutation deleting the boots' `probe_held` reddened it
  (`expected: <[]> but was: <[armor.feet]>`).

## WHAT BEN TYPES

**Nothing, until "R0 PASSED".** Then he logs in, stands on the pad, and types ONE command:
**`/rpg selftest player-quiver-r`**. He watches; nothing asks his hands. **At the end of PQ7R ONE question comes, in gold
chat:** *"Above your hotbar, does the bar read 11/24 while you hold the Bow?"*. He answers in chat, yes or no. When the
run says it is done, he types **`/stop`**, and nothing else.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #487, the eleven accepted branches and `quiver/k-gate-r`,
   each EQUAL to what the seat diffed; CI green on each by its head commit (`gh run list --commit`). `git status
   --porcelain` prints nothing; `git rev-parse HEAD` equals `quiver/k-gate-r`'s.
2a. **`./scripts/check-crlf.sh`**, read whole from a file: its `control:` line and its `CLEAN` line quoted. Anything else
   is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg`, to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`
   named for the boot's date and `-pre-player-quiver-r`, with file and copy counts. **His profile file**
   `run\plugins\Rpg\players\b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`: its bytes, SHA-256 and every field.
   - **PREDICTED: NO `quiver` key** (the after-stop step of the boot of `95c910f7` removed it; a grep for `"quiver"`
     reads 0, and the same grep for `"souls"` reads 1, the control). **If one is there: STOP.**
   - **His `.dat`**, read by the 26.3 server jar's own `NbtIo` from a scratchpad copy: `playerGameType 0`, and his worn
     leggings. **If he wears leggings carrying Expanded Quiver, STOP.** **And his main hand, off hand and four armour
     slots, each read for a `quiver_size_boost` item** (the PDC key `rpg:quiver_size_boost` under the item's
     `PublicBukkitValues`), with the whole tag's count beside them and the controls `rpg:nexus` and `PublicBukkitValues`
     counted on the same tag. **If one is there, STOP**: both rows' `capacity=24` assume no quiver stat from any slot.
     His off hand is read too: PQ6R's `HELDID` lines predict `offhand=empty`, so **an item in his off hand is a STOP.**
   - `run\logs\latest.log` copied to the scratchpad (R0e's reference: the boot of `95c910f7`), its first line and its
     `[Rpg] Build: 95c910f7` line quoted.
5. **THE STAGE: NOTHING.** His profile file is not edited before the boot.
6. The world's saved difficulty, time and weather; config `dev-pack-on-join: true`; no `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
   mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
9. R0 read, R0k included, with 0 players online; **"R0 PASSED" in its own message**; his first `joined the game` time
   beside it.
10. **Ben types `/rpg selftest player-quiver-r`, once**, and watches. He answers PQ7R's one question in chat. Then he
    types `/stop`, and nothing else.
11. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a).
12. **AFTER THE READING, WHATEVER IT READ:** his profile file's `quiver` key (his stop writes one) is REMOVED, and the file
    compared with the backup's field by field. **PREDICTED:** equal but `lastSeenEpochMillis` (every save writes it) and
    the keys his save writes live (`health`, `mana`), each reported with its value.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

*(GATE-player-quiver's R0 as it was read on the boot of `95c910f7`, restated; R0c, R0d's reading, R0e's reference, R0f
and R0k's list are this gate's.)*

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; **no line naming `26.1.2`.**
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; **no line names `2.13.0`.**
- **R0c:** `[Rpg] Build: <sha>`, `quiver/k-gate-r`'s head, shortened; not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** GATE-player-quiver's own script, frozen at `95c910f7` and run unchanged: `powershell -File
  docs/gates/GATE-player-quiver-r0b.ps1` (a FORWARD-slash path) on the DEPLOYED jar. **PREDICTED: the same 20 lines as on
  the boot of `95c910f7`: 13 `PRESENT`, 0 `ABSENT`; then 2 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`.** This branch changes
  none of the files it reads but `index.yml`, whose `- player-quiver` it still holds. **No new script:** this branch
  adds only a scenario, and that scenario's presence in the jar is read by R0f's list and by the run's own `SELFTEST RUN
  START player-quiver-r` line. EXECUTED offline on the jar of this branch's head: recorded in this branch's PR body.
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and
  `Catalogue:` line, timestamps stripped and sorted, `diff`ed against the boot of `95c910f7` (carried state 4).
  **PREDICTED: 12 lines each side, and NO line moves**: this branch changes no content file. EXECUTED in
  `BootCountLinesTest` (unchanged by this branch), which measures the same counts that boot read.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 794 scenarios across 89 gates […, player-quiver,
  player-quiver-r]`: 792 across 88 before it, plus this gate's 2 rows; EXECUTED in
  `SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`, which reads 794, and its gate list, which ends
  `"player-quiver", "player-quiver-r"`.
- **R0g:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO; no
  line beginning `UNVERIFIED Phage swell packet`.
- **R0h, NAMED ABSENCES, read before his join:** **0** `[Rpg]` lines at WARN or above (`WARN]: [Rpg]`, `ERROR]: [Rpg]`,
  `SEVERE`); **0** stack traces naming our package; **0** `legacy`/`unsupported` lines naming `Rpg` or `rpg-0.1.0`, R0f's
  own line excluded; **0** each of `Refusing`, `Skipping`. The filter's control, as on the boot of `95c910f7`: the same
  pattern shape on `/INFO]` lines finds more than 0.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `PROFILE LOADED`, **0** `QUIVER ` lines of any kind (each is written for a player, READ).
- **R0k, THE PARSE CHECK** (booting.md step 5a): EVERY distinct `cmd:` of the scenario, fed to the console as `execute if
  entity @s run <command>`, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, **and one CONTROL row that must
  fail:** `execute if entity @s run kill @e[type=minecraft:item,x=~-1]`. **PREDICTED, by COUNT:** both `[Server]` lines;
  **exactly ONE parse reply in the whole log after `Done`**, the control's (`Expected double`,
  `…ft:item,x=~-1]<--[HERE]`); no other reply. *(The count binds, not the order: on the boots of `199d9ae1` and
  `95c910f7` the control's reply was logged just before the BEGIN line.)* **The 28 commands** (36 `cmd:` lines, 28
  distinct, counted off the file; every one is also a command of GATE-player-quiver's scenario, and the boot of
  `95c910f7` parsed all 43 of those): `gamerule spawn_mobs false`; `gamerule spawn_phantoms false`; `give @s
  minecraft:arrow 24`; `item replace entity @s armor.chest from entity @s weapon.mainhand`; `item replace entity @s
  armor.chest with minecraft:air`; `item replace entity @s armor.feet from entity @s weapon.mainhand`; `item replace
  entity @s armor.feet with minecraft:air`; `item replace entity @s armor.head from entity @s weapon.mainhand`; `item
  replace entity @s armor.head with minecraft:air`; `item replace entity @s armor.legs from entity @s weapon.mainhand`;
  `item replace entity @s armor.legs with minecraft:air`; `item replace entity @s weapon.mainhand with minecraft:air`;
  `kill @e[tag=selftest,distance=..64]`; `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]`; `kill
  @e[type=minecraft:skeleton,distance=..64,tag=!selftest]`; `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]`;
  `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]`; `rpg give bow`; `rpg give chainmail_boots`; `rpg give
  chainmail_chestplate`; `rpg give chainmail_helmet`; `rpg give chainmail_leggings`; `rpg heal 1000000`; `rpg playerxp
  set @s 1 levels`; `rpg rounds 0`; `rpg rounds 11`; `time set 18000`; `tp @s ~ ~ ~ -90 0`.
- **If R0 fails, STOP. No other reading is readable.**

## THE PAD, THE COORDINATES, SAFETY

- Every row stands him at the pad's own stand (the setup's `pad:` and `preflight: "-2 -12 24 12"`). PQ6R turns him east in
  place (`tp @s ~ ~ ~ -90 0`). **The stand: inside the preflighted box and the pad interior, yes.** No other coordinate.
- **No mob is summoned, nothing is shot, nothing acts on a body by radius, nothing deals damage.** The setup's `kill`
  lines clear the pad of mobs. Night (`time set 18000`).
- The trace is on (`trace: on`, the setup's), so `RELOAD` and `QUIVER reload|reloaded` are written.

## THE ROWS

**Lines** are READ from the code that writes them: `SelfTestDrivers` (`STAGE clear_inventory cleared=<n> kept=nexus@<k>`;
`DRIVE hold PlayerItemHeldEvent+setHeldItemSlot <from>-><to> item=<id>`; `HELDID slot=<n> item=<id> offhand=<id>`, the
`probe_held` line; `ARMOR slot=<SLOT> item=<id> damage=<d> max=<m> broken=<b>`, the `probe_armor` line; `DRIVE reload
held=<id>`; `ITEMS material= count= gear= slots=[…] nexus=`, the `probe_items` line); `RpgCommand` (`Given <name>`; the
`rpg rounds` reply `Quiver: <count>/<capacity> (yours, holding <id>)`); `ReloadTime.line` (`RELOAD …`); `Quivers` and
`PlayerQuivers` (`QUIVER reload|reloaded …`, GATE-player-quiver's `## THE CLOCK (READ)`); `StatsBarSystem` (the
action-bar line, logged as `REPLY actionbar "…"`, whose arrow field is `➹ <rounds>/<capacity>` with a quiver weapon held);
`SelfTestAsk`. **`<k>`** is read off each row's own `STAGE clear_inventory` line. **`<j>`** is the lowest hotbar slot that
is not `<k>`: `0` when `<k>` is 8 (his profile's `nexusSlot` was 8 on the boot of `95c910f7`). **No row presses a
weapon**, so no cooldown is owed; the reload is a driven reload, not a press. **Each row sets his count itself**, and PQ6R's
wait lets its reload mature inside it, so no row reads a reload another row began.

### PQ6R — THE FULL CHAINMAIL SET ON THE BOW, EACH PIECE HELD BEFORE IT IS WORN: AUTHORED 60, RESOLVED 30

**Staging:** `clear_inventory`, `clear_state`, his accessories cleared, class `ranger` (PQ6 ran with class `ranger`, set
by PQ2's `STAGE class found=mage set=ranger`), his four armour slots set to air; then for each piece in turn: `hold:
empty`, `rpg give <piece>`, `wait: 2`, `probe_held`, the `item replace … from entity @s weapon.mainhand`, his main hand set
to air, `wait: 2`; then `probe_armor`; the Bow given and held; `rpg rounds 0`; 24 plain arrows; `tp @s ~ ~ ~ -90 0`;
`reload`; **`wait: 70`**; `probe_held`; the four armour slots set to air.

Predicted, in order:
1. `STAGE clear_inventory cleared=<n> kept=nexus@<k>` (`<n>` not bound); `STAGE class … set=ranger … ok=true`.
2. **For each piece, in the order helmet, chestplate, leggings, boots** (`<piece>` = `chainmail_helmet`,
   `chainmail_chestplate`, `chainmail_leggings`, `chainmail_boots`):
   - `DRIVE hold PlayerItemHeldEvent+setHeldItemSlot <h>-><j> item=empty` (for the helmet, `<h>` is his held slot at
     the run's start, not bound; for each later piece, `<j>-><j>`);
   - `Given Chainmail Helmet` (`… Chestplate`, `… Leggings`, `… Boots`);
   - **`HELDID slot=<j> item=<piece> offhand=empty`, BEFORE that piece's `CMD /item replace entity @s armor.<slot> from
     entity @s weapon.mainhand` line.** The piece is read in his hand in the row, not found missing afterwards.
     *(`GatePlayerQuiverRNumbersTest.pq6r_eachPieceIsHeldBeforeItIsWorn`.)*
3. **`ARMOR slot=HEAD item=chainmail_helmet`, `ARMOR slot=CHEST item=chainmail_chestplate`, `ARMOR slot=LEGS
   item=chainmail_leggings`, `ARMOR slot=FEET item=chainmail_boots`**, each with `broken=false`. (`damage` and `max` are
   not bound; on the boot of `95c910f7` the three worn pieces read `damage=0` and `max=240`, `225` and `195`.)
4. `Given Bow`; `DRIVE hold PlayerItemHeldEvent+setHeldItemSlot <j>-><j> item=bow`; the reply **`Quiver: 0/24 (yours,
   holding bow)`**; `Gave 24 [Arrow] to BaronVonYeetus`.
5. `DRIVE reload held=bow`, then at its tick `s`: **`RELOAD player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 weapon=bow
   authored=60 resolved=30 start=<s> completesAt=<s+30>`**, then **`QUIVER reload player=BaronVonYeetus weapon=bow count=0
   pending=24 capacity=24 tick=<s> completesAt=<s+30>`**.
6. **Exactly one `QUIVER reloaded player=BaronVonYeetus count=24 capacity=24 tick=<t>`, with `s+30 ≤ t ≤ s+39`, inside
   this row** (between its START and its DONE).
7. `HELDID slot=<j> item=bow offhand=empty`.

*(`GatePlayerQuiverRNumbersTest.pq6r_theCutAndTheWait`: the Bow's authored 60; the set's `reload_time_percent 50`;
`ReloadTime.resolve(60, 0, 50)` = 30; 24 asked of 0 of 24; the row's wait after the reload, read off the scenario, is
70, which is ≥ 30 + 9 and > 60 + 9; its control, the old PQ6's 40, is not past 69.)*

**THE WAIT IS 70 SO THE VOID CANNOT RECUR:** an UNCUT reload (60) is read by `s+69` at the latest (GATE-player-quiver's
`## THE CLOCK (READ)`: `completesAt ≤ t ≤ completesAt + 9`), so even then its `QUIVER reloaded` lands inside PQ6R and
nothing is in flight when PQ7R begins. A mutation setting the wait to 40 reddened the test (`expected: <70> but was:
<40>`).

**If the rule is deleted:** with PR 8 reverted (no cut), `resolved=60`, `completesAt=<s+60>`, and the `QUIVER reloaded`
at `s+60 ≤ t ≤ s+69`, still inside this row. **If the staging failed again:** a `HELDID … item=empty` line, or one naming
another item, BEFORE the `item replace` of the piece it was for.

### PQ7R — HIS COUNT SET TO 11, THE MIRROR, AND THE ONE ASK

**Staging:** `clear_inventory`, `clear_state`; the Bow given, `wait: 2`, held, `wait: 10`; `rpg rounds 11`; `wait: 20`;
`probe_items: arrow`; THE ASK.

Predicted, in order:
1. `STAGE clear_inventory cleared=<n> kept=nexus@<k>`; `Given Bow`; `DRIVE hold … item=bow`.
2. The reply **`Quiver: 11/24 (yours, holding bow)`**.
3. **`ITEMS material=arrow count=11 gear=0 slots=[<k>:11] nexus=11`**: the Nexus mirror shows his 11 (the fields the old
   PQ7 named).
4. **Every `REPLY actionbar` line from the `Quiver: 11/24` reply to the `ASK` line carries the arrow field `➹ 11/24`**, and
   at least one is logged (the bar draws every 10 ticks with a bow held, and the row waits 20). The other fields of the
   line are not bound.
5. **NAMED ABSENCES, from the row's START to its DONE: no `QUIVER reload ` line, and no `QUIVER reloaded` line.**
6. **THE ASK:** `ASK 1 question="Above your hotbar, does the bar read 11/24 while you hold the Bow?" answer=<his>
   ticks=<n>`. **AUTO-PARTIAL:** its AUTO half is lines 2 to 5; its Ben half is his answer, predicted **yes**, quoted
   verbatim with his chat line.

*(`GatePlayerQuiverRNumbersTest.pq7r_elevenWithNothingInFlight`: after a matured reload, `set(11, 24)` reads 11 with 0
pending, still 11 ten thousand ticks later, and the mirror is `Arrows(11)`; its control, the same set with a reload in
flight, reads 24 at that reload's maturity. The seat's ruling on PQ7.1 is executed at the boot's own ticks in
`pq7_theSeatsRuling_theRunningReloadWins`.)*

**If the rule is deleted:** with the mirror gone, `count=0 … slots=[] nexus=0` (GATE-player-quiver's PQ7 control). With a
reload in flight (PQ6's void), line 3 reads 24 and line 5 sees a `QUIVER reloaded`.

## FOR THE SEAT, NOT A ROW (reported as read, bound by nothing)

- **His seed line at the join.** His profile holds no `quiver` key (carried state 4), and an absent key reads 0 (READ,
  `PlayerProfile.quiver`: "ABSENT, OR BELOW 0, READS AS 0"), so the first read after his profile loads would log `QUIVER
  seed player=BaronVonYeetus saved=0 count=0 capacity=24 tick=<t>`. Reported as read, not bound.
- **His `QUIVER save` line and his file at the stop.** After PQ7R his count is 11 with nothing pending, so the save would
  read `count=11 pending=0 saved=11` and his file `"quiver": 11`. Reported as read, not bound. The run's restore does not
  put his quiver back (GATE-player-quiver's FINDING, OWED by the seat's ruling). After the stop the key is removed and
  the file compared with the backup's (carried state 12).
- **R0d reuses GATE-player-quiver's frozen script, run and never edited**, rather than adding a script: see R0d.

### OWED TOOLING, RECORDED AND NOT BUILT HERE (the seat's K5)

- **(a) A lint for `item replace … from entity @s weapon.mainhand` not preceded in its row by a held probe of the
  piece.** PQ6's void passed every lint and every unit test. `GatePlayerQuiverRNumbersTest.pq6r_eachPieceIsHeldBeforeItIsWorn`
  is THIS GATE'S OWN check, scoped to PQ6R and to the old PQ6 as its control; it is not the general lint, which would
  belong in `ScenarioLint` and would read every shipped scenario.
- **(b) `/rpg rounds` keeps a running reload on both stores, so a staged count can be overwritten by a reload in
  flight.** READ, his quiver: `PlayerQuiver.set` keeps `startedAt`, `completesAt` and `pending` ("A running reload is
  kept"), and the next read settles the reload on top of the set count (`Quiver.reload`, clamped). READ, a crossbow's
  magazine: `RpgCommand.setRounds` writes the held item through `QuiverItems.setLoaded`, which sets only the
  `quiverLoaded` and `quiverCapacity` keys and leaves `quiverReloadStartedAt`, `quiverReloadCompletesAt` and
  `quiverReloadPending` as they were. That the item's running reload then settles over the set count is INFERRED from
  its reload keys surviving the write; the item's settle is not READ here. On the boot of `95c910f7` it turned
  PQ7's staged 11 into 24. This gate avoids it by its wait (PQ6R) rather than by any change to the command.

---

## READINGS — THE BOOT OF `3be61db9`, 2026-12-08 (appended; nothing above is edited)

Booted on the seat's approval of 2026-12-07 ("BOOT APPROVAL FROM THE SEAT, 2026-12-07: GATE-player-quiver-R ON
quiver/k-gate-r", the heads it diffed ending `quiver/k-gate-r 3be61db991ac`) and Ben's own "ready". The gate was frozen at
`3be61db9` from that approval. Each clause below is set against its prediction: **as predicted**, **differs** (both
quoted), or **void** (why). No clause is ruled here.

### THE BOOT, TICKED (`booting.md` and the CARRIED STATE above)

1. The seat's approval from origin; Ben's "ready", in his own words.
2. **The heads,** `git ls-remote --heads origin` at 23:48:41, all 13 refs EQUAL to the seat's list by `diff` (master
   `f1a4fce0`, #487 `d43bce2d`, `quiver/a` to `quiver/j` as listed, `quiver/k-gate-r` `3be61db9`). CI by head commit
   (`gh run list --commit`): `pull_request=success push=success` on each of the twelve branches, `push=success` on
   master. `git status --porcelain`: 0 lines; `git rev-parse HEAD`: `3be61db991acfcfa4138ab5ab0f5c0cb8058c973`.
2a. `./scripts/check-crlf.sh`, read from its file: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary
   fixture skipped, a mixed text fixture still flagged; the sweep is not blind`; `swept 2433 files … 74 LF, 2359 CRLF, 0
   MIXED`; `CLEAN -- no file in the sweep is mixed.`
3. **No JVM:** `java.exe count=0` (the same count on `explorer.exe`: 1, the control), 23:54:22.
4. **The backup,** a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-07-pre-player-quiver-r`: `world` 194
   files copied of 194 (207183279 bytes each side); `plugins\Rpg` 254 of 254 (1172384 bytes each side); `diff -rq`
   identical. **His profile file:** 386 bytes, SHA-256
   `9aaaa99fc1d226fe6fcb472ec09c0c3b25f7f8c23150d1922829174e56e56fe7`, 17 lines; `schemaVersion 5`, `archetypeId mage`,
   `elementId fire`, `level 1`, `experience 0`, `unlockedAbilities []`, `lastSeenEpochMillis 1796700309638`, `nexusSlot 8`,
   `lifetimeXp 13`, `starEnabled true`, `vaultMigrated true`, `stoneEnabled true`, `souls 0`, `health 100.0`, `mana
   100.0`. **`"quiver"` count 0 (the control `"souls"`: 1): NO quiver key, as predicted.** **His `.dat`**, by the 26.3
   server jar's `NbtIo` from a scratchpad copy equal (`cmp`) to the live file and the backup's: `playerGameType=0`;
   `equipment=null` (no armour, so no leggings; nothing in his off hand); `SelectedItemSlot=0`, slot 0 empty;
   `quiver_size_boost` 0 in the six slots and 0 in the whole tag; controls `rpg:nexus` 1, `PublicBukkitValues` 13. **No
   STOP.** The previous `latest.log` copied: first line `[22:21:07] [ServerMain/INFO]: [bootstrap] Running Java 26 …`;
   `[22:21:13] [Server thread/INFO]: [Rpg] Build: 95c910f7`.
5. **The stage: nothing.** His profile file was not edited before the boot.
6. `difficulty_settings={difficulty:"normal",hardcore:0b,locked:0b}`; the overworld clock `total_ticks:25000L`; weather
   `raining:0b`, `thundering:0b`, `clear_weather_time:15260`; `config.yml` line 12 `dev-pack-on-join: true`;
   `run\rpgfight`: no such directory. *(The first weather read named the wrong path and printed the scratchpad's copy from
   the previous boot; it was discarded, and the overworld's own `weather.dat` and `world_clocks.dat` were copied fresh,
   `cmp` equal to the live files, and read.)*
7. **"BOOTING NOW"** sent in its own message, with "Ben: do NOT log in until I tell you R0 passed."; Ben answered "ok"
   before the boot command was sent.
8. **The boot,** `tail -n +1 -f <feed> | ./scripts/dev-server.sh --refresh-content`. **The three times:** start mark (the
   feed file) `00:02:35.637`; deployed jar `00:03:44.918` (3,632,735 bytes), NEWER than the mark; `latest.log`'s first
   line `[00:03:45] [ServerMain/INFO]: [bootstrap] Running Java 26 …`, after the jar. `Done (6.155s)!` at `00:03:51`, in
   that log.
9. R0 read whole with 0 players (below); the last R0 line read at **00:04:19**, `joined the game` count 0 at that read;
   **"R0 PASSED" sent in its own message.** His first `joined the game`: **00:15:52**, after it.
10. Ben typed `/rpg selftest player-quiver-r` once (00:16:02), answered the one question, and typed `/stop` (00:16:23).
11. After his `/stop`: the clean-stop lines (below); `java.exe count=0` (00:16:39); the booter ran no `tail` of his own,
    so the count is the feeder's alone: **1 before the kill, 0 after**. The boot command exited 0.
12. His file's `quiver` key removed, and the file compared (below).

### R0 — AS PREDICTED, EVERY LINE

- **R0a:** the Paper line, 1, word for word; lines naming `26.1.2`: 0.
- **R0b:** `[00:03:49] [Server thread/INFO]: [packetevents] Loading server plugin packetevents v2.14.0`; lines naming
  `2.13.0`: 0.
- **R0c:** `[00:03:50] [Server thread/INFO]: [Rpg] Build: 3be61db9`: the head, not `-dirty`, not `unknown`.
- **R0d,** `powershell -File docs/gates/GATE-player-quiver-r0b.ps1`, unedited, on the DEPLOYED
  `run\plugins\rpg-0.1.0-SNAPSHOT.jar`: **13 `PRESENT`, 0 `ABSENT`; then 2 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`; 20
  lines.**
- **R0e:** the content-count lines, timestamps stripped and sorted, against the boot of `95c910f7`: **12 each side, `diff`
  empty: no line moves.**
- **R0f:** `Selftest: dev server, 794 scenarios across 89 gates`, its list ending `player-quiver, player-quiver-r]`: 1.
- **R0g:** the Phage line word for word, at INFO: 1; `UNVERIFIED Phage swell packet`: 0.
- **R0h:** `WARN]: [Rpg]` 0; `ERROR]: [Rpg]` 0; `SEVERE` 0; `Refusing` 0; `Skipping` 0; stack traces naming our package
  (`at io.github.butterflysmp`) 0; `legacy`/`unsupported` naming `Rpg` or `rpg-0.1.0` (R0f's line excluded) 0. Any
  `/WARN]` or `/ERROR]` line of any source before his join: 0 (the control, `/INFO]`: 85).
- **R0i:** `[Rpg] FIGHTWORLD sweep path=…\run\world\dimensions\rpgfight folders=0`; `deleting` 0, `orphan` 0.
- **R0j,** before his join: `PROFILE LOADED` 0, `QUIVER ` 0.
- **R0k:** the 28 commands fed as `execute if entity @s run <command>`, then the control, bracketed (31 lines). Every
  line of the log after `Done`, read whole: `System chat: Expected double` / `...ft:item,x=~-1]<--[HERE]` (the control's),
  `[Not Secure] [Server] PARSECHECK BEGIN`, `[Not Secure] [Server] PARSECHECK END`, all at 00:03:59, and nothing else.
  **Both `[Server]` lines; exactly ONE parse reply, the control's.** (The reply again stands before BEGIN; the count
  binds.)

### THE ROWS

`[00:16:02] [Rpg] SELFTEST RUN START player-quiver-r rows=2 selftest=3be61db9 player=b6ae27e9-…`; setup `DONE ticks=48`.

**PQ6R** (START log line 158, 00:16:04; DONE `ticks=111`, line 281, 00:16:10):

1. `STAGE clear_inventory cleared=15 kept=nexus@8` (so `<k>` = 8, `<j>` = 0); `STAGE class found=mage set=ranger
   element=fire ok=true`. **As predicted.**
2. **Each piece held, and read in his hand, BEFORE its `item replace`: AS PREDICTED, all four.**
   - `DRIVE hold PlayerItemHeldEvent+setHeldItemSlot 0->0 item=empty` (`<h>` = 0); `Given Chainmail Helmet`;
     **`HELDID slot=0 item=chainmail_helmet offhand=empty`**; then `CMD /item replace entity @s armor.head from entity @s
     weapon.mainhand`.
   - `DRIVE hold … 0->0 item=empty`; `Given Chainmail Chestplate`; **`HELDID slot=0 item=chainmail_chestplate
     offhand=empty`**; then `CMD /item replace entity @s armor.chest from …`.
   - `DRIVE hold … 0->0 item=empty`; `Given Chainmail Leggings`; **`HELDID slot=0 item=chainmail_leggings
     offhand=empty`**; then `CMD /item replace entity @s armor.legs from …`.
   - `DRIVE hold … 0->0 item=empty`; `Given Chainmail Boots`; **`HELDID slot=0 item=chainmail_boots offhand=empty`**;
     then `CMD /item replace entity @s armor.feet from …`.
3. **`probe_armor`: AS PREDICTED.** `ARMOR slot=HEAD item=chainmail_helmet damage=0 max=165 broken=false`; `ARMOR
   slot=CHEST item=chainmail_chestplate damage=0 max=240 broken=false`; `ARMOR slot=LEGS item=chainmail_leggings damage=0
   max=225 broken=false`; `ARMOR slot=FEET item=chainmail_boots damage=0 max=195 broken=false`.
4. `Given Bow`; `DRIVE hold PlayerItemHeldEvent+setHeldItemSlot 0->0 item=bow`; **`REPLY "Quiver: 0/24 (yours, holding
   bow)"`**; `Gave 24 [Arrow] to BaronVonYeetus`. **As predicted.**
5. `DRIVE reload held=bow`; **`RELOAD player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 weapon=bow authored=60 resolved=30
   start=14707 completesAt=14737`**; **`QUIVER reload player=BaronVonYeetus weapon=bow count=0 pending=24 capacity=24
   tick=14707 completesAt=14737`**. **As predicted:** `s` = 14707, `completesAt` = s+30.
6. **Exactly one `QUIVER reloaded player=BaronVonYeetus count=24 capacity=24 tick=14737`** (00:16:08), inside the row:
   `t` = s+30. **As predicted.** (`QUIVER reload` lines in the row, counting both kinds: 2, the reload and its maturity.)
7. `HELDID slot=0 item=bow offhand=empty`. **As predicted.**

**PQ7R** (START line 282, 00:16:10; DONE `ticks=148`, line 335, 00:16:17):

1. `STAGE clear_inventory cleared=1 kept=nexus@8` (`<k>` = 8); `Given Bow`; `DRIVE hold
   PlayerItemHeldEvent+setHeldItemSlot 0->0 item=bow`. **As predicted.**
2. **`REPLY "Quiver: 11/24 (yours, holding bow)"`** (00:16:12). **As predicted.**
3. **`ITEMS material=arrow count=11 gear=0 slots=[8:11] nexus=11`.** **As predicted.**
4. **The action bar, every `REPLY actionbar` line from the `Quiver: 11/24` reply to the `ASK` line: AS PREDICTED**, two,
   both `"❤ 100/100    ➹ 11/24    ✦ 100/100" [red, aqua, blue]` (00:16:12), at least one, none with another arrow field.
   After the `ASK` line, to DONE, eleven more, each the same `"❤ 100/100    ➹ 11/24    ✦ 100/100"`. *(Before the
   reply, inside the row: two lines reading `➹ 24/24`, at 00:16:10 and 00:16:11: PQ6R's matured 24, before the set. Not
   bound.)*
5. **NAMED ABSENCES: AS PREDICTED.** From START to DONE: `QUIVER reload ` 0, `QUIVER reloaded` 0 (the same count over
   PQ6R reads 2, the control).
6. **THE ASK:** `ASK 1 question="Above your hotbar, does the bar read 11/24 while you hold the Bow?" answer="yes"
   ticks=110`. **The AUTO half (lines 2 to 5): as predicted.** **Ben's answer, verbatim, from chat:** `[00:16:17] [Async
   Chat Thread - #1/INFO]: <BaronVonYeetus> yes`. **Predicted yes; read yes.** He said nothing else in chat.

Also inside PQ7R, bound by nothing: 20 `MOBREMOVE <uuid>` lines at 00:16:12; the run's `RESTORED` line reads
`mobsRemoved=0`. Not read further.

`SELFTEST RUN FINISHED`, 00:16:17. **He did not play after DONE:** his `/stop` came at 00:16:23.

### LINES AT WARN OR ABOVE

**0** in the whole log (`/WARN]`, `/ERROR]`: 0; `SEVERE`: 0; the control, `/INFO]`: 379).

### FOR THE SEAT, BOUND BY NOTHING (as read)

- **His seed line:** `[00:16:06] [Rpg] QUIVER seed player=BaronVonYeetus saved=0 count=0 capacity=24 tick=14691`, at
  PQ6R's `rpg give bow` (one line in the whole log). `PROFILE LOADED player=b6ae27e9-… health=100.000` at 00:15:52 (1).
- **His save line:** `[00:16:23] [Rpg] QUIVER save player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 at=stop count=11 pending=0
  saved=11`, after `Stopping server` (one line in the whole log).
- **His file's key:** after the stop (402 bytes, 00:16:23), `"quiver": 11`.

### THE STOP AND THE FILE COMPARISON

- **The clean stop:** `Stopping server`; `Disabling Rpg v0.1.0-SNAPSHOT`; the `QUIVER save` line above; `HEALTH SAVE …
  state=live current=100.000 writes=100.000`; `MANA SAVE … state=live current=100.000 writes=100.000`; `Disabling
  packetevents v2.14.0`; `Saving players`; `Saving worlds`; the three dimensions' `Saved … chunks` and `Halted I/O
  scheduler` lines; `All RegionFile I/O tasks to complete`; the last line `[MoonriseCommon] Awaiting termination of I/O
  pool for up to 60s...` (00:16:24). `java.exe` after: 0.
- **Carried state 12:** the `quiver` key (`11`) REMOVED (one substitution; `"quiver"` count 0 after, `"mana"` 1, the
  control; 386 bytes). `diff` against the backup's copy: **one line, `lastSeenEpochMillis` `1796700309638` →
  `1796706983852`**; `health 100.0` and `mana 100.0` equal to the backup's. **As predicted.**
- **A file of the booter's, found and removed:** after the boot, `git status --porcelain` read one line, `?? logs/`: an
  empty `logs/latest.log` (0 bytes, 23:54:42) written into the repo root by the `.dat` reader's own log4j, run from there
  with the server jar on its classpath (carried state 4). It postdates the tree check of 23:48:41 and predates the boot;
  R0c read `Build: 3be61db9`, not `-dirty`. Removed; `git status --porcelain` then 0 lines.

### DIFFERENT

**None.** Every predicted clause of R0, PQ6R and PQ7R read as predicted.

**Status line, appended 2026-12-08: RUN, ON THE BOOT OF `3be61db9`. R0 as predicted; PQ6R as predicted; PQ7R as
predicted, every AUTO clause, and its ask: Ben's "yes". No clause DIFFERENT. Not ruled: the seat rules.**

---

## NOTES AFTER THE MERGE OF #487 TO #498, 2026-12-08 (dated notes; appended; nothing above is edited)

### THE SEAT'S RULINGS ON THE READINGS OF THE BOOT OF `3be61db9` (2026-12-08, the seat's words)

**GATE-player-quiver-R: PASS.** R0 as predicted. PQ6R as predicted. PQ7R as predicted; the ask's AUTO half read 11/24
on every action-bar line from the reply to the ASK line, and Ben's "yes" IS counted. With the seat's rulings of
2026-12-07 on GATE-player-quiver (PQ6 VOID and re-run; PQ7.1, PQ1.3 and PQ1.4 closed; the first ask VOID and
re-asked), the stack's gate is complete.

**Status line, appended 2026-12-08: PASS, by the seat's ruling of 2026-12-08. The stack (#487 to #498) is MERGED.**

### THE MERGE RECORD

**Merge approved 2026-12-08:** Ben, in his own words, "good to merge"; the seat's merge approval of #487 to #498,
bottom-up #487, #488, #489, #490, #491, #492, #493, #494, #495, #497, #496, #498, by `.claude/skills/merge-procedure`.
**Master `cb7693be`, tree `8cd79ab608019c70fe2c4ccd10aff0e07c618e62`, EQUAL to the seat's required end state** (the
tree of `quiver/k-gate-r` at `cec1be50`).

- **Every ORIGINAL tip was recorded before the first squash** (00:26:11) and read EQUAL to the seat's list on the wire,
  with every PR's GitHub base: master for #487; the PR below for every other (#497 on #495's branch, #496 on #497's,
  #498 on #496's); each tip an ancestor of the next. `delete_branch_on_merge` is `false`. The k-gate-r tip's tree read
  `8cd79ab6…` before any squash.
- **The subject check's control ran first, inside the repo:** every STOP case printed `STOP` (` (#396)`, `(#396)`, the
  #400, #450, #430 and `(Not Run)` NOT RUN shapes, the drive path, and the out-of-repo call, which printed
  `[ (#396)]`); `/party …`, `cannot run` and #487's real title passed. Every title, read back from the remote, passed
  except #496's and #498's (each `… (NOT RUN) …`), squashed under the seat's own subjects, which passed.
- **Each rebase was `--onto origin/master` from the ORIGINAL tip of the PR below it**, by script, lease-pushed on the
  PR's own original tip, the wire read before and after. Each read counts equal (1 and 1; 4 and 4 for #496; 2 and 2 for
  #498), patch ids EQUAL in order, tree EQUAL; any other reading would have stopped the script.
- **Each squash was taken with `--match-head-commit`** after both CI runs on that exact head completed success, and the
  PR's checks, bound to that head, read `build COMPLETED SUCCESS` twice. Each squash's parent read as the previous
  master, its tree EQUAL to the head's, its subject the one checked, and its body on master EQUAL to the file it was
  written from: all twelve.
- **Each next PR was retargeted to master BEFORE its base was deleted**, and read back `OPEN base=master`.
- **Each `check-absorbed` verdict was written to a file and read before the delete**; every verdict read `control:
  PASS` and `ABSORBED at <the squash>`, and was posted in its PR's conversation; the wire read 1 ref before each delete
  and 0 after.
- **#490 to #495 never stood on master alone:** squashed one after another in one run (00:35:16 to 00:48:57), with
  no STOP between them.

| PR | squash | subject as read back | head squashed (rebased from) | patch id | tree | CI runs (push, pull_request) |
|---|---|---|---|---|---|---|
| #487 | `4fc64b7c` | GATE-ammo-tooltip-R: notes after the merge of #479 to #486, the rulings, the merge record, open, next, owed (#487) | `d43bce2d` (no rebase) | n/a | `bb41ef08` | 47922310078, 47922324924 |
| #488 | `473d4637` | Player quiver 1: the Slingshot flies at half a bow's velocity (S1) (#488) | `ca01ab46` (`5e5f090c`) | `e887d7f2` | `a8d8cad1` | 47994846555, 47994852935 |
| #489 | `76edc346` | Player quiver 2: the Dev Bow is deleted (D1, D2) (#489) | `26fcebb5` (`06292558`) | `1e25857a` | `181e2b15` | 47995119259, 47995126694 |
| #490 | `9e69452e` | Player quiver 3: the profile carries the arrows in his quiver (Q5, storage) (#490) | `bfbd6fe2` (`0a1a06a4`) | `b73f002c` | `24c18f25` | 47995444534, 47995453931 |
| #491 | `9b58fab8` | Player quiver 4: where the rounds live, the bow's rules, the player's quiver in core (Q1, Q2, Q4, Q8, Q9) (#491) | `4be39553` (`28a49668`) | `8918710c` | `a079607c` | 47995754475, 47995759474 |
| #492 | `a031af35` | Player quiver 5: a bow spends, reloads, shows and saves the player's quiver (Q3, Q5-Q7, Q10-Q12) (#492) | `8e8227bf` (`7b301ff7`) | `b4d447b7` | `20522c16` | 47996007341, 47996013696 |
| #493 | `8d25f6b6` | Player quiver 6: Expanded Quiver moves to the leggings; a crossbow's magazine reads no player stat (E1-E3) (#493) | `3206103d` (`d9ac537f`) | `cde2b0e1` | `9d6166e7` | 47996320065, 47996328153 |
| #494 | `a20ddfdc` | Player quiver 7: Extended Mag, a crossbow's magazine by a percent (M1-M3) (#494) | `fd12ac83` (`82427874`) | `74fbb2d2` | `99030c3f` | 47996624280, 47996633283 |
| #495 | `1dd4c8bc` | Player quiver 8: the Chainmail set cuts the reload by half; the old quiver percent sizes his quiver (C1, C2) (#495) | `3d95d2a0` (`2566b68c`) | `7a5abf94` | `f556b2b1` | 47996895584, 47996900846 |
| #497 | `ad60960a` | Player quiver wording: /rpg rounds, and Ben's words quoted exactly (W1, W2) (#497) | `22de9798` (`d6060e18`) | `2b61100b` | `be326e6c` | 47997203753, 47997211046 |
| #496 | `cf9ae98a` | GATE-player-quiver: his join, six driven rows, his stop; R0 PASS; PQ6 and the ask VOID and re-run in the R gate; three clauses closed by the seat (#496) | `10ddb1ee` (`803a06e9`) | four, EQUAL in order (`58e82fb8` … `d6d9c227`) | `64887dac` | 47997469880, 47997476465 |
| #498 | `cb7693be` | GATE-player-quiver-R: PQ6R and PQ7R as predicted on the boot of 3be61db9; the seat's rulings; PASS (#498) | `89c29c42` (`cec1be50`) | two, EQUAL in order (`11b19cfb`, `5b1d0c0d`) | `8cd79ab6` | 47997778366, 47997784617 |

No STOP; no CI re-run. At the end the remote held one branch, `master`, and no PR was open.

### OPEN FOR BEN, ONE LIST

**Carried from GATE-ammo-tooltip-R's list** (that file's section `### OPEN FOR BEN, ONE LIST`). **This stack closed none
of them**: "Fired from the off hand"; gray labels and red values; merchant costs not decorated; chat and dialog hovers
not decorated; no lines for a creative viewer, in the creative tabs, the recipe book, on a dropped item or in a frame;
and GATE-slingshot-R2's open list, by pointer.

**Added by this stack, each a SEAT PLACEHOLDER until Ben rules it:**

- **A player starts with an EMPTY quiver** (an absent `"quiver"` key reads 0).
- **A capacity that falls below his count trims at his next shot or reload**, not when the leggings come off (a write
  clamps; a read never does).
- **What shows:** no arrow count on a bow's tooltip; the stats bar's count/capacity with a bow held; the Nexus slot's
  arrows (his count); `/rpg stats`' Quiver line (his capacity).
- **Extended Mag:** its icon (crossbow), its wording "+25% Magazine Size", its content token `magazine_size`; the
  Breacher's levels I and II both give 3 (2 x 1.25 and 2 x 1.5, rounded half up).
- **Chainmail:** its wording "-50% Reload Time"; Ben's "50% faster reloads" read as reload TIME x0.5; its cut ADDS to
  Deft Hands' (60 ticks: 12 with Deft Hands III; 40 ticks: 8).
- **"+6 Quiver Arrows" shows on leggings for a player who only uses crossbows** (a crossbow's magazine reads no
  player stat).
- **Leftovers:** arrows inside old bows are lost (a bow's old quiver keys are never read); an old weapon carrying
  Expanded Quiver reads "inert: an Armor enchant on a Ranged weapon"; a leftover Dev Bow is a vanilla bow.
- **A freshly enchanted crossbow's first reload fills to the old size** (capacity as of the last write).
- **The reload's sound does not play if he holds a different bow when it completes.** **READ (2026-12-08, at
  `cec1be50`):** `QuiverReloadCue.fire` re-reads the held item, and `QuiverCue.shouldSound` returns false unless the
  scheduled weapon's id equals the held weapon's id (`if (!scheduledWeaponId.equals(heldWeaponId.get())) return
  false;`); for a bow the deadline compared is his own reload's (`adapters.quivers().peek`). So: a bow of a different id
  in hand, no sound and no settle by the cue (the next read settles it); **a second bow of the SAME id would sound.**
- **A server that dies without a quit or a stop loses the arrow changes since his join** (accepted by the seat; a
  crash-safe save is owed to a later stack).
- **The Slingshot at half speed: its arc** (PLAYTEST).
- **The quiver-size accessory stat is PARKED** until the first accessory that uses it (the brief's A1; its measured
  cost is in GATE-player-quiver.md's header).

### NEXT, WITH BEN'S WORDS EXACTLY (2026-12-07)

*"Let's start with a major rebalancing of Ranger weapons."* and *"Okay here's what I have for now:"*, before his three
items, which this stack built (quoted as the PR bodies quoted them):

1. *"I want to decrease that to half a normal bows velocity. The power numbers should stay the same, but the actual in
   world representation of that (the ammo's travel speed) should be halved."* (#488)
2. *"Delete the Dev Bow. We don't need this anymore."* (#489)
3. *"Now I'd like to unlink the Quiver from Bows and link it to the player."* (#490 to #495), and *"I also want this
   number to be expandable via accessories later on."* (the accessory stat: PARKED, above).

**GATE-ammo-tooltip-R's NEXT list, by pointer** (that file's section `### NEXT, WITH BEN'S WORDS EXACTLY`), less what
this stack built: the dev 2-second bow is DELETED (#489); the magazine enchant for crossbows is BUILT (Extended Mag,
#494); "Expanded Quiver for bows only" is superseded by Ben's later word, which put it on the leggings (#493). **Still
open from it: more ammunition types** (*"I'll have more ammo types later"*).

### OWED TOOLING AND FINDINGS

- **The selftest's restore does not put his quiver back** (`SelfTestRun` and `SelfTestSnapshot` name health and mana,
  not the quiver). OWED by the seat's ruling of 2026-12-07.
- **His quiver is cached at a quit and a stop only**; a crash loses the changes since his join (above).
- **A lint for a worn-from-hand replace with no held probe** (`item replace … from entity @s weapon.mainhand` not
  preceded in its row by a held probe of the piece): GATE-player-quiver-R's OWED TOOLING (a). Its own test is scoped to
  PQ6R.
- **`/rpg rounds` keeps a running reload** on both stores: his quiver READ; the crossbow's settle INFERRED
  (GATE-player-quiver-R's OWED TOOLING (b)).
- **The resolver-list scan (`QuiversSignatureTest.theCapacityIsResolvedOnlyWhereThisListSays`) does not see callers of
  `PlayerQuiver.capacity(`**: it lists the resolvers, not who calls them.
- **What wrote the 20 `MOBREMOVE` lines in PQ7R with no mob staged. READ (2026-12-08, at `cec1be50`):** the line is
  written only by `MobNameplateManager.onMobRemove` (`if (trace) log.info("MOBREMOVE " + id);`), which only
  `RpgListeners.onEntityRemove` calls, on `EntityRemoveFromWorldEvent` for any living non-player entity: death,
  despawn or chunk unload. The run's setup turned the trace on (`setup DRIVE trace on=true`, 00:16:02). All 20 fell in
  one second (00:16:12), ten seconds after the setup moved him to the pad. **That they were an entity-chunk unload of
  the ground he left is INFERRED, not read**: no line names the chunks or the mobs' types. They bind no clause.
- **G3's BODY and SADDLE slots are unread** (carried state 4 read the main hand, off hand and four armour slots).
- **The `.dat` reader is run from the scratchpad, never the repo root**: run from the root, its log4j wrote an empty
  `logs/latest.log` into the tree before the second boot (found after it, removed).
- **`deft_hands.yml` still says the Crossbow never offers Deft Hands**, under RULING H: *"so a ranger weapon with none
  (the Crossbow) never offers it."* Stale since the Crossbow got a magazine and a `reload_ticks`; the `requires:
  reload` rule itself is right. Comment only; owed to the next PR that touches the file.
- **The seat cannot read PR pages**, so every report quotes each PR body's first line.
- **The older owed list, by pointer:** GATE-ammo-tooltip-R's section `### OWED TOOLING AND FINDINGS` (and through it
  GATE-slingshot-R2's).

## NOTES AFTER THE MERGE OF #499 AND #500, 2026-12-08 (dated notes; appended; nothing above is edited)

### THE MERGE RECORD

**Merge approved 2026-12-08:** Ben, in his own words, "good to merge"; the seat's merge approval of #499 and #500,
bottom-up #499, #500, by `.claude/skills/merge-procedure`. Both LIGHT (`gate-tiers.md` section 2): #499 docs only;
#500 content and tests, booted once with nobody logged in (`afab70d6`: Build line, the 10 `Loaded` lines equal to the
boot of `3be61db9`'s, 0 WARN or above, 0 joined; quoted in #500's body). **Master `8e1ee981`, tree
`4f97e4d6e9e18bd42047d162fe0ec4fd9a93b568`, EQUAL to the seat's required end state** (the tree of `quiver/reload-8s`
at `afab70d6`, the head that was booted).

- **Every ORIGINAL tip was read from the wire before the first squash** and was EQUAL to the seat's list: master
  `cb7693be`; `docs/player-quiver-notes` `7f3f53e7` (#499, base master); `quiver/reload-8s` `afab70d6` (#500, base
  #499's branch). `delete_branch_on_merge` is `false`. The reload-8s tip's tree read `4f97e4d6…` before any squash.
- **The subject check's control ran first, inside the repo:** every STOP case printed `STOP` (` (#396)`, `(#396)`, the
  #400, #450, #430 and `(Not Run)` NOT RUN shapes, the drive path, and the out-of-repo call, which printed
  `[ (#396)]`); `/party …` and `cannot run` passed. Both titles, read back from the remote, passed.
- **#500 was rebased `--onto origin/master` (`5d2e3853`) from the ORIGINAL tip of the PR below it (`7f3f53e7`)**, by
  script, lease-pushed on its own original tip `afab70d6`, the wire read before and after: counts 1 and 1, patch id
  EQUAL, tree EQUAL.
- **Each squash was taken with `--match-head-commit`** after both CI runs on that exact head completed success, and the
  PR's checks, bound to that head, read `build COMPLETED SUCCESS` twice. Each squash's parent read as the previous
  master, its tree EQUAL to the head's, its subject the one checked, and its body on master EQUAL to the file it was
  written from.
- **#500 was retargeted to master BEFORE #499's branch was deleted**, and read back `OPEN base=master`.
- **Each `check-absorbed` verdict was written to a file and read before the delete**; each read `control: PASS` and
  `ABSORBED at <the squash>`, and was posted in its PR's conversation; the wire read 1 ref before each delete and 0
  after.

| PR | squash | subject as read back | head squashed (rebased from) | patch id | tree | CI runs (push, pull_request) |
|---|---|---|---|---|---|---|
| #499 | `5d2e3853` | GATE-player-quiver-R: notes after the merge of #487 to #498, the rulings, the merge record, open, next, owed (#499) | `7f3f53e7` (no rebase) | n/a | `a9ec386f` | 47998672668, 47998681444 |
| #500 | `8e1ee981` | Quiver reload 8s: every bow reloads the player's quiver in 160 ticks (R1-R6) (#500) | `dec7d3bd` (`afab70d6`) | `a4a356bb` | `4f97e4d6` | 48012456015, 48012463909 |

**The defects, as #500's squash body carries them:** three trailing comments added to `reload_ticks` lines (the Bow,
the Short Bow, the Withered Shortbow) made `DeftHandsContentInvariantTest`'s pattern skip them; it read 4 reloading
weapons, not 7, and went red. The comments were removed from the content and the test was not changed (its blindness is
OWED, below). And in the R2 mutation the marker count printed 0 before and after: the grep was broken. The `diff` and
`cmp` were the witnesses, and the counts were re-taken with `perl` against a positive control (the Boltor's line read
1). **One instrument defect in the merge itself:** the first check of #499's squash body compared `%B` (subject
included) against the body file and so differed; re-run with `%b`, it was EQUAL. Nothing was redone.

No STOP; no CI re-run. At the end the remote held one branch, `master`, before this notes branch.

### OPEN FOR BEN: CHANGES TO THE LIST ABOVE (`### OPEN FOR BEN, ONE LIST`, in the notes after the merge of #487 to #498)

- **The bows' reload is now BEN'S, no longer a placeholder.** Ben, 2026-12-08: *"Increase the base quiver reload time
  to 8s"*. Every `ranger_type: bow` authors `reload_ticks: 160` (#500; held by `QuiverReloadContentTest`).
- **Chainmail's figures on a bow are now 160-based:** 80 with the full set; 144 / 128 / 112 with Deft Hands I / II /
  III; 64 / 48 / 32 with both (executed in `QuiverReloadContentTest`). **That the two cuts ADD stays a SEAT
  PLACEHOLDER.** The list's "60 ticks: 12 with Deft Hands III" figure was a bow's until #500; it is now a crossbow
  figure only (the Boltor, the Breacher and the Locust author 60).
- **Everything else on that list stands.**

### OWED, ONE ADDITION

- **`DeftHandsContentInvariantTest`'s reload pattern (`^reload_ticks:\s*[1-9]\d*\s*$`) skips a `reload_ticks` line that
  carries a trailing comment, and its class pattern does the same.** **READ (2026-12-08, at `8e1ee981`)**, by running
  the test's two patterns over the weapon files (they reproduce the test's own constants, 9 ranger and 7 reloading):
  **the Breacher is skipped by BOTH** (`class: ranger  # BEN: …` and `reload_ticks: 60  # BEN: "3 seconds"`); **the
  Crossbow's class is seen but its reload is not** (`reload_ticks: 40  # SEAT PLACEHOLDER 2026-12-05, OPEN FOR BEN`);
  the Revenant Repeater's class line is skipped too (`class: ranger  # BEN`; it authors no reload). So the row's 7 is
  boltor, bow, dragons_breath, dragons_plume, locust, short_bow, withered_shortbow, and its constant's comment, *"the
  ranger weapons above but the Crossbow, which has no reload"*, has been wrong since 2026-12-05: the Crossbow has one,
  and is missing only because of the comment. **What still covers them:** the pool row
  (`everyRangerWeaponThatCanRollDeftHandsAuthorsAReload`) loads real definitions, so the Breacher and the Crossbow are
  in it. Only the pattern row, the positive control on the raw text, is blind to them.
