---
title: RexKoth
description: King of the Hill events for Paper, Purpur, and Folia.
---

RexKoth runs King of the Hill events. A hill is a box you mark with the wand. When an event starts, the first player to stand in the hill alone for the capture time wins the rewards.

Messages use MiniMessage. Legacy `&` codes, `&#RRGGBB`, and `#RRGGBB` also work.

## Files

```
plugins/RexKoth/
  config.yml
  zones.yml
  data.yml
```

`zones.yml` holds the hills. You can edit it by hand and run `/koth reload`.

`data.yml` holds player stats. It is written after every event and when the server stops.

A reload that adds missing keys writes `config.yml.bak.<timestamp>` first. Values you already set stay as they are.

## Next

- [Installation](/rexkoth/getting-started/installation/)
- [Hills and events](/rexkoth/guides/hills/)
- [Settings](/rexkoth/configuration/overview/)
