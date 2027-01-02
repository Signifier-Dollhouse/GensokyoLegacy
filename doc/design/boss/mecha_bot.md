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
  - Move 3: flies over the player and pauses for 1 s (20 ticks) before dropping for area damage;
    it can also be picked as a ranged attack at 10%.
- **Phase 2** — 16 armor, 8 toughness (HP 200–100).
  - Hovers lower, 2–3 blocks off the ground; keeps the stun rules.
  - Inherits all moves, raises the landmine cap to 20, and always throws one landmine with a missile
    when under the cap.
  - Move 4: dashes at the player for melee damage, with a forcefield during the dash that halves
    all damage and makes knockback ineffective. The dash breaks blocks with explosion resistance
    ≤ 4 along its path.
  - Moves 1–3 charge in half the time; slam pauses 0.7 s (14 ticks) before dropping, and slam can
    be picked by the ranged attack roll at 20%.
- **Phase 3** — no armor, forcefield always on (HP 100–0).
  - Lands when the player is within 5 blocks and takes off beyond 7; no stun.
  - Inherits moves 1, 3 and 4; its melee is a headbutt instead of the swing, slam pauses 0.5 s
    (10 ticks) before dropping and ranged selection picks slam at 30%. Instead of a single landmine,
    it has a second ranged move that throws a volley of 4–8 landmines scattered around the player
    (gaussian yaw/pitch/speed variation on the base aim, cap 20); its dash also breaks blocks with
    explosion resistance ≤ 4.

Move 1 may take various forms and behave slightly differently per phase. The boss has a dynamic
damage reduction of 10% per 2-second window. No summon method or loot.

Refinements agreed during implementation:

- Explosion damage does not charge the stun while the forcefield is up.
- Missiles explode on impact with r=2 and spare the boss and its allies, unless the missile has
  flown for 2 seconds (40 ticks), after which its blast can hurt the boss as well. A missile shot
  down by a player spares that player and destroys other missiles in its blast radius.
- Landmines are owner-less explosions that hurt everyone, including the boss. They detonate on
  living-entity contact **or on damage** (arrows, explosions). The landmine item has `stacksTo(1)`
  so players cannot stockpile them.

## 1. Layout

```
content/entity/boss/mecha/
    package-info.java
    MechaBotEntity.java        boss: serialized state, synced accessors, vanilla overrides
    MechaBotStateMachine.java  move FSM (attack selection + stage timing)
    MechaBotModel.java         DefaultedEntityGeoModel
    MechaBotRenderer.java      GeoEntityRenderer
    MechaExplosion.java        shared filtered explosion helper
    impl/                      entity facets (default-method interfaces over the one entity)
        MechaBotBaseImpl.java  typed asMecha() self
        MechaBotHurt.java      phases, stun, forcefield, attributes
        MechaBotMovement.java  hover, landing, distance keeping, attack motion; Loop enum
        MechaBotCombat.java    targeting, missiles, landmines, melee, slam, dash hit
        MechaBotRig.java       GeckoLib controllers, loops, one-shot events
        MechaActionController.java  per-entity action queue and playback clock
        MechaPoseBlender.java  per-channel transitions after GeckoLib samples both controllers
        MechaBotMoveState.java transient movement memory
        MechaBotAnim.java      one-shot vocabulary / event ids
        MechaAnimTiming.java   clip-length timing table
    handler/                   one MechaMoveHandler per move (hexbrew-style)
    projectile/                missile and landmine entities, missile model/renderer
```

All packages here get a `package-info.java` with the two null annotations. No spawn placement,
spawn egg or summon method; loot is `EntityLootGen::noLoot`.

## 2. Base class and features

`MechaBotEntity extends DamageClampEntity` (not `YoukaiEntity`): it needs the damage clamp and
boss bar, but none of the youkai dialog/diet/module machinery. Indirectly this is the
`DamageRefactorEntity`/`PathfinderMob` stack, so `actuallyHurt` receives **raw** damage
(NeoForge's `LivingEntity.hurt` calls it before armor) — exactly what the stun rule needs.

There is a single concrete entity level, so the facets follow the youkai impl pattern rather than
the doll's two-class split: `MechaBotEntity` implements `MechaBotHurt`, `MechaBotMovement`,
`MechaBotCombat` and `MechaBotRig`, each extending `MechaBotBaseImpl` (`asMecha()`). Facets hold
default methods and reach shared state through the entity's accessors; fields stay on the entity
(serialized `phase`/`stunTicks`/`explosionSum`/`state`, synced `DATA_*`, hit sets, `GeoEntity`
cache). `MechaBotRig` extends `GeoEntity`, so the entity implements it through that facet; the
vanilla overrides (`tick`, `aiStep`, `actuallyHurt`, `die`, `knockback`, `handleEntityEvent`, ...)
stay on the entity and delegate. Transient movement state lives in `MechaBotMoveState`.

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
| 3     | 100–0   | 0     | 0         | lands within 9, flies beyond 12 | 20 (group volleys only) | 1x (moves 1/3/4) |

`forcefield = (phase == 2) || (move == DASH && phase == 1)`: 50% damage reduction and no knockback
(`knockback()` early return). Damage halving writes `damageContainers.peek().setNewDamage(...)`
before `super.actuallyHurt` — the amount argument alone is not what `DamageRefactorEntity` reads.

## 4. Stun (phases 1–2)

`explosionSum` accumulates `amount` in `actuallyHurt` for `DamageTypeTags.IS_EXPLOSION`, **before**
armor and before forcefield halving. At 100: reset sum, `stunTicks = 100` (5 s), play stun anim.
While stunned no attack is chosen, incoming damage never adds to `explosionSum`, the bot free-falls
to the ground under gravity instead of hovering, and the armor/toughness modifier is replaced with
half the current phase's values. On expiry, restore the
phase modifier, and retreats from the target for 2 seconds (40 ticks). On entering phase 3, clear
stun and sum. All fields are `@SerialField`.

## 5. Movement and distance keeping

Hover (phases 1–2): no gravity, downward `ClipContext` for the floor (same style as
`StrayFlyingMob.hoverStep`). Height is measured from `max(groundBelow(), target.getY())` and follows a
min/mid/max band with hysteresis: below min rise until mid, above max fall until mid, otherwise hold
near mid. The bands are 3-4-5 in phase 1 and 2-2.5-3 in phase 2. Overrides `validateData()` speed cap
via `grantOverspeed()` for dash/slam frames.

Fly/land mode uses distance hysteresis: within 5 blocks the bot switches to landed mode and only
takes off again once the player is beyond 7 in phases 1–2, or within 9 / beyond 12 in phase 3.
While landed it walks on the ground, and landing still requires the ground below to match the player's level (`canLandAt`),
otherwise the bot descends toward the player without committing to the ground. The takeoff transition
plays `fly_start` while idle. On level ground, `landWith` keeps vanilla's downward velocity. A zero
vertical velocity prevents the next collision from establishing `onGround`, alternating `walk` and
`fly_front` every tick and restarting the main controller's five-tick transition.

While `IDLE` the boss keeps station rather than homing. Mode is melee while landed and no retreat is
active, otherwise ranged; each mode has its own min/mid/max band, with the same retreat-to-mid /
advance-to-mid hysteresis:

| Mode | Band (min-mid-max) | Behaviour |
|------|--------------------|-----------|
| ranged | 11-12-13 | approach past 13, retreat inside 11, hold in between |
| melee | 3.5-3.7-4 | approach past 4, retreat inside 3.5, hold in between |

Melee mode lands when its ground matches the player's, else merely descends toward the player's
level; `canLandAt` allows a landing only when the ground below is within 2 blocks of the player's
feet.
Melee and dash approach the same way during their charge, and the swing waits until the boss is low
enough to connect. `fall_*` clips belong to SLAM; the dash tells with `fly_start`.

While landed, the boss uses `walk` in all phases instead of the flight loops. The boss has no look
goal, so `aiStep` explicitly calls `lookAt(Anchor.EYES, target.getEyePosition())` each tick to face
the current target; without it the rig keeps its default rotation.

## 6. Move state machine

`MechaBotStateMachine` (`@SerialClass`, held by the entity as a `@SerialField final`), fields:
`Move move`, `int timer`, `int cooldown`, `boolean fired`, `boolean actEnded`,
`boolean pendingLandmine`, `int burst`.
Every missile form is its **own** move with its own count, fan, speed and animation. Each move has
`CHARGE → ACT → RECOVER` stages. The server ticks the FSM from `aiStep`. At selection, the handler
uses the current phase and `MechaAnimTiming` to set the total duration. During the move the charge is
`duration - act - recover`, so crossing an HP threshold cannot move a scheduled animation or shot.
The missile charge uses the knockback timings as a budget; its firing clip can start during that charge.

Like `HexBrew` holding a `HexBrewHandler`, each `Move` constant holds a stateless
`MechaMoveHandler`: `IdleHandler`, `MissileHandler` (parameterised by fire ticks/fan/speed/homing/arm),
`BulletHandler` (fire ticks, bullets per tick, fan, arm), `SustainHandler`, `LandmineHandler`
(single or volley), `MeleeHandler`, `HeadbuttHandler`, `SlamHandler`, `DashHandler`, `StunHandler`.
The handler supplies `charge/act/recover`, `onStart/onTick/onActEnd/onEnd` and `motion`, and controls
the entity directly through public methods (`fireMissile`, `fireSustainShot`, `swing`, `throwLandmine`,
`slamStep`, ...).
The FSM owns only the countdown, move selection and the per-entity flags (`fired`, `actEnded`,
`burst`) the handlers read through accessors — there is no per-move switch anywhere.

Fixed ACT durations in ticks, derived from the sheet's clip lengths (p2 uses the shorter start clip):

| Move | Charge | Act | Recovery | Effect |
|------|--------|-----|----------|--------|
| MISSILE_RIGHT / MISSILE_LEFT | 25 | 20 | 7 | p1; 3 straight bullets from one arm fired together, 10° fan, speed 1.2, alternating side; clip starts at tick 11, fire at clip tick 14 (elapsed 25; Effect flare 0.7083–0.8333 s) |
| MISSILE_ROCKET | 10 | 24 | 7 | p2; 4 homing rockets, 15° fan, speed 0.6; clip starts at tick 0, fire at clip ticks 14–17 (elapsed 14–17; Effect flare 0.7083–0.875 s) |
| MISSILE_SUSTAIN | 21 | 28 | 17 | p2; start clip then two `attack_sustainedfire` cycles, streams 8 straight bullets always aimed at the player, speed 1.2; fire at elapsed 21/24/28/32/34/38/42/45 (the 4 Light_01/02 flashes per 0.6667 s loop, twice); outro starts at tick 47 |
| MISSILE_CHEST | 25 | 7 | 7 | p3; 7 homing missiles, 10° fan, speed 0.6; clip starts at tick 23, fires one per tick at clip ticks 2–8 (elapsed 25–31; guns fully extended at 0.0833 s, retract from 0.2083 s) |
| BULLET_CHEST | 25 | 7 | 7 | p3; same `attack_chest` clip and fire ticks as MISSILE_CHEST, but fires 3 straight bullets per tick at 10° fan around the player, speed 1.2; the middle bullet re-aims at the player every tick |
| LANDMINE | 15 / 7 | 11 | 11 | p1–2; start → throw → return animation; one mine; throw at clip tick 4 (elapsed 19 in p1, 11 in p2); phase 2 plays the start clip at 15/7 speed |
| LANDMINE_GROUP | 0 | 9 | 0 | p3; `attack_landmine`; throws 4–8 mines at clip tick 6, each with gaussian yaw (±10°) / pitch (±5°) / speed (±15%, clamped to 2σ) around the aim at the player |
| SWING | 25 / 10 | 8 | 7 | p1–2; `attack_knockback_start` → looped wind-up in p1 → attack → return; hit once landed, then 20 ticks of retreat |
| HEADBUTT | 15 | 7 | 20 | p3; `attack_headbutt_start` → `attack_headbutt` → `attack_headbutt_end`; hit once landed, then 20 ticks of retreat |
| SLAM | 23 / 8 | landing over target (cap 40) | 23 | fly over target at speed 2, hover in place for 1 / 0.7 / 0.5 s (20 / 14 / 10 ticks) once within the dive range with the aim point locked, then dive from 1 with 0.3 acceleration, 1.5x attack damage to entities in radius 4, mace-smash particles + strength-3 knockback on landing |
| DASH | 8 | eye-to-eye within 1.5 blocks in 3D (cap 40) | 7 | p2–3; forcefield charge on `fly_front`, one hit per contact; clears blocks with explosion resistance ≤ 4 in the swept lane |
| STUN | – | – | 40 | 100 from `MechaBotEntity.stunTicks`, no attack; then 2 s retreat |

SLAM and DASH have no fixed ACT length: the handler's `actDone` ends it once the boss has reached
the target, and `actTimeout` caps the chase at 40 ticks for both. For SLAM the 40-tick cap only
applies until the aim point is locked; after locking the pause and dive always finish (the FSM's
hard cap adds the longest pause plus a 20-tick dive margin so the FSM never cuts a locked dive short).
DASH locks its direction at the
start of ACT, so a moving player can dodge it instead of pulling the dash along. SLAM likewise locks
its aim point when the hover delay starts, so the player can leave the landing spot during the delay.
Either way the FSM fires `onActEnd`
and plays the clip-derived recovery; a missing target ends ACT at once. SLAM's blast only happens
when the boss actually lands (`onGround()`), so a timed-out airborne pass deals no damage. DASH hits
within 3 blocks in 3D on each new contact, so a knocked-away target can be hit again when caught.
Each successful dash hit flashes the scroll's white `DEVIL_SCROLL_PUNCH` ring once at the center
of the target's bounding box before knockback. The swing, dash and slam all knock back at strength 3 with
a 0.4 upward pop. The swing hits within 4 blocks. The swing, dash and slam all start the 20-tick
retreat when their ACT ends (including a timed-out airborne slam), overriding the move's motion so
the boss backs off instead of standing over the player.
Both `approachStep` and the default `hoverToward` used by the missile moves stop closing in when
the target is within 3.5 blocks. Rockets and chest missiles fire one projectile per tick along
animation-derived offsets; the arm shots and each chest bullet tick fire their whole fan at once.
SLAM and DASH bypass vanilla's
9% air friction per tick so their set velocities are the ones actually travelled.

Selection when `IDLE`: dist ≤ 4 ⇒ SWING (p1–2, or DASH at 30% in p2) / HEADBUTT (p3); 4 < dist ≤ 6 ⇒ DASH
(p2–3); dist ≤ 16 ⇒ one of the phase's ranged moves (p1/2 missile moves, p3 chest bullet/missile
or landmine volley), or DASH at 25% in p2–3; dist > 16 ⇒ SLAM at 25% when the player is grounded, otherwise a
ranged move. When the player is more than 24 blocks away, SLAM is chosen unconditionally (ignoring
cooldown, retreat and grounding). Every `randomRangedAttack` roll first picks SLAM at
10% / 20% / 30% (p1/p2/p3) when the player is grounded. Pending single landmine follow-ups are phases 1–2 only; phase 3's
`LANDMINE_GROUP` is a standalone ranged move and is skipped when fewer than 4 slots remain under
the cap; when chest is rolled it picks `MISSILE_CHEST` or `BULLET_CHEST` by coin. The cooldown gates ranged moves and SLAM only:
SWING, HEADBUTT and DASH can start at any time, including mid-range (1% per tick during cooldown, since the
roll repeats every tick). While the 20-tick post-melee retreat is active no move is selected normally,
but a melee SWING or HEADBUTT may start once the retreat is halfway done (10 ticks remaining) when
the target is still within 4 blocks; the remaining retreat ticks run as the swing's charge. A missile move sets
`pendingLandmine` (always in p2, 50% in p1); after it finishes, a LANDMINE move follows immediately
if the cap allows. Base cooldown 60 ticks (40 in p2, 50 in p3), applied after recovery. Movement
during a move lives on the entity (`moveIdle`, `hover`, `slamStep`, `dashStep`) and reads
`state.move()` / `state.timer()`. Missile moves use `moveIdle` to hold the ranged band while firing;
DASH, SWING and HEADBUTT use `approachStep`, which suspends the hover band near the player so the charge and
the sweep can connect instead of skimming overhead. The debug glasses show the synced FSM state
(move, stage, timer, cooldown, retreat, act-end flag) and the two GeckoLib controller animations.

Move → animation:

| Move | Animation | Phases |
|------|-----------|--------|
| MISSILE_RIGHT / MISSILE_LEFT | `attack_onlyleftarm` / `attack_onlyrightarm` | 1 |
| MISSILE_ROCKET / MISSILE_SUSTAIN | `attack_rocket` / `attack_sustainedfire` (+ start/end) | 2 |
| MISSILE_CHEST / BULLET_CHEST | `attack_chest` | 3 |
| LANDMINE | `attack_throwing_start` → `attack_throwing` → `attack_throwing_end` | 1–2 |
| LANDMINE_GROUP | `attack_landmine` | 3 |
| SWING | `attack_knockback_start` (+ looped `attack_knockback_starting` in p1) → `attack_knockback` → `attack_knockback_end` | 1–2 |
| HEADBUTT | `attack_headbutt_start` → looped `attack_headbutt` → `attack_headbutt_end` | 3 |
| SLAM / DASH | flight loop `fly_front` — no dedicated attack clip | all / 2–3 |

### 6.1 State machine per phase

Rendered copies of the three diagrams below are committed next to this file as
`mecha_bot_state_machine_phase_{1,2,3}.{svg,png}` (exported with Kroki from the Mermaid sources).

`IDLE` is the only decision state; its distance-keeping modes are shown as sub-states. Every attack
state runs `CHARGE → ACT → RECOVER` (SLAM/DASH's ACT ends on its own condition), then returns to `IDLE` and
waits out the phase's cooldown (60 / 40 / 50 ticks). HP thresholds latch mid-move: the current move
finishes, but the next selection uses the new phase's table. Stun interrupts any move immediately.

**Phase 1** (HP 300–200, armor 20/12, cap 5, cooldown 60). No forcefield yet, and damage taken
while stunned never charges the next stun:

```mermaid
stateDiagram-v2
    direction LR
    [*] --> IDLE
    IDLE --> APPROACH: dist > 14, until <= 11
    APPROACH --> IDLE: dist <= 11
    IDLE --> RETREAT: 6 < dist < 10, until >= 13
    RETREAT --> IDLE: dist >= 13
    IDLE --> STRAFE: 10 <= dist <= 14
    STRAFE --> IDLE: distance changed
    IDLE --> CLOSE_IN: dist <= 6
    CLOSE_IN --> IDLE: dist > 6
    IDLE --> SWING: ready & dist <= 4 (p1-2, 70%)
    IDLE --> MISSILE_RIGHT: ready & 4 < dist <= 16 (coin)
    IDLE --> MISSILE_LEFT: ready & 4 < dist <= 16 (coin)
    IDLE --> SLAM: ready & dist > 16 (25%, grounded)
    MISSILE_RIGHT --> LANDMINE: cap ok & 50% chance
    MISSILE_LEFT --> LANDMINE: cap ok & 50% chance
    SWING --> IDLE: cooldown
    MISSILE_RIGHT --> IDLE: no mine / cooldown
    MISSILE_LEFT --> IDLE: no mine / cooldown
    LANDMINE --> IDLE: cooldown
    SLAM --> IDLE: cooldown
    IDLE --> STUN: 100 raw explosion damage
    SWING --> STUN: 100 raw explosion damage
    MISSILE_RIGHT --> STUN: 100 raw explosion damage
    SLAM --> STUN: 100 raw explosion damage
    STUN --> IDLE: 100 ticks, armor halved meanwhile
```

**Phase 2** (HP 200–100, armor 16/8, cap 20, cooldown 40):

```mermaid
stateDiagram-v2
    direction LR
    [*] --> IDLE
    IDLE --> APPROACH: dist > 14, until <= 11
    APPROACH --> IDLE: dist <= 11
    IDLE --> RETREAT: 6 < dist < 10, until >= 13
    RETREAT --> IDLE: dist >= 13
    IDLE --> STRAFE: 10 <= dist <= 14
    STRAFE --> IDLE: distance changed
    IDLE --> CLOSE_IN: dist <= 6
    CLOSE_IN --> IDLE: dist > 6
    IDLE --> SWING: ready & dist <= 4 (p1-2, 70%)
    IDLE --> DASH: ready & 4 < dist <= 16 (25%)
    IDLE --> MISSILE_ROCKET: ready & 4 < dist <= 16 (coin)
    IDLE --> MISSILE_SUSTAIN: ready & 4 < dist <= 16 (coin)
    IDLE --> SLAM: ready & dist > 16 (25%, grounded)
    MISSILE_ROCKET --> LANDMINE: always, if cap ok
    MISSILE_SUSTAIN --> LANDMINE: always, if cap ok
    SWING --> IDLE: cooldown
    DASH --> IDLE: cooldown
    MISSILE_ROCKET --> IDLE: cooldown
    MISSILE_SUSTAIN --> IDLE: cooldown
    LANDMINE --> IDLE: cooldown
    SLAM --> IDLE: cooldown
    IDLE --> STUN: 100 raw explosion damage
    DASH --> IDLE: forcefield up — no stun charge
    note right of STUN
        Forcefield only during DASH: explosion
        damage then never charges the stun.
    end note
```

**Phase 3** (HP 100–0, no armor, permanent forcefield, no single landmines, cooldown 50):

```mermaid
stateDiagram-v2
    direction LR
    [*] --> IDLE
    IDLE --> APPROACH: dist > 14, until <= 11
    APPROACH --> IDLE: dist <= 11
    IDLE --> RETREAT: 6 < dist < 10, until >= 13
    RETREAT --> IDLE: dist >= 13
    IDLE --> STRAFE: 10 <= dist <= 14
    STRAFE --> IDLE: distance changed
    IDLE --> CLOSE_IN: dist <= 6
    CLOSE_IN --> IDLE: dist > 6
    IDLE --> HEADBUTT: ready & dist <= 4
    IDLE --> DASH: ready & 4 < dist <= 6
    IDLE --> MISSILE_CHEST: ready & 4 < dist <= 16 (coin, or no mine room)
    IDLE --> BULLET_CHEST: ready & 4 < dist <= 16 (coin, or no mine room)
    IDLE --> LANDMINE_GROUP: ready & 4 < dist <= 16 (coin, cap >= 4)
    IDLE --> DASH: ready & 4 < dist <= 16 (25%)
    IDLE --> SLAM: ready & dist > 16 (25%, grounded) or ranged roll (30%, grounded)
    HEADBUTT --> IDLE: cooldown
    DASH --> IDLE: cooldown
    MISSILE_CHEST --> IDLE: cooldown
    BULLET_CHEST --> IDLE: cooldown
    LANDMINE_GROUP --> IDLE: cooldown
    SLAM --> IDLE: cooldown
    note right of IDLE
        No stun. Lands within 5 blocks, takes
        off beyond 7. Dash breaks soft blocks.
    end note
```

## 7. Projectiles

**MechaBulletEntity** (plain `ItemBulletEntity`, danmaku): the straight shots of `MISSILE_RIGHT`,
`MISSILE_LEFT`, `MISSILE_SUSTAIN` and `BULLET_CHEST`, fired at speed 1.2 with lifetime 100 and 6 damage. It carries
the hidden `MECHA_BULLET` `DanmakuItem` stack, whose `MechaBulletItem` uses the existing
`ItemModelProjectileType` (spin 0) to draw `models/custom/mecha_bullet.json` from
`textures/item/boss/mecha_bullet.png`. The model is authored in the item renderer's layout: bounds
`[8,5,7]..[8,11,9]`, pivoted at `[8,8,8]`, with the two elements rotated around Y by ±45° and face
UVs/rotations adjusted so it lies along the flight line. The entity is rendered by the existing
`NoFadeBulletRenderer`, so the bullet never fades with distance. It is neither explosive nor
attackable: the plain base entity is unpickable and its `hurt` returns false, so players and arrows
cannot destroy it. `MiscEventHandlers.onPhysicalDanmakuDamage` recognizes the `MECHA_BULLET` bullet in
`DanmakuDamageEvent` and replaces its source with `physical_danmaku`: the danmaku damage type without
the magic tag (still bypassing armor and cooldown). The entity has no custom class and no
animations.

**MechaMissile** (`ThrowableProjectile`, `GeoEntity`): fired only by the homing moves
(`MISSILE_ROCKET`, `MISSILE_CHEST`), always with a living target and speed 0.6, and homes gently
toward it for the projectile's lifetime. On hit: radius-2 explosion via `MechaExplosion`. A `hurt`
override lets the missile be shot or swatted out of the air — any attack detonates it like an
impact. The attacker from the damage source is spared by that blast, which also destroys other
`MechaMissile`s in range when a player did the shooting, and its damage source names that player as
both direct and causing entity so the damage counts as player-caused; a chain blast inherits the
original player, so missiles killed by it count as player-killed too and keep chaining while
sparing the player. Once `tickCount` reaches
40 (2 seconds in flight), the missile's blast may hurt the boss owner as well, while still sparing
its other allies. It is made pickable so player attacks and arrows can target it, while its own
collision filter ignores projectiles so homing missiles pass through each other. Rendered by
`MechaMissileRenderer` with its own rig and texture; the projectile has no animations. The rig's nose
is modelled along -Z, so the renderer aims it from the projectile's synced yaw/pitch (vanilla only
rotates living entities for GeckoLib).

**MechaLandmine** (`ThrowableProjectile`, `ItemSupplier`): rendered by `MechaLandmineRenderer` from the
item's `models/block/mecha_landmine` model — the supplied asset is a block model, not a GeckoLib rig.
The renderer draws it world-aligned and flat instead of using vanilla's camera-facing thrown-item
billboard, and landing places the entity base on the block top.
The model's texture `item/mecha_landmine` is a 2-frame strip whose `.mcmeta` alternates the two
frames every 10 ticks, so the mine animates on its own. The mine overrides
`isPickable()` to true so client right-click rays reach `interact`: right-clicking a landed mine
gives one `MechaLandmineItem` (stacksTo(1)), and right-clicking that item throws a new mine. Only an
upward-facing block impact counts as landing,
which zeroes motion and gravity and syncs the settled flag; a settled mine is still polled for
walk-ins because it has no motion left for the hit callback.
The boss throws it from in front of its hull on a shallow arc (1.1 horizontal, 0.25 up) — a steep
throw trips the 32-block auto-blast almost instantly. Phase 3's group throw aims at the player once
and launches 4–8 mines with gaussian yaw/pitch/speed offsets on that base aim. Armed after 3 ticks when thrown by a player, 10 ticks when thrown by the boss; an armed mine detonates
on contact with any living entity or any damage (arrows, explosions) in an owner-less radius-3 blast
that hurts everyone including the boss, but **allies (including the owner) can only trigger it after
it has landed**; enemies can trigger it in flight. Auto-explode when farther than 32 blocks from the
owner. The boss counts live mines and refuses new ones at the phase cap (5 / 20 / 20); owner UUID,
arming, landed state and lifetime are saved to NBT.

**MechaExplosion**: a filtered blast helper (no block damage) that applies the vanilla exposure
damage formula and knockback only to entities its predicate allows, then sends the vanilla
`ClientboundExplodePacket` for particles and sound. Missile blasts spare the owner, its allies and
mines, spare the player who destroyed the missile, chain into other missiles for player kills, and
allow hurting the owner once the missile is 40 ticks old; the slam does not use an explosion at all
(1.5x attack damage in radius 4 with a mace-smash particle burst); only a landmine's own blast hurts
everyone and chains into other mines. `MechaExplosion`
implements this itself because l2library's `ModExplosionContext.hurtEntity` hook is not called by
the vanilla `Explosion.explode()` path.

## 8. Animation rig

Provided assets are installed as `geo/mecha.geo.json`, `animations/mecha.animation.json` and
`textures/geo/mecha_phase_{1,2,3}.png` (one rig and animation sheet, one texture per phase selected
from the synced phase). The rig has no `Head` bone, so `DefaultedEntityGeoModel` is built without
head turning.

**Keeping the timing table in sync:** clip lengths and release frames are hardcoded in
`MechaAnimTiming` rather than read from the JSON at runtime. When a clip's `animation_length` in
`mecha.animation.json` changes, update its entry there too (ceil of seconds × 20); the FSM's
charge/act/recover and the held-pose release timer both come from that table. Round the first
visible `Effect.scale` frame to the nearest tick for single shots and throws. For sustained fire,
add the intro, complete cycles and the current `Light_01` or `Light_02` flash in seconds before
rounding once. `Light_01` is on the negative X side of the rig, matching `MISSILE_P1_RIGHT`.
Both cycles explicitly use `PLAY_ONCE` because the sheet loops. Its last key switches back to
`Light_01` for the next cycle. Start the outro at tick 47, just before that key at 47.502, to
avoid a ninth flash on high frame rates. The move still reserves its full 66 ticks.

The boss implements `GeoEntity` directly. Its `main` controller keeps playing the movement loop
(`idle`, `walk`, `fly_front`, `fly_left`, `fly_right`, `fly_back`) or the stunned pose. It blends
over five ticks; `DATA_LOOP` selects the movement loop, and `SLAM` / `DASH` both ride `fly_front`.
The start + loop clip sets no longer need their own loop entries: `MISSILE_P2_SUSTAIN_START`,
`MELEE_START`, `HEADBUTT_START` and `STUN_START` each hold two clips in `MechaBotAnim`.
`MISSILE_P2_SUSTAIN_START` plays the start clip once then two `PLAY_ONCE` cycles of
`attack_sustainedfire`; `MELEE_START`, `HEADBUTT_START` and `STUN_START` play the start clip once
then loop the second until the next event replaces them (`MELEE_ATTACK` then `MELEE_END`,
`HEADBUTT_END`, `STUN_END`). The single-clip group landmine (`LANDMINE_GROUP`, `attack_landmine`)
is an ordinary finite one-shot.

The server sends `100 + ordinal` to trigger a `MechaBotAnim` on `one_shot`.
GeckoLib's built-in transition waits at frame zero, so `MechaActionController` uses zero transition
ticks and starts the action immediately. GeckoLib 4.9.6 resets its clock again on the first running
frame. The controller skips that second reset and advances the offset by the exact previous clip
length between queued stages, preserving fractional ticks. A real loop can still restart.

The throw wind-up, throw and melee strike hold their last frame until the next action event.
For example, the 10.834-tick throw must keep the arm raised until tick 11. Otherwise a render frame
can show the flight loop in that gap. The melee hit still depends on height. Only `onActEnd`
triggers the return, at tick 33 in phase 1 or 18 in phase 2. The swing begins at tick 25 or 10.
The headbutt follows the same split: `attack_headbutt` plays through ACT and `attack_headbutt_end`
starts on `onActEnd` at tick 22. Stun explicitly plays `wrong_start` once, overriding its hold flag so the queue can advance to
`wrong`. Entering phase 3 also releases a stun. If this interrupts `wrong_start`, recovery blends
from the partial pose. Only the full `wrong` pose matches `wrong_end`. Death holds `fall_end` until removal.

The server replaces any pending release when it starts an action. Takeoff can only start while
idle with no timed hold. Releases identify their trigger by name, even for the two actions sharing
`fly_start`. Takeoff uses event 121 after 8 ticks, dash uses 122 after 8, and stun recovery uses 123
after 9. A stale release for a different action cannot stop the current one.

After GeckoLib evaluates both controllers, `MechaBotModel.setCustomAnimations` runs the action
controller's own `MechaPoseBlender`. A shared model may render several entities, so each controller
retains its own last displayed rotation, position and scale per body bone. On a change of ownership
each affected channel blends from that fixed pose to the moving target using smoothstep. This takes
two ticks on entry, one for a strike or stun, and three on release. Matching stages join directly.
Unrelated channels keep playing. Fire, lights, muzzle effects and chest guns use the authored keys.
The blender clears transform flags after writing so the next render can reset unused channels.

Run `./gradlew checkMechaAnimations` from the project root.
It samples the sheet at 20, 30, 60, 120 and 144 FPS, checking takeoff, the throw handoff, a stale
release, interrupted stun recovery and sustained-fire flashes against the server schedule.

### 8.1 Projectile timing

The server schedules all shots. Tick zero is `onStart`. For a single volley the firing clip starts
at `max(0, charge - releaseTick)`. The rocket needs four ticks beyond its ten-tick charge to reach
the flash. The full move still takes 41 ticks.

| Move | Clip start | Projectile spawn | Move duration |
|------|-----------:|------------------|--------------:|
| Single arm | 11 | 25 (3 bullets) | 52 |
| Rocket | 0 | 14, 15, 16, 17 | 41 |
| Chest missile | 23 | 25, 26, 27, 28, 29, 30, 31 | 39 |
| Chest bullet | 23 | 25, 26, 27, 28, 29, 30, 31 (3 bullets each) | 39 |
| Sustained fire, including intro | 0 | 21, 24, 28, 32, 34, 38, 42, 45 | 66 |
| Throw, phase 1 | 15 | 19 | 37 |
| Throw, phase 2 | 7 | 11 | 29 |
| Group throw, phase 3 | 0 | 6 | 9 |

For throws, clip start is the `attack_throwing` clip; the wind-up starts at tick zero. Phase 2 plays
the wind-up at 15/7 speed. The throw and return both run at normal speed. The return starts at the
end of ACT. The group throw plays the whole `attack_landmine` clip from tick zero and releases at
clip tick 6.

### 8.2 Thruster particles

`MechaBotRenderer` checks the Y scale of `ChestAmor_Fire`, `LeftFootArmor_Fire` and
`RightFootArmor_Fire` separately. At the start of each fire bone's render call the pose stack
still describes its parent housing. The bottom face of the housing's first cube gives the nozzle
center and direction, including the cube's own tilt. Preserve this layout when editing the model.
The three alternating flame meshes share the same nozzle.

Each lit nozzle emits one vanilla `FLAME` per rendered game tick and one `CAMPFIRE_COSY_SMOKE`
every 12 ticks. The smoke schedules are four ticks apart because smoke lasts 80–129 ticks.
Check low hover from the side for at least seven seconds, then strafe and land. The jets should
turn with the housings, and old particles should drift away after the nozzles shut off.

## 9. Registration and lang

Four entries in `GLEntities`: `MECHA_BOT` (MobCategory.CREATURE,
`.attributes(MechaBotEntity::createAttributes)`, `.renderer(...)`, `.loot(noLoot)`), `MECHA_BULLET`
(plain `ItemBulletEntity` rendered with `NoFadeBulletRenderer`), `MECHA_MISSILE` and
`MECHA_LANDMINE` (MobCategory.MISC, small hitboxes, `.renderer(MechaMissileRenderer::new)` /
`.renderer(MechaLandmineRenderer::new)`). The two boss items in `GLItems`: `MECHA_LANDMINE_ITEM`
with `stacksTo(1)`; right-clicking a grounded mine gives that item, and right-clicking the item
throws a new mine; and hidden `MECHA_BULLET` (website-hidden, not in the creative tab) carrying the
`MechaBulletItem` danmaku type (rendered by `ItemModelProjectileType`) and `MechaBulletModel` item
model. English names are generated from the registry names by Registrate; zh_cn strings go in the
split `src/test/resources/.../zh_cn/items.json` and are merged into
`src/main/resources/.../zh_cn.json` with `organize.ResourceOrganizer`.

## 10. Build order

1. packages + `MechaBotAnim` + `MechaBotStateMachine`
2. `MechaBotEntity` (attributes, phases, stun/hurt, movement, rig, target/boss bar)
3. model/renderer, projectiles, explosion helper
4. registration + lang (including the single-use landmine item)
5. install the provided model/animation/textures, `./gradlew build`, then tune constants in-game.
