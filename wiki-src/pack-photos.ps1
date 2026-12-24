# Export original in-game captures into a smaller format for the self-contained guide.
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.Drawing
$project=Split-Path -Parent $PSScriptRoot
$source=Join-Path $project 'release\来自深渊-1.20.4-Fabric-1.1.0\report\screenshots'
$dest=Join-Path $project '.cache\wiki-photos'
New-Item -Path $dest -ItemType Directory -Force | Out-Null
$codec=[Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object MimeType -EQ 'image/jpeg'
$settings=New-Object Drawing.Imaging.EncoderParameters 1
$settings.Param[0]=[Drawing.Imaging.EncoderParameter]::new([Drawing.Imaging.Encoder]::Quality, [long]89)
$selected='base/layer-1 base/layer-2 base/layer-3 base/layer-4 base/layer-5 base/layer-6 base/layer-7 base/00-bedrock base/01-arrival base/09-relay-placed base/10-redirect base/11-survey base/06-clear base/07-spill expedition/01-echo expedition/02-brush expedition/03-appraisal expedition/04-fauna expedition/05-collection expedition/06-bell expedition/07-emperor expedition/08-mail pair/02-together'
foreach($capture in $selected.Split(' ')) {
    $original=Join-Path $source ($capture+'.png')
    $saved=Join-Path $dest ((Split-Path -Leaf $capture)+'.jpg')
    $image=[Drawing.Image]::FromFile($original)
    try {$image.Save($saved,$codec,$settings)} finally {$image.Dispose()}
}
$settings.Dispose()
Get-ChildItem -LiteralPath $dest -File | Measure-Object -Property Length -Sum | Select-Object Count,Sum
