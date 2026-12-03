# GATE-catalogue-2 R0b (2026-12-03, feat/catalogue-gate-2): the deployed jar carries #417 (F1, the catch-up's fix), #418
# (F3, the rarity dyes and the footer), and this gate (#419, a document and this script; nothing in the jar).
# Prediction: before '--- absent', 8 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 3 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 16 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$s'" } else { "ABSENT  $label '$s'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$catalogue = Bytes ($P + 'catalogue/Catalogue.class')
$menu = Bytes ($P + 'menu/CatalogueMenu.class')
$gear = Bytes ($P + 'weapon/GearLore.class')
$tool = Bytes ($P + 'weapon/ToolLore.class')
Has $catalogue 'catchUpLine' 'Catalogue.class (F1: each half writes its own line)'
Has $catalogue ' half failed for ' 'Catalogue.class (F1: a half that throws is logged)'
Has $catalogue 'failed:' 'Catalogue.class (F1: and its line names the failure)'
Has $catalogue 'present' 'Catalogue.class (F1: the null-safe function)'
Has $menu 'LIGHT_BLUE_DYE' 'CatalogueMenu.class (F3: Exotic''s dye)'
Has $menu 'undiscoveredLore' 'CatalogueMenu.class (F3: the footer, then Undiscovered)'
Has $gear 'footerNoun' 'GearLore.class (F3: the one noun)'
Has $gear 'Accessory' 'GearLore.class (F3: the accessory''s noun moved into the one switch)'
'--- absent'
Has $catalogue 'getArmorContents' 'Catalogue.class (F1: the armour is not read a second time)'
Has $menu 'GRAY_DYE' 'CatalogueMenu.class (F3: no rarity falls back to gray)'
Has $tool 'kindNoun' 'ToolLore.class (F3: the tool''s noun is no longer chosen here)'
'--- controls'
Has $catalogue 'getContents' 'Catalogue.class (the method needle''s function finds the read the class does make)'
Has $menu 'WHITE_DYE' 'CatalogueMenu.class (the dye needle''s function finds a dye that is there)'
Has $gear 'kindNoun' 'GearLore.class (the noun needle''s function finds kindNoun where it is now called)'
$zip.Dispose()
