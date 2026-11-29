param(
    [switch]$Force
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

Ensure-BuildTools

$lockOk = $false
if (-not $Force -and (Test-Path (Join-Path $script:RepoRoot "libraries"))) {
    $prevPref = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $cp = "$($script:BuildToolsDir);$($script:RetroMcpJar)"
        Push-Location $script:RepoRoot
        & $script:JavaExe -cp $cp PatchTool verify-lock $script:LockFile *> $null
        if ($LASTEXITCODE -eq 0) {
            $lockOk = $true
        }
    } finally {
        $ErrorActionPreference = $prevPref
        Pop-Location
    }
}

if (-not $lockOk) {
    Write-Host "Running RetroMCP setup for b1.7.3..."
    Invoke-RetroMcp @("setup", "b1.7.3")
    Invoke-PatchTool verify-lock $script:LockFile
} else {
    Write-Host "RetroMCP setup & lockfile checksums already verified."
}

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
