# GATE — LOGIN HEALTH: ONE READING OF HIS JOIN (2026-12-03)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** One reading,
**LH1**, of Ben's join and his `/stop`. **Every prediction below was written before any boot.** No boot without the seat's
approval from origin and Ben's own "ready".

**THE STACK:** #432 `feat/login-health-core` (FULL, reasons 1 and 2: `storage/**`, `core/**/combat/**`, and the shape of
his saved data) → #433 `feat/login-health-restore` (FULL, reason 1: `paper/**/health/**`, `paper/**/profile/**`,
`RpgListeners.java`, `core/**/combat/**`) → this branch, `gate/login-health` (LIGHT: this document, its R0b script and one
`docs/PLAYTEST.md` line). Based on #431 `docs/wither-rot-notes` `5afffe80`.

**BEN'S RULING (2026-12-03), verbatim:** *"B, what you log out with."* The seat's assumption, not objected to: a respawn
after death is at full. **The bug as he reported it:** *"When logging in, a player spawns in with 100 health no matter how
much max health they might have."*

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** **GAME MODE: SURVIVAL** (his `.dat`'s
`playerGameType 0`, read 2026-12-03). **No pad, no rows, no scenario, no ask, no damage. SAFETY: nothing** (no mob, no
command sent by the gate, nothing wounds him).

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

| rule | why it is not read here | held by |
|---|---|---|
| **A respawn is at full: his max, never 100, whatever was saved** | it needs his death; SAFETY forbids it | `HealthArrivalsTest.aRespawnIsFull_whateverWasSaved_andTheCacheForgetsTheOldValue`, `HealthArrivalTest.fullMeansHisMax_neverOneHundred` |
| **The cap when his max fell while he was away** | staging it means lowering his level or gear between two boots | `HealthArrivalTest.aSavedValueAboveHisMax_hisMaxFellWhileHeWasAway_isCappedAtTheMax`, `HealthArrivalsTest.aSavedValueAboveHisMaxIsCapped` |
| **The carried net change of the window** (and a man who died in it stays dead) | it needs a hit in the ≥ 5-tick window before his restore | `HealthArrivalTest.theNetChangeOfTheWindowIsCarriedOntoTheTarget`, `…theWindowSumsWhatDamageAndHealsDid_notWhatAMaxChangeClamped`, `…aCappedHealIsCarriedAtWhatItGave`, `…aManWhoDiedInTheWindowStaysDead`; `HealthArrivalsTest.whatHeTookInTheWindowIsCarried`, `…aManWhoDiedInTheWindowStaysDead_andNothingIsWritten` |
| **A quit while dead saves "absent"** (his next login is at full) | it needs his death | `HealthProfileTest.zeroNegativeAndNonFiniteAreStoredAbsent`, `HealthArrivalsTest.theLiveFieldsSaveHisCurrentHealthOnceLive_andAbsentAtZero`, `…everySaveOfATrackedPlayerWritesOneLine` (`writes=none`) |
| A first-ever login is full | his profile has a file | `HealthArrivalsTest.aFirstEverLoginIsFull_hisMaxNotOneHundred` |
| Every write-through save carries his live health; a level-up's too | nothing he does here saves | `ProfileServiceHealthTest.everyWriteThroughSetterSavesHisLiveHealth` (11 setters) |
| A selftest run leaves his saved health as it found it (H6) | no run | `HealthArrivalsTest.aHoldFreezesTheSavedValue_andTheReleaseReturnsToLive`, `…aStopDuringAHoldSavesTheHeldValue`; `HealthArrivalsWiringSignatureTest.theBindsAndTheSelftestHold` |
| A restore below his current draws no damage number | V is above 100 | `RestoreCurrentTest.downIsOneDamageWithNoDealer_soNoPopupIsDrawn` |
| H4: a max gained in play heals nothing; a max lost clamps; mobs untouched; the death branch as it was | no gear change, no mob, no death | `LoginHealthUnchangedRulesTest` (two rows), `HealthArrivalsTest.mobsAreUntouched`, `HealthArrivalsWiringSignatureTest.theWindowOpensAtEachRegister_andTheDeathPathIsUntouched` |

## THE CLOCK THIS READING RESTS ON (READ)

- **At his join** (`RpgListeners.onJoin`, in order): `profiles.onJoin` (his profile), then his vault, his accessories, his
  Catalogue discoveries and his build each start loading **on the ONE storage I/O thread** (`RpgPlugin`'s `storageIo`, a
  single-thread executor), then `PlayerHealthSystem.onJoin` **registers him at 100 of 100, on the join's own tick**, opens
  his arrival window and starts the reconcile loop, whose **first pass is 5 ticks later** (`RepeatingTask.arm` schedules
  the first tick at the period; `RECONCILE_PERIOD_TICKS` = 5). The regeneration loop's first payment is **20 ticks**
  after the join (`REGEN_PERIOD_TICKS`).
- **The restore** (`HealthArrivals.afterPass`) runs **LAST in the first pass whose START found his profile, accessories and
  build all loaded** (`PlayerHealthSystem.arrivalInputsLoaded`), once. Every earlier pass writes nothing.
- **Vanilla refuses all its own damage to him until his client has loaded** (READ, javap on `paper-26.1.2.jar`:
  `ServerPlayer.isInvulnerableTo` answers true while `!connection.hasClientLoaded()`, and `LivingEntity.hurtServer` returns
  false on that answer before anything else; the load times out after `CLIENT_LOADED_TIMEOUT_TIME` = 60 ticks).

## WHAT BEN TYPES

**Nothing, to start.** He logs in after "R0 PASSED", and stands still. CC reads his join and tells him "I have the
reading; you may /stop". **Then he types `/stop`**, and nothing else. *(He may wait a few seconds before the `/stop`: the
prediction below is in the ticks the lines carry.)*

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #431 and the three branches of this stack, each equal to what the
   seat diffed; CI green on each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing; `git
   rev-parse HEAD` equals `gate/login-health`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** `java.exe` count 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-03-pre-login-health`: `run\world` and
   `run\plugins\Rpg`, with their file and copy counts. **His profile file**
   `run\plugins\Rpg\players\b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`: its bytes and SHA-256, and every field. **PREDICTED,
   from the files as they stood on 2026-12-03** (read for this gate; profile SHA-256 `A4034640824637CD…`): `archetypeId mage`,
   `elementId fire`, `lifetimeXp 712641`, `souls 0`, **NO `health` key**; his accessory file `entries: []`; his build file
   with NO `mage`/`fire` cell (a ranger/fire and a melee/fire cell only); his `.dat` (6765 bytes, SHA-256
   `14B3D02678987676…`), read by the server jar's own `NbtIo` from a copy in the scratchpad: **no `equipment` compound**,
   `SelectedItemSlot 6` with **no item in slot 6**, `foodSaturationLevel 0.0`, `playerGameType 0`. **If the backup shows
   anything else: STOP, and tell the seat** (M and V below were computed from these files and this gate is frozen).
5. **M, EXECUTED** (the game's own functions on the backup's files, from the scratchpad, on this branch's `core` and
   `storage` classes): `FilePlayerRepository.load` → `lifetimeXp 712641`; `LevelBonus.forLifetimeXp(712641)` →
   **effective level 50, `MAX_HEALTH {level=250.0}`**; `LoadoutResolution.fragments(mage_fire pool, no saved cell)` →
   **`[null, null, null, null]`**; worn pieces, armour set, held weapon: none (step 4); accessories: none (step 4); so
   `CombatantStats.register(100)` + `reconcileMaxModifiers({level=250.0})` → **M = 350.0**. **M ≥ 150, so V = M − 50 =
   300.0**: above 100 and below M, the case Ben reported. *(Executed 2026-12-03 before this gate was committed; re-run at
   the boot on the backup's copies, and its output quoted. A different M is a STOP.)*
6. **THE STAGE, after the backup:** his profile file gains ONE key, **`"health": 300.0`**, after `"souls": 0` (a scripted
   edit, its marker read 1 and the file otherwise byte-identical to the backup's but for that line and the comma before
   it); then **read back through `FilePlayerRepository.load`** from a scratchpad copy: **`savedHealth=OptionalDouble[300.0]`**.
7. The world's saved difficulty, time and weather; config `dev-pack-on-join: true`; no `run\rpgfight`.
8. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
9. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a's form, though no parse check is fed: see R0f), the feed file
   created as the start mark; the deployed jar's mtime NEWER than the mark, then `latest.log`'s first-line time; all three
   recorded before any other line.
10. R0 read; **"R0 PASSED" in its own message**; his first `joined the game` time reported beside it; **LH1's join clauses
    read, then "I have the reading; you may /stop" sent to Ben.**
11. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` named and stopped first, then the feeder
    stopped and counted (step 9a); **LH1's after-stop clauses read.**
12. **AFTER THE READING, WHATEVER IT READ:** his profile file's `health` key is REMOVED (the backup held none), and the file
    compared with the backup's **field by field**: every field EQUAL but `lastSeenEpochMillis` (written by every save,
    `ProfileService.onQuit` and `saveAllAndClear`). The report says so, field by field.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `gate/login-health`'s head, shortened, compared to the branch tip; not `-dirty`, not
  `unknown` (UNBOUND: STOP).
- **R0b:** on the DEPLOYED jar's own bytes: `powershell -File docs\gates\GATE-login-health-r0b.ps1` **12 `PRESENT`, 0 `ABSENT`; then 2
  `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`** (19 lines).
  **READ OFFLINE**: see the end of this file.
- **R0c (no content file moves):** the `Loaded 13 abilities, 64 visuals, …`, `Mint-on-craft: 62 indexed, 62 claiming, of 93
  gear definitions`, `Loaded smithing: 9 upgrades …`, `Convert-on-arrival: 17 materials …`, `Loaded 3 summon(s)`, `Custom
  recipes: 9 registered, 0 replaced, 0 refused, of 9 authored (9 minting gear)`, `Party command /party registered as […]`,
  **`Catalogue: 97 entries listed of 103 gear definitions`** and `Screen command /catalogue registered as […]` lines, each
  exactly one and **EQUAL, whole, to the boot of `c321578a`'s** (the labels of a `registered as` line in either order). **0**
  `WARN]: [Rpg]`; 0 each of `Refusing`, `Skipping`, `SEVERE`, `Exception`, read before his join.
- **R0d:** exactly one `[Rpg] Selftest: dev server, 728 scenarios across 80 gates […, pylons, wither-rot]` (this gate adds no
  scenario).
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f:** **no parse check: the gate sends no command.** `/stop` is typed by Ben, and is vanilla.
- **R0g, BEFORE HIS JOIN:** **0** `PROFILE LOADED`, **0** `HEALTH ARRIVAL`, **0** `HEALTH SAVE` lines (nobody is online; each
  is written only for a joining or a saved player, READ).
- **If R0 fails, STOP. No other reading is readable.**

## LH1 — HIS JOIN, AND HIS SAVE AT THE STOP

**THE WRITERS, READ (#433):**

- `ProfileService.onJoin`: on a successful load, on the I/O thread, **`PROFILE LOADED player=<uuid> health=<v|none>`** (`v`
  to three places, `HealthArrival.fmt`). No tick: the I/O thread may not ask Bukkit for one.
- `HealthArrivals.afterPass`, at the restore: **`HEALTH ARRIVAL player=<name> cause=<join|respawn> target=<v|full> max=<m>
  net=<n> result=<r> tick=<t>`** (`HealthArrival.line`). Then `PlayerHealthSystem.renderArrival`, on the same thread in
  the same pass: the bar rendered by `HeartBarRenderer.render(current, max)`, then **`HEALTH ARRIVAL RENDER player=<name>
  current=<c> max=<m> vanillaHealth=<player.getHealth()> vanillaMax=<MAX_HEALTH attribute value> tick=<t>`**
  (`HealthArrival.renderLine`); the vanilla pair is READ off the player after the write.
- `HealthArrivals.liveFields`, at every save of a tracked player's profile (`ProfileService.onQuit`, `saveAllAndClear`, and
  each write-through setter): **`HEALTH SAVE player=<uuid> state=<live|pending|held> current=<c> writes=<v|none|kept>
  tick=<t>`**; `state=live` writes his current health.
- **At `/stop` his save is ONE of two paths, and both write the same value:** `PlayerQuitEvent` (`profiles.onQuit`, before
  `healthSystem.onQuit` clears him: `HealthArrivalsWiringSignatureTest`), or `RpgPlugin.onDisable`'s
  `profiles.saveAllAndClear()`; whichever runs first removes him from the cache, so the other does not save him.

**THE NUMBERS, EXECUTED** (scratchpad programs on this branch's `core` classes, 2026-12-03; the same functions the server
calls): M = 350.0, V = 300.0 (carried state 5). `HealthArrival.arrival(300.0, 350.0, 0.0)` = **300.0**.
`HeartScale.heartCount(350.0)` = 13, so the bar's max is **26** points; `HeartScale.filledHearts(300.0, 350.0) × 2` =
22.285714285714285, stored by vanilla as the float 22.285715, read back as 22.285715103149414: **`22.286`**. His
regeneration: `healthRegenValue` = **2.0 HP/s** (base 0.2 + `LevelBonus` `HEALTH_REGEN {level=1.8}` at level 50), and with
saturation 0.0 (step 4) `HealthRegen.healAmount(2.0, false, 20, c, 350.0)` pays **2.0 per 20-tick period** until 350:
302, 304, …, 324 for k = 1 … 12 (executed grid).

**PREDICTED, at his join (read before "I have the reading"):**

1. **Exactly one `PROFILE LOADED player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 health=300.000`.**
2. **Exactly one `HEALTH ARRIVAL player=BaronVonYeetus cause=join target=300.000 max=350.000 net=0.000 result=300.000
   tick=<ta>`**, written AFTER line 1 in the log. **`net=0.000`** because nothing can change his health in the window: his
   first reconcile pass is at the join + 5 ticks, his first regeneration at the join + 20, and vanilla refuses its damage
   until his client has loaded (THE CLOCK). If the three loads were slower than 20 ticks, a regeneration payment of
   `+2.000` would land in the window and this line would read `net=2.000 result=302.000`: **that would be reported as
   read, not explained.**
3. **Exactly one `HEALTH ARRIVAL RENDER player=BaronVonYeetus current=300.000 max=350.000 vanillaHealth=22.286
   vanillaMax=26.000 tick=<ta>`**, the SAME tick as line 2, written after it.
4. **Named absences, from his join until his `/stop`:** no `HEALTH ARRIVAL` line with `cause=respawn`; no second
   `HEALTH ARRIVAL player=`; no `Failed to load profile`; **no `HEALTH SAVE` line before the `Stopping server` line** (nothing
   he does saves his profile: no level-up, no setting, no cell pick).

**PREDICTED, at his `/stop`:**

5. **Exactly one `HEALTH SAVE player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 state=live current=<S> writes=<S> tick=<ts>`**,
   after `Stopping server`. **S = min(350.000, 300.000 + 2.000 × k)**, where **k is the number of regeneration payments
   between ta and ts: `floor((ts − ta) / 20)` or `ceil((ts − ta) / 20)`** (the regeneration loop's phase against the
   reconcile pass's is not logged, so k is one of two whole numbers; with (ts − ta) a multiple of 20, the two are equal).
   **`current=` and `writes=` read EQUAL** (the save writes the store's current: `HealthArrivals.liveFields`).
6. **After `/stop`, his profile file holds `"health": S`** (Gson writes the double whole, `S.0` for a whole S), and every
   other field as step 12 predicts.

**If the rule is deleted** (#433 reverted): no `PROFILE LOADED`, `HEALTH ARRIVAL` or `HEALTH SAVE` line at all; his
bar 100 of 350 after the first pass; and his profile file's `health` key still **300.0** after `/stop`, whatever he
regenerated (#432 still knows the key, so his save carries the cached value back unchanged). **With #432 reverted too,**
the key is written away by his save (an older build drops the key it does not know: `PlayerProfile`'s note).

## WHAT THIS GATE DOES NOT READ

- Everything in the UNREAD table, each held by its named test.
- **What his bar looks like to him.** The RENDER line reads what the server wrote to the vanilla attribute and health; the
  client's drawing of it is Ben's to see, and nothing here asks him.
- **The bar's first five ticks:** the register renders 100 of 100 at the join tick, and the first pass renders his max
  before the restore renders 300 of 350. Not read (no line is written for those renders); listed for the seat below.

## THE OFFLINE R0b

**READ OFFLINE, 2026-12-03**, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from `feat/login-health-restore`'s head
`3702aff2` (`./mvnw clean package`, the whole suite green; this branch adds nothing to the jar): **12 `PRESENT`, 0 `ABSENT`;
then 2 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`; 19 lines**, exactly as predicted (counted by an `awk` over the script's own
output, split at its two separators). **Its control, the jar the boot of `c321578a` deployed** (`run\plugins\rpg-0.1.0-SNAPSHOT.jar`,
copied to the scratchpad first): **0 `PRESENT`, 12 `ABSENT`; then 2 `ABSENT`; then 1 `PRESENT`, 2 `ABSENT`**. Every needle of
the first section tells the two builds apart. **The `--- absent` section does NOT** (on the old jar `HealthArrivals.class`
does not exist, so both read `ABSENT` there too); it guards the new build against a regression, and its two controls
show the needle function finds each string where it is. That reading is of a jar this boot does not deploy; the boot's own
reading is the R0b.

## FOR THE SEAT, NOT A ROW

- **The bar's first five ticks at a join** (see *WHAT THIS GATE DOES NOT READ*): 100 of 100 at the register, then 100 of 350
  after the first pass's max, then 300 of 350 at the restore, all within the pass the restore runs in when the loads are
  as fast as they have been. Whether Ben can see a flicker is his to say, through `docs/PLAYTEST.md`.
- **A respawn is now at his max** (it was 100 of his max). Ben sees that on his next death; `docs/PLAYTEST.md` asks.

**Status, appended 2026-12-03: BOOTED on `c8cda11b`, one join and Ben's `/stop`. R0 AS PREDICTED; LH1 AS PREDICTED, every
clause (clause 5's k is bounded below only: see its reading). His profile put back (step 12). For the seat's ruling.**

## THE BOOT OF `c8cda11b`, 2026-12-03 (dated readings; appended; nothing above is edited)

**The seat's boot approval of `c8cda11bdfee` (2026-12-03); Ben's own "ready", then "ok" to the boot, "ok" at R0, "done" at
his stop.** The readings are CC's, from `run/logs/latest.log` and the files named; the seat verifies them from origin.

### THE CHECKLIST, TICKED

1. The seat's boot approval and Ben's "ready", both in this context.
2. Heads, `git ls-remote --heads origin`: master `e8d804b86183`, #431 `5afffe80b751`, #432 `8fc045eca43e`, #433
   `3702aff278ac`, #434 `c8cda11bdfee`: each EQUAL to the seat's. CI by the head commit (`gh run list --commit`): a `push`
   and a `pull_request` `build` run on each of the four, `completed success`. `git status --porcelain` printed nothing; `git
   rev-parse HEAD` = `c8cda11bdfee4355f39527ee9352448636befe14` = the wire.
2a. `./scripts/check-crlf.sh`: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed
   text fixture still flagged; the sweep is not blind`; `swept 2298 files … 61 LF, 2237 CRLF, 0 MIXED`; **`CLEAN -- no file
   in the sweep is mixed.`**
3. `java.exe` count: **0**.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-03-pre-login-health` (a new folder), TAKEN FIRST: `run\world`
   **194 files, 194 copied**; `run\plugins\Rpg` **243 files, 243 copied**. His profile 354 bytes `A4034640824637CD…`: mage,
   fire, `lifetimeXp 712641`, `souls 0`, **no `health` key**; accessories `entries: []`; build cells `ranger`, `melee` only;
   `.dat` 6765 bytes `14B3D02678987676…`, read by the server jar's `NbtIo` from a scratchpad copy: `equipment=null`,
   `SelectedItemSlot 6`, **0 entries in slot 6**, `foodSaturationLevel 0.0`, `playerGameType 0`. **As predicted.**
5. M re-executed on the backup's copies (`FilePlayerRepository`, `LevelBonus`, `LoadoutResolution`, `CombatantStats`):
   `effective level=50`, `MAX_HEALTH {level=250.0}`, fragments `[null, null, null, null]`, **M=350.0 V=300.0**: EQUAL.
6. THE STAGE: `"health": 300.0` after `"souls": 0`; marker 1; `diff` against the backup: that line and its comma only; 373
   bytes `45F482F05ABA4394…`; read back through `FilePlayerRepository.load`: **`savedHealth=OptionalDouble[300.0]`**.
7. Difficulty `normal` (`level.dat`); the overworld's `weather.dat` `raining 0b`, `thundering 0b`, `clear_weather_time
   31242`; `world_clocks.dat` `7E0D689CA04C6BE5`; config line 12 `dev-pack-on-join: true`; no `run\rpgfight`;
   `world\dimensions\rpgfight` present and empty.
8. "BOOTING NOW", in its own message, with "Ben: do NOT log in until I tell you R0 passed."; the boot ran on Ben's next
   message ("ok").
9. Start mark (the feed file) **13:43:07.22**; boot as `tail -n +1 -f <feed> | ./scripts/dev-server.sh --refresh-content`.
   **Deployed jar 13:44:21.96, NEWER than the mark; `latest.log` first line `[13:44:23]`, after the jar**; `Done (6.693s)`
   at 13:44:29.
10. R0 read with **0** `joined the game` lines; **"R0 PASSED" sent in its own message before he logged in. His join:
    13:46:49.** LH1's join clauses read; **"I have the reading. You may type /stop now." sent in one message.**
11. His `/stop` at 13:47:40 (his only command); `Stopping server`, `Saving players`, `All dimensions are saved` (13:47:41),
    `All RegionFile I/O tasks to complete`, through `Awaiting termination of I/O pool`; `java.exe` count **0**. Step 9a: no
    `tail` of CC's own was started; **`1` live (the feeder), killed, `0` after.**
12. **His profile file read after the stop: `"health": 350.0`** (373 bytes `766F621C9DA69C0A…`). **The key REMOVED** (a
    scripted edit; `"health"` count 0 after), and the file compared with the backup's FIELD BY FIELD: **14 fields each side;
    13 EQUAL** (`schemaVersion 5`, `playerId`, `archetypeId mage`, `elementId fire`, `level 1`, `experience 0`,
    `unlockedAbilities []`, `nexusSlot 8`, `lifetimeXp 712641`, `starEnabled true`, `vaultMigrated true`, `stoneEnabled
    true`, `souls 0`); **`lastSeenEpochMillis` alone DIFFERS** (1796317441902 → 1796323660714), as step 12 predicts.

### R0 — PASS

- **R0a:** `[Rpg] Build: c8cda11b`.
- **R0b**, on the deployed jar: **12 `PRESENT`, 0 `ABSENT`; then 2 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`** (19 lines).
- **R0c:** the nine lines (`Loaded 13 abilities, 64 visuals, …`, `Mint-on-craft`, `Loaded smithing`, `Convert-on-arrival`,
  `Loaded 3 summon(s)`, `Custom recipes`, `Party command`, `Catalogue: 97 entries listed of 103 gear definitions`, `Screen
  command /catalogue`), each exactly one and **EQUAL, whole, to the boot of `c321578a`'s** (`run/logs/2026-12-03-*.log.gz`,
  timestamps stripped, sorted, `diff` silent). **0** `WARN]: [Rpg]`; 0 each of `Refusing`, `Skipping`, `SEVERE`,
  `Exception`.
- **R0d:** exactly one `[Rpg] Selftest: dev server, 728 scenarios across 80 gates [… pylons, wither-rot]`.
- **R0e:** `FIGHTWORLD sweep path=…\run\world\dimensions\rpgfight folders=0`; 0 `deleting`, 0 `orphan`.
- **R0f:** no parse check; the gate sent no command.
- **R0g:** before his join, **0** `PROFILE LOADED`, **0** `HEALTH ARRIVAL`, **0** `HEALTH SAVE`.

### LH1 — AS PREDICTED, EVERY CLAUSE

1. **`[13:46:49] [rpg-storage-io/INFO]: [Rpg] PROFILE LOADED player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 health=300.000`**,
   exactly one (log line 94, on the storage thread, before the `joined the game` line 95).
2. **`[13:46:49] [Rpg] HEALTH ARRIVAL player=BaronVonYeetus cause=join target=300.000 max=350.000 net=0.000 result=300.000
   tick=2793`**, exactly one (line 100), after line 1. `net=0.000`.
3. **`[13:46:49] [Rpg] HEALTH ARRIVAL RENDER player=BaronVonYeetus current=300.000 max=350.000 vanillaHealth=22.286
   vanillaMax=26.000 tick=2793`**, exactly one (line 101), the same tick as line 2, after it.
4. **Named absences, his join to his `/stop`:** no `cause=respawn`; no second `HEALTH ARRIVAL player=`; no `Failed to load
   profile`; **no `HEALTH SAVE` line before `Stopping server`** (the whole log holds one `HEALTH SAVE`, line 109).
5. **`[13:47:40] [Rpg] HEALTH SAVE player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 state=live current=350.000 writes=350.000
   tick=3825`**, exactly one, after `Stopping server` (line 107) and before `Saving players` and `left the game` (111,
   113): the `onDisable` path (`saveAllAndClear`), not the quit. **`current=` and `writes=` EQUAL.** **The arithmetic:** ts −
   ta = 3825 − 2793 = 1032 ticks, so k is 51 or 52; 300 + 2 × 51 = 402 > 350, so **S = min(350, 402 or 404) = 350.000**,
   as written. **WHAT IT DOES NOT SHOW:** he stood 51 s, past the 25 payments that fill him, so the reading shows the cap
   and that the regen paid at least 25 times; it cannot tell k = 51 from any k ≥ 25. The clause holds as written; its
   sharpness was Ben's to choose, as the gate said.
6. **His profile file after `/stop`: `"health": 350.0`** (checklist 12), equal to S.

### WHAT IT FOUND

Nothing not as written. The one save at the stop is logged before `Saving players` and `left the game`, so it is read as
`onDisable`'s `saveAllAndClear`, one of the two paths the gate named (an inference from the log's order; Paper's stop
sequence was not read).

**Status, appended 2026-12-03: PASS (the seat's ruling, LH1 every clause). MERGED: #431 `b8d71649`, #432 `77f17da1`, #433
`fa78e637`, #434 `8bf67c84`; master's tree `48d104e3`. See *NOTES AFTER THE MERGE* below.**

## NOTES AFTER THE MERGE OF #431 TO #434, 2026-12-03 (dated notes; appended; nothing above is edited)

### THE SEAT'S RULINGS, AS GIVEN

1. **LH1: PASS, every clause. The bug Ben reported is CLOSED for a join.**
2. **Clause 5 read at its cap** (350 after 1032 ticks). It witnesses the save, the cap and that regeneration paid, not the
   count k. As written it passes; the note of its weakness stands in the record. No re-run.
3. **Which save wrote the line** (the shutdown's, by the log's order) is INFERRED.
4. **Step 12:** his file put back, 13 of 14 fields equal, `lastSeenEpochMillis` as predicted.
5. **UNREAD, as the gate lists:** the respawn at full; the cap when his maximum fell; the carried net change; a quit
   while dead. Each held by its named test.
6. (Before the boot) R1 (no schema bump), R5 (the build gates his max too), R6 (the two new lines, always logged) and
   CC's calls 1 to 7 accepted; call 7 (a restore to 0 kills him) told to Ben; R9 (mana) put to Ben, nothing changed.

### THE MERGE RECORD

**Merge approved 2026-12-03:** Ben, in his own words, "good to merge"; the seat's merge approval of #431 to #434,
bottom-up, by `.claude/skills/merge-procedure`.
- The squash-subject check's control was run first, inside the repo. The empty, `(#N)`-only, `(NOT RUN)` and drive-path
  subjects each printed `STOP`; outside the repo the title call failed into `STOP`; a real title passed.
- Each PR's title was read back from the remote, and its checks read on the head squashed (`--match-head-commit`), every
  one `build COMPLETED SUCCESS`. #434's title says NOT RUN, so its subject was given explicitly, after the title's own
  subject printed `STOP`.
- Each next PR was retargeted to master before its base was deleted, and rebased `--onto origin/master` from its base's
  ORIGINAL tip, its patch ids and its tree EQUAL, the counts read. Each rebased head's own `push` and `pull_request` runs
  completed success. No CI run died; none was re-run.
- `delete_branch_on_merge` is `false`; every deletion was `git push origin --delete`, the wire read after.

| PR | squash | ABSORBED (each: `control: PASS -- known-present tree found at <squash>; the search is not blind`) | head squashed | its original tip |
|---|---|---|---|---|
| #431 | `b8d71649549d` | `ABSORBED at b8d71649549d8c98594f389a7cf8f6dae1a8ce87` | `5afffe80b751` (not rebased) | `5afffe80b751` |
| #432 | `77f17da14d4d` | `ABSORBED at 77f17da14d4d3f33338cb255a016853a61f86696` | `932e5fa25937` | `8fc045eca43e` |
| #433 | `fa78e637f06a` | `ABSORBED at fa78e637f06a4270814d0e30f8281689fa86d37b` | `106c0ebab3c9` | `3702aff278ac` |
| #434 | `8bf67c8479e5` | `ABSORBED at 8bf67c8479e534900b38effa8cbfe8e210bc0fe7` | `302a8e920613` | `88ab86cd3d86` |

The rebases, each read:
- #432: 1 and 1 commits, patch ids EQUAL, tree `24b91d14` both. CI on `932e5fa25937`: both runs success.
- #433: 2 and 2 commits, patch ids EQUAL, tree `276ae1fc` both. CI on `106c0ebab3c9`: runs `47197781161` (push) and
  `47197790283` (pull_request), success.
- #434: 2 and 2 commits, patch ids EQUAL, tree `48d104e3` both. CI on `302a8e920613`: runs `47198270311` (push) and
  `47198283463` (pull_request), success.

**Master's head `8bf67c8479e534900b38effa8cbfe8e210bc0fe7`, tree `48d104e31c93bc6e43172b2fe811457acd7dd605`: EQUAL to the
tree the seat named.** `git ls-remote --heads origin` read `refs/heads/master` alone after.

**ONE STEP NOT AS WRITTEN, STOPPED AND REPORTED BEFORE THE NEXT STEP (the seat's ruling: the STOP was right).**
- **What was run.** #433's first rebase was `git rebase --onto origin/master 932e5fa2 feat/login-health-restore`. That
  base is #432's REBASED tip, not its ORIGINAL tip `8fc045eca43e`.
- **What git did.** `932e5fa2` is not an ancestor of #433, so git took four commits (#431's, #432's and #433's two) and
  dropped the first two as already upstream.
- **What caught it.** The commit counts read 4 and 2, and the patch-id diff was not EQUAL (two extra lines on the old
  side). The tree was equal (`276ae1fc`), which alone would have passed it.
- **Nothing was pushed:** the wire was read unchanged after the stop.
- **The fix, on the seat's ruling.** The local result was discarded (reset to the original `3702aff2`) and the rebase
  was redone from `8fc045eca43e`: 2 and 2 commits, patch ids EQUAL, tree `276ae1fc`.
- **The lesson.** The base of a rebase `--onto` is the tip the next PR was BUILT ON, recorded before the base's own
  rebase. The tip the base was rebased TO is a different commit. A tree check alone cannot see the difference; the count
  and the patch ids can.

### OPEN FOR BEN

- **MANA at a join and at a respawn.** At a join his mana reads full against the BASE ceiling, and the first reconcile
  pass pins it there when he wears anything that raises max mana, so he is not full against his real maximum. At a
  respawn it is not reset (the pool is cleared only at quit). **Put to him as:**
  - **a)** what he logged out with (a saved field, as health now is);
  - **b)** full against his real maximum at a join and a respawn;
  - **c)** leave it.
- **The login flicker:** the bar shows 100 of 100 at the register, then 100 of his maximum after the first pass, then
  his saved health at the restore, all within the first pass or two. `docs/PLAYTEST.md` asks him to watch for it.
- **A death on arrival:** if direct damage (not vanilla's, which is refused until his client loads) in the window before
  his restore exceeds his saved health, the restore's clamp to 0 kills him. This is H2's rule (CC's call 7, accepted).
- The items already open in GATE-wither-rot's notes (*OPEN FOR BEN*), which carry GATE-pylons'.

### OWED TOOLING

- **A staged respawn without a wound**, so a gate can read the respawn at full: today it needs his death, which SAFETY
  forbids. What a gate would need:
  - a dev verb, or a selftest step, that drives the death-and-respawn path, its register and its restore, without any
    damage to him (for example: set his custom health to 0 through the store with no dealer, under a guard that only a
    running selftest may call it, and drive the respawn);
  - his inventory, XP and position put back by the run's snapshot, as they are today;
  - the `HEALTH ARRIVAL … cause=respawn target=full` line as the row's witness.
  This needs the seat's ruling on whether a staged death is a wound under S-2.
- And the tools already owed: `itemId` reading an armour id; `probe_target` taking a radius; a cause on `MOBREMOVE`; a
  saved file read mid-run; his chat outside a run; a block-click driver.

### OWED

- **THE TWO-PLAYER GATE:** parties, shared pylons, the Rift (GATE-pylons' OWED list).
