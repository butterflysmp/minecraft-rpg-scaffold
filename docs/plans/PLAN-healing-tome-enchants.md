# PLAN — THE HEALING TOME REWORKED INTO ENCHANTS (Radiant Pulse, Pulsar, Overflow, Refund) (`feat/healing-tome-enchants`)

**Status: BUILT, NOT BOOTED.** Written 2026-12-01 on `feat/healing-tome-enchants`, stacked on `docs/accessory-stack-merge-notes`
(#378, `2698c12d`), from the seat's brief *"THE HEALING TOME REWORKED INTO ENCHANTS"* (T1 to T8). The stack's ONE gate branch
is not opened (Ben's Blink Tome rework comes next); this plan carries this piece's rows and predictions (section 6) for it.

## Ben, verbatim (spelling his)

- *"Let's rework the tomes. Healing tome to start"*
- *"1. Radiant Pulse - Heals 10/20/30 HP to each ally in an 8 Block Radius every 12s / 2. Read #1 / 3. Column 2: Pulsar -
  Decreases the cooldown of Radiant Pulse by 1s/2s/3s; Column 3: Overflow - Increases Healing Output by 5/10/15 HP; Column 4:
  Refund - Self Heals for an extra 5/10/15 every pulse / 4. Yes it's the same. Don't forget it should heal friendly summons
  too"*
- Still in force: *"3. No, only the first column enchant starts"*; *"It heals you and any players near you. This will change
  when we add a party system to heal only players and their Summons within your party."*; *"Only heals when someone is hurt"*.

## 1. WHAT WAS BUILT, RULING BY RULING

| ruling | the code | the test |
|---|---|---|
| **T1** four accessory-only enchants, every number in its own file | `content/enchants/radiant_pulse.yml` (`value_by_level [10, 20, 30]`, block `radiant_pulse:` with `radius: 8`, `interval_ticks: 240` and the look), `pulsar.yml` `[20, 40, 60]`, `overflow.yml` `[5, 10, 15]`, `refund.yml` `[5, 10, 15]`; all `class: accessory`, `max_level: 3`. `EnchantEffect.RADIANT_PULSE`, `PULSAR`, `OVERFLOW`, `REFUND`; `EnchantBehaviour.RadiantPulse` (radius > 0, interval >= 1, refused by name); `EnchantLoader` reads the block; `EnchantDefinition` gates all four `ACCESSORY_ONLY`, curved | `HealingTomeEnchantsTest.t1_*` (the shipped files; in no pool, every GearClass, with a roster control; every refusal by name, with two loading controls) |
| **T2** Radiant Pulse is the behaviour; the three modify it, as a DECLARED property of the effect; one worn item | `EnchantEffect.modifies()` / `modifierTerm()` (constructor fields, never a list of ids); `AccessoryLoader` refuses a modifier without its behaviour by name; `AccessoryContributions.EnchantedSlot` (each contributing slot's OWN levels by id, never merged across slots); `RadiantPulseTerms.of` reads one item's levels; `TomePulses` re-reads them at each step | `RadiantPulseTest.t2_*`; `AccessoryContributionsTest.t2_*`; `HealingTomeEnchantsTest.t2_*`; `TomePulsesWiringTest.t5_pulsarRaised…` (the step at 240 already reads `interval=220`) |
| **T3** one pure function | core `RadiantPulse.terms` (interval = base − INTERVAL mods; ally = heal + ALLY_HEAL mods; self = ally + SELF_HEAL mods; 0 = no pulse; an interval below 1 tick refused, never floored, and `AccessoryLoader` asks it at every column's top level) | `RadiantPulseTest.t3_*` (13 named rows written out, all 256 combinations, the ranges 180..240 / 10..45 / 10..60, the refusal); `HealingTomeEnchantsTest.t3_*` (the SHIPPED files through it) |
| **T4** who is an ally | core `RadiantPulse.isAlly` / `decide` (players, him included, and SUMMONS; never a mob, animal, villager or stand; the wearer gets SELF, everyone else ALLY; capped at what each misses); paper `TomePulses.kindOf` (a summon is a body the summon store OWNS) and `apply` (the engine's one heal path, `CombatantStats.heal`, on the body's own thread; an orphaned summon is skipped) | `RadiantPulseTest.t4_*`; `TomePulsesWiringTest.t4_*` (the REAL clock: his wolf healed 10, he unhurt gains nothing, a hurt cow and zombie never; an orphan never) |
| **T5** when it fires | the tome's timer rule KEPT (section 2); a step with no hurt ally writes nothing; a changed interval applies from the step AFTER the one already due (CC'S CALL 1); trace `PULSE start`, `PULSE fire`, `PULSE heal`, `PULSE stop`, `PULSE look` | `TomePulsesWiringTest.t5_*` (nobody hurt over three intervals; the first heal at the next step of the same clock; Pulsar raised and lowered mid-interval: fires 240, 460, 680, 900 then 1120, 1360, 1600, one task pending throughout; taken off) |
| **T6** the tome | `healing_tome.yml`: the `behaviour:` block replaced by `enchants:` radiant_pulse 1, pulsar 0, overflow 0, refund 0; everything else unchanged. The look moved into `radiant_pulse.yml`'s block. DELETED: `AccessoryBehaviour.HealingPulse` and `Targets`, `HealingPulses` and its test, the loader's `healing_pulse` parse, its lore arm | `HealingTomeEnchantsTest.t6_*` (the shape; an OLD-FORM item, its meta carrying only the accessory id, reads as minted: I active, three locked); `AccessoryLoaderTest` (`type: healing_pulse` is now refused as unknown) |
| **T7** the table and prices, unchanged paths | none: the M4 path | `HealingTomeEnchantsTest.t7_*` (four columns; each unlock then level-up by its own click; kept by the M5 read; 352 / 910 / 2920 at power 0) |
| **T8** what he sees | `RadiantPulseTerms.itemLines` (tooltip and sheet), `aloneLine` / `modifierLine` (the table's cells), arms in `AccessoryLore`, `Accessories.wornEnchants`, `EnchantEffectLine` | `HealingTomeEnchantsTest.t8_*` (the tooltip WHOLE at mint, at Pulsar I, at all III; the sheet parts; the four cells) |

**THE TOTAL (T7):** every column to III from the mint, at power 0: Radiant Pulse I→II→III `910 + 2920 = 3830`; each of the
other three unlocked and raised to III `352 + 910 + 2920 = 4182`, three times `12546`; **16376 XP points** (executed in
`t7_*`).

**Shipped counts that moved, each recounted from its own command:** enchant files 32 to 36 (`ls content/enchants/*.yml |
wc -l`, five pins); enchants naming no element or weapon 16 to 20 (`grep -L -E '^(element|weapon):' content/enchants/*.yml |
wc -l`); the G1 exceptions in `EnchantLoaderTest` 1 to 5. `UniqueSlotContentTest`'s loader has no enchants, so the
now-enchantable tome is refused there as the necklace and the Clump already are (`grep -l '^enchants:'
content/accessories/*.yml` = those three): accessories 8 to 7, gear 71 to 70, the snapshot 71 to 70. The golden lore loses
the tome's 8 lines for the same reason (predicted `1 / 8`, read `1 / 8`); its tooltip is pinned in `t8_*`.

### THE MUTATIONS (2026-12-01, on the working tree)

Each a literal edit read from the environment (`index`/`substr`, no delimiter to break) of a needle counted at exactly 1, from
a pristine scratchpad copy, restored by `cp` and checked by `cmp` (all "identical"); marker present 1 and original left 0 and
1 line changed, for every one. The test run is the classes named, which hold the rule. Afterwards `grep -rl MUTX core/src
paper/src` finds only `ProfileServiceTest` (its own word, the control). One first try was REFUSED by the runner, not applied:
a two-line needle against a CRLF file counted 0; redone on one line.

| mutation | edit | red (first assertion) |
|---|---|---|
| T1-RADIUS | `radius: 8` → `9` in `radiant_pulse.yml` | `t1_theFourShippedFiles` *"Ben: 8 blocks, every 12s"*, `t3_theShippedNumbers`, `t8_theSheetParts…` (*"within 9 blocks"*) |
| T1-VALIDINTERVAL | the record's `intervalTicks < 1` → `< 0` (core, installed) | `t1_radiusAndIntervalAreDeclaredAndValidated_byName` (interval 0 loads) |
| T2-MODREFUSE | the loader's modifier check never fires | `t2_aModifierWithoutRadiantPulseIsRefusedByName` (*"[LOADED]"*) |
| T2-ATFIRE | the step pulses with the levels read at START, not at the step | `t5_pulsarRaised…` *"expected interval=220 … but was interval=240"* |
| T2-DECLAREDTERM | every modifier read as ALLY_HEAL, not its declared term | `t3_theShippedNumbers` *"expected 220/10/10 but was 240/30/30"*; both `t8_*` |
| T3-REFUND | Refund added to the ally term | `RadiantPulseTest.t3_everyCombination` *"1001 expected 240/10/15 but was 240/15/15"*; the named rows; the ranges |
| T4-ALLYKIND | SUMMON swapped for MOB in `isAlly` | `t4_theKindOfEachHeal` *"[self, player, summon] but was [self, player]"*; `t4_theTable`; `t5_nobodyHurt…` |
| T4-OWNED | a summon is any `Tameable`, not a store-owned body | `t4_aSummonTheStoreNoLongerOwns_isNotHealed` (two fires) |
| T5-NOFIRE | a step with nobody hurt still writes its line | `t4_aSummonTheStoreNoLongerOwns…` (*"healed=0"*), `t4_levelI…` (*"[240, 480, 720, 960, 1200]"*), `t5_nobodyHurt…` |
| T5-RESTART | a changed interval never restarts the clock | `t5_pulsarRaised…` *"[240, 460, 680, 900] but was [240, 480, 720, 960]"* |
| T6-MINT | the tome's Radiant Pulse `starts_at: 1` → `2` | `t6_anOldFormTome…` *"expected 1 but was 2"*, `t6_theShippedTome`, `t8_…` *"identical across mints"* |
| T8-SELFLINE | the "and heals you for N" line dropped | `t8_theSheetParts…`, `t8_theTooltip…` (all III) |

**What no unit test holds:** the Bukkit calls (`getNearbyEntities`, `spawnParticle`, `playSound`) are stand-ins; the gate
reads them. T7 has no mutation of its own: it is the M4 path, held by #375's `M4-READKEEPS`.

## 2. READS (each marked)

- **What an enchant file could declare before this: READ** (`EnchantLoader.parse`): `display_name`, `max_level`, `effect`,
  `class`, `value_by_level`, `icon`, `requires`, `element`, `weapon`, `guaranteed`, `armor_slot`, `ability_description`,
  and at most ONE behaviour block from `BEHAVIOUR_BLOCKS` (`shockwave`, `airburst`, `shatter`, `focused_beam`,
  `grant_trigger`, `cast_tune`, `hit_chain`, `scorch_boost`, `cluster_bombs`, `drumming_beat`). Nothing else. So radius and
  interval were added as an eleventh block, `radiant_pulse:`, read by the same method, validated by its record. No second
  place holds 8 or 240 (`grep -rn -E '^\s*[a-z_]+: (240|8)\b'` over `content/enchants` and `content/accessories`: the one
  file's two lines).
- **Today's hurt rule: READ** (the deleted `HealingPulses.isCandidate` / `decide`): a body is hurt when its custom health is
  below its custom max; candidates alive (custom health above 0, not dead), not spectators, in his world, feet within the
  radius of his feet INCLUSIVE; one heal each, `min(term, missing)`. Kept, with summons now candidates (T4).
- **Today's timer rule: READ** (the old `TomePulses`): one `RepeatingTask` per wearer on his entity thread, ANCHORED at the
  reconcile pass that first sees the pulse active (an equip, a login, a class change, a respawn; up to 4 ticks after the
  act); first step one interval out, then every interval, WHETHER OR NOT anyone is hurt. **While nobody is hurt the clock
  keeps running and a step heals nobody** (it wrote `TOMEPULSE … healed=0`); **the first heal after someone is hurt comes at
  the next step of the same clock**, 1 to interval ticks later; never re-anchored by a wound. It stops on inactive, quit and
  death; a re-equip is a new task one interval out. KEPT, with the interval now T3's.
- **How a summon is healed: READ.** A summon's health lives in the SAME store as a player's: `SummonService.spawn` calls
  `ctx.stats().bootstrapIfAbsent(body, health, …)`; its damage is `RpgListeners.onSummonDamaged` → `applyDamageAs` →
  `BukkitCombatant.applyNow` → `ctx.stats().damage`; `RpgPlugin` builds one `CombatantStats` and gives it to
  `AdapterContext` and to the pulse. So the heal path already existed (`CombatantStats.heal`, what `applyHeal` and regen
  use); **no new heal path was added.** A summon's owner: `SummonStore.Summon.owner()`; every owner is a player
  (`SummonService.cast` takes a `Player`), READ.
- **What was deleted with HealingPulse: READ** (`git grep` over main and test, both 0 hits for `HealingPulse`,
  `healing_pulse` (one prose mention), `heal_per_level`, `TOMEPULSE` in main): the record and `Targets`; `HealingPulses`
  and `HealingPulsesTest`; `AccessoryLoader`'s `healing_pulse` branch and its three-argument `number`;
  `AccessoryLoreLines.behaviour`'s pulse arm; `TomePulses.pulseLine`/`targetLine` and its `ProfileService`, `Keys` and
  `PlayerLevel` reads; `AccessoryFixtures.radiantPulse`; four rows of `HealingTomeGateArithmeticTest` (its class javadoc
  says which and why). The Blink behaviour is untouched; `BlinkTomesWiringTest.blinkOfFindsTheBlink…` lost the pulse it
  used as its "something else" (the Blink is now the only behaviour type).
- **Frozen gates naming the old behaviour: READ** (`git grep -l "TOMEPULSE\|healing_pulse\|Radiant Pulse" -- docs/gates`):
  `GATE-healing-tome.md` and `GATE-healing-tome-r0b.ps1`, `GATE-accessory-stack.md`, `GATE-blink-tome.md`,
  `GATE-held-target.md`; scenarios naming the tome: `selftest/GATE-healing-tome.yml`, `selftest/GATE-accessory-stack.yml`.
  **None edited.** A later boot of any of them reads the new pulse: the stack's gate restates what it needs (the stacked-boot
  rule).
- **Can a mage cast the Bone Whistle: UNVERIFIED** (`bone_whistle.yml` is `class: summoner`; whether weapon use is gated on
  the profile class was not read). The rows below stage it as section 6 says; the gate branch READS it first.

## 3. CC'S CALLS

1. **A changed interval applies from the step AFTER the one already due.** The step that reads a new interval pulses at its
   own tick, ends its task, and starts one at the new interval in the same tick: no step doubled (one task at a time, pinned
   by `pending() == 1`), none skipped. The alternative, rescheduling the pending step, could fire at once or twice when the
   cut exceeds the time left.
2. **A step that heals nobody writes nothing** (the brief's row 2); the old every-step line (H10) is gone. `PULSE start`
   and `PULSE stop … reason=inactive|ended|interval|quit` are kept, renamed from `TOMEPULSE`.
3. **A summon is a body the summon store owns.** A tagged body the store no longer owns (an orphan awaiting the sweep) is a
   mob, and is re-checked at the heal.
4. **The look:** particles and the heart on every body healed; the sound to a healed PLAYER only (a summon hears nothing).
   `PULSE look` is the trace line.
5. **The tooltip:** Radiant Pulse's line carries the numbers ALL the item's levels give (`for 45 every 9s`), with a second
   line `and heals you for N` only when Refund raises his heal; each modifier's line at its own level. The table's cell shows
   each enchant ALONE at the level. The sheet's parts are the tooltip's.
6. **Icons:** `beacon`, `recovery_compass`, `honey_bottle`, `glow_berries` (none used by another enchant).
7. **A worn item whose Radiant Pulse is locked or absent** (only a modifier) starts no clock.
8. **The loader asks T3's function at every column's top level** and refuses an accessory whose interval could fall below
   1 tick (no shipped file can).

## 4. OPEN FOR BEN (and the placeholders)

- **Every wording** (`Heals allies within 8 blocks for 10 every 12s`, `and heals you for 60`, `-1s Radiant Pulse
  cooldown`, `+5 Radiant Pulse healing`, `+5 Radiant Pulse self-heal`), and the four icons.
- **Other players' summons are healed too** (SEAT PLACEHOLDER 2026-12-01) until a party system exists.
- **Raising Pulsar takes effect after the pulse already due**, not at once (CC'S CALL 1).
- **F1, FOR THE SEAT: AN OLD TOME'S LORE IS NOT RE-RENDERED.** A tome minted before this change READS as Radiant Pulse I
  with three locked columns everywhere the STATE is read (the pulse, the table, the sheet: `t6_anOldFormTome…`). Its stored
  tooltip TEXT is the old one (`Every 4s, heals hurt players …`) until something re-mints it; the table's unlock and level-up
  do, and nothing does on login or equip (READ: `AccessoryItems.refreshLore`'s only callers are `mint`, `remint` and
  `GearItems.refreshLore`'s callers: the anvil, the roll, the gear score). The tome is loot only with no source, so only
  `/rpg give` copies on the test server exist. Nothing was built for it.

## 5. OWED

- Another player's heal, and another player's summon healed (no second player on a boot).
- F1 above, if the seat rules a refresh.

## 6. THE GATE ROWS (for the stack's one gate branch; NOT RUN, predicted 2026-12-01)

**GAME MODE: SURVIVAL**, every row. Every standing gate rule applies; R0 and the parse check are the gate branch's.

**Carried staging, every row (as `GATE-healing-tome`'s):** armour off (the four `item replace … air`), `clear_inventory`,
`clear_state`, `accessory: "clear"`, `rpg playerxp set @s 1 levels`, `class: "mage"`, `saturation: "0"`, `rpg heal 1000000`,
`rpg mobtrace on`; then `rpg give healing_tome`, `hold: healing_tome`, `accessory: "equip 0"`. Night (`time set 18000`)
for HE7 (a zombie burns at noon). **His clock:** `PULSE start player=<him> accessory=healing_tome slot=0 interval=<I>
tick=T0` at the reconcile pass after the equip; steps at `T0 + I·k`; every prediction of a fire names its step.

**The wolf (HE3, HE5, HE6):** `bone_whistle` at `rpg gearscore set 100`, so its max is 100 (READ `bone_whistle_wolf.yml`
`health: 100` × 100/100). Wounded by the SM9R instrument (a NoAI zombie, `damage <wolf> 1 minecraft:mob_attack by
<zombie>`, priced from the zombie's seeded attack by `SummonHitPrice`), the zombie killed after. **The per-hit price is OWED
EXECUTED on the gate branch** (READ only for a player: 15.000 at score 100, SM3A); the rows read the wolf's `before` off the
`PULSE heal` line and need only its MISSING to exceed the term. The class order for the cast is the gate branch's READ
(section 2).

| row | staging | predicted (AUTO unless marked) |
|---|---|---|
| **HE1** the tooltip WHOLE at mint | two `rpg give healing_tome`, `probe_held` on each | both: name `"Healing Tome" [blue]`; lore `["Radiant Pulse I" [gray]; "" []; "Heals allies within 8 blocks for 10 every 12s" [gold]; "Mage class accessory" [gray]; "" []; "Rare Accessory" [blue]]` (EXECUTED: `HealingTomeEnchantsGateArithmeticTest.he1_*`); identical. Ben half: what renders. **An old-form tome** (a book carrying only the accessory-id tag; its give command the gate branch's, parse-checked at 5a): equipped, `PULSE start … interval=240`; at the table, four columns, Radiant Pulse I active, three locked. Its LORE is NOT the mint's (F1). |
| **HE2** nobody hurt | equip, `wait: 500` | exactly one `PULSE start … interval=240`; **no** `PULSE fire` and no `PULSE heal` line (two steps, nobody hurt) |
| **HE3** level I, his summon hurt | wolf out, one zombie hit, equip, wait past the next step | `PULSE fire player=<him> interval=240 ally=10 self=10 healed=1 tick=T0+240k`; `PULSE heal target=<wolf> kind=summon amount=10.000 before=b after=b+10.000`; no `kind=self` line (he is full); his HEALED tap shows no pulse heal |
| **HE4** he is hurt (the ONE wound) | equip, wait for `PULSE start`, `rpg damage 15` | `HURT before=15.000 after=15.000`, `Custom HP: 85/100` (EXECUTED); at the next step `PULSE fire … ally=10 self=10 healed=1`, `PULSE heal target=<him> kind=self amount=10.000 before=b after=b+10.000`, b one of 85.000, 85.200 … 87.400 (at most 12 payments of 0.2 at saturation 0) |
| **HE5** the table, then all III | **Ben:** at the table, four columns; Radiant Pulse I→II→III and each of the three unlocked and raised to III, each click's XP read; equip; `rpg playerxp set @s 9 levels` (max 100→140, no wound, EXECUTED); wolf hit until missing at least 45 | **Ben's clicks:** 910, 2920; then for each column 352, 910, 2920; total 16376 at power 0. Then `PULSE start … interval=180`; the first fire `PULSE fire … interval=180 ally=45 self=60 healed=2`; `PULSE heal target=<wolf> kind=summon amount=45.000`; `PULSE heal target=<him> kind=self amount=<140 − b> after=140.000` (b from 100.000 to 102.400: missing 37.6 to 40, under 60, so he is filled; the 60 is the fire line's own term). The next fire 180 ticks after the first (the wolf still hurt). **THE ONE ASK, here: "Did you see the pulse heal you and your wolf?"** |
| **HE6** each modifier alone | three tomes staged at (I, I, 0, 0), (I, 0, I, 0), (I, 0, 0, I) (the table, or the gate branch's READ verb); wolf hurt by at least 15; for Refund `rpg playerxp set @s 5 levels` (max +20, no wound) | Pulsar: `interval=220 ally=10 self=10`, two fires 220 apart; Overflow: `interval=240 ally=15 self=15`, wolf `amount=15.000`; Refund: `interval=240 ally=10 self=15`, wolf `amount=10.000`, him `amount=15.000` (missing 17.6 to 20) |
| **HE7** a frozen zombie and a cow, hurt, in range | night; a NoAI zombie and a NoAI cow 3 blocks away, each wounded once; the control pair (two `probe` reads of each, 20 ticks apart, before the wear, predicted EQUAL); equip; `wait: 500` | no `PULSE fire` (he is full, no summon); each mob's custom health after equals its control reading |
| **HE8** taken off; the Blink Tome unchanged | from HE4's staging, `accessory: "clear"` before the step; then `rpg give blink_tome`, `probe_held`, equip | `PULSE stop player=<him> reason=inactive` within 5 ticks of the clear; no `PULSE fire` after it. The Blink Tome's lore and its behaviour lines exactly as `GATE-blink-tome.md` predicted them (re-read there, quoted in the gate) |

**SAFETY (S-1 to S-3):** the ONE wound to Ben in the whole command is HE4's `rpg damage 15`: **15.000**, EXECUTED
(`HealingTomeEnchantsGateArithmeticTest.theOneWound_andTheSafetySum`: `before=15.000 after=15.000`, `85.000/100.000`). No
score, attack attribute or difficulty term reaches it (READ: `damageSelf` calls `stats.damage(id, W, id, true)`). HE5 and
HE6 hurt him by RAISING HIS MAX, which is no wound (EXECUTED: no DAMAGE change, `100.000/140.000` and `100.000/120.000`).
Every zombie hit in the command targets the WOLF by selector; the zombie is NoAI. **The sum for the whole command:
15.000, under 20.000.**
