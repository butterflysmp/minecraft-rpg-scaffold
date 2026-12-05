# GATE-paper-26.3 R0b (DRAFT, 2026-12-04, gate/paper-26.3): the deployed jar carries the 26.3 stack: S1 (#437, the left
# click from PlayerArmSwingEvent(HAND), the packet listener deleted), S2 (#438, the pack declares 97.1), S3 (#439, the
# Phage swell index read for V_26_3). #436 changes no class the needles can tell apart (its pins are the build's, read
# by R0's version lines).
# Prediction: before '--- absent', 6 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 4 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 15 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$s'" } else { "ABSENT  $label '$s'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$left = Bytes ($P + 'listener/WeaponLeftClickListener.class')
$swing = Bytes ($P + 'packet/WeaponSwingListener.class')
$plugin = Bytes ($P + 'RpgPlugin.class')
$phage = Bytes ($P + 'health/PhageFuser.class')
$pack = Bytes 'resourcepack/pack.mcmeta'
$listeners = Bytes ($P + 'listener/RpgListeners.class')
Has $left 'PlayerArmSwingEvent' 'WeaponLeftClickListener.class (S1: the event it handles)'
Has $left 'left_click' 'WeaponLeftClickListener.class (S1: the trigger it fires)'
Has $plugin 'io/github/butterflysmp/rpg/paper/listener/WeaponLeftClickListener' 'RpgPlugin.class (S1: built and registered)'
Has $phage 'V_26_3' 'PhageFuser.class (S3: READ_FOR)'
Has $pack '"min_format": [97, 1]' 'pack.mcmeta (S2: min)'
Has $pack '"max_format": [97, 1]' 'pack.mcmeta (S2: max)'
'--- absent'
Has $swing 'ANIMATION' 'packet/WeaponSwingListener.class (S1: the packet listener is deleted; the class is gone)'
Has $plugin 'io/github/butterflysmp/rpg/paper/packet/WeaponSwingListener' 'RpgPlugin.class (S1: no longer built)'
Has $phage 'V_26_1' 'PhageFuser.class (S3: the 26.1 name is gone)'
Has $pack '"min_format": 84' 'pack.mcmeta (S2: the 26.1.2 format is gone)'
'--- controls'
Has $listeners 'PlayerArmSwingEvent' 'RpgListeners.class (the event needle finds the stone''s own handler, untouched)'
Has $phage 'Phage swell packet: index=' 'PhageFuser.class (the self-check''s text, untouched)'
Has $pack '"description"' 'pack.mcmeta (the pack needle reads the file)'
$zip.Dispose()
