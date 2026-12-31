# Runs the built jar in the NeoForge 21.1.262 that CurseForge installed (only reads it), in a game folder of its own.
param([Parameter(Mandatory)][string]$GameDir, [string[]]$ExtraMods = @(), [switch]$AllOff, [string[]]$JvmArgs = @(), [string]$Options = '', [int]$TimeoutSeconds = 300, [string]$ForgeVersion = '21.1.262', [string]$Java = "$env:USERPROFILE\curseforge\minecraft\Install\java\java-runtime-delta\bin\java.exe")
$ErrorActionPreference = 'Stop'
$install = "$env:USERPROFILE\curseforge\minecraft\Install"; $id = "neoforge-$ForgeVersion"
$forge = Get-Content "$install\versions\$id\$id.json" -Raw | ConvertFrom-Json
$game = Get-Content "$install\versions\1.21.1\1.21.1.json" -Raw | ConvertFrom-Json
$seen = @{}
$paths = foreach ($lib in @($forge.libraries) + @($game.libraries)) {
    if ($lib.rules -and -not ($lib.rules | Where-Object { $_.action -eq 'allow' -and (-not $_.os -or $_.os.name -eq 'windows') })) { continue }
    $parts = $lib.name -split ':'; $key = "$($parts[0]):$($parts[1]):$($parts[3])"
    $file = "$install\libraries\$($lib.downloads.artifact.path)"
    if (-not $seen[$key] -and $lib.downloads.artifact.path -and (Test-Path $file)) { $seen[$key] = 1; $file }
}
New-Item -ItemType Directory -Force "$GameDir\mods", "$GameDir\config", "$GameDir\natives" | Out-Null
Get-ChildItem "$GameDir\mods" -Filter *.jar | Remove-Item
Copy-Item "$PSScriptRoot\build\libs\*.jar" "$GameDir\mods"
$ExtraMods | ForEach-Object { Copy-Item $_ "$GameDir\mods" }
if (Test-Path "$GameDir\saves\selftest") { Remove-Item "$GameDir\saves\selftest" -Recurse -Force }
if (Test-Path "$GameDir\selftest.txt") { Remove-Item "$GameDir\selftest.txt" }
# NeoForge 21.1 does not start if an option is in there twice, so the last one counts
$last = [ordered]@{}; "version:3955`npauseOnLostFocus:false`nonboardAccessibility:false`ntutorialStep:none`nsoundCategory_master:0.0`nrenderDistance:8`nmaxFps:260`nenableVsync:false`n$Options" -split "\r?\n" | Where-Object { $_ } | ForEach-Object { $last[($_ -split ":", 2)[0]] = $_ }
[IO.File]::WriteAllText("$GameDir\options.txt", ($last.Values -join "`n"))
if ($AllOff) {
    $ids = [regex]::Matches((Get-Content "$PSScriptRoot\src\main\java\dev\uranium\module\Modules.java" -Raw), '"((?:world|particles|threads|view|entities|generation|menus|sky|distant|shaders)\.[a-z_]+)"') | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique
    Set-Content "$GameDir\config\uranium.properties" (($ids | ForEach-Object { "$_=false" }) -join "`n") -Encoding ascii
}
$values = @{ library_directory = "$install\libraries"; classpath_separator = ';'; version_name = $id; natives_directory = "$GameDir\natives"; launcher_name = 'selftest'; launcher_version = '1'; classpath = ($paths -join ';')
    auth_player_name = 'Tester'; game_directory = $GameDir; assets_root = "$install\assets"; assets_index_name = $game.assetIndex.id; auth_uuid = '0000000000004000800000000000000a'; auth_access_token = '0'; user_type = 'legacy'; version_type = 'release'; clientid = '0'; auth_xuid = '0' }
function Expand-Args($list) { foreach ($a in $list) { if ($a -is [string]) { [regex]::Replace($a, '\$\{(\w+)\}', { param($m) $values[$m.Groups[1].Value] }) } } }
$all = @('-Xmx4G') + $JvmArgs + (Expand-Args $game.arguments.jvm) + (Expand-Args $forge.arguments.jvm) + $forge.mainClass + (Expand-Args $game.arguments.game) + (Expand-Args $forge.arguments.game)
[IO.File]::WriteAllLines("$GameDir\args.txt", ($all | ForEach-Object { '"' + $_.Replace('\', '/').Replace('"', '\"') + '"' }))
$process = Start-Process $Java "@`"$GameDir\args.txt`"" -WorkingDirectory $GameDir -PassThru -WindowStyle Hidden -RedirectStandardOutput "$GameDir\out.log" -RedirectStandardError "$GameDir\err.log"
$end = (Get-Date).AddSeconds($TimeoutSeconds)
while (-not $process.WaitForExit(3000)) { $broken = Select-String "$GameDir\out.log" -Pattern "The shader .* does not work here|Distant land does not work here|Mod loading has failed" -Quiet; if ($broken -or (Get-Date) -gt $end) { $process.Kill(); $process.WaitForExit(); if ($broken) { 'BROKEN' } else { 'TIMED OUT' } } }
"seconds: $([int]((Get-Date) - $process.StartTime).TotalSeconds)"
if (Test-Path "$GameDir\selftest.txt") { Get-Content "$GameDir\selftest.txt" } else { 'NO RESULT'; Get-Content "$GameDir\out.log" -Tail 40; Get-Content "$GameDir\err.log" -Tail 20 }
