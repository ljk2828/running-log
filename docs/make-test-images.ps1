# Test screenshots with made-up data. ASCII only (Windows PowerShell 5.1 script encoding).
Add-Type -AssemblyName System.Drawing
$out = Join-Path $PSScriptRoot "test-images"
New-Item -ItemType Directory -Force $out | Out-Null

function New-RunImage($file, $date, $distance, $time, $pace, $hr, $cadence) {
    $bmp = New-Object System.Drawing.Bitmap 1080, 1920
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAlias
    $g.Clear([System.Drawing.Color]::FromArgb(18, 18, 22))
    $white = [System.Drawing.Brushes]::White
    $gray = [System.Drawing.Brushes]::DarkGray
    $lime = [System.Drawing.Brushes]::GreenYellow
    $small = New-Object System.Drawing.Font "Segoe UI", 30
    $mid = New-Object System.Drawing.Font "Segoe UI", 56, ([System.Drawing.FontStyle]::Bold)
    $big = New-Object System.Drawing.Font "Segoe UI", 150, ([System.Drawing.FontStyle]::Bold)

    $g.DrawString("DEMO RUN  (sample data)", $small, $lime, 70, 90)
    $g.DrawString("Outdoor Run  -  $date", $small, $white, 70, 170)
    $g.DrawString($distance, $big, $white, 50, 300)
    $g.DrawString("Distance (km)", $small, $gray, 70, 580)

    $items = @(@("Time", $time), @("Avg Pace (/km)", $pace), @("Avg Heart Rate (bpm)", $hr), @("Cadence (spm)", $cadence)) |
        Where-Object { $_[1] }
    $y = 760
    foreach ($item in $items) {
        $g.DrawString($item[1], $mid, $white, 70, $y)
        $g.DrawString($item[0], $small, $gray, 70, ($y + 110))
        $y += 250
    }
    $g.Dispose()
    $bmp.Save((Join-Path $out $file), [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

New-RunImage "run-1124.png" "2026-11-24" "4.00" "24:20" "6'05`"" "148" "168"
New-RunImage "run-1202.png" "2026-12-02" "6.50" "37:55" "5'50`"" "155" "172"
# No heart rate on purpose: the app must leave it empty.
New-RunImage "run-1207.png" "2026-12-07" "5.20" "32:04" "6'10`"" "" "170"

# Added to test upload -> graph update.
New-RunImage "run-1208.png" "2026-12-08" "3.00" "18:00" "6'00`"" "150" "171"
