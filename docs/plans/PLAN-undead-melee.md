# PLAN: Undead Melee (Harvester, Hunger, Thrash, two fragments), area abilities spare passives, three tooling fixes

**Source:** the review seat's brief of 2026-11-29 (not committed, by its own instruction). Ben's words are quoted in
each section as the brief relays them. The stack, in order, the first on `docs/souls-merge-notes` (#354):

| PR | branch | rulings |
|---|---|---|
| A | `feat/gate-tooling` | W1, W2, W3 |
| B | `feat/spare-passives` | U1 |
| C | `feat/soul-fragments` | U2 |
| D | `feat/harvester` | U3 |
| E | `feat/hunger` | U4 |
| F | `feat/undead-melee` | U5 (Thrash), U6 (the cell) |
| G | `feat/undead-melee-gate` | the gates |

Each section below records what was READ (with the instrument), what is INFERRED, what is UNVERIFIED, and every CC'S
CALL. Sections are added by the branch that builds them.

## 1. W1 to W3 (PR A)

### W1: the crit fixture survives arrival

- **READ (source):** `CritModifierItems.mintChance` minted the fixture as a `GOLDEN_SWORD` carrying only its own PDC key
  (`crit_chance_boost_temp`). `ArrivalConverter.tagged` reads five keys (`weaponId`, `shieldId`, `armorId`, `toolId`,
  `accessoryId`) and not the fixture's, so the fixture arrives UNTAGGED; `content/weapons/golden_sword.yml` claims the
  material, so `ArrivalClaims.decide` answers `MINT` and `RpgListeners.convertArrival` replaces it with a plain
  `golden_sword`. That is the loss the boot of `d79366ad` read.
- **The fix is the fixture's** (the seat's ruling): the chance fixture is now a `GOLD_NUGGET`. The arrival rule is
  untouched. The damage fixture stays a `GOLDEN_AXE`, which no weapon claims today; the test holds both.
- **The test:** `CritFixtureArrivalTest` builds the claims as `RpgPlugin.onEnable` does, over the real `content/`, and
  asks them about each fixture's material token. Control row: a plain `golden_sword` IS minted.
- **Mutation `MUTW1`** (`CHANCE_MATERIAL` back to `GOLDEN_SWORD`): marker 1, original 0, 1 line changed against the
  pristine copy; `theChanceFixtureIsLeftAlone` red, `expected: <LEAVE_UNCLAIMED> but was: <MINT>`; restored, `cmp`
  identical, marker left 0.
- **Older gates, POSITIVE boosts, gate by gate (not edited).** Instrument: `grep -rln "critchance\|critdamage\|crit_chance_boost" docs/gates`,
  each file's date by `git log --diff-filter=A`, against the arrival rule's first commit `988f82d8` (2026-11-20):

  | gate | written | crit fixture use | lost the same way? |
  |---|---|---|---|
  | `GATE-element-accrual.md` | 2026-11-06 | `/rpg critchance 1.0` (positive) | **No, when it was run**: the arrival rule did not exist until 2026-11-20. A re-run today would lose it the moment it moved slot (INFERRED from the mechanism above; not re-run). |
  | `GATE-accessories-b.md` | 2026-11-06 | names `critchance` only in the `/rpg` tab-complete list | no fixture is minted |
  | `GATE-souls.md`, `GATE-souls-2.md` | 2026-11-29 | `/rpg critchance -1` (NEGATIVE, to stage crit away) | yes: the reading that opened W1 |

  So **no gate run with a POSITIVE crit boost lost it**: the only positive use predates the arrival rule. UNVERIFIED:
  any boost typed by hand outside a gate file.

### W2: the console feeder is stopped, and read stopped

`booting.md` step 9a. **CONTROLLED** on a scratch `tail -n +1 -f`: the reading `ps -e | awk '$NF=="/usr/bin/tail"' | wc -l`
read 1 live and 0 after `kill $(ps -e | awk '$NF=="/usr/bin/tail"{print $1}')`. The first draft failed its control (no
`pkill` in Git Bash; `ps -ef | grep` counts the shell's own command line: 3 live, 4 after), recorded in the step.

### W3: the parse check parses the verbatim command

- **READ (javap, `run/versions/26.1.2/paper-26.1.2.jar`):** `Vec3Argument.parse(StringReader)`,
  `BlockPosArgument.parse(StringReader)`, `WorldCoordinates.parseDouble(StringReader, boolean)`,
  `WorldCoordinate.parseDouble(StringReader, boolean)`, `LocalCoordinates.parse(StringReader)`: no command source is a
  parameter of any of them, so a `~` or `^` form parses from the console exactly as from a player. **No substitution
  is kept, for any form.**
- `booting.md` step 5a now says so. The frozen `GATE-souls-2.md` table keeps its substituted forms (not edited).
- `merge-procedure`: a new dated section, *A STEP THAT DOES NOT GO AS WRITTEN IS A STOP, AND A REPORT, BEFORE THE NEXT
  STEP*.

## 2. U1: area abilities spare passives (PR B)

**Ben: "5. Yes"** (should area abilities spare passive animals and villagers). The rule lives in the ONE sides table.

- **The arm.** `MobHostility.harms` takes the victim's `passive` beside `victimExempt`. In the PLAYER -> MOB cell a
  passive body is not selected when the asking path `selectsByRadius()`; every other cell ignores it. Every
  `PvpPath` constant now declares that second fact. The old four-argument `harms` is GONE, so every caller had to
  answer, and the compiler names any that does not.
- **Where the fact comes from.** `CombatantSnapshot` gains `passive` (false from every older constructor). In paper,
  `BukkitCombatant.snapshot` reads `CombatSides.passive(entity, keys)` on the body's own thread.
- **The damage path is untouched**; only selection moved. Friendly effects are untouched: no shipped ability carries a
  heal inside a burst or area (READ: `grep -rln "type: heal" content` finds only `healing_tome.yml`, an accessory,
  and `leather.yml`, armor), so no friendly area effect is selected by this table today.

### The classification of every path (`SparePassivesTest.AIMED` writes it out)

| aimed: still lands on a passive body | by area: spares it |
|---|---|
| SWING, RAY, PROJECTILE, STATUS_TICK (selects nobody) | BURST, AREA, PULSE, TRAVEL_END_BURST, FUSED_BURST, SHOCKWAVE, IGNITE_SPLASH, IMPLOSION, and CC'S CALL: CONE, DASH_LINE, HOMING_PICK, CRYSTAL_SHOT |

CC'S CALLS in that column: a **cone** and a **swept dash line** pick every body in a shape; a **homing pick** chooses
whom to chase by a search radius (a homing shot that STRIKES a cow still hits it, by PROJECTILE); the **Lapis
Crystal's shot** picks every body in its radius. **And a FUSED projectile's contact check** asks FUSED_BURST, so a
fused shot no longer treats a passive body as a mob to detonate on (it reads it as it reads a summon).

### PASSIVE (SEAT PLACEHOLDER 2026-11-29, OPEN FOR BEN)

A MOB-side body is passive when it is **not a hostile kind**, **not one of our custom mobs** (CC'S CALL: the Blink
Tome's second clause, `keys.mobId`), and **not targeting a player** at the capture.

- **READ (javap, `paper-api-26.1.2.build.74-stable.jar`): the server's hostile kinds are `org.bukkit.entity.Enemy`.**
  Extending it: `Monster` (so every zombie, skeleton, creeper, spider, witch, piglin, zombified piglin...), `Slime`,
  `Ghast`, `Phantom`, `Hoglin`, `Shulker`, `EnderDragon`. Not extending it: `Wolf`, `IronGolem`, `Bee`, `Villager`,
  `Cow` (read). `BlinkTomes.blocksALanding` already reads the same marker.
- **READ (source): "is targeting a player" as the Blink Tome reads it** is `Mob.getTarget()` naming the player
  (`BlinkTomes.check`: `player.equals(m.getTarget())`). U1 asks `getTarget() instanceof Player` (any player).
- **Which shipped kinds land where.** Hostile, never passive: every custom mob (READ, `base_entity:` in
  `content/mobs/*.yml`: `wither_skeleton` x4, `creeper`, `spider`, `ender_dragon`, all `Enemy`), and every `Monster`.
  Passive unless targeting a player: villagers and wandering traders (`AbstractVillager`), farm animals (`Animals`),
  pets (`Wolf`, `Cat`, `Parrot`), iron golems, bees, llamas, polar bears. **INFERRED (by the interfaces above, not
  booted): villagers, wandering traders, farm animals and pets land PASSIVE**, as the brief requires. A neutral mob that
  is after him (an angry wolf, a golem he struck) is NOT passive while it targets him. A zombified piglin is a hostile
  kind even while neutral (it is a `Zombie`).
- **UNVERIFIED:** a neutral mob angry through its brain's anger memory with `getTarget()` null for a tick.

### Not changed here, OPEN FOR BEN

- **The vanilla sword sweep** (a vanilla path, not this table): it still reaches a passive body.
- **A player-cast implosion's DRAG** selects in paper by its own predicate (`PaperCombatWorld.startDrag`), not this
  table, so it would still pull a passive body. **No shipped player ability carries an implosion** (READ: `grep -rl
  implosion content` finds `mobs/phage.yml` and a visual only), so nothing shipped reaches it.

### Tests and mutations

- `SparePassivesTest` (core): every path classified; the arm spares a passive mob on exactly the area paths and changes
  no other cell; a burst hits the zombie beside a cow and spares the cow; a swing still lands on the cow.
- `CombatSidesPassiveTest` (paper): all eight combinations of the three facts.
- `MUTU1A` (the arm -> `true`): marker 1, original 0, 1 line; red: `PLAYER -> a PASSIVE mob on CONE ==> expected:
  <false> but was: <true>` and `the passive body inside the burst is spared ==> expected: <100.0> but was: <90.0>`.
- `MUTU1B` (the burst site passes `false` for passive): 1 line; red: the burst row, `expected: <100.0> but was: <90.0>`.
- `MUTU1C` (drop `!targetingAPlayer`): 1 line (a deletion, so the original-text count reads 1 by construction; the line
  delta is the witness); red: `hostileKind=false oneOfOurs=false targetingAPlayer=true ==> expected: <false> but was:
  <true>`. All three restored, `cmp` identical, marker left 0.
- `MUTU1D` (the snapshot passes `false` in place of the classifier): red, `theSnapshotCarriesTheClassifier expected:
  <1> but was: <0>` (a signature row: a live entity cannot be captured offline, so the gate's U1 row is the
  behavioural witness). Restored identical.
- **A signature row moved:** `ChronosModifierItemsTest.theSnapshotCarriesTheStat` anchored on the snapshot's closing
  `));`, which the new last argument moved; its needle now ends `),`. Found by the full suite, red before the fix.
