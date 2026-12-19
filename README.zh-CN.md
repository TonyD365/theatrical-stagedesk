<p align="center">
  <img src="docs/images/banner.svg" alt="Theatrical: StageDesk：Theatrical 的触控 DMX 灯光控制台附属模组" width="820">
</p>

<p align="center">
  <a href="https://github.com/TonyD365/theatrical-stagedesk/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/TonyD365/theatrical-stagedesk?color=e8892b&include_prereleases"></a>
  <a href="https://github.com/TonyD365/theatrical-stagedesk/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/TonyD365/theatrical-stagedesk/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Minecraft 1.19.2 | 1.20.1" src="https://img.shields.io/badge/Minecraft-1.19.2%20%7C%201.20.1-62B47A">
  <img alt="Fabric" src="https://img.shields.io/badge/loader-Fabric%20%7C%20Forge-DBD0B4">
  <img alt="Needs Theatrical" src="https://img.shields.io/badge/needs-Theatrical-e8892b">
  <a href="LICENSE"><img alt="MIT license" src="https://img.shields.io/github/license/TonyD365/theatrical-stagedesk?color=22d3ee"></a>
</p>

<p align="center">
  <a href="https://github.com/TonyD365/theatrical-stagedesk/releases/latest"><b>⬇️ 下载</b></a> ·
  <a href="https://tonyd365.github.io/theatrical-stagedesk/zh/">官网</a> ·
  <a href="#功能">功能</a> ·
  <a href="#安装">安装</a> ·
  <a href="CHANGELOG.md">更新日志</a> ·
  <a href="README.md">English</a> ·
  <a href="https://github.com/TonyD365/theatrical-stagedesk/issues/new/choose">反馈问题</a>
</p>

**StageDesk** 是 [Theatrical](https://modrinth.com/mod/theatrical) 的附属模组：在 Minecraft 里放一台完整尺寸的灯光控制台，
**完全复刻 ETC Eos**：同样的命令写法、显示画面、按键和行为。专业的 Eos 灯光师不用任何培训就能直接上手。
输入 `Chan 1 Thru 10 @ Full Enter`、录 Cue、按 **GO**，它通过 DMX 控制 Theatrical 的灯具。

按键、推子、亮度滚轮和触屏全部在世界里直接点击，中间没有菜单，和姊妹模组
[VenueSound](https://github.com/TonyD365/venue-sound) 的调音台一样。

> StageDesk 是爱好者制作的模组，与 ETC 没有关联，也未获其认可。

## 用法和 Eos 一样

命令参考就是 Eos 官方[手册](https://www.etcconnect.com/WebDocs/Controls/EosFamilyOnlineHelp/en/Default.htm)：手册里关于写法、显示画面和按键的内容，在这里都适用。仅有这几处不同：

- 可以直接用键盘在命令行里打字，不确定时会问“Do you mean ...?”。
- 命令行里 At 键显示为 `@`。
- Shift + 右键进入屏幕视图，带一个自由指针（可拖动、可滚轮）。

## 两台控台

| | |
| --- | --- |
| **SD-1**（台面 6 格,含显示器 8 格） | 小型控台：两排共 40 个推子，两块立式显示器。 |
| **SD-X**（台面 8 格,含显示面板 10 格） | 旗舰控台：一块宽显示面板、40 个 target 键、十个带发光滚轮的电动推子、带六个编码器的编码器屏。见 [SD-X 说明](docs/guide/sdx.zh-CN.md)。 |

两台运行同一套软件，在一台上保存的演出可以在另一台上读取。

![StageDesk SD-X](docs/images/sdx.png)

## 功能

![StageDesk SD-1](docs/images/sd1.png)

- **Cue 与回放：** 每通道独立渐变的 Cue 列表，Assert、Mark 和 AutoMark，链接与循环，后台回放，Cue 号精确到千分位，推子回放与主回放用同一套 Cue 引擎。
- **调色板、预设与组：** 亮度 / Focus / 颜色 / Beam 调色板，可嵌套调色板的预设，带 Offset 的组，颜色路径。
- **效果、Sub、宏、快照：** 步进、绝对、相对效果和内置效果，带优先级和 HTP/LTP 的 Sub，带 Loop 和 Wait 的宏，快照。
- **手动控制：** Sneak、Park、Capture，逐参数的 Null 和 Make Manual，Query、Recall From、Rem Dim、Highlight、Offset。
- **多 Universe 配接：** 最多 64 个 Universe，绝对地址（`u/地址`），由服务器端输出到对应的 Theatrical DMX 网络，没人在线也照常工作。
- **灯具库：** 真实灯具及其模式、Pan/Tilt/Zoom 范围，以及 Theatrical 自带的灯。Patch 支持 Part、属性、Unpatch 和 Swap。
- **显示页：** Live、PSD、Patch、Cues、Groups、调色板、Effects、Color Picker、ML Controls、Augment3d、Show Control 等，按 Eos 标签号排列，分布在**两块显示器**上。
- **演出文件：** 保存在世界里；Setup、Record/Delete Confirm 等系统设置与 Eos 一致。
- **加载器：** Fabric 和 Forge，Minecraft 1.19.2 和 1.20.1。

右键点按键、推子或屏幕；滚轮可转动推子、编码器和亮度轮；按住鼠标中键放大。任何游戏模式下 8 格内都能点到，但不能隔墙点击。

![显示器](docs/images/sd1-monitor.png)

完整列表见[更新日志](CHANGELOG.md)。

## 同样已经做好

- **网页镜像：** 在本机浏览器里显示并操作两块显示器和按键面，可以弹出独立窗口；在游戏里点一下控台即可绑定。见[网页镜像说明](docs/guide/web.zh-CN.md)。
- **跟随玩家的摇头灯**，带 Focus Points 和 Trackables。
- **和 Eos 一样的显示布局：** CIA 浏览器、Home、Quick Access、可滚动的列表。

## 安装

StageDesk 支持 **Fabric** 和 **Forge**，适用于 Minecraft **1.19.2** 和 **1.20.1**。

| 需要 | Fabric | Forge |
|---|---|---|
| Minecraft | 1.19.2 或 1.20.1 | 1.19.2 或 1.20.1 |
| 加载器 | [Fabric Loader](https://fabricmc.net/use/) 0.15 或更新 | [Forge](https://files.minecraftforge.net/) 43 或更新（1.19.2）、47 或更新（1.20.1） |
| [Fabric API](https://modrinth.com/mod/fabric-api) | 对应你的 Minecraft 版本 | 不需要 |
| [Theatrical](https://modrinth.com/mod/theatrical) | 对应版本（Fabric）| 对应版本（Forge）|
| [Architectury API](https://modrinth.com/mod/architectury-api) | 对应版本（Fabric）| 对应版本（Forge）|

从[最新发布](https://github.com/TonyD365/theatrical-stagedesk/releases/latest)下载对应加载器的 StageDesk jar（Fabric 用 `theatrical-stagedesk-fabric-<版本>+mc<MC版本>.jar`，Forge 用 `theatrical-stagedesk-forge-<版本>+mc<MC版本>.jar`，`<MC版本>` 为 `1.19.2` 或 `1.20.1`），和上面这些模组一起放进 `mods` 文件夹。

**Minecraft 1.19.2：** 1.19.2 版的 Theatrical（1.0.0-alpha.3）是早期版本，没有 DMX 网络，只有一个 Universe，
所以控台只显示一个名为 **Theatrical** 的网络，只有 Universe 1 能控制灯具；它唯一的 DMX 灯具是摇头灯（moving light）。
控台的其他功能与 1.20.1 完全相同。

## 帮助与反馈

- 发现 bug 或有想法？[提交 issue](https://github.com/TonyD365/theatrical-stagedesk/issues/new/choose)。
- 另见 [SUPPORT.md](SUPPORT.md) 和 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 许可

[MIT](LICENSE)。StageDesk 是独立的爱好者项目，与任何灯光控制台厂商无关。
