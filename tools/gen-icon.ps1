# 生成模组图标 assets/zhcmd/icon.png
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$outDir = Join-Path $root "src\main\resources\assets\zhcmd"
New-Item -ItemType Directory -Force $outDir | Out-Null
$out = Join-Path $outDir "icon.png"

$size = 128
$bmp = New-Object System.Drawing.Bitmap($size, $size)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit

$rect = New-Object System.Drawing.Rectangle(0, 0, $size, $size)
$bg = New-Object System.Drawing.Drawing2D.LinearGradientBrush(
	$rect,
	[System.Drawing.Color]::FromArgb(255, 28, 18, 46),
	[System.Drawing.Color]::FromArgb(255, 96, 42, 140),
	50.0)
$g.FillRectangle($bg, $rect)

# 金色边框
$penBorder = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(255, 240, 190, 80), 5)
$g.DrawRectangle($penBorder, 3, 3, $size - 7, $size - 7)

# 斜杠
$penSlash = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(255, 255, 205, 90), 10)
$penSlash.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
$penSlash.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
$g.DrawLine($penSlash, 92, 24, 40, 104)

# “中”字
$font = $null
foreach ($name in @("Microsoft YaHei UI", "Microsoft YaHei", "SimHei", "Arial Unicode MS")) {
	try {
		$candidate = New-Object System.Drawing.Font($name, 54, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
		$font = $candidate
		break
	} catch { }
}
if ($null -eq $font) {
	$font = New-Object System.Drawing.Font("Arial", 54, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
}
$brushText = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::White)
$format = New-Object System.Drawing.StringFormat
$format.Alignment = [System.Drawing.StringAlignment]::Center
$format.LineAlignment = [System.Drawing.StringAlignment]::Center
$g.DrawString("中", $font, $brushText, (New-Object System.Drawing.RectangleF(28, 0, 96, 128)), $format)

$bmp.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$bmp.Dispose()
Write-Host "已生成 $out"
