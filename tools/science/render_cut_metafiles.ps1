param([Parameter(Mandatory=$true)][string]$SourceDirectory,
      [Parameter(Mandatory=$true)][string]$OutputDirectory)
$ErrorActionPreference='Stop'
Add-Type -AssemblyName System.Drawing
$null=New-Item -ItemType Directory -Force $OutputDirectory
foreach($source in Get-ChildItem -LiteralPath $SourceDirectory -Filter '*.wmf' -File) {
  $target=Join-Path $OutputDirectory ($source.BaseName + '.png')
  if(Test-Path -LiteralPath $target) { continue }
  $vector=$page=$graphics=$null
  try {
    $vector=New-Object System.Drawing.Imaging.Metafile($source.FullName)
    $header=$vector.GetMetafileHeader()
    if ($vector.Width -le 0 -or $vector.Height -le 0) { throw 'Invalid metafile bounds' }
    $scale=[Math]::Min(1200.0/$vector.Width,1200.0/$vector.Height)
    $width=[Math]::Max(1,[int][Math]::Round($vector.Width*$scale))
    $height=[Math]::Max(1,[int][Math]::Round($vector.Height*$scale))
    $page=New-Object System.Drawing.Bitmap(($width+32),($height+32),[System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $graphics=[System.Drawing.Graphics]::FromImage($page)
    $graphics.Clear([System.Drawing.Color]::White)
    $graphics.SmoothingMode=[System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $graphics.DrawImage($vector,16,16,$width,$height)
    $page.Save($target,[System.Drawing.Imaging.ImageFormat]::Png)
  } catch {
    [Console]::Error.WriteLine($source.BaseName+': '+$_.Exception.Message)
  } finally {
    if($graphics) { $graphics.Dispose() }
    if($page) { $page.Dispose() }
    if($vector) { $vector.Dispose() }
  }
}
