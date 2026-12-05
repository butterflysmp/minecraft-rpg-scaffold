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

**Status, appended 2026-12-05: BOOTED on `47d74b43`, one join and Ben's `/stop`. R0 AS PREDICTED; LM1 AS PREDICTED, every
clause (clause 7 read at the cap: see its reading). His profile put back (step 12). For the seat's ruling.**

## THE BOOT OF `47d74b43`, 2026-12-05 (dated readings; appended; nothing above is edited)

**The seat's boot approval of `47d74b43f9b6` (2026-12-05), with its rulings: choice 3 on the STOPPED clause; step 12's
`health` key LEFT; step 3's JVM ruling. Ben's own "ready", then "ok" to the boot.** The readings are CC's, from
`run/logs/latest.log` and the files named; the seat verifies them from origin.

### THE CHECKLIST, TICKED

1. The seat's boot approval (choice 3 ruled) and Ben's "ready", both in this context.
2. Heads, `git ls-remote --heads origin`: master `5d6009ea486c`, #446 `858b4b2e7977`, #447 `f5fe5fc7c48a`, #448
   `c88b924f494a`, #449 `fbeca61dfc36`, #450 `47d74b43f9b6`: each EQUAL to the seat's. CI by the head commit (`gh run list
   --commit`): master's `push` success; a `push` and a `pull_request` run on each of the five, `completed success` (#449's
   `pull_request` run on its second attempt: the first died fetching Maven before any test, re-run once before the
   approval). `git status --porcelain` printed nothing; `git rev-parse HEAD` = `47d74b43f9b6b84776eff7c0525e88dec48486de`.
2a. `./scripts/check-crlf.sh`: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed
   text fixture still flagged; the sweep is not blind`; `swept 2319 files … 57 LF, 2262 CRLF, 0 MIXED`; **`CLEAN -- no
   file in the sweep is mixed.`**
3. `java.exe` (every process by its command line, `Win32_Process`): **count 0**. No importer to set apart.
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-05-pre-login-mana` (a new folder), TAKEN FIRST: `run\world`
   **194 files, 207,177,335 bytes, both sides**; `run\plugins\Rpg` **243 files, 1,173,783 bytes, both sides** (robocopy
   exit 1 each: files copied, a success code).
   - His profile, read from the backup: 354 bytes, `d4645605017e35c2…`: mage, fire, `lifetimeXp 712641`, `souls 0`, **no
     `health` key, no `mana` key**.
   - Accessories `entries: []`; build cells `ranger`/`fire` and `melee`/`fire` only.
   - His `.dat` (6765 bytes, `17a0a22dcfa4f4bd…`), read by the 26.3 server jar's `NbtIo` from a scratchpad copy:
     `equipment=null`, `playerGameType=0`, `foodSaturationLevel=0.0f`; **`SelectedItemSlot=3`, READ from the file**
     (slot 3 empty).
   - **As predicted.**
   - `run\logs\latest.log` copied to the scratchpad: its first line `[08:46:08] … [bootstrap] Running Java 26 …`, and
     `[08:46:13] … [Rpg] Build: c2b9bbe2`.
5. M re-executed by `GATE-login-mana-numbers.java` on the backup's copy (the jars built from code EQUAL to this head's:
   `git diff --stat c88b924f HEAD -- core storage` empty): `MAX_HEALTH={level=250.0} MAX_MANA={} MANA_REGEN={}`,
   **`registered=100.0 M_mana=100.0 base=100.0 M_health=350.0 rate/tick=0.05`**: EQUAL.
6. THE STAGE: `"mana": 60.0` after `"souls": 0`; marker 1; `diff` against the backup: that line and its comma only; 370
   bytes `ba87402770e8cd8c…`; read back: **`savedMana=OptionalDouble[60.0]`**.
7. Difficulty `normal` (`level.dat`'s `difficulty_settings`); the overworld's `weather.dat` `raining 0b`, `thundering 0b`,
   `clear_weather_time 18702`; config line 12 `dev-pack-on-join: true`; no `run\rpgfight`; `world\dimensions\rpgfight`
   present and empty.
8. "BOOTING NOW", in its own message, with "Ben: do NOT log in until I tell you R0 passed."; the boot ran on Ben's next
   message ("ok").
9. Start mark (the feed file) **11:08:42.55**; boot as `tail -n +1 -f <feed> | ./scripts/dev-server.sh --refresh-content`.
   **Deployed jar 11:10:11.85, NEWER than the mark; `latest.log` first line `[11:10:13]`, after the jar**; `Done (8.199s)`
   at 11:10:20.
10. R0 read with **0** `joined the game` lines; **"R0 PASSED" sent in its own message before he logged in** (by 11:10:48).
    **His join: 11:30:11.** LM1's join clauses read; **"I have the reading. Ben, you may type /stop now." sent in one
    message.**
11. His `/stop` at 11:31:05 (see dated note B for a `/STOP` before it); `Stopping server`, `Saving players`, `left the
    game`, `All RegionFile I/O tasks to complete`, through `Awaiting termination of I/O pool`; `java.exe` count **0**.
    Step 9a: no `tail` of CC's own was started; **`1` live (the feeder), killed, `0` after.**
12. **His profile file read after the stop: `"health": 350.0`, `"mana": 100.0`** (390 bytes `13abab866a11f8a4…`). **The
    `mana` key REMOVED** (a scripted edit; `"mana"` count 0 after; `diff` against the after-stop copy: that line and the
    comma before it only; 373 bytes `113d934169df555a…`), and the file compared with the backup's FIELD BY FIELD (printed
    to the console; nothing written beside either file): **14 fields in the backup, 15 now; 13 EQUAL** (`schemaVersion 5`,
    `playerId`, `archetypeId mage`, `elementId fire`, `level 1`, `experience 0`, `unlockedAbilities []`, `nexusSlot 8`,
    `lifetimeXp 712641`, `starEnabled true`, `vaultMigrated true`, `stoneEnabled true`, `souls 0`);
    **`lastSeenEpochMillis` DIFFERS** (1796478930609 → 1796488265463) and **`health` is ADDED, 350.0**, both as step 12
    predicts. The `health` key is LEFT (the seat's ruling 5). The backup's profile read after: `d4645605017e35c2…`,
    unchanged.

### R0 — PASS

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; lines naming `26.1.2`: **0**. **As predicted.**
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; `2.13.0`: **0**. **As predicted.**
- **R0c:** `[Rpg] Build: 47d74b43`; not `-dirty`, not `unknown`. **As predicted.**
- **R0d**, on the deployed jar: **8 `PRESENT`, 0 `ABSENT`; then 2 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`** (15 lines).
  **As predicted.**
- **R0e:** the nine lines, timestamps stripped and sorted, 9 on each side, against the copy of the boot of `c2b9bbe2`'s
  log: **`diff` silent**; each exactly one. **As predicted.**
- **R0f:** exactly one `[Rpg] Selftest: dev server, 737 scenarios across 81 gates […]`. **As predicted.**
- **R0g:** `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO; `UNVERIFIED Phage
  swell packet`: **0**. **As predicted.**
- **R0h:** `WARN]: [Rpg]` / `ERROR]: [Rpg]`: **0**; `SEVERE`: **0**; lines naming our package (stack traces): **0**;
  `legacy`/`unsupported` naming `Rpg`, R0f's line excluded: **0**; `Refusing` **0**, `Skipping` **0**. **As predicted.**
  **The whole log, read after the stop, holds no line at WARN or above.**
- **R0i:** `[Rpg] FIGHTWORLD sweep path=C:\Users\Neb91\IdeaProjects\minecraft-rpg-scaffold\run\world\dimensions\rpgfight
  folders=0`; `deleting` **0**, `orphan` **0**. **As predicted.**
- **R0j:** before his join, `PROFILE LOADED`, `HEALTH ARRIVAL`, `HEALTH SAVE`, `MANA ARRIVAL`, `MANA SAVE`: **0** each.
  **As predicted.**
- **R0k:** no parse check; the gate sent no command.

### LM1 — AS PREDICTED, EVERY CLAUSE

1. **`[11:30:11] [rpg-storage-io/INFO]: [Rpg] PROFILE LOADED player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 health=none`**,
   exactly one (log line 86, on the storage thread, one line after the `joined the game` line 85).
2. **`[11:30:11] [Rpg] HEALTH ARRIVAL player=BaronVonYeetus cause=join target=full max=350.000 net=0.000 result=350.000
   tick=23815`**, exactly one (line 91), after line 1.
3. **`[11:30:11] [Rpg] MANA ARRIVAL player=BaronVonYeetus cause=join target=60.000 max=100.000 net=0.000 result=60.000
   tick=23815`**, exactly one (line 92), the same tick as line 2, after it. **`net=0.000`.**
4. **`[11:30:11] [Rpg] HEALTH ARRIVAL RENDER player=BaronVonYeetus current=350.000 max=350.000 vanillaHealth=26.000
   vanillaMax=26.000 tick=23815`**, exactly one (line 93), the same tick, after line 3.
5. **Named absences, his join to his `/stop`:** no `cause=respawn`; no second `HEALTH ARRIVAL player=` or `MANA ARRIVAL
   player=` (one of each in the whole log); no `Failed to load profile`; **no `HEALTH SAVE` and no `MANA SAVE` line before
   `Stopping server`** (the whole log holds one of each, lines 102 and 103).
6. **`[11:31:05] [Rpg] HEALTH SAVE player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 state=live current=350.000 writes=350.000
   tick=24890`**, exactly one, after `Stopping server` (line 100).
7. **`[11:31:05] [Rpg] MANA SAVE player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 state=live current=100.000 writes=100.000
   tick=24890`**, exactly one (line 103), the same tick as line 6, right after it. **`current=` and `writes=` EQUAL.**
   - **ta = 23815, ts = 24890, so k = 1075. S EXECUTED** (`ResourcePool` as `RpgPlugin` resolves it for him, restored to
     60.0 at ta and read at ts): **`S=100.000`**, equal to the line. (Its control: the same program at k = 400 printed
     `S=80.000`.)
   - Both lines were written before `Saving players` (105) and `left the game` (107): read as `onDisable`'s
     `saveAllAndClear`, one of the two paths the gate named. That is an inference from the log's order, as LH1's was.
   - **WHAT IT DOES NOT SHOW:** k = 1075 is past the 800 ticks that fill him, so the reading shows the save, its
     agreement and the cap. It cannot tell k = 1075 from any k ≥ 800, which is the same weakness LH1's clause 5 had.
8. **His profile file after `/stop`: `"mana": 100.0` (equal to S) and `"health": 350.0`** (checklist 12).

### DATED NOTES, 2026-12-05

- **A, THE STOPPED CLAUSE, CHOICE 3 (the seat's ruling 1, given with the boot approval):** LM1 read V = 60 against
  M = 100. "Against his REAL max" stays UNREAD here: it is held by
  `ManaArrivalsTest.m1_aJoinRestoresTheSavedMana_againstHisRealMax_once`, and it rides the one `afterPass` condition that
  GATE-login-health read live at 350. `docs/PLAYTEST.md` carries it for Ben.
- **B, A `/STOP` BEFORE THE `/stop`:** the log holds `[11:31:03] BaronVonYeetus issued server command: /STOP` (line 97)
  two seconds before `/stop` (line 98). It wrote no line on the server: no reply in the log, no SAVE line, and nothing
  else between the two commands. The gate said he types `/stop` and nothing else. **Reported as read, not ruled.**
- **C, THE ORDER OF `joined the game` AND `PROFILE LOADED`:** the join line (85) precedes `PROFILE LOADED` (86) here;
  LH1's boot logged the opposite order. LM1 binds only that `HEALTH ARRIVAL` follows `PROFILE LOADED`, so this is
  reported, not a difference: the load runs on the storage thread and the join on the server thread, and their order in
  the log is not fixed by the code (READ: `ProfileService.onJoin` logs from `loading.thenAccept`).

**Status, appended 2026-12-05: PASS (the seat's ruling, R0 and LM1 every clause). MERGED: #446 `d6eb8dbe`, #447
`d3ddd9ed`, #448 `068374b1`, #449 `706e600a`, #450 `6fb27fc9`; master's tree `186a7518`. See *NOTES AFTER THE MERGE*
below.**

## NOTES AFTER THE MERGE OF #446 TO #450, 2026-12-05 (dated notes; appended; nothing above is edited)

### THE SEAT'S RULINGS ON THE READINGS, AS GIVEN

1. **R0: PASS. LM1: PASS, every clause. GATE-login-mana: PASS.** Ben's ruling of 2026-12-04 is built for a join; the
   respawn is held by its tests.
2. **The save clause read at the cap** (k = 1075, past the 800 ticks to refill). It witnesses the save, the two fields
   agreeing, and the cap, not k. As written it passes; its weakness stands in the record, as LH1's did. No re-run.
3. **Note A** (choice 3): as ruled. **Note B** (Ben's `/STOP` two seconds before `/stop`): it wrote and saved nothing by
   CC's reading, and no clause binds what he types beyond the stop itself; recorded only. **Note C** (`joined the game`
   before `PROFILE LOADED`): two threads, and no clause binds that order; recorded. **A future gate must not bind it.**
4. **UNREAD, as the gate lists, each held by its named test:** the respawn at full (mana and health), "against his real
   max", the cap when his max fell, first login, a quit while dead, the window's net, a selftest hold, the quit order.
5. (With the boot approval) Choice 3 on the STOPPED clause; #447, #448 and #449 accepted as diffed; ruling b (the net
   carried) accepted; the `SoulsWiringSignatureTest` change accepted on its own javadoc (S5); step 12's `health` key left;
   step 3's JVM ruling.

### THE MERGE RECORD

**Merge approved 2026-12-05:** Ben, in his own words, "good to merge"; the seat's merge approval of #446 to #450,
bottom-up, by `.claude/skills/merge-procedure`.

- The squash-subject check's control ran first, inside the repo. The empty, `(#N)`-only, `(NOT RUN)` and drive-path
  subjects each printed `STOP`. Outside the repo the title call failed into `STOP`. A real title and `/party …` passed.
- The ORIGINAL tips were recorded before the first squash: #446 `858b4b2e`, #447 `f5fe5fc7`, #448 `c88b924f`, #449
  `fbeca61d`, #450 `08bbd908`. Each PR's base was read: master for #446, and the PR below for every other.
- Each PR's checks were read on the head squashed (`--match-head-commit`): every one `build COMPLETED SUCCESS`.
- Each next PR was retargeted to master BEFORE its base was deleted, and read back `OPEN`.
- Each rebase was `--onto origin/master` from the ORIGINAL tip of the PR below it, and pushed with a lease on the
  original tip. Each rebased head's `push` and `pull_request` runs completed success. No CI run died during the merge;
  none was re-run.
- `delete_branch_on_merge` is `false`; every deletion was `git push origin --delete`, the wire read after.
- Each body was written by the Write tool and read back. Each `check-absorbed` verdict, with its control line, is in
  its PR's conversation.

| PR | squash | subject as read back | head squashed | its original tip | commits, patch ids, tree | CI on the head squashed (push, pull_request) |
|---|---|---|---|---|---|---|
| #446 | `d6eb8dbe` | Notes after the 26.3 merge: the seat's rulings, the merge record, the reply bursts read, open for Ben, owed, next (#446) | `858b4b2e` (not rebased) | `858b4b2e` | (one commit on master) tree `e1ec5870` | the runs of the seat's diff |
| #447 | `d3ddd9ed` | Login mana, core: the profile's mana field (M7) and ManaArrival (M1 to M4) (#447) | `2415af9d` | `f5fe5fc7` | 1 and 1, EQUAL, `bea89bd0` both | 47543625221, 47543632307 |
| #448 | `068374b1` | Login mana, paper: the restore, the saves and the lines (M3, M5, M6) (#448) | `248b3b06` | `c88b924f` | 1 and 1, EQUAL, `a899d7be` both | 47543904899, 47543913343 |
| #449 | `706e600a` | booting.md 5a: the console-parse fact re-read on the 26.3 server jar (SAME) (#449) | `a7ff0632` | `fbeca61d` | 1 and 1, EQUAL, `55baf4e3` both | 47544153559, 47544161808 |
| #450 | `6fb27fc9` | GATE-login-mana: LM1, his join and his stop, booted on 47d74b43, R0 PASS, LM1 PASS every clause (#450) | `967bea38` | `08bbd908` | 2 and 2, EQUAL, `186a7518` both | 47544369653, 47544376015 |

Each `check-absorbed`: `control: PASS -- known-present tree found at <squash>; the search is not blind` and `ABSORBED
at <squash>`, for the five squashes above.

**Master's head `6fb27fc9bb4bc0971381c3ccc408a5e14900674d`, tree `186a7518f1ff12773dff335e1e9de2d3067261f3`: EQUAL to the
tree the seat named.** `git ls-remote --heads origin` read `refs/heads/master` alone after.

**ONE FINDING IN THE SUBJECT CHECK (nothing was squashed under it).** #450's title, read back from the remote, is
`GATE-login-mana: LM1, his join and his stop (NOT RUN; one clause STOPPED for the seat)`. **The check PASSED it**: the
check's case matches the literal `(NOT RUN)` with its closing bracket, and this title has `(NOT RUN;`. The seat's
instruction (give #450's subject explicitly if its title says NOT RUN) was followed whatever the check said: the
explicit subject above went through the same check and was used. **Owed:** widen the case to any `NOT RUN` (for
example `*'NOT RUN'*`), with a control row of this shape, in the merge-procedure skill.

### OPEN FOR BEN

- **A respawn with both bars full:** die, respawn, and look at your mana and your health. Both should be at your whole
  maximum, including any Mana Bank. Unread by any gate (it needs a death); `docs/PLAYTEST.md` carries it.
- **A login above 100 mana with gear that raises your maximum:** wear Mana Bank armour (or a max-mana accessory), spend
  a little, log out, and log back in. You should arrive with what you left with, above 100 if you had it. This gate read
  only a maximum of 100 (choice 3).
- **And the items already open in GATE-paper-26.3's notes** (*OPEN FOR BEN*): the dragon's death with no podium; a
  podium or a fixed point; short-range particles; 26.3's attack-charge reset; the 60-tick window after entering a fight
  world; and the items those notes carry from GATE-login-health's. **Mana at a join and a respawn, which they listed, is
  CLOSED by this stack.**

### OWED TOOLING

- **A staged respawn that is not a wound**, so a gate can read `MANA ARRIVAL … cause=respawn target=full` and `HEALTH
  ARRIVAL … cause=respawn` live. It still needs the seat's ruling on whether a staged death is a wound under S-2
  (GATE-login-health's notes).
- **The subject check's `NOT RUN` case** (above).
- **And the list already owed** (GATE-paper-26.3's notes): J1, J2, a tick on the `SWING` line, the REPLY send tick;
  `itemId` reading an armour id; `probe_target` taking a radius; a cause on `MOBREMOVE`; a saved file read mid-run; his
  chat outside a run; a block-click driver; and the two-player gate.

### THE BACKUP

`C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-05-pre-login-mana` (`run\world` 194 files, `run\plugins\Rpg` 243
files), taken at this boot, is kept. Nothing in `run\` was restored from it: his profile was put back by step 12.

