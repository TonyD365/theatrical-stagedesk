# The SD-X (large desk)

![The SD-X](../images/wiki/sdx.png)

The **StageDesk SD-X** is the larger console, built for a flagship booth. It runs exactly the same software as the
SD-1: the same command line, cues, submasters, palettes, effects and every display. Only the surface is different:
more space, motorised faders, target keys and encoders. Find it in the creative tab next to the SD-1
(`/give @s stagedesk:sdx`).

Everything you learn on [The desk surface](desk.md) (the keypad, softkeys, level wheel) applies here; this page
covers what is new. The displays are on [The displays](displays.md).

**Footprint:** 10 blocks wide and 3 deep (the 8-block deck, plus a block each side for the wide display panel to overhang): the desk is 2 blocks deep, with one more row behind it for the
display panel. At the back it is 3 blocks high. It needs that space free to place, and breaking any part
removes the whole desk. Clicks reach up to 8 blocks, and the server checks line of sight just as on the SD-1.

## Layout, left to right

| Area | What it has |
| --- | --- |
| **Display panel** (back) | One wide panel on an arm. It holds the two touchscreens (the SD-1's two monitors, larger) side by side, with a fourth **target column** (red) down its right edge. |
| **Target columns** | Four columns of ten lit keys, each with an up and a down arrow. They are at the far left (red), between the main playback and the keypad (blue), right of the keypad (purple), and on the display panel (red). Every key runs a Direct Selects button. The first three columns are banks 1, 2 and 3, and the panel column is bank 1 again with its own page. The arrows page a column by ten items. |
| **Playback modules** | Two modules of five motorised faders. Each has a row of **lit scroll wheels** on top (orange in the first, green in the second). A wheel moves its fader 5 % per click, or follows the mouse wheel. Below the wheels is a **fader display** that shows what each fader holds (`Ch n` or `S n`), its level as a bar, and the page and fader mode. Each fader has a **select** key above it and two keys below: **bump**, then **off**, which sets the fader to 0. |
| **Main playback column** | Eight small keys: `Page Up` and `Page Down` step the modules through pages 1-4 (faders 1-10 up to 31-40), `Fader Mode` steps the same five positions as the SD-1's selection wheel, then `Master`, `Sneak`, `Highlight`, `Block` and `Assert`. Below them are a **load display** showing the current cue, the **main fader pair** (master and rate), and `Back` and `Go`. |
| **Keypad** | Every key of the SD-1 keypad, with the **softkey touchscreen** set into its top, the **level wheel** in its well at the lower right, and a wrist rest in front. |
| **Encoders** (right) | **Eight mini encoders** with coloured rings: 1-6 fine-tune the six large encoders by 1, and 7-8 step the encoder page. Below them is the **Nav** encoder, which nudges the level. Next is the portrait **encoder screen**, with four keys above it (Home, Center, Open White, Flip). It shows the page name and, beside each of the **six large encoders** (four down its right side, two below), that encoder's parameter and value. |
| **Network dropdown** | Front left on the palm rest. It works as on the SD-1. |

## How to

**Place it.** Stand where the front-left corner should be and place the SD-X. It needs 10 × 3 blocks free and three
blocks of headroom ([Getting started](getting-started.md#2-get-and-place-the-desk)). Pick a DMX network in the
dropdown at the front left of the palm rest.

**Run a fader.** Select a fader with the key above it, turn its lit wheel (or scroll the mouse wheel over it) to move it
5 % per click, and read its level on the fader display. `Page Up` / `Page Down` in the main column step through the four
fader pages.

**Turn an encoder.** Aim at an encoder on the encoder screen and scroll the mouse wheel, or use the eight mini encoders
(1-6 fine-tune the six large ones, 7-8 change the page). The screen shows each parameter and its value.

## Target keys

Change what a bank holds (groups, palettes, presets, channels, macros, effects or subs) on the **Direct
Selects** display ([Tab 4](displays.md#direct-selects-tab-4)) by tapping its top row. Keys with nothing on them are dim.

## Same show, either desk

Both desks keep their show in the block entity and save the same data. A show saved with **File** on one
desk loads on the other.

## Differences from Eos

The software follows Eos; the same two differences apply as on the SD-1: the command line shows `@` for At, and you can
type words with the computer keyboard ([Command line](commands.md#differences-from-eos)).
