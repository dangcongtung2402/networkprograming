$ErrorActionPreference = 'Stop'
$docx = 'E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx'
$pdf = 'E:\LTMDITU\bao-cao\qa\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.pdf'
$word = $null
$document = $null
try {
    $word = New-Object -ComObject Word.Application
    $word.Visible = $false
    $word.DisplayAlerts = 0
    $document = $word.Documents.Open($docx, $false, $true)
    Write-Output 'opened-readonly'
    $document.ExportAsFixedFormat($pdf, 17)
    Write-Output 'exported'
    Write-Output "pages=$($document.ComputeStatistics(2))"
} catch {
    Write-Output ('error=' + $_.Exception.ToString())
    exit 1
} finally {
    if ($null -ne $document) { try { $document.Close(0) } catch {} }
    if ($null -ne $word) { try { $word.Quit() } catch {}; [System.Runtime.InteropServices.Marshal]::FinalReleaseComObject($word) | Out-Null }
}
