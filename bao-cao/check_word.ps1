try {
    $word = [System.Runtime.InteropServices.Marshal]::GetActiveObject('Word.Application')
    foreach ($doc in $word.Documents) {
        Write-Host "Document: $($doc.FullName) | Saved: $($doc.Saved)"
    }
} catch {
    Write-Host "COM exception: $_"
}
