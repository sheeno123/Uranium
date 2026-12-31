# Builds Uranium for Fabric 1.20.1 and 1.21.1 out of the two projects next to this folder. Works in the temp folder, or OneDrive would upload the unpacked game.
param([Parameter(Mandatory)][string]$Gradle, [string]$Work = "$env:TEMP\uranium-fabric", [string[]]$Tasks = @('assemble'))
$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force $Work, "$PSScriptRoot\build" | Out-Null
robocopy $PSScriptRoot $Work /MIR /XD build .gradle /NFL /NDL /NJH /NJS | Out-Null
# into a file and without a daemon, which would keep a pipe open and this waiting
cmd /c "`"$Gradle`" -p `"$Work`" --no-daemon --console=plain `"-PforgeProjects=$((Split-Path $PSScriptRoot).Replace('\', '/'))`" $Tasks > `"$Work\build.log`" 2>&1"
$code = $LASTEXITCODE
Get-Content "$Work\build.log" | Select-String 'error:|warning: (Unable|Cannot|@)|FAILED|wrong|no longer|BUILD|Could not' | Select-Object -First 80 | ForEach-Object Line
if ($code) { exit 1 }
Get-ChildItem "$Work\1.2*\build\libs\*.jar" | Where-Object Name -notmatch 'sources' | ForEach-Object { Copy-Item $_.FullName "$PSScriptRoot\build"; "$($_.Name) $([int]($_.Length / 1KB)) KB" }
