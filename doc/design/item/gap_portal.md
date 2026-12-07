# The Gap Portal

The portal block (`gap_portal`) is a billboarded 1×2 plane that always turns to face the player
(`GapPortalRenderer`). Its rim is artwork; its opening is a shader.

## 1. What is drawn

| layer | texture | notes |
|---|---|---|
| dark back | `textures/block/utensil/gap_portal_back.png` | filled oval silhouette. Emitted twice at `z = -0.01`, once per winding, so the interior is dark from both faces instead of showing the world through the opening |
| surface | none | `gap_portal` shader, quad at `z = 0`, 1 block wide, 2 tall |
| rim | `textures/block/utensil/gap_portal.png` | oval frame with a transparent hole, at `z = +0.01`, front face only |

A **pending** portal (placed, but the other end is not bound yet) draws only the dark back, which
reads as a closed gap. The surface is added once the mapping is complete.

Draw order matters: the back is requested first so its depth is written behind the surface. The
surface layer uses `COLOR_WRITE` (no depth write) because its quad also covers the rim's corners,
which are transparent and must not occlude the world. It is additive (`LIGHTNING_TRANSPARENCY`), so
overlapping particles brighten rather than hide each other.

## 2. The shader

`assets/gensokyolegacy/shaders/core/gap_portal.{json,vsh,fsh}`. Registered from
`GLClient.registerShaders` with `DefaultVertexFormat.POSITION_TEX_COLOR`.

Vanilla's `rendertype_end_portal` layers a tiled 16×16 noise texture 15 times, each layer scaled,
rotated and scrolled by `GameTime`, and sums the results. This shader keeps that structure but
samples the four **gap particle frames** instead of a noise texture, and works in the panel's own
UV space instead of screen projection, so each particle keeps its 1:2 sprite aspect and can be
clipped to the rim.

- **Samplers** — `Sampler0..3` are the four textures of `particles/gap.json`
  (`textures/particle/gap_0N.png`), bound by the layer's `MultiTextureStateShard`, in that order.
  `GapPortalShaders.FRAMES` is the single list of them.
- **Layers** — `GapLayers` (JSON default 24) layers, one per cell of a jittered 4×6 grid, so every
  part of the oval holds a gap instead of the golden-ratio scatter clumping in the middle. Each cell
  jitters its gap from the layer index plus a per-portal `seed` (the vertex `Color.r`, from the block
  position), drifts slowly, and wobbles its rotation by ±20°. The grid keeps its shape for any
  `GapLayers`. Every fifth layer is a wide, dim backdrop (`haze`) that keeps the oval filled; the
  rest are the floating gaps.
- **Animation** — the particle's 12-step open/close is a triangle wave over its four frames, with
  the two neighbouring frames crossfaded. The particle cycle is 12 frames × 2 ticks = 24 ticks,
  which is 1000 cycles per in-game day; `GameTime` is the day fraction, so
  `fract(GameTime * 1000.0 + phase)` loops seamlessly and every layer breathes with its own phase
  offset.
- **Mask** — an ellipse fitted to the rim's hole (`0.20 × 0.30` UV radius about `(0.49, 0.50)`),
  feathered outwards. Nothing is drawn outside it, so the particles never spill over the frame.
- **Colour** — the particle body is the same navy as the backdrop, so it would disappear against
  it. Each sample is lifted: `GAP_GLOW * 0.45 + sprite.rgb`. The additive sum then gives a violet
  field with the red bows and white eye highlights of the art on top.

`GapPortalShaders.PORTAL` is the layer: no culling, additive, colour-only write. The shader instance
is nullable until the first shader load and replaced on every resource reload.
