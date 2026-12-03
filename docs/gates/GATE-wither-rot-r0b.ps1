# GATE-wither-rot R0b (2026-12-03, gate/wither-rot): the deployed jar carries the stack: a set bonus's pieces and a
# piece's own id (feat/set-bonus-pieces, #428), the Wither Rot set and its strike (feat/wither-rot, #429), and this gate.
# Prediction: before '--- absent', 25 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 5 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 35 lines (the two separators included). (2026-12-03, the seat's
# G1 and G2: + the void box, + the cow sweep's absence; it read 24, 4, 3 and 33 before.)
# Class bytes are read as Latin-1.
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
$gate = Bytes 'selftest/GATE-wither-rot.yml'
$ix = Bytes 'selftest/index.yml'
$set = Bytes 'content/armor/wither_rot.yml'
$strikes = Bytes ($C + 'combat/ArmorStrikes.class')
$bonus = Bytes ($C + 'weapon/ArmorSetBonus$Type.class')
$lore = Bytes ($C + 'weapon/ArmorLoreLines.class')
$hostility = Bytes ($C + 'mob/MobHostility$PvpPath.class')
$driver = Bytes ($P + 'health/ArmorStrikeDriver.class')
$dev = Bytes ($P + 'health/ArmorStrikeDevCommand.class')
$health = Bytes ($P + 'health/PlayerHealthSystem.class')
$loader = Bytes ($P + 'content/ArmorLoader.class')
$plugin = Bytes ($P + 'RpgPlugin.class')
Entry 'selftest/GATE-wither-rot.yml'
ValueLine $ix '  - wither-rot' 'selftest/index.yml'
Entry 'content/armor/wither_rot.yml'
Entry 'content/visuals/wither_rot_bolt.yml'
Entry 'content/visuals/wither_rot_strike.yml'
ValueLine $set '    id: wither_rot_chestplate' 'wither_rot.yml (A1: an id of its own)'
ValueLine $set '    defense: 18' 'wither_rot.yml (A1: Ben''s 18)'
ValueLine $set '  - type: strike' 'wither_rot.yml (A3: the kind)'
Entry ($C + 'weapon/ArmorStrike.class')
Entry ($C + 'combat/PlayerHits.class')
Has $strikes 'ARMORSTRIKE player=' 'ArmorStrikes.class (A5: the trace line)'
Has $bonus 'STRIKE' 'ArmorSetBonus$Type.class (A3: the type)'
Has $lore ' Strike: ' 'ArmorLoreLines.class (A3: the tooltip line)'
Has $lore 'Set Bonus (' 'ArmorLoreLines.class (A2: the header per count)'
Has $hostility 'ARMOR_STRIKE' 'MobHostility$PvpPath.class (A4: the strike''s path)'
Has $loader 'whose pieces is not a whole number' 'ArmorLoader.class (A2: pieces: refused by name)'
Has $loader 'has a blank ''id:''' 'ArmorLoader.class (A1: id: refused blank)'
Has $driver 'presentAlong' 'ArmorStrikeDriver.class (A6: the bolt)'
Has $dev 'STRIKEDEV ready ' 'ArmorStrikeDevCommand.class (the staging line)'
Has $health 'bindArmorStrikes' 'PlayerHealthSystem.class (the pass asks the strike)'
Has $plugin 'Expected 32 pieces from eight tier files.' 'RpgPlugin.class (the empty-armor warning, recounted)'
Has $plugin 'ArmorStrikeDevCommand' 'RpgPlugin.class (/rpg strike registered)'
Has $gate "`nWR6:" 'GATE-wither-rot.yml (WR6)'
Has $gate "`nWR-LOOK:" 'GATE-wither-rot.yml (the last row, with the ask)'
Has $gate 'preflight_void: "-28 -28 48 28 -8 8"' 'GATE-wither-rot.yml (G2: the void box bounds the chain)'
'--- absent'
Has $gate 'type=minecraft:cow,distance=..64' 'GATE-wither-rot.yml (G1: no cow sweep beyond the run''s tag)'
Has $driver 'strikeLightning' 'ArmorStrikeDriver.class (no vanilla lightning bolt)'
Has $driver 'ArmorStand' 'ArmorStrikeDriver.class (no stand)'
Has $plugin 'Expected 28 pieces from seven tier files.' 'RpgPlugin.class (the old count)'
Has $gate 'nothing else writes' 'GATE-wither-rot.yml (the withdrawn blanket clause)'
'--- controls'
Has $driver 'applyDamage' 'ArmorStrikeDriver.class (the method needle''s function finds a call the class does make)'
Has $plugin 'Expected 32 pieces' 'RpgPlugin.class (the text needle''s function finds a string that is there)'
Has $gate 'rpg strike ready 40' 'GATE-wither-rot.yml (the clause needle''s function finds a phrase that is there)'
$zip.Dispose()
