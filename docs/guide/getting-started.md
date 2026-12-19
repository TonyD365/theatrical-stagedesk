# Getting started

This page takes you from an empty mods folder to a light that answers the desk: install, get and place a desk, pick
a DMX network and patch a fixture. It takes about ten minutes.

## 1. Install

| You need | Version |
| --- | --- |
| Minecraft | 1.19.2 or 1.20.1 |
| [Fabric Loader](https://fabricmc.net/use/) 0.15 or newer, or [Forge](https://files.minecraftforge.net/) | Forge 43+ (1.19.2), 47+ (1.20.1) |
| [Fabric API](https://modrinth.com/mod/fabric-api) | Fabric only, for your Minecraft version |
| [Theatrical](https://modrinth.com/mod/theatrical) | for your Minecraft version and loader |
| [Architectury API](https://modrinth.com/mod/architectury-api) | needed by Theatrical |

Put all of them and the StageDesk jar from the
[latest release](https://github.com/TonyD365/theatrical-stagedesk/releases/latest) in your `mods` folder, then start the game.
Pick the jar for your loader and Minecraft version: `theatrical-stagedesk-<fabric|forge>-<version>+mc<1.19.2|1.20.1>.jar`.

**Minecraft 1.19.2:** Theatrical for 1.19.2 (1.0.0-alpha.3) is an early Theatrical. It has no DMX networks and only
one universe, so the desk shows a single network called **Theatrical** and only universe 1 reaches the fixtures. Its
only DMX fixture is the moving light. Everything else on the desk works as on 1.20.1.

## 2. Get and place the desk

There are two desks, both in the **Theatrical: StageDesk** creative tab: **StageDesk SD-1 Lighting Console**
(`/give @s stagedesk:sd1`) and the larger **StageDesk SD-X Lighting Console** (`/give @s stagedesk:sdx`).
They have no crafting recipe. Both run the same software; the SD-X's surface is described in [The SD-X](sdx.md).

| | SD-1 | SD-X |
| --- | --- | --- |
| Width | 6 blocks of desk, plus a block of monitor overhang each side (8 to the right of the block you place) | 8 blocks of desk plus one each side (10) |
| Depth | 2, plus one row for the monitors behind | 2, plus one row for the display panel behind |
| Headroom | 3 blocks | 3 blocks |

Place it on the floor. The block you place is the front-left corner of the footprint (the first overhang block; the desk itself starts one block in). Keep that footprint clear: breaking any part
removes the whole desk (and its show, so save to a file first).

![The SD-1, placed](../images/wiki/doc-deck-whole.jpg)

## 3. Working the desk

- **Right-click** any key, fader, button or screen. Holding right-click repeats, which is handy for `+%` / `-%`.
- **Mouse wheel** over a fader, encoder or the level wheel turns it.
- A **readout under the crosshair** names the control and its value, for example `Fader 3: 75%`.
- **Hold the middle mouse button** on the desk or a monitor to zoom in; release to zoom back out.
- Clicks reach up to 8 blocks, in any game mode, but never through walls.

Every control is listed on [The desk surface](desk.md).

## 4. Pick a network

1. Right-click the **DMX network dropdown** at the bottom right of the palm rest.
2. It lists the Theatrical networks you may send on (public ones, and ones where you have the send role). Pick one.

The desk then outputs its universe there from the server, even when nobody is online. The softkeys **Univ-** and
**Univ+** (page 1) choose which universe of that network the desk drives. If the list is empty, see the [FAQ](faq.md).

## 5. Patch

1. Press `Address Patch` (or open `Tab 12`). While Patch shows, the command line patches and reads `Patch Channel:`.
2. Type `1` `@` `1` `0` `1` `Enter` to put channel 1 at DMX address 101. `1` `@` `Enter` unpatches it (after a confirm).
3. Tap the **Type** column of a row to change the channel's fixture type.
4. Press `Live` to leave Patch.

![Patch by Channel](../images/wiki/doc-patch-chan.jpg)

Fixture types:

| Type | DMX slots |
| --- | --- |
| Dimmer | intensity |
| LED Fresnel, LED Panel (Theatrical) | intensity, R, G, B |
| Moving Light, Moving Wash (Theatrical) | intensity, R, G, B, focus, pan, tilt |
| Spot 8ch | intensity, pan, tilt, R, G, B, gobo, focus |
| Spot 14ch | intensity, pan, tilt, R, G, B, strobe, gobo, gobo rotation, prism, zoom, iris, edge, frost |
| Wash 9ch | intensity, pan, tilt, R, G, B, strobe, zoom, frost |
| RGB 3ch | R, G, B (virtual intensity) |
| Dimmer + RGB 4ch, RGB + Dimmer 4ch | intensity and R, G, B |
| Moving Head 5ch | intensity, pan, tilt, focus, gobo |

The library also holds a few real fixtures (ETC, Martin, Robe, Vari-Lite, Chauvet, Clay Paky, Elation and generic types). Tap the Type column to see them.

Lights without an intensity slot get virtual intensity: their color is scaled by the level. Patch by Address
(`Format`) lists every address and what sits on it; see [Patch](displays.md#patch-tab-12) and the Patch commands in
[Command line](commands.md#patch).

## 6. Light something

Type `1` `Thru` `1` `0` `At` `Full` `Enter`. Channels 1-10 go to 100 % on the Live display, and the lights follow.
`Sneak` `Enter` releases them. Now follow the [example show](example-show.md).
