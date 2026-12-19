<p align="center">
  <img src="docs/images/banner.svg" alt="Theatrical: StageDesk, a touch DMX lighting console add-on for Theatrical" width="820">
</p>

<p align="center">
  <a href="https://github.com/TonyD365/theatrical-stagedesk/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/TonyD365/theatrical-stagedesk?color=e8892b&include_prereleases"></a>
  <a href="https://github.com/TonyD365/theatrical-stagedesk/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/TonyD365/theatrical-stagedesk/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Minecraft 1.19.2 | 1.20.1" src="https://img.shields.io/badge/Minecraft-1.19.2%20%7C%201.20.1-62B47A">
  <img alt="Fabric" src="https://img.shields.io/badge/loader-Fabric%20%7C%20Forge-DBD0B4">
  <img alt="Needs Theatrical" src="https://img.shields.io/badge/needs-Theatrical-e8892b">
  <a href="LICENSE"><img alt="MIT license" src="https://img.shields.io/github/license/TonyD365/theatrical-stagedesk?color=22d3ee"></a>
</p>

<p align="center">
  <a href="https://github.com/TonyD365/theatrical-stagedesk/releases/latest"><b>⬇️ Download</b></a> ·
  <a href="https://tonyd365.github.io/theatrical-stagedesk/">Website</a> ·
  <a href="#features">Features</a> ·
  <a href="#install">Install</a> ·
  <a href="CHANGELOG.md">What's new</a> ·
  <a href="README.zh-CN.md">中文</a> ·
  <a href="https://github.com/TonyD365/theatrical-stagedesk/issues/new/choose">Report a problem</a>
</p>

**StageDesk** is an add-on for [Theatrical](https://modrinth.com/mod/theatrical): a full-size lighting console in Minecraft that
replicates **ETC Eos** exactly: the same command syntax, displays, keys and behaviour. A professional Eos programmer can sit down and
use it with no training. Type `Chan 1 Thru 10 @ Full Enter`, record cues, press **GO**; it drives Theatrical's fixtures over DMX.

Everything is clicked directly in the world, with no menus in between, like the consoles in
[VenueSound](https://github.com/TonyD365/venue-sound), its sister mod for sound.

> StageDesk is a fan-made mod. It is not affiliated with or endorsed by ETC.

## Works like Eos

The command reference is the official [Eos manual](https://www.etcconnect.com/WebDocs/Controls/EosFamilyOnlineHelp/en/Default.htm): anything it says about syntax, displays or keys applies here. The only differences are:

- You can type on the command line with your keyboard; it asks "Do you mean ...?" when it is unsure.
- The At key is shown as `@` on the command line.
- Shift + right-click puts a monitor in screen view with a free pointer (drag, mouse wheel).

## Two desks

| | |
| --- | --- |
| **SD-1** (6 blocks of desk, 8 with monitors) | The compact desk: 40 faders in two rows, two monitors on stands. |
| **SD-X** (8 blocks of desk, 10 with the display panel) | The flagship desk: one wide display panel, 40 target keys, ten motorised faders with lit scroll wheels, an encoder screen with six encoders. See the [SD-X guide](docs/guide/sdx.md). |

Both run the same software, and a show saved on one loads on the other.

![The StageDesk SD-X](docs/images/sdx.png)

## Features

![The StageDesk SD-1](docs/images/sd1.png)

- **Cues and playback:** cue lists with per-channel fades, Assert, Mark and AutoMark, links and loops, background playbacks, cue numbers to thousandths, fader playbacks on the same cue engine.
- **Palettes, presets and groups:** intensity / focus / colour / beam palettes, presets that nest palettes, groups with Offset, colour paths.
- **Effects, subs, macros, snapshots:** step, absolute and relative effects with built-ins, subs with priority and HTP/LTP, macros with Loop and Wait, snapshots.
- **Manual control:** Sneak, Park, Capture, Null and Make Manual per parameter, Query, Recall From, Rem Dim, Highlight, Offset.
- **Multi-universe patch:** up to 64 universes, absolute addresses (`u/address`), output to the matching Theatrical DMX networks from the server, even with nobody online.
- **Fixture library:** real fixtures with modes and Pan/Tilt/Zoom ranges, and Theatrical's own lights. More lights load from JSON files and resource packs; ready packs, such as the Extra Lights gobo heads with their gobo pictures, are in [`fixture-packs/`](fixture-packs) as downloadable zips (also on the website). Patch has parts, attributes, Unpatch and Swap.
- **Displays:** Live, PSD, Patch, Cues, Groups, Palettes, Effects, Color Picker, ML Controls, Augment3d, Show Control and more, on **two monitors**, by Eos tab number.
- **Shows:** saved in the world; Setup, Record/Delete Confirm and the other system settings as in Eos.
- **Loaders:** Fabric and Forge, Minecraft 1.19.2 and 1.20.1.

Right-click any key, fader or screen; the mouse wheel turns faders, encoders and the level wheel; hold the middle mouse button to zoom in. Clicks work up to 8 blocks away in any game mode, but never through walls.

![Monitor](docs/images/sd1-monitor.png)

See the [changelog](CHANGELOG.md) for the full list.

## Also built

- **Web mirror:** both monitors and the key surface in a browser on your computer, with pop-out windows; click a desk in game to bind it. See the [web mirror guide](docs/guide/web.md).
- **Moving lights that follow players**, with Focus Points and Trackables.
- **Eos-style display layout:** the CIA browser, Home, Quick Access and scrolling lists.

## Install

StageDesk runs on **Fabric** and on **Forge**, for Minecraft **1.19.2** and **1.20.1**.

| You need | Fabric | Forge |
|---|---|---|
| Minecraft | 1.19.2 or 1.20.1 | 1.19.2 or 1.20.1 |
| Loader | [Fabric Loader](https://fabricmc.net/use/) 0.15 or newer | [Forge](https://files.minecraftforge.net/) 43 or newer (1.19.2), 47 or newer (1.20.1) |
| [Fabric API](https://modrinth.com/mod/fabric-api) | for your Minecraft version | not needed |
| [Theatrical](https://modrinth.com/mod/theatrical) | for your Minecraft version (Fabric) | for your Minecraft version (Forge) |
| [Architectury API](https://modrinth.com/mod/architectury-api) | for your Minecraft version (Fabric) | for your Minecraft version (Forge) |

Download the StageDesk jar for your loader from the [latest release](https://github.com/TonyD365/theatrical-stagedesk/releases/latest)
(`theatrical-stagedesk-fabric-<version>+mc<minecraft>.jar` for Fabric, `theatrical-stagedesk-forge-<version>+mc<minecraft>.jar` for Forge,
where `<minecraft>` is `1.19.2` or `1.20.1`) and put it in your `mods` folder with the mods above.

**Minecraft 1.19.2:** Theatrical for 1.19.2 (1.0.0-alpha.3) is an early Theatrical. It has no DMX networks and only
one universe, so the desk shows a single network called **Theatrical** and only universe 1 reaches the fixtures. Its
only DMX fixture is the moving light. Everything else on the desk works as on 1.20.1.

## Help and feedback

- Found a bug or have an idea? [Open an issue](https://github.com/TonyD365/theatrical-stagedesk/issues/new/choose).
- See [SUPPORT.md](SUPPORT.md) and [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[MIT](LICENSE). StageDesk is an independent fan project and is not affiliated with any lighting

The desk screens use the [Inter](https://github.com/rsms/inter) typeface by The Inter Project Authors, under the SIL Open Font License 1.1 (`src/main/resources/assets/stagedesk/font/inter-ofl.txt`).
console manufacturer.
