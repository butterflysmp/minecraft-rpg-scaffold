# GATE-catalogue R0b (2026-12-03, feat/catalogue-gate): the deployed jar carries the stack #411-#416: the owed rules
# (#411, rules and skill files only, nothing in the jar), the listing and filters (#412), discoveries (#413), the screens
# (#414), the selftest's restore, /rpg catalogue and click_right (#415), and this gate (#416).
# Prediction: before '--- absent', 27 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 4 ABSENT and 0
# PRESENT; after '--- controls', 4 PRESENT and 0 ABSENT. 37 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$C = 'io/github/butterflysmp/rpg/core/'
$S = 'io/github/butterflysmp/rpg/storage/'
$P = 'io/github/butterflysmp/rpg/paper/'
$gate = Bytes 'selftest/GATE-catalogue.yml'
$ix = Bytes 'selftest/index.yml'
$yml = Bytes 'paper-plugin.yml'
$catalogue = Bytes ($P + 'catalogue/Catalogue.class')
$dev = Bytes ($P + 'catalogue/CatalogueDevCommand.class')
$repo = Bytes ($S + 'FileDiscoveryRepository.class')
$plugin = Bytes ($P + 'RpgPlugin.class')
$menu = Bytes ($P + 'menu/CatalogueMenu.class')
$detail = Bytes ($P + 'menu/CatalogueDetailMenu.class')
$screen = Bytes ($P + 'menu/NexusScreens$Screen.class')
$hub = Bytes ($P + 'menu/NexusMenu.class')
$snapshot = Bytes ($P + 'selftest/SelfTestSnapshot.class')
$fields = Bytes ($P + 'selftest/SelfTestDiscoveries.class')
$verb = Bytes ($P + 'selftest/Scenario$Verb.class')
$perms = Bytes ($P + 'command/Permissions.class')
Entry 'selftest/GATE-catalogue.yml'
ValueLine $ix '  - catalogue' 'selftest/index.yml'
ValueLine $yml '  rpg.command.catalogue:' 'paper-plugin.yml (K4: the node, declared)'
Entry ($C + 'catalogue/CatalogueListing.class')
Entry ($C + 'catalogue/CatalogueFilter.class')
Entry ($C + 'catalogue/Discoveries.class')
Entry ($S + 'PlayerDiscoveries.class')
Entry ($P + 'catalogue/DiscoveryService.class')
Has $repo 'Discoveries file for ' 'FileDiscoveryRepository.class (K3: the file''s refusal)'
Has $plugin 'discoveries' 'RpgPlugin.class (K3: the discoveries folder)'
Has $plugin ' entries listed of ' 'RpgPlugin.class (K3: the boot''s Catalogue line)'
Has $catalogue 'CATALOGUE DISCOVERED player=' 'Catalogue.class (K3: the trace line)'
Has $catalogue 'Added to your Catalogue: ' 'Catalogue.class (K3: the chat line)'
Has $catalogue 'CATALOGUE CATCHUP player=' 'Catalogue.class (K3: the catch-up line)'
Has $catalogue 'join-vault' 'Catalogue.class (K3: the vault read at join)'
Has $dev 'CATALOGUE list count=' 'CatalogueDevCommand.class (K5: the list reply)'
Has $menu 'Undiscovered' 'CatalogueMenu.class (K4: the old game''s word)'
Has $menu 'Discovered ' 'CatalogueMenu.class (K4: the count)'
Has $detail 'Crafting recipe' 'CatalogueDetailMenu.class (K4: a crafted item''s recipe)'
Has $detail 'Smithing table' 'CatalogueDetailMenu.class (K4: a smithing result''s inputs)'
Has $screen 'catalogue' 'NexusScreens$Screen.class (K4: /catalogue)'
Has $hub 'Every item, and which you have found.' 'NexusMenu.class (K4: the hub''s button)'
Has $snapshot ' discoveries=' 'SelfTestSnapshot.class (K5: CAPTURED and RESTORED)'
Has $fields 'vanilla_total=' 'SelfTestDiscoveries.class (OWED: his XpTotal on RESTORED)'
Has $verb 'CLICK_RIGHT' 'Scenario$Verb.class (click_right)'
Has $gate 'click_right: "Category:"' 'GATE-catalogue.yml (CT4: the right click back)'
Has $gate "`nCT3:" 'GATE-catalogue.yml (CT3: the last row, with the ask)'
'--- absent'
Has $perms 'rpg.command.catalogue' 'Permissions.class (no screen node is a constant there)'
Has $menu 'setItemOnCursor' 'CatalogueMenu.class (display only: no cursor written)'
Has $detail 'addItem' 'CatalogueDetailMenu.class (display only: nothing given)'
Has $gate 'nothing else writes' 'GATE-catalogue.yml (the withdrawn blanket clause)'
'--- controls'
Has $perms 'rpg.command.dev' 'Permissions.class (the node needle''s function finds a node that is there)'
Has $menu 'setItem' 'CatalogueMenu.class (the method needle''s function finds a method the class does call)'
Has $detail 'closeInventory' 'CatalogueDetailMenu.class (the same, on the detail)'
Has $gate 'rpg catalogue add iron_helmet' 'GATE-catalogue.yml (the clause needle''s function finds a phrase that is there)'
$zip.Dispose()
