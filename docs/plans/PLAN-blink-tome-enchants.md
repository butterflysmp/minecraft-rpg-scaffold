# PLAN — THE BLINK TOME REWORKED INTO ENCHANTS (Blink with charges, Mirage, Displacement), AND F1 (`feat/blink-tome-enchants`)

**Status: BUILT, NOT BOOTED.** Written 2026-12-01 on `feat/blink-tome-enchants`, stacked on `feat/healing-tome-enchants`
(#379, `b7fa389c`, accepted by the seat that day). From the seat's brief *"THE BLINK TOME REWORKED INTO ENCHANTS"* (B1 to
B8), its **"Displacement" amendment**, the **acceptance of #379** (F1, F2), and the **ruling on CC's stop at F1** (F1a, F1b,
F1c). The tomes' one gate is `feat/tomes-gate`, after this.

## Ben, verbatim (spelling his)

- *"Sent to CC, we'll do the Blink Tome next"*
- *"1. Levels 2 and 3 add one extra charge to it for a total of 3 (change the invisibility time to 6s) / 2. Column 2: Mirage -
  Increases invisibility time by 2s/4s/6s; Column 3: I don't have a name yet, any suggestions, Increases the range of Blink by
  4/8/12 blocks / 3. Everything the same / 4. It should / 5. Armor and held item for now but i might change that when we do
  the pvp pass / 6. that's fine"*
- Offered Farstride, Long Step, Slipstream, Displacement and Vanishing Point: *"Use Displacement instead"*.
- Still in force: any mob within 5 blocks that is a hostile mob targeting him; somewhere safe within range (no mobs within 5
  blocks); *"60s cooldown"*; *"Casting a spell does, a summon whistle does not"*; *"Bosses are NOT exempt"*.

## 1. WHAT WAS BUILT, RULING BY RULING

| ruling | the code | the test |
|---|---|---|
| **B1** three accessory-only enchants, every number in its own file; Displacement is Ben's | `content/enchants/blink.yml` (`value_by_level [1, 2, 3]` = CHARGES; block `blink:` trigger 5, range 16, clear 5, invisibility 120, recharge 1200, the look), `mirage.yml` `[40, 80, 120]`, `blink_range.yml` `[4, 8, 12]` display name **"Displacement"** (id `blink_range`, not renamed). `EnchantEffect.BLINK`, `MIRAGE(BLINK, INVISIBILITY)`, `BLINK_RANGE(BLINK, RANGE)`; `EnchantBehaviour.Blink`; the loader reads the block; T2's refusal (a modifier without its behaviour) holds for Blink's two by the same code. The modifier term is now a shared interface, `core.accessory.ModifierTerm`, which `RadiantPulse.Term` and `Blinks.Term` implement | `BlinkTomeEnchantsTest.b1_*` (the files; Displacement and no `displacement` id; in no pool; the block's refusals by name; a modifier without Blink refused); `BlinksTest.b1_*` (the declared relation) |
| **B2** charges, one pure state machine | core `BlinkCharges` (`settle`, `spend`, `fresh`): max = level; one charge spent per blink; while below max ONE recharge of `recharge_ticks` returns ONE charge and the next starts at that tick; never restarted by a blink; max falling lowers charges, max rising starts a recharge. Paper `BlinkTomes` holds them per player, for the old cooldown's lifetime (dropped on quit and by the selftest's CLEARED; kept through death, unequip, re-equip); the recharge's length through the one seam as an ACCESSORY cooldown (Chronos does not reduce it) | `BlinkChargesTest` (the table over ticks: III's three blinks, a fourth held, ONE back at 1200; a recharge in progress never restarted; a long absence returns each at its own tick; max falling and rising; **level I tick for tick against the real `CooldownTracker`**, the old tome's rule: blinks at 100, 1300, 2500 both ways); `BlinkTomesWiringTest.deathAndQuitEndIt_andQuitDropsTheCharges`, `b2_*` |
| **B3** one function for a blink's terms | core `Blinks.terms` (invisibility = 120 + Mirage: 120 / 160 / 200 / 240; range = 16 + Displacement: 16 / 20 / 24 / 28; trigger and clear never move); `BlinkTerms.of` reads one worn item's levels. A search that finds nothing spends NO charge (K3's rule, kept) | `BlinksTest.b3_theTerms_table` (all 64 combinations, the named rows); `b3_theSearchsBound_atRange28_andItNeverReadsAnUnloadedChunk`; `BlinkTomeEnchantsTest.b3_*` (the shipped files) |
| **B4** an accepted cast ends the invisibility: ONE rule, one place | core `AbilityService.CastAccepted`, told in `resolve` (a stone's `cast`, a weapon's `fireTrigger`) and in `castUnchecked` (a stone's recast follow-up), never for a refusal; `CastSpec.endsBlink()`, a declared property, false only on `Summon` and `DirectSummon`; paper binds it once in `RpgPlugin`. `WeaponFire`'s own CAST site and its class check are removed. **The MELEE rule stays its own** (section 2) | `AbilityServiceCastAcceptedTest` (accepted stone, trigger and recast told; on cooldown, no mana, locked, unknown not told; the exemption by type); `BlinkTomesWiringTest.b4_*` (one listener, no class, `CAST` named once in paper), `aMeleeHitEndsIt_whereItLands_aRuleOfItsOwn` |
| **B5** what stays visible | no change: Ben, *"Armor and held item for now but i might change that when we do the pvp pass"*. The open item is CLOSED | none |
| **B6** the Ender Dragon attacks a blinked player | no change: Ben, *"that's fine"*. The owed item is CLOSED | none |
| **B7** the tome; `AccessoryBehaviour` deleted | `blink_tome.yml`: the `behaviour:` block replaced by `enchants:` blink 1, mirage 0, blink_range 0; nothing else changed. DELETED: `AccessoryBehaviour` (the record, `Blink`), `AccessoryContributions.ActiveBehaviour` and its list, `AccessoryDefinition.behaviour`, the loader's `parseBehaviour`/`parseBlink` and helpers, `AccessoryLoreLines.behaviour` and the sheet's behaviour part, `AccessoryLore`'s behaviour block, `BlinkTomes`' `CooldownTracker` use. **A file that writes `behaviour:` is refused by name** ("removed 2026-12-01: an ability is now an enchant"). `modifiers:` stays | `BlinkTomeEnchantsTest.b7_*`; `AccessoryLoaderTest.aBehaviourBlockIsRefusedByName` (blink, healing_pulse, beside modifiers; with a control that modifiers still load) |
| **B8** the table and prices; what he sees | unchanged paths; three columns. `Blinks.lines` / `modifierLine` (core), `BlinkTerms.itemLines` / `aloneLine` / `modifierLine`, `AccessoryEnchantLines` (the one dispatcher the tooltip and sheet ask, Radiant Pulse's family then Blink's), `EnchantEffectLine` arms | `BlinkTomeEnchantsTest.b8_*` (three columns, prices, **total 12194**; the tooltip WHOLE at mint and at all III; the sheet parts; the cells); `BlinksTest.b8_theLines` |
| **F1a** carried accessories: NO CHANGE | `GearRefresher.refresh` (join, `/rpg refresh`) re-mints a carried accessory through `AccessoryItems.remint`, writing the honoured state and the current lore, as shipped | `BlinkTomeEnchantsTest.f1_theRoutes` (the route); `f1_theRemintsHalves_onOldFormItems_ofBothTomes` (old-form items of both tomes honoured as minted, lore built from it; bought levels kept) |
| **F1b** equipped accessories re-minted AT THE READ; no store write | `AccessoryItems.fromStore`: the ONE function, decode then `remint`, never writes; `EquipmentMenu`'s render and unequip (cursor or shift-click) pass through it, and the menu holds no other decode | `f1_theRoutes` (two calls, no `VaultCodec.decode` left in the menu, `fromStore` writes nothing); `f1b_anOldFormEquippedTome_contributesAsLevelI` (an old-form Healing Tome pulses 240 / 10 / 10; an old-form Blink Tome blinks with 1 charge, 16, 120) |

**Shipped counts that moved, each recounted from its own command:**
- enchant files 36 to 39 (`ls content/enchants/*.yml | wc -l`, five pins);
- enchants naming no element or weapon 20 to 23 (`grep -L -E '^(element|weapon):' content/enchants/*.yml | wc -l`);
- the G1 exceptions 5 to 8;
- in `UniqueSlotContentTest` (whose loader has no enchants: `grep -l '^enchants:' content/accessories/*.yml` = 4), accessories 7 to 6, gear 70 to 69, the snapshot 70 to 69;
- the golden lore loses the Blink Tome's block, predicted `1 / 10` and read `1 / 10`.

### THE MUTATIONS (2026-12-01, on the working tree)

The runner and the method are #379's (plan section 1 there): a needle counted at exactly 1, a literal `index`/`substr` edit,
the marker counts, the line delta against a pristine copy, `cp` restore and `cmp`. Every one read marker 1, original 0,
1 line changed, restored identical. Afterwards `grep -rl MUTX core/src paper/src` finds only `ProfileServiceTest` (the
control). **Two first tries were REFUSED by the runner (needle count 0), never applied:** a two-line LF needle against a CRLF
file; redone with CRLF in the needle.

| mutation | edit | red (first assertion) |
|---|---|---|
| B1-BLOCK | `range: 16` → `17` in `blink.yml` | `b1_theThreeShippedFiles…` *"Ben: 5, 16, 5, 6s, 60s"*; `b3_theShippedNumbers`; `b8_theSheetParts…` |
| B1-MODREFUSE | the loader's modifier check never fires | `b1_aModifierWithoutBlinkIsRefusedByName` |
| B2-RESTART | every blink restarts the recharge | `b2_aRechargeInProgressIsNotRestarted…` *"rechargeEnd=1300 but was 2100"*; the level III walk |
| B2-ONEATATIME | every owed charge returns at the first tick | `b2_aLongAbsence…` *"[1300, 2500, 3700] but was [1300, 1300, 1300]"*; two more |
| B2-QUIT | quit keeps the charges | `deathAndQuitEndIt_andQuitDropsTheCharges` *"a relog refills"* |
| B3-RANGE | Displacement added to the invisibility | `b3_theSearchsBound_atRange28…` *"2453 but was 797"*; `b3_theTerms_table`; `b8_theLines` |
| B4-UNCHECKED | `castUnchecked` tells nobody | `b4_everyAcceptedCastIsTold…` *"a recast's follow-up … [bolt@0, bolt@200, bolt@400] but was [bolt@0, bolt@200]"* |
| B4-EXEMPT-TYPE | `Summon.endsBlink()` true | `b4_theExemptionIsDeclaredOnTheCastType` *"a summon whistle does not (Ben)"* |
| B4-EXEMPT-WIRE | the listener ignores `endsBlink` | `b4_aCastEndsIt_atTheServicesOneAcceptPath…` *"the declared exemption"* |
| B7-REFUSE | the loader's `refuseBehaviour` call dropped | `aBehaviourBlockIsRefusedByName` (refused for "no modifiers" instead) |
| B8-LINES | the charges line always singular | `b8_theLines` |
| F1B-RENDER | the menu's render decodes without the re-mint | `f1_theRoutes` *"the render and the unequip: expected 2 but was 1"* |

**What no unit test holds:** a real ItemStack. The tests here cannot build one (no server). So the re-mint is held as its two halves (the honoured state, the lore built from it), and the route as source reads; the items themselves are the gate's (BT1 and HE1). The teleport, the invisibility effect and the clock's ticks are the gate's too, as before.

## 2. READS (each marked; accepted by the seat as facts, 2026-12-01, where so noted)

- **The cooldown's lifetime today: READ, accepted.** The `CooldownTracker` key `accessory:blink`.
  - Cleared on QUIT (`RpgListeners.onQuit` → `cooldowns.clear`), by `clear_state`, and by a selftest run's start and end.
  - Not cleared on death, unequip or re-equip.
  - The charges live exactly so.
- **What shows him the cooldown: READ, accepted, nothing.** Its only readers were the check and the trace. Nothing new is shown.
- **The safe-spot search and its bound: READ, EXECUTED.** Every integer column within ⌈range⌉ of his block, and five heights in each:

  | range | columns | spots |
  |---|---|---|
  | 16 | 797 | 3,985 |
  | 20 | 1,257 | 6,285 |
  | 24 | 1,793 | 8,965 |
  | 28 | **2,453** | **12,265** |

  - A column in an unloaded chunk is skipped before any block is read, at every range: `b3_*` uses a ground that throws on any read of an unloaded column, plus a fully unloaded control.
  - **I first wrote 6305 and 9065 by hand for ranges 20 and 24; the run gave 6285 and 8965.** The table is the executed figures.
  - A search that finds no safe spot spends no charge, and waits 20 ticks before searching again (READ, kept).
- **Where the invisibility-ending rule sat, and how the whistle was exempt: READ.**
  - `WeaponFire` ended it on a fired trigger when `weaponClass() != SUMMONER`; the summon and direct-order casts returned before that branch.
  - `RpgListeners.onPlayerMeleeAttack` ended it on a melee hit.
  - Nothing ended it for a stone's cast.
  - Now the CAST rule is AbilityService's accept path, exempt by the declared cast type. On shipped content this matches the class rule: the only summoner weapon, the Bone Whistle, has exactly the two summon casts.
- **Why the MELEE rule stays its own (B4's READ): READ.**
  - `WeaponFire` returns empty for `BasicMelee.isVanillaDriven` before any trigger fires, and that hit lands through vanilla's attack. So no accepted cast exists for it.
  - Two rules, then. CAST covers every cast the service accepts. MELEE covers his melee hit where it lands, after the summon refusal and the broken-weapon cancel.
- **What was deleted with AccessoryBehaviour: READ.** The list is in B7's row.
  - `git grep AccessoryBehaviour -- '*/src/main/*'` finds prose only: three comments saying it was deleted.
  - No `behaviour:` line is left in content (`grep -rln '^behaviour:' content/` empty).
- **Every place an equipped accessory leaves the store toward his eyes or inventory (F1b): READ.** Every `VaultCodec.decode` in paper main:
  - `EquipmentMenu.render` (what the selftest's SCREEN/SLOT dump reads) and `EquipmentMenu.unequip` (cursor, or shift-click to the inventory): both now go through `fromStore`.
  - `Accessories.decode` (stats, through the honoured read, never the lore): untouched.
  - `SelfTestSnapshot.accessoryName` (prints the id and levels, no lore): untouched.
  - `NexusVaultMenu` and `VaultDevCommand` (vault items, not equipped accessories): untouched.
  - **No place shows a stored accessory without decoding it.** `AccessorySheet` and `SelfTestDrivers` read only whether a slot is occupied.
- **Frozen gates naming the old behaviour block: READ** (`git grep -l -E "type: blink|BLINK START|Cooldown: 60s|healing_pulse|TOMEPULSE|turn invisible for 8s" -- docs/gates paper/src/main/resources/selftest`; a bare `behaviour:` also matches ENCHANT behaviour blocks, a false presence, so the needle is the accessory block's own tokens): `GATE-blink-tome.md`, `GATE-blink-tome-r0b.ps1`, `selftest/GATE-blink-tome.yml`, `GATE-healing-tome.md`, `GATE-healing-tome-r0b.ps1`, `GATE-held-target.md`, `GATE-mana-battery.md`. **None edited.** Two arithmetic rows of `BlinkTomeGateArithmeticTest` (BT1's held line, BT2 and BT10's sheet lines) were retired, with the reason in its javadoc. The landing figures row and `BlinkPadLandingTest` stand, on the frozen gate's numbers.

## 3. CC'S CALLS

1. **The modifier term became an interface** (`ModifierTerm`), the one change made to #379's accepted code. `RadiantPulseTerms` casts to its own enum. Nothing in the accepted behaviour moves.
2. **A recharge is logged when observed:** `BLINK recharge player= charges= tick=`, stamped with the tick the charge came back. It is written at the first check that sees it (at most 5 ticks later while worn; at the next equip if not worn).
3. **The recharge starts its trace with T8's `COOLDOWN start` line** under the key `accessory:blink`, only when a recharge starts (never for a blink that leaves one running).
4. **The BLINK line gains `charges=<after>/<max> range=<blocks> invisibility=<ticks>`** at its end.
5. **A table cell for Blink shows its charges** (the line its level moves). The tooltip and the sheet show all four lines.
6. **Wording** (B8): K13's sentences with B3's numbers, and "Casting or attacking ends the invisibility." (Ben's B4 answer).
7. **Icons:** `ender_pearl`, `phantom_membrane`, `chorus_fruit`.
8. **`castUnchecked`'s other caller,** the dev `/rpg cast … unchecked`, now ends a blink too: it is a cast the service accepts.
9. **The selftest's two `cooldowns().reset(… COOLDOWN_KEY)`** were removed. Nothing stores under the key; the `attacked(… CLEARED)` beside each drops the charges.

## 4. OPEN FOR BEN (one list, with #379's still open)

- **A relog refills his charges** (the old cooldown's rule). Death, unequip and re-equip do not.
- **How charges come back:** one at a time, 60 s each, the next starting at once (SEAT PLACEHOLDER).
- **How he sees his charges:** nothing shows them today. Nothing showed the cooldown either.
- **Every wording** of both tomes' lines, and the icons of all seven enchants.
- Other players' summons are healed by Radiant Pulse (SEAT PLACEHOLDER, until parties).
- Raising Pulsar takes effect after the pulse already due.

## 5. OWED

- Another player's heal and another player's summon (no second player on a boot).
- The tomes' gate: `feat/tomes-gate`.
