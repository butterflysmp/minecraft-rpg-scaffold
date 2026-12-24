# READS FOR A LIVE PLAYTEST SERVER

**Status:** written 2026-12-11 from the seat's reads-only brief of the same day, on `docs/wolf-enchants-notes` (#523).
**This is what IS, not what should be.** Nothing here proposes a fix or a design. No code, content, config or test file
was changed, and nothing was built or booted for it.

**Origin when the reads began** (`git ls-remote --heads origin`, 2026-12-11): `master 5e3893fbc9e8452ad5f2e8fe2276443e8b3c6b4c`
(tree `a5b8ad87`), `docs/wolf-enchants-notes dc1054908ade20954dde8ea935c992f2b00b147b`, and no other branch. Every line
number in this file is as read at `dc105490`. The code is the same as master's: #523 changes only docs.

**Marks.** **READ** cites the file and the method or section, with a line number at `dc105490`, or a jar read by `javap`
from `C:\Users\Neb91\.jdks\openjdk-26.0.1\bin`. **INFERRED** says what it was inferred from. **UNVERIFIED** was neither
read nor inferred. Server reads are of `run/versions/26.3/paper-26.3.jar`, API reads of
`paper-api-26.3.build.273-stable.jar`: the build `pom.xml` pins (`paper.version 26.3.build.273-stable`). **Each section
defines its own path abbreviations at its top** (`P/` or `PAPER` = `paper/src/main/java/io/github/butterflysmp/rpg/paper/`,
`C/` or `CORE` = `core/src/main/java/io/github/butterflysmp/rpg/core/`, `S/` or `STORAGE` = the storage module's sources,
`RES` = `paper/src/main/resources/`).

**How it was read.** Five read-only agents each read one group of sections (P1; P2, P4 and P5; P3; P6 and P10; P7, P8
and P9). CC then re-read at least one cited claim per group against the tree before writing them down here:
`ATOMIC_MOVE` in each of the five `File*Repository` classes and no `runTaskTimer` in `paper/src/main` (P6, P10);
`NEXT.md` lines 6908-6913 and `MeleeHits.claimWindow(UUID victim)` (P3); `RpgListeners` lines 3190-3193, the
`setKeepInventory(true)` block (P5); `FightCommand.build`'s `requires(Permissions.DEV)` (P2); `MobScaling.maxHealth` and
`attackDamage` (P2: one line citation corrected, below); `MiningPack` lines 120-125 and `config.yml`'s
`mining.dev-pack-on-join` (P8); `loot/cascade.yml` line 31, `sources: {}` (P1). **The other citations were not re-read
by CC.** Where CC's own read changed a section, the section says so in a line beginning **CC's read**.

**Order.** P1 to P10 as the brief numbers them. Each section ends with its three findings for a playtest with friends and
the list of what it did not read.

---

## P1. A NON-OP PLAYER'S GAME

Repo `minecraft-rpg-scaffold`, branch `docs/wolf-enchants-notes`, HEAD `dc105490`. Read-only. Paths below are relative to
`paper/src/main/java/io/github/butterflysmp/rpg/paper/` (PAPER), `paper/src/main/resources/` (RES), `core/src/main/java/io/github/butterflysmp/rpg/core/` (CORE), `storage/src/main/java/io/github/butterflysmp/rpg/storage/` (STORAGE).
Line numbers are as read at `dc105490`.

### P1.0 Permissions a non-op has

| node | default | mark |
|---|---|---|
| `rpg.command.cast`, `.stats`, `.party`, `.menu`, and one per screen: `.level .build .gear .vault .anvil .craft .recipes .enchanting .grindstone .settings .catalogue .rifts .pylon` | true (`rpg.command.cast`: **op** since 2026-12-24) | **READ** RES/paper-plugin.yml `permissions:` l.31-94 |
| `rpg.command.admin`, `rpg.command.give`, `rpg.command.dev` | op | **READ** same, l.37-45 |
| `/rpg give` requires `Permissions.GIVE` | op-only | **READ** PAPER/command/RpgCommand.java `build`, `literal("give")` l.254-255; Permissions.java `GIVE` l.21 |
| `/rpg spawn`, `/rpg playerxp`, `/rpg mining`, `/rpg fight ...` require `Permissions.DEV` (mining and fight also need the dev-server marker) | op-only | **READ** RpgCommand.java l.420-421, l.538-539, l.612-613; PAPER/fight/FightCommand.java `build` l.51 |

### P1.1 First join (fresh profile)

- Profile defaults: class (`archetypeId`) = `"none"`, element = `"none"`, level field 1, experience 0, lifetimeXp 0, nexus slot 8. **READ** STORAGE/PlayerProfile.java `fresh(UUID)` l.560-566; `NONE = "none"` l.391; `DEFAULT_NEXUS_SLOT = 8` l.388.
- A missing profile file becomes `PlayerProfile.fresh`. **READ** PAPER/profile/ProfileService.java `onJoin` l.50-52.
- Effective level at lifetimeXp 0 is 1 (`effectiveLevel = min(levelFor(xp), ACTIVE_CAP=50)`; MAX_LEVEL 99). **READ** CORE/progression/PlayerLevel.java `effectiveLevel` l.181-183, `MAX_LEVEL` l.55, `ACTIVE_CAP` l.65. That `levelFor(0) == 1` is **INFERRED** from the loop `for level = MAX_LEVEL..1` at l.118-122 (body not read to the end).
- Items given at join: the Nexus star, converged into the locked slot (default 8), and the Ability Stone, converged into its slot if the stone is enabled (absent = enabled). **READ** PAPER/listener/RpgListeners.java `onJoin` l.1019 ff. (the `whenSettled` block calling `NexusSlots.converge`, then `convergeStone`); `convergeStone` l.1124-1129.
- No weapon, armour or starter kit: **READ** the join handler has no other mint; grep for `starter|first join|hasPlayedBefore` in PAPER found only a javadoc mention (PAPER/weapon/EnchantRollItems.java l.37). Kits are removed: **READ** RES/content/weapons/boltor.yml comment l.385-387 ("Kits are removed ... no class starts with a weapon"); RES/content has no `kits/` folder (**READ** by `ls`).
- On join, any plain claimed vanilla weapon already in the inventory converts to ours (`convertArrivalsOnJoin`). **READ** RpgListeners.java l.484-495, called from `onJoin`.
- Death: inventory kept, level kept, drops cleared, dropped XP 0. **READ** RpgListeners.java `onPlayerDeath` l.3177-3193.

### P1.2 Choosing / changing class and element

| route | permission | level gate | mark |
|---|---|---|---|
| `/build` (or Nexus hub's Build button, or `/menu` -> Build) -> Class picker / Element picker | `rpg.command.build` (true) | none (`BUILD` has gate `null` -> `unlockLevel()` 1) | **READ** PAPER/menu/NexusScreens.java `enum Screen` (BUILD row) and `unlockLevel()` l.91, `refusal` l.112 |
| The Build screen is the ONLY writer of the cell; `/rpg class`, `/rpg element`, `/rpg build set` were deleted | - | - | **READ** PAPER/menu/BuildMenu.java class javadoc l.26-28 |
| Class options = every class some pool names: `mage`, `melee`, `ranger` | - | none found | **READ** CORE/build/BuildRules.java `classes` l.26; pools RES/content/builds/*.yml `class:` |
| Element options = elements with a pool for the current class: mage -> fire; melee -> fire, undead; ranger -> fire | - | none found | **READ** BuildRules.java `elementsFor` l.35; builds/mage_fire.yml, melee_fire.yml, melee_undead.yml, ranger_fire.yml (`melee.yml`, `ranger.yml` have no `element:` and are class-wide pools: **READ** PAPER/content/PoolLoader.java l.82-92) |
| Changing class keeps the element only if the new class has a pool for it, else clears it to `none`; nothing is granted; cooldowns kept | - | - | **READ** PAPER/menu/BuildPickerMenu.java `chooseClass` l.167-173 and its javadoc |
| No cost, no cooldown on a cell change was found | - | - | **INFERRED** from `applyCell` (l.187-199) writing straight through `profiles.setCell`; grep `level` in BuildPickerMenu.java and BuildRules.java: 0 hits |
| 7 element files load (fire, kinetic, nature, undead, void, water, wither) but only fire and undead are pickable | - | - | **READ** `ls` RES/content/elements + the pools above |

### P1.3 Experience and screen level gates

- Player level is driven by lifetime XP, which grows ONLY in `onPlayerExpChange` (LOWEST), one for one with the vanilla orb amount. **READ** RpgListeners.java `onPlayerExpChange` l.3030-3034.
- That event fires only on ORB PICKUP; `/xp`, `setLevel/setExp`, enchant spend and grindstone refund do not move the level; a bottle o' enchanting does. **READ** as the javadoc above `onPlayerExpChange` (l.~2980-3010), which records a jar measurement; the measurement itself is not re-run here (**UNVERIFIED** by me).
- Sources that pay NO XP: a Phalanx shot's death (`onShotDeath` l.1368), a summon's death (`onSummonDeathDrops` l.1463), a player's death (l.3193), the dragon fight's dragon (PAPER/fight/FightInstance.java `onDragonDeath` l.819-825). **READ**.
- Everything else (vanilla mob kills, ore, smelting, breeding, fishing...) pays through vanilla orbs. **INFERRED** (no other `setDroppedExp`/orb writer found by grep in PAPER); vanilla XP behaviour itself **UNVERIFIED**.
- The only other writer is `/rpg playerxp set` (DEV, op). **READ** PAPER/profile/ProfileService.java `setLifetimeXp` l.321; RpgCommand.java l.538-539.
- Mining patches pay `raw_iron` (no item from the table below) and are placed only by `/rpg mining place|roll` (DEV + dev server). **READ** RES/content/ores/iron.yml `payout`; RpgCommand.java l.612-620. That no natural patch generation exists is **INFERRED** (MiningService public methods l.108-412 list no generator; bodies not read).

| screen (`/cmd`) | level gate | mark |
|---|---|---|
| level, build, gear, settings, catalogue, rifts | 1 (no gate) | **READ** NexusScreens.java `enum Screen` + `unlockLevel` l.91 |
| craft, recipes | 3 | **READ** PAPER/menu/NexusStationGate.java `Station.CRAFTING(3, ...)` l.93 |
| anvil | 7 | **READ** NexusStationGate.java l.111 |
| enchanting | 10 | **READ** l.113 |
| grindstone | 13 | **READ** l.114 |
| vault | 20 (`VaultPageGate.HUB_SHORTCUT_LEVEL`) | **READ** NexusStationGate.java l.145; CORE/vault/VaultPageGate.java l.79 |
| The gate applies to the Nexus/command route only; a world crafting table, anvil, enchanting table, grindstone, ender chest "still works" | - | **READ** the `worldRoute` strings, NexusStationGate.java l.93-145. That the world block opens with no level check is **INFERRED** from those strings + RpgListeners.java `hijackedBlocks` l.677 ff. (open path `openHijackedBlock` not read) |

### P1.4 Every item id and how a non-op gets it

Sources wired (all **READ**):
- **R** = our shaped recipe (RES/content/recipes/<id>.yml), registered as a Bukkit recipe (PAPER/content/RecipeRegistrar.java l.97-123). A world crafting table opens OUR CraftingMenu (RpgListeners.java `hijackedBlocks` l.677-681), which mints (PAPER/menu/InventoryCraft.java l.319). The player's own 2x2 grid shows no result for a minted recipe (RpgListeners.java `onPrepareCraft` l.2868-2884).
- **V** = vanilla recipe whose result material the item claims by `craft_result:`; minted on craft in our menu (PAPER/menu/RecipeProbe.java `claimedBy` l.384-397).
- **A** = convert-on-arrival: an untagged item of the claimed material entering the inventory is minted (RpgListeners.java `onInventorySlotChange` l.423-450). Claims are WEAPONS with `craft_result` plus SMITHING results only (CORE/weapon/ArrivalClaims.java `build` l.52-66: `if (!(g0 instanceof WeaponDefinition w) ...) continue`). So a vanilla sword/bow/crossbow from a mob, chest or trade becomes ours; vanilla armour, tools and shields obtained that way stay vanilla (**INFERRED** from that loop).
- **S** = smithing upgrade, RES/content/smithing.yml `upgrades:`; handled in RpgListeners.java `onPrepareSmithing` l.551-561.
- **Loot table**: NOT WIRED. RES/content/loot/cascade.yml `sources: {}` l.31 and its header l.5 ("NOTHING IN THE GAME ROLLS THIS YET"); the only consumer is the dev `/rpg loot` (RpgPlugin.java l.389-396 load, l.1208-1210 `LootDevCommand`; `LootRolls.roll` called only in PAPER/command/LootDevCommand.java l.83). **READ**, prior note confirmed.
- **Mob drop / fight reward**: none of ours. Custom mobs spawn only via `/rpg spawn` (DEV) or the fight (RpgCommand.java l.420, FightInstance.java l.720/1327, MobSplitter); the dragon fight opens only via `/rpg fight rift` (DEV) and suppresses drops and XP (FightInstance.java `onDragonDeath` l.819-825). No item id from the table appears in RES/content/mobs or fights except the vanilla `bow` a Phalanx holds (mobs/phalanx.yml `main_hand: bow` l.22) — whether it can drop is **UNVERIFIED**. **READ** (grep of every weapon id over mobs/, fights/, summons/).

| kind | id | non-op route | mark |
|---|---|---|---|
| weapon | boltor | R (boltor.yml); its own weapon file still says "NO RECIPE" (weapons/boltor.yml l.385) — stale | READ |
| weapon | bone_whistle | R | READ |
| weapon | breacher | R | READ |
| weapon | crystal_shard_staff | R | READ |
| weapon | cursed_emerald | R | READ |
| weapon | flint_staff | R | READ |
| weapon | lapis_staff | R | READ |
| weapon | living_lantern | R | READ |
| weapon | mini_golem_seeds | R | READ |
| weapon | slingshot | R (2x2 shape; table only, not own grid) | READ |
| weapon | wooden_sword | V, A | READ |
| weapon | stone_sword | V, A | READ |
| weapon | copper_sword | V, A | READ |
| weapon | golden_sword | V, A | READ |
| weapon | iron_sword | V, A | READ |
| weapon | diamond_sword | V, A | READ |
| weapon | netherite_sword | S (from diamond_sword), A | READ |
| weapon | bow | V, A | READ |
| weapon | crossbow | V, A | READ |
| weapon | blast_fungus | NONE (file: "no recipe", l.17) | READ |
| weapon | blaze_kings_staff | NONE (no recipe, no craft_result; only in dev loot source) | READ |
| weapon | blaze_lantern | NONE (l.13, l.22) | READ |
| weapon | bone_club | NONE (l.13, l.19) | READ |
| weapon | broken_bottle | NONE (l.14, l.20) | READ |
| weapon | dragons_breath | NONE (l.427) | READ |
| weapon | dragons_plume | NONE | READ |
| weapon | knell_beam | NONE (l.27 "dragon drop later") | READ |
| weapon | locust | NONE (l.264) | READ |
| weapon | revenant_repeater | NONE (l.12) | READ |
| weapon | short_bow | NONE (no recipe file, no craft_result; `bow` material is claimed by `bow`) | READ |
| weapon | soul_knife | NONE (l.16-20) | READ |
| weapon | withered_shortbow | NONE | READ |
| armor | leather_helmet / _chestplate / _leggings / _boots | V (4 rows) | READ |
| armor | chainmail_helmet / _chestplate / _leggings / _boots | V claimed (`craft_result`), but vanilla has no chainmail crafting recipe, and armour does not convert on arrival (INFERRED, above) -> NONE by crafting (4 rows). A vanilla trade or drop of a plain chainmail piece: UNVERIFIED | READ (no recipe; CC's read below) |
| armor | copper_helmet / _chestplate / _leggings / _boots | V (4 rows) | READ |
| armor | golden_helmet / _chestplate / _leggings / _boots | V (4 rows) | READ |
| armor | iron_helmet / _chestplate / _leggings / _boots | V (4 rows) | READ |
| armor | diamond_helmet / _chestplate / _leggings / _boots | V (4 rows) | READ |
| armor | netherite_helmet / _chestplate / _leggings / _boots | S (from diamond piece), A via smithing claim (4 rows) | READ |
| armor | wither_rot_helmet / _chestplate / _leggings / _boots | NONE (armor/wither_rot.yml l.19) (4 rows) | READ |
| tool | wooden_/stone_/copper_/golden_/iron_/diamond_ pickaxe, axe, shovel, hoe | V (24 rows) | READ |
| tool | shears | V (tools/iron.yml l.81-85) | READ |
| tool | netherite_pickaxe / _axe / _shovel / _hoe | S, A via smithing claim (4 rows) | READ |
| shield | shield | V (shields/shield.yml l.35) | READ |
| accessory | blink_tome | NONE (l.15) | READ |
| accessory | clump_of_gold | NONE (l.8) | READ |
| accessory | healing_tome | NONE (l.13) | READ |
| accessory | mana_necklace | NONE (l.10) | READ |
| accessory | brawlers_gauntlet | NONE, `dev_item: true` l.39 | READ |
| accessory | fletchers_quiver | NONE, `dev_item: true` l.39 | READ |
| accessory | keen_charm | NONE, `dev_item: true` l.26 | READ |
| accessory | mending_charm | NONE, `dev_item: true` l.26 | READ |
| accessory | sages_scroll | NONE, `dev_item: true` l.32 | READ |
| accessory | ward_charm | NONE, `dev_item: true` l.28 | READ |
| ammo | amethyst_shard, copper_nugget, dye (16 dyes), egg, flint, gold_nugget, iron_nugget, snowball | plain vanilla items, never minted; vanilla means (8 rows) | READ (PAPER/content/AmmoLoader.java javadoc "one vanilla item"); vanilla sources UNVERIFIED |
| fragment | fragment_vigor, _focus, _keen, _mending, _ward | not items; picked on the Build screen in any of the 4 cells (5 rows) | READ (FragmentLoader.java javadoc l.23 "never minted, never an item"; builds/*.yml) |
| fragment | fragment_ember_cache | Build screen, ranger/fire only | READ |
| fragment | fragment_soul_vessel, fragment_reaper | Build screen, melee/undead only (2 rows) | READ |

Armour ids are the piece's material unless a piece names `id:` (**READ** PAPER/content/ArmorLoader.java l.288-291); tool ids are the `tools:` keys; shield/ammo/fragment ids are file names (**READ** ShieldLoader.java l.46, AmmoLoader.java l.69, FragmentLoader.java l.60).

**NONE count per kind** (rows = minted ids):

| kind | ids | NONE |
|---|---|---|
| weapon | 32 | 13 |
| armor | 32 | 8: 4 wither_rot, and 4 chainmail by crafting (a vanilla trade or drop UNVERIFIED) |

**CC's read (chainmail):** `jar tf run/versions/26.3/paper-26.3.jar` lists under `data/minecraft/recipe/` the helmet
recipes `copper_helmet.json`, `diamond_helmet.json`, `golden_helmet.json`, `iron_helmet.json`, `leather_helmet.json`,
`leather_helmet_dyed.json`, `netherite_helmet_smithing.json` and `turtle_helmet.json`, and no `chainmail_*` file at all.
The control is `iron_helmet.json`, found by the same listing. **READ: the 26.3 server has no chainmail crafting
recipe.** This replaces the agent's "as far as I know" and moves the armour NONE count from "4-8" to 8 by crafting.

**The Ability Stone** given at join is the build system's item (`StoneItems`; `Keys.java` l.478-483 "Named for the
ITEM's system ... the deleted `ability_stone` weapon"), **READ**: not the weapon deleted in 2026-11.
| accessory | 10 | 10 (6 dev_item) |
| tool | 29 | 0 |
| shield | 1 | 0 |
| ammo | 8 | 0 (vanilla items) |
| fragment | 8 | 0 (build-screen picks) |

### Not read
- RpgListeners.java (≈4,300 lines) beyond the handlers cited; RpgPlugin.java beyond l.225-640, 1195-1215.
- CraftingMenu / InventoryCraft commit logic, CraftResultIndex, RecipeRegistrar's dropped-recipe path, SmithingUpgrades.decide / `smithableIdOf` (whether a PLAIN diamond piece upgrades).
- `openHijackedBlock` (whether world blocks check level), NexusMenu's own gate code, the ender-chest vault route.
- PlayerLevel curve values (XP per level), LevelMenu, LevelBonus.
- Custom mob equipment drop chances; Catalogue menu slot policy; abilities/aspects/enchants YAML; element files' contents.
- Any vanilla behaviour (drop rates, trades, orb rules) — not checked against the jar. (The chainmail recipe was, by CC, above.)

### Three findings that most affect a playtest with friends
1. **READ** — 31 minted ids are unobtainable without an op by any route read here: 13 of 32 weapons (every rare/epic/legendary weapon), all 10 accessories, the 4 Wither Rot pieces, and the 4 chainmail pieces by crafting (CC's read; a vanilla trade or drop UNVERIFIED). The loot cascade has no source (`cascade.yml` `sources: {}`), and only the dev `/rpg loot` reads it; `/rpg give` is op-only.
2. **READ** — A fresh player starts with class `none` and element `none`, and gets only the Nexus star and the Ability Stone. He has no weapon, because kits were removed. He must open `/build` (no level gate) and pick one of 4 cells: mage/fire, melee/fire, melee/undead or ranger/fire.
3. **READ** — All boss and custom-mob content needs an op: the dragon fight (`/rpg fight rift`), custom mobs (`/rpg spawn`) and mining patches all require `rpg.command.dev`. The dragon pays no item and no XP. Level comes only from vanilla XP orbs, one for one, and gates craft 3, anvil 7, enchanting 10, grindstone 13 and vault 20. The world blocks are said to bypass these gates (INFERRED).

---

## P2. WHAT FIGHTS HIM

### Which mobs exist
- **Every vanilla mob, through vanilla spawning.** The plugin has no `CreatureSpawnEvent`/`EntitySpawnEvent` handler. A grep of `P/` for `CreatureSpawnEvent|EntitySpawnEvent|SpawnReason` finds only `world.spawn(...)` call sites, so nothing cancels, replaces or adds a natural spawn. **INFERRED** (grep, absence).
- **There are 7 authored mobs** in `paper/src/main/resources/content/mobs/`: `dark_mage` (wither_skeleton, 6000 HP), `ender_dragon` (ender_dragon, 20000), `knell` (wither_skeleton, 360), `phage` (creeper, staged 80 to 160), `phalanx` (wither_skeleton, 240), `skreel` (wither_skeleton, 120, `mount: withered_mount`), `withered_mount` (spider, 160). **READ** (each file's top keys).

### Are vanilla spawns scaled, and by what rule
Every mob that enters a world (spawn or chunk load) is seeded. **READ**: `P/listener/RpgListeners.java` `onEntityAdd` L1137 calls `nameplates.onMobAppear`, which calls `P/health/MobNameplateManager.java` `seed` L158. The rule:

| Term | Rule | Mark |
|---|---|---|
| Hostile? | `mob instanceof Enemy` | **READ** `P/health/MobClassifier.java` `isHostile` L23-24 |
| Custom? | carries a `mob_id` PDC tag of a loaded definition. The type is not consulted: an ordinary wither skeleton stays vanilla | **READ** `MobNameplateManager.seed` L167-168 + javadoc L142-144 |
| Gear score (hostile only) | a stored PDC score if one is valid (1..500), otherwise rolled once from the mob's position and stored | **READ** `seed` L171-180, `rollAndStore` L224-227 |
| Score by dimension | OVERWORLD 100 and NETHER 200 at every distance. END is 300 out to 1000 blocks from 0,0, then +1 per 100 blocks, capped at 500. NORMAL and CUSTOM environments count as OVERWORLD | **READ** `C/mob/DimensionGearScore.java` L30-53. `P/health/MobOrigin.java` `dimensionOf` L30. `C/mob/MobGearScore.java` CAP L18 |
| Max HP | base × (custom ? 1 : **5**) × (hostile ? GS/100 : 1). Goes into the custom store only | **READ** `C/mob/MobScaling.java` L29, L38, L48, L68. `seed` L188 |
| Melee damage | the same product applied to the vanilla ATTACK_DAMAGE | **READ** `MobScaling.attackDamage` L61-65 (**CC's read:** the agent cited L55-58, which is the javadoc above it). `seed` L191 |
| Difficulty | mob-to-player damage is undone back to NORMAL. On PEACEFUL, vanilla drops the hit before any event fires | **READ** `C/mob/VanillaDifficulty.java` javadoc L3-24 |

So in the overworld a vanilla zombie has ×5 HP and ×5 melee. Passive mobs get ×5 HP and no score. **INFERRED** (from the table).

### How each authored mob can come to exist (natural spawn: none for any of them)

| Mob | Routes | Mark |
|---|---|---|
| all 7 | `/rpg spawn <mob> [stage n] [gs]`. Needs `rpg.command.dev` (`default: op`) | **READ** `P/command/RpgCommand.java` L420-421, spawn + `MobSpawner.stampCustom` L989-996. `paper/src/main/resources/paper-plugin.yml` `rpg.command.dev` |
| all 7 | `/rpg selftest` scenarios through `SelfTestService.Spawner`. Needs DEV | **READ** `P/selftest/SelfTestCommand.java` L26, `SelfTestDrivers.java` L699. Which spawner implementation is bound: **not read** |
| withered_mount | is also spawned under a Skreel by `/rpg spawn skreel` | **READ** `RpgCommand.java` L1029-1031 |
| phage | the children of a Phage's split (only on a Phage's death) | **READ** `P/health/MobSplitter.java` `onDeath` L59, spawn L87-88 |
| dark_mage | spawned by the arena fight (`spawnMage`), stored GS 100 | **READ** `P/fight/FightInstance.java` L1312-1330, `MAGE_GEAR_SCORE` L63 |
| ender_dragon (authored) | spawned by the arena fight with `fight_dragon` tag, stored GS 100 (it reuses `MAGE_GEAR_SCORE`) | **READ** `FightInstance.java` L720-724 |
| vanilla End dragon | vanilla's own End dragon has no `mob_id`, so it is seeded as a vanilla hostile: ×5, END score (300 near 0,0) | **INFERRED** (seed rule above + API `EnderDragon extends ... Enemy`, read by javap from paper-api `org.bukkit.entity.EnderDragon`). No plugin hook on the vanilla End fight was found (grep) |
| any | vanilla `/summon` with a hand-written `BukkitValues` mob_id (op only) | **INFERRED** (`seed` keys on the PDC tag. The javadoc at L203-206 names `/summon ... BukkitValues`) |

Only 5 code sites call `stampCustom` (grep): RpgCommand L996 and L1031, FightInstance L721 and L1328, MobSplitter L88. **READ**.

### How a non-op starts the dragon fight
- Every `/rpg fight ...` subcommand (`rift`, `start`, `enter`, ...) requires `rpg.command.dev` **and** a dev server (`-Drpg.dev=true`). Without that flag it replies "The fight fixture runs only on a dev server". **READ** `P/fight/FightCommand.java` L51, `reply` L131-134. `RpgPlugin.java` L313 (`devServer = Boolean.getBoolean(...)`).
- The only call to `openRift` is the dev command's `RiftOps`. **READ** `RpgPlugin.java` L1212-1214. Grep for `openRift(`: WaypointService L332 + that one caller.
- After an op has opened a Rift, a non-op can enter it by channelling through `/rifts` (everyone, `default: true`), with these conditions:
  - he is the Rift's owner or in the owner's party (`mayUse`).
  - the Rift has uses left: 6 uses and 24000 ticks.
  - he is not already in a fight world.
  - the fight begins at the first arrival.
  **READ**: `C/waypoint/WaypointBook.java` `mayUse` L165-166, `LIFE_TICKS` L44, `USES` L47. `P/waypoint/WaypointService.java` L168-180, `openRift` L332-341, `completeRift` L287-294. `paper-plugin.yml` `rpg.command.rifts`.
- Waypoints live in memory, so a restart loses an open Rift. **READ** `WaypointService.java` `clearFor` javadoc L356-357 ("Waypoints are in memory").
- **So a survival server with no op and no `-Drpg.dev=true` has no route into the dragon fight.** **INFERRED** (from the above).

### P2: the 3 findings that matter most
1. **Every vanilla hostile has ×5 HP and ×5 melee in the overworld, ×10 in the Nether and ×15 to ×25 in the End, whatever the difficulty.** **READ** (MobScaling L48-68, DimensionGearScore L30-53).
2. **None of the 7 authored mobs spawns naturally.** Each needs an op command, the selftest, a Phage's death, or the dev-only fight. **INFERRED** (grep for spawn hooks + the 5 `stampCustom` sites, READ).
3. **The dragon fight cannot be started without an op on a `-Drpg.dev=true` server.** After that, only the opener and his party can use the Rift, for 6 uses or 20 minutes. **READ** (FightCommand L51/L131, WaypointBook L44-47/L165).

### P2: not read
- `FightFixtures.enter` and `start`: the requirements and refusals of the entry itself.
- The binding of `SelfTestService.Spawner`, and `SelfTestGuard`.
- `MobGrower`: it grows Phages and spawns none, but only its signature was read.
- The authored mobs' full YAML below their top keys.
- `content/loot`, `content/summons`.
- Whether `FightWorlds` affects vanilla End generation.

---

## P3. TWO PLAYERS

Read-only sweep at `dc105490` (branch `docs/wolf-enchants-notes`). Every `file:line` below was opened and its surrounding
lines read, so every citation is READ. Where I judged something (that a row needs two players, or that a status still
stands), the line says INFERRED and why. Paths are relative to `docs/`.

**Resolution check, done once for every row.** I searched all of `gates/*.md`, `NEXT.md` and `PLAYTEST.md` for a run of
"the two-player gate", or for any second account, client or player that ever joined. **I found none.** Lapis (2026-09-08)
and the parties box (2026-12-02) both say there is no second account. The newest mentions (`GATE-wither-rot.md:459`,
`GATE-login-mana.md:482`, `GATE-paper-26.3.md:1093`) still list the gate as OWED. `GATE-wolf-enchants.md` and
`GATE-strength.md`, the latest gates, have no two-player line at all. So every item below is **still unrun as far as the
record shows.** I did not trace each row through every later `-R` or notes gate one by one.

### 1. Hits on one mob (two players hitting one mob)

- `NEXT.md:6908` — multi-attacker i-frames. `MeleeHits.claimWindow` keys on the VICTIM, so "in co-op a second player hitting the same mob inside the window deals **nothing**". Recorded as a deliberate divergence, and the per-attacker window is "its own later fork". Never observed with two players (INFERRED: no second account exists). The source still keys on the victim (READ: `paper/.../weapon/MeleeHits.java` `claimWindow(UUID victim)`).
- `NEXT.md:6915` — "Co-op knockback leaks one push", from the same per-victim window. Deliberate, and "not fixed at the gate". The multi-attacker pass "must first verify" that `EntityKnockbackEvent` exposes the attacker (OPEN, unread).
- `NEXT.md:6780` — "**co-op**, where a second player's refused click is a separate attack vanilla has no reason to suppress", one of "three cases this session could not speak to", which "remain live" (OPEN).
- `NEXT.md:6664` — "Still open: … sweep × the multi-attacker/co-op edge" (Still open).
- `NEXT.md:6858` — "Still open from Stage 1, untouched here: … the multi-attacker i-frame edge, and PvP" (Still open).
- `NEXT.md:6564` — crit against "the multi-attacker edge" (Not in scope, recorded).
- `GATE-ignite.md:494` — "Attribution across two lighters … a pack lit by two players, chained by one kill. It needs a second account … the two-player case is unwitnessable here" (unwitnessable, unit row only).

### 2. Per-player abilities and aspects

- `GATE-build-aspects.md:133` / `:137` — BA5: a second player without the aspect casts base Solar Lance and gets no detonation. The reading is "reported good or skipped -- not itemised by Ben … Not PASS on its own". `:207`: the mutation "derive into the global registry" is "**NOT RUN, and no unit test can see it** … BA5 is its only witness" (NOT RUN).
- `GATE-healing-tome.md:250`–`255` — "That another player within 8 blocks is healed … **NOT READ** … **OWED** to a boot with two players". Repeated at `:286` ("NOT READ") and at `plans/PLAN-healing-tome.md:196` ("NOT READ … Owed").
- `GATE-tomes.md:594` — "Another player's heal, and another player's summon (#379): no second player on a boot" (OWED, unit-held).
- `GATE-tomes-2.md:318` — "Another player's heal and summon" (OWED, unit-held).
- `GATE-tomes.md:669` / `GATE-tomes-2.md:339` — "other players' summons are healed (until parties)" (OPEN FOR BEN). INFERRED: the parties stack later withheld heals from outsiders (`GATE-parties.md:3`), which is itself unread with two players.
- `GATE-blink-tome.md:295` — "A second player (players never trigger it; Ben: 'until we do a pvp pass')". Repeated at `:575` ("NOT READ … a second player (both tomes)").
- `GATE-mining-slice1.md:488` — M-SECOND-PLAYER, each player sees their own patch: "**NOT READ.** Ben, QB: 'No' second client". Also `:29`.
- `GATE-mining-s1c.md:369` — C-SECOND-PLAYER (NOT READ). Also `:30`.
- `GATE-mining-s2.md:409` — S2-SECOND-PLAYER: "NOT READ. Ben, Q4 'no' second client". Also `:29` and `:52` ("still carried").
- `GATE-mining-auto.md:7` / `:417` — "The one mining row still carried, never read: M-SECOND-PLAYER". The selftest refuses with two players online. Also in `plans/PLAN-mining.md:1637`, `:1666`, `:1682` and `:1701` (carried).
- `GATE-accessory-stack.md:503` — "The multiplayer edge (G2e): needs a second player" (OWED list). Per `plans/PLAN-clump-of-gold.md:138`, G2e is that a refused piglin targets nobody, where vanilla would move on to a farther player without gold.
- `GATE-melee-cell.md:357` — MC17: a thrust that hits another player adds no PLAYERHIT line: "**NOT READ.** No second player joined". Also `plans/PLAN-selftest.md:183` and `plans/PLAN-melee-class.md:394`.
- `GATE-implosion-drag.md:491` — "A second player (the selftest refuses one): two players in one drag are each their own victim" (not staged).
- `GATE-wither-rot.md:45` — "**UNREAD** … a second player (the strike sparing a player, and a party)", held by `ArmorStrikesTest` (UNREAD).

### 3. Parties

- `GATE-parties.md:3`–`7` — "NO BOOT OF IT READS A RULE THAT NEEDS TWO". The list: immunity between members, a heal withheld from an outsider, a summon defending a member, invite, join, kick, the cap of 6, promotion and offline removal. These are "OWED to a two-player gate", and Ben deferred it "for a few days" (OWED).
- `GATE-parties.md:309` — "OWED TO A TWO-PLAYER GATE: every rule in the box at the top" (OWED).
- `GATE-parties.md:417` — the seat: "The two-player rules remain UNREAD BY ANY BOOT" (UNREAD).
- `GATE-parties.md:473`–`476` — "OWED: A TWO-PLAYER GATE" (OWED).
- `GATE-parties.md:310`–`311` and `:488`–`492` — OPEN FOR BEN:
  - damage no guard sees between allies (TNT, lava, fire he lit);
  - a potion's effects on an ally;
  - a status ticking when two players become allies;
  - whether XP is shared;
  - the 15-row sidebar cut for a party of 5 or 6;
    *(2026-12-17, the sidebar's level lines, Ben's five items: below the level cap the rows are unchanged and the cut
    stands; at the cap the level section is one row, so a party of six there is 15 rows and nothing is cut.)*
  - the wording of the full, promoted and removed messages.
- `GATE-parties.md:314` — "a spared ray or shot ends on an ally, unhurt" (unread with two players, INFERRED from the box).
- `GATE-pylons.md:3`–`14` — "NO BOOT OF IT READS A RULE THAT NEEDS TWO. UNREAD", each held by a unit test:
  - an ally sees and uses the owner's pylon;
  - an outsider is refused;
  - the Rift used by a second party member;
  - two travellers and one use left;
  - a leave, kick or disband removes no pylon;
  - the notices.
- `GATE-pylons.md:578`–`580` — "A TWO-PLAYER GATE for parties … AND for shared pylons and the Rift … the notices reaching every ally" (OWED).
- `GATE-pylons.md:349` and `PLAYTEST.md:11` — "With someone in your party, check that you each see the other's pylon in the list" (a playtest line; no reading recorded).
- `GATE-catalogue-2.md:264`–`266` — "OWED: A TWO-PLAYER GATE" (OWED).
- `GATE-catalogue.md:373` — "A second player, a two-player gate: still OWED (GATE-parties)".
- `GATE-login-health.md:375`, `GATE-wither-rot.md:459` — "THE TWO-PLAYER GATE: parties, shared pylons, the Rift" (OWED).
- `GATE-login-mana.md:482` — "… and the two-player gate" (owed list).
- `GATE-paper-26.3.md:58` — "A second player: 26.3's command-spam kick of a non-op (D6), parties, shared pylons, the Rift | one player online" (unread, unit-held).

### 4. Tooltips, packets and visuals seen by another viewer

- `GATE-ammo-tooltip.md:46` — "No leak to another viewer: needs a second player". Read from source only (`ammo-tooltip-reads.md` P2, one channel's buffer). Not read on a server.
- `GATE-void-implosion.md:119`–`121` and `:514`–`515` — "A second viewer, and a viewer who starts tracking mid-fuse … Pinned on the source … not run". Also `:555` (not run).
- `GATE-lapis-staff.md:11`–`13` and `:74`–`75` — L4 and L4c: a second player watches whether the beam grows. "**BLOCKED INDEFINITELY**". The procedure is at `:113`. Also `NEXT.md:893` ("PERMANENT, not deferred"), `NEXT.md:1958` ("UNRUN") and `NEXT.md:1985`.
- `GATE-boltor.md:3` — "ROW 2 NOT RUN". `:255`: "ONE OBSERVER CANNOT TAKE THIS ROW". `:298`: "a second client; one shoots, one stands at the target". `:353`: single-observer "stays open" (NOT RUN).
- `GATE-plume-draw.md:166` — H-4, "a second player's view of you". `:10` records it as "RUN, INCOMPLETE" on Ben's "everything looks normal". INFERRED: the second player's view was not read, because no second account existed after 2026-09-08 (lapis).
- `GATE-plume-release.md:135` — R-K1, "have a second player watch from downrange". `:23` records "NOT RUN". I did not check whether `GATE-plume-vanilla-body.md` superseded it.

### 5. Menus

- `GATE-nexus.md:1248`–`1265` — ROW 14, the stats head wears the VIEWER's skin: "THE SECOND PLAYER … IS THE HALF THAT CAN FAIL". **READING: _(not run)_**.
- `GATE-nexus.md:3849`–`3866` — ROW 96, "TWO PLAYERS DO NOT SHARE A VAULT": "VOID — could not be staged, no second account online. NOT a pass". Unit-held.
- `NEXT.md:8368` / `:8386` — enchant menu rows 21 and 22 (the bookshelf count frozen at open; re-count on reopen) "were NOT witnessed". They are "witnessable with a second player (one places shelves while the other holds the menu open)" (not witnessed, discharged by argument).

### 6. Summons

- `GATE-rideable-wolf.md:43` — "A second player cannot mount his wolf (R2, `refused:owner`) | it needs a second player" (UNREAD here, unit-held).
- `GATE-summon-enchants.md:48` — "S4: another PLAYER's hit stays his | a second player" (UNREAD here, unit-held).
- `GATE-summon-enchants.md:52` — "S4: seated on SOMEONE ELSE'S bonded summon stays his | a second player" (UNREAD here, unit-held).
- `GATE-blaze-lantern.md:352` — "A second player's mobs … with a Blaze out" (OWED, unit-held).
- `GATE-parties.md:4` — "a summon defending a member" (OWED; see Parties).

### 7. Fights

- `GATE-fight-revive.md:20`–`22` — "**UNREAD ON A SERVER UNTIL A SECOND PLAYER EXISTS:** reviving a REAL player". `:283`–`285`: "A REAL REVIVE … UNREAD", and "The revived player's mode, place and 50% health on a server, for the same reason" (UNREAD).
- `GATE-fight-down.md:209` — "A second player. ALL DOWN with two or three is read only in `DownRosterTest`; on a server, every row is solo" (not read).
- `GATE-fight-end.md:235` — "A second player in the same End world: one player" (not read).
- `GATE-fight-arena.md:512` — "Two fights at once: possible in the code, not staged (one player)". Also `GATE-fight-dragon.md:292` (not staged). INFERRED as two-player: one player cannot be in two fights.
- `GATE-dragon-blast.md:349` — "a CREATIVE player inside a blast another player triggered … no row can stage it" (unit-only).
- `GATE-dragon-blast-2.md:356` — the same, "unchanged" (unit-only).
- `plans/PLAN-dragon-fight.md:1533`–`1536` — "Recommendation: option 1, a second real account, for the first multiplayer boot … Open for Ben: whether a second account exists, or can" (OPEN).

### 8. Other (PvP and friendly fire, the instrument, the server)

**PvP and friendly fire:**

- `GATE-scorch-slice-1.md:12` and `:112`–`119` — S5 (defence bypass on a player), S7 (scorch a player) and S12 (an ally inside `solar_grenade`'s field: the friendly-fire figure): "BLOCKED INDEFINITELY — no second account". `:262`: "The question stays open and unobserved". Also `NEXT.md:893`, `:9215` and `:9347`.
- `NEXT.md:1181` — "bursts AND lingering fields damage other players, in shipped content, today -- `solar_grenade` … **With one account it has never been observed**". `NEXT.md:890`: "The two-AoE-fan-out player-rule split … UNDESIGNED, recorded, not actioned". INFERRED still live: `core/.../mob/MobHostility.java` `PvpPath` has BURST, AREA, CONE, SWING, RAY, PROJECTILE, IMPLOSION and STATUS_TICK with `landsToday=true`, marked "TODAY'S BEHAVIOUR, UNRULED, OPEN FOR BEN (PvP)" (READ).
- `GATE-ignite.md:491` — "A player-damaging cascade. There is no second account … the row still could not be run" (unrunnable).
- `GATE-living-lantern.md:389` — "The cone against another player: there is one player. Source only (ruling 4)" (source only).
- `GATE-solar-flare.md:236` — "F2: a passive animal or another player in a flight path stops a fireball" (OPEN FOR BEN).

**The instrument:**

- `GATE-selftest.md:78` / `:312` — the selftest refuses a second player online: "the wiring is `SelfTestService.start`, and it has no live witness". This is the systemic reason every row above is unit-only.

**The server:**

- `GATE-paper-26.3.md:646`–`651`, `GATE-paper-26.3-notes.md:233`–`238`, `GATE-paper-26.3.md:1093` — 26.3's command-spam throttler "applies to a NON-OP second player". The two-player gate "must make the second player op, or pace his commands, or read the throttler's counting path first". Whether selftest commands count is "INFERRED, not READ" (OPEN note).

### Excluded after reading the context

These hits mention a second player but are not unrun two-player behaviour:

- `GATE-anvil.md:442` and `GATE-crafting.md:688`: a second player is only one option for spending XP or materials, and the anvil row is PASS.
- `GATE-volley.md:284`: a second account is optional; `/kill` also works.
- `GATE-gearscore.md:743`: R12(ii), two players, reads PASS.
- `GATE-blast-fungus.md:44`/`48`: "another player" is EXECUTED in a unit test as spared.
- `GATE-knell-beam.md:100`: a READ fact that another player is a body for a ray.
- `GATE-plume-draw.md:163`: H-1b's "two people" share one client.
- `GATE-homing-aim.md:378`, `GATE-drag-additive.md:134`, `GATE-nexus.md:594`, `NEXT.md:3306`: not two-player rows.
- Every `/party` command-table, R0 and `party=none` line in GATE-parties, catalogue, pylons, paper-26.3 and the -R gates: these are one-player readings of the command surface.

### Patterns run, and hit counts

Case-insensitive `grep -c`, as gates (sum over 206 files) / NEXT.md / PLAYTEST.md / plans (87 files):

| pattern | gates | NEXT | PLAYTEST | plans |
|---|---|---|---|---|
| second player | 53 | 5 | 0 | 14 |
| two players | 12 | 1 | 0 | 3 |
| 2 players | 1 | 0 | 0 | 1 |
| another player | 17 | 1 | 0 | 15 |
| other player | 21 | 2 | 0 | 22 |
| two-player | 18 | 0 | 0 | 0 |
| second client | 12 | 0 | 0 | 7 |
| another viewer | 1 | 0 | 0 | 0 |
| other viewer | 1 | 0 | 0 | 0 |
| two clients | 3 | 1 | 0 | 0 |
| party (substring) | 101 | 4 | 1 | 15 |
| multiplayer | 3 | 0 | 0 | 3 |
| one player | 89 | 5 | 0 | 24 |
| a second | 350 | 74 | 0 | 209 |
| both players | 0 | 0 | 0 | 0 |
| ally (substring) | 287 | 204 | 0 | 297 |
| 2P | 7 | 0 | 0 | 1 |
| second account | 22 | 4 | 0 | 2 |
| alt account | 1 | 0 | 0 | 0 |

The `ally` and `a second` counts are substring noise ("really", "a second row"), so I re-ran both narrowed:

- `\bally\b|\ballies\b`: 47 lines across all four sources.
- `a second (player|client|account|viewer)`: 83.

Extra patterns: `second viewer|other client|co-op|coop|two attackers|each viewer|every viewer|another client|other players'`, and `multi-attacker` in NEXT.md (8 hits). A word-bounded combined grep over all four sources gave 378 lines, and I read every non-plans line of it.

### What I did not read

- The 74 generic `a second` hits in NEXT.md and the 209 in plans. The 204 raw `ally` substring hits in NEXT.md, beyond the word-bounded 47.
- `one player` hits after the first 60 of the filtered list.
- `plans/` was read only for lines that pair a two-player pattern with a status word (unread, owed, open, needs, blocked and similar).
- Each row's later re-runs in `-R` or notes gates, one by one. Resolution was checked only by the global search for a two-player run described at the top.
- Whether the plume and boltor rows were superseded by later gates.

### The three findings that most affect a playtest with friends

1. **PvP is live, unruled and never observed.** A player's swing, ray, projectile, cone, burst, area, implosion and status ticks land on other players today (`MobHostility.PvpPath`). `solar_grenade`'s field re-scorches allies (`NEXT.md:1181`, `GATE-scorch-slice-1.md` S12). The party immunity that should protect members is unit-held only (`GATE-parties.md:3`). TNT, lava, fire and potions between allies are OPEN FOR BEN (`GATE-parties.md:489`–`491`). Friends who do not form a party will hurt each other with area spells. Friends who do form one are trusting an immunity no boot has read.
2. **Co-op melee drops hits.** The ~10-tick damage window is per victim, so a second player hitting the same mob inside it deals nothing, and still pushes it (`NEXT.md:6908`, `:6915`). It is deliberate and has never been seen with two players. It will look like "my hits don't register" when friends gang up on one mob.
3. **Everything social in a fight or a party has run on unit tests only.** This covers:
   - the fight revive and its 50% health, and ALL DOWN with 2 or 3 (`GATE-fight-revive.md:20`, `GATE-fight-down.md:209`);
   - invite, join, kick, the cap of 6, heals to allies and withheld from outsiders;
   - shared pylons and the Rift (`GATE-pylons.md:578`).

   On 26.3, a non-op friend who types commands fast (`/party …`) can be kicked by vanilla's spam throttler (`GATE-paper-26.3.md:646`–`651`).

---

## P4. PVP TODAY

The table is `C/mob/MobHostility.java`. PLAYER→PLAYER is `!victimAllied && path.landsOnAPlayer()` (**READ** `harms` L171). "Allied" covers the same player or the same party (**READ** javadoc L149-153).

| PvpPath | Lands on another (non-allied) player today | Line (READ) |
|---|---|---|
| SWING (an ability's `CastSpec.Melee`) | yes | L61 |
| RAY | yes | L63 |
| PROJECTILE | yes | L65 |
| CONE | yes | L67 |
| BURST | yes | L69 |
| AREA | yes | L71 |
| DASH_LINE | no | L73 |
| TRAVEL_END_BURST | no | L75 |
| SHOCKWAVE | no | L77 |
| CRYSTAL_SHOT | no | L79 |
| IGNITE_SPLASH | no | L81 |
| HOMING_PICK | no | L83 |
| FUSED_BURST | no | L85 |
| PULSE | no | L91 |
| CONSUMED_BURST | no | L96 |
| DEVOUR | no | L101 |
| IMPLOSION | yes (subject to the content's `affects:` setting) | L106 |
| STATUS_TICK | yes | L108 |
| ARMOR_STRIKE | no | L114 |

- **What a party changes:** an allied victim is refused on every path (**READ** L171). Separately, a vanilla hit whose causing entity is an allied player is cancelled at LOWEST (**READ** `P/listener/RpgListeners.java` `onAlliedVanillaHit` L2141-2153, `P/party/AllyGuard.java` `refuses` L34-37). Damage that names no causing player is not seen by any guard: TNT he lit, lava, fire, potion effects (**READ** AllyGuard javadoc L25-27).
- **A player's own vanilla swing on another player is not priced by the plugin.**
  - `onPlayerMeleeAttack` returns on a player victim (**READ** L3499).
  - `onMobMeleeAttack` returns on a player attacker (**READ** L3567).
  - `VanillaDamagePolicy` PASSes `ENTITY_ATTACK` (**READ** `P/health/VanillaDamagePolicy.java` L146).
  - A sweep onto a player is cancelled (**READ** `onPlayerSweepAttack` L3394-3399).
  - What a passed vanilla swing then does to a player's custom HP or puppet vanilla health was not traced. **UNVERIFIED**.
- **Vanilla's `pvp` gamerule defaults to true** (**READ** server jar `net.minecraft.world.level.gamerules.GameRules` `<clinit>` offsets 553-563, `iconst_1` at 559). `run/server.properties` has no `pvp` line (**READ**, grep). The plugin never reads `GameRules.PVP` (**INFERRED**, grep). Whether ability damage to a player passes through any event that the gamerule gates: **UNVERIFIED**.
- **Summons:** PLAYER→SUMMON is no (**READ** L174) and SUMMON→PLAYER is no (**READ** L181, `summonHarms` L202-204). One player's summon cannot hurt another player, and a player cannot hurt another player's summon. This holds whatever the party (Ben's "3. A", javadoc L152).
- **Area abilities:** CONE, BURST, AREA and IMPLOSION land on non-allied players. Every other radius path spares players (table above). **READ**.

### P4: the 3 findings that matter most
1. **PvP is on for abilities today.** Rays, projectiles, cones, bursts, areas, implosions, ability melee and status ticks land on any player outside your party. **READ** (MobHostility L61-108, L171).
2. **A party is the only off switch.** It refuses every path, and vanilla hits caused by an ally. Lava, TNT, fire and potion effects from an ally still land. **READ** (L171, AllyGuard L25-37).
3. **A plain sword swing at a player is handled by vanilla, not by the plugin.** Its effect on the custom-HP player is untraced, and vanilla's `pvp` gamerule is true by default. **READ** (L3499, L3567, VanillaDamagePolicy L146, jar offset 559) + **UNVERIFIED** (the effect).

### P4: not read
- `CastExecutor`, `EffectApplier` and `BehaviourHits` call sites, beyond one `harms` call (`CastExecutor.java` L1646).
- `CombatSides`, and `Allegiance.of`: how summons count as their owner.
- `TomePulses`/`RadiantPulse`: a heal, not damage.
- How the content's `affects:` setting filters IMPLOSION.
- `ShotDamage` and `VanillaShots`: a vanilla bow fired at a player.

## P5. DEATH TODAY

**READ**: `P/listener/RpgListeners.java` `onPlayerDeath` L3176-3199 and `onPlayerRespawn` L3242-3282. The javadoc at L3171-3174 says the plugin's `setHealth(0)` is the only killing path, and that keep-inventory is global.

| Thing | At death / at respawn | Mark |
|---|---|---|
| Inventory | kept: `setKeepInventory(true)`, drops cleared. Open menus are closed first | **READ** L3189-3191 |
| Vanilla XP | kept: `setKeepLevel(true)`, `setDroppedExp(0)` | **READ** L3192-3193 |
| Gamerule `keep_inventory` | defaults to false in vanilla (`iconst_0` at offset 269). The plugin overrides it through the event on every world, and sets the gamerule true only in fight worlds and selftest | **READ** jar `GameRules.<clinit>` 263-273. `P/fight/FightWorlds.java` L175. `P/selftest/SelfTestRun.java` L678-685 |
| Respawn point | the plugin sets it only for a player with a pending fight return (he respawns at that return) | **READ** `P/fight/FightFixtures.java` `onPlayerRespawn` L475-484. The only `setRespawnLocation` (grep) |
| Respawn point otherwise | vanilla's: bed, anchor or world spawn | **UNVERIFIED** (vanilla behaviour not read from the jar) |
| Health | full at his max: registered at 100, then the arrival pass fills him to max | **READ** `P/health/PlayerHealthSystem.java` `onRespawn` L334-342. `HealthArrivals` javadoc L23 |
| Mana | full at respawn. The cached saved mana is cleared | **READ** `P/health/HealthArrivals.java` `begin` L110, `restoreMana` L150-157, javadoc L43 |
| Strength | full at respawn | **READ** RpgListeners L3246. `P/weapon/StrengthStamps.java` L28, `onArrival` L58 |
| Summons | all of his summons are removed at his death | **READ** `onSummonOwnerDeath` L1430-1433 |
| Orbs, fused chunks, pulses | removed at death | **READ** `onOrbOwnerDeath` L1406-1410 |
| Cooldowns (ability `CooldownTracker`) | not cleared at death. `cooldowns.clear` is called only at quit and by the selftest | **INFERRED** (grep: the only `cooldowns.clear(` is RpgListeners L3129, in the quit handler) |
| Quiver | unchanged: "A DEATH CHANGES NOTHING". The reload sweep overlay is re-asserted at respawn | **READ** `P/weapon/PlayerQuivers.java` javadoc L34. RpgListeners L3250-3252 |
| Souls | unchanged. No death path touches `SoulsService` or the souls pool. The pool is cleared only at quit | **INFERRED** (grep: `SoulsService` has only `onQuit` L187. `resources.clear` only at RpgListeners L3144) |
| Other resets | at death: blink, recall window, safe landing, waypoint channel, drum. At respawn: damage window, scorch, wither | **READ** L3181, L3197-3198, L385, L1584-1586, L3263-3268 |
| Inside an arena fight | the death is cancelled and he goes DOWN as a spectator until he is revived or the fight ends. He keeps his inventory | **READ** `FightFixtures.onPlayerDeath` L377-393 |

*2026-12-17, on the Cooldowns row's "`cooldowns.clear` is called only at quit and by the selftest": true until update 3's PR "Ability cooldowns survive a relog"; since it, only the selftest calls it, and a quit keeps his live cooldowns (`CooldownTracker.onQuit`).*

### P5: the 3 findings that matter most
1. **Death costs nothing.** He keeps his inventory and vanilla XP on every world, whatever the gamerule. Health, mana and Strength come back full. Souls and quiver are unchanged. **READ** (L3189-3193, HealthArrivals L110, StrengthStamps L58, PlayerQuivers L34) + **INFERRED** (souls).
2. **His summons are removed when he dies,** and so are his orbs and pending pulses. **READ** (L1406-1433).
3. **Ability cooldowns survive a death,** and the respawn point is vanilla's unless a fight return is pending. **INFERRED** (cooldowns, grep) + **UNVERIFIED** (vanilla respawn).

### P5: not read
- `ServerPlayer.restoreFrom`, and vanilla respawn-point selection, in the jar.
- `ProfileService`: lifetime/level XP is assumed untouched by death and was not checked.
- `NexusSlots.converge` and `convergeStone` at respawn: only the call sites were read.
- `BlinkTomes.onDeath`, `WaypointService.onDeath` bodies.
- `FightFixtures` revive and return paths beyond L377-484.
- Whether the handlers' relative order lets `onSummonOwnerDeath`, which has no `ignoreCancelled`, also run on a cancelled (DOWN) death. **UNVERIFIED**.

---

## P6. SAVING

**How the search was done (READ):** grep over `storage/`, `core/src/main`, `paper/src/main` for `Files.write|move|writeString`,
`ATOMIC_MOVE`, `.save(`, `FileWriter`, `FileOutputStream`, `saveConfig|saveResource|YamlConfiguration|Files.copy|PrintWriter`,
and `getPersistentDataContainer().set/remove`. The only file writes found:
- the five `File*Repository.save` methods;
- `FightWorlds` marker and world-config files (P/fight/FightWorlds.java:141,142,184). These are fight-world scaffolding, not player state.

YamlConfiguration is only ever *loaded* (content loaders), never saved. No player-entity PDC is written anywhere: the one
`target.getPersistentDataContainer()` hit (P/command/RpgCommand.java:1068) was not opened, so I did not check whether it writes.

**The common write path (READ):**
- Each repository writes `<root>/<uuid>.json.tmp` with `Files.writeString`, then calls
  `Files.move(tmp, f, REPLACE_EXISTING, ATOMIC_MOVE)`. Sites: S/FilePlayerRepository.save:60-67,
  S/FileVaultRepository.save:120-127, S/FileAccessoryRepository.save:85-92, S/FileBuildRepository.save:84-90,
  S/FileDiscoveryRepository.save:80-86.
- All five run on ONE executor, `storageIo`: `Executors.newSingleThreadExecutor`, a non-daemon thread named "rpg-storage-io"
  (P/RpgPlugin.java onEnable:720-724).
- Each root is `new File(getDataFolder(), "<dir>")`: `players` :838, `vaults` :926, `accessories` :731, `builds` :738,
  `discoveries` :934.
- **UNVERIFIED:** whether `ATOMIC_MOVE` with `REPLACE_EXISTING` is truly atomic on this Windows/NTFS host. It is a JDK and OS
  question, and I did not test it.
- **INFERRED** from the write order (tmp first, then the move): a crash during a write leaves the old `<uuid>.json` intact and
  may leave a stray `.tmp` behind.

**What "clean stop" does (READ, P/RpgPlugin.java onDisable:1490-1605):**
1. A menu holding an item gives it back.
2. `souls.saveAll()` and `quivers().saveAll()` put their values into the profile cache.
3. Three flushes run, each blocking up to `SHUTDOWN_TIMEOUT_SECONDS = 15` (:126): `profiles.saveAllAndClear()`,
   `vaults.saveAllAndClear()`, `discoveries.saveAllAndClear()`.
4. `storageIo.shutdown()` then `awaitTermination(15 s)`. If the drain times out, it logs "some profiles may be unsaved" and
   calls `shutdownNow()`.

**No timer saves anything:** there is no periodic or autosave of any plugin store. **INFERRED** from the fact that every
`repository.save` caller listed by the grep is either a setter, a quit or a stop.

| Saved thing | Where | When written | Atomic? | What a CRASH loses |
|---|---|---|---|---|
| **Profile: class/element cell, Nexus slot, star on/off, stone on/off and slot, max-summons override, fight return, vault-migrated flag** | `plugins/<data>/players/<uuid>.json` | **Write-through on each change**: `setNexusSlot`:211-221, `setVaultMigrated`:378-388, `setStarEnabled`:397-407, and every other field through `update()`:484-500 (`setCell`, stone toggle and slot, `setMaxSummonsBase`, set/clear fight return; P/profile/ProfileService.java). **Also at quit** (`onQuit`:71-82) and **at clean stop** (`saveAllAndClear`:620-636). **READ** | tmp + ATOMIC_MOVE **READ** | Only a write still queued on `storageIo` at the crash. **INFERRED** |
| **Profile: lifetime XP (and so level)** | same file | XP gains change the **cache only**. Disk is written only **on a level change** (`addLifetimeXp`:270-295), or by any other profile write, quit or stop. **READ** | same | **All XP since the last profile write.** The method's own javadoc says the bound is "one rung of the curve" in levels, not in time (ProfileService:228-268). **READ** |
| **Profile: souls** | same file (`soulsOrNull`, S/PlayerProfile.java:107) | Live souls are in a memory pool. The profile cache gets them only at quit (`SoulsService.onQuit`:187), at stop (`saveAll`:192) and from the dev `set` (`store`:198). Disk is written by the next profile save. **READ** | same | **Every soul change since the last profile write, which is normally the last join or quit.** Kills do not write. **READ**/**INFERRED** |
| **Profile: player quiver (arrows)** | same file (`quiver`, from the ProfileService:209-211 ctor) | Cache only, at quit (`PlayerQuivers.onQuit`:154) and stop (`saveAll`:161) (P/weapon/PlayerQuivers.java). Disk is written by the profile save that follows. **READ** | same | **Every quiver change since the last profile write.** **INFERRED** |
| **Profile: health and mana at quit** | same file (`healthOrNull`, `manaOrNull`) | No write on change. The live value is captured by `bindLiveFields` at **each** profile save point: quit, stop and every write-through setter (ProfileService:574-586). The respawn clears it in the cache (`setSavedHealth`/`setSavedMana`:547-572). **READ** | same | On rejoin the file holds health and mana **as of the last profile write**, not as of the crash. **INFERRED** |
| **Vault pages** | `vaults/<uuid>.json`. Items are stored as text via `VaultCodec.encode` (P/menu/NexusVaultMenu.java:571) | **Write-through on each mutation**: `VaultService.writePage`:226-262, called from the vault menu (NexusVaultMenu:580) and the dev command. **NOT saved at quit, on purpose** (`onQuit`:134 javadoc). Re-issued and awaited at clean stop (`saveAllAndClear`:377). **READ** | tmp + ATOMIC_MOVE **READ** | The vault file itself loses only a queued write. **But see finding P6-1: it can disagree with the player's inventory.** **INFERRED** |
| **Accessories (4 slots)** | `accessories/<uuid>.json` | Write-through on each equip or unequip (`AccessoryService.write`:~99-110, `replace`:~125-135). Nothing at quit (javadoc at `onQuit`:72). Not flushed at stop. The comment at RpgPlugin:726-729 says the stop drain covers it. **READ** | tmp + ATOMIC_MOVE | A queued write. The same inventory-desync exposure as the vault. **INFERRED** |
| **Builds (per-cell loadouts)** | `builds/<uuid>.json` | Write-through on each save (`BuildService.save`:~86-95, `restore`:~110-118; callers BuildPickerMenu:241/303/357). Not flushed at stop (RpgPlugin:735-737 comment). **READ** | tmp + ATOMIC_MOVE | A queued write. **INFERRED** |
| **Catalogue discoveries** | `discoveries/<uuid>.json` | Write-through on each new discovery (`DiscoveryService.add`/`save`:~83-115). Flushed at stop (RpgPlugin:1582-1591). **READ** | tmp + ATOMIC_MOVE | A queued write. **INFERRED** |
| **Pylons, Rifts, channels** | **Memory only.** "Waypoints are in memory" (P/waypoint/WaypointService.java:356). "no waypoint outlives a restart" (:390). Markers are `setPersistent(false)` (P/waypoint/WaypointMarkers.java:112,122). **READ** | never written | — | **All of them, on any restart, crash or clean.** **READ** |
| **Parties** | Memory: "the one book, in memory" (RpgPlugin:1069). **READ** | never | — | All parties, on any restart. **READ** |
| **Action-bar holds, cooldowns, statuses, behaviour streaks** | Memory (StatsBarSystem:114: "none is ever persisted"; the quit clears in RpgListeners.onQuit:3090ff). **READ** | never | — | All, on any restart (by design). **READ** |
| **Item state: weapon/armor/tool/shield/accessory ids, gear score, enchants, rolled modifiers, weapon magazine and reload stamps** | **Item PDC**, inside the vanilla player and container data (WeaponItems:104, GearScoreItems:111, EnchantItems:63, QuiverItems:114-191, Quivers:476-484, and others listed by the grep) | Whenever the server saves that inventory or chunk. **UNVERIFIED**: vanilla or Paper behaviour, not javap'd | UNVERIFIED (vanilla) | Whatever happened since the server's last autosave of that player or chunk. **UNVERIFIED** |
| **Custom-mob state (mob id, stage, gear score, shield, split/fed flags, mount links)** | **Entity PDC**, saved with the chunk (MobSpawner:25-63, MobBodyApplier:49, MobGrower:74, MobSplitter:71, MobPouncer:156,249-250, MobNameplateManager:227,253). Overworld spawned mobs were not seen to call `setPersistent(false)`, so they presumably persist. **INFERRED** from the grep's absence | UNVERIFIED (vanilla) | UNVERIFIED (vanilla) | Back to the last chunk save. **UNVERIFIED** |
| **Never saved (transient bodies)** | `setPersistent(false)`: fight mobs and crystals (FightInstance:302,725,1333; BukkitFightPort:175), summons (SummonService:205), Phalanx shots (MobShooter:404,420), orbs, fused bodies, markers, fireballs (PaperCombatWorld:531,823,1204,1307,1420). **READ** | — | — | All of them, on any restart. Summons and fights do not survive. **READ** |

**Order at quit (READ, P/listener/RpgListeners.java onQuit:3090ff):**
selftest restore, star restore, fight quit, `closeInventory()` (gives menu items back), souls into cache, quiver into cache,
`profiles.onQuit` (the save), `resources.clear`, vault forget, accessory forget.

The comment says "Writes during PlayerQuitEvent persist — the save runs after this event". **UNVERIFIED**: not javap'd.

The comment that `MinecraftServer#stopServer` disables plugins before saving players (RpgPlugin:1491-1493) is likewise
**UNVERIFIED** by me.

### Findings that most affect a friends playtest
1. **P6-1 (INFERRED): a crash can duplicate or lose items moved between the inventory and the vault or accessories.**
   - The vault and accessory JSON are written through **at each click**. The player's inventory, and every item's PDC, reach
     disk only when the server saves player data (**UNVERIFIED** timing).
   - Item deposited, then crash before the inventory save: the item is in **both** places on restart (a dupe).
   - Item withdrawn, then crash: it is in **neither** (a loss).
2. **P6-2 (READ): progress that only changes the cache is lost on a crash.** This covers XP since the last level-up or other
   profile write, souls, the player quiver, and saved health and mana. No periodic save exists. Only quit, stop, or an unrelated
   write-through setter persists them. A crash during a long session can roll a player back to the last level change or their
   last login.
3. **P6-3 (READ): pylons, Rifts, parties and summons never survive any restart, crash or clean.** Players should expect to
   re-place them after every reboot. Also, a clean stop blocks up to 15 s per flush (3 flushes) plus 15 s for the drain. A drain
   timeout calls `shutdownNow()`, which can drop queued writes (RpgPlugin:1593-1603).

### Not read
- `PlayerRepository.tryAcquireLock`/`releaseLock` bodies (S/FilePlayerRepository:75-82).
- VaultService `saveAllAndClear` body (:377-420).
- The Migrations classes.
- `RpgCommand`:1068 (whether that player-PDC access writes).
- MiningService state (the regrowth book looks memory-only, unverified).
- `FightReturn` semantics.
- `arenas/` usage by FightFixtures beyond the constructor argument.
- Any Paper or vanilla autosave config (`paper-global.yml`, `bukkit.yml` autosave).
- The PacketEvents side.

---

## P7. THE DEV AND ADMIN SURFACE

### Permission nodes (paper-plugin.yml `permissions:`) — READ, `paper/src/main/resources/paper-plugin.yml`

| node | default | used by |
|---|---|---|
| rpg.command.cast | true (**op** since 2026-12-24) | `/rpg cast` |
| rpg.command.stats | true | `/rpg stats` |
| rpg.command.admin | op | `/rpg abilities` |
| rpg.command.give | op | `/rpg give` |
| rpg.command.dev | op | every other `/rpg` dev branch, `/rpg selftest`, `/rpg fight`, `/rpg waypoint`, `/rpg strike`, `/rpg loot` |
| rpg.command.party | true | `/party` |
| rpg.command.menu | true | `/menu` |
| rpg.command.{level,build,gear,vault,anvil,craft,recipes,enchanting,grindstone,settings,catalogue,rifts} | true (each) | the 12 screen commands |
| rpg.command.pylon | true | `/pylon` |

- **READ**: `P/command/Permissions.java` declares CAST, STATS, ADMIN, GIVE, DEV, MENU, PARTY, PYLON (lines 12–42); screen nodes are built as `"rpg.command." + command` in `P/menu/NexusScreens.java` `Screen#permission()` line 88, for the 12 enum values `LEVEL..RIFTS` (lines 52–68).
- **READ (by enumeration)**: every node used in code is declared in paper-plugin.yml. **No undeclared node found.** Grep of `"rpg\.` string literals in `P/` outside Permissions.java found only `NexusScreens` line 88 and `SelfTestGuard.DEV_PROPERTY` (a JVM property, not a node).
- **READ**: the second gate, `devServer = Boolean.getBoolean("rpg.dev")`, `P/RpgPlugin.java` `onEnable` line 313; set only by `scripts/dev-server.sh` line 158 (`-Drpg.dev=true`). `MiningDevCommand.permitted(hasDev, devServer)` = `hasDev && devServer` (`P/mining/MiningDevCommand.java` line 37–39). In the table, "DEV+marker" = that conjunction in Brigadier `requires` (the node is **absent** off a dev server); "DEV, reply-gated" = node visible to ops but each leaf refuses off a dev server.

### Commands — registration READ, `P/RpgPlugin.java` `onEnable` lambda on `LifecycleEvents.COMMANDS`, lines 1205–1250

Root commands: `/rpg` (1226), `/party` (1228), `/pylon` (1231), `/menu` (1236), 12 screen roots (1243–1249). No others registered there. **READ.**

#### /rpg — `P/command/RpgCommand.java` `build(...)` lines 168–760, plus children added in RpgPlugin 1207–1225

| subcommand (args) | gate | off a dev server | line | what it touches |
|---|---|---|---|---|
| abilities | ADMIN (op) | present | 170–173 | read content |
| cast `<ability>` | CAST (true) | present | 184–210 | caster; **a DEV holder casts ANY ability, no cost, no cooldown** (`cast()` line 2535 comment "RULING 10") |
| mana refill / set `<n>` | DEV | present | 215–225 | caller's mana |
| strength set `<n>` | DEV | present | 227–233 | caller |
| souls set `<n>` | DEV+marker | absent | 235–242 | caller |
| catalogue list/clear/add `<id>` | DEV+marker | absent | 244–252 | caller's catalogue |
| give `<id>` | GIVE (op) | present | 254–282 | mints any weapon/shield/armor/tool/accessory into caller's inventory |
| refresh | DEV | present | 284–303 | rewrites caller's items |
| repair | DEV | present | 304–306 | caller's held item |
| durability damage/repair/set `<n>` | DEV | present | 307–333 | caller's held item |
| enchant show/pool/rollstats/clear/candidate/level/active/deactivate | DEV | present | 334–380 | caller's held item |
| apply `<status> [duration] [stacks]` | DEV | present | 381–399 | aimed mob |
| damage / heal `<n>` | DEV | present | 400–409 | caller (INFERRED from name; body not read) |
| healthboost `<n>` | DEV | present | 410–419 | caller (INFERRED) |
| spawn `<mob> [stage <n>] [gs]` | DEV | present | 420–453 | **spawns a custom mob in the world** |
| mobinfo / mobtrace | DEV | present | 454–473 | read / log |
| attackspeed / critchance / critdamage / healthregen / manaregen / quiversize / reloadtime `<bonus>` | DEV | present | 474–520, 645–710 | mints a `*_TEMP` stat item / caller (INFERRED from comments at 638–644) |
| stats | STATS (true) | present | 521–523 | read |
| playerxp add/set `<player> <amount> xp\|levels\|level` | DEV | present | 538–547, 2726–2740 | **writes ANOTHER player's saved profile XP** (`ArgumentTypes.player()` selector, line 2727; comment 535: "writes the profile directly") |
| gearscore show/clear/set `<score>` | DEV | present | 564–580 | held item (INFERRED from comment 549) |
| vault dump/store/take `<page> <slot>` | DEV | present | 593–607 | caller's vault (INFERRED: no player arg) |
| mining place/remove/regrow/trace/roll/pack | DEV+marker | absent | 612–644 | ore patches (in memory); `pack` offers the 127.0.0.1 pack |
| rounds `<n>` | DEV+marker | absent | 673–690 | caller |
| firerate | DEV | present | 711–717 | caller (UNVERIFIED what it does) |
| classdamage `<class> <amount>` | DEV | present | 718–734 | caller |
| maxsummons reset / `<base>` | DEV | present | 735–745 | caller |
| mobdamage / mobheal `<n>` | DEV | present | 746–754 | aimed mob |
| selftest [stop \| pad build\|remove \| `<gate> [row]`] | DEV; run+pad also refuse without marker | node present, run refuses | `P/selftest/SelfTestCommand.java` 25–40 | see below |
| loot roll `<table> [count]` / odds `<table>` | DEV+marker | absent | `P/command/LootDevCommand.java` 50–58 | "gives nothing" (RpgPlugin 1208 comment) |
| fight rift[/nodragon/remove], start, probe, enter[/nodragon], dragon probe/kill/hit/strike/phase/touch/to-breath/move, arena-probe, leave, worlds, play, land, export, copy | DEV, reply-gated | present, refuses | `P/fight/FightCommand.java` 50–115, refusal 126–133 | creates/deletes fight worlds; `export` writes `arenas/` (INFERRED) |
| waypoint list/probe/uses\|ticks pylon\|rift `<n>` | DEV, reply-gated | present, refuses | `P/waypoint/WaypointDevCommand.java` 35–60, 119 | waypoint book |
| strike ready `<ticks>` | DEV, reply-gated | present, refuses | `P/health/ArmorStrikeDevCommand.java` 30–35 | caller |

#### Other roots

| command | gate | line | effect |
|---|---|---|---|
| /party, create, invite `<player>`, join `<leader>`, leave, disband, kick `<player>` | PARTY (true) | `P/party/PartyCommand.java` 60–77 | party book; **in memory only, "a restart forgets every party"** (READ `core/.../party/PartyBook.java` javadoc line 21–22) |
| /pylon [place\|remove] | PYLON (true) | `P/waypoint/PylonCommand.java` 25–30 | `WaypointService#place` (line 143–158): refused in fight worlds; **sets caller's mana to 0**; places a waypoint in memory; spawns a non-persistent ItemDisplay+TextDisplay marker, "No block is placed" (`WaypointMarkers` javadoc 30–47) |
| /menu | MENU (true) | `P/command/MenuCommand.java` 78–79 | opens hub |
| /level /build /gear /vault /anvil /craft /recipes /enchanting /grindstone /settings /catalogue /rifts | each own node, true | `P/command/ScreenCommands.java` 50 | opens screen; station level gates still apply (`NexusScreens` 55–60) |

### Dev-only config keys — READ, `paper/src/main/resources/config.yml`
- `mining.dev-pack-on-join` (default `false`) — comment: "DEV ONLY: the pack is served from 127.0.0.1". Read at `RpgPlugin` line 964.
- `immobilize.anchor-drift-blocks` (default `0.0`) — not dev-only; "escape hatch". Read at `RpgPlugin` line 683.
- No other `getConfig()` reads in `RpgPlugin` (READ by grep). The JVM flag `-Drpg.dev=true` is the real dev switch, not a config key.

### /rpg selftest — what it does
- **Gate (READ)**: node `rpg.command.dev` (`SelfTestCommand` line 26). Run refuses unless (`SelfTestGuard#refusal`, lines 34–49, called from `SelfTestService#start` line 190): dev marker set; player in `Bukkit.getWorlds().getFirst()`; **exactly 1 player online**; SURVIVAL. `pad build|remove` refuse without the marker (`SelfTestService#pad` line 299) and use the first world (300). `stop` has no marker check (`SelfTestService#stop` line 257) — it only ends an active run.
- **To the player (READ, `SelfTestSnapshot` javadoc)**: snapshots then restores "XP, gamemode, inventory, position, level, gamerules, time — plus the cell, mana, the trace and any blocks a scenario saved"; the XP restore "WRITES TO DISK". Teleports him to the pad (`SelfTestRun` 287) and back (124). Runs scenario lines as `Player#performCommand` (`SelfTestDrivers` line 905) — with his own permissions.
- **To the world (READ)**: per row sets `keep_inventory` and `immediate_respawn` true, then restores (`SelfTestRun` 678–698); removes every mob tagged by the run **and every XP orb near the player** (`SelfTestSnapshot` javadoc); builds a stone floor + barrier rim pad 50×29 at **world spawn x+200, spawn z, floor Y 200** (`SelfTestPadShape` lines 18–27) in the first world. Whether the pad is removed at run end: UNVERIFIED (the class javadoc calls it "one-time"; `pad remove` exists).
- 95 scenario files ship in `paper/src/main/resources/selftest/` (READ, `ls | wc -l`).

### What a NON-OP can trigger that edits the world or another player's saved state
- **Nothing found that writes blocks.** Block writers outside selftest are only `fight/ArenaTemplates` and `fight/FightWorlds` (READ, grep of `.setType(` / `setBlockData` / `breakNaturally` / `createExplosion`), both behind `/rpg fight` (op + marker).
- **Another player's state, non-persistent**: `/party kick` removes a member (memory only, READ above). `/pylon place` spawns non-persistent display entities (READ).
- **Entering a fight world**: `/rifts` screen travels through a Rift (`WaypointService` javadoc lines 43–46), but a Rift is opened only by `/rpg fight rift` (op + marker). INFERRED: non-ops can travel only into a rift an op opened on a dev server.
- Abilities cast by players: no block writes found (grep above). `content/world_damage.yml` holds only a void rule (READ).

### Top 3 findings (P7)
1. **READ**: most op-only dev tools are NOT gated by the dev marker — on a plain server an op still has `/rpg give`, `spawn`, `apply`, `playerxp` (writes any player's saved XP), `vault`, `enchant`, `gearscore`, free-cost `/rpg cast` of any ability, etc. Only souls, catalogue, mining, rounds, loot (absent) and fight/waypoint/strike/selftest (refuse) need `-Drpg.dev=true`. Anyone made op gets all of it.
2. **READ**: every player-facing command (`cast`, `stats`, `/party`, `/pylon`, `/menu`, 12 screens) is `default: true`, and no node is undeclared; a non-op cannot write blocks or another player's saved data via commands found here.
3. **READ**: `/rpg selftest` cannot run on a playtest server unless `-Drpg.dev=true` is set, and then refuses with ≥2 players online; with the flag it writes the runner's profile to disk, flips gamerules and builds a pad at spawn+200/Y200.

### Not read (P7)
Bodies of: `damage`, `heal`, `healthboost`, `firerate`, `classdamage`, `gearscore`, `vault` handlers; `MenuCommand`/`ScreenCommands` beyond the `requires` line; `SelfTestRun` beyond the grepped lines; the 95 scenario YAMLs; whether the pad is removed after a run; `NexusStationGate` levels; any listener that might edit world state on non-command input (e.g. menus, mining clicks).

---

## P8. THE RESOURCE PACK

### What it holds — READ, `paper/src/main/resources/resourcepack/` (31 files) and `P/mining/MiningPack.java` `FILES` lines 53–89

| feature | pack keys | who mints/uses it | without the pack |
|---|---|---|---|
| Mining ore patches (iron small/medium/large/extra_large, spot, crack) | `rpg:mining/*` | `content/ores/iron.yml` lines 61–66; `MiningService` line 565 `setItemModel` | **INFERRED** missing-model cube (same `item_model` mechanism as the waypoint, whose READ-M2 note is a client-jar reading); also INFERRED unreachable off a dev server — patches are created only by `MiningService#place` (`slots.place`, line 295, the sole call site), which is `/rpg mining place` (op + marker) |
| Pylon / Rift marker (frame, animated faces) | `rpg:waypoint/pylon`, `rpg:waypoint/rift` | `WaypointMarkers` lines 64–65, 216 | per `WaypointMarkers` javadoc 48–52 ("READ-M2", client jar 26.1.2): **magenta/black missing-model cube**, stretched 1.2×2.4, name still shown. Not re-read by me. `docs/PLAYTEST.md` line 12 says the same |
| Short Bow, Withered Shortbow pull frames | `rpg:bow/short_bow`, `rpg:bow/withered_shortbow` | `BowModels#modelOf` (draw ≠ 20: `draw_ticks` 12 and 16, READ in their YAMLs line 39/41) via `WeaponItems` line 211 | `docs/PLAYTEST.md` line 27: purple-and-black cube; Bow and Dragon's Plume stay vanilla (what docs say) |
| Slingshot | `rpg:slingshot/slingshot` | `SlingshotItems#modelOf` via `WeaponItems` 213 | `SlingshotItems` javadoc + `docs/PLAYTEST.md` line 35: purple-and-black cube (what docs say) |

- `pack.mcmeta`: description "RPG project pack: mining slice 1 (placeholder art)", `min_format`/`max_format` `[97, 1]` (READ). Whether 97.1 matches the 26.3 client: UNVERIFIED.
- No font, sound or language assets in the pack (READ, file list). `content/elements/fire.yml` line 46 mentions `<font:rpg:icons>` only in a comment (READ).

### How it is built and served today — READ, `MiningPack`
- Built in memory from the jar's `resourcepack/` in `FILES` order, fixed entry times, SHA-1 of the zip (`build` 156–172, `start` 139–142).
- Served by `com.sun.net.httpserver.HttpServer` bound to `InetAddress.getLoopbackAddress()`, **port 0 (ephemeral)**, path `/rpg-pack.zip` (lines 91, 144–152); started lazily on first offer (119); stopped in `onDisable` via `mining.shutdown()` (`RpgPlugin` 1514–1516).
- Offered with `player.sendResourcePacks(ResourcePackRequest...packs(ResourcePackInfo.resourcePackInfo(PACK_ID, URI "http://127.0.0.1:<port>/rpg-pack.zip", sha1)).required(false).replace(false).prompt(...))` (lines 120–128).
- Offer paths: `/rpg mining pack` (op + marker, `RpgCommand` 636–637) and on join if `mining.dev-pack-on-join` (default false; `MiningService#onJoin` 213–214, `RpgListeners#onMiningJoin` ~2583). Status logged by `RpgListeners#onMiningPackStatus` line 2589 (log only).
- **INFERRED**: a friend's client on another machine resolves 127.0.0.1 to itself, so the download fails; config.yml comment says so ("only a client on the server's own machine can download it").
- `run/server.properties` (dev server, READ): `require-resource-pack=false`, `resource-pack=` empty, `resource-pack-sha1=` empty.

### What the pinned API offers — READ by javap on `paper-api-26.3.build.273-stable.jar` and `adventure-api-5.2.0.jar` (paper-api pom pins `adventure-bom` 5.2.0, line 17–18)
- `net.kyori.adventure.audience.Audience` (Player is one): `sendResourcePacks(ResourcePackRequest)`, `sendResourcePacks(ResourcePackRequestLike)`, `sendResourcePacks(ResourcePackInfoLike, ResourcePackInfoLike...)`, `removeResourcePacks(...)` ×5, `clearResourcePacks()`.
- `ResourcePackInfo`: `static resourcePackInfo(UUID, URI, String)`, `static resourcePackInfo()` builder; `id()`, `uri()`, `hash()`.
- `ResourcePackRequest$Builder`: `packs(..)`, `callback(ResourcePackCallback)`, `replace(boolean)`, `required(boolean)`, `prompt(Component)`. Javadoc (sources, `ResourcePackRequest.java` 130–135): "Vanilla clients will disconnect themselves if their player rejects a required pack, but implementations will not necessarily perform any additional serverside validation."
- `org.bukkit.entity.Player`: `setResourcePack` ×13 overloads incl. `(String, byte[], String, boolean)`, `(UUID, String, byte[], Component, boolean)`, `(String, String, boolean, Component)`, `(UUID, String, String, Component, boolean)`; `addResourcePack(UUID, String, byte[], String, boolean)`; `removeResourcePack(UUID)`, `removeResourcePacks()`; `getResourcePackStatus()`, `getResourcePackHash()`, `hasResourcePack()`. Javadoc (Player.java ~2496, 2914): `force` — "the client will be disconnected from the server when it declines"; ~2900: "Players can disable server resources on their client, in which case this method will have no effect on them."
- `org.bukkit.Server`/`Bukkit`: **getters only** — `getServerResourcePack()` → `org.bukkit.packs.ResourcePack` (`getId/getUrl/getHash/getPrompt/isRequired`), `getResourcePack()`, `getResourcePackHash()`, `getResourcePackPrompt()`, `isResourcePackRequired()`. No setter in the API. INFERRED that these mirror `server.properties` `resource-pack*` / `require-resource-pack` keys (javadoc says "configured to be sent to clients by the server", not the file).
- `PlayerResourcePackStatusEvent`: `getID()`, `getStatus()`, `getHash()`; `$Status` = SUCCESSFULLY_LOADED, DECLINED, FAILED_DOWNLOAD, ACCEPTED, DOWNLOADED, INVALID_URL, FAILED_RELOAD, DISCARDED. Adventure `ResourcePackStatus` has the same 8 plus `intermediate()`.
- Configuration phase: `io.papermc.paper.event.connection.configuration.AsyncPlayerConnectionConfigureEvent#getConnection()` → `PlayerConfigurationConnection#getAudience()` (an Audience, so `sendResourcePacks` is callable there), `getProfile()`, `clearChat()`, `completeReconfiguration()`. Whether a pack sent there blocks join until loaded: UNVERIFIED.

### Top 3 findings (P8)
1. **READ**: the pack is served only on 127.0.0.1 at an ephemeral port, offered `required(false)`, and off by default — friends on other machines cannot get it today (INFERRED from loopback bind; config comment agrees).
2. **READ (docs/javadoc, not re-measured)**: without the pack, Pylon/Rift markers, Short Bow, Withered Shortbow and Slingshot render as the magenta/black missing-model cube; non-op players reach all of these (`/pylon`, crafted/looted bows — loot/craft reach UNVERIFIED).
3. **READ**: the API offers a required pack per player (`ResourcePackRequest.required(true)` / `setResourcePack(..., force=true)`) and status events; the server-wide pack is `server.properties`-side (API exposes getters only); `pack.mcmeta` format 97.1 vs a 26.3 client is UNVERIFIED.

### Not read (P8)
The PNG/JSON contents; `MiningService` beyond the grepped lines; `MiningPackTest`, `BowModelsTest`, `SlingshotModelTest`; the client jar (READ-M2 is the repo's own claim); Paper server internals for `server.properties` pack handling; `ResourcePackCallback`; whether any shipped loot table or recipe yields the short bows/slingshot.

---

## P9. A FRESH SERVER FOLDER

### What the plugin needs
| need | value | source |
|---|---|---|
| Java | 25 | `pom.xml` line 28 `maven.compiler.release 25` (READ); dev-server.sh line 60 message (READ) |
| Paper | 26.3 build 273 (built against); descriptor min `api-version: '26.1'` | `pom.xml` 46; dev-server.sh 31; paper-plugin.yml (READ). Load on other builds: UNVERIFIED |
| PacketEvents plugin | 2.14.0, separate jar in `plugins/`, `required: true`, `load: BEFORE`, `join-classpath: true` | paper-plugin.yml `dependencies.server.packetevents`; pom 47; dev-server.sh 32, 72–76 (READ) |
| EULA | `eula.txt` = `eula=true` | dev-server.sh 78–85 (READ) |
| Heap | `-Xms2G -Xmx2G` used in dev | dev-server.sh 158 (READ); minimum need UNVERIFIED |

### What it creates itself (READ, `RpgPlugin#onEnable`)
- `plugins/Rpg/content/**.yml` — `saveDefaultContent()` (1312–1337): every `content/*.yml` in the jar via `saveResource(path, false)`, **never overwrites** (javadoc 1308–1310). So a later jar's content changes do not reach an existing folder.
- `plugins/Rpg/config.yml` — `saveDefaultConfig()` line 681; never rewritten (comment 959).
- Store folders passed as paths: `accessories/` (732), `builds/` (739), `players/` (839), `vaults/` (927), `discoveries/` (935), `arenas/` (1012). Whether created eagerly or on first write: UNVERIFIED.
- Fight worlds: `Bukkit.createWorld` under `<level>/dimensions/<NAMESPACE>/fight_*` with a `.rpg-fight-world` marker file (`FightWorlds` 60–63, 80–87, 151–157); only via `/rpg fight` (op + marker). `namespaceDir()` throws if the main world folder is not under `dimensions/` (84–86).
- Waypoint markers swept at enable (`WaypointMarkers` javadoc); pylons, rifts, parties, mining patches are in memory and lost on restart (READ: WaypointMarkers 40–45, PartyBook 21–22, RpgPlugin comment 956–957).

### Places that assume the dev world / dev machine
| assumption | where (READ) |
|---|---|
| `-Drpg.dev=true` on the JVM marks a dev server; set only by dev-server.sh | RpgPlugin 313; dev-server.sh 156–158 |
| Off a dev server, `dev_item: true` accessories are not registered (6 ship: brawlers_gauntlet, fletchers_quiver, keen_charm, mending_charm, sages_scroll, ward_charm) | `AccessoryLoader` 209–215; content grep |
| Off a dev server, `dev_` enchants and `dev_` loot sources do not load | `EnchantLoader` 35; `LootLoader` 116, 130 |
| "Dev world" = `Bukkit.getWorlds().getFirst()` | SelfTestService 191, 300; FightFixtures fallbacks 518, 544, 612, 619; FightWorlds 81 |
| Selftest pad at spawn x+200, spawn z, Y 200, 50×29 | `SelfTestPadShape` 18–27 |
| Pack server on 127.0.0.1 | `MiningPack` 120, 144 |
| Test fixtures in shipped content: `solar_grenade.yml` applies `rooted` marked "rooted_TEMP: a boot-test fixture" (38–45); `void_slash.yml` "soaked_TEMP" (41–46); `*_TEMP` stat items minted by dev commands | content files (READ) |
| `run/` paths appear only in comments and scripts (no Java string literal `"run/"` found) | grep (READ) |
| No hard-coded world name or fixed block coordinate found other than the pad offsets | grep for `getWorld("`, `new Location(` (READ; FightFixtures 346 is arena-relative) |

### scripts/dev-server.sh steps a host does by hand (READ, line numbers)
1. Java 25 on PATH (59–61).
2. Paper build 26.3.build.273 saved as `paper.jar` (63–67).
3. PacketEvents 2.14.0 Paper build in `plugins/` (72–76).
4. `eula.txt` with `eula=true` (78–85).
5. Build: `./mvnw -q clean package -Dbuild.commit=<sha>[-dirty]` (116–119); without the property the jar logs `Build: unknown` (RpgPlugin `buildCommit` javadoc).
6. Jar identity check `./scripts/check-jar.sh --print-jar` (129).
7. Remove old `plugins/rpg-*.jar`, copy the new jar (132–133).
8. Optional `--refresh-content`: `rm -rf plugins/Rpg/content` so content re-copies (146–149) — the only way content updates reach an existing folder.
9. `java -Xms2G -Xmx2G -Drpg.dev=true -jar paper.jar --nogui` from the server dir (155–158). A host dropping `-Drpg.dev=true` changes the behaviour listed above (INFERRED from the gates).
Other scripts (`check-crlf.sh`, `check-absorbed.sh`, `check-tests.sh`, `reread-jar-facts.sh`, `JarFacts.java`, `RecipeClash.java`): repo/dev tooling, not read beyond names; `check-jar.sh` header read (lines 1–17).

### Top 3 findings (P9)
1. **READ**: content is copied once and never overwritten (`saveResource(..., false)`); a host updating the jar keeps old content unless `plugins/Rpg/content` is cleared by hand (dev-server.sh's `--refresh-content` is the only automation).
2. **READ**: the dev flag decides more than tooling — without `-Drpg.dev=true` six `dev_item` accessories, `dev_` enchants and `dev_` loot sources do not load; with it, dev-only content and tools are live for ops.
3. **READ**: parties, pylons, rifts and mining patches are in memory and lost on every restart; player/vault/build/accessory/discovery data persists under `plugins/Rpg/`.

### Not read (P9)
`storage/` module (File impl, async contract) and whether store folders are created eagerly; `FightWorlds` sweep logic beyond 60–160; Paper behaviour with a non-`dimensions/` world layout; `.gitattributes`; `check-jar.sh` body; `docs/PLAYTEST.md` beyond the three pack lines; memory files (not used by instruction).

---

## P10. THE EVERY-TICK WORK

**Mechanism (READ):** repeating work is either `RepeatingTask.start(target, period, …)` (P/scheduler/RepeatingTask.java), which
re-arms itself through `target.scheduleTick` each period, or a self-re-scheduling `onGlobalLater`/`onEntityLater`/`schedule(…, 1, …)` chain.
- `EntityTaskTarget.isActive()` = `entity.isValid() && !entity.isDead()` (P/adapter/EntityTaskTarget.java:38-39). So per-entity
  loops stop on death, quit or removal.
- grep found **no** `ServerTickStartEvent`/`ServerTickEndEvent`, `runTaskTimer`, `runAtFixedRate` or `scheduleAtFixedRate` in
  `paper/src/main`. The direct Paper scheduler calls exist only inside `PaperScheduler`.

| Loop (name) | Period (ticks) | Scales with | Registration site (READ) |
|---|---|---|---|
| health-reconcile | 5 (`RECONCILE_PERIOD_TICKS`, PlayerHealthSystem:52) | **online players** (restarted at join and respawn). Each pass reads gear, accessories, fragments, level, armor set, and drives tome, blink, one-of-us and armor-strike reconciles | P/health/PlayerHealthSystem.java startReconcileLoop:354; from onJoin:309, onRespawn:341 |
| nameplates (per viewer) | 4 (MobNameplateManager:58) | **online players × living entities within 64 blocks** (`getNearbyEntities(64,64,64)` plus `hasLineOfSight` per registered mob) | P/health/MobNameplateManager.java onViewerJoin:397; RpgListeners:1075, 3253 |
| stats-bar | 10 (StatsBarSystem:55) | **online players** (also runs the Nexus heal and mirror beat, RpgPlugin:843ff) | P/hud/StatsBarSystem.java start:125 |
| health-regen | 20 (HealthRegenSystem:65) | **online players** | P/health/HealthRegenSystem.java start:113 |
| sidebar | 20 (SidebarService:74), global, then one `onEntity` per player | **online players** (`Bukkit.getOnlinePlayers()`, SidebarService.tick:133) | RpgPlugin.java onEnable:1059-1067 |
| summon backstop | 20 (SummonBackstop:14), global | **live summons** (`store().all()`, one `onEntity` each, SummonService:246-252) | RpgPlugin.java:1050-1056 |
| party tick | **1**, global | parties in the book (`book.tick()`; body not read) | RpgPlugin.java:1086-1091 |
| waypoint tick | **1**, global | pylons and Rifts (`book.tick()`, body not read) plus **players channelling** (WaypointService.tick:192-213) | RpgPlugin.java:1095-1100 |
| knell-beam | 1, for the mob's life | **live Knell mobs** (beam authored: content/mobs/knell.yml) | P/health/MobBeamer.java onAppear:160 (from EntityAddToWorldEvent, RpgListeners:1137-1144) |
| phalanx-shot | 1, for the mob's life | **live Phalanx mobs** (phalanx.yml `shot:`) | P/health/MobShooter.java onAppear:263 |
| phage-fuse | 1, until the step returns false | **live Phage creepers** (phage.yml `blast:`) | P/health/PhageFuser.java onAppear:171 |
| skreel-pounce | 1 | **Skreel rider/mount pairs** while active (skreel.yml) | P/health/MobPouncer.java start:222 |
| knell-teleport | `t.delayTicks()`, **once** (returns false) | Knell beam hits | P/health/MobTeleporter.java onBeamHit:97 |
| scorch / wither DoT | `Scorch.PERIOD_TICKS` = 20 / `Wither.PERIOD_TICKS` = 40 (core) | **entities currently burning / withering** | P/adapter/DotStatus.java:286 (instances AdapterContext:106,111) |
| immobilize, soaked | 1, for the status's duration | **entities with that status** | P/adapter/ImmobilizeStatus.java:99, SoakedStatus.java:82 |
| tome-pulse | content `intervalTicks` | **players wearing a healing-pulse tome** | P/accessory/TomePulses.java start:177 |
| blink check | 5 (`Blinks.CHECK_PERIOD_TICKS`, core) | **players wearing a blink tome** | P/accessory/BlinkTomes.java startClock:197 |
| fight-fixture | 1, region | **running fights** (ring, copies, revive) | P/fight/FightInstance.java:139 |
| summon-ride | 1 | **summons being ridden** | P/summon/SummonRides.java loop:125 |
| summon-leap | 1, for the flight | **summons mid-leap** | P/summon/SummonLeaps.java:59 |
| anvil / grindstone arming | 10 | **open anvil / grindstone menus** | P/menu/AnvilMenu.java:407, GrindstoneMenu.java:205 |
| projectile flight | 1, per step | **live engine projectiles** (incl. fused) | core ProjectileFlight.java:365, 606-619 (through PaperCombatWorld.schedule) |
| ray / sweep / cone / ring passes | 1, per pass | **casts in progress** | core CastExecutor.java:401,444,596,1553,1616 |
| area effects, ember tracking | `tickInterval` / 1 | **live area effects / embers** | core EffectApplier.java:278,362,462 |
| orb flight, orb beat | per step / `beatTicks` | **live orbs** | core CastExecutor.java:1084-1147 |
| safe-landing | 1, until landed | **entities mid-leap** | P/adapter/SafeLandings.java arm:67, step:85 |
| plume draw | 1, while drawing | **players drawing a charge weapon** | P/weapon/PlumeDraw.java:282,339,358 |
| mining regrowth | delay to regrowAt (one-shot, re-arms if early) | **regrowing ore slots per player** | P/mining/MiningService.java scheduleRegrowth:509 |

### Findings that most affect a friends playtest
1. **P10-1 (READ): four per-player loops run for every online player all session.**
   - health-reconcile (5 ticks), nameplates (4 ticks), stats-bar (10 ticks) and health-regen (20 ticks), plus the sidebar's
     per-player refresh (20 ticks).
   - These are the only loops that grow with player count alone.
   - The nameplate loop is the only one whose work also grows with **nearby entities** (64-block cube scan per viewer).
2. **P10-2 (READ): each live dragon mob (Knell, Phalanx, Phage, Skreel pair) runs a 1-tick loop for its whole life.**
   - Each live burning or withering entity adds a DoT loop. Immobilized or soaked entities add 1-tick loops.
   - How many of these mobs spawn naturally at once was **not read**.
3. **P10-3 (READ): the party and waypoint ticks run every tick globally, even with nobody online.** Both are guarded only by
   `isEnabled()`. Every engine projectile, ray pass and orb is its own 1-tick chain, so combat-heavy moments scale with
   **shots in flight**.

### Not read
- `PartyBook.tick`, `WaypointBook.tick` and `SummonService.backstopTick`/`judge` bodies.
- MobPouncer's stop condition.
- The TomePulses interval values in content.
- `ArmorStrikeDriver`, `OneOfUs` and `StrengthService` internals (they may hold their own clocks).
- PacketEvents listeners (not timers).
- MobGrower, MobShielder and MobSplitter (no loop found by grep, not opened).
- Mob spawning frequency.
- The `menu/` one-shot `onEntityLater` calls (judged one-shot from their `this::refresh*` targets).
- The selftest package (excluded from the grep).

---

# M1 TO M6. THE SERVER FACTS THE PLAYTEST BUILD RESTS ON

**Status:** written 2026-12-11 from the seat's second reads-only brief of the same day, on `docs/playtest-reads` (#524).
**Reads only.** Nothing here proposes a fix or a design. No code, content, config or test file was changed, and nothing
was built or booted for it.

**Origin when the reads began** (`git ls-remote`, 2026-12-11): `master 5e3893fbc9e8452ad5f2e8fe2276443e8b3c6b4c`,
`docs/wolf-enchants-notes dc1054908ade20954dde8ea935c992f2b00b147b`, `docs/playtest-reads
2caa09de6e5c67cc750d4bbbcd708ae7aa925923`, as the brief stated. Every line number below is as read at `2caa09de`. The
code there is the same as master's.

**Who read it.** CC read every statement below in one context. No agent was used. A fact that P1 to P10 above already
recorded is used here only if CC re-read it in this context. Otherwise the line says it was not re-read.

**Instruments.**
- **SRV** is `run/versions/26.3/paper-26.3.jar`. Its manifest was READ: `Specification-Version: 26.3.build.273-stable`,
  `Build-Number: 273`, `Git-Commit: f9a9898`. That is the build `pom.xml` pins (`paper.version`, line 46).
- **API** is `paper-api-26.3.build.273-stable.jar` and `adventure-api-5.2.0.jar` from `~/.m2`.
- Both were read with `javap -c -p` (`C:\Users\Neb91\.jdks\openjdk-26.0.1\bin\javap.exe`), on classes unzipped into the
  scratchpad. An **offset** is a bytecode offset inside the named method.

**Paths.** `P/` = `paper/src/main/java/io/github/butterflysmp/rpg/paper/`, `C/` =
`core/src/main/java/io/github/butterflysmp/rpg/core/`, `RES` = `paper/src/main/resources/`, `RL` =
`P/listener/RpgListeners.java`.

## M1. THE MELEE WINDOW AND A SECOND ATTACKER

### The window — READ, `P/weapon/MeleeHits.java`

- **Its key is the VICTIM alone.** There is one constant key, `WINDOW_KEY = "__melee_window"` (:80), in a private
  `CooldownTracker` (:89, :93). `claimWindow(UUID victim)` (:129-133) returns false if the window is not ready.
  Otherwise it triggers the window and returns true. No attacker is passed in.
- **Its length is `WINDOW_TICKS = 10`** (:77), counted on `Bukkit::getCurrentTick` (RL :250).
- **`landedThisTick(victim)`** (:172-174) is `ticksRemaining == WINDOW_TICKS`, meaning the window was claimed on this
  tick. It reads the same key.
- **It is cleared by** `forget(victim)` (:235, called at RL :1173). `forgetAttacker` (called at RL :3132, on quit)
  drops a pending swing and a stashed primary hit, not a window.

### Every caller, and what each reader does with the window — READ, RL

| reader | line | what the window decides |
|---|---|---|
| `onPlayerMeleeAttack` (primary hit, cause ENTITY_ATTACK, mob victim) | claim :3525 | **False:** return. The token (`setDamage(0.01)`, :3518) is already set, so the mob flashes and takes i-frames, and no custom damage is dealt. **True:** `WeaponFire.landVanillaMelee` (:3533) deals the weapon's damage. |
| crit | :3533 | `event.isCritical()` is passed into `landVanillaMelee`, where it decides the jump attack (`P/weapon/WeaponFire.java` :424). It is reached only after a true claim, so the window gates the crit too. |
| sweep: `onPlayerSweepAttack` (cause ENTITY_SWEEP_ATTACK) | `primaryHitThisTick` :3410, claim on the swept mob :3424 | It needs a stashed primary (:3535 records one only after a true claim), and then a true claim on the swept mob. Either missing means the event is cancelled. With both, the mob is tokened and `applyDamage` gets the sweep share (:3448). |
| knockback: `onCombatKnockback` (Paper `EntityKnockbackEvent`, cause ENTITY_ATTACK, non-player) | `landedThisTick` :4377 | **True:** the vanilla push stands. **False:** cancelled (:4378). |
| refused click | :3523-3525 | `consume` removes the attacker's pending swing first (:3523). Then the claim fails, so only the token stays. |

### The vanilla rule beside it — READ, SRV `LivingEntity.hurtServer(ServerLevel, DamageSource, float)`

- **When a hit is inside the window** (offsets 136-149): when `damageCooldownTime > invulnerableDuration / 2`.
  `invulnerableDuration` is set to 20 in the constructor (`bipush 20` then `putfield invulnerableDuration`). A source
  tagged `BYPASSES_COOLDOWN` skips the check (152-159).
- **A hit inside the window that is not bigger than the last one** (162-180): if `amount <= lastHurt`, the method
  returns false. `handleEntityDamage` is never reached, so **no damage event fires.**
- **A hit inside the window that is bigger** (181-253): `handleEntityDamage(source, amount, lastHurt)` fires the Bukkit
  event (through `CraftEventFactory.handleLivingEntityDamageEvent`, offset 317 of that method).
  - The event carries an `INVULNERABILITY_REDUCTION` modifier of `−lastHurt`. Its lambda, `lambda$handleEntityDamage$0`,
    returns 0 if `lastHurt == 0` or `amount < lastHurt`, and `−lastHurt` otherwise.
  - Then `lastHurt` is set to the amount (247), and local 9, "a fresh hit", is set false (250).
- **A hit outside the window** (256-341): the event fires with `lastHurt` 0. Then `lastHurt` is set to the amount
  (317-319), and `damageCooldownTime` is set to `invulnerableDuration` (322-327).
- **Only a fresh hit gets the rest** (355-459, gated on local 9): `broadcastDamageEvent`, `markHurt` and
  `dealDefaultKnockback` (456). The hurt sound also needs a fresh hit (501-513).
  - So a re-hit inside the window that passes `amount > lastHurt` takes damage, but gets no knockback, no damage
    broadcast and no hurt sound from `hurtServer`.
- **Who struck does not change any of this.** Offsets 0-341 read no attacker. The window test reads only
  `damageCooldownTime`, `invulnerableDuration`, the `BYPASSES_COOLDOWN` tag, the amount and `lastHurt`. The attacker is
  first read at 344-351 (`resolveMobResponsibleForDamage`, `resolvePlayerResponsibleForDamage`), after the test. **READ.**
- **What this means for a second player — INFERRED.**
  - `lastHurt` is stored from `computeAmountFromEntityDamageEvent` (199, 268-271), which sums the event's damage
    modifiers. After our token, that is about 0.01.
  - So a second player's swing inside the window, with any vanilla amount above that, passes vanilla's test and fires a
    damage event. Our rider then fails `claimWindow` and leaves only the token.
  - `NEXT.md:6908` says the same: the second hit "deals nothing". Vanilla does not stop it first; our window does.
    **Never observed with two players.**

### Which of our hits go through vanilla's damage call — READ

- **These go through `hurtServer`**, where we ride the vanilla event and token it:
  - a player's primary melee hit: `Player.attack` → `hurtOrSimulate` (Player.attack offset 349), ridden at RL :3496;
  - the sweep: `Player.attack` → `doSweepAttack` (offset 404), ridden at RL :3390;
  - a vanilla-driven bow's stamped arrow on a MOB: ridden at RL :2183 (`VanillaShots.stamped`, `P/weapon/VanillaShots.java`
    :232-239);
  - a mob's melee on a player: RL :3564;
  - every vanilla environmental hit on a tracked combatant: rerouted at RL :3831.
- **Everything else bypasses it.** Every ability, effect, engine projectile, DoT tick, summon bite and armour strike
  reaches its victim through `BukkitCombatant … applyDamage`, which calls `ctx.stats().damage(...)`
  (`P/adapter/BukkitCombatant.java` :361). That writes the custom-HP store and nothing else.
  - A grep of `paper/src/main` for `\.damage\(` finds no `LivingEntity#damage` call. It finds only `stats.damage` (RpgCommand
    :837) and a builder method (StatsSheetProjection :136). VanillaDamagePolicy's javadoc (:98) says the same.
  - Deaths are `setHealth(0)` (`P/health/MobDeathSystem.java` :101, `P/health/PlayerHealthSystem.java` :287).
  - The flash for these hits is `playHurtAnimation(0f)`, and only when `getNoDamageTicks() == 0` (BukkitCombatant
    :497-499).
  - **INFERRED from that absence:** vanilla's i-frames never refuse an ability hit.

### The knockback event — READ

- **The API** (javap):
  - Paper's `io.papermc.paper.event.entity.EntityKnockbackEvent` has `getCause()` and `getKnockback()`, and **no
    attacker**.
  - Its subclass `EntityPushedByEntityAttackEvent` adds `getPushedBy()`.
  - That class's subclass, `com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent`, adds `getHitBy()` and
    `getKnockbackStrength()`.
  - Bukkit's `org.bukkit.event.entity.EntityKnockbackEvent` has no attacker. Its subclass
    `org.bukkit.event.entity.EntityKnockbackByEntityEvent` adds `getSourceEntity()`.
  - Only the two base classes declare `getHandlerList()`.
- **The server fires TWO events per push.** `CraftEventFactory.callEntityKnockbackEvent(CraftLivingEntity, Entity, Entity,
  Cause, double, Vec3)`:
  - first Bukkit's: the ByEntity form when argument 1 is non-null (offsets 34-55), the plain one otherwise (63-76);
  - then Paper's: the destroystokyo ByEntity form when argument 2 is non-null (99-118), the plain one otherwise
    (126-134);
  - Paper's is cancelled if Bukkit's was (143-146).
- **Who is passed as the attacker:**
  - `LivingEntity.knockback(…, Entity, Cause)` passes the same entity (local 10) as both arguments (offsets 190-199).
  - `dealDefaultKnockback` passes `source.getDirectEntity()` (143-147), with cause DAMAGE or ENTITY_ATTACK (153-162).
  - `Player.causeExtraKnockback` calls `knockback` with cause ENTITY_ATTACK (Player offsets 57-60). The sweep uses
    SWEEP_ATTACK (Player offset 232).
- **So a player's melee hit on a mob fires both ByEntity events, each carrying the attacker:** Bukkit's
  `EntityKnockbackByEntityEvent` (`getSourceEntity`) and Paper's destroystokyo `EntityKnockbackByEntityEvent`
  (`getHitBy`, `getPushedBy`).
  - **INFERRED:** that a melee source's direct entity is the player. `createAttackSource` (Player.attack offset 78) was not
    opened.
- **What our handler reads.** `onCombatKnockback` listens on Paper's base class (import RL :105). It receives the
  destroystokyo subclass (its javadoc, RL :4356-4361, records that the 2026-08-28 boot measured it). **It reads no
  attacker today.**

## M2. ONE PLAYER STRIKES ANOTHER

### A plain swing by player A on player B, in order — READ unless marked

1. **`Player.attack`** (SRV): `cannotAttack` (offset 2), then `PrePlayerAttackEntityEvent` is fired (30-35). Ours:
   - `onCopyAttacked` (LOWEST, RL :3317) cancels only for a fight copy;
   - `onPrePlayerAttack` (RL :3322) cancels if A holds the ability stone (:3327). Otherwise it returns on a player victim
     (:3335), and **no swing is recorded**;
   - `onShotWatchAttack` (MONITOR, :1333) only logs for the selftest.
2. **`hurtOrSimulate`** (349). B is a `ServerPlayer`, so `ServerPlayer.hurtServer` runs first.
   - Offsets 12-38: if `source.getEntity()` is a Player and `!canHarmPlayer(A)`, it returns false (88) **before any
     event fires.**
   - `canHarmPlayer` is `isPvpAllowed()` AND `Player.canHarmPlayer` (ServerPlayer.canHarmPlayer, 0-20).
   - Then `LivingEntity.hurtServer` (98), with the window rule of M1.
3. **`EntityDamageByEntityEvent`, cause ENTITY_ATTACK.** Our handlers that see it, all in RL:
   - `onGatedDamage` (LOWEST, :4395) cancels only if the mage's gate refuses the victim's id. INFERRED that the gate never
     holds a player's id.
   - `onAlliedVanillaHit` (LOWEST, :2142) cancels if A and B are allied.
   - `onDownPlayerDamaged` (LOWEST, :3225) cancels if B is down in a fight.
   - These return on their own tests: `onShotDamaged` :1301, `onSummonDamaged` :1620, `onFightCrystalDamage` :4423,
     `onFightDragonHitsItsMage` :3745, `onWonDragonDeals` :3758, `onPlumeBodyDamage` :939 (the damager is not a marker
     body), `onFightDragonBreath` :3701 (not a cloud).
   - `onFrozenMeleeAttack` (NORMAL, :3291) cancels if A is frozen.
   - `onPlayerSweepAttack` returns (not a sweep cause). `onPlayerMeleeAttack` returns on a player victim (:3499).
     `onMobMeleeAttack` returns on a player attacker (:3567). `onVanillaShotHit` does nothing (the damager is not an
     arrow, VanillaShots :234).
   - `onEnvironmentalDamage` (HIGH, :3831): B is tracked, and ENTITY_ATTACK is PASS (`P/health/VanillaDamagePolicy.java`
     :146), so it returns at :3855.
   - **No handler changes the amount.**
4. **Vanilla applies the event's final damage to B's VANILLA health**, after vanilla's armour cut. That cut reads the
   ARMOR attribute, which `ArmorBarOverride` rewrites; this is from `onEnvironmentalDamage`'s javadoc, and
   `ArmorBarOverride` was not opened. **Nothing in this trace writes B's custom-HP store** (READ: no handler above does).
5. **Knockback:** a fresh hit runs `dealDefaultKnockback`, which raises the events of M1. `onCombatKnockback` returns on
   a player (:4376), and so does `onShieldedKnockback` (:4455). The vanilla push stands.
6. **Afterwards, B's hearts show the vanilla loss.**
   - B's vanilla health is rewritten from custom HP only by `HeartBarRenderer.render`. Its four calls are in
     PlayerHealthSystem: :189 (arrival), :291 (`onChange`, any custom-HP change), :308 (join), :340 (respawn).
   - The 5-tick reconcile loop (:351 on) has no render call (grep).
   - **INFERRED:** B's hearts show the vanilla loss until B's next custom-HP change.
7. **If the vanilla damage reaches B's vanilla health, B dies a vanilla death.** INFERRED from step 4: no handler stops
   it.
   - `onPlayerDeath` (RL :3177) keeps inventory and level and drops nothing. **Its javadoc says "The only path that kills
     a player is our own setHealth(0)". This trace is a second path.**
   - On respawn, `PlayerHealthSystem.onRespawn` (:334-341) registers B at base and restores him to his max.
   - While B is alive, his vanilla health is `max(1.0, filledHearts × 2)` out of `max(2, hearts × 2)`
     (`P/health/HeartBarRenderer.java`).
   - **UNVERIFIED:** whether one swing's vanilla damage can exceed that. A minted weapon's attack attribute was not
     compared against B's bar.

### A vanilla arrow from A onto B — READ unless marked

- **The pvp check.** `ServerPlayer.hurtServer` (41-88): an `AbstractArrow` whose owner is a Player is refused when
  `!canHarmPlayer(owner)`.
- **Our handlers.**
  - `VanillaShots.stamped` returns empty for a player victim (:236). So `onVanillaShotHit` does nothing, and
    `onEnvironmentalDamage` does not return early at :3834.
  - The cause is REROUTE (VanillaDamagePolicy :170, `PROJECTILE`). That the arrow's Bukkit cause is PROJECTILE is
    INFERRED, not read.
- **The price.**
  - `mobSourceOf` calls `MobDamagePricing.resolve(…, causedByPlayer = true)`, which returns empty
    (`C/mob/MobDamagePricing.java` :61).
  - So `RerouteDamagePrice.of` returns `DamageScale.toCustom(vanillaAmount, customMax, vanillaMaxAttribute, puppeted)`
    (`C/combat/RerouteDamagePrice.java` :43).
  - Then `damageWindow.claim` (RL :3951), the shield, the token (:4017), and `applyDamage(applied, attributableId)`
    (:4020), credited to A (`attributableId` :4039 takes the causing entity).
- **So B's CUSTOM HP falls by the arrow's vanilla share of B's bar.** A bow we minted is priced the same way on a player,
  and its weapon `on_hit` is not used. INFERRED from `stamped` :236.

### A thrown potion — READ in part

- `ThrownSplashPotion.onHitAsPotion` fires `PotionSplashEvent` (offset 236), then calls `addEffect` per entity (478).
- **Neither potion class reads the pvp rule.** A byte grep of the server's classes finds `isPvpAllowed` only in
  ServerLevel, ServerPlayer and CraftWorld. It finds `canHarmPlayer` only in ServerPlayer, Wolf, Player, AbstractArrow
  and PiercingWeapon.
- The plugin handles no `PotionSplashEvent` and no `EntityPotionEffectEvent` (grep).
- **INFERRED:** an instant-damage potion hurts through `ServerPlayer.hurtServer` with the thrower as its source entity.
  So the pvp check applies to it, and its MAGIC cause is REROUTE (:157), priced as the arrow is.
- **INFERRED:** a poison or wither effect is applied with no pvp check. Its ticks name no causing player, so they are
  credited to B himself (`attributableId` :4039-4042), and the ally guard cannot see them.
- **UNVERIFIED:** the effect classes and the instant-damage source were not opened.

### A firework — READ in part

- `FireworkRocketEntity.explode` calls `hurtServer` with `damageSources().fireworks(rocket, owner)` (offsets 49-73 and
  283-296).
- **INFERRED:** the owner is the source entity, so the pvp check in `ServerPlayer.hurtServer` applies.
- **UNVERIFIED:** its Bukkit cause name. Both explosion causes are REROUTE (:164).

### Every call site where `MobHostility.harms` can be asked about a PLAYER victim — READ

**What harms answers** (`C/mob/MobHostility.java`):
- PLAYER → PLAYER is `!victimAllied && path.landsOnAPlayer()` (:171), and it throws if no path is given.
- MOB → PLAYER is `!victimExempt` (:177).
- SUMMON → PLAYER is false (:181).
- `refusedSummonCell` (:190) and `summonHarms` (:202) call it with a null path.

**Who asks.** At every site the victim's side is the candidate's own `state().side()`. The attacker is
`ENGINE_ATTACKER = Side.PLAYER` (:50) unless noted. Each line was opened.

| file:line | path named |
|---|---|
| `C/ability/CastExecutor.java:436` | CONE |
| `C/ability/CastExecutor.java:575` | PULSE |
| `C/ability/CastExecutor.java:1204` | CRYSTAL_SHOT |
| `C/ability/CastExecutor.java:1539` | RAY (the detonation target) |
| `C/ability/CastExecutor.java:1589` | RAY |
| `C/ability/CastExecutor.java:1646` | SWING |
| `C/ability/CastExecutor.java:1900` | CONSUMED_BURST |
| `C/ability/CastExecutor.java:1936` | DEVOUR |
| `C/ability/effect/BehaviourHits.java:151` | SHOCKWAVE |
| `C/ability/effect/EffectApplier.java:313` | IMPLOSION |
| `C/ability/effect/EffectApplier.java:404` (`applyToNearby`) | its argument: BURST (:274), FUSED_BURST (:394), AREA (:458) |
| `C/ability/effect/EffectApplier.java:449` | TRAVEL_END_BURST |
| `C/combat/ArmorStrikes.java:81` | ARMOR_STRIKE |
| `C/combat/Ignite.java:299` | IGNITE_SPLASH (allegiance is the applier's) |
| `C/combat/ProjectileFlight.java:283` | PROJECTILE (the attacker is a parameter: a summon's bolt passes SUMMON) |
| `C/combat/ProjectileFlight.java:508` | HOMING_PICK |
| `C/combat/ProjectileFlight.java:587` | FUSED_BURST |
| `C/combat/SweptLine.java:58` | DASH_LINE (the attacker is a parameter) |

- **Players are in the candidate sets.** `PaperCombatWorld.combatantsNear` (`P/adapter/PaperCombatWorld.java` :85-95)
  has no player filter. `LiveTargets.resolve` was not opened.
- **`PvpPath.STATUS_TICK` is named by no caller.** A grep for `PvpPath\.[A-Z_]+` outside MobHostility finds 18 distinct
  names, and STATUS_TICK is not one of them. So P4's table row *STATUS_TICK: yes* is a value in the table that no code
  asks for today. **INFERRED:** DoT ticks on a player do not consult `harms`.

### Vanilla's pvp setting — READ

- **Where it is defined.** It is the gamerule `pvp`, registered in `GameRules.<clinit>` (offsets 553-563) with default
  `iconst_1`, so **true.** `run/server.properties` has no `pvp` line (grep).
- **Where it is read.** Only `ServerLevel.isPvpAllowed()` (offsets 0-16) reads it. That is called by
  `ServerPlayer.isPvpAllowed()`, which is called by `ServerPlayer.canHarmPlayer`, which is called by
  `ServerPlayer.hurtServer` at offsets 35 and 81.
  - CraftWorld also names `isPvpAllowed`. INFERRED to be Bukkit's `World#getPVP`; not opened.
- **What it refuses** when false: any `hurtServer` on a player whose source entity is a player, or whose direct entity
  is an arrow owned by one. The refusal comes before the damage event fires.
- **None of our ability damage to a player passes through a call it gates.** Ability damage never calls `hurtServer`
  (M1). INFERRED from that absence.

## M3. WHAT IS ON DISK, AND WHEN

### The server's own save of a player's data and inventory — READ, SRV and config files

- **The write** is `PlayerList.save(ServerPlayer)`. It has three callers in PlayerList:
  - **On quit:** `PlayerList.remove`, offset 172. That is AFTER `PlayerQuitEvent` is fired, at offset 57. **This
    confirms the comment P6 left UNVERIFIED** ("Writes during PlayerQuitEvent persist").
  - **On respawn:** `PlayerList.respawn`, offset 771.
  - **On autosave:** `lambda$saveAll$0(int)`, offset 61.
- **Autosave** (`MinecraftServer.tickServer`, offsets 332-491):
  - The rate is paper-global `player-auto-save.rate`. If it is below 0, the rate is `autosavePeriod` instead (344-361).
  - If the rate is above 0, `playerList.saveAll(rate)` runs EVERY tick (405-416).
  - `saveAll(rate)` saves each player whose `currentTick - lastSave >= rate`, and stops after `maxPerTick()` saves in that
    tick (lambda offsets 2-88).
  - **`autosavePeriod`** is bukkit.yml `ticks-per.autosave` (CraftServer offsets 910-916). Its default in the jar's own
    `configurations/bukkit.yml` (line 42) is **6000**, and `run/bukkit.yml` :42 is 6000.
  - **The `player-auto-save` defaults** (the `GlobalConfiguration$PlayerAutoSave` constructor) are rate `-1` and
    max-per-tick `-1`. `maxPerTick()` (0-31) returns the field if it is 0 or more. Otherwise it returns 10 when the raw
    rate field is 1 or above 100, and 20 otherwise. With rate `-1`, that is **20.**
  - `run/config/paper-global.yml` :107-109 sets max-per-tick -1 and rate -1.
  - **INFERRED:** each player is saved at most every 6000 ticks (5 minutes at 20 TPS), up to 20 players per tick.
- **World data** (the same block):
  - `saveGlobalData` runs when `tickCount % autosavePeriod == 0` (374-426).
  - Each level runs `saveIncrementally` while paper-world `chunks.auto-save-interval` is above 0 (462-483).
    `run/config/paper-world-defaults.yml` :54 sets `auto-save-interval: default`.
  - **UNVERIFIED:** what `default` resolves to (`AutosavePeriod` not opened).
  - **INFERRED:** entity PDC (custom mobs) and items in containers reach disk with those chunk saves.
- **Paused when empty:** `autoSave()` (tickServer offset 122, in the `emptyTicks` branch) calls
  `saveEverything(true, false, false)` (autoSave offsets 32-36). `saveEverything` calls `playerList.saveAll()` (9) and
  `saveAllChunks` (16).
- **On stop** (`stopServer`): `disablePlugins` at 141, `waitForAsyncTasksShutdown` at 148, `playerList.saveAll()` at 185,
  `removeAll` at 196, `saveAllChunks` at 302. **Our `onDisable` runs BEFORE the players are saved.** That is the comment
  at RpgPlugin :1491-1493, which P6 left UNVERIFIED.
- **On a crash — INFERRED:** a player's inventory and item PDC on disk are as of the latest of: his quit, his respawn,
  his last autosave (at most 6000 ticks ago), or a clean stop.
- **Not opened:** the body of the no-argument `saveAll()`, `save(ServerPlayer)`, and the emergency-save path
  (`moonrise$issueEmergencySave`, offset 24, calls `saveAll()`).

### Our stores: persisting ONE player's cached state without clearing it — READ

- **ProfileService (`P/profile/ProfileService.java`) has NO public method that does it.**
  - The shape exists privately. `update(UUID, UnaryOperator, String)` (:485-500) puts `live(change(current))` back in the
    cache and calls `repository.save(updated)`, **keeping the cache entry.** Every write-through setter goes through it.
  - `onQuit` (:71-82) and `saveAllAndClear` (:620-636) both remove the cache entry first.
  - **What it would write:** the whole cached `PlayerProfile` with `liveFields` applied, to `players/<uuid>.json`.
    `liveFields` is `HealthArrivals.liveFields` (`P/health/HealthArrivals.java` :164-172): his health and mana, read at
    that moment. The write is `FilePlayerRepository.save` (`storage/…/FilePlayerRepository.java` :60-67): a tmp file,
    then `ATOMIC_MOVE`.
  - **Souls and the quiver reach the cache only at quit and stop:**
    - souls by `SoulsService.onQuit` (:187), `saveAll` (:192) and the private `store` (:196), through
      `profiles.setSouls`;
    - the quiver by `PlayerQuivers.onQuit` (:154) and `saveAll` (:161), through `profiles.store`;
    - `setSouls` (:512-520) and `setQuiver` (:530-537) write the cache only, with no `repository.save`.
    - **INFERRED:** a profile write that does not first call those two would not carry the live souls or quiver.
  - **Which thread:** `repository.save` runs on the storage executor (`CompletableFuture.runAsync(…, io)`,
    FilePlayerRepository :61-71). The live fields are read on the calling thread (HealthArrivals :161-162: "Asked on the
    saving thread; the value is read NOW"). The cache is a `ConcurrentHashMap` (:40).
    - **UNVERIFIED:** which thread a caller must be on. No contract was read.
- **The other four stores have nothing cached that is unsaved**, except a write still queued. Their method lists were
  READ, and none has a non-clearing flush:
  - `VaultService` writes through per page (`writePage` :226). `onQuit` :134 forgets, and `saveAllAndClear` :377 clears.
  - `AccessoryService` writes through in `write` :99 and `replace` :125.
  - `BuildService` writes through in `save` :86 and `restore` :111.
  - `DiscoveryService` writes through in `add` :83 and `replace` :98, and `saveAllAndClear` :121 clears. The body of
    `add` was not re-opened here (P6 says it writes through).

## M4. A REQUIRED PACK FROM A PUBLIC ADDRESS

### The pinned API's pack request — READ (javap, adventure-api 5.2.0)

- `ResourcePackRequest$Builder` has `packs(…)`, `callback(ResourcePackCallback)`, `replace(boolean)`,
  `required(boolean)` and `prompt(Component)`. The built request reads them back with `required()`, `replace()`,
  `prompt()`, `callback()` and `packs()`.

### What the server does when a client declines or fails — READ, SRV

- **`ServerCommonPacketListenerImpl.handleResourcePackResponse`** (offsets 13-64):
  - The server disconnects only on action DECLINED **and** `MinecraftServer.isResourcePackRequired()`. It logs
    `Disconnecting {} due to resource pack {} rejection`, then disconnects with
    `multiplayer.requiredTexturePrompt.disconnect` (reason `RESOURCE_PACK_REJECTION`).
  - **That flag is the server's own pack setting, not the request's `required`.**
  - No other action is compared, so FAILED_DOWNLOAD and the rest never disconnect on the server's side.
  - A terminal action removes the pack's callback entry (68-85), and the callback is told the status (217-231).
- **In play**, `ServerGamePacketListenerImpl.handleResourcePackResponse` calls the method above, then fires
  `PlayerResourcePackStatusEvent` (offsets 2-48).
- **So for a per-player `required(true)` request, the server does not kick on a decline.**
- **Not re-read in this context:** the API javadoc P8 quotes, that a vanilla client disconnects itself on rejecting a
  required pack.

### When in a join a pack can be sent — READ unless marked

- **The configuration phase, the server.properties pack:**
  - `ServerConfigurationPacketListenerImpl` adds a `ServerResourcePackConfigurationTask` when `getServerResourcePack()`
    is present (javap lines 309 and 657-660).
  - The task sends `ClientboundResourcePackPushPacket(id, url, hash, isRequired, prompt)` (task `start`, offsets 9-46).
  - The configuration listener's `handleResourcePackResponse` finishes the task on a terminal action (offsets 27-66).
  - **INFERRED:** the join waits for the client's final answer about the server's pack. The comparison of pack ids was
    not read.
- **The configuration phase, from a plugin:** `AsyncPlayerConnectionConfigureEvent.getConnection()` returns a
  `PlayerConfigurationConnection`, whose `getAudience()` is an `Audience`, so `sendResourcePacks` can be called there.
  **UNVERIFIED:** whether the join waits for that pack.
- **In play:** `Player` is an `Audience`, so a pack can be sent at any time. `MiningPack.offer` does that (:119-128).

### The pack format — READ

- The server jar's `version.json` says `"id": "26.3"`, `pack_version.resource_major 97`, `resource_minor 1`.
- Ours, `RES/resourcepack/pack.mcmeta`, says `"min_format": [97, 1]` and `"max_format": [97, 1]`. **They match.**
- What a 26.3 CLIENT accepts was read from the server jar only. The client jar was not opened.

### Our sha1, and what assumes 127.0.0.1 — READ, `P/mining/MiningPack.java`

- **The sha1 is computed once, on the first offer.**
  - `offer` runs `start()` if no server is running (:119).
  - `start` (:139-142) builds the zip from the jar's `resourcepack/` files in `FILES` order. Every entry gets the fixed
    time 1980-01-01 (:93; `build` :156-172).
  - `sha1Hex` (:175-181) is the SHA-1 of the zip bytes, in hex.
  - It is kept in memory. It is computed again only after `stop()` and another offer.
- **What assumes 127.0.0.1:**
  - the `HttpServer` binds `InetAddress.getLoopbackAddress()` on port 0 (:144);
  - the URL is the literal `"http://127.0.0.1:" + port + PATH` (:120);
  - the class javadoc (:39) and the `RES/config.yml` comment (:16) say so too.
- The request is `required(false)` and `replace(false)` (:125-126), and its prompt says "(dev)" (:127).

## M5. THE DEV FLAG

**The flag** is `Boolean.getBoolean("rpg.dev")`, at RpgPlugin :313 (`SelfTestGuard.DEV_PROPERTY`, `P/selftest/SelfTestGuard.java`
:26). Only `scripts/dev-server.sh` :158 sets it: `exec java -Xms2G -Xmx2G -Drpg.dev=true -jar paper.jar --nogui`. A grep
of `paper/src/main` for `"rpg.dev"`, `DEV_PROPERTY` and `getBoolean(` finds no other reader.

### Everything it turns on or loads, as one list — READ

| what the flag turns on | file and line |
|---|---|
| enchant files whose id starts `dev_` load | `P/content/EnchantLoader.java` :98, :110-111 (from RpgPlugin :370). **None ships today:** `RES/content/enchants` holds 43 files, and no name contains `dev`. |
| accessories with `dev_item: true` load | `P/content/AccessoryLoader.java` :211-214 (from RpgPlugin :381). **Six ship:** `brawlers_gauntlet`, `fletchers_quiver`, `keen_charm`, `mending_charm`, `sages_scroll`, `ward_charm` (grep of `RES/content`). |
| loot tables' `dev_sources:` load | `P/content/LootLoader.java` :116-119 (from RpgPlugin :396) |
| `/rpg souls`, `catalogue`, `mining` and `rounds` exist | RpgCommand :236, :245, :613, :674, through `MiningDevCommand.permitted` (`P/mining/MiningDevCommand.java` :37-38: the permission node AND the flag) |
| `/rpg loot` exists | `P/command/LootDevCommand.java` :51 |
| `/rpg fight` answers instead of refusing, on all 26 leaves | `P/fight/FightCommand.java` `reply` :126-135. There are 26 `.executes(`, and all 26 go through `reply(ctx, devServer`. |
| `/rpg waypoint` answers | built with the flag at RpgPlugin :1222. Its refusal line was not re-read here (P7 cites `WaypointDevCommand` :119). |
| `/rpg strike` answers | `P/health/ArmorStrikeDevCommand.java` :35 |
| `/rpg selftest` runs, and its pad builds and is removed | `SelfTestGuard.refusal` :35-36 (called from `SelfTestService.start` :188-190); `pad` :299 |
| the selftest status line says "dev server" | `SelfTestService` :175 |

- **Not gated by the flag:** a weapon's `dev_item` is parsed (`P/content/WeaponLoader.java` :448-453), but the flag does
  not hold weapons back. No shipped weapon declares it (grep of `RES/content/weapons`, 32 files).
- **Also not the flag:** `mining.dev-pack-on-join` is a config key (RpgPlugin :964, default false).

### The four surfaces the brief names — READ

- **The dragon fight is behind both the permission and the flag.**
  - `/rpg fight` needs the DEV node (FightCommand :51), and every leaf refuses off a dev server (:132-135).
  - A Rift is opened only by `WaypointService.openRift` (`P/waypoint/WaypointService.java` :332). Its only caller is the
    `RiftOps` at RpgPlugin :1212-1215, which is `/rpg fight rift`.
  - **With the flag off, no command found lets anyone, op or not, start the fight.** Any other route (a natural trigger)
    was not re-read here; P2 says there is none.
- **`/rpg spawn` is behind the DEV node only** (RpgCommand :420-421). **With the flag off, an op can still spawn any
  authored mob.**
- **Mining patches are behind both.** `/rpg mining` needs the node AND the flag (:612-613). `MiningService.place` → `slots.place`
  (`P/mining/MiningService.java` :295) is reached only from `MiningDevCommand.place` (:53) (grep). **With the flag off,
  the command does not exist and no patch can be placed.**
- **`/rpg selftest` is behind both.** It needs the DEV node (`P/selftest/SelfTestCommand.java` :26). A run refuses without
  the flag, and so do `pad build` and `pad remove`. `stop` (`SelfTestService` :257) has no flag check.

### What an op can still do with the flag OFF — READ

- `rpg.command.dev` defaults to op (`RES/paper-plugin.yml` :43-45).
- The `/rpg` subcommands gated by a permission alone (an awk over RpgCommand lines 168-760 printed each literal and its
  `requires`):
  - `mana`, `strength`, `refresh`, `repair`, `durability`, `enchant`, `apply`, `damage`, `heal`, `healthboost`,
    `spawn`, `mobinfo`, `mobtrace`, `attackspeed`, `critchance`, `critdamage`, `healthregen`, `manaregen`,
    `quiversize`, `reloadtime`, `playerxp`, `gearscore`, `vault`, `firerate`, `classdamage`, `maxsummons`, `mobdamage`
    and `mobheal`, all on the DEV node;
  - `give` on the GIVE node, and `abilities` on the ADMIN node;
  - **`/rpg cast` of ANY ability, with no cost and no cooldown,** for a holder of the DEV node (RpgCommand :2529-2536,
    `player.hasPermission(Permissions.DEV)`).
- What each of these does was not re-read here (P7 lists them).

## M6. THE COMMAND THROTTLE

**The gate's own lines.** `GATE-paper-26.3.md` :646-651 name `detectCommandRateSpam`, the keys
`command-spam-threshold-seconds` and `chat-spam-threshold-seconds` (default 10), a `disconnect.spam` kick, and the op
exemption. They call it INFERRED that `performCommand` is not counted. Read here in the jar:

- **What is counted: commands that arrive as packets, and nothing else.** READ.
  - `detectCommandRateSpam` (ServerGamePacketListenerImpl) is called only from `lambda$handleChatCommand$0` (offset 24)
    and `lambda$handleSignedChatCommand$0` (offset 28).
  - Chat messages have their own throttler: `detectChatRateSpam`, built from `chat-spam-threshold-seconds`.
  - `CraftPlayer.performCommand` calls `CraftServer.dispatchCommand` (offset 21), which does not reach those handlers.
    So a selftest's `performCommand` is not counted. That is READ for the call graph as far as `dispatchCommand`; its body
    was not opened.
- **The threshold.** READ.
  - It is built as `new TickThrottler(20, 20 × getCommandSpamThresholdSeconds())` (constructor offsets 194-210).
  - The setting is the server.properties key `command-spam-threshold-seconds`, default **10**
    (`DedicatedServerProperties`, offsets 499-507). So the threshold is 200.
  - Each command adds 20, and is over the limit when the new count is 200 or more (`isIncrementAndUnderThreshold`,
    offsets 0-21).
  - `tick()` takes 1 off the count each tick while it is above 0 (`TickThrottler.tick`). It is called from
    `ServerGamePacketListenerImpl.tick` (offsets 57-61).
  - A threshold of 0 or less is never over the limit (`isIncrementAndUnderThreshold` offsets 0-1), so **`0` turns the
    throttle off.**
  - **INFERRED arithmetic, not executed:** from a count of 0, the 10th command in a burst brings it to 200 and is kicked.
    One command every 20 ticks holds the count level.
- **Who is exempt** (`detectRateSpam`, offsets 0-94). READ.
  - Any command starting with an entry of spigot's `commands.spam-exclusions`, but only while
    `commands.enable-spam-exclusions` is true. SpigotConfig's defaults are the list `[/skill]` and enable `false`;
    `run/spigot.yml` :174 and :180 (`false`).
  - **An op** (`PlayerList.isOp`, offset 74).
  - The singleplayer owner (offset 91).
- **The kick** is `disconnectAsync(disconnect.spam, PlayerKickEvent.Cause.SPAM)` (offsets 98-107). READ.
- **The setting on this server:** `run/server.properties` :9 sets `command-spam-threshold-seconds=10`, and :8 sets
  `chat-spam-threshold-seconds=10`. READ.

## M1 TO M6: UNVERIFIED, AND WHAT WAS NOT READ

**UNVERIFIED:**
- whether one vanilla swing can empty a player's vanilla bar (M2);
- the instant-damage potion's source, the effect classes, and the firework's Bukkit cause (M2);
- what `auto-save-interval: default` resolves to (M3);
- which thread a profile write's caller must be on (M3);
- whether a join waits for a pack sent at `AsyncPlayerConnectionConfigureEvent` (M4);
- what a 26.3 client accepts, read from its own jar (M4);
- the client's own disconnect on a refused required pack (M4; quoted by P8, not re-read).

**Not read:**
- `createAttackSource` and `Player.canHarmPlayer`'s body (the team check);
- `ArmorBarOverride`;
- `LiveTargets.resolve`;
- `PlayerList.saveAll()` and `save` bodies, and `AutosavePeriod`;
- `CraftServer.dispatchCommand`;
- `WaypointDevCommand`'s refusal;
- `DiscoveryService.add`'s body;
- the bodies of the op-only `/rpg` handlers listed in M5;
- `CraftWorld`'s use of `isPvpAllowed`.

---

## T1 TO T4. AMMO LINES ON MENU ICONS

**Written 2026-12-11 for the seat's icon-tooltip brief and its amendment 1, on `fix/a-icon-tooltips`.** Every line
number below is as read at `5ed6c070` (the base: `docs/playtest-notes`, #529). The marks are this file's own (see its
header). `P/` = `paper/src/main/java/io/github/butterflysmp/rpg/paper/`, `C/` = `core/src/main/java/io/github/butterflysmp/rpg/core/`,
`RES` = `paper/src/main/resources/`. T1 to T4 are amendment 1's numbering.

Ben, 2026-12-11: *"the power and can dye sheep tooltips for dyes is shown on some of the fragments in the build menu.
this shouldn't be the case"*.

### T1. Where the two lines come from — READ

- **They are not vanilla's.** READ, the server jar's `assets/minecraft/lang/en_us.json` (manifest
  `Implementation-Version 26.3-273-f9a9898`): no key's text holds "sheep" except `entity.minecraft.sheep`,
  `item.minecraft.sheep_spawn_egg` and `subtitles.entity.sheep.*`; "Power" only as `enchantment.minecraft.power`,
  `effect.minecraft.conduit_power` and `key.keyboard.power`. The 26.3 client jar's `en_us.json`
  (`.minecraft/versions/26.3/26.3.jar`) reads the same. **The brief's first premise (vanilla-added lines) was the seat's
  without a read, and the seat withdrew it** (amendment 1, ruling 1).
- **Not a client mod's either, by its language files.** READ: every `en_us.json` in Ben's 17 Fabric mods
  (`.minecraft/mods`, 2026-12-11) was extracted; none holds "sheep". UNVERIFIED: text a mod builds in code. The next
  three reads make it unnecessary.
- **The content that authors them.** READ, `RES/content/ammo/dye.yml`: all 16 dyes, `red_dye` among them, `power:
  1.00`, `damage: 0`, `effect: dye_sheep`, `off_hand_only: true`, `effect_text: "Can Dye Sheep"`.
- **The code that writes them.** READ, `C/weapon/AmmoTooltipLines.lines` (line 93): a power line ("+100% Power" for
  1.00), damage and crit lines only when above 0, the effect text, the off-hand line, a blank, the rarity footer ("Common
  Ammo"). `AmmoTooltipGoldenTest` asserts 5 lines for `red_dye` (line 118). So Ben's "power" is "+100% Power" and his
  "can dye sheep" is "Can Dye Sheep".
- **The code that adds them to an icon.** READ, `P/packet/AmmoTooltipListener.rewrites` (line 80): `WINDOW_ITEMS`,
  `SET_SLOT`, `SET_CURSOR_ITEM`, `SET_PLAYER_INVENTORY` and `MERCHANT_OFFERS`, for EVERY window, ours included.
  `P/packet/AmmoTooltipRewrite.decorated` (line 61) appends the stack's ammo block when its material is an ammo
  material and `plain` (line 44) holds.
- **The test for "plain".** READ, `AmmoTooltipRewrite.plain`: plain when the wire's `custom_data` has no
  `PublicBukkitValues` key whose name starts with our namespace and a colon. Its tests:
  `AmmoTooltipRewriteTest.plainIsNoKeyInOurNamespace_overTheWiresCustomData` (line 51) and `aStackOfOursIsUntouched`
  (line 76). The server-side twin is `P/weapon/PlainItems.plain`.
- **Why an icon was plain.** READ, `P/menu/MenuIcons.icon`, `pane` and `filler` at the base: a display name and lore,
  no persistent data. So every icon of an ammo material showed the block.

### T2. Every icon material, and whether it is an ammo material today — READ unless marked

The ammo materials are the 23 in `RES/content/ammo/`: `amethyst_shard`, `copper_nugget`, `egg`, `flint`, `gold_nugget`,
`iron_nugget`, `snowball` and the 16 dyes. The content column is READ: every `icon:` line under `RES/content` (51 lines,
all in `enchants/` and `fragments/`; no aspect, element, build or accessory file has one). The code column is
INFERRED as an icon use: the `Material` constant appears in a source that builds menu icons (every `P/` file calling
`MenuIcons.`, with `AnvilFace`, `GrindstoneButton` and `CraftStatus`), and a constant in one of them may be used for
something else as well. **86 materials; 12 are ammo, so they were decorated.**

| material | ammo? | where it is an icon |
|---|---|---|
| amethyst_cluster | no | enchants/sharp_crystals; code: BuildMenu BuildPickerMenu RiftsAndPylonsMenu |
| **amethyst_shard** | **YES** | code: BuildMenu (`fragmentMaterial`'s fallback) BuildPickerMenu (the FRAGMENT title) CatalogueMenu (the rarity filter) |
| anvil | no | enchants/unbreaking; code: AnvilMenu NexusMenu |
| armor_stand | no | code: NexusMenu |
| arrow | no | enchants/thorns; code: every back button (MenuIcons.back) and the page arrows |
| barrier | no | code: AnvilMenu BuildPickerMenu CatalogueMenu EquipmentMenu MenuIcons NexusSlotPickerMenu NexusVaultMenu RecipeBrowserMenu RiftsAndPylonsMenu |
| beacon | no | enchants/radiant_pulse |
| bell | no | enchants/early_toll |
| black_stained_glass_pane | no | code: MenuIcons (FILLER) |
| blaze_powder | no | enchants/wildfire fragments/fragment_ember_cache; code: CatalogueMenu |
| blaze_rod | no | enchants/attunement |
| **blue_dye** | **YES** | code: CatalogueMenu (an undiscovered Rare entry) |
| bone | no | enchants/empower |
| bookshelf | no | code: EnchantMenu |
| bow | no | enchants/power |
| bucket | no | code: BuildPickerMenu |
| chest | no | code: CatalogueMenu |
| chorus_fruit | no | enchants/blink_range |
| clock | no | enchants/chronos |
| cobblestone | no | enchants/shatter_caps |
| crafting_table | no | code: CatalogueDetailMenu CraftingMenu NexusMenu RecipeBrowserMenu |
| crossbow | no | enchants/extended_mag |
| crying_obsidian | no | code: NexusMenu RiftsAndPylonsMenu |
| diamond_chestplate | no | enchants/protection |
| echo_shard | no | code: EquipmentMenu |
| enchanted_book | no | code: EnchantMenu |
| enchanting_table | no | code: EnchantMenu NexusMenu |
| end_portal_frame | no | code: RiftsAndPylonsMenu |
| ender_chest | no | code: NexusMenu |
| ender_eye | no | enchants/focused_beam |
| ender_pearl | no | enchants/blink |
| experience_bottle | no | code: LevelMenu |
| feather | no | enchants/deft_hands |
| fire_charge | no | enchants/airburst_flames enchants/mana_burn; code: BuildMenu BuildPickerMenu |
| **flint** | **YES** | **fragments/fragment_keen**, enchants/large_sparks |
| glass_pane | no | enchants/sharpened_glass |
| glistering_melon_slice | no | enchants/recovery fragments/fragment_mending |
| glow_berries | no | enchants/refund |
| glowstone_dust | no | code: BuildMenu BuildPickerMenu |
| gold_ingot | no | enchants/one_of_us |
| golden_apple | no | enchants/growth |
| **gray_dye** | **YES** | code: AnvilFace (EMPTY) EnchantMenu GrindstoneButton (NOTHING_EMPTY) LevelMenu (a level not reached) RiftsAndPylonsMenu ("Remove my Pylon") SettingsMenu (a toggle OFF) |
| gray_stained_glass_pane | no | code: AnvilFace BuildMenu CraftStatus EquipmentMenu GrindstoneButton NexusVaultMenu |
| grindstone | no | code: GrindstoneMenu NexusMenu |
| heart_of_the_sea | no | enchants/lapis_crystal |
| honey_bottle | no | enchants/overflow |
| iron_chestplate | no | code: EquipmentMenu |
| iron_hoe | no | fragments/fragment_reaper |
| **iron_nugget** | **YES** | **fragments/fragment_ward** |
| iron_sword | no | enchants/sharpness; code: CatalogueMenu |
| item_frame | no | code: SettingsMenu |
| knowledge_book | no | code: CraftingMenu NexusMenu |
| lapis_lazuli | no | enchants/mana_bank enchants/polished_scepter fragments/fragment_focus |
| leather | no | enchants/thick_skin |
| lectern | no | code: NexusMenu |
| **light_blue_dye** | **YES** | code: CatalogueMenu (an undiscovered Exotic entry) |
| light_gray_stained_glass_pane | no | code: BuildMenu EquipmentMenu MenuIcons NexusSlotPickerMenu |
| **lime_dye** | **YES** | code: AnvilFace (READY) CatalogueMenu (Uncommon) GrindstoneButton (READY) LevelMenu (a level reached) SettingsMenu (a toggle ON) |
| lime_stained_glass_pane | no | code: AnvilFace CraftStatus GrindstoneButton NexusSlotPickerMenu NexusVaultMenu |
| name_tag | no | code: BuildMenu BuildPickerMenu |
| note_block | no | enchants/drumming_beat |
| **orange_dye** | **YES** | code: CatalogueMenu (an undiscovered Legendary entry) |
| orange_stained_glass_pane | no | code: EquipmentMenu |
| paper | no | code: CatalogueMenu LevelMenu RecipeBrowserMenu |
| phantom_membrane | no | enchants/mirage |
| piston | no | enchants/kinetic_tremors |
| player_head | no | code: NexusMenu |
| prismarine_crystals | no | enchants/echo_beam |
| prismarine_shard | no | code: BuildMenu BuildPickerMenu |
| **purple_dye** | **YES** | code: CatalogueMenu (an undiscovered Epic entry) |
| recovery_compass | no | enchants/pulsar |
| **red_dye** | **YES** | **fragments/fragment_vigor**; code: AnvilFace (REFUSED, CANNOT_AFFORD) GrindstoneButton (NOTHING_STRIPPED) |
| red_mushroom | no | enchants/fast_and_fungal |
| red_mushroom_block | no | enchants/cluster_bombs |
| red_stained_glass_pane | no | code: AnvilFace CraftStatus GrindstoneButton NexusVaultMenu |
| redstone_block | no | enchants/mana_battery |
| redstone_torch | no | code: NexusMenu |
| saddle | no | enchants/soul_bond |
| shield | no | enchants/bulwark |
| smithing_table | no | code: CatalogueDetailMenu |
| soul_lantern | no | enchants/soul_bank fragments/fragment_soul_vessel |
| spectral_arrow | no | enchants/expanded_quiver |
| **white_dye** | **YES** | code: CatalogueMenu (an undiscovered Common entry) |
| white_stained_glass_pane | no | code: NexusVaultMenu |
| **yellow_dye** | **YES** | code: AnvilFace (ARMING) GrindstoneButton (ARMING) |
| yellow_stained_glass_pane | no | code: AnvilFace GrindstoneButton |

**The fragments that showed ammo lines:** Vigor (`red_dye`), Keen (`flint`) and Ward (`iron_nugget`), and every fragment
whose icon does not resolve (`amethyst_shard`, `BuildMenu.fragmentMaterial`, line 309), with the picker's FRAGMENT
title (`BuildPickerMenu`, line 477). **Every other icon that showed them** (INFERRED from the table and the listener,
no client read): the Large Sparks enchant icon; the anvil's and the grindstone's face (READY, ARMING, REFUSED or
NOTHING_STRIPPED, EMPTY); a Settings toggle; a level in the Level menu; "Remove my Pylon"; an empty enchant column
(`EnchantMenu`, `GRAY_DYE`); the catalogue's rarity filter and every undiscovered catalogue entry
(`CatalogueMenu.undiscoveredDye`, line 57).

### T3. Every place the plugin builds an item that exists only as a menu icon — READ

- `P/menu/MenuIcons.icon`, `pane` and `filler`: the only `new ItemStack(` in code lines in `P/menu/` (a scan of all 58
  files; `RecipeProbe`'s one hit is javadoc). `close`, `back` and `placeholder` return `icon(...)`.
- Every other caller (140 call sites, in code lines, in 18 main files; `NexusCollisionNotice` among them)
  builds through those three. READ: a grep of `new ItemStack(` across `P/` finds no other icon constructor; the rest
  mint real items (weapons, armour, tools, shields, accessories, the modifier items, the Nexus, the stone, the waypoint
  marker, mining's paper) or are selftest fixtures.
- Stacks that are edited AFTER `icon(...)` keep the mark: `BuildPickerMenu`'s glint on the current option,
  `EquipmentMenu`'s `HIDE_ATTRIBUTES` on the armour label, `EnchantMenu`'s glint. READ: each is an `editMeta` on the
  returned stack, which leaves its persistent data as it was.
- **Not icons, and not marked** (K3): a minted item shown in a slot. `CatalogueMenu`'s discovered entry (a preview of the
  minted item with "Click for details" on top), `CraftingMenu`'s suggestion cells, `EquipmentMenu`'s worn armour and
  accessories (`worn.clone()`, `AccessoryItems.fromStore`), the vault's stored items, the anvil's upgraded preview.

### T4. Every reader of our namespace, and what a marked icon does there — READ

**Only two readers ask "any key of ours", and none walks the keys for anything else.** READ: a grep of `P/`, `C/` and
the storage module for `getKeys(`, a `PersistentDataContainer` emptiness test, `for (NamespacedKey`, a set or list built
from `keys.` fields, and `copyTo`/`serializeToBytes`. The only hit is `PlainItems.plain`; the wire-side twin is
`AmmoTooltipRewrite.plain`.

| reader | how it decides "ours" | what a marked icon does there |
|---|---|---|
| `AmmoTooltipRewrite.plain` (packet) | any key of ours | **not decorated. The fix.** |
| `PlainItems.isPlain`, called only by `SlingshotDraw` (the pick and the spend) | any key of ours | not fired. It reads the player's inventory, which no icon reaches (the rows below) |
| `ArrivalConverter` (convert on arrival) | `weaponId`, `shieldId`, `armorId`, `toolId` or `accessoryId` | nothing: the marker is none of the five |
| the vault (`NexusVaultMenu`) | stores `VaultCodec.encode` of its storage cells | nothing. `storageCells()` excludes the "Unreadable item" cells, whose BARRIER icon is the only icon in a storage cell; `inputSlots()` and `returnedSlots()` are built from it, and the save keeps an unreadable cell's stored bytes rather than encoding its icon |
| accessories (`EquipmentMenu`) | `accessoryId`; the menu `acceptsInput` nothing and `returnedSlots()` is empty | nothing. TAKE, SWAP and SHIFT_OUT hand over `equipment.getItem(...)`'s clone, never the screen stack |
| gear score (`keys.gearScore`), the anvil (`resolve`, by gear key), crafting (`CraftMatrixScreen.neverAnIngredient`: gear or the Nexus; `InventoryCraft` hands over `outcome.crafted()`) | a named key | nothing: the marker is not one of them |
| `MenuRouting` (take, swap, double-click gather) | `isSimilar` within `menu.inputSlots()` | nothing new: every icon already carries a display name, so `isSimilar` already differed from any real item |

**Verdict for K4: no reader treats a marked icon as gear, accepts it, mints from it, prices it or moves it.** The marker
is never saved: no menu inventory is persisted except the vault's storage cells, and they do not hold an icon (above).

### T1 TO T4: UNVERIFIED, AND WHAT WAS NOT READ

**UNVERIFIED:**
- **the look of an icon's tooltip in a client, before or after the fix.** No client was read; a boot is owed;
- text a client mod builds in code (T1);
- whether a code-column constant in T2 is used as an icon at every site that names it.

**Not read:** `VaultCodec.encode`'s body; `CraftMatrixScreen.neverAnIngredient`'s body; the lapis icon's
vanilla-added lines (moot once the lines proved to be ours).

---

## B1 TO B4. ALL 28 CLASS AND ELEMENT PAIRS

**Written 2026-12-11 for the seat's all-pairs build brief, on `build/a-all-pairs`.** Every line number below is as read
at `29bd8c90` (the base: `fix/a-icon-tooltips`, #530). The marks are this file's own (see its header). `P/` =
`paper/src/main/java/io/github/butterflysmp/rpg/paper/`, `C/` = `core/src/main/java/io/github/butterflysmp/rpg/core/`,
`S/` = `storage/src/main/java/io/github/butterflysmp/rpg/storage/`, `RES` = `paper/src/main/resources/`.

Ben, 2026-12-11: *"Summoner and more elements selectable in the build menu, even if they have place holders"* and *"I'd
like to start with opening all 28 pairs"*.

**How it was found.** The profile's class field is `archetypeId` (`S/PlayerProfile.java`; there is no `classId` on the
profile). Four greps over `*/src/main/java/*`: the calls `.archetypeId()` and `.elementId()`, the method references
`::archetypeId` and `::elementId`, and the literals `"mage"`, `"melee"`, `"ranger"` and `"summoner"`. Each pattern's
positive control is its own first hit (`P/build/Stones.java:72`; `P/menu/BuildMenu.java:149`;
`P/selftest/SelfTestStaging.java:417`). Hits on a `CellLoadout` or a `PoolDefinition`'s cell are not the profile's, and
are listed only where they decide something. The content and `config.yml` were grepped for a top-level key named after
a class or an element: four hits (`fights/dragon.yml` `mage:` is the fight's NPC; `mobs/knell.yml` and
`mobs/phalanx.yml` `fire:` are mob resistances; `world_damage.yml` `void:` is the void below the world). None of them
reads a profile.

### B1. Every reader of a profile's class id and element id — READ unless marked

| reader | what it does with the class / element | for a class or element it has no case for, today |
|---|---|---|
| `P/build/Stones.java:72, 79, 140, 144, 169, 173` | `pools.find(class, element)`, then the saved loadout for that cell | an empty `Optional`: no stone loadout (`C/build/PoolRegistry.java:89-94` returns empty for a blank or unknown cell). A default, no throw |
| `P/build/Stones.java:180-182` | the `BUILD unoffered` log line names the cell | prints it |
| `P/menu/BuildMenu.java:139` | `pool()`, the same `find` | empty: the loadout cells read "Choose a class and an element first." (`:210-214`) |
| `P/menu/BuildMenu.java:147-151`, `classLabel :196-198`, `elementLabel :200-204` | the Class and Element axis icons | class: `capitalised(id)` in white (`:444-446`), any string. Element: the element file's `display_name`, else the raw id in white |
| `P/menu/BuildPickerMenu.java:167-173` (`chooseClass`) | keeps the element only if the new class has a pool for it (`C/build/BuildRules.java:148-155`), else `none` | a default |
| `P/menu/BuildPickerMenu.java:176-180, 213-218, 273-274, 327-328` | the element pick carries the class; the ability, fragment and aspect picks find the cell's pool | no pool: "Choose a class and an element first." (`:216-218`). A refusal with a message, no throw |
| `P/menu/BuildPickerMenu.java:418-447` (`optionsFor`), `:451-454` | what each picker offers; which option is "Current" | class and element options come from the pools alone (B2) |
| `P/command/RpgCommand.java:2614`, `chosen :2655-2657` | `/rpg cast`'s Locked advice: "choose a class and an element" vs "not in your loadout" | compares with `none` only |
| `P/command/RpgCommand.java:1368`, `P/menu/NexusMenu.java:481` | passes the class to `AccessorySheet.lines` | → `AccessorySlots.contributes` (below) |
| `P/health/PlayerHealthSystem.java:207-208` | passes the class to `Accessories.contributions` | → `AccessorySlots.contributes` |
| `P/menu/EquipmentMenu.java:505` (`profileClass`), `:391, :453-492` | the class accessory slot: locked, wrong class, or OK | → `AccessorySlots.canEquip` |
| `C/accessory/AccessorySlots.java:55-57, 67-71, 89-100` | the class gate: `profileClass.equals(classToken(accessory class))`, exact string | **no case per class.** Any string that is not `none` or null is "has a class"; a class accessory contributes only when its token equals it. `C/weapon/WeaponClass.java:24` already has `SUMMONER`, so a summoner class accessory would gate correctly |
| `P/selftest/SelfTestDrivers.java:338-343` (`stageClass`), `:404-407`, `:1856-1857` | logs `found=`; the staged accessory verdict; a log string | prints it; `?` when no profile |
| `P/selftest/SelfTestSnapshot.java:186-187, 510` | captures the cell and restores it through `setCell` | any string |
| `S/PlayerProfile.java:400` | a null element reads as `none` | a default |
| `S/CellLoadout.java:39-40`, `S/PlayerBuild.java:58` | a saved cell loadout needs a non-blank class and element; `isFor` compares exactly | **refuses only a blank id**, never an unknown one |
| `C/build/CellKey.java:16-17` | the pool key needs a non-blank class and element | the same: blank only |

**Not a reader, but the one place a class name is refused (READ, `P/selftest/SelfTestStaging.java:417-418`):** a
selftest scenario's `class` step accepts only `melee`, `ranger`, `mage` or `none`, so a scenario cannot stage
`summoner`. It checks a scenario's typed argument before any profile is written, and reads no profile. No shipped
scenario stages a class this PR adds. **Not changed here** (the brief: no scenario is edited, and this is selftest code).
It is reported, not ruled.

**Per-class and per-element NUMBERS read off the profile: NONE.**

| number | keyed on | value per class |
|---|---|---|
| maximum mana | nothing: one constant, `P/RpgPlugin.java:142` `MAX_MANA = 100.0` | 100 for every class, and for none |
| level bonus | the level only: `C/progression/LevelBonus.java:44` has no class field | the same for every class |
| the class accessory's stats | the ACCESSORY's class, gated by an exact string compare (above) | no per-class number; a summoner accessory works as any other |
| class damage (`ClassDamageModifierItems`) | the WEAPON's class (`WeaponClass.fromName` at `P/weapon/ClassDamageModifierItems.java:122`), not the profile's | not read off the profile |
| an element's numbers | element files carry `display_name`, `damage_symbol` and optionally `applies_status` (fire: scorch, wither: withering). No number | — |

INFERRED from the greps above: no other main-source reader of a profile's class or element exists. **So the brief's C4
writes nothing: no per-class number lacks a summoner value, and no reader throws on an unknown class or element.** Every
unknown cell falls to "no pool", a safe default, and that is left as it is.

### B2. What the class and element pickers show — READ

`P/menu/BuildPickerMenu.java` `optionIcon :486-534`, `material :471-480`:

| part | class option | element option |
|---|---|---|
| icon | `NAME_TAG`, the same for every class (`:473`) | `GLOWSTONE_DUST`, the same for every element (`:474`) |
| name | `BuildMenu.capitalised(id)` in white (`:500`): the pool file's `class:` with its first letter capitalised | the element file's `display_name`, parsed as MiniMessage (`:501-503`); the raw id in white if no element file |
| lore | "Current" in green, or "Click to choose." in dark grey (`:523-525`); the current option glints (`:532`) | the same |
| what is offered | `BuildRules.classes(pools)` (`:421`): every class some pool names, sorted | `BuildRules.elementsFor(pools, class)` (`:422-423`): the elements with a pool for the class; for `none`, every pooled element |

**Neither option takes an icon, a name or a lore line from any per-class or per-element content of its own.** With no
change: **"summoner"** shows as a `NAME_TAG` named **"Summoner"** once a pool names it. Each of the seven elements shows
its own `display_name` (`RES/content/elements/*.yml`, all seven READ): `<red>Fire</red>`, `<white>Kinetic</white>`,
`<green>Nature</green>`, `<dark_green>Undead</dark_green>`, `<dark_purple>Void</dark_purple>`, `<aqua>Water</aqua>`,
`<dark_gray>Wither</dark_gray>`. The picker has 28 option slots (`P/menu/BuildMenuLayout.java:117-121`): four classes and
seven elements fit. **So the brief's C5 writes nothing.** Offered today: classes `[mage, melee, ranger]`; elements
`mage [fire]`, `melee [fire, undead]`, `ranger [fire]`, and `[fire, undead]` before a class is chosen.

### B3. Each aspect, its ability, and whether that ability is class-wide — READ

Class-wide means listed in a class file: `RES/content/builds/melee.yml` (`sunder`) and `ranger.yml` (`recall`). There is
no `mage.yml` and no `summoner.yml`.

| aspect | `target:` | class-wide? | offered by today |
|---|---|---|---|
| `cinder_wake` | `ember_step` | no | `mage_fire` |
| `keen_arc` | `active_placeholder_melee` | no | `melee_fire` |
| `lingering_sun` | `solar_grenade` | no | `mage_fire` |
| `restless_quake` | `ultimate_placeholder_melee` | no | `melee_fire` |
| `searing_lance` | `solar_lance` | no | `ranger_fire` |
| `thrash` | `sunder` | **yes (Melee)** | `melee_undead` only |
| `updraft` | `recall` | **yes (Ranger)** | `ranger_fire` |

So by the brief's C3 rule (class-wide AND offered by the class's Fire cell): **Ranger cells get `updraft`; Melee cells
get none** (Thrash is class-wide but the Fire Melee does not offer it); **Mage and Summoner cells get none.**

**Fragments, the C3 rule's other half.** Each Fire cell's list, and whether its file marks a fragment as one cell's only:
`mage_fire` and `melee_fire` the shared five, none marked. `ranger_fire` the five and `fragment_ember_cache`, none marked
(its comment cites ruling 27, a behaviour fragment on `recall`; it says nothing of one cell). The "this cell only" marks
are on `melee_undead.yml`'s two souls fragments, which no Fire cell offers. So Ranger cells get six, the rest five.
`fragment_ember_cache` targets `recall`, which every Ranger cell offers, so the loader's behaviour-fragment rule
(`P/content/PoolLoader.java:193-202`) passes. Its embers deal **fire** damage (8 in 4 blocks) in every Ranger cell,
whatever the cell's element: READ, `RES/content/fragments/fragment_ember_cache.yml`.

### B4. The rules a cell must meet to load — READ

`P/content/PoolLoader.java` unless marked. A file that breaks one is skipped by name (`:103-104`), and the skipped count
is warned (`:113-115`).

1. A file with `element:` is a cell; one without is a class file (`:82`), whose stem must equal its `class:` (`:123`),
   which carries only `class`, `actives` and `ultimates` (`:128-132`), offers at least one id (`C/build/ClassPool.java:25-27`),
   lists no id twice (`ClassPool :30, :33-34`), and names only defined abilities (`:134-137`).
2. `class:` and `element:` present and non-blank (`:151`, `C/build/CellKey.java:16-17`).
3. The class file's ids are merged AFTER the cell's own (`:158-159`); an id in both, in the same role, is refused
   (`ClassPool :52-55`).
4. A `default:` section (`:166`) whose `actives` names exactly two (`:168-171`) and which has an `ultimate` (`:172`).
5. Every id in the cell's OWN `ultimates` and `actives` is a defined ability (`:174-179`).
6. Every fragment is defined (`:185-189`).
7. A behaviour fragment's target is in the merged pool (`:192-202`).
8. Every aspect is defined and its target is in the merged pool (`:206-217`).
9. At least one ultimate and two actives, no id in both roles, no id twice in a list, the default's ultimate among the
   ultimates and its actives among the actives (`C/build/PoolDefinition.java:49-72`).
10. No two cells for one (class, element) (`C/build/PoolRegistry.java:83-86`).

After the pools: two aspects in one pool on the same target must be compatible (`P/content/AspectLoader.java:169-200`,
`checkAgainstPools`); and `ContentValidator.validatePools` WARNS, at boot, for a cell filed under an element no element
file defines (`P/content/ContentValidator.java:134-141`): a warning, not a refusal. `display_name` is optional and
defaults to `"<class> <element>"` (`:152`).

### B1 TO B4: UNVERIFIED, AND WHAT WAS NOT READ

**UNVERIFIED:** how any picker option, cell name or placeholder ability name looks in a client (no boot: the brief
forbids one); that a player can pick, save and cast every new cell on a server.

**Not read:** the bodies of `AccessoryLoreLines.sheetBlock` and `FragmentSheet.lines` beyond the class argument they
pass on; `ProfileService.setCell`'s body.

---

## E1 TO E4. UNBREAKING, AND WHERE AN ENCHANT REACHES AN ITEM

**Status:** written 2026-12-11 by CC from the seat's brief *"UNBREAKING ONLY WHERE THERE IS DURABILITY"*, on
`ench/a-unbreaking-durable`, and read BEFORE that branch changed anything. Every line number is as read at `cd0b569c`
(`build/a-all-pairs`, #531). Ben's words: *"Unbreaking shouldn't be available on magic weapons as they don't have
durability"*. `P/` = `paper/src/main/java/io/github/butterflysmp/rpg/paper/`, `C/` =
`core/src/main/java/io/github/butterflysmp/rpg/core/`, `RES` = `paper/src/main/resources/`. All reads by CC.

### E1. Every route by which an enchant reaches an item — READ

**Only one route OFFERS a candidate: the roll at acquisition.** Its candidates are decided by `EnchantRoll.roll`
(`C/enchant/EnchantRoll.java:361`), which draws each slot from `poolForSlot` (`:324`): the weapon pool (`:290`), the
unique pool (`:264`) or the normal pool (`:238`). **Each of the three asks `Requires.metBy` third, after the slot's own
filter and the class** (`:251`, `:276`, `:299`). It is reached only through `EnchantRollItems.rollOnAcquire`
(`P/weapon/EnchantRollItems.java:73`), whose `Has` is built by `EnchantRollItems.has` (`:240`), and it is called from
exactly three places (`git grep "rollOnAcquire("`, comments excluded):

| route | call site | decides candidates | asks `Requires` |
|---|---|---|---|
| `/rpg give` | `P/command/RpgCommand.java:1885` | the roll | yes |
| a craft (mint on craft) | `P/menu/InventoryCraft.java:320` | the roll | yes |
| a vanilla item converted on arrival, and (RULING P) an upgrade's arrival | `P/weapon/ArrivalConverter.java:32`, from `P/listener/RpgListeners.java:472` | the roll | yes |

Every other route moves, levels or removes what the roll already put there, and offers nothing new:

| route | what it does | where | asks `Requires` |
|---|---|---|---|
| the enchanting screen | unlocks, levels and activates EXISTING candidates; never adds one | `P/menu/EnchantMenu.java:758` writes the result of `withLevel`/`withActive` | no: it offers nothing the roll did not |
| the enchanting screen, an accessory | levels the accessory's OWN declared enchants (`GuaranteedEnchant`); no pool | `P/menu/AccessoryTable.java`; minted at `P/weapon/AccessoryItems.java:56` | no pool; no accessory declares Unbreaking (`grep -rn unbreaking RES/content/accessories`: 0) |
| the grindstone | sets every candidate's level to 0; the candidate list survives | `P/menu/GrindstoneMenu.java:371`, `C/enchant/GrindstoneRefund.stripped` (`:207`) | no: removes only |
| the anvil | moves gear score; reads and writes no enchant | `P/menu/AnvilMenu.java` (no `EnchantItems` call) | n/a |
| a smithing upgrade | re-mints the base as the result, CARRYING its enchant bytes | `RpgListeners.upgradeOf` (`:534`) to `WeaponItems`/`ToolItems`/`ArmorItems.upgrade`, `GearItems.carryInstanceData` (`P/weapon/GearItems.java:253`) | no: carries, offers nothing |
| a re-mint (join, `/rpg refresh`, every enchant write) | carries the raw enchant bytes | `GearItems.carryEnchants` (`:92`) | no: carries |
| a book | **no such route**: no enchanted-book item, and no vanilla enchant, anvil or grindstone event is handled (`grep` for `EnchantItemEvent`, `PrepareAnvilEvent`, `PrepareGrindstone`, `EnchantmentStorageMeta`, `addEnchant` in `P/`: 0). `ENCHANTED_BOOK` appears only as the table's icon fallback (`EnchantMenu.java:646`, `:652`) | — | n/a |
| `/rpg enchant candidate <slot> <id>` (dev) | adds ANY enchant by hand, `EnchantState.addCandidate` | `RpgCommand.java:2215` | **no, and stays so (U2): it sets an enchant by hand** |
| `/rpg enchant level`, `active`, `deactivate`, `clear` (dev) | edit what is there | `RpgCommand.java:2216-2218`, `:2144` | no, and stays so |
| `/rpg enchant pool`, `rollstats` (dev, read-only) | PRINT the pools the roll would draw, and tally rolls written nowhere | `RpgCommand.java:2101-2122`, `EnchantRollItems.normalPoolFor`/`uniquePoolFor`/`weaponPoolFor`/`rollStats` | yes: the same pools as the roll |

### E2. Every kind of item that can be offered Unbreaking today, and where `Has` is built — READ

Unbreaking is `class: universal` and declares no `requires:` (`RES/content/enchants/unbreaking.yml`), so before this
branch it is in the NORMAL pool of every class but one: `normalPoolFor` returns nothing for an accessory
(`EnchantRoll.java:243`, ruling A4), and `rollOnAcquire` returns before rolling one (`EnchantRollItems.java:80`).

| kind | offered Unbreaking today | `Has` built at |
|---|---|---|
| weapon (melee, ranger, mage, summoner) | yes, normal slots 2 and 3 | `EnchantRollItems.has` (`:240-244`): reload, quiver, wielder's hit and ride from the definition |
| armour | yes | `EnchantRollItems.has` (`:245`): `Has.NOTHING` |
| shield | yes | the same, `Has.NOTHING` |
| tool | yes (its whole normal pool) | the same, `Has.NOTHING` |
| accessory | **no** (A4) | not reached: `rollOnAcquire` returns at `:80` |

There is ONE place `Has` is built for the roll, and the dev pool reads and tally call the same `has` (`:132`, `:139`,
`:149`, `:166`). Before this branch, only a weapon could have any quantity: `Has.NOTHING`'s javadoc says so (`:224`).

### E3. Every shipped item that can be offered Unbreaking, and what U1 does to it — EXECUTED

**The read the repo uses for "has durability": `Material.getMaxDurability() > 0` on the item's own type** — the read of
`WeaponDurability.maxOf` (`P/weapon/WeaponDurability.java:43`), of `GearItems.carryWear` (`:112`) and of the boot's
craft-result predicate (`P/RpgPlugin.java:617`). `CraftItemType.getMaxDurability()` returns
`components().getOrDefault(DataComponents.MAX_DAMAGE, 0)` (READ: `javap -c` of `run/versions/26.3/paper-26.3.jar`). It
throws without a server, so the table below was taken from **vanilla 26.3's data reports** (`java
-DbundlerMainClass=net.minecraft.data.Main -jar run/cache/mojang_26.3.jar --reports`, run in the scratchpad, not a boot):
1658 items, 84 with a `max_damage`, matching the "84 durable materials on a booted server" `tools/iron.yml` records. The
per-material values are `ShippedDurability.MAX_DAMAGE` (paper test sources); the table is printed by
`UnbreakingDurabilityContentTest.everyDurableItemOffersUnbreaking_andNoOtherItemEver` (its `E3` lines).

**Slots to fill: 2**, the normal slots (`EnchantRoll.kindOf`: slots 2 and 3). Each normal slot draws from a FRESH copy of
the pool, and the shipped cascade's last tier is certain (`RES/content/enchant_candidates.yml`: `candidates: 1, chance:
1.0`), so any pool of 1 or more fills both. "now" is the normal pool before U1; "after" with Unbreaking gone.

**The fourteen that lose Unbreaking** (every one on a material with max durability 0):

| id | material | max | now | after | normal pool after |
|---|---|---|---|---|---|
| blast_fungus | red_mushroom | 0 | 2 | 1 | attunement |
| blaze_kings_staff | blaze_rod | 0 | 2 | 1 | attunement |
| blaze_lantern | lantern | 0 | 3 | 2 | empower, thick_skin |
| bone_club | bone | 0 | 2 | 1 | sharpness |
| bone_whistle | bone | 0 | 4 | 3 | empower, soul_bond, thick_skin |
| broken_bottle | glass_bottle | 0 | 2 | 1 | sharpness |
| crystal_shard_staff | amethyst_shard | 0 | 2 | 1 | attunement |
| cursed_emerald | emerald | 0 | 2 | 1 | attunement |
| flint_staff | stick | 0 | 2 | 1 | attunement |
| knell_beam | echo_shard | 0 | 2 | 1 | attunement |
| lapis_staff | breeze_rod | 0 | 2 | 1 | attunement |
| living_lantern | lantern | 0 | 2 | 1 | attunement |
| mini_golem_seeds | pumpkin_seeds | 0 | 3 | 2 | empower, thick_skin |
| slingshot | stick | 0 | 2 | 1 | power |

That is every mage weapon (eight: `UnbreakingDurabilityContentTest.everyMageWeaponLosesIt`) and the six the seat named.

**The eighty that keep it, unchanged** (every count "now" equals "after"):

| group | count | material, max | normal pool |
|---|---|---|---|
| swords: wooden, stone, copper, iron, golden, diamond, netherite; soul_knife | 8 | wooden_sword 59, stone_sword 131, copper_sword 190, iron_sword 250 (soul_knife too), golden_sword 32, diamond_sword 1561, netherite_sword 2031 | sharpness, unbreaking (2) |
| revenant_repeater | 1 | crossbow 465 | power, unbreaking (2) |
| bow, dragons_plume, short_bow, withered_shortbow | 4 | bow 384 | deft_hands, power, unbreaking (3) |
| shield | 1 | shield 336 | bulwark, thorns, unbreaking (3) |
| boltor, breacher, crossbow, dragons_breath, locust | 5 | crossbow 465 | deft_hands, extended_mag, power, unbreaking (4) |
| tools: wooden, stone, copper, iron, golden, diamond, netherite axe/hoe/pickaxe/shovel; shears | 29 | 59, 131, 190, 250, 32, 1561, 2031 by tier; shears 238 | unbreaking (1) |
| armour: leather, chainmail, copper, iron, golden, diamond, netherite, wither_rot (4 pieces each) | 32 | leather 55/80/75/65, chainmail 165/240/225/195, copper 121/176/165/143, iron 165/240/225/195, golden 77/112/105/91, diamond 363/528/495/429, netherite and wither_rot 407/592/555/481 (helmet/chest/legs/boots) | growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking (7) |

The six accessories (brawlers_gauntlet, fletchers_quiver, keen_charm, mending_charm, sages_scroll, ward_charm) are offered
nothing before or after (A4). 14 + 80 + 6 = 100, the shipped gear `UniqueSlotContentTest` counts.

**No pool reaches 0**, so no normal slot is left empty. **Eleven are left with ONE normal candidate**, so both normal
slots offer the same one (blast_fungus, blaze_kings_staff, bone_club, broken_bottle, crystal_shard_staff, cursed_emerald,
flint_staff, knell_beam, lapis_staff, living_lantern, slingshot); the 29 tools already ship that way, with Unbreaking.

### E4. What Unbreaking does today on an item with no durability that already carries it — READ

**Nothing.** All three wear paths return on a material with no durability BEFORE they read the Unbreaking level:
`WeaponDurability.wearOnce` returns at `if (max.isEmpty()) return;` (`P/weapon/WeaponDurability.java:125`) and reads
Unbreaking at `:150`; `ShieldDurability.applyWearOnBlock` returns at `:104` and reads it at `:109`; `ArmorDurability.applyWearOnHit`
`continue`s at `if (max.isEmpty())` (`:67`) before `:68`. `Durability.isBroken` and `clamp` are no-ops at a maximum of 0
(`C/weapon/Durability.java`). **What it still does is RENDER**: `EnchantEffectLine.bare`'s `DURABILITY` arm
(`P/weapon/EnchantEffectLine.java:104-105`) prints *"consumes durability on N% of uses"* with no durability check, so an
item that carries an active Unbreaking keeps showing that line. U4 leaves such items as they are.

### E1 TO E4: UNVERIFIED, AND WHAT WAS NOT READ

**UNVERIFIED:** that the running server's `getMaxDurability()` agrees with the vanilla reports for every shipped material
(no boot: the brief forbids one). Paper patches `max_damage` for no item that CC knows of, but that was not read.
**Not read:** `AccessoryItems.honoured`'s body.

---

## L1 TO L4. BEN'S BALANCE LIST: THE TOOLTIPS AS THEY RENDER, THE REFRESH, THE FLAIR LINES, THE CAST KEYS

**Status:** written 2026-12-12 by CC from the seat's brief *"BEN'S BALANCE LIST, FLAIR LINES, AND THE TOOLTIPS AS THEY
RENDER"*, on `bal/a-mage-and-lore`. Every read below was taken at `e940c30c` (`fix/b-weapon-cooldown-quiet`, #533), BEFORE
the branch changed anything. Citations name a class and a method or section, not a line. `P/` =
`paper/src/main/java/io/github/butterflysmp/rpg/paper/`, `C/` = `core/src/main/java/io/github/butterflysmp/rpg/core/`,
`RES` = `paper/src/main/resources/`. All reads by CC.

Ben, 2026-12-12, the two items this part is for (his numbering): *"13. Rework the ordering of item lore: Name, GS,
Element, Enchant 1, Enchant 2, Enchant 3, Enchant 4, space, Ability 1, space, Ability 2, space, Flair line, space, Rarity
& Class & Type"* and *"15. Healing Tome ability description doesn't match other abilities"*. Neither is built.

### L1. The tooltips as they render today — EXECUTED

**How.** A throwaway JUnit test in `paper`'s test classpath (written for this read, run once, never committed) called
the composers the mint itself calls, over the shipped content in `RES/content` loaded by the server's loaders, and
wrote each line's text and colour to a file. The composers, READ in each `*Items.applyLore`:

- a weapon: `WeaponLore.build(weapon, elements, loaded, capacity, score, ItemEnchantTermsReader.of(state, ...))`, then
  `EnchantLore.applied(base, EnchantLore.lines(state, enchants))` (`P/weapon/WeaponItems.applyLore`);
- armor: `ArmorItems.statLore`, then `EnchantLore.applied`; the shield: `ShieldItems.statLore`, then `EnchantLore.applied`;
  a tool: `ToolLore.build`, then `EnchantLore.applied`;
- an enchantable accessory: `AccessoryLore.build(accessory, state, enchants)`, the state through `AccessoryItems.honoured`;
- the NAME line, which is the item's display name and not a lore line: `WeaponItems.displayName(authored, rarity)`, which
  every kind's mint calls.

Colours are Adventure's named colours, resolved from each component; a line with two segments names both (`gray + red`
is a grey label and a red number). Nothing is italic unless it says so.

**CC'S CALLS in the fixture, each with its alternative:**

- **The gear score is stamped at 100**, so the "Gear Score" line shows and every number is the authored one. The
  alternative, no stamp, drops the line; a minted item carries a stamp, so 100 is the honest default.
- **"Every slot's enchant active at its highest level" is read as: for each of the four slots
  (`C/enchant/EnchantRoll`'s `SLOTS`), the FIRST enchant by id in that slot's pool (`EnchantRoll.poolForSlot`, as the roll
  draws it) that no earlier slot took, at its `max_level`, active.** Each block prints the four pools, so a different
  pick can be read off them. A slot whose pool is empty, or holds only an enchant an earlier slot took, stays empty: so
  the Lapis Staff shows three enchants and the Pickaxe one. The alternative, the enchant that moves the tooltip most, is
  a judgement per item, which this read avoided.
- **The three accessories cannot be "with no enchant active"**: each has its first enchant guaranteed at its
  `starts_at` (`AccessoryItems.honoured`), so their first rendering is AS MINTED, and their second has every declared
  enchant at its `max_level`.
- **Iron chestplate, iron pickaxe, the one shield, and the Mana Necklace** are the brief's "one iron armour piece", "one
  iron tool", "the shield" and "one accessory that is not a tome". The Mana Necklace is the one non-tome accessory with
  enchants of its own.

**UNVERIFIED:** anything the CLIENT adds below the lore (vanilla's durability or attribute lines). This read is of the
lore list the server writes, not of a screen.

**LAPIS STAFF, NO ENCHANT ACTIVE.**

```text
Lapis Staff   [green]   <- the item NAME, not a lore line
Kinetic   [white]
Gear Score: 100   [gray + aqua]
(blank)
Lapis Beam  Right-Click   [gold + yellow]
Right-click to fire a blue beam.   [gray]
Magic Damage: 21   [gray + red]
Cooldown: 1.0s | Mana Cost: 10   [dark gray]
(blank)
Cut lapis, bound in breeze-iron.   [gray, italic]
It does not travel. It arrives.   [gray, italic]
(blank)
Uncommon Magic Weapon   [green]
```

**LAPIS STAFF, EVERY SLOT ACTIVE AT ITS TOP LEVEL: lapis_crystal 3, kinetic_tremors 3, attunement 3.** Pools read for the four slots: slot 0: lapis_crystal, polished_scepter; slot 1: kinetic_tremors; slot 2: attunement; slot 3: attunement.

```text
Lapis Staff   [green]   <- the item NAME, not a lore line
Lapis Crystal III   [gray]
Kinetic Tremors III   [gray]
Attunement III   [gray]
(blank)
Kinetic   [white]
Gear Score: 100   [gray + aqua]
(blank)
Lapis Beam  Right-Click   [gold + yellow]
Right-click to fire a blue beam.   [gray]
Magic Damage: 24.15   [gray + red]
Cooldown: 1.0s | Mana Cost: 10   [dark gray]
(blank)
Lapis Crystal  Left-Click   [gold + yellow]
Throws a lapis crystal   [gray]
that floats where it lands.   [gray]
Magic Damage: 16.9   [gray + red]
Cooldown: 30.0s | Mana Cost: 30   [dark gray]
(blank)
Cut lapis, bound in breeze-iron.   [gray, italic]
It does not travel. It arrives.   [gray, italic]
(blank)
Uncommon Magic Weapon   [green]
```

**BONE CLUB, NO ENCHANT ACTIVE.**

```text
Bone Club   [white]   <- the item NAME, not a lore line
Kinetic   [white]
Gear Score: 100   [gray + aqua]
(blank)
Melee Damage: 44   [gray + red]
Attack Speed: 0.8   [gray + red]
(blank)
Fracture  Jump Attack   [gold + yellow]
A falling strike: +50% damage, and it hurls the target back.   [gray]
Melee Damage: 66   [gray + red]
Strength Cost: 10   [dark gray]
(blank)
Common Melee Weapon   [white]
```

**BONE CLUB, EVERY SLOT ACTIVE AT ITS TOP LEVEL: drumming_beat 3, kinetic_tremors 3, sharpness 3.** Pools read for the four slots: slot 0: drumming_beat; slot 1: kinetic_tremors; slot 2: sharpness; slot 3: sharpness.

```text
Bone Club   [white]   <- the item NAME, not a lore line
Drumming Beat III   [gray]
Kinetic Tremors III   [gray]
Sharpness III   [gray]
(blank)
Kinetic   [white]
Gear Score: 100   [gray + aqua]
(blank)
Melee Damage: 50.6   [gray + red]
Attack Speed: 0.8   [gray + red]
(blank)
Fracture  Jump Attack   [gold + yellow]
A falling strike: +50% damage, and it hurls the target back.   [gray]
Melee Damage: 75.9   [gray + red]
Strength Cost: 10   [dark gray]
(blank)
Common Melee Weapon   [white]
```

**BOW, NO ENCHANT ACTIVE.**

```text
Bow   [white]   <- the item NAME, not a lore line
Kinetic   [white]
Gear Score: 100   [gray + aqua]
(blank)
Ranged Damage: 14   [gray + red]
Draw Time: 1.0s   [gray + red]
(blank)
Common Ranged Weapon   [white]
```

**BOW, EVERY SLOT ACTIVE AT ITS TOP LEVEL: kinetic_tremors 3, deft_hands 3, power 3.** Pools read for the four slots: slot 0: (empty pool); slot 1: kinetic_tremors; slot 2: deft_hands, power, unbreaking; slot 3: deft_hands, power, unbreaking.

```text
Bow   [white]   <- the item NAME, not a lore line
Kinetic Tremors III   [gray]
Deft Hands III   [gray]
Power III   [gray]
(blank)
Kinetic   [white]
Gear Score: 100   [gray + aqua]
(blank)
Ranged Damage: 16.1   [gray + red]
Draw Time: 1.0s   [gray + red]
(blank)
Common Ranged Weapon   [white]
```

**SLINGSHOT, NO ENCHANT ACTIVE.**

```text
Slingshot   [white]   <- the item NAME, not a lore line
Kinetic   [white]
Gear Score: 100   [gray + aqua]
(blank)
Ranged Damage: 6   [gray + red]
Attack Speed: 0.6   [gray + red]
(blank)
Common Ranged Weapon   [white]
```

**SLINGSHOT, EVERY SLOT ACTIVE AT ITS TOP LEVEL: kinetic_tremors 3, power 3.** Pools read for the four slots: slot 0: (empty pool); slot 1: kinetic_tremors; slot 2: power; slot 3: power.

```text
Slingshot   [white]   <- the item NAME, not a lore line
Kinetic Tremors III   [gray]
Power III   [gray]
(blank)
Kinetic   [white]
Gear Score: 100   [gray + aqua]
(blank)
Ranged Damage: 6.9   [gray + red]
Attack Speed: 0.6   [gray + red]
(blank)
Common Ranged Weapon   [white]
```

**BONE WHISTLE, NO ENCHANT ACTIVE.**

```text
Bone Whistle   [white]   <- the item NAME, not a lore line
Kinetic   [white]
Gear Score: 100   [gray + aqua]
(blank)
Call the Wolf  Right-Click   [gold + yellow]
Summons a wolf: 160 health, 23 damage   [gray]
(x gear score / 100). Recast to replace it.   [gray]
Cooldown: 20.0s | Mana Cost: 40   [dark gray]
(blank)
Sic  Left-Click   [gold + yellow]
Sends your wolf at the mob you point at   [gray]
(up to 32 blocks).   [gray]
While riding it: your wolf bites in front of it.   [gray]
(blank)
Old bone, older loyalty.   [gray, italic]
(blank)
Common Summoner Weapon   [white]
```

**BONE WHISTLE, EVERY SLOT ACTIVE AT ITS TOP LEVEL: empower 3, soul_bond 3.** Pools read for the four slots: slot 0: (empty pool); slot 1: (empty pool); slot 2: empower, soul_bond, thick_skin; slot 3: empower, soul_bond, thick_skin.

```text
Bone Whistle   [white]   <- the item NAME, not a lore line
Empower III   [gray]
Soul Bond III   [gray]
(blank)
Kinetic   [white]
Gear Score: 100   [gray + aqua]
(blank)
Call the Wolf  Right-Click   [gold + yellow]
Summons a wolf: 160 health, 23 damage   [gray]
(x gear score / 100). Recast to replace it.   [gray]
Cooldown: 20.0s | Mana Cost: 40   [dark gray]
(blank)
Sic  Left-Click   [gold + yellow]
Sends your wolf at the mob you point at   [gray]
(up to 32 blocks).   [gray]
While riding it: your wolf bites in front of it.   [gray]
(blank)
Old bone, older loyalty.   [gray, italic]
(blank)
Common Summoner Weapon   [white]
```

**IRON CHESTPLATE, NO ENCHANT ACTIVE.**

```text
Iron Chestplate   [white]   <- the item NAME, not a lore line
Gear Score: 100   [gray + aqua]
Defense: 16   [gray + green]
(blank)
Set Bonus (4 pieces):   [gold]
+100 Max Health   [gray]
(blank)
Honest plate. It has no opinion about who wears it.   [gray, italic]
(blank)
Common Chestplate   [white]
```

**IRON CHESTPLATE, EVERY SLOT ACTIVE AT ITS TOP LEVEL: chronos 3, growth 3, mana_bank 3.** Pools read for the four slots: slot 0: chronos; slot 1: (empty pool); slot 2: growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking; slot 3: growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking.

```text
Iron Chestplate   [white]   <- the item NAME, not a lore line
Chronos III   [gray]
Growth III   [gray]
Mana Bank III   [gray]
(blank)
Gear Score: 100   [gray + aqua]
Defense: 16   [gray + green]
Health: +30   [gray + red]
Mana: +30   [gray + blue]
Cooldown Reduction: 30%   [gray + aqua]
(blank)
Set Bonus (4 pieces):   [gold]
+100 Max Health   [gray]
(blank)
Honest plate. It has no opinion about who wears it.   [gray, italic]
(blank)
Common Chestplate   [white]
```

**IRON PICKAXE, NO ENCHANT ACTIVE.**

```text
Iron Pickaxe   [white]   <- the item NAME, not a lore line
(blank)
Common Pickaxe   [white]
```

**IRON PICKAXE, EVERY SLOT ACTIVE AT ITS TOP LEVEL: unbreaking 3.** Pools read for the four slots: slot 0: (empty pool); slot 1: (empty pool); slot 2: unbreaking; slot 3: unbreaking.

```text
Iron Pickaxe   [white]   <- the item NAME, not a lore line
Unbreaking III   [gray]
(blank)
Common Pickaxe   [white]
```

**SHIELD, NO ENCHANT ACTIVE.**

```text
Shield   [white]   <- the item NAME, not a lore line
Gear Score: 100   [gray + aqua]
Damage Reduction: 35%   [gray + green]
(blank)
Plain oak, banded in iron.   [gray, italic]
It has stopped worse than you are about to meet.   [gray, italic]
(blank)
Common Shield   [white]
```

**SHIELD, EVERY SLOT ACTIVE AT ITS TOP LEVEL: bulwark 3, thorns 3.** Pools read for the four slots: slot 0: (empty pool); slot 1: (empty pool); slot 2: bulwark, thorns, unbreaking; slot 3: bulwark, thorns, unbreaking.

```text
Shield   [white]   <- the item NAME, not a lore line
Bulwark III   [gray]
Thorns III   [gray]
(blank)
Gear Score: 100   [gray + aqua]
Damage Reduction: 50%   [gray + green]
(blank)
Plain oak, banded in iron.   [gray, italic]
It has stopped worse than you are about to meet.   [gray, italic]
(blank)
Common Shield   [white]
```

**HEALING TOME, AS MINTED (its declared enchants at their starts_at): radiant_pulse 1.**

```text
Healing Tome   [blue]   <- the item NAME, not a lore line
Radiant Pulse I   [gray]
(blank)
Heals allies within 8 blocks for 10 every 12s   [gold]
Mage class accessory   [gray]
(blank)
Rare Accessory   [blue]
```

**HEALING TOME, EVERY SLOT ACTIVE AT ITS TOP LEVEL: radiant_pulse 3, pulsar 3, overflow 3, refund 3.**

```text
Healing Tome   [blue]   <- the item NAME, not a lore line
Radiant Pulse III   [gray]
Pulsar III   [gray]
Overflow III   [gray]
Refund III   [gray]
(blank)
Heals allies within 8 blocks for 45 every 9s   [gold]
and heals you for 60   [gold]
-3s Radiant Pulse cooldown   [gold]
+15 Radiant Pulse healing   [gold]
+15 Radiant Pulse self-heal   [gold]
Mage class accessory   [gray]
(blank)
Rare Accessory   [blue]
```

**BLINK TOME, AS MINTED (its declared enchants at their starts_at): blink 1.**

```text
Blink Tome   [blue]   <- the item NAME, not a lore line
Blink I   [gray]
(blank)
When a hostile mob targeting you comes within 5 blocks,   [gold]
you teleport up to 16 blocks to safety and turn invisible for 6s.   [gold]
Casting or attacking ends the invisibility.   [gold]
1 charge, back 60s after use   [gold]
Mage class accessory   [gray]
(blank)
Rare Accessory   [blue]
```

**BLINK TOME, EVERY SLOT ACTIVE AT ITS TOP LEVEL: blink 3, mirage 3, blink_range 3.**

```text
Blink Tome   [blue]   <- the item NAME, not a lore line
Blink III   [gray]
Mirage III   [gray]
Displacement III   [gray]
(blank)
When a hostile mob targeting you comes within 5 blocks,   [gold]
you teleport up to 28 blocks to safety and turn invisible for 12s.   [gold]
Casting or attacking ends the invisibility.   [gold]
3 charges, each back 60s after use   [gold]
+6s Blink invisibility   [gold]
+12 blocks Blink range   [gold]
Mage class accessory   [gray]
(blank)
Rare Accessory   [blue]
```

**MANA NECKLACE, AS MINTED (its declared enchants at their starts_at): mana_bank 1.**

```text
Mana Necklace   [white]   <- the item NAME, not a lore line
Mana Bank I   [gray]
(blank)
Mana: +10   [gray + blue]
Universal accessory   [gray]
(blank)
A deep blue stone on a fine chain.   [gray, italic]
It holds what you spend.   [gray, italic]
(blank)
Common Accessory   [white]
```

**MANA NECKLACE, EVERY SLOT ACTIVE AT ITS TOP LEVEL: mana_bank 3, mana_battery 3.**

```text
Mana Necklace   [white]   <- the item NAME, not a lore line
Mana Bank III   [gray]
Mana Battery III   [gray]
(blank)
Mana: +30   [gray + blue]
Mana Regen: +3/5s   [gray + blue]
Universal accessory   [gray]
(blank)
A deep blue stone on a fine chain.   [gray, italic]
It holds what you spend.   [gray, italic]
(blank)
Common Accessory   [white]
```

**What `bal/a-mage-and-lore` moves in the twenty-two renderings above** (the same fixture, run again on the branch and
diffed against these; EXECUTED): the cast key's two spaces become one on every ability header (Lapis Beam, Lapis
Crystal, Fracture, Call the Wolf, Sic); the Lapis Staff's damage line reads 34 (24.15 becomes 39.1 under Attunement III),
its cadence line "Cooldown: 1.2s | Mana Cost: 8", and its two flair lines and their blank are gone; the Lapis Crystal
block's damage under Attunement III reads 27.37 (was 16.9), because the orb strikes for a share of the staff's own beam.
Nothing else in the twenty-two moves. The enchant lines ("Attunement III") never carried "x1.15": that text is in the
enchant table's cell and in `/rpg enchant`'s replies (L4 lists the table cell's builder), not in an item's lore.

### L2. When an item a player already holds shows a changed number or line — READ

**The damage, the mana and the cooldown change at the first press after the server boots the new build, on every Lapis
Staff, whatever its tooltip says.** An item carries no ability number. A press resolves the held item's weapon id
through the `WeaponRegistry` loaded at boot (`P/weapon/WeaponFire`, the held-weapon lookup at the top of the fire path:
`WeaponItems.heldWeaponId`, then `weapons::find`), and fires that definition's ability.

**The new content reaches a live server's folder at the first enable of the new jar**, if `content.follow-jar` is on.
Off a dev server it defaults ON (`P/content/ContentFollowJar`, class javadoc and `KEY`; `RES/config.yml`'s comment under
`content:`): when the jar's build id differs from the one in `content/.shipped`, every shipped content file is written
over, before any loader reads, and one line is logged: `CONTENT follow-jar from=<old> to=<new> written=<n> removed=<m>
kept=<k>`. **UNVERIFIED:** whether Ben's server's `config.yml` sets `follow-jar: false`. If it does, the old files stay
and NOTHING in B1 or B4 reaches the game.

**The tooltip is text stored on the item, and it is rewritten only when something re-renders it.** The paths, READ:

- **joining the server**: `P/listener/RpgListeners.onJoin` calls `GearRefresher.refresh` first, which re-mints every item
  of ours in the player's inventory (`getContents()`, by slot) from the definitions loaded at boot;
- **`/rpg refresh`**, the same call, behind `Permissions.ADMIN` (the `rpg` command's root `requires`);
- **any re-mint or lore refresh**: the enchant table (`EnchantMenu`), the anvil (`AnvilMenu`), the grindstone
  (`GrindstoneMenu`), the roll at acquisition (`EnchantRollItems`), the score stamp (`GearScoreItems`), and a shot from a
  weapon that keeps its rounds on the item (`QuiverItems.setLoaded`; the Lapis Staff keeps none).

**Not at a press, and never for an item that is not carried.** A Lapis Staff in a chest, an ender chest or the vault
keeps its old tooltip until it is in the inventory at a join, or a refresh. An equipped accessory is not rebuilt by the
join (`GearRefresher`'s comment on the fifth kind).

**So, for Ben's friends' Lapis Staffs after this update** (a restart is a rejoin for everyone online): one in the
inventory reads, from the moment they are back, `Lapis Beam Right-Click`, `Magic Damage: 34` (at score 100; the score
scales it), `Cooldown: 1.2s | Mana Cost: 8`, and no flair lines. One kept in a chest reads the OLD lines (21, 1.0s, 10,
the flair) until it is carried at a join, and deals 34 from its first press anyway. **The enchant table shows the new
"+15% damage" line at once**, because its cells are built each time it opens (`EnchantMenu`'s candidate cell,
`EnchantEffectLine.bare`).

### L3. Every flair line in content (`flavor:`) — READ

33 `flavor:` keys in 33 files (`grep -rn '^\s*flavor:'` over `RES/content`; the control is its first hit,
`accessories/brawlers_gauntlet.yml`). **Who wrote it** is what the file's own comments say: a mark on or above the key,
or the file's header naming the flavor. **Unmarked** means no comment in the file attributes it.

| file | the line(s) | who, by the file's comments |
|---|---|---|
| `accessories/brawlers_gauntlet.yml` | "Heavy on the hand, heavier on the mind." | unmarked (a dev item, slated for deletion) |
| `accessories/clump_of_gold.yml` | "A lump of gold still in its rock." / "Piglins know their own." | SEAT PLACEHOLDER 2026-11-30 ("CC's words") |
| `accessories/fletchers_quiver.yml` | "Fletched for the draw, not the march." | unmarked (dev item) |
| `accessories/keen_charm.yml` | "It finds the gap for you." | unmarked (dev item) |
| `accessories/mana_necklace.yml` | "A deep blue stone on a fine chain." / "It holds what you spend." | SEAT PLACEHOLDER 2026-11-30 |
| `accessories/mending_charm.yml` | "Slow, and never stops." | unmarked (dev item) |
| `accessories/sages_scroll.yml` | "The margins are full of someone else's corrections." | unmarked (dev item) |
| `accessories/ward_charm.yml` | "A little of the blow goes elsewhere." | unmarked (dev item) |
| `armor/chainmail.yml` | "Ten thousand rings, and every one of them someone's afternoon." | unmarked |
| `armor/copper.yml` | "It greens where it is not worn." | SEAT PLACEHOLDER 2026-11-25 |
| `armor/diamond.yml` | "Cut from a single lattice, and cold to the touch." | unmarked |
| `armor/golden.yml` | "It buys goodwill from things that cannot spend it." | unmarked |
| `armor/iron.yml` | "Honest plate. It has no opinion about who wears it." | unmarked |
| `armor/leather.yml` | "Better than nothing, and it knows it." | unmarked |
| `armor/netherite.yml` | "Salvaged from something that did not survive the fall." | unmarked |
| `armor/wither_rot.yml` | "It does not glow. It spreads." | SEAT PLACEHOLDER 2026-12-03 |
| `shields/shield.yml` | "Plain oak, banded in iron." / "It has stopped worse than you are about to meet." | unmarked |
| `weapons/blast_fungus.yml` | "It grew in the crimson dark," / "and it does not like being picked." | SEAT PLACEHOLDER 2026-11-26. **REMOVED by B4** |
| `weapons/blaze_kings_staff.yml` | "The Blaze King kept it lit." / "It has not gone out since." | unmarked |
| `weapons/blaze_lantern.yml` | "Something small and bright keeps watch inside." | SEAT PLACEHOLDER 2026-12-01 |
| `weapons/boltor.yml` | "Eight bolts, then three seconds" / "of being a person holding a crossbow." | unmarked |
| `weapons/bone_whistle.yml` | "Old bone, older loyalty." | SEAT PLACEHOLDER (undated on the line; the header's placeholders are the Summoner slice's, Ben 2026-11-24) |
| `weapons/breacher.yml` | "Iron, gunpowder, string," / "and whatever was lying around." | SEAT PLACEHOLDER 2026-11-22 |
| `weapons/cursed_emerald.yml` | "Nine facets, and every one of them looking back." / "It asks for a moment before it answers." | unmarked. **REMOVED by B4** |
| `weapons/dragons_breath.yml` | "It does not pick a target." / "It picks a direction." | unmarked (its comments give the rule it follows, not an author) |
| `weapons/dragons_plume.yml` | "Patience is the only string it answers to;" / "what it cannot see, it lets pass." | unmarked (as `dragons_breath`) |
| `weapons/flint_staff.yml` | "Early magicians learned you could" / "create fire by striking flint with mana." | **BEN**, 2026-11-26, his words; the line break is a SEAT PLACEHOLDER 2026-11-26 |
| `weapons/lapis_staff.yml` | "Cut lapis, bound in breeze-iron." / "It does not travel. It arrives." | unmarked. **REMOVED by B4** |
| `weapons/locust.yml` | "A swarm keeps no count" / "and asks nothing of the season." | unmarked (its comments give the rule, not an author) |
| `weapons/mini_golem_seeds.yml` | "Plant iron, reap a guardian." | SEAT PLACEHOLDER 2026-12-01 |
| `weapons/revenant_repeater.yml` | "It holds no bolts." / "It fires what it has kept." | SEAT PLACEHOLDER 2026-11-29 |
| `weapons/short_bow.yml` | "Short to draw." / "Shorter to answer." | unmarked |
| `weapons/soul_knife.yml` | "Thin, cold, and patient." / "What it cuts, it keeps." | SEAT PLACEHOLDER 2026-11-28 |

**Totals:** BEN 1, SEAT PLACEHOLDER 11, unmarked 21. **CC's read on `flint_staff`:** its comment block quotes three
wordings in turn (2026-11-23, 2026-11-24, 2026-11-26); the shipped one is the last, and #316's squash body
(`037e8c74`) records it as Ben's. No loader REQUIRES a flavor: each reads `getStringList("flavor")` (an absent key is an
empty list) and warns only on a scalar (`WeaponLoader`, `ShieldLoader`, `ArmorLoader`, `ToolLoader`, `AccessoryLoader`),
and `GearLore.appendFlavor` adds nothing, not even its blank, for an empty list.

### L4. Every place a tooltip puts an ability's name beside its cast key — READ

Found by grepping main sources for `inputLabel` (both of them: `C/weapon/WeaponLoreLines.inputLabel` and
`P/menu/BuildMenuLayout.inputLabel`) and for a literal `"  " +`; each control is its own first hit.

| where | what it builds | the separator | B3 |
|---|---|---|---|
| `P/weapon/WeaponLore`, the ability block (every weapon's tooltip, and every granted trigger's, e.g. Lapis Crystal) | name (gold), then the cast key (yellow): "Lapis Beam  Right-Click" | **two spaces**, at the head of the yellow segment | **changed to one** |
| `P/weapon/EnchantEffectLine`, the `GRANT_TRIGGER` arm (the enchant table's cell and `/rpg enchant`'s reply) | key first: "grants Left-Click: Lapis Crystal (...)" | colon and one space | unchanged |
| `P/menu/BuildMenu.loadoutIcon` (the build menu's loadout cell NAME) | key first: "Left: <ability>" | colon and one space | unchanged |
| `P/menu/BuildPickerMenu` (a CHAT line on saving, not a tooltip) | "Saved: Left = <ability>" | " = " | unchanged, listed for completeness |

**No accessory puts a cast key in its tooltip** (`grep Click` over `P/accessory`, `C/accessory` and `RES/content/accessories`
finds none): the tomes' lines are effect sentences (`AccessoryEnchantLines.itemLines`), with no name-and-key header.

### L1 TO L4: UNVERIFIED, AND WHAT WAS NOT READ

**UNVERIFIED:** Ben's server's `content.follow-jar` setting (L2); what the client draws below the lore (L1); Paper's
`PlayerInventory.getContents()` (whether it includes the armour and off-hand slots; not read from the jar). **Not read:**
the bodies of the anvil, grindstone and roll refresh paths beyond their calls to `GearItems.remint` or `refreshLore`.

## N1 TO N4. A PUNCH: WHAT HITTING A MOB DOES TODAY, BY WHAT IS IN THE HAND (READS ONLY, NOTHING BUILT)

Ben, 2026-12-12: *"5. Punching doesn't do damage"*. The seat's brief of 2026-12-12, PART 3: reads only, and a player's
base attack stays 0. Read at `d78b2cd2` (`bal/a-mage-and-lore`); every line number is at that head. Paths: `P/` is
`paper/src/main/java/io/github/butterflysmp/rpg/paper/`, `C/` is `core/src/main/java/io/github/butterflysmp/rpg/core/`.
Each statement is marked **READ** (the code that does it was read), **INFERRED** (follows from code read, not seen
directly) or **UNVERIFIED**.

**IN PLAIN WORDS, FOR BEN.** A punch deals none of our damage, and that is by design: since the damage system's first
plan (2026-07-29) only a weapon of ours deals melee damage, and an empty hand was meant to do nothing. What the player
still gets from a punch is vanilla's show: the mob flashes red, makes its hurt sound and is knocked back. That is why it
looks like a hit that "doesn't do damage". The same is true of hitting with a tool of ours (a pickaxe, an axe), dirt, a
stick, or anything else that is not a melee weapon of ours. A staff or a bow of ours does even less: vanilla does not
count the swing as an attack at all, so there is no flash and no knockback. A vanilla sword turns into ours when it
reaches the player, so it does deal damage. A vanilla axe does not turn into anything and behaves like a punch. A punch
also uses up the player's half-second hit window on that mob (see N3).

### N1. What happens today, by what the player holds — READ unless marked

**The shared path, for every melee hit on a mob** (`P/listener/RpgListeners.java` `onPlayerMeleeAttack`, 3492-3538,
HIGH priority, ignoreCancelled). READ:

- Guards: the damager is a Player (3494); the victim is a LivingEntity (3495) and not a Player (3496); not a summon
  (`refusedForPlayer`, 3497); the cause is `ENTITY_ATTACK` (3498).
- A broken weapon of ours: the event is cancelled (3503-3506). Scoped by `weapon_id`, so nothing else is cancelled.
- Every other hit, a punch included: `event.setDamage(TOKEN_DAMAGE)` (3515; `TOKEN_DAMAGE = 0.01` at 172), and the mob
  is floored so the token cannot kill it (3516). The swing is consumed (3521) and HIS 10-tick window on this victim is
  claimed (3523; `P/weapon/MeleeHits.java`). `MeleeFlash.showInsideVanillaWindow` runs (3526).
- Then `P/weapon/WeaponFire.java` `landVanillaMelee` (414-489). Its first gate: the held weapon id, its definition, and
  `vanillaMeleeTrigger`; `if (trigger.isEmpty()) return Optional.empty();` (417-420). `vanillaMeleeTrigger` is a
  trigger whose payload is a basic attack cast as `CastSpec.Melee` (`C/weapon/WeaponDefinition.java` 715-720). Every
  item below with no such trigger stops at 420, and no damage of ours is dealt.
- Knockback: `onCombatKnockback` lets the push stand when this attacker's claim landed this tick
  (`RpgListeners.java` 4376-4388). The claim at 3523 comes before the weapon gate, so a hit that deals nothing still
  pushes. INFERRED.
- Damage numbers come only through `applyDamage`, from `C/ability/effect/EffectApplier.java` 229-238, which a hit
  stopped at `WeaponFire.java:420` never reaches. So no number. INFERRED.

| in hand | vanilla raises the event? | our custom damage | what he sees and hears |
|---|---|---|---|
| **(a) empty hand** | yes: a player's base vanilla `attack_damage` is 1.0 (N2), and nothing of ours changes it on the player (the only writers are items, `P/weapon/WeaponItems.java` 141-155) | **0**: token 0.01, then 420 returns | vanilla swing, the mob's red flash and hurt sound, knockback; no number; no sweep (vanilla sweeps only with swords, and the sweep rider cancels a player sweep with no declared fraction, `RpgListeners.java` 3401-3408) |
| **(b) a staff of ours** (`flint_staff`) | **no**: no `attack_damage` key, so 0.0 (`P/content/WeaponLoader.java` 316); not vanilla-driven melee, so the mint adds -1.0 (`WeaponItems.java` 99-100, 149-154): vanilla's total is 0, and vanilla skips its attack (`WeaponItems.java` 70-72; the preserved measurement on `ironblade` (deleted 2026-11), `P/adapter/BukkitCombatant.java` 221-226) | 0 | the swing only: no flash, no knockback, no number |
| **(c) a bow of ours** (`bow.yml`, `attack_damage: 14`) | **no**: its only trigger is `draw` (projectile), so no melee trigger and the same -1.0 | 0 (the 14, scaled by gear score, reaches the ATTACK_DAMAGE stat through `P/weapon/WeaponAttackItems.java` 53-55, which only the arrow's `weapon_damage` reads) | as (b) |
| **(d) a tool of ours** (a pickaxe; an axe is a tool of ours, `content/tools/iron.yml` 55-56, `kind: axe`) | yes: `ToolItems.mint` pins no attribute (`P/weapon/ToolItems.java` 25-37, 60-71), so the tool's vanilla damage is positive. INFERRED | 0: a tool carries `tool_id`, not `weapon_id`, so 420 returns | as (a). Tool wear on the hit: UNVERIFIED |
| **(e) dirt, a stick** (untagged) | yes, at 1.0 | 0 | as (a). INFERRED |
| **(f) a vanilla sword** | converted on arrival: a sword's `craft_result` claims its material (`C/weapon/ArrivalClaims.java` 10-25; `iron_sword.yml` 20) and `P/weapon/ArrivalConverter.convert` mints it (28-35) | the converted sword deals ours (`iron_sword`: `attack_damage: 23`) | ours, with a number |
| **(f) a vanilla axe** | not claimed on arrival: only weapons claim by `craft_result`; a tool claims by a craft or as an upgrade's result (`ArrivalClaims.java` 24-30). INFERRED | 0 | as (a) |

Whether an unconverted vanilla sword can still reach a hand by some route that skips the arrival hook: UNVERIFIED. If
one does, it is (a): the broken-weapon gate is scoped by `weapon_id` and leaves it alone (3502).

**A vanilla Strength potion** lifts (b) and (c) above 0, so the event fires and they get (a)'s outcome. UNVERIFIED (read
from vanilla's attribute arithmetic, not from the jar).

### N2. Vanilla's bare-hand attack damage, and what it becomes at this game's scale

- **1.0.** READ, 2026-12-12, with javap on the pinned `run/versions/26.3/paper-26.3.jar`:
  `net.minecraft.world.entity.player.Player.createAttributes()` does `add(Attributes.ATTACK_DAMAGE, dconst_1)`.
- **The scale rule the mobs' health uses:** `C/mob/MobScaling.java` 28-29, `VANILLA_FACTOR = 5.0`, *"M1: players are 5x
  vanilla health, so every vanilla mob is too."* READ. A hostile mob's health is also multiplied by its gear score over
  100 (`MobScaling.java` 48-50, 71-79). READ by the agent, not re-read.
- **At that rule:** 1.0 x 5.0 = **5.0**, which is the same share of a scaled mob's health that 1.0 is of a vanilla mob's.
  A plain multiply, stated, not executed. Whether a punch should then also scale with a mob's or a player's gear score is
  a design question, not a read.

### N3. If a player's attack with no melee weapon of ours were a number N: what would touch it, as the code stands

Every item below sits past `WeaponFire.java:420`, so today none is reached by a punch at all. The column answers: if a
punch DID deal N, would this then apply without a change?

| thing | would it apply? | the guard |
|---|---|---|
| level bonus | NO | `C/combat/Caster.java` 113-115 returns it only when `weaponHit` is set, and `withWeaponHit` is set only from a held weapon's melee trigger (`C/ability/CastExecutor.java` 636). READ |
| a class damage bonus (a ring's "+N <Class> Damage") | NO | `C/weapon/ClassDamageModifiers.java` 53 returns nothing when the held class is null, and `P/.../ClassDamageModifierItems.java` 91-96 passes null with nothing of ours held. READ |
| an accessory's flat or percent damage | NO SUCH SOURCE | the attack stat is fed only by `WeaponAttackItems` (`P/health/PlayerHealthSystem.java` 422-423); `C/accessory/AccessoryStat.java` 20-23 excludes attack damage from accessories BY DESIGN: *"A flat accessory bonus would make an unarmed punch deal damage."* READ |
| a crit | NO | the crit chance stat exists without a weapon (`PlayerHealthSystem.java` 452-458), but the crit is applied only in `EffectApplier`'s arms (225-228). Vanilla's own x1.5 lands on the 0.01 token (`RpgListeners.java` 3531-3533). READ / INFERRED |
| Strength and the jump attack | NO | `JumpAttack.decide` is past 420 (`WeaponFire.java` 423-437); our Strength is earned only while holding a `class: melee` weapon (`P/weapon/StrengthStamps.java` 47-50); a vanilla Strength potion only raises vanilla's number, which the token replaces (3515). READ / INFERRED |
| the per-attacker melee window | **YES, already today** | the claim at `RpgListeners.java` 3523 is before the weapon gate, so a punch spends his 10-tick window on that mob: a sword drawn and swung inside it is refused. READ / INFERRED |
| a damage enchant | NO | `P/weapon/DamageEnchantItems.java` 73-78 returns an empty map with no weapon of ours held. READ |
| gear score | NO | applied only in `WeaponAttackItems.desiredAttackModifiers`, behind the held-weapon filter (45-55). READ |
| the PvP path | NOT OURS | our rider returns for a player victim (3496) and `P/health/VanillaDamagePolicy.java` 146 passes `ENTITY_ATTACK` through, so vanilla's 1.0 lands on vanilla health (`P/party/AllyGuard.java` 11-13; allies refused there). READ. Whether our custom health then moves: UNVERIFIED |
| a summon rider's left click (the Bone Whistle wolf) | the bite only with the whistle held | the bite is the `direct_summon` path with the whistle in hand (`P/summon/SummonRides.java` 180-205; `P/summon/SummonService.java` 132). Nothing cancels the vanilla attack while he rides (the only `PrePlayerAttackEntityEvent` handlers are `RpgListeners.java` 1343, 3312, 3317), so a bare-handed rider's swing is (a). READ / INFERRED |

**Guards that exist ONLY because unarmed is 0 today** (READ):

- `C/combat/stat/CombatantStats.java` 43-46, `register`: *"Players base attack at 0 -- weapon-only melee ... so an
  unarmed player deals nothing."*
- `C/weapon/ClassDamageModifiers.java` 53, the null-held-class return.
- `C/ability/effect/EffectApplier.java` 219-229, the `amount > 0` gate in the basic-attack arm.
- `C/accessory/AccessoryStat.java` 20-23, the attack-damage exclusion.
- `P/hud/StatsSheetProjection.java` 112-118, the `holdingWeapon` gate on the stats sheet's level damage.
- `P/weapon/DamageEnchantItems.java` 78, the empty-hand return.

Not unarmed-only: `WeaponFire.java:420` also stops staves, bows and tools, and the sweep rider's fail-closed
(`RpgListeners.java` 3406) covers every item with no declared fraction.

### N4. Where "weapon-only melee, unarmed deals nothing" is recorded as a ruling — READ

- **The decision record:** `docs/HANDOFF-damage-system.md` 114: *"Weapon-only melee decided (unarmed does nothing;
  kits always grant weapons; reversible later if weaponless states matter)."* It names no ruler. Line 209 of the same
  file credits the instinct to the user: *"The user's own instincts are often right and worth backing (weapon-only
  melee, ..."*. The text landed in `785ff079` ("docs: import HANDOFF + PLAN planning docs"), dated 2026-07-29, at
  line 114 of the root `HANDOFF-damage-system.md`; moved to `docs/` by `cd790dcc` (2026-11-06).
- **Restated, none naming Ben or the seat as the ruler:** `docs/plans/PLAN-attack-damage-stat.md` 41, 64 (*"Weapon-only
  melee holds: base 0 means unarmed deals nothing"*); `docs/plans/PLAN-accessories.md` 381;
  `docs/plans/PLAN-level-bonuses.md` 95, 314; `docs/NEXT.md` 7243-7245 (*"Unarmed still deals nothing, and now
  STRUCTURALLY"*); code comments at `CombatantStats.java` 44, `C/combat/stat/HealthState.java` 279, `EffectApplier.java`
  219-222, `ClassDamageModifiers.java` 43-46, `P/weapon/WeaponAttackItems.java` 24-25, `AccessoryStat.java` 20.
- **Not in** `CLAUDE.md` or `.claude/rules/`: no hit there for unarmed, bare hand or fist.
- **So whose ruling it was is UNVERIFIED beyond "the user" of 2026-07-29**, which on this repo is Ben's seat at the
  time; the record does not say Ben in words.
- An open question beside it: `docs/accounts/rideable-summons-reads.md` 776-785 (G3) offered options for a left click
  from the saddle, one of them cancelling the rider's own attack; the build took the whistle-only bite, so a fist from
  the saddle is not cancelled.

### N1 TO N4: HOW THIS WAS READ, AND WHAT WAS NOT

**Instrument:** a read-only agent traced N1 to N4 at `d78b2cd2`; CC re-read these lines itself before recording them:
`RpgListeners.java` 172 and 3492-3527, `WeaponFire.java` 414-421, `HANDOFF-damage-system.md` 112-115 and 209 with
`785ff079`'s copy, `CombatantStats.java` 41-47, `MobScaling.java` 26-30, `AccessoryStat.java` 18-24, and the jar's
`Player.createAttributes`. Every other line number above is the agent's reading, not re-read.

**UNVERIFIED:** a tool's wear on a punch-style hit; any route by which an unconverted vanilla sword reaches a hand; a
vanilla Strength potion's effect on (b) and (c); whether our custom health moves on a PvP punch. **Not read:** the
client (what the player hears is inferred from vanilla raising or not raising the event).

## S1 TO S7 AND X1 TO X5. A SLINGSHOT WHOSE MATERIAL IS A BOW, AND PIERCING (READS ONLY, NOTHING BUILT)

*From the seat's brief of 2026-12-12 (the Ranger rebalance and the gilded weapons, PART 2). Ben: "One change i'd like to
make is slingshots having durability. This would just be changing the slingshot material to a bow the whole time. Let me
know if there are any drawbacks to this", and "Gilded & Regular Crossbow (Weapon Slot) : Piercing - Pierces 1/2/3 times".
**NOTHING HERE IS BUILT.** The slingshot's material is still `stick` and no projectile pierces.*

**How it was read.** Vanilla and Paper by `javap -c -p` on the pinned jars: the server jar `run/versions/26.3/paper-26.3.jar`
(its manifest reads `Implementation-Version: 26.3-273-f9a9898`, `Build-Number: 273`, the build `pom.xml` pins as
`26.3.build.273-stable`) and `paper-api-26.3.build.273-stable.jar`. Our code at this PR's base, `bc70a7f7`; none of the files
cited below is changed by the PR. Line numbers are at that base. **READ** is a thing seen in the bytecode or the source;
**INFERRED** is a conclusion from READ facts that no run has shown; **UNVERIFIED** is neither.

### IN PLAIN WORDS (for Ben)

- **Making the slingshot a bow is NOT a one-line change, and as a one-line change it would break the slingshot.** A bow
  only starts drawing if the player has an ARROW somewhere. A slingshot fires pebbles, so with no arrows it would do
  nothing at all. With arrows, letting go would fire the slingshot's shot AND ALSO shoot one of the player's real arrows,
  which our guard then cancels after the arrow is already gone.
- **The durability part itself would mostly work.** Our wear code already charges a slingshot's shot. It does nothing
  today only because a stick has no durability. On a bow it would wear, break at 0 like the Bow, and start offering
  Unbreaking.
- **Old slingshots change over on their own when a player logs in**, because a login re-makes every weapon a player
  carries from its current file, material included. One sitting in a chest or the vault stays a stick until it is picked
  up, and still fires.
- **There is a smaller way to get the same durability:** keep the stick and give it a durability bar of its own. Minecraft
  lets any single item carry one. That avoids every bow problem above, but it needs a small change to how we read a
  weapon's durability. Both ways, and their risks, are below (S7).
- **Piercing needs new code in the one place every bolt decides what it hit.** Today a crossbow bolt stops at the first
  thing it touches, including a party member it is not allowed to hurt. Pierce needs the bolt to remember who it hit and
  keep flying. The beam weapon Knell Beam already does this for a beam, so there is a pattern to copy. One crit roll
  covers all the bodies it hits.

### S1. The use and the release of a bow-material item that carries our consumable component — READ unless marked

- **READ: `BowItem.use` overrides `Item.use`, and never reads the `consumable` component.** Disassembled: it calls
  `Player.getProjectile(bow)`; if that is empty and `Player.hasInfiniteMaterials()` is false it returns
  `InteractionResult.FAIL`; otherwise `Player.startUsingItem(hand)` and `CONSUME`. The component is read only in the base
  `Item.use` (`DataComponents.CONSUMABLE` -> `Consumable.startConsuming`), which `BowItem` does not call.
- **READ: a bow's projectile is `ARROW_ONLY`** (`BowItem.getAllSupportedProjectiles` returns that field).
- **INFERRED: so a bow-material slingshot starts winding up only when the player carries an arrow (or is in creative).** A
  player with only pebbles right-clicks and nothing moves. The client runs the same `use` to predict the animation, so it
  would not animate either (the client jar was not read for this: UNVERIFIED).
- **READ: `BowItem.getUseDuration` is the constant `72000`.** The base `Item.getUseDuration` would have read
  `Consumable.consumeTicks`; the bow's override never does. Our `SlingshotItems.CONSUME_SECONDS` (3600, an hour) would no
  longer govern the use. It happens to equal 72000 ticks, so the length of a hold would not change.
- **READ: `BowItem.releaseUsing`** reads `getProjectile` (returns if empty), computes `getPowerForTime`, returns if below
  `0.1`, calls `draw(...)` (where `useAmmo` takes the arrow), then `shoot(...)` (where `EntityShootBowEvent` is fired), then
  plays `ARROW_SHOOT` and awards `ITEM_USED`.
- **READ: our release entry.** `PlayerStopUsingItemEvent` -> `RpgListeners.onStopUsingItem` -> `releaseBow`, which offers
  the item to `SlingshotDraw.onRelease` first and returns if it took it. **`SlingshotDraw.onRelease` never calls
  `clearActiveItem()`** (its class note: "a slingshot is not a bow, and its item's own `releaseUsing` does nothing").
  `PlumeDraw.onRelease` does call it, and its class note is the READ of why that clear is what stops vanilla's release from
  running at all (`LivingEntity.releaseUsingItem` re-reads `useItem` after the event).
- **INFERRED, the release of a bow-material slingshot with an arrow in the inventory:** our `SlingshotDraw` fires the
  slingshot's shot and spends one ammunition item. Vanilla's `BowItem.releaseUsing` then runs, takes an arrow, and builds
  a vanilla arrow. `EntityShootBowEvent` fires.
- **READ, who acts on that event.** `RpgListeners.onManagedBowShot` asks `PlumeDraw.suppressManagedBowShot`, whose gate is
  `drawManaged`: material `bow` AND the weapon binds `draw`. **A slingshot binds `draw`** (`slingshot.yml`'s `triggers:`
  holds `draw:`), so on a bow material it IS "managed". The handler logs the warning `THE RELEASE CLEAR DID NOT TAKE ... AN
  ARROW HAS ALREADY BEEN CONSUMED` and cancels the shot. The arrow is gone. `onVanillaShot` does nothing: it acts only on a
  weapon binding `shot`. `onMirrorShot` cancels only if the arrow taken was the Nexus mirror.
- **INFERRED: `PlumeDraw.onDrawStarted` would also watch a bow-material slingshot,** because `drawManaged` is true for it.
  On a right-click that vanilla refused for want of an arrow, its first tick sends `PlumeNotice.noArrow`, the BOW's "no
  arrow" notice, on a slingshot.

### S2. What the slingshot gains and loses — READ unless marked

- **READ: maximum durability.** `Items.BOW` is registered with `Item$Properties.durability(384)`. `Items.STICK` carries no
  durability call. `WeaponDurability.maxOf` reads `item.getType().getMaxDurability()`, the MATERIAL's.
- **READ: where a shot's wear is charged.** `WeaponFire.attemptSlingshot` calls the same private `WeaponFire.attempt` as
  every engine weapon. That method builds its `CastExecutor` with the use listener
  `() -> WeaponDurability.applyWearOnUse(...)`, and `CastExecutor` runs it for a basic attack (`isBasicAttack(onHit)`); the
  slingshot's `draw` `on_hit` is `weapon_damage` then `knockback` (`slingshot.yml`), the basic attack's payload. On
  a stick `maxOf` is empty and `wearOnce` returns at once. **INFERRED: on a bow the slingshot's shot would wear one point
  per shot**, Unbreaking rolled, exactly as a Bow's engine shot does.
- **READ: what breaking does.** `wearOnce` stops at broken (`Durability.isBroken`), never destroys, and sends
  `BrokenNotice`. `WeaponFire`'s broken gate then refuses every press. **INFERRED: but vanilla's OWN wear would also reach
  a bow-material slingshot** if vanilla's release ran (S1). `onVanillaShotWeaponWear` cancels vanilla wear only for a
  weapon binding `shot`, and a slingshot binds `draw`. Uncancelled vanilla wear can DESTROY the item. Whether vanilla wears
  the bow when the shot event is cancelled is **UNVERIFIED** (`ProjectileWeaponItem.shoot`'s order was not read past the
  event).
- **READ: Unbreaking.** It rolls only on durable gear (`EnchantRoll.Has.durability`, from the material's measured
  max-damage, `ShippedDurability`). `EnchantQuantityGateTest`'s row `slingshot=deft_hands,extended_mag,unbreaking` records
  the slingshot losing it "a stick has no durability". **INFERRED: on a bow it would roll Unbreaking again.**
  `ShippedDurability.MAX_DAMAGE` would need no new row, since `bow` is already measured.
- **READ: the anvil and the grindstone.** No handler of ours touches either. A grep for `PrepareAnvilEvent`,
  `PrepareGrindstoneEvent`, `PrepareResultEvent`, `AnvilInventory`, `GrindstoneInventory` and `InventoryType.ANVIL/GRINDSTONE`
  over `paper/src/main/java` gives ONE hit, and it is prose about smithing (`RpgListeners`, the `PrepareSmithingEvent` note).
  Positive control: `PrepareSmithingEvent` itself is found in 2 files. **INFERRED: a bow-material slingshot enters both
  menus as every minted Bow already does today** (an anvil repair or a grindstone on minted gear is unguarded for every
  durable weapon; not new with this change).

### S3. Slingshots that already exist as sticks — READ unless marked

- **READ: a refresh CHANGES the material.** `WeaponItems.remint` starts from `mint(current, ...)`, and `mint` builds
  `new ItemStack(materialOf(weapon.material()))`. It then copies the instance data onto the fresh stack:
  `carryInstanceData`, which carries the wear and the score, plus the enchants. **So a refresh re-makes a stick slingshot as
  whatever material the file now says.**
- **READ: when a refresh runs.** `RpgListeners.onJoin` calls `GearRefresher.refresh`, which walks the joining player's own
  inventory (`getContents`) and re-mints every tagged item whose id is still loaded (`RefreshVerdict.Remint`).
  **INFERRED: a stick slingshot in his inventory becomes a bow-material one at his next join.** One in a chest, an ender
  chest or the vault is never walked, so it stays a stick until it is carried and the player rejoins (or runs
  `/rpg refresh`).
- **INFERRED: a stick slingshot still fires after the change.** The release finds it by its weapon id
  (`SlingshotDraw.slingshot` -> `isSlingshot`, keyed on the definition's type and `wind_ticks`, never the material). Its
  stack still carries the consumable component it was minted with, so the base `Item.use` still starts its wind-up. It
  would not wear (`maxOf(stick)` is empty). So two slingshots would behave differently until every stick is refreshed.
- **READ: nothing else changes an item's material.** A grep for `setType(` and `withType(` over `paper/src/main/java`
  finds only block writes (`ArenaTemplates`, `FightWorlds`, `SelfTestPad`).

### S4. Every place keyed on the stick or on a bow that a bow-material slingshot would newly touch or leave — READ unless marked

- **The recipe** (`content/recipes/slingshot.yml`, `mints: slingshot`): mints by id. The result's material comes from the
  definition. **INFERRED: unchanged.** The ingredients (string, stick, leather) are not the slingshot itself.
- **Convert-on-arrival** (`ArrivalClaims.decide`): `if (tagged) return LEAVE_TAGGED`. A minted slingshot carries our
  weapon id, so it is **never taken for the vanilla-converting Bow**, whatever its material (READ). The `bow` material's
  claim (`Convert-on-arrival: ... bow=bow`) touches only an untagged plain bow.
- **Mint-on-craft** (`CraftResultIndex`, keyed on `craft_result`): the slingshot declares none. **INFERRED: unchanged.**
- **Plain items and the ammo tooltip:** `PlainItems.isPlain` is "no key of ours". Neither reads the material (READ, the
  37-line class). **UNVERIFIED:** the ammo tooltip's per-material rules were not re-read for `bow`.
- **The catalogue** lists by definition, not material (`CatalogueListing.of(gear)`). **INFERRED: unchanged.**
- **NEWLY TOUCHED, READ:**
  - `PlumeDraw.drawManaged` keys on material `bow` plus a `draw` binding (S1: the release guard and the no-arrow notice).
  - `SlingshotDraw.BOW_ID = "bow"` is the plain Bow's ID, not its material (every slingshot's speed is priced off the Bow's
    draw speed). Unchanged by the material.
- **LEFT, READ:** `EnchantQuantityGateTest` and `UnbreakingDurabilityContentTest` record the slingshot losing Unbreaking
  for want of durability. Both would move.

### S5. The pack — READ

`assets/rpg/items/slingshot/slingshot.json` is a `minecraft:condition` on `minecraft:using_item`:

- **When false:** `minecraft:item/stick`.
- **When true:** a `minecraft:range_dispatch` on `minecraft:use_duration` at `scale` `0.0833333333` (1/12, the slingshot's
  12-tick wind), with these frames:
  - `bow_pulling_0` as the fallback
  - `bow_pulling_1` at threshold 0.65
  - `bow_pulling_2` at threshold 0.9

Neither property reads the item's material. The item model is chosen by the stack's `item_model`, not its material.
**INFERRED: it renders the same on a bow** (still a stick at rest), with one visible difference: a bow-material item has
a maximum damage, so the client draws a durability bar once it is worn. That the frames advance needs the use to START,
which S1 says a bow does only with an arrow (the client side is UNVERIFIED).

### S6. What a stick, and a bow, can be used for that a slingshot should not — READ unless marked

- **Crafting:** `RpgListeners.onPrepareCraft` empties the result when the matrix `CONTAINS_GEAR`
  (`CraftMatrixScreen.verdict`), and `onCrafterCraft` refuses the Crafter block, which that event cannot reach. **A minted
  slingshot cannot be a crafting ingredient as a stick today, nor as a bow (the dispenser's ingredient) after.**
- **Fuel:** **both are vanilla fuel.** `Items.STICK` and `Items.BOW` are each registered with
  `Item$Properties.cookingFuel(...)`; the burn times were not read (UNVERIFIED). Our only furnace guard,
  `onAccessoryFurnaceBurn`, refuses an ACCESSORY in the smelting slot and says nothing about fuel. **INFERRED: a minted
  slingshot can be burned as fuel today, and so can every minted Bow.** A material change would not open this, and does
  not close it.

### S7. The smallest safe build, its alternatives, and every risk — INFERRED throughout; NOTHING BUILT

**A. KEEP THE STICK; GIVE THE ITEM ITS OWN DURABILITY (the smaller and safer build).** Mint the slingshot with the
`max_damage` (and `damage`) data components on its stick. Any item with a maximum stack size of 1 may carry them, and
every minted weapon already has one (`setMaxStackSize(1)`). Then:

1. `WeaponDurability.maxOf` reads the stack's own maximum damage, falling back to the material's.
2. `ShippedDurability`, the content-side mirror that decides Unbreaking's pool, learns the same.
3. Nothing in S1 moves: the wind-up stays the consumable component's, no arrow is needed, vanilla's bow release never
   runs, and `drawManaged` never matches.

The wear already reaches `applyWearOnUse` (S2). **Its risks:**

- `maxOf` is read by every durable item: the broken gate, armour, shields, `/rpg durability`. A component-first read
  changes nothing for an item without the component, but that is a claim a test must hold across all shipped gear.
- The durability value would be a number Ben has not given (a bow's is 384).
- Old sticks gain the bar only when refreshed (S3).

**B. MATERIAL `bow`, AS BEN DESCRIBED IT.** The least it needs:

1. **Starting a use without an arrow.** `BowItem.use` FAILs, so ours must start the use itself: cancel the interact, then
   `startUsingItem`. That API was not read, and the client's own prediction would still refuse to animate without an
   arrow (UNVERIFIED). This is the hard part, and it may be impossible to make look right.
2. **`SlingshotDraw.onRelease` must `clearActiveItem()` before vanilla's release**, as `PlumeDraw.onRelease` does, or an
   arrow is taken and shot on every release.
3. **`PlumeDraw.drawManaged` must exclude a slingshot**, or it claims the draw and sends the bow's no-arrow notice.
4. **Vanilla's wear must be cancelled for it** (`onVanillaShotWeaponWear`, keyed today on `shot`), or vanilla can destroy
   it.

**Its risks:**

- Every one of the four is a path that fails silently on a server with one tester and an arrow in his bag.
- Old sticks change at the next join (S3).
- Unbreaking returns to its pool (S2).
- Two gate tests move.

**C. ANOTHER DURABLE MATERIAL that does not override `use`** (a material whose item class does not override `Item.use`, so
the consumable component still starts the wind-up). This was NOT read: which durable vanilla items leave `use` to the base
class is UNVERIFIED. Candidates would need the same check S1 did for the bow.

### X1. How a crossbow's bolt flies, and how its hit is resolved — READ

- **Our own stepped projectile, with a real arrow entity as its LOOK only.**
  - `crossbow.yml`'s `right_click` is a `CastSpec.Projectile` with `body: arrow`. `CastExecutor.launch` -> `launchOne` ->
    `ProjectileFlight.launch` (core), which spawns the body through `CombatWorld.spawnBoltMarker`.
  - `PaperCombatWorld.spawnBoltMarker` -> `spawnArrowBody` spawns a vanilla `Arrow` (`world.spawnArrow`), driven by
    velocity each tick.
  - That arrow's OWN hits are cancelled: `RpgListeners.onPlumeBodyHit` cancels its `ProjectileHitEvent`, and
    `onPlumeBodyDamage` its damage (the long note in `spawnArrowBody` records why).
- **What ends the flight at a body:** `ProjectileFlight.step`, lines 274-295.
  - Each tick traces the segment travelled: `world.castRay(position, next, caster.id(), attacker)`, which is
    `PaperCombatWorld.castRay`, a Bukkit `rayTrace` returning the FIRST block or body.
  - On ANY hit it calls `resolve` (the body goes), then `onImpact.at(admitted ? body : null, point)`, and `return`s. **The
    first body or block struck ends the bolt.**
  - The impact is `CastExecutor.detonate`, which runs `effects.applyAll(ability.onHit(), caster, target, impact)`.

### X2. What "strike, keep flying, never the same body twice, stop after N more" needs — INFERRED from X1's READ

1. **A step that does not end on an admitted body.** After `onImpact.at(body, point)`, it records the body's id in an
   already-hit set and continues from the hit point. That means re-tracing the REST of this tick's segment, because one
   segment can cross two bodies, and stopping when the count passes 1 + N.
2. **A trace that can skip several ids.** `castRay` takes ONE `ignoreId` (the caster). Either it takes a set, or the
   flight uses the Knell Beam's per-segment sweep: `CombatWorld`'s `RaySweep`, which returns every live body near a
   segment with its entry point. That sweep is the existing pierce precedent (`CastExecutor`'s piercing-ray walk; RAYS only
   today), and its javadoc already names the already-hit set.
3. **A block still ends it.**
4. **Vanilla's pierce is NOT in play and not usable here.** The API has `AbstractArrow.getPierceLevel` and
   `setPierceLevel` (READ, `paper-api-26.3.build.273-stable`). But our bolt's arrow is a visual whose every hit we cancel
   (X1). Vanilla's pierce would act only if vanilla resolved the hits, which would abandon our damage path.

### X3. What a bolt does today at a body it may not hit — READ

- **A dead body, a down player's copy, the shooter himself:** passed through. `castRay`'s filter is
  `LiveTargets.except(casterId)`, where `isLive` means alive, valid and not a `FightCopies` copy.
- **The shooter's summon (a refused cell of the sides table):** passed through. That is the second half of `castRay`'s
  filter (`MobHostility.refusedSummonCell`), with a `SIDES pass` line under the trace.
- **A party member (allied), or a player the PvP path spares:** NOT passed. `castRay` returns him. `step` computes
  `admitted == false` and calls `onImpact.at(null, point)`. **The bolt ENDS on him, untargeted, dealing nothing**
  (`ProjectileFlight.step`'s comment at line 279-280: "the shot ends on him, untargeted").
- **A pierce must decide whether such a body ends the bolt, is passed, or counts as one of the N.** That is a ruling, not
  a read.

### X4. Is a bolt's crit and its numbers fixed at the shot or rolled per body? — READ

**Fixed at the shot.** `Caster` (core) is a record carrying `attackDamage`, `enchantDamagePercent`, `critMultiplier`,
`triggerScore` and the behaviours, built once at the cast. `launchOne` hands that ONE `Caster` into the flight's impact
lambda (`detonate(ability, caster, target, point)`). `CastExecutor`'s notes say the same of every multi-hit cast:

- line 840: "The caster is FROZEN at the cast: one Caster, one crit"
- line 1882: "the cast's one crit roll applies to every body"

**INFERRED: a pierce that reuses the impact lambda deals every body the same number and the same crit.** (The crossbow's
shot is an engine shot; `ShotStamp` belongs to the vanilla-driven `shot` path and is not in play.)

### X5. The smallest safe build for "pierces 1 / 2 / 3 times, full damage to each body struck" — INFERRED; NOTHING BUILT

1. **Core first.** Give `ProjectileFlight.step` a pierce count:
   - On an admitted body it lands `onImpact.at(body, point)`, adds the id to a set carried step to step, and goes on from
     `point` along the remaining displacement.
   - It stops on a block, at the lifetime, or on the (N+1)th body.
   - A pierce of 0 is today's path, byte for byte, which is how the Knell Beam's sweep was added.
2. **The pierce reaches the flight as a behaviour** of the weapon-slot enchant (as Airburst's does, through
   `BehaviourCasts`), never as a content key on the crossbow.
3. **The trace.** Either `castRay` grows an exclude set, or the projectile path reuses `RaySweep` per segment.

**Seams a test can execute without a server:**

- `ProjectileFlight` against a fake `CombatWorld`, as `ProjectileHomingTest` already does. Two bodies in one segment, the
  same body on two ticks (struck once), N+1 bodies (N+1 struck, the bolt ends), a block between (ends), an allied body
  (whatever Ben rules, X3).
- The `Caster` frozen across all of them (X4: every hit's amount equal).

**Alternatives:**

- Pierce as a `CastSpec.Projectile` field set by a cast tune (as Fast and Fungal's cooldown is), not a behaviour.
- The vanilla arrow's own pierce level (X2: rejected; it abandons our damage path).

**OPEN FOR BEN, before any build:** does a pierced bolt stop at a party member, pass through him, or count him?

### S1 TO X5: WHAT WAS NOT READ

- The client jar: whether the client animates a bow-material item's use without an arrow (S1, S5).
- `ProjectileWeaponItem.shoot` past the event: whether vanilla wears a bow whose shot event was cancelled (S2).
- The burn times of a stick and a bow (S6).
- The `startUsingItem` route for B (S7).
- Which durable materials leave `Item.use` to the base class (S7 C).
- The ammo tooltip's per-material rules (S4).

## PIERCING, AND THE SLINGSHOT'S OWN DURABILITY: THE READS BEHIND THE BUILD (ranger/b-pierce-and-wear, 2026-12-12)

The seat's brief of 2026-12-12, built on S1 to S7 and X1 to X5 above. The seat's ruling on S1: the slingshot STAYS A
STICK and carries durability of its own (S7's build A). Each statement is marked READ, INFERRED or UNVERIFIED. The vanilla
and Paper facts were read with `javap` on the pinned jars: the API `paper-api-26.3.build.273-stable.jar` and the
mojang-mapped server `run/versions/26.3/paper-26.3.jar`. This section records what the build stands on. Its tests and
mutations are in the PR body.

### W1. Can a stick carry a maximum durability of its own? — READ unless marked

- **READ: the API.** `org.bukkit.inventory.meta.Damageable` has `hasMaxDamage`, `getMaxDamage`, `setMaxDamage(Integer)`,
  `setDamage` and `hasDamageValue`.
- **READ: every item's meta is the server's `CraftMetaItem`,** and it `implements ItemMeta, Damageable`, a stick's
  included. Its methods:
  - `setMaxDamage` calls `BoundChecker.requirePositive`, so a maximum of 0 is refused.
  - `getMaxDamage` throws `"We don't have max_damage! Check hasMaxDamage first!"`.
  - `setDamage` refuses `"Damage cannot exceed max damage"` when a maximum is stored, and requires a non-negative value.
  - `applyToItem` writes `DAMAGE` when a damage is stored and `MAX_DAMAGE` when a maximum is.
- **READ: the server lets it take damage.** `ItemStack.isDamageableItem` is: `MAX_DAMAGE` present, `UNBREAKABLE` absent,
  and `DAMAGE` present. The mint writes the maximum and then a damage of 0 (`SlingshotItems.applyDurability`), so a minted
  slingshot meets all three. `ItemStack.getMaxDamage` is `getOrDefault(MAX_DAMAGE, 0)`.
- **READ: the client draws the bar from the components.** `Item.isBarVisible` is `stack.isDamaged()`, and the bar's width
  is computed from the damage over `getMaxDamage`. Both are components on the stack, which the client is sent.
- **UNVERIFIED: the bar as it renders on a stick in the client.** The client jar was not read for this. It is a boot
  reading.

### W4. Does vanilla itself wear, or consume, a stick that carries the component? — READ unless marked

- **READ: `Item.hurtEnemy` and `Item.postHurtEnemy` return without acting.** `ItemStack.hurtEnemy` and `postHurtEnemy`
  wear the item only through a `WEAPON` component (`Weapon.itemDamagePerAttack`), and a stick has none.
- **READ: `Item.mineBlock` wears only through a `TOOL` component.** A stick has none.
- **READ: `Item.releaseUsing` returns false.**
- **READ: `finishUsingItem` goes to `Consumable.onConsume`,** which calls only `ItemStack.consume`, a shrink. It never
  calls `hurtAndBreak`. A slingshot's hold is an hour long (`SlingshotItems.CONSUME_SECONDS`), so it never finishes.
- **READ: what the `Items` static initializer gives each item.**
  - `STICK` is `new Item.Properties().cookingFuel(COOKING_TIME_DRY_PLANTS)` alone: no durability, no tool, no weapon.
  - `BOW` is `cookingFuel(COOKING_TIME_WOOD_ITEMS_SMALL).durability(384).enchantable(1)`. The 384 is the Bow's maximum.
- **INFERRED from those reads: vanilla never wears a stick slingshot, and never consumes one in use.** There is nothing to
  cancel, so nothing was built for it.
- **READ: our wear, for a slingshot's shot.**
  - The release runs `SlingshotDraw.onRelease`, then `WeaponFire.attemptSlingshot`, then the shared `attempt`.
  - `attempt` has the broken gate first: `WeaponDurability.isBroken` on the main hand returns `CastResult.Broken`.
  - Then comes the one `CastExecutor`, whose use listener is `WeaponDurability.applyWearOnUse`.
  - `CastExecutor.charges` admits a basic attack (`DamagePayload.isBasicAttack`). A slingshot's `on_hit` is
    `weapon_damage`, so its shot charges once, at the commit, as any projectile does.
  - `applyWearOnUse` rolls Unbreaking, wears 1, stops at broken, and sends `BrokenNotice` on the use that breaks it.
- **READ, and a defect closed: before this branch `SlingshotDraw` ignored the result of `attemptSlingshot`.** A `Broken`
  would have been silent. It now says so through `BrokenNotice`, as a broken Bow does (`SlingshotDraw.saysBroken`).
- **READ: other readers of a material's durability that this branch leaves on the material.** None of them can meet a
  slingshot:
  - `RpgPlugin`'s craft_result claim (the slingshot has no craft_result).
  - `RpgListeners`' craft trace line.
  - A `SelfTestDrivers` log line.
- Every reader of `WeaponDurability.maxOf` now gets the stack's own maximum first:
  - `RpgCommand`, `RpgListeners` (two sites), `RecipeProbe`, `SelfTestDrivers`
  - `ArmorDurability`, `ShieldBlock`, `ShieldDurability`, `PlayerHealthSystem` (through `isBroken`)
  - `PunchHits`, `VanillaShots`, `WeaponFire`

### W5. Slingshots that already exist — READ unless marked

- **READ: a refresh re-mints.** `GearItems`' remint runs the mint, which now writes the maximum. The carry
  (`GearItems.carryWear`) then carries the old item's damage, clamped to the fresh maximum. Before this branch, the carry
  read that maximum from the material alone.
- **INFERRED: a stick refreshed at a join gains 384 with a damage of 0,** because a stick that never had durability has no
  wear to carry. A test executes the rule (`SlingshotDurabilityTest.w5_aStickRefreshedAtJoinGainsItsMaximumWithNoWear`).
- **READ (S3): a stick never refreshed** (in a chest, an ender chest or the vault) has no maximum. `maxOf` is empty for it,
  so the gate passes it and the wear returns at its first line. **It fires and does not wear until it is refreshed.**

### W7. Fuel — READ

- **READ: `org.bukkit.event.inventory.FurnaceBurnEvent` is cancellable,** with `getFuel`, `setBurning` and
  `setConsumeFuel`.
- **READ: `AbstractFurnaceBlockEntity.serverTick` raises it before lighting.** When `callEvent()` returns false, the tick
  returns before `consumeFuel`.
- **READ: one class serves the furnace, the blast furnace and the smoker.**
- **So one cancellable event covers fuel, and the guard was built.** `RpgListeners.onFurnaceBurn` cancels the event for
  any item that carries a key in our namespace (`FuelGuard.refuses`, the inverse of `PlainItems.plain`).
- **UNVERIFIED: the refusal as seen in a live furnace.** It is a boot reading.

### P9. The bolt's look at an impact — READ

- **READ: at an impact, `ProjectileFlight.resolve` removes the marker** (`world.removeMarker`). That is the arrow body.
- **READ: `RpgListeners.onPlumeBodyHit` cancels the arrow body's own ENTITY hit,** so the body passes through a mob.
  Paper's `stepMoveAndHit` sets the position before the event, which gives a one-tick hitch, and `driveMarker` sets the
  velocity again each tick.
- **READ: the crossbow's `on_hit` is `weapon_damage` (kinetic) and `knockback 0.1`.** An impact has no separate visual or
  sound beyond the marker's removal and the damage path.
- **Built:** a pierce that remains does not resolve the marker, so the body flies on until the flight ends. Each body
  struck runs the same `onImpact` a first body runs.
- **UNVERIFIED: how the body looks passing through several mobs in the client.** It is a boot reading.

### P10. What fires per body struck — READ; NOTHING CHANGED

For each body, `detonate` runs `effects.applyAll(onHit, caster, target, impact)`. The `weapon_damage` arm runs, in order:

1. `world.hitChainFactor` (Wildfire).
2. The target's damage, with the damage number sent through the adapter.
3. `world.traceHit` (the `PLAYERHIT` line).
4. `world.primaryHit`, which goes to `BehaviourHits.onHit`. Kinetic Tremors' shockwave counts hits there:
   `kinetic_tremors.yml`, `effect: shockwave`, `hits: 3`, `window_ticks 60`.

Then the `knockback` arm runs. **All of them fire once per body struck**, so a pierced bolt adds hits to the Kinetic
Tremors window. That is INFERRED from the READ. The seat asked for a report, not a change.

## EVERY ACTION-BAR NOTICE HOLDS THE BAR: THE READS (the seat's brief of 2026-12-12, A1 and A2)

Ben, 2026-12-12: "The next thing we can do is all cooldown messages showing up at the action bar. A big problem currently
is the action bar stats (hp defense etc) all override the cooldowns almost instantly and they become unreadable."
Read at b04d2591 (#541), before the door was built. Each statement is marked READ (source or bytecode read),
INFERRED (reasoned from reads) or UNVERIFIED. Paths are under paper/src/main/java/io/github/butterflysmp/rpg/paper/
unless they begin core/. "Holds" means the notice starts a hold in core's ActionBarHolds, so the stats bar re-sends it
and does not draw over it until the hold ends.

### A1. EVERY NOTICE A PLAYER CAN BE SENT THAT IS NOT A MENU

**THE PREMISE WAS FOUR, NOT TWO (READ).** The brief named two notices that hold the bar today (the pickaxe's DENIED and
the ride's notice). Four held it at b04d2591: those two, the waypoint channel line (WaypointService.bar,
BAR_HOLD_TICKS 30) and the dev fight's revive line (FightFixtures' ReviveHook.bar, REVIVE_BAR_HOLD_TICKS 10). All four
keep their own times (H2 read as written: every notice that held the bar keeps its time).

**Action bar (READ):**

| # | words | colour | raised by | throttle | holds today |
|---|---|---|---|---|---|
| 1 | `<ability name> -- ready in <s.s>s` | name: its MiniMessage colour; rest gray | an Ability Stone input on cooldown (build/StoneCaster.java, StoneNotice.onCooldown) | `__stone_cooldown_notice`, 10 | no |
| 2 | `<ability name> -- needs <n> <resource>, you have <n>` | as 1 | an Ability Stone input short of its resource (StoneNotice.notEnoughMana) | `__stone_mana_notice`, 10 | no |
| 3 | `Choose a class and an element first: open the Nexus, then Build.` | yellow | an Ability Stone input with no loadout (StoneNotice.noLoadout) | `__stone_no_loadout_notice`, 10 | no |
| 4 | `Nothing is equipped in that slot.` | gray | an Ability Stone input on an empty slot (StoneNotice.emptySlot) | `__stone_empty_slot_notice`, 10 | no |
| 5 | `Your <quiver\|magazine> is empty -- left-click to reload.` (+ sound block.dispenser.fail) | gray | fire on a spent magazine: RpgListeners' right click, WeaponLeftClickListener, VanillaShots (always "quiver") | `__quiver_empty_notice`, 40 | no |
| 6 | `You have no arrows -- plain Arrows load a <quiver\|magazine>.`; any other ammunition `You have no <ammo> -- <Ammo> loads this weapon.` (+ fail sound) | gray | a reload with room and no ammunition (Quivers' two reload paths) | `__quiver_no_ammo_notice`, 40 | no |
| 7 | `Reloading...` (+ sound item.crossbow.loading_start) | gray | a reload started (WeaponLeftClickListener) | `__quiver_reloading_notice`, 40, shared with 8 | no |
| 8 | `Reloading -- <s.s>s` | gray | fire pressed during a reload (RpgListeners, WeaponLeftClickListener) | `__quiver_reloading_notice`, 40, shared with 7 | no |
| 9 | `The draw was held for nothing -- your quiver is empty. Left-click to reload.` (+ fail sound) | gray | a Dragon's Plume release with no rounds (PlumeDraw.fire) | `__plume_no_rounds_notice`, 40 | no |
| 10 | `This bow needs a plain Arrow in your off-hand to draw -- a reload cannot take it.` (+ fail sound) | gray | a Plume draw that never started (PlumeDraw.tick) | `__plume_no_arrow_notice`, 40 | no |
| 11 | `You have nothing to shoot -- carry a nugget, an egg, a snowball, flint or an amethyst shard.` (+ fail sound) | gray | a slingshot release with no ammunition (SlingshotDraw) | `__slingshot_no_ammo_notice`, 40 | no |
| 12 | `You need a pickaxe to mine this.` | red | a DENIED click on an ore (MiningService.deny); its sound plays only when no hold was live | none: each click replaces the hold | YES, 30 (MiningNotices.DENIED_HOLD_TICKS), reason `denied`, traced by /rpg mining trace |
| 13 | `Press <his sneak key> to dismount` (a keybind component) | red | every mount of a rideable summon (SummonRides.notice) | none | YES, ride.notice_ticks (60 on bone_whistle_wolf.yml), reason `ride`, traced by mobtrace |
| 14 | `Channeling teleport — stand still!` | yellow | a channel started from the Rifts and Pylons screen (WaypointService) | none | YES, 30 (BAR_HOLD_TICKS), reason `waypoint`, untraced |
| 15 | `Teleporting in <n>s — stand still` | yellow | each 20 ticks of a channel | none (the 20-tick cadence) | YES, 30, `waypoint` |
| 16 | `Teleport cancelled — you moved.` / `— you took damage.` / `— you died.` / `— it is gone.` / `— you can no longer use it.` | red | a channel ended early | none | YES, 30, `waypoint` |
| 17 | `Teleport failed — it is gone.` / `— you can no longer use it.` / `— it has no uses left.` / `— try again.` | red | a channel refused at its end, or the send failed | none | YES, 30, `waypoint` |
| 18 | `Teleported to <owner>'s Pylon` / `Teleported to <owner>'s Rift` | green | a channel completed | none | YES, 30, `waypoint` |
| 19 | `Reviving <name>: <s.s> / <need> s` | green | each tick of a revive in the dev fight (FightInstance) | none | YES, 10 (REVIVE_BAR_HOLD_TICKS), reason `revive`, untraced |
| 20 | `Revive of <name> interrupted` | green | a revive interrupted in the dev fight | none | YES, 10, `revive` |
| 21 | the stats line itself (StatsBarText) | | every 10 ticks (StatsBarSystem) | | it IS the bar |

The waypoint words are core/.../waypoint/WaypointWords.java (their dash is an em dash, READ); the revive words are
FightInstance's.

**Chat, not a command's reply (READ).** None of these is moved (H7).

| # | words | colour | raised by | throttle |
|---|---|---|---|---|
| C1 | `Your weapon is broken -- repair it before using it.` (+ sound entity.item.break) | gray | a broken weapon used, or the use that breaks it (BrokenNotice; five callers) | `__broken_weapon_notice`, 40 |
| C2 | `Your shield is broken -- it no longer blocks. Repair it.` | gray | ShieldBrokenNotice | `__broken_shield_notice`, 40 |
| C3 | `A piece of your armor is broken -- it no longer protects you. Repair it.` | gray | ArmorBrokenNotice | `__broken_armor_notice`, 40 |
| C4 | `You cannot summon more (max <n>).` / `You cannot summon yet: your profile is still loading.` / `That summon is not loaded.` / `That summon cannot be cast this way.` | red | a summon refused (SummonNotice) | `__summon_refused_notice`, 40 |
| C5 | `The Nexus took that click -- switch to another hotbar slot to use the block.` | gray | NexusCollisionNotice | `__nexus_block_shadowed_notice`, 40 |
| C6 | `Not enough <resource>: <n> needed, <n> available` | gray | a weapon's right click refused for its resource (RpgListeners; words core's WeaponRefusalWords). Silent for a basic attack. **A weapon pressed on cooldown says nothing (#533, Q1, Ben 2026-12-11)** | NONE |
| C7 | `Accessories cannot be traded.` | red | a villager trade with an accessory | none |
| C8 | `Accessories cannot be shelved.` | red | a chiseled bookshelf | none |
| C9 | `Added to your Catalogue: <item name>` | gray, the name in its rarity's colour | a first discovery (Catalogue) | once per item |
| C10 | `The dev pack server could not start: <why>` | red | join, only with mining.dev-pack-on-join (DEV) | none |
| C11 | `The fight has failed: <why>.` (+ ` (fixture: nobody is killed).`); `Everyone is down. The fight has failed; you go home in <n> seconds.`; `The Ender Dragon is dead. You win.` | gold | the dragon fight, to its participants (BukkitFightPort) | none |
| C12 | the Rift's entry lines (`You are already in a fight world.`, `Preparing an End world for the fight; ...`, `Entered the fight in <world>.` and six more) | gray | a completed Rift channel (FightFixtures.enterByRift) | none |
| C13 | `<owner> deployed a Pylon.` / `<owner>'s Pylon expires in 5 minutes.` / `... in 1 minute.` / `<owner>'s <Pylon\|Rift> has closed.` / `... has no uses left and has closed.` | gold | to every ally of the owner (WaypointService.notifyAllies) | none |
| C14 | the party's lines to OTHER players (`<leader> has invited you to their party. ...`, `<who> joined the party.`, `<who> left the party.`, `The party has been disbanded.`, `You were kicked from the party.`, `<who> was kicked from the party.`, `<who> is now the party leader.`, `<who> was removed from the party for being offline.`) | gold, green or yellow | PartyCommand and PartyService | none |

**Not a notice row.** A BOSS BAR, the dragon fight's (FightInstance). **No title is sent anywhere (READ:** no showTitle,
Title.title or sendTitle in paper/src/main). Command replies are the command's own answer and are not listed one by
one: RpgCommand 129 send calls, VaultDevCommand 20, GearScoreDevCommand 14, and 3 or fewer in each other command file.
The selftest's lines are DEV.

**Which of these are "cooldown messages" (INFERRED).** Only row 1 names an ability's remaining cooldown. Row 8 names a
reload's remaining time; it is held 30 like every other new notice, and NOT capped by H3 (H3 names "an ability is ready
in N ticks"). OPEN for the seat: whether row 8 is capped too.

### A2. THE BEAT, AND HOW LONG A CLIENT KEEPS AN ACTION BAR

- **The stats bar's beat is 10 ticks (READ:** StatsBarSystem.BAR_PERIOD_TICKS). Its comment's "fades after roughly
  three seconds" was cited to nothing.
- **The client keeps an action bar 60 client ticks, opaque for 40 and fading over the last 20 (READ, bytecode of the
  26.1.2 client jar's net.minecraft.client.gui.Gui):** setOverlayMessage stores `bipush 60` into overlayMessageTime;
  tick() decrements it by 1 while above 0 (and the tick wrapper skips it while paused); extractOverlayMessage draws
  nothing at 0 or less, and its alpha is `(time - partialTick) * 255 / 20`, capped at 255, so it is fully opaque while 20
  or more ticks remain. Every re-send resets the 60. UNVERIFIED: a client of a later build than 26.1.2.
- **So (INFERRED):** without a hold a notice is on screen until the next beat redraws the stats line: 0 to 10 server
  ticks. That is Ben's "almost instantly". The fade never matters while the beat re-sends every 10.

### A1, DEATH. WHAT A DEATH DOES TO A LIVE HOLD (READ, nothing changed)

- Nothing clears a hold at death. The holds are cleared only by StatsBarSystem.onQuit; RpgListeners' death, downed and
  respawn handlers do not touch them.
- The stats bar's loop stops at death (EntityTaskTarget.isActive is valid and not dead) and onRespawn starts it again;
  its first beat comes one period (10 ticks) after the respawn.
- A hold is kept in server ticks, so it runs out on the death screen as anywhere else. At the first beat after respawn a
  hold still live is re-sent; one whose end has passed is released and the stats line is drawn.
- INFERRED: the one hold commonly live at a death is the waypoint's `Teleport cancelled — you died.` (30 ticks), and it
  is still on screen after a respawn only if he respawns within about 20 ticks of dying.
- UNVERIFIED: a death and a respawn inside one 10-tick period, which the loop's restart guard would meet with the old
  loop still running.

### A1, DATED NOTE 2026-12-12: THE COOLDOWN LINES (the seat's cooldown-lines brief, L1 to L7). APPENDED; THE TABLE ABOVE IS NOT EDITED

Ben, 2026-12-12, asked whether a weapon pressed on cooldown should show a line, and whether its "Not enough mana" line
should move from chat to the action bar: "1. Only long cooldowns. Say 4 seconds and higher 2. Yes". Then: "Before I
send this, a few quick changes. I want every cooldown to show no matter how long it has left but only show for 0.5s and
the timer should update while it occupies the action bar". The later words win: there is no four-second rule.

- **Row 1** (`<ability> -- ready in <s.s>s`, the Ability Stone): now a COOLDOWN LINE. It holds the bar 10 ticks
  (CooldownLine.HOLD_TICKS, BEN 2026-12-12 "only show for 0.5s"), or what remains if less, at least 1; its seconds are
  re-read from the cooldown tracker under the cast's own key every 2 ticks while it holds; when it ends (time up, or
  ready) the stats line is drawn at that refresh. Its throttle is unchanged: 10 ticks, `__stone_cooldown_notice`. Its
  words and colours are unchanged.
- **Row 8** (`Reloading -- <s.s>s`): now a COOLDOWN LINE, the same rule. What remains is the reload's stamped end
  (completesAt, on Bukkit's current tick) minus the refresh's tick. READ: that end is written only when a reload starts
  (Quivers, the reload's start) or copied whole at a re-mint (QuiverItems), so nothing moves it while it runs. Its
  throttle is UNCHANGED: 40 ticks, SHARED with row 7 under `__quiver_reloading_notice`. The brief's L2 says a cooldown
  line's throttle "stays 10 ticks under its own key"; for this row that is not what the code holds, and the throttle was
  not changed. OPEN FOR THE SEAT. Words unchanged.
- **C6** (`Not enough <resource>: <n> needed, <n> available`): MOVED from chat to the ACTION BAR, sent through the door's
  notice entry: the same words, gray, held 30 ticks (NoticeHolds.HOLD_TICKS), fixed text, under a throttle of its own
  (10 ticks, `__weapon_resource_notice`; it had none in chat). Sent only where it was sent before: a weapon's RIGHT
  click, not a basic attack. A left click short of its resource stays silent, as before. It is NOT a cooldown line.
- **NEW ROW, W1** (`<trigger name> -- ready in <s.s>s`): a weapon trigger WITH A NAME pressed and refused on cooldown.
  The name GOLD, as the weapon's tooltip draws an ability's name; the rest gray (colours a SEAT PLACEHOLDER 2026-12-12,
  OPEN FOR BEN). A COOLDOWN LINE, as row 1. Throttle 10 ticks, `__weapon_cooldown_notice`. No threshold. Sent from
  WeaponFire, the one place every press of a weapon trigger passes (right click, left click, the drawn bows' release
  through attemptFan, a slingshot's release, a summon), so every input has it. A bow shot drawn and loosed by VANILLA
  (VanillaShots) never passes it and is never refused on a cooldown of ours. No chat line. A trigger has a name when its tooltip shows it
  as an ability: every trigger but a basic attack (a `weapon_damage` payload), and a jump attack is named
  (TriggerNames, the one rule the tooltip, the right-click handler's silence and this line ask).

**Every shipped named weapon trigger with a cooldown, and the line it shows at its full cooldown (EXECUTED,
CooldownLineContentTest, the shipped weapons and enchants through the real loaders):**

| weapon, input | its line at full cooldown | cooldown |
|---|---|---|
| blast_fungus, right click | `Fungal Barrage -- ready in 7.0s` | 140 |
| blaze_kings_staff, right click | `Fireball -- ready in 0.4s` | 8 |
| blaze_lantern, right click | `Kindle the Blaze -- ready in 20.0s` | 400 |
| bone_whistle, right click | `Call the Wolf -- ready in 20.0s` | 400 |
| breacher, right click | `Breacher -- ready in 1.0s` (the weapon's own name: no `name:` authored) | 20 |
| crystal_shard_staff, right click | `Crystal Shard -- ready in 0.8s` | 16 |
| cursed_emerald, right click | `Cursed Volley -- ready in 1.6s` | 32 |
| dragons_breath, right click | `Dragon's Breath -- ready in 1.6s` (the weapon's own name: no `name:` authored) | 32 |
| flint_staff, right click | `Fire Bolt -- ready in 1.2s` | 24 |
| knell_beam, right click | `Knell's Toll -- ready in 2.4s` | 48 |
| lapis_staff, left click (granted by Lapis Crystal) | `Lapis Crystal -- ready in 30.0s` | 600 |
| lapis_staff, right click | `Lapis Beam -- ready in 1.2s` | 24 |
| living_lantern, right click | `Lantern's Breath -- ready in 2.0s` | 40 |
| mini_golem_seeds, right click | `Raise the Golem -- ready in 20.0s` | 400 |

**The nameless triggers with a cooldown, which send nothing (EXECUTED, the same test):** boltor, crossbow,
gilded_crossbow, locust and revenant_repeater, each its right click, a crossbow's time between shots. **The seat READ
seven; EXECUTED, it is five.** The Breacher and Dragon's Breath shoot a literal `damage` payload, not a basic attack,
so their tooltips head an ability block with a gold name, the weapon's own by WeaponLoader's fallback (golden-lore.txt:
`Breacher Right-Click`). By L3's definition ("the ability name its tooltip shows") both are named, and their time
between shots shows a line on this branch; Ben was told a crossbow's time between shots stays silent. A STOP for the
seat, OPEN. The jump attack (bone_club) has no cooldown and never refuses on one.


## THE CLUMP OF GOLD BECOMES THE PIGLIN BELT (2026-12-12) — a dated note, appended

Ben, 2026-12-12: *"I want to change the Clump of Gold to the Piglin Belt. Refresh me on the stats of it"* / *"Just remove
the flair lines and change the name. When we do a loot pass, this will be a drop from piglin brutes and spawn in bastion
chests"*. Built in `acc/a-piglin-belt`: `display_name` "Piglin Belt", the `flavor:` key and both its lines removed. The
id and the file stay `clump_of_gold` (the seat's ruling). Nothing else about the item changed.

**L3's flair table above is not edited.** Its `accessories/clump_of_gold.yml` row ("A lump of gold still in its rock." /
"Piglins know their own.") is history from 2026-12-12: that file now has no `flavor:` key. Recounted on this branch (`git grep -l` over content): 29 files carry one. That is not 33 minus 1, because other files changed since L3 was read.

### N7. What an already-minted one shows — READ unless marked

- **READ: carried in an inventory, at the owner's next join.** `RpgListeners.onJoin` calls `GearRefresher.refresh`. Its
  fifth kind re-mints every carried item tagged `accessoryId` whose id is loaded, through `AccessoryItems.remint`, which
  starts from `mint(current, ...)`. **So it becomes "Piglin Belt" (green) with the new lore and no flair block.** Every
  bought level rides the re-mint (`EnchantItems.write` of the honoured state). INFERRED: an anvil name would not ride
  it either, because nothing carries one.
- **READ: worn (in an accessory slot).** It is stored as text and re-minted against the current definition when it is
  read (F1b, `AccessoryItems.fromStore`: the equipment menu's render and its unequip). So it shows the new name and lore
  there at once. Its stats and its One of Us level come from the definition and its stored enchant state, never from
  the lore, so they do not change. The `rpg stats` lines take the item's name from the current definition
  (`Accessories.decode` holds the definition per slot). INFERRED: they read "Piglin Belt: One of Us I, ..." from the
  first boot.
- **READ: in a chest, an ender chest or the vault.** No path walks a container. The one accessory pickup handler
  (`onAccessoryPickedUp`) only refuses a mob's pickup. So it keeps "Clump of Gold" and its two flair lines until a player
  carries it and rejoins, or it passes through `/rpg refresh` or the enchant, anvil or grindstone menus (each re-mints or
  re-renders). It still works the same, because everything keys on its id, which did not change.

### N6. Frozen files that name the old display name — LISTED, NOT EDITED

- `docs/gates/GATE-accessory-stack.md`: its predictions are HELD `name="Clump of Gold"` (CG1, CG6) and the
  `rpg stats` lines `  Clump of Gold: ...`. **A re-run of CG1, CG6 or the stats rows would now read "Piglin Belt".**
- `docs/gates/GATE-blaze-lantern.md`: CU1's HELD `name="Clump of Gold"` and its two flair lines. **A re-run would read
  the new name, and the lore would be without the flair block.**
- `docs/gates/GATE-tools.md` (one mention, citing CU1).
- `paper/src/main/resources/selftest/GATE-accessory-stack.yml`: its header comment, a `tell:`, and the `ask:` "... for the
  Clump of Gold?". `AccessoryStackGateCommandTest` pins that ask's text verbatim, unchanged.
- `paper/src/main/resources/selftest/GATE-blaze-lantern.yml` (CU1's comment) and `selftest/index.yml` (a comment).
- Plans, historical and not edited: `docs/plans/PLAN-clump-of-gold.md`, `docs/plans/PLAN-accessory-multi-enchant.md`.

## I1 TO I4. THE FIRE SYMBOL BECOMES A PACK ICON: THE READS (pack/a-fire-icon, the seat's brief of 2026-12-13)

Ben: *"we can start with the fire symbol"*. Every client fact below is READ from the **26.3 client jar** on this machine,
`.minecraft/versions/26.3/26.3.jar` (SHA-256 `4508d006323f24fa02876310c192d739af56516eb259000ac50f0909a68c9a2d`),
opened read-only: entries copied out to a scratch folder and read with the JDK's `javap` (JDK 26.0.1). The jar is not
obfuscated, so the names below are its own. PacketEvents facts are READ from `packetevents-api-2.14.0-sources.jar`, the
pinned version.

### I1. How a pack adds its own font — READ

**In plain words:** a pack adds a font by putting a small file in a `font` folder, which says "this character is this
picture". Our font is `rpg:icons`, its file is `assets/rpg/font/icons.json`, and its one picture is
`assets/rpg/textures/font/fire.png`. The game's own letters and digits are drawn from an 8-pixel-tall grid with the
baseline one pixel up from the bottom, so our picture uses the same numbers and stands exactly as tall as a digit.

- **READ: where the font file lives.** `FontManager`'s static initialiser: `FONT_DEFINITIONS =
  FileToIdConverter.json("font")`, listed with `listMatchingResourceStacks` over every namespace. So font `rpg:icons` is
  the file `assets/rpg/font/icons.json`, and a pack may add a font in its own namespace without touching
  `assets/minecraft`.
- **READ: a bitmap provider's fields.** `BitmapProvider$Definition`'s codec (`lambda$static$2`): `file` (an identifier,
  required), `height` (int, optional, **default 8**: `bipush 8` then `optionalFieldOf`), `ascent` (int, required),
  `chars` (a list of strings, required). `validate` refuses a provider whose `ascent > height`. `validateDimensions`
  refuses an empty grid and rows of unequal length.
- **READ: where its texture lives.** `BitmapProvider$Definition.load` offsets 0-6: `file.withPrefix("textures/")`. So
  `"file": "rpg:font/fire.png"` is `assets/rpg/textures/font/fire.png`.
- **READ: how a picture is scaled and how wide it is.** `load` offsets 38-69: each cell is the image's width over the
  number of columns and its height over the number of rows, and the scale is `height / cell height`. The advance
  (offsets 164-219) is `(int)(0.5 + inked width x scale) + 1`, the inked width measured from the picture's own
  transparent columns (`getActualGlyphWidth`, which reads `getLuminanceOrAlpha`).
- **READ: what the vanilla digits use.** `assets/minecraft/font/default.json` references `minecraft:include/default`;
  in it, the provider for `minecraft:font/ascii.png` (which holds `0` to `9`) declares `"ascent": 7` and **no
  `height`, so 8**. `ascii.png` is 128x128 (16x16 cells, so 8x8 each). Measured on its pixels: every digit `0`-`9` is
  inked on **rows 0-6 and columns 0-4** of its 8x8 cell, row 7 left empty.
- **So, INFERRED from those reads:** a provider with `height 8`, `ascent 7` and an 8x8 picture inked on rows 0-6 is drawn
  in the same box as a digit, standing on the same baseline. Not yet seen on a screen; a boot shows it.

### I2. A bitmap glyph takes the colour of its text — READ

**In plain words:** yes. The game multiplies the picture by the text's colour, so a white picture comes out in exactly
the colour the text asks for. Fire's flame is drawn white and `<gold>` paints it, as the triangle was painted.

- **READ: the colour comes from the text's style.** `Font$PreparedTextBuilder.accept(int, Style, BakedGlyph)` offsets
  14-23: `style.getColor()` through `getTextColor`, passed to `BakedGlyph.createGlyph` as the glyph instance's colour.
  No branch on the kind of glyph. `BakedSheetGlyph.renderChar` writes `GlyphInstance.color()` to the vertex.
- **READ: the shader multiplies.** `assets/minecraft/shaders/core/text.fsh`: `color = texColor * vertexColor *
  ColorModulator`. `text.vsh` passes the vertex colour through (times the lightmap in the world, unchanged when
  `IS_SEE_THROUGH` is defined). A white texel times gold is gold.
- **INFERRED:** the damage number's display is see-through (`PacketDamagePopupSender`'s style byte `0x07`), so its glyph
  takes the see-through variant of the same shader; the multiplication is the same line either way.

### I3. How a damage number reaches the client, and whether a font on one child survives — READ

**In plain words:** the number is a floating text entity that only the hitter's client knows about. Its text travels as
one piece of styled text with its parts kept separate, and each part keeps its own font. So the flame can be in our font
while the digits stay in the normal one. No PacketEvents listener is on this path.

- **READ, our code:** `DamagePopupManager.onChange` builds the text with `DamageNumberText.of(amount, crit, symbol)`,
  `symbol` being the element's `damage_symbol` parsed once at load (`ElementLoader`). It hands it to
  `PacketDamagePopupSender.spawn`, which SENDS a `TEXT_DISPLAY` spawn packet and a metadata packet whose index 23 is
  `EntityDataTypes.ADV_COMPONENT` carrying that component, through `PacketEvents.getAPI().getPlayerManager().sendPacket`.
  That is PacketEvents writing a packet we built, not a listener; this PR adds or changes no listener.
- **READ, PacketEvents 2.14.0:** `ADV_COMPONENT` writes with `PacketWrapper::writeComponent`, which on a server newer
  than 1.20.3 calls `writeComponentAsNBT`, then `AdventureSerializer.asNbtTag`, then `AdventureNBTSerializer`. Its
  `serializeComponent` writes each component's own style (`serializeStyle`, which writes `"font"` when `style.font()` is
  set) and then each child through `serializeComponentList`, which calls `serializeComponent` again. **So a font set on
  one child is written on that child alone.**
- **READ, the 26.3 client:** `Style$Serializer`'s codec reads `"font"` with `FontDescription.CODEC`.
- **READ, our code, the composition:** `DamageNumberText.of` returns an EMPTY root with no style, then the symbol, a gap
  and the number as siblings. Fire's symbol is `<gold><font:rpg:icons>\uE000</font></gold>`, so the font is inside the
  symbol's own subtree. `DamageNumberTextTest.theSHIPPEDFireMarkDrawsInTheIconFontAndTheDIGITSDoNot` asserts, on the
  shipped file, the font and colour each run of text INHERITS: the flame in `rpg:icons` and gold, the gap and the digits
  in no font.
- **UNVERIFIED until a boot:** that the flame is seen on a client over a mob. Nothing here has been rendered.

### I4. pack.mcmeta needs no change — READ, with one INFERRED step

**In plain words:** no. The pack's version line already matches 26.3, and fonts are found by their folder, not by
anything in that file.

- **READ:** the 26.3 client's `SharedConstants.RESOURCE_PACK_FORMAT_MAJOR = 97`, `_MINOR = 1`, which is the pack's
  `min_format` and `max_format` (`[97, 1]`; `MiningPackTest.packMcmetaDeclaresExactly97Point1`).
- **READ:** fonts are found by listing `font/*.json` (I1), not through any metadata section.
- **INFERRED:** no `pack.mcmeta` section turns fonts on or off. The metadata section codecs were not read one by one.

### F2. The picture, and what Ben draws

- **BEN 2026-12-13, "Here is the fire particle".** Now Ben's own 8x8 picture (pack/d-fire-flame-art, D1 below). The
  seat's stand-in it replaced, as it was: an 8x8 PNG, 97 bytes, a white flame on transparent, inked on rows
  0-6 and columns 0-4 (the digits' box, I1), row 7 empty. Made by a 48-line Java file run once from a scratch folder and
  not committed: it measured `ascii.png`'s digits, set the pixels, wrote the PNG with `ImageIO` and read it back.
- **To redraw it, Ben draws at 8x8**, white on transparent, the flame on the top 7 rows with the bottom row empty, and
  replaces `assets/rpg/textures/font/fire.png`. **INFERRED from I1's scale:** a 16x16 drawing (the bottom 2 rows empty)
  also works with no change to `icons.json`, drawn at the same size in finer pixels. Any colour he draws is multiplied by
  gold (I2), so a picture that is not white comes out darker.
- `ElementIconsPackTest.everyPictureTheFontNamesIsInThePackAndInPackBytesList` checks every pixel is white or
  transparent; a coloured redraw will need that row restated, on Ben's word.

### F5. The pack's fingerprint moved on purpose

- **Before:** sha1 `a4d838ebdb29f0891f7148d9a87bac192154e96c`, 19,822 bytes (read with `sha1sum` and `ls -l` on
  `live-bundle/pack/rpg-pack.zip`, built from master `9e1b9125`). **After:** sha1
  `e351db894bbffd125a1051609b776cd79363a27f`, 20,329 bytes (printed by `PackBytes`' own `main` from this branch's
  `paper/target/classes`). Built the same way: `PackBytes.FILES` in order, the fixed 1980-02-01 entry stamps.
- `docs/LIVE-SERVER.md`, *Updating to a new build*, step 4, already says it, so it is unchanged: *"If `pack_sha1=` in
  the new `BUNDLE.txt` differs from the old one, the pack changed: upload the new `rpg-pack.zip`, so the link gives the
  new file; in Server Settings, change `resource-pack-sha1` to the new fingerprint."*

## G1 AND G6. BEN'S SKIN FOR THE GILDED BOW: THE READS (pack/b-gilded-bow-skin, the seat's brief of 2026-12-13) — APPENDED

**Marked:** appended 2026-12-13. Nothing above is edited. The table row on the short bows' pull frames (T6) above still
describes the rule as it stood then; the rule as built now is in `BowModels`' javadoc, under G3.

### G1. How a vanilla bow is drawn, held and stepped through its pull — READ

**In plain words:** a vanilla bow is four flat pictures. The rest model carries the way it is held in each hand; the
three pulling models borrow that from the rest model and change only the picture. While the bow is drawn, the client
counts the ticks it has been held, multiplies by 0.05, and changes picture at 0.65 and at 0.9: that is 13 and 18 ticks.

- **Source:** the 26.3 client jar, `%APPDATA%/.minecraft/versions/26.3/26.3.jar` (41,483,720 bytes), read only, with
  `unzip -p` and `javap -c -p` from the JDK under `.jdks`. Nothing in it was changed.
- **READ, `assets/minecraft/items/bow.json`:** a `minecraft:condition` on `minecraft:using_item`. Not in use:
  `minecraft:item/bow`. In use: a `minecraft:range_dispatch` on `minecraft:use_duration` with `"scale": 0.05`, the
  fallback `minecraft:item/bow_pulling_0`, then `bow_pulling_1` at threshold 0.65 and `bow_pulling_2` at 0.9. This is
  the shape the pack's `short_bow.json` and `withered_shortbow.json` already copy, with only the scale changed.
- **READ, `assets/minecraft/models/item/bow.json`:** parent `item/generated`, `layer0` `item/bow`, and four display
  transforms. Third person, right hand: rotation `[-80, 260, -40]`, translation `[-1, -2, 2.5]`, scale `0.9`. Third
  person, left hand: rotation `[-80, -280, 40]`, the same translation and scale. First person, right hand: rotation
  `[0, -90, 25]`, translation `[1.13, 3.2, 1.13]`, scale `0.68`. First person, left hand: rotation `[0, 90, -25]`, the
  same translation and scale. **READ, `assets/minecraft/models/item/generated.json`:** parent `builtin/generated`,
  `gui_light` `front`, and its own `ground`, `head`, `thirdperson_righthand`, `firstperson_righthand` and `fixed`
  transforms. **INFERRED, the merge code not read:** the bow's own hand transforms replace `item/generated`'s for
  those four slots, and the ground, head and item-frame placement come from `item/generated`. Either way, our rest
  model has the same parent and the same display as vanilla's bow, so it is placed as a vanilla bow is.
- **READ, `assets/minecraft/models/item/bow_pulling_0.json`, `_1`, `_2`:** each is parent `minecraft:item/bow` and one
  texture, `layer0` `minecraft:item/bow_pulling_N`. Nothing else. So every pull frame is held exactly as the rest bow.
- **READ, the thresholds, `RangeSelectItemModel.update`:** the property's value is multiplied by `scale` (a `fmul`),
  then `lastIndexLessOrEqual` picks the last threshold at or below it; none at or below means the fallback.
  `UseDuration.get` returns the stack's use duration minus the remaining use ticks, which is the ticks held so far, and
  0 for a stack the holder is not using.
- **EXECUTED, not derived:** the same float arithmetic (`t * 0.05f` against `0.65f` and `0.9f`) over 0 to 21 ticks
  gives `pulling_0` at 0 to 12, `pulling_1` at 13 to 17, `pulling_2` from 18.
- **So, the Gilded Bow (draw_ticks 20):** its definition's scale is 0.05, vanilla's own, and its frames change at the
  same 13 and 18 ticks as a vanilla bow's. Its definition is vanilla's `items/bow.json` with only the four model names
  changed (the file's only other difference is a final newline, which the pack's two short bows also end with). Its
  rest model is vanilla's `models/item/bow.json` and its three pulling models are vanilla's `bow_pulling_N.json`, each
  with only the `layer0` picture changed (checked with `diff` against the jar's files). `BowModelsTest` holds both.

### G6. What a Gilded Bow minted before this change shows — READ

**In plain words:** one he carries gets the new look at his next join (or at `/rpg refresh`). One left in a chest, an
ender chest or on the ground keeps the plain vanilla bow until he carries it and rejoins.

- **READ, `RpgListeners`' join handler:** it calls `GearRefresher.refresh` for the joining player.
- **READ, `GearRefresher.refresh`:** it walks the player's own inventory (`getContents()`) and re-mints every weapon
  tagged with a known id, through `GearItems.remint` and then `WeaponItems.remint`, which calls `mint` from scratch.
  `mint` sets `BowModels.modelOf(weapon)` as the item model, so the fresh item has `rpg:bow/gilded_bow`.
- **READ, `GearItems.carryInstanceData`:** it carries the id, wear, enchants, quiver, gear score and trim. It does NOT
  carry the item model, so the old item's empty model is not copied over the new one.
- **READ:** nothing else re-mints chests, ender chests or dropped items.
- **UNVERIFIED until a boot:** that the client draws the four pictures, at rest and through the draw.

## X1, X5, X7 AND X8. BEN'S SKIN FOR THE GILDED CROSSBOW: THE READS (pack/c-gilded-crossbow-skin, the seat's brief of 2026-12-13) — APPENDED

**Marked:** appended 2026-12-13. Nothing above is edited. Ben: *"I have these for the gilded Crossbow"*; *"I just made
all of the pictures because I wasn't sure which ones we use. we don't have to change how it looks."* This is a re-skin:
nothing about how a crossbow behaves, or when it changes picture, was built.

**How it was read.** Client facts: the 26.3 client jar, `%APPDATA%/.minecraft/versions/26.3/26.3.jar` (41,483,720
bytes, SHA-256 `4508d006323f24fa02876310c192d739af56516eb259000ac50f0909a68c9a2d`), read only: entries copied out to
the scratchpad with `unzip`, classes read with `javap -c -p` from the JDK under `.jdks` (26.0.1). Server facts: the
pinned `run/versions/26.3/paper-26.3.jar`, the same way. Our code at this PR's base, `119c88ac`.

### X1. How a vanilla crossbow picks its picture, and how it is held — READ

**In plain words:** a vanilla crossbow has six pictures. If it is loaded with an arrow it shows the arrow picture; if
loaded with a firework, the firework picture. Otherwise, while the player is pulling it, it steps through three pulling
pictures; and when nothing is happening it shows the standby picture. The standby model sets how it is held in each
hand; the other five borrow that and change only the picture.

- **READ, `assets/minecraft/items/crossbow.json`:** a `minecraft:select` on `minecraft:charge_type`. Case `arrow`:
  `minecraft:item/crossbow_arrow`. Case `rocket`: `minecraft:item/crossbow_firework`. Fallback: a `minecraft:condition`
  on `minecraft:using_item`. Not in use: `minecraft:item/crossbow`. In use: a `minecraft:range_dispatch` on
  `minecraft:crossbow/pull`, fallback `minecraft:item/crossbow_pulling_0`, then `crossbow_pulling_1` at threshold 0.58
  and `crossbow_pulling_2` at 1.0. No `scale` (so 1).
- **READ, `Charge.get` (`client/renderer/item/properties/select/Charge`):** reads the stack's `CHARGED_PROJECTILES`
  component. Absent or empty: `NONE` (neither case matches, so the fallback). Contains a firework rocket: `ROCKET`.
  Otherwise: `ARROW`.
- **READ, `CrossbowPull.get`:** 0 when there is no holder or the crossbow is charged; otherwise
  `UseDuration.useDuration` (the ticks it has been held in use) divided by `CrossbowItem.getChargeDuration`.
  **READ, `getChargeDuration`:** `floor(1.25 x 20)`, through `EnchantmentHelper.modifyCrossbowChargingTime` (Quick
  Charge). **EXECUTED (jshell, the same float arithmetic):** the charge is 25 ticks; `pulling_0` at 0 to 14 ticks,
  `pulling_1` at 15 to 24, `pulling_2` from 25.
- **READ, `assets/minecraft/models/item/crossbow.json`:** parent `item/generated`, `layer0` `item/crossbow_standby`, and
  four display transforms. Third person, right hand: rotation `[-90, 0, -60]`, translation `[2, 0.1, -3]`, scale `0.9`.
  Third person, left hand: rotation `[-90, 0, 30]`, the same translation and scale. First person, right hand: rotation
  `[-90, 0, -55]`, translation `[1.13, 3.2, 1.13]`, scale `0.68`. First person, left hand: rotation `[-90, 0, 35]`, the
  same translation and scale. Ground, head and item-frame placement come from `item/generated`, as G1 records for the
  bow (INFERRED there, the merge code not read).
- **READ, `crossbow_pulling_0.json`, `_1`, `_2`, `crossbow_arrow.json`, `crossbow_firework.json`:** each is parent
  `minecraft:item/crossbow` and one texture, `layer0` `minecraft:item/crossbow_<name>`. Nothing else.
- **So, the Gilded Crossbow (X2):** its definition `rpg:crossbow/gilded_crossbow` is vanilla's `items/crossbow.json`
  with only the six model names changed, byte for byte otherwise (checked with `diff` against the jar's file; no final
  newline, as vanilla's). Vanilla's firework case names Ben's ARROW model, since he drew no firework picture. Its rest
  model is vanilla's `models/item/crossbow.json` with only `layer0` changed (to his standby picture), and its four other
  models are vanilla's `crossbow_pulling_N.json` and `crossbow_arrow.json`, each with only `layer0` changed. `BowModelsTest`
  holds both, value for value.

### X5. Which of Ben's five pictures a player will see — READ, INFERRED and UNVERIFIED, each marked

**In plain words, for Ben:** almost always the **standby** picture: in the hand, in the inventory, while a shot fires
and while it reloads. The **first pulling** picture may **flash briefly** when right click is pressed with the crossbow
in the main hand and arrows in the inventory. The **second and third pulling** pictures would only show for a Gilded
Crossbow held in the **off hand** and pulled there. The **arrow** picture **cannot appear** with how our crossbow works
today.

- **In the hand, idle; and in the inventory: STANDBY. READ.** Nothing loads it (`CHARGED_PROJECTILES` is never set: see
  the arrow line below), and it is not in use, so the definition falls to `on_false`: Ben's standby model.
- **During a reload: STANDBY. READ.** A crossbow is reloaded by LEFT click (`crossbow.yml`'s header, the Ranger rework);
  left click never puts an item in use, and the magazine is our own count on the item (`QuiverItems`), not
  `CHARGED_PROJECTILES`.
- **While right click is held, main hand: STANDBY, with at most a brief flash of PULLING 0. READ in its parts, the
  sum INFERRED, what is on screen UNVERIFIED until a boot.**
  - READ, the client (`MultiPlayerGameMode.useItem`'s lambda): it calls `ItemStack.use` on its OWN copy before the
    server answers. READ, `CrossbowItem.use`: an uncharged crossbow calls `startUsingItem` if `getProjectile` finds
    ammunition (arrows in the inventory; a creative player always has some), otherwise it returns `FAIL` and nothing
    starts. So with arrows, the client starts a pull on its own.
  - READ, ours: `RpgListeners.onRightClick` cancels the main-hand press of any weapon that binds `right_click`, which
    the Gilded Crossbow does. READ, Paper (`ServerGamePacketListenerImpl.handleUseItem`): a denied use calls
    `ServerPlayer.resyncUsingItem`, which resends the player's `DATA_LIVING_ENTITY_FLAGS` to that player
    (`resendPossiblyDesyncedDataValues`). READ, the client (`LivingEntity.onSyncedDataUpdated`): flags that say "not
    using" while it holds a use item clear it. So the predicted pull is ended when the server's answer arrives.
  - INFERRED: that answer takes about one round trip, far short of the 15 ticks `pulling_1` needs, so only `pulling_0`
    can show, and only for that moment. Whether a held right click repeats the press, and so repeats the flash, was not
    read here. Without arrows in the inventory (survival), nothing flashes.
- **While right click is held, off hand: all three PULLING pictures, then STANDBY. INFERRED, UNVERIFIED.**
  `onRightClick` leaves the off hand to vanilla, so the server lets the pull run. What it shows then follows from X1's
  thresholds; at full pull the load is refused (`onWeaponCrossbowLoad` cancels `EntityLoadCrossbowEvent` for every
  weapon id with no `shot` trigger, which includes this one; READ), so it returns to standby. The vanilla off-hand
  chain itself is INFERRED, as that handler's own javadoc says.
- **The ARROW picture: NEVER, today. READ.** It shows only when `CHARGED_PROJECTILES` holds an item. Nothing in our main
  code writes that component (`grep` for `CHARGED_PROJECTILES`, `ChargedProjectiles` and `setChargedProjectiles` finds
  only a read in `VanillaShots`). Vanilla's own load is the one other writer (`tryLoadProjectiles`, called server-side
  only, from `onUseTick` under `!isClientSide`), and it is cancelled for this weapon. The firework case, which also
  shows Ben's arrow, is unreachable for the same reason.

### X7. The pack's fingerprint moved on purpose

- **Before:** sha1 `71c536576d9daa5c0c1a33ad0f4745bc9ad4224f`, 24,537 bytes (pack/b-gilded-bow-skin's G5). **After:**
  sha1 `cd32dd7f6062fa5849913665b18e3082f0e5225e`, 30,710 bytes (printed by `PackBytes`' own `main` from this branch's
  shaded jar, and the zip's `sha1sum` agrees). 53 files, 42 before: + 1 item definition, 5 models and Ben's 5 pictures.
  `pack.mcmeta` is unchanged, and nothing under `assets/minecraft` is added.
- Restated with it, each naming the change: `GildedWeaponsContentTest.PACK_SHA1` (and B3's look test, renamed
  `b3_theGildedSlingshotBorrowsTheSlingshotsModel_andTheGildedBowAndCrossbowWearBensSkins`), `MiningPackTest`'s file
  count (42 -> 53) and text-file count (28 -> 34), and `WeaponModelsPackTest`'s walk.

### X8. What a Gilded Crossbow minted before this change shows — READ

**In plain words:** the same as the Gilded Bow (G6). One he carries gets the new look at his next join (or at
`/rpg refresh`). One left in a chest, an ender chest or on the ground keeps the plain vanilla crossbow until he carries
it and rejoins.

- **READ:** G6's path is unchanged at this PR's base: the join handler calls `GearRefresher.refresh`, which re-mints
  every weapon in his own inventory through `GearItems.remint` and `WeaponItems.remint`, which starts from `mint`.
  `mint` sets `BowModels.modelOf(weapon)`, which now gives `rpg:crossbow/gilded_crossbow`.
- **READ:** `GearItems` names no item model, so the old item's empty model is not carried over the new one; and the
  only weapon item-model writers in main code are `mint`'s two lines (`grep setItemModel`), so no magazine or reload
  write removes it.
- **UNVERIFIED until a boot:** that the client draws Ben's standby picture, held as a vanilla crossbow is.

## D1 TO D3. BEN'S FLAME REPLACES THE STAND-IN FIRE ICON (pack/d-fire-flame-art, the seat's brief of 2026-12-13) — APPENDED

**Marked:** appended 2026-12-13. Above, only F2's first bullet was retagged from SEAT PLACEHOLDER ART to Ben's words (the
brief's A1); the rest of F2 describes the stand-in, and its *To redraw it* bullet (bottom row empty, ascent unchanged) no
longer describes the shipped picture. This section does.

### D1. The picture is Ben's file, byte for byte

- Ben: *"Here is the fire particle"*, `Fire_Particle.png`, copied from his Downloads folder to
  `assets/rpg/textures/font/fire.png` with `cp`; `cmp` reports them identical. **8x8, 245 bytes, SHA-256
  `09bf7c895d9eba444804610dfc3a020c3a46033231ec95995845c0c07781a312`**, the seat's figures. Every inked pixel is
  `#FFFFFF` at alpha 255; it inks all eight rows and all eight columns:

  ```
  ..#.#..#
  #...##..
  ...###..
  ..#####.
  .######.
  .######.
  .#####..
  ..###...
  ```
- `ElementIconsPackTest.theFlameIsBensPictureByteForByte` pins the size and SHA-256.

### D2. The icon is raised one pixel — the seat's ruling; the ascent is SEAT PLACEHOLDER 2026-12-13, OPEN FOR BEN

- `icons.json`'s provider: `height 8`, **`ascent 8`** (was 7). I1: the client refuses only `ascent > height`.
- **MEASURED 2026-12-13** from the 26.3 client jar's `assets/minecraft/textures/font/ascii.png` (a scratch Java file,
  not committed): every digit `0`-`9` inks rows 0-6 of its 8x8 cell, as I1 read.
- **EXECUTED** in `ElementIconsPackTest.theFlameIsDrawnAtTheDigitsSizeAndItsLowestRowLandsOnTheDigitsLowestRow`, one rule
  for both pictures (row `r` spans `r - ascent` to `r + 1 - ascent` from the baseline, at scale 1): the flame, inked 0-7 at
  ascent 8, spans -8 to 0; the digits, inked 0-6 at ascent 7, span -7 to 0. Same bottom, flame's top one pixel higher.
  `ascii.png` is Mojang's and not in the repo, so the digits' rows are carried in the test as READ figures.
- **INFERRED:** at the old ascent 7, Ben's bottom row would hang one pixel below the digits. **UNVERIFIED until a boot:**
  how it looks on a client.

### D3. The pack's fingerprint moved on purpose

- **Before:** sha1 `cd32dd7f6062fa5849913665b18e3082f0e5225e`, 30,710 bytes (X7). **After:** sha1
  `989455fa20676cda14b30d94376c141a27e35503`, 30,848 bytes (printed by `PackBytes`' own `main` from this branch's shaded
  jar; the zip's `sha1sum` agrees). 53 files, as before: one picture and one font file changed in place.
- Restated with it: `GildedWeaponsContentTest.PACK_SHA1`.

## R1 AND R6. BEN'S SLINGSHOT PICTURE AT REST (pack/e-slingshot-rest, the seat's brief of 2026-12-14) — APPENDED

**Marked:** appended 2026-12-14. Nothing above is edited. Ben: *"I have this image for the Slingshot but before I build
any of the phases for it. I want to see it in game"*. Only the resting look changes: the three wind-up frames are still
vanilla's bow pulling frames, because Ben has not drawn his own.

### R1. How vanilla's stick is drawn and held — READ

**In plain words:** a stick is one flat picture held the way a tool is held (a sword, a pickaxe): angled up in the hand.
The slingshot at rest now uses that same model with only the picture swapped for Ben's, so it is held exactly as the
stick was.

- **Source:** the 26.3 client jar, `%APPDATA%/.minecraft/versions/26.3/26.3.jar` (41,483,720 bytes, SHA-256
  `4508d006323f24fa02876310c192d739af56516eb259000ac50f0909a68c9a2d`), read only: entries copied out to the scratchpad
  with `unzip`. Nothing in it was changed.
- **READ, `assets/minecraft/items/stick.json`:** one `minecraft:model`, `minecraft:item/stick`. (Our slingshot's
  definition already named this model at rest; it is the model, not the definition, that is copied.)
- **READ, `assets/minecraft/models/item/stick.json`:** parent `minecraft:item/handheld`, one texture, `layer0`
  `minecraft:item/stick`. Nothing else; the file ends without a final newline.
- **READ, `assets/minecraft/models/item/handheld.json`:** parent `item/generated`, and four display transforms. Third
  person, right hand: rotation `[0, -90, 55]`, translation `[0, 4.0, 0.5]`, scale `0.85`. Third person, left hand:
  rotation `[0, 90, -55]`, the same translation and scale. First person, right hand: rotation `[0, -90, 25]`,
  translation `[1.13, 3.2, 1.13]`, scale `0.68`. First person, left hand: rotation `[0, 90, -25]`, the same translation
  and scale. **READ, `item/generated`** as G1 records it: parent `builtin/generated`, `gui_light` `front`, and its own
  `ground`, `head`, `thirdperson_righthand`, `firstperson_righthand` and `fixed` transforms.
- **INFERRED, the merge code not read (as G1):** `handheld`'s four hand transforms replace `item/generated`'s for those
  slots, and the ground, head and item-frame placement come from `item/generated`. Either way, our model has the same
  parent as vanilla's stick and no display of its own, so it is placed as the stick is.
- **So, the pack's `models/item/slingshot/slingshot.json`** is vanilla's `models/item/stick.json` with only `layer0`
  changed to `rpg:item/slingshot/slingshot` (checked with `diff` against the jar's file: one line differs, the final
  newline is absent in both). `SlingshotContentTest.theAtRestModelIsVanillasStickModelWithOnlyThePictureChanged` holds
  it. The definition's `on_false` now names it; nothing else in the definition changed
  (`SlingshotContentTest.theDefinitionChangesOnlyItsAtRestModel`, compared whole).
- **Ben's picture:** `slingshot.png` from his Downloads folder, copied with `cp`; `cmp` reports them identical.
  **16x16, 504 bytes, SHA-256 `3bf320096ea6cbd809a160f75d2172f5971b715eb7f97a059f712b90981f2a41`**, the seat's figures.
  `SlingshotContentTest.thePictureIsBensFileByteForByte` pins them.
- **Both slingshots:** the Slingshot mints with `rpg:slingshot/slingshot`; the Gilded Slingshot borrows it
  (`model: slingshot`, B3). `WeaponModelsPackTest` walks both to the new model and picture.
- **UNVERIFIED until a boot:** that the client draws Ben's picture at rest, held as the stick was; that a slingshot
  carried at join changes (the same re-mint as G6, not re-read here).

### R6. The pack's fingerprint moved on purpose

- **Before:** sha1 `989455fa20676cda14b30d94376c141a27e35503`, 30,848 bytes, 53 files (D3). **After:** sha1
  `382ea14fc7708d369098c1f8b902b1c74f0febef`, 31,826 bytes, 55 files (printed by `PackBytes`' own `main` from this
  branch's shaded jar; the zip's `sha1sum` agrees): + one model, + Ben's picture; the definition changed in place.
- Restated with it: `GildedWeaponsContentTest.PACK_SHA1`; `MiningPackTest.theFileListIsExactlyTheTree` (53 -> 55);
  `MiningPackTest.theTextFilesAreLfSoTheHashDoesNotDependOnTheCheckout` (34 -> 35); `WeaponModelsPackTest`'s walk
  (+ the model, + the picture).

## SP1 TO SP7. VANILLA'S SPEARS, BEFORE THEY BECOME WEAPONS OF OURS (melee/a-spear-reads, the seat's brief of 2026-12-14) — APPENDED, READS ONLY, NOTHING BUILT

Ben, 2026-12-14: *"I looked at it and i'm going to make some tweaks and send the other phases later. In the mean time,
I'd like to mint spears and bring them up to speed."* The seat's brief asks P1 to P7; they are answered here as SP1 to
SP7, because this file already has a P9 and a P10. Every line number is at `139d1201` (`pack/e-slingshot-rest`).
Paths: `P/` is `paper/src/main/java/io/github/butterflysmp/rpg/paper/`, `C/` is
`core/src/main/java/io/github/butterflysmp/rpg/core/`. Each statement is marked **READ** (the code or data that does it
was read), **INFERRED** (follows from what was read, not seen directly) or **UNVERIFIED**. **The instruments:** `javap
-p -c -constants` on `run/versions/26.3/paper-26.3.jar` (its manifest: `Implementation-Version: 26.3-273-f9a9898`,
`Build-Number: 273`, the pin in `pom.xml`); the server jar's own `data/` files; `javap` on the pinned
`paper-api-26.3.build.273-stable` jar; and, for what the CLIENT sends, `javap` on `.minecraft/versions/26.3/26.3.jar`
(its `version.json` says `26.3`), extracted read-only into the scratchpad. Every per-tier number below that comes out
of float arithmetic was EXECUTED: a scratch Java program repeating the bytecode's own operations (`f * 20f` then
`(int)`, `(double)(1f / f) - 4.0`, and so on) printed them. None was worked out by hand.

### IN PLAIN WORDS (for Ben)

**What a spear is in vanilla.** There are seven, the same tiers as the swords. Next to the sword of its tier, a spear
hits much more weakly with a left click (iron: 3 against the sword's 6) and swings a little slower (iron: about once a
second, against the sword's 1.6 times). In exchange it reaches further: 2 to 4.5 blocks, where a sword reaches 0 to 3.
**A spear cannot hit anything closer than 2 blocks.** Each spear lasts exactly as long as the sword of its tier.

**Left click, the jab.** It only goes off when the attack bar is full. It hits EVERY creature on a straight line from 2
to 4.5 blocks in front of you, not just the one under the crosshair, and pushes each one back. It never knocks a rider
off. A jab into empty air still happens. It is not a normal attack: no sweep and no critical hit.

**Holding right click, the charge.** You keep your full walking and sprinting speed. For the first 0.4 to 0.75 seconds
(by tier) nothing happens. After that, every tick, the spear checks the same 2-to-4.5-block line in front of you. Three
things can happen to a creature on that line, and each has its own rule:
- **Damage** if you are closing on it at 4.6 blocks a second or more. The hit is worth 1, plus your closing speed
  times the tier's multiplier, rounded down: an iron spear closing at 8 blocks a second hits for 8. **The charge
  ignores how strong the spear is:** the material's bonus is not in it, and neither is the attack bar.
- **Knockback** if you yourself are moving at 5.1 blocks a second or more.
- **Knocking a rider off its mount** if you yourself are moving at 9 to 14 blocks a second, by tier. That is a
  galloping mount's speed, not a sprint's; what speed a sprint or a horse actually reaches was not read.

Each rule also has a time limit, counted from when the charge starts to count. Knock-off goes first (after 2.5 to 5
seconds), knockback next (5.5 to 10), damage last (8.75 to 15). One creature can be charged once every half second.
The charge can hit several creatures at once.

**A creature holding a spear** charges the same way, but at a fifth of each speed threshold. Spears turn up in vanilla
on some zombies, husks and zombie villagers; the zombie riding a naturally spawned zombie horse; some husks riding a
camel; some piglins; and some zombified piglins. **Our own Skreel already carries an iron spear.**

**Today, in our game, a plain spear is a fist.** Since the punch (#536), anything that is not a weapon of ours deals the
flat punch, 5. A jab deals 5 to EVERY mob on its line, each with its own red flash, number and push. A charge deals 5
each time it lands on a mob, at most once every half second per mob, however fast you are going. A spear-holding mob
that hits you deals its usual melee number, from what it is holding, whether it jabbed or charged.

**How a player gets one today:** crafted (a diagonal: the tier's material at top right, sticks in the middle and
bottom left); netherite by the smithing table from a diamond spear; or found in eight kinds of chest. No villager sells
one. Nothing of ours turns a vanilla spear into one of our weapons: it stays plain.

**Making it ours.** Most of the work is already there: a spear file can name a spear as its material, claim it when
crafted or picked up, and mint it. Three things would behave differently from a sword and are listed in SP6. (1) A
jab deals the full weapon damage to EVERY mob on its line. (2) The charge would deal our weapon damage on each hit,
whatever the speed. (3) A spear never builds or spends Strength, because neither the game's normal swing nor its
critical hit happens with a spear. SP7 lists, for each of the two attacks, the ways to make it deal our damage or to
switch it off.

### SP1. The seven spears as registered, each beside the sword of its tier — READ, figures EXECUTED

READ: `Items.<clinit>` registers each spear as `new Item.Properties().spear(ToolMaterial.<TIER>, nine floats)` (iron,
golden, diamond and netherite as listed; the wooden one adds `cookingFuel`, the netherite one adds `fireResistant`).
Each sword is `.sword(ToolMaterial.<TIER>, 3.0f, -2.4f)`. `Item$Properties.spear` writes the spear's ATTACK_DAMAGE
modifier as `0 + material.attackDamageBonus` and its ATTACK_SPEED modifier as `(1 / swing seconds) - 4`, both
`ADD_VALUE` on `MAINHAND`. `ToolMaterial.createSwordAttributes` writes `3 + bonus` and `-2.4`. A player's base attack
damage is 1.0 (`Player.createAttributes`, `dconst_1`, re-read) and base attack speed 4.0 (N2's read). Durability and
enchantability come from `ToolMaterial` for both kinds (`applyCommonProperties` and the first three calls in `spear`).

| tier | spear attack damage | spear attacks / s | spear reach (blocks) | sword attack damage | sword attacks / s | sword reach | durability, both | enchantability, both |
|---|---|---|---|---|---|---|---|---|
| wooden | 1.0 | 1.538 | 2.0 to 4.5 | 4.0 | 1.6 | 0 to 3.0 | 59 | 15 |
| stone | 2.0 | 1.333 | 2.0 to 4.5 | 5.0 | 1.6 | 0 to 3.0 | 131 | 5 |
| copper | 2.0 | 1.176 | 2.0 to 4.5 | 5.0 | 1.6 | 0 to 3.0 | 190 | 13 |
| golden | 1.0 | 1.053 | 2.0 to 4.5 | 4.0 | 1.6 | 0 to 3.0 | 32 | 22 |
| iron | 3.0 | 1.053 | 2.0 to 4.5 | 6.0 | 1.6 | 0 to 3.0 | 250 | 14 |
| diamond | 4.0 | 0.952 | 2.0 to 4.5 | 7.0 | 1.6 | 0 to 3.0 | 1561 | 10 |
| netherite | 5.0 | 0.870 | 2.0 to 4.5 | 8.0 | 1.6 | 0 to 3.0 | 2031 | 15 |

- **Attacks per second** are the executed doubles rounded to three places: wooden `1.5384615659713745`, stone
  `1.3333333730697632`, copper `1.1764705181121826`, golden and iron `1.0526316165924072`, diamond `0.9523810148239136`,
  netherite `0.8695652484893799`; every sword `1.5999999046325684`. READ (the operands), EXECUTED (the values).
- **Reach.** A spear carries an `ATTACK_RANGE` component, `AttackRange(min_reach 2.0, max_reach 4.5,
  min_creative_reach 2.0, max_creative_reach 6.5, hitbox_margin 0.125, mob_factor 0.5)`, the same for every tier. A
  sword carries none. With none, `LivingEntity.getAttackRangeWith` falls back to `AttackRange.defaultFor`, which is `0`
  to the wielder's `ENTITY_INTERACTION_RANGE` (registered default `3.0`, which `Player.createAttributes` does not
  override), with margin 0 and mob factor 1. READ. The spear does not change the player's interaction-range attribute;
  it replaces the reach of its own attacks. READ. How `mob_factor` scales a mob's reach was not read: UNVERIFIED.
- **Other attributes:** none. Each item carries exactly the two modifiers above. READ.
- Both kinds carry `minecraft:weapon` with item damage per attack 1 (`new Weapon(1)`). READ. A sword also carries a
  `minecraft:tool` (cobweb and sword-efficient blocks); a spear carries none. READ.
- `docs/accounts/reads-26.3.md` B011 already records that `Item$Properties.spear` did not change in fact from 26.1.2 to
  26.3 (only `SWING_ANIMATION` was renamed `ATTACK_ANIMATION`). READ.

### SP2. What a spear has that a sword does not, and what each piece does — READ unless marked

**The components `Item$Properties.spear` adds**, beyond durability, repair and enchantability, with the nine floats
mapped to their fields by reading the method (parameters `f2` to `f10` in order):

| component | value |
|---|---|
| `minecraft:damage_type` | `minecraft:spear` (`exhaustion 0.1`, `message_id "spear"`, `scaling when_caused_by_living_non_player`; in the damage-type tags `is_player_attack` and `no_knockback`) |
| `minecraft:kinetic_weapon` | `contact_cooldown_ticks 10`, `delay_ticks = (int)(f4 x 20)`, `dismount_conditions = (max (int)(f5 x 20) ticks, min_speed f6)`, `knockback_conditions = (max (int)(f7 x 20), min_speed f8)`, `damage_conditions = (max (int)(f9 x 20), min_relative_speed f10)`, `forward_movement 0.38`, `damage_multiplier f3`, use and hit sounds (the wooden spear's own pair, the others share one) |
| `minecraft:piercing_weapon` | `deals_knockback true`, `dismounts false`, attack and hit sounds |
| `minecraft:attack_range` | as SP1 |
| `minecraft:minimum_attack_charge` | `1.0` |
| `minecraft:attack_animation` | `STAB`, `(int)(f2 x 20)` ticks |
| `minecraft:use_effects` | `can_sprint true`, `interact_vibrations false`, `speed_multiplier 1.0` |

**Per tier, EXECUTED** (ticks; speeds in blocks per second, because `KineticWeapon.getMotion` is
`getKnownSpeed().scale(20.0)`):

| tier | jab animation | charge delay | knock-off: within, own speed >= | knockback: within, own speed >= | damage: within, closing speed >= | damage multiplier |
|---|---|---|---|---|---|---|
| wooden | 13 | 15 | 100, 14.0 | 200, 5.1 | 300, 4.6 | 0.7 |
| stone | 15 | 14 | 90, 13.0 | 180, 5.1 | 275, 4.6 | 0.82 |
| copper | 17 | 13 | 80, 12.0 | 165, 5.1 | 250, 4.6 | 0.82 |
| golden | 19 | 14 | 70, 13.0 | 170, 5.1 | 275, 4.6 | 0.7 |
| iron | 19 | 12 | 50, 11.0 | 135, 5.1 | 225, 4.6 | 0.95 |
| diamond | 21 | 10 | 60, 10.0 | 130, 5.1 | 200, 4.6 | 1.075 |
| netherite | 23 | 8 | 50, 9.0 | 110, 5.1 | 175, 4.6 | 1.2 |

"Within" counts from the end of the delay: `damageEntities` returns until `elapsed >= delay_ticks`, then subtracts the
delay, and `Condition.test` requires `elapsed <= max_duration_ticks`. READ.

**The left click (the jab).** READ, server and client:
- The client (`Minecraft.startAttack`, 26.3 client jar) checks `cannotAttackWithItem(stack, 0)` and sends nothing if the
  bar is short of the minimum charge. Holding a `piercing_weapon`, it calls `MultiPlayerGameMode.piercingAttack`, which
  sends `ServerboundPlayerActionPacket(STAB)`, plays the swing locally and returns. This happens BEFORE the branch on
  what the crosshair is on, so a jab at air is sent. It sends no attack packet and no `ServerboundPunchPacket`.
- The server (`ServerGamePacketListenerImpl.handlePlayerAction`, case `STAB`): a spectator returns. Then
  `cannotAttackWithItem(mainHand, 5)`: refused while `(attackStrengthTicker + 5) / delay < minimum_attack_charge`.
  The server forgives 5 ticks; the client forgives none. Otherwise `PiercingWeapon.attack(player, MAINHAND)`.
- `PiercingWeapon.attack`: amount = `getAttributeValue(ATTACK_DAMAGE)`, the TOTAL with the item's modifier. Its
  targets are `ProjectileUtil.getHitEntitiesAlong(attacker, attackRange, canHitEntity, COLLIDER)`, every one of them.
  Then `stabAttack(slot, each, amount, damage=true, knockback=dealsKnockback, dismount=dismounts)`, then `onAttack`,
  `postPiercingAttack`, the sounds, and `swingAndResetAttackStrength`.
- `canHitEntity`: not invulnerable to piercing weapons, alive, and `canBeHitByProjectile` (an `Interaction` is always
  allowed). A player target also needs `canHarmPlayer`. Never a fellow passenger of the same vehicle.
- In `Player.stabAttack`, outside a use of this hand, the amount is multiplied by `baseDamageScaleFactor()` =
  `0.2 + 0.8 x s^2`, with `s = getAttackStrengthScale(0.5)`, and the enchantment bonus by `s`. This is a sword's
  charge rule.
- **Knockback:** yes, every tier. **Knock-off:** no, every tier. **Several bodies:** yes.
- **No crit and no sweep:** both are `Player.attack`'s, and the jab never calls it (SP3). INFERRED from `Player.attack`
  being absent from the path; `Player.attack` itself was not re-read.

**Holding right click (the charge).** READ:
- `Item.use` checks components in order: `consumable` (start eating), `equippable` (swap), `blocks_attacks` (raise),
  `kinetic_weapon` (`startUsingItem`, then the use sound). **An item carrying a `consumable` never charges.**
  `getUseDuration` is `72000` and `getUseAnimation` is `SPEAR`.
- Every server tick of the use, `ItemStack.onUseTick` calls `KineticWeapon.damageEntities(stack, remaining, user,
  usedHandSlot)`. The use survives the stack in the hand being replaced by one of the same item (`updatingUsingItem`
  tests `ItemStack.isSameItem`), so our wear write-back does not end a charge. INFERRED (that `isSameItem` compares
  the item only was not re-read).
- `damageEntities`:
  - `attackerSpeed` = look direction · the attacker's motion. For a non-player passenger the motion is its root
    vehicle's; for a player it is always the player's own.
  - `factor` is 1.0 for a player and 0.2 for any other attacker.
  - The amount's base is `getAttributeBaseValue(ATTACK_DAMAGE)`, the BASE and not the total
    (`AttributeMap.getBaseValue`, re-read). Targets: the same line as the jab.
  - Per target: an `EnderDragonPart` becomes its dragon. A target stabbed by this attacker within
    `contact_cooldown_ticks` (10) is skipped, otherwise it is remembered.
  - `relative` = `max(0, attackerSpeed - look · target motion)`.
  - The three conditions are tested as `elapsed <= max`, `attackerSpeed >= min_speed x factor` and
    `relative >= min_relative_speed x factor`.
  - If any holds: `stabAttack(slot, target, (float)base + floor(relative x damage_multiplier), damage, knockback,
    dismount)`.
- In `Player.stabAttack`, while the player is using this very hand, the charge scaling above is SKIPPED: **the attack
  bar does not touch the charge.** The enchantment bonus is added unscaled. READ.
- A charge's amount is `1.0 + floor(relative x multiplier)` for a player with no base change, plus enchantments.
  EXECUTED at closing speeds 4.6, 8, 12 and 16 b/s: wooden 4/6/9/12, stone 4/7/10/14, copper 4/7/10/14, iron
  5/8/12/16, golden 4/6/9/12, diamond 5/9/13/18, netherite 6/10/15/20. **The material's attack bonus is not in it.**
- **Knock-off:** `stopRiding` on a target that is a passenger, unless its type is tagged
  `cannot_be_dismounted_by_item_usage` (the tag holds only `minecraft:interaction`, READ).
- **Movement while held:** `can_sprint true`; the client reads `use_effects.speed_multiplier` in
  `LocalPlayer.itemUseSpeedMultiplier`. That 1.0 means no slowdown is INFERRED from the name; the method's body was not
  read. What `forward_movement 0.38` does: UNVERIFIED (no server class reads it beyond its own record).
- **Several bodies:** yes. **Cooldowns:** the 10-tick contact cooldown per target; the delay; each condition's window.
  There is no cooldown between charges and no attack-bar gate. Releasing does nothing; a held use lasts up to 72000
  ticks (INFERRED: nothing in `damageEntities` ends it).

**Lunge**, the spear's own enchantment (`data/minecraft/enchantment/lunge.json`; `supported_items
#minecraft:enchantable/lunge` = `#minecraft:spears`; max level 3). On `post_piercing_attack`, if the user is not
riding, not gliding, not in water, and is in creative or has food at 7 or more, it: wears the item 1; adds exhaustion 4
per level; pushes the user forward 0.458 per level; plays a lunge sound. READ. Spears are also in
`#minecraft:enchantable/melee_weapon` and `/durability`. READ.

### SP3. The server path of each attack, and the mobs that carry one — READ unless marked

**The jab:** `handlePlayerAction(STAB)` -> `PiercingWeapon.attack` -> `Player.stabAttack` per body. **The charge:**
`LivingEntity.updatingUsingItem` -> `ItemStack.onUseTick` -> `KineticWeapon.damageEntities` -> `Player.stabAttack` per
body. `Player.stabAttack`, in order:
1. Paper's **`PrePlayerAttackEntityEvent`** `(player, target, willAttack = !cannotAttack(target))`. Cancelled, or
   `cannotAttack`: return false, and nothing happens to that body.
2. `source = createAttackSource(stack)` = `stack.getDamageSource(player)`: the item's `damage_type`, so
   `minecraft:spear`, caused by the player.
3. The enchantment bonus and the charge scaling of SP2.
4. If damage applies: **`target.hurtOrSimulate(source, amount)`**. For a living target that is the damage path that
   raises Bukkit's event. `CraftEventFactory.handleEntityDamageEvent` picks the cause: the damager is
   `eventEntityDamager()`, else `getDirectEntity()` (the player). With a damager, the default is `ENTITY_ATTACK`,
   replaced only by `knownCause()` or one of a fixed list of types (fireworks, explosions, projectiles, thorns, sonic
   boom, falling blocks, lightning, dragon breath, magic). `spear` is not in that list, and nothing on this path sets a
   known cause. **So both attacks raise `EntityDamageByEntityEvent`, cause `ENTITY_ATTACK`, damager the player.** READ,
   with one INFERRED step: that the event raised with a damager is the `EntityDamageByEntityEvent` subclass, which the
   sword path through the same factory already shows in game. For a non-living target,
   `CraftEventFactory.handleNonLivingEntityDamageEvent`.
5. If knockback applies: `causeExtraKnockback` twice (0.4, then `getKnockback`), each through
   `LivingEntity.knockback(..., EntityKnockbackEvent.Cause.ENTITY_ATTACK)`. The hurt itself pushes nothing, because
   `spear` is in `no_knockback`. READ (that `no_knockback` suppresses the hurt's own push is INFERRED from the tag's
   name).
6. Knock-off, then `attackVisualEffects`, `setLastHurtMob`, `itemAttackInteraction` (the item's `hurtEnemy` and
   `postHurtEnemy`, which is where vanilla wear would land), stats and hearts, and food exhaustion
   `EntityExhaustionEvent.ExhaustionReason.ATTACK`.

- **`Player#attack` is never called by either.** `handleAttack` (the ordinary attack packet) skips everything when the
  main-hand item `has(PIERCING_WEAPON)`, and a spear's client does not send that packet for a left click anyway (SP2).
  READ.
- **The attack bar:** the jab is gated by it (`minimum_attack_charge 1.0`, 5 ticks' grace on the server), scaled by
  it, and resets it. The charge is neither gated nor scaled by it, and does not reset it. READ.
- **No `PlayerArmSwingEvent`.** The server raises it only in `handlePunch`, from `ServerboundPunchPacket`, which the
  client's jab path does not send. READ (server and client jars).

**Mobs that carry a spear on 26.3.** A sweep of every class for the bare field names `*_SPEAR`. Its control: an
earlier sweep for `_SPEAR:L` had missed Piglin, because a field's name and type are separate constant-pool entries.
The rerun finds Zombie, ZombifiedPiglin and Piglin, plus:

| mob | how it gets one |
|---|---|
| zombie, and the subclasses that do not override `populateDefaultEquipmentSlots` (husk, zombie villager; the drowned overrides it) | `nextFloat() < (HARD ? 0.05 : 0.01)`, then `nextInt(6)`: 0 an iron sword, 1 an **iron spear**, else an iron shovel |
| zombie horse | on a NATURAL spawn, a ZOMBIE is created as a jockey, given an **iron spear** in the main hand, and set riding it |
| husk | on a natural spawn, under conditions not itemised (offsets 125 and 140), `nextFloat() < 0.1`: an **iron spear**, a camel husk to ride, and a Parched riding the camel |
| piglin | `createSpawnWeapon`: `nextFloat() < 0.5` a crossbow; else `nextInt(10) == 0` a **golden spear**, else a golden sword |
| zombified piglin | `nextInt(20) == 0` a **golden spear**, else a golden sword |
| **our Skreel** (`content/mobs/skreel.yml`, a wither skeleton) | `main_hand: iron_spear`, always (READ) |

- **How a mob deals spear damage.** The zombie and zombified piglin add `SpearUseGoal` (`addBehaviourGoals`), and the
  piglin's fight activity adds `SpearApproach`, `SpearAttack` and `SpearRetreat`. Both `startUsingItem` with a
  `kinetic_weapon` item, so their spear hits are the charge, through `LivingEntity.stabAttack`. That method:
  - amount: `EnchantmentHelper.modifyDamage(the charge's amount)`;
  - `target.hurtServer(spear source)`;
  - knockback and knock-off as the player's;
  - `hurtEnemy` and post-attack effects.
  It raises no `PrePlayerAttackEntityEvent`. READ. A mob's ordinary melee (`Mob.doHurtTarget`) also uses
  `getWeaponItem().getDamageSource`, so a spear-holding mob's plain hit is `minecraft:spear` too, at its full attribute
  value. READ.
- **The Skreel:** no class in the wither skeleton's line names a spear goal (the class sweep above). So it never
  charges and fights with its ordinary melee hit, typed `spear`. INFERRED.
- Whether mobs can also pick a spear up, and what share of a server's mobs carry one, was not read. UNVERIFIED.

### SP4. Today, in our game — READ unless marked

**(a) A player with a plain vanilla spear left-clicks one of our mobs.**
1. Every body on the line raises `PrePlayerAttackEntityEvent`:
   - `onCopyAttacked` (`P/listener/RpgListeners.java` 3340) refuses a fight copy;
   - `onPrePlayerAttack` (3345) records his swing against that mob with `getAttackCooldown()` (3359). The pending
     swing is ONE slot per attacker (`P/weapon/MeleeHits.java` 116), recorded then consumed per body by the same
     `stabAttack` call, so each body pairs with its own record. INFERRED.
2. Each damage event reaches `onPlayerMeleeAttack` (3521):
   - `ENTITY_ATTACK` passes (3526);
   - no `weapon_id`, so not broken (3531);
   - the Blink ends (3537);
   - the token 0.01 and the floor (3543-3544);
   - the swing is consumed (3549) and HIS 10-tick window on this mob claimed (3551);
   - the flash inside vanilla's window (3554);
   - then **the punch** (3562): `PunchHits.held` (`P/weapon/PunchHits.java` 34-44) finds no weapon id and no tool id,
     so `Untagged`, which `C/combat/Punch.decide` makes `PUNCH`. **5 lands on each mob's custom health**, through the
     same `applyDamage` door a weapon hit uses (`PunchHits.land`, 55-57): a number, no crit, no element.
3. **Vanilla still:** the spear's own amount (attack damage x charge scale) is replaced by the token. Each mob is
   pushed, because the push's `EntityKnockbackEvent` (`ENTITY_ATTACK`) reaches `onCombatKnockback` (4420) in the tick
   the claim landed (`pushStands`, 4430). INFERRED. Vanilla's wear on a plain spear stands: no handler cancels a plain
   item's `PlayerItemDamageEvent`. INFERRED, as 2c of `PLAN-weapon-tiers.md` found for a plain sword.
4. **He sees:** each mob on the line flashes, shows a 5 and is pushed; the spear's sounds. No sweep. No Strength stamp
   (`PlayerArmSwingEvent` is never raised, SP3, and the stamp's one seam is `P/listener/WeaponLeftClickListener.java`
   79-83 -> 115).

**(b) He holds right click into one.** Our `onRightClick` (1795) calls `WeaponFire.attempt(..., "right_click", ...)`
(1905). With no weapon id nothing binds, so nothing is cancelled (1910-1913), and vanilla's `Item.use` starts the
charge. INFERRED, per 2b's "no trigger fires" for an unminted item. Then, on each tick that meets a condition:
- **Damage condition met** (closing speed >= 4.6 b/s): the same steps as (a) per body. **5 per landing, at most one per
  mob per 10 ticks.** Two independent limits agree: vanilla's 10-tick contact cooldown, and our 10-tick window
  (`MeleeHits.WINDOW_TICKS`, 90). The speed changes nothing of ours, because the vanilla amount is the token's to
  replace. INFERRED.
- **Knockback met without damage** (his own speed >= 5.1 b/s, closing speed under 4.6): no damage event, so no claim.
  `onCombatKnockback` then finds no landing this tick and cancels the push. INFERRED. The pre-attack record is left
  pending and is overwritten by his next swing (`MeleeHits.record`'s own javadoc).
- **Knock-off met:** the rider comes off. Nothing of ours cancels a dismount: our one `EntityDismountEvent` handler
  (1537) is MONITOR and never cancels. So a fast enough charge would take **a Skreel off its mount**. INFERRED.

**(c) A spear-carrying mob hits a player.** Its ordinary hit and its charge alike are `ENTITY_ATTACK` with the mob as
damager (SP3). So both reach `onMobMeleeAttack` (3609):
- `ENTITY_ATTACK` passes (3637); the seed is taken (3643);
- the blow is the mob's custom attack stat (3661), not vanilla's amount; the shield block; the token (3692);
- the blow is applied to his custom health (3698).

The stat is seeded as the mob's base plus the held weapon's ADD modifiers (`C/mob/MeleeSeed.java`, whose javadoc names
"spears" among the builders it read), so a zombie's spear adds its bonus to the zombie's seed. READ. **What lands is
that seeded number, the same for a charge at any speed and for an ordinary hit.** INFERRED. A charge's knock-off can
take him off a mount, our Bone Whistle wolf included: `SummonRides.dismounted` cleans up after any way off and never
cancels. INFERRED. Whether natural spawns put these mobs on our server at all (spawn rules, our mob content) was not
read: UNVERIFIED.

### SP5. How a spear reaches a player — READ unless marked

- **Recipes** (`data/minecraft/recipe/<tier>_spear.json`): `crafting_shaped`, category `equipment`, pattern `"  X" /
  " # " / "#  "`, `#` = `minecraft:stick`, `X` = `#minecraft:<tier>_tool_materials`, for wooden, stone, copper,
  golden, iron and diamond. The first reading of these patterns was taken through `tr -d ' '`, which deleted the spaces
  that make it a diagonal; it is voided and replaced by the raw file's.
- **Netherite:** `netherite_spear_smithing.json`, `smithing_transform`: base `minecraft:diamond_spear`, template
  `minecraft:netherite_upgrade_smithing_template`, addition `#minecraft:netherite_tool_materials`.
- **Loot tables** (a case-insensitive sweep of every data file for `spear`, 46 files; the recipes, nugget recipes and
  advancements set aside):

| chest | spear (weight where read) |
|---|---|
| `abandoned_camp_common_chest` | copper |
| `abandoned_camp_secret_chest` | iron |
| `buried_treasure` | iron |
| `bastion_treasure` | diamond, two entries, weight 6 each (one with `set_damage` 0.8 to 1.0) |
| `end_city_treasure` | diamond, weight 3, `enchant_with_levels` 20 to 39 |
| `underwater_ruin_big` | stone, weight 2 |
| `underwater_ruin_small` | stone, weight 2 |
| `village/village_weaponsmith` | iron weight 5, copper weight 7 |

  The functions on each entry are not itemised beyond the column.
- **Trades: none.** Trades are data on 26.3 (`villager_trade/`, `trade_set/`), and the sweep covered them and the
  `trade_rebalance` datapack. **Piglin bartering: none** (the sweep covered `loot_table/gameplay`). **Mob drops:** the
  mobs in SP3's table can drop what they hold by vanilla's equipment drop chance; not read, UNVERIFIED. A spear is in
  `piglin_loved` (golden) and `piglin_preferred_weapons` (golden).
- **Our crafting screen:** the crafting table is ours (`CraftingMenu`). `InventoryCraft` takes
  `Bukkit.craftItemResult` (`P/menu/InventoryCraft.java` 299) and asks `RecipeProbe.claimedBy` (382). A spear has
  durability, so it passes the gate (`P/menu/RecipeProbe.java` 393). But nothing claims `*_spear`: no file under
  `content/` names one except `skreel.yml`'s `main_hand` (`git grep -i spear`). **So he gets a plain spear.** INFERRED,
  by the same path 2e of `PLAN-weapon-tiers.md` read for swords before they were claimed. The 2x2 inventory grid
  cannot hold a three-row diagonal. The Crafter refuses every durable output; `GATE-crafting.md` names spears among
  them.
- **Smithing:** `content/smithing.yml`: *"An unminted (plain) item is vanilla's own smith."* No row names a spear, so a
  plain diamond spear becomes a plain netherite spear. READ (the file), INFERRED (the outcome).
- **Convert on arrival:** `C/weapon/ArrivalClaims.build` claims a material for a WEAPON's `craft_result`, or for an
  upgrade's result. No weapon claims a spear and no upgrade yields one, so a picked-up spear is left unclaimed and
  stays plain. INFERRED from the build's two loops.

### SP6. What minting a spear as a melee weapon of ours would touch — one line each

| thing | as the code stands? | read |
|---|---|---|
| **The loader's rules** | WORKS. `material:` is free text resolved by `Material.matchMaterial` (an unknown falls back to `IRON_SWORD`, `P/weapon/WeaponItems.java` 349-352); the pinned API has all seven `*_SPEAR` materials. A `class: melee` weapon with a vanilla-driven melee trigger must declare `attack_speed > 0` (`C/weapon/WeaponDefinition.java` 130-133). Nothing refuses a spear. | READ |
| **A `craft_result` claim** | WORKS: `craft_result: iron_spear` passes the durability gate, enters the index and claims arrival. Netherite needs one row in `content/smithing.yml` (`base: diamond_spear`, `result: netherite_spear`), which is content; its result then claims arrival by RULING P. | READ (the gates), INFERRED (that a spear row behaves as the sword's) |
| **What the mint does to the item** | `new ItemStack(material)` keeps every default component of SP2: kinetic, piercing, reach, minimum charge, animation, use effects, damage type, `weapon(1)`, max damage. It writes ONE attack-damage modifier, authored minus 1, on `MAINHAND` (`WeaponItems.mint` 141-154), plus `HIDE_ATTRIBUTES` (162), and nothing about any component. Writing a modifier replaces the material's default ones, so the spear's own speed modifier is gone too. INFERRED, as `PLAN-weapon-tiers.md` 2b inferred for swords. | READ / INFERRED |
| ... and vanilla's own spear damage | Still computed. The JAB from the TOTAL attack damage, which the mint sets to the authored figure. The CHARGE from the BASE (1.0, untouched) plus speed. Both are replaced by the 0.01 token in `onPlayerMeleeAttack` (3543), so neither reaches custom health. | READ / INFERRED |
| **The melee hit window** | WORKS, one claim per attacker per mob per 10 ticks. The charge's own contact cooldown is also 10. | READ |
| **Our attack-damage and attack-speed modifiers** | WORK, material-blind. The stat is `scaledBase(attack_damage, score)` from the held weapon id (`P/weapon/WeaponAttackItems.java` 42-62). The player's vanilla attack speed is driven to the authored `attack_speed` (`P/health/AttackSpeedAttributeOverride.java` 52), and that is the bar the jab's minimum charge is measured against. INFERRED. The `attack_animation` duration stays vanilla's per tier; what it governs beyond the animation was not read. UNVERIFIED. | READ / INFERRED |
| **The sweep** | NEVER FIRES. Vanilla's sweep is `Player.attack`'s, and a spear never reaches it. `WeaponDefinition` would still LOAD a `sweep:` on a spear, because the guard asks only for a vanilla-driven melee trigger (143-146), so it would be a silent no-op. **Instead, the jab is a hit on every body in its line, and each would land the FULL weapon damage** through the rider: each has its own record, claim and `landVanillaMelee`. | READ / INFERRED |
| **Durability and wear** | Ours: one wear per LANDED hit (`landVanillaMelee` -> `applyWearOnUse`, `P/weapon/WeaponFire.java` 488), so a jab through three mobs wears 3. INFERRED. Vanilla's own: the sword measured SINGLE wear (`GATE-sword-tiers.md`, STA3: `239/250 (damage 11)` after ten hits), through `Player.itemAttackInteraction`, which `stabAttack` also calls. So the same outcome is INFERRED for both spear attacks, not measured. Lunge's own wear needs vanilla Lunge on the item, which the converter strips and our table never offers. INFERRED. | READ / INFERRED / UNVERIFIED |
| **The Strength jump attack** | NEVER CASTS, and Strength is never STAMPED by a spear. `JumpAttack.decide` returns `Plain` unless `critical` (`C/weapon/JumpAttack.java` 53), and the critical flag is `Player.attack`'s. The stamp rides `PlayerArmSwingEvent` (`WeaponLeftClickListener` 79-83, 115), which a jab never raises. **Needs a change if a spear is to use Strength.** | READ (stamp, decide, events), INFERRED (critical stays false) |
| **The tooltip** | WORKS, material-blind: the lore is the definition's (`SwordTiersContentTest.aMintedTierSwordsTooltipReads` shows the shape). Whether the client adds lines of its own for the kinetic or piercing components despite `HIDE_ATTRIBUTES` was not read. UNVERIFIED. | READ / UNVERIFIED |
| **The enchant pools** | WORK: pools key on `class:` plus a declared `requires:` (`C/enchant/EnchantRoll.java`, `Requires`). A spear is durable, so `unbreaking`'s `DURABILITY` is met. The tier swords' pool is exactly `[sharpness, unbreaking]` (`SwordTiersContentTest.aTierSwordIsOfferedSharpnessAndUnbreakingOnly`); a `class: melee` spear would be offered the same. INFERRED. | READ / INFERRED |
| **The punch rule (#536)** | WORKS: a minted spear carries a weapon id, so `PunchHits.held` returns `Weapon`, never a punch. With a melee trigger it is `WEAPON_SWING` -> `landVanillaMelee`. | READ |
| **The right-click trigger** | A spear file that binds `right_click` gets its right-click CANCELLED (`onRightClick` 1913), which per this file's own reading of the pinned API (1987-1988) denies the item use. **So binding `right_click` would switch the charge off.** With no `right_click`, the charge runs as vanilla's. | READ / INFERRED |
| **A `consumable` component** | Must not be added: `Item.use` reaches `consumable` first, and the charge would never start (SP2). No path adds one to a melee weapon today (the slingshot's is its own, `SlingshotItems.applyWindUp`). | READ |
| **The charge in our damage** | Our weapon damage x the charge scale (`AttackCharge.scale` of the pre-attack `getAttackCooldown()`), per landing, at any speed at or above vanilla's threshold. What the bar reads mid-charge was not read. UNVERIFIED. | READ / UNVERIFIED |

### SP7. The spear's two attacks in our damage system: the ways, none chosen — INFERRED throughout; NOTHING BUILT

**The jab.**
- **J1. Take it as it comes.** Mint with `left_click: melee` and `weapon_damage`, as the swords do. Each body on the
  line lands the full weapon damage through the rider. *Needs:* content only. *Risks:* it is a full-damage multi-hit,
  stronger than a sword's sweep at a fraction; no Strength, no jump attack; reach starts at 2 blocks. *A test could
  execute:* a selftest row jabbing two mobs on one line and reading two `PLAYERHIT` lines and two wears.
- **J2. Limit the line in the rider.** Only the first body on a jab lands, or each later body a fraction, like the
  sweep. *Needs:* a per-swing primary stash keyed on the jab: one `stabAttack` call per body in the same tick, the
  first being the nearest (the order `getHitEntitiesAlong` returns was not read, UNVERIFIED). A change in
  `RpgListeners`, so FULL. *Risks:* identifying "the same jab" across bodies. *Test:* the share rule in `core/`, as
  `SweepShare` is; the order on a boot.
- **J3. Turn the spear into a sword-like weapon.** Unset `piercing_weapon` at mint (`DataComponentTypes.PIERCING_WEAPON`
  is in the pinned API). Then the client takes the ordinary attack path, `handleAttack` stops skipping, and
  `Player.attack` runs: crit, Strength stamp, jump attack. *Risks:* the reach floor of 2 stays while `attack_range`
  stays (`isWithinAttackRange` reads it); it loses what makes it a spear; the client's own copy must lose the component
  too (it syncs from the server stack, UNVERIFIED). *Test:* a boot row; no paper test can build an `ItemStack`.
- **J4. Switch it off.** Cancel `PrePlayerAttackEntityEvent` for a minted spear's jab, told apart from a charge by
  `isHandRaised()` / the active item. *Risks:* a left click that does nothing. *Test:* a boot row.

**The charge.**
- **C1. Take it as it comes.** Each landing deals our weapon damage x charge, whatever the speed past vanilla's
  threshold. *Needs:* nothing. *Risks:* a held right click while sprinting into mobs is a hit every half second with
  no attack-bar gate. Whether a sprint reaches 4.6 b/s closing speed is UNVERIFIED. *Test:* a boot row reading
  `PLAYERHIT` cadence.
- **C2. Make it speed-aware.** Before tokening, read the vanilla amount (`event.getDamage()` = `1 +
  floor(relative x multiplier)` + enchantments; base 1.0 is untouched by our mint) and turn it into a factor on our
  weapon damage. *Needs:* a rider branch in `RpgListeners` (FULL) that recognises a charge hit (the player is using a
  `kinetic_weapon` item in the hit's hand), and a pure function in `core/` from that amount to a factor. *Risks:* a
  vanilla Strength potion moves the attribute's total, not its base, so it does not reach the charge (READ: the base
  is read); a vanilla enchantment would (none survives our mint, INFERRED). *Test:* the function in `core/` with its
  whole grid executed; the wiring on a boot.
- **C3. Switch it off by content:** bind a `right_click` trigger. Its cancel denies the use (SP6). *Risks:* right
  click then does that trigger's thing instead; the comment's reading of the API is not re-read here.
- **C4. Switch it off at mint:** unset `kinetic_weapon` (`DataComponentTypes.KINETIC_WEAPON`). `Item.use` then returns
  PASS and the use animation becomes none (SP2). *Risks:* the spear loses its signature; a code change in
  `WeaponItems.mint`, scoped to spears. *Test:* a boot row.
- **C5. Switch it off in the rider:** cancel a charge's damage event in `onPlayerMeleeAttack`. *Risks:* vanilla's
  knock-off still lands, because it runs whether or not the damage event stands; FULL. *Test:* a boot row.

**The mob's side** (one line each). **M1:** keep pricing a mob's spear hit as its seeded melee, as now (SP4 c). **M2:**
price a charge by the vanilla amount, as C2. **M3:** guard our summon rider against a knock-off, by cancelling
`EntityDismountEvent` for a player on our summon when no input of his caused it. That is new behaviour, and R11's
listener is MONITOR by design.

### SP1 TO SP7: WHAT WAS NOT READ, AND WHERE THE BRIEF AND THE READ DISAGREE

**UNVERIFIED:**
- `mob_factor`'s effect on a mob's reach.
- What `forward_movement 0.38` does.
- That `use_effects.speed_multiplier 1.0` means no slowdown (the reader's body was not read).
- Mob pick-up of spears, and drop chances.
- The unlisted conditions on the husk's camel spawn.
- Whether natural spawns put spear-carrying mobs on our server.
- What `attack_animation`'s duration governs beyond the animation.
- Client tooltip lines for the spear's components.
- What the attack bar reads mid-charge.
- The order `getHitEntitiesAlong` returns bodies in.
- Whether a sprint reaches 4.6 b/s closing speed.
- That an unset component reaches the client's copy.
- How a mounted player's speed is measured. `getMotion` uses a PLAYER's own speed even when riding; what
  `getKnownSpeed` reports for a riding player was not read.

**The brief and the read:**
- The brief's `content/weapons/iron_sword.yml` is at `paper/src/main/resources/content/weapons/iron_sword.yml`.
- N1 to N4 describe a hit with an untagged item as dealing 0. Since #536 it deals the punch's 5 (SP4), and N1's table
  stands only as the record of 2026-12-12's reading.
- A spear has no "interaction range" of its own: it carries an `attack_range` component, and the player's
  `entity_interaction_range` attribute is unchanged (SP1).

## A, K, T1, D1. THE SEVEN SPEARS AS WEAPONS OF OURS (melee/b-spears, the seat's brief of 2026-12-14) — APPENDED

What PR A built, and what it read on the way. Figures are EXECUTED where marked; the vanilla figures are READ from the
pinned server jar (`run/versions/26.3/paper-26.3.jar`, 26.3-273) and from vanilla's data reports, regenerated from
`run/cache/mojang_26.3.jar` with `--reports` (1658 items, 84 with a `max_damage`: the same control
`ShippedDurability` records).

### IN PLAIN WORDS (for Ben)

- **The seven spears are weapons of ours.** Each mints as a sword of its tier does: Ben's damage (wooden 7, stone 9,
  copper 11, golden 13, iron 15, diamond 18, netherite 20), vanilla's attack speed for that tier, kinetic, melee, the
  sword's rarity. None carries a flair line. The netherite spear is smithed from the diamond spear.
- **The jab** (left click) deals the spear's full damage to every mob on its line, scaled by the attack bar as a
  sword's swing is.
- **The charge (holding right click) is NOT priced yet. It deals none of our damage.** Ben said "on, scaled by speed".
  The speed has no source that the standing rules allow (K3 below), so the seat must rule before the charge deals our
  damage. Until then a charge still pushes mobs and knocks riders off, as vanilla's does.
- **A spear's hit stops Strength regenerating**, as a sword's swing does (T1).
- **A mob riding something, hit by your charge, is knocked off it.** Our Skreel rides its spider, so your charge can
  unseat it. A zombie, piglin or zombified piglin charging you while you ride the Bone Whistle wolf can knock you off
  the wolf. Our ride log names that dismount `other`, or `sneak` if you were holding Shift (D1).

### K3. THE CLOSING SPEED: STOPPED — READ

The brief allows two sources for the speed vanilla priced a charge's landing at. Each collides with something read:

1. **Recover it from vanilla's amount.** Vanilla adds `floor(relative speed x damage_multiplier)` to the base attack
   (`KineticWeapon.damageEntities` offsets 354 to 370), so the amount gives the speed back, to one bucket. But
   `FightDragonSourceTest.theMeleeRiderTokensVanillasAmountAndNeverReadsIt` is a standing rule of the seat's: the melee
   rider NEVER reads the event's amount. A dragon part has already scaled it (`amount / 4 + min(amount, 1)`) before our
   event fires, so the recovered speed would be wrong on every part but the head. Built this way, that test went red.
2. **Read it where vanilla reads it.** Vanilla reads `getMotion(attacker)`: for a non-player passenger its root
   vehicle's, otherwise `getKnownSpeed().scale(20.0)` (`KineticWeapon.getMotion`). The Paper API has no
   `getKnownSpeed`. It has `getVelocity()`, which is the entity's delta movement, and for a player that is not the
   figure vanilla uses. Reading it would be a second measurement of ours, which K3 forbids.

**So nothing prices a charge.** `onPlayerMeleeAttack` tells a charge from a jab (K4). A charge stamps Strength and
returns, so it deals our damage to no one. The token, vanilla's push and the knock-off still stand. The decision itself
is built and executed in core (`SpearCharge`: the factor, the cap, the amount, the recovery and the trace line, under
`SpearChargeTest`), and none of it is wired. The two numbers (reference 6.0 blocks a second, cap 3.0) are NOT authored
in `world_damage.yml`: a rule that loads and that nothing reads would log a false "Loaded" line.

**If the seat rules route 1** (the amount, except where the victim is a dragon part), here is how coarse the recovered
speed is. It is one bucket, `1 / damage_multiplier` blocks a second. EXECUTED:

| tier | damage_multiplier | bucket (blocks a second) | bucket, in jabs (bucket / 6.0) |
|---|---|---|---|
| wooden, golden | 0.7 | 1.4286 | 0.238 |
| stone, copper | 0.82 | 1.2195 | 0.203 |
| iron | 0.95 | 1.0526 | 0.175 |
| diamond | 1.075 | 0.9302 | 0.155 |
| netherite | 1.2 | 0.8333 | 0.139 |

`SpearCharge.closingSpeed` returns the bucket's LOWER edge, raised to the 4.6 threshold. That is CC'S CALL; the
alternative is the bucket's midpoint. Under it, the iron spear at gear score 100 (a full-bar jab of 15) would deal,
EXECUTED:

| true speed (blocks a second) | vanilla's amount | speed recovered | factor | damage |
|---|---|---|---|---|
| 4.6 | 5 | 4.600 | 0.767 | 11.5 |
| 6 | 6 | 5.263 | 0.877 | 13.16 |
| 9 | 9 | 8.421 | 1.404 | 21.05 |
| 12 | 12 | 11.579 | 1.930 | 28.95 |
| 18 | 18 | 17.895 | 2.982 | 44.74 |
| 19 and over | 19 and over | 18.947 and over | 3.0 | 45 |

(A speed below 4.6 never lands at all: vanilla's damage condition refuses it.) At the exact speeds, `SpearChargeTest`
pins 3 → 7.5, 4.6 → 11.5, 6 → 15, 9 → 22.5, 12 → 30, 18 → 45 and 40 → 45, and the cap at its edge.

**A hazard for route 1, to report.** The STAB packet's server path (`ServerGamePacketListenerImpl.handlePlayerAction`)
does not check `isUsingItem`. A vanilla client never jabs mid-charge, because while an item is in use
`Minecraft.handleKeybinds` (offsets 467 to 510) consumes the attack click. A MODIFIED client could jab mid-charge. That
jab passes vanilla's own charge test and would be priced from the jab's amount: for iron, 15 → step 14 → about 14.7
blocks a second → factor 2.46. The cap bounds it.

### K4. A CHARGE TOLD FROM A JAB — READ

Vanilla's own test, at offsets 79 to 94 of `Player.stabAttack`: is the attacker using an item, in this hit's hand? If
so, the bar does not scale the hit. The damage event is raised inside `stabAttack`, synchronously, so the same state is
read through the API. `hasActiveItem()` is `isUsingItem()`, and `getActiveItemHand()` is `getUsedItemHand()`
(`CraftLivingEntity`). `SpearHits.kind` asks it only of a main hand carrying `kinetic_weapon`. Timing plays no part.

### A3, A5, A6

- **A3, the jab: EXECUTED.** `SpearJabTest` lands one jab on two and on three bodies; each takes the full 15 at a full
  bar and 6.0 at a half bar. Every body reads the same bar, because `PiercingWeapon.attack` resets it after its loop
  (offset 152). READ.
- **A5, EXECUTED** (`SpearTiersContentTest`, against the real registry, built with the element and weapon lookups).
  All seven spears offer exactly what their tier sword offers:

  | slot | offered |
  |---|---|
  | 0, weapon | nothing |
  | 1, unique | `kinetic_tremors` |
  | 2, normal | `sharpness`, `unbreaking` |
  | 3, normal | `sharpness`, `unbreaking` |

- **A6:** an unminted spear carries no `weapon_id`, so the punch rule (#536) deals its 5. Unchanged by this PR; READ
  from the punch branch, not executed.

### NO CRIT: A STOP — READ

A3 and K2 both say "No crit". But the path SP6 named (`landVanillaMelee` → `BukkitCombatant.snapshot`) rolls OUR crit
on every melee hit, a sword's included: a player's base 15% chance at 2.0x. Vanilla's own crit (`Player.attack`) never
fires on a stab, and the token has already replaced its x1.5. So **a spear's jab crits through ours exactly as a
sword's swing does.** Turning that off for spears alone changes the melee path a sword shares, and it is a design
call. Nothing is built for it. The seat rules: either a spear's jab keeps our crit (as a sword's swing does), or the
crit is suppressed when the main hand stabs.

### K6. A JAB, THEN A CHARGE LANDING AT ONCE — EXECUTED

`MeleeHits`' window is one claim per attacker per body per 10 ticks. A charge landing within 10 ticks of a jab on the
SAME body is refused (it deals nothing of ours; the token stands). A body the jab did not touch is not refused.
Vanilla's own contact memory does not block it either, because a jab never calls `rememberStabbedEntity` (READ).
`SpearJabTest.aChargeLandingRightAfterAJabIsRefusedByTheWindowUntilItReopens` pins ticks 1 to 9 refused and tick 10
reopened. With the charge priced at nothing (K3), this matters only once it is priced.

### K7. WEAR — OPEN FOR BEN, nothing changed

- **A jab through three bodies costs 3 of our wear:** one per landed hit, through
  `landVanillaMelee` → `applyWearOnUse`. INFERRED from the code path, not executed.
- **Ten seconds of charging costs 0 of our wear today**, because a charge lands nothing of ours (K3). Once priced, it
  would cost one per landing. A landing on one body is refused for 10 ticks (K6), and iron's damage window runs from
  tick 12 to tick 225 of the use. So 10 seconds against one body would cost at most about 19. INFERRED.
- **Vanilla's own wear:** SP6's reading stands. Both attacks reach `Player.itemAttackInteraction` (`hurtEnemy`,
  `postHurtEnemy`), as the sword does, and the sword measured single wear (STA3). Vanilla's wear on a spear is
  INFERRED from that, not measured.

### T1. STRENGTH — BUILT

A spear raises no `PlayerArmSwingEvent` (SP3), so the sword's stamp never fires for it. `onPlayerMeleeAttack` now
calls the same `StrengthStamps.onSwing` when the main hand `stabs` (`piercing_weapon`), in two places: after a landed
jab, and for a charge's landing (which is otherwise refused, K3). A sword's main hand never stabs, so a sword's stamp
is untouched. `SpearWiringSignatureTest` holds the order. That the stamp lands in game is UNREAD until a boot.

### D1. A CHARGE AND A RIDER — READ, nothing built

**The rule** (`Player.stabAttack` offsets 254 to 280; `KineticWeapon.damageEntities`; `KineticWeapon$Condition.test`):
- A charge's landing knocks the TARGET off whatever it rides, if the target is a passenger and the spear's dismount
  condition holds.
- The one exemption is the entity tag `cannot_be_dismounted_by_item_usage`, which holds only `minecraft:interaction`.
- The condition holds when three things are true:
  1. the use is at most `max_duration_ticks` past the delay;
  2. the attacker's speed along its look is at least `min_speed x f`;
  3. the relative speed is at least `min_relative_speed x f`.
- `f` is 1.0 for a player and 0.2 for any other attacker. A non-player passenger's speed is read off its root vehicle.

**The seven dismount conditions,** read from the reports:

| spear | dismount: max ticks | dismount: min speed (player) | as a mob (x 0.2) |
|---|---|---|---|
| wooden | 100 | 14.0 | 2.8 |
| stone | 90 | 13.0 | 2.6 |
| copper | 80 | 12.0 | 2.4 |
| golden | 70 | 13.0 | 2.6 |
| iron | 50 | 11.0 | 2.2 |
| diamond | 60 | 10.0 | 2.0 |
| netherite | 50 | 9.0 | 1.8 |

1. **A player's charge on a mounted mob of ours.** The Skreel rides its Withered Mount. A player charging the Skreel at
   the tier's dismount speed or faster, inside that window, knocks it off. The Withered Mount, as its own file says,
   carries on as a plain fast spider. Charging the MOUNT instead (not a passenger) knocks no one off. Whether a player
   reaches 9 to 14 blocks a second, on foot or mounted, is UNREAD (SP7 left even 4.6 on a sprint UNVERIFIED).
2. **A spear-carrying mob's charge on a player riding the Bone Whistle wolf.** Only zombies (with the subclasses that
   keep their goals), zombified piglins and piglins use a spear's charge. A sweep of every entity class's constant pool
   for the spear goals finds `Zombie`, `ZombifiedPiglin` and `PiglinAi`, and nothing else. **Our Skreel never
   charges.** A charging mob's iron spear dismounts at 2.2 blocks a second, a golden one at 2.6, inside the window. A
   player riding the wolf is a passenger, so he is knocked off the wolf. The mobs' actual charge speeds are UNREAD.
3. **Can our code tell a spear's dismount from any other? No.** `EntityDismountEvent` carries no cause, only the
   entity and what it left. `SummonRides.dismounted` sets the reason from our own eject, else
   `SummonRide.vanilla(sneaking)`: `sneak` if he is holding Shift, `other` otherwise. **So a spear's knock-off of a
   rider holding Shift is logged `RIDE dismount ... sneak`. That is a misattribution, reported, not fixed.** The damage
   event fires before the knock-off (offset 199, then 280), so the victim is still riding when we see it. Correlating
   the two would be inference from timing, which the brief rules out.

### A4. A `sweep:` ON A SPEAR — BUILT

`WeaponDefinition` now refuses a `sweep:` on a material vanilla cannot sweep with, by name. Vanilla sweeps only with
`#minecraft:swords` (`Player.isSweepAttack` offsets 50 to 63; `swords.json` holds the seven swords). Held by
`WeaponDefinitionTest.aSweepOnASpearIsRefusedByName`.

### UNREAD UNTIL A BOOT

- That a jab lands 15 on each body in game.
- That a charge deals nothing of ours while it still pushes and unseats.
- That the Strength stamp lands for a jab and for a charge.
- Every tooltip as the client draws it.
- The netherite spear's smithing in the table.
- The dismount speeds players and mobs actually reach.
- What the attack bar reads mid-charge (SP7's open item).

## U1 TO U4, N1 TO N5. LUNGE, VANILLA'S AND OURS (ench/b-lunge, the seat's brief of 2026-12-14) — APPENDED

Server data is READ from inside the pinned server jar (`run/versions/26.3/paper-26.3.jar`, 26.3-273): the files under
`data/minecraft/`, and the classes disassembled with `javap`. Our code is READ at this branch.

### IN PLAIN WORDS (for Ben)

- **Lunge is BUILT as an enchant of ours.** It sits in the weapon slot of the seven spears and of nothing else. It has
  three levels, as vanilla's does, and is never guaranteed.
- **What it does:** each jab at a full attack bar, hit or miss, throws you forward. Level II throws you twice as far
  as I, and III three times as far.
- **What it costs, per jab:** 1 durability, and 1 / 2 / 3 hunger points by level.
- **When it does not work:** it does nothing while you ride, glide or swim, or (in survival) when your food is below 7.
- **These are vanilla's own costs, unchanged.** The durability goes around our Unbreaking: Unbreaking does not
  protect a spear from Lunge's wear.
- **How it works:** the spear carries vanilla's own Lunge enchantment, at exactly the level of ours, and only while
  ours is the active one. Vanilla's line is hidden, so the spear shows only our line.

### U1. VANILLA'S LUNGE AS THE SERVER HOLDS IT — READ

`data/minecraft/enchantment/lunge.json`, in full:

| field | value |
|---|---|
| `max_level` | 3 |
| `supported_items` | `#minecraft:enchantable/lunge` → `#minecraft:spears` (the seven spears) |
| `slots` | `hand` |
| `weight` | 5 |
| `anvil_cost` | 2 |
| `min_cost` | 5 + 8 per level above the first |
| `max_cost` | 25 + 8 per level above the first |

**Its one effect: `post_piercing_attack`, all of:**
- `change_item_damage` 1.0;
- `apply_exhaustion` 4 × level;
- `apply_impulse` along the look, horizontal only (`coordinate_scale [1, 0, 1]`), magnitude 0.458 × level;
- a `spear.lunge_1..3` sound.

**Its requirements, all of:**
1. not in a vehicle;
2. not `is_fall_flying`;
3. not `is_in_water`;
4. and one of: not a player, a player in creative, or a player with `food.level` ≥ 7.

**When it fires.**
- `PiercingWeapon.attack` calls `LivingEntity.postPiercingAttack` UNCONDITIONALLY after its loop (offsets 122 to
  127). That calls `EnchantmentHelper.doPostPiercingAttackEffects`.
- So it fires on every jab, hit or miss.
- A jab needs a full bar (`minimum_attack_charge 1.0`, SP3).
- The charge never calls it. Only the jab path does (SP3).

**Costs.**
- No cooldown.
- The exhaustion goes through `causeFoodExhaustion`, with Paper's `EntityExhaustionEvent`. 4 exhaustion is one
  saturation point, or one food point once saturation is gone. So I/II/III cost 1/2/3.
- The durability goes through `ItemStack.hurtAndBreak` (`ChangeItemDamage`, READ), which raises
  `PlayerItemDamageEvent`.

### U2. HOW IT REACHES A PLAYER TODAY — READ

**Vanilla's routes.** Lunge is in `#minecraft:non_treasure`, which `in_enchanting_table`, `tradeable`,
`on_random_loot`, `on_mob_spawn_equipment` and `on_traded_equipment` all include. So vanilla offers it four ways:
1. at the table, on a spear or a book;
2. on traded books and equipment;
3. in random enchanted loot;
4. on mobs' spawn spears.

**What our game does with each:**

| route | in our game |
|---|---|
| the enchanting table, every anvil (`ANVIL`, `CHIPPED_ANVIL`, `DAMAGED_ANVIL`) and the grindstone | **never open.** `RpgListeners.hijackedBlocks` cancels the click before the sneak check and opens ours |
| a plain spear arriving with vanilla Lunge (loot, a mob's drop, a trade) | `ArrivalConverter.convert` mints it **fresh**: "Its VANILLA ENCHANTMENTS are NOT carried". The seven spear materials are claimed by PR A |
| a Lunge BOOK (a trade, loot) | inert: every anvil is ours, and none of our screens reads a vanilla enchantment |

Our screens read no vanilla enchantment. The only read of an item's vanilla enchantments in `paper/src/main` is the
converter's count for its `ARRIVAL` line.

### U3. CAN AN ITEM OF OURS CARRY IT AT A LEVEL WE SET? — READ

**Yes, and the API holds every piece:**
- `Enchantment.LUNGE` exists in the pinned paper-api (26.3.build.273).
- So do `ItemMeta.addEnchant(enchantment, level, ignoreLevelRestriction)`, `removeEnchant` and
  `ItemFlag.HIDE_ENCHANTS`.

**Every write of our enchant state is followed by a render** that reaches `WeaponItems.applyLore`:

| path | what renders |
|---|---|
| the acquisition roll (`EnchantRollItems.rollOnAcquire`) | `refreshLore` |
| the enchant table (`EnchantMenu`) | `remint` |
| the grindstone (`GrindstoneMenu`) | `remint` |
| `/rpg enchant` | `finishEnchant` |
| the smithing upgrade (`WeaponItems.upgrade`) | `remint` |
| the join refresh (`GearRefresher`) | `remint` |
| the mint itself | `applyLore`, directly |

- A remint mints FRESH (no vanilla enchantment), carries our enchant blob (`carryInstanceData`), THEN renders. So a
  carried Lunge is re-derived from our state on every remint, never copied.
- "Active" is a property of our state alone (`EnchantState.activeLevel`; no gear score or player input), so the
  render sees everything that decides it.
- **The tooltip:** `HIDE_ENCHANTS` hides vanilla's line. That the client hides it is UNREAD until a boot.
- **The glint:** `applyLore` sets the glint override explicitly from our state, so the vanilla enchantment adds no
  glint of its own.
- **Our three screens:**
  - The anvil transfers gear score only, and refreshes the target in place (the render re-derives).
  - The grindstone strips OUR candidates and remints (re-derived to none if Lunge goes).
  - The enchant table writes our state and remints.
  - None copies, exposes or strips vanilla's Lunge apart from ours.

### U4. WHAT ITS COSTS TOUCH IN OUR GAME — READ

- **Hunger is vanilla's here.** No code in `paper/src/main` handles food or exhaustion
  (`FoodLevelChangeEvent`, `EntityExhaustionEvent`, `setFoodLevel` and `setExhaustion`: no hits; the selftest's `setSaturation` is a fixture). So Lunge's hunger is
  real, and a player below 7 food cannot lunge. What else food feeds in our game is not read here.
- **Its durability goes AROUND our wear and our Unbreaking.** `ChangeItemDamage` calls vanilla's
  `ItemStack.hurtAndBreak`, which raises `PlayerItemDamageEvent`. Our only cancels of that event are the
  vanilla-shot weapons', the shield's and the armour's (`onVanillaShotWeaponWear`, `onShieldItemDamage`,
  `onArmorItemDamage`), and none covers a spear.
  - So each lunge takes 1 durability through vanilla. Our Unbreaking never rolls on it, and our wear accounting
    (`applyWearOnUse`, the broken notice) never sees it.
  - It is the same durability bar, so a spear at 1 left breaks the vanilla way. INFERRED from the read.
  - Changed nothing (N4).
- **Together with PR A's jab wear:** a Lunge jab through three mobs costs 3 of ours (one per landed hit) plus 1 of
  vanilla's. A Lunge jab that misses costs 1 of vanilla's.

### N3. THE FOUR CONDITIONS — ALL HOLD BY READ, SO N2 IS BUILT

| | condition | holds by |
|---|---|---|
| (a) | the mint sets it; a remint keeps it in step, both ways | U3: one call at the end of `applyLore`, which every write's render reaches; a remint re-derives it from our state |
| (b) | vanilla's own tooltip line does not show | `HIDE_ENCHANTS` while carried (READ in the API; the client is UNREAD until a boot) |
| (c) | none of our screens exposes, copies or strips it apart from our enchant | U3: none reads vanilla enchantments, and each re-renders from our state |
| (d) | no player can put vanilla's lunge on an item except through our enchant | U2: the table and every anvil are ours, arrivals mint fresh, and books are inert |

**Out of scope for (d), and stated:**
- An operator's `/enchant` or `/give` with components can still put it on anything.
- `/rpg enchant` (dev) can write an active Lunge onto a sword's state, but `CarriedVanillaLunge` carries nothing on a
  weapon Lunge does not name (`LungeContentTest.noOtherWeaponEverCarriesIt`).

### N2 AND N5. WHAT WAS BUILT

**The pieces:**
- `content/enchants/lunge.yml`: weapon slot of the seven spears, `max_level: 3`, `effect: lunge`. Its icon (`feather`)
  and its table line are SEAT PLACEHOLDERS.
- `EnchantEffect.LUNGE`. `EnchantDefinition` gates it MAIN_HAND_ONLY with no curve, and refuses one that names no
  weapon.
- Core `CarriedVanillaLunge`: the highest active level among Lunge enchants naming this weapon, capped at vanilla's 3.
- `VanillaLungeItems.sync`, called once, at the end of `WeaponItems.applyLore`.

**The table line**, EXECUTED: *"each jab lunges you forward; costs 1 durability and 1 hunger point; needs 7 food, and
not riding, gliding or swimming"*. The same at II and III, with 2 and 3 hunger points.

### UNREAD UNTIL A BOOT

- That a minted spear's tooltip hides vanilla's line.
- That the jab lunges at each level.
- The hunger and durability charged in game.
- That an enchant-table write, a grindstone strip and a join refresh each leave the vanilla level in step.

## C1 TO C8, G1 TO G2. THE SPEAR'S CHARGE IS PRICED, OUR CRIT APPLIES, AND LUNGE'S GLINT (melee/c-spear-charge, the seat's brief of 2026-12-14) — APPENDED

The seat ruled #552's two STOPs on 2026-12-14:
- **RULING 1:** "no crit" was the seat's error. Our crit applies to a spear's jab and to a charge's landing, as to a
  sword's swing.
- **RULING 2:** the charge's speed is recovered from vanilla's amount, as a narrow, named exception to the rule that the
  melee rider never reads it.

This section is what was built on those rulings, and what was read for them. Server classes are read from the pinned
jar (`run/versions/26.3/paper-26.3.jar`), and the client from the 26.3 client jar.

### IN PLAIN WORDS (for Ben)

**A spear's charge now deals our damage.** It is the spear's full jab, times how fast you close on the mob over 6 blocks
a second, never more than 3 jabs. Our crit applies to it, as to any hit. The 6 and the 3 are the seat's placeholders,
for you to set.

The iron spear at gear score 100 (a full jab of 15), EXECUTED (`SpearChargeTest`):

| closing speed (blocks a second) | the speed we read back | damage | on a crit |
|---|---|---|---|
| 4.6 (the slowest that lands at all) | 4.74 | 11.8 | 23.7 |
| 6 | 5.79 | 14.5 | 28.9 |
| 9 | 8.95 | 22.4 | 44.7 |
| 12 | 12.11 | 30.3 | 60.5 |
| 18 | 18.42 | 45 (the cap) | 90 |

- **Against the dragon,** a charge deals exactly one full jab (15 for the iron spear at gear score 100, 30 on a crit),
  however fast you are moving. The dragon changes the number we would read the speed from, so it is not read there.
- **Durability.** One jab through three mobs costs the spear 3: one per mob it lands on, as #552 found (INFERRED from the
  code path). A charge now costs 1 per landing. A charge lands on one mob at most once every 10 ticks, so ten seconds of
  charging one mob costs at most about 19 (an ESTIMATE, from the window, not measured). Unchanged: OPEN FOR BEN.
- **Lunge's shimmer:** a spear carrying Lunge already shimmers exactly as every other enchanted weapon of ours does.
  Nothing was built for it.

### C1. THE ONE READ — BUILT

**Where.** `SpearHits.chargeAmount(event, kind, multiPart)` is the only read of the damage event's amount on a player's
melee hit. It returns `event.getDamage()` only past core's `SpearCharge.readsAmount(kind, multiPart)`: a CHARGE
(`SpearHits.kind`, K4 as built) on a body that is NOT multi-part. Otherwise it returns `NaN` and reads nothing.

**When.** `onPlayerMeleeAttack` calls it once, BEFORE `event.setDamage(TOKEN_DAMAGE)`: after the token the amount is ours.
No handler of ours writes this event's damage at a lower priority. READ: every `setDamage(` in `paper/src/main` is a
HIGH rider's token, each for another cause or damager (the vanilla shot's, the sweep's, the mob's).

**What it feeds.** The value goes only into `SpearCharge.price`. It is never a damage figure, and never logged: the charge's
trace line lost #552's `vanilla=` field.

**MULTI-PART, AS THE SERVER GIVES IT — A READ THE RULING'S WORDING DOES NOT MATCH, AND THE BUILD FOLLOWS THE READ.**
- A part is never the damage event's victim. `EnderDragonPart.hurtServer` hands the hit to `parentMob.hurt`, which scales
  the amount and raises the event on the DRAGON. READ, as `RpgListeners.onPrePlayerAttack` and
  `FightDragonSourceTest` already record.
- So at the event, "a part of a multi-part body" is read by the parent's type: `ComplexLivingEntity`
  (`SpearHits.multiPart`). The part's own type, `ComplexEntityPart`, never arrives there.
- The dragon's body is not pickable, so every charge that lands on a dragon landed on a part. The two readings pick out
  the same hits. **CC'S CALL**; the alternative is to stash the part from `PrePlayerAttackEntityEvent` and match it at
  the damage event, which adds a second stash for no hit the first misses.

### C2. A MULTI-PART VICTIM — BUILT

`SpearCharge.price(true, …)` gives the factor 1.0 and never looks at the amount; the rider hands `NaN` there. Executed at
nine amounts, `NaN` and infinity included (`aMultiPartVictimTakesOneFullBarJabAtAnyAmount`).

### C3. THE MIDDLE OF ITS STEP — BUILT, EXECUTED

- The speed read back is `(floor(amount - base) + 0.5) / damage_multiplier`, the middle of the step vanilla floored to.
  `base` is the attacker's BASE attack damage, which vanilla adds: READ, `KineticWeapon.damageEntities` offsets 66 to 73,
  `getAttributeBaseValue(ATTACK_DAMAGE)`. It is read live, and is 1.0 for a player.
- The step is `1 / damage_multiplier` (#552's table), so the middle is off by at most half a step: iron 0.53, netherite
  0.42, wooden and golden 0.71 blocks a second. The test asserts "within half a step" at all 35 cells.
- **Where the middle lies under vanilla's own 4.6 threshold, the threshold is returned.** The landing proves it was met.
  That happens at 4.6 for stone, copper, diamond and netherite. **CC'S CALL**; the alternative is the middle of the
  part of the step above 4.6.

Every tier, at the amounts vanilla gives (EXECUTED; `theMiddleOfItsStepForEveryTierAtVanillasOwnAmounts`):

| tier | 4.6 | 6 | 9 | 12 | 18 |
|---|---|---|---|---|---|
| wooden, golden (amount) | 4 → 5.000 | 5 → 6.429 | 7 → 9.286 | 9 → 12.143 | 13 → 17.857 |
| stone, copper | 4 → 4.600 | 5 → 5.488 | 8 → 9.146 | 10 → 11.585 | 15 → 17.683 |
| iron | 5 → 4.737 | 6 → 5.789 | 9 → 8.947 | 12 → 12.105 | 18 → 18.421 |
| diamond | 5 → 4.600 | 7 → 6.047 | 10 → 8.837 | 13 → 11.628 | 20 → 18.140 |
| netherite | 6 → 4.600 | 8 → 6.250 | 11 → 8.750 | 15 → 12.083 | 22 → 17.917 |

### C4 AND C5. THE NUMBER, AUTHORED AND WIRED — BUILT

- `content/world_damage.yml` gains `spear_charge: reference_speed 6.0, cap 3.0`. Each is marked SEAT PLACEHOLDER
  2026-12-14, OPEN FOR BEN.
- `WorldDamageLoader` logs *"Loaded spear charge: one full-bar jab at 6.00 blocks a second of closing speed, never more
  than 3.00 jabs; one jab on a part of a multi-part body"*. It refuses a missing, non-numeric, zero, negative or
  non-finite value by name. A refused rule leaves a charge dealing nothing of ours, as before.
- The charge lands through `WeaponFire.landSpearCharge`, which is the jab's own landing (`land`, shared with
  `landVanillaMelee`) with the factor in place of the bar's scale.
  - So our crit is rolled in the same snapshot, the spear wears through the same hook, and the hit is stashed as a jab's.
  - Vanilla's crit never fires on a stab, so it passes no vanilla crit, and a charge casts no jump attack.
  - It sits past the window claim (K6 as found).
  - Its trace line names it a charge, with the speed and the factor.

### C6. THE STANDING RULE, RESTATED — BUILT

`FightDragonSourceTest.theMeleeRiderTokensVanillasAmountAndNeverReadsIt` keeps its name and its meaning, and names the
exception. Its scan holds three things:
1. the rider tokens, then lands our figure;
2. the amount is read nowhere in the rider or in the three landing methods;
3. it is read exactly once, in `SpearHits.chargeAmount`, behind its guard, called once and before the token.

A method reference counts as a read: `get(Final|Original)?Damage` is matched up to a word boundary, so `getDamager()` is
not one, and that is asserted. Its CONTROL feeds the same scan six second reads (in the rider, by reference, a second
call, a second read in `SpearHits`, the guard removed, a read in the landing) and requires each to be seen.

### C7 AND C8

- **C7** is executed in `SpearChargeTest` (12 tests).
- **C8:** a charge's contact still stamps Strength, landed or not. It stamps first in the charge branch, as T1 built.

### TWO FINDINGS FOR THE SEAT — READ, NOTHING BUILT

1. **A scared armadillo scales the amount too.** `Armadillo.hurtServer` takes `(amount - 1) / 2` when `isScared()`,
   before the event. READ, offsets 0 to 12. A charge on a curled-up armadillo is read back slow, down to the 4.6 floor.
   Of the 1168 entity classes, the only others that change the amount in `hurtServer` before the event are the player
   (never a victim here), item and experience entities, and vehicles. `Axolotl` divides only to test its health, not the amount. The dragon's scaling lives in `EnderDragon.hurt`
   instead.
2. **Vanilla's invulnerability window.** Inside a victim's window (`damageCooldownTime > invulnerableDuration / 2`), a
   hit whose amount is not above `lastHurt` raises no event at all. Otherwise Paper raises the event with the full amount
   and hands `lastHurt` in beside it (`handleEntityDamage(source, amount, lastHurt)`). READ, `LivingEntity.hurtServer`
   offsets 136 to 253. That `getDamage()` (the BASE) is the full amount there, and the reduction a separate modifier, is
   INFERRED: `handleEntityDamage`'s modifier map was not read through.

### G1 AND G2. LUNGE'S GLINT — READ: NO DIFFERENCE, SO NOTHING BUILT

- **Vanilla's rule.** `ItemStack.hasFoil()` returns the `enchantment_glint_override` component when it is present, and
  only otherwise `Item.isFoil`, which is `isEnchanted()` (READ, both). The 26.3 client draws the shimmer from `hasFoil()`
  (READ, `CuboidItemModelWrapper` and `SpecialModelWrapper`).
- **Ours.** `WeaponItems.applyLore` sets the override explicitly at every render:
  `setEnchantmentGlintOverride(!state.effective().isEmpty())`. So a carried vanilla enchantment never decides the glint.
- **Today:** our enchanted weapons shimmer, and the unenchanted ones do not.
- **A spear carrying vanilla's Lunge** carries it only while our Lunge is active (`activeLevel > 0`, which is computed
  from `effective()`). Its override is therefore `true`, the same shimmer as every other enchanted weapon of ours.
- That the client draws it so is UNREAD until a boot.

### UNREAD UNTIL A BOOT

- A charge dealing our damage in game, at real speeds.
- The trace line's figures.
- The Loaded line in a live log.
- A charge on the dragon dealing one jab.
- Our crit landing on a spear.
- The armadillo and the invulnerability window in game.
- The shimmer on a spear carrying Lunge.

## R1, R2, K1 TO K7. A PLAYER IS NOT KNOCKED OFF THE BONE WHISTLE WOLF (summon/a-no-knock-off, the seat's brief of 2026-12-15) — APPENDED

Ben, asked *"should a player on the Bone Whistle wolf be immune to being knocked off by a spear?"*: *"No a player should
not be able to be knocked off a bone whistle. This is subject to change however"*.

Server facts are READ by `javap -c -p` on the pinned server jar `run/versions/26.3/paper-26.3.jar` (its manifest:
`Implementation-Version 26.3-273-f9a9898`, `Build-Number 273`, the build `pom.xml`'s `paper.version` names) and from
`paper-api-26.3.build.273-stable-sources.jar`. Offsets are bytecode offsets in the method named. Our code is READ at this
branch. Each statement is marked READ, INFERRED or UNREAD.

### IN PLAIN WORDS (for Ben)

- **What still takes him off the wolf:** his own Shift; the wolf dying or being removed (a recast, his quit, his death,
  his changing world, a clear); his own death or quit; a teleport of any kind (a command, an ender pearl, a fight's
  entry, a Blink); his getting into a boat or onto a horse or a minecart; his lying down in a bed; and a
  switch to spectator mode.
- **What no longer can:** a spear's charge, while he is not holding Shift. A spear's charge while he IS holding Shift
  still takes him off, because he was getting off anyway (K5).
- **Also refused, listed first because they cannot be told apart from a spear at the moment it happens (K3):**
  1. **The wolf carrying him through a nether or end portal.** The server first throws its riders off, with nothing to
     say why, so that is refused like a spear. What happens next is UNREAD: by the read he is then carried through with
     it and taken off at his own teleport, and the wolf goes when he changes world, as today.
  2. **A chorus fruit** (or anything that teleports him at random when eaten). Its first step throws him off before
     anything says why, so that step is refused. By the read the fruit's teleport then takes him off. UNREAD.
  3. **The `/ride <him> dismount` command,** and **another plugin taking him off.** Both are refused. Our own code is
     not refused: it marks itself first.
- **Water** never took him off the wolf, and still does not: the wolf is not one of the animals that throw riders under
  water (READ). He can still drown aboard, as before.
- **Only the Bone Whistle wolf is changed.** A summon whose file does not say otherwise can be knocked off as before.

### R1. THE ONE EVENT, AND WHAT A CANCEL DOES

- **READ: `EntityDismountEvent` is raised in exactly one place,** `Entity.removePassenger(Entity, boolean)` offsets
  165-217. The instrument: a byte search of every class in the jar for `stopRiding`, `removeVehicle`, `ejectPassengers`
  and `unRide` found 22 classes, and each was disassembled. No other class names the event (a byte search for
  `EntityDismountEvent` found `Entity` and the remapper `Commodore` only).
- **READ: it is cancellable unless the boolean is true, and no caller on 26.3 passes true.** Every site calls
  `stopRiding()` or `removeVehicle()`, which pass `false` (`Entity` `stopRiding()` 0-2, `removeVehicle()` 0-2); the
  overrides only forward their argument (`LivingEntity.stopRiding(boolean)` 5-7, `Player` and `ServerPlayer`
  `removeVehicle(boolean)`). **So every dismount on this version can be cancelled.** It is raised only while the
  VEHICLE's `valid` field is true (192-203).
- **READ: a cancel changes nothing.** The event comes before the passenger list is edited (218-284); a cancel returns
  false (213-217); `removeVehicle` then puts the vehicle back (17-28); `LivingEntity.stopRiding` moves him only when his
  vehicle changed (10-41), so he is not moved. **Three things still happen:** a dismount game event (a vibration) is
  sent anyway (`removeVehicle` 31-59, READ); `Player.removeVehicle` sets his boarding cooldown to 0 (READ, no effect on a
  ride he is in); and `ServerPlayer.removeVehicle` sends him the vehicle's passenger list and a removal of each of the
  vehicle's potion effects (10-97, READ). INFERRED: the passenger list shows him still seated; the effect removals drop
  any effect icons of the wolf's from his screen while he rides (the wolf normally has none).
- **READ: `VehicleExitEvent` is not raised for the wolf.** It is raised only for a Bukkit `Vehicle` (50-58), and `Wolf`
  extends `Tameable`, `Animals`, `Breedable` (paper-api, READ), none of them `Vehicle`.

### R1. EVERY WAY A PLAYER LEAVES A MOUNT ON 26.3

Every row raises `EntityDismountEvent`, cancellable (above). "Told apart" is what our code can read AT THAT EVENT.

| # | cause | where the server does it (READ) | if the dismount were cancelled | told apart at the event? | under K1 |
|---|---|---|---|---|---|
| 1 | his Shift | `Player.rideTick` 10-25: `wantsToStopRiding` is `isShiftKeyDown` | he stays seated (INFERRED: it asks again every tick he holds it) | YES: `isSneaking()` | ALLOWED (a) |
| 2 | a spear's charge | `Player.stabAttack` 256-280, `LivingEntity.stabAttack` 137-161: any passenger not tagged `cannot_be_dismounted_by_item_usage` | he stays seated; the hit's damage and push have already happened (D1: offset 199 before 280) | NO (D1, 3) | REFUSED; with Shift held it is row 1 (K5) |
| 3 | the wolf dies | ours first: `onSummonBodyDeath` → `SummonRemovals.discard` → `SummonRides.eject`, marked. The server's: `Entity.setRemoved` 80-90 and 104-112, `Entity.baseTick` 53-71 | — | YES: our mark; then the vehicle is removed, so `isValid()` is false | ALLOWED (c), else (b) |
| 4 | the wolf removed by us (replace, quit, owner death, world change, clear, stop, backstop, void, killed) | `SummonRemovals.discard` → `SummonRides.eject` (R2) | — | YES: our mark | ALLOWED (c) |
| 5 | the wolf removed otherwise | `Entity.setRemoved` (skipped for `UNLOADED_TO_CHUNK`, 94-100); `ServerLevel` tick 34-64 and `tickPassenger` 0-16 | — | YES: the vehicle is removed or no longer lists him; and a vehicle whose `valid` is false raises no event at all | ALLOWED (b) |
| 6 | under water | `LivingEntity.baseTick` 364-389, only if `vehicle.dismountsUnderwater()` (`#dismounts_underwater`) | — | n/a: the tag (26.3 data) is camel, chicken, donkey, happy_ghast, horse, llama, mule, pig, ravager, spider, strider, trader_llama, zombie_horse. No wolf | NEVER HAPPENS on the wolf |
| 7 | any teleport of him: a command, an ender pearl, a plugin (our fight's entry and exit, a Blink), his world change | `ServerPlayer.teleport`: `PlayerTeleportEvent` 206-257, then `removeVehicle` 304-311 unless `asPassenger`; `Entity.teleport` 529-536 | **the teleport goes on** (315-356, nothing after 311 asks): he would be moved while still the wolf's passenger (INFERRED: pulled back to it, or, across worlds, split from it) | YES, by the server's own `PlayerTeleportEvent`, raised just before in the same call | ALLOWED: our eject at that event, reason `teleport` (K1 (c); (d) for a world change) |
| 8 | he mounts another vehicle (a boat, a horse, a minecart, a command) | `Entity.startRiding`: `EntityMountEvent` 195-233, then `stopRiding` 235-242, then **his vehicle is overwritten and he is added to the new one** (246-262) | he would be listed on both | YES, by the preceding `EntityMountEvent` | ALLOWED: our eject, reason `mount` |
| 9 | he lies down in a bed | `ServerPlayer.startSleepInBed`: `PlayerBedEnterEvent` 70, then `Player.startSleepInBed` (97) → `LivingEntity.startSleeping` 55-59 | INFERRED: asleep in the bed while listed on the wolf | YES, by the preceding `PlayerBedEnterEvent`, which is cancelled exactly when he will not sleep (API source, `isCancelled`) | ALLOWED: our eject, reason `bed` |
| 10 | a switch to spectator | `ServerPlayer.setGameMode`: the mode changes (13), then `stopRiding` (59-70) | INFERRED: a spectator seated on the wolf | YES: `getGameMode()` is SPECTATOR at the event (INFERRED that the change at 13 sets it) | ALLOWED (K3) |
| 11 | his death | ours first: `onSummonOwnerDeath` → `removeAllOf(OWNER_DEATH)` → `eject`, marked. The server's later removal at his respawn (`setRemoved`) | — | YES: our mark; and `isDead()` | ALLOWED (c), (d) |
| 12 | his quit | ours first: `onQuit` → `removeAllOf(QUIT)` → `eject`, inside `PlayerQuitEvent` (`PlayerList.remove` 30-57). Then `CraftPlayer.disconnect` (66; INFERRED that it reaches `ServerPlayer.disconnect`, whose body is READ: it sets `disconnected` (2) then calls `stopRiding` (27)); `PlayerList.remove` 176-208 | — | YES: our mark; and `isConnected()` is false (`CraftPlayer.isConnected` is `!hasDisconnected`, which reads that field) | ALLOWED (c), (d) |
| 13 | **the wolf carries him through a portal** | `Entity.canUsePortal` refuses only a PASSENGER, so the wolf may (READ); `Entity.teleportCrossDimension` 23 throws its passengers off before anything else | INFERRED: the passengers are then teleported with it (28-86), his own teleport raises `PlayerTeleportEvent` and row 7 takes him off; the old wolf is removed (163) | **NO**: nothing at the event says portal | **REFUSED (K3), listed first** |
| 14 | **a chorus fruit** (any `teleport_randomly` consume effect) | `TeleportRandomlyConsumeEffect.apply` 112-119 `stopRiding`, then `randomTeleport` (142) | INFERRED: the random teleport then raises `PlayerTeleportEvent` and row 7 takes him off | **NO** at the first dismount | **REFUSED (K3), listed** |
| 15 | **`/ride <him> dismount`** | `RideCommand.dismount` 20-21 | he stays seated | **NO** | **REFUSED (K3), listed** |
| 16 | **another plugin's call** | `CraftEntity.leaveVehicle` 13, `eject` 13, `removePassenger` 22 | he stays seated | **NO** (ours mark themselves; R2) | **REFUSED (K3), listed** |
| 17 | the server re-adding him to a world | `ServerLevel.addPlayer` 28-29 `unRide`, after a warning | — | NO | REFUSED; INFERRED unreachable in play |
| 18 | end credits | `ServerPlayer.showEndCredits` `unRide` | — | — | UNREACHABLE while he rides: a passenger cannot use a portal (row 13) |
| 19 | a lead | `Leashable.setLeashedTo` 114-118 | — | — | UNREACHABLE: `Player` is not `Leashable` (its class header) |
| 20 | mob and vehicle sites: `AgeableMob`, `BeehiveBlockEntity`, `ConversionType`, `Display`, `DismountOrSkipMounting`, `ForceUnmount`, `PiglinAi`, `RunAroundLikeCrazyGoal`, `Shulker`, `AbstractBoat`, `Minecart` | each acts on its own mob or its own vehicle's passengers | — | — | NOT HIM ON THE WOLF |

### R2. WHAT OUR OWN RIDE CODE ENDS, AND WHERE

- **READ, before this branch: one path.** `SummonRides.eject` (R12), called from `SummonRemovals.discard` for every
  removal cause (rows 3, 4, 11, 12). It marks him (`SummonStore.ejecting`), calls `body.removePassenger`, which raises the
  dismount synchronously, and takes the mark after. `SummonRides.mount` adds a passenger and removes none. `MobPouncer`
  removes a mob rider, never a player.
- **READ: our other code that dismounts a player does it through the server's teleport,** unmarked until now: the fight's
  teleports (`FightInstance`, `FightFixtures`, `player.teleport`), and the Blink tome (`BlinkTomes`,
  `player.teleportAsync`; INFERRED that it reaches `ServerPlayer.teleport` as `teleport0` does). Row 7.
- **Built on this branch: `SummonRides.leaving`,** which ejects him through the same `eject` at the three events of rows
  7, 8 and 9, only on a ride that cannot be knocked off.

### K1 TO K7 — BUILT

- **K2: the setting is `ride.can_be_knocked_off`** (CC'S CALL, the name), a boolean, optional; not authored, it is true
  and the ride behaves as before. `bone_whistle_wolf.yml` sets it `false`, marked BEN 2026-12-15 with his words. Any
  other value is refused by name (`SummonLoaderRideTest.theKnockOffSetting_loadsBothWays_defaultsToToday_andRefusesANonBoolean`).
- **K1, K6: the decision is `SummonRide.refusesDismount`** over `SummonRide.Leave` (the setting, sneaking, mount gone,
  ours ending, rider leaving, spectating), executed by `SummonNoKnockOffTest`, every combination of the six.
- **The wiring:** `RpgListeners.onRideDismountGuard` (HIGH), for a player only, asks `SummonRides.refuses`, which reads
  the six values (`SummonRides.leave`) and asks core; the handler cancels, and writes the trace line through
  `SummonRides.refused` only when the cancel stood. (`SummonRides` itself cancels nothing, so R11's pinned
  `SummonRideWiringTest.theOneDismountListenerNeverCancels_andUndoesTheRide` stands unchanged.) `onRideTeleport`,
  `onRideRemount` and `onRideBed` (MONITOR, only an event that stands) call `SummonRides.leaving`.
  `NoKnockOffWiringTest` EXECUTES `refuses` and `leaving` over the shipped wolf's file, a real store and stand-ins for him
  and the wolf, and pins the four handlers' priorities and bodies by their source.
- **K4:** a refused dismount is cancelled at HIGH, so `onRideDismount` (MONITOR, `ignoreCancelled`) never runs: his ride,
  its loop, its notice and its log stand. A traced ride logs one `RIDE dismount-refused rider= body= summon= tick=` line.
  It names no cause, because R1 found none the event can name.
- **K5:** unchanged. A knock-off while he holds Shift is allowed and logged `reason=sneak`.
- **K7:** unchanged. The guard asks only about a PLAYER getting off a body of ours, so a player's charge still unseats a
  mounted mob of ours (`NoKnockOffWiringTest.aMobGettingOff_isNotAsked`).

### UNREAD UNTIL A BOOT

- That a spear's charge on him, mounted, leaves him seated, and what his client shows in the moment.
- That the trace line is written, with its tick.
- That each of rows 7 to 12 takes him off with the reason this read gives (`teleport`, `mount`, `bed`, sneak, and the
  removals' own), and that rows 13 and 14 end as INFERRED above.
- That the server raises these events in the order R1 read them.

## Q1 TO Q8. THE LOOT PASS, BEFORE ANYTHING IS WIRED (loot/a-reads, the seat's brief of 2026-12-15) — APPENDED, READS ONLY, NOTHING BUILT

Ben: *"Last thing for this update is the loot pass."*

**How it was read.** Server facts are READ by `javap -c -p` on the pinned server jar `run/versions/26.3/paper-26.3.jar`
(its manifest: `Implementation-Version 26.3-273-f9a9898`, `Build-Number 273`, the build `pom.xml`'s `paper.version`
names), and from `paper-api-26.3.build.273-stable-sources.jar`. Data files are READ from the listing of that same jar
(`jar tf`), under `data/minecraft/loot_table/`. Our code is READ at `a967a2e1` (this branch's base); methods are named,
not lines. Each statement is marked **READ**, **INFERRED** (and from what) or **UNVERIFIED**. Paths: `P/` =
`paper/src/main/java/io/github/butterflysmp/rpg/paper/`, `C/` = `core/src/main/java/io/github/butterflysmp/rpg/core/`,
`RES` = `paper/src/main/resources/`.

**Not read here, by design:** Ben's live server's own files (its `config/`, its world). Everything said about his world
is INFERRED from the server's code, and says so.

### IN PLAIN WORDS (for Ben)

**Q1. When a mob dies.** The server tells plugins with one event, and that event holds the mob's drop list, which a
plugin can add to. The server's own "who killed it" is the last player to hurt it in the 5 seconds before it died (or the
owner of a tamed wolf that did). For our mobs, whose health is ours, the player whose hit took the last of that health
is named the killer; a fall or a fire that finishes a mob names nobody of ours. A summon's kill is credited to its owner.
Today nothing of ours adds a drop to any death. A custom mob of ours (the Knell, the Phalanx and the others) drops what
the vanilla mob it is built on drops, but never the weapon it holds. A summon drops nothing, and the dragon in the fight
drops nothing.

**Q2. A chest's loot.** A chest in a structure does not hold its items when the world is made. It holds only "which
table, and a seed", and rolls its items the first time anything touches it: a player opening it, a hopper pulling from
it, or its being broken. That roll raises one event a plugin can add items to. It names the player only when a player
opened it; a hopper or a break names nobody. **So every structure chest on your world that nobody has opened yet will
roll under whatever build is running when it is first opened, this loot pass included.** A chest already opened has
rolled, and never rolls again (unless a Paper setting that refills chests is on: it is off on the test server; yours is
not read). A minecart chest, a chest boat, a barrel, a hopper, a shulker box and a decorated pot roll through the same
event. Brushing sand, a trial vault, a trial spawner's reward and fishing each use a different event.

The server's **58 chest loot tables** (READ, `jar tf`):

```
abandoned_camp_common_chest  abandoned_camp_secret_chest  abandoned_mineshaft  ancient_city  ancient_city_ice_box
bastion_bridge  bastion_hoglin_stable  bastion_other  bastion_treasure  buried_treasure  desert_pyramid
end_city_treasure  igloo_chest  jungle_temple  jungle_temple_dispenser  nether_bridge  pillager_outpost  ruined_portal
shipwreck_map  shipwreck_supply  shipwreck_treasure  simple_dungeon  spawn_bonus_chest  stronghold_corridor
stronghold_crossing  stronghold_library
trial_chambers/corridor  trial_chambers/entrance  trial_chambers/intersection  trial_chambers/intersection_barrel
trial_chambers/reward  trial_chambers/reward_common  trial_chambers/reward_ominous  trial_chambers/reward_ominous_common
trial_chambers/reward_ominous_rare  trial_chambers/reward_ominous_unique  trial_chambers/reward_rare
trial_chambers/reward_unique  trial_chambers/supply
underwater_ruin_big  underwater_ruin_small
village/village_armorer  village/village_butcher  village/village_cartographer  village/village_desert_house
village/village_fisher  village/village_fletcher  village/village_mason  village/village_plains_house
village/village_savanna_house  village/village_shepherd  village/village_snowy_house  village/village_taiga_house
village/village_tannery  village/village_temple  village/village_toolsmith  village/village_weaponsmith
woodland_mansion
```

Each is `minecraft:chests/<name>`. Beside them, and not chests: `barrels/abandoned_camp_barrel`;
`pots/trial_chambers/corridor`; `archaeology/` (`desert_pyramid`, `desert_well`, `ocean_ruin_cold`, `ocean_ruin_warm`,
`trail_ruins_common`, `trail_ruins_rare`); `dispensers/trial_chambers/` (`chamber`, `corridor`, `water`);
`gameplay/piglin_bartering`; `gameplay/fishing` (and its `fish`, `junk`, `treasure`).

**Q3. A piglin's barter.** One event, holding the list of what the piglin will throw, which a plugin can add to. **It
names no player.** The piglin throws the items toward the nearest player it can see, or somewhere at random if it sees
none, and that need not be the player who gave it the gold.

**Q4. Every mob whose death could be a source: 90 vanilla types** (93 living entity types, less `player`, `armor_stand`
and `mannequin`; two separate reads of the jar agree on the 93):

```
allay armadillo axolotl bat bee blaze bogged breeze camel camel_husk cat cave_spider chicken cod copper_golem cow
creaking creeper dolphin donkey drowned elder_guardian ender_dragon enderman endermite evoker fox frog ghast giant
glow_squid goat guardian happy_ghast hoglin horse husk illusioner iron_golem llama magma_cube mooshroom mule nautilus
ocelot panda parched parrot phantom pig piglin piglin_brute pillager polar_bear pufferfish rabbit ravager salmon sheep
shulker silverfish skeleton skeleton_horse slime sniffer snow_golem spider squid stray strider sulfur_cube tadpole
trader_llama tropical_fish turtle vex villager vindicator wandering_trader warden witch wither wither_skeleton wolf
zoglin zombie zombie_horse zombie_nautilus zombie_villager zombified_piglin
```

**And our seven** (`RES/content/mobs/`), each the vanilla type it is built on:

| ours | built on |
|---|---|
| `dark_mage` (Withered Dark Mage) | `wither_skeleton` |
| `ender_dragon` (the fight's) | `ender_dragon` |
| `knell` | `wither_skeleton` |
| `phage` | `creeper` |
| `phalanx` | `wither_skeleton` |
| `skreel` | `wither_skeleton` |
| `withered_mount` | `spider` |

One of ours is told from its vanilla type by a tag on that one mob (`mob_id`, holding our id), never by its type: a
plain wither skeleton carries no tag. Our mobs appear only by a dev command, in the dev-opened dragon fight, or as a
Phage's split children.

**Q5. Turning an id into an item of ours.** `/rpg give` does four things: makes the item, rolls its enchant slots, rolls
its gear score around **the receiving player's current gear score**, and puts it in his inventory. The enchant roll needs
no player. **The gear score does: with no player, the item gets no score at all, and reads as 100 for ever** (nothing
scores it later). The catalogue is not part of making it: whoever's inventory it lands in discovers it. If a different
player picks it up, it keeps the score it was rolled with for the first player; nothing re-rolls.

**Q6. The cascade as built.** Rarest first: each rarity gets one roll; the first to land, with at least one item listed
for it, gives one item from its list, each equally likely. A rarity that lands with nothing listed is skipped and the
next one rolls (your rule). A source may set its own chances and must list each item under the item's own rarity. One
roll gives at most one item. **No source can yet say where it applies (which mob, which chest, a barter): the file has
no word for it, and a word added today would be ignored without a warning.** Today the file has no real source at all.

**Q7. Every item of ours a survival player cannot get today: 34 ids.** 16 weapons, 8 armour pieces, all 10 accessories,
and none of the tools, shields, or the other weapons and armour.

| id | kind | class | rarity | dev item | Ben's words in the repo on where it comes from (file) |
|---|---|---|---|---|---|
| `blast_fungus` | weapon | mage | uncommon | no | *"5. Loot only, bastion chests, and pigging barters."* (`RES/content/weapons/blast_fungus.yml`; `docs/plans/PLAN-blast-fungus.md`) |
| `blaze_kings_staff` | weapon | mage | legendary | no | none found |
| `blaze_lantern` | weapon | summoner | uncommon | no | *"7. Same as before minus the crafting recipe."* (no source named) (`weapons/blaze_lantern.yml`) |
| `bone_club` | weapon | melee | common | no | *"7. Yes"* (`weapons/bone_club.yml`), which `PLAN-bone-club.md` M11 records as "Ben: skeleton drops, "Yes" to carrying it"; the question his 7 answered is not quoted in the repo |
| `broken_bottle` | weapon | melee | common | no | *"5. Only lootable from Shipwrecks and Sunken Treasure"*; *"1. We will do loot from the world in a separate pass. Just have CC note it 2. Both actually 3. Leave it for now"* (`docs/plans/PLAN-broken-bottle.md`, which reads "Both" as buried treasure and underwater ruin chests) |
| `dragons_breath` | weapon | ranger | legendary | no | none found |
| `dragons_plume` | weapon | ranger | legendary | no | none found |
| `gilded_bow` | weapon | ranger | uncommon | no | *"These are improved versions of the normal three obtained from the nether. But we will add that in the loot pass."* (`weapons/gilded_bow.yml`, and the same in the crossbow's and slingshot's) |
| `gilded_crossbow` | weapon | ranger | uncommon | no | as `gilded_bow` (`weapons/gilded_crossbow.yml`) |
| `gilded_slingshot` | weapon | ranger | uncommon | no | as `gilded_bow` (`weapons/gilded_slingshot.yml`) |
| `knell_beam` | weapon | mage | epic | no | *"Nothing right now, It will be a dragon drop later"* (`weapons/knell_beam.yml`; `docs/gates/GATE-knell-beam.md`) |
| `locust` | weapon | ranger | rare | no | none found |
| `revenant_repeater` | weapon | ranger | rare | no | loot only *"Yes"* (`weapons/revenant_repeater.yml`) |
| `short_bow` | weapon | ranger | common | no | none found |
| `soul_knife` | weapon | melee | rare | no | *"6. yes"*, asked "whether it is loot only" (`weapons/soul_knife.yml`; `docs/plans/PLAN-souls.md`) |
| `withered_shortbow` | weapon | ranger | uncommon | no | none found |
| `wither_rot_helmet`, `_chestplate`, `_leggings`, `_boots` (4) | armour | *"3. Still a mage set"* | rare | no | *"6. loot only for now"* (`armor/wither_rot.yml`) |
| `chainmail_helmet`, `_chestplate`, `_leggings`, `_boots` (4) | armour | none | common | no | none found |
| `blink_tome` | accessory | mage | rare | no | none in his quoted words; the file's own summary reads "(rare book, no other stats, no scaling, loot only)" (`accessories/blink_tome.yml`) |
| `healing_tome` | accessory | mage | rare | no | *"9. Loot only"* (`docs/plans/PLAN-healing-tome.md`) |
| `mana_necklace` | accessory | any | common | no | *"8. Loot only"* (`accessories/mana_necklace.yml`) |
| `clump_of_gold` (the Piglin Belt) | accessory | any | uncommon | no | *"3. Any slot, Raw Gold, Loot only"*; *"When we do a loot pass, this will be a drop from piglin brutes and spawn in bastion chests"* (`accessories/clump_of_gold.yml`) |
| `brawlers_gauntlet` | accessory | melee | rare | **yes** | *"First I'd like to mark the following accessories as dev items and slated for deletion"* (`content/loot/cascade.yml`'s note) |
| `fletchers_quiver` | accessory | ranger | rare | **yes** | as above |
| `sages_scroll` | accessory | mage | rare | **yes** | as above |
| `keen_charm` | accessory | any | uncommon | **yes** | as above |
| `mending_charm` | accessory | any | uncommon | **yes** | as above |
| `ward_charm` | accessory | any | uncommon | **yes** | as above |

"None found" is a search, not a reading of every word: see the detail.

**Q8. What could go wrong.** (1) One chest cannot roll twice by itself, but a double chest is two chests and rolls
twice; a Paper refill setting, if your server has it on, rolls a chest again for each player; and a chest with no free
slot left loses the extra items silently. (2) A mob that is revived by a plugin and dies again raises the death event
twice. (3) Nothing limits a farm today: a mob from a spawner, a mob finished in a grinder after one player hit, and a
barter farm would each roll every time. The server can tell a spawner's mob apart; nothing of ours asks. (4) A drop
cannot be made for a player who is offline, because a kill is credited only to a player who is there. Items left on
the ground in the fight's world are lost, because that world is deleted after the win. (5) Chunks made before this
build need nothing: their unopened chests roll when first opened, and their mobs die under the new code.

### Q1. A MOB'S DEATH — THE DETAIL

- **The event is `EntityDeathEvent`.** READ (paper-api source): it carries the dying `LivingEntity`, the
  `DamageSource` (`getDamageSource`), a mutable `getDrops()` list, `get/setDroppedExp`, death-sound fields, and it is
  `Cancellable` with `setReviveHealth`. **It has no killer field.**
- **The drops can be added to.** READ (`CraftEventFactory.callEntityDeathEvent(ServerLevel, LivingEntity, DamageSource,
  List<Entity$DefaultDrop>, boolean)`): the event's list is a `io.papermc.paper.util.TransformingRandomAccessList` over
  the server's `DefaultDrop` list, built with two functions (to and from). After the event, the server walks the
  list, skips null and empty stacks, and spawns each (`DefaultDrop.runConsumer`). That an `add` on the event's list
  becomes a dropped item: INFERRED from the two-way list and the walk; the repo's `onSummonDeathDrops` javadoc READs
  the list as mutable.
- **The server's killer is `LivingEntity.getKiller()`**, READ: `CraftLivingEntity.getKiller` returns
  `LivingEntity.getLastHurtByPlayer()`. That is set by `LivingEntity.resolvePlayerResponsibleForDamage` (READ) when the
  damage source's entity is a `Player`, or a TAMED `Wolf` with an owner (the owner's UUID), each for `100` ticks
  (`bipush 100`); `baseTick` counts it down and clears it at 0 (READ). It is looked up with
  `EntityReference.getPlayer(ref, level())` (READ), so a player not in the mob's level resolves to none (INFERRED from the
  level argument).
- **When the killer is absent.** From the READ above: fire, a fall, another mob or the void name a killer only if a player
  (or his tamed wolf) hurt the mob in the last 100 ticks (INFERRED). An arrow's damage source entity is its shooter
  (INFERRED, vanilla's `DamageSource.getEntity` is the causing entity; not re-read here).
- **OUR kill credit** (READ, `P/health/MobDeathSystem.onChange`): when OUR custom health reaches 0, the killer is
  `Bukkit.getPlayer(change.dealer())` if the hit's dealer is a player, then `mob.setKiller(killer)`, the souls callback,
  `mob.setHealth(0)` (which raises `EntityDeathEvent`), and the two kill statistics by hand. The dealer is resolved by
  `P/adapter/Attribution.attributableSource` (READ): the source id looked up in the TARGET's world, and only if the
  current region owns it, else unattributed.
  - **A vanilla fall, fire or mob hit on a mob of ours** reaches our health through `RpgListeners`' reroute with
    `attributableId(event, target)` (READ): the damage source's causing entity, else **the target itself**. So a fall or
    fire kill names the mob, not a player, and `setKiller` is not called. Vanilla's own `lastHurtByPlayer` from an
    earlier player hit may still name him (INFERRED: the melee rider's token hit is vanilla damage).
  - **A summon's kill** (READ, `P/summon/SummonGoal`, `SummonBites`): `applyDamageAs(SUMMON, damage, summon.owner(), …)`,
    so the dealer is the OWNER, and he is the killer. `P/souls/SoulKills.onCreditedKill` then refuses the soul with
    `SUMMON_KILL` (`C/souls/SoulKillRule`: a SEAT PLACEHOLDER, open for Ben). The Bone Whistle wolf is untamed and
    ownerless to the server (READ, `RpgListeners`' D1 javadoc), so vanilla's tamed-wolf credit never applies.
  - **A scorch tick** is dealt with the applier's id (READ, `P/adapter/EntityScorchSink`, `applyDamage(amount,
    applierId, …)`), so a burn of ours credits who lit it. **An ability's projectile:** that it is dealt with the
    caster's id is INFERRED (a dev command's `applyDamage(amount, player.getUniqueId())` in `RpgCommand` and the scorch
    path were READ; each effect's was not).
- **Our handlers on that event today** (READ, `P/listener/RpgListeners`): `onShotDeath` (LOWEST) clears a Phalanx shot's
  drops and XP; `onSummonDeathDrops` (HIGHEST) clears a summon's drops and XP (Ben: *"1. Yes, no item drops"*; the XP is
  the seat's); `onMobDeath` (MONITOR) feeds the fight, the Phage's growth and its split; `onSummonBodyDeath`,
  `onBehaviourTargetDeath` and `onEntityDeath` (Ignite) forget state. **None adds a drop** (READ: the only `getDrops()`
  writes in `P/` are three `clear()`s).
- **A custom mob of ours today** (READ, `P/health/MobSpawner.stampCustom`): its content's main-hand and off-hand items
  are set with drop chance `0f`. Nothing clears its other drops, so it drops what its base type's loot table gives
  (INFERRED: no clearing handler, and the summon javadoc READ that a `setHealth(0)` death runs the loot table).
- **The dragon fight's win** (READ, `P/fight/FightInstance.onDragonDeath`, reached from `onMobDeath` at MONITOR): it
  logs, then sets the XP to 0 and `getDrops().clear()` (a SEAT PLACEHOLDER), tells the participants, and
  `win_return_ticks` later ends the arena (the javadoc: everyone returned, the world unloaded, its folder deleted). The
  rift is opened only by `/rpg fight rift`, behind `Permissions.DEV` (READ, `P/fight/FightCommand.build`).

### Q2. A CHEST'S LOOT — THE DETAIL

- **The event is `org.bukkit.event.world.LootGenerateEvent`** (READ, paper-api source). It carries the world, `getEntity()`
  ("the entity used as context", the loot context's `THIS_ENTITY`; null "for inventories where entities are not required
  … such as hoppers"), `getInventoryHolder()` (null "if the loot was generated as a result of the block being broken"),
  the `LootTable` and `LootContext`, a mutable `getLoot()` ("Any items added or removed … will be reflected"), `setLoot`,
  `isPlugin()`, and it is `Cancellable`. Its javadoc: it is NOT called for an entity's loot table.
- **Where it fires** (READ): `LootTable.fill(Container, LootParams, RandomSource, boolean)` calls
  `CraftEventFactory.callLootGenerateEvent`, returns if cancelled, and places `getLoot()` into random free slots.
  **If it runs out of free slots, it logs a warning and returns, and the rest are not placed** (offsets 146 to 164).
  `LootTable.fill` has exactly three callers in the jar: `RandomizableContainer.unpackLootTable`,
  `ContainerEntity.unpackChestVehicleLootTable` and `CraftLootTable` (a plugin's `fillInventory`).
- **When** (READ): `RandomizableContainerBlockEntity` calls `unpackLootTable` from `isEmpty`, `getItem`, `removeItem`,
  `removeItemNoUpdate`, `setItem` and `createMenu`. `createMenu` passes the opening player; the others pass none
  (INFERRED from their signatures, which hold no player). A double chest's `ChestBlock$2$1.createMenu` unpacks both
  halves. `HopperBlockEntity` (`removeItem`, `setItem`, `getFullState`), `DispenserBlockEntity.getRandomSlot`,
  `DecoratedPotBlockEntity` (`getTheItem`, `splitTheItem`, `setTheItem`) and `ShulkerBoxBlock.playerWillDestroy` (with the
  player) call it too. A hopper pulling from a loot chest, and a broken chest spilling, reach it through `getItem` with
  no player (INFERRED: those paths call the container's methods; not read).
- **At generation: no roll.** READ: `RandomizableContainer.setBlockEntityLootTable` stores the table key and a
  `RandomSource.nextLong()` seed, nothing more, and no generation code calls `LootTable.fill` (its three callers above).
  `unpackLootTable` then clears the key (`setLootTable(null)` behind `PaperLootableInventoryData.shouldClearLootTable`),
  so a container rolls once.
- **A chest generated but never opened on Ben's live world** still holds its key and seed and rolls at first touch, under
  the build running then (INFERRED from the READ above; his world is not read).
- **Paper's refill** (READ, `RandomizableContainer.unpackLootTable` asks `PaperLootableInventoryData.shouldReplenish`):
  the test server's `run/config/paper-world-defaults.yml` has `lootables: auto-replenish: false` (READ). Ben's server's
  setting is UNVERIFIED.
- **Who is the player:** the opener, through `createMenu` and `THIS_ENTITY` (READ: `callLootGenerateEvent` reads
  `LootContextParams.THIS_ENTITY`); none for a hopper or a break (INFERRED, above).
- **The other containers:**
  - **minecart chest and chest boat:** `AbstractMinecartContainer` and `AbstractChestBoat` call
    `ContainerEntity.unpackChestVehicleLootTable`, which calls `LootTable.fill`: **the same event** (READ).
  - **barrel, hopper, dispenser, shulker box:** `RandomizableContainerBlockEntity`s, **the same event** (READ for the
    hopper and dispenser calls; the barrel and shulker box being such block entities is INFERRED from the barrel table
    `barrels/abandoned_camp_barrel` and `ShulkerBoxBlock`'s call).
  - **decorated pot:** `DecoratedPotBlockEntity` calls `RandomizableContainer.unpackLootTable`: **the same event** (READ).
  - **suspicious sand or gravel (brush):** `BrushableBlockEntity.unpackLootTable` calls `LootTable.getRandomItems`, not
    `fill`, so **no `LootGenerateEvent`**; `dropContent` raises `CraftEventFactory.handleBlockDropItemEvent(…,
    ServerPlayer, …)`, i.e. **`BlockDropItemEvent`**, with the brushing player (READ).
  - **trial vault:** `VaultBlockEntity$Server.tryInsertKey` raises **`BlockDispenseLootEvent`** (READ), which names the
    player and has `get/setDispensedLoot` (READ, paper-api). **A trial spawner's reward** (`TrialSpawner.ejectReward`)
    raises the same event, whose javadoc says it "may not have a player" (READ).
  - **fishing:** `FishingHook.retrieve` calls `LootTable.getRandomItems` and raises **`PlayerFishEvent`** (READ).

### Q3. A PIGLIN'S BARTER — THE DETAIL

- **The event is `PiglinBarterEvent`** (READ, paper-api): `getEntity()` is the `Piglin`, `getInput()` a copy of the item
  bartered, `getOutcome()` "a mutable list", `Cancellable`. **No player field.**
- READ, `PiglinAi.stopHoldingOffHandItem`: when the off-hand item `isBarterCurrency`, `getBarterResponseItems` rolls
  `BuiltInLootTables.PIGLIN_BARTERING` (`getRandomItems`), then `callPiglinBarterEvent`; if not cancelled, the server
  reads `getOutcome()` and `throwItems` it. `throwItems` reads the `NEAREST_VISIBLE_PLAYER` memory: present,
  `throwItemsTowardPlayer`; absent, `throwItemsTowardRandomPos`. **So the outcome can be added to, and who it reaches is
  whoever stands nearest** (INFERRED: that player is not necessarily the one who threw the currency).
- `PiglinAi` is the only caller of `callPiglinBarterEvent` in the jar (READ), so a piglin brute does not barter.

### Q4. THE MOBS — THE DETAIL

- READ: `net.minecraft.world.entity.EntityTypes` declares **162** `EntityType` constants. Each constant's class was walked
  up its superclass chain (`javap` per class) to `net.minecraft.world.entity.LivingEntity`: **93** reach it. Controls:
  `ZOMBIE` reaches it; `ARROW`, `ITEM`, `MARKER` and `INTERACTION` do not.
- READ, a second instrument: the jar holds **93** files `data/minecraft/loot_table/entities/<id>.json` (sheep's colour
  tables, in `entities/sheep/`, aside). The two sets of 93 ids are identical (`diff`, no output, `SAME`). The constant
  name lowercased is taken as the id (INFERRED; it matched all 93 loot table names).
- `player`, `armor_stand` and `mannequin` are in the 93 and left out of the list above (CC'S CALL 1).
- **Ours:** READ, `RES/content/mobs/*.yml` `base_entity:`. READ, `P/adapter/Keys`'s `mobId` javadoc: "An entity carrying
  this IS one of ours … an entity without it is vanilla … Keyed per-ENTITY, never per-type". It is written in
  `MobSpawner.stampCustom`, whose callers are `/rpg spawn` (`Permissions.DEV`), `/rpg spawn`'s mount, `FightInstance`'s
  two spawns and `MobSplitter` (READ, a grep of `stampCustom(`).

### Q5. THE MINT FOR A DROP — THE DETAIL

- READ, `P/command/RpgCommand.give`: the id resolves against weapons, shields, armour, tools and accessories in that
  order; a full inventory refuses; then `GearItems.mint(definition, adapters)`,
  `EnchantRollItems.rollOnAcquire(item, definition, adapters)`, `GearScoreItems.stampOnAcquire(item, definition, player,
  adapters)`, then `addItem`. The crafting mint (`P/menu/InventoryCraft`) and convert-on-arrival
  (`P/weapon/ArrivalConverter.convert`) make the same three calls (READ).
- **What needs a player:** only the gear score. READ, `stampOnAcquire`: `if (item == null || player == null) return;`,
  then the band is centred on `averageOf(player, …)`, the player's five seats as they are now. With no player there is
  **no stamp**, and an absent stamp reads `GearScore.ABSENT`, which is `100` (READ, `C/weapon/GearScore`). Nothing stamps
  it later: the class javadoc says gear "is never scored retroactively", and arrival leaves a tagged item alone
  (`ArrivalClaims.decide`: `LEAVE_TAGGED`, READ).
- **What does not:** the enchant roll (READ, its signature has no player). **The catalogue is not in the mint:**
  `RpgListeners.onInventorySlotChange` calls `catalogue().possess(player, item, "slot-change")` for any item reaching any
  slot of that player's inventory (READ), so the receiver discovers it.
- **With no player** (Q1's unattributed death, Q2's hopper or break): a minted item would carry an enchant roll and no
  score (INFERRED from the READ above).
- **A different player picks it up:** READ, `stampOnAcquire` is a no-op on an item already stamped, and
  `GearScoreItems.carry` keeps the stamp across every re-mint, so the first player's band stays. The picker discovers it
  in the catalogue. That nothing else on the item names the player it was made for: INFERRED (no such key was found
  in the calls above; `Keys` was not swept for one).

### Q6. THE CASCADE AS BUILT — THE DETAIL

- **One roll** (READ, `C/loot/CascadeLoot.roll`): for each tier in order, draw once; if the draw is below the tier's
  chance and the source's pool for that rarity is non-empty, draw once more and return `PoolPick.UNIFORM`'s pick
  (`floor(draw × size)`, clamped). A landed rarity with an empty pool is recorded in `fellThrough` and the next tier is
  rolled. No tier landing gives nothing.
- **What a source may author** (READ, `P/content/LootLoader.source`): `tiers:` (optional; absent, the default's) and
  `pools:` (rarity → list of ids). **It reads no other key**, so any other key (a `where:`, a `rolls:`) is ignored without
  a warning (READ: `source` asks for nothing else).
- **What the loader refuses, whole, by name** (READ, `LootLoader` and `C/loot/CascadeTable`'s constructor): no
  `default:`; `tiers:` absent where asked or empty; a chance that is not a number; a chance outside [0, 1]; an unknown
  rarity; tiers out of rarity order or repeated; a 1.0 tier above another; a pool naming a dev item (checked first); an
  unknown id; an item under a rarity not its own; a real source whose id starts `dev_`; a dev source whose id does not.
- **Several items of one rarity:** yes, a pool is a list; one is picked uniformly (READ, above).
- **More than once per event:** nothing in the cascade does it. `CascadeLoot.roll` returns at most one item; only the dev
  `LootRolls.roll` loops (READ).
- **`sources: {}`** loads no source (READ, the shipped `cascade.yml`; the Loaded line's `0 sources []` is INFERRED for a
  non-dev server). **The dev source** `dev_example_not_a_drop` loads only when `RpgPlugin` passes `devServer` true (READ,
  `LootLoader.parse`), and is read only by `/rpg loot roll|odds`, behind `Permissions.DEV` and the dev marker (READ,
  `LootDevCommand.build`). Its pools: legendary `blaze_kings_staff, dragons_breath, dragons_plume`; rare `locust`;
  uncommon `boltor, cursed_emerald, lapis_staff, withered_shortbow`; common `flint_staff, short_bow`; no epic, no exotic.
- **The Loaded line** (READ, the test server's `run/logs/latest.log`, a dev boot): `Loaded loot 'cascade': default exotic
  1.00% (truly 1.000%), legendary 3.00% (truly 2.970%), epic 8.00% (truly 7.682%), rare 12.00% (truly 10.602%), uncommon
  20.00% (truly 15.549%), common 40.00% (truly 24.879%), nothing truly 37.318%; 1 sources [dev_example_not_a_drop]`.
- **No item ships at exotic** (READ, `cascade.yml`'s note: the Volley Stone, the only exotic, was deleted 2026-11-24), and
  the one epic, `knell_beam`, is in no pool; so at every source an exotic or epic that lands is skipped today (INFERRED
  from the rule above).
- **What a source would need to say WHERE it applies** (INFERRED; nothing is proposed): a key naming the kind of event
  (a mob's death, a container's roll, a barter, and any of Q2's other events wanted) and what it matches (a vanilla type
  from Q4, one of our `mob_id`s, a table key from Q2), which the loader validates against those lists and refuses whole
  when unknown, as it does an unknown item; and, since the loader ignores unknown keys today, that refusal must be
  built in the same change. Then a listener per event that finds the source and mints as Q5.

### Q7. THE ITEMS — THE DETAIL

- **The routes counted** (READ): a `craft_result:` on a weapon (the vanilla recipe mints it, and its material converts on
  arrival), on an armour piece, tool or shield (mints on craft); a recipe file in `RES/content/recipes/` (`mints:` boltor,
  bone_whistle, breacher, crystal_shard_staff, cursed_emerald, flint_staff, lapis_staff, living_lantern,
  mini_golem_seeds, slingshot); a result in `RES/content/smithing.yml` (netherite axe, boots, chestplate, helmet, hoe,
  leggings, pickaxe, shovel, spear, sword), which also converts on arrival (`C/weapon/ArrivalClaims.build`, RULING P).
  `GearItems.mint` has no other acquisition caller in `P/` (READ, a grep; the catalogue's and the recipe browser's mints
  are pictures, INFERRED from the menus' names).
- **The 16 weapons**: no top-level `craft_result:`, no recipe file, no smithing result (READ, each file's keys and the
  two lists above). The 26 other weapons each have one of the three routes (READ).
- **Chainmail:** its pieces have `craft_result:`, but the 26.3 jar has no `chainmail_*` recipe (READ,
  `data/minecraft/recipe/`, the earlier P1 read at the top of this file, not re-read here), and armour does not convert
  on arrival (READ, `ArrivalClaims`: "Only WEAPONS claim by `craft_result` on arrival"). So a vanilla chainmail piece a
  player finds stays vanilla (INFERRED).
- **Wither Rot:** no `craft_result`, no smithing row (READ, its file's note).
- **The accessories:** no recipe file names one, and none has `craft_result` (READ, a count per file: 0).
- **Left out:** the ammo (plain vanilla items, never minted: READ, the P1 table above) and the fragments (not items).
- **Ben's words:** READ by `git grep` over every non-Java file for each id and its display name, on lines that also hold
  `loot|drop|obtain|chest|barter|boss|reward|source` and `Ben|BEN`, then each file header read. The search found Ben's
  words for the rows that quote them (its positive control). **"None found" means that search found nothing, not that
  every line was read** (UNVERIFIED that he said nothing anywhere).

### Q8. WHAT COULD GO WRONG — THE DETAIL

- **A chest rolling twice:** READ, one container clears its key after its roll. A double chest is two containers and
  two events (READ, `ChestBlock$2$1.createMenu` unpacks both). A Paper refill, if on, rolls again per player
  (INFERRED from `shouldReplenish` and the config keys `max-refills`, `restrict-player-reloot`; READ that they exist).
  A plugin's own `fillInventory` raises the event with `isPlugin()` true (READ). An added item past the last free slot
  is not placed (READ, `LootTable.fill`).
- **A death delivered twice:** READ, `EntityDeathEvent` is cancellable with `setReviveHealth`, and the repo already
  guards growth, the split and Ignite against it (`RpgListeners`' javadocs).
- **Farms:** nothing of ours limits a roll: no cooldown, cap or per-player count in `C/loot/` or `LootLoader` (READ).
  `Entity.fromMobSpawner()` and `Entity.getEntitySpawnReason()` exist (READ, paper-api); **no code of ours calls either**
  (READ: a grep of `P/` for them is empty; the same grep finds `SpawnReason` in three files, its control). A grinder that
  lets a player land one hit inside 100 ticks of the death gets the credit (INFERRED from Q1). The barter event names
  no player (READ), so a barter cannot be priced on a player's gear score (INFERRED); whether a dispenser can feed a
  piglin is UNVERIFIED.
- **A player offline or in another world:** a kill of ours is credited only to `Bukkit.getPlayer(dealer)`, an online
  player (READ), whose hit resolved in the target's world (READ, `Attribution`). Summons are removed when their owner
  changes world or dies (READ, `onSummonOwnerChangedWorld`, `onSummonOwnerDeath`); on his quit, UNVERIFIED here. A
  chest's opener is in the world by definition (INFERRED). The fight's world is deleted after a win (READ, the
  `onDragonDeath` javadoc), so anything dropped on its ground is lost.
- **Chunks generated before this build:** their unopened containers roll under the new code (Q2, INFERRED for Ben's
  world); their opened ones never roll again (READ, the cleared key). A saved mob dies under the new code (INFERRED); a
  saved mob of ours keeps its `mob_id` tag (READ, a PDC tag).

### UNVERIFIED, AS ONE LIST

1. Ben's server's `lootables:` settings (auto-replenish and the rest).
2. That Ben's server is not a dev server, so it loads no dev source and its Loaded line reads `0 sources []`.
3. That an ability's projectile deals its hit with the caster's id (only a dev command's damage call and the scorch path were read).
4. That a summon outlives its owner's quit, or does not.
5. Whether a dispenser can feed a piglin a barter.
6. That Ben has said nothing about a source for `blaze_kings_staff`, `dragons_breath`, `dragons_plume`, `locust`,
   `short_bow`, `withered_shortbow`, chainmail or the Blink Tome (beyond its file's summary) anywhere the search missed.
7. That nothing on a minted item names the player it was minted for (`Keys` not swept).

### CC'S CALLS

1. Q4's list leaves out `player`, `armor_stand` and `mannequin`, which have loot tables but are not mobs.
2. Q2's list is the `chests/` folder only (58). The barrel, pot, archaeology, dispenser, bartering and fishing tables are
   listed beside it, not in it. The `chests/trial_chambers/reward*` tables are listed as chest tables because that is
   their folder; that a vault, not a chest, rolls them is INFERRED from their names and not read.
3. Q7 counts the chainmail pieces as unobtainable as ours (no recipe, no arrival conversion), and counts the six dev
   accessories, marked.

### WHERE THE BRIEF AND THE READ DIFFER

- The brief names `content/loot/cascade.yml`; the shipped file is `RES/content/loot/cascade.yml` (copied to the data
  folder's `content/loot/`).
- The brief lists the catalogue's discovery as part of turning an id into an item; it is not: the receiving player
  discovers the item when it reaches his inventory (Q5).

### STOPS

None.

## E1, E2, AND THE BUILD'S READS. THE LOOT PASS'S WORLD DROPS (loot/b-world-drops, the seat's brief of 2026-12-15) — APPENDED

**How it was read.** As Q1 to Q8 above: the pinned server jar `run/versions/26.3/paper-26.3.jar` (26.3 build 273), by
`javap -c -p` for code and by `jar xf` for data files. Structure templates (`data/minecraft/structure/**.nbt`, gzipped
NBT) were parsed by a scratch reader written for this read (not committed). Its positive controls: it scanned 207
templates, the same number extracted, and it found exactly the three shipwreck data markers that
`ShipwreckPieces.MARKERS_TO_LOOT` names. The E1 template scan and the E2 code read were done by two helper agents
and spot-checked here. `DesertPyramidPiece`'s one `createChest`, inside a loop over `Direction$Plane.HORIZONTAL`, was
re-read. So was `ArrivalClaims`' "Only WEAPONS claim by `craft_result`". So was `DefenseModifierItems`' lookup through
`ArmorDefenseSource.authored`. Every probability below was EXECUTED, by `perl`, as `1 - (1 - p)^n`. Each statement is
marked **READ**, **INFERRED** (and from what) or **UNVERIFIED**.

### IN PLAIN WORDS (for Ben)

**E1. How many chests one structure holds, and your chance of finding at least one of each item there.** Each chest
rolls every rule on its own. So a structure with more chests gives more chances. `n` is the number of chests of the
tables that rule names.

| structure | chests (basis) | at least one, per structure |
|---|---|---|
| Dungeon (monster room) | 0, 1 or 2 (READ) | Bone Club: 0% / 20% / 36% |
| Shipwreck | 1, 2 or 3, by which wreck shape was picked (READ) | Broken Bottle: 35% / 57.7% / 72.5%. Mana Necklace: 10% / 19% / 27.1% |
| Buried treasure | 1 (READ) | Broken Bottle 45%. Mana Necklace 20% |
| Desert temple | 4 (READ) | Soul Knife 59.0%. Mana Necklace 59.0% |
| Stronghold library | 1 in a short library, 2 in a tall one (READ); a stronghold has 0 to 2 libraries (READ) | Healing Tome: 20% / 36% per library, up to 59.0% for a stronghold with two tall ones. Blink Tome: 10% / 19% per library, up to 34.4% |
| Bastion | each chest piece holds 1 to 3 (READ); how many pieces one bastion gets is UNVERIFIED | per chest: Blast Fungus 20%, Piglin Belt 10% |
| End city | a tower top or the ship holds 2, one house holds 1; most pieces hold none (READ); the total per city is UNVERIFIED | per two-chest piece: Blink Tome 36% |

**E2. Vanilla armour a player is given.** A plain vanilla piece (leather, chainmail, iron, gold, diamond, copper) from a
villager, a chest or a mob's drop **stays vanilla**: it is never turned into ours. **Netherite is the exception:** it
does turn into ours on arrival. A vanilla piece **still protects for our number** for its material, read as if it were
ours at gear score 100. An iron chestplate gives our 16, not vanilla's 6. **A full set still gives its set bonus.** It
also **wears and breaks by our rules**. A vanilla enchantment on it (a librarian's Protection, say) **counts for
nothing**. **Its tooltip is vanilla's**: vanilla's name and vanilla's "+N Armor" line, so it shows less than it
gives. It has no lore of ours, no enchant slots and no gear score.

**Chainmail in particular:** a chainmail piece from an armourer stays vanilla. It protects for our 5 / 8 / 7 / 4
(helmet, chestplate, leggings, boots; vanilla's 2 / 5 / 4 / 1). Four pieces give the chainmail set's 50% faster reload.
Its tooltip says vanilla's "+5 Armor" on the chestplate where we count 8. Nothing in this pass touches it.

**W4. A full chest.** Our item cannot be the one lost in any of these twelve tables. A structure chest rolls while it
is still empty, and these tables roll at most 18 stacks (buried treasure). Two of ours make 20, against 27 slots.
If a container ever did run out of room, ours would be no more likely to be the lost one than any vanilla stack, since
everything is shuffled together first.

### E1. THE DETAIL

- **Dungeon** (READ, `MonsterRoomFeature.place`): an outer loop of 2 around an inner loop of 3 tries. A try places a
  chest with `chests/simple_dungeon` only on an empty spot with exactly one solid horizontal neighbour, then leaves the
  inner loop. So it holds 0 to 2.
- **Shipwreck** (READ, NBT scan of the 20 `shipwreck/*.nbt`, and `ShipwreckPieces`' static map: `map_chest` ->
  `shipwreck_map`, `supply_chest` -> `shipwreck_supply`, `treasure_chest` -> `shipwreck_treasure`):
  - Full and `with_mast` wrecks: one of each, 3.
  - Every `backhalf`: map and treasure, 2.
  - `upsidedown_fronthalf`: map and supply, 2.
  - `sideways_fronthalf` and `rightsideup_fronthalf`: supply only, 1.
  - Each `_degraded` copy matches its original.
  - One template is picked per wreck (READ, `Util.getRandom` over the ocean list of 20 or the beached list of 11). The
    spread across wrecks is INFERRED from a uniform pick, not measured.
- **Buried treasure** (READ, `BuriedTreasurePieces$BuriedTreasurePiece.postProcess`): one `createChest` with
  `chests/buried_treasure`.
- **Desert pyramid** (READ, `DesertPyramidPiece.postProcess`, re-read here): the class's only `createChest` call, in a
  loop over the 4 horizontal directions, guarded per direction. So it holds 4.
- **Stronghold library** (READ, `StrongholdPieces$Library.postProcess`): one chest, and a second when `isTall`. The
  piece is registered with weight 10 and at most 2 per stronghold (READ, `StrongholdPieces.<clinit>`). Nothing
  guarantees a library (INFERRED), so a stronghold holds 0 to 4 library chests. How often a library is tall is
  UNVERIFIED.
- **Bastion** (READ, NBT scan, literal `LootTable` tags; no data markers):
  - `bastion_treasure`: `treasure/bases/centers/center_0`, `_2` and `_3` hold 1 each; `center_1` holds 2.
  - `bastion_bridge`: `bridge/starting_pieces/entrance` holds 1.
  - `bastion_hoglin_stable`: `large_stables/inner_3` and `small_stables/inner_2` hold 1 each.
  - `bastion_other`: about twenty pieces hold 1 to 3 each.
  - The four bastion types are weighted 1:1:1:1 (READ, `starts.json`).
  - **How many chests one bastion holds is UNVERIFIED**: jigsaw assembly decides it, and it was not simulated.
- **End city** (READ, NBT scan and `EndCityPieces$EndCityPiece.handleDataMarker`: a marker starting `Chest` places
  `end_city_treasure` below it):
  - `fat_tower_top` holds 2, `ship` holds 2, `third_floor_2` holds 1. No other template has one.
  - At most one ship per city (READ, `EndCityPieces$3`).
  - The fixed start pieces hold none, so a city can hold 0 (INFERRED).
  - **The maximum and the typical total are UNVERIFIED** (random recursion, capped at depth 8).

### E2. THE DETAIL

- **One door for all three routes** (READ, `RpgListeners.onInventorySlotChange` and its javadoc; `convertArrivalsOnJoin`
  as the backstop): a trade result, a take from a container and a picked-up drop all arrive as a slot change. Each asks
  `ArrivalClaims.decide`, and mints only on `MINT`.
- **Armour does not claim on arrival** (READ, `ArrivalClaims`, re-read here: *"Only WEAPONS claim by `craft_result` on
  arrival"*). RULING P adds the smithing results, and the four netherite armour pieces are among them (READ,
  `content/smithing.yml`). The boot line `Convert-on-arrival: 17 materials` of 2026-12-12 lists the four netherite
  pieces and no other armour (READ, an older `run/logs/latest.log` that predates the spears). That this still holds at
  `386723aa` is INFERRED from `build`'s rule, not re-read in a log.
  - **2026-12-17, superseded by `u3/c-vanilla-armour-converts`:** an armour piece's `craft_result` now claims arrival
    as a weapon's does (Ben: "Vanilla armour that arrives from a chest or a mob becomes our armour"), so every piece of
    the six crafted sets converts; the boot line reads `Convert-on-arrival: 48 materials` (EXECUTED,
    `BootCountLinesTest.convertOnArrivalIsMeasured`). The read above is kept as it was taken.
  - **2026-12-17, again, `u3/d-tools-and-shield-convert`:** a tool's and a shield's `craft_result` claims arrival too
    (Ben: "Yes", to converting the 24 tools, shears and the shield by the swords' rule); the boot line reads
    `Convert-on-arrival: 74 materials` (EXECUTED, the same test). The 48 above is kept as it was taken.
- **What it protects for** (READ, `DefenseModifierItems.scan`, re-read here, through `ArmorDefenseSource.authored`,
  "the tag first, then the material"): an untagged piece reads its material's authored `defense:`. `GearScore` scales
  that by an absent stamp, `100`, a factor of exactly 1 (READ, `C/weapon/GearScore`). Iron chest is 16 (READ,
  `content/armor/iron.yml`). A material no file covers keeps vanilla's points (READ, the A1 comment in `scan`).
- **Set bonus** (READ, `ArmorSetItems.active` javadoc: "a minted piece and an untagged one of the same material count
  identically").
- **Wear** (READ, `ArmorDurability` javadoc: an untagged piece of a content material wears). A broken piece contributes no
  Defense (READ, `scan`).
- **Vanilla enchantments** (READ, `EnchantItems.read` decodes our tag only): a vanilla Protection adds nothing (INFERRED).
- **The armour bar** shows our reduction (READ, `ArmorBarOverride.apply`).
- **Tooltip** (READ, `ArmorItems`: our lore, name and `HIDE_ATTRIBUTES` are written only at the mint; the only item
  packet rewrite, `AmmoTooltipListener`, rewrites ammo materials only): vanilla's own tooltip (INFERRED from both).
- **Chainmail** (READ, `content/armor/chainmail.yml`: `defense` 5, 8, 7, 4, each `# BEN 2026-11-25 (was vanilla's ...)`;
  every piece carries `craft_result`, which for armour mints on craft only). It is not in the arrival list, and has no
  smithing row (READ). So a chainmail piece from any source stays vanilla, protects for 5 / 8 / 7 / 4, and four give its
  set bonus (INFERRED from the reads above).
- **A wording point for #556's Q7:** "chainmail of ours cannot be got" is true of the minted item. In play, a vanilla
  piece already counts as ours for Defense, the set bonus and wear. What it lacks is our tooltip, enchant slots and
  score. The same holds for every non-netherite material.

### W4. THE FULL CHEST — READ

- READ (`LootTable.fill`, `javap`): the order is `getRandomItems`, then **`LootGenerateEvent`**, then
  `getAvailableSlots` (the container's EMPTY slots, shuffled), then `shuffleAndSplitItems`. That splits only stacks of
  more than one, up to the free slot count, and ends with `Util.shuffle` over the whole list. Then each stack goes into
  a slot. When the slots run out it logs a warning and returns, and the rest are not placed.
- So ours, added at the event, are shuffled with vanilla's stacks. **A stack of ours can be lost only when the stacks
  outnumber the free slots, and then any stack is equally likely to be the lost one** (INFERRED from the shuffle). Our
  items are never split (each is one item).
- READ (`jar xf` of the twelve tables, the sum of each pool's maximum `rolls`, no table has `bonus_rolls`; control:
  `simple_dungeon` 3 + 4 + 3 = 10): at most `bastion_bridge` 9, `bastion_hoglin_stable` 7, `bastion_other` 9,
  `bastion_treasure` 9, `buried_treasure` 18, `desert_pyramid` 9, `end_city_treasure` 7, `shipwreck_map` 6,
  `shipwreck_supply` 12, `shipwreck_treasure` 13, `simple_dungeon` 10, `stronghold_library` 11.
- A structure container is empty when it rolls (INFERRED: `unpackLootTable` runs first in every accessor, #556's Q2). So
  with at most 18 + 2 = 20 stacks against a chest's 27 slots, **nothing of ours is lost in these twelve**. A plugin's
  `fillInventory` into a part-full container is the one way it could happen (INFERRED). Vanilla's placing is not
  changed.

### THE BUILD'S OWN READS — READ

- **`setHealth(0)` raises the death inside the call** (READ, `CraftLivingEntity.setHealth`: at 0 it calls
  `LivingEntity.die(damageSources().generic())`). That is why our credit can be held for the call (`DeathCredit`) and
  read by the death handler.
- **An unknown loot table key gives null** (READ, `CraftServer.getLootTable`: `...map(...).orElse(null)`). The loader
  asks it for `minecraft:chests/<key>`.
- **`on:` IS NOT A KEY YAML LETS YOU WRITE.** Measured on this branch's first test run: Bukkit's `YamlConfiguration`
  (SnakeYAML, YAML 1.1) read the rule key `on` as the boolean `true`. All fifteen rules were refused with "unknown key
  'true'", and the unknown-key refusal is what caught it. The key is `applies_to:`. `WorldDropLoaderTest
  .aRuleWrittenWithOnIsRefusedBecauseYamlReadsItAsTrue` keeps the reading.
