$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try {
    .\gradlew.bat --no-daemon test installDist
    if ($LASTEXITCODE -ne 0) { throw "Gradle build failed." }

    $jpackage = Get-Command jpackage -ErrorAction Stop
    $inputPath = Join-Path $root "build\install\fennarith-windows-store\lib"
    $dest = Join-Path $root "build\msi"
    $arguments = @(
        "--type", "msi",
        "--name", "Fennarith",
        "--app-version", "1.0.0",
        "--description", "Fennarith Algebra Solver Pro",
        "--vendor", "Fennarith",
        "--icon", (Join-Path $PSScriptRoot "fennarith.ico"),
        "--input", $inputPath,
        "--main-jar", "fennarith-windows-store-1.0.0.jar",
        "--main-class", "com.fennarith.desktop.MainKt",
        "--dest", $dest,
        "--add-modules", "java.desktop",
        "--win-menu",
        "--win-upgrade-uuid", "9a2bda0c-b48c-4a51-a61e-2aa5fc3642e9"
    )
    & $jpackage.Source @arguments
    if ($LASTEXITCODE -ne 0) { throw "jpackage failed." }
} finally {
    Pop-Location
}
