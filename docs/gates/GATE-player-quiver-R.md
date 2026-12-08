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
