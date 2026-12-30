# Cavetale Resource Pack

Create a reproducible resource pack based on data provided by Mytems
and Core.  Some special propreties may be hardcoded.

## Pocket Mobs

Pocket Mobs use the vanilla model of their spawn egg, which is the
material in the Mytems enum.

## Bow Pulling

Bow pulling animations are generated if the files are present:
- `<name>.png`
- `<name>_pulling_N.png`
Each named after the number of ticks.

## Shield blocking

Shield blocking is automatically generated.

## Compass directions are generated based on the existing files:
- `<name>.png`
- `<name>_NNN.png`
Where NNN is a 3-digit number of the current compass angle, from 0 to
360.

## Fonts and sprites

- `minecraft:default` has the essential glyphs, for text without a
  font: language files, and names in the global tab list.
- `cavetale:glyphs` has the glyphs which cannot be a sprite, such as
  GUI backgrounds, wide icons, paintings and spaces.
- `cavetale:default` is the legacy font.  Its old glyphs are frozen in
  `src/legacy/default.json` because they may be on signs.  They no
  longer depend on Core and Mytems.  The build fails if one of their
  textures is missing.  Delete the file to drop the font once nothing
  uses it.
- Sprites in the `minecraft:items` atlas have readable names, even with
  obfuscation: `mytems:glyph/<id>` for Mytems and
  `cavetale:glyph/<name>` for DefaultFont.

## Animations

Font glyphs of animated textures chat will generally use the topmost
frame.  Exceptions will be hardcoded here.

The distinguishing legacy file name `item_name_animated.png` is no
longer required.

Where the mcmeta file is absent in the source resourcepack for an
animated Mytems texture, it will be synthesized provided the Mytems
enum provides an Animation instance.

## Equipment overlays

Put each overlay PNG under `src/resourcepack/assets/mytems/textures/equipment`.
Use the same basename across any layers that belong to one equipment asset.

- `humanoid/name.png` for helmets, chestplates, and boots
- `humanoid_leggings/name.png` for leggings
- `humanoid_wings/name.png` for wings

The builder creates `assets/mytems/equipment/name.json` from the layers
present. Mytems can assign `mytems:name` as the equippable asset ID in
either build mode. The packaged PNGs live under
`assets/mytems/textures/entity/equipment` in the `humanoid`,
`humanoid_leggings`, and `wings` folders.

## Tooltip styles

Put tooltip sprites under
`src/resourcepack/assets/mytems/textures/gui/sprites/tooltip`. The
`tooltip_style` item component `mytems:name` uses these files:

- `name_background.png`
- `name_frame.png`

Each has a `.png.mcmeta` with its nine-slice scaling. File names are
kept in either build mode because the client derives them from the
component.

## New Minecraft version

The regular build does not need any vanilla files. Once per version:

1. Start the version in the Minecraft launcher, so that its client is in
   `~/.minecraft/versions`.
2. Update and install `cavetale-pom-base`.
3. Run `./vanillaupdate VERSION`, for example `./vanillaupdate 26.4.1`.
4. Review and commit the changes in Core and `pack.mcmeta`.
5. Install Core, then build this pack.

The script adds new items, effects, and paintings to the font enums in
`../Core` and sets the pack format. It also checks that every vanilla
texture used by the fonts still exists. If one is missing, it lists the
problems and writes nothing.
