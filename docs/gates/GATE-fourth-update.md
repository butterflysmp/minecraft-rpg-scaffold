# GATE — THE FOURTH UPDATE: DURABILITY BY RARITY, ONE WEAR A HIT, TOOLS THAT NEVER BREAK, REPAIR IN THE ANVIL, THE NEW ENCHANTING TABLE, FIRE COOKS, SUMMONS IN THE WORLD, THE WHISPER, THE EYE, THE SPAWN SEAM (2026-12-19)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of update 4 (the seat's brief "G4" and its amendments 1 and 2, 2026-12-19). **Every prediction below was written before any
boot.** No boot without the seat's approval from origin and Ben's own "ready".

**Ben's words on it (word for word, to the seat, 2026-12-19):** asked whether update 4's content is complete, *"Update 4 is
complete, design the gate"*.

**THE STACK** (each on the one below it): the notes PR #592 (`docs/third-update-notes`) on `master` `da6b07c6`; then #585
to #609, 25 PRs, whose top is #609 `u4/x-enchant-hover` (`12bbab14`); and this branch, **`gate/fourth-update`**, on it.

**WHAT THIS BRANCH ADDS.** **TWO NEW SELFTEST DRIVERS (amendment 1, A2), and nothing else in main code but the scenario and
its index line:**

- **D1, `break_block: "<dx> <dy> <dz>"`** (`SelfTestBreakBlock`, its case in `SelfTestDrivers.breakBlock`, its refusal in
  `SelfTestStaging`, its enum constant in `Scenario.Verb`). **The driver breaks ANY ONE block within 5 of his block**
  (whole-block offsets; it checks nothing about what the block is or who placed it). **The ROWS break only a block they
  saved and placed first:** each `break_block: "2 0 0"` follows its row's `save_blocks: "2 0 0 2 0 0"` and `setblock ~2 ~
  ~0 minecraft:stone` (`GateFourthUpdateCommandTest.theTwoDrivers_usedByTheRowsTheAmendmentNames_andNoOther`). It breaks it
  through the Bukkit API's own `Player#breakBlock(Block)`, and logs one line: `DRIVE break_block Player#breakBlock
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
`/rpg selftest fourth-update`: **The waits sum to 1783 ticks** (89.15 s), by family:

| family | ticks |
|---|---|
| setup | 40 |
| DU | 32 |
| WG | 315 |
| TL | 67 |
| AR | 322 |
| EN | 204 |
| FK | 98 |
| SW | 93 |
| RF | 153 |
| WV | 185 |
| VE | 226 |
| SP | 18 |
| HS | 30 |

A non-wait step costs no tick, so the run itself is about 1.5 minutes; with his login, the typing and the row starts,
**about 3 minutes of Ben's time** (the margin is an ESTIMATE; the waits are executed). No ask, so no answer to wait for.

**THE ASK: NONE.** HS1 and ASK1 are UNREAD, RULED by the seat, 2026-12-19 (amendment 2, R1): no ask in this gate. No
row asks anything of his hands; he watches.

## THE ONE BOOT: ONE COMMAND

1. PART A, nobody online: R0.
2. **`/rpg selftest fourth-update`**, typed by Ben ALONE. Every row is AUTO, driven, staged by itself, on the pad.
3. Then `/stop`, and nothing else.

No frozen scenario is run by this boot, and none is edited.

## UNREAD HERE, AND WHAT HOLDS EACH (the seat's G8)

Every test named here is a file at this head (`GateFourthUpdateCommandTest.everyTestTheGateNamesExists`), and each was READ
by its test names to hold the claim beside it. Where nothing holds a claim, it says so.

- **HS1 AND ASK1 (#598, the hurt sound on Ben): UNREAD, RULED by the seat, 2026-12-19 (amendment 2, R1). No ask in this
  gate.** No live mob is put on the pad for one question about a sound; the planned sum stays 0.000. READ, the reason the
  brief's route did not exist: `/rpg damage` writes `stats.damage` directly and never reaches `applyNow`, where the flash
  and the sound are decided; `/rpg mobdamage`'s ray keeps only `LiveTargets::isLiveMob`, which excludes players; the
  routes that reach him are mob abilities (the Knell's beam, 65 at gear score 100). Held by `PlayerHurtSoundTest`
  (`aPlayerWhoseHitPassedTheGateAndLandedSounds`, `aMobNeverSounds`, `aClosedGateNeverSounds`) and
  `PlayerHurtSoundWiringTest`. The sound on him is Ben's, by `docs/PLAYTEST.md`.
- **EVERY LIVE-WAVE ROW (#586, #587, #589, #588's fight rows, #591), the seat's G3, accepted in amendment 1.** READ: the
  three dev routes that arm waves each spawn LIVE bodies; `FightWaves.mark` never freezes a body; the fight world's
  difficulty is not ours to set. A fodder Enderman at gear score 100 hits for 35.0 (#589's executed figure). Held by
  `WaveDirectorTest`, `WaveRosterTest`, `WaveStartRuleTest`, `FightWavesLoaderTest` and `ChannelAggroTest`.
- **FT1 TO FT3, THE FIGHT WITH WAVES OFF AND ITS REWARD (#587, #591): UNREAD, RULED by the seat, 2026-12-19 (amendment 2,
  R2), on the brief's own clause.** READ: `GATE-fight-dragon` has no SAFETY sum to re-execute; the dragon circles before
  `phase hover`, and its knockback and his fall into the End's void have no bounded maximum. What a run would read, READ:
  `enter` arms `FIGHT waves off t=<tick>`; `/rpg fight probe` ends ` waves=off`; `content/loot/cascade.yml`'s
  `dragon_fight` is legendary 0.02 `[dragons_plume]`, epic 1.0 `[knell_beam, whisper_of_the_void, voidren_eye,
  skreel_spear]`; a held reward is handed over at the return with `why=end teleport=ok`. Held by `FightRewardsTest`
  (`everyOnlineEntrantIsPaid_downedIncluded_andNobodyElse`, `aPlayerWhoLeftIsNotPaid`) and `FightRewardWiringSourceTest`
  (`theHeldRewardIsHandedOverOnReturn`). Also unread: the two-entrant and onlooker reward rows; the reward at a quit and
  at the next login (a second player; a relog): held by those two tests for who is paid, and by nothing but the reviews
  for the next login.
- **#588, THE WHISPER:** who is dragged beyond a hostile zombie, and the pull's look. Held by `DragVictimsTest`
  (`theCasterIsNot`, `noSummonWhoeverOwnsIt`, `aPassiveMobIsNot`, `anImmovableBossIsNot`) and `VoidPullsTest`. The look:
  nothing but the reviews.
- **#590, THE VOIDREN EYE:** its look, its sound, its removal on peaceful, and the immovable bosses. Who it picks is held
  by `SummonWatcherTest` (`aHostileMobMindingItsOwnBusiness_isNeverPicked`, `aPassiveMob_aPlayer_aSummon_areNeverPicked`);
  the look, the sound and the peaceful removal by nothing but the reviews.
- **#594, THE SKREEL SPEAR'S POUNCE (SK1), amendment 1, A3.** READ: `sneak` raises no `PlayerToggleSneakEvent`, the only
  event the pounce listens to. Held by `PounceChargesTest`, `PounceArcTest`, `PounceLandingTest`
  (`theLandingSparesEveryPlayerSummonAndPassiveBody_aHostileIsStruckAndPushed`). Its feel, and its two-player and mounted
  refusals: nothing but the reviews. A line in `docs/PLAYTEST.md`.
- **#596:** a scorched cow (a fire block), a cow in water. No lava, fire or water is placed. `FireKillTest` holds the rule
  (`aFireHitThatKillsAMobCooks`, `aKillingHitOfAnyOtherElementDoesNotCook`); the fire block and the water: nothing but the
  reviews.
- **#597:** the lethal drop and the safe-landing mark. Held by `RiddenFallPriceTest` and `SummonWorldDamageTest`
  (`theRidersFallIsCancelled_onlyOnASummon_onlyForAFall`).
- **#598:** the creative and Fire Resistance rows (a creative row; a status), and HS1 (above). Nothing but the reviews.
- **#599:** the shears, an axe, a dispenser, and the Unbreaking rate. `ToolWearTest` holds the floor for every tool of ours
  (`aWearThatWouldPassTheFloorIsCutToLandExactlyOnIt`, `aToolAtTheFloorTakesNoMoreWear`) and `ToolDurabilityWiringTest`
  the wiring (`theWearIsFlooredForAPlayerAndForAMob`, `aBrokenToolsUsesAreRefused`). **The "a vanilla tool still breaks"
  control is hollow in KIND:** a vanilla tool that reaches him is claimed and minted as ours by convert-on-arrival (#571,
  #572); the rule is held by `ToolWearTest.aVanillaToolThatIsNotOursIsNotFloored`.
- **#601:** lava, rain, cactus, and the wild-zombie control. Held by `SummonWorldDamageTest`
  (`everyCauseIsClassified_andEachRowOfTheTableGivesItsOutcome`) and `SummonWorldHitTableTest`.
- **ALL OF #602, lava's sound.** No lava is placed by this scenario. Held by nothing but the reviews here. A line in
  `docs/PLAYTEST.md`.
- **#603:** the relog re-mint, smithing, the grindstone, and the two bad-file boots. Held by `DurabilityRescaleTest`
  (`afterTheFirstRemint_everyLaterRemintIsTheIdentity`), `DurabilityByRarityWiringTest`
  (`theCarryRescalesFromTheOldItemsMaximumOntoTheFreshOnes`) and `DurabilityLoaderTest` (the bad files); the grindstone by
  nothing but the reviews.
- **#604 / #607, WG5:** a spear's jab through two bodies. READ, amendment 1, A3: no driver reaches `stabAttack`. Held by
  `HitWearTest.aSpearsBodiesAreEachTheirOwnHit`.
- **#605:** every other gesture into the anvil (a drag, a number key, a double click), and the death and disconnect rows.
  Held by `AnvilRepairScreenTest` (`theMiddleSlotMovesAStackOnlyWhole`, `aMaterialEntersOnlyTheMiddle_…`) and
  `AnvilRepairTest`; the death and disconnect rows by nothing but the reviews.
- **#606 / #608 / #609, EN5's empty row and a column's marker, and EN6.** An empty row's cell has a blank name, so no click
  by label can name it, and the dev command cannot stage an empty candidate slot in a column of three; EN6 needs a middle
  click or the drop key, which no driver sends (amendment 1, A3). Held by `EnchantRightClickTest`
  (`theIntentOverEveryStateAndEveryButton`, `aRightClickAndAnyOtherButtonAreFree`). **#608's relog** (a relog): nothing
  but the reviews.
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
again); his vanilla XP bar (rows stage 30 levels); his saturation; his mana; the trace switch; night, clear weather,
difficulty normal and three gamerules (`spawn_mobs`, `spawn_phantoms`, `fall_damage`); every block a row saved. The gear
scores the rows stage are written on items the rows give, which go with the cleared inventory. His summons are removed at
the run's end (`SelfTestRun.end`).

**WHAT THE RUN LEAVES MOVED (READ, `SelfTestSnapshot`: none of these is saved or restored):** his **food level and
exhaustion** (only saturation is put back); his **vanilla statistics** (the hits, the blocks broken, the arrows shot, the
two cows killed, the distance ridden); and his **vanilla advancements**: the run gives him vanilla items (iron and gold
ingots, a diamond sword, a shield, armour) and he kills two cows, so an item- or kill-triggered advancement may be granted.
**Which ones is UNCHECKED** (no advancement table was READ). None of these is a finding.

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
    the snapshot puts each back. **And the `fall_damage` gamerule, before and after** (amendment 2, A6): the setup sets it
    `true` (`gamerule fall_damage true`; the 26.3 rule name READ by javap, `GameRules.FALL_DAMAGE` is registered as
    `fall_damage`) and `SelfTestSnapshot` saves and restores `GameRules.FALL_DAMAGE` (READ). SW1 and RF1 need it on.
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
    jar's mtime NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line. **The
    server's `Done` line is read only in that `latest.log`, the one whose first line is newer than the
    deployed jar** (booting.md step 5); a `Done` older than the deploy is the previous boot's.
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read**; his first `joined the game` time beside it.
C12. **His level is the scenario's, never asked of him:** `/anvil` needs 7 and `/enchanting` 10; the setup stages 13
    (`rpg playerxp set @s 13 levels`, then 40 ticks) and the snapshot puts his own back.
C13. Ben types the one command.
C14. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile and the world read again against the backup; every field that moved is
    named. **EXPECTED TO MOVE, named, not findings:** `lastSeenEpochMillis`, `mana`, `health`, `souls`; and, in the world's
    player data, his food level and exhaustion, his vanilla statistics, and any vanilla advancement the run granted
    (WHAT BEN TYPES, "WHAT THE RUN LEAVES MOVED").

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
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (123 console lines between the
  brackets, 125 in all). **PREDICTED:** 2 `[Server]` lines; **exactly 1 parse reply** after `Done`, the control's
  (`Expected double`); **0** of our rows a parse error (their replies REPORTED: each of ours that needs a player answers
  `Players only.` or its like, READ for `rpg spawn`, `RpgCommand.spawnFromCommand`). **A parse error on any form is an R0
  failure: STOP.**
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (122), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-fourth-update.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 122 (78 vanilla, 44 ours: `rpg …`, `anvil`,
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
| 24 | `gamerule fall_damage true` | `execute if entity @s run gamerule fall_damage true` |
| 25 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 26 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 27 | `give @s minecraft:gold_ingot 1` | `execute if entity @s run give @s minecraft:gold_ingot 1` — **NEW TO ANY BOOT** |
| 28 | `give @s minecraft:iron_ingot 1` | `execute if entity @s run give @s minecraft:iron_ingot 1` |
| 29 | `give @s minecraft:iron_ingot 5` | `execute if entity @s run give @s minecraft:iron_ingot 5` — **NEW TO ANY BOOT** |
| 30 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 31 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 32 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 33 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 34 | `item replace entity @s weapon.mainhand with minecraft:diamond_sword[damage=780]` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:diamond_sword[damage=780]` — **NEW TO ANY BOOT** |
| 35 | `item replace entity @s weapon.mainhand with minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword","rpg:enchant_data":"v1;sharpness=1,unbreaking=2,power=0,attunement=3:3;thorns=2:0"}}]` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword","rpg:enchant_data":"v1;sharpness=1,unbreaking=2,power=0,attunement=3:3;thorns=2:0"}}]` — **NEW TO ANY BOOT** |
| 36 | `item replace entity @s weapon.mainhand with minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword"}},max_damage=250,damage=125]` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword"}},max_damage=250,damage=125]` — **NEW TO ANY BOOT** |
| 37 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 38 | `kill @e[tag=c1,distance=..48]` | `execute if entity @s run kill @e[tag=c1,distance=..48]` |
| 39 | `kill @e[tag=c2,distance=..48]` | `execute if entity @s run kill @e[tag=c2,distance=..48]` — **NEW TO ANY BOOT** |
| 40 | `kill @e[tag=e1,distance=..48]` | `execute if entity @s run kill @e[tag=e1,distance=..48]` — **NEW TO ANY BOOT** |
| 41 | `kill @e[tag=e2,distance=..48]` | `execute if entity @s run kill @e[tag=e2,distance=..48]` — **NEW TO ANY BOOT** |
| 42 | `kill @e[tag=h2,distance=..48]` | `execute if entity @s run kill @e[tag=h2,distance=..48]` — **NEW TO ANY BOOT** |
| 43 | `kill @e[tag=s1,distance=..16]` | `execute if entity @s run kill @e[tag=s1,distance=..16]` — **NEW TO ANY BOOT** |
| 44 | `kill @e[tag=s3,distance=..16]` | `execute if entity @s run kill @e[tag=s3,distance=..16]` — **NEW TO ANY BOOT** |
| 45 | `kill @e[tag=s4,distance=..16]` | `execute if entity @s run kill @e[tag=s4,distance=..16]` — **NEW TO ANY BOOT** |
| 46 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 47 | `kill @e[tag=v1,distance=..48]` | `execute if entity @s run kill @e[tag=v1,distance=..48]` — **NEW TO ANY BOOT** |
| 48 | `kill @e[tag=v2,distance=..48]` | `execute if entity @s run kill @e[tag=v2,distance=..48]` — **NEW TO ANY BOOT** |
| 49 | `kill @e[tag=v3,distance=..48]` | `execute if entity @s run kill @e[tag=v3,distance=..48]` — **NEW TO ANY BOOT** |
| 50 | `kill @e[tag=v4,distance=..48]` | `execute if entity @s run kill @e[tag=v4,distance=..48]` — **NEW TO ANY BOOT** |
| 51 | `kill @e[tag=w1,distance=..48]` | `execute if entity @s run kill @e[tag=w1,distance=..48]` |
| 52 | `kill @e[tag=w3,distance=..48]` | `execute if entity @s run kill @e[tag=w3,distance=..48]` — **NEW TO ANY BOOT** |
| 53 | `kill @e[tag=w4,distance=..48]` | `execute if entity @s run kill @e[tag=w4,distance=..48]` — **NEW TO ANY BOOT** |
| 54 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 55 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 56 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 57 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 58 | `rotate @s -90 0` | `execute if entity @s run rotate @s -90 0` |
| 59 | `rotate @s 180 0` | `execute if entity @s run rotate @s 180 0` |
| 60 | `rotate @s 90 0` | `execute if entity @s run rotate @s 90 0` — **NEW TO ANY BOOT** |
| 61 | `rpg durability set 0` | `rpg durability set 0` (ours; from the console: never a parse error) |
| 62 | `rpg durability set 298` | `rpg durability set 298` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 63 | `rpg durability set 400` | `rpg durability set 400` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 64 | `rpg durability set 494` | `rpg durability set 494` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 65 | `rpg durability set 594` | `rpg durability set 594` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 66 | `rpg durability set 595` | `rpg durability set 595` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 67 | `rpg enchant active 0 0` | `rpg enchant active 0 0` (ours; from the console: never a parse error) |
| 68 | `rpg enchant candidate 0 lunge` | `rpg enchant candidate 0 lunge` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 69 | `rpg enchant candidate 0 power` | `rpg enchant candidate 0 power` (ours; from the console: never a parse error) |
| 70 | `rpg enchant candidate 0 sharpness` | `rpg enchant candidate 0 sharpness` (ours; from the console: never a parse error) |
| 71 | `rpg enchant candidate 0 unbreaking` | `rpg enchant candidate 0 unbreaking` (ours; from the console: never a parse error) |
| 72 | `rpg enchant clear` | `rpg enchant clear` (ours; from the console: never a parse error) |
| 73 | `rpg enchant level 0 0 2` | `rpg enchant level 0 0 2` (ours; from the console: never a parse error) |
| 74 | `rpg enchant level 0 2 1` | `rpg enchant level 0 2 1` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 75 | `rpg enchant show` | `rpg enchant show` (ours; from the console: never a parse error) |
| 76 | `rpg gearscore set 100` | `rpg gearscore set 100` (ours; from the console: never a parse error) |
| 77 | `rpg gearscore set 120` | `rpg gearscore set 120` (ours; from the console: never a parse error) |
| 78 | `rpg give boltor` | `rpg give boltor` (ours; from the console: never a parse error) |
| 79 | `rpg give bone_club` | `rpg give bone_club` (ours; from the console: never a parse error) |
| 80 | `rpg give bone_whistle` | `rpg give bone_whistle` (ours; from the console: never a parse error) |
| 81 | `rpg give breacher` | `rpg give breacher` (ours; from the console: never a parse error) |
| 82 | `rpg give diamond_chestplate` | `rpg give diamond_chestplate` (ours; from the console: never a parse error) |
| 83 | `rpg give diamond_sword` | `rpg give diamond_sword` (ours; from the console: never a parse error) |
| 84 | `rpg give flint_staff` | `rpg give flint_staff` (ours; from the console: never a parse error) |
| 85 | `rpg give iron_pickaxe` | `rpg give iron_pickaxe` (ours; from the console: never a parse error) |
| 86 | `rpg give iron_sword` | `rpg give iron_sword` (ours; from the console: never a parse error) |
| 87 | `rpg give mana_necklace` | `rpg give mana_necklace` (ours; from the console: never a parse error) |
| 88 | `rpg give shield` | `rpg give shield` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 89 | `rpg give soul_knife` | `rpg give soul_knife` (ours; from the console: never a parse error) |
| 90 | `rpg give voidren_eye` | `rpg give voidren_eye` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 91 | `rpg give whisper_of_the_void` | `rpg give whisper_of_the_void` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 92 | `rpg mana refill` | `rpg mana refill` (ours; from the console: never a parse error) |
| 93 | `rpg maxsummons reset` | `rpg maxsummons reset` (ours; from the console: never a parse error) |
| 94 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels` (ours; from the console: never a parse error) |
| 95 | `rpg playerxp set @s 13 levels` | `rpg playerxp set @s 13 levels` (ours; from the console: never a parse error) |
| 96 | `rpg refresh` | `rpg refresh` (ours; from the console: never a parse error) |
| 97 | `rpg repair` | `rpg repair` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 98 | `rpg rounds 10` | `rpg rounds 10` (ours; from the console: never a parse error) |
| 99 | `rpg rounds 2` | `rpg rounds 2` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 100 | `rpg rounds 8` | `rpg rounds 8` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 101 | `rpg spawn cow 100` | `rpg spawn cow 100` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 102 | `rpg spawn nosuchmob` | `rpg spawn nosuchmob` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 103 | `setblock ~2 ~ ~0 minecraft:stone` | `execute if entity @s run setblock ~2 ~ ~0 minecraft:stone` — **NEW TO ANY BOOT** |
| 104 | `summon cow ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Age:0,Tags:["c2","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` | `execute if entity @s run summon cow ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Age:0,Tags:["c2","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` — **NEW TO ANY BOOT** |
| 105 | `summon cow ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Age:0,Tags:["c1","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` | `execute if entity @s run summon cow ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Age:0,Tags:["c1","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` — **NEW TO ANY BOOT** |
| 106 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 107 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 108 | `summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["h2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["h2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 109 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 110 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 111 | `summon zombie ~6 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 112 | `summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 113 | `summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 114 | `summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 115 | `summon zombie ~8 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~8 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 116 | `tag @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] add s2` | `execute if entity @s run tag @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] add s2` — **NEW TO ANY BOOT** |
| 117 | `time set 18000` | `execute if entity @s run time set 18000` |
| 118 | `weather clear` | `execute if entity @s run weather clear` |
| 119 | `xp query @s levels` | `execute if entity @s run xp query @s levels` |
| 120 | `xp query @s points` | `execute if entity @s run xp query @s points` |
| 121 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
| 122 | `xp set @s 30 levels` | `execute if entity @s run xp set @s 30 levels` |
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
| his stand on RF1's step, and the wolf beside him | (2.5, 4, 0.5) and (3.5, 4, 0.5) (the wolf's `tp` is from his new stand: `~1.5` of his block, x 2) | yes |
| RF1's ride, east off the step | from x 3.5 to about x 7.7: `bone_whistle_wolf.yml` `speed: 7.0` blocks a second, 0.35 a tick (READ), for the 12 ticks the input is held, 4.2 blocks (arithmetic on the READ figure; no acceleration or carry counted, so INFERRED in shape). The step's top ends at x 6, so the run passes its east edge after about 2.5 blocks (7 to 8 ticks) and ends about 1.7 blocks beyond it | yes |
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
it reaches v2, 2 blocks from v1, and not him. **WV2's carrying arrow goes NORTH into the far rim** (`rotate @s 180 0`;
the rim at z −13, 13 blocks from him and from v3, amendment 2, A7): if it placed a pull there, a radius of 4 would reach
neither. **"A block hit places nothing" is INFERRED** (from #588's body: `VOIDPULL placed` is written for a struck body);
the far rim is why the row is safe either way. The Eye's beam acts on its pick (e2), never on a player (READ, #590). His
own hits and bolts act on their tag. **No reach acts on him by radius.**

## SAFETY — PLANNED 0.000; RF1'S FAILURE PRICE 5.000 AND ITS ABORT 10.000, RISKS

All figures `GateFourthUpdateNumbersTest.sw_rf_theWolfsFallPrices_andTheRidersRisk`, EXECUTED.

- **THIS GATE PLANS ZERO DAMAGE TO HIM** (`GateFourthUpdateCommandTest.safety_nothingIsAimedAtHim_everyMobNoAiButE2_…`:
  no `damage`, no `kill @s`; every mob NoAI but e2; no lava, fire or water placed). HS1 is UNREAD, RULED by the seat
  (amendment 2, R1), so the sum the brief ruled in is not spent.
- **e2 (VE2), the one mob with its AI. NO PRICE IS EXECUTED FOR IT, so none is claimed** (amendment 2, B3). What is READ:
  its summon sets `attack_damage` base 0.0 and `movement_speed` base 0.0 (the scenario's own line); it stands 6 blocks
  east of him; the Eye's push moves it AWAY from him (`voidren_eye_guardian.yml` `push_horizontal: 0.8`, "blocks a tick
  ADDED, level, away from HIM"); and the same body (AI kept, `attack_damage` 0, `movement_speed` 0, `mob_target` on him)
  was run by the frozen `GATE-tomes-2` TB3R, 3 blocks from him, at the boot of `6c024c70` (2026-12-01), its readings
  recorded there. S-3: no score is seeded on it; it is a vanilla zombie.
- **SP1's three frozen spawns appear AT HIS FEET** (amendment 2, B2). READ: the `spawn` driver switches the AI off INSIDE
  `World#spawn`'s pre-spawn consumer, before the body is added to the world (`SelfTestDrivers.spawn`: `if (spec.frozen())
  entity.setAI(false)` in the consumer; `MobSpawner`'s javadoc on the consumer). The Phage's fuse is ours:
  `PhageFuser.step` reads a target only when `c.hasAI()`, so a frozen Phage has no target and its fuse never starts; and
  vanilla's `SwellGoal` is removed at every appearance (`PhageFuser`'s class javadoc, pinned by `PhageFuseWiringTest`).
  **Each is killed by its tag 2 ticks after its spawn** (`wait: 2`, its `probe_entities`, then `kill @e[tag=…]`), **not in
  the same tick** as the amendment's wording has it: the row is not redesigned, and this is reported to the seat. The
  Skreel and the Enderman are NoAI for the same 2 ticks.
- **RF1'S FAILURE PRICE, A RISK, NOT PLANNED:** if #597's rule failed, the 4-block ridden drop would land on him as before:
  `fallDamage(4)` = 1 of vanilla at his maximum **100.000** (his level is pinned at 1 for the row: `100 + LevelBonus.at(1)`,
  executed) = **5.000**. **An abort in mid-air** puts him off the wolf at the top of its box (READ, GATE-third-update's
  SAFETY: `Animal`'s dismount point); his worst drop is the step's 4 blocks plus the wolf's box, under 5.42 blocks, so
  `fallDamage` 2: **10.000**. **At the pad's worst maximum (his own level 50, 350), these would be 17.500 and 35.000:**
  this is why RF1 pins his level at 1 first. Both under 20.000 at 100.
- **SW1's wolf falls without him.** Nothing in SW reaches him. **SW1 and RF1 need `fall_damage` on:** the setup sets
  `gamerule fall_damage true` (A6), and the snapshot puts the world's own value back.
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

READ: a vanilla item component writes our keys: `custom_data`'s
`PublicBukkitValues` compound is the item's persistent data (javap of the 26.3 server jar:
`CraftItemStack.PDC_CUSTOM_DATA_KEY = "PublicBukkitValues"`, the key its persistent-data read and write use; this repo
reads it by the same name, `AmmoTooltipRewrite.BUKKIT_VALUES`). So the row fabricates the item:
`minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword"}},max_damage=250,damage=125]`.
It carries our id, so no `ARRIVAL` line. **The line that proves the key was taken is the row's FIRST `ENCHANTS …
item=iron_sword` line, by its `gear=weapon:iron_sword` field** (READ, `SelfTestDrivers.probeEnchants`: `gear=` is read
from the persistent data's `rpg:weapon_id`, `none` without it; `item=` alone does not prove it, since it falls back to
the material's key, `itemId`). **PREDICTED:** `ENCHANTS … item=iron_sword … gear=weapon:iron_sword … damage=125`; `REPLY` `Refreshed
<n> item(s) from current content.` (n REPORTED); `ENCHANTS … damage=298`; `REPLY` `298/596 uses left (damage 298)`
[green]. `rescale(125, 250, 596)` = 298. **If the rule were deleted:** damage=125 (a clamp keeps it).

### WG — ONE WEAR A HIT (#607), THE WEAR GAPS (#604)

Ben, 2026-12-19, his own words as #604's and #607's bodies record them: asked whether the Breacher should wear one a
shot, *"Yes, the Breacher should wear one a shot"*; asked what one landed hit should cost, he chose *"1 a hit
(Recommended)"*. (The commit subjects, "A landed hit wears a weapon of ours once, not twice", are the commits' words,
not his.)

### WG1 — THE ORDER ROW, FIRST IN ITS FAMILY.

An iron sword of ours, `rpg enchant clear` (no Unbreaking), `rpg durability
set 0`, five landed hits by `attack` on w1 (NoAI, 1000 health), 20 ticks apart (past its 10 i-frame ticks; a full
charge), each with his view set one tick before. **THE DRIVER, READ:** `attack` calls `Player#attack`, which is
`CraftLivingEntity.attack` → the server's `Player.attack`: `PrePlayerAttackEntityEvent`, our hit, then vanilla's own
after-hit wear point, which #607's `HitWear` cancels when ours is charged. It skips the reach check, the minimum-charge
gate and the arm swing. **PREDICTED:** `ENCHANTS … item=iron_sword … damage=0` before; `damage=5` after; w1 alive.
**If #607 were deleted: 10, not 5** (amendment 1, A5).
**THE POSITIVE CONTROL: THE FIVE HITS LANDED** (amendment 2, A4). Bound, because a `damage=5` from hits that never
landed is not this rule, and the "10 if deleted" reading needs them landed: **five `DRIVE attack Player#attack
target=<w1's uuid> zombie d=… charge=… attack_damage=…` lines** (READ, `SelfTestDrivers.attack`), with **no `DRIVE attack
NO_DAMAGE_EVENT` line**; and **five `PLAYERHIT caster=<him> source=iron_sword/left_click target=<w1's uuid> zombie
element=kinetic sent=… crit=… triggerScore=…` lines**, the line our own landed hit writes with the trace on (READ,
`TracedHit.line`, written by `EffectApplier.trace` after `applyDamage` in the `weapon_damage` arm, so a refused hit writes
none; the `source=` form is the frozen readings' own, `iron_sword/left_click`). `sent=` REPORTED. w1's `PROBE tag=w1 …
customHP=<cur>/<max>` before the first hit and after the fifth: REPORTED, and **the second must be below the first.**

### WG2 — ONE STONE BROKEN BY THE SWORD, BY D1.

**PREDICTED:** `DRIVE break_block Player#breakBlock block=<x>,<y>,<z>
was=STONE item=iron_sword damage=0->2 broke=true now=AIR tick=<t>`; `ENCHANTS … damage=2`; `probe_blocks` reads AIR;
`ENTITIES ITEM count=0` (a sword's break drops nothing: stone needs a pickaxe, READ, vanilla's tool rule).
**The 2 is READ, not executed:** javap of the 26.3 server jar, `ToolMaterial.applySwordProperties` builds the sword's
`Tool` component with `damagePerBlock` 2 (`new Tool(rules, 1.0f, 2, …)`). **If the block
wear were removed:** `damage=0->0`.

### WG3 — THE SWORD AT ONE USE FROM ITS FLOOR (set 594; the floor is 595).

**PREDICTED:** `REPLY` `2/596 uses left
(damage 594)` [green]; after one hit `ENCHANTS … damage=595`; `HELD iron_sword IRON_SWORD x1 …` (still in his hand);
`REPLY` `Your weapon is broken -- repair it before using it.` [gray] **exactly once** in the row (its 40-tick throttle, READ, `BrokenNotice.THROTTLE_TICKS = 40`);
after the second attack `ENCHANTS … damage=595` and w3's `PROBE` health equal to the read after the first hit (the
broken attack is cancelled, INFERRED from #604's body, READ there). **If the floor were deleted:** the sword gone, no
`HELD` line.
**THE POSITIVE CONTROL: THE FIRST HIT LANDED** (amendment 2, A4), bound for the same reason as WG1's: before it, w3's
`PROBE tag=w3 … customHP=` (REPORTED, a new probe before the first hit); then **one `DRIVE attack Player#attack
target=<w3's uuid> zombie …` line** with no `NO_DAMAGE_EVENT` line, and **one `PLAYERHIT caster=<him>
source=iron_sword/left_click target=<w3's uuid> zombie element=kinetic …` line** before the first `ENCHANTS`; w3's
`customHP=` after the first hit REPORTED, and **below the read before it.** The throttle's 40 is READ, not executed
(`BrokenNotice.THROTTLE_TICKS = 40`).

### WG4 — THE BREACHER WEARS ONE A PRESS (#604).

Class ranger. The Breacher (common, 596), `rpg rounds 2`; press 1 aimed
at w4 (a hit); presses 2 and 3 turned west into the pad's rim (misses), with `rpg rounds 2` again before the third.
**PREDICTED:** `ENCHANTS … item=breacher … damage=0` then `damage=3`. **CONTROL, the Boltor** (uncommon, 988), the same
three presses with `rpg rounds 8`: `damage=0` then `damage=3`. **If #604's Breacher rule were deleted:** the Breacher
reads `damage=0`. Each press opens after its weapon's cooldown (Breacher 20 waited 24; Boltor 16 waited 20).
**The 3 is READ, not executed:** three presses at one each. The Breacher's: `breacher.yml`'s `right_click` authors
`wears: true`, charged once at the press however many pellets land, a miss included
(`CastExecutorWearsTest.aWearingCastIsChargedOnceAtCommitWhenNoPelletLands`;
`WeaponWearsContentTest.onlyTheBreachersShotAuthorsTheKey`). The Boltor's: READ, `CastExecutor.charges`' javadoc (a basic attack is charged "at commit for a
shot", one use a press).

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
`ENTITIES ITEM count=0`; the broken-tool notice **once** (its throttle 40, READ, `ToolBrokenNotice.THROTTLE_TICKS = 40`). **If #599 were deleted:** the stone breaks.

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
arming (yellow, `Arming...`); after 70 ticks (past its 60, READ, `AnvilButton.ARM_TICKS = 60`) slot 31 `LIME_DYE` `Repair to 596/596 -- 3 x iron ingot`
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

Ben, 2026-12-19, his own words as #606's, #608's and #609's bodies record them: on held gear with four in a
column, *"Bottom one, no refund"*; on a right click on an accessory, he chose *"Make it work on accessories"*; on where
an enchant's name takes its dye's colour, *"Both places"*; on accessories' columns, *"Unique and three common "* (his
trailing space kept); and his numbered lines 4 and 5, *"4. I want each enchant, when hovered, to display the stats of
the current level, the stats of the next level and it's cost, and the stats of all available levels."* and *"5. I want
right click to unequip the enchant."* (The commit subjects, such as "three enchants a column on rows 3 to 5", are the
commits' words, not his.) Bookshelf power: 0, because `/enchanting` opens the table by `EnchantMenu`'s hub constructor, which sets
`this.bookshelfPower = 0` (READ); the block constructor alone reads `BookshelfPower.at(table)`. The pad's shape plays no
part. A sword staged with three
candidates in column 0 (`rpg enchant candidate 0 sharpness`, `… unbreaking`, `… lunge`), so cells 19, 28, 37.
`rpg enchant show` prints `  raw: <string>` for the MAIN HAND, so every read closes the table and holds the sword first.

### EN1 — THE DYES AND THE ROWS.

**PREDICTED:** in both dumps (empty table, then with the sword): slot 10 `YELLOW_DYE`
`Unique Enchants` [yellow], lore `Enchants only this item can roll.`; slot 12 `BLUE_DYE` `Elemental Enchants` [blue],
`Enchants tied to this item's element.`; slots 14 and 16 `WHITE_DYE` `Common Enchants` [white], `Enchants any gear of this
class can roll.`; each header's last lore line `One enchant in each column can be equipped.` [dark_gray]. With the sword:
cells 19, 28, 37 hold the three candidates (yellow names); **no `SLOT 46`, `SLOT 50` or `SLOT 52`** (no fourth row).

### EN2 — A CLICK ON A DYE.

**PREDICTED:** **the positive control, bound: `DRIVE click InventoryClickEvent LEFT PICKUP_ALL slot=10 "Unique Enchants" …`** (READ,
`SelfTestDrivers.click`: `DRIVE click InventoryClickEvent <type> <action> slot=<raw> <styled name>`), so the click was
raised on the dye; then no `REPLY` between the click and the close; `raw: v1;sharpness=0,unbreaking=0,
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
**Each of the three `probe_mana` waits 10 ticks after its `accessory: "equip 1"`** (amendment 2, A1): READ,
`PlayerHealthSystem.RECONCILE_PERIOD_TICKS = 5`, the period of the repeating `health-reconcile` task that carries a
worn accessory's maximum onto him, so 10 ticks is two passes and a read 2 ticks after the equip could precede the first.
**PREDICTED:** a fresh necklace worn (`accessory: "equip 1"`): `MANA … max=<M>` (M REPORTED; INFERRED 110.000, a mage's
100 plus Mana Bank I). On the table, a second necklace: slot 10 `YELLOW_DYE` `Unique Enchants`, slots 12, 14, 16
`WHITE_DYE` `Common Enchants`, each with the lore `Built into this accessory.`; `click_right: "Mana Bank"` → `REPLY`
`Mana Bank is no longer active.`; worn: `MANA … max=<M - 10.000>`. A third necklace: right click, then `click: "Mana Bank"`
→ `REPLY` `Mana Bank is now active. (+10 Max Mana)`; worn: `max=<M>`. Each `raw:` REPORTED (INFERRED
`v1;mana_bank=1:0;mana_battery=0:-1`, then `:-1` after the right click). XP 30 / 0 before and after. Mana Bank I's 10:
`en7_manaBankI_isTen`.

### EN8 — THE FOURTH ENCHANT IN A COLUMN IS CUT (#606).

READ: as DU3, the components write our keys (`CraftItemStack.PDC_CUSTOM_DATA_KEY`). **The line that proves the key
was taken is the row's FIRST `raw:` line**: it prints the stored `rpg:enchant_data` string, which only that key holds.
The fabricated sword:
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

**The cow is killed by its tag FIRST, then the items are cleaned** (amendment 2, C3), so a cow that survived the bolt
dies before the cleanup and leaves nothing on the pad; FK2 the same. Class mage; c1, NoAI, its vanilla maximum staged at 2 (ours 10, INFERRED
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

`fall_damage` is on: the setup's `gamerule fall_damage true` (A6; with it off, no fall prices at all). **PREDICTED:** `SUMMONPROBE weapon=bone_whistle … health=160.000/160.000`
before; after the drop, `health=144.000/160.000` (`fallDamage(5)` = 2, at a player's share of 160: 16,
`sw_rf_theWolfsFallPrices_andTheRidersRisk`). **If #601 were deleted:** `160.000/160.000` (the frozen SM8A's refusal).

### SW2 — HE HITS HIS OWN WOLF.

**PREDICTED:** **the positive control, bound: one `DRIVE attack Player#attack target=<the wolf's uuid> wolf d=… charge=…
attack_damage=…` line** (READ, `SelfTestDrivers.attack`; the wolf is tagged s2 and aimed by its tag), and **no
`DRIVE attack NO_DAMAGE_EVENT` line**, so the swing reached the wolf; then `health=160.000/160.000` before and after.

### RF1 — RIDING THE WOLF OFF A 4-BLOCK STEP, THE LOWEST DROP THAT PRICES ABOVE ZERO.

His level pinned at 1 (SAFETY). He
is placed on the step, the wolf beside him, all BEFORE the mount; no step moves him or the wolf in the saddle (READ, #555:
a teleport ejects him first). He rides east for 12 ticks, off the edge. **PREDICTED:** `DRIVE mount weapon=bone_whistle
body=<the wolf> cancelled=true vehicle=<the wolf's uuid> …` (READ, `RpgListeners.onSummonInteract`: it calls
`event.setCancelled(true)` for EVERY summon, then `summons.rides().interact` mounts him; amendment 2, A2); a `RIDE mount
rider=<him> body=<the wolf> …` line; `RIDEPROBE` riding; after the drop `health=152.000/160.000` (`fallDamage(4)` = 1, 8 of 160);
**no `HURT` line in the row**; a `RIDEPROBE` on the ground before the `sneak`, then `RIDE dismount … reason=<REPORTED>`.
**If #597 were deleted:** a `HURT` line on him, `before=100.000 after=95.000` (5.000), and the wolf at 160.
`fall_damage` is on (the setup, A6). **THE RUN, READ:** the wolf stands at (3.5, 4, 0.5) on the step, and the input is
held 12 ticks at `speed: 7.0` blocks a second (`bone_whistle_wolf.yml`), 0.35 a tick, so 4.2 blocks: to about x 7.7,
about 1.7 beyond the step's east edge at x 6 (the coordinate table). **VOID CLAUSE (amendment 2, A5):** if the
`SUMMONPROBE … at=<x> <y> <z>` after the ride (the `probe_summon: "16"` before the `sneak`) reads `<y>` at the step's top,
F's y + 4, the wolf never left the step: **the row is VOID (the staging), not a failure of #597.**

### WV — THE WHISPER OF THE VOID (#588)

Ben's *"Wisper"* (the old game's spelling kept: "Whisper of the Void"). Class ranger, `rpg rounds 10`, each arrow a
20-tick draw (`release: 20`), the view set one tick before each. The trace is on (setup).

### WV1 — FOUR ARROWS INTO v1.

**PREDICTED:** four `VOIDPULL shot player=<him> source=whisper_of_the_void …` lines with
`before=0 after=1 every=4 reach=4 carries=false`, then `before=1`, `before=2`, and `before=3 after=0 every=4 reach=4
carries=true`; one `VOIDPULL placed … target=zombie <v1's uuid> at=<v1's feet> reach=4`; a `DRAG … victim=zombie <v2's
uuid> …` line; **no `DRAG` line naming a player.** `wv_theCount_everyFour`. **If #588 were deleted:** no `VOIDPULL` lines.

### WV2 — THE CARRYING ARROW INTO THE RIM.

Three into v3, the fourth NORTH into the far barrier rim (`rotate @s 180 0`, 13 blocks off, A7). **PREDICTED:** the fourth
`shot` reads `carries=true`; **no `VOIDPULL placed` line**; the next arrow at v3 reads `before=0`.

### WV3 — `clear_state` FORGETS THE COUNT.

Two arrows, then `clear_state`. **PREDICTED:** `STAGE clear_state … voidshots=2`;
the next arrow reads `before=0`.

### VE — THE VOIDREN EYE (#590)

### VE1 — THE CONTROL FIRST: NO TARGET, NO BEAM.

The Eye out, e1 (NoAI) for 100 ticks (the Eye beams every 60 with a
pick: READ, `voidren_eye_guardian.yml` `beam_every_ticks: 60`, not executed). **PREDICTED:** **no `SUMMON beam` line in the row**; `probe_target e1` reads no target.

### VE2 — A ZOMBIE THAT TARGETS HIM.

e2 keeps its AI, attack 0, speed 0; `mob_target: e2`. **PREDICTED:** `SUMMON beam …
victim=<e2> why=targeting …`; `SUMMON hit … victim=<e2> authored=44.000 score=100 sent=44.000 crit=none class=0 level=0
element=void`; `SUMMON push … victim=<e2> …`. **Every term:** authored 44 (`voidren_eye_guardian.yml`), score 100 (the
weapon's staged gear score), `GearScore.scaledDamage(44, 100)` = 44.000 (`ve2_theBeamsSent`); no Empower, class 0,
level 0, no crit (the line's own constants). **If #590's pick rule were deleted:** VE1 would beam too.

### VE3 — IT CANNOT BE RIDDEN.

READ: `mount` raises `PlayerInteractEntityEvent` (HAND), the event a real right click on an
entity raises. **PREDICTED:** `DRIVE mount weapon=voidren_eye … cancelled=true vehicle=none`; **no `RIDE mount` line.**
**THE DISCRIMINATORS ARE `vehicle=none` AND THE ABSENT `RIDE mount` LINE, NEVER `cancelled`** (A2): READ,
`RpgListeners.onSummonInteract` cancels the event for every summon, a wolf he DOES ride included (RF1 reads
`cancelled=true` too).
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

1. **HS1 and ASK1 UNREAD, RULED by the seat, 2026-12-19** (amendment 2, R1): no ask in this gate; the planned sum
   stays 0.000; the sound on him is Ben's, by `docs/PLAYTEST.md`.
2. **FT1 to FT3 UNREAD, RULED by the seat, 2026-12-19, on the brief's own clause** (amendment 2, R2): no executable
   SAFETY sum for the dragon's push.
3. **DU3 and EN8 fabricate items by vanilla components** (READ, javap of the 26.3 server jar:
   `CraftItemStack.PDC_CUSTOM_DATA_KEY = "PublicBukkitValues"`). DU3's proof is its first `ENCHANTS` line's `gear=`;
   EN8's is its first `raw:`.
4. **RF1 pins his level at 1** so its failure price is 5.000, not 17.500, and restages 13 at its end.
5. **No probe added**; FK reads `ENTITIES ITEM … types=`; EN reads `dump: menu`.
6. **Every item, arrow and orb cleanup is a bounded box** (`execute positioned … run kill @e[type=…,dx=,dy=,dz=]`), the
   lint's `UNBOUNDED_KILL` rule.
7. **INFERRED clauses, reported rather than bound:** FK1's cow dying to one bolt; EN7's `max=` 110 and its `raw:`; TL2's
   `broke=false`; WG3's second hit cancelled; RF1's run as a whole (its 4.2 blocks are arithmetic on a READ speed, with no
   acceleration or carry counted; the VOID clause covers a wolf that never leaves the step); "a block hit places
   nothing" (WV2).

## THE BOOT'S READINGS

*(None. The gate is NOT RUN.)*

### THE BOOT OF `bee33253`, 2026-12-19: RUN. 37 OF 37 ROWS RAN; 35 SAME; RF1 VOID AND VE3 UNREAD BY ONE STAGING MISS; 0 DAMAGE TO BEN

**Appended by the seat after the boot. Nothing above this heading was changed.** The lines above that say the gate is
not run were true until this boot. The seat booted and read it itself; every figure here is from the boot's own log
(`run/logs/latest.log`, 341428 bytes, 2523 lines, copied before anything else was read) unless it says otherwise.

**Ben's "ready":** asked "Are you ready for me to boot the dev server for this gate?", he typed *"yes"*.

#### THE CHECKLIST (C1 to C14), ticked

| step | what it printed |
|---|---|
| C1 | the seat's approval of `bee33253` from origin; Ben's "yes" |
| C2 | `git ls-remote --heads origin gate/fourth-update` = `bee33253045519eb0185f4742757bffffc5a1438` = `git rev-parse HEAD`; `git status --porcelain` 0 lines; tree `f2df24cec13a02a48958e929e98b733809711f47`; CI on `bee33253`: build success, build success |
| C3 | `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still flagged; the sweep is not blind`; `swept 2907 files in the WORKING TREE (tracked + untracked, ignores honoured): 67 LF, 2840 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is mixed.` The first run was cut by the seat's own 540-second time limit after its control line and gave no verdict; it was run again whole |
| C4 | `java.exe` count 1, pid 24184, IntelliJ's Maven helper started 01:59 (its command line read), not a server and left alone; `tail` 0 |
| C5 | the baseline log copied, 407827 = 407827 bytes, `[Rpg] Build: e5835afe` |
| C6 | `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-19-pre-fourth-update`: world 196 = 196 files, `plugins\Rpg` 325 = 325; his profile 389 bytes, SHA-256 `fd5f1103ba76fe991cc53c9726ea498f79076d2f4469b0eda443be122a2eed0e`, `lifetimeXp` 712607; his builds file `094567d6...` |
| C7 | before: difficulty "normal"; overworld `fall_damage = 1b`, `spawn_mobs = 0b`, `spawn_phantoms = 1b`, `keep_inventory = 0b`, `immediate_respawn = 0b`; `raining = 0b`, `thundering = 0b`, `clear_weather_time = 22564`; overworld `total_ticks = 25000L`. After: the same five rules, difficulty "normal", `raining = 0b`, `thundering = 0b`, `clear_weather_time = 3764` |
| C8 | the boot command was `./scripts/dev-server.sh --refresh-content`; none of the four stale-folder lines printed |
| C9 | "BOOTING NOW" in its own message; the boot command went out in the next turn, started by a 40-second timer and by no word of Ben's |
| C10 | start mark 08:46:34.736; the deployed jar 08:48:33.632; `latest.log`'s first line 08:48:34; `Done (5.996s)!` at 08:48:40 in that log |
| C11 | R0 read at 08:48:50 with 0 `joined the game` lines; "R0 PASSED" sent then; his first `joined the game` 09:02:50 |
| C12 | the setup staged level 13; `RUN RESTORED xp=712607` |
| C13 | 09:02:58 `BaronVonYeetus issued server command: /rpg selftest fourth-update` |
| C14 | his `/stop` 09:06:13, `Stopping server`, `Saving worlds`, the I/O pools awaited; `java.exe` 1 (the same pid 24184); the seat ran no `tail` of its own; the feeder (pid 1208) stopped, then the count 0. His profile after: 405 bytes, `4cba5af9...`; moved: `lastSeenEpochMillis`, `mana` 94.5 to 100.0, **and a new `"quiver": 9`**; `lifetimeXp` 712607 unchanged; his builds file unchanged |

#### PART A: EVERY LINE SAME

- **R0c:** `[Rpg] Build: bee33253`, once; not dirty.
- **R0d:** 11 of 11 pairs EQUAL: the scenario (42222 bytes) and the ten classes named above.
- **R0e:** each of the 14 predicted lines found whole, once each; 0 `Skipping malformed`; the fight's line carries
  its waves clause and its reward clause.
- **R0f:** one `Selftest: dev server, 897 scenarios across 100 gates [melee-cell, ... , third-update, fourth-update]`.
- **R0g:** the PACK line once; `PACK server=none required=false hash=absent` once; 0 PACK warnings.
- **R0i:** 0 lines matching `WARN]|Refusing|Skipping|SEVERE`; 0 stack traces; 0 row lines before his join.
- **R0k:** 125 lines fed (the two brackets, the control, 122 commands). 2 `[Server] PARSECHECK` lines; exactly 1
  parse failure, the control's (`Expected double`, `<--[HERE]` once); 0 `Unknown or incomplete command`, 0
  `Incorrect argument`. The 122 console lines were extracted from this file's own table and compared with the
  scenario's 122 distinct commands: no difference.

#### PART B: THE ROWS

Whole run: 37 `START`, 37 `DONE`; **0 `HURT` lines; 0 warnings, 0 exceptions, 0 stack traces; 0 `NO_DAMAGE_EVENT`;
0 `AMBIGUOUS`; 0 `HURTSOUND`.**

| row | reading | verdict |
|---|---|---|
| DU1 | `1365/1365`, `596/596`, `988/988`, `596/596 uses left (damage 0)` [green], each after its held-item line (soul_knife, iron_pickaxe, diamond_chestplate, shield) | SAME |
| DU2 | `ARRIVAL minted ... weapon=diamond_sword wear=780 ... via=slot-change`; `ENCHANTS ... damage=494`; `494/988 uses left (damage 494)` | SAME |
| DU3 | `ENCHANTS ... gear=weapon:iron_sword ... damage=125`; `Refreshed 1 item(s) from current content.`; `damage=298`; `298/596 uses left (damage 298)` | SAME |
| WG1 | `damage=0`; five `DRIVE attack Player#attack target=<w1> zombie d=3.000 charge=1.000 attack_damage=23.000`; five `PLAYERHIT ... source=iron_sword/left_click target=<w1> ... sent=23.000`; `damage=5`; w1 `customHP=5000.000/5000.000` then `4885.000/5000.000` | SAME |
| WG2 | `DRIVE break_block Player#breakBlock block=106,201,-4 was=STONE item=iron_sword damage=0->2 broke=true now=AIR`; `damage=2`; `BLOCKS AIR count=1`; `ENTITIES ITEM count=0` | SAME |
| WG3 | `2/596 uses left (damage 594)`; one `DRIVE attack` and one `PLAYERHIT` on w3, 5000.000 to 4977.000; `damage=595`; held `iron_sword`; `Your weapon is broken -- repair it before using it.` [gray] once; second attack: `damage=595`, w3 still `4977.000`, no `PLAYERHIT` | SAME; the INFERRED second-hit clause read as inferred |
| WG4 | Breacher `damage=0` then `damage=3` (three `PLAYERHIT` pellets on press 1 at 40.000 each, presses 2 and 3 into the rim); Boltor `damage=0` then `damage=3` | SAME |
| TL1 | `damage=594->595 broke=true now=AIR`; `damage=595`; held `iron_pickaxe`; the broken-tool notice once; `types=[cobblestone x1]` | SAME |
| TL2 | `1/596 uses left (damage 595) -- BROKEN` [yellow]; `damage=595->595 broke=false now=STONE`; `BLOCKS STONE count=1`; `ENTITIES ITEM count=0`; the notice once | SAME; `broke=false` read as inferred |
| TL3 | `596/596 uses left (damage 0)`; `damage=0->1 broke=true now=AIR`; `damage=1`; `types=[cobblestone x1]` | SAME |
| AR1 | `196/596 uses left (damage 400)`; `DRIVE shift-click-material ... bottom slot=82 iron_ingot x5`; slot 24 `Uses 3 x iron ingot. Durability after: 596/596.`; slot 31 `YELLOW_DYE` `Arming... 3`, then `LIME_DYE` `Repair to 596/596 -- 3 x iron ingot`; `Repaired to 596/596, using 3 x iron ingot.` [gray]; `ITEMS material=iron_ingot count=2`; `damage=0`; XP 30 / 0 before and after | SAME |
| AR2 | slot 24 `Uses 1 x iron ingot. Durability after: 150/596.`; `Repair to 150/596 -- 1 x iron ingot`; `Repaired to 150/596, using 1 x iron ingot.`; `count=0`; `damage=446` | SAME |
| AR3 | (a) `Repair materials go in the middle slot.` [gray]; (b) slot 31 `RED_DYE` `That does not repair this item.`, slot 24's lore `It is repaired with iron ingot.`; (c) `This item is not worn. There is nothing to repair.`; (d) `This item has no durability to repair.`; `iron_ingot count=5`, `gold_ingot count=1` | SAME |
| AR4 | `ITEMS material=iron_ingot count=5`; `damage=400` | SAME |
| AR5 | slot 24's lore `Sacrifice to raise this to 120.`; slot 31 `Raise to 120 -- 160 XP`; no `Repaired` line; XP 30 / 0 before and after | SAME |
| EN1 | both dumps: slot 10 `YELLOW_DYE` `Unique Enchants`, slot 12 `BLUE_DYE` `Elemental Enchants`, slots 14 and 16 `WHITE_DYE` `Common Enchants`, each with its lore line and `One enchant in each column can be equipped.` [dark_gray]; cells 19, 28, 37 `Sharpness`, `Unbreaking`, `Lunge` [white, yellow]; no `SLOT 46`, `SLOT 50` or `SLOT 52` | SAME |
| EN2 | `DRIVE click InventoryClickEvent LEFT PICKUP_ALL slot=10 "Unique Enchants"`; no reply after it; `raw: v1;sharpness=0,unbreaking=0,lunge=0:-1` and XP 30 / 0 before and after | SAME |
| EN3 | the locked cell's lore in full as predicted; `Unlocked Sharpness I and made it active for 352 XP. (+5% damage)`; `26 experience levels`, `46 experience points`; `Next (II): +10% damage -- 910 XP`, `Equipped.` [green], `Left click to raise its level.`, `Right click to unequip.`; `Sharpness is now II for 910 XP. (+10% damage)`; `8 experience levels`, `21 experience points` | SAME |
| EN4 | `raw: ...lunge=0:0`; `DRIVE click InventoryClickEvent RIGHT PICKUP_HALF slot=19 "Sharpness II"`; `Sharpness is no longer active.`; `raw: v1;sharpness=2,unbreaking=0,lunge=0:-1`; left click, `Sharpness is now active. (+10% damage)`; `raw: ...:0`; XP 30 / 0 throughout | SAME |
| EN5 | right clicks on slot 28 `Unbreaking` and slot 37 `Lunge I`, each `Right click takes an equipped enchant off. Left click to unlock, equip or level.`; `raw: v1;sharpness=0,unbreaking=0,lunge=1:-1` before and after; XP unchanged | SAME |
| EN7 | `MANA ... max=110.000`; slot 10 `YELLOW_DYE` `Unique Enchants`, slots 12, 14, 16 `WHITE_DYE` `Common Enchants`, each `Built into this accessory.`; `Mana Bank is no longer active.`; `max=100.000`; right then left click, `Mana Bank is now active. (+10 Max Mana)`; `max=110.000`; XP 30 / 0 | SAME. Its `raw:` strings (REPORTED only) were NOT READ: `rpg enchant show` answered `Hold one of our weapons, shields, armor or tools.` for the necklace |
| EN8 | `raw: v1;sharpness=1,unbreaking=2,power=0,attunement=3:3;thorns=2:0`; `Refreshed 1 item(s) from current content.`; `raw: v1;sharpness=1,unbreaking=2,power=0:-1;thorns=2:0`; XP unchanged | SAME |
| EN9 | `Slot 0 already has 3 candidate(s); a column shows at most 3.` [red]; the raw string the same before and after | SAME |
| FK1 | c1 `customHP=10.000/10.000`; one `PLAYERHIT ... source=flint_staff/right_click ... element=fire sent=20.000`; `ENTITIES COW count=0`; `types=[cooked_beef x1, leather x1]` | SAME |
| FK2 | one `PLAYERHIT ... source=iron_sword/left_click ... element=kinetic sent=23.000`; `ENTITIES COW count=0`; `types=[beef x1, leather x1]` | SAME |
| SW1 | `health=160.000/160.000`, then `health=144.000/160.000` | SAME |
| SW2 | `DRIVE attack Player#attack target=<the wolf> wolf d=2.086 charge=1.000 attack_damage=23.000`; `health=160.000/160.000` before and after | SAME |
| RF1 | `DRIVE mount weapon=bone_whistle body=<the wolf> cancelled=true vehicle=none`; `RIDEPROBE ... vehicle=none passengers=[]`; the wolf at `107.50 205.00 -3.50` before and after the input (the step's top); `health=160.000/160.000`; 0 `RIDE` lines; his `customHP=100.000/100.000` before and after, `fall=0.000` | **VOID (the staging)** |
| WV1 | four `VOIDPULL shot ... every=4 reach=4` lines, `before=0 after=1 carries=false`, `before=1`, `before=2`, `before=3 after=0 carries=true`; `VOIDPULL placed ... target=zombie <v1> at=112.500 201.000 -3.500 reach=4`; `DRAG ... victim=zombie <v2> ...`; no `DRAG` line naming a player | SAME |
| WV2 | the fourth `shot` reads `before=3 after=0 carries=true`; no `VOIDPULL placed` line in the row; the next arrow `before=0 after=1` | SAME; "a block hit places nothing" read as inferred |
| WV3 | `STAGE clear_state ... voidshots=2`; the next arrow `before=0 after=1` | SAME |
| VE1 | no `SUMMON beam` line in the row; `TARGET tag=e1 ... target=none` | SAME |
| VE2 | `SUMMON beam ... victim=<e2> why=targeting`; `SUMMON hit ... authored=44.000 score=100 sent=44.000 crit=none class=0 level=0 element=void`; `SUMMON push ... push=0.800 0.400 0.000`; a second beam 60 ticks later; `TARGET tag=e2 ... target=self` | SAME |
| VE3 | `DRIVE mount weapon=voidren_eye ... cancelled=true vehicle=none`; no `RIDE mount` line | as predicted, but **UNREAD: hollow in KIND** |
| SP1 | `DRIVE spawn tag=s1 ... skreel frozen`, `WITHER_SKELETON count=1`, `SPIDER count=1`; `tag=s3 ... phage frozen`, `Spawned Phage (creeper, stage 3, ...)`, `CREEPER count=1`; `tag=s4 ... enderman frozen`, `ENDERMAN count=1` | SAME |
| SP2 | `'cow' is a passive mob and takes no gear score (M7). Spawn it without [gs].` [red]; `Unknown mob: nosuchmob` [red]; `Custom: dark_mage, ender_dragon, knell, phage, phalanx, skreel, withered_mount, or any vanilla mob (zombie, warden, ...)` [gray]; `ENTITIES COW count=0` | SAME |
| HS2 | one `PLAYERHIT ... source=flint_staff/right_click target=<h2> zombie element=fire sent=20.000`; 0 `HURTSOUND` lines | SAME |

`SELFTEST RUN RESTORED xp=712607 cell=mage/fire gamemode=SURVIVAL ... difficulty=NORMAL health=350.000 ...`. After
the run and before his `/stop`, Ben typed `/rpg give breacher` (09:05:33), his own command.

#### THE SEAT'S RULINGS ON THIS BOOT

1. **RF1 IS VOID (THE STAGING). IT IS NOT A FAILURE OF #597, AND NOTHING ABOUT #597 WAS READ.** The cause, READ by
   the seat at this head: `SummonRides.interact` builds its ask with `getItemInMainHand().getType().isAir()`, an EMPTY
   main hand, and the row sends `mount` while he still holds the Bone Whistle. No `hold: empty` precedes it. The game
   was right to refuse. The row's own VOID clause (amendment 2, A5) names the reading: the wolf's y after the ride is
   the step's top. The miss is the builder's, the first-pass reviewer's and the seat's: the seat approved the row.
2. **VE3 IS UNREAD: HOLLOW IN KIND.** It read exactly as predicted, and it would have read the same for a summon he
   CAN ride, because he held the Voidren Eye. Same miss. "The Eye cannot be ridden" stays held by its unit tests.
3. **NO SECOND BOOT. BEN'S WORD, 2026-12-19:** asked "Do you want to test the ridden fall by hand, or should I
   prepare a second boot that re-runs those two rows?", he typed *"no, it will get tested on the live server later.
   Prepare to merge"*. So #597's ridden fall and VE3 go to the merge UNREAD BY ANY BOOT, on his word.
4. **EN7's `raw:` strings are UNREAD** (reported-only clauses; the dev command refuses an accessory). Every bound
   clause of EN7 is SAME.
5. **A FINDING FOR THE NEXT STACK, not a failed clause: the run left `"quiver": 9` in his saved profile.** The field
   was absent before the boot. The WV rows shoot his own quiver and `SelfTestSnapshot` does not put it back; this
   gate's "WHAT THE RUN LEAVES MOVED" does not name it. Told to Ben.
6. **STILL UNREAD BY ANY BOOT, as the UNREAD list above says:** every live wave, the fight's reward, the hurt sound
   on him, the pounce, lava's sound, and everything a client draws.

## NOTES AFTER THE MERGE OF UPDATE 4 (#592, #585 TO #610)

*Appended 2026-12-19 by the seat (the lead session). Nothing above this heading is edited.*

### A. THE SEAT'S RULING ON THE GATE (2026-12-19)

**GATE-fourth-update: RUN on `bee33253` (readings `470cf18d`). PART A every line SAME. 37 of 37 rows ran; every bound
clause of 35 rows SAME. No clause FAILED.** RF1 is VOID and VE3 is UNREAD (hollow in KIND), both by one staging miss:
each row sends `mount` while Ben still holds the summoning item, and `SummonRides.interact` asks for an empty main
hand. The seat approved those rows. **Ben ruled no second boot** (*"no, it will get tested on the live server later.
Prepare to merge"*), so #597's ridden fall and "the Eye cannot be ridden" went to master read by no boot. EN7's `raw:`
strings (reported only) were not read. 0 `HURT` lines: no damage to Ben. CI on the readings commit read `completed
success` on both runs before the seat ruled.

### B. THE MERGE'S RECORD, AS THE SEAT READ IT FROM ORIGIN AFTER THE MERGE

Ben's word: **"good to merge"**, to the seat's question "Good to merge Update 4 (pull requests #592 and #585 to #610)
into master?". Twenty-six squashes on `da6b07c6`, in the stack's order, each a single-parent commit whose tree equals
its PR's original head's tree and whose subject is the one given (read by the chain after each squash, and again by
the seat from the wire after the chain):

| PR | squash | tree |
|---|---|---|
| #592 | `7ad596a9` | `b52648ad` |
| #585 | `b9123c8b` | `0b7d8d7c` |
| #586 | `0e98a366` | `d89eaaf4` |
| #588 | `b22f366f` | `8ac60189` |
| #587 | `85ca4cf0` | `bd26a461` |
| #589 | `d0b35778` | `b40cf6bd` |
| #590 | `20a9a8c5` | `01dee85b` |
| #591 | `87294fe4` | `188ecea9` |
| #593 | `5387220b` | `0524e5b3` |
| #594 | `775220fd` | `743a3ab9` |
| #595 | `b9d95326` | `c31067c1` |
| #596 | `41424779` | `b5b1e551` |
| #597 | `1d299941` | `3399ff62` |
| #598 | `cf44b1b2` | `817a8fea` |
| #599 | `69694956` | `b3fb5b4b` |
| #600 | `83ecd9a6` | `d6bbcb0e` |
| #601 | `db8751c9` | `fd7a1e41` |
| #602 | `8503788b` | `54d0551e` |
| #603 | `572c16cb` | `80568287` |
| #604 | `5d850306` | `6bf2dfbd` |
| #605 | `dc35a972` | `42849c8e` |
| #606 | `efbe997f` | `7b4d0b9f` |
| #607 | `1b4a97a6` | `6bae5aa9` |
| #608 | `cfc7097b` | `dd452ace` |
| #609 | `605ec4c1` | `ae12a8e9` |
| #610 | `5f77add2` | `d2f3880c` |

`master` is `5f77add2977cfd464b48adb739cf2e5d39f270cc`; its tree `d2f3880c52f26ca80dbfed7fadfce1bc0edd3290` equals
`gate/fourth-update`'s at `470cf18d`, the required final tree of the seat's merge approval. #592 needed no rebase (its
base was master's tip). Each of the other 25 was rebased onto the squash below it (`git range-diff`: every commit `=`;
the tree EQUAL before and after), with its base moved to `master` before the rebased head was pushed.
`check-absorbed.sh`'s verdict, with its control line, is in each PR's conversation (26 of 26 `control: PASS` and
`ABSORBED`). The 26 branches were deleted after #564 was pointed at `master`: the wire read 30 heads before and 4
after, and #564, #566 and #567 are still open.

**BEN'S CI-CARRIED RULE (2026-12-17) was used for 25 of the 26.** #592 was squashed on green checks read on its own
head. The other 25 were squashed without a second wait: each rebased head's tree was byte-identical to its original
head's, on which every run had completed success. None fell to the wait. After the last squash the push run on
`5f77add2` read `completed success` before the bundle was built. **The rule is still not in
`.claude/skills/merge-procedure/SKILL.md`: PR #566 carries it and waits for Ben.**

**The chain ran once, start 09:22:02, complete 09:38:24, and ended on its own "STOP: chain complete" line. No standing
ruling was used: no CI re-run, no helper-script fault, no untracked file.**

**Squash subjects were given explicitly for all 26**, built from the titles as read from the remote, with
"(NOT BOOTED)" and the brief codes dropped. Three were reworded by the seat: #590 names no rarity (rare at its own
head, epic from #591); #602 says "a world hazard's absorbed tick", the code after its amendment 1; #610 says what the
boot read. **The bodies** were drafted by two helpers from each PR's body, its diff, the seat's log and the readings;
the seat read all 26 and checked a sample of their claims against the code at each head.

**The seat's own slip in the clean-up:** its count of the absorbed verdicts, taken just before the delete, printed 0
because a path was mangled on its way into `xargs`, and the delete did not wait on it. The chain had already stopped
on each verdict itself; the count was re-run after the delete and read 26 of 26. A check that did not run was read as
nothing, which is the failure this repo's rules name first.

**The live bundle was built on `5f77add2`** by `./scripts/live-bundle.sh` (the seat ran it, 2026-12-19, exit 0): plugin
jar SHA-256 `96a22e47581dcbed9507d8667859698aa28ce8a62c3f102e5bb2e0d7195dbc03` (4334921 bytes), CHANGED from update
3's `796ffa46`. **Pack sha1 `382ea14fc7708d369098c1f8b902b1c74f0febef`, 31826 bytes, UNCHANGED** (zip SHA-256
`f8a74525...`, the same as the last bundle's). `custom.jar` and the PacketEvents jar are byte-identical to the last
bundle's; Paper (`26.3.build.273-stable`) and PacketEvents (`2.14.0`) are its pins. `SERVER-SETTINGS.txt` differs only
in the build id on its first line (READ, by `diff`). So the live server needs the plugin jar swapped and nothing else.

### C. OPEN FOR BEN, OR OWED (recorded, not acted on)

- **READ BY NO BOOT, and Ben's to try on the live server:** a fall while riding (the wolf pays, he does not); that the
  Voidren Eye cannot be mounted; every live wave and the Endermen turning during the Mage's channel; the dragon's
  reward and its hand-over; the hurt sound on a player; the Skreel Spear's Pounce; lava's sizzle; a spear's jab through
  two bodies; a Blaze Lantern dropping; a real craft, arrival and block with the Buckler; the join re-mint, a smithing
  upgrade and a grindstone merge under the new durability numbers; everything only a client draws (the dyes, the name
  colours, the hover's 148-character line, the Eye's look).
- **TWO WRONG PR NUMBERS IN THIS DOCUMENT, above, left as written because the gate is frozen:** it names the Buckler
  as #593 (in the UNREAD list and in R0e's notes) and the Blaze Lantern's drop as #595. The Lantern is #593 and the
  Buckler is #595.
- **Told to Ben, not answered:** any TNT, his own included, now damages a summon; hunger no longer drains fast in
  lava; a spear's jab through two bodies costs 2 (one a body), where he was first told "1 a hit"; players are told
  nothing when a fourth enchant is removed; gear in a chest keeps its old maximum and gray names until carried and
  re-minted; the Bone Whistle wolf's own leap at a mob is silent too.
- **SEAT PLACEHOLDERS, OPEN FOR BEN:** the five wave groups and every wave number but the 25%; the Endermen staying
  angry after a channel; the reward's tiers (legendary 2%, else an epic); every number of the Voidren Eye but its
  scale, and of the Skreel Spear; the Whisper's 40 damage and Voidpiercer's wording; the Buckler's look; repair's
  string (bows, crossbows, slingshots) and iron ingot (shears), its quarter rounded up, and every sentence the Anvil
  screen prints; the enchanting headers' lore, the hover's words, "Built into this accessory.", the right-click lines;
  an un-equipped enchant's Next line showing the level-up price; the new roll odds 40 / 42 / 18; what a broken tool may
  still do; Unbreaking not thinning vanilla's wear on a weapon; the hurt sound's rule (no throttle); every fire kill
  cooking, wet mobs included.
- **OPEN FOR BEN, never ruled:** survival PvP; a held reward is in memory only and is lost if its owner is offline
  when the server stops (saved player data, so his word first); a broken sword still breaks blocks, now for free; a
  Soul-Bonded summon ridden through lava pays twice.
- **OWED, for the next stack's base:** #589's same-world check before the target seam, and the test class that
  `MobTargets`' javadoc names for the target seam and that does not exist (its name is not written here:
  `GateFourthUpdateCommandTest` reads this document and refuses a test name that has no file); the stale "moves RAW" comment in `Keys.java` and the split
  sentence in `WeaponItems`; the stale `docs/PLAYTEST.md` line "Active on this item." (#608).
- **OWED, for the next gate's writer:** a `mount` step needs `hold: empty` before it (RF1, VE3); `SelfTestSnapshot`
  does not restore his quiver, so a row that shoots his own arrows leaves `"quiver"` moved in his saved profile, and
  the gate's list of what a run leaves moved must name it; `/rpg enchant show` refuses an accessory, so a `raw:`
  clause on one cannot be read that way; the selftest's `sneak` raises no `PlayerToggleSneakEvent`, so the Pounce has
  no driver.
- **OWED, carried from update 3 and still waiting for Ben:** `.claude/rules/gate-rows.md` lists `weaponLevelDamage` as
  a term of every weapon hit; `CLAUDE.md` says Java 25 while the dev server runs Java 26.
- **OWED:** #564, #566 and #567 (the seat's files, the CI rule, the helpers) are rebased onto this PR's branch.
- Ben's dev profile after this boot: `lifetimeXp` 712607; a new `"quiver": 9`; `mana` 100.0; his builds file
  unchanged (SHA-256 `094567d636065941...`). The world: difficulty "normal", `fall_damage` on, `spawn_mobs` off. A
  later gate's carried state predicts from these.
- Whether Ben's live server now runs `5f77add2` is not known to the seat: he updates it himself.
