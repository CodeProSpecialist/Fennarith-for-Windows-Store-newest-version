# Fennarith Microsoft Store helper.
#
# Fennarith asks Microsoft Store about its license and updates through this
# script, run in its own Windows PowerShell 5.1 process, the same way
# Fennarith runs its Store checks in a helper process: a Store hang or crash
# can never take the calculator down. Launched by the packaged app, the
# process inherits Fennarith's package identity, which StoreContext needs.
#
# Usage:  powershell -NoProfile -ExecutionPolicy Bypass -File store-helper.ps1 family|license|updates
# Output: one line, "FENNARITH-STORE " followed by JSON.

param([Parameter(Mandatory = $true)][string]$Kind)

$ErrorActionPreference = 'Stop'
$tag = 'FENNARITH-STORE '

function Answer($table) {
    Write-Output ($tag + ($table | ConvertTo-Json -Compress))
    exit 0
}

try {
    Add-Type -AssemblyName System.Runtime.WindowsRuntime
    $asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
        $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
        $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
    } | Select-Object -First 1

    function Await($operation, [Type]$resultType, [int]$seconds) {
        $task = $asTask.MakeGenericMethod($resultType).Invoke($null, @($operation))
        if (-not $task.Wait($seconds * 1000)) { throw "Microsoft Store did not answer within $seconds seconds (timeout)." }
        return $task.Result
    }

    [Windows.ApplicationModel.Package, Windows.ApplicationModel, ContentType = WindowsRuntime] | Out-Null
    $family = $null
    try { $family = [Windows.ApplicationModel.Package]::Current.Id.FamilyName } catch { $family = $null }

    if ($Kind -eq 'family') { Answer @{ ok = $true; family = $family } }
    if (-not $family) { Answer @{ ok = $false; problem = 'not running as the Microsoft Store package' } }

    [Windows.Services.Store.StoreContext, Windows.Services.Store, ContentType = WindowsRuntime] | Out-Null
    $context = [Windows.Services.Store.StoreContext]::GetDefault()

    if ($Kind -eq 'license') {
        $license = Await ($context.GetAppLicenseAsync()) ([Windows.Services.Store.StoreAppLicense]) 15
        $expiration = $null
        if ($license.IsTrial) { $expiration = $license.ExpirationDate.UtcDateTime.ToString('o') }
        $sku = [string]$license.SkuStoreId
        Answer @{
            ok = $true
            active = [bool]$license.IsActive
            trial = [bool]$license.IsTrial
            expiration = $expiration
            productId = ($sku -split '/')[0]
        }
    }
    if ($Kind -eq 'updates') {
        $listType = [System.Collections.Generic.IReadOnlyList[Windows.Services.Store.StorePackageUpdate]]
        $updates = Await ($context.GetAppAndOptionalStorePackageUpdatesAsync()) $listType 30
        Answer @{ ok = $true; updates = [int]$updates.Count }
    }
    Answer @{ ok = $false; problem = "unknown query $Kind" }
} catch {
    Answer @{ ok = $false; problem = [string]$_.Exception.Message }
}
