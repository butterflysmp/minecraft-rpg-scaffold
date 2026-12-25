# Running the live server

This is for Ben. It covers putting the plugin on a rented panel host, updating it, and what to tell friends.

Every fact about the server says where it comes from:
- **READ** means it was read from the pinned Paper 26.3 build 273 server jar, or from our own code, and the place is named.
- **UNVERIFIED** means nobody has checked it.
- **The two facts about Apex Hosting are the seat's**, taken from Apex's public guides on 2026-12-11. **Nobody has checked
  them on your panel.** They are marked *(Apex guide, UNVERIFIED on your panel)*.

## What you upload: the bundle

CC makes the files with `./scripts/live-bundle.sh`. It builds only from a clean, committed tree, and puts everything in
`live-bundle/`:

| file | what it is |
|---|---|
| `custom.jar` | Paper 26.3 build 273, the exact build the plugin is built against |
| `plugins/rpg-0.1.0-SNAPSHOT.jar` | our plugin |
| `plugins/packetevents-spigot-2.14.0.jar` | PacketEvents 2.14.0. The plugin will not load without it |
| `pack/rpg-pack.zip` | the resource pack |
| `pack/rpg-pack.sha1` | the pack's fingerprint (its SHA-1), one line |
| `SERVER-SETTINGS.txt` | the lines to put in the server's settings |
| `BUNDLE.txt` | which commit this is, and a fingerprint (SHA-256) of every file |

## First setup

1. Stop the server in the panel.
2. Upload `custom.jar` to the server's main folder. In the panel, choose **"Custom Server Jar"** as the server type.
   *(Apex guide, UNVERIFIED on your panel.)* This runs exactly the Paper build we test on, not whichever one the host
   offers.
3. Upload both jars from `plugins/` into the server's `plugins/` folder.
4. Put `pack/rpg-pack.zip` somewhere on the internet that gives a direct download link. The server does not host it.
   *(Apex guide, UNVERIFIED on your panel.)* Copy that link.
5. Open **Config Files, Server Settings** *(Apex guide, UNVERIFIED on your panel)*. Set the lines from
   `SERVER-SETTINGS.txt`. Put your link where it says `<the address of your uploaded rpg-pack.zip>`.
   What the lines do:
   - `resource-pack` is the link, `resource-pack-sha1` is the fingerprint, and `resource-pack-id` names the pack.
     READ: `DedicatedServerProperties`, offsets 935-985.
   - `require-resource-pack=true`: a friend who says no to the pack is disconnected. READ:
     `ServerCommonPacketListenerImpl.handleResourcePackResponse`, offsets 13-64 (playtest-reads M4).
   - `white-list=true` and `enforce-whitelist=true`: only people you add can join, and someone you remove is kicked.
     READ: `white-list` defaults to true and `enforce-whitelist` to false (offsets 770 and 110).
   - `command-spam-threshold-seconds=10` is the server's default (see *Known limits*).
6. Start the server. Add each friend with the console command `whitelist add <their name>`.
   READ: `WhitelistCommand`'s literals, `whitelist`, `add`, `<targets>`.
7. Check the console's startup lines. These are ours:
   - `[Rpg] Build: <commit>`: should match `build=` in `BUNDLE.txt`.
   - `[Rpg] PACK server=set required=true hash=match`: the settings are right. If you see a `PACK` line at WARNING
     instead, it says what is wrong and what to set.
   - `[Rpg] CONTENT follow-jar from=none to=<commit> ...`: the first start writes the game's content files.

## Updating to a new build

1. Get the new bundle from CC.
2. Stop the server.
3. Replace `plugins/rpg-0.1.0-SNAPSHOT.jar` with the new one. Only replace `custom.jar` and PacketEvents if CC says
   they changed. `BUNDLE.txt` lists them.
4. **If `pack_sha1=` in the new `BUNDLE.txt` differs from the old one,** the pack changed:
   - upload the new `rpg-pack.zip`, so the link gives the new file;
   - in Server Settings, change `resource-pack-sha1` to the new fingerprint.

   Those are the two fields. If the link changed too, change `resource-pack` as well.
5. Start the server. Two lines to check:
   - `[Rpg] CONTENT follow-jar from=<old> to=<new> ...`: the content files were brought up to the new build. Files you
     added yourself are left alone, and each is named in a `CONTENT kept unknown=` line.
   - `[Rpg] PACK ... hash=match`: the pack settings match the new build.

## What a restart resets

These live in memory only and are gone after every restart (READ: playtest-reads P9, from `WaypointMarkers`,
`PartyBook` and `RpgPlugin`):
- **pylons**;
- **Rifts**;
- **parties**: friends must make them again;
- **mining patches** (none can be placed on a live server anyway: `/rpg mining` exists only on a dev server).

Everything else is kept on disk: players' profiles, vaults, builds, accessories and discoveries, under `plugins/Rpg/`.

## What friends need

- **Minecraft Java Edition 26.3.** READ: the server jar's `version.json` says `"id": "26.3"`, protocol 777.
- **To accept the pack** when the server asks. With `require-resource-pack=true`, saying no disconnects them. Without
  the pack, the Pylon and Rift markers, the Short Bow, the Withered Shortbow, the Tattered Bow, the Gilded Bow, the Gilded Crossbow, the
  Slingshot, the Gilded Slingshot and the Blast Fungus show as a magenta and black cube. READ: playtest-reads P8, for
  the first five; the two gilded skins (#547 and #548), the Gilded Slingshot (it wears the Slingshot's model), the
  Blast Fungus (2026-12-20, Ben's picture) and the Tattered Bow (2026-12-24) from the pack's own file list. Since 2026-12-20 the plugin's own WARNING
  names the same ten, and a test (`ServerPackCheckTest`) holds its list equal to the pack's.
- **To be on the whitelist** (setup step 6).

## The dev flag: never on a live server

On CC's machine the server is started with `-Drpg.dev=true`. **A live server never sets it.** Nothing in the bundle sets
it, and the panel has nowhere it needs to go. Without it (READ: playtest-reads M5):
- the six dev accessories do not load;
- `/rpg selftest`, `/rpg fight`, `/rpg mining`, `/rpg loot`, `/rpg souls`, `/rpg catalogue`, `/rpg rounds`,
  `/rpg waypoint` and `/rpg strike` refuse or do not exist;
- **content follows the jar.** The setting is `content.follow-jar` in `plugins/Rpg/config.yml`. When it is not written
  there, it is on for a live server and off for a dev server. Write `follow-jar: false` under `content:` only if you
  have edited content files and want no update to replace them.

**An op can still use the op-only `/rpg` commands** (`give`, `spawn`, `cast` and the others in M5), with or without the
flag. Only make yourself an op.

## What to back up

Stop the server first, then copy:
- the world folder (its name is `level-name` in `server.properties`);
- `plugins/Rpg/`: every player's data is in it;
- `server.properties`, `whitelist.json` and `ops.json`.

## Known limits

- **Two players have never been watched together.** Every test so far was one player. Two players hitting one mob is held
  by unit tests only (`MeleeHitsTest`, the two-attacker tests).
- **PvP is as it is** (Ben: *"leave as is right now"*). **A plain swing at another player moves only their vanilla
  hearts**, never our health bar. READ: playtest-reads M2.
  To turn PvP off, use the console command `gamerule pvp false`. READ: the game rule's name is `pvp`, default true
  (`GameRules`, static initialiser offsets 553-563), and `GameRuleCommand` registers each rule's name as a literal with
  a `value` argument (`GameRuleCommand$1.visit`, offsets 0-39). **UNVERIFIED:** whether it holds for every world, or
  only the one it is typed in.
  - **UNVERIFIED:** whether `gamerule pvp false` also stops our own abilities hitting a player. M2 READ that our ability
    damage does not go through the call the rule guards.
- **The command throttle.** A player who is not an op and types about ten commands in a quick burst is kicked for spam.
  READ: playtest-reads M6. The count is built from `command-spam-threshold-seconds`, default 10; each command adds 20,
  and the kick comes at 200. **Setting it to `0` turns the throttle off.** Ops are never throttled. The 10-command figure
  is worked out from those numbers, not measured.

## Not verified

- Every step marked *(Apex guide)*: the custom jar option, Config Files and Server Settings, hosting the zip elsewhere.
- That a 26.3 client accepts our pack's format. READ from the server jar only: both say format 97.1 (playtest-reads M4).
