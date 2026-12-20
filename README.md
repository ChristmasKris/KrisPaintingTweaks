# <img src="common/src/main/resources/assets/krispaintingtweaks/icon.png" width="42" height="42" align="middle" alt=""> Kris's painting tweaks

A Minecraft Java mod that smooths lighting across paintings, cycles through designs without repeats for each player, and adds optional painting IDs to F3. Supports Fabric, Quilt, and NeoForge.

Minecraft Java Edition 26.3 · Kristian Benko

Hang a painting, break it and try again. You'll see each design of the same size once before the cycle starts over. A lantern beside a large painting casts a smooth gradient across the canvas.

| Vanilla lighting | Smooth painting lighting |
| --- | --- |
| ![The light changes abruptly at each block on the painting](docs/lighting-before.png) | ![The light fades gradually from the lantern across the same painting](docs/lighting-after.png) |

## Installation

Choose **one** file for your loader. The same file works on clients and servers. Place it in the instance's `mods` folder.

| Loader | File | Required library |
| --- | --- | --- |
| Fabric 0.19.5+ | `krispaintingtweaks-fabric-1.0.0+26.3.jar` | Fabric API for 26.3 |
| Quilt (tested on 0.30.2) | The same Fabric JAR | Fabric API for 26.3 |
| NeoForge 26.3.0.119+ for Minecraft 26.3 | `krispaintingtweaks-neoforge-1.0.0+26.3.jar` | None |

| Where the mod is installed | What happens |
| --- | --- |
| Singleplayer | All three features are available. |
| LAN host | All players use the host's placement setting. Each player keeps their own history. |
| Dedicated server | Everyone gets the server's placement behavior, including players using vanilla clients. |
| Client joining a server | Lighting and F3 work locally. The server decides which painting gets placed. |

For all three features in multiplayer, install the JAR on the host or server and on each client that wants the visual features.

## Settings

For an in-game settings screen, install the matching [Cloth Config](https://modrinth.com/mod/cloth-config) build. On Fabric and Quilt, also install [Mod Menu](https://modrinth.com/mod/modmenu). NeoForge has its own Mods screen. Select **Kris's painting tweaks → Configure**. All settings are also available in `config/krispaintingtweaks.json` while the game or server is closed.

| Option | Default | Effect |
| --- | --- | --- |
| `smoothLighting` | On | Blends the light at shared corners on the front of large paintings. Requires Minecraft's Smooth Lighting setting. |
| `nonRepeatingPlacement` | On | Cycles the available designs for each painting size. Controlled by the host or server. |
| `showPaintingId` | Off | Adds the variant ID to F3 when you aim at a painting within reach. Respects reduced debug information. |

![The three controls in Cloth Config](docs/settings.png)

## How placement works

Minecraft still decides what size fits the wall. Each player has a separate cycle for every width and height, saved with the world and shared between its dimensions. If you've seen all eight vanilla 1×1 designs, the next cycle starts with a different design from the last one you placed. A size with only one available design always uses it.

Failed placements and items with a specific design leave the cycle alone. Disabling the option pauses the cycle. The mod reads the placeable painting tag, so data packs can add more designs.

Fabric and Quilt use the same world data. NeoForge stores its history separately. Changing between these two builds starts a separate cycle.

## License

Source available. All rights reserved. You may use the mod and view its source. Modpacks may include the original, unmodified mod by downloading it directly from an official distribution source. See [LICENSE](LICENSE) for the full terms.
