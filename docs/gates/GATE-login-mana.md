# GATE — LOGIN MANA: ONE READING OF HIS JOIN AND HIS STOP (2026-12-05)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** One reading,
**LM1**, of Ben's join and his `/stop`: the twin of GATE-login-health's LH1. **Every prediction below was written before any
boot.** No boot without the seat's approval from origin and Ben's own "ready".

**THE STACK** (on #446 `docs/paper-26.3-notes` `858b4b2e`):
- #447 `feat/login-mana-core`: FULL, reasons 1 and 2 (`storage/**`, `core/**/combat/**`, the shape of his saved data);
- #448 `feat/login-mana-restore`: FULL, reason 1 (`paper/**/health/**`, `paper/**/profile/**`, `RpgListeners.java`);
- this branch, `gate/login-mana`: LIGHT (this document, its R0b script, its numbers program, one `docs/PLAYTEST.md` line).

**LIGHT PRs, listed and not rowed:** #449 `docs/login-mana-rules`.

**BEN'S RULING (2026-12-04), verbatim:** *"1. A but when you respawn I want mana and health to be full. I'm not sure if
this is how it works right now so it could be that already."* (a: what he logged out with; b: full; c: leave it). His
health ruling (2026-12-03), unchanged: *"B, what you log out with."*

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** **GAME MODE: SURVIVAL** (his `.dat`'s
`playerGameType 0`, read 2026-12-05). **No pad, no rows run by the selftest, no scenario, no ask, no damage, no command
sent by the gate. SAFETY: nothing** (no mob, nothing wounds him). **The whole gate is his join and his `/stop`.**

## ONE CLAUSE STOPPED: "V, M AND THE BASE CEILING, THREE DIFFERENT NUMBERS" (for the seat)

**M EXECUTED on his files as they stand (2026-12-05) is 100.0, the BASE ceiling** (carried state 5). Nothing he has raises
his max mana:
- his `.dat` has no `equipment` (no worn armour, and Mana Bank reads ARMOUR slots only: `ManaBankModifierItems`,
  `DefenseModifierItems.ARMOR_SLOTS`, READ);
- his accessories file holds `entries: []`;
- his build holds no `mage`/`fire` cell, so his fragments are four empties (`LoadoutResolution.fragments`);
- his level grants none: `LevelBonus.sources(MAX_MANA)` printed `{}`, EXECUTED.

**So LM1 as written cannot tell a restore against his REAL max from one against the BASE.** That rule is held by
`ManaArrivalsTest.m1_aJoinRestoresTheSavedMana_againstHisRealMax_once` (a worn `mana_bank` +50, max 150) and is listed
UNREAD below. **The seat's choice, one of three; CC has taken none:**

1. **Stage an accessory** in his accessories file: `sages_scroll` (`max_mana: 20`, so M = 120; but it is a `dev_item`,
   and it also carries `class_damage: 3` and `crit_chance: -0.03`). Step 16 would then restore the accessories file too.
2. **Stage a mage/fire build cell** with `fragment_focus` (`max_mana: 10`, so M = 110; the mage/fire pool offers it,
   READ in `builds/mage_fire.yml`). Step 16 would then restore the build file too.
3. **Accept M = base** and read LM1 as written below (V = 60, M = 100: two numbers).

**LM1 below is written for choice 3, and its numbers are EXECUTED for it.** Choice 1 or 2 changes M, the stage, V and the
`max=` fields, and each would be re-executed before approval.

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

| rule | why it is not read here | held by |
|---|---|---|
| **M3: a respawn is FULL against his real max**, whatever was saved; the cache forgets the old value | it needs his death; SAFETY forbids it (GATE-login-health's owed tooling: a staged respawn) | `ManaArrivalsTest.m3_aRespawnIsFull_andTheCacheForgetsTheOldValue`, `ManaArrivalTest.m2_m3_fullMeansHisRealMax_neverTheBase` |
| **M3, health: a respawn is at full** (already true, #433; no test added) | as above | `HealthArrivalsTest.aRespawnIsFull_whateverWasSaved_andTheCacheForgetsTheOldValue` |
| **The cap when his max fell** while he was away | staging it means lowering his gear between two boots | `ManaArrivalTest.m1_theCapAtHisMax_andNeverBelowZero`, `ManaArrivalsTest.m1_theCap_andASavedZero` |
| **The restore is against his REAL max, not the base** | his max is the base (the STOPPED clause above) | `ManaArrivalsTest.m1_aJoinRestoresTheSavedMana_againstHisRealMax_once`, `…m2_noSavedValueIsFullAgainstHisRealMax` |
| **M2: a first login is full** | his profile has a file | `ManaArrivalsTest.m2_noSavedValueIsFullAgainstHisRealMax` |
| **A quit while dead saves none** (his next login is full) | it needs his death | `ManaArrivalsTest.m6_theLiveFields_andTheirLines` (`writes=none`) |
| **A saved 0 is 0, never full** | V is above 0 | `ManaProfileTest.zeroIsKept_aNegativeIsZero_nonFiniteIsAbsent`, `ManaArrivalsTest.m1_theCap_andASavedZero` |
| **M4: nothing regenerates offline** | the clause below reads the value at his arrival, and he was offline between the stage and the boot; this row is a stronger witness | `ManaArrivalsTest.m4_noOfflineRegeneration`, `ManaArrivalTest.m4_noOfflineRegen_theFunctionTakesNoTime` |
| **The window's net is carried; a ceiling move is not** | it needs a cast in the window before his restore | `ManaArrivalTest.theWindowsNetIsCarried`, `…aCeilingMoveInTheWindowIsNotCarried`; `ManaArrivalsTest.theWindowsSpendIsCarried_theCeilingsPinIsNot`, `…aMaxThatFellInTheWindowIsNotCarried` |
| **Every write-through save carries his live mana** | nothing he does here saves | `ManaArrivalsTest.m6_aWriteThroughSaveCarriesHisLiveMana` |
| **A selftest run leaves his saved mana as it found it** (HELD) | no run | `ManaArrivalsTest.m6_aHoldFreezesTheSavedMana_andTheReleaseReturnsToLive`, `…m6_aStopDuringAHoldSavesTheHeldMana`; `HealthArrivalsWiringSignatureTest.theBindsAndTheSelftestHold` |
| **The quit's save precedes the pool's clear** (cleared first, every quit would save FULL) | his save at a `/stop` may take either path (LM1, THE WRITERS) | `ManaArrivalsTest.theOtherOrderWouldSaveFull_whichIsWhyTheQuitWasReordered`, `HealthArrivalsWiringSignatureTest.manaIsCarried_andTheQuitSavesBeforeThePoolIsCleared` |
| **Health's lines and behaviour are unchanged by mana** | read here only for the one join | `ManaArrivalsTest.healthsLinesAreUnchangedByMana`; `HealthArrivalsTest` byte-identical across the stack |

## THE CLOCK THIS READING RESTS ON (READ)

- **At his join:** GATE-login-health's clock, unchanged. His profile, accessories and build load on the one storage I/O
  thread; `PlayerHealthSystem.onJoin` registers him at 100 of 100 on the join's own tick and calls `HealthArrivals.begin`.
  Since #448, `begin` also reads his mana then (`pool.current`): his pool was cleared at his last quit, so an absent entry
  reads FULL against the base, **100.0**. The reconcile loop's first pass is 5 ticks later.
- **The restore** runs LAST in the first pass whose START found all three stores loaded, once, and since #448 it writes
  TWO lines in that order: `HEALTH ARRIVAL`, then `MANA ARRIVAL`. Then `renderArrival` writes `HEALTH ARRIVAL RENDER`.
  All three carry the same tick.
- **What can move his mana in the window (READ, 26.3):** `ServerGamePacketListenerImpl.handleUseItem` returns while
  `!hasClientLoaded()` (javap on `run/versions/26.3/paper-26.3.jar`). A command, a drop or a left click is not gated that
  way. **He stands still and types nothing until told**, so nothing moves it: `net=0.000`.
- **The save:** `MANA SAVE` is written by the same `liveFields` call as `HEALTH SAVE`, immediately after it, with the same
  tick.

## WHAT BEN TYPES

**Nothing, to start.** He logs in after "R0 PASSED", and stands still. CC reads his join and tells him "I have the
reading; you may /stop". **Then he types `/stop`**, and nothing else. **No selftest run.** *(LM1's save clause is sharpest
if the `/stop` comes within 40 seconds of his arrival: after 800 ticks his mana has regenerated to the cap and the clause
reads the cap. That sharpness is Ben's choice, as LH1's was.)*

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready"; **the seat's choice on the STOPPED
   clause** (above).
2. **The heads:** `git ls-remote --heads origin` for master, #446 and the four branches of this stack, each EQUAL to what
   the seat diffed; CI green on each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing;
   `git rev-parse HEAD` equals `gate/login-mana`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup** (booting.md's usual one): `run\world` and `run\plugins\Rpg`, to a NEW folder under
   `C:\Users\Neb91\IdeaProjects\rpg-run-backups\` named for the boot's own date and `-pre-login-mana`, with their file and
   copy counts. **His profile file** `run\plugins\Rpg\players\b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`: its bytes, SHA-256
   and every field.
   - **PREDICTED, from the files as they stood on 2026-12-05** (read for this gate): 354 bytes, SHA-256
     `d4645605017e35c2…`; `archetypeId mage`, `elementId fire`, `lifetimeXp 712641`, `souls 0`, **NO `health` key and NO
     `mana` key**.
   - His accessories file `entries: []`; his build file with NO `mage`/`fire` cell (a ranger/fire and a melee/fire cell
     only).
   - His `.dat`, read by the **26.3** server jar's own `NbtIo` from a copy in the scratchpad: **no `equipment`
     compound**, `playerGameType 0`, `foodSaturationLevel 0.0`.
   - **His selected slot is READ from the file and reported, not predicted** (GATE-paper-26.3's dated note B: it read 3
     where 6 had been predicted from an older reading). It does not enter M: Mana Bank reads armour slots only (READ).
   - **If any field that enters M reads otherwise (equipment, accessories, a mage/fire cell, `lifetimeXp`): STOP, and
     tell the seat.**
   - **`run\logs\latest.log` copied to the scratchpad** (R0e's reference: the boot of `c2b9bbe2`), its first line and
     its `[Rpg] Build: c2b9bbe2` line quoted.
5. **M, EXECUTED** on the backup's copies, by `docs/gates/GATE-login-mana-numbers.java` (the game's own functions on this
   branch's `core` and `storage` jars):
   - `FilePlayerRepository.load` → `lifetimeXp=712641 savedHealth=OptionalDouble.empty savedMana=OptionalDouble.empty`;
   - `LevelBonus.forLifetimeXp(712641)` → `MAX_HEALTH={level=250.0} MAX_MANA={} MANA_REGEN={}`;
   - the pool as `RpgPlugin` resolves it (base 100 + his max-mana stat; `MANA_PER_TICK` 0.05 + his regen bonus), after
     `ManaTransition.reconcile` → **`registered=100.0 M_mana=100.0 base=100.0 M_health=350.0 rate/tick=0.05`**.
   - **V = 60.0** (below M; choice 3).
   - **How it is run:** Java's single-file launch of the program, with a classpath of ABSOLUTE drive paths (in Git Bash a
     relative entry beside a `C:/` entry was mangled on 2026-12-05 and Gson did not load): this branch's
     `core\target\rpg-core-0.1.0-SNAPSHOT.jar`, `storage\target\rpg-storage-0.1.0-SNAPSHOT.jar` and the pinned
     `gson-2.11.0.jar` from the local Maven repository. Its two arguments are the scratchpad folder holding the copy of his
     profile, and `-` (read the file as it is).
   - *(Executed 2026-12-05, before this gate was committed, on copies of the files in step 4. Re-run at the boot on the
     backup's copies, and its output quoted. A different M is a STOP.)*
6. **THE STAGE, after the backup:** his profile file gains ONE key, **`"mana": 60.0`**, after `"souls": 0` (a scripted
   edit, its marker read 1, and `diff` against the backup's copy showing that line and the comma before it, nothing
   else). Then read back through `FilePlayerRepository.load` from a scratchpad copy: **`savedMana=OptionalDouble[60.0]`**.
   *(Executed on a copy 2026-12-05: marker 1, the diff as predicted, and the numbers program on the staged copy printed
   `savedMana=OptionalDouble[60.0]`.)*
7. The world's saved difficulty, time and weather; config `dev-pack-on-join: true`; no `run\rpgfight`.
8. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
9. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a's form, though no parse check is fed: see R0k). The feed file
   is created as the start mark. The deployed jar's mtime must be NEWER than the mark, then `latest.log`'s first-line time
   read; all three recorded before any other line.
10. R0 read; **"R0 PASSED" in its own message**; his first `joined the game` time reported beside it. **LM1's join clauses
    read, then "I have the reading; you may /stop" sent to Ben.**
11. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` named and stopped first, then the feeder
    stopped and counted (step 9a). **LM1's after-stop clauses read.**
12. **STEP 16'S TWIN, AFTER THE READING, WHATEVER IT READ:** his profile file's `mana` key is REMOVED (the backup held
    none). Then the file is compared with the backup's **field by field**, and the report says so, field by field.
    - **PREDICTED:** every field EQUAL but two. `lastSeenEpochMillis` is written by every save. **`health`** is ADDED,
      `350.0`: his save writes his live health (#433, shipped), and the backup held no `health` key.
    - **The `health` key is LEFT**: it is his real health at the stop. Removed, his next login would read FULL, which is
      350 too. If the seat rules it removed, it is removed and the comparison repeated.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

*(Copied from GATE-paper-26.3's R0 as it PASSED on the boot of `c2b9bbe2`, with its two dated corrections applied in this
gate's wording: R0h excludes the selftest's own line, and his selected slot is read from the file (carried state 4).
R0d, R0j and R0k are this gate's own.)*

- **R0a, THE SERVER:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing
  API version 26.3.build.273-stable)`, exactly as the boot of `c2b9bbe2` read it. **Named absence:** no line naming
  `26.1.2`.
- **R0b, PACKETEVENTS:** `[packetevents] Loading server plugin packetevents v2.14.0`; **no line names `2.13.0`.**
- **R0c:** `[Rpg] Build: <sha>`, `gate/login-mana`'s head, shortened; not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs\gates\GATE-login-mana-r0b.ps1` on the DEPLOYED jar: **8 `PRESENT`, 0
  `ABSENT`; then 2 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`** (15 lines). READ OFFLINE: *THE OFFLINE R0b* below.
- **R0e, THE CONTENT COUNTS:** the nine lines GATE-paper-26.3's R0e names, each exactly one, compared WHOLE (timestamps
  stripped, sorted, `diff` silent) against the boot of `c2b9bbe2` (today `run\logs\latest.log`; this boot archives it as a
  `run\logs\2026-12-05-<n>.log.gz`; the backup does not hold `logs\`, so the booter copies `latest.log` to the scratchpad
  BEFORE the boot and compares against that copy). **No content file moves in this stack.**
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 737 scenarios across 81 gates […]` (this stack
  adds no scenario; the count the boot of `c2b9bbe2` read).
- **R0g, THE PHAGE SELF-CHECK:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3
  readFor=V_26_3`, at INFO (`typeId=1` as the boot of `c2b9bbe2` read it; no class it reads moves here). **Named absence:**
  no line beginning `UNVERIFIED Phage swell packet`.
- **R0h, NAMED ABSENCES, read before his join, on this boot's log:**
  - **0** lines from our plugin at WARN or above (`WARN]: [Rpg]`, `ERROR]: [Rpg]`, `SEVERE`);
  - **0** stack traces naming our package (`io.github.butterflysmp.rpg` in any `at ` line or `Exception`/`Error` line);
  - **0** lines containing `legacy` or `unsupported` (any case) that name `Rpg` or `rpg-0.1.0`, **R0f's own `[Rpg]
    Selftest: dev server, …` line excluded** (its gate list names `legacy-a` and `legacy-b`; GATE-paper-26.3's dated
    note C);
  - **0** each of `Refusing`, `Skipping`.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `PROFILE LOADED`, **0** `HEALTH ARRIVAL`, **0** `HEALTH SAVE`, **0** `MANA ARRIVAL`, **0**
  `MANA SAVE` lines (nobody is online; each is written only for a joining or a saved player, READ).
- **R0k:** **no parse check: the gate sends no command.** `/stop` is typed by Ben, and is vanilla.
- **If R0 fails, STOP. No other reading is readable.**

## LM1 — HIS JOIN, AND HIS SAVE AT THE STOP

**THE WRITERS, READ (#447, #448):**

- `ProfileService.onJoin`: on a successful load, **`PROFILE LOADED player=<uuid> health=<v|none>`**, unchanged by this
  stack (ruling d: GATE-login-health binds it whole; `ProfileServiceHealthTest.theLoadLineIsUnchangedByAManaKey`).
- `HealthArrivals.afterPass`, at the restore:
  - **`HEALTH ARRIVAL player=<name> cause=<join|respawn> target=<v|full> max=<m> net=<n> result=<r> tick=<t>`**;
  - then, from `restoreMana`, **`MANA ARRIVAL player=<name> cause=<join|respawn> target=<v|full> max=<m> net=<n>
    result=<r> tick=<t>`** (`ManaArrival.line`). Its `max=` is `pool.max` after that pass's `ManaTransition`; `net=` is
    `ManaArrival.net(registered, now, max)`.
  - Then `PlayerHealthSystem.renderArrival` writes **`HEALTH ARRIVAL RENDER player=<name> current=<c> max=<m>
    vanillaHealth=<h> vanillaMax=<vm> tick=<t>`**.
- `HealthArrivals.liveFields`, at every save of a tracked player's profile: **`HEALTH SAVE …`** (unchanged), then **`MANA
  SAVE player=<uuid> state=<live|pending|held> current=<the pool's|untracked> writes=<v|none|kept> tick=<t>`**. `state=live`
  writes the pool's current mana (`writes=none` only at 0 health).
- **At `/stop` his save is ONE of two paths, and both write the same values:** `PlayerQuitEvent` (`profiles.onQuit`, now
  BEFORE `resources.clear`: #448) or `RpgPlugin.onDisable`'s `profiles.saveAllAndClear()` (nothing clears the pool before
  it, READ). Whichever runs first removes him from the cache, so the other does not save him.

**THE NUMBERS, EXECUTED** (`docs/gates/GATE-login-mana-numbers.java`, on the staged copy, 2026-12-05):
- `MANA ARRIVAL player=BaronVonYeetus cause=join target=60.000 max=100.000 net=0.000 result=60.000`.
- His health, with NO key staged, reads its own "none means full" rule: `HealthArrival.arrival(empty, 350.0, 0.0)` =
  **350.0**. `HeartScale.heartCount(350.0)` = 13 hearts, so the bar's max is **26** points;
  `HeartScale.filledHearts(350.0, 350.0) × 2` = **26.0**.
- His mana after the restore at tick `ta`, read at `ta + k` (the pool integrates from the restore's own stamp, at 0.05 per
  tick, his regen bonus 0): k=0 → 60.000, k=1 → 60.050, k=20 → 61.000, k=200 → 70.000, k=799 → 99.950, k=800 → 100.000,
  k=1032 → 100.000.

**PREDICTED, at his join (read before "I have the reading"):**

1. **Exactly one `PROFILE LOADED player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 health=none`.**
2. **Exactly one `HEALTH ARRIVAL player=BaronVonYeetus cause=join target=full max=350.000 net=0.000 result=350.000
   tick=<ta>`**, after line 1. (Health's none-means-full, in the same join.)
3. **Exactly one `MANA ARRIVAL player=BaronVonYeetus cause=join target=60.000 max=100.000 net=0.000 result=60.000
   tick=<ta>`**, the SAME tick as line 2, written after it.
   - **`net=0.000`** because nothing moves his mana in the window (THE CLOCK).
   - If something did, the line would read a non-zero `net=` and `result=` would differ from 60.000. **That would be
     reported as read, not explained.**
4. **Exactly one `HEALTH ARRIVAL RENDER player=BaronVonYeetus current=350.000 max=350.000 vanillaHealth=26.000
   vanillaMax=26.000 tick=<ta>`**, the same tick, after line 3.
5. **Named absences, from his join until his `/stop`:**
   - no `cause=respawn`;
   - no second `HEALTH ARRIVAL player=` and no second `MANA ARRIVAL player=`;
   - no `Failed to load profile`;
   - **no `HEALTH SAVE` and no `MANA SAVE` line before the `Stopping server` line** (nothing he does saves his profile).

**PREDICTED, at his `/stop`:**

6. **Exactly one `HEALTH SAVE player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 state=live current=350.000 writes=350.000
   tick=<ts>`**, after `Stopping server`. He arrived at his max and nothing wounds him.
7. **Exactly one `MANA SAVE player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 state=live current=<S> writes=<S> tick=<ts>`**,
   the SAME tick as line 6, written right after it.
   - **S = min(100.000, 60 + 0.05 × (ts − ta))**, read off the two lines' own ticks. It is exact, not a range: the pool
     integrates lazily from the restore's stamp at `ta`, so no loop phase enters it (the executed grid above).
   - **`current=` and `writes=` read EQUAL.**
   - The brief's fallback (bind the line's own agreement and REPORT the number) is not needed: S is bindable.
8. **After `/stop`, his profile file holds `"mana": S`** (Gson writes the double whole, `100.0` at the cap) **and
   `"health": 350.0`**, and every other field as step 12 predicts.

**If the rule is deleted:**
- **#448 reverted:** no `MANA ARRIVAL` or `MANA SAVE` line at all, and his mana stays at the register's 100 (full against
  the base). His profile file's `mana` key is still **60.0** after `/stop`: #447 still knows the key, so his save carries
  the cached value back unchanged.
- **#447 reverted too:** the key is written away by his save (an older build drops a key it does not know:
  `ManaProfileTest.anOlderShapeIgnoresTheKey`).

## WHAT THIS GATE DOES NOT READ

- Everything in the UNREAD table, each held by its named test.
- **What his mana bar shows him.** The lines read the pool; the action bar's drawing of it is Ben's to see, and nothing
  here asks him (`docs/PLAYTEST.md` does).

## THE OFFLINE R0b

**READ OFFLINE, 2026-12-05.**

- **The new jar:** `paper/target/rpg-0.1.0-SNAPSHOT.jar` (3,515,290 bytes, 10:33:12), built by `./mvnw clean package` on
  a tree whose `core`, `storage` and `paper` are EQUAL to #448's head `c88b924f` (`git diff --stat c88b924f HEAD -- core
  storage paper` prints nothing; #449 and this branch add no class).
- **Its reading: 8 `PRESENT`, 0 `ABSENT`; then 2 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`; 15 lines**, exactly as
  predicted.
- **Its control** is the jar the boot of `c2b9bbe2` deployed (`run\plugins\rpg-0.1.0-SNAPSHOT.jar`, 3,512,159 bytes,
  copied to the scratchpad first): **0 `PRESENT`, 8 `ABSENT`; then 2 `PRESENT`; then 3 `PRESENT`**.
- **Every needle of the first two sections tells the two builds apart.** The controls read `PRESENT` on both: they show
  the needle function finds each string where it is.
- That reading is of a jar this boot does not deploy; the boot's own reading is R0d.

## FOR THE SEAT, NOT A ROW

- **The STOPPED clause** (top): choice 1, 2 or 3.
- **The `health` key step 12 leaves** (its prediction): kept, or removed on the seat's word.
- **Ruling b's blind spot, stated in `ManaArrival`'s note and pinned by a test:**
  - a max that fell and rose again inside one window reads its clamp as a spend;
  - a spend that takes him below a max which then falls is carried short by up to the fall.
  - Both need a gear change inside the window (5 ticks when his stores load fast).
