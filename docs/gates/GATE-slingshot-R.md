# GATE — THE SLINGSHOT, RE-RUN: GATE-slingshot'S ROWS AND THE OWN-GRID RULE (2026-12-06)

**Status: NOT RUN.** Written 2026-12-06 on `slingshot/h-gate`, before any boot, from the seat's ruling of 2026-12-06 after
`GATE-slingshot.md`'s boot of `becb6359` FAILED R0 at R0h (that file's dated note). Editable until the seat approves its
boot; FROZEN from that approval (`gate-rows.md`). The scenario is `paper/src/main/resources/selftest/GATE-slingshot-r.yml`;
**Ben types `/rpg selftest slingshot-r`** (the index name is lower case, as every gate's is; `SelfTestScenariosTest.docOf`
pairs it with this file). The reads behind it are `docs/accounts/slingshot-reads.md`, and the own-grid READ is
`OwnGridCraft`'s javadoc (#476).

**WHAT IS CARRIED AND WHAT IS NEW.** GATE-slingshot's rows are carried WHOLE (SL1 to SL9, NX1, MR1, SH1 and its one ask),
their predictions unchanged. **New:** CR2 (the Slingshot's recipe at a minting surface yields the minted Slingshot); CR1
(the player's own grid shows nothing) is UNREAD, below. **R0 is restated** for the new heads: R0c, R0d, R0e, R0f, R0h, R0k.
GATE-slingshot's own scenario stays in the index as history; nothing runs it.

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
| #476 | `slingshot/g2-grid-no-mint` | FULL (1: `RpgListeners`; what a player sees) | CR2; CR1 UNREAD; R0h reads the registrar's line |
| #475 | `slingshot/h-gate` | LIGHT | GATE-slingshot (frozen, its R0 failure noted) and this file, its scenario and R0 script |

**LIGHT PRs, listed by number:** #469, #473, and this one.

## STOPPED (for the seat and Ben)

- **S8, the ammunition's tooltip:** STOPPED, with its options (a) to (d), in `docs/accounts/slingshot-reads.md`. No row.

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH

- **The egg's hatch** (a chance: 1 in 8): `AmmoImpactsTest.theEggHatchesOnVanillasTwoRolls` (all 256 pairs of rolls),
  `SlingshotEffectsTest.anEggsShotDamagesPushesAndHatches` and `theEggHatchesByVanillasRollsAndReason`.
- **Amethyst's crit ROLL:** the row SL9 reads its term (`crit=0.100`) on the release line; whether a shot crits is a roll.
  `SlingshotReleaseTest`, `SlingshotContentTest.eachAmmunitionsShotOnTheShippedContent` (crit=0.100), and
  `SlingshotWiringTest.theShotsTermsReachTheSnapshot` (the term reaches the one roll).
- **The recipe (S7) and the clash check (F18):** `SlingshotContentTest.theRecipeIsBensTwoByTwo`; `scripts/RecipeClash.java`'s
  reading (#469). CR2 crafts it through the Recipe Book.
- **CR1, THE PLAYER'S OWN GRID SHOWS NO RESULT FOR IT (#476): UNREAD.** No existing driver can read it. A vanilla command
  can PLACE the three items in his own grid (`item replace entity @s player.crafting.<0-3>`), but no driver reads that grid's
  RESULT slot (`probe_items` and `probe_inventory` read his storage; `dump` reads the held item or our menus), and no click
  driver acts on his own inventory screen (`click` and `shift_click` act on our `Menu` screens), so nothing could take a
  result to show that nothing is consumed. **What the driver lacks:** a probe of `getOpenInventory().getTopInventory()`'s
  result slot when it is the `CRAFTING` view. Not built in this stack (the seat's ruling). Held by `OwnGridCraftTest` (the
  rule, its surfaces, its predicate shared with the Crafter, and its place in `onPrepareCraft` with a body that clears the
  result), and the READ in `OwnGridCraft`'s javadoc. `docs/PLAYTEST.md` asks Ben to try it.
- **The crafting TABLE's own screen:** reaching it is a block click a run cannot stage. CR2 reads the Recipe Book, whose
  commit is the same `Bukkit.craftItemResult(matrix, world, player)` (a vanilla 3x3: `WORKBENCH`, READ) as the table's menu.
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

After "R0 passed", log in and type, alone: **`/rpg selftest slingshot-r`**. Stand still and watch until SH1.

**SH1 is the one exception to "a row asks nothing of his hands"**, a per-gate ruling from the seat's brief of 2026-12-06 (as
GATE-ranger-rework's RH1 was). The run gives him the Slingshot and 3 iron nuggets in his off hand. A gold line tells him:
*"Hold right-click with the Slingshot until it is fully wound, then let go once. Then stand still."* Do that; the row waits
200 ticks (10 s). **Then the gate's ONE ask: "Did the Slingshot pull back while you held right-click? (yes / no)"**, answered
in chat. Then type `/stop` when told the run ended.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for the nine branches (a to h, and g2), each EQUAL to what the seat diffed; CI green on
   each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing; `git rev-parse HEAD` equals
   `slingshot/h-gate`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0.
4. **The backup:** `run\world` and `run\plugins\Rpg`, to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`
   named for the boot's date and `-pre-slingshot-r` (a NEW folder; `-pre-slingshot` is kept), with their file and copy counts. `run\logs\latest.log` copied to the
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
- **R0c:** `[Rpg] Build: <sha>`, `slingshot/h-gate`'s NEW head (after #476 and this file), shortened; not `-dirty`, not
  `unknown` (UNBOUND: STOP). Not `becb6359`.
- **R0d, THE JAR'S BYTES:** `powershell -File docs\gates\GATE-slingshot-R-r0b.ps1` on the DEPLOYED jar:
  - **20 `PRESENT`, 0 `ABSENT`**: a marker for each code PR (a, c, d, e, g, and 7b: `OwnGridCraft.class` and the
    registrar's INFO words) and three scenario rows of this gate's own file (`NX1:`, `SH1:`, `CR2:`);
  - **then 4 `ABSENT`, 0 `PRESENT`**: `QuiverWarning.class` (deleted, S9); the Settings star switch's text; a `craft_result`
    key on the dev bow; **the registrar's old WARN words** (`Make it 3 rows or 3 columns`);
  - **then 3 `PRESENT`** (controls: `bow.yml`'s `draw_ticks: 20` and `craft_result: bow`; the stone's switch text);
  - **29 lines** (the two separators included).
  - **EXECUTED OFFLINE 2026-12-06** on `paper/target/rpg-0.1.0-SNAPSHOT.jar`, packaged by `./mvnw clean package` from this
    branch's tree (suite green): **20 PRESENT and 0 ABSENT; then 4 ABSENT and 0 PRESENT; then 3 PRESENT and 0 ABSENT; 29
    lines.** **The control for #476's two markers**, the same script on `becb6359`'s jar (still in `run\plugins`): `ABSENT
    OwnGridCraft.class … 'mintedRecipeOfOurs'` and `PRESENT RecipeRegistrar.class … 'Make it 3 rows or 3 columns'`, so both
    markers can read the other way. Re-run on the deployed jar.
- **R0e, THE CONTENT COUNTS:** every `Loaded …`, `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:` and `Catalogue:`
  line compared WHOLE (timestamps stripped, sorted, `diff`) against the scratchpad copy of the previous boot's log (carried
  state 4). **The previous boot is `becb6359`'s** (GATE-slingshot, 2026-12-06), which already loaded this stack's content.
  **PREDICTED: no line moves.** #476 adds and removes no content file. (Against the boot before that, `cad9f5cb`, the
  moves would be GATE-slingshot's R0e as it read: weapons 31 → 33, recipes 9 → 10, the ammo line new, Mint-on-craft 93 → 95,
  Catalogue 97 → 98 of 103 → 105.)
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 776 scenarios across 84 gates […]`. 763 across 83
  before it (GATE-slingshot's 12 rows stay in the index as history), plus this gate's 13 rows; EXECUTED in
  `SelfTestScenariosTest.theScenariosAreExactlyTheCoreRows`, which reads 776.
- **R0g, THE PHAGE SELF-CHECK:** exactly one `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3
  readFor=V_26_3`, at INFO. **Named absence:** no line beginning `UNVERIFIED Phage swell packet`.
- **R0h, NAMED LINES AND NAMED ABSENCES, read before his join, on this boot's log:**
  - **ONE `[Rpg] Recipe 'rpg:slingshot' fits a 2x2 grid; the player's own grid shows no result for it, so it is made at a
    crafting table only.` at INFO** (the registrar's line, #476; `OwnGridCraftTest.theRegistrarsShapeNoteOnEveryShippedRecipeIsNeverAWarn`
    computes exactly this one note for the shipped recipes);
  - **0** lines containing `Make it 3 rows or 3 columns` (the old WARN);
  - **0** lines from our plugin at WARN or above (`WARN]: [Rpg]`, `ERROR]: [Rpg]`, `SEVERE`);
  - **0** stack traces naming our package;
  - **0** lines containing `legacy` or `unsupported` (any case) that name `Rpg` or `rpg-0.1.0`, R0f's own line excluded;
  - **0** each of `Refusing`, `Skipping`.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j, BEFORE HIS JOIN:** **0** `PROFILE LOADED` lines.
- **R0k, THE PARSE CHECK** (booting.md step 5a): each command below, fed to the console as `execute if entity @s run
  <command>`, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, **and one CONTROL row that must fail:** `execute
  if entity @s run kill @e[type=minecraft:item,x=~-1]`. **PREDICTED, by COUNT:** both `[Server]` lines; **exactly ONE parse
  error** in the console from `PARSECHECK BEGIN`'s feed to `PARSECHECK END`'s line, wherever it falls, and it is the
  control's; no other reply. **The commands: every distinct one this scenario sends that GATE-ranger-rework's boot parsed
  not** (GATE-slingshot's R0k was NOT RUN, so its commands are listed again):
  - Items into slots: `item replace entity @s weapon.offhand with minecraft:<iron_nugget 3|gold_nugget 2|flint 4|red_dye 2|
    amethyst_shard 2|air>` (6); `item replace entity @s hotbar.3 with minecraft:<iron_nugget 3|red_dye 2>` (2); `item replace
    entity @s hotbar.5 with minecraft:gold_nugget 2`; `item replace entity @s hotbar.8 with minecraft:cobblestone 7`; `item
    replace entity @s hotbar.2 from entity @s weapon.mainhand`; `item replace entity @s weapon.mainhand with minecraft:stick`;
    `item replace entity @s weapon.mainhand from entity @s hotbar.2`.
  - `clear @s minecraft:nether_star`.
  - The sheep: `summon sheep ~5 ~ ~0 {NoAI:1b,PersistenceRequired:1b,Color:0b,Tags:["s","selftest"]}`, parsed WHOLE as sent;
    `data get entity @e[tag=s,limit=1] Color`.
  - CR2's: `give @s minecraft:string 1`; `give @s minecraft:stick 1`; `give @s minecraft:leather 1`.
  - Ours: `rpg give slingshot`; `recipes`; `rpg playerxp set @s 3 levels`.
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

### CR2 — THE PREDICTION

**The Slingshot's recipe at a surface that mints yields the minted Slingshot** (#476: the own-grid rule leaves every minting
surface unchanged). The driver is GATE-boltor-recipe's BR1 route, READ: `/recipes` opens the Recipe Book
(`RecipeBrowserMenu`), what he can craft now out of his inventory; `click` matches an icon by its plain name's prefix and
crafts once through `InventoryCraft.craft` → `commitCraft`, whose server match goes through `Bukkit.craftItemResult(matrix,
world, player)`, a vanilla 3x3 (`WORKBENCH`, READ), the same commit the table's menu uses.

Staged: level 3 (the Crafting screens unlock there: `rpg playerxp set @s 3 levels`, wait 20); his hand empty; exactly 1
string, 1 stick, 1 leather (his storage cleared by `clear_inventory` first). After the craft, level 1 again (wait 40), so SH1
and anything after read level 1.

Predicted, in order:
- **`INVENTORY slingshot slots=[]`**; **`ITEMS material=string count=1 gear=0 slots=[<i>:1] nexus=0`** (before).
- `dump: menu`: **`SCREEN RecipeBrowserMenu …`** with **a `SLOT <s> STICK name="Slingshot" …` line**.
- **EXACTLY ONE `CRAFT minted player=<him> weapon=slingshot material=stick score=<T>`**, and no other `CRAFT` line.
- **`INVENTORY slingshot slots=[<one slot>x1]`**: the minted Slingshot.
- **`ITEMS material=string count=0 gear=0 slots=[] nexus=0`**, **`ITEMS material=leather count=0 gear=0 slots=[] nexus=0`**:
  the ingredients spent once.
- **`ITEMS material=stick count=1 gear=1 slots=[<the same slot>:1] nexus=0`**: the only stick left is the minted Slingshot
  (its base is a stick, and `gear=1` says it is ours); the plain stick was spent.

*If the rule had blocked the minting surface too:* no `CRAFT minted` line, the three ingredients untouched, `gear=0`.
*Source:* `OwnGridCraftTest.everySurfaceThatMintsTodayIsUnchanged`; `CraftMintLineTest` (the line, word for word);
GATE-boltor-recipe BR1's route.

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

- **The Slingshot is table-only** in effect (#476, the seat's ruling (b)): OPEN FOR BEN, reversible (the other fix is a
  3-wide recipe).
- **CR1 is UNREAD** for want of a driver that reads the player's own grid's result slot; the seat ruled no new driver in
  this stack.

- **S8 is STOPPED** (above): the one decision this stack needs from the seat and Ben.
- **`MIRROR slotchange` is written ALWAYS, not under `/rpg mobtrace`** (#468): every shot and every reload of a quiver
  weapon re-stamps it, so each writes a line in normal play. Kept for this gate's witness; the seat may rule it under
  mobtrace in a follow-up.
- **The two findings shared with the Flint Staff** (`unbreaking` grants nothing on a stick; a minted stick weapon is fuel)
  and **the blue and brown eggs**: `docs/accounts/slingshot-reads.md`.

## READINGS — THE BOOT OF `116af12a`, 2026-12-06 (appended; nothing above is edited)

**Status: RUN 2026-12-06 on `116af12a`. Every clause below is reported as it read; none is ruled here.** The seat rules
each that differs.

### THE BOOT, TICKED (`booting.md`)

1. The seat's approval from origin (2026-12-06, the re-boot ruling); Ben's "ready" in CC's context.
2. Every head EQUAL to the seat's table (`slingshot/h-gate` `116af12abbd8`); push and pull_request `success` on every PR
   head, `master` push `success`. `git status --porcelain` empty; `HEAD` = `116af12abbd8be3b7c853bf1f93379cb75e24739` = origin.
2a. `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still
   flagged; the sweep is not blind`; `swept 2387 files in the WORKING TREE (tracked + untracked, ignores honoured): 98
   LF, 2289 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is mixed.` (read whole from a file, before the backup).
3. `java.exe` 0; NEW backup `rpg-run-backups\2026-12-06-pre-slingshot-r`: world 194/194, `plugins\Rpg` 254/254 (the
   failed boot's `-pre-slingshot` kept); previous `latest.log` (first line `[19:24:35]`, `Build: becb6359`) copied for
   R0e; `dev-pack-on-join: true`; no `run\rpgfight`. His profile before: `"starEnabled": true`, `"nexusSlot": 8`,
   `"level": 1`, `"lifetimeXp": 712641`.
4. "BOOTING NOW" sent in its own message, with "Ben: do NOT log in until I tell you R0 passed"; the boot after Ben's
   "ok" to it.
5. Start mark (the feed file) **20:46:01.93**; deployed jar **20:47:50.90** (newer); `latest.log`'s first line
   **`[20:47:52]`** (after the jar); `Done (9.614s)` at **20:48:01**, in that file.
5a/6. R0 below, read with **0** `joined the game` and **0** `PROFILE LOADED`.
7. "R0 PASSED" sent in its own message at the last R0 line's reading (20:48:29 log time).
8. His first `joined the game`: **20:59:21**, after R0 (last R0 line 20:48:29).

### R0 — AS PREDICTED

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`; `26.1.2`: 0 lines.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`; `2.13.0`: 0 lines.
- **R0c:** `[Rpg] Build: 116af12a`.
- **R0d:** on the deployed jar: 20 PRESENT / 0 ABSENT; 4 ABSENT / 0 PRESENT; 3 PRESENT / 0 ABSENT; 29 lines.
- **R0e:** 12 lines each side; `diff` against `becb6359`'s boot: no output, exit 0. No line moved.
- **R0f:** `[Rpg] Selftest: dev server, 776 scenarios across 84 gates […]`.
- **R0g:** `[Rpg] Phage swell packet: index=16 type=int typeId=1 server=V_26_3 readFor=V_26_3`; `UNVERIFIED`: 0.
- **R0h:** ONE `[Rpg] Recipe 'rpg:slingshot' fits a 2x2 grid; the player's own grid shows no result for it, so it is made
  at a crafting table only.` at INFO; `Make it 3 rows or 3 columns`: 0; `[Rpg]` WARN/ERROR: 0; `SEVERE`: 0; traces
  naming our package: 0; legacy/unsupported naming us: 0; `Refusing`: 0; `Skipping`: 0.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`; `deleting`/`orphan`: 0.
- **R0j:** `PROFILE LOADED`: 0.
- **R0k:** 44 distinct commands (every `cmd:` of the scenario) under the guard. Both `[Server] PARSECHECK` lines at
  20:48:29; **exactly ONE parse reply in the whole log after `Done`**, the control's: `Expected double` /
  `...ft:item,x=~-1]<--[HERE]`, logged just before `PARSECHECK BEGIN` (as on GATE-ranger-rework's boot; within this
  clause's "wherever it falls"). No other reply. **All 44 parsed.**

### THE ROWS

Every row ran START to DONE (`selftest=116af12a`), 20:59:28 to 21:00:23. `SELFTEST RUN FINISHED` at 21:00:23.

- **SL1: as predicted.** `DRIVE release weapon=slingshot ticks=12`; `SLINGRELEASE … ticks=12 wind=12 result=shot
  ammo=iron_nugget item=iron_nugget slot=40 speed=3.000 bonus=8.000 crit=0.000`; `SLINGSPEND … slot=40 ammo=iron_nugget
  before=3 after=2 creative=false matched=true`; ONE `PLAYERHIT … source=slingshot/draw target=<t> zombie element=kinetic
  sent=14.000 crit=false triggerScore=100`.
- **SL2: as predicted.** `DRIVE release weapon=slingshot ticks=11`; `SLINGRELEASE … ticks=11 wind=12 result=below_wind`;
  no `SLINGSPEND`, no `PLAYERHIT`.
- **SL3: as predicted.** `… result=shot ammo=gold_nugget item=gold_nugget slot=40 speed=2.250 bonus=12.000 crit=0.000`;
  `SLINGSPEND … before=2 after=1`; ONE `PLAYERHIT … sent=18.000 crit=false triggerScore=100`.
- **SL4: as predicted.** `… ammo=flint item=flint slot=40 speed=6.000 bonus=4.000 crit=0.000`; `SLINGSPEND … before=4
  after=3`; ONE `PLAYERHIT … sent=10.000 crit=false triggerScore=100`.
- **SL5: as predicted.** `… result=shot ammo=gold_nugget item=gold_nugget slot=40 …`; `SLINGSPEND … slot=40
  ammo=gold_nugget before=2 after=1 …`: the off hand, not the hotbar.
- **SL6: DIFFERS.**
  - Predicted: `SLINGRELEASE … result=shot ammo=iron_nugget item=iron_nugget slot=3 …`; `SLINGSPEND … slot=3
    ammo=iron_nugget before=3 after=2 …`.
  - Read: `SLINGRELEASE player=BaronVonYeetus weapon=slingshot ticks=12 wind=12 result=shot ammo=gold_nugget
    item=gold_nugget slot=1 speed=2.250 bonus=12.000 crit=0.000`; `SLINGSPEND player=BaronVonYeetus slot=1
    ammo=gold_nugget before=1 after=0 creative=false matched=true`.
  - What slot 1 held, READ (not ruled): each row's `rpg critchance -1` mints the `crit_chance_boost_TEMP` dev item
    (`RpgCommand`, reply `Gave crit_chance_boost_TEMP (+-1.0 -> 0% crit rate)`), whose base is `Material.GOLD_NUGGET`
    (`CritModifierItems.CHANCE_MATERIAL`), into the first empty slot after the Slingshot in slot 0. `AmmoPick.Slot.ours`
    excludes only our gear keys and the Nexus tag, so the pick took that dev item, left of the staged iron in slot 3,
    and spent it (`after=0`). In SL1 to SL5, SL7 and SL9 the off hand held ammunition, so the pick never reached slot 1;
    SL8 staged only dye, which storage never yields. The left-to-right order itself read as the rule says (slot 1 before
    slot 3).
- **SL7: as predicted.** `REPLY "Sheep has the following entity data: 0b"`; `SLINGRELEASE … result=shot ammo=dye
  item=red_dye slot=40 speed=3.000 bonus=0.000 crit=0.000`; `SLINGSPEND … slot=40 ammo=dye before=2 after=1 …`;
  `SLINGIMPACT effect=dye_sheep target=sheep result=dyed colour=white->red`; `REPLY "Sheep has the following entity data:
  14b"`; no `PLAYERHIT`.
- **SL8: as predicted.** `SLINGRELEASE … ticks=12 wind=12 result=no_ammo`; `REPLY actionbar "You have nothing to shoot --
  carry a nugget, an egg, a snowball, flint or an amethyst shard." [gray]`; no `SLINGSPEND`; `ITEMS material=red_dye
  count=2 gear=0 slots=[3:2] nexus=0`.
- **SL9: as predicted.** `… ammo=amethyst_shard item=amethyst_shard slot=40 speed=3.750 bonus=9.000 crit=0.100`;
  `SLINGSPEND … before=2 after=1`; ONE `PLAYERHIT … sent=15.000 crit=false triggerScore=100`.
- **NX1: as predicted.** `NEXUS slot=8 material=nether_star amount=1`; `STARFIELD set=off before=true wrote=false
  ok=true`; `REPLY "Removed 1 item(s) from player BaronVonYeetus"`; `NEXUS none`; `ITEMS material=cobblestone count=7
  gear=0 slots=[8:7] nexus=0`; ONE `NEXUSHEAL player=BaronVonYeetus slot=8`; `NEXUS slot=8 material=nether_star
  amount=1`; `ITEMS material=cobblestone count=7 gear=0 slots=[0:7] nexus=0`; `STARFIELD set=restore before=false
  wrote=true ok=true`.
  - **REPORTED: where `NEXUSHEAL` fell:** in the 30-tick wait, AFTER the staged-state probes (`NEXUS none` and
    `slots=[8:7]` read the staged state). **The slot the cobblestone moved to: 0.**
- **MR1: as predicted.** Before the marker: `NEXUS slot=8 material=arrow amount=8`; the dump `"Quiver: 8/8"`. After it:
  (1) ONE `MIRROR slotchange player=BaronVonYeetus shown=arrows:8`, `NEXUS slot=8 material=arrow amount=8`; (2) ONE
  `MIRROR slotchange … shown=star`, `NEXUS slot=8 material=nether_star amount=1`; (3) ONE `MIRROR slotchange …
  shown=arrows:8`, `NEXUS slot=8 material=arrow amount=8`.
- **CR2: as predicted.** `INVENTORY slingshot slots=[]`; `ITEMS material=string count=1 gear=0 slots=[0:1] nexus=0`;
  `SCREEN RecipeBrowserMenu title="Recipes"` with `SLOT 0 STICK name="Slingshot" …`; EXACTLY ONE `CRAFT minted
  player=BaronVonYeetus weapon=slingshot material=stick score=100` (1 `CRAFT` line in the row); `INVENTORY slingshot
  slots=[0x1]`; `ITEMS material=string count=0 gear=0 slots=[] nexus=0`; `ITEMS material=leather count=0 gear=0 slots=[]
  nexus=0`; `ITEMS material=stick count=1 gear=1 slots=[0:1] nexus=0`.
  - **REPORTED: CR2's slot 0, score 100.**
- **SH1: DIFFERS.**
  - Predicted: EXACTLY ONE `SLINGRELEASE … ticks=<h> wind=12 result=<r> …`.
  - Read: **SIX**, all his (no `DRIVE release` line in the row: as predicted):
    - `SLINGRELEASE player=BaronVonYeetus weapon=slingshot ticks=23 wind=12 result=shot ammo=iron_nugget item=iron_nugget
      slot=40 speed=3.000 bonus=8.000 crit=0.000` → `SLINGSPEND … slot=40 ammo=iron_nugget before=3 after=2
      creative=false matched=true`
    - `… ticks=24 … result=shot …` → `SLINGSPEND … before=2 after=1 …`
    - `… ticks=13 … result=shot …` → `SLINGSPEND … before=1 after=0 …`
    - `… ticks=9 wind=12 result=below_wind`
    - `… ticks=5 wind=12 result=below_wind`
    - `… ticks=4 wind=12 result=below_wind`
  - **REPORTED: the ticks Ben held: 23, 24, 13, 9, 5, 4.** The first release, `ticks=23`, `result=shot`, reads as the
    clause's single-release case would have; every shot spent exactly one nugget.
  - **The ask:** `SELFTEST slingshot-r SH1 ASK 1 question="Did the Slingshot pull back while you held right-click? (yes /
    no)" answer="Yes" ticks=303`. **Ben's answer, verbatim: `Yes`.**

### LINES AT WARN OR ABOVE

**0** lines at WARN, ERROR or SEVERE in the whole log after `Done (9.614s)`, the rows and his play after DONE included.

### THE MIRROR LINE'S COUNT (ruling 4)

**16** `MIRROR slotchange` lines in the boot's log: **1** before SL1 (his join), **9** inside the rows (SL1 to SH1), **6**
after `SELFTEST RUN FINISHED` (his play). The finding stands for the next stack; nothing here changes it.

### THE RESTORE, THE STOP AND THE FILE COMPARISON

- **The restore:** `SELFTEST RUN RESTORED xp=712641 cell=mage/fire gamemode=SURVIVAL held=1 mana=100.0 trace=false …`
  and `SELFTEST RUN HEALTH saved=350.000 customHP=350.000/350.000 wrote=350.000`, 21:00:23. `NX1`'s `STARFIELD
  set=restore before=false wrote=true ok=true` put his star field back.
- **After DONE, his play (not a gate; binds nothing):** `/rpg give slingshot`, `/gamemode creative` then `survival`,
  three `/rpg spawn knell`, `/rpg spawn sheep`, `/rpg playerxp set BaronVonYeetus 1 level` (21:02:39), and `/give`s of
  amethyst shards, snowballs, red and blue dye, cooked beef and flint. Two reconnects (21:01:29, 21:07:40). Under the
  restored `trace=false` no `SLING*` line is written.
- **The stop:** his `/stop` at 21:08:42 (one `//stop` at 21:08:40 first; no reply to it is logged); `Stopping server`, `[Rpg]
  Disabling Rpg v0.1.0-SNAPSHOT`, `Saving players`, `Saving worlds`, every world's chunks saved. `java.exe` **0**.
  **Step 9a:** CC started no `tail` of its own; the console feeder stopped; `ps -e | awk '$NF=="/usr/bin/tail"' | wc -l`
  → **0**.
- **The file comparison** (`diff -rq` against `rpg-run-backups\2026-12-06-pre-slingshot-r`; writes nothing; the backup
  kept, world 194 / Rpg 254 files):
  - `plugins\Rpg`: **2** files differ. His profile: **`"starEnabled": true`** (unchanged), **`"level": 1`** (unchanged),
    `"nexusSlot": 8` (unchanged); moved: `lastSeenEpochMillis`; **`lifetimeXp` 712641 → 13** (his own `/rpg playerxp
    set … 1 level` in play, after the restore had written 712641); `health` 350.0 → 53.4 (play). His discoveries:
    `"slingshot"` added.
  - `world`: **24** files differ: the four overworld region and four entity files, `level.dat`/`level.dat_old`, the
    dimensions' `raids.dat`, `weather.dat`, `world_clocks.dat`, `level_overrides.dat`, `random_sequences.dat`, and his
    player data, advancements and stats. The rows and his play both ran in the overworld; the comparison cannot
    separate the two.

**Status line, appended 2026-12-06: RUN on `116af12a`; R0 as predicted; 11 rows as predicted, SL6 and SH1 DIFFER (above); for the seat to rule. No merge.**

## THE SEAT'S RULING ON THESE READINGS, 2026-12-06 (appended; nothing above is edited)

- **R0: PASS.** **SL1 to SL5, SL7, SL8, SL9, NX1, MR1, CR2: PASS**, every clause. The ask: Ben's "Yes". The REPORTED
  values stand as given above.
- **SL6: FAILED, A BEHAVIOUR FAILURE.** An item of ours on an ammunition material (the `crit_chance_boost_TEMP` dev item,
  a GOLD_NUGGET) was fired and consumed. The seat's fork ruling F16 was "ammunition by material AND carrying none of our
  keys"; the build excluded gear and the Nexus item only (`CraftMatrixScreen.neverAnIngredient`), and the seat accepted
  that diff (the seat's error, in its own words). **Fixed by #477** (`slingshot/g3-plain-ammo`: the Slingshot fires only
  an item that carries no key of ours, at the pick and at the spend). **Re-run as SL6R in `GATE-slingshot-R2.md`.**
- **SH1: A WRONG PREDICTION; THE GAME WAS RIGHT. CLOSED BY THIS NOTE, NO RE-RUN** (`gate-rows.md`, a failed clause).
  - Predicted: EXACTLY ONE `SLINGRELEASE`. Read: six (above). The clause bound Ben's hands, not the rule.
  - **The source that shows the game right, EXECUTED:** `SlingshotReleaseTest.belowTheWindUpNothingFires_withOrWithoutAmmunition`
    (11 ticks against a wind-up of 12, and 0: `BELOW_WIND`, with ammunition or without) and
    `SlingshotReleaseTest.atOrAboveTheWindUpItFiresThePickedAmmunition` (12 and 63 against 12: a `Shot` of the picked
    ammunition). **The six lines read as that function says:** `ticks=23`, `24`, `13` (each at or above 12) are
    `result=shot`, and `9`, `5`, `4` (each below 12) are `result=below_wind`; **three shots, three nuggets** (`before=3
    after=2`, `2 → 1`, `1 → 0`).
  - A future real-hands row binds each release line by the rule and LOGS the count.
- **The 16 `MIRROR slotchange` lines:** the finding stands; **fixed by #477** (written under `/rpg mobtrace` only). MR1 read
  its three lines under this scenario's `trace: on`, so no reading above moves.

**Status line, appended 2026-12-06: SL6 FAILED (behaviour), re-run as SL6R in `GATE-slingshot-R2.md`; every other row
PASS (SH1 closed by the note above as a wrong prediction). `GATE-slingshot-R` stays as history; its scenario stays in the
index.**
