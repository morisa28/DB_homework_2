param(
    [switch]$SkipRuntimeBundle,
    [switch]$SkipMysqlBundle,
    [string]$MysqlZipPath = "",
    [string]$MysqlZipUrl = "https://cdn.mysql.com//Downloads/MySQL-8.0/mysql-8.0.46-winx64.zip"
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$Backend = Join-Path $Root "library-backend"
$Desktop = Join-Path $Root "library-desktop"
$BackendResources = Join-Path $Desktop "resources/backend"
$RuntimeResources = Join-Path $Desktop "resources/runtime"
$MysqlResources = Join-Path $Desktop "resources/mysql"
$SqlResources = Join-Path $Desktop "resources/sql"
$BuildCache = Join-Path $Root ".build-cache"

function Reset-Directory {
    param([string]$Path)
    if (Test-Path $Path) {
        Remove-Item $Path -Recurse -Force
    }
    New-Item -ItemType Directory -Force -Path $Path | Out-Null
}

function Assert-File {
    param(
        [string]$Path,
        [string]$Message
    )
    if (-not (Test-Path $Path)) {
        throw $Message
    }
}

function Invoke-Native {
    param(
        [string]$FilePath,
        [string[]]$Arguments
    )
    & $FilePath @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "$FilePath failed with exit code $LASTEXITCODE"
    }
}

Write-Host "==> Building Spring Boot backend"
Push-Location $Backend
Invoke-Native "mvn" @("-B", "-DskipTests", "package")
Pop-Location

New-Item -ItemType Directory -Force -Path $BackendResources | Out-Null
Copy-Item (Join-Path $Backend "target/library-backend-0.0.1-SNAPSHOT.jar") (Join-Path $BackendResources "library-backend.jar") -Force

Reset-Directory $SqlResources
Copy-Item (Join-Path $Backend "src/main/resources/sql/schema.sql") (Join-Path $SqlResources "schema.sql") -Force
Copy-Item (Join-Path $Backend "src/main/resources/sql/data.sql") (Join-Path $SqlResources "data.sql") -Force

if (-not $SkipRuntimeBundle) {
    $JavaHome = $env:JAVA_HOME
    if ([string]::IsNullOrWhiteSpace($JavaHome)) {
        throw "JAVA_HOME is not set. Set JAVA_HOME to JDK 17 or pass -SkipRuntimeBundle."
    } else {
        $Jlink = Join-Path $JavaHome "bin/jlink.exe"
        if (Test-Path $Jlink) {
            if (Test-Path $RuntimeResources) {
                Remove-Item $RuntimeResources -Recurse -Force
            }
            Invoke-Native $Jlink @(
                "--add-modules", "java.base,java.desktop,java.instrument,java.logging,java.management,java.naming,java.net.http,java.security.jgss,java.sql,jdk.crypto.ec,jdk.unsupported",
                "--output", $RuntimeResources,
                "--strip-debug",
                "--no-man-pages",
                "--no-header-files"
            )
        } else {
            throw "jlink.exe not found under JAVA_HOME. Use a full JDK 17 or pass -SkipRuntimeBundle."
        }
    }
}

if (-not $SkipMysqlBundle) {
    Write-Host "==> Preparing portable MySQL"
    New-Item -ItemType Directory -Force -Path $BuildCache | Out-Null

    if ([string]::IsNullOrWhiteSpace($MysqlZipPath)) {
        $MysqlZipPath = Join-Path $BuildCache "mysql-winx64.zip"
        if (-not (Test-Path $MysqlZipPath)) {
            Write-Host "Downloading MySQL ZIP from $MysqlZipUrl"
            Invoke-WebRequest -Uri $MysqlZipUrl -OutFile $MysqlZipPath
        }
    }

    Assert-File $MysqlZipPath "MySQL ZIP not found: $MysqlZipPath"
    $ExtractRoot = Join-Path $BuildCache "mysql-extract"
    Reset-Directory $ExtractRoot
    Expand-Archive -Path $MysqlZipPath -DestinationPath $ExtractRoot -Force

    $MysqlRoot = Get-ChildItem -Path $ExtractRoot -Directory |
        Where-Object { Test-Path (Join-Path $_.FullName "bin/mysqld.exe") } |
        Select-Object -First 1
    if ($null -eq $MysqlRoot) {
        throw "The MySQL ZIP does not contain bin/mysqld.exe."
    }

    Reset-Directory $MysqlResources
    Copy-Item -Path (Join-Path $MysqlRoot.FullName "*") -Destination $MysqlResources -Recurse -Force

    Assert-File (Join-Path $MysqlResources "bin/mysqld.exe") "resources/mysql is missing mysqld.exe"
    Assert-File (Join-Path $MysqlResources "bin/mysql.exe") "resources/mysql is missing mysql.exe"
    Assert-File (Join-Path $MysqlResources "bin/mysqladmin.exe") "resources/mysql is missing mysqladmin.exe"
}

Write-Host "==> Installing desktop dependencies"
Push-Location $Desktop
if (Test-Path "package-lock.json") {
    Invoke-Native "npm" @("ci")
} else {
    Invoke-Native "npm" @("install")
}

Write-Host "==> Packaging Windows exe"
if ([string]::IsNullOrWhiteSpace($env:ELECTRON_MIRROR)) {
    $env:ELECTRON_MIRROR = "https://npmmirror.com/mirrors/electron/"
}
if ([string]::IsNullOrWhiteSpace($env:ELECTRON_BUILDER_BINARIES_MIRROR)) {
    $env:ELECTRON_BUILDER_BINARIES_MIRROR = "https://npmmirror.com/mirrors/electron-builder-binaries/"
}
if ([string]::IsNullOrWhiteSpace($env:CSC_IDENTITY_AUTO_DISCOVERY)) {
    $env:CSC_IDENTITY_AUTO_DISCOVERY = "false"
}
Invoke-Native "npm" @("run", "package:win")
Pop-Location

Write-Host "Build output: $Desktop\release"
