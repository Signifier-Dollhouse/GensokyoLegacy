# Xaero's Minimap entity icons

Xaero's Minimap reads entity icons from a resource pack, so this integration has no Java and no
dependency: the files live under `src/main/resources/assets/xaerominimap/` and are inert unless the
minimap is installed.

```
assets/xaerominimap/entity/icon/
├─ definition/gensokyolegacy/<entity>.json
└─ sprite/gensokyolegacy/<entity>.png
```

A definition names the mod and entity ids (`hakurei_reimu.json` is `gensokyolegacy:hakurei_reimu`).
Each one uses the only entry it needs:

```json
{
  "variants": {
    "default": "outlined_sprite:gensokyolegacy/hakurei_reimu.png"
  }
}
```

`outlined_sprite` draws the image with Xaero's standard outline; the path is relative to
`.../icon/sprite/`. The sprite is a 64x64 canvas with the 16x16 character portrait scaled 2x with
nearest-neighbour and centred, so the icon keeps the portrait's pixel art and still matches the size
of other modded entity icons. Characters that do not have an entity yet keep their sprite (Sanae,
Kogasa) but have no definition until their entity id exists.
