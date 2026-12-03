# GATE-wither-rot — the Wither Rot set and its strike

**Status: NOT RUN.** Written 2026-12-03 on `gate/wither-rot`, before any boot. Every prediction below was written before
any row was read. The gate is editable until the seat approves its boot and FROZEN from that approval; readings go
beside their predictions.

**The stack:** #428 `feat/set-bonus-pieces` (FULL) → #429 `feat/wither-rot` (FULL) → this gate (`gate/wither-rot`). No
LIGHT PR. **Typed by Ben, ALONE:** `/rpg selftest wither-rot`. **Game mode: SURVIVAL, every row** (the pad rules). One
player online.

**NO BOOT** until the seat has diffed the code and this gate from origin and Ben has said "ready". The boot is
`.claude/rules/booting.md`, ticked line by line.

## What only a server can show, and what is held offline instead

**Rows exist for:** the wiring of the strike to the reconcile pass and the clock on a running server (WR2, WR3, WR6),
whom a live server's targeting and hit record admit (WR4, WR5), the store's damage and the Withering accrual on real
entities (WR2, WR3), the tooltip as minted (WR1), and the look (the ask).

**Held by unit tests, NO row** (the seat cannot run these; the PR bodies carry the mutations):

| rule | test |
|---|---|
| which tier is live at 1 to 4 pieces, never both | `WitherRotContentTest.oneGivesNothingTwoAndThree…`, `ArmorSetDecisionTest` (A2 rows) |
| an absent `pieces:` is 4; every shipped tooltip unchanged | `ArmorLoaderTest.anEntryParsesItsPiecesAndAbsentIsFour`, `GoldenLoreTest` (158 → 162, additions only) |
| a plain netherite piece converts to the Netherite set; a minted Wither Rot piece stays itself (arrival, smithing) | `WitherRotContentTest` (three rows) |
| the clock arms on cooldown, is kept while live, and is shared by both tiers | `ArmorStrikesTest.theClockArms…`, `…fourToTwoAndBack…` |
| the first target: closest, targeting or hit within the memory (inclusive), inside the radius (inclusive) | `ArmorStrikesTest` (five rows) |
| the chain: from the last body, closest unstruck, within the jump, to max targets, may leave the radius | `ArmorStrikesTest` (three rows) |
| never a player, a summon, a passive body, him, or the dead | `ArmorStrikesTest.neverAPlayerASummon…`, `MobHostilityTableTest`, `SparePassivesTest` |
| only his damage on a non-player counts as "he hit it"; its keep; forgotten on quit | `PlayerHitsTest` |
| the hit's exact call (his credit, the strike's element, NORMAL crit, Defense applied, accruing) and no second status path | `ArmorStrikeNoEntitySourceTest.theHitIs…` |
| NO ENTITY IS SPAWNED | `ArmorStrikeNoEntitySourceTest.theDriverSpawnsNothing` |
| the shipped element accrues Withering, capped at half the hit; another element accrues none | `WitherRotContentTest.theStrikesElementAccrues…` |
| a dangling element or visual is named at boot | `ContentValidatorTest.anArmorStrikes…` (two rows) |
| every binding number in the rows below | `GateWitherRotArithmeticTest` (five rows) |

**UNREAD (cannot be staged here):** a second player (the strike sparing a player, and a party) is held by
`ArmorStrikesTest.neverAPlayer…` and `MobHostilityTableTest`'s pinned `ARMOR_STRIKE` verdict; a summon, by the same row; a
death and respawn resetting the clock (`PlayerHealthSystem.onRespawn` calls `forget`), by `ArmorStrikesTest.theClockArms…`
alone; spectator mode, by READ of `ArmorStrikeDriver.pass` only (**UNGUARDABLE, NOT UNGUARDED**: the check reads a live
`GameMode`, and no unit test holds a `Player`).

## The clock this gate rests on (READ)

- `ArmorStrikeDriver.pass` runs on `PlayerHealthSystem`'s reconcile pass, **every 5 ticks** (`RECONCILE_PERIOD_TICKS`).
- `/rpg strike ready <n>` (`ArmorStrikeDevCommand`) sets `last = now − cooldown + n`, so the strike is ready at `now + n`
  and fires on the **first pass in [now + n, now + n + 4]** that finds a first target. Its line:
  `STRIKEDEV ready n=<n> tier=<pieces> last=<tick> tick=<now>`; with no live strike, `STRIKEDEV ready none tick=<now>`.
- A strike stamps `last` at its own pass, and both cooldowns are multiples of 5 (`GateWitherRotArithmeticTest`), so on a
  standing target **consecutive strikes are exactly a cooldown apart**: 300 at 2 pieces, 200 at 4.
- **The trace line** (`ArmorStrikes.line`, READ): `ARMORSTRIKE player=BaronVonYeetus tier=<2|4> damage=<80|120>
  element=wither first=<uuid> why=<targeting|hit> count=<n> struck=<uuid>,<uuid>,… tick=<t>`, ids in strike order, the
  first first. Written under `/rpg mobtrace` (the setup's `trace: on`).
- **The hit's Withering** (`DotTick.line`, READ): `DOTTICK <uuid> zombie status=withering applier=<his uuid>
  sent=<%.3f> cap=<%.3f> tick=<t>`, five per strike, 40 apart, the first 40 after the hit lands.

**How the gate is kept short:** every strike is staged by `/rpg strike ready`, so no row waits out a starting cooldown;
only WR2 and WR3 wait out a second strike, and WR4 one full cooldown. **Total: 2135 ticks of `wait` (107 s), plus one
tick or less per other step**, and the ask (timeout 3600). Per row: setup 40, WR1 9, WR2 659, WR3 363, WR4 366, WR5 133,
WR6 402, WR-LOOK 163.

## SAFETY

**Nothing wounds him.** Every mob is NoAI (`data merge … {NoAI:1b}` or `summon … {NoAI:1b}`), so none can act; no row sends
`rpg damage`; the strike spares players (`ARMOR_STRIKE`, `MobHostilityTableTest`). There is no sum to execute.

## Coordinates (from the pad's stand point F, east +x; every mob at z 0, y of F)

| what | where | inside the preflighted box `-2 -13 45 13` and the pad interior | the chain's bound (x; z −8 to 8; y within 8) | inside the `preflight_void` box `-28 -28 48 28 -8 8` |
|---|---|---|---|---|
| him, every row | F, facing east | yes | | |
| WR2 T | +5 | yes | −3 to 13 | yes |
| WR3 A, B, C | +10, +17, +24 | yes | 2 to 32 | yes |
| WR4 H | +2.5 | yes | −5.5 to 10.5 | yes |
| WR5 A, cow, Z | +6, +9, +13 | yes | −2 to 21 | yes |
| WR6 T | +5 | yes | −3 to 13 | yes |
| WR-LOOK 1, 2 | +6, +12 | yes | −2 to 20 | yes |

**THE CHAIN'S REACH: THE SEAT'S BOUND FOR THIS GATE** (2026-12-03, under THE PAD RULES, "where a reach cannot fit the
pad"). The chain at 4 pieces could reach 12 + 4 × 8 = 44 blocks from him, past the pad's z ±13. It is bounded this way:

- **Every FIRST target and every staged body is on the pad** (x 2.5 to 24, z 0, the table above).
- **A body the run did not stage can enter a chain only within the jump range (8) of a staged body:** x −5.5 to 32, z −8
  to 8, y within 8. That is all inside the `preflight_void` box (the table's last two columns, per row).
- **The `preflight_void` box holds no solid block, so nothing that walks can stand in it.** READ (`SelfTestVoid`,
  `SelfTestDrivers.preflightVoid`): it checks **blocks, not entities**. For every column of the box OUTSIDE the pad's
  footprint (its interior and one-block rim, x −3 to 46, z −14 to 14), at every height dy −8 to 8, it asks
  `getType().isSolid()`. A column in an unloaded chunk is counted and never read. Any solid block fails the run before
  any row. It never looks at an entity.
- **Phantoms are off** by the setup's `gamerule spawn_phantoms false`.
- **A flying or falling body is NOT excluded.** Nothing measures the air for entities.
- **Any `ARMORSTRIKE` line whose `first=` or `struck=` names a body no row staged is reported with that body's type and
  place** (a `PROBE` or the log's `MOBSEED` for that uuid), as a finding. The run is not stopped for it.

The setup's four hostile sweeps (`kill @e[type=…,distance=..64,tag=!selftest]`) are the existing owed item and are left
as every gate carries them. No other cleanup reaches beyond the pad's box or the run's own tag.

## WHAT BEN TYPES

After "R0 passed", log in and type, alone: **`/rpg selftest wither-rot`**. Stand still and watch; nothing is asked of
your hands. At the end one question appears in chat: answer it in chat. Then type `/stop` when told the run ended.

## The boot's carried state (in this order)

1. No `java` process; a start mark written to the scratchpad by `touch`.
2. `./scripts/check-crlf.sh` on the checked-out head: its `control:` line and its `CLEAN` line quoted.
3. `git status --porcelain` prints nothing; `git rev-parse HEAD` equals `git ls-remote --heads origin gate/wither-rot`.
4. **"BOOTING NOW", in its own message, BEFORE the boot command,** with "Ben: do NOT log in until I tell you R0 passed."
5. `tail -n +1 -f <feed file> | ./scripts/dev-server.sh --refresh-content`; the jar newer than the start mark; `latest.log`'s
   first line newer than the jar; all three times reported.
6. R0a to R0f read on THIS boot's log. **"R0 PASSED", in its own message, the moment the last R0 line is read.**
7. His first `joined the game` time reported beside R0's.
8. After his `/stop`: the clean-stop lines, no `java`, the feeder stopped and `ps -e | awk '$NF=="/usr/bin/tail"' | wc -l`
   printing `0`.

## R0 — THE BUILD. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `gate/wither-rot`'s head, shortened. Not `-dirty`, not `unknown`.
- **R0b:** on the DEPLOYED jar, `powershell -File docs\gates\GATE-wither-rot-r0b.ps1`: **25 `PRESENT`, 0 `ABSENT`; then 5
  `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`** (35 lines; 33 before the seat's G1 and G2 added a needle each). **READ
  OFFLINE**: see *THE OFFLINE R0b* at the end.
- **The snapshot's lines:** `CAPTURED` and `RESTORED`, no `NOT-RESTORED`.
- **The setup's two preflights** (G2, 2026-12-03): `PREFLIGHT ok box=-2..45 east -13..13 south air=2592/2592 floor
  solid=1296/1296` and **`PREFLIGHT void ok box=-28..48 east -28..28 south dy=-8..8 outside=2939 unloaded=0 read=49963
  solid=0`**, each as GATE-blaze-lantern and GATE-mini-golem read them on this pad. 2939 = 77 × 57 − 50 × 29 columns
  outside the footprint; 49963 = 2939 × 17 heights. `unloaded=0` is their reading, not derived.
- **R0c, the content counts:** the `Loaded …` line reads **`64 visuals`** (62 + `wither_rot_bolt`, `wither_rot_strike`;
  `ls content/visuals/*.yml | wc -l`) and **`32 armor`** (28 + the four Wither Rot pieces). **`Mint-on-craft: 62 indexed,
  62 claiming, of 93 gear definitions`** (`BootCountLinesTest`; 89 before). **`Catalogue: 97 entries listed of 103 gear
  definitions`**: GATE-catalogue read `93 … of 99` (the dev server's six dev accessories counted, never listed), and the
  four pieces add 4 to each (none is a dev item; 97 is `CatalogueGateArithmeticTest`'s). **Unchanged from GATE-pylons'
  reading:** `Loaded smithing`, `Convert-on-arrival` (no material is claimed by a Wither Rot piece:
  `WitherRotContentTest`), `Loaded 3 summon(s)`. **0** `WARN]: [Rpg]`; none of `Refusing`,
  `Skipping`, `SEVERE`, `Exception`. In particular no `armor set 'wither_rot' strike` line (`ContentValidator`).
- **R0d, RECOUNTED:** exactly one **`[Rpg] Selftest: dev server, 728 scenarios across 80 gates [melee-cell, …, pylons,
  wither-rot]`**. 80 gates (`grep -cE '^  - ' index.yml`), 808 top-level keys, 80 setups, so 728. Control: GATE-pylons's
  800 + this gate's 8 (its setup, WR1 to WR6, WR-LOOK) = 808 (`SelfTestScenariosTest`). Controls: `721 scenarios`
  ABSENT, `79 gates` ABSENT.
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan` (as every gate since the fight).
- **R0f, THE PARSE CHECK,** with 0 players online, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`. Each
  vanilla command is fed VERBATIM under `execute if entity @s run <command>`. **PREDICTED:** the control row alone fails to
  parse; every other row prints nothing between the brackets except the `rpg strike` rows, which each reply **`Run it as a
  player.`** (`ArmorStrikeDevCommand`, READ: the console is no player).

| # | the command, verbatim |
|---|---|
| P1 | `data merge entity @e[type=zombie,tag=!selftest,sort=nearest,limit=1] {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["wr2t","selftest"]}`, and the same with each of `wr3a`, `wr3b`, `wr3c`, `wr4h`, `wr5a`, `wr5z`, `wr6t`, `wrl1`, `wrl2` (10 rows) |
| P2 | `tp @e[tag=wr2t,limit=1] ~5 ~ ~0`, `tp @e[tag=wr3a,limit=1] ~10 ~ ~0`, `tp @e[tag=wr3b,limit=1] ~17 ~ ~0`, `tp @e[tag=wr3c,limit=1] ~24 ~ ~0`, `tp @e[tag=wr4h,limit=1] ~2.5 ~ ~0`, `tp @e[tag=wr5a,limit=1] ~6 ~ ~0`, `tp @e[tag=wr5z,limit=1] ~13 ~ ~0`, `tp @e[tag=wr6t,limit=1] ~5 ~ ~0`, `tp @e[tag=wrl1,limit=1] ~6 ~ ~0`, `tp @e[tag=wrl2,limit=1] ~12 ~ ~0` (10 rows) |
| P3 | `summon cow ~9 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:["wr5cow","selftest"]}` |
| P4 | `rpg strike ready 40`, `rpg strike ready 20`, `rpg strike ready 0` (fed bare: ours, not vanilla) |
| CONTROL | `kill @e[type=minecraft:zombie,x=~-1]` (a selector's `x` reads a plain double: the form that aborted SO1) |

## THE ROWS

Every row's lines are read between its `SELFTEST wither-rot <row> START` and `DONE`. Lines are read by NAMED FIELDS.
"Named absence" means no line of the named kind in the stated window. `<T>`, `<A>` etc. are the uuids the row's own
first `PROBE` or `TARGET` line prints for that tag.

### WR1 — a piece's tooltip, whole

**Prediction.** `HELDID … item=wither_rot_chestplate`. The `dump: held` after `rpg gearscore set 100` shows the name
**`Wither Rot Chestplate`** in the Rare colour (`#5555FF`), then the lore in this order (READ: `ArmorLore.build`, the
score line first): **`Gear Score: 100`**; **`Defense: 18`**; a blank; **`Set Bonus (2 pieces):`** (gold); **`Wither
Strike: 80 damage, 8 blocks, chains to 5, every 15s`**; **`Set Bonus (4 pieces):`** (gold); **`Wither Strike: 120 damage,
12 blocks, chains to 5, every 10s`**; a blank; the flavor `It does not glow. It spreads.` (italic); a blank; **`Rare
Chestplate`** (`#5555FF`). Every line after the score line is `golden-lore.txt`'s `wither_rot_chestplate` block
(`GoldenLoreTest`); 18 at score 100 and the score line's text are `GateWitherRotArithmeticTest.wr1`.
*If the rule is deleted (one header for both tiers): the two `Set Bonus` lines read as one.*

### WR2 — two pieces, one mob targeting him at 5

**Prediction.**
- `DRIVE mob_target <T> tag=wr2t`; `TARGET tag=wr2t <T> type=zombie target=self dead=false`; `PROBE tag=wr2t <T> zombie
  customHP=500.000/500.000 … d=5.000`.
- After the two pieces: `ARMOR slot=HEAD item=wither_rot_helmet`, `slot=CHEST item=wither_rot_chestplate`, `LEGS` and
  `FEET` empty. **Named absence: no `ARMORSTRIKE` line from the chestplate's `CMD` to the `STRIKEDEV` line** (40 ticks with
  a target in reach: the clock started on cooldown).
- **`STRIKEDEV ready n=40 tier=2 last=<S−260> tick=<S>`.**
- **Strike 1: `ARMORSTRIKE player=BaronVonYeetus tier=2 damage=80 element=wither first=<T> why=targeting count=1
  struck=<T> tick=<P1>`, with S + 40 ≤ P1 ≤ S + 44.**
- Five `DOTTICK <T> zombie status=withering applier=<his uuid> sent=25.000 cap=40.000`, 40 apart, the last at most
  P1 + 201.
- The probe at S + 300: **`customHP=295.000/500.000`**.
- **Strike 2: the same line with `tick=<P1 + 300>` exactly.** Named absence: no `ARMORSTRIKE` line between them.
- Five more `DOTTICK` as before. The probe at S + 560: **`customHP=90.000/500.000`**.
- After the armour comes off: **`STRIKEDEV ready none`** (no live strike; the clock cleared).
- Figures: `GateWitherRotArithmeticTest.wr2` (500 − 80 − 5 × 25 = 295; − 80 − 125 = 90).
- *If the clock is deleted: strike 2 is not exactly 300 after strike 1.*

### WR3 — four pieces: the reach, the chain, 120, 200 apart

**Prediction.**
- `TARGET tag=wr3a <A> … target=self`; `TARGET tag=wr3b <B> … target=none`; `TARGET tag=wr3c <C> … target=none`.
- Probes: A at `d=10.000`, B at `d=17.000`, C at `d=24.000`, each `500.000/500.000`.
- Four `ARMOR` lines, all `wither_rot_*`. `STRIKEDEV ready n=40 tier=4 last=<S−160> tick=<S>`.
- **Strike 1: `ARMORSTRIKE … tier=4 damage=120 element=wither first=<A> why=targeting count=3 struck=<A>,<B>,<C>
  tick=<P1>`, S + 40 ≤ P1 ≤ S + 44.** A is beyond 8 and inside 12; B and C were not targeting him; C is 24 from him and
  7 from B.
- At S + 50: **A, B and C each `customHP=380.000/500.000`** (`GateWitherRotArithmeticTest.wr3`; before any `DOTTICK`).
- Their `DOTTICK` lines: `sent=25.000 cap=60.000`.
- **Strike 2: `tick=<P1 + 200>` exactly, `tier=4 damage=120 first=<A> why=targeting count=3 struck=<A>,<B>,<C>`.**
  Named absence: no `ARMORSTRIKE` line between them.
- The bodies' health after strike 2 is NOT predicted: strike 1's fifth Withering tick and strike 2's reset fall in the
  same tick.
- `STRIKEDEV ready none` at the end.
- *If the chain measured from him: `count=1`.*

### WR4 — whom: neither targeting nor hit draws nothing; one hit, and the next strike takes it

**Prediction.**
- `TARGET tag=wr4h <H> … target=none`; `PROBE … <H> zombie customHP=500.000/500.000 … d=2.500`. Four `ARMOR` lines.
- `STRIKEDEV ready n=0 tier=4 …`. **Named absence: no `ARMORSTRIKE` line in the next 210 ticks** (ready all along, H
  in reach, neither targeting nor hit: it stays ready and fires nothing).
- `TARGET … <H> … target=none` again; `PROBE … 500.000/500.000`.
- `STRIKEDEV ready n=40 tier=4 last=<S−160> tick=<S>`. The `attack: wr4h` writes one `PLAYERHIT caster=BaronVonYeetus …
  target=<H>`, its `sent=` NOT predicted (an iron sword's hit is not this gate's subject). The `PROBE` after it reads
  **500 − that `sent=`**.
- The `TARGET` line after the hit is NOT bound (the hit's aggro may or may not set it on a NoAI mob). Then `DRIVE
  mob_target <H> tag=wr4h clear`, then **`TARGET … <H> … target=none`**.
- **`ARMORSTRIKE … tier=4 damage=120 element=wither first=<H> why=hit count=1 struck=<H> tick=<P>`, S + 40 ≤ P ≤ S + 44.**
- The last `PROBE` reads **exactly 120.000 below the `PROBE` after the hit**. Named absence: no `DOTTICK` naming `<H>`
  between those two probes.
- `STRIKEDEV ready none` at the end.
- *If "he hit it" is deleted: no `ARMORSTRIKE` line in the row at all.*

### WR5 — a passive animal in the chain's reach is not struck

**Prediction.**
- `TARGET tag=wr5a <A> … target=self`; `TARGET tag=wr5cow <W> type=cow target=none`; `TARGET tag=wr5z <Z> … target=none`.
- `PROBE tag=wr5cow <W> cow customHP=<m>/<m>` (its own `MOBSEED max=`, not predicted); `PROBE tag=wr5z … 500.000/500.000`.
- `STRIKEDEV ready n=20 tier=4 …`.
- **`ARMORSTRIKE … tier=4 damage=120 element=wither first=<A> why=targeting count=2 struck=<A>,<Z> tick=<P>`, S + 20 ≤ P ≤
  S + 24.** The cow stands 3 from A, closer than Z (7), and is skipped.
- The cow's second `PROBE` **equals its first**. Z reads **`380.000/500.000`**.
- `STRIKEDEV ready none` at the end.
- *If passive bodies were not spared: `struck=<A>,<W>,<Z>`.*

### WR6 — one piece strikes nothing; 4 → 2 → 4 inside a cooldown grants no early strike

**Prediction.**
- `TARGET tag=wr6t <T> … target=self`.
- **(a)** `ARMOR` lines: HEAD `wither_rot_helmet`, the other three empty. **`STRIKEDEV ready none tick=<…>`** (one piece:
  no live strike). Named absence: no `ARMORSTRIKE` line in the next 60 ticks.
- **(b)** `STRIKEDEV ready n=20 tier=4 … tick=<S>`. **Strike 1: `ARMORSTRIKE … tier=4 … first=<T> … tick=<P1>`, S + 20
  ≤ P1 ≤ S + 24.**
- The `ARMOR` lines after legs and feet come off: HEAD and CHEST `wither_rot_*`, LEGS and FEET empty (2 pieces: tier 2
  live, the clock kept).
- The `ARMOR` lines after they go back on: all four `wither_rot_*`.
- **Strike 2: `ARMORSTRIKE … tier=4 … first=<T> … tick=<P1 + 200>` exactly.** **Named absence: no `ARMORSTRIKE` line
  between P1 and P1 + 200**: not at the drop to two (tier 2 needs 300 from P1), not at the return to four.
- `STRIKEDEV ready none` at the end.
- *If a tier change re-armed the clock: strike 2 falls after the row ends; if it granted a strike: strike 2 falls at the
  re-wear.*

### WR-LOOK — the one ask

**Prediction.** `STRIKEDEV ready n=40 tier=4 …`; **`ARMORSTRIKE … tier=4 … first=<1> why=targeting count=2
struck=<1>,<2>`**, within S + 40 to S + 44; then the ask, logged with his answer verbatim:
**"Did the lightning come from you and not from the sky?"** The instrument does not judge the answer. Then
`STRIKEDEV ready none`.

## Lines for `docs/PLAYTEST.md` (owed when the stack merges)

- Wear 2 pieces of Wither Rot (`/rpg give wither_rot_helmet` and `wither_rot_chestplate`) and let a hostile mob come at you.
  Every 15 s a dark bolt should leave your chest, hit it, and jump to up to 4 more mobs near it. With all 4 pieces it
  should reach further (12) and come every 10 s. Does it feel right? Is the bolt readable?
- Hit a mob that is not chasing you, and stand still: the next strike should take it.

## THE OFFLINE R0b

Run on a jar built by `./mvnw clean package` from this branch's committed head, from the repo root:
`powershell -File docs\gates\GATE-wither-rot-r0b.ps1 -JarPath paper\target\rpg-0.1.0-SNAPSHOT.jar`. That reading is of a
jar this boot does not deploy; the boot's own reading is the R0b.

**SUPERSEDED by the seat's G1 and G2** (the script gained two needles); kept as the record of the first reading:

**READ 2026-12-03, AS PREDICTED,** on the jar `./mvnw clean package -DskipTests` built from `c23d4175` with a clean tree
(`git status --porcelain` printed nothing), `paper\target\rpg-0.1.0-SNAPSHOT.jar` (3492898 bytes): **33 lines; before
`--- absent` 24 `PRESENT`, 0 `ABSENT`; between `--- absent` and `--- controls` 4 `ABSENT`, 0 `PRESENT`; after
`--- controls` 3 `PRESENT`, 0 `ABSENT`.** It is a reading of a jar this boot will not deploy.

**READ 2026-12-03, AFTER G1 AND G2, AS PREDICTED,** on the jar `./mvnw clean package -DskipTests` built from `c6a59d13`
with a clean tree (`git status --porcelain` printed nothing), `paper\target\rpg-0.1.0-SNAPSHOT.jar` (3493067 bytes):
**35 lines; before `--- absent` 25 `PRESENT`, 0 `ABSENT`; between `--- absent` and `--- controls` 5 `ABSENT`, 0
`PRESENT`; after `--- controls` 3 `PRESENT`, 0 `ABSENT`.** It is a reading of a jar this boot will not deploy.
