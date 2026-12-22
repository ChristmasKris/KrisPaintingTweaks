# <img src="common/src/main/resources/assets/krispaintingtweaks/icon.png" width="42" height="42" align="middle" alt=""> Kris's painting tweaks

A Minecraft Java mod that smooths lighting across paintings and framed maps, cycles through designs without repeats for each player, and adds optional painting IDs to F3. Supports Fabric, Quilt, and NeoForge.

Minecraft Java Edition 1.20 through 26.4.1 · Kristian Benko

Hang a painting, break it and try again. You'll see each design of the same size once before the cycle starts over. A lantern beside a large painting casts a smooth gradient across the canvas.

| Vanilla lighting | Smooth painting lighting |
| --- | --- |
| ![The light changes abruptly at each block on the painting](docs/lighting-before.png) | ![The light fades gradually from the lantern across the same painting](docs/lighting-after.png) |

## Smooth map lighting

Hang maps next to one another in regular item frames. Light fades across the shared edges, even if you rotate individual maps. Maps in your hand, single maps and glow item frames keep their usual lighting.

These 16 maps show a coastline in the Overworld. Look at the water between the two shores. In vanilla, the brightness changes abruptly at each map edge. With **Smooth map lighting** on, the light fades gradually away from the lantern.

| Vanilla lighting | Smooth map lighting |
| --- | --- |
| ![Square patches of light divide the water and forest on a wall of 16 Minecraft maps](docs/maps-before.png) | ![Lantern light fades smoothly across the same water and forest](docs/maps-after.png) |

Both lighting options require **Smooth Lighting** in Minecraft's video settings.

## Installation

Choose **one** file for your loader and exact Minecraft release. The same file works on clients and servers. Place it in the instance's `mods` folder.

| Loader | File | Required library |
| --- | --- | --- |
| Fabric or Quilt | `KrisPaintingTweaks-Fabric-Quilt-1.1.0+<mc>.jar` | [Fabric API](https://modrinth.com/mod/fabric-api) through 26.3 |
| NeoForge | `KrisPaintingTweaks-NeoForge-1.1.0+<mc>.jar` | None |

Fabric files for 26.4 and 26.4.1 use the shorter `Fabric` label. The part after `+` is your Minecraft version, for example `+1.21.5`. NeoForge support starts at 1.20.1. Some Minecraft releases only have beta NeoForge builds.

**On 26.4 and 26.4.1**, Fabric API is optional for new worlds. To keep your painting history when upgrading from 26.3 on Fabric or Quilt, install a matching Fabric API on the host before opening the upgraded world for the first time.

Quilt Loader 0.30.2 ran both of these versions in direct tests without Fabric API. The matching Fabric API builds require a newer loader. Use Fabric if you need to import history or your Quilt launcher does not list the release.

| Where the mod is installed | What happens |
| --- | --- |
| Singleplayer | All features for your version are available. |
| LAN host | All players use the host's placement setting. Each player keeps their own history. |
| Dedicated server | Everyone gets the server's placement behavior, including players using vanilla clients. |
| Client joining a server | Lighting and F3 work locally. The server decides which painting gets placed. |

For all features in multiplayer, install the JAR on the host or server and on each client that wants the visual features.

## Settings

For an in-game settings screen, install the matching [Cloth Config](https://modrinth.com/mod/cloth-config) build. On Fabric and Quilt, also install [Mod Menu](https://modrinth.com/mod/modmenu). NeoForge has its own Mods screen. For NeoForge 1.20.1, use the Forge build of Cloth Config. Select **Kris's painting tweaks → Configure**. All settings are also available in `config/krispaintingtweaks.json` while the game or server is closed.

For the settings screen on **NeoForge 1.20.3**, use [Cloth Config 13.0.114](https://modrinth.com/mod/cloth-config/version/KBfIrjbA) or [13.0.112](https://modrinth.com/mod/cloth-config/version/srGqKdky). Both work on 1.20.3 even though the download titles say 1.20.4. NeoForge 1.20.3 rejects Cloth Config 13.0.121 and 13.0.138.

| Option | Default | Effect |
| --- | --- | --- |
| `smoothLighting` | On | Blends the light at shared corners on the front of large paintings. Requires Minecraft's Smooth Lighting setting. |
| `smoothMapLighting` | On | Blends light across adjacent maps in regular item frames. Requires Minecraft's Smooth Lighting setting. |
| `nonRepeatingPlacement` | On | Cycles the available designs for each painting size. Controlled by the host or server. |
| `showPaintingId` | Off | Adds the variant ID to F3 when you aim at a painting within reach. Respects reduced debug information. |

![The four settings in Cloth Config](docs/settings.png)

## How placement works

Minecraft still decides what size fits the wall. Leave a 1×1 space and you'll see every available 1×1 design once in random order. If there's more than one design, a new cycle always starts with a different painting from the last one you placed.

Each player has a separate cycle for every width and height. Progress is saved with the world and shared across its dimensions.

Failed placements and items with a specific design leave the cycle alone. Disabling the option pauses the cycle. The mod reads the placeable painting tag, so data packs can add more designs.

Fabric and Quilt use the same world data. Storage formats vary across Minecraft releases and loaders. Back up your world before changing versions or loaders.

## License

Source available. All rights reserved. You may use the mod and view its source. Modpacks may include the original, unmodified mod by downloading it directly from an official distribution source. See [LICENSE](LICENSE) for the full terms.
