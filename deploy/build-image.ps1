param(
  [string]$Tag = "booksea-web:1.0",
  [string]$OutDir = (Join-Path $PSScriptRoot "dist"),
  [string]$NpmRegistry = "https://registry.npmjs.org"
)

$ErrorActionPreference = "Stop"
$context = (Resolve-Path (Join-Path $PSScriptRoot "..\Vue")).Path
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null

Write-Host "Building image $Tag ..."
docker build --build-arg "NPM_REGISTRY=$NpmRegistry" -t $Tag $context
if ($LASTEXITCODE -ne 0) { throw "docker build failed" }

$safeName = ($Tag -replace "[:/]", "-")
$tarPath = Join-Path $OutDir "$safeName.tar"
Write-Host "Saving image to $tarPath ..."
docker save -o $tarPath $Tag
if ($LASTEXITCODE -ne 0) { throw "docker save failed" }

Write-Host ""
Write-Host "Done: $tarPath" -ForegroundColor Green
Write-Host "Send this .tar file to the other machine, then run:"
Write-Host "  docker load -i $safeName.tar"
Write-Host "  docker run -d --name booksea-web -p 8080:80 --add-host=host.docker.internal:host-gateway --restart unless-stopped $Tag"
Write-Host "Open http://localhost:8080"