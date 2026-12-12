# GATE — THE FIRST UPDATE: THE PUNCH, NO LEVEL TERM ON A SWORD, THE BEST FIVE CARRIED, AND ONE ASK (2026-12-12)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** The one gate
of the first update (the seat's gate brief of 2026-12-12 and its Amendment 1, the same day). **Every prediction below was
written before any boot.** No boot without the seat's approval from origin and Ben's own "ready".

**THE STACK** (each on the one above): `master` `008c1b26`; #529 `docs/playtest-notes` (LIGHT); #530 `fix/a-icon-tooltips`
(FULL); #531 `build/a-all-pairs` (LIGHT); #532 `ench/a-unbreaking-durable` (FULL); #533 `fix/b-weapon-cooldown-quiet`
(FULL); #534 `bal/a-mage-and-lore` (LIGHT); #535 `gs/a-best-five` (FULL); #536 `combat/a-punch-and-level` (FULL); #537
`lore/a-order-and-tomes` (LIGHT); this branch, **`gate/first-update`**. It adds no main source: this document, its
scenario and index line, its two tests, the four shared tests' counts, and D1's lines in `docs/PLAYTEST.md`.
**The LIGHT PRs, by number: #529, #531, #534, #537.** PART A is the one boot #531, #534 and #537 owe.

The scenario is `paper/src/main/resources/selftest/GATE-first-update.yml`. Two tests hold it:
- `GateFirstUpdateCommandTest`: the queue (whole, and without GS1), the lint (one known finding, PU1's empty hand: CC'S CALLS), the setup, each hit row's one body (MW1's
  summon with `NoAI:1b` added, its own tag, placed by G1 and probed after), the turn one tick before each attack, each
  row's own hand, GS1's places probed before its number, nothing aimed at him, the one ask, and the parse table.
- `GateFirstUpdateNumbersTest`: every binding number, EXECUTED on the shipped content and the file's own waits (named
  beside each clause below).

**THE SEAT'S G1 TO G5 (`GATE-wolf-enchants.md`, its section THE FIVE CORRECTIONS) APPLY.** G1: each hit row's one body is
placed on its exact point one tick after its summon and read by `probe_at` after the placing. G2: the first probe binds
only what a number needs (the mob's `customHP` before the hit); every VOID clause names the number it protects. G3: no
clause counts ticks; no line a row binds carries a `tick=`, and its order is the log's. G4 does not arise (no bite). G5: no
clause is restated from another gate; MW1's body is cited, not restated.

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** Each clause names its writer.

**GAME MODE.** PART A: no player, no game mode. PART B: SURVIVAL. PU1 to GS1 are AUTO, readings of the server, never of
the client. ASK1 is Ben's own eyes. **No row asks anything of his hands, ground or builds. SAFETY: 0.000.**

## UNREAD HERE, AND THE UNIT TEST THAT HOLDS EACH (the seat's R5)

- **The quiet cooldown** (#533): chat cannot be read from the log. Held by `WeaponRefusalWordsTest` (core) and
  `WeaponRefusalWiringTest`.
- **The Unbreaking pool** (#532): held by `EnchantRollDurabilityTest`, `EnchantRollDurabilityWiringTest` and
  `UnbreakingDurabilityContentTest`.
- **The tooltips' order and the tomes on a real client** (#537): held by `TooltipOrderTest`, `TomeAbilityBlockTest` and
  `GoldenLoreTest` (`golden-lore.txt`).
- **The sidebar's colours** (#537 C1): held by `SidebarTest`.
- **The bite's growl** (#535): held by `BoneWhistleBiteSoundTest`.
- **The 28 pairs' pickers beyond A2's line** (#531): held by `AllPairsContentTest`.
- **The punch's decision for a staff** (#536): PU3 cannot reach it (READ, below: a staff raises no damage event). Held by
  `PunchTest.aStaffAndABowOfOursAreNotAPunch`.
- **If GS1 is NOT RUN (M6):** the walk is held by `GearScoreWiringSignatureTest.theWalkReadsTheWholeInventoryNotTheHotbarAlone`
  and `GearScoreWiringSignatureTest.theArmourSlotIsTheDefinitionsNotThePlaceItSits`.

## THE CLOCK (READ)

- **Each hit row's ticks are the file's own waits**, counted from its one `attack` (tick 0): the placing at -41, the first
  `probe` and `probe_at` and the `aim` at -1, the `attack` at 0, the second `probe` at +5
  (`GateFirstUpdateNumbersTest.hitRows_theTurnAtMinus1_theAttackAt0_theReadsAtMinus1AndPlus5`, executed). Every wait is a
  real wait on his own scheduler (`SelfTestRun`'s class javadoc).
- **`PLAYERHIT` carries no tick.** READ, `TracedHit.line`: `PLAYERHIT caster=… source=… target=<uuid> <type> element=…
  sent=… crit=… triggerScore=…`. So "for the attack" means **in the log between the row's `DRIVE attack` line and its
  `DONE`**. **Its order is the log's.**
- **A `REPLY` line carries no tick.** READ, `SelfTestRun` (`REPLY` + `SelfTestLines.styled`): `REPLY "<plain text>"
  [<colours>]`, logged on his own thread after the command that sent it. **P-R1:** a reply belongs to the earliest
  unanswered command whose text it answers.

## WHAT BEN TYPES

**PART A needs nothing from Ben, and he is not online for it.**

**PART B: nothing, until "R0 PASSED".** Then:
1. **He logs in and types ONE command:** **`/rpg selftest first-update`**. Its setup takes him to the pad. He watches
   four zombies take one hit each, and his inventory change and change back. Nothing hits him.
   **If R0k reads a parse error on the storage form (M6), CC tells him instead to type
   `/rpg selftest first-update.PU1.PU2.PU3.LV1.ASK1`**, and GS1 is NOT RUN.
2. **At ASK1 a gold line asks him:** *"Open the build menu and hover the Vigor, Keen and Ward fragment icons. Are the
   dye lines ('Power', 'Can Dye Sheep') gone from them? Answer: gone, or still there."* He answers in chat in his own
   words. He has three minutes.
3. Then `/stop`, and nothing else.

What the rows change, and what the run puts back: his inventory (cleared, then given an iron pickaxe, a Flint Staff, Iron
Swords and an Iron Chestplate of ours), his worn armour and off hand (emptied in GS1), his accessory slots (cleared in
LV1); night, clear weather, difficulty normal. The run's snapshot puts each back. No row builds a block. **Nothing aims
a hit at him** (SAFETY).

**What appears on the pad:** four zombies, one at a time, NoAI, attack damage 0 and movement speed 0.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

C1. The seat's approval of this gate from origin; Ben's own "ready".
C2. **The heads:** `git ls-remote --heads origin` for master, #529 to #537 and `gate/first-update`, each EQUAL to what the
    seat diffed; CI green on each head by its head commit. `git status --porcelain` prints nothing; `git rev-parse HEAD`
    equals `gate/first-update`'s.
C3. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted.
C4. **No JVM:** the `java.exe` count is 0; `tail` 0.
C5. **A4's BASELINE, copied before the boot rotates it:** `run/logs/latest.log` to the scratchpad, sizes equal, its
    `[Rpg] Build:` line quoted. **PREDICTED: `Build: 4655422b`** (the boot of GATE-playtest, 2026-12-11). Why it stands
    for master's own boot: `git diff --stat 4655422b 008c1b26 -- core/src/main storage/src/main paper/src/main pom.xml
    core/pom.xml paper/pom.xml storage/pom.xml` prints nothing (executed 2026-12-12; the two differ only in
    `docs/gates/GATE-playtest.md`), and no dev boot of `008c1b26` itself exists in `run/logs`. Its count of lines matching
    `WARN]|Refusing|Skipping|SEVERE`: **0** (executed 2026-12-12 on the whole log). If its Build line is not `4655422b`,
    find that boot in `run/logs/*.gz` by its Build line, and name the file used.
C6. **The backup:** `run\world` and `run\plugins\Rpg` to a NEW folder under `C:\Users\Neb91\IdeaProjects\rpg-run-backups\`,
    named for the boot's date and `-pre-first-update`, with file and copy counts. His profile file's bytes, SHA-256,
    `lastSeenEpochMillis` and `lifetimeXp`. **PREDICTED `lifetimeXp` 712580** (READ 2026-12-12, the profile at SHA-256
    `fe0e7f79…b816`); if it differs, LV1's level is re-read (`PlayerLevel.levelFor`) and named before the boot.
C7. The world's saved difficulty, time and weather, before and after.
C8. Config `dev-pack-on-join` read and quoted; no `run\rpgfight`.
C9. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
C10. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a). The feed file is the start mark; the deployed jar's
    mtime must be NEWER than it; then `latest.log`'s first-line time. All three recorded before any other line.
C11. PART A read with 0 players online, R0k included; **"R0 PASSED" in its own message the moment the last R0 line is
    read, its clock time recorded**; his first `joined the game` time beside it.
C12. **Ben types the command, once** (or M6's). Then `/stop`.
C13. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` stopped and named first, then the feeder
    stopped and counted (step 9a). His profile file and the world read again against the backup; every field that moved
    is named.

## PART A — THE DEV BOOT, NOBODY ONLINE (the brief's A1 to A4). IF ANY R0 FAILS, STOP

**A1, the R0 clauses GATE-playtest uses, restated for this head.**

- **R0a:** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API version
  26.3.build.273-stable)`.
- **R0b:** `[packetevents] Loading server plugin packetevents v2.14.0`.
- **R0c:** `[Rpg] Build: <sha>`, `gate/first-update`'s head, shortened, and the tree it was built from named. Not `-dirty`,
  not `unknown`.
- **R0d, THE JAR'S BYTES** (`unzip -p` of the DEPLOYED jar `run/plugins/rpg-0.1.0-SNAPSHOT.jar`, listed by `ls`, piped to
  `sha256sum`), **PREDICTED EQUAL** in each pair:
  - `io/github/butterflysmp/rpg/paper/weapon/PunchHits.class` and `paper/target/classes/io/github/butterflysmp/rpg/paper/weapon/PunchHits.class`
    (the class #536 adds; master's jar has none);
  - `selftest/GATE-first-update.yml` and the checked-out `paper/src/main/resources/selftest/GATE-first-update.yml`.
- **R0e = A2, THE CONTENT LINE.** The main `Loaded` line, `[Rpg] ` and the timestamp stripped, **EQUAL** to the line
  `LiveLoadedLinesTest.theAbilitiesAndPoolsFiguresAreTheSameWithTheDevFlagOnAndOff` printed with the dev flag on
  (executed 2026-12-12 at `94b70918`, quoted from its output):
  `Loaded 34 abilities, 67 visuals, 5 statuses, 7 elements, 43 enchants, 28 pools, 8 fragments, 7 aspects, 32 weapons, 1
  shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10 recipes, 1 ores, 4 vein sizes`.
  The other seven lines of `LiveLoadedLinesTest.LIVE_LINES` (the summons, the ammo, the enchant candidates, the loot, the
  fight, the world damage, the smithing), each **EQUAL** to the test's. **Reported, not bound:** the `Custom recipes:`,
  `Mint-on-craft:`, `Convert-on-arrival:` and `Catalogue:` lines.
- **A3, THE PUNCH:** exactly one `[Rpg] Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in hand`
  (`WorldDamageLoaderTest.theShippedFileCarriesBensShare`, executed 2026-12-12), and **0** `Refusing the punch` lines.
- **R0f, THE SELFTEST COUNT:** exactly one `[Rpg] Selftest: dev server, 832 scenarios across 96 gates [melee-cell, …,
  playtest, first-update]`: 826 across 95 before it, plus this gate's 6 rows (`SelfTestScenariosTest`, executed: 928 keys
  less 96 setups).
- **R0g, THE PACK ON A DEV SERVER:** `[Rpg] PACK file=pack/rpg-pack.zip sha1=a4d838ebdb29f0891f7148d9a87bac192154e96c
  bytes=19822`; `[Rpg] PACK server=none required=false hash=absent`; **0** `[Rpg]` WARNING lines beginning `PACK`. (No
  file under `paper/src/main/resources/pack` and no pack class changes from `008c1b26` to this head: `git diff --stat`,
  executed 2026-12-12, prints nothing.)
- **R0h, CONTENT ON A DEV SERVER:** **0** `CONTENT ` lines, and no `plugins/Rpg/content/.shipped` after the boot.
- **R0i = A4, NAMED ABSENCES, read before his join, against C5's BASELINE:** **0** lines matching
  `WARN]|Refusing|Skipping|SEVERE` (the baseline's count is 0, so every such line is one master's own boot does not
  print); **0** stack traces naming our package; **0** `PLAYERHIT` lines.
- **R0j:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0k, THE PARSE CHECK** (booting.md step 5a), **STATED BY COUNT**: every command of the table below fed to the console
  as written there, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`, with the CONTROL row (38 console lines
  between the brackets, 40 in all). **PREDICTED, by COUNT:** 2 `[Server]` lines; **exactly 1 parse reply** after `Done`,
  the control's (`Expected double`); the 10 `rpg` rows reply as refusals of the console, **0** of them a parse error:
  5 `Players only.` (`rpg enchant clear` and the four `rpg give`) and 5 `Run this as a player.` (the four `rpg gearscore
  set` and `rpg gearscore show`: `GearScoreDevCommand`, READ).
  **THE SEAT'S M6, as approved:** if rows 12 or 13 (the storage form) reply with a parse error, **GS1 is NOT RUN**, it is
  recorded UNREAD with the two scans named above, and **the boot goes on** with M6's command. Any OTHER parse reply is an
  R0 failure.
  **New to any boot:** rows 12 and 13 (the storage form); the four summons (MW1's form with `NoAI:1b` and a new tag);
  the four placings and four kills (each a parsed form with a new tag).
- **If R0 fails, STOP. No other reading is readable.**

### THE PARSE CHECK TABLE: EVERY DISTINCT COMMAND THE GATE SENDS (37), AND HOW EACH IS CHECKED

Counted from the file: `tr -d '\r' < GATE-first-update.yml | grep -E '^\s+- cmd: ' | sed -E "s/^\s+- cmd: //;
s/^\"(.*)\"$/\1/; s/^'(.*)'$/\1/" | LC_ALL=C sort -u | wc -l` = 37 (27 vanilla, 10 `rpg`;
`GateFirstUpdateCommandTest.everyCommandTheGateSendsIsInTheParseCheckTable_verbatim` asserts the 37).

<!-- PARSE-TABLE-BEGIN -->
| # | the command (verbatim) | the console line |
|---|---|---|
| C | **CONTROL, the form that has failed before:** `kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` | `execute if entity @s run kill @e[type=minecraft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]` — **must FAIL to parse** |
| 1 | `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` | `execute if entity @s run execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0` |
| 2 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=l1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=l1,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 3 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=p1,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=p1,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 4 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=p2,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=p2,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 5 | `execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=p3,distance=..16,limit=1] ~ ~ ~ 90 0` | `execute if entity @s run execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=p3,distance=..16,limit=1] ~ ~ ~ 90 0` |
| 6 | `gamerule spawn_mobs false` | `execute if entity @s run gamerule spawn_mobs false` |
| 7 | `gamerule spawn_phantoms false` | `execute if entity @s run gamerule spawn_phantoms false` |
| 8 | `item replace entity @s armor.chest with minecraft:air` | `execute if entity @s run item replace entity @s armor.chest with minecraft:air` |
| 9 | `item replace entity @s armor.feet with minecraft:air` | `execute if entity @s run item replace entity @s armor.feet with minecraft:air` |
| 10 | `item replace entity @s armor.head with minecraft:air` | `execute if entity @s run item replace entity @s armor.head with minecraft:air` |
| 11 | `item replace entity @s armor.legs with minecraft:air` | `execute if entity @s run item replace entity @s armor.legs with minecraft:air` |
| 12 | `item replace entity @s inventory.0 from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s inventory.0 from entity @s weapon.mainhand` — **NEW TO ANY BOOT (M6)** |
| 13 | `item replace entity @s inventory.1 from entity @s weapon.mainhand` | `execute if entity @s run item replace entity @s inventory.1 from entity @s weapon.mainhand` — **NEW TO ANY BOOT (M6)** |
| 14 | `item replace entity @s weapon.mainhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.mainhand with minecraft:air` |
| 15 | `item replace entity @s weapon.offhand with minecraft:air` | `execute if entity @s run item replace entity @s weapon.offhand with minecraft:air` |
| 16 | `kill @e[tag=l1,distance=..16]` | `execute if entity @s run kill @e[tag=l1,distance=..16]` |
| 17 | `kill @e[tag=p1,distance=..16]` | `execute if entity @s run kill @e[tag=p1,distance=..16]` |
| 18 | `kill @e[tag=p2,distance=..16]` | `execute if entity @s run kill @e[tag=p2,distance=..16]` |
| 19 | `kill @e[tag=p3,distance=..16]` | `execute if entity @s run kill @e[tag=p3,distance=..16]` |
| 20 | `kill @e[tag=selftest,distance=..64]` | `execute if entity @s run kill @e[tag=selftest,distance=..64]` |
| 21 | `kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` | `execute if entity @s run kill @e[type=minecraft:zombie,distance=..64,tag=!selftest]` |
| 22 | `rpg enchant clear` | `rpg enchant clear` (a refusal of the console, never a parse error) |
| 23 | `rpg gearscore set 100` | `rpg gearscore set 100` (a refusal of the console, never a parse error) |
| 24 | `rpg gearscore set 150` | `rpg gearscore set 150` (a refusal of the console, never a parse error) |
| 25 | `rpg gearscore set 200` | `rpg gearscore set 200` (a refusal of the console, never a parse error) |
| 26 | `rpg gearscore set 300` | `rpg gearscore set 300` (a refusal of the console, never a parse error) |
| 27 | `rpg gearscore show` | `rpg gearscore show` (a refusal of the console, never a parse error) |
| 28 | `rpg give flint_staff` | `rpg give flint_staff` (a refusal of the console, never a parse error) |
| 29 | `rpg give iron_chestplate` | `rpg give iron_chestplate` (a refusal of the console, never a parse error) |
| 30 | `rpg give iron_pickaxe` | `rpg give iron_pickaxe` (a refusal of the console, never a parse error) |
| 31 | `rpg give iron_sword` | `rpg give iron_sword` (a refusal of the console, never a parse error) |
| 32 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["l1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["l1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` |
| 33 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p1","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` |
| 34 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p2","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` |
| 35 | `summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p3","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` | `execute if entity @s run summon zombie ~2 ~ ~0 {NoAI:1b,PersistenceRequired:1b,IsBaby:0b,Silent:1b,Tags:["p3","selftest"],attributes:[{id:"minecraft:max_health",base:200.0},{id:"minecraft:attack_damage",base:0.0},{id:"minecraft:movement_speed",base:0.0}],Health:200.0f}` |
| 36 | `time set 18000` | `execute if entity @s run time set 18000` |
| 37 | `weather clear` | `execute if entity @s run weather clear` |
<!-- PARSE-TABLE-END -->

## THE COORDINATE TABLE

The pad's preflighted box is `-2 -4 6 4` (dx from -2 to 6, dz from -4 to 4; the setup's `preflight`). F is his stand
after `execute align xz positioned ~0.5 ~ ~0.5 run tp @s ~ ~ ~ -90 0`, at the start of each hit row.

| what | where | inside the box and the pad interior |
|---|---|---|
| his stand, every row | F | yes |
| p1, p2, p3, l1 (one per row), placed by G1 | F + (2, 0, 0) (`~2.5 ~ ~0.5` from his block's corner) | yes |

NoAI: none of them moves under a hit's push. No reach ACTS by radius: the kills are bounded to the row's tag
(`distance=..16`) or to `selftest`. **The attack's reach is not a term** (the seat's R3): `Player#attack` skips the reach
check (gate-rows, *What the drivers skip*), so no clause binds where he or a body stands; each `AT` line and each
`PROBE … d=` is REPORTED.

## SAFETY — 0.000

Nothing aims a hit at him: no `damage @s`, no `rpg damage`, no `kill @s`
(`GateFirstUpdateCommandTest.safety_nothingAimsAtHim_oneAskLast`). Every body is NoAI, with attack damage 0.

## PART B — THE ROWS. BEN ONLINE, SURVIVAL. AUTO

**Writers (READ), for every hit row:** `SelfTestDrivers.attack` (`DRIVE attack Player#attack target=<uuid> zombie d=…
charge=… attack_damage=…`, or `DRIVE attack NO_DAMAGE_EVENT` when vanilla raised no event), then `Player#attack`; our melee
hit, `RpgListeners.onPlayerMeleeAttack`: past its claim, a hand that `Punch.damage` says punches lands the authored amount
through `PunchHits.land` and, with trace on (the setup's), logs `Punch.traced(...).line(...)`; a weapon of ours falls
through to `WeaponFire.landVanillaMelee`, whose landed hit writes `PLAYERHIT` (`PaperCombatWorld.traceHit`). `probe` writes
`PROBE tag=<t> <uuid> zombie customHP=<c>/<m> fireTicks=… dead=… d=… dy=…`; `probe_at` writes `AT tag=<t> <uuid> x=… y=…
z=…`; `probe_held` writes `HELDID slot=<n> item=<id> offhand=<id>`.

**THE ZOMBIE'S DEFENSE IS 0** (the seat's M3). Source: `GATE-summoner.md`, its readings table, row **SM12** (READ AS
PREDICTED): `probe s12a` `1000.000` → **`880.000`** (= 1000 − 6 × 20) under six `SUMMON hit … sent=20.000`, on a NoAI
vanilla `summon`ed zombie at max health 200. Every hit landed whole. It enters every drop below as
`Defense.applyDefense(sent, 0)` (`GateFirstUpdateNumbersTest.ZOMBIE_DEFENSE`).

**Each body's first `customHP` is REPORTED.** MW1 read `1000.000/1000.000` on the same body without NoAI; no executed test
gives it here, so no clause binds it. **Every drop is bound as the second read's `<c>` less the first's.** Both reads are
at night (the setup's `time set 18000`): a NoAI zombie does not burn.

### PU1 — A PUNCH WITH AN EMPTY HAND (#536). AUTO, SURVIVAL

**Staging:** clear inventory and state; `hold: empty`; his stand F, facing +x; p1 summoned at F + (2, 0, 0), placed by G1
one tick later; 40 ticks to settle. `probe: p1`, `probe_at: p1`, `aim: p1` at -1; `attack: p1` at 0; `probe: p1` at +5.
A punch reads no charge, no cooldown and no score (`Punch`'s class javadoc), so no wait is owed for either.

**Bound:**
- **PU1a:** `HELDID … item=empty`.
- **PU1b:** exactly **1** `DRIVE attack Player#attack target=<p1's uuid> zombie` line.
- **PU1c:** exactly **1** `PLAYERHIT caster=<his uuid> source=punch target=<p1's uuid> zombie element=null sent=5.000
  crit=false triggerScore=100` between that line and the row's `DONE`; **0** other `PLAYERHIT` lines in the row
  (`GateFirstUpdateNumbersTest.pu1_pu2_thePunchIs5_itsLine_andItLandsAs5ThroughTheZombiesDefense`, executed on the shipped
  `world_damage.yml` and core's `Punch.traced`).
- **PU1d:** p1's `customHP` at +5 is its `customHP` at -1 **less 5.000** (the same test: `Defense.applyDefense(5.0, 0)` =
  5.0); its `<m>` unchanged.
- **VOID if** the first `PROBE tag=p1` reads `untracked` or `none within` (protects PU1d's drop: no figure to subtract
  from).
- **Reported, not bound:** the first `customHP`; `DRIVE attack`'s `d=`, `charge=` and `attack_damage=`; the `AT` line.
- **What it reads if the rule is deleted:** with no punch (master's `008c1b26`), an empty hand lands nothing of ours: no
  `PLAYERHIT` and no drop. PU1c and PU1d both read otherwise.

### PU2 — A PUNCH WITH A TOOL OF OURS (an iron pickaxe, #536). AUTO, SURVIVAL

**Staging:** as PU1, with `rpg give iron_pickaxe` and `hold: iron_pickaxe` (the driver resolves a tool id) in place of
`hold: empty`; p2.

**Bound:** **PU2a:** `HELDID … item=iron_pickaxe` (`itemId`: a tool is named by its material, READ). **PU2b, PU2c,
PU2d:** as PU1b to PU1d, on p2's uuid (the same executed test, for `Punch.Held.Tool("iron_pickaxe")`). **VOID** as PU1's.
**What it reads if the rule is deleted:** as PU1's.

### PU3 — A STAFF IS NOT A PUNCH (#536). AUTO, SURVIVAL

**Staging:** as PU1, with `rpg give flint_staff` and `hold: flint_staff`; p3.

**Bound (only these two, the seat's M4.3):**
- **PU3a:** **0** `PLAYERHIT` lines in the row between its `DRIVE attack` line and its `DONE`.
- **PU3b:** p3's `customHP` at +5 is **EQUAL** to its `customHP` at -1
  (`GateFirstUpdateNumbersTest.pu3_theShippedFlintStaffIsNoPunch_andHasNoMeleeTrigger`, executed on the shipped
  `flint_staff`: no melee trigger, `Punch.Outcome.NOTHING`).
- **VOID if** the first `PROBE tag=p3` reads `untracked` or `none within` (protects PU3b).

**NOT A CLAUSE: whether vanilla raises the damage event for a staff. READ:** `WeaponItems.mint` gives a weapon with no
vanilla melee trigger the attack-damage modifier `VANILLA_MELEE_SUPPRESSION` (−1.0), so its total is 0, and vanilla skips
its attack path when attack damage is 0 (the same method's javadoc, Finding 1). **So the expected driver lines are
`DRIVE attack … attack_damage=0.000` and `DRIVE attack NO_DAMAGE_EVENT`** (the form GATE-summoner SM3D read for the
whistle). Reported, not bound.

**What it reads if the rule is deleted:** with `Punch.decide` treating a staff as a punch, PU3 reads THE SAME, because no
damage event reaches the decision (READ above). **PU3 witnesses the end-to-end outcome, that a staff swung at a mob still
deals nothing after #536; the decision itself is held by `PunchTest.aStaffAndABowOfOursAreNotAPunch` (UNREAD HERE).**

### LV1 — A SWORD'S HIT CARRIES NO LEVEL TERM (#536 V1). AUTO, SURVIVAL

**HIS LEVEL IS 50, AS READ:** his dev profile's `lifetimeXp` is 712580 (C6), and `PlayerLevel.levelFor(712580)` = **50**
(`GateFirstUpdateNumbersTest.lv1_hisLevelIs50_andItsBonusHasNoWeaponDamageTerm`, executed; the profile's own `level` field
reads 1 and is not what the game reads). **The row does not stage his level** (the gate-rows rule asks a damage row to
stage it): at 50 the row tells the two builds apart, and at 1 it could not. **The old build would send 72:** 23 plus a
level term of +1 for each of his 49 level-ups (the term V1 removed; MW1 read `sent=72.000` at charge 1.000 on
`4655422b`).

**Staging:** clear inventory and state; `accessory: clear` (the seat's M4.2; the run restores his slots); `rpg give
iron_sword`, `hold: iron_sword`, `rpg enchant clear`, `rpg gearscore set 100`; his stand F; l1 as PU1's body; 40 ticks to
settle (his charge is full: the Iron Sword's 12.5-tick charge is inside it, and `clear_state` cleared every cooldown).

**THE SUM** (gate-rows, *A DAMAGE PREDICTION NAMES EVERY TERM*): `sent = hitBase x chargeScale x critMultiplier`, `hitBase =
(23 x 100/100) x 1.0 + 0 + 0`: the shipped `attack_damage` 23; score 100, staged; enchantMultiplier 1.0, every enchant
cleared; classDamageBonus 0, his accessories cleared; **no level term**; chargeScale 1.0 (full); critMultiplier `Crit.NO_CRIT`
or, on a crit, `1 + Crit.BASE_DAMAGE` = 2.0. His crit chance is `Crit.BASE_CHANCE` 0.15 + his level's 0.05 = 0.20, so a
crit is the second allowed reading, about one run in five.

**Bound:**
- **LV1a:** `HELDID … item=iron_sword`.
- **LV1b:** exactly **1** `DRIVE attack Player#attack target=<l1's uuid> zombie` line, with `attack_damage` above 0.
- **LV1c, TWO ALLOWED READINGS (M5):** exactly **1** `PLAYERHIT caster=<his uuid> source=iron_sword/left_click
  target=<l1's uuid> zombie element=kinetic` line between that line and the row's `DONE`, reading **`sent=23.000
  crit=false`** or **`sent=46.000 crit=true`**, with `triggerScore=100`
  (`GateFirstUpdateNumbersTest.lv1_theSwordSends23_or46OnACrit_byTheCritRulesOwnCode`, executed by `HitDamage` and
  `Crit.multiplier` on the shipped sword). **Any other amount is a failed clause for the seat to rule.**
- **LV1d:** l1's `customHP` at +5 is its `customHP` at -1 **less LV1c's `sent`** (the same test, through
  `Defense.applyDefense(sent, 0)`).
- **VOID if** the first `PROBE tag=l1` reads `untracked` or `none within` (protects LV1d).
- **Reported, not bound:** `STAGE accessory …`; the `REPLY` lines of `rpg enchant clear` and `rpg gearscore set 100`;
  `DRIVE attack`'s `charge=`; the first `customHP`.
- **What it reads if the rule is deleted:** with the level term back, `sent=72.000` (or `144.000` on a crit). LV1c reads
  otherwise. `LevelBonusTest.aLevelCarriesNoWeaponDamageTerm` holds the rule in core.

### GS1 — THE BEST FIVE, CARRIED (#535). AUTO, SURVIVAL

**Writers (READ):** `rpg gearscore show` (`GearScoreDevCommand.show`) sends three lines, each a `REPLY` line here
(`ReplyReader`): `Held: <score>` (or `Held: no stamp (reads 100)`), `Seats: [h, c, l, b, w]  (helmet, chestplate,
leggings, boots, weapon: the best of each, worn or carried)`, and `Gear Score: <n>  over 5 seats`. The seats and the
number are `GearScoreItems.seatsOf` and `averageOf`: one walk over `getStorageContents()` (the hotbar and the 27 storage
slots), `getArmorContents()` and the off hand. `probe_inventory` writes `INVENTORY <id> slots=[<slot>x<n>, …]`;
`probe_items` writes `ITEMS material=<m> count=<n> gear=<n> slots=[<slot>:<n>, …] nexus=<n>`; `probe_armor` writes one
`ARMOR slot=<HEAD|CHEST|LEGS|FEET> item=<id> …` each.

**Staging (the seat's M7):** clear inventory (every storage slot but the Nexus's: his Nexus carries no gear tag) and
state; his four armour slots and his off hand emptied by `item replace … with minecraft:air` (the forms in use; the run
restores them). An Iron Sword given to an empty hotbar slot, stamped 300, copied to `inventory.0` (slot 9) and the hand
emptied; an Iron Chestplate given the same way, stamped 200, copied to `inventory.1` (slot 10) and the hand emptied. Then
the four probes, then `rpg gearscore show`. Then a second Iron Sword given to the empty hand, stamped 150, and `rpg
gearscore show` again. **No two staged scores are equal** (300, 200, 150), and the number 100 is none of them.

**Bound, before the first number (M7):**
- **GS1a:** `INVENTORY iron_sword slots=[9x1]`; `ITEMS material=iron_chestplate count=1 gear=1 slots=[10:1] nexus=0`;
  four `ARMOR slot=… item=empty` lines (HEAD, CHEST, LEGS, FEET); `HELDID … item=empty offhand=empty`.

**Bound, the number:**
- **GS1b:** after the first `rpg gearscore show`: `REPLY "Seats: [0, 200, 0, 0, 300]  (helmet, chestplate, leggings,
  boots, weapon: the best of each, worn or carried)"` and `REPLY "Gear Score: 100  over 5 seats"`, read by their plain
  text (`GateFirstUpdateNumbersTest.gs1_theSeatsAre0_200_0_0_300_andTheNumber100_andThe150MovesNothing`, executed by core's
  `bestFive` and `averageOf`).
- **GS1c:** after the 150: `HELDID … item=iron_sword`; `INVENTORY iron_sword` lists **two** entries, `9x1` and the held
  slot's; then after the second `rpg gearscore show`: `REPLY "Held: 150"`, and the same two lines as GS1b, **`Seats: [0,
  200, 0, 0, 300]` and `Gear Score: 100  over 5 seats`** (the same test).
- **Reported, not bound:** the three `Set Gear Score: …` replies; the first show's `Held:` line (his hand is empty); each
  reply's colours.
- **What it reads if the rule is deleted:** with master's walk (the hotbar and off hand as a hand pool, the worn armour in
  place, over six), the pieces in slots 9 and 10 count nothing: the first number reads 0 and the second reads the held
  150's share. The executed controls: only the held 150 seen gives 30; the 150 in the weapon seat gives 70.

### ASK1 — THE ONE ASK, BEN'S OWN EYES (#530). AFTER THE ROWS

**The step:** `ask: "1 3600 words <the brief's words>"`: the question in gold in his chat, ending `Answer in your own words
in chat. You have 180 seconds.` (`SelfTestAsk.prompt`), its window the one a hover needs (`SelfTestAsk.DO_FIRST_TICKS`).
**Its own row**, so that it runs when GS1 is NOT RUN.

**Predicted:** `ASK 1 question="Open the build menu and hover the Vigor, Keen and Ward fragment icons. Are the dye lines
('Power', 'Can Dye Sheep') gone from them? Answer: gone, or still there." answer="<his words>" ticks=<n>`. **His answer
is the reading:** "gone" reads as #530 predicts; anything else, or `NOT STATED`, is for the seat.

## SEAT PLACEHOLDERS AND CC'S CALLS IN THIS GATE

- **CC'S CALL:** PART A is the dev boot's stretch with nobody online, before "R0 PASSED", and PART B is the same boot
  after it (the brief's "one start"). The alternative: a separate start for PART A.
- **CC'S CALL:** the ask is in `words` mode, because its answer is "gone" or "still there", not yes or no. The
  alternative: `yesno`, which appends "Answer yes or no in chat." to a question that does not take one.
- **CC'S CALL:** ASK1 is a row of its own after GS1, so M6's command still reaches it. The alternative: the ask as GS1's
  last step, lost with GS1.
- **CC'S CALL:** A4's baseline is the boot log of `4655422b` (C5), because no dev boot of `008c1b26` exists and the two
  carry the same main sources. The alternative: a boot of `008c1b26` before this one.
- **CC'S CALL:** R0d's instrument is two `unzip -p` hash pairs, with no script (the brief adds no other gate file). The
  alternative: a `.ps1` script as GATE-playtest's R0d.
- **CC'S CALL:** GS1 binds `Held: 150` in its second show, the witness that the 150 is the one in his hand. The
  alternative: report it.
- **CC'S CALL:** `ScenarioLint`'s SELF_STAGED reports PU1 ("presses without holding a weapon in the row"): the rule
  excludes `hold: empty` by name, written before any press was meant to be empty-handed. PU1's empty hand is the condition
  under test, staged in the row by `hold: empty`, so `GateFirstUpdateCommandTest` pins that ONE finding exactly; any
  other is red. The lint is read only by tests; nothing on the server reads it. The alternatives: give a sword, hold it,
  then empty the hand with `item replace … weapon.mainhand with minecraft:air`, which satisfies the rule's letter and
  not its reason; or teach the rule a punch, which is main code and not this PR's.

## THE BOOT'S READINGS

*(Empty. The gate is NOT RUN.)*

**Booted 2026-12-12 on `aa370c79` (tree `c4c3cad0`), by the seat's BOOT APPROVAL of 2026-12-12 and its RULING RN1. The
line above, "(Empty. The gate is NOT RUN.)", is kept as it was written: nothing above this note was edited.**

### STEP 0, READ BEFORE THE BOOT

- **Z1, the chestplate is in his main hand when `rpg gearscore set 200` runs.** READ: `hold: empty`
  (`SelfTestDrivers.java:1045`, `:1054`) selects the LOWEST empty hotbar slot, k, so every hotbar slot before k is full.
  `rpg give` mints, stamps, then calls `player.getInventory().addItem(item)` (`RpgCommand.java:1895`, after the full-inventory
  refusal at `:1868`). Paper 26.3's `CraftInventory.addItem` (javap, `run/versions/26.3/paper-26.3.jar`) calls
  `firstPartial`, then `firstEmpty`, which walks `getStorageContents()` from index 0 and returns the first null;
  `CraftInventoryPlayer` overrides neither. A minted chestplate stacks to 1, so there is no partial stack, and the first
  empty slot is k: the held one. **Read at the boot:** `HELDID slot=0 item=iron_chestplate offhand=empty` before `Set Gear
  Score: 200`.
- **Z2, the second sword.** READ: the same give lands it in the held hotbar slot (the sword in slot 9 is a full stack of
  1). `hold: iron_sword` searches the hotbar 0 to 8 first (`SelfTestDrivers.java:1054`) and reaches slots 9 to 35 only
  when the hotbar has none (`:1055` to `:1080`), so it selects the new sword and moves nothing out of slot 9. **Read at the
  boot:** `DRIVE hold … 0->0 item=iron_sword`, no `STAGE moved` line, then `INVENTORY iron_sword slots=[0x1, 9x1]`.

### STEP 1 AND THE CHECKLIST (C1 TO C13)

- **C1:** the seat's BOOT APPROVAL (2026-12-12). Ben's "ready", typed after CC asked for it at the end of the checklist
  message (an earlier "ready" came before the ask and was not used).
- **C2:** `git ls-remote --heads origin`, before the ask and again before "BOOTING NOW": all eleven heads equal the
  approval's (`master 008c1b26`, #529 `5ed6c070` … #537 `94b70918`, `gate/first-update aa370c79`). CI on each head by its
  commit, push and pull_request both `success`; on `aa370c79`: push #48963991167, pull_request #48963995643. `git status
  --porcelain` printed nothing; `git rev-parse HEAD` `aa370c79908a0b2398ffb592215c72113b833720`.
- **C3:** `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed text fixture still
  flagged; the sweep is not blind`; `swept 2612 files … 124 LF, 2488 CRLF, 0 MIXED`; `CLEAN -- no file in the sweep is
  mixed.`
- **C4:** `java.exe` 0; `tail` 0.
- **C5, A4's BASELINE:** `run/logs/latest.log` copied, 33436 bytes both; first line `[20:47:08]`; `[20:47:14] … [Rpg] Build:
  4655422b` **as predicted**. `WARN]|Refusing|Skipping|SEVERE`: **0**. Control: `INFO]` 254.
- **C6:** backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-12-pre-first-update` (absent before): `world` 196
  files / 196 copied; `Rpg` 262 / 262. His profile: 390 bytes, SHA-256
  `fe0e7f79b58b5f6e274effe2a28c21cb3f5f2afac1ec3215d2ab31fc2116b816`, `lastSeenEpochMillis` 1797040322155 (2026-12-11
  20:52:02.155), modified 2026-12-11 20:52:02, **`lifetimeXp` 712580 as predicted** (so LV1's level stays 50). His `.dat`
  `run/world/players/data/b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.dat`: 5402 bytes, modified 2026-12-11 20:52:02.
- **C7, before** (NbtIo on copies, run from the scratchpad; the log stayed 33436 bytes): `difficulty_settings={difficulty:
  "normal",hardcore:0b,locked:0b}`; overworld clock `total_ticks:25000L`; weather `raining:0b thundering:0b`
  (`clear_weather_time:0`).
- **C8:** `run/plugins/Rpg/config.yml` line 12: `  dev-pack-on-join: true`. `run/rpgfight`: absent.
- **C9:** "BOOTING NOW" sent in its own message with "Ben: do NOT log in until I tell you R0 passed.", in a turn with no
  boot command; the boot was sent in the next turn, after Ben's "ok".
- **C10:** `tail -n +1 -f <feed> | ./scripts/dev-server.sh --refresh-content`. Start mark (the feed file) 06:09:18.007;
  deployed jar (`run/plugins/rpg-0.1.0-SNAPSHOT.jar`, listed by `ls`) 06:11:32.862, NEWER than the mark; `latest.log`'s
  first line `[06:11:34] [ServerMain/INFO]: [bootstrap] Running Java 26 …`, after the jar. `Done (8.526s)!` at 06:11:41 in
  that log.
- **C11:** PART A read with 0 players online. R0e read DIFFERENT (below): CC stopped, told Ben not to log in, and the seat
  ruled RN1. **"R0 PASSED" sent in its own message at 06:29:43**, the log then holding 0 `joined the game` lines (101
  lines, its last `[06:11:54] … PARSECHECK END`). **His first `joined the game`: 06:30:31**, after it.
- **C12:** he typed `/rpg selftest first-update` once (`SELFTEST RUN START first-update rows=6 selftest=aa370c79` at
  06:31:01), answered the ask, then `/stop` (`Stopping server` 06:31:34).
- **C13:** clean stop: `Stopping server`, `[Rpg] Disabling Rpg v0.1.0-SNAPSHOT`, `Saving players`, `Saving worlds`, the
  Moonrise pools' termination lines; `java.exe` 0. CC's own log watcher (a `tail -F` under a Monitor) was stopped and
  named first; **the count then read 2, not 1**: the watcher's `tail` had not yet exited, so the count could not separate
  it from the feeder. Both were then killed: **`tail` 0**. Whole log: 65425 bytes, **0** `WARN]|Refusing|Skipping|SEVERE`,
  **0** exceptions, 1 `joined the game`.
  **After, against the backup:** his profile 390 bytes, SHA-256
  `19021c245f0af1796abe740103ab99b601641c30f098c6622cf8a67f01e0be20`; **the one field that moved is
  `lastSeenEpochMillis`**, 1797040322155 → 1797075094670 (2026-12-12 06:31:34.670, the time of his `/stop`). His `.dat`
  5402 → 4856 bytes, modified 06:31:34.698 (rewritten on leave; not decoded). `Rpg` 262 → 307 files: 21 new in
  `content/abilities` and 24 in `content/builds` (#531's 21 placeholders and 24 cells), 9 content files changed (the
  stack's `--refresh-content`), 0 removed, and under `players` only his profile. `world` 196 files. **The world after**
  (NbtIo on copies): `difficulty:"normal"`; overworld `total_ticks:25000L`, unchanged; `raining:0b thundering:0b`, with
  the weather timers moved (`clear_weather_time:50391 rain_time:1 thunder_time:1`: the run's `weather clear` and its
  restore). The run's own line: `SELFTEST RUN RESTORED xp=712580 cell=mage/fire gamemode=SURVIVAL … time=1000
  weather=clear … difficulty=NORMAL health=350.000 …`; `SELFTEST RUN HEALTH saved=350.000 customHP=350.000/350.000
  wrote=none`.

### PART A — R0, NOBODY ONLINE

- **R0a: SAME.** `This server is running Paper version 26.3-273-main@f9a9898 (2026-12-01T09:41:35Z) (Implementing API
  version 26.3.build.273-stable)`.
- **R0b: SAME.** `[packetevents] Loading server plugin packetevents v2.14.0`.
- **R0c: SAME.** `[06:11:40] … [Rpg] Build: aa370c79`; tree `c4c3cad0aac0a09386207ecb2ca113ae45331bf6`; not `-dirty`.
- **R0d: SAME, both pairs.** `PunchHits.class`: jar `0aabecf83a5eb13354f35d7ac06767993337a03d01d24b14b511a238f1f21af9` =
  `paper/target/classes` the same. `selftest/GATE-first-update.yml`: jar
  `cf4f846d2375f9337531b52b1568ed0bc1788a28dde5a19c4782cde482451043` = the checked-out file = the `aa370c79` blob.
- **R0e = A2, the main Loaded line: SAME.** `Loaded 34 abilities, 67 visuals, 5 statuses, 7 elements, 43 enchants, 28
  pools, 8 fragments, 7 aspects, 32 weapons, 1 shields, 32 armor, 29 tools, 10 accessories, 7 mobs, 1 mob elements, 10
  recipes, 1 ores, 4 vein sizes`, equal to the test's dev-on line.
- **R0e, the other seven lines: six SAME, one DIFFERENT.** The summons, the ammo, the enchant candidates, the fight, the
  world damage and the smithing lines equal `LiveLoadedLinesTest.LIVE_LINES`. **The loot line is DIFFERENT:**
  - read: `Loaded loot 'cascade': default exotic 1.00% (truly 1.000%), legendary 3.00% (truly 2.970%), epic 8.00% (truly
    7.682%), rare 12.00% (truly 10.602%), uncommon 20.00% (truly 15.549%), common 40.00% (truly 24.879%), nothing truly
    37.318%; 1 sources [dev_example_not_a_drop]`
  - predicted (the test's): `…, nothing truly 37.318%; 0 sources []`

  > **NOTE RN1 (the seat, 2026-12-12).** A WRONG PREDICTION WHERE THE GAME WAS RIGHT (gate-rows, the failed-clause
  > rule's third way), CLOSED BY THIS NOTE. Its sources, READ by the seat on `aa370c79`: `content/loot/cascade.yml` 52
  > to 58, a `dev_sources:` block holding `dev_example_not_a_drop`; `paper/content/LootLoader.java` 42 and 118,
  > `dev_sources:` loads on a dev server only; `docs/gates/GATE-mage-guaranteed.md` 214, an earlier dev boot's line, `1
  > sources [dev_example_not_a_drop]`; `git diff --stat origin/master origin/gate/first-update --
  > paper/src/main/resources/content/loot` prints nothing. And CC's: the `4655422b` baseline boot (C5) prints the same
  > line. The prediction took `LiveLoadedLinesTest`'s dev-off line for a dev boot; the main Loaded line was rightly
  > taken from its dev-on output, this one was not.

  **Reported, not bound:** `Custom recipes:`, `Mint-on-craft:`, `Convert-on-arrival:`, `Catalogue:`.
- **A3: SAME.** One `[06:11:41] … [Rpg] Loaded punch: 5.00 of our damage, flat, on a mob hit with no weapon of ours in
  hand`; **0** `Refusing the punch`.
- **R0f: SAME.** `[Rpg] Selftest: dev server, 832 scenarios across 96 gates [melee-cell, level, …`.
- **R0g: SAME.** `[Rpg] PACK file=pack/rpg-pack.zip sha1=a4d838ebdb29f0891f7148d9a87bac192154e96c bytes=19822`; `[Rpg]
  PACK server=none required=false hash=absent`; **0** PACK warnings.
- **R0h: SAME.** **0** `CONTENT ` lines; no `plugins/Rpg/content/.shipped`.
- **R0i = A4: SAME.** Before his join: **0** `WARN]|Refusing|Skipping|SEVERE` (the baseline's 0), **0** exceptions, **0**
  `PLAYERHIT`. Control: `INFO]` 98.
- **R0j: SAME.** `FIGHTWORLD sweep path=C:\Users\Neb91\IdeaProjects\minecraft-rpg-scaffold\run\world\dimensions\rpgfight
  folders=0`; no `deleting`, no `orphan`.
- **R0k: SAME, by count.** 40 lines fed at 06:11:53. **2** `[Server]` lines (`PARSECHECK BEGIN`, `PARSECHECK END`, both
  `[06:11:54]`). **Exactly 1** parse reply: `Expected double` / `...ft:item,x=~-1,y=~-1,z=~-2,dx=5,dy=3,dz=4]<--[HERE]`,
  the control's. **5** `Players only.` and **5** `Run this as a player.` **The storage form (rows 12 and 13) parsed: GS1
  RAN (M6).** **Reported:** as on GATE-playtest's boot, the replies are logged BEFORE the two `say` lines, all in the
  same second.

### PART B — THE ROWS, BEN ONLINE, SURVIVAL. `**AUTO PASS** (selftest aa370c79)` where every clause is SAME

**PU1 — `**AUTO PASS** (selftest aa370c79)`.**
- **PU1a: SAME.** `HELDID slot=0 item=empty offhand=empty`.
- **PU1b: SAME.** One `DRIVE attack Player#attack target=e8bf8dfc-dac1-4167-bd27-2e423ffd27c8 zombie d=2.000 charge=1.000
  attack_damage=1.000`.
- **PU1c: SAME.** One `PLAYERHIT caster=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 source=punch
  target=e8bf8dfc-dac1-4167-bd27-2e423ffd27c8 zombie element=null sent=5.000 crit=false triggerScore=100`; 0 other
  PLAYERHIT in the row.
- **PU1d: SAME.** `customHP=1000.000/1000.000` → `customHP=995.000/1000.000`: less 5.000; max unchanged.
- **Reported:** first `customHP` 1000.000/1000.000 (`MOBSEED … gs=100 source=rolled max=1000`); `AT tag=p1 … x=106.500
  y=201.000 z=-3.500`; `d=2.000`; `attack_damage=1.000` (vanilla's empty hand).

**PU2 — `**AUTO PASS** (selftest aa370c79)`.**
- **PU2a: SAME.** `HELDID slot=0 item=iron_pickaxe offhand=empty`.
- **PU2b: SAME.** One `DRIVE attack Player#attack target=c5df5fb7-978b-4f20-844c-41995797709a zombie d=2.000 charge=1.000
  attack_damage=4.000`.
- **PU2c: SAME.** One `PLAYERHIT caster=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 source=punch
  target=c5df5fb7-978b-4f20-844c-41995797709a zombie element=null sent=5.000 crit=false triggerScore=100`.
- **PU2d: SAME.** `1000.000/1000.000` → `995.000/1000.000`.
- **Reported:** `Given Iron Pickaxe`; `CATALOGUE DISCOVERED … id=iron_pickaxe … total=13`; `attack_damage=4.000`.

**PU3 — `**AUTO PASS** (selftest aa370c79)`.**
- **PU3a: SAME.** **0** PLAYERHIT between `DRIVE attack Player#attack target=fee564b4-d655-4c16-9768-db029d852148 zombie
  d=2.000 charge=1.000 attack_damage=0.000` and `PU3 DONE`.
- **PU3b: SAME.** `1000.000/1000.000` → `1000.000/1000.000`.
- **Reported, as the gate READ (not a clause):** `DRIVE attack NO_DAMAGE_EVENT attack_damage=0.000: Player.attack raises
  no damage event with no attack damage; hold a melee weapon`. `HELDID slot=0 item=flint_staff offhand=empty`. Also
  reported: the row's opening `DROPS cleared=1 pad [rotten_flesh x1]` (PU2's zombie's drop), and seventeen `MOBREMOVE`
  lines for other uuids at 06:31:11, between the placing and the first probe (no PLAYERHIT among them).

**LV1 — `**AUTO PASS** (selftest aa370c79)`. THE READING IS `sent=23.000 crit=false`.**
- **LV1a: SAME.** `HELDID slot=0 item=iron_sword offhand=empty`.
- **LV1b: SAME.** One `DRIVE attack Player#attack target=df3aba64-7fa2-4e84-b390-6fd0ede94c01 zombie d=2.000 charge=1.000
  attack_damage=23.000`.
- **LV1c: SAME, the first allowed reading.** One `PLAYERHIT caster=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5
  source=iron_sword/left_click target=df3aba64-7fa2-4e84-b390-6fd0ede94c01 zombie element=kinetic sent=23.000 crit=false
  triggerScore=100`. His level 50 (C6); the old build would have sent 72.
- **LV1d: SAME.** `1000.000/1000.000` → `977.000/1000.000`: less 23.000.
- **Reported:** `STAGE accessory clear cleared=0` (his slots were already empty: `SELFTEST RUN CAPTURED …
  accessories=[-,-,-,-]`); `Enchant data cleared -- both keys removed.`; `Set Gear Score: 100`; `charge=1.000`.

**GS1 — `**AUTO PASS** (selftest aa370c79)`. RAN.**
- **GS1a: SAME, before the first number.** `INVENTORY iron_sword slots=[9x1]`; `ITEMS material=iron_chestplate count=1
  gear=1 slots=[10:1] nexus=0`; `ARMOR slot=HEAD item=empty …`, `CHEST`, `LEGS`, `FEET` each `item=empty`; `HELDID slot=0
  item=empty offhand=empty`.
- **GS1b: SAME.** `REPLY "Seats: [0, 200, 0, 0, 300]  (helmet, chestplate, leggings, boots, weapon: the best of each,
  worn or carried)" [aqua, white, dark_gray]`; `REPLY "Gear Score: 100  over 5 seats" [aqua, white, dark_gray]`.
- **GS1c: SAME.** `HELDID slot=0 item=iron_sword offhand=empty`; `INVENTORY iron_sword slots=[0x1, 9x1]`; then `REPLY
  "Held: 150"`, `REPLY "Seats: [0, 200, 0, 0, 300]  (…)"`, `REPLY "Gear Score: 100  over 5 seats"`.
- **Reported:** `Set Gear Score: 300`, `200`, `150`; the first show's `Held: no stamp (reads 100)`. **Not predicted, not
  bound:** each show sends a FOURTH line, `REPLY "Next drop rolls in: 100..115  (band spread 10, skew 5 -- RULED:
  average-5 to average+15, clamped)"`; the gate's writers named three.

### ASK1 — BEN'S OWN EYES

`[06:31:32] … SELFTEST first-update ASK1 ASK 1 question="Open the build menu and hover the Vigor, Keen and Ward fragment
icons. Are the dye lines ('Power', 'Can Dye Sheep') gone from them? Answer: gone, or still there." answer="gone"
ticks=253`

**His answer, word for word: `gone`.** As #530 predicts.

**Status (appended 2026-12-12): BOOTED on `aa370c79`. PART A and PART B READ, above. Every clause SAME but R0e's loot
line, DIFFERENT and closed by NOTE RN1. GS1 RAN. The seat rules every clause.**

## NOTES AFTER THE MERGE OF #529 TO #538

*Appended 2026-12-12, on the seat's notes brief of that day. Nothing above the status line is edited.*

### A. THE SEAT'S RULING ON THE GATE (2026-12-12)

**GATE-first-update: PASSED on `aa370c79` (readings `ba1fc0be`).** Every clause SAME; R0e's loot line closed by NOTE
RN1. GS1 RAN. LV1 read `sent=23.000 crit=false`. ASK1's answer: `gone`.

### B. THE MERGE'S RECORD, AS THE SEAT READ IT FROM ORIGIN AFTER THE MERGE

Ben's words: **"good to merge"**. Ten squashes on `008c1b26`, bottom first, each a single-parent commit whose tree
equals its PR's original head's tree:

| PR | squash | tree |
|---|---|---|
| #529 | `f033e822` | `97376355` |
| #530 | `09a7d6ff` | `335b4f83` |
| #531 | `566c83d1` | `610c3725` |
| #532 | `94acd8d3` | `6cbb5896` |
| #533 | `68974e9e` | `017f7656` |
| #534 | `f560729b` | `34345fc7` |
| #535 | `68c39f66` | `2ec61df0` |
| #536 | `009698cd` | `1ea1e7b8` |
| #537 | `74bb5835` | `05480a55` |
| #538 | `9e1b9125` | `176d11a7` |

`master`'s tree `176d11a7c47b56df0484aa24a5a4ca70ca1cc73d` equals `gate/first-update`'s at `ba1fc0be`.

**The seat's standing ruling 3 (a fault in the merger's own helper script) was used once, on #531's CI wait.** #538's
squash body records it, under *Defects found*, in these words:

> In this merge, CC's own CI-wait helper read an API timeout as a run state and printed a STOP at #531; fixed and the
> whole step re-run under the seat's ruling 3, origin unchanged.

**The live bundle was built on `9e1b9125`** (CC's report of 2026-12-12): plugin jar SHA-256
`7746d2dddf29b51f7dad9171816219b0058912b9cf5f2d63a5fe3e4d08c86c6c`; pack sha1
`a4d838ebdb29f0891f7148d9a87bac192154e96c`, 19822 bytes, unchanged.

### C. OPEN FOR BEN, OR OWED (recorded, not acted on)

- **SEAT PLACEHOLDERS 2026-12-12, OPEN FOR BEN:** "Passive" on the tomes; every accessory footer but the tome's; Blink's
  "Cooldown | Charges" line; the bite's growl, its volume and its pitch.
- **Told to Ben, neither answered:** the Lapis Crystal's orb rose with the beam (10.2 / 17 / 23.8); shields left the
  player's gear score.
- **30 flair lines remain:** 1 Ben's, 10 seat placeholders, 19 unmarked. They change only on Ben's exact words.
- The Nexus sheet's Gear Score line is dark gray and aqua; the sidebar and the item line are gray and aqua.
- **OWED:** `GearScoreBand`'s simulated climb (its javadoc's median of 182 scored drops) is STALE, and the simulation is
  not in the repo.
- **OWED:** `ScenarioLint`'s SELF_STAGED rule does not know a punch; PU1's finding is pinned in its gate test.
- `rpg gearscore show` sends a fourth line the gate did not name. Seventeen `MOBREMOVE` lines in PU3: what removed those
  mobs is UNREAD.
- Frozen gate rows that predicted a level's damage (`GATE-level.md` WD1, WD2; `GATE-selftest.md` ST1) and
  `GATE-parties.md` SB2's 16 now read otherwise if re-run. Listed, not edited.
- **Unread by any boot:** the quiet cooldown's chat, the tooltips and tomes on a client, the sidebar's colours, the
  growl, the pickers for the 24 new pairs. Each is on Ben's `docs/PLAYTEST.md` list.
- Whether Ben's live server now runs `9e1b9125` is not known to the seat: he updates it himself.
