# GATE-login-health R0b (2026-12-03, gate/login-health): the deployed jar carries the login-health stack: H1 (the saved
# field, storage), H2 (the pure arrival, core), H3 (the restore, its lines, the live fields at every save), H6 (the
# selftest's hold). Nothing of this gate's own branch is in the jar (a document, this script and a PLAYTEST line).
# Prediction: before '--- absent', 12 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 2 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 19 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$s'" } else { "ABSENT  $label '$s'" } }
$C = 'io/github/butterflysmp/rpg/core/combat/stat/'
$P = 'io/github/butterflysmp/rpg/paper/'
$arrival = Bytes ($C + 'HealthArrival.class')
$window = Bytes ($C + 'ArrivalWindow.class')
$store = Bytes ($C + 'CombatantStats.class')
$profile = Bytes 'io/github/butterflysmp/rpg/storage/PlayerProfile.class'
$arrivals = Bytes ($P + 'health/HealthArrivals.class')
$system = Bytes ($P + 'health/PlayerHealthSystem.class')
$service = Bytes ($P + 'profile/ProfileService.class')
$selftest = Bytes ($P + 'selftest/SelfTestService.class')
$snapshot = Bytes ($P + 'selftest/SelfTestSnapshot.class')
Has $arrival 'HEALTH ARRIVAL player=' 'HealthArrival.class (H3: the restore''s line)'
Has $arrival 'HEALTH ARRIVAL RENDER player=' 'HealthArrival.class (H3: the render''s line)'
Has $window 'newCurrent' 'ArrivalWindow.class (H2: the window reads newCurrent)'
Has $store 'restoreCurrent' 'CombatantStats.class (H3: the dealer-less write)'
Has $profile 'healthOrNull' 'PlayerProfile.class (H1: the saved field)'
Has $profile 'withSavedHealth' 'PlayerProfile.class (H1: its writer)'
Has $arrivals 'HEALTH SAVE player=' 'HealthArrivals.class (H1: the save''s line)'
Has $arrivals 'liveFields' 'HealthArrivals.class (H1: what every save carries)'
Has $system 'arrivalInputsLoaded' 'PlayerHealthSystem.class (H3: profile, accessories and build loaded)'
Has $service 'PROFILE LOADED player=' 'ProfileService.class (H3: the load''s line)'
Has $service 'bindLiveFields' 'ProfileService.class (H1: the save points'' hook)'
Has $selftest 'bindArrivals' 'SelfTestService.class (H6: the run''s hold)'
'--- absent'
Has $arrivals 'setCurrent' 'HealthArrivals.class (a restore never writes through setCurrent, whose fall has a dealer)'
Has $arrivals 'withoutSavedHealth' 'HealthArrivals.class (at 0 the record''s one rule stores absent, not a second test here)'
'--- controls'
Has $arrivals 'restoreCurrent' 'HealthArrivals.class (the write needle''s function finds the write the class does make)'
Has $snapshot 'setCurrent' 'SelfTestSnapshot.class (the setCurrent needle''s function finds it where it is called)'
Has $profile 'withoutSavedHealth' 'PlayerProfile.class (the absent needle''s function finds it where it is declared)'
$zip.Dispose()
