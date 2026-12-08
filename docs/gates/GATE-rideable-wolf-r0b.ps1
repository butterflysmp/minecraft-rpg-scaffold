# GATE-rideable-wolf R0b (2026-12-08, ride/g-gate): the deployed jar carries the rideable-wolf stack (ride/b-wolf-numbers
# to ride/f-drivers: the wolf's numbers and the kinetic whistle, the bite, the leap, the ride, the drivers) and this
# gate's scenario.
# Prediction: before '--- absent', 16 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 3 ABSENT and 0
# PRESENT; after '--- controls', 2 PRESENT and 0 ABSENT. 23 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$C = 'io/github/butterflysmp/rpg/core/'
$wolf = Bytes 'content/summons/bone_whistle_wolf.yml'
$whistle = Bytes 'content/weapons/bone_whistle.yml'
$biteVisual = Bytes 'content/visuals/bone_whistle_bite.yml'
$leapVisual = Bytes 'content/visuals/bone_whistle_leap.yml'
$trace = Bytes ($C + 'summon/SummonTrace.class')
$rides = Bytes ($P + 'summon/SummonRides.class')
$drivers = Bytes ($P + 'selftest/SelfTestRide.class')
$lint = Bytes ($P + 'selftest/ScenarioLint.class')
$index = Bytes 'selftest/index.yml'
$scenario = Bytes 'selftest/GATE-rideable-wolf.yml'
$golem = Bytes 'content/summons/mini_golem.yml'
$previous = Bytes 'selftest/GATE-player-quiver-r.yml'
Has $wolf 'health: 160' 'bone_whistle_wolf.yml (PR 1, N1: Ben''s 160)'
Has $wolf 'damage: 23' 'bone_whistle_wolf.yml (PR 1, N1: Ben''s 23)'
Has $wolf 'scale: 1.6' 'bone_whistle_wolf.yml (PR 1, N2: Ben''s B)'
Has $whistle 'element: kinetic' 'bone_whistle.yml (PR 1, N4: Ben''s Kinetic)'
Has $wolf 'attack_cadence_ticks: 40' 'bone_whistle_wolf.yml (PR 2: the bite''s one clock, Ben''s 2s)'
Has $biteVisual 'bone_whistle_bite' 'bone_whistle_bite.yml (PR 2, B7: the bite''s visual)'
Has $trace 'SUMMON bite ' 'core SummonTrace.class (PR 2, B6: the bite line)'
Has $leapVisual 'bone_whistle_leap' 'bone_whistle_leap.yml (PR 3, L8: the leap''s visual)'
Has $trace 'SUMMON leap-end ' 'core SummonTrace.class (PR 3, L7: the leap-end line)'
Has $wolf 'step_height: 1.0' 'bone_whistle_wolf.yml (PR 4, R8: Ben''s one block)'
Has $trace 'RIDE dismount rider=' 'core SummonTrace.class (PR 4, R15: the dismount line)'
Has $rides 'key.sneak' 'SummonRides.class (PR 4, R14: his own sneak key in the notice)'
Has $whistle 'While riding it:' 'bone_whistle.yml (PR 4, R17: the left click in the saddle)'
Has $drivers 'RIDEPROBE weapon=' 'SelfTestRide.class (PR 5, D1: the ride''s probe)'
Has $scenario 'RW7:' 'GATE-rideable-wolf.yml (this gate: its last row)'
Has $index '- rideable-wolf' 'index.yml (this gate indexed)'
'--- absent'
Has $wolf 'health: 100' 'bone_whistle_wolf.yml (PR 1: the old 100 is gone)'
Has $whistle 'element: nature' 'bone_whistle.yml (PR 1: the old element is gone)'
Has $wolf 'attack_cadence_ticks: 20' 'bone_whistle_wolf.yml (PR 2: the old clock is gone)'
'--- controls'
Has $golem 'scale: 0.5' 'mini_golem.yml (the golem''s ruled 0.5, unchanged)'
Has $previous 'PQ7R:' 'GATE-player-quiver-r.yml (the previous gate, kept as history)'
$zip.Dispose()
