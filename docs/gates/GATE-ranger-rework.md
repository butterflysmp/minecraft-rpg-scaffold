# GATE — THE RANGER REWORK, STEP 2: THE STORES, THE RELOAD, THE CROSSBOW STANDARD, THE TWO EXCEPTIONS (2026-12-05)

**Status: NOT RUN.** Written 2026-12-05 on `ranger/h-gate`, before any boot, from the seat's brief of 2026-12-05 (step 2,
T1 to T9) and its AMENDMENT of the same day (Ben's four rulings, N1 to N6). Editable until the seat approves its boot; FROZEN from that approval (`gate-rows.md`). The scenario is
`paper/src/main/resources/selftest/GATE-ranger-rework.yml`.

**Game mode: SURVIVAL**, every row (the pad's rule). **One player online. Typed alone.**

**The stack, each branch on the one before, on #453 (`docs/ranger-rework-reads`):**

| PR | branch | tier | rows here |
|---|---|---|---|
| #454 | `ranger/a-type-key` | FULL (1: `RpgListeners`) | RR1, RR4, CB2 (the store's two names) |
| #455 | `ranger/b-reload` | FULL (raised) | RR1 to RR4 |
| #456 | `ranger/c-bow-engine` | FULL (1: `core/**/combat`, `core/**/ability`) | DR1, DR2, DR3, DR5 (driven by #466) |
| #457 | `ranger/d-short-bows` | FULL (raised) | DR4, RH1 |
| #458 | `ranger/e-pull-models` | LIGHT | none; its line is in `docs/PLAYTEST.md` |
| #459 | `ranger/f-crossbow` | FULL (raised) | CB1, CB2; EX1, EX2 (the exceptions unchanged beside it) |
| #460 | `ranger/g-dead-and-playtest` | LIGHT | none (docs only) |
| — | N1, the Nexus always on | **STOPPED** (below): no PR | none |
| #462 | `ranger/n2-knockback` | LIGHT | none: knockback is UNREAD (below) |
| #463 | `ranger/n3-tooltip` | LIGHT | RR1 reads its Draw Time line |
| #464 | `ranger/n4-drag` | FULL (1: `core/**/combat`, `core/**/ability`) | DR1 to DR5 fly on it; the arc is `DragFlightTest`'s |
| #465 | `ranger/n5-models-only-where-n-differs` | LIGHT | none; `docs/PLAYTEST.md` |
| #466 | `ranger/n6-draw-driver` | FULL (1: `RpgListeners`) | DR1 to DR5 are driven by it; RH1 reads its line on the real path |
| #461 | `ranger/h-gate` | LIGHT | this file and its scenario, REBASED LAST onto #466 |

## STOPPED: N1, THE NEXUS ALWAYS ON (for the seat and Ben)

Ben, 2026-12-05: *"1. instead let's remove the ability to turn off the nexus menu"*. **STOPPED by the amendment's own
rule: a player with it off may keep an item in that slot, and turning it back on displaces it.** READ:

- **Where the choice lives:** `PlayerProfile.starEnabled` (the JSON field `starEnabled`; absent reads as ON). It is
  toggled in `SettingsMenu.setStar`. Off removes the star and clears the slot's lock, telling him *"<slot> is yours to
  use"*.
- **Its readers:**
  - `RpgListeners` on join and on respawn: they converge the star only when it is on.
  - `NexusSlots.lockedSlotOf`: no lock when off.
  - `NexusHealing`: no heal when off.
  - `NexusSlotPickerMenu`.
  - `QuiverWarning`: the chat warning when it is off.
  - `QuiverMirror.decide`: no mirror when it is off.
- **What he loses with it off today:** the star item and its slot's lock; the Nexus heal (a lost star re-minted); and
  the quiver mirror, so a loaded bow cannot start its draw with no arrow on him (F3). **What he gains:** one free
  inventory slot. The warning tells him the mirror is off.
- **What always-on would do:** converge the star into that slot at his next join or respawn. `NexusSlots.converge` hands
  the slot's occupant back through `MenuSafety.give`, which puts it in his inventory, or **drops it at his feet** if the
  inventory is full.
- **So RH1 reads F3 through the mirror with the star ON only.** With his star off, vanilla refuses the draw: RH1 reads
  no `BOWRELEASE` line, and that is F3's open miss, not a defect of the engine.

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

- T1's refusals: `RangerTypeTest` (14 rows), `RangerTypeContentTest`.
- T2's words: `StoreNameNoticeTest`; and RR4 and CB2 read two of them on a server.
- T3's `min(space, carried)` beyond the three staged supplies: `ReloadRulesTest`.
- T6's pull frames: `BowModelsTest`, plus a `docs/PLAYTEST.md` line. The client draws them, so no AUTO reading can.
- T8, "nothing else moves": the full suite, with the golden tooltips moving only where each PR's body says. No row.
- **N2's knockback:** no line carries a push, and every target here is NoAI (a frozen mob cannot be moved,
  `Scenario.Verb.PROBE_MOTION`). UNREAD; `RangerTypeContentTest.theBowAndTheCrossbowAuthorTheShortBowsKnockback`.
- **N4's arc:** `DragFlightTest` (our flight against vanilla's rule at 10, 20 and 40 ticks). No row reads a position.
- **The Plume's trail:** a particle, and no line is written for it. UNREAD by the instrument; the PLAYTEST line covers
  it, and DR5 reads the homing it rides.
- **His client's draw** (the arm, the zoom, the pull frames): RH1 witnesses that his own release reaches the engine, not
  what he saw.

## WHAT BEN TYPES, AND THE ONE ROW THAT ASKS FOR HIS HANDS

After "R0 passed", log in and type, alone: **`/rpg selftest ranger-rework`**. Stand still and watch until RH1.

**RH1 is the one exception to "a row asks nothing of his hands"**, a per-gate ruling from the seat's amendment of
2026-12-05 (as GATE-paper-26.3's LC1 was). The run gives him a loaded Short Bow and leaves no plain arrow in his storage,
by the run's own capture and restore. A gold line then tells him: *"Draw the Short Bow fully, hold it a second, and
release it once. Then stand still."* Draw it fully, release it once, and stand still; the row waits 200 ticks (10 s).
**Nothing is asked of him in chat (no ask in this gate).** Then type `/stop` when told the run ended.

**Keep the Nexus star ON for this run** (it is the shipped default). With it off, the draw cannot start (N1, STOPPED).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready"; **the seat's ruling on N1's STOP**
   (above).
2. **The heads:** `git ls-remote --heads origin` for the thirteen branches of this stack (A to G, N2 to N6, H), each EQUAL
   to what the seat diffed;
   CI green on each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing; `git rev-parse
   HEAD` equals `ranger/h-gate`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg`, to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`
   named for the boot's date and `-pre-ranger-rework`, with their file and copy counts. `run\logs\latest.log` copied to
   the scratchpad (R0e's reference), with its first line and its `[Rpg] Build:` line quoted.
5. The world's saved difficulty, time and weather; config `dev-pack-on-join: true`; no `run\rpgfight`.
6. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
7. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a). The feed file is the start mark. The deployed jar's mtime must
   be NEWER than the mark; then `latest.log`'s first-line time is read; all three are recorded before any other line.
8. R0 read, including R0k's parse check, with 0 players online; **"R0 PASSED" in its own message**; his first `joined the
   game` time reported beside it.
9. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` named and stopped first, then the feeder
   stopped and counted (step 9a). The run's `SELFTEST RUN CAPTURED` and `RESTORED` lines compared field by field.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

*(Copied from GATE-login-mana's R0 as it PASSED on the boot of `47d74b43`, 2026-12-05. R0d, R0e, R0f, R0j and R0k are this
gate's own.)*

- **R0a, THE SERVER:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing
  API version 26.3.build.273-stable)`. **Named absence:** no line naming `26.1.2`.
- **R0b, PACKETEVENTS:** `[packetevents] Loading server plugin packetevents v2.14.0`; **no line names `2.13.0`.**
- **R0c:** `[Rpg] Build: <sha>`, `ranger/h-gate`'s head, shortened; not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs\gates\GATE-ranger-rework-r0b.ps1` on the DEPLOYED jar:
  - **17 `PRESENT`, 0 `ABSENT`**: a marker for each of A to H and N2 to N6, and the two scenario rows;
  - **then 4 `ABSENT`, 0 `PRESENT`**: the Plume's `tap1:`, the Bow's `type: vanilla`, the Crossbow's `shot:`, and N5's
    deleted `items/bow/bow.json`;
  - **then 3 `PRESENT`** (controls: Ben's 37 and 14, the Plume's `charge_fan: true`);
  - **26 lines.**
  - EXECUTED OFFLINE 2026-12-05 on a jar packaged by `clean package` from this branch's tree before its commit: exactly
    that. **A first run without `clean` read N5's `bow.json` PRESENT**: `target/classes` kept the deleted file. The marker
    caught a stale build, and `dev-server.sh` builds with `clean package` (READ). Re-run on the deployed jar.
- **R0e, THE CONTENT COUNTS:** every `Loaded …` line compared WHOLE (timestamps stripped, sorted, `diff`) against the
  scratchpad copy of the previous boot's log (carried state 4).
  - **PREDICTED: no `Loaded` line moves.** No content file is added or removed in this stack: ten weapon files change and
    their count does not, and no visual, enchant or recipe file is added or removed.
  - The three Plume tap visuals stay loaded with no user (T9, the account's STEP 2 section).
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 751 scenarios across 82 gates […]`. 737 across
  81 before it, plus this gate's 14 rows; EXECUTED in `SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`, which
  reads 751.
- **R0g, THE PHAGE SELF-CHECK:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3
  readFor=V_26_3`, at INFO. **Named absence:** no line beginning `UNVERIFIED Phage swell packet`.
- **R0h, NAMED ABSENCES, read before his join, on this boot's log:**
  - **0** lines from our plugin at WARN or above (`WARN]: [Rpg]`, `ERROR]: [Rpg]`, `SEVERE`);
  - **0** stack traces naming our package;
  - **0** lines containing `legacy` or `unsupported` (any case) that name `Rpg` or `rpg-0.1.0`, R0f's own line excluded;
  - **0** each of `Refusing`, `Skipping` (a malformed weapon file, e.g. a Ranger weapon refused by T1, is a `Skipping
    malformed weapon` line).
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `PROFILE LOADED` lines.
- **R0k, THE PARSE CHECK** (booting.md step 5a): each command below, fed to the console as `execute if entity @s run
  <command>`, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, **and one CONTROL row that must fail:** `execute
  if entity @s run kill @e[type=minecraft:item,x=~-1]` (the selector form that failed on 2026-11-28). **PREDICTED:** both
  `[Server]` lines, the control's parse error, and no other reply between them. The commands, the 45 distinct ones the
  scenario sends (`grep` of its `cmd:` lines, sorted):
  - Positioning and world: `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`; `tp @s ~ ~ ~ -90 0`; `time set
    18000`; `gamerule spawn_mobs false`; `gamerule spawn_phantoms false`.
  - Items: `give @s minecraft:arrow 16`; `give @s minecraft:arrow 25`; `give @s minecraft:arrow 3`; `give @s
    minecraft:arrow 5`; `give @s minecraft:arrow 8`; `give @s
    minecraft:cobblestone 5`.
  - Equipment: `item replace entity @s armor.chest from entity @s weapon.mainhand`; `item replace entity @s armor.<chest|
    feet|head|legs> with minecraft:air` (4); `item replace entity @s weapon.mainhand with minecraft:air`; `item replace
    entity @s weapon.offhand from entity @s weapon.mainhand`; `item replace entity @s weapon.offhand with minecraft:air`.
  - Clearing mobs: `kill @e[tag=selftest,distance=..64]`; `kill @e[type=minecraft:<creeper|skeleton|spider|zombie>,
    distance=..64,tag=!selftest]` (4).
  - The summons: the same zombie, `{NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Tags:[<tag>,"selftest"],attributes:
    [{id:"minecraft:max_health",base:300.0}],Health:300.0f}`, at `~8 ~ ~0` tag `"d"`, `~5 ~ ~0` tag `"t"`, `~20 ~ ~2` tag
    `"p"` (3, each parsed WHOLE as sent).
  - Ours: `rpg critchance -1`; `rpg enchant active 0 0`; `rpg enchant candidate 0 soul_bank`; `rpg enchant clear`; `rpg
    enchant level 0 0 3`; `rpg gearscore set 100`; `rpg give <bow|breacher|crossbow|dragons_plume|iron_chestplate|
    revenant_repeater|short_bow>` (7); `rpg heal 1000000`; `rpg playerxp set @s 1 levels`; `rpg souls`; `rpg souls set 5`; `rpg stats`.
- **If R0 fails, STOP. No other reading is readable.**

## THE PAD, THE COORDINATES, SAFETY

- The setup stands on the pad and preflights `-2 -12 24 12`: whole blocks from his block, east from −2 to 24, south from
  −12 to 12 (widened from 12 for DR5's zombie). The pad itself runs −2 to 45 east and −13 to 13 south
  (READ, `SelfTestPadShape` X1, X2, Z1, Z2).

  | what | where (from his stand, facing east, yaw −90) | inside the preflighted box and the pad interior |
  |---|---|---|
  | his stand, every row | (0, 0) | yes |
  | EX1's zombie `d` | (8, 0) | yes |
  | DR1 to DR4's zombie `t` (one per row, summoned at its step) | (5, 0) | yes |
  | DR5's zombie `p` | (20, 2) | yes |
  | every shot (Crossbow, Revenant, the bows, the Plume's five) | fired along his look; no reach of ours ACTS by radius | stated, not a reach |

- **Every mob is NoAI**: EX1 and DR1 to DR5 each summon their own. **Night** (`time set 18000`): no NoAI zombie burns.
- **SAFETY (S-1 to S-3): no row deals Ben damage.** No mob attacks or shoots; no command wounds him. There is no SAFETY sum.
- **Every press starts from a cleared cooldown:** `clear_state` opens every row. CB1's second press is, by design, 4 ticks
  into its first's interval of 20. A bow's draw binding has no cooldown, so DR4's two releases need none.

## THE ROWS

Lines are read by NAMED FIELDS. A `HELD` line's lore is read by the store's own entry. Each `ITEMS` line is read by
`count=` and `gear=`. The RELOAD trace line is `ReloadTime.line`'s, under `trace: on`: `RELOAD player=<him> weapon=<id> authored=<a> resolved=<r> start=<t> completesAt=<t+r>` (READ); each row's `resolved=` equals its `authored=` (no Deft Hands, no reload stat on the pad).

### RR1 — THE PREDICTION

The three `HELD` lines' store entries: **`"Quiver: 0/8" [gray]`** (bow), **`"Quiver: 0/8" [gray]`** (short_bow), **`"Magazine: 0/5" [gray]`** (crossbow). And N3's line in the same three HELD lines: **`"Draw Time: " [gray]` then `"1.0s" [red]`** on the Bow, **`"0.6s"`** on the Short Bow, and **no `Draw Time` entry** on the Crossbow (`golden-lore.txt`, `StoreWordsTest`). A freshly given weapon's store is EMPTY, under its type's word.

*Source:* B's `QuiverItems.MINT_ROUNDS` (`ReloadRulesTest`); A's `WeaponDefinition.storeName` (`RangerTypeTest`). Shape: GATE-breacher-rework RW1's `dump: held`

### RR2 — THE PREDICTION

`Gave 16 [Arrow]`; **`ITEMS material=arrow count=16 gear=0`**; `DRIVE reload held=bow`; **ONE `RELOAD` line** (authored 60, resolved 60); 2 ticks later **`ITEMS material=arrow count=8 gear=0`** (taken AT THE START, F10 (a)); after 70 ticks, the store entry **`"Quiver: 8/8"`**.

*Source:* `ReloadRulesTest` (min(8, 16) = 8); shape: GATE-vanilla-bows VM5 (`probe_items`, `reload`)

### RR3 — THE PREDICTION

`Gave 3 [Arrow]`; **`ITEMS material=arrow count=3 gear=0`**; ONE `RELOAD` line; **`ITEMS material=arrow count=0 gear=0`**; after 70 ticks **`"Quiver: 3/8"`**.

*Source:* `ReloadRulesTest` (min(8, 3) = 3)

### RR4 — THE PREDICTION

**`ITEMS material=arrow count=0 gear=0`**; `DRIVE reload held=bow`; **`REPLY actionbar "You have no arrows -- plain Arrows load a quiver." [gray]` EXACTLY ONCE**; **no `RELOAD` line**; `ITEMS … count=0`; **`"Quiver: 0/8"`**.

*Source:* `StoreNameNoticeTest`; shape: GATE-breacher-rework's no-ammo row (`REPLY actionbar …`, "no `RELOAD` line")

### CB1 — THE PREDICTION

ONE `RELOAD` line (authored 40); after 50 ticks **`"Magazine: 5/5"`**. Then `rpg stats`: a REPLY whose label reads **`Magazine Size`** with the value **`5`** (N3: the stats sheet, `StatsSheet` READ; the label is padded to its column), and **no reply line labelled `Quiver`**. The three presses: **EXACTLY TWO `COOLDOWN start player=<him> key=crossbow/right_click base=20 reduction=0 ticks=20 kind=weapon tick=<t>`** in the row, the second's `tick=` **26 more** than the first's (the 4 + 2 + 20 waits between the first and third presses; a step's own tick adds none, READ: `SelfTestRun`'s javadoc, "a `wait: n` step ends this pass", and every other step runs inside the pass). The dumps: **`"Magazine: 4/5"`** after the first two presses (the second refused), **`"Magazine: 3/5"`** after the third. **Named absences:** no `REPLY` beginning `On cooldown for` (READ, `RpgListeners.onRightClick`: the Crossbow's shot is a basic attack, so `firesABasicAttack` returns before the cooldown arm, as GATE-revenant-repeater RR2 READ for its press); no PLAYERHIT (no target).

*Source:* T7; the `COOLDOWN start` form as GATE-revenant-repeater RR3 READ it on `32238adb`

### CB2 — THE PREDICTION

**`REPLY actionbar "Your magazine is empty -- left-click to reload." [gray]` EXACTLY ONCE**; **no `COOLDOWN start … key=crossbow/right_click`**; **`"Magazine: 0/5"`**.

*Source:* T7, T2 (`StoreNameNoticeTest`); shape: GATE-breacher-rework BR6R2 (`REPLY actionbar "Your quiver is empty …"`, as it read before T2)

### EX1 — THE PREDICTION

Its staging lines as GATE-revenant-repeater RR2's; **`… current=5 max=30 harvesting=1 …`**; **`PROBE tag=d … zombie customHP=1500.000/1500.000 … d=8.000`**; **ONE `COOLDOWN start player=<him> key=revenant_repeater/right_click base=16 reduction=0 ticks=16 kind=weapon tick=<t>`**; **ONE `PLAYERHIT … target=<d> zombie element=undead sent=38.000 crit=false triggerScore=100`**; after it **`… current=4 …`**; `d` **`1462.000/1500.000`**.

*Source:* GATE-revenant-repeater RR3, its predictions as they PASSED on `32238adb`; nothing in this stack touches the soul cost (T8)

### EX2 — THE PREDICTION

`Gave 5 [Cobblestone]`; **`ITEMS material=cobblestone count=5 gear=0`**; ONE `RELOAD` line (authored 60); **`ITEMS material=cobblestone count=3 gear=0`**; after 70 ticks **`"Magazine: 2/2"`**.

*Source:* F9 (c); GATE-breacher-rework's reload row (`ITEMS material=cobblestone …`); T2's word


### DR1 — THE BOW AT FULL DRAW, DRIVEN (T4, N6)

Staged: `Gave 8 [Arrow]`, one `RELOAD` line (authored 60), the zombie `t` at (5, 0); `aim: t`.

Predicted:
- **`DRIVE release weapon=bow ticks=20`**.
- **`BOWRELEASE player=<him> weapon=bow ticks=20 draw=20 result=shot force=1.000 arrows=1`**.
- **ONE `PLAYERHIT caster=<him> source=bow/draw target=<t> zombie element=kinetic sent=14.000 crit=false
  triggerScore=100`**.
- The dump: **`"Quiver: 7/8"`**, and **`"Draw Time: 1.0s"`** in its lore (N3).

*Source:* `BowReleaseLineTest` (the line, whole) and `BowForceTest` (force 1.0 at 20). The sum is below. Shape:
GATE-revenant-repeater RR3's `PLAYERHIT` and `COOLDOWN` form.

### DR2 — THE BOW AT HALF ITS DRAW (T4: damage AND speed × force)

Staged as DR1, its own zombie; `release: 10`.

Predicted:
- **`DRIVE release weapon=bow ticks=10`**.
- **`BOWRELEASE … ticks=10 draw=20 result=shot force=0.417 arrows=1`**.
- **ONE `PLAYERHIT … source=bow/draw target=<t> zombie element=kinetic sent=5.833 crit=false triggerScore=100`**.
- **`"Quiver: 7/8"`**.

*Source:* `BowReleaseLineTest`; `BowEngineFanTest` (damage × force, end to end). 5.833 is EXECUTED (jshell): 14 ×
`(double) 0.41666666f`, as `%.3f`. The speed, 3.0 × 0.417 = 1.25 a tick, has no line; `BowEngineFanTest` holds it.

### DR3 — BELOW THE THRESHOLD: NOTHING (T4)

Staged as DR1, its own zombie; `release: 2`.

Predicted:
- **`DRIVE release weapon=bow ticks=2`**.
- **`BOWRELEASE … ticks=2 draw=20 result=below_threshold force=0.070 arrows=0`**.
- **Named absences:** no `PLAYERHIT` in the row; no `REPLY actionbar` (the threshold is silent, READ: `PlumeDraw.fire`
  answers only `NO_ROUNDS`).
- **`"Quiver: 8/8"`**: no round spent.

*Source:* `DrawReleaseTest.belowTheThresholdNothingFiresAndNothingIsSaid`; `BowForceTest` (0.07 at 2 of 20).

### DR4 — THE SHORT BOW AT ITS OWN N (12) AND AT N/2 (6) (F6)

Staged: a Short Bow loaded to 8 and its zombie `t` at (5, 0).

Predicted:
- **`DRIVE release weapon=short_bow ticks=12`**, then **`BOWRELEASE … weapon=short_bow ticks=12 draw=12 result=shot
  force=1.000 arrows=1`**, then **ONE `PLAYERHIT … source=short_bow/draw … element=kinetic sent=16.000 …`**.
- **`DRIVE release weapon=short_bow ticks=6`**, then **`BOWRELEASE … ticks=6 draw=12 result=shot force=0.417
  arrows=1`**, then **ONE `PLAYERHIT … sent=6.667 …`**.
- The dump: **`"Quiver: 6/8"`** and **`"Draw Time: 0.6s"`**.

*Source:* `BowReleaseLineTest`; `BowForceTest` (12 → 1.0, 6 → 0.41666666 at N = 12). 6.667 is EXECUTED: 16 ×
`(double) 0.41666666f`.

### DR5 — THE PLUME'S CHARGE AND HOMING THROUGH THE ENGINE (F5)

Staged: a Plume loaded to 25, facing EAST, its zombie `p` at (20, 2), off its line.

Predicted:
- **`DRIVE release weapon=dragons_plume ticks=52`**.
- **`BOWRELEASE … weapon=dragons_plume ticks=52 draw=20 result=shot force=1.000 arrows=5`**.
- The dump: **`"Quiver: 20/25"`**: five rounds, one release.
- **At least ONE `PLAYERHIT … source=dragons_plume/draw target=<p> zombie element=void sent=34.000 …`**: the homing
  witness. A straight arrow down his look passes 2 blocks wide of it.
- **Named absence:** no `[plume]` WARN line (the tracker's disagreement).

This row's binding clauses are the `BOWRELEASE` line, the rounds, and **one or more hits against zero**. The count of
hits (1 to 5) is READ and reported, not predicted: it depends on which fanned arrows the homing reaches.

*Source:* `DrawReleaseTest.thePlumesChargeFansPastFullDrawAndIsCappedByTheStore`. Shape: GATE-plume-vanilla-body's
single-damage row (9 of 9 PASS), the same weapon's `sent=` read by its `PLAYERHIT`.

### RH1 — HIS OWN DRAW AND RELEASE OF THE SHORT BOW, WITH NO ARROW IN HIS STORAGE (the real path; F3 through the mirror)

Staged:
- `Gave 8 [Arrow]`, one `RELOAD` line, then **`ITEMS material=arrow count=<c> gear=<g>`** and **`NEXUS slot=<i>
  material=arrow amount=8`**. With the star on, the mirror shows the 8 rounds.
- **`c` is predicted to equal `g`:** every arrow counted is the Nexus mirror, none a plain arrow of his.
- `TELL Draw the Short Bow fully, hold it a second, and release it once. Then stand still.`; the 200-tick wait.

Predicted, in the wait:
- **EXACTLY ONE `BOWRELEASE player=<him> weapon=short_bow ticks=<h> draw=12 result=shot force=<f> arrows=1`**: the ticks
  he held are LOGGED (`ticks=`).
- **`force=1.000` if `h` ≥ 12.** Below 12 the force is the curve's, and the clause reads what the line says.
- **No `DRIVE release` line:** this release is his, through `PlayerStopUsingItemEvent`, not the driver.
- The dump: **`"Quiver: 7/8"`**: one round spent.

This row witnesses at once:
- the real event path (`onStopUsingItem` → `releaseBow` → the engine);
- F3: a loaded bow drew with no plain arrow on him, through the mirror.

**The star-off case is N1's STOP**, not this row's.

*Source:* N6's `BowReleaseRouteTest` (the handler's ticks unchanged); `BowReleaseLineTest`.

**DR1 to DR5's damage, every term named** (`gate-rows.md`):

```
sent = hitBase x chargeScale x critMultiplier
hitBase = (amount x 100/100) x 1.0 + 0 + 0
```

- `amount`: 14 (Bow), 16 (Short Bow), 34 (Plume);
- score 100 (`rpg gearscore set 100`);
- enchant multiplier 1.0 (`rpg enchant clear`);
- class bonus 0;
- level bonus 0 (level 1, the setup's);
- chargeScale is the FORCE (1.0, or `(double) 0.41666666f` at half draw);
- crit 1.0 (`rpg critchance -1`).

**EX1's damage, every term named** (`gate-rows.md`):

```
sent = hitBase x chargeScale x critMultiplier
     = ((38 x 100/100) x 1.0 + 0 + 0) x 1.0 x 1.0 = 38
```

- score 100 (`rpg gearscore set 100`);
- enchant multiplier 1.0 (`rpg enchant clear`; no damage enchant active);
- class bonus 0 (the ranger class grants none on this pad);
- level bonus 0 (level 1, staged);
- charge 1.0 (a right-click shot);
- crit 1.0 (`rpg critchance -1`).

It is RR3's sum as it read, `sent=38.000`.

**What each row reads if the rule it checks is deleted:**
- RR1 reads `8/8` and `5/5` (the old full mint) and `Quiver: 0/5` (the old word).
- RR2 and RR3 read `16` and `3` untaken, or the full 8.
- RR4 and CB2 read another sentence.
- CB1 reads three `COOLDOWN start` and `2/5` (no interval).
- EX1 reads `current=5`.
- EX2 reads `arrow` taken, or none.
- None reads "the same".

## FOR THE SEAT, NOT A ROW

- **N1's STOP** (above): the one choice this gate needs before its boot. RH1 is written for the star ON.
- **The Plume's drag (N4) is STOPPED**: its reach is Ben's R11. DR5 flies the Plume without drag.
- **RH1 is the gate's one real-hands row**, by the amendment's per-gate ruling. Its prediction is conditional on the ticks
  he held, which the row LOGS (`force=1.000` at 12 or more).
- **DR5 binds "one or more hits against zero"**: the count of hits is read, not predicted.
- **The empty mint (B) moves every row that gives a store weapon here**, which is why RR2, RR3, CB1, EX2 and every DR row reload first.
  Frozen gates that gave a quiver weapon and fired at once (`GATE-vanilla-bows`, `GATE-breacher-rework`, the Boltor's)
  would read differently if re-run. They are frozen and are not re-run; noted so that no one reads a future re-run as a
  regression.

## THE BOOT OF `cad9f5cb`, 2026-12-05 (dated readings; appended; nothing above this heading was edited)

**Status, appended: READ on `cad9f5cb`, 2026-12-05.** Every row ran. Every clause reads as predicted, except **three
that differ**, quoted below for the seat to rule: R0k's bracket position, RR3's first `ITEMS` count, and RH1's `count`
against `gear`. No clause is ruled here.

### THE CHECKLIST, TICKED (`booting.md`)

- **1.** The seat's approval from origin, 2026-12-05 (the heads below). **Ben's own word, in CC's context: "ready"**, then
  "ok" to the "booting now" message.
- **2.** `git ls-remote --heads origin`: all seventeen heads EQUAL to the seat's table (`ranger/h-gate`
  `cad9f5cb4c819d57b2b64aa172a0c4a9be0f9544`). CI read by each head's commit: **push AND pull_request success on every PR
  head.** `master` (`6fb27fc9`) has a push run only (success); it is no PR's head, so it has no pull_request run.
  `git status --porcelain` printed nothing, and `git rev-parse HEAD` equals the wire.
- **2a.** `check-crlf.sh`: `control: PASS -- MIXED flagged, CRLF and LF both passed; …`; `swept 2342 files … 0 MIXED`;
  `CLEAN -- no file in the sweep is mixed.`
- **3.** `java.exe` count 0. The backup is a NEW folder, `rpg-run-backups\2026-12-05-pre-ranger-rework`: world 194/194
  files, `plugins\Rpg` 243/243. The previous `latest.log` (first line `[11:10:13]`, `[Rpg] Build: 47d74b43`) was copied to
  the scratchpad. Config `dev-pack-on-join: true`; no `run\rpgfight`.
- **4.** "BOOTING NOW" was sent in its own message, with the warning to Ben. The boot started only after his "ok".
- **5.** The start mark (the feed file) `15:56:24.64`; the deployed jar `15:57:37.91` (NEWER); `latest.log`'s first line
  `[15:57:38]`; `Done (7.117s)` at `15:57:45`.
- **6, 7.** R0 below, read 15:58:13–15:58:35 with 0 players online. "R0 PASSED" was sent in its own message.
- **8.** His first `joined the game`: **15:59:16**, after every R0 line.
- **9.** After his `/stop`: the run's `FINISHED`, `RESTORED`, `PAD tickets released=12 cause=end`, and the server's
  halt lines; `java.exe` 0.
- **9a.** CC started no `tail` of its own. Console feeders before the kill: **1**; after: **0**.

### R0 — AS PREDICTED

- R0a `Paper version 26.3-273-main@f9a9898 …`; 0 lines naming `26.1.2`.
- R0b `packetevents v2.14.0`; 0 lines naming `2.13.0`.
- R0c `[Rpg] Build: cad9f5cb` (1 line).
- **R0d, on the deployed jar:** 17 PRESENT, then 4 ABSENT, then 3 PRESENT; 26 lines.
- R0e: the 7 `Loaded` lines against the previous boot's, `diff` silent.
- R0f `751 scenarios across 82 gates` (1 line).
- R0g `Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO.
- R0h: WARN or ERROR from `[Rpg]` 0, `SEVERE` 0, our traces 0, legacy or unsupported 0, `Refusing` 0, `Skipping` 0.
- R0i `FIGHTWORLD sweep … rpgfight folders=0`, no deleting, no orphan.
- R0j `PROFILE LOADED` 0.
- **R0k:** both `[Server] PARSECHECK` lines; the control's `Expected double` (`…ft:item,x=~-1]<--[HERE]`); and **exactly one
  parse reply in the whole log after `Done`, the control's**, so all 45 commands parsed.
- **R0k DIFFERS in position, quoted:** the control's reply was logged BEFORE `PARSECHECK BEGIN`, not between the
  brackets: `[15:58:13] System chat: Expected double` then `[15:58:13] [Server] PARSECHECK BEGIN` then `PARSECHECK END`.
  The brackets did not bound the replies, so CC counted every reply after `Done`.

### THE ROWS

- **RR1 — AS PREDICTED.** `"Quiver: 0/8"` (Bow), `"Quiver: 0/8"` (Short Bow), `"Magazine: 0/5"` (Crossbow);
  `"Draw Time: 1.0s"` on the Bow, `"0.6s"` on the Short Bow; no Draw Time entry on the Crossbow.
- **RR2 — AS PREDICTED.** `ITEMS material=arrow count=16 gear=0`; ONE `RELOAD … weapon=bow authored=60 resolved=60`;
  `ITEMS … count=8 gear=0`; `"Quiver: 8/8"`.
- **RR3 — ONE CLAUSE DIFFERS.**
  - Predicted: the first read `ITEMS material=arrow count=3 gear=0`.
  - Read: **`ITEMS material=arrow count=11 gear=0 slots=[1:3, 8:8]`**.
  - Slot 8 is the Nexus slot, still mirroring RR2's bow at 8 rounds.
  - The rest as predicted: ONE `RELOAD … authored=60 resolved=60`; `ITEMS … count=0 gear=0 slots=[]`; `"Quiver: 3/8"`.
- **RR4 — AS PREDICTED.** `ITEMS … count=0`; `REPLY actionbar "You have no arrows -- plain Arrows load a quiver."
  [gray]` exactly once; no `RELOAD` line; `ITEMS … count=0`; `"Quiver: 0/8"`.
- **CB1 — AS PREDICTED.**
  - ONE `RELOAD … weapon=crossbow authored=40 resolved=40`; `"Magazine: 5/5"`.
  - `rpg stats` replied `"⚔ Magazine Size5" [gold, gray, gold]`, with no reply labelled `Quiver`.
  - EXACTLY TWO `COOLDOWN start … key=crossbow/right_click base=20 reduction=0 ticks=20 kind=weapon`, at
    `tick=2252` and `tick=2278` (26 apart).
  - `"Magazine: 4/5"`, then `"Magazine: 3/5"`.
  - No `On cooldown for` reply; no PLAYERHIT.
- **CB2 — AS PREDICTED.** `REPLY actionbar "Your magazine is empty -- left-click to reload." [gray]` exactly once; no
  `COOLDOWN start … crossbow/right_click`; `"Magazine: 0/5"`.
- **EX1 — AS PREDICTED.**
  - `SOULS … current=5 max=30 harvesting=1`; `PROBE tag=d … customHP=1500.000/1500.000 … d=8.000`.
  - ONE `COOLDOWN start … key=revenant_repeater/right_click base=16 reduction=0 ticks=16 kind=weapon`.
  - ONE `PLAYERHIT … source=revenant_repeater/right_click … element=undead sent=38.000 crit=false triggerScore=100`.
  - `current=4`; `d` `1462.000/1500.000`.
- **EX2 — AS PREDICTED.** `ITEMS material=cobblestone count=5 gear=0`; ONE `RELOAD … weapon=breacher authored=60
  resolved=60`; `ITEMS … count=3`; `"Magazine: 2/2"`.
- **DR1 — AS PREDICTED.** `DRIVE release weapon=bow ticks=20`; `BOWRELEASE … weapon=bow ticks=20 draw=20 result=shot
  force=1.000 arrows=1`; ONE `PLAYERHIT … source=bow/draw … element=kinetic sent=14.000 crit=false triggerScore=100`;
  `"Quiver: 7/8"`, `"Draw Time: 1.0s"`.
- **DR2 — AS PREDICTED.** `DRIVE release weapon=bow ticks=10`; `BOWRELEASE … ticks=10 draw=20 result=shot force=0.417
  arrows=1`; ONE `PLAYERHIT … sent=5.833`; `"Quiver: 7/8"`.
- **DR3 — AS PREDICTED.** `DRIVE release weapon=bow ticks=2`; `BOWRELEASE … ticks=2 draw=20 result=below_threshold
  force=0.070 arrows=0`; no PLAYERHIT; no notice; `"Quiver: 8/8"`.
- **DR4 — AS PREDICTED.**
  - `DRIVE release weapon=short_bow ticks=12`; `BOWRELEASE … ticks=12 draw=12 result=shot force=1.000 arrows=1`;
    `PLAYERHIT … sent=16.000`.
  - `DRIVE release weapon=short_bow ticks=6`; `BOWRELEASE … ticks=6 draw=12 result=shot force=0.417 arrows=1`;
    `PLAYERHIT … sent=6.667`.
  - `"Quiver: 6/8"`, `"Draw Time: 0.6s"`.
- **DR5 — AS PREDICTED.** `DRIVE release weapon=dragons_plume ticks=52`; `BOWRELEASE … ticks=52 draw=20 result=shot
  force=1.000 arrows=5`; `"Quiver: 20/25"`; no `[plume]` line. **REPORTED: 5 PLAYERHIT**, every one `source=dragons_plume/draw
  … element=void sent=34.000 crit=false triggerScore=100` on the off-line zombie.
- **RH1 — ONE CLAUSE DIFFERS; THE REST AS PREDICTED.**
  - ONE `RELOAD … weapon=short_bow authored=60 resolved=60`; `NEXUS slot=8 material=arrow amount=8`.
  - Predicted: `count` equal to `gear`. Read: **`ITEMS material=arrow count=8 gear=0 slots=[8:8]`**. The 8 are the
    mirror in the Nexus slot (slot 8), and `probe_items` does not count the mirror as gear.
  - The gold `TELL` at `16:00:26`.
  - EXACTLY ONE `BOWRELEASE player=BaronVonYeetus weapon=short_bow ticks=63 draw=12 result=shot force=1.000 arrows=1`,
    at `16:00:35`. **REPORTED: Ben held 63 ticks.**
  - No `DRIVE release` line; `"Quiver: 7/8"`.
  - His own release reached the engine with no plain arrow on him, through the mirror, with the star ON.

### EVERY LINE AT WARN OR ABOVE

**0** in the whole log (`/WARN]`, `/ERROR]`, `SEVERE`): before the run, in the run, and in his play after `RUN
FINISHED` until his `/stop`. From our plugin: 0.

### THE RESTORE AND THE FILE COMPARISON

- `SELFTEST RUN CAPTURED` against `RESTORED`: `builds=` EQUAL, `souls=0` and `0`, `time=1000` and `1000`, `weather=thunder`
  and `thunder`, `vanilla_total=6188` and `6188`, `discoveries=9` and `9`, `accessories=[-,-,-,-]` both. No `NOT-RESTORED`
  line.
- His profile file against the backup's copy (`diff`, which writes nothing): two differences.
  - `lastSeenEpochMillis` (every save writes it).
  - An ADDED `"mana": 100.0`. The login-mana save (#446 to #450, merged) writes his live mana at the stop, and the
    backup held no `mana` key.
  - Every other field is EQUAL.

### DATED NOTES, 2026-12-05

- **The seat's ruling 4, recorded:** CC amended its own N6 commit after first pushing it, to add the `BOWRELEASE` line
  the gate reads. It was lease-pushed, `17c401ad` → `5c0c2270`. It was CC's own unreviewed branch; the seat accepted it.
- **The seat's ruling 1:** this boot ran with the star ON, as RH1 is written. The star-off case is UNREAD and OPEN.

## NOTES AFTER THE MERGE OF #451 TO #466, 2026-12-05 (dated notes; appended; nothing above is edited)

### THE SEAT'S RULINGS ON THE READINGS, AS GIVEN

**GATE-ranger-rework: PASS** (the seat, 2026-12-05).

1. **R0: PASS.** R0k's position (the control's error logged BEFORE `PARSECHECK BEGIN`) was a WRONG PREDICTION, and the
   game was right.
   - **Source, a READ:** the log's own three lines as quoted, and GATE-paper-26.3's readings of 2026-12-05, which
     recorded the same order on 26.3 and on 26.1.2.
   - What the clause holds still holds: the control failed to parse, and exactly one parse error follows `Done`.
   - The seat approved a clause that contradicted a recorded reading, which is the seat's error. **A future gate binds
     the count, not the position.**
2. **RR3's first ITEMS count** (predicted 3, read 11 with `slots=[1:3, 8:8]`): A WRONG PREDICTION.
   - The probe counts the Nexus slot, which `clear_inventory` does not clear.
   - **Source:** the line's own `slots=` field, RR2's end state (8/8), and READ (b) and (c) below.
   - The rule the row holds read true: his 3 plain arrows were taken, the count was 0 after, and the quiver read 3/8.
   - **RR3: PASS.**
3. **RH1's "count equal to gear"** (read `count=8 gear=0 slots=[8:8]`): A WRONG PREDICTION about the probe.
   - **Source:** READ (c).
   - What the clause holds still holds: the only arrows on him were in the Nexus slot, and no plain arrow was in his
     storage.
   - **RH1: PASS. REPORTED: 63 ticks held.**
4. **RR1, RR2, RR4, CB1, CB2, EX1, EX2, DR1 to DR5: PASS**, every clause. **DR5 REPORTED: 5 hits of 5, 34.000 each.**
5. His profile's added `"mana": 100.0` is the merged login-mana save working; it is left.

### READ (a) TO (c), ON `ranger/h-gate` AT `9d14b7bc`: ACCEPTED BY THE SEAT AS CLEARING THE MERGE

**(a) A mirror arrow can never be loaded, counted, fired, dropped, moved or picked up as a real arrow.**
- **Reload:** `QuiverAmmo.cells` tags every arrow cell with `CraftMatrixScreen.neverAnIngredient(item, keys)`
  (`gear || NexusItems.isNexus(item, keys)`), and `QuiverAmmo.sources` skips a tagged cell (`if (cell.gear())
  continue;`). `QuiverAmmo.consume` re-checks at the debit (`if (… NexusItems.isNexus(stack, keys)) continue;`).
- **Fired:** every bow is draw-managed. `releaseBow` → `PlumeDraw.onRelease` clears the active item before vanilla's
  `releaseUsing` can take ammunition, and our shot is our projectile. A vanilla shot that does take the mirror meets
  `RpgListeners.onMirrorShot` → `MirrorShot.of`: `CANCEL` when unpaid, `NO_PICKUP` (`PickupStatus.DISALLOWED`) when a
  quiver round paid.
- **Moved or dropped:** the slot is locked (`onNexusClick`, `onNexusDrag`). `onNexusDrop`, `onNexusSwapHand`,
  `onNexusGiveToEntity` and `onNexusArmorStand` each cancel. On death, `onPlayerDeath` sets `setKeepInventory(true)`
  and `getDrops().clear()`.
- **Marking:** the mirror is the Nexus item, tagged by its PDC key (`NexusItems.isNexus`). Every guard keys on the tag,
  never on the material.

**(b) When the mirror is rewritten, and what leaves it stale.**
- `NexusMirror.redraw` runs at:
  - `onJoin` and `onPlayerRespawn`;
  - `onHeldItemChange` (`PlayerItemHeldEvent`);
  - `SettingsMenu.setStar`;
  - `Quivers.spendRounds`, `spendRoundOnShot`, `beginReload` and `finishReload`;
  - `onMirrorShot` and `VanillaShots.onShot`;
  - the stats bar's beat (`RpgPlugin`'s `statsBar.bindBeat`, every 10 ticks per the step-1 account).
- **Stale:** the main-hand item changes with no `PlayerItemHeldEvent` (a different bow put into the slot already
  selected, or a bow removed). The mirror then keeps the old count until the next beat.
- `clear_inventory` leaves the Nexus slot alone.

**(c) Why the mirror reads `gear=0`.** `probe_items` counts as gear only `CraftMatrixScreen.isGear`: a weapon,
shield, armour, tool or accessory id. The Nexus is none of those.

### FINDING, OWED TO THE NEXT STACK

- **The Nexus mirror can show a bow's rounds after that bow is no longer the one held**, until the next stats-bar beat
  (READ (b)). Owed: redraw it on the main-hand item's change itself, not only on a held-slot change and the beat.
- **With it, N1 (the Nexus always on)**, awaiting Ben's word on the displaced item. Always-on would converge the star
  into its slot at his next join or respawn, and `NexusSlots.converge` hands the slot's occupant back through
  `MenuSafety.give`, dropping it at his feet when his inventory is full.

### OPEN FOR BEN, ONE LIST

- **The fast bows' look:** how the 12- and 16-tick bows look with the arm and the zoom on vanilla's 20 ticks. Keep
  them, or put all bows at 20?
- **The empty mint:** a new Ranger weapon starts with an empty store, so recipe previews read 0/N.
- **The draw times:** Bow 20, Plume 20, Short Bow 12, Withered Shortbow 16.
- **The Crossbow:** magazine 5, reload 40, interval 20.
- **The Draw Time line:** its label, "Draw Time", and its place on the tooltip.
- **Knockback 0.1** on the Bow and the Crossbow ("2. sure", as a starting point).
- **The pack:** whether it should be required. Today it is offered; with it declined, the two short bows show the
  missing-model cube.
- **Not added:** vanilla's random spread, the shooter's own motion, and the critical full-draw arrow.
- **The Plume flies without drag.** Its arrow does not slow as the other bows' do, because its reach is R11.
- **The Revenant Repeater stays soul-fed**, on the seat's reading of his "2. Yes".

### NEXT

- **The Slingshot.** Ben owes the nuggets' damage, what each nugget changes, and their order.
- **Expanded Quiver for bows only, and a magazine enchant for crossbows** (`docs/NEXT.md`).
- **N1:** the Nexus always on.

### OWED TOOLING

- `probe_items` should name the Nexus slot apart from his storage.
- The recipe-clash check should become a committed tool (`JarFacts`; the account's F18).
- The list already owed in the gates before this one.

### THE MERGE RECORD

**Merge approved 2026-12-05:** Ben, in his own words, "good to merge"; the seat's merge approval of #451 to #466
(#461 last), bottom-up, by `.claude/skills/merge-procedure`, after READ (a) to (c) above.

- **The subject check's control ran first, inside the repo.** The empty, `(#N)`-only, drive-path and every NOT RUN
  shape each printed `STOP`, including the #450, #430 and `(Not Run)` shapes. Outside the repo the title call failed
  into `STOP`. `/party …` and `cannot run` passed.
- **The ORIGINAL tips were recorded before the first squash**, together with every PR's base: master for #451; the PR
  below for every other; N2's base was G's branch and the gate's was N6's.
- **Each rebase was `--onto origin/master` from the ORIGINAL tip of the PR below it**, and pushed with a lease on its
  own original tip. Each read 1 and 1 commits (2 and 2 for #461), patch ids EQUAL and tree EQUAL.
- **Each squash was taken with `--match-head-commit`** after both CI runs on that head completed success and the PR's
  checks, bound to that head, read `build COMPLETED SUCCESS` twice.
- **Each next PR was retargeted to master BEFORE its base was deleted** and read back `OPEN base=master`.
- **Every deletion was `git push origin --delete`**, with the wire read before (1 ref) and after (0 refs);
  `delete_branch_on_merge` is `false`.
- **Every body was written by the Write tool and read back before its squash.**

| PR | squash | subject as read back | head squashed | its original tip | commits, patch ids, tree | CI on the head squashed (push, pull_request) |
|---|---|---|---|---|---|---|
| #451 | `62cde930` | GATE-login-mana: notes after the merge, the rulings, the merge record, open, owed (#451) | `24486e51` (not rebased) | `24486e51` | tree `d8b7378a` | 47545130190, 47545136952 |
| #452 | `cf922ee3` | merge-procedure: the subject check refuses an unrun-gate status in any case and any bracketing (#452) | `8cbf8e63` | `b9ebb824` | 1 and 1, EQUAL, `2603041b` | 47570218404, 47570223978 |
| #453 | `934cfa6a` | The Ranger rework, step 1 of 2: the reads (R1 to R8) and the seat's forks (#453) | `945287e8` | `2a7baab4` | 1 and 1, EQUAL, `6cf9eb9a` | 47570680188, 47570686154 |
| #454 | `da25efd8` | Ranger rework A: the type key and the store's two names (T1, T2) (#454) | `5c5a69a9` | `052d0a7b` | 1 and 1, EQUAL, `98bfdec8` | 47570896148, 47570900742 |
| #455 | `43be8242` | Ranger rework B: a new store starts empty; the reload rules (T3) (#455) | `dce17905` | `7ad996ad` | 1 and 1, EQUAL, `d4575174` | 47571079527, 47571085827 |
| #456 | `26f67b57` | Ranger rework C: the bow engine; the Bow and the Plume fire through it (T4, T5) (#456) | `385732bd` | `af762f60` | 1 and 1, EQUAL, `2d66967c` | 47571260802 (re-run, attempt 2), 47571266663 |
| #457 | `f7c6e57f` | Ranger rework D: the short bows become draw bows (F6) (#457) | `cf5753ca` | `c0809d8c` | 1 and 1, EQUAL, `279d4792` | 47571773778, 47571779119 |
| #458 | `3dd901ce` | Ranger rework E: each bow's pull frames finish at its own draw (T6) (#458) | `d4bff032` | `f6a119a4` | 1 and 1, EQUAL, `3c08bde2` | 47571958481, 47571963779 |
| #459 | `e9faf1d0` | Ranger rework F: the crossbow standard; the Crossbow gains a magazine (T7, F8) (#459) | `d818ddf2` | `f2fe8b54` | 1 and 1, EQUAL, `32057b13` | 47572200927 (re-run, attempt 2), 47572207715 |
| #460 | `16bb9c47` | Ranger rework G: T9's list (nothing removed), Ben's words, PLAYTEST lines (#460) | `cd0b5c31` | `c18b5199` | 1 and 1, EQUAL, `9b2c88c1` | 47572541354, 47572546228 |
| #462 | `7c1a09b8` | Ranger rework N2: knockback 0.1 on the Bow and the Crossbow (#462) | `037451b8` | `0c0f9aec` | 1 and 1, EQUAL, `2a2f7d26` | 47572746441, 47572750844 |
| #463 | `1f32888b` | Ranger rework N3: Draw Time; Magazine Size and Magazine Rounds on a crossbow (#463) | `f8a82410` | `c7a1e966` | 1 and 1, EQUAL, `25bf0f05` | 47572947619, 47572954069 |
| #464 | `31812797` | Ranger rework N4: drag, so our arrow flies vanilla's arc (#464) | `b7e91da4` | `b7555cb4` | 1 and 1, EQUAL, `d896e864` | 47573158054, 47573162659 |
| #465 | `96c539e4` | Ranger rework N5: pull-frame models only where the draw time differs (#465) | `8595b93a` | `20e0ae47` | 1 and 1, EQUAL, `5d6ab2fa` | 47573340113, 47573347840 |
| #466 | `54c117ba` | Ranger rework N6: the draw driver (selftest RELEASE) (#466) | `ceb200bb` | `5c0c2270` | 1 and 1, EQUAL, `b581ed66` | 47573553105, 47573561122 |
| #461 | `cdc9a8aa` | GATE-ranger-rework: booted on cad9f5cb, READ, PASS; the draw rows and one real-hands row; N1 stopped (#461) | `f4da641b` | `9d14b7bc` | 2 and 2, EQUAL, `3a276ff3` | 47573787419, 47573791624 |

**Each `check-absorbed`:** `control: PASS -- known-present tree found at <squash>; the search is not blind` and
`ABSORBED at <squash>`, for all sixteen.

**Master's head `cdc9a8aa39ec9f4eb64a0c8d741eac4e0c12c980`, tree `3a276ff38a16ef604444c43cb1dc10ac1dc76d93`: EQUAL to
the tree the seat named.** `git ls-remote --heads origin` read `refs/heads/master` alone after.

**THE STOPS OF THIS MERGE, AND THEIR RULINGS:**

1. **#452's subject.** The widened check refused #452's own title, which describes the check in the words it refuses.
   The seat ruled the subject above and named its omission. #461's explicit subject (its title said NOT RUN) was
   given under the approval's own instruction for it, and passed the same check.
2. **#452's delete came before its verdict was read.** The hand-run steps put check-absorbed (cut by a `tail -2`) and
   the delete in one command. The verdict, read whole on the squashed head afterwards, was ABSORBED at `cf922ee3`, and
   the tree was EQUAL; nothing was lost. The re-run of the check came before the report; the seat noted that the report
   comes first.
   - **THE LESSON (the seat's words):** *a verdict is read WHOLE before the step that depends on it; a pipe that can
     cut a verdict line (tail, head) is never on a command whose next step deletes; a delete never shares a command
     line with the check that licenses it.*
   - From #453 on, every step ran by script; the script reads the verdict whole before it can delete.
3. **#456's push run `47571260802` died before any build or test:** `wget: Failed to fetch
   https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip`. The seat ruled
   its one re-run (attempt 2: success) and made it STANDING for a run that dies before any build or test.
   - Under that rule, **#459's push run `47572200927` died at the same line** and got its one re-run, which succeeded.
   - #456 was resumed by the script at its already-pushed head `385732bd`, having checked the wire, one commit on
     master, and the tree EQUAL to the original tip's.
