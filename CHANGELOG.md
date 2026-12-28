# Kris's painting tweaks

## 1.3.1

**Added support for Minecraft 1.16.2 through 1.16.4 on Fabric and Quilt, and 1.16.5 on Forge.**

- **Fabric and Quilt 1.16.2 through 1.16.5.** Use Java 17 or newer and [Fabric API 0.42.0+1.16](https://modrinth.com/mod/fabric-api/version/IQ3UGSc2). Modrinth lists this file under 1.16.5, but it works on all four versions. On 1.16.5, the settings screen now opens from Mod Menu when Cloth Config is installed.
- **Forge 1.16.5.** Runs on Java 8. I tested Forge 36.2.34 and 36.2.42. Cloth Config 4.17.101 for Forge adds the optional settings screen.
- **Forge 1.17.1 and 1.18 through 1.19.2, plus NeoForge 1.20.2 and 1.20.3.** Fixed a crash when selecting Kris's painting tweaks in the Mods screen. The castle icon now loads correctly.

Other Minecraft and loader combinations stay on 1.3.0.

## 1.3.0

**Change the design with a brush, see your paintings in the inventory and protect your favorite artwork.** All new features start off. Enable the ones you want in the mod settings.

- **Cycle with a brush.** Press Use on a painting with a brush in your main hand to change its design without changing its size. Choose another item, add particles or use durability. Before Minecraft 1.20, the default tool is a feather.
- **See the artwork.** Give paintings with a saved design their own icons in your inventory, hotbar and containers. You can also preview the artwork on hover or while holding a key. Adjust the icon and tooltip resolutions separately, change the preview size and choose which details appear. If another mod already shows the same source at the end of the tooltip, the preview keeps that line just once.
- **Prevent accidental clicks.** Choose separate rules for breaking paintings, removing maps and rotating maps. Require a double click, sneaking, an empty hand, a specific item or a held key. You can adjust the confirmation time, hints, sounds and game modes.
- **Rendering.** Narrow paintings need fewer lighting samples. Inventory previews load in the background with a limited cache. In-world paintings keep their original textures and rendering.
- **Older versions.** Added Fabric and Quilt builds for 1.16.5, 1.17.1 and 1.18 through 1.19.4, plus Forge builds for 1.17.1 and 1.18 through 1.19.4. Minecraft 1.16.5 requires Java 17 or newer for this mod.

In multiplayer, the host controls tool cycling. Use the same tool ID on the host and modded clients. Artwork previews and protection apply on your own client.

## 1.2.0

**Preview a painting before you place it.** Green shows where it fits and red marks blocked spots. Choose a 3D preview or a flat outline on the wall. Adjust colors, fill, line width and the size label.

- Cycle a painting in place with Sneak and Use while your main hand is empty.
- Sneak while breaking a painting in Survival to keep its design on the dropped item.
- Sneak while placing a regular painting to repeat your last design of that size.
- Show painting dimensions and framed map details in F3. Choose which map fields appear.

All six new options start off and support custom controls. This release also fixes loading saved painting cycles on Fabric and Quilt for Minecraft 26.4 and 26.4.1.

## 1.1.1

Updated the mod icon to the pixel art castle with a red flag. Gameplay and settings are unchanged from 1.1.0.

## 1.1.0

**Smooth lighting for map walls.** Light now blends across neighboring maps in regular item frames, even when you rotate a map.

- Smooth map lighting starts on and has its own setting, separate from painting lighting. Keep Smooth Lighting enabled in Minecraft's video settings.
- Held maps, isolated maps and maps in glow item frames keep their usual lighting.
- Fixed the painting ID shown in F3 on Minecraft 1.20 through 1.20.2.

## 1.0.0

**First release of Kris's painting tweaks.**

- Smooth out the squares of light and shadow on large paintings while keeping the artwork sharp.
- See every available design of a given size before one repeats. Your progress is saved with the world, separately for each player and painting size.
- Enable painting IDs in F3 to identify the design you're looking at.

Smooth painting lighting and non-repeating placement start on. Painting IDs start off. In multiplayer, the host controls placement and each player controls their own lighting and F3 settings.
