# GATE — THE SLINGSHOT, ITS AMMUNITION, THE NEXUS ALWAYS ON, THE MIRROR ON A HELD-ITEM CHANGE (2026-12-06)

**Status: NOT RUN.** Written 2026-12-06 on `slingshot/h-gate`, before any boot, from the seat's brief of 2026-12-06. Editable
until the seat approves its boot; FROZEN from that approval (`gate-rows.md`). The scenario is
`paper/src/main/resources/selftest/GATE-slingshot.yml`. The reads behind it are `docs/accounts/slingshot-reads.md`.

**Game mode: SURVIVAL**, every row (the pad's rule). **One player online. Typed alone.**

**The stack, each branch on the one before, on #467 (`docs/ranger-rework-notes`):**

| PR | branch | tier | rows here |
|---|---|---|---|
| #468 | `slingshot/a-nexus-always-on` | FULL (1: `RpgListeners`, `paper/**/profile/**`) | NX1, MR1 |
| #469 | `slingshot/b-clash-tool` | LIGHT | none (a script and a doc) |
| #470 | `slingshot/c-type-ammo-pick` | FULL (5: a new content kind) | SL5, SL6, SL8 read the pick; R0e reads the Loaded line |
| #471 | `slingshot/d-release-shot` | FULL (1, 4) | SL1 to SL4, SL9, SH1 |
| #472 | `slingshot/e-effects` | FULL (1, 5) | SL7 |
| #473 | `slingshot/f-reads-s8-stop` | LIGHT | none (docs; S8 STOPPED) |
| #474 | `slingshot/g-dev-bow-playtest` | FULL (5: `dev_item` on a weapon) | none: each rule held by a unit test (below) |
| — | `slingshot/h-gate` | LIGHT | this file, its scenario and its R0 script |

**LIGHT PRs, listed by number:** #469, #473, and this one.

## STOPPED (for the seat and Ben)

- **S8, the ammunition's tooltip:** STOPPED, with its options (a) to (d), in `docs/accounts/slingshot-reads.md`. No row.

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

- **The egg's hatch** (a chance: 1 in 8): `AmmoImpactsTest.theEggHatchesOnVanillasTwoRolls` (all 256 pairs of rolls),
  `SlingshotEffectsTest.anEggsShotDamagesPushesAndHatches` and `theEggHatchesByVanillasRollsAndReason`.
- **Amethyst's crit ROLL:** the row SL9 reads its term (`crit=0.100`) on the release line; whether a shot crits is a roll.
  `SlingshotReleaseTest`, `SlingshotContentTest.eachAmmunitionsShotOnTheShippedContent` (crit=0.100), and
  `SlingshotWiringTest.theShotsTermsReachTheSnapshot` (the term reaches the one roll).
- **The recipe (S7) and the clash check (F18):** crafting is a click a run cannot drive. `SlingshotContentTest.theRecipeIsBensTwoByTwo`;
  `scripts/RecipeClash.java`'s reading (#469).
- **The reload input does nothing on a slingshot:** `SlingshotTypeTest.aSlingshotHasNoReload_soTheReloadInputDoesNothing`.
- **Creative spends no ammunition:** this gate is survival. `SlingshotWiringTest.theBowIsTheSpeedsSource_andCreativeSpendsNothing`.
- **The consumable component, the silent sound, the pack model:** what his client draws. `SlingshotWiringTest.theMintWritesTheWindUpAndTheModel`,
  `SlingshotContentTest.theModelScalesItsWindUpToWindTicks`; SH1's ask, and `docs/PLAYTEST.md`.
- **The consume backstop** (an hour's hold): `SlingshotWiringTest.aSlingshotIsNeverConsumed`.
- **The dev bow (S11):** `DevLongBowContentTest` (the Bow but for its four differences; no recipe), `CatalogueListingTest.aDevWeaponIsNeverListed`,
  `BowModelsTest`. Its feel is a PLAYTEST line.
- **The Settings screen has no star switch:** `SettingsMenuLayoutTest`; `docs/PLAYTEST.md`.
- **A star returning on JOIN or RESPAWN:** a run cannot rejoin or respawn him. NX1 reads the beat's heal, the same
  `NexusSlots.converge` and the same `MenuSafety.give`; `NexusAlwaysOnTest.joinAndRespawnConvergeTheStarUnconditionally`
  holds that the join and respawn paths call it with no condition.

## WHAT BEN TYPES, AND THE ONE ROW THAT ASKS FOR HIS HANDS

After "R0 passed", log in and type, alone: **`/rpg selftest slingshot`**. Stand still and watch until SH1.

**SH1 is the one exception to "a row asks nothing of his hands"**, a per-gate ruling from the seat's brief of 2026-12-06 (as
GATE-ranger-rework's RH1 was). The run gives him the Slingshot and 3 iron nuggets in his off hand. A gold line tells him:
*"Hold right-click with the Slingshot until it is fully wound, then let go once. Then stand still."* Do that; the row waits
200 ticks (10 s). **Then the gate's ONE ask: "Did the Slingshot pull back while you held right-click? (yes / no)"**, answered
in chat. Then type `/stop` when told the run ended.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the eight branches (a to h), each EQUAL to what the seat diffed; CI green on
   each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing; `git rev-parse HEAD` equals
   `slingshot/h-gate`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg`, to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`
   named for the boot's date and `-pre-slingshot`, with their file and copy counts. `run\logs\latest.log` copied to the
   scratchpad (R0e's reference), with its first line and its `[Rpg] Build:` line quoted.
5. The world's saved difficulty, time and weather; config `dev-pack-on-join: true`; no `run\rpgfight`.
6. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
7. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a). The feed file is the start mark. The deployed jar's mtime must be
   NEWER than the mark; then `latest.log`'s first-line time is read; all three are recorded before any other line.
8. R0 read, including R0k's parse check, with 0 players online; **"R0 PASSED" in its own message**; his first `joined the
   game` time reported beside it.
9. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` named and stopped first, then the feeder
   stopped and counted (step 9a). The run's `SELFTEST RUN CAPTURED` and `RESTORED` lines compared field by field.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

*(Copied from GATE-ranger-rework's R0 as it PASSED on the boot of `cad9f5cb`, 2026-12-05, with its dated correction applied:
**the parse check binds the COUNT of errors, not their position**. R0d, R0e, R0f and R0k are this gate's own.)*

- **R0a, THE SERVER:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing
  API version 26.3.build.273-stable)`. **Named absence:** no line naming `26.1.2`.
- **R0b, PACKETEVENTS:** `[packetevents] Loading server plugin packetevents v2.14.0`; **no line names `2.13.0`.**
- **R0c:** `[Rpg] Build: <sha>`, `slingshot/h-gate`'s head, shortened; not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs\gates\GATE-slingshot-r0b.ps1` on the DEPLOYED jar:
  - **17 `PRESENT`, 0 `ABSENT`**: a marker for each code PR (a, c, d, e, g) and the two scenario rows;
  - **then 3 `ABSENT`, 0 `PRESENT`**: `QuiverWarning.class` (deleted, S9); the Settings star switch's text; a `craft_result`
    on the dev bow;
  - **then 3 `PRESENT`** (controls: `bow.yml`'s `draw_ticks: 20` and `craft_result: bow`; the stone's switch text);
  - **25 lines** (the two separators included).
  - **EXECUTED OFFLINE 2026-12-06** on `paper/target/rpg-0.1.0-SNAPSHOT.jar`, packaged by `./mvnw clean package` from this
    branch's tree (suite green): **17 PRESENT and 0 ABSENT; then 3 ABSENT and 0 PRESENT; then 3 PRESENT and 0 ABSENT; 25
    lines.** The FIRST run read the dev bow's `craft_result` marker PRESENT: the bare word matched the file's own comment ("It
    declares NO craft_result"), prose about the key. The marker is now the key at a line start (`\ncraft_result:`),
    controlled PRESENT on `bow.yml` in the same jar. Re-run on the deployed jar.
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and `Catalogue:`
  line compared WHOLE (timestamps stripped, sorted, `diff`) against the scratchpad copy of the previous boot's log (carried
  state 4). **PREDICTED, the only moves:**
  - the long `Loaded … abilities, …` line: **`weapons` +2** (the Slingshot and the dev bow; 33) and **`recipes` +1** (10);
    every other field unchanged;
  - **NEW: `Loaded 8 ammo type(s) covering 23 item(s)`** (`AmmoContentTest.theShippedEntriesAreBensEightExactly`);
  - **`Custom recipes:` +1 registered and +1 authored**, replaced and refused unchanged;
  - **`Mint-on-craft: 62 indexed, 62 claiming, of 95 gear definitions`** (93 before; `BootCountLinesTest.mintOnCraftIsMeasured`);
  - **`Catalogue:` +1 entry listed** (the Slingshot; the dev bow is not listed) **of +2 gear definitions**;
  - `Convert-on-arrival:` **unchanged** (neither new weapon claims a material; `BootCountLinesTest`).
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 763 scenarios across 83 gates […]`. 751 across 82
  before it, plus this gate's 12 rows; EXECUTED in `SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`, which reads 763.
- **R0g, THE PHAGE SELF-CHECK:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3
  readFor=V_26_3`, at INFO. **Named absence:** no line beginning `UNVERIFIED Phage swell packet`.
- **R0h, NAMED ABSENCES, read before his join, on this boot's log:**
  - **0** lines from our plugin at WARN or above (`WARN]: [Rpg]`, `ERROR]: [Rpg]`, `SEVERE`);
  - **0** stack traces naming our package;
  - **0** lines containing `legacy` or `unsupported` (any case) that name `Rpg` or `rpg-0.1.0`, R0f's own line excluded;
  - **0** each of `Refusing`, `Skipping` (a malformed ammunition file is a `Skipping ammo` line; a refused Ranger weapon a
    `Skipping malformed weapon` line).
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `PROFILE LOADED` lines.
- **R0k, THE PARSE CHECK** (booting.md step 5a): each command below, fed to the console as `execute if entity @s run
  <command>`, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, **and one CONTROL row that must fail:** `execute
  if entity @s run kill @e[type=minecraft:item,x=~-1]`. **PREDICTED, by COUNT (the correction):** both `[Server]` lines;
  **exactly ONE parse error** in the console from `PARSECHECK BEGIN`'s feed to `PARSECHECK END`'s line, wherever it falls
  (GATE-ranger-rework's reading: the control's error was logged BEFORE `PARSECHECK BEGIN`), and it is the control's; no other
  reply. The commands, the distinct ones the scenario sends that GATE-ranger-rework did not:
  - Items into slots: `item replace entity @s weapon.offhand with minecraft:<iron_nugget 3|gold_nugget 2|flint 4|red_dye 2|
    amethyst_shard 2|air>` (6); `item replace entity @s hotbar.3 with minecraft:<iron_nugget 3|red_dye 2>` (2); `item replace
    entity @s hotbar.5 with minecraft:gold_nugget 2`; `item replace entity @s hotbar.8 with minecraft:cobblestone 7`; `item
    replace entity @s hotbar.2 from entity @s weapon.mainhand`; `item replace entity @s weapon.mainhand with minecraft:stick`;
    `item replace entity @s weapon.mainhand from entity @s hotbar.2`.
  - `clear @s minecraft:nether_star`.
  - The sheep: `summon sheep ~5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Color:0b,Tags:["s","selftest"]}`, parsed WHOLE as sent;
    `data get entity @e[tag=s,limit=1] Color`.
  - Ours: `rpg give slingshot`.
- **If R0 fails, STOP. No other reading is readable.**

## THE PAD, THE COORDINATES, SAFETY

- Every row stands him at the pad's own stand (the setup's `pad:` and `preflight: "-2 -12 24 12"`, GATE-ranger-rework's),
  facing east (`tp @s ~ ~ ~ -90 0`). Every mob is summoned 5 blocks east of him, at (5, 0): **inside the preflighted box and
  the pad interior: yes.** No row puts him anywhere else.
- **Every mob is NoAI**: the zombies `t` (300 health) and the sheep `s`. **No row wounds Ben**: nothing here deals him damage.
- Cleanups are bounded to the row's tag: `kill @e[tag=selftest,distance=..64]`.
- **Night** (`time set 18000`, the setup's), so a NoAI zombie does not burn under open sky.
- The shots of SL5, SL6 and SH1 fly at no mob; whatever they land on is the pad. A slingshot shot of an iron or gold nugget
  carries no block effect.

## THE ROWS

**Every hit row's sum, every term named** (`gate-rows.md`):

```
sent    = hitBase x chargeScale x critMultiplier
hitBase = (amount x score/100) x enchantMultiplier + classDamageBonus + weaponLevelDamage
amount  = the Slingshot's base 6 + the ammunition's damage (Ben: "1. Yes": (base + ammo) scaled by the weapon's score)
```

- score **100** (`rpg gearscore set 100`); enchant multiplier **1.0** (`rpg enchant clear`; no damage enchant active);
  class bonus **0** (none granted on this pad); level bonus **0** (level 1, the setup's); charge **1.0** (no force curve on a
  slingshot); crit **1.0** (`rpg critchance -1`; with amethyst's +0.10 the chance is still below 0).
- **The figures are EXECUTED**, not derived here: `SlingshotContentTest.eachAmmunitionsShotOnTheShippedContent`, on the shipped
  `slingshot.yml`, `bow.yml` and `content/ammo/`, through `SlingshotShot.of` and `HitDamage`:
  iron `speed=3.000 bonus=8.000 sent=14.000`; gold `2.250 / 12.000 / 18.000`; flint `6.000 / 4.000 / 10.000`; amethyst
  `3.750 / 9.000 / 15.000, crit=0.100`.

**A row begins from a cleared cooldown:** a slingshot's `draw` binds no cooldown (`ChronosCooldownTableTest`:
`slingshot/draw base=0`), so no row waits for one.

**Lines.** `SLINGRELEASE`, `SLINGSPEND` and `SLINGIMPACT` are under `/rpg mobtrace` (the setup's `trace: on`), as `BOWRELEASE`
is; `MIRROR slotchange` and `NEXUSHEAL` are written always. Each predicted line is READ from the code that writes it:
`SlingshotDraw.releaseLine` (its fields executed in `SlingshotContentTest.theReleaseLinesFields`), `SlingshotDraw.spend`,
`SlingshotImpacts`, `NexusMirror.redrawForSlotChange`, `NexusHealing.healIfMissing`, `SelfTestStaging.itemsLine`
(`SelfTestStagingTest.s12_…`), and the drivers' `DRIVE release` and `STARFIELD` lines.

### SL1 — THE PREDICTION

Staged: the Slingshot held, 3 iron nuggets in his off hand, the zombie `t` at (5, 0); `aim: t`; `release: 12`.

Predicted, in the row:
- **`DRIVE release weapon=slingshot ticks=12`**.
- **`SLINGRELEASE player=<him> weapon=slingshot ticks=12 wind=12 result=shot ammo=iron_nugget item=iron_nugget slot=40
  speed=3.000 bonus=8.000 crit=0.000`** (40 is the off hand).
- **`SLINGSPEND player=<him> slot=40 ammo=iron_nugget before=3 after=2 creative=false matched=true`**: one nugget spent.
- **ONE `PLAYERHIT caster=<him> source=slingshot/draw target=<t> zombie element=kinetic sent=14.000 crit=false
  triggerScore=100`**.

*If the rule is deleted:* the shot's bonus is 0 (`sent=6.000`), or no nugget is spent (`after=3`), or nothing fires.
*Source:* `SlingshotReleaseTest`, `SlingshotContentTest`.

### SL2 — THE PREDICTION

Staged as SL1, its own zombie; `release: 11`.

Predicted, in the row:
- **`DRIVE release weapon=slingshot ticks=11`**.
- **`SLINGRELEASE player=<him> weapon=slingshot ticks=11 wind=12 result=below_wind`**.
- **Named absences, of each kind:** **no `SLINGSPEND` line** (nothing spent) and **no `PLAYERHIT` line**.

*If the rule is deleted:* a shot and a spend, as SL1. *Source:* `SlingshotReleaseTest.belowTheWindUpNothingFires_withOrWithoutAmmunition`.

### SL3 — THE PREDICTION

Staged as SL1, 2 gold nuggets in the off hand; `release: 12`.

Predicted: **`SLINGRELEASE … ticks=12 wind=12 result=shot ammo=gold_nugget item=gold_nugget slot=40 speed=2.250 bonus=12.000
crit=0.000`**; **`SLINGSPEND … slot=40 ammo=gold_nugget before=2 after=1 …`**; **ONE `PLAYERHIT … source=slingshot/draw
target=<t> zombie element=kinetic sent=18.000 crit=false triggerScore=100`**.

*Source:* `SlingshotContentTest`. The speed is a line's field: this row and SL4 read the two speeds (2.250 against 6.000).

### SL4 — THE PREDICTION

Staged as SL1, 4 flints in the off hand; `release: 12`.

Predicted: **`SLINGRELEASE … result=shot ammo=flint item=flint slot=40 speed=6.000 bonus=4.000 crit=0.000`**;
**`SLINGSPEND … slot=40 ammo=flint before=4 after=3 …`**; **ONE `PLAYERHIT … sent=10.000 crit=false triggerScore=100`**.

*Source:* `SlingshotContentTest`.

### SL5 — THE PREDICTION

Staged: 2 gold nuggets in the off hand AND 3 iron nuggets in hotbar slot 3; no target; `release: 12`.

Predicted, by named fields: **`SLINGRELEASE … result=shot ammo=gold_nugget item=gold_nugget slot=40 …`** and
**`SLINGSPEND … slot=40 ammo=gold_nugget before=2 after=1 …`**: the off hand, not the hotbar. (The score is not staged
here; the `bonus=` field is not bound.)

*If the rule is deleted:* `slot=3 ammo=iron_nugget`. *Source:* `AmmoTest.theOffHandComesFirstWhenItHoldsAmmunition`.

### SL6 — THE PREDICTION

Staged: the off hand emptied; 3 iron nuggets in hotbar slot 3 and 2 gold nuggets in slot 5; no target; `release: 12`.

Predicted: **`SLINGRELEASE … result=shot ammo=iron_nugget item=iron_nugget slot=3 …`**; **`SLINGSPEND … slot=3
ammo=iron_nugget before=3 after=2 …`**: left to right.

*If the rule is deleted:* `slot=5`. *Source:* `AmmoTest.elseTheHotbarLeftToRight`.

### SL7 — THE PREDICTION

Staged: 2 red dyes in the off hand; the NoAI sheep `s` at (5, 0), white (`Color:0b`); `aim: s`; `release: 12`.

Predicted, in order:
- **One `REPLY` containing `has the following entity data: 0b`** (white, before).
- **`SLINGRELEASE … result=shot ammo=dye item=red_dye slot=40 speed=3.000 bonus=0.000 crit=0.000`**.
- **`SLINGSPEND … slot=40 ammo=dye before=2 after=1 …`**: the dye is spent.
- **`SLINGIMPACT effect=dye_sheep target=sheep result=dyed colour=white->red`**.
- **One `REPLY` containing `has the following entity data: 14b`** (red, after: `DyeColor.RED`'s wool id).
- **Named absence:** **no `PLAYERHIT` line** in the row: no damage event.

*If the rule is deleted:* a `PLAYERHIT … sent=6.000` (the base alone), or the colour stays `0b`. *Source:*
`SlingshotEffectsTest.aDyesShotCarriesOnlyItsSheepEffect`, `AmmoImpactsTest.aSheepIsDyedOnlyWhenAHandHeldDyeWouldDyeIt`.

### SL8 — THE PREDICTION

Staged: nothing in the off hand; 2 red dyes in hotbar slot 3 only; `release: 12`.

Predicted:
- **`SLINGRELEASE … ticks=12 wind=12 result=no_ammo`**.
- **`REPLY actionbar "You have nothing to shoot -- carry a nugget, an egg, a snowball, flint or an amethyst shard." [gray]`**
  (SEAT PLACEHOLDER wording, `SlingshotNotice`).
- **Named absence:** **no `SLINGSPEND` line**.
- **`ITEMS material=red_dye count=2 gear=0 slots=[3:2] nexus=0`**: the dye untouched.

*If the rule is deleted:* `result=shot ammo=dye slot=3`. *Source:* `AmmoTest.anOffHandOnlyAmmoIsNeverPickedFromStorage_butIsFromTheOffHand`.

### SL9 — THE PREDICTION

Staged as SL1, 2 amethyst shards in the off hand; `release: 12`.

Predicted: **`SLINGRELEASE … ammo=amethyst_shard item=amethyst_shard slot=40 speed=3.750 bonus=9.000 crit=0.100`**: the
crit term reaches the shot; **ONE `PLAYERHIT … sent=15.000 crit=false triggerScore=100`** (the chance -1 + 0.1 is below 0,
so no roll can crit). **Whether a shot at a real chance crits is UNREAD** (above).

*Source:* `SlingshotContentTest` (crit=0.100), `SlingshotWiringTest.theShotsTermsReachTheSnapshot`.

### NX1 — THE PREDICTION

**His Nexus slot is 8** (GATE-ranger-rework's RH1 read `slots=[8:8]`, 2026-12-05; NX1 reads it again first).

Staged: `STAR_FIELD off`; his star cleared; 7 cobblestone put into slot 8. Then a 30-tick wait (three beats).

Predicted, in order:
- **`NEXUS slot=8 material=nether_star amount=1`** (before).
- **`STARFIELD set=off before=<absent|true> wrote=false ok=true`**: his file now says the star is OFF.
- A `REPLY` from `clear` naming 1 item removed (not bound further), and one from `item replace` (not bound).
- **`NEXUS none`** and **`ITEMS material=cobblestone count=7 gear=0 slots=[8:7] nexus=0`** (the staged state).
- **ONE `NEXUSHEAL player=<him> slot=8`** between `STARFIELD set=off` and the last two probes: the beat heals a stored OFF as
  ON (S9). **The waits it can fall in:** the 1-tick wait (the beat is every 10 ticks and its phase is not staged, so 1 in 10)
  or the 30-tick wait. **If it falls before the staged-state probes, those two read the healed state** (`NEXUS slot=8 …
  nether_star`, cobblestone at `[<i>:7]`), and the reader says so: the line order decides which, not a range.
- **`NEXUS slot=8 material=nether_star amount=1`**: the star is back in its slot.
- **`ITEMS material=cobblestone count=7 gear=0 slots=[<i>:7] nexus=0` with `<i>` NOT 8**: the occupant moved to his storage
  (`MenuSafety.give` → `addItem`, READ; INFERRED that `addItem` takes the first empty slot, so `<i>` is expected to be 0).
- **`STARFIELD set=restore before=false wrote=<true, or false if his file said false> ok=true`**.

*If the rule is deleted:* no `NEXUSHEAL` (a stored OFF heals nothing), `NEXUS none`, and the cobblestone stays at `[8:7]`.
*Source:* `NexusHealTest`, `NexusAlwaysOnTest`, `NexusHealWiringTest`.

### MR1 — THE PREDICTION

Staged: a Bow held in slot 0, reloaded with 8 arrows (one `RELOAD` line; 70 ticks); then `probe_nexus` and `dump: held`,
**the marker**: the lines bound below are those AFTER the dump's lines. (Lines BEFORE it, the reload's `MIRROR slotchange`
lines among them, are not counted: a reload re-stamps the bow, and each stamp is a slot change.)

Predicted, before the marker: **`NEXUS slot=8 material=arrow amount=8`**; the dump: **`"Quiver: 8/8"`**.

After the marker, in order:
1. The bow's copy put into hotbar slot 2 (a slot change whose NEW item carries rounds): **ONE `MIRROR slotchange
   player=<him> shown=arrows:8`**; **`NEXUS slot=8 material=arrow amount=8`**.
2. A stick put into the HELD slot (RR3's shape: the held ITEM changes, the held SLOT does not): **ONE `MIRROR slotchange
   player=<him> shown=star`**; **`NEXUS slot=8 material=nether_star amount=1`**: the mirror no longer shows a bow not held.
3. The bow's copy put back into the held slot: **ONE `MIRROR slotchange player=<him> shown=arrows:8`**; **`NEXUS slot=8
   material=arrow amount=8`**.

Each probe is 2 ticks after its change (the redraw hops one tick). *If the rule is deleted:* no `MIRROR slotchange` line,
and step 2's probe reads `material=arrow amount=8` unless the 10-tick beat happens to land between (it writes no line).
*Source:* `QuiverMirrorTest.s10_aSlotChangeRedrawsWhenEitherSideCarriesRounds`, `NexusMirrorWiringTest.s10_…`.

### SH1 — THE PREDICTION

Staged: the Slingshot held, 3 iron nuggets in his off hand; the TELL line; the 200-tick wait; then the ask.

Predicted, in the wait:
- **EXACTLY ONE `SLINGRELEASE player=<him> weapon=slingshot ticks=<h> wind=12 result=<r> …`**: the ticks he held are LOGGED.
  **`result=shot` if `h` ≥ 12** (then `ammo=iron_nugget item=iron_nugget slot=40`), `below_wind` otherwise; the clause reads
  what the line says.
- **If `result=shot`: ONE `SLINGSPEND player=<him> slot=40 ammo=iron_nugget before=3 after=2 creative=false matched=true`.**
- **No `DRIVE release` line**: this release is his, through `PlayerStopUsingItemEvent`, not the driver.
- Then **the ASK**, and his answer in chat. **This is the gate's one ask.**

This row witnesses at once the real event path (the consumable's use → `onStopUsingItem` → `releaseBow` → the slingshot's
handler) and, by his answer, the wind-up he saw. *Source:* `SlingshotWiringTest.theOneReleaseEntryAsksTheSlingshotFirst`.

## FOR THE SEAT, NOT A ROW

- **S8 is STOPPED** (above): the one decision this stack needs from the seat and Ben.
- **`MIRROR slotchange` is written ALWAYS, not under `/rpg mobtrace`** (#468): every shot and every reload of a quiver
  weapon re-stamps it, so each writes a line in normal play. Kept for this gate's witness; the seat may rule it under
  mobtrace in a follow-up.
- **The two findings shared with the Flint Staff** (`unbreaking` grants nothing on a stick; a minted stick weapon is fuel)
  and **the blue and brown eggs**: `docs/accounts/slingshot-reads.md`.

## THE BOOT OF `becb6359`, 2026-12-06 (dated note; appended; nothing above this heading was edited)

**Status, appended: R0 FAILED at R0h on `becb6359`, 2026-12-06. No row was run. Superseded by `GATE-slingshot-R.md`.** No
row is ruled here.

### THE CHECKLIST, AS FAR AS IT WENT (`booting.md`)

- **1.** The seat's approval from origin (the heads below), and Ben's own word in CC's context: "Ready", then "ok" to the
  "booting now" message.
- **2.** Every head EQUAL to the seat's table (`slingshot/h-gate` `becb6359aad5438ec383c3ff29a31b7bc88b9741`); push AND
  pull_request success on every head by its commit, `docs/ranger-rework-notes` included. `git status --porcelain` printed
  nothing; `HEAD` equalled the wire.
- **2a.** `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still
  flagged; the sweep is not blind`; `swept 2382 files … 100 LF, 2282 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is
  mixed.`
- **3.** `java.exe` 0 (no IntelliJ importer running). The backup, a NEW folder, `rpg-run-backups\2026-12-06-pre-slingshot`:
  world 194/194 files, `plugins\Rpg` 243/243. The previous `latest.log` copied (first line `[15:57:38]`, `[Rpg] Build:
  cad9f5cb`). `dev-pack-on-join: true`; no `run\rpgfight`. His profile before the boot: `"starEnabled": true`,
  `"nexusSlot": 8`.
- **4.** "BOOTING NOW" in its own message, with the warning to Ben; the boot started after his "ok".
- **5.** The start mark (the feed file) `19:22:47.90`; the deployed jar `19:24:34.09` (NEWER); `latest.log`'s first line
  `[19:24:35]`; `Done (8.782s)` at `19:24:43`.
- **6.** R0, read with 0 players online:
  - **R0a** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
    26.3.build.273-stable)`; 0 lines naming `26.1.2`. AS PREDICTED.
  - **R0b** `[packetevents] Loading server plugin packetevents v2.14.0`; 0 lines naming `2.13.0`. AS PREDICTED.
  - **R0c** `[Rpg] Build: becb6359`. AS PREDICTED.
  - **R0d NOT RUN** (the boot stopped at R0h).
  - **R0e** AS PREDICTED. Against the previous boot's 11 lines (this boot's 12), the `diff` moved exactly: `31 weapons` →
    `33` and `9 recipes` → `10` in the long `Loaded` line, every other field equal; `Custom recipes: 9 registered, 0
    replaced, 0 refused, of 9 authored (9 minting gear)` → `10 … of 10 authored (10 minting gear)`; NEW `Loaded 8 ammo
    type(s) covering 23 item(s)`; `Mint-on-craft: 62 indexed, 62 claiming, of 93 gear definitions` → `of 95`; `Catalogue:
    97 entries listed of 103 gear definitions` → `98 … of 105`. `Convert-on-arrival:` equal.
  - **R0f** `[Rpg] Selftest: dev server, 763 scenarios across 83 gates […]` (1 line). AS PREDICTED.
  - **R0g** `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`, at INFO; 0 `UNVERIFIED`.
    AS PREDICTED.
  - **R0h DIFFERS.** Predicted 0 lines from our plugin at WARN or above. Read **1**, whole:
    `[19:24:43] [Server thread/WARN]: [Rpg] Recipe 'rpg:slingshot' fits a 2x2 grid, so it can be crafted in a player's own
    inventory -- the one crafting surface that does not mint. Crafted there it hands over a plain 'stick' instead of the
    gear it claims. Make it 3 rows or 3 columns, or accept that the inventory grid is a way to waste the materials.`
    `SEVERE` 0; stack traces naming our package 0; `legacy`/`unsupported` naming us 0; `Refusing` 0; `Skipping` 0.
  - **R0i** `FIGHTWORLD sweep path=…\rpgfight folders=0`; no deleting, no orphan. AS PREDICTED.
  - **R0j** `PROFILE LOADED` 0. AS PREDICTED.
  - **R0k NOT RUN** (the boot stopped at R0h).
- **7.** "R0 PASSED" was NOT sent. CC sent "R0 FAILED. Ben: do NOT log in", and STOPPED.
- **8.** `joined the game`: **0** in the whole log. No player joined.
- **9.** `/stop` through the console feeder at `19:26:36`: `Stopping the server`, `Stopping server`, `[Rpg] Disabling Rpg
  v0.1.0-SNAPSHOT`, `Saving players`, `Saving worlds`. `java.exe` 0 after.
- **9a.** CC started no `tail` of its own. Console feeders before the kill: **1**; after: **0**.

### THE FILE COMPARISON AGAINST THE BACKUP (`diff -rq`, which writes nothing; the backup kept)

- `plugins\Rpg`: only ADDED, by `--refresh-content`: `content/ammo/` (the eight files), `content/recipes/slingshot.yml`,
  `content/weapons/slingshot.yml`, `content/weapons/dev_long_bow.yml`. **His profile file is EQUAL** (no player joined).
- `world`: only the boot's own save files differ: `level.dat`, `level.dat_old`, and per dimension `raids.dat`,
  `weather.dat` (overworld), `world_clocks.dat` (the end, the nether) and `paper/level_overrides.dat`. No region file.

### THE SEAT'S RULING OF 2026-12-06, RECORDED

- **The STOP was right.** The line is a real defect: Ben's 2x2 recipe can be made in the player's own 2x2 grid, which does
  not mint, so it would hand over a plain stick and consume the string and leather. The seat approved the stack without
  reading the registrar's rule: the seat's error.
- **This gate is not edited**; this note and the status line are appended.
- **The fix, ruled (b):** Ben's recipe stays as he drew it. In the player's OWN crafting grid, a recipe of ours whose result
  must be minted shows NO RESULT, so nothing can be taken and nothing is consumed; every surface that mints today is
  unchanged. A rule on the surface, for every recipe of ours, never a special case by id. Its own PR, inserted below the
  gate. OPEN FOR BEN, reversible: the other fix is a 3-wide recipe.
- **A new gate file, last: `GATE-slingshot-R.md`**, NOT RUN, carrying this gate's rows whole, plus CR1 and CR2 if existing
  drivers can read them. This gate's scenarios stay in the index as history.
