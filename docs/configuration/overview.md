---
title: Settings
description: The sections of config.yml.
sidebar:
  order: 1
---

| Section | What it controls |
|---|---|
| `settings` | Default capture time, event time limit, reset on leave, ignored game modes, number and date formats |
| `schedule` | Time zone, minimum players, countdown announcements, and the event list |
| `rewards` | Vault money and console commands for the winner |
| `bossbar` | Who sees it, colors, and the text while idle, capturing, or contested |
| `actionbar` | Text for the capper and for players in a contested hill |
| `broadcast` | Whether to announce capture starts, lost captures, and contests |
| `wand` | Wand item, name, and lore |
| `sounds` | Sounds for event start, announcements, and captures |
| `messages` | Every message. `<prefix>` inserts `messages.prefix` |

## Tokens in bars and status messages

| Token | Meaning |
|---|---|
| `{koth}` | The hill's display name |
| `{zone}` | The hill's name |
| `{capper}` | Who is capturing, or `messages.none` |
| `{left}` | Capture time the capper still needs, as `mm:ss` |
| `{left_seconds}` | Same, in seconds |
| `{progress}` | Seconds the capper has held the hill |
| `{percent}` | Capture progress, 0 to 100 |
| `{event_left}` | Time until the event ends, or `messages.no-limit` |
| `{world}`, `{x}`, `{y}`, `{z}` | Where the hill is |
