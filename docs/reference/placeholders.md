---
title: Placeholders
description: PlaceholderAPI tokens.
sidebar:
  order: 3
---

PlaceholderAPI has to be installed when RexKoth enables. Restart after adding it.

## Running event

| Placeholder | Description |
|---|---|
| `%rexkoth_active%` | `true` while an event runs |
| `%rexkoth_name%` | The hill's name, or `messages.none` |
| `%rexkoth_display%` | The hill's display name as plain text |
| `%rexkoth_world%`, `%rexkoth_x%`, `%rexkoth_y%`, `%rexkoth_z%` | Where the hill is |
| `%rexkoth_capper%` | Who is capturing, or `messages.none` |
| `%rexkoth_contested%` | `true` while more than one player is in the hill |
| `%rexkoth_time_left%` | Capture time the capper still needs, `mm:ss` |
| `%rexkoth_time_left_seconds%` | Same, in seconds |
| `%rexkoth_progress_percent%` | 0 to 100 |
| `%rexkoth_event_left%` | Time until the event ends, `mm:ss` |
| `%rexkoth_capping%` | `true` when the player is the capper |
| `%rexkoth_in_zone%` | `true` when the player stands in the hill |

## Next event

| Placeholder | Description |
|---|---|
| `%rexkoth_next_name%` | The hill, or `messages.random` |
| `%rexkoth_next_time%` | When, in `settings.date-format` |
| `%rexkoth_next_in%` | Time until it starts, like `2h 5m` |
| `%rexkoth_next_in_clock%` | Same, as `h:mm:ss` |
| `%rexkoth_next_in_seconds%` | Same, in seconds. `-1` when nothing is scheduled |

## Stats

| Placeholder | Description |
|---|---|
| `%rexkoth_captures%` | Hills the player captured |
| `%rexkoth_events%` | Events the player stood in a hill during |
| `%rexkoth_time_capping%` | Time the player spent capturing |
| `%rexkoth_rank%` | Position in the top list, or empty |
| `%rexkoth_top_<n>_name%` | Name at position n, or `-` |
| `%rexkoth_top_<n>_captures%` | Captures at position n |
