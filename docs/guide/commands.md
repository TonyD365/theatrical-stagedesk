# Command line

StageDesk follows ETC Eos command syntax. If you know how to program an Eos console, type the
same commands here; if not, this page teaches the everyday ones. Every command shown below is
typed with the desk's keys or the computer keyboard and ends with **Enter**.

For the complete reference, use the official
[ETC Eos Family online help](https://www.etcconnect.com/WebDocs/Controls/EosFamilyOnlineHelp/en/Default.htm)
or the free PDF Operations Manual on [ETC's manuals page](https://www.etcconnect.com/Products/Consoles/Eos-Consoles/All-Eos-Downloads/Manuals.aspx).

## How a command line works

The command line sits at the bottom of both monitors. It starts with `LIVE:`, `BLIND:` or `Patch Channel:`
and shows what you have typed so far. Results and errors appear at its right end.

| You press | What happens |
| --- | --- |
| A number on an empty line | The line becomes `Chan <number>`. |
| `Enter` | Runs the command. |
| `Clear` | Takes back the last key. It never changes the stage; `Clear Sneak Enter` is what releases manual values. On a finished line it deselects the channels. |
| `Shift` + `Clear` (Escape) | Wipes the whole line and the message. |
| `Undo` on an empty line | Opens the Command History with the last commands in gold; `Enter` undoes them. |

![The command line shows an error and clears the line](../images/wiki/doc-type-error.jpg)

If a command cannot run, the line is cleared and the message says why (for example `Error: "thru" is not a command.`).
Type it again, or press `Undo` to take back the last command that did run.

## Typing with the computer keyboard

You can build the line from your keyboard instead of clicking keys.

1. Click the command line box on monitor 1 (in the normal view or in the screen view; `Shift` + right-click a monitor opens the screen view).
2. Type a word, then `Space` or `Enter`: `chan 12 thru 14 at 5`. Each word presses the matching key, and `at` is shown as `@`.
3. Type `enter` (or press `Enter` on an empty word) to run the line.
4. `Backspace` on an empty word is `Clear`. `Esc` stops typing.
5. A key whose name has several words is typed as those words: `go to cue 5`, `q only`. The first words wait on the line until the name is complete, so `go` is not taken as `Go` while you are still typing `go to cue`; `goto` still works.
6. `Left` and `Right` move the cursor in the word you are typing (shown as `|`), `Home` and `End` jump to its start and end, `Backspace` and `Delete` remove the letter before or after it. `Backspace` on an empty word takes back the last waiting word.
7. **Labels:** after `label` (typed, or the desk's `Label` key) the words are the label's text, not keys: `sub 1 label Front Wash` and `Enter` names Sub 1 `Front Wash`. Spaces, upper and lower case and punctuation (`- . / ' & ( ) #`) are kept, and the line shows `Sub 1 Label Front Wash` while you type. `Left`, `Right`, `Home`, `End`, `Backspace` and `Delete` edit the whole text. `Enter` stores it and ends the command; no label keyboard opens. `Esc` (or `Backspace` with no text) takes `Label` off the line and leaves the old label. `Enter` with no text keeps the label; the text `label` alone is `Label Label` and clears it (Eos). This works for every labelled object: Cue, Cue List (`cue 1 / label Main`), Sub, Group, the four palettes, Preset, Macro, Effect, Snapshot and Channel, and also after a record command (`record group 6 label Specials`). Labels are cut at 24 characters as before.

![Sub 1 Label Front Wash typed on the command line](../images/wiki/doc-label-typing.jpg)

A word that is not a key shows `Error: "thruu" is not a command. Do you mean "Thru"?` and nothing changes.

## Levels and selecting channels

| Command | Does |
| --- | --- |
| `1 Thru 10 At Full Enter` | Channels 1-10 to 100 %. |
| `1 At 5 Enter` | Channel 1 to 50 % (one digit is tens; `05` is 5 %). |
| `1 Thru 5 + 8 At 60 Enter` | `+` adds channels and `-` removes them from the selection. |
| `At + 3 Enter`, `At - 4 Enter` | Move the selected channels' levels up or down. |
| `@ 0 Thru 100 Enter` | Fan the levels evenly across the selection (the `Fan` key does the same after `@`). |
| `1 Thru 12 @ 50 Thru 70 Fan Repeat 3 Enter` | Fan styles (softkeys after `Fan`): `Center`, `Reverse`, `Mirror Out`, `Repeat n` (the pattern repeats every n channels), `Cluster n` (n clusters of equal value), `Random Channels`, `Forward`. A style stays for later fans that use `Fan` until another is chosen. |
| `Group 2 At 70 Enter` | Group 2 to 70 %. `Group 2 Thru 4` selects groups 2 to 4. |
| `Group Cue 5 Enter`, `Group Sub 3 Enter`, `Group IP 2 Enter`, `Group Effect 4 Enter` | Select the channels of a cue, a sub, an intensity palette (or any palette or preset) or the channels running an effect (in the order they were stored). They combine with `+` and `-`, and `Group Cue 5 At 40 Enter` sets them. |
| `1 @ @`, `1 Full Full`, `1 Sneak Sneak`, `1 Thru Thru 9` | Pressing a key twice: `@ @` is the Setup Level, `Full Full` sets full and ends the line, `Sneak Sneak` releases the non-intensity parameters, `Thru Thru` ignores the Flexi state. |
| `Shift Out`, `Shift +`, `Shift -` | `Shift Out` puts the selection out at once (`Flash Off`); `Shift +` and `Shift -` raise and lower it by the Plus % / Minus % of Setup. |
| `1 At Enter` | Take the manual level off channel 1. |
| `1 Thru 10 Odd Enter`, `Even`, `Reverse` | Keep every other channel of the selection, or reverse its order. |
| `Query Full Enter` | Select the channels that are at full. |

## Manual control

| Command | Does |
| --- | --- |
| `Sneak Enter` | Release all manual values back to the cues (a 5 s fade by default). `3 Sneak Enter` releases channel 3 only. |
| `1 At 50 Park Enter` | Park channel 1 at 50 %. `Park Enter` asks before unparking everything. See [Park](displays.md#park-tab-20). |
| `Address 5 At 50 Park Enter` | Park a DMX address. |
| Select channels, then `Capture` | Toggle capture: captured channels keep their values through Clear, Sneak and Record. |
| `1 Rem Dim Enter` | Dim every other lit channel; `Rem Dim` again puts the stage back. |
| `Highlight Enter` | Highlight mode on the selection (the softkey `High` does the same). |
| `1 Color Home Enter` | Take the color parameters to home; intensity is never touched. |

## Cues and playback

| Command | Does |
| --- | --- |
| `Record Cue 5 Enter` | Store the stage as cue 5. Recording over a cue asks for a second `Enter`. |
| `Record Cue 5 Time 3 / 5 Enter` | Record with up time 3 s and down time 5 s. |
| `Update Enter` | Put the manual values into the current cue. `Update Q Only Enter` changes only this cue and `Update Trace Enter` applies the change to every parameter, stopping at a block. |
| `Go To Cue 5 Enter` | Play cue 5. (`Cue 5 Enter` only selects it.) `Go To Cue 2 / 5 Enter` is cue 5 of list 2. |
| `Go To Cue 4 Complete Enter` | Play cue 4 and the follow / hang cues after it as one fade to the last of them (every cue still fires its macro / execute). `Go To Cue Go To Cue` posts `Complete`. |
| `Go To Cue 4 Minus Links Enter` | Play the cue without its follow / hang, link, macro and execute. With a time: `Go To Cue 5 Minus Links Time Enter`. |
| `Go To Cue 6 Manual Enter` | The master faders run the cue by hand. |
| `Go To Cue Scenes Enter`, `Go To Cue Scenes 2 Enter` | Open the scenes (cues with a `Scene` name) and go to the cue that starts scene 2. |
| `Go To Cue 1 Single Param Enter`, `Multi Param` | Play only the channels of single-parameter (intensity only) or of multi-parameter fixtures. Both combine with `Moves Only` and `Use Marks`. |
| `Cue 5 Alert Time 8 Enter` | Cue Alert: a manual `Go` is expected 8 s after the cue. `Alert Time + 2`, `Alert Time - 3` adjust it, `Alert Time Enter` clears it. Not for cues with follow / hang. |
| `Learn`, `Learn Alert Time` | Learn the time between manual `Go` presses of a list into the alert times; `Learn` again stops. The [PSD](displays.md#psd-tab-2) shows them in the Alert column. |
| `Cue 5 Time 8 Enter`, `Cue 5 Part 1 Time 8 Enter` | Change a cue's time or a part's time. |
| `Cue 5 Follow 2 Enter`, `Cue 5 Hang 2 Enter` | Go on to the next cue by itself after 2 s. |
| `Cue 5 Mark Enter`, `Block`, `Assert` | Set a cue flag. |
| `Filter Focus Filter`, `Filter Zoom Filter` | Record Filters: while `Filter` is held (the key toggles it on the deck), tap a category (`Intensity`, `Focus`, `Color`, `Beam`, `Shutter`) or a parameter button; it lights and "Filter On" is shown. Repeat to take it off, `Clear Filters` takes all off. Record, Record Only and Update then store only the filtered parameters, in cues, presets and palettes; Recall From ignores filters. No filter, or every filter, means everything records. Filters are saved with the show. |
| `Mark Earliest`, `Mark Earliest M`, `Emergency Mark` | After `1 Thru 5 Mark`: `Earliest` marks the channels in the cue after the last one that took their intensity to 0; `Earliest M` the earliest cue in that dark run that already has a mark flag (else as Earliest); `Emergency Mark` with `Earliest M` and no mark flag sets one (Setup > Record Defaults > Emergency Mark = Earliest) or leaves a broken mark in the cue before (Latest). `1 Mark Cue 3` marks cue 3. Record the cue afterwards (or in Blind it goes straight into the blind cue). |
| `1 Thru 10 Focus Mark Enter` | Per-parameter mark: only focus moves in the dark, other parameters move live. |
| `Cue 4 AutoMark Off Enter` | The cue does not AutoMark (its moves happen live). The softkey appears only while AutoMark is on in Setup. |
| `Stage`, `Copy To Enter`, `Shift Stage` | Staging Mode (Live): changes go to a buffer shown in orange (not output); `Copy To Enter` commits them to Live as manual data; `Stage` again leaves and keeps the buffer; `Shift Stage` empties it. The command line ends with `Staging Mode`. Record and Update are refused while staging. |
| `Effect 1 Replace With Effect 2 Enter` | `{Replace With}`: every use of effect 1 (cues, subs, presets and what runs now) becomes effect 2. |
| `Beam Palette 1 Thru 5 Iris 50 Replace With 25 Enter` | Palettes and presets: any Iris value of 50 in palettes 1 to 5 becomes 25. Optional channels before the parameter (`Chan 1 Thru 4 Iris 50 ...`). |
| `Cue 1 Thru 9 Chan 1 Thru 7 At CP 5 Replace With CP 3 Enter` | Cues: the references to color palette 5 on those channels become color palette 3 and take its values (in Blind, leave out `Cue 1 Thru 9` to work on the Blind cue). Leave out `Chan ...` for all channels. |
| `Group 1 Thru 3 Chan 5 Replace With Chan 9 Enter` | Groups: channel 5 is replaced by channel 9 where it stands. |
| `Query Moves Only`, `Track`, `Up Moves`, `Down Moves`, `Live Moves`, `Dark Moves`, `Autoblock`, `Time`, `Delay`, `Marking`, `Broken Mark`, `Gel`, `Keywords`, `Text 3`, `Type 3` | More Query conditions (the softkeys after `Query`; More SK): the moves and flags of the playing cue, channels with a discrete time or a part delay, channels marked for a later cue, a broken mark, a gel colour, any filled text field (`Keywords`), a given text field (`Text n`) or a fixture type number (`Type n`). They combine with `Is In`, `Isn't In` and `Or` as the others. |
| `Off`, `Release`, `Man Override`, then a fader's Load | `Off & Load` fades the list out and keeps its current and pending cues, `Release & Load` also removes the active cue (the first is pending), `Shift & Load` also takes the list off the fader, `Escape & Load` unmaps every fader holding the list or sub, `Man Override & Load` freezes a fade in progress and the fader finishes it (it lets go by itself at the top). `Release` in Blind keeps its job; `Man Override` is on the last softkey page. |
| `Spread`, `System` | `Spread` sets Grouping Spread in the effect editor; `System` opens the Browser (Setup). |
| `Cue 5 Label Enter` | Name a cue on the label keyboard; type the name, `Enter`. |
| `Delete Cue 5 Enter Enter` | Delete cue 5 (the second `Enter` confirms). `Delete Cue 2 Thru 8` works as one command. |
| `Recall From Cue 5 Enter` | Load a cue's values into the selected channels. |

Cue numbers go from 0.001 to 9999.999 (`Cue 5.05`). `Go`, `Stop/Back` and the master pair are described on
[The desk surface](desk.md#centre-column), and the cue list on the [PSD](displays.md#psd-tab-2).

## Groups, palettes and presets

| Command | Does |
| --- | --- |
| `1 Thru 5 Record Group 1 Enter` | Record channels 1-5 as group 1. Numbers take one decimal (`Group 1.5`). |
| `Group 1 Enter` | Select group 1. |
| `Record CP 1 Enter` | Record the selected channels' color as color palette 1. `IP`, `FP`, `BP` are the intensity, focus and beam palettes. |
| `@ CP 1 Enter` | Recall color palette 1 on the selection. |
| `Record Preset 2 Enter` | Record a preset (it can use palettes). `1 Thru 5 Preset 2 Enter` applies it with no `@`. |
| `Group 3 Copy To Preset 6 Enter` | Copy the group's channels into preset 6. |
| `1 Copy To DMX 2 Enter` | Copy the DMX value of channel 1's intensity to channel 2. |
| `1 Copy To 2 From Absolute Enter` | Set channel 2 to channel 1's absolute (not referenced) live levels and parameters. |
| `1 Copy To Live Enter` | Send channel 1's data to the live output as manual data (in Blind, the data of the Blind target). |
| `Cue 3 Copy To Cue 6 Notes Only Enter`, `Scene Only`, `Labels Only` | Copy only the note, the scene (and its Scene End) or the label from one cue to another cue that exists. With `Move To` the source loses it. |
| `CP 1 About` | Show what a palette holds and the cues that use it. |

## Effects, subs and macros

| Command | Does |
| --- | --- |
| `Effect 3 Enter` | Run effect 3 on the selection; `Effect 3 Out Enter` stops it. `Effect 3 Enter` with nothing selected opens the effect editor ([Effects](displays.md#effects-tab-13)). |
| `Sub 3 @ 50 Enter` | Set submaster 3 to 50 %. |
| `Record Sub 3 Enter` | Record the selected channels into submaster 3. |
| `Sub 3 Label Enter` | Name a submaster. |
| `Learn Macro 5 Enter` | Start recording keys into macro 5; press `Learn` again to stop. |
| `Macro 5 Enter` | Play it. |
| `Cue 5 Execute Macro 7 Enter`, `Execute + Snapshot 2`, `Execute - Macro 7`, `Execute Enter` | Cue Triggers: a cue can fire several macros, cues of other lists and snapshots. `+` adds, `-` removes, a target alone removes that kind, `Execute Enter` removes all (it asks first). `Execute Go After Loop` (no extra target) makes the cue after a loop go pending; `Cue 1 / Execute OOS Sync` makes list 1 start the earliest cue from the number played out of sequence. The Ext Links column shows them. |
| `Sub 3 Execute Macro 7 Enter` | Submaster Triggers: the same, fired when the sub comes up from 0 (no OOS Sync or Go After Loop). `Page Subs` then a bump button (or 1 / 2) picks the fader page. |
| `Effect 3 Size 150 Enter`, `Rate`, `H Form`, `V Form`, `Axis -45`, `Attributes 2`, `Restart Effect` | Effect Status overrides of a running effect (0-2000 %, Axis +-180 degrees); `Chan 1 Effect 3 Size 50` overrides one channel (Effect Channels). Record or Update stores them in the cue or sub. The four encoders are Rate, Size, Shape (`Mode` flips H / V) and Axis while an effect is selected. |
| `Macro 5 Mode Background`, `Color Red`, `Toggle Blink`, `Target Other Device` | Macro properties: Default / Background / Foreground, Red / Green / White / Dark, blink on or off (BD), the console that runs it. In the editor `Wait for Entr` stops until Enter, `Wait for Input` until Macro is pressed again. |
| `Update`, `Update Color Palette`, `Reset Update` | The Update dialog names what will change; a kind typed after Update is left out, `Reset Update` puts them back. |

## Patch

Open Patch first (`Address Patch`); the command line then reads `Patch Channel:`.

| Command | Does |
| --- | --- |
| `1 @ 101 Enter` | Patch channel 1 at DMX address 101 (`1 At 1/400` for universe 1, address 400). |
| `1 Thru 10 At 101 Offset 4 Enter` | Patch ten channels with 4 free addresses between starts. |
| `1 At Next Enter` | The next free range of addresses. |
| `1 At Enter` | Unpatch channel 1 (after a confirm). |
| `1 Part 2 At 101 Enter` | Give channel 1 a second address (a part). |
| `1 Label Enter` | Name a channel. |
| `Query Unpatched Delete Enter Enter` | Delete the channels with no address. |

See [Patch](displays.md#patch-tab-12) for the columns, and [Getting started](getting-started.md#5-patch) for the fixture types.

## Displays and show files

| Command | Does |
| --- | --- |
| `Tab 27 Enter` | Open display 27 on monitor 1. A number that can only mean one display (`Tab 5`) opens at once. |
| `Tab 1 . 2 Enter` | A second instance of a display (`1.2` on the tab bar). |
| `Displays` | Open the Browser (File, Setup, Clear, Record Target Lists). |
| `Help` then a key | Shows what that key does, with an example; the key does not run. |
| `Format` | Switch the shown display's format (Live Summary / Table, Patch by Channel / by Address, the PSD formats). |
| `Shift` + `Update` | Quick save of the open show. |

## StageDesk and Minecraft

- **Output.** Each desk sends on one Theatrical DMX network, chosen on its network dropdown, and keeps its own User curve ([Getting started](getting-started.md#4-pick-a-network)).
- **Universes.** A show can use universes 1-64. An address is written `universe/address` (`Address 2/1 At Full Enter`); a plain `513` means 2/1.
- **Size.** 512 channels, 80 submasters on 40 physical faders (two pages), several cue lists with tracking.
- **Mouse.** `Shift` + right-click a monitor opens the screen view with a free pointer for the Pan/Tilt pad, the colour chart and the ML sliders. `Esc` leaves it.

## Batch 4: Staging, Data, Tab Configuration, shortcuts, import / export, Blind Spreadsheet

- **Staging Mode** works in Live and in Blind. Values staged in orange (non-intensity) are committed with `Stage` again. The `Stage` key is lit while staging and blinks while the buffer holds anything after you leave it.
- **Data** (and a tap on a parameter tile) hides and shows parameters and whole categories in the Channels displays; the choice is kept with the show. In the Blind Spreadsheet, hidden parameters leave their columns.
- **Tab Configuration**: the `Displays` menu has a `<Tab> Configuration` row for Playback Status, Cue List, Spreadsheet, Direct Selects, Faders, Color and In Use. Each offers that display's own options (for example Countdown, Master, Cue Keys, Reference Labels, which In Use list).
- **Computer keyboard** (web mirror and in game): `F1` Live, `F2` Blind, `F3` Flexi, `F4` Format, `F5` Expand, `F6` Stage, `F7` ML Controls, `F9` Displays, `Ctrl+` / `Alt+` letters for the other keys. `F8` toggles single-letter hotkeys.
- **Import / Export**: in the File browser, `Export / Import` writes a CSV patch, a CSV cue list and a USITT ASCII cue file (`.asc`) to `config/stagedesk/exports`, and reads the CSV patch and the ASCII cues back.
- **Blind Spreadsheet** (`Format` in Blind): targets (cues, presets, palettes, subs) down the side, channels and their parameters across. Tap a cell to select it; typed values edit that target at once. `Shift+Format` shows intensity only.
- **Cue list and sub filters**: About a cue list or a sub has `Chan Filter` and `Param Filter` rows (tap with a selection, or with Filter keys held, to set; tap again to clear). `C` and `F` show on the fader. Cue lists also have `Exclude From Record`, `Grandmaster`, `Inhibitive Sub` and `Solo`.
- **Multipart and compound channels** (Patch): `9 At 540 Enter` on a patched channel adds part 2; `1 Part 2 At 5 Type <profile>` gives a part its own fixture type, so a dimmer in part 1 plus an RGB part 2 is one channel whose intensity comes from part 1 and color from part 2 (encoders and color picker work in Live). `1 Part 1 Thru 5` selects parts; the Patch table lists parts as sub-rows.
- **Marks**: `1 Mark Cue 9 Enter` for a cue that does not exist asks `Create Mark Cue?`; Enter again makes it. `Cue 5 Mark High Priority` / `Low Priority` flag a mark cue (`mh` / `ml`, capital once used).

## Batch 5a: fans, Patch, faders, effects, show control

- **Fan references and times.** `1 Thru 5 Int Palette 1 Thru 3 Enter` repeats the palettes over the channels (they reference the palettes); with two references (`Int Palette 1 Thru 2`) the channels get the values between them as absolute data. `1 Thru 5 Time 6 Thru 10 Enter` fans discrete times, `Cue 1 Thru 5 Time 6 Thru 10` and `Cue 1 Part 1 Thru 3 Time 6 Thru 8` fan cue and part times, and `Delay` works the same (`1 Thru 5 Delay 6 Thru 8 Fan Mirror`; a channel's discrete delay is recorded with the next cue). Fan styles (`Mirror`, `Reverse`, `Center`, `Repeat n`, `Cluster n`) apply.
- **Patch.** `1 Thru 3 At 3 / Enter` moves channels to universe 3 with the same offsets; `Address 2 /` selects what is patched in universe 2; `Address 2 / Copy To Copy To Address 3 /` moves the whole universe; `Address 2 / Unpatch` unpatches it. `Copy To` offers `Plus Show` (patch and every record target), `Only Show` (record targets, no patch data) and `Only Text` (notes and keywords). `Move To` and `1 Swap 2` always take the whole show along: cues, palettes, subs, groups and effect runs.
- **Text fields.** `Text 1 Label Enter` renames the text field (the Patch column header follows); `Delete Text 1 <word> Enter Enter` deletes that keyword from text 1 of every channel.
- **Stop All.** `5 Stop Effect Enter` stops the effects on channel 5; `5 Stop Effect Stop Effect Enter` puts a Stop All flag on it that the next cue records (`STOP` in the cue list): playing that cue stops effects from any other source on those channels.
- **Faders.** New fader types **Master Only** (starts at Full; `Fader 1 At 30 Enter` sets any fader's level) and **Global Effects** (`Fader 2 Rate / Size / Effect / Out`, `Manual`, and filters `Cue l`, `Sub s`, `Effect e`, `Chan list`; it masters the rate and size of running effects). `Fader 1 Type 8` picks a type by number. `Fader 1 Copy To Fader 4 Attrs Only` copies a fader's properties but not its levels, effects or label. `Update` + a sub's bump updates that sub; `Learn` + a fader's Load opens the Fader Configuration; `Record` + the Load of a fader with a cue list records its next cue; `Stop Effect` + Load stops the effects of that fader.
- **Rate override.** `Rate 5 0 Enter` slows playback to 50 % (up to 2000 %); `Rate` + a fader's Load collects only that fader; `Rate Enter` turns it off and resets to 100 %.
- **Effects.** `Effect 3 Random Modifier 7 Enter` (editor and live): 0 is continuously random, 1-9999 a fixed behavior for Random Group and Random Rate effects.
- **Show control events.** `Event 1 / 1 Level By Address 2 / 1 Enter` sets that address to the incoming level (`Event 1 / 1 At 50 Enter`); `Event 2 / 1 Time After Sunrise 60 Enter` triggers an hour after sunrise (the Minecraft day starts at sunrise, sunset is half a day later); `Event n / m Cue 5` goes to a cue.
- **Displays and Setup.** `Favorite Display` (the star; also in a tab's menu) chooses the display `Displays` opens instead of the Browser; `Lock CIA`, `Collapse CIA`, `Collapse Params`, `Lock Encoders` (an encoder page key unlocks), `Flexi Encoders`, `Hide / Show About Tab`, `Next / Last Unpatched` in About Patch, `Shift + Displays` for the Magic Sheet's Limited Expand Mode. About is linked by default. Setup adds 24 Hour Clock, In-Cell Editing, Record Target Color Brightness, Create Virtual HSB and Display Colors In D65.

## Batch 5b: multicell, Augment3d, Magic Sheet tools, frames

- **Multicell fixtures.** `5 Cells 4 Enter` (Patch softkey page 4) makes channel 5 a multicell fixture of four cells: cell k sits at the address after cell k - 1 (the channel's fixture type once per cell), and the channel is the master. `5 Cells 0 Enter` takes the cells away. `5.1` selects cell 1 of channel 5, `5.1 Thru 5.4` or `5.1 Thru 4` a range, `5.` every cell, `5.0` the master only, `5.2 + 5.4` a list, `1 Thru 4.1` cell 1 of channels 1 to 4, `1 + 2.3` all of channel 1 and cell 3 of channel 2. `5.1 At 50 Enter` sets a cell's intensity as a percent of the master (cells default to full), so the master's `5 At 80` is over all cells. With cells selected the encoders, the keypad and the color picker set the cell's own parameters (intensity, color); other parameters (pan, tilt, zoom ...) go to the master. The cell values are manual data: they clear with `Sneak 0 Enter` / release and are kept with the show; **In cues, palettes and groups:** Record and Update of a cue, a palette or a preset keep the manual cell values (later cues track them like any value; a cell's value recorded as full in a later cue brings it back). A palette recalled on whole channels hands every cell back to the channel (`1 Thru 4 CP 1`); recalled with cells selected (`5.2 CP 1`) it sets those cells. `Minus Cells` (Patch softkey page 5, Group softkey page) after a channel number is its master only (`5 Minus Cells` is `5.0`). `Group Cells` selects only the cells of the fixtures (`1 Thru 4 Group Cells Enter`); `Record Group 7` with cells selected keeps the cells and `Group 7 Enter` brings them back. `5 Edit Multicell 2 / 10 / 0 Enter` puts cell 2 at DMX offset 10 from the channel's address and gives it its own level (the last number 0, 1 is mastered); `Edit Multicell 0` puts the standard layout back, alone it lists the layout. `5 Thru 8 Convert to Cell Enter` turns four patched channels of one type into the cells of channel 5 (each keeps its address as the cell's offset; channels 6 - 8 are unpatched). `Cells Off` and `Masters Off` (Patch softkey page 5) switch Flexichannel to show only the masters or only the cells of multicell fixtures; Live shows a tile for every cell (`5.1`, `5.2` ...) after its master and a tap on a cell tile selects the cell.
- **Augment3d.** Tab 38 is a 3D view; `5 Position x / y / z Enter` and `5 Orientation yaw / pitch / roll Enter` set where a fixture is (see [Augment3d](displays.md#augment3d-tab-38)). `Augment3d` in the Patch softkeys (or the button on the Patch tab) switches the Patch sub-tab.
- **Magic Sheet layout.** `Line`, `Box`, `Array 4 / 3`, `Align 1` / `Align 2` in the Magic Sheet editor (see [Magic Sheets](displays.md#magic-sheets-tab-3-and-magic-sheet-list-tab-14)).
- **Frames.** In a tab's tools menu: `Frames: ...` splits the monitor; Lock Frame and Open New Tabs In This Frame belong to a frame (see [Displays](displays.md)).

## Differences from Eos

There are only two:

1. **Computer-keyboard words on the command line**, with `Do you mean ...?` for a word that is not a key ([above](#typing-with-the-computer-keyboard)).
2. **`@` is shown for At** on the command line (`1 @ 50 Enter` is `1 At 50 Enter`).

Everything else (syntax, displays, keys, behaviour) follows the Eos manual.
