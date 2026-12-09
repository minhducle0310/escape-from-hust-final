# Builds the game and runs the regression bots and menu tests.
# Run from anywhere: .\tools\run-tests.ps1   (screenshots go to build\test-output)
# Tests run headlessly from the output folder, away from the player's save.
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$tools = Join-Path (Split-Path -Parent $root) "tools"
# The portable JDK next to the project if there is one, else JAVA_HOME, else whatever java is on PATH.
$portable = if (Test-Path $tools) { Get-ChildItem $tools -Directory -Filter "jdk-*" | Select-Object -First 1 }
if ($portable) { $jdk = Join-Path $portable.FullName "bin" }
elseif ($env:JAVA_HOME) { $jdk = Join-Path $env:JAVA_HOME "bin" }
else { $jdk = Split-Path -Parent (Get-Command javac).Source }
$javac = Join-Path $jdk "javac"; $java = Join-Path $jdk "java"
Set-Location $root

$classes = Join-Path $root "build\test-classes"
$out = Join-Path $root "build\test-output"
if (Test-Path -LiteralPath $classes) {
    if ((Resolve-Path -LiteralPath $classes).Path -ne $classes) { throw "Unexpected test classes path" }
    Remove-Item -LiteralPath $classes -Recurse -Force
}
New-Item -ItemType Directory -Force $classes, $out | Out-Null
& $javac -encoding UTF-8 --release 17 -d $classes (Get-ChildItem src, tests -Recurse -Filter *.java).FullName
if ($LASTEXITCODE -ne 0) { throw "compile failed" }

$headless = "-Djava.awt.headless=true"
$runs = @(
    @{ Name = "FlowTest"; Args = @($out) },
    @{ Name = "TutorialBot"; Args = @() },
    @{ Name = "CombatBot"; Args = @() },
    @{ Name = "CageTest"; Args = @($out) },
    @{ Name = "GoatBot"; Args = @("practice") }
)
Push-Location -LiteralPath $out
try {
    foreach ($run in $runs) {
        $name = $run.Name
        $runArgs = @($headless, "-cp", $classes, $name) + $run.Args
        Write-Host "== $name" -ForegroundColor Cyan
        & $java @runArgs
        if ($LASTEXITCODE -ne 0) { throw "$name failed ($LASTEXITCODE)" }
    }
} finally {
    Pop-Location
}
