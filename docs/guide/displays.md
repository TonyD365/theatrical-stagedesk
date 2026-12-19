# The displays

![A monitor](../images/sd1-monitor.png)

The desk has two touch monitors on stands behind the deck. Monitor 1 is on the left and monitor 2 on
the right. Tap with **right-click**, and scroll lists with the **mouse wheel** (see
[Working the controls](desk.md#working-the-controls) for reach, holding and zoom). Both monitors show the
same command line; monitor 2 also has the softkey row under it.

At first, monitor 1 shows the Live Table (tab 1) and monitor 2 shows the PSD (tab 2).

**Find a display fast**

| I want to... | Go to |
| --- | --- |
| Look at levels, select channels | [Channels](#channels--live-table-tab-1) |
| See and run cues | [PSD](#psd-tab-2), [Cues](#cues-tab-16) |
| Set colour, focus, beam | [ML Controls](#ml-controls-tab-5), [Color Picker](#color-picker-tab-27), [Gel Picker](#gel-picker) |
| Store and recall looks | [Palettes and Presets](#palettes-and-presets-tabs-22-26), [Groups](#groups-tab-17), [Direct Selects](#direct-selects-tab-4) |
| Draw a stage plan | [Magic Sheets](#magic-sheets-tab-3-and-magic-sheet-list-tab-14) |
| Patch fixtures | [Patch](#patch-tab-12) |
| Save or open a show | [Browser](#browser-the-cia) |
| Move lights follow a player | [Focus Points and Trackables](#focus-points-tab-43-and-trackables-tab-44) |
| Rearrange the screens | [Tab bar](#tab-bar-and-displays-browser), [Home](#home), [Quick Access](#quick-access) |

Monitor 2 is shorter than monitor 1 (its softkeys and encoders take the space), so its displays show fewer rows and the text keeps the same size. A list that does not all fit scrolls with the wheel and draws a scroll bar at its right edge (the Cue List follows the current cue; the Layout Sheet, Pixel Preview, Custom Direct Select, Output Viewer and About scroll by rows).

## Anatomy of a monitor

From the top of the glass to the bottom:

| Area | What it shows |
| --- | --- |
| **Top bar** | A box with the monitor number, three small layout icons, the show name `(show)*` in the middle, and a clock on the right. The clock is the Minecraft time of day, with 0 ticks shown as 6:00. In Blind and in Patch mode the bar turns dark blue and says `BLIND`. |
| **Display** | The open tab's contents (the rest of this page). |
| **Tab bar** | One box per open tab, then a `+`. See [Tab bar](#tab-bar-and-displays-browser). |
| **Command line** | An outlined box. It starts with `LIVE: `, `BLIND: ` or `Patch Channel: ` and then the line you are typing and a cursor. It is orange, and blue in Blind and Patch. |
| **Message** | At the right end of the command line: the result of the last action, short enough to fit. Errors start with `Error` and are red; other messages are grey. |
| **Softkey row** (monitor 2 only) | Six softkeys across the full width, under the command line. The tab bar on monitor 2 sits one row higher, above the softkey row. |

Tapping the top bar, the message area or empty space does nothing.

### Softkey row

Each cell shows the softkey's name. Tap a cell to press it; the deck's `More SK` key steps through the pages. A softkey that is switched on has an orange
outline: `Patch` while the Patch display shows, `High` while Highlight is on, `Blind`
and `Format`.

| Page | S1 | S2 | S3 | S4 | S5 | S6 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Patch | High | Home | Select Manual | Univ- | Univ+ |
| 2 | Format | Blind | Live | Stop FX | B.O. | Capture |
| 3 | Odd | Even | Reverse | Offset | Rem Dim | Trace |

What each does is listed under [Softkeys and pages](desk.md#softkeys-and-pages).

### Label keyboard

With the computer keyboard the label keyboard does not open: the name is typed on the command line ([Typing with the computer keyboard](commands.md#typing-with-the-computer-keyboard)).

After `Cue 5` `Label` `Enter` (also for a group or a palette), **monitor 1** swaps its display
for a keyboard: a title starting `Label`, a box with the text and a cursor, and five rows of keys
(`Esc`, digits, letters, `Back space`, `Tab`, `Caps`, `Shift`, `Sym`, space, `Enter`). Tap the keys; the deck's digit keys and
`Enter` work too. `Enter` keeps the label, `Esc` (or the deck's `Clear`/`Escape`) cancels, and
a label holds up to 24 characters. `Caps` and `Shift` change the case; `Shift` is used up by one letter.
`Tab` and `Sym` do nothing. When it ends, the display comes back.

## Quick Access

![Quick Access: Magic Sheet over the Channels display](../images/wiki/doc-quick-access.jpg)

Quick Access puts three pop-ups one tap away on either monitor. The icons sit at the top left of the monitor, next to its number.

| Tap | Opens (over the front tab) |
| --- | --- |
| Wand icon | Magic Sheet |
| Beams icon | ML Controls |
| Camera icon | Snapshots |
| The same icon again | Closes the pop-up |
| The `BLIND` label in the top bar | Back to Live |

Setup > Record Defaults has **Auto Playback** (on: a stored cue or sub plays back at once and manual control is released; off: manual levels stay and the cue is loaded and run by hand), **Record Effects In Presets** (off, as Eos; a show from before keeps it on), **Break Nested** and **Update Last Ref** (the Update modifiers; switched off they are not applied) and **Intensity Cue Only** (an intensity update stays in the cue and does not track into the next one; other parameters follow the tracking mode).
Setup > Displays has *Pop-up Magic Sheet* and *Pop-up Nav Lock* for how the pop-up Magic Sheet behaves. See [Magic Sheets](#magic-sheets-tab-3-and-magic-sheet-list-tab-14) and [ML Controls](#ml-controls-tab-5).

## Tab bar and Displays browser

Each monitor keeps up to **6 open tabs**. When you open a seventh, the oldest closes.

| Tap | Does |
| --- | --- |
| A tab | Brings it forward (and scrolls its list back to the top). |
| The `x` at the right end of a tab | Closes it. A monitor with no tab left shows the Displays browser. |
| The `+` after the last tab | Opens the **Displays browser** on that monitor. |
| An entry in the Displays browser | Opens that display on the monitor you tapped, or brings it forward if it is already open there. The browser's own tab closes. |

A tab is labelled `<monitor>.<position> <tab number> <name>`, for example `1.1 1 Live Table`. The
active tab is outlined in orange. ML Controls, Virtual Keyboard and Faders have no position prefix and
use a magenta label when they are not active.

Keys that move between displays:

| Key | Does |
| --- | --- |
| `Displays` | Opens the Displays browser on monitor 1. |
| `Tab` `n` `Enter` | Opens display *n* on monitor 1 (`Tab 0 Enter` opens the browser). The message says `Tab n: <name>`. |
| `< Page`, `Page >` | Previous and next tab on monitor 1, wrapping around. |
| `^`, `Page v` | Scroll monitor 1's list 7 rows up or down. |
| `Live`, `Blind`, `Address Patch`, `About` | Open or toggle tab 1, tab 1 in Blind, tab 12 and tab 29. |

The mouse wheel scrolls the list under the crosshair, 2 rows per notch, on either monitor. A list with
more than 13 rows shows a counter like `1-13 of 120 (scroll)`.

### The Displays browser

The browser is tab 0. It has three columns of entries. Each entry is a coloured icon tile with a small pictogram (grid, faders, wave, bulb, ...) and
`<name> [Tab n]`. The left column is headed `Displays` and the right one `Controls`.

| Left column | Middle column | `Controls` column |
| --- | --- | --- |
| Augment3d [38] | Groups [17] | About [29] |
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

(There is no tab 34.) Aiming at an entry reads `<name> [Tab n]`. The browser scrolls with the mouse wheel and
has a scroll bar.

Most list displays show 13 rows at a time. What a tap on a row does depends on the display; each
section below says.

## Channels / Live Table (Tab 1)

![Channels, tab 1](../images/wiki/doc-tab1.jpg)
![Live Summary with a group selected](../images/wiki/doc-cl-select.jpg)
![Live Table (Format)](../images/wiki/doc-tv-table.jpg)
![Live Summary after `Chan 21 Thru 26 ... At 50`](../images/wiki/doc-cl-live.jpg)

**Open:** it is monitor 1's first display; `Live` opens it; `Blind` opens it in Blind; `Tab 1 Enter`.

**Multi-select:** press `Shift`, then tap channels: each tap adds that channel to the selection, and tapping a selected one takes it out. Shift stays on for further taps until you press another key. This works on every display where you tap channels (Live table and its spreadsheet, Layout Sheet, Pixel Map).

**{Preview} (Live / Blind Summary, not Table):** the `{Preview}` softkey (last Live page, Blind page 6) shows the intensities of another cue under the live values on every tile (small blue number at the left) and `Preview Cue n` in the top left. The line then reads `Preview`; softkeys `{Previous}` (the cue before the current one), `{Pending}`, `[Next]` / `[Last]` (the cue above / below the one in preview; with none yet they act as Pending / Previous) or `Cue 5 Enter` choose the cue. `{Preview}` again, or `Clear`, leaves Preview.

**Table view (as Eos Live/Blind Table):** `Format` in Live switches Summary and Table (in Blind: Summary, Table, Spreadsheet). In Table, intensity-only channels stay tiles; every other fixture gets a table per fixture type, in channel order: the type name, column heads `Ch | Intens | Focus: Pan Tilt | Color: Red Green Blue | Beam: Zoom Gobo …`, one row per channel, values in the Eos colours and palette references, selected rows in gold. Tap a row or tile to select; the wheel scrolls.

**Fader status bar (monitor 2, bottom):** as on Eos (Element 2), the forty faders the Fader Mode switch puts on the deck, two rows of twenty, under the softkeys. Channel mode (Channels 1-40 / 41-80 / 81-120): `Ch n`, the channel and its fader level. Fader mode: the fader number, the submaster label (`Sub n Label`), the level as a bar and in percent; additive subs framed yellow, inhibitive subs red, empty faders grey. The SD-1's faders are not motorised: a fader that is not at its level yet (after a page change, or a level set from the keypad) shows the Eos match arrow at the right of its percent, **up** when the level is above the fader (raise it to match) and **down** when below (lower it). The fader takes over once it reaches or passes the level (see [Fader match](desk.md#fader-match-not-motorised)). The PSD Fader Display also draws the fader's own position as a thin grey line beside the cap, with the same arrow.

![Fader status bar: faders 2 and 10 not matched](../images/wiki/doc-fsb-match.jpg)

**Mouse on the monitors (as on Eos):** left click on a monitor clicks the screen whatever is in your hand (it never breaks the desk); right click elsewhere presses like left click. **Tab tools menu** (as Eos): the gear left of the tabs, or right-click / double-click a tab, opens it above the tab: Close Tab and Replace Tab (grey for Tab 1 Live and Tab 2 PSD, which cannot be closed), Close All Tabs But This, Close All Tabs, Reset Columns (grey: columns here have fixed widths), Lock Frame (new tabs no longer open on this monitor unless picked in the browser), Open New Tabs In This Frame, Zoom Out / Zoom In (Live: 30, 25, 20, 15 or 10 tiles a row). On the Live tab the last row ("Live Summary >") opens the Live / Blind configuration: Suppress Target Status Bar, MC Line Wrap, Suppress Target Labels, Show Reference Labels, Group Channels By 5, High Contrast, the 100 Channel Display Mode (off, 5x20, 4x25), Reset to Default, Set Current as Default, Reset to Eos Default. A click outside closes it. **Frames.** The tab tools menu has `Frames: ...`; each press steps through 1 Frame, 2 Columns, 2 Rows, 4 Frames, 3 Columns, 1 + 2 Frames, 9 Frames and 16 Frames. Each frame has its own tabs and its own active tab: the tab bar of the monitor shows the tabs of the frame in focus (gold border), and a tap in another frame puts that frame in focus. A new frame shows the Displays browser. Each frame lays its tab out at the frame's real size (as Eos does): lists and sheets show as many rows as fit, text keeps its normal size, and what is too wide for a narrow frame is cut at its edge. Taps work in every frame (a tap in another frame puts it in focus). **Lock Frame** belongs to the frame in focus (it keeps its tabs); **Open New Tabs In This Frame** sends displays opened by keys and commands to that frame, even if another one has focus. Joining frames keeps their tabs in the first frame. Frames are saved with the show. A monitor has up to 16 frames. The menu step `Frames: ...` cycles 1 Frame, 2 Columns, 2 Rows, 4 Frames, 3 Columns, 1 + 2 Frames, 9 Frames and 16 Frames; `Split Frame: Columns / Rows` halves the frame in focus, `Merge Frame` joins it with the neighbour that shares a whole edge with it (the tabs of both stay), and `Left / Right / Top / Bottom Edge In / Out` move an edge of the frame in focus by a twentieth of the screen (every frame on that edge moves with it). The layout is then "own" and is saved with the show. **Shift + right click** on a monitor opens the screen view: the camera moves square in front of both monitors and the mouse pointer is free; left / right click and the wheel work on the screens; **Esc** leaves it. To break the desk, left-click its deck (keys, faders): the first click shows a warning, a second within one second breaks it.

**Blind (as Eos):** `Blind` opens the selected cue (else the active one) as the Blind target; the top bar and command line turn blue and nothing reaches the stage. `Cue 3 Enter`, `CP 4 Enter` (any palette or preset) or `Sub 2 Enter` open another target; `Next` / `Last` on an empty line step through targets of the same kind. Levels, `At + n`, `At Enter` (remove the data), palette references, ML Controls and the encoders all edit the target. Values show in the target's colours (a cue: moves blue / green, tracked magenta, blocked white). `Format` in Blind adds the spreadsheet: one row per cue, the channels across. `Data` latches the values behind palette references ("Data Latched"). `About` with a channel selected opens About Channel on monitor 2 (type, address, level, where it comes from, every parameter). Live tiles also show `R` (a manual value over the cue's palette reference), `I` (held down by an inhibitive sub), `s` (shielded: held by an Exclusive sub that is up), `c` (a color path, red by hand / blue in the cue), `t` / `A` / `M` (discrete time, assert, mark) and values still fading in a lighter shade.

**Group List (Tab 17):** opening it puts the command line in `BLIND: Group n` (blue), as on Eos. `Group 4` Enter picks group 4 (or starts it), then `7 1 Thru 8 2` Enter puts those channels in, in the order typed. `+ 39` Enter adds a channel at the end, `- 39` Enter removes it, `11 {Insert Before} 7` Enter moves 11 in front of 7 (`{Insert After}` behind), `7 Delete` Enter takes 7 out, `{Reorder}`, `{Reverse}` and `{Random}` Enter reorder the group, `Label` names it. `Format` switches the list between the stored order and numeric order. Tap a row to pick that group.

**Summary layout (as Eos Live Summary):** 20 tiles a row in groups of five; the mouse wheel scrolls through all 512 channels (or the ones Flexi shows), and the title line counts them (`1-120 of 512`). Each tile has the channel number in a grey strip (bright when patched, dim when not; a selected channel gets a **gold outline**), the intensity in a black band (`FL` is full, a palette reference shows as `IP 1`), and, for fixtures with more than intensity, three rows for Focus, Color and Beam: the value when the category agrees, `+` when its parameters differ, or the palette reference (`FP 2`, `CP 3`, `BP 1`). Rows of intensity-only channels are short. Value colours follow Eos: red manual, blue up from the previous cue, green down, magenta tracked, yellow from a submaster, grey default. `P` marks a parked channel, a yellow `C` a captured one, and a vertical line marks a gap in the channel numbers. The top line shows `Tracking` and, while any channel has manual data, a red `Manual Channels`; the top right names the view and Flexi state (`Live Summary Manual`). Under the tiles, the target status bar shows the current cue as Eos does: Cue | Int Up, Int Down, Focus, Color, Beam | Dur | M B A P Mv R | Fw/Hg, Link, Loop, Curve, Rate | Label | FX.

The level in the tile is the output, `Full` at 100, and nothing when the channel is dark. The
**colour of the number says where it comes from**:

| Colour | Meaning |
| --- | --- |
| Red | A manual value from the programmer. |
| Yellow | A submaster is higher than the channel's own level. |
| Magenta | Tracked from an earlier cue (the current cue does not set the channel). |
| Green | Lower than in the previous cue. |
| Blue | Set by the current cue (also used when no cue is current). |

Above the tiles, at left: `Tracking` or `Cue Only`; in the middle in Blind: `BLIND: Cue 1/2`; at right
while Highlight is on: `Highlight`.

Under the tiles is the **cue strip**: `List n` and a row of 16 column heads (Cue, Int Up, Int Down,
Focus, Color, Beam, Dur, M B A P, Fw/Hg, Link, Loop, Curve, Rate, Label, FX, Execute). For the current
cue it fills in the cue number, up and down times, delay (under `Dur`), `M`, follow or hang
(`F2.0` / `H2.0`) and the rate (`%`). The other columns stay empty.

**Spreadsheet layout:** after `Format` (key or softkey) the title becomes `Live: Channels
(Spreadsheet)` (`Blind:` in Blind). It has 512 rows with the columns Chan, Int, Pan, Tilt, Red, Grn,
Blue, Focus, Gobo, Type. In Blind, Int shows the blind cue's tracked level instead of the output.

**Tap:**

| Where | Does |
| --- | --- |
| A tile (`grid`) | Selects that channel: it replaces a plain selection on the command line, or is added to a command in progress (`@ 50`, `Record`, and so on). The tile outlines at once. |
| Hold right-click and move across tiles | Selects a range: the command line becomes `Chan a Thru b`. |
| A spreadsheet row (`drow`) | Clears the line and selects that channel. |

**Blind** opens this display on the next cue without changing the stage; `1 @ 50 Enter` in Blind
edits that cue (`Blind: Cue 1/2 1 ch @ 50`). `Live` returns to the stage.

**Related:** `Format`, `Blind`, `Live`, `High`, `Park`, `Capture`; see [Commands](commands.md).

## PSD (Tab 2)

![PSD, tab 2](../images/wiki/doc-tab2.jpg)
![Split PSD, status panel above a shorter list](../images/wiki/doc-psd-split.jpg)
![Fader Display format](../images/wiki/doc-psd-faders.jpg)

**Open:** it is monitor 2's first display; `Tab 2 Enter`.

**Alert column (Cue Alerts):** after the Ext Links column. It shows the cue's learned alert time; after a manual `Go` of that cue it counts down to the next expected `Go` (white, gold under 5 s, green at 0), and while `Learn Alert Time` is on it counts up in red. Set it with `Cue n Alert Time t` or learn it with `Learn` `{Learn Alert Time}`: the time between two manual `Go` presses of the list is stored in the cue that was run first. A follow / hang is not a manual `Go`, and a cue with follow / hang has no alert.

![Expanded Cue List as on Eos](../images/wiki/doc-psd-eos.jpg)

**Layout:** the *Playback Status Display* in the Eos *Expanded Cue List* format: the cue list on the master
playback, the rows that fit, following the current cue. At the top: `Cue List n`, `Tracking` or `Cue Only` in
the middle, and the master type (`Proportional`) at the right. A second header row has the group titles:
`LTP` (or `HTP`, the list's mode) over the flag columns and `Analog TX/RX  OSC TX/RX` over Fw/Hg to Rate.
The columns, in Eos order: Cue | Int Up, Int Down | Focus, Color, Beam | Dur | M, B, A, P, M/V, R | Fw/Hg,
Link, Loop, Curve, Rate | Label | Scene | FX | Ext Links (Ext Links: Execute macro / cue / snapshot, effect overrides, the Show Control time). Notes comes after Ext Links, past the right edge (hidden by default on Eos too). The body is a set of dark rounded panels with a grid line between
columns.

- **Cue:** big white numbers; `>` marks a cue fired by the follow or hang of the cue before.
- **Int Up, Int Down:** a rounded box. When the up and down times are the same, one box spans both
  columns with one value; when they differ, each column has its own box. `+`: discrete channel times;
  `Man`: the master faders run the cue; `TD`: Time Disable. A delay shows small above the box.
- **Focus, Color, Beam:** a value only when the category has its own time in the cue (blank otherwise).
- **Dur:** the cue's total time (a countdown while it runs, with PSD Time Countdown).
- **M:** `M` mark (`m` AutoMark). **B:** `B` cue block, `b` channel block, `I` intensity block, an
  underlined `b` an AutoBlock the desk applied. **A:** `A` cue assert, `a` channel assert, `*` AllFade.
  **P:** preheat. **M/V:** `L` live move, `D` dark move, `+` both. **R:** release (always empty here:
  StageDesk removes released data instead of masking it).
- **Fw/Hg:** `F` follow or `H` hang time. **Link, Loop, Curve, Rate:** as set on the cue.

Colours: the **current cue** has its number in a yellow pill and its row on a lighter band (red while it
fades); a selected cue has a gold outline; `pending` marks the next cue. With no cues it says
`No cues. Record Cue 1 Enter`.

At the bottom is the **Master strip**, as on Eos: `Master:` with `List n:` and the master level in yellow
(`100%`), and on the right the playback bar: the current cue in yellow and the next cue beside it.

**Formats.** `Format` with the PSD in focus steps through three formats: *Expanded Cue List* (the list above), *Split PSD* (a status panel above a shorter list) and *Fader Display* (the status panel above the faders of the page, with `<` `>` arrows to change page). Tapping the status panel, or Setup > Displays: PSD Time Countdown, turns the Dur cell of a running cue into a countdown (`-x.x`).

Quick Access: see [Quick Access](#quick-access).

**Tap:** a cue row puts `Cue n` on the command line (it adds `Cue` first unless it is already last).

**Related:** `Go`, `Stop/Back`, `Record Cue n`, `Cue n Time`, `Show Control` (Tab 11).

## Magic Sheets (Tab 3) and Magic Sheet List (Tab 14)

![Layout Sheet, tab 3](../images/wiki/doc-tab3.jpg)
![A Magic Sheet with its objects](../images/wiki/doc-magic-sheet.jpg)
![Magic Sheet on monitor 2](../images/wiki/doc-m2-sheet.jpg)

**Sheets (K1).** The desk keeps up to 99 Magic Sheets. `Magic Sheet n Enter` opens sheet n on the focused monitor (a new sheet starts empty; sheet 1 holds every channel), `Magic Sheet n Label` + `Enter` names it (the title shows the name), `Delete Magic Sheet n Enter Enter` removes it (the last one is only emptied). The Magic Sheet List (tab 14) lists the sheets with their labels and the number of objects; tap a row to open that sheet. The stage plan is kept per sheet: channels, objects and their looks.

**Layout:** a `Stage` line, then the cells (15 across, staggered by half a cell, 8 rows at a time, the wheel scrolls). A channel is a lamp coloured by its output; yellow outline when selected. Tap the title to switch edit mode (title in gold, dotted cell corners).

**Objects (K2).** In edit mode type the target on the command line and tap a cell: `Group 5`, `CP 3`, `IP`/`FP`/`BP n`, `Preset 2`, `Macro 1`, `Cue 4`, `Sub 2`, `Effect 1`, `Snapshot 2`, `Magic Sheet 3`, `Fader 4` (the bump button of that fader), `Pixel Map 1` (opens the Pixel Preview), `Button <key>` (any console key, for example `Button Home`), `Softkey 1`-`6` (the n-th softkey of the page in force) and `Command` (tap the cell, type the words of the keys on the keyboard and Enter; `@` is At). `Label` and a cell makes a text. A tap on an object in Live does what its key does (a group selects, a palette applies, a snapshot recalls, a Magic Sheet button opens that sheet, a command types its words). Tap an object in edit mode to pick it up, then an empty cell to move it; `Delete` and a cell removes it. A picked-up object takes `Obj Size w / h` (1 to 6 cells across and down; the cells it covers are all taps on it, and it refuses a size that does not fit), `Obj Shape` (0 rectangle, 1 tab, 2 inset), `Obj Font` (1 small, 2 normal, 3 large text) and `Obj Color` (0 the kind's own colour, 1-8 red, orange, yellow, green, cyan, blue, magenta, white).

**Editor (K3).** `Quick Layout Enter` puts every group, palette, preset, macro, snapshot and sub that has content into the free cells, in order; `Quick Target Group 1 Thru 5` and a tap on a cell lays those targets out in a row from that cell. Objects always sit on the cell grid (snap is always on); the wheel pans the sheet. The tab tools menu has Zoom, which scales the cells (columns beyond the view are panned with the arrows).

**Layout tools (batch 5b).** Edit mode has a fourth softkey page: `Line` (a line of three cells; wider than tall it runs across, taller than wide it runs down) and `Box` (an empty frame, two by two) lie behind the other objects, so targets can sit inside a box or on a line; any cell of one picks it up, `Obj Size` and `Obj Color` change it, and Live does not tap them. `Array 4 Enter` copies the picked-up object four times to the right, `Array 4 / 3 Enter` makes a grid of four across and three down, each a size apart (copies that do not fit are left out). `Align 1 Enter` moves the picked-up object into the row of the first object on the sheet, `Align 2` into its column. Channel objects, text, sizes, shapes, fonts and colours work as before; everything is saved with the show. **Free positions, groups, background.** `Obj Position 3 . 5 / 2 . 2 Enter` (page 5) puts the picked-up object, or the selected channels, anywhere on the sheet: x across and y down in cells from the top left, in tenths; `Obj Position` alone puts it on the nearest cell again, and tapping a cell moves it back to the grid. `Obj Group 2 Enter` puts the picked-up object into object group 2: objects of one group move together (by `Obj Position` or by tapping a cell). `Obj Group 0` takes it out. `Background Enter` lists the `.png` pictures in `config/stagedesk/magicsheets` (in the game folder, on the server and on the player's computer); `Background 2 Enter` draws the second one behind the objects of the current sheet (fitted to the sheet's width, drawn as a real picture at full resolution and in true colours); `Background 0` takes it away. The sheet keeps the picture's name with the show.

![Magic Sheet in edit mode](../images/wiki/doc-ms-edit.jpg)

**Open from:** the Magic Sheet List (tab 14); `Tab 3 Enter`.

## Direct Selects (Tab 4)

![Direct Selects, tab 4](../images/wiki/doc-tab4.jpg)
![Direct Selects: gold buttons are active for the selection](../images/wiki/doc-ds-gold.jpg)

**Layout:** three banks side by side. Each has a type button at its top (for example `Groups`), a grid of three columns of buttons, and a pager (`<` page `>`). By default the banks show Groups, Color Palettes and Presets. Unused
slots are blank. A button that is on the command line or running shows lit.

**Tap:**

| Where | Does |
| --- | --- |
| A bank's type button | Cycles what the bank shows: Groups, Color Palettes, Presets, Intensity Palettes, Focus Palettes, Beam Palettes, Channels, Macros, Effects, Submasters, Snapshots, Magic Sheets, Custom. |
| A button | Types and runs that item's command: `Group n Enter` selects the group, a palette is recalled with `CP n Enter`, `Chan n Enter`, `Macro n Enter` or `Effect n Enter`. A Submasters button selects the sub's channels (like a fader's Select). A Snapshots button recalls the snapshot, a Magic Sheets button opens the sheet. A **Custom** button runs the command put on it: put a target on the command line, press `Record` and tap the button (`Group 5 Record` + tap): groups, palettes, subs, macros, snapshots, magic sheets, cues and effects can be put there; an empty button follows the last one. `Record` and a palette, group or snapshot button records to it. A group button tapped while the line ends in `+`, `-`, `Thru` or `At` goes on the line without Enter, so the line can go on (`Group 1 + ` tap `Group 2`, `Enter`). |

Buttons are listed in numeric order; the pager arrows turn the pages of a bank. **Custom Direct Selects (Tab 39)** shows its buttons as eight columns of tiles with a scroll bar.

## Framing shutters, animation wheel and prism rotation

As on Eos, each of the four shutters (A top, then B, C, D clockwise) has **Thrust** (how far the blade is in the beam, home 0 = out) and **Angle** (home 50 = straight), and **Frame Rot** turns the whole assembly (home 50). They are in the Shutter category, with Strobe. **Prism Rot**, **Animation** and **Anim Rot** are in Image (home 0). All of them record, update, home, sneak and go into Beam palettes and presets like any other parameter.

- **Encoder pages:** there are four encoders. When a category has more parameters for the selected fixture, press the category key again for the next page; the key shows `1/3` and so on.
- **Shutter controls:** with a fixture that has framing shutters selected, press **Shutter** in the category row. ML Controls opens with a graphic of the beam and its four blades. Tap inside it to push the nearest blade to that depth. Tap left or right of a blade's letter (`<  A  >`; for B and D, the two halves of the margin beside the blade) to turn that blade by 5 %. **Thrust Home** takes all four out, **Angle Home** squares all four, **A>D** puts the four Thrusts on one encoder page and the four Angles on the next.
- **Selective store:** the **Shutter** softkey (on the page with Intensity, Focus, Color, Beam) limits a Record to the Shutter category.
- What the light does with these values is up to the fixture: a fixture with two insertions per blade gets them worked out from Thrust and Angle (see [Fixture profiles](fixture-profiles.md)). Eos's Pair AC / BD / All, Inverse and Exceed Limits buttons are not in StageDesk yet.

## ML Controls (Tab 5)

![ML Controls, tab 5](../images/wiki/doc-tab5.jpg)
![ML Controls for a selected spot](../images/wiki/doc-ml-spot.jpg)
![ML Controls: Form folded open](../images/wiki/doc-ml-spot-form.jpg)

**Open:** from the browser or `Tab 5 Enter`. It appears as a "pop-up" tab (magenta, no number prefix).
Laid out like Eos's ML Controls tab.

**Layout:** the title shows the first selected channel and its fixture type. Down the left are the **category
keys** `Intens`, `Focus`, `Color`, `Form`, `Image`, `Shutter` (grey when the selection has none of that category), then
`Home` (⌂) and `AllNPs`. To their right every category the selection has is a block, the blocks flowing over two rows:

- a **header column**: the category name, its Home (⌂), and its extra keys: Focus has `Invert Pan`, `Invert Tilt`,
  `Center`; Color has `Open White` and `Gel` (opens the Color Picker);
- a **tool**: Focus has the Pan/Tilt grid (a cross for each selected fixture, the first in orange; ⌂ and `Flip` under
  it), Color the color picker (hue across, saturation up), Image the gobo select (open and gobos 1-7);
- one **fader strip** per parameter: name, value (red when it is a manual value), ⌂, `Max`, the fader, `Min`.

| Category | Parameters |
| --- | --- |
| Intensity | Intensity |
| Focus | Pan, Tilt |
| Color | Red, Green, Blue |
| Form | Zoom, Iris, Edge, Frost |
| Image | Gobo, Gobo Rot, Prism |
| Shutter | Thrust A, Angle A, Thrust B, Angle B, Thrust C, Angle C, Thrust D, Angle D, Frame Rot, Strobe |

In the Shift + right-click screen view, the Pan/Tilt grid and the fader strips can be dragged (see [Working the controls](desk.md#working-the-controls)).

As on Eos, *Focus* is pan and tilt; the beam size is *Zoom*. Every fixture with intensity has a **Strobe**, and
every fixture with a zoom an **Iris**: when the fixture has no such DMX channel (Theatrical's lights), the desk makes
it itself: Strobe flashes the intensity (1-10 a second), Iris narrows the zoom. The library's **Spot 14ch** and
**Wash 9ch** send every parameter on DMX.

**Theatrical: Extra Lights:** the library has profiles for the Extra Lights lights, each in the mod's own modes (for example *Mac Vip*, `7ch - Standard` and `10ch - Extended`). Pick the profile whose mode matches the mode set on the light, and patch it by the footprint shown. See [Fixture profiles](fixture-profiles.md).

**Tap:**

| Where | Does |
| --- | --- |
| A category key | Starts the view at that category (when the blocks don't all fit) and makes it the encoder page. |
| ⌂ on the rail | Homes every parameter of the selected channels and takes their intensity out. |
| `AllNPs` | Shows every category and parameter, whatever is selected. |
| ⌂ in a header | Homes that category (Intensity: out). |
| A fader strip | ⌂ its home value, `Max` 100, `Min` 0, the fader the value where you tap. |
| The Pan/Tilt grid | Pan across, tilt up. |
| The color picker | Hue across, saturation up (full brightness). |
| A gobo | Selects it. |


## Effect Status (Tab 6)

![Effect Status, tab 6](../images/wiki/doc-tab6.jpg)

**Title:** `Effect Status (tap to stop)`. **Columns:** Effect, Type, Source, Chans, Rate, Size, Shape, Running
(seconds). One row per running effect.

**Tap:** a row stops that effect run (`Effect n stopped`). `Stop FX` (softkey, page 2) stops every effect.

## Virtual Keyboard (Tab 7)

![Virtual Keyboard, tab 7](../images/wiki/doc-tab7.jpg)

**Layout:** a copy of the Eos virtual keyboard, scaled to fit the display (it fits both monitors). From the left: the master fader pair (A and B, with their percentages, a `CL 1` box) with the load, stop and go buttons under it; `Release`, `Load`, `Assert`, `Spread`, `Off`, `Filter`, `Freeze` and `Timing Disable`; then the key blocks of the Eos face panel (`Snapshot`, `Fader`, `Macro`, `Delete`, `Path`, `Effect`, `Part`, `Cue`, `Record`, the palettes, `Preset`, `Sub`, `Group`, `Shift`, `Delay`, `Time`; the softkeys `Hold`, `Execute`, `Manual`, `Properties`, `Query`; the digit pad with `Thru`, `+`, `-`, `Clear`; `Label Note`, `Offset`, `Mark`, `Sneak`, `Rem Dim`, `+%`, `-%`, `Home`, `Out`, `Trace`, `Full`, `Level`, `QOnly Track`, `At` and a wide `Enter`; `More SK`, `Park`, `Capture`, `Select Last/Manual/Active`, `Last`, `Next`; `Live`, `Blind`, `Stage`, `Displays`, `System`, `Undo`, `Scroll Lock`, `Escape`, the page keys, `Tab`, `Flexi`, `Time`, `Format`, `Expand`, `Data`). Each key shows its name with the small keyboard shortcut in its lower right corner. Blank keys stay blank, as on the real keyboard. A pop-up tab (magenta). `Keyboard Shortcuts` bottom right is a label only.

**Tap:** presses that key as if on the deck. The stop box sends `Stop/Back`, the play box `Go`; drag a master fader to set it. Keys StageDesk does not run yet (for example `Fader`, `Stage`, `System`, `Load`, `Spread`, `Off`, `Filter`, `Freeze`) answer "not in this version yet".

## Effect Channels (Tab 8)

![Effect Channels, tab 8](../images/wiki/doc-tab8.jpg)

**Title:** `Effect Channels (tap to stop the effect on that channel)`. One row per channel an effect runs on, with columns `Chan`, `Effect`, `Type`, `Param` and `Now` (the channel's live level).

**Tap:** a row stops that effect on that channel only (`Effect n stopped on channel c`); the effect keeps running on its other channels.

## Pixel Maps (Tab 9) and Pixel Map Preview (Tab 10)

![Pixel Maps, tab 9](../images/wiki/doc-tab9.jpg)
![Pixel Map Preview, tab 10](../images/wiki/doc-tab10.jpg)

**Pixel Maps** is a list with columns `#`, `Map`, `Channels`, `Size`, and one row: `1  Desk map  1-512  15 x 35`.
Tapping the row opens the preview on the same monitor.

**Edit:** tap the title bar to switch edit mode on (`[EDIT: select, tap a cell]`). In edit mode, select a channel and tap a cell to move it there; the channel already in that cell swaps places. Tap the title again to finish. The Layout Sheet (tab 3) is edited the same way. Positions are saved with the desk.

**Pixel Map Preview** (`Pixel Map Preview: Map 1`) shows one cell per channel (512) as a grid 15 across, 8 rows at a time (the mouse wheel scrolls) of coloured cells,
each in the channel's live colour (RGB fixtures) or white, scaled by its level. **Tap** a cell to select that
channel (`grid`; hold and move for a range).

## Show Control (Tab 11)

![Show Control, tab 11](../images/wiki/doc-tab11.jpg)

**Title:** `Show Control: real time clock (tap to change the trigger time)`. **Columns:** Cue, Trigger,
Label; one row per cue of the current list.

**Tap:** a row steps the cue's trigger through `-` (off), `06:00 (morning)`, `12:00 (noon)`, `18:00 (dusk)`,
`19:00 (night)`, `00:00 (midnight)`, `05:00 (dawn)` and back to off. The times are Minecraft time of day
(0 ticks is 6:00). When the day time passes a trigger, that cue goes (`Show control: Go Cue 1/2`). The set
time also shows in the PSD's Timecode column.

## Patch (Tab 12)

![Patch, tab 12](../images/wiki/doc-tab12.jpg)
![Patch by Channel](../images/wiki/doc-patch-chan.jpg)
![Patch by Address (Format)](../images/wiki/doc-patch-addr.jpg)

**Open:** `Address Patch` key (toggles), softkey `Patch`, `Tab 12 Enter`, or the browser. While the Patch
display is showing on either monitor the desk is in **patch mode**: the top bar and command line are blue,
the command line says `Patch Channel:`, and typing a command patches. The line is cleared when the mode
changes, with the hint `Patch: Chan n @ address Enter`. `Live` leaves patch mode and closes the display.

**Layout:** `Patch`, with the columns `Chan`, `Address`, `Type (tap)`, `Label`, `Output`, `Attributes` and `Text` (512 rows). Address reads
`universe/start-end`, such as `1/101-104`, or `-` when not patched. Output is the DMX value now sent (`!` in front when the address overlaps another channel). Attributes holds the preheat setting. **Text 1-10 (P19):** every channel has ten free text fields (rack, circuit, owner ...): `Chan 5 Text 3 Enter` (softkey `Text`, page 3 in Patch) opens the keyboard for field 3, Enter keeps it, empty text clears it. The first filled field shows in a `Text` column of the Patch list (`3: Rack A +1` when others are filled too); the output of every address is the `Output` column of Patch by Address (`Format`). Interface columns are not in this version.

**Commands:** `1 @ 101 Enter` sets channel 1's address (1-512); with a range, consecutive addresses are given
(`1 Thru 4 @ 101 Enter` gives 101-104); `@ Out Enter` unpatches. `Univ-` and `Univ+` choose the universe.

**Tap:**

| Where | Does |
| --- | --- |
| The Type column (`drow`, about x 10-22) | The Type column (`drow`, about x 10-22) | Opens the **fixture type picker** over the display: every fixture in the library (Dimmer, LED Fresnel, LED Panel, Moving Light, Moving Wash, Spot 8ch, RGB 3ch, ...) with its channel count, the current type highlighted. Tap an entry to set it (the message is `Chan n: <type>`; a type that overlaps neighbours leaves their addresses alone and the message says how many it overlaps; the Output column shows `!` on the overlapping addresses), `Close` or a tap outside to leave it unchanged. A long list has a scroll bar on the right (tap above or below the thumb to page, or use the wheel). In Patch by Address, tapping a part's address picks that part's type. `Chan n Type m Enter` on the command line still works. |
| Any other part of a row | Selects that channel and adds it to the command line. |

See [Getting started](getting-started.md#5-patch).

## Effects (Tab 13)

![Effects, tab 13](../images/wiki/doc-tab13.jpg)

**Title:** `Effects (tap a field to change it)`. **Columns:** `#`, `Type`, `Pattern`, `Param`, `Size`, `Cycle`, `Steps`.
Six effects come preset:

| # | Type | Pattern | Param | Size | Cycle | Steps |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Relative | Sine | Intensity | 50 % | 2.0 s | 4 |
| 2 | Relative | Circle | Pan | 30 % | 4.0 s | 4 |
| 3 | Step | - | Intensity | 100 % | 2.0 s | 4 |
| 4 | Absolute | - | Color | 100 % | 3.0 s | 3 |
| 5 | Relative | Ramp | Intensity | 100 % | 1.0 s | 4 |
| 6 | Relative | Square | Intensity | 100 % | 0.2 s | 4 |

The Pattern column only shows for *Relative* effects and reads `-` otherwise.

**Tap** the field you want to change:

| Column | Tap does |
| --- | --- |
| `#` | Adds `Effect n` to the command line (`Enter` then runs it on the selection). |
| `Type` | Step, Absolute, Relative: *Step* (channels take turns at full), *Absolute* (a parameter steps through set values), *Relative* (a wave added to the channels' own values, spread across them). |
| `Pattern` | Sine, Ramp, Square, Circle. |
| `Param` | Intensity, Pan, Tilt, Red, Green, Blue, Focus, Gobo, Color (steps R/G/B together). |
| `Size` | Adds 25 % (100 % wraps to 25 %). |
| `Cycle` | Doubles the cycle time (0.5, 1, 2, 4, 8 s), then returns to 0.5 s. |
| `Steps` | 2 to 8, then back to 2. |

**Related:** `Effect n Enter` runs, `Effect n Out Enter` stops, `Stop FX`, Effect Status (Tab 6).

### The effect editor (F3, F4, F5, F7, F12)

`Effect n Enter` with no channels selected opens the editor on effect n (creating it when it is new); `{Done}` leaves it. The softkeys change to the editor's. `Type k` sets the type: 1 Step, 2 Absolute, 3 Relative, 4 Linear, 5 Focus, 6 Color. Linear, Focus and Color are Relative forms (Focus moves Pan and Tilt along the pattern; Color runs through the colours).

**Step chart (F3).** One row per step: `Step n` selects the row (`Step 4` adds it when the chart has three; `Step 2 {Insert Before}` and `Step 2 Delete` insert and remove). Then name the fields on the same line: `Step 2 Chan 1 Thru 3 Param 0 Step Time 2 In Time 0.5 Dwell 1 Decay 0.5 On State 100 Off State 0 Enter`. `Chan` is the position of the channel in the effect (1 is the first channel it runs on; no `Chan` = all of them). Step Time is the time to the next step, In the fade in, Dwell how long it holds (0 = until the step time is over), Decay the fade out to the Off state. A channel rests at the Off state of the first step that names it until that step starts. The chart repeats; Scale (the list's Size) scales the swing. Param is 0 Intensity, 1 Pan, 2 Tilt, 3-5 Red Green Blue, 6 Zoom, 7 Gobo, 8 Color. Tap a cell of the chart to step through common values.

**Absolute chart (F4).** The same rows: each row moves its parameter to its Level in its Time (the In Time key), after its Dwell, and holds until the next row; the last row goes on to the first again. A level is a number, a variable or a palette (`Step 2 Level CP 3`): the channel's values in that palette.

**Variables and the background value (F12).** Ten variables per effect (`Variable 3 At 70`, or tap the Var rows). On, Off and Level can be a number, `Variable 3`, or relative to the channel's value without the effect (the background): nothing = the background, `+ 20`, `- 20`, `/ 2` (`On State + 20` = background plus 20).

**Pattern graphs (F5).** Relative effects have a graph of 32 points (-100 to 100) drawn in the editor. The tools make it a Custom pattern: `Form n` (0 sine, 1 ramp, 2 square, 3 triangle, 4 ramp down), `Scale %`, `Size %` (the peak), `Gamma g`, `Rotate %`, `Smooth n`, `Mirror`, `Subdivide n` and `Draw p At v` (point p). On a Focus effect the graph is pan, and tilt follows a quarter cycle later; Figure 8 is a built-in focus path next to Circle.

**Attributes (F7).** Tap Attributes to step through them. *Continuous Run* keeps the effect running past its Duration and through the cues of a list that do not mention it (only a Stop FX stops it); *Repeat on Go* starts it again from the beginning each time a cue that runs it is played (otherwise it is left running); *Random Rate* gives each channel its own speed. *Build* keeps a step's channels at their on state until the cycle starts over (on a chart: the step's channels stay on after its step time); *Break Mode* scrolls a spot across a static background: the channels do not wait for each other, one fades out while the next fades in (on a chart the Dwell is ignored); *Bounce Channels* runs the channel order forward, then reverse, on alternate passes; *Forward* runs in the programmed direction (it switches Reverse off, and Reverse switches it off).

**Effects in cues, subs and presets (F13).** What records an effect keeps its own *copy* of the effect's settings (type, pattern, size, cycle, chart, variables), so editing the effect in the effect list afterwards does not change a cue, sub or preset recorded earlier; a running effect started by one of them plays that copy (and is saved with it). `Copy To` / `Move To` of a sub or a preset carries its effects (each gets a list of its own); `Delete Preset` takes them out. **Delay and part:** `Effect 3 Delay 2 Enter` gives the running effect a delay by hand (no time removes it), recorded with the next Record; `Cue 5 Effect 3 Delay 1.5` and `Sub 2 Effect 3 Delay 1` change it in what is recorded (`Cue 2 / 5 Effect 3 Delay 1` for another list); `Cue 5 Effect 3 Part 2` puts the effect in a part of the cue (it must exist; `Part 0` takes it out), and an effect in a part also waits for that part's delay. Effect Status shows `delay n s` in the Running column until the delay is over.

## Magic Sheet List (Tab 14)

See Magic Sheets (Tab 3): the list has `#`, `Label`, `Objects` and `Open`; tap a row to open that sheet.

## Submasters (Tab 15)

![Submasters, tab 15](../images/wiki/doc-tab15.jpg)

**Columns:** `Sub`, `Label`, `Level`, `Mode`, `Chans` (channels it holds), `Button`, `Up`, `Dwell`, `Down` (bump
times), `Pri` (priority), `HTP` (HTP or LTP), `Ex` (Exclusive); 999 rows. Tap `Pri` to change the priority, `HTP` to
switch between HTP and LTP, and `Ex` to turn Exclusive on or off.

**Label:** as on Eos, `Sub 3 Label` `Enter`, type the name on the keyboard display, `Enter`. The name shows here, in
the Fader List, on Direct Selects and above the fader on the Faders display.

**Tap:** the **Chans** column (about x 22-29) assigns the current selection to that fader, each channel at its current level (full where it is at zero), replacing what the fader held (`Fader n: k ch assigned`). The **Mode** column (about x 14-22) toggles Additive / Inhibitive (`Sub n: Inhibitive`); any other part
of a row selects that submaster (like a fader's Select: its channels are selected and `Sub n` is on the line).
Aim at the list to see `List (scroll to move)`.

**999 subs (S6):** up to 999 subs (the Sub List scrolls). Any content can go on any fader: `Sub 500` then a fader's Load button puts sub 500 on that fader (it keeps its own level, label and settings); Shift & Load puts the fader back to its own sub. Palettes on faders: see Palettes.

**Button options (S3):** tap `Button` to step through what the sub's button does: Bump, Solo, Off, Assert (the sub's parameters take control again), Grp Sel (selects the sub's channels), Freeze (holds the sub's effects, again lets them run), Release (the fader to 0, bump off), FX On/Off (starts or stops the sub's effects by hand) and Mark NPs (puts the sub's parameters on channels that are at 0); Macro fires the sub's macro.

**Copy To (S8):** `Sub 1 Copy To Sub 2 {Attrs Only}` copies kind, priority, HTP/LTP, Exclusive, button and times but not the contents or the label; `{Labels Only}` copies just the label.

## Cues (Tab 16)

![Cues, tab 16](../images/wiki/doc-tab16.jpg)

**Title:** `Cue List Index: List n (k lists)`. **Columns:** `Cue` (as `list/number`), `Up`, `Down`, `Delay`, `Fw/Hg`
(`F` or `H` with time), `M`, `Moves` (channels with values), `Label`; one row per cue.

**Tap:** a row adds `Cue n` to the command line (it adds `Cue` unless already last), e.g. to type
`Cue 3 Time 5`, or to `Enter` to go to the cue.

## Groups (Tab 17)

![Groups, tab 17](../images/wiki/doc-tab17.jpg)
![A new group in the Group List](../images/wiki/doc-gl-new.jpg)
![The group filled](../images/wiki/doc-gl-filled.jpg)

**Columns:** `Group` (number and its label), `Chans` (how many) and `Channels` (the list in order).

**Tap:** a row (or a Direct Selects group button) runs `Group n Enter`, which selects the group's channels and the cells it was recorded with.

**Subgroups (G2).** Parentheses (softkeys `(` and `)`, on the last Group List softkey page and the last Live page) make a subgroup: `1 + ( 2 Thru 4 ) + 5 Record Group 3 Enter` records the group with channels 2-4 as one element. The Group List writes it `1, (2 3 4), 5`. An effect started on that group (`Group 3 Enter`, `Effect 1 Enter`) treats each element as one channel for its steps, grouping, cascade and chart rows: the three channels of the subgroup move together. Copy To / Move To carry the subgroups. Not in this version: Next / Last, Reverse and Reorder do not step by element.

**Icons (G6).** `Group 3 Icon 5 Enter` (softkey `Icon`, 1-12 `* + # o ^ v < > = ~ x !`, 0 takes it off) puts a small symbol after the group's number on its Direct Select button (`Group 3 [^]`) and in the Group List.

## Macros (Tab 18)

![Macros, tab 18](../images/wiki/doc-tab18.jpg)

**Title:** `Macros (Learn Macro n Enter ... Learn; tap to run)`. **Columns:** `#` (with `(learning)` while one is
being recorded) and `Keys`, the recorded keys by name.

**Tap:** a row plays that macro (`Macro n Enter`). **Related:** the `Macro` and `Learn` keys.

## Snapshots (Tab 19)

![Snapshots, tab 19](../images/wiki/doc-tab19.jpg)

**Columns:** `#`, `Monitor 1`, `Monitor 2` (the tab names each snapshot holds). The first row,
`+  New snapshot (records the current layout)`, is a button.

**Tap:** the `+` row records both monitors' tabs as the next snapshot (`Snapshot n recorded`); any
other row restores that layout of tabs (`Snapshot n`).

### Snapshot elements (N1, N3)

A snapshot holds up to four elements: **Monitors** (the tabs of both monitors), **Faders** (the fader page and what is loaded on the faders), **Encoders** (the encoder page) and **Direct Selects** (what the three banks show). `Record Snapshot n Enter` records the monitors; add the element softkeys to the command (`Record Snapshot 2 {Faders} {Encoders} {Direct Selects} Enter`) to record those too. Recalling a snapshot restores only the elements it holds.

The list has a column for each element (Yes when it is in the snapshot). `Snapshot n {Faders} Enter` switches an element off for that snapshot, or on again (recording the desk's present state of it); a tap on a Faders, Encoders, Direct Selects or Monitors cell does the same. The Label column shows the snapshot's label.

## Park (Tab 20)

![Park, tab 20](../images/wiki/doc-tab20.jpg)
![Parked channels and addresses](../images/wiki/doc-park-eos.jpg)

**Title:** `Park (tap to unpark)`. **Columns:** `Chan`, `Parked at`; one row per parked channel. Parked
channels also show a red `P` in the Live Table.

**Tap:** a row unparks that channel (`Chan n unparked`).
**Related:** `1 Park Enter` parks at the current output, `1 @ 50 Park Enter` parks at 50, repeat to unpark. Parked levels override everything.

## Curves (Tab 21)

![Curves, tab 21](../images/wiki/doc-tab21.jpg)

**Title:** `Curves (tap to apply to the selected channels)`. **Columns:** `#`, `Curve`, `Shape`, `Chans` (how many
channels use it). The seven curves are Linear, Square, Inverse Square, Preheat 10%, Slow Top, Switch at
50% and User. `Shape` is a row of ASCII characters showing how output rises with level.

**Tap:** a row applies that curve to the selected channels (`Curve Square: 5 ch`). Each desk keeps its own User curve. On the **User** row the Shape
column shows five numbers, the curve's value at 0, 25, 50, 75 and 100 % input; tap one (x about 18-38) to
raise that point by 10 (it wraps to 0 after 100).

### Curves of the show (C1, C2)

The seven built-in curves are numbered 901 to 907 in the list. Beyond them the list shows the curves of the show (numbers 1 to 899). `Curve n Enter` creates curve n (when it is new, a straight line of five points) and opens the curve editor; the softkeys change to `{Draw}`, `{Form}`, `{Points}`, `{Stepped}`, `{Interpolated}` and `{Done}`:

| Command | Does |
| --- | --- |
| `Draw p At v Enter` | Sets point p (1 to the number of points) to v percent. |
| `Form n Enter` | Fills the curve: 0 linear, 1 square law, 2 inverse square, 3 S curve, 4 switch at 50 %. |
| `Points n Enter` | Resamples the curve to n points (2 to 100). |
| `{Stepped}` / `{Interpolated}` | Each point holds its value until the next, or straight lines between the points. |

A tap on a point row raises it by 10 (100 wraps to 0). In the list, tapping a show curve with channels selected gives them that curve; with nothing selected it opens the editor. `Curve n Copy To Curve m Enter`, `Curve n Move To Curve m Enter` and `Delete Curve n Enter Enter` work as for other targets (a deleted curve falls back to Linear in the channels and cues that used it). Curves are saved with the show.

Wherever a curve number is typed, a curve of the show or a built-in one (901 to 907) is accepted: `Cue 5 Curve 3 Enter` (the cue's curve, C2), and in Patch `Chan 1 Curve 905 Enter` (the channel's intensity curve). The cue list's Curve column shows the number.

## Palettes and Presets (Tabs 22-26)

![Intensity Palettes, tab 22](../images/wiki/doc-tab22.jpg)
![Focus Palettes, tab 23](../images/wiki/doc-tab23.jpg)
![Color Palettes, tab 24](../images/wiki/doc-tab24.jpg)
![Beam Palettes, tab 25](../images/wiki/doc-tab25.jpg)
![Presets, tab 26](../images/wiki/doc-tab26.jpg)

| Tab | Display | Command word |
| --- | --- | --- |
| 22 | Intensity Palettes | `Int Palette` (`IP`) |
| 23 | Focus Palettes | `Focus Palette` (`FP`) |
| 24 | Color Palettes | `Color Palette` (`CP`) |
| 25 | Beam Palettes | `Beam Palette` (`BP`) |
| 26 | Presets | `Preset` |

**Columns:** `#`, `Chans` (channels with values), `Values` (its label, then the first channel's values,
such as `Ch1: I100 R50`, and `...` if more). Intensity, focus, colour and beam palettes store only their own
parameters; presets store everything. Recalled values keep a reference to the palette, so changing the palette
later changes every cue that uses it.

**Tap:** a row adds the palette word and number to the command line. If channels are selected and the line was empty,
it also presses `Enter`, which applies the palette to the selection straight away. Otherwise it waits so
you can add `@` or `Record`.

**Selective Record (T2):** the category softkeys and parameter keys before `Record` apply to palettes and presets too: `1 Thru 4 {Focus} Record Preset 3` stores only Pan and Tilt in the preset (a parameter marked Null is left out). `Record Preset 5 {All NPs}` stores every non-intensity parameter of the selected channels, changed or not. `Record Only Preset Next` takes the next free number.

**Update options (T5):** while `Update` is on the line, page 2 of the softkeys has `{Break Nested}`. `Update Preset 2 {Break Nested}` writes the current values into the preset and cuts the link to the palettes nested in it; `Update Preset 2 {Last Ref}` (or Setup > Record Defaults > Update Mode = Last Ref) writes each value into the palette it was last recalled from; `{Make Absolute}` leaves plain values (no reference) behind.

**By Type palettes in Blind (T6):** the leader's data shows blue, a channel's own discrete data white, and a follower (a channel that uses the leader's data) magenta with the leader's value.

**By Type palettes (T6):** the leader of a fixture type is the first channel holding data. With the palette on the line (or as the Blind target) the softkey page 2 has `{Discrete}` (`1 Thru 3 CP 3 Discrete`, or `CP 3 Discrete` for the selection: those channels get their own copy of the leader's data), `{Cleanup}` (removes discrete data equal to the leader's, for the channels named or all), and `{Offset}`.

**On a fader (T9):** put `CP 3` (or `IP`, `FP`, `BP`, `Preset`) on the command line and press a fader's Load button. The palette goes on that fader as a submaster of its own (the highest free sub number; label "CP 3") that follows the palette: recording or updating the palette updates the fader. Shift & Load takes it off again.

**Temporary fader list (T9).** Press `Load`, then the button of an *empty* fader (nothing loaded, no sub content): the command line says what to do. Tap Presets / Palettes on the Direct Selects (they are added, not recalled) or type them, then `Enter`: the fader gets a cue list with one cue per item, in the order chosen, played with the fader's Go / Stop-Back like any playback fader (timing: the fader's / default cue time). `Escape` cancels. By command: `Fader 10 Preset 1 Preset 2 CP 3 Enter`. The list is kept with the show (cue list 9001 + fader number, shown in the Cue List Index) and in the Fader List / Fader Configuration as the items ("Color Palette 2, Preset 1"); unloading the fader (Shift & Load) deletes it.

## Color Picker (Tab 27)

![Color Picker, tab 27](../images/wiki/doc-tab27.jpg)
![Color Picker views (xy, u'v', HS, HSB, RGB, CMY)](../images/wiki/doc-color-spaces.jpg)

**Layout, left to right:**

1. A **CIE 1931 xy chart**: the coloured area is the visible gamut (inside the spectral locus), dimmed outside it. A
   thin grey crosshair marks the colour of the first selected colour-capable channel, or the last colour picked
   if none is selected.
2. A **brightness bar** (a vertical grey gradient with an orange marker, topped by a white swatch). Under it
   three small labels, `2020`, `709` and `ProP`, for the gamut outlines.
3. A column of **tool buttons** (magenta): `Brightest`, `Sort Hue`, `Similar`, `^` (Cone), `Show`. Below them ten
   grey **library buttons**: `3 Lumen`, `5 Prism Classic`, `6 Prism Super`, `7 Prism E Color`, `4 Prism Other`,
   `2 Chroma Color`, `1 Apex Gel`, `8 Poly Color`, `9 Lumen CL` and `Standard Colors`.
4. **Gel swatches**, four across, each named and filled with its colour (up to 36).
5. Three **fields** at the bottom left, `Brightness`, `x` and `y`, each with a bar and the current value.

**Tap:**

| Where | Does |
| --- | --- |
| The chart (`cpick`) | Sets the selected colour channels to that chromaticity, scaled by the brightness. If no colour fixture is selected the message is `Colour picked - select a colour light ... to apply it`. |
| The brightness bar (`cbright`) | Sets the brightness 0-100 and re-applies the colour. |
| A gamut label (`cgamut`) | Draws that gamut's triangle on the chart (white dots); tap again to hide. |
| `Brightest` | Brightness back to 100. |
| `Sort Hue`, `Similar` | Sort the swatches by hue, or by closeness to the current colour. Tap again to undo. |
| `^` (Cone) | Keeps only swatches close to the current colour. Tap again for all. |
| `Show` | Lists the show's own colour palettes (`CP 1`, ...) as swatches instead of a library. Tap again to hide. |
| A library button (`clib`) | Shows its 24 gels. Tap again to hide. |
| A swatch (`cgel`) | Applies that colour (`Gel <name>`). |
| A field (`cfield`) | Sets Brightness, x or y from where you tap along its bar. |

## Faders (Tab 28)

![Faders, tab 28](../images/wiki/doc-tab28.jpg)

**Layout:** a pop-up tab with the two banks of twenty strips, like the deck: back row on top. A header at
the right says `Page 1 (faders 1-40)` or `Page 2 (faders 41-80)`, the page the fader selection wheel is on
(page 1 on the channel positions). Each strip is a vertical slot with an orange cap, its level, and its label `S<n>`.
A bumped submaster is drawn at 100.

**Tap or hold and drag:** acts as the matching deck fader (it follows the wheel position, so on a channel position it
moves a channel fader). Scroll over a strip: 5 % per notch.

## About (Tab 29)

![About, tab 29](../images/wiki/doc-tab29.jpg)
![About Channel with its sections](../images/wiki/doc-about-ch.jpg)
![About Channel: Usage and Link](../images/wiki/doc-about-sections.jpg)
![About a palette](../images/wiki/doc-about-target.jpg)

Five lines: `StageDesk SD-1 lighting console`, `Channels: 512    Faders: 40 x 2 pages`,
`Output: universe n on DMX network "name"`, `Cues: n    Groups: n`, `Grand Master: n%` (and `(Blackout)`).
`About` (the key) opens it and closes it again. Nothing to tap.

## Command History (Tab 30)

![Command History, tab 30](../images/wiki/doc-tab30.jpg)
![Command History after Undo, with a Redo row](../images/wiki/doc-history-redo.jpg)

**Columns:** `#`, `Command`; the last 40 executed lines, newest at the top, each marked `LIVE:` or `PATCH:`.
**Tap:** a row shows that line in the message area (it does not run it again).

## Lamp Controls (Tab 31)

![Lamp Controls, tab 31](../images/wiki/doc-tab31.jpg)

**Title:** `Lamp Controls (selected fixtures)`. Four rows: `Home` (every parameter to home), `Center` (pan and
tilt to 50), `Open White` (full white, open gobo), `Flip` (pan half a turn, tilt mirrored).
**Tap:** a row applies it to the selected channels, as in ML Controls.

## Channels In Use (Tab 32)

![Channels In Use, tab 32](../images/wiki/doc-tab32.jpg)

**Columns:** `Chan`, `Level`, `Type`; every channel whose output is above 0. **Tap:** a row selects that channel.

## Color Paths (Tab 33)

![Color Paths, tab 33](../images/wiki/doc-tab33.jpg)

**Title:** `Color Paths (tap to use: Cue n Path p)`. Two rows: `0  Linear (straight through RGB)` and
`1  Hue (around the colour circle)`. **Tap:** adds `Path 0` or `Path 1` to the command line.


**Fade display (CP2).** Every path row draws the fade it gives, from the first selected channel as it is now to the colour set by hand (red to blue when there is none). Tap a path to pick it (it also goes on the command line as `Path n`); the `Scrub` row moves a marker along the fade (tap anywhere on the bar), `Replay` plays it from the start. Built-in paths 0-7 and the user paths (above 7) are listed.

Row `2  User: via R G B` is an editable path: fades on it pass through the via colour halfway. Pick a colour on the Color Picker, then tap `[Set from picker]` (right of the row, x 30 and over) to store it (`Path 2 via 0 100 0`). Use it with `Cue n Path 2 Enter`. The via colour is saved with the desk.

**Per channel in a cue (CP2).** `1 Thru 4 Cue 5 Path 2 Enter` gives channels 1 to 4 color path 2 in cue 5, over the cue's own `Cue 5 Path n`; `Path 0` takes it off again. Saved with the cue. By hand: `1 Thru 4 Path 2 Enter` (or tap a path with the channels selected, then Enter) sets the path for those channels; the next Record / Update puts it in the cue. In Live the channel shows a **red** `c` while the path is only set by hand and a **blue** `c` when it is in the cue that is playing.

## Fader List Display (Tab 35) and Fader Config (Tab 36)

![Fader List Display, tab 35](../images/wiki/doc-tab35.jpg)
![Fader Config, tab 36](../images/wiki/doc-tab36.jpg)

Both show the same table for the 80 submasters, with different titles (`Fader List`,
`Fader Config (tap Mode to change)`). **Columns:** `Fader`, `Level`, `Mode (tap)` (Additive or Inhibitive),
`Chans`, `Bank` (`Page 1` or `Page 2`), `Bump (tap)` (Flash, Solo or Off).

**Tap:**

| Where | Does |
| --- | --- |
| The Mode column | Toggles Additive / Inhibitive. |
| The Bump column (x 36 and right) | Cycles Flash, Solo, Off. |
| Elsewhere on a row | Selects that submaster's channels. |

## Output Viewer (Tab 37)

![Output Viewer, tab 37](../images/wiki/doc-tab37.jpg)
![sACN Output Viewer with its side panel](../images/wiki/doc-output-eos.jpg)

**Title:** `Output Viewer: Universe n`. A grid of all 512 DMX slots, 32 per row. A slot above 0 is on a dark-blue
cell and shows its value; a slot at 0 is a dot, except that every eighth slot in a row shows its address number instead.
Nothing to tap.

## Augment3d (Tab 38)

![Augment3d, tab 38](../images/wiki/doc-a3d.jpg)

**Title:** `Augment3d`. A 3D view of the rig seen from a camera that orbits the stage, drawn on the monitor. Fixtures sit where the world has them (read from the Minecraft blocks that take the desk's universe, relative to the desk) unless a place was set in Patch Augment3d (below). Each is a square lit with its output colour and labelled with its channel number; a dotted beam runs from it to the floor, where a small mark shows where it lands. The floor is a dot grid (every two blocks) with the desk as a grey bar; players are orange squares with their name and Focus Points green crosshairs. With no fixtures: `No fixtures on this universe`.

| Control | Does |
| --- | --- |
| `<` `>` | orbit the camera left and right (15 degrees) |
| `^` `v` | look down more / level (10 degrees) |
| `+` `-` | zoom in / out |
| `Reset` | the first view |
| tap a fixture | selects its channel (a second tap takes it out of the selection) |
| tap or drag on the floor | the selected moving lights turn to look at that place (pan and tilt set in the programmer) |

With **Staging Mode** on, the aim is staged, not live: the staged beams show in orange and a floor mark shows where they would land; `Copy To Enter` commits them as usual. A light that cannot reach the place (its pan or tilt range ends first) stays where it is. Click and hold on the floor to drag.

Not here, and why: scenic models, MVR / GDTF import, tethering and view modes of the real Eos Augment3d need a 3D engine; the Minecraft world is the scene. Orientation is complete: aiming turns the floor point into pan and tilt through the fixture's Yaw, Pitch (positive leans the front down) and Roll, and the 3D drawing shows a leaning fixture with a blue tick along its up axis and its beam through the same angles.

**Patch Augment3d.** In the Patch tab the button at the top right (`Augment3d` / `Patch`) switches to the Augment3d sub-tab: for every channel `X`, `Y`, `Z` (blocks from the desk, `*` marks a value set by hand) and `Yaw`, `Pitch`, `Roll` (degrees). Edit with the command line: `5 Position 2 / 6 / Minus 3 Enter` (several channels: `1 Thru 8 Position ...`), `5 Orientation 90 / 0 / 0 Enter`; `Position` or `Orientation` alone goes back to the world's values. Places are kept with the show.


## Focus Points (Tab 43) and Trackables (Tab 44)

![Focus Points](../images/wiki/doc-tab43.jpg)
![Trackables](../images/wiki/doc-tab44.jpg)

Moving lights can follow a player. Modelled on Eos Focus Points and tracker input (RTTrP, BlackTrax): here the trackers are the players.

**Trackables (Tab 44).** Every player who has been in the world with the desk is a trackable, numbered in the order they were first seen. Columns: `#`, `Player`, `Distance` (blocks from the desk, `-` offline), `Position`, `Online`. The list is saved with the show, so a player keeps their number. With a Focus Point current, a tap on a player links it to them.

**Focus Points (Tab 43).** A Focus Point is a place moving lights look at: **Fixed** at x / y / z, or **Track** a trackable at a height above their feet (1.2 blocks by default, about the chest). Columns: `#` (a `<` marks the one the command line works on), `Label`, `Mode`, `Target`, `Height`, `Lights` (how many channels follow it now). A tap puts `Focus Point n` on the command line.

| Command | Does |
| --- | --- |
| `Focus Point 1 Enter` | Makes Focus Point 1 (fixed at 0 / 0 / 0) or makes it current; with channels selected and the point made, points them at it. |
| `Focus Point 1 Track 2 Enter` | Links it to trackable 2. `Focus Point 1 Track Enter` makes it fixed again. |
| `Focus Point 1 Height 1 . 6 Enter` | The height above the player's feet. |
| `Focus Point 2 Fixed 1 0 / 6 5 / Minus 3 Enter` | Fixed at x 10, y 65 (the height of the beam target), z -3. |
| `Record Focus Point 3 Enter` | A fixed point where the operator stands (the player who last used the desk), at eye-chest height. |
| `1 Thru 4 Focus Point 1 Enter` | Channels 1 to 4 look at Focus Point 1. They keep following (the player walking, the point changing) until something else stops them. |
| `Delete Focus Point 3 Enter` | Removes it (deleted at once, no second Enter). |

Following is stored like an effect: record it in a cue and a Go starts it; a later cue that does not have it stops it, as for any effect; `Stop FX` and `Chan n Effect Enter` also stop it. The followers are the hidden effects 9001 to 9999 and do not appear in the effect list.

How Pan and Tilt are worked out each tick: from the fixture's block position (found by the desk from the Theatrical block patched to the channel, from where it hangs) to the target. **Pan 0 degrees is the way the fixture block faces, positive clockwise seen from above; Tilt 0 is level and positive looks down.** These are in the fixture type's degrees, so the Pan and Tilt ranges of the fixture library apply (the Moving Light types: Pan -270 to 270, Tilt -135 to 135). A target out of range, or a player who has left, leaves the light where it last pointed. Only fixtures that have Pan and Tilt are driven; others ignore the Focus Point.

Note: these zero points are a convention of the desk. This has been checked in the desk's own tests, not against a placed Theatrical moving light's own zero; if that light's zero differs, tell us.

## Custom Direct Selects (Tab 39)

![Custom Direct Selects, tab 39](../images/wiki/doc-tab39.jpg)

Channels as buttons, `Ch n`, ten across, so 12 rows of 10. A button is outlined yellow when selected and
filled blue when the channel is lit. **Tap:** selects that channel.

## Encoder Maps (Tab 40)

![Encoder Maps, tab 40](../images/wiki/doc-tab40.jpg)

A reference table with `Page` and `Encoders`: Intensity: Intensity; Focus: Pan, Tilt; Color: Red,
Green, Blue; Shutter: Thrust and Angle A to D, Frame Rot, Strobe; Image: Gobo, Gobo Rot, Prism, Prism Rot, Animation, Anim Rot; Form: Zoom, Iris, Edge, Frost. It is the same map ML Controls uses. Nothing to tap.

## Browser (the CIA)



Like Eos, the Browser is not a numbered tab: it covers the Central Information Area on monitor 2. Open it with `Displays` > `Browser` (the `Browser` softkey) or the `Displays` key; `Displays` again, or any tab, closes it. A bar of four buttons across the top of the displays list is **Home** (Eos's Workspace Layout Menu): **Displays / Controls** (the list of displays), **Layout Options** (`Close All Tabs In This Workspace`, `Reset This Workspace`, `Reset ALL Monitors & Workspaces`, `Monitor Mapping` which swaps the two monitors), **Monitor Snapshots** (record the tabs of a monitor and put them back later) and **Workspaces** (four saved sets of tabs; a workspace never used starts as the start-up layout). **Record Target Lists** opens the Groups, Palettes, Presets, Subs, Macros, Snapshots, Effects, Curves and Magic Sheet lists (blue header). **File** is Eos's Browser > File. Shows live in the world's **Show File Archive**, so every desk in the world opens, merges and
saves the same shows. Each save adds a version stamped with the date and time; a show with several versions is
written **bold** (its newest version), and its arrow lists the older ones.

### Home

Home is the bar of four buttons above the displays list in the Browser (Eos's Workspace Layout Menu). Tap a button to change the part below it.

| Button | Holds |
| --- | --- |
| **Display and Control Icons** | The list of displays and controls (the table above). |
| **Layout Options** | `Close All Tabs In This Workspace`, `Reset This Workspace`, `Reset ALL Monitors & Workspaces` and `Monitor Mapping: Swap Monitors`. |
| **Single Monitor Snapshots** | `Record Snapshot Of Monitor 1` and the snapshots you recorded: the tabs of a monitor, put back later. |
| **Workspaces** | Four saved sets of tabs. A workspace never used starts as the start-up layout. |

![Home: Layout Options](../images/wiki/doc-home-layout.jpg)
![Home: Single Monitor Snapshots](../images/wiki/doc-home-snaps.jpg)
![Home: Workspaces](../images/wiki/doc-home-workspaces.jpg)

**How to save and open a show.**

1. Press the `Displays` key or the `Browser` softkey: the Browser covers the CIA on monitor 2.
2. Open `File`, then tap `Save` (or `Save As...`, type a name, `Enter`).
3. To load one later, tap `Open` > `Show File Archive` > the show. Choose which parts to take on the next screen (tap a part to leave it out), then `OK`.

![Browser > File > Open](../images/wiki/doc-file-browser.jpg)
![Open: choose the parts of the show](../images/wiki/doc-file-parts.jpg)
![Browser > Clear asks before it deletes](../images/wiki/doc-clear-confirm.jpg)
![Browser > Setup](../images/wiki/doc-setup.jpg)

- **Save** (`Save (Show File Archive\name)`): a new version of the open show. `Shift` + `Update` does the same from
  anywhere. A new show not saved yet asks for a name.
- **Save As...**: type a name on the label keyboard, `Enter`.
- **Open > Show File Archive > show** (or one of its older versions): the save warning first if the show has unsaved
  changes (`Save`, `Save As`, `Continue w/o Saving`, `Cancel`), then the partial open screen: every part chosen
  (Cues, Groups, Palettes, Presets, Subs, Effects, Macros, Snapshots, Curves, Patch); tap a part to leave it out,
  `Reset`, `Deselect All`, `OK`, `Cancel`. Parts left out are cleared, as on Eos.
- **Merge > Show File Archive > show**: the same screen with nothing chosen; only the chosen parts come in, over the
  existing ones; everything else stays.
- **Advanced (H1) and merge options (H3).** Below the parts, both screens have `Start`, `End` and `Lists`: tap one and type
  a number on the keyboard display, `Enter` (nothing: no bound). Start / End bound the targets taken (cue numbers for
  cues; group, palette, preset, sub, effect, macro and snapshot numbers; channel numbers for the patch), `Lists` (`1 3 5-7`)
  the cue lists taken. In a partial open, what is not chosen is still cleared. The Merge screen also has two switches:
  `Merge Channels` puts the moves of an incoming cue into the cue of the same number here (instead of replacing it) and
  `Merge Patch` takes only the channels that are patched in the file (instead of its whole patch).
- **New**: after the save warning, `Do you really want to create a new show?` `OK` / `Cancel`.
- **Delete**: select a show (or a version) under Open, press `Delete`, then `Enter`.

The top of each monitor shows the open show's name, with `*` while it has unsaved changes.

## Diagnostics (Tab 99)

![Diagnostics, tab 99](../images/wiki/doc-tab99.jpg)

A two-column list: `DMX network`, `Universe`, `Fixtures on the universe`, `Channels patched` (`n of 512`),
`Cue lists / cues`, `Effects running` and `Grand Master`. Nothing to tap.

## Manual (Tab 100)

![Manual, tab 100](../images/wiki/doc-tab100.jpg)

A scrolling cheat sheet with the columns `Command` and `Does`, about twenty lines such as
`1 Thru 10 @ Full Enter`, `Record Cue 5 Time 3 / 5` and `Tab 27 Enter`. Nothing to tap. See
[Commands](commands.md) for the full list.


## Partitions, Solo Mode and the Cue List Index

![Cue List Index with partitions and properties](../images/wiki/doc-cue-partition.jpg)

`Cue 2 / {Partition} 1 Enter` puts cue list 2 in partition 1; `Record Partition 1` with channels selected defines it and `Delete Partition 1` removes it. A list in a partition records and plays only the channels of the partition. `Cue 2 / {Solo Mode} Enter` toggles solo for the list; Go To Cue Out leaves a solo list playing. In the Cue List Index the top half lists the lists, the bottom half the cues of the chosen list; the move column shows L (live), D (dark) or + (both).

## Gel Picker

![The Gel Picker](../images/wiki/doc-gel-picker.jpg)

**How to pick a gel.**

1. Select colour channels, for example `Chan 101 Enter`.
2. Open ML Controls (`Tab 5 Enter`), go to Color and tap `Gel`, or tap `Gels` in the Color Picker (`Tab 27 Enter`).
3. Tap a library button (Roscolux, E-Colour+, Roscolene, Cinegel, Lee, GAM, Apollo), narrow it with `Find` (number or name), and tap a swatch. `Match` chooses Brightest, Spectral or Hybrid.

ML Controls `Gel` (or `Gels` in the Color Picker) opens the Gel Picker window: Rosco (Roscolux, E-Colour+, Roscolene, Cinegel), Lee, GAM and Apollo. Find narrows by number or name, Match chooses Brightest, Spectral or Hybrid. Gel colours come from a public dataset (eosti/color-filter-sds); the catalogue is not complete and the swatches are display colours, not spectral data. A channel coloured from a gel shows `G` until its colour changes. `Tint` and `Spectrum` (Hold Color Point, four or more colour parameters) are in the Color Picker space buttons.

## More behaviours, by topic

Details that are easy to miss, grouped by what they touch. Page numbers (p.) are the Eos manual v3.3.10.

### Displays and windows

**Eos audit 2 additions (batch 5).** Command History lists only commands that changed something; `Undo` greys them and a `{Redo}` row brings them back. Tapping the Intensity header of the Live Summary collapses it to intensity only. The sACN Output Viewer has a side panel (universe arrows and box, Follow Command Line, About, address, source) and the Patch Output cell shows every address value. About Channel has sections (Current Value, Background, Moves, Usage, Patch, Fixture Notes, Lamp Controls), Link and size buttons; the encoders have Home / Min / Max / Mode buttons. ML Controls blocks fold and the wheel scrolls categories. The Color Picker has xy, u'v', HS, HSB, RGB and CMY views, gel match modes (Brightest, Spectral, Hybrid) and Sort No. Snapshots can record one monitor or both. Display Setup adds Preserve Blind, Blind Next/Last target, Pop-up Nav Lock and Pop-up Magic Sheet; Cue List Index adds Partition, List Solo, List Properties and List Edit.

### Color Picker and tools

**Eos checks (batch 6).** In the Color Picker a press just outside the chart clamps to its edge, and with a gamut triangle chosen a press outside it lands on the nearest edge point. `Effect n BPM x` works on step-based and absolute effects only; editing the cycle time removes the BPM. Holding the use or attack button on a pad, slider, encoder or fader on the monitors keeps sending, so the value follows the crosshair.

### Palettes, subs, Setup and Offset

**Eos checks (manual v3.3.10, round 3).** Palette and preset recall act only on the selected channels (manual p.563, p.574); `Recall From Palette n` with nothing selected takes the palette's own channels. A shielded (Exclusive) sub holds its channels against cues, other subs and manual control, only Park beats it (p.677); intensity of subs is HTP unless the sub is set to LTP. Setup > User > Manual Control now has **Highlight Preset** and **Lowlight Preset**: a preset whose intensities replace the Highlight level and the Lowlight level of the list (p.488, p.532); `{chans} Highlight Rem Dim [/] n Enter` sets a temporary rem dim for that Highlight (p.533). Query has `Can't Be` (p.545). Offset follows the manual: `Reorder` puts the channels back in numeric order, `Interleave` makes spread sets (`1 Thru 12 Chan Per Group 4 Interleave` = 1,4,7,10 / 2,5,8,11 / 3,6,9,12), `Jump n` skips n channels after each group (p.509-510). `Effect n Learn Time Enter` samples the BPM from your `Enter` taps (the average of the last three taps; `Learn` ends it), `Effect n Learn Time Time Enter` sets each step's step time from the gaps between taps (p.662). The Home headings use the manual's names: Display and Control Icons, Layout Options, Single Monitor Snapshots, Workspaces (p.323-326).

### Subs, effects and Learn Time

**Eos checks (manual v3.3.10, round 4).** Sub List has two more flag columns, `NoRec` (Exclude From Record: the sub's output is not recorded into cues) and `NoGM` (Exclude From Grandmaster: the Grandmaster cannot master it); tap a cell to switch it (p.679). A cue record now includes the output of the subs that are not excluded (p.610); the other sub parameters are not recorded. In the effect editor `Step n Thru m Offset Even` (or `Odd`, a number) edits several rows at once, and `Action` is the Absolute effect's name for `Step` (p.510). With an effect running and its editor closed, `Effect n BPM x` is a cue level override: only the speed changes, the step / action times stay; `{chans} Effect n BPM x` changes just those channels (a `+` in the Effect Status Rate column). Recording the cue keeps it, and Ext Links shows `En*` (p.663). Learn Time Discrete Steps: for an absolute effect each tap sets the action's fade plus dwell (the fade stays, the rest is dwell); `@` adds a new step at the end, and Enter then goes back to the first step (p.662-663). A Highlight or Lowlight Preset now also brings its non-intensity values; a channel the preset holds anything for keeps its other parameters as they are (p.532). Setup > User > Manual Control has Rem Dim Preset and Highlight Rem Dim Preset: channels in the preset dim to its intensity, the others are not affected (p.488, p.533).
