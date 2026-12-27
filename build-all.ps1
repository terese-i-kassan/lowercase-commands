# Builds one jar per Minecraft version into the dist folder.
# Usage:  .\build-all.ps1            (all versions)
#         .\build-all.ps1 26.2 26.4  (only these)
param([string[]]$Targets = @('26.1', '26.2', '26.3', '26.4'))

New-Item -ItemType Directory -Force dist | Out-Null

foreach ($t in $Targets) {
    Write-Host "=== Building for Minecraft $t ===" -ForegroundColor Cyan
    & .\gradlew.bat clean build "-Pmc=$t"
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Build FAILED for $t" -ForegroundColor Red
        exit 1
    }
    Get-ChildItem build\libs -Filter "*+mc$t.jar" | Copy-Item -Destination dist -Force
}

Write-Host "Done. Jars are in the dist folder:" -ForegroundColor Green
Get-ChildItem dist
