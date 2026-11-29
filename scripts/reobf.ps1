param(
    [ValidateSet("all", "client", "server")]
    [string]$Side = "all"
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$sideArgs = Get-SideArg $Side
Invoke-RetroMcp (@("reobfuscate") + $sideArgs + @("-source=8", "-target=8", "-javacargs=-Xlint:-options"))

if ($Side -eq "all" -or $Side -eq "client") {
    $clientReobf = Join-Path $script:RepoRoot "minecraft\jars\reobfuscated.jar"
    if (-not (Test-Path $clientReobf)) {
        throw "Client reobfuscation failed: missing $clientReobf"
    }
}
if ($Side -eq "all" -or $Side -eq "server") {
    $serverReobf = Join-Path $script:RepoRoot "minecraft_server\jars\reobfuscated.jar"
    if (-not (Test-Path $serverReobf)) {
        throw "Server reobfuscation failed: missing $serverReobf"
    }
}
Write-Host "Reobfuscation succeeded ($Side)."
