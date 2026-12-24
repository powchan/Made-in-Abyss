# Runs a QA-only Fabric profile using the installed 1.20.4 libraries.
# It never reads launcher accounts or writes into the existing game directory.
[CmdletBinding()]
param(
    [string]$MinecraftHome = (Join-Path $env:APPDATA '.minecraft'),
    [string]$JavaHome = $env:JAVA_HOME,
    [string]$GradleCache = $env:GRADLE_USER_HOME,
    [switch]$ExistingWorld,
    [switch]$Expedition,
    [switch]$Atlas,
    [switch]$Sites,
    [switch]$Loadout,
    [switch]$Route,
    [string]$MigrateFrom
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
$modVersion = ((Get-Content -LiteralPath (Join-Path $root 'gradle.properties') | Where-Object { $_ -like 'mod_version=*' }) -split '=')[1]
$release = Join-Path $root ("build\libs\Made-in-Abyss-1.20.4-Fabric-{0}.jar" -f $modVersion)
$driver = Join-Path $root 'build\probe\client-driver.jar'
$run = Join-Path $root ("run\packaged-{0}" -f (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
$mods = Join-Path $run 'mods'
New-Item -ItemType Directory -Path $mods -Force | Out-Null
Copy-Item -LiteralPath $api,$driver -Destination $mods
Copy-Item -LiteralPath (Join-Path $root 'tools\probe-options.txt') -Destination (Join-Path $run 'options.txt')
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
        '-Xmx4G', '-Dfile.encoding=UTF-8', '-Ddeepwell.probe=true',
        '-cp', ($cp -join ';'), 'net.fabricmc.loader.impl.launch.knot.KnotClient',
        '--gameDir', $run, '--assetsDir', $assets, '--assetIndex', $index,
        '--username','DeepwellQA','--version','1.20.4','--accessToken','FabricMC',
        '--width','1280','--height','720'
    )
    if ($Expedition) { $arguments = @('-Ddeepwell.expedition=true') + $arguments }
    if ($Atlas) { $arguments = @('-Ddeepwell.atlas=true') + $arguments }
    if ($Route) { $arguments = @('-Ddeepwell.route=true') + $arguments }
    if ($Loadout) { $arguments = @('-Ddeepwell.loadout=true') + $arguments }
    if ($Sites) { $arguments = @('-Ddeepwell.atlas=true','-Ddeepwell.sites=true') + $arguments }
    if ($MigrateFrom) {
        if ($ExistingWorld -or $Expedition) { throw 'Select a single migration scenario.' }
        $old = (Resolve-Path -LiteralPath $MigrateFrom).Path
        if ([IO.Path]::GetFileName($old) -notmatch '^deepwell-1\.20\.4-(1\.[01]\.0|2\.0\.0)\.jar$') { throw 'Expected a 1.0.0, 1.1.0 or 2.0.0 archived jar.' }
        $previousVersion=$Matches[1]
        $priorCopy = Join-Path $mods 'legacy-test.jar'
        Copy-Item -LiteralPath $old -Destination $priorCopy
        $arguments = @('-Ddeepwell.migration=true',"-Ddeepwell.previous=$previousVersion","-Ddeepwell.current=$modVersion") + $arguments
        & $java '-Ddeepwell.seedLegacy=true' @arguments
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath 'legacy-meta.txt')) {
            throw 'Could not create legacy control world.'
        }
        Copy-Item -LiteralPath 'logs\latest.log' -Destination 'before-upgrade.log'
        Rename-Item -LiteralPath $priorCopy -NewName 'legacy-test.jar.disabled'
    }
    if ($ExistingWorld) {
        & $java '-Ddeepwell.prepare=true' @arguments
        if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath 'baseline-ok.txt')) {
            throw 'Could not prepare the overworld-only control save.'
        }
        Copy-Item -LiteralPath 'logs\latest.log' -Destination 'baseline.log'
        $arguments = @('-Ddeepwell.upgrade=true') + $arguments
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
