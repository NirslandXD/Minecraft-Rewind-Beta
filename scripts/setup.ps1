param(
    [switch]$Force
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

Ensure-BuildTools

Write-Host "Preparing checksum-pinned Beta 1.7.3 build inputs..."
& python (Join-Path $script:RepoRoot "tools/prepare_inputs.py")
if ($LASTEXITCODE -ne 0) { throw "Pinned RetroMCP input setup failed" }
Invoke-PatchTool verify-lock $script:LockFile

$clientReady = (Test-Path (Join-Path $script:RepoRoot "minecraft\src_original\net\minecraft\client\Minecraft.java")) `
    -and (Test-Path (Join-Path $script:RepoRoot "minecraft\jars\deobfuscated.jar")) `
    -and (Test-Path (Join-Path $script:RepoRoot "minecraft\md5\original.md5")) `
    -and (Test-Path (Join-Path $script:RepoRoot "minecraft\bin\net\minecraft\client\Minecraft.class"))
$serverReady = (Test-Path (Join-Path $script:RepoRoot "minecraft_server\src_original\net\minecraft\server\MinecraftServer.java")) `
    -and (Test-Path (Join-Path $script:RepoRoot "minecraft_server\jars\deobfuscated.jar")) `
    -and (Test-Path (Join-Path $script:RepoRoot "minecraft_server\md5\original.md5")) `
    -and (Test-Path (Join-Path $script:RepoRoot "minecraft_server\bin\net\minecraft\server\MinecraftServer.class"))

if ($Force -or (-not $clientReady) -or (-not $serverReady)) {
    Write-Host "Decompiling Minecraft Beta 1.7.3 client and server..."
    Invoke-RetroMcp @("decompile", "-source=8", "-target=8", "-javacargs=-Xlint:-options")
} else {
    Write-Host "Decompiled client and server workspaces already present."
}

& (Join-Path $PSScriptRoot "apply-patches.ps1")
Write-Host "Setup complete. Separate workspaces ready at minecraft/ and minecraft_server/."
