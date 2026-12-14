$ErrorActionPreference = 'Stop'

$docx = 'E:\LTMDITU\bao-cao\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx'
$pdf = 'E:\LTMDITU\bao-cao\qa\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.pdf'

$word = New-Object -ComObject Word.Application
$word.Visible = $false
$word.DisplayAlerts = 0
$word.ScreenUpdating = $false

try {
    $document = $word.Documents.Open($docx, $false, $false)

    Write-Output 'opened'
    try { $null = $document.Fields.Update() } catch { Write-Output ('fields-warning=' + $_.Exception.Message) }
    for ($index = 1; $index -le $document.TablesOfContents.Count; $index++) {
        try { $null = $document.TablesOfContents.Item($index).Update() } catch { Write-Output ('toc-warning=' + $_.Exception.Message) }
    }
    for ($index = 1; $index -le $document.TablesOfFigures.Count; $index++) {
        try { $null = $document.TablesOfFigures.Item($index).Update() } catch { Write-Output ('figures-warning=' + $_.Exception.Message) }
    }

    $document.Repaginate()
    $pages = $document.ComputeStatistics(2)
    $document.Save()
    Write-Output 'saved'
    $document.ExportAsFixedFormat($pdf, 17)
    Write-Output 'exported'
    Write-Output "pages=$pages"
    Write-Output "toc=$($document.TablesOfContents.Count)"
    Write-Output "figures=$($document.TablesOfFigures.Count)"
    $document.Close(0)
} finally {
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::FinalReleaseComObject($word) | Out-Null
}
