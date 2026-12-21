# AntiXray

Ray-traced ore hiding for **Paper 1.21.0–26.4.0**, built on [AntiCore](https://github.com/csgo228cheese-blip/AntiCore).

AntiXray replaces ores the player cannot actually see with surrounding rock **per player**. Ores
exposed to the player's visible air anywhere in the loaded view distance stay real, including ores
that are genuinely exposed on the surface. Everything below the landscape surface is replaced
unless AntiCore's line-of-sight volume marks the ore cell visible. It is the ore module of the
ServerDev stack and a **GPLv3** alternative to Orebfuscator's ore pass.

AntiXray is the ore module of the ServerDev stack:

| Module | Responsibility |
|---|---|
| [AntiCore](https://github.com/csgo228cheese-blip/AntiCore) | Terrain cache, ray tracing and visibility core |
| [AntiFreecam](https://github.com/csgo228cheese-blip/AntiFreecam) | Terrain and block visibility |
| [AntiESP](https://github.com/csgo228cheese-blip/AntiESP) | Entity visibility |
| **AntiXray** (this plugin) | Ray-traced ore hiding: unseen ores are replaced with surrounding rock |
| [AntiBaritone](https://github.com/csgo228cheese-blip/AntiBaritone) | Baritone and pathfinding-automation detection (standalone; shares only PacketEvents) |
| [AntiScope](https://github.com/csgo228cheese-blip/AntiScope) | Client mod detection, device ids and persistent player statistics (standalone; shares only PacketEvents) |
| [AntiCheat](https://github.com/csgo228cheese-blip/AntiCheat) | Simulation anticheat with ServerDev detection extensions |

## License and Orebfuscator

AntiXray is licensed under the **GNU General Public License v3.0** (see `LICENSE`). It is an
independent implementation, but it ports design and configuration semantics from
[Orebfuscator](https://github.com/Imprex-Development/orebfuscator) 5.6.2
(Copyright © Imprex-Development and contributors, GPLv3):

* weighted random replacement blocks with `min-y` / `max-y` and per-world lists
  (`replacements.random-blocks`, Orebfuscator `randomBlocks`);
* Orebfuscator-style layer obfuscation (`replacements.layer`, `layerObfuscation`);
* weighted multi-list merging per world/height.

See `NOTICE` for the attribution. AntiXray does **not** copy Orebfuscator's chunk/ProtocolLib engine:
visibility is per-player ray tracing from AntiCore, and all packets go through **PacketEvents**.
ProtocolLib is not used.

## Why not run Orebfuscator next to the stack?

Orebfuscator 5.6.2 uses ProtocolLib, which intercepts outbound chunk packets before PacketEvents.
AntiCore would cache Orebfuscator's decoy column as real terrain and corrupt surface/line-of-sight data.
AntiXray listens on the same PacketEvents pipeline as AntiCore, so the cache always contains real
terrain.

## How it works

* Registers an `XrayMaskLayer` with AntiCore (order 100, so it sees the real column before AntiFreecam
  fills hidden terrain).
* Scans each chunk once for ore blocks using section palettes and caches the positions.
* Builds a player-independent base column with every hidden ore replaced by:
  * `fill-material` in `FILL` mode (stone/deepslate/netherrack/end stone or an explicit material), or
  * a deterministic weighted random block in `RANDOM` mode. The decoy is stable for a coordinate (or a
    chunk Y layer with `layer: true`), so resending a chunk never makes hidden ores flicker.
* Restores ores whose cells are marked visible by AntiCore's line-of-sight volume (an exposed wall
  face anywhere in the loaded view distance). Hidden ores behind solid rock stay replaced.
* The landscape surface is computed from solid terrain only: water, leaves and logs never push it up,
  so an ocean or a tree canopy does not keep the ores under it exposed.
* With the default `surface-layers: 0` only the actual surface block stays real; an ore one block below
  the grass is hidden unless the player's sphere really contains it.
* Chunk resends after visibility or block changes are handled by AntiCore; ore indices are updated
  incrementally, so a single block edit no longer re-indexes the whole chunk.

AntiFreecam also fills hidden terrain. When both are installed they consume the same AntiCore
visibility snapshot: AntiFreecam fills hidden blocks/air and AntiXray hides only hidden ores while
keeping every exposed ore real across the loaded view distance. AntiCore 1.7.1 or newer is
recommended for the full 512-block line-of-sight reach and 8192-section cap.

## Requirements

* Paper 1.21.0–26.4.0 (or a compatible fork)
* Java 21 for 1.21.x, Java 25 for 26.x
* [AntiCore](https://github.com/csgo228cheese-blip/AntiCore) 1.7.1 or newer (for full-view ore visibility)
* PacketEvents 2.15.1

26.4.1 is not supported until PacketEvents 2.15.2 is released. 1.20.x is not supported.

## Build

```bash
mvn clean package
```

The plugin is written to `target/AntiXray-2.2.4.jar`.

```bash
mvn test
```

## Install

1. Put `packetevents-spigot-2.15.1.jar`, `AntiCore-1.7.1.jar` and `AntiXray-2.2.4.jar` in `plugins/`.
2. Restart the server. `config.yml` is created on first start.
3. Remove Orebfuscator if it was hiding the same ores; two plugins rewriting ore blocks fight over the
   same chunk packet.

## Configuration

| Key | Default | Meaning |
|---|---|---|
| `enabled` | `true` | Master switch |
| `surface-layers` | `0` | Top N blocks of each column are never replaced; 0 keeps only the surface block |
| `ores` | 19 vanilla ores | Material names treated as ores (all block states of each material) |
| `fill-material` | `AUTO` | FILL replacement; `AUTO` = deepslate below Y=0, stone above, netherrack/end stone by dimension |
| `replacements.mode` | `FILL` | `FILL` or `RANDOM` (weighted Orebfuscator-style decoys) |
| `replacements.layer` | `false` | RANDOM only: one decoy per chunk Y layer (`layerObfuscation`) |
| `replacements.random-blocks` | 4 lists | `name`, optional `worlds`, `min-y`, `max-y`, weighted `blocks` |
| `worlds.<name>` | `true` | Per-world switch |
| `debug` | `false` | Verbose logging |

`worlds` in a random-block list: omitted/empty or `["*"]` matches every world; otherwise world names
are matched case-insensitively. Overlapping lists for the same world and Y are merged and their weights
add up. If no list matches, `fill-material` is used as a fallback.

Example (`RANDOM` mode):

```yaml
replacements:
  mode: RANDOM
  layer: false
  random-blocks:
    - name: overworld-stone
      worlds: [world]
      min-y: -5
      max-y: 2031
      blocks:
        stone: 15
        diamond_ore: 10
        emerald_ore: 5
        gold_ore: 5
        iron_ore: 5
        copper_ore: 5
        coal_ore: 5
        lapis_ore: 5
        redstone_ore: 5
    - name: overworld-deepslate
      worlds: [world]
      min-y: -64
      max-y: -6
      blocks:
        deepslate: 15
        deepslate_diamond_ore: 10
        deepslate_emerald_ore: 5
        deepslate_gold_ore: 5
        deepslate_iron_ore: 5
        deepslate_copper_ore: 5
        deepslate_coal_ore: 5
        deepslate_lapis_ore: 5
        deepslate_redstone_ore: 5
```

With `layer: true` every block of the same Y layer in a chunk gets the same decoy; verify with a probe:
all ores at one Y level in a chunk show the same replacement, and the layer above/below can differ.

## Localization and per-world

`language: en_EN|ru_RU` selects `messages.yml` or `messages_ru_RU.yml`;
`player-locale: true` follows each player's `Player#locale()` (`ru` → Russian, any other
locale → English); console/non-player senders use `language`.
`update-check: true` performs one asynchronous GitHub release check on startup.

`worlds.<worldName>` accepts `enabled`, `surface-layers`, `fill-material`. World names are
Bukkit names, matching Multiverse-Core (`/mv list`). The ore base is cached per chunk and
shared by every viewer; visible ores are restored per player.

## Commands

| Command | Permission | Description |
|---|---|---|
| `/antixray help` | `antixray.command.help` | command list |
| `/antixray status` | `antixray.command.status` | cached chunks, hidden ore count, replacement mode |
| `/antixray reload` | `antixray.command.reload` | reload config, rebuild replacement tables and re-send the neighbourhood |
| `/antixray probe` | `antixray.command.probe` | inspect the targeted block as AntiXray sees it |
| `/antixray lists` | `antixray.command.lists` | show random replacement lists |
| `/antixray debug` | `antixray.command.debug` | toggle verbose logging |

`antixray.admin` (default `op`) grants every `antixray.command.*` node as a child.
`antixray.bypass` (default `false`) skips ore hiding for that player.
Alias: `/axray`. `/antixray reload` is always present (unlike Orebfuscator).

## License

GNU General Public License v3.0. See `LICENSE` and `NOTICE`.