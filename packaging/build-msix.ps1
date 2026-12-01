# Package Fennarith as an .msix for the Microsoft Store.
#
# The MSIX package (not the MSI) is what gives Fennarith a Microsoft Store
# license, so the 30-day free trial, purchase, Restore purchase and Store
# update notices all need this build.
#
# Needs: JDK 21 (jpackage) and the Windows 11 SDK 10.0.26100.0 (MakeAppx).
# The first run asks for the three identity values from Partner Center
# (Product management > Product identity) and saves them in
# packaging\msix\store-identity.txt. It also asks for the version: a new
# app's first upload must be 1.0.0.0, and every later upload must be higher.

# Unattended (GitHub Actions): pass -Name, -Publisher, -PublisherDisplayName and
# -Version; nothing is asked and no identity file is written.

param(
    [string]$Name,
    [string]$Publisher,
    [string]$PublisherDisplayName,
    [string]$Version
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$unattended = [bool]($Name -and $Publisher -and $Version)
$msix = Join-Path $PSScriptRoot "msix"
$identityFile = Join-Path $msix "store-identity.txt"
$versionFile = Join-Path $msix "version.txt"
# MakeAppx from the newest installed Windows 10/11 SDK.
$makeAppx = Get-ChildItem "C:\Program Files (x86)\Windows Kits\10\bin\*\x64\makeappx.exe" -ErrorAction SilentlyContinue |
    Sort-Object { [version]($_.Directory.Parent.Name) } | Select-Object -Last 1 -ExpandProperty FullName
if (-not $makeAppx) {
    throw "MakeAppx.exe not found. Install the Windows 11 SDK from the Visual Studio Installer."
}
Write-Host "Using $makeAppx"
foreach ($asset in "StoreLogo.png", "Square44x44Logo.png", "Square150x150Logo.png", "Square310x310Logo.png", "Wide310x150Logo.png") {
    if (-not (Test-Path (Join-Path $msix "Assets\$asset"))) { throw "Missing MSIX asset: $asset" }
}

# ---- Store identity: saved after the first run ----
$identity = @{}
if ($unattended) {
    $identity.Name = $Name
    $identity.Publisher = $Publisher
    $identity.PublisherDisplayName = if ($PublisherDisplayName) { $PublisherDisplayName } else { "David Roark" }
} elseif (Test-Path $identityFile) {
    Get-Content $identityFile | ForEach-Object {
        $k, $v = $_ -split "=", 2
        if ($k) { $identity[$k.Trim()] = $v.Trim() }
    }
    Write-Host "Saved Store identity: $($identity.Name)  $($identity.Publisher)  $($identity.PublisherDisplayName)"
    $answer = Read-Host "Use the saved identity? [Y/n]"
    if ($answer -match '^(n|no)$') { $identity = @{} }
}
if (-not $identity.Name) {
    Write-Host "Enter the three identity values from Partner Center (Product management > Product identity):"
    $identity.Name = Read-Host "Package identity name (e.g. DavidRoark.Fennarith)"
    $identity.Publisher = Read-Host "Publisher (CN=...)"
    $identity.PublisherDisplayName = Read-Host "Publisher display name (e.g. David Roark)"
    @("Name=$($identity.Name)", "Publisher=$($identity.Publisher)", "PublisherDisplayName=$($identity.PublisherDisplayName)") |
        Set-Content -Encoding UTF8 $identityFile
}

# ---- Version: four parts, the last 0 ----
if ($unattended) {
    $version = $Version
} else {
    $last = if (Test-Path $versionFile) { (Get-Content $versionFile -Raw).Trim() } else { "" }
    $suggested = if ($last) { $p = $last.Split("."); "$($p[0]).$($p[1]).$([int]$p[2] + 1).0" } else { "1.0.0.0" }
    $version = Read-Host "Package version [$suggested]"
    if (-not $version) { $version = $suggested }
}
if ($version -notmatch '^\d+\.\d+\.\d+\.0$') { throw "The version must look like 1.0.0.0, with the last part 0." }

Push-Location $root
try {
    .\gradlew.bat --no-daemon test installDist
    if ($LASTEXITCODE -ne 0) { throw "Gradle build failed." }

    # ---- The app image: Fennarith.exe plus its own Java runtime ----
    $image = Join-Path $root "build\app-image"
    if (Test-Path $image) { Remove-Item -Recurse -Force $image }
    $jar = Get-ChildItem (Join-Path $root "build\install\fennarith-windows-store\lib") -Filter "fennarith-windows-store-*.jar" | Select-Object -First 1
    & (Get-Command jpackage -ErrorAction Stop).Source @(
        "--type", "app-image",
        "--name", "Fennarith",
        "--app-version", ($version -replace '\.0$', ''),
        "--description", "Fennarith Algebra Solver Pro",
        "--vendor", $identity.PublisherDisplayName,
        "--icon", (Join-Path $PSScriptRoot "fennarith.ico"),
        "--input", (Join-Path $root "build\install\fennarith-windows-store\lib"),
        "--main-jar", $jar.Name,
        "--main-class", "com.fennarith.desktop.MainKt",
        "--dest", $image,
        "--add-modules", "java.desktop"
    )
    if ($LASTEXITCODE -ne 0) { throw "jpackage failed." }

    # ---- Stage the package: the app image, the manifest and the logos ----
    $stage = Join-Path $root "build\msix-stage"
    if (Test-Path $stage) { Remove-Item -Recurse -Force $stage }
    Copy-Item -Recurse (Join-Path $image "Fennarith") $stage
    Copy-Item -Recurse (Join-Path $msix "Assets") (Join-Path $stage "Assets")
    # GPL-3.0: ship the license text and third-party notices with the app.
    Copy-Item (Join-Path $root "LICENSE") $stage
    Copy-Item (Join-Path $root "THIRD_PARTY_NOTICES.md") $stage
    (Get-Content (Join-Path $msix "AppxManifest.xml") -Raw).
        Replace("__IDENTITY_NAME__", $identity.Name).
        Replace("__PUBLISHER__", $identity.Publisher).
        Replace("__PUBLISHER_DISPLAY__", [Security.SecurityElement]::Escape($identity.PublisherDisplayName)).
        Replace("__VERSION__", $version) |
        Set-Content -Encoding UTF8 (Join-Path $stage "AppxManifest.xml")

    $output = Join-Path $root "build\Fennarith.msix"
    & $makeAppx pack /d $stage /p $output /o
    if ($LASTEXITCODE -ne 0) { throw "MakeAppx failed." }
    if (-not $unattended) { Set-Content -Encoding UTF8 $versionFile $version }
    Write-Host ""
    Write-Host "Built $output (version $version)."
    Write-Host "Upload it in Partner Center. The Store signs it; set up the free trial under Pricing and availability > Free trial: 30 days."
} finally {
    Pop-Location
}
