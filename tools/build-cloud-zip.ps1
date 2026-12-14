$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$maven = 'C:\Users\ADMIN\.m2\wrapper\dists\apache-maven-3.9.16\0daed3be3ebd1c706f0e69e8b07c6b73f5cc4ea3dfce72a8d0ec2e849ca2ddb0\bin\mvn.cmd'
$staging = Join-Path $projectRoot 'target\cloud-package'
$zipPath = Join-Path $projectRoot 'target\DiTuVippro-Cloud-Server-MariaDB.zip'

& $maven clean package
if ($LASTEXITCODE -ne 0) { throw 'Maven package failed.' }

if (Test-Path -LiteralPath $staging) {
    Remove-Item -LiteralPath $staging -Recurse -Force
}
New-Item -ItemType Directory -Path $staging | Out-Null

Copy-Item -LiteralPath (Join-Path $projectRoot 'target\LTM-MXH-DiTuVippro-1.0.0-server.jar') `
    -Destination (Join-Path $staging 'dituvippro-server.jar')
Copy-Item -LiteralPath (Join-Path $projectRoot 'src\main\resources\database\dituvippro.sql') `
    -Destination (Join-Path $staging 'dituvippro.sql')
Copy-Item -LiteralPath (Join-Path $projectRoot 'deploy\cloud\README-CLOUD.md') -Destination $staging
Copy-Item -LiteralPath (Join-Path $projectRoot 'deploy\cloud\start.sh') -Destination $staging
Copy-Item -LiteralPath (Join-Path $projectRoot 'deploy\cloud\Procfile') -Destination $staging
Copy-Item -LiteralPath (Join-Path $projectRoot 'deploy\cloud\.env.example') -Destination $staging

if (Test-Path -LiteralPath $zipPath) {
    Remove-Item -LiteralPath $zipPath -Force
}
Compress-Archive -Path (Join-Path $staging '*') -DestinationPath $zipPath -CompressionLevel Optimal
Write-Host "Created: $zipPath"
