# Nitori's Water Pistols — Design Doc

> **Status:** implemented — compiles. Dedicated sheets for the icon and for each hand.
> **Package:** `content/item/tool/NitoriWaterPistolItem.java` (the item), `NitoriWaterPistolModel` (the three models).
> **Related:** `item/minamitsu_anchor.md` (the dowser, the one split-hand item left)

## What it is

Nitori's water pistol, and what it does when you hold two: one stack fires a single droplet, one in each hand fires a fan from both barrels. There is no visual duplication — each pistol is a real stack with its own tank, so the pair costs twice the water and each hand draws its own sheet. It is the only water pistol item; the older plain one is gone, and the Nitori trade, the gift tier and the advancement that used it now point here.

## 1. Single and pair

| | Single | Pair |
|---|---|---|
| Trigger | one pistol | a pistol in each hand |
| Droplets | 1, straight down the view | 10, in a 20° yaw / 12° pitch cone |
| Water | 10 mB from the firing stack | 20 mB from each stack |
| Fall | `(0, -0.01, 0)` blocks/tick² | `(0, -0.02, 0)` blocks/tick² |
| Cooldown | 5 ticks (the base item's) | 10 ticks |

- **The pair needs water on both sides.** `paired(player)` is true only when both hands hold the pistol and both tanks have at least `PAIR_COST`. A dry second pistol drops the trigger back to the single shot rather than firing a volley it cannot pay for.
- **Both barrels pay.** `shotCost` prices the trigger (10 or 20), and `shoot` pays the firing stack and then the same `cost` from the other hand's stack. One number prices the check and both spends, so a dual trigger cannot half-pay.
- **The cooldown is stamped twice.** `DanmakuItem.use` posts its event with `cooldown()`, which takes no player, so the pair's longer recovery cannot come from that hook. The subclass stamps it after the base throw, on both sides — otherwise the client's sweep would be 5 ticks while the server enforces 10.
- **Refill works one barrel per click.** Right-clicking water fills the pistol in the used hand; if that one is already full, the other hand's pistol takes the click instead (`refillOther`). Otherwise a full main-hand pistol would hide an empty off-hand one, since the block interaction only ever looks at the used stack.

## 2. The three sheets

| Sheet | Where it is drawn |
|---|---|
| `nitori_water_pistol.png` | the default icon of a stack that is not held |
| `nitori_water_pistol_right.png` | the main-hand stack icon and held model |
| `nitori_water_pistol_left.png` | the off-hand stack icon and held model |

Display context cannot tell main from off hand (left-handed players swap the two), so a vanilla **model override** picks the hand instead. `NitoriWaterPistolItem.handPredicate` answers `gensokyolegacy:nitori_water_pistol_hand` with 1 for the main-hand stack, 2 for the off-hand stack and 0 otherwise; `GLClient` registers it. The root model falls back to the generic icon when the stack is not in a hand, and two overrides select `item/nitori_water_pistol_right` (threshold 1) and `item/nitori_water_pistol_left` (threshold 2). The overrides are emitted in ascending order because vanilla resolves the reversed list, so the higher threshold is tested first.

All three models are `neoforge:separate_transforms` wrappers built by `NitoriWaterPistolModel.skin`: the held sheet is the base for every non-GUI perspective, and the GUI perspective uses the chosen icon sheet. Vanilla replaces the whole model when an override matches and passes the player entity to the predicate while drawing inventory slots, so the hotbar and off-hand slot icons follow the hand too. The renderer mixins no longer know this item at all: the pair is two stacks now, and duplicating one stack into an empty hand would draw a gun that cannot be fired.

The root model's held fallback is the right-hand one; ground, fixed and the other non-hand contexts fall back to it, so a dropped pistol is drawn once, as a right hand would hold it.

The off-hand sheet is a **horizontal mirror of the right one, baked into the texture** rather than done by a model transform. Both hands draw the same `item/generated` model and the left-hand contexts simply pick the mirrored sheet, so the model carries no `display` block and the pair is exact at any resolution. A model-level half turn was tried first and removed: it flips the sprite through its back face, which mirrors it but also leaves an extra transform to reason about, where a flipped PNG costs nothing at runtime and keeps both hands identical.

## 3. The volley

`spawnBullet` builds the ten droplets itself; the bullet the base class built is never added. All ten start at the eye — the pair is one item drawn by one hand, so there are no separate muzzle points to fire from.

| Knob | Value | Why |
|---|---|---|
| `SPEED` | 3 blocks/tick | reads as a thrown droplet rather than a dart |
| `SINGLE_FALL` | `(0, -0.01, 0)` blocks/tick² | the lone droplet keeps a longer, flatter lob |
| `PAIR_FALL` | `(0, -0.02, 0)` blocks/tick² | the volley falls faster, so ten droplets do not sail past the target |
| `SPREAD_YAW` / `SPREAD_PITCH` | 20° / 12° | wide enough to see ten distinct droplets at arm's length |
| `PAIR_COOLDOWN` | 10 ticks | ten droplets per trigger, twice the single pistol's rate of fire |

The fall is the API's own `RectMover`, constructed as `new RectMover(origin, velocity, fall)`: it integrates `pos + v·t + a·t²/2`, and `TargetPosMover` turns that absolute position back into a per-tick step, so the arc needs no mover of our own. Two details follow from it being absolute:

- `pos` **must be the bullet's spawn point**, which is why the same `origin` is passed to both `moveTo` and the mover. If they disagree the bullet starts correcting toward a phantom path on its first tick.
- Because the step is derived from the curved path, the bullet's rotation follows the tangent — the droplets tilt over as they fall, without anyone touching the rotation.

It is an l2serial `@SerialClass` like the other movers, so it rides the bullet's spawn data and the client integrates the same arc as the server.

Droplets leave a **water wake**: every droplet is a `WaterDropletBulletEntity` (the single shot through `newBullet`, the pair through its ten-bullet loop), an `ItemBulletEntity` that adds three `FALLING_WATER` drops along the segment it crossed this tick. It has its own entity type for the same reason the butterfly danmaku has one — the shared bullet has no per-tick hook — and the trail lives in the entity's `tick`, so every client draws it from the synced entity and the server's `addParticle` is simply a no-op. The anchor storm's droplets stay on the plain bullet: it fires three hundred at once, and three drops each would be a particle flood.

A droplet still dies on the first block or body it meets; there is no bounce. Bouncing would need the droplet entity to survive the block hit, which it does not — it inherits the base discard like every other danmaku.

## 4. The arm pose

While a pistol is held, the third-person player model poses **both arms like drawing a bow**, whichever hand carries it: `WaterPistolArmPose` returns `GLArmPoses.BOW_ARMS` from `IClientItemExtensions#getArmPose`. The pose is an `ArmPose` enum extension (declared in `META-INF/enumextensions.json`), and `BowArmsTransformer` writes the same angles vanilla's `BOW_AND_ARROW` case does for both arms.

It is its own constant rather than `BOW_AND_ARROW` for one reason: that pose is two-handed, and the player renderer replaces the *other* hand's pose with `EMPTY`/`ITEM` whenever the main-hand pose is two-handed — so returning it would leave only one arm raised. `BOW_ARMS` is two-handed as well (so the main-hand pose stays the one applied last), but its transformer fills in both arms itself.

This is the third-person model only; `getArmPose` is not consulted for the first-person hands, which still draw the item in its ordinary held position.

A shot also **starts the use action with `UseAnim.BOW`** (`getUseAnimation`, 72000-tick `getUseDuration`), so the moment the button goes down the bow's draw animation plays — both arms through the vanilla `BOW_AND_ARROW` use-anim branch, and the item pull-back in first person — and the use ends when the button is released. Without it the held pose showed but right-clicking had no use animation at all.

**Holding the button keeps firing.** `onUseTick` throws the next shot whenever the cooldown has run out, so the held trigger repeats at the same 5/10-tick pace as clicking again (single or pair); the use action keeps running, which is what holds the bow pose while the shots repeat. The next shot is only taken when the tank can still pay `shotCost`, so a dry pistol simply stops firing while the pose stays until release.

**Sound and muzzle flash.** Each trigger plays `GLSounds.GUN_SHOT` (`sounds/gun_shot.ogg`) from the server, replacing the shared snowball throw sound so the shot is heard once rather than predicted plus broadcast. On the client, `shoot` calls `LevelRenderer#addParticle(GLParticles.GUN_SHOT, false, …)` at 0.9 blocks along the view — one flash per trigger, not one per droplet, drawn locally so the shooter sees it at once without a server round trip; only the shooter sees it. Its sprite is `particles/gun_shot.json` → `textures/particle/gun_shot.png` (the 12×12 `shot.png`). `GunShotParticle` is a full-bright, shrinking, fading 4-tick sprite with no motion of its own.

In third person the **item itself** sits where a drawn bow sits: both skins copy vanilla `item/bow`'s `thirdperson_righthand` display transform (`rotation [-80, 270, -40]`, `translation [0, 2, -1]`, `scale 0.5`); the missing left-hand entry falls back to it and vanilla mirrors it per hand. First-person display stays the generated default (the use-anim transform does the aiming there).
