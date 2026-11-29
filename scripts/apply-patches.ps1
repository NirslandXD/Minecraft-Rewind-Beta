param(
    [ValidateSet("all", "client", "server")]
    [string]$Side = "all"
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

if ($Side -eq "all" -or $Side -eq "client") {
    Invoke-PatchTool apply-workspace `
        "minecraft\src_original" `
        "minecraft\src" `
        "src\patches\client" `
        "src\common" `
        "src\client" `
        "src\resources\common" `
        "src\resources\client"
}

if ($Side -eq "all" -or $Side -eq "server") {
    Invoke-PatchTool apply-workspace `
        "minecraft_server\src_original" `
        "minecraft_server\src" `
        "src\patches\server" `
        "src\common" `
        "src\server" `
        "src\resources\common" `
        "src\resources\server"
}
