# GATE-undead-melee R0b (2026-11-29, feat/undead-melee-gate): the deployed jar carries the stack's content and code.
# GATE-souls-2-r0b.ps1 is run beside it, unchanged (7 / 2 / 2).
# Prediction: before '--- absent', 16 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 3 ABSENT and 0
# PRESENT; after '--- controls', 2 PRESENT and 0 ABSENT. 23 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$gate = Bytes 'selftest/GATE-undead-melee.yml'
$ix = Bytes 'selftest/index.yml'
$hv = Bytes 'content/abilities/harvester.yml'
$hu = Bytes 'content/abilities/hunger.yml'
$th = Bytes 'content/aspects/thrash.yml'
$cell = Bytes 'content/builds/melee_undead.yml'
$ce = Bytes 'io/github/butterflysmp/rpg/core/ability/CastExecutor.class'
$souls = Bytes 'io/github/butterflysmp/rpg/core/souls/Souls.class'
$crit = Bytes 'io/github/butterflysmp/rpg/paper/health/CritModifierItems.class'
$mh = Bytes 'io/github/butterflysmp/rpg/core/mob/MobHostility$PvpPath.class'
Entry 'selftest/GATE-undead-melee.yml'
ValueLine $ix '  - undead-melee' 'selftest/index.yml'
Entry 'content/fragments/fragment_soul_vessel.yml'
Entry 'content/fragments/fragment_reaper.yml'
Entry 'content/visuals/harvester_burst.yml'
Entry 'content/visuals/hunger_cast.yml'
Entry 'content/visuals/thrash_burst.yml'
ValueLine $hv '  amount: all' 'harvester.yml (U3: a cost of all)'
ValueLine $hv '  type: consumed_burst' 'harvester.yml (U3)'
ValueLine $hu '  type: devour' 'hunger.yml (U4)'
ValueLine $th 'target: sunder' 'thrash.yml (U5)'
ValueLine $cell 'element: undead' 'melee_undead.yml (U6)'
Has $ce 'HUNGER take victim=' 'CastExecutor.class (U4: the take line)'
Has $ce 'HARVESTER cast player=' 'CastExecutor.class (U3: the cast line)'
Has $mh 'CONSUMED_BURST' 'MobHostility$PvpPath.class (U3)'
Has $crit 'GOLD_NUGGET' 'CritModifierItems.class (W1: the fixture off a claimed material)'
'--- absent'
Has $souls 'elementBaseSources' 'Souls.class (U2: the undead base, deleted)'
Has $gate 'after: ' 'GATE-undead-melee.yml (a chained row, SELF_STAGED)'
Has $crit 'GOLDEN_SWORD' 'CritModifierItems.class (W1: the old fixture material)'
'--- controls'
Has $gate "`nUM1:" 'GATE-undead-melee.yml (a line-start needle finds a row that is there)'
ValueLine $th 'display_name: "<dark_green>Thrash</dark_green>"' 'thrash.yml (an anchored needle finds a key that is there)'
$zip.Dispose()
