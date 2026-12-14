$ErrorActionPreference = 'Stop'
$docx = (Get-ChildItem 'E:\LTMDITU\bao-cao' -Filter '*.docx' |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1).FullName
$pdf = 'E:\LTMDITU\bao-cao\qa\rebuild\word-export.pdf'
$word = New-Object -ComObject Word.Application
$word.Visible = $false
$word.DisplayAlerts = 0
try {
    $document = $word.Documents.Open($docx, $false, $false)
    foreach ($story in $document.StoryRanges) {
        $range = $story
        while ($null -ne $range) {
            if ($range.Fields.Count -gt 0) { [void]$range.Fields.Update() }
            $range = $range.NextStoryRange
        }
    }
    foreach ($toc in $document.TablesOfContents) { [void]$toc.Update() }
    foreach ($tof in $document.TablesOfFigures) { [void]$tof.Update() }
    $document.Repaginate()
    $document.Save()
    $document.ExportAsFixedFormat($pdf, 17)
    $pages = $document.ComputeStatistics(2)
    $document.Close($false)
    Write-Output "pages=$pages"
}
finally {
    $word.Quit()
    [Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
}
