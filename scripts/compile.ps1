param(
    [ValidateSet("all", "client", "server")]
    [string]$Side = "all"
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$sideArgs = Get-SideArg $Side
Invoke-RetroMcp (@("recompile") + $sideArgs + @("-source=8", "-target=8", "-javacargs=-Xlint:-options"))

if ($Side -eq "all" -or $Side -eq "client") {
    $clientMain = Join-Path $script:RepoRoot "minecraft\bin\net\minecraft\client\Minecraft.class"
    if (-not (Test-Path $clientMain)) {
        throw "Client compile verification failed: missing $clientMain"
    }
}
if ($Side -eq "all" -or $Side -eq "server") {
    $serverMain = Join-Path $script:RepoRoot "minecraft_server\bin\net\minecraft\server\MinecraftServer.class"
    if (-not (Test-Path $serverMain)) {
        throw "Server compile verification failed: missing $serverMain"
    }
}
Write-Host "Compilation succeeded ($Side)."
