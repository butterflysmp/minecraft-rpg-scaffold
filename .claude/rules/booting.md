---
paths:
  - "docs/gates/**"
  - "scripts/**"
---

## BOOTING A GATE — THE BOOTER'S CHECKLIST. THE POINTER IS `CLAUDE.md`'s, UNDER *VERIFICATION*

**This is the account.** It loads when a gate file or a script is open; when you are about to boot and neither is,
open it yourself.

**Every step below is TICKED in the boot's report, one line each, with what it printed. None is remembered.** A step
whose line is missing from the report did not happen.

1. **The seat's word and Ben's.** The seat has diffed the code AND the gate from origin, and approved this boot.
   **Ben has said "ready" in his own words.** Neither stands in for the other.
2. **The heads.** `git ls-remote --heads origin <branch>` equals what the seat diffed. If it has moved, STOP.
2a. **THE LINE-ENDING SWEEP, BEFORE THE BACKUP** (the seat's B1, 2026-12-02). Run `./scripts/check-crlf.sh` on the
   checked-out head, and quote two of its lines in the report: its `control:` line and its `CLEAN` line. Anything but
   `CLEAN` (a MIXED file, or `BLIND` with exit 3) is a STOP: every CR reading the boot or its report takes would be a
   number that is neither. **A bare `CLEAN` without the `control:` line is not the step**, because the script refuses a
   verdict only when its own control fails, and the control line is what shows it ran. *(Until 2026-12-02 the sweep was
   a rule in `verification.md` (its account is now `docs/accounts/verification-accounts.md`) with no named place in a boot, so it was run when someone remembered.)*
3. **The gate's own CARRIED STATE**, in its order (no JVM, the backup and its counts, the config line, the staged or
   absent folders).
   **The tree is clean and pushed before the boot command:** `git status --porcelain` prints nothing, and `git
   rev-parse HEAD` equals `git ls-remote --heads origin <branch>`; both lines go in the report. A note written into the
   gate during the checklist is committed and pushed first, and the seat diffs the new head before the boot: a dirty
   tree boots a jar that is no commit.
4. ***"BOOTING NOW", IN ITS OWN MESSAGE, SENT BEFORE THE BOOT COMMAND IS SENT***, with: **"Ben: do NOT log in until
   I tell you R0 passed."** A message sent in the same turn as the boot command, or after it, does not count: Ben
   can read it only once the server is already up.
5. The boot command (`./scripts/dev-server.sh --refresh-content`), and the gate's REQUIRED deployed lines.
   **The wait for `Done` is matched to a log written after this boot's deploy, never to the first `Done` found:**
   `run/logs/latest.log`'s first line is timestamped after the deployed jar's mtime, and the `Done` read is in that
   file. A `Done` older than the deploy is the previous boot's.
   **AND THE JAR IS NEWER THAN THE BOOT'S OWN START** (the seat's ruling, 2026-12-02). Before the boot command, write
   a start mark the wait can compare against (a scratchpad file created by `touch`, or the console feeder's file of
   step 5a); the wait accepts the deployed jar only when its mtime is NEWER than that mark, and only then reads
   `latest.log`'s first line and matches it to the jar. **Both comparisons go in the report, with their three times:
   the start mark, the jar, the log's first line.** "The log is newer than the jar" alone is not the step: while this
   boot is still building, the OLD log is newer than the OLD jar, and the wait passes on the previous boot.
   > **WHY, 2026-12-02, THE BOOT OF `36dd94e4` (`GATE-tools.md`).** The first `Done` wait matched the previous boot's
   > log (`latest.log` 01:08:53, newer than the previous jar of 01:08:52) while this boot was still building. Nothing
   > was read from it; the wait was redone requiring the jar to be newer than the feed file (06:00:41).
5a. **THE PARSE CHECK, BEFORE "R0 PASSED", WITH 0 PLAYERS ONLINE** (the seat's G3, 2026-11-29). Every distinct command
   the gate sends that no boot has parsed is fed to the server's console and its reply read; **a parse error is an R0
   failure.** The gate file carries the table (each command, and the console line for it) and predicts the replies.
   - **The console is fed from a file:** the boot command is run as `tail -n +1 -f <file> | ./scripts/dev-server.sh
     --refresh-content` (the server's console is its stdin: `exec java … --nogui`), and a line appended to the file is a
     console command.
   - **A vanilla command is checked VERBATIM under the guard: `execute if entity @s run <the command, ~ and all>`** (the
     seat's W3, 2026-11-29). From the console `@s` is no entity, so NOTHING executes; the whole chain is parsed first.
     **No coordinate is substituted:** the string parsed is the string Ben types. READ (javap, the 26.3 server jar,
     re-read 2026-12-05: the same as on 26.1.2): `Vec3Argument.parse` and `BlockPosArgument.parse` take only a `StringReader`, and `WorldCoordinate.parseDouble`
     reads `~` off the reader alone, so a console source parses a `~` or `^` form exactly as a player's does. *(Until
     2026-11-29 this step put absolute coordinates in place of `~`, which checked a different string from the one sent.)*
   - **Bracketed by `say PARSECHECK BEGIN` and `say PARSECHECK END`**, whose `[Server]` lines prove the console was read,
     and **one CONTROL row that must fail to parse** (the form that has failed before). Silence between them is a pass
     only because the control spoke.
   - **A parse proves a command can be read, never that it does what its row intends.**
   > **WHY, 2026-11-28, THE BOOT OF `08e7d273`.** GATE-souls's drop kill `kill @e[type=minecraft:item,x=~-1,…]` had never
   > been parsed by the server before Ben typed the command: a selector's `x` reads a plain double (READ, javap), so it
   > aborted the run in SO1, with Ben logged in. Every unit test was green; nothing offline executes a vanilla command.
6. **R0 read on THIS boot's log**: its `[Rpg] Build:` names the branch's head.
7. ***"R0 PASSED", IN ITS OWN MESSAGE, SENT BEFORE BEN LOGS IN.*** Any R0 not as predicted: STOP, tell the seat, and
   tell Ben NOT to log in.
8. **His login is checked against it:** the first `joined the game` line's time is reported beside the time R0 was
   read. If he joined first, that goes in the gate as a dated note, with whose omission it was.
9. After his `/stop`: the gate's after-run steps, the clean-stop lines, no `java` process left.
9a. **THE CONSOLE FEEDER IS STOPPED, AND READ STOPPED** (the seat's W2, 2026-11-29). Step 5a's `tail -n +1 -f <file>`
   outlives the server: it learns its reader is gone only when it next writes, and nothing more is appended. In Git
   Bash, stop it with **`kill $(ps -e | awk '$NF=="/usr/bin/tail"{print $1}')`**, then the reading that proves none is
   left, in the report beside the `java` line: **`ps -e | awk '$NF=="/usr/bin/tail"' | wc -l` prints `0`.** A count
   above 0 is a feeder still holding the file. **It matches every `tail`, so the booter first stops any `tail` of his
   own** (a log monitor he started to watch the boot), names it in the report, and only then takes the count: the
   count is then of the console feeder alone. *(2026-12-02, `GATE-parties.md`: the count read `2`, and one was CC's
   own `tail -F`, which the count could not separate from the feeder. Until then this line said nothing else in a boot
   runs a `tail`.)*
   > **CONTROLLED 2026-11-29, AND THE FIRST DRAFT FAILED IT.** A scratch `tail -n +1 -f` read `1` live and `0` after the
   > kill. The first draft, `pkill -f` and `ps -ef | grep -c '[t]ail -n +1 -f'`, failed twice: Git Bash has no
   > `pkill`, and `ps -ef` shows the shell's own command line, which contains the pattern, so the grep read 3 live and
   > 4 after. The `awk` reads only the program column.

> **WHY THIS IS A CHECKLIST, 2026-11-18, THE SECOND BOOT OF `GATE-fight-arena.md`.** Steps 4 and 7 were in that
> gate's carried state, in capitals, and both were skipped: the boot command ran in the same turn as the reminder not
> to log in, and Ben was never told R0 passed. **He logged in at 22:08:55, before R0 was read.** The readings stood
> only because every R0 line predated his join (the seat's ruling). **A step that is written down and not ticked is
> a step that is remembered, and this one was not.**

> **THE TWO LINES UNDER STEPS 3 AND 5, 2026-11-23, `GATE-enchant-columns.md`** (accepted as worded by the seat). The
> first boot that day read `Build: 004ba1cc-dirty`: a dated note the seat asked for was written into the gate and not
> committed before the boot, and the boot was void. On the same boot the first `Done` matched was the previous boot's.

> **TWO RULES FROM THE BOOT OF `432d8cd2`, 2026-11-29, `GATE-homing-aim.md` (the seat's ruling on its readings).**
>
> - **"R0 PASSED" IS SENT THE MOMENT THE LAST R0 LINE IS READ, BEFORE ANY TALLYING OR WRITE-UP** (step 7). On that boot
>   R0f was read by 22:20:12 and Ben joined at 22:20:18, while the tally was being written; "R0 passed" went out after.
>   The readings stood because every R0 line predated his join. **If a `joined the game` line precedes ANY R0 line, R0
>   is VOID and the boot is repeated.**
> - **THE LOG IS MATCHED TO THE JAR BEFORE ANY OTHER LINE IS READ, AS A NAMED STEP WITH ITS OWN RECORDED READING** (step
>   5). Read the deployed jar's mtime (`stat` on the file `ls` lists in `run/plugins`, never a glob that may match
>   nothing) and `run/logs/latest.log`'s first-line time; the first must precede the second, and both go in the report
>   before `Done` or any R0 line is read. **On that boot the first wait tested a jar name that does not exist, fell
>   through at once, and read the morning's log** (`Build: 32238adb`), voided by its times before any verdict. It was the
>   fourth time a previous boot's log was nearly read.
