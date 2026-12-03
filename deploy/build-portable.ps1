#Requires -Version 5.1
<#
  Build the Windows portable package for Booksea (no Docker / Node.js / Java needed on the target PC).

  Output: deploy\dist\booksea-portable-windows.zip
  The recipient unzips it and double-clicks Start-Booksea.cmd.
#>
[CmdletBinding()]
param(
    [switch]$SkipBuild,
    [string]$OutDir
)

$ErrorActionPreference = 'Stop'
$root     = Split-Path -Parent $PSScriptRoot
$vueDir   = Join-Path $root 'Vue'
$portable = if ($OutDir) { $OutDir } else { Join-Path $PSScriptRoot 'portable' }
$distDir  = Join-Path $PSScriptRoot 'dist'
$zipPath  = Join-Path $distDir 'booksea-portable-windows.zip'

function Write-Step($text) { Write-Host "==> $text" -ForegroundColor Cyan }
# 1) Build the front end
if (-not $SkipBuild) {
    Write-Step 'npm run build'
    Push-Location $vueDir
    try {
        & npm.cmd run build
        if ($LASTEXITCODE -ne 0) { throw "Frontend build failed, exit code $LASTEXITCODE" }
    }
    finally { Pop-Location }
}

$dist = Join-Path $vueDir 'dist'
if (-not (Test-Path -LiteralPath (Join-Path $dist 'index.html'))) {
    throw "Missing $dist\index.html - build the front end first."
}

# 2) Output folder
Write-Step "prepare $portable"
if (Test-Path -LiteralPath $portable) {
    Remove-Item -LiteralPath $portable -Recurse -Force
}
New-Item -ItemType Directory -Path $portable -Force | Out-Null
New-Item -ItemType Directory -Path (Join-Path $portable 'web') -Force | Out-Null

# 3) Copy the local preview server (plain PowerShell, nothing to install)
Write-Step 'copy server.ps1'
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'portable-src\server.ps1') -Destination (Join-Path $portable 'server.ps1') -Force

# 4) Copy static assets
Write-Step 'copy web assets'
Copy-Item -Path (Join-Path $dist '*') -Destination (Join-Path $portable 'web') -Recurse -Force
$fileCount = (Get-ChildItem -Recurse -File (Join-Path $portable 'web')).Count
Write-Host "    $fileCount files"

# 5) Launcher: plain cmd -> PowerShell (works on stock Windows 10/11, no admin rights)
$lines = @(
    '@echo off',
    'setlocal',
    'cd /d "%~dp0"',
    'title Booksea local preview',
    'powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0server.ps1" %*',
    'if errorlevel 1 pause'
)
$cmdText = ($lines -join "`r`n") + "`r`n"
[IO.File]::WriteAllText((Join-Path $portable 'Start-Booksea.cmd'), $cmdText, (New-Object Text.UTF8Encoding($false)))

# 6) README
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'portable-src\README.txt') -Destination (Join-Path $portable 'README.txt') -Force

# 7) Zip
Write-Step 'create zip'
if (-not (Test-Path -LiteralPath $distDir)) { New-Item -ItemType Directory -Path $distDir -Force | Out-Null }
if (Test-Path -LiteralPath $zipPath) { Remove-Item -LiteralPath $zipPath -Force }
Compress-Archive -Path (Join-Path $portable '*') -DestinationPath $zipPath -CompressionLevel Optimal

$size = (Get-Item -LiteralPath $zipPath).Length / 1MB
Write-Host ''
Write-Host ("Done: {0} ({1:N2} MB)" -f $zipPath, $size) -ForegroundColor Green
