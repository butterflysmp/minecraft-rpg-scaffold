# GATE-mana-necklace R0b (2026-11-30, feat/mana-necklace-gate): the deployed jar carries E1 to E7, N1, N2 and this gate.
# GATE-homing-aim-r0b.ps1 (7 / 1 / 2) and GATE-revenant-repeater-r0b.ps1 (13 / 4 / 2) are run beside it, unchanged.
# Prediction: before '--- absent', 11 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 2 PRESENT and 0 ABSENT. 16 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$gate = Bytes 'selftest/GATE-mana-necklace.yml'
$ix = Bytes 'selftest/index.yml'
$neck = Bytes 'content/accessories/mana_necklace.yml'
$mb = Bytes 'content/enchants/mana_bank.yml'
$loader = Bytes 'io/github/butterflysmp/rpg/paper/content/AccessoryLoader.class'
$listeners = Bytes 'io/github/butterflysmp/rpg/paper/listener/RpgListeners.class'
$menu = Bytes 'io/github/butterflysmp/rpg/paper/menu/EnchantMenu.class'
$drivers = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestDrivers.class'
Entry 'selftest/GATE-mana-necklace.yml'
ValueLine $ix '  - mana-necklace' 'selftest/index.yml'
ValueLine $neck 'material: lapis_lazuli' 'mana_necklace.yml (N1: Ben''s material)'
ValueLine $neck '    starts_at: 1' 'mana_necklace.yml (N1: Mana Bank I)'
Entry 'io/github/butterflysmp/rpg/core/accessory/AccessoryEnchant.class'
Entry 'io/github/butterflysmp/rpg/core/accessory/GuaranteedEnchant.class'
Entry 'io/github/butterflysmp/rpg/paper/weapon/WearerStatEnchants.class'
Has $loader 'which is not a loaded enchant' 'AccessoryLoader.class (E1: the declared id must be loaded)'
Has $menu 'enchantableAccessory' 'EnchantMenu.class (E4: the table takes an enchantable accessory)'
Has $listeners 'onAccessorySmithing' 'RpgListeners.class (N2: the trim guard)'
Has $drivers 'VANILLA use=' 'SelfTestDrivers.class (this gate: the vanilla_use verb)'
'--- absent'
Has $mb 'mana_necklace' 'mana_bank.yml (E1: the enchant file is not edited to name accessories)'
'--- controls'
Has $gate "`nMN7:" 'GATE-mana-necklace.yml (a line-start needle finds a row that is there)'
ValueLine $mb 'value_by_level: [10, 20, 30]' 'mana_bank.yml (an anchored needle finds a key that is there; N1: same numbers)'
$zip.Dispose()
