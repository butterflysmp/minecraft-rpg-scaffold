# GATE — THE FOURTH UPDATE: DURABILITY BY RARITY, ONE WEAR A HIT, TOOLS THAT NEVER BREAK, REPAIR IN THE ANVIL, THE NEW ENCHANTING TABLE, FIRE COOKS, SUMMONS IN THE WORLD, THE WHISPER, THE EYE, THE SPAWN SEAM (2026-12-19)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of update 4 (the seat's brief "G4" and its amendment 1, 2026-12-19). **Every prediction below was written before any
boot.** No boot without the seat's approval from origin and Ben's own "ready".

**Ben's words on it (word for word, to the seat, 2026-12-19):** asked whether update 4's content is complete, *"Update 4 is
complete, design the gate"*.

**THE STACK** (each on the one below it): the notes PR #592 (`docs/third-update-notes`) on `master` `da6b07c6`; then #585
to #609, 25 PRs, whose top is #609 `u4/x-enchant-hover` (`12bbab14`); and this branch, **`gate/fourth-update`**, on it.

**WHAT THIS BRANCH ADDS.** **TWO NEW SELFTEST DRIVERS (amendment 1, A2), and nothing else in main code but the scenario and
its index line:**

- **D1, `break_block: "<dx> <dy> <dz>"`** (`SelfTestBreakBlock`, its case in `SelfTestDrivers.breakBlock`, its refusal in
  `SelfTestStaging`, its enum constant in `Scenario.Verb`). It breaks ONE block, at whole-block offsets within 5 of his
  block, through the Bukkit API's own `Player#breakBlock(Block)`, and logs one line: `DRIVE break_block Player#breakBlock
  block=<x>,<y>,<z> was=<MATERIAL> item=<id> damage=<before>-><after> broke=<true|false> now=<MATERIAL> tick=<t>`.
  **WHAT IT REACHES (READ, javap of the 26.3 server jar):** `CraftPlayer.breakBlock` calls
  `ServerPlayerGameMode.destroyBlock`, which raises `BlockBreakEvent` (so our listeners run as for a real break, a
  cancelled event included), then the held item's `ItemStack.mineBlock` (vanilla's block wear, and its
  `PlayerItemDamageEvent`), then the block's drops. **WHAT IT SKIPS:** the dig time, the reach check, the client's dig
  packets, `BlockDamageEvent`, and the arm swing. A row that depends on any of those is not witnessed by it.
- **D2, `shift_click_material: "<vanilla material key>"`** (`SelfTestShiftMaterial`, its case in
  `SelfTestDrivers.shiftClickMaterial`, its refusal, its enum constant, and one line in `ScenarioLint.changesHeld`). It
  finds the first stack in the BOTTOM inventory of an open menu of ours whose material is the key and which carries NO key
  of our namespace (`rpg`), logs `DRIVE shift-click-material InventoryClickEvent SHIFT_LEFT MOVE_TO_OTHER_INVENTORY bottom
  slot=<raw> <material> x<amount>`, and raises the same `InventoryClickEvent` (`SHIFT_LEFT`, `MOVE_TO_OTHER_INVENTORY`)
  the existing `shift_click` step raises. **WHAT IT REACHES (READ):** `MenuRouting`'s own `shiftMove`, which performs
  the move (tops up an input slot first, else the first empty input slot whose `acceptsInput` takes it; the source slot
  cleared first). **WHAT IT SKIPS:** the client's click packet. It moves nothing itself (`SelfTestShiftMaterialTest`
  asserts its body calls no `setItem`, `setCurrentItem`, `addItem` or `setAmount`).
- Both are refused off the dev server, as every driver is (`SelfTestGuard`). Their tests: `SelfTestBreakBlockTest` and
  `SelfTestShiftMaterialTest` (grammar, refusal words, the line whole, and a source test that pins the one call each
  makes). **D1 is used by WG2, TL1, TL2 and TL3; D2 by AR1 to AR4, and by no other row**
  (`GateFourthUpdateCommandTest.theTwoDrivers_usedByTheRowsTheAmendmentNames_andNoOther`).

Also: this document; its scenario `paper/src/main/resources/selftest/GATE-fourth-update.yml` and its index line;
`GateFourthUpdateCommandTest`, `GateFourthUpdateNumbersTest`; the four shared tests' gate counts (99 to 100). **No
read-only probe is added** (the brief allowed two): FK reads the drops by the existing `probe_entities "item <r>"`
(`ENTITIES ITEM … types=[…]`), and EN reads the cells' names and colours by `dump: menu`.

**GAME MODE: SURVIVAL THROUGHOUT.** No row is read in creative. The run refuses any other mode (`SelfTestGuard`, READ).
Every AUTO reading is a reading of the SERVER, never of the client.

**BEN'S TIME (an ESTIMATE from the scenario's own waits, `GateFourthUpdateNumbersTest.bensTime_theWaitsClock`, EXECUTED):**
`/rpg selftest fourth-update`: **The waits sum to 1759 ticks** (87.95 s), by family:

| family | ticks |
|---|---|
| setup | 40 |
| DU | 32 |
| WG | 315 |
| TL | 67 |
| AR | 322 |
| EN | 180 |
| FK | 98 |
| SW | 93 |
| RF | 153 |
| WV | 185 |
| VE | 226 |
| SP | 18 |
| HS | 30 |

A non-wait step costs no tick, so the run itself is about 1.5 minutes; with his login, the typing and the row starts,
**about 3 minutes of Ben's time** (the margin is an ESTIMATE; the waits are executed). No ask, so no answer to wait for.

**THE ASK: NONE.** The brief's one ask (ASK1, after HS1) is not asked: HS1 is UNREAD (below, first entry). No row asks
anything of his hands; he watches.

## THE ONE BOOT: ONE COMMAND

1. PART A, nobody online: R0.
2. **`/rpg selftest fourth-update`**, typed by Ben ALONE. Every row is AUTO, driven, staged by itself, on the pad.
3. Then `/stop`, and nothing else.

No frozen scenario is run by this boot, and none is edited.

## UNREAD HERE, AND WHAT HOLDS EACH (the seat's G8)

- **HS1 AND ASK1 (#598, the hurt sound on Ben). A SEAT CALL, the first thing in this list.** The brief asked for ONE hit on
  him "through our own damage door, by the shipped dev route that sends the SMALLEST amount". READ: **no shipped dev route
  reaches him through that door.** `/rpg damage` writes `stats.damage` directly and never reaches `applyNow`, where the
  flash and the sound are decided; `/rpg mobdamage`'s ray keeps only `LiveTargets::isLiveMob`, which excludes players;
  #598's own table row ("/rpg dev damage command: yes when gate open") applies to mobs only. The routes that DO reach him
  are mob abilities (the Knell's beam, 65 at gear score 100, and others), which the seat did not rule in, and which would
  wound him far past the sum the hit needs. So no row hits him, the planned sum is 0.000, and **the ask is not asked: it
  would follow a hit that does not happen.** Held by `PlayerHurtSoundTest` and #598's wiring tests. **OPEN FOR THE SEAT:**
  rule a route (a mob ability at a pinned, executed price), or leave the sound to `docs/PLAYTEST.md`.
- **EVERY LIVE-WAVE ROW (#586, #587, #589, #588's fight rows, #591), the seat's G3, accepted in amendment 1.** READ: the
  three dev routes that arm waves (`/rpg fight enter` through a Rift with the dragon, the first slow close, and the dev
  start) each spawn LIVE bodies; `FightWaves.mark` never freezes a body; the fight world's difficulty is not ours to set. A
  fodder Enderman at gear score 100 hits for 35.0 (#589's executed figure), so no wave can be staged under G2. Held by
  `FightWavesTest`, `WavePlanTest`, the channel tests of #589 and the waves loader tests.
- **FT1 TO FT3, THE FIGHT WITH WAVES OFF AND ITS REWARD (#587, #591).** READ: `GATE-fight-dragon` has no SAFETY sum to
  re-execute; the dragon circles before `phase hover`, its knockback and his fall into the End's void have no bounded
  maximum that can be executed, and the breath is unread. By the brief's own clause ("if the fight cannot be staged with a
  planned sum of 0.000 and no failure price above 20.000, FT is UNREAD"), FT is UNREAD. What a run WOULD read, READ for the
  seat: `enter` arms `FIGHT waves off t=<tick>`; `/rpg fight probe` ends ` waves=off`; `content/loot/cascade.yml`'s
  `dragon_fight` is legendary 0.02 `[dragons_plume]`, epic 1.0 `[knell_beam, whisper_of_the_void, voidren_eye,
  skreel_spear]`; a held reward is handed over at the return with `why=end teleport=ok`. Held by `FightRewardsTest` and
  #591's hand-over tests. Also unread: **the two-entrant and onlooker reward rows; the reward at a quit and at the next
  login** (a second player; a relog).
- **#588, THE WHISPER:** who is dragged beyond a hostile zombie (a player, a boss: `immovable: true`), and the pull's look.
  Held by `VoidPullsTest` and #588's drag tests.
- **#590, THE VOIDREN EYE:** its look, its sound, its removal on peaceful, and the immovable bosses. A client's drawing;
  a difficulty change; a boss on the pad. Held by #590's summon tests.
- **#594, THE SKREEL SPEAR'S POUNCE (SK1), amendment 1, A3.** READ: `sneak` raises no `PlayerToggleSneakEvent`, the only
  event the pounce listens to. Its feel, its two-player and its mounted refusals also unread. Held by `PounceChargesTest`,
  `PounceArcTest`, `PounceCycleTest`. A line in `docs/PLAYTEST.md`.
- **#596:** a scorched cow (a fire block), a cow in water. Lava and water are placed nowhere here. Held by `FireKillTest`.
- **#597:** the lethal drop and the safe-landing mark. RF1 reads one drop that prices above zero and wounds nothing. Held
  by `RiddenFallPriceTest`.
- **#598:** the creative and Fire Resistance rows (a creative row; a status), and HS1 (above).
- **#599:** the shears, an axe, a dispenser, and the Unbreaking rate. Held by `ToolWearTest` and #599's wiring tests.
  **The "a vanilla tool still breaks" control is hollow in KIND:** a vanilla tool that reaches him is claimed and minted as
  ours by convert-on-arrival (#571, #572), so no row can hold a vanilla tool.
- **#601:** lava, rain, cactus, and the wild-zombie control (lava, water, a cactus; a wild mob). Held by
  `SummonWorldDamageTest`.
- **ALL OF #602, lava's sound.** No lava is placed by this scenario. A line in `docs/PLAYTEST.md`.
- **#603:** the relog re-mint, smithing, the grindstone, and the two bad-file boots (a relog; a second boot). Held by
  `DurabilityLoaderTest`, `DurabilityRescaleTest` and the mint tests.
- **#604 / #607, WG5:** a spear's jab through two bodies. READ, amendment 1, A3: no driver reaches `stabAttack`.
- **#605:** every other gesture into the anvil (a drag, a number key, a double click), and the death and disconnect rows.
  Held by `AnvilRepairTest` and `MenuRoutingTest`.
- **#606 / #608 / #609, EN5's empty row and a column's marker, and EN6.** An empty row's cell has a blank name, so no click
  by label can name it, and the dev command cannot stage an empty candidate slot in a column of three; EN6 needs a middle
  click or the drop key, which no driver sends (amendment 1, A3). **#608's relog** (a relog). Held by
  `EnchantClickTest`, `EnchantHoverLinesTest`, `EnchantCodecTest`.
- **EVERYTHING A CLIENT DRAWS:** the dyes, the names' colours as he sees them, a 148-character hover line's width on his
  screen (#609), the Buckler's look (#593), the Blaze Lantern's drop (#595, a 1 in 40 roll), the silent wolf jump (#600).
  `dump: menu` logs the names and the lore as the SERVER built them, with their colours as components; it witnesses
  nothing a client draws.
- **The LIGHT PRs get no rows** (`gate-tiers.md`): #585, #593, #595, #600, #609's look; #592 is docs. Their looks are
  `docs/PLAYTEST.md` lines.

## FROZEN ROWS THIS STACK MAKES STALE (listed, NOT edited)

- **`GATE-summoner` SM8A** predicted world damage on a summon refused and its health 100. #601 lands world damage on a
  summon at a player's share, and the wolf's maximum has been 160 since 2026-12-08.
- **Every row that quotes an old durability maximum** (#603): `GATE-second-update` SW1 (384), `GATE-tools` TL3 to TL5,
  the wear lines of `GATE-paper-26.3`, and `GATE-sword-smithing`'s maxima. An iron tool or sword of ours is common, 596.
- **#599's own body's `set 248` and `249/250`** (amendment 1, A4): restated here as `set 594` and `2/596` (TL1).
- **Every row that quotes the old enchant cell words, a gray enchant name, or four candidates in a column** (#606, #609):
  the frozen enchanting rows of `GATE-enchant-columns` and `GATE-third-update` TE1 to TE3's cell reads.

## THE CLOCK (READ)

- Every wait is a real wait on his own scheduler; a row's ticks are the file's own waits
  (`GateSolarDivergenceNumbersTest.clock`). **A non-wait step costs no server tick** (READ, `SelfTestRun.advance`).
- **No clause here binds a tick count.** The ticks a line carries are REPORTED. Order is the log's.

## WHAT BEN TYPES

**PART A needs nothing from Ben, and he is not online for it.** Then, after "R0 PASSED": **he logs in and types
`/rpg selftest fourth-update`.** A line tells him to keep his hands off. The rows put swords, a pickaxe, armour, a
shield, ingots and staves in his hand, open the anvil and the enchanting table for him, summon a wolf and an Eye, ride
the wolf off a small stone step, and shoot a bow. A last line says the gate is done. Then `/stop`.

What the run changes and puts back (READ, `SelfTestSnapshot`): his inventory, worn slots and off hand; his accessories;
his class (each row that needs one sets it); his level and Lifetime XP (the setup stages 13; RF1 stages 1 and then 13
again); his vanilla XP bar (rows stage 30 levels); his gear-score stamps; his mana; the trace switch; night, clear weather,
difficulty normal and two gamerules; every block a row saved. His summons are removed at the run's end
(`SelfTestRun.end`).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

C1. The seat's approval of this gate from origin; Ben's own "ready".
C2. **The heads:** `git ls-remote --heads origin` for `u4/x-enchant-hover` and `gate/fourth-update`, each EQUAL to what the
    seat diffed; CI green on each head by its head commit. `git status --porcelain` prints nothing; `git rev-parse HEAD`
    equals `gate/fourth-update`'s.
C3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
C4. **No JVM:** the `java.exe` count is 0 (a killed dev server leaves two `java.exe` holding the jar); `tail` 0.
C5. **The baseline log** copied before the boot rotates it, sizes equal, its `[Rpg] Build:` line quoted.
C6. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-fourth-update`, with file and copy counts; his profile file's SHA-256 and
    `lifetimeXp`, read again after.
C7. **The world's saved difficulty, time and weather, before and after.** The world's own saved difficulty wins over
    `server.properties` (it read PEACEFUL once and voided two runs). The setup sets difficulty normal, night and clear, and
    the snapshot puts each back.
C8. **THE CONTENT IS MADE THE JAR'S: the boot command is `./scripts/dev-server.sh --refresh-content`.** READ, the script:
    it deletes `run/plugins/Rpg/content` only, so the plugin copies every content file fresh from the jar on this boot;
    players, config and the world are kept. **WHAT A BOOT WITHOUT IT WOULD PRINT, from a data folder that still holds an
    old file** (the dev server keeps old content files; content follows the jar only off it):
    - `durability.yml` absent: one SEVERE line beginning `Refusing content/durability.yml: `, then `Loaded durability from
      the jar's own copy: …` (`DurabilityLoader`, READ).
    - `repair.yml` absent: one SEVERE `Refusing content/repair.yml: `, then `Loaded repair from the jar's own copy: …`
      (`RepairLoader`, READ).
    - an old `enchant_candidates.yml` with a tier above three: one warning naming the tier and the file, the rest loaded
      (`EnchantCandidatesLoader`, READ).
    - the two old slingshot files with `max_damage:`: one warning each, `weapon '<id>' declares max_damage:, which is
      ignored: every durable item's maximum is its rarity's, in content/durability.yml. Delete the line.` (`WeaponLoader`,
      READ).
    **Any of those on THIS boot is a stale folder, not a defect: STOP, re-run with `--refresh-content`.**
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed
    jar's mtime NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read**; his first `joined the game` time beside it.
C12. **His level is the scenario's, never asked of him:** `/anvil` needs 7 and `/enchanting` 10; the setup stages 13
    (`rpg playerxp set @s 13 levels`, then 40 ticks) and the snapshot puts his own back.
C13. Ben types the one command.
C14. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile and the world read again against the backup; every field that moved is
    named. **EXPECTED TO MOVE, named, not findings:** `lastSeenEpochMillis`, `mana`, `health`, `souls`.

## PART A — THE DEV BOOT, NOBODY ONLINE. IF ANY R0 FAILS, STOP

- **R0c:** `[Rpg] Build: <sha>`, `gate/fourth-update`'s head, shortened, and the tree it was built from named. Not
  `-dirty`, not `unknown`. **Not predictable before the commit that carries this line; read against C2.**
- **R0d, THE JAR'S BYTES** (`unzip -p` of the DEPLOYED jar, piped to `sha256sum`, beside the checked-out or built file),
  **PREDICTED EQUAL** in each pair: `selftest/GATE-fourth-update.yml`; and, beside `paper/target/classes` or
  `core/target/classes`, the classes this stack adds that the scan reads, one from each feature the seat named:
  `io/github/butterflysmp/rpg/paper/selftest/SelfTestBreakBlock.class` (D1),
  `io/github/butterflysmp/rpg/paper/selftest/SelfTestShiftMaterial.class` (D2),
  `io/github/butterflysmp/rpg/paper/fight/FightWaves.class` (the fight's waves),
  `io/github/butterflysmp/rpg/core/fight/FightRewards.class` (the reward),
  `io/github/butterflysmp/rpg/paper/summon/SummonWatcherGoal.class` (the Voidren Eye's summon),
  `io/github/butterflysmp/rpg/paper/weapon/PounceService.class` (the pounce),
  `io/github/butterflysmp/rpg/core/weapon/HitWear.class`,
  `io/github/butterflysmp/rpg/core/enchant/EnchantHoverLines.class`,
  `io/github/butterflysmp/rpg/core/anvil/AnvilRepair.class` (the anvil repair),
  `io/github/butterflysmp/rpg/paper/content/DurabilityLoader.class` (the durability loader).
- **R0e, THE CONTENT LINES, ON A DEV BOOT.** Each line below, `[Rpg] ` and the timestamp stripped, **EQUAL** to what the
  boot prints, each once. The first is the PACK line (R0g, `r0_thePackLine`); the next ten were printed by the dev-on walk
  (`GateSecondUpdateNumbersTest.devOnLoadedLines`), run by `GateFourthUpdateNumbersTest.r0_theDevLoadedLines_atThisHead`;
  the durability, repair and world-drop lines by the shipped loaders on the shipped files,
  `r0_theDurabilityRepairAndWorldDropLines` (each the plugin's own call, READ, `RpgPlugin.onEnable`). Copied from the
  executed output, not retyped:
  `PACK file=pack/rpg-pack.zip sha1=382ea14fc7708d369098c1f8b902b1c74f0febef bytes=31826`
  `Loaded 4 summon(s)`
  `Loaded 8 ammo type(s) covering 23 item(s)`
  `Loaded enchant candidates: 3 at 40.00% (truly 40.000%), 2 at 70.00% (truly 42.000%), 1 at 100.00% (truly 18.000%)`
  `Loaded loot 'cascade': default exotic 1.00% (truly 1.000%), legendary 3.00% (truly 2.970%), epic 8.00% (truly 7.682%), rare 12.00% (truly 10.602%), uncommon 20.00% (truly 15.549%), common 40.00% (truly 24.879%), nothing truly 37.318%; 2 sources [dragon_fight, dev_example_not_a_drop]`
  `Loaded fight 'dragon': border 48.0, mage ring 12.0, v_fast 3.80, v_slow 0.60, e_kill 1.00, 10 crystals every 240 ticks, a strike every 40 ticks from 20.0; ring dust (170,0,255) size 1.60 every 1.00 blocks at [0.2, 1.7, 3.2, 4.7, 6.2, 7.7], row shift 0.25, turn 1.00/s alternating, every 4 ticks; mage 'dark_mage' refused item.shield.block, landing lightning on; crystals at 40.0, 12.0 up, lit block.beacon.power_select; participants within 128.0; arena at (0, 0) floor y 64, disc 56 x 3, 10 pillars 3 wide on 40.0 to +12, time 18000, entry (0.0, 0.0), environment end, all down 5 s; dragon 'ender_dragon' Mages below [0.8, 0.6, 0.4, 0.2], win return 200 ticks, bar purple, bite 80.0, wing 40.0, breath 30.0/s, one contact hit per 20 ticks; revive within 1.50 blocks for 3 s at 0.50 of max, no limit, label '{player} is down: sneak on them for {seconds} seconds to revive'; waves from first_slow_close at GS 100: 5 groups [scouts 2/5, bells 2/4, wall 4/4, riders 2/5, host 5/7] (counting/all), the next at 0.25 left, at most 24 alive, 40 ticks apart, within 40.0 blocks; fodder enderman, 1 every 100 ticks, at most 12 alive; reward from 'dragon_fight'`
  `Loaded world damage: void takes 0.10 of a player's maximum health per void tick, defence bypassed; mobs unchanged`
  `Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in hand`
  `Loaded spear charge: one full-bar jab at 6.00 blocks a second of closing speed, never more than 3.00 jabs; one jab on a part of a multi-part body`
  `Loaded smithing: 10 upgrades [diamond_sword + netherite_upgrade_smithing_template + netherite_ingot -> netherite_sword, diamond_spear + netherite_upgrade_smithing_template + netherite_ingot -> netherite_spear, diamond_pickaxe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_pickaxe, diamond_axe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_axe, diamond_shovel + netherite_upgrade_smithing_template + netherite_ingot -> netherite_shovel, diamond_hoe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_hoe, diamond_helmet + netherite_upgrade_smithing_template + netherite_ingot -> netherite_helmet, diamond_chestplate + netherite_upgrade_smithing_template + netherite_ingot -> netherite_chestplate, diamond_leggings + netherite_upgrade_smithing_template + netherite_ingot -> netherite_leggings, diamond_boots + netherite_upgrade_smithing_template + netherite_ingot -> netherite_boots]`
  `Loaded 35 abilities, 73 visuals, 5 statuses, 7 elements, 50 enchants, 28 pools, 8 fragments, 7 aspects, 45 weapons, 2 shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`
  `Loaded durability: common 596 uncommon 988 rare 1365 epic 2051 legendary 3862 exotic 5680`
  `Loaded repair: 9 families, 5 items, 23 materials`
  `Loaded world drops 'drops': 16 rules for 16 sources [barter, chest:bastion_bridge, chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure, chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply, chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:blaze, mob_death:piglin_brute, mob_death:skeleton]`
  What the seat named, in them: the fight's line carries its **waves clause** (`waves from first_slow_close at GS 100: 5
  groups …`) and its **reward clause** (`reward from 'dragon_fight'`); the **enchant candidates are three tiers, 40 / 42 /
  18** as the line prints them (`truly 40.000%`, `truly 42.000%`, `truly 18.000%`); the **world drops are 16 rules for
  16 sources**, the Blaze Lantern's among them as `mob_death:blaze` (READ, `content/loot/world/drops.yml`, its 16th rule,
  `item: blaze_lantern`); **2 shields** (the Buckler, #593); **45 weapons, 4 summons, 10 accessories, 50 enchants**.
  **0 `Skipping malformed` lines.**
- **R0g, THE PACK:** `[Rpg] ` then the PACK line above (`r0_thePackLine`, executed through `PackBytes.fromJar`). `[Rpg] PACK
  server=none required=false hash=absent`; 0 `[Rpg]` WARNING lines beginning `PACK`.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 897 scenarios across 100 gates [melee-cell, …,
  third-update, fourth-update]`: 860 across 99 before it, plus this gate's 37 rows (its setup is not a scenario;
  `SelfTestScenariosTest`, executed: 997 keys less 100 setups).
- **R0i, NAMED ABSENCES, before his join:** **0** lines matching `WARN]|Refusing|Skipping|SEVERE`; **0** `[Rpg]` WARN;
  **0** stack traces naming our package; **0** `DRIVE`, `ENCHANTS`, `SUMMON`, `VOIDPULL`, `HURTSOUND` lines. **A prediction
  no test executes.**
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT**: every command of the table below, in its order,
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (121 console lines between the
  brackets, 123 in all). **PREDICTED:** 2 `[Server]` lines; **exactly 1 parse reply** after `Done`, the control's
  (`Expected double`); **0** of our rows a parse error (their replies REPORTED: each of ours that needs a player answers
  `Players only.` or its like, READ for `rpg spawn`, `RpgCommand.spawnFromCommand`). **A parse error on any form is an R0
  failure: STOP.**
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (120), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-fourth-update.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 120 (76 vanilla, 44 ours: `rpg …`, `anvil`,
`enchanting`; `GateFourthUpdateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the count).
"NEW TO ANY BOOT": no other scenario file sends the string (`comm -23` against the 99 others, 1374 strings, EXECUTED
2026-12-19): 67.

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `anvil` | `anvil` (ours; from the console: never a parse error) |
| 2 | `enchanting` | `enchanting` (ours; from the console: never a parse error) |
| 3 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 4 | `execute align xz positioned ~1.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~1.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 5 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` |
| 6 | `execute align xz positioned ~2.5 ~4 ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~4 ~0.5 run tp @s ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 7 | `execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=c2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=c2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 8 | `execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=w1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=w1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 9 | `execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=w3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=w3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 10 | `execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=c1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=c1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 11 | `execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=h2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=h2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 12 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=e1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=e1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 13 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=e2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=e2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 14 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=w4,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=w4,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 15 | `execute align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=v1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=v1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 16 | `execute align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=v3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=v3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 17 | `execute align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=v4,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=v4,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 18 | `execute align xz positioned ~8.5 ~ ~2.5 run tp @e[tag=v2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~8.5 ~ ~2.5 run tp @e[tag=v2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 19 | `execute as @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] at @s run tp @s ~ ~5 ~` | `execute if entity @s run execute as @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] at @s run tp @s ~ ~5 ~` — **NEW TO ANY BOOT** |
| 20 | `execute positioned ~-1 ~-1 ~-3 run kill @e[type=minecraft:experience_orb,dx=10,dy=4,dz=6]` | `execute if entity @s run execute positioned ~-1 ~-1 ~-3 run kill @e[type=minecraft:experience_orb,dx=10,dy=4,dz=6]` — **NEW TO ANY BOOT** |
| 21 | `execute positioned ~-1 ~-1 ~-3 run kill @e[type=minecraft:item,dx=10,dy=4,dz=6]` | `execute if entity @s run execute positioned ~-1 ~-1 ~-3 run kill @e[type=minecraft:item,dx=10,dy=4,dz=6]` — **NEW TO ANY BOOT** |
| 22 | `execute positioned ~-2 ~-1 ~-3 run kill @e[type=minecraft:arrow,dx=12,dy=5,dz=6]` | `execute if entity @s run execute positioned ~-2 ~-1 ~-3 run kill @e[type=minecraft:arrow,dx=12,dy=5,dz=6]` — **NEW TO ANY BOOT** |
| 23 | `fill ~2 ~ ~-1 ~5 ~3 ~1 minecraft:stone` | `execute if entity @s run fill ~2 ~ ~-1 ~5 ~3 ~1 minecraft:stone` — **NEW TO ANY BOOT** |
| 24 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 25 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 26 | `give @s minecraft:gold_ingot 1` | `execute if entity @s run give @s minecraft:gold_ingot 1` — **NEW TO ANY BOOT** |
| 27 | `give @s minecraft:iron_ingot 1` | `execute if entity @s run give @s minecraft:iron_ingot 1` |
| 28 | `give @s minecraft:iron_ingot 5` | `execute if entity @s run give @s minecraft:iron_ingot 5` — **NEW TO ANY BOOT** |
| 29 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 30 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 31 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 32 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 33 | `item replace entity @s weapon.mainhand with minecraft:diamond_sword[damage=780]` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:diamond_sword[damage=780]` — **NEW TO ANY BOOT** |
| 34 | `item replace entity @s weapon.mainhand with minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword","rpg:enchant_data":"v1;sharpness=1,unbreaking=2,power=0,attunement=3:3;thorns=2:0"}}]` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword","rpg:enchant_data":"v1;sharpness=1,unbreaking=2,power=0,attunement=3:3;thorns=2:0"}}]` — **NEW TO ANY BOOT** |
| 35 | `item replace entity @s weapon.mainhand with minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword"}},max_damage=250,damage=125]` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword"}},max_damage=250,damage=125]` — **NEW TO ANY BOOT** |
| 36 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 37 | `kill @e[tag=c1,distance=..48]` | `execute if entity @s run kill @e[tag=c1,distance=..48]` |
| 38 | `kill @e[tag=c2,distance=..48]` | `execute if entity @s run kill @e[tag=c2,distance=..48]` — **NEW TO ANY BOOT** |
| 39 | `kill @e[tag=e1,distance=..48]` | `execute if entity @s run kill @e[tag=e1,distance=..48]` — **NEW TO ANY BOOT** |
| 40 | `kill @e[tag=e2,distance=..48]` | `execute if entity @s run kill @e[tag=e2,distance=..48]` — **NEW TO ANY BOOT** |
| 41 | `kill @e[tag=h2,distance=..48]` | `execute if entity @s run kill @e[tag=h2,distance=..48]` — **NEW TO ANY BOOT** |
| 42 | `kill @e[tag=s1,distance=..16]` | `execute if entity @s run kill @e[tag=s1,distance=..16]` — **NEW TO ANY BOOT** |
| 43 | `kill @e[tag=s3,distance=..16]` | `execute if entity @s run kill @e[tag=s3,distance=..16]` — **NEW TO ANY BOOT** |
| 44 | `kill @e[tag=s4,distance=..16]` | `execute if entity @s run kill @e[tag=s4,distance=..16]` — **NEW TO ANY BOOT** |
| 45 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 46 | `kill @e[tag=v1,distance=..48]` | `execute if entity @s run kill @e[tag=v1,distance=..48]` — **NEW TO ANY BOOT** |
| 47 | `kill @e[tag=v2,distance=..48]` | `execute if entity @s run kill @e[tag=v2,distance=..48]` — **NEW TO ANY BOOT** |
| 48 | `kill @e[tag=v3,distance=..48]` | `execute if entity @s run kill @e[tag=v3,distance=..48]` — **NEW TO ANY BOOT** |
| 49 | `kill @e[tag=v4,distance=..48]` | `execute if entity @s run kill @e[tag=v4,distance=..48]` — **NEW TO ANY BOOT** |
| 50 | `kill @e[tag=w1,distance=..48]` | `execute if entity @s run kill @e[tag=w1,distance=..48]` |
| 51 | `kill @e[tag=w3,distance=..48]` | `execute if entity @s run kill @e[tag=w3,distance=..48]` — **NEW TO ANY BOOT** |
| 52 | `kill @e[tag=w4,distance=..48]` | `execute if entity @s run kill @e[tag=w4,distance=..48]` — **NEW TO ANY BOOT** |
| 53 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 54 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 55 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 56 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 57 | `rotate @s -90 0` | `execute if entity @s run rotate @s -90 0` |
| 58 | `rotate @s 90 0` | `execute if entity @s run rotate @s 90 0` — **NEW TO ANY BOOT** |
| 59 | `rpg durability set 0` | `rpg durability set 0` (ours; from the console: never a parse error) |
| 60 | `rpg durability set 298` | `rpg durability set 298` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 61 | `rpg durability set 400` | `rpg durability set 400` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 62 | `rpg durability set 494` | `rpg durability set 494` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 63 | `rpg durability set 594` | `rpg durability set 594` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 64 | `rpg durability set 595` | `rpg durability set 595` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 65 | `rpg enchant active 0 0` | `rpg enchant active 0 0` (ours; from the console: never a parse error) |
| 66 | `rpg enchant candidate 0 lunge` | `rpg enchant candidate 0 lunge` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 67 | `rpg enchant candidate 0 power` | `rpg enchant candidate 0 power` (ours; from the console: never a parse error) |
| 68 | `rpg enchant candidate 0 sharpness` | `rpg enchant candidate 0 sharpness` (ours; from the console: never a parse error) |
| 69 | `rpg enchant candidate 0 unbreaking` | `rpg enchant candidate 0 unbreaking` (ours; from the console: never a parse error) |
| 70 | `rpg enchant clear` | `rpg enchant clear` (ours; from the console: never a parse error) |
| 71 | `rpg enchant level 0 0 2` | `rpg enchant level 0 0 2` (ours; from the console: never a parse error) |
| 72 | `rpg enchant level 0 2 1` | `rpg enchant level 0 2 1` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 73 | `rpg enchant show` | `rpg enchant show` (ours; from the console: never a parse error) |
| 74 | `rpg gearscore set 100` | `rpg gearscore set 100` (ours; from the console: never a parse error) |
| 75 | `rpg gearscore set 120` | `rpg gearscore set 120` (ours; from the console: never a parse error) |
| 76 | `rpg give boltor` | `rpg give boltor` (ours; from the console: never a parse error) |
| 77 | `rpg give bone_club` | `rpg give bone_club` (ours; from the console: never a parse error) |
| 78 | `rpg give bone_whistle` | `rpg give bone_whistle` (ours; from the console: never a parse error) |
| 79 | `rpg give breacher` | `rpg give breacher` (ours; from the console: never a parse error) |
| 80 | `rpg give diamond_chestplate` | `rpg give diamond_chestplate` (ours; from the console: never a parse error) |
| 81 | `rpg give diamond_sword` | `rpg give diamond_sword` (ours; from the console: never a parse error) |
| 82 | `rpg give flint_staff` | `rpg give flint_staff` (ours; from the console: never a parse error) |
| 83 | `rpg give iron_pickaxe` | `rpg give iron_pickaxe` (ours; from the console: never a parse error) |
| 84 | `rpg give iron_sword` | `rpg give iron_sword` (ours; from the console: never a parse error) |
| 85 | `rpg give mana_necklace` | `rpg give mana_necklace` (ours; from the console: never a parse error) |
| 86 | `rpg give shield` | `rpg give shield` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 87 | `rpg give soul_knife` | `rpg give soul_knife` (ours; from the console: never a parse error) |
| 88 | `rpg give voidren_eye` | `rpg give voidren_eye` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 89 | `rpg give whisper_of_the_void` | `rpg give whisper_of_the_void` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 90 | `rpg mana refill` | `rpg mana refill` (ours; from the console: never a parse error) |
| 91 | `rpg maxsummons reset` | `rpg maxsummons reset` (ours; from the console: never a parse error) |
| 92 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels` (ours; from the console: never a parse error) |
| 93 | `rpg playerxp set @s 13 levels` | `rpg playerxp set @s 13 levels` (ours; from the console: never a parse error) |
| 94 | `rpg refresh` | `rpg refresh` (ours; from the console: never a parse error) |
| 95 | `rpg repair` | `rpg repair` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 96 | `rpg rounds 10` | `rpg rounds 10` (ours; from the console: never a parse error) |
| 97 | `rpg rounds 2` | `rpg rounds 2` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 98 | `rpg rounds 8` | `rpg rounds 8` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 99 | `rpg spawn cow 100` | `rpg spawn cow 100` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 100 | `rpg spawn nosuchmob` | `rpg spawn nosuchmob` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 101 | `setblock ~2 ~ ~0 minecraft:stone` | `execute if entity @s run setblock ~2 ~ ~0 minecraft:stone` — **NEW TO ANY BOOT** |
| 102 | `summon cow ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Age:0,Tags:["c2","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` | `execute if entity @s run summon cow ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Age:0,Tags:["c2","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` — **NEW TO ANY BOOT** |
| 103 | `summon cow ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Age:0,Tags:["c1","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` | `execute if entity @s run summon cow ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Age:0,Tags:["c1","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` — **NEW TO ANY BOOT** |
| 104 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 105 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 106 | `summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["h2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["h2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 107 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 108 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 109 | `summon zombie ~6 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 110 | `summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 111 | `summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 112 | `summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 113 | `summon zombie ~8 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~8 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 114 | `tag @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] add s2` | `execute if entity @s run tag @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] add s2` — **NEW TO ANY BOOT** |
| 115 | `time set 18000` | `execute if entity @s run time set 18000` |
| 116 | `weather clear` | `execute if entity @s run weather clear` |
| 117 | `xp query @s levels` | `execute if entity @s run xp query @s levels` |
| 118 | `xp query @s points` | `execute if entity @s run xp query @s points` |
| 119 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
| 120 | `xp set @s 30 levels` | `execute if entity @s run xp set @s 30 levels` |
<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

The pad's preflighted box is `-2 -13 45 13` (the setup's `preflight`: the pad's whole interior). The floor is Y 200, its top
201.0 (`SelfTestPadShape.FLOOR_Y`), a BARRIER rim round it to 4 above (READ, `SelfTestPadShape`). **F** is his stand after
`execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`, facing east (+x). Rows that open no `tp` (DU, AR, EN, SP2)
stand at the run's return point, the pad's.

| what | where (from F's block) | inside the box and the pad interior |
|---|---|---|
| F, every row's stand | (0, 0, 0) | yes |
| the stone broken by D1 (WG2, TL1 to TL3), saved, placed, broken | (2, 0, 0) | yes |
| RF1's step, 4 x 4 x 3 stone, saved, placed | x 2 to 5, y 0 to 3, z -1 to 1 | yes |
| his stand on RF1's step, and the wolf beside him | (2.5, 4, 0.5) and (4.5, 4, 0.5) | yes |
| RF1's ride, east off the step | to x ≤ 2.5 + 12 ticks of the ridden wolf's run (INFERRED under 10 blocks) | yes |
| w1, w3 (WG1, WG3), NoAI zombies | (3.5, 0, 0.5) | yes |
| w4 (WG4), NoAI zombie | (6.5, 0, 0.5) | yes |
| c1 (FK1), c2 (FK2), NoAI cows | (4.5, 0, 0.5), (3.5, 0, 0.5) | yes |
| the wolf (SW1, SW2), placed; SW1's drop 5 up | (2.5, 0, 0.5); (2.5, 5, 0.5) | yes |
| v1, v2 (WV1); v3 (WV2); v4 (WV3), NoAI zombies | (8.5, 0, 0.5), (8.5, 0, 2.5); (8.5, 0, 0.5); (8.5, 0, 0.5) | yes |
| e1 (VE1), NoAI; e2 (VE2), AI kept, attack 0, speed 0 | (6.5, 0, 0.5) | yes |
| h2 (HS2), NoAI zombie | (4.5, 0, 0.5) | yes |
| SP1's three frozen spawns | at his feet, F | yes |
| every item, arrow and orb cleanup | `dx=10..12, dy=4..5, dz=6` boxes from (−1..−2, −1, −3) | yes |

**Reaches that ACT:** the Whisper's pull, radius 4 (`reach: 4`, the shipped bow), at a struck zombie 8 blocks east of him:
it reaches v2, 2 blocks from v1, and not him. The Eye's beam acts on its pick (e2), never on a player (READ, #590). His
own hits and bolts act on their tag. **No reach acts on him by radius.**

## SAFETY — PLANNED 0.000; RF1'S FAILURE PRICE 5.000 AND ITS ABORT 10.000, RISKS

All figures `GateFourthUpdateNumbersTest.sw_rf_theWolfsFallPrices_andTheRidersRisk`, EXECUTED.

- **THIS GATE PLANS ZERO DAMAGE TO HIM** (`GateFourthUpdateCommandTest.safety_nothingIsAimedAtHim_everyMobNoAiButE2_…`:
  no `damage`, no `kill @s`; every mob NoAI but e2; no lava, fire or water placed). HS1 is UNREAD (above), so the sum the
  brief ruled in is not spent.
- **e2 (VE2), the one mob with its AI:** `attack_damage` 0 and `movement_speed` 0, so it cannot reach him and a hit would
  price 0; 6 blocks from him (S-3: no score is seeded on it; it is a vanilla zombie).
- **RF1'S FAILURE PRICE, A RISK, NOT PLANNED:** if #597's rule failed, the 4-block ridden drop would land on him as before:
  `fallDamage(4)` = 1 of vanilla at his maximum **100.000** (his level is pinned at 1 for the row: `100 + LevelBonus.at(1)`,
  executed) = **5.000**. **An abort in mid-air** puts him off the wolf at the top of its box (READ, GATE-third-update's
  SAFETY: `Animal`'s dismount point); his worst drop is the step's 4 blocks plus the wolf's box, under 5.42 blocks, so
  `fallDamage` 2: **10.000**. **At the pad's worst maximum (his own level 50, 350), these would be 17.500 and 35.000:**
  this is why RF1 pins his level at 1 first. Both under 20.000 at 100.
- **SW1's wolf falls without him.** Nothing in SW reaches him.
- **He is never left mounted:** RF1's `sneak` dismounts him on the floor after a fixed 30-tick wait, with a `probe_ride`
  just before it (`rf1_theStepSavedFirst_noTeleportInTheSaddle_aProbeRideBeforeTheSneak`); the run's end ejects him from
  any summon and removes it.

## PART B — THE ROWS OF `fourth-update`. BEN ONLINE, SURVIVAL, AUTO

Each row opens `return`, a wait, `clear_inventory`, `clear_state` (every cooldown cleared), `accessory clear`
(`everyRowStagesItself_fromAClearedCooldown`). **A ROW BINDS ITS NAMED LINES and named absences of a stated kind,
between its `SELFTEST fourth-update <row> START` and `DONE`; never "nothing else".** Lines are read by named fields.
Replies are `REPLY "<plain text>" [<colours>]` (`SelfTestLines.styled`). Every witness is **AUTO** unless the row says
AUTO-PARTIAL.

### DU — DURABILITY FOLLOWS RARITY (#603)

Ben, 2026-12-19: *"We need to do a Durability Balance across all items"*; his six numbers are in
`content/durability.yml`, one per rarity, each line quoting him (*"Common - 596"*, *"Uncommon - 988"*, *"Rare - 1365"*).

### DU1 — A FRESH MINT OF EACH KIND READS ITS RARITY'S NUMBER, FULL.

Four items, each given into the selected empty
slot, then `rpg durability set 0` (a write of the damage it already has, which replies with the maximum):
soul_knife (a sword, rare), iron_pickaxe (a tool, common), diamond_chestplate (armour, uncommon), shield (common).
**PREDICTED, in order:** `REPLY` `1365/1365 uses left (damage 0)` [green]; `596/596 uses left (damage 0)` [green];
`988/988 uses left (damage 0)` [green]; `596/596 uses left (damage 0)` [green]. Each preceded by its `HELD` line naming
the id. The rarities and maxima: `du1_eachKindsMaximumIsItsRaritys`. **If #603 were deleted:** the old per-material maxima.

### DU2 — A PART-WORN VANILLA DIAMOND SWORD ARRIVES AT THE SAME SHARE.

`item replace … minecraft:diamond_sword[damage=780]`
(vanilla's 780 of 1561). **PREDICTED:** an `ARRIVAL` line naming `diamond_sword`, wear 780, via the slot change; then
`ENCHANTS slot=held item=diamond_sword … damage=494`; then `REPLY` `494/988 uses left (damage 494)` [green].
`Durability.rescale(780, 1561, 988)` = 494 (`du2_du3_theShareIsKept`). **If the rule were deleted:** damage=780.

### DU3 — HELD GEAR KEEPS ITS SHARE.

READ: a vanilla item component writes our keys (`custom_data`'s
`PublicBukkitValues` is the item's persistent data), so the row fabricates the item:
`minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword"}},max_damage=250,damage=125]`.
It carries our id, so no `ARRIVAL` line. **PREDICTED:** `ENCHANTS … item=iron_sword … damage=125`; `REPLY` `Refreshed
<n> item(s) from current content.` (n REPORTED); `ENCHANTS … damage=298`; `REPLY` `298/596 uses left (damage 298)`
[green]. `rescale(125, 250, 596)` = 298. **If the rule were deleted:** damage=125 (a clamp keeps it).

### WG — ONE WEAR A HIT (#607), THE WEAR GAPS (#604)

Ben, 2026-12-19 (the commits' words): *"A landed hit wears a weapon of ours once, not twice"*; *"The Breacher wears one a
shot"*.

### WG1 — THE ORDER ROW, FIRST IN ITS FAMILY.

An iron sword of ours, `rpg enchant clear` (no Unbreaking), `rpg durability
set 0`, five landed hits by `attack` on w1 (NoAI, 1000 health), 20 ticks apart (past its 10 i-frame ticks; a full
charge), each with his view set one tick before. **THE DRIVER, READ:** `attack` calls `Player#attack`, which is
`CraftLivingEntity.attack` → the server's `Player.attack`: `PrePlayerAttackEntityEvent`, our hit, then vanilla's own
after-hit wear point, which #607's `HitWear` cancels when ours is charged. It skips the reach check, the minimum-charge
gate and the arm swing. **PREDICTED:** `ENCHANTS … item=iron_sword … damage=0` before; `damage=5` after; w1 alive.
**If #607 were deleted: 10, not 5** (amendment 1, A5).

### WG2 — ONE STONE BROKEN BY THE SWORD, BY D1.

**PREDICTED:** `DRIVE break_block Player#breakBlock block=<x>,<y>,<z>
was=STONE item=iron_sword damage=0->2 broke=true now=AIR tick=<t>`; `ENCHANTS … damage=2`; `probe_blocks` reads AIR;
`ENTITIES ITEM count=0` (a sword's break drops nothing: stone needs a pickaxe, READ, vanilla's tool rule). **If the
block wear were removed:** `damage=0->0`.

### WG3 — THE SWORD AT ONE USE FROM ITS FLOOR (set 594; the floor is 595).

**PREDICTED:** `REPLY` `2/596 uses left
(damage 594)` [green]; after one hit `ENCHANTS … damage=595`; `HELD iron_sword IRON_SWORD x1 …` (still in his hand);
`REPLY` `Your weapon is broken -- repair it before using it.` [gray] **exactly once** in the row (its 40-tick throttle);
after the second attack `ENCHANTS … damage=595` and w3's `PROBE` health equal to the read after the first hit (the
broken attack is cancelled, INFERRED from #604's body, READ there). **If the floor were deleted:** the sword gone, no
`HELD` line.

### WG4 — THE BREACHER WEARS ONE A PRESS (#604).

Class ranger. The Breacher (common, 596), `rpg rounds 2`; press 1 aimed
at w4 (a hit); presses 2 and 3 turned west into the pad's rim (misses), with `rpg rounds 2` again before the third.
**PREDICTED:** `ENCHANTS … item=breacher … damage=0` then `damage=3`. **CONTROL, the Boltor** (uncommon, 988), the same
three presses with `rpg rounds 8`: `damage=0` then `damage=3`. **If #604's Breacher rule were deleted:** the Breacher
reads `damage=0`. Each press opens after its weapon's cooldown (Breacher 20 waited 24; Boltor 16 waited 20).

### TL — OUR TOOLS NEVER BREAK (#599)

Ben, 2026-12-18: *"Bug, tools can fully break, tested on Iron Pickaxe"*. **A4's restatement:** #599's body staged `set 248`
and read `249/250`; at this head an iron pickaxe of ours is common, 596, so `set 594` and `2/596`.

### TL1 — ONE USE FROM ITS FLOOR, ONE STONE BY D1.

**PREDICTED:** `DRIVE break_block … was=STONE item=iron_pickaxe
damage=594->595 broke=true now=AIR`; `ENCHANTS … damage=595`; `HELD iron_pickaxe …`; `REPLY` `Your tool is broken --
repair it before using it.` [gray] **once**; `ENTITIES ITEM count=1 … types=[cobblestone x1]`. **If #599 were deleted:**
the pickaxe gone, no `HELD` line.

### TL2 — THE BROKEN PICKAXE (set 595) ON THE NEXT STONE, 40 TICKS AFTER TL1's NOTICE.

**PREDICTED:** `REPLY` `1/596 uses
left (damage 595) -- BROKEN` [yellow]; `DRIVE break_block … damage=595->595 broke=false now=STONE` (`broke=false`
INFERRED: `breakBlock` returns the event's outcome, cancelled at LOWEST by #599, READ); `probe_blocks` STONE;
`ENTITIES ITEM count=0`; the broken-tool notice **once**. **If #599 were deleted:** the stone breaks.

### TL3 — `rpg repair`, THEN ONE STONE.

**PREDICTED:** `REPLY` `596/596 uses left (damage 0)`; `DRIVE break_block …
damage=0->1 broke=true now=AIR`; `ENCHANTS … damage=1`; `types=[cobblestone x1]`.

### AR — REPAIR IN THE ANVIL SCREEN (#605)

Ben, 2026-12-19: *"We need to do a Durability Balance across all items"*; asked whether repair is part of it, *"Yes, add
repair"*; the cost, *"The item's own material (Recommended)"*. The screen (READ, `AnvilMenu`): left slot 20, middle 22,
preview 24, button 31. `dump: menu` logs `SCREEN <Class> title=…`, then a `SLOT <raw> <MATERIAL> name=… lore=[…]` line for
each non-empty slot, the names and lore as the SERVER built them, styled; it witnesses nothing a client draws. **No row
reads a client.** His vanilla XP is staged `xp set @s 30 levels` / `0 points` and read by `xp query`, before and after.

### AR1 — A WORN IRON SWORD (set 400) AND FIVE INGOTS.

The sword shift-clicked into the left slot FIRST, then the ingots
by D2. **PREDICTED:** `REPLY` `196/596 uses left (damage 400)`; `DRIVE shift-click-material … bottom slot=<raw> IRON_INGOT
x5`; the first `dump: menu`: slot 24's lore holds `Uses 3 x iron ingot. Durability after: 596/596.` and the button is
arming (yellow, `Arming...`); after 70 ticks (past its 60) slot 31 `LIME_DYE` `Repair to 596/596 -- 3 x iron ingot`
[green]; `click: "Repair to"` → `REPLY` `Repaired to 596/596, using 3 x iron ingot.` [gray]; after the close
`ITEMS material=iron_ingot count=2`; `ENCHANTS … damage=0`; `xp query` `… has 30 experience levels` and `… has 0
experience points`, before and after. `ar_theRepairFigures`: a quarter of 596 rounded up is 149 an ingot; 3 used; 0 left.
**If the repair were deleted:** no Repair button, damage 400, 5 ingots.

### AR2 — A BROKEN SWORD (set 595) WITH ONE INGOT.

**PREDICTED:** slot 24 `Uses 1 x iron ingot. Durability after:
150/596.`; button `Repair to 150/596 -- 1 x iron ingot`; `REPLY` `Repaired to 150/596, using 1 x iron ingot.`; `ITEMS
material=iron_ingot count=0`; `ENCHANTS … damage=446` (595 − 149, `ar_theRepairFigures`).

### AR3 — THE REFUSALS BY THEIR WORDS.

(a) The ingots by D2 with the left slot EMPTY: `REPLY` `Repair materials go in the
middle slot.` [gray] (READ at this head, `AnvilMenu.acceptsInput`: amendment 1's free clause). (b) A gold ingot for the
worn sword: slot 31 `RED_DYE` `That does not repair this item.` [red], and slot 24's lore `It is repaired with iron
ingot.` (c) The sword unworn (set 0): `This item is not worn. There is nothing to repair.` (d) The Bone Club: `This item
has no durability to repair.` Then `ITEMS material=iron_ingot count=5` and `gold_ingot count=1` (each close hands the
middle back). The verdicts: `ar_theRepairFigures` (`WrongMaterial`, `NothingToRepair`, `NotDurable`).

### AR4 — CLOSED WITH FIVE INGOTS IN THE MIDDLE.

**PREDICTED:** `ITEMS material=iron_ingot count=5`; `ENCHANTS …
damage=400`. **If the close's hand-back were deleted:** count 0.

### AR5 — GEAR IN THE MIDDLE IS STILL THE GEAR-SCORE TRANSFER.

An iron sword at 100 on the left, a diamond sword at 120 in
the middle, armed. **PREDICTED:** slot 24's lore `Sacrifice to raise this to 120.`; slot 31 `Raise to 120 -- 160 XP`
(`AnvilCost.xpPoints(COMMON)` = 160, `ar5_theTransferButtonsPrice`); no `Repaired` line; `xp query` unchanged (30, 0).
Nothing is clicked.

### EN — THE ENCHANTING TABLE (#606, #608, #609)

Ben, 2026-12-19 (the commits' words): *"three enchants a column on rows 3 to 5, a named dye above each column; held gear
loses its fourth, no refund"* (his: *"bottom one, no refund"*); *"a right click takes the equipped enchant off, its level
kept"*; *"the hover shows this level, the next with its cost, and every level; an enchant's name takes its column's
colour"*. Bookshelf power on the pad: 0 (no bookshelf; READ, `SelfTestPadShape` builds none). A sword staged with three
candidates in column 0 (`rpg enchant candidate 0 sharpness`, `… unbreaking`, `… lunge`), so cells 19, 28, 37.
`rpg enchant show` prints `  raw: <string>` for the MAIN HAND, so every read closes the table and holds the sword first.

### EN1 — THE DYES AND THE ROWS.

**PREDICTED:** in both dumps (empty table, then with the sword): slot 10 `YELLOW_DYE`
`Unique Enchants` [yellow], lore `Enchants only this item can roll.`; slot 12 `BLUE_DYE` `Elemental Enchants` [blue],
`Enchants tied to this item's element.`; slots 14 and 16 `WHITE_DYE` `Common Enchants` [white], `Enchants any gear of this
class can roll.`; each header's last lore line `One enchant in each column can be equipped.` [dark_gray]. With the sword:
cells 19, 28, 37 hold the three candidates (yellow names); **no `SLOT 46`, `SLOT 50` or `SLOT 52`** (no fourth row).

### EN2 — A CLICK ON A DYE.

**PREDICTED:** no `REPLY` between the click and the close; `raw: v1;sharpness=0,unbreaking=0,
lunge=0:-1` before and after; `xp query` 30 / 0 before and after.

### EN3 — THE PRICE IS THE CHARGE (#609).

**PREDICTED, the locked Sharpness cell's lore in full:** `Current: locked`;
`Next (I): +5% damage -- 352 XP`; `All levels:`; `I: +5% damage`; `II: +10% damage`; `III: +15% damage`; `Locked.`
[dark_gray]; `Left click to unlock.` A left click: `REPLY` `Unlocked Sharpness I and made it active for 352 XP. (+5%
damage)`; `xp query` `… has 26 experience levels`, `… has 46 experience points`. The `Sharpness I` cell: `Next (II): +10%
damage -- 910 XP`, `Equipped.` [green], `Left click to raise its level.`, `Right click to unequip.` A left click: `REPLY`
`Sharpness is now II for 910 XP. (+10% damage)`; `… has 8 experience levels`, `… has 21 experience points`.
`en3_thePricesAndHisWallet` (`EnchantCost.xpPoints(1, 0)` = 352, `(2, 0)` = 910; 1395 → 1043 → 133, and vanilla's
POINTS query, `floor(progress x needed)` in float, READ, javap `ExperienceCommand$Type`). **If the charge were not the
Next line's price:** the wallet reads otherwise.

### EN4 — A RIGHT CLICK TAKES IT OFF, A LEFT PUTS IT BACK (#608).

Sharpness staged at II, active (`rpg enchant level 0 0
2`, `rpg enchant active 0 0`). **PREDICTED:** `raw: v1;sharpness=2,unbreaking=0,lunge=0:0`; `click_right: "Sharpness
II"` → `REPLY` `Sharpness is no longer active.`; `raw: v1;sharpness=2,unbreaking=0,lunge=0:-1` (the level kept);
`click: "Sharpness II"` → `REPLY` `Sharpness is now active. (+10% damage)`; `raw: …:0`; `xp query` 30 / 0 throughout.

### EN5 — A RIGHT CLICK ON A LOCKED CANDIDATE, AND ON AN UNLOCKED ONE NOT EQUIPPED.

Lunge staged at I (`rpg enchant level
0 2 1`). **PREDICTED:** `click_right: "Unbreaking"` and `click_right: "Lunge I"` each → `REPLY` `Right click takes an
equipped enchant off. Left click to unlock, equip or level.`; `raw: v1;sharpness=0,unbreaking=0,lunge=1:-1` before and
after; XP unchanged. (The empty row and the marker: UNREAD, above.)

### EN7 — AN ACCESSORY, THE MANA NECKLACE (#606, #608).

Class mage; his level staged 13 again (the lint's accessory rule).
**PREDICTED:** a fresh necklace worn (`accessory: "equip 1"`): `MANA … max=<M>` (M REPORTED; INFERRED 110.000, a mage's
100 plus Mana Bank I). On the table, a second necklace: slot 10 `YELLOW_DYE` `Unique Enchants`, slots 12, 14, 16
`WHITE_DYE` `Common Enchants`, each with the lore `Built into this accessory.`; `click_right: "Mana Bank"` → `REPLY`
`Mana Bank is no longer active.`; worn: `MANA … max=<M - 10.000>`. A third necklace: right click, then `click: "Mana Bank"`
→ `REPLY` `Mana Bank is now active. (+10 Max Mana)`; worn: `max=<M>`. Each `raw:` REPORTED (INFERRED
`v1;mana_bank=1:0;mana_battery=0:-1`, then `:-1` after the right click). XP 30 / 0 before and after. Mana Bank I's 10:
`en7_manaBankI_isTen`.

### EN8 — THE FOURTH ENCHANT IN A COLUMN IS CUT (#606).

READ: as DU3, the components write our keys. The fabricated sword:
`minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword","rpg:enchant_data":"v1;sharpness=1,unbreaking=2,power=0,attunement=3:3;thorns=2:0"}}]`
 (one line in the scenario). **PREDICTED:** `raw:` the stored string
before; after `rpg refresh`, `raw: v1;sharpness=1,unbreaking=2,power=0:-1;thorns=2:0` (`EnchantCodec.recapped`, the
re-mint's own call, `en8_theFourthIsCut_andTheRawStringsAreCanonical`); XP unchanged. **If the cut were deleted:** the
stored string, attunement still active.

### EN9 — A FOURTH CANDIDATE REFUSED.

**PREDICTED:** `REPLY` `Slot 0 already has 3 candidate(s); a column shows at most 3.`
[red]; `raw: v1;sharpness=0,unbreaking=0,lunge=0:-1` before and after.

### FK — A FIRE KILL COOKS (#596)

Ben, 2026-12-18: *"Bug: Killing a mob with a flint staff doesn't yield the cooked variant of food"*.

### FK1 — A COW KILLED BY ONE FLINT STAFF BOLT.

Class mage; c1, NoAI, its vanilla maximum staged at 2 (ours 10, INFERRED
from the vanilla-to-custom scale; its `PROBE` line before the bolt REPORTS it), so one bolt kills it and the weapon's hit
count is not the thing read. **PREDICTED:** `ENTITIES COW count=0`; `ENTITIES ITEM … types=[…]` holding `cooked_beef xN`
(N 1 to 3, vanilla's roll) and **no `beef`**. READ, #596: the fire-element killing hit leaves the cow alight, so vanilla's
`furnace_smelt` cooks its drop. **If #596 were deleted:** `beef`.

### FK2 — THE CONTROL, ONE IRON SWORD HIT.

**PREDICTED:** `types=[…]` holding `beef xN` and **no `cooked_beef`**.

### SW AND RF — SUMMONS IN THE WORLD (#601), THE RIDDEN FALL (#597)

Ben, 2026-12-18: *"Bug, when falling while riding a summon (Bone Whistle) fall damage is delt to the player not the
summon"*; the price, *"Same share as a player"*. #601 extends that share to every world cause on a summon (a SEAT
PLACEHOLDER, open for Ben). **No `HURT` line is ever written for a summon** (READ: the HURT line is a player's); the
wolf's health is read by `probe_summon`.

### SW1 — HIS WOLF, UNRIDDEN, FALLS 5 BLOCKS.

**PREDICTED:** `SUMMONPROBE weapon=bone_whistle … health=160.000/160.000`
before; after the drop, `health=144.000/160.000` (`fallDamage(5)` = 2, at a player's share of 160: 16,
`sw_rf_theWolfsFallPrices_andTheRidersRisk`). **If #601 were deleted:** `160.000/160.000` (the frozen SM8A's refusal).

### SW2 — HE HITS HIS OWN WOLF.

**PREDICTED:** `health=160.000/160.000` before and after.

### RF1 — RIDING THE WOLF OFF A 4-BLOCK STEP, THE LOWEST DROP THAT PRICES ABOVE ZERO.

His level pinned at 1 (SAFETY). He
is placed on the step, the wolf beside him, all BEFORE the mount; no step moves him or the wolf in the saddle (READ, #555:
a teleport ejects him first). He rides east for 12 ticks, off the edge. **PREDICTED:** `DRIVE mount weapon=bone_whistle
… cancelled=false …`; `RIDEPROBE` riding; after the drop `health=152.000/160.000` (`fallDamage(4)` = 1, 8 of 160);
**no `HURT` line in the row**; a `RIDEPROBE` on the ground before the `sneak`, then `RIDE dismount … reason=<REPORTED>`.
**If #597 were deleted:** a `HURT` line on him, `before=100.000 after=95.000` (5.000), and the wolf at 160.

### WV — THE WHISPER OF THE VOID (#588)

Ben's *"Wisper"* (the old game's spelling kept: "Whisper of the Void"). Class ranger, `rpg rounds 10`, each arrow a
20-tick draw (`release: 20`), the view set one tick before each. The trace is on (setup).

### WV1 — FOUR ARROWS INTO v1.

**PREDICTED:** four `VOIDPULL shot player=<him> source=whisper_of_the_void …` lines with
`before=0 after=1 every=4 reach=4 carries=false`, then `before=1`, `before=2`, and `before=3 after=0 every=4 reach=4
carries=true`; one `VOIDPULL placed … target=zombie <v1's uuid> at=<v1's feet> reach=4`; a `DRAG … victim=zombie <v2's
uuid> …` line; **no `DRAG` line naming a player.** `wv_theCount_everyFour`. **If #588 were deleted:** no `VOIDPULL` lines.

### WV2 — THE CARRYING ARROW INTO THE RIM.

Three into v3, the fourth west into the barrier. **PREDICTED:** the fourth
`shot` reads `carries=true`; **no `VOIDPULL placed` line**; the next arrow at v3 reads `before=0`.

### WV3 — `clear_state` FORGETS THE COUNT.

Two arrows, then `clear_state`. **PREDICTED:** `STAGE clear_state … voidshots=2`;
the next arrow reads `before=0`.

### VE — THE VOIDREN EYE (#590)

### VE1 — THE CONTROL FIRST: NO TARGET, NO BEAM.

The Eye out, e1 (NoAI) for 100 ticks (the Eye beams every 60 with a
pick). **PREDICTED:** **no `SUMMON beam` line in the row**; `probe_target e1` reads no target.

### VE2 — A ZOMBIE THAT TARGETS HIM.

e2 keeps its AI, attack 0, speed 0; `mob_target: e2`. **PREDICTED:** `SUMMON beam …
victim=<e2> why=targeting …`; `SUMMON hit … victim=<e2> authored=44.000 score=100 sent=44.000 crit=none class=0 level=0
element=void`; `SUMMON push … victim=<e2> …`. **Every term:** authored 44 (`voidren_eye_guardian.yml`), score 100 (the
weapon's staged gear score), `GearScore.scaledDamage(44, 100)` = 44.000 (`ve2_theBeamsSent`); no Empower, class 0,
level 0, no crit (the line's own constants). **If #590's pick rule were deleted:** VE1 would beam too.

### VE3 — IT CANNOT BE RIDDEN.

READ: `mount` raises `PlayerInteractEntityEvent` (HAND), the event a real right click on an
entity raises. **PREDICTED:** `DRIVE mount weapon=voidren_eye … cancelled=true vehicle=none`; **no `RIDE mount` line.**
It skips the client's interact packet.

### SP — THE SHARED SPAWN SEAM (#586)

Ben, 2026-11-18: *"the enderman are now the main fodder enemy"*.

### SP1 — THE `spawn` STEP STILL TAGS AND FREEZES.

**PREDICTED:** `DRIVE spawn tag=s1 <uuid> skreel frozen` and
`ENTITIES WITHER_SKELETON count=1`, `ENTITIES SPIDER count=1` (its mount); `DRIVE spawn tag=s3 … phage frozen` (at stage
3) and `ENTITIES CREEPER count=1`; `DRIVE spawn tag=s4 … enderman frozen` and `ENTITIES ENDERMAN count=1`. Each killed by
its tag. (The drive line's exact fields: REPORTED.)

### SP2 — THE TWO REFUSALS.

**PREDICTED:** `REPLY` `'cow' is a passive mob and takes no gear score (M7). Spawn it without
[gs].` [red]; `REPLY` `Unknown mob: nosuchmob` [red], then `Custom: <the 7 mob ids>, or any vanilla mob (zombie, warden,
...)` [gray] (READ, `RpgCommand.refuse`); `ENTITIES COW count=0`.

### HS2 — NO HURT SOUND ON A MOB (#598), LAST

Ben, 2026-12-18: *"Bug, when a knell hits a player, there is no hit sound"*. **A flint staff bolt on h2 (NoAI).**
**PREDICTED:** one `PLAYERHIT caster=<him> … target=<h2> …` line; **no `HURTSOUND` line in the row** (READ, #598: the
sound is played for a player victim only). **If #598 played it for every victim:** a `HURTSOUND` line here.

## SEAT PLACEHOLDERS AND CC'S CALLS

1. **HS1 and ASK1 UNREAD**, the planned sum 0.000 (the first UNREAD entry). OPEN FOR THE SEAT.
2. **FT1 to FT3 UNREAD** on the brief's own clause (no executable SAFETY sum for the dragon's push). OPEN FOR THE SEAT.
3. **DU3 and EN8 fabricate items by vanilla components** (READ: `PublicBukkitValues` is the persistent data).
4. **RF1 pins his level at 1** so its failure price is 5.000, not 17.500, and restages 13 at its end.
5. **No probe added**; FK reads `ENTITIES ITEM … types=`; EN reads `dump: menu`.
6. **Every item, arrow and orb cleanup is a bounded box** (`execute positioned … run kill @e[type=…,dx=,dy=,dz=]`), the
   lint's `UNBOUNDED_KILL` rule.
7. **INFERRED clauses, reported rather than bound:** FK1's cow dying to one bolt; EN7's `max=` 110 and its `raw:`; TL2's
   `broke=false`; WG3's second hit cancelled; RF1's run staying under 10 blocks.

## THE BOOT'S READINGS

*(None. The gate is NOT RUN.)*
