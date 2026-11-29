$ErrorActionPreference = "Stop"

$script:RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$script:BuildToolsDir = Join-Path $script:RepoRoot ".build-tools"
$script:RetroMcpJar = Join-Path $script:RepoRoot "RetroMCP-Java-CLI.jar"
$script:LockFile = Join-Path $script:RepoRoot "config\retromcp-lock.json"
$script:OptionsTemplate = Join-Path $script:RepoRoot "config\options.cfg.template"
$script:OptionsTarget = Join-Path $script:RepoRoot "options.cfg"

function Resolve-JavaToolchain {
    $candidates = @()
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\javac.exe"))) {
        $candidates += $env:JAVA_HOME
    }
    $cmdJavac = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($cmdJavac) {
        $candidates += (Split-Path (Split-Path $cmdJavac.Source -Parent) -Parent)
    }
    foreach ($base in @("C:\Program Files\Java", "C:\Program Files\Eclipse Adoptium", "C:\Program Files\Zulu", "C:\Program Files\Microsoft")) {
        if (Test-Path $base) {
            Get-ChildItem $base -Directory -ErrorAction SilentlyContinue | ForEach-Object {
                if (Test-Path (Join-Path $_.FullName "bin\javac.exe")) {
                    $candidates += $_.FullName
                }
            }
        }
    }
    foreach ($homeDir in $candidates) {
        $javaExe = Join-Path $homeDir "bin\java.exe"
        $javacExe = Join-Path $homeDir "bin\javac.exe"
        if ((Test-Path $javaExe) -and (Test-Path $javacExe)) {
            $script:JavaHome = $homeDir
            $script:JavaExe = $javaExe
            $script:JavacExe = $javacExe
            return
        }
    }
    throw "No JDK (java.exe + javac.exe) found. Install JDK 8, 17, or 21+ and set JAVA_HOME."
}

function Get-JavaMajorVersion {
    $prevPref = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $out = (& $script:JavaExe -version 2>&1 | Out-String)
    } finally {
        $ErrorActionPreference = $prevPref
    }
    if ($out -match 'version "(\d+)(?:\.(\d+))?') {
        $first = [int]$matches[1]
        if ($first -eq 1 -and $matches[2]) {
            return [int]$matches[2]
        }
        return $first
    }
    return 8
}

function Ensure-RetroMcpJar {
    $lock = Get-Content $script:LockFile -Raw | ConvertFrom-Json
    $expectedSha = $lock.retromcp.sha256.ToLowerInvariant()
    $url = $lock.retromcp.url

    if (Test-Path $script:RetroMcpJar) {
        $actual = (Get-FileHash $script:RetroMcpJar -Algorithm SHA256).Hash.ToLowerInvariant()
        if ($actual -eq $expectedSha) {
            return
        }
        Write-Warning "RetroMCP-Java-CLI.jar SHA-256 mismatch ($actual != $expectedSha); re-acquiring pinned v1.2..."
        Remove-Item -Force $script:RetroMcpJar
    }

    $localZip = Join-Path $script:RepoRoot "decompiledfiles.zip"
    if (Test-Path $localZip) {
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        $zip = [System.IO.Compression.ZipFile]::OpenRead($localZip)
        try {
            $entry = $zip.GetEntry("RetroMCP-Java-CLI.jar")
            if ($entry) {
                $inStream = $entry.Open()
                $outStream = [System.IO.File]::Create($script:RetroMcpJar)
                try {
                    $inStream.CopyTo($outStream)
                } finally {
                    $outStream.Dispose()
                    $inStream.Dispose()
                }
            }
        } finally {
            $zip.Dispose()
        }
        if (Test-Path $script:RetroMcpJar) {
            $actual = (Get-FileHash $script:RetroMcpJar -Algorithm SHA256).Hash.ToLowerInvariant()
            if ($actual -eq $expectedSha) {
                Write-Host "Extracted pinned RetroMCP-Java-CLI.jar from local decompiledfiles.zip."
                return
            }
            Remove-Item -Force $script:RetroMcpJar
        }
    }

    Write-Host "Downloading RetroMCP-Java-CLI.jar $($lock.retromcp.version)..."
    Invoke-WebRequest -Uri $url -OutFile $script:RetroMcpJar
    $actual = (Get-FileHash $script:RetroMcpJar -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($actual -ne $expectedSha) {
        Remove-Item -Force $script:RetroMcpJar -ErrorAction SilentlyContinue
        throw "Downloaded RetroMCP-Java-CLI.jar failed SHA-256 verification: expected $expectedSha, got $actual"
    }
}

function Ensure-BuildTools {
    Resolve-JavaToolchain
    Ensure-RetroMcpJar
    New-Item -ItemType Directory -Force -Path $script:BuildToolsDir | Out-Null

    $sources = @(
        (Join-Path $script:RepoRoot "tools\PatchTool.java"),
        (Join-Path $script:RepoRoot "tools\ClientProbe.java")
    )
    $patchClass = Join-Path $script:BuildToolsDir "PatchTool.class"
    $probeClass = Join-Path $script:BuildToolsDir "ClientProbe.class"

    $needsCompile = (-not (Test-Path $patchClass)) -or (-not (Test-Path $probeClass))
    if (-not $needsCompile) {
        $patchSrcTime = (Get-Item $sources[0]).LastWriteTimeUtc
        $probeSrcTime = (Get-Item $sources[1]).LastWriteTimeUtc
        if ($patchSrcTime -gt (Get-Item $patchClass).LastWriteTimeUtc -or $probeSrcTime -gt (Get-Item $probeClass).LastWriteTimeUtc) {
            $needsCompile = $true
        }
    }

    if ($needsCompile) {
        $major = Get-JavaMajorVersion
        $javacArgs = @("-cp", $script:RetroMcpJar, "-d", $script:BuildToolsDir)
        if ($major -ge 9) {
            $javacArgs += @("--release", "8", "-Xlint:-options")
        } else {
            $javacArgs += @("-source", "8", "-target", "8")
        }
        $javacArgs += $sources
        $prevPref = $ErrorActionPreference
        $ErrorActionPreference = "Continue"
        try {
            & $script:JavacExe @javacArgs 2>&1 | ForEach-Object { "$_" }
            $javacExit = $LASTEXITCODE
        } finally {
            $ErrorActionPreference = $prevPref
        }
        if ($javacExit -ne 0) {
            throw "Failed to compile tools/PatchTool.java and ClientProbe.java"
        }
    }
}

function Invoke-PatchTool {
    param([Parameter(ValueFromRemainingArguments = $true)][string[]]$ToolArgs)
    Ensure-BuildTools
    $cp = "$($script:BuildToolsDir);$($script:RetroMcpJar)"
    Push-Location $script:RepoRoot
    $prevPref = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        & $script:JavaExe -cp $cp PatchTool @ToolArgs 2>&1 | ForEach-Object { "$_" }
        $toolExit = $LASTEXITCODE
        if ($toolExit -ne 0) {
            throw "PatchTool failed with exit code $toolExit (args: $($ToolArgs -join ' '))"
        }
    } finally {
        $ErrorActionPreference = $prevPref
        Pop-Location
    }
}

function Sync-RetroMcpOptions {
    Invoke-PatchTool "sync-config" $script:OptionsTemplate $script:OptionsTarget
}

function Invoke-RetroMcp {
    param([Parameter(Mandatory = $true)][string[]]$McpArgs)
    Ensure-BuildTools
    Sync-RetroMcpOptions

    $major = Get-JavaMajorVersion
    $jvmArgs = @()
    if ($major -ge 24) {
        $jvmArgs += "--enable-native-access=ALL-UNNAMED"
    }
    $jvmArgs += @("-jar", $script:RetroMcpJar)
    $jvmArgs += $McpArgs

    $tmpLog = Join-Path $script:BuildToolsDir "retromcp-last.log"
    Push-Location $script:RepoRoot
    try {
        $prevPref = $ErrorActionPreference
        $ErrorActionPreference = "Continue"
        & $script:JavaExe @jvmArgs 2>&1 | Tee-Object -FilePath $tmpLog
        $exitCode = $LASTEXITCODE
        $ErrorActionPreference = $prevPref

        $raw = Get-Content $tmpLog -Raw -ErrorAction SilentlyContinue
        if ($exitCode -ne 0) {
            throw "RetroMCP exited with code $exitCode (command: $($McpArgs -join ' '))"
        }
        $failurePatterns = @(
            "Finished with errors!",
            "Failed to compile!",
            "Patching failed!",
            "\[ERROR\]:",
            "Exception in thread",
            "Could not find compiling API",
            "sources not found!"
        )
        foreach ($pattern in $failurePatterns) {
            if ($raw -match $pattern) {
                throw "RetroMCP reported failure matching '$pattern' (command: $($McpArgs -join ' '))"
            }
        }
    } finally {
        Pop-Location
    }
}

function Get-SideArg {
    param([string]$Side)
    switch ($Side.ToLowerInvariant()) {
        "all" { return @() }
        "any" { return @() }
        "client" { return @("client") }
        "server" { return @("server") }
        default { throw "Invalid side '$Side'. Expected: all, client, or server." }
    }
}
