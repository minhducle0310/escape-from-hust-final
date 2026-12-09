# Builds one portable game file: dist\EscapeFromHUST-<version>.exe
# Double-click to play; no install, Java included. The first start unpacks it (about 20 s).
# Needs the portable JDK (..\..\tools\jdk-*) and warp-packer (..\..\tools\warp) next to the project.
param([string]$Version = "1.3.0")
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$tools = Join-Path (Split-Path -Parent $root) "tools"
$jdk = (Get-ChildItem $tools -Directory -Filter "jdk-*" | Select-Object -First 1).FullName + "\bin"
Set-Location $root

$build = Join-Path $root "build"
if (Test-Path $build) { Remove-Item -Recurse -Force $build }
New-Item -ItemType Directory -Force "$build\classes", "$build\input" | Out-Null

# Compile and copy all game assets (sprite sheets, art, fonts and licences).
& "$jdk\javac.exe" -encoding UTF-8 --release 25 -d "$build\classes" (Get-ChildItem src -Recurse -Filter *.java).FullName
Copy-Item -Recurse "assets" "$build\classes\assets"
& "$jdk\jar.exe" --create --file "$build\input\escape-from-hust.jar" --main-class Main -C "$build\classes" .
& "$jdk\java.exe" tools\MakeIcon.java "$build\escape-from-hust.ico"

# The game with its own trimmed Java runtime...
$img = Join-Path $build "appimage"
& "$jdk\jpackage.exe" --type app-image --name "EscapeFromHUST" --app-version $Version `
    --input "$build\input" --main-jar escape-from-hust.jar --main-class Main `
    --add-modules java.desktop --jlink-options "--strip-debug --no-man-pages --no-header-files" `
    --icon "$build\escape-from-hust.ico" --java-options "-Dsun.java2d.d3d=true" --dest $img

# ...wrapped into a single self-unpacking exe. The version is in the name so a new release
# unpacks fresh instead of reusing an older copy.
New-Item -ItemType Directory -Force dist | Out-Null
$out = Join-Path $root "dist\EscapeFromHUST-$Version.exe"
& (Join-Path $tools "warp\warp-packer.exe") --arch windows-x64 --input_dir "$img\EscapeFromHUST" `
    --exec EscapeFromHUST.exe --output $out
Get-Item $out | Select-Object Name, @{n = "MB"; e = { [math]::Round($_.Length / 1MB, 1) } }
