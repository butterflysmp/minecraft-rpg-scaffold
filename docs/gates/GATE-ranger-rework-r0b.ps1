# GATE-ranger-rework R0b (2026-12-05, ranger/h-gate): the deployed jar carries the Ranger rework stack, PRs A to H with
# N2 to N6 (N1 STOPPED: nothing of it to scan).
# Prediction: before '--- absent', 17 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 4 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 26 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$s'" } else { "ABSENT  $label '$s'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$C = 'io/github/butterflysmp/rpg/core/'
$type = Bytes ($C + 'weapon/RangerType.class')
$def = Bytes ($C + 'weapon/WeaponDefinition.class')
$force = Bytes ($C + 'combat/BowForce.class')
$lines = Bytes ($C + 'weapon/WeaponLoreLines.class')
$flight = Bytes ($C + 'combat/ProjectileFlight.class')
$items = Bytes ($P + 'weapon/QuiverItems.class')
$models = Bytes ($P + 'weapon/BowModels.class')
$plumedraw = Bytes ($P + 'weapon/PlumeDraw.class')
$crossbow = Bytes 'content/weapons/crossbow.yml'
$short = Bytes 'content/weapons/short_bow.yml'
$plume = Bytes 'content/weapons/dragons_plume.yml'
$bow = Bytes 'content/weapons/bow.yml'
$model = Bytes 'resourcepack/assets/rpg/items/bow/short_bow.json'
$bowmodel = Bytes 'resourcepack/assets/rpg/items/bow/bow.json'
$scenario = Bytes 'selftest/GATE-ranger-rework.yml'
Has $type 'Magazine Size' 'core RangerType.class (A, N3: the store words)'
Has $def 'does not declare ranger_exception other_ammo' 'core WeaponDefinition.class (A: the type refusals)'
Has $items 'MINT_ROUNDS' 'QuiverItems.class (B: the empty mint)'
Has $force 'draw_ticks must be > 0, got: ' 'core BowForce.class (C: the force)'
Has $bow '  draw:' 'bow.yml (C: the Bow on the engine)'
Has $short 'draw_ticks: 12' 'short_bow.yml (D: a draw bow)'
Has $def 'is a bow and binds no ' 'core WeaponDefinition.class (D: the bow refusal)'
Has $models 'rpg:bow/' 'BowModels.class (E: the model key)'
Has $model '"scale": 0.0833333333' 'short_bow.json (E: its pull frames)'
Has $crossbow 'quiver_size: 5' 'crossbow.yml (F: the magazine)'
Has $bow 'strength: 0.1' 'bow.yml (N2: knockback)'
Has $lines '%.1fs' 'core WeaponLoreLines.class (N3: the draw time)'
Has $flight 'NO_DRAG' 'core ProjectileFlight.class (N4: drag)'
Has $short '      drag: 0.99' 'short_bow.yml (N4: drag)'
Has $plumedraw 'BOWRELEASE player=' 'PlumeDraw.class (N6: the release line)'
Has $scenario 'EX2:' 'GATE-ranger-rework.yml (H: the scenario)'
Has $scenario 'RH1:' 'GATE-ranger-rework.yml (H: the real-hands row)'
'--- absent'
Has $plume '  tap1:' 'dragons_plume.yml (C: the tap bands are gone)'
Has $bow '      type: vanilla' 'bow.yml (C: not vanilla''s shot)'
Has $crossbow '  shot:' 'crossbow.yml (F: not vanilla''s shot)'
Has $bowmodel '"scale"' 'items/bow/bow.json (N5: no model at 20 ticks)'
'--- controls'
Has $crossbow 'attack_damage: 37' 'crossbow.yml (Ben''s 37, unchanged)'
Has $plume 'charge_fan: true' 'dragons_plume.yml (its charge stays)'
Has $bow 'attack_damage: 14' 'bow.yml (Ben''s 14, unchanged)'
$zip.Dispose()
