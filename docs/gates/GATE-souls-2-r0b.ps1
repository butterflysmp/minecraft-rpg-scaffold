# GATE-souls-2 R0b (2026-11-29, feat/souls-gate): the deployed jar carries GATE-souls-2 (the drop kills in the form READ to
# parse) and G4's comment. GATE-souls-r0b.ps1 is run beside it, unchanged (22 / 6 / 2).
# Prediction: before '--- absent', 7 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 2 ABSENT and 0 PRESENT;
# after '--- controls', 2 PRESENT and 0 ABSENT. 13 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$g2 = Bytes 'selftest/GATE-souls-2.yml'
$ix = Bytes 'selftest/index.yml'
$sb = Bytes 'content/enchants/soul_bank.yml'
Entry 'selftest/GATE-souls-2.yml'
ValueLine $ix '  - souls-2' 'selftest/index.yml'
Has $g2 'execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:item,dx=5,dy=3,dz=4]' 'GATE-souls-2.yml (G2: the item kill)'
Has $g2 'execute positioned ~-1 ~-1 ~-2 run kill @e[type=minecraft:experience_orb,dx=5,dy=3,dz=4]' 'GATE-souls-2.yml (G2: the orb kill)'
Has $g2 "`nRC1R:" 'GATE-souls-2.yml (RC1R)'
Has $g2 "`nCH1R:" 'GATE-souls-2.yml (CH1R)'
Has $sb "BEN'S RULING" 'soul_bank.yml (G4: the clamp is Ben''s ruling)'
'--- absent'
Has $g2 'x=~-1' 'GATE-souls-2.yml (the form that cannot parse)'
Has $g2 'kill @e[tag=t]' 'GATE-souls-2.yml (the unbounded tag kill, D2)'
'--- controls'
Has $g2 "`nSO1R:" 'GATE-souls-2.yml (a line-start needle finds a row that is there)'
ValueLine $sb 'value_by_level: [10, 20, 30]' 'soul_bank.yml (an anchored needle finds a key that is there)'
$zip.Dispose()
