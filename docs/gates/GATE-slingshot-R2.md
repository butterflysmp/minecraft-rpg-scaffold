# GATE — THE SLINGSHOT, SHORT RE-RUN: A PLAIN ITEM ONLY (2026-12-06)

**Status: NOT RUN.** Written 2026-12-06 on `slingshot/h-gate`, before any boot, from the seat's ruling of 2026-12-06 on
`GATE-slingshot-R.md`'s readings: SL6 FAILED (a behaviour failure: the Slingshot shot and spent the
`crit_chance_boost_TEMP` dev item, a GOLD_NUGGET carrying our key); every other row PASS (that file's appended ruling).
Editable until the seat approves its boot; FROZEN from that approval (`gate-rows.md`). The scenario is
`paper/src/main/resources/selftest/GATE-slingshot-r2.yml`; **Ben types `/rpg selftest slingshot-r2`** (the index name is
lower case, as every gate's is; `SelfTestScenariosTest.docOf` pairs it with this file).

**SHORT, BY THE SEAT'S RULING.** R0, restated for the new heads and counts; **SL6R** (SL6 re-run, the fix's own row);
**SL10** (an item of ours alone in the off hand). One clause on SL6R's held dump reads the Slingshot's new tooltip line.
**No real-hands row, no ask, no row wounds Ben.** `GATE-slingshot-R` and `GATE-slingshot` stay as history; their scenarios
stay in the index and nothing runs them.

**Game mode: SURVIVAL**, every row (the pad's rule). **One player online. Typed alone.**

**The stack, each branch on the one before, on #467 (`docs/ranger-rework-notes`):**

| PR | branch | tier | rows here |
|---|---|---|---|
| #468 | `slingshot/a-nexus-always-on` | FULL | none (PASS in GATE-slingshot-R: NX1, MR1) |
| #469 | `slingshot/b-clash-tool` | LIGHT | none |
| #470 | `slingshot/c-type-ammo-pick` | FULL | SL6R reads the pick (PASS in GATE-slingshot-R: SL5, SL8) |
| #471 | `slingshot/d-release-shot` | FULL | none (PASS in GATE-slingshot-R: SL1 to SL4, SL9; SH1 closed by note) |
| #472 | `slingshot/e-effects` | FULL | none (PASS in GATE-slingshot-R: SL7) |
| #473 | `slingshot/f-reads-s8-stop` | LIGHT | none |
| #474 | `slingshot/g-dev-bow-playtest` | FULL | none (unit tests) |
| #476 | `slingshot/g2-grid-no-mint` | FULL | none (PASS in GATE-slingshot-R: CR2; CR1 UNREAD) |
| #477 | `slingshot/g3-plain-ammo` | FULL (1: `RpgListeners`; 4: which items a shot consumes) | **SL6R, SL10** |
| #478 | `slingshot/g4-wind-line` | LIGHT (a tooltip line) | one clause on SL6R's held dump |
| #475 | `slingshot/h-gate` | LIGHT | the three gate files, their scenarios and R0 scripts |

**LIGHT PRs, listed by number:** #469, #473, #478, and this one.

## WHAT IS NOT A ROW HERE

- **S8, the ammunition's tooltip: NEXT.** Ben chose the items themselves ("They should be listed on the actual items used
  for ammo"): the display-only rewrite, route (ii). It is the next stack, briefed after this merge. Nothing of it is built.
- **A2, the bow and crossbow reload, changed no code.** It takes only `arrow` or the Breacher's `cobblestone`, and the only
  item of ours on either is the Nexus mirror, which `neverAnIngredient` already refuses (#477's body). So no row.
- **A4, `MIRROR slotchange` under the trace only:** `PlainAmmoTest.theMirrorsSlotChangeLineIsWrittenUnderTheTraceOnly`.
  This scenario's setup turns the trace on, so a run cannot show a line's absence with the trace off. No row.
- **The blue and brown eggs are not ammunition:** `SlingshotContentTest.onlyThePlainEggIsAmmunition`.
- **"Any key of ours" covers every kind:** `PlainAmmoTest.everyKeyWeBuildIsInOurNamespace` (57 of 57 keys are the plugin's)
  and `anyKeyInOurNamespaceMakesAnItemNotPlain`.
- **The Attack Speed line's value follows `wind_ticks`:** `SlingshotAttackSpeedLineTest` (12, 16, 20 and 30 ticks). The
  shipped value is 12, so SL6R's clause cannot tell the rule from a constant; the source pin
  `SlingshotWiringTest.theStatBlockPrintsTheSlingshotsAttackSpeedFromItsWindUp` can (mutation MW5).

## WHAT BEN TYPES

After "R0 passed", log in and type, alone: **`/rpg selftest slingshot-r2`**. Stand still and watch; nothing asks for your
hands and nothing asks you a question. Type `/stop` when you have finished (after the run's DONE you may play: not a gate).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the eleven branches (a to h, g2, g3, g4), each EQUAL to what the seat
   diffed; CI green on each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing; `git
   rev-parse HEAD` equals `slingshot/h-gate`'s.
2a. **`./scripts/check-crlf.sh`**, read whole from a file: its `control:` line and its `CLEAN` line quoted. Anything else
   is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg`, to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`
   named for the boot's date and `-pre-slingshot-r2` (`-pre-slingshot` and `-pre-slingshot-r` are kept), with their file and
   copy counts. `run\logs\latest.log` copied to the scratchpad (R0e's reference), with its first line and its `[Rpg] Build:`
   line quoted.
5. **His profile, read as it is** (Ben, 2026-12-06: "Assume any command I run is" intentional; nothing of his is
   restored): `lifetimeXp` and `level` quoted from his file (after the last boot: `13` and `1`), with `starEnabled` and
   `nexusSlot`. **No prediction here leans on his XP:** the setup stages level 1 (`rpg playerxp set @s 1 levels`), and the
   run's restore writes back whatever his file held at its start.
6. Config `dev-pack-on-join: true`; no `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a). The feed file is the start mark. The deployed jar's mtime must be
   NEWER than the mark; then `latest.log`'s first-line time is read; all three are recorded before any other line.
9. R0 read, including R0k's parse check, with 0 players online; **"R0 PASSED" in its own message**; his first `joined the
   game` time reported beside it.
10. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` named and stopped first, then the feeder
   stopped and counted (step 9a); the file comparison against the backup (it writes nothing). A change his own command made
   is listed beside the command, never offered back.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

*(GATE-slingshot-R's R0 as it PASSED on the boot of `116af12a`, 2026-12-06, restated: R0c, R0d, R0e, R0f, R0k are this
gate's own.)*

- **R0a, THE SERVER:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing
  API version 26.3.build.273-stable)`. **Named absence:** no line naming `26.1.2`.
- **R0b, PACKETEVENTS:** `[packetevents] Loading server plugin packetevents v2.14.0`; **no line names `2.13.0`.**
- **R0c:** `[Rpg] Build: <sha>`, `slingshot/h-gate`'s NEW head (after #477, #478 and this file), shortened; not `-dirty`,
  not `unknown` (UNBOUND: STOP). Not `116af12a`.
- **R0d, THE JAR'S BYTES:** `powershell -File docs\gates\GATE-slingshot-R2-r0b.ps1` on the DEPLOYED jar:
  - **21 `PRESENT`, 0 `ABSENT`**: GATE-slingshot-R's code and content markers; #477's `PlainItems.class` (`isPlain`);
    #478's core `WeaponLoreLines.class` (`slingshotAttackSpeedLabel`); this gate's own two rows (`SL6R:`, `SL10:`);
  - **then 5 `ABSENT`, 0 `PRESENT`**: GATE-slingshot-R's four, and **`SlingshotDraw.class` no longer naming
    `neverAnIngredient`** (#477: the pick and the spend ask `PlainItems`);
  - **then 4 `PRESENT`** (controls: the Bow's two lines; the stone's switch text; **`QuiverAmmo.class` still naming
    `neverAnIngredient`**, A2's unchanged reload, so the absence above can read the other way);
  - **32 lines** (the two separators included).
  - **EXECUTED OFFLINE 2026-12-06** on `paper/target/rpg-0.1.0-SNAPSHOT.jar`, packaged by `./mvnw clean package` from this
    branch's tree (suite green): **21 PRESENT and 0 ABSENT; then 5 ABSENT and 0 PRESENT; then 4 PRESENT and 0 ABSENT; 32
    lines.** **The control for the five new markers**, the same script on `116af12a`'s jar (still in `run\plugins`): `ABSENT`
    for `isPlain`, `slingshotAttackSpeedLabel`, `SL6R:` and `SL10:`, and `PRESENT SlingshotDraw.class … 'neverAnIngredient'`,
    so each can read the other way. Re-run on the deployed jar.
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and `Catalogue:`
  line compared WHOLE (timestamps stripped, sorted, `diff`) against the scratchpad copy of the previous boot's log (carried
  state 4), **`116af12a`'s** (GATE-slingshot-R). **PREDICTED: no line moves** (12 each side): #477 and #478 add and remove
  no content file.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 778 scenarios across 85 gates […]`: 776 across 84
  before it, plus this gate's 2 rows; EXECUTED in `SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`, which reads 778.
- **R0g, THE PHAGE SELF-CHECK:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3
  readFor=V_26_3`, at INFO. **Named absence:** no line beginning `UNVERIFIED Phage swell packet`.
- **R0h, NAMED LINES AND NAMED ABSENCES, read before his join, on this boot's log:**
  - **ONE `[Rpg] Recipe 'rpg:slingshot' fits a 2x2 grid; the player's own grid shows no result for it, so it is made at a
    crafting table only.` at INFO**;
  - **0** lines containing `Make it 3 rows or 3 columns`;
  - **0** lines from our plugin at WARN or above (`WARN]: [Rpg]`, `ERROR]: [Rpg]`, `SEVERE`);
  - **0** stack traces naming our package;
  - **0** lines containing `legacy` or `unsupported` (any case) that name `Rpg` or `rpg-0.1.0`, R0f's own line excluded;
  - **0** each of `Refusing`, `Skipping`.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `PROFILE LOADED` lines.
- **R0k, THE PARSE CHECK** (booting.md step 5a): EVERY distinct `cmd:` of this scenario, fed to the console as `execute if
  entity @s run <command>`, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, **and one CONTROL row that must
  fail:** `execute if entity @s run kill @e[type=minecraft:item,x=~-1]`. **PREDICTED, by COUNT:** both `[Server]` lines;
  **exactly ONE parse reply in the whole log after `Done`**, the control's (`Expected double`, `…ft:item,x=~-1]<--[HERE]`),
  wherever it falls; no other reply. **Never parsed by a boot before:** `item replace entity @s weapon.offhand from entity @s
  hotbar.1`; `item replace entity @s hotbar.1 with minecraft:air`; `item replace entity @s hotbar.4 from entity @s
  weapon.offhand`. The rest were parsed on `116af12a`'s boot and are fed again.
- **If R0 fails, STOP. No other reading is readable.**

## THE PAD, THE COORDINATES, SAFETY

- Both rows stand him at the pad's own stand (the setup's `pad:` and `preflight: "-2 -12 24 12"`), facing east (`tp @s ~ ~
  ~ -90 0`). **No mob is summoned. No row wounds Ben.** SL6R's shot flies at no mob; whatever it lands on is the pad. An iron
  nugget's shot carries no block effect.
- Night (`time set 18000`, the setup's). The trace is on (`trace: on`, the setup's), so `SLINGRELEASE` and `SLINGSPEND` are
  written.

## THE ROWS

**A row begins from a cleared cooldown:** a slingshot's `draw` binds no cooldown (`ChronosCooldownTableTest`:
`slingshot/draw base=0`). **Lines** are READ from the code that writes them: `SlingshotDraw.releaseLine` and `spend`,
`SlingshotNotice`, `SelfTestStaging.itemsLine` (its `slots=` field is a Java list: `[1:1, 5:2]`), the drivers' `DRIVE
release` and `HELD` lines.

### SL6R — THE PREDICTION

**SL6's staging and prediction, as written in GATE-slingshot-R**, now with the dev crit item named: each row's `rpg
critchance -1` mints the `crit_chance_boost_TEMP` dev item (a GOLD_NUGGET, `CritModifierItems.CHANCE_MATERIAL`, carrying
`rpg:crit_chance_boost_temp`) into **hotbar slot 1**, the first empty storage slot after the Slingshot in slot 0
(GATE-slingshot-R's SL6 read it there: `SLINGSPEND … slot=1 … before=1`). Staged: the off hand emptied; 3 iron nuggets in
hotbar slot 3; 2 plain gold nuggets in slot 5; `release: 12`.

Predicted, in order:
- **`HELD slingshot STICK x1 … lore=[…]` whose lore carries the entry `"Attack Speed: 0.6" [gray, red]`** (#478, the seat's
  ruling 5; the entry's text and its two colours as `dump: held` prints MR1's `"Ranged Damage: 14" [gray, red]`).
- **`ITEMS material=gold_nugget count=3 gear=0 slots=[1:1, 5:2] nexus=0`**: the dev item in slot 1, the plain gold in 5.
- **`ITEMS material=iron_nugget count=3 gear=0 slots=[3:3] nexus=0`**.
- **`DRIVE release weapon=slingshot ticks=12`**.
- **`SLINGRELEASE player=<him> weapon=slingshot ticks=12 wind=12 result=shot ammo=iron_nugget item=iron_nugget slot=3 …`**
  (the score is not staged, as SL6's was not: `speed=`, `bonus=` and `crit=` are not bound).
- **`SLINGSPEND player=<him> slot=3 ammo=iron_nugget before=3 after=2 creative=false matched=true`**: one iron nugget.
- **Named absence:** **no `SLINGSPEND` line with `slot=1`** in the row (the dev item's slot), and no other `SLINGSPEND`.
- **`ITEMS material=gold_nugget count=3 gear=0 slots=[1:1, 5:2] nexus=0`**: unchanged.
- **`ITEMS material=iron_nugget count=2 gear=0 slots=[3:2] nexus=0`**.

*If the rule is deleted (as GATE-slingshot-R read it):* `SLINGRELEASE … ammo=gold_nugget item=gold_nugget slot=1 …`,
`SLINGSPEND … slot=1 … before=1 after=0`, and the gold probe after reads `count=2 … slots=[5:2]`. *Source:*
`PlainAmmoTest`, `AmmoTest.elseTheHotbarLeftToRight`, `SlingshotAttackSpeedLineTest`.

### SL10 — THE PREDICTION

The dev crit item ALONE in his **off hand**, and no plain ammunition anywhere (his storage: the Slingshot in slot 0 and
the Nexus item). Staged: `rpg critchance -1` mints it into hotbar slot 1; `item replace … weapon.offhand from … hotbar.1`
copies it to the off hand; `item replace … hotbar.1 with minecraft:air` empties slot 1. `release: 12`. After it, the off
hand is copied into hotbar slot 4 and probed there (`probe_items` counts storage slots only, never the off hand).

Predicted, in order:
- **`ITEMS material=gold_nugget count=1 gear=0 slots=[1:1] nexus=0`** (minted).
- **`ITEMS material=gold_nugget count=0 gear=0 slots=[] nexus=0`** (moved to the off hand; storage holds none).
- **`DRIVE release weapon=slingshot ticks=12`**.
- **`SLINGRELEASE player=<him> weapon=slingshot ticks=12 wind=12 result=no_ammo`**: the off hand comes first, and its item
  is not plain.
- **`REPLY actionbar "You have nothing to shoot -- carry a nugget, an egg, a snowball, flint or an amethyst shard." [gray]`**.
- **Named absence:** **no `SLINGSPEND` line** in the row.
- **`ITEMS material=gold_nugget count=1 gear=0 slots=[4:1] nexus=0`**: the item was still in his off hand.

*If the rule is deleted:* `SLINGRELEASE … result=shot ammo=gold_nugget item=gold_nugget slot=40 …`, `SLINGSPEND … slot=40
… before=1 after=0`, and the last probe reads `count=0 … slots=[]` (an empty off hand copies air). *The control that the
staging is not hollow:* a PLAIN gold nugget in the off hand is shot (GATE-slingshot-R's SL3 and SL5, PASS). *Source:*
`PlainAmmoTest`, `AmmoTest` (the off hand first), `SlingshotReleaseTest.atTheWindUpWithNoAmmunitionNothingFires_andTheReasonSaysSo`.

## FOR THE SEAT, NOT A ROW

- **Ben's words, 2026-12-06, recorded exactly:** *"1. No, that was intentional. Assume any command I run is."* and *"2. They
  should be listed on the actual items used for ammo. Yes add a wind up line but it should read: \"Attack Speed: 0.6\" No blue
  and brown eggs are not ammo"*.
- **OPEN FOR BEN (#478):** the label "Attack Speed" means **seconds of wind-up** on the Slingshot (0.6) and **attacks per
  second** on a ranged weapon (the vanilla attack-speed attribute on a melee one).
- **The Slingshot is table-only** in effect (#476): OPEN FOR BEN, reversible.
- **`egg.yml`'s comment still says the blue and brown eggs are "OPEN FOR BEN"**; Ben has ruled them out. No yml change by
  the seat's ruling 3 (the entry lists only `egg`); the comment is the next content PR's to correct.
- **The findings shared with the Flint Staff** (`unbreaking` grants nothing on a stick; a minted stick weapon is fuel):
  `docs/accounts/slingshot-reads.md`.

## READINGS — THE BOOT OF `631151b6`, 2026-12-07 (appended; nothing above is edited)

**Status: RUN 2026-12-07 on `631151b6`. Every clause below is reported as it read; none is ruled here.**

### THE BOOT, TICKED (`booting.md`)

1. The seat's approval from origin (2026-12-06, "RE-RUN ON GATE-slingshot-R2"); Ben's "ready" in CC's context.
2. All thirteen heads EQUAL to the seat's table (`slingshot/h-gate` `631151b6cfe9`); push and pull_request `success` on
   every PR head, `master` push `success`. `git status --porcelain` empty; `HEAD` =
   `631151b6cfe90d62a1639ec8899b1ed31bdfb171` = origin.
2a. `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still
   flagged; the sweep is not blind`; `swept 2393 files in the WORKING TREE (tracked + untracked, ignores honoured): 95
   LF, 2298 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is mixed.` (read whole from a file, before the backup).
3. `java.exe` 0; NEW backup `rpg-run-backups\2026-12-07-pre-slingshot-r2`: world 194/194, `plugins\Rpg` 254/254 (the
   earlier backups kept); previous `latest.log` (first line `[20:47:52]`, `Build: 116af12a`) copied for R0e.
5. **His profile as it is:** `"lifetimeXp": 13`, `"level": 1`, `"starEnabled": true`, `"nexusSlot": 8`.
6. `dev-pack-on-join: true`; no `run\rpgfight`.
7. "BOOTING NOW" sent in its own message, with "Ben: do NOT log in until I tell you R0 passed"; the boot after Ben's
   "ok" to it.
8. Start mark (the feed file) **01:01:12.59**; deployed jar **01:03:07.60** (newer); `latest.log`'s first line
   **`[01:03:09]`** (after the jar); `Done (10.091s)` at **01:03:18**, in that file.
9. R0 below, read with **0** `joined the game` and **0** `PROFILE LOADED`; "R0 PASSED" sent in its own message after the
   last R0 line (01:03:50 log time). His first `joined the game`: **01:43:43**.

### R0 — AS PREDICTED

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; `26.1.2`: 0 lines.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; `2.13.0`: 0 lines.
- **R0c:** `[Rpg] Build: 631151b6`.
- **R0d:** on the deployed jar: 21 PRESENT / 0 ABSENT; 5 ABSENT / 0 PRESENT; 4 PRESENT / 0 ABSENT; 32 lines. Among them
  `PRESENT PlainItems.class … 'isPlain'`, `PRESENT core WeaponLoreLines.class … 'slingshotAttackSpeedLabel'`, `ABSENT
  SlingshotDraw.class … 'neverAnIngredient'`, `PRESENT QuiverAmmo.class … 'neverAnIngredient'`.
- **R0e:** 12 lines each side; `diff` against `116af12a`'s boot: no output, exit 0. No line moved.
- **R0f:** `[Rpg] Selftest: dev server, 778 scenarios across 85 gates […]`.
- **R0g:** `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`; `UNVERIFIED`: 0.
- **R0h:** ONE `[Rpg] Recipe 'rpg:slingshot' fits a 2x2 grid; the player's own grid shows no result for it, so it is made
  at a crafting table only.`; `Make it 3 rows or 3 columns`: 0; `[Rpg]` WARN/ERROR: 0; `SEVERE`: 0; traces naming our
  package: 0; legacy/unsupported naming us: 0; `Refusing`: 0; `Skipping`: 0.
- **R0i:** one `FIGHTWORLD sweep … folders=0`; `deleting`/`orphan`: 0.
- **R0j:** `PROFILE LOADED`: 0.
- **R0k:** 23 distinct commands (every `cmd:` of the scenario, the three never parsed before among them) under the guard.
  Both `[Server] PARSECHECK` lines at 01:03:50; **exactly ONE parse reply in the whole log after `Done`**, the control's:
  `Expected double` / `...ft:item,x=~-1]<--[HERE]`, logged just before `PARSECHECK BEGIN`. **All 23 parsed.**

### THE ROWS

Both rows ran START to DONE (`selftest=631151b6`): SL6R 01:43:49 to 01:43:50 (`ticks=23`), SL10 01:43:50 to 01:43:51
(`ticks=25`). `SELFTEST RUN FINISHED` at 01:43:51.

- **SL6R: AS PREDICTED, every clause.**
  - `HELD slingshot STICK x1 name="Slingshot" [white] italic lore=["Kinetic" [white]; "Gear Score: 100" [gray, aqua]; ""
    []; "Ranged Damage: 6" [gray, red]; "Attack Speed: 0.6" [gray, red]; "" []; "Common Ranged Weapon" [white]]`: the
    entry **`"Attack Speed: 0.6" [gray, red]`**, under `Ranged Damage`.
  - `ITEMS material=gold_nugget count=3 gear=0 slots=[1:1, 5:2] nexus=0`.
  - `ITEMS material=iron_nugget count=3 gear=0 slots=[3:3] nexus=0`.
  - `DRIVE release weapon=slingshot ticks=12`.
  - `SLINGRELEASE player=BaronVonYeetus weapon=slingshot ticks=12 wind=12 result=shot ammo=iron_nugget item=iron_nugget
    slot=3 speed=3.000 bonus=8.000 crit=0.000`.
  - `SLINGSPEND player=BaronVonYeetus slot=3 ammo=iron_nugget before=3 after=2 creative=false matched=true`.
  - **Named absence:** `SLINGSPEND` lines in the row: **1** (the one above); with `slot=1`: **0**.
  - `ITEMS material=gold_nugget count=3 gear=0 slots=[1:1, 5:2] nexus=0` (unchanged).
  - `ITEMS material=iron_nugget count=2 gear=0 slots=[3:2] nexus=0`.
- **SL10: AS PREDICTED, every clause.**
  - `ITEMS material=gold_nugget count=1 gear=0 slots=[1:1] nexus=0`.
  - `ITEMS material=gold_nugget count=0 gear=0 slots=[] nexus=0`.
  - `DRIVE release weapon=slingshot ticks=12`.
  - `SLINGRELEASE player=BaronVonYeetus weapon=slingshot ticks=12 wind=12 result=no_ammo`.
  - `REPLY actionbar "You have nothing to shoot -- carry a nugget, an egg, a snowball, flint or an amethyst shard." [gray]`.
  - **Named absence:** `SLINGSPEND` lines in the row: **0**.
  - `ITEMS material=gold_nugget count=1 gear=0 slots=[4:1] nexus=0`.

### LINES AT WARN OR ABOVE

**ONE**, after `Done`, and it is vanilla's, not ours, at his login: `[01:43:43] [Server thread/WARN]: BaronVonYeetus moved
too quickly! -92.98635038859541,63.0,-3.475248694277013`. **0** `[Rpg]` lines at WARN or above, the rows and his play
included.

### THE MIRROR LINE OUTSIDE THE TRACE (#477; reported, not bound)

**1** `MIRROR slotchange` line in the whole log, inside SL6R (log line 182, 01:43:49), with the trace on (from the
setup's `DRIVE trace on=true`, line 119, to `RESTORED … trace=false`, line 254). **Outside the trace: 0**, as #477
predicts. (The boot of `116af12a` wrote one at his join and six in his play.)

### THE RESTORE, THE STOP AND THE FILE COMPARISON

- **The restore:** `SELFTEST RUN RESTORED xp=13 cell=mage/fire gamemode=SURVIVAL held=0 mana=100.0 trace=false …` and
  `SELFTEST RUN HEALTH saved=54.200 customHP=100.000/100.000 wrote=none`. READ (`SelfTestSnapshot.healthToRestore`): the
  restore writes `min(saved, max)` only when it RAISES him, so it never deals him damage; he stood at 100 after the setup's
  `rpg heal`, above the 54.2 he began with, so nothing was written.
- **After DONE, his play (not a gate; binds nothing):** `/rpg give slingshot`, `/give BaronVonYeetus
  minecraft:gold_nugget 64`, `/gamemode creative`, `/gamemode survival`.
- **The stop:** his `/stop` at 01:44:59; `Stopping server`, `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`, `Saving players`,
  `Saving worlds`. `java.exe` **0**. **Step 9a:** CC started no `tail` of its own; the console feeder read 1, was
  stopped, and `ps -e | awk '$NF=="/usr/bin/tail"' | wc -l` → **0**.
- **The file comparison** (`diff -rq` against `rpg-run-backups\2026-12-07-pre-slingshot-r2`; writes nothing; the backup
  kept, world 194 / Rpg 254 files):
  - `plugins\Rpg`: **1** file differs, his profile: **`"starEnabled": true`**, **`"level": 1`**, **`"lifetimeXp": 13`**,
    `"nexusSlot": 8`, all unchanged; moved: `lastSeenEpochMillis`, and `health` 53.4 → 95.2 (the setup's heal raised it; the
    restore never lowers it; his play after DONE). His discoveries file is unchanged.
  - `world`: **22** files differ: the four overworld region and four entity files, `level.dat`/`level.dat_old`, the
    dimensions' `raids.dat`, `weather.dat`, `world_clocks.dat`, `level_overrides.dat`, and his player data and stats.

**Status line, appended 2026-12-07: RUN on `631151b6`; R0 as predicted; SL6R and SL10 as predicted, every clause; for the
seat to rule. No merge.**
