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
  - **2026-12-17, `u3/d-tools-and-shield-convert` (the seat's ruling 1):** a tool's `craft_result` now claims arrival
    and `tools/golden.yml` claims `golden_axe`, so the damage fixture moved to a `GHAST_TEAR` by this same precedent.
    The sentence above is kept as it was written.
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

## 3. U2: the two fragments, and the undead base deleted (PR C)

**Ben:** "Actually make these both Fragments"; "6. Yes" (nothing about souls is automatic; this replaces the undead
base); "That's fine Change Reaping to Reaper".

- `fragment_soul_vessel.yml`: "Soul Vessel", `max_souls: 20`. `fragment_reaper.yml`: "Reaper", `soul_harvesting: 1`.
  Both in `dark_green` (the undead element's colour, READ `elements/undead.yml`). **SEAT PLACEHOLDER, OPEN FOR BEN:**
  icons (`soul_lantern`, `iron_hoe`) and descriptions. Offered by no pool in this PR; U6 offers them.
- **The allowed stats.** `AccessoryStat` gains `MAX_SOULS` and `SOUL_HARVESTING` (the fragment loader's tokens ARE
  that enum's). Positive-only holds by `FragmentDefinition`, unchanged. **CC'S CALL: the ACCESSORY loader refuses both**
  by name ("only a fragment may carry"): no reconcile merges an accessory's souls, and the brief widened the fragment
  loader only. `LevelBonus` grants neither (0.0). `AccessoryLoreLines` prints them as the sheet's labels: `+20 Max Souls`,
  `+1 Soul Harvesting` (what the Build screen's fragment icon and the fragment sheet show).
- **The wiring.** `PlayerHealthSystem`'s ONE souls reconcile: max = Soul Bank merged with the fragments' `MAX_SOULS`;
  harvesting = the held weapon's merged with the fragments' `SOUL_HARVESTING`. So with Reaper, any credited kill gains
  1 whatever he holds; with the Soul Knife too, 2 (`SoulGain` floors and caps, unchanged). Unslotting Soul Vessel lowers
  the max and `SoulsTransition`'s clamp writes it once (Ben's ruling A, unchanged code).
- **THE ELEMENT BASE IS DELETED**, not left dormant: `Souls.UNDEAD`, `UNDEAD_BASE`, `ELEMENT_SOURCE` and
  `elementBaseSources` are gone, with the profile-element read in the loop. `grep -rn "elementBaseSources\|ELEMENT_SOURCE\|UNDEAD_BASE" core/src/main paper/src/main`
  prints nothing. Four javadocs that described it are rewritten (`Souls`, `HealthState`, `SoulBankModifierItems`,
  `SoulsService`).
- **Its tests, replaced:** `SoulsPoolTest`'s element row is deleted (a comment names the replacements);
  `SoulsTransitionTest` gains `noFragment_maxZeroAndHarvestingZero`, `soulVesselIsTwentyMax_reaperIsOneHarvesting_andBothSum`
  and `unslottingSoulVessel_clampsHisSouls`, on the real `FragmentContributions`; the two paper signature rows read the
  fragments' merge and assert no element base; `SoulBankModifierItemsTest`'s key-disjointness row now checks the
  fragment slots' keys.
- **A guard extended, not loosened:** `FragmentWiringSignatureTest` counted every `AccessoryStat` and expected an
  accessory map beside each fragment read. The souls pair is a named `FRAGMENT_ONLY` list: each read once, no accessory
  source. Found red by the full suite (`expected: <9> but was: <7>`).

### Mutations

| id | the change | red |
|---|---|---|
| `MUTU2A` | the loop drops Reaper's map (`Map.of()`) | `SoulsWiringSignatureTest.theLoopReconcilesSoulsOnce expected: <1> but was: <0>` |
| `MUTU2B` | the accessory refusal `if (false)` | `theSoulsStatsAreRefusedOnAnAccessory: jar must not load` |
| `MUTU2C` | `max_souls: 2` in the shipped file | `expected: <{MAX_SOULS=20.0}> but was: <{MAX_SOULS=2.0}>` |
| `MUTU2D` | `sourceValue(MAX_SOULS)` -> 0.0 | three `SoulsTransitionTest` rows, e.g. `expected: <20.0> but was: <0.0>` |

Each: marker 1, original 0, 1 line changed against the pristine copy, restored `cmp` identical, marker left 0.

## 4. U3: Harvester (PR D)

**Ben:** "Consumes all souls and deals massive damage based on how many souls are consumed in an explosion (Radius is
also dependent on Souls consumed)"; "Harvester Costs all souls"; "30 Damage per soul, Radius 8 Plus + 1 Per 30 souls";
"3 minute cooldown".

- **The declared form.** `cost: {resource: souls, amount: all}` parses to `ResourceCost.allOf("souls")` (a third record
  component, `all`); any other word is refused by name. `AbilityService` spends it with `ResourcePool.consumeAll`, ONE
  `compute` step (the one `tryConsume` uses), and hands the cast N in `Success.consumed` (a new component; the old
  four-argument constructor stays, and `DashAim`'s copy carries it). At N = 0 the result is
  `InsufficientResource(souls, 1, 0)`: no cooldown, nothing consumed.
- **The cast.** `CastSpec.ConsumedBurst(radius 8, radius_per_step 1, radius_step_every 30, damage_per_consumed 30,
  undead, visual)`; `at(N)` is the one pure function. `CastExecutor.consumedBurst`: one `HARVESTER cast` line, the
  visual at his feet at the radius, then a `Damage(30 x N, undead)` through the one applier to every body the table
  admits on the new `PvpPath.CONSUMED_BURST` (spared for players, by area), nearest first. Ordinary ability damage:
  score, enchants, the cast's ONE crit multiplier (the frozen snapshot carries one).
- **The trace** goes through a new abstract port, `CombatWorld.traceNamed(casterId, (name, tick) -> line)`, so core
  builds the line and paper supplies his name and the server tick (under the same `mobtrace` switch as PLAYERHIT).
  `HARVESTER cast player=<name> souls=<N> damage=<30N> radius=<r> tick=<t>`; each hit's PLAYERHIT follows.
- **Chronos:** the Q slot's kind is ULTIMATE (`CooldownReduction.Kind.ofSlot`, unchanged), so 3600 is never reduced.

### READ

- **The "not enough" reply for a souls cost** (`StoneNotice.notEnoughMana`, the stone's path): it said `-- needs %.0f
  mana, you have %.0f` for EVERY cost. It now names the resource: `-- needs 1 souls, you have 0` at N = 0, `-- needs 20
  souls, you have 19` for Thrash's Sunder; a mana cost reads as before. `/rpg cast`'s reply already named it ("Not enough
  souls: 1 needed, 0 available"). **Wording: SEAT PLACEHOLDER, OPEN FOR BEN.**
- **The Build screen's cost line** (`AspectLore.lines`, `BuildMenu`): `Cost: <amount>`, no resource. Harvester would
  have read `Cost: 0`. It now reads `Cost: all souls`; a souls cost `Cost: 20 souls`; mana stays bare (`Cost: 30`), so
  every existing line is unchanged. Harvester shows no Damage line (its damage is per soul; the description states it).
- **The server's area search is a box** (`PaperCombatWorld.combatantsNear`, READ in FakeWorld's `boxSearch` note), so
  the burst cuts a sphere itself; `HarvesterTest` proves it with a body at (6, 0, 6), inside the box of 8 and outside the
  sphere (8.49).

### CC'S CALLS

- The burst is a **sphere** from his feet (3D distance), nearest first.
- **Strict pairing**, in `AbilityDefinition`: a `consumed_burst` without a cost of all is refused, and a cost of all on
  any other cast is refused (nothing else reads N). An aspect `cost` modify on a cost of all is refused at load and
  leaves it untouched in derive. `WeaponLoreLines.isFree` no longer reads an all-cost (amount 0) as free.
- **The visual** (`harvester_burst.yml`, SEAT PLACEHOLDER): a dark-green DUST spiral drawn at the burst's radius, a
  long-distance TRAIL burst at a fixed 8 (a particle step takes no passed radius, and no visual code was changed), and
  a sound.

### Tests and mutations

`HarvesterTest` (core, 11 rows): the table N = 1, 20, 29, 30, 59, 60, 140 -> 30/8, 600/8, 870/8, 900/9, 1770/9, 1800/10,
4200/12; the refusal at 0 (no cooldown, nothing consumed); every soul taken, N handed on, 3600 started; `consumeAll` once;
inside/outside 8 at N = 20 with the box corner spared; radius 9 at N = 35; a passive body, a player, a summon and the
caster spared; one crit roll to every body; the pairing; the Build screen's cost text; an aspect cannot modify ALL.
`HarvesterContentTest` (paper, 4): Ben's numbers from the file; the description's numbers are the file's; an unknown
amount word refused; the visual loads. `StoneNoticeTextTest`: the three replies. `MobHostilityTableTest`'s per-path pin
gains `CONSUMED_BURST -> false` (it went red, as it is meant to, when the path was added).

| id | the change | red |
|---|---|---|
| `MUTU3A` | the radius step dropped | `radius at N=30 ==> expected: <9.0> but was: <8.0>` and the N = 35 row |
| `MUTU3B` | the sphere cut removed | `a sphere, not the search's box ==> expected: <100000.0> but was: <99400.0>` |
| `MUTU3C` | the zero refusal `if (false)` | `expected: <...InsufficientResource> but was: <...Success>` |
| `MUTU3D` | the burst passes `false` for passive | `U1: a passive body is spared ==> expected: <100000.0> but was: <99700.0>` |
| `MUTU3E` | the schema reads `all` as amount 0 | `HarvesterContentTest`: 1 failure, 1 error (the definition refuses the pairing) |

Each restored, `cmp` identical, marker left 0. `MUTU3D`'s text occurs at three sites (3 -> 2), and the 1-line delta
against the pristine copy is the single-site witness.

## 5. U4: Hunger (PR E)

**Ben:** "Gain 1 soul for every mob with less max health than the caster in a 8 block range. Those mobs lose 50% of
their current health"; "Hunger costs 40 Mana"; "40 second cooldown"; "Make it half of their max health so it can only
be done twice".

- **`CastSpec.Devour(radius 8, max_health_fraction 0.5, souls_per_body 1, undead, visual)`**, `type: devour`. At the cast:
  every body in a sphere of 8 from his feet, not him, alive, admitted by the table on the new `PvpPath.DEVOUR` (MOB side
  only, spared for players, by area so a passive body is spared), whose custom MAX health is STRICTLY less than his
  (`Devour.weaker`; NaN either side is no). Nearest first. **Per body, in this order:** his soul
  (`CombatWorld.grantSouls`, capped, no harvesting), traced `HUNGER soul`; THEN the take, traced `HUNGER take`. One
  `HUNGER cast` line follows its bodies' lines, because it carries their sum (`gained=`): CC'S CALL on the order.
- **Max health on the snapshot.** `CombatantSnapshot.maxHealth`, the CUSTOM store's max at the capture
  (`BukkitCombatant`: `stats.tracks(id) ? stats.max(id) : NaN`; `stats.max` throws for an untracked body). Both maxes are
  read from snapshots taken at the cast.
- **THE FLAT DAMAGE, READ, AND NO NEW SEAM.** `/rpg damage` calls `applyDamage(amount, player)`, whose defaults are
  `CritState.NORMAL` and `DefenseRule.APPLIES` (defence applies). The DoT tick (`EntityScorchSink`) calls
  `applyDamage(amount, applier, CritState.NORMAL, DefenseRule.BYPASSED, element, HitAccrual.inert())`. **Hunger uses the
  DoT tick's existing call**, directly on the body's handle, not through the applier: no crit, no defence, no score, no
  enchant, no accrual, no behavioural hit, no PLAYERHIT line. The damage request is UNCHANGED, so there is no shared
  damage code for the seat to review here. The source id is his, so the engine's one credit makes a kill his; Reaper's
  or the Soul Knife's soul follows by the existing gain (it lands a tick later: `applyDamage` dispatches to the body's
  thread, READ in `RpgCommand`'s damage reply).
- **The soul, through the souls service.** A new abstract port `CombatWorld.grantSouls`. Paper reaches `SoulsService`
  through a late-bound `SoulSink` on `AdapterContext` (the `AttackSink.Late` pattern), bound at enable to the new
  `SoulsService.grant`: the same `pool.gain` and `store` a kill takes, no harvesting check, nothing for an unseeded
  player. **For the seat: this is the one new caller of the souls store.** The store and the profile code are unchanged.
- **Ruled numbers:** mana 40, cooldown 800 (a multiple of 4; ACTIVE, so Chronos reduces it).

### READ: who Hunger reaches, by health

- **A player's max at level 1: 100** (`CombatantStats.DEFAULT_PLAYER_BASE` 100 + `LevelBonus.maxHealth(1)` = 0). At level
  50: 100 + 5 x 48 + 10 = **350**. Gear adds to it (Vigor, health armor).
- **A vanilla mob's custom max = vanilla max x 5 x GS/100** (`MobScaling.maxHealth`: `VANILLA_FACTOR` 5, a hostile's GS
  over 100). Vanilla MAX_HEALTH READ with javap on the pinned 26.1.2 server jar (`createAttributes`):

  | kind | vanilla | custom at GS 100 | reached at level 1 (max 100)? |
  |---|---|---|---|
  | silverfish, endermite | 8.0 | 40 | yes |
  | cave spider | 12.0 (`createCaveSpider`) | 60 | yes |
  | spider, piglin | 16.0 | 80 | yes |
  | zombie, skeleton, creeper, blaze | none set: the attribute default **20.0** (READ, `Attributes.MAX_HEALTH`'s `RangedAttribute`; that these kinds take it is INFERRED) | 100 | **NO: equal is untouched** |
  | witch | 26.0 | 130 | no |
  | enderman | 40.0 | 200 | no |

  A hostile mob's GS moves its max (above 100 GS a spider passes 100 at GS 125). Our custom mobs (READ, `max_health:`):
  skreel 120, withered_mount 160, phalanx 240, knell 360, dark_mage 6000, ender_dragon 20000, each x GS/100. **So at
  level 1 and GS 100 Hunger reaches spiders, cave spiders, piglins, silverfish and endermites, and not the zombie.**
  Executed nowhere but this arithmetic: the products are 5 x the READ figures.

### Tests and mutations

`HungerTest` (core, 8): a weaker body loses half ITS max and he gains 1; the take is flat (a crit, enchants and a score
staged on the caster, and none reaches it), defence bypassed, inert, credited to him; a second cast kills it; equal and
above untouched, nothing gained; passive, player, summon, out of reach and the box corner spared; at a full bar the
damage still lands and the gain is capped; the lines' order; NaN is never weaker. `HungerContentTest` (paper, 3).
`SoulsServiceTest` gains the grant row. `SoulsWiringSignatureTest` gains the bind, the port's body and the snapshot's max
read. `MobHostilityTableTest`'s per-path pin gains `DEVOUR -> false`. `CombatSidesPassiveTest`'s needle now ends in a
comma (maxHealth follows it).

| id | the change | red |
|---|---|---|
| `MUTU4A` | `<=` for `<` | `strictly less: equal is untouched ==> expected: <100.0> but was: <50.0>` |
| `MUTU4B` | `DefenseRule.APPLIES` | `no defence ==> expected: <true> but was: <false>` |
| `MUTU4C` | grant 0 souls | `expected: <1.0> but was: <0.0>` and the lines row |
| `MUTU4D` | halve the CASTER's max | `exactly half of 60, nothing scaled ==> expected: <30.0> but was: <10.0>` |
| `MUTU4E` | the bind removed | `aCastsSoulsReachTheServiceThroughTheBoundSink expected: <1> but was: <0>` |
| `MUTU4F` | `grant`'s seed check `if (false)` | `not seeded yet: nothing ==> expected: <Change[before=0.0, after=0.0]> but was: <Change[before=0.0, after=1.0]>` |

**Two defects in the mutation pass, both caught:** the first `MUTU4F` was MISPLACED (the needle occurs twice; it hit
`reconcile`'s seed check at line 76, not `grant`'s), so its reds were discarded; at `grant`'s line the suite stayed
**GREEN**, because the row was HOLLOW: an unseeded player also has max 0, so the cap answered `(0, 0)` either way. The
row was restaged with the profile still loading (max 30, unseeded) and then reddened as above.

## 6. U5: Thrash, and U6: the Undead Melee cell (PR F)

**Ben:** "For Sunder, Changes the cost to 20 souls and lands with a mini explosion dealing 200 Damage"; "8. Thrash";
"9. On Top".

### READ: what aspects could and could not do

- **Could** (`AspectField`, `AspectApplication`): move the target's own numbers (`cooldown_ticks`, `cost` AMOUNT,
  `damage.amount`, `heal.amount`, `knockback.strength`, `burst.radius`, `area.radius`, `area.duration_ticks`,
  `status.duration_ticks`), append to `on_hit` (`add_on_hit`; `fragment_ember_cache` appends an `on_hit` as a behaviour
  fragment), append cast visuals (`add_on_cast`), grant a recast.
- **Could not:** change a cost's RESOURCE (`COST` rebuilt `new ResourceCost(cost.resourceId(), ...)`), or touch a dash's
  `on_land` (the rewriter walks `on_hit` only; `base.cast()` was passed through untouched).

### Built: two DECLARED aspect fields, no case on "thrash" or "sunder"

- **`replace_cost:`** (a cost block in the abilities' grammar): the target's cost REPLACED, resource and amount.
  Refused: `all` (only a consumed burst reads N); beside a `cost` modify in one aspect; two aspects replacing one
  target's cost together (the loader's pair check).
- **`add_on_land:`** (an effect list): appended to a DASH's `on_land`, AFTER its own (Ben: "On Top"). Refused at load on
  a target that is not a dash ("add_on_land matches nothing"). The validator walks it as it walks `add_on_hit`.
- **Thrash** (`aspects/thrash.yml`): `replace_cost: {souls, 20}`, `add_on_land: [burst 3.0 {damage 200 undead},
  visual thrash_burst]`. The landing detonates with the cast's frozen `Caster` (READ, `CastExecutor.slam`: "the source
  Caster is the one frozen at cast"), so the 200 is ordinary ability damage with the cast's ONE crit roll, through the
  burst path (so U1 spares a passive body). **Radius 3.0: SEAT PLACEHOLDER, OPEN FOR BEN.**
- **The Build screen shows the changed cost** (READ, `AspectLore.lines` on the DERIVED definition): `Cost: 20 souls (30)`;
  the aspect's own icon gains `Cost becomes 20 souls` and `Adds 2 effect(s) on landing` (SEAT PLACEHOLDER wording, the
  existing lines' form).
- **READ: an aspect may target a class-wide ability, from one cell only.** `PoolLoader` refuses an aspect whose target
  is not in the cell's MERGED pool (own actives plus the class file's); Sunder is merged into every melee cell, and the
  aspect list is per cell, so only `melee_undead.yml`, which lists Thrash, offers it.

### U6: `builds/melee_undead.yml`

Class melee, element undead, `<dark_green>Undead Melee</dark_green>` (SEAT PLACEHOLDER colour); ultimates [harvester];
actives [hunger] + sunder (class-wide); fragments the shared five + `fragment_soul_vessel` + `fragment_reaper`; aspects
[thrash]; default ultimate harvester, actives [sunder, hunger]. **Default fragments and aspects: none, as the Fire
cells** (READ: no cell's `default:` names any; `PoolLoader` reads only `ultimate` and `actives` there).

- **READ: one aspect and seven fragments load and show.** `BuildRules.fragmentChoices` / `aspectChoices` filter the
  offered list by what is held elsewhere and count nothing; the picker has 28 option slots
  (`BuildMenuLayout.OPTION_SLOTS`). With Thrash held, the second aspect slot offers nothing (fillers). No STOP.
- **Ben will see** Melee offering two elements in the Nexus (`BuildRules.elementsFor`: fire and undead), and only the
  Undead Melee offering Soul Vessel, Reaper and Thrash. The Fire cells are untouched.

### Tests and mutations

`ThrashTest` (core, 9): the derived Sunder costs 20 souls and lands both bursts, its own first; without Thrash, its own;
refused at 19 souls with no mana spent; at 25 it spends 20 souls and no mana; without Thrash 30 mana and no souls; the
landing deals 20 x 2 and 200 x 2 with the cast's crit, sparing a passive body; the refusals; the Build screen's
`20 souls (30)`. `ThrashContentTest` (paper): the shipped aspect survives the shipped pools and carries Ben's words.
`PoolLoaderTest.theUndeadMeleeCellAsShipped`, and its shipped-cells pin renamed `exactlyTheShippedCellsShip` (FOUR
cells; it went red at four, as written). `AspectLoaderTest`'s shipped-aspects pin: seven, Thrash's markers.

| id | the change | red |
|---|---|---|
| `MUTU5A` | the replacement not applied | `Changes the cost to 20 souls ==> expected: <...souls, 20.0...> but was: <...mana, 30.0...>` (and two more rows) |
| `MUTU5B` | the on_land append dropped | `"On Top": Sunder's own, unchanged, first` and `expected: <9560.0> but was: <9960.0>` |
| `MUTU5C` | the loader drops `replace_cost` | `ThrashContentTest: expected: <...souls...> but was: <null>` |
| `MUTU5D` | the non-dash refusal `if (false)` | `[] ==> expected: <1> but was: <0>` |
| `MUTU6A` | `fragment_reaper` removed from the cell | `theUndeadMeleeCellAsShipped: expected: <[..., fragment_reaper]>` |

Each: needle 1 site, marker 1, original 0, 1 line against the pristine copy, restored `cmp` identical.

## 7. The gate (PR G)

`docs/gates/GATE-undead-melee.md` and `selftest/GATE-undead-melee.yml`: ONE gate for the stack (CC'S CALL), typed alone
as `/rpg selftest undead-melee`, one ask (UM2: Harvester's burst and the counter emptying). Rows: UM1 (U2, U6), UM2
(U3), UM3 (U4 with U1's cow, both halves), UM4 (U5). Every row stages its own cell and slots: the lint's SELF_STAGED
rule refused the first draft's `after:` chains (found by `UndeadMeleeGateCommandTest`'s lint row, before any boot).
`UndeadMeleeGateCommandTest` (5: queue, lint, setup = GATE-souls-2's, safety shape, bounded kills, the parse table with
each vanilla console line VERBATIM, W3) and `UndeadMeleeGateArithmeticTest` (6: every figure executed). The pins a new
gate moves, each RECOUNTED: `SelfTestScenariosTest` (618 scenarios; the gate list; the pad setups), `UnboundedKillLintTest`
(67 gates), `GateDocumentSectionsTest` (67). Mutations: `MUTGATE` (one console line put back in the substituted form:
`expected: <[]> but was: <[tp @s ~ ~ ~ 180 0]>`) and `MUTCOW` (the cow's NoAI dropped: red in the safety row, the parse
table and the lint's `MOB_ACT_UNSTAGED`).

**The seat's G1 and G2, 2026-11-29 (the gate's two defects, fixed in place before any boot):** UM2 and UM3 cast from
G = F + (10, 0), as SM8 stands him, every body's offset kept, so no prediction moved; UM3's last kill is followed by a
bounded drop kill over `b`'s and `c`'s columns. The restated coordinate table, the vertical reach (OWED for the seat),
and the READ of what happens to an item left on the pad are in the gate file. Held by
`UndeadMeleeGateCommandTest.harvesterAndHungerCastFromG_andUM3sLastKillIsFollowedByItsDropKill`. Mutations, each
1 line against a pristine copy, restored `cmp` identical: `MUTG1` (UM2's stance back to `~0.5`; `~10.5` count 2 -> 1):
red, `UM2 stands at G ==> expected: <true> but was: <false>`; `MUTG2` (UM3's item drop kill deleted; its count 1 -> 0):
red, `UM3 ends: its last kill, then the drop kill …` with the orb line alone left.

## 8. The merge (2026-11-29)

**Ben, verbatim: "good to merge".** The seat's merge approval of the same day, verified from origin, for #354 to #361
bottom-up. Eight squashes on master `95f04a00`, each with `--match-head-commit`, each read `build COMPLETED SUCCESS`
twice on that exact head first, each followed by `check-absorbed.sh` (ABSORBED, control PASS; the verdict in the PR's
conversation), the next PR retargeted to master BEFORE its base was deleted, and the next branch rebased `--onto` master
from the ORIGINAL tip recorded before the first squash, with patch ids and tree checked equal before a leased push.

| PR | squash | rebased head (from) |
|---|---|---|
| #354 | `2cb7708d` | not rebased (`e083b01e`) |
| #355 | `5560d23d` | `afd32ea0` (`9f601c61`) |
| #356 | `4ad52882` | `ebdc897e` (`d5135aec`) |
| #357 | `db628099` | `cee53d0b` (`00ecf362`) |
| #358 | `2f8b7ea7` | `f28f4c20` (`0b4d22d3`) |
| #359 | `d6211662` | `0192b1a8` (`0ea91ae5`) |
| #360 | `4bebd391` | `9d0a5a7b` (`bece0fec`) |
| #361 | `7e9428fc` | `3808b9f4` (`900b72d8`, three commits) |

**master `7e9428fc`, tree `bf99208ebadda0b4c6722bbb09d7e04ee3d9512a`, equal to the readings head's tree**, as the seat
required. All eight branches deleted; `git ls-remote --heads origin` lists none of them. #361's title was changed before
its squash so the subject does not say "(NOT RUN)".

### THE STOP AT #359, AND ITS RULING

- On `0192b1a8` (patch id and tree equal to the original `0ea91ae5`), the `push` run `46258258497` passed and the
  `pull_request` run `46258262166` FAILED, so the PR read `UNSTABLE`. CC did not squash and reported first.
- **The cause, READ in the failed step's log:** `./mvnw -B clean verify` died before any compile or test, at `wget:
  Failed to fetch https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip`
  (exit 1): the wrapper's download of Maven, not the code.
- **The seat's ruling (STANDING RULE 11):** a CI job that failed before any test ran may be re-run ONCE. CC re-ran only
  `46258262166` on the same head (`gh run rerun --failed`; no push, no new commit): attempt 2 `success`. Both checks then
  read SUCCESS on `0192b1a8`, and the merge continued. The allowance was not needed for #360 or #361.

### DEFECTS OF THIS MERGE

- #359's squash body says "CI green on the rebased head before the squash", which is true of the re-run and does not
  name it; this section is its account.
- One display filter (`| grep -v '^  '`) was put on the after-squash script's output for #355; it decided nothing (the
  script's own status was read from `PIPESTATUS`), and it was not used again.
