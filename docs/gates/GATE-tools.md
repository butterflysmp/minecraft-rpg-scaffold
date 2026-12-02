# GATE — THE REST OF THE TOOLS (TL1A TO TL4), AND THE OWED RE-READS OF GATE-mini-golem (BL3RAR, MG8R) (2026-12-02)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves it.** The one gate for the tools stack (the seat's brief
of 2026-12-02, "THE REST OF THE TOOLS (24), NO FLAVOUR ON ANY TOOL, NETHERITE TOOLS AT THE SMITHING TABLE"): #395
`docs/booting-check-crlf` (B1, a rules file only), #396 `feat/tools-no-flavour` (T1), #397 `feat/tools-crafted-twenty`
(T2, T4), #398 `feat/tools-netherite-smithing` (T3), #399 `feat/tools-selftest-drivers` (the tooling this gate drives), and
this branch, `feat/tools-gate`, all on #394 `docs/mini-golem-merge-notes`. The scenario is
`paper/src/main/resources/selftest/GATE-tools.yml`. **Every prediction below was written before any boot.** No boot without
the seat's approval from origin and Ben's own "ready". The queue, the lint, SAFETY's shape, the press pattern, the craft and
smithing rows' shape and the parse table are held by `ToolsGateCommandTest`. Every BINDING figure is EXECUTED in
`ToolsGateArithmeticTest` (the selftest package) and `ToolsGateScorchScheduleTest` (the adapter package, where the clock
fake lives), on the SHIPPED content and on the scenario's own waits (the ticks between two steps summed from the file, never
typed). **No frozen gate is edited**; the lines of them this stack moves are restated below (R0c, R0d).

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT** (the lesson of TB3R). Each row names the writer.

**GAME MODE: SURVIVAL.** **Every row is AUTO** (an AUTO reading is a reading of the server, never of the client). **NO ASK.**
TL1A, TL1B, TL2 and TL3 read a tooltip as the SERVER holds it: the item's name and lore components, styled by
`SelfTestLines.styled`. **How the client renders that tooltip (vanilla's own lines below ours, the order on screen, the
colours as seen) is NOT READ by this gate.**

## WHAT BEN TYPES

```
/gamemode survival
/rpg selftest tools
```

- Typed ALONE, as one command. Its setup takes him to the pad. He may stand anywhere when he types it.
- **He presses nothing and answers nothing.** Then `/stop`.
- Rows set his RPG level (TL1A and TL1B: 3, for the Crafting screen), empty his inventory and give what each row works
  with; BL3RAR and MG8R set his class (mage), his max summons (reset to 1) and the gear score of what they give. The setup
  empties his armour slots and sets night and clear weather. The run's restore puts back his inventory, class, level,
  summons cap, accessories, builds, time of day and weather.
- **The smithing table is the driver's own view** (`vanilla_use netherite`): it opens on him, is filled with COPIES and
  built items, read, emptied and closed in one tick, so nothing of his is taken and nothing is handed back. He may see it
  flicker.
- **Two zombies appear**, both NoAI: BL3RAR's (his Blaze shoots it) and MG8R's (it hits his golem once, by a command). A
  small Blaze and a small iron golem of his appear in those two rows.

**How long it runs (an ESTIMATE, the sum of this scenario's `wait:` steps, 378 ticks, not a measurement;
`tr -d '\r' < GATE-tools.yml | awk '/^  - wait:/{s+=$3} END{print s}'`, 2026-12-02):** about nineteen seconds, plus up to 40
ticks of settle after each of its **7** kill steps (`grep -c '^  - cmd: "kill '`; at most 280) and each row's CLEAN. **THE
GATE'S TOTAL TICKS: 378 of waits; at most 378 + 280 = 658 with every settle** (the CLEANs not counted; no answer window,
since there is no ask). Per row (the same awk, per section): setup 40, TL1A 52, TL1B 52, TL2 8, TL3 18, TL4 6, BL3RAR 127,
MG8R 75; the parts add to 378.

## THE COORDINATE TABLE

**The frame: from his feet at F = (0, 0)**, x east, z south, y up from his feet. **Every row begins at F, facing east.** The
interior is **x −2 .. 45, z −13 .. 13**, and the setup's `preflight: "-2 -13 45 13"` is the whole interior. G = F + (20, 0).
His golem is born 2 on his LEFT, level: **F + (0, 0, −2)** (GATE-mini-golem's CC'S CALL); his Blaze at its hover point
**F + (0, 1.5, −2)**.

| row | his stand | the mobs (feet, from his feet) | the summon's box | the reach box | interior? | preflight? |
|---|---|---|---|---|---|---|
| TL1A | F | none | none | none (no projectile, no block placed) | yes | yes |
| TL1B | F | none | none | none | yes | yes |
| TL2 | F | none | none | none | yes | yes |
| TL3 | F | none | none | none (the smithing view is a menu, at his feet, placing no block) | yes | yes |
| TL4 | F | none | none | none | yes | yes |
| BL3RAR | F | b3a (6, −2), NoAI | the Blaze, within 4: x −4..4, z −4..4, y 0..4 | x −28..28, z −28..28 | yes | yes |
| MG8R | G (20, 0) | k8 G + (4, 3), NoAI, attack 80 | the golem, within 8 of G: x 12..28, z −8..8; its selector `distance=..8` | none (it dies; the item read: 12 of G, x 8..32, z −12..12) | yes | yes |

### THE REACH (as ruled for GATE-blaze-lantern, and as GATE-mini-golem restated it)

The Blaze's (BL3RAR): within its follow radius 4 of him, a bolt flying its `range` 24: **x −28..28, z −28..28**
(`MiniGolemGateArithmeticTest.theReach_…`, the shipped `blaze_lantern_blaze.yml`, unchanged by this stack). The setup's
**`preflight_void: "-28 -28 48 28 -8 8"`** reads every column outside the pad's footprint over that x and z: **yes.** MG8R's
golem shoots nothing before it dies (its one target, k8, is never in its sight before the hit: the probe and the hit share a
tick two after k8 appears; MG8 read no `SUMMON shot`). **THE TOOL CANNOT COVER Y:** `SelfTestVoid.parse` refuses a height
beyond 8 of his feet; the Blaze's bolt reach in y is short by 16 below and 20 above (GATE-blaze-lantern's figure). The pad
floats at floor y 200 (`SelfTestPadShape.FLOOR_Y`), which the check does not read.

## SAFETY — 0.000 (S-1 TO S-3), EVERY TERM EXECUTED (`ToolsGateArithmeticTest.safety_…`)

- **S-1, no row wounds him** (asserted, `ToolsGateCommandTest`): no `rpg damage`, no `kill @s`, and no `damage` but MG8R's
  ONE, whose target is his golem by type (`@e[type=minecraft:iron_golem,distance=..8,limit=1,sort=nearest]`), dealt by k8,
  a NoAI zombie (it cannot act on him; its attack 80 reaches only the golem, through that command).
- **Every mob is NoAI** (asserted on both `summon`s); neither is targeted at him.
- **His Blaze and golem cannot hurt him** (EXECUTED, `MiniGolemGateArithmeticTest.safety_…`, re-run): `harms(SUMMON,
  PLAYER)` is false, and a bolt PASSES THROUGH him (`refusedSummonCell(SUMMON, PLAYER)`).
- **The tool rows touch no health**: a craft, a give, a refresh, an enchant edit, `rpg durability set` on the item in his
  hand, and the smithing view.
- **S-2:** no wound, so nothing is executed against his health. **S-3:** the pad's score, 120, where a row sets one.
- **THE SUM: 0.000** (≤ 20.000).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #394, #395, #396, #397, #398, #399 and `feat/tools-gate`, each
   equal to what the seat diffed; CI green on each by `headSha`. `git status --porcelain` prints nothing; `git rev-parse
   HEAD` equals `feat/tools-gate`'s.
2a. **THE LINE-ENDING SWEEP (#395's new step), BEFORE THE BACKUP:** `./scripts/check-crlf.sh`, its `control:` line and its
   `CLEAN` line quoted in the report. Anything else is a STOP.
3. **No JVM:** `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` counts 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\<date>-pre-tools`: `run\world`,
   `run\plugins\Rpg` with their file and copy counts; his player `.dat` with its bytes, **and what he wears**; his build
   file's and accessory file's bytes and hash; his profile's `archetypeId`, element, `souls` and `lifetimeXp`; his XP bar.
5. **The world's saved difficulty, time and weather** (`level.dat`; **the dimension's**
   `world/dimensions/minecraft/overworld/data/minecraft/world_clocks.dat`, never the stale top-level one; `weather.dat`),
   before and after.
6. **Config:** `dev-pack-on-join: true`. No `run\rpgfight`. **The deployed content is refreshed** (`--refresh-content`):
   the six tool files, `smithing.yml` and the flavourless `iron.yml` must be the deployed ones.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a); **the deployed jar's mtime and `latest.log`'s first-line time
   read and recorded BEFORE any other line.**
9. R0 read on this boot's log, R0f included; **"R0 PASSED" in its own message the moment the last R0 line is read.** His
   first `joined the game` time reported beside R0's.
10. After his `/stop`: the clean-stop lines, no `java` process; the feeder stopped and counted (step 9a); his files and
    the world read again.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/tools-gate`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-tools-r0b.ps1` **18 `PRESENT`, 0 `ABSENT`; then 3 `ABSENT`, 0 `PRESENT`;
  then 4 `PRESENT`** (27 lines). **READ OFFLINE, 2026-12-02**, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this
  branch's tree (`./mvnw clean package -DskipTests`): exactly that, 18 / 3 / 4. That reading is of a jar this boot does not
  deploy; the boot's own reading is the R0b.
- **The snapshot's lines:** `CAPTURED` and `RESTORED`, `accessories=`, `builds=`, `souls=`, `time=` and `weather=` EQUAL,
  `summons=` as the run left it, no `NOT-RESTORED`.
- **R0c, RESTATED (this stack moves three of its lines; GATE-mini-golem's R0c is the last frozen one):**
  - `Loaded 13 abilities, 62 visuals, 5 statuses, 7 elements, 39 enchants, 4 pools, 8 fragments, 7 aspects, 31 weapons, 1
    shields, 28 armor, **29** tools, 10 accessories, 7 mobs, …` (**was 5 tools**; 29 = `grep -cE '^  [a-z_]+:\s*$'
    paper/src/main/resources/content/tools/*.yml`, summed: copper 4, diamond 4, golden 4, iron 5, netherite 4, stone 4,
    wooden 4). Every other figure on the line as GATE-mini-golem's R0c.
  - **`Mint-on-craft: 62 indexed, 62 claiming, of 89 gear definitions`** (was 42, 42, 65: + the twenty crafted tools, each
    claiming its own material; + the four netherite tools, which claim nothing; `BootCountLinesTest`, measured).
  - **`Loaded smithing: 5 upgrades [diamond_sword + netherite_upgrade_smithing_template + netherite_ingot -> netherite_sword,
    diamond_pickaxe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_pickaxe, diamond_axe +
    netherite_upgrade_smithing_template + netherite_ingot -> netherite_axe, diamond_shovel +
    netherite_upgrade_smithing_template + netherite_ingot -> netherite_shovel, diamond_hoe +
    netherite_upgrade_smithing_template + netherite_ingot -> netherite_hoe]`** (one line; `SmithingToolsLoaderTest`
    asserts it whole). No `Refusing smithing upgrade` line.
  - UNMOVED: `Loaded 3 summon(s)`; the recipes 9; **`Convert-on-arrival: 9 materials {…}`** (ArrivalClaims claims only
    smithing results that are WEAPONS, READ; `BootCountLinesTest`).
  - **0** `WARN]: [Rpg]`; none of `Refusing`, `Skipping`, `SEVERE`, `Exception`, `declares behaviour:`, `Dev-only
    accessories not loaded`.
- **R0d, RECOUNTED:** exactly one **`[Rpg] Selftest: dev server, 700 scenarios across 76 gates [melee-cell, …,
  mini-golem, tools]`**. 76 files, 776 keys (`cat GATE-*.yml | tr -d '\r' | grep -cE '^[A-Za-z0-9_-]+:'`), 76 setups, so
  700. Control: GATE-mini-golem's 768 + this gate's 8 (its setup and 7 rows) = 776. Controls: `693 scenarios` ABSENT,
  `75 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK:** as GATE-mini-golem's R0f, over this gate's table. **The replies are logged BEFORE the
  `[Server] PARSECHECK BEGIN` line**, so the window read is every line from the first reply to END. **PREDICTED:** the
  control row alone fails to parse (`Expected double` … `<--[HERE]`); the player commands reply as refusals of the
  console; the wrapped vanilla lines print nothing. **Row 6 (TL2's old-form give, with its `custom_data` and `lore`
  components) has never been parsed by a boot in this exact form**; GATE-armor-sets AS14's give of the same shape parsed and
  read as predicted.

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (45), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-tools.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 45 (24 vanilla, 21 of ours: 20 `/rpg`, and `recipes`, which
opens our screen; `ToolsGateCommandTest` asserts the 45; the rows generated from the same list, the YAML's `\"` written
as `"`, as the loader reads it).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `damage @e[type=minecraft:iron_golem,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=k8,limit=1]` | `execute if entity @s run damage @e[type=minecraft:iron_golem,distance=..8,limit=1,sort=nearest] 1 minecraft:mob_attack by @e[tag=k8,limit=1]` |
| 2 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 3 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 4 | `give @s minecraft:cobblestone 3` | `execute if entity @s run give @s minecraft:cobblestone 3` |
| 5 | `give @s minecraft:diamond 3` | `execute if entity @s run give @s minecraft:diamond 3` |
| 6 | `give @s minecraft:iron_pickaxe[custom_data={PublicBukkitValues:{"rpg:tool_id":"iron_pickaxe"}},lore=["","Bites stone like it owes it money.","","Common Pickaxe"]]` | `execute if entity @s run give @s minecraft:iron_pickaxe[custom_data={PublicBukkitValues:{"rpg:tool_id":"iron_pickaxe"}},lore=["","Bites stone like it owes it money.","","Common Pickaxe"]]` |
| 7 | `give @s minecraft:stick 2` | `execute if entity @s run give @s minecraft:stick 2` |
| 8 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 9 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 10 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 11 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 12 | `kill @e[tag=b3a,distance=..48]` | `execute if entity @s run kill @e[tag=b3a,distance=..48]` |
| 13 | `kill @e[tag=k8,distance=..48]` | `execute if entity @s run kill @e[tag=k8,distance=..48]` |
| 14 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 15 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 16 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 17 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 18 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 19 | `recipes` | `recipes`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 20 | `rpg durability set 137` | `rpg durability set 137`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 21 | `rpg durability set 211` | `rpg durability set 211`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 22 | `rpg enchant active 0 0` | `rpg enchant active 0 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 23 | `rpg enchant candidate 0 unbreaking` | `rpg enchant candidate 0 unbreaking`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 24 | `rpg enchant clear` | `rpg enchant clear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 25 | `rpg enchant level 0 0 2` | `rpg enchant level 0 0 2`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg enchant show` | `rpg enchant show`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `rpg gearscore set 120` | `rpg gearscore set 120`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 28 | `rpg give blaze_lantern` | `rpg give blaze_lantern`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 29 | `rpg give diamond_pickaxe` | `rpg give diamond_pickaxe`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 30 | `rpg give diamond_sword` | `rpg give diamond_sword`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 31 | `rpg give iron_pickaxe` | `rpg give iron_pickaxe`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 32 | `rpg give mini_golem_seeds` | `rpg give mini_golem_seeds`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 33 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 34 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 35 | `rpg maxsummons reset` | `rpg maxsummons reset`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 36 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 37 | `rpg playerxp set @s 2 levels` | `rpg playerxp set @s 2 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 38 | `rpg playerxp set @s 3 levels` | `rpg playerxp set @s 3 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 39 | `rpg refresh` | `rpg refresh`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 40 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k8","selftest"],attributes:[{id:"minecraft:attack_damage",base:80.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k8","selftest"],attributes:[{id:"minecraft:attack_damage",base:80.0}]}` |
| 41 | `summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 42 | `time set 18000` | `execute if entity @s run time set 18000` |
| 43 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 44 | `tp @s ~20 ~ ~ -90 0` | `execute if entity @s run tp @s ~20 ~ ~ -90 0` |
| 45 | `weather clear` | `execute if entity @s run weather clear` |
<!-- PARSE-TABLE-END -->

## THE CLOCK

- **U** is a row's press (its `DRIVE use` line, and the cast's `COOLDOWN start … tick=U`: a right-click's cast lands in the
  press's tick, K1). **S** a summon command's tick. **D** MG8R's hit (the `damage` command's tick).
- **Every summon's goal runs on EVERY OTHER server tick** (READ, GATE-blaze-lantern's notes), **except while
  `tickCount <= 1`**. **A** is the Blaze's first decision that sees its mob: **A ∈ [S, S + 1]**.
- **A mob hit on a summon, and a summon's bolt on a mob, applies one tick after it is decided** (READ, GATE-mini-golem's
  notes: `applyDamageAs` is `scheduler().onEntity`, `EntityScheduler.run`, "the next tick").
- **A kill step settles** up to 40 ticks until no dying body is left (`SelfTestRun`).

## THE ROWS AND THEIR PREDICTIONS

Each row's lines are those between `SELFTEST tools <row> START` and its `DONE`. Every row stages itself (its level, an
empty inventory, cleared state, cooldowns and summons, empty accessory slots). **For every row, the lines its waits can
reach are listed by writer, not only the ones read** (the lesson of BL3RA's sixth shot). Lines of the instrument itself
(`CMD`, `REPLY`, `DRIVE`, `STAGE`, `SLOT`) appear for every step and are listed only where a row reads one.

**THE HELD AND OFFER NAMES (READ, the readings these stand on):** a minted item's `HELD … name=` is
`SelfTestLines.styled(effectiveName())`; GATE-blink-tome BC1 read a COMMON one as `"Bone Club" [white] italic` and
GATE-blaze-lantern CU1 an UNCOMMON one as `"Clump of Gold" [white, green] italic`, both named by
`WeaponItems.displayName`, which `ToolItems.mint` calls too. So a common tool's name reads `"<Name>" [white] italic` and an
uncommon one's `"<Name>" [white, green] italic`. The LORE strings are EXECUTED (`ToolsGateArithmeticTest`, through
`ToolLore`, `EnchantLore` and `SelfTestLines.styled`, joined as `SelfTestDrivers.lore` joins them).

### TL1A — A CRAFTED COMMON TOOL MINTS (the Stone Pickaxe)

The writers, READ: `SelfTestDrivers.probeInventory` (`INVENTORY <id> slots=[…]`, a tool by its `tool_id` since #399),
`dump: menu` (`SCREEN`, `SLOT` lines), `click` (the Recipe Book's `InventoryCraft.craft` → `commitCraft`, which mints the
claimed definition and rolls it; **it logs `CRAFT minted` for a WEAPON only**), `dump: held` (`HELD`).

1. Before: **`INVENTORY stone_pickaxe slots=[]`.**
2. The menu: **`SCREEN RecipeBrowserMenu …`, with exactly one `SLOT` line whose name begins `"Stone Pickaxe"`** (the menu's other entries REPORTED; the click label names one cell, `ToolsGateArithmeticTest` asserts no other shipped tool's name begins
   with it).
3. The click: **no `CRAFT minted` line** (a tool, READ above).
4. After: **`INVENTORY stone_pickaxe slots=[<one slot>x1]`.**
5. Held: **`HELD stone_pickaxe STONE_PICKAXE x1 name="Stone Pickaxe" [white] italic lore=["" []; "Common Pickaxe" [white]]`**
   (EXECUTED: the footer's blank and the footer; **no flavour line and no other blank**).

The lines its waits can reach: the level's reply and the stats reconciling over the 40 (REPORTED); the gives' replies; the
probes, the menu, the click's `DRIVE`, the close; nothing else writes in this row.

### TL1B — A CRAFTED DIAMOND TOOL MINTS UNCOMMON

As TL1A with 3 diamonds and 2 sticks, `"Diamond Pickaxe"` clicked (the menu's other entries REPORTED; a Diamond Sword among them would log `CRAFT minted` if clicked, and none is).

1. **`INVENTORY diamond_pickaxe slots=[]`**, then **`[<one slot>x1]`**; no `CRAFT minted` line.
2. Held: **`HELD diamond_pickaxe DIAMOND_PICKAXE x1 name="Diamond Pickaxe" [white, green] italic lore=["" [];
   "Uncommon Pickaxe" [green]]`** (EXECUTED).

### TL2 — THE IRON PICKAXE WHOLE, AND AN OLD-FORM ONE REFRESHED

The writers, READ: `rpg give` (mints and rolls), `dump: held`, `rpg refresh` (`GearRefresher.refresh`, the join's own: a
tool by its `tool_id`, re-minted by `ToolItems.remint`, whose lore is SET from the definition loaded now;
`ToolOldFormRefreshTest`). The old form is staged as GATE-armor-sets AS14 staged its pre-change helmet: a vanilla give
carrying our tag under `PublicBukkitValues` (READ, the pinned server jar: `CraftMetaItem.BUKKIT_CUSTOM_TAG` is
`"PublicBukkitValues"`; AS14 read as predicted) and the four lore lines an iron pickaxe was minted with before #396.

1. The minted one: **`HELD iron_pickaxe IRON_PICKAXE x1 name="Iron Pickaxe" [white] italic lore=["" []; "Common Pickaxe"
   [white]]`** (EXECUTED).
2. The old form: **`HELD iron_pickaxe IRON_PICKAXE x1 name=<the vanilla item's, REPORTED> lore=[<four lines>]`**, the four
   plain texts in order: `""`, **`"Bites stone like it owes it money."`**, `""`, `"Common Pickaxe"` (their styling
   REPORTED: the give names no colour).
3. **`Refreshed 1 item(s) from current content.`** (the reply AS14 read).
4. After: **the line of step 1, exactly** (the old line gone, no blank left where it stood).

### TL3 — THE SMITHING TABLE: A MINTED DIAMOND PICKAXE BECOMES A MINTED NETHERITE PICKAXE

The writers, READ: the dev enchant commands (`RpgCommand.enchant`: `clear` removes both keys; `candidate`, `level`,
`active` each write the state through `EnchantItems.write`, **which also sets the rolled mark**); `rpg durability set`
(`WeaponDurability.set`: the DAMAGE, clamped; a tool accepted since #399); `vanilla_use netherite` (#399:
`SelfTestDrivers.vanillaUse`'s netherite arm and `offer`); the table's prepare is `RpgListeners.onPrepareSmithing` (#398:
the base's id by `smithableIdOf`, `SmithingUpgrades.decide`, the result by `upgradeOf` → `ToolItems.upgrade`, which
re-mints through `GearItems.carryInstanceData`).

**WHAT THE SWORD'S UPGRADE CARRIES, AND SO A TOOL'S (READ, `GearItems.carryInstanceData`, one method for every kind):** the
id (then restamped to the upgrade's), the wear clamped to the NEW material's maximum, the enchant container as raw bytes
(candidates, levels, active choice) and the rolled mark, the quiver, the gear score. The NAME and LORE are the upgrade's,
rebuilt from its definition: **an anvil rename does not cross the table** (for the sword too). An UNMINTED base is
`NOT_OURS`: vanilla's smith.

1. The staging replies (READ, `RpgCommand.enchant`): **`Enchant data cleared -- both keys removed.`**, **`Slot 0 candidate
   0: Unbreaking (locked).`**, **`Slot 0: Unbreaking unlocked to II.`**, **`Slot 0 active: Unbreaking II<its effect
   suffix>.`** (the suffix REPORTED); the durability reply REPORTED. `rpg enchant show`: slot 0, Unbreaking II, active
   (its exact text REPORTED).
2. Held: **`HELD diamond_pickaxe DIAMOND_PICKAXE x1 name="Diamond Pickaxe" [white, green] italic lore=["Unbreaking II"
   [gray]; "" []; "" []; "Uncommon Pickaxe" [green]]`** (EXECUTED; the TWO blanks are a PRE-EXISTING finding, below).
3. **The offer (EXECUTED):** **`VANILLA use=netherite input=diamond_pickaxe result=NETHERITE_PICKAXE x1 id=netherite_pickaxe
   wear=137/2031 enchant_data=v1;unbreaking=2:0 rolled=true name="Netherite Pickaxe" [white, green] italic
   lore=["Unbreaking II" [gray]; "" []; "" []; "Uncommon Pickaxe" [green]] input_wear=137/1561
   input_enchant_data=v1;unbreaking=2:0 input_rolled=true`**. **THE CARRY IS READ AS EQUALITY ON THIS ONE LINE:**
   `enchant_data` = `input_enchant_data`, `rolled` = `input_rolled`, the wear's damage 137 = 137 under the new maximum
   (2031, READ: `ToolMaterial.NETHERITE`; the diamond's 1561). Uncommon by its footer and its name's colour.
4. **The control, the same tick:** **`VANILLA use=netherite input=plain:diamond_pickaxe result=NETHERITE_PICKAXE x1 id=none
   wear=0/2031 enchant_data=null rolled=false name=<vanilla's, REPORTED> lore=[] input_wear=0/1561 input_enchant_data=null
   input_rolled=false`**: vanilla's own upgrade (READ: `TransmuteRecipe.createWithOriginalComponents` copies the base's
   components), untagged.
5. Nothing taken: **`INVENTORY diamond_pickaxe slots=[<his held slot>x1]`** and **`INVENTORY netherite_pickaxe
   slots=[]`**. **No `SMITH took` line** (the offer is never taken).

The lines its waits can reach: the give, the four enchant replies, the durability reply, the show, the two `VANILLA` lines,
the two probes; nothing else writes in this row.

### TL4 — THE NETHERITE SWORD'S UPGRADE STILL READS AS ITS OWN GATE READ IT

GATE-sword-smithing SSA2 read, after Ben smithed by hand: "Netherite Sword" in the uncommon colour, its `Uncommon Melee
Weapon` footer, the same candidates and active choice, its wear carried. The same code path, now through `upgradeOf`'s
weapon arm (`WeaponItems.upgrade`, unchanged; `SmithingSourceTest`).

1. **One line:** **`VANILLA use=netherite input=diamond_sword result=NETHERITE_SWORD x1 id=netherite_sword wear=211/2031
   enchant_data=<E> rolled=true name="Netherite Sword" [white, green] italic lore=[…; "Uncommon Melee Weapon" [green]]
   input_wear=211/1561 input_enchant_data=<E> input_rolled=true`**: the two `<E>` the SAME bytes (its roll, REPORTED), the
   lore's last entry the footer (the rest REPORTED: its stat lines and gear score).

### BL3RAR — THE BURST, THE BLAZE STANDING WHEN ITS MOB APPEARS (GATE-mini-golem's OWED, one case)

The writers, READ: `SummonSentryGoal.tick` (`SUMMON sentry` on a change of target, `SUMMON shot` per shot,
`SUMMON burst_end` only for a burst CUT SHORT), `SummonBolt.launch` (`SUMMON hit … sent=… element=fire tick=…` at the
strike; the damage applied a tick later), `DotStatus.burnOnce` (`DOTTICK … status=scorch …`), `probe_summon`
(`SUMMONPROBE`), `probe` (`PROBE tag=b3a …`).

**THE READ IS MOVED TO 74 TICKS AFTER THE MOB** (BL3RA's was 64). EXECUTED (`ToolsGateScorchScheduleTest`, through the
real `ScorchStatus` on the clock fake): the first hit's application H1 = A + f starts the burn, every later hit refreshes
it without restarting its clock, so the burns fall at H1 + 20, + 40, + 60, + 80 …; at the read of 64, H1 + 60 = 64 when A
= S and f = 4 (f READ on the boot of 95d2c76d: every hit 4 after its shot), **the read's own tick** (the control in that
test reads 3 burns at one parity and 2 at the other). At 74, **for every f in [3, 6] and both parities: three burns before
the read, the fourth after it, none within 3 ticks of it.**

1. Cast at U; the Blaze stands 10 ticks (EXECUTED, from the file); b3a summoned at S = U + 10.
2. **`SUMMON sentry … target=<b3a> … reason=acquired:nearest tick=A`**, **A ∈ [S, S + 1]**.
3. **EVERY SHOT THE WAITS REACH, SIX (EXECUTED, `SummonSentry.burst` to the read):** **`SUMMON shot … victim=<b3a> n=1/3
   burst=A … tick=A`, `n=2/3 … tick=A+4`, `n=3/3 … tick=A+8`; `n=1/3 burst=A+50 … tick=A+50`, `n=2/3 … tick=A+54`,
   `n=3/3 … tick=A+58`**. The next burst would be A + 100, after the read (and b3a dies at the read). **Every `at=` y
   reads `203.26`** (the scaled eye; S1, read on 95d2c76d).
4. **SIX `SUMMON hit … victim=<b3a> authored=30.000 score=120 sent=36.000 … element=fire`**, each a few ticks after its
   shot (REPORTED; 4 on 95d2c76d).
5. **THREE `DOTTICK … status=scorch … sent=18.000` on b3a** (EXECUTED: `min(5% of 1000, half of 36)` = 18), at H1 + 20,
   H1 + 40, H1 + 60.
6. **At S + 74: `PROBE tag=b3a … customHP=730.000/1000.000 …`** (EXECUTED: 1000 = `MobScaling.maxHealth(200, …, 100)`;
   1000 − 6 x 36 − 3 x 18 = **730**). `SUMMONPROBE weapon=blaze_lantern … alive=true` (the rest REPORTED).
7. The kill in the read's tick: b3a's death (REPORTED), then **one `SUMMON sentry … target=none …`** at the Blaze's next
   goal tick (its reason REPORTED). **No `SUMMON shot`, `SUMMON hit` or `DOTTICK` on b3a after the read**, through the
   settle. (The second burst ends whole, so no `burst_end` is predicted.)

### MG8R — THE GOLEM'S DEATH: THE DROPS LINE AT D + 1 (GATE-mini-golem's OWED)

The writers and the READ of the tick: GATE-mini-golem's notes, *THE READ: FROM MG8'S HIT TO `setHealth(0)` TO THE DEATH
EVENT*: the hit at D is applied at D + 1 (`EntityScheduler.run`), and the whole death chain runs inside that call.

1. The cast at U at G; k8 summoned at U + 20; at U + 22 **`SUMMONPROBE weapon=mini_golem_seeds … alive=true
   health=384.000/384.000 … entity=iron_golem`**; the hit in the same tick, **D = U + 22** (from the file's waits).
2. The `damage` command's reply: **`Target is invulnerable to the given damage type`** (EXPECTED, `verification.md`: the
   listener cancels the vanilla event and prices the hit on our store).
3. **At D + 1: `SUMMON drops_cleared owner=<him> body=<the golem> entity=iron_golem stacks=<1 or 2> xp=0 tick=<D+1>`**
   (1 stack, the iron, or 2 with poppies; MG8 read 2) and **`SUMMON removed owner=<him> weapon=mini_golem_seeds
   body=<the golem> … cause=death`** (not `killed`).
4. **At D + 10 (EXECUTED, from the file): `SUMMONPROBE none owner=<him> store=0`**; **`ENTITIES ITEM count=0 radius=12
   dying=0 types=[]`**; **`ENTITIES EXPERIENCE_ORB count=0 radius=12 dying=0`**.

The lines its waits can reach: the cast's (`COOLDOWN start`, `SUMMON spawn`), the probes, the hit's reply, the two death
lines, the reads, k8's kill. The golem shoots nothing (k8 is never its target before the hit; MG8 read no shot).

## FOUND WHILE WRITING THIS GATE, NOT FIXED (for the seat)

1. **AN ENCHANTED TOOL'S TOOLTIP HAS TWO BLANK LINES** between its enchant block and its footer (EXECUTED,
   `ToolsGateArithmeticTest.tl3_…`; TL3 predicts it as it is). `EnchantLore.applied` adds a blank after the block, and a
   tool's base lore opens with the footer's own blank. **Pre-existing**: an enchanted iron tool had it before this stack,
   with the flavour block between the two blanks. INFERRED, not executed: any enchanted gear whose base lore opens with a
   blank (a shield with flavour) has it too. The fix is shared lore code, outside this brief.
2. **A MINTED DIAMOND ARMOR PIECE UPGRADED AT THE SMITHING TABLE KEEPS THE DIAMOND PIECE'S ID** (READ, not changed: the
   brief says change nothing about armor). Armor is not asked by the table (`smithableIdOf`), so it is `NOT_OURS` and
   vanilla smiths it; vanilla copies the base's whole component patch (`TransmuteRecipe.createWithOriginalComponents`), so
   the netherite chestplate carries `armor_id=diamond_chestplate`, its name and its lore. **The next refresh (his join, or
   `/rpg refresh`) re-mints it from `diamond_chestplate`'s definition, on that definition's material: a diamond chestplate
   again** (READ: `ArmorItems.mint` builds `new ItemStack(materialOf(armor.material(), …))`; the vanishing ingot is
   INFERRED from that, not booted). And netherite armor's `craft_result` claims are unreachable: mint-on-craft runs only
   through the crafting menu (`RecipeProbe.claimedBy`), and no crafting recipe makes netherite armor (INFERRED, vanilla).
   **Netherite armor arrives minted only through `/rpg give`.** The same hazard stood for a minted diamond TOOL between
   #397 and #398, which is why the two merge together.
3. **A PLAIN NETHERITE TOOL STAYS PLAIN** (vanilla's smith of an unminted diamond tool, TL3's control, or loot): only
   weapons convert on arrival (`ArrivalClaims`, Ben's answer 5 was the swords'). A plain netherite sword converts; a plain
   netherite pickaxe does not. Not covered by the brief; Ben would see it.
