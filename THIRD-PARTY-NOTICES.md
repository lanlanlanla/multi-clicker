# 第三方组件与许可声明（Third-Party Notices）

本项目自身编写的代码（`src/`、`launcher/`、`scripts/` 及文档）以 **MIT License** 发布，全文见 [`LICENSE`](LICENSE)。

本项目使用或分发了以下第三方组件。它们版权归各自作者所有，适用各自的许可证；MIT 许可证不覆盖这些组件。

## 1. JNativeHook 2.2.2

| 项 | 内容 |
| --- | --- |
| 项目主页 | https://github.com/kwhat/jnativehook |
| 版权 | Copyright (C) 2006-2021 Alexander Barker 及贡献者，见 [`licenses/JNativeHook-AUTHORS`](licenses/JNativeHook-AUTHORS) |
| 许可证 | GNU GPL v3.0 / LGPL v3.0 双许可；本项目依据 **LGPL-3.0** 使用 |
| 用途 | 全局键盘监听（F6 / F8 热键） |
| 分发文件 | `lib/jnativehook.jar`、`lib/JNativeHook-2.2.2.x86_64.dll`，均为官方发布原文件，**未作任何修改**（jar 的 SHA-1 与 Maven Central `com.github.kwhat:jnativehook:2.2.2` 一致） |
| 许可证全文 | [`licenses/COPYING.md`](licenses/COPYING.md)（GPL-3.0）、[`licenses/COPYING.LESSER.md`](licenses/COPYING.LESSER.md)（LGPL-3.0 附加许可） |
| 对应源码 | https://github.com/kwhat/jnativehook/tree/2.2.2 |

本项目只在运行时调用 JNativeHook 的公开接口，没有修改该库。如需替换或重新链接该库：源码运行方式下，直接替换 `lib/` 下两个文件后重新启动即可；便携版中该库位于 `%LOCALAPPDATA%\MultiClicker\app-1.0.1\app\`（`multi-clicker.jar` 与 `lib\jnativehook.jar`、`lib\JNativeHook-2.2.2.x86_64.dll`），也可修改后使用 `scripts/build.ps1` 重新构建。

## 2. OpenJDK 17 运行时（仅便携版 exe 内含）

便携版 `MultiClicker-Portable.exe` 通过 JDK 自带的 `jpackage` 打包，内嵌一个 OpenJDK 17 运行时。

| 项 | 内容 |
| --- | --- |
| 许可证 | GPL v2 + Classpath Exception |
| 许可证副本 | [`licenses/openjdk/`](licenses/openjdk/)（`GPLv2-LICENSE.txt`、`ASSEMBLY_EXCEPTION.txt`、`ADDITIONAL_LICENSE_INFO.txt`）；便携版首次运行解压后，同一套文本也位于 `runtime/legal/java.base/` |
| 源码 | https://openjdk.org/ （各发行版源码如 https://github.com/adoptium/temurin17-binaries ） |

本项目没有修改 OpenJDK 运行时，只是将其与程序一同打包分发。

## 3. .NET Framework（仅构建期与启动器）

`launcher/launcher.cs` 使用 Windows 自带的 .NET Framework（`csc.exe` 与系统类库）编译，没有再分发 .NET Framework 本身；启动器源码属本项目，按 MIT 许可发布。

## 合法使用提示

本项目是通用桌面自动化工具（模拟鼠标点击），不针对任何特定软件，不包含破解、绕过授权、外挂、注入或规避检测等功能。请在你有权操作的环境中使用，并自行确保使用行为符合目标软件 / 平台的服务条款及适用法律法规；软件按 “AS IS” 提供，不附带任何明示或默示担保（详见 [`LICENSE`](LICENSE)）。

如你是权利人并认为本项目内容侵犯了你的合法权益，请通过 GitHub Issues 联系，我们会及时处理。
