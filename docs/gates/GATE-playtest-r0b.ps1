# GATE-playtest R0d (2026-12-11, play/d-gate): the deployed jar carries the whole playtest stack (#525 the melee window per
# attacker, #526 the timed save, #527 the live folder) and this gate's scenario.
# Prediction: before '--- absent', 12 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 2 PRESENT and 0 ABSENT. 17 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$flash = Bytes ($P + 'weapon/MeleeFlash.class')
$hits = Bytes ($P + 'weapon/MeleeHits.class')
$autosave = Bytes ($P + 'profile/ProfileAutosave.class')
$follow = Bytes ($P + 'content/ContentFollowJar.class')
$result = Bytes ($P + 'content/ContentFollowJar$Result.class')
$packbytes = Bytes ($P + 'mining/PackBytes.class')
$check = Bytes ($P + 'mining/ServerPackCheck.class')
$minepack = Bytes ($P + 'mining/MiningPack.class')
$index = Bytes 'selftest/index.yml'
$scenario = Bytes 'selftest/GATE-playtest.yml'
$wolf = Bytes 'selftest/GATE-wolf-enchants.yml'
Has $flash 'playHurtAnimation' 'MeleeFlash.class (#525, W4: the flash inside vanilla''s window)'
Has $hits 'primaries' 'MeleeHits.class (#525, W2: the sweeper''s own stashed primary)'
Has $autosave 'profile-autosave' 'ProfileAutosave.class (#526, S2: the per-player timer''s loop name)'
Has $autosave 'selftestRunning' 'ProfileAutosave.class (#526, S6: the timer idles during a run)'
Has $result 'follow-jar from=' 'ContentFollowJar$Result.class (#527, L3: the CONTENT line)'
Has $follow '.shipped' 'ContentFollowJar.class (#527, L3: the manifest)'
Has $packbytes 'PACK file=' 'PackBytes.class (#527, L1: the PACK file line)'
Has $check 'PACK server=' 'ServerPackCheck.class (#527, L2: the server pack line)'
Has $scenario 'MW1:' 'GATE-playtest.yml (this gate: its one row)'
Has $scenario 'execute align xz positioned ~2.5 ~ ~0.5 run tp @e[tag=m1,distance=..16,limit=1] ~ ~ ~ 90 0' 'GATE-playtest.yml (G1: its placing line)'
Has $index '- playtest' 'index.yml (this gate indexed)'
Has $wolf 'RW7R2:' 'GATE-wolf-enchants.yml (the gate before this one, kept)'
'--- absent'
Has $minepack 'assets/rpg/items/slingshot/slingshot.json' 'MiningPack.class (#527, L1: the pack''s file list moved OUT to PackBytes)'
'--- controls'
Has $packbytes 'assets/rpg/items/slingshot/slingshot.json' 'PackBytes.class (the absent needle CAN match: the class it moved to)'
Has $packbytes 'rpg-project-pack' 'PackBytes.class (#527, L5: the pack id the bundle''s settings name)'
$zip.Dispose()
