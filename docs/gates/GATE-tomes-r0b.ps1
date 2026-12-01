# GATE-tomes R0b (2026-12-01, feat/tomes-gate): the deployed jar carries #379 (the Healing Tome reworked into enchants),
# #380 (the Blink Tome reworked into enchants, and F1) and this gate.
# Prediction: before '--- absent', 21 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 4 ABSENT and 0
# PRESENT; after '--- controls', 2 PRESENT and 0 ABSENT. 29 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$gate = Bytes 'selftest/GATE-tomes.yml'
$ix = Bytes 'selftest/index.yml'
$htome = Bytes 'content/accessories/healing_tome.yml'
$btome = Bytes 'content/accessories/blink_tome.yml'
$disp = Bytes 'content/enchants/blink_range.yml'
$rp = Bytes 'content/enchants/radiant_pulse.yml'
$drivers = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestDrivers.class'
$void = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestVoid$Tally.class'
$blinks = Bytes 'io/github/butterflysmp/rpg/paper/accessory/BlinkTomes.class'
$pulses = Bytes 'io/github/butterflysmp/rpg/paper/accessory/TomePulses.class'
$menu = Bytes 'io/github/butterflysmp/rpg/paper/menu/EquipmentMenu.class'
Entry 'selftest/GATE-tomes.yml'
ValueLine $ix '  - tomes' 'selftest/index.yml'
Entry 'content/enchants/radiant_pulse.yml'
Entry 'content/enchants/pulsar.yml'
Entry 'content/enchants/overflow.yml'
Entry 'content/enchants/refund.yml'
Entry 'content/enchants/blink.yml'
Entry 'content/enchants/mirage.yml'
Entry 'content/enchants/blink_range.yml'
ValueLine $htome '  - id: radiant_pulse' 'healing_tome.yml (T1: column 1)'
ValueLine $btome '  - id: blink' 'blink_tome.yml (B1: column 1)'
ValueLine $disp 'display_name: "Displacement"' 'blink_range.yml (the amendment: Ben''s name)'
Entry 'io/github/butterflysmp/rpg/core/accessory/RadiantPulse.class'
Entry 'io/github/butterflysmp/rpg/core/accessory/BlinkCharges.class'
Entry 'io/github/butterflysmp/rpg/core/accessory/ModifierTerm.class'
Has $pulses 'PULSE fire player=' 'TomePulses.class (T5: the clock''s fire line)'
Has $blinks 'BLINK recharge player=' 'BlinkTomes.class (B2: the recharge line)'
Has $menu 'fromStore' 'EquipmentMenu.class (F1b: re-minted at the read)'
Has $drivers 'ACCSTORE slot=' 'SelfTestDrivers.class (this gate: probe_accessories)'
Has $drivers 'STAGE old_form id=' 'SelfTestDrivers.class (this gate: old_form)'
Has $void 'PREFLIGHT void ' 'SelfTestVoid$Tally.class (this gate: preflight_void)'
'--- absent'
Entry 'io/github/butterflysmp/rpg/core/accessory/AccessoryBehaviour.class'
Entry 'io/github/butterflysmp/rpg/core/accessory/HealingPulses.class'
ValueLine $htome 'behaviour:' 'healing_tome.yml (an ability is an enchant now)'
ValueLine $btome 'behaviour:' 'blink_tome.yml (an ability is an enchant now)'
'--- controls'
Has $gate "`nTB6:" 'GATE-tomes.yml (a line-start needle finds a row that is there)'
ValueLine $rp 'value_by_level: [10, 20, 30]' 'radiant_pulse.yml (an anchored needle finds a key that is there)'
$zip.Dispose()
