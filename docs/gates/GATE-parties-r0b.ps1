# GATE-parties R0b (2026-12-02, feat/parties-gate): the deployed jar carries the stack #402-#408: the owed rules (#402,
# rules and skill files only, nothing in the jar), the owed code (#403), the sidebar (#404), the party book (#405), /party
# (#406), allegiance (#407), and the gate with its tooling and the sidebar's XP reading (#408).
# Prediction: before '--- absent', 26 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 4 ABSENT and 0
# PRESENT; after '--- controls', 4 PRESENT and 0 ABSENT. 36 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$C = 'io/github/butterflysmp/rpg/core/'
$P = 'io/github/butterflysmp/rpg/paper/'
$gate = Bytes 'selftest/GATE-parties.yml'
$ix = Bytes 'selftest/index.yml'
$yml = Bytes 'paper-plugin.yml'
$sidebar = Bytes ($C + 'hud/Sidebar.class')
$diff = Bytes ($C + 'hud/SidebarDiff.class')
$service = Bytes ($P + 'hud/SidebarService.class')
$words = Bytes ($C + 'party/PartyWords.class')
$hostility = Bytes ($C + 'mob/MobHostility.class')
$pulse = Bytes ($C + 'accessory/RadiantPulse.class')
$feeds = Bytes ($C + 'summon/SummonFeeds.class')
$guard = Bytes ($P + 'party/AllyGuard.class')
$icons = Bytes ($P + 'menu/MenuIcons.class')
$gear = Bytes ($P + 'weapon/GearItems.class')
$drivers = Bytes ($P + 'selftest/SelfTestDrivers.class')
$run = Bytes ($P + 'selftest/SelfTestRun.class')
Entry 'selftest/GATE-parties.yml'
ValueLine $ix '  - parties' 'selftest/index.yml'
ValueLine $yml '  rpg.command.party:' 'paper-plugin.yml (C: the node, declared)'
Entry ($C + 'party/PartyBook.class')
Entry ($C + 'party/Allegiance.class')
Entry ($P + 'party/PartyCommand.class')
Entry ($P + 'party/PartyService.class')
Entry ($P + 'summon/SummonCandidates.class')
Has $sidebar 'Butterfly SMP ETS' 'Sidebar.class (S1: the title)'
Has $sidebar 'America/New_York' 'Sidebar.class (S1: the date''s zone)'
Has $diff 'SIDEBAR sent player=' 'SidebarDiff.class (S3: the trace line)'
Has $service 'rpg_sidebar' 'SidebarService.class (S2: the objective, by packets)'
Has $service 'vanillaXp' 'SidebarService.class (#408: the XP line from his screen''s points)'
Has $words 'Party created. Use /party invite <player> to invite members.' 'PartyWords.class (C: the old words)'
Has $words ' is now the party leader.' 'PartyWords.class (C: the promotion notice)'
Has $hostility 'summonHarms' 'MobHostility.class (A2: the summon row asks no allegiance)'
Has $pulse ($C + 'party/Allegiance') 'RadiantPulse.class (A5: the pulse asks the port)'
Has $feeds 'damagedAnyAt' 'SummonFeeds.class (A6: damaged any of the defended)'
Has $guard 'ALLY refused attacker=' 'AllyGuard.class (A3: the vanilla ally guard''s line)'
Has $icons 'opensWithBlank' 'MenuIcons.class (#403: RULING L at the menu''s writer)'
Has $gear 'carryTrim' 'GearItems.class (#403: the trim carried)'
Has $drivers 'SIDEBAR lines=' 'SelfTestDrivers.class (probe_sidebar''s line)'
Has $run ' party=' 'SelfTestRun.class (no party outlives a run)'
Has $gate 'probe_sidebar: ""' 'GATE-parties.yml (the sidebar read by the verb)'
Has $gate "`nPT3:" 'GATE-parties.yml (PT3: the last row, with the ask)'
Has $gate "`nTL1AR:" 'GATE-parties.yml (TL1AR: the owed craft row)'
'--- absent'
Has $service 'getTotalExperience' 'SidebarService.class (#408: the drifting field is never read)'
Has $sidebar 'Coins' 'Sidebar.class (S1: no Coins line)'
Has $gate 'nothing else writes' 'GATE-parties.yml (the withdrawn blanket clause)'
Has $hostility 'PER PATH, AS TODAY (PvpPath) |' 'MobHostility.class (javadoc never reaches a class: the needle function cannot see prose)'
'--- controls'
Has $service 'getLevel' 'SidebarService.class (the getTotalExperience needle''s function finds a Player method the class does call)'
Has $sidebar 'Gear Score: ' 'Sidebar.class (the Coins needle''s function finds a label that is there)'
Has $gate 'Nothing is asked of' 'GATE-parties.yml (the clause needle''s function finds a phrase that is there)'
Has $hostility 'PvpPath' 'MobHostility.class (the prose needle''s function finds a name the class does carry)'
$zip.Dispose()
