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
