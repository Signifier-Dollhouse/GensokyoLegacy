# Nitori's Mecha Bot — overview and implementation plan

This file replaces the removed prompt note as the single source of truth. Code keeps a pointer back
here with `@see "doc/design/boss/mecha_bot.md"`.

## Overview

A 3-phase boss with a GeckoLib model and animation, code and projectiles under
`content/entity/boss/mecha/`.

- **Phase 1** — 20 armor, 12 toughness (HP 300–200).
  - Floats 3–5 blocks off the ground: rises below 3, falls above 5.
  - After 100 cumulative explosion damage, stuns for 5 seconds. Damage is counted before armor
    reduction at the entry of `actuallyHurt`; the stun clears the sum, damage taken during the stun
    does not count toward the next one, and armor/toughness are halved while stunned.
  - Move 1: fires a spread of missiles, sometimes with a landmine. A landmine can be picked up and
    thrown again by a player, explodes on contact with a living entity (r=3), and at most 5 exist at
    once. It detonates on its own when more than 32 blocks from the boss.
  - Move 2: swings its arms at a player within 4 blocks.
  - Move 3: flies over the player and drops for area damage.
- **Phase 2** — 16 armor, 8 toughness (HP 200–100).
  - Hovers lower, 2–3 blocks off the ground; keeps the stun rules.
  - Inherits all moves, raises the landmine cap to 20, and always throws one landmine with a missile
    when under the cap.
  - Move 4: dashes at the player for melee damage, with a forcefield during the dash that halves
    all damage and makes knockback ineffective.
  - Moves 1–3 charge in half the time.
- **Phase 3** — no armor, forcefield always on (HP 100–0).
  - Walks on the ground unless the player is higher; no stun.
  - Inherits moves 1, 3 and 4, throws no landmines, and missiles leave lingering clouds of instant
    damage.

Move 1 may take various forms and behave slightly differently per phase. The boss has a dynamic
damage reduction of 10% per 2-second window. No summon method or loot.

Refinements agreed during implementation:

- Explosion damage does not charge the stun while the forcefield is up.
- Missiles explode on impact with r=2 and spare the boss and its allies.
- Landmines are owner-less explosions that hurt everyone, including the boss. They detonate on
  living-entity contact **or on damage** (arrows, explosions). The landmine item has `stacksTo(1)`
  so players cannot stockpile them.

## 1. Layout

```
content/entity/boss/mecha/
    package-info.java
    MechaBotEntity.java        boss: phases, hurt, movement, rig hooks
    MechaBotStateMachine.java  move FSM (attack selection + stage timing)
    MechaBotAnim.java          one-shot vocabulary / event ids
    MechaBotModel.java         DefaultedEntityGeoModel
    MechaBotRenderer.java      GeoEntityRenderer
    MechaMissile.java          homing projectile, area hit
    MechaLandmine.java         re-throwable contact mine
    MechaExplosion.java        shared radius damage / cloud helper
    handler/                   one MechaMoveHandler per move (hexbrew-style)
```

`boss/`, `boss/mecha/` and `handler/` are new packages; each gets a `package-info.java` with the two
null annotations. No spawn placement, spawn egg or summon method; loot is `EntityLootGen::noLoot`.

## 2. Base class and features

`MechaBotEntity extends DamageClampEntity implements GeoEntity` (not `YoukaiEntity`): it needs the
damage clamp and boss bar, but none of the youkai dialog/diet/module machinery. Indirectly this is
the `DamageRefactorEntity`/`PathfinderMob` stack, so `actuallyHurt` receives **raw** damage
(NeoForge's `LivingEntity.hurt` calls it before armor) — exactly what the stun rule needs.

Attributes (base, phase 1): health 300, armor 20, toughness 12, attack damage 10, movement speed
0.3, flying speed 0.4, follow range 64, knockback resistance 0.5.

Features: `markBoss().limit(10).dynamicReduction(40).maxSpeed(2.0)` — no `damageFilter()`, or
explosions would be filtered out before they can stun the boss. Effect immunity comes from
`markBoss()`, so the stun is a plain server-side tick counter, not `GLEffects.STUN`.

Dynamic reduction math (`DamageRefactorEntity.CombatData.update`): `cap = 1/limiter` of max health,
floor moves `cap/rate` per tick. `limit(10).dynamicReduction(40)` ⇒ cap 10% of max, floor drops
`0.25%/tick` = **10% per 40 ticks (2 s)**. Boss bar visibility is set by this entity when it has a
target (normally `YoukaiCombat` does that, which this entity does not have).

## 3. Phase transitions

`phase` 0/1/2 latches from HP and never goes back: `hp <= 200` ⇒ 1, `hp <= 100` ⇒ 2. Persisted with
`@SerialField`. On transition (and once after load via `needsAttributeSync`) rebase armor/toughness
with a single id-keyed permanent modifier (idempotent; no stale modifiers from earlier phases):

| Phase | HP      | Armor | Toughness | Hover band | Landmine cap | Charge time |
|-------|---------|-------|-----------|------------|--------------|-------------|
| 1     | 300–200 | 20    | 12        | y+3…y+5    | 5            | 1x          |
| 2     | 200–100 | 16    | 8         | y+2…y+3    | 20           | 0.5x (moves 1–3) |
| 3     | 100–0   | 0     | 0         | ground, or fly if player is higher | 0 | 1x (moves 1/3/4) |

`forcefield = (phase == 2) || (move == DASH && phase == 1)`: 50% damage reduction and no knockback
(`knockback()` early return). Damage halving writes `damageContainers.peek().setNewDamage(...)`
before `super.actuallyHurt` — the amount argument alone is not what `DamageRefactorEntity` reads.

## 4. Stun (phases 1–2)

`explosionSum` accumulates `amount` in `actuallyHurt` for `DamageTypeTags.IS_EXPLOSION`, **before**
armor and before forcefield halving. At 100: reset sum, `stunTicks = 100` (5 s), play stun anim.
While stunned no attack is chosen, incoming damage never adds to `explosionSum`, and the
armor/toughness modifier is replaced with half the current phase's values. On expiry, restore the
phase modifier. On entering phase 3, clear stun and sum. All fields are `@SerialField`.

## 5. Movement and distance keeping

Hover (phases 1–2): no gravity, downward `ClipContext` for the floor (same style as
`StrayFlyingMob.hoverStep`), stiffness toward the band centre, capped rise/fall. Phase 3 walks while
the player is level or below, and flies when the player is higher; the walk→flight transition plays
`fly_start`. Overrides `validateData()` speed cap via `grantOverspeed()` for dash/slam frames.

While `IDLE` the boss keeps station rather than homing (hysteresis on the mode):

| Player distance | Mode | Motion | Loop |
|-----------------|------|--------|------|
| > 14 | approach until ≤ 11 | toward player | `fly_front` |
| 10–14 | strafe like a skeleton | perpendicular, direction flips every 40–60 ticks | `fly_left` / `fly_right` |
| 6–10 | retreat until ≥ 13 | away from player | `fly_back` |
| ≤ 6 | melee approach | toward player; melee opens at 3 (hitbox reaches 4) | `fly_front` |

Phase 3 on the ground uses `walk` for these modes instead of the flight loops.

## 6. Move state machine

`MechaBotStateMachine` (`@SerialClass`, held by the entity as a `@SerialField final`), fields:
`Move move`, `int timer`, `int cooldown`, `boolean fired`, `boolean pendingLandmine`, `int burst`.
Every missile form is its **own** move with its own count, fan, speed and animation. Each move has
`CHARGE → ACT → RECOVER` stages encoded in `timer`. All three durations come from
`MechaAnimTiming`, a hardcoded table mirroring the sheet's `animation_length` values (seconds →
ticks, rounded up); a handler asks for the clips it actually plays. Phase differences come from the
same clips: `attack_knockback_start` is the minimum charge and phase 1 adds one loop of
`attack_knockback_starting`. Server-only, ticked from `aiStep`.

Like `HexBrew` holding a `HexBrewHandler`, each `Move` constant holds a stateless
`MechaMoveHandler`: `IdleHandler`, `MissileHandler` (parameterised by count/fan/speed/cloud/arm),
`SustainHandler`, `LandmineHandler`, `MeleeHandler`, `SlamHandler`, `DashHandler`, `StunHandler`.
The handler supplies `charge/act/recover`, `onStart/onTick/onEnd` and `motion`, and controls the
entity directly through public methods (`fireFan`, `swing`, `throwLandmine`, `slamStep`, ...). The FSM
owns only the countdown, move selection and the per-entity flags (`fired`, `burst`) the handlers
read through accessors — there is no per-move switch anywhere.

Durations in ticks, derived from the sheet's clip lengths (p2 uses the shorter start clip):

| Move | Charge | Act | Recovery | Effect |
|------|--------|-----|----------|--------|
| MISSILE_RIGHT / MISSILE_LEFT | 25 / 10 | 20 | 7 | p1; 3 missiles from one arm, 14° fan, speed 0.6, alternating side |
| MISSILE_ROCKET | 10 | 24 | 7 | p2; 4 tight rockets (8°), speed 0.95 |
| MISSILE_SUSTAIN | 21 | 28 | 17 | p2; opens `attack_sustainedfire` loop, fires 2 missiles every 7 act ticks with widening spread |
| MISSILE_CHEST | 25 | 7 | 7 | p3; 7 missiles in a 12° fan, speed 0.6, each leaves an instant-damage cloud |
| LANDMINE | 15 / 7 | 11 | 11 | p1–2; start → throw → return animation; one mine |
| SWING | 25 / 10 | 8 | 7 | p1–2; `attack_knockback_start` → looped wind-up in p1 → attack → return; hit **after** act |
| SLAM | 23 / 8 | 15 | 16 | fly over target on `fly_front`, drop at act end, radius-4 area damage |
| DASH | 8 | 15 | 7 | p2–3; forcefield charge on `fly_front`, one hit per target |
| STUN | – | – | – | 100 from `MechaBotEntity.stunTicks`, no attack |

Selection when `IDLE` and cooldown expired: dist ≤ 3 ⇒ SWING (p1–2) else DASH (p3); dist ≤ 14 ⇒
one of the phase's missile moves (occasionally DASH in p2–3); dist > 14 ⇒ SLAM. A missile move sets
`pendingLandmine` (always in p2, 50% in p1); after it finishes, a LANDMINE move follows immediately
if the cap allows. Base cooldown 60 ticks (40 in p2, 50 in p3), applied after recovery. Movement
during a move lives on the entity (`hover`, `slamStep`, `dashStep`) and reads `state.move()` /
`state.timer()`.

Move → animation:

| Move | Animation | Phases |
|------|-----------|--------|
| MISSILE_RIGHT / MISSILE_LEFT | `attack_onlyrightarm` / `attack_onlyleftarm` | 1 |
| MISSILE_ROCKET / MISSILE_SUSTAIN | `attack_rocket` / `attack_sustainedfire` (+ start/end) | 2 |
| MISSILE_CHEST | `attack_chest` | 3 |
| LANDMINE | `attack_throwing_start` → `attack_throwing` → `attack_throwing_end` | 1–2 |
| SWING | `attack_knockback_start` (+ looped `attack_knockback_starting` in p1) → `attack_knockback` → `attack_knockback_end` | 1–2 |
| SLAM / DASH | flight loop `fly_front` — no dedicated attack clip | all / 2–3 |

## 7. Projectiles

**MechaMissile** (`ThrowableProjectile`, `ItemSupplier`, `IEntityWithComplexSpawn` not needed):
spawned with owner, target UUID and speed; gentle homing toward the target for its lifetime, dies on
block/entity impact. On hit: radius-2 explosion via `MechaExplosion`; in p3 also spawn an
`AreaEffectCloud` with `MobEffects.HARM` (instant damage), duration 200, radius 2. Rendered by
`ThrownItemRenderer` as a vanilla fire charge until a missile item exists.

**MechaLandmine** (`ThrowableProjectile`, `ItemSupplier`): rendered as a kappa bento until a mine
item exists; right-clicking a grounded mine gives one `MechaLandmineItem` (stacksTo(1)), and
right-clicking that item throws a new mine. Armed after 20 ticks;
contact with any living entity or any damage (arrows, explosions) ⇒ owner-less radius-3 explosion
that hurts everyone including the boss. Auto-explode when farther than 32 blocks from the owner.
The boss counts live mines and refuses new ones at the phase cap (5 / 20 / 0); owner UUID, arming
and lifetime are saved to NBT.

**MechaExplosion**: one helper around `ExplosionHandler.explode(new BaseExplosion(...))` with a
`ModExplosionContext` that spares the owner and allied entities (copy of `ExplosiveHandler` in
`content/item/hexbrew`, parameterised by radius and damage source).

## 8. Animation rig

Provided assets are installed as `geo/mecha.geo.json`, `animations/mecha.animation.json` and
`textures/geo/mecha_phase_{1,2,3}.png` (one rig and animation sheet, one texture per phase selected
from the synced phase). The rig has no `Head` bone, so `DefaultedEntityGeoModel` is built without
head turning.

**Keeping the timing table in sync:** clip lengths are hardcoded in `MechaAnimTiming` rather than
read from the JSON at runtime. When a clip's `animation_length` in `mecha.animation.json` changes,
update its entry there too (ceil of seconds × 20); the FSM's charge/act/recover and the held-pose
release timer both come from that table.

Loops (`EntityDataAccessor<Byte> DATA_LOOP`): `idle`, `walk`, `fly_front` (hover, drop and dash),
`fly_left` / `fly_right` (strafe), `fly_back` (retreat), `attack_sustainedfire` (phase 2 sustained
fire), `wrong` (stun hold). One-shots use finite clips, except the four held transitions
`fly_start`, `wrong_start`, `wrong_end` and `fall_end`: a server-side timer broadcasts `STOP_EVENT`
(121) so the client calls `stopTriggeredAnim` and the loop takes its bones back.

Boss implements `GeoEntity` directly (not `GeoYoukaiAnim`, whose vocabulary is dialog/skill slots and
which casts to `YoukaiEntity`). Two controllers: `main` (loop chosen from phase/move) and
`one_shot` (triggerables for the enum). Server broadcasts `100 + ordinal` as an entity event;
client `handleEntityEvent` calls `triggerAnim`. Renderer is a plain `GeoEntityRenderer`.

## 9. Registration and lang

Three entries in `GLEntities`: `MECHA_BOT` (MobCategory.CREATURE, `.attributes(MechaBotEntity::createAttributes)`,
`.renderer(...)`, `.loot(noLoot)`), `MECHA_MISSILE` and `MECHA_LANDMINE` (MobCategory.MISC, small
hitboxes, `.renderer(ThrownItemRenderer::new)`). One item in `GLItems`: `MECHA_LANDMINE_ITEM` with
`stacksTo(1)`; right-clicking a grounded mine gives that item, and
right-clicking the item throws a new mine. English names are generated from the registry names by
Registrate; zh_cn strings go in the split `src/test/resources/.../zh_cn/items.json` and are merged
into `src/main/resources/.../zh_cn.json` with `organize.ResourceOrganizer`.

## 10. Build order

1. packages + `MechaBotAnim` + `MechaBotStateMachine`
2. `MechaBotEntity` (attributes, phases, stun/hurt, movement, rig, target/boss bar)
3. model/renderer, projectiles, explosion helper
4. registration + lang (including the single-use landmine item)
5. install the provided model/animation/textures, `./gradlew build`, then tune constants in-game.
