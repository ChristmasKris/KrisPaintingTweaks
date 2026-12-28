# <img src="common/src/main/resources/assets/krispaintingtweaks/icon.png" width="42" height="42" align="middle" alt=""> Kris's painting tweaks

Minecraft Java Edition 1.16.2 through 1.16.5, 1.17.1 and 1.18 through 26.4.1 | Fabric, Quilt, Forge and NeoForge | Kristian Benko

Light blends smoothly across large paintings and map walls. When you place paintings of the same size, you'll see every design before one repeats.

## Smooth painting lighting

Look beneath the hand. The lantern's light fades across the canvas without dividing it into squares. The artwork stays sharp.

| Vanilla lighting | Smooth painting lighting |
| --- | --- |
| ![Square patches of light are visible across the bottom of the painting](docs/lighting-before.png) | ![Light fades smoothly across the same painting beside the same lantern](docs/lighting-after.png) |

## Smooth map lighting

Light fades across the water on this wall of 16 maps. Hang maps side by side in regular item frames and their edges blend, even when rotated. Maps in your hand, isolated maps and glow item frames keep their usual lighting.

| Vanilla lighting | Smooth map lighting |
| --- | --- |
| ![Square patches of light divide the water and forest on a wall of 16 Minecraft maps](docs/maps-before.png) | ![Lantern light fades smoothly across the same water and forest](docs/maps-after.png) |

Keep **Smooth Lighting** enabled in Minecraft's video settings for both effects.

[![Compatible with Minecraft Painting Manager](docs/mpm-autumn.png)](https://www.minecraftpaintingmanager.com/)

**Compatible with [Minecraft Painting Manager](https://www.minecraftpaintingmanager.com/).** Custom sizes work with smooth lighting, placement previews, cycling and saved designs. You can see the art in your inventory and tooltips, including paintings that load their textures on demand. A 5×2 design and a 2×5 design have separate cycles. For a client-only export, install the matching data pack on your server so players can place the paintings.

## Find the painting you want

Hang a painting, break it and place it again. In a 1×1 space, you'll see all the available 1×1 designs in random order. A new cycle starts with a different design whenever possible.

Your progress is saved with the world, separately for each painting size. Friends can decorate the same wall without advancing your cycle. Failed placements and items with a fixed design leave your cycle untouched.

## Cycling, artwork and protection

These features start **off**. Turn on just the ones you want.

### Change paintings with a brush

Enable **Cycle with a brush**, hold a brush in your main hand and press Use on a painting. Each click changes the design while keeping the size. This works independently of Sneak cycling.

You can choose a different item, add particles or use one point of durability per successful change outside Creative mode. Before Minecraft 1.20, the setting is called **Cycle with a tool** and defaults to a feather.

### See the artwork before placing it

Open **Artwork** and enable **Painting icons**, **Preview on hover** or both. Try it with an item dropped by **Keep design when breaking**. A painting without a selected design keeps its usual icon.

- Choose separate icon and tooltip resolutions. **Auto** follows the GUI scale. Fixed options are 16, 32, 64 and 128 pixels.
- Include the hotbar and containers, keep the original proportions or add a frame around each icon.
- Adjust the tooltip size and choose whether to show the title, artist, dimensions, ID or source. You can also require Shift or a custom key to show the preview.

### Protect against accidental clicks

In **Protection**, choose a separate rule for breaking paintings, removing maps and rotating maps. You can require a double click, sneaking, an empty main hand, a specific item or a held key.

Double click starts with a 1.5 second window. Holding the button counts once. Changing the design or swapping the map clears the confirmation. You can adjust the time, list allowed items, choose game modes and turn hints or sounds on and off.

Protection applies to your own clicks. Other players and damage to the supporting wall can still dislodge artwork.

## Placement and F3 options

Enable these individually in settings.

| Option | How to use it |
| --- | --- |
| Preview painting placement | Hold a painting and aim at a wall. Green shows what fits. Red marks a blocked spot. |
| Cycle paintings in place | With an empty main hand, hold Sneak and press Use on a painting to change its design. |
| Keep design when breaking | In Survival, hold Sneak and break the painting directly. The dropped item keeps its design. |
| Repeat last painting | Hold Sneak while placing a normal painting to reuse your last design of that size. |
| Show painting dimensions | Open F3 and aim at a painting to see its width and height in blocks. |
| Show framed map info | Open F3 and aim at a map to see its ID and rotation, plus scale, coverage and lock status when available. |

### Customize the placement preview

In **Preview**, choose **3D** to see the painting's thickness or **Wall surface** for a flat preview. Multiple outlines mean several shapes fit the same area.

Set **Fill opacity** to **0%** for an outline only. You can also change the line width, pick separate colors for valid and blocked placements, and move, resize or hide the size label.

### Choose what appears in F3

In **F3 info**, turn on the painting ID, dimensions or both. The painting in the lighting comparison is `pointer` and measures 4×4 blocks. Framed maps have four separate switches for **Map ID**, **Rotation**, **Scale and coverage** and **Locked status**.

If the lines are missing on Minecraft 26.3, check that **Targeted Entity** is visible in F3. Servers with reduced debug information hide these details.

[See placement comparisons and F3 close-ups in the Modrinth gallery](https://modrinth.com/mod/kris-painting-tweaks/gallery)

## Compatibility

I tested these combinations with 1.3.0. The mods and shader pack below are optional.

| Works with | What I tested |
| --- | --- |
| [Sodium](https://modrinth.com/mod/sodium), [Iris](https://modrinth.com/mod/iris) and [More Culling](https://modrinth.com/mod/moreculling) | All three together on Fabric 26.3, with shaders off and on. I used Sodium 0.9.4, Iris 1.12.3 and More Culling 1.9.2. |
| [Complementary Reimagined](https://modrinth.com/shader/complementary-reimagined) | Painting and map lighting with r5.10.1 enabled through Iris on Fabric 26.3. Other shader packs can change how lighting looks. |
| [EMI](https://modrinth.com/mod/emi) | Inventory icons and tooltips with EMI 1.1.24 on Fabric 1.20.1. If EMI already shows the same source at the end of the tooltip, it appears only once. |
| [Roughly Enough Items (REI)](https://modrinth.com/mod/rei) | Inventory, container and tooltip previews with REI 26.3.825, Architectury 22.1.9 and Fabric API 0.170.0 on Fabric 26.3. |
| Vanilla and modded players together | A Fabric host, a Quilt client and a vanilla client on 26.4.1. Painting cycles stayed separate after reconnecting and restarting the host. |

**Upgrading from 1.2.0** keeps your settings and saved painting cycles. See the Fabric API note under Installation when moving a world from 26.3 to 26.4 or later. Players using 1.2.0 and 1.3.0 together can still use the actions both versions support. A 1.3.0 host can enable brush cycling for vanilla players. If you have the mod installed, update your client to 1.3.0 too.

## Performance

Paintings stay as regular Minecraft entities, with their original textures. Smooth lighting does less work on paintings one block wide or tall. Inventory previews load in the background and share a size-limited cache. Lowering the preview resolution leaves the artwork on the wall unchanged.

## Installation

[Download the JAR from Modrinth](https://modrinth.com/mod/kris-painting-tweaks/versions) for your exact Minecraft Java release and loader. Place it in your instance's `mods` folder. The number after `+` is the Minecraft version.

**1.3.1** adds support for older Minecraft versions and fixes the Mods screen on the releases below. For all other supported combinations, use **1.3.0**.

| Loader | Minecraft versions with 1.3.1 | Required library |
| --- | --- | --- |
| Fabric or Quilt | 1.16.2 through 1.16.5 | [Fabric API 0.42.0+1.16](https://modrinth.com/mod/fabric-api/version/IQ3UGSc2) |
| Forge | 1.16.5, 1.17.1 and 1.18 through 1.19.2 | None |
| NeoForge | 1.20.2 and 1.20.3 | None |

Fabric and Quilt share a file, for example `KrisPaintingTweaks-Fabric-Quilt-1.3.1+1.16.4.jar`. Fabric and Quilt need [Fabric API](https://modrinth.com/mod/fabric-api) through Minecraft 26.3. Forge also supports 1.19.3 and 1.19.4 on 1.3.0. NeoForge support starts at 1.20.1. Some Minecraft versions only have beta NeoForge builds.

On **26.4 and 26.4.1**, the shared JAR is labeled `Fabric`. Fabric API is optional for new worlds. To import your 26.3 painting history, install the matching Fabric API on the host before first opening the upgraded world. Use Fabric if Quilt lacks the release or cannot load that API.

### Minecraft 1.16.2 through 1.16.5

**Fabric and Quilt** require Java 17 or newer for this mod. I used Fabric Loader 0.20.1 or Quilt Loader 0.30.2 with [Fabric API 0.42.0+1.16](https://modrinth.com/mod/fabric-api/version/IQ3UGSc2). Modrinth lists that file under 1.16.5, but it also works on 1.16.2 through 1.16.4. The older files suggested for 1.16.2 and 1.16.3 lack the networking features the mod needs.

For the optional in-game settings screen, I tested these versions together.

| Minecraft | Mod Menu | Cloth Config for Fabric |
| --- | --- | --- |
| 1.16.2 and 1.16.3 | [1.15.0](https://modrinth.com/mod/modmenu/version/DgzrfgAZ) | [4.15.82](https://modrinth.com/mod/cloth-config/version/szXeTOs6) |
| 1.16.4 | [1.15.0](https://modrinth.com/mod/modmenu/version/DgzrfgAZ) | [4.17.101](https://modrinth.com/mod/cloth-config/version/xMTUxQCV) |
| 1.16.5 | [1.16.23](https://modrinth.com/mod/modmenu/version/aShj7736) | [4.17.101](https://modrinth.com/mod/cloth-config/version/xMTUxQCV) |

Modrinth lists Mod Menu 1.15.0 under 1.16.4 and 1.16.5. It requires Fabric API 0.30.0 or newer. On 1.16.4, Fabric API 0.29.3 also works if you skip Mod Menu.

**Forge 1.16.5** runs on Java 8. I tested Forge 36.2.34 and 36.2.42. Install [Cloth Config 4.17.101 for Forge](https://modrinth.com/mod/cloth-config/version/i0ExoqTD) if you want to change settings from the Mods screen. A dedicated Forge server only needs the painting mod.

## Singleplayer and multiplayer

- **Singleplayer** requires one installation for all features.
- **LAN hosts and dedicated servers** control non-repeating placement, cycling in place, keeping designs and repeating paintings. Enable each optional action on the host and on modded clients. For brush cycling, set the same item ID on both sides. Vanilla players can use the default Sneak controls and the host's cycling tool when enabled.
- **Clients** control lighting, placement previews, F3 details, artwork previews and click protection. These also work on unmodded servers.

## Settings and controls

Both lighting options and non-repeating placement start **on**. Other features start **off**.

For in-game settings, install [Cloth Config](https://modrinth.com/mod/cloth-config). Fabric and Quilt also need [Mod Menu](https://modrinth.com/mod/modmenu). Forge and NeoForge have a built-in Mods screen. On NeoForge 1.20.1, use the Forge build of Cloth Config.

On **NeoForge 1.20.3**, use [Cloth Config 13.0.114](https://modrinth.com/mod/cloth-config/version/KBfIrjbA) or [13.0.112](https://modrinth.com/mod/cloth-config/version/srGqKdky). Both work on 1.20.3 even though the download titles say 1.20.4. NeoForge 1.20.3 rejects Cloth Config 13.0.121 and 13.0.138.

Open **Mods > Kris's painting tweaks > Configure**. Under **Controls**, assign keys or mouse buttons to the actions and previews. Choose **Hold + click** or **One press** for painting actions, and **Hold** or **Toggle** for the placement preview and F3 details. You can also bind **Show painting preview** and **Allow protected action**.

![Lighting and painting options in the mod settings screen](docs/settings.png)

You can also edit `config/krispaintingtweaks.json` while the game or server is closed. Key bindings are in Minecraft's Controls menu.

### Configuration keys

| Feature | JSON setting | Default |
| --- | --- | --- |
| Smooth painting lighting | `smoothLighting` | On |
| Smooth map lighting | `smoothMapLighting` | On |
| Non-repeating placement | `nonRepeatingPlacement` | On |
| Cycle with a brush or tool | `brushCycling` | Off |
| Painting icons | `inventoryArt` | Off |
| Preview on hover | `tooltipArt` | Off |
| Protect paintings | `paintingProtection` | 0 (Off) |
| Protect map removal | `mapRemovalProtection` | 0 (Off) |
| Protect map rotation | `mapRotationProtection` | 0 (Off) |
| Cycle in place | `cyclePaintings` | Off |
| Keep design when breaking | `preservePainting` | Off |
| Repeat last painting | `repeatPainting` | Off |
| Placement preview | `placementPreview` | Off |
| Painting ID in F3 | `showPaintingId` | Off |
| Painting dimensions in F3 | `showPaintingDimensions` | Off |
| Framed map details in F3 | `showFramedMapInfo` | Off |

Fabric and Quilt use the same world data. Storage formats vary across Minecraft releases and loaders. Back up your world before changing versions or loaders.

## License

Source available. All rights reserved. You may use the mod and view its source. Modpacks may include the original, unmodified mod by downloading it directly from an official distribution source. See [LICENSE](LICENSE) for the full terms.
