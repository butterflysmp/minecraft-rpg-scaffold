# GATE-tools R0b (2026-12-02, feat/tools-gate): the deployed jar carries the stack #395-#400: the booting rule (rules
# file only, nothing in the jar), no flavour on any tool, the twenty crafted tools, the four netherite tools at the
# smithing table by the one upgrade mechanism, the selftest tooling, and this gate.
# Addendum 1 (the seat, 2026-12-02): RULINGS A (armor at the table), P (an upgrade's result claims arrival) and L (one
# blank), and TL5, TL6.
# Prediction: before '--- absent', 27 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 5 ABSENT and 0
# PRESENT; after '--- controls', 6 PRESENT and 0 ABSENT. 40 lines (the two separators included).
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
$upgrades = Bytes 'io/github/butterflysmp/rpg/core/weapon/SmithingUpgrades.class'
$arrivals = Bytes 'io/github/butterflysmp/rpg/core/weapon/ArrivalClaims.class'
$enchantLore = Bytes 'io/github/butterflysmp/rpg/paper/weapon/EnchantLore.class'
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
ValueLine $smithing '    result: netherite_chestplate' 'smithing.yml (RULING A: an armor row)'
ValueLine $smithing '    result: netherite_boots' 'smithing.yml (RULING A: the last armor row)'
Has $toolItems 'upgrade' 'ToolItems.class (T3: the tool''s upgrade)'
Has $listeners 'smithableIdOf' 'RpgListeners.class (T3: the base asked weapon, then tool, then armor)'
Has $listeners 'gearOf' 'RpgListeners.class (RULING P: an arrival looked up across weapons, tools and armor)'
Has $loader ' is not a weapon, a tool or an armor piece' 'SmithingLoader.class (RULING A: the refusal names the three kinds)'
Has $loader 'an armor piece (' 'SmithingLoader.class (RULING A: armor''s kind carries its slot)'
Has $upgrades 'declaresTemplate' 'SmithingUpgrades.class (RULING A: armor asked only at a declared template)'
Has $arrivals "': gear " 'ArrivalClaims.class (RULING P: the contest names gear)'
Has $enchantLore 'beginsWithBlank' 'EnchantLore.class (RULING L: one blank, never two)'
Has $drivers ' input_enchant_data=' 'SelfTestDrivers.class (the netherite offer line)'
Has $command 'Hold one of our weapons, shields, armor pieces or tools.' 'RpgCommand.class (durability takes a tool)'
Has $gate 'vanilla_use: "netherite held"' 'GATE-tools.yml (TL3, TL4, TL5: the table through the driver)'
ValueLine $gate '  - wait: 74' 'GATE-tools.yml (BL3RAR: the read 74 after the mob)'
Has $gate "`nTL5:" 'GATE-tools.yml (TL5: armor at the table)'
Has $gate 'give @s minecraft:netherite_pickaxe 1' 'GATE-tools.yml (TL6: an arrival)'
'--- absent'
Has $iron 'Bites stone like it owes it money.' 'iron.yml (T1: the flavour line is gone)'
ValueLine $iron '    flavor:' 'iron.yml (T1: no flavor key on any entry; the header names it only in prose)'
Has $command 'Hold one of our weapons, shields or armor pieces.' 'RpgCommand.class (the old refusal is gone)'
Has $loader ' is not a weapon or a tool' 'SmithingLoader.class (the two-kind refusal is gone)'
Has $arrivals "': weapons " 'ArrivalClaims.class (the weapons-only contest message is gone)'
'--- controls'
Has $gate "`nMG8R:" 'GATE-tools.yml (a line-start needle finds a row that is there)'
ValueLine $iron '    craft_result: iron_pickaxe' 'iron.yml (an anchored needle finds a key that is there)'
ValueLine $boltor 'flavor:' 'boltor.yml (the flavor needle''s own function finds a flavor key; no shipped file keeps the indented form)'
Has $command 'Hold one of our weapons' 'RpgCommand.class (the absent message''s own prefix finds the message that is there)'
Has $loader ' is not a weapon' 'SmithingLoader.class (the absent refusal''s own prefix finds the refusal that is there)'
Has $arrivals "Refusing arrival claim '" 'ArrivalClaims.class (the absent message''s own prefix finds the message that is there)'
$zip.Dispose()
