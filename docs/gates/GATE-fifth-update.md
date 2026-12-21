# GATE — THE FIFTH UPDATE: LEVEL HEALTH TO 500, REGENERATION THAT NEVER STOPS, THE DEFENSE REWORK, THE ELYTRA, THE VOIDREN SET, DISMISS, THE BLAZE LANTERN, MAGE RANGES, BLAST SIZES AND WALLS, THE GEAR SCORE FLOOR, PARTIES, THE BED TELEPORT (2026-12-20)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of update 5 (the seat's brief "G5", 2026-12-20). **Every prediction below was written before any boot.** No boot without
the seat's approval from origin and Ben's own "ready".

**Ben's words on it (word for word, to the seat, 2026-12-20):** asked whether update 5's content is complete, *"yes update
5 is complete"*.

**THE STACK** (each on the one below it): `master` `5f77add2`; the notes PR #611 (`docs/fourth-update-notes`); then #612 to
#629, 18 PRs, whose top is #629 `u5/r-fungus-walls` (`99c2726d`); and this branch, **`gate/fifth-update`**, on it. None
of the 18 has been booted.

**WHAT THIS BRANCH ADDS:** this document; its scenario `paper/src/main/resources/selftest/GATE-fifth-update.yml` and its
`index.yml` line; `GateFifthUpdateCommandTest` and `GateFifthUpdateNumbersTest`; the shared tests' counts (100 to 101 gates,
897 to 938 scenarios (937 before amendment 1 added VS3), and `ClickLabelLintTest`'s list of ids no weapon file names, which gains `diamond_helmet` and
`elytra`; and `SelfTestWeaponIdsTest`'s fourth pinned gate, VS5's one give of the deleted `voidren_eye`, pinned exactly as the last gate's VE rows are); one dated block in `docs/PLAYTEST.md`. **No driver and no probe is added** (the brief allowed two read-only
probes; no row needed one). No other main source changes.

**GAME MODE: SURVIVAL THROUGHOUT.** No row is read in creative. The run refuses any other mode (`SelfTestGuard`, READ).
Every AUTO reading is a reading of the SERVER, never of the client.

**BEN'S TIME (an ESTIMATE from the scenario's own waits, `GateFifthUpdateNumbersTest.bensTime_theWaitsClock`, EXECUTED):**
`/rpg selftest fifth-update`: **The waits sum to 3376 ticks** (168.8 s; 3292 before amendment 1 added VS3), by family:

| family | ticks |
|---|---|
| setup | 40 |
| LH | 142 |
| RG | 134 |
| LC | 42 |
| BL | 599 |
| SD | 165 |
| VS | 403 |
| DF | 224 |
| EL | 145 |
| GF | 60 |
| MR | 485 |
| BF | 134 |
| CB | 87 |
| PT | 48 |
| BT | 668 |

A non-wait step costs no tick, so the run itself is under 3 minutes; with his login, the typing, the one answer and the
row starts, **about 5 minutes of Ben's time** (the margin is an ESTIMATE; the waits are executed). Well under the brief's
15 minutes.

**THE ASK: ONE, ASK1, inside BL3,** while he rides the blaze, after its bursts have fired and before he is dismounted. A
`tell:` first: *"You are riding the blaze now. Watch its shots at the zombie in front of you for a few seconds: a question
about them comes next."* Then the seat's question, word for word: **"Did you see a small fireball flying with each of the
blaze's shots?"** (the step is `ask: "1 3600 words Did you see a small fireball flying with each of the blaze's shots?"`,
ending at the question mark: the `words` mode appends its own answer instruction, READ by the reviewer; amendment 1, A4,
2026-12-20). Nothing else is asked of him. No row asks anything of his
hands.

## THE ONE BOOT: ONE COMMAND

1. PART A, nobody online: R0.
2. **`/rpg selftest fifth-update`**, typed by Ben ALONE. Every row is AUTO, driven, staged by itself, on the pad.
3. Then `/stop`, and nothing else.

No frozen scenario is run by this boot, and none is edited.

## WHAT THE RUN LEAVES MOVED (READ, `SelfTestSnapshot`: none of these is saved or restored)

- **His respawn point** is left FORCED at the pad's middle block, F (BT1 and BT3 each run `spawnpoint @s ~ ~ ~` there; the
  snapshot does not save a respawn point). If he dies after the run, he wakes on the selftest pad, not at his bed or the
  world spawn, until he sleeps in a bed or sets one. The pad is not removed at a run's end (READ by the seat), so F is a
  standable block.
- **His food level and exhaustion** (only saturation is put back). LH2 and RG1 pin his saturation at 0, so regeneration's
  own exhaustion and vanilla's can lower his food bar.
- **His quiver** (not captured by the snapshot; no row here shoots a bow, so it should not move: INFERRED).
- **His vanilla statistics** (the hits on his wolf, the blocks walked by the bed teleport, the XP orb picked up).
- **His vanilla advancements:** the run gives him vanilla items (an elytra, a phantom membrane, a shield, diamond and leather
  armour) and he picks up an XP orb, so an item-triggered advancement may be granted. **Which ones is UNCHECKED.**
- **His party:** none. The setup runs `p leave` and every PT row ends in no party (`p disband`, or a refused invite that
  makes none); the run's end also leaves any party (READ, `SelfTestRun.end`'s `party=` restore line).
- **One chat broadcast:** LC2's level-up, `✦ <him> reached Level 8!`, goes to everyone online and the console. Only he is
  online.
- His level and Lifetime XP, his vanilla XP bar, his armour, inventory, accessories, class, mana, saturation, the trace
  switch, night, weather, difficulty, the three gamerules (`spawn_mobs`, `spawn_phantoms`, `fall_damage`) and every block a
  row saved: put back (READ, `SelfTestSnapshot`). His summons are removed at the run's end (`SelfTestRun.end`).

## UNREAD HERE, AND WHAT HOLDS EACH (the seat's G8)

Every test named here is a file at this head (`GateFifthUpdateCommandTest.everyTestTheGateNamesExists`). Where nothing
holds a claim, it says so.

- **#612, dismiss:** a right weapon in the OFF hand, an empty hand, another player's click, and the mounted dismiss. WHY:
  his hands and a second player. Held by `SummonDismissTest` and `SummonDismissWiringTest`.
- **#613, VS3s (his own sword on the Eye): UNREAD.** WHY, READ (javap, the pinned 26.3 server jar's `Guardian.hurtServer`,
  offsets 0 to 63): a guardian that is not moving calls THORNS (2.0) on a living DIRECT attacker before `Monster.hurtServer`
  runs. That thorns event IS cancelled before any pricing: `RpgListeners.onSummonDealtThorns` (LOWEST) cancels every THORNS
  event whose damager is a summon (`SummonWorldDamage.refusesDealt`; READ by the seat, the reviewer and CC; amendment 1,
  A3). It stays unread because that cancel is the ONLY thing between a sword click and a hit on him, no test executes
  its failure's price, and the seat adds no priced row to this gate. VS3 reads "cannot be hurt" with no attacker instead.
  Held by `SetSummonTest` and `ArmorSummonDriverWiringTest`. **Also unread for
  #613:** the Eye's plate text (`[n]` absent): the server reports no plate text to the log; VS1 binds the seed line
  (`gs=-`) that the plate is built from (READ, `MobNameplateManager`, #628). Held by `SummonNameplateScoreTest`.
- **#614:** the dragon's reward of three epics. WHY: the fight. Held by `VoidrenEyeDeletedTest` and
  `FightRewardContentTest`. VS5 reads the refusal.
- **#615:** a successful invite, `/p join`, `/p kick`, a member who is not the leader. WHY: a second player. Held by
  `PartyBookTest`, `PartyWordsTest` and `PartyWiringTest`. A line in `docs/PLAYTEST.md`.
- **#616:** whether the client DRAWS the blaze full size and the bolt's fire charge (ASK1 asks the second); the ride's
  flight. WHY: a client's drawing; his hands. Held by `SummonFireballTest`, `SummonSaddleBurstTest`,
  `SaddleFireballWiringTest` and `SummonLoaderFireballTest`.
- **#617:** a crafted and a dropped item. WHY: GF1 reads the give route; the craft and the drop share `stampOnAcquire`
  (READ). Held by `GearScoreTest` and `GearScoreWiringSignatureTest`.
- **#618:** gliding wear and the stop at 1 use left. WHY: a glide. Held by `ElytraPieceTest`, `ElytraContentTest` and
  `ArmorDurabilityWiringTest`. A line in `docs/PLAYTEST.md`.
- **#619, DR, the drop rates: UNREAD by any boot row** (no boot can read a 1 in 100 roll). The three chances are bound on the
  shipped file by `GateFifthUpdateNumbersTest.dr_theThreeChances_onTheShippedFile`: `mob_death:skeleton` bone_club 0.01,
  `mob_death:blaze` blaze_lantern 0.01, `mob_death:piglin_brute` clump_of_gold 0.025; R0e's world-drops line keeps its 16
  rules for 16 sources. Held by `WorldDropsTest`, `WorldDropContentTest` and `WorldDropForceTest`.
- **#620, LC3, the chat line's format: UNREAD.** WHY, READ: no selftest step sends a chat message (the verb list in
  `Scenario.Verb`; `cmd` is `performCommand`, never `chat`). Held by `LevelChatTest` and `LevelChatWiringTest`. LC2 reads
  the level-up broadcast. A friend's level-up: a second player. The first line of his try-it list in `docs/PLAYTEST.md`.
- **#621, BT2 (no respawn point: no entry): UNREAD.** WHY, READ: no command the scenario can send clears a respawn point
  (`spawnpoint` always sets one), and the snapshot does not save one. A real bed broken, a respawn anchor, another world.
  Held by `WaypointBookTest`, `WaypointWordsTest`, `ChannelBookTest`, `RiftsAndPylonsScreenTest` and `WaypointPaperTest`.
- **#623, RG2 (the `REGEN idle` and `REGEN resumed` lines): UNREAD.** WHY, READ (`HealthRegenSystem`, #623): the loop
  idles only when it finds him dead or not valid; full health is `REGEN full`, never idle. A staged death is forbidden.
  **The respawn restart: UNREAD** (a death). Held by `HealthRegenSystemTest`, `RegenLinesTest`,
  `EntityTaskTargetStoppedTest`, `OnlinePlayerTaskTargetTest` and `RepeatingTaskStoppedInactiveTest`. The whole-run
  absences below still read the bug's trigger lines.
- **#624:** what the beams DRAW past 32 blocks. WHY: a client's drawing. Held by `KnellBeamContentTest`,
  `CursedEmeraldContentTest`, `LivingLanternContentTest`, `CrystalShardStaffContentTest` and `LivingLanternFlightTest`.
- **#625 and #629, BF3, BF4 and BF5: UNREAD.** BF3 (a body flush against the wall's face, the chunk on that face) and BF5
  (a chunk set off by a body in a one-block doorway) need the chunk's REST POINT on a block face, and no step places a
  chunk: the throw's flight decides it (READ, the fused projectile's flight; the frozen `GATE-blast-fungus` measured its rest
  points on level ground only). BF4 (half behind a block, its head line clear): from a rest point at floor level, every
  line to a body inside 2.55 crosses a one-high block in front of it below 1.0 at the block's near edge (INFERRED, the
  geometry of a centre under 0.25 high and an eye at 1.74 over 2.4 blocks), so no staging has its head clear and its feet
  blocked. Held by `BlastFungusSightTest`, `BlastFungusSightContentTest`, `ClusterBombsTest`, `ClusterBombsContentTest` and
  `BlastFungusContentTest`. The slab and the fence are lines in `docs/PLAYTEST.md`.
- **#626:** the Level menu's squares and summary (`+400 Max Health`). WHY: no step reads that screen's lore in this gate
  (a `dump: menu` could; not selected by the brief). Held by `LevelBonusTest`, `LevelBonusLinesTest` and `LevelWordsTest`.
- **#627:** that Defense still cuts a hit as before. WHY: a hit on him. Held by `DefenseReworkTest`,
  `DefenseReworkContentTest`, `ProtectionTest` and `ArmorSetBonusTest`.
- **#628:** a summon in the Nether and in the End (the score a world would seed). WHY: another world. Held by
  `MobSeedingScoredTest` and `SummonNameplateScoreTest`. BL1 and VS1 read `gs=-` on the pad.
- **EVERYTHING A CLIENT DRAWS:** the blaze's size as he sees it, the bolt's fire charge (ASK1), the fireball, the beams'
  ends, the Eye's size. `dump: held` and `dump: menu` log the lore as the SERVER built it.
- **The LIGHT PRs get no rows of their own** (`gate-tiers.md`): #614, #617, #619, #622, #624, #625. #617, #622, #624 and
  #625 are read here anyway because the seat's brief selected them (GF1, BL2, MR, BF1 and CB1).

## FROZEN ROWS THIS STACK MAKES STALE (listed, NOT edited)

Each pattern was searched over `docs/gates/` and the scenarios, and each search's positive control is a hit it must make.

- **`GATE-enchant-columns`' Living Lantern row at 30 blocks** (its F at 30 east, "the shot ends at 28.0 of travel"): #624
  makes the lantern reach 35, so F is now reached.
- **`GATE-blast-fungus` BF3, BF4, CB1, CB2 and CB3, and `GATE-blast-fungus-r0b.ps1` line 37** (`ValueLine $cb '  radius:
  5'`): #625 makes the small blast 2.25 and the big 3.25; #629 adds the wall rule. Control: the line 37 hit itself.
- **Every gate that assumes level 50 is 350 maximum health** (#626: it is 500). Searched by `350(\.000)?/350|/350\.000|Max
  Health 350` (control: `GATE-first-update`'s `health=350.000 … customHP=350.000/350.000`): 31 gates, `boltor-recipe`,
  `breacher-rework`, `breacher`, `dragon-blast-2`, `dragon-blast`, `dragon-blink`, `dragon-bodies`, `dragon-fix`,
  `dragon-knell-3`, `dragon-knell-4`, `dragon-skreel`, `enchant-columns`, `fight-down`, `fight-end`, `fight-ring`,
  `fight-rules`, `first-update`, `focused-beam`, `implosion-drag`, `knell-beam`, `living-lantern`, `mage-guaranteed`,
  `paper-26.3`, `playtest`, `second-update`, `slingshot-R`, `summoner`, `third-update`, `vanilla-bows`, `void-implosion`,
  `wolf-enchants`. Not every hit is a level-50 prediction (some are a saved health figure); each is stale where it predicts
  his maximum at 50.
- **`GATE-armor-sets` AS6, AS7, AS8 and its tooltip table** (#627: a piece away from score 100 now reads `(base + 25 +
  Protection) x score / 100 - 25`, and a set's Defense scales with the average score).
- **`GATE-tools` TL5 and TL6** (#627's Defense on the minted and converted armour, and #618's elytra conversion beside them).
- **`GATE-third-update` AR1c** (`GearScore.scaledDefense(7, s)` on golden leggings: #627 changed the formula).
- **`GATE-summoner`'s seed-line rows** (`MOBSEED … wolf gs=- source=passive`, still true) **and every row that names the
  Voidren Eye WEAPON** (#614 deleted it; search `voidren_eye`, control: `GATE-fourth-update.md`'s VE rows): **the last
  gate's VE1, VE2 and VE3** read a weapon that no longer exists.
- **`GATE-blaze-lantern`'s size and range rows** (`scale=0.500`, the 24-block reach: #616 made it 1.0, #622 35). Search
  `scale=0\.500` (control: `GATE-blaze-lantern.md`; also `GATE-enchant-changes`, `GATE-mini-golem` and `GATE-wolf-enchants`,
  whose hits are other summons' and NOT stale).
- **Every row that reads a drop chance #619 moved** (the Bone Club's and the Blaze Lantern's 0.025, the Piglin Belt's 0.15).
  Searched by `0\.025|1 in 40` (control: `GATE-fourth-update.md`'s "a 1 in 40 roll" for the Blaze Lantern's drop, which is
  now 1 in 100). The other hits (`drag-additive`, `implosion-drag`, `mining-spike`, `second-update`, `void-implosion` and the
  slingshot R0b scripts) are other quantities.
- **The Knell Beam's 40-block rows** (#624: 35). Search `range 40|40 blocks` (control: `GATE-knell-beam.md`).
- **Searched and found nothing:** `Try /party create first` (#615 removed the line; no gate read it), `Rare Elytra` and
  `minecraft:elytra` (no frozen gate reads an elytra), `Defense: 60` / `Defense: 69` (no frozen gate read a score-400
  diamond helmet).

## THE CLOCK (READ)

- Every wait is a real wait on his own scheduler; a row's ticks are the file's own waits
  (`GateSolarDivergenceNumbersTest.clock`). **A non-wait step costs no server tick** (READ, `SelfTestRun.advance`).
- **No clause here binds a tick count** except RG1's count of four or five steps in a 100-tick wait (the loop's period is 20,
  so five firings, or four when one lands on a probe's own tick; never six: amendment 1, A2). The ticks a line carries are REPORTED.

## WHAT BEN TYPES

**PART A needs nothing from Ben, and he is not online for it.** Then, after "R0 PASSED": **he logs in and types `/rpg
selftest fifth-update`.** A line tells him to keep his hands off and that one question will come while he rides a blaze.
The rows change his level many times, put armour on and off him, summon a blaze, a wolf and an Eye, set him on the blaze,
open the enchanting table and the anvil, put a wall of stone beside him and take it down, make and leave a party, and
teleport him to the pad's middle by the bed teleport. A last line says the gate is done. Then `/stop`.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

C1. The seat's approval of this gate from origin; Ben's own "ready".
C2. **The heads:** `git ls-remote --heads origin` for `u5/r-fungus-walls` and `gate/fifth-update`, each EQUAL to what the
    seat diffed; CI green on each head by its head commit. `git status --porcelain` prints nothing; `git rev-parse HEAD`
    equals `gate/fifth-update`'s.
C3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
C4. **No JVM:** the `java.exe` count is 0 (a killed dev server leaves two `java.exe` holding the jar); `tail` 0.
C5. **The baseline log** copied before the boot rotates it, sizes equal, its `[Rpg] Build:` line quoted.
C6. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-fifth-update`, with file and copy counts; his profile file's SHA-256 and
    `lifetimeXp`, read again after.
C7. **The world's saved difficulty, time and weather, before and after.** The world's own saved difficulty wins over
    `server.properties` (it read PEACEFUL once and voided two runs); read it and, if it is peaceful, set it before the run.
    The setup sets difficulty normal, night and clear, and the snapshot puts each back. **And the `fall_damage` gamerule,
    before and after:** the setup sets `gamerule fall_damage false` (the safety belt under BL3's and BL4's dismounts and
    BT's 0.1-block arrival), and the snapshot saves and restores it (READ).
C8. **THE CONTENT IS MADE THE JAR'S: the boot command is `./scripts/dev-server.sh --refresh-content`.** READ, the script:
    it deletes `run/plugins/Rpg/content` only, so the plugin copies every content file fresh from the jar; players, config
    and the world are kept. **WHAT A BOOT WITHOUT IT WOULD PRINT, from a data folder that still holds this stack's old
    files** (the dev server keeps old content files):
    - **a leftover `weapons/voidren_eye.yml`:** it loads (the old file is valid content), so the main `Loaded … weapons`
      line reads **45 weapons**, not 44, and `/rpg give voidren_eye` would mint it (VS5 would then give an item and read
      no refusal). No warning names it (READ, `WeaponLoader`: a valid file is never refused).
    - **the old `loot/world/drops.yml`:** the same `16 rules for 16 sources` line (the old file has the same rules at the
      old chances), so R0 cannot tell it; only the file's `chance:` values can (C8's own check: `grep -n chance:` on the
      data folder's copy must read 0.01, 0.01 and 0.025 on the three rules).
    - **the old `weapons/blast_fungus.yml` and `enchants/cluster_bombs.yml`:** both load clean at radius 3 and 5 with no
      `needs_sight`, so BF1's b2 and CB1's c2 would be HIT and BF2's b3 hit through the wall. No warning (READ, the loaders
      take both keys as optional).
    - **an old `summons/blaze_lantern_blaze.yml`:** scale 0.5, range 24, no `ride.fireball`: BL1 would read `scale=0.500`
      and BL4 no `SUMMON fireball`.
    - **no `armor/voidren.yml` or `armor/elytra.yml`:** the main line's armor count would read 32, not 37.
    **Any of those on THIS boot is a stale folder, not a defect: STOP, re-run with `--refresh-content`.**
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed
    jar's mtime NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line. **The
    server's `Done` line is read only in that `latest.log`, the one whose first line is newer than the deployed jar.**
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read**; his first `joined the game` time beside it.
C12. **His level and every gear score are the scenario's, never asked of him:** `/anvil` needs 7 and `/enchanting` 10;
    the setup stages 13 (then 40 ticks) and every row that reads or prices by his level stages its own; the snapshot puts
    his own back.
C13. Ben types the one command.
C14. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the
    feeder stopped and counted (step 9a). His profile and the world read again against the backup; every field that moved
    is named. **EXPECTED TO MOVE, named, not findings:** `lastSeenEpochMillis`, `mana`, `health`; and, in the world's
    player data, his respawn point (now the pad's F), his food level and exhaustion, his vanilla statistics, and any
    vanilla advancement the run granted (WHAT THE RUN LEAVES MOVED).
C15. **THE WHOLE-RUN CLAUSE, read from the log after `/stop`, over every line from `SELFTEST fifth-update setup START` to the
    run's last line** (#623's three lines that name the regeneration bug's trigger; their shapes READ, `RegenLines`):
    - **0** lines matching `LOOP stopped name=.* dead=false` (`LOOP stopped name=%s player=%s dead=%b valid=%b health=%.3f
      mode=%s world=%s tick=%d`);
    - **0** lines beginning `REGEN untracked player=` (`REGEN untracked player=%s health=%.3f mode=%s world=%s tick=%d`);
    - **0** lines beginning `REGEN unpaid player=` (`REGEN unpaid player=%s tracks=%b rate=%.3f current=%.3f max=%.3f
      saturated=%b tick=%d`).
    - **THE POSITIVE CONTROL for the search:** the same search, run for `REGEN rate=`, must find exactly the THREE lines
      RG1's three `probe_regen` steps write (`REGEN rate=%.3f saturation=%.1f customHP=%.3f/%.3f`, READ,
      `SelfTestDrivers.probeRegen`). A search that finds 0 of those is blind, and the three absences are VOID.

## PART A — THE DEV BOOT, NOBODY ONLINE. IF ANY R0 FAILS, STOP

- **R0c:** `[Rpg] Build: <sha>`, `gate/fifth-update`'s head, shortened, and the tree it was built from named. Not `-dirty`,
  not `unknown`. **Not predictable before the commit that carries this line; read against C2.**
- **R0d, THE JAR'S BYTES** (`unzip -p` of the DEPLOYED jar, piped to `sha256sum`, beside the checked-out or built file),
  **PREDICTED EQUAL** in each pair: `selftest/GATE-fifth-update.yml`; and, beside `paper/target/classes` or
  `core/target/classes`, the classes this stack adds or reshapes that the scan reads, one for each the seat named:
  `io/github/butterflysmp/rpg/core/combat/BurstSight.class` (the walls, #629),
  `io/github/butterflysmp/rpg/core/mob/MobSeeding.class` (no score on a summon, #628),
  `io/github/butterflysmp/rpg/core/weapon/GearScore.class` (`armorDefense`, `protectionOnPiece`, `setDefense` and
  `dropScore`: members only #627 and #617 have),
  `io/github/butterflysmp/rpg/paper/waypoint/WaypointService.class` (the bed teleport, #621),
  `io/github/butterflysmp/rpg/core/party/PartyWords.class` (the party list, #615),
  `io/github/butterflysmp/rpg/paper/profile/LevelChat.class` and
  `io/github/butterflysmp/rpg/paper/profile/LevelUpAnnouncer.class` (the chat format and the level-up, #620),
  `io/github/butterflysmp/rpg/paper/health/HealthRegenSystem.class` and `io/github/butterflysmp/rpg/paper/health/RegenLines.class`
  (the regeneration loop, #623), `io/github/butterflysmp/rpg/core/progression/LevelBonus.class` (#626),
  `io/github/butterflysmp/rpg/core/summon/SummonFireball.class` (#616) and
  `io/github/butterflysmp/rpg/core/summon/SummonDismiss.class` (#612). **The class paths are READ from the source tree's
  package lines at this head; a path the jar does not hold is an R0 failure, not a renamed class.**
- **R0e, THE CONTENT LINES, ON A DEV BOOT.** Each line below, `[Rpg] ` and the timestamp stripped, **EQUAL** to what the
  boot prints, each once. The first is the PACK line (R0g, `GateFifthUpdateNumbersTest.r0_thePackLine`); the next ten were
  printed by the dev-on walk (`GateSecondUpdateNumbersTest.devOnLoadedLines`), run by
  `GateFifthUpdateNumbersTest.r0_theDevLoadedLines_atThisHead`; the durability, repair and world-drop lines by the shipped
  loaders on the shipped files, `r0_theDurabilityRepairAndWorldDropLines` (each the plugin's own call, READ,
  `RpgPlugin.onEnable`). Copied from the executed output, not retyped:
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
  `Loaded 35 abilities, 76 visuals, 5 statuses, 7 elements, 50 enchants, 28 pools, 8 fragments, 7 aspects, 44 weapons, 2 shields, 37 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`
  `Loaded durability: common 596 uncommon 988 rare 1365 epic 2051 legendary 3862 exotic 5680`
  `Loaded repair: 9 families, 6 items, 24 materials`
  `Loaded world drops 'drops': 16 rules for 16 sources [barter, chest:bastion_bridge, chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure, chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply, chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:blaze, mob_death:piglin_brute, mob_death:skeleton]`
  What the seat named, in them: **44 weapons** (one fewer than the last gate's 45: the Voidren Eye weapon is deleted, #614);
  **37 armor** (the last gate's 32, plus the four Voidren pieces, #613, and the elytra, #618); **4 summons** (the Voidren
  Eye's summon is kept, now the set's); **50 enchants**; **76 visuals** (73 plus the fireball's three, #616); the
  **repair table's 6 items and 24 materials** (the elytra and its phantom membrane, #618); the **world drops: 16 rules for
  16 sources**, unchanged in count by #619; the fight's line with its **reward clause** (`reward from 'dragon_fight'`, whose
  epic pool now holds three, #614: READ, `content/loot/cascade.yml`). **0 `Skipping malformed` lines.**
- **R0g, THE PACK:** `[Rpg] ` then the PACK line above. `[Rpg] PACK server=none required=false hash=absent`; 0 `[Rpg]`
  WARNING lines beginning `PACK`.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 938 scenarios across 101 gates [melee-cell, …,
  fourth-update, fifth-update]`: 897 across 100 before it, plus this gate's 41 rows (its setup is not a scenario;
  `GateFifthUpdateNumbersTest.r0_theSelftestCount`, EXECUTED).
- **R0i, NAMED ABSENCES, before his join:** **0** lines matching `WARN]|Refusing|Skipping|SEVERE`; **0** `[Rpg]` WARN;
  **0** stack traces naming our package; **0** `DRIVE`, `SUMMON`, `LEVELUP`, `CHANNEL` lines. **A prediction no test
  executes.**
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT**: every command of the table below, in its order,
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (170 console lines between the
  brackets, 172 in all; 168 and 170 before amendment 1 added VS3's two commands). **PREDICTED:** 2 `[Server]` lines; **exactly 1 parse reply** after `Done`, the control's
  (`Expected double`); **0** of our rows a parse error (their replies REPORTED: each of ours that needs a player answers
  `Players only.` or its like). **A parse error on any form is an R0 failure: STOP.**
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (169), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-fifth-update.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 169 (108 vanilla, 61 ours: `rpg …`, `p …`, `party …`,
`anvil`, `enchanting`, `rifts`; `GateFifthUpdateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim`
asserts the count). "NEW TO ANY BOOT": no other scenario file sends the string (`comm -23` against the 100 others, 1441
strings, EXECUTED 2026-12-20, recounted after amendment 1): 88 (86 before VS3's two `damage` commands).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `anvil` | `anvil` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 2 | `damage @e[type=minecraft:guardian,distance=..8,limit=1,sort=nearest] 4 minecraft:fall` | `execute if entity @s run damage @e[type=minecraft:guardian,distance=..8,limit=1,sort=nearest] 4 minecraft:fall` — **NEW TO ANY BOOT** |
| 3 | `damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 4 minecraft:fall` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 4 minecraft:fall` — **NEW TO ANY BOOT** |
| 4 | `enchanting` | `enchanting` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 5 | `execute align xz positioned ~-1.5 ~ ~0.5 run tp @e[tag=b4,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~-1.5 ~ ~0.5 run tp @e[tag=b4,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 6 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 7 | `execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=f1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=f1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 8 | `execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=z3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=z3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 9 | `execute align xz positioned ~10.5 ~ ~2.5 run tp @e[tag=f2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~2.5 run tp @e[tag=f2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 10 | `execute align xz positioned ~10.5 ~ ~6.5 run tp @e[tag=f3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~6.5 run tp @e[tag=f3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 11 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=b1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=b1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 12 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=b3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=b3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 13 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:blaze,distance=..16,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:blaze,distance=..16,limit=1,sort=nearest] ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 14 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` |
| 15 | `execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=b2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~3.5 ~ ~0.5 run tp @e[tag=b2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 16 | `execute align xz positioned ~30.5 ~ ~0.5 run tp @e[tag=z1,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~30.5 ~ ~0.5 run tp @e[tag=z1,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 17 | `execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=m1,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=m1,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 18 | `execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=m2,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=m2,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 19 | `execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=m3,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=m3,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 20 | `execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=m4,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=m4,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 21 | `execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=m5,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=m5,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 22 | `execute align xz positioned ~37.5 ~ ~0.5 run tp @e[tag=m6,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~37.5 ~ ~0.5 run tp @e[tag=m6,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 23 | `execute align xz positioned ~37.5 ~ ~0.5 run tp @e[tag=m7,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~37.5 ~ ~0.5 run tp @e[tag=m7,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 24 | `execute align xz positioned ~42.5 ~ ~0.5 run tp @e[tag=z2,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~42.5 ~ ~0.5 run tp @e[tag=z2,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 25 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=e6,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=e6,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 26 | `execute positioned ~-2 ~-1 ~-2 run kill @e[type=minecraft:experience_orb,dx=4,dy=3,dz=4]` | `execute if entity @s run execute positioned ~-2 ~-1 ~-2 run kill @e[type=minecraft:experience_orb,dx=4,dy=3,dz=4]` — **NEW TO ANY BOOT** |
| 27 | `fill ~1 ~ ~-2 ~1 ~2 ~2 minecraft:air` | `execute if entity @s run fill ~1 ~ ~-2 ~1 ~2 ~2 minecraft:air` — **NEW TO ANY BOOT** |
| 28 | `fill ~1 ~ ~-2 ~1 ~2 ~2 minecraft:stone` | `execute if entity @s run fill ~1 ~ ~-2 ~1 ~2 ~2 minecraft:stone` — **NEW TO ANY BOOT** |
| 29 | `fill ~8 ~ ~-1 ~10 ~2 ~-1 minecraft:air` | `execute if entity @s run fill ~8 ~ ~-1 ~10 ~2 ~-1 minecraft:air` — **NEW TO ANY BOOT** |
| 30 | `fill ~8 ~ ~-1 ~10 ~2 ~-1 minecraft:stone` | `execute if entity @s run fill ~8 ~ ~-1 ~10 ~2 ~-1 minecraft:stone` — **NEW TO ANY BOOT** |
| 31 | `gamerule fall_damage false` | `execute if entity @s run gamerule fall_damage false` |
| 32 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 33 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 34 | `give @s minecraft:phantom_membrane 1` | `execute if entity @s run give @s minecraft:phantom_membrane 1` — **NEW TO ANY BOOT** |
| 35 | `item replace entity @s armor.chest from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.chest from entity @s weapon.mainhand` |
| 36 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 37 | `item replace entity @s armor.feet from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.feet from entity @s weapon.mainhand` |
| 38 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 39 | `item replace entity @s armor.head from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.head from entity @s weapon.mainhand` |
| 40 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 41 | `item replace entity @s armor.legs from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.legs from entity @s weapon.mainhand` |
| 42 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 43 | `item replace entity @s weapon.mainhand from entity @s armor.head` | `execute if entity @s run item replace entity @s weapon.mainhand from entity @s armor.head` — **NEW TO ANY BOOT** |
| 44 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 45 | `item replace entity @s weapon.mainhand with minecraft:elytra` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:elytra` — **NEW TO ANY BOOT** |
| 46 | `item replace entity @s weapon.mainhand with minecraft:elytra[damage=216]` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:elytra[damage=216]` — **NEW TO ANY BOOT** |
| 47 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 48 | `kill @e[tag=b1,distance=..48]` | `execute if entity @s run kill @e[tag=b1,distance=..48]` |
| 49 | `kill @e[tag=b2,distance=..48]` | `execute if entity @s run kill @e[tag=b2,distance=..48]` — **NEW TO ANY BOOT** |
| 50 | `kill @e[tag=b3,distance=..48]` | `execute if entity @s run kill @e[tag=b3,distance=..48]` |
| 51 | `kill @e[tag=b4,distance=..48]` | `execute if entity @s run kill @e[tag=b4,distance=..48]` — **NEW TO ANY BOOT** |
| 52 | `kill @e[tag=c1,distance=..48]` | `execute if entity @s run kill @e[tag=c1,distance=..48]` |
| 53 | `kill @e[tag=c2,distance=..48]` | `execute if entity @s run kill @e[tag=c2,distance=..48]` |
| 54 | `kill @e[tag=c3,distance=..48]` | `execute if entity @s run kill @e[tag=c3,distance=..48]` — **NEW TO ANY BOOT** |
| 55 | `kill @e[tag=e6,distance=..48]` | `execute if entity @s run kill @e[tag=e6,distance=..48]` — **NEW TO ANY BOOT** |
| 56 | `kill @e[tag=f1,distance=..48]` | `execute if entity @s run kill @e[tag=f1,distance=..48]` — **NEW TO ANY BOOT** |
| 57 | `kill @e[tag=f2,distance=..48]` | `execute if entity @s run kill @e[tag=f2,distance=..48]` — **NEW TO ANY BOOT** |
| 58 | `kill @e[tag=f3,distance=..48]` | `execute if entity @s run kill @e[tag=f3,distance=..48]` — **NEW TO ANY BOOT** |
| 59 | `kill @e[tag=m1,distance=..48]` | `execute if entity @s run kill @e[tag=m1,distance=..48]` — **NEW TO ANY BOOT** |
| 60 | `kill @e[tag=m2,distance=..48]` | `execute if entity @s run kill @e[tag=m2,distance=..48]` — **NEW TO ANY BOOT** |
| 61 | `kill @e[tag=m3,distance=..48]` | `execute if entity @s run kill @e[tag=m3,distance=..48]` — **NEW TO ANY BOOT** |
| 62 | `kill @e[tag=m4,distance=..48]` | `execute if entity @s run kill @e[tag=m4,distance=..48]` |
| 63 | `kill @e[tag=m5,distance=..48]` | `execute if entity @s run kill @e[tag=m5,distance=..48]` |
| 64 | `kill @e[tag=m6,distance=..48]` | `execute if entity @s run kill @e[tag=m6,distance=..48]` |
| 65 | `kill @e[tag=m7,distance=..48]` | `execute if entity @s run kill @e[tag=m7,distance=..48]` |
| 66 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 67 | `kill @e[tag=z1,distance=..48]` | `execute if entity @s run kill @e[tag=z1,distance=..48]` |
| 68 | `kill @e[tag=z2,distance=..48]` | `execute if entity @s run kill @e[tag=z2,distance=..48]` — **NEW TO ANY BOOT** |
| 69 | `kill @e[tag=z3,distance=..48]` | `execute if entity @s run kill @e[tag=z3,distance=..48]` — **NEW TO ANY BOOT** |
| 70 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 71 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 72 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 73 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 74 | `p create` | `p create` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 75 | `p disband` | `p disband` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 76 | `p invite BaronVonYeetus` | `p invite BaronVonYeetus` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 77 | `p invite nobody_g5` | `p invite nobody_g5` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 78 | `p leave` | `p leave` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 79 | `p list` | `p list` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 80 | `party list` | `party list` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 81 | `rifts` | `rifts` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 82 | `rotate @s -90 0` | `execute if entity @s run rotate @s -90 0` |
| 83 | `rpg durability set 0` | `rpg durability set 0` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 84 | `rpg durability set 1364` | `rpg durability set 1364` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 85 | `rpg durability set 683` | `rpg durability set 683` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 86 | `rpg enchant active 0 0` | `rpg enchant active 0 0` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 87 | `rpg enchant candidate 0 cluster_bombs` | `rpg enchant candidate 0 cluster_bombs` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 88 | `rpg enchant candidate 0 protection` | `rpg enchant candidate 0 protection` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 89 | `rpg enchant clear` | `rpg enchant clear` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 90 | `rpg enchant level 0 0 1` | `rpg enchant level 0 0 1` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 91 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 92 | `rpg enchant show` | `rpg enchant show` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 93 | `rpg gearscore set 100` | `rpg gearscore set 100` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 94 | `rpg gearscore set 200` | `rpg gearscore set 200` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 95 | `rpg gearscore set 400` | `rpg gearscore set 400` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 96 | `rpg gearscore show` | `rpg gearscore show` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 97 | `rpg give blast_fungus` | `rpg give blast_fungus` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 98 | `rpg give blaze_lantern` | `rpg give blaze_lantern` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 99 | `rpg give bone_whistle` | `rpg give bone_whistle` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 100 | `rpg give crystal_shard_staff` | `rpg give crystal_shard_staff` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 101 | `rpg give cursed_emerald` | `rpg give cursed_emerald` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 102 | `rpg give diamond_boots` | `rpg give diamond_boots` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 103 | `rpg give diamond_chestplate` | `rpg give diamond_chestplate` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 104 | `rpg give diamond_helmet` | `rpg give diamond_helmet` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 105 | `rpg give diamond_leggings` | `rpg give diamond_leggings` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 106 | `rpg give elytra` | `rpg give elytra` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 107 | `rpg give iron_sword` | `rpg give iron_sword` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 108 | `rpg give knell_beam` | `rpg give knell_beam` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 109 | `rpg give lapis_staff` | `rpg give lapis_staff` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 110 | `rpg give leather_boots` | `rpg give leather_boots` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 111 | `rpg give leather_chestplate` | `rpg give leather_chestplate` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 112 | `rpg give leather_helmet` | `rpg give leather_helmet` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 113 | `rpg give leather_leggings` | `rpg give leather_leggings` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 114 | `rpg give living_lantern` | `rpg give living_lantern` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 115 | `rpg give shield` | `rpg give shield` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 116 | `rpg give voidren_boots` | `rpg give voidren_boots` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 117 | `rpg give voidren_chestplate` | `rpg give voidren_chestplate` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 118 | `rpg give voidren_eye` | `rpg give voidren_eye` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 119 | `rpg give voidren_helmet` | `rpg give voidren_helmet` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 120 | `rpg give voidren_leggings` | `rpg give voidren_leggings` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 121 | `rpg heal 1000000` | `rpg heal 1000000` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 122 | `rpg mana refill` | `rpg mana refill` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 123 | `rpg maxsummons reset` | `rpg maxsummons reset` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 124 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 125 | `rpg playerxp set @s 13 levels` | `rpg playerxp set @s 13 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 126 | `rpg playerxp set @s 14 levels` | `rpg playerxp set @s 14 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 127 | `rpg playerxp set @s 15 levels` | `rpg playerxp set @s 15 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 128 | `rpg playerxp set @s 41 levels` | `rpg playerxp set @s 41 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 129 | `rpg playerxp set @s 42 levels` | `rpg playerxp set @s 42 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 130 | `rpg playerxp set @s 50 levels` | `rpg playerxp set @s 50 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 131 | `rpg playerxp set @s 7 levels` | `rpg playerxp set @s 7 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 132 | `rpg playerxp set @s 8 levels` | `rpg playerxp set @s 8 levels` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) — **NEW TO ANY BOOT** |
| 133 | `rpg stats` | `rpg stats` (ours; from the console its reply is REPORTED: `Players only.` or its like, never a parse error) |
| 134 | `spawnpoint @s ~ ~ ~` | `execute if entity @s run spawnpoint @s ~ ~ ~` — **NEW TO ANY BOOT** |
| 135 | `summon experience_orb ~ ~ ~ {Value:1700,NoAI:1b}` | `execute if entity @s run summon experience_orb ~ ~ ~ {Value:1700,NoAI:1b}` — **NEW TO ANY BOOT** |
| 136 | `summon zombie ~-2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~-2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 137 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["f1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["f1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 138 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 139 | `summon zombie ~10 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["f2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["f2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 140 | `summon zombie ~10 ~ ~6 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["f3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~6 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["f3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 141 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 142 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 143 | `summon zombie ~2.15 ~ ~-2.5 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~2.15 ~ ~-2.5 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 144 | `summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~3 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["b2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 145 | `summon zombie ~30 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~30 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 146 | `summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 147 | `summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 148 | `summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 149 | `summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 150 | `summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m5","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m5","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 151 | `summon zombie ~37 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m6","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~37 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m6","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 152 | `summon zombie ~37 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m7","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~37 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m7","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 153 | `summon zombie ~42 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~42 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 154 | `summon zombie ~6 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e6","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["e6","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 155 | `summon zombie ~9.95 ~ ~-2.4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~9.95 ~ ~-2.4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 156 | `summon zombie ~9.95 ~ ~3.3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~9.95 ~ ~3.3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 157 | `tag @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] add s1` | `execute if entity @s run tag @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] add s1` — **NEW TO ANY BOOT** |
| 158 | `tag @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] add s2` | `execute if entity @s run tag @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] add s2` |
| 159 | `tag @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] add s3` | `execute if entity @s run tag @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] add s3` — **NEW TO ANY BOOT** |
| 160 | `time set 18000` | `execute if entity @s run time set 18000` |
| 161 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 162 | `tp @s ~ ~ ~ -90 90` | `execute if entity @s run tp @s ~ ~ ~ -90 90` — **NEW TO ANY BOOT** |
| 163 | `tp @s ~0.6 ~ ~ -90 0` | `execute if entity @s run tp @s ~0.6 ~ ~ -90 0` |
| 164 | `tp @s ~10 ~ ~ -90 0` | `execute if entity @s run tp @s ~10 ~ ~ -90 0` |
| 165 | `weather clear` | `execute if entity @s run weather clear` |
| 166 | `xp query @s levels` | `execute if entity @s run xp query @s levels` |
| 167 | `xp query @s points` | `execute if entity @s run xp query @s points` |
| 168 | `xp set @s 0 points` | `execute if entity @s run xp set @s 0 points` |
| 169 | `xp set @s 30 levels` | `execute if entity @s run xp set @s 30 levels` |
<!-- PARSE-TABLE-END -->



## THE COORDINATE TABLE

F is the pad's middle block, his stand in every row, set by the row's own `execute align xz positioned ~0.5 ~ ~0.5 run tp @s
~ ~ ~ -90 0` (facing east). East is +x, south is +z. The preflight is `-2 -13 45 13` (x from -2 to 45, z from -13 to 13),
the pad's whole interior. Every figure is from F's centre; a body's figure is its middle.

| what | where (dx, dz) | rows | inside the preflighted box |
|---|---|---|---|
| his stand, F | (0, 0) | every row | yes |
| his stand for the bed rows | (10, 0); BT3 then (10.6, 0) | BT1, BT3 | yes |
| the blaze, placed | (2, 0), on the floor | BL3, BL4 | yes |
| the wolf, placed | (2, 0) | SD1, SD2, SD3 | yes |
| z1 | (30, 0) | BL2 | yes |
| z2 | (42, 0) | BL2 | yes |
| z3 | (10, 0) | BL3 | yes |
| f1, f2, f3 | (10, 0), (10, 2), (10, 6) | BL4 | yes |
| e6 (AI kept, attack 0, speed 0) | (6, 0) | VS6 | yes |
| m1 to m5 | (34, 0) | MR1 to MR5 | yes |
| m6, m7 | (37, 0) | MR6 | yes |
| b1, b2 | (2, 0), (3, 0) | BF1 | yes |
| b3, b4 | (2, 0), (-2, 0) | BF2 | yes |
| c1, c2, c3 | (9.95, 3.3), (2.15, -2.5), (9.95, -2.4) | CB1 | yes |
| the BF2 wall, stone, saved first | block x 1, z -2 to 2, 3 high | BF2 | yes |
| the CB1 wall, stone, saved first | blocks x 8 to 10, z -1, 3 high | CB1 | yes |
| the Blast Fungus's chunks at rest | (0, 0), (0, ±0.721) | BF1, BF2 | yes |
| the Cluster Bomb's big chunk and splits at rest | (6.65, 0); (9.15, 0), (5.40, ±2.165) | CB1 | yes |
| the LC2 orb | (0, 0) | LC2 | yes |
| the Eye and the wolf, the two `damage` commands' bodies | within 8 of F | VS3 | yes |

**ACTING RADII:** each blast's box (2.55 around a chunk, 3.55 around the big chunk) lies inside the box: **yes** (the widest
reach, F's chunks to x -2.55, is the pad's west edge, half a block past the preflight's -2 cell; no body stands there).
The fireball's 3 around f1: yes. The mage weapons' 35 along +x from F: yes (to x 35). The Eye's beam acts only on a mob
that targets him (e6, 6 east): yes. **THE BLAZE'S SENTRY RANGE, 35 FROM THE BLAZE, DOES NOT FIT THE PAD** (z ±13, x -2):
it reaches 22 blocks past the pad's sides. **RULED (amendment 1, A5):** *the seat, 2026-12-20: accepted as written. The pad's floor is Y 200, so a body on the ground is out of the blaze's 35 unless terrain rises to within 35 blocks of the pad; the setup's kills and the spawn gamerules cover the rest; every BL prediction names its victim by tag, so a stray target would be SEEN in the lines, not mistaken for the staged one.* The check cannot cover what stands
outside the preflight.

## SAFETY — PLANNED DAMAGE TO BEN: 0.000; TWO RISKS, NONE PRICED ABOVE 0.000 BY AN EXECUTION

- **THIS GATE PLANS ZERO DAMAGE TO HIM** (`GateFifthUpdateCommandTest.safety_nothingIsAimedAtHim_everyMobNoAiButE6_…`: no
  `damage`, no `rpg damage`, no `rpg mobdamage`, no `effect`, no `kill @s`; every zombie NoAI but e6; no lava, fire or
  water placed). Row by row: every row plans 0.000. No row hits him, kills him, has him glide or has him fall.
- **`gamerule fall_damage false` in the setup** (the command test asserts it, and that no step turns it back on). The world's
  own value is put back by the snapshot.
- **THE DISMOUNTS (BL3, BL4), A RISK, PRICED 0.000:** the blaze stands on the floor when he mounts it (placed at (2, 0) on
  the floor; READ, `blaze_lantern_blaze.yml` `ride.fly`: it rises only while Space is held, and no step presses it), and
  `sneak` dismounts him on the floor. Even from the worst ridden height measured on this pad (GATE-third-update BZ1,
  2.440), `RerouteDamagePrice.of(SummonLeap.fallDamage(2.44), …, max 100.000)` = **0.000**
  (`GateFifthUpdateNumbersTest.safety_theDismountsFallIsPricedAtZero_andFallDamageIsOff`, EXECUTED), at his level 1 (100
  maximum) and no armour; and fall damage is off besides.
- **BT's ARRIVAL:** he arrives 0.1 above the floor (READ, the validated arrival `y + 0.1`); fall damage is off.
- **e6 (VS6), the one mob with its AI. NO PRICE IS EXECUTED FOR IT, so none is claimed.** READ: its summon sets
  `attack_damage` base 0.0 and `movement_speed` base 0.0 (the scenario's own line); it stands 6 blocks east of him; the
  Eye's push moves it AWAY from him. The same body was run by the last gate's VE2 (6 east) and by `GATE-tomes-2` TB3R. His
  level is 13 and he wears the four Voidren pieces (Defense 14 / 18 / 12 / 10 at their scores). S-3: no score is seeded on
  it; it is a vanilla zombie.
- **VS3's two `damage` commands (amendment 1, A3): NO FAILURE PRICE ON HIM, and why.** Each selects ONE body by TYPE
  (`type=minecraft:guardian`, `type=minecraft:wolf`, `distance=..8,limit=1`), so neither can select him (a player) or a
  zombie; `GateFifthUpdateCommandTest.vs3_…` asserts they are the file's only `damage` commands. Neither has a `by`
  clause, so the hit has no attacker: `Guardian.hurtServer`'s thorns fire only on a LIVING DIRECT entity (javap, offsets
  27 to 60, READ), and there is none. A hurt summon turns on no one: its vanilla goals are all removed at the spawn and it
  is untamed with attack 0 (`SummonService`'s spawn, `removeAllGoals`, READ), and its own hits land on the MOB side only
  (`MobHostility`, READ). The hits are `minecraft:fall`, a world cause, priced on the summon's share of its own maximum.
- **HIS OWN SUMMONS, READ, each can do nothing to him:** the blaze, the wolf and the Eye are summons; `MobHostility.harms`
  lets a SUMMON's damage land only on the MOB side (READ), so their bolts, bites, beams, the fireball's burst and the
  Eye's beam skip him. **His own casts:** the Blast Fungus's bursts never take the caster (`EffectApplier`'s "Everything in
  radius except the caster", READ); the mage weapons' rays and projectiles hit only mobs (`LiveTargets`, READ). **VS3s (a
  sword on the Eye) is UNREAD** because a guardian's thorns on its attacker are stopped only by `onSummonDealtThorns`'
  cancel, whose failure no test prices (above).
- **He is never left mounted, in a menu, in a party or off the ground:** BL3 and BL4 end with `sneak` on the floor after a
  `probe_ride` (`theRides_noTeleportInTheSaddle_aProbeRideBeforeTheSneak`); every menu row ends with `close`; every PT row
  ends in no party; the run's end ejects him from any summon and removes it.

## PART B — THE ROWS (AUTO, SURVIVAL, ON THE PAD, TYPED ALONE)

**Every row begins** `return`, a wait, `clear_inventory`, `clear_state` (every cooldown cleared, every summon removed:
`SUMMON removed … cause=clear`), `accessory: clear` (`everyRowStagesItself_fromAClearedCooldown`). **Lines are read by
NAMED FIELDS.** `B.MH`, `B.R` and `B.D` are HIS OWN base maximum health, regeneration rate and Defense with no armour,
READ IN THE ROW from the server (a fragment or anything else of his can add to them; the rows bind the DIFFERENCE the
feature makes, never his base). `SELF customHP=<current>/<max>` is `probe_self`'s line; the `rpg stats` sheet's
`Max Health` and `Defense` rows are its reply.

**WHERE EACH PREDICTED LITERAL FIELD COMES FROM (amendment 1, A1, 2026-12-20).** EXECUTED through their writers
(`GateFifthUpdateNumbersTest.a1_theLiteralFields_throughTheirWriters`, and `a1_rg1_theHealedLine_isSelfDealt` for
`HEALED`): `HEALED` (`SelfTestRun.healedLine`; its `dealer=self` is tied to two source lines the test reads),
`SUMMON spawn`, `SUMMON hit` (BL2, BL3, BL4, VS6), `SUMMON shot`, `SUMMON fireball`, `SUMMON fireball-burst`,
`SUMMON fireball-refused` and `SUMMON removed` with `cause=dismiss`, `cause=unequip` and `cause=clear` (`SummonTrace`),
`LEVELUP` (`LevelWords.traceLine`), `DRIVE mount` and `RIDEPROBE … vehicle=none` (`SelfTestRide`), `MANA`
(`SelfTestDrivers.manaLine`), `ENCHANTS` (`SelfTestEnchantProbe.line`) and `PLAYERHIT` (`TracedHit.line`).
READ only, each written inline in a Bukkit-bound method no unit test can call, with the file it was read from:
`SELF` (`SelfTestDrivers`, `probe_self`), `REGEN rate=` (`SelfTestDrivers.probeRegen`), `SUMMONPROBE` (`SelfTestDrivers`,
`probe_summon`), `ENTITIES` (`SelfTestDrivers`, `probe_entities`), `ARMOR` and `HELDID` (`SelfTestDrivers`), `TARGET`
(`SelfTestDrivers`, `probe_target`), `DRIVE attack` (`SelfTestDrivers`, `attack`), `MOBSEED`
(`MobNameplateManager.seedLine`, package-private to `paper.health`), `SUMMON sentry` (`SummonTrace.sentry`, which needs
a sentry decision no fixture here builds), `CHANNEL` (`WaypointService`'s bed lines), `ARRIVAL` (`RpgListeners`) and
the whole-run `REGEN` and `LOOP` lines (`RegenLines`, quoted in C15).

### LH1 — HIS MAXIMUM HEALTH AT LEVELS 1, 7, 8, 14, 15, 41, 42 AND 50 (#626, FULL)

**Ben, 2026-12-20:** *"Changes to the Player Leveling System / 1. I want a max player (level 50) to have 500 Max Health
without any other source. I want the level rewards to slightly increase over time to fill this. Level 2 should still give
+5 health and over the levels the +health should increase till it reaches 500"*; asked how it should grow, he chose
*"Steps of +1 (Recommended)"*.

**Staging:** armour off (the setup); `rpg playerxp set @s <L> levels`, 10 ticks (two reconciles of 5), `rpg heal 1000000`,
2 ticks, `probe_self`, `rpg stats`; for L = 1, 7, 8, 14, 15, 41, 42, 50 in that order; then 13 again.
**Predicted** (`GateFifthUpdateNumbersTest.lh1_theLevelsMaximumHealth_andTheTopIs500`, EXECUTED, `LevelBonus.at(L)`), the
`SELF` line's max and the sheet's `Max Health` each:
level 1: B.MH + 0; level 7: B.MH + 30; level 8: B.MH + 36; level 14: B.MH + 72; level 15: B.MH + 79; level 41: B.MH + 301;
level 42: B.MH + 312; level 50: B.MH + 400. Each read after a full heal reads `current = max`. **At level 50 with no other
source, 100 + 400 = 500.** The three steps across a band (7 to 8, 14 to 15, 41 to 42) are +6, +7 and +11.
**Named absence (LC1, #620):** **0** `LEVELUP` lines and **0** `reached Level` lines in the row (`/rpg playerxp` writes the
level and announces nothing, READ, `setLifetimeXp`). Each reply is `Set <L> level(s) for <him> (now level <L>, …)`.
**If the rule is deleted** (the old table): level 50 reads B.MH + 250. **Witness:** AUTO.

### LH2 — THE MAXIMUM RISES, HIS CURRENT HEALTH IS KEPT (#626)

**Staging:** level 1, `rpg heal 1000000`, `saturation: 0`, `probe_self` (B.MH / B.MH), level 50, 10 ticks, `probe_self`.
**Predicted (READ, `HealthState`: a rise of the maximum keeps the current; only a fall clamps):** the second `SELF` reads
`max = B.MH + 400` and `current = B.MH + the sum of the HEALED amounts logged between the two SELF lines` (regeneration
pays as the maximum rises; at saturation 0, each step's amount is RG1's). **Not filled:** current is under max.
**If the rule is deleted** (a rise that fills): current = max. **Witness:** AUTO.

### RG1 — REGENERATION WITH NO WOUND (#623, FULL: Ben's bug)

**Ben, 2026-12-19:** *"Theres a bug where players don't regenerate health at all."*

**Staging:** below his maximum BY THE LEVEL CHANGE ALONE (LH2's rule): level 1, full, **hungry** (`saturation: 0`; READ:
`HealthRegenSystem` pays x5 when saturation is above 0 and x1 at 0; nothing in the row feeds him, so saturation stays 0),
`probe_regen`, level 50, 10 ticks, `probe_regen`, `probe_self`, **100 ticks**, `probe_self`, `probe_regen`.
**Predicted:** the first `REGEN rate=` reads B.R (at level 1 the level adds 0); the second and third read **B.R + 1.800**
(`LevelBonus.at(50)`, 9 steps of 0.2; EXECUTED, `rg1_theRateAtLevel50_andOneStepsHeal_hungry`), each `saturation=0.0`.
Between the two `SELF` lines of the 100-tick wait: **at least four and at most five `HEALED` lines** (amendment 1, A2: the
loop re-arms every 20 ticks and a non-wait step takes no tick, so five firings, or four when one lands on a probe's own
tick, where the order within the tick decides; never six; `a2_rg1_fourOrFiveHeals_inTheHundredTickWait`), each of the one
amount, `HEALED amount=<B.R + 1.800> after=<c>/<m> dealer=self` (amendment 1, A1: the loop heals with HIM as the dealer,
`stats.heal(id, healed, id, true)`, and the run writes `self` for him; EXECUTED through `SelfTestRun.healedLine`,
`a1_rg1_theHealedLine_isSelfDealt`). With B.R = 0.2 (his base, no fragment) that is
`HEALED amount=2.000 after=<c>/<m> dealer=self`, and `HEALED amount=2.000` (x1 for one second: `(B.R + 1.800) x 1 x 1`;
saturated it would be 10.000). **THE BINDING CLAUSE:** the second `SELF`'s current EQUALS the first's plus the sum of
the `HEALED` amounts between them. **Named absences in the row:** no `REGEN untracked`, no `REGEN unpaid`, no `LOOP stopped`.
**If the rule is deleted** (the loop stopped): 0 `HEALED` lines and an unchanged current. **Witness:** AUTO.
**RG2 is UNREAD** (above): `REGEN idle` is written only for a dead or invalid player.

### LC2 — A REAL LEVEL-UP (#620, FULL)

**Ben, 2026-12-19:** *"Another change, the old server had a players level in chat when they messaged and a global level up
message anytime they leveled up. I'd like that to be added"*.

**Staging (risk-free, READ):** level 7 exactly (Lifetime XP 7500), then ONE vanilla experience orb of 1700 summoned at his
feet (`summon experience_orb ~ ~ ~ {Value:1700,NoAI:1b}`; the orb has no AI, so the tag only marks it frozen for the lint);
picked up: `PlayerExpChangeEvent` (READ, `LevelUpAnnouncer`), Lifetime XP 9200: level 8 starts at 9160 and level 9 at 10970
(EXECUTED, `lc2_theOrbCrossesOneLevel`), so exactly one level. **Predicted:** ONE `LEVELUP player=<him> from=7 to=8 tick=<t>`
line, and ONE broadcast to everyone online and the console, `✦ <him> reached Level 8!` (READ, `LevelUpAnnouncer`: gold
`✦ `, yellow name, gray ` reached `, aqua bold `Level 8`, gray `!`). The `SELF` line after reads level 8's maximum (B.MH +
36) as its max. **If the rule is deleted:** no `LEVELUP` line, no broadcast. **Witness:** AUTO (the console's copy of the
broadcast; what his chat window draws is Ben's).

### BL1 — THE BLAZE SUMMONED: FULL SIZE, NO SCORE IN ITS SEED (#616, #628)

**Ben, 2026-12-19:** *"Next I want to do some polish on the Blaze Lantern. 1. While riding the Blaze Lantern, it's main 3
round burst attack auto fires. 2. Replacing it on the left click is a new attack, shoots a big fire ball that bursts on
impact dealing damage with a 3 block radius 3. Increase the blaze Lanterns blaze size to normal 4. Increase speed of his
projectiles and add a small fireball visual that follows the particles"*. **Ben, 2026-12-20:** *"Bug: Blaze Lantern
summoned in the nether has the 200 gs in it's name"*.

**Staging:** class mage, level 1, the Lantern given, `rpg enchant clear`, score 100, mana refilled, `maxsummons reset`,
turned east, one `use`.
**Predicted:** `SUMMON spawn owner=<him> weapon=blaze_lantern … summon=blaze_lantern_blaze score=100`; `MOBSEED <id> blaze
gs=- source=summon` (READ, `MobSeeding`, #628: a summon is seeded with no score); `SUMMONPROBE weapon=blaze_lantern …
alive=true … entity=blaze scale=1.000` (the attribute's value the server holds; EXECUTED from the file, `bl_…`). **If the
rule is deleted:** `scale=0.500`, and `gs=<n>`. **Witness:** AUTO for the server's scale and seed; the size he SEES is
Ben's (a client's drawing; `docs/PLAYTEST.md`).

### BL2 — THE BURST REACHES 35 (#622)

**Ben, 2026-12-19:** *"change the range of the blaze lanterns 3 shot burst attack to 35 blocks"*.

**Staging:** as BL1; then z1 alone, NoAI, 30 east; 100 ticks; then z1 killed and z2 alone at 42 east; 120 ticks; a
`probe_summon` after each wait.
**WHAT THE TWO DISTANCE CLAIMS REST ON (amendment 1, A5; READ, `SummonSentry` and `SummonSentryGoal`).** The sentry measures
its range from the BLAZE (`distance(summonAt, …) > def.range()`), not from him. An unridden sentry NEVER moves toward a
target: its only movement is the hover velocity toward ITS ONE PLACE, `hoverPoint`, 2.0 beside him (`hover_standoff`) on
the side it already is and 1.5 above his feet (`hover_height`), at most 0.6 a tick, and a teleport back to that point
beyond 16 of him (`teleport_back`); the goal's own words: "It NEVER chases: its only movement is toward the point beside
HIM". He does not move in the row, so at rest the blaze is 2.5 from his feet (the hover point). **Bound:** both
`SUMMONPROBE weapon=blaze_lantern` lines after the waits read `dist_him=` at most 3.00 (2.5 and a margin for the hover's
approach, an ESTIMATE of the margin). With the blaze within 3 of F, z1 (30 east) is 27 to 33 from it: over 24, at most 35;
z2 (42 east) is at least 39 from it: out of reach. For z1 the `SUMMON sentry … dist=` field is the row's own witness; for
z2, the steering above bounds the blaze during the 120 ticks (READ) and the second `SUMMONPROBE` binds where it is.
**Predicted:** a `SUMMON sentry … target=<z1> … dist=<d>` with d over 24, at most 35; `SUMMON shot … victim=<z1> n=1/3`;
and at least one `SUMMON hit … victim=<z1> authored=30.000 score=100 sent=30.000 crit=none class=0 level=0` (30 a shot x
100 / 100, EXECUTED, `bl_theBlazesNumbers_fromItsFile`); z1's `PROBE` health under 1000. Then **0** `SUMMON sentry` lines
naming z2 as `target=`, **0** `SUMMON shot` lines with `victim=<z2>`, and z2's `PROBE` `customHP=1000.000/1000.000`.
**If the rule is deleted** (range 24): no shot at z1. **Witness:** AUTO.

### BL3 — RIDDEN, THE BURST FIRES ITSELF; THE BLAZE STAYS PUT; ASK1 (#616)

**Staging:** as BL1; z3, NoAI, 10 east; the blaze put on the floor 2 east; `hold: empty`; `mount`; turned east; the tell;
20 ticks, `probe_ride`, 120 ticks, `probe_ride`, `probe_summon`, z3's `probe`; **ASK1**; `probe_ride`; `sneak` on and off;
`probe_ride`, `probe_self`.
**Predicted:** `DRIVE mount weapon=blaze_lantern … cancelled=false vehicle=<the blaze>`; at least two bursts at z3 in the
140 ticks (`SUMMON shot … victim=<z3> n=1/3`, its interval READ as 50 ticks, `burst_every_ticks`; bound loosely: at least
two); `SUMMON hit … victim=<z3> authored=30.000 score=100 sent=30.000`; the two `RIDEPROBE` reads during the ride carry the
same `body_at=` and `passengers=` naming him (it does not move by itself, READ, `SummonRides`: a ridden sentry never
steers itself). After the sneak, `RIDEPROBE … vehicle=none`, and `SELF … onGround=true`.
**ASK1's answer is Ben's:** yes (he saw a small fireball with each shot) or no. **If the rule is deleted** (no ridden
burst): 0 `SUMMON shot` lines while mounted. **Witness:** AUTO for the server; ASK1 for what he sees.

### BL4 — THE FIREBALL (#616)

**Staging:** as BL3 with f1 (10, 0), f2 (10, 2) and f3 (10, 6), NoAI; mounted; the Lantern then put in his hand; turned
east; one driven left click (`reload`, READ: `WeaponLeftClickListener.swing`, the method the arm-swing handler calls, which
reaches the ridden Lantern's `SummonService.direct` → the ride's fireball); 20 ticks; a second click; probes; dismount.
**Predicted:** one `SUMMON fireball … yaw=-90.00 pitch=0.00`; then `SUMMON fireball-burst … victims=2 amount=60.000`; one
`SUMMON hit … victim=<f1> authored=60.000 score=100 sent=60.000` and one on f2 (`fireball.damage` 60 x 100 / 100, radius
3: f2 stands 2.0 from f1, f3 6.0; EXECUTED from the file); **0** hits with `authored=60.000` on f3. The second click:
`SUMMON fireball-refused … remaining=<r>` with r above 0 (its 100-tick cooldown), and no second `SUMMON fireball`. The
automatic burst may also hit f1 at `authored=30.000` (BL3's rule); those lines are REPORTED, not counted as the fireball's.
**If the rule is deleted:** no `SUMMON fireball` line. **Witness:** AUTO; the fireball he sees is Ben's.

### SD1 — THE CONTROL: A SWORD'S CLICK ON HIS WOLF (#612)

**Ben, 2026-12-19:** *"Is there a way to despawn Summons?"*, then *"Left click the summon with its summon weapon to despawn
it. Nothing more."*

**Staging:** level 1, class mage; the Bone Whistle pressed (`use`), the wolf put 2 east and tagged s1; an iron sword in
hand; turned east; `attack: s1` (READ: `Player#attack` fires `PrePlayerAttackEntityEvent` at its start, offsets 14 to 35 of
the pinned server jar's `Player.attack`, javap; #612's handler `onSummonDismiss` listens to it).
**Predicted:** `DRIVE attack Player#attack target=<the wolf> …`; **0** `SUMMON removed` lines after it; the second
`SUMMONPROBE weapon=bone_whistle … alive=true` for the same body. Its health is REPORTED (whether a hit of his lands on his
own summon is not this PR's rule). **Witness:** AUTO.

### SD2 — THE SAME CLICK WITH ANOTHER SUMMON'S WEAPON (#612)

As SD1 with the Blaze Lantern in hand (tag s2). **Predicted:** as SD1: **0** `SUMMON removed`; the wolf `alive=true`.
**Witness:** AUTO.

### SD3 — THE SAME CLICK WITH THE BONE WHISTLE IN HIS MAIN HAND (#612)

**Staging:** as SD1 with the Whistle still in hand (tag s3); 20 ticks; mana refilled; `probe_summon`, `probe_mana`; the
attack; 2 ticks; `probe_mana`, `probe_summon`; turned; a second `use`; `probe_summon`.
**Predicted:** `SUMMON removed owner=<him> weapon=bone_whistle body=<s3> … cause=dismiss`; the two `MANA current=` figures
EQUAL (READ, `SummonService.dismiss` charges and refunds nothing); then `SUMMONPROBE none` after the attack; after the
second press, no `SUMMON spawn` (the Whistle's 400-tick cooldown from the first press still runs: READ, the dismiss does
not touch it), and `SUMMONPROBE none` again. **No chat line** (READ, `dismiss` sends none; no reading in this row witnesses chat to him, so this is READ only, never bound). **If the rule is deleted:** no `cause=dismiss` line, the wolf alive. **Witness:** AUTO.

### VS1 — THE FOUR VOIDREN PIECES WORN: THE EYE APPEARS (#613, #628)

**Ben, 2026-12-19:** *"Bring the Voidren armor set over from the old repo and move the voidren heart summon weapon into
the set bonus again. This means the weapon will not exist anymore. There is no copies of it on the test server or the
live server so no need to worry about what happens to it."*; his choices *"Rare, Wither Rot's Defense (Recommended)"*,
*"Cannot be hurt (Recommended)"*, *"Average of the four pieces (Recommended)"*.

**Staging:** level 13, each piece given, set to 100 in hand, moved to its slot; 20 ticks; `probe_armor`,
`probe_entities: guardian 16`; the four slots emptied.
**Predicted:** `SUMMON spawn owner=<him> weapon=armorset:voidren … summon=voidren_eye_guardian score=100`; `MOBSEED <id>
guardian gs=- source=summon`; four `ARMOR slot=… item=voidren_…` lines; `ENTITIES GUARDIAN count=1`. Then, the pieces off,
`SUMMON removed … weapon=armorset:voidren … cause=unequip`. **If the rule is deleted:** no `SUMMON spawn`, count 0.
**Witness:** AUTO.

### VS2 — THE EYE OUT, THE BONE WHISTLE STILL SUMMONS (#613)

**Staging:** VS1's set; then the Whistle pressed. **Predicted:** `SUMMON spawn … weapon=bone_whistle …` and no `SUMMON
refused` line; two `SUMMONPROBE` lines, the Eye's (`weapon=armorset:voidren … entity=guardian scale=0.147`, EXECUTED from
its file) and the wolf's; the wolf's `MOBSEED … wolf gs=- source=passive` (unchanged). **If the rule is deleted** (the Eye
takes a slot): a refusal at max summons. **Witness:** AUTO.

### VS3 — THE EYE TAKES NO DAMAGE; THE WOLF, THE CONTROL, DOES (#613; amendment 1, A3, 2026-12-20)

**Ben, 2026-12-19,** of the Eye: *"Cannot be hurt (Recommended)"*.

**Staging:** as VS2 (the four pieces at 100, 20 ticks, then the Bone Whistle pressed, so the row casts and may read its
summons); 20 ticks; `probe_summon`; then `damage @e[type=minecraft:guardian,distance=..8,limit=1,sort=nearest] 4
minecraft:fall` on the Eye's body and the SAME on the wolf's (`type=minecraft:wolf`), each `minecraft:fall` with NO `by`
clause (no attacker); 10 ticks; `probe_summon`; the pieces off.
**WHY `minecraft:fall` AND NOT the bare form (READ, javap of the pinned 26.3 jar's `CraftEventFactory`):** a `/damage`
with no `by` and no block reaches the entity-less branch, where `generic` maps to `CUSTOM`, and `CUSTOM` on a summon with
no mob behind it is REFUSED for every summon (`SummonWorldDamage.treatment`: `AS_BEFORE`, then `decide`: refused): the
wolf would refuse it too, and the control would be dead. `fall` maps to `FALL`, a `LANDS` cause (#601's world causes), so
the wolf (tracked, can be hurt, carrying no one) is `WORLD_HIT`, and the Eye (`can_be_hurt: false` in
`content/armor/voidren.yml`) is `REFUSED` at LOWEST (`RpgListeners.onSummonDamaged`). Both outcomes EXECUTED through
`SummonWorldDamage.decide` (`a3_vs3_theFallIsTakenByTheWolf_refusedByTheEye`). The Eye's body is tracked by our health
like every summon (`SummonService`'s spawn, `bootstrapIfAbsent`, READ), so its `health=` is a number, not `untracked`.
**Predicted:** two `SUMMONPROBE` lines before the hits and two after (READ, `SelfTestDrivers`' `probe_summon`: one line
per summon he owns, `health=<current>/<max>` for a tracked body). The Eye's (`weapon=armorset:voidren`) `health=` is the
SAME in both reads, and `alive=true`. The wolf's (`weapon=bone_whistle`) `health=` is LOWER in the second read than in
the first, `alive=true`: **the positive control** (without it, "unchanged" could mean the command reached no summon).
The wolf's figure is REPORTED, not bound: its price before its Defense is EXECUTED as a player's share of its own maximum,
4 / 20 x 160 = 32 (`DamageScale.toCustom`, the reroute's own call for a summon's world hit), so 128.000/160.000 if no
other term applies (INFERRED: its Defense is not executed here). The replies to the two `damage` commands are REPORTED,
not read (a scripted hit on a summon may reply `Target is invulnerable to the given damage type` and still land).
**If the rule is deleted** (the Eye can be hurt): the Eye's `health=` falls as the wolf's does. **Witness:** AUTO.

### VS4 — ONE PIECE OFF (#613)

**Staging:** VS1's set; 20 ticks; `ENTITIES` count; the helmet replaced with air; 20 ticks; count.
**Predicted:** `ENTITIES GUARDIAN count=1`, then `SUMMON removed … weapon=armorset:voidren … cause=unequip`, then
`ENTITIES GUARDIAN count=0`. **Witness:** AUTO.

### VS5 — THE DELETED WEAPON (#614)

**Staging:** `rpg give voidren_eye`; `probe_held`. **Predicted:** the reply, red, `Unknown weapon, shield, armor, tool or
accessory: voidren_eye` (READ, #614's body and `RpgCommand`); `HELDID … item=empty`. **Witness:** AUTO.

### VS6 — THE EYE'S BEAM AT THE AVERAGE OF THE FOUR SCORES (#613)

**Staging:** the helmet set to 400, the other three to 100; 20 ticks; e6, AI kept, `attack_damage` 0, `movement_speed` 0,
6 east; `mob_target: e6` (it targets him); 70 ticks; `probe_target`, the count, `probe_self`.
**Predicted (every term named):** `SUMMON hit … weapon=armorset:voidren … victim=<e6> authored=44.000 score=175 sent=77.000
crit=none class=0 level=0` (the Eye's 44 x the pieces' floor mean `SetSummon.meanDown([400, 100, 100, 100])` = 175 / 100;
no Empower, no class bonus, no level, no crit, as the line's own format writes them; EXECUTED, `vs_theEyesBeamAtTheAverageOfFour`).
At score 100 for all four it would read `score=100` and 44.000. `TARGET tag=e6 … target=self`. **If the rule is deleted**
(the weapon's own score): `score=100`. **Witness:** AUTO.

### DF1 — THE CONTROL: A DIAMOND SET AT 100 (#627, FULL)

**Ben, 2026-12-20:** *"Next we need a major rework of defense. At gear score 400 a full set of any armor should be 4 times
more effective than it's 100 gearscore counter part. I've been playing the live server for a while now at gearscore 400
and mobs of gearscore 100 are still absolutely destroying me"*.

**Staging:** level 13 (his level's own Defense, 2: `LevelBonus.at(13)`; level 13's own Defense, 2, is part of B.D), armour off,
`rpg stats` (B.D); each Diamond piece given and set to 100, moved to its slot (the helmet's lore dumped in hand first);
`rpg stats`.
**Predicted (every term):** `Defense` = **B.D + 92**: the pieces 15 + 24 + 21 + 12 at 100 (each its authored figure: `(a
+ 25) x 100 / 100 - 25 = a`) and the set's +20 at the average 100 (`df_everySetsDefense_atItsScores`, EXECUTED). The
helmet's lore: `Gear Score: 100`, `Defense: 15`, `Set Bonus (4 pieces):`, `+20 Defense, scales with gear score`.
**Witness:** AUTO.

### DF2 — THE SAME SET AT 400 (#627)

**Predicted:** `Defense` = **B.D + 668**: 135 + 171 + 159 + 123 (`GearScore.armorDefense(a, 0, 400)`) and the set's 20 x
400 / 100 = 80. The helmet's lore: `Gear Score: 400`, `Defense: 135`, and `+20 Defense, scales with gear score` (Ben,
2026-12-20: the base number shown, at every score). **If the rule is deleted** (the old `x score / 100`): 60 + 96 + 84 +
48 + 20 = B.D + 308. **Witness:** AUTO.

### DF3 — THE MIXED SET: THE AVERAGE'S BONUS (#627)

**Predicted:** the helmet at 400, the rest at 100: `Defense` = **B.D + 227**: 135 + 24 + 21 + 12 and the set's 20 x 175 /
100 = 35 (the average of 400, 100, 100, 100 is 175; EXECUTED). The helmet's set line still reads `+20 Defense, scales with
gear score`. **Witness:** AUTO.

### DF4 — PROTECTION III ON A SCORE-400 PIECE (#627)

**Staging:** the helmet at 400, `rpg enchant clear`, `candidate 0 protection`, `level 0 0 3`, `active 0 0`, `show`, its
lore dumped; the other three at 400, each cleared; `rpg stats`; then a copy of the worn helmet put in his hand and the
`enchanting` table opened, the helmet shift-clicked in, `dump: menu`, `close`.
**Predicted:** the active reply `Slot 0 active: Protection III (+36 Defense).` and the show line `  active: protection III
(+36 Defense)` (`GearScore.protectionOnPiece(9, 400)` = 36, EXECUTED); the helmet's lore `Defense: 171` (`(15 + 25 + 9) x 4
- 25`); `Defense` = **B.D + 704** (171 + 171 + 159 + 123 + 80; 36 above DF2). The Protection cell's lines, built at the
placed piece's 400 (`df4_theProtectionCellsLines_atThePlacedPiecesScore`, EXECUTED through `EnchantHoverLines.compose`):
`Current: +36 Defense`, `Next: none. This is its highest level.`, `All levels:`, `I: +12 Defense`, `II: +24 Defense`,
`III: +36 Defense`, `Equipped.` **If the rule is deleted** (Protection added after the multiply): `(+9 Defense)` and
`Defense: 144`. **Witness:** AUTO.

### DF5 — LEATHER AT 400 (#627)

**Predicted:** `Defense` = **B.D + 396**: 95 + 107 + 103 + 91 (leather 5 / 8 / 7 / 4 at 400); leather's set gives
regeneration, not Defense (EXECUTED). **Witness:** AUTO.

### EL1 — A VANILLA ELYTRA ARRIVES AND CONVERTS (#618, FULL)

**Ben, 2026-12-19:** *"Next I want the elytra to become one of our items. 1. Rare item 2. This might already be the case but
support for repairing it in our anvil with phantom membrane"*; his answers: Defense *"None (Recommended)"*; score
*"Enchants only"*; wear *"Gliding only (Recommended)"*; existing elytras *"Convert them all (Recommended)"*.

**Staging:** `item replace entity @s weapon.mainhand with minecraft:elytra`; 2 ticks; `probe_enchants: held`, `dump: held`,
`rpg durability set 0`, `rpg enchant show`, `rpg gearscore show`.
**Predicted:** `ARRIVAL minted … weapon=elytra wear=0 … score=null via=slot-change`; `ENCHANTS slot=… item=elytra
material=ELYTRA gear=armor:elytra vanilla=none damage=0`; the lore ends `Rare Elytra`, with **no** `Gear Score:` line and
**no** `Defense:` line; the reply `1365/1365 uses left (damage 0)` (Rare's maximum, EXECUTED); the show lists its rolled
slots from the chest pool (REPORTED); the gearscore show's `Held:` line names no stamp. **Witness:** AUTO.

### EL2 — A PART-WORN ELYTRA KEEPS ITS SHARE (#618)

**Staging:** `item replace entity @s weapon.mainhand with minecraft:elytra[damage=216]` (216 of vanilla's 432); 2 ticks;
`probe_enchants: held`; `rpg durability set 683`.
**Predicted:** `ENCHANTS … item=elytra … damage=683` (`Durability.rescale(216, 432, 1365)` = 683, EXECUTED,
`el_theShareKept_andOneMembraneMends342`); the set's reply, which writes the same damage, `682/1365 uses left (damage
683)`. **If the rule is deleted:** `damage=216`. **Witness:** AUTO.

### EL3 — ONE PHANTOM MEMBRANE IN THE ANVIL (#618)

**Staging:** level 13; `rpg give elytra`, `enchant clear`, `rpg durability set 1364` (reply `1/1365 uses left (damage
1364)`); one phantom membrane; vanilla XP set to 30 levels, 0 points, queried; `anvil`; the elytra shift-clicked to the
left slot first, then the membrane (`shift_click_material`); `dump: menu`; 70 ticks; `dump: menu`; `click: Repair to`;
`close`; `probe_items: phantom_membrane`, `probe_enchants: held`; XP queried again.
**Predicted:** the preview `Uses 1 x phantom membrane. Durability after: 343/1365.` and the button `Repair to 343/1365 --
1 x phantom membrane` in both dumps; the reply `Repaired to 343/1365, using 1 x phantom membrane.`
(`AnvilRepair.perMaterial(1365)` = 342 a membrane, EXECUTED; 1364 - 342 = 1022 damage, so `343/1365`); `ITEMS
material=PHANTOM_MEMBRANE count=0`; `ENCHANTS … damage=1022`; the two XP queries before and after EQUAL (30 levels, 0
points: the repair costs no XP, READ). **Witness:** AUTO.

### EL4 — WORN WITH THREE DIAMOND PIECES (#618)

**Predicted:** `Defense` = **B.D + 48** (15 + 21 + 12; the elytra adds 0 and breaks the Diamond set, so no +20; EXECUTED);
the elytra's lore has no `Defense:` line and no `Set Bonus` line; `ARMOR slot=CHEST item=elytra`. **Witness:** AUTO.

### GF1 — A ROLLED ITEM IS NEVER BELOW HIS SCORE (#617)

**Ben, 2026-12-19:** *"another small change, when a player gets an item with a random gearscore, the gearscore of that item
should be no lower than the players."*

**Staging:** the four Diamond pieces worn and an iron sword carried, each set to 200 (his five seats `[200, 200, 200, 200,
200]`, READ: `GearScoreItems.seatsOf`, the best of what he wears or carries, over five; a shield fills no seat);
`rpg gearscore show`; then **17** shields, each minted by `rpg give shield` (READ: it ROLLS, `stampOnAcquire` →
`GearScore.dropScore`), dumped in hand and removed; `rpg gearscore show` again.
**Predicted:** both shows read `Gear Score: 200  over 5 seats` and `Next drop rolls in: 200..215`; every one of the 17
`HELD` lores reads `Gear Score: <n>` with n from 200 to 215. **EXECUTED** (`gf1_theFloorsBand_andTheChanceTheRowCannotTellTheRuleDeleted`):
the band without the floor is 195 to 215, and 16 of the 21 equally likely rolls are at or above 200, so with the floor
deleted all 17 land at or above 200 with chance (16/21)^17 = 0.0098, under 1 in 100. **If the rule is deleted:** at least one
reads 195 to 199 (chance 0.990). **Witness:** AUTO.

### MR1 — THE CURSED EMERALD AT 34, AND THE STAGING OF MR1 TO MR5 (#624)

**Ben, 2026-12-19:** *"Increase the range of the Cursed emerald, lapis staff, living lantern, and crystal shard staff to 35
blocks"* and *"Decrease the range of the Knell beam to 35 blocks"*; still binding, *"7 blocks a second is fine"* and *"half a
second is fine"*.

**Staging:** level 1, class mage, the weapon given, cleared, 100, mana refilled; a NoAI zombie 34 east; turned east (its
near face 33.7 from his middle); one `use`; a wait (60, 20, 60, 110, 20 ticks); its `probe`.
**Predicted:** a `PLAYERHIT caster=<him> source=<weapon>/<trigger> target=<m> zombie …` for each of the Cursed Emerald (old
range 32), the Lapis Staff (26), the Knell Beam (40: MR6's control), the Living Lantern (28; 0.35 x 100 = 35) and the
Crystal Shard Staff (30; 3.5 x 10 = 35), and its `PROBE` under 1000 (EXECUTED, `mr_theFiveRanges_35`). **If the rule is
deleted:** no hit for the four whose old range was under 34. **Witness:** AUTO.

### MR2 — THE LAPIS STAFF AT 34 (#624)

MR1's staging with the Lapis Staff (old range 26), m2, 20 ticks. **Predicted:** a `PLAYERHIT` naming m2. **Witness:** AUTO.

### MR3 — THE KNELL BEAM AT 34 (#624)

MR1's staging with the Knell Beam (old range 40: it reached 34 before too; MR6's control), m3, 60 ticks.
**Predicted:** a `PLAYERHIT` naming m3. **Witness:** AUTO.

### MR4 — THE LIVING LANTERN AT 34 (#624)

MR1's staging with the Living Lantern (old range 28), m4, 110 ticks (its flight, 100 ticks at 0.35). **Predicted:** a
`PLAYERHIT` naming m4. **Witness:** AUTO.

### MR5 — THE CRYSTAL SHARD STAFF AT 34 (#624)

MR1's staging with the Crystal Shard Staff (old range 30), m5, 20 ticks. **Predicted:** a `PLAYERHIT` naming m5.
**Witness:** AUTO.

### MR6 — 37, OUT OF REACH (#624)

**Predicted:** the Knell Beam at m6, 37 east (near face 36.7): **0** `PLAYERHIT` naming m6, `customHP=1000.000/1000.000`;
the Lapis Staff at m7, 37 east: **0** naming m7. **If the rule is deleted** (40): a hit on m6. **Witness:** AUTO.

### BF1 — THE SMALL BLAST'S SIZE (#625)

**Ben, 2026-12-20:** *"Change it to 6.5 diameter for the big one and 4.5 diameter for the small ones"*; asked which he
meant, *"Diameters: smaller blasts"*.

**Staging:** level 1, class mage, the Blast Fungus at 100, cleared; b1 2 east, b2 3 east, NoAI; thrown straight down (`tp
@s ~ ~ ~ -90 90`): the three chunks rest at his feet, (0, 0) and (0, ±0.721), as the frozen `GATE-blast-fungus` measured,
and go off 40 ticks after the throw; 45 ticks; probes.
**Predicted** (`bf_cb_whoIsInsideWhichBox_atTheShippedRadii`, EXECUTED; a burst's victims are the bodies whose box meets a
cube of the radius, `getNearbyEntities(r, r, r)`, READ, so a zombie's middle is inside at radius + 0.3): b1 at 2.0 is inside
box 2.55 from every chunk: three `PLAYERHIT … target=<b1> … sent=55.000` (55 x 100 / 100), `customHP=835.000/1000.000`.
b2 at 3.0 is outside 2.55 and inside the OLD 3.3: **0** `PLAYERHIT` naming b2, `1000.000/1000.000`. **If the rule is
deleted** (radius 3): b2 at 835. **Witness:** AUTO.

### BF2 — THE WALL (#629, FULL)

**Ben, 2026-12-20:** typed *"did I have you fix the blast fungus line of sight yet?"*; asked *"today a Blast Fungus blast
hits every mob inside its radius, including mobs behind a wall. Do you want a wall to block the blast?"*, he chose *"Yes,
walls block it"*.

**Staging:** a stone wall at block x 1, z -2 to 2, 3 high (saved first; `probe_blocks` reads 15 STONE); b3 2 east, BEHIND
it; b4 2 WEST, in the open; thrown straight down; 45 ticks; probes; the wall taken down (`probe_blocks` reads 0).
**Predicted:** every line from each chunk to b3's eye, middle and feet + 0.1 (READ, `BurstSight`) crosses the wall's cells
(x 0.5 to 1.5, z -2.5 to 2.5, y 0 to 3): **0** `PLAYERHIT` naming b3, `1000.000/1000.000`. b4, the same distance in the
open: three `PLAYERHIT … sent=55.000`, `835.000/1000.000`. **If the rule is deleted:** b3 at 835. **Witness:** AUTO.

### CB1 — CLUSTER BOMBS I: THE BIG BLAST'S SIZE, AND THE WALL FOR BOTH SIZES (#625, #629)

**Staging:** a stone wall at blocks x 8 to 10, z -1, 3 high, saved first; the Blast Fungus at 100 with Cluster Bombs I
active; c1 (9.95, 3.3), c2 (2.15, -2.5), c3 (9.95, -2.4); thrown east (pitch 0): the big chunk rests at (6.65, 0) and goes
off 40 ticks after the throw (radius 3.25, box 3.55), its three splits rest at (9.15, 0) and (5.40, ±2.165) and go off 20
ticks later (box 2.55), as the frozen `GATE-blast-fungus` measured on level ground (the wall stands clear of every flight
path); probes at 45 and 65 ticks; the wall taken down.
**Predicted (EXECUTED, `bf_cb_whoIsInsideWhichBox_atTheShippedRadii`):** c1 inside the big blast only: ONE `PLAYERHIT …
target=<c1> … sent=55.000` (Cluster Bombs I's 55), `945.000/1000.000`. c2 outside 3.55 and inside the OLD 5.3 (and inside
the OLD 3.3 of the (5.40, -2.165) split): **0**, `1000.000`. c3 inside the big blast AND the (9.15, 0) split's, but every
line crosses the wall (the big blast's lines cross the wall's z band at x 7.34 to 8.71, the split's at 9.32 to 9.65, both
inside the wall's x 7.5 to 10.5, at every height under 3): **0**, `1000.000`. **If the rule is deleted:** c2 hit by the big
blast (radius 5), c3 at 890. **Witness:** AUTO.

### PT1 — /p IS /party, AND THE LIST (#615, FULL)

**Ben, 2026-12-19:** *"Some polish to parties next 1. Add the ability to abreviate the party in /party commands to just /p 2.
inviting a player via the /p invite command while not in a party automatically creates a party 3. Add a /party list command
that shows all players currently in your party"*.

**Staging:** level 13; `p create`, `p list`, `party list`, `p disband`. **Predicted (READ, `PartyWords`):** `Party created.
Use /party invite <player> to invite members.` (green); then twice, `Party (1/6):` (gold) and `- <him> (leader)` (yellow);
`The party has been disbanded.` (yellow). **If the rule is deleted:** `/p` unknown. **Witness:** AUTO.

### PT2 — A FAILED INVITE MAKES NO PARTY (#615)

**Staging:** `p create`, `p disband`, `p invite nobody_g5`, `p list`. **Predicted:** `Player not found: nobody_g5` (red);
`You are not in a party.` (red). **Witness:** AUTO.

### PT3 — HIS OWN NAME (#615)

**Staging:** `p invite <his name>` (the name the frozen `GATE-parties` and `GATE-pylons` use), `p list`. **Predicted:** `You
can't invite yourself.` (red); `You are not in a party.` (red). **If the rule is deleted** (the party made before the
check): `Party (1/6):`. **Witness:** AUTO.

### BT1 — THE BED TELEPORT, THE WHOLE WAY (#621, FULL)

**Ben, 2026-12-19:** *"another small change, add the ability to teleport to your bed via the rifts and pylons menu"*; the
wait *"Same 15 seconds (Recommended)"*; the limit *"Nothing: free, any time (Recommended)"*; its place *"First in the
list"*.

**Staging:** at F, `spawnpoint @s ~ ~ ~` (READ, javap: `CraftPlayer.getRespawnLocation` counts a forced respawn point);
`tp @s ~10 ~ ~ -90 0`; `probe_self`; `rifts`; `dump: menu`; `click: Your Bed`; 305 ticks; `probe_self`; 20 ticks;
`probe_self`.
**Predicted (READ, `WaypointService`, `RiftsAndPylonsMenu`, `WaypointWords`):** the menu's FIRST entry `Your Bed` with the
lore `Where: <world> <F's block x> <F's block y> <F's block z>` and `Click to travel: stand still for 15 s`; `CHANNEL start
player=<him> waypoint=bed kind=bed …`; the bar `Channeling teleport — stand still!`; after 300 ticks `CHANNEL complete …
waypoint=bed kind=bed bed=<world> <F x + 0.5> <F y + 0.1> <F z + 0.5> …`, then `CHANNEL sent …` and the bar `Teleported to
your Bed`; the second and third `SELF` at F (x and z F's, y the floor). **If the rule is deleted:** no `Your Bed` entry.
**Witness:** AUTO.

### BT3 — THE CANCEL (#621)

**Staging:** as BT1; 20 ticks after the click, `tp @s ~0.6 ~ ~ -90 0` (0.6 east, past the channel's 0.5; READ: the
channel's move check reads his position each tick, as the frozen `GATE-pylons` PY3's cancel did); 300 ticks.
**Predicted:** `CHANNEL cancel player=<him> waypoint=bed why=MOVED …`; the bar `Teleport cancelled — you moved.`; **0**
`CHANNEL complete` lines after the cancel; both `SELF` lines 10.6 east of F. **Witness:** AUTO.

## CC'S CALLS

- **LH1 reads each level after a full heal**, so a rise is read as the maximum, never as what regeneration paid.
- **RG1 is hungry** (saturation pinned at 0; nothing in the row can raise it), so its amount is the x1 tier.
- **VS1 and VS4 read the Eye by `probe_entities`** (a guardian count), not `probe_summon`: a row that casts nothing may not
  read a summon (`SUMMON_UNSTAGED`). VS2's `probe_summon` reads its scale.
- **The mage rows turn him east by `rotate`, not `aim`:** `aim` finds a body within 16 only (READ, `SelfTestDrivers`'
  `REACH`), and every target stands level with him on the floor, so the level look along +x meets its body.
- **LC2's orb carries `NoAI:1b`** only so `MOB_ACT_UNSTAGED` reads it as frozen; an orb has no AI.
- **GF1 mints shields** by `rpg give`: the only give route that rolls, and a shield fills no seat, so the average stays 200.
- **PT3 sends his in-game name**, as the frozen `GATE-parties` and `GATE-pylons` scenarios already do.
- **The blaze's 35-block sentry range does not fit the pad:** RULED by the seat, 2026-12-20, no change (THE COORDINATE
  TABLE).

## THE BOOT'S READINGS

*(None. The gate is NOT RUN.)*

### THE BOOT OF `0bb7ec8f`, 2026-12-20: RUN. 41 OF 41 ROWS RAN; NO ROW FAILED, NONE VOID; 28 SAME TO THE LETTER, 13 SAME IN WHAT THEY TEST WITH A WRONG WORD IN THE PREDICTION; 0 DAMAGE TO BEN

**Appended by the seat after the boot. Nothing above this heading was changed.** The lines above that say the gate is
not run were true until this boot. The seat booted and read it itself; every figure here is from the boot's own log
(`run/logs/latest.log`, 523579 bytes, 4035 lines, copied before anything else was read) unless it says otherwise.

**Ben's "ready":** asked "Are you ready for me to boot the dev server for this gate?", he typed *"ready"*.

#### THE CHECKLIST (C1 to C15), ticked

| step | what it printed |
|---|---|
| C1 | the seat's approval of `0bb7ec8f` from origin (amendment 1 read line by line); Ben's "ready" |
| C2 | `git ls-remote --heads origin gate/fifth-update` = `0bb7ec8f9306885a0ea885c779e97e9068f67af4` = `git rev-parse HEAD`; `u5/r-fungus-walls` `99c2726dcf136dfb5bd3c71f90ec305343bacae5`; `master` `5f77add2977cfd464b48adb739cf2e5d39f270cc`; `git status --porcelain` 0 lines; tree `dab8c67325577b4c10b2061f15522174d77cbefc`; CI on both heads: success, success |
| C3 | `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still flagged; the sweep is not blind`; `swept 2951 files in the WORKING TREE (tracked + untracked, ignores honoured): 67 LF, 2884 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is mixed.` |
| C4 | `java.exe` count 1, pid 24184, IntelliJ's Maven helper (its command line read), not a server and left alone; `tail` 0 |
| C5 | the baseline log copied, 341428 = 341428 bytes, `[Rpg] Build: bee33253` |
| C6 | `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-20-pre-fifth-update`: world 196 = 196 files, 207456639 bytes without `session.lock`; `plugins\Rpg` 339 = 339; his profile 405 bytes, SHA-256 `4cba5af912fa8e34b807dc38a283c97d9bc9661cad0dfcc4aff8e2e888e15912`, `lifetimeXp` 712607 |
| C7 | before: difficulty "normal"; `fall_damage = 1b`, `spawn_mobs = 0b`, `spawn_phantoms = 1b`, `keep_inventory = 0b`, `immediate_respawn = 0b`; `raining = 0b`, `thundering = 0b`; his player data: NO `respawn` key, `foodLevel = 16`, `foodExhaustionLevel = 1.36...`, `XpLevel = 61`, `XpTotal = 6236`, `playerGameType = 0` |
| C8 | the boot command was `./scripts/dev-server.sh --refresh-content`; the data folder's `drops.yml` carries 0.01, 0.025, 0.01; 0 `voidren_eye` weapon file |
| C9 | "BOOTING NOW" in its own message; the boot command went out in the next turn, started by a 40-second timer and by no word of Ben's |
| C10 | start mark 07:39:55.280; the deployed jar 07:42:03.516; `latest.log`'s first line 07:42:04; `Done (5.965s)!` at 07:42:09 in that log |
| C11 | R0 read at 07:42:20 with 0 `joined the game` lines; "R0 PASSED" sent (read at 07:42:37, still 0); his first `joined the game` 07:43:02 |
| C12 | `SELFTEST RUN CAPTURED armour=4 offhand=0 class=mage ...`; `RUN RESTORED xp=712607 cell=mage/fire gamemode=SURVIVAL ... armour=4 offhand=0 summons=0 fused=0 ...` |
| C13 | 07:43:09 his `issued server command: /rpg selftest fifth-update`; `SELFTEST RUN START fifth-update rows=41 selftest=0bb7ec8f` |
| C14 | his `/stop` 07:47:23, `Stopping server`, `Disabling Rpg`, the I/O pools awaited; `java.exe` 1 (the same pid 24184); the feeder (pid 1884, the seat's own) stopped, then the `tail` count 0. After: difficulty "normal"; the game rules file 0 lines different from before (`fall_damage = 1b`, `spawn_mobs = 0b`, `spawn_phantoms = 1b`); `raining = 0b`, `thundering = 0b`. His profile after: 405 bytes, `61096f5d...`, `lifetimeXp` 712607; moved: `lastSeenEpochMillis`, `health` 350.0 to 458.0 (his maximum is 500 now); `mana` did not move. His player data: `respawn` now set, forced, overworld (the pad's F, as this file says); `foodLevel = 16` still, `foodExhaustionLevel = 2.41...`; `XpLevel = 61`, `XpTotal = 6236`; statistics 17 keys moved; the advancements file differs. **His saved inventory differs by seven items, and that is his own hand after the run:** `RUN RESTORED ... armour=4`, then the statistics read `minecraft:custom/minecraft:drop` 1581 to 1588 and `minecraft:dropped` +1 each for bone, lantern, crossbow and the four copper armour pieces. No `DRIVE drop` step exists in the run (0). |
| C15 | over the run's 3818 lines: **0** `LOOP stopped name=.* dead=false` (0 `LOOP stopped` of any kind); **0** `REGEN untracked player=`; **0** `REGEN unpaid player=`. Positive control: exactly **3** `REGEN rate=` lines |

#### PART A: EVERY LINE SAME

- **R0a, R0b:** once each.
- **R0c:** `[Rpg] Build: 0bb7ec8f`, once; not dirty.
- **R0d:** 13 of 13 pairs EQUAL: the scenario (63202 bytes) and the twelve classes named above.
- **R0e:** each of the 14 predicted lines found whole, once each; 0 `Skipping malformed`; the reward clause once.
- **R0f:** one `Selftest: dev server, 938 scenarios across 101 gates [...]`, the exact head and tail.
- **R0g:** `PACK server=none required=false hash=absent` once; 0 PACK warnings.
- **R0i:** 0 warning lines, 0 `[Rpg]` warnings, 0 stack traces, 0 exceptions, 0 row lines before his join (control: 156
  `INFO]` lines, 42 `[Rpg]` messages).
- **R0k:** 172 lines fed (the two brackets, the control, 169 commands). 2 `[Server] PARSECHECK` lines; exactly 1 parse
  failure, the control's (`Expected double`, `<--[HERE]` once); 0 `Unknown or incomplete command`, 0 `Incorrect
  argument`. The two bracket lines printed AFTER the replies, so the clause was read by counts over the whole pre-join
  log and not "between the brackets". The 169 console lines were compared with the scenario's 169 distinct commands:
  no difference either way.

#### PART B: THE ROWS

Whole run: 42 `START`, 42 `DONE` (setup and 41 rows), 4106 ticks; **0 `HURT` lines; 0 warnings, 0 exceptions, 0 stack
traces.** B.MH = 100 (setup, level 13: `SELF customHP=166.000/166.000`), B.D = 2, B.R = 0.200. Every summoned test
zombie read `MOBSEED ... zombie gs=100 source=rolled max=5000` (ruling 2).

| row | reading | verdict |
|---|---|---|
| LH1 | `SELF` and the sheet's `Max Health` at levels 1, 7, 8, 14, 15, 41, 42, 50: 100, 130, 136, 172, 179, 401, 412, 500; 0 `LEVELUP`, 0 `reached Level` | SAME |
| LH2 | `SELF customHP=100.000/100.000` then, at level 50, `SELF customHP=100.000/500.000`; 0 `HEALED` between them | SAME: not filled |
| RG1 | `REGEN rate=0.200 saturation=0.0 customHP=100.000/100.000`; `REGEN rate=2.000 saturation=0.0 customHP=100.000/500.000`; five `HEALED amount=2.000 after=<102..110>.000/500.000 dealer=self`; second `SELF` 110.000 = 100.000 + 10.000; `REGEN rate=2.000 ... 110.000/500.000` | SAME (five of "four or five") |
| LC2 | one `LEVELUP player=<him> from=7 to=8`; the `reached Level 8!` broadcast [gold, yellow, gray, aqua, gray] | SAME |
| BL1 | `MOBSEED <id> blaze gs=- source=summon max=160`; `SUMMON spawn ... weapon=blaze_lantern ... score=100 health=160.000 damage=30.000`; `SUMMONPROBE ... entity=blaze scale=1.000` | SAME |
| BL2 | `SUMMON sentry ... target=<z1> ... dist=30.104 ... reason=acquired:nearest`; bursts `n=1/3`..`3/3` at ticks 1668 and 1718; six `SUMMON hit ... authored=30.000 score=100 sent=30.000 crit=none class=0 level=0`; z1 `customHP=4760.000/5000.000`; both `SUMMONPROBE ... dist_him=2.50`; 0 sentry, shot or hit lines naming z2 (at 42); z2 `customHP=5000.000/5000.000` | SAME in the clause; **the health figures are of 5000, predicted of 1000 (ruling 2)** |
| BL3 | `DRIVE mount weapon=blaze_lantern body=<the blaze> cancelled=true vehicle=<the blaze> tick=1994`; `RIDEPROBE ... vehicle=<the blaze> passengers=[<him>] ... body_at=106.500 201.000 -3.500` at ticks 2015 and 2135, the same; full bursts at ticks 2043, 2093 and 2143 while mounted (one more begun at 1993, one at 2193); twelve `SUMMON hit ... authored=30.000 score=100 sent=30.000`; z3 `4640.000/5000.000`; **ASK1 `answer="yes"`**; after the sneak `RIDEPROBE ... vehicle=none passengers=[]`; `SELF customHP=100.000/100.000 at=106.50 202.03 -3.50 onGround=false fall=0.768` | SAME in what it tests; **`cancelled=true` for the predicted `cancelled=false`, and `onGround=false` for the predicted `onGround=true` (rulings 3 and 4)** |
| BL4 | `SUMMON fireball ... yaw=-90.00 pitch=0.00 aim=130.50 202.53 -3.50`; `SUMMON fireball-burst ... at=114.20 202.53 -3.50 victims=2 amount=60.000`; one `SUMMON hit ... victim=<f1> authored=60.000 score=100 sent=60.000` and one on f2; f3 `5000.000/5000.000`; second click `SUMMON fireball-refused ... remaining=79` | SAME (the ridden blaze's own burst also put five 30.000 hits on f1 in the row: #616's automatic fire, counted by no clause) |
| SD1 | holding `iron_sword`: `DRIVE attack Player#attack target=<the wolf> wolf d=2.086 charge=1.000 attack_damage=23.000`; 0 `cause=dismiss`; the wolf `alive=true health=160.000/160.000` before and after | SAME |
| SD2 | holding `blaze_lantern`: `DRIVE attack Player#attack target=<the wolf>`; 0 `cause=dismiss`; `alive=true health=160.000/160.000` | SAME (ruling 7) |
| SD3 | holding `bone_whistle`: `SUMMON removed ... weapon=bone_whistle body=<s3> ... cause=dismiss`; `MANA current=100.000 max=100.000` before and after; `SUMMONPROBE none store=0`; the second press: no `SUMMON spawn`, `SUMMONPROBE none store=0` | SAME |
| VS1 | `MOBSEED <id> guardian gs=- source=summon max=160`; `SUMMON spawn ... weapon=armorset:voidren ... summon=voidren_eye_guardian score=100 health=160.000 damage=44.000`; four `ARMOR slot=... item=diamond_<piece> damage=0 max=1365`; `ENTITIES GUARDIAN count=1`; `SUMMON removed ... weapon=armorset:voidren ... cause=unequip` | SAME in what it tests; **`item=diamond_...` for the predicted `item=voidren_...` (ruling 5)** |
| VS2 | `SUMMON spawn ... weapon=bone_whistle`, 0 `SUMMON refused`; the Eye's `SUMMONPROBE ... entity=guardian scale=0.147`; the wolf's `MOBSEED <id> wolf gs=- source=passive` | SAME |
| VS3 | the Eye: `Target is invulnerable to the given damage type` [red], `health=160.000/160.000 alive=true` before and after; the wolf (control): `Applied 4.0 damage to <him>'s Wolf`, `health=160.000/160.000` then `128.000/160.000` | SAME, and the reported figure too |
| VS4 | `ENTITIES GUARDIAN count=1`; `SUMMON removed ... cause=unequip`; `count=0` | SAME |
| VS5 | `Unknown weapon, shield, armor, tool or accessory: voidren_eye` [red]; `HELDID slot=0 item=empty offhand=empty` | SAME |
| VS6 | `SUMMON spawn ... weapon=armorset:voidren ... score=175 health=280.000 damage=77.000`; two `SUMMON hit ... weapon=armorset:voidren ... victim=<e6> authored=44.000 score=175 sent=77.000 crit=none class=0 level=0 element=void` (ticks 2921 and 2981); `TARGET tag=e6 ... target=self` | SAME |
| DF1 | sheet `Defense 2` then `94`; lore `Gear Score: 100`, `Defense: 15`, `Set Bonus (4 pieces):`, `+20 Defense, scales with gear score` | SAME (2 + 92) |
| DF2 | `Defense 670`; lore `Gear Score: 400`, `Defense: 135` | SAME (2 + 668) |
| DF3 | `Defense 229` | SAME (2 + 227) |
| DF4 | `Slot 0: Protection unlocked to III.`; `Slot 0 active: Protection III (+36 Defense).`; lore `Protection III` [yellow], `Defense: 171`; `Defense 706`; the cell: `Current: +36 Defense`, `Next: none. This is its highest level.`, `I: +12 Defense`, `II: +24 Defense`, `III: +36 Defense` [white], `Equipped.` [green], `Right click to unequip.` | SAME (2 + 704) |
| DF5 | `Defense 398` | SAME (2 + 396) |
| EL1 | `ARRIVAL minted ... material=elytra weapon=elytra wear=0 vanilla_enchants=0 score=null via=slot-change`; `ENCHANTS ... item=elytra material=ELYTRA gear=armor:elytra vanilla=none damage=0`; lore `""`, `Rare Elytra` [blue], no `Gear Score:` and no `Defense:`; `1365/1365 uses left (damage 0)`; enchants rolled in slots 0, 2 and 3; `Held: no stamp (reads 100)` | SAME |
| EL2 | `ARRIVAL minted ... wear=216 ...`; `ENCHANTS ... damage=683`; `682/1365 uses left (damage 683)` | SAME |
| EL3 | `1/1365 uses left (damage 1364) -- BROKEN`; slot 24 `Uses 1 x phantom membrane. Durability after: 343/1365.`; slot 31 `YELLOW_DYE` `Arming... 3` then `LIME_DYE` `Repair to 343/1365 -- 1 x phantom membrane`; `Repaired to 343/1365, using 1 x phantom membrane.` [gray]; `ITEMS material=phantom_membrane count=0`; `ENCHANTS ... damage=1022`; `30 experience levels`, `0 experience points` before and after | SAME in what it tests; **`material=phantom_membrane` for the predicted `material=PHANTOM_MEMBRANE` (ruling 6)** |
| EL4 | `ARMOR slot=CHEST item=elytra damage=0 max=1365`, the other three `diamond_<piece> max=988`; `Defense 2` then `50` | SAME (2 + 48) |
| GF1 | twice `Gear Score: 200  over 5 seats` and `Next drop rolls in: 200..215  (...)`; 17 shield lores, scores 200 200 200 202 203 203 204 204 205 207 208 209 209 210 211 211 212 | SAME |
| MR1 | Cursed Emerald, m1 at 34: three `PLAYERHIT ... source=cursed_emerald/right_click target=<m1> ... sent=27.000`; `4919.000/5000.000` | SAME in the clause; of 5000 (ruling 2) |
| MR2 | Lapis Staff: one `PLAYERHIT ... source=lapis_staff/right_click ... sent=34.000`; `4966.000/5000.000` | as MR1 |
| MR3 | Knell Beam: one `PLAYERHIT ... source=knell_beam/right_click ... element=void sent=126.000 crit=true`; `4874.000/5000.000` | as MR1 |
| MR4 | Living Lantern: one `PLAYERHIT ... source=living_lantern/right_click ... element=fire sent=45.000`, 5 s after the cast; `4955.000/5000.000` | as MR1 |
| MR5 | Crystal Shard Staff: one `PLAYERHIT ... source=crystal_shard_staff/right_click ... sent=16.000`; `4984.000/5000.000` | as MR1 |
| MR6 | at 37: 0 `PLAYERHIT` in the row; m6 (Knell) and m7 (Lapis) `customHP=5000.000/5000.000` | SAME in the clause; of 5000 (ruling 2) |
| BF1 | three chunks at rest, three `PLAYERHIT ... source=blast_fungus/right_click target=<b1> ... sent=55.000`; b1 `5000.000` to `4835.000/5000.000`; b2 at 3.000: none, `5000.000/5000.000`; his `SELF customHP=100.000/100.000` | SAME in the clause (165 off b1, 0 off b2); of 5000 (ruling 2) |
| BF2 | `BLOCKS STONE count=15`; b3 behind the wall: 0 `PLAYERHIT`, `5000.000/5000.000`; b4 in the open at the same 2.000: three `PLAYERHIT ... sent=55.000`, `4835.000/5000.000`; `BLOCKS STONE count=0` | as BF1 |
| CB1 | `active: cluster_bombs I (throws one big chunk of 55 damage in 3.25 blocks that splits into 3 of the usual)`; `BLOCKS STONE count=9`; the big blast: one `PLAYERHIT ... target=<c1> ... sent=55.000`, `4945.000/5000.000`; c2 and c3: none, `5000.000/5000.000` after the big blast and after the three small ones; `BLOCKS STONE count=0` | as BF1 |
| PT1 | `Party created. Use /party invite <player> to invite members.` [green]; twice `Party (1/6):` [gold] and `- <him> (leader)` [yellow]; `The party has been disbanded.` [yellow] | SAME |
| PT2 | `Player not found: nobody_g5` [red]; `You are not in a party.` [red] | SAME |
| PT3 | `You can't invite yourself.` [red]; `You are not in a party.` [red] | SAME |
| BT1 | `Set spawn point to 104, 201, -4 ...`; slot 0 `RED_BED` `Your Bed`, lore `Where: world 104 201 -4`, `Click to travel: stand still for 15 s`; `CHANNEL start ... waypoint=bed kind=bed at=world 114.500 201.000 -3.500` (tick 4631); the bar counts 14s down; `CHANNEL complete ... waypoint=bed kind=bed bed=world 104.500 201.100 -3.500` (tick 4931); `CHANNEL sent ... to=world 104.500 201.100 -3.500`; bar `Teleported to your Bed` [green]; `SELF ... at=104.50 201.00 -3.50` | SAME |
| BT3 | `CHANNEL start ... waypoint=bed kind=bed` (tick 4972); moved 0.6; `CHANNEL cancel ... waypoint=bed why=MOVED` (tick 4993); the red cancelled-because-you-moved bar; 0 `CHANNEL complete` in the row; both `SELF ... at=115.10 201.00 -3.50`, 15 s apart | SAME |

#### THE SEAT'S RULINGS ON THIS BOOT

1. **NOTHING FAILED AND NO ROW IS VOID. NO SECOND BOOT IS OWED.** In each of the 13 rows marked above, the clause that
   tests the feature read as predicted; what differs is a word of the prediction, and in every case the game is right.
   By the failed-clause rule none is re-run.
2. **THE SEAT WAS WRONG: TEN ROWS PREDICT A TEST ZOMBIE'S HEALTH OUT OF 1000, AND IT IS OUT OF 5000** (BL2, MR1 to MR6,
   BF1, BF2, CB1). A zombie summoned with `max_health` 1000 is seeded at five times that:
   `MOBSEED ... zombie gs=100 source=rolled max=5000`. This is not new: the fourth update's boot reads
   `customHP=5000.000/5000.000` for the same summon, in this repo. Every DIFFERENCE read as predicted (165 off b1 and
   b4, 55 off c1, 0 off every mob that must not be hit), and "under 1000" reads as "under its full 5000". The miss is
   the builder's, the reviewer's and the seat's: the seat approved the rows.
3. **BL3's `cancelled=false` WAS A WRONG PREDICTION.** The line reads `cancelled=true vehicle=<the blaze>`, and the two
   `RIDEPROBE` lines read him as its passenger. `vehicle=` is the discriminator: the fourth update's RF1, a REFUSED
   mount, also read `cancelled=true`, with `vehicle=none`.
4. **BL3's `onGround=true` WAS READ TOO SOON.** The `SELF` line is two ticks after the sneak; he is at y 202.03, dropping
   the 1.2 blocks from the blaze's back (`fall=0.768`). BL4's reads the same. Every other `SELF` in the run reads
   `onGround=true`, and there is no `HURT` line.
5. **VS1's `item=voidren_...` WAS A WRONG PREDICTION.** READ at this head: the probe's `itemId` prints a weapon id, and
   otherwise the material, so an armour piece prints `diamond_helmet` whatever set it is. That the four pieces are the
   Voidren set is read from `SUMMON spawn ... weapon=armorset:voidren` and from `max=1365` (Rare; EL4's plain diamond
   pieces read `max=988`).
6. **EL3's `material=PHANTOM_MEMBRANE`:** the line prints lower case. Letter case only.
7. **SD2 AND SD3 EACH CARRY `DRIVE attack NO_DAMAGE_EVENT attack_damage=0.000`.** It is the driver's note that a click
   with a 0-damage item raises no damage event. SD3 dismissed the wolf under the same note, so SD2's "not dismissed" is
   a live negative and not a click that never arrived.
8. **ASK1: Ben answered "yes"** (56 ticks), to "Did you see a small fireball flying with each of the blaze's shots?".
9. **THE REGENERATION TRIGGER IS STILL UNKNOWN.** C15 read 0 of the three naming lines in this run, with its control at
   exactly 3. That is a reading of four minutes on the bench, not of the live server.
10. **WHAT THE RUN LEFT MOVED, as this file said:** his respawn point (unset before, the pad's F now), exhaustion, the
    statistics, the advancements file, one chat broadcast. His saved health is 458 of his new 500.
11. **STILL UNREAD BY ANY BOOT, as the UNREAD list above says:** his own sword on the Eye, the level in chat with a
    second player, a successful invite, gliding, the drop chances, a chunk stuck to a wall, and everything a client
    draws but the one thing ASK1 asked.

## NOTES AFTER THE MERGE OF UPDATE 5 (#611, #612 TO #630)

*Appended 2026-12-20 by the seat (the lead session). Nothing above this heading is edited.*

### A. THE SEAT'S RULING ON THE GATE (2026-12-20)

**GATE-fifth-update: RUN on `0bb7ec8f` (readings `cfb414a9`). PART A every line SAME. 41 of 41 rows ran. No clause
FAILED and no row is VOID.** 28 rows read SAME to the letter. 13 rows read SAME in the clause that tests and carry a
wrong word in the prediction, each the gate's error and each approved by the seat: ten rows give a test zombie's
health out of 1000 where the server seeds it out of 5000; BL3 predicted `cancelled=false` for a handled mount and
`onGround=true` two ticks after a dismount; VS1 predicted an armour id where the probe prints the material; EL3
predicted a material in capitals. The game was right in each, so by the failed-clause rule no second boot was owed.
ASK1 was answered "yes". 0 `HURT` lines: no damage to Ben. CI on the readings commit read `completed success` on both
runs before the seat asked for the merge.

### B. THE MERGE'S RECORD, AS THE SEAT READ IT FROM ORIGIN AFTER THE MERGE

Ben's word: **"good to merge when ready."**, to the seat's question "Good to merge Update 5 (pull requests #611 and
#612 to #630) into master?". Twenty squashes on `5f77add2`, in the stack's order, each a single-parent commit whose
tree equals its PR's original head's tree and whose subject is the one given (read by the chain after each squash, and
again by the seat from the wire after the chain: 20 commits, 0 merges, 0 tree or subject mismatches):

| PR | squash | tree |
|---|---|---|
| #611 | `dabd0773` | `a9ffff9e` |
| #612 | `9cbf5d7e` | `c20e1bfc` |
| #613 | `4b18fd2d` | `7f79c887` |
| #614 | `ceefad3d` | `8e8dbc8c` |
| #615 | `390adf4a` | `dcde1525` |
| #616 | `44187b39` | `4aed8496` |
| #617 | `bd5ba515` | `8f5710a9` |
| #618 | `5a58038f` | `0391fe10` |
| #619 | `c24a8307` | `336cc557` |
| #620 | `d70725bd` | `5b890e30` |
| #621 | `05d1a3f0` | `f95534a0` |
| #623 | `6c4391a2` | `43ca6b2e` |
| #622 | `9910c0db` | `21056329` |
| #624 | `eafdacc9` | `80f0e2a3` |
| #625 | `e7577aeb` | `17354345` |
| #626 | `e7b1f5a0` | `19769496` |
| #627 | `c61a5a45` | `cca07736` |
| #628 | `e9ae963f` | `08ba9fc9` |
| #629 | `a3b424eb` | `b4848c9d` |
| #630 | `a2189441` | `e7bf194c` |

`master` is `a2189441631338d06cd96548e069ee0bb7886fb8`; its tree `e7bf194caebb2dd022c9251df17aa5dc92d017a9` equals
`gate/fifth-update`'s at `cfb414a9`, the required final tree of the seat's merge approval. #611 needed no rebase (its
base was master's tip). Each of the other 19 was rebased onto the squash below it (`git range-diff`: every commit `=`;
the tree EQUAL before and after), with its base moved to `master` before the rebased head was pushed. #623 was
squashed before #622: that is the stack's order.

**BEN'S CI-CARRIED RULE (2026-12-17) was used for 18 of the 20.** #611 was squashed on green checks read on its own
head. #626's original head carried one cancelled, superseded run beside its two green ones, so its CI was not carried:
the chain waited for the rebased head's own checks (`build COMPLETED SUCCESS` twice). After the last squash the push
run on `a2189441` read `completed success` before the bundle was built.

**THE CHAIN STOPPED TWICE, AT #618, AND THE CAUSE IS IN `scripts/check-absorbed.sh`.** The chain started at 08:11:06.
After #618's squash (master `5a58038f`, tree EQUAL) the absorbed check printed its two header lines and nothing more
for 18 minutes. The seat stopped the three frozen processes (its own), the chain printed its STOP, and a restart at
08:33:27 skipped #611 to #617 as merged and froze at the same place. **Executed:** the script's search reads
`git log --format='%H %T'` through a here-string; at 798 and 799 commits (65435 and 65517 bytes) Git Bash's bash 5.3.9
reads it, and at 800 commits (65599 bytes) it never does (`timeout 15`, exit 124); the same 800 lines through a pipe
are read. master reached 800 commits at #618's squash. *(Corrected the same day: the seat first wrote, here and to
Ben, that the script would hang on every run from then on. That was an inference from those three sizes and it is
wrong. A builder sent to fix the script ran it at 812 commits and it answered in a second; by its execution the
here-string is undelivered only when its length is 65536 to 65663 bytes, which a history of exactly 800 commits is
and one of 801 is not. The builder stopped, changing nothing.)* **The seat's ruling for this merge:** the last 13 verdicts
(#618 to #630) come from a scratch copy of the script with two lines changed (the here-string becomes
`printf '%s\n' "$HISTORY" | awk`; the repo path comes from a variable), under a 300-second limit. Before use the copy
printed byte-identical output to the script on a 799-commit base, for an absorbed branch (exit 0) and for one not yet
squashed (INCONCLUSIVE, exit 2). Each of those 13 PR comments says so. The third start, 08:38:00, ran to "STOP: chain
complete" at 08:49:58. The seat's first attempt at the copy changed nothing (a quoting error); its own printed counts
showed that before anything was run with it. **All 20 PR conversations carry a verdict with its control line: 20 of
20 `control: PASS` and `ABSORBED` at the PR's own squash, counted before the delete.** No CI re-run, no untracked file.

**Squash subjects were given explicitly for all 20**, built from the titles as read from the remote with the
"(Ben, date)" and "(NOT BOOTED)" tails dropped; #630's says what the boot read. **The bodies** were drafted by two
helpers from each PR's body, its diff, the seat's log and the readings; the seat read all 20, checked a sample of
their claims against the code at each head, and made four small wording edits. **The one review a LIGHT PR owes after
the boot** was done by the seat from origin for #611, #614, #617, #619, #622, #624 and #625: no defect.

**Clean-up:** #564 was pointed at `master` first (read back: `master OPEN`); then the 20 branches were deleted on
origin in one push (20 "deleted" lines; the wire read 24 heads before and 4 after; 0 of the 20 PRs closed unmerged).

**The live bundle was built on `a2189441`** by `./scripts/live-bundle.sh` (the seat ran it, 2026-12-20, 08:50:54 to
08:52:59, exit 0): plugin jar SHA-256 `74cc9b4a8368aca3db01c93a5900d2267c4867b710a062f8410f1eb0e8c379e3` (4415796
bytes), CHANGED from update 4's `96a22e47`. **Pack sha1 `382ea14fc7708d369098c1f8b902b1c74f0febef`, 31826 bytes,
UNCHANGED** (zip SHA-256 `f8a74525...`, the same as the last bundle's). `custom.jar` and the PacketEvents jar are
byte-identical to the last bundle's; Paper (`26.3.build.273-stable`) and PacketEvents (`2.14.0`) are its pins.
`SERVER-SETTINGS.txt` differs only in the build id on its first line (READ, by `diff`). So the live server needs the
plugin jar swapped and nothing else. Ben was told.

### C. OPEN FOR BEN, OR OWED (recorded, not acted on)

- **READ BY NO BOOT, and Ben's to try on the live server:** the level in a chat line, a second player seeing a
  level-up line, and its sound; a successful party invite, a join, a kick; gliding on the elytra, its wear and its stop
  at 1 use left, and the login conversion of a worn one; any roll at the new drop chances; a Blast Fungus chunk stuck
  to a wall with a mob flush against it, and a mob in a doorway; his own sword on the Voidren Eye; a crafted or dropped
  item under the gear score floor; a bed teleport from a real bed, and a broken bed; a dismiss with the weapon in the
  off hand or by a rider; everything only a client draws (the full-size blaze, the fireball's look, the set-bonus
  line, the last 3 blocks of a 35-block beam).
- **THE REGENERATION BUG'S CAUSE IS STILL UNKNOWN.** #623 removes the way the loop could stop for good and adds the
  log lines that will name the cause on the live server: a `LOOP stopped` line with `dead=false`, a `REGEN untracked`
  line, a `REGEN unpaid` line, or health that stops rising with none of them.
- **Told to Ben, not answered (each ships as built):** Cursed Emerald and Lapis Staff at 35 with the last 3 blocks of
  the beam not drawn, or at 32; the Crystal Shard Staff at speed 3.5 (35 blocks in half a second, weaker homing) or
  its old speed reaching 36 in 0.6 s; the Cluster Bombs hover saying "in 3.25 blocks"; lava and fall damage reduced by
  Defense; if another plugin on the live server owns `/p`, ours is silently not added. Level Defense and the Ward
  Charm stay flat on his word: "We will cover this later".
- **Corrected to Ben on 2026-12-20:** the seat had said a mob at the Cluster Bombs big chunk's centre is caught by
  none of the three small blasts. Executed by the builder: it is caught by all three, by 0.05 of a block; a mob 2
  blocks out toward one small chunk is caught by one of the three, where it was three.
- **SEAT PLACEHOLDERS, OPEN FOR BEN:** the four Voidren piece names and the set's tooltip line, and the Eye taking no
  summon slot; every new party line; the Blaze Lantern's bolt item and scale, the ridden fireball's speed, range (24),
  item, scale and visuals, its three tooltip lines, the silent refused click, the burst at the end of range; the gear
  score floor losing to the soft cap of 400; the elytra's 1-use-left notice; the barter's 0.05 for the Blast Fungus;
  the level stopping at 50 in chat and `/rpg playerxp` telling nobody; "Your Bed" and its lore; `split_distance` 2.5;
  a returning player keeping his saved health under the new level table; Protection showing a decimal; a broken
  armour piece counting in the set's average; the three-line wall rule and what counts as solid.
- **BEN'S TWO RULINGS ON THE PROCESS, 2026-12-20, not yet in any rules file:** "Skip gates for pure number changes";
  and, to "Do you want pure number changes batched into one piece per update and built by Sonnet?", "yes let's do
  that". Owed: a PR to `.claude/rules/gate-tiers.md` and a row in the seat's roles table. Until then the seat's log
  carries them.
- **OWED, small, folded into the next piece that touches `scripts/`: `scripts/check-absorbed.sh` hung in Git Bash at
  exactly 800 commits of history and works again from 801** (section B, with its correction). Its search should not
  pass the history through a here-string, so that no base can land in that window. `scripts/check-crlf.sh` also uses
  two here-strings, each on one short record. *(This bullet first said the script hangs from 800 commits on and put
  the fix first for the next base. Both were the seat's error.)*
- **OWED, for the next base:** the two unexecuted cells of #628's nameplate test; `needs_sight` on an effect that is
  not a burst is silently ignored; the next-tick heal after `/kill`; `OnlinePlayerTaskTarget` repeats a private record
  of the profile autosave; the nameplate and health-reconcile loops have no running guard; a broken armour piece's
  tooltip still prints its Defense; `addLifetimeXp`'s javadoc says it touches no Bukkit API; `bone_club.yml`'s stale
  "ONLY BY /rpg give" comment; a dated note on GATE-second-update's LT1 readout row.
- **OWED, for the next gate's writer:** a test zombie summoned with `max_health` 1000 is seeded at 5000; the armour
  probe prints the material, never an armour id; a `SELF` line two ticks after a dismount is mid-air; a handled mount
  reads `cancelled=true`, and `vehicle=` is the clause that discriminates; a `mount` step needs `hold: empty`.
- **NOT IN THIS UPDATE:** the Scorch and Ignite rework. Ben took a summary to another chat on 2026-12-20; nothing is
  built until he brings back what he wants.
- **OWED, carried and still waiting for Ben:** PR #566 (his CI-carried merge rule, used again here);
  `.claude/rules/gate-rows.md` lists `weaponLevelDamage` as a term of every weapon hit; `CLAUDE.md` says Java 25 while
  the dev server runs Java 26.
- Ben's dev world after this boot: his respawn point is the test pad (it was unset; the pad stays in place);
  difficulty "normal"; his profile's `lifetimeXp` 712607. After the restore he dropped seven items by hand; a later
  gate's carried state reads his inventory fresh.
- Whether Ben's live server now runs this master is not known to the seat: he updates it himself.
