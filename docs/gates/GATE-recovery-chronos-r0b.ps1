# GATE-recovery-chronos R0b (2026-11-28, feat/recovery-chronos-gate on feat/chronos on feat/recovery on #346): the deployed
# jar carries Recovery (R1 to R5), Chronos (T1 to T9) and this gate. GATE-smolder-3-r0b.ps1 is run beside it, unchanged.
# Prediction: before '--- absent', 14 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 4 ABSENT and 0 PRESENT;
# after '--- controls', 2 PRESENT and 0 ABSENT. Every PRESENT needle names a file, class or string that does not exist at
# #346's head cdbd5766 (git show / git ls-tree, checked before commit); every ABSENT needle is a dangerous form of the new
# files (a universal class, a guaranteed armor enchant, Chronos on another piece).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Entry($name) { if ($zip.GetEntry($name) -ne $null) { "PRESENT Entry '$name'" } else { "ABSENT  Entry '$name'" } }
function ValueLine($text, $l, $label) { if ($text -ne $null -and $text -match ("(?m)^" + [regex]::Escape($l) + '([ \t]*\r?$|[ \t]+#)')) { "PRESENT $label '$l'" } else { "ABSENT  $label '$l'" } }
function Has($text, $s, $label) { if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$s'" } else { "ABSENT  $label '$s'" } }
$rc = Bytes 'content/enchants/recovery.yml'
$ch = Bytes 'content/enchants/chronos.yml'
$ix = Bytes 'selftest/index.yml'
$cr = Bytes 'io/github/butterflysmp/rpg/core/combat/CooldownReduction$Start.class'
$hr = Bytes 'io/github/butterflysmp/rpg/core/combat/HealthRegen.class'
$as = Bytes 'io/github/butterflysmp/rpg/core/ability/AbilityService.class'
Entry 'content/enchants/recovery.yml'
Entry 'content/enchants/chronos.yml'
Entry 'selftest/GATE-recovery-chronos.yml'
Entry 'io/github/butterflysmp/rpg/paper/health/RecoveryModifierItems.class'
Entry 'io/github/butterflysmp/rpg/paper/health/ChronosModifierItems.class'
Entry 'io/github/butterflysmp/rpg/core/combat/CooldownReduction.class'
ValueLine $rc 'effect: health_regen' 'recovery.yml (R2)'
ValueLine $rc 'value_by_level: [1, 2, 3]' 'recovery.yml (R1)'
ValueLine $ch 'armor_slot: chest' 'chronos.yml (T1: Chestplate only)'
ValueLine $ch 'value_by_level: [10, 20, 30]' 'chronos.yml (T1)'
ValueLine $ix '  - recovery-chronos' 'selftest/index.yml'
Has $cr 'COOLDOWN start player=' 'CooldownReduction$Start.class (T8: the trace line; line() lives in the record)'
Has $hr 'perSecondFromPerFiveSeconds' 'HealthRegen.class (R3: the shared conversion)'
Has $as 'onCooldownStart' 'AbilityService.class (T8: the listener)'
'--- absent'
ValueLine $rc 'class: universal' 'recovery.yml (the dangerous typo)'
ValueLine $ch 'class: universal' 'chronos.yml (the dangerous typo)'
ValueLine $ch 'guaranteed: true' 'chronos.yml (refused without weapon:; not needed)'
Has $ch 'armor_slot: head' 'chronos.yml (Chronos on a helmet)'
'--- controls'
ValueLine $rc 'display_name: "Recovery"' 'recovery.yml (an anchored needle finds a key that is there)'
Has $ch 'value_by_level' 'chronos.yml (the instrument reads the file)'
$zip.Dispose()
