# GATE-mini-golem R0b (2026-12-01, feat/mini-golem-gate): the deployed jar carries the whistle at 20 s (#387), S1 and the
# shared bolt (#388), the vanguard (#389), the Mini Golem Seeds and its golem (#390), and this gate.
# Prediction: before '--- absent', 14 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 20 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$gate = Bytes 'selftest/GATE-mini-golem.yml'
$ix = Bytes 'selftest/index.yml'
$summon = Bytes 'content/summons/mini_golem.yml'
$whistle = Bytes 'content/weapons/bone_whistle.yml'
$lantern = Bytes 'content/weapons/blaze_lantern.yml'
$wolf = Bytes 'content/summons/bone_whistle_wolf.yml'
$trace = Bytes 'io/github/butterflysmp/rpg/core/summon/SummonTrace.class'
$lint = Bytes 'io/github/butterflysmp/rpg/paper/selftest/ScenarioLint.class'
Entry 'selftest/GATE-mini-golem.yml'
ValueLine $ix '  - mini-golem' 'selftest/index.yml'
Entry 'content/weapons/mini_golem_seeds.yml'
Entry 'content/recipes/mini_golem_seeds.yml'
ValueLine $summon 'kind: vanguard' 'mini_golem.yml (G2: the golem is a vanguard)'
Entry 'content/visuals/mini_golem_bolt_trail.yml'
Entry 'content/visuals/mini_golem_shot.yml'
Entry 'io/github/butterflysmp/rpg/paper/summon/SummonVanguardGoal.class'
Entry 'io/github/butterflysmp/rpg/paper/summon/SummonBolt.class'
Has $trace 'SUMMON stance ' 'SummonTrace.class (G4: the stance line)'
Has $trace 'SUMMON knockup ' 'SummonTrace.class (G6: the knock-up line)'
ValueLine $whistle '    cooldown_ticks: 400' 'bone_whistle.yml (W1: 20 s)'
Has $lint 'type=minecraft:iron_golem' 'ScenarioLint.class (the lint knows the golem)'
ValueLine $gate '  - ask: "1 1200 Did a small Iron Golem stand between you and a zombie, then run in and knock one into the air?"' 'GATE-mini-golem.yml (the one ask)'
'--- absent'
ValueLine $whistle '    cooldown_ticks: 200' 'bone_whistle.yml (the old 10 s is gone)'
'--- controls'
Has $gate "`nMG7:" 'GATE-mini-golem.yml (a line-start needle finds a row that is there)'
ValueLine $wolf 'entity: wolf' 'bone_whistle_wolf.yml (an anchored needle finds a key that is there)'
ValueLine $lantern '    cooldown_ticks: 400' 'blaze_lantern.yml (the absent needle''s own form finds a cooldown line that is there)'
$zip.Dispose()
