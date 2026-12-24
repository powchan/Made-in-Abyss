# Runs a QA-only Fabric profile using the installed 1.20.4 libraries.
# It never reads launcher accounts or writes into the existing game directory.
[CmdletBinding()]
param(
    [string]$MinecraftHome = (Join-Path $env:APPDATA '.minecraft'),
    [string]$JavaHome = $env:JAVA_HOME,
    [string]$GradleCache = $env:GRADLE_USER_HOME,
    [string]$TestJar,
    [ValidateSet('both','pair','timing','cold','seal')][string]$Scope = 'seal',
    [ValidateRange(1,3)][int]$Runs = 1,
    [string]$StopUtc = '',
    [switch]$SamplePauses
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
if (-not $JavaHome) { $JavaHome = 'C:\Program Files\Java\jdk-17' }
if (-not $GradleCache) { $GradleCache = Join-Path $env:USERPROFILE '.gradle' }
$java = Join-Path $JavaHome 'bin\java.exe'
$game = Join-Path $MinecraftHome 'versions\1.20.4'
$base = Get-Content -LiteralPath (Join-Path $game '1.20.4.json') -Raw | ConvertFrom-Json
$fabric = Get-Content -LiteralPath (Join-Path $MinecraftHome 'versions\fabric-loader-0.15.6-1.20.4\fabric-loader-0.15.6-1.20.4.json') -Raw | ConvertFrom-Json
$libs = Join-Path $MinecraftHome 'libraries'
$cp = [System.Collections.Generic.List[string]]::new()
foreach ($lib in $fabric.libraries) {
    $group, $name, $version = $lib.name.Split(':')
    $cp.Add((Join-Path $libs ("{0}/{1}/{2}/{1}-{2}.jar" -f $group.Replace('.','/'),$name,$version)))
}
foreach ($lib in $base.libraries) {
    if ($lib.name -match 'linux|macos|windows-x86|windows-arm64|java-objc-bridge') { continue }
    $cp.Add((Join-Path $libs $lib.downloads.artifact.path))
}
$client = Join-Path $game '1.20.4.jar'
if ((Get-FileHash -LiteralPath $client -Algorithm SHA1).Hash -ne $base.downloads.client.sha1) {
    throw 'Expected the unmodified 1.20.4 client jar.'
}
$cp.Add($client)
foreach ($lib in $cp) {
    if (-not (Test-Path -LiteralPath $lib -PathType Leaf)) { throw "Missing installed library $lib" }
}
$apiPath = Join-Path $GradleCache 'caches\modules-2\files-2.1\net.fabricmc.fabric-api\fabric-api\0.96.11+1.20.4'
$api = (Get-ChildItem -LiteralPath $apiPath -Recurse -File -Filter 'fabric-api-0.96.11+1.20.4.jar' | Select-Object -First 1).FullName
if ((Get-FileHash -LiteralPath $api -Algorithm SHA1).Hash -ne '5537a4592773739e7279f3685445a84af49fde56') {
    throw 'Wrong Fabric API artifact.'
}
$at = [DateTimeOffset]::UtcNow
$end = if ($StopUtc) { [DateTimeOffset]::Parse($StopUtc) } else { $at.AddMinutes(25) }
if (($end - $at).TotalSeconds -lt 540) { throw 'QA deadline too near to start another run.' }
if (-not $TestJar) { $TestJar = 'build\libs\deepwell-1.20.4-1.0.1.jar' }
$release = (Resolve-Path -LiteralPath (Join-Path $root $TestJar)).Path
if (-not $release.StartsWith(($root + '\'),[StringComparison]::OrdinalIgnoreCase)) { throw 'Use a local project build.' }
$driver = Join-Path $root 'build\review\review.jar'
$run = Join-Path $root ("run\review-{0}" -f (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
$mods = Join-Path $run 'mods'
New-Item -ItemType Directory -Path $mods -Force | Out-Null
Copy-Item -LiteralPath $api,$driver -Destination $mods
$options = (Get-Content -Raw -LiteralPath (Join-Path $root 'tools\probe-options.txt')).Replace('renderDistance:7','renderDistance:4').Replace('simulationDistance:5','simulationDistance:4').Replace('maxFps:45','maxFps:30')
Set-Content -LiteralPath (Join-Path $run 'options.txt') -Value $options -Encoding ascii
$assets = Join-Path $GradleCache 'caches\fabric-loom\assets'
$index = '1.20.4-12'
if (-not (Test-Path -LiteralPath (Join-Path $assets 'indexes\1.20.4-12.json'))) {
    $assets = Join-Path $MinecraftHome 'assets'
    $index = '12'
}
$hash = (Get-FileHash -LiteralPath $release -Algorithm SHA256).Hash
Write-Output "Testing release SHA-256 $hash in $run"
Push-Location -LiteralPath $run
try {
    $arguments = @(
        '-Xms1G', '-Xmx4G', '-Dfile.encoding=UTF-8', '-Ddeepwell.review=true', "-Ddeepwell.scope=$Scope", "-Ddeepwell.runs=$Runs",
        "-Ddeepwell.stop=$($end.ToUnixTimeMilliseconds())", '-cp', ($cp -join ';'), 'net.fabricmc.loader.impl.launch.knot.KnotClient',
        '--gameDir', $run, '--assetsDir', $assets, '--assetIndex', $index,
        '--username','DeepwellQA','--version','1.20.4','--accessToken','FabricMC',
        '--width','960','--height','540'
    )
    if ($SamplePauses) {
        $jfc=Join-Path $root 'review\pause.jfc'
        $arguments=@("-XX:StartFlightRecording=settings=$jfc,filename=pauses.jfr,dumponexit=true,maxsize=32m") + $arguments
    }
    Copy-Item -LiteralPath $release -Destination $mods
    & $java @arguments
    if ($LASTEXITCODE -ne 0) { throw "Packaged client exited with $LASTEXITCODE" }
    $report = Get-ChildItem -LiteralPath (Join-Path $run 'proof') -Filter 'PASS.txt' -File -Recurse | Select-Object -First 1
    if (-not $report) { throw 'The integration scenario did not reach its final assertion.' }
    Set-Content -LiteralPath (Join-Path $report.DirectoryName 'release-sha256.txt') -Value $hash -Encoding ascii
    Get-Content -LiteralPath $report.FullName
} finally {
    Pop-Location
}
