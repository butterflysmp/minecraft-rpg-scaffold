# PLAN — RECOVERY AND CHRONOS, TWO ARMOR ENCHANTS (2026-11-28)

**Status: BUILT, NOT BOOTED.** From the seat's brief of 2026-11-28, via Ben. Stacked on #346 `feat/ultimates-3`
(`cdbd5766`, from master `2386162e`, tree `f784d7d5`), whose two gates are frozen and NOT RUN. The stack, bottom up:
`feat/recovery` (this section), `feat/chronos` (section 2), and the ONE gate branch at the top,
`feat/recovery-chronos-gate`, carrying `GATE-recovery-chronos.md`. One typed command reads smolder-3, solar-flare-3 and
this stack's gate.

## BEN'S WORDS, VERBATIM, 2026-11-28

Shown the armor pool (Protection, Growth, Mana Bank, Mana Battery, Unbreaking; slots 0 and 1 empty on every piece):

> "Recovery - The same as mana battery but for health regen
> Chronos - Decreases weapon and ability cooldowns by 10/20/30% (This does not include ultimate abilities)"

Asked how Chronos adds up across pieces, which slot, what counts as a cooldown, and where he sees it:

> "Chronos will be Chestplate only"

**NOT STATED by Ben:** the Blink Tome's cooldown under Chronos; the stats-sheet line. Both SEAT PLACEHOLDERS (section 4).

## 1. RECOVERY (R1 TO R5)

### R1 — THE FILE, `content/enchants/recovery.yml`

`display_name "Recovery"`, `icon: glistering_melon_slice` (SEAT PLACEHOLDER 2026-11-28), `max_level 3`,
`effect: health_regen`, `class: armor`, `value_by_level [1, 2, 3]` in health per FIVE SECONDS (the sheet's unit, as Mana
Battery's). No `armor_slot:`, no `element:`, no `weapon:`, not guaranteed: armor's NORMAL slots (2 and 3) of every piece.

### R2 — `EnchantEffect.HEALTH_REGEN`, HELD TO `ARMOR_ONLY`

Built exactly as `MANA_REGEN`: `EnchantDefinition`'s Gate switch (`DEFENSE, MAX_HEALTH, MAX_MANA, MANA_REGEN,
HEALTH_REGEN -> Gate.ARMOR_ONLY`), `curved` true, no behaviour. The scan is `RecoveryModifierItems`,
`ManaBatteryModifierItems` line for line: the four `DefenseModifierItems.ARMOR_SLOTS`, each worn piece's
`EnchantValues.totalFor(..., HEALTH_REGEN)`, a broken piece skipped (`ArmorDurability.isBroken`, the loop's first line),
a carried piece never read (it walks the armor slots only), absent-not-zeroed (`HealthRegen.boosts`), key
`recovery:<SLOT>`, disjoint from the TEMP fixture's `regen:<SLOT>`.

### R3 — THE ONE SEAM, THE ONE CONVERSION, AND WHAT SATURATION DOES

**READ, the seam:** `PlayerHealthSystem`'s reconcile loop makes ONE call for the stat,
`stats.reconcileHealthRegenModifiers(id, merged(merged(HealthRegenModifierItems…, fromSet.sources(HEALTH_REGEN)),
fromAccessories…, fromFragments…, fromLevel…))`. The leather set's bonus enters as `fromSet.sources(HEALTH_REGEN)` and
the accessories' `HEALTH_REGEN` as `fromAccessories.sources(HEALTH_REGEN)`, both through
`AccessoryContributions.sourceValue` -> `HealthRegen.contribution`, whose javadoc names it "the ONE place a regen bonus
becomes a stat modifier". **Recovery's map is merged into that call's FIRST argument, beside the TEMP fixture and before
the set** (Mana Battery's place in the mana reconcile). No second reconcile and no new clock: `HealthRegenSystem` pays
`rate x dt` every 20 ticks off the stat, as it does today.

**READ, additive:** `Stat.value()` is `base` plus the sum of every modifier (`Stat.java`), and the player's base is
`HealthRegen.BASE_PER_SECOND` = 0.2 (`HealthState`). So Recovery ADDS to every other source.

**THE CONVERSION (R3: "the SAME named conversion the leather set uses (no second literal 5)").** READ: the leather set's
conversion was a private division inside `ArmorSetBonus.engineValue` (`value / HEALTH_REGEN_AUTHORED_SECONDS`, which is
`StatsSheetLines.RATE_WINDOW_SECONDS`). A record's instance method cannot be called on an enchant's value, so **CC'S
CALL: the division is hoisted to `HealthRegen.perSecondFromPerFiveSeconds(v) = v / StatsSheetLines.RATE_WINDOW_SECONDS`
(Mana Regen's twin), and `engineValue` and `RecoveryModifierItems` both call it.** Leather's engine value is unchanged
(0.4 per second, pinned by `RegenTooltipsSheetUnitTest` and `RecoveryChainTest.recoveryAndLeather_shareOneConversion`).
The alternative was a second call site dividing by `ArmorSetBonus.HEALTH_REGEN_AUTHORED_SECONDS`: the same constant,
two expressions. `HEALTH_REGEN_AUTHORED_SECONDS` stays, and is asserted equal to the window.

**SATURATION, READ, `HealthRegen.healAmount`:** `Math.min(ratePerSecond * multiplier * window, max - current)`, where
`ratePerSecond` is `stats.healthRegenValue(id)` (READ, `HealthRegenSystem`), the WHOLE stat. **So saturation multiplies
the whole rate, base and every bonus, by `SATURATED_MULTIPLIER` = 5. Recovery's bonus is multiplied exactly as the
leather set's is** (EXECUTED, `RecoveryChainTest.saturation_multipliesTheWholeRate_bonusIncluded`: III's stat 0.8/s pays
0.8 a window unsaturated and 4.0 saturated; the bonus alone 0.6 and 3.0).

**THE CHAIN, EXECUTED (`RecoveryChainTest.theChain_authoredToTheSheet`), the sheet's Health Regen line:**

| worn | stat /s (raw) | printed |
|---|---|---|
| nothing | 0.2 | `1.00/5s` |
| I | 0.4 | `2.00/5s` |
| II | 0.6000000000000001 | `3.00/5s` |
| III | 0.8 | `4.00/5s` |
| III + II | 1.2000000000000002 | `6.00/5s` |
| III x 4 | 2.6 | `13.00/5s` |
| III + II + the leather set's 2 | 1.6 | `8.00/5s` |

### R4 — THE TOOLTIP, AS MANA BATTERY'S, LINE FOR LINE

- **Stat block** (`ArmorItems.statLore`): one line `Health Regen: +3/5s`, the health colour (`StatsBarText.HEALTH_COLOR`),
  through `ArmorLoreLines.recoveryValue` = the scan's conversion and contribution, back out through
  `StatsSheetLines.perFiveSecondsBonus`. **CC'S CALL: placed after Mana Battery's line** (the two regen lines adjacent;
  the record adds them in that order). Label `ArmorLoreLines.HEALTH_REGEN_LABEL` = `StatsSheetLines.HEALTH_REGEN_LABEL`.
- **Effect suffix** (`EnchantEffectLine`: item hover, enchant menu, `/rpg enchant show`): `(+3 Health Regen/5s)`.
- Both wordings **SEAT PLACEHOLDER 2026-11-28, OPEN FOR BEN**. The sheet's Health Regen line shows the total, as today.
- T13 (`TrueTooltipsConsistencyTest`) gains a Recovery arm: the line equals the scan's own per-second modifier through the
  sheet's formatter. **Its count, PREDICTED before the run: 1476 + 28 pieces x 3 levels x 2 scores = 1644, all 168
  moved. READ: 1644** (the suite is green at `EXPECTED_CASES = 1644`).
- **`golden-lore.txt`, PREDICTED: unmodified, 0 / 0** (no armor rendering in it carries an enchant, as for Mana Battery).
  READ: `git status --porcelain` on the file prints nothing after the suite.

### R5 — POOLS AND RECOUNTS

Armor's normal pool goes from five to SIX on all 28 pieces: `growth, mana_bank, mana_battery, protection, recovery,
unbreaking` (file-name order). Slots 0 and 1 unchanged on this branch. The cascade's largest tier is 4, so the slot
tallies' distribution does not move; only `normalPool=` and which ids can appear do.

| recount | before | after | command / control |
|---|---|---|---|
| shipped enchants | 28 | **29** | `ls content/enchants/*.yml \| wc -l` = 29; five assertion sites (`ArmorPoolsTest`, `EnchantLoaderTest`, `SummonerPoolsTest`, `UniqueSlotContentTest` x 2) |
| normal enchants | 12 | **13** | `grep -L -E '^(element\|weapon):' content/enchants/*.yml \| wc -l` = 13 |
| armor rows in `UniqueSlotContentTest.MASTER_POOLS` gaining `recovery` | | **28** | 28 occurrences replaced on 24 lines (one line holds several), 0 of the old string left |
| T13 cases | 1476 | **1644** | predicted, then read |

### RECOVERY'S MUTATIONS (each: marker present 1, original gone, line delta against a pristine copy, restored by `cp`, markers left 0)

| # | mutation | reddened |
|---|---|---|
| MR1 | `HEALTH_REGEN -> Gate.MAIN_HAND_ONLY` (delta 2: the case list spans lines) | `RecoveryTest`, 7 (the shipped file refused; universal and mage load) |
| MR2 | the scan skips the conversion | `RecoveryModifierItemsTest` |
| MR3 | `HealthRegen.perSecondFromPerFiveSeconds` divides by 1 | `RecoveryChainTest` x 4 (and leather's 0.4 with it) |
| MR4 | **removed only `HealthRegen.contribution` from the tooltip: SURVIVED, an EQUIVALENT mutant** (`contribution` is the identity). Re-run as MR4b: the tooltip skips the conversion | MR4b: T13 (168 lines), `RecoveryTest` x 2 |
| MR5 | Recovery's map dropped from the merge | `ArmorSetWiringSignatureTest` |

## 2. CHRONOS (T1 TO T9)

### T1 — THE FILE, `content/enchants/chronos.yml`, AND HOW ARMOR'S SLOT 0 IS OFFERED

`display_name "Chronos"`, `icon: clock` (SEAT PLACEHOLDER 2026-11-28), `max_level 3`, `effect: cooldown_reduction`,
`class: armor`, **`armor_slot: chest`**, `value_by_level [10, 20, 30]` in PERCENT. Not guaranteed.

**READ, how armor's slot 0 is offered.** `EnchantRollItems.slotZeroKey(armor)` is `EnchantRoll.armorSlotPool(slot)`
(`"armor_slot:chest"` for a chestplate), and an `armor_slot:` enchant's `Rollable.weapon` is that same key
(`EnchantRollItems.roster`), so `EnchantRoll.weaponPoolFor` puts Chronos in the slot-0 pool of every chestplate and of
nothing else. **READ, a one-candidate pool:** `EnchantRoll.roll` asks `cascade.count(min(remaining, 4))`, and
`CandidateCascade.count` returns at least one for any non-empty pool, because the shipped cascade's last tier
(`enchant_candidates.yml`, `candidates: 1`, `chance: 1.0`) always lands. **So every chestplate's slot 0 offers Chronos
on every roll.** **READ, `guaranteed`:** `EnchantDefinition` refuses `guaranteed: true` without a `weapon:` (G1), and an
`armor_slot:` enchant has none, so "guaranteed" means nothing for armor and is not used. **What makes it behave as
Ben's piece-specific slot: `armor_slot: chest`, and nothing else** (EXECUTED, `ChronosTest`: the seven chestplates'
slot-0 pool is `[chronos]`, the 21 other pieces' is empty; 500 rolls of an iron chestplate offer it 500 times, 500 of an
iron helmet leave slot 0 empty 500 times, through the shipped cascade's own loader).

### T2 — THE STAT, `cooldown_reduction`, AND ITS SCAN

`HealthState.cooldownReduction = new Stat(0.0)`, a percent, its own target (the quiver percent's shape);
`CombatantStats.reconcileCooldownReductionModifiers` / `cooldownReductionValue`. `EnchantEffect.COOLDOWN_REDUCTION`,
held to `ARMOR_ONLY` (`EnchantDefinition`'s Gate switch), curved. The scan, `ChronosModifierItems`: a broken piece
skipped first (D3'), absent-not-zeroed, key `chronos:CHEST`, one reconcile of its own in `PlayerHealthSystem` (one source
today; a later source merges into that call). Additive (`Stat.value()`). **Clamped to 0..90 where it is READ**
(`CooldownReduction.clamp`, called by the seam, the sheet and the tooltip), never in the stat.

**CC'S CALL: the scan walks the CHEST slot only.** Chronos rolls on a chestplate's slot 0 and nowhere else, so that is
the only place shipped play can put it. The alternative, the four armor slots as the other scans walk, would let two
dev-staged pieces stack past anything a rolled piece can grant.

### T3 — THE ONE SEAM, `core/combat/CooldownReduction`

`reduce(base, percent) = min(base, max(4, round-half-up(base x (1 - clamp(percent) / 100))))`, the half-up made on
integers (`(2n + 100) / 200`, `n = base x (100 - p)`) so no double sits one ULP off a half. `start(base, percent, kind,
inFlightFloor)` is the only caller of `reduce` in main code: it reduces only a kind that is reduced, records the percent
APPLIED, and raises the volley's in-flight floor again after the percent. **The percent is READ ONCE, AT THE START:** it
rides `CombatantSnapshot.cooldownReductionPercent`, frozen by `BukkitCombatant.snapshot` on the caster's own thread at
the press (as attack speed is), and the tracker stores only the tick the cooldown ends, so nothing recomputes a running
cooldown (EXECUTED, `AbilityServiceChronosTest.aRunningCooldown_isNeverRecomputed`: 98 started, the chestplate off, a
refused press 20 ticks later reads 78, never 120). `FLOOR_TICKS = 4` is a SEAT PLACEHOLDER (a guard).

**T3's TABLE, EXECUTED (`CooldownReductionTest.theTable`):**

| base | 0% | 10% | 20% | 30% | note |
|---|---|---|---|---|---|
| 140 | 140 | 126 | 112 | **98** | Blast Fungus (CH2, CH3) |
| 80 | | | | **56** | Blast Fungus with Fast and Fungal III (CH4) |
| 100 | 100 | 90 | 80 | **70** | Solar Lance (CH5) |
| 16 | 16 | 14 | 13 | 11 | the Boltor (14.4, 12.8, 11.2) |
| 12 | 12 | 11 | 10 | 8 | 10.8, 9.6, 8.4 |
| 8 | 8 | 7 | 6 | 6 | 7.2, 6.4, 5.6 |
| 5 | | 5 | | 4 | 4.5 -> 5 (HALF UP); 3.5 -> 4 |
| 15 | | 14 | | 11 | 13.5 -> 14; 10.5 -> 11 |
| 6 | | | | 4 | 4.2 -> 4; and at 90% 0.6 -> the floor, 4 |
| 4 / 3 / 0 | | | | 4 / 3 / 0 | never above the base |
| 100 | at 95% and 200%: 10 | | | | clamped to 90 |
| 100 | at -10%: 100 | | | | never lengthens |

### T4 — EVERY CALL THAT STARTS A COOLDOWN, PLACED (READ on this branch)

The tracker's set call is `CooldownTracker.trigger`. Every call in main code, by `git grep -n -E
"\b[a-zA-Z]+\.trigger\((caster\.id|id,|player\.getUniqueId|victim)" -- '*/src/main/java/*'`:

| call | what starts it | placed |
|---|---|---|
| `AbilityService.java:309`, `resolve`, via `fireTrigger` | every weapon trigger: `WeaponService.fire` (`WeaponService.java:47`, `:56`, `:62`), called from `WeaponFire.java:231` (a summon cast: the Bone Whistle), `:236` (a direct summon order), `:238` (every other press: staves, Blast Fungus, bows' shots, the Boltor, the Plume's taps through `attemptFan` -> `attempt`) | **(i) WEAPON, reduced** |
| `AbilityService.java:309`, via `cast(..., Kind)` from `StoneCaster.java:173` | the stone's Left and Right | **(ii) ACTIVE, reduced** (`Kind.ofSlot`) |
| the same, from `StoneCaster.java:173` | the stone's Q | **(iii) ULTIMATE, not reduced** (`Kind.ofSlot`) |
| the same, from `RpgCommand.java:2464` (a non-op's `/rpg cast <id>`) | an ability by id | the kind of the SLOT the id is equipped in (`Equipped.slotOf`), else **OTHER, not reduced** |
| `BlinkTomes.java:271` | the Blink Tome's `accessory:blink` | **(iv) ACCESSORY, not reduced** (SEAT PLACEHOLDER), through the seam, traced |
| `StoneNotice.java:74`, `NexusCollisionNotice.java:86`, `SummonNotice.java:25`, `ArmorBrokenNotice.java:28`, `BrokenNotice.java:103`, `PlumeNotice.java:179`, `QuiverNotice.java:154`, `ShieldBrokenNotice.java:77` | an action-bar message's throttle on the same tracker, under a reserved key | **(v) not a cooldown: unreduced, not traced** (CC'S CALL: they are message throttles; tracing them would flood the trace) |
| `MeleeHits.java:131` | a per-VICTIM hit window on its own tracker (`windows`) | **(v) melee's, unreduced** |

**Not a call to the tracker, listed so the set is closed:** `StoneCaster.java:160` and `RpgCommand.java:2463`
(`castUnchecked`: a recast follow-up and a dev cast start no cooldown at all); a ranger's reload (`Quivers`' deadline;
`QuiverSweep.java:129` draws its vanilla sweep); the Plume's draw (`PlumeDraw`); a summon's cadence; Updraft's recast
window (`RecastTracker`); a status's clock; melee attack speed and charge (vanilla's, and a melee weapon's `left_click`
trigger stamps 0); the selftest's timers (`SelfTestDrivers` resets vanilla's attack cooldown, and clears this tracker
through `clear_state`); a mob's (the Phalanx's blink, `MobShooter`). **Nothing was left unplaced.**

**T4 (i) OVER THE SHIPPED CONTENT, EXECUTED (`ChronosCooldownTableTest.everyShippedWeaponTrigger`, pinned whole):** 31
triggers. Every melee `left_click`, `bow/shot`, `crossbow/shot` and `dragons_plume/draw` stamps 0 and stays 0. The rest:

| trigger | base | I | II | III | in-flight floor |
|---|---|---|---|---|---|
| blast_fungus/right_click | 140 | 126 | 112 | 98 | 0 |
| bone_whistle/right_click | 200 | 180 | 160 | 140 | 0 |
| knell_beam/right_click | 48 | 43 | 38 | 34 | 24 |
| dragons_breath/right_click | 32 | 29 | 26 | 22 | 0 |
| **cursed_emerald/right_click** | 30 | 27 | **24** | **24** | **24** |
| flint_staff/right_click | 24 | 22 | 19 | 17 | 0 |
| breacher, lapis_staff | 20 | 18 | 16 | 14 | 0 |
| boltor, crystal_shard_staff, living_lantern, withered_shortbow | 16 | 14 | 13 | 11 | 0 |
| locust, short_bow | 12 | 11 | 10 | 8 | 0 |
| blaze_kings_staff, dragons_plume/tap1..3 | 8 | 7 | 6 | 6 | 0 |

**`cursed_emerald` is where the CC'S CALL below is visible:** its volley's in-flight floor is 24, so at II and III it
stays at 24 (21 without the call).

### T5 — THE ORDER: FLAT FIRST, THEN THE PERCENT

`AbilityService.resolve` computes `stampedCooldownTicks` (the cast after every active tune; an aspect's change is already
in the derived definition; attack speed on a basic attack; the in-flight floor), which is exactly what it started before
Chronos, and hands THAT to the seam as the base. EXECUTED twice: through `resolve` with a Fast-and-Fungal-shaped tune
(`AbilityServiceChronosTest.theOrder_inResolve`: `base=80 ... ticks=56`), and over the shipped Blast Fungus and Fast and
Fungal III (`ChronosCooldownTableTest.theOrder_flatFirstThenThePercent`: 80, then 56; the other order would read 38).

**CC'S CALL: the volley's in-flight floor is raised again AFTER the percent** (`CooldownReduction.start`'s
`inFlightFloor`), so Chronos can never let a burst be re-pressed while its shots are still flying, as the floor is raised
after attack speed today. The alternative, the percent last with no floor after it, puts `cursed_emerald` at 21 under a
24-tick burst.

### T6 — WHAT HE SEES

- **The engine's "ready in N s" replies follow by themselves. READ:** the stone's action bar is
  `StoneNotice.onCooldown(..., onCooldown.ticksRemaining())`, the weapon's chat reply is `RpgListeners`' `"On cooldown for
  %.1fs".formatted(onCooldown.ticksRemaining() / 20.0)`, and `/rpg cast`'s is the same; `ticksRemaining` is
  `CooldownTracker.ticksRemaining`, the stored end tick less now. A reduced start stores a nearer end tick, so every reply
  reads the reduced time. No code changed for this.
- **The stats sheet:** one line, `Cooldown Reduction` + `30%` (the label is wider than the column, so `StatsSheetLines
  .label` leaves it unpadded and the plain text reads `  Cooldown Reduction30%`), after Crit Damage, in AQUA. **CC'S
  CALL: shown only when above 0** (a sheet with no Chronos is the eight lines of today, and every gate that counts the
  sheet's lines is unmoved); the alternative, always shown, reads `0%` for everyone. The colour is a CC'S CALL too (no
  stat colour means "time"). Wording SEAT PLACEHOLDER. The Nexus stats head shows the same line (it renders
  `StatsSheet.statLines`).
- **A weapon's tooltip Cooldown line stays the item's own** (true tooltips: item-only). Unchanged: T13's weapon arm still
  reads `stampedCooldownTicks`, which has no Chronos term.
- **The Build screen's Cooldown figures stay the base.** Unchanged. SEAT PLACEHOLDER, OPEN FOR BEN.

### T7 — THE CHESTPLATE'S TOOLTIP

- Enchant block: `Chronos III` (EnchantLore, unchanged) with the suffix `(-30% Cooldowns)` (`EnchantEffectLine`'s
  `COOLDOWN_REDUCTION` arm, the clamped percent). SEAT PLACEHOLDER.
- Stat block: `Cooldown Reduction: 30%`, AQUA, placed as Mana Bank's line is (under Defense, after Mana Battery's and
  Recovery's when they are on the same piece), by the same `ArmorLore.StatBonus`. SEAT PLACEHOLDER.
- T13: a Chronos arm (the line equals the clamped percent the seam applies). **PREDICTED 1644 + 7 chestplates x 3
  levels x 2 scores = 1686, all 42 moved. READ: 1686.** **`golden-lore.txt` PREDICTED unmodified (0 / 0)**: no rendering in
  it carries an enchant. READ: unmodified.

### T8 — THE TRACE LINE

`COOLDOWN start player=<name> key=<the tracker's key> base=<ticks after flat changes> reduction=<percent APPLIED>
ticks=<started> kind=<weapon|active|ultimate|accessory|other> tick=<server tick>`, written while trace is on for EVERY
start the engine makes (`AbilityService.onCooldownStart`, bound in `RpgPlugin`, on the caster's own thread) and for the
Blink Tome's (`BlinkTomes`, its own trace). **THE FORM CHOSEN (T8): `reduction=` is the percent APPLIED**, so an ultimate
under Chronos III reads `base=6000 reduction=0 ticks=6000 kind=ultimate`. Pinned whole
(`CooldownReductionTest.theTraceLine`, `AbilityServiceChronosTest`). The message throttles are not traced (T4).

### T9 — RECOUNTS

| recount | before | after | command / control |
|---|---|---|---|
| shipped enchants | 29 | **30** | `ls content/enchants/*.yml \| wc -l` = 30; the same five sites |
| enchants naming no element or weapon | 13 | **14** | `grep -L -E '^(element\|weapon):' content/enchants/*.yml \| wc -l` = 14; Chronos counts here but rolls in slot 0 (`armor_slot:`), not the normal pool |
| armor's normal pool | 6 | **6** | unchanged: Chronos is not a normal |
| armor slot-0 pools by piece | all empty | **chestplate `[chronos]`, helmet / leggings / boots empty** | `ArmorPoolsTest`, `ManaBatteryTest`, `ChronosTest` (7 and 21) |
| T13 cases | 1644 | **1686** | predicted, then read |
| `golden-lore.txt` | | **0 / 0** | predicted, then read |

### 2.9 — A FINDING FOR THE SEAT AND BEN: NAME THE QUANTITY (THE STANDING DECISION), HELD FIRE

Named before the curve, as the standing decision asks. **The quantity is a cooldown in ticks.** (1) ARITHMETIC: it is
continuous for a single press, a clicked press and a stone cast, and ROUNDED for a short cooldown (the table above, half
up). **A HELD right click is QUANTISED:** its real fire interval is `ceil(n / 4) x 4`, an UNTESTED EMPIRICAL FIT
(`standing-decisions.md`) with one measurement, a held 14 firing every 16 (GATE-living-lantern HF1R3, 2026-11-22). Under
that fit Chronos's HELD effect on a fast weapon is partly or wholly swallowed: the Boltor's 16 reduces to 14 / 13 / 11 and
HOLDS at 16 / 16 / 12, so I and II do nothing held and III gives 25%, not 30%. Recorded, not asserted as a measurement,
by `ChronosCooldownTableTest.heldFire_underTheGridFit_isRecorded`. (2) ELIGIBILITY: every player has cooldowns to reduce
(the stone's Actives), but a melee weapon's swing stamps 0 and gains nothing, as Ben's "weapon cooldowns" implies.
**Not a STOP:** no ruling is contradicted (Ben's 10/20/30% are applied exactly at the cooldown the engine starts), and
the seat ruled the arithmetic. **OPEN FOR THE SEAT AND BEN:** whether that is acceptable for held fire, or whether the
reduced value should be re-snapped to the grid.

### CHRONOS'S MUTATIONS (each: marker 1, original gone, delta against a pristine copy, restored by `cp`, markers left 0)

| # | mutation | reddened |
|---|---|---|
| MC1 | half-up made `floor` (`n / 100`) | `CooldownReductionTest` x 2 |
| MC2 | the 4-tick floor removed | `CooldownReductionTest` |
| MC3 | the 90 clamp removed | `CooldownReductionTest`, `ChronosTest` (3) |
| MC4 | `ULTIMATE` reduced | `CooldownReductionTest`, `AbilityServiceChronosTest`, `ChronosCooldownTableTest` (3) |
| MC5 | `resolve` hands the seam the UNTUNED cooldown (the order) | `AbilityServiceChronosTest.theOrder_inResolve` |
| MC6 | the in-flight floor not raised after the percent | `AbilityServiceChronosTest` (the core failure stopped the reactor, so the paper table never ran: **MC6b**, against the table alone, reddened it too: two guards) |
| MC7 | the snapshot carries 0.0, not the stat | `ChronosModifierItemsTest` |
| MC8 | the scan's broken check removed | `ChronosModifierItemsTest` |
| MC9 | the stone passes `ACTIVE` for every slot | `ChronosModifierItemsTest.theKindIsTheSlots` |
| MC10 | `COOLDOWN_REDUCTION -> MAIN_HAND_ONLY` (delta 2) | `ChronosTest` (6) |
| MC11 | the chestplate's line shows a tenth of the percent | T13 (42 lines) |
| MC12 | **first form a COMPILE ERROR** (the `//` marker commented out the closing brace; the helper reported it and counted nothing); MC12b: the sheet line shown at 0 | MC12b: `StatsSheetTest` x 3, `ChronosTest` |
| MC13 | the tome's start made `WEAPON` | `BlinkTomesWiringTest` |
| MC14 | the T8 listener not told | `AbilityServiceChronosTest` x 4 |
| MC15 | a weapon trigger started as `OTHER` | `AbilityServiceChronosTest` x 4 |

### EVERY CC'S CALL IN THIS PLAN

1. R3: the leather set's conversion hoisted to `HealthRegen.perSecondFromPerFiveSeconds`, both callers on it.
2. R4: Recovery's stat line after Mana Battery's.
3. T2: the Chronos scan walks the CHEST slot only.
4. T5: the volley's in-flight floor raised again after the percent.
5. T6: the sheet's line shown only above 0; its colour AQUA (and the chestplate line's).
6. T4: the message throttles on the same tracker are not traced.
7. T4: a non-op's `/rpg cast` takes the kind of the slot the id is equipped in, else OTHER.
8. T8: `reduction=` is the percent APPLIED (0 for a kind not reduced).

## 3. THE GATE (THE ONE GATE BRANCH, `feat/recovery-chronos-gate`)

**This is the pointer; the account is `docs/gates/GATE-recovery-chronos.md`.** One command reads the frozen -3 gates and
this one: `/rpg selftest smolder-3+solar-flare-3+recovery-chronos`. ALL AUTO, no ask, 14 rows (RC1 to RC6, CH1 to CH8).
SAFETY 8.000 for the whole command (RC3's one wound, EXECUTED). The Blink Tome's unreduced cooldown is the unit table's,
and owed to the next gate that stages a blink.
