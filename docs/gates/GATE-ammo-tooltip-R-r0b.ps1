# GATE-ammo-tooltip-R R0b (2026-12-07, ammotip/f-gate): the deployed jar carries Ben's line order (#486,
# ammotip/e2-line-order) on top of the ammo tooltip stack (#481 to #484), and this gate's scenario (#485).
# Prediction: before '--- absent', 11 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 17 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$C = 'io/github/butterflysmp/rpg/core/'
$lines = Bytes ($C + 'weapon/AmmoTooltipLines.class')
$line = Bytes ($C + 'weapon/AmmoTooltipLines$Line.class')
$segment = Bytes ($C + 'weapon/AmmoTooltipLines$Segment.class')
$snapshot = Bytes ($P + 'packet/AmmoTooltipSnapshot.class')
$listener = Bytes ($P + 'packet/AmmoTooltipListener.class')
$listeners = Bytes ($P + 'listener/RpgListeners.class')
$gold = Bytes 'content/ammo/gold_nugget.yml'
$index = Bytes 'selftest/index.yml'
$scenario = Bytes 'selftest/GATE-ammo-tooltip-R.yml'
$previous = Bytes 'selftest/GATE-ammo-tooltip.yml'
Has $lines 'FOOTER_NOUN' 'core AmmoTooltipLines.class (#486, B1: the footer noun)'
Has $line 'isBlank' 'core AmmoTooltipLines$Line.class (#486, B1: the blank line)'
Has $line 'BLANK' 'core AmmoTooltipLines$Line.class (#486, B1: Line.BLANK)'
Has $snapshot 'GearLore' 'AmmoTooltipSnapshot.class (#486, B1: drawn as gear''s blank line)'
Has $lines 'Fired from the off hand' 'core AmmoTooltipLines.class (#481: the off-hand line, kept)'
Has $listener 'AMMOTIP viewer=' 'AmmoTooltipListener.class (#482: the trace line)'
Has $listeners 'onAmmoTooltipGameModeChange' 'RpgListeners.class (#483: the resend on a switch)'
Has $listener 'CREATIVE_INVENTORY_ACTION' 'AmmoTooltipListener.class (#483: the inbound strip)'
Has $scenario 'AT1R:' 'GATE-ammo-tooltip-R.yml (#485: the first row)'
Has $scenario 'RE1:' 'GATE-ammo-tooltip-R.yml (#485: the re-encode row)'
Has $index '- ammo-tooltip-r' 'index.yml (#485: this gate indexed)'
'--- absent'
Has $line 'a line needs a segment' 'core AmmoTooltipLines$Line.class (#486: the refusal of a blank line is gone)'
'--- controls'
Has $segment 'a segment needs text' 'core AmmoTooltipLines$Segment.class (the empty segment still refused)'
Has $previous 'AT6:' 'GATE-ammo-tooltip.yml (the previous gate, kept as history)'
Has $gold 'power: 0.75' 'gold_nugget.yml (Ben''s +75%, unchanged)'
$zip.Dispose()
