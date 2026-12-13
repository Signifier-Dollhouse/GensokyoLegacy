# Nitori's Water Pistols — Design Doc

> **Status:** implemented — compiles. Dedicated sheets for the icon and for each hand.
> **Package:** `content/item/tool/NitoriWaterPistolItem.java` (the item), `GLItems` (the three models), `WaterPistolItem` (the hooks the item overrides).
> **Related:** `item/minamitsu_anchor.md` (the dowser, the one split-hand item left)

## What it is

The plain water pistol, plus what it does when you hold two: one stack fires a single droplet, one in each hand fires a fan from both barrels. There is no visual duplication — each pistol is a real stack with its own tank, so the pair costs twice the water and each hand draws its own sheet.

## 1. Single and pair

| | Single | Pair |
|---|---|---|
| Trigger | one pistol | a pistol in each hand |
| Droplets | 1, straight down the view | 10, in a 20° yaw / 12° pitch cone |
| Water | 10 mB from the firing stack | 20 mB from each stack |
| Cooldown | 5 ticks (the base item's) | 10 ticks |

- **The pair needs water on both sides.** `paired(player)` is true only when both hands hold the pistol and both tanks have at least `PAIR_COST`. A dry second pistol drops the trigger back to the single shot rather than firing a volley it cannot pay for.
- **Both barrels pay.** `WaterPistolItem` asks `shotCost` for the price (10 or 20, decided by the subclass) and pays the firing stack in `shoot`; the subclass then spends the same `cost` from the other hand's stack. One number prices the check and both spends, so a dual trigger cannot half-pay.
- **The cooldown is stamped twice.** `DanmakuItem.use` posts its event with `cooldown()`, which takes no player, so the pair's longer recovery cannot come from that hook. The subclass stamps it after the base throw, on both sides — otherwise the client's sweep would be 5 ticks while the server enforces 10.

## 2. The three sheets

| Sheet | Where it is drawn |
|---|---|
| `nitori_water_pistol.png` | the gui icon |
| `nitori_water_pistol_right.png` | the right arm, first and third person |
| `nitori_water_pistol_left.png` | the left arm, first and third person |

A vanilla item model cannot pick a texture *by hand*, but `neoforge:separate_transforms` picks a **model** by display context, and the four hand contexts are exactly "which arm". `GLItems` builds three nested `item/generated` models — icon, right, left — and maps `gui` and the four `firstperson_*` / `thirdperson_*` contexts onto them.

Both hand layers already pass the arm's context, so a real second stack takes the left sheet with no special case. The renderer mixins no longer know this item at all: the pair is two stacks now, and duplicating one stack into an empty hand would draw a gun that cannot be fired.

The base model is the right-hand one; ground, fixed and the other non-hand contexts fall back to it, so a dropped pistol is drawn once, as a right hand would hold it.

The off-hand model carries one extra thing: a `display` block with a half turn about Y for the two left-hand contexts, so the left pistol is the mirror of the right rather than a second right-handed gun. Vanilla mirrors a left-hand transform by negating its Y and Z rotations, and 180° is its own negation, so the sign costs nothing — the **axis** is the knob. `(0, 180, 0)` mirrors left to right, `(0, 0, 180)` would spin the sprite in its own plane instead, and `(180, 0, 0)` would tip it over vertically. Only the two left-hand contexts are rotated: the right hand and the gui keep the plain model.

## 3. The volley

`spawnBullet` builds the ten droplets itself; the bullet the base class built is never added. All ten start at the eye — the pair is one item drawn by one hand, so there are no separate muzzle points to fire from.

| Knob | Value | Why |
|---|---|---|
| `SPEED` | 3 blocks/tick | reads as a thrown droplet rather than a dart |
| `FALL` | `(0, -0.02, 0)` blocks/tick² | a droplet drops sixteen blocks over a 40-tick flight, so the arc is obvious |
| `SPREAD_YAW` / `SPREAD_PITCH` | 20° / 12° | wide enough to see ten distinct droplets at arm's length |
| `PAIR_COOLDOWN` | 10 ticks | ten droplets per trigger, twice the single pistol's rate of fire |

The fall is the API's own `RectMover`, constructed as `new RectMover(origin, velocity, FALL)`: it integrates `pos + v·t + a·t²/2`, and `TargetPosMover` turns that absolute position back into a per-tick step, so the arc needs no mover of our own. Two details follow from it being absolute:

- `pos` **must be the bullet's spawn point**, which is why the same `origin` is passed to both `moveTo` and the mover. If they disagree the bullet starts correcting toward a phantom path on its first tick.
- Because the step is derived from the curved path, the bullet's rotation follows the tangent — the droplets tilt over as they fall, without anyone touching the rotation.

It is an l2serial `@SerialClass` like the other movers, so it rides the bullet's spawn data and the client integrates the same arc as the server.

A droplet still dies on the first block or body it meets; there is no bounce. Bouncing needs a bullet entity of our own (the shared one discards on block hit), which is a different item's worth of work.
