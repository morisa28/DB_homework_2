param(
    [switch]$SkipRuntimeBundle
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$Backend = Join-Path $Root "library-backend"
$Desktop = Join-Path $Root "library-desktop"
$BackendResources = Join-Path $Desktop "resources/backend"
$RuntimeResources = Join-Path $Desktop "resources/runtime"

Write-Host "==> Building Spring Boot backend"
Push-Location $Backend
mvn -B -DskipTests package
Pop-Location

New-Item -ItemType Directory -Force -Path $BackendResources | Out-Null
Copy-Item (Join-Path $Backend "target/library-backend-0.0.1-SNAPSHOT.jar") (Join-Path $BackendResources "library-backend.jar") -Force

if (-not $SkipRuntimeBundle) {
    $JavaHome = $env:JAVA_HOME
    if ([string]::IsNullOrWhiteSpace($JavaHome)) {
        Write-Warning "JAVA_HOME is not set. The exe will use system java from PATH at runtime."
    } else {
        $Jlink = Join-Path $JavaHome "bin/jlink.exe"
        if (Test-Path $Jlink) {
            if (Test-Path $RuntimeResources) {
                Remove-Item $RuntimeResources -Recurse -Force
            }
            & $Jlink `
                --add-modules java.base,java.desktop,java.logging,java.management,java.naming,java.net.http,java.sql,jdk.crypto.ec `
                --output $RuntimeResources `
                --strip-debug `
                --no-man-pages `
                --no-header-files
        } else {
            Write-Warning "jlink.exe not found under JAVA_HOME. Runtime will not be bundled."
        }
    }
}

Write-Host "==> Installing desktop dependencies"
Push-Location $Desktop
if (Test-Path "package-lock.json") {
    npm ci
} else {
    npm install
}

Write-Host "==> Packaging Windows exe"
npm run package:win
Pop-Location

Write-Host "Build output: $Desktop\release"

