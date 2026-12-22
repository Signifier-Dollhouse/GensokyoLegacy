# Doll Control — item behaviors, commands, iterations

"Player-hosted dolls have behaviors which depend on the items they hold." Commands come only from the host — a doll **never acts or switches items on its own**. For a player that host is the glove; for a character it is their own ledger (see §14). Three things escape the command path without breaking that rule: a shield held in the off hand blocks projectiles reactively (blocking never moves items), `HEAL` is scheduler-issued, and `PERFORM` (the toy trumpet) is too — both ordered by the ledger tick, never by the doll itself.

> Status: framework implemented (registry, behaviors, ticket queue, shield, scheduled heal, iteration, revival). Glove (`glove.md`) planned — it will call `commands.issueVolley` / `commands.issueOneTime` / `commands.stopAll`.

## 1. Framework — two levels, mirrored from MobWeaponAPI, doll-local

Same split as MobWeaponAPI's `WeaponRegistry` → `WeaponGoalRegistry` (see pairing.md §1 for the shared history), but implemented in `content/entity/dolls/action/` with no dependency on the API:

1. **Item → behavior binding** (`DollBehaviorRegistry`): entries map *held items* to execution. One entry = `(id, ItemStack predicate, DollActionType, priority, consumed, behavior factory)`, registered once at startup. The matched entry drives both capability checks and execution — behaviors are created per execution from the available items, so the doll stores none and per-run state can never go stale. A new item feeding an existing action is one registration line, no behavior code. `consumed` says the behavior *spends* what it holds, one per use (`consumeLoadoutItem(slot, 1)`), which is what makes N in a hand N uses — so it is also what lets that item stack in a loadout slot (`DollBehaviorRegistry.spendsOnUse`, loadout.md §4). The same table doubles as the loadout's admission list (`usableInHand`), so a new binding unlocks its item in the editor with no second edit.
2. **Action → execution** (goal-like `DollBehavior`s on `DollEntity`, §5, under one delegating `Goal`): one behavior per action type, gated on the current command (§4). Behaviors read the **live ledger loadout** in `canUse`, so loadout changes need no propagation at all — simpler than ModularGolems' `setItemSlot → reassessWeaponGoal` deferral, which exists only because golem goals cache their weapon.

Deliberate divergences from MobWeaponAPI / ModularGolems:

- **No dependency**: GensokyoLegacy does not jarJar MobWeaponAPI; the pattern is mirrored doll-side. Reasons: hard-dep weight for every player; the API assumes vanilla equipment slots and ground movers; and its switch policy (`AbstractWeaponManager.checkSwitch`) is exactly what dolls must not do.
- **No auto-switch, ever**: `checkSwitch`-style reassignment is banned. The only item movement in the system is the command-driven sticky swap (§2) plus the future arming system (loadout.md §4).
- **Closed command vocabulary, open item set**: `DollActionType` stays an enum because the glove speaks it (fixed UI), while *which items satisfy each type* is registry-open. A future core action adds an enum value + goal + glove mode; one the scheduler issues (`HEAL`, `PERFORM`) needs no glove mode at all.

## 2. Hands, active hand, and the sticky swap

- The doll **acts with its main hand**. `findHand(doll, type)` scans both hands for the highest-priority registry match — e.g. a laser in the off hand beats hexbrew in the main for `SUPER_ATTACK`.
- If the match is in the off hand, the behavior swaps the ledger first (`DollEntity.swapHands()` + mirror refresh), then acts. The swap **sticks** until a further off-hand command swaps back: there is no active-hand flag; main-hand-ness *is* the state.
- Shield is off-hand-native and never swaps. An off hand holding a shield simply fails `findHand` for attack actions — losing the slot *is* losing dual-wield; no special rule needed. The **loadout** accepts a shield in either hand (loadout.md §4), but only the off hand blocks, so a shield parked in the main hand is inert until a sticky swap carries it across.
- CLOTH/CORE hold no items (loadout.md) and have no behaviors.

## 3. Action set and modes

| Type | Capability (registry predicate) | Consumes (per use — this is what `consumed` records) |
|---|---|---|
| `SUICIDE` | either hand `Items.TNT` | one TNT (§5.4) |
| `SUPER_ATTACK` | `LaserItem` anywhere, else throwable `HexBrewBottleItem` (cf. `HexBrewBottleItem.use`) anywhere | one laser / one bottle |
| `REGULAR_ATTACK` | `DanmakuItem` in either hand, else a `DollLanceItem` in either hand, else a bare hand (§5.1b) | nothing |
| `HEAL` | folded heal talisman in either hand, with remaining durability | nothing — talisman durability wears instead (§5.5; scheduler-issued auto only) |
| `PERFORM` | zun trumpet in either hand | nothing — a random tune (§5.7; scheduler-issued auto only) |
| shield block | off hand shield | nothing — shield durability wears instead (§5.6, reactive — never queued) |

The consumes column is what the loadout reads as its stacking rule: the three spenders (TNT, laser, hexbrew) are **ammunition** and may sit stacked in a hand, while everything else is one item per hand however large its own stack is (loadout.md §4).

There is no priority between types: each doll holds a single ticket (§4). Within a type the entry priority picks the item: the laser outranks hexbrew (10 vs 0) for `SUPER_ATTACK`, danmaku outranks the lance (0 vs −1) for `REGULAR_ATTACK` — the shot has no range limit while the charge gives up past 16 blocks (§5.1b), so a doll holding both keeps shooting and the lance is what a doll with no danmaku item does instead. `HEAL` and `PERFORM` are never player-queued; the scheduler issues them as auto orders.

A doll with **no loadout at all** resolves through a third form, keyed on its class rather than a stack: `DollBehaviorRegistry.registerIntrinsic`, consulted after the item table and before the bare hand so that a summon's one declared move is not overridden by the bare-handed charge. See [summon.md](summon.md) §4.

`DollActionMode` — issuance mode, carried on the command:

- `ONE_TIME` — one glove command, one doll, one execution (super, suicide).
- `ITERATIVE` — one glove command fans across dolls, each doll at most once (regular volley only, §8).
- `AUTO` — like `ONE_TIME` (one doll, one execution, no chaining) but a player command may interrupt it; scheduler-issued heals use this mode (light blue sidebar frame).

## 4. The ticket

`DollAction` record:

```java
record DollAction(DollActionType type, DollActionMode mode, @Nullable UUID target, Set<UUID> done) {
    // done is the shared iterative progress set (§8); empty (and unused) for ONE_TIME / AUTO.
    // Shared by reference across the dolls of one volley — mutated, never copied.
}
```

`DollActionHandler` (`content/entity/dolls/action/`, transient field on **`DollEntity`** — loadout and actions are doll-specific logic, so per entity.md §8 this lives beside the synced slots, not on the pairing base):

```java
// server-only, never persisted
public final DollActionHandler actions = new DollActionHandler();
```

- `boolean isActive()`, `@Nullable DollAction getCurrent()`
- `boolean tryStart(DollAction, gameTime)` — takes the ticket: idle dolls accept; a running `REGULAR_ATTACK` or a running `AUTO` ticket is aborted for the new order; anything else running refuses. Re-issuing the current order is a no-op success. The dropped behavior is stopped by the delegating goal on its next pass; the orphaned action (if iterative) is picked back up by the stall guard.
- `void stop()` — releases the ticket (glove *stop* mode); the running behavior sees the current vanish and aborts. Also stamps a short suppress (so a scheduled heal doesn't re-fire on the very next tick against a still-valid target).
- `boolean canAccept(DollAction)` — `findHand` hits either hand (an off-hand hit implies the sticky swap at start); a ticket held by anything but an abortable regular/auto refuses; that `(type, target)` is not already current; and (for `ITERATIVE`) the doll is not in `done`. Used to find "available" dolls (§8).
- Cooldowns: transient `Map<DollActionType, Long>` of gameTime stamps on the handler (dolls are never chunk-serialized and commands are ephemeral, so nothing persists). Heal needs none of its own — its 100-tick cooldown lives target-side (`TalismanContext`, §5.5).
- KAMIKAZE flag: transient marker for the suicide dive (§5.4). Set by the suicide behavior on start alongside `becomeStray()`, cleared on complete/abort/`stop()`. Mostly a state marker — leash and pullback exemptions are structural once the entry is detached.
- No `tick()` driver: behaviors self-drive through the delegating goal (§5). Completion releases the ticket (`complete()`); for `ITERATIVE` it first hands the action off (§8).

## 5. Execution as vanilla goals

Each action is a goal-like `DollBehavior` sharing an abstract base (current-command access, target resolution, face/move helpers via the existing `DollMoveControl`/`FlyingPathNavigation`). Exactly one `DollCommandGoal extends Goal` is registered in the selector at priority **0** — above follow (1) and look (99999) — with `MOVE`/`LOOK` flags, so an acting doll automatically yields follow/look with no `isActive` guard. On start the goal constructs the behavior for the command from the held items (`createFor`) and delegates every lifecycle call to it, dropping the instance on stop.

Targeting: actions carry a `target UUID` resolved server-side each tick (`level.getEntity(uuid)`); a vanished target aborts and the handler advances. The glove supplies the UUID from its cached ray-trace target (glove.md §2, ≤48 blocks, attack-valid: no allies, no dolls, attackable only, with a server-side re-check); the cache is a hint, never authority. Exactly one execution per doll per command, no re-targeting.

Movement bounds: an acting doll never leaves a 10-block radius around its owner and never chases unreachable targets — if the target is beyond weapon range and closing would breach the leash, the goal aborts immediately rather than pursuing. Per-action ranges (doll→target): danmaku 48, laser 40, hexbrew 16, melee engage 16, heal approach-to-2; suicide is contact range and exempt via KAMIKAZE. The 48-block ledger pullback (§10) stays as the outer net and never trips mid-action inside these bounds.

Two behaviors leave the ring deliberately, and both are bounded by something stronger than the ring itself: the suicide dive is exempt via KAMIKAZE and goes no further than a blast range, and the melee charge (§5.1b) is exempt while it runs and carries the doll at most 20 blocks from where it started. Both end back where they began (or on the target), so the pullback still never fires.

Behavior tails: a behavior may outlive its own ticket through `DollBehavior.selfDriven`, which the delegating goal asks once the ticket is gone and honors only while the doll holds nothing else. The melee charge is the case: it completes on impact so a volley hands off immediately, then flies home on its own (§5.1b). Anything else still ends at completion or `stop()`.

Ally lanes: all ranged attacks check the firing lane before firing. Allies are the owner plus fellow summoned dolls (never the target itself); a lane is blocked when an ally body comes within hit margin of the doll → target segment. A blocked doll strafes — sidesteps away from the blocker at hover height, clamped into the leash — instead of firing into its own team (`DollFriendlyFire`).

Start timeouts: an accepted-but-unstarted ticket is timed in the delegating goal. An iterative regular hands ahead after 1s stalled and aborts (done + release) after 3s; anything else aborts after 2s. The same hand-ahead fires while strafing post-start (first second of sidestep only, shared flag) — so a lane-blocked volley keeps moving and the waiter either shoots late or skips at ~2s blocked. Aborts run the normal `complete()` path, so chains keep moving and no ticket wedges.

Two waits never reach a timeout, because no amount of waiting can change them: a target that is already gone, and a target the behavior cannot reach. The second is `DollBehavior.canReach(doll, target)` — the ticket-free form of `canUse`, true by default and only the melee charge narrows it (§5.1b). An unreachable wait releases the same tick it is checked, before the hand-ahead, so a volley nothing can perform drains in one tick instead of marching yellow down the roster.

Danmaku/laser spawning uses `DollCardHolder` (`implements CardHolder`, mirror `YoukaiCardHolder` at `content/entity/behavior/combat/YoukaiCardHolder.java`): `self() = doll`, `center()` = doll body center, `forward()/target()` from the resolved action target. The projectile is the damage source's direct entity and the doll's owner the causing one (`DollEventHandlers#onDollDanmakuDamage`), so kills credit the player while the doll's `DollDanmakuAlly` filter still decides who can be hit. Shot damage is the bullet's base `DanmakuBullet.damage()` (dolls carry no attack-damage attribute).

### 5.1 `REGULAR_ATTACK` — Danmaku

One danmaku, **item not consumed**.

- Capability: either hand holds a `DanmakuItem` (danmaku_api; `type`/`color` are public fields).
- Behavior: fire immediately on start → 10-tick wind-down → `complete()` (handoff for volleys, §8). No wind-up. Strafed long (1–2s of sidestepping): shoot, then complete immediately — the wind-down wait is skipped so the handoff isn't delayed.
- Shot: `holder.prepareDanmaku(life, dir, type, color)` with `dir` from `DollShootUtils.predictShotDir` (laser-style: flight ticks from distance ÷ shot speed, `predictCenter`, one refinement pass; fired at that same **speed 1**), `life = 60`; `holder.shoot(e)`.
- Blocked lane: strafe instead of firing; after ~2s continuously blocked, skip the shot (complete without firing) so the volley keeps moving.
- Cooldown: short handler cooldown so a volley doesn't instantly re-fire.

### 5.1b `REGULAR_ATTACK` — lance charge

Charge the target, cut the swing on contact, recoil off it, hold the spot for 6 ticks, then fly back to where the charge began. A **`DollLanceItem`** (`content/item/doll/DollLanceItem.java`, item.md §9) is the intended weapon and is **not consumed**; registered below danmaku (§3), it runs on a doll with no danmaku item anywhere. A **bare hand** is the fallback (below).

- Capability: a doll lance in either hand. Engage range 16 (further targets are left to the ranged behaviors); strike at contact range 2.5 (bounding-box distance). The engage range is a **start** gate, not a moving one: `canReach` reports a target past it unreachable and the delegating goal gives the ticket up that same tick, because a doll idling in formation does not close that gap by standing there — so an out-of-range volley drains instantly instead of each doll burning its 3s abort timer, and the glove refuses to order it at all (`DollCommander.canAttack` → `glove.too_far`, glove.md §1). Once started, the charge ignores the range: closing the distance is the point.
- Charge: plain velocity along the target's center, **twice the movement cap** (1.0 vs `MAX_SPEED` 0.5 blocks/tick — entity.md §3.1), no pathing: a lunge is a straight line. To outrun the cap the behavior raises it (`BaseDollEntity.setSpeedCap`) and restores `MAX_SPEED` in `stop()`. Budgets: the 20-block reach below, a 40-tick cap for a target that circles inside it without ever being caught, and a 10-tick stall guard, since a straight line into a wall never gets anywhere.
- Leash: **exempt while charging.** The owner ring does not apply to the lunge — it is a bounded dash that ends back on the exact spot it left, so bounding it by "how far may a charge carry a doll from its origin" is both simpler and stricter: `CHARGE_REACH` 20 blocks. That is past anything the 16-block engage range admits (16 + contact), and it puts a charging doll at most 26 blocks from its owner (reach + formation radius), well inside the 48-block pullback. Without the exemption the doll starts in its formation slot 2–6 blocks out, runs out of leash room after a few blocks, and turns around — a visible lunge that never lands. A target that keeps pulling away is dropped at the reach; a target circling inside it is dropped by the tick budget.
- Impact: `ensureMainHand` (sticky swap + hand lock), then damage = the doll's own `ATTACK_DAMAGE` **attribute** (base **1**, registered in `createAttributes` — the same base a player swings with, so anything that moves it moves the charge) plus every main-hand attack-damage modifier on the held stack, which is where a melee weapon keeps its damage (`DollLanceItem.ATTRIBUTES`, same shape as `SwordItem.createAttributes`): **5** for a doll lance (1 + its 4). The second term is the price of the loadout not being vanilla equipment: the lance is not an item in the doll's hand, so nothing feeds its `ItemAttributeModifiers` into the entity's attribute map the way an equipped weapon's are, and the attribute alone answers the bare base — a charge that ignores its weapon. Folding them in at swing time is vanilla's own base-plus-weapon arithmetic. The swing's damage source has the doll as the direct entity and its owner as the causing entity, so melee kills also credit the player. Attack speed stays a doll-side cadence (`COOLDOWN_TICKS`, 20) rather than an attribute read, and enchantments ride the attacker's vanilla held item, so a Sharpened lance swings for its flat damage. On a landed hit the target takes vanilla's default 0.5 knockback along the charge, the doll plays `toy_attack` with the `doll_lance` impact, and the ticket **completes**: the iterative volley hands off while this doll is still in the air (§8), so a charging doll never stalls the chain. The bounce is the charge velocity reverted (`scale(-0.5)`), which reads as recoil.
- Hold: after the swing the doll **parks on the spot for 6 ticks** (`HOLD_TICKS`) before turning for home, velocity pinned to zero each tick so the recoil is eaten in place and the doll — no gravity — does not drift off the mark the strike just made. The lunge ends on contact, so without this beat the doll snaps straight from "in the target's face" to "flying away" and the swing never reads. The beat is a fixed count, not a budget: it ends on its own, so unlike the return it can never strand a ticket-less doll mid-air. The doubled movement cap drops back to the ordinary one here, at the end of the charge (entity.md §3.1); `stop()` remains the backstop.
- Return: plain velocity at ordinary flight speed (the cap again, `0.5`) toward the charge origin, released through `selfDriven` once the doll is **at least half way back** — the follow goal takes over from there and finishes the trip. A return that stalls (wall, corner) ends after 60 ticks, so a doll can never be stuck mid-air holding no ticket. The tail never outlives an order: a new ticket during either the hold or the flight preempts it (`canContinueToUse` refuses outside `CHARGE`), and `selfDriven` keeps ticking through the hold so the goal does not cut it short on the very tick the ticket went out.
- Damage is not durability: the lance has none to begin with (item.md §9), so the charge cannot wear it.

**The same charge, bare-handed.** `DollBehaviorRegistry.registerBareHand` binds `REGULAR_ATTACK` to an *empty* hand, so a doll holding nothing that attacks — a laser, a talisman, a shield — with one hand free still answers a volley instead of being silently skipped. An empty stack is never an item-table match, so it cannot be a predicate: it is matched against the empty hand itself, and only after every item binding for the type has come up empty — which is why it takes no priority and never competes with a weapon. Main hand is offered first, so two empty hands need no swap. `ensureMainHand` then swaps whatever sat in the main hand to the off hand to free the striking one, and `meleeDamage` folds in that hand's weapon modifiers — of which an empty hand has none, so a slap is the bare attribute **1** and plays `toy_slapattack` with the `doll_slap` voice instead of the lance clip. Identical engage range, budget and leash: it is the same behavior with an empty match.

### 5.2 `SUPER_ATTACK` — Laser

One laser, **consuming the laser stack** at emission.

- Capability: `LaserItem` anywhere (beats hexbrew by registry priority even from the off hand).
- Goal phases: **setup 5 ticks** (stop, face, no laser) → **duration 40 ticks** → **close 10 ticks** (hold while the visual fades).
- At setup end: `holder.prepareLaser(40, pos, dir, len, type, color)` (life 40 == duration), `dir` aimed at the 0.5s motion prediction (`DollShootUtils.predictCenter`), length ~40; consume then.
- Blocked lane: strafe during setup (counter paused); past ~2s cumulatively blocked, skip the check and fire anyway. Once emitted, the beam runs to completion regardless.
- Ticket cost: only stop/suicide (both player-issued) can interrupt; ammo committed at emission is then wasted. Accepted — the ticket is a leash, not a transaction.
- Future upgrade (noted, not planned): track the target during the duration and re-aim via a homing/`AttachedFreeRotMover` mover like `MarisaItemSpell`.

### 5.3 `SUPER_ATTACK` — Throwable Hexbrew

Throw the hexbrew, **consuming one bottle**.

- Capability: no laser anywhere, but a throwable `HexBrewBottleItem` in either hand.
- Behavior: face target → throw → done. Blocked lane: strafe instead of throwing; past ~1s cumulatively blocked, skip the check and throw anyway.
- Throw: `HexBrewBottleEntity` from the bottle stack at hand height, aimed by `DollShootUtils.shootAimHelper` (velocity ~1.5F, straight with lead — no arc compensation, same drop as before), `setItem(stack)` + `addFreshEntity`. Handlers keep the doll as thrower so ownership-based friendly fire and danmaku ownership stay doll-side, but credit the doll's owner as the causing entity for explosion/magic damage (`HexBrewHandler.damageOwner`).

### 5.4 `SUICIDE_ATTACK` — TNT

Fly into the target and explode. **Always destroys the doll; the stray death drop returns the item form.**

- Capability: `Items.TNT` in either hand.
- On start the behavior raises the handler KAMIKAZE flag **and cuts the doll from pairing** (`DollEntity.becomeStray()` → `DollHost.detach` into a `StrayHost`): the ledger entry is removed with no item produced. From here the doll is stray — pairing queries resolve against the host, so no sync, no pullback, no commands.
- Goal: dive at the target at full `MAX_SPEED` with no leash; within blast range (≤ 2 blocks or contact) → the explosive-hexbrew blast itself (`HexBrew.EXPLOSIVE_HEXBREW.handler.onHit` with the doll as thrower: power 4, terrain kept, thrower and allies excluded) — the doll is excluded as thrower, so its death is guaranteed by the fallback below, not the blast.
- Afterwards (server): consume the TNT from the loadout, then guarantee death (`hurt(genericKill, MAX)` if the blast didn't finish it) → `DollHost.onDeath` (only `StrayHost` acts: drops the item form) and the entity is gone. Nothing is consumed unless the dive lands: an abort before detonation (target died or left, weapon gone) is **not** a death, so `stop()` calls `rejoinOwner()` (§5.4a).

### 5.4a Stray rejoin — the cut is never permanent

The stray cut above is a transient state, not a fate. Two paths bring a doll back, both landing on the same ledger transition (`TEMP`, resummoned near the owner on the next tick, health and gear untouched):

| Path | Trigger | Scope |
|---|---|---|
| Abort | suicide `stop()` without detonation (§5.4) | that one doll, immediately |
| Idle | `DollStray.maybeRejoin`, ticked once per second from `DollEntity.tick` while the doll is stray **and holds no ticket** | that doll, retried every second until its owner is reachable |

The idle pass is the fallback for every way a stray can end up ownerless that the abort path can't cover — chiefly a dive that ran while the player logged out, which leaves the doll mid-air with no ticket and no way to reach the ledger. It resolves the owner through the server player list, so a rejoin happens as soon as they log back in. A stray holding a ticket is never yanked: a dive in flight runs to its conclusion.

Only two things end a stray for good, both intentional: the suicide blast (death drop) and the glove recall below. An owner who is offline is not one of them.

- **Glove recall**: the recall half of rally (`SUMMON` mode, `DollAttachment.recallAll`) also sweeps strays within `STRAY_RECALL_RANGE` (48 blocks, the glove's target range, so it matches what the holder can see) and itemizes them into the inventory exactly like a summoned doll (`recallStrays` → `itemizeStray`: entry to a doll item, entity discarded, full inventory stops the sweep with `no_space`). Strays beyond that range are left alone — the idle rejoin is what covers those. `recallStrays` scans loaded entities filtered by `isStray() && isOwner(player)`, not the ledger map: strays hold no entry.

### 5.5 `HEAL` — folded heal talisman, scheduler-issued auto

Apply the talisman's own effect on the scheduled target (§6). There is no glove heal command.

- Capability: either hand holds a folded heal talisman (`FoldedPaperTalisman` whose paper is a `HealTalisman`) with remaining durability.
- Goal: navigate to within ~2 blocks of the target (self needs no move) → stop → trigger on the **live** held stack: `new TalismanContext(target, heldStack, 0, heldStack, paper)` (same worn-directly shape as `FoldedPaperTalisman`, so `hurtItem()` wears the ledger stack in place) → `paper.trigger(ctx)` (`HealTalisman`: heal 30% max, 100-tick target-side cooldown, 1 durability use) → `complete()`.
- If the target vanished, is above 70% health, or the talisman broke mid-approach, the action is a no-op pop.
- An auto heal holds its ticket to completion like anything else, but any player command aborts it the same way a running regular is aborted — only `stop()` or a preempting order interrupts it, and it is short anyway.
- The talisman stays in the hand it was burned from for `DollHandLock.HOLD` (10) ticks after the trigger, even though the ticket ends on the trigger tick: `ensureMainHand` stamps the lock on every behavior's pre-use call, so an arming host cannot take or swap the item out mid-swing (host.md §4).

### 5.6 Shield block — reactive, off hand, regular vanilla pipeline

Blocking runs through the regular `LivingEntity.hurt` shield path, not a custom hook: `DollEntity` overrides `isBlocking()` (off-hand loadout shield present and block cooldown ready), `isDamageSourceBlocked()` (projectile-only on top of vanilla bypass/pierce/front gating), and `hurtCurrentlyUsedShield()` (wears the live ledger shield in place + mirror refresh + cooldown stamp). Blocked hits never reach `actuallyHurt`, so the pairing pipeline and combat tracker stay silent; melee and explosions are never blocked, and the axe-disable branch can't fire (it requires a melee blocker). What counts as a shield is `DollShieldItem.isShield` — the vanilla shield, or the mini shield (item.md §10) — and a shield with no durability to spend is never worn down, so the mini shield blocks for good. No modded-shield support for now (open question: tag-based match).

### 5.7 `PERFORM` — toy trumpet, scheduler-issued auto

The doll plays a tune of its own. `DollCommander.tick` rolls once per second for the whole ledger — the chance is the same however many dolls are out — and hands one idle doll holding the trumpet an auto ticket, so it reads as a whim rather than a loop. One roll in 110 gives a performance about every two minutes on average once the ten-second tune is counted in; only one doll performs at a time, since a performance already running makes the whole pass stand down, and the pick among the idle ones is uniform. Any command aborts it like any other auto ticket.

- Capability: either hand holds the zun trumpet. The binding is also what admits the trumpet to a loadout hand (§1).
- The performance is a score asset, `assets/gensokyolegacy/trumpet/th07_07.json`: the first eighty seconds of `th07_07`, converted by `tools/midi_to_score.py` (tools.md). Each performance plays a random ten-second stretch of it, opened on a note and only from a note that still leaves a full window, so an excerpt begins on a phrase rather than a rest.
- Notes are `[tick, midi]` at 20 TPS, and `base` is the MIDI note that plays at pitch 1.0, so playback is `2^((midi - base)/12)` — re-keying the piece is one number, and the score fits the `0.5..2.0` window the sample reaches.
- Each note is the `trumpet` sound at the doll plus one `NOTE` particle at its bell. `sendParticles` with a count of 0 is how a server-side note gets a colour at all: the client reads the colour out of the offset fields, the same trick vanilla's note block uses client-side.
- The doll halts and plays from where it stands — no target, no movement — and `ensureMainHand` parks the trumpet in the main hand for the duration.

## 6. Heal scheduling and heal marks

`HEAL` is issued by the scheduler tick as a one-time order, never by the glove or the doll. In `DollCommander.tick` (server, per player, via the attachment tick), a cheap pass over idle `SUMMONED` dolls holding a usable heal talisman (and not suppressed by a recent stop):

```
for doll in summoned dolls, idle and not suppressed:
    target = owner if hurt
        else doll itself if hurt
        else first marked target, alive and damaged, within ~16, target-side cooldown expired
    if target != null: doll.actions.tryStart(HEAL/AUTO -> target)
```

Target priority is **owner > self > marked**. `HealTalisman.test` (at or below 70% health and alive) is the validity check everywhere; the 100-tick repeat guard is target-side (`TalismanContext.isOnCooldown`), so the ledger keeps no heal timestamps.

The same target set is available as `DollCommander.healNeeded(owner)` — the cheap form of the question above, "would this pass find anyone to heal?", asked once per tick rather than once per doll. It exists for a host that arms its own dolls and has to decide whether a talisman belongs in a hand at all (host.md §4), and it goes through the static `HealTalisman.needsHeal`, which `test` itself delegates to, so the scheduling check and the arming check cannot drift apart.

Marks are session-local targeting state on the commander — forgotten on logout / death, never serialized:

```java
// DollCommander, plain field — NOT @SerialField
public final Set<UUID> healTargets = new LinkedHashSet<>();
```

- Glove heal-mark mode (glove.md §1): `use()` toggles the cached target's UUID in `healTargets` (+ chat feedback). Any living entity, same 48-block pipeline as attacks.
- A mark is the target's entity UUID. Dead or vanished marks are trimmed once per second across all loaded dimensions (`pruneHealMarks`); scheduling skips the rest every tick. Marks die with the session (logout / death clears them); the exact same UUID can't reappear legitimately, so stale marks are harmless.
- `DollCommander.isMarked(LivingEntity)` helper for the scheduling pass.

## 7. Itemization and persistence — gear never drops loose

All loadout items live in data (`DollData.inventory` ↔ `DOLL_LOADOUT`). The only world drop in the whole system is the stray death drop (§5.4):

- **Normal itemize** (`interact`, recall, park→`STORED`→item): gear rides the item untouched. `park`/`TEMP`/`SUMMONED` transitions keep `DollData.inventory` as before.
- **Suicide itemize**: gone — the doll goes stray at dive start (§5.4) and the death drop returns the 0-hp item with remaining gear. Nothing is ever handed to the player directly; an aborted dive never reaches either, it rejoins the ledger with all of it (§5.4).
- **Revival**: `DollAttachment.summon` treats `combat.amount() <= 0` as fresh (`DollItemData.fresh()` combat, gear intact) — persist everything, no kamikaze loadout price. All other transitions already preserve health and gear.
- **Clone duplication**: cloning a doll item (e.g. creative) clones its gear too — accepted, same precedent as shulker boxes. The pairing invariant (pairing.md §5) covers doll *identity*, which gear never participates in. Ammo can never duplicate through commands: TNT/laser/hexbrew are consumed from the live ledger stack, talisman/shield wear lands on the live stack.

## 8. Iterative command sequences — doll-to-doll handoff

`ITERATIVE` (regular volley only, for now) fans one command across dolls with no central cursor: **a doll performs the action, puts itself into the action's `done` set, then finds the next available doll; if none is available, the iteration stops.** Every command executes at most once per doll — continuous fire with automatic targeting is future work (§10).

- Glove *volley* (glove.md §1): find the first summoned doll with `actions.canAccept(volley)` and start it with an empty shared `done` set. No doll available → `doll_glove.no_doll` message.
- On `complete()` of an `ITERATIVE` action, the performing doll adds its own uuid to `done`, then scans ledger-order `SUMMONED` dolls for the first one whose `actions.canAccept(sameAction)` holds (alive, capable hand, ticket free or abortable regular, not in `done`) and starts the *same action instance* (shared set) on it. Spacing between dolls falls out of execution time (~1s per danmaku) — no timer. Early goal stops (target lost mid-execution) and unstartable waits (dead target, lost capability) release through the same `complete()` path, so chains never stall on yellow.
- **One link at a time**: `handOff` hands the chain on only when nobody else is holding it. Hand-ahead puts two dolls on one action on purpose (the link that went ahead, and the waiter that kept its own attempt), so without that guard every release from the waiter — its abort timer running out, a target that died — would start a *second* link while the first is still attacking, and the volley would fan out across the roster instead of walking down it. Reachable only by a behavior that can hold the ticket without starting, which is the melee charge alone: it refuses to begin past its engage range (§5.1b), so it stalls and hand-aheads, while danmaku starts at once. The chain still never stalls (the performing link keeps passing it, and once the waiter releases there is no holder again); the cost is that a volley carrying a stalled waiter waits out that waiter's abort timer rather than racing past it.
- Stall guard: if a doll holding a current `ITERATIVE` action leaves `SUMMONED` (park/itemize) before completing, the commander hands the action (with its `done` set) to the next available doll on the following tick, so a parked mid-volley doll can't strand the chain.
- Hand-ahead: an accepted-but-unstarted volley action that still hasn't started after 1s tells the next available doll to go ahead (without releasing its own wait or touching `done`); after 3s unstarted it aborts via `complete()` (done + release, chain moves on). Other unstarted tickets abort the same way after 2s.
- `ONE_TIME` (super/suicide) and `AUTO` (scheduled heal) tell exactly one available doll and never chain — glove super/suicide pick the doll **randomly**. Glove *stop* calls `commands.stopAll` (per-doll `actions.stop()` + suppress stamp, in-flight set cleared; suicide dives are skipped, summoned only, strays and block-hosted untouched).

## 9. Files created / modified

Created (`content/entity/dolls/action/`, behaviors in `.../behavior/`, all goals in `.../goals/`) — follow/look goals carry vanilla-standard flags (`MOVE`+`LOOK` / `LOOK`) so the single command goal outranks them in the selector:

- `DollActionType.java` — closed command enum (SUICIDE, SUPER_ATTACK, REGULAR_ATTACK, HEAL, PERFORM; no priority — single ticket)
- `DollActionMode.java` — `ONE_TIME`, `ITERATIVE`, `AUTO` (§3)
- `DollAction.java` — `record DollAction(DollActionType type, DollActionMode mode, @Nullable UUID target, Set<UUID> done)` (shared-mutable `done` for `ITERATIVE`, §8)
- `DollActionHandler.java` — single-ticket state + cooldowns + suppress stamp + KAMIKAZE flag (§4)
- `DollBehaviorRegistry.java` (`behavior/`) — `(id, predicate, type, priority, factory)` entries plus `registerBareHand` for the bare-handed fallback (§5.1b) and `registerIntrinsic` for a loadout-free doll's own move (summon.md §4); `findHand` for capability, `createFor` for per-execution construction (§1–2)
- `DollBehaviors.java` — built-in registration (danmaku / laser / hexbrew / TNT / heal-talis­man / trumpet / shield-offhand)
- `DollCardHolder.java` — `implements CardHolder` for the doll (§5)
- `DollBehavior.java` + `DollDanmakuBehavior`, `DollLaserBehavior`, `DollThrowBehavior`, `DollSuicideBehavior`, `DollHealBehavior`, `DollMeleeBehavior`, `DollTrumpetBehavior` (`behavior/`, §5; laser before throw for super, danmaku before lance for regular). `ensureMainHand` is also the single place a spend is recorded, so every behavior holds its item for the swing without repeating it; `selfDriven` is how one outlives its ticket and `canReach` is the ticket-free reach gate (§5, §5.1b)
- `DollFriendlyFire.java` (`behavior/`) — ally lanes, blockage test, leash-clamped strafe (§5)
- `DollHandLock.java` (`impl/`) — per-doll 10-tick post-spend hold on both hands, stamped by `ensureMainHand` (§5, §5.5)
- `goals/DollCommandGoal.java` — the single delegating `Goal`: behavior cache, start timeouts, stop completes the still-held ticket, self-driven tails (§5)

- `DollCommander.java` (`content/attachment/doll/`, one per `DollLedger`) — volley/one-time/stop, handoff, stall guard, heal scheduling + perform scheduling, 1-second mark prune, transient heal marks, the follow-formation anchor, and the reach pre-flight `canAttack` that answers "could anyone actually hit that" before an order is issued (§6/§8). Every entry point takes the commanding `LivingEntity`, so a player and a character share one fan-out.
- `DollShootUtils.java` (`util/`) — trimmed copy of MobWeaponAPI's `ShootUtils` aim helpers (target lead, gravity arcs; arrow/infinity parts dropped), used for danmaku aim and hexbrew throws

Modify (all done):

- `DollEntity` — `actions` and `handLock` fields, one `DollCommandGoal` at selector priority 0, vanilla shield hooks (§5.6), never-null ledger-direct loadout API, `becomeStray()` / `rejoinOwner()` / `maybeRejoin()` (doll side of the stray cut, `DollStray`)
- `BaseDollEntity` — pairing pipeline only (plus the stray `getHost` branch and `die()` → `onDeath` fan-out); empty-hand itemize (arming removed, loadout.md §4); the movement cap's `setSpeedCap` escape hatch for a behavior that spends speed on an attack (§5.1b, entity.md §3.1)
- `DollHost` — the whole doll↔host surface: pairing (`findSummoned` / `update` / `detach` / `onDeath`) plus the **command surface** (`getFormationYaw`, `summonedAllies`, `isCommandedTarget`, `doneType`, `handAhead`, `handOff`), all defaulting to inert. Doll entity code calls these unconditionally and never branches on the concrete host, so a new host kind needs no changes in `content/entity/dolls/`. `DollLedger` narrows it to hosts that actually own a ledger, forwarding the command surface to their `DollCommander`; `DelegateDollHost` is the other direction, an entity that keeps its ledger elsewhere (a character module) and forwards *everything* to it. Impls: the player attachment, the controller block (inert), `StrayHost` (inert), and `AliceDollHost` (a character, reached through `AliceEntity`'s `DelegateDollHost`).
- `DollSpawn` — the one materialization path every ledger shares: create the entity, key the entry to its fresh uuid, hand it the owner, apply the recorded values. The caller registers the entry *before* `addFreshEntity` so the join-level inverse check always finds a host.
- `DollAttachment` — destroyed-resummon revival (§7); stray rejoin as `TEMP` and the recall sweep for strays (§5.4a); ledger transitions only, command logic lives in the commander
- `DollItem`/`DollData` — revival keeps gear (§7)
- `GLLang` — glove + feedback messages (glove.md §1)

## 10. Edge cases & open questions

- **Ticket cost**: aborting a running regular wastes its progress; committed ammo (laser at emission, thrown bottle, TNT) is wasted if `stop()` lands after the commit — both player-issued either way. An auto heal holds its ticket to completion; only `stop()` or a preempting player order interrupts it. Accepted.
- **Blocked-lane skip**: a danmaku skipped after ~2s blocked completes without firing (chain moves, no friendly fire); laser fires anyway past ~2s strafing and hexbrew past ~1s (explicitly ordered strikes). Volley spacing absorbs the difference.
- **Mid-volley re-summons**: the `done`-set chain doesn't snapshot, so a re-summoned doll simply becomes eligible again (its new uuid isn't in `done`) — the next handoff can pick it up. No stale-snapshot problem by construction.
- **A doll with no relevant item is skipped** by `canAccept` — quiet skip; the chain ends when a full scan finds no acceptor. A volley with zero armed dolls posts a `doll_glove.no_doll` message at issue time.
- **Suicide while block-hosted**: `itemize` needs the player ledger; block-hosted dolls can't be recalled to item form. Suicide commands are only issued over the player ledger, so this never arises; block-hosted dolls keep `mobInteract`'s existing no-itemize rule.
- **Destroyed-doll revival vs. health-at-zero**: bounded exception — revival spawns *fresh* health with gear intact instead of a 0-HP corpse-cycle (§7). All other transitions stay health-preserving.
- **Gear vs. dup protection**: gear never leaves data (§7); cloning an item clones gear (shulker precedent, accepted); ammo is consumed from the live ledger stack, so commands can't duplicate anything.
- **Item popped mid-swing**: heal, throw and laser complete their ticket on the tick they spend the item, so a host arming on the very next tick would take it away (or swap it to the other hand) while the one-shot animation is still playing. `DollHandLock` holds both hands for 10 ticks past the spend, and `ensureMainHand` is the only writer — one call every behavior already makes. The 10 ticks are `DollDanmakuBehavior.WINDDOWN_TICKS`, the longest tail any behavior had anyway; no animation is cut short.
- **Leash vs. pullback**: goals enforce the 10-block owner leash (§5), strictly inside the 48-block ledger pullback — the yank only ever fires on knockback spikes or bugs mid-action. The two deliberate exceptions are the suicide dive (KAMIKAZE) and the melee charge (§5.1b), both bounded by their own reach and both returning to where they started, so neither can reach the yank either. Stray dolls (detached entries) are exempt from both while they last, but the cut only lasts until one of §5.4a's rejoins or a recall; park/resummon are otherwise unchanged.
- **Stray ronin**: the stray cut is transient, not a fate — both rejoin paths (§5.4a) bring an idle doll back to its ledger, and the glove recall within 48 blocks itemizes it outright. While it is stray it keeps following its owner on stray-routed combat and the shield still works, but no ledger path can reach it: no commands, no scheduling, no itemize. Death is still the only path that ends one *without* returning it — the death drop, persisting in chunks until then.
- **Future work (out of scope)**: continuous attacks with automatic targeting, mechanical `core` items, attack-tracking lasers, `ITERATIVE` for other types, render held items (loadout.md §5), a glove-inventory screen, block-hosted doll commands, modded-shield matching, heal-mark pruning.
- **Lance durability**: there is none — `DollLanceItem` never calls `Properties.durability` (item.md §9), so the charge (§5.1b) has nothing to wear, unlike the talisman and the shield, which wear per use. If a wearable melee weapon is ever bound here, the live-stack `hurtAndBreak` + mirror refresh path already exists to reuse.
- **Melee other than the lance**: the registry predicate is the only gate — adding axes or modded weapons is one more entry — but the damage formula reads main-hand attack-damage modifiers, so anything that declares its damage elsewhere (a custom damage component) will land as bare attribute damage until it is taught the formula.
