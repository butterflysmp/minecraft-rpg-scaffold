# GATE — THE CATALOGUE, 2: J1R, HIS JOIN'S CATCH-UP RE-READ (2026-12-03)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** One reading,
**J1R**, re-running GATE-catalogue's J1, which the seat ruled a behaviour failure (a `NullPointerException` in the join's
catch-up; *WHAT IT FOUND* 1 there, and its correction). The code: #417 `fix/catalogue-catchup` (F1, the fix), #418
`feat/catalogue-rarity-dye` (F3, Ben's change of 2026-12-03), and this branch, `feat/catalogue-gate-2` (#419: this document
and its R0b script), on #416 `616d477c`. **Every prediction below was written before any boot.** No boot without the
seat's approval from origin and Ben's own "ready". **The stack #411-#419 does not merge until J1R reads.**

**THE TIERS (gate-tiers.md):** #417 LIGHT, #418 LIGHT (held by unit tests: no row), #419 LIGHT (a document). J1R exists
because a running server alone can show the catch-up against a real inventory: no unit test can build one
(`CatalogueCatchUpTest`'s note).

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT.** **GAME MODE: SURVIVAL** (his, as the last run
restored it: `RESTORED … gamemode=SURVIVAL`). **No pad, no rows, no scenario, no ask. SAFETY: nothing** (no mob, no damage,
no command sent by the gate).

## WHAT BEN TYPES

**Nothing, to start.** He logs in after "R0 PASSED". CC reads his join and tells him "I have it". Then he may type
`/catalogue` to look at F3 (each `???` dyed by its rarity, its lore naming its rarity and type), and then `/stop`.
**He types no `/gamemode`** (on the last boot it re-sent his inventory, which is how the slot-change path found the nine).

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master and #411 to #419, each equal to what the seat diffed; CI green on
   each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing; `git rev-parse HEAD` equals
   `feat/catalogue-gate-2`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** `java.exe` count 0.
4. **The backup**, to a NEW folder `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-03-pre-catalogue-2`: `run\world`
   and `run\plugins\Rpg`, with their file and copy counts; his `.dat`'s bytes and hash, and **its inventory and equipment
   read by the server jar's own `NbtIo`** (from a copy in the scratchpad, the reader run from the scratchpad); his
   accessory and vault files' `entries`. **PREDICTED, from the files as they stood after the last boot's `/stop`** (read
   2026-12-03, `.dat` SHA-256 `6903B6F2ADF934D1…`): **nine of our gear items in his storage slots, each a different id,
   each listed**, in slot order: slot 9 `bone_whistle`, 11 `flint_staff`, 12 `blink_tome`, 13 `blast_fungus`, 14
   `healing_tome`, 15 `clump_of_gold`, 17 `revenant_repeater`, 18 `iron_chestplate`, 19 `mini_golem_seeds` (and an echo
   shard, a nether star and two cooked beef, which carry no gear id); **no `equipment` compound** (nothing worn, nothing in
   the off hand); his accessory file `entries: []`; his vault file `entries: []`. **If the backup taken at the boot shows
   anything else, the counts below follow THAT backup and are written into this gate BEFORE the seat's approval, never
   after.**
5. **THE STAGE, after the backup:** his discoveries file `run\plugins\Rpg\discoveries\b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`
   **MOVED** (not copied) into the backup folder as `staged\b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`, its bytes and hash
   recorded. **Its nine ids, as the last boot's `/stop` left it (283 bytes, SHA-256 `F6C53545A4C4EFDF…`):** `blast_fungus`,
   `blink_tome`, `bone_whistle`, `clump_of_gold`, `flint_staff`, `healing_tome`, `iron_chestplate`, `mini_golem_seeds`,
   `revenant_repeater`. **Then `run\plugins\Rpg\discoveries\<his uuid>.json` reads ABSENT**, so his discoveries load empty
   and the catch-up has nine items to find.
6. The world's saved difficulty, time and weather; config `dev-pack-on-join: true`; no `run\rpgfight`.
7. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0 passed."
8. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (step 5a, though no parse check is fed: see R0f), the feed file created as
   the start mark; the deployed jar's mtime NEWER than the mark, then `latest.log`'s first-line time; all three recorded
   before any other line.
9. R0 read; **"R0 PASSED" in its own message**; his first `joined the game` time reported beside it; **J1R read, then
   "I have it" sent to Ben.**
10. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` named and stopped first, then the
    feeder stopped and counted (step 9a); **his discoveries file read: the SAME nine ids as the one moved aside**; his
    `.dat` and the world read again.
11. **IF J1R FAILS IN ANY WAY:** his discoveries file is restored from `staged\` in the backup folder (moved back, its hash
    read equal), and the report says so.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH. IF ANY R0 FAILS, STOP

- **R0a:** `[Rpg] Build: <sha>`, `feat/catalogue-gate-2`'s head, shortened, compared to the branch tip; not `-dirty`, not
  `unknown` (UNBOUND: STOP). The tree it names is this branch's working tree (step 2).
- **R0b:** on the DEPLOYED jar's own bytes: `docs/gates/GATE-catalogue-2-r0b.ps1` **8 `PRESENT`, 0 `ABSENT`; then 3
  `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`** (16 lines). **READ OFFLINE**: see the end of this file.
- **R0c (no content file moves):** the `Loaded 13 abilities …`, `Mint-on-craft`, `Loaded smithing`, `Convert-on-arrival`,
  `Loaded 3 summon(s)`, `Custom recipes`, `Party command`, **`Catalogue: 93 entries listed of 99 gear definitions`** and
  **`Screen command /catalogue registered as […]`** lines, each EQUAL, whole, to the boot of `8f8b2720`'s (the labels of a
  `registered as` line in either order). **0** `WARN]: [Rpg]`; 0 each of `Refusing`, `Skipping`, `SEVERE`, `Exception`,
  `declares behaviour:`, `Dev-only accessories not loaded`, read before his join.
- **R0d:** exactly one `[Rpg] Selftest: dev server, 714 scenarios across 78 gates […, parties, catalogue]` (this gate adds no
  scenario).
- **R0e:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0f:** **no parse check: the gate sends no command.** `/catalogue` and `/stop` are typed by Ben, and `/catalogue` was
  parsed (and used) on the boot of `8f8b2720`.
- **If R0 fails, STOP. No other reading is readable.**

## J1R — HIS JOIN'S CATCH-UP, RE-READ (read at his join, before he types anything)

**THE WRITERS, READ (#417):** `Catalogue.onJoin`: his discoveries load on the storage thread after the vault and the
accessories (`RpgListeners.onJoin`'s order, `CatalogueWiringSignatureTest`); once settled, ONE task on his own thread runs
the **inventory half** (`present(player.getInventory().getContents(), ItemStack::isEmpty)`, the 36 storage slots then the
equipment slots, in slot order, a null or air slot skipped) and then the **accessories half**; the **vault half** runs in
its own task once his vault settles. **Each half writes its own line through `catchUpLine`:** `CATALOGUE CATCHUP
player=<name> <half>=<n|unloaded|failed:<exception>>`. Each new discovery writes `Catalogue.traceLine`: `CATALOGUE
DISCOVERED player=<name> id=<id> via=<via> total=<k>`. **The catch-up passes `announce=false`** (`possess(…, "join-…",
false)`), so it sends no chat line; **only the slot-change path announces** (`Catalogue.Late.possess`, `announce=true`).

1. **No exception from the catalogue at his join:** no `generated an exception` line whose trace names
   `io.github.butterflysmp.rpg.paper.catalogue`; no `Catalogue catch-up's … half failed` line; no `failed:` in a CATCHUP line.
2. **Exactly one `CATALOGUE CATCHUP player=BaronVonYeetus inventory=9`, then exactly one `CATALOGUE CATCHUP
   player=BaronVonYeetus accessories=0`** (the same task, in that order), **and exactly one `CATALOGUE CATCHUP
   player=BaronVonYeetus vault=0`** (its own task, before or after them).
3. **Nine `CATALOGUE DISCOVERED player=BaronVonYeetus id=<id> via=join-inventory total=<k>`, k = 1 to 9, in slot order:**
   `bone_whistle` 1, `flint_staff` 2, `blink_tome` 3, `blast_fungus` 4, `healing_tome` 5, `clump_of_gold` 6,
   `revenant_repeater` 7, `iron_chestplate` 8, `mini_golem_seeds` 9; all before the `inventory=9` line (each is written as it
   is found).
4. **Named absences, at his join and until his `/stop`:** no `CATALOGUE DISCOVERED` line with `via=join-accessories`,
   `via=join-vault` or **`via=slot-change`**; no `Failed to load Catalogue discoveries`.
5. **No "Added to your Catalogue" chat line. HOW THIS IS READ, AND WHAT IS NOT:** no instrument reads his chat outside a
   selftest run (the selftest's `ReplyReader` is attached only while a run is live, and the server log does not record a
   system message sent to a player). **The chat line's absence is witnessed by 4's absence of any `via=slot-change` line**
   (the only path that announces, READ above), **not read directly.**
6. **After his `/stop`** (carried state 10): `run\plugins\Rpg\discoveries\<his uuid>.json` holds **exactly the nine ids of
   the file moved aside**, `schemaVersion` 1.

**If the rule is deleted** (the fix reverted): the `NullPointerException` at his join, no `inventory=` line, and no
`via=join-inventory` line, as on the boot of `8f8b2720`.

## WHAT THIS GATE DOES NOT READ

- **F3 is held by unit tests, so it has no row** (`CatalogueRarityDyeTest`: each rarity's dye, the nearest by RGB, executed;
  the footer by the one writer; the footer unchanged for every shipped item). Ben may look at it in `/catalogue`; what he
  says is not a reading here.
- **The chat line's absence directly** (5).
- **The footer's wording for a ranger weapon** ("Ranged Weapon" today; Ben's example said "Ranger"): OPEN FOR BEN through
  the seat; F3 changed nothing in the footer.

## THE OFFLINE R0b

**READ OFFLINE, 2026-12-03**, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from this branch's working tree (`./mvnw clean
package -DskipTests`, before this gate's commit): **8 `PRESENT`, 0 `ABSENT`; then 3 `ABSENT`, 0 `PRESENT`; then 3
`PRESENT`; 16 lines**, exactly as predicted (counted by a PowerShell filter over the script's own output, split at its two
separators). **Its control, the jar the boot of `8f8b2720` deployed** (`run\plugins\rpg-0.1.0-SNAPSHOT.jar`, copied before
the build): **0 `PRESENT`, 8 `ABSENT`; then 3 `PRESENT`; then 1 `PRESENT`, 2 `ABSENT`**: every needle tells the two builds
apart. That reading is of a jar this boot does not deploy; the boot's own reading is the R0b.


## THE BOOT OF `b6f98fc2`, 2026-12-03 (dated readings; appended; nothing above is edited)

**The seat's boot approval of `b6f98fc29b11` (2026-12-03); Ben's own "ready", then "ok" to the boot, "ok" at R0, "done" at
his stop.** The readings are CC's, from `run/logs/latest.log`; the seat verifies them from origin. **J1R READ AS PREDICTED,
every clause.**

### THE CHECKLIST, TICKED

1. The seat's boot approval and Ben's "ready", both in this context.
2. Heads, `git ls-remote --heads origin`: master `64105cefaf05`, #411 `541c6a123c11`, #412 `e60c9c2d3d2a`, #413
   `bd0f6835a209`, #414 `57178c78dd4a`, #415 `3845868359b2`, #416 `616d477ca693`, #417 `4e47e060d984`, #418 `751c3506f36b`,
   #419 `b6f98fc29b11`: each EQUAL to the seat's. CI by the head commit (`gh run list --commit`), #416 to #419: a `push` and
   a `pull_request` run on each, `completed success` (#411 to #415's as read for GATE-catalogue). `git status --porcelain`
   printed nothing; `git rev-parse HEAD` = `b6f98fc29b11ae0e50dd5a48a89114f383de030e` = the wire.
2a. `./scripts/check-crlf.sh`: `control: PASS -- MIXED flagged, CRLF and LF both passed; a binary fixture skipped, a mixed
   text fixture still flagged; the sweep is not blind`; `swept 2244 files … 84 LF, 2160 CRLF, 0 MIXED`; **`CLEAN -- no file
   in the sweep is mixed.`**
3. `java.exe` count: **0** (and again before the boot: 0).
4. Backup `C:\Users\Neb91\IdeaProjects\rpg-run-backups\2026-12-03-pre-catalogue-2` (a new folder), TAKEN FIRST: `run\world`
   **194 files, 194 copied**; `run\plugins\Rpg` **240 files, 240 copied**. His `.dat` 6785 bytes `6903B6F2ADF934D1…`
   (SHA-256), **the file this gate's counts were read from**; read by the server jar's own `NbtIo` from a copy in the
   scratchpad (the reader run from the scratchpad): **the nine gear items in storage slots 9 to 19 exactly as predicted**
   (`bone_whistle`, `flint_staff`, `blink_tome`, `blast_fungus`, `healing_tome`, `clump_of_gold`, `revenant_repeater`,
   `iron_chestplate`, `mini_golem_seeds`), **no `equipment` compound**, `XpLevel 98`, `XpP 0.9433703`, `XpTotal 6188`. His
   accessory and vault files `entries: []` (95 bytes each, `FF48C3A3E4FB4DD8…`). **The counts stood as written.**
5. **THE STAGE:** `run\plugins\Rpg\discoveries\b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json` **MOVED** to
   `…\2026-12-03-pre-catalogue-2\staged\b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`: 283 bytes `F6C53545A4C4EFDF…`, ids
   `blast_fungus, blink_tome, bone_whistle, clump_of_gold, flint_staff, healing_tome, iron_chestplate, mini_golem_seeds,
   revenant_repeater`. **The live path read ABSENT; the folder held 0 files.**
6. Difficulty `normal`; the overworld's `total_ticks=25000` and `20417`; `raining=0 thundering=0 clear_weather_time=45691`;
   `config line 12:   dev-pack-on-join: true`; no `run\rpgfight`.
7. "BOOTING NOW", in its own message, with "Ben: do NOT log in until I tell you R0 passed."; the boot ran on Ben's next
   message ("ok").
8. The start mark, the feed file, created **04:39:47.09**; boot as `tail -n +1 -f <feed> | ./scripts/dev-server.sh
   --refresh-content`. **Deployed jar 04:41:15.21, NEWER than the mark; `latest.log` first line `[04:41:16]`, after the
   jar**; read before any other line. `Done (8.153s)` at 04:41:23.
9. R0 read with **0** `joined the game` lines in the log; **"R0 PASSED" sent in its own message before he logged in. His
   join: 04:42:16.** J1R read; **"I have the reading" sent in one message** (he had opened `/catalogue` at 04:42:36, after
   his join's lines were written and before the message was read; nothing in J1R follows his join's tick).
10. His `/stop` at 04:43:40 (his only commands: `/catalogue` at 04:42:36, `/stop`): `Stopping server`, `Saving players`, `All
    dimensions are saved`, through `Awaiting termination of I/O pool`; `java.exe` count **0**. Step 9a: no `tail` of CC's own
    was started; **`1` `tail` live (the feeder), killed, `0` after.** After: his accessory and vault files 95 bytes
    `FF48C3A3E4FB4DD8…`, byte-identical to step 4; his `.dat` 6780 bytes `B914A576BB354881…` (its hash differs), **the same
    nine gear ids**, no `equipment`, `XpLevel 98`, `XpP 0.9433703`, `XpTotal 6188` EQUAL; difficulty `normal`;
    `total_ticks=25000` and `20417` EQUAL; `raining=0 thundering=0` EQUAL (`clear_weather_time=42966`, counted down).
11. **J1R did not fail; nothing was restored.** The staged file stays in the backup folder as the record.

### R0 — PASS

- **R0a:** `[Rpg] Build: b6f98fc2`.
- **R0b**, on the deployed jar: **8 `PRESENT`, 0 `ABSENT`; then 3 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`** (16 lines).
- **R0c:** the `Loaded 13 abilities …`, `Mint-on-craft`, `Loaded smithing`, `Convert-on-arrival`, `Loaded 3 summon(s)`, `Custom
  recipes`, `Party command`, **`Catalogue: 93 entries listed of 99 gear definitions`** and **`Screen command /catalogue`**
  lines, each exactly one and **EQUAL, whole, to the boot of `8f8b2720`'s** (`run/logs/2026-12-03-1.log.gz`). **0**
  `WARN]: [Rpg]`; 0 each of `Refusing`, `Skipping`, `SEVERE`, `Exception`, `declares behaviour:`, `Dev-only accessories not
  loaded` (and 0 `Exception` in the whole log, his join and stop included).
- **R0d:** exactly one `[Rpg] Selftest: dev server, 714 scenarios across 78 gates […, parties, catalogue]`.
- **R0e:** `FIGHTWORLD sweep path=…\rpgfight folders=0`; 0 `deleting`, 0 `orphan`.
- **R0f:** no parse check; the gate sent no command.

### J1R — AS PREDICTED, EVERY CLAUSE

All at **04:42:16**, his join's second:

1. **No exception from the catalogue:** no `generated an exception` line; no `half failed`; no `failed:` in a CATCHUP line.
2. **`CATALOGUE CATCHUP player=BaronVonYeetus inventory=9`, then `CATALOGUE CATCHUP player=BaronVonYeetus accessories=0`, then
   `CATALOGUE CATCHUP player=BaronVonYeetus vault=0`**, exactly one each (the vault's last).
3. **Nine `CATALOGUE DISCOVERED player=BaronVonYeetus id=<id> via=join-inventory total=<k>`**, before the `inventory=9` line,
   in slot order: `bone_whistle` 1, `flint_staff` 2, `blink_tome` 3, `blast_fungus` 4, `healing_tome` 5, `clump_of_gold` 6,
   `revenant_repeater` 7, `iron_chestplate` 8, `mini_golem_seeds` 9.
4. **Named absences, to his `/stop`:** no `CATALOGUE DISCOVERED` line with `via=join-accessories`, `via=join-vault` or
   `via=slot-change`; no `Failed to load Catalogue discoveries`. (`CATALOGUE` lines in the whole log: these twelve.)
5. **No "Added to your Catalogue" chat line, AS THE GATE STATES IT:** shown by 4's absence of any `via=slot-change` line,
   the ONE path that announces (READ: `Catalogue.Late.possess` passes `announce=true`; the catch-up's three halves pass
   `false`); **not read directly**, since no instrument reads his chat outside a selftest run.
6. **After his `/stop`:** `run\plugins\Rpg\discoveries\<his uuid>.json` 283 bytes `F6C53545A4C4EFDF…`, `schemaVersion` 1,
   **its nine ids EQUAL, id by id and in order, to the file moved aside** (`blast_fungus`, `blink_tome`, `bone_whistle`,
   `clump_of_gold`, `flint_staff`, `healing_tome`, `iron_chestplate`, `mini_golem_seeds`, `revenant_repeater`), **and the
   file byte-identical to it** (the same SHA-256).

### WHAT IT FOUND

Nothing not as written. Ben opened `/catalogue` to look at F3; what he saw is not a reading here (F3 is held by unit tests).


## NOTES AFTER THE MERGE OF #411 TO #419, 2026-12-03 (dated notes; appended; nothing above is edited)

### THE SEAT'S RULINGS, AS GIVEN

1. **J1R: PASS on every clause. J1's behaviour failure is CLOSED.**
2. **GATE-catalogue stands as ruled on 2026-12-03:** SB2R, CT1, CT2, CT3, CT4, CT5, CT7 PASS (SB2's bound closed: T 2562, S
   2580, bound 2583); the names' wrapper closed by its dated note; CT6 UNREAD, held by `FileDiscoveryRepositoryTest` and by
   his discoveries file read after two stops.
3. (2026-12-03, on GATE-catalogue's ask) **From now an ask asks ONE thing.**

### THE MERGE RECORD

**Merge approved 2026-12-03: Ben, in his own words, "good to merge"; the seat's merge approval of #411 to #419, bottom-up, by
`.claude/skills/merge-procedure` as #411 amends it.** The squash-subject check's control was run first, inside the repo (the
empty, `(#N)`-only, `(NOT RUN)` and drive-path subjects each STOP; the true `/party` title passes). Each PR's title was read
back from the remote and its checks read on the head squashed (`--match-head-commit`), every one `build COMPLETED SUCCESS`;
#416's and #419's subjects were given explicitly (their titles say NOT RUN). Each next PR was retargeted to master before its
base was deleted, and rebased `--onto origin/master` from its base's ORIGINAL tip, its patch ids and its tree EQUAL; each
rebased head's own `push` and `pull_request` runs `completed success`. No CI run in the merge died; none was re-run.
`delete_branch_on_merge` is `false`; every deletion was `git push origin --delete`.

| PR | squash | ABSORBED (each: `control: PASS -- known-present tree found at <squash>; the search is not blind`) | head squashed | its original tip |
|---|---|---|---|---|
| #411 | `ecf120601a7f` | `ABSORBED at ecf120601a7f279953181742915654bf39339a2e` | `541c6a123c11` (not rebased) | `541c6a123c11` |
| #412 | `65e096caa536` | `ABSORBED at 65e096caa53612d1900dd5e4f5652ccbac4fb9a8` | `200b55e4c7ee` | `e60c9c2d3d2a` |
| #413 | `400a2e6da475` | `ABSORBED at 400a2e6da4757bc1a922df5832035cd21e8791fa` | `445efc5fec9d` | `bd0f6835a209` |
| #414 | `a09dc8a3a77f` | `ABSORBED at a09dc8a3a77f9efe24ba98705353972e2f28b489` | `ec45aa4637d9` | `57178c78dd4a` |
| #415 | `0333352cb70f` | `ABSORBED at 0333352cb70ff48434f5e5b9f190810ff1d7aba9` | `ecc93b8b8298` | `3845868359b2` |
| #416 | `c0c04f91aece` | `ABSORBED at c0c04f91aeced64dd5cb187ea67508b4ef5da816` | `c8d5ece3e5d2` | `616d477ca693` |
| #417 | `5ec50042bc0b` | `ABSORBED at 5ec50042bc0b627a39bf00e92cfe30f9369067b3` | `a6f128871d7b` | `4e47e060d984` |
| #418 | `8d7e08642acc` | `ABSORBED at 8d7e08642acc019adcfab11ca38bb4604f5d1de8` | `6a7f5fe0c602` | `751c3506f36b` |
| #419 | `4c5b8be96004` | `ABSORBED at 4c5b8be96004d1049cacc7ea5f380f95d7d9a6eb` | `1fb1c8859625` | `09e7b845401c` |

**Master's head `4c5b8be96004d1049cacc7ea5f380f95d7d9a6eb`, tree `b6e1a8ae7377815ba71f69c9343e3c0f61b77179`: EQUAL to the tree
the seat named.** Every merged branch deleted; `git ls-remote --heads origin` read `refs/heads/master` alone after. **One step
not as written, harmless:** the merge script's local `git branch -D` of each merged base ran while that branch was still checked
out, so seven local copies outlived their remote branches; each was read `ABSORBED` again and deleted after the last squash.

### `docs/PLAYTEST.md`

Gains its first lines: the four Catalogue lines and the dye line, as written in the stack's reports.

### OWED TOOLING

- **A verb that reads a saved file mid-run**, then CT6 read by a row.
- **A way to read his chat outside a selftest run** (J1R's clause 5 was shown by an absence, not read).
- **A block-click driver**, then MG3 (carried).

### OWED: A TWO-PLAYER GATE

The party rules GATE-parties lists (immunity between members, a heal withheld from an outsider, a summon defending a member,
invite, join, kick, the cap of 6, promotion, offline removal). Ben deferred it "for a few days".

### OWED CODE, CARRIED

- The void check's height (`SelfTestVoid` reads ±8 of his feet).
- The snap-back's free-space check.
- Tooltips unscaled by gear score: the lantern's, the seeds', the whistle's.
- Peaceful and the Blaze.

### OPEN FOR BEN

- **The footer: "Ranged Weapon" against "Ranger Weapon"** (Ben's example; the game writes "Ranged"; nothing changed until he
  rules, and `GearLore.footerNoun` is the one place it would change).
- **The dye table** (Common white, Uncommon lime, Rare blue, Epic purple, Legendary orange, Exotic light blue; each the nearest
  by RGB to its rarity's name colour; Rare's blue only just ahead of purple).
- **The list's order** (by name within a rarity: the leather set reads Boots, Cap, Pants, Tunic; netherite armour sits among
  the diamond, both Uncommon).
- **A filter change returning to page 1.**
- **The hub slot** (23, right of Equipment) **and the chat line's wording** ("Added to your Catalogue: <name>").
- **Filters counting undiscovered entries** (built: a filter treats a found and an unfound entry alike).
- The items already open in GATE-parties' notes.
