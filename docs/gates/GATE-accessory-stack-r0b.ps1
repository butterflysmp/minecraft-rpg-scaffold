# GATE-accessory-stack R0b (2026-11-30, feat/accessory-stack-gate): the deployed jar carries #374, #375, #376 and this gate.
# GATE-mana-necklace-r0b.ps1 is run beside it: its 11 PRESENT, 1 ABSENT, 2 PRESENT stand (nothing it reads moved).
# Prediction: before '--- absent', 15 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 2 ABSENT and 0
# PRESENT; after '--- controls', 2 PRESENT and 0 ABSENT. 21 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$gate = Bytes 'selftest/GATE-accessory-stack.yml'
$ix = Bytes 'selftest/index.yml'
$clump = Bytes 'content/accessories/clump_of_gold.yml'
$one = Bytes 'content/enchants/one_of_us.yml'
$neck = Bytes 'content/accessories/mana_necklace.yml'
$growth = Bytes 'content/enchants/growth.yml'
$mbat = Bytes 'content/enchants/mana_battery.yml'
$accdef = Bytes 'io/github/butterflysmp/rpg/core/weapon/AccessoryDefinition.class'
$listeners = Bytes 'io/github/butterflysmp/rpg/paper/listener/RpgListeners.class'
$staging = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestStaging.class'
$drivers = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestDrivers.class'
$snap = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestSnapshot.class'
Entry 'selftest/GATE-accessory-stack.yml'
ValueLine $ix '  - accessory-stack' 'selftest/index.yml'
ValueLine $clump 'material: raw_gold' 'clump_of_gold.yml (G4: Ben''s material)'
ValueLine $clump '  - id: one_of_us' 'clump_of_gold.yml (G4: column 1)'
ValueLine $one 'class: accessory' 'one_of_us.yml (G1: accessory-only)'
ValueLine $neck '  - id: mana_battery' 'mana_necklace.yml (M8: column 2)'
Entry 'io/github/butterflysmp/rpg/core/accessory/OneOfUs.class'
Entry 'io/github/butterflysmp/rpg/core/combat/AngerLedger.class'
Entry 'io/github/butterflysmp/rpg/paper/adapter/AbilityAnger.class'
Entry 'io/github/butterflysmp/rpg/paper/accessory/OneOfUsGuard.class'
Has $listeners 'onAccessoryPickedUp' 'RpgListeners.class (G5: no mob picks up an accessory)'
Has $listeners 'onAccessoryFurnaceSmelt' 'RpgListeners.class (G5: no furnace takes one)'
Has $staging 'FIRERES present=' 'SelfTestStaging.class (this gate: probe_fire_resistance)'
Has $drivers 'VANILLA furnace_read at=' 'SelfTestDrivers.class (this gate: the raw-gold uses)'
Has $snap ' weather=' 'SelfTestSnapshot.class (this gate: the weather captured and restored)'
'--- absent'
Has $accdef 'MAX_ENCHANTS' 'AccessoryDefinition.class (M1: the cap is removed)'
Has $mbat 'clump_of_gold' 'mana_battery.yml (the enchant file is not edited to name accessories)'
'--- controls'
Has $gate "`nCG9:" 'GATE-accessory-stack.yml (a line-start needle finds a row that is there)'
ValueLine $growth 'value_by_level: [10, 20, 30]' 'growth.yml (an anchored needle finds a key that is there; G3: armor''s numbers)'
$zip.Dispose()
