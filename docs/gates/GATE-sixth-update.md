# GATE — THE SIXTH UPDATE: THE BURN POOL, SUMMON COPIES, SHATTER STEP, PURIFY, INSTANT BEAMS, UNBREAKABLE GEAR, MENDING, THE ENCHANTING SCREEN, ARMOUR'S POOLS, SOUL SIPHON, LOOTING AND CRITICAL, ARTIFACTS, THE BLAST FUNGUS ITEM (2026-12-20)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of update 6 (the seat's brief "G6", 2026-12-20). **Every prediction below was written before any boot.** No boot without
the seat's approval from origin and Ben's own "ready".

**Ben's words on it (word for word, to the seat, 2026-12-20):** asked "Is Update 6's content complete, so I can design its
gate, or is there more to add first?", *"That is it for this update"*.

**THE STACK** (each on the one below it): `master` `a2189441`; the notes PR #631 (`docs/fifth-update-notes`); the rules PR
#632 (`docs/number-change-rule`); then #633 to #648, 16 PRs in one line, whose top is #648 `u6/p-summon-copies`
(`c578ff73`); and this branch, **`gate/sixth-update`**, on it. None of the 16 has been booted.

**NOT ROWS, said first:**
- **#643** (Focused Beam's range 48 to 96; the Polished Scepter's range per level) is a pure number change. Ben, 2026-12-20:
  *"Skip gates for pure number changes"*. No row here binds anything of it.
- **#646's `PACK` WARNING for a server with no pack set** prints only on a NON-dev boot. This boot is a dev boot, so it is
  not read here (`ServerPackCheckTest` holds it).

**WHAT THIS BRANCH ADDS:** this document; its scenario `paper/src/main/resources/selftest/GATE-sixth-update.yml` and its
`index.yml` line; `GateSixthUpdateCommandTest` and `GateSixthUpdateNumbersTest`; the shared tests' counts (101 to 102
gates, 938 to 972 scenarios), and `GateFifthUpdateNumbersTest.r0_theSelftestCount`, which read the LIVE count and now reads
it at 972 across 102 (that gate's document keeps its own 938, as run); one dated block in `docs/PLAYTEST.md`. **No driver
and no probe is added** (the brief allowed two read-only probes; no row needed one). No other main source changes.

**GAME MODE: SURVIVAL THROUGHOUT.** No row is read in creative. The run refuses any other mode (`SelfTestGuard`, READ).
Every AUTO reading is a reading of the SERVER, never of the client.

**BEN'S TIME (an ESTIMATE from the scenario's own waits, `GateSixthUpdateNumbersTest.bensTime_theWaitsClock`, EXECUTED):**
`/rpg selftest sixth-update`: **The waits sum to 5853 ticks** (292.65 s; 5389 before amendment 1 of 2026-12-21, whose waits out of BP1's, BP4's, BP6's and SH3's pools added 464), by family:

| family | ticks |
|---|---|
| setup | 40 |
| BP | 1497 |
| FG | 102 |
| SC | 2355 |
| SH | 621 |
| PU | 556 |
| IB | 92 |
| UB | 310 |
| MD | 78 |
| EN | 150 |
| AR | 52 |

A non-wait step costs no tick, so the run itself is about 5 minutes; with his login, the typing, the one answer and the
row starts, **about 8.5 minutes of Ben's time** (the margin is an ESTIMATE; the waits are executed). Under the brief's 15
minutes. **SC is the largest family, and why:** the two copies of a Bone Whistle share ONE 400-tick cooldown (READ,
`bone_whistle.yml` `cooldown_ticks: 400`, and `the whistle's cooldown, 400, shared by the two copies`), no command clears a
cooldown alone, and every row stages itself, so SC1 to SC4 each wait it out once or twice.

**THE ASK: ONE, FG2,** while he holds the Blast Fungus, standing still at F. A `tell:` first: *"You are holding the Blast
Fungus now. Look at the item in your hand: a question about it comes next."* Then the question, word for word: **"Does the
item in your hand show the new Blast Fungus picture (not a black and purple cube, and not a plain chorus fruit)?"** (the
step is `ask: "1 3600 words Does the item in your hand show the new Blast Fungus picture (not a black and purple cube, and
not a plain chorus fruit)?"`, ending at the question mark: the `words` mode appends its own answer instruction). "Yes" is
the pass; one word answers it. Nothing else is asked of him. No row asks anything of his hands.

## THE ONE BOOT: ONE COMMAND

1. PART A, nobody online: R0.
2. **`/rpg selftest sixth-update`**, typed by Ben ALONE. Every row is AUTO, driven, staged by itself, on the pad.
3. Then `/stop`, and nothing else.

No frozen scenario is run by this boot, and none is edited.

## WHAT THE RUN LEAVES MOVED (READ, `SelfTestSnapshot`: none of these is saved or restored)

- **HIS SAVED DATA'S SHAPE, AND UPDATE 5'S JAR WILL REFUSE IT.** After this boot his dev profile is written at **schema 6**
  (`PlayerProfile.CURRENT_SCHEMA_VERSION`, 5 on master) and his builds file at **schema 4** (`PlayerBuild`, 1 on master).
  A server running update 5's jar that loads them refuses each, in these words (READ, `ProfileMigrations.migrate` and
  `BuildMigrations.migrate` at master): `Profile <his id> has schema version 6 but this server understands at most 5.
  Refusing to load it rather than silently discarding data.` and `Build <his id> has schema version 4 but this server
  understands at most 1. Refusing to load it rather than silently discarding data.` **So after this boot, the dev server
  must not go back to update 5's jar without restoring C6's backup first.** The migration itself is the stack's
  (`PlayerProfileMigrationTest`, `ShatterStepBuildMigrationTest`, `PurifyBuildMigrationTest`).
- **His food level and exhaustion** (only saturation is put back). Dashes and sword swings spend exhaustion.
- **His quiver** (not captured; no row here shoots a bow or a slingshot, so it should not move: INFERRED).
- **His vanilla statistics and advancements.** Player-credited kills (BP4, BP6, BP8's k8 by his bolts; EN6 by his sword)
  add to his vanilla kill statistics and may grant a vanilla advancement (a first zombie or wither-skeleton kill). The
  wither skeleton of BP3 is killed by `kill`, not by him. **Which advancement, if any, is UNCHECKED.**
- **The hidden `summon_item` id (#648)** is stamped only on the whistles and the Mini Golem Seeds the run gives itself, and
  those leave with the inventory's restore: none of HIS OWN items is cast with.
- **The `enchant_step` stamp (#639)** is written only on UB2's staged sword, which the restore takes away.
- **His cooldowns** are cleared at every row start and are not put back: whatever cooldowns he had before the run are gone
  after it (READ, `clear_state`).
- **No chat broadcast is expected:** no row levels him up (`rpg playerxp set` writes his Lifetime XP directly; MD1's orbs
  add 16 XP at level 13, under a level: INFERRED).
- His level and Lifetime XP, his vanilla XP bar, his armour, inventory, accessories, class and element, builds, mana,
  saturation, max-summons base, the trace switch, night, weather, difficulty, the three gamerules (`spawn_mobs`,
  `spawn_phantoms`, `fall_damage`) and UB3's one block: put back (READ, `SelfTestSnapshot`). His summons are removed at
  the run's end (`SelfTestRun.end`).

## UNREAD HERE, AND WHAT HOLDS EACH (the seat's G8)

Every test named here is a file at this head (`GateSixthUpdateCommandTest.everyTestTheGateNamesExists`). Where nothing
holds a claim, it says so.

- **#647, the burn pool:**
  - **BP7, a wet body.** "Wet" is `isInWater || isInRain` (READ, `ScorchDouseTest`'s subject); soaked is NOT wet. The only
    routes are water (the brief forbids a water source) or rain (rain wets him too). WHY: no route the brief allows. Held
    by `ScorchDouseTest` and `DouseWiringTest`.
  - **A chain's second and last links** (an Ignite blast killing a scorched body, which ignites again, to depth 4). WHY:
    staging four pre-wounded bodies inside each other's 4 blocks is a second scenario's worth of rows; the brief made it
    optional. Held by `IgniteTest` and `IgniteOnHitTest`.
  - **A burn on a player** (PvP). WHY: a hit on him. Held by `BurnPoolTest`.
  - **Wither's pool from a real wither-element hit** (40% of what the hit dealt; amendment 1, G). BP3 reads the pool's
    shape through the dev route's undeclared basis of 2.0 only. WHY: no wither-element weapon is staged. Held by
    `DotStatusTest` (a wither hit that dealt 80 puts 32 in the pool, five payments 40 apart), `BurnPoolTest` and
    `BurnPoolWiringTest`.
  - **A corpse ignites nothing** (#647's second commit). WHY: needs two fire hits in one tick. Held by `IgniteOnHitTest`.
- **#648, summon copies:** a copy dropped and picked up by another player; a copy in a chest; the first cast's item not
  flickering (a client's drawing). WHY: a second player; his hands; the client. Held by `SummonCopiesTest` and
  `SummonCopiesWiringTest`.
- **#644, Shatter Step:** **SH4, a teleport ending the trail.** WHY: the row would put him ON a live trail at the moment it
  should end; if the end failed he would stand in it (see SAFETY). Held by `TrailGuardTest` and `TrailPathTest`. The dash
  into a wall, and the dash at another player. WHY: a block wall beside a dash and a second player. Held by
  `ShatterStepWiringTest` and `ShatterStepOwnScoreTest`.
- **#645, Purify:** a party member healed; a stranger not healed; a world change mid-heal; a death mid-heal. WHY: a second
  player, a world change and a death. Held by `PurifyTest`, `PurifyWiringTest` and `PurifyEndsStatusTest`.
- **#642, instant beams:** a beam at 96 blocks (Focused Beam, #643's range) and where its particles stop. WHY: past the pad's
  box, and a client's drawing. Held by `InstantBeamTest` and `PaperContinueAtTest`.
- **#639, unbreakable gear:** the conversion at a LOGIN (this row drives it through `rpg refresh`, the same
  `EnchantConversionItems` call); an armour piece's reroll and refund. WHY: a relog. Held by `EnchantConversionStepTwoTest`,
  `EnchantConversionWiringTest`, `UnbreakableGearTest` and `UnbreakableMintTest`.
- **#641, Mending:** the elytra mended while gliding; a split across two damaged pieces. WHY: gliding, and a vanilla orb
  split the server decides. Held by `MendingTest`, `MendingContentTest` and `MendingWiringTest`.
- **#636, Looting:** the extra drops themselves (a roll), a villager kill's price change, a raid kill. WHY: a rare roll, and
  villagers and raids are not on the pad. Held by `LootingCriticalContentTest`, `CarriedVanillaLootingTest` and
  `VanillaLootingWiringSignatureTest`.
- **#634, Soul Siphon:** its 20% on a kill and its extra souls. WHY: a roll; bound in tests only. Held by `SoulSiphonTest`,
  `SoulSiphonServiceTest` and `SoulSiphonContentTest`.
- **#633, the enchanting screen:** the grey colour of the empty screen's four header panes. `dump: menu` skips a nameless
  glass pane (READ, the dump's own filter), so the empty screen's headers write NO line: their ABSENCE is read (EN1), their
  colour is not. WHY: no instrument. Held by `EnchantMenuLayoutTest` and `EnchantScreenWiringTest`.
- **#640, Kinetic removed:** **KN1, the reset of a Kinetic player and its notice.** WHY: the reset runs on a profile
  migration at a JOIN, and the only staging is his profile file under `run/`, which the brief forbids. Held by
  `KineticElementResetTest` and `ElementResetNoticeTest`.
- **#637, the Blast Fungus item:** a right click on a block's face (no block placed). WHY: no driver clicks a block face
  (`use:` is a click into the air). FG1 reads the throw and the held item; FG2 asks what he sees. Held by
  `BlastFungusContentTest` and `BlastFungusRemintTest`.
- **#638, Artifacts:** an accessory refused from the WRONG kind of slot (an Accessory into the Artifact slot) by his own
  click in the screen. WHY: his hands (the stage step writes the store, not the screen). Held by `AccessorySlotsTest` and
  `ArtifactSlotWordsTest`.
- **#646, the tidy:** nothing a server alone shows, beyond the R0 lines.

## FROZEN ROWS THIS STACK MAKES STALE (listed, NOT edited)

Found by search at this head, each pattern with a positive control (the brief's G8). Each frozen row below predicts a
number, a line or a word this stack moved; **re-running it as written would fail on the prediction, not the game.**

- **#647, the burn pool** (Scorch's capped five-percent burn and the flat 6 Ignite became a pool and a floor):
  every gate quoting `cap=` on a `DOTTICK`: GATE-blaze-lantern, GATE-breacher-rework, GATE-enchant-columns,
  GATE-focused-beam, GATE-living-lantern (LL9), GATE-mage-guaranteed (its Mana Burn rows), GATE-paper-26.3, GATE-smolder
  (WA6 and its burn rows), GATE-smolder-2, GATE-tools (BL3RAR), GATE-wither-rot (WR2, WR3), GATE-wither-status (WS1,
  WS2b) and GATE-withered-shortbow (WB3, WB4b); GATE-solar-flare; GATE-ignite's flat blast.
- **#642, instant beams:** the eight beam documents that predict a ray's delay: GATE-focused-beam, GATE-lapis-staff,
  GATE-boltor, GATE-locust, GATE-volley, GATE-knell-beam, GATE-cursed-emerald, GATE-beam-gap; and GATE-dragon-blink BC2A
  and BC2B and GATE-dragon-shot SH4R2.
- **#648, summon copies:** every row quoting a whole `SUMMON` line (they now end with `item=`): GATE-summoner,
  GATE-mini-golem, GATE-blaze-lantern, GATE-rideable-wolf, GATE-wolf-enchants, GATE-summon-enchants, GATE-third-update,
  GATE-fourth-update, GATE-fifth-update and the others the search lists (18 documents, two scenarios).
- **#639, unbreakable gear:** every row reading a weapon's or an armour piece's wear, or Unbreaking on a weapon
  (GATE-durability rows of GATE-tools, GATE-armor-sets, GATE-fourth-update DU rows, GATE-unique-enchant-slot and others).
- **#645, Purify:** Solar Grenade and Lingering Sun (GATE-build-aspects, GATE-recovery-chronos CH1 and CH5,
  GATE-third-update), and Solar Lance as a Fire Mage ability.
- **#644, Shatter Step:** Ember Step's fire and Cinder Wake (GATE-build-fragments, GATE-build-screen, GATE-melee-cell,
  GATE-scorch-slice-1, GATE-dragon-blink).
- **#640, Kinetic removed:** every row reading a Kinetic build or the seven class elements.
- **#638, Artifacts:** a class accessory's footer or its class gate ("inactive"): GATE-accessories-a, GATE-accessories-b,
  GATE-blink-tome BT10, GATE-healing-tome HT6, GATE-tomes, GATE-held-target and the others the search lists.
- **#633, the enchanting screen:** the dye headers (GATE-unique-enchant-slot, GATE-fourth-update).
- **#637, the Blast Fungus:** the item as a red mushroom (GATE-blast-fungus, GATE-blink-tome).
- **#635, armour's pools:** Chronos and Expanded Quiver on armour (GATE-recovery-chronos, GATE-expanded-quiver and the
  others the search lists).
- **The main `Loaded …` line** of every earlier gate (32 abilities, 54 enchants, 24 pools, 9 fragments, 6 aspects now).

## THE CLOCK (READ)

- Every wait is a real wait on his own scheduler; a row's ticks are the file's own waits
  (`GateSolarDivergenceNumbersTest.clock`). **A non-wait step costs no server tick** (READ, `SelfTestRun.advance`).
- **The clauses that bind ticks** are the burn's spacing (20 for Scorch, 40 for Wither, read from the lines' own `tick=`),
  Ignite's 20 (`Ignite.DELAY_TICKS`, EXECUTED), and IB's `waited=0`. Every other tick a line carries is REPORTED.
- **A stone press resolves one tick late** (READ, the build stone's input): the `COOLDOWN` and `MANA` lines are at S+1, the
  dash at S+2. Every mana read after a stone press waits 3.

## WHAT BEN TYPES

**PART A needs nothing from Ben, and he is not online for it.** Then, after "R0 PASSED": **he logs in and types `/rpg
selftest sixth-update`.** A line tells him to keep his hands off and that one question will come while he holds the Blast
Fungus. The rows change his level and class, open the Build screen and pick his abilities, give him whistles, staves, a
Boltor, swords, a pickaxe, armour and accessories, summon wolves and a golem of his, dash him east across the pad, put one
stone block beside him and take it down, and open the enchanting table. A last line says the gate is done. Then `/stop`.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

C1. The seat's approval of this gate from origin; Ben's own "ready".
C2. **The heads:** `git ls-remote --heads origin` for `u6/p-summon-copies` and `gate/sixth-update`, each EQUAL to what the
    seat diffed; CI green on each head by its head commit. `git status --porcelain` prints nothing; `git rev-parse HEAD`
    equals `gate/sixth-update`'s.
C3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
C4. **No JVM:** the `java.exe` count is 0 (a killed dev server leaves two `java.exe` holding the jar); `tail` 0.
C5. **The baseline log** copied before the boot rotates it, sizes equal, its `[Rpg] Build:` line quoted.
C6. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-sixth-update`, with file and copy counts; his profile file's SHA-256, its
    `schemaVersion` (5 before) and `lifetimeXp`, read again after. **This backup is the only way back to update 5's jar**
    (WHAT THE RUN LEAVES MOVED).
C7. **The world's saved difficulty, time and weather, before and after.** The world's own saved difficulty wins over
    `server.properties` (it read PEACEFUL once and voided two runs); read it and, if it is peaceful, set it before the run.
    The setup sets difficulty normal, night and clear, and the snapshot puts each back. **And the `fall_damage` gamerule,
    before and after:** the setup sets `gamerule fall_damage false` (the safety belt under every dash), and the snapshot
    saves and restores it (READ).
C8. **THE CONTENT IS MADE THE JAR'S: the boot command is `./scripts/dev-server.sh --refresh-content`.** READ, the script:
    it deletes `run/plugins/Rpg/content` only, so the plugin copies every content file fresh from the jar; players, config
    and the world are kept. **WHAT A BOOT WITHOUT IT WOULD PRINT, from a data folder that still holds this stack's old
    files** (the dev server keeps old content files, and `saveResource` never overwrites one):
    - **the old `statuses/scorch.yml` and `statuses/withering.yml`** (no `share`, no `duration_ticks`, no `ignite:`): they
      load SILENTLY on the defaults (a missing key takes core's default, READ, `StatusLoader`), and the defaults are the
      shipped values, so no line can tell them apart. **Only the data folder's copy can:** `grep -n share:` on each must
      read `0.30` and `0.40`.
    - **a leftover Kinetic build or ability file** (`builds/*_kinetic.yml`, `abilities/placeholder_*_kinetic.yml`) and
      **`abilities/solar_grenade.yml`, `aspects/lingering_sun.yml`, `abilities/ember_step.yml`**: each loads, so the main
      line's counts read HIGHER than R0e's (more abilities, pools, aspects), or a file is refused with a WARN naming it
      (a Kinetic build under a class that no longer has the element). Either is a stale folder.
    - **an old accessory file with `slot: class` or `slot: universal`**: refused with a `Skipping malformed` line (the
      slot kinds are `artifact` and `accessory` now, READ, `AccessoryLoader`), and the main line's `10 accessories` reads
      fewer.
    - **the old `weapons/blast_fungus.yml`**: it loads as a placeable red mushroom (`material: red_mushroom`), so FG1's
      `dump: held` would read `RED_MUSHROOM`, and FG2's answer would be no.
    **Any of those on THIS boot is a stale folder, not a defect: STOP, re-run with `--refresh-content`.**
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed
    jar's mtime NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line. **The
    server's `Done` line is read only in that `latest.log`, the one whose first line is newer than the deployed jar.**
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read**; his first `joined the game` time beside it.
C12. **His level, class, element, fragments, Aspects, XP and every gear score are the scenario's, never asked of him:**
    `/enchanting` needs 10; the setup stages 13 (then 40 ticks) and every row that prices or gates by his level stages its
    own; the snapshot puts his own back.
C13. Ben types the one command.
C14. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the
    feeder stopped and counted (step 9a). His profile and the world read again against the backup; every field that moved
    is named. **EXPECTED TO MOVE, named, not findings:** `lastSeenEpochMillis`, `mana`, `health`, `schemaVersion` 5 to 6,
    his builds file's schema 1 to 4; and, in the world's player data, his food level and exhaustion, his vanilla
    statistics, and any vanilla advancement the run granted (WHAT THE RUN LEAVES MOVED).
C15. **THE WHOLE-RUN CLAUSE, read from the log after `/stop`, over every line from `SELFTEST sixth-update setup START` to the
    run's last line** (#623's three lines that name the regeneration bug's trigger; their shapes READ, `RegenLines`):
    - **0** lines matching `LOOP stopped name=.* dead=false` (`LOOP stopped name=%s player=%s dead=%b valid=%b health=%.3f
      mode=%s world=%s tick=%d`);
    - **0** lines beginning `REGEN untracked player=` (`REGEN untracked player=%s health=%.3f mode=%s world=%s tick=%d`);
    - **0** lines beginning `REGEN unpaid player=` (`REGEN unpaid player=%s tracks=%b rate=%.3f current=%.3f max=%.3f
      saturated=%b tick=%d`).
    - **THE POSITIVE CONTROL for the search:** the same search, run for `SELFTEST sixth-update ` and `START`, must find
      exactly 35 lines (the setup and the 34 rows). A search that finds fewer is blind, and the three absences are VOID.

## PART A — THE DEV BOOT, NOBODY ONLINE. IF ANY R0 FAILS, STOP

- **R0c:** `[Rpg] Build: <sha>`, `gate/sixth-update`'s head, shortened, and the tree it was built from named. Not `-dirty`,
  not `unknown`. **Not predictable before the commit that carries this line; read against C2.**
- **R0d, THE JAR'S BYTES** (`unzip -p` of the DEPLOYED jar, piped to `sha256sum`, beside the checked-out or built file),
  **PREDICTED EQUAL** in each pair: `selftest/GATE-sixth-update.yml`; and, beside `paper/target/classes` or
  `core/target/classes`, the classes this stack adds or reshapes that the scan reads, one for each the seat named:
  `io/github/butterflysmp/rpg/core/combat/BurnPool.class` (#647),
  `io/github/butterflysmp/rpg/paper/summon/SummonItemIds.class` (#648),
  `io/github/butterflysmp/rpg/core/ability/effect/Purification$Regimens.class` (#645),
  `io/github/butterflysmp/rpg/core/ability/effect/TrailPath.class` and
  `io/github/butterflysmp/rpg/core/ability/effect/OwnScoreUse.class` (#644),
  `io/github/butterflysmp/rpg/core/enchant/EnchantConversion.class` (step 2, #639; its private `stepTwo`) and
  `io/github/butterflysmp/rpg/paper/weapon/EnchantConversionItems.class`,
  `io/github/butterflysmp/rpg/core/enchant/Mending.class` (#641), and
  `io/github/butterflysmp/rpg/paper/adapter/PaperCombatWorld.class`, which holds `continueAt`, the member only #642 has
  (declared in `io/github/butterflysmp/rpg/core/combat/CombatWorld.class`). **The class paths are READ from the source
  tree's package lines at this head; a path the jar does not hold is an R0 failure, not a renamed class.**
- **R0e, THE CONTENT LINES, ON A DEV BOOT.** Each line below, `[Rpg] ` and the timestamp stripped, **EQUAL** to what the
  boot prints, each once. The first is the PACK line (R0g, `GateSixthUpdateNumbersTest.r0_thePackLine`); the next ten were
  printed by the dev-on walk (`GateSecondUpdateNumbersTest.devOnLoadedLines`), run by
  `GateSixthUpdateNumbersTest.r0_theDevLoadedLines_atThisHead`; the durability, repair and world-drop lines by the shipped
  loaders on the shipped files, `r0_theDurabilityRepairAndWorldDropLines`. Copied from the executed output, not retyped:
  `PACK file=pack/rpg-pack.zip sha1=66ad5c7350423898a116248d98333e78a4ff758a bytes=32864`
  `Loaded 4 summon(s)`
  `Loaded 8 ammo type(s) covering 23 item(s)`
  `Loaded enchant candidates: 3 at 40.00% (truly 40.000%), 2 at 70.00% (truly 42.000%), 1 at 100.00% (truly 18.000%)`
  `Loaded loot 'cascade': default exotic 1.00% (truly 1.000%), legendary 3.00% (truly 2.970%), epic 8.00% (truly 7.682%), rare 12.00% (truly 10.602%), uncommon 20.00% (truly 15.549%), common 40.00% (truly 24.879%), nothing truly 37.318%; 2 sources [dragon_fight, dev_example_not_a_drop]`
  `Loaded fight 'dragon': border 48.0, mage ring 12.0, v_fast 3.80, v_slow 0.60, e_kill 1.00, 10 crystals every 240 ticks, a strike every 40 ticks from 20.0; ring dust (170,0,255) size 1.60 every 1.00 blocks at [0.2, 1.7, 3.2, 4.7, 6.2, 7.7], row shift 0.25, turn 1.00/s alternating, every 4 ticks; mage 'dark_mage' refused item.shield.block, landing lightning on; crystals at 40.0, 12.0 up, lit block.beacon.power_select; participants within 128.0; arena at (0, 0) floor y 64, disc 56 x 3, 10 pillars 3 wide on 40.0 to +12, time 18000, entry (0.0, 0.0), environment end, all down 5 s; dragon 'ender_dragon' Mages below [0.8, 0.6, 0.4, 0.2], win return 200 ticks, bar purple, bite 80.0, wing 40.0, breath 30.0/s, one contact hit per 20 ticks; revive within 1.50 blocks for 3 s at 0.50 of max, no limit, label '{player} is down: sneak on them for {seconds} seconds to revive'; waves from first_slow_close at GS 100: 5 groups [scouts 2/5, bells 2/4, wall 4/4, riders 2/5, host 5/7] (counting/all), the next at 0.25 left, at most 24 alive, 40 ticks apart, within 40.0 blocks; fodder enderman, 1 every 100 ticks, at most 12 alive; reward from 'dragon_fight'`
  `Loaded world damage: void takes 0.10 of a player's maximum health per void tick, defence bypassed; mobs unchanged`
  `Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in hand`
  `Loaded spear charge: one full-bar jab at 6.00 blocks a second of closing speed, never more than 3.00 jabs; one jab on a part of a multi-part body`
  `Loaded smithing: 10 upgrades [diamond_sword + netherite_upgrade_smithing_template + netherite_ingot -> netherite_sword, diamond_spear + netherite_upgrade_smithing_template + netherite_ingot -> netherite_spear, diamond_pickaxe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_pickaxe, diamond_axe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_axe, diamond_shovel + netherite_upgrade_smithing_template + netherite_ingot -> netherite_shovel, diamond_hoe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_hoe, diamond_helmet + netherite_upgrade_smithing_template + netherite_ingot -> netherite_helmet, diamond_chestplate + netherite_upgrade_smithing_template + netherite_ingot -> netherite_chestplate, diamond_leggings + netherite_upgrade_smithing_template + netherite_ingot -> netherite_leggings, diamond_boots + netherite_upgrade_smithing_template + netherite_ingot -> netherite_boots]`
  `Loaded 32 abilities, 76 visuals, 5 statuses, 7 elements, 54 enchants, 24 pools, 9 fragments, 6 aspects, 44 weapons, 2 shields, 37 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`
  `Loaded durability: common 596 uncommon 988 rare 1365 epic 2051 legendary 3862 exotic 5680`
  `Loaded repair: 9 families, 6 items, 24 materials`
  `Loaded world drops 'drops': 16 rules for 16 sources [barter, chest:bastion_bridge, chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure, chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply, chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:blaze, mob_death:piglin_brute, mob_death:skeleton]`
  What the seat named, in them, against the last gate's main line (`Loaded 35 abilities, … 50 enchants, 28 pools, 8
  fragments, 7 aspects, …`): **54 enchants** (four added: `soul_siphon` #634, `looting` and `critical` #636, `mending`
  #641); **32 abilities** (35, less Kinetic's three placeholders #640, less `solar_grenade` and `ember_step`, plus `purify`
  #645 and `shatter_step` #644); **24 pools** (28, less Kinetic's four #640); **9 fragments** (plus `fragment_ember_step`
  #644); **6 aspects** (plus `second_step` #644, less `lingering_sun` and Cinder Wake's #645, #644); **5 statuses** (scorch and
  withering with their new keys, `share 0.30, 120 ticks, 6 payments 20 apart` and `share 0.40, 200 ticks, 5 payments 40
  apart`, `immune: wither_skeleton, wither`; Ignite's `radius 4.0` and `min_health_share 0.10`:
  `GateSixthUpdateNumbersTest.bp_theShippedStatuses_andTheBodies`, EXECUTED); **10 accessories** (the same ten, now three
  Artifacts and seven Accessories by their `slot:`, #638); the **PACK line** moved by #637 (Ben's Blast Fungus picture).
  **0 `Skipping malformed` lines.**
- **R0g, THE PACK:** `[Rpg] ` then the PACK line above. `[Rpg] PACK server=none required=false hash=absent`; 0 `[Rpg]`
  WARNING lines beginning `PACK` (#646's warning is a non-dev boot's).
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 972 scenarios across 102 gates [melee-cell, …,
  fifth-update, sixth-update]`: 938 across 101 before it, plus this gate's 34 rows (its setup is not a scenario;
  `GateSixthUpdateNumbersTest.r0_theSelftestCount`, EXECUTED).
- **R0i, NAMED ABSENCES, before his join:** **0** lines matching `WARN]|Refusing|Skipping|SEVERE`; **0** `[Rpg]` WARN;
  **0** stack traces naming our package; **0** `DRIVE`, `SUMMON`, `BURN`, `IGNITE`, `PURIFY` lines. **`Refusing` is new in
  this stack** (#647's per-key fallback), so its absence carries a POSITIVE CONTROL: the same search, run on the line the
  loader writes for a bad key, must find it. EXECUTED on a scratch `scorch.yml` with `share: -1`
  (`GateSixthUpdateNumbersTest.r0_theRefusingSearchsControl`): `Refusing scorch.yml 'share': it must be a finite number
  above 0, was -1; using the default 0.3 instead.` The booter runs the boot's search on that line, pasted into a scratch
  file, and reads 1 hit before reading the boot's 0. **The absences otherwise are a prediction no test executes.**
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT**: every command of the table below, in its order,
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (169 console lines between the
  brackets, 171 in all). **PREDICTED:** 2 `[Server]` lines; **exactly 1 parse reply** after `Done`, the control's
  (`Expected double`); **0** of our rows a parse error (their replies REPORTED: each of ours that needs a player answers
  `Players only.` or its like). **A parse error on any form is an R0 failure: STOP.**
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (168), AND HOW EACH IS CHECKED

`GateSixthUpdateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the count and every row. A
row marked **NEW TO ANY BOOT** is sent by no other scenario file at this head (by exact text).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `build` | `build` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 2 | `damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 4 minecraft:fall` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 4 minecraft:fall` |
| 3 | `effect clear @s minecraft:slowness` | `execute if entity @s run effect clear @s minecraft:slowness` — **NEW TO ANY BOOT** |
| 4 | `effect give @s minecraft:slowness 60 0 true` | `execute if entity @s run effect give @s minecraft:slowness 60 0 true` — **NEW TO ANY BOOT** |
| 5 | `enchanting` | `enchanting` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 6 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 7 | `execute align xz positioned ~0.5 ~ ~9.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~9.5 run tp @s ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 8 | `execute align xz positioned ~18.5 ~ ~1.5 run tp @e[tag=e2b,distance=..24,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~18.5 ~ ~1.5 run tp @e[tag=e2b,distance=..24,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 9 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=l6,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=l6,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 10 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=u1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=u1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 11 | `execute align xz positioned ~3.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~3.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 12 | `execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=r1,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=r1,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 13 | `execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=r2,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=r2,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 14 | `execute align xz positioned ~5.5 ~ ~2.5 run tp @e[tag=z2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~5.5 ~ ~2.5 run tp @e[tag=z2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 15 | `execute align xz positioned ~6.5 ~ ~-4.5 run tp @e[tag=f4,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~-4.5 run tp @e[tag=f4,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 16 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=d5,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=d5,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 17 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=i3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=i3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 18 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=k6,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=k6,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 19 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=k8,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=k8,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 20 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=s4,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=s4,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 21 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=t3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=t3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 22 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=t5,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=t5,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 23 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=v1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=v1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 24 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=v2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=v2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 25 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=v8,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=v8,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 26 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=w3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=w3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 27 | `execute align xz positioned ~6.5 ~ ~1.5 run tp @e[tag=e1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~1.5 run tp @e[tag=e1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 28 | `execute align xz positioned ~6.5 ~ ~1.5 run tp @e[tag=e2a,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~1.5 run tp @e[tag=e2a,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 29 | `execute align xz positioned ~6.5 ~ ~1.5 run tp @e[tag=e3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~1.5 run tp @e[tag=e3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 30 | `execute align xz positioned ~6.5 ~ ~2.5 run tp @e[tag=n4,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~2.5 run tp @e[tag=n4,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 31 | `execute align xz positioned ~6.5 ~ ~2.5 run tp @e[tag=nb6,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~2.5 run tp @e[tag=nb6,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 32 | `execute align xz positioned ~6.5 ~ ~3.5 run tp @e[tag=o3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~3.5 run tp @e[tag=o3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 33 | `execute align xz positioned ~8.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~8.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 34 | `execute positioned ~-1 ~-1 ~-3 run kill @e[type=minecraft:item,dx=10,dy=4,dz=6]` | `execute if entity @s run execute positioned ~-1 ~-1 ~-3 run kill @e[type=minecraft:item,dx=10,dy=4,dz=6]` |
| 35 | `gamerule fall_damage false` | `execute if entity @s run gamerule fall_damage false` |
| 36 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 37 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 38 | `item replace entity @s armor.chest from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.chest from entity @s weapon.mainhand` |
| 39 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 40 | `item replace entity @s armor.feet from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.feet from entity @s weapon.mainhand` |
| 41 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 42 | `item replace entity @s armor.head from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.head from entity @s weapon.mainhand` |
| 43 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 44 | `item replace entity @s armor.legs from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.legs from entity @s weapon.mainhand` |
| 45 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 46 | `item replace entity @s hotbar.0 with minecraft:air` | `execute if entity @s run item replace entity @s hotbar.0 with minecraft:air` — **NEW TO ANY BOOT** |
| 47 | `item replace entity @s hotbar.1 with minecraft:air` | `execute if entity @s run item replace entity @s hotbar.1 with minecraft:air` |
| 48 | `item replace entity @s inventory.0 from entity @s hotbar.0` | `execute if entity @s run item replace entity @s inventory.0 from entity @s hotbar.0` — **NEW TO ANY BOOT** |
| 49 | `item replace entity @s inventory.1 from entity @s hotbar.1` | `execute if entity @s run item replace entity @s inventory.1 from entity @s hotbar.1` — **NEW TO ANY BOOT** |
| 50 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 51 | `item replace entity @s weapon.mainhand with minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword","rpg:enchant_rolled":1b,"rpg:enchant_data":"v1;:-1;:-1;sharpness=1,unbreaking=2:1;:-1"}},damage=100]` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:iron_sword[custom_data={PublicBukkitValues:{"rpg:weapon_id":"iron_sword","rpg:enchant_rolled":1b,"rpg:enchant_data":"v1;:-1;:-1;sharpness=1,unbreaking=2:1;:-1"}},damage=100]` — **NEW TO ANY BOOT** |
| 52 | `item replace entity @s weapon.offhand from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s weapon.offhand from entity @s weapon.mainhand` |
| 53 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 54 | `kill @e[tag=d5,distance=..16]` | `execute if entity @s run kill @e[tag=d5,distance=..16]` — **NEW TO ANY BOOT** |
| 55 | `kill @e[tag=e1,distance=..32]` | `execute if entity @s run kill @e[tag=e1,distance=..32]` — **NEW TO ANY BOOT** |
| 56 | `kill @e[tag=e2a,distance=..48]` | `execute if entity @s run kill @e[tag=e2a,distance=..48]` — **NEW TO ANY BOOT** |
| 57 | `kill @e[tag=e2b,distance=..48]` | `execute if entity @s run kill @e[tag=e2b,distance=..48]` — **NEW TO ANY BOOT** |
| 58 | `kill @e[tag=e3,distance=..48]` | `execute if entity @s run kill @e[tag=e3,distance=..48]` — **NEW TO ANY BOOT** |
| 59 | `kill @e[tag=f4,distance=..16]` | `execute if entity @s run kill @e[tag=f4,distance=..16]` — **NEW TO ANY BOOT** |
| 60 | `kill @e[tag=i3,distance=..16]` | `execute if entity @s run kill @e[tag=i3,distance=..16]` — **NEW TO ANY BOOT** |
| 61 | `kill @e[tag=k6,distance=..16]` | `execute if entity @s run kill @e[tag=k6,distance=..16]` — **NEW TO ANY BOOT** |
| 62 | `kill @e[tag=k8,distance=..16]` | `execute if entity @s run kill @e[tag=k8,distance=..16]` — **NEW TO ANY BOOT** |
| 63 | `kill @e[tag=l6,distance=..16]` | `execute if entity @s run kill @e[tag=l6,distance=..16]` — **NEW TO ANY BOOT** |
| 64 | `kill @e[tag=n4,distance=..16]` | `execute if entity @s run kill @e[tag=n4,distance=..16]` — **NEW TO ANY BOOT** |
| 65 | `kill @e[tag=nb6,distance=..16]` | `execute if entity @s run kill @e[tag=nb6,distance=..16]` — **NEW TO ANY BOOT** |
| 66 | `kill @e[tag=o3,distance=..48]` | `execute if entity @s run kill @e[tag=o3,distance=..48]` — **NEW TO ANY BOOT** |
| 67 | `kill @e[tag=r1,distance=..48]` | `execute if entity @s run kill @e[tag=r1,distance=..48]` — **NEW TO ANY BOOT** |
| 68 | `kill @e[tag=r2,distance=..48]` | `execute if entity @s run kill @e[tag=r2,distance=..48]` — **NEW TO ANY BOOT** |
| 69 | `kill @e[tag=s4,distance=..16]` | `execute if entity @s run kill @e[tag=s4,distance=..16]` |
| 70 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 71 | `kill @e[tag=t3,distance=..16]` | `execute if entity @s run kill @e[tag=t3,distance=..16]` — **NEW TO ANY BOOT** |
| 72 | `kill @e[tag=t5,distance=..16]` | `execute if entity @s run kill @e[tag=t5,distance=..16]` — **NEW TO ANY BOOT** |
| 73 | `kill @e[tag=u1,distance=..16]` | `execute if entity @s run kill @e[tag=u1,distance=..16]` — **NEW TO ANY BOOT** |
| 74 | `kill @e[tag=v1,distance=..16]` | `execute if entity @s run kill @e[tag=v1,distance=..16]` — **NEW TO ANY BOOT** |
| 75 | `kill @e[tag=v2,distance=..16]` | `execute if entity @s run kill @e[tag=v2,distance=..16]` — **NEW TO ANY BOOT** |
| 76 | `kill @e[tag=v8,distance=..16]` | `execute if entity @s run kill @e[tag=v8,distance=..16]` — **NEW TO ANY BOOT** |
| 77 | `kill @e[tag=w3,distance=..16]` | `execute if entity @s run kill @e[tag=w3,distance=..16]` — **NEW TO ANY BOOT** |
| 78 | `kill @e[tag=z2,distance=..16]` | `execute if entity @s run kill @e[tag=z2,distance=..16]` — **NEW TO ANY BOOT** |
| 79 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 80 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 81 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 82 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 83 | `p leave` | `p leave` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 84 | `rotate @s -90 0` | `execute if entity @s run rotate @s -90 0` |
| 85 | `rpg apply withering 200 1` | `rpg apply withering 200 1` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 86 | `rpg critchance -1` | `rpg critchance -1` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 87 | `rpg durability damage 1` | `rpg durability damage 1` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 88 | `rpg durability set 0` | `rpg durability set 0` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 89 | `rpg durability set 30` | `rpg durability set 30` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 90 | `rpg enchant active 0 0` | `rpg enchant active 0 0` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 91 | `rpg enchant active 1 0` | `rpg enchant active 1 0` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 92 | `rpg enchant candidate 0 critical` | `rpg enchant candidate 0 critical` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 93 | `rpg enchant candidate 0 large_sparks` | `rpg enchant candidate 0 large_sparks` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 94 | `rpg enchant candidate 0 looting` | `rpg enchant candidate 0 looting` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 95 | `rpg enchant candidate 0 mending` | `rpg enchant candidate 0 mending` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 96 | `rpg enchant candidate 1 mana_burn` | `rpg enchant candidate 1 mana_burn` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 97 | `rpg enchant clear` | `rpg enchant clear` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 98 | `rpg enchant level 0 0 2` | `rpg enchant level 0 0 2` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 99 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 100 | `rpg enchant level 1 0 2` | `rpg enchant level 1 0 2` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 101 | `rpg enchant pool` | `rpg enchant pool` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 102 | `rpg enchant rollstats 100` | `rpg enchant rollstats 100` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 103 | `rpg enchant show` | `rpg enchant show` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 104 | `rpg gearscore set 100` | `rpg gearscore set 100` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 105 | `rpg give blast_fungus` | `rpg give blast_fungus` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 106 | `rpg give boltor` | `rpg give boltor` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 107 | `rpg give bone_whistle` | `rpg give bone_whistle` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 108 | `rpg give brawlers_gauntlet` | `rpg give brawlers_gauntlet` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 109 | `rpg give copper_boots` | `rpg give copper_boots` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 110 | `rpg give copper_chestplate` | `rpg give copper_chestplate` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 111 | `rpg give copper_helmet` | `rpg give copper_helmet` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 112 | `rpg give copper_leggings` | `rpg give copper_leggings` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 113 | `rpg give flint_staff` | `rpg give flint_staff` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 114 | `rpg give healing_tome` | `rpg give healing_tome` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 115 | `rpg give iron_chestplate` | `rpg give iron_chestplate` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 116 | `rpg give iron_leggings` | `rpg give iron_leggings` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 117 | `rpg give iron_pickaxe` | `rpg give iron_pickaxe` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 118 | `rpg give iron_sword` | `rpg give iron_sword` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 119 | `rpg give lapis_staff` | `rpg give lapis_staff` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 120 | `rpg give mana_necklace` | `rpg give mana_necklace` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 121 | `rpg give mini_golem_seeds` | `rpg give mini_golem_seeds` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 122 | `rpg give revenant_repeater` | `rpg give revenant_repeater` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 123 | `rpg heal 1000000` | `rpg heal 1000000` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 124 | `rpg mana refill` | `rpg mana refill` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 125 | `rpg maxsummons` | `rpg maxsummons` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 126 | `rpg maxsummons reset` | `rpg maxsummons reset` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 127 | `rpg playerxp add @s 0 xp` | `rpg playerxp add @s 0 xp` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 128 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 129 | `rpg playerxp set @s 13 levels` | `rpg playerxp set @s 13 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 130 | `rpg refresh` | `rpg refresh` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 131 | `rpg rounds 8` | `rpg rounds 8` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 132 | `rpg stats` | `rpg stats` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 133 | `setblock ~2 ~ ~ minecraft:air` | `execute if entity @s run setblock ~2 ~ ~ minecraft:air` — **NEW TO ANY BOOT** |
| 134 | `setblock ~2 ~ ~ minecraft:stone` | `execute if entity @s run setblock ~2 ~ ~ minecraft:stone` — **NEW TO ANY BOOT** |
| 135 | `summon experience_orb ~ ~ ~ {Value:4,NoAI:1b}` | `execute if entity @s run summon experience_orb ~ ~ ~ {Value:4,NoAI:1b}` — **NEW TO ANY BOOT** |
| 136 | `summon experience_orb ~ ~ ~ {Value:5,NoAI:1b}` | `execute if entity @s run summon experience_orb ~ ~ ~ {Value:5,NoAI:1b}` — **NEW TO ANY BOOT** |
| 137 | `summon experience_orb ~ ~ ~ {Value:7,NoAI:1b}` | `execute if entity @s run summon experience_orb ~ ~ ~ {Value:7,NoAI:1b}` — **NEW TO ANY BOOT** |
| 138 | `summon wither_skeleton ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["i3","selftest"]}` | `execute if entity @s run summon wither_skeleton ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["i3","selftest"]}` — **NEW TO ANY BOOT** |
| 139 | `summon zombie ~18 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e2b","selftest"],attributes:[{id:"minecraft:max_health",base:1001.0}],Health:1001.0f}` | `execute if entity @s run summon zombie ~18 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e2b","selftest"],attributes:[{id:"minecraft:max_health",base:1001.0}],Health:1001.0f}` — **NEW TO ANY BOOT** |
| 140 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["l6","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["l6","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` — **NEW TO ANY BOOT** |
| 141 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["u1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["u1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 142 | `summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 143 | `summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 144 | `summon zombie ~5 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~5 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 145 | `summon zombie ~6 ~ ~-5 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["f4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~6 ~ ~-5 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["f4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 146 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["d5","selftest"],attributes:[{id:"minecraft:max_health",base:4.75}],Health:4.75f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["d5","selftest"],attributes:[{id:"minecraft:max_health",base:4.75}],Health:4.75f}` — **NEW TO ANY BOOT** |
| 147 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k6","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k6","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` — **NEW TO ANY BOOT** |
| 148 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k8","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k8","selftest"],attributes:[{id:"minecraft:max_health",base:2.0}],Health:2.0f}` — **NEW TO ANY BOOT** |
| 149 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["s4","selftest"],attributes:[{id:"minecraft:max_health",base:7.0}],Health:7.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["s4","selftest"],attributes:[{id:"minecraft:max_health",base:7.0}],Health:7.0f}` — **NEW TO ANY BOOT** |
| 150 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["t3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["t3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 151 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["t5","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["t5","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 152 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 153 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 154 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v8","selftest"],attributes:[{id:"minecraft:max_health",base:20.0}],Health:20.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v8","selftest"],attributes:[{id:"minecraft:max_health",base:20.0}],Health:20.0f}` — **NEW TO ANY BOOT** |
| 155 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["w3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 156 | `summon zombie ~6 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 157 | `summon zombie ~6 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e2a","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e2a","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 158 | `summon zombie ~6 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 159 | `summon zombie ~6 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["n4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~6 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["n4","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 160 | `summon zombie ~6 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["nb6","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~6 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["nb6","selftest"],attributes:[{id:"minecraft:max_health",base:200.0}],Health:200.0f}` — **NEW TO ANY BOOT** |
| 161 | `summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["o3","selftest"],attributes:[{id:"minecraft:max_health",base:1001.0}],Health:1001.0f}` | `execute if entity @s run summon zombie ~6 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["o3","selftest"],attributes:[{id:"minecraft:max_health",base:1001.0}],Health:1001.0f}` — **NEW TO ANY BOOT** |
| 162 | `tag @e[type=minecraft:wolf,distance=..16,limit=1,sort=nearest] add wa` | `execute if entity @s run tag @e[type=minecraft:wolf,distance=..16,limit=1,sort=nearest] add wa` — **NEW TO ANY BOOT** |
| 163 | `time set 18000` | `execute if entity @s run time set 18000` |
| 164 | `weather clear` | `execute if entity @s run weather clear` |
| 165 | `xp query @s levels` | `execute if entity @s run xp query @s levels` |
| 166 | `xp query @s points` | `execute if entity @s run xp query @s points` |
| 167 | `xp set @s 0 levels` | `execute if entity @s run xp set @s 0 levels` |
| 168 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

The frame: F is the pad's middle block; every stand faces east (yaw -90); "(dx, dz)" is the middle of the block dx east and
dz south of F. The preflight is `-2 -13 45 13` (the pad's whole interior, x -2 to 45, z -13 to 13). Every cell below is
inside it, on the floor (Y of F), and **the table and the scenario agree cell for cell** (the summons and teleports are the
parse table's own rows).

| what | where (dx, dz) | inside the box |
|---|---|---|
| his stand, every row but PU | F (0, 0) | yes |
| his stand, PU1 and PU2 (Purify's radius 8 must fit: x 0 to 16, z -8 to 8) | (8, 0) | yes |
| BP bodies v1, v2, w3, i3, s4, d5, k6, v8, k8 | (6, 0) | yes |
| BP4's n4 and BP6's nb6 | (6, 2) | yes |
| BP4's f4 | (6, -5) | yes |
| Ignite's reach, around (6, 0): radius 4 (`radius 4.0`) | x 2 to 10, z -4 to 4 | yes |
| SC3's t3, SC5's t5 | (6, 0) | yes |
| his wolves and the golem (follow him; the golem spawns 2 blocks to his left) | within 3 of F | yes |
| SH1 e1, SH2 e2a, SH3 e3 | (6, 1) | yes |
| SH2 e2b | (18, 1) | yes |
| SH3 o3 | (6, 3) | yes |
| **SH1's dash:** start F, due east, distance 12 (`shatter_step.yml` `distance: 12`) | lands near (12, 0) | yes |
| **SH2's two dashes:** start F, east; the second from the first's landing, east | near (12, 0), then near (24, 0) | yes |
| **SH3's dash:** start F, east; then put 9 south of where he landed (amendment 1, D) | near (12, 0), then near (12, 9) | yes |
| the dash's hit line, 1.5 each side (`CastExecutor.DASH_HIT_RADIUS`), and the trail, 1.0 each side | x 0 to 24, z -1.5 to 1.5 | yes |
| PU2's wolf, put 3 east of him; z2 | (11, 0); (13, 2) | yes |
| Purify's reach: 8 around his stand (8, 0) | x 0 to 16, z -8 to 8 | yes |
| IB1's r1, IB2's r2 | (34, 0) | yes |
| UB1's u1, EN6's l6 | (2, 0) | yes |
| UB3's one block (saved first by `save_blocks: "2 0 0 2 0 0"`, set to stone, broken, set to air) | (2, 0) | yes |
| the bounded item kill (UB3, EN6): `execute positioned ~-1 ~-1 ~-3 run kill @e[type=minecraft:item,dx=10,dy=4,dz=6]` | x -1 to 9, z -3 to 3 | yes |
| MD1's orbs | at his feet, F | yes |
| FG1's thrown chunks (speed 0.7, gravity 0.04, a 2-second fuse, east) | east of F, on the floor | yes (INFERRED: a 0.7 lob lands within a few blocks) |

**Where the landing cells come from:** physics, not a figure. Each is READ by the `SELF … at=` line after the dash, and fall
damage is off besides (C7). **The chunk planes IB1 and IB2 cross:** the ray runs from his eye to the body's near face, 33.70
blocks east, so it crosses `at least 2 chunk planes from any stand (the ray is 33.70 blocks east)`
(`GateSixthUpdateNumbersTest.ib_aThirtyFourBlockRayCrossesAtLeastTwoChunkPlanes_fromAnyStand`, EXECUTED over every
position of his eye inside a chunk). The `RAY` line's `planes=` reports the count on the pad's real chunk.

## SAFETY — PLANNED DAMAGE TO BEN: 0.000; THE RISKS, AND WHAT KEEPS EACH OFF HIM

- **THIS GATE PLANS ZERO DAMAGE TO HIM** (`GateSixthUpdateCommandTest.safety_nothingIsAimedAtHim_everyMobNoAi_noLavaFireOrWater`:
  no `damage` but PU2's one on his wolf, no `rpg damage`, no `rpg mobdamage`, no `kill @s`, no `effect` but PU1's harmless
  slowness; every zombie and the wither skeleton NoAI; no lava, fire or water placed; no rain). Row by row: every row plans
  0.000. No row hits him, kills him, or has him fall. **He is level 1 with no armour in every row that dashes or burns**
  (the row stages `rpg playerxp set @s 1 levels`; SC2 to SC4 put the Copper set on him and take it off in the row).
- **`gamerule fall_damage false` in the setup** (the command test asserts it, and that no step turns it back on). The
  world's own value is put back by the snapshot.
- **THE THREE BURN-POOL FACTS (the seat's G2), each READ:**
  1. **An Ignite blast skips players.** `Ignite.detonate` selects its bodies through `MobHostility.harms(…,
     PvpPath.IGNITE_SPLASH)`, and `IGNITE_SPLASH` is `(false, true)`: it never lands on a player (READ, `Ignite.detonate`
     and `MobHostility`). **And by geometry:** every blast here is at (6, 0), his stand is 6.00 from it, and the reach is
     4 (`n4 is 2.00 from s4, f4 5.00, and his stand 6.00`, `GateSixthUpdateNumbersTest.bp4_…`, EXECUTED). Two
     independent guards; the largest blast of the run, BP8's v8 at 12.000 (amendment 1, C: v8 is max 100), is behind
     both.
  2. **A fire hit of HIS starts no pool on HIM.** His bolt is a projectile that hits mobs only (`LiveTargets`, READ); and a
     pool is started only on a body the hit dealt to, never on its applier: an allegiance with the same id is allied, so
     `MobHostility.harms` refuses it on every path (READ). `/rpg apply` and every other dev route here are aimed at a mob
     (`aim:` first), and a dev status on a player is refused by the command (READ). A burn tick hits only its own entity
     (READ, `DotTick`).
  3. **The Ember Step trail does not burn its caster.** `EffectApplier.burnMark` skips `burn.id()`, the caster, by id, and
     then asks `MobHostility.harms(…, PvpPath.DASH_LINE)`, and `DASH_LINE` is `(false, true)`: players are spared (READ).
     **Those two are the SAME two guards as the dash's own hit (below), so they are not a second belt. THE BELT IS
     GEOMETRY (amendment 1, D):** SH3 puts him `9 blocks south of where he landed` 14 ticks after the press, which is more than `TrailPath.MAX_STEP` (8.0). `TrailPath.step`'s first branch, READ: `if (moved > MAX_STEP) { // S-A1: a
     teleport. The path ends where it was; nothing is laid along the jump or at its far side. end(out); return out; }`.
     So the path ends with no walk whether or not it had already ended, and every mark lies on the dash's line, 1.0 each
     side, 9 from his new stand (`sh3_aNineBlockStep_endsTheTrail_andLaysNoMark`, EXECUTED on a TrailPath; and
     `GateSixthUpdateCommandTest.sh3_offTheTrailBeforeAnyMarksFirstBurn`: the step comes before any mark's first burn at
     age 20).
- **THE DASH'S OWN HIT (SH1 to SH3), A RISK, NOT PRICED BY AN EXECUTION; ACCEPTED BY THE SEAT, 2026-12-21.** The dash's
  hit set is `world.combatantsNear(midpoint, reach / 2 + 1.5)`, which skips `caster.id()` and then asks
  `MobHostility.harms(…, PvpPath.DASH_LINE)` (READ, `CastExecutor`'s dash and `SweptLine`). **Its price if both of those
  failed together would be 40.000** (`sent = 40 x 100/100 …`, below) of his 100 at level 1 with no armour: it does not
  kill. With the trail's belt above built, a failure of both guards costs him the dash's 40.000 and nothing from the
  trail. The seat's ruling is under CC'S CALLS. SH4 (a teleport ending the trail) stays UNREAD: it would stand him on a
  live trail.
- **NO BODY IS KILLED BY COMMAND WHILE SCORCHED (amendment 1, B).** A scorched body's death blasts, whatever killed it, a
  `kill` command included (READ, `RpgListeners.onEntityDeath`: `if (!adapters.scorch().isScorched(id)) return;` then the
  blast). **A spent pool ends the status** (READ: `DotStatus.apply`'s tick ends `return !na.pool.spent();`, so
  `RepeatingTask.step` stops the task and its `onStop` removes the entry, and `DotStatus.isActive`, which
  `ScorchStatus.isScorched` is, reads `task.isRunning()`). So `no body is killed by command while scorched, except BP8's v8, which is the row's own reading`.
  Row by row, the 24 tagged kills
  (`GateSixthUpdateCommandTest.theScorchedBodiesAreKilledOnlyAfterTheirPools` and
  `GateSixthUpdateNumbersTest.noBodyIsKilledWhileScorched_theWaitsCoverTheLastPayment`, EXECUTED with a bolt flight of up
  to 30 ticks):
  - BP1 v1, 160 after the press (its last payment at most hit + 120); BP2 v2, 181 after bolt 1 (at most hit + 140); BP3
    w3 (Wither, which never blasts; its last payment 200 after the apply, killed at 210) and i3 (immune: no pool).
  - BP4 n4, 200 after bolt 2 (its six payments end by the death + 20 + 120); f4 (never in a blast's reach); s4 (already
    dead).
  - BP5 d5 (already dead, killed by its own payment). BP6 nb6, 200 after the press; k6 (already dead).
  - **BP8 v8, 10 after the press, while scorched, ON PURPOSE: its blast is the row's reading,** and nothing stands within
    4 of it (k8 is summoned 60 later, after the blast at 20). k8 (already dead, by the bolt).
  - SC3 t3, SC5 t5, SH1 e1, SH2 e2a and e2b, PU2 z2, IB1 r1, IB2 r2, UB1 u1 and EN6 l6: no fire reaches them (kinetic
    dashes, a wolf's order, two kinetic rays, a sword); EN6's l6 dies by the sword.
  - SH3 e3, 260 after the press (every mark is laid by the press + 14, burns at ages 20 to 100, and the last burn's pool
    is paid by + 120: at most + 234); o3 (never burned).
  - The setup's `kill @e[tag=selftest,…]` runs before any row.
  **No blast is left pending at a row's end:** every Ignite in the run lands 20 after its death, inside the row's own
  waits (BP4's s4, BP5's d5, BP6's k6, BP8's v8 and k8).
- **PU2's one `damage` command:** `damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 4 minecraft:fall`
  selects ONE body by TYPE, so it cannot select him; it has no `by` clause, so the hit has no attacker and the wolf turns
  on no one (its vanilla goals are removed at the spawn and its hits land on the MOB side only: `SummonService`'s spawn and
  `MobHostility`, READ). The last gate's VS3 sent the same form, at the same 4. **The first draft of this gate sent 40,
  which a summon prices at 40 / 20 x 160 = 320 (`DamageScale.toCustom`, EXECUTED): the wolf would have died before
  Purify. Found by amendment 1's F; see PU2.**
- **PU1's slowness** (`effect give @s minecraft:slowness 60 0 true`) deals no damage; Purify removes it, and the row clears
  it after.
- **HIS OWN SUMMONS, READ, each can do nothing to him:** the wolves and the Mini Golem are summons; `MobHostility.harms` lets
  a SUMMON's damage land only on the MOB side (READ), so their bites and hits skip him. **His own casts:** the Blast
  Fungus's bursts never take the caster (`EffectApplier`'s "Everything in radius except the caster", READ); the Flint
  Staff's bolts, the Boltor's and the Lapis Staff's rays hit only mobs (`LiveTargets`, READ).
- **The mobs:** every zombie and the wither skeleton is NoAI (no attack, no movement). A scorched zombie burns with vanilla
  fire on itself only; a NoAI mob cannot set him alight.
- **He is never left dashing, in a menu, in a party or off the ground:** every menu row ends with `close`; the setup runs
  `p leave`; each dash row reads `SELF` after its dash's landing; the run's end removes every summon.

## PART B — THE ROWS (AUTO, SURVIVAL, ON THE PAD, TYPED ALONE)

**Every row** begins `return`, `wait: 2`, `clear_inventory`, `item replace entity @s weapon.offhand with minecraft:air` (amendment 1, A: `clear_inventory` empties slots 0 to 35 only, so an earlier row's `rpg critchance -1` charm would ride in his off hand into this one, and `CritModifierItems` reads every slot), `clear_state` (every cooldown cleared and every summon
removed, `SUMMON removed … cause=clear`), `accessory: "clear"`
(`GateSixthUpdateCommandTest.everyRowStagesItself_fromAClearedCooldown`), so **every row begins from a cleared cooldown**.
**Every body** is a NoAI zombie (BP3's immune body a NoAI wither skeleton) with its real max health read from its
`MOBSEED … max=` line: `base 1000.0 is max 5000.000`, `base 20.0 is max 100.000`, `base 1001.0 is max 5005.000`, `base 200.0 is max 1000.000`, `base
7.0 is max 35.000`, `base 4.75 is max 23.750`, `base 2.0 is max 10.000` (`MobScaling.maxHealth` at the overworld's 100,
`bp_theShippedStatuses_andTheBodies`, EXECUTED). **A mob's Defense is 0** (READ, `MobSeeding`), so a hit's `dealt` is what
it was sent. Night and a NoAI body: no daylight burn (gate-rows).

**THE BOLT, every BP row** (the Flint Staff, `rpg gearscore set 100`, `rpg enchant clear`, the `rpg critchance -1` charm in
his off hand, level 1, Mage): `dealt = 20 x 100/100 x 1.0 (no damage enchant) + 0 (no class bonus), x 1.0 (no crit: the -1
crit charm in his off hand); no level term (the level's weapon damage was removed 2026-12-12, CombatantSnapshot)`, so
`dealt=20.000` (`bp_theBoltsDealt`, EXECUTED). Each bolt is pressed with `aim:`, `wait: 1`, `use: right_click`; two bolts in
one row are 31 ticks apart, and `the Flint Staff's cooldown, 24, under the 31 between the two bolts`. **The lines' writers
(READ):** `BURN add` is `BurnAdd.line` (`BURN add victim=<type> status=<id> dealt= share= added= pool= ticks=
applier=<name|-> tick=`); `DOTTICK` is `DotTick.line` (`DOTTICK <uuid> <type> status= applier= sent= pool= left= tick=`,
pool and left AFTER the payment); `IGNITE` is `Ignite.traceLine` (`IGNITE victim=<type> pool= floor= damage= depth=
tick=`), written when the blast is priced, the blast landing 20 later (`Ignite.DELAY_TICKS`). All under `/rpg mobtrace`,
which the setup's `trace: on` turns on.

### BP1 — SCORCH'S POOL, PAID IN SIX (#647, FULL)

**Ben, 2026-12-20:** *"Each fire-element hit adds 30% of its damage to a burn pool"*; *"Duration is 6 seconds; first tick 1
second after the hit."* (READ, `Scorch`'s constants' javadoc.)
**Staging:** v1 at (6, 0), max 5000. One bolt.
**Predicted:** one `BURN add victim=zombie status=scorch dealt=20.000 share=0.300 added=6.000 pool=6.000 ticks=6 …`; then six
`DOTTICK … status=scorch …` lines naming v1, the first 20 ticks after the `BURN add`'s tick and each 20 after the one
before, in order:
`sent=1.000 pool=5.000 left=5`, `sent=1.000 pool=4.000 left=4`, `sent=1.000 pool=3.000 left=3`, `sent=1.000 pool=2.000
left=2`, `sent=1.000 pool=1.000 left=1`, `sent=1.000 pool=0.000 left=0` (`bp1_oneBoltsPool_paidInSix`, EXECUTED; their sum is
the `added`). **NAMED ABSENCE:** no `BURN add` line between the first `DOTTICK` and the sixth (a burn tick feeds no pool).
**If the rule is deleted:** the old cap's `cap=` and five-percent `sent=` would print; no `BURN add`.
**Witness:** AUTO.

### BP2 — A SECOND BOLT BEFORE THE POOL IS SPENT (#647)

**Staging:** v2 at (6, 0), max 5000. Bolt 1; bolt 2 pressed 31 ticks after bolt 1 (after the first payment, before the
second).
**Predicted:** the first `DOTTICK` `sent=1.000 pool=5.000 left=5`; then bolt 2's `BURN add … dealt=20.000 share=0.300
added=6.000 pool=11.000 ticks=6`; then six `DOTTICK` lines, 20 apart on the SAME clock as the first (the task is not
restarted): `sent=1.833 pool=9.167 left=5`, `sent=1.833 pool=7.333 left=4`, `sent=1.833 pool=5.500 left=3`, `sent=1.833
pool=3.667 left=2`, `sent=1.833 pool=1.833 left=1`, `sent=1.833 pool=0.000 left=0`
(`bp2_theSecondBolt_regrowsThePool_andResetsTheTicks`, EXECUTED).
**If the rule is deleted** (no reset of the ticks): the payments would end five ticks after bolt 1's, at `left=0` sooner.
**Witness:** AUTO.

### BP3 — WITHER'S POOL, AND AN IMMUNE TYPE (#647)

**Staging:** w3 at (6, 0), max 5000; `aim: "w3"`, then `rpg apply withering 200 1` (the dev route: its payload declares no
damage, so the basis is 2.0, `Scorch.UNDECLARED_DAMAGE`). Then i3, a NoAI wither skeleton at (6, 0), and the same apply.
**Predicted:** `BURN add victim=zombie status=withering dealt=2.000 share=0.400 added=0.800 pool=0.800 ticks=5 …`; five
`DOTTICK … status=withering …` lines 40 apart: `sent=0.160 pool=0.640 left=4`, `sent=0.160 pool=0.480 left=3`,
`sent=0.160 pool=0.320 left=2`, `sent=0.160 pool=0.160 left=1`, `sent=0.160 pool=0.000 left=0`
(`bp3_withersPool_fromTheDevRoutesTwo`, EXECUTED). **0 `IGNITE` lines in the row** (Wither never ignites; w3 is killed by
`kill` after its pool is spent). **ONE `[Rpg]` WARN, the first in the run for this status** (`BukkitCombatant`'s wither
arm, `warnOnce`): `Status 'withering' was applied by a payload declaring no damage, so it has no basis for its burn;
falling back to 2.0. Give the payload a damage effect.` **For i3:** the command refuses it (its reply names the immune
type and `statuses/withering.yml`; REPORTED word for word), and **0 `BURN add` lines** after it in the row.
**If the rule is deleted:** a `BURN add` on the wither skeleton.
**Witness:** AUTO.

### BP4 — IGNITE ON A SCORCHED BODY KILLED BY A FIRE HIT (#647)

**Ben, 2026-12-20:** *"with a minimum of 10% of its max health"* (READ, `Ignite`'s javadoc).
**Staging:** s4 at (6, 0), max 35; n4 at (6, 2) and f4 at (6, -5), each max 1000. Bolt 1 (s4 to 15), the first payment
(to 14), bolt 2 kills it. n4 is killed 200 ticks after bolt 2, after its own pool is spent (amendment 1, B), so its kill blasts nothing.
**Predicted:** exactly ONE `IGNITE victim=zombie pool=11.000 floor=3.500 damage=11.000 depth=1 …` in the row (the unspent 5
plus bolt 2's 6; the floor is 10% of 35); about 20 ticks later, n4's `BURN add victim=zombie status=scorch dealt=11.000
share=0.300 added=3.300 pool=3.300 ticks=6 …` (its Defense 0: the blast's 11 is its `dealt`)
(`bp4_aScorchedBodyKilledByTheSecondBolt`, EXECUTED). f4, 5 blocks off, takes nothing: its `PROBE … customHP=` reads
`1000.000/1000.000`. `n4 is 2.00 from s4, f4 5.00, and his stand 6.00`. **Then n4's six `DOTTICK … status=scorch` lines, 20 apart from 20 after its `BURN add`:** `sent=0.550 pool=2.750 left=5`, `sent=0.550 pool=2.200 left=4`, `sent=0.550 pool=1.650 left=3`, `sent=0.550 pool=1.100 left=2`, `sent=0.550 pool=0.550 left=1`, `sent=0.550 pool=0.000 left=0`, the last before n4's kill (`bp4_bp6_theBystandersPayments_toLeftZero`, EXECUTED). **Still exactly ONE `IGNITE` in the row.**
**If the rule is deleted:** the old flat `6.000` blast, no `pool=`/`floor=`.
**Witness:** AUTO.

### BP5 — IGNITE ON A BODY KILLED BY A BURN TICK: THE FLOOR WINS (#647)

**Staging:** d5 at (6, 0), max 23.75. One bolt leaves 3.75; the payments take 1 each.
**Predicted:** `the fourth `DOTTICK` (`sent=1.000 pool=2.000 left=2`) kills`; then ONE `IGNITE victim=zombie pool=2.000
floor=2.375 damage=2.375 depth=1 …` (`bp5_killedByAPayment_theFloorWins`, EXECUTED). No `DOTTICK` for d5 after it.
**If the rule is deleted:** no blast from a tick's kill.
**Witness:** AUTO.

### BP6 — AN UNSCORCHED BODY KILLED OUTRIGHT (#647)

**Staging:** k6 at (6, 0), max 10; nb6 at (6, 2), max 1000. One bolt kills k6. nb6 is killed 200 ticks after the press, after its pool is spent (amendment 1, B).
**Predicted:** ONE `IGNITE victim=zombie pool=6.000 floor=1.000 damage=6.000 depth=1 …` (30% of the killing hit); then
nb6's `BURN add victim=zombie status=scorch dealt=6.000 share=0.300 added=1.800 pool=1.800 ticks=6 …`
(`bp6_anUnscorchedBodyKilledOutright`, EXECUTED); then nb6's six payments, `sent=0.300 pool=1.500 left=5`, `sent=0.300 pool=1.200 left=4`, `sent=0.300 pool=0.900 left=3`, `sent=0.300 pool=0.600 left=2`, `sent=0.300 pool=0.300 left=1`, `sent=0.300 pool=0.000 left=0`, the last before nb6's kill (`bp4_bp6_theBystandersPayments_toLeftZero`, EXECUTED). **Exactly ONE `IGNITE` in the row.**
**If the rule is deleted:** no blast from an unscorched kill.
**Witness:** AUTO.

### BP8 — MANA BURN II: THE SHARE AND THE FLOOR, NOT THE POOL TWICE (#647)

**Ben:** *"Do not apply it a second time to the blast itself"* (READ, `Ignite.price`'s javadoc).
**Staging:** Mana Burn at level II on the Flint Staff (`rpg enchant candidate 0 large_sparks` first, locked and inactive, so
slot 1 can be added; then `candidate 1 mana_burn`, `level 1 0 2`, `active 1 0`; `rpg enchant show` REPORTED). v8 at (6, 0),
max 100 (`base 20.0`, amendment 1, C; one bolt of 20 leaves it 80): one bolt, then `kill` 10 ticks later, before its first payment, WHILE SCORCHED ON PURPOSE (its blast is the reading). Then k8 at (6, 0), max 10, unscorched, killed by
one bolt. Nothing else stands within 4 of either.
**Predicted:** v8's `BURN add victim=zombie status=scorch dealt=20.000 share=0.360 added=7.200 pool=7.200 ticks=6 …`
(Mana Burn's 10 / 20 / 30 make the share 0.330 / 0.360 / 0.390); on its death `IGNITE victim=zombie pool=7.200
floor=12.000 damage=12.000 depth=1 …` (0.10 x 1.2 x 100: the floor wins, and 12.000 is not the bare 10.000, so Mana Burn's boost of the floor is read); k8's `IGNITE victim=zombie pool=7.200 floor=1.200 damage=7.200 depth=1 …`, the
pool `not 8.640` (what a second boost would print) (`bp8_manaBurnTwo_boostsTheShare_andTheFloor_butNotThePoolTwice`,
EXECUTED).
**If the rule is deleted:** k8's `pool=8.640`.
**Witness:** AUTO.

### FG1 — THE BLAST FUNGUS, HELD AND THROWN (#637, FULL)

**Ben, 2026-12-20:** *"I also have a texture for it so it doesn't look odd"* (READ, `BlastFungusContentTest`'s subject).
**Staging:** `rpg give blast_fungus`, held; level 1.
**Predicted:** `dump: held` reads material `POPPED_CHORUS_FRUIT` with its name "Blast Fungus" (READ, `blast_fungus.yml`);
one driven right click (into the air) writes `COOLDOWN start player=<him> key=blast_fungus/right_click base=140 reduction=0
ticks=140 kind=weapon tick=<t>`. **NAMED ABSENCE:** no block line (`use:` places nothing; a block-face click is UNREAD).
**If the rule is deleted:** `RED_MUSHROOM` in the dump.
**Witness:** AUTO.

### FG2 — THE ONE ASK (#637)

**Staging:** the Blast Fungus held, standing still at F, then the `tell:` and the ask above.
**Predicted:** Ben answers yes.
**Witness:** BEN.

### SC1 — LIMIT 1: THE SECOND COPY REPLACES THE FIRST (#648, FULL)

**Ben, 2026-12-20:** *"Yes, it uses a slot"*; *"Only that whistle's wolf"*; *"Yes, stamp a hidden ID"*; *"Now, in Update 6"*
(his answers to the seat's four questions, as the seat quoted them).
**Staging:** Mage, level 1, `rpg maxsummons reset` (limit 1). Whistle A given into hotbar slot 0 and used; 400 ticks;
whistle B given into slot 1 (held) and used. **The two copies share one 400-tick cooldown** (`the whistle's cooldown, 400,
shared by the two copies`), so the row waits it out.
**Predicted (writer READ: `SummonTrace`, `SUMMON spawn <where> summon= score= health= damage=` then ` item=<8>`):** A's
`SUMMON spawn owner=<his uuid> weapon=bone_whistle body=<b1> at=… summon=bone_whistle_wolf score=100 health=160.000
damage=23.000 item=<a>` (`sc_theWolfAtTheCast_theWhistlesCooldown_andTheLimits`, EXECUTED); one `SUMMONPROBE` line. Then
B's `SUMMON spawn … item=<b>` FIRST, then `SUMMON removed owner=<his uuid> weapon=bone_whistle body=<b1> … cause=replace
item=<a>`; `<a>` and `<b>` different; ONE `SUMMONPROBE` line after.
**If the rule is deleted:** no `item=` field, or the same id on both.
**Witness:** AUTO.

### SC2 — LIMIT 2: TWO COPIES, TWO WOLVES; A RECAST REPLACES ONLY ITS OWN (#648)

**Staging:** the four Copper pieces given at score 100 and worn (`probe_armor` REPORTED; `rpg maxsummons` replies its
`max_summons: 2 …`, the set's +1); A used, 400, B used, 400, A used again (`hold: bone_whistle` picks the lowest slot, A).
The Copper set is taken off at the row's end.
**Predicted:** A's `SUMMON spawn … item=<a>`; one `SUMMONPROBE`; B's `SUMMON spawn … item=<b>` and **0 `SUMMON removed`
between them**; two `SUMMONPROBE` lines. Then A's recast: `SUMMON spawn … item=<a>` then `SUMMON removed … cause=replace
item=<a>` naming A's FIRST wolf's body; B's wolf not removed; two `SUMMONPROBE` lines.
**If the rule is deleted:** the recast removes B's wolf, or a limit-2 second cast removes the first.
**Witness:** AUTO.

### SC3 — AN ORDER WITH A IN HAND (#648)

**Staging:** as SC2 to two wolves (A's, then B's); then t3 at (6, 0), A held (`probe_held` REPORTED), `aim: "t3"`, `wait:
1`, `reload: ""` (the left click that orders).
**Predicted (READ: an order writes no line itself; the next tick, `SUMMON target <where> target=<uuid> why=directed
reason=acquired:directed tick=<n> item=<8>`):** ONE `SUMMON target … why=directed reason=acquired:directed … item=<a>`
naming t3; **0** `SUMMON target … why=directed` lines with `item=<b>`.
**If the rule is deleted:** both wolves directed.
**Witness:** AUTO.

### SC4 — A HIT ON A'S WOLF: ONLY A'S COPY DISMISSES (#648)

**Staging:** as SC2 to two wolves; A's wolf tagged `wa` right after A's cast. A moved off the hotbar; B held; one driven
hit on `wa`; then B moved off and A brought back (`hold: bone_whistle` moves the first match in the inventory into the
hotbar); one driven hit on `wa`.
**Predicted:** after B's hit, **0 `SUMMON removed`** lines; after A's hit, `SUMMON removed owner=<his uuid> weapon=bone_whistle
body=<A's wolf> … cause=dismiss item=<a>`; B's wolf stays (one `SUMMONPROBE` line).
**If the rule is deleted:** B's hit dismisses A's wolf.
**Witness:** AUTO.

### SC5 — THE ID SURVIVES A RE-MINT (#648)

**Staging:** one whistle used (limit 1); `rpg gearscore set 100` re-mints it; t5 at (6, 0); the order as SC3.
**Predicted:** the `SUMMON target … why=directed … item=` carries the SAME 8 characters as the row's `SUMMON spawn …
item=`.
**If the rule is deleted:** a different `item=` after the re-mint, or none.
**Witness:** AUTO.

### SC6 — FULL WITH ANOTHER KIND (#648)

**Staging:** limit 1; the Mini Golem Seeds used (the golem out); a fresh whistle given and used.
**Predicted:** `SUMMON refused owner=<his uuid> weapon=bone_whistle verdict=REFUSED_FULL max=1 item=-` and **0 `SUMMON spawn`**
with `weapon=bone_whistle` in the row; one `SUMMONPROBE` line (the golem).
**If the rule is deleted:** the whistle replaces the golem.
**Witness:** AUTO.

### SH1 — SHATTER STEP THROUGH A NOAI BODY: KINETIC, AT HIS OWN SCORE (#644, FULL)

**Ben, 2026-12-20:** the hit is 40, kinetic, *"scaling with gear score"*, the caster's own (READ, `shatter_step.yml`).
**Staging:** the Build screen by its clicks: Class, Mage, Element, Fire, `Left: ` then Shatter Step, every Fragment and
both Aspects emptied ("Empty this slot"); `expect_cell: "mage fire"`; the crit charm in his off hand; the build stone held;
level 1. e1 at (6, 1). One stone swing (his Left), the view set a tick before.
**Predicted:** `MANA` down by 30 (the read 3 after the press); `COOLDOWN start player=<him> key=shatter_step base=160
reduction=0 ticks=160 kind=active …`; `PLAYERHIT caster=<him> source=shatter_step target=<e1> zombie element=kinetic
sent=40.000 crit=false triggerScore=<the stone's>` (`PlayerHitTrace`'s `TracedHit.line`, READ: no tick field).
`sent = 40 x 100/100 (his own score: no gear worn or carried but the stone, so every seat is empty and the own score is
clamped up to 100) x 1.0 (no crit) = 40.000` (`sh_theDashsHit_theTrail_andTheTwoCooldowns`, EXECUTED; `OwnScoreUse`,
READ). **NAMED ABSENCE:** **0 `BURN add`** in the row (no fire damage). `SELF … at=` after the landing REPORTED.
**If the rule is deleted:** `element=fire`, or a `BURN add`.
**Witness:** AUTO.

### SH2 — SECOND STEP: A FREE SECOND DASH, THEN THE COOLDOWN (#644)

**Ben:** *"3 seconds"* (READ, `second_step.yml` `window_ticks: 60`).
**Staging:** as SH1, Aspect 1 Second Step. e2a at (6, 1), e2b at (18, 1). Press; a second press 30 ticks later; a third 20
after that.
**Predicted (the cooldown is stamped TWICE, READ, `SecondStepRecastTest`):** after the first press, `COOLDOWN start
player=<him> key=shatter_step base=160 reduction=0 ticks=220 kind=active` (160 plus the 60 window); after the second,
`COOLDOWN start player=<him> key=shatter_step base=160 reduction=0 ticks=160 kind=active`
(`sh_theDashsHit_theTrail_andTheTwoCooldowns`, EXECUTED from the Aspect's own `cooldownHoldTicks`). **The second press costs
no mana:** the `MANA` read 3 after it is NOT below the one 3 after the first press (30 ticks of regeneration lie between;
a charge would take 30). Two `PLAYERHIT … source=shatter_step … element=kinetic sent=40.000`, one on e2a, one on e2b. **The
third press:** no third `COOLDOWN start … key=shatter_step` and no third `PLAYERHIT`; the stone's refusal line, `HUD
hold-end player=<him> reason=stone_cooldown …`, REPORTED.
**If the rule is deleted:** no second dash, or a second `MANA` drop of 30.
**Witness:** AUTO.

### SH3 — THE EMBER STEP FRAGMENT: A TRAIL OF FIRE (#644)

**Staging:** as SH1, Fragment 1 Ember Step (`fragment_ember_step.yml`: damage 10 fire at his own score, 100 ticks, one
burn every 20, the trail 2 wide). e3 at (6, 1), o3 at (6, 3). One press; 14 ticks later he is put 9 south of his landing
(amendment 1, D; SAFETY); e3 and o3 are killed 260 ticks after the press, after e3's pool is spent (amendment 1, B).
**THE DASH'S LENGTH IN TICKS (READ, and what it is not):** the dash is a velocity IMPULSE, not a move of fixed length:
`CastExecutor.dash` applies `drive x speed + (0, lift, 0)` once (`shatter_step.yml` `speed: 2.3`, `lift: 0.3`), and the
server's own physics carries him; `distance: 12` is only the swept hit-line, which is resolved in the cast's tick. So no
code gives the tick he lands: it is REPORTED by the `SELF … at=` line after the dash. The trail's path follows his feet a
tick at a time from the cast (the press + 1) and ends at two slow steps (`TrailPath.SLOW_STEPS_TO_END`, steps under 0.6)
or at 30 steps (`MAX_FOLLOW_TICKS`). **The 9-block step at the press + 14 meets either case and ends the path either way:**
if the path already ended (INFERRED the likelier: a 2.3 impulse with 0.3 of lift is a few ticks of flight, then two slow
steps), it lays nothing more; if it had not, `moved > MAX_STEP` ends it with no walk and no mark
(`sh3_aNineBlockStep_endsTheTrail_andLaysNoMark`, EXECUTED for both cases).
**Predicted:** the dash's `PLAYERHIT caster=<him> source=shatter_step … element=kinetic sent=40.000` on e3; then the trail's
burns on e3: `PLAYERHIT … element=fire sent=10.000`, each with a `BURN add victim=zombie status=scorch dealt=10.000
share=0.300 added=3.000 …` (the trail is fire): `five burns, at mark ages 20, 40, 60, 80 and 100`
(`sh_theDashsHit_theTrail_andTheTwoCooldowns`, EXECUTED). **The trail writes no line of its own** (READ, `TrailPath`); its
burns are read by their `PLAYERHIT`s. **o3, 3 off the line, takes nothing:** its `PROBE … customHP=` reads
`5005.000/5005.000`. **e3's burn is paid out before its kill:** its `DOTTICK … status=scorch` lines end with one reading
`pool=0.000 left=0`, written before the kill, and their `sent=` sum to 15.000 (five adds of 3.000:
`sh3_aNineBlockStep_endsTheTrail_andLaysNoMark`, EXECUTED). Their COUNT is REPORTED, not bound: a trail burn and a payment
can fall in one tick, in an order no code fixes, so the count is 9 or 10; the sum is the same either way. **NAMED
ABSENCE: 0 `IGNITE` lines in the row.**
**If the rule is deleted:** no `element=fire` hits.
**Witness:** AUTO.

### PU1 — PURIFY ON HIMSELF (#645, FULL)

**Ben, 2026-12-20:** *"Fire Mage add a new Active called Purify - Removes any negative status effects and heals for 10/s for
10 seconds to you and every ally in range 8 blocks"* (READ, `purify.yml`).
**Staging:** Fire Mage, `Right: ` Purify; his stand (8, 0); `rpg heal 1000000` (full health); vanilla slowness on him (no
damage; HARMFUL by the server's own category). One stone right click; a second 220 ticks later.
**Predicted (writer READ, `Purification`'s trace lines):** `PURIFY cast player=<him> allies=1 kinds=self tick=<t>`; `PURIFY
cleanse player=<him> target=<him> removed=[slowness] tick=<t>`; ten `PURIFY heal player=<him> target=player n=1/10 …
n=10/10 amount=10.000 …`, 20 apart (READ: the amount does not scale, and the line has no `healed=` field); `MANA` down by
40 (`his mana down by 40`); `COOLDOWN start player=<him> key=purify base=600 reduction=0 ticks=600 kind=active`
(`pu_purifysFile`, EXECUTED). **The second press:** no second `PURIFY cast`.
**If the rule is deleted:** no `PURIFY` lines; slowness kept.
**Witness:** AUTO.

### PU2 — PURIFY ON HIS WOLF (#645)

**Staging:** as PU1; his Bone Whistle's wolf, put 3 east of him (11, 0), wounded by one world `minecraft:fall` hit of 4
with no attacker (SAFETY); z2, a NoAI zombie at (13, 2), within 8. One stone right click.
**Predicted:** **the wound (amendment 1, F):** the `SUMMONPROBE … health=` read before the cast is **below `160.000`**:
a `fall` on a summon with no mob behind it is a `WORLD_HIT` (`SummonWorldDamage.decide`, READ), priced by
`RpgListeners.onEnvironmentalDamage`'s reroute as a player's share of the summon's own max,
`4 / 20 x 160 = 32.000` (`DamageScale.toCustom`, `pu2_theWolfsWound`, EXECUTED), then landed with Defense applying.
`128.000/160.000` if its Defense is 0 (INFERRED: no summon file authors a Defense; not executed), so the bound is
"below `160.000`". Then `PURIFY cast player=<him> allies=2 kinds=self,summon …`; ten `PURIFY heal … target=wolf n=1/10
… n=10/10 amount=10.000 …` (and his own ten); **0 `PURIFY` lines naming a zombie**; no `PURIFY heal-ended` (READ: written
only for `dead` or `gone`). **After the ten heals the wolf's `health=` is ABOVE the before figure** (100 of heals against a
32 wound: `160.000/160.000` if a heal stops at the max, INFERRED).
**If the rule is deleted:** no `target=wolf`.
**Witness:** AUTO.

### IB1 — THE BOLTOR, INSTANT (#642, FULL)

**Ben, 2026-12-20:** *"yes"*, to *"Do you want beams to hit instantly at any range, as described?"* (#646's body).
**Staging:** **class Ranger** (`class: "ranger"`, staged in the row, amendment 1, E: it was a leftover Mage from PU2),
level 1, `rpg give boltor` (`class: ranger`), score 100, `rpg rounds 8`, the crit charm; r1 at (34, 0); `rotate @s -90 0`,
`use: ""`. **The sum:** `sent = 19 x 100/100 x 1.0 (no damage enchant: rpg enchant clear) + class term 0
(`ClassDamageModifiers.matching`: the Ranger's grants from equipped gear, and none is equipped) x 1.0 (no crit)` =
19.000 (`ib1_theRangerClassTerm_isZero_withNothingEquipped`, EXECUTED). READ: the class term is
`CombatantSnapshot.classDamageBonus`, "the sum of their equipped `+N <Class> Damage` gear whose class matches the class of
the weapon they are HOLDING" (`ClassDamageModifiers.matching`, `ClassDamageModifierItems`); his own class adds nothing to
it, so the term is 0 for any class he could stage here; Ranger is staged so the row rests on no leftover.
**Predicted (writer READ, `CastExecutor.rayLine`):** `RAY player=<him> source=boltor/right_click fired=<T> tick=<T> waited=0
length=… planes=<n> columns=<n+1>` with `fired=` equal to `tick=`, `waited=0` and `planes=` at least 2; the hit
`PLAYERHIT caster=<him> source=boltor/right_click … element=kinetic sent=19.000 crit=false …` (`attack_damage 19`, the ray
at score 100; `ib_aThirtyFourBlockRayCrossesAtLeastTwoChunkPlanes_fromAnyStand`, EXECUTED). The `PLAYERHIT` carries no tick:
**the hit's tick is the `RAY` line's** (READ: the ray resolves and lands in one call).
**If the rule is deleted:** `waited=2` or more, the hit that many ticks late.
**Witness:** AUTO.

### IB2 — THE LAPIS STAFF, INSTANT (#642)

**Staging:** as IB1 with `rpg give lapis_staff`, Mage, mana refilled; r2 at (34, 0).
**Predicted:** `RAY player=<him> source=lapis_staff/right_click … waited=0 … planes=<n>` (at least 2); `PLAYERHIT …
source=lapis_staff/right_click … sent=34.000 …` (`amount: 34`, READ, `lapis_staff.yml`).
**If the rule is deleted:** `waited=` 2 or more.
**Witness:** AUTO.

### UB1 — AN UNBREAKABLE SWORD (#639, FULL)

**Ben, 2026-12-20:** *"Make every weapon and armor item that uses durability unbreakable. This does not include tools and the
elytra"* (READ, `UnbreakableGear`).
**Staging:** a fresh `iron_sword`, score 100; u1 at (2, 0); 20 driven hits.
**Predicted:** `probe_enchants: "held"`'s `ENCHANTS slot=held:… item=iron_sword … damage=` the SAME before and after the 20
hits; `rpg durability damage 1` replies `iron_sword has no durability -- it can never break.` (READ, `RpgCommand`'s
durability arm).
**If the rule is deleted:** `damage=` up by 20.
**Witness:** AUTO.

### UB2 — THE CONVERSION OF A PRE-UPDATE SWORD (#639)

**Staging:** his vanilla bar zeroed (`xp set @s 0 levels`, `xp set @s 0 points`); an iron sword written by raw item data at
step 0 (no `enchant_step`), `damage=100`, Sharpness I and Unbreaking II in column 2 with Unbreaking active
(`v1;:-1;:-1;sharpness=1,unbreaking=2:1;:-1`); `rpg refresh` runs the same `EnchantConversionItems` call a join does.
**Predicted:** `ENCHANT-CONVERT player=<him> item=iron_sword step=0->2 removed=[unbreaking=2@col2] refunded=1262` and the
chat line `Enchants changed on your Iron Sword. Refunded 1262 XP.` (`ub2_theConversion_ofTheStagedBlob`, EXECUTED on the
same blob, through `EnchantCodec.decode`); the second `ENCHANTS` line shows no `unbreaking` and the same `damage=` as an
unbreakable item; `rpg durability damage 1` replies as UB1; his vanilla bar paid the refund from zero: `xp query @s levels` answers 28 and `xp query @s points` 76 (`EnchantConversionItems.refund` through `XpCurve`, EXECUTED); his Lifetime XP (the
`rpg playerxp add @s 0 xp` reply's `… lifetime).`) unchanged from the row's first such reply.
**If the rule is deleted:** no `ENCHANT-CONVERT` line.
**Witness:** AUTO.

### UB3 — A PICKAXE STILL WEARS (#639)

**Staging:** one stone block at (2, 0), saved first; an `iron_pickaxe` at damage 0 (`rpg durability set 0`); the block-break
step.
**Predicted (writer READ, the block-break driver):** `DRIVE break_block Player#breakBlock block=… was=STONE item=iron_pickaxe
damage=0->1 broke=true now=AIR tick=<t>`.
**If the rule is deleted:** `damage=0->0`.
**Witness:** AUTO.

### MD1 — MENDING II ON A PICKAXE (#641, FULL)

**Ben, 2026-12-20:** *"2/3/4 durability per xp point picked up"*, *"for tools"* and the elytra (READ, `mending.yml`).
**Staging:** level 13; an `iron_pickaxe` with Mending II active, damage 30; his vanilla bar zeroed; three NoAI orbs of 7, 5
and 4 at his feet, 20 ticks apart.
**Predicted (writer READ, the Mending listener's line):** `MENDING player=<him> slot=main item=iron_pickaxe level=2 picked=7
reached=7 used=7 restored=21 left=0 damage=30->9 …`; then `MENDING … level=2 picked=5 reached=5 used=3 restored=9 left=2
damage=9->0 …`; then no `MENDING` line for the 4 (the tool is full); `xp query @s points` answers `his vanilla points 0, then
2, then 6`; his `Lifetime XP up by 7, then by 5, then by 4` (the `rpg playerxp add @s 0 xp` replies)
(`md1_mendingTwo_onThreeOrbs`, EXECUTED).
**If the rule is deleted:** no `MENDING` line, the bar 7, 12, 16.
**Witness:** AUTO.

### EN1 — THE ENCHANTING TABLE, OPENED EMPTY (#633, FULL)

**Staging:** level 13; `enchanting`; `dump: menu`.
**Predicted (writer READ, `EnchantMenuLayout`):** the Bookshelf item named `Bookshelf Power 0/30` (lime, `[green]`; the pad
has no shelf: 0 INFERRED, the boot's N REPORTED) with its three rows "Place bookshelves in a ring around the table for a
discount.", "Each Bookshelf is 1% off. Caps at 30%." and "Current discount: 0%"; the Enchanting item's four rows "Place an
item into the empty slot to enchant it.", "Use XP to enchant and upgrade your item.", "Each item has four columns and up to
3 enchants in each." and "Enchants are randomly pulled from specific pools." (`en1_en2_theScreensWords`, EXECUTED).
**NAMED ABSENCE:** no `SLOT 10`, `SLOT 12`, `SLOT 14` or `SLOT 16` line (the empty screen's four header panes have no
name, and the dump skips a nameless pane: their grey is UNREAD).
**If the rule is deleted:** the four headers written with names, or dyes.
**Witness:** AUTO.

### EN2 — THE HEADERS OVER A SWORD AND OVER A CHESTPLATE (#633, #635)

**Staging:** an `iron_sword` shift-clicked into the table; `dump: menu`; then an `iron_chestplate` the same way.
**Predicted (the header cells, raw slot, material, name and colour, EXECUTED from `EnchantMenuLayout.headerFor`):** over the
sword, `10 YELLOW_STAINED_GLASS_PANE Unique Enchants [yellow]`, `12 BLUE_STAINED_GLASS_PANE Elemental Enchants [blue]`,
`14 WHITE_STAINED_GLASS_PANE Common Enchants [white]`, `16 WHITE_STAINED_GLASS_PANE Common Enchants [white]`; over the
chestplate, `10 WHITE_STAINED_GLASS_PANE Common Enchants [white]`, `12 WHITE_STAINED_GLASS_PANE Common Enchants [white]` and
the same at 14 and 16 (the dump writes each as `SLOT <n> <MATERIAL> name="<name>" [<colour>] …`).
**If the rule is deleted:** a chestplate's column 0 "Unique Enchants".
**Witness:** AUTO.

### EN3 — ARMOUR'S POOLS (#635)

**Staging:** an `iron_chestplate`, then `iron_leggings`, each given into the empty hotbar slot he holds (`hold: empty`
first: the hold driver matches a weapon, accessory or tool id, never an armour id, READ `SelfTestDrivers.hold`), then
`rpg enchant pool` and `rpg enchant rollstats 100`.
**Predicted:** each rollstats reply has four `ROLLSTATS slot <n>:` lines (n 0 to 3), none carrying a column label (READ,
#646's form); **0 occurrences of `chronos` or `expanded_quiver`** in any reply of the row. The pool replies REPORTED whole.
Held by `ArmorPoolsTest`.
**If the rule is deleted:** Chronos on the chestplate, Expanded Quiver on the leggings.
**Witness:** AUTO.

### EN4 — SOUL SIPHON IS OFFERED (#634)

**Ben, 2026-12-20:** *"5. Add Soul Siphon enchant from the old repo to Undead weapons specifically"* (#634's body).
**Staging:** a `revenant_repeater` held; `rpg enchant pool`.
**Predicted:** the reply names `soul_siphon`. Its 20% is bound in tests only (`SoulSiphonTest`).
**If the rule is deleted:** no `soul_siphon`.
**Witness:** AUTO.

### EN5 — CRITICAL II ON THE SHEET (#636)

**Staging:** his off hand EMPTY (the row start's off-hand clear, amendment 1, A: an earlier row's `rpg critchance -1` charm left there reads 0% and 0%); an `iron_sword`, score 100, level 1; `rpg stats`; Critical II staged and active (`candidate 0 critical`,
`level 0 0 2`, `active 0 0`); `rpg stats`.
**Predicted:** the sheet's `Crit Chance` line reads `Crit Chance 15% before, 25% after (base 15 + level 1's 0 + Critical II's
10)` (`en5_criticalTwo_onTheSheet`, EXECUTED through `StatsSheetLines.critChance`).
**If the rule is deleted:** 15% after.
**Witness:** AUTO.

### EN6 — LOOTING III (#636)

**Staging:** an `iron_sword` with Looting III active; `probe_enchants`; l6 at (2, 0), max 10; one driven hit kills it.
**Predicted:** `ENCHANTS … vanilla=[looting:3] … hide_enchants=true` (`SelfTestEnchantProbe.line`: the vanilla enchantments as a sorted list); `LOOTING kill player=<him> mob=zombie level=3` (READ,
`MobDeathSystem`'s looting line). The drops are a roll: UNREAD.
**If the rule is deleted:** `vanilla=` without `looting:3`, no `LOOTING` line.
**Witness:** AUTO.

### AR1 — A MAGE WEARS THE BRAWLER'S GAUNTLET AS AN ARTIFACT (#638, FULL)

**Ben, 2026-12-20:** *"I want all current class accessories to be turned into Artifacts. It should say so in the last line
of it's lore as well example "Common Artifact""*; *"classes no longer discriminate what accessories you can use in any
way"* (READ, `AccessoryLoreLines` and `brawlers_gauntlet.yml`).
**Staging:** Mage, level 1; the gauntlet given, `dump: held`, equipped into slot 0; `rpg stats`; the Healing Tome and the
Mana Necklace given and dumped.
**Predicted:** `STAGE accessory equip slot=0 id=brawlers_gauntlet tick=<t> stored=brawlers_gauntlet` (no `REFUSED`); the
Accessories block of `rpg stats` holds the line `  Brawler's Gauntlet: +25% Crit Damage, +3 Melee Damage, -10 Max Mana` and **no line containing `inactive`**; the footers,
`GearLore.footerLine`, EXECUTED: the gauntlet "Rare Artifact" (its next-to-last lore line: its last is "Dev item"), the
Healing Tome "Rare Artifact", the Mana Necklace "Common Accessory" (`ar_theFooters_andTheGauntletsSheetLine`).
**If the rule is deleted:** "inactive (requires Melee)", or "Rare Melee Gauntlet".
**Witness:** AUTO.

### AR2 — NO CLASS: THE SAME GAUNTLET STILL EQUIPS (#638)

**Staging:** `class: "none"`, level 1; the gauntlet equipped into slot 0; `rpg stats`; `accessory: "clear"`.
**Predicted:** `STAGE accessory equip slot=0 id=brawlers_gauntlet …` with no `REFUSED`; the same sheet line.
**If the rule is deleted:** `REFUSED`.
**Witness:** AUTO.

## CC'S CALLS

1. **The dash's failure price (SAFETY). RULED BY THE SEAT, 2026-12-21 (amendment 1): SH1 to SH3 STAY.** Shatter Step's
   own hit would price 40.000 of his 100 at level 1 only if the caster's id skip and `DASH_LINE` failed together. The seat
   accepted that price: it needs two guards to fail together, it does not kill, and the seat tells Ben so before he says
   "ready". With the trail's geometric belt built (SH3's 9-block step), a failure of both guards costs him the dash's
   40.000 and nothing from the trail. (CC's first draft had left this open, reading the brief's 20.000 bound as the seat
   applied it to the last gate's Blast Fungus burst.)
2. **SC rows stage their own two wolves**, at 400 ticks each, rather than chaining SC3 to SC5 on SC2's wolves (the lint's
   `SELF_STAGED` refuses a chain): SC is 2355 of the run's 5853 ticks.
3. **Purify's stand is (8, 0)**, not F, so its radius 8 fits the pad (F is 2 from the west edge).
4. **Mana Burn's slot:** a candidate in slot 0 (`large_sparks`, locked, inactive) before `mana_burn` in slot 1, as
   GATE-mage-guaranteed MB3 staged it; Critical and Looting go in slot 0 (the dev command checks no pool).
5. **BP7, the chain and KN1 are UNREAD** (above); the brief allowed each.

## THE BOOT'S READINGS

*(None yet: NOT RUN.)*

### THE BOOT OF `866309b3`, 2026-12-21: RUN. 31 OF 34 ROWS RAN AND NONE OF THEM FAILED; 3 ROWS (SH1, SH2, SH3) ARE VOID BY THE GATE'S OWN STAGING; 26 SAME TO THE LETTER, 5 SAME IN WHAT THEY TEST WITH A WRONG WORD IN THE PREDICTION; 0 DAMAGE TO BEN

**Appended by the seat after the boot. Nothing above this heading was changed.** The lines above that say the gate is
not run were true until this boot. The seat booted and read it itself; every figure here is from the boot's own log
(`run/logs/latest.log`, 480806 bytes, 3535 lines, copied and size-checked before anything else was read) unless it says
otherwise. His name and his id are written `<him>` here.

**Ben's "ready":** asked "Are you ready for me to boot the dev server for this gate?", he typed *"Ready"*.

#### THE CHECKLIST (C1 to C15), ticked

| step | what it printed |
|---|---|
| C1 | the seat's approval of `866309b3` from origin (amendment 1 read line by line); Ben's "Ready" |
| C2 | `git ls-remote --heads origin gate/sixth-update` = `866309b3b3355249eba512efee0005960c27c240` = `git rev-parse HEAD`; `u6/p-summon-copies` `c578ff731e9e98977d0fe3c55ac1b11acdb7af85`; `git status --porcelain` 0 lines; CI `pull_request success` and `push success` on both heads |
| C3 | `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still flagged; the sweep is not blind`; `swept 3014 files in the WORKING TREE (tracked + untracked, ignores honoured): 68 LF, 2946 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is mixed.` |
| C4 | `java.exe` count 1, pid 24184, IntelliJ's Maven helper, not a server and left alone; `tail` 0 |
| C5 | the baseline log copied, 523579 = 523579 bytes, `[Rpg] Build: 0bb7ec8f` |
| C6 | `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-21-pre-sixth-update`: world 196 = 196 files, 207453714 = 207453714 bytes without `session.lock`; `plugins\Rpg` 343 = 343; his profile 405 bytes, SHA-256 `61096f5d93868e357ebb44c7f86a23ec9eeff26daf36b00138a43695a4f55bce`, `schemaVersion` 5, `lifetimeXp` 712607; his builds file 765 bytes, SHA-256 `094567d636065941b7d09fe57e72110d288b8f96736421727447a7f52b60462c`, `schemaVersion` 1 |
| C7 | before: difficulty "normal"; the OVERWORLD's rules, read from C6's backup after the boot (see THE SEAT WAS WRONG, 1): `fall_damage = 1b`, `spawn_mobs = 0b`, `spawn_phantoms = 1b`, `keep_inventory = 0b`, `immediate_respawn = 0b`, `advance_time = 0b`; `raining = 0b`, `thundering = 0b`; `Data.Time = 21870522L`; his player data: `XpLevel = 61`, `XpTotal = 6236`, `foodLevel = 16`, `foodSaturationLevel = 0f`, `foodExhaustionLevel = 2.41181826591492f`, `Health = 25.6480007171631f`, `playerGameType = 0`, a `respawn` key present |
| C8 | the boot command was `./scripts/dev-server.sh --refresh-content`; before it the data folder held stale content (4 Kinetic builds, 5 old abilities, `material: red_mushroom`, no `share:`); after it `share: 0.30`, `share: 0.40`, 0 Kinetic builds, 0 old abilities, `material: popped_chorus_fruit` |
| C9 | "BOOTING NOW" in its own message; the boot command went out in a later turn, started by a 40-second timer and by no word of Ben's |
| C10 | start mark 01:23:02.376; the deployed jar 01:25:28.718; `latest.log`'s first line 01:25:29; `Done (6.685s)!` at 01:25:35 in that log |
| C11 | R0 read at 01:25:46 with 0 `joined the game` lines; "R0 PASSED" sent; his first `joined the game` 09:57:46 |
| C12 | `SELFTEST RUN CAPTURED armour=0 offhand=0 class=mage accessories=[-,-,-,-] discoveries=18 vanilla_total=6236 builds=[ranger/fire:…;melee/fire:…] souls=0 time=1000 weather=clear`; `RUN FINISHED`; `RUN RESTORED xp=712607 cell=mage/fire gamemode=SURVIVAL held=5 mana=100.0 trace=false spawn_mobs=false time=1000 weather=clear blocks=1 blocksBack=0/0 mobsRemoved=0 orbsRemoved=0 keep_inventory=false immediate_respawn=false difficulty=NORMAL health=466.000 vanilla_xp=61+0.721 spawn_phantoms=true max_summons_base=null saturation=0.0 souls=0 vanilla_total=6236 discoveries=18 accessories=[-,-,-,-] builds=[…] armour=0 offhand=0 summons=0 fused=0 blink=none party=none waypoints=none drag_tick=false`; the `builds=[…]` text of the two lines is EQUAL (compared as strings); `RUN HEALTH saved=466.000 customHP=466.000/500.000 wrote=466.000` |
| C13 | 09:57:50 his `issued server command: /rpg selftest sixth-update`; `SELFTEST RUN START sixth-update rows=34 selftest=866309b3`; the run ended 10:02:52 |
| C14 | his `/stop` 10:11:05, `Stopping server`, `Disabling Rpg`, the I/O pools awaited, `dev-server exited 0`; `java.exe` 1 (the same pid 24184); the feeder (pid 172, the seat's own) stopped, then the `tail` count 0. After: difficulty "normal"; the overworld's rules file 0 lines different from C6's backup; `raining = 0b`, `thundering = 0b` (the timers moved); his profile `schemaVersion` 6 (was 5), 405 bytes, `lifetimeXp` 712668; his builds file `schemaVersion` 4 (was 1), 1105 bytes. **Between the run's end and his `/stop` Ben played for eight minutes** (26 commands of his own: items given, `gearscore set`, `xp add … 2000 levels`, `rpg spawn knell`), so his player data after (`XpLevel = 2018`, `XpTotal = 6297`, `foodLevel = 11`, `Health = 28f`) and the 61 Lifetime XP above the run's restored 712607 are his own play, not the run's |
| C15 | over the run's lines: **0** `LOOP stopped name=.* dead=false` (0 `LOOP ` lines of any kind); **0** `REGEN untracked player=`; **0** `REGEN unpaid player=`. Positive control: exactly **35** `SELFTEST sixth-update … START` lines (the setup and 34 rows) |

#### PART A: EVERY LINE SAME

Read at 01:25:46 with nobody online (the log then 18156 bytes, 148 lines). R0a 1; R0b 1; **R0c** `[Rpg] Build: 866309b3`
once, HEAD `866309b3`, tree `b7b0f9e67becc36413925d7b759a59c754102044`, 0 status lines; **R0d** 10 of 10 pairs EQUAL (the
scenario, 54196 bytes, and nine classes); **R0e** each of the 14 lines count 1, 0 `Skipping malformed`; **R0f** count 1,
the exact head (972 scenarios across 102 gates) and the exact tail (`…, fifth-update, sixth-update]`); **R0g** `PACK
server=none required=false hash=absent` once, 0 PACK warnings; **R0i** 0 warnings, 0 traces, 0 exceptions, 0 row lines
(controls: 145 `INFO]` lines, 42 `[Rpg]` messages, the Refusing control found 1); **R0k** 171 lines fed, 2 `[Server]
PARSECHECK` lines, exactly 1 `<--[HERE]` (the control's, `Expected double`), 0 `Unknown or incomplete command`, 0
`Incorrect argument`; the table's 168 commands equal the scenario's 168 distinct commands.

#### PART B: THE ROWS

Whole run: 35 `START`, 32 `DONE`, 3 `SKIPPED`; **0 `HURT` lines**; 5 `IGNITE victim` lines (BP4 1, BP5 1, BP6 1, BP8 2;
BP1, BP2, BP3 0); **1 WARN in the run, the one BP3 predicts**; 0 `ERROR]`.

| row | verdict | what the log printed |
|---|---|---|
| BP1 | SAME | `BURN add victim=zombie status=scorch dealt=20.000 share=0.300 added=6.000 pool=6.000 ticks=6 applier=<him> tick=614785`; six `DOTTICK`, ticks 614805 to 614905, 20 apart: `sent=1.000 pool=5.000 left=5` … `sent=1.000 pool=0.000 left=0`; no `BURN add` among them; v1 `4974.000/5000.000` |
| BP2 | SAME | bolt 1 at 615001, `DOTTICK sent=1.000 pool=5.000 left=5` at 615021; bolt 2 at 615032 `added=6.000 pool=11.000 ticks=6`; six `DOTTICK` at 615041 to 615141 on the first clock: `sent=1.833 pool=9.167 left=5` … `sent=1.833 pool=0.000 left=0` |
| BP3 | SAME | the one WARN, word for word; `BURN add victim=zombie status=withering dealt=2.000 share=0.400 added=0.800 pool=0.800 ticks=5 applier=-`; five `DOTTICK` 40 apart `sent=0.160`, to `pool=0.000 left=0`; 0 `IGNITE`; i3: `Refused: wither_skeleton is immune to withering (statuses/withering.yml); nothing was applied`, 0 `BURN add` after it |
| BP4 | SAME but for `depth=` | `IGNITE victim=zombie pool=11.000 floor=3.500 damage=11.000 depth=2` (predicted `depth=1`); 20 later n4's `BURN add … dealt=11.000 share=0.300 added=3.300 pool=3.300 ticks=6`; n4's six `DOTTICK` `sent=0.550`, `pool=2.750 left=5` to `pool=0.000 left=0`; n4 `985.700/1000.000`; f4 `1000.000/1000.000`; exactly 1 `IGNITE` |
| BP5 | SAME but for `depth=` | four `DOTTICK`, the fourth `sent=1.000 pool=2.000 left=2` at 615971; `IGNITE victim=zombie pool=2.000 floor=2.375 damage=2.375 depth=2` at 615972 (predicted `depth=1`); no `DOTTICK` for d5 after; exactly 1 `IGNITE` |
| BP6 | SAME | `IGNITE victim=zombie pool=6.000 floor=1.000 damage=6.000 depth=1`; 20 later nb6's `BURN add … dealt=6.000 share=0.300 added=1.800 pool=1.800 ticks=6`; six `DOTTICK` `sent=0.300`, to `pool=0.000 left=0`; nb6 `992.200/1000.000`; exactly 1 `IGNITE` |
| BP8 | SAME but for `depth=` | `Slot 1 active: Mana Burn II (+20% Scorch and Ignite damage).`; v8 `BURN add … dealt=20.000 share=0.360 added=7.200 pool=7.200 ticks=6`; `IGNITE victim=zombie pool=7.200 floor=12.000 damage=12.000 depth=2` (predicted `depth=1`); k8 `IGNITE victim=zombie pool=7.200 floor=1.200 damage=7.200 depth=1` (not 8.640) |
| FG1 | SAME | `HELD blast_fungus POPPED_CHORUS_FRUIT x1 name="Blast Fungus"`; `COOLDOWN start player=<him> key=blast_fungus/right_click base=140 reduction=0 ticks=140 kind=weapon`; no block line |
| FG2 | SAME | `ASK 1 … answer="yes" ticks=197`: Ben typed *"yes"* |
| SC1 | SAME | A `SUMMON spawn … summon=bone_whistle_wolf score=100 health=160.000 damage=23.000 item=ef1b5616`; B `SUMMON spawn … item=a90ea959` first, then `SUMMON removed … body=<A's> cause=replace item=ef1b5616`; one `SUMMONPROBE` after |
| SC2 | SAME | `max_summons: 2`; A `item=17c9e2d2`, B `item=8b1a8569`, 0 `SUMMON removed` between; two `SUMMONPROBE`; A's recast `SUMMON spawn … item=17c9e2d2` then `SUMMON removed … body=<A's first> cause=replace item=17c9e2d2`; B's wolf still probed |
| SC3 | SAME | one `SUMMON target … why=directed reason=acquired:directed … item=a97656e0` (A's) naming t3; 0 directed lines with B's `item=412c23ec` |
| SC4 | SAME | B's driven hit on A's wolf: 0 `SUMMON removed`; A's driven hit: `SUMMON removed … body=<A's wolf> cause=dismiss item=dca03407`; B's wolf probed after. (Both hits print the driver's `NO_DAMAGE_EVENT attack_damage=0.000`; the dismiss fired for A's all the same, so the two hits presented the same click.) |
| SC5 | SAME | `SUMMON spawn … item=4702374b`; after the re-mint `SUMMON target … why=directed … item=4702374b` |
| SC6 | SAME | the golem `SUMMON spawn weapon=mini_golem_seeds … health=320.000 damage=50.000`; `SUMMON refused owner=<him> weapon=bone_whistle verdict=REFUSED_FULL max=1 item=-`; 0 `SUMMON spawn` with `weapon=bone_whistle`; one `SUMMONPROBE` (the golem) |
| SH1 | **VOID** | `SH1 SKIPPED no slot of BuildPickerMenu matches name^="Empty this slot"`, after `DRIVE click … slot=28 "Fragment 1: (empty)"`. No dash was cast |
| SH2 | **VOID** | the same `SKIPPED` line |
| SH3 | **VOID** | the same `SKIPPED` line |
| PU1 | SAME | `COOLDOWN start player=<him> key=purify base=600 reduction=0 ticks=600 kind=active`; `PURIFY cast player=<him> allies=1 kinds=self`; `PURIFY cleanse … removed=[slowness]`; ten `PURIFY heal … target=player n=1/10 … n=10/10 amount=10.000`, ticks 619369 to 619549, 20 apart; mana 100.000 then 60.150 two ticks after the cast; exactly 1 `PURIFY cast` in the row |
| PU2 | SAME | the wolf `health=128.000/160.000` before the cast; `PURIFY cast … allies=2 kinds=self,summon`; ten `target=wolf` heals and ten `target=player`; 0 `PURIFY` lines naming a zombie; no `heal-ended`; the wolf `160.000/160.000` after |
| IB1 | SAME | `RAY player=<him> source=boltor/right_click fired=619938 tick=619938 waited=0 length=33.700 planes=2 columns=3`; `PLAYERHIT … source=boltor/right_click … element=kinetic sent=19.000 crit=false` |
| IB2 | SAME | `RAY … source=lapis_staff/right_click fired=620010 tick=620010 waited=0 length=33.700 planes=2 columns=3`; `PLAYERHIT … sent=34.000 crit=false` |
| UB1 | SAME | `ENCHANTS … item=iron_sword … damage=0` before and after 20 driven hits (20 `PLAYERHIT`); `iron_sword has no durability -- it can never break.` |
| UB2 | SAME | `ENCHANTS … damage=100` before; `ENCHANT-CONVERT player=<him> item=iron_sword step=0->2 removed=[unbreaking=2@col2] refunded=1262`; `Enchants changed on your Iron Sword. Refunded 1262 XP.`; `damage=0` after; the no-durability reply; `28 experience levels`, `76 experience points`; Lifetime XP `0 lifetime` before and after |
| UB3 | SAME | `DRIVE break_block Player#breakBlock block=106,201,-4 was=STONE item=iron_pickaxe damage=0->1 broke=true now=AIR` |
| MD1 | SAME, one reading fewer | `MENDING … level=2 picked=7 reached=7 used=7 restored=21 left=0 damage=30->9 max=596`; `MENDING … picked=5 reached=5 used=3 restored=9 left=2 damage=9->0`; no third `MENDING`; points 0, 2, 6; Lifetime XP 19980, 19987, 19996: the scenario reads it after the first orb and after the third, so the 5 and the 4 are read together as 9 (predicted as three readings) |
| EN1 | SAME | `SLOT 7 BOOKSHELF name="Bookshelf Power 0/30" [white, green]` with the three rows, the third `Current discount: 0%`; `SLOT 8 ENCHANTING_TABLE name="Enchanting"` with Ben's four rows, each `[gray]`; no `SLOT 10`, `12`, `14` or `16` line |
| EN2 | SAME | the sword: `SLOT 10 YELLOW_STAINED_GLASS_PANE name="Unique Enchants" [white, yellow]`, `SLOT 12 BLUE_STAINED_GLASS_PANE name="Elemental Enchants" [white, blue]`, `SLOT 14` and `SLOT 16 WHITE_STAINED_GLASS_PANE name="Common Enchants" [white]`; the chestplate: all four `WHITE_STAINED_GLASS_PANE name="Common Enchants"` |
| EN3 | SAME | both pieces: `Pool: growth, mana_bank, mana_battery, protection, recovery, soul_bank`, `Unique pool: ` and `Weapon pool: ` empty; four `ROLLSTATS slot <n>:` lines each (8 in the row), none with a column label; 0 `chronos`, 0 `expanded_quiver` |
| EN4 | SAME | `Pool: looting, power`; `Unique pool: soul_siphon` (READ, `RpgCommand`: that label prints slot 1's pool, the Elemental column) |
| EN5 | SAME | the off-hand clear ran; `  Crit Chance  15%`; `Slot 0 active: Critical II (+10% Crit Chance).`; `  Crit Chance  25%` |
| EN6 | SAME but for brackets | `ENCHANTS … vanilla=looting:3 damage=0 hide_enchants=true` (predicted `vanilla=[looting:3]`: the probe prints no brackets); `LOOTING kill player=<him> mob=zombie level=3` |
| AR1 | SAME | `STAGE accessory equip slot=0 id=brawlers_gauntlet tick=620688 stored=brawlers_gauntlet`, no `REFUSED`; `  Brawler's Gauntlet: +25% Crit Damage, +3 Melee Damage, -10 Max Mana`, no `inactive`; the gauntlet's lore ends `"Rare Artifact" [blue]; "Dev item"`; the Healing Tome's `"Rare Artifact" [blue]`; the Mana Necklace's `"Common Accessory" [white]` |
| AR2 | SAME | `STAGE accessory equip slot=0 id=brawlers_gauntlet tick=620722 stored=brawlers_gauntlet`, no `REFUSED`; the same sheet line |

#### THE THREE VOID ROWS: THE GATE'S DEFECT, NOT THE GAME'S

SH1, SH2 and SH3 each open the Build screen, click a fragment or aspect slot and then click "Empty this slot". **The
picker offers that bucket only when the slot holds something** (READ, `BuildPickerMenu`, the two `if
(equipped.get(slotIndex) != null) choices.add(EMPTY_THE_SLOT);` lines), and his Fire Mage slots were already empty, so
the driver found no such slot and skipped the row. The game did what it does; the rows never presented their condition.
**Shatter Step's hit and cooldown, Second Step and the Ember Step trail are therefore read by no boot.** The gate's
builder wrote the click, the first-pass reviewer did not flag it, and the seat approved it without reading the picker.
By `gate-rows.md` a void row may be re-run; whether it is, is Ben's (stop 5).

#### THE `depth=` IN THREE IGNITE LINES: THE PREDICTION WAS WRONG, AND THE GAME IS AS MASTER WAS

BP4, BP5 and BP8's v8 predicted `depth=1` and printed `depth=2`; every other field of each line is as predicted. The
gate's test built the predicted line by handing a literal 1 to `Ignite.traceLine`, so the depth was DERIVED, not
executed. READ, at this commit and at master `a2189441`: a weapon hit applies Scorch with `accrual.depth() + 1`
(`BukkitCombatant`), which stores 1, and `RpgListeners.onEntityDeath` blasts at the stored depth `+ 1`, which is 2. A
body killed outright by a fire hit blasts at 1 (BP6, k8: as predicted). The burn pool (#647) did not change either line.
**No re-run: the game was not wrong by this stack, and a re-run would print the same.** What it means for the 4-link
chain limit is written to Ben as a finding, his to rule.

#### THE SEAT WAS WRONG

1. **C7's first reading of the game rules read the wrong file.** Before the boot the seat read a `game_rules.dat` that
   was the Nether's or the End's (it is byte-for-byte the two files those dimensions hold now: `spawn_mobs = 1b`,
   `DataVersion 4790`) and recorded `spawn_mobs = 1b` as Ben's change. It was not: the overworld's file in C6's backup
   says `spawn_mobs = 0b`, and the setup's own reply was `Game rule spawn_mobs is already set to false`. C7 above carries
   the backup's reading.
2. **The seat approved three rows that could not run** (above), and three `depth=1` predictions it had not traced
   through the scorch store.

#### THE SEAT'S RULINGS ON THIS BOOT

- **31 rows stand as read.** None failed.
- **SH1 to SH3 are VOID**, by the gate's staging. Their re-run needs a corrected scenario (a new gate file: this one is
  frozen) and another boot, and is asked of Ben.
- **The five wrong words** (three `depth=`, EN6's brackets, MD1's third Lifetime XP reading) change no verdict.
- **Planned damage to Ben 0.000; damage read 0** (0 `HURT` lines).

## NOTES AFTER THE MERGE OF UPDATE 6 (#631, #632, #633 TO #649)

*Appended 2026-12-21 by the seat (the lead session). Nothing above this heading is edited.*

### A. THE SEAT'S RULING ON THE GATE (2026-12-21)

**GATE-sixth-update: RUN on `866309b3` (readings `7c4123ae`). PART A every line SAME. 31 of 34 rows ran. No clause
FAILED. 3 rows are VOID: SH1, SH2 and SH3.** 26 rows read SAME to the letter. 5 rows read SAME in the clause that
tests and carry a wrong word in the prediction, each the gate's error and each approved by the seat: BP4, BP5 and BP8
predicted `depth=1` on an `IGNITE` line that prints `depth=2` (derived, not executed: the gate's test handed a literal
1 to `Ignite.traceLine`); EN6 predicted brackets around `vanilla=looting:3`; MD1 predicted three Lifetime XP readings
and the row takes two. The game was right in each, so by the failed-clause rule no second boot was owed for them.

**SH1 to SH3 are void by the gate's own staging, and that is the seat's miss.** Each clicked "Empty this slot" on a
Fragment slot that was already empty; `BuildPickerMenu` offers that bucket only when the slot holds something, so
each row printed `SKIPPED no slot of BuildPickerMenu matches name^="Empty this slot"` and cast no dash. The builder
wrote the click, the first-pass reviewer did not flag it, and the seat approved the rows without reading the picker.
A void row may be re-run. Asked "Do you want the three Shatter Step rows re-run in one more short boot, or should I
prepare to merge Update 6 as it stands?", **Ben typed: "It will be tested on the live server. good to merge. Right up
a summary of the patch notes"**. So no boot has read Shatter Step's hit or cooldown, Second Step, or the Ember Step
trail. FG2 was answered "yes". 0 `HURT` lines: no damage to Ben. CI on the readings commit read `completed success`
on both runs (after one re-run of the known Maven download failure) before the merge began.

### B. THE MERGE'S RECORD, AS THE SEAT READ IT FROM ORIGIN AFTER THE MERGE

Ben's word: **"good to merge"** (quoted whole in section A). Nineteen squashes on `a2189441`, in the line's order,
each a single-parent commit whose tree equals its PR's original head's tree and whose subject is the one given (read
by the chain after each squash, and again by the seat from the wire after the chain: 19 commits, 0 merges, the 19
subjects EQUAL to the given list):

| PR | squash | tree |
|---|---|---|
| #631 | `8cd97637` | `deff0944` |
| #632 | `0744253e` | `7915d439` |
| #633 | `f1116e11` | `9c03fef0` |
| #635 | `986fb1dd` | `e29d4024` |
| #634 | `e5ff4787` | `8c35c786` |
| #636 | `f1540646` | `99ceeca5` |
| #637 | `9d59de6a` | `03700363` |
| #638 | `fc29b666` | `f3a4280e` |
| #640 | `7ba419be` | `b908124c` |
| #644 | `26ccbf68` | `8d3671c4` |
| #645 | `b882e4c4` | `6e18db33` |
| #639 | `ba99bf20` | `e94c878e` |
| #641 | `950aff76` | `a8eeb63f` |
| #642 | `0bf90837` | `5976e7e4` |
| #643 | `20020ccf` | `44ad6841` |
| #646 | `5bc42475` | `e5cb4aac` |
| #647 | `0c558f27` | `cde43620` |
| #648 | `4062aff9` | `53c2a0a6` |
| #649 | `d29350c1` | `7eec7207` |

`master` is `d29350c1183332fc8082484dec5cd3d618859c4a`; its tree `7eec7207f9a6869e86044a3d64ab36fdfca89626` equals
`gate/sixth-update`'s at `7c4123ae`, the required final tree of the seat's merge approval. #631 needed no rebase (its
base was master's tip). Each of the other 18 was rebased onto the squash below it (`git range-diff`: every commit `=`;
the tree EQUAL before and after), with its base moved to `master` before the rebased head was pushed. The order is the
line's own, as the update's join left it: #635 before #634, #640, #644 and #645 before #639, and #646 after #643.

**BEN'S CI-CARRIED RULE (2026-12-17) was used for 17 of the 19.** #631 was squashed on green checks read on its own
head. #637's original head carried one cancelled, superseded run beside its two green ones, so its CI was not carried:
the chain waited for the rebased head's own checks (`build COMPLETED SUCCESS` twice). After the last squash the push
run on `d29350c1` read `completed success` before the bundle was built.

**THE CHAIN RAN ONCE, WITHOUT A STOP** (started 10:34:08, complete 10:51:58; 0 `STOP` lines before "chain complete", 0
CI re-runs). `scripts/check-absorbed.sh` itself gave every verdict, under a 300-second limit: master had 812 commits
before the first squash, outside the one size (65536 to 65663 bytes of history, 800 commits) at which its here-string
hangs in Git Bash, and the seat executed it once on an unmerged branch before the chain (`control: PASS`, `NOT
ABSORBED`, exit 1, no hang). The script's one-line hardening is still owed (section C). **All 19 PR conversations
carry a verdict with its control line: 19 of 19 `control: PASS` and `ABSORBED` at the PR's own squash, counted before
the delete** (the seat's first count used a pattern that could not match and read 0; the second, with a control, read
19).

**Squash subjects were given explicitly for all 19**, built from the titles as read from the remote with #632's
"(Ben, date)" tail dropped; #649's says what the boot read. **The bodies** were drafted by two read-only helpers from
each PR's body, its diff, the seat's log and the readings; the seat read all 19 and checked a sample of their claims
against the code at each head (test classes named, `purify.yml`'s numbers, `CURRENT_STEP = 2`, `ownsChunk`, #631's
line count) and changed nothing. Where a PR's body was stale at merge time the squash body says the state at the head:
#635's Common pool before #639 removed Unbreaking, #634's held weapons before #639's step 2, and every "nothing was
booted". **The one review a LIGHT PR owes after the boot** was done by the seat from origin for #631, #632, #633 and
#643: no defect.

**Clean-up:** #564 was pointed at `master` first (read back: `master OPEN`). Every one of the 19 PRs read MERGED and
no open PR was stacked on any of their branches (a check with its own control, in a command of its own). Then the 19
branches were deleted on origin in one push (19 "deleted" lines; the wire read 23 heads before and 4 after; 0 of the
19 PRs closed unmerged).

**The live bundle was built on `d29350c1`** by `./scripts/live-bundle.sh` (the seat ran it, 2026-12-21, 10:54:06 to
10:56:35, exit 0): plugin jar SHA-256 `8cdcbde4331b90c41dcbd9c7e0a5049fe9b40a30d89efe353ef6aa78089f9695` (4531171
bytes), CHANGED from update 5's `74cc9b4a`. **Pack sha1 `66ad5c7350423898a116248d98333e78a4ff758a`, 32864 bytes,
CHANGED** from `382ea14f` (31826 bytes): #637 added the Blast Fungus picture and its model (zip SHA-256 `20a42082...`).
`custom.jar` and the PacketEvents jar are byte-identical to the last bundle's; Paper (`26.3.build.273-stable`) and
PacketEvents (`2.14.0`) are its pins. `SERVER-SETTINGS.txt` differs in two lines (READ, by `diff`): the build id on
its first line and `resource-pack-sha1`. So the live server needs the plugin jar swapped, the pack file uploaded
again, and the new `resource-pack-sha1` written into `server.properties`. Ben was told.

### C. OPEN FOR BEN, OR OWED (recorded, not acted on)

- **READ BY NO BOOT, and Ben's to try on the live server:** Shatter Step's hit and cooldown, Second Step, and the
  Ember Step trail (SH1 to SH3 void); a wet mob refusing to burn; a chain of blasts past its first link; Wither from a
  real wither hit; a Kinetic player's reset and its chat line at login; old armour, weapons and shields converting at
  login, with the reroll and the refund; Purify on a party member, and not on a stranger; Looting's extra drops, a
  villager kill's price change and a raid kill; Soul Siphon's 20% roll; a 96-block Focused Beam and where its drawn
  beam stops; Mending on a gliding elytra; a summon-weapon copy dropped and picked up by another player; an Accessory
  refused from the Artifact slot by a click; everything only a client draws (the grey of the empty panes, the
  unbreakable tooltip, the trail, Purify's look and sound), except the Blast Fungus picture, which Ben saw.
- **FOUND BY THE BOOT, OLDER THAN THIS UPDATE, AND BEN'S TO RULE: an Ignite chain ends before four links.** A weapon
  hit stores Scorch at depth 1 and a death blast runs at the stored depth plus 1, so a body scorched by a weapon
  blasts at link 2 (READ: the three `depth=2` lines; the same code on `a2189441`). INFERRED from the read, not
  executed: a survivor scorched by a blast at depth d that later dies of its burn blasts at d plus 2, so some links
  are counted twice. Told to Ben on 2026-12-21 with the seat's recommendation to fix it in update 7; not answered.
- **Told to Ben, not answered (each ships as built):** where a dash's trail and its Second Step's trail overlap, a
  mob is burned by both (20 a second at score 100; the seat recommended 10); Mana Burn's tooltip still reads "+10%
  Scorch and Ignite damage" though it now raises the pool share and the blast's minimum; two copies of a summon weapon
  share one cooldown; at a full limit a cast with another copy replaces the OLDEST summon of that weapon; Looting
  follows the main hand at the moment the mob dies, not the weapon that dealt the hit; a piece taken from a chest
  mid-session stays unconverted (and can still wear) until the next login, `/rpg refresh`, table or grindstone;
  weapons and tools already held do not offer Looting, Critical or Mending; a player holding only an undead weapon
  has max souls 0, so Soul Siphon shows him nothing; the Boltor lost its travel delay with every other beam; three
  things are named "Mending". Carried from update 5 and still unanswered: Cursed Emerald and Lapis Staff at 35 or 32,
  the Crystal Shard Staff's speed, the Cluster Bombs hover, lava and fall damage under Defense, and level Defense and
  the Ward Charm ("We will cover this later").
- **SEAT PLACEHOLDERS, OPEN FOR BEN:** the grey panes carry no name; armour shows four white "Common Enchants" panes;
  "lime" read as the Enchanting name's green; one lore for the Enchanting item with and without gear; "Current
  discount: N%"; a removed Unbreaking replaced by one fresh roll; the refund at the full undiscounted price and its
  line "Enchants changed on your (item). Refunded N XP."; unbreakable gear shows no durability line; Soul Siphon's
  icon and hover; Looting's and Critical's icons and Looting's line; Mending's icon, hover and item order; the Blast
  Fungus carried in `popped_chorus_fruit`; "Artifact slot", "Accessory slot" and their three refusal lines; the recast
  Aspect's name "Second Step" and its description (Ben has not named it); Shatter Step's white name and look; the
  trail's 2-block width, look and `fire_charge` icon; Purify's gold name, description, look and sound; the Kinetic
  reset's chat line.
- **FOR THE LIVE SERVER:** the pack CHANGED (section B), so the pack file must be swapped as well as the jar; a
  player without the pack sees the missing-model cube for the Blast Fungus. Once update 6's jar has run there is NO
  ROLLBACK to update 5's jar: profiles go to schema 6 and saved builds to schema 4, and the older jar refuses both.
  The content follows the jar unless `follow-jar: false` was set by hand in the live `config.yml`.
- **THE REGENERATION BUG'S CAUSE IS STILL UNKNOWN.** The boot read 0 `LOOP stopped ... dead=false`, 0 `REGEN
  untracked` and 0 `REGEN unpaid` lines; the live server's log is where the cause will show.
- **OWED, for the next base:** `scripts/check-absorbed.sh`'s search must not pass the history through a here-string
  (it hangs only when that input is 65536 to 65663 bytes, which master has passed; the fix is one line), and
  `scripts/check-crlf.sh` is to be read for the same limit; a comment at the two `MobDeathSystem` Folia sites exists,
  but which advancements' `killing_blow` predicates a player-sourced kill changes was not read; the review's
  unreached files (#638's 25 changed tests, #639's three new test files, #640's five gate-number restatements, the
  two new gate test classes); `GATE-third-update.md` still cites a test by its old name.
- **OWED, for the next gate's writer:** a click on "Empty this slot" needs a filled slot, so read the picker before
  staging a build (SH1 to SH3); execute a `depth=` or any other printed term, never hand the trace line a literal;
  a body scorched by a weapon blasts at `depth=2`; `vanilla=` prints no brackets; game rules are per dimension, so a
  before-reading names the dimension in its path; a `damage` on a summon is multiplied (40 priced at 320 on a wolf);
  a kill placed inside a pool's last payment writes an unpredicted line.
- **OWED, carried and still waiting for Ben:** PR #566 (his CI-carried merge rule, used again here), #567 and #564;
  `.claude/rules/gate-rows.md` lists `weaponLevelDamage` as a term of every weapon hit; `CLAUDE.md` says Java 25
  while the dev server runs Java 26.
- Ben's dev world after this boot: his profile is at schema 6 and his builds at schema 4 (the backup
  `2026-12-21-pre-sixth-update` is the only way back to update 5's jar); `lifetimeXp` 712668 (the run restored 712607;
  the rest is his own play after it); the overworld's game rules are as before the run. After the run he played for 8
  minutes and ran 26 commands of his own; a later gate's carried state reads his inventory fresh.
- Whether Ben's live server now runs this master is not known to the seat: he updates it himself.
