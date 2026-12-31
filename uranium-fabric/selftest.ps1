# Runs the built jar in the Fabric that CurseForge installed (only reads it), in a game folder of its own. ExtraMods: the other jars, at least Fabric API.
param([Parameter(Mandatory)][string]$GameDir, [Parameter(Mandatory)][ValidateSet('1.20.1', '1.21.1')][string]$Game, [Parameter(Mandatory)][string[]]$ExtraMods, [string[]]$JvmArgs = @(), [string]$Options = '', [int]$TimeoutSeconds = 280, [string]$Loader = '0.20.1', [string]$Java = '')
$ErrorActionPreference = 'Stop'
$install = "$env:USERPROFILE\curseforge\minecraft\Install"
$id = "fabric-loader-$Loader-$Game"
if (-not $Java) { $Java = "$install\java\java-runtime-$(if ($Game -eq '1.20.1') { 'gamma' } else { 'delta' })\bin\java.exe" }
# the same for every version of the game, except for one library
$fabric = (Get-Content "$install\versions\fabric-loader-$Loader-1.20.1\fabric-loader-$Loader-1.20.1.json" -Raw).Replace('intermediary:1.20.1', "intermediary:$Game") | ConvertFrom-Json
$vanilla = Get-Content "$install\versions\$Game\$Game.json" -Raw | ConvertFrom-Json
$paths = @($fabric.libraries | ForEach-Object { $n = $_.name -split ':'; "$install\libraries\$($n[0].Replace('.', '\'))\$($n[1])\$($n[2])\$($n[1])-$($n[2]).jar" })
$paths += foreach ($lib in $vanilla.libraries) {
    if ($lib.rules -and -not ($lib.rules | Where-Object { $_.action -eq 'allow' -and (-not $_.os -or $_.os.name -eq 'windows') })) { continue }
    if ($lib.downloads.artifact.path) { "$install\libraries\$($lib.downloads.artifact.path)" }
}
$paths += "$install\versions\$Game\$Game.jar"
$paths | Where-Object { -not (Test-Path $_) } | ForEach-Object { "missing: $_" }
New-Item -ItemType Directory -Force "$GameDir\mods", "$GameDir\config", "$GameDir\natives" | Out-Null
Get-ChildItem "$GameDir\mods" -Filter *.jar | Remove-Item
Copy-Item "$PSScriptRoot\build\uranium-fabric-$Game-*.jar" "$GameDir\mods"
$ExtraMods | ForEach-Object { Copy-Item $_ "$GameDir\mods" }
if (Test-Path "$GameDir\saves\selftest") { Remove-Item "$GameDir\saves\selftest" -Recurse -Force }
if (Test-Path "$GameDir\selftest.txt") { Remove-Item "$GameDir\selftest.txt" }
$last = [ordered]@{}; "version:$(if ($Game -eq '1.20.1') { 3465 } else { 3955 })`npauseOnLostFocus:false`nonboardAccessibility:false`ntutorialStep:none`nsoundCategory_master:0.0`nrenderDistance:8`nmaxFps:260`nenableVsync:false`n$Options" -split "\r?\n" | Where-Object { $_ } | ForEach-Object { $last[($_ -split ':', 2)[0]] = $_ }
[IO.File]::WriteAllText("$GameDir\options.txt", ($last.Values -join "`n"))
$values = @{ library_directory = "$install\libraries"; classpath_separator = ';'; version_name = $id; natives_directory = "$GameDir\natives"; launcher_name = 'selftest'; launcher_version = '1'; classpath = ($paths -join ';')
    auth_player_name = 'Tester'; game_directory = $GameDir; assets_root = "$install\assets"; assets_index_name = $vanilla.assetIndex.id; auth_uuid = '0000000000004000800000000000000a'; auth_access_token = '0'; user_type = 'legacy'; version_type = 'release'; clientid = '0'; auth_xuid = '0' }
function Expand-Args($list) { foreach ($a in $list) { if ($a -is [string]) { [regex]::Replace($a, '\$\{(\w+)\}', { param($m) $values[$m.Groups[1].Value] }) } } }
$all = @('-Xmx4G') + $JvmArgs + (Expand-Args $vanilla.arguments.jvm) + $fabric.mainClass + (Expand-Args $vanilla.arguments.game)
[IO.File]::WriteAllLines("$GameDir\args.txt", ($all | ForEach-Object { '"' + $_.Replace('\', '/').Replace('"', '\"') + '"' }))
$process = Start-Process $Java "@`"$GameDir\args.txt`"" -WorkingDirectory $GameDir -PassThru -WindowStyle Hidden -RedirectStandardOutput "$GameDir\out.log" -RedirectStandardError "$GameDir\err.log"
$end = (Get-Date).AddSeconds($TimeoutSeconds)
while (-not $process.WaitForExit(2000)) { $broken = Select-String "$GameDir\out.log" -Pattern 'The shader .* does not work here|Distant land does not work here|Incompatible mods found' -Quiet; if ($broken -or (Get-Date) -gt $end) { $process.Kill(); $process.WaitForExit(); if ($broken) { 'BROKEN' } else { 'TIMED OUT' } } }
"seconds: $([int]((Get-Date) - $process.StartTime).TotalSeconds)"
if (Test-Path "$GameDir\selftest.txt") { Get-Content "$GameDir\selftest.txt" } else { 'NO RESULT'; Get-Content "$GameDir\out.log" -Tail 40; Get-Content "$GameDir\err.log" -Tail 20 }
