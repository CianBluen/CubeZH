param([string[]]$Installations=@('D:\stm32cubemx'),[string]$JavaHome='D:\stm32cubemx\jre')
$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot)
try {
    New-Item -ItemType Directory -Force build\tests | Out-Null
    & "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /codepage:65001 /out:build\Compatibility.exe tests\Compatibility.cs
    if($LASTEXITCODE){throw 'Test harness compile failed'}
    & .\build\Compatibility.exe @Installations
    if($LASTEXITCODE){throw 'Version or installation check failed'}
    & "$JavaHome\bin\javac.exe" --release 11 -encoding UTF-8 -d build\tests tests\CheckZHRegression.java
    if($LASTEXITCODE){throw 'Regression test compile failed'}
    foreach($mx in $Installations){
        foreach($mode in 'dual','compact'){
            & "$mx\jre\bin\java.exe" '-Djava.awt.headless=true' "-Dstm32cubemxzh.mode=$mode" '-javaagent:STM32CubeMX-ZH.jar' -cp build\tests CheckZHRegression
            if($LASTEXITCODE){throw "$mode regression failed for $mx"}
        }
    }
} finally {Pop-Location}
