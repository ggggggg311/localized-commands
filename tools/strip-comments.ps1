param(
    [string[]]$Roots = @("src"),
    [switch]$DryRun
)

$utf8 = New-Object System.Text.UTF8Encoding($false)

function Strip-JavaComments {
    param([string]$text)

    $sb = New-Object System.Text.StringBuilder
    $n = $text.Length
    $i = 0
    $state = "code"

    while ($i -lt $n) {
        $c = $text[$i]
        $next = if ($i + 1 -lt $n) { $text[$i + 1] } else { [char]0 }

        switch ($state) {
            "code" {
                if ($c -eq '/' -and $next -eq '/') {
                    $state = "line"
                    $i += 2
                }
                elseif ($c -eq '/' -and $next -eq '*') {
                    $state = "block"
                    $i += 2
                }
                elseif ($c -eq '"' -and $next -eq '"' -and $i + 2 -lt $n -and $text[$i + 2] -eq '"') {
                    [void]$sb.Append('"""')
                    $state = "text"
                    $i += 3
                }
                elseif ($c -eq '"') {
                    [void]$sb.Append($c)
                    $state = "string"
                    $i++
                }
                elseif ($c -eq "'") {
                    [void]$sb.Append($c)
                    $state = "char"
                    $i++
                }
                else {
                    [void]$sb.Append($c)
                    $i++
                }
            }
            "line" {
                if ($c -eq "`n") {
                    [void]$sb.Append($c)
                    $state = "code"
                }
                $i++
            }
            "block" {
                if ($c -eq '*' -and $next -eq '/') {
                    $state = "code"
                    $i += 2
                }
                else {
                    if ($c -eq "`n") { [void]$sb.Append($c) }
                    $i++
                }
            }
            "string" {
                [void]$sb.Append($c)
                if ($c -eq '\') {
                    if ($i + 1 -lt $n) { [void]$sb.Append($next) }
                    $i += 2
                    continue
                }
                if ($c -eq '"') { $state = "code" }
                $i++
            }
            "char" {
                [void]$sb.Append($c)
                if ($c -eq '\') {
                    if ($i + 1 -lt $n) { [void]$sb.Append($next) }
                    $i += 2
                    continue
                }
                if ($c -eq "'") { $state = "code" }
                $i++
            }
            "text" {
                if ($c -eq '"' -and $next -eq '"' -and $i + 2 -lt $n -and $text[$i + 2] -eq '"') {
                    [void]$sb.Append('"""')
                    $state = "code"
                    $i += 3
                }
                else {
                    [void]$sb.Append($c)
                    $i++
                }
            }
        }
    }

    $lines = $sb.ToString() -split "`r?`n"
    $out = New-Object System.Collections.Generic.List[string]
    $blank = 0
    foreach ($line in $lines) {
        $t = $line.TrimEnd()
        if ($t.Trim().Length -eq 0) {
            $blank++
            if ($blank -gt 1) { continue }
            $out.Add("")
        }
        else {
            $blank = 0
            $out.Add($t)
        }
    }
    while ($out.Count -gt 0 -and $out[$out.Count - 1].Trim().Length -eq 0) { $out.RemoveAt($out.Count - 1) }
    return ($out -join "`n") + "`n"
}

$changed = 0
$removed = 0

foreach ($root in $Roots) {
    $files = Get-ChildItem -Path $root -Recurse -File -Filter *.java
    foreach ($f in $files) {
        $text = [System.IO.File]::ReadAllText($f.FullName, [System.Text.Encoding]::UTF8)
        $new = Strip-JavaComments -text $text
        if ($new -ne $text) {
            $before = ($text -split "`n").Count
            $after = ($new -split "`n").Count
            Write-Output ("{0}: {1} -> {2} 行" -f $f.FullName.Replace((Get-Location).Path + "\", ""), $before, $after)
            $removed += ($before - $after)
            $changed++
            if (-not $DryRun) {
                [System.IO.File]::WriteAllText($f.FullName, $new, $utf8)
            }
        }
    }
}

Write-Output ("处理文件 {0} 个，共减少 {1} 行" -f $changed, $removed)
