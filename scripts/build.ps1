param(
    [ValidateSet("all", "client", "server")]
    [string]$Side = "all",
    [switch]$ApplyPatches
)
$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

if ($ApplyPatches) {
    & (Join-Path $PSScriptRoot "apply-patches.ps1") -Side $Side
}

$sideArgs = Get-SideArg $Side
Invoke-RetroMcp (@("build") + $sideArgs + @("-fullbuild=true", "-source=8", "-target=8", "-javacargs=-Xlint:-options"))

if ($Side -eq "all" -or $Side -eq "client") {
    Push-Location $script:RepoRoot
    try {
        & $script:JavaExe tools/NativeBuilder.java package build/minecraft.jar
        if ($LASTEXITCODE -ne 0) { throw "Windows native packaging failed" }
    } finally {
        Pop-Location
    }
    Invoke-PatchTool verify-jar "client" "build\minecraft.jar" "jars\minecraft.jar"
}
if ($Side -eq "all" -or $Side -eq "server") {
    Invoke-PatchTool verify-jar "server" "build\minecraft_server.jar" "jars\minecraft_server.jar"
}
Write-Host "Full build completed ($Side). Output JARs in build/."
