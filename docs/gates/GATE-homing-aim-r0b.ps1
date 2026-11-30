# GATE-homing-aim R0b (2026-11-29, feat/homing-aim-gate): the deployed jar carries H1 to H3 and this gate.
# GATE-revenant-repeater-r0b.ps1 is run beside it, unchanged (13 / 4 / 2).
# Prediction: before '--- absent', 7 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 2 PRESENT and 0 ABSENT. 12 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$gate = Bytes 'selftest/GATE-homing-aim.yml'
$ix = Bytes 'selftest/index.yml'
$snap = Bytes 'io/github/butterflysmp/rpg/core/combat/CombatantSnapshot.class'
$flight = Bytes 'io/github/butterflysmp/rpg/core/combat/ProjectileFlight.class'
$bc = Bytes 'io/github/butterflysmp/rpg/paper/adapter/BukkitCombatant.class'
$cs = Bytes 'content/weapons/crystal_shard_staff.yml'
$rr = Bytes 'content/weapons/revenant_repeater.yml'
Entry 'selftest/GATE-homing-aim.yml'
ValueLine $ix '  - homing-aim' 'selftest/index.yml'
Has $snap 'bodyAimPoint' 'CombatantSnapshot.class (H1: the aim point)'
Has $flight 'bodyAimPoint' 'ProjectileFlight.class (H1: the steer asks it)'
Has $flight 'HOMING hit shooter=' 'ProjectileFlight.class (H3: the trace)'
Has $bc 'getBoundingBox' 'BukkitCombatant.class (H1: the height read at capture)'
Has $cs 'SINCE H1 (2026-11-29)' 'crystal_shard_staff.yml (the corrected comment)'
'--- absent'
Has $cs "and aims at the mob's feet (the old one: its middle)." 'crystal_shard_staff.yml (the falsified comment)'
'--- controls'
Has $gate "`nHA5:" 'GATE-homing-aim.yml (a line-start needle finds a row that is there)'
ValueLine $rr '        lerp: 0.45' 'revenant_repeater.yml (an anchored needle finds a key that is there; H2: unretuned)'
$zip.Dispose()
