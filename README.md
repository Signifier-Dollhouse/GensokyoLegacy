# Gensokyo Legacy

A NeoForge 1.21.1 mod adding Touhou characters, structures and an RPG quest, dialog
and trade system to Minecraft. See `AGENTS.md` for the development guide.

## Content website

The `gh-page` branch also publishes a browsable index of the RPG content at
<https://signifier-dollhouse.github.io/GensokyoLegacy/>.

It is a static page with no build step: it fetches the datapack JSONs **directly from
`src/generated/resources/` in this repository**, so the site always shows the content
that actually ships in the mod.

**Why the page is served from the branch root.** GitHub Pages publishes exactly one
folder per deployment. When the source is the branch root, that folder is the whole
repository, so `src/generated/resources/...` is reachable over HTTP. Selecting `docs/`
instead would work too, but then `src/` sits outside the published folder and every
fetch 404s - Pages cannot serve files from outside the directory it publishes.

### What it shows

| Tab | Read from | Highlights |
| --- | --- | --- |
| Profile | the `character_config`, `party_taste`, `gift_preference`, `gift_data` and `structure_config` data maps, plus each character's `loot_table/party_gift/` ladder | where she lives, who she visits, what sort of party she attends, what she is glad to be given and what she leaves behind |
| Quests | `gensokyolegacy:quest` without `recurrence` | title, description, unlock **conditions**, **requirements**, rewards, conversation entry points |
| Dailies | `gensokyolegacy:quest` with `recurrence` | the same card, for the quests that come back on a cooldown |
| Trades | `gensokyolegacy:trade` | ingredients → result, stock and restock, unlock conditions, grouped into collapsible *sell to*, *buy from* and *processing* sections |
| Starters | `gensokyolegacy:dialog_starter` | the gated entry points into a conversation, with their conditions |
| Dialogs | `gensokyolegacy:dialog` | every dialog node, grouped by the conversation it belongs to, with a viewer that walks each branch |

The sidebar carries three lists side by side, and the tabs belong to the first:
**characters** (profile, quests, dailies, trades, starters and dialogs), **items** (the
guide, and where each item comes from) and **patchouli** (the guide book's own entries).
Neither of the last two belongs to a character, so each is a section of its own rather
than another tab; picking one hides the tab bar, and picking a character brings it back.
All three are addressable: `#profile/reimu`, `#quest/reimu`, `#trade/all`,
`#dialog/marisa`, `#items/decoration`, `#items/undocumented`, `#patchouli/alchemy`. Each
is a heading that folds its list away, so a reader working through one does not have to
scroll past the others; all three start open.

The item entries are the guide's own categories, in its order, plus one for the items it
never mentions. Selecting one lays its items out in the panel: the items the guide names
on their own, listed straight in, then a group for every spotlight that names more than
one thing - *Take a Seat* for the seventeen cushions, *Noren Curtains* for the
sixty-four, *Somebody's Bed* for the three beds, *Cartons, Crates and Books* for the six.
The unit is the spotlight page, not the tag: three beds named together under one title
are as much a group as four noren tags, and the groups run fewest items first, so the three
beds come before the sixty-four noren - counted as the search box leaves them, so a group it
empties leaves the order with it, and a tie falls back to the book's own order. The groups start
folded, since the panel can hold seventy of them and the point of one is to open it; an
opened group stays open across a redraw or a language switch, since the panel is rebuilt
on every keystroke of the search box and a `<details>` would otherwise forget.

Quests and dailies share one registry and one card; the tab only splits them, so a
condition linking to a quest lands on whichever of the two it actually belongs to.
Starters and dialogs are separate registries, and keeping them apart also means the
Starters tab does not have to pull in the 200+ dialog nodes.

Each trade card is titled with the item the trade is about: the ingredient going in
for a sale, the result coming out otherwise. The trade list is split into collapsible
*sell to* / *buy from* / *processing* sections, and on the quest, trade and starter cards
the conditions, requirements and rewards fold away too - all of them expanded to begin
with, so a card reads top to bottom unless you close one. Conditions inside a dialog
option stay inline, since an option is already a small block.

Below those three sits a fourth group, **Rinnosuke's shop shelves**, holding one card
per item his shop may stock: the name, the price range and the stock range he rolls when
he restocks, and nothing else - a shelf is not an offer, since the player hands nothing
over and asks for nothing. It is his and not a trade, so it appears only where he is: on
**Rinnosuke**'s own list and on **all characters**, which holds him. The same offers are
listed on each item's own page, under *where to get it*, which is where a reader who
already knows the item goes.

The tab badges count the selected character; the item list beside them counts the items
in each section. The profile badge counts characters rather than entries, since that is
what its panel holds. Picking a character, a tab or an item section clears the search box.

### The character section

The profile tab is the one that reads no RPG registry at all. Everything on it comes from
the data maps the game already keeps about each character, which is also what makes it
answerable for a character the registries have never heard of: Cirno and Suika have no
quest folder, no offer and no dialog of their own - everything the datapack says about
them is where they may turn up and what they would leave behind - and so they appear
here and nowhere in the sidebar.

| What | Where it is read from |
| --- | --- |
| Where she lives | `character_config.structure`, the same field that lets a `visit_structure` condition name Reimu's house rather than a structure id. A character with no home of her own says so, and is found through her visits instead |
| Who she visits | `structure_config.visitors`, read backwards: the guest pool is declared on the home, so it is the home that says who may turn up. Each visit carries the share of days she comes (`chance`) and how long she stays (`minStay`-`maxStay`) |
| What she is like at a party | `party_taste`, in the fields the record itself uses: her share of the draw, the reputation she declines below and earns her bonus at, the spread appeal that interests her, how much hunger counts as satisfied, how long she sits between dishes, her chance of calling it a day - rolled at the end of each sit *once she has eaten enough*, since a guest still hungry never rolls it - and the share of the appeal she ate that the host earns. A character with no row is not party-eligible at all - the map is the eligibility list - and her card says so |
| The gift she leaves behind | `loot_table/party_gift/<entity type path>`, falling back to `party_gift/default` exactly as `PartyGift` does. A ladder of one-roll pools, each gated by a *band* of appeal rather than a probability, so the card shows the band and what she gives while standing in it: one item per visit, and each item's **share of the rung** rather than the raw weight, with the weight in the tooltip - a pool rolls exactly one entry, so the weights are only how that one roll is spread |
| What she is glad to be given | `gift_preference` per category and `gift_data` per item, so a `Drink x2.0` row names the sake it doubles and what each is worth to her afterwards rather than standing as a bare multiplier. An `override` names one item instead of a category, and is listed apart |
| When she is around | the rest of `character_config`: how long a bed waits before giving up a character that has stopped ticking in, how long before it writes a new one, how far she ranges from her home, and how long she lasts with no player in sight |

The card is built from the game rather than written down, so a character added upstream
appears with nothing to update here, and a character the datapack drops disappears. The
five data maps are small and fetched with the first paint; the gift ladder is a loot
table like any other, so it is fetched when a card is drawn and its rows fill in when it
lands.

### The item section

The item list is a guide to what the mod adds and where to find it. Nothing about it is
written down in the site: every list, every source and all of the prose is read from the
repository at the paths it already lives at, so merging new content onto `gh-page` is
all it takes for the page to show it.

| What | Where it is read from |
| --- | --- |
| The item list | the generated `en_us`/`en_ud` lang file, which enumerates every `item.`/`block.` the mod registers, plus the few ids from other namespaces the mod hands out (`patchouli:guide_book`). Only the generated tables are read: the hand-authored `zh_cn.json` lags behind on purpose, and a key left for a block that has since been removed would otherwise put it back into the list with no name to show for it. A vanilla item the mod hands out is left out too - it is not something the mod adds, and it is still named wherever it is traded for. So is everything in the mod's own `website_hidden` item tag, which is how it says what the site is not to show: the two halves a dowser is merged from, and the spell cards behind a danmaku system the guide never covers. Those are what an item the guide does not mention would otherwise be listed as, so they are dropped rather than gathered under *not in the guide*. A tag inside a tag is followed, so naming `#gensokyolegacy:spell_card` covers every card in it |
| The guide | `src/main/resources/assets/gensokyolegacy/patchouli_books/<book>/<locale>/` - the in-game book's own categories and entries, with its `$(bold)`, `$(br)` and `$(br2)` macros rendered, and its spotlights followed into the item tags they name |
| Ways to obtain | `recipe/**`, including the mod's alchemy, brewing and sewing types; `trade/**`, for the offers that hand out something other than currency; the `loot_table` each quest reward names; each character's own `loot_table/party_gift/<entity type>` ladder, which is what she leaves behind after a party; and the `morichika_offers` item tag, which is what Rinnosuke stocks his shelves from. A gift is hers rather than the quest's, so its row names her, the band of appeal that reaches that rung, and the item's share of the one roll the rung makes - the same three numbers her own page draws the ladder from |
| The sidebar entries | the guide's own categories, in the book's order, plus one entry for everything it does not document |
| The panel groups | within an entry, the items the guide names on their own are listed straight in, then one collapsible group per spotlight that names several things - a tag or a list of ids - named by that page's own translated title, ordered by how many items each holds, fewest first |

Eight files and one folder are listed for the viewer rather than found by following the
content, because nothing in the RPG registries refers to them: the `currency` tag, which
decides whether a trade reads as *sell to the character* or *request a craft*; the
`morichika_offers` tag, which only `MorichikaEntity` reads; the `morichika_offer` data map
beside it, which holds the price and stock range each item is shelved at; the
`character_config` data map, whose `structure` field is what tells a `visit_structure`
condition whose house it is, so the row reads *Visiting · Reimu* rather than a structure
id; and the four the profile tab reads - `party_taste`, `gift_preference`, `gift_data` and
`structure_config` - with the `party_gift/` loot tables, which are likewise named by the
entity type they belong to rather than by anything that refers to them. An item on the
shop's tag but not in the data map is shelved at stock 1 and price 1, the default the
code documents.

An item page is its guide entry - the category it sits in, the advancement that grants
it, and the entry's prose under a heading that folds away - followed by every way to get
one, one collapsible section per kind of source, with jumps back to the quest or the
offer it came from. Below that, **Used in** reads the same recipe files backwards: what
this item is an ingredient for, each result jumping to its own page. Only recipes naming
the item directly count. A recipe taking a *tag* is not listed against its members - a
tag is a group, and crediting every cushion with every `#cushions` recipe would bury the
ones that truly need it. A brew counts, since the game fills a `<fluid>_bottle` from the
fluid and the bottle is what the player carries.

A guide page is about one item *or a whole tag of them*: Patchouli writes a tag
reference as `tag:namespace:path`, and a spotlight may name several at once under one
title - tags or plain ids or a mixture. Every member of a tag is documented by the same entry - seventeen cushions all
point at *Seats & Seat Cloths* - and an item's page says which group it was documented
under, with a link to the tag's members. Pages that belong to a *different* item stay
apart: within one entry, a cushion sees the prose about cushions and a large chair sees
the prose about large chairs, never each other's. Only a text page that opens an entry,
naming no item, is shared by all of it.

An item belongs to the **first** entry that names it, so a page that only mentions one in
passing would take it away from the entry that is really about it. Marking that page
`"_website_marker": true` - a key the book itself never reads - documents nothing and
leaves the item to whoever else names it: *Hosting a Banquet* spotlights the stools only
to say what a banquet is, and *Seats & Seat Cloths* is where a stool belongs. The marked
page is left otherwise alone. It still shows up in the guide book, and its spotlight
still links to the item, which is the only way the reader gets from the prose to the
thing it talks about.

The item list is the slow half of the page - the guide book, the tags it spotlights, the
recipes and the quest reward tables, some 400 files - and no character content needs any
of it. So it is fetched *behind* the first render rather than in front of it: the
characters are readable while it arrives, and the sidebar's items heading says
`Loading items... 140 / 385` until it lands. The patchouli list is read from the same
book and so counts the same load, saying so in its own heading; opening either section
before then waits for that load rather than starting a second one, and the count is
written into the line in place so the sidebar does not have to be rebuilt on every file.

### The patchouli section

The third sidebar list is the guide book itself rather than what it documents, and it is
navigated the same way as the item list beside it: one entry per **category**, the book's
own, in the book's own order, counted by how many entries each holds. Selecting one lays
its **entries** out in the panel, and selecting an entry opens its pages in the viewer -
the same two steps as picking an item section and then an item. `#patchouli/alchemy` is
a category, `#patchouli` is the whole book.

The item list reaches an entry *through* an item, so it splits the entry across every
item it documents and keeps only the pages about that one - seventeen cushions see the
prose about cushions and nothing else. The entry's own page reads whole: the same pages,
in the book's order, each spotlight naming what it documents with an item leading to that
item's page and a tag leading to its members. It is worth having beside the item list
rather than instead of it, since a reader usually arrives with one of two questions:
*what is this thing* - the item, with every way to get one - or *what does the book say
about it*, which is only whole from here.

Both lists are read from the same files and neither is written down anywhere, so a new
category or entry appears with nothing else to update. The categories come from the book's
own category files rather than from the entries, so a category it declares but writes no
entry for is still listed - it is a page of the book, and an empty one is better than a
missing link. An entry naming no category, or one no file declares, is filed under *No
category* rather than dropped; the book renders it as a page outside its own sections, and
so does this. Two categories can share a `sortnum`, and the book presents them one after
the other rather than interleaved, so a category's own id breaks that tie. An unknown slug,
or `#patchouli` with none, shows every entry rather than a blank panel.

### Caching

The page fetches several hundred small JSON files, so what a returning visitor pays for
depends entirely on how they are asked for. Asking plainly, the browser revalidates every
one of them on every visit - hundreds of round trips before anything can be drawn. So
every data file is asked for at its own path *plus a fingerprint*, and the browser is
told to use what it has rather than ask again:

```
src/generated/resources/data/gensokyolegacy/recipe/oak_shelf_from_dark_oak_log_stonecutting.json?v=6dbdffd2…
```

The fingerprint is an md5 of every datapack file the index points at, written into the
index as `revision` by `scripts/build_manifest.py`. It changes when - and only when - the
content does: new content merged onto this branch moves it, so the next visit fetches
afresh instead of trusting a stale copy, and one update costs one refresh rather than
every visit costing one. Only bytes are hashed, never timestamps, so a re-run that changes
nothing leaves the number alone.

Two files are deliberately left unversioned and always revalidated:

| File | Why |
| --- | --- |
| `rpg-manifest.json` | it carries the fingerprint everything else is versioned by; a stale copy would pin the page to the revision it was built with and no new content would ever be asked for again |
| `assets/lang/vanilla/*.json` | committed with the page rather than generated from the datapack, so a hand edit to one should show up without an index rebuild |

An index predating the field is not a problem: the page fetches plain paths and works
exactly as it did before.

A shaped recipe is drawn as the crafting grid with a key beneath it, since the layout is
part of the recipe; the alchemy and brewing recipes show their fluid and their extra
ingredients, since a hexbrew is brewed rather than crafted. A sewing recipe shows its
grid, the thread it uses up and the prototype it only tests against, which the machine
hands back rather than consumes.

An alchemy or brewing recipe produces a *fluid*, and the game fills a `<fluid>_bottle`
item from it, so those recipes are recorded against the bottle - the thing the player
actually carries - rather than against the fluid, which is not an item.

### Languages

The EN/中文 toggle covers three separate things, all re-resolved on every render so
a switch takes effect immediately:

| What | Where it comes from |
| --- | --- |
| Mod content: quest titles, dialog lines, mod items, blocks and entities | the mod's own lang files (`assets/gensokyolegacy/lang/{en_us,zh_cn}.json`), resolved by `assets/lib/format.js` |
| The mod's own name, `东方幻想绮谈` | `gensokyolegacy.title` in the mod's lang files, so the heading and the document title follow the toggle like any other content |
| Vanilla content: `minecraft:` items, blocks, mobs, advancements and effects | `assets/lang/vanilla/{en_us,zh_cn}.json`, generated from the game data by `scripts/build_vanilla_lang.py` |
| Interface: headings, buttons, section labels, units, error messages, `aria-label`s | the tables in `assets/lib/i18n.js` |
| Character names | `character.<folder>` in `assets/lib/i18n.js` — a short name (灵梦) keyed by the folder the character's content sits in, with the mod's full entity name (博丽灵梦) as the tooltip and the fallback |

Interface strings use positional `{0}` placeholders, so a translation may reorder the
sentence. A key missing from `zh_cn` falls back to English rather than to the key.
Anything no lang file names - a third party item, a tag, a deleted id - falls back to a
prettified id, so nothing is ever blank.

### The vanilla table

The mod's lang files carry no vanilla text, so `minecraft:iron_ingot` and
`minecraft:nether/find_fortress` would otherwise render as prettified English on the
Chinese page. `scripts/build_vanilla_lang.py` pulls those strings out of the game data
- `minecraft_1.21.1_client.jar` from NeoForm's cache for `en_us`, the downloaded asset
objects for `zh_cn` - and keeps only the keys the content actually refers to, which is
currently 81 keys rather than the game's 3000. Recipes count as content: their
ingredients are vanilla more often than not, which is most of what the item section
added. The output is committed, because the published site has no game installation to
pull from.

```sh
python3 scripts/build_vanilla_lang.py           # regenerate, after runData or a Minecraft bump
python3 scripts/build_vanilla_lang.py --check   # verify only, no game data needed
```

`--check` is what CI runs: it fails when the content names an id that no lang file can
name, when a locale is missing a key the other has, or when the file holds a key the
content no longer references. It reports, without failing, ids that nothing upstream
translates (currently `patchouli:guide_book`) and tags, which Minecraft does not
translate at all.

### Files

| Path | Purpose |
| --- | --- |
| `index.html` | page shell |
| `assets/site.css`, `assets/app.js`, `assets/lib/*.js` | styles and viewer modules |
| `assets/lib/i18n.js` | interface string tables for both locales |
| `assets/lang/vanilla/*.json` | the vanilla strings the content refers to |
| `assets/img/hakkero.png` | the logo and favicon: a copy of the mod's Mini Hakkero texture, checked against it by `scripts/check_site.py` |
| `rpg-manifest.json` | generated index of which registry, recipe, guide, loot table and data map files exist, plus their content fingerprint |
| `scripts/build_manifest.py` | regenerates that index from the datagen output |
| `scripts/build_vanilla_lang.py` | extracts the referenced vanilla strings from the game |
| `scripts/check_site.py` | parses the modules, verifies their imports, checks both locale tables and the logo |
| `.github/workflows/rpg-index.yml` | keeps the index in step with the datapack |
| `.nojekyll` | serve the tree verbatim, without Jekyll filtering |

### Setup

In the repository settings, set **Pages → Build and deployment → Source** to
*Deploy from a branch*, branch `gh-page`, folder `/ (root)`.

### Keeping it up to date

`rpg-manifest.json` is the only file CI regenerates; the datapack JSONs, the guide book
and the lang files are read live and never copied, and the vanilla table is committed
because only a Minecraft installation can produce it. Four things have to stay in step
for new content to appear:

1. **`gh-page` must contain the datapack JSONs and the guide book**, because that is the
   branch Pages serves. New datagen output - and new `patchouli_books` entries, which are
   hand-authored under `src/main/resources` rather than generated - land on your working
   branch, not on `gh-page`.
2. **`rpg-manifest.json` must list the new files.** Regenerate it after
   `./gradlew runData` with:

   ```sh
   python3 scripts/build_manifest.py
   ```

3. **`assets/lang/vanilla/*.json` must cover any new vanilla id.** If a recipe, quest or
   trade starts naming a `minecraft:` item, block, mob, advancement, effect or fluid that
   the table does not yet have, regenerate it (see above); CI fails until you do. The
   mod's own ids need nothing, since they live in the mod's lang files.

`.github/workflows/rpg-index.yml` does the first two automatically: it mirrors the RPG
datapack, the guide book and the lang files from the source branch onto `gh-page`, then
regenerates the index. GitHub only runs workflows present on the default branch, so that
one YAML file has to be copied to `main` before the automation starts. Set the
`RPG_SOURCE_BRANCH` repository variable if the site should track a branch other than
`main`.

Independently of the workflow, the page refreshes its index from the published branch
at runtime - quests, trades, starters, dialogs, recipes and guide entries alike - so
newly added files are noticed even before the index is regenerated. Note that this only
helps for files already present on `gh-page`: it cannot fetch a datapack file that only
exists on another branch.

Run `python3 scripts/check_site.py` to parse the ES modules, confirm every import
resolves, confirm that every interface string exists in both locales with matching `{0}`
slots - including the ones built at runtime, such as the character names - and confirm
that `assets/img/hakkero.png` still matches the mod's texture; it needs `pip install
tree_sitter tree_sitter_javascript` and skips the module checks if those are absent.

### A note on what gets published

Publishing the branch root also publishes the rest of the repository, including the
`libs/` jars. That is harmless for a public repository - `libs/` is already part of the
open-source tree - but it does mean the site root serves the whole mod, not just the
page.
