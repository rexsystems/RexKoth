---
title: Hills and events
description: Make hills, run events, and give rewards.
sidebar:
  order: 1
---

## Make a hill

1. `/koth wand` gives you the wand
2. Left click a block for corner 1, right click a block for corner 2. `/koth pos1` and `/koth pos2` use the block you stand on instead
3. `/koth create castle`

Both corners are part of the hill. Include the air above the floor, or players jumping will leave it.

Change a hill later:

- `/koth setarea castle` moves it to your current corners
- `/koth setcapture castle 120` sets its capture time. `0` uses `settings.capture-seconds`
- `/koth setname castle <gold>Castle` sets the name shown in messages
- `/koth delete castle` removes it

A hill can't be moved or deleted while it is running.

## How a capture works

Once a second RexKoth looks at who stands in the hill.

- One player alone gains a second. When they reach the capture time, they win
- Two or more players pause the capture. If the capper is no longer among them, they lose it
- When the capper leaves, `settings.reset-on-leave: true` makes them start over. With `false` they keep their time if they come back before anyone else takes the hill

Players in `settings.ignored-gamemodes`, dead players, and players without `rexkoth.capture` don't count.

An event ends with no winner after `settings.max-duration-minutes`, or after the `duration` of its schedule entry, or with `/koth stop`. Stopped events give no rewards.

## Schedule

```yaml
schedule:
  enabled: true
  timezone: "Europe/Bucharest"
  min-players: 2
  announce-before: [900, 300, 60, 10]
  events:
    - zone: castle
      days: [saturday, sunday]
      times: ["20:00"]
      duration: 20
    - zone: random
      days: [weekdays]
      times: ["18:00", "21:00"]
      duration: 0
```

`days` takes `daily`, `weekdays`, `weekends`, or day names. A scheduled event is skipped when another one is still running or fewer than `min-players` are online.

## Rewards

```yaml
rewards:
  money: 5000
  commands:
    - "rexcrates give {player} koth 1"
    - "broadcast {player} won {koth}"
```

Commands run from the console. `{player}` is the winner, `{uuid}` their UUID, and `{koth}` the hill's name.

A hill can have its own rewards in `zones.yml`. When set, they replace the ones in `config.yml` for that hill:

```yaml
zones:
  castle:
    rewards:
      money: 10000
      commands:
        - "rexcrates give {player} legendary 1"
```
