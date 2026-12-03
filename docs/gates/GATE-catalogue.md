# GATE — THE CATALOGUE (CT1 TO CT5, CT3 LAST WITH THE ASK), AND THE OWED SB2R (2026-12-03)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one
gate for the Catalogue stack (the seat's brief of 2026-12-03, "THE CATALOGUE"), based on master `64105cef`: #411
`docs/catalogue-owed-rules` (rules and skill files only), #412 `feat/catalogue-listing` (K1, K2), #413
`feat/catalogue-discovery` (K3), #414 `feat/catalogue-screens` (K4), #415 `feat/catalogue-selftest` (K5), and this branch,
`feat/catalogue-gate` (#416: this gate and its scenario). The scenario is `paper/src/main/resources/selftest/GATE-catalogue.yml`.
**Every prediction below was written before any boot.** No boot without the seat's approval from origin and Ben's own
"ready". The queue, the lint, SAFETY's shape, the one ask, each row's staging and the parse table are held by
`CatalogueGateCommandTest`. **Every BINDING figure is EXECUTED** in `CatalogueGateArithmeticTest` (the menu package), on
the shipped content (`CatalogueShippedContent`, the five loaders on a dev server) and on the scenario's own literals and
waits. **No frozen gate is edited.**

**THE TIERS (gate-tiers.md):** #411 LIGHT (rules), #412 LIGHT, #413 FULL (reasons 1 and 2), #414 FULL (reason 5), #415
LIGHT, #416 (this gate). **Rows exist only for the FULL PRs' rules that only a running server can show.** Every rule a unit
test holds is named with its test in *WHAT THE UNIT TESTS HOLD* and has no row.

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each row names the writer. **A row binds its
NAMED lines and NAMED ABSENCES of a stated kind.**

**GAME MODE: SURVIVAL**, in the header and every row. **Every row is AUTO** (a reading of the server, never of the client)
**except the one ask at the end of CT3**, whose answer is Ben's. `dump: menu` reads what the SERVER put in the open
screen's slots, never what his client draws: **how the client renders the "???" and the item (the icon, the colours as
seen) is the ask's.**

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest catalogue
```

- Typed ALONE, as one command. Its setup takes him to the pad. He may stand anywhere when he types it.
- **He presses nothing.** At the end of CT3 the run asks him one question in chat, with the Catalogue open on his screen;
  he closes it (Esc) and answers. Then `/stop`.
- Rows set his RPG level to 1, his vanilla XP bar (5 levels, then +36 points in SB2R), empty his inventory, give him two
  Iron Helmets (CT3), and clear and stage his Catalogue discoveries. **The run's restore puts back his inventory, levels,
  vanilla XP (level, bar AND XpTotal, new), accessories, builds, time and weather, and his discoveries (new).**
- **No mob appears. Nothing wounds him.**

**How long it runs (an ESTIMATE, the sum of this scenario's `wait:` steps, not a measurement;
`tr -d '\r' < GATE-catalogue.yml | awk '/^  - wait:/{s+=$3} END{print s}'`, 2026-12-03; `CatalogueGateArithmeticTest.theTotalTicks`):**
**364 ticks of waits** (setup 40, SB2R 61, CT1 51, CT2 45, CT4 49, CT5 62, CT3 56; the parts add to 364), **at most 364 +
200 = 564 with every settle** (5 kill steps, `grep -c '^  - cmd: "kill '`, up to 40 each), the row-start CLEANs not
counted, **plus the ask's window, up to 3600 ticks**, ended by his answer.

## THE GATE-FILE CONVENTIONS AND THE PAD RULES, AS THEY APPLY (gate-rows.md)

- **On the pad, in SURVIVAL, typed by Ben as ONE command:** above.
- **Nothing of his ground, position, inventory, builds, armour or accessories is asked**: every row stages itself
  (`clear_inventory`, `clear_state`, `accessory: clear`, `hold: empty`, his level), and the run's snapshot puts him back.
  What the restore leaves moved is a finding.
- **Nothing of his hands:** every click is the instrument's (`click:`, `click_right:`), every command the instrument's.
- **One ask, at the end** (CT3), a yes or no about what only he can see.
- **Every coordinate is F** (his stand), inside the preflighted box; **no reach acts on a body** (no mob, no damage, no
  heal but the setup's `rpg heal`, on him).
- **A cleanup is bounded:** the setup's five kills, each by tag or type within 64 of him (`CatalogueGateCommandTest`).
- **Every click label names exactly one cell** (a label two cells start with is refused by `SelfTestClick.ambiguity` and
  the row SKIPPED with that line). The labels: `Catalogue` (the hub), `Category:` (the button, whatever its value), `Iron
  Helmet`, `Netherite Helmet`, `Knell Beam` (each the one FOUND entry of that name; every other entry reads `???`), `Back
  to the Catalogue`.
- **No two quantities a row reads are staged equal:** CT4 reads 1 / 29 then 1 / 93; CT3 reads 0 / 93 then 1 / 93; SB2R
  55 then 91.
- **A rule the gate cannot stage is listed UNREAD at the top of its own section with the unit test that holds it**: CT6.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, y up from his feet. **Every row stands at F, facing east.** The
interior is **x −2 .. 45, z −13 .. 13**, the setup's `preflight: "-2 -13 45 13"`.

| row | his stand | the mobs | a reach that acts on a body | interior? | preflight? |
|---|---|---|---|---|---|
| SB2R, CT1, CT2, CT4, CT5, CT3 | F | none | none | yes | yes |

**The setup's `preflight_void: "-28 -28 48 28 -8 8"`** is GATE-tools' box, kept.

## SAFETY — 0.000

- **S-1:** no row prices damage to him: no `rpg damage`, no `damage` command, no mob (`CatalogueGateCommandTest.safety_nothingWoundsHim_noMob`).
- **S-2:** nothing wounds him; **S-3:** no dealer exists, so no worst score.
- **THE SUM: 0.000.**

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master and #411 to #416, each equal to what the seat diffed; CI green
   on each by `headSha` (`gh run list --commit`). `git status --porcelain` prints nothing; `git rev-parse HEAD` equals
   `feat/catalogue-gate`'s.
2a. **THE LINE-ENDING SWEEP, BEFORE THE BACKUP:** `./scripts/check-crlf.sh`, its `control:` line and its `CLEAN` line
   quoted. Anything else is a STOP.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-catalogue`: `run\world`,
   `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes, what he wears and its `XpLevel`,
   `XpP` **and `XpTotal`**; his build and accessory files' bytes and hash; his profile's `archetypeId`, element, `souls`
   and `lifetimeXp`. **And `run\plugins\Rpg\discoveries`: PREDICTED ABSENT** (this stack creates it; no boot has run it).
5. **The world's saved difficulty, time and weather**, before and after.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a), the feed file created before the boot command as the start
   mark; the deployed jar's mtime NEWER than the mark, then `latest.log`'s first-line time, all three recorded BEFORE any
   other line.
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message the moment the last R0 line is read.** His
   first `joined the game` time reported beside R0's; **then J1, his join's catch-up (below), read before he types.**
10. After his `/stop`: the clean-stop lines, no `java` process; **the booter's own `tail` stopped and named first, then the
    feeder stopped and counted (step 9a, as #411 amends it)**; his files and the world read again: **his `.dat`'s
    `XpTotal` EQUAL to the backup's** (GATE-parties read it +36; the restore now writes it), **and
    `run\plugins\Rpg\discoveries\<his uuid>.json`'s id count EQUAL to CAPTURED's `discoveries=`.**

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/catalogue-gate`'s head, shortened, compared to the branch tip. Not `-dirty`, not
  `unknown` (either means UNBOUND: STOP). **The tree it names is this branch's working tree** (`git rev-parse HEAD`, step 2).
- **R0b:** on the DEPLOYED jar's own bytes: `docs/gates/GATE-catalogue-r0b.ps1` **27 `PRESENT`, 0 `ABSENT`; then 4
  `ABSENT`, 0 `PRESENT`; then 4 `PRESENT`** (37 lines). **READ OFFLINE**: see *THE OFFLINE R0b* at the end of this file.
- **The snapshot's lines:** `CAPTURED` and `RESTORED`, `accessories=`, `builds=`, `souls=`, `time=` and `weather=` EQUAL,
  `party=none`, no `NOT-RESTORED`. **NEW FIELDS (#415, writer `SelfTestSnapshot`, READ):** `CAPTURED … discoveries=<n>
  vanilla_total=<t>`; `RESTORED … vanilla_total=<t> discoveries=<n>`, **the same n and t**, neither followed by
  `NOT-RESTORED`. **This is CT7.**
- **R0c (no content file moves; GATE-tools' R0c reading stands for every figure):** `Loaded 13 abilities, …, 29 tools, 10
  accessories, …`, `Mint-on-craft: 62 indexed, 62 claiming, of 89 gear definitions`, the smithing line whole, the
  convert-on-arrival line whole, `Loaded 3 summon(s)`, `Custom recipes: 9 registered …`, `Party command /party registered
  as […]`, each AS GATE-parties READ THEM. **NEW (#413, writer `RpgPlugin`, READ): exactly one `[Rpg] Catalogue: 93
  entries listed of 99 gear definitions`** (EXECUTED: `CatalogueShippedContentTest`, 99 `display_name` lines, 6 dev items).
  **NEW (#414): exactly one `[Rpg] Screen command /catalogue registered as [<labels>]`, the labels `catalogue` and
  `rpg:catalogue` in either order** (writer `RpgPlugin`'s COMMANDS handler; the screen commands' set printed both orders on
  the boot of `36dd94e4`). **0** `WARN]: [Rpg]`; none of `Refusing`, `Skipping`, `SEVERE`, `Exception`, `declares
  behaviour:`, `Dev-only accessories not loaded`.
- **R0d, RECOUNTED:** exactly one **`[Rpg] Selftest: dev server, 714 scenarios across 78 gates [melee-cell, …, parties,
  catalogue]`**. 78 gates (`grep -cE '^  - ' index.yml`), 792 top-level keys over their files, 78 setups, so 714. Control:
  GATE-parties' 785 + this gate's 7 (its setup, SB2R, CT1, CT2, CT4, CT5, CT3) = 792 (`SelfTestScenariosTest`).
  Controls: `708 scenarios` ABSENT, `77 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK:** as GATE-tools' R0f, over this gate's table. **PREDICTED:** the control row alone fails to
  parse (`Expected double` … `<--[HERE]`); the 17 wrapped vanilla lines print nothing; our 11 reply from the console:
  **`catalogue`, the four `rpg catalogue …` and `rpg give iron_helmet` with `Players only.`** (`ScreenCommands`,
  `CatalogueDevCommand.asPlayer`, `RpgCommand`'s give), and `menu`, `party leave`, `rpg heal 1000000` and `rpg playerxp set
  @s 1 levels` as GATE-parties read them. **Never parsed by a boot: `catalogue`, every `rpg catalogue …` line, and `item
  replace entity @s weapon.offhand with minecraft:air`.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (28), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-catalogue.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 28 (17 vanilla, 11 of ours: `catalogue`, `menu`, `party
leave` and 8 `/rpg`; `CatalogueGateCommandTest` asserts the 28; the rows generated from the same list).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `catalogue` | `catalogue`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 2 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 3 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 4 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 5 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 6 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 7 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 8 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 9 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 10 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 11 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 12 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 13 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 14 | `menu` | `menu`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 15 | `party leave` | `party leave`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 16 | `rpg catalogue add iron_helmet` | `rpg catalogue add iron_helmet`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 17 | `rpg catalogue add knell_beam` | `rpg catalogue add knell_beam`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 18 | `rpg catalogue add netherite_helmet` | `rpg catalogue add netherite_helmet`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 19 | `rpg catalogue clear` | `rpg catalogue clear`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 20 | `rpg catalogue list` | `rpg catalogue list`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 21 | `rpg give iron_helmet` | `rpg give iron_helmet`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 22 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 23 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its console reply is predicted in R0f, only that it carries no parse error |
| 24 | `time set 18000` | `execute if entity @s run time set 18000` |
| 25 | `weather clear` | `execute if entity @s run weather clear` |
| 26 | `xp add @s 36 points` | `execute if entity @s run xp add @s 36 points` |
| 27 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
| 28 | `xp set @s 5 levels` | `execute if entity @s run xp set @s 5 levels` |

<!-- PARSE-TABLE-END -->

## J1 — HIS JOIN'S CATCH-UP (read at his join, before he types; not a row)

**THE WRITERS, READ:** `Catalogue.onJoin` (#413): his discoveries load on the storage thread after the vault and the
accessories; once settled, on his own thread, his inventory, armour and off hand, then his equipped accessories, are read
(`CATALOGUE CATCHUP player=<him> inventory=<a> accessories=<b>`), and once his vault settles, his vault (`CATALOGUE
CATCHUP player=<him> vault=<c>`). Each new discovery writes `CATALOGUE DISCOVERED player=<him> id=<id> via=join-inventory |
join-accessories | join-vault total=<k>`, k counting up by one from 1 (his file is new: R0's carried state 4).

1. **Exactly one `CATALOGUE CATCHUP … inventory=<a> accessories=<b>` and exactly one `CATALOGUE CATCHUP … vault=<c>`**,
   a, b, c REPORTED (what he carries is his), **b a number, never `unloaded`**, c never `unloaded`.
2. **The `CATALOGUE DISCOVERED` lines at his join number a + b + c**, each id once, `total=` running 1 to a + b + c.
3. **Named absences:** no chat line `Added to your Catalogue:` at his join (the catch-up is silent); no `Failed to load
   Catalogue discoveries`.
4. **And it binds CT7:** CAPTURED's `discoveries=` is a + b + c, unless an item reached him between his join and his
   `/rpg selftest` (then each such id has its own `via=slot-change` line, and the count adds it).

## THE CLOCK

- **Every step up to the next `wait:` runs in ONE tick** (`SelfTestRun.advance`, its `while` loop over the steps, READ).
  So SB2R's `probe_mana` and the `xp add` after it share a tick.
- **The sidebar's refresh runs every 20 ticks** (`SidebarService.PERIOD_TICKS`, the global scheduler), each player's on
  his own thread (one tick later at most): a change is SENT within **21 ticks** of it.
- **A discovery is decided when the slot change is broadcast**: the server broadcasts his CURRENT menu at the end of a tick
  (`ServerPlayer.tick`'s `containerMenu.broadcastChanges`, READ in the 26.1.2 jar), so a `rpg give` is discovered within
  the `wait: 3` after it.
- **A hub click opens its screen one tick later** (`scheduler().onEntity`); every `dump: menu` after a screen change
  follows a `wait:`. A filter click repaints in its own tick.

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST catalogue <row> START` and its `DONE`. **THE WRITERS, READ:** `dump: menu`
→ `SelfTestDrivers.dump` (`SCREEN <class> title=<styled>`, then `SLOT <raw> <MATERIAL> name=<styled> lore=[<styled>;
…]` for every slot but a blank-named glass pane; `<styled>` is `"<plain text>" [<colours, left to right>]`); a click →
`DRIVE click InventoryClickEvent <LEFT PICKUP_ALL|RIGHT PICKUP_HALF> slot=<raw> <styled name>`; a chat line sent to him
→ the instrument's `REPLY <styled>` (`ReplyReader`, every system chat packet to him); the discovery → `Catalogue.traceLine`
(`CATALOGUE DISCOVERED player=<name> id=<id> via=<via> total=<n>`); `/rpg catalogue` → `CatalogueDevCommand`'s one gray
line per command. **Two shorthands below:** `???` stands for `GRAY_DYE name="???" [gray] lore=["Undiscovered" [dark_gray]]`;
`BTN(<name>)` for `name="<name>" [green] lore=["Left click: next" [dark_gray]; "Right click: previous" [dark_gray]]`.

**THE LIST'S FOOTER, on every list read below unless the row says otherwise** (`CatalogueMenu.render`, READ):
`SLOT 46 CHEST BTN(Category: All)`, `SLOT 47 AMETHYST_SHARD BTN(Rarity: All)`, `SLOT 48 IRON_SWORD BTN(Class: All)`,
`SLOT 49 PAPER name="Discovered <x> / <y>" [green] lore=["Page <p> of <q>" [dark_gray]]`, `SLOT 50 BLAZE_POWDER
BTN(Element: All)`, `SLOT 51 ARROW name="Back to the Nexus" [green] lore=[]`, `SLOT 52 BARRIER name="Close" [red]
lore=[]`, `SLOT 53 ARROW name="Next page" [green] lore=["Page 2" [dark_gray]]`; **no `SLOT 45`** (page 1: the previous
arrow is a blank pane).

**THE FIRST PAGE OF ALL (93 entries, 3 pages), EXECUTED** (`CatalogueGateArithmeticTest.ct2_93Listed_threePages_theFirstIs45`):
slot 0 `chainmail_boots` … slot 14 **`iron_helmet`** … slot 27 **`netherite_helmet`** … slot 44 `withered_shortbow`. Armor
alone: 29, slots 0 to 28, the helmet still slot 14 (`ct4_armorIs29_andBackIsThe93`). Magic alone: 8, the Knell Beam slot 6
(`ct5_theKnellBeamIsLootOnly_slot6OfMagic`).

### SB2R — THE SIDEBAR'S REFRESH BOUND, AGAINST A LINE THAT CARRIES A TICK (OWED, GATE-parties ruling 2). SURVIVAL

Staged: nothing held or worn, level 1, his vanilla XP **5 levels and 0 points = 55**, then **+36 = 91** (EXECUTED,
`sb2r_55Then91`: `XpCurve.totalPoints(5, 0) = 55`, `XpCurve.totalPoints(7, 0) = 91`). **WRITERS, READ:** `probe_sidebar`
→ `SelfTestDrivers.sidebarLine`; `probe_mana` → `SelfTestDrivers.manaLine` (`MANA current=<c> max=<m> tick=<T>`, the
server tick it ran in); the sidebar's trace → `SidebarDiff.traceLine` (`SIDEBAR sent player=<name> lines=<n>
changed=[rows] removed=[rows] tick=<S>`, written only when a row was SENT, while `trace: on`).

1. **`SIDEBAR lines=9 … l8="XP: 55" [white, green]`** (the other eight lines REPORTED; no party, so 9).
2. **`MANA current=<c> max=<m> tick=T`**, c and m REPORTED. **T is the change's tick**: the `CMD /xp add @s 36 points` line
   follows it with no wait between, so in tick T (*THE CLOCK*).
3. **Exactly one `SIDEBAR sent player=<him> lines=9 changed=[8] removed=[] tick=S` between the MANA line and the second
   probe, with T ≤ S ≤ T + 21.** This is the bound SB2 could not read.
4. **`SIDEBAR lines=9 … l8="XP: 91" [white, green]`.**
5. **Named absences:** no other `SIDEBAR sent` line between the MANA line and the second probe; no `changed=` naming a row
   but 8.

**If the rule is deleted** (the refresh never runs): no `SIDEBAR sent` line, and the second probe reads 55.

### CT1 — IT OPENS: /catalogue AT LEVEL 1, AND FROM THE HUB'S BUTTON. SURVIVAL

Staged: level 1 (`rpg playerxp set @s 1 levels`). **WRITERS, READ:** `ScreenCommands` (a refusal is one gray `REPLY`);
`NexusScreens.open`; `NexusMenu.onClick`'s `CATALOGUE_SLOT` arm.

1. **`CMD /catalogue`, then NO `REPLY` before the next step's line** (no refusal: `Screen.CATALOGUE` has no gate;
   `unlockLevel` 1, `ScreenPermissionsTest`).
2. **`SCREEN CatalogueMenu title="Catalogue" [dark_gray]`**, the footer as above with **x = CAPTURED's `discoveries=`**
   (nothing before CT1 reaches him: the setup and SB2R give nothing), **y = 93, p = 1, q = 3**; slots 0 to 44 each `???`
   or a found item (REPORTED: they are his own).
3. `CMD /menu`, then **`DRIVE click InventoryClickEvent LEFT PICKUP_ALL slot=23 "Catalogue" [green]`**.
4. **`SCREEN CatalogueMenu title="Catalogue" [dark_gray]`**, the same footer.

**If the rule is deleted** (a level gate, or no button): a gray `REPLY` refusal after `CMD /catalogue`; no `slot=23` click.

### CT2 — STAGED EMPTY: EVERY ENTRY ON THE FIRST PAGE READS "???". SURVIVAL

1. **`REPLY "CATALOGUE clear was=<n> now=0" [gray]`**, n = CAPTURED's `discoveries=`.
2. **`REPLY "CATALOGUE list count=0 ids=" [gray]`.**
3. **`SCREEN CatalogueMenu title="Catalogue" [dark_gray]`; `SLOT 0 ???` through `SLOT 44 ???`, 45 lines, each `???`**;
   the footer with **x = 0, y = 93, p = 1, q = 3**: `name="Discovered 0 / 93" [green]`, `lore=["Page 1 of 3" [dark_gray]]`.
4. **Named absence:** no `SLOT` line in 0 to 44 whose name is not `"???"`.

**If the rule is deleted** (a found item drawn regardless): a `SLOT` in 0 to 44 with an item's name.

### CT4 — ONE FILTER NARROWS THE LIST AS THE EXECUTED LISTING SAYS, AND STEPPING BACK RESTORES IT. SURVIVAL

Staged: discoveries cleared, then the Iron Helmet alone (`rpg catalogue add`).

1. **`REPLY "CATALOGUE add id=iron_helmet new=true count=1" [gray]`.**
2. **`DRIVE click InventoryClickEvent LEFT PICKUP_ALL slot=46 "Category: All" [green]`.**
3. **The Armor list, EXECUTED** (`ct4_armorIs29_andBackIsThe93`): **`SLOT 0` to `SLOT 28`, 29 lines: `SLOT 14 IRON_HELMET
   name="Iron Helmet" [white]` with `lore=["Click for details" [dark_gray]; "" []; …]` (the item's own lore after, REPORTED),
   the other 28 `???`**; **no `SLOT 29` to `SLOT 44`**; `SLOT 46 CHEST BTN(Category: Armor)`; `SLOT 49 … "Discovered 1 / 29"
   … "Page 1 of 1"`; **no `SLOT 45`, no `SLOT 53`** (one page: both arrows blank panes).
4. **`DRIVE click InventoryClickEvent RIGHT PICKUP_HALF slot=46 "Category: Armor" [green]`.**
5. **All again, the 93 in the same order:** slots 0 to 44, `SLOT 14` the Iron Helmet as in 3, the other 44 `???`;
   `SLOT 46 … BTN(Category: All)`; `SLOT 49 … "Discovered 1 / 93" … "Page 1 of 3"`; `SLOT 53 … "Next page"`.
6. **Named absence:** no `REPLY` beginning `Added to your Catalogue:` in the row (a staged add is silent).

**If the rule is deleted** (the filter ignored): 3 reads 45 slots and `1 / 93`; (right click ignored): 5 reads Armor.

### CT5 — THE DETAIL: A CRAFTED ITEM SHOWS ITS RECIPE; A LOOT-ONLY ITEM, NONE. SURVIVAL

Staged: discoveries cleared, then the Iron Helmet, the Netherite Helmet and the Knell Beam. **EXECUTED:** the Iron Helmet
is crafted (`craft_result: iron_helmet`, `ct5_theIronHelmetIsCrafted`); the Netherite Helmet is the smithing table's, its
inputs `Netherite Upgrade Smithing Template`, `Diamond Helmet`, `Netherite Ingot` (`ct5_theNetheriteHelmetsThreeInputs`);
the Knell Beam is LOOT-ONLY: no `craft_result`, no recipe file `mints:` it, no smithing result
(`ct5_theKnellBeamIsLootOnly_slot6OfMagic`). **WRITER, READ:** `CatalogueDetailMenu.render` and `howToGet`.

1. Three `REPLY "CATALOGUE add id=<id> new=true count=<1,2,3>" [gray]`, in that order.
2. **`DRIVE click … LEFT PICKUP_ALL slot=14 "Iron Helmet" [white]`**, then **`SCREEN CatalogueDetailMenu
   title="Catalogue" [dark_gray]`; `SLOT 11 IRON_HELMET name="Iron Helmet" [white]` (its lore REPORTED); `SLOT 15
   CRAFTING_TABLE name="Crafting recipe" [green] lore=["Needs:" [gray]; "  5x Iron Ingot" [dark_gray]]`; `SLOT 18 ARROW
   name="Back to the Catalogue" [green] lore=[]`; `SLOT 26 BARRIER name="Close" [red] lore=[]`**; no other `SLOT` line.
3. **`DRIVE click … slot=18 "Back to the Catalogue" [green]`**, then **`DRIVE click … slot=27 "Netherite Helmet"
   [green]`**, then the detail: **`SLOT 11 NETHERITE_HELMET name="Netherite Helmet" [green]`; `SLOT 15 SMITHING_TABLE
   name="Smithing table" [green] lore=["Needs:" [gray]; "  Netherite Upgrade Smithing Template" [dark_gray]; "  Diamond
   Helmet" [dark_gray]; "  Netherite Ingot" [dark_gray]]`**; `SLOT 18`, `SLOT 26` as in 2.
4. `DRIVE click … slot=18 …`; four `DRIVE click … slot=46` reading `"Category: All"`, `"Category: Armor"`, `"Category:
   Melee"`, `"Category: Ranged"`; then **`DRIVE click … slot=6 "Knell Beam" [dark_purple]`**, then **`SLOT 11 ECHO_SHARD
   name="Knell Beam" [dark_purple]`; `SLOT 18`, `SLOT 26` as in 2; and NO `SLOT 15` line** (Ben: "5. B": nothing more).
5. **Named absence:** no `REPLY` beginning `Added to your Catalogue:` in the row.

**If the rule is deleted** (no recipe): 2 has no `SLOT 15`; (a placeholder for loot): 4 has a `SLOT 15`.

### CT3 — AN ITEM REACHING HIM IS DISCOVERED ONCE; THE ONE ASK. SURVIVAL

Staged: discoveries cleared after CT5 (**was 3**). Then two Iron Helmets by `/rpg give`, the shipped path into his
inventory (`RpgCommand.give` mints and adds; the slot change is broadcast at the tick's end; *THE CLOCK*). **WRITERS,
READ:** `RpgListeners.onInventorySlotChange` → `Catalogue.possess` → `Catalogue.discover`; the chat line
`Catalogue.chatLine`.

1. **`REPLY "CATALOGUE clear was=3 now=0" [gray]`.**
2. **The list: `SLOT 14 ???`**, the footer with **`Discovered 0 / 93`**.
3. `CMD /rpg give iron_helmet`, then within its `wait: 3`: **exactly one `CATALOGUE DISCOVERED player=<him>
   id=iron_helmet via=slot-change total=1`** and **exactly one `REPLY "Added to your Catalogue: Iron Helmet" [gray,
   white]`** (`CatalogueDiscoverTest.theChatLine_namesTheItem` holds the text).
4. `CMD /rpg give iron_helmet` again: **no second `CATALOGUE DISCOVERED` line and no second `Added to your Catalogue:`
   REPLY in the row.**
5. **`REPLY "CATALOGUE list count=1 ids=iron_helmet" [gray]`.**
6. **The list: `SLOT 14 IRON_HELMET name="Iron Helmet" [white]`, lore beginning `"Click for details" [dark_gray]`**, the
   other 44 `???`; the footer with **`Discovered 1 / 93`**.
7. **THE ONE ASK: "Did the Catalogue show ??? for things you have not found, and the real item once you had it?"** (3600
   ticks), asked with that screen open. Ben's answer is the row's Ben half and the gate's only client reading.

**If the rule is deleted** (no discovery on arrival): no `CATALOGUE DISCOVERED` line, and 6 reads `???` and `0 / 93`.

### CT6 — IT IS SAVED: THE FILE ON DISK HOLDS THE ID. UNREAD BY THIS GATE

**No existing verb reads a file on disk mid-run**, so CT6 is **UNREAD**, held by
**`FileDiscoveryRepositoryTest.oneDiscoveryIsOnDisk_byItsId`** (a real file in a temp folder: one discovery saved, the
file's text holds `"knell_beam"` and `"schemaVersion": 1`) and `DiscoveryServiceTest.aNewId_isWrittenThrough_andASecondCopyWritesNothing`
(written through when made). **The carried state's step 10 reads the file AFTER the run**: its id count equal to
CAPTURED's `discoveries=`, which witnesses the RESTORE's write (CT7), not CT3's.

### CT7 — THE RESTORED LINE PUTS HIS DISCOVERIES AND HIS XpTotal BACK

Read on the run's `CAPTURED` and `RESTORED` lines (R0's snapshot clause): `vanilla_total` and `discoveries` EQUAL, no
`NOT-RESTORED`. The rows move both: SB2R adds 36 points; CT2 to CT3 clear and stage his discoveries. **And after his
`/stop`** (carried state 10): his `.dat`'s `XpTotal` equal to the backup's, his discoveries file's id count equal to
CAPTURED's.

## WHAT THE UNIT TESTS HOLD (no row)

| rule | test |
|---|---|
| the listing: seven categories derived, dev items never listed, the order | `CatalogueListingTest.*`, `CatalogueShippedContentTest.*` |
| the four filters, AND, "declares none matches only All", the choices, the wrap | `CatalogueFilterTest.*`, `CatalogueScreensTest.leftClickIsNext_rightClickIsPrevious_andOnlyThatButtonMoves` |
| a dev item, an unminted item, an unknown id discover nothing | `DiscoveriesTest.noIdADevItemAndAnUnknownId_discoverNothing`, `CatalogueDiscoverTest.aDevItemAnUnknownIdAndNoId_discoverNothing` |
| one place decides; the join's order; the quit; the flush before the drain | `CatalogueWiringSignatureTest.*` |
| the file's refusals and version | `FileDiscoveryRepositoryTest.*`, `DiscoveryMigrationsTest.*` |
| display only; an undiscovered click does nothing; the one writer of a recipe; Back keeps the view | `CatalogueScreensSignatureTest.*` |
| `/catalogue` at level 1, its node for everyone | `ScreenPermissionsTest.*` |
| the restore's fields and order | `SelfTestCatalogueRestoreTest.*` |

## WHAT THIS GATE DOES NOT READ (OWED OR OPEN)

- **CT6's file mid-run** (above), UNREAD.
- **The armour pieces' names sort as written:** `Leather Cap`, `Leather Pants`, `Leather Tunic` and `Leather Boots` sort by
  name, so the leather set is out of slot order (`Leather Boots`, `Cap`, `Pants`, `Tunic`). **Not covered by the brief.**
- **OPEN FOR BEN (the brief):** whether a filter treats a found and an unfound entry alike (built: alike).
- **A second player, a two-player gate:** still OWED (GATE-parties).

## THE OFFLINE R0b

**READ OFFLINE, 2026-12-03**, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this branch's working tree (`./mvnw
clean package -DskipTests`, before the gate's commit): **27 `PRESENT`, 0 `ABSENT`; then 4 `ABSENT`, 0 `PRESENT`; then 4
`PRESENT`; 37 lines**, exactly as predicted (counted by a PowerShell filter over the script's own output, split at its
two separators). That reading is of a jar this boot does not deploy; the boot's own reading is the R0b. Rules and skill
files (#411) are not in a jar and are read from origin by the seat.
