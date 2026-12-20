# 显示页面

![A monitor](../images/sd1-monitor.png)

控台后方的支架上有两块触控显示器。1 号显示器在左,2 号显示器在右。用**右键**点击操作,用**鼠标滚轮**滚动列表(距离、按住和缩放见[操作控件](desk.zh-CN.md#操作控件))。两块显示器显示同一条命令行;2 号显示器命令行下方还有 softkey 行。

初始时,1 号显示器显示 Live Table(1 号标签),2 号显示器显示 PSD(2 号标签)。

**快速找到显示页**

| 我想…… | 去这里 |
| --- | --- |
| 看电平、选通道 | [Channels](#channels--live-tabletab-1) |
| 查看并运行 cue | [PSD](#psdtab-2)、[Cues](#cuestab-16) |
| 调颜色、焦点、光束 | [ML Controls](#ml-controlstab-5)、[Color Picker](#color-pickertab-27)、[色纸选择器](#色纸选择器gel-picker) |
| 存储和调用灯光状态 | [Palettes 与 Presets](#palettes-与-presetstabs-22-26)、[Groups](#groupstab-17)、[Direct Selects](#direct-selectstab-4) |
| 画舞台平面 | [Magic Sheet](#magic-sheettab-3与-magic-sheet-listtab-14) |
| 给灯具 Patch | [Patch](#patchtab-12) |
| 保存或打开 Show | [Browser](#browsercia) |
| 摇头灯跟随玩家 | [Focus Points 与 Trackables](#focus-pointstab-43与-trackablestab-44) |
| 整理屏幕 | [标签栏](#标签栏与-displays-浏览器)、[Home](#home)、[Quick Access](#quick-access) |

2 号显示器比 1 号矮(softkey 和编码器占去了空间),所以它的显示页显示的行数更少,文字大小不变。放不下的列表可用滚轮滚动,右边缘会出现滚动条(Cue List 跟随当前 cue;Layout Sheet、Pixel Preview、Custom Direct Select、Output Viewer 和 About 按行滚动)。

## 显示器的组成

从玻璃屏顶部到底部:

| 区域 | 内容 |
| --- | --- |
| **顶栏** | 一个带显示器编号的方框、三个小的布局图标、中间的演出名称 `(show)*`,以及右侧的时钟。时钟显示 Minecraft 的当天时间,0 tick 显示为 6:00。在 Blind 和 Patch 模式下,顶栏变为深蓝色并显示 `BLIND`。 |
| **显示页** | 当前标签页的内容(本页其余部分)。 |
| **标签栏** | 每个打开的标签一个方框,最后是一个 `+`。见[标签栏](#标签栏与-displays-浏览器)。 |
| **命令行** | 一个带外框的方框。以 `LIVE: `、`BLIND: ` 或 `Patch Channel: ` 开头,后面是你正在输入的内容和光标。橙色,在 Blind 和 Patch 下为蓝色。 |
| **消息** | 在命令行右端:上一次操作的结果,会截短到放得下。错误以 `Error` 开头,显示为红色;其他消息为灰色。 |
| **Softkey 行**(仅 2 号显示器) | 六个 softkey 占满整行,位于命令行下方。2 号显示器的标签栏会抬高一行,位于 softkey 行上方。 |

点击顶栏、消息区或空白处不会有任何作用。

### Softkey 行

每个格子显示 softkey 的名称。点击一个格子即按下它;台面上的 `More SK` 键在各页之间切换。开启状态的 softkey 带橙色外框:Patch 显示时的 `Patch`、Highlight 开启时的 `High`,以及 `Blind` 和 `Format`。

| 页 | S1 | S2 | S3 | S4 | S5 | S6 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Patch | High | Home | Select Manual | Univ- | Univ+ |
| 2 | Format | Blind | Live | Stop FX | B.O. | Capture |
| 3 | Odd | Even | Reverse | Offset | Rem Dim | Trace |

各自的作用见 [Softkey 与翻页](desk.zh-CN.md#softkey-与翻页)。

### 标签键盘(Label keyboard)

用电脑键盘输入时不会打开标签键盘:名字直接输在命令行上(见[命令](commands.zh-CN.md))。

输入 `Cue 5` `Label` `Enter` 之后(group 和调色板同样适用),**1 号显示器**会把显示页换成一个键盘:以 `Label` 开头的标题、一个带文字和光标的框,以及五排按键(`Esc`、数字、字母、`Back space`、`Tab`、`Caps`、`Shift`、`Sym`、空格、`Enter`)。点击按键即可;台面上的数字键和 `Enter` 也能用。`Enter` 保留标签,`Esc`(或台面的 `Clear`/`Escape`)取消,标签最多 24 个字符。`Caps` 和 `Shift` 改变大小写;`Shift` 打一个字母后就失效。`Tab` 和 `Sym` 不起作用。结束后,原来的显示页会恢复。

## Quick Access

![Quick Access:Channels 显示页上方弹出的 Magic Sheet](../images/wiki/doc-quick-access.jpg)

Quick Access 让三个弹出页在任一块显示器上一点即开。图标位于显示器左上角、编号旁边。

| 点击 | 在前面的 Tab 上方打开 |
| --- | --- |
| 魔杖图标 | Magic Sheet |
| 光束图标 | ML Controls |
| 相机图标 | Snapshots |
| 再点同一个图标 | 关闭弹出页 |
| 顶栏的 `BLIND` 标签 | 回到 Live |

Setup > Record Defaults 里有 **Auto Playback**(开:存好的 Cue 或子推子立刻播放并释放手动控制;关:手动电平保留,Cue 要手动加载运行)、**Record Effects In Presets**(默认关,同 Eos;旧演出文件保持开)、**Break Nested** 和 **Update Last Ref**(Update 修饰符;关掉就不再应用)、**Intensity Cue Only**(强度的 Update 只改这个 Cue,不跟踪到下一个 Cue;其他参数仍按跟踪模式)。
Setup > Displays 里的 *Pop-up Magic Sheet* 和 *Pop-up Nav Lock* 控制弹出 Magic Sheet 的行为。参见 [Magic Sheet](#magic-sheettab-3与-magic-sheet-listtab-14) 和 [ML Controls](#ml-controlstab-5)。

## 标签栏与 Displays 浏览器

每块显示器最多保留 **6 个打开的标签**。打开第 7 个时,最早的那个会关闭。

| 点击 | 作用 |
| --- | --- |
| 标签 | 把它切到前面(并把它的列表滚回顶部)。 |
| 标签右端的 `x` | 关闭它。一块显示器上没有标签了,就会显示 Displays 浏览器。 |
| 最后一个标签后的 `+` | 在该显示器上打开 **Displays 浏览器**。 |
| Displays 浏览器中的条目 | 在你点击的那块显示器上打开该显示页;如果那里已经打开,则切到前面。浏览器自己的标签会关闭。 |

标签的写法是 `<显示器>.<位置> <标签编号> <名称>`,例如 `1.1 1 Live Table`。当前标签带橙色外框。ML Controls、Virtual Keyboard 和 Faders 没有位置前缀,不是当前标签时用洋红色文字。

在显示页之间切换的按键:

| 按键 | 作用 |
| --- | --- |
| `Displays` | 在 1 号显示器上打开 Displays 浏览器。 |
| `Tab` `n` `Enter` | 在 1 号显示器上打开 *n* 号显示页(`Tab 0 Enter` 打开浏览器)。消息为 `Tab n: <名称>`。 |
| `< Page`, `Page >` | 1 号显示器上的上一个和下一个标签(循环)。 |
| `^`, `Page v` | 把 1 号显示器的列表向上或向下滚动 7 行。 |
| `Live`, `Blind`, `Address Patch`, `About` | 分别打开或切换 1 号标签、Blind 下的 1 号标签、12 号标签和 29 号标签。 |

鼠标滚轮可以滚动准星下的列表,每格 2 行,两块显示器都适用。超过 13 行的列表会显示类似 `1-13 of 120 (scroll)` 的计数。

### Displays 浏览器

浏览器是 0 号标签。它有三列条目,每个条目是一个带小图形(网格、推子、波形、灯泡等)的彩色图标块加上 `<名称> [Tab n]`。左列标题是 `Displays`,右列标题是 `Controls`。

| 左列 | 中列 | `Controls` 列 |
| --- | --- | --- |
| 3D View [38] | Groups [17] | About [29] |
| Beam Palettes [25] | Intensity Palettes [22] | Color Picker [27] |
| Channels (Table) [1] | Macros [18] | Command History [30] |
| Channels In Use [32] | Layout Sheet [3] | Direct Selects [4] |
| Color Palettes [24] | Layout Sheet List [14] | Effect Status [6] |
| Color Paths [33] | Manual [100] | Fader Config [36] |
| Cues [16] | Park [20] | Faders [28] |
| Curves [21] | Patch [12] | Lamp Controls [31] |
| Custom Direct Selects [39] | Pixel Maps [9] | ML Controls [5] |
| Diagnostics [99] | Presets [26] | Pixel Map Preview [10] |
| Effect Channels [8] | PSD [2] | Virtual Keyboard [7] |
| Effects [13] | Output Viewer [37] | Encoder Maps [40] |
| Show Control [11] | | |
| Fader List Display [35] | Snapshots [19] | |
| Focus Palettes [23] | Submasters [15] | |

(没有 34 号标签。)瞄准一个条目会读出 `<名称> [Tab n]`。Displays 浏览器可以用鼠标滚轮滚动,并带有滚动条。

大多数列表显示页一次显示 13 行。点击某一行会做什么取决于显示页;下面各节分别说明。

## Channels / Live Table(Tab 1)

![Channels, tab 1](../images/wiki/doc-tab1.jpg)
![选中一个 Group 的 Live Summary](../images/wiki/doc-cl-select.jpg)
![Live Table(Format)](../images/wiki/doc-tv-table.jpg)
![设置电平后的 Live Summary](../images/wiki/doc-cl-live.jpg)

**打开方式:** 它是 1 号显示器的初始显示页;`Live` 打开它;`Blind` 在 Blind 下打开它;`Tab 1 Enter`。

**多选:** 先按 `Shift`,再点通道:每点一个就把它加进选择,点已选中的则把它移出。按下其他键之前 Shift 一直有效,可以连续点。所有能点通道的显示页都适用(Live 表格及其表格格式、Layout Sheet、Pixel Map)。

**{Preview}(Live / Blind Summary,Table 里没有):** `{Preview}` 软键(Live 最后一页、Blind 第 6 页)把另一个 Cue 的强度显示在每个通道块的实时值下面(左侧蓝色小数字),左上角显示 `Preview Cue n`。命令行此时是 `Preview`;软键 `{Previous}`(当前 Cue 之前的那个)、`{Pending}`、`[Next]` / `[Last]`(预览中 Cue 的上一个 / 下一个;还没选时分别相当于 Pending / Previous)或 `Cue 5 Enter` 来选 Cue。再按 `{Preview}` 或 `Clear` 退出。

**Table 视图(同 Eos Live/Blind Table):** Live 里按 `Format` 在 Summary 和 Table 之间切换(Blind 里依次是 Summary、Table、Spreadsheet)。Table 视图里只有亮度的通道仍是方块;其他灯按灯具类型各成一个表格,按通道顺序穿插:灯具类型名、表头 `Ch | Intens | Focus: Pan Tilt | Color: Red Green Blue | Beam: Zoom Gobo …`,一个通道一行,数值颜色和调色板引用同 Eos,选中的行是金色。点一行或方块选中,滚轮滚动。

**推子状态栏(右屏最下方):** 同 Eos(Element 2),显示推子模式旋钮当前放在台面上的 40 个推子,两行各 20 个,在软键下面。通道模式(Channels 1-40 / 41-80 / 81-120):`Ch n`、通道号和推子电平。推子模式:推子号、Sub 的 Label(`Sub n Label`)、电平(左侧竖条和百分比);普通 Sub 黄框,抑制型 Sub 红框,空推子灰框。SD-1 的推子不是电动的:还没到达其电平的推子(换页之后,或用键盘设了电平之后)会在百分比右侧显示 Eos 的匹配箭头,电平高于推子时**向上**(推上去匹配),低于推子时**向下**(拉下来)。推子到达或越过电平后才接管(见[推子匹配](desk.zh-CN.md#推子匹配非电动推子))。PSD 的 Fader Display 还会在推子帽旁用一条细灰线画出推子本身的位置,并显示同样的箭头。

![推子状态栏:推子 2 和 10 尚未匹配](../images/wiki/doc-fsb-match.jpg)

**显示器上的鼠标操作(同 Eos):** 左键点显示器就是点屏幕,手里拿什么都行,不会拆掉控台;其他地方右键和左键一样。**标签工具菜单**(同 Eos):点标签栏最左边的齿轮,或在标签上右键 / 双击,菜单从标签上方弹出:Close Tab、Replace Tab(Tab 1 Live 和 Tab 2 PSD 不能关,是灰的)、Close All Tabs But This、Close All Tabs、Reset Columns(灰:这里的列宽固定)、Lock Frame(新标签不再开在这块屏,除非在浏览器里选)、Open New Tabs In This Frame、Zoom Out / Zoom In(Live:每行 30、25、20、15 或 10 个方块)。Live 标签的最后一行("Live Summary >")打开 Live / Blind 设置:Suppress Target Status Bar、MC Line Wrap、Suppress Target Labels、Show Reference Labels、Group Channels By 5、High Contrast、100 通道模式(关、5x20、4x25)、Reset to Default、Set Current as Default、Reset to Eos Default。点菜单外关闭。**框架(Frames)。** 标签页工具菜单里有 `Frames: ...`,每按一次依次切换 1 Frame、2 Columns、2 Rows、4 Frames、3 Columns、1 + 2 Frames、9 Frames、16 Frames。每个框架有自己的标签页和当前页:显示器的标签栏显示焦点框架(金色边框)的标签,点另一个框架就把焦点给它。新框架显示 Displays 浏览器。每个框架按框架的实际大小排布自己的标签页(同 Eos):列表和 Sheet 能放几行就显示几行,文字保持正常大小,窄框架放不下的部分在框架边缘截断。每个框架里都能点击(点另一个框架会把焦点给它)。**Lock Frame** 属于焦点框架(保持它的标签页);**Open New Tabs In This Frame** 让按键和命令打开的显示页都进那个框架,即使焦点在另一个框架。合并框架时它们的标签页并入第一个框架。框架随演出保存。一个显示器最多 16 个框架。菜单项 `Frames: ...` 依次切换 1 Frame、2 Columns、2 Rows、4 Frames、3 Columns、1 + 2 Frames、9 Frames 和 16 Frames;`Split Frame: Columns / Rows` 把焦点框架对半分,`Merge Frame` 把它和与它共用整条边的邻框合并(两边的标签页都保留),`Left / Right / Top / Bottom Edge In / Out` 把焦点框架的一条边移动屏幕的二十分之一(这条边上的所有框架一起动)。之后布局显示为"own"并随演出保存。**Shift + 右键**显示器进入屏幕模式:视角移到两块屏幕正前方,鼠标解锁,左右键和滚轮直接操作屏幕;按 **Esc** 退出。要拆控台,左键点台面(按键、推子):第一下会弹出提示,1 秒内再点一下才拆除。

**Blind(同 Eos):** 按 `Blind` 打开选中的 Cue(没有就用当前 Cue)作为 Blind 目标;顶栏和命令行变蓝,任何操作都不影响舞台。`Cue 3 Enter`、`CP 4 Enter`(任何调色板或 Preset)、`Sub 2 Enter` 打开别的目标;空命令行按 `Next` / `Last` 在同类目标之间切换。电平、`At + n`、`At Enter`(删除数据)、调色板引用、ML Controls 和编码器都只改目标。数值按目标显示颜色(Cue:move 蓝 / 绿,沿用洋红,Block 白)。Blind 里按 `Format` 多一个表格视图:每个 Cue 一行,通道横排。`Data` 锁定显示调色板引用背后的数值("Data Latched")。选中通道后按 `About` 在右屏打开 About Channel(类型、地址、电平、来源、每个参数)。Live 方块还会显示 `R`(手动值盖过 Cue 的调色板引用)、`I`(被抑制型 Sub 压住)、`s`(被已推起的 Exclusive Sub 屏蔽)、`c`(颜色路径:手动红色 / 在 Cue 里蓝色)、`t` / `A` / `M`(独立时间、Assert、Mark),正在渐变的数值颜色变浅。

**Group List(Tab 17):** 打开后命令行变成蓝色的 `BLIND: Group n`,同 Eos。`Group 4` Enter 选中(或新建)组 4,再输入 `7 1 Thru 8 2` Enter 就把这些通道放进去(按输入顺序)。`+ 39` Enter 加到末尾,`- 39` Enter 移除,`11 {Insert Before} 7` Enter 把 11 移到 7 前面(`{Insert After}` 移到后面),`7 Delete` Enter 删除 7,`{Reorder}`、`{Reverse}`、`{Random}` Enter 重新排序,`Label` 命名。`Format` 切换按存储顺序/按编号显示。点一行即选中该组。

**Summary 布局(同 Eos Live Summary):** 每行 20 个图块,五个一组;鼠标滚轮可以滚动全部 512 个通道(或 Flexi 显示的那些),标题行显示计数(`1-120 of 512`)。图块顶部灰条是通道编号(已配接为亮色,未配接为暗色;选中的通道带**金色外框**),中间黑条是亮度(`FL` 表示满,来自调色板时显示 `IP 1`);不止亮度的灯具还有 Focus、Color、Beam 三行:同类参数一致时显示数值,不一致时显示 `+`,来自调色板时显示 `FP 2`、`CP 3`、`BP 1`。只有亮度的通道那一行图块较矮。数值颜色同 Eos:红=手动,蓝=比上一个 Cue 升高,绿=降低,洋红=沿用(Tracking),黄=来自推子,灰=默认。`P` 表示 park,黄色 `C` 表示 capture,通道编号不连续时中间有一条竖线。顶行显示 `Tracking`,有手动数据时再显示红色 `Manual Channels`;右上角显示视图和 Flexi 状态(如 `Live Summary Manual`)。图块下方的 target status bar 照 Eos 显示当前 Cue:Cue | Int Up、Int Down、Focus、Color、Beam | Dur | M B A P Mv R | Fw/Hg、Link、Loop、Curve、Rate | Label | FX。

图块里的电平是输出值,100 时显示 `Full`,通道不亮时不显示。**数字的颜色说明它的来源:**

| 颜色 | 含义 |
| --- | --- |
| 红 | programmer 里的手动值。 |
| 黄 | 某个子推子高于通道自身的电平。 |
| 洋红 | 从更早的 cue 追踪而来(当前 cue 没有设置该通道)。 |
| 绿 | 比上一个 cue 里的低。 |
| 蓝 | 由当前 cue 设置(没有当前 cue 时也用蓝色)。 |

图块上方,左侧:`Tracking` 或 `Cue Only`;Blind 中间:`BLIND: Cue 1/2`;Highlight 开启时右侧:`Highlight`。

图块下方是 **cue 条**:`List n` 和一行 16 个列标题(Cue、Int Up、Int Down、Focus、Color、Beam、Dur、M B A P、Fw/Hg、Link、Loop、Curve、Rate、Label、FX、Execute)。对于当前 cue,它会填入 cue 编号、上升和下降时间、延迟(在 `Dur` 下)、`M`、follow 或 hang(`F2.0` / `H2.0`)以及速率(`%`)。其余各列为空。

**电子表格布局:** 按 `Format`(按键或 softkey)之后,标题变为 `Live: Channels (Spreadsheet)`(Blind 下为 `Blind:`)。共 512 行,列为 Chan、Int、Pan、Tilt、Red、Grn、Blue、Focus、Gobo、Type。在 Blind 中,Int 显示的是 blind cue 的追踪电平,而不是输出值。

**点击:**

| 位置 | 作用 |
| --- | --- |
| 图块(`grid`) | 选中该通道:它会替换命令行上单纯的选区,或被加入正在输入的命令(`@ 50`、`Record` 等)。图块立即出现外框。 |
| 按住右键在图块间移动 | 选择一个范围:命令行变为 `Chan a Thru b`。 |
| 电子表格的一行(`drow`) | 清空命令行并选中该通道。 |

**Blind** 会把本页切换为下一个 cue 的内容,而不改变舞台;在 Blind 中 `1 @ 50 Enter` 会编辑那个 cue(`Blind: Cue 1/2 1 ch @ 50`)。`Live` 则回到舞台。

**相关:** `Format`、`Blind`、`Live`、`High`、`Park`、`Capture`;见[命令](commands.zh-CN.md)。

## PSD(Tab 2)

![PSD, tab 2](../images/wiki/doc-tab2.jpg)
![Split PSD:状态面板在较短的列表上方](../images/wiki/doc-psd-split.jpg)
![Fader Display 格式](../images/wiki/doc-psd-faders.jpg)

**打开方式:** 它是 2 号显示器的初始显示页;`Tab 2 Enter`。

**Alert 列(Cue Alerts):** 在 Ext Links 列之后。显示该 Cue 学到的 Alert 时间;手动 `Go` 到这个 Cue 之后,它倒数到下一次预期的 `Go`(白色,不足 5 秒变金色,到 0 变绿色);`Learn Alert Time` 开启时用红色正数计时。用 `Cue n Alert Time t` 设置,或用 `Learn` `{Learn Alert Time}` 学习:同一列表两次手动 `Go` 之间的时间,存进先运行的那个 Cue。follow / hang 不算手动 `Go`,有 follow / hang 的 Cue 没有 Alert。

![像 Eos 一样的 Expanded Cue List](../images/wiki/doc-psd-eos.jpg)

**布局:** *Playback Status Display*,采用 Eos 的 *Expanded Cue List* 格式:主播放上的 cue 列表,显示放得下的行数,并跟随当前 cue。顶部:`Cue List n`,中间是 `Tracking` 或 `Cue Only`,右侧是 master 类型(`Proportional`)。第二行表头是分组标题:flag 列上方是 `LTP`(或 `HTP`,即列表的模式),Fw/Hg 到 Rate 上方是 `Analog TX/RX  OSC TX/RX`。列按 Eos 的顺序:Cue | Int Up、Int Down | Focus、Color、Beam | Dur | M、B、A、P、M/V、R | Fw/Hg、Link、Loop、Curve、Rate | Label | Scene | FX | Ext Links(Ext Links:Execute 宏 / cue / 快照、效果覆盖、Show Control 时间)。Notes 在 Ext Links 之后,超出右边缘(Eos 默认也隐藏)。表体是一组深色圆角面板,列之间有竖线。

- **Cue:** 白色大号数字;`>` 表示该 cue 由前一个 cue 的 follow 或 hang 触发。
- **Int Up、Int Down:** 圆角框。上升和下降时间相同时,一个框横跨两列,只写一个值;不同时每列一个框。`+`:有通道独立时间;`Man`:由 master 推子执行;`TD`:Time Disable。延迟以小字显示在框上方。
- **Focus、Color、Beam:** 只有该类别在此 cue 中有自己的时间时才显示数值(否则为空)。
- **Dur:** cue 的总时间(开启 PSD Time Countdown 时,运行中显示倒计时)。
- **M:** `M` mark(`m` 为 AutoMark)。**B:** `B` 整个 cue 的 block,`b` 通道 block,`I` intensity block,带下划线的 `b` 表示控台自动加的 AutoBlock。**A:** `A` 整个 cue 的 assert,`a` 通道 assert,`*` AllFade。**P:** preheat。**M/V:** `L` live move,`D` dark move,`+` 两者都有。**R:** release(这里始终为空:StageDesk 是直接删除被 release 的数据,而不是遮盖)。
- **Fw/Hg:** `F` follow 或 `H` hang 时间。**Link、Loop、Curve、Rate:** cue 上设置的值。

颜色:**当前 cue** 的编号在黄色圆角块里,整行是较亮的底色(渐变时为红色);被选中的 cue 有金色边框;`pending` 标出下一个 cue。没有 cue 时显示 `No cues. Record Cue 1 Enter`。

底部是 **Master 条**,与 Eos 一样:`Master:`、`List n:`、黄色的 master 电平(`100%`),右侧是播放条:黄色的当前 cue 和旁边的下一个 cue。

**格式。** PSD 在焦点时按 `Format` 依次切换三种格式:*Expanded Cue List*(上面的列表)、*Split PSD*(上方状态面板加较短的列表)和 *Fader Display*(状态面板加本页推子,用 `<` `>` 翻页)。点状态面板,或用 Setup > Displays: PSD Time Countdown,会让运行中 cue 的 Dur 单元格变成倒计时(`-x.x`)。

Quick Access:见 [Quick Access](#quick-access)。

**点击:** 点某个 cue 行会把 `Cue n` 写入命令行(除非 `Cue` 已经在末尾,否则会先加上它)。

**相关:** `Go`、`Stop/Back`、`Record Cue n`、`Cue n Time`、Show Control(11 号标签)。

## Magic Sheet(Tab 3)与 Magic Sheet List(Tab 14)

![Layout Sheet, tab 3](../images/wiki/doc-tab3.jpg)
![带对象的 Magic Sheet](../images/wiki/doc-magic-sheet.jpg)
![显示器 2 上的 Magic Sheet](../images/wiki/doc-m2-sheet.jpg)

**多张 Sheet(K1)。** 控台最多保存 99 张 Magic Sheet。`Magic Sheet n Enter` 在当前显示器打开第 n 张(新的从空白开始,第 1 张放着全部通道);`Magic Sheet n Label` + `Enter` 给它命名(标题显示名字);`Delete Magic Sheet n Enter Enter` 删除(最后一张只清空)。Magic Sheet List(Tab 14)列出各张的标签和对象数,点一行即打开那张。舞台图按张保存:通道、对象及其外观。

**布局:** 顶部一行 `Stage`,下面是格子(每行 15 个,隔行错开半格,一次 8 行,滚轮滚动)。通道是按输出着色的灯;选中时黄色外框。点标题切换编辑模式(标题变金色,格子角有点)。

**对象(K2)。** 编辑模式下在命令行输入目标再点格子:`Group 5`、`CP 3`、`IP`/`FP`/`BP n`、`Preset 2`、`Macro 1`、`Cue 4`、`Sub 2`、`Effect 1`、`Snapshot 2`、`Magic Sheet 3`、`Fader 4`(该推子的 Bump 按钮)、`Pixel Map 1`(打开 Pixel Preview)、`Button <键>`(任意控台按键,如 `Button Home`)、`Softkey 1`-`6`(当前页第 n 个软键)和 `Command`(点格子,用键盘输入按键的词,再 Enter;`@` 即 At)。`Label` 加格子是文字。在 Live 中点对象等于按它的键(Group 选中、Palette 应用、Snapshot 召回、Magic Sheet 按钮打开那张、Command 键入其词)。编辑模式点对象拿起,再点空格子移动;`Delete` 加格子删除。拿起的对象可用 `Obj Size w / h`(横竖 1 到 6 格;它盖住的每一格都算点它,放不下的尺寸会被拒绝)、`Obj Shape`(0 矩形、1 标签、2 内缩)、`Obj Font`(1 小、2 中、3 大)和 `Obj Color`(0 为该类对象本色,1-8 红、橙、黄、绿、青、蓝、洋红、白)。

**编辑器(K3)。** `Quick Layout Enter` 把所有 Group、Palette、Preset、Macro、Snapshot 和有内容的 Sub 依序放进空格子;`Quick Target Group 1 Thru 5` 再点一格,会从该格起横排这些目标。对象始终落在格子网格上(吸附常开);滚轮平移。标签工具菜单里的 Zoom 可以缩放格子(超出视野的列用箭头平移)。

**布局工具(第 5b 批)。** 编辑模式有第四页软键:`Line`(三格长的线;宽大于高时横着画,高大于宽时竖着画)和 `Box`(空框,两格乘两格)画在其他对象后面,所以目标可以放在框里或线上;点它的任一格即可拿起,`Obj Size` 和 `Obj Color` 可以改它,Live 里点它没有反应。`Array 4 Enter` 把拿起的对象向右复制 4 份,`Array 4 / 3 Enter` 做 4 列 3 行的网格,间隔为对象大小(放不下的副本略过)。`Align 1 Enter` 把拿起的对象移到 Sheet 上第一个对象所在的行,`Align 2` 移到它所在的列。通道对象、文字、大小、形状、字体、颜色照旧,全部随演出保存。**自由位置、编组、背景。** `Obj Position 3 . 5 / 2 . 2 Enter`(第 5 页)把拿起的对象或选中的通道放到 Sheet 的任意位置:x 向右、y 向下,单位为格,从左上角算起,精度 0.1;单独按 `Obj Position` 放回最近的格子,点一个格子也会放回网格。`Obj Group 2 Enter` 把拿起的对象放进对象组 2:同一组的对象一起移动(用 `Obj Position` 或点格子都一样);`Obj Group 0` 取出。`Background Enter` 列出 `config/stagedesk/magicsheets` 里的 `.png` 图片(游戏文件夹,服务器和玩家电脑上都要有);`Background 2 Enter` 把第二张画在当前 Sheet 的对象后面(按 Sheet 宽度缩放,以真实贴图按原分辨率和真彩色绘制);`Background 0` 去掉。Sheet 随演出保存图片的名字。

![编辑模式下的 Magic Sheet](../images/wiki/doc-ms-edit.jpg)

**打开方式:** Magic Sheet List(Tab 14);`Tab 3 Enter`。

## Direct Selects(Tab 4)

![Direct Selects, tab 4](../images/wiki/doc-tab4.jpg)
![Direct Selects:金色按钮表示对当前选择生效](../images/wiki/doc-ds-gold.jpg)

**布局:** 三个并排的 bank,每个是一列按钮。每个 bank 的第一行是一个带方括号的标题,如 `[Groups]`。默认三个 bank 分别显示 Groups、Color Palettes 和 Presets。没用到的位置为空白。

**点击:**

| 位置 | 作用 |
| --- | --- |
| bank 的标题 | 循环切换这个 bank 显示的内容:Groups、Color Palettes、Presets、Intensity Palettes、Focus Palettes、Beam Palettes、Channels、Macros、Effects、Submasters、Snapshots、Magic Sheets、Custom。 |
| 按钮 | 输入并执行该项的命令:`Group n Enter` 选中编组,调色板用 `CP n Enter` 调用,另有 `Chan n Enter`、`Macro n Enter` 或 `Effect n Enter`。Submasters 按钮会选中该子推子的通道(与推子的 Select 相同)。Snapshots 按钮召回该 Snapshot,Magic Sheets 按钮打开该 Sheet。**Custom** 按钮执行放在上面的命令:在命令行输入目标,按 `Record` 再点按钮(`Group 5 Record` 后点按钮),可放 Group、Palette、Sub、Macro、Snapshot、Magic Sheet、Cue、Effect;最后一个按钮后面总跟着一个空按钮。`Record` 加 Palette、Group 或 Snapshot 按钮即录制到它。命令行以 `+`、`-`、`Thru` 或 `At` 结尾时点 Group 按钮,会不带 Enter 加到行上,方便继续输入(`Group 1 +` 点 `Group 2`,再 `Enter`)。 |

按钮按编号顺序排列。列表可用鼠标滚轮滚动(Channels bank 显示 130 个)。

## 遮片、动画轮与棱镜旋转

和 Eos 一样,四片遮片(A 在上,B、C、D 顺时针)各有 **Thrust**(推进光束多少,Home 0 = 退出)和 **Angle**(Home 50 = 摆正),**Frame Rot** 转动整个遮片组件(Home 50)。它们和 Strobe 一起在 Shutter 分类里。**Prism Rot**、**Animation**、**Anim Rot** 在 Image 分类里(Home 0)。它们和其他参数一样可以 Record、Update、Home、Sneak,并存入 Beam 调色板和 Preset。

- **编码器翻页:** 编码器有四个。选中的灯在某分类里参数更多时,再按一次该分类键翻到下一页;键上会显示 `1/3` 之类。
- **遮片控制:** 选中带遮片的灯,按分类行里的 **Shutter**。ML Controls 会打开,显示光束和四片遮片的图。点图内部,最近的那片会推到该深度。点遮片字母的左边或右边(`<  A  >`;B、D 是遮片旁边距的两半)把那片转 5 %。**Thrust Home** 四片全部退出,**Angle Home** 四片全部摆正,**A>D** 把四个 Thrust 放在一页编码器上、四个 Angle 放在下一页。
- **选择性存储:** **Shutter** 软键(在 Intensity、Focus、Color、Beam 那一页)把 Record 限制在 Shutter 分类。
- 灯怎么执行这些值取决于灯具:每片有两个推入通道的灯,由 Thrust 和 Angle 换算(见[灯具配置文件](fixture-profiles.zh-CN.md))。Eos 的 Pair AC / BD / All、Inverse、Exceed Limits 按钮 StageDesk 还没有。

## ML Controls(Tab 5)

![ML Controls, tab 5](../images/wiki/doc-tab5.jpg)
![选中一盏 Spot 时的 ML Controls](../images/wiki/doc-ml-spot.jpg)
![ML Controls:展开 Form](../images/wiki/doc-ml-spot-form.jpg)

**打开方式:** 从浏览器或 `Tab 5 Enter` 打开。它是"弹出式"标签(洋红色,没有编号前缀)。布局照 Eos 的 ML Controls 页。

**布局:** 标题显示第一个被选中的通道及其灯具类型。左边一列是**分类键** `Intens`、`Focus`、`Color`、`Form`、`Image`、`Shutter`(选中的灯没有该分类时变灰),再下面是 `Home`(⌂)和 `AllNPs`。右边每个分类是一块,分两行排开:

- **表头列**:分类名、该分类的 Home(⌂)和附加键:Focus 有 `Invert Pan`、`Invert Tilt`、`Center`;Color 有 `Open White` 和 `Gel`(打开 Color Picker);
- **工具**:Focus 是 Pan/Tilt 网格(每台选中的灯一个十字,第一台为橙色;下面是 ⌂ 和 `Flip`),Color 是取色器(横向色相、纵向饱和度),Image 是 Gobo 选择(open 和 gobo 1-7);
- 每个参数一根**推子条**:名称、数值(手动值为红色)、⌂、`Max`、推子、`Min`。

| 分类 | 参数 |
| --- | --- |
| Intensity | Intensity |
| Focus | Pan, Tilt |
| Color | Red, Green, Blue |
| Form | Zoom, Iris, Edge, Frost |
| Image | Gobo, Gobo Rot, Prism |
| Shutter | Thrust A、Angle A、Thrust B、Angle B、Thrust C、Angle C、Thrust D、Angle D、Frame Rot、Strobe |

在 Shift + 右键的屏幕视图中,Pan/Tilt 网格和推子条都可以拖动(见[操作控件](desk.zh-CN.md#操作控件))。

和 Eos 一样,*Focus* 指 pan 和 tilt;光束大小叫 *Zoom*。有亮度的灯都有 **Strobe**,有 Zoom 的灯都有 **Iris**:灯本身没有这个 DMX 通道时(Theatrical 的灯),控台自己做:Strobe 让亮度闪(每秒 1-10 次),Iris 把 Zoom 收窄。灯库里的 **Spot 14ch** 和 **Wash 9ch** 把所有参数都从 DMX 发出去。

**Theatrical: Extra Lights:** 灯库里有 Extra Lights 各灯的配置,按模组自己的模式分开(例如 *Mac Vip* 的 `7ch - Standard` 和 `10ch - Extended`)。请选模式与灯上所设一致的配置,并按 Patch 显示的占用通道数来 Patch。详见[灯具配置文件](fixture-profiles.zh-CN.md)。

**点击:**

| 位置 | 作用 |
| --- | --- |
| 分类键 | 从该分类开始显示(放不下时),并把它设为编码器页。 |
| 左列的 ⌂ | 选中通道的所有参数归位,亮度归零。 |
| `AllNPs` | 不管选了什么,显示所有分类和参数。 |
| 表头里的 ⌂ | 该分类归位(Intensity 归零)。 |
| 推子条 | ⌂ 归位值,`Max` 100,`Min` 0,推子上点哪就是哪个值。 |
| Pan/Tilt 网格 | 横向 pan,纵向 tilt。 |
| 取色器 | 横向色相,纵向饱和度(满亮度)。 |
| Gobo | 选中它。 |


## Effect Status(Tab 6)

![Effect Status, tab 6](../images/wiki/doc-tab6.jpg)

**标题:** `Effect Status (tap to stop)`。**列:** Effect、Type、Source、Chans、Rate、Size、Shape、Running(秒)。每个正在运行的效果一行。

**点击:** 点某一行会停止该效果的这次运行(`Effect n stopped`)。`Stop FX`(第 2 页 softkey)会停止所有效果。

## Virtual Keyboard(Tab 7)

![Virtual Keyboard, tab 7](../images/wiki/doc-tab7.jpg)

**布局:** 按 Eos 的虚拟键盘原样复制,整体按比例缩放以适应显示器(两个显示器都放得下)。左边是主推子一对(A 和 B,带百分比和 `CL 1` 框),下方有加载、停止、Go 按钮;`Release`、`Load`、`Assert`、`Spread`、`Off`、`Filter`、`Freeze`、`Timing Disable`;然后是 Eos 面板的各个键块(`Snapshot`、`Fader`、`Macro`、`Delete`、`Path`、`Effect`、`Part`、`Cue`、`Record`、各种 Palette、`Preset`、`Sub`、`Group`、`Shift`、`Delay`、`Time`;softkey `Hold`、`Execute`、`Manual`、`Properties`、`Query`;带 `Thru`、`+`、`-`、`Clear` 的数字区;`Label Note`、`Offset`、`Mark`、`Sneak`、`Rem Dim`、`+%`、`-%`、`Home`、`Out`、`Trace`、`Full`、`Level`、`QOnly Track`、`At` 和双宽的 `Enter`;`More SK`、`Park`、`Capture`、`Select Last/Manual/Active`、`Last`、`Next`;`Live`、`Blind`、`Stage`、`Displays`、`System`、`Undo`、`Scroll Lock`、`Escape`、翻页键、`Tab`、`Flexi`、`Time`、`Format`、`Expand`、`Data`)。每个键显示名称,右下角有小号快捷键。空白键保持空白,和真实键盘一样。它是弹出式标签(洋红色)。右下角的 `Keyboard Shortcuts` 只是标签。

**点击:** 相当于在台面上按下那个键。停止框发送 `Stop/Back`,播放框发送 `Go`;拖动主推子可设置电平。StageDesk 尚未实现的键(例如 `Fader`、`Stage`、`System`、`Load`、`Spread`、`Off`、`Filter`、`Freeze`)会提示 "not in this version yet"。

## Effect Channels(Tab 8)

![Effect Channels, tab 8](../images/wiki/doc-tab8.jpg)

**标题:** `Effect Channels (tap to stop the effect on that channel)`。每个正在运行效果的通道占一行,列为 `Chan`、`Effect`、`Type`、`Param` 和 `Now`(该通道的实时电平)。

**点击:** 某一行只停止该通道上的这个效果(`Effect n stopped on channel c`),效果在其他通道上继续运行。

## Pixel Maps(Tab 9)与 Pixel Map Preview(Tab 10)

![Pixel Maps, tab 9](../images/wiki/doc-tab9.jpg)
![Pixel Map Preview, tab 10](../images/wiki/doc-tab10.jpg)

**Pixel Maps** 是一个列表,列为 `#`、`Map`、`Channels`、`Size`,只有一行:`1  Desk map  1-512  15 x 35`。点击这一行会在同一块显示器上打开预览。

**编辑:** 点标题栏打开编辑模式(`[EDIT: select, tap a cell]`)。编辑模式下先选中一个通道,再点一个格子把它移过去;原来在那格的通道会互换位置。再点标题结束编辑。Layout Sheet(3 号标签)用同样的方式编辑。位置随控台保存。

**Pixel Map Preview**(`Pixel Map Preview: Map 1`)把每个通道显示成一个彩色格子(共 512 个,每行 15 个,一屏 8 行,鼠标滚轮滚动),每格是该通道的实时颜色(RGB 灯具)或白色,再乘以电平。**点击**一个格子选中该通道(`grid`;按住并移动可选范围)。

## Show Control(Tab 11)

![Show Control, tab 11](../images/wiki/doc-tab11.jpg)

**标题:** `Show Control: real time clock (tap to change the trigger time)`。**列:** Cue、Trigger、Label;当前列表的每个 cue 一行。

**点击:** 点某一行会让该 cue 的触发时间依次切换:`-`(关)、`06:00 (morning)`、`12:00 (noon)`、`18:00 (dusk)`、`19:00 (night)`、`00:00 (midnight)`、`05:00 (dawn)`,再回到关。时间是 Minecraft 的当天时间(0 tick 是 6:00)。当天时间越过某个触发点时,那个 cue 就会执行(`Show control: Go Cue 1/2`)。设置的时间也会显示在 PSD 的 Timecode 列。

## Patch(Tab 12)

![Patch, tab 12](../images/wiki/doc-tab12.jpg)
![按通道的 Patch](../images/wiki/doc-patch-chan.jpg)
![按地址的 Patch(Format)](../images/wiki/doc-patch-addr.jpg)

**打开方式:** `Address Patch` 键(切换)、softkey `Patch`、`Tab 12 Enter`,或浏览器。只要 Patch 显示页在任一块显示器上显示,控台就处于**补丁模式**:顶栏和命令行变为蓝色,命令行显示 `Patch Channel:`,输入命令即进行补丁。模式改变时命令行会被清空,并提示 `Patch: Chan n @ address Enter`。`Live` 会退出补丁模式并关闭该显示页。

**布局:** `Patch`,列为 `Chan`、`Address`、`Type (tap)`、`Label`、`Output`、`Attributes` 和 `Text`(512 行)。Address 的写法是 `universe/起始-结束`,如 `1/101-104`,未补丁时为 `-`。Output 是当前发出的 DMX 值(地址与别的通道重叠时前面带 `!`)。Attributes 放预热(Preheat)设置。**Text 1-10(P19):** 每个通道有十个自由文本栏(机架、回路、归属等):`Chan 5 Text 3 Enter`(软键 `Text`,Patch 的第 3 页)打开键盘输入第 3 栏,Enter 保存,空文本即清除。第一个有内容的栏显示在 Patch 列表的 `Text` 列(其他栏也有内容时写作 `3: Rack A +1`);每个地址的输出值是按地址排列的 Patch(`Format`)里的 `Output` 列。本版本没有 Interface 列。

**命令:** `1 @ 101 Enter` 设置通道 1 的地址(1-512);对一个范围,会依次给出连续地址(`1 Thru 4 @ 101 Enter` 得到 101-104);`@ Out Enter` 取消补丁。`Univ-` 和 `Univ+` 选择 universe。

**点击:**

| 位置 | 作用 |
| --- | --- |
| Type 列(`drow`,约 x 10-22) | 在显示器上打开**灯具类型选择框**:列出灯具库里的每种灯具(Dimmer、LED Fresnel、LED Panel、Moving Light、Moving Wash、Spot 8ch、RGB 3ch 等)和通道数,当前类型高亮。点一项即设置(消息为 `Chan n: <类型>`;类型与相邻通道重叠时不会改动它们的地址,只在消息里提示重叠了几个通道;重叠的地址在 Output 列前带 `!`),点 `Close` 或框外则不改动。列表较长时右侧有滚动条(点滑块上方或下方翻页,也可用滚轮)。按地址排列的 Patch 里点某个 part 的地址,选的是该 part 的类型。命令行的 `Chan n Type m Enter` 照旧可用。 |
| 一行的其他位置 | 选中该通道并把它加入命令行。 |

参见[快速上手](getting-started.zh-CN.md#5-patch)。

## Effects(Tab 13)

![Effects, tab 13](../images/wiki/doc-tab13.jpg)

**标题:** `Effects (tap a field to change it)`。**列:** `#`、`Type`、`Pattern`、`Param`、`Size`、`Cycle`、`Steps`。预设了六个效果:

| # | Type | Pattern | Param | Size | Cycle | Steps |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Relative | Sine | Intensity | 50 % | 2.0 s | 4 |
| 2 | Relative | Circle | Pan | 30 % | 4.0 s | 4 |
| 3 | Step | - | Intensity | 100 % | 2.0 s | 4 |
| 4 | Absolute | - | Color | 100 % | 3.0 s | 3 |
| 5 | Relative | Ramp | Intensity | 100 % | 1.0 s | 4 |
| 6 | Relative | Square | Intensity | 100 % | 0.2 s | 4 |

Pattern 列只对 *Relative* 效果显示,其他显示为 `-`。

**点击**想要修改的字段:

| 列 | 点击的作用 |
| --- | --- |
| `#` | 把 `Effect n` 加入命令行(之后 `Enter` 会在选区上运行它)。 |
| `Type` | Step、Absolute、Relative:*Step*(通道轮流达到全亮)、*Absolute*(某个参数依次经过设定的值)、*Relative*(在通道自身的值上叠加一个波形,并在各通道间错开)。 |
| `Pattern` | Sine、Ramp、Square、Circle。 |
| `Param` | Intensity、Pan、Tilt、Red、Green、Blue、Focus、Gobo、Color(R/G/B 一起步进)。 |
| `Size` | 加 25 %(100 % 后回到 25 %)。 |
| `Cycle` | 周期时间翻倍(0.5、1、2、4、8 秒),然后回到 0.5 秒。 |
| `Steps` | 2 到 8,然后回到 2。 |

**相关:** `Effect n Enter` 运行,`Effect n Out Enter` 停止,`Stop FX`,Effect Status(6 号标签)。

### 效果编辑器(F3、F4、F5、F7、F12)

没有选通道时按 `Effect n Enter` 打开第 n 号效果的编辑器(不存在就新建);`{Done}` 退出。软键变成编辑器的软键。`Type k` 设类型:1 Step、2 Absolute、3 Relative、4 Linear、5 Focus、6 Color。Linear、Focus、Color 是 Relative 的几种形式(Focus 让 Pan 和 Tilt 沿图形运动;Color 在颜色里走一圈)。

**Step 图表(F3)。** 每个步骤一行:`Step n` 选行(图表有 3 行时 `Step 4` 新增;`Step 2 {Insert Before}` 插入,`Step 2 Delete` 删除)。字段写在同一行里:`Step 2 Chan 1 Thru 3 Param 0 Step Time 2 In Time 0.5 Dwell 1 Decay 0.5 On State 100 Off State 0 Enter`。`Chan` 是通道在效果中的位置(1 是效果的第一个通道;不写 `Chan` 就是全部)。Step Time 是到下一步的时间,In 是淡入,Dwell 是保持多久(0 = 到步骤时间结束),Decay 是淡出到 Off 状态。通道在第一个提到它的步骤开始之前停在那一步的 Off 状态。图表循环播放;列表里的 Size(Scale)缩放幅度。Param:0 Intensity、1 Pan、2 Tilt、3-5 红绿蓝、6 Zoom、7 Gobo、8 Color。点图表里的格子可以在常用值之间切换。

**Absolute 图表(F4)。** 同样的行:每行在它的 Time(In Time 键)里把参数推到它的 Level(先等 Dwell),然后保持到下一行;最后一行接着回到第一行。Level 可以是数字、变量或 Palette(`Step 2 Level CP 3`):取该 Palette 里通道的值。

**变量与背景值(F12)。** 每个效果十个变量(`Variable 3 At 70`,或点 Var 行)。On、Off、Level 可以是数字、`Variable 3`,或相对于通道没有效果时的值(背景值):什么都不写 = 背景值,`+ 20`、`- 20`、`/ 2`(`On State + 20` = 背景值加 20)。

**图形(F5)。** Relative 效果有一个 32 点的图形(-100 到 100),在编辑器里画出来。用这些工具修改后变成 Custom 图案:`Form n`(0 正弦、1 上升斜波、2 方波、3 三角波、4 下降斜波)、`Scale %`、`Size %`(峰值)、`Gamma g`、`Rotate %`、`Smooth n`、`Mirror`、`Subdivide n`、`Draw p At v`(第 p 点)。Focus 效果的图形是 Pan,Tilt 晚四分之一周期;Figure 8 是 Circle 旁边内置的另一条路径。

**属性(F7)。** 点 Attributes 逐个切换。*Continuous Run* 让效果超过 Duration 后继续运行,并在 Cue 列表里没有提到它的 Cue 之间继续运行(只有 Stop FX 能停);*Repeat on Go* 每次播放运行它的 Cue 时从头再开始(否则保持运行);*Random Rate* 给每个通道各自的速度。*Build* 让某一步的通道保持在 On 状态直到这一周期重新开始(图表里:该步的通道在步时间之后仍亮着);*Break Mode* 像一个光点滚过静态背景:通道不互相等待,一个淡出时下一个淡入(图表里忽略 Dwell);*Bounce Channels* 通道顺序一次正向、一次反向交替运行;*Forward* 按编程方向运行(它会关掉 Reverse,Reverse 也会关掉它)。

**Cue、Sub、Preset 里的效果(F13)。** 录制效果的对象保存的是效果设置的*副本*(类型、波形、大小、周期、图表、变量),所以之后在效果列表里编辑该效果,不会改变以前录制的 Cue、Sub 或 Preset;由它们启动的效果运行的是这份副本(并随它一起保存)。Sub 或 Preset 的 `Copy To` / `Move To` 会带上它的效果(各自有独立的列表);`Delete Preset` 会清掉它们。**延迟与 Part:** `Effect 3 Delay 2 Enter` 手动给运行中的效果加延迟(不给时间则去掉),随下一次 Record 录入;`Cue 5 Effect 3 Delay 1.5` 与 `Sub 2 Effect 3 Delay 1` 修改已录制内容里的延迟(其他列表用 `Cue 2 / 5 Effect 3 Delay 1`);`Cue 5 Effect 3 Part 2` 把效果放进 Cue 的某个 Part(该 Part 必须存在;`Part 0` 取出),Part 里的效果还要等该 Part 的延迟。延迟结束前 Effect Status 的 Running 列显示 `delay n s`。

## Magic Sheet List(Tab 14)

见 Magic Sheet(Tab 3):列表有 `#`、`Label`、`Objects`、`Open` 四列,点一行即打开那张 Sheet。

## Submasters(Tab 15)

![Submasters, tab 15](../images/wiki/doc-tab15.jpg)

**列:** `Sub`、`Label`、`Level`、`Mode`、`Chans`(它包含的通道数)、`Button`、`Up`、`Dwell`、`Down`(bump 时间)、`Pri`(优先级)、`HTP`(HTP 或 LTP)、`Ex`(Exclusive);共 999 行。点 `Pri` 改优先级,点 `HTP` 在 HTP 和 LTP 之间切换,点 `Ex` 开关 Exclusive。

**Label:** 和 Eos 一样,`Sub 3 Label` `Enter`,在键盘显示页上输入名字,再 `Enter`。名字显示在这里、Fader List、Direct Selects,以及 Faders 显示页的推子上方。

**点击:** **Mode** 列(约 x 14-22)切换 Additive / Inhibitive(`Sub n: Inhibitive`);一行的其他位置选中该子推子(与推子的 Select 相同:选中其通道,命令行里出现 `Sub n`)。瞄准列表会看到 `List (scroll to move)`。

**999 个 Sub(S6):** 最多 999 个 Sub(Sub List 可滚动)。任何内容都能放到任何推子上:`Sub 500` 再按某个推子的 Load 键,就把第 500 号 Sub 放到该推子上(保留它自己的电平、标签和设置);Shift + Load 让推子回到它自己的 Sub。推子上放 Palette 见 Palettes。

**按钮选项(S3):** 点 `Button` 列依次切换 Sub 按钮的功能:Bump、Solo、Off、Assert(Sub 的参数重新接管)、Grp Sel(选中 Sub 的通道)、Freeze(冻结 Sub 的效果,再按继续)、Release(推子归 0、Bump 关)、FX On/Off(手动启停 Sub 的效果)、Mark NPs(把 Sub 的参数放到亮度为 0 的通道上),Macro 触发 Sub 的宏。

**Copy To(S8):** `Sub 1 Copy To Sub 2 {Attrs Only}` 复制类型、优先级、HTP/LTP、Exclusive、按钮和时间,不复制内容和标签;`{Labels Only}` 只复制标签。

## Cues(Tab 16)

![Cues, tab 16](../images/wiki/doc-tab16.jpg)

**标题:** `Cue List Index: List n (k lists)`。**列:** `Cue`(写作 `列表/编号`)、`Up`、`Down`、`Delay`、`Fw/Hg`(`F` 或 `H` 加时间)、`M`、`Moves`(有数值的通道数)、`Label`;每个 cue 一行。

**点击:** 点某一行会把 `Cue n` 加入命令行(除非 `Cue` 已在末尾,否则会先加上它),例如接着输入 `Cue 3 Time 5`,或按 `Enter` 跳转到该 cue。

## Groups(Tab 17)

![Groups, tab 17](../images/wiki/doc-tab17.jpg)
![Group List 里的新 Group](../images/wiki/doc-gl-new.jpg)
![填入通道后的 Group](../images/wiki/doc-gl-filled.jpg)

**列:** `Group`(编号及其标签)、`Chans`(数量)和 `Channels`(按顺序的列表)。

**点击:** 点某一行会执行 `Group n Enter`,选中该编组的通道。

**子编组(G2)。** 括号(软键 `(` 和 `)`,在 Group List 软键最后一页和 Live 的最后一页)构成子编组:`1 + ( 2 Thru 4 ) + 5 Record Group 3 Enter` 把通道 2-4 作为一个元素记录进编组。Group List 写作 `1, (2 3 4), 5`。对该编组启动的效果(`Group 3 Enter`、`Effect 1 Enter`)把每个元素当作一个通道来处理步进、分组、级联和图表行:子编组的三个通道一起动。Copy To / Move To 会带上子编组。本版本没有:Next / Last、Reverse、Reorder 不按元素步进。

**图标(G6)。** `Group 3 Icon 5 Enter`(软键 `Icon`,1-12 对应 `* + # o ^ v < > = ~ x !`,0 取消)在该编组的 Direct Select 按钮(`Group 3 [^]`)和 Group List 的编号后面加一个小符号。

## Macros(Tab 18)

![Macros, tab 18](../images/wiki/doc-tab18.jpg)

**标题:** `Macros (Learn Macro n Enter ... Learn; tap to run)`。**列:** `#`(录制期间带 `(learning)`)和 `Keys`(录下的按键,以名称显示)。

**点击:** 点某一行播放该宏(`Macro n Enter`)。**相关:** `Macro` 和 `Learn` 键。

## Snapshots(Tab 19)

![Snapshots, tab 19](../images/wiki/doc-tab19.jpg)

**列:** `#`、`Monitor 1`、`Monitor 2`(每个快照保存的标签名称)。第一行 `+  New snapshot (records the current layout)` 是一个按钮。

**点击:** `+` 行会把两块显示器当前的标签记录为下一个快照(`Snapshot n recorded`);其他行会恢复该标签布局(`Snapshot n`)。

### Snapshot 的元素(N1、N3)

一个 Snapshot 最多含四种元素:**Monitors**(两块显示器的标签页)、**Faders**(推子页和推子上载入的内容)、**Encoders**(编码轮页)和 **Direct Selects**(三个 bank 显示的内容)。`Record Snapshot n Enter` 记录 Monitors;在命令里加元素软键(`Record Snapshot 2 {Faders} {Encoders} {Direct Selects} Enter`)就一并记录。调用 Snapshot 只恢复它包含的元素。

列表里每种元素一列(含有时显示 Yes)。`Snapshot n {Faders} Enter` 把该 Snapshot 的某个元素关掉,或再打开(记录台上当前的状态);点 Faders、Encoders、Direct Selects 或 Monitors 的格子效果相同。Label 列显示 Snapshot 的标签。

## Park(Tab 20)

![Park, tab 20](../images/wiki/doc-tab20.jpg)
![被 Park 的通道和地址](../images/wiki/doc-park-eos.jpg)

**标题:** `Park (tap to unpark)`。**列:** `Chan`、`Parked at`;每个被 park 的通道一行。被 park 的通道在 Live Table 里也会显示红色的 `P`。

**点击:** 点某一行会取消该通道的 park(`Chan n unparked`)。
**相关:** `1 Park Enter` 按当前输出 park,`1 @ 50 Park Enter` park 在 50,重复一次则取消。被 park 的电平会覆盖一切。

## Curves(Tab 21)

![Curves, tab 21](../images/wiki/doc-tab21.jpg)

**标题:** `Curves (tap to apply to the selected channels)`。**列:** `#`、`Curve`、`Shape`、`Chans`(使用它的通道数)。七条曲线是 Linear、Square、Inverse Square、Preheat 10%、Slow Top、Switch at 50% 和 User。`Shape` 是一行 ASCII 字符,表示输出随电平如何上升。

**点击:** 点某一行会把该曲线应用到选中的通道(`Curve Square: 5 ch`)。每台控台有自己的 User 曲线。在 **User** 行上,Shape 列显示五个数字,即曲线在输入 0、25、50、75 和 100 % 处的值;点其中一个(x 约 18-38)可把该点提高 10(超过 100 后回到 0)。

### 演出自己的曲线(C1、C2)

七条内置曲线在列表里编号 901 到 907,其后是演出自己的曲线(编号 1 到 899)。`Curve n Enter` 新建 n 号曲线(新建时是五个点的直线)并打开曲线编辑器;软键变成 `{Draw}`、`{Form}`、`{Points}`、`{Stepped}`、`{Interpolated}` 和 `{Done}`:

| 命令 | 作用 |
| --- | --- |
| `Draw p At v Enter` | 把第 p 点(1 到点数)设为 v 百分比。 |
| `Form n Enter` | 填充曲线:0 线性、1 平方、2 反平方、3 S 形、4 50% 处切换。 |
| `Points n Enter` | 把曲线重采样为 n 个点(2 到 100)。 |
| `{Stepped}` / `{Interpolated}` | 每个点保持到下一个点,或点与点之间连直线。 |

点一行的点会加 10(100 回到 0)。在列表里,选了通道时点演出曲线就给它们这条曲线;没选通道则打开编辑器。`Curve n Copy To Curve m Enter`、`Curve n Move To Curve m Enter` 和 `Delete Curve n Enter Enter` 与其他目标一样(被删的曲线,用到它的通道和 Cue 回到 Linear)。曲线随演出保存。

任何输入曲线编号的地方都可以用演出曲线或内置曲线(901 到 907):`Cue 5 Curve 3 Enter`(Cue 的曲线,C2),Patch 里 `Chan 1 Curve 905 Enter`(通道的亮度曲线)。Cue 列表的 Curve 列显示编号。

## Palettes 与 Presets(Tabs 22-26)

![Intensity Palettes, tab 22](../images/wiki/doc-tab22.jpg)
![Focus Palettes, tab 23](../images/wiki/doc-tab23.jpg)
![Color Palettes, tab 24](../images/wiki/doc-tab24.jpg)
![Beam Palettes, tab 25](../images/wiki/doc-tab25.jpg)
![Presets, tab 26](../images/wiki/doc-tab26.jpg)

| Tab | 显示页 | 命令词 |
| --- | --- | --- |
| 22 | Intensity Palettes | `Int Palette`(`IP`) |
| 23 | Focus Palettes | `Focus Palette`(`FP`) |
| 24 | Color Palettes | `Color Palette`(`CP`) |
| 25 | Beam Palettes | `Beam Palette`(`BP`) |
| 26 | Presets | `Preset` |

**列:** `#`、`Chans`(有数值的通道数)、`Values`(它的标签,然后是第一个通道的数值,如 `Ch1: I100 R50`,还有更多时带 `...`)。强度、聚焦、颜色和光束调色板只存储各自的参数;Preset 存储全部参数。调用的数值会保留对调色板的引用,所以之后修改调色板,会改变所有用到它的 cue。

**点击:** 点某一行会把调色板的词和编号加入命令行。如果已选中通道且命令行原本为空,它还会按下 `Enter`,立即把调色板应用到选区。否则会等着你加上 `@` 或 `Record`。

**选择性录制(T2):** 类别软键和参数键写在 `Record` 前面时,对 Palette 和 Preset 同样有效:`1 Thru 4 {Focus} Record Preset 3` 只存 Pan 和 Tilt(设了 Null 的参数不存)。`Record Preset 5 {All NPs}` 存所选通道的全部非亮度参数,不管有没有改过。`Record Only Preset Next` 取下一个空号。

**Update 选项(T5):** 命令行上有 `Update` 时,软键第 2 页有 `{Break Nested}`。`Update Preset 2 {Break Nested}` 把当前值写进 Preset,并断开它与嵌套 Palette 的关联;`Update Preset 2 {Last Ref}`(或 Setup > Record Defaults > Update Mode 设为 Last Ref)把每个值写回它最后一次调用的 Palette;`{Make Absolute}` 留下不带引用的普通值。

**By Type Palette 在 Blind 里(T6):** 领头通道的数据显示蓝色,通道自己的独立数据白色,跟随者(用领头通道数据的通道)洋红色并显示领头通道的值。

**By Type Palette(T6):** 同一灯型的"领头通道"是第一个有数据的通道。命令行上有该 Palette(或它是 Blind 目标)时,软键第 2 页有 `{Discrete}`(`1 Thru 3 CP 3 Discrete`,或 `CP 3 Discrete` 作用于所选通道:这些通道得到领头通道数据的独立副本)、`{Cleanup}`(删除与领头通道相同的独立数据,作用于所给通道,没给就是全部)和 `{Offset}`。

**放到推子上(T9):** 命令行上写 `CP 3`(或 `IP`、`FP`、`BP`、`Preset`),再按某个推子的 Load 键。Palette 就以一个独立 Sub 的形式放到该推子上(用最后一个空 Sub 号,标签 "CP 3"),并跟随 Palette:录制或 Update 该 Palette 时推子内容同步更新。Shift + Load 取下。

**临时推子列表(T9)。** 先按 `Load`,再按一个*空*推子(没有加载内容、Sub 里没有数据)的按钮:命令行会提示下一步。在 Direct Selects 上点 Preset / Palette(只是添加,不会调用),或直接输入,再按 `Enter`:该推子得到一个 Cue 列表,每个条目一个 Cue,按选择顺序排列,像别的回放推子一样用 Go / Stop-Back 播放(时间:推子的 / 默认 Cue 时间)。`Escape` 取消。也可以用命令:`Fader 10 Preset 1 Preset 2 CP 3 Enter`。该列表随演出保存(Cue 列表号 9001 + 推子号,在 Cue List Index 里可见),在 Fader List / Fader Configuration 里显示为条目("Color Palette 2, Preset 1");卸下推子(Shift + Load)会删除它。

## Color Picker(Tab 27)

![Color Picker, tab 27](../images/wiki/doc-tab27.jpg)
![Color Picker 的各种视图(xy、u'v'、HS、HSB、RGB、CMY)](../images/wiki/doc-color-spaces.jpg)

**布局,从左到右:**

1. **CIE 1931 xy 色度图:** 有颜色的区域是可见色域(光谱轨迹以内),之外变暗。一个细灰色十字线标出第一个被选中的、支持颜色的通道的颜色;如果没有选中通道,则标出最后一次拾取的颜色。
2. **亮度条**(竖直的灰色渐变,带橙色标记,顶端有一个白色样本)。其下是三个小标签 `2020`、`709` 和 `ProP`,用于色域轮廓。
3. 一列**工具按钮**(洋红色):`Brightest`、`Sort Hue`、`Similar`、`^`(Cone)、`Show`。其下是十个灰色的**色纸库按钮**:`3 Lumen`、`5 Prism Classic`、`6 Prism Super`、`7 Prism E Color`、`4 Prism Other`、`2 Chroma Color`、`1 Apex Gel`、`8 Poly Color`、`9 Lumen CL` 和 `Standard Colors`。
4. **色纸样本**,每行四个,各带名称并填充其颜色(最多 36 个)。
5. 左下方的三个**字段** `Brightness`、`x` 和 `y`,各带一个条和当前值。

**点击:**

| 位置 | 作用 |
| --- | --- |
| 色度图(`cpick`) | 把选中的颜色通道设为该色度,并按亮度缩放。如果没有选中彩色灯具,消息为 `Colour picked - select a colour light ... to apply it`。 |
| 亮度条(`cbright`) | 设置 0-100 的亮度并重新应用颜色。 |
| 色域标签(`cgamut`) | 在色度图上画出该色域的三角形(白色点);再点一次隐藏。 |
| `Brightest` | 亮度回到 100。 |
| `Sort Hue`, `Similar` | 按色相,或按与当前颜色的接近程度对样本排序。再点一次取消。 |
| `^`(Cone) | 只保留与当前颜色接近的样本。再点一次显示全部。 |
| `Show` | 用演出自己的颜色调色板(`CP 1`……)作为样本,代替色纸库。再点一次隐藏。 |
| 色纸库按钮(`clib`) | 显示它的 24 个色纸。再点一次隐藏。 |
| 样本(`cgel`) | 应用该颜色(`Gel <名称>`)。 |
| 字段(`cfield`) | 根据你点在条上的位置设置 Brightness、x 或 y。 |

## Faders(Tab 28)

![Faders, tab 28](../images/wiki/doc-tab28.jpg)

**布局:** 弹出式标签,有两排各二十个推子条,与台面一致:后排在上。右侧标题写着 `Page 1 (faders 1-40)` 或 `Page 2 (faders 41-80)`,即推子选择旋钮所在的页(在通道档位上是第 1 页)。每个推子条是一道竖槽,带橙色推子帽、它的电平和标签 `S<n>`。被 bump 的子推子画在 100 处。

**点击或按住拖动:** 相当于对应的台面推子(它跟随旋钮的档位,所以在通道档位上移动的是通道推子)。在推子条上滚动滚轮:每格 5 %。

## About(Tab 29)

![About, tab 29](../images/wiki/doc-tab29.jpg)
![带各分区的 About Channel](../images/wiki/doc-about-ch.jpg)
![About Channel:Usage 与 Link](../images/wiki/doc-about-sections.jpg)
![某个 Palette 的 About](../images/wiki/doc-about-target.jpg)

五行:`StageDesk SD-1 lighting console`、`Channels: 512    Faders: 40 x 2 pages`、`Output: universe n on DMX network "name"`、`Cues: n    Groups: n`、`Grand Master: n%`(以及 `(Blackout)`)。`About` 键会打开它,再按一次关闭它。没有可点击的东西。

## Command History(Tab 30)

![Command History, tab 30](../images/wiki/doc-tab30.jpg)
![Undo 之后的 Command History,带 Redo 行](../images/wiki/doc-history-redo.jpg)

**列:** `#`、`Command`;最近 40 条已执行的命令行,最新的在最上面,每条标有 `LIVE:` 或 `PATCH:`。
**点击:** 点某一行会把那一行显示在消息区(不会再次执行它)。

## Lamp Controls(Tab 31)

![Lamp Controls, tab 31](../images/wiki/doc-tab31.jpg)

**标题:** `Lamp Controls (selected fixtures)`。四行:`Home`(每个参数归位)、`Center`(pan 和 tilt 到 50)、`Open White`(全白、开放 gobo)、`Flip`(pan 转半圈、tilt 镜像)。
**点击:** 点某一行把它应用到选中的通道,与 ML Controls 相同。

## Channels In Use(Tab 32)

![Channels In Use, tab 32](../images/wiki/doc-tab32.jpg)

**列:** `Chan`、`Level`、`Type`;每个输出大于 0 的通道。**点击:** 点某一行选中该通道。

## Color Paths(Tab 33)

![Color Paths, tab 33](../images/wiki/doc-tab33.jpg)

**标题:** `Color Paths (tap to use: Cue n Path p)`。两行:`0  Linear (straight through RGB)` 和 `1  Hue (around the colour circle)`。**点击:** 把 `Path 0`、`Path 1` 或 `Path 2` 加入命令行。**Fade 预览(CP2)。** 每个路径行都画出它的渐变:从第一个所选通道现在的颜色到手动设定的颜色(没有时是红到蓝)。点路径行选中它(同时把 `Path n` 放到命令行);`Scrub` 行上点击进度条任意位置移动标记,`Replay` 从头播放。列出内置路径 0-7 和用户路径(7 以上)。

第 `2` 行 `User: via R G B` 是可编辑的路径:渐变会在中途经过这个颜色。先在 Color Picker 上选好颜色,再点该行右侧的 `[Set from picker]`(x 30 以右)保存(`Path 2 via 0 100 0`)。用法:`Cue n Path 2 Enter`。该颜色随控台保存。

**Cue 里按通道设置(CP2)。** `1 Thru 4 Cue 5 Path 2 Enter` 让通道 1 到 4 在 Cue 5 里用 2 号颜色路径,优先于 Cue 自己的 `Cue 5 Path n`;`Path 0` 取消。随 Cue 保存。手动:`1 Thru 4 Path 2 Enter`(或选好通道后点一个路径再按 Enter)给这些通道设路径;下一次 Record / Update 把它写进 Cue。Live 里通道在路径只是手动设定时显示**红色** `c`,在正在播放的 Cue 里有路径时显示**蓝色** `c`。

## Fader List Display(Tab 35)与 Fader Config(Tab 36)

![Fader List Display, tab 35](../images/wiki/doc-tab35.jpg)
![Fader Config, tab 36](../images/wiki/doc-tab36.jpg)

两者显示同一张 80 个子推子的表,只是标题不同(`Fader List`、`Fader Config (tap Mode to change)`)。**列:** `Fader`、`Level`、`Mode (tap)`(Additive 或 Inhibitive)、`Chans`、`Bank`(`Page 1` 或 `Page 2`)、`Bump (tap)`(Flash、Solo 或 Off)。

**指定通道:** 点 **Chans** 列(x 约 22-29)把当前选中的通道指定给该推子,每个通道取当前电平(电平为零的取满),替换推子原有内容(`Fader n: k ch assigned`)。

**点击:**

| 位置 | 作用 |
| --- | --- |
| Mode 列 | 切换 Additive / Inhibitive。 |
| Bump 列(x 36 及右侧) | 循环切换 Flash、Solo、Off。 |
| 一行的其他位置 | 选中该子推子的通道。 |

## Output Viewer(Tab 37)

![Output Viewer, tab 37](../images/wiki/doc-tab37.jpg)
![带侧栏的 sACN Output Viewer](../images/wiki/doc-output-eos.jpg)

**标题:** `Output Viewer: Universe n`。全部 512 个 DMX 通道的网格,每行 32 个。大于 0 的通道在深蓝色格子里显示其值;为 0 的通道显示为一个点,只是每行中每第八个通道会显示它的地址编号。没有可点击的东西。

## Augment3d(Tab 38)

![Augment3d, tab 38](../images/wiki/doc-a3d.jpg)

**标题:** `Augment3d`。在显示器上画出灯架的 3D 视图,摄像机绕舞台旋转。灯具在世界中的位置(取自接入控台 universe 的 Minecraft 方块,相对控台)就是它们的位置,除非在 Patch Augment3d(见下)里手动设了位置。每个灯具是一个以输出颜色点亮的方块,标有通道号;一条虚线光束从它指向地面,落点处有小标记。地面是点阵(每两格一点),控台是灰色长条;玩家是带名字的橙色方块,Focus Point 是绿色十字。没有灯具时显示 `No fixtures on this universe`。

| 控件 | 作用 |
| --- | --- |
| `<` `>` | 摄像机向左 / 向右绕行(15 度) |
| `^` `v` | 更向下看 / 放平(10 度) |
| `+` `-` | 放大 / 缩小 |
| `Reset` | 回到初始视角 |
| 点灯具 | 选中其通道(再点一次取消) |
| 点或拖地面 | 选中的摇头灯转向那个位置(在 programmer 里设置 pan 和 tilt) |

开着 **Staging Mode** 时,瞄准是暂存而不是实时:暂存的光束显示为橙色,地面标记显示将落在哪里,`Copy To Enter` 照常提交。够不到该位置的灯(pan 或 tilt 范围先到头)保持原位。在地面按住即可拖动。

这里没有的和原因:真正 Augment3d 的场景模型、MVR / GDTF 导入、联动和视图模式需要 3D 引擎,这里以 Minecraft 世界为场景。Orientation 是完整的:瞄准时把地面上的点经灯具的 Yaw、Pitch(正值为前端向下)和 Roll 换算成 pan 和 tilt,3D 画面里倾斜的灯具沿它的上轴画一条蓝色短线,光束也按同样的角度画。

**Patch Augment3d。** 在 Patch 标签页右上角的按钮(`Augment3d` / `Patch`)切换到 Augment3d 子页:每个通道有 `X`、`Y`、`Z`(相对控台的方块数,`*` 表示手动设置)和 `Yaw`、`Pitch`、`Roll`(度)。用命令行编辑:`5 Position 2 / 6 / Minus 3 Enter`(多个通道:`1 Thru 8 Position ...`)、`5 Orientation 90 / 0 / 0 Enter`;单独的 `Position` 或 `Orientation` 回到世界里的值。位置随演出保存。

## Focus Points(Tab 43)与 Trackables(Tab 44)

![Focus Points](../images/wiki/doc-tab43.jpg)
![Trackables](../images/wiki/doc-tab44.jpg)

摇头灯可以跟随玩家。参照 Eos 的 Focus Point 和追踪器输入(RTTrP、BlackTrax):这里的追踪器就是玩家。

**Trackables(Tab 44)。** 每个和灯控台一起进过世界的玩家都是一个 trackable,按第一次见到的顺序编号。列:`#`、`Player`、`Distance`(离灯控台多少格,离线显示 `-`)、`Position`、`Online`。列表随演出保存,玩家保留自己的编号。已有当前 Focus Point 时,点一个玩家就把它链接到他。

**Focus Points(Tab 43)。** Focus Point 是摇头灯看向的一个地点:**Fixed**(固定在 x / y / z),或 **Track**(跟随一个 trackable,在脚上方某个高度,默认 1.2 格,约胸口)。列:`#`(带 `<` 的是命令行正在用的)、`Label`、`Mode`、`Target`、`Height`、`Lights`(现在有多少个通道在跟随它)。点一行会把 `Focus Point n` 放到命令行。

| 命令 | 作用 |
| --- | --- |
| `Focus Point 1 Enter` | 新建 Focus Point 1(固定在 0 / 0 / 0)或设为当前;已选了通道且这个点已存在时,让它们看向它。 |
| `Focus Point 1 Track 2 Enter` | 链接到 2 号 trackable。`Focus Point 1 Track Enter` 变回固定点。 |
| `Focus Point 1 Height 1 . 6 Enter` | 在玩家脚上方的高度。 |
| `Focus Point 2 Fixed 1 0 / 6 5 / Minus 3 Enter` | 固定在 x 10、y 65(光束目标的高度)、z -3。 |
| `Record Focus Point 3 Enter` | 在操作者(最后一个用灯控台的玩家)站的地方记一个固定点,高度为胸口附近。 |
| `1 Thru 4 Focus Point 1 Enter` | 通道 1 到 4 看向 Focus Point 1。它们会一直跟随(玩家走动、点本身变化),直到被别的东西停止。 |
| `Delete Focus Point 3 Enter` | 删除(立即删除,不需要第二次 Enter)。 |

跟随的存储方式和效果一样:录进 Cue,Go 时开始;后面没有它的 Cue 会像对其他效果一样停止它;`Stop FX` 和 `Chan n Effect Enter` 也能停止。跟随用的是隐藏的 9001 到 9999 号效果,不会出现在效果列表里。

每个 tick 的 Pan 和 Tilt 是这样算的:从灯具方块的位置(灯控台根据通道上 Patch 的 Theatrical 方块找到,即它悬挂的位置)指向目标。**Pan 0 度是灯具方块朝向的方向,从上往下看顺时针为正;Tilt 0 度为水平,正值向下看。** 单位是灯具类型的度数,所以灯具库里的 Pan、Tilt 范围同样适用(Moving Light 类型:Pan -270 到 270,Tilt -135 到 135)。目标超出范围,或玩家已离开,灯就停在最后指向的位置。只有带 Pan 和 Tilt 的灯具才会被驱动,其他灯具忽略 Focus Point。

注意:这些零点是灯控台的约定。这一点只在灯控台自己的测试里验证过,没有对照放置的 Theatrical 摇头灯自己的零点;如果那盏灯的零点不同,请反馈。

## Custom Direct Selects(Tab 39)

![Custom Direct Selects, tab 39](../images/wiki/doc-tab39.jpg)

把通道做成按钮 `Ch n`,每行十个,共 12 行。被选中的按钮带黄色外框,通道亮着时填充蓝色。**点击:** 选中该通道。

## Encoder Maps(Tab 40)

![Encoder Maps, tab 40](../images/wiki/doc-tab40.jpg)

一张参考表,列为 `Page` 和 `Encoders`:Intensity:Intensity;Focus:Pan、Tilt;Color:Red、Green、Blue;Shutter:A 到 D 的 Thrust 与 Angle、Frame Rot、Strobe;Image:Gobo、Gobo Rot、Prism、Prism Rot、Animation、Anim Rot;Form:Zoom、Iris、Edge、Frost。它与 ML Controls 使用的映射相同。没有可点击的东西。

## Browser(CIA)



和 Eos 一样,Browser 不是带编号的 Tab:它盖在显示器 2 的 Central Information Area 上。用 `Displays` > `Browser`(softkey `Browser`)或 `Displays` 键打开;再按 `Displays` 或打开任何 Tab 就关闭。显示列表顶部的四个按钮是 **Home**(Eos 的 Workspace Layout Menu):**Displays / Controls**(显示页列表)、**Layout Options**(`Close All Tabs In This Workspace`、`Reset This Workspace`、`Reset ALL Monitors & Workspaces`,以及 `Monitor Mapping`:交换两块显示器)、**Monitor Snapshots**(记录一块显示器的 Tab,以后放回)和 **Workspaces**(四组保存的 Tab;没用过的工作区是启动时的布局)。**Record Target Lists** 打开 Groups、Palettes、Presets、Subs、Macros、Snapshots、Effects、Curves 和 Magic Sheet 列表(蓝色表头)。**File** 即 Eos 的 Browser > File。Show 保存在整个世界的 **Show File Archive** 里,世界里每台控台都能打开、合并、保存同样的 Show。每次保存都新增一个带日期时间的版本;有多个版本的 Show 显示为**粗体**(最新版本),点它的箭头展开旧版本。

### Home

Home 是 Browser 里显示页列表上方的四个按钮(Eos 的 Workspace Layout Menu)。点一个按钮,下方就切换成对应的部分。

| 按钮 | 内容 |
| --- | --- |
| **Display and Control Icons** | 显示页和控件的列表(上面的表)。 |
| **Layout Options** | `Close All Tabs In This Workspace`、`Reset This Workspace`、`Reset ALL Monitors & Workspaces`、`Monitor Mapping: Swap Monitors`。 |
| **Single Monitor Snapshots** | `Record Snapshot Of Monitor 1` 以及你记录的快照:一块显示器的 Tab,以后可以放回。 |
| **Workspaces** | 四组保存的 Tab。从未用过的 Workspace 以启动时的布局开始。 |

![Home:Layout Options](../images/wiki/doc-home-layout.jpg)
![Home:Single Monitor Snapshots](../images/wiki/doc-home-snaps.jpg)
![Home:Workspaces](../images/wiki/doc-home-workspaces.jpg)

**怎样保存和打开 Show。**

1. 按 `Displays` 键或 `Browser` softkey:Browser 会盖在显示器 2 的 CIA 上。
2. 展开 `File`,再点 `Save`(或 `Save As...`,输入名字,`Enter`)。
3. 以后要载入:点 `Open` > `Show File Archive` > 那个 Show。在下一屏选择要带入的部分(点一个部分就是不要它),然后 `OK`。

![Browser > File > Open](../images/wiki/doc-file-browser.jpg)
![Open:选择 Show 的哪些部分](../images/wiki/doc-file-parts.jpg)
![Browser > Clear 删除前会确认](../images/wiki/doc-clear-confirm.jpg)
![Browser > Setup](../images/wiki/doc-setup.jpg)

- **Save**(`Save (Show File Archive\名字)`):保存当前 Show 的新版本。任何时候按 `Shift` + `Update` 也是保存。还没保存过的新 Show 会先要求输入名字。
- **Save As...**:在标签键盘上输入名字,按 `Enter`。
- **Open > Show File Archive > Show**(或它的旧版本):如果当前 Show 有未保存的修改,先弹出保存提示(`Save`、`Save As`、`Continue w/o Saving`、`Cancel`),然后是部分打开界面:默认全部选中(Cues、Groups、Palettes、Presets、Subs、Effects、Macros、Snapshots、Curves、Patch),点一下取消某部分,`Reset`、`Deselect All`、`OK`、`Cancel`。没选的部分会被清空,同 Eos。
- **Merge > Show File Archive > Show**:同样的界面,默认全部不选;只把选中的部分合并进来,其他保持不变。
- **Advanced(H1)与合并选项(H3)。** 两个界面在各部分下面都有 `Start`、`End` 和 `Lists`:点一个,在键盘显示上输入数字,`Enter`(留空即不限)。Start / End 限定要取的目标(Cue 用 cue 编号;Group、Palette、Preset、Sub、Effect、Macro、Snapshot 用各自编号;Patch 用通道号),`Lists`(`1 3 5-7`)限定要取的 Cue 列表。部分打开时,没选的内容照样清空。Merge 界面另有两个开关:`Merge Channels` 把传入 cue 的动作并进这里同编号的 cue(而不是替换它);`Merge Patch` 只取文件里已补丁的通道(而不是它的整个补丁)。
- **New**:先保存提示,然后 `Do you really want to create a new show?` `OK` / `Cancel`。
- **删除**:在 Open 下选中一个 Show(或版本),按 `Delete`,再按 `Enter`。

每块屏幕顶部显示当前 Show 的名字,有未保存修改时带 `*`。

## Diagnostics(Tab 99)

![Diagnostics, tab 99](../images/wiki/doc-tab99.jpg)

一个两列的列表:`DMX network`、`Universe`、`Fixtures on the universe`、`Channels patched`(`n of 512`)、`Cue lists / cues`、`Effects running` 和 `Grand Master`。没有可点击的东西。

## Manual(Tab 100)

![Manual, tab 100](../images/wiki/doc-tab100.jpg)

一份可滚动的速查表,列为 `Command` 和 `Does`,约二十行,如 `1 Thru 10 @ Full Enter`、`Record Cue 5 Time 3 / 5` 和 `Tab 27 Enter`。没有可点击的东西。完整列表见[命令](commands.zh-CN.md)。


## 分区、独奏模式和 Cue List Index

![带分区和属性的 Cue List Index](../images/wiki/doc-cue-partition.jpg)

`Cue 2 / {Partition} 1 Enter` 把 Cue 列表 2 放进分区 1；选中通道后 `Record Partition 1` 定义分区，`Delete Partition 1` 删除。属于分区的列表只录制、播放分区内的通道。`Cue 2 / {Solo Mode} Enter` 切换列表的独奏；Go To Cue Out 不影响独奏列表。Cue List Index 上半部分是列表，下半部分是所选列表的 Cue；Move 列显示 L（现场）、D（暗场）或 +（两者）。

## 色纸选择器（Gel Picker）

![色纸选择器](../images/wiki/doc-gel-picker.jpg)

**怎样选色纸。**

1. 选中带颜色的通道,例如 `Chan 101 Enter`。
2. 打开 ML Controls(`Tab 5 Enter`),到 Color 点 `Gel`;或在 Color Picker(`Tab 27 Enter`)里点 `Gels`。
3. 点一个色纸库按钮(Roscolux、E-Colour+、Roscolene、Cinegel、Lee、GAM、Apollo),用 `Find`(编号或名称)缩小范围,点一个色块。`Match` 选择 Brightest、Spectral 或 Hybrid。

ML Controls 的 `Gel`（或颜色选择器里的 `Gels`）打开色纸窗口：Rosco（Roscolux、E-Colour+、Roscolene、Cinegel）、Lee、GAM、Apollo。Find 按编号或名称筛选，Match 选 Brightest、Spectral 或 Hybrid。色纸数据来自公开数据集（eosti/color-filter-sds），目录不完整，色块是显示颜色而不是光谱数据。用色纸设色的通道显示 `G`，颜色改变后消失。颜色选择器的 `Tint` 和 `Spectrum`（Hold Color Point，需四个或更多颜色参数）在颜色空间按钮里。

## 更多行为细节(按主题)

容易忽略的细节,按涉及的对象分组。页码(p.)指 Eos 手册 v3.3.10。

### 显示页与窗口

**Eos 审计 2 补充(第 5 批)。** Command History 只列出改变了东西的命令;`Undo` 把撤销的命令变灰,`{Redo}` 一行可以重做。点 Live Summary 的 Intensity 表头,摘要折叠成只剩亮度。sACN Output Viewer 有侧栏(通用域箭头和输入框、Follow Command Line、About、地址、来源),Patch 的 Output 格显示全部地址值。About Channel 有分区(Current Value、Background、Moves、Usage、Patch、Fixture Notes、Lamp Controls)、Link 和字号按钮;编码轮有 Home / Min / Max / Mode 按钮。ML Controls 的块可以折叠,滚轮滚动类别。Color Picker 有 xy、u'v'、HS、HSB、RGB、CMY 视图,灰膜匹配模式(Brightest、Spectral、Hybrid)和 Sort No.。快照可只记录一块显示器或两块。显示设置新增 Preserve Blind、Blind Next/Last target、Pop-up Nav Lock、Pop-up Magic Sheet;Cue List Index 新增 Partition、List Solo、List Properties、List Edit。

### Color Picker 与工具

**Eos 核对(第 6 批)。** Color Picker 里按在色图外沿一点点的位置会贴到边上;选了色域三角形时,按在三角形外面会落在最近的边上。`Effect n BPM x` 只用于步进和绝对效果;改循环时间会清掉 BPM。在显示器上按住使用或攻击键拖动板、滑块、编码轮、推子时会持续发送,数值跟着准星走。

### Palette、Sub、Setup 与 Offset

**Eos 核对(手册 v3.3.10,第 3 轮)。** 调用调色板和 Preset 只作用于选中的通道(手册第 563、574 页);没选通道时 `Recall From 调色板 n` 取该调色板自己的通道。被 Shielded(Exclusive)的 Sub 会把通道留给自己,Cue、别的 Sub、手动都动不了,只有 Park 能压过它(第 677 页);Sub 的亮度默认 HTP,可设为 LTP。Setup > User > Manual Control 新增 **Highlight Preset** 和 **Lowlight Preset**:用某个 Preset 的亮度替代 Highlight 电平和列表其余通道的 Lowlight 电平(第 488、532 页);`{通道} Highlight Rem Dim [/] n Enter` 给这次 Highlight 临时设置 Rem Dim(第 533 页)。Query 加了 `Can't Be`(第 545 页)。Offset 按手册:`Reorder` 把通道排回数字顺序,`Interleave` 生成分散的组(`1 Thru 12 Chan Per Group 4 Interleave` = 1,4,7,10 / 2,5,8,11 / 3,6,9,12),`Jump n` 在每组后跳过 n 个通道(第 509-510 页)。`Effect n Learn Time Enter` 用你按 `Enter` 的节奏采样 BPM(取最近三次的平均,`Learn` 结束),`Effect n Learn Time Time Enter` 按两次 Enter 之间的间隔设置每一步的 step time(第 662 页)。Home 的标题改用手册的名称:Display and Control Icons、Layout Options、Single Monitor Snapshots、Workspaces(第 323-326 页)。

### Sub、效果与 Learn Time

**Eos 核对(手册 v3.3.10,第 4 轮)。** Sub List 多了两列:`NoRec`(从录制中排除:该 Sub 的输出不会被录进 Cue)和 `NoGM`(从 Grandmaster 排除:总推子管不到它);点一下单元格切换(第 679 页)。录 Cue 时现在会包含未被排除的 Sub 的输出(第 610 页),Sub 的其他参数不录。在效果编辑器里,`Step n Thru m Offset Even`(也可以用 `Odd` 或数字)可以一次编辑多行;`Action` 是绝对效果里 `Step` 的名字(第 510 页)。效果正在运行且编辑器关闭时,`Effect n BPM x` 是 Cue 级覆盖:只改速度,步骤 / 动作时间不变;`{通道} Effect n BPM x` 只改这些通道(Effect Status 的 Rate 列显示 `+`)。录 Cue 会保存它,Ext Links 显示 `En*`(第 663 页)。Learn Time 逐步学习:绝对效果每次点击设置该动作的渐变加停留时间(渐变保持不变,其余是停留);`@` 在末尾添加新步骤,之后按 Enter 回到第一步(第 662-663 页)。Highlight / Lowlight Preset 现在也带上非强度参数;Preset 里有任何值的通道,其他参数保持原样(第 532 页)。Setup > User > Manual Control 新增 Rem Dim Preset 和 Highlight Rem Dim Preset:Preset 里的通道降到它的强度,其余不受影响(第 488、533 页)。
