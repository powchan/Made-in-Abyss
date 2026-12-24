# Convert the selected, unedited release captures for the self-contained offline wiki.
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$Atlas,
    [Parameter(Mandatory=$true)][string]$Base,
    [Parameter(Mandatory=$true)][string]$Expedition,
    [Parameter(Mandatory=$true)][string]$Pair
)
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.Drawing
$project=Split-Path -Parent $PSScriptRoot
$dest=Join-Path $project '.cache\wiki-v2-photos'
New-Item -Path $dest -ItemType Directory -Force | Out-Null
$codec=[Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object MimeType -EQ 'image/jpeg'
$settings=New-Object Drawing.Imaging.EncoderParameters 1
$settings.Param[0]=[Drawing.Imaging.EncoderParameter]::new([Drawing.Imaging.Encoder]::Quality, [long]89)
$proofs = [ordered]@{}
function Convert-WikiCaptures([string]$Group, [string]$Source, [string]$Pattern) {
    $raw=Get-ChildItem -LiteralPath $Source -File -Filter '*.png' | Where-Object { $_.BaseName -match $Pattern }
    if (-not $raw) { throw "No matching proof in $Source" }
    foreach($file in $raw) {
        if ($proofs.Contains($file.BaseName)) { throw "Ambiguous photo $($file.BaseName)" }
        $saved=Join-Path $dest ($file.BaseName+'.jpg')
        $image=[Drawing.Image]::FromFile($file.FullName)
        try {$image.Save($saved,$codec,$settings)} finally {$image.Dispose()}
        $proofs[$file.BaseName]=[ordered]@{
            group=$Group
            png=(Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash.ToLowerInvariant()
            jpg=(Get-FileHash -LiteralPath $saved -Algorithm SHA256).Hash.ToLowerInvariant()
        }
    }
}
try {
    Convert-WikiCaptures 'atlas' $Atlas '^(hall-[1-7]|node-[1-7]|post-[1-7]|fauna-[1-7]-[1-3]|journal-(0|62)|seven-sets)$'
    Convert-WikiCaptures 'base' $Base '^(layer-[1-7]|00-bedrock|01-arrival|09-relay-placed|10-redirect|11-survey|06-clear|07-spill)$'
    Convert-WikiCaptures 'expedition' $Expedition '^(01-echo|02-brush|03-appraisal|04-fauna|05-collection|06-bell|07-emperor|08-mail)$'
    Convert-WikiCaptures 'pair' $Pair '^02-together$'
} finally {$settings.Dispose()}
if ($proofs.Count -ne 68) { throw "Expected 68 current release captures, got $($proofs.Count)" }
$proofs | ConvertTo-Json -Depth 3 | Set-Content -LiteralPath (Join-Path $dest 'manifest.json') -Encoding ascii
Get-ChildItem -LiteralPath $dest -File -Filter '*.jpg' | Measure-Object -Property Length -Sum | Select-Object Count,Sum
