# GATE-blaze-lantern R0b (2026-12-01, feat/blaze-lantern-gate): the deployed jar carries the Blaze Lantern (#383, #384) and
# this gate. GATE-tomes-2-r0b.ps1 and GATE-tomes-r0b.ps1 are run beside it: their counts stand (nothing they read moved).
# Prediction: before '--- absent', 12 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 18 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$gate = Bytes 'selftest/GATE-blaze-lantern.yml'
$ix = Bytes 'selftest/index.yml'
$summon = Bytes 'content/summons/blaze_lantern_blaze.yml'
$wolf = Bytes 'content/summons/bone_whistle_wolf.yml'
$trace = Bytes 'io/github/butterflysmp/rpg/core/summon/SummonTrace.class'
$drivers = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestDrivers.class'
$lint = Bytes 'io/github/butterflysmp/rpg/paper/selftest/ScenarioLint.class'
Entry 'selftest/GATE-blaze-lantern.yml'
ValueLine $ix '  - blaze-lantern' 'selftest/index.yml'
Entry 'content/weapons/blaze_lantern.yml'
ValueLine $summon 'kind: sentry' 'blaze_lantern_blaze.yml (M2: the Blaze is a sentry)'
Entry 'content/visuals/blaze_lantern_bolt_trail.yml'
Entry 'content/visuals/blaze_lantern_shot.yml'
Entry 'io/github/butterflysmp/rpg/paper/summon/SummonSentryGoal.class'
Has $trace 'SUMMON sentry ' 'SummonTrace.class (M3: the sentry line)'
Has $trace ' dropped_seen=' 'SummonTrace.class (BL5: the last sight of a dropped target)'
Has $drivers 'scaleOf' 'SelfTestDrivers.class (BL1: SUMMONPROBE reads the scale)'
Has $lint 'type=minecraft:blaze' 'ScenarioLint.class (the lint knows the Blaze)'
ValueLine $gate '  - ask: "1 1200 Did a small Blaze stay beside you and fire three bolts at a time?"' 'GATE-blaze-lantern.yml (the one ask)'
'--- absent'
Entry 'content/recipes/blaze_lantern.yml'
'--- controls'
Has $gate "`nBL9:" 'GATE-blaze-lantern.yml (a line-start needle finds a row that is there)'
ValueLine $wolf 'entity: wolf' 'bone_whistle_wolf.yml (an anchored needle finds a key that is there)'
Entry 'content/recipes/bone_whistle.yml'
$zip.Dispose()
