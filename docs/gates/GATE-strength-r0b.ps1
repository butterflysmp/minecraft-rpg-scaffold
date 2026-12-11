# GATE-strength R0b (2026-12-08, str/d-gate): the deployed jar carries Strength (str/a-strength), the jump attack and the
# Bone Club's Fracture (str/b-jump-attack), the probe and the dev command (str/c-probes) and this gate's scenario.
# Prediction: before '--- absent', 17 PRESENT and 0 ABSENT; between '--- absent' and '--- controls', 1 ABSENT and 0
# PRESENT; after '--- controls', 3 PRESENT and 0 ABSENT. 23 lines (the two separators included).
# Run: powershell -File <this> [-JarPath <jar>]
param([string]$JarPath = 'run\plugins\rpg-0.1.0-SNAPSHOT.jar')
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $JarPath))
function Bytes($name) { $e = $zip.GetEntry($name); if ($e -eq $null) { return $null }; $s = $e.Open(); $m = New-Object IO.MemoryStream; $s.CopyTo($m); $s.Close(); [Text.Encoding]::GetEncoding(28591).GetString($m.ToArray()) }
function Has($text, $s, $label) { $shown = $s.Replace("`n", '\n'); if ($text -ne $null -and $text.Contains($s)) { "PRESENT $label '$shown'" } else { "ABSENT  $label '$shown'" } }
$P = 'io/github/butterflysmp/rpg/paper/'
$C = 'io/github/butterflysmp/rpg/core/'
$melee = Bytes ($C + 'weapon/MeleeStrength.class')
$jump = Bytes ($C + 'weapon/JumpAttack.class')
$pool = Bytes ($C + 'combat/ResourcePool.class')
$wd = Bytes ($C + 'ability/effect/EffectSpec$WeaponDamage.class')
$cast = Bytes ($C + 'ability/CastExecutor.class')
$applier = Bytes ($C + 'ability/effect/EffectApplier.class')
$def = Bytes ($C + 'weapon/WeaponDefinition.class')
$stamps = Bytes ($P + 'weapon/StrengthStamps.class')
$fire = Bytes ($P + 'weapon/WeaponFire.class')
$drivers = Bytes ($P + 'selftest/SelfTestDrivers.class')
$command = Bytes ($P + 'command/RpgCommand.class')
$club = Bytes 'content/weapons/bone_club.yml'
$visual = Bytes 'content/visuals/bone_club_fracture.yml'
$index = Bytes 'selftest/index.yml'
$scenario = Bytes 'selftest/GATE-strength.yml'
$previous = Bytes 'selftest/GATE-summon-enchants.yml'
Has $pool 'restamp' 'core ResourcePool.class (str/a, ST2-ST3: the stamp writes the value at this tick)'
Has $melee 'STRENGTH stamp player=' 'core MeleeStrength.class (str/a, ST3: the stamp line)'
Has $stamps 'onArrival' 'StrengthStamps.class (str/a, ST1: full at a join or a respawn)'
Has $wd 'multiplier must be above 0' 'core EffectSpec$WeaponDamage.class (str/b, FR2: the multiplier key)'
Has $def 'a jump attack costs an amount of strength' 'core WeaponDefinition.class (str/b, JA1: the load refusals)'
Has $jump 'JUMPATTACK cast player=' 'core JumpAttack.class (str/b, JA3: the cast line)'
Has $jump 'JUMPATTACK refused player=' 'core JumpAttack.class (str/b, JA6: the refused line)'
Has $fire ';DZLio/github/butterflysmp/rpg/paper/weapon/StrengthStamps;' 'WeaponFire.class (str/b, JA2: the melee path takes vanilla''s verdict and the purse)'
Has $club 'jump_attack:' 'bone_club.yml (str/b, FR1: Fracture)'
Has $club 'multiplier: 1.5' 'bone_club.yml (str/b, FR2: +50%)'
Has $visual 'block.bone_block.break' 'bone_club_fracture.yml (str/b, FR6: its visual)'
Has $drivers 'STRENGTH current=' 'SelfTestDrivers.class (str/c: the probe line)'
Has $command 'Strength set to ' 'RpgCommand.class (str/c: rpg strength set)'
Has $cast 'applyAllLandedByMelee' 'core CastExecutor.class (str/b, K1: landBasicMelee pushes away from the attacker)'
Has $applier 'applyAllLandedByMelee' 'core EffectApplier.class (str/b, K1: the melee push direction)'
Has $club 'hurls the target back' 'bone_club.yml (str/b, K3: the description)'
Has $scenario 'SG4:' 'GATE-strength.yml (this gate: its last row)'
'--- absent'
Has $fire 'Player;Lorg/bukkit/entity/LivingEntity;DLio/github/butterflysmp/rpg/core/weapon/WeaponRegistry;' 'WeaponFire.class (str/b: the melee path without the verdict is gone)'
'--- controls'
Has $fire 'Player;Lorg/bukkit/entity/LivingEntity;DZLio/github/butterflysmp/rpg/paper/weapon/StrengthStamps;' 'WeaponFire.class (the absent needle''s class and form CAN match)'
Has $previous 'SE5:' 'GATE-summon-enchants.yml (the previous gate, kept)'
Has $index '- strength' 'index.yml (this gate indexed)'
$zip.Dispose()
