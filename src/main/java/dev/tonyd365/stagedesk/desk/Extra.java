package dev.tonyd365.stagedesk.desk;

import java.util.LinkedHashMap;
import java.util.Map;

/** Softkey words added after the first keys: key name -> {printed label ("\n" splits two lines), help text, example}. */
final class Extra {
    static final Map<String, String[]> KEYS = new LinkedHashMap<>();

    private static void k(String key, String label, String help, String example) {
        KEYS.put(key, new String[] {label, help, example});
    }

    static {
        k("REPLACE", "Replace\nWith", "Replace With: swaps values or references across a range. Beam Palette 1 Thru 5 Iris 50 Replace With 25; Cue 1 Thru 9 Chan 1 Thru 7 At CP 5 Replace With CP 3; Effect 1 Replace With Effect 2; Group 1 Thru 3 Chan 5 Replace With Chan 9.", "Effect 1 Replace With Effect 2 Enter");
        k("CLRFILT", "Clear\nFilters", "Clear Filters: with Filter held, takes every record filter off so all parameters record again.", "Filter Clear Filters");
        k("STAGECLR", "Clear\nStaging", "Clear Staging: Shift & Stage empties the Staging Mode buffer.", "Shift Stage");
        k("MARKHI", "High\nPriority", "High Priority: flags a cue as a high priority mark cue; channels mark to those first (shown mh, Mh once a channel marks in it).", "Cue 5 Mark High Priority Enter");
        k("MARKLO", "Low\nPriority", "Low Priority: flags a cue as a low priority mark cue, used last (shown ml, Ml).", "Cue 5 Mark Low Priority Enter");
        k("EARLIEST", "Earliest", "Earliest: Mark Earliest marks a channel in the cue after the last one that took its intensity to 0, so the lights move as early as they can.", "1 Mark Earliest Enter");
        k("EARLIESTM", "Earliest\nM", "Earliest M: marks in the earliest cue in the dark run that already carries a mark flag; with none it acts as Earliest.", "1 Mark Earliest M Enter");
        k("EMERGMARK", "Emergency\nMark", "Emergency Mark: with Earliest M and no mark flag, sets one (Setup Earliest) or leaves a broken mark (Latest).", "1 Mark Earliest M Emergency Mark Enter");
        k("AUTOMARKOFF", "AutoMark\nOff", "AutoMark Off: this cue does not AutoMark; its moves happen live (shown D). Only offered while AutoMark is on in Setup.", "Cue 4 AutoMark Off Enter");
        k("MANOVR", "Man\nOverride", "Man Override: then a fader's Load freezes the fade on that fader and the fader finishes it by hand.", "Man Override, then Load");
        k("QTRACKM", "Track", "Track: channels whose values only track through the playing cue.", "Query Track Enter");
        k("QUPMOVE", "Up\nMoves", "Up Moves: channels the playing cue brings up.", "Query Up Moves Enter");
        k("QDOWNMOVE", "Down\nMoves", "Down Moves: channels the playing cue takes down.", "Query Down Moves Enter");
        k("QLIVEMOVE", "Live\nMoves", "Live Moves: channels that move parameters while lit in the playing cue.", "Query Live Moves Enter");
        k("QDARKMOVE", "Dark\nMoves", "Dark Moves: channels that move parameters while at 0 in the playing cue.", "Query Dark Moves Enter");
        k("QAUTOBLK", "Autoblock", "Autoblock: channels the playing cue holds with an AutoBlock.", "Query Autoblock Enter");
        k("QMARKING", "Marking", "Marking: channels that are marked for a later cue.", "Query Marking Enter");
        k("QBROKEN", "Broken\nMark", "Broken Mark: channels with a mark that could not be kept.", "Query Broken Mark Enter");
        k("QGEL", "Gel", "Gel: channels whose colour came from a gel and still is.", "Query Gel Enter");
        k("QKEYWORDS", "Keywords", "Keywords: channels that have any of the ten text fields filled in.", "Query Keywords Enter");
        k("BREAKNEST", "Break\nNested", "Break Nested: Update of a preset takes the values out of the palettes nested in it.", "Update Preset 3 Break Nested Enter");
        k("DISCRETE", "Discrete", "Discrete: gives the selected channels their own copy of the data of a By Type palette's leader channel.", "CP 3 Discrete Enter");
        k("CLEANUP", "Cleanup", "Cleanup: removes the discrete data of a By Type palette that equals the leader channel's.", "CP 3 Cleanup Enter");
        k("ATTRSONLY", "Attrs\nOnly", "Attributes Only: Copy To takes a sub's attributes (kind, priority, timing) and not its contents.", "Sub 1 Copy To Sub 2 Attrs Only Enter");
        k("LABELSONLY", "Labels\nOnly", "Labels Only: Copy To takes only the label.", "Sub 1 Copy To Sub 2 Labels Only Enter");
        k("ALLNPS", "All\nNPs", "AllNPs: Record Preset stores every non-intensity parameter of the selected channels, changed or not.", "1 Thru 4 Record Preset 5 All NPs Enter");
        k("STEPK", "Step", "Step: in the effect editor, Step n selects, adds or edits a row of the chart (Step 2 Chan 1 Thru 3 Dwell 1).", "Step 1 Chan 1 Thru 3 Step Time 2 Enter");
        k("ACTIONK", "Action", "Action: in an Absolute effect, Action n selects, adds or edits a row of the chart; Action 1 Thru 7 Offset Odd edits every odd action (Eos p.510).", "Action 1 Thru 7 Offset Odd Level 5 0 Enter");
        k("GOAFTERLOOP", "Go After\nLoop", "Go After Loop: a cue trigger. When the loops of a link / loop sequence have run, the next cue after this one goes pending and follows with this cue's follow time.", "Cue 5 Execute Go After Loop Enter");
        k("OOSSYNC", "OOS\nSync", "OOS Sync: on a cue list that another list executes, a primary cue played out of sequence still triggers the earliest cue of this list from that number on.", "Cue 2 / Execute OOS Sync Enter");
        k("PLUSSHOW", "Plus\nShow", "Plus Show: Copy To in Patch copies the channel through patch and every record target in the show.", "Patch: 1 Copy To 2 Plus Show Enter");
        k("ONLYSHOW", "Only\nShow", "Only Show: Copy To in Patch copies the channel into every record target of the show but not the patch data.", "Patch: 1 Copy To 2 Only Show Enter");
        k("ONLYTEXT", "Only\nText", "Only Text: Copy To in Patch copies only the notes and keyword fields.", "Patch: 1 Copy To 2 Only Text Enter");
        k("SWAPK", "Swap", "Swap: in Patch, 1 Swap 2 trades the patch data of two channels and everything recorded for them in the whole show.", "Patch: 1 Swap 2 Enter");
        k("NEXTUNP", "Next / Last\nUnpatched", "Next / Last Unpatched: in About Patch, shows the unpatched addresses closest to the channel's own.", "About 5 Next / Last Unpatched");
        k("ENCLOCK", "Lock\nEncoders", "Lock Encoders: the encoders ignore their wheels until an encoder page key is pressed (Eos Escape & an encoder page key).", "Lock Encoders");
        k("ENCFLEXI", "Flexi\nEncoders", "Flexi Encoders: toggles the flexi state of the encoder display, where locations of parameters the selection lacks are left out (Eos Flexi & an encoder page key).", "Flexi Encoders");
        k("CIALOCK", "Lock\nCIA", "Lock CIA: the lock above the CIA; a locked CIA is not collapsed by a click on the display, only by its arrow or Displays & Page Down.", "Lock CIA");
        k("CIACOLL", "Collapse\nCIA", "Collapse CIA: hides the CIA for a larger display (Eos arrow above the CIA, Displays & Page Down); again expands it (Displays & Page Up).", "Collapse CIA");
        k("COLLPARAMS", "Collapse\nParams", "Collapse Parameters: in About and Query the parameter display leaves only {All NPs} and {All Speed}.", "Collapse Params");
        k("FAVCIA", "Favorite\nDisplay", "Favorite Display: the gold star; the display in front becomes the one [Displays] opens instead of the Browser (again puts the Browser back).", "Favorite Display");
        k("ABOUTHIDE", "Hide\nAbout Tab", "Hide About Tab: the About menu hides the tab in front; Show About Tabs brings them all back.", "Hide About Tab");
        k("ABOUTSHOW", "Show\nAbout Tabs", "Show About Tabs: shows every About tab again.", "Show About Tabs");
        k("RANDMOD", "Random\nModifier", "Random Modifier: Effect n Random Modifier 0 is continuously random, 1-9999 a fixed behavior for Random Group and Random Rate effects (live too).", "Effect 3 Random Modifier 7 Enter");
        k("EVENTK", "Event", "Event: a show control event. Event 1 / 1 Level By Address 2 / 1 sets the address to the incoming level (Event 1 / 1 At 50); Event 1 / 1 Time After Sunrise 60.", "Event 1 / 1 Level By Address 2 / 1 Enter");
        k("LEVELADDR", "Level By\nAddress", "Level By Address: the action of an event; the address takes the incoming level.", "Event 1 / 1 Level By Address 2 / 1 Enter");
        k("BSUNRISE", "Before\nSunrise", "Before Sunrise: an event time, minutes before sunrise (the Minecraft day starts at sunrise).", "Event 1 / 1 Time Before Sunrise 30 Enter");
        k("ASUNRISE", "After\nSunrise", "After Sunrise: an event time, minutes after sunrise.", "Event 1 / 1 Time After Sunrise 60 Enter");
        k("BSUNSET", "Before\nSunset", "Before Sunset: an event time, minutes before sunset (half a day after sunrise).", "Event 1 / 1 Time Before Sunset 30 Enter");
        k("ASUNSET", "After\nSunset", "After Sunset: an event time, minutes after sunset.", "Event 1 / 1 Time After Sunset 15 Enter");
        k("PAGESUBS", "Page\nSubs", "Page Subs: then a bump button (or the number 1 or 2) picks the fader page, as holding {Page Subs} on an Element 2.", "Page Subs 2");
        k("FXSIZE", "Size", "Size: Effect Status. The size of the running effect as a percent of its own (0-2000%). With channels typed, only theirs.", "Effect 3 Size 5 0 Enter");
        k("FXHFORM", "H Form", "H Form: Effect Status. The horizontal shape of the running effect (100% is as programmed, more is squarer).", "Effect 3 H Form 1 5 0 Enter");
        k("FXVFORM", "V Form", "V Form: Effect Status. The vertical shape of the running effect (tilt of a focus effect).", "Effect 3 V Form 5 0 Enter");
        k("FXAXIS", "Axis", "Axis: Effect Status. Turns a focus effect round its centre, -180 to 180 degrees.", "Effect 3 Axis 4 5 Enter");
        k("FXATTRS", "Attributes", "Attributes: Effect Status. Attributes n flips attribute n of the running effect for this cue (1 Bounce, 2 Reverse, 3 Positive, 4 Negative, 5 Random Group, 6 Random Rate, 7 Continuous, 8 Repeat on Go, 9 Build, 10 Break Mode, 11 Bounce Channels, 12 Forward).", "Effect 3 Attributes 1 Enter");
        k("FXRESTART", "Restart\nEffect", "Restart Effect: Effect Status. The cue that Record or Update stores the effect in starts it again every time it fires.", "Effect 3 Restart Effect Enter");
        k("FXMODE", "Mode", "Mode: Effect Status. The Shape encoder edits the horizontal or the vertical form.", "Mode");
        k("RESETUPD", "Reset\nUpdate", "Reset Update: clears everything typed after [Update] and puts back the targets left out of the Update dialog.", "Update Color Palette Reset Update");
        k("MMODE", "Mode", "Mode: how a macro runs: Default, Background (leaves the command line alone) or Foreground. Macro 5 Mode Background Enter.", "Macro 5 Mode Background Enter");
        k("MCOLOR", "Color", "Color: the macro's color in a direct select: Red, Green, White or Dark (none).", "Macro 5 Color Red Enter");
        k("MBLINK", "Toggle\nBlink", "Toggle Blink: turns off (BD) or on the blinking of the macro's button while it runs.", "Macro 5 Toggle Blink Enter");
        k("MTARGET", "Target", "Target: the device a cue's Execute Macro runs the macro on: any, this one, or another (it then does not run here).", "Macro 5 Target Enter");
        k("MDEF", "Default", "Default: a macro run by hand uses the command line; run by a cue it runs in the background.", "Macro 5 Mode Default Enter");
        k("MBG", "Background", "Background: the macro runs without touching the command line, the selection or the message line.", "Macro 5 Mode Background Enter");
        k("MFG", "Foreground", "Foreground: the macro always runs on the command line.", "Macro 5 Mode Foreground Enter");
        k("MCRED", "Red", "Red macro color.", "Macro 5 Color Red Enter");
        k("MCGREEN", "Green", "Green macro color.", "Macro 5 Color Green Enter");
        k("MCWHITE", "White", "White macro color.", "Macro 5 Color White Enter");
        k("MCDARK", "Dark", "Dark: the macro has no color.", "Macro 5 Color Dark Enter");
        k("MTANY", "Any\nDevice", "Any Device: the macro runs on whatever console fires it.", "Macro 5 Target Any Enter");
        k("MTDEV", "This\nDevice", "This Device: the macro runs here.", "Macro 5 Target This Device Enter");
        k("MTOTHER", "Other\nDevice", "Other Device: a cue or show control that fires the macro runs it on another console, not here.", "Macro 5 Target Other Device Enter");
        k("WAITENT", "Wait for\nEntr", "Wait for Entr: the macro stops here until [Enter] is pressed.", "Macro editor: Wait for Entr");
        k("WAITINP", "Wait for\nInput", "Wait for Input: the macro stops here so you can type; pressing [Macro] again lets it go on.", "Macro editor: Wait for Input");
        k("STEPPAR", "Param", "Param: the parameter a chart row moves (0 Intensity, 1 Pan, 2 Tilt, 3-5 Red Green Blue, 6 Zoom, 7 Gobo, 8 Color).", "Step 1 Param 1 Enter");
        k("STEPTIME", "Step\nTime", "Step Time: seconds from the start of this chart row to the next.", "Step 1 Step Time 2 Enter");
        k("INTIME", "In\nTime", "In Time (Absolute chart: Time): seconds to fade in to the On state or level.", "Step 1 In Time 0 . 5 Enter");
        k("DWELL", "Dwell", "Dwell: seconds the row stays at its On state (0: until the step time ends).", "Step 1 Dwell 1 Enter");
        k("DECAY", "Decay", "Decay: seconds to fade from the On to the Off state after the dwell.", "Step 1 Decay 1 Enter");
        k("ONSTATE", "On\nState", "On State: the value a Step row takes: a number, + / - / / n from the background value, Variable n, or nothing for the background.", "Step 1 On State 8 0 Enter");
        k("OFFSTATE", "Off\nState", "Off State: the value a Step row falls back to.", "Step 1 Off State + 2 0 Enter");
        k("LEVELK", "Level", "Level: the value an Absolute row moves its parameter to: a number, Variable n or a palette (CP 3).", "Step 2 Level CP 3 Enter");
        k("VARIABLE", "Variable", "Variable: one of the effect's ten variables (0-100), usable in On, Off and Level states.", "Variable 1 At 6 0 Enter");
        k("FORM", "Form", "Form: puts a basic wave in the pattern graph (0 sine, 1 ramp, 2 square, 3 triangle, 4 ramp down).", "Form 2 Enter");
        k("SCALE", "Scale", "Scale: multiplies the pattern graph by a percentage.", "Scale 5 0 Enter");
        k("GAMMA", "Gamma", "Gamma: bends the pattern graph (above 1 lifts the middle).", "Gamma 2 Enter");
        k("SIZEK", "Size", "Size: makes the peak of the pattern graph that percent.", "Size 8 0 Enter");
        k("ROTATE", "Rotate", "Rotate: starts the pattern graph that percent of a cycle later.", "Rotate 2 5 Enter");
        k("SMOOTH", "Smooth", "Smooth: rounds the pattern graph (the number is the passes).", "Smooth 2 Enter");
        k("SUBDIV", "Subdivide", "Subdivide: repeats the pattern graph n times in one cycle.", "Subdivide 2 Enter");
        k("DRAW", "Draw", "Draw: sets one point of the pattern graph (Draw 12 At 50).", "Draw 1 2 At 5 0 Enter");
        k("FOCUSPT", "Focus\nPoint", "Focus Point: a place that moving lights look at, fixed or following a player. Focus Point n makes it; 1 Thru 4 Focus Point 1 Enter points those channels at it.", "1 Thru 4 Focus Point 1 Enter");
        k("TRACKK", "Track", "Track: links the Focus Point to a trackable (a player from the Trackables list); Track alone makes it fixed again.", "Focus Point 1 Track 2 Enter");
        k("HEIGHTK", "Height", "Height: how many blocks above the player's feet a tracked Focus Point looks (chest height 1.2 by default).", "Focus Point 1 Height 1 . 6 Enter");
        k("FIXEDK", "Fixed", "Fixed: puts the Focus Point at a place, x / y / z in blocks (Minus for negative).", "Focus Point 2 Fixed 1 0 / 6 5 / Minus 3 Enter");
        k("SNMON", "Monitors", "Monitors: the tabs of both monitors. Record Snapshot n {Faders} ... adds elements; Snapshot n {Monitors} Enter switches one on or off.", "Record Snapshot 1 Faders Enter");
        k("SNFAD", "Faders", "Faders: the fader page and what is loaded on the faders.", "Record Snapshot 1 Faders Enter");
        k("SNENC", "Encoders", "Encoders: the encoder page.", "Record Snapshot 1 Encoders Enter");
        k("SNDS", "Direct\nSelects", "Direct Selects: what the three Direct Selects banks show.", "Record Snapshot 1 Direct Selects Enter");
        k("CELLK", "Cells", "Cells: makes the channels multicell fixtures of n cells (Cells 4). Cell k sits at the address after cell k - 1; 5.1 selects cell 1 of channel 5, 5.1 Thru 5.4 a range, 5. every cell, 5.0 the master. The master's intensity is over all cells; a cell's At is a percent of the master. Cells 0 takes the cells away.", "5 Cells 4 Enter");
        k("POS3D", "Position", "Position: where the channel's fixture is in the Augment3d view, x / y / z in blocks from the desk (Minus for negative). The world's own place is used until a position is set; Position alone goes back to it.", "5 Position 2 / 6 / Minus 3 Enter");
        k("ORIENT", "Orientation", "Orientation: yaw / pitch / roll of the fixture in degrees (yaw is the way it faces at Pan 0). Orientation alone goes back to the world's.", "5 Orientation 90 Enter");
        k("PATCHSUB", "Augment3d", "Augment3d: switches the Patch display between the patch and the Augment3d sub-tab (position and orientation of every channel).", "Augment3d");
        k("MSLINE", "Line", "Line: puts a line on the Magic Sheet (tap a cell). Obj Size makes it longer; wider than tall it runs across, else down.", "Line Enter");
        k("MSBOX", "Box", "Box: puts an empty frame on the Magic Sheet (tap a cell) to group objects; Obj Size, Obj Color and Obj Shape change it.", "Box Enter");
        k("MSARRAY", "Array", "Array: copies the picked-up Magic Sheet object: Array 4 puts 4 copies to the right, Array 4 / 3 a grid of 4 across and 3 down, one object size apart.", "Array 4 / 3 Enter");
        k("MSALIGN", "Align", "Align: moves the picked-up object into the row (Align 1) or the column (Align 2) of the first object on the sheet.", "Align 1 Enter");
        k("TEXTK", "Text", "Text: one of ten free text fields of a channel in Patch (Text 1 - 10, for a rack, a circuit or an owner). Chan 5 Text 3 opens the keyboard; Text 3 Label clears it. Shown in the Patch list.", "5 Text 3 Enter"); 
        k("MSHEET", "Magic\nSheet", "Magic Sheet: Magic Sheet n Enter opens sheet n (it is made if new); Magic Sheet n Label names it; Delete Magic Sheet n removes it. Magic Sheet List (Tab 14) lists them.", "Magic Sheet 2 Enter");
        k("MSSIZE", "Obj\nSize", "Object Size: in the Magic Sheet editor, Size w / h gives the picked-up object w cells across and h down. Tap an object to pick it up first.", "Obj Size 2 / 1 Enter");
        k("MSSHAPE", "Obj\nShape", "Object Shape: 0 rectangle, 1 tab, 2 inset.", "Obj Shape 1 Enter");
        k("MSFONT", "Obj\nFont", "Object Font: 1 small, 2 normal, 3 large text.", "Obj Font 3 Enter");
        k("MSCOLOR", "Obj\nColor", "Object Color: 0 the kind's own colour, 1-8 red, orange, yellow, green, cyan, blue, magenta, white.", "Obj Color 4 Enter");
        k("QLAYOUT", "Quick\nLayout", "Quick Layout: puts every group, palette, preset, macro, snapshot and sub into the free cells of the sheet.", "Quick Layout Enter");
        k("QTARGET", "Quick\nTarget", "Quick Target: Quick Target Group 1 Thru 5, then tap a cell: the targets go in a row from there.", "Quick Target Group 1 Thru 5 Enter");
        k("MSBTN", "Console\nButton", "Console Button: Button <key> puts a console key on the sheet (tap a cell).", "Button Home Enter");
        k("MSSOFT", "Soft-\nkey", "Softkey: Softkey 1-6 puts the n-th softkey of the page on the sheet.", "Softkey 3 Enter");
        k("MSCMD", "Com-\nmand", "Command: type a command (words of the keys, @ for At) and Enter; tap a cell to put it on the sheet as a button.", "Command Enter");
        k("MSFADER", "Fader", "Fader: Fader n puts fader n's bump button on the sheet.", "Fader 3 Enter");
        k("PIXMAPK", "Pixel\nMap", "Pixel Map: Pixel Map 1 puts a button on the sheet that opens the Pixel Preview.", "Pixel Map 1 Enter");
        k("BROWSERK", "Browser", "Browser: opens the Browser in the CIA (Record Target Lists, File, Setup, Clear). [Displays] puts it away again.", "Displays Browser");
        k("LPAREN", "(", "Open parenthesis (Shift & /): starts a subgroup in a channel list; the channels up to the closing parenthesis are one element for effects. 1 + ( 2 Thru 4 ) + 5 Record Group 3 Enter.", "( 2 Thru 4 )");
        k("RPAREN", ")", "Close parenthesis (Shift & .): ends a subgroup.", "( 2 Thru 4 )");
        k("ICONK", "Icon", "Icon: gives a group a small symbol shown on its Direct Select button and in the Group List. Group 5 Icon 3 Enter; Icon 0 takes it off.", "Group 5 Icon 3 Enter");
        k("CURPOINTS", "Points", "Points: sets how many points the curve has (2 to 100); the shape is kept.", "Points 1 0 Enter");
        k("CURSTEP", "Stepped", "Stepped: the curve holds each point's value until the next one.", "Stepped");
        k("CURINTERP", "Inter-\npolated", "Interpolated: straight lines between the points of the curve.", "Interpolated");
    }

    private Extra() {
    }
}
