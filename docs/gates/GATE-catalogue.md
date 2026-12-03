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


## THE BOOT OF `8f8b2720`, 2026-12-03 (dated readings; appended; nothing above is edited)

**The seat's boot approval of `8f8b27209071` (2026-12-03); Ben's own "Ready", then "ok" to the boot, then "done".** The
readings are CC's, from `run/logs/latest.log`; the seat verifies them from origin. **THE GATE GOVERNS: two clauses did not
read as written, and each is reported as it read** (*WHAT IT FOUND*, at the end).

### THE CHECKLIST, TICKED

1. The seat's boot approval and Ben's "Ready", both in this context.
2. Heads, `git ls-remote --heads origin`: master `64105cefaf05`, #411 `541c6a123c11`, #412 `e60c9c2d3d2a`, #413
   `bd0f6835a209`, #414 `57178c78dd4a`, #415 `3845868359b2`, #416 `8f8b27209071`: each EQUAL to the seat's. CI by the head
   commit (`gh run list --commit`): on each head a `push` and a `pull_request` run, `completed success` (#412's
   `pull_request` at attempt 2: the first died fetching Maven, before any test). `git status --porcelain` printed nothing;
   `git rev-parse HEAD` = `8f8b2720907152432ba04fc295388085a906b6f9` = the wire.
2a. `./scripts/check-crlf.sh`: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed
   text fixture still flagged; the sweep is not blind`; `swept 2240 files … 80 LF, 2160 CRLF, 0 MIXED`; **`CLEAN -- no file
   in the sweep is mixed.`**
3. `java.exe` count: **0** (and again before the boot: 0).
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-03-pre-catalogue` (a new folder): `run\world` **194 files,
   194 copied**; `run\plugins\Rpg` **239 files, 239 copied**. **`run\plugins\Rpg\discoveries` ABSENT, as predicted.** His
   `.dat` 6789 bytes `9D77227FE4FBAB08…` (SHA-256), **no `equipment` compound**, `XpLevel 98`, `XpP 0.9433703`, **`XpTotal
   6188`** (GATE-parties' run left it +36); build file 775 bytes `ECE78D65EC2486CB…`; accessory file 95 bytes
   `FF48C3A3E4FB4DD8…`; vault file 95 bytes, the same hash; profile 354 bytes `20F5FFDFCC4B36C2…`, `archetypeId=mage
   elementId=fire souls=0 lifetimeXp=712641`. (NBT read by the pinned server jar's own `NbtIo`, from copies in the
   scratchpad; its control: the GATE-parties backup's `.dat` read `XpTotal 6152`, that gate's own record.)
5. Difficulty `normal` (`level.dat` `difficulty_settings`); the overworld's `world_clocks.dat` `total_ticks=25000` and
   `20417`; its `weather.dat` `raining=0 thundering=0 clear_weather_time=48251`: each EQUAL to GATE-parties' after-run reading.
6. `config line 12:   dev-pack-on-join: true`; no `run\rpgfight`. **A deviation, corrected before the boot:** the NBT
   reader, run from the repo root, left an empty `logs/latest.log` there (the server jar's log4j writes it relative to the
   working directory); removed, and `git status --porcelain` read again: nothing.
7. "BOOTING NOW", in its own message, with "Ben: do NOT log in until I tell you R0 passed."; the boot ran on Ben's next
   message ("ok").
8. The start mark, the feed file, created **03:26:09.44**; boot as `tail -n +1 -f <feed> | ./scripts/dev-server.sh
   --refresh-content`. **Deployed jar `run/plugins/rpg-0.1.0-SNAPSHOT.jar` 03:27:07.92, NEWER than the mark; `latest.log`
   first line `[03:27:08]`, after the jar**; read before any other line. `Done (5.749s)` at 03:27:14.
9. R0 read by **03:27:23** (R0f's END), with **0** `joined the game` lines before, between and after the R0 reads; **"R0
   PASSED" sent in its own message before he logged in. His first join: 03:28:41.**
10. His `/stop` at 03:30:27: `Stopping server`, `Saving players`, `All dimensions are saved`, through `Awaiting termination
    of I/O pool`; `java.exe` count **0**. Step 9a: **no `tail` of CC's own was started this boot; `1` `tail` live (the
    feeder), killed, `0` after.** After: build file 775 bytes `ECE78D65EC2486CB…`, accessory and vault files 95 bytes
    `FF48C3A3E4FB4DD8…`, **byte-identical** to step 4; profile 354 bytes `1C6A659A2CEA7876…` (its hash differs; `archetypeId`,
    `elementId`, `souls=0`, `lifetimeXp=712641` EQUAL); his `.dat`: no `equipment`, `XpLevel 98`, `XpP 0.9433703`, **`XpTotal
    6188`, EQUAL to the backup** (SB2R added 36 points; the restore wrote it back); **`run\plugins\Rpg\discoveries\<his
    uuid>.json` 283 bytes, 9 ids, EQUAL to CAPTURED's `discoveries=9`** (`blast_fungus`, `blink_tome`, `bone_whistle`,
    `clump_of_gold`, `flint_staff`, `healing_tome`, `iron_chestplate`, `mini_golem_seeds`, `revenant_repeater`). Difficulty
    `normal`; `total_ticks=25000` and `20417` EQUAL; `raining=0 thundering=0` EQUAL (`clear_weather_time=45691`, counted down).

### R0 — PASS

- **R0a:** `[Rpg] Build: 8f8b2720`.
- **R0b**, on the deployed jar: **27 `PRESENT`, 0 `ABSENT`; then 4 `ABSENT`, 0 `PRESENT`; then 4 `PRESENT`** (37 lines).
- **The snapshot's lines (CT7):** `CAPTURED … accessories=[-,-,-,-] discoveries=9 vanilla_total=6188 builds=[…] souls=0
  time=1000 weather=clear`; `RESTORED … souls=0 vanilla_total=6188 discoveries=9 accessories=[-,-,-,-] builds=[…] …
  party=none`: `accessories=`, `builds=`, `souls=`, `time=`, `weather=`, **`vanilla_total=` and `discoveries=` EQUAL**;
  `summons=0`; **0** `NOT-RESTORED` in the whole log.
- **R0c:** the `Loaded 13 abilities …`, `Mint-on-craft`, `Loaded smithing`, `Convert-on-arrival`, `Loaded 3 summon(s)`,
  `Custom recipes` and `Party command /party registered as [rpg:party, party]` lines each **EQUAL, whole, to the boot of
  `c09e402f`'s** (compared line by line against `run/logs/2026-12-02-3.log.gz`). **`[Rpg] Catalogue: 93 entries listed of 99
  gear definitions`**, exactly one. **`[Rpg] Screen command /catalogue registered as [rpg:catalogue, catalogue]`**, exactly
  one. **0** `WARN]: [Rpg]`; 0 each of `Refusing`, `Skipping`, `SEVERE`, `Exception`, `declares behaviour:`, `Dev-only
  accessories not loaded` (read before his join; see J1 for the exception after it).
- **R0d:** exactly one `[Rpg] Selftest: dev server, 714 scenarios across 78 gates [melee-cell, …, tools, parties,
  catalogue]`; `708 scenarios` and `77 gates` ABSENT.
- **R0e:** `FIGHTWORLD sweep path=…\rpgfight folders=0`; 0 `deleting`, 0 `orphan`.
- **R0f, THE PARSE CHECK** (31 lines fed): between `Done` and `[Server] PARSECHECK END` (03:27:23): **one** `<--[HERE]`,
  the control's `…dx=5,dy=3,dz=4]<--[HERE]` (`Expected double`); our 11 replied: **10 `Players only.`**, **1 `No player was
  found`** (`rpg playerxp set @s 1 levels`: no `@s` on the console); the 17 wrapped vanilla lines printed nothing. (The two
  `say` lines reach the log after the replies of their tick.)

### J1 — HIS JOIN'S CATCH-UP: NOT AS WRITTEN

At 03:28:41, his join: **`[Rpg] Entity task for Rpg v0.1.0-SNAPSHOT generated an exception java.lang.NullPointerException`
at `Objects.requireNonNull` ← `ImmutableCollections.listFromArray` ← `List.of` ← `Catalogue.carried(Catalogue.java:234)` ←
`Catalogue.lambda$onJoin$1(Catalogue.java:199)`**, then **`CATALOGUE CATCHUP player=BaronVonYeetus vault=0`**, the ONE catch-up
line. **No `CATALOGUE CATCHUP … inventory=<a> accessories=<b>` line** (clause 1 NOT READ AS WRITTEN; c = 0 as REPORTED), **no
`via=join-*` line** (clause 2: a + b + c = 0 lines, against what he carried). No `Failed to load Catalogue discoveries`. At
03:28:51, ten seconds later, as his `/gamemode survival` re-sent his inventory: **nine `CATALOGUE DISCOVERED … via=slot-change`
lines, `total=1` to `9`** (`bone_whistle`, `flint_staff`, `blink_tome`, `blast_fungus`, `healing_tome`, `clump_of_gold`,
`revenant_repeater`, `iron_chestplate`, `mini_golem_seeds`), each announced in chat (the slot-change path's chat line):
**clause 4 reads `discoveries=9`, but by the slot-change path, not by the catch-up.**

### THE ROWS (`SELFTEST RUN START catalogue rows=6 selftest=8f8b2720`; every row START to DONE; `RUN FINISHED` 03:30:22)

**Every SLOT and DRIVE name below reads with the item's WRAPPER first** (a colour and `italic`; *WHAT IT FOUND*, finding 2):
e.g. `name="Category: All" [white, green] italic`, `"Close" [light_purple, red] italic`, `"Catalogue" [light_purple, green]
italic`, `"Knell Beam" [yellow, dark_purple] italic`, `"Iron Helmet" [white] italic`, `"???" [white, gray] italic`. The table
gives each name's text and its own colour (the last) as read; **every lore line and every REPLY reads exactly as predicted,
colours included.**

| row | verdict | the lines, by named fields |
|---|---|---|
| SB2R | **AS PREDICTED** | `SIDEBAR lines=9 … l3="Lv: 1 0/1,000" [aqua, gray] … l8="XP: 55" [white, green]`; **`MANA current=100.000 max=100.000 tick=2562`** (T); `CMD /xp add @s 36 points` in that tick; **exactly one `SIDEBAR sent player=BaronVonYeetus lines=9 changed=[8] removed=[] tick=2580`** (S = 2580: T ≤ S ≤ T + 21 = 2583); `SIDEBAR lines=9 … l8="XP: 91" [white, green]`, every other field EQUAL. No other `SIDEBAR sent` between the MANA line and the second probe. **SB2's owed bound is READ.** |
| CT1 | AS PREDICTED, the names' form apart | `CMD /catalogue`, then **no REPLY**; **`SCREEN CatalogueMenu title="Catalogue" [dark_gray]`**; the footer: `SLOT 46 CHEST "Category: All"`, `47 AMETHYST_SHARD "Rarity: All"`, `48 IRON_SWORD "Class: All"`, each `lore=["Left click: next" [dark_gray]; "Right click: previous" [dark_gray]]`; **`SLOT 49 PAPER "Discovered 9 / 93" lore=["Page 1 of 3" [dark_gray]]`** (x = 9 = CAPTURED); `50 BLAZE_POWDER "Element: All"`; `51 ARROW "Back to the Nexus" lore=[]`; `52 BARRIER "Close" lore=[]`; `53 ARROW "Next page" lore=["Page 2" [dark_gray]]`; no `SLOT 45`. Slots 0 to 44: 44 `???` and `SLOT 13 IRON_CHESTPLATE "Iron Chestplate"` (his own, REPORTED). `CMD /menu`; **`DRIVE click InventoryClickEvent LEFT PICKUP_ALL slot=23 "Catalogue"`**; the same `SCREEN` and footer. |
| CT2 | AS PREDICTED, the names' form apart | **`REPLY "CATALOGUE clear was=9 now=0" [gray]`** (n = 9 = CAPTURED); **`REPLY "CATALOGUE list count=0 ids=" [gray]`**; `SCREEN CatalogueMenu`; **`SLOT 0` to `SLOT 44`, 45 lines, each `GRAY_DYE name="???" … lore=["Undiscovered" [dark_gray]]`**; the footer with **`"Discovered 0 / 93"`, `"Page 1 of 3"`**. No name in 0 to 44 but `???`. |
| CT4 | AS PREDICTED, the names' form apart | **`REPLY "CATALOGUE add id=iron_helmet new=true count=1" [gray]`** (`via=dev total=1`); **`DRIVE click … LEFT PICKUP_ALL slot=46 "Category: All"`**; **29 entry lines, `SLOT 0` to `SLOT 28`: `SLOT 14 IRON_HELMET "Iron Helmet" lore=["Click for details" [dark_gray]; "" []; "Defense: 10" …]`, 28 `???`; no `SLOT 29` to `44`**; `SLOT 46 "Category: Armor"`; **`"Discovered 1 / 29"`, `"Page 1 of 1"`; no `SLOT 45`, no `SLOT 53`**. **`DRIVE click … RIGHT PICKUP_HALF slot=46 "Category: Armor"`**; **45 entry lines, `SLOT 14` the Iron Helmet, 44 `???`**; `SLOT 46 "Category: All"`; **`"Discovered 1 / 93"`, `"Page 1 of 3"`, `SLOT 53 "Next page"`**. No `Added to your Catalogue` REPLY. |
| CT5 | AS PREDICTED, the names' form apart | Three `CATALOGUE add … new=true count=1,2,3` REPLYs. **`DRIVE click … slot=14 "Iron Helmet"`**; `SCREEN CatalogueDetailMenu title="Catalogue" [dark_gray]`; `SLOT 11 IRON_HELMET "Iron Helmet"`; **`SLOT 15 CRAFTING_TABLE "Crafting recipe" lore=["Needs:" [gray]; "  5x Iron Ingot" [dark_gray]]`**; `SLOT 18 ARROW "Back to the Catalogue" lore=[]`; `SLOT 26 BARRIER "Close" lore=[]`. **`DRIVE click … slot=18`, then `slot=27 "Netherite Helmet"`**; `SLOT 11 NETHERITE_HELMET "Netherite Helmet"`; **`SLOT 15 SMITHING_TABLE "Smithing table" lore=["Needs:" [gray]; "  Netherite Upgrade Smithing Template" [dark_gray]; "  Diamond Helmet" [dark_gray]; "  Netherite Ingot" [dark_gray]]`**. `slot=18`; four `slot=46` clicks reading `"Category: All"`, `"Armor"`, `"Melee"`, `"Ranged"`; **`DRIVE click … slot=6 "Knell Beam"`**; **`SLOT 11 ECHO_SHARD "Knell Beam"`, `SLOT 18`, `SLOT 26`, and NO `SLOT 15`** (exactly two `SLOT 15` lines in the row). No `Added to your Catalogue` REPLY. |
| CT3 | AS PREDICTED, the names' form apart | **`REPLY "CATALOGUE clear was=3 now=0" [gray]`**; the list: **`SLOT 14 GRAY_DYE "???"`, `"Discovered 0 / 93"`**. `CMD /rpg give iron_helmet`: **exactly one `CATALOGUE DISCOVERED player=BaronVonYeetus id=iron_helmet via=slot-change total=1`** and **exactly one `REPLY "Added to your Catalogue: Iron Helmet" [gray, white]`** (`REPLY "Given Iron Helmet" [aqua, white]`, give's own). The second give: `REPLY "Given Iron Helmet"`, **no second DISCOVERED line, no second Added REPLY** (one each in the row). **`REPLY "CATALOGUE list count=1 ids=iron_helmet" [gray]`**; the list: **`SLOT 14 IRON_HELMET "Iron Helmet" lore=["Click for details" …]`, `"Discovered 1 / 93"`**. **THE ASK, verbatim: `ASK 1 question="Did the Catalogue show ??? for things you have not found, and the real item once you had it?" answer="confusing wording, yes the catalogue shows. Items i don't have do not, items I do have, do." ticks=891`.** |

**CT6: UNREAD,** as the gate states; the after-run file read (step 10) holds CAPTURED's 9 ids. **CT7: AS PREDICTED** (R0's
snapshot clause, and step 10: `XpTotal` and the discoveries file EQUAL).

### WHAT IT FOUND (for the seat; the failed-clause rule asks the seat to rule each)

1. **J1, clauses 1 and 2: a NullPointerException in the join's catch-up, so the inventory and accessory catch-up never ran.**
   **READ, the code:** `Catalogue.carried` (`Catalogue.java:233-235`) builds its list with `List.of(inv.getContents())` and
   `List.of(inv.getArmorContents())`; `List.of` refuses a null element (the trace: `ImmutableCollections.listFromArray` →
   `Objects.requireNonNull`), and the throw is at line 234, the armour array, whose empty slots are null (CAPTURED: `armour=0`).
   **READ, the tests:** no unit test reaches `carried`: no `ItemStack` or `PlayerInventory` can be built in this module
   (`CatalogueDiscoverTest`'s note), and `CatalogueWiringSignatureTest` reads only the join's ORDER. The vault half (its own
   lambda) ran. **His 9 items were found anyway**, by the slot-change path, when `/gamemode survival` re-sent his inventory
   10 seconds later, each with the chat line (the catch-up is meant to be silent). **CC's reading for the seat: a behaviour
   failure (the game was wrong); the fix is a null-tolerant list in `carried`, and J1 re-read in a new row.**
2. **Every SLOT and DRIVE name: the prediction omitted the wrapper.** **READ, the instrument:** `SelfTestDrivers.dump` and
   `click` print `SelfTestLines.styled(item.effectiveName())`, and `effectiveName()` wraps the custom name in the item's
   rarity colour and italic (BARRIER and KNOWLEDGE_BOOK carry a non-white rarity, hence `light_purple`); `styled` collects
   the wrapper's colour and its italic before the child's. **EXECUTED:**
   `MintedNamesAreNotSlantedTest.theInstrumentReportsTheWrappersItalic_notWhatIsDrawn` reproduces the wrapper reading
   (`"Blink Tome" [white, blue] italic`) and holds that the child the client draws says upright itself; every earlier gate
   read a name this way (GATE-parties TL1AR: `name="Stone Pickaxe" [white] italic`). The text and each name's own colour
   (the last) read as predicted everywhere. **CC's reading for the seat: a wrong prediction (the game was right), closed by
   this note, its source the executed test.**
3. **Ben's answer opens "confusing wording".** His answer is yes on both halves. The question's wording was CC's (the
   brief's words); it is Ben's to rule whether it is asked differently next time.


## DATED NOTES AFTER THE SEAT'S RULING ON THE BOOT OF `8f8b2720`, 2026-12-03 (appended; nothing above is edited)

### RULING 2: THE NAMES' WRAPPER, A WRONG PREDICTION, CLOSED BY THIS NOTE

**What was predicted:** every SLOT and DRIVE name in its own colour alone, upright: e.g. `name="Category: All" [green]`,
`"Close" [red]`, `"Catalogue" [green]`, `"Knell Beam" [dark_purple]`, `"Iron Helmet" [white]`, `"???" [gray]`.
**What was read:** each with the item's wrapper first, a colour and `italic`: `"Category: All" [white, green] italic`, `"Close"
[light_purple, red] italic`, `"Catalogue" [light_purple, green] italic`, `"Knell Beam" [yellow, dark_purple] italic`, `"Iron
Helmet" [white] italic`, `"???" [white, gray] italic`; the text and the name's own colour (the last) as predicted, every lore
line and every REPLY exactly as predicted. **The source that shows the game right, EXECUTED:**
`MintedNamesAreNotSlantedTest.theInstrumentReportsTheWrappersItalic_notWhatIsDrawn` (the instrument prints
`SelfTestLines.styled(item.effectiveName())`, and `effectiveName()` wraps a custom name in the item's rarity colour and
italic; the child the client draws says upright itself). **The seat's ruling 2: a wrong prediction, the game right; no new
row.** A name predicted in a later gate is predicted in the instrument's form.

### A CORRECTION TO *WHAT IT FOUND* 1, FOUND WHILE FIXING IT

The readings said the throw was "at line 234, the armour array". **Line 234 is `List.of(inv.getContents())`**, the inventory's
own contents (line 233 is the method's signature); `Catalogue.java` was unchanged between `8f8b2720` and this fix. The
mechanism is as stated: `CraftInventory.asCraftMirror` turns every empty slot into `null` (READ, the 26.1.2 jar), in
`getContents` and `getArmorContents` alike, and `List.of` refuses a null. The ruling (a behaviour failure) is unchanged.
