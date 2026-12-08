# GATE-player-quiver R0b (2026-12-07, quiver/j-gate): the deployed jar carries the player's quiver stack (quiver/a to
# quiver/h: the Slingshot's speed, the Dev Bow deleted, his quiver in the profile, core and paper, Expanded Quiver on the
# leggings, Extended Mag, the Chainmail reload) and this gate's scenario.
# Prediction: before '--- absent', 13 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 2 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 20 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$C = 'io/github/butterflysmp/rpg/core/'
$S = 'io/github/butterflysmp/rpg/storage/'
$slingshot = Bytes 'content/weapons/slingshot.yml'
$devBow = Bytes 'content/weapons/dev_long_bow.yml'
$profile = Bytes ($S + 'PlayerProfile.class')
$playerQuiver = Bytes ($C + 'weapon/PlayerQuiver.class')
$playerQuivers = Bytes ($P + 'weapon/PlayerQuivers.class')
$quivers = Bytes ($P + 'weapon/Quivers.class')
$expanded = Bytes 'content/enchants/expanded_quiver.yml'
$extended = Bytes 'content/enchants/extended_mag.yml'
$setType = Bytes ($C + 'weapon/ArmorSetBonus$Type.class')
$chainmail = Bytes 'content/armor/chainmail.yml'
$index = Bytes 'selftest/index.yml'
$scenario = Bytes 'selftest/GATE-player-quiver.yml'
$previous = Bytes 'selftest/GATE-ammo-tooltip-r.yml'
$boltor = Bytes 'content/weapons/boltor.yml'
Has $slingshot 'speed: 0.5' 'slingshot.yml (PR 1, S1: half a bow''s velocity)'
Has $profile 'withQuiver' 'storage PlayerProfile.class (PR 3, Q5: his quiver in the profile)'
Has $playerQuiver 'roundsNeeded' 'core PlayerQuiver.class (PR 4: his quiver in core)'
Has $playerQuivers 'QUIVER seed player=' 'PlayerQuivers.class (PR 5: the seed line)'
Has $playerQuivers 'QUIVER save player=' 'PlayerQuivers.class (PR 5: the save line)'
Has $quivers 'QUIVER spend player=' 'Quivers.class (PR 5: the spend line)'
Has $quivers 'QUIVER reload player=' 'Quivers.class (PR 5: the reload line)'
Has $expanded 'armor_slot: legs' 'expanded_quiver.yml (PR 6, E1: on the leggings)'
Has $extended 'effect: magazine_size' 'extended_mag.yml (PR 7, M1: the new enchant)'
Has $setType 'RELOAD_TIME_PERCENT' 'core ArmorSetBonus$Type.class (PR 8, C1: the new set-bonus type)'
Has $chainmail 'type: reload_time_percent' 'chainmail.yml (PR 8, C1: the set''s reload cut)'
Has $scenario 'PQ7:' 'GATE-player-quiver.yml (this gate: its last row)'
Has $index '- player-quiver' 'index.yml (this gate indexed)'
'--- absent'
Has $devBow 'dev_long_bow' 'dev_long_bow.yml (PR 2, D1: the Dev Bow deleted; the file itself is gone)'
Has $chainmail 'type: quiver_size_percent' 'chainmail.yml (PR 8: the old quiver bonus is gone from the set)'
'--- controls'
Has $setType 'QUIVER_SIZE_PERCENT' 'core ArmorSetBonus$Type.class (C2: the old type kept, no shipped user)'
Has $boltor 'quiver_size: 8' 'boltor.yml (the Boltor''s ruled 8, unchanged)'
Has $previous 'RE1:' 'GATE-ammo-tooltip-r.yml (the previous gate, kept as history)'
$zip.Dispose()
