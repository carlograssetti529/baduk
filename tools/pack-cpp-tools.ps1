# -------------------------------------------------------------------------------------------------
# For maintainers. Packs the C++ tools - the Android NDK and CMake - into zip files small enough
# for Git hosting sites (they refuse single files above 100 MB):
#     toolchain\windows-x64\cpp-tools\cpp-tools-01.zip, -02.zip, ...
# tools\unpack-cpp-tools.bat is the reverse; it puts them into toolchain\windows-x64\android-sdk.
#
# Run it on a computer that has the full Android SDK, after changing the NDK or CMake version
# (the same numbers as in gradle\libs.versions.toml):
#     powershell -ExecutionPolicy Bypass -File tools\pack-cpp-tools.ps1 -Sdk C:\path\to\Android\Sdk
#
# Every zip file can be unpacked by itself: a new one is started before the current one could grow
# past the limit. The files inside are named from the SDK folder on: ndk/<version>/..., cmake/<version>/...
# -------------------------------------------------------------------------------------------------
param(
    [string]$Sdk = $(if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }),
    [string]$Ndk = '28.2.13676358',
    [string]$CMake = '3.22.1',
    [int]$MaxMegabytes = 95
)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression

$root = Split-Path -Parent $PSScriptRoot
$target = Join-Path $root 'toolchain\windows-x64\cpp-tools'
$folders = @("ndk\$Ndk", "cmake\$CMake")
foreach ($folder in $folders) {
    if (-not (Test-Path -LiteralPath (Join-Path $Sdk $folder))) { throw "Not found: $(Join-Path $Sdk $folder). Give the SDK folder with -Sdk." }
}
New-Item -ItemType Directory -Force $target | Out-Null
Get-ChildItem -Path (Join-Path $target 'cpp-tools-*.zip') | Remove-Item

# A file can never take more room in a zip than its own size, so "size so far + next file" is a safe upper limit.
$limit = [long]$MaxMegabytes * 1MB - 2MB    # 2 MB stay free for the zip's list of contents
$sdkPrefix = (Resolve-Path -LiteralPath $Sdk).Path.TrimEnd('\') + '\'
$number = 0
$stream = $null
$zip = $null
$longest = ''

function Close-Zip { if ($script:zip) { $script:zip.Dispose(); $script:stream.Dispose(); $script:zip = $null } }
function Open-NextZip {
    Close-Zip
    $script:number++
    $path = Join-Path $target ('cpp-tools-{0:00}.zip' -f $script:number)
    $script:stream = [IO.File]::Open($path, [IO.FileMode]::Create, [IO.FileAccess]::ReadWrite)
    $script:zip = New-Object IO.Compression.ZipArchive($script:stream, [IO.Compression.ZipArchiveMode]::Create, $true)
    $script:entries = 0
}

try {
    foreach ($folder in $folders) {
        $files = Get-ChildItem -LiteralPath (Join-Path $Sdk $folder) -Recurse -File -Force | Sort-Object FullName
        Write-Host "$folder : $($files.Count) files"
        foreach ($file in $files) {
            if ($null -eq $zip -or ($entries -gt 0 -and ($stream.Length + $file.Length) -gt $limit)) { Open-NextZip }
            $name = $file.FullName.Substring($sdkPrefix.Length).Replace('\', '/')
            if ($name.Length -gt $longest.Length) { $longest = $name }
            $entry = $zip.CreateEntry($name, [IO.Compression.CompressionLevel]::Optimal)
            $entry.LastWriteTime = $file.LastWriteTime
            $to = $entry.Open()
            $from = [IO.File]::OpenRead($file.FullName)
            try { $from.CopyTo($to, 1MB) } finally { $from.Dispose(); $to.Dispose() }
            $entries++
        }
    }
} finally { Close-Zip }

$zips = Get-ChildItem -Path (Join-Path $target 'cpp-tools-*.zip') | Sort-Object Name
$tooBig = $zips | Where-Object { $_.Length -ge 99MB }
if ($tooBig) { throw "Too big for a Git hosting site: $($tooBig.Name -join ', '). Run again with a smaller -MaxMegabytes." }
'{0} zip files, {1:N0} MB together, the largest {2:N0} MB.' -f $zips.Count, (($zips | Measure-Object Length -Sum).Sum / 1MB), (($zips | Measure-Object Length -Maximum).Maximum / 1MB)
"Longest path inside: $($longest.Length) characters. With toolchain\windows-x64\android-sdk\ in front the project folder may have about $(259 - 37 - $longest.Length) characters."
