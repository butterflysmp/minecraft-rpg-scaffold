# GATE — THE PLAYER'S QUIVER: HIS JOIN, SIX DRIVEN ROWS, HIS STOP (2026-12-07)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** Modelled on
GATE-login-mana (a staged profile key, read at his join and at his `/stop`), with a selftest run between them. **Every
prediction below was written before any boot.** No boot without the seat's approval from origin and Ben's own "ready".

**GAME MODE: SURVIVAL**, every row (the pad rules; his `.dat`'s `playerGameType` is read in carried state 4). **No row asks
anything of his hands, and no row wounds him** (SAFETY: nothing. The one mob is a NoAI zombie he shoots at; it never
attacks). **Every number a row binds is EXECUTED** in `GatePlayerQuiverNumbersTest` (one test per row, on the shipped
content) or in the test named beside it. **A trace line is predicted only from a READ of the code that writes it**, named
under each row.

**THE STACK** (on #487 `docs/ammotip-notes` `d43bce2d`):
- `quiver/c-profile-field` (Player quiver 3): FULL, reasons 1 and 2 (`storage/**`; the shape of his saved data: one key, `quiver`);
- `quiver/d-core-rules` (Player quiver 4): FULL, reason 1 (`core/**/combat/**`);
- `quiver/e-paper-wiring` (Player quiver 5): FULL, reason 1 (`paper/**/adapter/**`, `paper/**/profile/**`, `RpgListeners.java`);
- `quiver/f-leggings` (Player quiver 6): FULL, reason 1 (`core/**/combat/**`, `paper/**/health/**`);
- `quiver/g-extended-mag` (Player quiver 7): FULL, reason 5 (a new effect type, `magazine_size`);
- `quiver/h-chainmail` (Player quiver 8): FULL, reasons 1 and 5 (`core/**/combat/**`, `paper/**/health/**`; a new set-bonus
  type, `reload_time_percent`);
- this branch, `quiver/j-gate`: LIGHT (this document, its R0b script, its scenario and index line, two tests).

**LIGHT PRs, listed and not rowed:** `quiver/a-slingshot-speed` (Player quiver 1, S1), `quiver/b-dev-bow` (Player
quiver 2, D1 and D2) and `quiver/i-wording` (Player quiver wording, the seat's W1 and W2, 2026-12-07: comments only, on
`quiver/h-chainmail`; this branch sits on it). Each PR's number is in its body; the branches are named here because the numbers did not exist when
this was written.

**NOT BUILT, A STOP (the brief's A1): the quiver-size ACCESSORY stat.** Its cost was MEASURED by a spike, then restored
(the tree read clean after). Adding the one constant `AccessoryStat.QUIVER_SIZE` forced, beyond its own arm, its loader
arm (none needed: the loader takes every stat but the souls pair), its lore line and its contribution:
- two more switch arms javac refused to compile without, `AccessoryNegatives.base` and `LevelBonus.sources`;
- `FragmentWiringSignatureTest` red: every stat but `class_damage` must have ONE PlayerHealthSystem merge carrying the
  accessories' AND the fragments' maps, so delivering it means a third and fourth map in the quiver reconcile, whose
  two-argument `ExpandedQuiverModifierItems.mergedSources` is that way on purpose, and fragments could then carry the stat;
- `AccessoryLoaderTest.anUnknownStatIsRefused_notIgnored` red: its unknown-stat fixture is `quiver_size`.
Without the wiring an accessory would load, show "+2 Quiver", and deliver nothing. **The seat's ruling, 2026-12-07: the
STOP was right. PARKED. It is built with the first accessory that uses it, as its own FULL PR with the health merge. Not
in this stack.**

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

| rule | why it is not read here | held by |
|---|---|---|
| **Q6: a quit mid-reload saves the reload as complete** | it needs a quit during a reload | `PlayerQuiversTest` (the quit settles in full) |
| **A reload completes by time, whatever he then holds** | no row swaps away mid-reload | `PlayerQuiversTest`, `PlayerQuiverTest` |
| **His death and respawn do not touch his quiver** | it needs his death; SAFETY | `PlayerQuiverWiringTest` (every death/respawn handler is free of `quivers()`) |
| **A bow's tooltip carries no stale magazine stamp** | a tooltip is the client's | `PlayerQuiverWiringTest` (a 5/8 stamp renders as the clean bow) |
| **Only the quit and the stop save his quiver** | one stop is read | `PlayerQuiverWiringTest` (the quit/stop order and the writers) |
| **Expanded Quiver skips a BROKEN pair of leggings** | staging a broken piece | `ExpandedQuiverModifierItemsTest` |
| **Expanded Quiver on a weapon is inert** | no weapon rolls it | `ExpandedQuiverLeggingsTest` (`inert: an Armor enchant on a Ranged weapon`) |
| **Extended Mag rolls on the five crossbows only** | a roll is random | `ExtendedMagContentTest` |
| **A freshly enchanted crossbow's first reload fills to the old size** | READ (`Quivers.stateOf`), the existing rule | the PLAYTEST line; no test |
| **The Chainmail cut ADDS to Deft Hands' (SEAT PLACEHOLDER)** | Deft Hands is not staged with the set | `ChainmailReloadTest.theSeatsTable` (24/18/12 on 60) |
| **The old `quiver_size_percent` sizes his quiver, never a magazine** | no shipped set carries it | `ChainmailReloadTest.theOldQuiverPercentTypeSizesHisQuiverOnly` |
| **Every reload resolve passes the Chainmail percent** (sheet, `/rpg reloadtime`) | one resolve is read | `ChainmailReloadWiringTest.everyReloadResolvePassesThePercent` |
| **A crossbow's magazine reads no player stat** | read once, by PQ4's Boltor | `QuiverSizeMagazineTest`, `PlayerQuiverWiringTest.onlyHisQuiverReadsTheQuiverStats` |

## A FINDING PREDICTED BEFORE THE BOOT: THE RUN'S RESTORE DOES NOT PUT HIS QUIVER BACK

READ: `SelfTestRun` holds his health and mana for the run (`arrivals().hold(…, snapshot.health(), snapshot.mana())`) and
`SelfTestSnapshot` restores his inventory, armour and the rest; **neither names his quiver** (grep `quiver`: 0 lines in
both, `mana`: 12 in the snapshot, the control). **So after the run his quiver holds what PQ7 set, 11**, and his `/stop`
saves 11. The after-stop step removes the key (the backup had none), so his file is put back by hand. **Owed, for the
seat:** a quiver hold beside mana's M6, or a snapshot field.
**The seat's ruling, 2026-12-07: OWED, not in this stack. This gate's stop reading (his saved 11) depends on it being
absent.**

## THE CLOCK (READ)

- **The seed:** `PlayerQuivers.read` seeds him from his profile at its FIRST call after his profile has loaded, and logs
  `QUIVER seed player=<name> saved=<s> count=<s> capacity=<c> tick=<t>` once, unclamped (`PlayerQuiver.of`). Which read is
  first depends on what he holds (the stats bar reads only with a bow held; a reload, a shot and `/rpg rounds` read too),
  so **its tick is not predicted**: only that it is exactly one, before every other `QUIVER` line for him.
- **A reload** (`Quivers.beginPlayerReload`, under the trace): `RELOAD player=<uuid> weapon=<id> authored=<a>
  resolved=<r> start=<s> completesAt=<s+r>` (`ReloadTime.line`), then `QUIVER reload player=<name> weapon=<id> count=<n>
  pending=<p> capacity=<c> tick=<s> completesAt=<s+r>`. The arrows are taken at the start (ruling 3).
- **Its maturity** is logged by the first read at or after `completesAt` (`PlayerQuiver.read`: complete when the tick has
  reached it): `QUIVER reloaded player=<name> count=<n> capacity=<c> tick=<t>`. Two readers race for it, both READ: the
  reload cue, scheduled `reloadTicks` after the start (`QuiverReloadCue.schedule`, `onEntityLater`), and the stats bar,
  every 10 ticks with a bow held (`StatsBarSystem`, `BAR_PERIOD_TICKS`). **So `completesAt ≤ t ≤ completesAt + 9`.**
- **A shot** (`Quivers.spendPlayerRounds`, under the trace): `QUIVER spend player=<name> weapon=<id> rounds=1 count=<n>
  capacity=<c> tick=<t>`.
- **`/rpg rounds <n>`** (`RpgCommand.setRounds`): with a bow held, a WRITE to his quiver (clamped to his capacity) and the
  reply `Quiver: <count>/<capacity> (yours, holding <id>)`; with a crossbow held, the item's write and `Rounds:
  <loaded>/<capacity> (<id>)`, the capacity stamped by that write (`QuiverItems.setLoaded`, `resolveCapacity`). No log line.
- **The save:** `QUIVER save player=<name> at=<quit|stop> count=<n> pending=<p> saved=<s>`, not under the trace. At a
  `/stop` it is ONE of two paths: `onQuit` (`player=BaronVonYeetus at=quit`) or `saveAll` (`player=<uuid> at=stop`);
  whichever runs first removes him, so the other does not save him.

## WHAT BEN TYPES

**Nothing, until "R0 PASSED".** Then he logs in, stands on the pad, and types ONE command:
**`/rpg selftest player-quiver`**. He watches; nothing asks his hands. **At PQ7 he answers its one question in chat**, yes
or no. When the run says it is done, he types **`/stop`**, and nothing else.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #487 and the ten branches of this stack, each EQUAL to what
   the seat diffed; CI green on each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing;
   `git rev-parse HEAD` equals `quiver/j-gate`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`
   named for the boot's date and `-pre-player-quiver`, with file and copy counts. **His profile file**
   `run\plugins\Rpg\players\b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`: its bytes, SHA-256 and every field.
   - **PREDICTED: NO `quiver` key** (no build before this stack writes one). If one is there: STOP.
   - **His `.dat`**, read by the server jar's own `NbtIo` from a scratchpad copy: `playerGameType 0`, and his worn
     leggings. **If he wears leggings carrying Expanded Quiver, STOP**: PQ1's `capacity=24` assumes no quiver stat.
     **And his main hand, off hand and four armour slots, each read for a `quiver_size_boost` item** (the seat's G3,
     2026-12-07): the PDC key `rpg:quiver_size_boost` under the item's `PublicBukkitValues` (the namespace lowercased from
     the plugin's name `Rpg`, INFERRED). READ: `QuiverSizeModifierItems.desiredModifiers` walks every `EquipmentSlot`
     value; the six named here are the ones his `.dat` holds items in (what BODY and SADDLE return for a player is not
     read). **If one is there, STOP**: PQ1's `capacity=24` assumes no quiver stat from any slot
     it walks.
   - `run\logs\latest.log` copied to the scratchpad (R0e's reference: the boot of `199d9ae1`), its first line and its
     `[Rpg] Build: 199d9ae1` line quoted.
5. **THE STAGE, after the backup:** his profile file gains ONE key, **`"quiver": 30`** (a scripted edit, its marker read 1,
   `diff` against the backup's copy showing that line and the comma before it, nothing else). 30 is ABOVE his capacity
   of 24 on purpose: PQ1 reads it unclamped. *(`GatePlayerQuiverNumbersTest.pq1_theSeedIsUnclamped`; the key's read is
   `QuiverProfileTest` in `storage`.)*
6. The world's saved difficulty, time and weather; config `dev-pack-on-join: true`; no `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
   mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
9. R0 read, R0k included, with 0 players online; **"R0 PASSED" in its own message**; his first `joined the game` time
   beside it.
10. **Ben types `/rpg selftest player-quiver`, once**, and watches. He answers PQ7's one question in chat. Then he types
    `/stop`, and nothing else.
11. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). **The after-stop clauses read.**
12. **AFTER THE READING, WHATEVER IT READ:** his profile file's `quiver` key is REMOVED (the backup held none), and the file
    compared with the backup's field by field. **PREDICTED:** equal but `lastSeenEpochMillis` (every save writes it) and
    the keys his save writes live (`health`, `mana`), each reported with its value.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

*(GATE-ammo-tooltip-R's R0 as it was read on the boot of `199d9ae1`, restated; R0d, R0e, R0f and R0j are this gate's.)*

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; **no line naming `26.1.2`.**
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; **no line names `2.13.0`.**
- **R0c:** `[Rpg] Build: <sha>`, `quiver/j-gate`'s head, shortened; not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs/gates/GATE-player-quiver-r0b.ps1` (a FORWARD-slash path: Git Bash
  strips backslashes) on the DEPLOYED jar: **13 `PRESENT`, 0 `ABSENT`; then 2 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`; 20
  lines.** Read offline: *THE OFFLINE R0b* below.
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and
  `Catalogue:` line, timestamps stripped and sorted, `diff`ed against the boot of `199d9ae1` (carried state 4). **PREDICTED:
  12 lines each side, and EXACTLY THREE MOVE**, each EXECUTED in `BootCountLinesTest`:
  - the `Loaded 13 abilities, …` line: **`39 enchants` → `40 enchants`** (`+ extended_mag`;
    `theCatalogueLineAndTheEnchantCountAreMeasured`) and **`33 weapons` → `32 weapons`** (`- dev_long_bow`;
    `theContentIsFound`); every other count on it unchanged;
  - **`Mint-on-craft: 62 indexed, 62 claiming, of 95 gear definitions` → `… of 94 gear definitions`**
    (`mintOnCraftIsMeasured`);
  - **`Catalogue: 98 entries listed of 105 gear definitions` → `… of 104 gear definitions`** (the Dev Bow was a dev item,
    never listed; `theCatalogueLineAndTheEnchantCountAreMeasured`).
  - `Convert-on-arrival: 17 materials {…}` unchanged (`convertOnArrivalIsMeasured`); `Loaded 8 ammo type(s) covering 23
    item(s)` unchanged.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 792 scenarios across 88 gates […, ammo-tooltip-r,
  player-quiver]`: 786 across 87 before it, plus this gate's 6 rows; EXECUTED in
  `SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`, which reads 792.
- **R0g:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO; no
  line beginning `UNVERIFIED Phage swell packet`.
- **R0h, NAMED ABSENCES, read before his join:** **0** `[Rpg]` lines at WARN or above (`WARN]: [Rpg]`, `ERROR]: [Rpg]`,
  `SEVERE`); **0** stack traces naming our package; **0** `legacy`/`unsupported` lines naming `Rpg` or `rpg-0.1.0`, R0f's
  own line excluded; **0** each of `Refusing`, `Skipping`. **The one WARN this stack could cause, READ:** a malformed enchant file is skipped at load
  with `Skipping malformed enchant '<file>': …` (`EnchantLoader`); `extended_mag.yml` loads (`ExtendedMagContentTest`,
  and the count of 40 in R0e), so 0.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `PROFILE LOADED`, **0** `QUIVER ` lines of any kind (each is written for a player, READ).
- **R0k, THE PARSE CHECK** (booting.md step 5a): EVERY distinct `cmd:` of the scenario, fed to the console as `execute if
  entity @s run <command>`, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, **and one CONTROL row that must
  fail:** `execute if entity @s run kill @e[type=minecraft:item,x=~-1]`. **PREDICTED, by COUNT:** both `[Server]` lines;
  **exactly ONE parse reply in the whole log after `Done`**, the control's (`Expected double`); no other reply. **The 43
  commands:** `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`; `gamerule spawn_mobs false`; `gamerule
  spawn_phantoms false`; `give @s minecraft:arrow 16`; `give @s minecraft:arrow 24`; `item replace entity @s armor.chest
  from entity @s weapon.mainhand`; `item replace entity @s armor.chest with minecraft:air`; `item replace entity @s
  armor.feet from entity @s weapon.mainhand`; `item replace entity @s armor.feet with minecraft:air`; `item replace entity
  @s armor.head from entity @s weapon.mainhand`; `item replace entity @s armor.head with minecraft:air`; `item replace
  entity @s armor.legs from entity @s weapon.mainhand`; `item replace entity @s armor.legs with minecraft:air`; `item
  replace entity @s weapon.mainhand with minecraft:air`; `kill @e[tag=selftest,distance=..64]`; `kill
  @e[type=minecraft:creeper,distance=..64,tag=!selftest]`; `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]`;
  `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]`; `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]`;
  `rpg enchant active 0 0`; `rpg enchant candidate 0 expanded_quiver`; `rpg enchant candidate 0 extended_mag`; `rpg enchant
  clear`; `rpg enchant level 0 0 1`; `rpg enchant level 0 0 3`; `rpg give boltor`; `rpg give bow`; `rpg give
  chainmail_boots`; `rpg give chainmail_chestplate`; `rpg give chainmail_helmet`; `rpg give chainmail_leggings`; `rpg give
  crossbow`; `rpg give iron_leggings`; `rpg give short_bow`; `rpg heal 1000000`; `rpg playerxp set @s 1 levels`; `rpg
  rounds 0`; `rpg rounds 10`; `rpg rounds 11`; `rpg rounds 99`; `summon zombie ~5 ~ ~0
  {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:["t","selftest"],attributes:[{id:"minecraft:max_health",base:300.0}],Health:300.0f}`;
  `time set 18000`; `tp @s ~ ~ ~ -90 0`. *(Six were sent by no earlier scenario: `give @s minecraft:arrow 24`, the two
  new `enchant candidate`s, and `rpg rounds 10`, `11` and `99`.)*
- **If R0 fails, STOP. No other reading is readable.**

## THE PAD, THE COORDINATES, SAFETY

- Every row stands him at the pad's own stand (the setup's `pad:` and `preflight: "-2 -12 24 12"`). PQ2, PQ3 and PQ6 turn
  him east in place (`tp @s ~ ~ ~ -90 0`, and PQ3's `execute align xz … tp`, which centres him on his block). **The stand:
  inside the preflighted box and the pad interior, yes.** PQ3's zombie stands 5 east, `~5 ~ ~0`: inside, yes.
- **Nothing acts on a body by radius.** PQ3's arrows hit the zombie; a hit is not bound, and the zombie (300 health,
  NoAI) is killed by its tag at the row's end. Night (`time set 18000`), so it does not burn.
- The trace is on (`trace: on`: `SelfTestDrivers.trace` toggles the nameplates' trace, which IS `/rpg mobtrace`'s switch,
  `nameplates::tracing` in `RpgPlugin`), so `RELOAD` and `QUIVER reload|reloaded|spend` are written.

## THE ROWS

**PQ1 is read by the booter at his join and at his stop; PQ2 to PQ7 by the selftest, in one run.** Each driven row sets
his count itself (`rpg rounds`), so no row reads a count another row left. **Lines are read by named fields; no row binds
"nothing else writes".**

### PQ1 — HIS JOIN WITH A SAVED 30, AND HIS STOP

**PREDICTED, between his join and his `/stop`:**
1. Exactly one `PROFILE LOADED player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 …` (its other fields as GATE-login-mana binds
   them, not re-bound here).
2. **Exactly one `QUIVER seed player=BaronVonYeetus saved=30 count=30 capacity=24 tick=<t>`**, after line 1 and before
   every other `QUIVER` line for him. **`count=30` above `capacity=24` IS the clause**: the seed is unclamped (Q9: only a
   write clamps). Its tick is not predicted (THE CLOCK).

**PREDICTED, at his `/stop` (after the run, so his quiver holds PQ7's 11; the FINDING above):**
3. **Exactly one `QUIVER save` line for him, after `Stopping server`**, reading EITHER `player=BaronVonYeetus at=quit` OR
   `player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 at=stop`, with **`count=11 pending=0 saved=11`**
   (`GatePlayerQuiverNumbersTest.pq7_theCountHeSavesAtTheStop`).
4. **His profile file holds `"quiver": 11`** (Gson writes the int).

**If the rule is deleted:** with PR 3 reverted, no key is read (no seed line can say `saved=30`) and his stop writes none;
with PR 5 reverted, no `QUIVER` line exists at all.

### PQ2 — A DRIVEN RELOAD OF THE BOW, FROM 16 PLAIN ARROWS, INTO HIS QUIVER

Staged: no armour; the Bow held; his quiver set to 0 (`rpg rounds 0`, reply **`Quiver: 0/24 (yours, holding bow)`**);
16 plain arrows given.
1. `ITEMS material=arrow count=<c> … nexus=<x>` with **`c − x = 16`** (his own arrows; `nexus=` is the Nexus mirror's).
2. `DRIVE reload`, then at its tick `s`: **`RELOAD player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 weapon=bow authored=60
   resolved=60 start=<s> completesAt=<s+60>`**, then **`QUIVER reload player=BaronVonYeetus weapon=bow count=0
   pending=16 capacity=24 tick=<s> completesAt=<s+60>`**. It asked for 24 and took the 16 he had.
3. Two ticks later: `ITEMS material=arrow …` with **`c − x = 0`**: all 16 taken at the start (ruling 3).
4. **Exactly one `QUIVER reloaded player=BaronVonYeetus count=16 capacity=24 tick=<t>`, with `s+60 ≤ t ≤ s+69`.**
   *(`GatePlayerQuiverNumbersTest.pq2_theDrivenReload`: 16 taken; at `s+59` still 0; at `s+60`, 16.)*

**If the rule is deleted:** with the player's store gone (PR 5), the Bow would reload into its own item: no `QUIVER`
line, and the reload would ask for the item's size.

### PQ3 — TWO BOWS, ONE COUNT, AND A SHOT FROM EACH SPENDS FROM IT

Staged: the Bow and the Short Bow; his quiver set to 10 holding the Bow (reply **`Quiver: 10/24 (yours, holding bow)`**);
the zombie 5 east.
1. The Short Bow released at its full draw (12): **`QUIVER spend player=BaronVonYeetus weapon=short_bow rounds=1 count=9
   capacity=24 tick=<t1>`**.
2. The Bow released at its full draw (20), after it: **`QUIVER spend player=BaronVonYeetus weapon=bow rounds=1
   count=8 capacity=24 tick=<t2>`**, `t2 > t1`.
   *(`pq3_twoBowsSpendOneCount`: 10 → 9 → 8; the two full draws, 12 and 20, read off the shipped files.)*
3. **Named absence:** no `QUIVER reload` line in this row.

**If the rule is deleted:** with a count per bow, line 2 would read `count=9` (or the Bow's own count).

### PQ4 — EXPANDED QUIVER I ON HIS LEGGINGS: HIS CAPACITY 30; THE BOLTOR'S 8 UNMOVED

Staged: Iron Leggings with Expanded Quiver I (candidate, level 1, active), worn; the Bow and the Boltor.
1. `ARMOR slot=LEGS item=iron_leggings …` (the piece is worn).
2. Holding the Bow, `rpg rounds 99`: reply **`Quiver: 30/30 (yours, holding bow)`**: his capacity is 24 + 6, and the
   write clamps 99 to it.
3. Holding the Boltor, `rpg rounds 99`: reply **`Rounds: 8/8 (boltor)`**: the crossbow's magazine reads no player stat
   (E2).
   *(`pq4_theLeggingsAndTheBoltor`: level I is 6; capacity 30; 99 clamps to 30; the Boltor's 8.)*

**If the rule is deleted:** with the stat read off the main hand again (PR 6 reverted), line 2 reads `24/24`; with a
crossbow reading the player stat, line 3 reads `14/14`.

### PQ5 — EXTENDED MAG III ON ONE BOLTOR: 14; THE CROSSBOW BESIDE IT: 5

Staged: a Boltor with Extended Mag III (candidate, level 3, active) and an unenchanted Crossbow.
1. Holding the Boltor, `rpg rounds 99`: reply **`Rounds: 14/14 (boltor)`**.
2. Holding the Crossbow, `rpg rounds 99`: reply **`Rounds: 5/5 (crossbow)`**: the percent is the Boltor's own item's, and
   lends nothing.
   *(`pq5_extendedMagOnOneCrossbow`: level III is 75; `QuiverSize.magazine(8, 75)` = 14; the Crossbow's 5.)*

**If the rule is deleted:** with `magazinePercent` gone (PR 7 reverted), line 1 reads `8/8`.

### PQ6 — THE FULL CHAINMAIL SET ON THE BOW: AUTHORED 60, RESOLVED 30

Staged: the four Chainmail pieces, worn; the Bow; his quiver set to 0 (reply **`Quiver: 0/24 (yours, holding bow)`**);
24 plain arrows.
1. `ARMOR` lines for HEAD, CHEST, LEGS and FEET, items `chainmail_helmet`, `chainmail_chestplate`, `chainmail_leggings`,
   `chainmail_boots`.
2. At the reload's tick `s`: **`RELOAD player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 weapon=bow authored=60 resolved=30
   start=<s> completesAt=<s+30>`**, then **`QUIVER reload player=BaronVonYeetus weapon=bow count=0 pending=24
   capacity=24 tick=<s> completesAt=<s+30>`**.
3. **Exactly one `QUIVER reloaded player=BaronVonYeetus count=24 capacity=24 tick=<t>`, with `s+30 ≤ t ≤ s+39`.**
   *(`pq6_chainmailOnTheBow`: the shipped set is `reload_time_percent 50`; `ReloadTime.resolve(60, 0, 50)` = 30.)*

**If the rule is deleted:** with PR 8 reverted, `resolved=60` and `completesAt=<s+60>`, and no `QUIVER reloaded` inside
the row's 40-tick wait.

### PQ7 — HIS COUNT SET TO 11, AND THE ONE ASK

Staged: the Bow held; his quiver set to 11 (reply **`Quiver: 11/24 (yours, holding bow)`**). The count he is left with is
the one PQ1's stop saves.

1. **THE MIRROR, READ LIVE** (the seat's G1, 2026-12-07): after `rpg rounds 11` and its wait, before the ask,
   `probe_items: arrow` logs **`ITEMS material=arrow count=11 gear=0 slots=[<k>:11] nexus=11`**, where `<k>` is the slot
   in this row's own **`STAGE clear_inventory cleared=<n> kept=nexus@<k>`** line. READ:
   - `RpgCommand.setRounds`, its bow branch: the write `q.set(count, capacity)`, then `NexusMirror.redraw(player,
     adapters)` before the reply, so the mirror is drawn inside the command, not on the stats bar's 10-tick beat;
   - `NexusMirror.heldRounds`: with a weapon whose `roundStore().players()` held, `PlayerQuivers.read(…).quiver().count()`,
     his 11 (capacity 24, so the write did not clamp);
   - `QuiverMirror.decide`: a count above 0 is `Shown.Arrows(min(11, MAX_SHOWN 99))`, so `Arrows(11)`;
   - `NexusMirror.redraw`: `NexusItems.mirror(keys, 11)`, an `ARROW` stack of 11 carrying the star's meta (the Nexus tag),
     at the slot `nexusSlot` finds by that tag;
   - `SelfTestDrivers.probeItems` over `getStorageContents()`: `count` sums every `arrow` stack, `nexus` those
     `NexusItems.isNexus` tags, `gear` those `CraftMatrixScreen.isGear` names (a weapon, shield, armour, tool or accessory
     id; the mirror has none, so 0); `SelfTestStaging.itemsLine` writes the five fields in that order;
   - `SelfTestDrivers.clearInventory`: every storage slot but the Nexus is emptied and `kept=nexus@<k>` logged, and
     `rpg give bow` adds a `BOW`, so the mirror is the only `arrow` stack: `count = nexus = 11`.
   *(`GatePlayerQuiverNumbersTest.pq7_theMirrorShowsHisEleven`.)*

**If the rule is deleted:** with `heldRounds`' bow branch gone (PR 5), a Bow carries no store on its item, so
`heldRounds` is empty, `decide` answers `Star`, and line 1 reads `ITEMS material=arrow count=0 gear=0 slots=[] nexus=0`.

**THE ONE ASK** (the last step of the run; the pad rules' one yes-or-no about what only he can see), worded after a READ of
how the field is drawn: with a bow held, `StatsBarSystem.heldMagazine` reads HIS quiver
(`Quivers.settlePlayerQuiver`: his count, his capacity), and `StatsBarText` draws it as `➹ <count>/<capacity>` in
`QUIVER_COLOR`, `NamedTextColor.AQUA`, on the action bar above the hotbar. Q10's readout is a SEAT PLACEHOLDER, OPEN FOR
BEN. **Logged on one line by `SelfTestAsk`:**

> **1. Above your hotbar, does the bar read 11/24 while you hold the Bow?**

**PREDICTED:** the `ASK` line carries the question verbatim and his answer verbatim. A "no" is reported as read.

## THE OFFLINE R0b

**READ OFFLINE, 2026-12-07.** `./mvnw clean package -DskipTests` on this branch's tree before its commit (core, storage
and paper's main sources equal to `quiver/i-wording`'s head `d6060e18`; the scenario and index line already in, PQ7's
mirror probe included), BUILD SUCCESS; `paper/target/rpg-0.1.0-SNAPSHOT.jar`, 3,631,191 bytes, 21:08:03. *(Re-read
2026-12-07 after the seat's corrections; the first reading, on `2566b68c`'s sources, was 3,631,155 bytes at 19:39:15,
with the same 20 lines.)*
- **On the new jar:** 13 `PRESENT`, 0 `ABSENT`; `--- absent`; 2 `ABSENT`; `--- controls`; 3 `PRESENT`. 20 lines.
- **THE CONTROL, on the jar the boot of `199d9ae1` deployed** (`run\plugins\rpg-0.1.0-SNAPSHOT.jar`, 2026-12-07 15:53:03):
  all 13 `ABSENT`; both "absent" needles `PRESENT` (`dev_long_bow.yml` there, `quiver_size_percent` in `chainmail.yml`);
  the 3 controls `PRESENT`. Every stack needle inverts, so the script reads this stack and not a constant.

## WHAT THIS GATE DOES NOT READ

- Everything in the UNREAD table, each held by its named test.
- **What his client draws**, but for the one ask. Every line is the server's (an AUTO reading). The reload sweep, the cue's
  sound and the Slingshot's slower flight (PR 1) are `docs/PLAYTEST.md`'s.
- **A server that dies without a quit or a stop** (the seat's ruling, 2026-12-07, ACCEPTED as built; OWED to a later
  stack): his quiver is cached into his profile at a quit and at a stop only, so it loses the arrow changes since his join.
