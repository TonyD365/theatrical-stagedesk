# 命令行

StageDesk 遵循 ETC Eos 的命令语法。如果你会给 Eos 控台编程,在这里输入同样的命令即可;
如果不会,本页会教你日常用到的那些。下面列出的每条命令都用控台按键或电脑键盘输入,并以 **Enter** 结束。

完整的参考请见 ETC 官方的
[Eos Family 在线帮助](https://www.etcconnect.com/WebDocs/Controls/EosFamilyOnlineHelp/en/Default.htm),
或 [ETC 手册下载页](https://www.etcconnect.com/Products/Consoles/Eos-Consoles/All-Eos-Downloads/Manuals.aspx)上免费的 PDF 操作手册。

## 命令行如何工作

命令行位于两块显示器的底部。它以 `LIVE:`、`BLIND:` 或 `Patch Channel:` 开头,并显示你到目前为止输入的内容。
结果和错误显示在它的右端。

| 你按下 | 发生什么 |
| --- | --- |
| 在空命令行上按数字 | 命令行变成 `Chan <数字>`。 |
| `Enter` | 执行命令。 |
| `Clear` | 撤回上一个按键。它从不改变舞台;释放手动值要用 `Clear Sneak Enter`。在已完成的命令行上,它会取消选择通道。 |
| `Shift` + `Clear`(Escape) | 清空整行命令和消息。 |
| 空命令行上的 `Undo` | 打开 Command History,最近的几条命令以金色显示;按 `Enter` 撤销它们。 |

![命令行显示错误并清空该行](../images/wiki/doc-type-error.jpg)

如果命令无法执行,该行会被清空,并由消息说明原因(例如 `Error: "thru" is not a command.`)。
请重新输入,或按 `Undo` 撤回上一条已执行的命令。

## 用电脑键盘打字

你可以用键盘拼出命令行,而不必点击按键。

1. 点击显示器 1 上的命令行框(在普通视图或屏幕视图中都行;`Shift` + 右键点击显示器可打开屏幕视图)。
2. 输入一个词,然后按 `Space` 或 `Enter`:`chan 12 thru 14 at 5`。每个词相当于按下对应的键,`at` 会显示为 `@`。
3. 输入 `enter`(或在空词上按 `Enter`)执行整行。
4. 在空词上按 `Backspace` 相当于 `Clear`。`Esc` 结束打字。
5. 名字由几个词组成的键,就按这几个词输入:`go to cue 5`、`q only`。前面的词会先停在命令行上,等名字打完整再发出,所以打 `go to cue` 时 `go` 不会被当成 `Go` 键;`goto` 照样能用。
6. `Left` 和 `Right` 在正在输入的词里移动光标(显示为 `|`),`Home` 和 `End` 跳到词首和词尾,`Backspace` 和 `Delete` 删除光标前或后的字母。在空词上按 `Backspace` 会把最后一个等待中的词取回来编辑。
7. **标签:** 在 `label`(打字输入,或按台面的 `Label` 键)之后,输入的词是标签文字,而不是按键:`sub 1 label Front Wash` 再按 `Enter`,就把 Sub 1 命名为 `Front Wash`。空格、大小写和标点(`- . / ' & ( ) #`)都会保留,输入时命令行显示 `Sub 1 Label Front Wash`。`Left`、`Right`、`Home`、`End`、`Backspace` 和 `Delete` 编辑整段文字。`Enter` 保存并结束命令,不会打开标签键盘。`Esc`(或在没有文字时按 `Backspace`)把 `Label` 从命令行上去掉,旧标签不变。没有文字时按 `Enter` 保留原标签;只输入 `label` 等于 `Label Label`,会清除标签(与 Eos 相同)。所有可命名的对象都适用:Cue、Cue List(`cue 1 / label Main`)、Sub、Group、四种 Palette、Preset、Macro、Effect、Snapshot 和通道,录制命令之后也可以(`record group 6 label Specials`)。标签仍最多 24 个字符。

![在命令行上输入 Sub 1 Label Front Wash](../images/wiki/doc-label-typing.jpg)

不是按键的词会显示 `Error: "thruu" is not a command. Do you mean "Thru"?`,且不会有任何改变。

## 电平与选择通道

| 命令 | 作用 |
| --- | --- |
| `1 Thru 10 At Full Enter` | 通道 1-10 到 100 %。 |
| `1 At 5 Enter` | 通道 1 到 50 %(一位数表示十位;`05` 是 5 %)。 |
| `1 Thru 5 + 8 At 60 Enter` | `+` 把通道加入选择,`-` 把通道从选择中移除。 |
| `At + 3 Enter`、`At - 4 Enter` | 把选中通道的电平调高或调低。 |
| `@ 0 Thru 100 Enter` | 把电平在选择范围内均匀展开(在 `@` 之后按 `Fan` 键效果相同)。 |
| `1 Thru 12 @ 50 Thru 70 Fan Repeat 3 Enter` | Fan 样式(`Fan` 之后的软键):`Center`、`Reverse`、`Mirror Out`、`Repeat n`(每 n 个通道重复一次图案)、`Cluster n`(n 组,每组同一个值)、`Random Channels`、`Forward`。选过的样式会保留给之后用 `Fan` 的 Fan,直到换一个。 |
| `Group 2 At 70 Enter` | 编组 2 到 70 %。`Group 2 Thru 4` 选择编组 2 到 4。 |
| `Group Cue 5 Enter`、`Group Sub 3 Enter`、`Group IP 2 Enter`、`Group Effect 4 Enter` | 选择一个 Cue、子推子、强度调色板(或任何调色板、预设)的通道,或正在运行某个效果的通道(按存入的顺序)。可与 `+`、`-` 组合,`Group Cue 5 At 40 Enter` 直接设电平。 |
| `1 @ @`、`1 Full Full`、`1 Sneak Sneak`、`1 Thru Thru 9` | 连按两次:`@ @` 是 Setup 里的 Level,`Full Full` 设为全亮并结束命令行,`Sneak Sneak` 释放非强度参数,`Thru Thru` 不受 Flexi 状态限制。 |
| `Shift Out`、`Shift +`、`Shift -` | `Shift Out` 立刻把选择熄灭(`Flash Off`);`Shift +`、`Shift -` 按 Setup 的 Plus % / Minus % 升高、降低。 |
| `1 At Enter` | 去掉通道 1 的手动电平。 |
| `1 Thru 10 Odd Enter`、`Even`、`Reverse` | 只保留选择中隔一个的通道,或反转其顺序。 |
| `Query Full Enter` | 选择处于 Full 的通道。 |

## 手动控制

| 命令 | 作用 |
| --- | --- |
| `Sneak Enter` | 把所有手动值释放回 cue(默认 5 秒渐变)。`3 Sneak Enter` 只释放通道 3。 |
| `1 At 50 Park Enter` | 把通道 1 park 在 50 %。`Park Enter` 会在取消全部 park 前询问。参见 [Park](displays.zh-CN.md#parktab-20)。 |
| `Address 5 At 50 Park Enter` | Park 一个 DMX 地址。 |
| 选中通道,然后按 `Capture` | 切换 capture:被捕获的通道在 Clear、Sneak 和 Record 时保持其值。 |
| `1 Rem Dim Enter` | 压暗除通道 1 外其余亮着的通道;再次 `Rem Dim` 恢复舞台。 |
| `Highlight Enter` | 对选择启用 Highlight 模式(软键 `High` 效果相同)。 |
| `1 Color Home Enter` | 把颜色参数回到 home;从不改动强度。 |

## Cue 与回放

| 命令 | 作用 |
| --- | --- |
| `Record Cue 5 Enter` | 把舞台存为 Cue 5。覆盖已有的 cue 时需要再按一次 `Enter` 确认。 |
| `Record Cue 5 Time 3 / 5 Enter` | 录制,up time 3 秒、down time 5 秒。 |
| `Update Enter` | 把手动值更新进当前 cue。`Update Q Only Enter` 只改变这一个 cue,`Update Trace Enter` 把改动应用到每个参数,直到遇到 block 为止。 |
| `Go To Cue 5 Enter` | 播放 Cue 5。(`Cue 5 Enter` 只是选中它。)`Go To Cue 2 / 5 Enter` 是列表 2 的 Cue 5。 |
| `Go To Cue 4 Complete Enter` | 播放 Cue 4 以及它后面的 follow / hang Cue,作为一次渐变直达最后一个(每个 Cue 仍会触发自己的宏 / execute)。`Go To Cue Go To Cue` 会写出 `Complete`。 |
| `Go To Cue 4 Minus Links Enter` | 播放 Cue,但不触发它的 follow / hang、link、宏和 execute。带时间:`Go To Cue 5 Minus Links Time Enter`。 |
| `Go To Cue 6 Manual Enter` | 由主推子手动运行这个 Cue。 |
| `Go To Cue Scenes Enter`、`Go To Cue Scenes 2 Enter` | 打开场景列表(有 `Scene` 名的 Cue),并去往开启场景 2 的 Cue。 |
| `Go To Cue 1 Single Param Enter`、`Multi Param` | 只播放单参数(只有强度)或多参数灯具的通道。可与 `Moves Only`、`Use Marks` 组合。 |
| `Cue 5 Alert Time 8 Enter` | Cue Alert:该 Cue 之后约 8 秒会有一次手动 `Go`。`Alert Time + 2`、`Alert Time - 3` 调整,`Alert Time Enter` 清除。有 follow / hang 的 Cue 不能设。 |
| `Learn`、`Learn Alert Time` | 学习同一列表两次手动 `Go` 之间的时间并存为 Alert 时间;再按 `Learn` 停止。[PSD](displays.md#psd-tab-2) 的 Alert 列显示它们。 |
| `Cue 5 Time 8 Enter`、`Cue 5 Part 1 Time 8 Enter` | 修改 cue 的时间或某个 part 的时间。 |
| `Cue 5 Follow 2 Enter`、`Cue 5 Hang 2 Enter` | 2 秒后自动进入下一个 cue。 |
| `Cue 5 Mark Enter`、`Block`、`Assert` | 设置 cue 标志。 |
| `Filter Focus Filter`、`Filter Zoom Filter` | 录制过滤:按住 `Filter`(桌面上该键为开关)时点类别(`Intensity`、`Focus`、`Color`、`Beam`、`Shutter`)或参数按钮,按钮点亮并显示 "Filter On";再点一次取消,`Clear Filters` 全部取消。之后 Record、Record Only、Update 只存已过滤的参数(cue、预设、调色板);Recall From 不受影响。不设过滤或全选都表示全部录制。过滤随演出文件保存。 |
| `Mark Earliest`、`Mark Earliest M`、`Emergency Mark` | 在 `1 Thru 5 Mark` 后:`Earliest` 把通道标记到亮度降为 0 的最后一个 cue 之后的 cue;`Earliest M` 为该暗段中最早已带 mark 标志的 cue(没有则同 Earliest);`Emergency Mark` 配合 `Earliest M` 且没有 mark 标志时,设置一个(Setup > Record Defaults > Emergency Mark 为 Earliest)或在前一个 cue 留下断开的 mark(Latest)。`1 Mark Cue 3` 标记到 cue 3。随后录制该 cue(Blind 中直接写入当前 blind cue)。 |
| `1 Thru 10 Focus Mark Enter` | 按参数标记:只有聚焦参数在暗场移动,其余参数照常现场移动。 |
| `Cue 4 AutoMark Off Enter` | 该 cue 不做 AutoMark(其移动现场发生)。软键仅在 Setup 中开启 AutoMark 时出现。 |
| `Stage`、`Copy To Enter`、`Shift Stage` | Staging 模式(Live):改动进入缓冲区并以橙色显示(不输出);`Copy To Enter` 提交到 Live 成为手动数据;再按 `Stage` 退出并保留缓冲区;`Shift Stage` 清空。命令行末尾显示 `Staging Mode`。staging 时 Record 与 Update 被拒绝。 |
| `Effect 1 Replace With Effect 2 Enter` | `{Replace With}`:效果 1 的所有用处(cue、子推子、预设、正在运行的)改为效果 2。 |
| `Beam Palette 1 Thru 5 Iris 50 Replace With 25 Enter` | 调色板与预设:调色板 1 到 5 中 Iris 值为 50 的改为 25。参数前可加通道(`Chan 1 Thru 4 Iris 50 ...`)。 |
| `Cue 1 Thru 9 Chan 1 Thru 7 At CP 5 Replace With CP 3 Enter` | Cue:这些通道对色彩调色板 5 的引用改为色彩调色板 3 并取其数值(Blind 中省略 `Cue 1 Thru 9` 即作用于 Blind cue)。省略 `Chan ...` 即所有通道。 |
| `Group 1 Thru 3 Chan 5 Replace With Chan 9 Enter` | 编组:通道 5 在原位被通道 9 取代。 |
| `Query Moves Only`、`Track`、`Up Moves`、`Down Moves`、`Live Moves`、`Dark Moves`、`Autoblock`、`Time`、`Delay`、`Marking`、`Broken Mark`、`Gel`、`Keywords`、`Text 3`、`Type 3` | 更多 Query 条件(`Query` 后的软键,More SK 翻页):当前 cue 的移动与标志、有独立时间或分部延迟的通道、被标记到之后 cue 的通道、断开的 mark、凝胶色、任一已填文字栏(`Keywords`)、指定文字栏(`Text n`)或灯具类型编号(`Type n`)。可与 `Is In`、`Isn't In`、`Or` 组合。 |
| `Off`、`Release`、`Man Override`,再按推子的 Load | `Off & Load` 淡出该列表并保留当前与待播 cue;`Release & Load` 还会移除当前 cue(第一个 cue 待播);`Shift & Load` 还会把列表从推子上取下;`Escape & Load` 取消所有挂着该列表或子推子的推子;`Man Override & Load` 冻结正在进行的淡变,由推子手动完成(到顶自动退出)。Blind 中 `Release` 作用不变;`Man Override` 在软键最后一页。 |
| `Spread`、`System` | `Spread` 在效果编辑器中设 Grouping Spread;`System` 打开 Browser(Setup)。 |
| `Cue 5 Label Enter` | 用标签键盘给 cue 命名;输入名称,按 `Enter`。 |
| `Delete Cue 5 Enter Enter` | 删除 Cue 5(第二次 `Enter` 确认)。`Delete Cue 2 Thru 8` 可作为一条命令使用。 |
| `Recall From Cue 5 Enter` | 把某个 cue 的值载入选中的通道。 |

Cue 编号范围是 0.001 到 9999.999(`Cue 5.05`)。`Go`、`Stop/Back` 和 master 推子对见
[控台面板](desk.zh-CN.md#中央列),cue 列表见 [PSD](displays.zh-CN.md#psdtab-2)。

## 编组、调色板与预设

| 命令 | 作用 |
| --- | --- |
| `1 Thru 5 Record Group 1 Enter` | 把通道 1-5 录为编组 1。编号可带一位小数(`Group 1.5`)。 |
| `Group 1 Enter` | 选择编组 1。 |
| `Record CP 1 Enter` | 把选中通道的颜色录为颜色调色板 1。`IP`、`FP`、`BP` 分别是强度、焦点和光束调色板。 |
| `@ CP 1 Enter` | 对选择调用颜色调色板 1。 |
| `Record Preset 2 Enter` | 录制预设(可以使用调色板)。`1 Thru 5 Preset 2 Enter` 不需要 `@` 就能应用它。 |
| `Group 3 Copy To Preset 6 Enter` | 把编组的通道复制到预设 6。 |
| `1 Copy To DMX 2 Enter` | 把通道 1 强度的 DMX 值复制到通道 2。 |
| `1 Copy To 2 From Absolute Enter` | 把通道 2 设为通道 1 的绝对(非引用)实时电平和参数。 |
| `1 Copy To Live Enter` | 把通道 1 的数据作为手动数据送到实时输出(Blind 里是 Blind 目标的数据)。 |
| `Cue 3 Copy To Cue 6 Notes Only Enter`、`Scene Only`、`Labels Only` | 只把一个 Cue 的备注、场景(含 Scene End)或标签复制到另一个已存在的 Cue。用 `Move To` 时源 Cue 会失去它。 |
| `CP 1 About` | 显示调色板的内容,以及使用它的 cue。 |

## 效果、子推子与宏

| 命令 | 作用 |
| --- | --- |
| `Effect 3 Enter` | 对选择运行效果 3;`Effect 3 Out Enter` 停止它。没有选择时 `Effect 3 Enter` 会打开效果编辑器([Effects](displays.zh-CN.md#effectstab-13))。 |
| `Sub 3 @ 50 Enter` | 把子推子 3 设为 50 %。 |
| `Record Sub 3 Enter` | 把选中的通道录入子推子 3。 |
| `Sub 3 Label Enter` | 给子推子命名。 |
| `Learn Macro 5 Enter` | 开始把按键录入宏 5;再按一次 `Learn` 停止。 |
| `Macro 5 Enter` | 播放它。 |
| `Cue 5 Execute Macro 7 Enter`、`Execute + Snapshot 2`、`Execute - Macro 7`、`Execute Enter` | Cue 触发:一个 cue 可以触发多个宏、其他列表的 cue 和快照。`+` 添加,`-` 移除,只写目标移除该类,`Execute Enter` 移除全部(先确认)。`Execute Go After Loop` 让循环结束后的下一个 cue 进入待命;`Cue 1 / Execute OOS Sync` 让列表 1 在乱序播放时从该编号起启动最早的 cue。Ext Links 列显示它们。 |
| `Sub 3 Execute Macro 7 Enter` | 子推子触发:同上,在子推子从 0 推起时触发(没有 OOS Sync 和 Go After Loop)。`Page Subs` 再按一个 bump 键(或 1 / 2)选择推子页。 |
| `Effect 3 Size 150 Enter`、`Rate`、`H Form`、`V Form`、`Axis -45`、`Attributes 2`、`Restart Effect` | 运行中效果的 Effect Status 覆盖(0-2000 %,Axis ±180 度);`Chan 1 Effect 3 Size 50` 只覆盖一个通道(Effect Channels)。Record 或 Update 会把它们存进 cue 或子推子。选中效果时四个编码器是 Rate、Size、Shape(`Mode` 切换 H / V)和 Axis。 |
| `Macro 5 Mode Background`、`Color Red`、`Toggle Blink`、`Target Other Device` | 宏属性:Default / Background / Foreground,红 / 绿 / 白 / 暗,闪烁开关(BD),运行它的设备。编辑器里 `Wait for Entr` 停到按 Enter,`Wait for Input` 停到再按一次 Macro。 |
| `Update`、`Update Color Palette`、`Reset Update` | Update 对话框列出会被更新的目标;Update 后输入的类别被排除,`Reset Update` 恢复。 |

## Patch

先打开 Patch(`Address Patch`);之后命令行显示 `Patch Channel:`。

| 命令 | 作用 |
| --- | --- |
| `1 @ 101 Enter` | 把通道 1 Patch 到 DMX 地址 101(`1 At 1/400` 表示 Universe 1、地址 400)。 |
| `1 Thru 10 At 101 Offset 4 Enter` | Patch 十个通道,每个起始地址之间空出 4 个地址。 |
| `1 At Next Enter` | 下一段空闲的地址范围。 |
| `1 At Enter` | 取消通道 1 的 Patch(需确认)。 |
| `1 Part 2 At 101 Enter` | 给通道 1 第二个地址(一个 part)。 |
| `1 Label Enter` | 给通道命名。 |
| `Query Unpatched Delete Enter Enter` | 删除没有地址的通道。 |

各列的含义见 [Patch](displays.zh-CN.md#patchtab-12),灯具类型见[快速上手](getting-started.zh-CN.md#5-patch)。

## 显示页面与演出文件

| 命令 | 作用 |
| --- | --- |
| `Tab 27 Enter` | 在显示器 1 上打开显示页 27。只可能指向一个显示页的数字(`Tab 5`)会立即打开。 |
| `Tab 1 . 2 Enter` | 某个显示页的第二个实例(标签栏上的 `1.2`)。 |
| `Displays` | 打开 Browser(File、Setup、Clear、Record Target Lists)。 |
| `Help` 然后按一个键 | 显示该键的作用并附带示例;该键不会执行。 |
| `Format` | 切换当前显示页的格式(Live Summary / Table、Patch by Channel / by Address、PSD 的各种格式)。 |
| `Shift` + `Update` | 快速保存当前打开的演出。 |

## StageDesk 与 Minecraft

- **输出。** 每台控台在一个 Theatrical DMX 网络上发送数据,在它的网络下拉菜单里选择,并保留自己的 User 曲线([快速上手](getting-started.zh-CN.md#4-选择网络))。
- **Universe。** 一场演出可以使用 Universe 1-64。地址写作 `universe/address`(`Address 2/1 At Full Enter`);单独写 `513` 就是 2/1。
- **规模。** 512 个通道,80 个子推子(40 个实体推子,两页),多个带跟踪的 cue 列表。
- **鼠标。** `Shift` + 右键点击显示器会打开屏幕视图,鼠标指针可自由移动,用于 Pan/Tilt 面板、颜色图和 ML 滑块。按 `Esc` 退出。

## 第 4 批:暂存、Data、标签页设置、键盘快捷键、导入导出、盲编表

- **暂存模式(Staging)** 在 Live 和 Blind 下都可用。暂存的非亮度参数以橙色显示,再按一次 `Stage` 提交。暂存时 `Stage` 键常亮;退出后缓冲区还有内容时闪烁。
- **Data** 键(以及点击参数方块)可以隐藏/显示通道显示页里的参数和整个类别,设置随演出保存。盲编表里隐藏的参数不再占列。
- **标签页设置(Tab Configuration)**:`Displays` 菜单里,播放状态、Cue 列表、表格、直选、推子、色彩、使用中等显示页各有一行 `<页面> Configuration`,提供该页自己的选项(如倒计时、Master、Cue 键、引用标签、使用中的列表)。
- **电脑键盘**(网页镜像和游戏内):`F1` Live,`F2` Blind,`F3` Flexi,`F4` Format,`F5` Expand,`F6` Stage,`F7` ML Controls,`F9` Displays,其余按键用 `Ctrl+` / `Alt+` 加字母。`F8` 开关单字母热键。
- **导入/导出**:文件浏览器的 `Export / Import` 把 CSV 灯位表、CSV Cue 列表和 USITT ASCII Cue 文件(`.asc`)写到 `config/stagedesk/exports`,并可读回 CSV 灯位表与 ASCII Cue。
- **盲编表(Blind Spreadsheet)**(Blind 下按 `Format`):左边是目标(Cue、预设、调色板、子推),上面是通道及其参数。点击单元格选中,直接输入数值即时修改该目标。`Shift+Format` 只显示亮度。
- **Cue 列表与子推的过滤器**:About 里的 `Chan Filter` / `Param Filter`(带选择点击设置,或按住 Filter 键选参数,再点一次清除),推子上显示 `C`、`F`。Cue 列表还有 `Exclude From Record`、`Grandmaster`、`Inhibitive Sub`、`Solo`。
- **多部件与复合通道**(Patch):对已有灯位的通道再次设置地址,会自动增加 Part 2;`1 Part 2 At 5 Type <配置文件>` 给部件指定自己的灯具类型,例如部件 1 为调光器、部件 2 为 RGB 灯,整体是一个通道:亮度来自部件 1,颜色来自部件 2(Live 里编码轮和拾色器可用)。`1 Part 1 Thru 5` 选择部件;灯位表把部件显示为子行。
- **标记(Mark)**:`1 Mark Cue 9 Enter` 指向不存在的 Cue 时会提示 `Create Mark Cue?`,再按 Enter 创建。`Cue 5 Mark High Priority` / `Low Priority` 标记高/低优先级标记 Cue(`mh` / `ml`,被使用后大写)。

## 第 5a 批:扇形、Patch、推子、效果、演出控制

- **扇形引用与时间。** `1 Thru 5 Int Palette 1 Thru 3 Enter` 把调色板依次循环分配给通道(通道引用这些调色板);只有两个引用(`Int Palette 1 Thru 2`)时,通道得到两者之间的绝对数值。`1 Thru 5 Time 6 Thru 10 Enter` 扇形分配独立时间,`Cue 1 Thru 5 Time 6 Thru 10`、`Cue 1 Part 1 Thru 3 Time 6 Thru 8` 分配 Cue 与 Part 的时间,`Delay` 同理(`1 Thru 5 Delay 6 Thru 8 Fan Mirror`;通道的独立延时随下一个 Cue 记录)。扇形样式(`Mirror`、`Reverse`、`Center`、`Repeat n`、`Cluster n`)同样适用。
- **Patch。** `1 Thru 3 At 3 / Enter` 把通道移到宇宙 3,偏移不变;`Address 2 /` 选中宇宙 2 里已接的通道;`Address 2 / Copy To Copy To Address 3 /` 移动整个宇宙;`Address 2 / Unpatch` 取消接线。`Copy To` 有 `Plus Show`(Patch 加所有记录目标)、`Only Show`(只有记录目标,不动 Patch 数据)、`Only Text`(只有备注与关键词)。`Move To` 与 `1 Swap 2` 总是连整个演出一起处理:Cue、调色板、子推、编组和效果。
- **文本栏位。** `Text 1 Label Enter` 重命名文本栏(Patch 表头随之改变);`Delete Text 1 <词> Enter Enter` 从所有通道的文本 1 里删除该关键词。
- **Stop All。** `5 Stop Effect Enter` 停止通道 5 上的效果;`5 Stop Effect Stop Effect Enter` 给它打上 Stop All 标记,下一个 Cue 会记录(Cue 列表显示 `STOP`):该 Cue 播放时,停止这些通道上来自其他来源的效果。
- **推子。** 新增类型 **Master Only**(默认 Full;`Fader 1 At 30 Enter` 可设任何推子的电平)和 **Global Effects**(`Fader 2 Rate / Size / Effect / Out`、`Manual`,以及过滤 `Cue l`、`Sub s`、`Effect e`、`Chan list`;控制运行中效果的速率与大小)。`Fader 1 Type 8` 按编号选类型。`Fader 1 Copy To Fader 4 Attrs Only` 只复制推子属性,不复制电平、效果和标签。`Update` + 子推的 Bump 只更新该子推;`Learn` + 推子的 Load 打开推子配置;`Record` + 带 Cue 列表推子的 Load 记录它的下一个 Cue;`Stop Effect` + Load 停止该推子的效果。
- **速率覆盖。** `Rate 5 0 Enter` 把播放减速到 50 %(最高 2000 %);`Rate` + 某推子的 Load 只控制该推子;`Rate Enter` 关闭并恢复 100 %。
- **效果。** `Effect 3 Random Modifier 7 Enter`(编辑器与 Live 都可用):0 为持续随机,1-9999 为 Random Group / Random Rate 效果的固定随机行为。
- **演出控制事件。** `Event 1 / 1 Level By Address 2 / 1 Enter` 让该地址取输入的电平(`Event 1 / 1 At 50 Enter`);`Event 2 / 1 Time After Sunrise 60 Enter` 在日出一小时后触发(Minecraft 的一天从日出开始,日落在半天之后);`Event n / m Cue 5` 跳到某个 Cue。
- **显示与设置。** `Favorite Display`(星标,标签页菜单里也有)决定 `Displays` 打开哪个显示而不是 Browser;`Lock CIA`、`Collapse CIA`、`Collapse Params`、`Lock Encoders`(按任意编码轮页键解锁)、`Flexi Encoders`、`Hide / Show About Tab`、About Patch 里的 `Next / Last Unpatched`、`Shift + Displays` 切换魔术表的 Limited Expand 模式。About 默认为联动。Setup 新增 24 Hour Clock、In-Cell Editing、Record Target Color Brightness、Create Virtual HSB 与 Display Colors In D65。

## 第 5b 批:多单元灯具、Augment3d、Magic Sheet 工具、框架

- **多单元(multicell)灯具。** `5 Cells 4 Enter`(Patch 软键第 4 页)把通道 5 变成 4 个单元的多单元灯具:单元 k 的地址紧接单元 k - 1(每个单元一份该通道的灯具类型),通道本身是主控(master)。`5 Cells 0 Enter` 去掉单元。`5.1` 选通道 5 的单元 1,`5.1 Thru 5.4` 或 `5.1 Thru 4` 选一段,`5.` 是全部单元,`5.0` 只选主控,`5.2 + 5.4` 是列表,`1 Thru 4.1` 是通道 1 到 4 的单元 1,`1 + 2.3` 是通道 1 整体加通道 2 的单元 3。`5.1 At 50 Enter` 把单元的亮度设为主控的百分比(单元默认全亮),所以主控的 `5 At 80` 管着所有单元。选了单元时,编码器、数字键和取色器设置单元自己的参数(亮度、颜色);其他参数(pan、tilt、zoom 等)给主控。单元的值是手动数据:用 `Sneak 0 Enter` / 释放清除,随演出保存;**在 cue、色板和编组里:** 记录和更新 cue、色板、预设时会保存手动的单元值(后面的 cue 像普通值一样追踪;要取消就在后面的 cue 里把该单元记成全亮)。在整个通道上调用色板会让所有单元回到跟随通道(`1 Thru 4 CP 1`);选着单元调用(`5.2 CP 1`)则只设这些单元。通道号后的 `Minus Cells`(Patch 软键第 5 页、编组软键页)只选主控(`5 Minus Cells` 即 `5.0`)。`Group Cells` 只选灯具的各个单元(`1 Thru 4 Group Cells Enter`);选着单元时 `Record Group 7` 会连单元一起记,`Group 7 Enter` 把单元选回来。`5 Edit Multicell 2 / 10 / 0 Enter` 把单元 2 放在距通道地址 10 的 DMX 偏移处并让它有自己的亮度(最后的数 0 为独立,1 为受主控控制);`Edit Multicell 0` 恢复标准排列,单独按则列出排列。`5 Thru 8 Convert to Cell Enter` 把同一类型的四个已 Patch 通道变成通道 5 的单元(各自的地址成为单元的偏移,通道 6 - 8 取消 Patch)。`Cells Off` 和 `Masters Off`(Patch 软键第 5 页)让 Flexichannel 只显示多单元灯具的主控或只显示单元;Live 在主控后为每个单元画一格(`5.1`、`5.2` ...),点单元格即选中该单元。
- **Augment3d。** Tab 38 是 3D 视图;`5 Position x / y / z Enter` 和 `5 Orientation yaw / pitch / roll Enter` 设置灯具位置(见 [Augment3d](displays.zh-CN.md))。Patch 软键里的 `Augment3d`(或 Patch 标签页上的按钮)切换 Patch 子页。
- **Magic Sheet 布局。** Magic Sheet 编辑器里的 `Line`、`Box`、`Array 4 / 3`、`Align 1` / `Align 2`(见 [Magic Sheet](displays.zh-CN.md))。
- **框架。** 标签页工具菜单里 `Frames: ...` 拆分显示器;Lock Frame 和 Open New Tabs In This Frame 属于某个框架(见[显示页](displays.zh-CN.md))。

## 与 Eos 的差别

只有两点:

1. **命令行上可以输入电脑键盘的词**,遇到不是按键的词会显示 `Do you mean ...?`([见上文](#用电脑键盘打字))。
2. 命令行上 At 显示为 **`@`**(`1 @ 50 Enter` 就是 `1 At 50 Enter`)。

其余一切(语法、显示页面、按键、行为)都遵循 Eos 手册。
