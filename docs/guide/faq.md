# FAQ and troubleshooting

Short answers to the questions that come up most, grouped by what you were doing. If your problem is not here,
check the display that shows the truth: the [sACN Output Viewer](displays.md#output-viewer-tab-37) shows what is actually sent,
and [Diagnostics](displays.md#diagnostics-tab-99) lists the network, universe and patch counts.

## Choosing and placing

**Which desk should I pick?** Both run the same software, so pick by space and style. The **SD-1** is 6 blocks
of desk (8 with its monitors), with 40 physical faders on two rows. The **SD-X** is 8 blocks of desk (10 with its display panel) and three high; it has ten motorised faders
paged through all 40, plus 40 target keys and an encoder screen with six encoders, and suits a flagship booth. A show
saved on one loads on the other. See [The SD-X](sdx.md).

**I can't click the desk.** Clicks reach 8 blocks and never pass through walls. Aim at the control until the
crosshair readout names it.

**Can I break the desk safely?** Breaking any part removes the whole desk and its show. Save the show to a file first
([Browser](displays.md#browser-the-cia)). In the world, a left click on the deck shows a warning and a second one within
a second breaks it.

## Output

**The dropdown has no networks.** You have no Theatrical network you may send on. Make a public network, or get
the send role on one.

**Nothing lights up.** Work down this list:

1. Check the desk's network and universe (`Univ+` / `Univ-`).
2. Check [Patch](displays.md#patch-tab-12): are the channels patched at the fixtures' addresses?
3. Check the Grand Master (`GM +`), Blackout (softkey `B.O.`, page 2) and parked channels ([Park](displays.md#park-tab-20)).
4. Open the Output Viewer (Tab 37): if the patched addresses show values there, the desk is sending and the problem is on the fixture side.

**A light without a dimmer doesn't dim.** It gets virtual intensity: its color is scaled by the level. Set its
fixture type in Patch (for example RGB 3ch).

**Does the show keep running when I leave?** Yes. The desk runs on the server, with or without players. The show is
saved with the desk, and in show files (Browser > File).

## Programming

**A key says it isn't used.** `Select`, `Scroll Lock`, `ML Controls`, `Expand` and the blank key say `not in this version yet`; they are not wired to
anything (the web mirror and the Virtual Keyboard draw them as on the real desk).

**My command shows `Error: ...`.** The message says what was expected (for example `expected @`). The line has been
cleared, so type it again. `Undo` takes back the last command that ran ([Command line](commands.md#how-a-command-line-works)).

**It says `Do you mean ...?`** You typed a word that is not a key. Type the word it suggests, or click the key.

**A cue I changed also changed the cues after it.** That is tracking. Record or update with `Q Only` (or press
`Q Only Track` on an empty line to switch to cue-only mode), or `Block` the later cue.

**Clear doesn't remove my levels.** `Clear` never touches the stage: it takes back a key. Use `Sneak Enter` to
release manual values. Captured channels keep their values (press `Capture` again with them selected), and parked
channels override everything ([Park](displays.md#park-tab-20)).

## Screens

**How do I get back to the start-up layout?** Open the Browser > Home > Layout Options > `Reset This Workspace`
([Home](displays.md#home)).

**The web mirror says to click a desk.** The page is not bound yet. See [Web mirror](web.md#bind-a-desk).
