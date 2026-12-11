# GATE-wolf-enchants R0b (2026-12-10, rr/a-gate): the deployed jar carries the whole line this gate re-runs (the wolf's fix
# round, #510 to ride/l-probes; the summoner enchants, #515 and #516; Strength, #518 to #520), the probe_at instrument G1
# reads, and this gate's scenario with its placing lines.
# Prediction: before '--- absent', 14 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 4 PRESENT and 0 ABSENT. 21 lines (the two separators included).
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
$ride = Bytes ($P + 'selftest/SelfTestRide.class')
$enchants = Bytes ($C + 'summon/SummonEnchants.class')
$bond = Bytes ($C + 'summon/SoulBond$Source.class')
$trace = Bytes ($C + 'summon/SummonTrace.class')
$melee = Bytes ($C + 'weapon/MeleeStrength.class')
$jump = Bytes ($C + 'weapon/JumpAttack.class')
$beam = Bytes ($P + 'selftest/SelfTestBeam.class')
$cast = Bytes ($C + 'ability/CastExecutor.class')
$index = Bytes 'selftest/index.yml'
$scenario = Bytes 'selftest/GATE-wolf-enchants.yml'
$wolfr = Bytes 'selftest/GATE-rideable-wolf-r.yml'
$se = Bytes 'selftest/GATE-summon-enchants.yml'
$strength = Bytes 'selftest/GATE-strength.yml'
Has $flight 'leftGround' 'core SummonLeap$Flight.class (#510, F1: landed only after it has left the ground)'
Has $sweep 'BiteSweep' 'BiteSweep.class (#511, S1-S3: the bite''s sweep on the whistle)'
Has $bite 'LEVEL_EPSILON' 'core SummonBite.class (#512, W1: the bite judged on the level)'
Has $ride 'BITESWEEP weapon=' 'SelfTestRide.class (ride/l-probes: the sweep probe''s line)'
Has $enchants 'AtCast' 'core SummonEnchants.class (#515, C2: the three figures captured at the cast)'
Has $bond 'WORLD_OR_SELF' 'core SoulBond$Source.class (#516, S4: the sort of a hit on him)'
Has $trace 'RIDE bond rider=' 'core SummonTrace.class (#516, S8: the redirect line)'
Has $melee 'STRENGTH stamp player=' 'core MeleeStrength.class (#518, ST3: the stamp line)'
Has $jump 'JUMPATTACK cast player=' 'core JumpAttack.class (#519, JA3: the cast line)'
Has $beam 'AT tag=%s %s x=%.3f y=%.3f z=%.3f' 'SelfTestBeam.class (probe_at: the line G1 binds every place from)'
Has $scenario 'RW1R2:' 'GATE-wolf-enchants.yml (this gate: its first row)'
Has $scenario 'RW7R2:' 'GATE-wolf-enchants.yml (this gate: its last row)'
Has $scenario 'execute align xz positioned ~3.7 ~ ~-0.7 run tp @e[tag=t1,distance=..16,limit=1] ~ ~ ~ 90 0' 'GATE-wolf-enchants.yml (G1: a placing line)'
Has $index '- wolf-enchants' 'index.yml (this gate indexed)'
'--- absent'
Has $bite 'ConeShell' 'core SummonBite.class (#512, W1: the withdrawn cone is no longer called)'
'--- controls'
Has $cast 'ConeShell' 'core CastExecutor.class (the absent needle CAN match: a class that still calls the cone)'
Has $wolfr 'RW7R:' 'GATE-rideable-wolf-r.yml (the gate re-run here, FROZEN, kept as history)'
Has $se 'SE5:' 'GATE-summon-enchants.yml (the gate re-run here, kept as history)'
Has $strength 'SG4:' 'GATE-strength.yml (the gate below this one, kept)'
$zip.Dispose()
