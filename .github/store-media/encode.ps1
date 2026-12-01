$ErrorActionPreference = 'Stop'
$stills = 'build/trailer-stills'
$output = 'build/store-media'
$clipPaths = for ($i = 0; $i -lt 9; $i++) {
    $number = '{0:d2}' -f $i
    $clip = "$stills/clip-$number.mp4"
    $seconds = if ($i -eq 0 -or $i -eq 8) { 3 } else { 4 }
    $fadeStart = $seconds - 0.2
    ffmpeg -nostdin -y -loglevel error -loop 1 -framerate 30 -i "$stills/$number.png" -t $seconds -vf "fade=t=in:st=0:d=0.2,fade=t=out:st=${fadeStart}:d=0.2,format=yuv420p" -c:v libx264 -preset ultrafast -crf 17 -threads 4 $clip
    if ($LASTEXITCODE -ne 0) { throw "Encoding slide $number failed." }
    "file 'clip-$number.mp4'"
}
$clipPaths | Set-Content -Encoding ascii "$stills/playlist.txt"
ffmpeg -nostdin -y -loglevel error -f concat -safe 0 -i "$stills/playlist.txt" -c copy -movflags +faststart "$output/Fennarith-trailer-4K.mp4"
if ($LASTEXITCODE -ne 0) { throw 'Assembling the 4K trailer failed.' }
ffmpeg -nostdin -y -loglevel error -i "$output/Fennarith-trailer-4K.mp4" -vf 'scale=1920:1080:flags=lanczos' -c:v libx264 -preset fast -crf 18 -threads 4 -movflags +faststart "$output/Fennarith-trailer-1080p.mp4"
if ($LASTEXITCODE -ne 0) { throw 'Encoding the 1080p trailer failed.' }

function Verify-Resolution($path, $expected) {
    $dimensions = ffprobe -v error -select_streams v:0 -show_entries stream=width,height -of csv=s=x:p=0 $path
    if ($LASTEXITCODE -ne 0 -or $dimensions -ne $expected) { throw "Unexpected dimensions in $path ($dimensions)." }
    Write-Host "$path $dimensions"
}
Verify-Resolution "$output/Fennarith-trailer-4K.mp4" '3840x2160'
Verify-Resolution "$output/Fennarith-trailer-1080p.mp4" '1920x1080'
Verify-Resolution "$output/Fennarith-trailer-thumbnail-1080p.png" '1920x1080'
Verify-Resolution "$output/Fennarith-super-hero-4K.png" '3840x2160'
$screenshots = @(Get-ChildItem "$output/screenshots/*.png")
if ($screenshots.Count -ne 7) { throw 'Expected seven screenshots.' }
foreach ($screenshot in $screenshots) { Verify-Resolution $screenshot.FullName '1920x1080' }
ffmpeg -nostdin -loglevel error -xerror -i "$output/Fennarith-trailer-4K.mp4" -f null -
if ($LASTEXITCODE -ne 0) { throw 'The 4K file did not decode cleanly.' }
ffmpeg -nostdin -loglevel error -xerror -i "$output/Fennarith-trailer-1080p.mp4" -f null -
if ($LASTEXITCODE -ne 0) { throw 'The 1080p file did not decode cleanly.' }
