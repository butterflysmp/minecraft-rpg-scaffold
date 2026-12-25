# GATE — THE EIGHTH UPDATE: THE TATTERED BOW, THE BOWS' QUIVER, THE CROSSBOWS' FREE RELOAD, HAZE, GUNSLINGER, THE OVERGROWN TOTEM, THE RUSTY SWORD, THE ROTTEN SCEPTER, THE WOODEN BUCKLER (2026-12-24)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of update 8 (the seat's brief "G8", 2026-12-24). **Every prediction below was written before any boot.** No boot without
the seat's approval from origin and Ben's own "ready".

**Ben's word on it (2026-12-24, in the seat's dialog, quoted by the seat's brief):** asked whether his crossbow magazine
rework goes into update 8 or update 9, he chose **"Update 9 (Recommended)"**, whose text read: "Update 8 is closed as it
stands and goes to its gate and merge; the magazine rework is the first piece of update 9."

**THE STACK** (each on the one below it, joined by merge commits into one line): `master` `c109fe74`; the notes PR #687
(`docs/eye-drop-off-notes`, `4360f723`); #688 (the Dragon Fight's stats message); #689 (the Wooden Buckler); #690 (Haze);
#691 (bows refill); #692 (the free crossbow reload); #694 (the Rusty Sword); #695 (the Tattered Bow); #696 (the Rotten
Scepter); #697 (the Overgrown Totem); #693 (the Lapis Staff's cooldown); #698 (Gunslinger; `/rpg cast` for operators only),
whose tip is `u8/l-gunslinger` `23e60907`; and this branch, **`gate/eighth-update`**, on it. None of the eleven has been
booted.

**NOT ROWS, said first:**
- **#693** (the Lapis Staff's cooldown, 24 to 16 ticks) is a pure number change. Ben, 2026-12-20: *"Skip gates for pure
  number changes"*. No row binds anything of it.
- **The non-op half of `/rpg cast`** (#698): it needs a second player who is not an operator.
- **#688**, the Dragon Fight's stats message: it needs a fight, and no fight is started by this gate. All of it is UNREAD
  below.
- **#694, #695, #696, #689 are LIGHT:** their rows (RS, TB, RC, WB) serve as their boot review.

**WHAT THIS BRANCH ADDS:** this document; its scenario `paper/src/main/resources/selftest/GATE-eighth-update.yml` and its
`index.yml` entry; `GateEighthUpdateCommandTest` and `GateEighthUpdateNumbersTest`; the shared tests' counts (103 to 104
gates, 1002 to 1036 scenarios) in `GateDocumentSectionsTest`, `ScenarioFileCaseTest`, `SelfTestScenariosTest` and
`UnboundedKillLintTest`; `r0_theSelftestCount` in `GateFifthUpdateNumbersTest`, `GateSixthUpdateNumbersTest` and
`GateSeventhUpdateNumbersTest`, which read the LIVE count (their documents keep their own, as run); `BuildLoreTest.FROZEN`,
which lists this file because its rows click Build cells by their labels; one dated block in `docs/PLAYTEST.md`. **No
driver and no probe is added.** No other main source changes.

**GAME MODE: SURVIVAL THROUGHOUT.** No row is read in creative. The run refuses any other mode (`SelfTestGuard`, READ).
Every AUTO reading is a reading of the SERVER, never of the client.

**BEN'S TIME (an ESTIMATE from the scenario's own waits, `GateEighthUpdateNumbersTest.bensTime_theWaitsClock`, EXECUTED):**
`/rpg selftest eighth-update`: **The waits sum to 3255 ticks** (162.75 s), by family:

| family | ticks |
|---|---|
| setup | 20 |
| TB | 113 |
| BQ | 427 |
| BF | 390 |
| HZ | 493 |
| GS | 654 |
| OG | 873 |
| RS | 52 |
| RC | 219 |
| WB | 14 |

**AND THE RUN'S UPPER BOUND, 4510 ticks (225.50 s):** the waits, plus 27 `kill` steps at the settle's cap of 40 ticks
(1080), plus 35 scenarios at 5 ticks each for the row-start and row-end waits (175) (EXECUTED from the file and from
`SelfTestStaging`'s own constants, `GateEighthUpdateNumbersTest.a1_theRunsUpperBound_andTheNight`; THE CLOCK says what each
is). So the run itself is about 3 to 4 minutes; the ask holds it until he answers, for at most 1200 ticks (60 s) more; with
his login and the typing, **about 7 minutes of Ben's time** (an ESTIMATE; the bound is executed). Under the brief's 15
minutes, so no family is offered for cutting.

**THE ASK: ONE, TB-ASK, inside TB1,** the first row, while the Tattered Bow is in his main hand and night vision is on (the
setup's night is dark; the effect is cleared right after the answer). The question, word for word: **"Does the item in your
hand look like a bow, and not like a purple and black cube?"** (the step is `ask: "1 1200 yesno Does the item in your hand
look like a bow, and not like a purple and black cube?"`; `yesno` appends its own answer instruction, READ, `SelfTestAsk`).
"Yes" is the pass; one word answers it. **No reading at all is UNREAD, not failed** (the seat's pre-ruling). It reads the
PACK on his client: CARRIED STATE C8b says how it gets there, and a "no" with C8b unread is VOID, not failed.

## THE ONE BOOT: ONE COMMAND

1. PART A, nobody online: R0.
2. **`/rpg selftest eighth-update`**, typed by Ben ALONE. Every row is AUTO, driven, staged by itself, on the pad.
3. Then `/stop`, and nothing else.

No frozen scenario is run by this boot, and none is edited.

## WHAT THE RUN LEAVES MOVED (READ, `SelfTestSnapshot`: none of these is saved or restored)

- **HIS QUIVER.** Its count and its refill progress are not captured by the snapshot (READ). The rows set it many times
  (`rpg rounds`) and shoot from it. **After the run it refills itself, 2 arrows a second, whatever he holds, to his size**
  (24, or more with Expanded Quiver on his own leggings), so within about 12 s of the last bow row it reads full. His own
  count from before the run is gone, and is worth nothing: it would have filled too. The progress toward the next arrow is
  never saved (READ, `PlayerQuivers`), at most half a second of refill.
- **WHAT HIS LOGIN CONVERTS** (READ, `EnchantConversion`): `CURRENT_STEP` is **6** at `master` and **6** at this head. **This
  stack adds no step.** If he has joined on update 7 since it was deployed, his items are stamped 6 and nothing converts. An
  item still below 6 (one that was in a chest, or a player who has not joined since) runs steps 3 to 6 as GATE-seventh-update
  describes, once. **No held weapon gains Haze** (Ben, 2026-12-23: "New weapons only"): a Whisper of the Void or a Dragon's
  Plume he already owns keeps its enchants as they are.
  - **A Buckler he already holds reads "Wooden Buckler" after he joins:** the join re-mints every piece of our gear in his
    inventory from the loaded content (READ, `GearRefresher.refresh`, which resolves the shield by its id, `buckler`,
    unchanged, and rebuilds it), so the name is the content file's. One in a chest changes when it is next in his inventory
    at a join or a `/rpg refresh`. Its wear and enchants are kept.
  - **A bow he already holds keeps Deft Hands at its level, with its new meaning:** +1, +2 or +3 arrows a second while that
    bow is in his hand (READ: the item stores the enchant's id and level only; the numbers are `deft_hands.yml`'s
    `bow_refill_by_level`). A bow's old reload stamps are never read again (READ; held by
    `PlayerQuiverWiringTest.aBowsOldQuiverKeysAreNeverRead`).
  - **A crossbow he holds mid-reload finishes with the count it was stamped with** (READ, #692; held by
    `ReloadRulesTest.aReloadStampsTheWholeGapAndFinishesFromTheStamp`). A stamp made by update 7 with too few arrows loads
    that smaller number once; the next reload is whole.
- **SAVED FIELDS.** The profile's `quiver` count is the same whole number under the same key as before (READ). The refill's
  progress is not saved. The reload's two item stamps keep their keys. Nothing else is added or dropped: `git diff c109fe74
  HEAD -- storage` is EMPTY (EXECUTED). **Update 7's jar on a player saved by this boot:** it loads him (same schemas); his
  quiver count is read as before, and his bows would need a left click and arrows again; an item minted by this stack (a
  Tattered Bow, a Rusty Sword, a Rotten Scepter, an Overgrown Totem) would be an unknown weapon id there, and Haze an unknown
  enchant that grants nothing (READ of the id lookups). The run removes every item it gives.
- **SCHEMA STEPS: none.** `PlayerProfile` 6 and `PlayerBuild` 5, the same at `master` `c109fe74` and at this head (READ).
- **His food level and exhaustion** (only saturation is put back).
- **His vanilla statistics and advancements.** HZ1 to HZ4 kill zombies by his arrows, so his own kill and damage counts
  move. **Which advancement, if any, is UNCHECKED.**
- **His cooldowns** are cleared at every row start and are not put back.
- **Night vision** is given and cleared inside TB1; the snapshot does not hold effects (READ), so an abort during the ask
  leaves it for at most 90 s.
- **A Gunslinger running at an ABORT is not ended by the run's end** (READ: `SelfTestRun.end` does not call
  `RapidFireService`). It ends itself 120 ticks after its cast. GS1, GS2 and GS3 each wait out their own
  (`GateEighthUpdateCommandTest.gunslingerIsOverBeforeItsRowEnds`), so a run that is not aborted leaves none.
- His level and Lifetime XP, armour, inventory, accessories, class and element, builds, mana, souls, saturation,
  max-summons base, the trace switch, night, weather, difficulty and the gamerules the setup sets: put back (READ,
  `SelfTestSnapshot`). No block is placed.

## UNREAD HERE, AND WHAT HOLDS EACH

Every test named here is a file at this head (`GateEighthUpdateCommandTest.everyTestTheGateNamesExists`).

- **#688, the Dragon Fight's stats message: ALL OF IT.** WHY: only a fight's end prints it, and no fight is started. READ:
  no dev route prints it for a staged tally; `/rpg fight` with no fight answers `No fight fixture is running.` Held by
  `FightStatLinesTest.theMessageIsPinnedWhole` (the header and every line, word for word), `FightStatsTest` (who is
  credited), `FightStatsEndTest` (once, and its log), `FightStatsWiringSourceTest`, `FightWavesWiringSourceTest` and
  `FightDeadEntrantTest`.
- **#689:** the renamed item re-minted at a login (his login; `BucklerContentTest`, and GearRefresher READ above).
- **#690, Haze:**
  - what another player sees, and a player kill (a second player; `HazesTest.h2_onlyACountedKillWithHazeActiveStartsIt`);
  - a kill with another weapon in hand, and a spectator (`HazeServiceTest.h2_whatStartsNone`,
    `HazeServiceTest.h2_aSpectatorStartsNone`, `HazeWiringTest.theHandReadIsTheMainHandAndNotABrokenWeapon`);
  - **HZ3's other half, an arrow fired BEFORE the kill that lands during Haze carries no +30%.** WHY: a driven release needs
    him to re-aim between two arrows, and an arrow crosses 10 blocks in about 4 ticks, so two arrows in flight with the
    killing one landing first cannot be told apart by a named field. Held by
    `HazesTest.h4_theFiringThatEndsTheHazeCarriesTheBonus_andNoOther`.
- **#691, the quiver:**
  - **BQ2, the count holds through a draw.** WHY: `release:` hands the server a finished draw of N ticks; it never puts him
    in the using state the refill pass asks about, so two readings "inside a draw" would be readings outside one. A driver
    would have to hold a real use of the bow for N ticks. Held by `QuiverRefillTest.aDrawPausesItAndKeepsTheCredit`,
    `PlayerQuiversTest.thePassRefillsOneArrowAtATimeAndNoneWhileHeDraws` and
    `QuiverRefillSystemTest.onlyABowOfOursPausesTheRefill`.
  - the hotbar counter's drawing (a client's; `NexusMirrorWiringTest`); a join or a respawn in the leggings (a relog, a
    death; `PlayerQuiversTest.aJoinInExpandedQuiverLeggingsLosesNothingBeforeHisGearIsRead`); two players.
- **#692, the free reload:** a crossbow caught mid-reload by the update (his login; `ReloadRulesTest`); the Extended Mag
  first-reload quirk (a known defect, not bound).
- **#693:** no row (Ben's rule); `MageBalanceAndLoreTest` pins the value.
- **#694, the Rusty Sword:** the sweep, and its real swing rate in his hand (his hands; `RustySwordContentTest`).
- **#695, the Tattered Bow:** the pull picture and when it looks fully drawn (a client's drawing; `BowModelsTest`,
  `WeaponModelsPackTest`); the pack warning that names it (a non-dev boot; `ServerPackCheckTest`).
- **#696, the Rotten Scepter:** the bolt's colours, and whether it shows past 32 blocks (his eyes; `RottenScepterContentTest`).
- **#697, the Overgrown Totem:** the switch in front of mobs that HIT him, `switched:damaged->targeting` (a hit on him;
  `VanguardLeavesItsPostTest`); its look beside the Mini Golem (his eyes; `OvergrownTotemContentTest`); its death, a quit
  and a world change (`SummonVanguardWiringTest.theRemovalsAreKindBlind_andASummonNeverTakesAVanillaTarget`).
- **#698, Gunslinger:**
  - a non-op refused, and the tab-completion (a second, non-op player; `CastPermissionTest`);
  - a death, a quit and a DOWN ending it (`RapidFireServiceTest.aDeathAndAQuitEndItAtOnce_silently_andTheTimerThenDoesNothing`,
    `GunslingerWiringTest.theStoneStartsIt_andHisDeathHisQuitAndTheStopEndIt`);
  - the two visuals' look and sound (his eyes and ears; `GunslingerContentTest`);
  - a held Boltor's real 12-tick step (a client's hold; `GunslingerTablesTest.theCrossbows`);
  - the Dragon's Plume under it (the seat's ruling: numbers only; full force at 20 ticks without and 14 with, EXECUTED,
    `GateEighthUpdateNumbersTest.gs_thePlumesSteps_noRow`; `GunslingerTablesTest.theDragonsPlumeLetGoAsItEnds`).

## FROZEN ROWS THIS STACK MAKES STALE

Not edited: a gate that has run is a record. Found by search over `docs/gates/` and the scenario files at this head, each
pattern first seen to hit a line known to hold it. **Re-running one of these rows as written would fail on the prediction,
not the game.**

- **#692, a reload that takes something from his inventory, or is refused for lack of it:** GATE-breacher BR6, BR7, BR8;
  GATE-breacher-rework BR7R2; GATE-ranger-rework EX2; GATE-vanilla-bows VM4, VM5; and the older hand rows of
  GATE-quiver-ammo and GATE-quiver-feedback about arrows spent on a reload.
- **#691, a bow that reloads** (its `reload:` step now fails loudly and says why, READ, `SelfTestDrivers`), a scan of every
  scenario for a `reload:` step with a bow held: GATE-player-quiver PQ2, PQ6; GATE-player-quiver-R PQ6R; GATE-ranger-rework
  RR2, RR3, RR4, DR1 to DR5, RH1; GATE-slingshot MR1; GATE-slingshot-R MR1; GATE-vanilla-bows VX4. By text: the bow hand
  rows of GATE-plume-release, GATE-quiver-feedback and GATE-quiver-ammo; every reading of a bow's 60- or 160-tick reload,
  Chainmail's cut on a bow and Deft Hands' percent on a bow (GATE-player-quiver, GATE-player-quiver-R); and any row that
  binds a bow's quiver count more than half a second after it was set (GATE-player-quiver PQ3, PQ4, PQ7 and PQ7R): it now
  climbs.
- **#698, `/rpg cast` typed by a player who is not an operator:** GATE-build-stone ST15; GATE-build-storage BS6 and BS8;
  GATE-build-screen BB13. The scenarios `GATE-dragon-blink.yml` and `GATE-dragon-shot.yml` type it as the player who started
  them: he must be an operator.
- **#698, a Ranger's Active picker with one class-wide ability:** GATE-recall and GATE-melee-cell (the Ranger's picker and
  defaults), GATE-seventh-update BS2 (a Ranger dump); each now lists Gunslinger too.
- **#693, the Lapis Staff at 24 ticks or 1.2 s:** GATE-second-update CL1 (`base=24`, and its cooldown notice's count). Older
  rows read it at 20 (GATE-true-tooltips) and were already stale.
- **#689, "Buckler":** GATE-fourth-update names it in prose only; no row reads its name.
- **The `Loaded …` lines:** every earlier gate's main line (111 documents: 35 abilities, 85 visuals, 64 enchants, 49 weapons
  now), its summons line (19 documents: 6 now), its world-drops line (5 documents: 17 rules now, since #686), its selftest
  count, and its pack line (9 documents quote a `PACK file=` line; the sha1 is new with #695).

## THE CLOCK (READ)

- Every wait is a real wait on his own scheduler (`GateSolarDivergenceNumbersTest.clock` sums them). **What else costs
  ticks** (READ, `SelfTestRun`): **every `kill` step is followed by a settle** (`settle(0)`), which polls once a tick until no
  dying body is within 48 blocks, at most `SETTLE_CAP_TICKS` (40), and logs `SETTLED dying= ticks= first=`; **every row** waits
  `LEFTOVER_WAIT_TICKS` (2) after its start's clean and `ROW_END_TICKS` (2) and `ROW_END_REDRAIN_TICKS` (1) after its last
  step; and the ask holds the run until he answers. Every other step this file uses runs in the tick of the step before it,
  but the setup's `pad`, which waits for its own teleport, before the night is counted.
  **Not in the bound, and it has no cap:** a row's start teleports him back to the stand and goes on once that teleport has
  completed, one tick later at the least (`PaperScheduler.onEntity`).
- **Where a kill's settle falls inside a row, not at its end:** only RC3 (rf, before rx is staged). It lengthens that row's
  gap and moves no prediction.
- **THE REFILL PASS** (`QuiverRefillSystem`, one task a tick over every player) counts credit: rate 2 adds an arrow every 10
  ticks. A full quiver banks nothing, so each BQ row sets the quiver to 24 first, waits 2, and sets its figure: the credit
  then starts at 0 (READ, `QuiverRefill.tick`; `QuiverRefillTest.nothingIsBankedWhileFull`). Whether the first pass runs on
  the tick of the command or the next moves every gain by the same one tick: **the rows bind the DIFFERENCES between the
  `QUIVER refill` lines' `tick=` fields and the counts, never a first tick**; the counts after the wait are the same for any
  wait from 41 to 49 ticks (EXECUTED, `bq_theRefill_theRates_theCap`), so a one-tick phase cannot move them.
- **A driven click lands another entity's scheduled tasks one tick sooner** (the seat's note). The golem's goal decides every
  other tick by its own clock; OG2 binds the difference of two of its own hit lines, both written by the goal, never one of
  the click.
- **A stone press resolves one tick late** (READ, `StoneCaster`): Gunslinger's cast lands at the press + 1. T, in the GS rows,
  is the `t=` its own start line prints. Every read after the press waits 3.

## WHAT BEN TYPES

**PART A needs nothing from Ben, and he is not online for it.** Then, after "R0 PASSED": **he logs in, accepts the resource
pack if his client asks, and types `/rpg selftest eighth-update`.** A line tells him to keep his hands off and that one
question comes first, about the bow in his hand. He answers it with one word. The rows change his level and class, open the
Build screen and pick his abilities, give him bows, crossbows, a slingshot, swords, a scepter, a totem and seeds, shoot
zombies east of him, make him invisible for up to 4 s at a time, put leggings on him and take them off, and summon two kinds
of golem. A last line says the gate is done. Then `/stop`.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

C1. The seat's approval of this gate from origin; Ben's own "ready".
C2. **The heads:** `git ls-remote --heads origin` for `u8/l-gunslinger` and `gate/eighth-update`, each EQUAL to what the seat
    diffed; CI green on each head by its head commit. `git status --porcelain` prints nothing; `git rev-parse HEAD` equals
    `gate/eighth-update`'s.
C3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
C4. **No JVM:** the `java.exe` count is 0 (a killed dev server leaves two `java.exe` holding the jar); `tail` 0.
C5. **The baseline log** copied before the boot rotates it, sizes equal, its `[Rpg] Build:` line quoted.
C6. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-eighth-update`, with file and copy counts; his profile file's SHA-256, its
    `schemaVersion` (6), `quiver` and `lifetimeXp`, and his builds file's `schemaVersion` (5), read again after.
C7. **The world's saved difficulty, time and weather, before and after.** The world's own saved difficulty wins over
    `server.properties` (it read PEACEFUL once and voided two runs); read it and, if it is peaceful, set it before the run.
    The setup sets difficulty normal, night and clear, and the snapshot puts each back. **The `fall_damage` gamerule and the
    overworld's `advance_time`, before and after, READ and recorded.** Every row needs night. **TB1 sets the
    time to 18000 again right after the ask,** so his answer's wait takes nothing from the night. With `advance_time` on, the
    run's upper bound from that step to its end is 4225 ticks (EXECUTED, `a1_theRunsUpperBound_andTheNight`), so it ends by
    22225, before 23000 (the brief's line for the night): **a margin of 775 ticks**, or 23 ticks for each of the 33 row starts
    still to come, whose teleport has no cap. The snapshot puts the world's time back (READ, `SelfTestSnapshot`: read at the
    start, `setTime` at the restore). If `advance_time` reads on, the booter says so, and any zombie seen burning VOIDS its
    row.
C8. **THE CONTENT IS MADE THE JAR'S: the boot command is `./scripts/dev-server.sh --refresh-content`.** READ, the script:
    it deletes `run/plugins/Rpg/content` only, so the plugin copies every content file fresh from the jar; players, config
    and the world are kept. **WHAT A BOOT WITHOUT IT WOULD PRINT, from a data folder that still holds update 7's files**
    (`saveResource` never overwrites one; a file the folder lacks, such as `gunslinger.yml`, is still copied):
    - **the old `weapons/breacher.yml`** (`ammo: cobblestone`, `ranger_exception: other_ammo`): `Skipping malformed weapon
      'breacher.yml': weapon 'breacher' declares ammo: cobblestone; no weapon reloads from the inventory, so remove the key`;
    - **the old `weapons/bow.yml`, `gilded_bow.yml` and `whisper_of_the_void.yml`** (`ammo: arrow`): the same words with
      `arrow`; **the old `short_bow.yml`, `dragons_plume.yml` and `withered_shortbow.yml`**: `Skipping malformed weapon
      '<file>': weapon '<id>' is a bow and declares reload_ticks: 160…`. With the Breacher that is seven weapons short of 49
      on the main line;
    - **the old `enchants/deft_hands.yml`**: `Skipping malformed enchant 'deft_hands.yml': enchant 'deft_hands' has effect:
      reload_time and no bow_refill_by_level:;…`, one enchant short of 64;
    - **the old `shields/buckler.yml`**: loads with the old name (WB1 reads `"Buckler"`);
    - **the old `weapons/lapis_staff.yml`**: loads at 24 ticks (no row reads it);
    - **the old `builds/ranger.yml`**: no Gunslinger in the picker (every GS row's click on it is refused);
    - **the old `repair.yml`**: loads; its repair line is the same.
    **Any of those on THIS boot is a stale folder, not a defect: STOP, re-run with `--refresh-content`.**
C8b. **THE DEV PACK, WHICH TB-ASK DEPENDS ON:** `mining.dev-pack-on-join` in `run/plugins/Rpg/config.yml` READ and quoted,
    **PREDICTED `true`** (line 12, `  dev-pack-on-join: true`, under `mining:`, last READ 2026-12-15; `--refresh-content`
    does not touch it). With it on, the server offers his client this jar's own pack from 127.0.0.1 at each join (READ,
    `MiningPack`); with it off no pack reaches him and the Tattered Bow draws as the purple and black cube. **If it does not
    read `true`, STOP before the boot, and the seat rules it.** After his join, the log's lines on the pack's status for him
    are recorded beside the ask.
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed
    jar's mtime NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read**; his first `joined the game` time beside it.
C12. **His level, class, element, abilities, enchant levels, XP, souls, mana, quiver and every gear score are the
    scenario's, never asked of him.** Every row stages its own level (1); the GS and OG rows stage class and element by the
    Build screen's own clicks; the snapshot puts his own back. He must be an operator (GS6 types `/rpg cast`; so does every
    `rpg` staging command).
C13. Ben types the one command.
C14. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the
    feeder stopped and counted (step 9a). His profile, builds and the world read again against the backup; every field that
    moved is named. **EXPECTED TO MOVE, named, not findings:** `lastSeenEpochMillis`, `mana`, `health`, `quiver`; his food
    level, exhaustion and vanilla statistics.
C15. **THE WHOLE-RUN CLAUSE, read from the log after `/stop`, over every line from `SELFTEST eighth-update setup START` to
    the run's last line:**
    - **0** lines matching `LOOP stopped name=.* dead=false`;
    - **0** lines beginning `REGEN untracked player=`; **0** beginning `REGEN unpaid player=`;
    - **0** lines beginning `SUMMON end-failed`, `SUMMON step-failed` or `SUMMON start-failed` (`SummonEnd`);
    - **0** lines containing `reached the engine` (the engine's words when it is handed a cast only the Ability Stone runs).
    - **THE POSITIVE CONTROLS:** the same search, run for `SELFTEST eighth-update ` and `START`, must find exactly 35 lines
      (the setup and the 34 rows); run for `SUMMON spawn `, at least 7 (one each for OG1 to OG4, two for OG6, one for OG7).
      And each of the four patterns above, run on a scratch file holding one made-up line of its form, must read 1. A search
      that finds fewer is blind, and the absences are VOID.

## PART A — THE DEV BOOT, NOBODY ONLINE. IF ANY R0 FAILS, STOP

- **R0c:** `[Rpg] Build: <sha>`, `gate/eighth-update`'s head, shortened, and the tree it was built from named. Not `-dirty`,
  not `unknown`. **Not predictable before the commit that carries this line; read against C2.**
- **R0d, THE JAR'S BYTES** (`unzip -p` of the DEPLOYED jar, piped to `sha256sum`, beside the built file), **PREDICTED EQUAL**
  in each pair: `selftest/GATE-eighth-update.yml`; and, beside `core/target/classes` or `paper/target/classes`:
  `io/github/butterflysmp/rpg/core/ability/RapidFire.class`, `io/github/butterflysmp/rpg/core/ability/RapidFires.class` and
  `io/github/butterflysmp/rpg/paper/rapidfire/RapidFireService.class` (#698),
  `io/github/butterflysmp/rpg/core/ability/CastSpec.class` (#698's second commit: it holds `stoneOnly`),
  `io/github/butterflysmp/rpg/core/fight/FightStats.class` (#688),
  `io/github/butterflysmp/rpg/core/combat/Hazes.class` and `io/github/butterflysmp/rpg/paper/haze/HazeService.class` (#690),
  `io/github/butterflysmp/rpg/core/weapon/QuiverRefill.class` and
  `io/github/butterflysmp/rpg/paper/weapon/QuiverRefillSystem.class` (#691), and
  `io/github/butterflysmp/rpg/core/summon/SummonVanguard.class` (#697; it holds `decide`, the member only its second commit
  has). **The class paths are READ from the source tree's package lines at this head; a path the jar does not hold is an R0
  failure, not a renamed class.**
- **R0e, THE CONTENT LINES, ON A DEV BOOT.** Each line below, `[Rpg] ` and the timestamp stripped, **EQUAL** to what the boot
  prints, each once. The PACK line by `GateEighthUpdateNumbersTest.r0_thePackLine`; the next ten by the dev-on walk
  (`GateSecondUpdateNumbersTest.devOnLoadedLines`), run by `GateEighthUpdateNumbersTest.r0_theDevLoadedLines_atThisHead`;
  the durability, repair and world-drop lines by the shipped loaders, `r0_theDurabilityRepairAndWorldDropLines`. Copied
  from the executed output, not retyped:
  `PACK file=pack/rpg-pack.zip sha1=4725ee412d558d1c06e3980fe278d5e9139d440b bytes=33263`
  `Loaded 6 summon(s)`
  `Loaded 8 ammo type(s) covering 23 item(s)`
  `Loaded enchant candidates: 3 at 40.00% (truly 40.000%), 2 at 70.00% (truly 42.000%), 1 at 100.00% (truly 18.000%)`
  `Loaded loot 'cascade': default exotic 1.00% (truly 1.000%), legendary 3.00% (truly 2.970%), epic 8.00% (truly 7.682%), rare 12.00% (truly 10.602%), uncommon 20.00% (truly 15.549%), common 40.00% (truly 24.879%), nothing truly 37.318%; 2 sources [dragon_fight, dev_example_not_a_drop]`
  `Loaded fight 'dragon': border 48.0, mage ring 12.0, v_fast 3.80, v_slow 0.60, e_kill 1.00, 10 crystals every 240 ticks, a strike every 40 ticks from 20.0, the Mage lands 16.0 to 36.0 blocks from C; ring dust (170,0,255) size 1.60 every 1.00 blocks at [0.2, 1.7, 3.2, 4.7, 6.2, 7.7], row shift 0.25, turn 1.00/s alternating, every 4 ticks; mage 'dark_mage' refused item.shield.block, landing lightning on; crystals at 40.0, 12.0 up, lit block.beacon.power_select; participants within 128.0; arena at (0, 0) floor y 64, disc 56 x 3, 10 pillars 3 wide on 40.0 to +12, time 18000, entry (0.0, 0.0), environment end, all down 5 s; dragon 'ender_dragon' Mages below [0.8, 0.6, 0.4, 0.2], win return 200 ticks, bar purple, bite 80.0, wing 40.0, breath 30.0/s, one contact hit per 20 ticks; revive within 1.50 blocks for 3 s at 0.50 of max, no limit, label '{player} is down: sneak on them for {seconds} seconds to revive'; waves from first_slow_close at GS 350: 5 groups [scouts 2/5, bells 2/4, wall 4/4, riders 2/5, host 5/7] (counting/all), the next at 0.25 left, at most 24 alive, 40 ticks apart, within 40.0 blocks; fodder enderman, 1 every 100 ticks, at most 12 alive; hunt every 20 ticks holding 88.0 blocks, staged members at their last stage; reward from 'dragon_fight'`
  `Loaded world damage: void takes 0.10 of a player's maximum health per void tick, defence bypassed; mobs unchanged`
  `Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in hand`
  `Loaded spear charge: one full-bar jab at 6.00 blocks a second of closing speed, never more than 3.00 jabs; one jab on a part of a multi-part body`
  `Loaded smithing: 10 upgrades [diamond_sword + netherite_upgrade_smithing_template + netherite_ingot -> netherite_sword, diamond_spear + netherite_upgrade_smithing_template + netherite_ingot -> netherite_spear, diamond_pickaxe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_pickaxe, diamond_axe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_axe, diamond_shovel + netherite_upgrade_smithing_template + netherite_ingot -> netherite_shovel, diamond_hoe + netherite_upgrade_smithing_template + netherite_ingot -> netherite_hoe, diamond_helmet + netherite_upgrade_smithing_template + netherite_ingot -> netherite_helmet, diamond_chestplate + netherite_upgrade_smithing_template + netherite_ingot -> netherite_chestplate, diamond_leggings + netherite_upgrade_smithing_template + netherite_ingot -> netherite_leggings, diamond_boots + netherite_upgrade_smithing_template + netherite_ingot -> netherite_boots]`
  `Loaded 35 abilities, 85 visuals, 5 statuses, 7 elements, 64 enchants, 24 pools, 9 fragments, 7 aspects, 49 weapons, 2 shields, 37 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`
  `Loaded durability: common 596 uncommon 988 rare 1365 epic 2051 legendary 3862 exotic 5680`
  `Loaded repair: 9 families, 6 items, 24 materials`
  `Loaded world drops 'drops': 17 rules for 17 sources [barter, chest:bastion_bridge, chest:bastion_hoglin_stable, chest:bastion_other, chest:bastion_treasure, chest:buried_treasure, chest:desert_pyramid, chest:end_city_treasure, chest:shipwreck_map, chest:shipwreck_supply, chest:shipwreck_treasure, chest:simple_dungeon, chest:stronghold_library, mob_death:bee, mob_death:blaze, mob_death:piglin_brute, mob_death:skeleton]`

  Against update 7's gate (34 abilities, 80 visuals, 63 enchants, 45 weapons, 5 summons, 18 world drop rules): **35
  abilities** (`gunslinger` #698); **85 visuals** (Gunslinger's two, the Rotten Scepter's three); **64 enchants** (`haze`
  #690); **49 weapons** (`rusty_sword` #694, `tattered_bow` #695, `rotten_scepter` #696, `overgrown_totem` #697); **6
  summons** (`overgrown_golem` #697); **17 rules** (no `mob_death:enderman` since #686, already on master). **The PACK line is
  new** (#695's bow model; it was `66ad5c73…`, 32864 bytes). **0 `Skipping malformed` lines.**
  **And four lines the walk does not print, READ from the code that writes them:** `Loaded 1 key item(s) [eye_of_enderman]`;
  `Smelting Touch: <n> smelting inputs read, …` (REPORTED: the count is the server's recipe book); `Friends: loaded …`
  (REPORTED: his own book); `Friend command /friend registered as <labels>`.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 1036 scenarios across 104 gates [melee-cell, …,
  seventh-update, eighth-update]`: 1002 across 103 before it, plus this gate's 34 rows (its setup is not a scenario;
  `GateEighthUpdateNumbersTest.r0_theSelftestCount`, EXECUTED).
- **R0g, THE PACK:** `[Rpg] ` then the PACK line above; `[Rpg] PACK server=none required=false hash=absent`.
- **R0i, NAMED ABSENCES, before his join:** **0** lines matching `WARN]|Refusing|Skipping|SEVERE`; **0** `[Rpg]` WARN; **0**
  stack traces naming our package; **0** `SUMMON`, `HAZE`, `RAPIDFIRE` or `QUIVER` lines (**the control: the same
  search, run over the lines after his join, must find at least one of each**, written by OG1 (`SUMMON spawn`), HZ1 (`HAZE
  start`), GS1 (`RAPIDFIRE start`) and BQ1 (`QUIVER refill`); if it finds none of one of them, that absence is VOID).
  **Named, with their words (READ), the
  refusals and warnings this stack adds that a clean boot must not print:**
  - `weapon '<id>' declares ammo: <value>; no weapon reloads from the inventory, so remove the key` (`WeaponLoader`, #692);
    `weapon '<id>' is a bow and declares reload_ticks: <n>…` (`WeaponLoader`, #691);
  - `enchant '<id>' has effect: reload_time and no bow_refill_by_level:;…` and `enchant '<id>' declares bow_refill_by_level:
    …` (`EnchantLoader`, #691); the refusal of a Haze level of 0 ticks (`EnchantLoader`, #690);
  - `Skipping summon '<file>': …` for a vanguard that writes only some of the bolt keys, or a `knock_back` that is not a
    number, or a `bolt_every_ticks` that is not whole (`SummonLoader`, #697; `SummonLoaderVanguardOptionsTest`);
  - `… 'type: rapid_fire' cast …`, on a weapon's trigger, an aspect's or an enchant's follow-up (#698;
    `StoneOnlyCastTest.theOtherRefusalsAreAWeaponTriggers`);
  - `PACK the server sends no resource pack (resource-pack in server.properties is empty). Without it a player sees the
    missing-texture cube (magenta and black) on each of these: …`, which now names the Tattered Bow: printed on a NON-dev
    boot only (`ServerPackCheck.report` returns first on a dev server, READ).
  **The search's positive control:** the line `Refusing scorch.yml 'share': it must be a finite number above 0, was -1;
  using the default 0.3 instead.` (EXECUTED by `GateSixthUpdateNumbersTest.r0_theRefusingSearchsControl`, which still runs),
  pasted into a scratch file, must read 1 hit before the boot's 0 is read. **The absences otherwise are a prediction no test
  executes.**
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT**: every command of the table below, in its order,
  bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (129 console lines between the
  brackets, 131 in all). **PREDICTED:** 2 `[Server]` lines; **exactly 1 parse reply** after `Done`, the control's (`Expected
  double`); **0** of our rows a parse error (their replies REPORTED: each of ours that needs a player answers `Players only.`
  or its like). **A parse error on any form is an R0 failure: STOP.**
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (128), AND HOW EACH IS CHECKED

`GateEighthUpdateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the count and every row. A row
marked **NEW TO ANY BOOT** is sent by no other scenario file at this head (by exact text).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `build` | `build` (ours; from the console its reply is REPORTED, never a parse error) |
| 2 | `data get entity @s SelectedItem.components."minecraft:item_model"` | `execute if entity @s run data get entity @s SelectedItem.components."minecraft:item_model"` — **NEW TO ANY BOOT** |
| 3 | `effect clear @s minecraft:night_vision` | `execute if entity @s run effect clear @s minecraft:night_vision` |
| 4 | `effect give @s minecraft:night_vision 90 0 true` | `execute if entity @s run effect give @s minecraft:night_vision 90 0 true` — **NEW TO ANY BOOT** |
| 5 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 6 | `execute align xz positioned ~0.5 ~ ~4.5 run tp @e[tag=tb,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~4.5 run tp @e[tag=tb,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 7 | `execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=gc,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=gc,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 8 | `execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=k1,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=k1,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 9 | `execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=rb,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=rb,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 10 | `execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=rr,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=rr,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 11 | `execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=tw,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~0.5 run tp @e[tag=tw,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 12 | `execute align xz positioned ~10.5 ~ ~4.5 run tp @e[tag=k2,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~4.5 run tp @e[tag=k2,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 13 | `execute align xz positioned ~10.5 ~ ~4.5 run tp @e[tag=lz,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~4.5 run tp @e[tag=lz,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 14 | `execute align xz positioned ~10.5 ~ ~4.5 run tp @e[tag=v,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~10.5 ~ ~4.5 run tp @e[tag=v,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 15 | `execute align xz positioned ~12.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~12.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 16 | `execute align xz positioned ~18.5 ~ ~0.5 run tp @e[tag=ta,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~18.5 ~ ~0.5 run tp @e[tag=ta,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 17 | `execute align xz positioned ~18.5 ~ ~0.5 run tp @e[tag=tc,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~18.5 ~ ~0.5 run tp @e[tag=tc,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 18 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=rs,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=rs,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 19 | `execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=rf,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~34.5 ~ ~0.5 run tp @e[tag=rf,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 20 | `execute align xz positioned ~37.5 ~ ~0.5 run tp @e[tag=rx,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~37.5 ~ ~0.5 run tp @e[tag=rx,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 21 | `execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=gb,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=gb,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 22 | `execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=kb,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4.5 ~ ~0.5 run tp @e[tag=kb,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 23 | `execute align xz positioned ~4.5 ~ ~3.5 run tp @e[tag=mb,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~4.5 ~ ~3.5 run tp @e[tag=mb,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 24 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=gt,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=gt,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 25 | `execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=sl,distance=..48,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~6.5 ~ ~0.5 run tp @e[tag=sl,distance=..48,limit=1] ~ ~ ~ 90 0` — **NEW TO ANY BOOT** |
| 26 | `gamerule fall_damage false` | `execute if entity @s run gamerule fall_damage false` |
| 27 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 28 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 29 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 30 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 31 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 32 | `item replace entity @s armor.legs from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s armor.legs from entity @s weapon.mainhand` |
| 33 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 34 | `item replace entity @s hotbar.7 with minecraft:cobblestone 16` | `execute if entity @s run item replace entity @s hotbar.7 with minecraft:cobblestone 16` — **NEW TO ANY BOOT** |
| 35 | `item replace entity @s hotbar.7 with minecraft:iron_nugget 1` | `execute if entity @s run item replace entity @s hotbar.7 with minecraft:iron_nugget 1` — **NEW TO ANY BOOT** |
| 36 | `item replace entity @s hotbar.7 with minecraft:iron_nugget 3` | `execute if entity @s run item replace entity @s hotbar.7 with minecraft:iron_nugget 3` — **NEW TO ANY BOOT** |
| 37 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 38 | `item replace entity @s weapon.offhand from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s weapon.offhand from entity @s weapon.mainhand` |
| 39 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 40 | `kill @e[tag=gb,distance=..48]` | `execute if entity @s run kill @e[tag=gb,distance=..48]` — **NEW TO ANY BOOT** |
| 41 | `kill @e[tag=gc,distance=..48]` | `execute if entity @s run kill @e[tag=gc,distance=..48]` — **NEW TO ANY BOOT** |
| 42 | `kill @e[tag=gt,distance=..48]` | `execute if entity @s run kill @e[tag=gt,distance=..48]` — **NEW TO ANY BOOT** |
| 43 | `kill @e[tag=k1,distance=..48]` | `execute if entity @s run kill @e[tag=k1,distance=..48]` — **NEW TO ANY BOOT** |
| 44 | `kill @e[tag=k2,distance=..48]` | `execute if entity @s run kill @e[tag=k2,distance=..48]` — **NEW TO ANY BOOT** |
| 45 | `kill @e[tag=kb,distance=..48]` | `execute if entity @s run kill @e[tag=kb,distance=..48]` — **NEW TO ANY BOOT** |
| 46 | `kill @e[tag=lz,distance=..48]` | `execute if entity @s run kill @e[tag=lz,distance=..48]` |
| 47 | `kill @e[tag=mb,distance=..48]` | `execute if entity @s run kill @e[tag=mb,distance=..48]` — **NEW TO ANY BOOT** |
| 48 | `kill @e[tag=rb,distance=..48]` | `execute if entity @s run kill @e[tag=rb,distance=..48]` — **NEW TO ANY BOOT** |
| 49 | `kill @e[tag=rf,distance=..48]` | `execute if entity @s run kill @e[tag=rf,distance=..48]` — **NEW TO ANY BOOT** |
| 50 | `kill @e[tag=rr,distance=..48]` | `execute if entity @s run kill @e[tag=rr,distance=..48]` — **NEW TO ANY BOOT** |
| 51 | `kill @e[tag=rs,distance=..48]` | `execute if entity @s run kill @e[tag=rs,distance=..48]` — **NEW TO ANY BOOT** |
| 52 | `kill @e[tag=rx,distance=..48]` | `execute if entity @s run kill @e[tag=rx,distance=..48]` — **NEW TO ANY BOOT** |
| 53 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 54 | `kill @e[tag=sl,distance=..48]` | `execute if entity @s run kill @e[tag=sl,distance=..48]` — **NEW TO ANY BOOT** |
| 55 | `kill @e[tag=ta,distance=..48]` | `execute if entity @s run kill @e[tag=ta,distance=..48]` — **NEW TO ANY BOOT** |
| 56 | `kill @e[tag=tb,distance=..48]` | `execute if entity @s run kill @e[tag=tb,distance=..48]` — **NEW TO ANY BOOT** |
| 57 | `kill @e[tag=tc,distance=..48]` | `execute if entity @s run kill @e[tag=tc,distance=..48]` — **NEW TO ANY BOOT** |
| 58 | `kill @e[tag=tw,distance=..48]` | `execute if entity @s run kill @e[tag=tw,distance=..48]` — **NEW TO ANY BOOT** |
| 59 | `kill @e[tag=v,distance=..48]` | `execute if entity @s run kill @e[tag=v,distance=..48]` — **NEW TO ANY BOOT** |
| 60 | `kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:creeper,distance=..64,tag=!selftest]` |
| 61 | `kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:skeleton,distance=..64,tag=!selftest]` |
| 62 | `kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:spider,distance=..64,tag=!selftest]` |
| 63 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 64 | `p leave` | `p leave` (ours; from the console its reply is REPORTED, never a parse error) |
| 65 | `rotate @s -90 0` | `execute if entity @s run rotate @s -90 0` |
| 66 | `rpg cast gunslinger` | `rpg cast gunslinger` (ours; from the console its reply is REPORTED, never a parse error) |
| 67 | `rpg cast recall` | `rpg cast recall` (ours; from the console its reply is REPORTED, never a parse error) |
| 68 | `rpg critchance -1` | `rpg critchance -1` (ours; from the console its reply is REPORTED, never a parse error) |
| 69 | `rpg enchant active 0 0` | `rpg enchant active 0 0` (ours; from the console its reply is REPORTED, never a parse error) |
| 70 | `rpg enchant active 1 0` | `rpg enchant active 1 0` (ours; from the console its reply is REPORTED, never a parse error) |
| 71 | `rpg enchant candidate 0 deft_hands` | `rpg enchant candidate 0 deft_hands` (ours; from the console its reply is REPORTED, never a parse error) |
| 72 | `rpg enchant candidate 0 expanded_quiver` | `rpg enchant candidate 0 expanded_quiver` (ours; from the console its reply is REPORTED, never a parse error) |
| 73 | `rpg enchant candidate 0 haze` | `rpg enchant candidate 0 haze` (ours; from the console its reply is REPORTED, never a parse error) |
| 74 | `rpg enchant candidate 1 power` | `rpg enchant candidate 1 power` (ours; from the console its reply is REPORTED, never a parse error) |
| 75 | `rpg enchant clear` | `rpg enchant clear` (ours; from the console its reply is REPORTED, never a parse error) |
| 76 | `rpg enchant level 0 0 3` | `rpg enchant level 0 0 3` (ours; from the console its reply is REPORTED, never a parse error) |
| 77 | `rpg enchant level 1 0 2` | `rpg enchant level 1 0 2` (ours; from the console its reply is REPORTED, never a parse error) |
| 78 | `rpg enchant pool` | `rpg enchant pool` (ours; from the console its reply is REPORTED, never a parse error) |
| 79 | `rpg gearscore set 100` | `rpg gearscore set 100` (ours; from the console its reply is REPORTED, never a parse error) |
| 80 | `rpg gearscore set 150` | `rpg gearscore set 150` (ours; from the console its reply is REPORTED, never a parse error) |
| 81 | `rpg give boltor` | `rpg give boltor` (ours; from the console its reply is REPORTED, never a parse error) |
| 82 | `rpg give bow` | `rpg give bow` (ours; from the console its reply is REPORTED, never a parse error) |
| 83 | `rpg give breacher` | `rpg give breacher` (ours; from the console its reply is REPORTED, never a parse error) |
| 84 | `rpg give buckler` | `rpg give buckler` (ours; from the console its reply is REPORTED, never a parse error) |
| 85 | `rpg give iron_leggings` | `rpg give iron_leggings` (ours; from the console its reply is REPORTED, never a parse error) |
| 86 | `rpg give mini_golem_seeds` | `rpg give mini_golem_seeds` (ours; from the console its reply is REPORTED, never a parse error) |
| 87 | `rpg give overgrown_totem` | `rpg give overgrown_totem` (ours; from the console its reply is REPORTED, never a parse error) |
| 88 | `rpg give revenant_repeater` | `rpg give revenant_repeater` (ours; from the console its reply is REPORTED, never a parse error) |
| 89 | `rpg give rotten_scepter` | `rpg give rotten_scepter` (ours; from the console its reply is REPORTED, never a parse error) |
| 90 | `rpg give rusty_sword` | `rpg give rusty_sword` (ours; from the console its reply is REPORTED, never a parse error) |
| 91 | `rpg give slingshot` | `rpg give slingshot` (ours; from the console its reply is REPORTED, never a parse error) |
| 92 | `rpg give tattered_bow` | `rpg give tattered_bow` (ours; from the console its reply is REPORTED, never a parse error) |
| 93 | `rpg give whisper_of_the_void` | `rpg give whisper_of_the_void` (ours; from the console its reply is REPORTED, never a parse error) |
| 94 | `rpg mana refill` | `rpg mana refill` (ours; from the console its reply is REPORTED, never a parse error) |
| 95 | `rpg maxsummons reset` | `rpg maxsummons reset` (ours; from the console its reply is REPORTED, never a parse error) |
| 96 | `rpg playerxp set @s 1 levels` | `rpg playerxp set @s 1 levels` (ours; from the console its reply is REPORTED, never a parse error) |
| 97 | `rpg rounds 0` | `rpg rounds 0` (ours; from the console its reply is REPORTED, never a parse error) |
| 98 | `rpg rounds 10` | `rpg rounds 10` (ours; from the console its reply is REPORTED, never a parse error) |
| 99 | `rpg rounds 22` | `rpg rounds 22` (ours; from the console its reply is REPORTED, never a parse error) |
| 100 | `rpg rounds 24` | `rpg rounds 24` (ours; from the console its reply is REPORTED, never a parse error) |
| 101 | `rpg rounds 3` | `rpg rounds 3` (ours; from the console its reply is REPORTED, never a parse error) |
| 102 | `rpg rounds 5` | `rpg rounds 5` (ours; from the console its reply is REPORTED, never a parse error) |
| 103 | `rpg rounds 8` | `rpg rounds 8` (ours; from the console its reply is REPORTED, never a parse error) |
| 104 | `rpg rounds 99` | `rpg rounds 99` (ours; from the console its reply is REPORTED, never a parse error) |
| 105 | `rpg souls` | `rpg souls` (ours; from the console its reply is REPORTED, never a parse error) |
| 106 | `rpg souls set 0` | `rpg souls set 0` (ours; from the console its reply is REPORTED, never a parse error) |
| 107 | `rpg souls set 1` | `rpg souls set 1` (ours; from the console its reply is REPORTED, never a parse error) |
| 108 | `summon zombie ~0 ~ ~4 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~0 ~ ~4 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 109 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["gc","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["gc","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 110 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k1","selftest"],attributes:[{id:"minecraft:max_health",base:4.0}],Health:4.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k1","selftest"],attributes:[{id:"minecraft:max_health",base:4.0}],Health:4.0f}` — **NEW TO ANY BOOT** |
| 111 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 112 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rr","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rr","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 113 | `summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tw","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 114 | `summon zombie ~10 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k2","selftest"],attributes:[{id:"minecraft:max_health",base:4.0}],Health:4.0f}` | `execute if entity @s run summon zombie ~10 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["k2","selftest"],attributes:[{id:"minecraft:max_health",base:4.0}],Health:4.0f}` — **NEW TO ANY BOOT** |
| 115 | `summon zombie ~10 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~4 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["v","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 116 | `summon zombie ~10 ~ ~4 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["lz","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~10 ~ ~4 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["lz","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 117 | `summon zombie ~18 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["ta","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~18 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["ta","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 118 | `summon zombie ~18 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tc","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~18 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["tc","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 119 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rs","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rs","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 120 | `summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rf","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~34 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rf","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 121 | `summon zombie ~37 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rx","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~37 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["rx","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 122 | `summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["gb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~4 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["gb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 123 | `summon zombie ~4 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["kb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~4 ~ ~0 {PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["kb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 124 | `summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["mb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~4 ~ ~3 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["mb","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 125 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["gt","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["gt","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 126 | `summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["sl","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` | `execute if entity @s run summon zombie ~6 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["sl","selftest"],attributes:[{id:"minecraft:max_health",base:1000.0}],Health:1000.0f}` — **NEW TO ANY BOOT** |
| 127 | `time set 18000` | `execute if entity @s run time set 18000` |
| 128 | `weather clear` | `execute if entity @s run weather clear` |
<!-- PARSE-TABLE-END -->


## THE COORDINATE TABLE

**The pad and the box (READ, `SelfTestPadShape`):** the interior is x -2 to 45 east and z -13 to 13 south of F, a barrier
rim one block outside it from the floor to 4 up; the setup's `preflight: "-2 -13 45 13"` is the same box, 48 x 27. F is the
pad's middle block, every row re-aligned to its centre facing east. "(dx, dz)" is the block dx east and dz south of F, the
body at its centre. **Every stand and body below is inside the box: yes, each. No block is placed.** The scenario's own
summons and tps are these cell for cell (`GateEighthUpdateCommandTest.theCoordinateTableNamesEveryBodyAndStand_insideTheBox`,
and `ScenarioLint`'s GROUND rule checks every summon against the box). Bodies are NoAI zombies unless "lure" (AI, attack 0,
speed 0).

| row | his stands beyond F | bodies | shot lines and acting radii, against each body | inside |
|---|---|---|---|---|
| TB1 | none | none | nothing is shot | yes |
| TB2 | none | tw (10, 0) | two arrows east along z 0.5, stopped by tw | yes |
| BQ1 | none | none | nothing is shot | yes |
| BQ3 | none | none | nothing is shot | yes |
| BQ4 | none | none | nothing is shot | yes |
| BQ5 | none | none | nothing is shot | yes |
| BQ6 | none | none | nothing is shot | yes |
| BQ7 | none | none | a release at an empty quiver: no arrow | yes |
| BF1 | none | none | nothing is shot (`rpg rounds 0`) | yes |
| BF2 | none | none | nothing is shot (`rpg rounds 0`) | yes |
| BF3 | none | rr (10, 0) | one wisp east along z 0.5, 32.5 at most, stopped by rr | yes |
| BF4 | none | sl (6, 0) | one nugget east along z 0.5, stopped by sl | yes |
| HZ1 | none | k1 (10, 0) | one arrow east along z 0.5, into k1 | yes |
| HZ2 | none | lz (10, 4) lure; k1 (10, 0) | one arrow east into k1; lz is 4 off its line | yes |
| HZ3 | none | k1 (10, 0); v (10, 4) | one arrow into k1; two toward v, k1 already dead and 4 off that line at x 10 | yes |
| HZ4 | none | k1 (10, 0); k2 (10, 4) | one arrow into k1, one toward k2 | yes |
| HZ5 | none | none | nothing is shot | yes |
| GS1 | none | none | nothing is shot | yes |
| GS2 | none | gt (6, 0) | two arrows and one nugget east along z 0.5, stopped by gt | yes |
| GS3 | none | gc (10, 0) | two Boltor rays east (range 96, stopped by gc, and by the rim at x 46); one bolt of light, stopped by gc | yes |
| GS5 | none | none | nothing is shot | yes |
| GS6 | stand (12, 0) facing east | none | Recall carries him about 5 blocks WEST, to about x 7, over an empty pad | yes |
| OG1 | none | none | the golem beside him, no mob | yes |
| OG2 | none | gb (4, 0) | the golem's melee reach, on gb alone | yes |
| OG3 | none | kb (4, 0) lure | the golem's strikes push kb about half a block at a time (MEASURED in the row): kb stays far inside the rim | yes |
| OG4 | stand (12, 0), only to set ta on him | ta (18, 0) lure; tb (0, 4) lure | from F: ta 18 (inside the threat radius 20, outside the melee radius 12 and the leaving radius 14); tb 4 (inside 12) | yes |
| OG6 | stand (12, 0), only to set tc on him | tc (18, 0) lure; mb (4, 3) | the Mini Golem's bolts east at tc, range 20 from where it stands screen, 6 out from him; mb 3 off their line; its melee on mb | yes |
| OG7 | none | none | none | yes |
| OG8 | none | none | none | yes |
| RS1 | none | rs (2, 0) | one swing at rs, a sweep's bodies: none beside it | yes |
| RC1 | none | none | nothing is shot | yes |
| RC2 | none | rb (10, 0) | one bolt of light east along z 0.5, stopped by rb | yes |
| RC3 | none | rf (34, 0); rx (37, 0), after rf is removed | the bolt east, level, 0.7 x 50 = 35.000 blocks at most from his eye: rf's near face about 33.7 out, in; rx's about 36.7, out; it ends inside the rim (x 46) | yes |
| WB1 | none | none | nothing is shot | yes |

## SAFETY — PLANNED DAMAGE TO BEN: 0.000; THE RISKS, AND WHAT KEEPS EACH OFF HIM

**PLANNED: 0.000 over the whole command, and 0.000 in every row, TB1 to WB1.** No row deals him damage and none needs a hit
on him. **The scenario sends no `damage` command, no `kill @s`, no block, no lava, no fire, no lightning and no water**
(`GateEighthUpdateCommandTest.safety_everyMobNoAiOrHarmless_noDamageCommand_noBlock`). He is at level 1 with no armour in
every row (BQ5's leggings excepted), and every price below is taken there.

**THE RISKS, each priced at the pad's worst score:**
- **The five lured zombies, lz (HZ2), kb (OG3), ta and tb (OG4), tc (OG6):** AI, `attack_damage` 0 and `movement_speed` 0.
  They cannot walk to him, and a swing would price **5 x 0.0 x score/100 = 0.000 at every score from 1 to 500** (EXECUTED
  over every score the pad could seed, `MobScaling.attackDamage`, `safety_aLuredMobsSwingIsZeroAtEveryScore`; its control: a
  zombie's own 3.0 is not 0). **Price 0.** Their fates:
  - **lz** stands at (10, 4). Haze makes it lose him; when Haze ends 80 ticks after the kill it is still at (10, 4), 10.8
    blocks away. It may target him again (REPORTED); it can do nothing. Killed at the row's end.
  - **kb** at (4, 0): nothing in the row sets it on him, but it keeps its AI and stands 4 blocks from a survival player, so it
    MAY target him by itself (REPORTED, not bound). It can do nothing (attack 0, speed 0), and no clause of OG3 depends on
    whom it targets. It is knocked about by the golem, and is killed at the row's end.
  - **ta** at (18, 0) and **tb** at (0, 4) target him through the row. Both are killed at its end.
  - **tc** at (18, 0) targets him through the row. Killed at its end.
- **Every other mob is NoAI:** no goals, no swing. **Price 0.** The night's own mobs: `spawn_mobs` false, `spawn_phantoms`
  false, and the setup removes any zombie, skeleton, spider or creeper within 64.
- **His own shots:** each flies east from his eye, away from him, and no cast of his strikes its caster (READ,
  `PaperCombatWorld`: "the caster never is"). None is a vanilla arrow that could fall on him. **Price 0.**
- **The Overgrown Golem and the Mini Golem are his summons and can do nothing to him** (READ): a summon harms only the MOB
  side (`MobHostility.harms`), `refusedSummonCell` refuses SUMMON to PLAYER on every path, the vanguard's candidates are mobs,
  and the Overgrown Golem's two knocks are applied to the struck victim only (`SummonVanguardGoal.knock`;
  `VanguardKnockTest`). **Price 0.**
- **GS6's Recall:** a dash of about 5 blocks along the floor with a small lift; fall damage is off for the whole run.
  **Price 0.**

**WHAT CLEARS EACH STATE AT A ROW'S END AND AT AN ABORT (READ, `SelfTestRun.end`, `SelfTestSnapshot.restore`,
`SelfTestDrivers.clearState`):**
- **Haze's invisibility:** at most 80 ticks. HZ1, HZ2 and HZ4 wait it out and read it gone; HZ3 ends it by a shot
  (`GateEighthUpdateCommandTest.noHazeRowEndsInvisible`). Every row start and the run's end, an abort included, end it with
  cause `cleared`.
- **Gunslinger:** waited out in GS1, GS2 and GS3. At an abort it ends itself, at most 120 ticks later.
- **A summon:** `clear_state` in its own row (`GateEighthUpdateCommandTest.everySummonIsRemovedInItsRow`); every row start; and
  `removeAllOf(CLEAR)` at the run's end or abort.
- **A menu:** GS and OG close it in the row; the restore closes any view. **A party:** the setup's `p leave`. **A mount:** none
  is ever taken (OG7's is refused). **A boss bar:** no row makes one. **Off the ground:** only Recall, for under a second.
- **Night vision:** cleared in TB1 after the answer; at most 90 s at an abort.

## PART B — THE ROWS (AUTO, SURVIVAL, ON THE PAD, TYPED ALONE)

Every row begins the same way (asserted by `GateEighthUpdateCommandTest.everyRowStagesItself_fromAClearedCooldown`):
`return`, `wait 2`, `clear_inventory`, the off hand emptied, `clear_state` (every cooldown, every summon, Haze), `accessory:
clear`, and level 1. So **every row begins from a cleared cooldown**, and no row waits out Gunslinger's 600 or the Totem's
400: the next row's `clear_state` clears them. **THE TERMS OF EVERY HIT:** dealt = (amount x score/100) x (1 + enchant
percent/100) + class bonus 0, x charge, x crit. Level 1 adds 0; the crit charm (`rpg critchance -1`, in the off hand) holds
his crit chance at or below 0, so the crit term is 1; a fresh `rpg enchant clear` leaves no enchant but the ones the row
sets (`GateEighthUpdateNumbersTest.sum`, EXECUTED). `rpg gearscore set` states the score. A zombie summoned with 1000 health
is seeded at 5000, so no hit kills it. **Lines are read by named fields; a field not named is not bound.**
**HOW A LINE NAMES HIM: `<name>` is his player name, `<uuid>` his id.** READ, each line's writer
(`GateEighthUpdateNumbersTest.a1_eachLineNamesHimAsItsWriterDoes` holds the ones a row quotes): `QUIVER`, `HUD hold-end`,
`HAZE`, `RAPIDFIRE start` and its `why=expired` end, `BOWRELEASE`, `SLINGRELEASE`, `SLINGSPEND`, `SOULS` and `COOLDOWN start`
print his NAME; `RELOAD`'s `player=`, `PLAYERHIT`'s `caster=`, every `SUMMON` line's `owner=` and each `START` line's
`player=` print his ID. `MANA`, `SUMMONPROBE weapon=`, `DRIVE`, `INVIS`, `NEXUS`, `ITEMS`, `CELL`, `HELD` and `AT` name
nobody; `TARGET` prints him as `self`.
**WITNESS of every row: the server log** (TB1 adds his one answer).

### TB1 — THE TATTERED BOW'S TOOLTIP AND MODEL, AND THE ASK (#695)

Ben, 2026-12-23: *"New Kinetic Ranger Weapon: Tattered Bow, 0.9s Draw Time, 20 Damage"*; *"Common (Recommended)"*.
- **Staging:** given at gear score 100, enchants cleared, held; `dump: held`; the item's model component read by `data get`;
  night vision; the ask; night vision cleared.
- **Lines:** `HELD tattered_bow …` whose lore holds "Ranged Damage: 20", "Draw Time: 0.9s" and "Common Ranged Weapon"
  (`WeaponLore.build`, EXECUTED, `tb_theTatteredBow`); the `data get` reply ends `"rpg:bow/tattered_bow"` (`BowModels.modelOf`,
  EXECUTED).
  That it ships no flair line is the content file's (EXECUTED, the same test), not read here.
- **TB-ASK:** `ASK 1 question="…" answer="<typed>" ticks=<n>`; "yes" passes.
- **If the rule is deleted:** without the content file the give is refused; without the pack's model he sees the cube.

### TB2 — THE 18-TICK DRAW (#695)

- **Staging:** the bow at 150, `rpg rounds 10`, NoAI tw at 10 blocks; released at 18 held ticks, then at 17.
- **Lines** (`PlumeDraw.releaseLine`, then `TracedHit.line`; EXECUTED, `tb_theTatteredBow`):
  - `BOWRELEASE player=<name> weapon=tattered_bow ticks=18 draw=18 result=shot force=1.000 arrows=1`, then a `PLAYERHIT` with
    `source=tattered_bow/draw element=kinetic sent=30.000 crit=false triggerScore=150`: 20 x 150/100, enchant 0, bonus 0,
    charge 1.000, crit 1;
  - `BOWRELEASE player=<name> weapon=tattered_bow ticks=17 draw=18 result=shot force=0.927 arrows=1`, then
    `source=tattered_bow/draw element=kinetic sent=27.809 crit=false triggerScore=150`: the same with charge the force at 17.
- **If the rule is deleted** (the draw read at the Bow's own 20): `draw=20`, and the 18-tick release is below 1.000.

### BQ1 — THE QUIVER REFILLS ITSELF, TWO A SECOND, WITH NO ARROW IN HIS INVENTORY (#691)

Ben, 2026-12-23: *"The quiver refills itself: 2 arrows a second."*; *"Bows do not need arrows in the inventory."*
- **Staging:** a Bow; `probe_items: arrow`; the quiver set 24, then 10; 45 ticks; set 22; 40 ticks.
- **Lines** (`PlayerQuivers`, `QUIVER refill player=<name> count= capacity=24 rate= tick=`; EXECUTED,
  `bq_theRefill_theRates_theCap`): after the 10, `count=11`, `12`, `13`, `14`, each `tick=` 10 after the one before, each
  `capacity=24 rate=2`, and `NEXUS … material=arrow amount=14`; after the 22, `count=23`, then `24`, and no more, and `NEXUS …
  amount=24`. Both `ITEMS material=arrow` lines read a `count=` equal to their own `nexus=`: the only arrows are the slot's
  picture, none is his.
- **If the rule is deleted:** no `QUIVER refill` line, and 10 stays 10.

### BQ2 — IT HOLDS THROUGH A DRAW: UNREAD (#691)

No driver holds a draw. See UNREAD.

### BQ3 — DEFT HANDS III ON THE HELD BOW: FIVE A SECOND; OUT OF HIS HAND, TWO (#691)

Ben, 2026-12-23: *"Deft Hands on a bow: +1/2/3 arrows a second."*; *"Deft Hands only counts while that bow is in my hand."*
- **Staging:** a Bow with Deft Hands III active; the quiver 24, then 5; 18 ticks; then a Rusty Sword held, 32 ticks, the bow
  still in his inventory.
- **Lines:** with the bow held, `count=6`, `7`, `8`, `9`, each `tick=` 4 after the one before, each `rate=5` (EXECUTED: base 2
  plus the level's 3); with the sword held, every later `QUIVER refill` line reads `rate=2`, their ticks 10 apart from the
  second one on (the first carries over a part-filled arrow).
- **If the rule is deleted:** `rate=2` throughout; if the hand is not asked, `rate=5` with the sword held.

### BQ4 — IT FILLS WHATEVER HE HOLDS (#691)

Ben, 2026-12-23: *"The quiver refills whatever I am holding."*
- **Staging:** a plain Bow and a Rusty Sword; the quiver 24, then 3; the sword held for 35 ticks; the bow held again.
- **Lines:** three `QUIVER refill` lines while the sword is held, `count=4`, `5`, `6`, each `rate=2`; then `NEXUS …
  amount=6`.
- **If the rule is deleted** (it fills only with a bow in hand): no line in those 35 ticks, and `amount=3`.

### BQ5 — THE CAP, AND THE LEGGINGS COMING OFF (#691)

Ben, 2026-12-23: *"The quiver never holds more than its size. Taking off Expanded Quiver leggings removes the extra arrows at
once."*
- **Staging:** iron leggings with Expanded Quiver III (+18) worn; a Bow; `rpg rounds 99`; the leggings removed.
- **Lines:** the reply `Quiver: 42/42 (yours, holding bow)` (24 + 18, asked for 99: the cap; EXECUTED); exactly one `QUIVER
  clamp player=<name> from=42 to=24 tick=…` after the leggings go (`PlayerQuivers`); the two `NEXUS` lines read `amount=42`, then
  `amount=24`.
- **If the rule is deleted:** no clamp line, and the second reads 42.

### BQ6 — A LEFT CLICK ON A BOW DOES NOTHING (#691)

Ben, 2026-12-23: *"Bows no longer reload. Left-click does nothing on a bow."*
- **Staging:** a Bow, the quiver at 10, one driven arm swing, 50 ticks.
- **Lines:** `DRIVE swing PlayerArmSwingEvent HAND item=bow`. **Named absences:** no line beginning `RELOAD player=`, no `HUD
  hold-end … reason=quiver_reload_started` and no "Reloading..." notice. **The control is BF1:** the same driver, on a
  Boltor, writes all of them (both reach `WeaponLeftClickListener.onSwing`, whose `QuiverNotice.reloadStarted` sends the
  notice with that reason; READ).
- **If the rule is deleted:** a `RELOAD … weapon=bow` line.

### BQ7 — THE EMPTY QUIVER: NO ARROW, THE NOTICE, THEN THE FIRST ARROW (#691)

- **Staging:** a Bow; the quiver 24, then 0, and released at 20 ticks in the same tick; 55 ticks.
- **Lines:** `BOWRELEASE player=<name> weapon=bow ticks=20 draw=20 result=no_rounds force=1.000 arrows=0`; the notice "Your
  quiver is empty." (`PlumeNotice.QUIVER_EMPTY`, sent by `PlumeNotice.noRounds`, which `PlumeDraw.fire` calls on a release
  with no arrow; `bq7_theEmptyRelease`), traced as one `HUD hold-end player=<name> reason=plume_no_rounds …`
  (`ActionBarHolds.endLine`); then the first `QUIVER refill` line, `count=1` 10 ticks after the
  release (the quiver was full until that tick, so no credit was banked; one tick either way is the pass's phase, REPORTED).
  **Named absence:** no `PLAYERHIT` (the control: TB2's two).
- **If the rule is deleted:** `result=shot arrows=1`.

### BF1 — A BOLTOR RELOADS WITH NO ARROW IN HIS INVENTORY (#692)

Ben, 2026-12-23: *"Crossbows do not need arrows in the inventory. They still reload with left-click."*
- **Staging:** a Boltor at `rpg rounds 0`; its inventory probed; one driven arm swing; 70 ticks.
- **Lines:** `RELOAD player=<uuid> weapon=boltor authored=60 resolved=60 start=… completesAt=…`, its `completesAt=` 60 after
  `start=` (`ReloadTime.line`, EXECUTED, `bf_theReloads_theSoul_theNugget`); the "Reloading..." notice (`QuiverNotice.reloadStarted`) as `HUD hold-end
  player=<name> reason=quiver_reload_started …`; `NEXUS … amount=8` after. The two `ITEMS material=arrow` lines each read `count=` equal to
  `nexus=`: he owned no arrow before and owns none after.
- **If the rule is deleted:** the press is refused for want of arrows: no `RELOAD` line.

### BF2 — THE BREACHER RELOADS FOR FREE, AND TAKES NO COBBLESTONE (#692)

Ben, 2026-12-23: *"Breacher reloads for free, no cobblestone."*
- **Staging:** a Breacher at 0 with no cobblestone, one swing, 70 ticks; then 16 cobblestone in his hotbar, 0 again, one
  swing, 70 ticks.
- **Lines:** each time `RELOAD player=<uuid> weapon=breacher authored=60 resolved=60 …` and `NEXUS … amount=2`; `ITEMS
  material=cobblestone count=0` first, then `count=16` before the second reload and `count=16` after it.
- **If the rule is deleted:** no first reload, and 14 after the second.

### BF3 — THE REVENANT REPEATER STILL COSTS A SOUL (#692)

Ben, 2026-12-23: *"Revenant Repeater keeps costing 1 soul per shot."*
- **Staging:** the Revenant Repeater at 100; souls set 0, one right click at NoAI rr; souls set 1, one more.
- **Lines:** at 0 souls the refusal is silent (READ), so **named absences**: no `COOLDOWN start … key=revenant_repeater/right_click`
  and no `PLAYERHIT` before the second press (the control: the second press writes both); at 1, `COOLDOWN start player=<name> key=revenant_repeater/right_click base=16
  reduction=0 ticks=16 kind=weapon …` and one `PLAYERHIT` with `source=revenant_repeater/right_click element=undead
  sent=38.000 crit=false triggerScore=100` (38 x 100/100, enchant 0, charge 1, crit 1); then `SOULS player=<name> current=0`.
- **If the rule is deleted:** the first press fires.

### BF4 — A SLINGSHOT STILL USES ITS ONE NUGGET (#692)

Ben, 2026-12-23: *"Slingshots still use up one ammo item per shot."*
- **Staging:** a Slingshot, one iron nugget; released at 12 ticks (its wind) at NoAI sl; again with none.
- **Lines** (`SLINGRELEASE`, READ of its writer): `SLINGRELEASE player=<name> weapon=slingshot ticks=12 wind=12 result=shot
  ammo=iron_nugget …` and `SLINGSPEND … before=1 after=0 creative=false matched=true`; the two `ITEMS material=iron_nugget`
  lines read `count=1`, then `count=0`; then `SLINGRELEASE player=<name> weapon=slingshot ticks=12 wind=12 result=no_ammo` and
  no second `SLINGSPEND` (the control: the first).
- **If the rule is deleted:** the count stays 1 and the second release fires.

### HZ1 — THE GRANT: A KILL MAKES HIM INVISIBLE FOR 4 SECONDS (#690)

Ben, 2026-12-23: *"New elemental enchantment for Void Ranger weapons: Haze - Kills grant 2/3/4s of invisiblity. (Attacking
while invisibile removes the invisibility. Damage while invisibilty is increased by 30%)"*
- **Staging:** a Whisper of the Void at 100 with Haze III active; NoAI k1 at 10, summoned with 4 health and seeded 20.000
  (EXECUTED), so one full draw kills it.
- **Lines** (`TracedHit.line`, `Hazes.startLine`, `Hazes.endLine`; EXECUTED, `hz_theHaze_andTheBreakingShot`): `INVIS
  present=false …`; the killing `PLAYERHIT` with `source=whisper_of_the_void/draw element=void sent=40.000 crit=false
  triggerScore=100` (40 x 100/100, enchant 0, charge 1, crit 1); `HAZE start player=<name> t=…` with `level=3 ticks=80 forgot=0 refreshed=false`; `INVIS present=true …`; `HAZE end player=<name> t=…` with `reason=expired elapsed=80`; `INVIS present=false …`.
- **If the rule is deleted:** no `HAZE start`, and the second `INVIS` reads false.

### HZ2 — MOBS LOSE HIM (#690)

Ben, 2026-12-23: *"Mobs lose him (Recommended)"*
- **Staging:** as HZ1, with lz (AI, attack 0, speed 0) set on him first by `mob_target`.
- **Lines:** `TARGET tag=lz … target=self` before the kill; `HAZE start …` with `level=3 ticks=80 forgot=1 refreshed=false` (lz is the
  one that forgot him); `TARGET tag=lz … target=none` 15 ticks after the release; then `DRIVE mob_target … tag=lz refused …`
  (the server refuses the target while he is hazed) and `TARGET … target=none` again. After the end: `INVIS present=false`,
  and lz's target is REPORTED (it may take him again; it can do nothing).
- **If the rule is deleted:** `forgot=0`, and lz reads `self` throughout.

### HZ3 — THE SHOT THAT BREAKS IT CARRIES +30% (#690)

Ben, 2026-12-23: *"The shot that breaks it (Recommended)"*
- **Staging:** Haze III in the first column and Power II (+10%) in the second, both active; k1 (seeded 20.000) and NoAI v;
  three full draws: k1, then v during Haze, then v again.
- **Lines:** the kill `source=whisper_of_the_void/draw element=void sent=44.000 crit=false triggerScore=100` (40 x (1 +
  10/100)); `HAZE start …` with `level=3 ticks=80 forgot=0 refreshed=false`; at the second release, in one tick and in this order, `HAZE end player=<name> t=…` with `reason=attack` (`Hazes.endLine`, written by `HazeService.finish`, which the accepted cast calls in line), then `HAZE bonus player=<name> t=…` with `weapon=whisper_of_the_void percent=30` (`Hazes.bonusLine`, written by `WeaponFire` once the fire has returned); and, ticks later, when the arrow lands, its hit on v
  `source=whisper_of_the_void/draw element=void sent=56.000 crit=false triggerScore=100` (40 x (1 + (10 + 30)/100): the 30
  ADDS to Power's percent; multiplied it would read 57.200); `INVIS present=false`; the third hit, on v again, `sent=44.000`,
  with no second `HAZE bonus` line (the control: the second shot's).
- **If the rule is deleted:** all three read 44.000.
- **The other half** (an arrow already in flight) is UNREAD, above.

### HZ4 — A BREAKING SHOT THAT KILLS STARTS A NEW HAZE (#690)

- **Staging:** k1 and k2, both seeded 20.000; Haze III; one full draw each, the second during Haze.
- **Lines, in this order:** the first kill's `PLAYERHIT`; `HAZE start …` with `level=3 ticks=80 forgot=0 refreshed=false`; at the second release `HAZE end …` with `reason=attack` (`HazeService`), then `HAZE bonus …` with `percent=30` (`WeaponFire`), in the same tick; the breaking shot's `PLAYERHIT`, with `source=whisper_of_the_void/draw element=void sent=52.000 crit=false triggerScore=100` (40 x (1 + 30/100)), when its arrow lands; then a second `HAZE start …` with `level=3 ticks=80 forgot=0 refreshed=false`: the shot ended
  the first haze, so its own kill starts a fresh, full one (READ, `Hazes`; `HazesTest.h2_aSecondKillNeverShortens_andNeverAdds`);
  then `reason=expired elapsed=80` and `INVIS present=false`.
- **Why each order holds (READ):** the cast's accept tells `HazeService` before `weaponService.fire` returns, and `WeaponFire`
  logs the bonus after it; the arrow is launched by a task of the next tick; a hit's `PLAYERHIT` is written in the tick it
  lands, while the damage, the kill it credits and the `HAZE start` that kill gives are each a later task on the mob's and
  then his own scheduler (`EffectApplier`, `BukkitCombatant.Handle.applyDamage`, `HazeService.onCreditedKill`).
- **If the rule is deleted** (a kill by the breaking shot starts none): one `HAZE start` only.

### HZ5 — IT IS OFFERED ON THE VOID BOWS, AND NOT ON A BOW (#690)

- **Staging:** a fresh Whisper of the Void, then a Bow; `rpg enchant pool` on each (`rollstats` prints no names, READ).
- **Lines:** for the Whisper, `Unique pool: haze` (EXECUTED, `EnchantRoll.uniquePoolFor`, `hz5_theTwoPools`); for the Bow, a
  `Unique pool: …` line that does not hold `haze` (the control: the Whisper's).
- **If the rule is deleted:** the Whisper's line is empty.

### GS1 — GUNSLINGER, CAST WITH THE ABILITY STONE (#698)

Ben, 2026-12-24: *"New Kinetic Ranger Ability: Cowboy - Increases rate of fire of all ranged weapons by 50%"*, then
*"actually, change the name of Cowboy to Gunslinger"*; *"lasts 6 seconds and has a 30 seconds cooldown, costs 40 mana "*.
- **Staging:** a Fire Ranger by the Build screen's clicks, Left = Gunslinger; `CELL class=ranger element=fire`; the stone held,
  mana refilled, one driven left click; 125 ticks.
- **Lines** (`RapidFire.startLine`, `RapidFire.endLine`, `CooldownReduction.Start.line`; EXECUTED,
  `gs_theCast_theDraws_theCooldowns`): `RAPIDFIRE start player=<name> t=<T> until=<T + 120> rate=1.500`; `COOLDOWN start
  player=<name> key=gunslinger base=600 reduction=0 ticks=600 kind=active …`; the second `MANA current=` reads 40.000 less than
  the first, plus the regeneration of the 3 ticks between (REPORTED); `RAPIDFIRE end player=<name> t=<T + 120> why=expired`.
- **If the rule is deleted:** no `RAPIDFIRE` line.

### GS2 — (WITH GS2b) A BOW'S AND A SLINGSHOT'S DRAW UNDER IT (#698)

Ben, 2026-12-24: *"Bow and slingshot draw speed, crossbow rate of fire"*
- **Staging:** as GS1, with NoAI gt at 6. OFF first: a Slingshot released at 8, a Bow released at 14. Then the cast. ON: the
  Bow at 14, the Slingshot at 8, both inside the 120 ticks.
- **Lines:** OFF: `SLINGRELEASE player=<name> weapon=slingshot ticks=8 wind=12 result=below_wind` and `BOWRELEASE player=<name>
  weapon=bow ticks=14 draw=20 result=shot force=0.630 arrows=1`, neither with a `rate=` (the control: both ON lines have one). ON: `BOWRELEASE player=<name>
  weapon=bow ticks=14 draw=20 result=shot force=1.000 arrows=1 rate=1.500` (14 x 1.5 = 21.000, at or above 20; EXECUTED) and
  `SLINGRELEASE … ticks=8 wind=12 result=shot ammo=iron_nugget … rate=1.500` (8 x 1.5 = 12.000, the wind).
- **If the rule is deleted:** the ON lines equal the OFF ones.

### GS3 — (WITH GS4) A BOLTOR'S COOLDOWN UNDER IT, AND A STAFF'S LEFT ALONE (#698)

Ben, 2026-12-24: *"Accept those steps (Recommended)"*
- **Staging:** as GS1, with NoAI gc at 10. OFF: one Boltor shot. The cast. ON: one Boltor shot (its first cooldown is long
  over: 16 ticks, and more than 20 pass), then one Rotten Scepter bolt.
- **Lines:** OFF: `COOLDOWN start player=<name> key=boltor/right_click base=16 reduction=0 ticks=16 kind=weapon …`. ON: `COOLDOWN
  start player=<name> key=boltor/right_click base=11 reduction=0 ticks=11 kind=weapon …` (`RapidFire.cooldownTicks`, EXECUTED;
  `base=` prints the figure already divided). **GS4:** the scepter, ON: `COOLDOWN start player=<name>
  key=rotten_scepter/right_click base=24 reduction=0 ticks=24 kind=weapon …`, its own.
- **If the rule is deleted:** 16 both times; if every weapon were divided, the scepter reads less than 24.

### GS5 — GUNSLINGER ON THE BUILD SCREEN (#698)

- **Staging:** a Fire Ranger; the Left Active's picker opened; `dump: menu`.
- **Lines:** an option named Gunslinger whose lore holds "Cost: 40", "Cooldown: 30.0 s", "Increases rate of fire of all
  ranged weapons by 50% for 6 seconds." and "Kinetic Ranger Active" (`BuildPickerMenu.abilityOptionLore`, EXECUTED,
  `gs5_thePickersLines`).
- **If the rule is deleted** (not in `builds/ranger.yml`): no such option.

### GS6 — `/rpg cast gunslinger` IS REFUSED BEFORE IT CHARGES; `/rpg cast recall` CASTS (#698)

Ben, 2026-12-24: *"Just make it OP only"*
- **Staging:** mana refilled and read; `rpg cast gunslinger` typed as him; mana read; then, from (12, 0) facing east, `rpg cast
  recall`; back to F.
- **Lines:** `REPLY "Gunslinger is cast with the Ability Stone."` (`RpgCommand.cast`, READ;
  `CastCommandStoneOnlyTest.aStoneOnlyAbilityIsRefusedBeforeAnythingIsCharged_forAPlayerAndForADev`); the two `MANA current=`
  figures equal (full both times). **Named absences:** no `COOLDOWN start … key=gunslinger` and no `RAPIDFIRE start` in the row
  (the control: GS1's, both). Then one reply beginning `Cast Recall`.
- **If the rule is deleted:** 40 mana and the cooldown are taken, and the engine throws.

### OG1 — THE OVERGROWN TOTEM'S CAST (#697)

Ben, 2026-12-23: *"New Common Kinetic Summoner Weapon: Overgrown Totem - Summons an Overgrown Golem that has 200 HP and deals
25 Damage every 1.5s. Not ridable."*; *"30 mana, 20 seconds"*; *"Half size"*.
- **Staging:** a Water Summoner by the Build screen; the Totem at 150; mana refilled; one right click.
- **Lines** (`SummonTrace.spawn`, EXECUTED, `og_theCast_theStrike_theKnocks`): `SUMMON spawn … weapon=overgrown_totem …` with
  `summon=overgrown_golem score=150 health=300.000 damage=37.500`, then its `item=` (8 characters) (200 and 25, each x 150/100; no enchant);
  `COOLDOWN start player=<name> key=overgrown_totem/right_click base=400 reduction=0 ticks=400 kind=weapon …`; his mana down by
  30.000 between the two `MANA` lines of the press (the same tick); `SUMMONPROBE weapon=overgrown_totem … alive=true
  …` with `health=300.000/300.000`, `entity=iron_golem` and `scale=0.500`.
- **If the rule is deleted:** no spawn line.

### OG2 — THE STRIKE AND ITS TWO KNOCKS (#697)

Ben, 2026-12-23: *"Melee but it knocks back and up a bit (half block)"*
- **Staging:** as OG1, with NoAI gb at 4 blocks; he sends the golem at it with a left click; 100 ticks.
- **Lines** (`SummonTrace.hit`, `.knockUp`, `.knockBack`): at least two `SUMMON hit … victim=<gb>` lines with `authored=25.000 score=150
  sent=37.500 crit=none class=0 level=0 element=kinetic` (25 x 150/100; Empower none, Mark none), two consecutive ones'
  `tick=` 30 apart (the golem stands in reach of a body that cannot move, so nothing but its cadence spaces them); for each
  hit exactly one `SUMMON knockup … victim=<gb>` with `strength=0.330` and then exactly one `SUMMON knockback … victim=<gb>` with
  `strength=0.110`, with the hit's own tick.
- **If the rule is deleted:** hits with no knock lines.

### OG3 — HOW FAR A STRIKE MOVES A MOB: A MEASUREMENT FOR BEN (#697)

- **Staging:** as OG2 on kb, which keeps its AI (attack 0, speed 0) because a NoAI body does not take a push; its place read
  once before the cast, every 2 ticks for the 10 after it, and every 2 ticks for 80 after the order (`AT tag=kb … x= y= z=`,
  `SelfTestBeam`).
- **If kb takes him as its target by itself,** the golem may hold it, and strike it, before the ordered click: the clause
  below still holds, since it is read from the first `SUMMON hit` whenever that comes, and an `AT` line from before the cast
  always precedes it.
- **BOUND, signs only:** between the last `AT` line before the first `SUMMON hit … victim=<kb>` and the ones after it, y rises
  above its start, and at rest its distance from the golem's `at=` in that hit line is greater than it was.
- **MEASURED, for THE BOOT'S READINGS, no pass or fail:** the highest rise above the start, and the ground distance carried
  once it is at rest, for the first hit. He asked for about half a block.
- **If the rule is deleted:** kb does not leave the floor.

### OG4 — IT LEAVES A FAR MOB FOR ONE NEAR HIM, WITH NO HIT ON HIM (#697)

- **Staging:** ta, 18 blocks east, set on him (`mob_target`, from (12, 0), since its reach is 16), read (`TARGET … target=self`);
  he returns to F; the Totem cast at 150; 70 ticks; tb summoned 4 blocks south and set on him; 100 ticks.
- **Lines** (`SummonTrace.target`, `SummonTrace.stance`; the flight executed on the goal's own decisions,
  `og4_itLeavesItsPost_andThrowsNothing_whereTheMiniGolemThrows`), with a and b the two mobs' ids:
  - `SUMMON target …` with `target=<a> why=targeting reason=acquired:targeting`;
  - `SUMMON stance …` with `stance=screen from=idle target=<a> directed=false dist_him=18.000`;
  - after tb is set on him, `SUMMON target …` with `target=<b> why=targeting reason=switched:targeting->targeting`;
  - `SUMMON stance …` with `stance=charge from=screen target=<b> directed=false dist_him=4.000`;
  - at least one `SUMMON hit … victim=<b> authored=25.000 score=150 sent=37.500 …`.
  Both `SUMMONPROBE` lines read our guard's `target=`: a's id, then b's. (After a strike has pushed tb, a further `dist_him=`
  may differ: only the first of each is bound.)
- **Named absence:** no `SUMMON hit` with `victim=<a>` (the control: this row's own hits, `victim=<b>`).
- **If the rule is deleted** (it holds the far mob, as before #697's second commit): `target=<a>` throughout, and no hit on b.

### OG5 — IT THROWS NOTHING (#697), read in OG4's and OG6's windows

- **Named absence:** no `SUMMON bolt` line with `weapon=overgrown_totem` in the whole run, OG4's 70 ticks before a far target
  above all. **The control is OG6:** the Mini Golem, on the same staging, writes them.

### OG6 — THE MINI GOLEM IS UNCHANGED (#697)

- **Staging:** tc as OG4's ta; the Overgrown Totem cast; Mini Golem Seeds cast while its golem stands; `clear_state`; the seeds
  cast again; 70 ticks; NoAI mb summoned at (4, 3) and ordered with a left click; 80 ticks.
- **Lines:** the second cast is refused: `SUMMON refused … weapon=mini_golem_seeds verdict=REFUSED_FULL max=1 …`
  (`SummonService`), with no `SUMMON spawn` for it (the control: the third cast's) and no mana taken. The third: `SUMMON spawn … weapon=mini_golem_seeds …`, his
  mana down by 45.000; at least one `SUMMON bolt … weapon=mini_golem_seeds … victim=<c> …` before the order (2 by the flight in
  the numbers test), and the bolt's hit on tc `authored=25.000 score=150 sent=37.500 crit=none class=0 level=0
  element=kinetic`; then on mb at least one `SUMMON hit … victim=<mb>`, the melee `authored=50.000 score=150 sent=75.000
  crit=none class=0 level=0 element=kinetic`, each with a `SUMMON knockup … victim=<mb>` with
  `strength=0.400`. **Named absence:** no `SUMMON knockback` line with `weapon=mini_golem_seeds` (the control:
  OG2's, with `weapon=overgrown_totem`).
- **If the rule is deleted** (the Overgrown Golem's options leak into every vanguard): no bolt, or a knockback line.

### OG7 — IT CANNOT BE RIDDEN (#697)

- **Staging:** the golem cast; an empty hand; `mount: overgrown_totem`.
- **Lines:** `DRIVE mount weapon=overgrown_totem body=<golem> cancelled=true vehicle=none tick=…` (`SelfTestRide`). The refusal is that one line's own
  two fields.
- **If the rule is deleted:** `vehicle=` names the golem.

### OG8 — THE TOTEM'S TOOLTIP (#697)

- **Lines:** at 100, `HELD overgrown_totem …` whose lore holds "Summon Health: 200", "Summon Damage: 25", "Attack Speed: 1.5s",
  "Raise the Overgrown Golem Right-Click", "Cooldown: 20.0s | Mana Cost: 30", "Charge Left-Click" and "Common Summoner Weapon"
  (EXECUTED). **Named absence:** no lore line holding `Bolt` (the control: RC1's lore, in the
  same probe, holds "Light Bolt Right-Click").
- **If the rule is deleted:** no summon figures.

### RS1 — THE RUSTY SWORD (#694)

Ben, 2026-12-23: *"New Common Kinetic Melee Weapon, Rusty Sword. 1.7 attack speed and 22 Damage"*
- **Staging:** class melee; the sword at 100, dumped; set to 150; 20 ticks, so its swing is fully charged; one driven attack on
  NoAI rs.
- **Lines:** `HELD rusty_sword …` with "Melee Damage: 22", "Attack Speed: 1.7" and "Common Melee Weapon"; one
  `PLAYERHIT` with `source=rusty_sword/left_click element=kinetic sent=33.000 crit=false triggerScore=150` (22 x 150/100,
  enchant 0, bonus 0, charge 1, crit 1; EXECUTED, `rs_rc_theRustySwordAndTheRottenScepter`).
- **If the rule is deleted:** the give is refused.

### RC1 — THE ROTTEN SCEPTER'S TOOLTIP (#696)

Ben, 2026-12-23: *"New Common Kinetic Mage Weapon, Rotten Scepter: 26 Damage, 1.2s Cooldown, 4 Mana. Fires a slow moving bolt
of light (White with very small ammounts of cyan and light blue particles)"*
- **Lines:** at 100, `HELD rotten_scepter …` with "Light Bolt Right-Click", "Fires a slow bolt of light.", "Magic Damage: 26",
  "Cooldown: 1.2s | Mana Cost: 4" and "Common Magic Weapon" (EXECUTED).

### RC2 — ITS BOLT (#696)

- **Staging:** the scepter at 150; NoAI rb at 10; mana refilled; one right click east.
- **Lines:** his mana down by 4.000 between the press's two `MANA` lines; `COOLDOWN start player=<name>
  key=rotten_scepter/right_click base=24 reduction=0 ticks=24 kind=weapon …`; within the row's 30-tick wait, one `PLAYERHIT` on
  rb with `source=rotten_scepter/right_click element=kinetic sent=39.000 crit=false triggerScore=150` (26 x 150/100, enchant 0,
  bonus 0, charge 1, crit 1).
- **If the rule is deleted:** the give is refused.

### RC3 — ITS REACH (#696)

- **Staging:** as RC2 with rf at 34, then rf removed and rx at 37; he faces level east for both, 60 ticks each. The second
  press is more than 24 ticks after the first, so its cooldown is over.
- **Lines:** one `PLAYERHIT … source=rotten_scepter/right_click … sent=39.000` on rf. **Named absence:** none on rx (the control: rf's), whose press
  still writes its own `COOLDOWN start` line. The bolt lives 50 ticks at 0.7 (EXECUTED: 0.7 x 50 = 35.000 blocks).
- **If the rule is deleted** (no lifetime): rx is hit.

### WB1 — THE WOODEN BUCKLER (#689)

Ben, 2026-12-23: *"change the name of the Buckler to Wooden Buckler"*
- **Lines:** after `rpg give buckler` (the id unchanged), `HELD shield SHIELD x1 name="Wooden Buckler" …` (the probe prints a
  shield by its material, READ, `SelfTestDrivers.itemId`).
- **If the rule is deleted:** `name="Buckler"`.

## CC'S CALLS

1. **No probe and no driver was added.** BQ2 is UNREAD for want of a driver that holds a real draw (UNREAD says what it would
   have to reach).
2. **HZ5 reads `rpg enchant pool`, not `rollstats`,** which prints no enchant names (READ).
3. **GS5's row is a Fire Ranger's.** The pool is the class's, so any element's picker lists Gunslinger.
4. **RS1 gives the sword at 100 for its tooltip and strikes at 150,** so the printed 22 and the dealt 33.000 cannot be
   mistaken for one another. OG8 and RC1 dump at 100; OG1 to OG6, RC2, RC3 and TB2 strike at 150.
5. **GS2b, GS4 and OG5 are not rows of their own in the file:** they are read in GS2, GS3, and OG4 with OG6.
6. **The Totem's words are dated 2026-12-23,** as #697 and `docs/PLAYTEST.md` date them; the seat's brief says 2026-12-24.
7. **BQ1's "no arrow" is `count=` equal to `nexus=`,** not `count=0`: the probe counts the quiver slot's own picture of arrows.

8. **AMENDMENT 1 (2026-12-24, before any boot; the seat's A1.1 to A1.7):** BQ7's notice is `PlumeNotice`'s; `HAZE end` comes
   before `HAZE bonus`; the run's upper bound is executed, and TB1 sets the time back to 18000 after the ask; his name and his
   id are told apart; two named absences dropped (OG7's `RIDE mount`, GS6's exception) and TB1's and RS1's flair lines with
   them; every other one names its control in this run. **OG3 gained reads of kb's place before the cast and through the 10
   ticks after it** (CC'S CALL: without them a golem that struck kb before the order could have left no read before its first
   hit). Its waits still sum to the same figure.

## THE BOOT'S READINGS

### THE BOOT OF `33d99b71`, 2026-12-24: RUN. ALL 34 ROWS RAN; 28 SAME, 1 SAME WITH A WRONG WORD IN THE PREDICTION, 5 NOT AS PREDICTED (BF3, HZ1, HZ2, HZ3, HZ4) FOR THE SEAT'S RULING, 0 UNREAD; 0 DAMAGE TO BEN

**Run 2026-12-24 on `33d99b7186e3623d98c0ccf992f63548ab320684`. The seat booted it; Ben typed the one command, answered the
one question and typed `/stop`.** These readings were written by a helper of the seat, not by the booter. Nothing above the
heading `## THE BOOT'S READINGS` was changed; the lines above that say the gate is not run were true until this boot.

**Whose word each claim is.** The checklist is **the seat's record** (`BOOTER-RECORD.md`, kept with the boot's evidence)
unless a line says otherwise. PART A, PART B, SAFETY and the counts are **READ or EXECUTED by the reader** on the boot's
saved log (420964 bytes, 3255 lines) and on its `[Rpg]` lines from `SELFTEST eighth-update setup START` to `SELFTEST RUN
FINISHED` (2855 lines, "the run's lines" below). In a quoted line `<name>` and `<uuid>` stand for his name and id, a body's
id is cut to its first eight characters, and `…` marks a cut; no figure is retyped by hand from memory.

#### THE CHECKLIST (C1 to C15), ticked

| step | what it printed |
|---|---|
| C1 | the seat approved the boot of the gate at `33d99b71` from origin; Ben typed "Ready" himself, in the chat, after the seat asked |
| C2 | `git ls-remote --heads origin`, read twice (the second at 20:06:03), the same: `gate/eighth-update` `33d99b7186e3623d98c0ccf992f63548ab320684`, `u8/l-gunslinger` `23e60907ba92e12bbeb71ee72efc37271a88fe07`, master `c109fe74b7ed1121685b75dbdf26fd6973097253`; `git rev-parse HEAD` equal to the gate's; `git status --porcelain` 0 lines; CI by head: #698 `23e60907` and #699 `33d99b71`, two runs each, all `COMPLETED/SUCCESS` |
| C3 | `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still flagged; the sweep is not blind`; `swept 3259 files in the WORKING TREE (tracked + untracked, ignores honoured): 69 LF, 3190 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is mixed.`; exit 0 |
| C4 | `java.exe` 0, `javaw` 0, `tail` 0; again at 20:06:03, `java.exe=0 tail=0` |
| C5 | the baseline log copied, 19209 = 19209 bytes; its line `[Rpg] Build: 1022bc21` |
| C6 | a new folder, `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-24-pre-eighth-update`: `run\world` 196 = 196 files, 207466348 = 207466348 bytes; `run\plugins\Rpg` 361 = 361 files, 1471764 = 1471764 bytes; his profile SHA-256 `02d91343578d02fc350b36dff2a45a6480731626b85002cbe90b3eb5c693885e`, `schemaVersion` 6, `quiver` 0, `lifetimeXp` 712711; his builds file SHA-256 `260870da70acdf8412f95cc8ecd700eb1aed1c2920483f119dd330d52f334447`, `schemaVersion` 5 |
| C7 | before: difficulty `"normal"`; `fall_damage = 1b`; **`advance_time = 0b`**; `raining = 0b`, `thundering = 0b`; the overworld's clock 25000. After: difficulty `"normal"`, `fall_damage = 1b`, **`advance_time = 0b`**, both weather flags `0b`, the clock 25000. See **THE NIGHT**, below the table |
| C8 | the boot command was `./scripts/dev-server.sh --refresh-content`; after it the data folder held `gunslinger.yml`, no `ammo:` key in `breacher.yml` or `bow.yml`, `display_name: "Wooden Buckler"`, Gunslinger in `builds/ranger.yml`, 49 weapon files, 64 enchant files |
| C8b | `run/plugins/Rpg/config.yml` line 12: `  dev-pack-on-join: true`, under `mining:`, as predicted |
| C9 | "BOOTING NOW", with "Ben: do NOT log in until I tell you R0 passed.", the whole of one message that ended a turn, just after 20:06:03; the boot command went in a later turn, 40 s after |
| C10 | **the three times:** start mark 20:06:54.611; the deployed jar 20:10:09.635; `latest.log`'s first line 20:10:10. Then `Done (6.867s)!` at 20:10:17 in that log. The console was fed from a file, 131 lines |
| C11 | R0 read at **20:10:26** with 0 `joined the game`; a second read at 20:10:35 still 0; "R0 PASSED" then the whole of one message; **his first `joined the game` 21:20:42**, seventy minutes after R0 was read |
| C12 | `run/ops.json` holds his id at level 4; `server.properties` `gamemode=survival`. READ in the log: `SELFTEST RUN CAPTURED armour=4 offhand=0 class=mage …`; `SELFTEST eighth-update setup DONE ticks=28`; `SELFTEST RUN RESTORED xp=712711 cell=mage/fire gamemode=SURVIVAL held=0 mana=154.0 trace=false spawn_mobs=false time=1000 weather=clear blocks=0 …` |
| C13 | 21:20:47, `<name> issued server command: /rpg selftest eighth-update`; `SELFTEST RUN START eighth-update rows=34 selftest=33d99b71 …`; the run finished at 21:24:13 |
| C14 | his `/stop` at 21:24:15, `Stopping server`, his `left the game`, the log's last line `[MoonriseCommon] Awaiting termination of I/O pool for up to 60s...`; `java.exe` 0. The seat had started no `tail` of its own; the one `tail` (the feeder) was killed; the `tail` count then 0. What moved: WHAT THE RUN LEFT MOVED, below |
| C15 | EXECUTED again by the reader over the run's lines: **0** `LOOP stopped name=.* dead=false`; **0** `REGEN untracked player=`; **0** `REGEN unpaid player=`; **0** `SUMMON end-failed`, `step-failed` or `start-failed`; **0** `reached the engine`. Controls: **35** `SELFTEST eighth-update … START` lines, **7** `SUMMON spawn ` lines; the seat's record: each pattern on a scratch line of its form reads 1. Also 0 `SKIPPED`, 0 `AMBIGUOUS`; and over the whole log 0 lines of `WARN]`, `Refusing`, `Skipping`, `SEVERE` or `ERROR]` |

**THE NIGHT.** `advance_time` read OFF (`0b`) before and after the run, so the night did not run down at all. The margin of
775 ticks in C7 was never drawn on, and **this boot does not test it**: a run with `advance_time` on has not been made. The
log agrees: after the ask had held the run for 305 ticks, TB1's `time set 18000` answered `Clock minecraft:overworld is
already set to 18000 tick(s)`.

#### PART A

R0 was read by the seat at 20:10:26 with nobody online. That first output was not saved to a file; the source here is **the
same script re-run at 21:26:13 on the saved 18449-byte copy of the log** (146 lines, last line `PARSECHECK END`), which the
seat compared with what it had read on screen and found the same. The reader also ran the 14 lines of R0e against that copy.

| line | predicted | printed | reading |
|---|---|---|---|
| R0c | `[Rpg] Build:` the head, shortened; not `-dirty`, not `unknown` | `[Rpg] Build: 33d99b71`, count 1; HEAD `33d99b71`; tree `fd453e18b90b00eab4fbb327e1d65ce67bacfae2`; 0 status lines | SAME |
| R0d | each pair EQUAL | 11 of 11 EQUAL: the scenario (48274 bytes) and the ten classes | SAME |
| R0e | 14 lines, each once; 0 `Skipping malformed` | each of the 14, as a whole line, count 1 (EXECUTED by the reader); 0 `Skipping malformed` | SAME |
| R0e, the four others | `Loaded 1 key item(s) [eye_of_enderman]`; three REPORTED | that line once; `Smelting Touch: 163 smelting inputs read, 0 named twice (the first kept)`; `Friends: loaded 0 friendships, 0 waiting requests, 1 known names`; `Friend command /friend registered as [friend, rpg:friend, f, rpg:f]` | SAME |
| R0f | one line, 1036 scenarios across 104 gates, ending `seventh-update, eighth-update]` | count 1, the head and the tail exact | SAME |
| R0g | the PACK line; `PACK server=none required=false hash=absent` | `PACK file=pack/rpg-pack.zip sha1=4725ee412d558d1c06e3980fe278d5e9139d440b bytes=33263`; `PACK server=none required=false hash=absent`; 0 PACK warnings | SAME |
| R0i | the named absences 0 before his join | 0 warnings, 0 `[Rpg]` WARN, 0 traces, 0 exceptions, 0 `SUMMON`, `HAZE`, `RAPIDFIRE` or `QUIVER` lines. Controls: the Refusing line reads 1; after his join `SUMMON spawn` 7, `HAZE start` 5, `RAPIDFIRE start` 3, `QUIVER refill` 143 (EXECUTED by the reader) | SAME |
| R0k | 2 `[Server]` lines; exactly 1 parse reply after `Done`, the control's (`Expected double`); 0 of ours a parse error | 2; 1 `<--[HERE]` with 1 `Expected double`, on the control; 0 `Unknown or incomplete command`. Replies: 41 `Players only.`, 2 `Run this as a player.`, 1 `No player was found` | SAME |

*R0k, seen and not a clause:* the two `PARSECHECK` lines are the last two of the saved log, both AFTER every reply, so in the
log's order the replies do not lie between the brackets. The counts above are taken over every line after `Done`.

The gate has no line R0a or R0b; the script also printed Paper 26.3-273 and packetevents v2.14.0.

#### PART B, THE 34 ROWS

**TB1: SAME.**
- `HELD tattered_bow BOW x1 name="Tattered Bow" [white] italic lore=["Gear Score: 100" [gray, aqua]; "Kinetic" [white]; "" []; "Ranged Damage: 20" [gray, red]; "Draw Time: 0.9s" [gray, red]; "" []; "Common Ranged Weapon" [white]]`
- `REPLY "<name> has the following entity data: "rpg:bow/tattered_bow""`
- **THE ASK:** `ASK 1 question="Does the item in your hand look like a bow, and not like a purple and black cube?" answer="yes" ticks=305`. **He answered "yes": the pass.** The pack's status for him, at his join: `MINING pack status player=<name> status=ACCEPTED`, then `status=DOWNLOADED` (both 21:20:42), then `status=SUCCESSFULLY_LOADED` (21:20:43), for the offer `sha1=4725ee412d558d1c06e3980fe278d5e9139d440b bytes=33263`, the pack of R0g.

**TB2: SAME.** Two hits in the row, on tw.
- `BOWRELEASE player=<name> weapon=tattered_bow ticks=18 draw=18 result=shot force=1.000 arrows=1`, then `PLAYERHIT … source=tattered_bow/draw target=87901935… zombie element=kinetic sent=30.000 crit=false triggerScore=150`
- `BOWRELEASE player=<name> weapon=tattered_bow ticks=17 draw=18 result=shot force=0.927 arrows=1`, then `PLAYERHIT … source=tattered_bow/draw target=87901935… zombie element=kinetic sent=27.809 crit=false triggerScore=150`

**BQ1: SAME.**
- After the 10: `count=11 capacity=24 rate=2 tick=85114`, `count=12 capacity=24 rate=2 tick=85124`, `count=13 capacity=24 rate=2 tick=85134`, `count=14 capacity=24 rate=2 tick=85144`; then `NEXUS slot=8 material=arrow amount=14`.
- After the 22: `count=23 capacity=24 rate=2 tick=85154`, `count=24 capacity=24 rate=2 tick=85164`, and no further refill line before the row's end; then `NEXUS slot=8 material=arrow amount=24`.
- `ITEMS material=arrow count=15 gear=0 slots=[8:15] nexus=15` before, `ITEMS material=arrow count=24 gear=0 slots=[8:24] nexus=24` after: `count=` equal to `nexus=` both times.

**BQ3: SAME.**
- The bow held: `count=6 capacity=24 rate=5 tick=85219`, `count=7 capacity=24 rate=5 tick=85223`, `count=8 capacity=24 rate=5 tick=85227`, `count=9 capacity=24 rate=5 tick=85231`: 4 apart.
- The sword held: `count=10 capacity=24 rate=2 tick=85238`, `count=11 capacity=24 rate=2 tick=85248`, `count=12 capacity=24 rate=2 tick=85258`, `count=13 capacity=24 rate=2 tick=85268`: every one `rate=2`, 10 apart.

**BQ4: SAME.**
- The sword held: `count=4 capacity=24 rate=2 tick=85305`, `count=5 capacity=24 rate=2 tick=85315`, `count=6 capacity=24 rate=2 tick=85325`; then `NEXUS slot=8 material=arrow amount=6`.

**BQ5: SAME.**
- `REPLY "Quiver: 42/42 (yours, holding bow)" [green]`; `NEXUS slot=8 material=arrow amount=42`; one clamp line in the row, `QUIVER clamp player=<name> from=42 to=24 tick=85378`; `NEXUS slot=8 material=arrow amount=24`.

**BQ6: SAME.**
- `DRIVE swing PlayerArmSwingEvent HAND item=bow`.
- Named absences, EXECUTED over the row's 52 lines: 0 lines beginning `RELOAD`, 0 beginning `HUD`, 0 holding `Reloading`. **The control, BF1,** writes one of each: its lines are quoted there.

**BQ7: SAME.**
- `BOWRELEASE player=<name> weapon=bow ticks=20 draw=20 result=no_rounds force=1.000 arrows=0`; `REPLY actionbar "Your quiver is empty." [gray]`; one hold line, `HUD hold-end player=<name> reason=plume_no_rounds start=85487 until=85517 tick=85523`.
- The first refill: `count=1 capacity=24 rate=2 tick=85496`. REPORTED: that is 9 ticks after the notice's own `start=85487`, inside the one tick either way the row allows; the release line carries no tick.
- Named absence: 0 `PLAYERHIT` in the row (the control: TB2's two).

**BF1: SAME.**
- `RELOAD player=<uuid> weapon=boltor authored=60 resolved=60 start=85569 completesAt=85629`: 60 apart. `REPLY actionbar "Reloading..." [gray]`; `HUD hold-end player=<name> reason=quiver_reload_started start=85569 until=85599 tick=85603`; `NEXUS slot=8 material=arrow amount=8`.
- `ITEMS material=arrow count=0 gear=0 slots=[] nexus=0` before, `ITEMS material=arrow count=8 gear=0 slots=[8:8] nexus=8` after.

**BF2: SAME.**
- First: `ITEMS material=cobblestone count=0 gear=0 slots=[] nexus=0`; `RELOAD player=<uuid> weapon=breacher authored=60 resolved=60 start=85666 completesAt=85726`; `NEXUS slot=8 material=arrow amount=2`.
- Second: `ITEMS material=cobblestone count=16 gear=0 slots=[7:16] nexus=0`; `RELOAD player=<uuid> weapon=breacher authored=60 resolved=60 start=85739 completesAt=85799`; `NEXUS slot=8 material=arrow amount=2`; then the same `count=16` line again.

**BF3: NOT AS PREDICTED: FOR THE SEAT'S RULING.** The second press, at "1 soul", fired nothing, because he never had the soul.
- Predicted at the second press: `COOLDOWN start … key=revenant_repeater/right_click base=16 …` and one `PLAYERHIT` of 38.000. **Printed: neither.** EXECUTED over the row's 70 lines: 0 `COOLDOWN`, 0 `PLAYERHIT`.
- `CMD /rpg souls set 1` answered `REPLY "SOULS player=<name> current=0 max=0 harvesting=1 seeded=true" [dark_green]`: still 0 souls, with a maximum of 0. Both presses then read `USE result useItemInHand=DENY useInteractedBlock=DENY`.
- The named absences of the first press (0 souls) read 0, **but their control is the second press, which wrote neither line, so those absences are blind.** The last clause, `current=0`, reads as written, of a player who never held a soul.
- READ, for the seat, not a ruling: `/rpg souls set` clamps to 0..max (`RpgCommand.soulsSet`), and the row puts on no armour with Soul Bank. `GATE-revenant-repeater.yml` stages an enchanted chestplate before its own `rpg souls set 1`, and its gate predicts `max=30` with it and `max=0` without. **So this boot did not read whether the Repeater still costs a soul.**

**BF4: SAME.**
- `ITEMS material=iron_nugget count=1 gear=0 slots=[7:1] nexus=0`; `SLINGRELEASE player=<name> weapon=slingshot ticks=12 wind=12 result=shot ammo=iron_nugget item=iron_nugget slot=7 speed=1.500 bonus=8.000 crit=0.000`; `SLINGSPEND player=<name> slot=7 ammo=iron_nugget before=1 after=0 creative=false matched=true`; `ITEMS material=iron_nugget count=0 gear=0 slots=[] nexus=0`.
- Then `SLINGRELEASE player=<name> weapon=slingshot ticks=12 wind=12 result=no_ammo`, and no second `SLINGSPEND` in the row (the control: the first).

**HZ1: NOT AS PREDICTED: FOR THE SEAT'S RULING.** One field: `forgot=`, predicted 0, printed 1.
- `INVIS present=false ticks=0 …`; `PLAYERHIT … source=whisper_of_the_void/draw target=945fbdbe… zombie element=void sent=40.000 crit=false triggerScore=100`; **`HAZE start player=<name> t=86029 level=3 ticks=80 forgot=1 refreshed=false`**; `INVIS present=true ticks=55 …`; `HAZE end player=<name> t=86109 reason=expired elapsed=80`; `INVIS present=false ticks=0 …`. Every other bound field is as predicted.
- See THE `forgot=` COUNT, below the rows.

**HZ2: NOT AS PREDICTED: FOR THE SEAT'S RULING.** One field: `forgot=`, predicted 1, printed 2.
- `TARGET tag=lz 9a29e6dc… type=zombie target=self dead=false`; **`HAZE start player=<name> t=86178 level=3 ticks=80 forgot=2 refreshed=false`**; `TARGET tag=lz 9a29e6dc… type=zombie target=none dead=false`; `DRIVE mob_target 9a29e6dc… tag=lz refused tick=86188`; `target=none` again; `HAZE end player=<name> t=86258 reason=expired elapsed=80`; `INVIS present=false ticks=0 …`. Every other bound clause is as predicted: lz lost him, and the server refused him to it.
- REPORTED: after the end lz read `target=self` again.

**HZ3: NOT AS PREDICTED: FOR THE SEAT'S RULING.** Two of the row's clauses differ: `forgot=`, predicted 0, printed 1; and the killing hit, predicted `sent=44.000`, printed `sent=40.000`.
- The first hit, on k1: **`PLAYERHIT … source=whisper_of_the_void/draw target=5cb8f0c4… zombie element=void sent=40.000 crit=false triggerScore=100`**, with `REPLY "Slot 1 active: Power II (+10% damage)." [green]` printed before it.
- **`HAZE start player=<name> t=86327 level=3 ticks=80 forgot=1 refreshed=false`**.
- As predicted: `HAZE end player=<name> t=86335 reason=attack elapsed=8`, then `HAZE bonus player=<name> t=86335 weapon=whisper_of_the_void percent=30`; the hit on v, `target=49b1d53b… zombie element=void sent=56.000 crit=false triggerScore=100`; `INVIS present=false ticks=0 …`; the third hit, on v again, `target=49b1d53b… zombie element=void sent=44.000 crit=false triggerScore=100`; one `HAZE bonus` line in the row.
- READ, for the seat, not a ruling: a held weapon's damage enchants reach his stats by `PlayerHealthSystem`'s reconcile loop, which runs every 5 ticks (`RECONCILE_PERIOD_TICKS`). The row makes Power active and releases 3 ticks later by its own waits (2, then 1). The two later shots carry Power's 10 (56.000 and 44.000), 16 ticks and more after it. **That no pass fell in those 3 ticks is an INFERENCE: the log prints no line for the pass.** The other Haze rows stage no damage enchant, so nothing like it could show in them.

**HZ4: NOT AS PREDICTED: FOR THE SEAT'S RULING.** One field, twice: `forgot=`, predicted 0 and 0, printed 1 and 2.
- In this order: the first kill, `target=84cfe049… zombie element=void sent=40.000 crit=false triggerScore=100`; **`HAZE start player=<name> t=86420 level=3 ticks=80 forgot=1 refreshed=false`**; `HAZE end player=<name> t=86428 reason=attack elapsed=8`; `HAZE bonus player=<name> t=86428 weapon=whisper_of_the_void percent=30`; the breaking shot, `target=bf0d86c3… zombie element=void sent=52.000 crit=false triggerScore=100`; **`HAZE start player=<name> t=86433 level=3 ticks=80 forgot=2 refreshed=false`**; `HAZE end player=<name> t=86513 reason=expired elapsed=80`; `INVIS present=false ticks=0 …`. Every other bound field, and the order, are as predicted.

**HZ5: SAME.**
- The Whisper: `REPLY "Unique pool: haze" [gray]`. The Bow: `REPLY "Unique pool: kinetic_tremors" [gray]`, which does not hold `haze` (the control: the Whisper's).

**GS1: SAME.**
- `CELL class=ranger element=fire`; `RAPIDFIRE start player=<name> t=86605 until=86725 rate=1.500`; `COOLDOWN start player=<name> key=gunslinger base=600 reduction=0 ticks=600 kind=active tick=86605`; `RAPIDFIRE end player=<name> t=86725 why=expired`.
- `MANA current=100.000 max=100.000 tick=86603`, then `MANA current=60.100 max=100.000 tick=86607`. REPORTED: 40.000 less, and 0.100 of regeneration.

**GS2, with GS2b: SAME.**
- OFF: `SLINGRELEASE player=<name> weapon=slingshot ticks=8 wind=12 result=below_wind`; `BOWRELEASE player=<name> weapon=bow ticks=14 draw=20 result=shot force=0.630 arrows=1`. Neither has a `rate=`.
- The cast: `RAPIDFIRE start player=<name> t=86815 until=86935 rate=1.500`. ON: `BOWRELEASE player=<name> weapon=bow ticks=14 draw=20 result=shot force=1.000 arrows=1 rate=1.500`; `SLINGRELEASE player=<name> weapon=slingshot ticks=8 wind=12 result=shot ammo=iron_nugget item=iron_nugget slot=2 speed=1.500 bonus=8.000 crit=0.000 rate=1.500`, both before `RAPIDFIRE end player=<name> t=86935 why=expired`.

**GS3, with GS4: SAME.**
- OFF: `COOLDOWN start player=<name> key=boltor/right_click base=16 reduction=0 ticks=16 kind=weapon tick=87015`.
- The cast: `RAPIDFIRE start player=<name> t=87040 until=87160 rate=1.500`. ON: `COOLDOWN start player=<name> key=boltor/right_click base=11 reduction=0 ticks=11 kind=weapon tick=87045`.
- GS4, ON: `COOLDOWN start player=<name> key=rotten_scepter/right_click base=24 reduction=0 ticks=24 kind=weapon tick=87053`.

**GS5: SAME IN WHAT IT TESTS, A WRONG WORD IN THE PREDICTION.**
- Predicted "an option named Gunslinger". Printed: `SLOT 12 PRISMARINE_SHARD name="Gunslinger Left" [white, yellow] italic lore=["Cost: 40" [gray, red]; "Cooldown: 30.0 s" [gray, red]; "" []; "Increases rate of fire of all ranged weapons by 50% for 6 seconds." [gray]; "" []; "Kinetic Ranger Active" [white]; "Current" [green]]`. All four lore lines are as predicted, letter for letter.
- Why it cannot hide a wrong game: the picker adds the slot's word to every option (`name="Solar Lance Left"`, `name="Recall Left"` in the same dump), and GATE-seventh-update's readings show the same form (`"Recall Left"`). The option is there, once, with its own words and figures.

**GS6: SAME.**
- `REPLY "Gunslinger is cast with the Ability Stone." [yellow, white]`; `MANA current=100.000 max=100.000 tick=87246`, then `MANA current=100.000 max=100.000 tick=87248`: equal, full both times.
- Named absences, EXECUTED over the row's 44 lines: 0 `COOLDOWN` lines, 0 `RAPIDFIRE` lines (the control: GS1's, both).
- Then one `REPLY "Cast Recall" [aqua, white]`. The reply is all the row reads of Recall: no probe reads where it carried him.

**OG1: SAME.**
- `SUMMON spawn owner=<uuid> weapon=overgrown_totem body=7e2d4101… at=104.50 201.00 -5.50 summon=overgrown_golem score=150 health=300.000 damage=37.500 item=dcca1057`; `COOLDOWN start player=<name> key=overgrown_totem/right_click base=400 reduction=0 ticks=400 kind=weapon tick=87326`; `MANA current=100.000 max=100.000 tick=87326`, then `MANA current=70.000 max=100.000 tick=87326`.
- `SUMMONPROBE weapon=overgrown_totem body=7e2d4101… alive=true health=300.000/300.000 …`, with `entity=iron_golem scale=0.500 item=dcca1057`.

**OG2: SAME.** Three hits on gb, at ticks 87414, 87444 and 87474: 30 apart, twice.
- Each hit: `victim=840703d0… authored=25.000 score=150 sent=37.500 crit=none class=0 level=0 element=kinetic tick=87414 …` (then `tick=87444`, `tick=87474`).
- After each, one `SUMMON knockup … strength=0.330 tick=87414 …`, then one `SUMMON knockback … strength=0.110 away=0.924 0.381 tick=87414 …`, and the same pair at 87444 and at 87474, on the hit's own tick.

**OG3: SAME in its two bound signs; the measurement is under OG3, THE MEASUREMENT, below.**
- The last place before the first hit: `AT tag=kb 7ea29e46… x=108.500 y=201.000 z=-3.500`. The hit: `at=106.65 201.00 -4.26 victim=7ea29e46… authored=25.000 score=150 sent=37.500 crit=none class=0 level=0 element=kinetic tick=87581 …`.
- y rises above its start: `x=108.754 y=201.512 z=-3.395`. At rest it is farther from the golem's `at=`: at `x=108.957 y=201.000 z=-3.313` it is 2.494 blocks from it, and was 2.000 (EXECUTED, perl).
- REPORTED: kb took him as its target by itself, as the row allows, so the golem was already after it before the order (`why=targeting reason=acquired:targeting tick=87559`, then `why=directed reason=switched:targeting->directed tick=87571`). The first hit came after both.

**OG4: SAME.** a is `7e9f8a04…`, b is `afc94fa2…`.
- `TARGET tag=ta 7e9f8a04… type=zombie target=self dead=false`; `target=7e9f8a04… why=targeting reason=acquired:targeting tick=87730 …`; `stance=screen from=idle target=7e9f8a04… directed=false dist_him=18.000 tick=87730 …`.
- After tb is set on him: `target=afc94fa2… why=targeting reason=switched:targeting->targeting tick=87802 …`; `stance=charge from=screen target=afc94fa2… directed=false dist_him=4.000 tick=87802 …`.
- Three hits on b, the first `victim=afc94fa2… authored=25.000 score=150 sent=37.500 crit=none class=0 level=0 element=kinetic tick=87840 …`.
- The two probes: `target=7e9f8a04… tier=targeting …`, then `target=afc94fa2… tier=targeting …`.
- Named absence, EXECUTED over the run's lines: 0 `SUMMON hit` with a as its victim (the control: 3 with b).

**OG5 (read in OG4's and OG6's windows, not a row of the file): SAME.** EXECUTED over the run's lines: 0 `SUMMON bolt` lines with `weapon=overgrown_totem`. The control: 2 `SUMMON bolt` lines in the run, both `weapon=mini_golem_seeds`, in OG6.

**OG6: SAME.** c is `93422e52…`, mb is `91e616e9…`.
- The second cast: `SUMMON refused owner=<uuid> weapon=mini_golem_seeds verdict=REFUSED_FULL max=1 item=-`, no spawn line for it, and `MANA current=100.000 max=100.000 tick=88014` on both sides of it.
- The third: `SUMMON spawn owner=<uuid> weapon=mini_golem_seeds body=aeab3ba2… at=104.50 201.00 -5.50 summon=mini_golem score=150 health=480.000 damage=75.000 item=b0c6f5f8`; `MANA current=100.000 max=100.000 tick=88023`, then `MANA current=55.000 max=100.000 tick=88023`.
- Two bolts at c before the order, `victim=93422e52… aim=122.50 201.98 -3.50 dist=18.111 tick=88023 …` and `victim=93422e52… aim=122.50 201.98 -3.50 dist=12.583 tick=88083 …`; each one's hit, `victim=93422e52… authored=25.000 score=150 sent=37.500 crit=none class=0 level=0 element=kinetic …`, at ticks 88037 and 88093.
- Four melee hits on mb, at 88109, 88129, 88149 and 88169, each `victim=91e616e9… authored=50.000 score=150 sent=75.000 crit=none class=0 level=0 element=kinetic …`, each with one `victim=91e616e9… strength=0.400 …` knockup on its own tick.
- Named absence, EXECUTED over the run's lines: 0 `SUMMON knockback` lines with `weapon=mini_golem_seeds` (the control: 9 with `weapon=overgrown_totem`, three of them OG2's).

**OG7: SAME.** `DRIVE mount weapon=overgrown_totem body=f275f2f5… cancelled=true vehicle=none tick=88270`.

**OG8: SAME.**
- `HELD overgrown_totem NAUTILUS_SHELL x1 name="Overgrown Totem" …`, its lore holding `"Summon Health: 200" [gray, red]; "Summon Damage: 25" [gray, red]; "Attack Speed: 1.5s" [gray, red]`, `"Raise the Overgrown Golem Right-Click" [gold, yellow]`, `"Cooldown: 20.0s | Mana Cost: 30" [dark_gray]`, `"Charge Left-Click" [gold, yellow]` and `"Common Summoner Weapon" [white]`.
- Named absence: no lore line of it holds `Bolt` (the control: RC1's `"Light Bolt Right-Click"`).

**RS1: SAME.**
- `HELD rusty_sword IRON_SWORD x1 name="Rusty Sword" [white] italic lore=["Gear Score: 100" [gray, aqua]; "Kinetic" [white]; "" []; "Melee Damage: 22" [gray, red]; "Attack Speed: 1.7" [gray, red]; "" []; "Common Melee Weapon" [white]]`
- One hit: `PLAYERHIT … source=rusty_sword/left_click target=8243e13e… zombie element=kinetic sent=33.000 crit=false triggerScore=150`; the swing's own line reads `charge=1.000`.

**RC1: SAME.** `HELD rotten_scepter STICK x1 name="Rotten Scepter" [white] italic lore=["Gear Score: 100" [gray, aqua]; "Kinetic" [white]; "" []; "Light Bolt Right-Click" [gold, yellow]; "Fires a slow bolt of light." [gray]; "Magic Damage: 26" [gray, red]; "Cooldown: 1.2s | Mana Cost: 4" [dark_gray]; "" []; "Common Magic Weapon" [white]]`

**RC2: SAME.** `MANA current=100.000 max=100.000 tick=88449`, then `MANA current=96.000 max=100.000 tick=88449`; `COOLDOWN start player=<name> key=rotten_scepter/right_click base=24 reduction=0 ticks=24 kind=weapon tick=88449`; one `PLAYERHIT … source=rotten_scepter/right_click target=8e552dd0… zombie element=kinetic sent=39.000 crit=false triggerScore=150`.

**RC3: SAME.**
- On rf, one `PLAYERHIT … source=rotten_scepter/right_click target=b3c5b29b… zombie element=kinetic sent=39.000 crit=false triggerScore=150`; rf stood at `stand_d=34.00`.
- Named absence: 0 `PLAYERHIT` on rx (`83cb7474…`, at `stand_d=37.00`), the control being rf's; its press wrote `COOLDOWN start player=<name> key=rotten_scepter/right_click base=24 reduction=0 ticks=24 kind=weapon tick=88613`.

**WB1: SAME.** `HELD shield SHIELD x1 name="Wooden Buckler" [white] italic lore=["Gear Score: 100" [gray, aqua]; "" []; "Damage Reduction: 35%" [gray, green]; "" []; "Common Shield" [white]]`

#### THE `forgot=` COUNT (HZ1 to HZ4), what the log and the code show

| `HAZE start` | predicted | printed | mobs in the row the player had hit or that were set on him by then |
|---|---|---|---|
| HZ1 | 0 | 1 | k1, just killed |
| HZ2 | 1 | 2 | lz (set on him) and k1, just killed |
| HZ3 | 0 | 1 | k1, just killed (v not yet hit) |
| HZ4, the first | 0 | 1 | k1, just killed (k2 not yet hit) |
| HZ4, the second | 0 | 2 | k1, killed 13 ticks before, and k2, just killed |

Each printed count is one higher than predicted for each mob he had killed in the row by then. READ:
`BlinkTomes.forgetAround`, which Haze uses, counts every mob within 64 blocks whose target is him, and does not ask whether
the mob is dead. **That the extra ones are the killed zombies is an INFERENCE from the counts: the log names no body, and
no probe read a dead zombie's target.** Why a NoAI zombie would hold him as its target was not traced.

#### OG3, THE MEASUREMENT

Ben asked for *"a bit (half block)"*, back and up. The figures are for him to judge; none is a pass or a fail.

**How it was read.** From the `AT tag=kb` lines, one every 2 ticks, so a **peak between two samples would be missed: the true
peak may be higher.** "First rests" is the first two equal consecutive samples after the body has moved. The distances were
EXECUTED (perl, `sqrt(dx**2 + dz**2)` on the printed coordinates).

| hit | start (last sample before it) | highest sample | rise | first rests at | ground distance |
|---|---|---|---|---|---|
| 1, tick 87581 | `x=108.500 y=201.000 z=-3.500` | `x=108.754 y=201.512 z=-3.395` | **0.512** | `x=108.957 y=201.000 z=-3.313` | **0.494** |
| 2, tick 87611 | `x=109.634 y=201.000 z=-2.902` | `x=110.027 y=201.512 z=-2.523` | 0.512 | `x=110.452 y=201.000 z=-2.009` | 1.211 |
| 3, tick 87641 | `x=110.452 y=201.000 z=-2.009` | `x=110.531 y=201.512 z=-1.746` | 0.512 | not in the log: the row ends first, its last sample `x=110.620 y=201.000 z=-1.480` | not read (0.555 at that last sample, still moving) |

- **After the first rest it moves again.** With no hit between, the next samples run from `x=108.957 y=201.000 z=-3.313` to
  `x=109.634 y=201.000 z=-2.902`, 0.792 blocks along the ground, before the second hit. **The log does not show why.** It
  does show the golem's own place going from `at=106.65 201.00 -4.26` at the first hit to `at=109.03 201.00 -3.46` at the
  second.
- **So the second hit's ground figure is not a clean one:** kb was still moving at its start, and after it came down
  (`x=110.230 y=201.000 z=-2.326`, 0.829 from its start) it kept moving along the floor before it rested. The first hit is the
  only one measured from a body at rest to a body at rest.

#### SAFETY, as executed

- **Damage to Ben: 0.** EXECUTED: 0 lines holding `HURT` in the run's lines, and 0 in the whole log. The line's name is READ
  from the code: `SelfTestBlast.hurtLine` writes `HURT before=… after=… defense=…`, and `SelfTestDamageTap` hands every
  damage change to a player to the running row.
- **The control:** the same search over an older log of this server, `run/logs/2026-12-18-1.log.gz` (the Solar Divergence
  gate), finds 2, `SELFTEST solar-divergence RD1 HURT before=1.000 after=0.909 defense=10.000 …` the first.
- **A second witness:** all 396 health readings of his action bar in the run's lines read full (393 `100/100`, 2 `500/500`,
  1 `620/620`).
- `SELFTEST RUN HEALTH saved=620.000 customHP=620.000/620.000 wrote=620.000`.
- Planned 0.000; read 0.

#### WHAT THE RUN LEFT MOVED (the seat's record of C14, against the gate's own list)

- **His profile:** three fields, all named by C14 as expected: `lastSeenEpochMillis`; `mana` 125.66 to 112.15; `quiver` 0
  to 24. Nothing else.
- **His builds file:** the same SHA-256.
- **The world:** `level.dat`'s `LastPlayed` and `Data.Time` (22656136 to 22744899); the game rules' 59 values identical as a
  set (EXECUTED again by the reader, sorted `diff`, 0 lines); the overworld's clock unmoved; weather flags unmoved, the two
  timers moved (`rain_time` 96371 to 11721, `thunder_time` 24143 to 124728).
- **His saved player data:** inventory, equipment and ender chest the same; `Health`, `foodLevel`, `XpLevel`, `XpTotal`,
  `playerGameType` the same. Moved: `Pos`, about a block (he walked before his `/stop`); `foodExhaustionLevel` 0.339958 to
  0.439958; `Paper.LastLogin`, `Paper.LastSeen`, `bukkit.lastPlayed`, `Spigot.ticksLived` and
  `warden_spawn_tracker.ticks_since_last_warning`.
- **Two fields the gate's list does not name:** `Score`, 8254 to 8259; and **one vanilla recipe unlocked,
  `minecraft:conduit`** (`recipeBook.recipes` and `recipeBook.toBeDisplayed`). That holding the Overgrown Totem's nautilus
  shell unlocked it is **the seat's INFERENCE, unchecked**.
- **Not traced:** the restore wrote `mana=154.0` at 21:24:13 and the save two seconds later wrote `current=112.150`.
  GATE-seventh-update's readings record the same kind of fall, also not traced.

#### UNREAD AND STILL OWED

- **From this run: BF3.** Whether the Revenant Repeater still costs one soul a shot, and refuses at 0, was not read.
- **From this run:** the third hit's resting place in OG3; the night's margin with `advance_time` on; where GS6's Recall
  carried him.
- **Carried forward, unchanged, from UNREAD HERE above:** all of #688 (the Dragon Fight's stats message); a Buckler
  re-minted at a login; Haze before a second player, with another weapon in hand, for a spectator, and for an arrow fired
  before the kill; BQ2, the quiver through a held draw, with the counter's drawing, a join or respawn in the leggings and
  two players; a crossbow caught mid-reload by the update, and the Extended Mag quirk; the Rusty Sword's sweep and swing
  rate in his hand; the Tattered Bow's pull picture and its pack warning; the Rotten Scepter's look; the Overgrown Golem's
  switch when it is HIT, its look, death, quit and world change; and, for Gunslinger, a non-operator's refusal, a death,
  quit or DOWN, its look and sound, a held Boltor's 12-tick step and the Dragon's Plume.

#### THE TALLY

| verdict | rows | which |
|---|---|---|
| SAME | 28 | TB1, TB2, BQ1, BQ3, BQ4, BQ5, BQ6, BQ7, BF1, BF2, BF4, HZ5, GS1, GS2, GS3, GS6, OG1, OG2, OG3, OG4, OG6, OG7, OG8, RS1, RC1, RC2, RC3, WB1 |
| SAME IN WHAT IT TESTS, A WRONG WORD IN THE PREDICTION | 1 | GS5 |
| NOT AS PREDICTED: FOR THE SEAT'S RULING | 5 | BF3, HZ1, HZ2, HZ3, HZ4 |
| UNREAD | 0 | |

34 rows. OG5, read inside OG4 and OG6, is SAME and is not counted.

### CLAUSES NOT AS PREDICTED, FOR THE SEAT'S RULING

| row | clause | predicted | printed |
|---|---|---|---|
| BF3 | the press after `rpg souls set 1` | `COOLDOWN start … key=revenant_repeater/right_click base=16 …`, and one `PLAYERHIT` with `sent=38.000` | neither; the set answered `current=0 max=0` |
| BF3 | the first press's named absences | 0, beside a control that writes both | 0, but the control wrote neither: blind |
| HZ1 | `HAZE start`'s `forgot=` | 0 | 1 |
| HZ2 | `HAZE start`'s `forgot=` | 1 | 2 |
| HZ3 | `HAZE start`'s `forgot=` | 0 | 1 |
| HZ3 | the killing hit's `sent=` | 44.000 | 40.000 |
| HZ4 | the first `HAZE start`'s `forgot=` | 0 | 1 |
| HZ4 | the second `HAZE start`'s `forgot=` | 0 | 2 |

### THE SEAT'S RULINGS, 2026-12-24, ON THE READINGS OF THE BOOT OF `33d99b71`

The seat read the readings commit (`2bc7d5d4`) from origin and checked BF3, HZ1 to HZ4, OG3 and TB2 against the saved log
and the code itself. The readings are accepted as written. Each clause not as predicted is ruled below by `gate-rows.md`,
**A FAILED CLAUSE IS RE-RUN ONLY WHEN THE GAME WAS WRONG OR THE ROW WAS VOID**. **No clause is a behaviour failure.**

**1. GS5: accepted as the reader has it.** The option is named `Gunslinger Left` because the picker adds the slot's word to
every option; the prediction left the word out. Nothing is re-run.

**2. THE `forgot=` COUNT in HZ1, HZ2, HZ3 and HZ4 (five `HAZE start` lines): A WRONG PREDICTION, THE GAME RIGHT. Closed by
this note; no new row.**
- Predicted 0, 1, 0, 0 and 0. Read 1, 2, 1, 1 and 2.
- **The source, READ by the seat at `33d99b71`:** `BukkitCombatant.applyNow`'s aggro-on-hit sets every `Mob` that a player's
  hit lands on to target him, through `MobTargets.set`, whether or not the mob has its AI; and `BlinkTomes.forgetAround`,
  which Haze calls, counts every `Mob` within its radius whose `getTarget()` is him and asks nothing about its health.
- **And the log:** each killed zombie's `MOBREMOVE` line stands AFTER the `HAZE start` that its kill wrote: `945fbdbe` (HZ1),
  `8f774a80` (HZ2), `5cb8f0c4` (HZ3), and in HZ4 both `84cfe049` and `bf0d86c3` after the second start at `t=86433`, 13
  ticks after the first kill. So at each count the zombie he had just shot was still a body in the world with him as its
  target, and it was counted: one more for each body shot and not yet removed. The prediction left the dying body out.
- This answers the reader's open line ("why a NoAI zombie would hold him as its target was not traced"): his hit sets it.
- A player feels nothing of it: a dying body that forgets him changes nothing. What each of the four rows is there to
  prove (the grant and its length, mobs losing him, the +30% on the breaking shot, a breaking kill starting a new haze)
  read as predicted.

**3. HZ3, THE KILLING HIT'S `sent=`: A WRONG PREDICTION, THE GAME RIGHT. Closed by this note; no new row.**
- Predicted 44.000 (Power II's 10 on 40). Read 40.000.
- **The source, READ by the seat at `33d99b71`:** a held weapon's damage enchant reaches his stats only by
  `PlayerHealthSystem`'s reconcile loop (`startReconcileLoop`: every `RECONCILE_PERIOD_TICKS`, 5 ticks, it calls
  `stats.reconcileEnchantDamageModifiers`), and a hit reads `stats.enchantDamagePercentValue` (`BukkitCombatant`). The
  scenario makes Power active and releases 3 ticks later (its own waits, 2 and then 1). So the first shot can leave before
  any pass has carried Power's 10 in; the prediction assumed it could not.
- The same row then reads Power's 10 with Haze's 30 on the breaking shot (56.000) and Power's 10 alone on the third hit
  (44.000), both to the letter, with nothing staged between them. That is what HZ3 is there to prove, and it read.
- That no pass fell inside those 3 ticks stays an INFERENCE, as the reader says: the log prints no line for a pass. The
  row's own later figures agree with it.
- **FOUND, older than this stack, not built:** a damage enchant made active, or a weapon taken in hand, counts for damage
  up to 5 ticks late, and one put away counts for up to 5 ticks more.

**4. BF3: A VOID ROW (the condition never arrived). RE-RUN as BF3R, in `GATE-eighth-update-R.md`.**
- The row is there to read that the Revenant Repeater still costs one soul a shot. He never held a soul: `/rpg souls set
  1` answered `current=0 max=0`, because the row stages no armour with Soul Bank and his maximum was 0. Both presses were
  presses at 0 souls. Neither half of the row was read: the second press had no soul to spend, and the first press's
  absences lost their control with it.
- **Whose omission:** the row's staging, written with the gate and accepted by the seat and its reviewer. The earlier
  gate's own row (`GATE-revenant-repeater.yml`, RR2) puts on a chestplate with Soul Bank III before it sets a soul; BF3
  did not.
- BF3R stages that chestplate, binds the reply that shows the soul was really set, and re-reads both presses.

**5. R0k stands.** The reader saw that both `PARSECHECK` lines are logged after every reply. The replies are still this
feed's and nothing else's: the log held 98 lines, none of them a reply, when the 131 lines were appended (the seat's
record), and every line after them is one of the replies or one of the two bracket lines.

**6. Not clauses, recorded:** the night's margin was not drawn on (`advance_time` is off in this world), so it is untested,
as the reader says. The fall of his mana between the restore and the save is not traced, as in GATE-seventh-update.
`minecraft:conduit` unlocked in his vanilla recipe book and his vanilla `Score` rose by 5; neither is ours.

**THE COUNT AFTER THE RULINGS:** 34 rows ran. 28 SAME; GS5 the same in what it tests; HZ1 to HZ4 closed by the notes
above; **BF3 VOID and owed as BF3R.** 0 behaviour failures. 0 damage to Ben. **This gate is not closed until BF3R is
read.**

**OG3's measurement goes to Ben as measured:** the first strike lifts a mob to a sampled 0.512 blocks and carries it
0.494 along the ground to its first rest. He asked for "a bit (half block)".

**2026-12-25.** BF3R WAS READ ON 2026-12-25, ON THE BOOT OF `4087ee38`
(`GATE-eighth-update-R.md`, its readings): the Revenant Repeater fired only with a soul to spend, and the shot took it.
With that, every row of this gate is read or closed by a ruling above. THIS GATE IS CLOSED. (The seat, 2026-12-25.)

## NOTES AFTER THE MERGE OF UPDATE 8 (#687 TO #700)

*Appended 2026-12-25 by the seat (the lead session). Nothing above this heading is edited.*

**A stale sentence above, left as it stands.** This document's first status sentence still reads "NOT RUN. NEVER
APPROVED". It was true when the gate was written and is not true now: the boot was approved at `33d99b71`, the gate ran
on 2026-12-24, its readings and the seat's rulings are above, and the dated note of 2026-12-25 closes it. The sentence
was not corrected before the merge because the heads could not move after Ben's "good to merge", and it is not edited
now because nothing above this heading is.

### A. WHAT THE TWO GATES READ

- **This gate** ran on `33d99b71` on Ben's "ready" (2026-12-24): all 34 rows ran. 28 read the same as predicted. GS5
  read the same in what it tests. HZ1 to HZ4 are closed by the seat's notes: the predictions were wrong and the game was
  right. BF3 was VOID, by a staging flaw the seat had accepted, and was re-run. No row found the game wrong. The run did
  0 damage to Ben, and he answered "yes" to the one question (the Tattered Bow in his hand looks like a bow).
- **`GATE-eighth-update-R.md`** (BF3R) was booted twice on `4087ee38`. The boot of 2026-12-24, 23:40, received this
  gate's command, `/rpg selftest eighth-update`, so it read nothing for either gate (ruling R-1 there). The boot of
  2026-12-25, 00:30, received `/rpg selftest eighth-update-r` and read every clause as predicted: the Revenant Repeater
  fired nothing at 0 souls, fired once at 1 soul (`sent=38.000`) with the soul spent, and fired nothing at 0 again.

### B. THE MERGE'S RECORD

**Ben's word (2026-12-25).** Asked "Good to merge update 8, pull requests #687 through #700, into master?", he typed
"good to merge". The wire was re-read after his word: master `c109fe74` unmoved, every head equal to the seat's table.

**Fourteen squashes on `c109fe74`, in the line's order, each with exactly one parent and no merge commit:**

| PR | what | squash | tree | head squashed |
|---|---|---|---|---|
| #687 | the notes after #685 and #686 | `45ac4471` | `cecd7cfa` | `4360f723` (its own head) |
| #688 | the Dragon Fight's stats message | `c8bc5bd2` | `6127ea6c` | `df59a4c2` (rebased) |
| #689 | the Wooden Buckler | `aebebba0` | `a8331efa` | `43643f0d` (flattened) |
| #690 | Haze | `c3e7779f` | `160afdf9` | `355cb402` (flattened) |
| #691 | bows refill themselves | `3fbbf920` | `a1ff2916` | `a8b232a8` (flattened) |
| #692 | a reload takes nothing | `cfee4d63` | `6955a6e6` | `d02e3ddc` (flattened) |
| #694 | the Rusty Sword | `acc30bb4` | `5a76f49b` | `f9566541` (rebased) |
| #695 | the Tattered Bow | `eef839c9` | `f0fdc6c1` | `57c3dfd9` (rebased) |
| #696 | the Rotten Scepter | `33bc7b6d` | `6c686dc7` | `4adb8a80` (rebased) |
| #697 | the Overgrown Totem | `87a0cd9c` | `1548f108` | `21250e83` (rebased) |
| #693 | the Lapis Staff's cooldown | `c685245b` | `10aede8a` | `eaae5c8c` (flattened) |
| #698 | Gunslinger; `/rpg cast` for operators | `352adbaf` | `5778a315` | `95733765` (rebased) |
| #699 | this gate | `2c6d3574` | `1aa1a22b` | `5bd4396a` (rebased) |
| #700 | the re-run gate, BF3R | `598a178a` | `665b47e7` | `60284097` (rebased) |

`master` is `598a178acabfc966110d65004a1a9794f1db2448`. Its tree, `665b47e722a3c64f669783147a5e54986334b22d`, equals
the tree of `77c96d1f`, the required final tree. Every squash's tree equals its PR's original head's tree.

**A new step in the chain, ruled by the seat before it ran: a head that joins the line by a merge commit is flattened,
not rebased.** Five heads were merge commits (#689, #690, #691, #692, #693: this update's two joins). A rebase drops a
merge commit and replays the piece onto a base it was never built on. So for those five the chain made one commit on
master's tip that carries the original head's tree, and pushed it with a lease as it pushes a rebased head. Master's
tree at that moment is the tree of the head below, so that one commit's diff is the PR's own diff; the chain checked
this by the sha256 of the two diffs (#689 `5a1831d893f75789`, #690 `0e755f8626f32c55`, #691 `e8bfa10f7dbbe9a0`, #692
`466389ab91fdcb42`, #693 `45c9b2bdf7aaed38`, each EQUAL before and after). The seat had executed the same five
comparisons beforehand on unreferenced commits with nothing pushed, with a control that read DIFFER. The other eight
rebased heads read range-diff "=" on every commit.

**CI.** #687 was squashed on its own head's checks (`build COMPLETED SUCCESS` twice). The other thirteen were carried
under Ben's rule of 2026-12-17: both runs on each original head read `completed success`, and each squashed head's
tree was EQUAL to it. Master's push run on `598a178a` read `completed success`.

**The chain ran once, 02:11:34 to 02:25:04, with no stop.** All fourteen PR conversations carry `control: PASS` and
`ABSORBED at` their squash. The fourteen squash bodies were drafted by a helper from the PR bodies and the seat's state
file, and read whole by the seat before the chain started.

**The live bundle was built on `598a178a`** (2026-12-25, 02:25:35 to 02:30:01, exit 0). Plugin jar SHA-256
`6b7b6e35f2d1cd8b5467b5eb42eeff8bc99aba1098cf6bafef9dcaca94713fd6` (4976188 bytes), CHANGED from the bundle of
`c109fe74` (`dc9b2722`). **The pack CHANGED too** (#695, the Tattered Bow's definition): sha1
`4725ee412d558d1c06e3980fe278d5e9139d440b` (33263 bytes), where it was `66ad5c7350423898a116248d98333e78a4ff758a`; the
same sha1 both gate boots printed. `custom.jar` and PacketEvents are unchanged. Read in the jar itself by the seat: the
four new weapon files, `enchants/haze.yml` and `abilities/gunslinger.yml` are present (6 of 6, with a control that
found 0); `shields/buckler.yml` reads `display_name: "Wooden Buckler"`; `rpg.command.cast` reads `default: op`; the
pack holds one `tattered_bow` file. **Ben was told what to swap:** the plugin jar, the pack file, and the
`resource-pack-sha1` setting. The jar built on `c109fe74` was never put on the live server by any word the seat has;
this one replaces it.

### C. OPEN FOR BEN, OR OWED

**What no boot read** is listed above under "UNREAD HERE, AND WHAT HOLDS EACH" and in each squash body. The largest
items: the Dragon Fight's stats message (no fight was started); a player who is not an operator being refused
`/rpg cast`; the quiver's count holding still through a real draw; Gunslinger's look and sounds and its end at a death;
the Rotten Scepter's look; the Lapis Staff at its new cooldown (a number change, with no gate row by Ben's rule); a
Buckler already owned taking its new name. `docs/PLAYTEST.md` has the list to try by hand.

**Questions put to Ben and not answered (none blocked the merge; a yes is work for update 9):**

1. A Blink begun over a running decoy can leave the player invisible after both have ended (older than Haze, found by
   #690's tests). The seat recommends building the described fix.
2. A Dragon Fight already told as failed can still be won by a burn in the 5-second wait. The seat recommends that it
   should not be.
3. Haze: a new kill never shortens a running haze. It is built so.
4. A crossbow just given Extended Mag fills only to its old size on its first reload. The seat recommends fixing it.
5. The four new weapons have no source, and the Catalogue lists them. Hide a weapon with no source, or leave it?
6. A minted weapon on a smeltable base item can probably be smelted (inferred, not seen). The seat recommends a guard.
7. The Overgrown Golem as built: it looks like the Mini Golem; it leaves a far mob only for one within 12 blocks of its
   owner; the two golems cannot be out together; its first knock measured 0.512 up and 0.494 back, and the mob then slid
   0.792 more for a reason the log does not show.
8. Gunslinger ending in the middle of a draw: the whole draw then counts at normal speed. The seat recommends counting
   the part drawn under it as fast.

**Placeholders the seat set, each open for Ben,** are named in each squash body: wordings, names, sounds, particle
amounts, pictures, and "no source yet" for the Overgrown Totem, which is the seat's assumption carried from his answers
for the three weapons before it. No new item carries a flair line.

**Owed to a tidy, none urgent:** the stale header of `soul_knife.yml`; a stale test method name in the Catalogue's
arithmetic test (it now pins slot 7); `RAPIDFIRE end` printing an id where its other lines print a name; an ability
file of a summon type would load and then throw on `/rpg cast`; a damage enchant or a weapon swap counts up to 5 ticks
late and lingers up to 5 ticks; the fall of Ben's mana between a run's restore and the save, not traced; `advance_time`
is off in the test world, so no gate's night margin is tested there.

**Frozen rows this update makes stale** are listed above under "FROZEN ROWS THIS STACK MAKES STALE"; none was edited.
A row that has a player who is not an operator type `/rpg cast` now needs that player to be an operator.

**Update 9's first piece is recorded and not built:** Ben's crossbow magazine rework (2026-12-24). It waits on his
answers about the Revenant Repeater with no souls, on whether a magazine refills while the crossbow is not in hand, and
on his word to change the Boltor's ruled magazine of 8.
