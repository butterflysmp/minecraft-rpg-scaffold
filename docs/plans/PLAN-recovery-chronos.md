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
