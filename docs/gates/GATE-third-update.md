# GATE — THE THIRD UPDATE: VANILLA GEAR ARRIVES AS OURS, THE TOOL ENCHANTS, THE HEADROOM GUARD, THE BLAZE RIDDEN, THE WOLF'S JUMP, A RELOG, AND ONE ASK (2026-12-18)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of update 3 (the seat's brief "G3", 2026-12-18). **Every prediction below was written before any boot.** No boot without
the seat's approval from origin and Ben's own "ready".

**Ben's words on it (word for word, to the seat):** asked whether update 3 is complete, *"yes that is update 3 in it's
entirety"*; asked whether a second player could join for the creative fix (#582), *"It will get tested later"*; on getting
off the blaze in the air, *"Normal fall damage"* (no safe landing is armed).

**THE STACK** (each on the one below it; this branch on the top): #568 `gate/solar-divergence` (FROZEN; its rows run here by
its own scenario), #569 `u3/a-cooldowns-survive-relog`, #570 `u3/b-held-press-no-cooldown-line`, #571
`u3/c-vanilla-armour-converts`, #572 `u3/d-tools-and-shield-convert`, #573 `u3/e-tool-enchants`, #574
`u3/f-ability-stone-look`, #575 `u3/g-sidebar-level-lines`, #576 `u3/h-catalogue-prediscovered`, #577
`u3/i-bone-whistle-jump-and-sounds`, #579 `u3/j-rideable-blaze-flight`, #581 `u3/k-rideable-blaze-burst`, #578
`u3/settings-menu-rework`, #580 `u3/hide-attribute-lines`, #582 `u3/m-creative-takes-no-damage`, #583 `u3/l-ride-headroom`
(`eab97fab`), and this branch, **`gate/third-update`**.

**WHAT THIS BRANCH ADDS:** this document; its scenario `paper/src/main/resources/selftest/GATE-third-update.yml` and its
index line; `GateThirdUpdateCommandTest`, `GateThirdUpdateNumbersTest`, `SelfTestEnchantProbeTest`; the four shared tests'
gate counts (98 to 99); and **ONE READ-ONLY SELFTEST PROBE (the seat's G11)**, `probe_enchants "<held|slot 0-40>"`, which
prints one line, `ENCHANTS slot= item= material= gear= vanilla=<key:level,…|none> damage= hide_enchants=`, and changes
nothing (`SelfTestEnchantProbe`, its case in `SelfTestDrivers`, its refusal in `SelfTestStaging`). WHY: no existing step
reads an item's VANILLA enchantments from the server (`probe_held` and `probe_armor` read our own state); TE and AR2 need
them. It is reachable only inside `/rpg selftest`, which `SelfTestGuard` refuses off the dev server. No other main source.

**GAME MODE: SURVIVAL THROUGHOUT (the seat's G2).** No row is read in creative. The run refuses any other mode
(`SelfTestGuard`, READ). Every AUTO reading is a reading of the SERVER, never of the client.

**BEN'S TIME (the seat's G12; an ESTIMATE from the scenarios' waits, `GateThirdUpdateNumbersTest.g12_theWaitsOfEachCommand`,
EXECUTED):** `/rpg selftest solar-divergence`, 2919 ticks of waits (146 s), its two real-hands rows' windows and its ask
included: **about 3 minutes**. `/rpg selftest third-update`, 665 ticks of waits (33.25 s) plus the ask's answer: **about 1
minute**. The relog row: about 20 seconds away, a join and four presses: **about 2 minutes**. **In all, about 6 minutes
after his login.** The waits are executed; the margin for row starts, typing and a join is estimated.

## THE ONE BOOT: TWO COMMANDS, THEN ONE ROW BY HIS HANDS (the seat's G1)

1. **`/rpg selftest solar-divergence`**: GATE-solar-divergence's own rows (WN1, RD1, LF1, AT1, ASK1), by its own FROZEN
   scenario, unchanged. **Their predictions are not restated here: their account is `docs/gates/GATE-solar-divergence.md`.**
   **That gate's PART A (R0) is SUPERSEDED by this gate's PART A**: the build line names THIS head, and its R0e and R0f
   figures move (below). Its CARRIED STATE C7, C13 and C14 (the `fall_damage` rule) stand, and the booter ticks them.
2. **`/rpg selftest third-update`**: this gate's AUTO rows.
3. **RL1, THE RELOG ROW, Ben's own hands, last** (the seat's per-gate exception, G6).

### G1: EACH FROZEN PREDICTION READ AGAINST THIS GATE'S BASE (`eab97fab`), ROW BY ROW

The question for each row: can any PR above #568 change what it predicts? **READ, and none can.**

- **What the stack changed in the selftest itself (READ, `git diff` of `gate/solar-divergence` to `eab97fab`):** in
  `paper/src/main/java/…/selftest/` only comment lines moved (`Scenario.java`, `SelfTestDrivers.java`,
  `SelfTestService.java`, #569's javadoc); no scenario file and no gate file moved. In
  `GateSolarDivergenceNumbersTest`, one edit: #573 restated `MAIN_DEV` from 46 enchants to 49.
- **WN1 (the window; the cast by the driven drop):** #569 changes what a QUIT does to his cooldowns (it keeps the live ones);
  `trigger`'s start and the `COOLDOWN start` writer are unchanged, and WN1 has no quit; `clear_state` still clears every
  cooldown (its javadoc, READ). #570 changes the weapon press notices (`WeaponFire`, `WeaponCooldownNotice`); the stone's
  notice is `StoneNotice`, unchanged. #574's stone is still found by its key (`StoneItems.isStone`), and its pick labels
  are unchanged. #575 (sidebar), #576 (catalogue) and #580 (an item flag, display only) touch nothing WN1 reads.
- **RD1 (the reduction; two vanilla `damage` hits):** #582 adds a statement to `BukkitCombatant.applyNow` after the sides
  guard, which refuses only a CREATIVE or SPECTATOR victim (`CreativeExemptionTest`, READ); the run is SURVIVAL, so the
  door answers no and every later statement runs as before. The `HURT` and `REDUCTION` writers are unchanged.
- **LF1 and AT1 (his own launch and attack):** #583's guard applies only to a FLOWN ride (`RideHeadroom.applies`, a ride
  with `fly:`), and neither row rides. #582's knockback door (M7) refuses only a creative or spectator victim. #579, #581,
  #577: no summon in either row.
- **Every row's Build-screen pick** (`build`, then clicks by label `Class`, `Melee`, `Element`, `Fire`, `Q: `, `Solar
  Divergence`): #578 reworked the SETTINGS screen, which no frozen row opens; #574's `BuildPickerMenu` change re-draws the
  stone's lore after a FRAGMENT or ASPECT save only, and the rows pick Q; #580's `MenuIcons` change adds a display flag.
- **#571 and #572 (arrivals):** the frozen scenario puts no vanilla item on him (its only `item replace` steps empty the
  five slots to air, 5 hits; READ) and the stone it gives is ours (tagged, so `LEAVE_TAGGED`, `ArrivalClaimsTest`).
- **ASK1 (the bar):** `UltimateWindowService` is unchanged by the stack.
- **R0:** superseded, as above. **No frozen row prediction is moved; the frozen gate is not edited.**

### WHAT `solar-divergence`'S END LEAVES FOR RL1 (READ)

His cooldowns after it: WN1, RD1 and AT1 cast `solar_divergence`, each row opening with `clear_state` (every cooldown
cleared), and the run's snapshot puts back his cell, **mage/fire**, whose Q is **`smolder`** (his builds file holds no
mage/fire cell, so the pool default `builds/mage_fire.yml` applies: ultimate `smolder`, cooldown 6000 ticks; left
`ember_step`; right `solar_grenade`, cooldown 200 ticks). `solar_divergence`'s cooldown is on another key. **So at RL1 his Q
is NOT on cooldown: he casts it.** `third-update` casts no stone ability (it gives no stone), and its rows open with
`clear_state` too.

## UNREAD HERE, AND WHAT HOLDS EACH (the seat's G9)

- **EVERY ROW OF #582 (nobody in creative takes damage).** It needs a second real player; Ben: *"It will get tested
  later"*. **No boot has shown it.** Held by `CreativeExemptionTest`, `CreativeExemptionWiringTest` and the first-pass
  review. **OWED AFTER THE UPDATE, for Ben to run on live, quoted from #582's body:**
  1. Breacher at a creative player: up to four `EXEMPT refused damage … element=kinetic` lines and up to four `EXEMPT
     refused knockback … strength=0.100` lines, no HURT line on him, and he is not pushed. Read from the log by EXEMPT,
     plus Ben's eyes for the push.
  2. Lapis Staff at a creative player: one `EXEMPT refused damage … element=kinetic` line, no HURT line.
  3. The same with the victim in SPECTATOR. Whether the ray or the pellet even reaches a spectator is unread.
  4. Control, in SURVIVAL: the same two weapons still land, and the HURT lines appear.
  5. A status from another player on a creative player: rooted or soaked from `solar_grenade` or `void_slash` gives one
     `EXEMPT refused status=` line.

  #582's sixth row (Ben in CREATIVE takes a void tick) is not run: the seat's G2 reads no row in creative.
- **Arrivals from a chest, from a mob's drop and at a join** (#571 rows 2, 3, 6; #572 rows 1, 2, 6); an enchanted ARMOUR
  piece (#571 row 5); netherite still converting (#571 row 7, #572 row 7); Wither Rot left alone (#571 row 8); the shears
  still shearing and the shield still blocking (#572 rows 4, 5). Held by `ArrivalClaimsTest`,
  `ToolsAndShieldArriveContentTest`, `CritFixtureArrivalTest`, `BootCountLinesTest`; the join walk and the slot change are
  the same `convertArrival`, which AR1 to AR4 drive.
- **The enchanting table's offerings, buying at the table, digging with Fortune, Silk Touch and Efficiency, the tooltip and
  the glint, the grindstone, a tool rolled before #573** (#573's list). Held by #573's unit tests
  (`CarriedVanillaToolEnchants`' and `VanillaToolEnchantItems`' tests); TE reads the vanilla enchantment arriving and
  leaving on the server's item, which no unit test ran.
- **A server restart clearing cooldowns** (#569 row 5, the known limit), **a weapon press cooldown across a relog** (#569
  row 4) and **a stone ability over a minute** (#569 row 1: RL1's ultimate stands for a long cooldown). Held by
  `CooldownTrackerTest`.
- **The headroom guard against a wall, past a ledge and from inside a block; the wolf under a ceiling; the dismount under a
  ceiling** (#583 rows 2, 2b, 3, 4). Held by `RideHeadroomTest` and the wiring test. HR1 dismounts on the floor AFTER turning
  its ceiling back to air (amendment 1, A2), so no row dismounts under a ceiling.
- **WASD on the blaze** (#579 row 8) and **a dismount between two saddle bolts** (#581 row 7, K5); **the wolf's own leap
  after a ridden one, and `reason=airborne`** (#577's W1, own leap). Not in the seat's G5. Held by `SummonRideTest`,
  `SaddleBurstWiringTest`, `SummonLeapTest`.
- **Everything a client draws or plays:** the bolts' look, the turn on a blaze, the tooltip, the stone's look (#574), the
  sidebar (#575), the catalogue (#576), the settings screen (#578), the hidden attribute lines (#580). **The Bone Whistle's
  two sounds are the ONE ASK (ASK1).**
- **The six LIGHT PRs (#570, #574, #575, #576, #578, #580) get no rows** (`gate-tiers.md`); their looks are
  `docs/PLAYTEST.md` lines.

## THE CLOCK (READ)

- Every wait is a real wait on his own scheduler; a row's ticks are the file's own waits
  (`GateThirdUpdateNumbersTest.clock`, which is `GateSolarDivergenceNumbersTest.clock`).
- `SUMMON …`, `RIDE …` and `RIDEPROBE` lines end in `tick=` (the server tick). **The ticks bound here are BZ1's three
  `saddle-shot` lines (0, 4, 8 apart, the line's own `tick=`), and BW1's and BZ1's ORDER.** Every other `tick=` is
  reported. `ARRIVAL`, `ENCHANTS`, `PROBE`, `HURT` carry no tick. Order is the log's.
- **A NON-WAIT STEP COSTS NO SERVER TICK (amendment 1, A10; READ, `SelfTestRun.advance`).** The steps run in one `while`
  loop in the same tick. The loop returns, to resume later, only at a `wait` (`onEntityLater(player, this::advance, n)`), an
  `ask`, `pad`, `strike_at_age`, `await_fuse` or `await_fight`, a failed `preflight`, a SKIPPED step, and a `kill` command
  (`SelfTestStaging.isKill`, then `settle(0)`, which goes on in the SAME tick when no `LivingEntity` within 48 is dying,
  and otherwise a tick at a time). So `cmd`, `rotate`, `ride_input`, `reload`, `hold`, `mount`, `sneak` and every probe land
  in the tick of the wait before them, and a row's clock is the sum of its waits (`clock`). **Every tick-exact binding
  here rests on that read:** BZ1f's `remaining=39`, BW1's presses at +5 and +27, BZ1d's 83, HR1's 13-tick hold. The one
  kill inside a row's clock before a binding is none: every `kill` is a row's last steps. BZ1's three saddle-shot gaps
  (0, 4, 8) are the lines' own `tick=` and do not rest on it.

## WHAT BEN TYPES

**PART A needs nothing from Ben, and he is not online for it.** Then, after "R0 PASSED":

1. **He logs in and types `/rpg selftest solar-divergence`** and follows that gate's own WHAT BEN TYPES (its LF1 and AT1
   ask his hands; its ASK1 asks him one thing).
2. **He types `/rpg selftest third-update`.** A line tells him to keep his hands off until a question appears. The rows put
   armour, a pickaxe, a shield and shears on him, then ride a blaze for him (under a stone ceiling, then in the open) and a
   wolf (two jumps and a bite). **At ASK1 a gold line asks:** *"Did you hear a growl when the wolf jumped, and a different,
   snapping sound when it bit? Answer: yes, or no."* He answers in chat in his own words.
3. **RL1, by his hands (below).**
4. Then `/stop`, and nothing else.

What `third-update` changes, and what the run puts back (READ, `SelfTestSnapshot`): his inventory, worn armour and off hand
(emptied, then the rows' items), his accessories (cleared), his class (set to mage by each riding row: `class: "mage"`), his
gear-score stamp (dev `gearscore set`), his mana, the trace switch (on), night, clear weather, difficulty normal, two
gamerules, and the three-by-three ceiling. **HR1 turns the ceiling back to air ITSELF, before its dismount** (amendment 1,
A2: a `fill … minecraft:air` anchored on the marker h1, read as air), so the `save_blocks` restore at the next row's start
and at the run's end then puts air back over air: it has nothing to do unless HR1 stopped before its own removal. The
marker h1 (tagged `selftest`) is killed at HR1's end, and the restore removes any tagged entity left.
His summons are removed at the run's end (`SelfTestRun.end`, READ).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

C1. The seat's approval of this gate from origin; Ben's own "ready".
C2. **The heads:** `git ls-remote --heads origin` for every branch of THE STACK above and `gate/third-update`, each EQUAL to
    what the seat diffed; CI green on each head by its head commit. `git status --porcelain` prints nothing; `git rev-parse
    HEAD` equals `gate/third-update`'s.
C3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
C4. **No JVM:** the `java.exe` count is 0; `tail` 0.
C5. **The baseline log** copied before the boot rotates it, sizes equal, its `[Rpg] Build:` line quoted.
C6. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-third-update`, with file and copy counts. His profile file's bytes, SHA-256 and
    `lifetimeXp` (**PREDICTED SHA-256 `b48f5027…fc9f0`**, as GATE-solar-divergence read it; if it differs, his level is
    re-read and named before the boot); his builds file's SHA-256 (**PREDICTED `ece78d65…7658b`**), both read again after.
C7. **The world's saved difficulty, time and weather, before and after** (the world's saved difficulty, not
    `server.properties`, is what the game uses; it read PEACEFUL once and voided two runs). Both scenarios set difficulty
    normal, night and clear in their setups, and the snapshot puts each back. **And GATE-solar-divergence's C7 (the
    `fall_damage` rule, PREDICTED ON before), by its own instrument.**
C8. **REPORTED, not bound:** `mining.dev-pack-on-join` in `run/plugins/Rpg/config.yml`; no `run\rpgfight`.
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed
    jar's mtime NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read**; his first `joined the game` time beside it.
C12. **Ben types the two commands, in order.** GATE-solar-divergence's C13 (its fall-damage steps) is ticked from its run.
C13. **BEFORE RL1, THE BOOTER TURNS THE TRACE ON:** appends `rpg mobtrace` to the console feed file once, and reads its reply
    (`Mob trace ON …`). The `COOLDOWN start` line is written only while it is on (READ, `RpgPlugin.onCooldownStart` checks
    `adapters.mobTrace()`), and each run's snapshot puts the switch back as the run found it, so after the two runs it is
    OFF. **If the reply reads `OFF`, it is appended once more.** After RL1, once more, and its reply read `OFF`.
C14. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile, builds and the world read again against the backup; every field that moved
    is named. **CORRECTED BY AMENDMENT 1 (A6): #569 WRITES NOTHING TO SAVED PLAYER DATA.** Its tracker is in memory only
    (READ: `CooldownTracker.onQuit` keeps his live entries in the map; `PlayerProfile`'s record has no cooldown component,
    and `cooldown` matches nothing under `storage/src/main/java` or `paper/…/profile/`, 0 files, against `mana`'s 3, the
    control). **PREDICTED: after RL1 his profile file holds NO cooldown key, and none moved.** His file's keys before the
    boot (READ, `run/plugins/Rpg/players/<his uuid>.json`): `schemaVersion`, `playerId`, `archetypeId`, `elementId`,
    `level`, `experience`, `unlockedAbilities`, `lastSeenEpochMillis`, `nexusSlot`, `lifetimeXp`, `starEnabled`,
    `vaultMigrated`, `stoneEnabled`, `souls`, `health`, `mana`. **EXPECTED TO MOVE, named, not findings:**
    `lastSeenEpochMillis` (every quit); `mana` and `health` (a quit saves his live pool and health, READ, `RpgListeners`'
    quit: "the profile's save captures his LIVE MANA"); `souls` (his souls go into the cached profile at a quit); and
    `experience`, `lifetimeXp`, `level` only if a Smolder pulse or the grenade kills a mob near him (ordinary play). A
    `quiver` key may appear (the record's last component; INFERRED, not read, whether a mage's quit writes it). **ANY
    COOLDOWN DATA IN A SAVED FILE IS A FINDING FOR THE SEAT.**

## PART A — THE DEV BOOT, NOBODY ONLINE. IF ANY R0 FAILS, STOP

**GATE-solar-divergence's PART A, restated for this head** (its R0a, R0b, R0h, R0j and its A3 lines stand word for word;
nothing in this stack moves their sources). What moves:

- **R0c:** `[Rpg] Build: <sha>`, `gate/third-update`'s head, shortened, and the tree it was built from named. Not `-dirty`,
  not `unknown`. **Not predictable before the commit that carries this line; read against C2.**
- **R0d, THE JAR'S BYTES** (`unzip -p` of the DEPLOYED jar, piped to `sha256sum`, beside the checked-out file), **PREDICTED
  EQUAL** in each pair: `selftest/GATE-third-update.yml` beside the checked-out
  `paper/src/main/resources/selftest/GATE-third-update.yml`; `io/github/butterflysmp/rpg/paper/selftest/SelfTestEnchantProbe.class`
  beside `paper/target/classes`' (this branch's probe); `io/github/butterflysmp/rpg/core/summon/RideHeadroom.class` beside
  `core/target/classes`' (#583, the stack's top below this branch).
- **R0e, THE CONTENT LINES, ON A DEV BOOT.** The main `Loaded` line, `[Rpg] ` and the timestamp stripped, **EQUAL** to:
  `Loaded 35 abilities, 67 visuals, 5 statuses, 7 elements, 49 enchants, 28 pools, 8 fragments, 7 aspects, 42 weapons, 1 shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`
  (`GateThirdUpdateNumbersTest.r0_theLoadedLine_49Enchants`, executed through the dev-on walk). **The stack moves one figure:
  46 enchants became 49** (#573: silk_touch, fortune, efficiency). **0 `Skipping malformed` lines.** Every other line of
  `LiveLoadedLinesTest.LIVE_LINES` as GATE-solar-divergence's R0e reads it. **`Loaded 3 summon(s)`** and **0 `Skipping
  summon` lines**: NO LINE NAMES THE BLAZE'S `ride:` OR `fly:` (READ, `SummonLoader`: a file that fails its ride or fly
  block is skipped whole, with that line); `r0_threeSummonsLoaded_theBlazeWithItsRideAndFly` loads the shipped file with
  both.
- **R0e2, CONVERT ON ARRIVAL (#571, #572):** exactly this line, `[Rpg] ` and the timestamp stripped, as
  `BootCountLinesTest.convertOnArrivalIsMeasured` prints it at this head (copied from the executed output, not retyped;
  `r0_theConvertOnArrivalLine_isTheOneTheGateQuotes` asserts this document carries it whole):
  `Convert-on-arrival: 74 materials {bow=bow, chainmail_boots=chainmail_boots, chainmail_chestplate=chainmail_chestplate, chainmail_helmet=chainmail_helmet, chainmail_leggings=chainmail_leggings, copper_axe=copper_axe, copper_boots=copper_boots, copper_chestplate=copper_chestplate, copper_helmet=copper_helmet, copper_hoe=copper_hoe, copper_leggings=copper_leggings, copper_pickaxe=copper_pickaxe, copper_shovel=copper_shovel, copper_spear=copper_spear, copper_sword=copper_sword, crossbow=crossbow, diamond_axe=diamond_axe, diamond_boots=diamond_boots, diamond_chestplate=diamond_chestplate, diamond_helmet=diamond_helmet, diamond_hoe=diamond_hoe, diamond_leggings=diamond_leggings, diamond_pickaxe=diamond_pickaxe, diamond_shovel=diamond_shovel, diamond_spear=diamond_spear, diamond_sword=diamond_sword, golden_axe=golden_axe, golden_boots=golden_boots, golden_chestplate=golden_chestplate, golden_helmet=golden_helmet, golden_hoe=golden_hoe, golden_leggings=golden_leggings, golden_pickaxe=golden_pickaxe, golden_shovel=golden_shovel, golden_spear=golden_spear, golden_sword=golden_sword, iron_axe=iron_axe, iron_boots=iron_boots, iron_chestplate=iron_chestplate, iron_helmet=iron_helmet, iron_hoe=iron_hoe, iron_leggings=iron_leggings, iron_pickaxe=iron_pickaxe, iron_shovel=iron_shovel, iron_spear=iron_spear, iron_sword=iron_sword, leather_boots=leather_boots, leather_chestplate=leather_chestplate, leather_helmet=leather_helmet, leather_leggings=leather_leggings, netherite_axe=netherite_axe, netherite_boots=netherite_boots, netherite_chestplate=netherite_chestplate, netherite_helmet=netherite_helmet, netherite_hoe=netherite_hoe, netherite_leggings=netherite_leggings, netherite_pickaxe=netherite_pickaxe, netherite_shovel=netherite_shovel, netherite_spear=netherite_spear, netherite_sword=netherite_sword, shears=shears, shield=shield, stone_axe=stone_axe, stone_hoe=stone_hoe, stone_pickaxe=stone_pickaxe, stone_shovel=stone_shovel, stone_spear=stone_spear, stone_sword=stone_sword, wooden_axe=wooden_axe, wooden_hoe=wooden_hoe, wooden_pickaxe=wooden_pickaxe, wooden_shovel=wooden_shovel, wooden_spear=wooden_spear, wooden_sword=wooden_sword}`
  **and 0 `Refusing arrival claim` lines.**
- **R0e3, THE TWO SOUNDS (#577):** **0** `[Rpg]` WARN lines naming `entity.wolf.growl` or `entity.evoker_fangs.attack` (the
  form one would take, READ, `ContentValidator`: `visual '<id>' names sound '<key>', which is not a sound event`).
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 860 scenarios across 99 gates [melee-cell, …,
  solar-divergence, third-update]`: 849 across 98 before it, plus this gate's 11 rows (`SelfTestScenariosTest`, executed).
- **R0g, THE PACK:** `[Rpg] ` then `PACK file=pack/rpg-pack.zip sha1=382ea14fc7708d369098c1f8b902b1c74f0febef bytes=31826`
  (`r0_thePackLine_unchanged`, executed through `PackBytes.fromJar`). **No PR in this stack changes the pack** (READ: no
  resourcepack file in the stack's main diff). `[Rpg] PACK server=none required=false hash=absent`; 0 `[Rpg]` WARNING lines
  beginning `PACK`.
- **R0i, NAMED ABSENCES, before his join:** **0** lines matching `WARN]|Refusing|Skipping|SEVERE`; **0** stack traces naming
  our package; **0** `ARRIVAL`, `ENCHANTS`, `RIDE`, `SUMMON`, `EXEMPT` lines. **A prediction no test executes.**
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT**: every command of the table below, in its order,
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (51 console lines between the brackets,
  53 in all). **PREDICTED:** 2 `[Server]` lines; **exactly 1 parse reply** after `Done`, the control's (`Expected
  double`); **0** of the 16 rows of ours a parse error (their replies REPORTED). **A parse error on any form is an R0
  failure: STOP**, except a form used only by BW1 (the wolf's placing), which makes BW1 and ASK1 NOT RUN and is told to the
  seat before Ben logs in.
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (50), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-third-update.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 50 (34 vanilla, 16 ours;
`GateThirdUpdateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 50). "NEW TO ANY BOOT":
no other scenario file sends the string (`comm -23` against the 98 others, 1356 strings, EXECUTED 2026-12-18): 18 (15, and amendment 1's marker, its air fill and its kill). RL1's
console line (`rpg mobtrace`, C13) is ours and is not in the table.

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 2 | `execute align xz positioned ~2.5 ~ ~-5.5 run tp @e[tag=c1,distance=..16,limit=1] ~ ~ ~ 0 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~-5.5 run tp @e[tag=c1,distance=..16,limit=1] ~ ~ ~ 0 0` — **NEW TO ANY BOOT** |
| 3 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:blaze,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:blaze,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 4 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` |
| 5 | `execute at @e[type=minecraft:marker,tag=h1,distance=..16,limit=1] run fill ~1 ~3 ~-1 ~3 ~3 ~1 minecraft:air` | `execute if entity @s run execute at @e[type=minecraft:marker,tag=h1,distance=..16,limit=1] run fill ~1 ~3 ~-1 ~3 ~3 ~1 minecraft:air` — **NEW TO ANY BOOT** |
| 6 | `execute positioned ~ 201 ~ align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=z1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute positioned ~ 201 ~ align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=z1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 7 | `fill ~1 ~3 ~-1 ~3 ~3 ~1 minecraft:stone` | `execute if entity @s run fill ~1 ~3 ~-1 ~3 ~3 ~1 minecraft:stone` — **NEW TO ANY BOOT** |
| 8 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 9 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 10 | `give @s minecraft:shears` | `execute if entity @s run give @s minecraft:shears` — **NEW TO ANY BOOT** |
| 11 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 12 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 13 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 14 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 15 | `item replace entity @s armor.legs with minecraft:golden_leggings` | `execute if entity @s run item replace entity @s armor.legs with minecraft:golden_leggings` — **NEW TO ANY BOOT** |
| 16 | `item replace entity @s weapon.mainhand with minecraft:iron_pickaxe[enchantments={"minecraft:efficiency":3,"minecraft:unbreaking":2},damage=100]` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:iron_pickaxe[enchantments={"minecraft:efficiency":3,"minecraft:unbreaking":2},damage=100]` — **NEW TO ANY BOOT** |
| 17 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 18 | `item replace entity @s weapon.offhand with minecraft:shield` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:shield` — **NEW TO ANY BOOT** |
| 19 | `kill @e[tag=c1,distance=..48]` | `execute if entity @s run kill @e[tag=c1,distance=..48]` |
| 20 | `kill @e[tag=h1,distance=..48]` | `execute if entity @s run kill @e[tag=h1,distance=..48]` — **NEW TO ANY BOOT** |
| 21 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 22 | `kill @e[tag=z1,distance=..48]` | `execute if entity @s run kill @e[tag=z1,distance=..48]` — **NEW TO ANY BOOT** |
| 23 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 24 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 25 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 26 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 27 | `rotate @s -90 0` | `execute if entity @s run rotate @s -90 0` |
| 28 | `rotate @s 180 0` | `execute if entity @s run rotate @s 180 0` — **NEW TO ANY BOOT** |
| 29 | `rpg enchant active 0 0` | `rpg enchant active 0 0` (ours; from the console: never a parse error) |
| 30 | `rpg enchant candidate 0 efficiency` | `rpg enchant candidate 0 efficiency` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 31 | `rpg enchant candidate 0 fortune` | `rpg enchant candidate 0 fortune` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 32 | `rpg enchant candidate 0 silk_touch` | `rpg enchant candidate 0 silk_touch` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 33 | `rpg enchant clear` | `rpg enchant clear` (ours; from the console: never a parse error) |
| 34 | `rpg enchant deactivate 0` | `rpg enchant deactivate 0` (ours; from the console: never a parse error) |
| 35 | `rpg enchant level 0 0 1` | `rpg enchant level 0 0 1` (ours; from the console: never a parse error) |
| 36 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3` (ours; from the console: never a parse error) |
| 37 | `rpg gearscore set 100` | `rpg gearscore set 100` (ours; from the console: never a parse error) |
| 38 | `rpg gearscore set 120` | `rpg gearscore set 120` (ours; from the console: never a parse error) |
| 39 | `rpg give blaze_lantern` | `rpg give blaze_lantern` (ours; from the console: never a parse error) |
| 40 | `rpg give bone_whistle` | `rpg give bone_whistle` (ours; from the console: never a parse error) |
| 41 | `rpg give iron_pickaxe` | `rpg give iron_pickaxe` (ours; from the console: never a parse error) |
| 42 | `rpg mana refill` | `rpg mana refill` (ours; from the console: never a parse error) |
| 43 | `rpg maxsummons reset` | `rpg maxsummons reset` (ours; from the console: never a parse error) |
| 44 | `rpg stats` | `rpg stats` (ours; from the console: never a parse error) |
| 45 | `summon cow ~2 ~ ~-6 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["c1","selftest"]}` | `execute if entity @s run summon cow ~2 ~ ~-6 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["c1","selftest"]}` — **NEW TO ANY BOOT** |
| 46 | `summon marker ~ ~ ~ {NoAI:1b,Tags:["h1","selftest"]}` | `execute if entity @s run summon marker ~ ~ ~ {NoAI:1b,Tags:["h1","selftest"]}` — **NEW TO ANY BOOT** |
| 47 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 48 | `time set 18000` | `execute if entity @s run time set 18000` |
| 49 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 50 | `weather clear` | `execute if entity @s run weather clear` |
<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

The pad's preflighted box is `-2 -13 45 13` (the setup's `preflight`: the pad's whole interior). The floor is Y 200, its top
201.0 (`SelfTestPadShape.FLOOR_Y`), a BARRIER rim round it to 4 above, and nothing built above (READ, `SelfTestPadShape`).
**F** is his stand after `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`, facing east (+x).

| what | where (from F's block) | inside the box and the pad interior |
|---|---|---|
| F, every row's stand | (0, 0, 0) | yes |
| HR1's ceiling, 3 x 3 stone, saved, placed, turned back to air from h1 before the dismount | x 1 to 3, y +3 (block Y 204, underside 204.0), z -1 to 1 | yes (y is above the floor; the box is x and z) |
| HR1's marker h1, the ceiling's anchor | (0.5, 0, 0.5): F itself | yes |
| the blaze (HR1, BZ1) and the wolf (BW1), placed | (2.5, 0, 0.5): two blocks east of F | yes |
| z1, NoAI zombie (BZ1), placed at the floor's absolute height | (10.5, 0, 0.5) | yes |
| c1, NoAI cow (BZ1), placed | (2.5, 0, -5.5) | yes |
| the wolf's two ridden leaps, east | to x ≤ 2.5 + 2 x 10.714 = 23.93 (the band's top, executed) | yes |

**Reaches that ACT:** the saddle bolts and the blaze's own goal shots strike along their flights (z1 or c1 in their path);
the wolf's bite (`reach` from the wolf); none acts by radius on him. Every cleanup is by the row's own tag.

## SAFETY — PLANNED 0.000 HERE; THE BOOT'S PLANNED SUM 1.200; HR1'S FAILURE PRICE 35.000 (SWEPT), A RISK

All figures `GateThirdUpdateNumbersTest`, EXECUTED, at his maximum 350 (`GateSolarDivergenceNumbersTest.hisMax`). **One
suffocation hurt is 17.500** (vanilla's in-wall 1.0 through `RerouteDamagePrice` at 350, `suffocationHurt`).

- **THIS GATE PLANS ZERO DAMAGE TO HIM** (`GateThirdUpdateCommandTest.safety_nothingIsAimedAtHim_everyMobIsNoAi`: no
  `damage`, no `kill @s`; the only two mobs are NoAI; HR1's marker h1 is a marker, no body, summoned `NoAI:1b` for the
  lint). A saddle bolt passes through every player (READ, #581's SAFETY, `SummonBolt`); a summon's hit is never let land
  on a player (READ, #582's body: "a summon's victim, which the summon row never lets be a player").
- **THE BOOT'S PLANNED SUM (S-1 to S-3): 1.200, under 20.000.** The frozen RD1's two hits, executed by ITS OWN functions at
  the pad's worst score (100, the overworld's at every distance) and his worst Defense (0): 1.000 + 0.200; plus this
  gate's 0.000 (`safety_theBootsPlannedSum_1_200_andHr1sFailurePriceApart`). LF1's and AT1's falls are that gate's own
  SAFETY, unchanged. **RL1 is outside the sum** (its own SAFETY, under RL1).
- **HR1'S FAILURE PRICE, A RISK, NOT PLANNED (amendment 1, A1): AT MOST 2 HURTS, 35.000, OVER THE WHOLE SWEEP.** The model
  (`failedInWall`): a guard that NEVER fires; jump held, the body rising 0.110 a tick, its own box stopped by the ceiling's
  underside (204.0 less the box, 0.900); then released, the body sinking to the floor. **THE HURT RULE, READ:** javap on
  the 26.3 jar, `Entity.isInWall` tests `AABB.ofSize(getEyePosition(), width x 0.8, 1.0E-6, width x 0.8)`, so he is in
  the wall on a tick whose EYE lies in the stone cell [204, 205); `LivingEntity.baseTick` hurts an in-wall entity 1.0 on
  every such tick; SUFFOCATION is rerouted (`VanillaDamagePolicy.forCause`) and `DamageWindow.claim` passes the first hurt
  and none sooner than `WINDOW_TICKS`, 10, after it (`hurts`). **THE RANGE SWEPT, because the seat is INFERRED:** every
  seat (his feet above the body) 0.00 to 0.70 in steps of 0.01, and every sink rate in {0.114, 0.190, 0.057} (the
  inferred slowed sink, the shipped `sink`, half the slowed). **THE MAXIMUM OVER THE SWEEP, BY HOLD (the whole table,
  `hr1_theFailurePrice_sweptOverSeatAndSink_atMost2Hurts_35_0`):** 8 and 9 ticks, 1; **10 to 13, 2**; 14 to 23, 3; 24 to
  29, 4. The brief's 29-tick hold cost 4 (70.000); the amendment's 16 cost 3 (52.500). **So the hold is 13, the longest at
  2,** and it still gives three reads after the predicted engagement (+10, +11, +12). **HR1's failure price: 2 x 17.500 =
  35.000. With it: 1.200 + 35.000 = 36.200**, under his 350, NOT under 20. The guard's own engaging tick over the same
  seat sweep is the 6th to the 12th, always inside the 13-tick hold (`hr1_theEngagingTickOverTheSeatSweep_…`).
- **BEN'S OWN SHIFT DURING A HELD RISE, A STATED RISK (amendment 1, A4). THE `tell` LINE ASKING FOR HANDS OFF IS THE ONLY
  GUARD.** A shift is a dismount at the moment he presses it, to the top of the body's box (READ, below). EXECUTED
  (`a4_hisOwnShiftDuringAHeldRise`, his fall by the leap kernel's law: `y += v; v = (v − 0.08) x 0.98`):
  - **HR1, at the held body, the ceiling in place:** his feet 202.780, **his eye in the stone for 4 ticks, 1 hurt, 17.500**;
    the 1.780-block fall costs 0. At a FAILED guard's highest body (13 ticks risen): feet 203.330, 6 ticks, 1 hurt,
    17.500; the fall costs 0.
  - **A FAILED GUARD AND HIS SHIFT AT ONCE** (two failures, the guard's and his hands'), at any tick of the hold or the
    sink, over the whole sweep: **at most 3 hurts, 52.500** (`a4_aFailedGuardAndHisShift_theWorstOverTheSweep`). OPEN FOR
    THE SEAT.
  - **BZ1:** the drop from its highest body (14 ticks risen) 2.440, costs 0. **BW1:** the wolf at its leap's apex, 3.069,
    costs 0.
- **G4, HEIGHT, CORRECTED BY AMENDMENT 1 (A3). `probe_ride` IS A READING, NEVER A GUARD: it returns at once and waits for
  nothing.** Each dismount (`sneak: on`) follows a FIXED wait, with a `probe_ride` just before it
  (`GateThirdUpdateCommandTest.aProbeRidePrecedesEverySneak_andNoTeleportInASaddle`, which claims no more than that), and
  the row's prediction is that line's `on_ground=true`: if it reads otherwise, the dismount happens anyway, and the row
  says so. **No step teleports him in a saddle.** EXECUTED (`a3_eachDismountsFixedWait_againstTheSink`), each as: the
  ticks waited; the ticks the sink needs at 0.114 and at half that, 0.057, from the highest body the row can hold; the
  drop and its price if the body is still up:

  | dismount | waited | at 0.114 | at 0.057 | drop if still up | price |
  |---|---|---|---|---|---|
  | HR1, the held body (0.880 up) | 41 | 8 | 16 | 1.780 | 0.000 |
  | HR1, a failed guard's highest (1.430 up) | 41 | 13 | 26 | 2.330 | 0.000 |
  | BZ1, its highest (14 ticks risen, 1.540 up) | 139 | 14 | 28 | 2.440 | 0.000 |
  | BW1, from the last leap's press | 39 | the leap flies 14 | — | 3.069 (the wolf's apex) | 0.000 |

  Every wait exceeds the half-rate sink; every drop is under 4 blocks, so costs 0 (vanilla's `calculateFallDamage` FLOORS,
  READ, javap: `Mth.floor`; the CONTROL, 4 blocks, costs 17.500). **The wolf's 3.069 is under 4 blocks and costs 0,
  EXECUTED** (accepted by the seat in amendment 1).
- **WHAT AN END OR AN ABORT DOES (READ, `SelfTestRun.end`), AND THE GOOD NEWS (amendment 1, A5).** Every end path, the
  FINISHED one, `/rpg selftest stop`, an abort, his quit (`endAtQuit`) and a server stop (`endAtDisable`), goes through the
  one `end`: `restoreRowRules`, then **`SelfTestSnapshot.restore`, which puts the row's saved blocks back FIRST**
  (`blocks.drainNewestFirst()`, each `BlockState.update(true, false)`, inline), then his inventory, worn slots and game
  mode, then his teleport (ASYNC, except at a quit or a server stop, when it is synchronous); **and only after it
  `SummonRemovals.removeAllOf`, which EJECTS HIM in that tick and removes the body.** So on every end path HR1's ceiling is
  air again BEFORE he can be put off the blaze. An abort can still put him off a body in the air, for at most the ticks
  until the teleport lands; he then falls from the dismount point: the top of the body's box (READ, javap:
  `LivingEntity.dismountVehicle` asks `getDismountLocationForPassenger`; `Entity`'s is `(x, boundingBox.maxY, z)`; the
  blaze does not override it; the wolf's (`Animal`'s) tries floor spots beside it and falls back to the top). A teleport
  does not reset his fall distance (GATE-solar-divergence's SAFETY, READ). **Every such drop, EXECUTED
  (`g4_everyDropAnAbortCanMakeCosts0_theWolfsIsOver3AndUnder4`):** BZ1's rise at its worst 2.440; HR1's held body 1.780;
  HR1 with the guard failed 2.330; the blaze unplaced at its hover 2.400; the wolf at its apex 3.069. Each costs **0**.
- **THE HIGHEST HIS FEET EVER ARE IN THIS GATE (`g4_theHighestHisFeetAre`, EXECUTED on INFERRED seats):** **2.419 blocks**
  above the floor's top, on the wolf at its leap's apex (1.709, executed) plus his seat on it (0.81875 x 1.6 − 0.6,
  `RideWolfNumbersTest`'s figures). On the blaze: BZ1 1.840 (14 x 0.110 + 0.300), HR1 1.180; HR1 with the guard failed
  1.730. **The seat on the blaze, 0.300 = 0.9 − 0.6, is INFERRED:** the blaze's box `sized(0.6, 1.8)` x its scale (0.5,
  READ from the shipped `blaze_lantern_blaze.yml` by the test, amendment 1, A11) and its passenger point at the box's
  top, less the player's vehicle attachment 0.6 (READ, javap; composed, not executed in game). `RIDEPROBE`'s `him=` y
  reads it at the boot.

## PART B — THE ROWS OF `third-update`. BEN ONLINE, SURVIVAL, AUTO

Each row opens `return`, `clear_inventory`, `clear_state` (every cooldown cleared: each row that presses starts from a
cleared cooldown), `accessory clear` (`everyRowStagesItself_fromAClearedCooldown`). **A ROW BINDS ITS NAMED LINES and named
absences of a stated kind, between its `SELFTEST third-update <row> START` and `DONE`; never "nothing else".** Lines are
read by NAMED FIELDS. **The setup:** the pad, the preflight, difficulty normal, the trace ON (`DRIVE trace on=true`), time
18000 (night: no NoAI zombie burns), clear, no natural spawns, the five worn slots emptied, a `SELF` line.

### AR1 — A VANILLA PIECE PUT ON HIS LEGS CONVERTS WHERE IT IS WORN (#571). AUTO, SURVIVAL

Carried: legs empty (the setup), no accessories. Steps: `rpg stats`; `item replace entity @s armor.legs with
minecraft:golden_leggings`; 2 ticks; `probe_armor`; `probe_enchants "37"`; 10 ticks; `rpg stats`; legs emptied.
- **AR1a:** exactly ONE `ARRIVAL minted player=<him> slot=37 material=golden_leggings weapon=golden_leggings wear=0
  vanilla_enchants=0 score=<s> via=slot-change` (READ, `RpgListeners.convertArrival`; slot 37 is the legs, READ in #571).
  `score=` REPORTED.
- **AR1b:** `ENCHANTS slot=37 item=golden_leggings material=GOLDEN_LEGGINGS gear=armor:golden_leggings vanilla=none damage=0
  hide_enchants=false`: the worn piece is ours and still worn. (`item=` is our id where tagged, READ.)
- **AR1c:** the second `rpg stats` reply's `Defense` exceeds the first's by `GearScore.scaledDefense(7, s)`, s the AR1a
  line's `score=` (7 is Ben's figure, `ar_theFourMaterialsAreClaimed_…`; at 100 it is 7.000, `ar1_…`), within the
  reply's printed rounding. The read is 10 ticks after the arrival, two of `PlayerHealthSystem`'s 5-tick passes.
- **Deleted-rule check:** without the conversion, AR1a has no line and AR1b reads `gear=none`.

### AR2 — AN ENCHANTED, WORN VANILLA PICKAXE CONVERTS IN HIS HAND (#572). AUTO, SURVIVAL

Carried: empty hand (`hold: empty`). Steps: `item replace entity @s weapon.mainhand with
minecraft:iron_pickaxe[enchantments={"minecraft:efficiency":3,"minecraft:unbreaking":2},damage=100]`; 2 ticks; `probe_held`;
`probe_enchants "held"`.
- **AR2a:** ONE `ARRIVAL minted … slot=<his selected slot> material=iron_pickaxe weapon=iron_pickaxe wear=100
  vanilla_enchants=2 score=<s> via=slot-change`.
- **AR2b:** `ENCHANTS slot=held:<n> item=iron_pickaxe material=IRON_PICKAXE gear=tool:iron_pickaxe vanilla=none damage=100
  hide_enchants=false`: the vanilla enchantments are gone (`rollOnAcquire` rolls our candidates LOCKED, none active, so
  none is carried, READ) and the wear kept (`GearItems.carryWear`, clamped to our maximum, which 100 is under).
- `probe_held`'s line REPORTED.

### AR3 — A VANILLA SHIELD PUT IN THE OFF HAND CONVERTS THERE (#572). AUTO, SURVIVAL

Steps: `item replace entity @s weapon.offhand with minecraft:shield`; 2 ticks; `probe_held`; `probe_enchants "40"`; off hand
emptied.
- **AR3a:** ONE `ARRIVAL minted … slot=40 material=shield weapon=shield wear=0 vanilla_enchants=0 …`.
- **AR3b:** `ENCHANTS slot=40 item=shield material=SHIELD gear=shield:shield vanilla=none damage=0 hide_enchants=false`.

### AR4 — VANILLA SHEARS GIVEN TO HIM CONVERT (#572). AUTO, SURVIVAL

Steps: `give @s minecraft:shears`; 2 ticks; `hold: shears`; 1 tick; `probe_enchants "held"`.
- **AR4a:** ONE `ARRIVAL minted … material=shears weapon=shears …` (`slot=` REPORTED: where `give` put them).
- **AR4b:** `ENCHANTS slot=held:<n> item=shears material=SHEARS gear=tool:shears vanilla=none …`.

### TE1 — OUR SILK TOUCH PUTS VANILLA'S ON THE ITEM, AND TAKES IT OFF (#573). AUTO, SURVIVAL

Steps: `rpg give iron_pickaxe`; hold it; `rpg enchant clear`; `rpg enchant candidate 0 silk_touch`; `rpg enchant level 0 0
1`; `probe_enchants held` (i); `rpg enchant active 0 0`; `probe_enchants held` (ii); `rpg enchant deactivate 0`;
`probe_enchants held` (iii). Each `rpg enchant` re-mints through `ToolItems.applyLore`, which calls
`VanillaToolEnchantItems.sync` (READ). The dev command checks no column (READ, `RpgCommand`'s enchant, CANDIDATE).
- **TE1-i (CONTROL, unlocked, not active):** `ENCHANTS … gear=tool:iron_pickaxe vanilla=none … hide_enchants=false`.
- **TE1-ii:** `vanilla=silk_touch:1 … hide_enchants=true`.
- **TE1-iii (the dev route removes ours, the vanilla one leaves with it):** `vanilla=none … hide_enchants=false` (READ,
  `sync`: `removeEnchant` and `removeItemFlags` when nothing is carried).
- The three replies of ours REPORTED. Mapped level `te_theMappedLevels`: silk_touch 1.

### TE2 — OUR FORTUNE AT ITS TOP LEVEL, III, CARRIES VANILLA FORTUNE III (#573). AUTO, SURVIVAL

As TE1 with `fortune` at level 3. **TE2-i** `vanilla=none`; **TE2-ii** `vanilla=fortune:3 … hide_enchants=true`; **TE2-iii**
`vanilla=none … hide_enchants=false`.

### TE3 — OUR EFFICIENCY III CARRIES VANILLA EFFICIENCY V (#573). AUTO, SURVIVAL

As TE1 with `efficiency` at level 3. **TE3-i** `vanilla=none`; **TE3-ii** `vanilla=efficiency:5 … hide_enchants=true`;
**TE3-iii** `vanilla=none … hide_enchants=false`. (`value_by_level` 1, 3, 5, executed from the shipped file.)

### HR1 — THE HEADROOM GUARD UNDER A STONE CEILING (#583). AUTO (DRIVEN, IN THE SADDLE), SURVIVAL

**THIS ROW SETTLES WHAT NO UNIT TEST CAN: that `CraftVoxelShape.overlaps` takes the block's own frame** (the wiring test's
fake assumes it). Carried: mage class, a fresh Blaze Lantern at score 120, mana full, the trace ON (the setup: the ride's
headroom line is written only while `ctx.mobTrace()` is on, READ, `SummonRides`; that is the switch `trace: on` sets and
the snapshot restores). Steps: at F, the marker h1 summoned (the ceiling's anchor, amendment 1, A2); the ceiling saved,
filled and read (`BLOCKS STONE …`); the cast (`use`); the blaze placed on the floor at (2.5, 0, 0.5); `mount`;
`probe_ride`; `ride_input "0 0 0 0 1"` held **13 ticks** (amendment 1, A1: the longest hold whose failure price, swept, is
2 hurts; SAFETY), read at **+4, +10, +11, +12**; released at +13; **40 ticks**; `probe_ride`; the nine blocks turned back
to air by `execute at @e[type=minecraft:marker,tag=h1,…] run fill … minecraft:air` (its target depends on the marker,
never on his height or his place in the saddle); 1 tick; `probe_blocks "AIR -1 2 -1 1 4 1"`; `probe_ride`; dismount;
`probe_ride`; `probe_self`; the marker killed.
- **HR1a:** `RIDE mount … summon=blaze_lantern_blaze result=mounted`; the first `RIDEPROBE … on_ground=true`.
- **HR1b:** exactly ONE `RIDE headroom start … took=no-rise eye=<x>,<y>,<z>` while jump is held, with **y inside (203.790,
  203.900]** (free at the move that ends at 204.0 − 0.1 margin; the window is the ceiling's underside less one tick's rise
  and the margin, so it does not depend on the inferred seat). Predicted 203.800, on the hold's 9th tick (INFERRED seat);
  over the swept seats 0.00 to 0.70 the 6th to the 12th, always inside the hold.
- **HR1c:** the `RIDEPROBE` lines at +10, +11 and +12 (after the 9th tick) all read the SAME `body_at` y, below 203.1
  (predicted 201.880, INFERRED seat); the +4 read is below them. **At a seat under the inferred 0.300 the guard engages
  later (as late as the 12th tick), and the +10 and +11 reads (at the lowest seats the +12 too: the read's phase against
  the move is not read) may then still be rising: reported, not a failure, when HR1b's eye is inside its window.** The
  seat is read at the boot by `RIDEPROBE`'s `him=` y less its `body_at` y.
- **HR1d, NAMED ABSENCE:** **0 `HURT` lines** in the row. (A suffocation hurt reads `dealer=none dealerType=none` with no
  `cause=`, READ, `SelfTestBlast.hurtLine`; so the absence of every HURT line is the reading.)
- **HR1e:** after the release, exactly ONE `RIDE headroom stop … took=given`.
- **HR1f:** the `RIDEPROBE` 40 ticks after the release reads `on_ground=true` (the wait against the sink is SAFETY's table:
  41 ticks to the dismount, against 16 for the held body at half the slowed sink).
- **HR1g, THE CEILING IS AIR BEFORE THE DISMOUNT (amendment 1, A2):** after HR1f, `BLOCKS AIR count=27 box=-1 2 -1 1 4 1`
  (three rows of nine around the ceiling's row, so a one-block error in his feet's height still covers Y 204; READ,
  `SelfTestDrivers`' `BLOCKS` writer). **VOID if it is not 27:** the dismount follows anyway (the probe guards nothing),
  and the ceiling is then put back to air by the restore before any eject (SAFETY, A5). The read is relative to HIS block
  (`probe_blocks`), so it reads the ceiling's cells only while he sits on the blaze at (2.5, 0, 0.5): the `RIDEPROBE`'s
  `him=` beside it says where he was. **Then `RIDE dismount … reason=sneak`, then `RIDEPROBE none …`.** The saved-blocks
  restore at the next row's start then puts air back over air: it has nothing to do.
- **Deleted-rule check:** without the guard, no headroom line, the body rises 13 ticks (to 202.430, his eye into the
  stone at the inferred seat), and HURT lines appear.
- **VOID** if HR1a's first `RIDEPROBE` is not on the ground, or the line before the cast is not `BLOCKS STONE count=9
  box=1 3 -1 3 3 1`, or HR1g is not 27.

### BZ1 — THE BLAZE RIDDEN (#579, #581). AUTO (DRIVEN, IN THE SADDLE), SURVIVAL

One summon and one mount serve every clause. Carried: mage class, a fresh Blaze Lantern at score 120, mana full, night, the
cow c1 placed and read (`AT tag=c1`) before the cast, the zombie z1 summoned in the mount's own pass and placed at the
floor's absolute height (`execute positioned ~ 201 ~ …`), read by `probe_at` and `probe`.
- **BZ1a, MOUNT:** `RIDE mount … summon=blaze_lantern_blaze result=mounted`; `RIDEPROBE … on_ground=true`.
- **BZ1b, THE RISE:** jump held; two `RIDEPROBE` lines 10 ticks apart (`bz1_theRise_…`): **`body_at` y of the second less
  the first = 1.100 ± 0.010**. The tolerance's basis: two reads each printed to 3 decimals carry 0.001 of rounding; ±0.010
  holds that with margin. **The band EXCLUDES:** no rise (0.000), the sink's rate risen (1.900), the slowed sink (1.140),
  the rise with vanilla's gravity left in (0.300), one tick more or fewer (1.210, 0.990), all executed. **NOT EXCLUDED,
  UNREAD (amendment 1, A11): vanilla's own blaze drift** (`Blaze.aiStep`'s vertical terms while it is ridden), which no
  test models; a reading off the band by such a term is a finding, not a pass.
- **BZ1c, THE SINK, RECORDED, NOT BOUND:** released, the six reads 4 apart: `body_at` y falls at every read until a read
  shows `on_ground=true`, and then holds. **The rate is reported, not bound:** the 0.114 a tick (0.6 x 0.19) is #579's
  INFERRED read of `Blaze.aiStep`, not re-read here.
- **BZ1d, THE GOAL SILENT WHILE RIDDEN:** from the mount to the first click, **83 ticks** (`bz1_theGoalSilentWindow_…`) with
  z1 inside its range (8 blocks; range 24): **0 `SUMMON shot` lines** in that span. **ITS CONTROL, BESIDE THE 83
  (amendment 1, A9; READ):** an UNRIDDEN blaze shoots a hostile that appears in range within about **2 ticks**. The goal
  runs every other server tick (`SummonSentryGoal`'s javadoc, READ there, not re-read in the jar); `SummonSentry.choose`
  has no acquire delay (a fresh eligible target in range and sight is `ACQUIRED` on the first goal tick that sees it);
  `SummonSentry.burst` fires shot 1 on that same goal tick when `now − lastStart ≥ burst_every_ticks` (50), and a body
  that never burst reads `NEVER` (`SummonStore.lastBurst`), as this fresh blaze does. **83 is about 40 times that.** z1
  is summoned in the mount's own tick, so the goal never sees it unridden before the mount. BZ1j stays the in-row proof
  that the goal can still shoot.
- **BZ1e, ONE CLICK, THE BURST:** `reload` (the driven left click with the lantern in hand): **three `SUMMON saddle-shot`
  lines, `n=1/3`, `2/3`, `3/3`, their `tick=` 0, 4 and 8 apart, one `burst=` value** (`bz1_theBurst_0_4_8_…`). **Each
  bolt strikes z1:** `SUMMON hit … victim=<z1> authored=30.000 score=120 sent=36.000 crit=none class=0 level=0
  element=fire`. **THE SUM, EVERY TERM:** sent = 30 (authored) x 120/100 (the staged score) = 36.000; enchant multiplier
  1.0 (a fresh lantern's rolls are locked, none active); class bonus 0 and level 0 (the summon hit carries neither, its
  line's own `class=0 level=0`); charge and crit 1.0 (`crit=none`). **z1's health:** the two `PROBE tag=z1` reads before the
  click (after the mount, and 40 ticks later) **EQUAL** (the control: night, NoAI); the read after the burst **lower**.
- **BZ1f, A SECOND CLICK 11 TICKS LATER:** ONE `SUMMON burst-refused … remaining=39` (50 − 11, through the store's clock,
  `bz1_theSecondClick_remaining39`) and **0 `saddle-shot` lines** after it before the cow click.
- **BZ1g, NO ORDER STORED:** every `SUMMONPROBE` after a SADDLE click (after BZ1f's, and after BZ1h's) reads
  **`directed=none`** (READ: `SummonService.direct` returns before its ray when `rides.bite` or `rides.burst` takes the
  click, so `store().direct` is never reached from the saddle). Its control is BZ1k.
- **BZ1h, A CLICK AT THE NoAI COW** (turned to yaw 180, 52 ticks after the first click, the clock clear,
  `bz1_theCowClick…`): one `SUMMON bolt-spared … victim=<c1> reason=passive` **for each bolt that strikes it, predicted
  THREE** (READ, `SummonBolt.fly`: the line is written per strike; THREE accepted by the seat in amendment 1); **0 `SUMMON
  hit … victim=<c1>`**; c1's two `PROBE` reads, before and after, **EQUAL** (a cow is seeded, READ,
  `MobNameplateManager.seed`).
- **BZ1i, THE DISMOUNT ON THE GROUND:** `RIDEPROBE … on_ground=true`, then `RIDE dismount … reason=sneak`, then
  `RIDEPROBE none`.
- **BZ1j, THE GOAL RESUMES:** in the 100 ticks after the dismount, a `SUMMON shot … n=1/3` whose `tick=` is **at or after
  the cow click's `burst=` + 50**.
- **BZ1k, BZ1g'S CONTROL (amendment 1, A8), AFTER BZ1j'S WINDOW SO IT DOES NOT DISTURB IT:** dismounted, facing z1 (yaw
  −90), the lantern in hand, ONE driven click (`reload`), and one tick later `SUMMONPROBE … directed=<z1>`: the order the
  saddle never stores, stored by the same click off the saddle (READ: unridden, `SummonService.direct` ray-traces 32
  blocks, skipping his own blaze by `CombatSides.refused`, and on `CastResult.Success` calls `store().direct`; the
  precedent is `GATE-blaze-lantern.md` BL6, which read `directed=<b6f>` after a driven `reload`). 3 ticks, no new step.
  **If it reads `directed=none`, BZ1g is VOID** (its instrument never showed an order), not passed.

### BW1 — THE BONE WHISTLE'S RIDDEN JUMP (#577). AUTO (DRIVEN, IN THE SADDLE), SURVIVAL

Carried: a fresh Bone Whistle at score 100, the wolf placed at (2.5, 0, 0.5), mounted, facing east. Presses of jump (each
a one-tick `ride_input`) at 0, +5 and +27 (`bw1_theClock_…`).
- **BW1a:** at 0, `SUMMON leap … ridden=true … travel=10.000 ticks=14 speed=0.7143` (`bw1_theLeap_…`).
- **BW1b:** at +5 (inside the 14-tick flight), `SUMMON leap-refused … reason=flying`.
- **BW1c:** the first leap's `SUMMON leap-end … travelled=<d> reason=landed`, **d inside [9.286, 10.714]**; then a
  `RIDEPROBE … on_ground=true` before the third press.
- **BW1d:** at +27 (landed, and inside the wolf's own 60), a second `SUMMON leap … ridden=true … travel=10.000 ticks=14
  speed=0.7143`, and **0 `leap-refused … reason=cooldown`** lines in the row (READ, `SummonRides.jump`: a saddle press is
  never refused on the clock, W1).
- **BW1e:** its `leap-end … reason=landed`, travelled inside [9.286, 10.714].
- **BW1f:** the bite (`reload`): one `SUMMON bite … ridden=true …` (`hits=` REPORTED: nothing stands in its reach; its
  sound plays with 0 hits, READ, `SummonBites`); then `RIDEPROBE … on_ground=true`, `RIDE dismount … reason=sneak`,
  `RIDEPROBE none`.

### ASK1 — THE ONE ASK, BEN'S OWN EARS, LAST

*"Did you hear a growl when the wolf jumped, and a different, snapping sound when it bit? Answer: yes, or no."* The jump's
sound is `entity.wolf.growl` (`bone_whistle_leap.yml`, Ben's); the bite's `entity.evoker_fangs.attack`
(`bone_whistle_bite.yml`, a SEAT PLACEHOLDER of 2026-12-17, open for Ben). No server line can show a sound.

## RL1 — A RELOG KEEPS HIS COOLDOWNS (#569). REAL HANDS (the seat's per-gate exception), SURVIVAL, LAST

**Why his hands:** a selftest cannot disconnect its own player. **It certifies a RELOG only:** a server restart still clears
cooldowns (the known limit) and gets no row. **Before it, C13 (the booter turns the trace on).** He is where the second
run's restore left him (his own ground). The booter tells him the steps, which he follows:

**RL1'S SAFETY (amendment 1, A7). RL1 IS ORDINARY PLAY, OUTSIDE THE PLANNED SUM:** on his own ground, at the world's own
time, with natural spawns back on (each run's restore puts the spawn rules and the time back), and nothing staged.
**NEITHER ABILITY CAN HURT, IGNITE, PUSH OR SLOW ITS CASTER (READ):**
- **`smolder`** (`content/abilities/smolder.yml`): four pulses 30 ticks apart, each `on_hit` one `damage` of 160 fire
  within 12 blocks. The pulses resolve in `CastExecutor.ringPass`, which skips the caster by id (`c.id().equals(caster.id())
  … continue`), and only bodies `MobHostility.harms` admits. **To a mob near him:** 160 fire per pulse, and the fire
  element's scorch through the hit (its description: "scorches").
- **`solar_grenade`** (`solar_grenade.yml`): a thrown projectile; on its hit 8 fire, a visual, a `burst` (radius 4: 6
  fire and `rooted` for 60 ticks) and an `area` (radius 4, 100 ticks, 2 fire every 20). The projectile's ray ignores the
  caster (`ProjectileFlight`, `world.castRay(…, caster.id(), …)`, `LiveTargets.except`); the burst and the area resolve in
  `EffectApplier.applyToEach`, which skips the caster by id. **To a mob near the landing:** 8, then 6 and rooted (it
  cannot move for 3 seconds), then 2 a second for 5 seconds.
- **HOW HE HOLDS A STONE (READ):** the run's restore puts back his inventory and his held slot as they were at the run's
  start (`SelfTestSnapshot`, `getContents` then `setContents`, `setHeldItemSlot`). His join converges the stone when it is
  switched on (`RpgListeners.convergeStone`); his profile reads `"stoneEnabled": true` and stores no stone slot, so it is
  `LockedSlots.DEFAULT_STONE_SLOT`, 7 (**his eighth hotbar key**; the star is in the ninth, `nexusSlot` 8). He joined for
  this boot, so it is there. **No command hands a stone** (READ: `RpgCommand` has none); if it is missing, the relog of
  step 5 to 7 converges it, and step 2 is then done after step 7.

1. Type `/rpg mana refill`.
2. Press **8** to hold the Ability Stone (your eighth hotbar slot). **Do not left-click** (left is Ember Step, a dash).
3. Press **Q** once (Smolder, your ultimate). It casts.
4. Right-click once, toward open ground (Solar Grenade). It casts.
5. Disconnect from the server.
6. Wait about 20 seconds.
7. Join again.
8. Type `/rpg mana refill`.
9. Press **8** to hold the stone. Press **Q** once. It should say it is still cooling down.
10. Right-click once toward open ground. It should cast.
11. Tell the booter you are done.

**THE PROOF, FROM THE SERVER (READ which lines exist):**
- **RL1a:** step 3 writes `COOLDOWN start player=<him> key=<smolder's> … ticks=<T> kind=… tick=<T0>`, and step 4 one for
  Solar Grenade (`ticks=` its cooldown, 200 before any reduction). Written only while the trace is on (C13).
- **RL1b:** his `left the game` line, then his `joined the game` line; **0 exception or stack trace** in the log between
  step 3's line and his rejoin.
- **RL1c, THE ULTIMATE REFUSED:** step 9 writes **NO second `COOLDOWN start` for smolder**, and writes `HUD hold-end
  player=<him> reason=stone_cooldown start=<the press's tick> until=…` (READ: a refused stone press goes to his action bar
  only, `StoneNotice.onCooldown`, whose hold's end is logged while the trace is on). **THE REMAINING TIME IS NOT PRINTED by
  any server line:** it is DERIVED, `T0 + T − start`, which is `T` less the ticks elapsed (≈ his 20 seconds away plus the
  steps). The derived figure is arithmetic on the press's tick, not an independent reading; **the reading is the refusal
  itself and the absent second `COOLDOWN start`.** What he sees on the action bar is his, not the server's.
- **RL1d, THE SHORT ONE CASTS:** step 10 writes a second `COOLDOWN start` for Solar Grenade (its 10 seconds ran out while
  he was away).
- **Deleted-rule check:** without #569, his quit clears his cooldowns, and step 9 writes a `COOLDOWN start` for smolder.
- C13's closing toggle: the trace back OFF, its reply read.

## SEAT PLACEHOLDERS AND CC'S CALLS

- **SEAT PLACEHOLDERS read here, none set here:** the bite's `entity.evoker_fangs.attack` (2026-12-17); the headroom margin
  0.1 (#583); the saddle-bolt rules (K6, 2026-12-17). No number a player sees is added by this branch.
- **CC'S CALLS (not made by the brief):** one probe serves AR and TE; the bodies placed while he rides are placed at the
  floor's absolute height; HR1's dismount is on the ground with its ceiling already air (amendment 1, A2); RL1 runs on his own ground after the runs
  with Smolder and Solar Grenade, his cell's defaults; RL1's remaining time is derived, not printed; AR1's Defense is read
  10 ticks after the arrival. **Amendment 1's calls:** the hold 13 (A1's rule chose it; the reads +4, +10, +11, +12); the
  sink wait 40 (it covers a failed guard's body at half the slowed sink, 26); the air read three rows tall, count 27; the
  marker anchor (summoned `NoAI:1b` for the lint `MOB_ACT_UNSTAGED`, which flags any summon without it); BZ1k's place
  after BZ1j's last read; the combined A1-and-A4 sweep (3 hurts, 52.500), which no ruling asked for.

## THE BOOT'S READINGS

*(Empty until the boot.)*

**Booted 2026-12-18 on `e5835afe` (tree `b57156a4`), by the seat's BOOT APPROVAL of 2026-12-18 (`docs/seat/STATE.md`
section 9, on `docs/seat-handoff`, #564) and Ben's own words, typed in the lead session: "Ready to test update 3" (after
his earlier "not ready yet."). Booted and read by the lead session, the seat. The line above, "(Empty until the boot.)",
and the status line at the top are kept as they were written: nothing above this note was edited.**

**STATUS, APPENDED 2026-12-18: RUN. Both commands ran whole (5 rows, then 11), then RL1 by his hands. Every bound clause
read SAME but ONE: BZ1e's tick gaps (read 0, 3, 7 on the DRIVEN click; predicted 0, 4, 8), RULED A WRONG PREDICTION and
closed by the dated note under BZ1 below. No row VOID, no row dropped, no `ABORTED` line. Both asks answered "yes".
Damage to him inside the rows: the frozen RD1's two hits, 0.909 and 0.182 (planned sum 1.200 before defence).**

### THE CHECKLIST (C1 TO C14)

- **C1:** the approval above; Ben's "Ready to test update 3".
- **C2:** `git ls-remote --heads origin` (34 heads) at 16:27:28 and again just before the boot command (16:34:31): all 24
  heads the approval names EQUAL, `gate/third-update` `e5835afeee9bdd706b727912a3cd1114e2e19ab1`. CI `SUCCESS` on both
  runs of each of the 23 PR heads (`gh pr view`), and `success` on master `17153337`. `git status --porcelain` printed
  nothing; `git rev-parse HEAD` the wire's (a detached checkout of `origin/gate/third-update`).
- **C3:** `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still
  flagged; the sweep is not blind`; `swept 2776 files … 67 LF, 2709 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is
  mixed.`
- **C4:** `java.exe` 0; `tail` 0. Control: `tasklist` printed 264 `.exe` lines.
- **C5, the baseline:** `run/logs/latest.log` copied, **168294 bytes both, 1220 lines, `[05:26:19] … [Rpg] Build:
  719349ed`, as GATE-solar-divergence's C5 predicted.** `WARN]|Refusing|Skipping|SEVERE`: 0. Control: `INFO]` 1217.
- **C6:** backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-18-pre-third-update` (absent before): `world` 196
  files / 196 copied (207452800 bytes both); `Rpg` 321 / 321 (1309196 bytes both). His profile: 402 bytes, **SHA-256
  `b48f5027ab737de1144f3411efc95f2032e115884fe5d1839c624284d11fc9f0` as predicted**, `lifetimeXp` 712585,
  `lastSeenEpochMillis` 1797503473912, `archetypeId` mage, `elementId` fire, the 16 keys C14 lists. His builds file: 775
  bytes, **SHA-256 `ece78d65ec2486cb78307b519524c80bb94c588a5f330c442928e0a245d7658b` as predicted**, its melee/fire
  `ultimate` `ultimate_placeholder_melee`.
- **C7, before** (the scratch perl NBT dump on the backup's copies; the log stayed 168294 bytes): `level.dat`
  `difficulty = "normal"`, `hardcore = 0b`, `locked = 0b`; overworld `total_ticks = 25000L`; `raining = 0b`,
  `thundering = 0b`, `clear_weather_time = 47490`. **The fall-damage rule, by GATE-solar-divergence's C7 instrument on the
  backup's `game_rules.dat` (809 bytes): `fall_damage=1`, control `keep_inventory=0`, as predicted.** (Also read:
  `spawn_mobs=0`, `spawn_phantoms=1`.)
- **C8, reported:** `run/plugins/Rpg/config.yml` line 12 `  dev-pack-on-join: true` under `mining:` (line 11);
  `run/rpgfight` absent.
- **C9:** "BOOTING NOW" was a message that ended a turn with no boot command in it, with "Ben: do NOT log in until I tell
  you R0 passed." The boot command went out in the next turn, started by a 40-second timer and by no word of Ben's.
- **C10:** `tail -n +1 -f <feed> | ./scripts/dev-server.sh --refresh-content`. **Start mark (the feed file) 16:34:36.233;
  deployed jar (`run/plugins/rpg-0.1.0-SNAPSHOT.jar`, listed by `ls`) 16:36:27.819, NEWER than the mark; `latest.log`'s
  first line `[16:36:28]`, after the jar.** `Done (6.579s)!` at 16:36:34 in that log.
- **C11:** PART A read with 0 players online (the last R0 read at 16:36:53, the log then holding 0 `joined the game`
  lines). **"R0 PASSED" sent in its own message at about 16:37:05** (a watcher started in that turn printed 16:37:05
  with 0 joined lines). **His first `joined the game`: 16:45:03**, after it.
- **C12:** he typed `/rpg selftest solar-divergence` (`SELFTEST RUN START solar-divergence rows=5 selftest=e5835afe`,
  16:45:09; `RUN FINISHED` 16:47:49), then **played by his own hand for six minutes** (`/give` steak, dye, amethyst, gold
  nuggets; `/rpg give slingshot`; `/rpg spawn sheep`; `/rpg spawn knell`, killed; `/gamemode creative` then `survival`;
  **his class changed to Melee and his melee/fire Q picked, Solar Divergence**), then `/rpg selftest third-update` (`RUN
  START third-update rows=11`, 16:54:09; `RUN FINISHED` 16:54:55). **GATE-solar-divergence's C13, ticked from the run:**
  LF1's `CMD /gamerule fall_damage true` (reply "already set to true"), AT1's `false` ("is now set to false", 16:46:24)
  and `true` ("is now set to true", 16:47:36), ASK1's `true` ("already set to true"). No `ABORTED` line.
- **C13:** `rpg mobtrace` appended to the feed at 16:55:12, reply `Mob trace ON (…)`; after RL1, once more at 16:59:35,
  reply `Mob trace OFF (…)`.
- **C14:** clean stop on his `/stop` (17:00:48): `Stopping server`, `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`, `Saving
  players`, `Saving worlds`, the Moonrise pools' termination lines; `java.exe` 0. The booter ran no `tail` of its own, so
  the count read **1**, the feeder (pid 181, started 16:34:36); killed; **`tail` 0**. Whole log: 407827 bytes, 2576
  lines, **0** `WARN]|Refusing|Skipping|SEVERE`, **0** exceptions, **0** stack traces naming our package, 2 `joined the
  game` (the boot's and RL1's), 2 `HURT` (RD1's).
  **After, against the backup. His profile:** 389 bytes, SHA-256
  `fd5f1103ba76fe991cc53c9726ea498f79076d2f4469b0eda443be122a2eed0e`; the same 16 keys; **NO cooldown key and 0
  matches of `cooldown` in the file, AS PREDICTED (amendment 1, A6).** Three fields moved, all on the EXPECTED list:
  `lastSeenEpochMillis` 1797503473912 to 1797631248233, `lifetimeXp` 712585 to 712607 (his own Knells, after the runs),
  `mana` 82.80000000000001 to 94.5. `archetypeId` is `mage` again (he changed back for RL1, as asked).
  **His builds file MOVED, by his own hand, not the run's:** 765 bytes, SHA-256
  `094567d636065941b7d09fe57e72110d288b8f96736421727447a7f52b60462c`; its melee/fire `ultimate` reads `solar_divergence`.
  The first run put the builds back as it found them (`SELFTEST RUN RESTORED … melee/fire:Q=ultimate_placeholder_melee`
  and `BUILDS restore write settled ok=true`, 16:47:49); the second run's `CAPTURED` line (16:54:09) already reads
  `melee/fire:Q=solar_divergence`, so the pick was his, between the runs. **A later gate's predicted builds SHA-256
  starts from this one.**
  **`Rpg`:** 321 to 325 files: 4 new (`content/abilities/solar_divergence.yml`, `content/enchants/efficiency.yml`,
  `fortune.yml`, `silk_touch.yml`), 0 removed, 25 changed (22 content files, the stack's `--refresh-content`; his builds,
  discoveries and profile). `world` 196 files.
  **The world after** (the same dump, on the live files, the server down): `difficulty = "normal"`; overworld
  `total_ticks = 25000L`, unchanged; `raining = 0b`, `thundering = 0b`, `clear_weather_time` 47490 to 22564.
  **The fall-damage rule AFTER: `fall_damage=1`, control `keep_inventory=0`, AS PREDICTED**; `spawn_mobs=0` and
  `spawn_phantoms=1`, as before. `git status --porcelain` after: nothing.
  **A NOTE ON RL1'S SAFETY TEXT:** it says natural spawns are back on after the runs. They were OFF before the boot
  (`spawn_mobs=0` in the backup; the first run's reply, "Game rule spawn_mobs is already set to false"), and each restore
  put back what it found (`spawn_mobs=false`). Nothing bound rests on it.

### PART A — R0, NOBODY ONLINE

- **R0a: SAME.** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API
  version 26.3.build.273-stable)`. **R0b: SAME.** `[packetevents] Loading server plugin packetevents v2.14.0`.
- **R0c: SAME.** `[16:36:33] … [Rpg] Build: e5835afe`, once; tree `b57156a4cd872299ef96461b206a127e11ae7ad3`; not
  `-dirty`.
- **R0d: SAME, all three pairs EQUAL.** `selftest/GATE-third-update.yml` (14855 bytes)
  `4fedd9c700f24531fd146f539d29f5fbbfb13df4dea02e12d3f9202eb5307f29`; `SelfTestEnchantProbe.class` (3727 bytes)
  `21cfa0c7d3661354cf971aec4ddfddae1adc0e1f0306e4566f0695612b1b74b9`; `RideHeadroom.class` (4484 bytes)
  `b8e10cee24fedd0e2211af993d4d709cf9b2c67a50ef6201a75338b26ac4aafb`. **Also read:** `selftest/GATE-solar-divergence.yml`
  (11082 bytes) `3831a1f0558ced1be48fe56b45fd2739e028ec78a0ca8b991c9bcb9a9c87696c`, jar EQUAL to the checked-out file.
- **R0e: SAME.** The main line whole: `Loaded 35 abilities, 67 visuals, 5 statuses, 7 elements, 49 enchants, 28 pools, 8
  fragments, 7 aspects, 42 weapons, 1 shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1
  ores, 4 vein sizes`. The other nine lines of `LiveLoadedLinesTest.LIVE_LINES` each exactly once, whole (the summons,
  the ammo, the enchant candidates, the fight, the world damage, the punch, the spear charge, the smithing; the loot line
  with its dev tail `; 1 sources [dev_example_not_a_drop]`). `Loaded 3 summon(s)`; **0** `Skipping malformed`, **0**
  `Skipping summon`. **A3's world-drops line** once, whole, equal to the baseline boot's own. **0** `Refusing ability`.
- **R0e2: SAME.** The `Convert-on-arrival: 74 materials {…}` line once, compared whole with this document's own (2153
  characters); **0** `Refusing arrival claim`. **R0e3: SAME.** **0** lines naming either sound.
- **R0f: SAME.** Exactly one `[Rpg] Selftest: dev server, 860 scenarios across 99 gates [melee-cell, level, …,
  first-update, second-update, solar-divergence, third-update]`.
- **R0g: SAME.** `PACK file=pack/rpg-pack.zip sha1=382ea14fc7708d369098c1f8b902b1c74f0febef bytes=31826`; `PACK
  server=none required=false hash=absent`; **0** PACK warnings. **R0h: SAME.** **0** `CONTENT ` lines; no `.shipped`.
- **R0i: SAME.** Before his join: **0** `WARN]|Refusing|Skipping|SEVERE`, **0** exceptions, **0** stack traces, **0**
  `ARRIVAL`, `ENCHANTS`, `RIDE`, `SUMMON`, `EXEMPT`, `PLAYERHIT`, `WINDOW`, `REDUCTION`, `HURT` lines. Control: `INFO]` 108.
- **R0j: SAME.** `FIGHTWORLD sweep path=C:\Users\Neb91\IdeaProjects\minecraft-rpg-scaffold\run\world\dimensions\rpgfight
  folders=0`; no `deleting`, no `orphan`.
- **R0k: SAME, by count.** 53 lines fed at 16:36:43, built from this document's table: the two `say` brackets, the
  control, and 50 commands (34 under the guard, 16 `rpg`), the same 50 strings as the scenario's distinct `cmd:` lines
  (`comm` both ways 0).
  Read at 16:36:47: **2** `[Server]` lines (`PARSECHECK BEGIN`, `PARSECHECK END`, both `[16:36:44]`); **exactly 1** parse
  reply, `Expected double` / `...ft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]<--[HERE]`, the control's; **16** replies of
  ours (14 `Players only.`, 2 `Run this as a player.`), none a parse error.
- **AN ADDITION BY THE SEAT, AND THE SEAT'S OMISSION IT REPAIRS (2026-12-18).** This gate's table holds the 50 commands of
  its own scenario. The FROZEN scenario's 36 were to be parsed under GATE-solar-divergence's R0k, which this gate's PART A
  supersedes: **21 of them are in neither bracket** (both `gamerule fall_damage` forms and RD1's `damage @s …` among
  them), and no boot had ever parsed them. The seat approved this gate without seeing that. **At the boot the seat fed
  GATE-solar-divergence's own table too, as a second bracket** (`say PARSECHECK-SOLAR BEGIN` … `END`, 39 lines, fed
  16:36:49, after the reading above): **2** more `[Server]` lines, **1** more parse reply (its control's), **5** replies
  of ours (`Players only.`: its 4 `rpg` lines and `build`), none a parse error. Its table equals the frozen scenario's 36 distinct `cmd:`
  lines (`comm` both ways 0). Both brackets together: 21 replies of ours (19 `Players only.`, 2 `Run this as a
  player.`), 2 control replies, 0 unknown-command or incorrect-argument lines. **All 71 distinct commands the boot's two
  runs send (50 and 36, 15 in both) had parsed before "R0 PASSED".**

### PART B — `/rpg selftest solar-divergence` (5 ROWS). ITS READINGS ARE IN `GATE-solar-divergence.md`

Every bound clause of WN1, RD1, LF1, AT1 SAME; ASK1 "yes". One thing went unseen in LF1 (its float) and was seen in AT1.
The account is that document's own THE BOOT'S READINGS, appended by the same commit as this.

### PART B — `/rpg selftest third-update` (11 ROWS). `**AUTO PASS** (selftest e5835afe)` where every clause is SAME

**The setup:** the pad `ok=7250`, both preflights `ok`, `DIFFICULTY found=NORMAL set=NORMAL`, `DRIVE trace on=true`, time
18000, clear, the five worn slots emptied, `SELF customHP=350.000/350.000`. **His class at this run's start was MELEE**
(his own change between the runs): AR and TE read no class; each riding row set it (`STAGE class found=melee set=mage
element=fire ok=true`, HR1's line). No row was touched by it. **0 `HURT` lines in the whole run.**

- **AR1: AUTO PASS.** AR1a `ARRIVAL minted player=BaronVonYeetus slot=37 material=golden_leggings weapon=golden_leggings
  wear=0 vanilla_enchants=0 score=100 via=slot-change`, once. AR1b `ENCHANTS slot=37 item=golden_leggings
  material=GOLDEN_LEGGINGS gear=armor:golden_leggings vanilla=none damage=0 hide_enchants=false`. AR1c `Defense` 10, then
  17: +7, `scaledDefense(7, 100)`.
- **AR2: AUTO PASS.** AR2a `ARRIVAL minted … slot=0 material=iron_pickaxe weapon=iron_pickaxe wear=100 vanilla_enchants=2
  score=null via=slot-change`, once (**`score=null`, reported: a tool's arrival line carries no score**). AR2b `ENCHANTS
  slot=held:0 item=iron_pickaxe material=IRON_PICKAXE gear=tool:iron_pickaxe vanilla=none damage=100 hide_enchants=false`.
  Reported: `HELDID slot=0 item=iron_pickaxe offhand=empty`.
- **AR3: AUTO PASS.** AR3a `ARRIVAL minted … slot=40 material=shield weapon=shield wear=0 vanilla_enchants=0 score=100
  via=slot-change`. AR3b `ENCHANTS slot=40 item=shield material=SHIELD gear=shield:shield vanilla=none damage=0
  hide_enchants=false`.
- **AR4: AUTO PASS.** AR4a `ARRIVAL minted … slot=0 material=shears weapon=shears wear=0 vanilla_enchants=0 score=null
  via=slot-change`. AR4b `ENCHANTS slot=held:0 item=shears material=SHEARS gear=tool:shears vanilla=none damage=0
  hide_enchants=false`.
- **Reported on all four:** each arrival also wrote `CATALOGUE DISCOVERED player=BaronVonYeetus id=<item> via=slot-change
  total=13` to `16`.
- **TE1: AUTO PASS.** i `vanilla=none … hide_enchants=false`; ii **`vanilla=silk_touch:1 … hide_enchants=true`**; iii
  `vanilla=none … hide_enchants=false`. Replies: `Slot 0: Silk Touch unlocked to I.`, `Slot 0 active: Silk Touch I (a
  block you mine drops itself, as vanilla's Silk Touch).`, `Slot 0 deactivated -- every candidate keeps its level.`
- **TE2: AUTO PASS.** i `vanilla=none`; ii **`vanilla=fortune:3 … hide_enchants=true`**; iii `vanilla=none …
  hide_enchants=false`. Reply: `Slot 0 active: Fortune III (more drops from ores and some other blocks, as vanilla's
  Fortune III).`
- **TE3: AUTO PASS.** i `vanilla=none`; ii **`vanilla=efficiency:5 … hide_enchants=true`**; iii `vanilla=none …
  hide_enchants=false`. Reply: `Slot 0 active: Efficiency III (digs faster with the right tool, as vanilla's Efficiency
  V).`
- **HR1: AUTO PASS. NOT VOID:** `BLOCKS STONE count=9 box=1 3 -1 3 3 1` before the cast; the first `RIDEPROBE`
  `on_ground=true`; `BLOCKS AIR count=27 box=-1 2 -1 1 4 1`.
  HR1a `RIDE mount … summon=blaze_lantern_blaze result=mounted tick=21315`. **HR1b: exactly ONE `RIDE headroom start …
  took=no-rise eye=106.500,203.800,-3.500 tick=21326`: y 203.800, inside (203.790, 203.900], the predicted figure, on the
  hold's 9th tick** (jump held from 21318). **HR1c:** the reads at +10, +11, +12 all `body_at` y **201.880** (the
  predicted figure), the +4 read 201.440. **The seat, read: `him=` y less `body_at` y = 0.300, the inferred seat.** HR1d
  **0** `HURT`. HR1e ONE `RIDE headroom stop … took=given tick=21331` (the release's tick). HR1f `on_ground=true` at
  21371. HR1g the air fill `Successfully filled 9 block(s)`, `BLOCKS AIR count=27`, then `RIDE dismount … reason=sneak
  tick=21372`, then `RIDEPROBE … vehicle=none passengers=[]`. **So `CraftVoxelShape.overlaps` takes the block's own
  frame: the guard stopped the rise where the wiring test's fake said it would.** Reported: after the dismount, `SELF
  customHP=350.000/350.000 at=106.48 201.13 -3.50 onGround=false fall=0.768`.
- **BZ1: every clause SAME but BZ1e's ticks.**
  BZ1a mounted at 21432, `on_ground=true`. **BZ1b: `body_at` y 201.220 (21437) and 202.320 (21447): 1.100, inside 1.100
  ± 0.010.** BZ1c (recorded): 201.974, 201.518, 201.062, then `on_ground=true` at 201.000 three times; 0.456 a read,
  0.114 a tick. **BZ1d: 0 `SUMMON shot` lines from the mount (21432) to the first click (21515), 83 ticks.**
  **BZ1e: three `SUMMON saddle-shot` lines, `n=1/3`, `2/3`, `3/3`, one `burst=21515`; each bolt struck z1** (three
  `SUMMON hit … victim=<z1> authored=30.000 score=120 sent=36.000 crit=none class=0 level=0 element=fire`, 21521, 21524,
  21528); z1 5000.000, 5000.000 before, 4874.000 after (3 x 36, and one Scorch tick of 18). **ITS TICKS: DIFFERENT. Read
  21515, 21518, 21522: 0, 3, 7. Predicted 0, 4, 8.** (The cow click's three, 21567, 21570, 21574: 0, 3, 7 too.)
  BZ1f ONE `SUMMON burst-refused … remaining=39 tick=21526` (the click 11 ticks after the first) and 0 saddle-shots
  before the cow click. BZ1g both `SUMMONPROBE` reads after a saddle click `directed=none`. **BZ1h: the cow click at
  21567 (52 ticks after the first): THREE `SUMMON bolt-spared … victim=<c1> reason=passive`, 0 `SUMMON hit …
  victim=<c1>`,
  c1 50.000 before and after.** BZ1i `on_ground=true`, `RIDE dismount … reason=sneak tick=21587`, `RIDEPROBE …
  vehicle=none`. **BZ1j: `SUMMON shot … n=1/3 burst=21618 tick=21618`, at or after 21567 + 50 = 21617.** BZ1k, off the
  saddle: `SUMMONPROBE … tier=directed … directed=<z1>`: BZ1g's instrument shows an order, so BZ1g is not void. **0**
  `HURT`.

  > **BZ1e's TICKS, RULED BY THE SEAT 2026-12-18: A WRONG PREDICTION. THE GAME IS RIGHT. CLOSED BY THIS NOTE, NO NEW
  > ROW** (`.claude/rules/gate-rows.md`, *A FAILED CLAUSE IS RE-RUN ONLY WHEN THE GAME WAS WRONG OR THE ROW WAS VOID*).
  > **Predicted:** the three `saddle-shot` lines' `tick=` 0, 4 and 8 apart. **Read:** 0, 3, 7, on both DRIVEN clicks.
  > **THE SOURCE THAT SHOWS THE GAME RIGHT, EXECUTED, IN THIS BOOT'S OWN LOG:** after the run Ben rode the blaze by his
  > own hand and fired **14 bursts** (16:55:20 onward, `burst=22509` the first). **All 14 read 0, 4, 8.** Of the log's
  > 16 saddle bursts, the only two that read 0, 3, 7 are the two the selftest's `reload` drove. **And READ,
  > `SummonRides.burst`:** bolt 1 is fired in the click's own call; bolts 2 and 3 are `onEntityLater(body, …, 4)` and
  > `(…, 8)`, the ticks of `SummonSentry.saddleShotTicks` (k x `shot_gap_ticks`, 4), on the BODY's entity scheduler.
  > **What the prediction missed:** it took a delay on the body's scheduler to count from the click's tick whoever makes
  > the click. A real click arrives as his packet; the driven one is made inside the selftest's own task on HIS entity
  > scheduler, at another point of the tick, and the body's delayed tasks then land one tick sooner. **THE MECHANISM IS
  > INFERRED (Paper's scheduler was not read in the jar); the two populations, 14 and 2, are EXECUTED.**
  > `bz1_theBurst_0_4_8_…` executes the tick list, which is right; it cannot see a scheduler's phase. **A later gate that
  > binds a tick on ANOTHER entity's scheduler after a driven click predicts it one sooner, or binds the gap between the
  > scheduled ones (here 4, read 4).** Nothing a player sees moved.

- **BW1: AUTO PASS.** BW1a `SUMMON leap … ridden=true yaw=-90.00 travel=10.000 ticks=14 speed=0.7143 tick=21797`. BW1b at
  +5 (21802) `SUMMON leap-refused … reason=flying` (its `remaining=55` reported). BW1c `SUMMON leap-end …
  travelled=10.000
  reason=landed tick=21811`, then `RIDEPROBE … on_ground=true` (21823). BW1d at +27 (21824) the second `SUMMON leap …
  travel=10.000 ticks=14 speed=0.7143`, and **0** `leap-refused … reason=cooldown`. BW1e `leap-end … travelled=10.000
  reason=landed tick=21838`. BW1f `SUMMON bite … ridden=true yaw=-90.04 hits=0 tick=21858`, `on_ground=true`, `RIDE
  dismount … reason=sneak tick=21863`, `RIDEPROBE … vehicle=none`. **0** `HURT`.
- **ASK1 — BEN'S OWN EARS.** `ASK 1 question="Did you hear a growl when the wolf jumped, and a different, snapping sound
  when it bit? Answer: yes, or no." answer="yes" ticks=147`. **His word, verbatim: "yes".**
- **The run's end:** `SELFTEST RUN RESTORED xp=712585 cell=melee/fire gamemode=SURVIVAL held=2 mana=100.0 trace=false
  spawn_mobs=false time=1000 weather=clear blocks=9 blocksBack=0/0 … difficulty=NORMAL health=350.000 …`; `SELFTEST RUN
  HEALTH saved=350.000 customHP=350.000/350.000 wrote=none`.

### RL1 — A RELOG KEEPS HIS COOLDOWNS. HIS OWN HANDS

**Before it, by his own hand** (16:55:01 to 16:57:15): `/rpg give bone_whistle`, four copper armour pieces, two Knells; he
rode the wolf and the blaze (the 14 bursts above). **The seat asked him to set his class back to Mage/Fire first** (the
row is written for his mage cell's Smolder and Solar Grenade), and he did. The trace was ON (C13).

- **RL1a: SAME.** `COOLDOWN start player=BaronVonYeetus key=smolder base=6000 reduction=0 ticks=6000 kind=ultimate
  tick=26209` (16:58:25); `COOLDOWN start … key=solar_grenade base=200 reduction=0 ticks=200 kind=active tick=26480`
  (16:58:38, after one press refused for mana, `HUD hold-end … reason=stone_not_enough`, and a second `/rpg mana refill`).
  **Also, his left click, which the steps asked him not to make:** `COOLDOWN start … key=ember_step base=160 … ticks=160
  kind=active tick=26558`. Harmless: a dash.
- **RL1b: SAME.** `left the game` 16:58:45; `joined the game` 16:58:58 (**13 seconds away, not the 20 asked**; nothing
  bound rests on the 20: Solar Grenade's 200 ticks ended at tick 26680). **0** exceptions or stack traces anywhere in the
  log.
- **RL1c, THE ULTIMATE REFUSED: SAME.** After his rejoin: **NO second `COOLDOWN start` for `smolder`**, and `HUD hold-end
  player=BaronVonYeetus reason=stone_cooldown start=26952 until=26962 tick=26962`. At tick 26952 Smolder is the only
  stone ability of his still cooling (Solar Grenade ended at 26680, Ember Step at 26718), so the refused press is his Q.
  **Derived, not read: 26209 + 6000 - 26952 = 5257 ticks left.** He did not type step 8's `/rpg mana refill`; the refusal
  read `stone_cooldown`, not `stone_not_enough`.
- **RL1d, THE SHORT ONE CASTS: SAME.** `COOLDOWN start … key=solar_grenade base=200 reduction=0 ticks=200 kind=active
  tick=26997` (16:59:04).
- **The deleted-rule check holds:** without #569 his quit clears his cooldowns, and the press at 26952 writes a `COOLDOWN
  start` for `smolder` in place of the refusal.
- **After RL1, by his own hand, before `/stop`:** `/rpg gearscore set 500` six times, `/rpg mana refill`, `/rpg spawn
  knell` three times (and two misspelt). His lowest health in any `HEALTH SAVE` line of the whole log: 331.373, in his
  own play. No death.

### WHAT THIS BOOT DID NOT PROVE (unchanged from the gate's own list)

Every row of #582 (Ben: "It will get tested later"); arrivals from a chest, a drop and a join; the table's offerings and
digging with the three enchants; a restart clearing cooldowns; the guard against a wall and a ledge; everything a client
draws; the six LIGHT PRs. **Seen by Ben's own play in this boot, reported and not bound:** a blaze ridden and fired by
hand at height, a wolf ridden, four copper pieces from `/rpg give`, Knells fought at gear score 500.

## NOTES AFTER THE MERGE OF UPDATE 3 (#565, #559 TO #563, #568 TO #584)

*Appended 2026-12-18 by the seat (the lead session). Nothing above this heading is edited.*

### A. THE SEAT'S RULING ON THE GATE (2026-12-18)

**GATE-third-update: RUN on `e5835afe` (readings `36e7b3dd`), with GATE-solar-divergence's frozen scenario inside the
same boot. Every bound clause SAME but one: BZ1e's ticks (read 0, 3, 7 on the driven click; predicted 0, 4, 8), RULED A
WRONG PREDICTION and closed by the dated note under BZ1 above; no new row.** LF1's float clauses (LF1b, LF1c) are UNREAD:
Ben's one jump came on the window's last tick, and the float comes off at the window's end (`LaunchControl`, L5). No
row VOID, no row dropped. Both asks answered `yes`. No second boot was asked for.

### B. THE MERGE'S RECORD, AS THE SEAT READ IT FROM ORIGIN AFTER THE MERGE

Ben's word: **"yes"**, to the seat's question "Good to merge update 3 (PRs #565, #559 to #563 and #568 to #584) into
master?". Twenty-three squashes on `17153337`, in the stack's order, each a single-parent commit whose tree equals its
PR's original head's tree (`git rev-list --parents` and `git rev-parse <squash>^{tree}`, read by the chain after each
squash):

| PR | squash | tree |
|---|---|---|
| #565 | `d59da93c` | `110db88e` |
| #559 | `b4729909` | `035f4736` |
| #560 | `06cea6b8` | `996ad22d` |
| #561 | `a4847a93` | `6b74f803` |
| #562 | `a86b722d` | `d8fbf22d` |
| #563 | `a750e024` | `42d92a46` |
| #568 | `384d423e` | `8526ed43` |
| #569 | `891d3566` | `78fa18bf` |
| #570 | `6289681f` | `22624b12` |
| #571 | `0225d997` | `0e277dd8` |
| #572 | `92f9f790` | `e49279d8` |
| #573 | `00d5dcbb` | `3d5ce61c` |
| #574 | `fcd280a8` | `8c0b3845` |
| #575 | `c8b39aa3` | `32e8b34c` |
| #576 | `79bfb794` | `e6b0daa4` |
| #577 | `8324ac89` | `6380312e` |
| #579 | `1a3f5374` | `279f3f8f` |
| #581 | `2a6a871e` | `c4ae25f3` |
| #578 | `54c1b888` | `795a8584` |
| #580 | `634fc6f0` | `6073eb37` |
| #582 | `fc8bc884` | `8da5ec64` |
| #583 | `02e78150` | `b68016e8` |
| #584 | `da6b07c6` | `c6ae0f85` |

`master` is `da6b07c62e6e209387ecfbac67dd8c825525feda`; its tree `c6ae0f85ed6fd6ad9561e4b7d86a3a68e15e4569` equals
`gate/third-update`'s at `36e7b3dd`, the required final tree of the seat's merge approval. #565 needed no rebase (its
base was master's tip). Each of the other 22 was rebased onto the squash below it (`git range-diff`: every commit `=`;
the tree EQUAL before and after), with its base moved to `master` before the rebased head was pushed.
`check-absorbed.sh`'s verdict, with its control line, is in each PR's conversation. The 23 branches were deleted after
#564 and #585 were pointed at `master`: the wire read 34 heads before and 11 after, and the ten other PRs are still
open.

**BEN'S CI-CARRIED RULE (2026-12-17, "yes i do") was used for 22 of the 23.** #565 was squashed on green checks read on
its own head. #559 to #584 were squashed without a second wait: each rebased head's tree was byte-identical to its
original head's, on which every run had completed success. None fell to the wait. After the last squash the push run on
`da6b07c6` read `completed success` before the bundle was built. **The rule is still not in
`.claude/skills/merge-procedure/SKILL.md`: PR #566 carries it and waits for Ben.**

**The chain ran once, start 17:30:55, complete 17:44:40, and ended on its own "STOP: chain complete" line. No standing
ruling was used: no CI re-run, no helper-script fault, no untracked file.** Before it started, one `git ls-remote` of the
seat's own pre-check hung for four minutes on the network; the seat stopped that one call and repeated the check, and
gave the chain's network calls time limits so a hang would read as a STOP.

**Squash subjects given explicitly:** #568 and #584 (each now says RUN 2026-12-18), and #569 to #575, whose titles ended
"(NOT BOOTED)": the boot ran them, so the suffix was dropped.

**The live bundle was built on `da6b07c6`** by `./scripts/live-bundle.sh` (the seat ran it, 2026-12-18, exit 0): plugin
jar SHA-256 `796ffa46a6c41bdbeae923ea95a396183ddee21b7e06a427e149a4326b4168c4` (4075786 bytes), CHANGED from the second
update's `3564430f`. **Pack sha1 `382ea14fc7708d369098c1f8b902b1c74f0febef`, 31826 bytes, UNCHANGED** (zip SHA-256
`f8a74525...`, the same as the last bundle's). `custom.jar` and the PacketEvents jar are byte-identical to the last
bundle's; Paper (`26.3.build.273-stable`) and PacketEvents (`2.14.0`) are its pins. `SERVER-SETTINGS.txt` differs only
in the build id on its first line (READ). So the live server needs the plugin jar swapped and nothing else.

### C. OPEN FOR BEN, OR OWED (recorded, not acted on)

- **THE CREATIVE FIX (#582) HAS NEVER BEEN SEEN IN A GAME.** Ben: "It will get tested later". The two-player checks for
  him on live: in creative, another player's Breacher and Lapis Staff deal him nothing and do not push him; in survival
  the same shots hurt.
- **Found by the boot, for Ben to judge:** a jump in Solar Divergence's last moment gets the launch and no float.
- **Unseen by any boot:** a float that runs its whole 30 ticks, and the fall after one; arrivals from a chest, a mob drop
  and a join; the enchanting table's offers and digging with Silk Touch, Fortune and Efficiency; a restart clearing
  cooldowns; the headroom guard against a wall and a ledge; everything only a client draws (the Ability Stone's lore,
  the sidebar, the Settings screen, the Catalogue, the hidden attribute block); the held-press rule.
- **SEAT PLACEHOLDERS, OPEN FOR BEN:** Solar Divergence's bar colour, fireball look and sounds, crash speed and blast
  visual; the held-press rule and its 6 ticks; Efficiency's I, III, V and the three tool enchants' tooltip lines; the
  stone's all-gold names; the sidebar's unbolded gold number; no chat line for a prediscovered pickup; the bite's sound;
  every number in the blaze's ride and its description line; the Settings screen's three wordings; spectator treated as
  creative, the void passing the door; the headroom margin 0.1.
- **OPEN FOR BEN, never ruled:** survival PvP (players can hurt each other, party members excepted); Soul Bond rolling
  on the Blaze Lantern; whether Harvester opens the 80% reduction; Solar Divergence's two description lines (his).
- **KNOWN LIMITS:** a server restart clears cooldowns; the Blink Tome's charges still refill on a relog; converted gear
  loses vanilla enchantments, renames, dyes, trims and banners; tools rolled before this update gain none of the three
  enchants; getting off the blaze under a low ceiling can cost one hit (17.5); the lantern shows no cooldown sweep for
  the saddle burst; a diagonal flight into a wall stops rather than slides.
- **OWED:** `.claude/rules/gate-rows.md` still lists `weaponLevelDamage` as a term of every weapon hit. A rule change, so
  it waits for Ben. **OWED:** `CLAUDE.md` says Java 25; the dev server runs Java 26.
- **OWED, for the next gate's writer:** after a driven click, a tick scheduled on another entity's scheduler lands one
  sooner; and a gate that runs a second scenario feeds both parse tables.
- **OWED:** #564, #566, #567 (the seat's files, the CI rule, the helpers) and #585 to #591 (update 4, built on
  `e5835afe`) are rebased onto this PR's branch. Update 4's stop 4 is open: Ben has not said it is complete.
- Ben's dev profile after this boot: `lifetimeXp` 712607; his builds file's melee/fire Q is `solar_divergence`, his own
  pick (SHA-256 `094567d636065941b7d09fe57e72110d288b8f96736421727447a7f52b60462c`). A later gate's carried state
  predicts from these.
- The old seat's reviews stand behind #559's reads and the first drafts of #560 to #563; the seat read #560 to #563's
  main code itself before their gate was written.
- Whether Ben's live server now runs `da6b07c6` is not known to the seat: he updates it himself.
