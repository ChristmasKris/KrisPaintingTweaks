# <img src="common/src/main/resources/assets/krispaintingtweaks/icon.png" width="42" height="42" align="middle" alt=""> Kris's painting tweaks

Minecraft Java Edition 1.20 through 26.4.1 | Fabric, Quilt and NeoForge | Kristian Benko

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

**Kris's painting tweaks** is fully compatible with placeable paintings from [Minecraft Painting Manager](https://www.minecraftpaintingmanager.com). Custom sizes work with the preview and placement cycle. For example, 5×2 and 2×5 designs have separate cycles. On a dedicated server, client-only exports need a matching data pack to register those paintings as placeable.

## Find the painting you want

Hang a painting, break it and place it again. In a 1×1 space, you'll see all the available 1×1 designs in random order. A new cycle starts with a different design whenever possible.

Your progress is saved with the world, separately for each painting size. Friends can decorate the same wall without advancing your cycle. Failed placements and items with a fixed design leave your cycle untouched.

## New in 1.2.0

All six options start **off**. Enable them individually in settings.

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

During 1.2.0 development, I tested **Sodium**, **Iris** and **More Culling** together on several Minecraft versions.

**Shader packs** can change how lighting looks. I tested Iris with shaders turned off, so compatibility with individual packs is unverified.

## Installation

[Download the JAR from Modrinth](https://modrinth.com/mod/kris-painting-tweaks/versions) for your exact Minecraft Java release and loader. Place it in your instance's `mods` folder. The number after `+` is the Minecraft version.

| Loader | File | Required library |
| --- | --- | --- |
| Fabric or Quilt | `KrisPaintingTweaks-Fabric-Quilt-1.2.0+<mc>.jar` | [Fabric API](https://modrinth.com/mod/fabric-api) through 26.3 |
| NeoForge | `KrisPaintingTweaks-NeoForge-1.2.0+<mc>.jar` | None |

NeoForge support starts at 1.20.1. Some Minecraft versions only have beta NeoForge builds.

On **26.4 and 26.4.1**, the shared JAR is labeled `Fabric`. Fabric API is optional for new worlds. To import your 26.3 painting history, install the matching Fabric API on the host before first opening the upgraded world. Use Fabric if Quilt lacks the release or cannot load that API.

## Singleplayer and multiplayer

- **Singleplayer** requires one installation for all features.
- **LAN hosts and dedicated servers** control non-repeating placement, cycling in place, keeping designs and repeating paintings. Enable each optional action on the host and on modded clients. Vanilla players can use the default Sneak controls on a host that enables those actions.
- **Clients** control lighting, placement previews and F3 details. These also work on unmodded servers.

## Settings and controls

Both lighting options and non-repeating placement start **on**. Painting IDs and the six new options start **off**.

For in-game settings, install [Cloth Config](https://modrinth.com/mod/cloth-config). Fabric and Quilt also need [Mod Menu](https://modrinth.com/mod/modmenu). NeoForge has a built-in Mods screen. On NeoForge 1.20.1, use the Forge build of Cloth Config.

On **NeoForge 1.20.3**, use [Cloth Config 13.0.114](https://modrinth.com/mod/cloth-config/version/KBfIrjbA) or [13.0.112](https://modrinth.com/mod/cloth-config/version/srGqKdky). Both work on 1.20.3 even though the download titles say 1.20.4. NeoForge 1.20.3 rejects Cloth Config 13.0.121 and 13.0.138.

Open **Mods > Kris's painting tweaks > Configure**. Under **Controls**, assign keys or mouse buttons to the six options. Choose **Hold + click** or **One press** for painting actions, and **Hold** or **Toggle** for visuals.

![Lighting and painting options in the mod settings screen](docs/settings.png)

You can also edit `config/krispaintingtweaks.json` while the game or server is closed. Key bindings are in Minecraft's Controls menu.

### Configuration keys

| Feature | JSON setting | Default |
| --- | --- | --- |
| Smooth painting lighting | `smoothLighting` | On |
| Smooth map lighting | `smoothMapLighting` | On |
| Non-repeating placement | `nonRepeatingPlacement` | On |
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
