param(
    [string]$DocxPath = "c:\HK126\LTTD\Co-Study\docs\Bao_cao_Co_Study_UTE_UDN.docx",
    [string]$PdfPath = "c:\HK126\LTTD\Co-Study\docs\Bao_cao_Co_Study_UTE_UDN.pdf"
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$fullDocx = (Resolve-Path $DocxPath).Path
$pdfDir = Split-Path -Parent $PdfPath
if (-not (Test-Path $pdfDir)) { New-Item -ItemType Directory -Force -Path $pdfDir | Out-Null }

$word = $null
$doc = $null
try {
    $word = New-Object -ComObject Word.Application
    $word.Visible = $false
    $word.DisplayAlerts = 0 # wdAlertsNone

    $doc = $word.Documents.Open($fullDocx, $false, $false)

    # Pass 1 & Pass 2: cập nhật mọi Fields, TOC, TOF để số trang sau khi giãn dòng hoàn toàn chuẩn xác
    for ($pass = 1; $pass -le 2; $pass++) {
        $doc.Repaginate()
        foreach ($toc in $doc.TablesOfContents) {
            $toc.Update()
        }
        foreach ($tof in $doc.TablesOfFigures) {
            $tof.Update()
        }
        $doc.Fields.Update() | Out-Null
        foreach ($sec in $doc.Sections) {
            foreach ($hf in @($sec.Headers, $sec.Footers)) {
                try { $hf.Item(1).Range.Fields.Update() | Out-Null } catch {}
            }
        }
    }
    $doc.Repaginate()

    $totalPages = $doc.ComputeStatistics(2) # wdStatisticPages
    $tocCount = $doc.TablesOfContents.Count
    $tofCount = $doc.TablesOfFigures.Count
    $secCount = $doc.Sections.Count

    Write-Output "=== WORD COM VERIFICATION ==="
    Write-Output "Total Pages      : $totalPages"
    Write-Output "Sections         : $secCount"
    Write-Output "TablesOfContents : $tocCount"
    Write-Output "TablesOfFigures  : $tofCount"

    # Kiểm tra lỗi field trong toàn văn
    $fullText = $doc.Content.Text
    $errorHits = @()
    foreach ($pattern in @("Error!", "Bookmark not defined", "No table of contents entries", "No table of figures entries")) {
        if ($fullText -match [regex]::Escape($pattern)) {
            $errorHits += $pattern
        }
    }
    if ($errorHits.Count -gt 0) {
        Write-Output "FIELD_ERRORS     : $($errorHits -join ', ')"
    } else {
        Write-Output "FIELD_ERRORS     : NONE (0 errors)"
    }

    # In tóm tắt số dòng trong từng TOC/TOF
    $i = 1
    foreach ($toc in $doc.TablesOfContents) {
        $lines = ($toc.Range.Text -split "`r" | Where-Object { $_.Trim() -ne "" })
        Write-Output "TOC #$i entries   : $($lines.Count)"
        $lines | Select-Object -First 8 | ForEach-Object { Write-Output "   $_" }
        $i++
    }
    $j = 1
    foreach ($tof in $doc.TablesOfFigures) {
        $lines = ($tof.Range.Text -split "`r" | Where-Object { $_.Trim() -ne "" })
        Write-Output "TOF #$j entries   : $($lines.Count)"
        $lines | Select-Object -First 6 | ForEach-Object { Write-Output "   $_" }
        $j++
    }

    # Lưu đè .docx đã cập nhật số trang thật và xuất .pdf đối chiếu
    $doc.Save()
    $doc.ExportAsFixedFormat($PdfPath, 17) # 17 = wdExportFormatPDF
    Write-Output "Saved updated DOCX: $fullDocx"
    Write-Output "Exported PDF      : $PdfPath"
}
finally {
    if ($doc -ne $null) {
        try { $doc.Close($false) } catch {}
        [System.Runtime.InteropServices.Marshal]::ReleaseComObject($doc) | Out-Null
    }
    if ($word -ne $null) {
        try { $word.Quit($false) } catch {}
        [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
    }
    [GC]::Collect()
    [GC]::WaitForPendingFinalizers()
}
