# The Border Umbrella

The umbrella that folds distance: record a place, walk to it, or fold a creature away. This note
covers only how the item is drawn; the modes live in `content/item/umbrella/mode/`.

## 1. One geometry, four skins

The closed and open umbrellas are the same hand-authored Blockbench model. The open canopy is
painted opaque in the open skin and collapsed onto the shaft in the closed skin, so the silhouette
is carried by the texture rather than by two sets of elements. One skin pair marks the umbrella as
fully upgraded — travel and capture both unlocked — and recolours the canopy with the red-and-black
border pattern.

| state | item model | held texture (128×128) | GUI icon (16×16) |
|---|---|---|---|
| closed, plain | `border_umbrella` | `border_umbrella_model_closed` | `border_umbrella` |
| open, plain | `border_umbrella_open` | `border_umbrella_model_open` | `border_umbrella_open` |
| closed, upgraded | `border_umbrella_upgraded` | `border_umbrella_model_closed_upgraded` | `border_umbrella_upgraded` |
| open, upgraded | `border_umbrella_upgraded_open` | `border_umbrella_model_open_upgraded` | `border_umbrella_upgraded_open` |

`models/custom/border_umbrella.json` owns the elements and display transforms. Every item model is
a `SeparateTransformsModelBuilder`: the modelled geometry in the hand (each with its own `#0` skin
override), a flat `item/generated` icon in the GUI. The 128×128 skins keep the model's UVs in the
usual 0–16 unit space (1 unit = 8 px), which is what lets the four skins share one UV layout.

## 2. Picking a skin

`BorderUmbrellaItem.isOpen` answers `gensokyolegacy:umbrella_open` (closed only in Record mode) and
`BorderUmbrellaItem.upgradedPredicate` answers `gensokyolegacy:umbrella_upgraded` (1 once
`BorderUmbrellaUnlock.fullyUnlocked()`). The model overrides are emitted in this order:

| emitted | predicate | skin |
|---|---|---|
| 1st | `umbrella_open ≥ 1` | open, plain |
| 2nd | `umbrella_upgraded ≥ 1` | closed, upgraded |
| 3rd | `umbrella_open ≥ 1` and `umbrella_upgraded ≥ 1` | open, upgraded |

`ItemOverrides` reverses the list when it bakes and `resolve()` returns the first match, so the last
emitted override wins. The combined test therefore has to come after both halves, or the plain open
skin would answer for a fully upgraded open umbrella. Wheel icon overrides use
`umbrella_display = mode.ordinal() + 1` and are emitted last; their display stacks are fresh
umbrellas, so they are closed and not upgraded, but the icons must still beat every held skin.

## 3. Where the art lives

The staged originals from `temp/` map onto the resources above; nothing in `temp/` is read at
runtime. The GUI icons stay 16×16; the four held skins are 128×128 with the same UV layout and are
only ever reached through the geometry's `#0` texture slot.

## 4. Held arm pose

An open umbrella fixes the holding arm at 50° through the `HOLD_UMBRELLA` ArmPose extension
(`GLArmPoses.HOLD_UMBRELLA`, built with `FixedArmPoseTransformer.ofDeg(50)`). `UmbrellaArmPose`
returns it from `IClientItemExtensions#getArmPose` only while `BorderUmbrellaItem.isOpen(ItemStack)`
holds, so the closed Record umbrella keeps the ordinary item pose. On 1.20.1 the constant comes from
Forge's enum extension, `HumanoidModel.ArmPose.create(...)`, and the item supplies the client
extension from `initializeClient`; there is no `enumextensions.json` here.

`GLArmPoses` has to initialise during client setup. `HumanoidModel` caches its `ArmPose` switch map
on the first humanoid render, and a constant appended after that overflows the cached array instead
of falling through to `default` — so the extension is touched from `GLClient#clientSetup`.

## 5. The gaps under the canopy

An umbrella held open keeps tearing `gensokyolegacy:gap` particles in the air under its canopy.
`BorderUmbrellaGap` walks every player on the client and, every 8 ticks, drops one gap per open
umbrella in the air under its canopy. The gaps sit 0.45 blocks behind the body — out of the
first-person view — and 0.25 blocks toward the arm that holds the umbrella (main hand on the player's
dominant arm, off hand on the other), scattered in a disc of radius 0.45 between 1.55 and 2.05 blocks
above the feet. `GapParticle` plays `gap_01..04` as the twelve-frame sequence
1-2-3-4-4-4-4-4-4-3-2-1, two ticks per frame (one 24-tick lifetime), and never moves; the quad
keeps the 16×32 sprite's 1:2 aspect and is drawn full-bright so the texture carries the glow in the
dark. See `content/particle/GapParticle.java`.

The same particle marks a Travel-mode charge: every client tick `TravelMode.onUseTick` tears 1 to 4 of
them (one per distance step — 10, 100, 1000 or 10000 blocks) in a one-block sphere three blocks ahead
of the eye. A Waypoint teleport or a Capture tears a single size-6 gap at each end of the fold — where
the player or entity left, and where it arrives. `GapParticleOptions` carries the scale (default 1,
the current size): the quad is `0.1 × size` wide and `0.2 × size` tall, so the 1:2 aspect holds at
every size.
