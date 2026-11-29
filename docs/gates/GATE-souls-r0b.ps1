# GATE-souls R0b (2026-11-28, feat/souls-gate on feat/soul-knife on feat/soul-bank on feat/souls on #349): the deployed jar
# carries Souls (S1 to S5, S8 to S10), Soul Bank (S6), the Soul Knife (S7) and this gate. The earlier gates' r0b scripts are
# run beside it, unchanged.
# Prediction: before '--- absent', 22 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 6 ABSENT and 0 PRESENT;
# after '--- controls', 2 PRESENT and 0 ABSENT. Every PRESENT needle names a file, class or string that does not exist at
# #349's head 0729dc4c (git show / git ls-tree, checked before commit); every ABSENT needle is a dangerous or refused form
# of the new files (a universal Soul Bank, Soul Bank in slot 0, a sweeping or craftable knife, an undead status).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$sb = Bytes 'content/enchants/soul_bank.yml'
$sk = Bytes 'content/weapons/soul_knife.yml'
$ud = Bytes 'content/elements/undead.yml'
$ix = Bytes 'selftest/index.yml'
$so = Bytes 'io/github/butterflysmp/rpg/core/souls/Souls.class'
$rp = Bytes 'io/github/butterflysmp/rpg/core/combat/ResourcePool.class'
$ss = Bytes 'io/github/butterflysmp/rpg/paper/souls/SoulsCommandLine.class'
$ki = Bytes 'io/github/butterflysmp/rpg/paper/souls/SoulKills.class'
Entry 'content/enchants/soul_bank.yml'
Entry 'content/weapons/soul_knife.yml'
Entry 'selftest/GATE-souls.yml'
Entry 'io/github/butterflysmp/rpg/paper/souls/SoulsService.class'
Entry 'io/github/butterflysmp/rpg/paper/health/SoulBankModifierItems.class'
Entry 'io/github/butterflysmp/rpg/core/souls/SoulKillRule.class'
ValueLine $sb 'effect: max_souls' 'soul_bank.yml (S6)'
ValueLine $sb 'value_by_level: [10, 20, 30]' 'soul_bank.yml (S6: BEN)'
ValueLine $sb 'class: armor' 'soul_bank.yml (S6)'
ValueLine $sk 'attack_damage: 71' 'soul_knife.yml (S7: BEN)'
ValueLine $sk 'attack_speed: 0.6' 'soul_knife.yml (S7: BEN)'
ValueLine $sk 'soul_harvesting: 1' 'soul_knife.yml (S7: BEN)'
ValueLine $sk 'element: undead' 'soul_knife.yml (S7: BEN)'
ValueLine $sk 'rarity: rare' 'soul_knife.yml (S7: BEN)'
ValueLine $sk 'material: iron_sword' 'soul_knife.yml (S7: BEN)'
ValueLine $ix '  - souls' 'selftest/index.yml'
Has $so 'SOULS gain player=' 'Souls.class (S4: the gain line)'
Has $so 'SOULS clamp player=' 'Souls.class (S2: the clamp line)'
Has $rp 'startsEmpty' 'ResourcePool.class (S1: absent souls read 0)'
Has $ss 'SOULS player=' 'SoulsCommandLine.class (S10: the dev reply)'
Has $ki 'SOULS skip player=' 'SoulKills.class (S4: the refusals before the check)'
Has $ki 'inSummonBlow' 'SoulKills.class (S4: the summon-kill rule reads the blow)'
'--- absent'
ValueLine $sb 'class: universal' 'soul_bank.yml (the dangerous typo)'
Has $sb "`narmor_slot:" 'soul_bank.yml (a NORMAL slot, never slot 0)'
Has $sb 'guaranteed: true' 'soul_bank.yml (not guaranteed)'
Has $sk "`nsweep:" 'soul_knife.yml (BEN: No Sweep)'
Has $sk "`ncraft_result:" 'soul_knife.yml (BEN: loot only)'
Has $ud "`napplies_status:" 'undead.yml (BEN: undead has no status)'
'--- controls'
ValueLine $sb 'display_name: "Soul Bank"' 'soul_bank.yml (an anchored needle finds a key that is there)'
Has $sk "`ntriggers:" 'soul_knife.yml (a line-start needle finds a key that is there)'
$zip.Dispose()
