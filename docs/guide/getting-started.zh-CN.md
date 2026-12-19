# 快速上手

本页带你从空空的 mods 文件夹走到一盏会响应控台的灯:安装、获取并放置控台、选择 DMX 网络、给灯具做 Patch。大约需要十分钟。

## 1. 安装

| 需要 | 版本 |
| --- | --- |
| Minecraft | 1.19.2 或 1.20.1 |
| [Fabric Loader](https://fabricmc.net/use/) 0.15 或更新,或 [Forge](https://files.minecraftforge.net/) | Forge 43+(1.19.2)、47+(1.20.1) |
| [Fabric API](https://modrinth.com/mod/fabric-api) | 仅 Fabric,对应你的 Minecraft 版本 |
| [Theatrical](https://modrinth.com/mod/theatrical) | 对应你的 Minecraft 版本和加载器 |
| [Architectury API](https://modrinth.com/mod/architectury-api) | Theatrical 的前置 |

把以上所有模组和 StageDesk 的 jar(来自
[最新发布版](https://github.com/TonyD365/theatrical-stagedesk/releases/latest))一起放进 `mods` 文件夹,然后启动游戏。
按加载器和 Minecraft 版本选 jar:`theatrical-stagedesk-<fabric|forge>-<版本>+mc<1.19.2|1.20.1>.jar`。

**Minecraft 1.19.2：** 1.19.2 版的 Theatrical（1.0.0-alpha.3）是早期版本，没有 DMX 网络，只有一个 Universe，
所以控台只显示一个名为 **Theatrical** 的网络，只有 Universe 1 能控制灯具；它唯一的 DMX 灯具是摇头灯（moving light）。
控台的其他功能与 1.20.1 完全相同。

## 2. 获取并放置控台

共有两台控台,都在 **Theatrical: StageDesk** 创造模式物品栏页:**StageDesk SD-1 灯光控台**
(`/give @s stagedesk:sd1`)和更大的 **StageDesk SD-X 大型灯光控台**(`/give @s stagedesk:sdx`)。
它们没有合成配方。两台运行同一套软件,SD-X 的面板见 [SD-X](sdx.zh-CN.md)。

| | SD-1 | SD-X |
| --- | --- | --- |
| 宽度 | 台面 6 格,两侧各多一格放显示器伸出的部分(从放置的方块起向右共 8 格) | 台面 8 格,两侧各多一格(共 10 格) |
| 深度 | 2 格,后方再加一排放显示器 | 2 格,后方再加一排放显示面板 |
| 净空 | 3 格 | 3 格 |

把它放在地面上。你放下的方块是占地的左前角(也就是左侧伸出部分的第一格,台面从往里一格开始)。请保持这块占地空出来:破坏任意一部分都会拆除整台控台(连同其中的演出,所以请先保存到文件)。

![放置好的 SD-1](../images/wiki/doc-deck-whole.jpg)

## 3. 操作控台

- **右键点击**任意按键、推子、按钮或屏幕。按住右键会连续触发,适合 `+%` / `-%`。
- 在推子、编码器或电平轮上**滚动鼠标滚轮**即可转动它。
- 准星下方的**读数**会显示控件名称及其数值,例如 `Fader 3: 75%`。
- 在控台或显示器上**按住鼠标中键**可放大视角,松开后恢复。
- 在任何游戏模式下,最远 8 格内都能点击,但不能隔墙操作。

所有控件都列在[控台面板](desk.zh-CN.md)里。

## 4. 选择网络

1. 右键点击掌托右下角的 **DMX network dropdown**(DMX 网络下拉菜单)。
2. 它会列出你有权发送的 Theatrical 网络(公开网络,以及你拥有发送角色的网络)。选一个即可。

之后控台会从服务器把它的 Universe 输出到该网络,即使没有玩家在线也一样。软键 **Univ-** 和
**Univ+**(第 1 页)用来选择控台驱动该网络的哪个 Universe。如果列表是空的,请看[常见问题](faq.zh-CN.md)。

## 5. Patch

1. 按 `Address Patch`(或打开 `Tab 12`)。Patch 显示页打开时,命令行处于 Patch 模式,显示 `Patch Channel:`。
2. 输入 `1` `@` `1` `0` `1` `Enter`,把通道 1 放到 DMX 地址 101。输入 `1` `@` `Enter` 取消它的 Patch(需确认)。
3. 点击某一行的 **Type** 列,可更改该通道的灯具类型。
4. 按 `Live` 离开 Patch。

![按通道显示的 Patch](../images/wiki/doc-patch-chan.jpg)

灯具类型:

| 类型 | DMX 槽位 |
| --- | --- |
| Dimmer | 强度 |
| LED Fresnel, LED Panel (Theatrical) | 强度、R、G、B |
| Moving Light, Moving Wash (Theatrical) | 强度、R、G、B、焦点、pan、tilt |
| Spot 8ch | 强度、pan、tilt、R、G、B、gobo、焦点 |
| Spot 14ch | 强度、pan、tilt、R、G、B、频闪、gobo、gobo 旋转、棱镜、变焦、光圈、边缘、柔光 |
| Wash 9ch | 强度、pan、tilt、R、G、B、频闪、变焦、柔光 |
| RGB 3ch | R、G、B(虚拟强度) |
| Dimmer + RGB 4ch, RGB + Dimmer 4ch | 强度以及 R、G、B |
| Moving Head 5ch | 强度、pan、tilt、焦点、gobo |

库里还有一些真实灯具(ETC、Martin、Robe、Vari-Lite、Chauvet、Clay Paky、Elation 以及通用类型)。点击 Type 列即可查看。

没有强度槽位的灯会获得虚拟强度:它们的颜色会按电平缩放。Patch by Address
(`Format`)会列出每个地址以及上面挂的是什么;参见 [Patch](displays.zh-CN.md#patchtab-12) 和
[命令行](commands.zh-CN.md#patch)里的 Patch 命令。

## 6. 点亮一盏灯

输入 `1` `Thru` `1` `0` `At` `Full` `Enter`。通道 1-10 会在 Live 显示页上升到 100 %,灯也随之亮起。
`Sneak` `Enter` 把它们释放。现在可以跟着[示例演出](example-show.zh-CN.md)继续了。
