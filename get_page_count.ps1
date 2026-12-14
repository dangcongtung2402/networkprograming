$w = New-Object -ComObject Word.Application
$w.Visible = $false
$w.DisplayAlerts = 0
try {
    $d = $w.Documents.Open('C:\Users\ADMIN\Downloads\DiTuVippro_BaoCao_LapTrinhMang_HoanThienCuoi.docx', $false, $true)
    $p = $d.ComputeStatistics(2)
    Write-Host "PAGE_COUNT: $p"
    $d.Close(0)
} finally {
    $w.Quit(0)
    [System.Runtime.Interopservices.Marshal]::ReleaseComObject($w) | Out-Null
}
