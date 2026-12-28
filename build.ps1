param(
    [Parameter(Mandatory=$true)][string]$GameJar,
    [Parameter(Mandatory=$true)][string]$PolyphonJar,
    [string]$Jdk = $env:JAVA_HOME
)
$ErrorActionPreference = 'Stop'
if (!$Jdk) { throw 'Set JAVA_HOME or supply -Jdk for JDK 21.' }
$cp = @((Resolve-Path $GameJar).Path, (Resolve-Path $PolyphonJar).Path) -join [IO.Path]::PathSeparator
$work = Join-Path $PSScriptRoot ('build/' + [guid]::NewGuid().ToString('N'))
$classes = "$work/classes"
$output = "$PSScriptRoot/dist/Don't Lose Your Cattle"
New-Item -ItemType Directory -Force "$classes/META-INF", "$output/V71/script" | Out-Null
$sources = @(Get-ChildItem "$PSScriptRoot/src" -Recurse -Filter *.java | ForEach-Object FullName)
& "$Jdk/bin/javac" --release 21 -encoding UTF-8 -cp $cp -d $classes @sources
if ($LASTEXITCODE) { throw 'Compilation failed' }
Copy-Item "$PSScriptRoot/src/META-INF/polyphon.json" "$classes/META-INF"
$testCP = $classes + [IO.Path]::PathSeparator + $cp
& "$Jdk/bin/javac" --release 21 -encoding UTF-8 -cp $testCP -d "$work/tests" "$PSScriptRoot/tests/pasturedev/live/PolicyTest.java" "$PSScriptRoot/tests/pasturedev/live/FarmSeasonTest.java"
if ($LASTEXITCODE) { throw 'Test compilation failed' }
& "$Jdk/bin/java" -cp ("$work/tests" + [IO.Path]::PathSeparator + $testCP) pasturedev.live.PolicyTest
if ($LASTEXITCODE) { throw 'Policy tests failed' }
& "$Jdk/bin/java" -ea -cp ("$work/tests" + [IO.Path]::PathSeparator + $testCP) pasturedev.live.FarmSeasonTest
if ($LASTEXITCODE) { throw 'Farm tests failed' }
& "$Jdk/bin/jar" cf "$output/V71/script/PastureReconstruction.jar" -C $classes .
if ($LASTEXITCODE) { throw 'Packaging failed' }
Copy-Item "$PSScriptRoot/mod/_Info.txt" $output -Force
Write-Output $output
