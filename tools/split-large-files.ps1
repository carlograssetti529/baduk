# -------------------------------------------------------------------------------------------------
# For maintainers. Cuts every file listed in tools\large-files.txt into pieces small enough for
# Git hosting sites (they refuse single files above 100 MB) and writes the number of pieces, the
# size and the checksum of each file back into the list. tools\join-large-files.bat is the reverse.
#
# Run it after you replaced one of those files (for example a new Gradle version):
#     powershell -ExecutionPolicy Bypass -File tools\split-large-files.ps1
# To add a file, first add a line with only its path and three placeholders:   some/big.file|0|0|-
# -------------------------------------------------------------------------------------------------
param([int]$PieceMegabytes = 90)
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$list = Join-Path $PSScriptRoot 'large-files.txt'

function Split-File([string]$file, [long]$pieceBytes) {
    Get-ChildItem -Path "$file.part*" -ErrorAction SilentlyContinue | Remove-Item
    $buffer = New-Object byte[] (4MB)
    $source = [IO.File]::OpenRead($file)
    $count = 0
    try {
        while ($source.Position -lt $source.Length) {
            $count++
            $piece = [IO.File]::Create(('{0}.part{1:00}' -f $file, $count))
            try {
                $left = $pieceBytes
                while ($left -gt 0) {
                    $read = $source.Read($buffer, 0, [int][Math]::Min([long]$buffer.Length, $left))
                    if ($read -le 0) { break }
                    $piece.Write($buffer, 0, $read)
                    $left -= $read
                }
            } finally { $piece.Dispose() }
        }
    } finally { $source.Dispose() }
    return $count
}

$lines = foreach ($line in [IO.File]::ReadAllLines($list)) {
    if ($line.Trim() -eq '' -or $line.StartsWith('#')) { $line; continue }
    $path = $line.Split('|')[0]
    $file = Join-Path $root $path
    if (-not (Test-Path -LiteralPath $file)) {
        Write-Warning "$path is not there (not put together yet?). Its line is kept as it is."
        $line
        continue
    }
    $count = Split-File $file ([long]$PieceMegabytes * 1MB)
    $size = (Get-Item -LiteralPath $file).Length
    $hash = (Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash.ToLower()
    Write-Host "$path -> $count pieces"
    "$path|$count|$size|$hash"
}
[IO.File]::WriteAllLines($list, [string[]]$lines)
