# Changelog

## 2.3.0 (2026-12-19)

### Eos look
Desk screens and the desks themselves now look like Eos; placed desks must be broken and placed again (new footprint).
- **Bigger monitors on the SD-1 and SD-X:** the glass is taller (26 to 35 units) and wider (46 to 58 units, about 26%). Text keeps its size; the extra width opens up the column spacing and margins on every display instead of squeezing in more columns, and rows are taller. The whole control surface is scaled up to match: the deck is as wide as the two monitors (keys, faders, encoders, wheels and labels grow in proportion, they are not spread out), so the SD-1 is now 8 blocks wide and 4 deep and the SD-X 10 wide and 4 deep, with no overhanging or half-empty blocks. Desks placed with an earlier version need to be broken and placed again.
- **Eos look, step 1 (Home / Live screen):** the desk screens use the Inter typeface instead of the Minecraft font (characters it lacks, such as Chinese, still come from the Minecraft font). The Home screen is redrawn to Eos sizes: one continuous 29-column channel grid (Group Channels By 5 is now off by default), Eos text sizes in Inter Medium, the Eos top bar (page buttons, wand, fixture, camera and keypad icons, clock), the List / Proportional cue table with two-line headers, the tab bar and the command line ("User 1" at the right).
- **Eos look, step 2:** Eos-height command line (one thin line) and tab bar; tabs as wide as their label, the close mark only on the front tab; the cue table and channel grid fill the screen as on Eos; smooth line icons (gear, +, wand, fixture, camera). All screens use shared Eos colours (amber, panels, edges, labels) and Eos list density (20 px rows, Eos text size).
- **Eos look, step 3 (Home):** Eos-size channel cells (rounded edge, number band, line, black level band, foot; 32 a row), boxed rounded tabs with the gear in its own box, a thin Eos top bar, and monitor 1's Eos bottom rows: the triangle row, the command line with search icon, User / Offline boxes and status circle, and the softkey row (encoder categories, CL graphic, Preview Address ... More SK).
- **Tabs fill the taller monitors:** the Color Picker (CIE chart with its side strip and controls, and the colour palette grid), the Effect editor graph, Direct Selects buttons, Fader Configuration page rows and the Output Viewer rows stretch to the whole tab; text keeps its size.
- **Scrolling:** the Patch type picker and every ML Controls area now scroll with the mouse wheel in game (they did only on the web page), and lists scroll by dragging: hold the button and move the crosshair in game, or drag on the web mirror. The Patch display drops the orange "Patch" title Eos does not have.

Eos gap batch 5b (builds on batch 5a): multicell fixtures, frames, Magic Sheet layout tools and the Augment3d display.

### New
- **Multicell fixtures:** `5 Cells 4`, cells `5.1`, `5.1 Thru 5.4`, `5.` (every cell), `5.0` (master); cell intensity as a percent of the master, cell colors, one address block per cell, saved with the show.
- **Frames:** each monitor splits into up to 16 frames with their own tabs; Lock Frame and Open New Tabs In This Frame belong to a frame; saved with the show.
- **Magic Sheet editor:** `Line`, `Box` (behind the other objects), `Array`, `Align`.
- **Augment3d (Tab 38):** a 3D view of the rig on the desk screen with orbit and zoom, tap a fixture to select its channel, tap or drag the floor to aim selected moving lights, staged aim previewed in orange; Patch **Augment3d** sub-tab with `Position` and `Orientation` per channel.

### Finished later in batch 5b
- **Multicell:** cell values are recorded into cues (and track), palettes, presets and groups; `Group Cells`, `Minus Cells`, `Convert to Cell`, `Edit Multicell` (DMX offset, own level) and Flexichannel **Cells Off / Masters Off**; Live shows a tile per cell.
- **Frames:** up to 16 frames, 9 and 16 frame layouts, **Split Frame**, **Merge Frame** and **Edge In / Out** resize rows in the tab tools menu; each frame lays its tab out at the frame's real size (rows and columns reflow, text stays normal size); own layouts are saved.
- **Magic Sheet:** `Obj Position x / y` (free positions for objects and channels), `Obj Group` (objects move together) and `Background n` (a .png from config/stagedesk/magicsheets behind the objects, drawn as a real texture at full resolution and true colours, saved by name).
- **Augment3d:** aiming and the drawing use the fixture's yaw, pitch and roll.
- **Magic Sheet background:** the picture is a real texture (full resolution, true colours) under the objects.
- **Frames:** every frame lays its tab out at its own size, like Eos, instead of a scaled copy.
- **Groups:** a tap on a group (Group List, Direct Selects) brings back its recorded cells like `Group n Enter`.

### Still not in Eos terms
- Augment3d: no scenic models, MVR / GDTF, tethering or view modes (the Minecraft world is the scene).
- Magic Sheet: no per-object pixel sizes; the web mirror still shows the background in coarse blocks.

---

Eos gap batch 5a (builds on batch 4): fans of references, times and delays; Patch Copy / Move with the show; Swap; universes; Stop All; Master Only and Global Effects faders; Rate override; Random Modifier; show control Level By Address and sunrise / sunset; CIA, About, encoder and Setup switches.

### New
- **Fan references and timing:** `Thru` over palettes (referenced when more than two, absolute between two), times, delays (`Cue` parts too), with the fan styles.
- **Patch:** `At u /` and `Address u /` select, move and unpatch a universe; `Copy To` with `Plus Show`, `Only Show`, `Only Text`; `Move To` and `Swap` through the whole show.
- **Text fields:** rename `Text 1`..`10` and delete a keyword from every channel.
- **Stop All** (`Stop Effect` twice, recorded in cues, shown `STOP`), `Stop Effect` on channels and on a fader.
- **Faders:** Master Only and Global Effects types, `Fader n At level`, `Fader n Type k`, `Copy To ... Attrs Only`, `Update` + sub bump, `Learn` + Load, `Rate` + Load, `Record` + Load for the next cue.
- **Rate override** with `Rate n`, **Random Modifier** for effects, channel **discrete delays**.
- **Show control events:** Level By Address and Before / After Sunrise / Sunset.
- **Switches and Setup:** favorite Displays display, Lock / Collapse CIA, Collapse Params, Lock and Flexi Encoders, hide About tabs, Next / Last Unpatched, Magic Sheet Limited Expand, 24 Hour Clock, In-Cell Editing, Record Target Color Brightness, Create Virtual HSB, Display Colors In D65. About is linked by default.

### Not done in batch 5a
- Icon library, scroller fan curves (this app has no scrollers); Collapse CIA, Flexi Encoders, Collapse Params, Record Target Color Brightness, Create Virtual HSB and D65 keep their state, keys and Setup items but do not change the drawing yet (screen redesign is on feat/eos-look).

---

Eos gap batch 4 (builds on batch 3): Staging in Blind, Data and tile hiding, Tab Configuration, Eos keyboard shortcuts, CSV / ASCII import and export, Blind Spreadsheet, cue list filters and Exclude flags, Create Mark Cue and priority marks.

### New
- **Staging Mode** in Blind too, staged parameters in orange, `Stage` key LED (lit / blinking).
- **Data** key and parameter tiles hide parameters and categories; kept with the show.
- **Tab Configuration** menus for Playback Status, Cue List, Spreadsheet, Direct Selects, Faders, Color and In Use.
- **Computer keyboard shortcuts** (F-keys, Ctrl / Alt letters, F8 hotkeys) in the web mirror and in game.
- **Import / Export** in the File browser: CSV patch, CSV cues, USITT ASCII cues (export and import).
- **Blind Spreadsheet**: targets down, channels and parameters across, immediate edits, `Shift+Format` for intensity only.
- **Cue list / sub Chan Filter and Param Filter**, cue list **Exclude From Record / Grandmaster / Inhibitive Sub / Solo**.
- **Compound channels:** a part's own fixture type adds its parameters to the channel (dimmer + RGB part works as one channel); `Part 1 Thru 5` selects parts.
- **Create Mark Cue?** prompt and **High / Low Priority** mark cues (`mh`, `ml`).

### Not done in batch 4
- Frames layout with Lock Frame, Magic Sheet layout tools, Multicell fixtures (large; left for a later batch).

---

Eos gap batch 3 (builds on batch 2): Cue and Submaster Triggers, Effect Status overrides, Setup timing items, macro properties, Update dialog, Phantom lists.

### New
- **Cue Triggers:** several per cue (macros, cues of other lists, snapshots) with `Execute`, `+` and `-`; `Go After Loop`; `OOS Sync` on an executed list; shown in Ext Links and About. Submasters take the same triggers; `Page Subs` pages the faders.
- **Effect Status:** Rate, Size, H Form, V Form (0-2000 %), Axis (+-180), Attributes and Restart Effect on running effects, with the four encoders; per-channel overrides (Effect Channels); stored by Record and Update.
- **Setup:** Manual Timing (Intensity Up / Down, Focus, Color, Beam), `[Cue]` for Go To Cue Time and Back Time, Timing Disable Time, Home Preset, Preheat Preset, Startup and Shutdown Macro.
- **Macros:** Mode (Default / Background / Foreground), Color, Toggle Blink, Target Device, Wait for Entr, Wait for Input; several macros can fire from one cue.
- **Update dialog** with `Reset Update` and per-kind exclusion; cue list `Phantom` and Background Priority.

### Not done
- String / Relay / MIDI Raw / OSC triggers and Hold Last Look (no hardware), cue list Exclude flags and Channel / Parameter Filters, and the real Blind Spreadsheet.

Eos gap batch 2 (builds on batch 1): Record Filters, Replace With, Mark variants, playback keys, Staging Mode and more Query conditions.

### New
- **Record Filters:** `Filter` then a category or parameter button (`Clear Filters` takes them all off); Record, Record Only and Update store only the filtered parameters in cues, presets and palettes. Saved with the show. Chan / Param filters on faders are not done.
- **{Replace With}:** palettes and presets (`Beam Palette 1 Thru 5 Iris 50 Replace With 25`), cues (`Cue 1 Thru 9 Chan 1 Thru 7 At CP 5 Replace With CP 3`), effects (`Effect 1 Replace With Effect 2`) and groups (`Group 1 Chan 5 Replace With Chan 9`).
- **Mark variants:** `Mark Earliest`, `Earliest M`, `Emergency Mark` (and Setup > Record Defaults > Emergency Mark), `Mark Cue n`, per-parameter marks (`1 Thru 10 Focus Mark`) and `{AutoMark Off}` per cue; reference marks run at the named cue. Not done: the "Create Mark Cue?" prompt, priority marks and AutoMark Off on cue parts.
- **Playback keys:** `Off`, `Release`, `Man Override` and `Escape` / `Shift` with a fader's Load; `Spread` (effect Grouping) and `System` (opens the Browser) no longer say "not in this version yet".
- **Staging Mode:** `Stage` keeps changes in an orange buffer that is not output; `Copy To Enter` commits them to Live, leaving keeps the buffer, `Shift Stage` clears it. Live only.
- **Query conditions:** Moves Only, Track, Up / Down / Live / Dark Moves, Autoblock, Time, Delay, Marking, Broken Mark, Gel, Keywords, `Text n` and `Type n`.

### Changes
- `Release` in Live waits for a fader's Load (it answered "Release is a Blind function" before; Blind {Release} is unchanged).

Eos gap batch 1: more of the Eos manual's shortcuts, Go To Cue modifiers, Cue Alerts, Fan styles and Copy To variants.

### New
- **Shift and double presses (as Eos):** `Shift Out` puts the selection out at once (`Flash Off`, like `Shift Full` flashes it to full); `Shift +` and `Shift -` are +% and -% (the Setup step). `@ @`, `Full Full`, `Sneak Sneak` and `Thru Thru` were checked against the manual and are covered by tests.
- **Record Defaults in Setup:** Auto Playback (off: a stored cue or sub does not play and manual levels stay), Record Effects In Presets (off by default as Eos; shows saved before keep it on), Break Nested and Update Last Ref (the update modifiers, switched off they are not applied) and Intensity Cue Only (an intensity update stays in the cue and does not track into the next one). Saved in the show; old shows load with the Eos defaults.
- **Go To Cue modifiers:** `Complete` (the cue and its follow / hang cues as one fade; `Go To Cue Go To Cue` posts it), `Minus Links`, `Manual` (the master faders run the cue), `Scenes` (list the scenes, `Scenes 2` goes to the cue that starts scene 2), `Single Param` and `Multi Param`. Timecode is not offered.
- **Preview in Live / Blind Summary:** the `{Preview}` softkey shows another cue's intensities under the live values (Previous, Pending, Next / Last, `Cue n`).
- **Cue Alerts:** `Learn` `{Learn Alert Time}` learns the time between manual Go presses; `Cue n Alert Time t` (also `+` / `-`) sets it; the PSD has an Alert column (counts up red while learning, counts down after a manual Go, gold under 5 s, green at 0). Saved with the cue.
- **Fan styles:** Center, Repeat n, Cluster n, Random Channels and Forward next to Reverse and Mirror Out; the style stays for later fans that use `Fan`. `At 10 Thru 30 Fan Mirror` (the Eos order, `Fan` after the values) works now; it gave an error before. Fan Curve is a Patch attribute of scroller fans and is not offered (no scroller fan parameter).
- **Group from a Cue, Sub, palette or Effect:** `Group Effect 4 Enter` selects the channels running the effect; `Group IP 2 Enter` no longer inserts an `At`.
- **Copy To variants:** `DMX`, `From Absolute`, `Live` for channels; `Notes Only` and `Scene Only` (and `Labels Only`) for cues, also with Move To. Their softkeys appear after Copy To.

### Changes
- A new desk records effects into presets only when Setup > Record Effects In Presets is on (Eos default). Shows saved before keep recording them.

### Credits
- Inter typeface, Copyright (c) 2016 The Inter Project Authors (https://github.com/rsms/inter), SIL Open Font License 1.1 (assets/stagedesk/font/inter-ofl.txt).


## 2.2.1 (2026-12-18)

A small update: SD-1 faders behave as non-motorised faders, and the Handbook covers the new features.

### Fixes
- **SD-1 faders are not motorised (as ETC Element 2):** a page or bank change no longer makes the faders jump. Each fader stays where it is; if that is not the level of what it now runs, it does not take over until it reaches or passes through the level (Eos fader mismatch). The fader status bar shows the Eos arrow (up: raise the fader to match, down: lower it), the PSD Fader Display shows the fader's own position too, and the hover readout says which way to move. The same rule applies after a snapshot, a Load or a level set from the keypad, for channel and submaster / playback faders. The master pair is not paged and always controls. The SD-X keeps its motorised faders. The web mirror marks the level beside a mismatched fader's cap. Fader positions are saved; older shows load with every fader at its level.

### Docs
- **Handbook:** new sections on framing shutters, the animation wheel and prism rotation; the Minecraft 1.19.2 versions and their limits; installing the Theatrical: Extra Lights fixture pack.

## 2.2.0 (2026-12-18)

A medium update: framing shutters, animation wheel and prism rotation as on Eos, Extra Lights heads that light up and use all their modes, a PSD that looks like Eos, and better typing on the command line (Go To Cue as words, arrow keys, labels typed on the line).

### New
- **Framing shutters, animation wheel, prism rotation (as Eos):** new parameters Thrust and Angle for shutters A to D, Frame Rot, Prism Rot, Animation and Anim Rot. The Shutter category has the framing parameters and Image has the prism rotation and the animation wheel; a category with more than four parameters has encoder pages (press its key again). [Shutter] with a framing fixture selected opens ML Controls at the shutter controls: a graphic of the four blades with Thrust Home, Angle Home and A>D. {Shutter} softkey for selective stores. Old shows load unchanged, with the new parameters at home.
- **Extra Lights lights that stayed dark:** their shutter channel is closed at DMX 0, and the desk sent 0 for Strobe home. New slot name `shutter strobe` (255 = open), used by the pack for the gobo heads' 29ch mode, the Strobe 6ch, Blinder 1x1 5ch and Atomic Tilt 7ch modes. Update the pack and keep the fixtures patched.
- Fixture profiles: slot names `prism rotation`, `animation`, `animation rotation`, `framing rotation`, `shutter a thrust` / `shutter a angle` (a-d), and `shutter 1a` to `shutter 4b` for fixtures with two insertions per blade (worked out from Thrust and Angle). The Extra Lights pack uses them in the 19ch and 29ch modes.

### Fixes
- **Typing on the command line:** a key name of several words can be typed as its words, `go to cue 5`: `go` waits until the name is complete instead of pressing `Go` and running the next cue. `Left`, `Right`, `Home`, `End` and `Delete` move and edit in the word being typed, in game and on the web mirror.
- **Labels typed on the command line:** with the computer keyboard, the words after `Label` are the label's text: `Sub 1 Label Front Wash` `Enter` names the sub, keeping spaces, case and punctuation; the editing keys work in the text, `Esc` cancels and leaves the old label, `Enter` with no text keeps it, `label` alone clears it (`Label Label`). The label keyboard no longer opens when typing with the keyboard (the desk's own keys still open it). Every labelled object: Cue, Cue List (new: `Cue 1 / Label`), Sub, Group, palettes, Preset, Macro, Effect, Snapshot, Channel, also after Record. In game and on the web mirror. Saved shows keep their labels.

### Changed
- **PSD looks like Eos:** the Expanded Cue List (Tab 2) is redrawn after a real Eos: the flags each in their own one-letter column (M, B, A, P, M/V, R) under an `LTP` title, a second header row, two-line Int Up / Int Down headers, one rounded time box across both columns when up and down are equal, Focus / Color / Beam only when the category has its own time, the current cue in a yellow pill on a lighter band, dark rounded panels with grid lines, and the Master strip (list, master level, current and next cue) under the list. Scene, FX and Ext Links follow Label; Notes is past the right edge, as Eos hides it by default.

## 2.1.0 (2026-12-15)

A bigger update: StageDesk runs on Minecraft 1.19.2 too, the fixture library can be extended with files, and the Patch display has a fixture picker.

### New
- **Minecraft 1.19.2:** StageDesk now runs on Minecraft 1.19.2 as well, on Fabric and on Forge (jars `+mc1.19.2`). Theatrical for 1.19.2 is an early Theatrical (1.0.0-alpha.3) without DMX networks: the desk shows one network, **Theatrical**, and only universe 1 reaches the fixtures (its moving light). On 1.19.2 the desk draws without Sodium's fast vertex path (Sodium 0.4 has none). 1.20.1 is unchanged.

### Fixture library
- Fixture profiles: the fixture library can be extended with JSON files in `config/stagedesk/fixtures`, or by a mod, with no code change (docs/guide/fixture-profiles.md). Slots can be spare and can be 16-bit (fine byte). Invalid files are logged and skipped.
- Saved shows keep a channel's fixture type by a stable id (maker|model|mode) as well as its list position, so changes to the library do not change existing shows; a type that is no longer loaded becomes a Dimmer with a message. Old shows load as before.
- Fixture profiles read as a resource pack (`assets/<namespace>/stagedesk/fixtures`, `.../textures/stagedesk/gobos`): from `config/stagedesk/packs` (server and client), from the client's resource packs (re-read on F3+T, channels keep their fixtures) and from mod jars. The server must have the same pack as the players.
- Gobo wheels in profiles: named positions with a picture each (a 16 x 16 bitmap), shown as pictures on the ML Controls Image tool and as names where the gobo value is shown.
- Library: profiles for Theatrical: Extra Lights, with the mod's own mode names and the channel order read from its jar. The Mac VIP (7ch - Standard, 10ch - Extended) is built in; the pack `fixture-packs/theatrical-extra-lights` has every lamp of the mod in every mode, including the three modes of the gobo and beam heads (10-Channel Mode, 19ch - Framing Shutters, 29ch - Profile 16bit; before, only the 29ch one was there, so a light left in its default mode was patched wrongly), with each light's real gobo wheel and the mod's own gobo pictures (MIT, see its NOTICE). Pick the profile whose mode matches the mode on the light block. The hard-coded Mac VIP 10ch entry became a profile; shows keep finding it through `aliases`. Not yet tried with a real Extra Lights block.
- Patch: tapping a channel's Type cell opens a fixture type picker (a scrolling list of the whole library, current type highlighted) instead of cycling to the next type.
- Patch: changing a channel's type (picker or `Type` on the command line) never unpatches other channels any more; an overlap is only reported in the message and marked `!`.

## 2.0.2 (2026-12-15)

### Fixes
- **Web mirror:** two quick clicks on Live tiles are two taps again, not a `Thru` range (a page click was counted as a drag across tiles).

## 2.0.1 (2026-12-15)

A small update: two fixes for the desk, a smoother web mirror, and a picker in Patch.

### Fixes
- **Live table:** tapping channels picks single channels (a tap adds one, a tap on a selected channel takes it out, a double tap keeps only that one). Two taps no longer turn into a `Thru` range; for a range drag across the table, or hold Shift and tap.
- **Patch:** changing a channel's type never unpatches other channels any more. Before, going through a wide fixture type with the Type cell left the channels after it without an address, and going back to Dimmer did not restore them. Overlaps are reported in the message and marked with `!` in the Output column.

### New
- **Patch fixture picker:** tap a channel's Type cell to open a list and pick the fixture type, instead of cycling through every type.
- **Web mirror:** faders, master and rate follow the pointer at once while you drag them, drags send one request at a time, and the page is refreshed faster after a click.
- **Handbook:** the Theatrical: StageDesk Handbook (167 pages, PDF) is on the website and its source is in `docs/handbook`.

## 2.0.0 (2026-12-14)

StageDesk 2.0.0 turns the desk into a replica of ETC Eos. The command line, keys, softkeys and displays now follow the official Eos manual (v3.3.10), so an Eos programmer can sit down and work without learning anything new. Only two things differ from Eos: you can type words on the command line with your computer keyboard (it asks "Do you mean ...?" when unsure), and the At key is shown as `@`. This release also adds a web mirror of the desk and moving lights that follow players.

![Typing on the command line](docs/images/wiki/doc-typing.jpg)

### Command line
- Eos syntax throughout: a number on an empty line posts `Chan`, `1 Thru 10 Full Enter`, `At + 3`, `At / 50`, `At / / 239` (DMX), selections keep the order you typed, `+` and `-` edit them.
- Click the command line and type with the keyboard: a word and Space presses that key (`chan 12 thru 14 at 5`); an unknown word is an error with "Do you mean ...?".
- `Clear` never touches the stage (it takes back a key); `Undo` opens the Command History and `Enter` undoes, 100 steps, with `{Redo}`.
- Cue numbers from 0.001 to 9999.999, groups and palettes with one decimal (`Group 1.5`), universes 1-64 with `universe/address`.

### Cues and playback
- Fades are per channel; Assert, Mark and AutoMark, Block, links and loops, parts, follow and hang, rate, curves, preheat, cue notes and Scene End.
- Cue lists with priority, Back and Go From, Stomp and Master type; Partitions and Solo Mode; the Cue List Index shows every list with its current and pending cue.
- Fader playbacks run the same cue engine as the master: Fader Configuration sets the type and what both buttons do, and the master pair can be a Manual Master.
- `Go To Cue` runs on the playback that holds the list, with all the Eos time options (`Time`, `Out`, `0`).

![The Split PSD](docs/images/wiki/doc-psd-split.jpg)

### Palettes, presets and groups
- Intensity, focus, color and beam palettes and presets, with Absolute, Locked and By Type options; selective Record by category or parameter.
- Update `{Make Absolute}`, `{Ref Only}`, `{All}`, `{Last Ref}`; `Recall From`, `Copy To`, `Move To` into cues, palettes, presets and subs.
- Groups with subgroups (parentheses), icons, and the blind Group List editor (`{Insert Before}`, `{Reorder}`, `{Reverse}`).
- `[About]` on any target shows its contents, options and the cues that use it.

### Effects
- The Eos effect editor: step, absolute and relative (linear, focus, color) effects with entry and exit modes, grouping, trail and attributes.
- Learn Time samples the BPM from your taps; `Effect n BPM x` on a running effect is a cue level override, recorded with the cue.
- Effects are copied into cues, subs and presets, and track through cues until one stops them (`Stop FX`).

### Subs and faders
- 999 submasters, any sub or palette on any fader with `Load`, button options (Bump, Solo, Off, Assert, Group Select, Freeze, Release, Start-Stop Effect, Macro) and fader types such as Rate Master and Effect Master.
- Exclusive subs shield their channels (only Park beats them); Exclude From Record and Exclude From Grandmaster flags (`NoRec`, `NoGM`).
- Temporary fader lists: `Load`, then presets or palettes, and Enter makes a cue list with one cue per item.

### Displays
- Rebuilt after Eos: the CIA browser on monitor 2, Home (Layout Options, Single Monitor Snapshots, four Workspaces), Quick Access pop-ups, scrolling lists, the tab tools menu and Eos tab names.
- Live Summary and Live Table, Blind and the Blind spreadsheet, Playback Status Display in three formats (Expanded, Split, Fader Display), Direct Selects with pagers and a Custom bank.
- Patch with parts, Text fields and Output values; the sACN Output Viewer with a side panel; About Channel with sections; ML Controls rebuilt with Zoom, Iris, Edge, Frost, Strobe, Gobo Rot and Prism.

![Home: Workspaces](docs/images/wiki/doc-home-workspaces.jpg)

### Color
- The Color Picker has xy, u'v', HS, HSB, RGB and CMY views, Tint and Spectrum, and gel match modes (Brightest, Spectral, Hybrid).
- A Gel Picker window with Rosco (Roscolux, E-Colour+, Roscolene, Cinegel), Lee, GAM and Apollo libraries, Find by number or name; a channel colored from a gel shows `G`.
- Color paths per channel in a cue, drawn on the Color Path display with a scrub bar and Replay.

![The Gel Picker](docs/images/wiki/doc-gel-picker.jpg)

### Magic Sheets and snapshots
- Up to 99 Magic Sheets with objects for groups, palettes, presets, macros, cues, subs, effects, snapshots, faders, console keys, softkeys, commands and pixel maps; size, shape, font and color; Quick Layout and Quick Target; zoom.
- Snapshots can hold Monitors, Faders, Encoders and Direct Selects, and record one monitor or both.

![A Magic Sheet](docs/images/wiki/doc-magic-sheet.jpg)

### Show files
- A world-wide Show File Archive: every desk in the world sees the same shows, each save adds a dated version, `Shift` + `Update` saves quickly.
- Browser > File has Save, Save As, Open, Merge, New and Delete, the save warning, the partial open and merge screen (choose parts, Start / End, cue lists, Merge Channels, Merge Patch).
- Shows saved by earlier versions load unchanged; cue numbers saved in tenths convert on open.

![Open a show: choose its parts](docs/images/wiki/doc-file-parts.jpg)

### Web mirror
- Both monitors and the key surface in a browser on your computer, live: click, drag, use the wheel and type on the command line.
- Listens on `127.0.0.1` only (port 7711), with a random token in the address that the chat shows when you join a world.
- Click any desk in game to bind the page; once bound there is no distance limit. Pop out each monitor and the surface into its own window.

### Player tracking
- Moving lights follow players: Trackables (the players) and Focus Points (fixed, or tracking a player at a height), with `Focus Point n`, `Track`, `Height`, `Fixed` and `Record Focus Point`.
- Pan and Tilt are worked out every tick from the patched fixture's position; following is stored like an effect and can be recorded in cues.

### Removed
- Auto Patch and the Patch Footprint column (not in Eos).
- Tab 41 (Video Stream) and Tab 42 (File): the Browser on monitor 2 replaces them.

## 1.5.0 (2026-12-04)

- **Forge 1.20.1**: StageDesk now also runs on Forge (47 or newer), with Theatrical and Architectury API for Forge.
  Every feature is the same as on Fabric; the Forge jar is `stagedesk-forge-<version>+mc1.20.1.jar`.
- On Fabric, Architectury API (already needed by Theatrical) is now listed as a dependency of StageDesk too.
  Worlds and shows are unchanged.

## 1.4.2 (2026-11-30)

- **Cheaper to draw**: the desk and what its displays show are kept apart in video memory instead of being sent again
  vertex by vertex every frame; displays are drawn again at most ten times a second, and a desk off the screen isn't
  drawn. With a shader pack on, the desk is drawn as before.
- The server only looks through submasters that are up when keeping their positions; with 512 channels it went
  through 80 submasters for every parameter each tick.

## 1.4.1 (2026-11-29)

- The Layout Sheet and Pixel Map have a cell for every one of the 512 channels: 8 rows show at a time, the mouse wheel scrolls (also in edit mode), and the title counts the rows. Channels 121-512 no longer have to be swapped in to be seen.

## 1.4.0 (2026-11-29)

- 512 channels per desk (was 120), one for every address of the universe. The panel is unchanged: the Live table scrolls with the mouse wheel and counts `1-120 of 512`; faders still reach channels 1-120; the Layout Sheet and Pixel Map keep 120 cells, and edit mode moves any channel in.
- Shows are stored more compactly (palette references, parameters and submaster values only where set), so big shows stay well inside the network limit. Shows saved with 120 channels load as before.

## 1.3.0 (2026-11-29)

- Shift + tap multi-selects: press Shift, then tap channels on a display to add each to the selection (tap a selected one to take it out). Shift stays on until another key.
- Moving lights never jump: pan and tilt glide to every new position (about 1.5 s for a full sweep, easing out at the end), whether the move comes from a cue, a submaster, an encoder or a command. Cue times still set how long a cue's move takes.
- Submasters latch their parameters: raising a submaster that holds positions, colours or beam moves them to its values, and they stay there when the fader goes back to 0 (latest takes precedence). Only the intensity follows the fader.

## 1.2.0 (2026-11-29)

- Flexichannel: the Flexi key now chooses which channels the Live table (and its spreadsheet format) shows. Flexi steps Patched, Selected and All; Shift Flexi steps through All, Patched, Selected, Active, Manual, Show, In Use and View Channels. View Channels is a custom set kept in the order you typed it, so you can sort the table yourself. The state is saved with the desk.

## 1.1.1 (2026-11-29)

- Fix: patch addresses no longer overlap. Changing a channel's fixture type in Patch (for example to a 7-channel Moving Light) unpatches the channels whose addresses it now covers, instead of letting their dimmer levels overwrite the light's colour, pan and tilt. `Patch` on several channels lays them out back to back by footprint, and the Patch display marks any remaining overlap with OVERLAP.

## 1.1.0 (2026-11-29)

- Docs: the README, the website and the guide (getting started, FAQ) now cover both desks, with an SD-X screenshot.
- New desk: StageDesk SD-X, a larger console (8 blocks wide) on the same software, laid out like a flagship desk. It has one wide display panel with the two touchscreens, four target columns of ten keys, two playback modules of five motorised faders with lit scroll wheels and fader displays, a main playback column, the keypad with its softkey touchscreen and level wheel, eight mini encoders, and a portrait encoder screen with six large encoders.

## 1.0.0 (2026-11-29)

First stable release: every display and control of the console works.

- Displays browser: every display has a drawn pictogram icon instead of a text abbreviation.
- Effect Channels display (tab 8): every channel an effect runs on; tap to stop the effect on that channel.
- Fader Config: tap Chans to assign the selected channels to a fader at their current levels.
- Layout Sheet and Pixel Map Preview are editable: tap the title for edit mode, then select a channel and tap a cell to move it (saved with the desk).
- Color Paths: a third, user path fades through a via colour set from the Color Picker (`Cue n Path 2`).
- The User dimmer curve is kept per desk (it was shared by every desk).

## 0.1.2-beta (2026-11-29)

- Fixed a crash when drawing the desk without Sodium installed (0.1.1-beta): the Sodium support class is no longer loaded when Sodium is absent.

## 0.1.1-beta (2026-11-28)

- Fixed a crash when placing or viewing the desk with Sodium (and Iris) installed: the desk's cached drawing now accepts Sodium's fast text and vertex path. Self-test also runs with Sodium and Iris (`-Psodium=true`).

## 0.1.0-beta (2026-11-28)

- StageDesk SD-1 lighting console: submaster faders, GO/STOP-BACK playback, command keypad and two touch screens, all clicked in the world.
- Command line (`Chan 1 Thru 10 @ Full Enter`, `Record Cue 1 Time 2 Enter`, ...), live channel grid, cue list with fades, patch mode.
- Outputs a DMX universe to Theatrical fixtures on its DMX network; show is saved with the desk.
- Groups, Copy To / Move To (channels, cues, groups), Sneak, Undo, Highlight / Lowlight.
- SD-1 surface laid out like a full-size two-monitor desk: 40 faders in two rows of four groups of five with select and bump buttons, centre column with paging knob, Master button, master fader pair, Stop/Back and Go, full keypad, Grand Master and Blackout keys, level wheel in its well, two monitors on stands; Live and Playback Status display layouts.
- Mouse wheel turns the fader, master, rate or level wheel under the crosshair (not the hotbar); hover readout shows the control and its value.
- DMX network dropdown on the desk (networks you may send on); the desk keeps sending with nobody online.
- Display framework: each monitor has a tab bar (m.n Name, close x, + opens the Displays / Controls browser with every display by tab number) and an orange command line. Working displays: Channels (Table) with cue strip, PSD with softkeys, Patch (puts the command line in patch mode), Cues, Groups, Submasters, Command History (scrollable lists), Faders, Output Viewer, Virtual Keyboard, About.
- Fixture library (Dimmer, LED Fresnel, LED Panel, Moving Light, Moving Wash matching Theatrical's channel layouts, plus a Spot with gobo); typed patch with footprints, Auto Patch from the fixtures on the DMX network; Pan, Tilt, Red, Green, Blue, Focus and Gobo in the programmer, cues and fades; encoders with Intensity / Focus / Color / Beam pages on the PSD; Home.
- Palettes and presets: `Chan 1 Record CP 1 Enter`, `Chan 1 @ CP 1 Enter`, `CP 1 Enter` (selection or its own channels), Intensity / Focus / Color / Beam palettes and Presets, Copy To / Move To / Delete, and their list displays (tabs 22-26).
- Keypad laid out key for key like the reference facepanel: Displays, Address/Patch, S1-S6 softkeys, Live, Escape, Page keys, Tab, the record targets block, numeric pad, level block (+%, -%, Home, Full, Out, At, double-width Enter), Select Last / Manual / Active, Last, Next. Clear takes back the last key, Escape clears the line, `Tab 12 Enter` opens a display by tab number.
- 120 channels; tapping a channel tile selects it at once. The five-position fader selection wheel switches the 40 faders between channels 1-40, 41-80, 81-120 (direct channel control, flash, select) and fader pages 1-40 and 41-80 (80 submasters), with LEDs showing the position.
- Cues: tracking with move instructions (values track until a later cue moves them; Live tiles show manual red, tracked magenta, up blue, down green), Q Only/Track toggles cue-only mode, Record Only, Update (also `Update Q Only`), split up / down times (`Cue 5 Time 3 / 5`), Delay, Follow, Hang, Mark (move in black), several cue lists (`Cue 2 / 5`), Go To Cue Out; PSD, Cue List Index and the Live cue strip show the new columns.
- Master fader pair as a split crossfader: take a handle to 0 to load the next cue, bring A up to fade the channels going up and B the channels going down by hand; Go runs it timed. Inhibitive submasters (tap Mode in the Submasters display) limit their channels to the fader level. (On this desk, as on the reference, the cue list lives on the master pair only.)
- Effects: step (channels take turns), absolute (a parameter or colour steps through values) and relative (sine, ramp, square, circle on pan/tilt, spread across the channels); `Chan 21 Thru 24 Effect 3 Enter`, `Effect 3 Out`, Stop FX; six ready-made effects editable in the Effects display (tab 13), running ones in Effect Status (tab 6).
- Blind (edit the pending cue without touching the stage; `Cue n Enter` picks the cue), Format (spreadsheet view with all parameters), Park (`Chan 11 @ 70 Park Enter`, Park display), Macros (`Learn Macro 5 Enter` … Learn, `Macro 5 Enter`), Snapshots of the display layout, Direct Selects (groups, colour palettes, presets), Channels In Use, and show files saved in the world (File display: eight slots, Save / Load).
- Color Picker (tab 27) laid out like the reference: CIE xy chart with crosshair at the selected channel's colour, brightness bar, 2020 / 709 / ProPhoto gamut outlines, Brightest / Sort Hue / Similar / cone / Show tools, gel libraries (own names) and Standard Colors, Brightness / x / y fields; all clickable. Curves (tab 21) applied to the DMX intensity; Layout Sheet (tab 3) with channel icons coloured by their output.
- Clicking, scrolling and the hover readout reach every part of the desk, monitors included, up to 8 blocks and in any game mode; the click carries the view it was aimed with, and the server only accepts it when the desk is the first block on that line of sight (no clicking through walls).
- Part cues (`Chan 31 Thru 32 Record Cue 5 Part 1 Time 8`), focus / color / beam times (`Cue 5 Color Palette Time 6`), Query (Full, Out, Cue, Group, palette, Effect), Recall From Cue, Block, Assert, Fan (`@ 0 Thru 100`), colour Path (around the hue circle), Label with an on-screen keyboard (cues, groups, palettes), Rem Dim, Trace, Capture, Shift (Shift+Clear clears the line, Shift+Undo redoes), three softkey pages with More SK, Odd / Even / Reverse / Offset selection, palette references in cues (editing a palette updates the cues that use it), encoders showing only the selected fixture's parameters.
- Touch like the real displays: a tap on a channel tile selects it, holding right-click across tiles selects the range; tapping a group selects it, tapping a palette applies it to the selection. Every display in the browser now works: 3D View (plan of the fixtures on the universe, lit by their output), Pixel Maps and Pixel Map Preview, Show Control (cues fired by the time of day), Diagnostics, Manual, Encoder Maps, Fader Config and Fader List, Color Paths, Custom Direct Selects (channel buttons), Layout Sheet List, Lamp and ML Controls (Home, Center, Open White, Flip), Video Stream.
- Displays restyled after the reference screenshots: PSD as the full cue table (Cue, Int Up, Int Down, Focus, Color, Beam, Dur, M B A P, Fw/Hg, Link, Loop, Curve, Rate, Label, FX, Execute, Timecode) with the master fader strip; softkeys and More SK under monitor 2's command line; encoders in ML Controls; Patch and Blind in blue with BLIND in the top bar; full label keyboard (Esc, symbols, Caps, Shift, Sym, space); orange-outlined selected channel tiles; pop-up displays in magenta on the tab bar; coloured icons in the Displays browser.
- Several DMX channels as one light: RGB 3ch, Dimmer + RGB, RGB + Dimmer, Moving Head 5ch types; lights without a dimmer channel get virtual intensity (level scales the colour). Submasters keep colour and other parameters; Record then a fader's select button stores the stage on that fader. Fader Config: bump Flash / Solo / Off per fader. Direct Selects: each bank shows groups, any palette type, presets, channels, macros, effects or submasters. Curves: an editable user curve.
- Much faster drawing: the desk is drawn once and kept, and only drawn again when what it shows changes; monitor content is flat, skipped beyond 32 blocks and its text beyond 16; live updates during fades and effects every 4 ticks.
- Hold the middle mouse button while looking at the desk (deck or monitors) to zoom in; release to zoom back.
- Self-test (`-Pselftest=true`).
- Project set up: Fabric 1.20.1 mod that depends on Theatrical.
