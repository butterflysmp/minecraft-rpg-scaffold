# GATE — PAPER 26.3: THE FIRST BOOT ON 26.3 BUILD 273 AND PACKETEVENTS 2.14.0 (DRAFT, 2026-12-04)

**Status: NOT RUN. NEVER APPROVED: editable until the seat approves its boot, and FROZEN from that approval.** Every
prediction below was written before any boot on 26.3; no 26.3 server has ever run on this machine (reads-26.3.md: "No
world was opened"). No boot without the seat's approval from origin and Ben's own "ready".

**THE STACK (every PR OPEN, NOT BOOTED):** #436 `chore/paper-26.3` `1e01d0dd` (the pins: Paper `26.3.build.273-stable`,
PacketEvents 2.14.0; `docs/accounts/reads-26.3.md`; base `docs/login-health-notes` `b0ab6964`) → #437 `fix/left-click-26.3`
`f03b1307` (S1: a weapon's `left_click` from Paper's `PlayerArmSwingEvent(HAND)` in `listener/WeaponLeftClickListener`;
`packet/WeaponSwingListener` deleted) → #438 `fix/pack-format-26.3` `c13f43a8` (S2: `pack.mcmeta` declares exactly
97.1) → #439 `fix/phage-readfor-26.3` `f46600a3` (S3: `PhageFuser.READ_FOR = "V_26_3"`) → #440 `docs/reads-26.3-step1b`
`b51146fd` (the remaining reads; docs only) → #441 `fix/particle-force-26.3` `d38d8bc0` (P1: the 13 `World.spawnParticle`
calls pass `force=true`, 26.1.2's reach) → #442 `test/homing-baby-0.98` `74e4248f` (P3: a test and a note) → #443
`docs/stale-26.3-comments` `526b1e44` (comments only, and the account's part 2) → #445 `fix/dragon-death-26.3`
`7f460311` (P2, Ben's (B): a won fight's dragon deals, pushes and takes nothing until removed; the account's part 3)
→ this branch, `gate/paper-26.3` (this
document, its R0b script, its notes, its scenario, one `index.yml` line, the five test registrations, and the
`docs/PLAYTEST.md` lines).

**Tiers, as each PR body's first line states them:**

| PR | tier |
|---|---|
| #436 | FULL (first use of a mechanism: a new server and packet library) |
| #437 | FULL (list 1: `paper/**/packet/**`, `RpgListeners.java`) |
| #438 | FULL (what a player sees) |
| #439 | FULL (`paper/**/health/**`) |
| #440 | LIGHT (docs only) |
| #441 | FULL (`paper/**/health/**`, `paper/**/adapter/**`) |
| #442 | LIGHT (a test and a gate note) |
| #443 | FULL by list 1, comment lines only; the seat asked for LIGHT, which is Ben's to rule |
| #445 | FULL (`paper/**/fight/**`, `RpgListeners.java`) |

**P2, RULED:** Ben chose (B). His words, 2026-12-04, relayed by the seat, verbatim: *"B is good, just keep in mind
our current arena doesn't have a podium"*. #445 builds it: from the win until its removal the fight's dragon deals,
pushes and takes nothing, and vanilla is otherwise left alone, so it flies to the arena's centre floor and dies there
(`reads-26.3.md`, STEP 1B PART 3). **J1, the row that would read it, is a SAFETY STOP** (below, UNREAD).

**GAME MODE: SURVIVAL, every row** (the pad rules; his `.dat` read `playerGameType 0` at GATE-login-health's carried
state 4). **Typed by Ben, ALONE, after his join is read:** `/rpg selftest paper-26.3`. One player online.

**THE SEAT'S RULINGS FOR THIS GATE** are followed as given: the whole of `run/` backed up before the jar is replaced; the
jar placed as a step of the boot; R0 at 0 players; rows only for what a running server shows, each a copy of the newest
passed row for its mechanism; one real left-click (the one exception to "asks nothing of his hands"); one ask, after the
pylon; the respawn UNREAD. **The 26.3 client jar is now present and all 37 client facts are read** (`reads-26.3.md`,
STEP 1B); what stays UNREAD of the client is what only his eyes can read (drawing, facing), listed below. **Where a ruling could not be followed as worded, the row says so beside
the clause** (LC1, LC2: see *THE LEFT-CLICK: WHAT A SWORD'S AIR SWING WRITES*).

**A TRACE LINE IS PREDICTED ONLY FROM A READ OF THE CODE THAT WRITES IT; every binding number is cited to an executed
test or an execution recorded in `GATE-paper-26.3-notes.md` (the gate branch carries it as this gate's notes).** Where a source row's
prediction rested on 26.1.2 behaviour that `reads-26.3.md` marks CHANGED, the clause says so: **[26.3: …]**.

## UNREAD HERE, AND WHAT HOLDS EACH

| rule | why it is not read here | held by |
|---|---|---|
| **The respawn path: a respawn is at full, his max, never 100** (and Ben's item 1, not built) | no staged death exists; SAFETY forbids wounding him to death. **On 26.3 the respawn's own code CHANGED, unread** (reads-26.3.md C5: `PlayerList#respawn` H22, 557 changed lines; `ServerPlayer#restoreFrom` H23) | `HealthArrivalsTest.aRespawnIsFull_whateverWasSaved_andTheCacheForgetsTheOldValue`, `HealthArrivalTest.fullMeansHisMax_neverOneHundred` (both green on this head: GATE-paper-26.3-notes.md, the suite) — they hold OUR rule, not 26.3's respawn |
| A second player: 26.3's command-spam kick of a non-op (D6), parties, shared pylons, the Rift | one player online | `PartiesGateArithmeticTest`, `PylonsGateCommandTest`; the kick is vanilla's (READ, D6) and is a note for the two-player gate, not a row |
| The left-click's main-hand rule; that the handler never cancels the event; its registration after `RpgListeners` | nothing offline raises the event, and an off-hand swing cannot be driven by his hand on purpose | `WeaponLeftClickListenerTest` (three), `WeaponLeftClickWiringTest` (four) |
| The self-check's version comparison | R0 reads the one server this boots | `PhageReadForTest` (three) |
| The pack declares 97.1, whole | read in the jar by R0b; the client's verdict on it is the ask | `MiningPackTest` |
| A held left button on a sword, in air, at a mob and on a block (26.3's client sends one punch per press in air, one per tick while mining) | he is asked for ONE press (LC1); the rest is feel | `docs/PLAYTEST.md` (this gate's lines) |
| `PlayerArmSwingEvent` from a drop (26.3: none) — the stone's Q-swing guard | a drop is a hand act | READ only (`RpgListeners.onStoneSwing`'s javadoc, the 26.3 client jar); no test |
| **J1: the fight's win on 26.3, recorded once, with no second death line, no drop, no XP** | **A SAFETY STOP (the seat's ruling 3 for J1).** The row to copy is GATE-fight-dragon DA7 (read as predicted, 2026-11-19), the newest passed fight-dragon win row. Its scenario: enter, `fight dragon phase hover` 10 ticks later, then `fight dragon kill`. **DA7 predates the SAFETY rules and carries no executed sum for the dragon's hits before the kill.** It only staged `rpg heal 1000000`, and its dragon is CIRCLING (set at spawn) for those first 10 ticks. **By S-1, that unexecuted term counts at its worst READ bound: a bite, `dragon.yml` `bite: 80.0` at gear score 100, 80.000.** With DM2 that is over 20.000. That the dragon cannot reach him (it hovers 20 blocks above the entry point) is INFERRED from geometry, not executed. After the kill the dragon's term is 0.000, by #445 (`FightWonDragonSourceTest` a and b, `WonDragonTest`). **The seat rules how J1 is made safe**; nothing here chooses. | `FightDragonSourceTest` (the win's lines, drops and XP zeroed, the 200-tick return); `FightWonDragonSourceTest` a to d; `WonDragonTest`; the win's once-only: `onDragonDeath`'s `if (won) return;` and `LivingEntity.die`'s `dead` guard (READ) |
| **J2: the client-load window after entering the fight world (log only)** | **No instrument.** Nothing of ours logs when his client reports loaded. Paper 26.3 has `PlayerClientLoadedWorldEvent`, and logging it is a new listener, which this stack does not build. Owed tooling: a dev-only log line of that event, beside the fight's entry line. | READ only (`ServerPlayer.teleport` → `restartClientLoadTimerAfterRespawn` on a change of dimension; `isInvulnerableTo`) |
| **J3: the refused in-window hit and item blocking** | **Not reachable by anything of ours.** That branch of `hurtServer` raises no damage event, so `ShieldBlock` (which reads the event's BLOCKING modifier) never sees it. The one vanilla side effect, the blocking item's wear, is cancelled for every `shield_id` item by `RpgListeners.onShieldItemDamage`. | READ only (`LivingEntity.hurtServer`'s in-window branch and `applyItemBlocking`) |
| J4, J5 of *j.* | J4 is a rule for every melee row, applied below; J5 is #441 | that section |

**THE 37 CLIENT FACTS ARE READ.** The 26.3 client jar is present: `.minecraft/versions/26.3/26.3.jar`, sha1 equal to
`26.3.json`'s. Re-running the facts with it gives 23 SAME, 13 CHANGED, 1 GONE, and the 14 are read to a verdict in
`reads-26.3.md` Appendix C. Only A039 changed in fact: the explosion push reaches `push(DDD)` by a new route, the same
add. **What stays UNREAD of the client is what only a person can see**, and no instrument here witnesses any of it:
- that a FIXED display still faces its yaw, INFERRED from the renderer's renames; the pylon ask sees it;
- the sidebar's drawing;
- the pack's models as drawn; the ask reads one, and `docs/PLAYTEST.md` asks for the rest;
- PacketEvents' `INT` id for 26.3, logged at R0 and reported, not bound.

## THE CLOCK THIS GATE RESTS ON (READ)

- **His join** (`RpgListeners.onJoin`, GATE-login-health *THE CLOCK*): profile, vault, accessories, discoveries and build
  load on the one storage I/O thread; `PlayerHealthSystem.onJoin` registers him at 100 of 100; the reconcile pass runs
  every 5 ticks (`RECONCILE_PERIOD_TICKS`), the first 5 after the join; regeneration's first payment 20 after. Vanilla
  refuses its own damage until his client has loaded (`isInvulnerableTo`, `hasClientLoaded`,
  `CLIENT_LOADED_TIMEOUT_TIME = 60`: **[26.3: H06, H08, H09, H10 SAME]**).
- **The left click on 26.3** (READ, `WeaponLeftClickListener`'s javadoc, javap on the 26.3 server jar):
  `ServerGamePacketListenerImpl.handlePunch` on the server thread fires its left-click `PlayerInteractEvent`, then
  `PlayerArmSwingEvent(player, HAND)`; our handler (`onArmSwing`, NORMAL) calls `onSwing`; `RpgListeners.onShotWatchArm`
  (MONITOR) hands the same event to the selftest's watch. A punch is sent by the client once per press in air.
- **A sword's left click is a vanilla-driven melee** (`BasicMelee.isVanillaDriven`: a basic attack and a `melee` cast;
  READ, `WeaponFire.attempt`): after the Q7 input counter and the BROKEN gate, `attempt` returns EMPTY for it, because
  vanilla's crosshair attack delivers the hit. **So an UNBROKEN sword's air swing writes no line at all on the server**
  (see LC1).
- **The strike** (`ArmorStrikeDriver.pass`) runs on the 5-tick reconcile pass **[26.3: `CraftScheduler` SAME]**; `/rpg
  strike ready <n>` makes the live strike ready n ticks later; it fires on the first pass in [now + n, now + n + 4].
- **Every summon's goal runs on every other server tick**, except while `tickCount <= 1` (READ, GATE-blaze-lantern's
  notes; GATE-tools *THE CLOCK*) **[26.3: `Mob#serverAiStep`, `GoalSelector#tickRunningGoals`, `PaperCustomGoal`,
  `Goal#requiresUpdateEveryTick` diffed SAME; a SAME proves the code, not the behaviour: SU1 is the reading]**.
- **A discovery is decided when the slot change is broadcast**, at the end of the tick (`ServerPlayer.tick`'s
  `containerMenu.broadcastChanges`, READ on 26.1.2) **[26.3: `ServerPlayer$2#slotChanged` renames only (H16);
  `broadcastChanges` NOT re-read]**.
- **A marker** is spawned on the tick AFTER its waypoint is placed (`ensureSoon`, `onRegion`).
- **The sidebar** is diffed and sent every 20 ticks (`SidebarService.PERIOD_TICKS`), through PacketEvents.

## THE REPLY INSTRUMENT ON 26.3 (A HAZARD FOR EVERY ROW THAT READS A REPLY)

`REPLY` lines come from `ReplyReader`, a PacketEvents listener on `SYSTEM_CHAT_MESSAGE` and `ACTION_BAR`. On this boot it
runs on PacketEvents 2.14.0 against protocol 777 for the first time. **Its positive control is LC1's first `TELL`:** the
`TELL <text>` line (logged by the driver, not by the packet) must be followed by **`REPLY "<the same text>" [gold]`**. If
that REPLY is absent, every REPLY clause in this gate is VOID (the instrument failed), not failed.

## SAFETY — 0.010 AT THE PAD'S SCORE, 0.050 AT THE WORST (S-1 TO S-3)

**One row wounds him: DM2.** Every other mob is NoAI and deals nothing; no row sends `rpg damage`.

| row | dealer | sum (each term EXECUTED, GATE-paper-26.3-notes.md §1) | at score 100 | at the worst READ score (S-3) |
|---|---|---|---|---|
| DM2 | a NoAI vanilla `zombie`, `attack_damage` 0.002, via `damage @s 0.2 minecraft:mob_attack by` it | `MobScaling.attackDamage(0.002, false, true, gs)` then `Defense.applyDefense(·, 0)` (defence 0: level 1, nothing worn) | **0.010** | **0.050** at `GearScore.HARD_CAP` 500 (a vanilla-summoned pad zombie with no stored score rolls 100: GATE-summoner S-3, READ) |

**J1 is not a row (a SAFETY STOP, UNREAD above):** copying DA7 would add the dragon's unexecuted pre-kill term, whose
worst READ bound (a bite, 80.000) exceeds 20.000. After the kill the dragon's term is 0.000 by #445's tests.

**Total at most 0.050 ≤ 20.000.** The scripted 0.2 and the difficulty are not terms: the event's amount is tokened and
our store prices the mob's attack stat (READ, `RpgListeners.onMobMeleeAttack`; GATE-summoner R1) **[26.3: S7,
`LivingEntity#hurtServer` CHANGED, restructured; the account's hand reads of its window, its client-load refusal and the
damage event's place, and `Player#hurtServer` (A013), read SAME; DM2 is the first reading of the whole path on 26.3]**.

## COORDINATES (from the pad's stand point F, east +x, z south; F read on every pad boot as world 104.500 201.000 -3.500)

| what | where | inside the preflighted box `-2 -13 45 13` and the pad interior | inside `preflight_void` `-28 -28 48 28 -8 8` |
|---|---|---|---|
| him, every row but PY1's middle | F | yes | yes |
| him, PY1 while the pylon is placed | F + (4, 0) | yes | yes |
| DM1 cow `dm1c` | F + (3, 0) | yes | yes |
| DM2 zombie `dm2z` | F + (3, 0) | yes | yes |
| SU1 zombie `b3a` | F + (6, −2); his Blaze at F + (0, 1.5, −2) | yes | yes |
| WR1 zombie `wr2t` | F + (5, 0); the 2-piece strike's reach 8, chain jump 8: x −3 to 13, z −8 to 8 | yes | yes |
| PY1 pylon | F + (4, 0); its frame at F + (4, 1.2, 0) | yes | yes |
| DM1's drop sweep | the volume x −1 to 4, y −1 to 2, z −4 to 4 | yes | yes |

**Reaches that act on a body by radius:** the strike's (WR1, as GATE-wither-rot bounded it: every body it can reach is
inside the `preflight_void` box, which holds no solid block). The Blaze's targeting (SU1, as GATE-tools BL3RAR). Nothing
else acts by radius. **Cleanups:** every `kill` names `tag=selftest`, the row's own tag, or a bounded volume; the setup's
four hostile sweeps are the existing owed item, carried as every gate carries them.

## WHAT BEN TYPES

1. After "R0 PASSED": **log in, and stand still.** CC reads his arrival (AR1) and tells him "go".
2. **Type, alone: `/rpg selftest paper-26.3`.** Stand still and watch.
3. **ONCE, in LC1, the chat tells him in gold to LEFT-CLICK ONCE in the air with the sword. He does, once, and touches
   nothing more until the chat says DONE.** That is the one thing asked of his hands (the seat's per-gate ruling).
4. At the end, one question in chat (PY1): answer it in chat.
5. When CC says the run ended, type `/stop`.

## CARRIED STATE — THE BOOTER'S CHECKLIST, IN THIS ORDER (`.claude/rules/booting.md`, every line ticked)

1. The seat's approval of this gate AND the code from origin; Ben's own "ready".
2. **The heads:** `git ls-remote --heads origin` for master, #436 `chore/paper-26.3`, #437 `fix/left-click-26.3`, #438
   `fix/pack-format-26.3`, #439 `fix/phage-readfor-26.3` and `gate/paper-26.3`, each equal to what the seat diffed; CI green
   on each by its head commit (`gh run list --commit`). `git status --porcelain` prints nothing; `git rev-parse HEAD` equals
   `gate/paper-26.3`'s.
2a. **`./scripts/check-crlf.sh`**, its `control:` line and its `CLEAN` line quoted. Anything else is a STOP.
3. **No JVM:** the `java.exe` count is 0 (`Get-Process java -ErrorAction SilentlyContinue | Measure-Object`, or
   `tasklist`). A JVM holding `run\` is a STOP: the backup would copy a live world.
4. **THE BACKUP: THE WHOLE OF `run\`, BEFORE `run\paper.jar` IS TOUCHED** (the seat's ruling 1; in addition to booting.md,
   not instead of it). In PowerShell, as every gate's commands are:
   ```powershell
   $src = 'C:\Users\Neb91\IdeaProjects\minecraft-rpg-scaffold\run'
   $dst = 'C:\Users\Neb91\IdeaProjects\rpg-run-backups\<boot date>-pre-paper-26.3-run'
   if (Test-Path $dst) { 'STOP: the backup folder already exists' } else {
     robocopy $src $dst /E /COPY:DAT /DCOPY:DAT /R:0 /W:0 /NP /NFL /NDL; "robocopy exit=$LASTEXITCODE" }
   $a = Get-ChildItem $src -Recurse -File -Force | Measure-Object -Property Length -Sum
   $b = Get-ChildItem $dst -Recurse -File -Force | Measure-Object -Property Length -Sum
   "run    files=$($a.Count) bytes=$($a.Sum)"; "backup files=$($b.Count) bytes=$($b.Sum)"
   Get-FileHash "$src\paper.jar","$dst\paper.jar" -Algorithm SHA256 | Format-Table Hash,Path -AutoSize
   ```
   **PREDICTED:** a NEW folder; robocopy exit **below 8** (0 to 7 are success codes; 8 and above, a STOP);
   **`files=` EQUAL on both sides and `bytes=` EQUAL on both sides** (each read from its own side; neither number is
   predicted, both are reported); the two `paper.jar` hashes EQUAL (the 26.1.2 build 74 jar, the one a rollback needs).
   The listing taken for this draft (2026-12-04) shows under `run\`: `paper.jar` (52,893,229 bytes, 2026-07-09),
   `versions\26.1.2\`, `libraries\`, `cache\`, `config\`, `plugins\` (`Rpg\`, `bStats\`, `spark\`,
   `packetevents-spigot-2.14.0.jar`, `rpg-0.1.0-SNAPSHOT.jar`), `world\`, `logs\`, `server.properties`, `bukkit.yml`,
   `spigot.yml`, `ops.json`, `whitelist.json`, `usercache.json`, `version_history.json` and the older boot logs. **The
   backup must hold each of these by name** (`Test-Path` on each, in the report). Anything missing: STOP.
5. **HIS PROFILE AND HIS FILES, READ FROM THE BACKUP** (GATE-login-health carried state 4, re-run): his profile
   `plugins\Rpg\players\b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5.json`, its bytes, SHA-256 and every field; **PREDICTED as
   GATE-login-health's step 12 left it** (no boot since: `run\logs\latest.log` is that boot's, 2026-12-03 13:47:41, by
   listing): mage, fire, `lifetimeXp 712641`, `souls 0`, **no `health` key**; accessories `entries: []`; build cells
   `ranger`, `melee` only; his `.dat` read by the 26.1.2 server jar's `NbtIo` from a scratchpad copy: no `equipment`,
   `SelectedItemSlot 6` with nothing in slot 6, `foodSaturationLevel 0.0`, `playerGameType 0`. **Anything else: STOP.**
6. **M, EXECUTED** on the backup's copies, on this branch's `core` and `storage` classes, exactly as GATE-login-health's
   step 5: **M = 350.0, V = M − 50 = 300.0.** A different M is a STOP.
7. **THE STAGE:** his profile gains ONE key, `"health": 300.0`, after `"souls": 0` (a scripted edit with its marker read 1;
   the file otherwise byte-identical to the backup's), read back through `FilePlayerRepository.load`:
   **`savedHealth=OptionalDouble[300.0]`**. *(This edits `run\` AFTER the backup, so the backup holds his file without
   the key.)*
8. **THE 26.3 SERVER JAR, PLACED** (the seat's ruling 2), in PowerShell:
   ```powershell
   $api = Invoke-RestMethod 'https://fill.papermc.io/v3/projects/paper/versions/26.3/builds'
   $b = $api | Where-Object { $_.id -eq 273 }
   $d = $b.downloads.'server:default'
   "id=$($b.id) channel=$($b.channel) name=$($d.name) sha256=$($d.checksums.sha256)"
   $dir = New-Item -ItemType Directory "$env:TEMP\paper-26.3-273-$(Get-Date -Format yyyyMMddHHmmss)"
   Invoke-WebRequest $d.url -OutFile "$dir\$($d.name)"
   (Get-FileHash "$dir\$($d.name)" -Algorithm SHA256).Hash.ToLower()
   ```
   **PREDICTED** (READ in the API on 2026-12-04, reads-26.3.md *The pins*): `id=273 channel=STABLE
   name=paper-26.3-273.jar sha256=2279e4e07120679c8847eee24565b37494b8189b7fd9f33767a3757f2f041364`, and the downloaded
   file's hash EQUAL to the API's printed one and to that literal. *(The field names `downloads.'server:default'`,
   `checksums.sha256` and `url` are the API's as the booter reads them in the printed JSON; if the JSON names them
   otherwise, the booter reads the printed JSON and uses its names, and says so. A hash that differs from either: STOP.)*
   Then: `Copy-Item "$dir\paper-26.3-273.jar" 'C:\Users\Neb91\IdeaProjects\minecraft-rpg-scaffold\run\paper.jar' -Force`,
   and `Get-FileHash` on `run\paper.jar` EQUAL to the same hash. **The 26.1.2 jar survives only in the backup** (step 4).
   PacketEvents: `run\plugins\packetevents-spigot-2.14.0.jar` is already in place (listing, 2026-12-04 12:44); no other
   `packetevents*.jar` in `run\plugins` (listing in the report).
9. **THE R0b CONTROL, ON THE JAR NOW DEPLOYED** (the boot of `c8cda11b`'s, before this boot rebuilds it):
   `powershell -File docs\gates\GATE-paper-26.3-r0b.ps1`. **PREDICTED:** `0 PRESENT, 6 ABSENT; then 4 PRESENT, 0 ABSENT; then
   3 PRESENT` (the old jar: no `WeaponLeftClickListener`, `V_26_3` or `[97, 1]`; it HAS `packet/WeaponSwingListener` with
   `ANIMATION`, `RpgPlugin`'s reference to it, `V_26_1` and `"min_format": 84`; its controls all PRESENT). Every needle
   of the first two sections then tells the two builds apart. **This control has NOT been run for this draft** (it reads a file under
   `run\`); it is the booter's.
10. The world's saved difficulty, time and weather (as GATE-login-health step 7); config `dev-pack-on-join: true` (the
    pack carries the pylon's model: without it the ask cannot be answered); no `run\rpgfight`.
11. **"BOOTING NOW", in its own message, BEFORE the boot command**, with: "Ben: do NOT log in until I tell you R0
    passed." Add: **"The first 26.3 boot upgrades the world; it cannot be undone except by the backup."**
12. **THE BOOT, WITH ITS CONSOLE FED FROM A FILE** (booting.md step 5a): the feed file created as the start mark;
    `tail -n +1 -f <feed> | ./scripts/dev-server.sh --refresh-content`. The deployed jar's mtime NEWER than the mark, then
    `latest.log`'s first-line time after the jar; all three recorded before any other line. **Paperclip patches the jar on
    this first start and downloads the 26.3 libraries** (network); the wait for `Done` allows for it.
13. R0, then **the parse check** (R0f) with 0 players online; **"R0 PASSED" in its own message**; his first `joined the
    game` time reported beside it.
14. **AR1** read at his join; then "go" to Ben; the run; his `/stop`.
15. After his `/stop`: the clean-stop lines; `java.exe` 0; the booter's own `tail` named and stopped first, then the feeder
    stopped and counted (step 9a).
16. **AFTER THE READING, WHATEVER IT READ:** his profile file's `health` key REMOVED, and the file compared with the
    backup's FIELD BY FIELD: every field EQUAL but `lastSeenEpochMillis` (GATE-login-health step 12). **His Catalogue
    discoveries, inventory, armour, level, class and accessories are the run's restore's to put back** (the `RESTORED` line);
    anything it leaves moved is a finding.

## ROLLBACK — IF THE SEAT RULES THE 26.3 BOOT BACK (numbered; the seat's ruling 1)

**Never boot 26.1.2 on the upgraded files.** INFERRED (reads-26.3.md D7, not executed): 26.1.2 would OPEN a 26.3 world
without refusing and silently lose what it cannot read, and it throws "Newer version! Server downgrades are not
supported!" on any vault or accessory item re-saved on 26.3.

1. Stop the server (`/stop` from Ben, or `stop` on the console); `java.exe` count 0; the feeder stopped (booting.md 9a).
2. Rename the upgraded folder aside, never delete it: `Rename-Item run run-26.3-<date>` (it is the evidence).
3. Restore: `robocopy <the backup of step 4> C:\Users\Neb91\IdeaProjects\minecraft-rpg-scaffold\run /E /COPY:DAT
   /DCOPY:DAT /R:0 /W:0 /NP /NFL /NDL`; exit below 8.
4. Verify: `files=` and `bytes=` of the restored `run\` EQUAL to the backup's (the step 4 script, both sides); `run\paper.jar`'s
   hash EQUAL to the 26.1.2 hash recorded at step 4.
5. Check out the code a 26.1.2 server runs (master, or the branch the seat names: never this stack, whose pins are 26.3)
   and rebuild; only then boot, and only on the seat's word.
6. Write what was rolled back, and why, as a dated note in this gate.

## R0 — THE BUILD, FOR A BOOT OF THIS BRANCH ON 26.3, 0 PLAYERS ONLINE. IF ANY R0 FAILS, STOP

- **R0a, THE SERVER:** the line naming Paper's version names **`26.3`** and build **`273`** (the jar's own
  `Implementation-Version: 26.3-273-f9a9898`, READ in reads-26.3.md). *The line's exact wording on 26.3 was not READ;
  it is read by those two named fields, and quoted whole.* **Named absence:** no line naming `26.1.2`.
- **R0b, PACKETEVENTS:** the line loading the PacketEvents plugin names **`2.14.0`**; **no line names `2.13.0`.**
- **R0c:** `[Rpg] Build: <sha>`, `gate/paper-26.3`'s head, shortened; not `-dirty`, not `unknown` (UNBOUND: STOP).
- **R0d, THE JAR'S BYTES:** `powershell -File docs\gates\GATE-paper-26.3-r0b.ps1` on the DEPLOYED jar: **6 `PRESENT`, 0
  `ABSENT`; then 4 `ABSENT`, 0 `PRESENT`; then 3 `PRESENT`** (15 lines). READ OFFLINE: *THE OFFLINE R0b* below.
- **R0e, THE CONTENT COUNTS, EACH EQUAL TO GATE-login-health's R0c READING (the boot of `c8cda11b`)**, each exactly one
  line, compared WHOLE (timestamps stripped, sorted, `diff` silent) against that boot's log (today `run\logs\latest.log`;
  the 26.3 boot archives it as `run\logs\2026-12-03-<n>.log.gz`; the backup holds it as `latest.log`):
  1. `Loaded 13 abilities, 64 visuals, …` (the whole line);
  2. `Mint-on-craft: 62 indexed, 62 claiming, of 93 gear definitions`;
  3. `Loaded smithing: 9 upgrades …`;
  4. `Convert-on-arrival: 17 materials …`;
  5. `Loaded 3 summon(s)`;
  6. `Custom recipes: 9 registered, 0 replaced, 0 refused, of 9 authored (9 minting gear)`;
  7. `Party command /party registered as […]` (labels in either order);
  8. `Catalogue: 97 entries listed of 103 gear definitions`;
  9. `Screen command /catalogue registered as […]` (labels in either order).
  **No content file moves in this stack** (its diff touches `boltor.yml`'s comment only). **A count that moves is a 26.3
  finding** (e.g. `Custom recipes … replaced` if a vanilla key now collides; 26.3 rewrote recipes to tags, S6), reported
  as read.
- **R0f, THE SELFTEST COUNT, RECOUNTED:** exactly one **`[Rpg] Selftest: dev server, 737 scenarios across 81 gates
  [melee-cell, …, wither-rot, paper-26.3]`**. HOW IT IS COUNTED, the loader's way (`ScenarioLoader.load` →
  `Loaded.rows()`: every top-level key of every `GATE-<gate>.yml` named in `index.yml`'s `gates:` list, less each gate's
  `setup`, less any row refused at load): **81 gates, 818 top-level keys, 81 setups, so 737.** Executed on a copy of this
  branch's tree with this gate's file and index line added (GATE-paper-26.3-notes.md §1): `gates=81 keys=818 rows=737`; the same count
  on the unchanged tree reads `gates=80 rows=728`, GATE-login-health's R0d reading (the control); and
  `SelfTestScenariosTest` loaded the new file with **no refusal**. **Controls:** `728 scenarios` ABSENT, `80 gates` ABSENT.
- **R0g, THE PHAGE SELF-CHECK:** exactly one **`[Rpg] Phage swell packet: index=16 type=int typeId=<n> server=V_26_3
  readFor=V_26_3`, at INFO** (`RpgPlugin`: INFO unless the line starts `UNVERIFIED`; `PhageFuser.selfCheck`). **`<n>` is
  REPORTED, not bound** (PacketEvents 2.14.0's own `INT` id on 26.3 was never executed: S3, UNVERIFIED; every 26.1.2 boot
  read 1). **Named absence: no line beginning `UNVERIFIED Phage swell packet`.**
- **R0h, NAMED ABSENCES, read before his join, on this boot's log:**
  - **0** lines from our plugin at WARN or above (`WARN]: [Rpg]`, `ERROR]: [Rpg]`, `SEVERE`);
  - **0** stack traces naming our package (`io.github.butterflysmp.rpg` in any `at ` line or `Exception`/`Error` line);
  - **0** lines containing `legacy` or `unsupported` (any case) that name `Rpg` or `rpg-0.1.0`;
  - **0** each of `Refusing`, `Skipping`.
- **R0i:** one `FIGHTWORLD sweep path=…\rpgfight folders=0`, no `deleting`, no `orphan`.
- **R0j:** **0** `PROFILE LOADED`, **0** `HEALTH ARRIVAL`, **0** `HEALTH SAVE` before his join (nobody is online).
- **R0k, THE PARSE CHECK** (booting.md 5a), 0 players online, bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`.
  **No vanilla command has been parsed by a 26.3 server here, so EVERY distinct command the gate sends is fed** (67; the
  list is GATE-paper-26.3-notes.md §7, generated from the scenario file), each VERBATIM under `execute if entity @s run
  <command>`, ours as well as vanilla's (`/rpg`, `/pylon`, `/party`, `/catalogue` are Brigadier nodes in the same
  dispatcher). **PREDICTED:** nothing printed between the brackets but the two CONTROLS, which must each fail to parse:
  - CONTROL 1 (vanilla): `execute if entity @s run kill @e[type=minecraft:zombie,x=~-1]` (a selector's `x` reads a
    plain double: the form that aborted SO1, READ on 26.1.2);
  - CONTROL 2 (ours): `execute if entity @s run rpg nosuchverb` (shows our tree is parsed through the guard).
  **A parse error on any other line is an R0 failure.** *Watch in particular:* `gamerule spawn_mobs false` and
  `gamerule spawn_phantoms false` (rule names), the `summon` NBT with `attributes:[{id:…,base:…}]`, `damage … by …`, and
  `item replace` — all READ on 26.1.2 only. **If a control parses silently, the check is blind: STOP.**
- **If R0 fails, STOP. No other reading is readable.**

## THE ROWS

Every selftest row's lines are read between `SELFTEST paper-26.3 <row> START` and its `DONE`, by NAMED FIELDS. Lines of
the instrument (`CMD`, `REPLY` of a staging command, `DRIVE`, `STAGE`, `SLOT`) appear for every step and are listed only
where a row reads one. **For every wait, the lines of the named kinds it can reach are listed in the row.** `<T>` etc. are
the uuids the row's own first `PROBE`/`TARGET` line prints.

### AR1 — HIS ARRIVAL ON 26.3 (copied from GATE-login-health LH1, its join clauses; read at his join, no scenario)

**The writers, READ (#433, unchanged by this stack):** `ProfileService.onJoin` → `PROFILE LOADED player=<uuid>
health=<v|none>` on the I/O thread; `HealthArrivals.afterPass` → `HEALTH ARRIVAL player=<name> cause=<join|respawn>
target=<v|full> max=<m> net=<n> result=<r> tick=<t>` (`HealthArrival.line`); `PlayerHealthSystem.renderArrival` →
`HEALTH ARRIVAL RENDER player=<name> current=<c> max=<m> vanillaHealth=<h> vanillaMax=<x> tick=<t>`
(`HealthArrival.renderLine`).

**THE NUMBERS, EXECUTED** (GATE-paper-26.3-notes.md §1; jshell on this branch's `core/target/classes`, 2026-12-04): M = 350.0, V =
300.0 (carried state 6, re-executed at the boot); `HealthArrival.arrival(300.0, 350.0, 0.0)` = **300.000**;
`HeartScale.heartCount(350.0)` = 13, so vanillaMax **26.000**; `HeartScale.filledHearts(300.0, 350.0) × 2` =
22.285714285714285, stored as the float 22.285715103149414: **`22.286`**.

**PREDICTED, at his join (read before "go"):**
1. **Exactly one `PROFILE LOADED player=b6ae27e9-6ca4-4bb5-a1fb-73cbadbabdd5 health=300.000`.**
2. **Exactly one `HEALTH ARRIVAL player=BaronVonYeetus cause=join target=300.000 max=350.000 net=0.000 result=300.000
   tick=<ta>`**, after line 1 in the log. `net=0.000` as LH1 read it; a `net=2.000 result=302.000` (a regeneration
   payment in the window) would be reported as read.
3. **Exactly one `HEALTH ARRIVAL RENDER player=BaronVonYeetus current=300.000 max=350.000 vanillaHealth=22.286
   vanillaMax=26.000 tick=<ta>`**, the same tick, after line 2. **[26.3: `vanillaHealth`/`vanillaMax` are read off the
   player after the write; `LivingEntity#setHealth` and the MAX_HEALTH attribute were not re-read as behaviour.]**
4. **Named absences, his join to the `SELFTEST RUN START` line:** no `HEALTH ARRIVAL` with `cause=respawn`; no second
   `HEALTH ARRIVAL player=`; no `Failed to load profile`; no `HEALTH SAVE` line.
*If the rule is deleted (#433 reverted): no PROFILE LOADED or HEALTH ARRIVAL line; his bar 100 of 350.* After the run,
carried state 16 removes the key.

### LC1 — A REAL LEFT-CLICK, BY HIS HAND, ON A BROKEN IRON SWORD (the seat's per-gate ruling)

**SOURCE SHAPE:** the Breacher's Ben rows (`GATE-breacher-rework.yml`, a `tell:` then a stated wait) and
GATE-dragon-shot's `watch_swings` (SH-rows: every arm swing of his logged while a row watches). **No passed row ever
read a left_click by his hand through the swing path**; this is that row.

**THE LEFT-CLICK: WHAT A SWORD'S AIR SWING WRITES (WHY THE SWORD IS BROKEN; A RULING NOT FOLLOWED AS WORDED).** The
seat asked the row to "bind the cast's trace line". **An unbroken sword's left-click in air has none:** READ,
`WeaponFire.attempt` — after the Q7 `INPUT` counter (not logged for `left_click`: `/rpg firerate` reads `right_click`
only) and the BROKEN gate, `BasicMelee.isVanillaDriven` (every sword: `cast: melee` with `weapon_damage`, a basic attack)
returns EMPTY, so `WeaponLeftClickListener.onSwing` does nothing visible. **The one server-side line the shipped handler
writes for a sword's air swing is the BROKEN notice:** the broken gate sits BEFORE the retirement, and `onSwing`'s
`CastResult.Broken` arm calls `BrokenNotice.notify` → `player.sendMessage("Your weapon is broken -- repair it before using
it.", GRAY)`, read by the selftest as a `REPLY`. So the sword is staged broken (`rpg durability set 9999`), and that line
is bound. **For the seat:** the alternatives are (a) this; (b) a non-vanilla-driven left_click weapon (the Blaze
Lantern's or the Bone Whistle's directed order: not a sword, and it needs a summon out); (c) a real left-click AT a NoAI
mob, which witnesses vanilla's attack packet path and the PLAYERHIT line, not this listener. The draft takes (a).

**The writers, READ:** `rpg durability set` (`RpgCommand.durability`: the reply `"<left>/<max> uses left (damage <d>)
-- BROKEN"`, yellow); `probe_held` (`HELDID slot=<n> item=<id>`); `watch_swings` (`DRIVE watch_swings on|off`; then, per
`PlayerArmSwingEvent` of his while on, `SWING kind=arm shot=none`: `SelfTestStrike.swingLine`, no shot live; **the line
carries no tick**); `tell` (`TELL <text>`, and the chat it sends returns as `REPLY "<text>" [gold]`); the notice (above).

**PREDICTED:**
1. `REPLY "1/<m> uses left (damage <m−1>) -- BROKEN" [yellow]`, **with `m − 1` = `Durability.clamp(9999, m)`**: for the
   iron sword's maximum 250, **`1/250 … (damage 249)`** (`DurabilityTest.clampNeverReachesTheMaximum…`: `249 =
   clamp(9999, 250)`). *The 250 itself is vanilla's iron sword maximum, the test's constant, not read off a 26.3 item:
   bound by `-- BROKEN` and `1/`; `m` REPORTED.*
2. `HELDID slot=0 item=iron_sword`.
3. **The instrument's control:** `TELL LEFT-CLICK ONCE, …` followed by **`REPLY "LEFT-CLICK ONCE, … says DONE." [gold]`**
   (see *THE REPLY INSTRUMENT*).
4. **BOUND: exactly one `REPLY "Your weapon is broken -- repair it before using it." [gray]`** in the 300-tick wait,
   after the TELL's REPLY (the seat's ruling: the 26.3 client sends ONE punch per press in air, READ
   `Minecraft.startAttack`; one punch raises one `PlayerArmSwingEvent(HAND)`, READ `handlePunch`; for a sword the
   one line its listener writes is this notice, the "cast" of this row). `BrokenNotice` is throttled to one per 40 ticks
   (`THROTTLE_TICKS`), the throttle starting clear (the row's `clear_state` clears the tracker it lives in), so the
   notices are at most one per 40 ticks of presses.
5. **LOGGED, NOT BOUND (the seat's ruling): the count of `SWING kind=arm shot=none` lines between `DRIVE watch_swings on`
   and `DRIVE watch_swings off`.** With one press, one is expected; any other count is reported with the notices beside
   it. **Their TICKS cannot be logged with the existing tooling** (the SWING line carries none; the log's time is to the
   second): reported as the log's seconds only. *(The seat asked for their ticks: not followable without a code change;
   GATE-paper-26.3-notes.md.)*
6. **Named absences in the row:** no `PLAYERHIT` line; no `REPLY` naming a cooldown or mana.
7. `HELDID slot=0 item=iron_sword` again at the end (nothing he did moved the sword).
**The wait:** 300 ticks reach only: his `SWING` lines, the notice's REPLY, the sidebar's `SIDEBAR sent` lines (any; not
read), regeneration's HEALED lines (not read).
*If the rule is deleted (#437 reverted to the packet listener, which on 26.3 never fires: S1):* the SWING lines still
appear (the watch is `RpgListeners`'), **and no broken notice** — the discriminator.
**AUTO-PARTIAL:** the server half (event to notice) is read here; what his client sent and drew is his.

### LC2 — THE SAME WEAPON, DRIVEN BY THE SELFTEST'S LEFT CLICK

**SOURCE ROW:** the `reload:` presses of GATE-tools BL3RAR's family (GATE-blaze-lantern BL6, GATE-mini-golem MG7,
GATE-held-target S4: `DRIVE reload held=<id>` then the weapon's own lines). **The writers, READ:** `SelfTestDrivers`
`RELOAD` → `run.log("DRIVE reload held=" + itemId(…))`, then `run.leftClick()` = `WeaponLeftClickListener::swing`
(bound in `RpgPlugin`, `WeaponLeftClickWiringTest`) = `onSwing`, the same body the event handler calls.

**PREDICTED:**
1. The durability REPLY as LC1's 1; `HELDID slot=0 item=iron_sword`.
2. **`DRIVE reload held=iron_sword`**, then **exactly one `REPLY "Your weapon is broken -- repair it before using it."
   [gray]`** (the throttle cleared by the row's `clear_state`; LC1's last notice is at least 50 ticks earlier in any case).
3. **Named absence: no `SWING kind=arm` line between `DRIVE watch_swings on` and `off`** (the driver raises no event: it
   calls the method). This is what tells LC2's reading from LC1's.
*If the rule is deleted (the listener never built):* the reload logs that it drove nothing (`SelfTestService`'s unbound
route), and no notice.

### DM1 — HIS HIT OUT: AN IRON SWORD ON A NoAI COW (copied from GATE-undead-melee UM3, its aimed swing)

**SOURCE:** UM3 PASS (the seat's ruling on the boot of `1f93b036`, 2026-11-29). Changed from the source: the cow stands
east at 3 (UM3: north at 3, from G) and he faces east; the Build-screen and Hunger steps (other clauses of UM3) are not
copied. **The writers, READ:** `attack` (`DRIVE attack Player#attack target=<uuid> cow d=… charge=… attack_damage=…`,
then `p.attack(e)`); the hit: `RpgListeners.onPlayerMeleeAttack` (cause `ENTITY_ATTACK`) → `WeaponFire.landVanillaMelee`
→ `PLAYERHIT caster=<him> source=iron_sword/left_click target=<C> cow element=kinetic sent=%.3f crit=%s
triggerScore=%d` (`TracedHit.line`, under mobtrace: the setup's `trace: on`); `probe` (`PROBE tag=dm1c <C> cow
customHP=<c>/<m> …`).

**THE SUM, EVERY TERM** (`UndeadMeleeGateArithmeticTest.theSwingOnTheCow`, executed green on this head: GATE-paper-26.3-notes.md):
`sent = HitDamage.dealt(hitBase(GearScore.scaledDamage(23, 100), 0, 0 + LevelBonus.at(1).weaponDamage()), 1.0, NO_CRIT)`
= **23.000**: amount 23 (`iron_sword.yml` `attack_damage`), score 100 (staged), enchant multiplier 1.0 (`rpg enchant
clear`: none active), class bonus 0 (nothing worn grants it), level bonus at level 1 **0** (`hisMaxAndLevelAtOne`),
charge 1.0 (a full 40-tick charge), crit 1.0 (staged away: `rpg critchance -1`, the fixture in the off hand). The cow's
max **50.000** (`theBodiesMaxes`: `MobScaling.maxHealth(10.0, false, false, 100)`), its defence 0 (INFERRED, as UM3: no
test asserts it).

**PREDICTED:**
1. `PROBE tag=dm1c <C> cow customHP=50.000/50.000 … d=3.000`.
2. `HELDID slot=0 item=iron_sword`.
3. **Exactly one `PLAYERHIT … source=iron_sword/left_click target=<C> cow element=kinetic sent=23.000 crit=false
   triggerScore=100`** after `DRIVE attack`.
4. `PROBE tag=dm1c <C> cow customHP=27.000/50.000` (`50 − 23`, the same test).
**[26.3: `Player#attack` (A120) CHANGED, read "SAME in fact" (`onAttack` at offset 124, `PrePlayerAttackEntityEvent`
unchanged); `CraftLivingEntity#attack` (B096) SAME; the damage event's default cause `ENTITY_ATTACK` (D113) SAME in fact;
`hurtServer` (S7) CHANGED. Night (18000) covers the daylight rule. J4 (26.3: drop, use and interact now reset the
charge): this row neither drops, uses nor interacts between its `hold` and its `attack`, so the 40-tick charge stands.]**
*If the rule is deleted (the rider does not land the payload):* no PLAYERHIT; the cow loses vanilla's hit, not 23.

### DM2 — A MOB'S HIT IN: ONE SCRIPTED mob_attack BY A NoAI ZOMBIE (copied from GATE-summoner SM3AR, its HURT half)

**SOURCE:** SM3AR READ AS PREDICTED on the boot of `732c4e02` (2026-11-25). Changed from the source: no Bone Whistle
(SM3AR's summon half); `PersistenceRequired`, `Silent` added; difficulty normal (the source's easy is not a term, READ).
**The writer, READ:** `SelfTestBlast.hurtLine`: `HURT before=%.3f after=%.3f defense=%.3f dealer=%s dealerType=%s`
(` attack=`, ` cause=` suffixes only when non-null), from `SelfTestRun.hurt` (fed by `SelfTestDamageTap`).

**PREDICTED:**
1. `PROBE tag=dm2z <Z> zombie … d=3.000` (its health REPORTED).
2. **Exactly one `HURT before=0.010 after=0.010 defense=0.000 dealer=<Z> dealerType=zombie`** after the `damage` CMD
   (S-1: `MobScaling.attackDamage(0.002, false, true, 100)` = 0.01; `Defense.applyDefense(0.01, 0)` = 0.01, printed
   `0.010`; GATE-paper-26.3-notes.md §1). Any suffix REPORTED. **The `damage` command's own reply is REPORTED** (never a fraction).
3. `SELF …` (the probe): alive (a health figure witnesses only that).
**[26.3: S7 — `LivingEntity#hurtServer` restructured (`invulnerableTime` → `damageCooldownTime`, the event and
`actuallyHurt` calls moved); its first check and, per the account's hand reads, its window and the damage event's place
SAME; `Player#hurtServer` (A013) byte-identical. This is the row that witnesses hurtServer for a hit IN. J3 (a refused
in-window hit now blocks with an item) is not reached: his only hit.]**
*If the rule is deleted (the mob's stat not priced):* `before=` reads vanilla's tokened amount, not 0.010.

### SM1 — ONE SMITHING UPGRADE (copied from GATE-tools TL3, VERBATIM: its 27 steps diffed EQUAL, GATE-paper-26.3-notes.md)

**SOURCE:** TL3 PASS (GATE-tools, the seat's rulings on the boot of `36dd94e4`, 2026-12-02). **The writers, READ:** as
GATE-tools TL3 (`RpgCommand.enchant`, `rpg durability set`, `SelfTestDrivers.vanillaUse`'s netherite arm and `offer`,
`RpgListeners.onPrepareSmithing` → `ToolItems.upgrade` → `GearItems.carryInstanceData`).

**PREDICTED (each figure `ToolsGateArithmeticTest.tl3_theOfferWhole_theCarryAsEquality_andThePlainControl`, green on
this head):**
1. The staging replies: `Enchant data cleared -- both keys removed.`, `Slot 0 candidate 0: Unbreaking (locked).`, `Slot
   0: Unbreaking unlocked to II.`, `Slot 0 active: Unbreaking II<suffix>` (suffix REPORTED); `1424/1561 uses left
   (damage 137)` REPORTED.
2. `HELD diamond_pickaxe DIAMOND_PICKAXE x1 name="Diamond Pickaxe" [white, green] italic lore=["Unbreaking II" [gray];
   "" []; "Uncommon Pickaxe" [green]]`.
3. **THE OFFER: `VANILLA use=netherite input=diamond_pickaxe result=NETHERITE_PICKAXE x1 id=netherite_pickaxe
   wear=137/2031 enchant_data=v1;unbreaking=2:0 rolled=true name="Netherite Pickaxe" [white, green] italic
   lore=["Unbreaking II" [gray]; "" []; "Uncommon Pickaxe" [green]] input_wear=137/1561
   input_enchant_data=v1;unbreaking=2:0 input_rolled=true`.** **The result id, and the carried instance data read as
   EQUALITY on this one line:** `enchant_data` = `input_enchant_data`, `rolled` = `input_rolled`, damage 137 = 137.
   *(1561 and 2031 are READ maxima typed as the test's constants; `ToolMaterial#<clinit>` SAME on 26.3, A038.)*
4. **The control:** `VANILLA use=netherite input=plain:diamond_pickaxe result=NETHERITE_PICKAXE x1 id=none wear=0/2031
   enchant_data=null rolled=false name=<REPORTED> lore=[] input_wear=0/1561 input_enchant_data=null input_rolled=false`.
5. `INVENTORY diamond_pickaxe slots=[<his held slot>x1]`, `INVENTORY netherite_pickaxe slots=[]`. **Named absence: no
   `SMITH took` line.**
**[26.3: H15 — `CraftEventFactory#callPrepareSmithingEvent` CHANGED: the event's result is now built with
`CraftItemStack.asBukkitMirror`, not `asCraftMirror`; CHANGED, unread in effect. Clauses 3 and 4 read exactly that
object (our HIGH listener sets it; the control leaves vanilla's). `SmithingMenu#createResult` and `#onTake` SAME. The
control's "vanilla copies the base's components" (`TransmuteRecipe.createWithOriginalComponents`) was READ on 26.1.2
and is NOT in the 26.3 account.]**
*If the rule is deleted (the carry):* `enchant_data=null` beside `input_enchant_data=v1;unbreaking=2:0`.

### SU1 — THE SUMMON GOAL'S EVERY-OTHER-TICK AND ONE SENTRY BURST (copied from GATE-tools BL3RAR, VERBATIM: 21 steps diffed EQUAL)

**SOURCE:** BL3RAR PASS (GATE-tools, boot `36dd94e4`). **The writers, READ:** `SummonSentryGoal.tick` → `SummonTrace.sentry`
(`SUMMON sentry … reason=… tick=<Bukkit.getCurrentTick()>`), `SummonTrace.shot` (`SUMMON shot %s victim=%s n=%d/%d
burst=%d aim=… tick=%d`), `SummonTrace.burstEnd` (a burst cut short only), `SummonTrace.hit` (`SUMMON hit … authored=%.3f
score=%d sent=%.3f … element=%s tick=%d`), `DotTick.line` (`DOTTICK … status=scorch … sent=%.3f cap=%.3f tick=%d`),
`probe_summon`, `probe`.

**PREDICTED** (U the cast's `COOLDOWN start … tick=U`; S = U + 10 the mob's summon; each figure
`ToolsGateArithmeticTest.bl3rar_everyShotTheWaitsReach_andTheHealthWithScorch` and
`ToolsGateScorchScheduleTest.threeBurnsBeforeTheRead_theFourthAfter_atEveryFlightAndBothParities`, green on this head;
**they read GATE-tools.yml's waits, which SU1's equal**):
1. **`SUMMON sentry … target=<b3a> … reason=acquired:nearest tick=A`, A ∈ [S, S + 1]** — the goal's first decision that
   sees its mob, on an every-other-tick goal.
2. **EVERY SHOT THE WAITS REACH, SIX:** `SUMMON shot … victim=<b3a> n=1/3 burst=A … tick=A`, `n=2/3 … tick=A+4`, `n=3/3 …
   tick=A+8`; `n=1/3 burst=A+50 … tick=A+50`, `n=2/3 … tick=A+54`, `n=3/3 … tick=A+58`. **The burst's spacing: 4 and
   4; the bursts 50 apart.** Every `at=` y `203.26` (BL3RAR's reading; REPORTED here: F's y is the pad's).
3. **THE EVERY-OTHER-TICK READ: every `SUMMON sentry` and `SUMMON shot` tick in the row has the PARITY of A** (BL3RAR
   read 16375 … 16449, all odd; the test steps its clock `t += 2`, which is the premise, not a measurement).
4. Six `SUMMON hit … victim=<b3a> authored=30.000 score=120 sent=36.000 … element=fire`, each its shot + a few (REPORTED;
   4 on both BL3RAR boots).
5. Three `DOTTICK … status=scorch … sent=18.000` on b3a, at H1 + 20, + 40, + 60.
6. At S + 74: **`PROBE tag=b3a … customHP=730.000/1000.000`**; `SUMMONPROBE weapon=blaze_lantern … alive=true`.
7. After the kill: one `SUMMON sentry … target=none …`; **named absence: no `SUMMON shot`, `SUMMON hit` or `DOTTICK` on
   b3a after the read.**
**[26.3: the goal's carriers (`Mob#serverAiStep`, `GoalSelector#tickRunningGoals`, `PaperCustomGoal`,
`Goal#requiresUpdateEveryTick`) diffed SAME; `EntityScheduler`'s next-tick hop (A132 to A135) SAME. Behaviour is this
row's to show.]**
*If the rule is deleted (a goal that ticks every tick):* A = S possible with odd and even ticks mixed; shots at +4 still,
but sentry decisions on both parities.

### WR1 — THE WITHER ROT STRIKE ON THE 5-TICK RECONCILE (copied from GATE-wither-rot WR2; one line added, its level)

**SOURCE:** WR2 PASS (the seat's ruling, 2026-12-03, boot `c321578a`). **One line added at the row's start:** `rpg
playerxp set @s 1 levels` (`ScenarioLint` LEVEL_UNSTAGED: SU1 leaves level 2; WR2 ran at its setup's 1). **The
writers, READ:** `ArmorStrikes.line` (`ARMORSTRIKE player=… tier=… damage=… element=… first=… why=… count=… struck=…
tick=…`), `ArmorStrikeDevCommand` (`STRIKEDEV ready n=<n> tier=<t> last=<l> tick=<now>` / `STRIKEDEV ready none
tick=<now>`), `DotTick.line`, `probe`, `probe_target`, `mob_target`, `probe_armor`.

**PREDICTED** (S the `STRIKEDEV` line's tick; figures `GateWitherRotArithmeticTest.wr2_420_then295_then215_then90`,
`theGs500ZombieHas500`, `theCooldownsAreMultiplesOfThePass…`, green on this head):
1. `DRIVE mob_target <T> tag=wr2t`; `TARGET tag=wr2t <T> type=zombie target=self dead=false`; `PROBE tag=wr2t <T> zombie
   customHP=500.000/500.000 … d=5.000`.
2. `ARMOR slot=HEAD item=netherite_helmet`, `slot=CHEST item=netherite_chestplate` (as WR1/WR2 READ them: `itemId`
   reads no `armor_id`, the note closing WR1), LEGS and FEET empty. **Named absence: no `ARMORSTRIKE` from the
   chestplate's CMD to the `STRIKEDEV` line.**
3. **`STRIKEDEV ready n=40 tier=2 last=<S−260> tick=<S>`.**
4. **Strike 1: `ARMORSTRIKE player=BaronVonYeetus tier=2 damage=80 element=wither first=<T> why=targeting count=1
   struck=<T> tick=<P1>`, with S + 40 ≤ P1 ≤ S + 44** — the strike on the reconcile pass.
5. Five `DOTTICK <T> zombie status=withering applier=<his uuid> sent=25.000 cap=40.000`, 40 apart, the last at most P1 +
   201. The probe at S + 300: **`customHP=295.000/500.000`**.
6. **Strike 2: the same line with `tick=<P1 + 300>` exactly.** Named absence: no `ARMORSTRIKE` between them.
7. Five more `DOTTICK`; the probe at S + 560: **`customHP=90.000/500.000`**. After the armour: **`STRIKEDEV ready none`**.
**[26.3: `CraftScheduler` (the 5-tick reconcile's carrier) diffed SAME. Targeting (`mob_target`, `Mob#setTarget`) and the
DOTTICK clock are not in the account: UNREAD as 26.3 facts, read here as behaviour.]**
*If the clock is deleted:* strike 2 is not exactly 300 after strike 1.

### CG1 — ONE CATALOGUE DISCOVERY BY A SLOT CHANGE (copied from GATE-catalogue CT3, its ask removed)

**SOURCE:** CT3 PASS (GATE-catalogue-2's rulings, boot `8f8b2720`). Changed: the ask removed (this gate's one ask is
PY1's); the counts are 97, not 93 (four Wither Rot pieces since: `CatalogueGateArithmeticTest.ct2_…` asserts 97).
**The writers, READ:** `RpgListeners.onInventorySlotChange` → `Catalogue.possess(…, "slot-change")` → `Catalogue.discover`
→ `CATALOGUE DISCOVERED player=<name> id=<id> via=<via> total=<n>` (`Catalogue.traceLine`) and the chat
`Catalogue.chatLine`; `CatalogueDevCommand` (`CATALOGUE clear was=… now=…`, `CATALOGUE list count=… ids=…`); `dump: menu`.

**PREDICTED** (figures: `CatalogueGateArithmeticTest.ct3_theIronHelmetIsSlot14_andOneFoundIs1Of93`, which asserts
`Discovered 1 / 97` and index 14; `CatalogueDiscoverTest.theChatLine_namesTheItem`; both green on this head):
1. `REPLY "CATALOGUE clear was=<n> now=0" [gray]` (`<n>` his own count, REPORTED; the restore puts his back).
2. The list: **`SLOT 14 GRAY_DYE` named `"???"`**; the footer **`Discovered 0 / 97`**.
3. After the first `rpg give iron_helmet`, within its `wait: 3`: **exactly one `CATALOGUE DISCOVERED
   player=BaronVonYeetus id=iron_helmet via=slot-change total=1`** and **exactly one `REPLY "Added to your Catalogue:
   Iron Helmet" [gray, white]`**.
4. After the second: **no second `CATALOGUE DISCOVERED` line and no second `Added to your Catalogue:` REPLY in the row.**
5. **`REPLY "CATALOGUE list count=1 ids=iron_helmet" [gray]`.**
6. The list: **`SLOT 14 IRON_HELMET`, its name's plain text `"Iron Helmet"`** (styling REPORTED, as GATE-catalogue-2
   ruled the names' form), its lore beginning `"Click for details"`; the footer **`Discovered 1 / 97`**.
**[26.3: H16 `ServerPlayer$2#slotChanged` renames only; the end-of-tick `containerMenu.broadcastChanges` NOT re-read on
26.3 — clause 3's "within its wait: 3" rests on it.]**
*If the rule is deleted (no discovery on arrival):* no DISCOVERED line; clause 6 reads `???` and `0 / 97`.

### PY1 — THE SIDEBAR'S PACKETS; A PYLON PLACED, ITS MARKER AND YAW; THE ONE ASK

**SOURCES:** the sidebar half is GATE-catalogue **SB2R** (PASS, boot `8f8b2720`); the pylon half is GATE-pylons **PY1**
(PASS, boot `1133a459`), placed at F + 4 instead of F so that, back at F, the pylon stands in front of him. **No passed row
read a marker's `billboard=` or `yaw=`** (added by #426 `3bd46400` after PY1's boot; #426 had an empty boot only): those
two fields are read here for the first time, on 26.3.

**The writers, READ:** `SidebarDiff.traceLine` (`SIDEBAR sent player=<name> lines=<n> changed=[…] removed=[…]
tick=<t>`, from `SidebarService`, every 20 ticks, sent through PacketEvents); `probe_sidebar` (`SIDEBAR lines=<n> l0=… …`,
`SidebarService.lastSent`, never sends); `WaypointService.traceLine` (`WAYPOINT placed id=… kind=pylon owner=… at=… uses=…
held=… ticks_left=… instance=… dragon=… tick=…`); `WaypointService.place` (`PYLON placed player=… id=… mana_before=%.3f
mana_after=%.3f replaced=…`); **`WaypointMarkers.ensure`: `MARKER spawned id=%d kind=%s frame=%s label=%s at=%s %.3f %.3f
%.3f model=%s persistent=%s billboard=%s yaw=%.3f tick=%d`, the yaw read back as `frame.getLocation().getYaw()`** after
`d.setRotation(yaw, 0f)` with `yaw = w.place().orElseThrow().yaw()`, the placer's at the placing
(`WaypointPaperTest`); `WaypointDevCommand.probe` (`WAYPOINTPROBE … frames=… labels=… …`); `ask`.

**PREDICTED:**
1. **The sidebar (SB2R's shape):** `SIDEBAR lines=9 … l8="XP: 55" …` at the first probe; `MANA current=<c> max=<m>
   tick=<T>`; then **exactly one `SIDEBAR sent player=BaronVonYeetus lines=9 changed=[8] removed=[] tick=<Q>` with T ≤ Q ≤
   T + 21**, and the second probe's `l8="XP: 91"`. Figures: `CatalogueGateArithmeticTest.sb2r_55Then91`
   (`XpCurve.totalPoints(5, 0.0)` = 55, `(7, 0.0)` = 91); `lines=9` and the index 8 are SB2R's READING (`Sidebar` is
   unchanged since #404, before that boot). **Named absences** between the MANA line and the second probe: no other
   `SIDEBAR sent`; no `changed=` naming a row but 8 (mana refilled first, so the mana line does not move).
   **[26.3: the server's scoreboard packets and `setPlayerBoard` diffed SAME; ours go through PacketEvents 2.14.0: this
   line is the server half. How the client draws it is UNVERIFIED (A012, A106 to A109): `docs/PLAYTEST.md`.]**
2. `rpg mana set 37` → `REPLY Mana set to 37.`; then, in the `pylon place` tick P: **`WAYPOINT placed id=<a> kind=pylon
   owner=BaronVonYeetus at=world <F + (4, 0, 0)> uses=6 held=0 ticks_left=24000 instance=none dragon=false tick=P`**,
   **`PYLON placed player=BaronVonYeetus id=<a> mana_before=37.000 mana_after=0.000 replaced=none`**, and the two
   REPLYs as PY1 read them (`BaronVonYeetus deployed a Pylon.`, `Pylon placed. It used all your mana.`).
3. **`MARKER spawned id=<a> kind=pylon frame=<f> label=<l> at=world <F + (4, 1.2, 0)> model=rpg:waypoint/pylon
   persistent=false billboard=FIXED yaw=-90.000 tick=P+1`.** The yaw is his at the placing: the row's `tp @s ~4 ~ ~ -90 0`
   sets −90 exactly (vanilla `tp` absolute rotation), the book carries it exact (`WaypointBookTest`: `-90f` for a placing
   at −90, executed), and the frame is rotated to it (`WaypointPaperTest`, the source shape). *The read-back
   `getYaw()` through 26.3's `Display` is the new reading.* **[26.3: `Display` CHANGED (interpolation reworked,
   `LinearInterpolationHandler`, a moving `cullingBoundingBox`); `CraftDisplay` SAME.]**
4. The probe at P + 3: **`… pylon=<a> uses=6 ticks_left=23997 at=world <F + (4, 0, 0)> frames=1 labels=1 frames_all=1
   rift=none … channel=none …`** (`PylonsGateArithmeticTest.py1_theProbesFigures`: `23997 = LIFE_TICKS − 3`, `USES = 6`;
   the waits `[40, 3, 3]` there are GATE-pylons.yml's; here the probe is also 3 after the place). `mana=` not bound.
5. **THE ONE ASK, asking one thing:** `ASK 1 question="Is the pylon in front of you its portal model?" answer="<his line>"
   ticks=<t>`. A missing or refused pack shows a stretched purple-and-black cube (READ-M2, 26.1.2 client; on 26.3
   UNVERIFIED: B120). **His "yes" is the only reading of S2** (the pack's 97.1 accepted and our item-model JSON read).
6. Named absences for the row: no `CHANNEL failed`, no `CHANNEL refused`, no `WARN]: [Rpg]`.
*If the rule is deleted (the fixed facing):* `billboard=CENTER` (or the frame turns), and `yaw=` not his.

### j. ROWS FROM PR E: THE SEAT'S RULINGS (2026-12-04), AND WHAT EACH BECAME

The stack under this gate now includes PR E (#440), P1 (#441), P3 (#442) and the comments PR (#443). **None changes an
R0 count:** none touches content or a scenario. P1 touches only the 13 `World.spawnParticle` calls, and no row reads
one. The stack line and R0a's sha are this branch's.

- **J1, the fight's win on 26.3: a SAFETY STOP, listed UNREAD above.** Ben ruled P2 (B) and #445 builds it. Its row
  would copy DA7 (GATE-fight-dragon) and bind:
  - the win recorded once (`FIGHT win`, exactly one);
  - NAMED absences of a second win line, a second death line, a drop line, an XP line, and any HURT with the dragon as
    dealer after the kill's tick;
  - LOGGED only: the phase from `DRAGONPROBE` after the kill. No existing probe reads its position, so its position is
    not logged.

  It is held because DA7 has no executed pre-kill sum, and S-1's worst bound (80.000) exceeds 20.000. The seat rules
  the way forward.
- **J2, the client-load window after entering the fight world: UNREAD above.** There is no instrument for "his client
  reported loaded"; it is owed tooling.
- **J3, the refused in-window hit and item blocking: UNREAD above.** It cannot reach `ShieldBlock` or our shields' wear.
- **J4, the attack-charge reset: a rule, applied.** DM1, the only melee row, neither drops, uses nor interacts before
  its hit. *Its arm-swing reading is not a melee hit.*
- **J5, particle reach: built as #441** (26.1.2's reach restored). It is held by `ParticleForceSourceTest`, and has no
  row. `docs/PLAYTEST.md` carries a line to look at.

## THE OFFLINE R0b

**READ OFFLINE, 2026-12-04**, on `paper/target/rpg-0.1.0-SNAPSHOT.jar` built from a `git archive` of
`fix/phage-readfor-26.3` `f46600a3` (`./mvnw -o clean install` in a scratchpad copy, the whole suite green: core 3151
run / 1 skipped, storage 124, paper 3041, 0 failures): **6 `PRESENT`, 0 `ABSENT`; then 4 `ABSENT`, 0 `PRESENT`; then 3
`PRESENT`; 15 lines**, as predicted. That jar is not the one the boot deploys (the boot builds `gate/paper-26.3`'s head,
which adds no class); the boot's own reading is R0d. **The old-jar control is carried state 9's.**

## FOR THE SEAT, NOT A ROW

- **THE TWO-PLAYER GATE (future):** 26.3 adds a command-spam throttler (`detectCommandRateSpam`, new keys
  `command-spam-threshold-seconds` and `chat-spam-threshold-seconds`, default 10) that kicks with `disconnect.spam` — **but
  not an op** (`PlayerList.isOp`, then `isSingleplayerOwner`, checked first; READ, reads-26.3.md D6). **Ben is op; a
  NON-OP second player typing commands fast would be kicked.** A selftest run issues commands through `performCommand`
  (not the packet path the throttler counts: INFERRED, not READ), but anything the second player types counts. The
  two-player gate must make the second player op, or pace his commands, or read the throttler's counting path first.
- **The swing ticks** (LC1 clause 5) need a tick on the `SWING` line, or a new probe, to be logged: a code change.
- **A client jar for 26.3 now exists** (UNREAD table's note): the 37 client facts can be re-read offline before the next
  gate that depends on one.
- **26.3's `white-list` default is `true`** (D6); `run\server.properties` sets `white-list=false` explicitly. Not a row.
