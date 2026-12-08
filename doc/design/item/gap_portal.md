# The Gap Portal

The portal block (`gap_portal`) is a billboarded 1×2 plane that always turns to face the player
(`GapPortalRenderer`). Its rim is artwork; its opening is a shader. The same field, without the
rim, fills the gap dimension's sky.

## 1. What is drawn

| layer | texture | notes |
|---|---|---|
| dark back | `textures/block/utensil/gap_portal_back.png` | filled oval silhouette. Emitted twice at `z = -0.01`, once per winding, so the interior is dark from both faces instead of showing the world through the opening |
| surface | none (shader); a screen-sized bake of it under a masked pack | `gap_portal` shader at `z = 0`; a shader pack that hides unknown shaders samples the per-frame bake instead |
| rim | `textures/block/utensil/gap_portal.png` | oval frame with a transparent hole, at `z = +0.01`, front face only |

A **pending** portal (placed, but the other end is not bound yet) draws only the dark back, which
reads as a closed gap. The surface is added once the mapping is complete.

The layers are requested back, surface, rim. Vanilla flushes that order, but a batching renderer
need not: Iris draws opaque entity render types in reverse first-use order, which puts the back
last. The surface therefore writes depth (`COLOR_DEPTH_WRITE`) instead of colour only
(`rendertype_end_portal`'s trick) — the back is at `z = -0.01`, behind the surface, so it cannot
paint over an eye whichever order the flush uses, while discarded pixels leave no depth and the
back still shows between the eyes. The rim at `z = +0.01` is in front either way, so it still
clips the opening edge. The surface does not blend (`NO_TRANSPARENCY`): empty pixels are
discarded, so every eye is opaque and overlaps replace instead of adding.

### Shader packs

Iris only lets its own shader programs draw while a pack is active; any other core shader has its
colour and depth writes masked unless the user turns on `allowUnknownShaders` (off by default). With
a pack, the renderer therefore draws the field through `entity_cutout_no_cull`, a render type the
pack replaces with its own `gbuffers_entities` program.

The field that render type samples is baked from the real shader once per frame (`GapFieldBaker`).
During the level pass the portal records that it was visible and draws the previous frame's bake at
each vertex's own clip-space position. On `RenderGuiEvent.Pre` — after Iris has finalised the level
and its mask is off — a full-screen quad runs `gap_bake`, which is `gap_portal.fsh` with the
fragment position fed from `gl_FragCoord.xy / ScreenSize.x` and one fixed seed (`0.25`), because
the bake is shared by every portal on screen. That handler lives in `IrisClientEvents`, which
`GLClient.clientSetup` registers only when Iris is loaded. Empty pixels are discarded, so the
texture's alpha is the eye silhouette and the cutout leaves the dark back visible between them.

The bake is still a window: the texture is addressed in screen space, one texel per window pixel,
so walking past the portal does not slide the field. The opening halves are split into 6×12 cells
before they are drawn, because the pack's entity program interpolates `UV0` perspective-correctly
across each triangle and a single quad would bow the screen mapping; the cells keep it near-affine.
The price is a one-frame lag (the field is baked after the frame that sampled it) and a screen-sized
target, neither visible because the field is anchored at infinity and moves slowly.
`IrisCompat.isShadowPass()` skips the portal in the shadow pass entirely: there the camera is the
sun, not the screen, and screen coordinates are meaningless.

Forcing the custom shader open under a pack is not safe in general. A pack owns where unknown
shaders write, and the mod cannot see that layout:

- **Deferred packs** (Bliss) use `colortex0`, Iris's default fallback target, for clouds and
  volumetrics rather than for the scene. The unknown shader's colour is then discarded while its
  depth write stays in the shared depth buffer, so every eye pixel becomes a hole through which
  the world behind is visible.
- **Downscaled packs** (Kappa) render the world at a fraction of the screen and remap clip space
  in their own vertex shaders. An unknown shader bypasses that remap, so the surface is drawn at
  the wrong scale and offset.

The pack's own entity program writes the bake into the right gbuffer and composites it, so the
downscale and the deferred layout are the pack's problem, not the mod's. A user who enables Iris's
own option (the hidden Ctrl+G toggle in its shader pack screen, or `allowUnknownShaders` in
`config/iris.properties`) accepts the risk and gets the real `gap_portal` shader again, with its
per-portal seed and no frame of lag; that option is global and is the only way to force it.

Before the first bake — and if `gap_bake` failed to load — the renderer samples the still
`gap_portal_field.png` by the quad's UV instead. It is a bootstrap image, not a second path: it
does not animate or stay screen-anchored, and it is only visible for the first frame of the first
portal. Re-bake it from `gap_portal.fsh` whenever the field changes (2.6-block view, seed 0.25,
`GameTime = 0`).

`GapSkyRenderer` always stands down under a pack: the dimension sky is drawn at `AFTER_SKY` into
the pack's default target, where its own sky has already won, and a full-sphere still would not
turn with the camera.

## 2. Three shaders, one field

| shader | fragment | coordinate | drawn where |
|---|---|---|---|
| `gap_portal` | `core/gap_portal.fsh` | screen space, from `texProj0` | the portal surface |
| `gap_bake` | `core/gap_bake.fsh` | screen space, from `gl_FragCoord` | the masked-pack bake |
| `gap_field` | `core/gap_field.fsh` | the view direction, on a shell of cells | the gap dimension's sky |

The portal and the sky use `core/gap_field.vsh`; the bake uses `core/gap_bake.vsh`, since its quad is
already in NDC. All three include `include/gap_field.glsl`, so the sprite, the layers, the
open/close and the colour lift have one implementation. `gap_bake` is the portal formula evaluated
over the whole window; the portal only sees it through the baked texture.

`gapField(vec2 p, float seed)` knows nothing about projection or dimension: the caller hands
it an **isotropic 2D coordinate**, meaning equal steps along `p.x` and `p.y` are equally long on
screen. That is what keeps a gap sprite upright instead of sheared, and it is the only contract
between the phases:

- **phase 2, portal window** (`gap_portal.fsh`) — the field coordinate is the projected position
  (`texProj0` = `projection_from_position(gl_Position)`, the vanilla end portal trick), divided by
  the aspect `ProjMat[1][1] / ProjMat[0][0]` so the units are square. No mask: the renderer emits
  the opening as the same two quads the old end-portal mesh hardcoded (apex `(0, 0)`, corners
  `(±6/16, 9/16)` and `(±6/16, 23/16)`, apex `(0, 2)`), so rasterisation cuts the field at the rim's
  inner edge and nothing spills over the frame.
- **phase 1, sky** (`gap_field.fsh`) — no `texProj0`: the coordinate is the direction the eye looks
  at, fed to `gapFieldDir`, which places one gap per cell of a 3D shell around the eye (§3).

### Why screen space for the portal

The old panel-space version addressed the field by the quad's UV, so walking past the portal slid
the particles with it: it read as a picture on a board, not as a space behind the board. Addressing
the field by *where a pixel lands on screen* makes the quad a window — move the character, and the
field stays put at an unreachable distance, exactly like `rendertype_end_portal`. The quad's shape
still decides *where* the field is visible (the hexagon) and *when* it is drawn, but not what it shows.

### Why a shell for the sky

The sky has to rotate with the camera, so its coordinate must come from the view direction, and a
direction has to be turned into sprites somehow. Three approaches were tried, all in the offscreen
harness:

- **Octahedral (`octEncode`)** — one square for the whole sphere, seam-free by construction, but its
  six ±axis directions are singular (infinite stretch), and the four triangles meeting at the
  square's corner fold back on themselves. Rotating the fold so the forward view lands on a face
  centre puts every singular axis 54.7° away — the best any fixed fold can do — yet the fold lines
  still run through the middle of a 70° view and swirl the grid visibly. Rejected.
- **Cube face** — pick the dominant axis, divide the other two by it, and give each face its own
  patch of the grid. No pole, and only the cosine stretch towards a face rim — but the layout jumps
  at a face edge. At yaw 45° the view runs exactly along the `+x`/`+z` edge and the harness shows a
  hard vertical line down the middle of the screen, with sprites cut on both sides. Rejected.
- **Shell of cells (chosen)** — `cell = floor(dir * scale)` on a 3D grid, one gap per cell on the
  cell's own centre direction, projected onto its tangent plane: the coordinate never jumps, because
  there is no face and no pole. The grid is a cube lattice cut by the sphere, and a lattice makes
  rows of present cells read as chains, so each gap is jittered inside its cell and the chains then
  read as random clumps. A sphere slice through a cell has an inscribed radius of
  `sqrt(0.25 - off^2)`, `off = scale - |cell + 0.5|`; the gap is shrunk to that radius and a cell with
  no room is left empty, so no gap reaches a cell face and gets cut by a hard straight edge. Each
  layer drifts by rotating the sampling direction about its own random axis (`rotateAxis`), which has
  no pole either.

`OCT_FRAME`, the octahedral code and `cubeFace` were removed with the rejections.

## 3. The field

`GapLayers` layers (`JSON` default 8); `GapDensity` (0.92 portal, 0.50 sky) decides how many of
their cells are painted:

- **Layer scale** — the layer index walks the golden ratio, giving a cell size and an opacity per
  layer, so the layers read as distances. The portal's cells are `mix(0.025, 0.150, r1 * r1)` with
  opacity `mix(0.30, 1.0, r1)`, so a large cell is brighter. The sky counts cells across the shell
  instead (`mix(4.5, 12.0, r1 * r1)`, sprites of about 2°–9°) and dims the finest layers with
  `mix(1.0, 0.30, r1)`; there the sprite's angular size is `size / scale` wherever its cell lies.
- **Grid** — each layer turns its own grid (portal) or rotates the sampling direction about its own
  axis (sky), and drifts it with `GameTime`, so no two layers line up and no gap stays put.
- **Per gap** — a hashed presence, size, tilt of ±34° and phase; the jitter only uses the room the
  sprite leaves inside its cell, so the grid does not read as a grid and no gap is cut by a
  neighbour. Presence is `fract(h1 * 7.31 + h2 * 3.17)` against
  `GapDensity * mix(0.6, 1.0, r1)`, so most cells stay empty and the void shows between them. A
  smaller sprite is also dimmed (`mix(0.35, 1.0, sizeT)`), so the dense small ones stay in the
  background.
- **Open/close** — one horizontal atlas (`textures/particle/gap_eye.png`) holding five frames: frame
  0 is closed and frame 4 fully open. Its 17 px frames fill a 128x32 strip, and the two slots after
  the open frame are empty, reserved for further frames. The first and last eighths of the cycle walk
  0-1-2-3 and 3-2-1-0, so frame 4 is held for three quarters of the cycle. One cycle is 48 ticks,
  which is 500 cycles per in-game day; `GameTime` is the day fraction, so
  `fract(GameTime * 500.0 + phase)` loops seamlessly and every gap breathes with its own phase.
- **Colour** — the eye's dark centre would sink into the backdrop, so each hit is lifted:
  `GAP_GLOW * 0.45 + sprite.rgb`. Samples with `sprite.a < 0.5` are discarded, so every eye is a
  hard cutout rather than a soft-transparent sprite. Overlaps are opaque too: the nearest eye
  replaces the ones behind it instead of adding to them. The sky multiplies the result by 0.65,
  since it covers the whole background instead of a small opening.

## 4. Render types

`GapPortalShaders.PORTAL` — no culling, no blending, colour and depth write, a single
`TextureStateShard` over the eye atlas (`blur = false, mipmap = false`, with the shader's own alpha
discard: a nearest-sampled hard cutout, mip 0 only).

`GapPortalShaders.BAKE` — the full-screen pass into the bake target: `POSITION` only, no depth
test, colour-only write. `GapFieldBaker` sizes the target to the window, runs the quad, restores
the GUI's depth/cull/blend state and shader texture, and binds the main target again.

`GapPortalShaders.FIELD_DYNAMIC` — `entity_cutout_no_cull` over the bake target. Its texture state
is an `EmptyTextureStateShard` that binds the baker's current colour texture, so a window resize
needs no render-type rebuild. Same opacity, cutout and depth write as `PORTAL`.

`GapPortalShaders.FIELD` — the same entity shader over `gap_portal_field.png`, the bootstrap
fallback. Its alpha is the hexagon silhouette, so the cutout reproduces the opening and the gaps
still show the dark back. Its texture state asks for linear filtering (`blur = true,
mipmap = false`), since the still is a fixed image rather than a screen-sized sprite field.

`GapPortalShaders.SKY` — the same textures, opaque, no depth test, colour-only write, no culling;
it is drawn over the vanilla end sky of the dimension rather than blended into it (that sky texture
is bright, mean rgb ≈ `0.45/0.34/0.61`).

The three shader instances are nullable until the first shader load and replaced on every resource
reload; `GLClient.registerShaders` registers them and hands them to `setPortal` / `setSky` /
`setBake`.

`GapSkyRenderer.render` is called from `GLClientEventHandlers.renderStageEvent` at `AFTER_SKY`,
which is the one point where the vanilla sky has been drawn and the terrain has not. It draws a
screen quad: the `SkyPass = 1` branch of the vertex shader takes `Position.xy` as clip space, so the
quad is built in NDC and its model matrix does not matter. The view *direction* still needs the
camera rotation, though, and at this stage `RenderSystem`'s model view matrix is still the previous
frame's — `LevelRenderer` only multiplies the frustum matrix into it later, before entities. The
pass therefore pushes `event.getModelViewMatrix()` (the camera rotation) onto
`RenderSystem.getModelViewStack()`, applies it, draws and pops; `BufferUploader.drawWithShader`
reads that matrix for `ModelViewMat`.

## 5. Open items

- **Masked packs sample a bake.** The bake is a frame behind and is lit by the pack's entity
  program, so the opening is not the custom shader's exact colour: it can pick up the pack's
  exposure or tonemapping. It stays animated and screen-anchored. The still
  `gap_portal_field.png` is only the bootstrap; re-bake it from `gap_portal.fsh` whenever the field
  changes (2.6-block view, seed 0.25, `GameTime = 0`).
- **Sprite size vs mipmaps.** The eye frames are 17×32 at mip 0, so a sprite minified below ~30 px
  speckles instead of softening. Keep the smallest visible cell large enough (or accept the
  aliasing) — part of the same tuning as the density.
- **Tuning surface** — the harness renders the real shaders offscreen; use it instead of launching
  the game for constant changes. It lives at `.../opencode/tex/fieldsim.py` +
  `render_field.py` (venv `.../opencode/glenv`), inlines `#moj_import` (including vanilla's
  `projection.glsl` out of the client-extra jar), binds the four eye frames to `Sampler0..3`, and
  composes the portal over the back and rim art at several distances and the sky at several camera
  angles. Programs are built from `core/*.json`, so every uniform default (`GapLayers`,
  `GapDensity`, `SkyPass`) is applied as the game would apply it.
