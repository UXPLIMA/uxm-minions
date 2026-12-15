<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmMinions: small workers that mine, farm and fight" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-minions/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-minions%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-minions/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-minions/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmMinions** lets players place small workers that mine, chop, farm, fish, fight, collect, feed, sell, spawn or
heal on their own. Every minion type is a file, every level of it is a record of numbers, and the output goes into
the minion's own storage, a nearby chest, or straight to a sale. Every type, window and line a player reads is a
plain file, in seven languages.

One jar, nothing else required. A shop plugin, an economy, PlaceholderAPI and the claim plugins are used when present.

**[Download](https://github.com/UXPLIMA/uxm-minions/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmminions)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-minions/issues)**

## What it does

### Put one down

<img src="docs/images/world.jpg" alt="A level 3 miner minion with a pickaxe facing a diamond ore block, its hologram above it" width="100%">

`/uxmminions give <player> <type> [level]` hands out a minion item; the player places it and it works while they are
on the server and its chunk is loaded. A hologram shows its type, level, state and how full it is. Ten types ship as examples:
miner, lumberjack, farmer, fisher, slayer, collector, feeder, seller, spawner and healer.

### Look after it

<img src="docs/images/info.jpg" alt="The miner's window with its details hovered: level 3, its state and 31 fuel" width="100%">

The minion's window shows its storage, fuel, level and look. Fuel grades from charcoal to a nether star make it work
faster and longer. Each level raises its speed, reach and storage and can change the tool it holds. Players choose
a skin, trust friends, and pick where the output goes: its own storage, a chest nearby or a sale.

### Kept in check

Limits per player or island, per type, per chunk and per world, with extra slots granted by command. Claims are
respected, the loops that would print money are closed out of the box, and a ledger and an audit record what every
minion did. An in-game editor writes new types.

## Install

Download `uxmMinions-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-minions/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmminions).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
