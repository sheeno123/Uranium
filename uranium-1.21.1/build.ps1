# Compiles against the NeoForge 21.1.262 that CurseForge installed (only reads it). The game has Mojang's names there, so nothing has to be renamed.
param([string]$Work = "$env:TEMP\uranium-1.21.1", [string]$Jdk = $env:JAVA_HOME, [int]$Errors = 60)
$ErrorActionPreference = 'Stop'
$lib = "$env:USERPROFILE\curseforge\minecraft\Install\libraries"; $install = Split-Path $lib; $neo = "$lib\net\neoforged\neoforge\21.1.262"
New-Item -ItemType Directory -Force $Work, "$PSScriptRoot\build\libs" | Out-Null
$at = "$PSScriptRoot\src\main\resources\META-INF\accesstransformer.cfg"
$paths = foreach ($id in 'neoforge-21.1.262', '1.21.1') { (Get-Content "$install\versions\$id\$id.json" -Raw | ConvertFrom-Json).libraries.downloads.artifact.path | Where-Object { $_ -and (Test-Path "$lib\$_") } | ForEach-Object { "$lib\$_" } }
if (-not (Test-Path "$Work\game.jar") -or (Get-Item $at).LastWriteTime -gt (Get-Item "$Work\game.jar").LastWriteTime) {
    & "$Jdk\bin\java.exe" -cp ($paths | Where-Object { $_ -match '/asm-9[^/]*\.jar$' } | Select-Object -First 1) "$PSScriptRoot\Prepare.java" "$Work\game.jar" $at "$lib\net\minecraft\client\1.21.1-20240808.144430\client-1.21.1-20240808.144430-srg.jar" "$neo\neoforge-21.1.262-client.jar" "$neo\neoforge-21.1.262-universal.jar"
}
Add-Type -A System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead("$neo\neoforge-21.1.262-universal.jar")
$zip.Entries | Where-Object Name -like 'mixinextras*.jar' | ForEach-Object { [IO.Compression.ZipFileExtensions]::ExtractToFile($_, "$Work\mixinextras.jar", $true) }; $zip.Dispose()
$cp = @("$Work\game.jar", "$Work\mixinextras.jar") + $paths
function Build($set, $jar, $more) {
    $out = "$Work\$set"; if (Test-Path $out) { Remove-Item $out -Recurse -Force }; New-Item -ItemType Directory $out | Out-Null
    $sources = Get-ChildItem "$PSScriptRoot\src\$set\java" -Recurse -Filter *.java | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' }
    [IO.File]::WriteAllLines("$Work\$set.args", @('-proc:none', '-nowarn', '-encoding', 'UTF-8', '--release', '21', '-Xmaxerrs', '3000', '-d', "`"$($out.Replace('\', '/'))`"", '-cp', ('"' + (($cp + $more) -join ';').Replace('\', '/') + '"')) + $sources)
    cmd /c "`"$Jdk\bin\javac.exe`" `"@$Work\$set.args`" > `"$Work\$set.log`" 2>&1"; $code = $LASTEXITCODE
    if ($code) { "FAILED $set"; (Get-Content "$Work\$set.log" | Select-String 'error:' | Select-Object -First $Errors).Line; exit 1 }
    Copy-Item "$PSScriptRoot\src\$set\resources\*" $out -Recurse -Force
    if ($set -eq 'main') {
        # Every include is pasted in, so that the shaders also load where nothing knows ours
        $shaders = "$out\assets\uranium\shaders"; $text = @{}
        foreach ($name in 'land_paint', 'look', 'distant_land') { $t = [IO.File]::ReadAllText("$shaders\include\$name.glsl"); if ($name -eq 'distant_land') { $t = $t.Replace('#moj_import <uranium:look.glsl>', $text.look).Replace('#moj_import <uranium:land_paint.glsl>', $text.land_paint) } elseif ($name -eq 'look') { $t = $t.Replace('#version 150', '') }; $text[$name] = $t }
        Get-ChildItem "$shaders\core\*.fsh" | ForEach-Object { $t = [IO.File]::ReadAllText($_.FullName); [IO.File]::WriteAllText($_.FullName, $t.Replace('#moj_import <uranium:look.glsl>', $text.look).Replace('#moj_import <uranium:distant_land.glsl>', $text.distant_land)) }
        Remove-Item "$shaders\include\look.glsl", "$shaders\include\distant_land.glsl"
    }
    & "$Jdk\bin\jar.exe" --create --file "$PSScriptRoot\build\libs\$jar" -C $out .
}
Build main 'uranium-neoforge-1.21.1-0.1.2+test5.jar' @()
Build test 'uranium-selftest.jar' @("$Work\main")
'BUILT'