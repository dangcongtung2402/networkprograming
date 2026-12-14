$paramPath = $args[0]
$paramPdf = $args[1]
$ErrorActionPreference = 'Stop'
$docx = if ($paramPath) { $paramPath } else { 'E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx' }
$pdf = if ($paramPdf) { $paramPdf } else { 'E:\LTMDITU\bao-cao\qa\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.pdf' }
$word = $null
$document = $null
try {
    $word = New-Object -ComObject Word.Application
    $word.Visible = $false
    $word.DisplayAlerts = 0
    $word.ScreenUpdating = $false
    $document = $word.Documents.Open($docx, $false, $false)
    Write-Output 'opened'
    Write-Output "field-count=$($document.Fields.Count)"
    $null = $document.Fields.Update()
    Write-Output 'fields-updated'
    Write-Output "toc-count=$($document.TablesOfContents.Count)"
    for ($i = 1; $i -le $document.TablesOfContents.Count; $i++) {
        Write-Output "toc-$i-start"
        $null = $document.TablesOfContents.Item($i).Update()
        Write-Output "toc-$i-done"
    }
    Write-Output "tof-count=$($document.TablesOfFigures.Count)"
    for ($i = 1; $i -le $document.TablesOfFigures.Count; $i++) {
        Write-Output "tof-$i-start"
        $null = $document.TablesOfFigures.Item($i).Update()
        Write-Output "tof-$i-done"
    }
    Write-Output 'save-start'
    $document.Save()
    Write-Output 'save-done'
    $document.ExportAsFixedFormat($pdf, 17)
    Write-Output 'exported'
} catch {
    Write-Output ('error=' + $_.Exception.ToString())
    exit 1
} finally {
    if ($null -ne $document) { try { $document.Close(0) } catch {} }
    if ($null -ne $word) { try { $word.Quit() } catch {}; [System.Runtime.InteropServices.Marshal]::FinalReleaseComObject($word) | Out-Null }
}
