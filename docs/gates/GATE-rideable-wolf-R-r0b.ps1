# GATE-rideable-wolf-R R0b (2026-12-08, ride/m-gate-r): the deployed jar carries the fix round (ride/i-leap-fix to
# ride/l-probes: the flight's end, one hand and the sweep, the level bite, the sweep probe) and this gate's scenario.
# Prediction: before '--- absent', 10 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 16 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$C = 'io/github/butterflysmp/rpg/core/'
$flight = Bytes ($C + 'summon/SummonLeap$Flight.class')
$bite = Bytes ($C + 'summon/SummonBite.class')
$sweep = Bytes ($P + 'summon/BiteSweep.class')
$loader = Bytes ($P + 'content/SummonLoader.class')
$probe = Bytes ($P + 'selftest/SelfTestRide.class')
$cast = Bytes ($C + 'ability/CastExecutor.class')
$wolf = Bytes 'content/summons/bone_whistle_wolf.yml'
$index = Bytes 'selftest/index.yml'
$scenario = Bytes 'selftest/GATE-rideable-wolf-r.yml'
$previous = Bytes 'selftest/GATE-rideable-wolf.yml'
$golem = Bytes 'content/summons/mini_golem.yml'
Has $flight 'leftGround' 'core SummonLeap$Flight.class (#510, F1: landed only after it has left the ground)'
Has $sweep 'BiteSweep' 'BiteSweep.class (#511, S1-S3: the bite''s sweep on the whistle)'
Has $bite 'LEVEL_EPSILON' 'core SummonBite.class (#512, W1: the bite judged on the level)'
Has $wolf 'vertical: 1.0' 'bone_whistle_wolf.yml (#512, W2: the SEAT PLACEHOLDER)'
Has $loader 'vertical' 'SummonLoader.class (#512, W2: the required bite key)'
Has $probe 'BITESWEEP weapon=' 'SelfTestRide.class (ride/l-probes: the sweep probe''s line)'
Has $wolf 'attack_cadence_ticks: 40' 'bone_whistle_wolf.yml (the bite''s one clock, every probe''s cadence)'
Has $scenario 'RW1R:' 'GATE-rideable-wolf-r.yml (this gate: its first row)'
Has $scenario 'RW7R:' 'GATE-rideable-wolf-r.yml (this gate: its last row)'
Has $index '- rideable-wolf-r' 'index.yml (this gate indexed)'
'--- absent'
Has $bite 'ConeShell' 'core SummonBite.class (#512, W1: the withdrawn cone is no longer called)'
'--- controls'
Has $cast 'ConeShell' 'core CastExecutor.class (the absent needle CAN match: a class that still calls the cone)'
Has $previous 'RW7:' 'GATE-rideable-wolf.yml (the first gate, FROZEN, kept as history)'
Has $golem 'scale: 0.5' 'mini_golem.yml (the golem''s ruled 0.5, unchanged)'
$zip.Dispose()
