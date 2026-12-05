# GATE-login-mana R0b (2026-12-05, gate/login-mana): the deployed jar carries the login-mana stack: PR 1 (the profile's
# "mana" field, ManaArrival) and PR 2 (the restore in HealthArrivals, the MANA SAVE line, the pool-carrying construction,
# the selftest's three-argument hold).
# Prediction: before '--- absent', 8 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 2 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 15 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$s'" } else { "ABSENT  $label '$s'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$C = 'io/github/butterflysmp/rpg/core/'
$arrival = Bytes ($C + 'combat/ManaArrival.class')
$arrivals = Bytes ($P + 'health/HealthArrivals.class')
$profile = Bytes 'io/github/butterflysmp/rpg/storage/PlayerProfile.class'
$service = Bytes ($P + 'profile/ProfileService.class')
$plugin = Bytes ($P + 'RpgPlugin.class')
$run = Bytes ($P + 'selftest/SelfTestRun.class')
$health = Bytes ($C + 'combat/stat/HealthArrival.class')
$NEW = '(Lio/github/butterflysmp/rpg/core/combat/stat/CombatantStats;Lio/github/butterflysmp/rpg/paper/profile/ProfileService;Ljava/util/function/Consumer;Ljava/util/function/LongSupplier;Lio/github/butterflysmp/rpg/core/combat/ResourcePool;)V'
$OLD = '(Lio/github/butterflysmp/rpg/core/combat/stat/CombatantStats;Lio/github/butterflysmp/rpg/paper/profile/ProfileService;Ljava/util/function/Consumer;Ljava/util/function/LongSupplier;)V'
Has $arrival 'MANA ARRIVAL player=' 'core ManaArrival.class (PR 1: the arrival line)'
Has $profile 'manaOrNull' 'PlayerProfile.class (PR 1: the field)'
Has $profile 'withSavedMana' 'PlayerProfile.class (PR 1: its writer)'
Has $arrivals 'MANA SAVE player=' 'HealthArrivals.class (PR 2: the save line)'
Has $arrivals 'restoreMana' 'HealthArrivals.class (PR 2: the restore)'
Has $service 'setSavedMana' 'ProfileService.class (PR 2: the cache setter)'
Has $plugin $NEW 'RpgPlugin.class (PR 2: the pool-carrying HealthArrivals is built)'
Has $run '(Ljava/util/UUID;DD)V' 'SelfTestRun.class (PR 2: the three-argument hold is called)'
'--- absent'
Has $plugin $OLD 'RpgPlugin.class (PR 2: the health-only HealthArrivals is no longer built)'
Has $run '(Ljava/util/UUID;D)V' 'SelfTestRun.class (PR 2: the health-only hold is no longer called)'
'--- controls'
Has $health 'HEALTH ARRIVAL player=' 'core HealthArrival.class (the health line, untouched)'
Has $arrivals 'HEALTH SAVE player=' 'HealthArrivals.class (the health save line, untouched)'
Has $service 'PROFILE LOADED player=' 'ProfileService.class (the load line, untouched)'
$zip.Dispose()
