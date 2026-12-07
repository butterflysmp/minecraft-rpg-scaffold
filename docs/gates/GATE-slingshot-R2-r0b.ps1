# GATE-slingshot-R2 R0b (2026-12-06, slingshot/h-gate): the deployed jar carries the Slingshot stack, PRs a to h, 7b
# (#476), 7c (#477, the plain-ammunition rule and the trace-only mirror line) and 7d (#478, the "Attack Speed: 0.6" line);
# b and f are a script and docs: nothing of theirs is in the jar.
# Prediction: before '--- absent', 21 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 5 ABSENT and 0
# PRESENT; after '--- controls', 4 PRESENT and 0 ABSENT. 32 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$C = 'io/github/butterflysmp/rpg/core/'
$mirror = Bytes ($P + 'nexus/NexusMirror.class')
$staging = Bytes ($P + 'selftest/SelfTestStaging.class')
$drivers = Bytes ($P + 'selftest/SelfTestDrivers.class')
$warning = Bytes ($P + 'nexus/QuiverWarning.class')
$settings = Bytes ($P + 'menu/SettingsMenu.class')
$type = Bytes ($C + 'weapon/RangerType.class')
$loader = Bytes ($P + 'content/AmmoLoader.class')
$draw = Bytes ($P + 'weapon/SlingshotDraw.class')
$items = Bytes ($P + 'weapon/SlingshotItems.class')
$impacts = Bytes ($P + 'weapon/SlingshotImpacts.class')
$grid = Bytes ($P + 'menu/OwnGridCraft.class')
$registrar = Bytes ($P + 'content/RecipeRegistrar.class')
$plain = Bytes ($P + 'weapon/PlainItems.class')
$lorelines = Bytes ($C + 'weapon/WeaponLoreLines.class')
$quiver = Bytes ($P + 'weapon/QuiverAmmo.class')
$dye = Bytes 'content/ammo/dye.yml'
$gold = Bytes 'content/ammo/gold_nugget.yml'
$sling = Bytes 'content/weapons/slingshot.yml'
$recipe = Bytes 'content/recipes/slingshot.yml'
$model = Bytes 'resourcepack/assets/rpg/items/slingshot/slingshot.json'
$dev = Bytes 'content/weapons/dev_long_bow.yml'
$devmodel = Bytes 'resourcepack/assets/rpg/items/bow/dev_long_bow.json'
$bow = Bytes 'content/weapons/bow.yml'
$scenario = Bytes 'selftest/GATE-slingshot-r2.yml'
Has $mirror 'MIRROR slotchange player=' 'NexusMirror.class (a, S10: the slot-change redraw)'
Has $staging ' nexus=' 'SelfTestStaging.class (a, S12: the Nexus count)'
Has $drivers 'STARFIELD set=' 'SelfTestDrivers.class (a, S9: the staging verb)'
Has $type 'SLINGSHOT' 'core RangerType.class (c, S1: the type)'
Has $loader 'ammo type(s) covering ' 'AmmoLoader.class (c, S2: the registry)'
Has $dye 'off_hand_only: true' 'dye.yml (c, S2: off hand only)'
Has $gold 'power: 0.75' 'gold_nugget.yml (c, S2: Ben''s +75%)'
Has $draw 'SLINGRELEASE player=' 'SlingshotDraw.class (d, S4: the release line)'
Has $items 'intentionally_empty' 'SlingshotItems.class (d, F13: the silent wind-up)'
Has $sling 'ranger_type: slingshot' 'slingshot.yml (d: the weapon)'
Has $recipe '  - " T"' 'recipes/slingshot.yml (d, S7: the recipe, as Ben drew it)'
Has $model '"scale": 0.0833333333' 'items/slingshot/slingshot.json (d: the wind-up frames)'
Has $impacts 'SLINGIMPACT effect=dye_sheep' 'SlingshotImpacts.class (e, S6: the effects)'
Has $dev 'draw_ticks: 40' 'dev_long_bow.yml (g, S11: the 2-second bow)'
Has $devmodel '"scale": 0.025' 'items/bow/dev_long_bow.json (g, S11: its frames)'
Has $grid 'mintedRecipeOfOurs' 'OwnGridCraft.class (7b: the own-grid rule)'
Has $registrar 'made at a crafting table only' 'RecipeRegistrar.class (7b: the INFO line)'
Has $plain 'isPlain' 'PlainItems.class (7c, A1: the one predicate)'
Has $lorelines 'slingshotAttackSpeedLabel' 'core WeaponLoreLines.class (7d: the Attack Speed line)'
Has $scenario 'SL6R:' 'GATE-slingshot-r2.yml (h: the re-run row)'
Has $scenario 'SL10:' 'GATE-slingshot-r2.yml (h: the off-hand row)'
'--- absent'
Has $warning 'QuiverWarning' 'nexus/QuiverWarning.class (a, S9: the off warning is deleted)'
Has $settings 'Nexus Star: ON' 'SettingsMenu.class (a, S9: the star switch is gone)'
# A KEY AT THE START OF A LINE, never the bare word: the file's own comment says "It declares NO craft_result", and a bare
# 'craft_result' read that prose as the key (PRESENT) on the first offline run, 2026-12-06.
Has $dev "`ncraft_result:" 'dev_long_bow.yml (g: it claims no plain bow; the key at a line start)'
Has $registrar 'Make it 3 rows or 3 columns' 'RecipeRegistrar.class (7b: the old WARN words are gone)'
Has $draw 'neverAnIngredient' 'SlingshotDraw.class (7c, A1: the pick and the spend no longer ask the gear-and-Nexus test)'
'--- controls'
Has $bow 'draw_ticks: 20' 'bow.yml (the Bow''s draw, unchanged)'
Has $bow 'craft_result: bow' 'bow.yml (the Bow''s claim, unchanged)'
Has $settings 'Ability Stone: ON' 'SettingsMenu.class (the stone''s switch stays)'
Has $quiver 'neverAnIngredient' 'QuiverAmmo.class (A2: the reload unchanged, still asks it)'
$zip.Dispose()
