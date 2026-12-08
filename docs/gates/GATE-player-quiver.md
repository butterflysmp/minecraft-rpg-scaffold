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

---

## STATUS, APPENDED 2026-12-07: RUN, ON THE BOOT OF `95c910f7`. NOT EVERY CLAUSE AS PREDICTED: SIX READ DIFFERENTLY, NONE RULED

*(Appended after the run. Nothing above this line was edited. The gate was frozen at `95c910f7` by the seat's approval;
every reading below stands beside the prediction it reads, and each DIFFERENT clause waits for the seat's ruling.)*

**Run log:** `run\logs\latest.log` of this boot, 566 lines, copied to the scratchpad before any reading. His join
`22:24:08`; `/rpg selftest player-quiver` at `22:24:39`; `SELFTEST RUN FINISHED` at `22:25:05`; `/stop` at `22:25:09`.

### CARRIED STATE, AS TICKED

1. The seat's approval of this boot (quiver/j-gate at `95c910f7`); Ben's own "ready" (he typed `ready`).
2. At 21:46:16 every head equal to the seat's list (master `f1a4fce0`, #487 `d43bce2d`, `quiver/a` to `quiver/j`:
   `5e5f090c`, `06292558`, `0a1a06a4`, `28a49668`, `7b301ff7`, `d9ac537f`, `82427874`, `2566b68c`, `d6060e18`,
   `95c910f7`); CI success on each head's runs (#489's pull_request run by its re-run attempt). `git status --porcelain`: 0
   lines; `HEAD` `95c910f7`.
2a. `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still
   flagged; the sweep is not blind`; 2430 files, 71 LF, 2359 CRLF, 0 MIXED; `CLEAN -- no file in the sweep is mixed.`
3. `java.exe count=0` (21:52:45).
4. Backup to `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-07-pre-player-quiver`: `world` 194 files, copy 194;
   `plugins\Rpg` 254 files, copy 254. His profile file: 386 bytes, SHA-256
   `e9f3217d127f8d5b81d22ea97e77aabbb021b0fd88e8b8d5d061bbae827aed25`, 17 fields (`schemaVersion 5`, `archetypeId mage`,
   `elementId fire`, `level 1`, `experience 0`, `unlockedAbilities []`, `lastSeenEpochMillis 1796676913207`,
   `nexusSlot 8`, `lifetimeXp 13`, `starEnabled true`, `vaultMigrated true`, `stoneEnabled true`, `souls 0`,
   `health 100.0`, `mana 100.0`, and the id); **no `quiver` key** (grep 0; the same grep finds `"souls"` once).
   His `.dat` by the 26.3 server jar's `NbtIo`, from a scratchpad copy identical to the live file and the backup's:
   `playerGameType=0`; `equipment=null` (no armour, no off hand: no leggings, so no Expanded Quiver);
   `SelectedItemSlot=0`, slot 0 empty (main hand empty); `quiver_size_boost` 0 in the six slots and 0 in the whole tag;
   controls on the whole tag: `rpg:nexus` 1, `PublicBukkitValues` 13. The previous boot's `latest.log` copied: first line
   `[15:53:04] … [bootstrap] Running Java 26`, and `[15:53:09] [Server thread/INFO]: [Rpg] Build: 199d9ae1`.
5. The stage: `"quiver": 30` added; marker 1; `diff` against the backup's copy: line 17 `"mana": 100.0` became
   `"mana": 100.0,` and line 18 `"quiver": 30` was added, nothing else.
6. `difficulty_settings={difficulty:"normal",hardcore:0b,locked:0b}`; the overworld clock `total_ticks:25000`; weather
   `raining:0b`, `thundering:0b`, `clear_weather_time:19456`; `config.yml:12` `dev-pack-on-join: true`; no `run\rpgfight`.
7. "BOOTING NOW" with "Ben: do NOT log in until I tell you R0 passed." sent in its own message; the boot command on his
   next message.
8. The three times: **start mark (the feed file) `22:19:44.03`; the deployed jar `22:21:05.77` (3,631,200 bytes), NEWER
   than the mark; `latest.log`'s first line `22:21:07`**, after the jar. `Done (7.825s)!` at `22:21:14`, in that log.
9. R0 below, read with 0 `joined the game` lines; **"R0 PASSED" sent at 22:22:03**, in its own message. **His first
   `joined the game`: 22:24:08**, after every R0 line.

### R0, AS READ

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; `26.1.2` lines 0. **As predicted.**
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; `2.13.0` lines 0. **As predicted.**
- **R0c:** `[22:21:13] [Server thread/INFO]: [Rpg] Build: 95c910f7`. **As predicted.**
- **R0d:** `powershell -File docs/gates/GATE-player-quiver-r0b.ps1` on the deployed jar: 13 `PRESENT`; `--- absent`; 2
  `ABSENT`; `--- controls`; 3 `PRESENT`; 20 lines. **As predicted.**
- **R0e:** 12 lines each side; exactly three move: `Catalogue: 98 entries listed of 105` → `of 104 gear definitions`;
  the `Loaded` line `39 enchants` → `40 enchants` and `33 weapons` → `32 weapons`, every other count on it unchanged;
  `Mint-on-craft: 62 indexed, 62 claiming, of 95` → `of 94 gear definitions`. **As predicted.**
- **R0f:** exactly one `Selftest: dev server, 792 scenarios across 88 gates`, its list ending `ammo-tooltip-r,
  player-quiver]`. **As predicted.**
- **R0g:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`;
  `UNVERIFIED Phage swell packet` 0. **As predicted.**
- **R0h:** `WARN]: [Rpg]` 0, `ERROR]: [Rpg]` 0, `SEVERE` 0; stack traces naming our package 0; `legacy`/`unsupported`
  naming `Rpg` or `rpg-0.1.0` 0; `Refusing` 0, `Skipping` 0; no `/WARN]` or `/ERROR]` line of any source before his join
  (the same pattern shape counts 82 `/INFO]` lines, the control). **As predicted.**
- **R0i:** `FIGHTWORLD sweep path=C:\Users\Neb91\IdeaProjects\minecraft-rpg-scaffold\run\world\dimensions\rpgfight
  folders=0`; `deleting` 0, `orphan` 0. **As predicted.**
- **R0j:** `PROFILE LOADED` 0, `QUIVER ` 0, before his join. **As predicted.**
- **R0k:** the 43 commands (the scenario's distinct `cmd:` lines, counted 43 off the file at `95c910f7`), each fed as
  `execute if entity @s run <command>`, then the control, bracketed. Read: `[Not Secure] [Server] PARSECHECK BEGIN` and
  `[Not Secure] [Server] PARSECHECK END`; **exactly ONE parse reply after `Done`**, `System chat: Expected double` with
  `...ft:item,x=~-1]<--[HERE]` (the control's); no other. **As predicted, by count.** *(Its order in the log: the reply's
  line stands BEFORE the `BEGIN` line, all three at 22:21:54. The prediction binds the count, not the order.)*

### PQ1, AS READ

1. Exactly one `[rpg-storage-io/INFO]: [Rpg] PROFILE LOADED player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 health=100.000`
   (22:24:07). **As predicted.**
2. Exactly one `QUIVER seed player=BaronVonYeetus saved=30 count=30 capacity=24 tick=4159` (22:24:42, at PQ2's
   `rpg give bow`), after line 1 and before every other `QUIVER` line. **As predicted: `count=30` above `capacity=24`.**
3. Exactly one `QUIVER save`, after `Stopping server`: `QUIVER save player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 at=stop
   count=24 pending=0 saved=24`. The path (`at=stop`) is one of the two predicted; **the numbers are DIFFERENT
   (predicted `count=11 pending=0 saved=11`).**
4. His profile file after the stop (402 bytes, 22:25:09): `"quiver": 24`. **DIFFERENT (predicted `"quiver": 11`).**

### PQ2, AS READ

Staged: `REPLY "Quiver: 0/24 (yours, holding bow)"`, as predicted.
1. `ITEMS material=arrow count=16 gear=0 slots=[1:16] nexus=0`: `c − x = 16`. **As predicted.**
2. `DRIVE reload held=bow`; `RELOAD player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 weapon=bow authored=60 resolved=60
   start=4175 completesAt=4235`; `QUIVER reload player=BaronVonYeetus weapon=bow count=0 pending=16 capacity=24 tick=4175
   completesAt=4235`. **As predicted.**
3. `ITEMS material=arrow count=0 gear=0 slots=[] nexus=0`: `c − x = 0`. **As predicted.**
4. Exactly one `QUIVER reloaded player=BaronVonYeetus count=16 capacity=24 tick=4235`: `t = s+60`. **As predicted.**

### PQ3, AS READ

Staged: `REPLY "Quiver: 10/24 (yours, holding bow)"`, as predicted; `Summoned new Zombie`.
1. `DRIVE release weapon=short_bow ticks=12`; `QUIVER spend player=BaronVonYeetus weapon=short_bow rounds=1 count=9
   capacity=24 tick=4280`. **As predicted.**
2. `DRIVE release weapon=bow ticks=20`; `QUIVER spend player=BaronVonYeetus weapon=bow rounds=1 count=8 capacity=24
   tick=4303`: `t2 > t1`. **As predicted.**
3. `QUIVER reload` lines in the row: 0. **As predicted.**

### PQ4, AS READ

Staged: `Slot 0 active: Expanded Quiver I (+6 Quiver Arrows).`; worn.
1. `ARMOR slot=LEGS item=iron_leggings damage=0 max=225 broken=false`. **As predicted.**
2. Holding the Bow, `rpg rounds 99`: `REPLY "Quiver: 30/30 (yours, holding bow)"`. **As predicted.**
3. Holding the Boltor, `rpg rounds 99`: `REPLY "Rounds: 8/8 (boltor)"`. **As predicted.**

### PQ5, AS READ

Staged: `Slot 0 active: Extended Mag III (+75% Magazine Size).` on the Boltor.
1. Holding the Boltor, `rpg rounds 99`: `REPLY "Rounds: 14/14 (boltor)"`. **As predicted.**
2. Holding the Crossbow, `rpg rounds 99`: `REPLY "Rounds: 5/5 (crossbow)"`. **As predicted.**

### PQ6, AS READ

Staged: `Given Chainmail Helmet`, then `/item replace entity @s armor.head from entity @s weapon.mainhand` replied
`"Replaced 1 slot(s) on BaronVonYeetus"`; the chestplate, leggings and boots the same way; `REPLY "Quiver: 0/24 (yours,
holding bow)"`, as predicted; `Gave 24 [Arrow]`. The row's hold: `DRIVE hold PlayerItemHeldEvent+setHeldItemSlot 1->1
item=bow` (PQ5's last hold left slot 1: `0->1 item=crossbow`).
1. `ARMOR slot=HEAD item=empty damage=0 max=0 broken=false`; `CHEST item=chainmail_chestplate`; `LEGS
   item=chainmail_leggings`; `FEET item=chainmail_boots`. **DIFFERENT: HEAD reads `empty` (predicted
   `chainmail_helmet`).** CHEST, LEGS and FEET as predicted.
2. `RELOAD player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 weapon=bow authored=60 resolved=60 start=4408 completesAt=4468`;
   `QUIVER reload player=BaronVonYeetus weapon=bow count=0 pending=24 capacity=24 tick=4408 completesAt=4468`.
   **DIFFERENT: `resolved=60`, `completesAt=<s+60>` (predicted `resolved=30`, `completesAt=<s+30>`).**
3. No `QUIVER reloaded` in the row (it ended at 22:24:56, `DONE ticks=71`). The one that followed,
   `QUIVER reloaded player=BaronVonYeetus count=24 capacity=24 tick=4468`, was logged inside PQ7: `t = s+60`.
   **DIFFERENT (predicted exactly one, `s+30 ≤ t ≤ s+39`).**

### PQ7, AS READ

Staged: `STAGE clear_inventory cleared=2 kept=nexus@8` (so `<k>` = 8); `Given Bow`; `DRIVE hold … 1->0 item=bow`. Then,
in this order: `CMD /rpg rounds 11`; **`QUIVER reloaded player=BaronVonYeetus count=24 capacity=24 tick=4468`** (PQ6's
reload); `REPLY "Quiver: 11/24 (yours, holding bow)"`, as predicted; then every action-bar line to the row's end reads
`➹ 24/24` (the first two at 22:24:58, before the probe).
1. `ITEMS material=arrow count=24 gear=0 slots=[8:24] nexus=24`. **DIFFERENT (predicted `count=11 gear=0 slots=[8:11]
   nexus=11`).** `gear=0` and the slot, 8, as predicted.
- **THE ONE ASK:** `ASK 1 question="Above your hotbar, does the bar read 11/24 while you hold the Bow?" answer="yes"
  ticks=127`. The line carries the question and his answer verbatim: **as predicted**. **Ben's answer, verbatim: `yes`.**
  *(Beside it, for the seat, not a ruling: every server `actionbar` line logged from the `rpg rounds 11` reply to the row's
  end reads `➹ 24/24`, and none reads `11/24`. An AUTO line reads the server, never his client.)*

### THE AFTER-STOP CLAUSES, AND THE FINDING

- `SELFTEST RUN RESTORED xp=13 cell=mage/fire gamemode=SURVIVAL held=0 mana=100.0 … health=100.000 …` names no quiver;
  his `/stop` saved what the run left (24). **The FINDING predicted above (the restore does not put his quiver back)
  reads as predicted**; the count it left is PQ7's 24, not 11 (PQ1's clauses 3 and 4).
- The clean stop: `Stopping server`; `Disabling Rpg v0.1.0-SNAPSHOT`; the `QUIVER save`, `HEALTH SAVE … current=100.000
  writes=100.000` and `MANA SAVE … current=100.000 writes=100.000` lines; `Saving players`; `Saving worlds`; the three
  worlds' chunks saved; `All RegionFile I/O tasks to complete`; the log's last line `[MoonriseCommon] Awaiting
  termination of I/O pool for up to 60s...` (22:25:10). `java.exe count=0` (22:26:14). The boot command exited 0.
- The feeder (booting.md 9a): no `tail` of the booter's own was started in this boot; the count read `1` before the kill
  and **`0`** after.
- **Carried state 12:** his profile file's `quiver` key (`24`) REMOVED; `diff` against the backup's copy: **one line,
  `lastSeenEpochMillis` `1796676913207` → `1796700309638`**; `health 100.0` and `mana 100.0` equal to the backup's.
  **As predicted.**

### DIFFERENT, NOT RULED (the seat rules each)

1. **PQ6.1:** `ARMOR slot=HEAD item=empty` (predicted `chainmail_helmet`).
2. **PQ6.2:** `RELOAD … resolved=60 start=4408 completesAt=4468` and `QUIVER reload … completesAt=4468` (predicted
   `resolved=30`, `completesAt=<s+30>`).
3. **PQ6.3:** no `QUIVER reloaded` in PQ6; the one at `tick=4468` (`s+60`) was logged in PQ7 (predicted one with
   `s+30 ≤ t ≤ s+39`).
4. **PQ7.1:** `ITEMS material=arrow count=24 gear=0 slots=[8:24] nexus=24` (predicted `count=11 … slots=[8:11]
   nexus=11`).
5. **PQ1.3:** `QUIVER save … at=stop count=24 pending=0 saved=24` (predicted `count=11 pending=0 saved=11`).
6. **PQ1.4:** his profile file `"quiver": 24` (predicted `11`).
- **A NOTE, not a DIFFERENT clause: R0k's order, not its count.** the control's reply stands before the `PARSECHECK BEGIN` line. Listed for the
   seat only because a reader may expect the bracket to enclose it; the prediction was by count.

---

## THE SEAT'S RULINGS ON THE READINGS, 2026-12-07 (appended; nothing above is edited)

*(From the seat's brief of 2026-12-07, "RULINGS ON GATE-player-quiver's READINGS, AND ITS RE-RUN GATE", in the seat's
words. The re-run gate is `GATE-player-quiver-R.md`, scenario `player-quiver-r`, on `quiver/k-gate-r`.)*

- **PQ6.1, PQ6.2, PQ6.3: VOID.** The instrument failed. The reading names it: PQ5's last hold left him on slot 1
  (`0->1 item=crossbow`), PQ6's `rpg give chainmail_helmet` did not land in his hand, and `item replace ... armor.head
  from ... weapon.mainhand` copied an empty hand. Three pieces are no set, so the reload was uncut. Re-run as PQ6R.
  THE SEAT'S OWN MISS: it approved the row without the `hold: empty` and `probe_held` that GATE-recovery-chronos.yml
  stages before a worn piece.
- **PQ7.1: A WRONG PREDICTION; THE GAME WAS RIGHT.** Predicted nexus=11, read nexus=24. Source, READ by the seat at
  803a06e9: PlayerQuiver.set (core weapon/PlayerQuiver.java lines 132 to 134) keeps a running reload; PlayerQuiver.read
  settles it by Quiver.reload (core weapon/Quiver.java lines 200 to 202): clamp(11 + 24, 24) = 24. The reading's own
  `QUIVER reloaded ... count=24 ... tick=4468` is PQ6's uncut reload (start=4408, completesAt=4468) maturing after the
  set. The mirror showed his count. CLOSED.
- **PQ1.3, PQ1.4: A WRONG PREDICTION; THE GAME WAS RIGHT.** Predicted 11, read 24. The stop saved his live count, 24, by
  the same source; 24 is not the seed's 30, so a changed count reached his file. CLOSED.
- **THE ASK: VOID.** Its question named 11/24 while every server action-bar line of the row read 24/24. Ben's "yes" is
  recorded and is NOT counted. Re-asked in PQ7R.
- **R0k's order: not a clause.** The count binds; replies are logged in bursts.

### THE TWO READS, VERIFIED BY CC AT `803a06e9` (as the seat's brief requires)

- **`PlayerQuiver.set`, READ** (`git show 803a06e9:core/src/main/java/io/github/butterflysmp/rpg/core/weapon/PlayerQuiver.java`):
  line 132 `public PlayerQuiver set(int arrows, int capacity) {`, line 133 `return new PlayerQuiver(Quiver.clamp(arrows,
  capacity), startedAt, completesAt, pending);`, line 134 `}`: the running reload's three fields are carried. Its
  javadoc, line 131: "A running reload is kept." **`PlayerQuiver.read`**, lines 84 to 87: `if (startedAt.isEmpty() ||
  isReloading(now)) return this;` then `return new PlayerQuiver(Quiver.reload(count, pending, capacity), …)`.
  **As the seat wrote.**
- **`Quiver.reload`, READ** (the same ref, `…/core/weapon/Quiver.java`): line 200 `public static int reload(int loaded,
  int rounds, int capacity) {`, line 201 `return clamp(Math.max(loaded, 0) + Math.max(rounds, 0), capacity);`, line 202
  `}`; `clamp` (lines 83 to 85) is `Math.min(Math.max(proposedLoaded, 0), Math.max(capacity, 0))`, so
  `reload(11, 24, 24)` = `min(35, 24)` = **24. As the seat wrote.** EXECUTED at the boot's own ticks in
  `GatePlayerQuiverRNumbersTest.pq7_theSeatsRuling_theRunningReloadWins` (4408 + 60 = 4468; 11 at 4467; 24 at 4468; 24
  settled at the stop).
- **The cause of PQ6's void (the seat's K2), READ:** `GATE-player-quiver-R.md`, section `## THE CAUSE OF PQ6's VOID,
  READ`. The cause is the one the seat ruled.

**Status line, appended 2026-12-07, on the seat's rulings: R0 PASS. PQ2, PQ3, PQ4 and PQ5 as predicted. PQ1's join and
seed as predicted; PQ1.3 and PQ1.4 CLOSED (a wrong prediction; the game was right). PQ6 VOID, re-run as PQ6R. PQ7.1
CLOSED (a wrong prediction; the game was right). The ask VOID, Ben's "yes" not counted, re-asked in PQ7R. The gate is
completed by GATE-player-quiver-R.md, NOT RUN.**

**Status line, appended 2026-12-08: the seat's rulings of 2026-12-07 stand (PQ6 VOID and re-run as PQ6R; PQ7.1, PQ1.3
and PQ1.4 CLOSED; the first ask VOID and re-asked as PQ7R). GATE-player-quiver-R PASSED on the boot of `3be61db9` (the
seat, 2026-12-08), so the stack's gate is complete. MERGED with the stack (#487 to #498, master `cb7693be`); the notes
are in GATE-player-quiver-R.md, section `## NOTES AFTER THE MERGE OF #487 TO #498`.**
