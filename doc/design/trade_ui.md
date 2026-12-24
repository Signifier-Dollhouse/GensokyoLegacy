# Trade screen

The trade menu shows one character's offers as a 5x3 board of icon slots, with a filter rail on
the right. The GUI texture is `textures/gui/container/trade.png` (252x240, blitted 256x240); the
reference art with baked-in buttons is not shipped, every button is a sprite.

Trade feedback and optional hover speech are defined in [trade_speech.md](trade_speech.md).
The board stays centred; the bubble uses only the free space on its left.

## Layout

| Element | Position |
| --- | --- |
| Offer slot `(col, row)` | `56 + col*32`, `39 + row*39` (col 0-4, row 0-2) |
| Price tag | `slot.x - 6`, `slot.y + 17`, 27x12 |
| Money plate | `24, 75`, 13x8 |
| Filter buttons | `x = 217`, `y = 61 + kind.ordinal()*14`, 12x12 |
| Next page | `217, 103`, 12x12 |
| Previous page | `217, 117`, 12x12 |
| Page indicator | centred, `y = 29`, only when `maxPage > 1` |
| Player inventory | `47, 157`; hotbar `+58` |

The buttons sit on the 12 px notches of the right rail, in the same order as the reference art:
trade (bag), buying (coin), processing (hammer), then next and previous.

## Offer kinds

`OfferKind` is derived from which side carries `GLTagGen.CURRENCY`:

- result is currency - `BUYING`: the character pays the player, the player hands over the
  ingredients (the "sell" side from the player's point of view).
- an ingredient is currency - `TRADE`: the player pays coins for the result.
- neither - `PROCESSING`: ingredients are worked into the result.

A currency result wins if both sides carry currency; no such offer exists in current data. The
kind decides the slot icon as well: `TRADE` and `PROCESSING` show the result, `BUYING` shows the
first ingredient (what the player gives), since the coin result is already on the price tag.

## Price tags

Each filled slot draws a 27x12 tag under it: `price_trade` (beige), `price_buying` (dark) or
`price_processing` (metal). The tag carries `¥N` where `N` is the currency ingredient count for
`TRADE` and the result count for `BUYING`; `PROCESSING` tags stay blank. The tooltip is expected
to cover the rest: a priced offer names its cost in the action line or in the tag, so only
`PROCESSING` offers, or offers with more than one ingredient, list their ingredients.

`BUYING` icons show the ingredient count in green when the player has enough for one trade and
red otherwise, mirroring the vanilla count colour. A `TRADE` price turns red when the player's
carried currency is below it.

## Money display

The coin plate on the left rail (`24, 75`, 13x8) shows how much money the player carries: the
`GLTagGen.CURRENCY` stacks in the main inventory, with `coin_stack` counted as
`GLItems.COIN_STACK_VALUE` (8) coins. The number is centred on the plate's inner box and scaled
down when it would not fit.

## Payment

`coin_stack` is worth 8 coins when an offer charges coins. If loose coins cannot cover the
price, `CoinPurse` splits just enough coin stacks into coins before the ingredients are
consumed; whatever is left over after the cost stays in the inventory as coins (the change).
The shelf's `buy` uses the same helper. Other currency ingredients, such as gold ingots, still
pay item for item.

## Filters and paging

The three filter buttons select one kind at a time. The menu opens on `TRADE` (the player's
buying page), and clicking the selected button leaves it selected. There is no combined page.
A kind with no offers is disabled; if the selected kind has no offers, its page stays empty.
Changing the filter resets to page 1.

Filtering and paging are server-authoritative, synced to the client through
`DataSlot`s in `TradeMenu`: `filter` (`kind.ordinal()`, initially `TRADE`), `available`
(one bit per kind), `page` and `maxPage`. Button clicks reuse `clickMenuButton` with
`PAGE_PREV = -1`, `PAGE_NEXT = -2` and `-3 - kind.ordinal()` for the filters.

Each button sprite is a three-texture set: `tab_<kind>_normal`, `tab_<kind>_hover` and
`tab_<kind>_disabled`; pagination uses `next_*` and `prev_*` the same way. The hover texture
also marks the selected filter, the disabled texture is shown both while the button is
pressed (mouse held down) and when the button is unavailable.

## Stock

`TradeAttachment` tracks the remaining trades per offer and the tooltip shows
`remaining/max`. An offer stays on the board at 0 stock. `TradeMenu.clickMenuButton`
checks stock on the server before checking payment and reports `out_of_stock` to the client,
which shakes that offer's icon. The client waits for server stock updates instead of predicting trades.

## Shop animation

A rig may play a trade sequence: a start clip before the menu, a loop while it is open, and an end
clip after it closes. Nitori triggers `shop_start` and `shop_end` as one-shots. Mystia's stall clips
instead form a single state animation: the loop enters through `work_start`, holds `work`, and plays
`work_end` once when the flag falls before idle or walk resumes.

The menu cannot open in the same tick as the start clip and still show it, so `TradeHandle` asks the
character's `GeoYoukaiAnim#tradeIntroTicks` how long to wait. Nitori and Mystia answer; every other rig
opens at once. While the countdown runs, `TalkModule` keeps the conversation alive and closes the
dialog screen, so the player watches the intro instead of the old topic list.

The loop is driven by the synced `TRADING` flag, not a one-shot: a player who joins mid-trade or
reloads their resources still sees it. `TradeMenu.removed` clears the flag and triggers `shop_end`;
Mystia's state controller reads the cleared flag itself and plays `work_end`. If a save is taken while
the flag is set, `TalkModule` clears it on the first tick with no talk target, so a reloaded entity
cannot resume the shop pose with no menu.

## Daily stock

`DailyChanceCondition(salt, chance)` hides an offer unless a roll passes. `chance` is a
fraction from 0 to 1. The roll is seeded from `level.getGameTime() / 24000` and `salt`, so
it is fixed for the whole game day, changes at dawn, and is independent for each entry.
`salt` is the trade's id, which keeps the roll stable across datapack reloads and lets two
entries with the same chance disagree.

Each shop declares its own `DAILY_CHANCE` constant. The three vanilla-item-for-coin sets
use `0.2`: Morichika has nine `sell_*`, Reimu nine, Nitori twelve `buy_*`, so the expected
number on offer on any day is thirty times one fifth, six. The condition is ANDed with the
other gates, so a line that is still quest-locked stays hidden even when its roll passes.
