# GATE-tomes-2 R0b (2026-12-01, feat/tomes-gate): the deployed jar carries the re-read gate and R2 (a click names its cell).
# GATE-tomes-r0b.ps1 is run beside it: its 21 PRESENT, 4 ABSENT, 2 PRESENT stand (nothing it reads moved).
# Prediction: before '--- absent', 6 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 12 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$gate = Bytes 'selftest/GATE-tomes-2.yml'
$ix = Bytes 'selftest/index.yml'
$click = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestClick.class'
$drivers = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestDrivers.class'
$blink = Bytes 'content/enchants/blink.yml'
$tomes = Bytes 'selftest/GATE-tomes.yml'
Entry 'selftest/GATE-tomes-2.yml'
ValueLine $ix '  - tomes-2' 'selftest/index.yml'
Entry 'io/github/butterflysmp/rpg/paper/selftest/SelfTestClick.class'
Has $click 'is ambiguous: it matches ' 'SelfTestClick.class (R2: the refusal names every slot)'
Has $drivers 'DRIVE click AMBIGUOUS ' 'SelfTestDrivers.class (R2: the click refuses an ambiguous label)'
ValueLine $gate '  - click: "Blink II"' 'GATE-tomes-2.yml (R2: TB3R clicks the cell by its whole text)'
'--- absent'
ValueLine $gate '  - click: "Blink"' 'GATE-tomes-2.yml (never the bare word GATE-tomes TB3 clicked)'
'--- controls'
Has $gate "`nTB5R:" 'GATE-tomes-2.yml (a line-start needle finds a row that is there)'
ValueLine $blink '  recharge_ticks: 1200' 'blink.yml (an anchored needle finds a key that is there)'
ValueLine $tomes '  - click: "Blink"' 'GATE-tomes.yml (the absence needle finds the bare word where it is: TB3, frozen)'
$zip.Dispose()
