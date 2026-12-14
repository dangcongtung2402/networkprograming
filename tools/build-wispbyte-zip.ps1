$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$serverJar = Join-Path $projectRoot 'target\LTM-MXH-DiTuVippro-1.0.0-server.jar'
$sqlPath = Join-Path $projectRoot 'src\main\resources\database\dituvippro.sql'
$deployDir = Join-Path $projectRoot 'deploy\wispbyte'
$zipPath = Join-Path $projectRoot 'target\DiTuVippro-Wispbyte.zip'

if (!(Test-Path -LiteralPath $serverJar -PathType Leaf)) { throw 'Run mvn package first.' }

Add-Type -AssemblyName System.IO.Compression.FileSystem
$sql = [System.IO.File]::ReadAllText($sqlPath, [System.Text.Encoding]::UTF8)
$tablesStart = $sql.IndexOf('CREATE TABLE', [System.StringComparison]::Ordinal)
$seedStart = $sql.IndexOf('-- DỮ LIỆU MẪU', [System.StringComparison]::Ordinal)
if ($tablesStart -lt 0 -or $seedStart -le $tablesStart) { throw 'Could not find the schema section.' }
$schema = '-- Select the allocated database before importing.' + "`n" + $sql.Substring($tablesStart, $seedStart - $tablesStart).TrimEnd() + "`n"

$tempZip = $zipPath + '.' + [guid]::NewGuid().ToString('N') + '.tmp'
$archive = [System.IO.Compression.ZipFile]::Open($tempZip, [System.IO.Compression.ZipArchiveMode]::Create)
try {
    [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive, $serverJar, 'dituvippro-server.jar') | Out-Null
    foreach ($fileName in @('HUONG-DAN-WISPBYTE.txt', 'server.properties.example')) {
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive, (Join-Path $deployDir $fileName), $fileName) | Out-Null
    }
    $writer = [System.IO.StreamWriter]::new($archive.CreateEntry('schema.sql').Open(), [System.Text.UTF8Encoding]::new($false))
    try { $writer.Write($schema) } finally { $writer.Dispose() }
} finally { $archive.Dispose() }
Move-Item -LiteralPath $tempZip -Destination $zipPath -Force
Get-Item -LiteralPath $zipPath
