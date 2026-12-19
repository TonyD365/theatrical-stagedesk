# 常见问题与故障排除

按你当时在做的事分组,给出最常见问题的简短回答。如果这里没有你的问题,
请看能显示真实情况的页面:[sACN Output Viewer](displays.zh-CN.md#output-viewertab-37)显示实际发送出去的内容,
[Diagnostics](displays.zh-CN.md#diagnosticstab-99)列出网络、Universe 和 Patch 的数量。

## 选择与放置

**该选哪台控台?** 两台运行同一套软件,按空间和风格选就行。**SD-1** 台面宽 6 格(含显示器 8 格),
两排共 40 个实体推子。**SD-X** 台面宽 8 格(含显示面板 10 格)、高三格:十个电动推子翻页可用到全部 40 个,
另有 40 个 target 键和带六个编码器的编码器屏,适合旗舰控制室。在一台上保存的演出可以在另一台上读取。
见 [SD-X](sdx.zh-CN.md)。

**我点不到控台。** 点击距离为 8 格,且不能穿墙。对准控件,直到准星读数显示出它的名称。

**拆控台安全吗?** 破坏任意一部分都会移除整台控台及其演出。请先把演出保存为文件
([Browser](displays.zh-CN.md#browsercia))。在世界里,左键点击控台会显示警告,一秒内再点一次才会拆掉它。

## 输出

**下拉菜单里没有网络。** 你没有任何有发送权限的 Theatrical 网络。请创建一个公开
网络,或获得某个网络的发送角色。

**什么都不亮。** 按下面的清单逐项检查:

1. 检查控台的网络和 Universe(`Univ+` / `Univ-`)。
2. 检查 [Patch](displays.zh-CN.md#patchtab-12):通道是否 Patch 到了灯具的地址?
3. 检查 Grand Master(`GM +`)、Blackout(软键 `B.O.`,第 2 页)和被 park 的通道([Park](displays.zh-CN.md#parktab-20))。
4. 打开 Output Viewer(Tab 37):如果已 Patch 的地址在那里显示有值,说明控台正在发送,问题出在灯具一侧。

**没有调光器的灯不能调光。** 它使用虚拟强度:颜色按电平缩放。请在 Patch 中设置它的灯具类型(例如 RGB 3ch)。

**我离开后演出还会继续吗?** 会。控台运行在服务器上,无论有没有玩家。演出会随控台一起保存,
也保存在演出文件中(Browser > File)。

## 编程

**某个键提示未启用。** `Select`、`Scroll Lock`、`ML Controls`、`Expand` 和空白键会提示 `not in this version yet`;它们没有接任何功能
(网页镜像和 Virtual Keyboard 按真实控台的样子画出它们)。

**我的命令显示 `Error: ...`。** 消息会说明期望什么(例如 `expected @`)。该行已被清空,请重新输入。
`Undo` 会撤回上一条已执行的命令([命令行](commands.zh-CN.md#命令行如何工作))。

**它显示 `Do you mean ...?`** 你输入的词不是按键。请输入它建议的词,或直接点击按键。

**我改了一个 cue,它后面的 cue 也跟着变了。** 这是 tracking。请用
`Q Only` 录制或更新(或在空行上按 `Q Only Track` 切换到 cue-only 模式),或对后面的
cue 使用 `Block`。

**Clear 清不掉我的电平。** `Clear` 从不改动舞台:它只是撤回一个按键。要释放手动值,用 `Sneak Enter`。
被捕获的通道会保留其值(选中它们后再按一次 `Capture`),被 park 的通道会覆盖一切([Park](displays.zh-CN.md#parktab-20))。

## 屏幕

**怎么回到启动时的布局?** 打开 Browser > Home > Layout Options > `Reset This Workspace`
([Home](displays.zh-CN.md#home))。

**网页镜像提示要点击一台控台。** 该页面还没有绑定。见[网页镜像](web.zh-CN.md#绑定控台)。
