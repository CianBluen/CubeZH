# CubeZH · STM32CubeMX 中英双语启动器

在配置 STM32 外设时查看中文说明，同时保留英文术语，方便对照教程和数据手册。CubeZH 使用 Java Agent 在当前进程中处理 Swing 界面文字，词库包含 1,203 条离线译文。

**适用范围仅限 Windows x64、STM32CubeMX 内部版本 `6.17.0-RC5`、内置 Java 21。** 启动器按 EXE 的产品版本检查，其他构建（包括仅显示 `6.17.0` 的构建）不能启用汉化。

[下载 v2.0.1 Windows 版](https://github.com/CianBluen/CubeZH/releases/download/v2.0.1/CubeZH-2.0.1.zip) · [发布与校验文件](https://github.com/CianBluen/CubeZH/releases/tag/v2.0.1) · [测试记录](docs/verification.md)

![STM32F103C8T6 的 GPIO、ADC 和 USART 配置界面](docs/gpio.png)

## 开始使用

1. 先从 [ST 官网](https://www.st.com/en/development-tools/stm32cubemx.html) 获取并安装匹配的 STM32CubeMX。保存工程并退出所有 CubeMX 窗口。
2. 下载 Release 附件 **CubeZH-2.0.1.zip**，完整解压到可写目录。GitHub 自动生成的 Source code 压缩包只含源码。
3. 双击 `CubeZH.exe`，确认安装路径，必要时点“浏览”选择含 `STM32CubeMX.exe` 的目录。
4. 点“启动双语版”。需要节省空间时勾选“紧凑模式”。部分表格、时钟树和窄控件可悬停约半秒查看中英对照。

要切回英文，关闭 CubeMX 后使用原快捷方式。工具不向 CubeMX 安装目录写入补丁，两种启动方式共用 CubeMX 的工程历史、用户偏好和固件库。工具没有数字签名，可核对 Release 的 SHA-256 或自行构建。

## 覆盖范围和测试

部分自绘区域、动态提示、嵌入式网页和图片保留英文。窄列可能截断，专业参数请对照英文原文。可在启动器中编辑 UTF-8 格式的 [中文词库](中文词库.json)，重新检查并重启后生效。

用 STM32F103C8T6 的两套 CMake 测试工程分别验证了英文、双语和紧凑模式。每套工程的三组生成文件、ELF 和 BIN 分别一致。未验证所有外设和实板运行。详见[测试环境与结果](docs/verification.md)及[使用说明](使用说明.md)。

## 从源码构建

使用 Windows、PowerShell 7、CubeMX 自带的 Java 21 开发工具和 .NET Framework 4.x 的 C# 编译器。构建脚本默认使用 `D:\stm32cubemx`。若安装位置不同，先把 `build.ps1` 中指向该目录的两处路径改为实际路径。运行时推荐用图形启动器，诊断用的 BAT 也固定使用上述目录。

在仓库根目录执行以下命令。构建产物为 `CubeZH.exe`、`CubeZH.jar` 和 `Display.jar`，运行时保留同目录的词库和 `static.txt`。

```powershell
.\build.ps1
$mx = 'D:\stm32cubemx'  # 按安装位置调整
& "$mx\jre\bin\javac.exe" -encoding UTF-8 -d tests tests\CheckZHRegression.java
foreach ($mode in 'dual','compact') {
    & "$mx\jre\bin\java.exe" '-Djava.awt.headless=true' "-Dcubezh.mode=$mode" '-javaagent:CubeZH.jar' -cp "tests;$mx\STM32CubeMX.exe" CheckZHRegression
    if ($LASTEXITCODE) { throw "Regression failed for $mode" }
}
```

## 项目说明

这是独立的非官方项目，与 STMicroelectronics 无隶属关系。发布包不含 STM32CubeMX、ST 固件库或用户工程。独立启动和兼容性检查的设计参考了 [CubeMX-CN](https://github.com/NingZiXi/CubeMX-CN) 与 [STM32CubeMX-Chinese-Patcher](https://github.com/fraternity-z/STM32CubeMX-Chinese-Patcher)。
