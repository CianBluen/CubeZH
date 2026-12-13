$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$j='D:\stm32cubemx\jre\bin'
$tmp=New-Item -ItemType Directory -Path (Join-Path ([IO.Path]::GetTempPath()) ([guid]::NewGuid().ToString()))
New-Item -ItemType Directory "$tmp\agent","$tmp\display" | Out-Null
& "$j\javac.exe" -encoding UTF-8 -proc:none -classpath "D:\stm32cubemx\STM32CubeMX.exe" --add-exports java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED -d "$tmp\agent" src\Agent.java
if($LASTEXITCODE){throw 'Agent compile failed'}
& "$j\javac.exe" -encoding UTF-8 -d "$tmp\display" src\Display.java
if($LASTEXITCODE){throw 'Display compile failed'}
"Premain-Class: Agent","Can-Retransform-Classes: true","" | Set-Content -Encoding ascii "$tmp\manifest"
& "$j\jar.exe" cf Display.jar -C "$tmp\display" .
if($LASTEXITCODE){throw 'Display packaging failed'}

(Get-FileHash Display.jar -Algorithm SHA256).Hash | Set-Content -Encoding ascii "$tmp\agent\display.sha256"
& "$j\jar.exe" cfm CubeZH.jar "$tmp\manifest" -C "$tmp\agent" .
if($LASTEXITCODE){throw 'Agent packaging failed'}
& "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /codepage:65001 /target:winexe /reference:System.Management.dll /out:CubeZH.exe src\Launcher.cs
if($LASTEXITCODE){throw 'Launcher build failed'}
