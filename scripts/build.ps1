#Requires -Version 5.1
<#
  Build multi-clicker (Windows).

  Usage:
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build.ps1            # app-image only
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build.ps1 -Portable  # + single-file exe

  Output:
    dist\MultiClicker\              jpackage app-image (run MultiClicker.exe inside)
    dist\MultiClicker-Portable.exe  single-file portable exe (with -Portable)
#>
param([switch]$Portable)

$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

Write-Host "[1/4] javac ..."
New-Item -ItemType Directory -Force -Path build/classes | Out-Null
Remove-Item -Recurse -Force build/classes/* -ErrorAction SilentlyContinue
javac -encoding UTF-8 -cp "lib/jnativehook.jar" -d build/classes src/MultiClicker.java
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "[2/4] jar ..."
New-Item -ItemType Directory -Force -Path build/input/lib | Out-Null
Copy-Item -Path "lib/jnativehook.jar", "lib/JNativeHook-*.dll" -Destination build/input/lib/ -Force
jar cfm build/input/multi-clicker.jar scripts/MANIFEST.MF -C build/classes .
if ($LASTEXITCODE -ne 0) { throw "jar failed" }

Write-Host "[3/4] jpackage ..."
Remove-Item -Recurse -Force dist/MultiClicker -ErrorAction SilentlyContinue
jpackage --type app-image --name MultiClicker --input build/input --main-jar multi-clicker.jar --main-class MultiClicker --dest dist --java-options "-Dfile.encoding=UTF-8" --app-version 1.0
if ($LASTEXITCODE -ne 0) { throw "jpackage failed" }

if ($Portable) {
    Write-Host "[4/4] portable exe ..."
    Remove-Item -Force build/app.zip -ErrorAction SilentlyContinue
    Compress-Archive -Path "dist/MultiClicker/*" -DestinationPath build/app.zip -CompressionLevel Optimal
    $csc = Join-Path $env:SystemRoot "Microsoft.NET\Framework64\v4.0.30319\csc.exe"
    if (-not (Test-Path $csc)) { throw "csc.exe not found: $csc" }
    & $csc /nologo /target:winexe /r:System.IO.Compression.dll /r:System.IO.Compression.FileSystem.dll "/out:$root\dist\MultiClicker-Portable.exe" "/resource:$root\build\app.zip,app.zip" "$root\launcher\launcher.cs"
    if ($LASTEXITCODE -ne 0) { throw "csc failed" }
}

Write-Host "BUILD OK"
