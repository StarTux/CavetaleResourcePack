# Cavetale Resource Pack

Create a reproducible resource pack based on data provided by Mytems
and Core.  Some special propreties may be hardcoded.

## Pocket Mobs

Pocket Mobs and their colors are hardcoded in the Mytems class
`PocketMobType`.  The PocketMob plugin has the utility to generate
said enum with color codes.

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

## Build Default Font

TODO write me a procedure so I don't forget each time a new version is
released.
