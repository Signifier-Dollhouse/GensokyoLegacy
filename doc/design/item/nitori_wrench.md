# Nitori's Wrench

A 64-durability repair tool sold by Kawashiro Nitori. It repairs dropped gear and damaged anvils.

> **Status:** implemented.
> **Package:** `content/item/tool/NitoriWrenchItem.java`, interactions in `event/MiscEventHandlers.java`.
> **Related:** no recipe; Nitori's `sell_nitori_wrench` trade is the only source.

## 1. What it repairs

A dropped item is repaired for **25% of its max durability**, rounded down but at least 1, capped by
its current damage. The wrench pays **1 durability**. Right-clicking an item entity that is already
full or ineligible passes through untouched.

Anvils are repaired one stage per use: `damaged_anvil` → `chipped_anvil` → `anvil`, facing
preserved. The wrench pays **8 durability**. Clicking a pristine anvil still opens the anvil menu.

## 2. Eligibility

A stack may be repaired when it is damageable and damaged, and either

* it is in `#gensokyolegacy:wrench_repairable` (trident, shield, fishing rod; the mace does not exist in
  1.20.1), or
* it is a tool or armor piece whose repair material accepts at least one item from
  `#c:ingots`.

The second rule is checked by testing every ingot in the tag through
`ItemStack#isValidRepairItem`, rather than by enumerating repair ingredients: vanilla exposes no
way to read an item's anvil repair ingredient directly. This makes custom tiers and armor materials
work for free, and leaves leather, diamond, netherite-scrap and turtle gear out because their
repair materials hold no ingot.

The extra tag is the escape hatch for gear that is useful but not anvil-repairable in vanilla:
tridents, maces, shields and fishing rods. Datapacks can add to it.

## 3. Costs and edge cases

* The wrench is damaged with `hurtAndBreak`, so it can break on the repair it performs and ignores
  durability in creative, matching every other tool.
* A broken anvil is consumed before the wrench: the block changes even when the wrench breaks.
* Repairing an item entity copies the stack, changes the copy's damage and writes it back, so the
  server syncs the new damage to the client.
* The anvil repair cancels `RightClickBlock` on both sides, which keeps the anvil menu from opening
  on the client while the server changes the block. The item-entity repair does the same for
  `EntityInteract`.
* Only landed `ItemEntity`s are targets; items in containers, hands or the world as other entity
  types are not.
