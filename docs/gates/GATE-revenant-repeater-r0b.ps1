# GATE-revenant-repeater R0b (2026-11-29, feat/revenant-repeater-gate): the deployed jar carries the stack's content and code.
# GATE-undead-melee-r0b.ps1 is run beside it, unchanged (16 / 3 / 2).
# Prediction: before '--- absent', 13 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 4 ABSENT and 0
# PRESENT; after '--- controls', 2 PRESENT and 0 ABSENT. 21 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$gate = Bytes 'selftest/GATE-revenant-repeater.yml'
$ix = Bytes 'selftest/index.yml'
$w = Bytes 'content/weapons/revenant_repeater.yml'
$bo = Bytes 'content/weapons/boltor.yml'
$lint = Bytes 'io/github/butterflysmp/rpg/paper/selftest/ScenarioLint.class'
$stg = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestStaging.class'
$run = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestRun.class'
Entry 'selftest/GATE-revenant-repeater.yml'
ValueLine $ix '  - revenant-repeater' 'selftest/index.yml'
Entry 'content/weapons/revenant_repeater.yml'
Entry 'content/visuals/revenant_cast.yml'
Entry 'content/visuals/revenant_trail.yml'
Entry 'content/visuals/revenant_impact.yml'
ValueLine $w 'attack_damage: 38' 'revenant_repeater.yml (R1)'
ValueLine $w '      resource: souls' 'revenant_repeater.yml (R2)'
ValueLine $w 'soul_harvesting: 1' 'revenant_repeater.yml (R3)'
ValueLine $w '        lerp: 0.45' 'revenant_repeater.yml (R4)'
Has $lint 'READ_IN_SWING_TICK' 'ScenarioLint.class (K1)'
Has $stg 'DROPS cleared=' 'SelfTestStaging.class (K2: the line)'
Has $run 'clearRowDrops' 'SelfTestRun.class (K2: the row-start removal)'
'--- absent'
Has $w "`nquiver_size:" 'revenant_repeater.yml (R1: no quiver)'
Has $w "`nreload_ticks:" 'revenant_repeater.yml (R1: no reload)'
Has $w "`n      body:" 'revenant_repeater.yml (R5: no arrow)'
Has $w "`n      item:" 'revenant_repeater.yml (R5: no item body)'
'--- controls'
Has $gate "`nUM4R:" 'GATE-revenant-repeater.yml (a line-start needle finds a row that is there)'
ValueLine $bo 'quiver_size: 8' 'boltor.yml (an anchored needle finds a key that is there)'
$zip.Dispose()
