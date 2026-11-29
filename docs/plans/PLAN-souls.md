# PLAN — SOULS, SOUL BANK, SOUL KNIFE (2026-11-28)

**Status: BUILT, NOT BOOTED.** From the seat's brief of 2026-11-28, via Ben. Stacked on #349 `feat/recovery-chronos-gate`
(`0729dc4c`), itself on #348 `feat/chronos`, #347 `feat/recovery`, #346 `feat/ultimates-3` (all four FROZEN, NOT RUN). The
stack, bottom up: `feat/souls` (section 1, the resource), `feat/soul-bank` (section 2), `feat/soul-knife` (section 3), and
the ONE gate branch at the top, `feat/souls-gate`, carrying `GATE-souls.md` (section 4). One typed command reads the -3
gates, recovery-chronos and this stack's gate.

## BEN'S WORDS, VERBATIM, IN ORDER (his spelling)

> "Let's start work on Souls and the Undead element"

Asked "What is a soul? A second resource bar beside mana that some abilities cost?":

> "1. Correct"
> "2. Only Undead Players or players with Soul Bank"
> "3. Kills while you have x>0 soul harvesting"
> "4. Undead element players have 20 base and can be increased. Other element players have 0 to start"
> "5. No they don't drain."
> "6. Undead doesn't have a status effect, it's identity lies with souls"
> "7. I'd like to build the Soul Knife side by side with this work but I don't have an idea for anything that spends souls."
> "8. On the action bar but only if you have more than 0 max souls"
> "2. The Soul Knife has +1 Soul Harvesting (Every kill grants 1 soul)"

Build Soul Bank now (the old game: an armor enchant, +10 / 20 / 30 max souls, a normal slot like Mana Bank): **"3. Yes"**.
Which kills: **"4. Any mob you kill, no players and no summons"**. Kept on death and on logout: **"5. Yes you keep them"**.
The Soul Knife's damage, attack speed, rarity, look, sweep, loot only: **"1. 71 2. 0.6 3. Rare 4. Iron Sword material 5.
No Sweep 6. yes"**.

**NOT STATED by Ben:** whether a kill by his summon counts; every wording, icon and colour. Each is a SEAT PLACEHOLDER,
listed in `GATE-souls.md`'s OPEN FOR BEN. (This said "listed in section 5" until 2026-11-28: there is no section 5.)

**RULED BY BEN, 2026-11-28, after the build (S2's placeholder is now his).** Asked whether souls above a fallen max are
lost (A) or kept but hidden (B):

> "A because keep inventory is on so you don't lose your armor when you die"

So they are LOST, as built. The code comments that still call it a SEAT PLACEHOLDER (`SoulsTransition`, `soul_bank.yml`)
are in #350 and #351, whose heads are frozen for review; they are OWED a one-line correction in the next code commit.

## 1. SOULS, THE RESOURCE (`feat/souls`, S1 TO S5, S8 TO S10)

### S1 — THE RESOURCE, AND THE TRAP MADE UNREPRESENTABLE

Souls live in `ResourcePool` under `"souls"` (`ResourceCost.SOULS`, one constant; `Souls.RESOURCE` is it), beside mana.
The pool's two resolvers (`RpgPlugin`) give souls the max-souls stat as the ceiling and **rate 0**: no regeneration, no
drain. Whole numbers: every figure a player or a trace line sees goes through `Souls.whole`.

**THE TRAP (READ, the seat's and mine, `ResourcePool.current`): an owner with no entry reads as the pool's MAX.** For
mana that IS the refill. For souls it would hand every player a full bar. **Fixed in the pool itself, not in a caller:**
both absent reads (`current`, and the one inside `tryConsume`'s compute) go through one private `absentValue`, which
returns 0 for any resource `ResourcePool.startsEmpty` names, and `startsEmpty` is a fixed rule (`SOULS` and nothing else),
not a constructor option, so no construction of the pool can make souls start full.

Two consequences, both handled:

- **`clear(owner)` now EMPTIES souls** (it drops the entry). It is called on quit only after his souls are written to
  his profile (S5). **`/rpg mana refill` now clears MANA ALONE** (`ResourcePool.clear(owner, resourceId)`, new): its old
  all-resources clear would have zeroed his souls. Its javadoc had predicted exactly this ("If a second resource ever
  lands ... given a per-resource clear").
- **`clear_state` does not touch the pool** (READ, `SelfTestDrivers.clearState`: cooldowns, streaks, chains, the orb, fused
  chunks, pulses, summons and the blink). So it does not clear souls, as the brief requires. Nothing was changed for this.

### S2 — MAX SOULS, AND THE CLAMP

A stat, `max_souls` (`HealthState.maxSouls`, base 0.0), built as the others: named modifiers, converged by
`ModifierReconciler` in `PlayerHealthSystem`'s loop, ONE reconcile. Its sources, merged into that one call:

- **his profile ELEMENT's base**: `Souls.elementBaseSources(element)` is `element:undead -> 20` for `undead`, and NOTHING
  (absent, not 0) for every other element and for no element (BEN);
- **every Soul Bank piece** (section 2; empty on this branch).

**THE CLAMP (BEN'S RULING, 2026-11-28: "A because keep inventory is on so you don't lose your armor when you die"; it was a SEAT PLACEHOLDER when built).** `SoulsTransition.reconcile` converges both souls stats every
pass (into locals: `ManaTransition`'s `||` trap) and, when the max changed, calls `ResourcePool.clampToCeiling`: if the
STORED amount is above the new ceiling it WRITES the ceiling, once, and returns the change, which `SoulsService` traces
as `SOULS clamp player= before= after= max= tick=`. **Why written, not left to the read:** rate 0 makes the read
`min(max, stored)`, so a fallen max already READS right, but the entry would still hold the old amount, and putting the
piece back on would return the souls the clamp took (MS2 shows exactly that: 25, not 10). **Compared against the STORED
amount, not the read:** on respawn the stats are registered fresh, so for one pass the max reads 0 and the read reads 0
with it (`SoulsTransitionTest.aFreshStatsRegistration_losesNothing`). **A rise moves nothing.**

**READ, CAN A PROFILE HOLD ELEMENT `undead` TODAY: NO, NOT BY ANY MEANS A ROW CAN USE.**
- The Build screen's element picker lists `BuildRules.elementsFor(pools, classId)`: only elements with a POOL for that
  class. The pools are `paper/src/main/resources/content/builds/` (`mage_fire`, `melee`, `melee_fire`, `ranger`,
  `ranger_fire`). No undead pool, so no undead cell on the screen.
- The selftest's `class:` step writes the element through `BuildRules.elementAfterClassPick`, which keeps an element only
  where the new class has a pool for it; no selftest step names an element directly.
- No `/rpg` command sets an element (`git grep "setCell("` in main: the picker, the selftest's class step, the snapshot's
  restore of his own captured cell).
- Only a hand-edited profile file holds one, and the next class pick would clear it.

**So the base 20 is held by unit tests (`SoulsPoolTest.theElementBase_undeadTwentyAndNothingElse`,
`SoulsTransitionTest.maxSouls_isTheElementBasePlusEveryModifier`) and is OWED to the first Undead build.** No Undead
build is added (the brief's DO NOT).

### S3 — SOUL HARVESTING

A stat, `soul_harvesting` (base 0.0), the sum of its sources, ONE reconcile. The one source: `HeldWeaponSouls.sources`
(core), the MAIN HAND's weapon, read off its declared `soul_harvesting` field (new on `WeaponDefinition`, parsed by
`WeaponLoader`, a known key; 0 is absent; a fraction, a negative, NaN or infinity is refused by name), **not broken**
(`WeaponDurability.isBroken` on the main-hand item, the loop's own read). Not the off hand, not carried: the loop hands
in the main hand alone and re-reads it every pass, so a knife put away is absent from the next pass. Flat: no score.

### S4 — THE GAIN, AND THE ONE CREDIT

**READ, THE KILL CREDIT (`MobDeathSystem.onChange`):** on a DAMAGE change that zeroed a mob's custom HP
(`shouldKill`: `reachedZero && !targetIsPlayer`), `killer = change.dealerIsPlayer() ? Bukkit.getPlayer(change.dealer()) :
null`, then `mob.setKiller(killer)`, then `mob.setHealth(0)`, then the statistics on the killer's thread. That `killer` is
the ONE credit. **The gain is handed exactly it**: a `CreditedKill` hook, called once, on the mob's thread, after the
killer is resolved and BEFORE `setHealth(0)` (so the victim is still alive to be read), only when a killer was resolved.

**READ, A SUMMON'S KILL IS CREDITED TO ITS OWNER TODAY.** `SummonGoal`'s hit is
`applyDamageAs(MobHostility.Side.SUMMON, summon.damage(), summon.owner(), ...)`; `BukkitCombatant.applyNow` resolves the
source from `sourceId` (the owner's UUID) through `Attribution.attributableSource`, so `dealerIsPlayer` is true and the
store's `HealthChange` names the owner as `dealer`. The change carries no attacker side. **So without a rule, his
summon's kill would reach `MobDeathSystem` as his own and count.** (READ, the code chain; not observed in a boot.)

**THE NAMED RULE, `SoulKillRule.judge` (SEAT PLACEHOLDER 2026-11-28, OPEN FOR BEN: a kill by his summon does NOT
count).** Three refusals before the harvesting check: the victim is a player (BEN; `shouldKill` already excludes it, the
rule states it), the victim is a summon, anyone's (BEN: its `summon_owner` tag, read off the live victim), the killing
blow is a summon's (the placeholder). **How the third is known (shared damage code touched, under this ruling):** a
SUMMON-side hit marks its victim for exactly the store call, in a try/finally around `ctx.stats().damage(...)` in
`applyNow` (`SummonStore.blowStarted` / `blowEnded`, counted per victim); the whole death chain runs synchronously inside
that call, so the rule reads `inSummonBlow(victim)` at the death. The hit itself is unchanged; nothing else reads the mark.

**INFERRED, a gap named:** a STATUS a summon's hit applied (its element's Scorch) that later kills is credited through
the burn's own path, whose dealer is the owner, and is NOT inside a summon blow, so it COUNTS. Ben did not rule on summon
kills at all; this edge is listed OPEN FOR BEN with the placeholder.

Then `SoulGain.apply`: his soul harvesting **read AT THE DEATH** (the stat, by `SoulKills`, on the mob's thread), above 0;
he gains `floor(harvesting)` (`Souls.perKill`) through `ResourcePool.gain`, one atomic step capped at his max; at max, or
at a max of 0, nothing moves (and no entry is written). **Trace, every call that reached the harvesting check:**
`SOULS gain player= victim= harvesting= before= after= max= tick=`, a refusal reading `after == before`. **CC'S CALL:** a
refusal BEFORE the check (the three rule arms) logs its own `SOULS skip player= victim= reason=<player_victim|
summon_victim|summon_kill> tick=` line, so a gate can see the rules act. `victim=` is the entity type's key (`zombie`).

**IT FOLLOWS, AND IS SAID HERE AS THE BRIEF ASKS:** any kill the engine credits to him counts while the knife is in his
hand (a stone cast, a Blast Fungus throw, a Scorch burn that finishes later), and a kill made WITH the knife that
finishes after he has put it away does not. The stat lags the hand by at most one reconcile pass (5 ticks), so a knife
drawn in the same tick as a kill does not count, and one put away up to 5 ticks before still does.

### S5 — KEPT: WHERE, WHEN, AND WHAT A CRASH LOSES (CC'S CALL, FOR THE SEAT)

**READ, the per-player stores:** the PROFILE (`PlayerProfile` through `PlayerRepository`, one JSON file per player:
element, class, lifetime XP, the Nexus and stone settings), the accessory file, the build file. **Souls are stored in the
PROFILE**, the nearest of the three: it already holds his element (which gives the base) and lifetime XP, whose save
discipline is the one for a per-kill number.

- **The field:** `PlayerProfile.soulsOrNull` (JSON key `souls`), the `maxSummons` pattern: boxed, **no schema bump**,
  absent reads 0 (`souls()`), a negative reads 0, never full; every `with...` carries it (reflection-scanned). A value
  Gson cannot parse fails the WHOLE profile load, as any corrupt field does today: the session then has no profile, the
  pool is never seeded (reads 0) and nothing is saved over the file.
- **The live value is the pool.** `SoulsService` (paper, no Bukkit API) seeds the pool from the profile ONCE, on the first
  loop pass after the profile has loaded, AFTER that pass reconciled his max, so the stored value meets his real ceiling.
  Until seeded: a kill gains nothing (traced), and quit writes nothing back.
- **When it is written:** every change (a gain, a clamp, `rpg souls set`) puts the new value into the profile CACHE at once
  (`ProfileService.setSouls`, no disk write: `addLifetimeXp`'s discipline, a file write per kill being the forty-player
  shape this project refuses). The disk gets it with the profile's next save: **quit** (`RpgListeners.onQuit`:
  `SoulsService.onQuit` writes the pool's STORED amount into the cache, then the pool is cleared, then
  `ProfileService.onQuit` saves), **server stop** (`SoulsService.saveAll` before `saveAllAndClear`), or any write-through
  setter (a cell pick, a level-up, a Nexus setting).
- **What a crash loses:** the souls changed since the last save of his profile.
- **Death:** nothing clears the pool on death (READ: the pool's only `clear` callers are the quit handler and the mana
  refill), and the stats' fresh registration at respawn loses nothing (S2's stored-amount clamp).
- **The selftest (D2's pattern):** the run's snapshot CAPTURES his stored souls (`souls=` on the CAPTURED line) and the
  RESTORE writes them back (`souls=` on the RESTORED line, `NOT-RESTORED` if refused) through `SoulsService.restore`:
  the profile cache now, the pool cleared and he UNSEEDED, so the loop's next pass re-seeds it against the max his
  RESTORED armour gives. A quit in that window keeps the restored value (`aQuitWhileLoadedButUnseeded...`).

### S8 — THE ACTION BAR AND THE SHEET

`StatsBarText.of(..., currentSouls, maxSouls)`: a souls field `☠ <current>/<max>`, whole numbers, DARK_GREEN, **LAST,
after mana**, only when `showsSouls(max)` (the ROUNDED max at or above 1). The seven-argument form is this at max 0, so a
player with max 0 gets a bar equal, child for child, to today's (`SoulsBarAndSheetTest`, all four layouts). Because it is
last it moves no index: the layout table gains two children at its end and mana keeps its index. The glyph is the Undead
element's `damage_symbol` (`☠`) and the colour its `<dark_green>`: SEAT PLACEHOLDERS.

The stats sheet (and the Nexus stats head, which renders the same lines) gains `☠ Max Souls    <n>` and `Soul
Harvesting<n>` (wider than the label column, so unpadded, as `Cooldown Reduction` is), LAST, each only above 0, DARK_GREEN.
**A sheet with no souls is the eight lines of today**, so no frozen gate's sheet reading moves.

### S9 — SPENDING: THE PATH PROVED, NOTHING SPENDS

**READ, does the loader accept a cost naming "souls": YES.** `AbilitySchema.parseCost` reads `cost.resource` as any
string (default `mana`) with no validation, so an ability file naming `resource: souls` loads today. (READ, not executed
through the loader.) **EXECUTED, the path:** `SoulsPoolTest.aSoulsCost_isRefusedBelow_andSpendsExactlyAtOrAbove`, through
`AbilityService.fireTrigger` and the real pool: at 2 souls a cost of 3 is `InsufficientResource(souls, 3.0, 2.0)` and
nothing is spent; at 3 it spends to 0; at 5 to 2; mana untouched. No content spends souls; no refusal wording is built.

### S10 — THE DEV COMMAND

`/rpg souls` replies `SOULS player=<name> current=<n> max=<n> harvesting=<n> seeded=<true|false>`; `/rpg souls set <n>`
sets them (clamped 0..max by the pool), stores the cache, and replies the same line. **Dev servers only**, gated on the
line after the literal exactly as `mining` is (`MiningDevCommand.permitted(Permissions.DEV, devServer)`). Not a feature.

### 1.1 — TESTS AND MUTATIONS (each: marker present 1, original left 0, line delta 1 against a pristine copy, restored by
`cp`, markers left 0, diff against the pristine copy 0)

Instrument: `mut.sh` (scratchpad): a LITERAL `index()` replacement from environment variables (no regex, so none of the
`perl` delimiter / `\Q` / CRLF traps apply), then `./mvnw -o -q -pl paper -am test -Dtest=<list>
-Dsurefire.failIfNoSpecifiedTests=false -Dmaven.test.failure.ignore=true`, each named class's surefire report removed
before and read after (a missing report says the test did not run).

| # | ruling | mutation | reddened (first failing assertion) |
|---|---|---|---|
| MS1 | S1 | `absentValue` returns the ceiling (mana's behaviour) | `SoulsPoolTest` x 3, `SoulsServiceTest` x 1: "souls start EMPTY: absent is 0, never 30 ==> expected: <0.0> but was: <30.0>" |
| MS2 | S2 | `clampToCeiling` does not write (the clamp left to the read) | `SoulsTransitionTest.theClampStays...`: "re-wearing III does not return the 15 the clamp took ==> expected: <10.0> but was: <25.0>"; `SoulsServiceTest.aClamp...` |
| MS3 | S2 | the element base given to every element | `SoulsPoolTest.theElementBase...`: "element fire ==> expected: <{}> but was: <{element:undead=20.0}>" |
| MS4 | S5 | the save reads the clamped `current`, not `stored` | `SoulsServiceTest.theQuitSavesTheStoredAmount...`: "expected: <23> but was: <0>" |
| MS5 | S3 | a broken weapon still gives | `HeldWeaponSoulsTest`: "broken: none ==> expected: <{}> but was: <{weapon:MAIN_HAND=1.0}>" |
| MS6 | S4 | `floor` made `ceil` | `SoulsPoolTest.perKill...` "expected: <0> but was: <1>"; `SoulsTransitionTest.theGain` |
| MS7 | S4 | the summon-kill arm removed | `SoulsTransitionTest.theKillRule`: "expected: <SUMMON_KILL> but was: <COUNTS>" |
| MS8 | S4 | the gain's cap removed | `SoulsPoolTest.aGain_isCapped...`: "at max: no gain past it ==> expected: <Change[before=30.0, after=30.0]> but was: <Change[before=30.0, after=31.0]>"; `SoulsTransitionTest.theGain` |
| MS9 | S5 | quit writes back an UNSEEDED player | **SURVIVED its first run** (the only row with an unseeded quit had a LOADING profile, which `setSouls` refuses on its own). Row added, `aQuitWhileLoadedButUnseeded_keepsTheProfilesValue`; **MS9b** reddened it: "the restored 23, not the cleared pool's 0 ==> expected: <23> but was: <0>" |
| MS10 | S5 | the quit save removed | `SoulsWiringSignatureTest`: "all three found: -1 1377 1378" |
| MS11 | S8 | the field shown at max 0 | `SoulsBarAndSheetTest` x 2, `StatsBarTextTest` x 8: "expected: <3> but was: <5>" |
| MS12 | S9 | `tryConsume` spends one short | `SoulsPoolTest` x 2: "at 2 ==> Unexpected type, expected: <...InsufficientResource> but was: <...Success>" |
| MS13 | S10 | **first form did not apply** (a two-line literal written with LF against a CRLF file: "OLD NOT FOUND", marker 0, so no result). **MS13b**, CRLF in the literal: the command not dev-gated | `SoulsWiringSignatureTest`: "gated on the line after the literal" |
| MS14 | S5 | the seed ignores the profile (0) | `SoulsServiceTest` x 6: "expected: <[SOULS clamp player=Ben before=23 after=10 max=10 tick=5007]> but was: <[]>" |
| MS15 | S8 | the Max Souls line always shown | `SoulsBarAndSheetTest` "header + today's eight lines ==> expected: <9> but was: <10>"; `StatsSheetTest` x 3 |
| MS16 | S4 | the summon blow not marked | `SoulsWiringSignatureTest`: "started, the store call, finally, ended: -1 127 129 130" |
| MS17 | S4 | the blow mark not counted (nested ends unmark) | `SummonBlowsTest`: "the inner blow ending leaves the outer one marked ==> expected: <true> but was: <false>" |

**Three source needles were stale after this change and were updated, each with its reason in the line:**
`MiningWiringSignatureTest` (`RpgCommand.build`'s call gained `souls`), `SelfTestBuildsTest` (the CAPTURED line gained
`souls=`), `SelfTestTomeStagingTest` (`SelfTestSnapshot.take` gained the souls service).

**A tooling defect, recorded:** a `perl` edit inserting `☠` as `\x{2620}` made perl re-encode the WHOLE of
`StatsBarText.java` (every glyph double-encoded; 17 `StatsBarTextTest` rows red). Repaired byte-exactly (decode, chars
under 256 back to bytes); the file's diff against HEAD then read 40 insertions, 0 deletions.

### 1.2 — CC'S CALLS (this section)

1. The trap fixed IN THE POOL (`startsEmpty`, `absentValue`), not in each caller.
2. `/rpg mana refill` clears mana alone (`clear(owner, resourceId)`).
3. The max-fell clamp compares and writes the STORED amount (`clampToCeiling`), and seeding above the max is clamped and
   traced as a clamp.
4. Souls stored in the profile, cache on every change, disk with the profile's own saves; seeded once per session after
   the first pass that reconciled his max; unseeded players gain nothing and write nothing.
5. The summon blow known by a mark around the store call (`SummonStore`), the third arm of `SoulKillRule`.
6. A `SOULS skip` line for a refusal before the harvesting check; `victim=` is the entity type's key.
7. The gain runs inline on the mob's thread (pool and profile cache, no Bukkit API), so its trace tick is the death's.
8. The Soul Harvesting sheet line takes the skull when the Max Souls line is absent.

## 2. SOUL BANK (`feat/soul-bank`, S6)

`content/enchants/soul_bank.yml`: `display_name "Soul Bank"`, `icon: soul_lantern` (SEAT PLACEHOLDER), `max_level 3`,
**`effect: max_souls`** (new, `EnchantEffect.MAX_SOULS`), `class: armor`, NO `armor_slot:` / `element:` / `weapon:`, not
guaranteed, `value_by_level [10, 20, 30]` (BEN). So it rolls in armor's NORMAL slots of every piece, as Mana Bank does.

- **The gate:** `MAX_SOULS -> Gate.ARMOR_ONLY` in `EnchantDefinition`, beside MAX_MANA, HEALTH_REGEN and
  COOLDOWN_REDUCTION; curved; no levels list. Universal, a fighting class and shield are refused (`SoulBankTest`).
- **The scan, `SoulBankModifierItems`**, `ManaBankModifierItems` line for line: the four `ARMOR_SLOTS`, a broken piece
  skipped on the loop's first line, a carried piece never read, absent-not-zeroed, the authored value (no score term:
  flat), key `soulbank:<SLOT>`. **Merged with `Souls.elementBaseSources` into the ONE max-souls reconcile** (the first
  argument of `SoulsService.reconcile`), never a reconcile of its own. Two pieces sum (the reconciler's sum of keys).
- **The tooltip:** the stat block gains `Max Souls: +30` (`ArmorLoreLines.MAX_SOULS_LABEL` = the sheet's word), the value
  in `StatsBarText.SOULS_COLOR`, by `ArmorItems`' usual `addBonus`; **CC'S CALL: placed LAST** among the bonus lines.
  The effect suffix (item hover, enchant table, `/rpg enchant show`): `(+30 Max Souls)`. All SEAT PLACEHOLDERS.

### 2.1 — RECOUNTS (each recounted from source, the command beside it)

| recount | before | after | command / control |
|---|---|---|---|
| shipped enchants | 30 | **31** | `ls paper/src/main/resources/content/enchants/*.yml \| wc -l` = 31; five assertion sites (`ArmorPoolsTest`, `EnchantLoaderTest`, `SummonerPoolsTest`, `UniqueSlotContentTest` x 2) |
| enchants naming no element or weapon | 14 | **15** | `grep -L -E '^(element\|weapon):' .../enchants/*.yml \| wc -l` = 15 |
| armor's normal pool | 6 | **7** | `growth, mana_bank, mana_battery, protection, recovery, soul_bank, unbreaking` on all 28 pieces; 3 list sites + 28 `MASTER_POOLS` rows; 37 replacements predicted, 37 made, 0 of the old forms left |
| T13 cases | 1686 | **1854** | 28 pieces x 3 levels x 2 scores = 168, all moved: PREDICTED, then read `T13: 1854 cases (weapons 618, armor 1218, shields 18), 582 where the engine moves nothing` |
| `golden-lore.txt` | | **0 / 0** | predicted unmodified (no rendering in it carries an enchant); `git status --porcelain` on it prints nothing |

`ManaBatteryTest.armorsNormalPool_isFive_onEveryPiece` and `RecoveryTest.armorsNormalPool_isSix_onEveryPiece` asserted
six before this branch and seven after it; both are renamed `armorsNormalPool_isTheShippedSeven_onEveryPiece` and their
javadocs say since when. `ArmorDurabilityWiringTest`'s scanner list gains `SoulBankModifierItems.java`.

### 2.2 — MUTATIONS (the same instrument and discipline as 1.1)

| # | mutation | reddened (first failing assertion) |
|---|---|---|
| MB1 | `MAX_SOULS -> Gate.MAIN_HAND_ONLY` (delta 2: the case list spans lines) | `SoulBankTest` x 6: "refused: ... class: universal ==> expected: <0> but was: <1>"; the shipped file itself refused |
| MB2 | the scan's broken skip removed | `SoulBankModifierItemsTest`, `ArmorDurabilityWiringTest`: "SoulBankModifierItems.java: a broken piece's enchant source is absent" |
| MB3 | the scan walks the chest alone (pieces would not sum) | the same two |
| MB4 | Soul Bank's map not merged into the max-souls reconcile | `SoulBankModifierItemsTest.theLoopMerges...`: "expected: <1> but was: <0>" (`SoulsWiringSignatureTest` stays green: it reads the element's base, not the merge) |
| MB5 | the tooltip line not added | `SoulBankTest` (score 100 level 1), T13: "168 tooltip lines disagree with the engine" |
| MB6 | the suffix reads `Max Mana` | `SoulBankTest`: "expected: < (+10 Max Souls)> but was: < (+10 Max Mana)>" |

### 2.3 — CC'S CALLS (this section)

1. The Max Souls stat line placed last among the bonus lines, in the souls colour.
2. The two stale pool-size test names renamed rather than left asserting a number their names deny.

## 3. THE SOUL KNIFE (`feat/soul-knife`, S7)

`content/weapons/soul_knife.yml`, shaped as `bone_club.yml`: `display_name "Soul Knife"`, `class melee`, `element
undead`, `rarity rare`, `material iron_sword` (BEN, all six); `attack_damage 71`, `attack_speed 0.6` (BEN); **no `sweep`
key** (BEN: "No Sweep"); no tier, no recipe, no `craft_result` (BEN: loot only); in no loot table (the world loot pass is
not built); `left_click` melee, `weapon_damage` element `undead`, reach 3.0 and arc 120 (the swords', SEAT PLACEHOLDER);
**`soul_harvesting: 1`** (BEN), the declared field S3 reads, no special case on the id anywhere; flavor two lines, SEAT
PLACEHOLDER (*"Thin, cold, and patient."* / *"What it cuts, it keeps."*). No guaranteed enchant. **Undead damage applies
no status** (BEN): `undead.yml` authors no `applies_status` and gains none (asserted with an anchored needle and its
control on `fire.yml`).

**The tooltip** gains one line under Attack Speed: `+1 Soul Harvesting`, in the souls colour (`WeaponLoreLines
.soulHarvestingLine`, the declared field, whole; no line for a weapon granting none). SEAT PLACEHOLDER.

**The iron sword wears and can break**, and a broken knife harvests nothing (S3).

### 3.1 — RECOUNTS

| recount | before | after | command / control |
|---|---|---|---|
| shipped weapons | 27 | **28** | `ls paper/src/main/resources/content/weapons/*.yml \| wc -l` = 28; `BootCountLinesTest` (R0c's Loaded line), `UniqueSlotContentTest` (`weapons()`, `withElement`) |
| gear definitions (Mint-on-craft line) | 61 | **62** | `Mint-on-craft: 42 indexed, 42 claiming, of 62 gear definitions` (no claim: 42 unchanged) |
| shipped gear asked (`UniqueSlotContentTest`) | 69 | **70** | `MASTER_POOLS` gains `soul_knife=sharpness,unbreaking` (a melee pool; undead has no element enchant) |
| `ChronosCooldownTableTest.everyShippedWeaponTrigger` | 31 rows | **32** | `soul_knife/left_click base=0 I=0 II=0 III=0 floor=0`: a melee swing stamps 0 |
| T13 cases | 1854 | **1866** | sharpness 3 + unbreaking 3, x 2 scores = 12. **READ off the run's T13 line FIRST and then reconciled by that arithmetic: not a prediction.** `T13: 1866 cases (weapons 630, armor 1218, shields 18), 588 where the engine moves nothing` |
| `golden-lore.txt` | 154 renderings | **156** | **PREDICTED +23 / −1** (an 11-line base block, an 11-line `soul_knife + sharpness 3` block, the footer modified) and **READ +23 / −1**; `REGENERATED` printed and `git status` shows the file modified |

The edits to the four count-carrying test files: 11 predicted, 11 made.

### 3.2 — MUTATIONS

| # | mutation | reddened (first failing assertion) |
|---|---|---|
| MK1 | the loader never reads `soul_harvesting` | `SoulKnifeContentTest` x 2: "BEN: +1 Soul Harvesting ==> expected: <1.0> but was: <0.0>" |
| MK2 | the tooltip line not added | `GoldenLoreTest`: "A shipped tooltip changed." |
| MK3 | `undead.yml` gains `applies_status: scorch` (an INSERTION: the original text survives inside it, so "original left" is 1 by construction and the marker grep cannot speak; one line added) | `SoulKnifeContentTest.undeadDamageAppliesNoStatus`: "no applies_status key at column 0" |
| MK4 | `soul_knife.yml` gains `sweep: 0.5` (an insertion, as MK3) | `SoulKnifeContentTest.itDoesNotSweep`: "expected: <0.0> but was: <0.5>" |

### 3.3 — CC'S CALLS (this section)

1. The flavor's two lines (SEAT PLACEHOLDER).
2. The tooltip line's place (under Attack Speed and any crit line) and colour (the souls colour).

## 4. THE GATE (THE ONE GATE BRANCH, `feat/souls-gate`)

**This is the pointer; the account is `docs/gates/GATE-souls.md`.** One command reads the frozen -3 gates,
recovery-chronos and this one: `/rpg selftest smolder-3+solar-flare-3+recovery-chronos+souls`. Eight rows (SO1 to SO8),
AUTO but for ONE ask (SO3's, 3600 ticks). SAFETY: this gate adds 0.000 (every mob a frozen NoAI zombie); the whole
command's sum stays 8.000. R0 recounted: 31 enchants, 28 weapons, 62 gear definitions, 604 scenarios across 65 gates.

**One dev-tooling change rides this branch, a CC'S CALL:** `rpg critchance`'s floor lowered from 0 to −1, so SO7 can
stage the crit away (a −1 fixture in the off hand: the chance clamps to 0). Nothing a player holds can carry a negative
chance.

**OWED by the boot, listed in the gate:** souls kept through a death, a relog and a restart (unit-held); the Undead base
20 (no row can set the element); the bar's absence at max 0 (his screen); a summon's kill (no row stages a summon).

**Its mutation, MG1:** the floor put back to 0.0 reddened `SoulsGateCommandTest.theCritChanceFixtureAcceptsMinusOne`
(marker 1, original 0, delta 1, restored by `cp`, markers left 0).

**THE SEAT'S REVIEW, 2026-11-28, one defect fixed in place (the gate had never been approved):**
- **D1:** the ten drop kills were spheres of 8 from F (`distance=..8`), reaching outside the pad's cleanup box; now each is
  the volume `x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4` (x −0.5 .. 5.5, dy 0 .. 4, z −1.5 .. 3.5 from F), inside the box. The row-start
  CLEAN could not do it instead (READ: it removes selftest-tagged entities only; the item clear is the pad step's, once per
  setup, and takes no orbs).
- **D2:** SO7's `kill @e[tag=t]` is `kill @e[tag=selftest,distance=..64]`, the other rows' form.
- **D3:** a new lint rule, `UNBOUNDED_KILL`, with `UnboundedKillLintTest`; it flags one other gate, `summoner` (SM8C),
  frozen and OWED. Mutations: **MU1** (the rule off) reddened the shipped-gate scan and the unit case; **MU2** (the D1 gate
  put back from 811d5fef, as a probe) reddened `SoulsGateCommandTest`'s lint row, naming both kills.

## 5. AFTER THE ABORTED BOOT OF 08e7d273 (2026-11-29): GATE-souls-2, THE PARSE CHECK, THE TWO COMMENTS

**THE SEAT'S ERRORS, FOR THE RECORD (the seat's own words, 2026-11-29):**
- The seat approved D1's command form from the diff without requiring a READ that vanilla accepts it.
- The seat approved GATE-souls.md without noticing that #351 changes RC1's and CH1's pool lines for a stacked boot.

(CC wrote both: the form was CC's proposal, and the omission CC's. The general rule is now in `verification.md`, under
the R0 entries: *a gate written for a stacked boot restates every content-derived line of the earlier gates that the
stack moves, rows included*.)

- **G1, `GATE-souls-2`** (`.yml`, `.md`, index): SO1R to SO8R are SO1 to SO8 step for step but for the ten drop kills;
  RC1R and CH1R are RC1 and CH1 step for step, re-predicted with this stack's pool of seven and the roll bands EXECUTED for
  a pool of seven through the real roll (`SoulsTwoGateArithmeticTest`). Typed alone: `/rpg selftest souls-2`.
- **G2, the drop kill** is `execute positioned ~-1 ~-1 ~-2 run kill @e[type=…,dx=5,dy=3,dz=4]`, READ by javap on the
  deployed server jar (the three READs are in `GATE-souls-2.md`): the tested box is x −0.5 .. 5.5, dy 0 .. 4, z −1.5 ..
  3.5 from F, inside the pad's box, containing the zombie's column.
- **G3, the parse check, by the BOOTING STEP** (`booting.md` 5a), not at selftest load: READ, the Paper API's
  parse-without-execute is `Commands.getDispatcher()` inside the lifecycle event (`RpgPlugin`) and its
  `CommandSourceStack` has no public factory, so a parse at load needs more than the selftest package. Each vanilla
  command is checked from the console as `execute if entity @s run …` (nothing executes), bracketed by `say` lines and a
  failing control. The gate's table lists all 50 distinct commands; `SoulsTwoGateCommandTest` holds it to the file.
- **G4:** `SoulsTransition`'s javadoc and `soul_bank.yml`'s comment now quote Ben's ruling ("A because keep inventory
  is on so you don't lose your armor when you die"). Comment text only.

## 6. THE MERGE OF #346 TO #353 (2026-11-29), AND WHAT WENT WRONG IN IT

Ben, verbatim: "good to merge". The seat's merge approval of the same day, verified from origin. Squashed bottom-up by
`.claude/skills/merge-procedure`: `03201906` (#346), `99442663` (#347), `342ef9cb` (#348), `6ea1f7da` (#349),
`704c9f5d` (#350), `8b9ba7e2` (#351), `a02c0590` (#352), `95f04a00` (#353). Each squash's tree equals its branch's
tree; master's tree after the last is `a11478e967100fbfa2e44961697ead59208a0b63`, the readings head's. Every
`check-absorbed.sh` verdict (ABSORBED, control PASS) is in its PR's conversation. Each rebase was `--onto` master from
the base's ORIGINAL tip, with patch ids and tree read equal before the push; each PR's checks were read against the
head squashed. CI on master `95f04a00`: push run 46232799314, success.

**DEFECTS, recorded because a squash body could not carry them (they happened during the merge):**

1. **The first rebase script took the wrong "original" base for #348.** It read the base from `origin/feat/recovery`,
   which was by then the REBASED tip `fc623295`, not `af6abd19`, the tip `feat/chronos` actually sat on. The patch-id
   check fired (three ids before, one after) and the script STOPPED before pushing or deleting. Fixed by making the
   original tip an explicit argument; #348 was then rebased from `af6abd19`, ids and tree equal.
2. **And a filter decided an outcome.** The two scripts were chained as `step | grep && merge`, so `grep`'s exit status,
   not the step's, let `merge.sh` run after the STOP. It tried to squash #348's un-rebased head; GitHub refused it
   (`not mergeable`, mergeStateStatus DIRTY), so nothing merged. Every later step was chained on the step's own exit
   status, unfiltered. This is verification.md's "never let a filtered command decide an outcome", met again.
3. **Two squash subjects say "(NOT RUN)"**: #349's and #353's were taken from the PR titles, written before the boots.
   Both gates RAN; their bodies say so and carry the readings. The subjects cannot be changed on master.
