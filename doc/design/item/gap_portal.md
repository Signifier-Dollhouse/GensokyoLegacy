# The Gap Portal

The portal block (`gap_portal`) is a billboarded 1×2 plane that always turns to face the player
(`GapPortalRenderer`). Its rim is artwork; its opening is a shader. The same field, without the
rim, fills the gap dimension's sky.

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

## 2. Two shaders, one field

| shader | fragment | coordinate | drawn where |
|---|---|---|---|
| `gap_portal` | `core/gap_portal.fsh` | screen space, from `texProj0` | the portal's opening |
| `gap_field` | `core/gap_field.fsh` | the view direction, on a cube face | the gap dimension's sky |

Both use `core/gap_field.vsh` and `include/gap_field.glsl`, so the sprite, the layers, the
animation and the colour lift have one implementation.

`gapField(vec2 p, float seed)` knows nothing about projection, mask or dimension: the caller hands
it an **isotropic 2D coordinate**, meaning equal steps along `p.x` and `p.y` are equally long on
screen. That is what keeps a gap sprite upright instead of sheared, and it is the only contract
between the phases:

- **phase 2, portal mask** (`gap_portal.fsh`) — the field coordinate is the projected position
  (`texProj0` = `projection_from_position(gl_Position)`, the vanilla end portal trick), divided by
  the aspect `ProjMat[1][1] / ProjMat[0][0]` so the units are square. The rim's hole is an ellipse
  fitted to the artwork (`0.20 × 0.30` UV radius about `(0.49, 0.50)`), feathered outwards; `UV0`
  carries the quad's own UV for it. Nothing is drawn outside the ellipse, so no particle spills
  over the frame.
- **phase 1, sky** (`gap_field.fsh`) — no `texProj0`: the coordinate is the direction the eye looks
  at. It is folded onto one of the six faces of a cube, and each face is given its own patch of the
  grid (`hash11(face)` added to the coordinate), so two faces never share a cell.

### Why screen space for the portal

The old panel-space version addressed the field by the quad's UV, so walking past the portal slid
the particles with it: it read as a picture on a board, not as a space behind the board. Addressing
the field by *where a pixel lands on screen* makes the quad a window — move the character, and the
field stays put at an unreachable distance, exactly like `rendertype_end_portal`. The quad's shape
still decides *where* the field is visible (the mask) and *when* it is drawn, but not what it shows.

### Why a cube face for the sky

The sky has to rotate with the camera, so its coordinate must come from the view direction, and a
direction has to be flattened onto a plane. Two folds were tried, both in the offscreen harness:

- **Octahedral (`octEncode`)** — one square for the whole sphere, seam-free by construction, but its
  six ±axis directions are singular (infinite stretch), and the four triangles meeting at the
  square's corner fold back on themselves. Rotating the fold so the forward view lands on a face
  centre puts every singular axis 54.7° away — the best any fixed fold can do — yet the fold lines
  still run through the middle of a 70° view and swirl the grid visibly. Rejected.
- **Cube face (chosen)** — pick the dominant axis, divide the other two by it. There is no pole at
  all, the centre of a face has zero distortion and the rim stretches by the cosine towards its
  edge. The cost is that the cell layout jumps at a face edge; with a sparse field of soft sprites
  that reads as the field being random, not as a seam.

`OCT_FRAME` and the octahedral code were removed with the rejection; only the cube mapping remains.

## 3. The field

`GapLayers` layers (`JSON` default 8), each a grid of cells:

- **Layer scale** — the layer index walks the golden ratio, giving a cell size and an opacity per
  layer (`mix(0.060, 0.350, r1 * r1)` and `mix(0.90, 0.35, r1)`), so the layers read as distances.
- **Grid** — each layer turns its coordinate by its own angle and drifts it with `GameTime`, so no
  two layers line up and no gap stays put.
- **Per gap** — a hashed size, a tilt of ±34° and a phase; the gap is jittered inside its cell so
  the grid does not read as a grid.
- **Animation** — the particle's 12-step open/close is a triangle wave over its four frames, with
  the two neighbouring frames crossfaded. The particle cycle is 12 frames × 2 ticks = 24 ticks,
  which is 1000 cycles per in-game day; `GameTime` is the day fraction, so
  `fract(GameTime * 1000.0 + phase)` loops seamlessly and every gap breathes with its own phase.
- **Colour** — the particle body is the same navy as the backdrop, so it would disappear against
  it. Each sample is lifted: `GAP_GLOW * 0.45 + sprite.rgb`. The additive sum then gives a violet
  field with the red bows and white eye highlights of the art on top.

## 4. Render types

`GapPortalShaders.PORTAL` — no culling, additive, colour-only write, `MultiTextureStateShard` over
the four frames (`blur = true, mipmap = false`: `TextureManager.getTexture` loads mip 0 only).

`GapPortalShaders.SKY` — the same textures, opaque, no depth test, colour-only write, no culling;
it is drawn over the vanilla end sky of the dimension rather than blended into it (that sky texture
is bright, mean rgb ≈ `0.45/0.34/0.61`).

Both shader instances are nullable until the first shader load and replaced on every resource
reload; `GLClient.registerShaders` registers both and hands them to `setPortal` / `setSky`.

## 5. Open items

- **The sky pass is not drawn yet.** `GLClientEventHandlers.renderStageEvent` has to draw a
  fullscreen NDC quad (identity `PoseStack`, `UV0` 0..1, `Color.r` the seed) with
  `GapPortalShaders.SKY` at `Stage.AFTER_SKY` when `level.dimension() == GLDimensionGen.GAP`.
  Two details:
  - The vertex shader's `SkyPass = 1` branch uses `Position.xy` as clip space, so the quad is built
    in NDC and the model matrix is irrelevant to it.
  - `viewDir` still needs the camera rotation, and at `AFTER_SKY` `RenderSystem`'s model view matrix
    is **not** it (`LevelRenderer` only multiplies the frustum matrix into it later, before
    entities). The pass must push `event.getModelViewMatrix()` — the camera rotation — onto
    `RenderSystem.getModelViewStack()`, apply it, draw, and pop. `BufferUploader.drawWithShader`
    reads that matrix for `ModelViewMat`.
- **Density.** In the harness the field at sky scale is a wall of sprites: every cell of every
  layer always holds one. The portal hides this behind its small hole; the sky does not. The plan is
  a per-cell presence hash in `gapField` (`if (hash > presence) continue;`, presence falling with
  the layer) plus a slightly coarser cell range, so the void shows between the gaps. This changes
  the portal too, and it should look better there as well.
- **Sprite size vs mipmaps.** The frames are 16×32 at mip 0, so a sprite minified below ~30 px
  speckles instead of softening. Keep the smallest visible cell large enough (or accept the
  aliasing) — part of the same tuning as the density.
- **Tuning surface** — the harness renders the real shaders offscreen; use it instead of launching
  the game for constant changes. It lives at `.../opencode/tex/fieldsim.py` +
  `render_field.py` (venv `.../opencode/glenv`), inlines `#moj_import` (including vanilla's
  `projection.glsl` out of the client-extra jar), binds the four frames to `Sampler0..3`, and
  composes the portal over the back and rim art at several distances and the sky at several camera
  angles. It must set `GapLayers` explicitly — moderngl defaults int uniforms to 0.
