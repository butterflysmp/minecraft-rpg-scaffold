# GATE-summon-enchants R0b (2026-12-08, ench/d-gate): the deployed jar carries the first summoner weapon enchants
# (ench/a-empower-thick-skin: Empower and Thick Skin at the cast; ench/b-soul-bond: Soul Bond) and this gate's scenario.
# Prediction: before '--- absent', 12 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 18 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$C = 'io/github/butterflysmp/rpg/core/'
$enchants = Bytes ($C + 'summon/SummonEnchants.class')
$bond = Bytes ($C + 'summon/SoulBond$Source.class')
$trace = Bytes ($C + 'summon/SummonTrace.class')
$handle = Bytes ($P + 'adapter/BukkitCombatant$Handle.class')
$rideable = Bytes ($P + 'summon/RideableWeapons$Late.class')
$loader = Bytes ($P + 'content/EnchantLoader.class')
$empower = Bytes 'content/enchants/empower.yml'
$skin = Bytes 'content/enchants/thick_skin.yml'
$soul = Bytes 'content/enchants/soul_bond.yml'
$index = Bytes 'selftest/index.yml'
$scenario = Bytes 'selftest/GATE-summon-enchants.yml'
$previous = Bytes 'selftest/GATE-rideable-wolf-r.yml'
$wolf = Bytes 'content/summons/bone_whistle_wolf.yml'
Has $enchants 'AtCast' 'core SummonEnchants.class (ench/a, C2: the three figures captured at the cast)'
Has $empower 'effect: summon_damage' 'empower.yml (ench/a, E1: its own mechanism)'
Has $skin 'effect: summon_health' 'thick_skin.yml (ench/a, T1)'
Has $soul 'requires: ride' 'soul_bond.yml (ench/b, S1-S2: only a weapon whose summon rides)'
Has $bond 'WORLD_OR_SELF' 'core SoulBond$Source.class (ench/b, S4: the sort of a hit on him)'
Has $trace 'RIDE bond rider=' 'core SummonTrace.class (ench/b, S8: the redirect line)'
Has $trace 'SUMMON bond-reduced ' 'core SummonTrace.class (ench/b, S8: the reduction line)'
Has $handle 'takenByBond' 'BukkitCombatant$Handle.class (ench/b, S5: the redirect at applyNow)'
Has $rideable 'RideableWeapons' 'RideableWeapons$Late.class (ench/b, S2: the roll asks whether a weapon rides)'
Has $loader 'wielder_hit or ride, or absent' 'EnchantLoader.class (ench/b, S2: the ride token)'
Has $scenario 'SE1:' 'GATE-summon-enchants.yml (this gate: its first row)'
Has $index '- summon-enchants' 'index.yml (this gate indexed)'
'--- absent'
Has $loader 'quiver or wielder_hit, or absent' 'EnchantLoader.class (ench/b: the message without ride is gone)'
'--- controls'
Has $loader 'it must be reload, quiver, ' 'EnchantLoader.class (the absent needle''s class and message CAN match)'
Has $previous 'RW7R:' 'GATE-rideable-wolf-r.yml (the previous gate, kept)'
Has $wolf 'attack_cadence_ticks: 40' 'bone_whistle_wolf.yml (the bite''s clock, unchanged)'
$zip.Dispose()
