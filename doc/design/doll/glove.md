# Seven-Colored Doll Glove

`DollGloveItem` — the **Seven-Colored Doll Glove** — itemizes doll control: mode selection via the l2itemselector wheel, exactly mirroring the border-umbrella architecture (`content/item/umbrella/`).

> Status: implemented. Texture is a generated placeholder (`textures/item/doll_glove/doll_glove.png`, seven-stripe mitten) — replace with `temp/七色人偶手套.png` art when available (16×16, same path).

## 1. Mode enum + handlers

`DollGloveMode` enum (ids for the wheel) + one small handler class per mode under `content/item/glove/mode/`, following `BorderUmbrellaMode`/`UmbrellaMode`:

| idx | Mode | Icon | Interaction |
|---|---|---|---|
| 0 | `SUMMON` | glove icon (itself) | `use()`: no summoned dolls → summon everything parked (STORED promoted to TEMP, then summoned) plus every doll item in a worn backpack's doll section, then in the player inventory, in a ring around the owner — no ledger cap. Otherwise recall: `itemize` every summoned doll, plus any **stray** doll within 48 blocks (control.md §5.4a) — strays hold no ledger entry, so the sweep scans loaded entities and itemizes them the same way; a returned doll fills a worn backpack's doll slot before the inventory, overflow is parked to data as STORED, and all TEMP consolidated to STORED. Block-hosted dolls never touched. |
| 1 | `VOLLEY` | `GLItems.STAR` (star danmaku, the starlight-hexbrew star) | `use()` or left-click: `issueVolley(player, target, REGULAR_ATTACK)` on the cached target (left-click on an entity uses the punched entity). Armed but out of reach — a roster of melee dolls against a far mob — reports `too_far` and issues nothing (control.md §5.1b). |
| 2 | `SUPER` | explosive hexbrew | `use()` or left-click: `issueOneTime(player, target, SUPER_ATTACK)` — one **random** available doll. Listed only while a summoned doll can perform it, unless already selected. |
| 3 | `SUICIDE` | `Items.TNT` | `use()` or left-click: `issueOneTime(player, target, SUICIDE)` — one **random** available doll. Listed only while a summoned doll can perform it, unless already selected. |

There is no editor mode: right-clicking an owned doll (or any doll in creative) opens its loadout in every mode — through the vanilla entity-interaction path at vanilla reach, or through a fresh 16-block server ray trace when right-clicking air or a block (§2b) — before the mode action runs. Neither path consults the target cache. Left-click paths never open the editor, so fighting never pops a menu.

Summon and volley are always listed; super and suicide only while a summoned doll can perform them, plus the current mode so the index can never go missing. The glove carries no heal-mark or stop mode any more — the command side of both (`DollCommander.healTargets`, `stopAll`) still lives on the commander. Attack modes act on the cached ray-trace target (§2); empty cache → `no_target` message.

## 2. Targeting — client ray trace, cached UUID, server re-check

No entity clicks: the glove acts on a cached ray-trace target (max 48 blocks), so out-of-reach entities work.

The cache is **shared**, not the doll glove's alone: `GloveTargeting` (`content/item/common/`) is the contract, `GloveTargetCache` the client half, `GloveTargetAttachment` the server half, and the dagger glove's homing mode is the second user (dagger_glove.md §2d). What is doll-specific — range, wall occlusion, TTL, the accept predicate, the marker colour — is answered by `DollGloveItem` itself, so the shared trace needs no per-glove branch and the client keeps no copy of the server's rules.

- Client `GloveTargetCache` (`content/item/common/client/`, ticked from `GLClient.clientTick`): every 5 client ticks it traces the crosshair for **every held `GloveTargeting` glove** (either hand, local player only) and caches one entry per glove item — a doll glove and a dagger glove held together must not overwrite each other. The doll glove's trace is 48 blocks, living entities only, blocked by blocks, **holder excluded**. Dolls never enter this cache — doll hovering bypasses it entirely (§2b). Each cache refresh re-sends the glove item + UUID to the server (`GloveTargetPacket`); actual glove `use()` also refreshes the cache time. An entry expires after the glove's own TTL (`DollGloveItem.TARGET_TTL`, 100 ticks = 5 seconds; the dagger glove asks for 10 instead, dagger_glove.md §2d). On a miss the stale entry lingers until TTL (no flicker). Driving it from the client tick rather than `Item#inventoryTick` keeps that identical override out of every glove that ever wants targeting.
- Client pre-filters the ray trace through `DollGloveItem.acceptsTarget`, which mirrors the server checks by construction: summon accepts nothing (it summons/recalls globally); the rest accept valid attack targets (not self, not player-owned, not any doll, attackable, non-spectator). That predicate is `DollGloveItem.isValidAttackTarget` — one implementation for the trace filter, the server's `resolve`, and the three attack mode commands, rather than the client copy of it this section used to describe.
- Glowing marker: client-side only, only while the player holds the glove — a mixin on the glow check (`LivingEntity`/`Entity#isCurrentlyGlowing` or the render path) returns true for the cached UUID, and a `getTeamColor` mixin tints the outline in the held mode's color (`DollGloveMode.glowColor`: aqua summon, red attacks — the attack modes are the only ones that ever cache anything, so summon never actually draws one). Hovered dolls glow gold through `GloveDollHover` (§2b), never the cache. Declared in `gensokyolegacy.mixins.json`. No server sync involved.
- Server `use()` consumes the last-synced UUID through `GloveTargetAttachment.resolve`: re-validates TTL, same level, alive, within 48 blocks, and a valid attack target — no allies (`OwnableEntity` owned by the holder, which covers their dolls and pets), no dolls at all, attackable and non-spectator. The hint is stored per glove in the `GLMeta.GLOVE_TARGET` attachment, session-only, and is never authority: a client that forges one still has to pass every check above. Right-click first tries the editor open: a fresh server-side ray trace (`DollGloveHandler.tryOpenEditor`, 16 blocks, blocked by blocks) opens the loadout of an owned doll, or any doll in creative — no cache, no TTL, re-traced on every use. (Direct entity clicks at vanilla reach open through `DollGloveItem.interactLivingEntity` instead.) Left-click paths (`onLeftClickEntity`, block click, empty-swing packet) run the attack directly. Stale/missing cache → `no_target` message.

## 2b. Hover overlay (ModularGolems mirror)

- Doll hovering bypasses the targeting cache entirely, on both sides. Client `GloveDollHover` (`content/item/glove/client/`) runs its own crosshair ray trace out to 16 blocks (`DollGloveHandler.EDITOR_RANGE`, occluded by blocks, re-traced at most once per client tick, no packets) while the glove is held in any mode, so the gold glow, the overlay, and the sidebar orange frame appear and vanish with the crosshair — no 5-tick lag, no cache TTL linger, no 48-block far-away hits. Server `DollGloveHandler.tryOpenEditor` runs the mirror trace on every right-click use, so what the holder sees is exactly what opens.
- `DollGloveOverlay` (client GUI layer above the crosshair, registered in `GLClient`): while the glove is held in any mode with no screen open, hovering a doll (16-block trace) shows its name plus the loadout in the menu's cross arrangement (`DollLoadoutTooltip`/`DollClientLoadoutTooltip`, slot frames + ghost icons from the menu texture atlas). Display-only; opening goes through right-click (`interactLivingEntity` at vanilla reach, else the 16-block `tryOpenEditor` trace).
- The glow mixin checks `GloveDollHover` first (gold) and falls back to the cached target's mode color.

## 2c. Attack-mode status sidebar

- `DollAttackStatusOverlay` (client GUI layer above the crosshair, registered in `GLClient`): while the glove is held in volley/super/suicide mode with no screen open, the right side lists every summoned doll in ledger order as its doll item icon (tint + health bar, built from the doll entity's synced data) with a status frame — hidden for invalid (no valid weapon for this attack in either hand) or untracked dolls, white idle, yellow preparing (ticket held, behavior not started), red attacking, green done (already fired in the live volley), light blue auto, purple while the doll is busy with an attack foreign to the held mode. In every mode the doll under the crosshair is framed orange instead. The stack that doll would use for the held mode (main/off-hand priority, mirroring the server pick) renders in a slot to the icon's left. Display-only.
- Validity is server-computed into the doll entity's `DATA_VALID_MASK` (one bit per `DollActionType`, from the authoritative ledger loadout via `DollBehaviorRegistry.findHand`); status reads the synced action mirror (`DollStatus`: `DATA_ACTION_STATE` + `DATA_ACTION_TYPE`, recomputed server-side every tick in `DollEntity.tick` from the ticket + `DollCommandGoal.isExecuting` + `DollCommander.doneType`). Done only reports while the volley is still in-flight, and only for the held attack's type — no latch to clear. Implemented as a l2itemselector `SelectionSideBar` with a right-side anchor (opposite side from the quest `InfoSideBar`, so both can show at once). The roster itself (entity ids in ledger order) is pushed in `DollRosterToClient` only when it changes — the `DollAttachment` capability syncs nothing to clients (all `DollData` fields are `toClient = false`).

## 3. Selector + wheel (umbrella mirror)

- `DollGloveSelectionListener` — `extends IItemSelector implements WheelAdaptor.Provider`, id `gensokyolegacy:doll_glove`, `static register()` → `IItemSelector.register(INSTANCE)` (§4); `test(stack)` = `instanceof DollGloveItem`; `getIndex`/`getList`/`swap`/`move` read and write the `DOLL_GLOVE_MODE` component ordinal. The wheel and scroll cycle the visible modes only (`DollGloveModes.available`: summon + volley always, super/suicide while a summoned doll matches, the current mode always so the index never goes missing); the select packet carries ordinals.
- `DollGloveModeWheel` — `PersistentWheel<DollGloveModeEntry>` over the visible modes; `DollGloveModeEntry(mode)` renders `DollGloveItem.displayStack(mode)`; `select(index)` sends `SelectorSelectPacket(ordinal)` — the shared selector-wheel pick every wheel-owning item uses.
- Default `WheelKeyHandler` (no manage screen / fake wheel needed).
- New data component: `DOLL_GLOVE_MODE` (`DC.int`, default 0) on the glove stack (§5).

## 3b. Wheel display icons (model overrides, umbrella mirror)

- The glove item model carries one override per mode on the `gensokyolegacy:glove_display` predicate, emitted ascending (vanilla reverses the list at bake time and returns the first match with `>=` per predicate, so ascending gives exact per-mode matching). Two ranges: mode ordinal + 1 selects the `item/glove_<mode>` held sub-model (generated parent over `textures/item/doll_glove/glove_<mode>.png`, from `temp/<mode>.png`), and ordinal + `modes.length` + 1 selects `item/glove_icon_<mode>`, the flat icon variant the wheel and scroll list show.
- `DollGloveItem.displayPredicate` (registered in `GLClient`, mirroring `umbrella_open`) picks between the two ranges: the icon range when the stack carries `ICON`, the held range otherwise.
- Presence component `ICON` (`DC.unit`, shared by every wheel-display item) is never set on a real glove stack — the client sets it on a fresh glove to produce a display stack (`DollGloveItem.iconStack(mode)`), so the override draws the icon variant. Wheel entries and the scroll selector list render those display stacks directly, with no reference to the held glove.

## 4. Network

- `SelectorSelectPacket(int index)` — server-side mode switch on the held glove; shared by every selector item (the umbrella's mode wheel and both gloves'), so a wheel pick and a scroll pick are the same code path and the glove has no packet of its own. Index is a mode ordinal.
- `GloveTargetPacket(Item glove, UUID target)` — client→server target sync on every cache refresh (§2); one packet for every targeting glove, the item naming its own slot. The server keeps one cached UUID + timestamp per glove per player (`GloveTargetAttachment`) and re-validates on `use()` (alive, ≤48 blocks, not ally), against that glove's own TTL and range.
- `DollGloveSwingPacket()` — client→server left-click-empty while the glove is held in an attack mode; runs the attack at the cached target without the editor check. No other packets required: all commands run server-side, the ledger is server-side, and slot sync rides the existing entity data (loadout.md §3).

## 5. Registration

- `GLItems` — `DOLL_GLOVE` = `reg.item("doll_glove", p -> new DollGloveItem(p.stacksTo(1)))` + model generation in `DollGloveModel` (base glove + one held and one icon `glove_display` override per mode) + `.lang("Seven-Colored Doll Glove")` + tab + `DOLL_GLOVE_MODE` DCVal + `ICON` unit component (§3b).
- Mod constructor — `DollGloveSelectionListener.register()` beside `BorderUmbrellaSelectionListener.register()`; `GensokyoLegacy.HANDLER` registers `SelectorSelectPacket` (shared) + `GloveTargetPacket`; the `CodecHandler<ItemStack>` (loadout.md §2) alongside `FluidIngredient`. `GLMeta` registers the `GLOVE_TARGET` attachment that holds the server-side cache; `GLClient` ticks the client cache from `ClientTickEvent.Post`.
- `GLLang` — `ItemGlove` enum: mode names/descriptions plus a message for every non-trivial action (summoned count, recalled count + parked count, volley/super/suicide issued, no_target, no_doll, too_far, not_doll).
- Textures — copy `temp/七色人偶手套.png` to `assets/gensokyolegacy/textures/item/doll_glove/doll_glove.png`; copy `temp/<mode>.png` to `assets/gensokyolegacy/textures/item/doll_glove/glove_<mode>.png` (§3b).
- Mixins — target-glow mixin declared in `gensokyolegacy.mixins.json`.

## 6. Files

- `content/item/glove/DollGloveItem.java`
- `content/item/glove/mode/DollGloveMode.java`
- `content/item/glove/mode/DollGloveHandler.java` + one handler class per mode
- `content/item/glove/DollGloveSelectionListener.java`
- `content/item/glove/DollGloveItem.java` (`onLeftClickEntity` and the cached-target attacks — the old `DollGloveLeftClickHandler` was folded in, with the empty/block left-click paths in `event/DollEventHandlers.java`)
- `content/item/glove/client/DollGloveModeWheel.java`, `DollGloveModeEntry.java`
- `content/item/glove/network/DollGloveSwingPacket.java`
- `content/item/common/network/SelectorSelectPacket.java` (the shared wheel mode pick, every selector item — not this glove's)
- `content/item/common/` — the shared cache: `GloveTargeting.java` (the contract), `client/GloveTargetCache.java` (client trace, per-glove entries, glow marker source), `network/GloveTargetPacket.java`, and `content/attachment/glove/GloveTargetAttachment.java` (the server's per-glove hint store) — the cache never holds dolls; `GloveDollHover.java` (16-block doll hover trace: gold glow source for the mixin, overlay, and sidebar) is doll-only and stays in `content/item/glove/`
- `mixin/ClientGlowMixin.java` (single client entity-glow mixin, delegating to `content/client/ClientGlowManager.java`; glow rule for the cached UUID while the glove is held)

See `checklist.md` for the full cross-document file/registration list.