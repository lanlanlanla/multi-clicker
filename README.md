# MultiClicker · 多点轮流连点器

一个跑在 Windows 上的桌面小工具：**在多个屏幕坐标之间按设定顺序循环点击**。支持全局快捷键、随机间隔、开始倒计时与轮数限制，适合需要反复点击多个固定位置的场景。

纯 Java（Swing）实现，JDK 17 编译；也可以打包成免安装的单文件 `MultiClicker-Portable.exe`，双击即用。

## 功能特性

- **多点轮流点击**：坐标列表每行一个 `x,y`，按从上到下的顺序依次点击，可无限循环或指定轮数
- **坐标拾取**：点「拾取当前位置」或按 `F8`，窗口自动隐藏 3 秒，把鼠标移到目标位置即可记录当前坐标
- **全局热键**：`F6` 随时开始 / 停止，`F8` 拾取坐标；目标窗口在前台时也生效
- **随机间隔**：勾选后每次点击间隔在 `1 ~ 随机延时` 毫秒之间随机，避免固定节奏
- **开始倒计时**：点开始后有 N 秒倒计时，用于把目标窗口切到前台；开始后窗口自动最小化，停止后自动恢复
- **配置自动保存**：坐标和参数保存在 `multi-clicker-points.txt`，下次启动自动载入
- **单文件便携版**：jpackage 生成运行镜像 + C# 启动器把镜像压进一个 exe，首次运行解压到 `%LOCALAPPDATA%\MultiClicker`

## 界面与使用步骤

1. 点【拾取当前位置】后窗口自动隐藏 3 秒，把鼠标移到要点击的地方，窗口恢复并记录坐标
2. 重复第 1 步，把要轮流点的几个位置都加进列表（每行一个 `x,y`，按从上到下的顺序点击）
3. 设置【坐标间间隔】/【随机间隔】/【随机延时】/【开始前倒计时】/【轮数】(0 = 无限)
4. 点【开始连点】，按倒计时把目标窗口切到前台，程序自动最小化并按顺序点击
5. 点【停止】或按 `F6` 停止，窗口自动恢复

### 快捷键

| 按键 | 作用 |
| ---- | ---- |
| `F6` | 开始 / 停止连点 |
| `F8` | 拾取当前位置（窗口最小化时也可用） |

## 快速开始

### 方式 A：源码运行（需要 JDK 17+）

1. 安装 JDK 17 或更高版本，确保 `javac`、`javaw` 在 `PATH` 中
2. 双击 `scripts\start.bat`
   - 首次运行会自动把 `src\MultiClicker.java` 编译到 `out\`，之后直接启动

### 方式 B：便携版 exe

到 [Releases](../../releases) 下载 `MultiClicker-Portable.exe`，双击即用：

- 首次启动会把内置运行环境解压到 `%LOCALAPPDATA%\MultiClicker\app-1.0.1\`（升级时旧缓存目录不再复用，`app-1.0.0` 下的坐标配置会自动迁移）
- 配置文件 `multi-clicker-points.txt` 保存在解压目录中（与 `MultiClicker.exe` 同级）

## 配置文件

程序自动读写同目录下的 `multi-clicker-points.txt`（UTF-8），首次运行后自动生成。格式示例见 [`multi-clicker-points.example.txt`](multi-clicker-points.example.txt)。

| 键 | 说明 | 默认值 | 取值范围 |
| --- | --- | --- | --- |
| `interval` | 坐标间间隔（毫秒），未启用随机间隔时生效 | 600 | 50 ~ 60000 |
| `randomEnabled` | 是否启用随机间隔：`1` 启用 / `0` 关闭 | 1 | - |
| `randomDelay` | 随机延时上限（毫秒），启用时每次等待 `1 ~ randomDelay` 随机 | 200 | 10 ~ 60000 |
| `startDelay` | 开始前倒计时（秒） | 3 | 0 ~ 60 |
| `rounds` | 轮数，`0` 表示无限循环 | 0 | 0 ~ 999999 |
| `x,y` | 其余每行一个坐标，从上到下依次点击；`#` 开头为注释 | - | x, y ≥ 0 |

## 目录结构

```text
multi-clicker/
├── src/MultiClicker.java                 # 主程序（Swing 界面 + 连点逻辑 + 配置读写）
├── lib/                                  # JNativeHook 依赖（jar + Windows x64 dll）
├── launcher/launcher.cs                  # C# 便携启动器：首启把 app.zip 解压到 LOCALAPPDATA
├── scripts/
│   ├── start.bat                         # 源码方式启动（需要 JDK 17+）
│   ├── build.ps1                         # 一键构建：javac -> jar -> jpackage -> 便携 exe
│   └── MANIFEST.MF                       # jar 清单（Main-Class / Class-Path）
├── multi-clicker-points.example.txt      # 配置文件示例
├── docs/PRD.md                           # 产品需求文档
├── licenses/                             # 第三方许可证全文（JNativeHook、OpenJDK）
├── THIRD-PARTY-NOTICES.md                # 第三方组件与许可声明
├── .gitignore / .gitattributes
├── LICENSE
└── README.md
```

## 构建

需要：JDK 17+（`javac`、`jar`、`jpackage` 在 `PATH` 中）。

```powershell
# 只生成 app-image -> dist\MultiClicker\
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build.ps1

# 同时生成单文件便携 exe -> dist\MultiClicker-Portable.exe
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\build.ps1 -Portable
```

- `-Portable` 会调用 .NET Framework 自带的 `csc.exe` 编译 `launcher/launcher.cs`，并把 jpackage 产物压缩为 `app.zip` 作为嵌入资源
- 构建产物 `build/`、`dist/` 已被 `.gitignore` 忽略，不入库；发布时把 `MultiClicker-Portable.exe` 挂到 GitHub Releases

## 说明与限制

- 仅支持 **Windows x64**（`JNativeHook-2.2.2.x86_64.dll` 与 jpackage 打包目标均为 Windows x64）
- 坐标是屏幕绝对像素坐标：改变分辨率、缩放或窗口位置后需要重新拾取
- 程序启动时默认置顶 5 秒方便找到窗口，之后自动取消置顶；点开始后自动最小化
- 连点时会占用鼠标，随时按 `F6` 或点【停止】中断

## 合法使用与免责声明

- 本项目是**通用桌面自动化工具**（模拟鼠标点击），不针对任何特定软件，不包含破解、绕过授权、外挂、注入或规避检测等功能
- 请在**你有权操作的环境**中使用，并自行确保使用行为符合目标软件 / 平台的服务条款及适用法律法规；因使用本项目产生的任何后果由使用者自行承担
- 本软件按 **“AS IS”** 提供，不附带任何明示或默示的担保（详见 [LICENSE](LICENSE)）
- 如你是权利人并认为本项目内容侵犯了你的合法权益，请通过 GitHub Issues 联系，我们会及时处理

## 第三方依赖与许可

- [JNativeHook](https://github.com/kwhat/jnativehook) 2.2.2 —— 全局键盘监听，上游为 GPL-3.0 / LGPL-3.0 双许可，本项目按 **LGPL-3.0** 使用；`lib/` 下为官方发布原文件，未作修改；许可证全文见 [`licenses/`](licenses/)
- 便携版 exe 内含 OpenJDK 17 运行时，GPL v2 + Classpath Exception，许可文本见 [`licenses/openjdk/`](licenses/openjdk/)
- 完整声明见 [`THIRD-PARTY-NOTICES.md`](THIRD-PARTY-NOTICES.md)

## License

本项目自身代码以 [MIT](LICENSE) 许可发布 © 2026 lanlanlanla。第三方组件适用其各自的许可证，详见 [`THIRD-PARTY-NOTICES.md`](THIRD-PARTY-NOTICES.md)。
