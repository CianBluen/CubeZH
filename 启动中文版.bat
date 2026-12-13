@echo off
setlocal
chcp 65001 >nul
set "MX=D:\stm32cubemx"
set "ZH=%~dp0"
if not exist "%MX%\jre\bin\java.exe" goto missing
if not exist "%MX%\STM32CubeMX.exe" goto missing
if not exist "%ZH%中文词库.json" goto missing
if not exist "%ZH%CubeZH.jar" goto missing
if not exist "%ZH%Display.jar" goto missing
if not exist "%ZH%static.txt" goto missing
pushd "%MX%" || goto missing
echo 正在启动 STM32CubeMX 中英双语版，请保留此窗口。
"%MX%\jre\bin\java.exe" -Djavax.net.ssl.trustStoreType=WINDOWS-ROOT -Dsun.java2d.d3d=false --add-exports java.desktop/sun.awt=ALL-UNNAMED --add-opens java.desktop/java.awt=ALL-UNNAMED -Dfile.encoding=UTF8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 "-javaagent:%ZH%CubeZH.jar" -jar STM32CubeMX.exe
set "RC=%ERRORLEVEL%"
popd
if "%RC%"=="0" exit /b 0
echo 启动或运行异常，请检查上方提示和中文词库格式。
pause
exit /b 1
:missing
echo 找不到必要文件，请确认安装路径及汉化工具目录完整。
pause
exit /b 1
