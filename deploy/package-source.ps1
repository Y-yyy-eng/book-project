param(
  [string]$OutFile = (Join-Path $PSScriptRoot "dist\booksea-docker-source.zip")
)

$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
New-Item -ItemType Directory -Force -Path (Split-Path $OutFile) | Out-Null

Push-Location $root
try {
  tar.exe -a -c -f $OutFile `
    --exclude=Vue/node_modules `
    --exclude=Vue/dist `
    --exclude=Vue/.vscode `
    --exclude=Vue/*.log `
    --exclude=Vue/.probe-*.mjs `
    docker-compose.yml DOCKER.md Vue
  if ($LASTEXITCODE -ne 0) { throw "tar failed" }
}
finally {
  Pop-Location
}

Write-Host "Source package: $OutFile" -ForegroundColor Green
Write-Host "Recipient: unzip, install Docker Desktop, then run:"
Write-Host "  docker compose up -d --build"
Write-Host "Open http://localhost:8080"