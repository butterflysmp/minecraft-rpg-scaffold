# GATE — THE REST OF THE TOOLS (TL1A TO TL6), AND THE OWED RE-READS OF GATE-mini-golem (BL3RAR, MG8R) (2026-12-02)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves it.** The one gate for the tools stack (the seat's brief
of 2026-12-02, "THE REST OF THE TOOLS (24), NO FLAVOUR ON ANY TOOL, NETHERITE TOOLS AT THE SMITHING TABLE"): #395
`docs/booting-check-crlf` (B1, a rules file only), #396 `feat/tools-no-flavour` (T1), #397 `feat/tools-crafted-twenty`
(T2, T4), #398 `feat/tools-netherite-smithing` (T3, and the addendum's RULINGS A, P and L), #399
`feat/tools-selftest-drivers` (the tooling this gate drives), and this branch, `feat/tools-gate`, all on #394
`docs/mini-golem-merge-notes`. **ADDENDUM 1 (the seat, 2026-12-02) wins where it differs:** TL3's tooltip follows RULING L;
TL5 (RULING A, armor at the table) and TL6 (RULING P, an arrival) are added; every count restated. The scenario is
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
  flicker. TL5 does this with a diamond chestplate in his hand: it is never worn.
- **TL6 gives him a plain netherite pickaxe, then a plain netherite chestplate**, each converted into ours on the next tick
  (as a plain netherite sword is). The run's restore takes them back with the rest of the inventory.
- **Two zombies appear**, both NoAI: BL3RAR's (his Blaze shoots it) and MG8R's (it hits his golem once, by a command). A
  small Blaze and a small iron golem of his appear in those two rows.

**How long it runs (an ESTIMATE, the sum of this scenario's `wait:` steps, 404 ticks, not a measurement;
`tr -d '\r' < GATE-tools.yml | awk '/^  - wait:/{s+=$3} END{print s}'`, 2026-12-02, after addendum 1's TL5 and TL6):** about
twenty seconds, plus up to 40 ticks of settle after each of its **7** kill steps (`grep -c '^  - cmd: "kill '`; at most 280)
and each row's CLEAN. **THE GATE'S TOTAL TICKS: 404 of waits; at most 404 + 280 = 684 with every settle** (the CLEANs not
counted; no answer window, since there is no ask). Per row (the same awk, per section): setup 40, TL1A 52, TL1B 52, TL2 8,
TL3 18, TL4 6, TL5 18, TL6 8, BL3RAR 127, MG8R 75; the parts add to 404. *(It read 378 and 658 before TL5 and TL6.)*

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
| TL5 | F | none | none | none (the smithing view; the chestplate stays in his hand, never worn) | yes | yes |
| TL6 | F | none | none | none (two gives into his hand) | yes | yes |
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
  hand, and the smithing view; TL6's two gives of a plain netherite item, converted.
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
- **R0b:** on the DEPLOYED jar: `docs/gates/GATE-tools-r0b.ps1` **27 `PRESENT`, 0 `ABSENT`; then 5 `ABSENT`, 0 `PRESENT`;
  then 6 `PRESENT`** (40 lines; addendum 1 added RULINGS A, P and L, TL5 and TL6; it read 18 / 3 / 4 before). **READ
  OFFLINE, 2026-12-02**, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this branch's tree (`./mvnw clean package
  -DskipTests`): exactly that, 27 / 5 / 6. That reading is of a jar this boot does not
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
  - **`Loaded smithing: 9 upgrades [diamond_sword + netherite_upgrade_smithing_template + netherite_ingot -> netherite_sword, diamond_pickaxe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_pickaxe, diamond_axe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_axe, diamond_shovel + netherite_upgrade_smithing_template + netherite_ingot -> netherite_shovel, diamond_hoe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_hoe, diamond_helmet + netherite_upgrade_smithing_template + netherite_ingot -> netherite_helmet, diamond_chestplate + netherite_upgrade_smithing_template + netherite_ingot -> netherite_chestplate, diamond_leggings + netherite_upgrade_smithing_template + netherite_ingot -> netherite_leggings, diamond_boots + netherite_upgrade_smithing_template + netherite_ingot -> netherite_boots]`** (one line, whole; `SmithingToolsLoaderTest` asserts it whole, built from the nine results). No `Refusing smithing
    upgrade` line. *(5 upgrades before RULING A.)*
  - **`Convert-on-arrival: 17 materials {bow=bow, copper_sword=copper_sword, crossbow=crossbow, diamond_sword=diamond_sword,
    golden_sword=golden_sword, iron_sword=iron_sword, netherite_axe=netherite_axe, netherite_boots=netherite_boots,
    netherite_chestplate=netherite_chestplate, netherite_helmet=netherite_helmet, netherite_hoe=netherite_hoe,
    netherite_leggings=netherite_leggings, netherite_pickaxe=netherite_pickaxe, netherite_shovel=netherite_shovel,
    netherite_sword=netherite_sword, stone_sword=stone_sword, wooden_sword=wooden_sword}`** (RULING P: every upgrade's
    result claims arrival; was 9; `BootCountLinesTest`, measured). No `Refusing arrival claim` line.
  - UNMOVED: `Loaded 3 summon(s)`; the recipes 9.
  - **0** `WARN]: [Rpg]`; none of `Refusing`, `Skipping`, `SEVERE`, `Exception`, `declares behaviour:`, `Dev-only
    accessories not loaded`.
- **R0d, RECOUNTED:** exactly one **`[Rpg] Selftest: dev server, 702 scenarios across 76 gates [melee-cell, …,
  mini-golem, tools]`**. 76 files, 778 keys (`cat GATE-*.yml | tr -d '\r' | grep -cE '^[A-Za-z0-9_-]+:'`), 76 setups, so
  702. Control: GATE-mini-golem's 768 + this gate's 10 (its setup and 9 rows) = 778. Controls: `700 scenarios` ABSENT (the
  count before TL5 and TL6), `693 scenarios` ABSENT, `75 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f, THE PARSE CHECK:** as GATE-mini-golem's R0f, over this gate's table. **The replies are logged BEFORE the
  `[Server] PARSECHECK BEGIN` line**, so the window read is every line from the first reply to END. **PREDICTED:** the
  control row alone fails to parse (`Expected double` … `<--[HERE]`); the player commands reply as refusals of the
  console; the wrapped vanilla lines print nothing. **Row 6 (TL2's old-form give, with its `custom_data` and `lore`
  components) has never been parsed by a boot in this exact form**; GATE-armor-sets AS14's give of the same shape parsed and
  read as predicted.

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (51), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-tools.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 51 (26 vanilla, 25 of ours: 24 `/rpg`, and `recipes`, which
opens our screen; `ToolsGateCommandTest` asserts the 51; addendum 1 added six: TL5's give, protection, level, wear, and TL6's two gives; the rows generated from the same list, the YAML's `\"` written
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
| 7 | `give @s minecraft:netherite_chestplate 1` | `execute if entity @s run give @s minecraft:netherite_chestplate 1` |
| 8 | `give @s minecraft:netherite_pickaxe 1` | `execute if entity @s run give @s minecraft:netherite_pickaxe 1` |
| 9 | `give @s minecraft:stick 2` | `execute if entity @s run give @s minecraft:stick 2` |
| 10 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 11 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 12 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 13 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 14 | `kill @e[tag=b3a,distance=..48]` | `execute if entity @s run kill @e[tag=b3a,distance=..48]` |
| 15 | `kill @e[tag=k8,distance=..48]` | `execute if entity @s run kill @e[tag=k8,distance=..48]` |
| 16 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 17 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 18 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 19 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 20 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 21 | `recipes` | `recipes`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 22 | `rpg durability set 137` | `rpg durability set 137`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 23 | `rpg durability set 173` | `rpg durability set 173`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 24 | `rpg durability set 211` | `rpg durability set 211`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 25 | `rpg enchant active 0 0` | `rpg enchant active 0 0`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 26 | `rpg enchant candidate 0 protection` | `rpg enchant candidate 0 protection`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 27 | `rpg enchant candidate 0 unbreaking` | `rpg enchant candidate 0 unbreaking`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 28 | `rpg enchant clear` | `rpg enchant clear`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 29 | `rpg enchant level 0 0 1` | `rpg enchant level 0 0 1`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 30 | `rpg enchant level 0 0 2` | `rpg enchant level 0 0 2`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 31 | `rpg enchant show` | `rpg enchant show`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 32 | `rpg gearscore set 120` | `rpg gearscore set 120`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 33 | `rpg give blaze_lantern` | `rpg give blaze_lantern`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 34 | `rpg give diamond_chestplate` | `rpg give diamond_chestplate`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 35 | `rpg give diamond_pickaxe` | `rpg give diamond_pickaxe`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 36 | `rpg give diamond_sword` | `rpg give diamond_sword`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 37 | `rpg give iron_pickaxe` | `rpg give iron_pickaxe`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 38 | `rpg give mini_golem_seeds` | `rpg give mini_golem_seeds`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 39 | `rpg heal 1000000` | `rpg heal 1000000`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 40 | `rpg mana refill` | `rpg mana refill`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 41 | `rpg maxsummons reset` | `rpg maxsummons reset`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 42 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 43 | `rpg playerxp set @s 2 levels` | `rpg playerxp set @s 2 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 44 | `rpg playerxp set @s 3 levels` | `rpg playerxp set @s 3 levels`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 45 | `rpg refresh` | `rpg refresh`, as it is: a player command; its reply is not predicted, only that it carries no parse error |
| 46 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k8","selftest"],attributes:[{id:"minecraft:attack_damage",base:80.0}]}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k8","selftest"],attributes:[{id:"minecraft:attack_damage",base:80.0}]}` |
| 47 | `summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3a","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` |
| 48 | `time set 18000` | `execute if entity @s run time set 18000` |
| 49 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 50 | `tp @s ~20 ~ ~ -90 0` | `execute if entity @s run tp @s ~20 ~ ~ -90 0` |
| 51 | `weather clear` | `execute if entity @s run weather clear` |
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
   [gray]; "" []; "Uncommon Pickaxe" [green]]`** (EXECUTED; ONE blank, RULING L: two until the addendum).
3. **The offer (EXECUTED):** **`VANILLA use=netherite input=diamond_pickaxe result=NETHERITE_PICKAXE x1 id=netherite_pickaxe
   wear=137/2031 enchant_data=v1;unbreaking=2:0 rolled=true name="Netherite Pickaxe" [white, green] italic
   lore=["Unbreaking II" [gray]; "" []; "Uncommon Pickaxe" [green]] input_wear=137/1561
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

### TL5 — THE SMITHING TABLE FOR ARMOR: A MINTED DIAMOND CHESTPLATE BECOMES A MINTED NETHERITE CHESTPLATE (RULING A)

The writers, READ: as TL3's, and since RULING A: `RpgListeners.smithableIdOf` asks a minted ARMOR piece's id at a template
the table declares (`SmithingUpgrades.declaresTemplate`; the netherite template is one), `upgradeOf`'s armor arm,
`ArmorItems.upgrade` (re-mint through `GearItems.carryInstanceData`, then `armor_id` restamped). The chestplate is given
into his empty hand (GATE-armor-sets AS14's form), so it is never worn. Both durabilities READ (the pinned server jar):
`ArmorMaterials` DIAMOND 33 and NETHERITE 37, times `ArmorType.CHESTPLATE`'s 16: **528** and **592**.

**WHAT ARMOR HAS THAT A SWORD LACKS, READ:** a TRIM is not carried (a vanilla component; the fresh mint has none; and
every existing refresh already drops a trim from minted armor, pre-existing); a DYE is leather's alone, and no leather
piece has a row; the ROLLED mark is carried (the enchant carry moves both keys); the gear score is carried.

1. The staging replies (READ, `RpgCommand.enchant`): **`Enchant data cleared -- both keys removed.`**, **`Slot 0 candidate
   0: Protection (locked).`**, **`Slot 0: Protection unlocked to I.`**, **`Slot 0 active: Protection I<its effect
   suffix>.`** (the suffix REPORTED); the durability reply and the show REPORTED.
2. Held: **`HELD diamond_chestplate DIAMOND_CHESTPLATE x1 name="Diamond Chestplate" [white, green] italic
   lore=["Protection I" [gray]; "" []; …; "" []; "Uncommon Chestplate" [green]]`**: the enchant block, ONE blank (its base
   begins with a stat line), then its gear score, defense, set and flavour lines (REPORTED), and the footer last (the
   first and last entries EXECUTED).
3. **The offer (EXECUTED):** **`VANILLA use=netherite input=diamond_chestplate result=NETHERITE_CHESTPLATE x1
   id=netherite_chestplate wear=173/592 enchant_data=v1;protection=1:0 rolled=true name="Netherite Chestplate" [white,
   green] italic lore=["Protection I" [gray]; "" []; …; "" []; "Uncommon Chestplate" [green]] input_wear=173/528
   input_enchant_data=v1;protection=1:0 input_rolled=true`**: the netherite id, and the carry as equality on one line.
4. **The control, the same tick:** **`VANILLA use=netherite input=plain:diamond_chestplate result=NETHERITE_CHESTPLATE x1
   id=none wear=0/592 enchant_data=null rolled=false name=<vanilla's, REPORTED> lore=[] input_wear=0/528
   input_enchant_data=null input_rolled=false`** (an unminted piece has no armor id to ask: vanilla's).
5. Nothing taken: **the line of step 2 again**. **No `SMITH took` line.**

The lines its waits can reach: the give, the four enchant replies, the durability reply, the show, the two `HELD` lines,
the two `VANILLA` lines; nothing else writes in this row. **That the upgraded piece STAYS netherite at the next refresh** is
held by unit tests (`UpgradeResultsArriveAndRefreshTest`: the refresh re-mints by `armor_id`, which the upgrade restamps to
`netherite_chestplate`, whose definition mints on the netherite material); no row takes the offer, so no row refreshes it.

### TL6 — A PLAIN NETHERITE TOOL AND A PLAIN NETHERITE ARMOR PIECE CONVERT ON ARRIVAL (RULING P)

**THE PATH, READ AND NAMED** (the plain netherite sword's, unchanged): a vanilla `give` raises
`PlayerInventorySlotChangeEvent` (READ in `RpgListeners.onInventorySlotChange`'s own account: `ServerPlayer$2.slotChanged`);
`onInventorySlotChange` asks `ArrivalClaims.decide`, which since RULING P claims every upgrade's RESULT's material; the
conversion runs on his next entity tick in `convertArrival` (the slot re-checked), through `ArrivalConverter.convert`
(`GearItems.mint`, the wear carried, the enchant roll, the score stamp), logging one `ARRIVAL minted … via=slot-change`.
The `weapon=` field names the gear id (its name predates tools and armor; CC'S CALL, kept for the frozen gates that read
it).

1. The pickaxe, at the give's next tick: **`ARRIVAL minted player=<him> slot=<his held slot> material=netherite_pickaxe
   weapon=netherite_pickaxe wear=0 vanilla_enchants=0 score=null via=slot-change`** (`score=null`: a tool is unscoreable,
   READ `GearScoreItems.stampOnAcquire`). Then **`INVENTORY netherite_pickaxe slots=[<his held slot>x1]`** and **`HELD
   netherite_pickaxe NETHERITE_PICKAXE x1 name="Netherite Pickaxe" [white, green] italic lore=["" []; "Uncommon Pickaxe"
   [green]]`** (EXECUTED: rolled, but nothing active, so no enchant block).
2. The chestplate: **`ARRIVAL minted player=<him> slot=<his held slot> material=netherite_chestplate
   weapon=netherite_chestplate wear=0 vanilla_enchants=0 score=<T> via=slot-change`** (`<T>` banded on his average,
   REPORTED). Then **`HELD netherite_chestplate NETHERITE_CHESTPLATE x1 name="Netherite Chestplate" [white, green] italic
   lore=[…; "" []; "Uncommon Chestplate" [green]]`** (the rest REPORTED).

The lines its waits can reach: each give's reply, each `ARRIVAL minted` (one each: the converted item is tagged, so the
slot change it causes is left), the probe and the two `HELD` lines.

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

## FOUND WHILE WRITING THIS GATE (for the seat)

**The first draft's three findings were each RULED by the seat's addendum 1 and are FIXED in #398; they are kept here as the
record of what this gate found:**

1. **AN ENCHANTED TOOL'S TOOLTIP HAD TWO BLANK LINES** between its enchant block and its footer. **RULING L, fixed:**
   `EnchantLore.applied` (the one line every kind's lore passes) now adds its separator only when the base does not
   already begin with a blank. Measured before the fix (`EnchantLoreOneBlankTest`): tools alone; none of the four shipped
   enchantable accessories at its minted state showed two blanks in a row. Weapons, shields and armor begin with a stat
   or score line and are unchanged (the golden lore did not move).
2. **A MINTED DIAMOND ARMOR PIECE SMITHED TO NETHERITE KEPT THE DIAMOND ID**, and the next refresh turned it back into
   diamond. **RULING A, fixed:** armor joins the one upgrade mechanism (four rows; TL5).
3. **A PLAIN NETHERITE TOOL STAYED PLAIN.** **RULING P, fixed:** every upgrade's result claims arrival (TL6); a plain
   netherite armor piece converts too.

**NEW, FROM RULING A (not fixed; for the seat):**

4. **A TRIM ON A MINTED ARMOR PIECE IS LOST AT EVERY REFRESH** (READ, pre-existing, not this stack's): vanilla's trim copies
   the piece's components and adds the trim, so the trimmed piece keeps its `armor_id`; the next join or `/rpg refresh`
   re-mints it (`ArmorItems.remint` → `mint`, a fresh item), and `GearItems.carryInstanceData` carries no trim. The
   netherite upgrade (RULING A) drops a trim the same way, by the same carry. Carrying it would be a sixth thing in the
   carry, for every kind; not done.
5. **CC'S CALL, A TRIM ON A MINTED PIECE STAYS VANILLA'S:** the table asks a minted armor piece's id only at a template it
   declares (the netherite template), because armor alone has a vanilla smithing use besides the upgrade. Asked at any
   template, a minted piece with a trim template has no rule and would be REFUSED, so trimming minted armor would stop
   working. Alternative: refuse it (no trims on minted armor, which finding 4 already makes short-lived). `decide` is
   unchanged, so weapons and tools are refused at any template with no rule, as before.

## READINGS — THE BOOT OF `36dd94e4565a`, 2026-12-02 (appended; nothing above is edited)

**Approved by the seat's second diff (2026-12-02); this gate is FROZEN from that approval, and this section is its
readings, appended.** The log lines are CC's reading, by their named fields; the seat says so to Ben.

### THE CHECKLIST, TICKED (`.claude/rules/booting.md` as #395 amends it)

1. The seat's boot approval of `36dd94e4565a`; **Ben's own "ready"**.
2. The heads on origin equal the seat's list: master `7064bc97876e`, #394 `9ef4428f3db4`, #395 `3e7a0232fe2a`, #396
   `f520a6506ff7`, #397 `43411c83c28c`, #398 `5f03882228ae`, #399 `ca6a4111b037`, #400 `36dd94e4565a`; CI on each head's own
   commit (`gh run list --commit <sha>`): `pull_request:completed/success` and `push:completed/success`, every one. `git
   status --porcelain` empty; `git rev-parse HEAD` = `git ls-remote --heads origin feat/tools-gate` =
   `36dd94e4565a4ddc792d09664c503996067d7729`.
   2a. **`./scripts/check-crlf.sh`, before the backup:** `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary
   fixture skipped, a mixed text fixture still flagged; the sweep is not blind`; `swept 2172 files … 52 LF, 2120 CRLF, 0
   MIXED`; **`CLEAN -- no file in the sweep is mixed.`**
3. `java.exe` count: **0**.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-02-pre-tools` (a new folder): `run\world` **194 files, 194
   copied**; `run\plugins\Rpg` **233 files, 233 copied**. His player `.dat` 6740 bytes `331606C2628BA2EB…` (SHA-256), **wearing
   nothing** (no `equipment` compound); build file 775 bytes `ECE78D65EC2486CB…`; accessory file 95 bytes
   `FF48C3A3E4FB4DD8…`; profile 354 bytes `7B674C046EC4709E…`, `archetypeId=mage elementId=fire souls=0 lifetimeXp=712641`.
   His XP bar: `XpLevel 98`, `XpP 0.9433703`, `XpTotal 6152`. (Read by a read-only NBT reader in the scratchpad; its control:
   the three XP figures equal GATE-mini-golem's after-run reading.)
5. Saved difficulty `normal`; the overworld's `world_clocks.dat`: `total_ticks=25000` and `total_ticks=20417`; `raining=0
   thundering=0 clear_weather_time=90722`.
6. `config line 12:   dev-pack-on-join: true`; no `run\rpgfight`.
7. "BOOTING NOW" sent in its own message, with "Ben: do NOT log in until I tell you R0 passed."; the boot ran on Ben's next
   message ("ok").
8. Boot as `tail -n +1 -f <scratchpad>/feed.txt | ./scripts/dev-server.sh --refresh-content`. **The first wait matched the
   PREVIOUS boot's log** (`latest.log` from 01:08:53, newer than the previous jar of 01:08:52) while this boot was still
   building; nothing was read from it, and the wait was redone requiring the jar to be newer than this boot's feed file
   (created 06:00:41). **Deployed jar `run/plugins/rpg-0.1.0-SNAPSHOT.jar` 06:01:50.07** (3250299 bytes), **`latest.log`
   first line `[06:01:51]`**, read first; `Done (8.019s)` at 06:01:58.
9. R0 read by 06:02:20 with **0** `joined the game` lines (0 again at 06:02:27); **"R0 PASSED" sent in its own message
   before he logged in. His first join: 06:15:02.**
10. His `/stop` at 06:15:53: `Stopping server`, `Saving players`, `All dimensions are saved` (06:15:54), through
    `Awaiting termination of I/O pool`; `java.exe` count **0**. Step 9a: **`1`** `tail` live, killed, **`0`** after. Build
    file 775 bytes `ECE78D65EC2486CB…` and accessory file 95 bytes `FF48C3A3E4FB4DD8…`, **both byte-identical** to step 4;
    profile 354 bytes `238E309589CE9552…` (differs in its hash; `archetypeId=mage`, `souls=0`, `lifetimeXp=712641` EQUAL; the
    other field that moves on a session, `lastSeenEpochMillis`, not read); his `.dat` 6796 bytes, **no `equipment`
    compound**, `XpLevel 98`, `XpP 0.9433703`, `XpTotal 6152`, EQUAL. Difficulty `normal`; `total_ticks=25000` and `20417`,
    EQUAL; `raining=0 thundering=0`, EQUAL (`clear_weather_time=74531`, counted down).

### R0 — PASS

- **R0a:** `[Rpg] Build: 36dd94e4`.
- **R0b**, on the deployed jar: **27 `PRESENT`, 0 `ABSENT`; then 5 `ABSENT`, 0 `PRESENT`; then 6 `PRESENT`** (40 lines).
- **The snapshot's lines:** `SELFTEST RUN CAPTURED` (06:15:21) and `SELFTEST RUN RESTORED` (06:15:47): `accessories=[-,-,-,-]`,
  `builds=[…]`, `souls=0`, `time=1000`, `weather=clear`, each **EQUAL**; `summons=0` on RESTORED (the run's store left
  empty); **0** `NOT-RESTORED`. RESTORED `xp=712641`, `vanilla_xp=98+0.943`.
- **R0c:** `Loaded 13 abilities, 62 visuals, 5 statuses, 7 elements, 39 enchants, 4 pools, 8 fragments, 7 aspects, 31 weapons,
  1 shields, 28 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 9 recipes, 1 ores, 4 vein sizes`; `Loaded 3
  summon(s)`; **`Loaded smithing: 9 upgrades [...]`, the line whole as predicted**; **`Mint-on-craft: 62 indexed, 62
  claiming, of 89 gear definitions`**; **`Convert-on-arrival: 17 materials {...}`, whole as predicted**; `Custom recipes: 9
  registered, 0 replaced, 0 refused, of 9 authored`. **0** `WARN]: [Rpg]`; 0 each of `Refusing`, `Skipping`, `SEVERE`,
  `Exception`, `declares behaviour:`, `Dev-only accessories not loaded`.
- **R0d:** exactly one `[Rpg] Selftest: dev server, 702 scenarios across 76 gates [melee-cell, …, mini-golem, tools]` (76
  names, `tools` last); `700 scenarios`, `693 scenarios`, `75 gates` ABSENT.
- **R0e:** `FIGHTWORLD sweep path=…\rpgfight folders=0`; 0 `deleting`, 0 `orphan`.
- **R0f, THE PARSE CHECK** (54 lines fed): between the first reply and `[Server] PARSECHECK END` (06:02:20): **one**
  `<--[HERE]`, the control's `Expected double … dx=5,dy=3,dz=4]<--[HERE]`; our 25 replied as console refusals (21 `Players
  only.`, 1 `Run this as a player.`, 3 `No player was found`, 21 + 1 + 3 = 25); the 26 wrapped vanilla lines printed nothing.

### THE ROWS (`SELFTEST RUN START tools rows=9 selftest=36dd94e4`; every row START to DONE; `RUN FINISHED` 06:15:47)

| row | verdict | the lines, by named fields |
|---|---|---|
| TL1A | **AS PREDICTED; DIFFERS: ONE UNLISTED LINE** | `INVENTORY stone_pickaxe slots=[]`; `SCREEN RecipeBrowserMenu title="Recipes"`, **one** `SLOT` named `"Stone Pickaxe"` (slot 3; 8 entries in all, REPORTED); the click `slot=3 "Stone Pickaxe"`; **0 `CRAFT minted` lines**; `INVENTORY stone_pickaxe slots=[0x1]`; **`HELD stone_pickaxe STONE_PICKAXE x1 name="Stone Pickaxe" [white] italic lore=["" []; "Common Pickaxe" [white]]`**, word for word. **DIFFERS:** the clause "nothing else writes in this row" did not hold: one `MOBREMOVE 48391b9c…` (a bee this boot had seeded; writer READ, `MobNameplateManager.onMobRemove`, trace on: "death, despawn, chunk-unload", which of the three not read). |
| TL1B | AS PREDICTED | `INVENTORY diamond_pickaxe slots=[]`, then `[0x1]`; one `SLOT` named `"Diamond Pickaxe"` (slot 3; a `Diamond Sword` offered, not clicked); 0 `CRAFT minted`; **`HELD diamond_pickaxe DIAMOND_PICKAXE x1 name="Diamond Pickaxe" [white, green] italic lore=["" []; "Uncommon Pickaxe" [green]]`**. |
| TL2 | AS PREDICTED | **`HELD iron_pickaxe IRON_PICKAXE x1 name="Iron Pickaxe" [white] italic lore=["" []; "Common Pickaxe" [white]]`**; the old form `HELD iron_pickaxe IRON_PICKAXE x1 name="Iron Pickaxe" [white] lore=["" []; "Bites stone like it owes it money." []; "" []; "Common Pickaxe" []]` (the four texts in order; name and styling REPORTED); **`Refreshed 1 item(s) from current content.`**; after: **the line of step 1, exactly**. |
| TL3 | AS PREDICTED | The four replies word for word (`Slot 0 active: Unbreaking II (consumes durability on 33% of uses).`), `1424/1561 uses left (damage 137)`, show `raw: v1;unbreaking=2:0`; **`HELD … "Diamond Pickaxe" [white, green] italic lore=["Unbreaking II" [gray]; "" []; "Uncommon Pickaxe" [green]]`** (ONE blank, RULING L); **`VANILLA use=netherite input=diamond_pickaxe result=NETHERITE_PICKAXE x1 id=netherite_pickaxe wear=137/2031 enchant_data=v1;unbreaking=2:0 rolled=true name="Netherite Pickaxe" [white, green] italic lore=["Unbreaking II" [gray]; "" []; "Uncommon Pickaxe" [green]] input_wear=137/1561 input_enchant_data=v1;unbreaking=2:0 input_rolled=true`**, every field; the control `input=plain:diamond_pickaxe … id=none wear=0/2031 enchant_data=null rolled=false name="Netherite Pickaxe" [white] lore=[] input_wear=0/1561 input_enchant_data=null input_rolled=false`; `INVENTORY diamond_pickaxe slots=[0x1]`, `INVENTORY netherite_pickaxe slots=[]`; 0 `SMITH took`; 0 `MOBREMOVE`. |
| TL4 | AS PREDICTED (19 unlisted `MOBREMOVE`, no clause excluded them) | **`VANILLA use=netherite input=diamond_sword result=NETHERITE_SWORD x1 id=netherite_sword wear=211/2031 enchant_data=v1;:-1;kinetic_tremors=0:-1;unbreaking=0:-1;sharpness=0,unbreaking=0:-1 rolled=true name="Netherite Sword" [white, green] italic lore=["Kinetic" [white]; "Gear Score: 100" [gray, aqua]; "" []; "Melee Damage: 31" [gray, red]; "Attack Speed: 1.6" [gray, red]; "" []; "Uncommon Melee Weapon" [green]] input_wear=211/1561 input_enchant_data=v1;:-1;kinetic_tremors=0:-1;unbreaking=0:-1;sharpness=0,unbreaking=0:-1 input_rolled=true`**: the two enchant byte strings EQUAL, `rolled` EQUAL, the footer last. Before its first step, **19 `MOBREMOVE`** of ids never seeded in this log (REPORTED; cause not read). |
| TL5 | AS PREDICTED | `Slot 0 active: Protection I (+3 Defense).`, `355/528 uses left (damage 173)`, `raw: v1;protection=1:0`; **`HELD diamond_chestplate DIAMOND_CHESTPLATE x1 name="Diamond Chestplate" [white, green] italic lore=["Protection I" [gray]; "" []; "Gear Score: 100" [gray, aqua]; "Defense: 27" [gray, green]; "" []; "Set Bonus (4 pieces):" [gold]; "+20 Defense" [gray]; "" []; "Cut from a single lattice, and cold to the touch." [gray] italic; "" []; "Uncommon Chestplate" [green]]`**; **`VANILLA use=netherite input=diamond_chestplate result=NETHERITE_CHESTPLATE x1 id=netherite_chestplate wear=173/592 enchant_data=v1;protection=1:0 rolled=true name="Netherite Chestplate" [white, green] italic lore=["Protection I" [gray]; "" []; "Gear Score: 100" [gray, aqua]; "Defense: 27" [gray, green]; "" []; "Set Bonus (4 pieces):" [gold]; "+40 Defense" [gray]; "" []; "Salvaged from something that did not survive the fall." [gray] italic; "" []; "Uncommon Chestplate" [green]] input_wear=173/528 input_enchant_data=v1;protection=1:0 input_rolled=true`**; the control `input=plain:diamond_chestplate … id=none wear=0/592 enchant_data=null rolled=false name="Netherite Chestplate" [white] lore=[] input_wear=0/528 input_enchant_data=null input_rolled=false`; the last `HELD` equal to the first; 0 `SMITH took`; 0 `MOBREMOVE`. |
| TL6 | AS PREDICTED | **`ARRIVAL minted player=BaronVonYeetus slot=0 material=netherite_pickaxe weapon=netherite_pickaxe wear=0 vanilla_enchants=0 score=null via=slot-change`**; `INVENTORY netherite_pickaxe slots=[0x1]`; **`HELD netherite_pickaxe NETHERITE_PICKAXE x1 name="Netherite Pickaxe" [white, green] italic lore=["" []; "Uncommon Pickaxe" [green]]`**; **`ARRIVAL minted … slot=0 material=netherite_chestplate weapon=netherite_chestplate wear=0 vanilla_enchants=0 score=100 via=slot-change`** (`score=100` REPORTED); **`HELD netherite_chestplate NETHERITE_CHESTPLATE x1 name="Netherite Chestplate" [white, green] italic lore=["Gear Score: 100" [gray, aqua]; "Defense: 24" [gray, green]; "" []; "Set Bonus (4 pieces):" [gold]; "+40 Defense" [gray]; "" []; "Salvaged from something that did not survive the fall." [gray] italic; "" []; "Uncommon Chestplate" [green]]`**. One `ARRIVAL` each. |
| BL3RAR | AS PREDICTED | `COOLDOWN start … key=blaze_lantern/right_click … tick=16364` (U); the mob at S = U + 10 = 16374; **`SUMMON sentry … reason=acquired:nearest tick=16375`** (A = S + 1); **six `SUMMON shot`: `n=1/3 burst=16375 tick=16375`, `n=2/3 tick=16379`, `n=3/3 tick=16383`, `n=1/3 burst=16425 tick=16425`, `n=2/3 tick=16429`, `n=3/3 tick=16433`** (A, +4, +8, +50, +54, +58), **every `at=` y `203.26`**; **six `SUMMON hit … authored=30.000 score=120 sent=36.000 … element=fire`** at 16379, 16383, 16387, 16429, 16433, 16437 (each its shot + 4); **three `DOTTICK … status=scorch … sent=18.000 cap=18.000`** at **16399, 16419, 16439**; `SUMMONPROBE weapon=blaze_lantern … alive=true`; **`PROBE tag=b3a … customHP=730.000/1000.000`**; after the kill, **one `SUMMON sentry … target=none … reason=dropped:dead tick=16449`**, `MOBREMOVE` of b3a; no shot, hit or `DOTTICK` after the read. |
| MG8R | **AS PREDICTED; DIFFERS: THE WAITS' LIST** | `COOLDOWN start … mini_golem_seeds/right_click … tick=16517` (U), at G; k8 at U + 20; **`SUMMONPROBE … alive=true health=384.000/384.000 … entity=iron_golem`**; the hit, D = U + 22 = 16539; **`SUMMON drops_cleared … entity=iron_golem stacks=2 xp=0 tick=16540`** (**D + 1**); **`SUMMON removed … weapon=mini_golem_seeds … cause=death`**; the reply **`Target is invulnerable to the given damage type`**; at D + 10 **`SUMMONPROBE none … store=0`**, **`ENTITIES ITEM count=0 radius=12 dying=0 types=[]`**, **`ENTITIES EXPERIENCE_ORB count=0 radius=12 dying=0`**. **DIFFERS:** the list of lines its waits can reach left out the row-start clean's: `SUMMON removed … weapon=blaze_lantern … cause=clear` (BL3RAR's Blaze), `DROPS cleared=1 pad [rotten_flesh x1]` (b3a's drop) and their `MOBREMOVE`s. |

### WHAT IT FOUND (for the seat)

1. **TL1A and MG8R, two clauses that did not read as written** (above): an unlisted `MOBREMOVE` in a row whose clause said
   nothing else writes, and the row-start clean's lines missing from MG8R's list. Nothing in either row's predicted lines
   moved. **Owed in the next gate:** a row's list of reachable lines names the row-start clean and `MOBREMOVE` (trace on).
2. **NEW, PLAYER-VISIBLE: A TOOL'S RECIPE BOOK PREVIEW SHOWS TWO BLANK LINES** before its footer (TL1A, TL1B `SLOT` lines:
   `"Uses items from your inventory" [dark_gray]; "" []; "" []; "Common Axe" [white]`). The Recipe Book adds a blank under its
   own block, and a tool's lore opens with its footer's blank: RULING L's shape, in the menu's code, not in
   `EnchantLore.applied`. A weapon's preview reads one blank. Not fixed; not this boot's to fix.
3. **The rows read the netherite chestplate's set bonus as `+40 Defense`** (TL5's offer, TL6's arrival) against the diamond's
   `+20 Defense`: the netherite file's own numbers, as RULING A said.
4. **The first `Done` wait matched the previous boot's log** (checklist step 8): the condition `latest.log newer than the
   jar` holds for the OLD log against the OLD jar while a build runs. Caught before any line was read. **Owed to
   `booting.md` step 5:** the jar must be newer than the boot command's own start.

## NOTES AFTER THE MERGE OF #394 TO #400, 2026-12-02 (dated notes; appended; nothing above is edited)

### THE SEAT'S RULINGS ON THE BOOT OF `36dd94e4` (2026-12-02), AS GIVEN

The seat verified `feat/tools-gate` at `731c4cf98fec` (tree `52a567fbe2aa3481eb5ddb5afad75dcede4f08f0`) from origin:
`36dd94e4565a` its ancestor, one commit, one file, `docs/gates/GATE-tools.md` +92/−0, 0 carriage returns, 0 deleted words,
every other head unchanged. **The log lines are CC's reading; the seat says so to Ben.**

1. **TL1A: FAIL AS WRITTEN on one clause** ("nothing else writes in this row"; one `MOBREMOVE` of a bee). Every predicted
   line read. **The clause came from the seat's instruction to list every line a row's waits can reach; as a blanket it
   binds a row to the world's noise. THE SEAT WITHDRAWS THAT FORM: from now on a row binds (a) its named lines and (b) named
   absences of a stated KIND of line ("no `CRAFT minted`", "no second `SUMMON shot` burst"), never "nothing else". The
   check on a row's waits stays, for the kinds the row names (BL3RA's lesson).**
2. **MG8R: PASS.** Its predictions all read, the drops line at D + 1. The list that omitted the row-start clean was
   description, not a prediction. **MG8's rule is CLOSED; no MG8RR.**
3. **TL1B, TL2, TL3, TL4, TL5, TL6, BL3RAR: PASS. BL3's rule is CLOSED.** No ask in this gate.

### THE MERGE RECORD

**Merge approved 2026-12-02: Ben, in his own words, "good to merge"; the seat's merge approval of #394, #395, #396, #397,
#398, #399 and #400, bottom-up, by `.claude/skills/merge-procedure`.** Each PR's checks were read on the head squashed
(`--match-head-commit`), every one `build COMPLETED SUCCESS`; each next PR was retargeted to master before its base was
deleted, and rebased `--onto origin/master` from its base's ORIGINAL tip (given explicitly), its patch ids and its tree
EQUAL to the original's. `delete_branch_on_merge` is `false`; every deletion was `git push origin --delete`.

| PR | squash | ABSORBED (each: `control: PASS -- known-present tree found at <squash>; the search is not blind`) | head squashed | its original tip |
|---|---|---|---|---|
| #394 | `4bb801c535b1` | `ABSORBED at 4bb801c535b197f6763fc51f9d420b3b889c07c5` | `9ef4428f3db4` (not rebased) | `9ef4428f3db4` |
| #395 | `ca8d34fa998a` | `ABSORBED at ca8d34fa998aa5fe3829730a7a39dd25e80473b0` | `6381de9c4a8a` | `3e7a0232fe2a` |
| #396 | `f6dd3ef7aca3` | `ABSORBED at f6dd3ef7aca36502156b40664217fe95bcb8a5a6` | `c213f50098b0` | `f520a6506ff7` |
| #397 | `0bb74ef58e17` | `ABSORBED at 0bb74ef58e17952dd37b2c1dd4e32cae3888de26` | `b651dcf564e6` | `43411c83c28c` |
| #398 | `e39e9b5cec44` | `ABSORBED at e39e9b5cec442fd57d029aee46680ee4562cda22` | `60782083144a` | `5f03882228ae` |
| #399 | `ca96ffe9fa9a` | `ABSORBED at ca96ffe9fa9a33825c00f081e5e4435cc45f62df` | `754808ef1a50` | `ca6a4111b037` |
| #400 | `368be7de187f` | `ABSORBED at 368be7de187f9e8878cb64c5776723e1e9768fce` | `58dbfdf7a8ae` | `731c4cf98fec` |

**Master's head `368be7de187f9e8878cb64c5776723e1e9768fce`, tree `52a567fbe2aa3481eb5ddb5afad75dcede4f08f0`: EQUAL to the
tree the seat named.** Every merged branch deleted; `git ls-remote --heads origin` read `refs/heads/master` alone after.

**A STEP NOT AS WRITTEN, AT #396: A MERGE-SCRIPT DEFECT.** The squash subject was built by `gh pr view --json title` run
from the scratchpad, which is not a git repo; the call failed and the subject passed to `gh pr merge` was ` (#396)`. GitHub
landed the branch commit's own subject instead (read: `No flavour line on any tool: the five iron entries lose theirs (Ben:
"c none ... remove the lines from the iron tools too") (#396)`), with the body as written. **STOPPED and reported before the
next step.** The seat's ruling: the STOP was right, the history is sound, nothing is redone. **The fix, accepted and used
for #397 to #400:** the subject is built inside the repo, printed, and refused if it is empty, only `(#N)`, or says `(NOT
RUN)`; its control, four cases, read as intended (` (#396)`, empty and a `(NOT RUN)` subject STOP; a real one passes).
#400's subject was given explicitly, since its PR title carried `(NOT RUN)`.

**ONE CI RUN DIED BEFORE ANY TEST RAN, AND WAS RE-RUN ONCE (as the approval allows, once per PR).** On #399's rebased head
`754808ef` (`pull_request` run 46876100115): `wget: Failed to fetch
https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip`, in `Build and test`,
the test steps `skipped`; the `push` run on the same commit was `success`. The squash script STOPPED on it (`build COMPLETED
FAILURE`); attempt 2 was waited on by the run itself (`attempt=2 completed success`, `headSha` `754808ef…`), then the squash.

### OWED FOR THE NEXT GATE (a NEW gate file)

- **TL1AR:** the craft row again, with named absences only (no `CRAFT minted`; one `SLOT` named `"Stone Pickaxe"`), never
  "nothing else writes" (ruling 1).

### OWED CODE, FIRST IN THE NEXT STACK

- **The Recipe Book's preview of a tool shows two blank lines before its footer** (read in TL1A and TL1B's `SLOT` lines):
  one rule with RULING L, at its own writer (the menu's block, then a tool's lore opening with its footer's blank).
- **A trim on minted armor is dropped by every refresh** (READ; the netherite upgrade drops it by the same carry).

### OWED RULES, THE FIRST PR OF THE NEXT STACK (not this notes branch)

- **`booting.md` step 5:** the deployed jar's time must be newer than the boot's own start before any log line is read (the
  near-miss on this boot: the first `Done` wait matched the previous boot's log while this boot built).
- **The merge-procedure skill:** the squash subject is built inside the repo, printed, and refused if empty, only `(#N)`,
  or saying `(NOT RUN)` (the stop at #396).

### OWED TOOLING

- **A block-click driver** (a right click on a block, through vanilla's `useItemOn`, without NMS), **then MG3**.

### OWED CODE, CARRIED

- The void check's height (`SelfTestVoid` reads ±8 of his feet).
- The snap-back's free-space check.
- Tooltips unscaled by gear score: the lantern's, the seeds', the whistle's.
- Peaceful and the Blaze.

### OPEN FOR BEN

- **An anvil rename is lost by an upgrade**, every kind (the upgrade's name is rebuilt from its definition).
- **Plain tools and armor of the crafted tiers arriving from the world stay plain** (only weapons claim by `craft_result` on
  arrival; RULING P covers upgrade results only).
- Carried from GATE-mini-golem's notes: XP from a summon's death (none, the seat's ruling); the knock-up's 0.4 (read 0.290
  above the floor nine ticks after a hit); Kinetic Tremors on the seeds (barred, "That's fine for now"); the golem's
  uncracked look; the placeholders of that brief.
