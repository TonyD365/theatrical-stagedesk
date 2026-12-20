# The desk surface

![The whole SD-1 deck](../images/wiki/doc-deck-whole.jpg)

The SD-1 is eight blocks wide, with the deck three blocks deep and the two monitors on stands behind it, as wide as the deck. This page
covers every physical control on the **deck**: where it is, what it does and the exact keystrokes.
The monitors have their own page, [The displays](displays.md); typed commands are on
[Command line](commands.md). If you already know an Eos console, the keys are where you expect them.

From left to right the deck has:

1. **Fader bank:** 40 faders in two rows (1-20 at the back, 21-40 at the front), in groups of five,
   each with a Select and a Bump button.
2. **Centre column:** the fader selection wheel, the Master button, the master fader pair (A and B),
   Stop/Back and Go.
3. **Keypad:** the upper band, the short printed-name keys, and the lower band with the numeric block
   and Enter.
4. **Level wheel**, in a recessed well on the palm rest at the right.
5. **Network dropdown**, bottom right on the palm rest.

## Your first five minutes

1. Right-click the **network dropdown** (bottom right) and pick a DMX network ([Getting started](getting-started.md#4-pick-a-network)).
2. Patch a channel: `Address Patch`, then `1` `At` `1` `0` `1` `Enter` puts channel 1 at address 101. Press `Live` to leave Patch.
3. Set a level: `1` `Thru` `1` `0` `At` `Full` `Enter`. The keypad shows `Chan 1 Thru 10 @ Full`, and Enter runs it.
4. Take it away again: `Sneak` `Enter` releases the manual values.
5. Store it: `Record` `Cue` `1` `Enter`. The PSD on monitor 2 now lists cue 1; `Go` plays the cues from there.

Each step is explained under the control that does it, below. A longer walk-through is the [example show](example-show.md).

## Working the controls

Everything is operated with **right-click** while aiming at the control.

- **Reach and line of sight.** You can reach the desk from up to 8 blocks away, but the first block
  your look ray meets must be the desk, so you cannot click through a wall.
- **Hold right-click.** The click repeats while you hold the button. What a repeat does depends on the
  control:

  | Control | While right-click is held |
  | --- | --- |
  | Faders (deck and Faders display), Master A and B, level wheel, encoders | Every repeat is applied, so you can hold and sweep the crosshair along the fader to drag it. On the level wheel and the encoders a repeat steps again each time. |
  | Pan/Tilt pad, colour chart and ML sliders (in the Shift + right-click screen view) | Drag: hold right-click and move across the control; its value follows the pointer. |
  | Keys, Select, Bump, Go, Stop/Back, fader selection wheel, network dropdown, tabs, list rows, softkeys | Not repeated. A repeat on the same control within 6 ticks (0.3 s at 20 ticks per second) of the previous try is ignored, so holding the button presses once. Press again after releasing, or move to another control. |
  | Channel tiles (Live Table, Pixel Map Preview, Layout Sheet) | If you hold right-click and move across tiles (each repeat within 6 ticks of the last), the tiles from where you started to where you are form a range: the command line becomes `Chan a Thru b`. |

- **Mouse wheel.** Scrolling while aiming at certain controls changes them (see each control below).
  Only the controls named below react to the wheel. Lists on the monitors scroll with the wheel too
  (see [The displays](displays.md)), and so do the Patch type picker and every area of ML Controls.
- **Drag to scroll.** Hold the use or attack button on a list (or anything the wheel scrolls) and move the
  crosshair up or down: the list follows, one notch per 1.5 degrees. On the web mirror, drag with the
  mouse or a finger.
- **Zoom.** Hold the middle mouse button while looking at the desk to zoom the view in; it eases back
  when you release.
- **Click sound.** Each accepted press plays a soft button click.
- **Crosshair readout.** Aim at a control and a gold readout appears under the crosshair, naming it
  and (for faders and wheels) its value. The texts are listed under each control and summarised in
  [Crosshair readouts](#crosshair-readouts).

## Fader bank

![Left half of the fader bank](../images/wiki/doc-deck-faders-left.jpg)
![Right half of the fader bank](../images/wiki/doc-deck-faders-right.jpg)

There are **40 faders** in two rows: 1-20 on the back row and 21-40 on the front row. Each row is
four groups of five faders, so left to right the groups are 1-5, 6-10, 11-15, 16-20 on the back row
and 21-25, 26-30, 31-35, 36-40 on the front row. The groups sit left of the centre column.

Under each fader's track, nearest the operator first, are two small buttons: **Bump** (with its LED)
and above it **Select**. What a fader controls is chosen by the
[fader selection wheel](#fader-selection-wheel).

### Fader

| | |
| --- | --- |
| Sits | Each track is a thin slot; the cap slides away from you as the level rises. The far end is 100 %, the near end is 0 %. |
| Right-click | Sets the level to the point of the track you aim at (clamped to 0-100, with a little room beyond both ends). Hold and sweep to drag. |
| Scroll | 5 % per notch. |
| Channel positions | The fader is a direct manual level for one channel (see the table below). It is combined with the channel's other levels by taking the highest. |
| Faders positions | The fader is submaster `n`. Submasters are additive by default; Fader Config can make one inhibitive, which limits its channels to the fader level. In the Sub List a sub can also be given a fader type: Effect Rate, Effect Size, Rate Master (50 % = the cues' own times, 100 % twice as fast, 0 % stopped; for every cue list) or Effect Master (rate and size together). A sub whose level was set by a command, a macro or a Sneak (not by hand) blinks its bump LED until its fader is moved (S9). |
| Readout | Channel positions: `Fader 3 (Chan 43): 75%`. Faders positions: `Fader 3: 75%` (the number is the submaster number). |
| Visual | The cap is where you last moved it. The faders are not motorised, so the cap stays put when the page, the wheel position or the level changes (a bump does not move it either). |
| Not in control yet | See [Fader match](#fader-match-not-motorised) below. The readout then adds `(fader at 40%: raise it to match)`. |

### Fader match (not motorised)

The SD-1's faders are not motorised, as on ETC Element 2 and the non-motorised Eos fader wings. When the
fader selection wheel changes page or bank, or a snapshot, a command, a macro, a Sneak or a Load sets a level, a fader can sit
somewhere other than the level of what it now controls. That fader does not take over yet:

- Moving it changes nothing until it **reaches or passes through** the current level. From there it picks the level up and
  controls it as usual. Moving it the wrong way, or not far enough, changes no output.
- The [fader status bar](displays.md) shows an arrow next to the level, as Eos does: **up** means the level is higher than
  the fader, so raise the fader to match; **down** means it is lower, so lower the fader.
- The master pair (A and B) is never paged, so it always controls at once.

The SD-X has motorised faders: they move to the level on a page change and always control at once.
Fader positions are saved with the desk; older shows load with every fader at its level.

### Select button

| | |
| --- | --- |
| Press, channel positions | Clears the command line and selects the fader's channel (`Chan n` on the command line). |
| Press, Faders positions | Selects the channels held by that submaster, puts `Sub n` on the command line and shows `Sub n: k ch selected`. |
| `Record` then Select (Faders positions only) | With `Record` as the only key on the command line, pressing Select records the stage into that submaster at once (it is the same as typing `Record Sub n Enter`). |
| Readout | `Fader n select` |

### Bump button and LED

| | |
| --- | --- |
| Press, channel positions | Toggles a flash of that channel at 100 %. Press again to release it. |
| Press, Faders positions | Toggles the bump of that submaster: the submaster plays at 100 % regardless of its fader. Fader Config sets each bump to *Flash*, *Solo* (while bumped, only this submaster's channels stay lit) or *Off* (the button does nothing). |
| Readout | Faders positions: `Fader n bump`, with `: on` while it is on. Channel positions: `Chan n flash`. |
| LED | Bright yellow while the bump or flash is on. Otherwise olive when the LED's submaster holds channels, dark when it is empty (the olive state is a submaster state, so look at it in the Faders positions). |

### Fader selection wheel

![Fader selection wheel and the centre column](../images/wiki/doc-deck-playback.jpg)

The five-position knob at the far end of the centre column switches what the 40 faders control.

| Position | Faders control |
| --- | --- |
| Channels 1-40 | channels 1-40 directly (fader `i` is channel `i`; the bump flashes that channel) |
| Channels 41-80 | channels 41-80 |
| Channels 81-120 | channels 81-120 |
| Faders 1-40 | submasters 1-40 |
| Faders 41-80 | submasters 41-80 |

The desk starts on *Faders 1-40*.

| | |
| --- | --- |
| Right-click | Steps to the next position (and wraps from the last to the first). The command line message says `Faders: <position>`. |
| Scroll | Steps one position per notch, either way, and wraps. |
| Readout | `Fader selection wheel: Faders 1-40` (and so on). |
| Visual | A small lever on the knob moves along the column, and five green LEDs beside the knob show the position: the lit one is bright green. The position nearest you is *Faders 41-80* and the farthest is *Channels 1-40*. |

The PSD's strip of ten mini faders and the Faders display show the submaster page the
wheel is on (page 1 unless it is on *Faders 41-80*).

**Moves and submasters.** Pan and tilt never jump: every move glides to its new position
(a full sweep takes about 1.5 s, slowing down at the end), whether it comes from a cue, a
submaster, an encoder or a command. A cue's own time still sets how long its move takes.
When a submaster that holds positions, colours or beam is raised, those parameters move to
the submaster's values and stay there after the fader goes back to 0 (latest takes
precedence): only the intensity follows the fader. The next cue or submaster that sets them
moves them on.

### Try it: store and play back a submaster

1. Check the wheel is on *Faders 1-40*.
2. Type `1` `Thru` `5` `At` `Full` `Enter`. Channels 1-5 come up.
3. Press `Record`, then the **Select** button under fader 1. The command line records `Sub 1`.
4. Press `Clear` on the empty command line to release the programmer; the lights go out.
5. Pull fader 1 up: channels 1-5 follow it. Press its **Bump** to put them at 100 %; its LED lights.

## Centre column

The column runs from the far end (top of the image) to the near end: fader selection wheel (above),
Master button, the master fader pair, Stop/Back, Go.

### Master button

| | |
| --- | --- |
| Right-click | Shows `Master playback: cue list 1` on the command line message. It does nothing else. |
| Readout | `Master` |

### Master fader pair (A and B)

A is the left handle, B the right. They work together as a split crossfader.

| | |
| --- | --- |
| Right-click, scroll | Same as a fader: aim at the point of the track, or scroll 5 % per notch. Both start at 100. |
| Readout | `Master A (up): 100%` and `Master B (down): 100%`, with `  manual` added while a manual crossfade is in progress. |
| Visual | Cap position is the level. |

How a manual crossfade works:

1. Take a handle to 0. If no fade is running, the desk loads the **next cue** (the first cue when none
   has played) and says `Manual crossfade to Cue 1/2`.
2. Take the other handle to 0 as well. A handle only counts once it has been to 0.
3. Bring the handles up. **A** moves the channels that are going up (and all moving-light and
   colour parameters) from the old values to the new; **B** moves the channels that are going down.
4. When both handles are back at 100 the cue is complete: `Cue 1/2 complete`, and it becomes the
   current cue.

While a timed fade is running, moving a handle only changes its value; it does not crossfade.

### Stop/Back

| | |
| --- | --- |
| Press, fade running | Holds the fade (`Fade held`). |
| Press, otherwise (including a second press while held) | Goes back one cue in 1 s (`Back to Cue 1/1`), or says `No previous cue`. |
| Readout | `Stop/Back` |
| Visual | A white bar glyph on the key. |

### Go

| | |
| --- | --- |
| Press | Fires the next cue with its own times (`Go Cue 1/2`), or says `No next cue`. |
| Readout | `Go` |
| Visual | The `>` on the key turns green while a fade is running. |

### Try it: run two cues and cross them by hand

1. Type `1` `Thru` `5` `At` `50` `Enter`, then `Record` `Cue` `1` `Enter`.
2. Type `1` `Thru` `5` `At` `Full` `Enter`, then `Record` `Cue` `2` `Time` `5` `Enter`, then press `Clear` on the empty line to release the programmer.
3. Press **Go**: the stage fades to cue 1. Press **Go** again and, while cue 2's 5 second fade runs, press **Stop/Back** to hold it. Press **Stop/Back** again to go back one cue.
4. For a manual fade from cue 1 to cue 2: with cue 1 current, pull **A** and **B** both to 0 (the next cue is loaded), then raise both to 100.

## Keypad

![The keypad](../images/wiki/doc-deck-keypad.jpg)

The keypad is a grid of square keys in five groups, plus six short keys.

- Press a key with right-click. A key is pressed once per click (see "Working the controls").
- Aim at a key for the readout `Key: <printed name>`.
- Most keys add a word to the command line (shown on both monitors) and **Enter** runs the line; a
  few act at once. The printed name is on the key; the command line shows the word in brackets.
- Keys that do nothing yet say so: `<name>: not in this version yet`.
- The key `High` lights its text yellow while Highlight is on. No other deck key changes appearance.

### Upper band, first row

| Key (printed) | Does |
| --- | --- |
| `Displays` | Opens the Displays browser on monitor 1. |
| `Address Patch` | Toggles the Patch display (opens it on monitor 1, or closes it where it is showing). While Patch shows, the command line patches. |
| `ML Controls` | Not in this version yet (open tab 5 instead). |
| `S1` - `S6` | The six softkeys of the current page (see [Softkeys and pages](#softkeys-and-pages)). |
| `More SK` | Next softkey page (1, 2, 3, then back to 1): `Softkeys page 2`. |
| `Live` | Back to Live: leaves Blind, closes Patch, opens the Channels display on monitor 1. |
| `Blind` | Opens Channels on monitor 1 in Blind on the next cue (or the current one at the end of the list); edits change that cue, not the stage. |
| `Scroll Lock` | Not in this version yet. |

### Upper band, two rows

Five groups, each with two rows (top row first):

| Group | Top row | Bottom row |
| --- | --- | --- |
| 1 | `Macro`, `Help`, `Learn` | `Delete`, `Path`, `Effect` |
| 2 | `Query`, `Copy To`, `Recall From` | `Go To Cue`, `Block`, `Assert` |
| 3 | `Label`, (blank key), `About` | `Undo`, `High`, `Fan` |
| 4 (one column) | `Park` | `Capture` |
| 5 | `Escape`, `^`, `Select` | `< Page`, `Page v`, `Page >` |

| Key | Does |
| --- | --- |
| `Macro` | `Macro n Enter` plays a recorded key sequence. |
| `Learn` | `Learn Macro n Enter` starts recording: every key you press afterwards is stored. Press `Learn` again to stop (`Macro 5 learned (n keys)`). |
| `Help` | `Help`, then any key, shows what that key does with an example syntax; the key itself does not run. |
| `Delete` | Deletes a cue, group, sub or palette (type what, then `Enter`). |
| `Path` | `Cue n Path 0` (straight through RGB) or `Path 1` (around the hue circle). |
| `Effect` | `Effect n Enter` runs effect `n` on the selection; `Effect n Out Enter` stops it. |
| `Query` | `Query ... Enter` selects channels by what they hold (for example `Query Full`). `Less Than` / `Greater Than` include equal to. In Patch, `Query Unpatched` selects channels without an address (`Query Unpatched Delete Enter Enter` deletes them). |
| `Copy To` | Copies channels, cues, groups or palettes. |
| `Recall From` | `Recall From Cue 5 Enter` loads a cue's levels into the programmer for the selection. |
| `Go To Cue` | Starts `Cue` on the command line (the same as `Cue`). |
| `Block`, `Assert` | Cue options: `Cue n Block`, `Cue n Assert`. |
| `Label` | `Cue 5` `Label` `Enter` opens a label keyboard on monitor 1 (also for groups and palettes). |
| (blank key) | Not in this version yet. |
| `About` | Toggles the About display. |
| `Undo` | Undoes the last executed command (16 steps): `Undone`, or `Nothing to undo`. With `Shift` it redoes (`Redone`). |
| `High` | Toggles Highlight: the selected channels at full, the rest as they are. The text lights yellow while it is on. |
| `Fan` | Same as `Thru` after `@`: `@ 0 Fan 100` spreads levels over the selection. |
| `Park` | Parks channels (see the Park display). `1 Park Enter` parks at the current output; `1 @ 50 Park Enter` at 50; again unparks. |
| `Capture` | Toggles capture on the selected channels (`Captured 5 ch` / `Released capture of 5 ch`). Captured channels keep manual values through Clear, Sneak and Record. |
| `Escape` | Clears the whole command line and the message. |
| `^`, `Page v` | Scroll monitor 1's list up or down 7 rows. |
| `< Page`, `Page >` | Previous or next tab on monitor 1 (wraps around). |
| `Select` | Not in this version yet. |

### Short keys with printed names

Six short keys sit above the level wheel; their names are printed on the plate above each one.

| Top row | `Tab`, `Flexi`, `Time` |
| --- | --- |
| Bottom row | `Format`, `Expand`, `Data` |

| Key | Does |
| --- | --- |
| `Tab` | `Tab n Enter` opens display `n` on monitor 1. |
| `Time` | The same as the lower band's `Time`. |
| `Format` | Switches the Channels display between tiles and a spreadsheet (`Spreadsheet` / `Table`). |
| `Flexi` | Flexichannel, in Eos order: each press steps All, Patched, Manual, Show, Active, In Use, Selected and View Channels (View only once defined). Selected channels always stay in view. `Shift` `Flexi` is Eos's [Flexi] & {View Chans}: the selected channels (e.g. `Group 9` `Enter`) become the View Channels state, in the order you typed them (`9 + 2 + 7` shows 9, 2, 7), and Live switches to it. The state shows at the top right of Live. |
| `Data` | Press once to show the data behind palette references until the next key; twice to latch it ("Data Latched"). |
| `Expand` | Not in this version yet. |

### Softkeys and pages

`S1` - `S6` press the softkey in that position on the **current page**. The row is on monitor 2 under
its command line; the six cells span the full width (`More SK` is only the deck key). Tapping a softkey on the monitor does the
same as the deck key.

| Page | S1 | S2 | S3 | S4 | S5 | S6 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Patch | High | Home | Select Manual | Univ- | Univ+ |
| 1 (Blind) | Patch | High | Release | Home | Univ- | Univ+ |
| Patch | Proportion | Curve | GM Exempt | Invert Pan | Invert Tilt | Swap P/T |
| Patch, 2 | LD Flags | Unpatch | Preheat | Part | Label | Offset |
| 2 | Format | Blind | Live | Stop FX | B.O. | Capture |
| 3 | Odd | Even | Reverse | Offset | Rem Dim | Trace |

| Softkey | Does |
| --- | --- |
| Patch | Same as the `Address Patch` key. |
| High | Toggles Highlight (selection at the Highlight level, Setup 100 %; the rest of a Next / Last list at the Lowlight preset, Setup, none by default; Setup also has Highlight Rem Dim for the channels not selected). Pressing it again leaves Highlight with no Enter. |
| Release | Blind only: takes the selected channels' data out of the Blind cue or target (in Live it is the Release in Release & Load: press it, then a fader's Load). |
| Home | `1 Home Enter` takes parameters to home (never the intensity). |
| Univ-, Univ+ | Choose the DMX universe (1-64). The Patch and Output Viewer displays follow it. |
| Format, Blind, Live | As the deck keys of the same names. |
| Stop FX | Stops every running effect. |
| B.O. | Blackout on or off: all intensity to 0 until pressed again. |
| Capture | As the `Capture` key. |
| Odd, Even, Reverse, Offset | Selection modifiers: `1 Thru 10 Odd`, `Reverse`, `Offset 3` (every third). |
| Rem Dim | Every other lit channel to 0 (`Rem Dim: n ch to 0`). |
| Trace | Used with Record and Update (`Update Trace`). |

Softkeys that are switched on are outlined in orange on the monitor: Patch (while Patch shows),
High, Blind and Format.

### Lower band

Five groups of keys, in rows from the top:

| Group | Row 1 | Row 2 | Row 3 | Row 4 | Row 5 |
| --- | --- | --- | --- | --- | --- |
| 1 | `Part`, `Cue`, `Record` | `Intensity Palette`, `Focus Palette`, `Record Only` | `Color Palette`, `Beam Palette`, `Update` | `Preset`, `Sub`, `Group` | `Shift`, `Delay`, `Time` |
| 2 (numeric) | `+`, `Thru`, `-` | `7`, `8`, `9` | `4`, `5`, `6` | `1`, `2`, `3` | `Clear`, `0`, `.` |
| 3 | `/`, `Mark`, `Sneak` | `Rem Dim`, `+%`, `Home` | `Out`, `-%`, `Trace` | `Full`, `Level`, `Q Only Track` | `At`, `Enter` (double width) |
| 4 (one column) | `Select Last` | `Select Manual` | `Select Active` | `Last` | `Next` |

Digits and `.` are the dark keys.

| Key | Does |
| --- | --- |
| `Part`, `Cue` | `Cue n Part 1 Time 8` and so on; `Cue n Enter` goes to a cue. |
| `Record` | `Record Cue 5 Enter` and the like; records cues, groups, subs and palettes. |
| `Intensity Palette`, `Focus Palette`, `Color Palette`, `Beam Palette`, `Preset` | Palette words (`IP`, `FP`, `CP`, `BP`, `Preset`): `@ CP 1 Enter` recalls one, `Record CP 1 Enter` stores one. |
| `Record Only` | Records only the manual values. |
| `Update` | Updates the current cue from the manual values (`Update Trace`, `Update Q Only`). |
| `Sub`, `Group` | `Sub 3 @ 50 Enter`, `Group 2 Enter`. |
| `Shift` | Arms Shift for the **next key only**: `Shift` + `Clear` = `Escape`, `Shift` + `Undo` = redo, `Shift` + `Last` = Select Last. Any other key is unchanged, and Shift is used up. |
| `Delay`, `Time` | Cue delay and time (`Record Cue 5 Time 3 / 5` sets up and down times). |
| `+`, `Thru`, `-` | Add channels, make a range, remove channels (`1 Thru 10 - 5`). |
| Digits, `.` | Add to the number being typed (up to 5 characters, and only one `.`). |
| `Clear` | On a non-empty line it takes back the last key (or the last digit of a number). On a finished (empty) line it deselects the channels. It never changes the stage. |
| `/` | Separator between up and down times, or between list and cue. |
| `Mark` | `Cue n Mark` toggles the Mark flag. |
| `Sneak` | `Sneak Enter` releases all manual values (except captured ones); `3 Sneak Enter` releases only those channels. |
| `Rem Dim` | As the softkey: every other lit channel to 0. |
| `+%`, `-%` | Selected channels up or down by 10 (the same as turning the level wheel 10). |
| `Home` | Selected channels' parameters to home. |
| `Out`, `Full` | Level 0 and level 100 (`@ Full`, `@ Out`). |
| `Trace` | Record or update with trace. |
| `Level` | Sets the level of the selection to 80 % (`1 Thru 5 Level Enter`); it needs no `@`. |
| `Q Only Track` | On an empty line toggles Tracking and Cue Only (`Cue Only`); with something typed, it adds `Cue Only` to the command. |
| `At` | The `@` of the command line. |
| `Enter` | Runs the command line. |
| `Select Last` | Swaps the selection with the previous one (`n ch selected`). |
| `Select Manual` | Selects every channel with manual values (`Manual: n ch`). |
| `Select Active` | Selects every channel whose output is above 0 (`Active: n ch`). |
| `Last`, `Next` | Select the channel before or after the last selected one, wrapping through 1-512; the line shows `Chan n`. |

### Try it: set levels from the keypad

1. Press `1` `Thru` `1` `0` `At` `Full` `Enter`. The command line shows `Chan 1 Thru 10 @ Full` and
   the channels come up.
2. Press `Select Active` to select what is lit, then `High` to light it at full while you look.
3. Press `Escape`, then `Clear` on the empty line to release.
4. Press `Next` repeatedly to walk through the channels one at a time.

## Level wheel

![The level wheel](../images/wiki/doc-deck-wheel.jpg)

The wheel sits in a recessed well in the palm rest at the right. It raises or lowers the **selected
channels**.

| | |
| --- | --- |
| Scroll | 2 % per notch on every selected channel. |
| Right-click | The upper half (farther from you) raises, the lower half lowers; the farther from the middle you aim, the bigger the step (1 to 3 %). Holding repeats. |
| Result | Each channel's programmer level becomes its current level plus the step (0-100). The message is `Wheel: n ch @ level`. |
| Readout | `Level wheel: Chan 1-10 @ 50` for a run of channels, `Chan 4 @ 30` for one, `7 chans @ 30` for a scattered selection, or `Level wheel: no channels selected`. The level is the first channel's. |
| Visual | The ribs on the drum move as the wheel turns. |

The `+%` and `-%` keys do the same in steps of 10.

### Try it

Select channels with `1` `Thru` `5` `Enter` (or tap tiles), then scroll the wheel while aiming at it.
Watch the readout and the Live Table change.

## Grand Master and Blackout

These are not on the deck itself. Blackout is the softkey on page 2 (printed `B.O.`) (the Virtual Keyboard copies the Eos one and has no `BO` key); the Grand Master is the fader on the deck.

| Control | Does |
| --- | --- |
| `GM +`, `GM -` | Grand Master up or down by 10 % (0-100). Message `Grand Master 90%`. Readout `Grand Master: 90%`. |
| `BO` / softkey `B.O.` | Toggles Blackout: all intensity to 0 until you press it again. Readout `Blackout: on` or `off`. |

The PSD's bottom line shows the Grand Master (`GM 100%`) and, in red, `BLACKOUT`.

## Network dropdown

The dropdown is the dark bar at the bottom right of the palm rest. It always shows `DMX: <network>`
(or `DMX: none`) in orange with a `v` arrow; the arrow is `^` while the list is open.

| | |
| --- | --- |
| Right-click the bar | Opens or closes the list, which opens **upward** over the deck: one row per DMX network you may send on (public networks, or ones where you have the send role), at most eight. The message says `Pick a DMX network`, or `No DMX network you can send on` when there are none. |
| Right-click a row | Chooses that network (`Output network: <name>`) and closes the list. If you may not send there you get `Error: you can't send on that network`. |
| Readout | The bar: `DMX network: <name>` (or `none`). A row: `Use network: <name>`. |

See [Getting started](getting-started.md#4-pick-a-network).

## Crosshair readouts

| You aim at | Readout |
| --- | --- |
| A deck fader | `Fader 3 (Chan 43): 75%` or `Fader 3: 75%` |
| Fader selection wheel | `Fader selection wheel: Faders 1-40` |
| A bump button | `Fader 3 bump` (`: on`) or `Chan 43 flash` |
| A select button | `Fader 3 select` |
| Master fader A, B | `Master A (up): 100%`, `Master B (down): 100%` (`  manual` when a manual crossfade is running) |
| Master button, Stop/Back, Go | `Master`, `Stop/Back`, `Go` |
| Level wheel | `Level wheel: Chan 1-10 @ 50` |
| A keypad key | `Key: Record` (its printed name) |
| Network bar, a network row | `DMX network: <name>`, `Use network: <name>` |
| A Channels tile | `Chan 3: 75` (output level) |
| A PSD cue row | `Cue 2` (its number) |
| Tab, its close mark, the `+` | `Tab: <name>`, `Close tab`, `Home: Workspace Layout Menu` |
| A softkey | `Softkey: <name>` |
| A Displays browser entry | `Patch [Tab 12]` and so on |
| ML Controls page button, encoder | `Encoder page: Color`, `Red: 100%` |
| A list row or empty list | `List (scroll to move)` |

The readout is hidden when the HUD is hidden (F1).

## Differences from Eos

The keys, softkeys and playback controls follow Eos. Only two things are different on the deck:

- The command line shows `@` where Eos writes `At`.
- You can also type on the command line with the computer keyboard; an unknown word shows `Do you mean ...?` ([Command line](commands.md#typing-with-the-computer-keyboard)).

Keys marked "not in this version yet" above are not wired to anything; they do nothing.

## Setup and cue list additions (Eos gap batch 3)

- **Setup > Manual Timing** (Intensity Up / Down, Focus, Color, Beam; default 0): manual changes and palette recalls fade in those times.
- **Go To Cue Time / Back Time** accept `[Cue]` (the cue's own time); **Timing Disable Time** is the time a Time Disable cue takes (default 0, a cut).
- **Home Preset / Preheat Preset** (System): Home and a `Preheat Preset` channel take their values from a preset. **Startup Macro / Shutdown Macro** run when the desk starts or the block is removed.
- **Cue lists:** `Phantom` (Go does not change the selected cue), Background Priority 1-10 (default 4) and OOS Sync are in About for the list.
