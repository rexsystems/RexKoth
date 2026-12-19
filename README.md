<p align="center">
  <img src=".github/icon.png" alt="RexKoth logo" width="128">
</p>

# RexKoth

King of the Hill events for Paper, Purpur, and Folia. Mark a hill with the wand, schedule it or start it by hand, and the first player to hold it alone for the capture time wins.

<p>
  <img src="https://img.shields.io/badge/Minecraft-1.21%2B-62B47A?style=for-the-badge" alt="Minecraft 1.21+">
  <img src="https://img.shields.io/badge/Java-21-blue?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
</p>

## Features

- Hills are boxes between two corners. Set them with the wand or `/koth pos1` and `/koth pos2`
- One player alone in the hill captures. A second player pauses the capture until one of them leaves
- Capture time per hill or one default, and an optional time limit per event
- Choose whether a capper who steps out starts over or keeps their time
- Schedule events by day and time in `config.yml`, with a random hill option, a minimum player count, and countdown announcements
- Boss bar and action bar with the capper and time left
- Rewards: console commands (so you can hand out RexCrates keys or anything else) and optional Vault money, per hill or for all hills
- Lifetime stats: captures, time spent capturing, events played, and `/koth top`
- PlaceholderAPI placeholders for the running event, the next event, and stats
- Folia safe. Player checks run on each player's own thread

## Requirements

- Java 21
- Paper, Purpur, or Folia 1.21+
- Vault and an economy plugin, only for money rewards
- PlaceholderAPI, only for the placeholders

## Install

1. Put the jar in `plugins/`
2. Restart
3. Make a hill: `/koth wand`, click two corners, `/koth create castle`
4. Edit `plugins/RexKoth/config.yml` for times and rewards, then run `/koth reload`

## Commands

| Command | Permission |
|---|---|
| `/koth` | `rexkoth.use` (shows the running event) |
| `/koth list` | `rexkoth.use` |
| `/koth next` | `rexkoth.use` |
| `/koth stats [player]` | `rexkoth.use` |
| `/koth top` | `rexkoth.use` |
| `/koth start <zone\|random> [minutes]` | `rexkoth.admin` |
| `/koth stop` | `rexkoth.admin` |
| `/koth wand`, `/koth pos1`, `/koth pos2` | `rexkoth.admin` |
| `/koth create <name>`, `/koth setarea <name>`, `/koth delete <name>` | `rexkoth.admin` |
| `/koth setcapture <name> <seconds>`, `/koth setname <name> <display name>` | `rexkoth.admin` |
| `/koth tp <name>` | `rexkoth.admin` |
| `/koth reload` | `rexkoth.admin` |

Aliases: `/rexkoth`, `/rkoth`

## Documentation

The pages in [docs/](docs/index.md) drop into a Starlight site at `src/content/docs/rexkoth/`. Paste `docs/sidebar.mjs` into the site sidebar.

## Build

```
mvn clean package
```

## License

Licensed under the [GNU Affero General Public License v3.0](LICENSE).
