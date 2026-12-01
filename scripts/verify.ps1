param(
    [switch]$SkipServerBoot
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

Write-Host "[1/5] Verifying RetroMCP & Beta 1.7.3 lockfile checksums..."
Invoke-PatchTool verify-lock $script:LockFile

Write-Host "[2/5] Verifying built replacement JAR structures & Java 8 bytecode..."
Invoke-PatchTool verify-jar "client" "build\minecraft.jar" "jars\minecraft.jar"
Push-Location $script:RepoRoot
try {
    & $script:JavaExe tools/NativeBuilder.java verify build/minecraft.jar
    if ($LASTEXITCODE -ne 0) { throw "Windows native verification failed" }
} finally {
    Pop-Location
}
Invoke-PatchTool verify-jar "server" "build\minecraft_server.jar" "jars\minecraft_server.jar"

Write-Host "[3/5] Verifying client classloading & Prism Launcher entrypoints..."
$libJars = Get-ChildItem -Recurse -Filter "*.jar" (Join-Path $script:RepoRoot "libraries") | ForEach-Object { $_.FullName }
$clientJar = Join-Path $script:RepoRoot "build\minecraft.jar"
$probeCp = (@($script:BuildToolsDir, $clientJar) + $libJars) -join ";"
$prevPref = $ErrorActionPreference
$ErrorActionPreference = "Continue"
try {
    & $script:JavaExe -cp $probeCp ClientProbe 2>&1 | ForEach-Object { "$_" }
    $probeExit = $LASTEXITCODE
} finally {
    $ErrorActionPreference = $prevPref
}
if ($probeExit -ne 0) {
    throw "ClientProbe failed with exit code $probeExit"
}

$verifyTmp = Join-Path $script:RepoRoot ".verify-tmp"
if (Test-Path $verifyTmp) {
    Remove-Item -Recurse -Force $verifyTmp
}
New-Item -ItemType Directory -Force -Path $verifyTmp | Out-Null

try {
    Write-Host "[4/5] Testing patch & overlay reconstruction in temporary directory..."
    Invoke-PatchTool apply-workspace "minecraft\src_original" (Join-Path $verifyTmp "client-src") "src\patches\client" "src\common" "src\client" "src\resources\common" "src\resources\client"
    Invoke-PatchTool apply-workspace "minecraft_server\src_original" (Join-Path $verifyTmp "server-src") "src\patches\server" "src\common" "src\server" "src\resources\common" "src\resources\server"

    if (-not $SkipServerBoot) {
        Write-Host "[5/5] Running headless Beta 1.7.3 server boot smoke test..."
        Invoke-PatchTool smoke-server "build\minecraft_server.jar" (Join-Path $verifyTmp "server-smoke") $script:JavaExe
    } else {
        Write-Host "[5/5] Skipping server boot smoke test (-SkipServerBoot)."
    }
} finally {
    if (Test-Path $verifyTmp) {
        Remove-Item -Recurse -Force $verifyTmp -ErrorAction SilentlyContinue
    }
}

Write-Host "ALL VERIFICATION CHECKS PASSED."
