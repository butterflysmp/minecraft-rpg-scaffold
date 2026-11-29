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
