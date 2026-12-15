param([string]$JavaHome=$env:STM32CUBEMX_ZH_JDK)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
if(!$JavaHome){$JavaHome='D:\stm32cubemx\jre'}
$j=Join-Path $JavaHome 'bin'
$tmp=New-Item -ItemType Directory -Path (Join-Path $PSScriptRoot ("build\"+[guid]::NewGuid().ToString())) -Force
New-Item -ItemType Directory "$tmp\agent","$tmp\display" | Out-Null
$asm='src\asm-9.8-sources.jar'
if((Get-FileHash $asm).Hash -ne 'C6294794F956F21E2B252A9BF65A96CE0489FB4C0F978447D85C8A75E485B633'){throw 'Invalid ASM sources'}
$archive=[IO.Compression.ZipFile]::OpenRead((Resolve-Path $asm).Path)
try {
    $sources=foreach($entry in $archive.Entries){
        if($entry.FullName -cmatch '^org/objectweb/asm/[A-Za-z0-9]+\.java$'){
            $reader=[IO.StreamReader]::new($entry.Open())
            try { $body=$reader.ReadToEnd() } finally { $reader.Dispose() }
            $file=Join-Path $tmp.FullName $entry.Name
            [IO.File]::WriteAllText($file,$body.Replace('org.objectweb.asm','stm32cubemxzh.internal.asm'))
            $file
        }
    }
}finally{ $archive.Dispose() }
& "$j\javac.exe" --release 11 -encoding UTF-8 -proc:none -d "$tmp\agent" src\Agent.java src\Dictionary.java src\CheckZHProbe.java @sources
if($LASTEXITCODE){throw 'Agent compile failed'}
& "$j\javac.exe" --release 11 -encoding UTF-8 -d "$tmp\display" src\Display.java src\PeripheralText.java
if($LASTEXITCODE){throw 'Display compile failed'}
"Premain-Class: Agent","Can-Retransform-Classes: true","" | Set-Content -Encoding ascii "$tmp\manifest"
& "$j\jar.exe" cf Display.jar -C "$tmp\display" .
if($LASTEXITCODE){throw 'Display packaging failed'}
(Get-FileHash Display.jar -Algorithm SHA256).Hash | Set-Content -Encoding ascii "$tmp\agent\display.sha256"
& "$j\jar.exe" cfm STM32CubeMX-ZH.jar "$tmp\manifest" -C "$tmp\agent" .
if($LASTEXITCODE){throw 'Agent packaging failed'}
& "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /codepage:65001 /target:winexe /reference:System.Management.dll /out:STM32CubeMX-ZH.exe src\Launcher.cs src\ChipCatalog.cs
if($LASTEXITCODE){throw 'Launcher build failed'}
if(!(Test-Path -LiteralPath '未翻译文本.txt')){New-Item -ItemType File '未翻译文本.txt' | Out-Null}
