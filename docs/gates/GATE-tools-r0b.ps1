# GATE-tools R0b (2026-12-02, feat/tools-gate): the deployed jar carries the stack #395-#400: the booting rule (rules
# file only, nothing in the jar), no flavour on any tool, the twenty crafted tools, the four netherite tools at the
# smithing table by the one upgrade mechanism, the selftest tooling, and this gate.
# Prediction: before '--- absent', 18 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 3 ABSENT and 0
# PRESENT; after '--- controls', 4 PRESENT and 0 ABSENT. 27 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$gate = Bytes 'selftest/GATE-tools.yml'
$ix = Bytes 'selftest/index.yml'
$iron = Bytes 'content/tools/iron.yml'
$diamond = Bytes 'content/tools/diamond.yml'
$smithing = Bytes 'content/smithing.yml'
$boltor = Bytes 'content/weapons/boltor.yml'
$toolItems = Bytes 'io/github/butterflysmp/rpg/paper/weapon/ToolItems.class'
$listeners = Bytes 'io/github/butterflysmp/rpg/paper/listener/RpgListeners.class'
$loader = Bytes 'io/github/butterflysmp/rpg/paper/content/SmithingLoader.class'
$drivers = Bytes 'io/github/butterflysmp/rpg/paper/selftest/SelfTestDrivers.class'
$command = Bytes 'io/github/butterflysmp/rpg/paper/command/RpgCommand.class'
Entry 'selftest/GATE-tools.yml'
ValueLine $ix '  - tools' 'selftest/index.yml'
Entry 'content/tools/wooden.yml'
Entry 'content/tools/stone.yml'
Entry 'content/tools/copper.yml'
Entry 'content/tools/golden.yml'
Entry 'content/tools/diamond.yml'
Entry 'content/tools/netherite.yml'
ValueLine $diamond '    rarity: uncommon' 'diamond.yml (T2: diamond UNCOMMON)'
ValueLine $smithing '    result: netherite_pickaxe' 'smithing.yml (T3: the pickaxe row)'
ValueLine $smithing '    result: netherite_hoe' 'smithing.yml (T3: the last tool row)'
Has $toolItems 'upgrade' 'ToolItems.class (T3: the tool''s upgrade)'
Has $listeners 'smithableIdOf' 'RpgListeners.class (T3: the base asked weapon, then tool)'
Has $loader ' is not a weapon or a tool' 'SmithingLoader.class (T3: the refusal names both kinds)'
Has $drivers ' input_enchant_data=' 'SelfTestDrivers.class (the netherite offer line)'
Has $command 'Hold one of our weapons, shields, armor pieces or tools.' 'RpgCommand.class (durability takes a tool)'
Has $gate 'vanilla_use: "netherite held"' 'GATE-tools.yml (TL3, TL4: the table through the driver)'
ValueLine $gate '  - wait: 74' 'GATE-tools.yml (BL3RAR: the read 74 after the mob)'
'--- absent'
Has $iron 'Bites stone like it owes it money.' 'iron.yml (T1: the flavour line is gone)'
ValueLine $iron '    flavor:' 'iron.yml (T1: no flavor key on any entry; the header names it only in prose)'
Has $command 'Hold one of our weapons, shields or armor pieces.' 'RpgCommand.class (the old refusal is gone)'
'--- controls'
Has $gate "`nMG8R:" 'GATE-tools.yml (a line-start needle finds a row that is there)'
ValueLine $iron '    craft_result: iron_pickaxe' 'iron.yml (an anchored needle finds a key that is there)'
ValueLine $boltor 'flavor:' 'boltor.yml (the flavor needle''s own function finds a flavor key; no shipped file keeps the indented form)'
Has $command 'Hold one of our weapons' 'RpgCommand.class (the absent message''s own prefix finds the message that is there)'
$zip.Dispose()
