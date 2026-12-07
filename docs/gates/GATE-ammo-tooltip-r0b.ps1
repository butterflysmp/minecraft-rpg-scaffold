# GATE-ammo-tooltip R0b (2026-12-07, ammotip/f-gate): the deployed jar carries the ammo tooltip stack, PRs 2 to 6
# (ammotip/b-lines-snapshot, c-outbound, d-creative, e-egg-playtest, f-gate); PR 1 is docs: nothing of it is in the jar.
# Prediction: before '--- absent', 14 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 20 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$C = 'io/github/butterflysmp/rpg/core/'
$lines = Bytes ($C + 'weapon/AmmoTooltipLines.class')
$snapshot = Bytes ($P + 'packet/AmmoTooltipSnapshot.class')
$holder = Bytes ($P + 'packet/AmmoTooltipHolder.class')
$listener = Bytes ($P + 'packet/AmmoTooltipListener.class')
$rewrite = Bytes ($P + 'packet/AmmoTooltipRewrite.class')
$modes = Bytes ($P + 'packet/ViewerModes.class')
$plugin = Bytes ($P + 'RpgPlugin.class')
$listeners = Bytes ($P + 'listener/RpgListeners.class')
$loader = Bytes ($P + 'content/AmmoLoader.class')
$plain = Bytes ($P + 'weapon/PlainItems.class')
$egg = Bytes 'content/ammo/egg.yml'
$dye = Bytes 'content/ammo/dye.yml'
$gold = Bytes 'content/ammo/gold_nugget.yml'
$scenario = Bytes 'selftest/GATE-ammo-tooltip.yml'
$r2 = Bytes 'selftest/GATE-slingshot-r2.yml'
Has $lines 'Fired from the off hand' 'core AmmoTooltipLines.class (2, A1: the off-hand line)'
Has $snapshot 'AmmoTooltipLines' 'AmmoTooltipSnapshot.class (2, A2: built from the lines)'
Has $holder 'AmmoTooltipSnapshot' 'AmmoTooltipHolder.class (2, A2: the one reference)'
Has $loader 'effect_text' 'AmmoLoader.class (2, A1: the new key)'
Has $egg 'effect_text: "Has a chance to spawn a baby chicken"' 'egg.yml (2: Ben''s sentence)'
Has $dye 'effect_text: "Can Dye Sheep"' 'dye.yml (2: Ben''s sentence)'
Has $listener 'AMMOTIP viewer=' 'AmmoTooltipListener.class (3, A7: the trace line)'
Has $rewrite 'PublicBukkitValues' 'AmmoTooltipRewrite.class (3, P3: plain over the wire)'
Has $plugin 'AmmoTooltipListener' 'RpgPlugin.class (3: the listener registered)'
Has $modes 'compareAndSet' 'ViewerModes.class (4, A5: the mode state, no lock)'
Has $listeners 'onAmmoTooltipGameModeChange' 'RpgListeners.class (4, A5: the resend on a switch)'
Has $listener 'CREATIVE_INVENTORY_ACTION' 'AmmoTooltipListener.class (4, A6: the inbound strip)'
Has $scenario 'AT1:' 'GATE-ammo-tooltip.yml (6: the first row)'
Has $scenario 'AT6:' 'GATE-ammo-tooltip.yml (6: the creative row)'
'--- absent'
Has $egg 'OPEN FOR BEN' 'egg.yml (5: the stale comment is gone)'
'--- controls'
Has $gold 'power: 0.75' 'gold_nugget.yml (Ben''s +75%, unchanged)'
Has $plain 'isPlain' 'PlainItems.class (the Slingshot''s plain rule, unchanged)'
Has $r2 'SL6R:' 'GATE-slingshot-r2.yml (the previous gate''s row, kept)'
$zip.Dispose()
