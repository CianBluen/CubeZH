# STM32CubeMX-ZH

STM32CubeMX-ZH 是传统 Windows 版 STM32CubeMX 的非官方汉化启动器。双语模式把中文和英文原文并列显示，方便对照英文教程。紧凑模式优先显示中文，部分控件可悬停查看原文。工具使用 1,431 条本地译文，不修改 CubeMX 安装文件、芯片数据库或代码生成模板。

**[下载 v2.1.0 · Windows x64](https://github.com/CianBluen/STM32CubeMX-ZH/releases/download/v2.1.0/STM32CubeMX-ZH-2.1.0.zip)** · [发布说明与 SHA-256 校验](https://github.com/CianBluen/STM32CubeMX-ZH/releases/tag/v2.1.0) · [全部实测型号](docs/compatibility.md) · [使用说明](使用说明.md)

![STM32CubeMX-ZH 启动器，查询 STM32F103C8T6](docs/launcher.png)

## 快速开始

1. 安装 [STM32CubeMX](https://www.st.com/en/development-tools/stm32cubemx.html)，保存工程并退出已打开的 CubeMX。
2. 完整解压下载的 **STM32CubeMX-ZH-2.1.0.zip**，双击 `STM32CubeMX-ZH.exe`。GitHub 自动生成的 Source code 压缩包需要自行构建。
3. 选择包含 `STM32CubeMX.exe` 的安装目录。可输入 `F103C8T6`、`STM32F407VGT6` 或 `H743` 查询当前版本的芯片库。
4. 检查通过后，点击“启动双语版”。需要切回英文时，退出后用原版快捷方式启动。

## 兼容哪些版本

| STM32CubeMX 版本 | 测试范围 |
| --- | --- |
| **6.8.1-RC4**，Java 11.0.17 | 实测 F407 界面、28 个参考型号的工程保存、F103 工程生成 |
| **6.17.0-RC5**，Java 21.0.9 | 实测 G474 界面、34 个参考型号的工程保存、F103 工程生成与固件编译 |
| 6.8.x 至 6.19.x 的其他正式版与 RC 构建 | 可尝试启动，未逐版本验证。需要通过本机 Java、主程序和 Swing 控件检查 |
| STM32CubeMX2、其他 IDE 内嵌的配置界面 | 不适用 |

适用于 Windows x64 和内置 Java 11 至 25。已在 Java 11、17、21、22、25 上测试双语与紧凑模式控件。运行时检查通过并不保证所有页面都能正常汉化。

## 哪些芯片做过对照

以下按系列列出 35 个参考型号，省略共同前缀 STM32。小写 x 为 ST 数据库的通配位。具体型号能否选用取决于所选 CubeMX 的官方数据库和对应固件包。

| 系列 | 做过工程保存对照的型号 |
| --- | --- |
| C0、F0、F1、F2、F3 | C011F6Px、F030C8Tx、F103C8Tx、F103ZEHx、F205RBTx、F301C6Tx |
| F4、F7 | F401CCUx、F407VGTx、F411CEUx、F429ZITx、F746ZGYx、F767ZITx |
| G0、G4、H5、H7 | G030C8Tx、G431CBTx、G474RETx、H563ZITx、H743ZITx、H750VBTx |
| L0、L1、L4、L4+、L5 | L031K6Tx、L100C6Ux、L476RGTx、L4P5AGIx、L552CCTx |
| U0、U3、U5、N6 | U031C6Tx、U375CETx、U575ZITx、N645A0HxQ |
| WB、WB0、WBA、WL、WL3 | WB55RGVx、WB05KZVx、WBA52CEUx、WBA50KGUx、WLE5JCIx、WL3RK8Vx |
| MP1、MP2 | MP131AAEx、MP211AALx |

同一 CubeMX 版本下，英文版与双语版保存的 **62 组 .ioc 文件逐字节一致**。其中 F103C8T6 另做了代码生成对照，6.17.0-RC5 上的两份 BIN 也一致。其他型号主要验证加载和保存，未逐一验证外设功能、编译和实板运行。详见[按版本列出的型号清单](docs/compatibility.md)与[测试记录](docs/verification.md)。

## 哪些地方已汉化，哪些仍是英文

| 区域 | 当前表现 |
| --- | --- |
| 常用菜单、首页、芯片选型、引脚配置、工程管理、代码生成设置 | 已覆盖常用标签和操作，少数选项仍缺词 |
| 时钟树、窄按钮、表头、外设参数与下拉项 | 部分保留英文或只显示短译，鼠标停留约半秒可在部分控件上查看中英对照 |
| 自绘图形、动态报错、部分弹窗和帮助提示、未知 HTML | 覆盖不完整，可能只显示英文 |
| 欢迎页图片、嵌入式网页、外部帮助文档 | 未汉化 |
| 芯片型号、引脚、寄存器、代码标识符、用户输入和生成文件 | 有意保留原文。遇到参数歧义请核对英文值 |

可在启动器里编辑 [中文词库.json](中文词库.json)，重新检查并重启后生效。缺词记录只采集白名单中的部分静态文字。窄列或高缩放下仍可能发生截断。

![6.8.1-RC4 上的 STM32F407 双语界面](docs/f407.png)

![6.17.0-RC5 上的 STM32G474 紧凑界面](docs/g474.png)

## 构建和回归

在 Windows 的 PowerShell 7 中使用 JDK 21 和系统 .NET Framework 4.x 编译器构建。构建时用本地 ASM 源码编译独立命名空间，发布时请附带 ASM-LICENSE.txt。产物为 STM32CubeMX-ZH.exe、STM32CubeMX-ZH.jar、Display.jar，须配合中文词库.json 与 static.txt 使用。

```powershell
.\build.ps1 -JavaHome 'D:\stm32cubemx\jre'
.\tests\run.ps1 -Installations @('D:\stm32cubemx') -JavaHome 'D:\stm32cubemx\jre'
```

## 说明

这是独立的非官方工具。没有打包 ST 主程序、芯片数据库或固件。需要自行安装 [STM32CubeMX](https://www.st.com/en/development-tools/stm32cubemx.html)。参考 [CubeMX-CN](https://github.com/NingZiXi/CubeMX-CN) 的独立启动思路和 [STM32CubeMX-Chinese-Patcher](https://github.com/fraternity-z/STM32CubeMX-Chinese-Patcher) 的兼容性检查思路。字节码处理使用 [ASM 9.8](https://asm.ow2.io/)。
