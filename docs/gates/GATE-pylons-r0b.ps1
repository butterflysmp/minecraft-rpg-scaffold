# GATE-pylons R0b (2026-12-03, feat/pylons-gate): the deployed jar carries the stack: the pure book and channel
# (feat/waypoint-book), pylons on the server (feat/pylons), the Rift (feat/rift) and this gate (feat/pylons-gate).
# Prediction: before '--- absent', 30 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 4 ABSENT and 0
# PRESENT; after '--- controls', 4 PRESENT and 0 ABSENT. 40 lines (the two separators included).
# Class bytes are read as Latin-1, so no needle carries the old game's em dash.
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$C = 'io/github/butterflysmp/rpg/core/'
$P = 'io/github/butterflysmp/rpg/paper/'
$gate = Bytes 'selftest/GATE-pylons.yml'
$ix = Bytes 'selftest/index.yml'
$yml = Bytes 'paper-plugin.yml'
$words = Bytes ($C + 'waypoint/WaypointWords.class')
$service = Bytes ($P + 'waypoint/WaypointService.class')
$markers = Bytes ($P + 'waypoint/WaypointMarkers.class')
$dev = Bytes ($P + 'waypoint/WaypointDevCommand.class')
$pack = Bytes ($P + 'mining/MiningPack.class')
$screen = Bytes ($P + 'menu/NexusScreens$Screen.class')
$hub = Bytes ($P + 'menu/NexusMenu.class')
$menu = Bytes ($P + 'menu/RiftsAndPylonsMenu.class')
$fixtures = Bytes ($P + 'fight/FightFixtures.class')
$run = Bytes ($P + 'selftest/SelfTestRun.class')
$plugin = Bytes ($P + 'RpgPlugin.class')
$perms = Bytes ($P + 'command/Permissions.class')
Entry 'selftest/GATE-pylons.yml'
ValueLine $ix '  - pylons' 'selftest/index.yml'
ValueLine $yml '  rpg.command.rifts:' 'paper-plugin.yml (W6: the screen''s node)'
ValueLine $yml '  rpg.command.pylon:' 'paper-plugin.yml (W6: /pylon''s node)'
Entry ($C + 'waypoint/WaypointBook.class')
Entry ($C + 'waypoint/ChannelBook.class')
Has $words ' deployed a Pylon.' 'WaypointWords.class (W6: the old game''s notice)'
Has $words '''s Pylon expires in 5 minutes.' 'WaypointWords.class (W6: the old game''s notice)'
Has $service 'PYLON placed player=' 'WaypointService.class (W2: the placing line)'
Has $service 'CHANNEL complete player=' 'WaypointService.class (W3: the end)'
Has $service 'WAYPOINT %s id=%d kind=' 'WaypointService.class (W1: the book''s trace)'
Has $service 'A Dragon Fight is running or being prepared; no Rift opened.' 'WaypointService.class (W4: one Rift at a time)'
Has $markers 'MARKER spawned id=' 'WaypointMarkers.class (W5: the marker''s line)'
Has $markers 'rpg:waypoint/pylon' 'WaypointMarkers.class (W5: the pylon''s model)'
Has $markers 'rpg:waypoint/rift' 'WaypointMarkers.class (W5: the Rift''s tint)'
Entry 'resourcepack/assets/rpg/items/waypoint/pylon.json'
Entry 'resourcepack/assets/rpg/textures/item/waypoint/pylon_face.png.mcmeta'
Has $pack 'assets/rpg/models/item/waypoint/rift.json' 'MiningPack.class (W5: the pack lists the models)'
Has $dev 'WAYPOINTPROBE player=' 'WaypointDevCommand.class (W7: the probe)'
Has $screen 'rifts' 'NexusScreens$Screen.class (W6: /rifts)'
Has $hub 'Rifts and Pylons' 'NexusMenu.class (W6: Ben''s name on the hub''s button)'
Has $menu 'Uses left: ' 'RiftsAndPylonsMenu.class (W6: the entry''s uses)'
Entry ($P + 'fight/FightCommand$RiftOps.class')
Entry ($P + 'fight/FightFixtures$Entry$Entered.class')
Has $fixtures 'A Rift is open: enter through it' 'FightFixtures.class (ruling (b): enter refused while a Rift is open)'
Has $run ' waypoints=' 'SelfTestRun.class (the restore''s field)'
Has $plugin 'Pylon command /pylon registered as ' 'RpgPlugin.class (W6: /pylon''s labels)'
Has $plugin 'WAYPOINT marker sweep at enable removed=' 'RpgPlugin.class (W5: the enable sweep)'
Has $gate "`nRF1:" 'GATE-pylons.yml (RF1: the Rift)'
Has $gate "`nPY6:" 'GATE-pylons.yml (PY6: the last row, with the ask)'
'--- absent'
Has $menu 'setItemOnCursor' 'RiftsAndPylonsMenu.class (display only: no cursor written)'
Has $menu 'addItem' 'RiftsAndPylonsMenu.class (display only: nothing given)'
Has $gate 'rpg fight enter' 'GATE-pylons.yml (the fight is entered only through the Rift)'
Has $gate 'nothing else writes' 'GATE-pylons.yml (the withdrawn blanket clause)'
'--- controls'
Has $perms 'rpg.command.pylon' 'Permissions.class (the node needle''s function finds a node that is there)'
Has $menu 'setItem' 'RiftsAndPylonsMenu.class (the method needle''s function finds a method the class does call)'
Has $fixtures 'Entered the fight in ' 'FightFixtures.class (enter''s own line, kept)'
Has $gate 'rpg fight rift nodragon' 'GATE-pylons.yml (the clause needle''s function finds a phrase that is there)'
$zip.Dispose()
