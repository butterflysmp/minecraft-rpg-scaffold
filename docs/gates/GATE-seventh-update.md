# GATE — THE SEVENTH UPDATE: THE BEEHIVE, LEVITATE AND TIME BOMB, THE BUILD SCREEN'S TEXT, THE SUMMONER WEAPONS' LORE AND ENCHANTS, FRAGMENTATION, INFERNO, MANA SIPHON, RAPID GROWTH, SMELTING TOUCH, THE EYE OF ENDERMAN, FRIENDS (2026-12-22)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of update 7 (the seat's brief "G7", 2026-12-22). **Every prediction below was written before any boot.** No boot without
the seat's approval from origin and Ben's own "ready".

**Ben's words on it (word for word, 2026-12-22):** *"Okay the update is complete, start writing the gates"*.

**THE STACK** (each on the one below it): `master` `d29350c1`; the notes PR #650 (`docs/sixth-update-notes`); then #651 to
#683, 33 pieces in one line, whose top is #683 `u7/bg-territorial` (`95b5f901`); and this branch,
**`gate/seventh-update`**, on it. None of the 33 has been booted.

**NOT ROWS, said first:**
- **#659** (the dragon fight's mobs at gear score 350) and **#673** (the Blast Fungus's numbers: 50 a blast, 120 ticks) are
  pure number changes. Ben, 2026-12-20: *"Skip gates for pure number changes"*. No row binds anything of them as a row;
  #673's 50 and 120 are terms of RG1's sum and cooldown, and #659's `GS 350` is a clause of R0's fight line.
- **#651** (LIGHT: the armour tooltip's enchant colours), **#661** (the tidy piece: nothing a player feels; its T-items are
  held by their tests), **#664** and **#666** (LIGHT: the Build screen's text, Sunder and Recall made Kinetic). BS1 to BS3 read
  #664 and #666 all the same and serve as their boot review.

**WHAT THIS BRANCH ADDS:** this document; its scenario `paper/src/main/resources/selftest/GATE-seventh-update.yml` and its
`index.yml` entry; `GateSeventhUpdateCommandTest` and `GateSeventhUpdateNumbersTest`; the shared tests' counts (102 to 103
gates, 972 to 1002 scenarios) in `GateDocumentSectionsTest`, `ScenarioFileCaseTest`, `SelfTestScenariosTest` and
`UnboundedKillLintTest`; and `GateSixthUpdateNumbersTest.r0_theSelftestCount` and `GateFifthUpdateNumbersTest.r0_theSelftestCount`,
which read the LIVE count and now read it at 1002 across 103 (their documents keep their own counts, as run); two shared
scenario tests widened for this file: `BuildLoreTest.FROZEN` lists it (an EMPTY Build cell shows only its label, so a
row clicks `"Left: "` or `"Aspect 1"`), and `SelfTestWeaponIdsTest` resolves a `rpg give` of a key item (EY1); one dated
block in `docs/PLAYTEST.md`. **No driver and no probe is added** (the brief allowed three read-only probes; see CC'S CALLS for
the rows a probe or a driver would have read). No other main source changes.

**GAME MODE: SURVIVAL THROUGHOUT.** No row is read in creative. The run refuses any other mode (`SelfTestGuard`, READ).
Every AUTO reading is a reading of the SERVER, never of the client.

**BEN'S TIME (an ESTIMATE from the scenario's own waits, `GateSeventhUpdateNumbersTest.bensTime_theWaitsClock`, EXECUTED):**
`/rpg selftest seventh-update`: **The waits sum to 6945 ticks** (347.25 s; 6910 before G7 amendment 1: BH8's wait after the ask, 925 to 960), by family:

| family | ticks |
|---|---|
| setup | 20 |
| BH | 2865 |
| LV | 756 |
| TB | 902 |
| BC | 41 |
| BS | 180 |
| SL | 94 |
| EY | 14 |
| FR | 18 |
| MS | 20 |
| MK | 357 |
| AB | 212 |
| FB | 274 |
| MB | 231 |
| BT | 368 |
| FG | 43 |
| IN | 380 |
| RG | 127 |
| ST | 43 |

A non-wait step costs no tick, so the run itself is about 6 minutes; the ask holds the run until he answers or for at most
800 ticks (40 s) more; with his login, the typing and the row starts, **about 9 minutes of Ben's time** (the margin is an
ESTIMATE; the waits are executed). Under the brief's 20 minutes, so no family is offered for cutting. **BH is the largest,
and why:** a hive lives 600 ticks and its bees linger 600 more, and BH1 reads the time-out, the release and the bees' own
end from ONE hive (C to C+1211); BH8 waits out the Swarm III hive (960) because the ask is asked during it.

**THE ASK: ONE, BH-ASK, inside BH8,** while a Swarm III hive (life 960) stands at F and he stands 4 blocks south of it facing
north, at it, with night vision on (the setup's night is dark; the effect is cleared right after the answer). The question,
word for word: **"Is the hive 4 blocks in front of you a bee nest block, with no pig in it or under it?"** (the step is
`ask: "1 800 yesno Is the hive 4 blocks in front of you a bee nest block, with no pig in it or under it?"`; `yesno` appends
its own answer instruction, READ, `SelfTestAsk`). "Yes" is the pass; one word answers it. Its window, 800, ends 25 + 800 =
825 ticks after the cast, inside the life of 960 (`GateSeventhUpdateCommandTest.oneAsk_inBh8_whileTheSwarmHiveStands`).
**No reading at all is UNREAD, not failed** (the seat's pre-ruling). The sentence does not begin with "look", so the lint's
3600-tick window does not apply (READ, `ScenarioLint.DO_FIRST`). **What he will also see, and is not asked about:** a name
tag "<his name>'s Hive" over it (`SummonService.spawn` sets a visible custom name on the invisible pig, READ; that vanilla
draws an invisible entity's visible name is INFERRED), and the bees with "<his name>'s Bee". The question is worded so the
tag is not a "no".

## THE ONE BOOT: ONE COMMAND

1. PART A, nobody online: R0.
2. **`/rpg selftest seventh-update`**, typed by Ben ALONE. Every row is AUTO, driven, staged by itself, on the pad.
3. Then `/stop`, and nothing else.

No frozen scenario is run by this boot, and none is edited.

## WHAT THE RUN LEAVES MOVED (READ, `SelfTestSnapshot`: none of these is saved or restored)

- **WHAT HIS LOGIN CONVERTS** (READ, `EnchantConversion`: `CURRENT_STEP` is **6** at this head, **2** at master `d29350c1`).
  When he joins this boot, every item of HIS OWN carrying an older `enchant_step` runs steps 3 to 6 once, and is stamped 6:
  - **step 3:** a Crystal Shard Staff of his gains Fragmentation, LOCKED, after its Unique column's offers; Sharp Crystals
    keeps its level and stays active;
  - **step 4:** every pickaxe of his gains Smelting Touch, LOCKED, in its first column; a tool's Fortune moves to the first
    Common column with room, at its level (active only if it was and that column had none); with no room it is removed and
    its XP refunded (a locked Fortune with no room is removed with no refund);
  - **step 5:** a Blaze Lantern of his gains Fireball, LOCKED (so his blaze's old built-in ridden fireball is gone until he
    unlocks it, #675);
  - **step 6:** a Blast Fungus's Fast and Fungal becomes Rapid Growth at the same level and seat, active if it was.
  **Update 6's jar on those items:** it has no `fragmentation`, `smelting_touch`, `fireball` or `rapid_growth` id, and its
  `EnchantEffectLine` prints `unknown enchant -- grants nothing` for an id it lacks (READ at `d29350c1`); a moved Fortune is
  read where it now sits. The step stamp (6) is above update 6's 2, which it does not refuse (INFERRED: no refusal path for
  a higher step was found at master).
- **THE NEW SAVED FILE: `friends.json`** in the plugin's data folder (`RpgPlugin`: `new File(getDataFolder(), "friends.json")`,
  written on the storage thread). **HIS LOGIN WRITES IT:** `FriendService.joined` records his name in the book and saves it
  when the name is new (READ). FR1 writes nothing (its add is refused before `apply`). Update 6's jar ignores the file (no
  reference to it at `d29350c1`, READ by `git grep`).
- **THE BUILDS SCHEMA: 4 at master, 5 at this head** (`PlayerBuild.CURRENT_SCHEMA_VERSION`, #654: Shatter Step on every Mage
  element). The profile schema is **6 at both** (`PlayerProfile.CURRENT_SCHEMA_VERSION`). After this boot his builds file
  is written at schema 5, and update 6's jar refuses it in these words (READ, `BuildMigrations.migrate` at master):
  `Build <his id> has schema version 5 but this server understands at most 4. Refusing to load it rather than silently
  discarding data.` **So after this boot the dev server must not go back to update 6's jar without restoring C6's backup.**
  The friends file is schema 1 (`FriendsDocument`), new.
- **A Levitate or an Inferno ring live at an ABORT is not ended by the run's end** (READ: `SelfTestRun.end` calls no decoy
  end and no `OrbitRemovals`). A Levitate then ends on its own timer (at most 160 ticks: his invisibility, jump and speed go
  with it, the speed modifier is transient and never saved); a ring ends itself at its 200 (taking its bar). Every LV and TB
  row sees its own `LEVITATE end` line before it ends, and IN1 waits out its ring, so a run that is not aborted leaves
  neither.
- **His food level and exhaustion** (only saturation is put back). **His quiver** (not captured; no row shoots).
- **His vanilla statistics and advancements.** No row credits him with a kill of a mob (the bodies are removed by `kill`);
  his punches (LV3, TB3) add to his damage statistics. **Which advancement, if any, is UNCHECKED.**
- **His cooldowns** are cleared at every row start and are not put back.
- **Night vision** is given and cleared inside BH8 (`effect clear` right after the answer); the snapshot does not hold
  effects (READ), so an abort between the two leaves it for at most 60 s.
- His level and Lifetime XP, his armour, inventory, accessories, class and element, builds, mana, saturation, max-summons
  base, the trace switch, night, weather, difficulty, the three gamerules and every block FG1, ST1 and ST2 place: put back
  (READ, `SelfTestSnapshot`). His summons, hives and bees are removed at the run's end (`SelfTestRun.end`,
  `removeAllOf(CLEAR)`: "his bees go with him").

## UNREAD HERE, AND WHAT HOLDS EACH (the seat's G8)

Every test named here is a file at this head (`GateSeventhUpdateCommandTest.everyTestTheGateNamesExists`).

- **#680 to #683, the Beehive:**
  - **BH10, a bee's drops.** No route kills a summon with player credit: `/damage … by @s` is refused as a player's hit on
    his own summon, `rpg mobdamage` is the PLAYER-to-SUMMON cell, refused (READ, `CombatSides`). WHY: no route. The 1-in-20
    from a wild bee is a roll. Held by `WorldDropContentTest` (`aSummonedBeeNeverDropsABeehive_andTheHivesBodyIsNoSource`,
    `theBeeIsOneInTwenty_theBeehiveAlone`).
  - **The recast at tick 200 and at tick 600 (A6).** `clear_state` clears every cooldown AND removes every summon; no route
    clears a cooldown alone (READ, `SelfTestDrivers.clearState`). BH9 replaces at C+426 with Chronos III instead. The recast
    at or after 600 is UNREAD: whether the hive's own step or his driven press runs first on that tick is not decidable
    from code. Held by `SummonHiveEndTest.aReplaceOnOrAfterTheLastTickIsAnExpiry_overTheBoundary` and
    `SummonTerritorialTest.a6_aRecastOnOrAfterTheHivesEndReleases_oneBeforeItDoesNot`.
  - **A4, a released bee keeps the hive's order.** Held by `SummonTerritorialTest.a4_theHivesOrderOutlivesItsBody_untilItsReleaseHasTakenIt`.
  - The seat's own: **lightning on the hive** (a bolt lights fire on the pad; `SummonTransformTest`); a second Beehive item;
    bees defending a party member; the hive pushed by water or a piston (the anchor in code only).
  - **Death, quit and world change** (`SummonBeesTest`). **The hive cannot be ridden** (`SummonBeesWiringTest`).
- **#667, Levitate:**
  - **A projectile he launches ends it.** No driver launches a projectile with him as shooter. Held by
    `DecoyAmendmentWiringTest.a2a_aLaunchEndsItAtMonitorThroughCore`.
  - **A real mob's arrow or swing on the body** (C1, C3, C5, E2): needs a ranged mob aiming at his own spot. Held by
    `DecoyAmendmentWiringTest.c3_aMobsHitIsRecordedAfterEveryCancellerAndCancelledAlways`,
    `DecoyAmendmentWiringTest.e1e2_theRawAmountIsUndifficultedAndATakenArrowIsDroppedAfterTheRecord`,
    `DecoyAmendmentTest.e2_onlyAMobsArrowThatTheBodyTookIsRemoved`.
  - **No client draws the Mannequin** (a client's drawing): `DecoyAmendmentWiringTest.a3_theHitBoxIsAMannequinNoClientSeesAndTheLookAMarker`.
  - **Bosses still see him** (a fight): `DecoysTest.anOrdinaryMobIsRefusedHimABossIsNot`. **Death, quit, world change**:
    `DecoyWiringTest.theListenersEndItAndGuardTheBody`. **Ground within 8 below** (he is never airborne):
    `DecoyAmendmentTest.a5_onTheGroundBelowWithinTheDrop`.
- **#670, Time Bomb:** the burst after a real swarm's hits (a hit near him). Held by
  `DecoyAmendmentTest.d1_tenMeleeHitsOfFifteenTwoTicksApartRecordAllTen`, `TimeBombTest.p3_theBurstDealsTheLargerOfTheScaledFloorAndTheSum`,
  `RecordedDamagesTest`.
- **#662, #663, the Eye:**
  - **EY1's right click (the prompt and its screen) and EY3 (Confirm without the Eye).** WHY: the `hold:` driver selects no
    key item, so a row that presses the Eye trips `ScenarioLint` SELF_STAGED ("presses without holding a weapon in the row"),
    and changing either is a main-source change the brief forbids. EY1 reads the given Eye and its tooltip only. Held by
    `EyeWiringTest.theRightClickOpensTheHoldersPromptOnce`, `EyePromptTest`.
  - **EY2, the off hand.** No driver raises an OFF_HAND interact. Held by
    `EyePromptTest.theOffHandOpensThePromptOnlyWithAnEmptyMainHand`, `KeyItemVanillaUsesTest`.
  - **EY4, the drop refused.** The drop is refused ONLY while his pull is pending (READ, `EyeService.refusesDrop`), which
    needs a fight. Held by `EyePromptTest.hisKeyItemDoesNotDropWhileHisPullIsPending`,
    `EyeWiringTest.hisEyeCannotBeDroppedWhileHisPullIsPending`.
  - The seat's own: Confirm WITH the Eye, the 30 second check, the pull, the 2 minute window, a dead member, the 1-in-250
    drop. Held by `EyeWiringTest`, `ReadyCheckTest`, `WaypointBookTest`, `FightDeadEntrantTest`, `EntrantCheckTest`,
    `WorldDropContentTest`, `KeyItemDropWiringTest`, `KeyItemLoaderTest`.
- **#652, #653, #660, the dragon fight (FI):** every row: a fight. Held by `BreathTargetsTest`, `HomingSkipsRefusedBodyTest`,
  `FightImmuneSourceTest` (#652); `WaveHuntTest`, `SpawnStageTest`, `WaveLinesTest`, `FightWavesLoaderTest` (#653);
  `MageLandingBandTest`, `FightLoaderTest` (#660). **What R0 binds of them instead:** the fight line's clauses
  `, the Mage lands 16.0 to 36.0 blocks from C` (#660; Ben, 2026-12-22: "1. 16 is fine for now") and
  `; hunt every 20 ticks holding 88.0 blocks, staged members at their last stage` (#653).
- **#656, #658, Friends:** every row but FR1: a second player. "Friends can't hurt each other": `FriendsSparedTest`,
  `FriendSpareWiringTest`, `AllegianceWiringTest`. Add, accept, deny, remove, the limit, the offline save: `FriendBookTest`,
  `FriendLookupTest`, `FriendServiceTest`, `FileFriendRepositoryTest`, `FriendWiringTest`.
- **#665, the party glow (PG):** a second player. Held by `PartyGlowTest`, `PartyGlowRewriteTest`, `PartyGlowSourceTest`.
- **#671, Inferno:** **its boss bar.** No line and no probe prints a bar (READ: `UltimateWindowService.BossBarSink` has no
  query; nothing in the selftest package reads bars). It goes to the playtest. Held by `UltimateWindowWiringTest`,
  `OrbitRingTest`. A second cast replacing the first: `OrbitCastTest.aSecondCastEndsTheFirstRingBeforeTheNewOneStarts`.
- **#674, Mana Siphon's grant.** The draw is `ThreadLocalRandom`, and no dev route pins it. Held by `ManaSiphonTest`,
  `ManaKillsTest`, `CreditedKillsTest`, `ManaSiphonWiringSignatureTest`.
- **#655, Fragmentation:** a crystal ending on a block or by its lifetime, a refused body, the hover line. Held by
  `FragmentationTest`, `EnchantHoverShippedTest`.
- **#657, Smelting Touch:** Fortune's extra drops smelted (a roll), ore patches, containers. Held by `SmeltingTouchTest`,
  `SmeltingTouchWiringTest`, `SmeltingTouchOursTest`.
- **#676, Rapid Growth:** uneven ground and a steep pitch (`PolygonSpreadTest`); the conversion at login
  (`EnchantConversionStepSixTest`).
- **#669, #672, #675, #677, #678:** Mark's order lasting to a death (`SummonMarkTest`); the battery's "online and alive"
  (`ArcaneBatteryTest`, `SummonBatteryWiringTest`); the Fireball's conversion at login (`EnchantConversionStepFiveTest`); the
  dash's ends by death, recast, quit or world change (`BlazeTrainEndsTest`, `BlazeTrainWiringTest`); Mana Burn's DOT and
  Ignite on a live mob (`ManaBurnSummonTest`).

## FROZEN ROWS THIS STACK MAKES STALE (listed, NOT edited)

Found by search at this head, each pattern run first on a known hit (its positive control); the count is of gate documents
the pattern hits. **Re-running one of these rows as written would fail on the prediction, not the game.**

- **#664, the Build screen's text:** every row that dumps a Build cell or a picker (`dump: menu` over the Build screen: 17
  documents), and the 14 frozen scenarios `BuildLoreTest.FROZEN` lists (beside this gate's own, added to it), whose clicks still land through the alias (BS3).
  `Click to change` is quoted by GATE-build-fragments, GATE-smolder, GATE-smolder-2, GATE-solar-flare and
  GATE-solar-flare-2.
- **#654, #666, the Kinetic three:** GATE-melee-cell and GATE-sunder (the Melee Active footers), GATE-sixth-update (Shatter
  Step as a Fire Mage ability), GATE-smolder SM1 and GATE-smolder-2 SM1R (their Build dumps' footers).
- **#668, the Summoner weapons' lore:** GATE-blaze-lantern, GATE-mini-golem, GATE-summoner, GATE-rideable-wolf,
  GATE-wolf-enchants and every row that dumps a Blaze Lantern (10 documents), a Bone Whistle (26) or Mini Golem Seeds (6);
  `x gear score` is quoted by GATE-blaze-lantern, GATE-breacher-rework, GATE-mini-golem and GATE-sword-tiers.
- **#675, the ridden fireball at 60 with no enchant:** GATE-blaze-lantern, GATE-third-update BZ1, GATE-fifth-update BL4 (a
  fresh Lantern's ridden click now logs `ride-click-none`).
- **#673, #676, the Blast Fungus:** GATE-blast-fungus, GATE-blink-tome, GATE-recovery-chronos, GATE-souls and
  GATE-sixth-update (Fast and Fungal, 55 a blast, 140 ticks, three spores in a line).
- **#657, Fortune moved to the Common columns:** GATE-third-update.
- **The `Loaded …` lines:** every earlier gate's main line (110 documents: 34 abilities, 80 visuals, 63 enchants, 7 aspects,
  45 weapons now), its summons line (18 documents: 5 summons now), its world-drops line (GATE-second-update,
  GATE-fourth-update, GATE-fifth-update, GATE-sixth-update: 18 rules now) and its fight line (10 documents: GS 350, the
  landing clause, the hunt clause).
- **The `SUMMON removed` line's place (bd's amendment: it is written LAST, after the removal's steps):** GATE-blaze-lantern,
  GATE-broken-bottle, GATE-fifth-update, GATE-held-target, GATE-mana-battery, GATE-mini-golem, GATE-rideable-wolf-R,
  GATE-rideable-wolf, GATE-sixth-update, GATE-summon-enchants, GATE-summoner, GATE-tools, GATE-wolf-enchants.
- **The dragon fight's rows** that read the breath (8 documents), a homing target (22), a wave mob's target (6), a Phage's
  size (30 mention Phages) or the Mage's landing (42 mention a landing; not every hit is the Mage's).

## THE CLOCK (READ)

- Every wait is a real wait on his own scheduler; a row's ticks are the file's own waits
  (`GateSolarDivergenceNumbersTest.clock`). **A non-wait step costs no server tick** (READ, `SelfTestRun.advance`).
- **C is the tick of a row's USE** (a cast). A hive's spawn line carries no tick: **a bee's tick is read from the
  `SUMMON hive-lure … tick=` line right before it** (the bee is made in the same step, after the lure, READ,
  `SummonHives.start`). The clauses that bind ticks are the hive's life (the last lure tick before `cause=expired`) and
  the Blaze Train's refusals (`remaining=`). Every other tick a line carries is REPORTED.
- **A driven click lands another entity's scheduled tasks one tick sooner** (the seat's note): the hive's first step may
  run on C itself, giving a second `hive-lure tick=C` line. **No row binds how many lure lines carry tick=C;** the bee is
  guarded by `elapsed > 0`, and every clock reads `currentTick - cast`, so the life ends at C+life whatever the phase.
- **A stone press resolves one tick late** (READ, `StoneCaster`): Levitate's cast and Inferno's land at the press + 1.
  Every read after a stone press waits 3.

## WHAT BEN TYPES

**PART A needs nothing from Ben, and he is not online for it.** Then, after "R0 PASSED": **he logs in and types `/rpg
selftest seventh-update`.** A line tells him to keep his hands off and that one question comes first, about a beehive in
front of him. The rows change his level and class, open the Build screen and pick his abilities, give him Beehives,
Lanterns, whistles, seeds, staves, a pickaxe, a chestplate and the Eye of Enderman, summon hives, bees, wolves, blazes and a
golem of his, make him invisible for 8 s at a time, seat him on his blaze and dash it east across the pad, put a short stone
wall and two blocks beside him and take them down, and type `/friend list`. A last line says the gate is done. Then `/stop`.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

C1. The seat's approval of this gate from origin; Ben's own "ready".
C2. **The heads:** `git ls-remote --heads origin` for `u7/bg-territorial` and `gate/seventh-update`, each EQUAL to what the
    seat diffed; CI green on each head by its head commit. `git status --porcelain` prints nothing; `git rev-parse HEAD`
    equals `gate/seventh-update`'s.
C3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
C4. **No JVM:** the `java.exe` count is 0 (a killed dev server leaves two `java.exe` holding the jar); `tail` 0.
C5. **The baseline log** copied before the boot rotates it, sizes equal, its `[Rpg] Build:` line quoted.
C6. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-seventh-update`, with file and copy counts; his profile file's SHA-256, its
    `schemaVersion` (6) and `lifetimeXp`, and his builds file's `schemaVersion` (4 before), read again after. **This backup
    is the only way back to update 6's jar** (WHAT THE RUN LEAVES MOVED). Record whether `friends.json` exists before (it
    should not).
C7. **The world's saved difficulty, time and weather, before and after.** The world's own saved difficulty wins over
    `server.properties` (it read PEACEFUL once and voided two runs); read it and, if it is peaceful, set it before the run.
    The setup sets difficulty normal, night and clear, and the snapshot puts each back. **The `fall_damage` gamerule before
    and after** (the setup sets it false: the belt under every dismount). **`mobGriefing` in the overworld (the pad's
    dimension), before and after, READ and recorded, not set:** no row needs a value. TB2's count is by a `damage` command
    on the body, which no gamerule gates (INFERRED: `damage` is not a mob's griefing); no row places or breaks a block by a
    mob.
    **THE DAYLIGHT CYCLE: the overworld's `advance_time` gamerule, before and after, READ and recorded, as GATE-sixth-update
    carried it** (its C7 reading, `advance_time = 0b`, was taken from the world's saved rules in C6's backup). **The rows
    need `advance_time = 0b` (false)**: the setup's `time set 18000` must hold for the whole run. The scenario does NOT set it
    (G7 amendment 1, A4): `SelfTestSnapshot` saves and restores `spawn_mobs`, `spawn_phantoms`, `keep_inventory`,
    `immediate_respawn` and `fall_damage` and no other rule (READ), so a `gamerule advance_time false` in the setup would
    leave the world moved; no earlier scenario sets it. **If it reads `1b`, STOP before Ben's command, and the seat rules
    it.** What a boot with time advancing would show: the waits sum to 6945 ticks from 18000, plus his answer time t (0 to
    800) inside BH8; sunrise near day time 23000 (INFERRED, not read) comes about 5000 ticks in, which is inside MK1 (its
    rows' clock runs 4910 to 5267) when he answers at once, and as early as TB2 (3994 to 4347) at the full 800. From there on
    every staged zombie under the open sky burns (gate-rows: a NoAI zombie burns at noon): vanilla's fire on it is rerouted
    into its custom HP (`VanillaDamagePolicy`: FIRE and FIRE_TICK are REROUTE), so a body's probed health no longer reads its
    staged figure and a body can die before its row reads it; every row from MK1 (or TB2) to ST2 would be VOID.
C8. **THE CONTENT IS MADE THE JAR'S: the boot command is `./scripts/dev-server.sh --refresh-content`.** READ, the script:
    it deletes `run/plugins/Rpg/content` only, so the plugin copies every content file fresh from the jar; players, config
    and the world are kept. **WHAT A BOOT WITHOUT IT WOULD PRINT, from a data folder that still holds this stack's old files**
    (`saveResource` never overwrites one):
    - **the old `weapons/blaze_lantern.yml` and `weapons/bone_whistle.yml`** (the long descriptions, the built-in ridden
      fireball): `Skipping malformed weapon 'blaze_lantern.yml': …` and `… 'bone_whistle.yml': …` (#668's PR names the
      hazard; READ, `WeaponLoader`), and the main line's weapons read fewer than 45;
    - **the old `weapons/mini_golem_seeds.yml`**: loads with its old long description (SL1's dump would read it);
    - **the old `enchants/fast_and_fungal.yml`**: it loads, so the main line reads **64 enchants**, not 63, and RG1's
      `candidate 0 fast_and_fungal` is accepted instead of `Unknown enchant: fast_and_fungal`;
    - **the old `weapons/blast_fungus.yml`**: 55 a blast and 140 ticks (RG1 reads `sent=55.000` and `base=140`);
    - **the old `abilities/shatter_step.yml` filed as fire**: BS2's Water Mage picker offers no Shatter Step, and its
      footer reads `"Fire Mage Active" [red]`;
    - **the old `loot/world/drops.yml`**: 16 rules, not 18 (no `mob_death:bee`, no `mob_death:enderman`).
    **Any of those on THIS boot is a stale folder, not a defect: STOP, re-run with `--refresh-content`.**
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed
    jar's mtime NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read**; his first `joined the game` time beside it.
C12. **His level, class, element, fragments, Aspects, enchant levels, XP and every gear score are the scenario's, never
    asked of him.** Every row stages its own level (1) and its own build cells by the Build screen; the snapshot puts his
    own back. **His stored builds can block an aspect pick** (an aspect held in the other aspect slot is not offered, READ,
    `BuildRules.choicesFrom`): BS1's first `dump: menu` records his Build screen as found, so a missed pick can be told from
    a defect.
C13. Ben types the one command.
C14. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the
    feeder stopped and counted (step 9a). His profile, builds and the world read again against the backup; every field that
    moved is named. **EXPECTED TO MOVE, named, not findings:** `lastSeenEpochMillis`, `mana`, `health`, his builds file's
    schema 4 to 5, `friends.json` created with his name; his food level, exhaustion and vanilla statistics.
C15. **THE WHOLE-RUN CLAUSE, read from the log after `/stop`, over every line from `SELFTEST seventh-update setup START` to
    the run's last line:**
    - **0** lines matching `LOOP stopped name=.* dead=false`;
    - **0** lines beginning `REGEN untracked player=`; **0** beginning `REGEN unpaid player=`;
    - **0** lines beginning `SUMMON end-failed`, `SUMMON step-failed` or `SUMMON start-failed` (`SummonEnd`, READ:
      `SUMMON end-failed body=<u> cause=<t> step=<name> error=<e>`, `SUMMON step-failed body=<u> error=<e>`,
      `SUMMON start-failed body=<u> step=<first-lure|first-bee> error=<e>`);
    - **0** lines containing `LEVITATE end-failed`, `LEVITATE start-failed` or `EYE unpaid`.
    - **THE POSITIVE CONTROL for the search:** the same search, run for `SELFTEST seventh-update ` and `START`, must find
      exactly 31 lines (the setup and the 30 rows); and run for `SUMMON spawn `, it must find at least the 8 bees and the
      hive of BH8. A search that finds fewer is blind, and the absences are VOID.

## PART A — THE DEV BOOT, NOBODY ONLINE. IF ANY R0 FAILS, STOP

- **R0c:** `[Rpg] Build: <sha>`, `gate/seventh-update`'s head, shortened, and the tree it was built from named. Not
  `-dirty`, not `unknown`. **Not predictable before the commit that carries this line; read against C2.**
- **R0d, THE JAR'S BYTES** (`unzip -p` of the DEPLOYED jar, piped to `sha256sum`, beside the built file), **PREDICTED EQUAL**
  in each pair: `selftest/GATE-seventh-update.yml`; and, beside `core/target/classes` or `paper/target/classes`, one class
  for each the seat named:
  `io/github/butterflysmp/rpg/core/ability/Decoys.class` (#667),
  `io/github/butterflysmp/rpg/core/summon/SummonHive.class` (#680; it holds `endCause`, the member only bg's amendment has),
  `io/github/butterflysmp/rpg/core/summon/SummonEnd.class` (bd's amendment),
  `io/github/butterflysmp/rpg/core/summon/SummonTrain.class` (#677),
  `io/github/butterflysmp/rpg/core/friend/Friendship.class` (#656),
  `io/github/butterflysmp/rpg/core/enchant/SmeltingTouch.class` (#657),
  `io/github/butterflysmp/rpg/core/waypoint/ReadyCheck.class` (the Eye's ready check, #663),
  `io/github/butterflysmp/rpg/core/combat/OrbitRing.class` (Inferno, #671), and
  `io/github/butterflysmp/rpg/core/party/PartyGlow.class` (#665). **The class paths are READ from the source tree's package
  lines at this head; a path the jar does not hold is an R0 failure, not a renamed class.**
- **R0e, THE CONTENT LINES, ON A DEV BOOT.** Each line below, `[Rpg] ` and the timestamp stripped, **EQUAL** to what the boot
  prints, each once. The PACK line by `GateSeventhUpdateNumbersTest.r0_thePackLine`; the next ten by the dev-on walk
  (`GateSecondUpdateNumbersTest.devOnLoadedLines`), run by `GateSeventhUpdateNumbersTest.r0_theDevLoadedLines_atThisHead`;
  the durability, repair and world-drop lines by the shipped loaders, `r0_theDurabilityRepairAndWorldDropLines`. Copied
  from the executed output, not retyped:
  `PACK file=pack/rpg-pack.zip sha1=66ad5c7350423898a116248d98333e78a4ff758a bytes=32864`
  `Loaded 5 summon(s)`
  `Loaded 8 ammo type(s) covering 23 item(s)`
  `Loaded enchant candidates: 3 at 40.00% (truly 40.000%), 2 at 70.00% (truly 42.000%), 1 at 100.00% (truly 18.000%)`
  `Loaded loot 'cascade': default exotic 1.00% (truly 1.000%), legendary 3.00% (truly 2.970%), epic 8.00% (truly 7.682%), rare 12.00% (truly 10.602%), uncommon 20.00% (truly 15.549%), common 40.00% (truly 24.879%), nothing truly 37.318%; 2 sources [dragon_fight, dev_example_not_a_drop]`
  `Loaded fight 'dragon': border 48.0, mage ring 12.0, v_fast 3.80, v_slow 0.60, e_kill 1.00, 10 crystals every 240 ticks, a strike every 40 ticks from 20.0, the Mage lands 16.0 to 36.0 blocks from C; ring dust (170,0,255) size 1.60 every 1.00 blocks at [0.2, 1.7, 3.2, 4.7, 6.2, 7.7], row shift 0.25, turn 1.00/s alternating, every 4 ticks; mage 'dark_mage' refused item.shield.block, landing lightning on; crystals at 40.0, 12.0 up, lit block.beacon.power_select; participants within 128.0; arena at (0, 0) floor y 64, disc 56 x 3, 10 pillars 3 wide on 40.0 to +12, time 18000, entry (0.0, 0.0), environment end, all down 5 s; dragon 'ender_dragon' Mages below [0.8, 0.6, 0.4, 0.2], win return 200 ticks, bar purple, bite 80.0, wing 40.0, breath 30.0/s, one contact hit per 20 ticks; revive within 1.50 blocks for 3 s at 0.50 of max, no limit, label '{player} is down: sneak on them for {seconds} seconds to revive'; waves from first_slow_close at GS 350: 5 groups [scouts 2/5, bells 2/4, wall 4/4, riders 2/5, host 5/7] (counting/all), the next at 0.25 left, at most 24 alive, 40 ticks apart, within 40.0 blocks; fodder enderman, 1 every 100 ticks, at most 12 alive; hunt every 20 ticks holding 88.0 blocks, staged members at their last stage; reward from 'dragon_fight'`
  `Loaded world damage: void takes 0.10 of a player's maximum health per void tick, defence bypassed; mobs unchanged`
  `Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in hand`
  `Loaded spear charge: one full-bar jab at 6.00 blocks a second of closing speed, never more than 3.00 jabs; one jab on a part of a multi-part body`
  `Loaded smithing: 10 upgrades [diamond_sword + netherite_upgrade_smithing_template + netherite_ingot -> netherite_sword, diamond_spear + netherite_upgrade_smithing_template + netherite_ingot -> netherite_spear, diamond_pickaxe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_pickaxe, diamond_axe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_axe, diamond_shovel + netherite_upgrade_smithing_template + netherite_ingot -> netherite_shovel, diamond_hoe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_hoe, diamond_helmet + netherite_upgrade_smithing_template + netherite_ingot -> netherite_helmet, diamond_chestplate + netherite_upgrade_smithing_template + netherite_ingot -> netherite_chestplate, diamond_leggings + netherite_upgrade_smithing_template + netherite_ingot -> netherite_leggings, diamond_boots + netherite_upgrade_smithing_template + netherite_ingot -> netherite_boots]`
  `Loaded 34 abilities, 80 visuals, 5 statuses, 7 elements, 63 enchants, 24 pools, 9 fragments, 7 aspects, 45 weapons, 2 shields, 37 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`
  `Loaded durability: common 596 uncommon 988 rare 1365 epic 2051 legendary 3862 exotic 5680`
  `Loaded repair: 9 families, 6 items, 24 materials`
  `Loaded world drops 'drops': 18 rules for 18 sources [barter, chest:bastion_bridge, chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure, chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply, chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:bee, mob_death:blaze, mob_death:enderman, mob_death:piglin_brute, mob_death:skeleton]`
  What the seat named, in them, against update 6's gate (`Loaded 32 abilities, 76 visuals, … 54 enchants, … 6 aspects, 44
  weapons`): **63 enchants** (nine more: `fragmentation` #655, `smelting_touch` #657, `mark` #669, `arcane_battery` #672,
  `mana_siphon` #674, `fireball` #675, `blaze_train` #677, `swarm` #682, `territorial` #683; `rapid_growth` #676 in
  `fast_and_fungal`'s place); **34 abilities** (`inferno` #671, `levitate` #667); **80 visuals** (Inferno's two, Levitate's
  two); **7 aspects** (`time_bomb` #670); **45 weapons** (`beehive` #680); **5 summons** (`beehive_hive` #680); **18 world
  drop rules** (`mob_death:enderman` for the Eye #662, `mob_death:bee` for the Beehive #680); the fight line's GS 350 (#659),
  landing clause (#660) and hunt clause (#653). **The PACK line is unchanged** from update 6's (no piece of this stack
  changed the pack; EXECUTED equal). **0 `Skipping malformed` lines.**
  **And four lines the walk does not print, READ from the code that writes them:** `Loaded 1 key item(s) [eye_of_enderman]`
  (`KeyItemLoader`; `KeyItemLoaderTest`); `Smelting Touch: <n> smelting inputs read, <c> named twice (the first kept)`
  (`RpgPlugin`, REPORTED: the count is the server's recipe book); `Friends: loaded 0 friendships, 0 waiting requests, <k>
  known names` (`FriendService`; 0 and 0 because the file does not exist yet); `Friend command /friend registered as <labels>`
  (`RpgPlugin`), whose labels must include `f`.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 1002 scenarios across 103 gates [melee-cell, …,
  sixth-update, seventh-update]`: 972 across 102 before it, plus this gate's 30 rows (its setup is not a scenario;
  `GateSeventhUpdateNumbersTest.r0_theSelftestCount`, EXECUTED).
- **R0g, THE PACK:** `[Rpg] ` then the PACK line above; `[Rpg] PACK server=none required=false hash=absent`.
- **R0i, NAMED ABSENCES, before his join:** **0** lines matching `WARN]|Refusing|Skipping|SEVERE`; **0** `[Rpg]` WARN; **0**
  stack traces naming our package; **0** `SUMMON`, `LEVITATE`, `TIMEBOMB`, `INFERNO`, `EYE`, `FRAGMENT` lines. **Named, with
  their words (READ), the warnings this stack adds that a clean boot must not print:** `Key item '<id>.yml' opens fight
  '<f>', which is not loaded: …`, `No key item found under <dir>; the Eye of Enderman does not exist on this server.`,
  `Skipping key item '<file>': …` (`KeyItemLoader`). **The search's positive control:** the line `Refusing scorch.yml
  'share': it must be a finite number above 0, was -1; using the default 0.3 instead.` (EXECUTED at update 6 by
  `GateSixthUpdateNumbersTest.r0_theRefusingSearchsControl`, which still runs), pasted into a scratch file, must read 1 hit
  before the boot's 0 is read. **The absences otherwise are a prediction no test executes.**
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT**: every command of the table below, in its order,
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (171 console lines between the
  brackets, 173 in all). **PREDICTED:** 2 `[Server]` lines; **exactly 1 parse reply** after `Done`, the control's (`Expected
  double`); **0** of our rows a parse error (their replies REPORTED: each of ours that needs a player answers `Players only.`
  or its like). **A parse error on any form is an R0 failure: STOP.**
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (170), AND HOW EACH IS CHECKED

`GateSeventhUpdateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the count and every row. A row
marked **NEW TO ANY BOOT** is sent by no other scenario file at this head (by exact text).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `build` | `build` (ours; from the console its reply is REPORTED, never a parse error) |
| 2 | `damage @e[type=minecraft:bee,distance=..8,limit=1,sort=nearest] 40 minecraft:starve` | `execute if entity @s run damage @e[type=minecraft:bee,distance=..8,limit=1,sort=nearest] 40 minecraft:starve` — **NEW TO ANY BOOT** |
| 3 | `damage @e[type=minecraft:mannequin,tag=rpg_decoy_body,distance=..4,limit=1,sort=nearest] 30 minecraft:mob_attack by @e[tag=h2,distance=..16,limit=1]` | `execute if entity @s run damage @e[type=minecraft:mannequin,tag=rpg_decoy_body,distance=..4,limit=1,sort=nearest] 30 minecraft:mob_attack by @e[tag=h2,distance=..16,limit=1]` — **NEW TO ANY BOOT** |
| 4 | `damage @e[type=minecraft:pig,tag=rpg_summon_hive,distance=..8,limit=1,sort=nearest] 40 minecraft:fall` | `execute if entity @s run damage @e[type=minecraft:pig,tag=rpg_summon_hive,distance=..8,limit=1,sort=nearest] 40 minecraft:fall` — **NEW TO ANY BOOT** |
| 5 | `damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 10 minecraft:fall` | `execute if entity @s run damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 10 minecraft:fall` — **NEW TO ANY BOOT** |
| 6 | `data get entity @s active_effects` | `execute if entity @s run data get entity @s active_effects` — **NEW TO ANY BOOT** |
| 7 | `effect clear @s minecraft:night_vision` | `execute if entity @s run effect clear @s minecraft:night_vision` — **NEW TO ANY BOOT** |
| 8 | `effect give @s minecraft:night_vision 60 0 true` | `execute if entity @s run effect give @s minecraft:night_vision 60 0 true` — **NEW TO ANY BOOT** |
| 9 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 10 | `execute align xz positioned ~0.5 ~ ~2.5 run tp @e[tag=v2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~2.5 run tp @e[tag=v2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 11 | `execute align xz positioned ~0.5 ~ ~4.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~4.5 run tp @s ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 12 | `execute align xz positioned ~0.5 ~ ~4.5 run tp @s ~ ~ ~ 180 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~4.5 run tp @s ~ ~ ~ 180 0` — **NEW TO ANY BOOT** |
| 13 | `execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=h2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=h2,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 14 | `execute align xz positioned ~11.5 ~ ~0.5 run tp @e[tag=rz,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~11.5 ~ ~0.5 run tp @e[tag=rz,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 15 | `execute align xz positioned ~12.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~12.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 16 | `execute align xz positioned ~13.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~13.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` — **NEW TO ANY BOOT** |
| 17 | `execute align xz positioned ~14.5 ~ ~-1.5 run tp @e[tag=nb7,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~14.5 ~ ~-1.5 run tp @e[tag=nb7,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 18 | `execute align xz positioned ~14.5 ~ ~-1.5 run tp @e[tag=v5,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~14.5 ~ ~-1.5 run tp @e[tag=v5,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 19 | `execute align xz positioned ~14.5 ~ ~4.5 run tp @e[tag=zf,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~14.5 ~ ~4.5 run tp @e[tag=zf,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 20 | `execute align xz positioned ~2.0 ~ ~0.5 run tp @e[tag=ia,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.0 ~ ~0.5 run tp @e[tag=ia,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 21 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=t3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=t3,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 22 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=v1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=v1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 23 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:blaze,distance=..16,limit=1,sort=nearest] ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[type=minecraft:blaze,distance=..16,limit=1,sort=nearest] ~ ~ ~ -90 0` |
| 24 | `execute align xz positioned ~20.5 ~ ~-2.5 run tp @e[tag=to,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~20.5 ~ ~-2.5 run tp @e[tag=to,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 25 | `execute align xz positioned ~20.5 ~ ~0.5 run tp @e[tag=lz1,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~20.5 ~ ~0.5 run tp @e[tag=lz1,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 26 | `execute align xz positioned ~20.5 ~ ~1.5 run tp @e[tag=tt,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~20.5 ~ ~1.5 run tp @e[tag=tt,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 27 | `execute align xz positioned ~23.5 ~ ~0.5 run tp @e[tag=r23,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~23.5 ~ ~0.5 run tp @e[tag=r23,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 28 | `execute align xz positioned ~25.5 ~ ~0.5 run tp @e[tag=fa,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~25.5 ~ ~0.5 run tp @e[tag=fa,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 29 | `execute align xz positioned ~25.5 ~ ~0.5 run tp @e[tag=r25,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~25.5 ~ ~0.5 run tp @e[tag=r25,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 30 | `execute align xz positioned ~26.5 ~ ~0.5 run tp @e[tag=lz2,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~26.5 ~ ~0.5 run tp @e[tag=lz2,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 31 | `execute align xz positioned ~4.5 ~ ~-3.5 run tp @e[tag=v4,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4.5 ~ ~-3.5 run tp @e[tag=v4,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 32 | `execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=c1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=c1,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 33 | `execute align xz positioned ~4.7 ~ ~0.5 run tp @e[tag=ib,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4.7 ~ ~0.5 run tp @e[tag=ib,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 34 | `execute align xz positioned ~6.5 ~ ~-1.5 run tp @e[tag=fgd,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~-1.5 run tp @e[tag=fgd,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 35 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=fga,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=fga,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 36 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=m1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=m1,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 37 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=t3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=t3,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 38 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=zn,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=zn,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 39 | `execute align xz positioned ~6.5 ~ ~2.5 run tp @e[tag=fgb,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~2.5 run tp @e[tag=fgb,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 40 | `execute align xz positioned ~6.5 ~ ~4.5 run tp @e[tag=fgc,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~4.5 run tp @e[tag=fgc,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 41 | `execute align xz positioned ~7.5 ~ ~0.5 run tp @e[tag=ic,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~7.5 ~ ~0.5 run tp @e[tag=ic,distance=..16,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 42 | `execute align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=lz,distance=..32,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~8.5 ~ ~0.5 run tp @e[tag=lz,distance=..32,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 43 | `execute positioned ~-1 ~-1 ~-3 run kill @e[type=minecraft:item,dx=10,dy=4,dz=6]` | `execute if entity @s run execute positioned ~-1 ~-1 ~-3 run kill @e[type=minecraft:item,dx=10,dy=4,dz=6]` |
| 44 | `f list` | `f list` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 45 | `fill ~5 ~ ~-1 ~7 ~2 ~-1 minecraft:air` | `execute if entity @s run fill ~5 ~ ~-1 ~7 ~2 ~-1 minecraft:air` — **NEW TO ANY BOOT** |
| 46 | `fill ~5 ~ ~-1 ~7 ~2 ~-1 minecraft:stone` | `execute if entity @s run fill ~5 ~ ~-1 ~7 ~2 ~-1 minecraft:stone` — **NEW TO ANY BOOT** |
| 47 | `friend add NoSuchPlayerG7xq` | `friend add NoSuchPlayerG7xq` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 48 | `friend list` | `friend list` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 49 | `gamerule fall_damage false` | `execute if entity @s run gamerule fall_damage false` |
| 50 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 51 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 52 | `item replace entity @s armor.chest from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.chest from entity @s weapon.mainhand` |
| 53 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 54 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 55 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 56 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 57 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 58 | `item replace entity @s weapon.offhand from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s weapon.offhand from entity @s weapon.mainhand` |
| 59 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 60 | `kill @e[tag=c1,distance=..16]` | `execute if entity @s run kill @e[tag=c1,distance=..16]` — **NEW TO ANY BOOT** |
| 61 | `kill @e[tag=fa,distance=..48]` | `execute if entity @s run kill @e[tag=fa,distance=..48]` — **NEW TO ANY BOOT** |
| 62 | `kill @e[tag=fga,distance=..16]` | `execute if entity @s run kill @e[tag=fga,distance=..16]` — **NEW TO ANY BOOT** |
| 63 | `kill @e[tag=fgb,distance=..16]` | `execute if entity @s run kill @e[tag=fgb,distance=..16]` — **NEW TO ANY BOOT** |
| 64 | `kill @e[tag=fgc,distance=..16]` | `execute if entity @s run kill @e[tag=fgc,distance=..16]` — **NEW TO ANY BOOT** |
| 65 | `kill @e[tag=fgd,distance=..16]` | `execute if entity @s run kill @e[tag=fgd,distance=..16]` — **NEW TO ANY BOOT** |
| 66 | `kill @e[tag=h2,distance=..16]` | `execute if entity @s run kill @e[tag=h2,distance=..16]` — **NEW TO ANY BOOT** |
| 67 | `kill @e[tag=ia,distance=..16]` | `execute if entity @s run kill @e[tag=ia,distance=..16]` — **NEW TO ANY BOOT** |
| 68 | `kill @e[tag=ib,distance=..16]` | `execute if entity @s run kill @e[tag=ib,distance=..16]` — **NEW TO ANY BOOT** |
| 69 | `kill @e[tag=ic,distance=..16]` | `execute if entity @s run kill @e[tag=ic,distance=..16]` — **NEW TO ANY BOOT** |
| 70 | `kill @e[tag=lz,distance=..48]` | `execute if entity @s run kill @e[tag=lz,distance=..48]` — **NEW TO ANY BOOT** |
| 71 | `kill @e[tag=lz1,distance=..48]` | `execute if entity @s run kill @e[tag=lz1,distance=..48]` — **NEW TO ANY BOOT** |
| 72 | `kill @e[tag=lz2,distance=..48]` | `execute if entity @s run kill @e[tag=lz2,distance=..48]` — **NEW TO ANY BOOT** |
| 73 | `kill @e[tag=m1,distance=..16]` | `execute if entity @s run kill @e[tag=m1,distance=..16]` |
| 74 | `kill @e[tag=nb7,distance=..48]` | `execute if entity @s run kill @e[tag=nb7,distance=..48]` — **NEW TO ANY BOOT** |
| 75 | `kill @e[tag=r23,distance=..48]` | `execute if entity @s run kill @e[tag=r23,distance=..48]` — **NEW TO ANY BOOT** |
| 76 | `kill @e[tag=r25,distance=..48]` | `execute if entity @s run kill @e[tag=r25,distance=..48]` — **NEW TO ANY BOOT** |
| 77 | `kill @e[tag=rz,distance=..16]` | `execute if entity @s run kill @e[tag=rz,distance=..16]` — **NEW TO ANY BOOT** |
| 78 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 79 | `kill @e[tag=t3,distance=..16]` | `execute if entity @s run kill @e[tag=t3,distance=..16]` |
| 80 | `kill @e[tag=t3,distance=..48]` | `execute if entity @s run kill @e[tag=t3,distance=..48]` — **NEW TO ANY BOOT** |
| 81 | `kill @e[tag=to,distance=..64]` | `execute if entity @s run kill @e[tag=to,distance=..64]` — **NEW TO ANY BOOT** |
| 82 | `kill @e[tag=tt,distance=..64]` | `execute if entity @s run kill @e[tag=tt,distance=..64]` — **NEW TO ANY BOOT** |
| 83 | `kill @e[tag=v1,distance=..16]` | `execute if entity @s run kill @e[tag=v1,distance=..16]` |
| 84 | `kill @e[tag=v2,distance=..16]` | `execute if entity @s run kill @e[tag=v2,distance=..16]` |
| 85 | `kill @e[tag=v4,distance=..48]` | `execute if entity @s run kill @e[tag=v4,distance=..48]` |
| 86 | `kill @e[tag=v5,distance=..48]` | `execute if entity @s run kill @e[tag=v5,distance=..48]` — **NEW TO ANY BOOT** |
| 87 | `kill @e[tag=zf,distance=..48]` | `execute if entity @s run kill @e[tag=zf,distance=..48]` — **NEW TO ANY BOOT** |
| 88 | `kill @e[tag=zn,distance=..48]` | `execute if entity @s run kill @e[tag=zn,distance=..48]` — **NEW TO ANY BOOT** |
| 89 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 90 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 91 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 92 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 93 | `p leave` | `p leave` (ours; from the console its reply is REPORTED, never a parse error) |
| 94 | `rotate @s -90 0` | `execute if entity @s run rotate @s -90 0` |
| 95 | `rpg critchance -1` | `rpg critchance -1` (ours; from the console its reply is REPORTED, never a parse error) |
| 96 | `rpg enchant active 0 0` | `rpg enchant active 0 0` (ours; from the console its reply is REPORTED, never a parse error) |
| 97 | `rpg enchant active 0 1` | `rpg enchant active 0 1` (ours; from the console its reply is REPORTED, never a parse error) |
| 98 | `rpg enchant active 1 0` | `rpg enchant active 1 0` (ours; from the console its reply is REPORTED, never a parse error) |
| 99 | `rpg enchant active 2 0` | `rpg enchant active 2 0` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 100 | `rpg enchant active 3 0` | `rpg enchant active 3 0` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 101 | `rpg enchant candidate 0 arcane_battery` | `rpg enchant candidate 0 arcane_battery` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 102 | `rpg enchant candidate 0 blaze_train` | `rpg enchant candidate 0 blaze_train` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 103 | `rpg enchant candidate 0 chronos` | `rpg enchant candidate 0 chronos` (ours; from the console its reply is REPORTED, never a parse error) |
| 104 | `rpg enchant candidate 0 fast_and_fungal` | `rpg enchant candidate 0 fast_and_fungal` (ours; from the console its reply is REPORTED, never a parse error) |
| 105 | `rpg enchant candidate 0 fireball` | `rpg enchant candidate 0 fireball` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 106 | `rpg enchant candidate 0 fragmentation` | `rpg enchant candidate 0 fragmentation` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 107 | `rpg enchant candidate 0 mana_siphon` | `rpg enchant candidate 0 mana_siphon` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 108 | `rpg enchant candidate 0 rapid_growth` | `rpg enchant candidate 0 rapid_growth` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 109 | `rpg enchant candidate 0 smelting_touch` | `rpg enchant candidate 0 smelting_touch` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 110 | `rpg enchant candidate 0 swarm` | `rpg enchant candidate 0 swarm` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 111 | `rpg enchant candidate 0 territorial` | `rpg enchant candidate 0 territorial` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 112 | `rpg enchant candidate 1 mana_burn` | `rpg enchant candidate 1 mana_burn` (ours; from the console its reply is REPORTED, never a parse error) |
| 113 | `rpg enchant candidate 2 empower` | `rpg enchant candidate 2 empower` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 114 | `rpg enchant candidate 3 mark` | `rpg enchant candidate 3 mark` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 115 | `rpg enchant clear` | `rpg enchant clear` (ours; from the console its reply is REPORTED, never a parse error) |
| 116 | `rpg enchant level 0 0 1` | `rpg enchant level 0 0 1` (ours; from the console its reply is REPORTED, never a parse error) |
| 117 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3` (ours; from the console its reply is REPORTED, never a parse error) |
| 118 | `rpg enchant level 0 1 3` | `rpg enchant level 0 1 3` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 119 | `rpg enchant level 1 0 3` | `rpg enchant level 1 0 3` (ours; from the console its reply is REPORTED, never a parse error) |
| 120 | `rpg enchant level 2 0 3` | `rpg enchant level 2 0 3` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 121 | `rpg enchant level 3 0 3` | `rpg enchant level 3 0 3` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 122 | `rpg enchant pool` | `rpg enchant pool` (ours; from the console its reply is REPORTED, never a parse error) |
| 123 | `rpg enchant show` | `rpg enchant show` (ours; from the console its reply is REPORTED, never a parse error) |
| 124 | `rpg gearscore set 100` | `rpg gearscore set 100` (ours; from the console its reply is REPORTED, never a parse error) |
| 125 | `rpg gearscore set 150` | `rpg gearscore set 150` (ours; from the console its reply is REPORTED, never a parse error) |
| 126 | `rpg give beehive` | `rpg give beehive` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 127 | `rpg give blast_fungus` | `rpg give blast_fungus` (ours; from the console its reply is REPORTED, never a parse error) |
| 128 | `rpg give blaze_lantern` | `rpg give blaze_lantern` (ours; from the console its reply is REPORTED, never a parse error) |
| 129 | `rpg give bone_whistle` | `rpg give bone_whistle` (ours; from the console its reply is REPORTED, never a parse error) |
| 130 | `rpg give crystal_shard_staff` | `rpg give crystal_shard_staff` (ours; from the console its reply is REPORTED, never a parse error) |
| 131 | `rpg give eye_of_enderman` | `rpg give eye_of_enderman` (ours; from the console its reply is REPORTED, never a parse error) — **NEW TO ANY BOOT** |
| 132 | `rpg give flint_staff` | `rpg give flint_staff` (ours; from the console its reply is REPORTED, never a parse error) |
| 133 | `rpg give iron_chestplate` | `rpg give iron_chestplate` (ours; from the console its reply is REPORTED, never a parse error) |
| 134 | `rpg give iron_pickaxe` | `rpg give iron_pickaxe` (ours; from the console its reply is REPORTED, never a parse error) |
| 135 | `rpg give mini_golem_seeds` | `rpg give mini_golem_seeds` (ours; from the console its reply is REPORTED, never a parse error) |
| 136 | `rpg mana refill` | `rpg mana refill` (ours; from the console its reply is REPORTED, never a parse error) |
| 137 | `rpg maxsummons reset` | `rpg maxsummons reset` (ours; from the console its reply is REPORTED, never a parse error) |
| 138 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels` (ours; from the console its reply is REPORTED, never a parse error) |
| 139 | `setblock ~2 ~ ~0 minecraft:andesite` | `execute if entity @s run setblock ~2 ~ ~0 minecraft:andesite` — **NEW TO ANY BOOT** |
| 140 | `setblock ~2 ~ ~0 minecraft:iron_ore` | `execute if entity @s run setblock ~2 ~ ~0 minecraft:iron_ore` — **NEW TO ANY BOOT** |
| 141 | `summon zombie ~0 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~0 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 142 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["h2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:30.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["h2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:30.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 143 | `summon zombie ~11 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rz","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~11 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rz","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 144 | `summon zombie ~14 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["nb7","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~14 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["nb7","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 145 | `summon zombie ~14 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v5","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~14 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v5","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 146 | `summon zombie ~14 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["zf","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~14 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["zf","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 147 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["ia","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["ia","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 148 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["t3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["t3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 149 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 150 | `summon zombie ~20 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["to","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~20 ~ ~-3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["to","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 151 | `summon zombie ~20 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["lz1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~20 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["lz1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 152 | `summon zombie ~20 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tt","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~20 ~ ~1 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tt","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 153 | `summon zombie ~23 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r23","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~23 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r23","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 154 | `summon zombie ~25 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["fa","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~25 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["fa","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 155 | `summon zombie ~25 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r25","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~25 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["r25","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 156 | `summon zombie ~26 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["lz2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~26 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["lz2","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 157 | `summon zombie ~4 ~ ~-4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~4 ~ ~-4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v4","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 158 | `summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["c1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 159 | `summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["ib","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["ib","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 160 | `summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["fgd","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~-2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["fgd","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 161 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["fga","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["fga","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 162 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["m1","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 163 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["t3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["t3","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` |
| 164 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["zn","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["zn","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 165 | `summon zombie ~6 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["fgb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~2 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["fgb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 166 | `summon zombie ~6 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["fgc","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["fgc","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 167 | `summon zombie ~7 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["ic","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~7 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["ic","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 168 | `summon zombie ~8 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["lz","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~8 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["lz","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 169 | `time set 18000` | `execute if entity @s run time set 18000` |
| 170 | `weather clear` | `execute if entity @s run weather clear` |
<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

**The pad and the box (READ, `SelfTestPadShape`):** the interior is x -2 to 45 east and z -13 to 13 south of F, a barrier
rim one block outside it from the floor to 4 up; the setup's `preflight: "-2 -13 45 13"` is the same box, 48 x 27. F is the
pad's middle block, every row re-aligned to its centre facing east. "(dx, dz)" is the block dx east and dz south of F, the
body at its centre. **Every stand, body and block below is inside the box: yes, each.** The scenario's own summons and tps
are these cell for cell (`ScenarioLint`'s GROUND rule checks every summon against the box and the interior, and the lint is
clean: `GateSeventhUpdateCommandTest.lintClean_andTheSetupIsNightClearNormalTraced_fallDamageOff`).

| row | his stands | bodies (NoAI unless "lure") | blocks | acting radii, against each body | inside |
|---|---|---|---|---|---|
| BH8 | F; then (0, 4) facing north | none | none | lure 24 and guard 12 around the hive at F: no body | yes |
| BH1 | (12, 0); F; (13, 0); (0, 4) | lz1 lure (20, 0); lz2 lure (26, 0); v4 (4, -4); v5 (14, -2) | none | lure 24 from F: lz1 20 in, lz2 26 out, v4 5.7 in, v5 14.1 in (so the first lure line reads `mobs=3`); guard 12: v4 in, v5 out (14.1), lz1 out; Sting reach 32 from him at (0, 4): v5 15.2 in | yes |
| BH7 | F | nb7 (14, -2) | none | guard 12: nb7 out (14.1); lure 24: nb7 in | yes |
| BH9 | F | none | none | lure, guard: no body | yes |
| LV1 | F | lz lure (8, 0); r23 (23, 0); r25 (25, 0) | none | Levitate's lure 24 from the body at F: lz in, r23 in, r25 out (so `mobs=2`) | yes |
| LV3 | F | t3 (2, 0) | none | the Flint Staff's bolt flies east over an empty pad (t3 is summoned after it) | yes |
| LV4 | F | none | none | the wolf: no mob to fight | yes |
| TB1 | F | v1 (2, 0); v2 (0, 2); c1 (4, 0) | none | Time Bomb's 3.0, a CUBE from the body at F (READ, `PaperCombatWorld.combatantsNear`: a box, no sphere): v1 in, v2 in, c1 out (its box starts at 3.7) | yes |
| TB2 | F | v1 (2, 0); h2 (10, 0), attack 30 | none | 3.0: v1 in, h2 out | yes |
| TB3 | F | v1 (2, 0); t3 (6, 0) | none | 3.0: v1 in, t3 out | yes |
| BC1, BS1 to BS3, SL1, EY1, FR1, MS1 | F | none | none | none | yes |
| SL2, AB1 | F | none | none | the summons: no mob | yes |
| MK1 | F | zn (6, 0); zf (14, 4) | none | the blaze's bolts (range 35), mobs only | yes |
| FB1 | F, mounted at (2, 0) | none | none | none | yes |
| FB2 | F, mounted at (2, 0) | fa (25, 0) | none | the Fireball's aim 24 from his eye, its flight 25.2, its burst a CUBE of 3: fa is hit | yes |
| MB1 | F | m1 (6, 0) | none | the blaze's bolts | yes |
| BT1 | F; mounted at (2, 0); dashed east to about (42, 0) | tt (20, 1); to (20, -3) | none | the train's touch 1.5 from the dash's line z 0.5: tt 1.0 off, in; to 3.0 off, out | yes |
| FG1 | F | fga (6, 0); fgb (6, 2); fgc (6, 4); fgd (6, -2) | stone wall x 5 to 7, y 0 to 2, z -1 (saved, placed, taken down) | Fragmentation's 3 from the impact on fga's near face (x about 6.2): fgb about 2.02 in, fgc about 4.01 out, fgd about 2.02 but behind the wall (needs_sight) | yes |
| IN1 | F | ia 1.5 east; ib 4.2 east; ic 7.0 east (centres) | none | Inferno's ring 6.0 closing to 2.0 around HIS feet (see IN1) | yes |
| RG1 | F | rz (11, 0) | none | six spores on a hexagon of 2.5 around 6.650 east of his eye; the far corner at about 9.15 + the block's 0.5; the burst 2.25 (a box against the body): rz in for the far spore only | yes |
| ST1, ST2 | F | none | one block at (2, 0), y 0 (saved, placed, broken) | none | yes |

**The Blaze Train's dash:** the blaze is put on the floor at (2.5, 0.5) facing east and he is turned east and level before
each click (yaw -90, pitch 0); the dash is 0.5 a tick along his look for 80 ticks (READ, `SummonTrain`: `dash_ticks 80`,
10 blocks a second), 40 blocks, so it ends at about x 42.5, **inside the box by 2.5, with the barrier rim at x 46 as the
wall behind it.** The blaze is on the floor (he is not in the air); a level dash keeps y (velocity y 0 in the dash, READ).
How far it really flies is REPORTED from `probe_ride`, not bound (the PR: "for a boot to read").

## SAFETY — PLANNED DAMAGE TO BEN: 0.000; THE RISKS, AND WHAT KEEPS EACH OFF HIM

**PLANNED: 0.000 over the whole command.** No row deals him damage, and no row needs a hit on him. Every row's planned sum is
0.000, BH8 to ST2.

**The damage commands, all four, none able to select him** (`GateSeventhUpdateCommandTest.safety_everyMobNoAiOrHarmless_noLavaFireLightningOrWater`
asserts these are the only ones):
- `damage @e[type=minecraft:bee,distance=..8,limit=1,sort=nearest] 40 minecraft:starve` (BH7) and
  `damage @e[type=minecraft:pig,tag=rpg_summon_hive,distance=..8,limit=1,sort=nearest] 40 minecraft:fall` (BH7): by type
  (and the hive's tag), with no `by`, so no attacker and no credit (READ, `SummonWorldDamage`: STARVATION and FALL are both
  `Treatment.LANDS`, so a summon's `WORLD_HIT`, priced by `RerouteDamagePrice.of` on the puppeted basis; EXECUTED,
  `bh_theWoundsByCommand_andChronos`).
- `damage @e[type=minecraft:wolf,distance=..8,limit=1,sort=nearest] 10 minecraft:fall` (AB1): the same, on his wolf.
- **WHICH BODY TAKES WHICH TYPE (G7 amendment 1, A1; READ in the 26.3 jar).** `data/minecraft/tags/entity_type/fall_damage_immune.json`
  lists exactly: `copper_golem`, `iron_golem`, `snow_golem`, `shulker`, `allay`, `bat`, `bee`, `blaze`, `cat`, `chicken`,
  `ghast`, `happy_ghast`, `phantom`, `magma_cube`, `ocelot`, `parrot`, `wither`, `breeze`; javap of
  `Entity.isInvulnerableToBase` tests `DamageTypeTags.IS_FALL` (`fall`, `ender_pearl`, `stalagmite`) against
  `EntityTypeTags.FALL_DAMAGE_IMMUNE`, and `DamageTypeTags.IS_FIRE` against `fireImmune()`, and nothing else by type. So a
  FALL on a BEE deals nothing and raises no damage event: the bee is killed by `minecraft:starve`, which the jar maps to
  STARVATION (`CraftEventFactory`: `DamageTypes.STARVE` to `DamageCause.STARVATION`), a type no tag above names.
  `minecraft:pig`, `minecraft:wolf` and `minecraft:mannequin` are not in the tag, so the hive's and the wolf's FALL land
  and the mannequin's `mob_attack` raises its event (then cancelled, above).
- `damage @e[type=minecraft:mannequin,tag=rpg_decoy_body,distance=..4,limit=1,sort=nearest] 30 minecraft:mob_attack by
  @e[tag=h2,distance=..16,limit=1]` (TB2): on the Levitate body's Mannequin by type and tag; its `by` is h2, a NoAI zombie,
  so the credit is a MOB's, never a player's. **Every damage event on the body is cancelled** (READ, `RpgListeners`
  decoy handlers): nothing reaches him, who stands where the body stands.

**THE RISKS, each priced at the pad's worst score (the summons are cast at 150; a pad zombie is overworld GS 100):**
- **h2 (TB2), attack_damage 30, seeded 150 (EXECUTED, `5 x 30 x 100/100 = 150.000`):** NoAI, 10 blocks east: it cannot move
  or swing (NoAI has no goals). **Its failure price on him is 0**: no path makes a NoAI mob attack. It is the only staged
  mob with an attack above 0, and it is killed in its row.
- **The lured zombies lz1, lz2 (BH1) and lz (LV1):** AI, `attack_damage` 0 and `movement_speed` 0, so they cannot reach him
  and a swing prices 5 x 0 = 0 (READ, `MobScaling.attackDamage`). **Where each is when its lure ends:** where it was
  summoned (speed 0). lz1's lure is the hive (it ends at C+600; lz1 is killed at C+22, before); lz2 is never lured (26 out);
  lz's lure is the body (it ends at the cast + 160; lz is read at +40 after and killed). **Price 0, each.**
- **His summons:** a hive deals 0 (the loader refuses a damage key, READ, `SummonDefinition.Hive`); a bee, wolf, blaze or
  golem harms only the MOB side (READ, `MobHostility.harms`, the SUMMON row `victim == Side.MOB`, and `refusedSummonCell`
  refuses SUMMON to PLAYER and SUMMON to SUMMON on every path); their vanilla goals are removed at the spawn; a blaze's bolts,
  fireball and train touch pass through players and summons (`SummonFireball.mayHit`, READ). **Price 0.**
- **His own hits:** Time Bomb's burst skips the caster by id (`EffectApplier.applyToSet`); Inferno's `pulseAdmits` refuses
  the caster and `PvpPath.PULSE` never lands on a player; a Fragmentation shard skips the caster, players and summons
  (`CrystalSplit.struck`); a Blast Fungus spore's burst is `PvpPath.FUSED_BURST`, players spared. **Price 0.**
- **The dash:** he is carried on a grounded blaze inside the box (THE COORDINATE TABLE); fall damage is off for the whole
  run; the sneak dismount at x about 42.5 leaves him at most about 2 up. **Price 0.**

**No lava, no fire block, no lightning and no water** is placed or summoned (asserted by the command test). Every block placed
is saved first (`save_blocks`), asserted by `GateSeventhUpdateCommandTest.everyBlockPlacedIsSavedFirst`.

**WHAT CLEARS EACH STATE AT A ROW'S END AND AT AN ABORT (READ, `SelfTestRun.end`, `SelfTestSnapshot.restore`):**
- **A mount and a dash:** `removeAllOf(CLEAR)` at the run's end and at every row start writes `train-end cause=clear` if he
  is charging or dashing, ejects him (`RIDE dismount reason=removed`), and removes the body. FB1, FB2 and BT1 also dismount
  him by sneak inside the row.
- **Invisibility, jump, speed:** Levitate's own end. **Not ended by an abort** (WHAT THE RUN LEAVES MOVED): its timer ends it
  within 160 ticks.
- **A bar:** Inferno's ring ends at 200 and takes its bar; IN1 waits it out. **Not ended by an abort**: the ring ends itself.
- **A menu:** `SelfTestSnapshot.restore` closes his inventory view. **A party:** the setup's `p leave`; the restore leaves any.
- **Night vision:** cleared in BH8 after the answer; at most 60 s at an abort.

## PART B — THE ROWS (AUTO, SURVIVAL, ON THE PAD, TYPED ALONE)

Every row begins the same way (asserted by `GateSeventhUpdateCommandTest.everyRowStagesItself_fromAClearedCooldown`):
`return`, `wait 2`, `clear_inventory`, the off hand emptied, `clear_state` (every cooldown and every summon), `accessory:
clear`. So every row begins from a cleared cooldown. Each row stages its own level (`rpg playerxp set @s 1 levels`, then 10
ticks); a summon's figures read no level (`class=0 level=0`, READ, `SummonTrace.hit`). Where a row says "a Summoner", it is
staged through the Build screen (`click: "Class"`, `"Summoner"`, `"Element"`, the element, `"Left: "`, `"Levitate"`), because
the `class:` step refuses `summoner` (READ, the lint's CLASS arm: "class takes melee, ranger, mage or none"); the summon rows
cast their weapons under `class: mage`, as update 6's did (a summon reads the WEAPON's class). The names a line prints are
copied from the class and method beside each row. **Lines are read by named fields; a field not named is not bound.**

### BH8 — SWARM III AND THE ASK (#682)

Ben, 2026-12-22: *"It's guaranteed unique enchantment is Swarm - Adds 6/12/18 seconds to the bee hive."*
- **Staging:** a Beehive at 150; `rpg enchant candidate 0 swarm`, `level 0 0 3`, `active 0 0` (a guaranteed enchant is
  listed first, LOCKED at level 0, READ, `EnchantRoll`); `dump: held`; the cast at F; he is put at (0, 4) facing the hive;
  night vision; THE ASK; then the hive's own life.
- **Lines:** `HELD beehive BEE_NEST x1 …` with `Hive Duration: 48s` and the enchant line `+18s Hive Duration`
  (`EnchantEffectLine`, SUMMON_SWARM); `SUMMON spawn owner=<him> weapon=beehive body=<H> at=… summon=beehive_hive score=150
  health=375.000 damage=0.000 item=<8>` (`SummonTrace.spawn`). **Swarm III's life 960 gives 8 bees** (EXECUTED,
  `SummonHive.lifeTicks` and `beesInAll`): eight `SUMMON spawn … summon=beehive_hive_bee …` lines, each after a `SUMMON
  hive-lure … tick=` line reading C, C+120, …, C+840; the last `hive-lure` before the end reads tick C+950; then `SUMMON
  removed … body=<H> … cause=expired` (`SummonTrace.removed`). So the life is in (950, 960]: 960.
- **Named absence:** no ninth bee spawn line for this hive. **If the rule is deleted:** seven bees and the end after the
  C+590 lure (life 600).
- **The ask's answer:** `ASK 1 question="…" answer="<typed>" ticks=<n>` (`SelfTestRun`). The last probe lands at
  C + 25 + t + 960 (t his answer time; G7 amendment 1, A10: the wait after the ask is 960, so it is after the hive's end at
  C+960 for every t, asserted by `GateSeventhUpdateCommandTest.oneAsk_inBh8_whileTheSwarmHiveStands`) and reads no
  `entity=pig` line; whether its bees still linger (they linger 600 after the end) depends on t: REPORTED.

### BH1 — THE CAST, THE BEES' CLOCK, THE LURE, THE BEES FIGHT, STING, THE TIME-OUT AND THE RELEASE (#680, #681, #683)

Ben, 2026-12-22 (#680): *"It drops a stationary bee hive that lasts for 30s and Summons a bee every 6 seconds. The bee hive
had health and attracts enemies. ... It's nature element. ... The hive has a 30 second cooldown."*; *"250"*; *"Hive takes
the slot, bees are free"*. (#681): *"The bees have 60 health and deal 8 damage"*, *"Every 2 seconds"*, *"Sends every bee at
a mob (Recommended)"*, *"They guard the hive (Recommended)"*, *"Bees stay until killed or the hive is destroyed then a 30s
timer starts and they disappear"*. (#683): *"The other unique enchant is Territorial - When the hive is destroyed, release a
swarm of 4/5/6 bees."* and *"Whenever the hive ends"*.
- **Staging:** lz1 and lz2 set on him from (12, 0) (`mob_target`, before the cast: it is refused during none here, READ),
  read (`TARGET … target=self`); a Bone Whistle and a Beehive at 150; slot 0 `swarm` and `territorial`, Territorial III
  ACTIVE (one column, one active: `withActive` in one slot, READ); the cast at F (C); the whistle's cast (refused); he is put
  at (13, 0) for the target probes, then at (0, 4); `aim: v5` and `reload` (Sting, the left click) at C+175.
- **BH1, the cast:** `SUMMON spawn … summon=beehive_hive score=150 health=375.000 damage=0.000` (250 x 150/100, Thick Skin
  none: EXECUTED, `bh_theHiveAndItsBees_at150`); `COOLDOWN start player=<him> key=beehive/right_click base=600 reduction=0
  ticks=600 kind=weapon tick=C` (`CooldownReduction.Start.line`); his mana **down by 50.000** between the two `MANA` lines
  of the press. `SUMMONPROBE weapon=beehive … health=375.000/375.000 … entity=pig …` and one `… health=90.000/90.000 …
  entity=bee …` (SUMMONPROBE lists every bee too: READ, `SummonStore.all`). **The slot:** the whistle's press reads `SUMMON
  refused … weapon=bone_whistle verdict=REFUSED_FULL max=1` and no whistle spawn line.
- **BH2, the clock:** the bees' spawn lines `summon=beehive_hive_bee score=150 health=90.000 damage=12.000` (60 and 8 x
  150/100, EXECUTED); **life 600 gives 5 bees (due at 0, 120, 240, 360, 480)**, each after the `hive-lure` line of its tick.
  Named absence: no bee spawn line between the C+590 lure and the hive's removed line other than the release (below). If
  the rule is deleted: six (a bee at the end, or two at C), or the first at C+120 (four).
- **BH3, the lure, BOUND:** the first `SUMMON hive-lure owner=<him> body=<H> mobs=3 tick=C` (lz1, v4, v5: a NoAI mob is
  lured and counted, READ, `MobTargets.set` has no AI test; lz2 at 26 is outside the 24), and a `hive-lure` line every 10
  ticks after it (`lure_period_ticks: 10`). The hive reads `health=375.000/375.000` (lz1 has speed 0 and attack 0). If
  deleted: no `hive-lure` line.
- **BH3, the targets, REPORTED, NOT BOUND (G7 amendment 1, A7).** The C+22 probes `TARGET tag=lz1 …` and `TARGET tag=lz2 …`
  (`SelfTestDrivers.probeTarget`) are reported: `target=pig <H>` is expected for lz1 and `target=self` for lz2, but the jar
  leaves a window. READ (javap, the 26.3 jar): a zombie's target selector holds a `NearestAttackableTargetGoal` for
  `Player` (`Zombie.addBehaviourGoals`); our lure's `setTarget` starts no target goal, so the TARGET flag is free and that
  goal may start whenever its `canUse` passes (`randomInterval` roll, then `findTarget`: the nearest player in follow
  range by its `TargetingConditions`), and its `start` calls `Mob.setTarget(target, CLOSEST_PLAYER)`. Nothing refuses that
  event for HIM here: he is visible, 13 blocks away, and no Levitate runs (the decoy guard below is LV2's). So lz1 can be
  turned back on him between two lure passes (10 ticks apart), and the C+22 probe lands 2 ticks after the C+20 pass.
  (`TargetGoal.canContinueToUse`, which tests `Mob.canAttack`, the team, the follow distance and sight, applies only to a
  RUNNING target goal, so it neither holds nor drops a target the lure set.)
- **BH4, the bees fight:** `SUMMON hit owner=<him> weapon=beehive body=<bee> … victim=<v4> authored=8.000 score=150
  sent=12.000 crit=none class=0 level=0 element=nature tick=…` (`SummonTrace.hit`; 8 x 150/100 x 1.0, Empower none, Mark
  none). **Named absence:** no `SUMMON hit` whose victim is him, the hive or a bee. Ticks not bound. If deleted (the score):
  `sent=8.000`.
- **BH5, Sting:** after the C+175 click, each bee's `SUMMON target … target=<v5> why=directed reason=…` and SUMMONPROBE
  `directed=<v5>` on every bee line and the hive's (`SummonService.directBees` sets the standing hive's order too, READ); then
  `SUMMON hit … victim=<v5> … sent=12.000`. (No line is written by the order itself.) The no-bee click is BH7.
- **BH6, the time-out:** at C+600 the hive's removal. **Territorial III releases 6** (EXECUTED, `SummonHive.releases`): six
  `SUMMON spawn … summon=beehive_hive_bee …` lines BEFORE `SUMMON removed … body=<H> … cause=expired` (the release runs in
  the removal's "bees" step; the removed line is written last, READ, `SummonRemovals.discard`). The C+611 probe reads no
  `entity=pig` line and eleven bee lines. No bee removal line until C+1200; at C+1200 or C+1201, **5 + 6 = 11 bee removals**,
  each `SUMMON removed … body=<bee> … cause=expired` (`SummonBeeGoal`; the goal runs every other tick). At C+1211
  `SUMMONPROBE none owner=<him> store=0` and `ENTITIES BEE count=0 …`. If the fate rule is deleted: the five bees removed
  with the hive at C+600.

### BH7 — THE HIVE DESTROYED, AND STING WITH NO BEE (#681, #683)

- **Staging:** Territorial III active at 150; the cast at F (C); the first bee killed at C+3 by
  `damage @e[type=minecraft:bee,…] 40 minecraft:starve` (**40 / 20 x 90 = 180.000**, EXECUTED, `RerouteDamagePrice.of`: a
  world hit is priced against the summon's own max; a bee is FALL-immune, so the type is `minecraft:starve`, which the jar maps to STARVATION:
  SAFETY, A1); `aim: nb7`, `reload` at C+7; at C+123 (the second bee out) the hive by
  `damage @e[type=minecraft:pig,tag=rpg_summon_hive,…] 40 minecraft:fall` (**40 / 20 x 375 = 750.000**; a pig is not
  fall-immune).
- **Lines:** the bee's `SUMMON drops_cleared … entity=bee …` then its `SUMMON removed … cause=death`. **The no-bee click:**
  NO `SUMMON target … why=directed` line, the hive's SUMMONPROBE `directed=none`, the two `MANA` lines equal (the click
  charges nothing). Then the hive: `SUMMON drops_cleared owner=<him> body=<H> entity=pig stacks=<n> xp=0 …` (stacks not
  bound), six release spawn lines, then `SUMMON removed … body=<H> … cause=death`; the C+126 probe reads 7 bee lines and no
  pig. The bees linger; the next row's `clear_state` removes them (`cause=clear`). If deleted: the second bee removed with
  the hive.

### BH9 — REPLACED BEFORE ITS TIME (#683)

- **Staging:** an iron chestplate with Chronos III worn (`rpg enchant candidate 0 chronos`, `level 0 0 3`, `active 0 0`,
  then `item replace … armor.chest from … weapon.mainhand`); a Beehive at 150 with Territorial III active; the cast at C,
  the recast at C+426.
- **Lines:** `COOLDOWN start player=<him> key=beehive/right_click base=600 reduction=30 ticks=420 kind=weapon tick=C`
  (EXECUTED, `CooldownReduction.start(600, 30, WEAPON)`). At the recast: the new hive's spawn line, its first bee's, then
  `SUMMON removed … body=<old H> … cause=replace` (**a replace at elapsed 426 stays `cause=replace`**: `SummonHive.endCause`,
  EXECUTED) **with NO bee spawn line between the new first bee and that removed line** (a replace releases 0). The C+431
  probe reads two hives' worth: one pig, the old four bees (lingering) and the new one. If deleted: six released.

### LV1 — LEVITATE, AND ITS LURE (LV2) (#667)

Ben, 2026-12-21: *"Levitate - This is just a slightly modified version of the old repo's Spirit Step. Goes invisible and
untargetable for 8s and gains speed and jump boost. The new part is mobs target "your body" (The armor stand you leave
behind) as a sort of taunt. you don't take damage from the armor stand. It acts solely as a lure to mobs."*; cooldown
*"20 seconds"*.
- **Staging:** a Water Summoner, Left Levitate (`expect_cell: "summoner water"`); lz set on him (`TARGET … target=self`);
  the stone; the reads before; `swing` (the stone's Left) at S; the reads at S+3; lz at S+13; the reads at S+173; lz at
  S+213.
- **Lines:** `LEVITATE start player=<him> body=<u> ends_tick=<…>` (`Decoys.startLine`, always on: bind `body=`);
  `COOLDOWN start player=<him> key=levitate base=400 reduction=0 ticks=400 kind=active tick=…`; mana down 50 (the second
  `MANA` read carries 3 ticks of regeneration: REPORTED); `INVIS present=true … amp=0 particles=false …`; **the speed's value
  is 2.400 x its value before** (`ATTRIBUTE movement_speed value=…`: a transient `MULTIPLY_SCALAR_1` of 1.4, READ; the bare
  figures are REPORTED); the `data get … active_effects` reply holds `minecraft:jump_boost` with **`amplifier: 1b`** (Jump
  Boost II, `Decoys.jumpAmplifier(2)`, EXECUTED; the SNBT layout INFERRED, so only those two substrings are bound);
  `ENTITIES MANNEQUIN count=1 …` (the hit box). **LV2:** `TARGET tag=lz <u> type=zombie target=mannequin <body> dead=false`
  at S+13; the first `LEVITATE lure player=<him> mobs=2` (lz and r23; r25 is 25 out).
- **WHY LV2's TARGET IS CERTAIN, AS A READ (G7 amendment 1, A7).** The vanilla route back to him is the zombie's
  `NearestAttackableTargetGoal` (`Player`), whose `start` calls `Mob.setTarget(target, CLOSEST_PLAYER)` (javap, the 26.3
  jar), which raises `EntityTargetLivingEntityEvent`. While his Levitate runs, `RpgListeners.onHiddenTarget` (HIGHEST)
  cancels every such event naming him from a mob that is not a boss (`DecoyService.refuses`, `Decoys.refuses`); our own
  lure's `setTarget` raises none. So between two lure passes (10 ticks apart) no vanilla goal can put lz's target back on
  him, and the S+13 read binds. (He is also invisible, which narrows `findTarget`'s `TargetingConditions`; the refusal
  alone suffices.)
- **THE STAGING'S CLICKS, AS READ (G7 amendment 1, A6).** Levitate is every Summoner cell's DEFAULT Left (`builds/summoner_*.yml`,
  `actives: [levitate, …]`), so `click: "Left: "` then `click: "Levitate"` RE-PICKS the current entry. READ:
  `BuildPickerMenu.chooseAbility` asks `BuildRules.pick`, which for an id equal to the slot's own returns the same three ids
  (no swap: `id.equals(active2)` is false), saves that loadout and returns true, and `onClick` then calls `backToBuild()`,
  which reopens the Build screen ONE tick later (`scheduler().onEntity`); the row's `wait: 3` covers it, so the `close` that
  follows is on the Build screen, as on a first pick. The DRIVE lines (`SelfTestDrivers.click`, REPORTED, not bound): the
  Left click names the filled cell's VISIBLE name, `slot=13 "Levitate Left" [white, yellow]` (BS2's cell), matched by the
  alias; the picker click names the option `"Levitate Left"` at the option slot it holds (the slot is REPORTED). The
  re-pick leaves the flow the later steps assume; `expect_cell: "summoner water"` then proves the cell, and the stone's
  `LEVITATE start` line proves the Left.
- **At the end:** `LEVITATE end player=<him> why=expired hits=0 recorded=0.000` (`Decoys.endLine`); then `INVIS
  present=false …`, the speed back to its value before, no `jump_boost` in the reply, `ENTITIES MANNEQUIN count=0`; lz's
  target NOT `mannequin <body>` (`self` or `none`: a RANGE, REPORTED, both pass). **Named absences:** no `why=broken`, no
  `LEVITATE hit` (attack 0 records 0 and writes no line), no `TIMEBOMB` (Water has no aspect). If deleted: no LEVITATE line,
  INVIS false.

### LV3 — THE EARLY END: A CAST, THEN A PUNCH (#667)

Ben: *"Everything except summoner weapons ends it early"*.
- **Staging:** Water Summoner; Levitate; at +10 a Flint Staff cast (`use: right_click`); `clear_state`; Levitate again; at
  +10 a bare punch on t3 (`attack: t3`, `Player#attack`).
- **Lines:** after the staff's `DRIVE use` line, `LEVITATE end player=<him> why=broken hits=0 recorded=0.000`; after the
  `ATTACK` line, a second `LEVITATE end player=<him> why=broken hits=0 recorded=0.000`. **There is ONE token for a cast and
  for a hit** (READ, `Decoys.EndReason`: BROKEN for both), so the two are told apart by the driver line before each.
  **Named absence:** no `why=expired` line in the row. If deleted: each ends `why=expired` 160 later.

### LV4 — A SUMMONER WEAPON DOES NOT END IT (#667)

- **Staging:** Water Summoner; Levitate; at +3 a Bone Whistle cast.
- **Lines:** the wolf's `SUMMON spawn … summon=bone_whistle_wolf …`; **no `why=broken`**; exactly one `LEVITATE end
  player=<him> why=expired hits=0 recorded=0.000`. If deleted (`Decoys.endsOnCast` for a Summoner weapon): `why=broken`
  after the whistle's press.

### TB1 — THE FLOOR (#670)

Ben, 2026-12-21: *"When Levitate's timer runs out, your body explodes dealing damage based on how much damage it recieved.
Minimum 100 and scales with gearscore"*; *"Only the minimum scales"*; 2026-12-22: *"6. No ceiling for now"*, *"7. It is
fire"*.
- **Staging:** Fire Summoner, Left Levitate, Aspect 1 Time Bomb (`expect_cell: "summoner fire"`); the crit charm in his off
  hand (`rpg critchance -1`); v1, v2, c1; Levitate; the end at the cast + 160.
- **The sum:** floor = 100 x clamp(own)/100 with own his best five seats over five, all empty, so 0, clamped to 100;
  dealt = max(floor, recorded) = max(100, 0) = 100 (EXECUTED, `RecordedDamages.dealt`); x 1.0 (no enchant, class, level,
  charge or crit term on a recorded damage, READ, `EffectApplier` `case RecordedDamage`); a staged zombie's Defense is 0.
- **Lines, in order:** `PLAYERHIT caster=<him> source=decoy target=<v1> zombie element=fire sent=100.000 crit=false …` and
  the same for v2 (`TracedHit.line`); `TIMEBOMB player=<him> recorded=0.000 floor=100.000 dealt=100.000 victims=2`
  (`Decoys.timeBombLine`); then `LEVITATE end player=<him> why=expired hits=0 recorded=0.000`. Later, for each, `BURN add
  victim=zombie status=scorch dealt=100.000 share=0.300 added=30.000 …` (`BurnAdd.line`; order and `pool=` not bound).
  **Named absences:** no PLAYERHIT or BURN for c1; no PLAYERHIT naming him. If deleted: no TIMEBOMB line.

### TB2 — THE COUNT (#670)

- **Staging:** as TB1 with v1; h2 at (10, 0), NoAI, attack_damage 30; five ticks after the cast, the `mob_attack by h2`
  command on the body (its counter takes a MOB causer's melee as the causer's seeded attack: **5 x 30 x 100/100 = 150.000**,
  EXECUTED, `MobScaling.attackDamage`; READ, `RpgListeners.decoyHitterOf`).
- **Lines:** `LEVITATE hit player=<him> by=zombie amount=150.000`; at the end `PLAYERHIT … source=decoy target=<v1> …
  sent=150.000 …`, `TIMEBOMB player=<him> recorded=150.000 floor=100.000 dealt=150.000 victims=1`, `LEVITATE end
  player=<him> why=expired hits=1 recorded=150.000`; `BURN add … dealt=150.000 share=0.300 added=45.000`. The 150 is
  INFERRED through the melee mapping (that `mob_attack by` a zombie raises ENTITY_ATTACK with the zombie as damager); if
  the counter prices it as non-melee it reads 5 x 30 = 150 all the same. If deleted: `dealt=100.000`.

### TB3 — THE EARLY END FIRES IT, ONE TICK LATER (#670)

- **Staging:** as TB1 with v1; t3 at (6, 0); a bare punch on t3 ten ticks after the cast.
- **Lines, in order:** `LEVITATE end player=<him> why=broken hits=0 recorded=0.000`, THEN `PLAYERHIT … source=decoy
  target=<v1> …` and `TIMEBOMB player=<him> recorded=0.000 floor=100.000 dealt=100.000 victims=1` (the burst is scheduled
  one tick later at the captured place, READ, `DecoyService.endSteps`): the reverse of TB1's order. Firing at a broken end is
  a SEAT PLACEHOLDER of 2026-12-21, open for Ben. If deleted: no TIMEBOMB after the broken end.

### BC1 — TIME BOMB'S BOTTOM LINE (#679)

Ben, 2026-12-22: *"It is fire"*.
- **Staging:** Fire Summoner, Left Levitate; `click: "Aspect 1"`, `dump: menu` (the picker); `click: "Time Bomb"`, `dump:
  menu` (the Build screen).
- **Lines** (`BuildMenu.aspectFooter`; the dump prints colour NAMES, so `#FF5555` reads `red` and `#FFAA00` reads `gold`:
  `SelfTestLines.styled`, READ): `SLOT 10 FIRE_CHARGE name="Time Bomb" [gold] lore=["Changes Levitate" [gold]; "Adds 2
  effect(s) at the end" [green]; "" []; "Fire Summoner Aspect" [red]; "Click to choose." [dark_gray]]` and `SLOT 21
  FIRE_CHARGE name="Time Bomb" [gold] lore=["Changes Levitate" [gold]; "Adds 2 effect(s) at the end" [green]; "" [];
  "Fire Summoner Aspect" [red]; "Click to change." [dark_gray]]`. **Named absence:** no `"Kinetic Summoner Aspect"`. If
  deleted: `"Kinetic Summoner Aspect" [white]`.

### BS1 — THE BUILD SCREEN'S CELLS (#664)

Ben, 2026-12-21: *"I want to change the style of the Build screen and the Ultimates, Actives, Aspects and Fragments to
better match the format the weapons and items use"*; *"Full item layout (Recommended)"*.
- **Staging:** the Build screen dumped as found (his own state, REPORTED); Fire Mage; Q Smolder, Left Shatter Step, Aspect 1
  Second Step, Fragment 1 Vigor; `dump: menu`.
- **Lines** (`BuildLore.ability`, `aspect`, `fragment`):
  `SLOT 11 AMETHYST_CLUSTER name="Smolder Q" [gold, yellow] lore=["Damage: 160" [gray, red]; "Cost: 80" [gray, red];
  "Cooldown: 300.0 s" [gray, red]; "" []; "Four pulses, 1.5s apart, burst from your feet." [gray]; "Each deals 160 fire
  damage within 12 blocks and scorches." [gray]; "" []; "Fire Mage Ultimate" [red]; "Click to change." [dark_gray]]`;
  `SLOT 13 PRISMARINE_SHARD name="Shatter Step Left" [white, yellow] lore=["Damage: 40" [gray, red]; "Cost: 30" [gray,
  red]; "Cooldown: 8.0 s" [gray, red]; "" []; "Kinetic Mage Active" [white]; "Click to change." [dark_gray]]`;
  `SLOT 21 FIRE_CHARGE name="Second Step" [gold] lore=["Changes Shatter Step" [gold]; "Recast within 3s: Shatter Step"
  [green]; "" []; "Recast Shatter Step within 3 seconds to dash again." [gray]; "" []; "Kinetic Mage Aspect" [white];
  "Click to change." [dark_gray]]`;
  `SLOT 28 RED_DYE name="Vigor" [red] lore=["+4 Max Health" [green]; "" []; "Placeholder fragment." [gray]; "" [];
  "Fragment" [white]; "Click to change." [dark_gray]]`. If deleted: the old `"Q: Smolder"` names, no footer.

### BS2 — THE KINETIC FOUR (#664, #666, #654)

Ben, 2026-12-21: *"Change sunder to be a Kinetic ability and it appears on all melee classes"*; *"Make the same change with
Ranger's Recall"*; *"Another small change, Shatter step should be available on all mage elements"*; *"Yes, make it
Kinetic"*.
- **Lines** (each after its Left pick): `SLOT 13 PRISMARINE_SHARD name="Sunder Left" [white, yellow] lore=["Cost: 30" [gray,
  red]; "Cooldown: 12.0 s" [gray, red]; "" []; "Kinetic Melee Active" [white]; "Click to change." [dark_gray]]`; `…
  name="Recall Left" [white, yellow] lore=["Cost: 35" [gray, red]; "Cooldown: 18.0 s" [gray, red]; "" []; "Kinetic Ranger
  Active" [white]; …]`; `… name="Levitate Left" [white, yellow] lore=["Cost: 50" [gray, red]; "Cooldown: 20.0 s" [gray, red];
  "" []; "Kinetic Summoner Active" [white]; …]`; and for a WATER Mage, the Left picker's dump offering `"Shatter Step Left"`
  (#654), then the cell as BS1's SLOT 13. If deleted: `SKIPPED no slot of BuildPickerMenu matches name^="Shatter Step"`.

### BS3 — THE OLD NAME STILL CLICKS, AND THE PICKER AGREES (BS4) (#664)

- **Staging:** Water Mage, Left Shatter Step; `click: "Left: "` on the FILLED cell (the frozen files' name).
- **Lines:** `DRIVE click InventoryClickEvent LEFT PICKUP_ALL slot=13 "Shatter Step Left" [white, yellow]`
  (`SelfTestDrivers.click`: the VISIBLE name, which does not start with `Left: `, so the alias `SelfTestClick.matches` was
  used); `SCREEN BuildPickerMenu title="Choose an Active (Left)" [dark_gray]`; **BS4:** `SLOT 10 PRISMARINE_SHARD
  name="Shatter Step Left" [white, yellow] lore=["Damage: 40" [gray, red]; "Cost: 30" [gray, red]; "Cooldown: 8.0 s" [gray,
  red]; "" []; "Kinetic Mage Active" [white]; "Current" [green]]`: the three number lines equal to the cell's. **Named
  absence:** no `DRIVE click AMBIGUOUS`. If deleted: `SKIPPED no slot of BuildMenu matches name^="Left: "`.

### SL1 — THE SUMMONER WEAPONS' LORE AT 150 (#668, #675, #677)

Ben, 2026-12-21: *"I want to rework the Lore lines of the Summoner weapons. The goal is to make them look cleaner, get some
of the numbers out of the ability description to better look like other weapons in the game, and shorten the ability
descriptions."*; *"Stat lines at the top (Recommended)"*.
- **Lines** (`HELD …` by `SelfTestDrivers.dump`; the flavour line of each is Ben's and is NOT bound):
  - **Lantern, Fireball locked:** `"Gear Score: 150" [gray, aqua]`, `"Fire" [red]`, `"Summon Health: 240" [gray, red]`,
    `"Summon Damage: 45 x 3" [gray, red]`, `"Attack Speed: 2.5s" [gray, red]`, `"Kindle the Blaze Right-Click" [gold,
    yellow]`, `"Summons a blaze that fights beside you." [gray]`, `"Mark Left-Click" [gold, yellow]`, `"Uncommon Summoner
    Weapon" [green]`; **no `Fireball` line and no Fireball block.**
  - **Fireball III active:** `"Fireball III" [yellow]` after `"Fire"`; the block `"Fireball Left Click (Riding)" [gold,
    yellow]`, `"Hurls a fireball where you look." [gray]`, `"Summoner Damage: 120" [gray, red]`, `"Cooldown: 5.0s"
    [dark_gray]`.
  - **Blaze Train III active (same column):** `"Blaze Train III" [yellow]`; `"Blaze Train Left Click (Riding)"`,
    `"Charges for 2s, then dashes where you look for 4s." [gray]`, `"Summoner Damage: 82.5" [gray, red]`, `"Cooldown:
    16.0s" [dark_gray]`; no Fireball block.
  - **Whistle:** `"Summon Health: 240"`, `"Summon Damage: 34.5"`, `"Attack Speed: 2.0s"`, `"Bite Left Click (Riding)"`,
    `"Leap Jump (Riding)"`, `"Common Summoner Weapon" [white]`.
  - **Seeds:** `"Summon Health: 480"`, `"Summon Damage: 75"`, `"Attack Speed: 1.0s"`, `"Bolt Damage: 37.5"`, `"Bolt Attack
    Speed: 3.0s"`.
  Every figure EXECUTED (`sl_theSummonsAt150`: the summon's own cast at 150; 80 and 55 x 150/100). **Named absence:** no
  HELD line contains `gear score /` (case ignored); **the control:** the same search for `gear score` hits each dump's own
  `"Gear Score: 150"`. If deleted: the old long descriptions with "(x gear score / 100)".

### EY1 — THE EYE, GIVEN AND HELD (#662)

Ben, 2026-12-21: *"I want to add a new item: Eye of Enderman. This will be the item used to enter the dragon fight."*
- **Lines:** `REPLY "Given Eye of Enderman" …`; `HELD ender_eye ENDER_EYE x1 name="Eye of Enderman" [blue] lore=["Right click
  to open a Rift to the Dragon Fight." [gray]; "" []; "Rare Key Item" [blue]]` (`KeyItems.lore`; `itemId` has no key-item
  branch, so it prints `ender_eye`); `ITEMS material=ender_eye count=1 …`. The right click is UNREAD (above).

### FR1 — THE FRIENDS COMMANDS ALONE (#656)

Ben, 2026-12-21: *"I want to add a new feature, Friends. /Friend add,list,remove,accept,deny"*; *"/f, limit of 50"*.
- **Lines:** `REPLY "You have no friends or friend requests yet." [yellow]` after `/friend list` and again after `/f list`
  (`FriendWords.list`); `REPLY "No player known by the name NoSuchPlayerG7xq." [red]` (`FriendWords.noSuchPlayer`: the lookup
  finds no online, booked or cached player, so `apply` is never called and nothing is saved). If the alias is deleted:
  `CMD-UNHANDLED /f list`.

### MS1 — MANA SIPHON IS OFFERED (#674)

Ben, 2026-12-22: *"New Common Mage Weapon enchant - Mana Siphon kills have a 20% chance to grant 1/3/5 mana"*.
- **Lines:** `rpg enchant pool` on a Flint Staff: `Pool: …` holding attunement, looting and mana_siphon (the SET; the order is
  the roster's); the tooltip line `20% chance on a kill: +5 mana` (`EnchantEffectLine`). `rollstats` prints no names (READ),
  so the pool is the instrument. The grant is UNREAD.

### SL2 — THE FIGURES ARE TRUE (#668)

- **Lines:** `SUMMON spawn … summon=blaze_lantern_blaze score=150 health=240.000 damage=45.000`,
  `summon=bone_whistle_wolf score=150 health=240.000 damage=34.500`, `summon=mini_golem score=150 health=480.000
  damage=75.000`; each SUMMONPROBE `health=240.000/240.000`, `240.000/240.000`, `480.000/480.000`: each max equals SL1's
  "Summon Health". If deleted: the lore and the probe disagree.

### MK1 — MARK AND EMPOWER ADD (#669)

Ben, 2026-12-21: *"Mark - Summons deal +10/20/30% damage to targets marked (with the left click ability)"*; 2026-12-22:
*"5. They add"*.
- **Staging:** a Lantern at 150: slots 0 and 1 locked fillers (`fireball`, `mana_burn`), Empower III in 2, Mark III in 3; zn
  and zf; the cast; the order at zf at C+81.
- **Lines:** `SUMMON spawn … summon=blaze_lantern_blaze score=150 health=240.000 damage=51.750` (30 x 150/100 x 1.15);
  before the order, `SUMMON hit … victim=<zn> authored=30.000 score=150 sent=51.750 …` with no `SUMMON mark` line; after it,
  `SUMMON mark … victim=<zf> percent=30 empower=15 before=51.750 sent=65.250 …` then `SUMMON hit … victim=<zf> … sent=65.250`
  (**30 x 150/100 x (1 + (15 + 30)/100) = 65.250**, EXECUTED, `SummonEnchants.marked`; multiplying would read 67.275).
  **Named absence:** no `SUMMON mark` naming zn. If deleted: zf's hit 51.750.

### AB1 — ARCANE BATTERY III (#672)

Ben, 2026-12-21: *"Arcane Battery - Mana you gain while at max mana heals your summons for 2/4/6 HP/Mana"*; 2026-12-22:
*"8. No for now is fine"*.
- **Staging:** a Bone Whistle at 150, Arcane Battery III; the cast (mana not full after it: the cast costs 40, and 72 ticks
  of 0.05 regenerate 3.6); the wolf wounded **10 / 20 x 240 = 120.000** (EXECUTED, `RerouteDamagePrice.of`) to
  `health=120.000/240.000`; 60 ticks; a refill; 120 ticks.
- **THE WOUND IS DEEP ENOUGH THAT NO STEP IN THE ROW IS CAPPED (G7 amendment 1, A2).** READ, `SummonBatteries.step`: the heal
  sent is `min(heal, max - before)`, and `SummonTrace.battery` prints that sent figure as `heal=`; a step with nothing
  missing (`max - before` 0) sends nothing and writes NO line. The refill-to-last-probe window is 120 ticks, at most 7 steps
  (120 / 20 + 1); **(7 + 1) x 9.000 = 72.000 is below 120.000** (EXECUTED, `ab_theBatteryStep`, with one step's margin), so
  every step in the window reads the full figure. (Had it been capped, a step at 235 of 240 would print
  `heal=5.000` (min(9.000, 240 - 235)), and a full wolf nothing.)
- **Lines:** in the first 60, no `SUMMON battery` line (he is not full); after the refill, each full step's `SUMMON battery …
  discarded=1.000 per_mana=9.000 heal=9.000 before=… max=240.000 …` (6 x 150/100 per mana, 20 ticks of 0.05 a tick, a step
  every 20 ticks: `SummonEnchants.BATTERY_STEP_TICKS`, EXECUTED), each `before=` 9.000 above the last. The first step after
  the refill may read a fraction of a step's mana (`discarded=` below 1.000): only full steps are bound. If deleted: no
  battery line.

### FB1 — FIREBALL LOCKED (#675)

Ben, 2026-12-22: *"The left click while riding Fireball attack becomes this enchant: Fireball - Fire a large fireball dealing
40/60/80 damage (Also increase the range of the fireball to 24 blocks. This enchant is the guarenteed one"*; *"Locked, like
other guaranteed enchants"*.
- **Lines:** after the ridden click, `SUMMON ride-click-none owner=<him> weapon=blaze_lantern body=<b> … tick=…`. **Named
  absences:** no `SUMMON fireball `, no `fireball-burst`. Then `RIDE dismount … reason=sneak`. The control is FB2's line.

### FB2 — FIREBALL III (#675)

- **Lines:** `SUMMON fireball … yaw=-90.00 pitch=0.00 aim=<eye x + 24.00> …`; `SUMMON fireball-burst … victims=1
  amount=120.000`; `SUMMON hit … victim=<fa> authored=80.000 score=150 sent=120.000 … element=fire`; `BURN add … dealt=120.000
  share=0.300 added=36.000`; the second click 21 ticks later: `SUMMON fireball-refused … remaining=79 …` (the fireball's
  own 100, READ, `SummonStore.fireballRemaining`) and no second `SUMMON fireball`. **The brief's "23 is hit and 25 is not"
  is not what the code does:** the aim is 24 out, the flight lasts 14 ticks (25.2 blocks) and bursts at its end in a CUBE of
  3, so a body at 25 IS hit (READ, `SummonSentry.saddleAim`, `SummonDefinition.flightTicks`). The nearer half is bound.

### MB1 — MANA BURN III ON THE LANTERN (#678)

Ben: *"Also add Mana Burn into the pool of enchants for the Blaze Lantern"*; *"Boost the blaze's Scorch (Recommended)"*.
- **Lines:** `Unique pool: …` naming mana_burn; the blaze's bolt `SUMMON hit … victim=<m1> authored=30.000 score=150
  sent=45.000 … element=fire` and `BURN add victim=zombie status=scorch dealt=45.000 share=0.390 added=17.550 …` (0.30 x 1.30,
  EXECUTED, `BurnPool.added`; the first add only). If deleted: `share=0.300`.

### BT1 — BLAZE TRAIN III, AND THE TOUCH (BT2) (#677)

Ben: *"Blaze Train - Left Click while riding to Charge up a dash for 2s and dash the direction you're looking very fast
dealing 25/40/55 damage to anything the blaze touches 16s cooldown. (While in the dash, the blaze's main attack gets put on
hold) The dash should last 4 seconds"*; *"10 blocks a second"*; *"Steer freely, each mob once (Recommended)"*.
- **Lines** (the click at T): `SUMMON train-charge … charge=40 dash=80 tick=T`; at T+20 `SUMMON train-refused …
  remaining=300 phase=charge …`; `SUMMON train-dash … tick=T+40`; ONE `SUMMON hit … victim=<tt> authored=55.000 score=150
  sent=82.500 … element=fire` and its `SUMMON train-hit … victim=<tt> before=82.500 sent=82.500 …`; `SUMMON train-end …
  cause=complete struck=1 tick=T+120`; at T+130 `SUMMON train-refused … remaining=190 phase=idle …` (320 from the click,
  READ). **THE CONTROL, BOUND AS A CLAUSE (G7 amendment 1, A8): at least one `SUMMON shot` line between the mount's `RIDE`
  line and T.** READ, `SummonSentryGoal.tick`: since 2026-12-19 (B4) a RIDDEN blaze still chooses and shoots (only the
  teleport, the hover and the look are skipped when ridden); its candidates are the living bodies within `range: 35` of it,
  with sight; tt and to are NoAI zombies 18 blocks east in the open (MK1's blaze shoots NoAI zn the same way); its burst
  starts every `burst_every_ticks: 50`, and the mount-to-T window is 61 ticks, so a burst starts in it. **Then the named
  absence:** no `SUMMON shot` between `train-dash` and `train-end` (`SummonTrain.burstOnHold`, X8). No `train-hit` naming to
  (3.0 off). Where the blaze ends is REPORTED from `probe_ride`. If deleted: the click falls to `ride-click-none`.

### FG1 — FRAGMENTATION III (#655)

Ben: *"A new Unique enchantment for the Crystal Shard Staff, Fragmentation - Crystals split on impact hitting all targets
in a 3 block radius dealing 4/8/12 damage"*; *"Only the others"*, *"Yes, with gear score"*, *"Yes, walls block it"*.
- **Lines:** `PLAYERHIT … source=crystal_shard_staff/right_click target=<fga> zombie element=kinetic sent=16.000 crit=false
  triggerScore=100` (16 x 100/100); `PLAYERHIT … source=fragmentation/fragment target=<fgb> zombie element=kinetic
  sent=12.000 crit=false triggerScore=100` (`CrystalSplit.source`: `<enchant id>/fragment`, so `source=fragmentation/fragment`); `FRAGMENT split player=<him>
  enchant=fragmentation level=3 struck=1 at=… tick=…` (`CrystalSplit.splitLine`). **Named absences:** no PLAYERHIT naming
  fgc or fgd; fga exactly once. If needs_sight is deleted: fgd hit, `struck=2`.
- **EVERY TERM OF THE SUM, FOR FG1, IN1 AND RG2 (G7 amendment 1, A3).** All three are the Damage arm
  (`EffectApplier`, `case EffectSpec.Damage`; a fragment is that arm with the amount replaced, `CrystalSplit`): sent =
  (scaled(amount, score) x enchant multiplier + class bonus) x charge x crit x the Wildfire chain factor. At each row's
  staging (level 1; armour, accessories and the off hand cleared, then the crit charm in the off hand; no damage enchant
  active): **score 100 (x 1.000), enchant percent 0 (x 1.000), class bonus +0, level bonus none (no damage term), charge
  x 1.0, crit x 1.0 (the charm)**, chain x 1.0 (no Wildfire). The score is the held item's: FG1's staff and RG1's fungus are
  set to 100 (`rpg gearscore set 100`); IN1's stone is unstamped and reads 100 (`OwnScoreUse`). Class bonus: no gear grants
  "+N Class Damage" (nothing is worn). Level: `LevelBonus` carries max health, regen, defence and crit chance only since
  2026-12-12, and its crit chance at level 1 is 0. Charge: 1.0 off a melee swing. Crit: `rpg critchance -1` makes his chance
  at most 0, so `Crit.multiplier` returns 1.0 even for a roll of 0. So FG1 16 x 1.0 = **16.000** and its fragment
  12 x 1.0 = **12.000**, IN1 80 x 1.0 = **80.000**, RG2 50 x 1.0 = **50.000** (each EXECUTED through `HitDamage.hitBase`
  and `HitDamage.dealt`, `GateSeventhUpdateNumbersTest.fg_theCrystalAndTheFragment`).

### IN1 — INFERNO, THE CLOSING RING (IN2) AND ITS END (IN3) (#671)

Ben, 2026-12-21: *"A new Fire Mage Ultimate: Inferno - Casts 8 Fire balls … they last for 10 seconds and slowly come closer
to the player. Any mob inside of the ring takes massive Scorch damage each second they are inside. … 6 starting radius."*;
2026-12-22: *"80 Scales with Gear Score"*, *"2 blocks"*, *"Magma block"*.
- **Staging:** Fire Mage, Q Inferno (`expect_cell: "mage fire"`); the crit charm; ia, ib, ic; the stone's Q (`drop:
  selected`).
- **The sum:** 80 x 100/100 (scored by the HELD stone, an unstamped item reading ABSENT = 100: READ, `OwnScoreUse`,
  inferno.yml carries no `gear_score: own`) = **sent=80.000**, every other term named under FG1 (EVERY TERM OF THE SUM).
- **The ring:** its radius at t = 20 to 200 is **5.6, 5.2, 4.8, 4.4, 4.0, 3.6, 3.2, 2.8, 2.4, 2.0** (EXECUTED,
  `OrbitRing.radiusAt`): **ia (1.5) 10 hits, ib (4.2) 4 hits (t = 20 to 80), ic (7.0) 0**. ib stands at 4.2, not 4, because
  4.0 is an exact edge at t = 100.
- **Lines:** `ENTITIES BLOCK_DISPLAY count=0` before; `COOLDOWN start player=<him> key=inferno base=6000 reduction=0
  ticks=6000 kind=ultimate tick=…`; mana down 80; `INFERNO cast player=<him> bodies=8 radius=6.000 tick=…`;
  `ENTITIES BLOCK_DISPLAY count=8` at +3; ten `INFERNO tick t=<t> radius=… struck=<n> …` (struck 2 at t = 20 to 80, 1 after);
  per hit `INFERNO hit …`, `PLAYERHIT … source=inferno … element=fire sent=80.000 crit=false triggerScore=100` and `BURN add …
  dealt=80.000 share=0.300 added=24.000`; `INFERNO end player=<him> t=200 cause=duration tick=…`; `ENTITIES BLOCK_DISPLAY
  count=0` after; the second Q writes no second `INFERNO cast` and no second `COOLDOWN start key=inferno`. The bar is UNREAD.

### RG1 — RAPID GROWTH III, ITS HEXAGON, AND ONE BLAST (RG2) (#676)

Ben, 2026-12-22: *"Replace Fast and Fungal enchant with Rapid Growth - +1/2/3 Spores"*; the spores *"land in a
triangle/square/pentagon/hexagon in front of the player"*. The item's flair line is Ben's: no word of it is bound.
- **Lines:** `REPLY "Unknown enchant: fast_and_fungal" …` (`RpgCommand.enchant`); one `COOLDOWN start … key=blast_fungus/right_click
  base=120 …` per press; six `FUSED throw`, six `FUSED rest … at=x,y,z`, six `FUSED detonate … cause=fuse` (`PaperCombatWorld.fusedLine`,
  always on). **The shape:** the six rests' mean lies **6.650 east of the throw's `at=` x** at the same z, each rest
  **2.500 from their mean**, each pair of neighbours 2.500 apart, every figure **within 0.002** (the tolerance is the print's
  `%.3f` rounding, ±0.0005 a coordinate, compounded through the mean and a distance; the geometry's own error is 2e-14,
  EXECUTED, `PolygonSpread.plan`). **The plan's inputs are the shipped content's (G7 amendment 1, A9):** the right click's
  `speed` 0.7, `gravity` 0.04, spread `count` 3 and `radius` 2.5 through `WeaponLoader`, plus Rapid Growth III's +3 through
  `EnchantLoader` (`rg_theHexagon`), so 6.650 moves if the content moves; the eye height is vanilla's
  `Avatar.DEFAULT_EYE_HEIGHT = 1.62f` (javap, the 26.3 jar), the cast's aim being `getEyeLocation()` (READ,
  `PaperCombatWorld`). **A rest's y is the floor's top**, which on the pad is his feet y (the plan lands every chunk at
  `feetY`, READ, `CastExecutor`'s polygon arm; the stand's `feetY`, `SelfTestPad`); y is not bound, only x and z.
  **RG2:** ONE `PLAYERHIT … source=blast_fungus/right_click target=<rz> zombie element=nature
  sent=50.000 crit=false triggerScore=100` (50 x 100/100, #673's number; every term named under FG1); no BURN (nature
  applies no status). Then, with no enchant: three of each `FUSED` line. If deleted: three throws.

### ST1 — SMELTING TOUCH, AND ITS CONTROL (#657)

Ben: *"A new unique enchant for Pickaxes - Smelting Touch, blocks mined come out in their smelted form"*; *"Everything a
furnace smelts"*.
- **Lines:** `DRIVE break_block … was=IRON_ORE … broke=true now=AIR …` (`SelfTestBreakBlock.line`); `ENTITIES ITEM count=1
  radius=4 dying=0 types=[iron_ingot x1]`; with the enchant a locked candidate: `types=[raw_iron x1]`. If deleted: raw iron.
- **NOTHING ELSE TAKES THE BLOCK'S DROPS, AND HE CANNOT TAKE THEM FIRST (G7 amendment 1, A11 b; READ).** The main line's `1
  ores` is `ores/iron.yml`, the ores a mining PATCH can be made of; a patch is a placed SLOT, registered by the mining
  service, and its break is refused (`MiningService.onBlockBreak` cancels a `BlockBreakEvent` on a slot block, `slots.at`).
  A `setblock` iron ore is no slot, and the row's own instrument says so: `broke=true` (a slot's break would read
  `broke=false`). The dropped item cannot be picked up before the probe: a block's drop is made by `Block.popResource`,
  which calls `ItemEntity.setDefaultPickUpDelay` (javap, the 26.3 jar: `pickupDelay = 10`), and the probe is 2 ticks after
  the break; he also stands at F, two blocks west of the block's centre, outside a player's pickup box.

### ST2 — A BLOCK WITH NO SMELTING RECIPE (#657)

- **Lines:** `DRIVE break_block … was=ANDESITE …`; `ENTITIES ITEM count=1 radius=4 dying=0 types=[andesite x1]` (no
  furnace recipe names andesite, READ in the 26.3 jar's recipes).

## CC'S CALLS

1. **EY1's press and EY3 are UNREAD**, not built: the hold driver cannot select a key item and the lint refuses a press with
   nothing held. A driver change was forbidden. What it would need: `hold:` to match a key item's id (`KeyItems`), and an
   OFF_HAND variant of `use:` for EY2. **This also removes EY3's residual risk** (a failed removal of the Eye would have
   pulled him into the fight on Confirm).
2. **BH9's replace is at C+426 with Chronos III, not at 200:** no route clears a cooldown and keeps the hive.
3. **No probe was added.** BH8's life is read from the lure and spawn lines over the whole 960 (the ask needed the wait
   anyway); Inferno's bar is UNREAD.
4. **The two counts' tests of update 5 and 6** (`r0_theSelftestCount`) read the LIVE count and are restated to 1002 across
   103; their documents are untouched.
5. **MS1 reads `rpg enchant pool`, not `rollstats`**, because `rollstats` prints no names (READ).
6. **FB2 binds the nearer body only** (the brief's 23/25 split is not the code's: see FB2).
7. **The rows cast the summon weapons under `class: mage`** and stage Summoner through the Build screen (the `class:` step
   refuses `summoner`).
8. **G7 AMENDMENT 1 (the seat, 2026-12-22), before any approval: eleven corrections, each at its row.** A1 BH7's bee is
   killed by `minecraft:starve` (a bee is FALL-immune; SAFETY lists the tag); A2 AB1's wound is 120, so no heal step is
   capped; A3 every term of FG1's, IN1's and RG2's sums (under FG1); A4 C7 reads `advance_time`; A5 four header comments
   of the scenario corrected (BH1's and BH7's `(14, -2)`, BH9's C+426, FB2's 21 ticks) and every header's coordinates
   checked against its summons by a script (`(dx, dz)` pairs per row, its control the pre-amendment file, which it caught);
   A6 the Summoner staging's re-pick, READ, beside LV1; A7 the lure's hold: BH3's targets REPORTED, LV2's bound (READ, beside
   each); A8 BT1's shot control bound as a clause; A9 RG1's plan from the content; A10 BH8's wait after the ask is 960; A11
   the two READs below and at ST1.
9. **`SelfTestWeaponIdsTest` cannot pass vacuously after the `keys` widening (A11 a).** The widening adds the file names
   under `content/keys` to the ids a `rpg give` may name (one file, `eye_of_enderman.yml`). An id in no folder is still
   reported: `aStepNamingAWeaponThatDoesNotShipIsReported` feeds `rpg give emberblade` (and a hold, a probe and a
   shift-click of it) through the same `unresolved` with the widened `fileNamedGearIds()` and requires exactly those four
   reports, while `rpg give iron_sword`, `shield` and `brawlers_gauntlet` report nothing; it ran green at this head. A
   `keys` folder with no file would only narrow the set back, and `rpg give eye_of_enderman` would then be reported.

## THE BOOT'S READINGS

(None yet. NOT RUN.)

### THE BOOT OF `4cfbfee5`, 2026-12-22: RUN. ALL 30 ROWS RAN AND NONE FAILED; 0 VOID, 0 SKIPPED; 23 SAME TO THE LETTER, 7 SAME IN WHAT THEY TEST WITH A WRONG WORD IN THE PREDICTION; 0 DAMAGE TO BEN

**Appended by the seat after the boot. Nothing above this heading was changed.** The lines above that say the gate is
not run were true until this boot. The seat booted and read it itself; every figure here is from the boot's own log
(`run/logs/latest.log`, 645380 = 645380 bytes, 4461 lines, copied and size-checked before anything else was read) unless
it says otherwise. His name and his id are written `<him>` here.

**Ben's "ready":** asked "Type "ready" when you want me to boot the test server for update 7's gate.", he typed, exactly,
*"reaaedy"*. The seat read it as "ready", said so to him, and booted.

#### THE CHECKLIST (C1 to C15), ticked

| step | what it printed |
|---|---|
| C1 | the seat's approval of `4cfbfee5` from origin (amendment 1, A1 to A11, read line by line; the gate then FROZEN); Ben's word above |
| C2 | `git ls-remote --heads origin gate/seventh-update` = `4cfbfee57caade5d8ff4476c52850a03c0c37217` = `git rev-parse HEAD`; `u7/bg-territorial` `95b5f9016cf76ca430d76ba25208911371fdc32c`; `git status --porcelain` 0 lines; CI by head commit: `4cfbfee5` two `build` runs `completed success`; `95b5f901` two success and one cancelled |
| C3 | `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still flagged; the sweep is not blind`; `swept 3205 files in the WORKING TREE (tracked + untracked, ignores honoured): 68 LF, 3137 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is mixed.` |
| C4 | `java.exe` count 0; `tail` count 0 |
| C5 | the baseline log copied, 309927 = 309927 bytes, `[Rpg] Build: ef3b9bb9` |
| C6 | `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-22-pre-seventh-update`: world 196 = 196 files, 207457683 = 207457683 bytes without `session.lock`; `plugins\Rpg` 340 = 340 files; his profile 405 bytes, SHA-256 `52e6340725f1fbffb117abbfc1d4adbb439be213e2219ff2d0797d63f927669c`, `schemaVersion` 6, `lifetimeXp` 712711; his builds file 1105 bytes, SHA-256 `68591f6f9b9f3701a6e3a1c11730194f22e59754dec1ff99fa168d62a3c97bae`, `schemaVersion` 4; `friends.json` absent |
| C7 | before, from C6's backup, the OVERWORLD's files (`world/dimensions/minecraft/overworld/data/minecraft/`): difficulty "normal"; `Data.Time = 22633314L`; `advance_time = 0b`, `fall_damage = 1b`, `mob_griefing = 1b`, `spawn_mobs = 0b`, `spawn_phantoms = 1b`, `keep_inventory = 0b`, `immediate_respawn = 0b`, `advance_weather = 1b`; `raining = 0b`, `thundering = 0b`; his player data `XpLevel = 2012`, `XpTotal = 6340`, `foodLevel = 12`, `Health = 32f`, `playerGameType = 0`, the overworld |
| C8 | the boot command was `./scripts/dev-server.sh --refresh-content`; before it the data folder held stale content (`fast_and_fungal` present, 54 enchants, the fungus `cooldown_ticks: 140`, shatter_step `element: fire`, no beehive); after it 63 enchants, `rapid_growth` present, `cooldown_ticks: 120`, `element: kinetic`, the beehive present |
| C9 | "BOOTING NOW" in its own message; the boot command went out in a later turn, started by a 40-second timer and by no word of Ben's |
| C10 | start mark 21:43:20.000; the deployed jar 21:45:59.828; `latest.log`'s first line 21:46:00; `Done (7.052s)!` at 21:46:07 in that log |
| C11 | R0 read at 21:46:27 with 0 `joined the game` lines; "R0 PASSED" sent in its own message; his first `joined the game` 21:58:06 |
| C12 | `SELFTEST RUN CAPTURED armour=4 offhand=0 class=mage accessories=[healing_tome(…),clump_of_gold(…),mana_necklace(…),-] discoveries=25 vanilla_total=6340 builds=[ranger/fire:…;melee/fire:…;mage/fire:…] …`; `setup START` and `setup DONE ticks=28`; `RUN FINISHED`; `RUN RESTORED xp=712711 cell=mage/fire gamemode=SURVIVAL held=0 mana=230.0 trace=false spawn_mobs=false time=1000 weather=clear blocks=11 blocksBack=1/1 mobsRemoved=0 orbsRemoved=0 keep_inventory=false immediate_respawn=false difficulty=NORMAL health=620.000 vanilla_xp=2012+0.503 spawn_phantoms=true … souls=0 vanilla_total=6340 discoveries=25 …` |
| C13 | 21:58:11 his `issued server command: /rpg selftest seventh-update`; `SELFTEST RUN START seventh-update rows=30 selftest=4cfbfee5`; the one ask, `BH8 ASK 1 question="Is the hive 4 blocks in front of you a bee nest block, with no pig in it or under it?" answer="yes" ticks=195`; the run ended 22:04:47 |
| C14 | his `/stop` 22:04:50, `Stopping server`, `Disabling Rpg`, `dev-server exited 0 at 22:04:51`; `java.exe` 0; the feeder `tail` (pid 1291, the seat's own) stopped, then the `tail` count 0. After, against C6's backup: difficulty "normal"; the overworld's rules file 0 lines different once sorted (59 values; the file's own order moved); `raining = 0b`, `thundering = 0b` (the two countdowns moved: `thunder_time` 39036 to 24506, `rain_time` 111264 to 96734); `Data.Time` 22633314L to 22655773L (22459 ticks of server time; `advance_time` still `0b`). His profile 406 bytes: `lastSeenEpochMillis` moved, `mana` 230.0 to 125.66, every other field equal (`schemaVersion` 6, `lifetimeXp` 712711, `health` 620.0). His builds file 1105 bytes: `schemaVersion` 4 to 5, the three cells equal to the backup's. `friends.json` created, 176 bytes: `schemaVersion` 1, 0 friendships, 0 requests, 1 name (his). His player data: `XpLevel`, `XpTotal`, `XpP`, `foodLevel`, `Health`, `playerGameType` and the dimension equal; `foodExhaustionLevel` 0.125 to 0.340; his position 0.6 of a block from the backup's (he moved between his login and his command); the recipe book equal as a set; one attribute more (`safe_fall_distance`, base 3) and one modifier more (`rpg:armor_bar_override`); the items, under WHAT THE LOGIN CONVERTED |
| C15 | over the run's lines: **0** `LOOP stopped name=.* dead=false`; **0** `REGEN untracked player=`; **0** `REGEN unpaid player=`; **0** `SUMMON end-failed`, `step-failed` or `start-failed`; **0** `LEVITATE end-failed`, `start-failed` or `EYE unpaid`. Positive controls: exactly **31** `SELFTEST seventh-update … START` lines (the setup and 30 rows) and **47** `SUMMON spawn` lines. Also 31 `DONE`, 0 `SKIPPED`, 0 `HURT`, 0 `WARN]`, 0 `ERROR]` |

#### PART A: EVERY LINE SAME

Read at 21:46:27 with nobody online (the log then 18635 bytes, 150 lines). R0a 1 (Paper 26.3-273); R0b 1; **R0c**
`[Rpg] Build: 4cfbfee5` once, HEAD `4cfbfee5`, tree `df07ff2665a70205a67a4659c5b30b84880921bd`, 0 status lines; **R0d** 10
of 10 pairs EQUAL (the scenario, 54798 bytes, and nine classes); **R0e** each of the 14 lines count 1, 0 `Skipping
malformed`, and beside them `Loaded 1 key item(s) [eye_of_enderman]` once, `Smelting Touch: 163 smelting inputs read, 0
named twice (the first kept)`, `Friends: loaded 0 friendships, 0 waiting requests, 0 known names`, `Friend command /friend
registered as [friend, rpg:friend, f, rpg:f]`; **R0f** count 1, the exact head (1002 scenarios across 103 gates) and the
exact tail (`…, sixth-update, seventh-update]`); **R0g** `PACK server=none required=false hash=absent` once, 0 PACK
warnings; **R0i** 0 warnings, 0 traces, 0 exceptions, 0 row lines, 0 key warnings (controls: 147 `INFO]` lines, 46 `[Rpg]`
messages, the Refusing control found 1); **R0k** 173 lines fed, 2 `[Server] PARSECHECK` lines, exactly 1 `<--[HERE]` (the
control's, `Expected double`), 0 `Unknown or incomplete command`, 0 `Incorrect argument`; the table's 170 commands equal
the scenario's 170 distinct commands (0 differing lines).

#### PART B: THE 30 ROWS

`<H>`, `<v4>` and the like stand for the bodies' ids. A tick written `C+n` counts from the row's own cast.

| row | verdict | what the log printed |
|---|---|---|
| BH8 | SAME | `HELD beehive BEE_NEST x1 … "Swarm III" … "Hive Health: 375" "Hive Duration: 48s" "Bee Health: 90" "Bee Damage: 12" "Attack Speed: 2.0s"`; `Slot 0 active: Swarm III (+18s Hive Duration).`; the hive `score=150 health=375.000 damage=0.000`; 8 bee spawns, one after each lure of C, C+120, …, C+840; 96 lure lines 10 apart, the last C+950; `SUMMON removed … cause=expired`; no ninth bee; the last probe: no pig, 8 bees. Ben's answer to the ask: "yes" |
| BH1 | SAME, wrong word | cooldown `base=600 … ticks=600`; mana 110.000 to 60.000; hive `375.000/375.000 entity=pig`, bee `90.000/90.000`; `SUMMON refused … weapon=bone_whistle verdict=REFUSED_FULL max=1`, "You cannot summon more (max 1)."; 5 bees (C, +120, +240, +360, +480); 60 lures 10 apart to C+590; lz1 `target=pig <H>`, lz2 `target=self` (REPORTED); 41 `SUMMON hit … authored=8.000 score=150 sent=12.000 … element=nature`, none on him, the hive or a bee; Sting: 11 bees `why=directed` at `<v5>`; at C+600 six release spawns BEFORE `removed … body=<H> … cause=expired`; 11 bee removals `cause=expired` at C+1200; `SUMMONPROBE none … store=0`; `ENTITIES BEE count=0`. **The wrong word is the row's clock:** Sting landed at C+215 (written C+175) and the two late probes at C+651 and C+671 (written C+591 and C+611). See THE KILL SETTLE |
| BH7 | SAME, wrong word | the bee `drops_cleared … entity=bee stacks=0 xp=0` then `removed … cause=death` ("Applied 40.0 damage to <him>'s Bee": A1's starve lands); no `why=directed`; hive `directed=none`; the hive `drops_cleared … entity=pig stacks=1 xp=0`, six release spawns, then `removed … cause=death`; the probe 7 bees, no pig. **The wrong word:** "the two `MANA` lines equal" read 60.300 and 60.600. The two reads are 6 ticks apart and mana regenerates 0.05 a tick; the click charged nothing |
| BH9 | SAME | `ARMOR slot=CHEST item=iron_chestplate`; `COOLDOWN … base=600 reduction=30 ticks=420`; the recast at C+426: the new hive, its first bee, then `removed … body=<old H> … cause=replace`, no bee between; the probe: one pig, the old four bees and the new one |
| LV1 | SAME | "Saved: Left = Levitate"; `CELL class=summoner element=water`; lz `target=self` before; `COOLDOWN start … key=levitate base=400 reduction=0 ticks=400 kind=active`; `LEVITATE start … ends_tick=<cast+160>`; mana 100.000 to 50.100 two ticks on; `INVIS present=true ticks=158 amp=0 particles=false`; speed 0.100 to 0.240; the reply holds `jump_boost … amplifier: 1b` and `invisibility`; `ENTITIES MANNEQUIN count=1`; `TARGET tag=lz … target=mannequin <body>`; 16 lure lines; `LEVITATE end … why=expired hits=0 recorded=0.000`; after: INVIS false, speed 0.100, "Found no elements matching active_effects", `MANNEQUIN count=0`, lz `target=none` then `self`. 0 `why=broken`, 0 `LEVITATE hit`, 0 `TIMEBOMB` |
| LV3 | SAME | after the staff's `DRIVE use … item=flint_staff`: `LEVITATE end … why=broken hits=0 recorded=0.000`; after `DRIVE attack Player#attack target=<t3>`: a second `why=broken`; 0 `why=expired` in the row |
| LV4 | SAME | `SUMMON spawn … summon=bone_whistle_wolf score=100 health=160.000 damage=23.000` three ticks after the cast; 0 `why=broken`; exactly one `LEVITATE end … why=expired hits=0 recorded=0.000` |
| TB1 | SAME | in order: `PLAYERHIT … source=decoy target=<v1> … element=fire sent=100.000 crit=false`, the same for `<v2>`, `TIMEBOMB … recorded=0.000 floor=100.000 dealt=100.000 victims=2`, `LEVITATE end … why=expired hits=0 recorded=0.000`; two `BURN add … dealt=100.000 share=0.300 added=30.000`; nothing naming c1 or him |
| TB2 | SAME | `LEVITATE hit … by=zombie amount=150.000`; `PLAYERHIT … source=decoy … sent=150.000`; `TIMEBOMB … recorded=150.000 floor=100.000 dealt=150.000 victims=1`; `LEVITATE end … why=expired hits=1 recorded=150.000`; `BURN add … dealt=150.000 share=0.300 added=45.000`. REPORTED, not predicted: vanilla answered the `damage` command on the body "Target is invulnerable to the given damage type" (the body takes nothing; our counter took the hit) |
| TB3 | SAME | in order: `LEVITATE end … why=broken hits=0 recorded=0.000`, the punch's own PLAYERHIT, `PLAYERHIT … source=decoy target=<v1> … sent=100.000`, `TIMEBOMB … recorded=0.000 floor=100.000 dealt=100.000 victims=1` |
| BC1 | SAME, wrong word | the picker's `SLOT 10 FIRE_CHARGE name="Time Bomb" … lore=["Changes Levitate" [gold]; "Adds 2 effect(s) at the end" [green]; "" []; "Fire Summoner Aspect" [red]; "Current" [green]]` (the gate wrote "Click to choose." for the picker's last line: the entry was already the chosen one, so it reads "Current"); the cell's `SLOT 21 … "Fire Summoner Aspect" [red]; "Click to change." [dark_gray]]`; 0 `"Kinetic Summoner Aspect"`. The name, see THE NAME'S WRAPPER |
| BS1 | SAME, wrong word | SLOT 11, 13, 21 and 28: every lore line as predicted, letter for letter (`"Fire Mage Ultimate" [red]`, `"Kinetic Mage Active" [white]`, `"Kinetic Mage Aspect" [white]`, `"Fragment" [white]`). The names, see THE NAME'S WRAPPER |
| BS2 | SAME, wrong word | `"Sunder Left" … "Cost: 30" … "Cooldown: 12.0 s" … "Kinetic Melee Active" [white]`; `"Recall Left" … "Cost: 35" … "Cooldown: 18.0 s" … "Kinetic Ranger Active" [white]`; `"Levitate Left" … "Cost: 50" … "Cooldown: 20.0 s" … "Kinetic Summoner Active" [white]`; the Water Mage's Left picker offering `"Shatter Step Left"`, then the cell as BS1's SLOT 13. The names, see THE NAME'S WRAPPER |
| BS3 | SAME, wrong word | `DRIVE click … slot=13 "Shatter Step Left" [white, yellow]` on `click: "Left: "`; `SCREEN BuildPickerMenu title="Choose an Active (Left)" [dark_gray]`; `SLOT 10 … lore=["Damage: 40" [gray, red]; "Cost: 30" [gray, red]; "Cooldown: 8.0 s" [gray, red]; "" []; "Kinetic Mage Active" [white]; "Current" [green]]`; 0 `AMBIGUOUS` in the whole run. The name, see THE NAME'S WRAPPER |
| SL1 | SAME | the Lantern, locked: `"Gear Score: 150"`, `"Fire"`, `"Summon Health: 240"`, `"Summon Damage: 45 x 3"`, `"Attack Speed: 2.5s"`, `"Kindle the Blaze Right-Click"`, `"Summons a blaze that fights beside you."`, `"Mark Left-Click"`, `"Uncommon Summoner Weapon" [green]`, no Fireball line or block; Fireball III: `"Fireball III" [yellow]` and the block `"Fireball Left Click (Riding)"`, `"Hurls a fireball where you look."`, `"Summoner Damage: 120"`, `"Cooldown: 5.0s"`; Blaze Train III: `"Blaze Train III"`, `"Blaze Train Left Click (Riding)"`, `"Charges for 2s, then dashes where you look for 4s."`, `"Summoner Damage: 82.5"`, `"Cooldown: 16.0s"`, no Fireball block; the Whistle `240`, `34.5`, `2.0s`, `"Bite Left Click (Riding)"`, `"Leap Jump (Riding)"`, `"Common Summoner Weapon" [white]`; the Seeds `480`, `75`, `1.0s`, `"Bolt Damage: 37.5"`, `"Bolt Attack Speed: 3.0s"`. 0 HELD lines hold `gear score /`; the control `gear score` hits 7 |
| EY1 | SAME, wrong word | `HELD ender_eye ENDER_EYE x1 name="Eye of Enderman" … lore=["Right click to open a Rift to the Dragon Fight." [gray]; "" []; "Rare Key Item" [blue]]`; `ITEMS material=ender_eye count=1 …`. The name, see THE NAME'S WRAPPER |
| FR1 | SAME | "You have no friends or friend requests yet." [yellow] after `/friend list` and after `/f list`; "No player known by the name NoSuchPlayerG7xq." [red] |
| MS1 | SAME | `Pool: attunement, looting, mana_siphon`; `Slot 0 active: Mana Siphon III (20% chance on a kill: +5 mana).` |
| SL2 | SAME | `summon=blaze_lantern_blaze score=150 health=240.000 damage=45.000`, probe `240.000/240.000`; `summon=bone_whistle_wolf score=150 health=240.000 damage=34.500`, `240.000/240.000`; `summon=mini_golem score=150 health=480.000 damage=75.000`, `480.000/480.000` |
| MK1 | SAME | `SUMMON spawn … damage=51.750`; six hits on `<zn>` `authored=30.000 score=150 sent=51.750`, no mark line; after the order, each hit on `<zf>`: `SUMMON mark … percent=30 empower=15 before=51.750 sent=65.250` then `SUMMON hit … sent=65.250` (six of each); 0 mark lines naming `<zn>` |
| AB1 | SAME | the wolf `health=120.000/240.000`; mana 60.600 then 63.600 sixty ticks on, no battery line between; after the refill six `SUMMON battery … discarded=1.000 per_mana=9.000 heal=9.000 before=… max=240.000`, 20 ticks apart, `before=` 120, 129, 138, 147, 156, 165; the last probe `174.000/240.000` |
| FB1 | SAME | `SUMMON ride-click-none …`; 0 `SUMMON fireball` lines of any kind; `RIDE dismount … reason=sneak` |
| FB2 | SAME | `SUMMON fireball … yaw=-90.00 pitch=0.00 aim=130.50 202.53 -3.50` from 106.50; `SUMMON fireball-burst … victims=1 amount=120.000`; `SUMMON hit … authored=80.000 score=150 sent=120.000 … element=fire`; `BURN add … dealt=120.000 share=0.300 added=36.000`; 21 ticks on `SUMMON fireball-refused … remaining=79`; one `SUMMON fireball ` line |
| MB1 | SAME | `Unique pool: mana_burn`; `SUMMON hit … authored=30.000 score=150 sent=45.000 … element=fire`; `BURN add … dealt=45.000 share=0.390 added=17.550` (every add in the row) |
| BT1 | SAME | the click at T: `SUMMON train-charge … charge=40 dash=80 tick=T`; T+20 `train-refused … remaining=300 phase=charge`; `train-dash … tick=T+40`; one `SUMMON hit … victim=<tt> authored=55.000 score=150 sent=82.500 … element=fire` and its `train-hit … before=82.500 sent=82.500`; `train-end … cause=complete struck=1 tick=T+120`; T+130 `train-refused … remaining=190 phase=idle`. The control: three `SUMMON shot` lines between the mount (T-61) and T (T-30, T-26, T-22). 0 shots between `train-dash` and `train-end`; 0 `train-hit` naming to. REPORTED: the blaze ended 40.00 blocks east of where it began the dash, in 80 ticks |
| FG1 | SAME | `PLAYERHIT … source=crystal_shard_staff/right_click target=<fga> … element=kinetic sent=16.000 crit=false triggerScore=100`; `PLAYERHIT … source=fragmentation/fragment target=<fgb> … sent=12.000`; `FRAGMENT split … enchant=fragmentation level=3 struck=1`; two PLAYERHIT lines in the row |
| IN1 | SAME | `ENTITIES BLOCK_DISPLAY count=0`; `COOLDOWN start … key=inferno base=6000 reduction=0 ticks=6000 kind=ultimate`; mana 110.000 to 30.150 three ticks on; `INFERNO cast … bodies=8 radius=6.000`; `BLOCK_DISPLAY count=8`; ten `INFERNO tick`, radius 5.600 down to 2.000 by 0.400, struck 2 at t = 20 to 80 and 1 after; ia 10 hits, ib 4, ic 0, each `sent=80.000 crit=false` with `BURN add … dealt=80.000 share=0.300 added=24.000`; `INFERNO end … t=200 cause=duration`; `BLOCK_DISPLAY count=0`; one `INFERNO cast` and one inferno cooldown line in the row. REPORTED: at the tenth tick he stood 0.024 nearer ia, and by the last probes about a quarter of a block nearer all three bodies, his view 0.4 of a degree off; no clause read it |
| RG1 | SAME | "Unknown enchant: fast_and_fungal" [red]; `Slot 0 active: Rapid Growth III (+3 Spores).`; one `COOLDOWN start … key=blast_fungus/right_click base=120` per press; six throws from x 104.500, six rests, six `detonate … cause=fuse`. The rests (x, z): (113.650, -3.500), (112.400, -5.665), (109.900, -5.665), (108.650, -3.500), (109.900, -1.335), (112.400, -1.335): mean (111.150, -3.500), 6.650 east of the throw at the same z; each 2.500 from the mean and each neighbour 2.500 apart, to 0.0001. One `PLAYERHIT … source=blast_fungus/right_click target=<rz> … element=nature sent=50.000 crit=false triggerScore=100`; 0 BURN. With no enchant: three of each line (REPORTED: the three rest on a triangle) |
| ST1 | SAME | `DRIVE break_block … was=IRON_ORE … broke=true now=AIR`; `ENTITIES ITEM count=1 radius=4 dying=0 types=[iron_ingot x1]`; with the enchant a locked candidate: `types=[raw_iron x1]` |
| ST2 | SAME | `DRIVE break_block … was=ANDESITE … broke=true now=AIR`; `ENTITIES ITEM count=1 … types=[andesite x1]` |

#### THE NAME'S WRAPPER (BC1, BS1, BS2, BS3, EY1)

The gate wrote an item's name with the colours of our own component: `name="Smolder Q" [gold, yellow]`, `name="Time
Bomb" [gold]`, `name="Vigor" [red]`, `name="Eye of Enderman" [blue]`. The dump printed `[white, gold, yellow] italic`,
`[white, gold] italic`, `[white, red] italic`, `[white, blue] italic`, and `[white, yellow] italic` where the gate wrote
`[white, yellow]`. READ: `SelfTestDrivers` prints `item.effectiveName()`, which is the name inside vanilla's own
hover-name style (the rarity's white, and the slant vanilla gives a custom name), and `SelfTestLines.styled` collects
every colour and any italic in that tree. It is the instrument's form on every item: all 127 `SLOT` and `HELD` lines of
this run carry it, and update 6's boot log prints `name="Blast Fungus" [white, green] italic` the same way. **The name is
not slanted in the game:** his own Blast Fungus, read from his saved player data after the run, stores `custom_name.italic
= 0b`. Every LORE line in the five rows is as predicted, letter for letter. The wrong word is the gate's.

#### THE KILL SETTLE (BH1)

A scenario step `cmd: "kill @e[…]"` is followed by a 20-tick settle (`SETTLED dying=0 ticks=20`). The gate's tick
arithmetic did not count it, so a row with a kill in its middle runs later than its written clock: 30 such settles in the
run (BH1 4, BH7 1, BT1 2, FB2 1, FG1 4, IN1 3, LV1 3, LV3 1, MB1 1, MK1 2, RG1 1, TB1 3, TB2 2, TB3 2). Only BH1 wrote
ticks that a mid-row kill moved, and no bound clause of BH1 depended on them: the hive's own lines (5 bees, 60 lures, the
release before the removal at C+600, the bees' removal at C+1200) are counted from the cast by the game, not by the row.

#### WHAT THE LOGIN CONVERTED (his own items, read from his saved player data before and after)

- **His Blast Fungus (gear score 400):** the enchant data `fast_and_fungal=0,cluster_bombs=3:1` became
  `rapid_growth=0,cluster_bombs=3:1` (the level kept: it was locked at 0 and is locked at 0; Cluster Bombs III still
  active); "Magic Damage: 483" became "460" and "253 x 3" became "230 x 3"; "Cooldown: 7.0s" became "6.0s"; and the lore
  gained his flair line, in three lines, word for word: "A sack of fast growing mushrooms picked" / "from the nether
  that, when charged with" / "mana, explode after a short delay."
- **Every other enchanted item he carries or wears** (five weapons, four armour pieces) moved `enchant_step` 2 to 6 and
  nothing else; the fungus moved it too. He holds no Blaze Lantern, pickaxe or Crystal Shard Staff on the test server, so those conversions were not seen
  on an item of his.

#### NOT TRACED

- His profile's `mana` reads 125.66 three seconds after `RUN RESTORED … mana=230.0`. The gate names `mana` as expected to
  move; why it is lower at the save than at the restore was not traced.
- His saved attributes gained the modifier `rpg:armor_bar_override` (absent from the backup). Not traced.

#### THE SEAT'S RULINGS ON THIS BOOT

- **All 30 rows stand as read. None failed, none is void, none is re-run.**
- **The seven wrong words** (BH1's clock; BH7's "equal" mana; the name's wrapper in BC1, BS1, BS2, BS3 and EY1, with
  BC1's picker line "Current") are the gate's, change no verdict, and the game was right in each.
- **Planned damage to Ben 0.000; damage read 0** (0 `HURT` lines in the run).
- **For Ben, seen in this run and not clauses:** with nothing to fight, all eight bees of BH8 stood at exactly the hive's
  spot at ground height; a lured mob read `target=self` once in BH1 between two lure passes (the hive pulls it back within
  10 ticks).
- **Still UNREAD by this gate, as its own text says:** the Eye's right click, screen, party check and pull; party glow;
  friends between two players; everything inside a dragon fight; Inferno's bar; lightning on a hive; every drop chance
  and Mana Siphon's grant.

## NOTES AFTER THE MERGE OF UPDATE 7 (#650, #651 TO #683, #684)

*Appended 2026-12-23 by the seat (the lead session). Nothing above this heading is edited.*

### A. THE SEAT'S RULING ON THE GATE (2026-12-22)

**GATE-seventh-update: RUN on `4cfbfee5` (readings `8f4c9a94`). R0 passed with nobody online, every line SAME. All 30
rows ran. No clause FAILED. 0 rows VOID, 0 skipped.** 23 rows read SAME to the letter. 7 rows read SAME in the clause
that tests and carry a wrong word in the prediction, each the gate's error with the game right, so by the failed-clause
rule no second boot was owed:

- **BH1**: its written clock ignored the 20-tick settle the driver adds after each `kill` step (Sting landed at C+215,
  written C+175; the late probes C+651 and C+671, written C+591 and C+611).
- **BH7**: "the two MANA lines are equal" read 60.300 and 60.600, six ticks of ordinary regeneration.
- **BC1, BS1, BS2, BS3, EY1**: the dump prints `item.effectiveName()`, so every name reads `[white, <our colours>]
  italic`, the game's own hover wrapper, where the gate wrote the bare colours. The names are not slanted in the game:
  they are stored `custom_name.italic = 0b`. BC1's picker line also read "Current" where the gate wrote "Click to
  choose." (state carried from TB3).

The one ask (BH8: is the hive in front of you a bee nest block with no pig showing) was answered "yes". Planned damage
to Ben was 0.000 and the run printed 0 `HURT` lines, 0 warnings and 0 errors.

**Ben's word for the boot was typed "reaaedy"; the seat read it as "ready".** His word for the merge, asked "Do you want
me to merge update 7 (pull requests #650 to #684) into master? If so, type "good to merge".", was "yes go ahead and
merge"; the seat read it as his merge word. Both readings are the seat's and are recorded so that they are visible.

### B. THE MERGE'S RECORD, AS THE SEAT READ IT FROM ORIGIN AFTER THE MERGE

**Ben's word:** asked "Do you want me to merge update 7 (pull requests #650 to #684) into master? If so, type "good to
merge".", he typed "yes go ahead and merge" (2026-12-22). No head moved between the ask and the chain: all 35 table
heads read EQUAL to the wire at 22:47, a minute before the chain started.

**Thirty-five squashes on `d29350c1`, in the line's own order, each with exactly one parent and no merge commit:**

| PR | squash | tree |
|---|---|---|
| #650 | `220f75ad` | `6c7281c3` |
| #651 | `475ebd08` | `5e55931e` |
| #652 | `7f0f29d0` | `2fdc7743` |
| #653 | `5e28e128` | `b1d04ef3` |
| #654 | `e00b5ff7` | `19730014` |
| #655 | `0c5aff36` | `89d86137` |
| #656 | `eb64669e` | `794a41e3` |
| #658 | `a625325f` | `e6aa7735` |
| #657 | `964471a8` | `84d4592a` |
| #659 | `e67511e4` | `10600a78` |
| #660 | `d735dbb3` | `213699e1` |
| #661 | `14425994` | `7fec30d2` |
| #668 | `d6b00af9` | `e5215d22` |
| #669 | `8b721bcf` | `349cc5ef` |
| #672 | `ed81bbec` | `478018e3` |
| #664 | `fcea0aa6` | `acc81899` |
| #666 | `b3af2a79` | `e5b319bc` |
| #662 | `d4e01762` | `0423940c` |
| #663 | `ae5f3fe5` | `ce764a56` |
| #665 | `40cc721a` | `09138187` |
| #671 | `5444a9cb` | `2a3c7e19` |
| #667 | `ad4adabf` | `3a0aa8d5` |
| #670 | `39696d80` | `f6adeab0` |
| #674 | `9d577e61` | `23ef795f` |
| #675 | `bdfe5753` | `f0b0530f` |
| #673 | `95d8468b` | `d4697bc3` |
| #676 | `794e0a06` | `55fa88c5` |
| #677 | `5ca243a8` | `bcb55382` |
| #678 | `6608f60e` | `056aae7b` |
| #679 | `5ee326b6` | `3eba386b` |
| #680 | `b40fdf9b` | `b4e3ee6a` |
| #681 | `4d9af162` | `6c92c3bc` |
| #682 | `18d12d4e` | `d7efab26` |
| #683 | `1d3df5dd` | `fae5a952` |
| #684 | `6dd9a77c` | `073716d0` |

`master` is `6dd9a77c2d59461dc487ae9a1dbcd64245469b7f` (866 commits); its tree
`073716d041acd5d9249ce3462b3c14c553aed932` equals `gate/seventh-update`'s at `8f4c9a94`, the required final tree of the
seat's merge approval. #650 needed no rebase (its base was master's tip). Each of the other 34 was rebased onto the
squash below it (`git range-diff`: every commit `=`; the tree EQUAL before and after), with its base moved to `master`
before the rebased head was pushed. The 35 subjects on master read EQUAL, line for line, to the 35 the seat had built
from the titles as read from the remote (`diff`, 35 lines).

**BEN'S CI-CARRIED RULE (2026-12-17) was used for 22 of the 35.** #650 was squashed on green checks read on its own
head. Twelve original heads carried one cancelled, superseded run beside their green ones (#669, #672, #666, #662,
#671, #667, #674, #675, #677, #681, #682, #683), so their CI was not carried: the chain waited for each rebased head's
own checks (`build COMPLETED SUCCESS` twice, on that head, 12 of 12). After the last squash the push run on `6dd9a77c`
read `completed success` before the bundle was built. (The push run on `1d3df5dd`, #683's squash, reads `cancelled`:
it was superseded by #684's squash within a minute.)

**THE CHAIN RAN ONCE, WITHOUT A STOP** (started 2026-12-22 22:48:32, complete 23:56:26; 0 `STOP` lines before "chain
complete" other than the subject check's own control cases, 0 CI re-runs, `gh.err` 0 bytes). The script is update 6's
with four lines changed (the header, the scratch path, the final tree, the control's PR number).
`scripts/check-absorbed.sh` itself gave every verdict: master had 831 commits before the first squash and 866 after
the last, so no step sat at the one size (800 commits) at which its here-string hangs in Git Bash, and the seat
executed it once on an unmerged branch before the chain (`control: PASS`, `NOT ABSORBED`, exit 1). **All 35 PR
conversations carry a verdict with its control line: 35 of 35 `control: PASS` and 35 of 35 `ABSORBED` at the PR's own
squash, counted in the chain's log before the delete** (the same pattern counted 490 `absorbed>` lines, so it can
match).

**Squash subjects were given explicitly for all 35.** **The bodies** were drafted by three read-only helpers from each
PR's body, its diff, the seat's log and the readings; the seat read all 35, checked every class and file a body names
against the tree at that PR's head (a scripted check; three names are not files at the head and each body says why:
`friends.json` is written at run time, `fast_and_fungal.yml` is deleted by #676, and the third, a test class for the
targeting seam, was named by the seat's brief for Levitate and never existed, as #667's body says), and checked a sample of content figures against the files. It changed two wordings:
#669's draft said the seat had corrected its "five enchants" claim to Ben, which it had not, and #670's had a stray
comma. **The one review a LIGHT PR owes after the boot** was done by the seat from origin for #650, #651, #659, #664,
#666 and #673: no defect.

**Clean-up:** #564 was pointed at `master` first (read back: `OPEN`, base `master`). Every one of the 35 PRs read
MERGED and no open PR was stacked on any of their branches (the three open PRs are the seat's own). Then the 35
branches were deleted on origin in one push (35 "deleted" lines; the wire read 39 heads before and 4 after: `master`,
`docs/seat-handoff`, `docs/merge-ci-carried`, `docs/seat-helpers`).

**The live bundle was built on `6dd9a77c`** by `./scripts/live-bundle.sh` (the seat ran it, 2026-12-22 23:57:56 to
2026-12-23 00:00:34, exit 0): plugin jar SHA-256 `8f65a9bd43ddf2057821d41db31b1e88f07231a68179fb91988a095755b60eb0`
(4899196 bytes), CHANGED from update 6's `8cdcbde4` (4531171 bytes). **Pack sha1
`66ad5c7350423898a116248d98333e78a4ff758a`, 32864 bytes, UNCHANGED** from update 6's bundle (zip SHA-256
`20a42082...`, the same): update 7 adds no picture and no model. `custom.jar` and the PacketEvents jar are
byte-identical to the last bundle's; Paper (`26.3.build.273-stable`) and PacketEvents (`2.14.0`) are its pins.
`SERVER-SETTINGS.txt` differs in one line (READ, by `diff`): the build id on its first line. So the live server needs
the plugin jar swapped and nothing else from the bundle: the pack file and `resource-pack-sha1` stay as they are. Ben
was told.

### C. OPEN FOR BEN, OR OWED (recorded, not acted on)

**What no boot read** (the gate's own list, for Ben to try by hand with two or three players): the Eye of Enderman's
right click, its confirm screen, the party ready check and the pull; party glow; friends between two players and the
login reminder; everything inside a dragon fight (the wave hunt, full-size Phages, the Mage's landing, the breath on the
Mage, gear score 350 on a real mob, a hive or a Levitate body in a fight); Inferno's timer bar and the look of its
fireballs; lightning on a hive; every drop chance (bee 1 in 20, Enderman 1 in 250); Mana Siphon's roll and grant; Swarm
and Territorial at levels I and II; a mob walking to a Levitate body and hitting it; the login conversion of a held
Blaze Lantern, pickaxe or Crystal Shard Staff (his test profile held none); and how anything looks in a client, except
the one thing BH8 asked.

**Ben's rulings of 2026-12-22, as built:** the Mage lands at least 16 blocks out ("16 is fine for now"); Mark adds to
Empower ("They add"); Time Bomb has no ceiling ("No ceiling for now"); Time Bomb's line reads Fire ("It is fire");
Arcane Battery does not count Mana Siphon's mana ("No for now is fine").

**Asked and not answered, so shipped as built:**
- Other attacks (the melee sweep, cones, summons, the Blaze Lantern's burst, Ignite chains, the void pull) still spend
  themselves on a boss that cannot be hurt.
- A player's own Harming potion still heals the undead Mage, and Instant Health or Regeneration still heals the dragon.
- Inferno's ring keeps its full height as it shrinks.
- Rapid Growth's polygon grows when he throws from a jump, and aimed steeply down it lands round his feet.
- A recast before the hive's time is up releases no Territorial swarm (his answer was "Whenever the hive ends").
- Whether the hive should hold a lured mob more firmly (a visible player can be re-targeted between 10-tick passes).

**The seat's own error, to tell Ben:** it told him "The Summoner's Common pool now has five enchants". That is true of
the Mini Golem Seeds only; the Bone Whistle and the Blaze Lantern have six (they also carry Soul Bond). He was told on
2026-12-22, while the merge chain ran.

**Placeholders.** Every name, number, word and look Ben did not give ships as a dated seat placeholder, and each squash
body lists its own under "Placeholders" or "Open for Ben". The largest groups: the Beehive (rarity, material, mana
cost, ability names, lure and guard radii, which ends make bees vanish); Levitate (lure radius, right slot, every
projectile ending it); Inferno (cooldown, mana cost, bar text, height); the Eye's screens and every line they print;
the friends' 24 lines and the limit's counting; the Build screen's footer words and its green and red rule; every new
enchant's icon and tooltip line. No flair line was written by anyone but Ben: his Blast Fungus line is on the item
word for word, and the Beehive ships with none.

**Not traced:** his test profile's `mana` read 125.66 at the save, three seconds after the run restored 230.0; and his
saved attributes gained a modifier `rpg:armor_bar_override`. Neither was a clause of the gate.

**What the live server needs:**
- The plugin jar only; the pack is unchanged (section B).
- No way back: update 7 stamps a player's builds file at schema 5 the first time he saves in the Build screen, and
  update 6's jar refuses schema 5. Back up `plugins/Rpg` before the swap.
- Content that does not follow the jar must be replaced by hand: an old `fights/dragon.yml` lacks three required keys
  (`settings.mage_min_landing_distance_blocks`, `waves.hunt_recheck_ticks`, `waves.stage_at_spawn`) and the whole fight
  is refused; an old `loot/world/drops.yml` has no Enderman or bee rule, so the Eye and the Beehive exist and never
  drop; the old `blaze_lantern.yml` and `bone_whistle.yml` are skipped as malformed (no `riding:` block).
- At each player's first login: a held Blaze Lantern's ridden fireball is locked until its owner unlocks Fireball; a
  Blast Fungus's Fast and Fungal becomes Rapid Growth at the same level; a pickaxe gains Smelting Touch, locked, and
  its Fortune moves to a Common column; a Crystal Shard Staff gains Fragmentation, locked; armour enchant names turn
  white. A new `friends.json` appears in the plugin's data folder.
- If `friends.json` cannot be read at a startup, nobody is a friend that session and only the server log says so.

**Owed by the next stack (the tidy queue, from the reviews of update 7):** the scan-only wiring pins of the summon
enchants, the Eye and party glow; `BATTERY_STEP_TICKS` and four Beehive constants that live in Java; `removeAll`
clearing `hiveOrders` but not `hiveClocks`; `trainsDropped` emptied only by a discard; a stale `heard` entry after a
quit in party glow; two false comments in `PolygonSpread`; a comment about Fragmentation on the `SCORCH_BOOST` line;
`NumberChange.better()` on a change of zero; tests built with the one-argument `AspectLoader`; Mana Siphon's hand read
has no executed test; the stale selftest and PLAYTEST lines each body names. Each is in its PR's squash body.

**Owed by the next gate's writer:**
- A scenario `cmd: "kill ..."` step adds a 20-tick settle; a row's written clock must count it.
- The dump prints a name inside `[white, <colours>] italic`; predict that shape, or predict the lore lines only.
- Two mana readings taken ticks apart are never "equal" while regeneration runs; predict a band or stop regeneration.
- A bee is immune to fall damage (the jar's tag); a staged kill of one uses a world hit with no attacker (`starve`).
- A row that needs a second player is not a row: the Eye's pull, party glow and friends stay on the by-hand list until
  the driver can stand in for one.

## NOTES AFTER THE MERGE OF #685 AND #686 (THE EYE OF ENDERMAN STOPS DROPPING)

*Appended 2026-12-23 by the seat (the lead session). Nothing above this heading is edited.*

**Why.** Within the hour of update 7's merge Ben wrote: "one issue i just thought of, I do not want the dragon fight
accessable yet. Set the Eye of Enderman drop chance to 0%". A chance of 0 is refused by the drop rule's own check, so
#686 removes the Enderman rule from `loot/world/drops.yml` and keeps it, as it stood, in a comment there, to be put
back on his word. The Eye, its screens, the ready check and the fight are unchanged. The only doors left are op-only:
`/rpg give eye_of_enderman`, and `/rpg fight rift` on a dev server.

**The boot (LIGHT, nobody logged in, on Ben's "ready").** On `1022bc21`: `[Rpg] Build: 1022bc21`; `Loaded world drops
'drops': 17 rules for 17 sources`, its mob sources bee, blaze, piglin_brute and skeleton; `Loaded 1 key item(s)
[eye_of_enderman]`; 0 `Skipping malformed`; 0 warnings in 129 lines; 0 joins. Two steps did not go as written, both
the seat's: "BOOTING NOW" went out in the same turn as the boot command, and the line-ending sweep was cut off twice
by the seat's own time limits before a third run read `control: PASS` and `CLEAN` (11 minutes; why it was slow was not
traced). **No boot has killed an Enderman:** that it drops nothing is read from the loaded rules and the unit tests.

**The merge (Ben: "good to merge", 2026-12-23).** Two squashes on `6dd9a77c`, each with one parent:

| PR | squash | tree |
|---|---|---|
| #685 | `4b78b461` | `76b12a03` |
| #686 | `c109fe74` | `cce59ca2` |

`master` is `c109fe74b7ed1121685b75dbdf26fd6973097253`; its tree `cce59ca2169a608c7ae8a59bb081f68387166a4a` equals
`u8/a-eye-drop-off`'s at `1022bc21`, the required final tree. #685 was squashed on its own head's checks; #686's CI
was carried (both runs on its original head `completed success`, the rebased tree EQUAL). The chain ran once with no
stop; both PR conversations carry `control: PASS` and `ABSORBED`; master's push run on `c109fe74` read `completed
success`. #564 was pointed at `master` before the two branches were deleted (wire: 6 heads before, 4 after).

**The live bundle was rebuilt on `c109fe74`** (2026-12-23, 02:04:59 to 02:08:39, exit 0): plugin jar SHA-256
`dc9b2722ae698189549c5a427b4a625ef6a8ec7d0e052df73616bfbdcc796460` (4899689 bytes), CHANGED from the bundle of
`6dd9a77c` (`8f65a9bd`, never put on the live server). Pack sha1 `66ad5c7350423898a116248d98333e78a4ff758a`, UNCHANGED.
Read in the jar itself: `drops.yml` has 17 rules and none names an Enderman (control: the same search finds the bee).
**This jar replaces the one section B above describes; everything else section C says about the live server stands.**

**Open for Ben:** the patch notes drafted for update 7 still announce the Eye of Enderman as an Enderman drop; and
when he wants the fight open, the rule goes back from its comment (a content change with a count restated in five
tests, not a number change).
