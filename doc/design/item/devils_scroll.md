# The Devil's Scroll

A one-handed scroll with two states — **Passive** and **Enabled** — switched by right-click.
It is a melee weapon in the main hand, a support charm in the off hand, a short dash that bends onto
a target under the crosshair, and a ring of orange lasers that answers hits on distant victims.

> **Status:** implemented. Numbers below are first guesses and are meant to be tuned; the playtest
> checklist is §10.
> **Package:** `content/item/devil/` (item, state, model, dash token, impact tracker),
> `event/` (damage, fall, knockback).
> **Related:** `doll/glove.md` (the shared crosshair target cache), `ghost_power.md` (the universal
> spiritual pool the enabled state drains), `fancy_fan.md` (a shove applied by hand rather than by a
> projectile).

## 1. What it is

The scroll is held, not thrown. Its attributes depend only on **which hand holds it**; its state
decides whether the active package runs.

| | main hand | off hand |
|---|---|---|
| attack damage | **+7** (flat) | **+20%** (of base) |
| movement speed | **+100%** (of base) | **+50%** (of base) |

The attributes apply in both states. Being enabled gates the rest:

| effect | requires |
|---|---|
| attack cooldown bypass (`BYPASS_COOLDOWN` on `player_attack`) | main hand + enabled |
| Jump Boost II, fall-damage immunity, knockback immunity | main hand + enabled |
| special melee knockback (ground / sneaking / airborne) | main hand + enabled |
| 10-tick stun on a melee or dash hit, refreshed on impact | main hand + enabled |
| right-click dash | main hand + enabled |
| damage immunity during the dash | main hand + enabled |
| dash aim assist + target glow (crosshair cache) | main hand + enabled |
| four orange lasers on damaging a victim more than 6 blocks away | either hand + enabled |
| damage dealt doubled (never to the holder), damage taken halved (unless it bypasses invulnerability) | either hand + enabled |

So a scroll in the off hand is only a stat stick and, once enabled, a laser stick; the superhuman
package stays in the main hand. **Passive** is the plain item: attributes only, no active ability at
all, and the default a freshly obtained scroll starts in. Right-click in passive state enables the
scroll; from then on the same click in the main hand is the dash. The enabled state drains spiritual
power and falls back to passive after five seconds without an effect or when the pool empties.

## 2. Components

| Piece | File | Job |
|---|---|---|
| `DevilScrollItem` | `content/item/devil/DevilScrollItem.java` | item, attributes, `use` (enable/dash), `inventoryTick` (drain and jump boost), laser summon helper, the scroll's `GloveTargeting` |
| `GloveTargetCache` / `GloveTargetAttachment` | `content/item/common/` | the shared crosshair target cache the dash reads (§5.5); no scroll-specific copy |
| `SpiritualPower` / `SpiritualItem` | `content/item/spiritual/` | the universal item pool: the scroll's 4000 capacity, bar and hover line |
| `DevilScrollModel` | `content/item/devil/DevilScrollModel.java` | per-state icon plus the closed scroll in a passive hand, by `SeparateTransformsModel` |
| `DevilScrollLayer` | `content/client/model/DevilScrollLayer.java` | draws the open scroll on the player in either enabled hand |
| `DevilScrollLayerModel` / `DevilScrollAnimatable` | `content/client/model/` | the open scroll rig, skin and idle clip |
| `DevilScrollDash` | `content/item/devil/DevilScrollDash.java` | `ConditionalToken` that starts the dash, sweeps the path, and is the dash immunity |
| `DevilScrollAttackToken` | `content/item/devil/DevilScrollAttackToken.java` | tracks knockback targets and plays the impact dust (§5.6) |
| `MaceSmash` | `util/MaceSmash.java` | shared mace-smash dust burst |
| `DevilScrollAim` | `content/item/devil/client/DevilScrollAim.java` | client camera lock onto the cached target (§5.5) |
| `DevilScrollEventHandlers` | `event/DevilScrollEventHandlers.java` | lasers on a distant hit, fall immunity, knockback rules, dash immunity |
| `GLAttackListener` | `event/GLAttackListener.java` | adds the `BYPASS_COOLDOWN` state on `player_attack`, and the doubled/halved damage modifiers (§5.7) |
| `GLItems` | `init/registrate/GLItems.java` | item entry, `DEVILS_SCROLL_ENABLED` and `DEVILS_SCROLL_IDLE` components |
| `GLClient` | `init/GLClient.java` | registers the `devils_scroll_enabled` item predicate and the aim lock |

## 3. Attributes

The four modifiers are declared once, as a constant on `DevilScrollItem`, and attached in the
constructor. The ids must be **distinct per hand**: `LivingEntity` stores applied modifiers by id, so
two entries sharing an id collapse into one when a scroll is in each hand.

```java
public static final ItemAttributeModifiers ATTRIBUTES = ItemAttributeModifiers.builder()
        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                        GensokyoLegacy.loc("devils_scroll_main_damage"), 7,
                        AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND)
        .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(
                        GensokyoLegacy.loc("devils_scroll_main_speed"), 1.0,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                EquipmentSlotGroup.MAINHAND)
        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                        GensokyoLegacy.loc("devils_scroll_off_damage"), 0.2,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                EquipmentSlotGroup.OFFHAND)
        .add(Attributes.MOVEMENT_SPEED, new AttributeModifier(
                        GensokyoLegacy.loc("devils_scroll_off_speed"), 0.5,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                EquipmentSlotGroup.OFFHAND)
        .build();
```

`ADD_MULTIPLIED_BASE` is the "+X% of base" reading, matching the percentages in the spec. The
`ATTRIBUTE_MODIFIERS` component replaces the item's default modifiers entirely, which is fine here
because the scroll has no other modifiers. Vanilla already prints the "When in Main Hand / Off Hand"
tooltip sections from the component.

The main-hand set does **not** include an attack-speed modifier. `BYPASS_COOLDOWN` (below) removes
the target's i-frames, not the attacker's swing timer; see §9.

## 4. States and spiritual power

The enabled state is a presence component, so it travels with the item and is visible to both sides.
There is no mode ordinal: the scroll is either enabled or passive.

```java
public static final DCVal<Unit> DEVILS_SCROLL_ENABLED = DC.unit("devils_scroll_enabled");
public static final DCVal<Integer> DEVILS_SCROLL_IDLE = DC.intVal("devils_scroll_idle");
```

`DevilScrollItem.isEnabled(stack)` is the bool (`stack.has(DEVILS_SCROLL_ENABLED)`), and
`setEnabled(stack, boolean)` adds or removes the marker. A stack without it is passive. There is no
item wheel or selector listener: the scroll is not in `L2ISTagGen.SELECTABLE` any more.

- **Right-click in passive state** enables the scroll and resets its idle window. It is refused,
  with `ItemDevilScroll.NO_POWER`, while the pool is empty. The click works from either hand.
- **Right-click in the main hand while enabled** dashes (§5.4) and resets the idle window.
- **Enabled upkeep** is one spiritual power per tick from the stack's own pool.
- **Idle timeout** is 100 ticks (5 s). Every effect that fires — enabling, dashing, or damaging anything
  — writes `DEVILS_SCROLL_IDLE = 100`; `inventoryTick` decrements it. At zero, or when the pool
  reaches zero, `DEVILS_SCROLL_ENABLED` is removed and the scroll is passive again.
- **Capacity** is `DevilScrollItem.MAX_POWER = 4000`, set through `SpiritualItem`. The scroll is in
  `GLTagGen.SPIRITUAL_TOOLS`, so Jizo refills it and the spiritual effect/kill restore path fills it
  like the anchor or the fan. A fresh scroll starts empty.
- **Bar and tooltip** come from `SpiritualItem` / `SpiritualPower`, so the pool reads the same way as
  the other carriers and disappears with `ICON` stacks.

`isActive(stack)` is the shared predicate: enabled, power above zero, and idle time left.
`isDevil(player)` checks both hands (the lasers), while `isDevilMainHand(player)` is the superhuman
gate. Every triggered effect calls `DevilScrollItem.refresh(player)` so the idle window follows real
use.

## 5. Enabled package

All of this is gated on `DevilScrollItem.isDevilMainHand(player)`: the scroll is in the main hand,
its state is `DEVIL`, the pool has power and the idle window is still open.

### 5.1 Attack cooldown bypass

`BYPASS_COOLDOWN` is a `DamageState` from l2damagetracker and maps to
`DamageTypeTags.BYPASSES_COOLDOWN`, the tag `LivingEntity#hurt` checks before rejecting a hit that
lands inside the target's i-frames. Enable it on the player's own melee source in
`GLAttackListener#onCreateSource`:

```java
if (event.getOriginal().equals(DamageTypes.PLAYER_ATTACK)
        && event.getAttacker() instanceof Player player
        && DevilScrollItem.isDevilMainHand(player)) {
    event.enable(DefaultDamageState.BYPASS_COOLDOWN);
}
```

This branch must go **before** the existing doll branch, which starts with
`if (!(event.getDirect() instanceof BaseDollEntity)) return;` — appended after it, the player branch
would never run. This makes repeated clicks land on the same target instead of being swallowed by
the 10-tick invulnerability window.

### 5.2 Jump Boost, fall damage, knockback

- **Jump Boost II** is re-applied from the item's `inventoryTick` every 20 ticks, for 40 ticks, at
  amplifier 1, ambient and without a visible icon — the `CentiPickaxe` pattern. Server side only,
  and only while the stack really is the main-hand item.
- **Fall damage immunity** is a cancelled `LivingFallEvent` for a player whose main hand is the
  scroll.
- **Knockback immunity** is a cancelled `LivingKnockBackEvent` when the *target* is that player.

### 5.3 Melee knockback

`LivingKnockBackEvent` gives the target, its strength and the two horizontal ratios, but not the
attacker. By the time it fires, `LivingEntity#hurt` has already called `setLastHurtByMob`, so the
attacker is `target.getLastHurtByMob()`.

| player state | result |
|---|---|
| sneaking | cancel the event; set the target's velocity to a strong **upward** launch (`y = 1.0`) |
| airborne, not sneaking | cancel the event; set the target's velocity to a strong **downward** slam (`y = -1.5`) |
| on the ground, not sneaking | cancel the event; set the target's velocity to a heavy **horizontal** shove (`y = 0`) |

Sneaking wins over airborne when both are true. All three variants cancel the event and call
`setDeltaMovement` themselves, at a horizontal speed of `2`: vanilla caps the on-ground vertical at
`0.4` and halves the target's existing velocity, so overriding the whole motion ignores the target's
previous speed. The horizontal direction is kept from the event's ratios, pointing away from the
player. Each variant flags `hasImpulse` and, for a player target, `hurtMarked` so the server sends
the motion, applies a 10-tick stun (`STUN_TICKS`), and registers the target with
`DevilScrollAttackToken` (§5.6). A melee hit with the scroll plays the punch sprite and sound at
the target's center. A dash hit layers the smash sprite and sound over that same punch feedback.

The handler only reacts when the attacker is a player holding the scroll in the main hand in the
enabled state. The target's own knockback immunity check (§5.2) runs first and returns.

### 5.4 Dash

Right-click in the main hand while enabled:

1. `use` checks the item cooldown (10 ticks), resolves the crosshair aim target (§5.5), and calls
   `DevilScrollDash.start(sp, target)`.
2. `start` bends `dir` onto the target when it is within 20° of the view (§5.5), then gets or
   creates the player's `DevilScrollDash` token, stores `dir` and the pre-dash position in it,
   resets its tick and hit list, and sets the player's velocity to `dir * 3`. It flags
   `hasImpulse` and `hurtMarked`, and zeroes `fallDistance`. The `hurtMarked` flag is what makes
   the server send the new motion, the same way the anchor's grapple does.
3. The dash grants damage immunity. The token itself is the immunity: `DevilScrollEventHandlers`
   checks `DevilScrollDash.isDashing` from `EntityInvulnerabilityCheckEvent` and makes the player
   invulnerable while the token is in the player's conditional data. Sources that bypass
   invulnerability (commands, creative players) still land.
4. The token ticks for up to 10 ticks. Each tick it sweeps an `AABB` from the previous position to
   the current one, inflated by the player's half-width plus `0.5`, and for each new living entity
   that is not the player, not an ally, not a passive animal/villager and still alive:
   - hurts it with `player.damageSources().playerAttack(player)` for the player's
     `ATTACK_DAMAGE` (which includes the scroll's `+7`);
   - on a successful hit, snaps it `2` blocks from the player along the full 3D **dash direction**
     (y included) with an entity `move`, so walls stop the snap, then knocks it along the same
     direction at speed `3` with `setDeltaMovement`, ignoring its previous speed and the
     player-state rule of §5.3. This runs after `hurt`, so it replaces the knockback that hit just
     applied.
   A `List<Integer>` of already-hit entity ids stops one entity being hit twice in a single dash.
   Targets are filtered with `GrazeHelper.shouldPlayerHurt`, the same test danmaku uses.
5. The token ends after 10 ticks or when the player's speed **along `dir`** drops below `0.2`
   blocks/tick, returning `true` so `ConditionalData` removes it. The test is the dot product
   `getDeltaMovement().dot(dir)`, not the speed magnitude, so a wall (motion stops) and a knockback
   (motion points back along the dash) both end the dash instead of letting it slide on sideways.
   Starting a new dash while the old token is still present reuses it and resets its fields.

The dash token carries `@SerialClass`, and every field that must survive a save is `@SerialField`.
The token form replaces the old `ItemSpell` + `Ticker` container; the dash spawns no danmaku.

On the ground, the dash lifts the player by up to 1.2 blocks using the same collision-resolved move
as Riptide. For the duration of the token, it uses Riptide's low collision box and eye height, the
first-person held-item transform for both hands, and the vanilla `trident_riptide` layer. In third
person the player leans with the look pitch, keeping a fixed roll, grip, and limb pose as the two shells
turn around them. The closed scroll draws in the hand during the dash, and the open back layer returns
when it ends. The scroll's dash still starts on a click and uses its own hit and sound rules.

### 5.5 Aim assist

The dash reads the same crosshair target cache as the glove items, by implementing
`GloveTargeting` (`doll/glove.md` §2). There is no scroll-specific cache: `GloveTargetCache` traces
the crosshair on the client, `GloveTargetPacket` feeds the hint to the server, and
`GloveTargetAttachment` stores it per item.

| member | value | why |
|---|---|---|
| `acceptsTarget` | enabled, main hand, a living entity the holder's danmaku could hurt | only the enabled main-hand package can dash, and the off-hand scroll cannot |
| `targetRange` | 32 blocks | covers the dash's own reach (3 × 10 ticks) |
| `targetTtl` | 40 ticks (2 s) | a glance at a target still aims a dash a moment later |
| `blockedByBlocks` | false | the dash plows into the wall rather than refusing to aim at what stands behind it |
| `targetGlow` | orange `0xFF8800` while enabled | the holder sees the cached target, as with the gloves |

`use` resolves the hint on both sides. The server re-runs `acceptsTarget` and passes the target to
`DevilScrollDash.start`, which compares the view direction with the vector from the eye to the
target's centre and replaces `dir` when the angle is under `AIM_COS` (20°) or the player is
sneaking, so the dash bends onto the target. The client turns the camera
(`setYRot` / `setXRot` / `setYHeadRot`) onto the same centre in two places: once on the dash click in
`use`, and every client tick from `DevilScrollAim.lock`, driven by `GLClient`.

The tick lock is what makes sneaking a held lock-on: while the player sneaks with an enabled scroll
in the main hand, the camera keeps tracking the cached target until the player stops sneaking or the
target leaves the cache. The dash click also locks for the non-sneaking 20° case.

The lock runs a second time from `RenderFrameEvent.Pre`, because `Minecraft.runTick` applies
`mouseHandler.handleAccumulatedMovement()` after the client ticks and before the frame is drawn. A
tick-only lock would therefore be overwritten by the mouse delta on every frame. That call passes
the frame's `DeltaTracker` partial tick, so the camera aims at the target's **interpolated** position
(`getPosition(partialTick)`, the same lerp the renderer uses) and at the player's interpolated eye:
locking onto the raw tick position would make the view step at 20 Hz while the mob is drawn at frame
rate. The tick call uses `1.0`, the current position, which is also what the server's dash reads.
`lockView` also sets `xRotO` / `yRotO` to the locked angles, so the partial-tick camera lerp has
nothing stale to blend in between the lock and the drawn frame.

`AIM_COS` lives on `DevilScrollItem` so both sides read one number. The server's bend stays
authoritative: the use packet can reach the server before the rotated movement packet, so the camera
lock is presentation while the dash direction is the contract.

**Sneaking skips the gate** on both sides and always takes the cached target: a sneak-dash commits
to a target even off the crosshair, and the lock keeps the camera on it while the key is held.
The rest of the dash is unchanged: it still needs a live cache entry, so this is "stop aiming, start
committing", not "dash at anything".

### 5.6 Knockback impact feedback

The scroll's knockback (§5.3 and the dash in §5.4) sends a target flying, and a target that hits a
wall, a floor or a counter-knockback changes velocity abruptly. `DevilScrollAttackToken` turns that
change into a mace-smash dust burst at the point where it happened, so a shove that slams into
terrain reads as an impact.

1. `setMotion` builds a `Tracker` from the motion it just wrote and puts it in the token's
   `pending` map, keyed by the target's UUID, whenever the target is not the player. A later hit on
   the same target overwrites its entry. The first shove per target per tick starts one
   `minecraft:explosion` sprite, anchored to the target's interpolated center for its full animation.
2. `tick` merges `pending` into the live `trackers` map at the start of the tick. `track` can run
   from inside another token's tick (the dash knocks a target back from its own `tick`), so a new
   tracker waits in `pending` until the next tick instead of mutating the map `tick` walks.
3. `Tracker` holds the target's motion from the **previous** tick. Every tick it computes
   `current.dot(previous)`: below `0.3`, the velocity changed too much between ticks, so the token
   plays `MaceSmash.at` at the target's position, re-applies the 10-tick stun when the dust actually
   fires, and drops the tracker. Otherwise the stored motion
   is replaced with the current one. The dot product stays high while the target keeps a strong
   velocity in the same direction; it falls below `0.3` when the velocity is stopped, reversed or
   reduced to a near-stop. A missing or dead entity is dropped silently, and a tracker expires
   silently 3 seconds (60 ticks) after registration, measured with `level.getGameTime()`.
4. The token returns `true` once both maps are empty, so `ConditionalData` removes it. A dash or a
   melee shove that never hits anything therefore leaves no token behind.

`MaceSmash` is the shared dust helper: it sends `LevelEvent.PARTICLES_SMASH_ATTACK` with 750
particles at the first non-air block below the point, searching down up to 4 blocks. A point with
nothing under it does nothing. The anchor's `smashAt` plays its smash sound separately. The
scroll's punch and smash sounds are played on the hit itself (§5.3).

### 5.7 Damage doubled and halved

While the scroll is active in **either** hand, every damage event the holder causes deals double,
and every damage event the holder takes is halved. Both are `multTotal` modifiers on the l2damagetracker
stages, so they act on the final number:

- `GLAttackListener#onHurt` sees the holder as the attacker and skips a target equal to the holder,
  so self-damage is never doubled. `addHurtModifier(multTotal(2))`.
- `GLAttackListener#onDamage` sees the holder as the target and skips sources tagged
  `BYPASSES_INVULNERABILITY` and creative-player attacks, the same bypasses the dash immunity
  honours (§5.4). `addDealtModifier(multTotal(0.5))`.

`DevilScrollItem#isActive(Player)` is the either-hand gate. Self-damage still passes the halving
rule, since it is damage the holder takes and does not bypass invulnerability.

## 6. Distant lasers

While a scroll in **either** hand is enabled, a damage event the player causes on a victim farther
than `DevilScrollItem.DEVIL_RANGE = 6` blocks spawns the four lasers. A closer hit is the superhuman
package, so it only refreshes the idle window and fires no beams. The trigger is
`LivingDamageEvent.Post`, which is server-side and runs after the health loss, so it fires once per
real hit:

```java
if (event.getNewDamage() <= 0) return;
DamageSource source = event.getSource();
if (!(source.getEntity() instanceof ServerPlayer player)) return;
if (source.getDirectEntity() instanceof DanmakuLaserEntity) return; // the scroll's own lasers
if (!DevilScrollItem.isDevil(player)) return;
DevilScrollItem.refresh(player);
if (player.distanceToSqr(event.getEntity()) <= 36) return;
if (player.getCooldowns().isOnCooldown(GLItems.DEVILS_SCROLL.get())) return;
player.getCooldowns().addCooldown(GLItems.DEVILS_SCROLL.get(), 5);
DevilScrollItem.summonLasers(player, event.getEntity());
```

The `DanmakuLaserEntity` exclusion is load-bearing: the scroll's own lasers are owned by the player,
so without it a laser hit would spawn another set and the chain would never end. Bullets and arrows
are not excluded — a ranged hit is exactly what the distance gate leaves to the lasers.

### 6.1 The four lasers

Origins are four points around the player's eyes: the eye position offset `±1.5` vertically and
`±1.5` along the player's horizontal right vector (the look vector crossed with up, normalised; a
straight-up look falls back to world +X).

Each laser aims at the **target that was just damaged**: the direction is
`target.getBoundingBox().getCenter() - origin`, normalised, with the player's look as the fallback
for a degenerate direction. All four beams therefore converge on the victim rather than firing
parallel.

| property | value |
|---|---|
| item / colour | `DanmakuItems.Laser.LASER`, `DyeColor.ORANGE` |
| prepare | 5 ticks |
| setup | 5 ticks |
| duration | 20 ticks |
| close | 5 ticks |
| damage | 6 |
| length | 80 blocks |
| cooldown | 5 ticks |
| walls | bypassed (`setup(..., true, dir)`), matching the existing player lasers |

`DanmakuLaserEntity#setupTime(prepare, start, life, end)` takes the four phase lengths directly, so
the spawn is:

```java
var laser = new ItemLaserEntity(DanmakuEntities.ITEM_LASER.get(), player, level);
laser.setItem(new ItemStack(DanmakuItems.Laser.LASER.get(DyeColor.ORANGE).get()));
laser.setup(6, 20, 80, true, dir);   // damage, duration, length, bypassWall, direction
laser.setupTime(5, 5, 20, 5);       // prepare, setup, duration, close
laser.setPos(origin);
EntityStorageHelper.fastAdd(level, laser);
```

The `setup` call sets the rotation from `dir`; `setupTime` then overrides the default `20/20/20/20`
phases. The constructor sets the owner, so the danmaku damage source, graze and PvP rules are the
existing ones. The total lifetime is `5 + 5 + 20 + 5 = 35` ticks, with the hit window open for the
20-tick duration.

## 7. Files

New:

- `content/item/devil/DevilScrollItem.java`
- `content/item/devil/DevilScrollModel.java`
- `content/client/model/DevilScrollLayer.java`
- `content/client/model/DevilScrollLayerModel.java`
- `content/client/model/DevilScrollAnimatable.java`
- `content/item/devil/package-info.java`, `content/item/devil/client/package-info.java`
- `content/item/devil/DevilScrollDash.java`
- `content/item/devil/DevilScrollAttackToken.java`
- `util/MaceSmash.java`
- `event/DevilScrollEventHandlers.java`
- `src/main/resources/assets/gensokyolegacy/textures/item/tool/devils_scroll.png` (passive)
- `src/main/resources/assets/gensokyolegacy/textures/item/tool/devils_scroll_superhuman.png` (enabled)
- `src/main/resources/assets/gensokyolegacy/textures/item/tool/devils_scroll_passive.png` (closed model)
- `src/main/resources/assets/gensokyolegacy/models/custom/devils_scroll_passive.json` (closed model)
- `src/main/resources/assets/gensokyolegacy/textures/geo/devils_scroll_superhuman.png` (open model)
- `src/main/resources/assets/gensokyolegacy/geo/devils_scroll_superhuman.geo.json` (open model)
- `src/main/resources/assets/gensokyolegacy/animations/devils_scroll_superhuman.animation.json`
- this document

Modified:

- `event/GLAttackListener.java` — the `BYPASS_COOLDOWN` branch in `onCreateSource`, and the doubled
  outgoing / halved incoming modifiers in `onHurt` / `onDamage` (§5.7).
- `init/registrate/GLItems.java` — `DEVILS_SCROLL` entry, `DEVILS_SCROLL_ENABLED` and
  `DEVILS_SCROLL_IDLE` components, the spiritual tool tag.
- `init/GLClient.java` — the `devils_scroll_enabled` item predicate.
- `init/data/GLLang.java` — state names, descriptions, the no-power message, lore, and the enum in
  `genLang`.
- `content/entity/misc/anchor/AnchorStorm.java` — the mace-smash dust now comes from `MaceSmash`.
- `src/test/resources/gensokyolegacy/lang/zh_cn/tooltip.json` — the zh_cn strings; rerun
  `organize.ResourceOrganizer` afterwards.

Generated by `runData` (commit it): `models/item/devils_scroll*.json`, `lang/en_us.json`,
`lang/en_ud.json`, and the item tags.

## 8. Registration and assets

```java
DEVILS_SCROLL = reg.item("devils_scroll", DevilScrollItem::new)
        .model(DevilScrollModel::model)
        .tag(ItemTags.WEAPON_ENCHANTABLE, ItemTags.SHARP_WEAPON_ENCHANTABLE, GLTagGen.SPIRITUAL_TOOLS)
        .lang("Devil's Scroll").tab(TAB.key())
        .register();
```

The item is added in the tools block, after `TAB` is built, so it lands in the creative tab. The
constructor applies `ATTRIBUTES` and `stacksTo(1)`, and `SpiritualItem` adds the 4000-point pool.
`GLTagGen.SPIRITUAL_TOOLS` is what lets Jizo and the advancement treat it as a carrier.

The enabled icon is the old superhuman open scroll:

| state | texture | source |
|---|---|---|
| Passive | `item/tool/devils_scroll.png` | new scroll art |
| Enabled | `item/tool/devils_scroll_superhuman.png` | new open-scroll art |

Keeping the art local rather than pointing the model at `item/gift/magic_book` or
`item/enchanted_book` keeps the scroll's textures independent: the final art is a one-file
replacement, and the source items can change without touching this item.

### 8.1 Item model

The scroll is two models selected by `ItemDisplayContext`: the flat icon is the `base`, so the
inventory, item frame and dropped item stay flat, and the four hand perspectives are the Blockbench
closed scroll (`custom/devils_scroll_passive`). This is the `neoforge:separate_transforms` loader, as
for the anchor.

| state | GUI icon | main hand | off hand |
|---|---|---|---|
| Passive | `devils_scroll` | closed | closed |
| Enabled | `devils_scroll_superhuman` | **empty** (`item/air`), open scroll is a layer | **empty** (`item/air`), open scroll is a layer |

`DevilScrollModel` emits the base model and one override at predicate value 1 for the enabled state,
which is `models/item/devils_scroll_enabled.json`. `DevilScrollItem.displayPredicate` returns 1 when
the enabled marker is present:

```java
public static float displayPredicate(ItemStack stack, Level level, LivingEntity entity, int seed) {
    return isEnabled(stack) ? 1 : 0;
}
```

The empty hands are deliberate: the open scroll is drawn on the player by `DevilScrollLayer`, so
drawing the closed one as well would double it. Both hands are covered because the off-hand enabled
scroll still fires the distant lasers, so it needs the same open-scroll read. Left-hand contexts use
the same closed model; vanilla mirrors the right-hand transform for them.

### 8.2 Player layer

`DevilScrollLayer` is added beside the wings and hat layers in `GLClient#addCharacterLayers`, so it
follows the same sweep over every humanoid renderer. It draws when either hand holds an enabled
scroll; the passive scroll stays closed.

The enabled scroll reuses the superhuman geo, skin and `animation.devils_scroll_superhuman.idle`
clip. The layer copies the wings transform: `Axis.ZN` by 180° cancels the entity model's
`(-1, -1, 1)`, and `z = 4/16` brings the scroll's own `z = 0` plane out behind the back like the
wings' `z = 4` rig. `y = 12/16` puts its centre on the upper back. The animation is started per frame
from an `AnimationState`, keyed by the wearer's UUID so two players do not share a phase.

`GLClient` registers the predicate under `gensokyolegacy:devils_scroll_enabled`.

`GLLang` additions:

- `ItemDevilScroll.STATE_PASSIVE` / `STATE_ENABLED` — state names in the tooltip.
- `ItemDevilScroll.DESC_*` — one line each, describing what the state does.
- `ItemDevilScroll.NO_POWER` — the refusal when enabling an empty scroll.
- `ItemDevilScroll.STATE` — the "State: %s" tooltip line.
- `ItemLores.DEVILS_SCROLL_LORE` — the flavour line.

`ItemDevilScroll.values()` must be added to the `LangEntry[][]` array in `GLLang.genLang` or the
strings are never emitted.

### 8.3 Acquisition and lock

Byakuren's `byakuren/devil_scroll` quest is the only source: the completion loot table hands over one
scroll, and the `process_devil_scroll` trade can then recraft it from the same materials (nether star
×1, ghast tear ×9, blaze powder ×27) once a game week. `DevilScrollItem#isUnlocked` reads that quest's
completion and gates every use path: `use` refuses to enable, `inventoryTick` disables an already-open
scroll, and `activeIn` returns null so `isDevil` / `isSuperHuman` are false. The hand attributes still
apply while locked — they are a property of holding the item, not an effect trigger.

## 9. Open questions and tuning

- **Dash cooldown** is not in the spec; 10 ticks is used. The dash damage uses the player's full
  attack damage, which can be high with the `+7`; halve it if it one-shots.
- **Dash duration** is 10 ticks or until the forward speed component drops below `0.2`. A one-tick
  3-block impulse is already most of the distance; the ticker mainly exists to sweep the path. The
  forward component (not the speed magnitude) means a knockback along the dash ends it even if the
  player is still moving fast.
- **`BYPASS_COOLDOWN`** removes the target's i-frames, not the attacker's swing timer. If "bypass
  cooldown" is meant to include full damage on every click, the scroll needs an `ATTACK_SPEED`
  modifier (visible in the tooltip) or a player-ticker mixin. The spec names the damage state, so
  the implementation does that and leaves the swing timer alone.
- **Laser walls**: `bypassWall = true` matches the existing player lasers. Set it to `false` if the
  beams should stop at terrain.
- **Laser length** is 80, the same as the spell-card lasers; the beams converge on the target, so a
  shorter length would still reach a normal melee range.
- **Default state** is passive, so a new scroll is just the attribute item until the player
  right-clicks to enable it.
- **Shared cooldown**: `ItemCooldowns` keys by item, so the dash's 10-tick cooldown and the lasers'
  5-tick cooldown share one timer across both hands. If a main-hand dash should never delay an
  off-hand laser volley, the laser gate needs a player attachment instead.
- **Both hands at once**: the distinct modifier ids make the two attribute sets stack. If that is not
  wanted, gate one set on the other hand being empty, or accept it as a reward for the off-hand
  investment. Only the main-hand scroll gets the superhuman package; either hand can fire the distant
  lasers and shows the open-scroll layer.
- **Dash and lasers**: the dash hits within melee range, so it never satisfies the 6-block laser
  gate; a ranged hit while dashing still does. Worth confirming in play.
- **Aim assist window**: 20° is the spec's number; `TARGET_TTL` is 2 s and `TARGET_RANGE` is 32.
  The range covers the dash's full travel, but the assist only changes the direction, not the
  distance — a target 25 blocks away still eats a normal 10-tick dash. Widen the duration if the
  assist is meant to close long gaps.
- **Aim assist vs. wall**: `blockedByBlocks` is false, so a target behind a wall can glow and bend
  the dash — which then stops at the wall. Set it to true if the glow should mean "reachable".
- **Power and idle tuning**: `MAX_POWER = 4000`, `DRAIN_PER_TICK = 1` and `IDLE_TIMEOUT = 100` are
  first guesses. A fresh scroll starts empty, so the first enable needs Jizo or the spiritual
  effect/kill restore path; make the item start full if that gate is too harsh.

## 10. Playtest checklist

- Textures: the passive state draws the plain scroll icon and the closed scroll in both hands; the
  enabled state draws the old superhuman open-scroll icon, empty hands and the open layer in either
  hand.
- Attributes: the main-hand and off-hand tooltips show the four values, and the values change on
  switching hands. A scroll in each hand stacks as expected.
- Passive state: none of the active abilities fire, and right-click enables.
- Enabled upkeep: the spiritual bar drops by 1 per tick; the state returns to passive when the pool
  empties or after five seconds without enabling, dashing or damaging anything.
- Re-enable: right-click a passive scroll with power to enter the enabled state again; an empty
  scroll refuses with the no-power message.
- `BYPASS_COOLDOWN`: two clicks inside the target's i-frames both deal damage.
- Jump Boost II is permanent while enabled in the main hand; falling from a height deals no damage; a
  zombie's hit does not move the player.
- Knockback: a ground hit shoves hard, a sneaking hit launches up, an airborne hit slams down, and
  a dash hit snaps the target in front of the player and knocks it along the dash direction.
- Hit feedback: a melee hit plays the punch animation and sound at the victim's center. A dash hit
  also plays the smash animation above the punch and the smash sound at the victim.
- Knockback stun: a melee or dash hit stuns the target for 10 ticks, and an impact that fires the
  dust (a support block is found) stuns it again for 10.
- Knockback impact: a shoved target that hits a wall or the floor plays the mace-smash dust at the
  block it stopped against; a bounce or a target that slows to a near-stop drops its tracker and
  fires the dust once this tick's velocity dotted with the previous tick's falls below `0.3`.
- Impact cleanup: after the dust fires, no token is left on the player; a knockback with no valid
  target (dead, despawned) drops its tracker without a particle burst, and a tracker that never
  fires expires silently after 3 seconds of game time.
- Dash: right-click while enabled moves about three blocks on the first tick, hits every entity in
  the path once, does not hit allies, and respects its cooldown.
- Dash interrupt: a knockback during the dash ends it immediately, even while the player is still
  moving; the immunity ends with it, and a wall does the same.
- Dash immunity: a zombie hit or an arrow landing during the dash deals no damage; the same hit just
  after the dash ends does. A `/kill` still lands.
- Aim cache: enabled in the main hand makes the crosshair target glow orange; the glow and the assist
  survive a 2 s pause and are gone after it; an enabled off-hand scroll never glows.
- Dash aim: right-clicking with a target under the crosshair bends the dash onto it and turns the
  camera onto the same target; a target 30° off the view does neither while not sneaking.
- Sneak lock: with an enabled scroll in the main hand, sneaking keeps the camera on the cached
  target every tick, at any angle; letting go of sneak or losing the target releases the lock. Moving
  the mouse does not shake the locked view.
- Lasers: four orange beams appear at the four head offsets, converge on a victim more than 6 blocks
  away, take 5/5 ticks to open, deal 6, last 20 ticks and fade over 5. A second distant hit 5 ticks
  later starts a new set. A close melee hit fires no lasers, and the lasers themselves never start
  another set. Arrows and bullets do start a set.
- Dedicated server: the dash motion and the laser spawn behave the same as in single-player, and no
  selector packet is involved.
