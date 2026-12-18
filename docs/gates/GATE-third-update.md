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
included: **about 3 minutes**. `/rpg selftest third-update`, 662 ticks of waits (33.1 s) plus the ask's answer: **about 1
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
  ceiling** (#583 rows 2, 2b, 3, 4). Held by `RideHeadroomTest` and the wiring test. HR1 dismounts under its ceiling, but on
  the floor (its body on the ground, the ceiling three blocks above the floor's top), and binds nothing about the spot.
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
gamerules, and the three-by-three ceiling (`save_blocks`, put back to air at the next row's start and at the run's end).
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
    is named. **RL1 is expected to move his profile's saved cooldowns (#569); named, not a finding.**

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
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (48 console lines between the brackets,
  50 in all). **PREDICTED:** 2 `[Server]` lines; **exactly 1 parse reply** after `Done`, the control's (`Expected
  double`); **0** of the 16 rows of ours a parse error (their replies REPORTED). **A parse error on any form is an R0
  failure: STOP**, except a form used only by BW1 (the wolf's placing), which makes BW1 and ASK1 NOT RUN and is told to the
  seat before Ben logs in.
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (47), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-third-update.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 47 (31 vanilla, 16 ours;
`GateThirdUpdateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 47). "NEW TO ANY BOOT":
no other scenario file sends the string (`comm -23` against the 98 others, 1356 strings, EXECUTED 2026-12-18): 15. RL1's
console line (`rpg mobtrace`, C13) is ours and is not in the table.

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 2 | `execute align xz positioned ~2.5 ~ ~-5.5 run tp @e[tag=c1,distance=..16,limit=1] ~ ~ ~ 0 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~-5.5 run tp @e[tag=c1,distance=..16,limit=1] ~ ~ ~ 0 0` — **NEW TO ANY BOOT** |
| 3 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:blaze,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:blaze,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 4 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] ~ ~ ~ -90 0` |
| 5 | `execute positioned ~ 201 ~ align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=z1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute positioned ~ 201 ~ align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=z1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 6 | `fill ~1 ~3 ~-1 ~3 ~3 ~1 minecraft:stone` | `execute if entity @s run fill ~1 ~3 ~-1 ~3 ~3 ~1 minecraft:stone` — **NEW TO ANY BOOT** |
| 7 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 8 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 9 | `give @s minecraft:shears` | `execute if entity @s run give @s minecraft:shears` — **NEW TO ANY BOOT** |
| 10 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 11 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 12 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 13 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 14 | `item replace entity @s armor.legs with minecraft:golden_leggings` | `execute if entity @s run item replace entity @s armor.legs with minecraft:golden_leggings` — **NEW TO ANY BOOT** |
| 15 | `item replace entity @s weapon.mainhand with minecraft:iron_pickaxe[enchantments={"minecraft:efficiency":3,"minecraft:unbreaking":2},damage=100]` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:iron_pickaxe[enchantments={"minecraft:efficiency":3,"minecraft:unbreaking":2},damage=100]` — **NEW TO ANY BOOT** |
| 16 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 17 | `item replace entity @s weapon.offhand with minecraft:shield` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:shield` — **NEW TO ANY BOOT** |
| 18 | `kill @e[tag=c1,distance=..48]` | `execute if entity @s run kill @e[tag=c1,distance=..48]` |
| 19 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 20 | `kill @e[tag=z1,distance=..48]` | `execute if entity @s run kill @e[tag=z1,distance=..48]` — **NEW TO ANY BOOT** |
| 21 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 22 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 23 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 24 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 25 | `rotate @s -90 0` | `execute if entity @s run rotate @s -90 0` |
| 26 | `rotate @s 180 0` | `execute if entity @s run rotate @s 180 0` — **NEW TO ANY BOOT** |
| 27 | `rpg enchant active 0 0` | `rpg enchant active 0 0` (ours; from the console: never a parse error) |
| 28 | `rpg enchant candidate 0 efficiency` | `rpg enchant candidate 0 efficiency` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 29 | `rpg enchant candidate 0 fortune` | `rpg enchant candidate 0 fortune` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 30 | `rpg enchant candidate 0 silk_touch` | `rpg enchant candidate 0 silk_touch` (ours; from the console: never a parse error) — **NEW TO ANY BOOT** |
| 31 | `rpg enchant clear` | `rpg enchant clear` (ours; from the console: never a parse error) |
| 32 | `rpg enchant deactivate 0` | `rpg enchant deactivate 0` (ours; from the console: never a parse error) |
| 33 | `rpg enchant level 0 0 1` | `rpg enchant level 0 0 1` (ours; from the console: never a parse error) |
| 34 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3` (ours; from the console: never a parse error) |
| 35 | `rpg gearscore set 100` | `rpg gearscore set 100` (ours; from the console: never a parse error) |
| 36 | `rpg gearscore set 120` | `rpg gearscore set 120` (ours; from the console: never a parse error) |
| 37 | `rpg give blaze_lantern` | `rpg give blaze_lantern` (ours; from the console: never a parse error) |
| 38 | `rpg give bone_whistle` | `rpg give bone_whistle` (ours; from the console: never a parse error) |
| 39 | `rpg give iron_pickaxe` | `rpg give iron_pickaxe` (ours; from the console: never a parse error) |
| 40 | `rpg mana refill` | `rpg mana refill` (ours; from the console: never a parse error) |
| 41 | `rpg maxsummons reset` | `rpg maxsummons reset` (ours; from the console: never a parse error) |
| 42 | `rpg stats` | `rpg stats` (ours; from the console: never a parse error) |
| 43 | `summon cow ~2 ~ ~-6 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["c1","selftest"]}` | `execute if entity @s run summon cow ~2 ~ ~-6 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["c1","selftest"]}` — **NEW TO ANY BOOT** |
| 44 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["z1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 45 | `time set 18000` | `execute if entity @s run time set 18000` |
| 46 | `tp @s ~ ~ ~ -90 0` | `execute if entity @s run tp @s ~ ~ ~ -90 0` |
| 47 | `weather clear` | `execute if entity @s run weather clear` |
<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

The pad's preflighted box is `-2 -13 45 13` (the setup's `preflight`: the pad's whole interior). The floor is Y 200, its top
201.0 (`SelfTestPadShape.FLOOR_Y`), a BARRIER rim round it to 4 above, and nothing built above (READ, `SelfTestPadShape`).
**F** is his stand after `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`, facing east (+x).

| what | where (from F's block) | inside the box and the pad interior |
|---|---|---|
| F, every row's stand | (0, 0, 0) | yes |
| HR1's ceiling, 3 x 3 stone, saved and put back | x 1 to 3, y +3 (block Y 204, underside 204.0), z -1 to 1 | yes (y is above the floor; the box is x and z) |
| the blaze (HR1, BZ1) and the wolf (BW1), placed | (2.5, 0, 0.5): two blocks east of F | yes |
| z1, NoAI zombie (BZ1), placed at the floor's absolute height | (10.5, 0, 0.5) | yes |
| c1, NoAI cow (BZ1), placed | (2.5, 0, -5.5) | yes |
| the wolf's two ridden leaps, east | to x ≤ 2.5 + 2 x 10.714 = 23.93 (the band's top, executed) | yes |

**Reaches that ACT:** the saddle bolts and the blaze's own goal shots strike along their flights (z1 or c1 in their path);
the wolf's bite (`reach` from the wolf); none acts by radius on him. Every cleanup is by the row's own tag.

## SAFETY — PLANNED 0.000 HERE; THE BOOT'S PLANNED SUM 1.200; HR1'S FAILURE PRICE 35.000, A RISK

All figures `GateThirdUpdateNumbersTest`, EXECUTED, at his maximum 350 (`GateSolarDivergenceNumbersTest.hisMax`).

- **THIS GATE PLANS ZERO DAMAGE TO HIM** (`GateThirdUpdateCommandTest.safety_nothingIsAimedAtHim_everyMobIsNoAi`: no
  `damage`, no `kill @s`; the only two mobs are NoAI). A saddle bolt passes through every player (READ, #581's SAFETY,
  `SummonBolt`); a summon's hit is never let land on a player (READ, #582's body: "a summon's victim, which the summon row
  never lets be a player").
- **THE BOOT'S PLANNED SUM (S-1 to S-3): 1.200, under 20.000.** The frozen RD1's two hits, executed by ITS OWN functions at
  the pad's worst score (100, the overworld's at every distance) and his worst Defense (0): 1.000 + 0.200; plus this
  gate's 0.000 (`safety_theBootsPlannedSum_1_200_andHr1sFailurePriceApart`). LF1's and AT1's falls are that gate's own
  SAFETY, unchanged.
- **HR1'S FAILURE PRICE, A RISK, NOT PLANNED (the seat's ruling):** if the guard never fires, his eye enters the stone in
  two runs of ticks, each shorter than the 10-tick hurt interval: **TWO suffocation hurts, 2 x 17.500 = 35.000**
  (`hr1_theFailurePrice_twoSuffocationHurts_35_0`; one hurt is vanilla's in-wall 1.0 through `RerouteDamagePrice` at 350).
  Jump is held 29 ticks: the guard's predicted tick, 9, plus the seat's 20 (`hr1_theGuardEngagesOnThe9thTick_…`). That
  model rests on the INFERRED seat height (below); #583's own SAFETY counted ceil(N/10), 3 hurts (52.5) in a 30-tick row,
  as a bound with no tick model. **With it: 1.200 + 35.000 = 36.200**, under his 350, NOT under 20.
- **G4, HEIGHT. He is never dismounted, and no body removed, while a `RIDEPROBE` reads the body off the ground:** every
  `sneak: on` in a saddle row is preceded, with only a wait between, by a `probe_ride` (`GateThirdUpdateCommandTest.
  everyDismountIsReadOnTheGroundFirst_andNoTeleportInASaddle`), and the row's prediction is that line's `on_ground=true`.
  **No step teleports him in a saddle.** **WHAT AN END OR AN ABORT DOES (READ, `SelfTestRun.end`):** it restores the
  snapshot (his teleport back: ASYNC, except at a quit or a server stop, when it is synchronous) and then, in the same
  pass, `SummonRemovals.removeAllOf`, which EJECTS HIM in that tick and removes the body. **So an abort can put him off a
  body in the air, for at most the ticks until the teleport lands.** He then falls from the dismount point: the top of
  the body's box (READ, javap: `LivingEntity.dismountVehicle` asks `getDismountLocationForPassenger`; `Entity`'s is `(x,
  boundingBox.maxY, z)`; the blaze does not override it; the wolf's (`Animal`'s) tries floor spots beside it and falls back
  to the top). A teleport does not reset his fall distance (GATE-solar-divergence's SAFETY, READ). **Every such drop,
  EXECUTED (`g4_everyDropAnAbortCanMakeCosts0_theWolfsIsOver3AndUnder4`):** BZ1's rise at its worst (14 ticks) 2.440;
  HR1's held body 1.780; HR1 with the guard failed 3.000; the blaze unplaced at its hover 2.400; **the wolf at its apex
  3.069**. Vanilla's `calculateFallDamage` FLOORS (READ, javap: `Mth.floor`), so each costs **0**; the CONTROL, 4 blocks,
  costs 17.500. **The wolf's 3.069 is over the seat's 3-block line and under 4: OPEN FOR THE SEAT.**
- **THE HIGHEST HIS FEET EVER ARE IN THIS GATE (`g4_theHighestHisFeetAre`, EXECUTED on INFERRED seats):** **2.419 blocks**
  above the floor's top, on the wolf at its leap's apex (1.709, executed) plus his seat on it (0.81875 x 1.6 − 0.6,
  `RideWolfNumbersTest`'s figures). On the blaze: BZ1 1.840 (14 x 0.110 + 0.300), HR1 1.180; HR1 with the guard failed
  2.400. **The seat on the blaze, 0.300 = 0.9 − 0.6, is INFERRED:** the blaze's box `sized(0.6, 1.8)` x scale 0.5 and its
  passenger point at the box's top, less the player's vehicle attachment 0.6 (READ, javap; composed, not executed in game).
  `RIDEPROBE`'s `him=` y reads it at the boot.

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
the snapshot restores). Steps: the ceiling saved, filled and read (`BLOCKS STONE …`); the cast (`use`); the blaze placed
on the floor at (2.5, 0, 0.5); `mount`; `probe_ride`; `ride_input "0 0 0 0 1"` held **29 ticks**, read at +4, +12, +16,
+20, +24, +28; released; 24 ticks; `probe_ride`; dismount; `probe_ride`; `probe_self`.
- **HR1a:** `RIDE mount … summon=blaze_lantern_blaze result=mounted`; the first `RIDEPROBE … on_ground=true`.
- **HR1b:** exactly ONE `RIDE headroom start … took=no-rise eye=<x>,<y>,<z>` while jump is held, with **y inside (203.790,
  203.900]** (free at the move that ends at 204.0 − 0.1 margin; the window is the ceiling's underside less one tick's rise
  and the margin, so it does not depend on the inferred seat). Predicted 203.800, on the hold's 9th tick (INFERRED seat).
- **HR1c:** the `RIDEPROBE` lines at +12 to +28 (after the 9th tick) all read the SAME `body_at` y, below 203.1 (predicted
  201.880, INFERRED seat); the +4 read is below them.
- **HR1d, NAMED ABSENCE:** **0 `HURT` lines** in the row. (A suffocation hurt reads `dealer=none dealerType=none` with no
  `cause=`, READ, `SelfTestBlast.hurtLine`; so the absence of every HURT line is the reading.)
- **HR1e:** after the release, exactly ONE `RIDE headroom stop … took=given`.
- **HR1f:** the `RIDEPROBE` 24 ticks after the release reads `on_ground=true` (the held body at the slowest sink, 0.114 a
  tick, is down inside the wait, `hr1_theReadsAfterTheEngagingTickAreTheHeldOnes`); then `RIDE dismount … reason=sneak`;
  then `RIDEPROBE none …`.
- **Deleted-rule check:** without the guard, no headroom line, the body rises to the ceiling, and HURT lines appear.
- **VOID** if HR1a's first `RIDEPROBE` is not on the ground, or the line before the cast is not `BLOCKS STONE count=9
  box=1 3 -1 3 3 1` (READ, `SelfTestDrivers`' `BLOCKS` writer).

### BZ1 — THE BLAZE RIDDEN (#579, #581). AUTO (DRIVEN, IN THE SADDLE), SURVIVAL

One summon and one mount serve every clause. Carried: mage class, a fresh Blaze Lantern at score 120, mana full, night, the
cow c1 placed and read (`AT tag=c1`) before the cast, the zombie z1 summoned in the mount's own pass and placed at the
floor's absolute height (`execute positioned ~ 201 ~ …`), read by `probe_at` and `probe`.
- **BZ1a, MOUNT:** `RIDE mount … summon=blaze_lantern_blaze result=mounted`; `RIDEPROBE … on_ground=true`.
- **BZ1b, THE RISE:** jump held; two `RIDEPROBE` lines 10 ticks apart (`bz1_theRise_…`): **`body_at` y of the second less
  the first = 1.100 ± 0.010**. The tolerance's basis: two reads each printed to 3 decimals carry 0.001 of rounding; ±0.010
  holds that with margin. **The band EXCLUDES:** no rise (0.000), the sink's rate risen (1.900), the slowed sink (1.140),
  the rise with vanilla's gravity left in (0.300), one tick more or fewer (1.210, 0.990), all executed.
- **BZ1c, THE SINK, RECORDED, NOT BOUND:** released, the six reads 4 apart: `body_at` y falls at every read until a read
  shows `on_ground=true`, and then holds. **The rate is reported, not bound:** the 0.114 a tick (0.6 x 0.19) is #579's
  INFERRED read of `Blaze.aiStep`, not re-read here.
- **BZ1d, THE GOAL SILENT WHILE RIDDEN:** from the mount to the first click, **83 ticks** (`bz1_theGoalSilentWindow_…`) with
  z1 inside its range (8 blocks; range 24): **0 `SUMMON shot` lines** in that span.
- **BZ1e, ONE CLICK, THE BURST:** `reload` (the driven left click with the lantern in hand): **three `SUMMON saddle-shot`
  lines, `n=1/3`, `2/3`, `3/3`, their `tick=` 0, 4 and 8 apart, one `burst=` value** (`bz1_theBurst_0_4_8_…`). **Each
  bolt strikes z1:** `SUMMON hit … victim=<z1> authored=30.000 score=120 sent=36.000 crit=none class=0 level=0
  element=fire`. **THE SUM, EVERY TERM:** sent = 30 (authored) x 120/100 (the staged score) = 36.000; enchant multiplier
  1.0 (a fresh lantern's rolls are locked, none active); class bonus 0 and level 0 (the summon hit carries neither, its
  line's own `class=0 level=0`); charge and crit 1.0 (`crit=none`). **z1's health:** the two `PROBE tag=z1` reads before the
  click (after the mount, and 40 ticks later) **EQUAL** (the control: night, NoAI); the read after the burst **lower**.
- **BZ1f, A SECOND CLICK 11 TICKS LATER:** ONE `SUMMON burst-refused … remaining=39` (50 − 11, through the store's clock,
  `bz1_theSecondClick_remaining39`) and **0 `saddle-shot` lines** after it before the cow click.
- **BZ1g, NO ORDER STORED:** every `SUMMONPROBE` after a click reads **`directed=none`**.
- **BZ1h, A CLICK AT THE NoAI COW** (turned to yaw 180, 52 ticks after the first click, the clock clear,
  `bz1_theCowClick…`): one `SUMMON bolt-spared … victim=<c1> reason=passive` **for each bolt that strikes it, predicted
  THREE** (READ, `SummonBolt.fly`: the line is written per strike; the brief's "one" is OPEN FOR THE SEAT); **0 `SUMMON
  hit … victim=<c1>`**; c1's two `PROBE` reads, before and after, **EQUAL** (a cow is seeded, READ,
  `MobNameplateManager.seed`).
- **BZ1i, THE DISMOUNT ON THE GROUND:** `RIDEPROBE … on_ground=true`, then `RIDE dismount … reason=sneak`, then
  `RIDEPROBE none`.
- **BZ1j, THE GOAL RESUMES:** in the 100 ticks after the dismount, a `SUMMON shot … n=1/3` whose `tick=` is **at or after
  the cow click's `burst=` + 50**.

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

1. Type `/rpg mana refill`.
2. Hold the ability stone in your hand. **Do not left-click** (left is Ember Step, a dash).
3. Press **Q** once (Smolder, your ultimate). It casts.
4. Right-click once, toward open ground (Solar Grenade). It casts.
5. Disconnect from the server.
6. Wait about 20 seconds.
7. Join again.
8. Type `/rpg mana refill`.
9. Hold the stone. Press **Q** once. It should say it is still cooling down.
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
  floor's absolute height; HR1's dismount is under its ceiling, on the ground; RL1 runs on his own ground after the runs
  with Smolder and Solar Grenade, his cell's defaults; RL1's remaining time is derived, not printed; AR1's Defense is read
  10 ticks after the arrival.

## THE BOOT'S READINGS

*(Empty until the boot.)*
