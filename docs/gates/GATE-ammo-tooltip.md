# GATE — THE AMMO TOOLTIP ON THE ITEMS THEMSELVES (S8, 2026-12-07)

**Status: NOT RUN.** Written 2026-12-07 on `ammotip/f-gate`, before any boot, from the seat's brief of 2026-12-07 (route
(ii) of `docs/accounts/slingshot-reads.md`; the reads are `docs/accounts/ammo-tooltip-reads.md`). Editable until the seat
approves its boot; FROZEN from that approval (`gate-rows.md`). The scenario is
`paper/src/main/resources/selftest/GATE-ammo-tooltip.yml`; **Ben types `/rpg selftest ammo-tooltip`**.

**Game mode: SURVIVAL** in AT1 to AT5. **AT6 is CREATIVE, then SURVIVAL**, set by the row's own commands; the run's
snapshot restores the mode he started in (`SelfTestSnapshot`: `gameMode` captured and set back). **One player online.
Typed alone. ONE ask, in AT1. No row wounds Ben.**

**Ben's words (recorded exactly, as the brief relayed them):** 2026-12-06: *"4. I want to give ammo both rarities and
stats. The following stats: Damage, and Power"* / *"6. Everything is common for now. The tool tip should say \"Rarity\"
Ammo"* / on where the stats show: *"7. A"* / after the STOP's four options: *"2. They should be listed on the actual items
used for ammo."* He has been told the three limits: no lines for a creative viewer; none in the creative tabs or the
recipe book; none on a dropped item or a frame.

**The stack, each branch on the one before, on #479 (`docs/slingshot-notes`):**

| PR | branch | tier | rows here |
|---|---|---|---|
| #480 | `ammotip/a-reads` | LIGHT | none (docs) |
| #481 | `ammotip/b-lines-snapshot` | FULL (1: `paper/**/packet/**`; 5: the key `effect_text`) | none: the lines are unit-held (below); AT1 and AT5 read their COUNTS through the wire |
| #482 | `ammotip/c-outbound` | FULL (1; 3: a PacketEvents listener; 5) | **AT1 to AT5** |
| #483 | `ammotip/d-creative` | FULL (1: `packet/**`, `RpgListeners.java`; 3) | **AT6** |
| #484 | `ammotip/e-egg-playtest` | LIGHT | none |
| #485 | `ammotip/f-gate` | LIGHT | this file, its scenario and its R0 script |

**LIGHT PRs, listed by number:** #480, #484, #485.

## UNREAD, WITH THE TEST THAT HOLDS EACH (no hollow row)

- **A1, the lines' words, order, numbers and colours:** `AmmoTooltipLinesTest` (8) and `AmmoTooltipGoldenTest` (the golden
  file of the eight shipped entries, every segment `italic: false`). The gate reads only the COUNT each line carries
  (`lines=`), which those tests execute: gold nugget **3**, red dye **4**.
- **A2, the one volatile reference:** `AmmoTooltipGoldenTest.theHoldersOneReferenceIsVolatile` (reflection).
- **A4, never decorated twice:** `AmmoTooltipRewriteTest.aStackAlreadyEndingWithItsLinesIsNotDecoratedAgain`.
- **A6, the inbound strip:** no driver sends a creative-slot packet. `AmmoTooltipRewriteTest.theStripRemovesExactlyTheTrailingLines`,
  `theStripNeverFiresUnlessTheLoreEndsThatWay`, `decorateThenStripIsTheLoreItStartedWith`; the glue by
  `AmmoTooltipSourceTest.theStripWorksOnACopy_andAnEmptiedLoreDropsThePatch`.
- **A8, the server's item untouched:** `AmmoTooltipSourceTest` (the listener's whole surface; its control on `PlainItems`).
  AT1's held dump reads the server's item for the one row that can.
- **The cursor, the carried item, the player-inventory set and a merchant's offers:** no driver opens a trade or holds a
  stack on the cursor. The decision is the one AT1 to AT5 read (`AmmoTooltipRewrite.decorate`); the per-packet glue is
  read only for `SET_SLOT` (AT1 to AT5) and `WINDOW_ITEMS` (AT6). The trade is a `docs/PLAYTEST.md` line.
- **No leak to another viewer:** needs a second player. READ (`ammo-tooltip-reads.md` P2: one channel's encoded buffer).
- **What his client draws** (white, gray and red, not italic): the AUTO reading is of the server's packet decision only
  (`gate-rows.md`, AN AUTO READING). AT1's ask is the one client reading; the rest is `docs/PLAYTEST.md`.
- **PacketEvents' re-encode of the other stacks in a decorated packet** (STOP item 3 of the reads): UNVERIFIED. AT6's
  resend re-encodes his whole inventory view; nothing on the server can read what his client then holds.
- **"No key of ours" on the server's item:** the held dump prints the item's id (`WeaponItems.weaponId`, an accessory or
  the stone, else the material) and its lore; it does not list keys. AT1 binds `gold_nugget` as the id and `lore=[]`,
  which shows no weapon, accessory or stone key and no lore; it cannot show the absence of every key. A key-listing dump
  is owed tooling, not built here.

## WHAT BEN TYPES

After "R0 passed", log in and type, alone: **`/rpg selftest ammo-tooltip`**. Stand still and watch. **ONE question comes in
AT1:** *"Does the Gold Nugget in your inventory show Common Ammo?"*: open your inventory (E), hover the Gold Nugget in the
first hotbar slot without clicking, close the inventory, and answer yes or no in chat. Nothing else asks for your hands.
AT6 puts you in creative and back to survival by itself. Type `/stop` when you have finished.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the six branches (`ammotip/a-reads` to `ammotip/f-gate`), each EQUAL to
   what the seat diffed; CI green on each by its head commit (`gh run list --commit`). `git status --porcelain` prints
   nothing; `git rev-parse HEAD` equals `ammotip/f-gate`'s.
2a. **`./scripts/check-crlf.sh`**, read whole from a file: its `control:` line and its `CLEAN` line quoted. Anything else
   is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg`, to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`
   named for the boot's date and `-pre-ammo-tooltip`, with their file and copy counts. `run\logs\latest.log` copied to the
   scratchpad (R0e's reference), with its first line and its `[Rpg] Build:` line quoted.
5. **His profile, read as it is** (Ben, 2026-12-06: "Assume any command I run is" intentional): `lifetimeXp` and `level`
   quoted from his file. **No prediction here leans on his XP or level.**
6. Config `dev-pack-on-join: true`; no `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a). The feed file is the start mark. The deployed jar's mtime must be
   NEWER than the mark; then `latest.log`'s first-line time is read; all three are recorded before any other line.
9. R0 read, including R0k's parse check, with 0 players online; **"R0 PASSED" in its own message**; his first `joined the
   game` time reported beside it.
10. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` named and stopped first, then the feeder
   stopped and counted (step 9a); the file comparison against the backup (it writes nothing).

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

*(GATE-slingshot-R2's R0 as it PASSED on the boot of `631151b6`, 2026-12-07, restated: R0c, R0d, R0e, R0f, R0h's two new
absences, R0k and R0l are this gate's own.)*

- **R0a, THE SERVER:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing
  API version 26.3.build.273-stable)`. **Named absence:** no line naming `26.1.2`.
- **R0b, PACKETEVENTS:** `[packetevents] Loading server plugin packetevents v2.14.0`; **no line names `2.13.0`.**
- **R0c:** `[Rpg] Build: <sha>`, `ammotip/f-gate`'s head, shortened; not `-dirty`, not `unknown` (UNBOUND: STOP). The tree
  it was built from is named in the report.
- **R0d, THE JAR'S BYTES:** `powershell -File docs\gates\GATE-ammo-tooltip-r0b.ps1` on the DEPLOYED jar:
  - **14 `PRESENT`, 0 `ABSENT`**: the lines, the snapshot, the holder, the loader's `effect_text`, the two sentences in
    `egg.yml` and `dye.yml` (#481); the `AMMOTIP viewer=` line, `PublicBukkitValues`, the registration (#482); the
    compare-and-set, the resend handler, the creative-slot packet (#483); this gate's `AT1:` and `AT6:` (#485);
  - **then 1 `ABSENT`, 0 `PRESENT`**: `egg.yml` no longer saying `OPEN FOR BEN` (#484);
  - **then 3 `PRESENT`** (controls: `gold_nugget.yml`'s `power: 0.75`, `PlainItems.class`'s `isPlain`,
    `GATE-slingshot-r2.yml`'s `SL6R:`);
  - **20 lines** (the two separators included).
  - The offline execution and its control are recorded in #485's body (the packaged jar of this branch's tree, and
    `631151b6`'s jar for the control).
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and `Catalogue:`
  line compared WHOLE (timestamps stripped, sorted, `diff`) against the scratchpad copy of the previous boot's log (carried
  state 4). **PREDICTED: no line moves** (12 each side): the stack adds a key to two ammunition files and no file;
  `Loaded 8 ammo type(s) covering 23 item(s)` is unchanged (`AmmoContentTest`).
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 784 scenarios across 86 gates […]`: 778 across 85
  before it, plus this gate's 6 rows; EXECUTED in `SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`, which reads 784.
- **R0g, THE PHAGE SELF-CHECK:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3
  readFor=V_26_3`, at INFO. **Named absence:** no line beginning `UNVERIFIED Phage swell packet`.
- **R0h, NAMED LINES AND NAMED ABSENCES, read before his join, on this boot's log:**
  - **ONE `[Rpg] Recipe 'rpg:slingshot' fits a 2x2 grid; the player's own grid shows no result for it, so it is made at a
    crafting table only.` at INFO**;
  - **0** lines from our plugin at WARN or above (`WARN]: [Rpg]`, `ERROR]: [Rpg]`, `SEVERE`);
  - **0** stack traces naming our package;
  - **0** lines containing `legacy` or `unsupported` (any case) that name `Rpg` or `rpg-0.1.0`, R0f's own line excluded;
  - **0** each of `Refusing`, `Skipping`;
  - **NEW: 0** lines containing `caught an unhandled exception while calling your listener` (PacketEvents' own words when
    a listener throws, READ: `EventManager.callEvent`), and **0** containing `AmmoTooltip` at WARN or above. These two
    are ALSO read over the whole run, after his join: a throw in the listener would be logged there and the packet passed
    unchanged.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `PROFILE LOADED` lines, and **0** `AMMOTIP` lines (no viewer yet).
- **R0k, THE PARSE CHECK** (booting.md step 5a): EVERY distinct `cmd:` of this scenario, fed to the console as `execute if
  entity @s run <command>`, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, **and one CONTROL row that must
  fail:** `execute if entity @s run kill @e[type=minecraft:item,x=~-1]`. **PREDICTED, by COUNT:** both `[Server]` lines;
  **exactly ONE parse reply in the whole log after `Done`**, the control's (`Expected double`, `…ft:item,x=~-1]<--[HERE]`);
  no other reply. **The sixteen commands:** `time set 18000`; `gamerule spawn_mobs false`; `gamerule spawn_phantoms
  false`; `kill @e[tag=selftest,distance=..64]`; `rpg heal 1000000`; `rpg give slingshot`; `item replace entity @s
  weapon.offhand with minecraft:air`; `item replace entity @s hotbar.0 with minecraft:gold_nugget`; `item replace entity @s
  hotbar.0 with minecraft:gold_nugget 2`; `give @s minecraft:gold_nugget 3`; `rpg critchance -1`; `item replace entity @s
  hotbar.0 with minecraft:dirt`; `item replace entity @s weapon.offhand with minecraft:red_dye`; `item replace entity @s
  hotbar.4 from entity @s weapon.offhand`; `gamemode creative`; `gamemode survival`.
- **R0l, P3'S DEPENDENCY, NEW:** `run\config\paper-global.yml` read for `enable-item-obfuscation`: exactly ONE line, reading
  `enable-item-obfuscation: false`. If it reads `true`, STOP: custom data may be dropped from the wire and every keyed
  item would read plain (`ammo-tooltip-reads.md` P3).
- **If R0 fails, STOP. No other reading is readable.**

## THE PAD, THE COORDINATES, SAFETY

- Every row stands him at the pad's own stand (the setup's `pad:` and `preflight: "-2 -12 24 12"`). **No row moves him,
  summons a mob, or deals damage.** The only coordinate is the stand: inside the preflighted box and the pad interior, yes.
- Night (`time set 18000`, the setup's). The trace is on (`trace: on`, the setup's, which is `/rpg mobtrace`'s switch:
  `SelfTestDrivers.trace` toggles `nameplates`' trace), so `AMMOTIP` is written.

## THE ROWS

**Lines** are READ from the code that writes them: `AmmoTooltipListener.onPacketSend` and `trace`
(`AMMOTIP viewer=<name> packet=<P> slot=<S> material=<bare id> lines=<n>`, one per decorated stack, logged a tick later
through the viewer's thread); `SelfTestDrivers.dump` (`HELD <id> <MATERIAL> x<n> name=… lore=…`, `lore=[]` when empty);
`SelfTestStaging.itemsLine` (`ITEMS material= count= gear= slots=[<storage slot>:<count>, …] nexus=`); `SelfTestAsk`.
**The slot numbers** a set-slot names for his own inventory are READ (`InventoryMenu`): hotbar `36` to `44`, off hand `45`.
**No row presses a weapon**, so no cooldown is owed. **Every AMMOTIP prediction is a COUNT within the named window:** a row
binds its AMMOTIP lines and no others of that kind.

### AT1 — THE PREDICTION

**Staging:** the Slingshot given and held (hotbar 0, selected), the off hand emptied; then `item replace entity @s hotbar.0
with minecraft:gold_nugget` replaces it with one PLAIN gold nugget; `wait: 4`. **Window for AMMOTIP: from the row's START
to its ASK line.**

Predicted, in order:
- **Exactly ONE `AMMOTIP viewer=<him> packet=SET_SLOT slot=36 material=gold_nugget lines=3`.** `lines=3`:
  `AmmoTooltipGoldenTest` (Common Ammo, +75% Power, +12 Damage).
- **`HELD gold_nugget GOLD_NUGGET x1 name=<not bound> lore=[]`**: the SERVER's item carries no lore (A3/A8).
- **`ITEMS material=gold_nugget count=1 gear=0 slots=[0:1] nexus=0`.**
- **The ASK line** with his answer: **the Ben half**. This row is AUTO-PARTIAL: its AUTO half is the three lines above; its
  Ben half is *"Does the Gold Nugget in your inventory show Common Ammo?"*, predicted **yes**.

*If the rule is deleted* (no listener, or no decoration): **no AMMOTIP line**, and the ask reads no. *If the server's item
were written* (route (i)): `lore=[…]` not empty. *Source:* `AmmoTooltipRewriteTest.aPlainAmmunitionStackGainsItsLines`.

### AT2 — THE PREDICTION

**Staging:** as AT1, then `item replace entity @s hotbar.0 with minecraft:gold_nugget 2`, `wait: 4`, `give @s
minecraft:gold_nugget 3`, `wait: 4`. Two and three: no two quantities equal.

Predicted, in order:
- **Exactly TWO `AMMOTIP viewer=<him> packet=SET_SLOT slot=36 material=gold_nugget lines=3`**, one after each command.
- **`ITEMS material=gold_nugget count=5 gear=0 slots=[0:5] nexus=0`**: ONE stack of the summed count. INFERRED (vanilla
  `Inventory.add`, not read for this gate): the given nuggets go to the selected slot first when it holds the same item.

*If the server's items were written* (route (i), what this route exists to avoid): the given 3 would not merge with the
staged 2 (`slots=[0:2, 1:3]`, or wherever the first empty slot is). *Source:* `ammo-tooltip-reads.md` P2 and
`slingshot-reads.md` (i).

### AT3 — THE PREDICTION

**Staging:** as AT1 but no nugget placed; `rpg critchance -1` mints the `crit_chance_boost_TEMP` dev item (a GOLD_NUGGET
carrying `rpg:crit_chance_boost_temp`) into hotbar slot 1, the first empty storage slot after the Slingshot in slot 0
(GATE-slingshot-R2 SL6R read it there); `wait: 4`.

Predicted:
- **`ITEMS material=gold_nugget count=1 gear=0 slots=[1:1] nexus=0`**: the item arrived (the absence below is not hollow).
- **Named absence: NO `AMMOTIP` line in the row.**

*If the rule is deleted* (the plain check): `AMMOTIP viewer=<him> packet=SET_SLOT slot=37 material=gold_nugget lines=3`.
*Source:* `AmmoTooltipRewriteTest.aStackOfOursIsUntouched`, `plainIsNoKeyInOurNamespace_overTheWiresCustomData`.

### AT4 — THE PREDICTION

**Staging:** as AT1, with `minecraft:dirt` in hotbar 0; `wait: 4`.

Predicted:
- **`ITEMS material=dirt count=1 gear=0 slots=[0:1] nexus=0`.**
- **Named absence: NO `AMMOTIP` line in the row.**

*If the rule is deleted* (the ammunition check): a line for `material=dirt`. *Source:*
`AmmoTooltipRewriteTest.aStackThatIsNotAmmunitionIsUntouched`.

### AT5 — THE PREDICTION

**Staging:** as AT1's first steps; then `item replace entity @s weapon.offhand with minecraft:red_dye`, `wait: 4`; then
the off hand copied into hotbar 4 (`probe_items` counts storage slots only), `wait: 2`.

Predicted, in order:
- **`AMMOTIP viewer=<him> packet=SET_SLOT slot=45 material=red_dye lines=4`** (the off hand, container slot 45);
- **`AMMOTIP viewer=<him> packet=SET_SLOT slot=40 material=red_dye lines=4`** (the copy in hotbar 4);
- **exactly those TWO AMMOTIP lines** in the row;
- **`ITEMS material=red_dye count=1 gear=0 slots=[4:1] nexus=0`.**

`lines=4`: `AmmoTooltipGoldenTest` (Common Ammo, +100% Power, Can Dye Sheep, Fired from the off hand); **without the
off-hand line it would read 3**, so the count carries it. Its words are the golden file's, not read here.

### AT6 — THE PREDICTION

**Game mode: CREATIVE, then SURVIVAL.** **Staging:** inventory cleared, off hand emptied; `gamemode creative`, `wait: 4`
(A5's resend of an empty view falls in this wait); `item replace entity @s hotbar.0 with minecraft:gold_nugget`, `wait: 4`;
probe; `gamemode survival`, `wait: 6`; probe.

Predicted, in order:
- **`ITEMS material=gold_nugget count=1 gear=0 slots=[0:1] nexus=0`** (the nugget is there, in creative);
- **Named absence: NO `AMMOTIP` line before the `gamemode survival` command's line** (A5: a creative viewer gets none);
- **after it: exactly ONE `AMMOTIP viewer=<him> packet=WINDOW_ITEMS slot=36 material=gold_nugget lines=3`**: his open view
  re-sent a tick after the switch (`RpgListeners.onAmmoTooltipGameModeChange`), decided with the new mode;
- **`ITEMS material=gold_nugget count=1 gear=0 slots=[0:1] nexus=0`.**

*If A5's gate is deleted:* `AMMOTIP … packet=SET_SLOT slot=36 …` in the creative half. *If the resend is deleted:* no
AMMOTIP line after the switch (READ: a mode change re-sends no slot). *Source:* `ViewerModesTest`, and the pins
`AmmoTooltipSourceTest.aCreativeViewerIsDecidedBeforeAnyItemIsRead` and
`aSwitchIntoOrOutOfCreativeResendsTheOpenViewOnHisThread`.

## FOR THE SEAT, NOT A ROW

- **The STOP items of the reads:** merchant COSTS are not decorated; chat and dialog `show_item` hovers are not decorated;
  PacketEvents' re-encode of a decorated packet is UNVERIFIED; item obfuscation must stay off (R0l).
- **Every placeholder, one list:** `"Fired from the off hand"` (the off-hand line's words); gray labels and red values on
  the stat lines; gray for the effect sentence and the off-hand line; the key name `effect_text`; the order puts the
  rarity line FIRST (the brief's A1), where gear tooltips put their rarity footer LAST; no blank line between an item's
  own lore and the ammunition lines.
- **`PacketListenerBase.bukkit(...)` calls `player.isOnline()` on the Netty thread** before it hops. Pre-existing; AMMOTIP's
  hop goes through it.

## READINGS — THE BOOT OF `e4a2b938`, 2026-12-07 (appended; nothing above is edited)

**Status: RUN 2026-12-07 on `e4a2b938`. Every clause below is reported as it read; none is ruled here.**

### THE BOOT, TICKED (`booting.md` and the CARRIED STATE above)

1. The seat's approval from origin (2026-12-07, "THE AMMO TOOLTIP STACK. BOOT APPROVED FROM ORIGIN. NO MERGE YET."),
   relayed; Ben's own "ready" in CC's context, given after the seat's ruling.
2. All eight heads of the seat's table EQUAL, re-read after his "ready": `master` `27157aaaceaa`,
   `docs/slingshot-notes` `7b2ccdba70ca`, `ammotip/a-reads` `1150b73b9297`, `ammotip/b-lines-snapshot` `b1839510affd`,
   `ammotip/c-outbound` `bc5af62233b9`, `ammotip/d-creative` `d17687c855b4`, `ammotip/e-egg-playtest` `d4b73b5f68b4`,
   `ammotip/f-gate` `e4a2b938ed61`. `gh run list --commit` on each of the six stack heads: `push completed success build`
   and `pull_request completed success build`. `git status --porcelain` empty; `HEAD` =
   `e4a2b938ed61aee2adfa82d1dfb95a3607886592` = origin.
2a. Read whole from a file, before the backup, exit 0: `control: PASS -- MIXED flagged, CRLF and LF both passed; a
   binary fixture skipped, a mixed text fixture still flagged; the sweep is not blind`; `swept 2409 files in the WORKING
   TREE (tracked + untracked, ignores honoured): 71 LF, 2338 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is mixed.`
3. `java.exe` **0**.
4. NEW backup `rpg-run-backups\2026-12-07-pre-ammo-tooltip` (did not exist before; the earlier backups kept): `world`
   194 source / 194 copied, `plugins\Rpg` 254 / 254 (robocopy exit 1: files copied, no failure). Previous `latest.log`
   copied to the scratchpad for R0e: first line `[01:03:09] [ServerMain/INFO]: [bootstrap] Running Java 26 …`, `[Rpg]
   Build: 631151b6`.
5. **His profile as it is:** `"lifetimeXp": 13`, `"level": 1`.
6. `dev-pack-on-join: true` (config line 12); no `run\rpgfight`.
7. "BOOTING NOW" sent in its own message, with "Ben: do NOT log in until I tell you R0 passed."; the boot command sent
   only after Ben's "ok" to it.
8. Start mark (the feed file) **14:40:01.48**; deployed jar **14:41:19.39** (NEWER than the mark); `latest.log`'s first
   line **`[14:41:20]`** (after the jar); `Done (6.994s)` at **14:41:26**, in that file.
9. R0 below, read with **0** `joined the game` and **0** `PROFILE LOADED`; the last R0 line read at 14:42:02 (CC's clock),
   then "R0 PASSED" sent in its own message. His first `joined the game`: **14:47:26**, after it.

### R0 — AS PREDICTED

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`: 1 line; `26.1.2`: 0 lines.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`: 1 line; `2.13.0`: 0 lines.
- **R0c:** `[Rpg] Build: e4a2b938`: `ammotip/f-gate`'s head, built from that clean tree; not `-dirty`, not `unknown`.
- **R0d:** `GATE-ammo-tooltip-r0b.ps1` on the DEPLOYED jar (its default `run\plugins\rpg-0.1.0-SNAPSHOT.jar`): **14
  `PRESENT`, 0 `ABSENT`**; then **1 `ABSENT`** (`egg.yml … 'OPEN FOR BEN'`), 0 `PRESENT`; then **3 `PRESENT`** controls
  (`'power: 0.75'`, `'isPlain'`, `'SL6R:'`); **20 lines**. *(CC's first invocation passed the path with backslashes
  through Git Bash, which stripped them; PowerShell refused the file and nothing was read. The reading is the second
  invocation's, with a forward-slash path.)*
- **R0e:** 12 lines each side; sorted, timestamps stripped, `diff` against `631151b6`'s boot: no output. No line moved;
  `[Rpg] Loaded 8 ammo type(s) covering 23 item(s)` among them.
- **R0f:** exactly one `[Rpg] Selftest: dev server, 784 scenarios across 86 gates […, ammo-tooltip]`.
- **R0g:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO;
  `UNVERIFIED Phage swell packet`: 0.
- **R0h:** ONE `[Rpg] Recipe 'rpg:slingshot' fits a 2x2 grid; the player's own grid shows no result for it, so it is made
  at a crafting table only.` at INFO; `[Rpg]` WARN/ERROR and `SEVERE`: 0; traces naming our package: 0;
  legacy/unsupported naming us: 0; `Refusing`: 0; `Skipping`: 0; `caught an unhandled exception while calling your
  listener`: 0; `AmmoTooltip` at WARN or above: 0.
- **R0i:** one `[Rpg] FIGHTWORLD sweep path=…\run\world\dimensions\rpgfight folders=0`; `deleting`: 0; `orphan`: 0.
- **R0j:** `PROFILE LOADED`: 0; `AMMOTIP`: 0.
- **R0k:** the sixteen commands under `execute if entity @s run`, then the control, bracketed. Both `[Server] PARSECHECK`
  lines at 14:41:35; **exactly ONE parse reply in the whole log after `Done`**, the control's: `Expected double` /
  `...ft:item,x=~-1]<--[HERE]`, logged just before `PARSECHECK BEGIN` in the same second (the prediction is by count).
  **All sixteen parsed.**
- **R0l:** `run\config\paper-global.yml`: exactly ONE line, `enable-item-obfuscation: false`.

### THE ROWS

His `/rpg selftest ammo-tooltip` at 14:48:01; `SELFTEST RUN START ammo-tooltip rows=6 selftest=e4a2b938`; the setup's
`DRIVE trace on=true` (log line 118). Every row ran START to DONE: AT1 `ticks=679` (the ask's wait included), AT2 `18`,
AT3 `14`, AT4 `14`, AT5 `16`, AT6 `20`. `SELFTEST RUN FINISHED` at 14:48:41.

- **AT1, the AUTO half: AS PREDICTED, every clause.**
  - From the row's START to its ASK line: exactly ONE `AMMOTIP viewer=BaronVonYeetus packet=SET_SLOT slot=36
    material=gold_nugget lines=3` (log line 158, 14:48:03).
  - `HELD gold_nugget GOLD_NUGGET x1 name="Gold Nugget" [white] lore=[]`.
  - `ITEMS material=gold_nugget count=1 gear=0 slots=[0:1] nexus=0`.
- **AT1, the Ben half.** Predicted: **yes**. His answer, verbatim, in chat at 14:48:36 and in the ASK line: **"yes, but
  I'd rather Common line show at the bottom with the stats right below the name, matching every other item"**. The ASK
  line: `ASK 1 question="Does the Gold Nugget in your inventory show Common Ammo?" answer="yes, but I'd rather Common line
  show at the bottom with the stats right below the name, matching every other item" ticks=665`. **Reported as read: the
  answer begins "yes" and carries words beyond yes or no; not ruled here.** What the added words ask for is the standing
  placeholder "the rarity line first" (`## FOR THE SEAT, NOT A ROW`), and Ben's own words on it.
- **AT2: AS PREDICTED, every clause.**
  - Exactly TWO `AMMOTIP viewer=BaronVonYeetus packet=SET_SLOT slot=36 material=gold_nugget lines=3`, one after `item
    replace … gold_nugget 2` (line 269) and one after `give @s minecraft:gold_nugget 3` (line 273).
  - `ITEMS material=gold_nugget count=5 gear=0 slots=[0:5] nexus=0`.
- **AT3: AS PREDICTED, every clause.**
  - `REPLY "Gave crit_chance_boost_TEMP (+-1.0 -> 0% crit rate). Hold it and swing." [green]`;
    `ITEMS material=gold_nugget count=1 gear=0 slots=[1:1] nexus=0`.
  - **Named absence:** `AMMOTIP` lines in the row: **0**.
- **AT4: AS PREDICTED, every clause.**
  - `ITEMS material=dirt count=1 gear=0 slots=[0:1] nexus=0`.
  - **Named absence:** `AMMOTIP` lines in the row: **0**.
- **AT5: AS PREDICTED, every clause.**
  - `AMMOTIP viewer=BaronVonYeetus packet=SET_SLOT slot=45 material=red_dye lines=4` (line 332), then `AMMOTIP
    viewer=BaronVonYeetus packet=SET_SLOT slot=40 material=red_dye lines=4` (line 337): exactly those TWO in the row.
  - `ITEMS material=red_dye count=1 gear=0 slots=[4:1] nexus=0`.
- **AT6: AS PREDICTED, every clause.** (CREATIVE, then SURVIVAL, by the row's own commands.)
  - `REPLY "Set own game mode to Creative Mode"`; `ITEMS material=gold_nugget count=1 gear=0 slots=[0:1] nexus=0`.
  - **Named absence:** `AMMOTIP` lines before the `CMD /gamemode survival` line: **0**.
  - After it: exactly ONE `AMMOTIP viewer=BaronVonYeetus packet=WINDOW_ITEMS slot=36 material=gold_nugget lines=3` (line
    361).
  - `ITEMS material=gold_nugget count=1 gear=0 slots=[0:1] nexus=0`.

### AMMOTIP OUTSIDE THE ROWS' TRACE (predicted 0)

**6** `AMMOTIP` lines in the whole log (lines 158, 269, 273, 332, 337, 361), every one inside a row, inside the trace
(from the setup's `DRIVE trace on=true`, line 118, to `RUN RESTORED … trace=false`, line 373). **Outside: 0, as
predicted.**

### RULING 2c: THE RE-ENCODE OF THE OTHER STACKS

- **Lines at WARN or above from packetevents, or naming an encoder, decoder, codec or component: NONE.** Every
  `packetevents` line in the log is INFO: `Loading packetevents...`, the block mappings for `V_26_3/23`, `Loaded
  packetevents v2.14.0`, the update check (`You are running the latest release: 2.14.0`), and `Disabling packetevents
  v2.14.0` at the stop. No line at any level names an encoder, decoder, codec or component.
- **What Ben reported:** his only words about how items looked are AT1's answer above, which is about the order of the
  ammunition lines. **He reported nothing looking wrong** with any other stack, in chat or to CC, by the time this was
  written.

### LINES AT WARN OR ABOVE

**NONE** in the whole log, R0, the rows and the stop included. (`/(WARN|ERROR|FATAL)\]` and `SEVERE`: 0 lines.)

### THE RESTORE, THE STOP AND THE FILE COMPARISON

- **The restore:** `SELFTEST RUN RESTORED xp=13 cell=mage/fire gamemode=SURVIVAL held=0 mana=100.0 trace=false …`:
  **his game mode SURVIVAL**, the mode AT6 left him in and the mode restored. `SELFTEST RUN HEALTH saved=100.000
  customHP=100.000/100.000 wrote=none`.
- **After DONE, his play (not a gate; binds nothing):** none. `RUN FINISHED` at 14:48:41; his `/stop` at 14:48:44.
- **The stop:** `Stopping server`, `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`, `Saving players`, `Saving worlds`. `java.exe`
  **0**. **Step 9a:** CC started no `tail` of its own; the one `tail` (the console feeder, started 14:40:07) was stopped,
  and `ps -e | awk '$NF=="/usr/bin/tail"' | wc -l` → **0**. The boot pipeline exited 0.
- **The file comparison** (`diff -rq` against `rpg-run-backups\2026-12-07-pre-ammo-tooltip`, its output in CC's
  scratchpad; nothing written beside the compared folders or into the backup):
  - `plugins\Rpg`: **12** files differ.
    - His profile: moved `lastSeenEpochMillis` and **`health` 95.2 → 100.0**; `"lifetimeXp": 13`, `"level": 1`,
      `"nexusSlot": 8`, `"starEnabled": true` unchanged. He joined at 95.2 (`PROFILE LOADED … health=95.200`); the
      setup's `rpg heal 1000000` raised him, and READ (`SelfTestSnapshot.healthToRestore`) the restore writes only when it
      RAISES him (`wrote=none`). The same shape as `GATE-slingshot-R2`'s reading.
    - **11 content files**, rewritten by `--refresh-content`. With CR removed from both sides, **2** differ: `dye.yml` and
      `egg.yml`, the stack's own changes (`effect_text` added; `egg.yml`'s comment brought to Ben's ruling). The other 9
      (`amethyst_shard`, `copper_nugget`, `flint`, `gold_nugget`, `iron_nugget`, `snowball` ammo; `recipes/slingshot`;
      `weapons/dev_long_bow`, `weapons/slingshot`) differ in line endings only (e.g. `amethyst_shard.yml` CR 0 in the
      backup, 13 now; `weapons/slingshot.yml` 0 → 41).
  - `world`: **22** files differ: the four overworld region and four entity files, `level.dat`/`level.dat_old`, the
    dimensions' `raids.dat`, `weather.dat`, `world_clocks.dat`, `level_overrides.dat`, and his player data and stats.
    The same set as `GATE-slingshot-R2`'s comparison.

**Status line, appended 2026-12-07: RUN on `e4a2b938`; R0 as predicted; AT1 (AUTO half) to AT6 as predicted, every
clause; AT1's Ben half answered "yes, but …" (quoted whole above), not ruled; ruling 2c: no line at WARN or above, nothing
reported wrong; for the seat to rule. No merge.**

**Dated note, 2026-12-07, after the readings commit `248f043d` (appended; nothing above is edited).** Asked whether
anything else in his inventory looked wrong while he carried ammunition, Ben answered, verbatim: **"i didn't check"**.
So ruling 2c's witness by Ben's eyes was NOT taken; the line in `### RULING 2c` that he "reported nothing looking
wrong" is true of what he said and is not a reading of what he saw. Ruling 2c's log half stands as read (no line at WARN
or above; none naming an encoder, decoder, codec or component). **For the seat: CC STOPS here.** Nothing is re-run and
nothing merges until the seat rules.

**Status line, appended 2026-12-07, on the seat's ruling of the same day ("GATE-ammo-tooltip READ"): R0 PASS; AT1 to AT6,
every AUTO clause PASS; AT1's ask: Ben's "yes". Ben's words, recorded exactly: AT1's answer, "yes, but I'd rather Common
line show at the bottom with the stats right below the name, matching every other item"; asked afterwards whether
anything else looked wrong, "i didn't check". The line order changed on Ben's word (#486, `ammotip/e2-line-order`), and
ruling 2c's look is re-taken as the ONE ask of `GATE-ammo-tooltip-R.md`. Nothing above is edited; this gate stays as
history and its scenarios stay in the index.**

**Status line, appended 2026-12-07 after the merge, on the seat's ruling of the same day ("GATE-ammo-tooltip-R READ"):
this gate stands as EVERY AUTO CLAUSE PASS; the line order changed on Ben's word (#486); ruling 2c's look was not taken
here (it was taken as the ONE ask of `GATE-ammo-tooltip-R.md`, which PASSED). The stack: PASS. Merged with the stack, #479
to #486 and #485, master `f1a4fce0`; the merge record is in `GATE-ammo-tooltip-R.md`'s notes.**
