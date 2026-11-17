# Majority Sleep

PlatinumBridge configures Minecraft's native sleep percentage so a minority of players can sleep through the night for the whole Overworld.

Default configuration:

```yaml
core:
  majority-sleep:
    enabled: true
    percentage: 40
```

At 40%, Minecraft calculates the number of players required to sleep from the players currently eligible for sleep. For example, 4 of 10 players is enough. Players who remain awake do not prevent the night from being skipped.

The module applies the gamerule to all currently loaded worlds whose environment is `NORMAL`, and to additional Overworlds when they load. Nether and End worlds are not changed. The actual sleep counting and time transition remain vanilla Minecraft behaviour; PlatinumBridge does not teleport players, force them into beds, or run a custom vote.

Set `enabled: false` to leave each world's existing gamerule unchanged. Set `percentage` to any integer from 0 to 100.
