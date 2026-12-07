# GATE — THE AMMO TOOLTIP, RE-RUN: BEN'S LINE ORDER, AND THE RE-ENCODE LOOKED AT (2026-12-07)

**Status: NOT RUN.** Written 2026-12-07 on `ammotip/f-gate`, before any boot, from the seat's ruling of 2026-12-07
("GATE-ammo-tooltip READ. THE LINE ORDER CHANGES (BEN); RULING 2c'S LOOK IS RE-TAKEN AS A GATE'S ONE ASK"). Editable until
the seat approves its boot; FROZEN from that approval (`gate-rows.md`). The scenario is
`paper/src/main/resources/selftest/GATE-ammo-tooltip-r.yml`; **Ben types `/rpg selftest ammo-tooltip-r`**.
`GATE-ammo-tooltip.md` stays as history; its scenarios stay in the index.

**Game mode: SURVIVAL**, except RE1's creative-and-back, set by the row's own commands; the run's snapshot restores the
mode he started in. **One player online. Typed alone. ONE ask, in RE1. No row wounds Ben. No real-hands row.**

**Ben's words, 2026-12-07 (recorded exactly):** AT1's answer, *"yes, but I'd rather Common line show at the bottom with
the stats right below the name, matching every other item"*; asked afterwards whether anything else looked wrong, *"i
didn't check"*.

**The stack, each branch on the one before, on #479 (`docs/slingshot-notes`):**

| PR | branch | tier | rows here |
|---|---|---|---|
| #480 | `ammotip/a-reads` | LIGHT | none (docs) |
| #481 | `ammotip/b-lines-snapshot` | FULL | none: unit-held; AT1R reads the COUNT through the wire |
| #482 | `ammotip/c-outbound` | FULL | **AT1R** (a SET_SLOT), **RE1** |
| #483 | `ammotip/d-creative` | FULL | **RE1** (the resend on a switch, and no lines in creative) |
| #484 | `ammotip/e-egg-playtest` | LIGHT | none |
| #486 | `ammotip/e2-line-order` | FULL (1: `paper/**/packet/**`) | **AT1R** (the count, 4); the order and the ending are unit-held |
| #485 | `ammotip/f-gate` | LIGHT | this file, its scenario and its R0 script |

**LIGHT PRs, listed by number:** #480, #484, #485.

## UNREAD, WITH THE TEST THAT HOLDS EACH (no hollow row)

- **B1, the order and the ending, colours and italics included:** `AmmoTooltipLinesTest` (the order) and
  `AmmoTooltipGoldenTest` (the golden file of the eight; `theEndingIsGearsEnding_differingOnlyInTheNoun_onEveryTier`,
  the ending against `GearLore.appendRarityFooter` on every tier). The gate reads only the COUNT (`lines=`): gold nugget
  **4** (`theLineCountsAGateNames`).
- **B3, the inbound strip:** UNREAD, as before; no driver sends a creative-slot packet.
  `AmmoTooltipRewriteTest.theStripRemovesTheWholeBlockWithItsBlankLine_andAStacksOwnBlankLineStays`,
  `decorateThenStripIsTheLoreItStartedWith`.
- **What his client draws:** the AUTO readings are of the server's packet decision and of the server's items only
  (`gate-rows.md`, AN AUTO READING). RE1's ask is the one client reading.
- **The armour piece's and the Nexus star's SERVER lore** (the seat's RE1 asks it of every staged item): NOT READ. No
  driver reads the lore of an item that is neither held nor in a menu (`dump` reads `held` or an open menu; `hold`
  selects a weapon, an accessory or a tool by id; `probe_nexus` prints slot, material and amount). **A STOP item: see
  `## FOR THE SEAT`.** Both are still staged, so the forced packet carries them and Ben looks at them.

## WHAT BEN TYPES

After "R0 passed", log in and type, alone: **`/rpg selftest ammo-tooltip-r`**. Stand still and watch. RE1 puts you in
creative and back to survival by itself. **ONE question comes, at the end of RE1:** a gold line first tells you to open
your inventory (E) and hover a few items without clicking (the Gold Nugget, the Short Bow, the Boltor, the chestplate,
the necklace, the pickaxe and the Nexus star); then close it and answer in chat: *"Does everything in your inventory look
normal? (yes / no)"*. Type `/stop` when you have finished.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the seven branches (`ammotip/a-reads` to `ammotip/e-egg-playtest`,
   `ammotip/e2-line-order`, `ammotip/f-gate`), each EQUAL to what the seat diffed; CI green on each by its head commit
   (`gh run list --commit`). `git status --porcelain` prints nothing; `git rev-parse HEAD` equals `ammotip/f-gate`'s.
2a. **`./scripts/check-crlf.sh`**, read whole from a file: its `control:` line and its `CLEAN` line quoted. Anything else
   is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg`, to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`
   named for the boot's date and `-pre-ammo-tooltip-r`, with their file and copy counts. `run\logs\latest.log` copied to
   the scratchpad (R0e's reference), with its first line and its `[Rpg] Build:` line quoted.
5. **His profile, read as it is:** `lifetimeXp` and `level` quoted from his file. **No prediction here leans on them.**
6. Config `dev-pack-on-join: true`; no `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a). The feed file is the start mark. The deployed jar's mtime must
   be NEWER than the mark; then `latest.log`'s first-line time is read; all three are recorded before any other line.
9. R0 read, including R0k's parse check, with 0 players online; **"R0 PASSED" in its own message**; his first `joined the
   game` time reported beside it.
10. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` named and stopped first, then the feeder
   stopped and counted (step 9a); the file comparison against the backup (it writes nothing).

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

*(GATE-ammo-tooltip's R0 as it PASSED on the boot of `e4a2b938`, 2026-12-07, restated for the new heads and counts: R0c,
R0d, R0e's reference, R0f and R0k's list are this gate's own.)*

- **R0a, THE SERVER:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing
  API version 26.3.build.273-stable)`. **Named absence:** no line naming `26.1.2`.
- **R0b, PACKETEVENTS:** `[packetevents] Loading server plugin packetevents v2.14.0`; **no line names `2.13.0`.**
- **R0c:** `[Rpg] Build: <sha>`, `ammotip/f-gate`'s head, shortened; not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs/gates/GATE-ammo-tooltip-R-r0b.ps1` (forward slashes from Git Bash) on
  the DEPLOYED jar:
  - **11 `PRESENT`, 0 `ABSENT`**: `FOOTER_NOUN`, `isBlank`, `BLANK`, the snapshot's `GearLore` (#486); the off-hand line
    (#481); the `AMMOTIP viewer=` line (#482); the resend handler and the creative-slot packet (#483); this gate's `AT1R:`,
    `RE1:` and its index entry (#485);
  - **then 1 `ABSENT`, 0 `PRESENT`**: `AmmoTooltipLines$Line.class` no longer saying `a line needs a segment` (#486);
  - **then 3 `PRESENT`** (controls: the segment's own refusal `a segment needs text`, `GATE-ammo-tooltip.yml`'s `AT6:`,
    `gold_nugget.yml`'s `power: 0.75`);
  - **17 lines** (the two separators included).
  - The offline execution and its control are recorded in #485's body.
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and `Catalogue:`
  line compared WHOLE (timestamps stripped, sorted, `diff`) against the scratchpad copy of the previous boot's log (carried
  state 4). **PREDICTED: no line moves** (12 each side): #486 changes no content file.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 786 scenarios across 87 gates […]`: 784 across 86
  before it, plus this gate's 2 rows; EXECUTED in `SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`, which reads 786.
- **R0g, THE PHAGE SELF-CHECK:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3
  readFor=V_26_3`, at INFO. **Named absence:** no line beginning `UNVERIFIED Phage swell packet`.
- **R0h, NAMED LINES AND NAMED ABSENCES, read before his join, on this boot's log:**
  - **ONE `[Rpg] Recipe 'rpg:slingshot' fits a 2x2 grid; the player's own grid shows no result for it, so it is made at a
    crafting table only.` at INFO**;
  - **0** lines from our plugin at WARN or above (`WARN]: [Rpg]`, `ERROR]: [Rpg]`, `SEVERE`);
  - **0** stack traces naming our package;
  - **0** lines containing `legacy` or `unsupported` (any case) that name `Rpg` or `rpg-0.1.0`, R0f's own line excluded;
  - **0** each of `Refusing`, `Skipping`;
  - **0** lines containing `caught an unhandled exception while calling your listener`, and **0** containing
    `AmmoTooltip` at WARN or above. Both ALSO read over the whole run, after his join.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `PROFILE LOADED` lines, and **0** `AMMOTIP` lines.
- **R0k, THE PARSE CHECK** (booting.md step 5a): EVERY distinct `cmd:` of this scenario, fed to the console as `execute if
  entity @s run <command>`, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, **and one CONTROL row that must
  fail:** `execute if entity @s run kill @e[type=minecraft:item,x=~-1]`. **PREDICTED, by COUNT:** both `[Server]` lines;
  **exactly ONE parse reply in the whole log after `Done`**, the control's (`Expected double`, `…ft:item,x=~-1]<--[HERE]`);
  no other reply. **The twenty commands:** `time set 18000`; `gamerule spawn_mobs false`; `gamerule spawn_phantoms
  false`; `kill @e[tag=selftest,distance=..64]`; `rpg heal 1000000`; `rpg give slingshot`; `item replace entity @s
  weapon.offhand with minecraft:air`; `item replace entity @s hotbar.0 with minecraft:gold_nugget`; `item replace entity
  @s hotbar.0 with minecraft:dirt`; `rpg give short_bow`;
  `rpg give boltor`; `rpg give wither_rot_chestplate`; `rpg give mana_necklace`; `rpg give iron_pickaxe`; `rpg enchant
  clear`; `rpg enchant candidate 0 power`; `rpg enchant level 0 0 3`; `rpg enchant active 0 0`; `gamemode creative`;
  `gamemode survival`.
- **R0l:** `run\config\paper-global.yml` read for `enable-item-obfuscation`: exactly ONE line, reading
  `enable-item-obfuscation: false`. If it reads `true`, STOP.
- **If R0 fails, STOP. No other reading is readable.**

## THE PAD, THE COORDINATES, SAFETY

- Every row stands him at the pad's own stand (the setup's `pad:` and `preflight: "-2 -12 24 12"`). **No row moves him,
  summons a mob, or deals damage.** The only coordinate is the stand: inside the preflighted box and the pad interior, yes.
- Night (`time set 18000`). The trace is on (`trace: on`, the setup's), so `AMMOTIP` is written.

## THE ROWS

**Lines** are READ from the code that writes them: `AmmoTooltipListener` (`AMMOTIP viewer=<name> packet=<P> slot=<S>
material=<bare id> lines=<n>`, one per decorated stack); `SelfTestDrivers.dump` (`HELD <id> <MATERIAL> x<n> name=…
lore=…`); `probe_items` (`ITEMS material= count= gear= slots=[…] nexus=`); `probe_nexus` (`NEXUS slot= material=
amount=`); `SelfTestAsk`. **Slot numbers** of a set-slot for his own inventory: hotbar `36` to `44` (READ,
`InventoryMenu`). **No row presses a weapon**, so no cooldown is owed. **Every AMMOTIP prediction is a COUNT within the
named window.**

### AT1R — THE PREDICTION

**Staging:** AT1's: the Slingshot given and held (hotbar 0), the off hand emptied; then `item replace entity @s hotbar.0
with minecraft:gold_nugget` replaces it with one PLAIN gold nugget; `wait: 4`. **Window for AMMOTIP: the row, START to
DONE. No ask.**

Predicted, in order:
- **Exactly ONE `AMMOTIP viewer=<him> packet=SET_SLOT slot=36 material=gold_nugget lines=4`.** `lines=4`:
  `AmmoTooltipGoldenTest.theLineCountsAGateNames` (+75% Power, +12 Damage, the blank line, Common Ammo).
- **`HELD gold_nugget GOLD_NUGGET x1 name=<not bound> lore=[]`**: the SERVER's item carries no lore.
- **`ITEMS material=gold_nugget count=1 gear=0 slots=[0:1] nexus=0`.**

*If #486 were absent:* `lines=3`. *If the rule is deleted:* no AMMOTIP line.

### RE1 — THE PREDICTION

**Staging (SURVIVAL):** inventory cleared (the Nexus star kept in its slot), off hand emptied; **DIRT into hotbar 0** (a
placeholder: see below); then given, each into the next empty hotbar slot: **the Short Bow** (a pack model,
`assets/rpg/items/bow/short_bow.json`; a quiver of 8), **the Boltor** (a quiver weapon showing its store), **a Wither Rot
Chestplate** (rare, with flavour and a set bonus: the armour with the most display data; **no trimmed or dyed armour
ships**, so none is staged), **a Mana Necklace** (an accessory), **an Iron Pickaxe** (a tool). The Short Bow is held and
given ENCHANT LINES: `rpg enchant clear`, `candidate 0 power`, `level 0 0 3`, `active 0 0` (Power, class ranger, max
level 3). **Then ONE plain gold nugget replaces the dirt in hotbar 0.** Then: `probe_nexus`, `probe_items`, and the server
dumps BEFORE (each of the bow, the Boltor, the necklace and the pickaxe held and dumped). **THE ONE WINDOW_ITEMS:**
`gamemode creative`, `wait: 4`, `gamemode survival`, `wait: 6`: the creative-and-back resend AT6 proved
(`RpgListeners.onAmmoTooltipGameModeChange` re-sends his open view a tick after each switch, decided with the new mode).
Then the dumps AFTER, `probe_nexus`, `probe_items`, the gold line, and THE ASK.

**WHY THE DIRT, AND WHY NOT A CHEAPER WAY (READ, `RpgCommand`).** Five dev commands re-send his whole view
(`updateInventory()`): `rpg enchant …` (`finishEnchant`, the clear included), `rpg refresh`, `rpg rounds`, `rpg durability`
and the gear-score re-mint. **Each EDITS a server item first** (re-mints, rewrites from content, or changes its rounds or
durability), so none can be the forcing packet of a row that compares the server's items before and after; the
creative-and-back resend edits none. And because the enchant edits re-send the view, the nugget arrives only AFTER
them: with dirt in hotbar 0 their packets carry no ammunition and log no AMMOTIP line. *(The first draft of this gate
said no command calls `updateInventory()`. A search refuted it before any commit: 17 main files do.)*

Predicted, in order:
- **NO `AMMOTIP` line from the row's START to the `CMD /item replace entity @s hotbar.0 with minecraft:gold_nugget`
  line** (dirt is not ammunition; the enchant re-sends carry none).
- **Exactly ONE `AMMOTIP viewer=<him> packet=SET_SLOT slot=36 material=gold_nugget lines=4`** from that line to the
  `CMD /gamemode creative` line (the nugget's placement).
- **`NEXUS slot=8 …`**, and the same line, word for word, at the end.
- **`ITEMS material=gold_nugget count=1 gear=0 slots=[0:1] nexus=0`**, and the same at the end.
- **The four `HELD` lines BEFORE** (`short_bow`, `boltor`, `mana_necklace`, `iron_pickaxe`): the Short Bow's lore names
  `Power`.
- **Named absence: NO `AMMOTIP` line between the `CMD /gamemode creative` line and the `CMD /gamemode survival` line**
  (A5: the resend into creative carries the nugget, and a creative viewer gets no lines). *New here:* in AT6 the view
  re-sent into creative was empty.
- **After the `CMD /gamemode survival` line, to the ASK line: exactly ONE `AMMOTIP viewer=<him> packet=WINDOW_ITEMS
  slot=36 material=gold_nugget lines=4`**: the packet WAS re-encoded with every staged item in it.
- **So the row's AMMOTIP lines number exactly TWO**, the SET_SLOT and the WINDOW_ITEMS above.
- **The four `HELD` lines AFTER, each IDENTICAL to its BEFORE line, word for word** (timestamps aside): the re-encode
  changed no server item.
- **Named absence: no line at WARN or above between the row's START and its DONE** (read from the log, any source).
- **THE ASK**, its answer: **the Ben half.** AUTO-PARTIAL: its AUTO half is every line above; its Ben half is *"Does
  everything in your inventory look normal? (yes / no)"*, predicted **yes**. **A "no" is a STOP for the seat** (the seat's
  ruling, 2026-12-07). Anything he says about how items looked is quoted whole.

*If the resend is deleted:* no AMMOTIP line after the switch. *If A5's gate is deleted:* a `WINDOW_ITEMS … lines=4` in
the creative half. *If the re-encode wrote the server's items:* a `HELD` AFTER differs from its BEFORE.

## FOR THE SEAT, NOT A ROW

- **STOP ITEM (RE1): the armour piece's and the Nexus star's SERVER lore are not dumped**, because no driver can read
  them (`## UNREAD`). The seat's RE1 binds "each staged item's SERVER lore unchanged by the held or slot dump before and
  after"; for these two, no slot dump exists. Built: the four held-selectable items dumped; the chestplate and the star
  staged, carried in the forced packet, and looked at by Ben. **For the seat to rule:** accept, or owe a `dump: slot <n>`
  driver (tooling, its own change) before this boot.
- **The resend into creative with a stack in the view** is read here for the first time (RE1's named absence).
- **Every placeholder of the stack, unchanged:** `"Fired from the off hand"`; gray labels and red values; gray for the
  sentence and the off-hand line; the key name `effect_text`. **Retired by Ben's order:** "the rarity line first" and "no
  blank line before the ammo lines".
- **Merchant costs and chat/dialog hovers are not decorated** (the seat's 2a and 2b; OPEN FOR BEN).
- **`PacketListenerBase.bukkit(...)` calls `player.isOnline()` on the Netty thread** before it hops: pre-existing; owed
  in a later stack.

## READINGS — THE BOOT OF `199d9ae1`, 2026-12-07 (appended; nothing above is edited)

Booted on the seat's approval of 2026-12-07 ("BOOT APPROVED FROM ORIGIN. NO MERGE YET.", the heads it diffed ending
`ammotip/f-gate 199d9ae19f43`) and Ben's own "ready". The gate was frozen at `199d9ae1` from that approval. Every clause
is set against its prediction: **as predicted**, **differs** (both quoted), or **void** (why). No clause is ruled here.

### THE BOOT, TICKED (`booting.md` and the CARRIED STATE above)

1. The seat's approval from origin; Ben's "ready", in his own words, in the same message.
2. **The heads,** `git ls-remote --heads origin`, each EQUAL to the seat's list: `master 27157aaaceaa`,
   `docs/slingshot-notes 7b2ccdba70ca`, `ammotip/a-reads 1150b73b9297`, `ammotip/b-lines-snapshot b1839510affd`,
   `ammotip/c-outbound bc5af62233b9`, `ammotip/d-creative d17687c855b4`, `ammotip/e-egg-playtest d4b73b5f68b4`,
   `ammotip/e2-line-order ddee9ea76138`, `ammotip/f-gate 199d9ae19f43`. CI by head commit (`gh run list --commit`):
   `pull_request=success push=success` on each of the seven `ammotip/*`. `git status --porcelain`: nothing;
   `git rev-parse HEAD`: `199d9ae19f431917dbe232104b58a58dadcb94c1`.
2a. `./scripts/check-crlf.sh`, read from its file: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary
   fixture skipped, a mixed text fixture still flagged; the sweep is not blind`; `swept 2413 files … 0 MIXED`;
   `CLEAN -- no file in the sweep is mixed.`
3. **No JVM:** `tasklist` for `java.exe`: 0 (the same count on `explorer.exe`: 1, the instrument's control).
4. **The backup,** a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-07-pre-ammo-tooltip-r`: `world` 194
   files copied of 194 (207183354 bytes each side); `plugins\Rpg` 254 of 254 (1171710 bytes each side). The previous
   `latest.log` copied to the scratchpad: first line `[14:41:20] [ServerMain/INFO]: [bootstrap] Running Java 26 …`,
   `[14:41:25] [Server thread/INFO]: [Rpg] Build: e4a2b938`.
5. **His profile, as it was:** `"level": 1`, `"lifetimeXp": 13`.
6. `dev-pack-on-join: true` (config line 12); `run\rpgfight`: no such directory.
7. **"BOOTING NOW"** sent in its own message with "Ben: do NOT log in until I tell you R0 passed."; Ben answered "ok"
   before the boot command was sent.
8. **The boot,** `tail -n +1 -f <feed> | ./scripts/dev-server.sh --refresh-content`. **The three times:** start mark (the
   feed file) `15:51:58.777`; deployed jar `15:53:03.974`, NEWER than the mark; `latest.log`'s first line
   `[15:53:04] [ServerMain/INFO]: [bootstrap] Running Java 26 …`, after the jar. `Done (5.898s)!` at `15:53:10`, in that log.
9. R0 read whole with 0 players (below); last R0 line read at **15:53:44**, `joined the game` count 0 at that read;
   **"R0 PASSED" sent in its own message.** His first `joined the game`: **15:54:24**, after it.
10. After his `/stop` (15:55:13): the clean-stop lines (below); `java.exe` 0; the booter ran no `tail` of his own (every
   wait was an `until` loop), so the count is the feeder's alone: **1 before the kill, 0 after**; the file comparison
   (below).

### R0 — AS PREDICTED, EVERY LINE

- **R0a:** the Paper line, 1, word for word; lines naming `26.1.2`: 0.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`: 1; lines naming `2.13.0`: 0.
- **R0c:** `[15:53:09] [Server thread/INFO]: [Rpg] Build: 199d9ae1`: the head, not `-dirty`, not `unknown`.
- **R0d,** the script on the DEPLOYED `run\plugins\rpg-0.1.0-SNAPSHOT.jar`: **11 `PRESENT`, 0 `ABSENT`; then 1 `ABSENT`
  (`a line needs a segment`), 0 `PRESENT`; then 3 `PRESENT`; 17 lines.**
- **R0e:** the content-count lines, 12 each side, `diff` empty: no line moves.
- **R0f:** `[Rpg] Selftest: dev server, 786 scenarios across 87 gates […]`: 1.
- **R0g:** the Phage line word for word: 1, at INFO; `UNVERIFIED Phage swell packet`: 0.
- **R0h:** the `rpg:slingshot` 2x2 line at INFO: 1; `[Rpg]` at WARN or above, and `SEVERE`: 0; stack traces naming our
  package: 0; `legacy`/`unsupported` naming `Rpg` or `rpg-0.1.0` (R0f's line excluded): 0; `Refusing`: 0; `Skipping`: 0;
  `caught an unhandled exception while calling your listener`: 0; `AmmoTooltip` at WARN or above: 0. **Over the whole
  run, after his join: both still 0.**
- **R0i:** `[Rpg] FIGHTWORLD sweep path=…\run\world\dimensions\rpgfight folders=0`; `deleting` 0, `orphan` 0.
- **R0j,** before his join: `PROFILE LOADED` 0, `AMMOTIP` 0.
- **R0k:** both `[Server] PARSECHECK BEGIN` and `[Server] PARSECHECK END` (15:53:18); the twenty commands fed as
  `execute if entity @s run <command>`, then the control. **Exactly ONE parse reply in the log after `Done`**, the
  control's: `System chat: Expected double` / `...ft:item,x=~-1]<--[HERE]`; no other reply. As on the boot of `e4a2b938`,
  the control's reply is logged just before the BEGIN line, which is why the prediction is by count.
- **R0l:** `run\config\paper-global.yml`: 1 line, `enable-item-obfuscation: false`.

### THE ROWS

`[Rpg] SELFTEST RUN START ammo-tooltip-r rows=2 selftest=199d9ae1 player=b6ae27e9-…`, 15:54:29; setup `DONE ticks=28`.

**AT1R** (START line 138, DONE `ticks=14` line 159 of the log):
- **One `AMMOTIP … SET_SLOT slot=36 material=gold_nugget lines=4`: AS PREDICTED.**
  `[15:54:31] [Server thread/INFO]: [Rpg] AMMOTIP viewer=BaronVonYeetus packet=SET_SLOT slot=36 material=gold_nugget lines=4`,
  the only AMMOTIP line in the row.
- **`HELD … lore=[]`: AS PREDICTED.** `SELFTEST ammo-tooltip-r AT1R HELD gold_nugget GOLD_NUGGET x1 name="Gold Nugget" [white] lore=[]`.
- **`ITEMS`: AS PREDICTED.** `SELFTEST ammo-tooltip-r AT1R ITEMS material=gold_nugget count=1 gear=0 slots=[0:1] nexus=0`.

**RE1** (START line 160; nugget `CMD` line 204; `CMD /gamemode creative` line 220; `CMD /gamemode survival` line 223;
`ASK` line 258; `DONE ticks=787` line 337):
- **No AMMOTIP from START to the nugget's `CMD`: AS PREDICTED** (0; the four enchant replies, lines 200 to 203, carry none).
- **One SET_SLOT from the nugget to the creative `CMD`: AS PREDICTED.** Line 208,
  `[15:54:32] [Server thread/INFO]: [Rpg] AMMOTIP viewer=BaronVonYeetus packet=SET_SLOT slot=36 material=gold_nugget lines=4`.
- **`NEXUS`, the same at the end: AS PREDICTED.** `RE1 NEXUS slot=8 material=nether_star amount=1`, lines 211 and 236,
  identical.
- **`ITEMS`, the same at the end: AS PREDICTED.** `RE1 ITEMS material=gold_nugget count=1 gear=0 slots=[0:1] nexus=0`,
  lines 212 and 237, identical.
- **The four `HELD` lines BEFORE; the bow names `Power`: AS PREDICTED.** Whole:
  - `RE1 HELD short_bow BOW x1 name="Short Bow" [white] italic lore=["Power III" [gray]; "" []; "Kinetic" [white]; "Gear Score: 100" [gray, aqua]; "Quiver: 0/8" [gray]; "" []; "Ranged Damage: 18.4" [gray, red]; "Draw Time: 0.6s" [gray, red]; "" []; "Short to draw." [gray] italic; "Shorter to answer." [gray] italic; "" []; "Common Ranged Weapon" [white]]`
  - `RE1 HELD boltor CROSSBOW x1 name="Boltor" [white, green] italic lore=["Kinetic" [white]; "Gear Score: 100" [gray, aqua]; "Magazine: 0/8" [gray]; "" []; "Ranged Damage: 19" [gray, red]; "Attack Speed: 1.3" [gray, red]; "" []; "Eight bolts, then three seconds" [gray] italic; "of being a person holding a crossbow." [gray] italic; "" []; "Uncommon Ranged Weapon" [green]]`
  - `RE1 HELD mana_necklace LAPIS_LAZULI x1 name="Mana Necklace" [white] italic lore=["Mana Bank I" [gray]; "" []; "Mana: +10" [gray, blue]; "Universal accessory" [gray]; "" []; "A deep blue stone on a fine chain." [gray] italic; "It holds what you spend." [gray] italic; "" []; "Common Accessory" [white]]`
  - `RE1 HELD iron_pickaxe IRON_PICKAXE x1 name="Iron Pickaxe" [white] italic lore=["" []; "Common Pickaxe" [white]]`
- **No AMMOTIP between the creative and survival `CMD`s: AS PREDICTED** (0).
- **One WINDOW_ITEMS after the survival `CMD`, to the ASK: AS PREDICTED.** Line 226,
  `[15:54:32] [Server thread/INFO]: [Rpg] AMMOTIP viewer=BaronVonYeetus packet=WINDOW_ITEMS slot=36 material=gold_nugget lines=4`.
- **The row's AMMOTIP lines number TWO: AS PREDICTED** (lines 208 and 226).
- **The four `HELD` AFTER, each IDENTICAL to its BEFORE: AS PREDICTED.** Compared as whole strings, timestamps stripped:
  213 vs 229 (402 chars), 215 vs 231 (421), 217 vs 233 (353), 219 vs 235 (163): all four identical.
- **No line at WARN or above from START to DONE: AS PREDICTED** (0 in lines 160 to 337; 0 in the whole log).
- **THE ASK, the Ben half:** `RE1 ASK 1 question="Does everything in your inventory look normal? (yes / no)" answer="yes"
  ticks=761`. **Ben's answer, verbatim, from chat:** `[15:55:11] [Async Chat Thread - #1/INFO]: <BaronVonYeetus> yes`.
  He said nothing else in chat, and nothing else about how any item looked; in this session, after `/stop`, he wrote
  `done`. The TELL line was logged at 15:54:33 and the answer at 15:55:11 (761 ticks after the ask began). He did not
  say he had not looked, so the question was not repeated (the seat's ruling 5).

`SELFTEST RUN FINISHED`, 15:55:11. **He did not play after DONE:** his `/stop` came at 15:55:13.

### AMMOTIP OUTSIDE THE ROWS' TRACE (predicted 0)

**0.** The log holds 3 `AMMOTIP` lines in all: line 155 (AT1R), lines 208 and 226 (RE1).

### RULING 2c: THE RE-ENCODE OF THE OTHER STACKS

- **Lines at WARN or above from `packetevents`, or naming an encoder, decoder, codec or component: 0.** Every line in
  the log containing `packetevents`, `encoder`, `decoder`, `codec` or `component` (any case), quoted whole: the plugin
  list's ` - packetevents (2.14.0)`, and at INFO: `[packetevents] Loading server plugin packetevents v2.14.0`, `Loading
  packetevents...`, `Loading block mappings for V_26_3/23...`, `Finished loading block mappings for V_26_3/23 in
  177.7317ms`, `Loaded packetevents v2.14.0`, `Enabling packetevents v2.14.0`, `Checking for updates, please wait...`,
  `You are running the latest release: 2.14.0`, `Disabling packetevents v2.14.0`. None names an encoder, decoder, codec or
  component.
- **Did Ben report anything wrong: no.** His answer was "yes", with no remark.

### LINES AT WARN OR ABOVE

**0** in the whole log (`/WARN]`, `/ERROR]`, `SEVERE`).

### THE RESTORE, THE STOP AND THE FILE COMPARISON

- **The capture and the restore,** whole:
  `SELFTEST RUN CAPTURED armour=0 offhand=0 class=mage accessories=[-,-,-,-] discoveries=12 vanilla_total=6206 builds=[ranger/fire:Q=ultimate_placeholder_ranger,L=recall,R=solar_lance,asp=updraft|-,frag=fragment_ember_cache|-|-|-;melee/fire:Q=ultimate_placeholder_melee,L=sunder,R=active_placeholder_melee,asp=-|-,frag=-|-|-|-] souls=0 time=1000 weather=clear`;
  `SELFTEST RUN RESTORED xp=13 cell=mage/fire gamemode=SURVIVAL held=0 mana=100.0 trace=false spawn_mobs=false time=1000 weather=clear blocks=0 blocksBack=0/0 mobsRemoved=0 orbsRemoved=0 keep_inventory=false immediate_respawn=false difficulty=NORMAL health=100.000 vanilla_xp=98+0.968 spawn_phantoms=true max_summons_base=null saturation=0.0 souls=0 vanilla_total=6206 discoveries=12 accessories=[-,-,-,-] builds=[…the same as captured…] armour=0 offhand=0 summons=0 fused=0 blink=none party=none waypoints=none drag_tick=false`;
  `SELFTEST RUN HEALTH saved=100.000 customHP=100.000/100.000 wrote=none`. Discoveries 12 before and after (RE1's four
  "Added to your Catalogue" were undone).
- **The clean stop:** `Stopping server`, `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`, `HEALTH SAVE … current=100.000`,
  `MANA SAVE … current=100.000`, `[packetevents] Disabling packetevents v2.14.0`, `Saving players`, `Saving worlds`, the
  three dimensions' `Saved … chunks` and `Halted I/O scheduler` lines, `All RegionFile I/O tasks to complete`.
  `java.exe` after: 0.
- **The file comparison,** `diff -rq` of the backup against `run` (it writes nothing):
  - `plugins\Rpg`: 254 files each side; **1 differs**, his profile
    `players\b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`, **in one field only:** `"lastSeenEpochMillis": 1796672924097`
    → `1796676913207`. No content file differs (the backup was taken after the previous boot's refresh).
  - `world`: 194 files each side, none added or removed; **22 differ**, each a file vanilla writes on a save: the four
    overworld `region\*.mca` and four `entities\*.mca`; `raids.dat` ×3; `weather.dat`; `world_clocks.dat` ×2 (nether,
    end); `level_overrides.dat` ×3; `level.dat`, `level.dat_old`; his `players\data\…dat`, `…dat_old`; his
    `players\stats\…json`. Their contents are binary NBT and were not read.

### OWED, RECORDED ON THE SEAT'S RULING 2 (2026-12-07)

- **A `dump: slot <n>` selftest driver is OWED TOOLING.** RE1 could not dump the chestplate's and the Nexus star's
  SERVER lore (no driver reads a slot that is neither held nor in an open menu). The seat accepted that for this gate
  because both were staged, carried in the forced packet and shown to Ben, and the route never writes a server item by
  construction (A8's pin).

**Status line, appended 2026-12-07, on the seat's ruling of the same day ("GATE-ammo-tooltip-R READ"): PASS. R0 PASS;
AT1R PASS; RE1 PASS, every AUTO clause, and its ask: Ben's "yes". The stack: PASS.**

## NOTES AFTER THE MERGE OF #479 TO #486, 2026-12-07 (dated notes; appended; nothing above is edited)

### THE SEAT'S RULINGS ON THE READINGS (2026-12-07)

1. **GATE-ammo-tooltip-R: R0 PASS; AT1R PASS; RE1 PASS, every AUTO clause.** RE1's ask: Ben's "yes", 38 seconds after
   the instruction, with no remark. Not asking again was right.
2. **Ruling 2c is CLOSED.** The log half was clean on both boots (0 lines at WARN or above; no line naming an encoder,
   decoder, codec or component), and the eyes half was taken as RE1's ask. **PacketEvents' re-encode of the other
   stacks in a decorated packet is WITNESSED for the kinds staged:** a modelled, enchanted bow (the Short Bow, Power
   III); a store weapon (the Boltor); an armour piece (a Wither Rot Chestplate); an accessory (a Mana Necklace); a tool
   (an Iron Pickaxe); the Nexus star.
   **Kinds NOT staged, so still unwitnessed:** our melee weapons; our mage weapons (staves, tomes, lanterns); shields;
   summoner items; armour with a trim or a dye (none ships); vanilla stacks that carry their own data (written books,
   maps, banners, potions, fireworks, player heads, filled bundles, shulker boxes with contents); an item renamed at an
   anvil; enchanted books; a carried (cursor) stack and a merchant offer beside decorated ammunition.
3. **The two gates stand as:** GATE-ammo-tooltip (every AUTO clause PASS; the line order changed on Ben's word; ruling
   2c's look not taken there) and GATE-ammo-tooltip-R (PASS). Each has its status line appended. **The stack: PASS.**

### THE MERGE RECORD

**Merge approved 2026-12-07:** Ben, in his own words, "good to merge"; the seat's merge approval of #479 to #486, bottom-up
#479, #480, #481, #482, #483, #484, #486, #485, by `.claude/skills/merge-procedure`. **Master `f1a4fce0`, tree
`2ca37a0e41774c1582fc58cc06ea5b4626ce1b09`, EQUAL to the seat's required end state.**

- **Every ORIGINAL tip was recorded before the first squash** and read EQUAL to the seat's list on the wire, with every
  PR's GitHub base: master for #479; the PR below for every other (#486 on #484's branch, #485 on #486's); each tip an
  ancestor of the next. `delete_branch_on_merge` is `false`. The f-gate tip's tree read `2ca37a0e…` before any squash.
- **The subject check's control ran first, inside the repo:** every STOP case printed `STOP` (` (#396)`, `(#396)`, the
  #400, #450, #430 and `(Not Run)` NOT RUN shapes, the drive path, and the out-of-repo call, which printed
  `[ (#396)]`); `/party …`, `cannot run` and #479's real title passed. Every title, read back from the remote, passed
  except #485's (`… NOT RUN …`), squashed under the seat's own subject, which passed. *(A first pre-check of #480 to
  #484 printed `STOP` five times because the function was not yet loaded in that shell; re-run loaded, all five
  passed.)*
- **Each rebase was `--onto origin/master` from the ORIGINAL tip of the PR below it**, by script, lease-pushed on the
  PR's own original tip, the wire read before and after. Each read counts 1 and 1 (7 and 7 for #485), patch ids EQUAL,
  tree EQUAL; any other reading would have stopped the script.
- **Each squash was taken with `--match-head-commit`** after both CI runs on that exact head completed success, and the
  PR's checks, bound to that head, read `build COMPLETED SUCCESS` twice. Each squash's tree read EQUAL to the head's,
  and each squash body on master was compared with the file it was written from: equal for all eight.
- **Each next PR was retargeted to master BEFORE its base was deleted**, and read back `OPEN base=master`.
- **Each `check-absorbed` verdict was written to a file and read WHOLE before the delete**, which ran as its own
  command; every verdict read `control: PASS` and `ABSORBED at <the squash>`, and was posted in its PR's conversation;
  the wire read 1 ref before each delete and 0 after.
- **#482 never stood on master alone:** #483 was squashed directly after it, in the same run.

| PR | squash | subject as read back | head squashed (rebased from) | patch id | tree | CI runs (push, pull_request) |
|---|---|---|---|---|---|---|
| #479 | `17a543ae` | GATE-slingshot-R2: notes after the merge of #467 to #478, the rulings, the merge record, open, next, owed (#479) | `7b2ccdba` (no rebase) | n/a | `6cb0798c` | 47770938161, 47770944938 |
| #480 | `b27f3495` | Ammo tooltip 1: the reads (P1 to P5) for a display-only rewrite of outbound item packets (#480) | `a68d895c` (`1150b73b`) | `09ff2ca4` | `28af0dd9` | 47918297258, 47918317887 |
| #481 | `d67ebf47` | Ammo tooltip 2: the threading ruling; A1 the lines (core) and A2 the snapshot (#481) | `0e890b96` (`b1839510`) | `ce309ff4` | `ab28eb2a` | 47918863501, 47918880796 |
| #482 | `18848e7e` | Ammo tooltip 3: the outbound listener (A3, A4, A7, A8) (#482) | `ec5bb2a5` (`bc5af622`) | `253ae97e` | `a91aeb4c` | 47919408151, 47919419831 |
| #483 | `bff14204` | Ammo tooltip 4: creative (A5, A6): no lines in creative, the resend, the inbound strip (#483) | `8fe83c14` (`d17687c8`) | `27621de5` | `9d9cf61f` | 47919932548, 47919947206 |
| #484 | `e7f8b0b2` | Ammo tooltip 5: egg.yml's comment to Ben's ruling; PLAYTEST lines (#484) | `5badad83` (`d4b73b5f`) | `7c9c391a` | `a96198ac` | 47920400507, 47920417375 |
| #486 | `24246ffb` | Ammo tooltip 5b: Ben's line order: stats first, then gear's own ending (blank line, "<Rarity> Ammo") (#486) | `59a86730` (`ddee9ea7`) | `b12649f8` | `1e64220d` | 47920953813, 47920966998 |
| #485 | `f1a4fce0` | GATE-ammo-tooltip: two boots; the line order changed on Ben's word; the re-encode witnessed by his eyes; R PASS (#485) | `cdc94693` (`040b33c4`) | seven, EQUAL in order (`fec4c2c9` … `0b2a3815`) | `2ca37a0e` | 47921447861, 47921459774 |

No STOP; no CI re-run. At the end the remote held one branch, `master`, and no PR was open.

### OPEN FOR BEN, ONE LIST

- **"Fired from the off hand"**, the off-hand ammunition's line (the seat's wording).
- **Gray labels and red values** on the stat lines.
- **Merchant costs are not decorated** (only a trade's output is).
- **Chat and dialog item hovers are not decorated.**
- **No lines for a creative viewer, in the creative tabs, in the recipe book, on a dropped item or in an item frame.**
- **The items already open in GATE-slingshot-R2's notes:** that file's section `### OPEN FOR BEN, ONE LIST`.

### NEXT, WITH BEN'S WORDS EXACTLY

- **Expanded Quiver for bows only, and a magazine enchant:** *"we will rework extended quiver enchant to only be for bows
  and make a new magazine increasing enchantment for crossbows later."*
- **More ammunition types:** *"I'll have more ammo types later"*.
- **The dev 2-second bow** (`dev_long_bow`) removed, on his word.

### OWED TOOLING AND FINDINGS

- **A `dump: slot <n>` selftest driver** (RE1 could not dump the chestplate's or the Nexus star's server lore).
- **A held dump that lists an item's keys** (its `PublicBukkitValues`), so a row can read what makes a stack ours.
- **`PacketListenerBase.bukkit(...)` calls `player.isOnline()` on the Netty thread** before it hops (pre-existing;
  reported in #483).
- **A driver for the inbound creative packet:** the strip (A6, B3) is UNREAD on a server; unit tests hold it.
- **A content reload for ammunition:** `AmmoTooltipHolder` is ready for one; nothing publishes a second snapshot today.
- **The list already owed:** GATE-slingshot-R2's notes, section `### OWED TOOLING`. Its `egg.yml` item is CLOSED by
  #484.
