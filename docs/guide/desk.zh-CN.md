# 控台面板

![整个 SD-1 台面](../images/wiki/doc-deck-whole.jpg)

SD-1 宽八格,台面深三格,两块显示器立在台面后方的支架上,与台面同宽。本页介绍**台面**上的每一个实体控件:它在哪里、做什么、该按哪些键。
显示器另有一页:[显示页面](displays.zh-CN.md);命令行的写法见[命令行](commands.zh-CN.md)。如果你会用 Eos 控台,按键都在你预期的位置。

台面从左到右依次是:

1. **推子区:** 40 个推子,分两排(后排 1-20,前排 21-40),每五个一组,每个推子带 Select 和 Bump 两个按钮。
2. **中央列:** 推子选择旋钮、Master 按钮、Master 推子对(A 和 B)、Stop/Back 和 Go。
3. **键盘区:** 上方按键区、印有名称的短键,以及带数字键和 Enter 的下方按键区。
4. **电平轮:** 位于右侧掌托上的凹槽中。
5. **网络下拉菜单:** 位于掌托右下角。

## 头五分钟

1. 右键点击右下角的**网络下拉框**,选一个 DMX 网络([快速上手](getting-started.zh-CN.md#4-选择网络))。
2. Patch 一个通道:按 `Address Patch`,再按 `1` `At` `1` `0` `1` `Enter`,把 1 号通道放到地址 101。按 `Live` 离开 Patch。
3. 设置电平:`1` `Thru` `1` `0` `At` `Full` `Enter`。命令行显示 `Chan 1 Thru 10 @ Full`,按 Enter 执行。
4. 撤掉它:`Sneak` `Enter` 释放手动值。
5. 存储:`Record` `Cue` `1` `Enter`。显示器 2 的 PSD 里现在有了 cue 1;之后用 `Go` 依次播放各个 cue。

每一步都在下面对应的控件处详细说明。更完整的流程见[示例演出](example-show.zh-CN.md)。

## 操作控件

一切都用**右键**瞄准控件来操作。

- **距离与视线。** 最远可在 8 格外操作控台,但视线射线碰到的第一个方块必须是控台本身,所以无法隔墙点击。
- **按住右键。** 按住期间点击会重复。重复的效果因控件而异:

  | 控件 | 按住右键时 |
  | --- | --- |
  | 推子(台面和 Faders 显示页)、Master A 和 B、电平轮、编码器 | 每次重复都会生效,所以可以按住并沿推子移动准星来拖动。电平轮和编码器每次重复都会再走一步。 |
  | Pan/Tilt 面板、颜色图和 ML 滑块(Shift + 右键的屏幕视图中) | 拖动:按住右键并在控件上移动;数值跟随指针变化。 |
  | 按键、Select、Bump、Go、Stop/Back、推子选择旋钮、网络下拉菜单、标签页、列表行、softkey | 不会重复。对同一控件,在上一次尝试后 6 tick(按每秒 20 tick 为 0.3 秒)内的重复会被忽略,所以按住只会按一次。松开后再按,或移到别的控件上,才会再次生效。 |
  | 通道图块(Live Table、Pixel Map Preview、Layout Sheet) | 按住右键并在图块间移动(每次重复都在上一次的 6 tick 内),从起点到当前位置的图块会成为一个范围:命令行变为 `Chan a Thru b`。 |

- **鼠标滚轮。** 瞄准某些控件滚动滚轮会改变它们(见下面各控件)。只有下面写到的控件会响应滚轮。显示器上的列表也可以用滚轮滚动(见[显示页面](displays.zh-CN.md)),Patch 的灯具类型选择列表和 ML Controls 的所有区域也一样。
- **拖动滚动。** 在列表(或任何能用滚轮滚动的区域)上按住使用键或攻击键,上下移动准星:列表跟着移动,每 1.5 度一格。在网页镜像上用鼠标或手指拖动。
- **缩放。** 看着控台按住鼠标中键,视角会拉近;松开后慢慢恢复。
- **点击声。** 每次被接受的按下都会播放轻微的按键声。
- **准星读数。** 瞄准一个控件时,准星下方会出现金色读数,写明它的名称,以及(推子和轮子)它的数值。各控件的文字见下文,汇总见[准星读数](#准星读数crosshair-readouts)。

## 推子区(Fader bank)

![推子区左半部分](../images/wiki/doc-deck-faders-left.jpg)
![推子区右半部分](../images/wiki/doc-deck-faders-right.jpg)

共有 **40 个推子**,分两排:后排 1-20,前排 21-40。每排四组,每组五个推子,所以从左到右,后排各组是 1-5、6-10、11-15、16-20,前排各组是 21-25、26-30、31-35、36-40。这些组位于中央列的左侧。

每个推子轨道下方有两个小按钮,离操作者最近的是 **Bump**(带指示灯),它上方是 **Select**。推子控制的对象由[推子选择旋钮](#推子选择旋钮fader-selection-wheel)决定。

### 推子(Fader)

| | |
| --- | --- |
| 位置 | 每条轨道是一道细槽;电平升高时推子帽向远离你的方向滑动。远端是 100 %,近端是 0 %。 |
| 右键 | 把电平设为你瞄准的轨道位置(限制在 0-100,轨道两端外各留一点余量)。按住并移动可拖动。 |
| 滚轮 | 每格 5 %。 |
| Channels 档位 | 推子是单个通道的直接手动电平(见下表)。它与该通道的其他电平取最大值。 |
| Faders 档位 | 推子是子推子 `n`。子推子默认是叠加式;Fader Config 可以把它设为抑制式,这时它会把其通道限制在推子电平以内。在 Sub List 里还可以给子推子指定推子类型:Effect Rate、Effect Size、Rate Master(50 % = Cue 自己的时间,100 % 两倍速,0 % 停住;作用于所有 Cue 列表)或 Effect Master(同时控制速率和大小)。电平由命令、宏或 Sneak(不是手)设定的子推子,其 bump 指示灯会闪烁,直到动一下推子为止(S9)。 |
| 读数 | Channels 档位:`Fader 3 (Chan 43): 75%`。Faders 档位:`Fader 3: 75%`(数字是子推子编号)。 |
| 视觉 | 推子帽停在你最后推到的位置。推子不是电动的,所以换页、换旋钮档位或电平变化时推子帽都不动(bump 也不会动它)。 |
| 尚未接管 | 见下面的[推子匹配](#推子匹配非电动推子)。此时读数会加上 `(fader at 40%: raise it to match)`。 |

### 推子匹配(非电动推子)

SD-1 的推子不是电动的,与 ETC Element 2 和非电动的 Eos 推子翼相同。推子选择旋钮换页或换通道组,或者快照、命令、宏、Sneak、Load
设定了电平之后,推子的位置可能与它现在控制的对象的电平不一致。这时推子还不会接管:

- 推动它不会改变任何输出,直到它**到达或越过**当前电平。从那一刻起它接上电平,照常控制。推错方向或推得不够远,输出都不变。
- [推子状态栏](displays.zh-CN.md)会在电平旁显示箭头,与 Eos 相同:**向上**表示电平高于推子,把推子推上去匹配;**向下**表示电平较低,把推子拉下来。
- 主推子对(A 和 B)不分页,所以总是立即控制。

SD-X 的推子是电动的:换页时会移动到电平位置,总是立即控制。
推子位置随台子一起保存;旧的演出文件载入时每个推子都在它的电平上。

### Select 按钮

| | |
| --- | --- |
| 按下,Channels 档位 | 清空命令行并选中该推子的通道(命令行出现 `Chan n`)。 |
| 按下,Faders 档位 | 选中该子推子所含的通道,在命令行写入 `Sub n`,并显示 `Sub n: k ch selected`。 |
| 先按 `Record` 再按 Select(仅 Faders 档位) | 命令行里只有 `Record` 时,按 Select 会立即把舞台状态录制到该子推子(等同于输入 `Record Sub n Enter`)。 |
| 读数 | `Fader n select` |

### Bump 按钮与指示灯

| | |
| --- | --- |
| 按下,Channels 档位 | 切换该通道 100 % 的闪现。再按一次释放。 |
| 按下,Faders 档位 | 切换该子推子的 bump:无论推子在哪,子推子都按 100 % 输出。Fader Config 可以把每个 bump 设为 *Flash*(闪现)、*Solo*(独奏,bump 期间只有该子推子的通道保持亮着)或 *Off*(按钮不起作用)。 |
| 读数 | Faders 档位:`Fader n bump`,开启时带 `: on`。Channels 档位:`Chan n flash`。 |
| 指示灯 | bump 或闪现开启时为亮黄色。否则,若该指示灯对应的子推子含有通道则为橄榄色,为空则为暗色(橄榄色是子推子的状态,请在 Faders 档位下查看)。 |

### 推子选择旋钮(Fader selection wheel)

![推子选择旋钮与中央列](../images/wiki/doc-deck-playback.jpg)

中央列远端的五档旋钮用来切换这 40 个推子控制的对象。

| 档位 | 推子控制 |
| --- | --- |
| Channels 1-40 | 直接控制通道 1-40(推子 `i` 对应通道 `i`;bump 会闪现该通道) |
| Channels 41-80 | 通道 41-80 |
| Channels 81-120 | 通道 81-120 |
| Faders 1-40 | 子推子 1-40 |
| Faders 41-80 | 子推子 41-80 |

控台启动时位于 *Faders 1-40*。

| | |
| --- | --- |
| 右键 | 切到下一档(从最后一档回到第一档)。命令行消息显示 `Faders: <档位>`。 |
| 滚轮 | 每格切一档,两个方向都可以,并会循环。 |
| 读数 | `Fader selection wheel: Faders 1-40`(依此类推)。 |
| 视觉 | 旋钮上的小拨杆沿着该列移动,旋钮旁的五个绿色指示灯显示档位:亮着的一个是亮绿色。离你最近的一档是 *Faders 41-80*,最远的是 *Channels 1-40*。 |

PSD 底部那排十个小推子和 Faders 显示页显示的是旋钮所在的子推子页(除非旋钮在 *Faders 41-80*,否则是第 1 页)。

**灯的移动和子推子。** Pan 和 Tilt 不会瞬移:不管是 cue、子推子、编码器还是命令带来的移动,灯都会平滑地转到新位置(转满一圈约 1.5 秒,接近终点时减速)。cue 自己设定的时间仍然决定它的移动用多久。推起一个存有位置、颜色或光束参数的子推子时,这些参数会移到子推子里的值,并且在推子推回 0 之后**保持不动**(后来者优先):只有亮度跟着推子走。直到下一个设置这些参数的 cue 或子推子把它们移走。

### 试一试:存储并回放一个子推子

1. 确认旋钮在 *Faders 1-40*。
2. 输入 `1` `Thru` `5` `At` `Full` `Enter`。通道 1-5 亮起。
3. 按 `Record`,再按推子 1 下方的 **Select** 按钮。命令行记录 `Sub 1`。
4. 在空命令行上按 `Clear` 释放 programmer;灯光熄灭。
5. 推起推子 1:通道 1-5 随之变化。按它的 **Bump** 让它们回到 100 %;它的指示灯亮起。

## 中央列

中央列从远端(图的上方)到近端依次是:推子选择旋钮(最上)、Master 按钮、Master 推子对、Stop/Back、Go。

### Master 按钮

| | |
| --- | --- |
| 右键 | 在命令行消息处显示 `Master playback: cue list 1`。除此之外不做别的。 |
| 读数 | `Master` |

### Master 推子对(A 和 B)

A 是左边的手柄,B 是右边的。它们配合起来是一个分体式交叉推子。

| | |
| --- | --- |
| 右键、滚轮 | 与推子相同:瞄准轨道上的位置,或每格滚动 5 %。两者初始都是 100。 |
| 读数 | `Master A (up): 100%` 和 `Master B (down): 100%`;手动交叉渐变进行中会再加上 `  manual`。 |
| 视觉 | 推子帽位置就是电平。 |

手动交叉渐变的过程:

1. 把一个手柄推到 0。如果没有渐变在进行,控台会载入**下一个 cue**(尚未播放过任何 cue 时是第一个),并提示 `Manual crossfade to Cue 1/2`。
2. 再把另一个手柄也推到 0。一个手柄只有到过 0 才算数。
3. 把手柄推上来。**A** 把上升的通道(以及所有摇头灯和颜色参数)从旧值移到新值;**B** 移动下降的通道。
4. 两个手柄都回到 100 时,这个 cue 就完成了:`Cue 1/2 complete`,并成为当前 cue。

有定时渐变正在进行时,移动手柄只会改变它的数值,不会做交叉渐变。

### Stop/Back

| | |
| --- | --- |
| 按下,渐变进行中 | 暂停渐变(`Fade held`)。 |
| 按下,其他情况(包括暂停后的第二次按下) | 用 1 秒回退一个 cue(`Back to Cue 1/1`),或提示 `No previous cue`。 |
| 读数 | `Stop/Back` |
| 视觉 | 按键上有一个白色的竖条图形。 |

### Go

| | |
| --- | --- |
| 按下 | 按 cue 自己的时间触发下一个 cue(`Go Cue 1/2`),或提示 `No next cue`。 |
| 读数 | `Go` |
| 视觉 | 渐变进行时,按键上的 `>` 变为绿色。 |

### 试一试:运行两个 cue 并手动交叉渐变

1. 输入 `1` `Thru` `5` `At` `50` `Enter`,然后 `Record` `Cue` `1` `Enter`。
2. 输入 `1` `Thru` `5` `At` `Full` `Enter`,然后 `Record` `Cue` `2` `Time` `5` `Enter`,再在空行上按 `Clear` 释放 programmer。
3. 按 **Go**:舞台渐变到 cue 1。再按一次 **Go**,在 cue 2 的 5 秒渐变进行中按 **Stop/Back** 暂停。再按一次 **Stop/Back** 回退一个 cue。
4. 从 cue 1 手动渐变到 cue 2:在 cue 1 为当前 cue 时,把 **A** 和 **B** 都推到 0(下一个 cue 被载入),再把两者都推到 100。

## 键盘(Keypad)

![键盘区](../images/wiki/doc-deck-keypad.jpg)

键盘区是由方形按键组成的网格,分五组,另有六个短键。

- 用右键按键。一次点击只按一次(见"操作控件")。
- 瞄准一个按键会显示 `Key: <印刷名称>`。
- 大多数按键会往命令行(两块显示器上都能看到)里加一个词,由 **Enter** 执行整行;少数按键立即生效。按键上印的是名称;命令行里显示的是括号中的词。
- 暂未启用的按键会提示:`<名称>: not in this version yet`。
- `High` 键在 Highlight 开启时文字变黄。台面上其他按键外观都不变。

### 上方按键区,第一排

| 按键(印刷名称) | 作用 |
| --- | --- |
| `Displays` | 在 1 号显示器上打开 Displays 浏览器。 |
| `Address Patch` | 切换 Patch 显示页(在 1 号显示器上打开,或在其显示处关闭)。Patch 显示时,命令行用于补丁。 |
| `ML Controls` | 暂未启用(请改为打开 5 号标签)。 |
| `S1` - `S6` | 当前页的六个 softkey(见 [Softkey 与翻页](#softkey-与翻页))。 |
| `More SK` | 下一页 softkey(1、2、3,再回到 1):`Softkeys page 2`。 |
| `Live` | 回到 Live:退出 Blind,关闭 Patch,在 1 号显示器上打开 Channels 显示页。 |
| `Blind` | 在 1 号显示器上以 Blind 打开 Channels,针对下一个 cue(在列表末尾则针对当前 cue);编辑会改动该 cue,而不是舞台。 |
| `Scroll Lock` | 暂未启用。 |

### 上方按键区,两排

五组,每组两排(先上排):

| 组 | 上排 | 下排 |
| --- | --- | --- |
| 1 | `Macro`, `Help`, `Learn` | `Delete`, `Path`, `Effect` |
| 2 | `Query`, `Copy To`, `Recall From` | `Go To Cue`, `Block`, `Assert` |
| 3 | `Label`, (空白键), `About` | `Undo`, `High`, `Fan` |
| 4(单列) | `Park` | `Capture` |
| 5 | `Escape`, `^`, `Select` | `< Page`, `Page v`, `Page >` |

| 按键 | 作用 |
| --- | --- |
| `Macro` | `Macro n Enter` 播放录制好的按键序列。 |
| `Learn` | `Learn Macro n Enter` 开始录制:之后按的每个键都会被存下来。再按一次 `Learn` 结束(`Macro 5 learned (n keys)`)。 |
| `Help` | 先按 `Help`,再按任意键,会显示该键的作用和示例写法;那个键本身不会执行。 |
| `Delete` | 删除 cue、group、sub 或调色板(输入要删的对象,再按 `Enter`)。 |
| `Path` | `Cue n Path 0`(直接穿过 RGB)或 `Path 1`(绕色相环)。 |
| `Effect` | `Effect n Enter` 在选区上运行效果 `n`;`Effect n Out Enter` 停止它。 |
| `Query` | `Query ... Enter` 按内容选择通道(例如 `Query Full`)。`Less Than` / `Greater Than` 含等于。在 Patch 里,`Query Unpatched` 选出没有地址的通道(`Query Unpatched Delete Enter Enter` 删除它们)。 |
| `Copy To` | 复制通道、cue、group 或调色板。 |
| `Recall From` | `Recall From Cue 5 Enter` 把某个 cue 的电平载入选区的 programmer。 |
| `Go To Cue` | 在命令行上开始 `Cue`(等同于 `Cue`)。 |
| `Block`, `Assert` | cue 选项:`Cue n Block`、`Cue n Assert`。 |
| `Label` | `Cue 5` `Label` `Enter` 会在 1 号显示器上打开标签键盘(group 和调色板同样适用)。 |
| (空白键) | 暂未启用。 |
| `About` | 切换 About 显示页。 |
| `Undo` | 撤销上一条已执行的命令(16 步):`Undone`,或 `Nothing to undo`。配合 `Shift` 则重做(`Redone`)。 |
| `High` | 切换 Highlight:选中通道全亮,其余保持不变。开启时文字变黄。 |
| `Fan` | 在 `@` 之后等同于 `Thru`:`@ 0 Fan 100` 在选区内展开电平。 |
| `Park` | 固定通道(见 Park 显示页)。`1 Park Enter` 按当前输出固定;`1 @ 50 Park Enter` 固定在 50;再来一次则取消固定。 |
| `Capture` | 切换选中通道的 capture(`Captured 5 ch` / `Released capture of 5 ch`)。被捕获的通道在 Clear、Sneak 和 Record 后仍保留手动值。 |
| `Escape` | 清空整条命令行和消息。 |
| `^`, `Page v` | 把 1 号显示器的列表向上或向下滚动 7 行。 |
| `< Page`, `Page >` | 1 号显示器上的上一个或下一个标签页(循环)。 |
| `Select` | 暂未启用。 |

### 印有名称的短键

六个短键位于电平轮上方,名称印在每个键上方的面板上。

| 上排 | `Tab`, `Flexi`, `Time` |
| --- | --- |
| 下排 | `Format`, `Expand`, `Data` |

| 按键 | 作用 |
| --- | --- |
| `Tab` | `Tab n Enter` 在 1 号显示器上打开 *n* 号显示页。 |
| `Time` | 与下方按键区的 `Time` 相同。 |
| `Format` | 让 Channels 显示页在图块和电子表格之间切换(`Spreadsheet` / `Table`)。 |
| `Flexi` | Flexichannel,顺序同 Eos:每按一次依次切换 All、Patched、Manual、Show、Active、In Use、Selected、View Channels(View 设置过才出现)。选中的通道在任何状态下都保留显示。`Shift` `Flexi` 等同 Eos 的 [Flexi] & {View Chans}:把选中的通道(例如 `Group 9` `Enter`)设为 View Channels,按输入顺序排列(`9 + 2 + 7` 显示为 9、2、7),并切换过去。当前状态显示在 Live 右上角。 |
| `Data` | 按一次显示 Palette 引用背后的数据,直到下一个按键;按两次则锁定("Data Latched")。 |
| `Expand` | 暂未启用。 |

### Softkey 与翻页

`S1` - `S6` 按下**当前页**对应位置的 softkey。这一行位于 2 号显示器命令行下方,六个格子占满整行(`More SK` 只是台面上的按键)。在显示器上点击 softkey,与按台面上的按键效果相同。

| 页 | S1 | S2 | S3 | S4 | S5 | S6 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Patch | High | Home | Select Manual | Univ- | Univ+ |
| 1(Blind) | Patch | High | Release | Home | Univ- | Univ+ |
| Patch | Proportion | Curve | GM Exempt | Invert Pan | Invert Tilt | Swap P/T |
| Patch,第 2 页 | LD Flags | Unpatch | Preheat | Part | Label | Offset |
| 2 | Format | Blind | Live | Stop FX | B.O. | Capture |
| 3 | Odd | Even | Reverse | Offset | Rem Dim | Trace |

| Softkey | 作用 |
| --- | --- |
| Patch | 与 `Address Patch` 键相同。 |
| High | 切换 Highlight(选区到 Highlight 电平,Setup 默认 100 %;Next / Last 列表的其余通道在 Lowlight 预设,Setup 默认无;Setup 还有 Highlight Rem Dim,作用于未选中的通道)。在 Highlight 中再按一次即退出,不用按 Enter。 |
| Release | 仅 Blind:把选中通道的数据从 Blind 的 cue 或目标里移除(Live 里用于 Release & Load:先按它,再按推子的 Load)。 |
| Home | `1 Home Enter` 让参数归位(不动强度)。 |
| Univ-, Univ+ | 选择 DMX universe(1-64)。Patch 和 Output Viewer 显示页随之变化。 |
| Format, Blind, Live | 与同名的台面按键相同。 |
| Stop FX | 停止所有正在运行的效果。 |
| B.O. | 开关 Blackout:所有强度归 0,直到再按一次。 |
| Capture | 与 `Capture` 键相同。 |
| Odd, Even, Reverse, Offset | 选区修饰词:`1 Thru 10 Odd`、`Reverse`、`Offset 3`(每三个取一个)。 |
| Rem Dim | 其他所有已亮通道归 0(`Rem Dim: n ch to 0`)。 |
| Trace | 与 Record 和 Update 配合使用(`Update Trace`)。 |

开启状态的 softkey 在显示器上带橙色外框:Patch(Patch 显示时)、High、Blind 和 Format。

### 下方按键区

五组按键,从上到下的各排:

| 组 | 第 1 排 | 第 2 排 | 第 3 排 | 第 4 排 | 第 5 排 |
| --- | --- | --- | --- | --- | --- |
| 1 | `Part`, `Cue`, `Record` | `Intensity Palette`, `Focus Palette`, `Record Only` | `Color Palette`, `Beam Palette`, `Update` | `Preset`, `Sub`, `Group` | `Shift`, `Delay`, `Time` |
| 2(数字区) | `+`, `Thru`, `-` | `7`, `8`, `9` | `4`, `5`, `6` | `1`, `2`, `3` | `Clear`, `0`, `.` |
| 3 | `/`, `Mark`, `Sneak` | `Rem Dim`, `+%`, `Home` | `Out`, `-%`, `Trace` | `Full`, `Level`, `Q Only Track` | `At`, `Enter`(双倍宽) |
| 4(单列) | `Select Last` | `Select Manual` | `Select Active` | `Last` | `Next` |

数字键和 `.` 是深色的键。

| 按键 | 作用 |
| --- | --- |
| `Part`, `Cue` | `Cue n Part 1 Time 8` 等;`Cue n Enter` 跳转到某个 cue。 |
| `Record` | `Record Cue 5 Enter` 之类;录制 cue、group、sub 和调色板。 |
| `Intensity Palette`, `Focus Palette`, `Color Palette`, `Beam Palette`, `Preset` | 调色板词(`IP`、`FP`、`CP`、`BP`、`Preset`):`@ CP 1 Enter` 调用,`Record CP 1 Enter` 存储。 |
| `Record Only` | 只录制手动值。 |
| `Update` | 用手动值更新当前 cue(`Update Trace`、`Update Q Only`)。 |
| `Sub`, `Group` | `Sub 3 @ 50 Enter`、`Group 2 Enter`。 |
| `Shift` | 让 Shift 对**下一个键**生效:`Shift` + `Clear` = `Escape`,`Shift` + `Undo` = 重做,`Shift` + `Last` = Select Last。其他键不变,Shift 也会被用掉。 |
| `Delay`, `Time` | cue 延迟和时间(`Record Cue 5 Time 3 / 5` 设置上升和下降时间)。 |
| `+`, `Thru`, `-` | 添加通道、构成范围、移除通道(`1 Thru 10 - 5`)。 |
| 数字键, `.` | 接到正在输入的数字后面(最多 5 个字符,且只能有一个 `.`)。 |
| `Clear` | 命令行非空时撤回上一个按键(或数字的最后一位)。命令行已结束(为空)时取消选择通道。它从不改变舞台。 |
| `/` | 上升和下降时间之间的分隔符,或列表与 cue 之间的分隔符。 |
| `Mark` | `Cue n Mark` 切换 Mark 标记。 |
| `Sneak` | `Sneak Enter` 释放所有手动值(被捕获的除外);`3 Sneak Enter` 只释放这些通道。 |
| `Rem Dim` | 与 softkey 相同:其他所有已亮通道归 0。 |
| `+%`, `-%` | 选中通道的电平加或减 10(等同于把电平轮转 10)。 |
| `Home` | 选中通道的参数归位。 |
| `Out`, `Full` | 电平 0 和电平 100(`@ Full`、`@ Out`)。 |
| `Trace` | 带 trace 地录制或更新。 |
| `Level` | 把所选通道设为 80%(`1 Thru 5 Level Enter`),不需要 `@`。 |
| `Q Only Track` | 命令行为空时,在 Tracking 和 Cue Only 之间切换;已有输入时,把 `Cue Only` 加入命令。 |
| `At` | 命令行里的 `@`。 |
| `Enter` | 执行命令行。 |
| `Select Last` | 把选区与上一个选区互换(`n ch selected`)。 |
| `Select Manual` | 选中所有带手动值的通道(`Manual: n ch`)。 |
| `Select Active` | 选中所有输出大于 0 的通道(`Active: n ch`)。 |
| `Last`, `Next` | 选中上一次所选通道的前一个或后一个通道,在 1-512 内循环;命令行显示 `Chan n`。 |

### 试一试:用键盘设置电平

1. 依次按 `1` `Thru` `1` `0` `At` `Full` `Enter`。命令行显示 `Chan 1 Thru 10 @ Full`,这些通道亮起。
2. 按 `Select Active` 选中亮着的通道,再按 `High` 在查看时把它们全亮。
3. 按 `Escape`,然后在空行上按 `Clear` 释放。
4. 反复按 `Next`,逐个通道地走过去。

## 电平轮(Level wheel)

![电平轮](../images/wiki/doc-deck-wheel.jpg)

电平轮位于掌托右侧的凹槽中,用来提高或降低**所选通道**的电平。

| | |
| --- | --- |
| 滚轮 | 每格让每个选中通道变化 2 %。 |
| 右键 | 上半部分(离你较远)提高,下半部分降低;瞄准得离中间越远,步长越大(1 到 3 %)。按住会重复。 |
| 结果 | 每个通道的 programmer 电平变为当前电平加上步长(0-100)。消息为 `Wheel: n ch @ level`。 |
| 读数 | 一段连续通道为 `Level wheel: Chan 1-10 @ 50`,单个通道为 `Chan 4 @ 30`,零散选区为 `7 chans @ 30`,没有选中时为 `Level wheel: no channels selected`。电平取自第一个通道。 |
| 视觉 | 轮子转动时,鼓面上的凸棱随之移动。 |

`+%` 和 `-%` 键以 10 为步长做同样的事。

### 试一试

用 `1` `Thru` `5` `Enter` 选中通道(或点击图块),然后瞄准电平轮滚动滚轮。观察读数和 Live Table 的变化。

## Grand Master 与 Blackout

它们不在台面上。Blackout 是第 2 页的 softkey(印作 `B.O.`)(Virtual Keyboard 照搬 Eos,没有 `BO` 键);Grand Master 是台面上的推子。

| 控件 | 作用 |
| --- | --- |
| `GM +`, `GM -` | Grand Master 增减 10 %(0-100)。消息 `Grand Master 90%`。读数 `Grand Master: 90%`。 |
| `BO` / softkey `B.O.` | 切换 Blackout:所有强度归 0,直到再按一次。读数 `Blackout: on` 或 `off`。 |

PSD 的底部一行显示 Grand Master(`GM 100%`),以及红色的 `BLACKOUT`。

## 网络下拉菜单(Network dropdown)

下拉菜单是掌托右下角的深色条。它始终以橙色显示 `DMX: <网络>`(或 `DMX: none`),并带一个 `v` 箭头;列表展开时箭头变为 `^`。

| | |
| --- | --- |
| 右键点条 | 打开或关闭列表,列表**向上**展开到台面上:你可以发送的每个 DMX 网络占一行(公共网络,或你拥有发送角色的网络),最多八个。消息为 `Pick a DMX network`,没有可用网络时为 `No DMX network you can send on`。 |
| 右键点某一行 | 选择该网络(`Output network: <名称>`)并关闭列表。如果你无权在其上发送,会提示 `Error: you can't send on that network`。 |
| 读数 | 条:`DMX network: <名称>`(或 `none`)。某一行:`Use network: <名称>`。 |

参见[快速上手](getting-started.zh-CN.md#4-选择网络)。

## 准星读数(Crosshair readouts)

| 瞄准 | 读数 |
| --- | --- |
| 台面推子 | `Fader 3 (Chan 43): 75%` 或 `Fader 3: 75%` |
| 推子选择旋钮 | `Fader selection wheel: Faders 1-40` |
| Bump 按钮 | `Fader 3 bump`(`: on`)或 `Chan 43 flash` |
| Select 按钮 | `Fader 3 select` |
| Master 推子 A、B | `Master A (up): 100%`、`Master B (down): 100%`(手动交叉渐变进行中带 `  manual`) |
| Master 按钮、Stop/Back、Go | `Master`、`Stop/Back`、`Go` |
| 电平轮 | `Level wheel: Chan 1-10 @ 50` |
| 键盘上的按键 | `Key: Record`(它的印刷名称) |
| 网络条、网络行 | `DMX network: <名称>`、`Use network: <名称>` |
| Channels 图块 | `Chan 3: 75`(输出电平) |
| PSD 的 cue 行 | `Cue 2`(它的编号) |
| 标签页、其关闭标记、`+` | `Tab: <名称>`、`Close tab`、`Home: Workspace Layout Menu` |
| softkey | `Softkey: <名称>` |
| Displays 浏览器中的条目 | `Patch [Tab 12]` 等 |
| ML Controls 的页按钮、编码器 | `Encoder page: Color`、`Red: 100%` |
| 列表行或空列表 | `List (scroll to move)` |

隐藏 HUD(F1)时,读数也会隐藏。

## 与 Eos 的差别

按键、softkey 和播放控件都与 Eos 一致。台面上只有两点不同:

- 命令行里 Eos 的 `At` 显示为 `@`。
- 也可以用电脑键盘在命令行上打字;不认识的词会显示 `Do you mean ...?`([命令行](commands.zh-CN.md#用电脑键盘打字))。

上文标有 "not in this version yet" 的按键没有接任何功能,按了没有反应。

## Setup 与 cue 列表补充(Eos 缺口第 3 批)

- **Setup > Manual Timing**(Intensity Up / Down、Focus、Color、Beam;默认 0):手动改动和调色板调用按这些时间渐变。
- **Go To Cue Time / Back Time** 可设为 `[Cue]`(使用该 cue 自己的时间);**Timing Disable Time** 是 Time Disable cue 的时间(默认 0,即切换)。
- **Home Preset / Preheat Preset**(System):Home 和 `Preheat Preset` 通道的值取自一个预设。**Startup Macro / Shutdown Macro** 在控台启动或方块移除时运行。
- **Cue 列表:**`Phantom`(Go 不改变选中的 cue)、Background Priority 1-10(默认 4)和 OOS Sync 在列表的 About 里。
