// Rendering of every datapack node: conditions, requirements, rewards, dialog
// options, and the cards that group them.

import { append, clear, h } from "./dom.js";
import {
  advancementLabel,
  characterLabel,
  effectLabel,
  entityLabel,
  fluidLabel,
  formatTicks,
  ingredientId,
  isTagIngredient,
  itemLabel,
  kindOf,
  label,
  prettify,
  t,
  ticks,
} from "./format.js";
import { tr, trPlural } from "./i18n.js";
import {
  giftItemsByType,
  guideEntryOf,
  guideLocale,
  guideSubjects,
  loadDialog,
  loadEntityTag,
  loadGiftTable,
  loadItemTag,
  loadLootTable,
  SHOPKEEPER,
  store,
} from "./store.js";

// ---------------------------------------------------------------------------
// fragments
// ---------------------------------------------------------------------------

export function pill(kind, text, title) {
  return h("span", { class: `pill ${kind}`, title, text });
}

/** A character badge: short name, with their full in-game name in the tooltip. */
export function characterPill(entity) {
  return pill("accent", characterLabel(entity), entityLabel(entity));
}

/**
 * An ingredient's display name: an explicit `text` override, the game's name for a
 * plain item, or a marked id for a tag, which the game never translates.
 */
function ingredientName(ingredient) {
  if (ingredient?.text) return ingredient.text;
  const id = ingredientId(ingredient);
  return isTagIngredient(ingredient) ? `#${prettify(id)}` : itemLabel(id);
}

/** An item or item tag, with its required count. */
function itemPill(ingredient) {
  const node = pill("item", "", ingredientId(ingredient));
  if (isTagIngredient(ingredient)) node.classList.add("tag");
  append(node, [
    ingredientName(ingredient),
    ingredient.count !== undefined ? " " : "",
    ingredient.count !== undefined ? h("span", { class: "n", text: `x${ingredient.count}` }) : null,
  ]);
  return node;
}

export function ingredientList(ingredients) {
  return h("div", { class: "pill-stack" }, ...(ingredients ?? []).map(itemPill));
}

/** A stat label paired with its value - the shape of every list row. */
function entry(kind, ...body) {
  return h(
    "li",
    {},
    h("div", { class: "entry" }, h("span", { class: "entry-kind", text: kind }), h("div", { class: "entry-body" }, ...body)),
  );
}

/** A section with a heading, containing `entry` rows. */
export function section(name, ...rows) {
  if (!rows.length) return null;
  return h("section", {}, h("p", { class: "section-label", text: name }), h("ul", { class: "list" }, ...rows));
}

/**
 * The summary of a collapsible section: the marker plus the label. The marker is a
 * real character rather than a list marker, so the row height stays the same open or
 * closed and the rotation can be animated.
 */
function collapsibleHead(name) {
  return h("summary", { class: "section-label" }, h("span", { class: "marker", text: "▸" }), name);
}

/**
 * The same rows under a heading that folds away. Expanded by default, since a card
 * is mostly read by scrolling past it; the marker comes from the stylesheet so the
 * summary keeps the quiet look of an inline section label.
 */
export function collapsibleSection(name, ...rows) {
  if (!rows.length) return null;
  return h("details", { class: "section", open: true }, collapsibleHead(name), h("ul", { class: "list" }, ...rows));
}

/** As `collapsibleSection`, but for prose rather than rows - a guide entry's pages. */
export function collapsibleBlock(name, ...blocks) {
  const content = blocks.filter(Boolean);
  if (!content.length) return null;
  return h("details", { class: "section", open: true }, collapsibleHead(name), ...content);
}

/**
 * A collapsible group of cards or rows, labelled with how many it holds. Native
 * `<details>` so it opens, closes and reports its state without any wiring, and it
 * is dropped entirely when empty rather than showing an empty heading.
 */
export function collapsible(name, count, content, className = "grid") {
  if (!count) return null;
  return h(
    "details",
    { class: "collapse", open: true },
    h("summary", {}, h("span", { text: name }), h("span", { class: "count", text: String(count) })),
    h("div", { class: className }, content),
  );
}

function code(value) {
  return h("code", { class: "mono", text: value });
}

/** A button that filters the current tab down to one entry. */
function focusLink(text, onClick, title) {
  return h("button", { class: "linkish", type: "button", title, onclick: onClick, text });
}

function rawJson(file, data) {
  return h(
    "details",
    { class: "raw" },
    h("summary", { text: tr("raw.summary") }),
    h("pre", { text: JSON.stringify(data, null, 2) }),
    h(
      "p",
      { class: "entry-note" },
      tr("raw.loadedFrom"),
      h("a", { href: file, target: "_blank", rel: "noopener", text: file.replace(/^src\/generated\/resources\//, "") }),
    ),
  );
}

function cardHead(title, id, badges) {
  return h(
    "div",
    { class: "card-head" },
    h("div", {}, h("h3", { text: title }), h("p", { class: "card-id mono", text: id })),
    badges?.length ? h("div", { class: "badges" }, ...badges) : null,
  );
}

// ---------------------------------------------------------------------------
// loot table
// ---------------------------------------------------------------------------

/**
 * How many of a drop a single roll yields. Datagen writes an exact count as a bare
 * number and a range as a min/max provider, so both shapes have to be read; `null`
 * when the entry says nothing, which means a single item.
 */
function dropCount(drop) {
  const setCount = (drop.functions ?? []).find((fn) => fn.function === "minecraft:set_count");
  const count = setCount?.count;
  if (typeof count === "number") return String(Math.floor(count));
  if (count?.min !== undefined && count?.max !== undefined) {
    return `${Math.ceil(count.min)}-${Math.floor(count.max)}`;
  }
  return count?.value !== undefined ? String(Math.floor(count.value)) : null;
}

/** Reduces a loot table to the part a player cares about: rolls and possible drops. */
function lootNode(id) {
  const list = h("ul", { class: "list" }, h("li", { class: "entry-note", text: tr("loot.loading") }));
  const node = h("div", { class: "weights" }, code(id), list);

  loadLootTable(id).then((table) => {
    clear(list);
    if (!table) {
      list.append(h("li", { class: "entry-note", text: tr("loot.failed", id) }));
      return;
    }
    for (const [index, pool] of (table.pools ?? []).entries()) {
      const rolls = Math.round(pool.rolls ?? 0) + Math.round(pool.bonus_rolls ?? 0);
      const drops = (pool.entries ?? []).map((drop) => {
        const range = dropCount(drop);
        const node = pill("item", itemLabel(drop.name), range ? tr("loot.perDrop", range) : (drop.name ?? ""));
        // The count is the whole point of a drop, so it is shown rather than hidden
        // in the tooltip; a pool without one always yields a single item.
        if (range) append(node, [h("span", { class: "n", text: ` x${range}` })]);
        return node;
      });
      list.append(
        entry(
          tr("loot.pool", index + 1),
          h("div", { text: tr("loot.rolls", rolls) }),
          h("div", { class: "pill-stack" }, ...drops),
        ),
      );
    }
  });

  return node;
}

// ---------------------------------------------------------------------------
// conditions
// ---------------------------------------------------------------------------

/** Renders an `EntityPredicate`: either one entity type or a `#tag` of them. */
function entityTarget(target) {
  const id = target?.type;
  if (typeof id !== "string") return pill("item", tr("tag.unknownTarget"));
  if (!id.startsWith("#")) return pill("item", entityLabel(id), id);
  const known = Boolean(store.manifest.entityTags[id]);
  return focusLink(
    `#${prettify(id)}`,
    () => showEntityTag(id),
    known ? tr("tag.showMembers") : tr("tag.vanilla", id),
  );
}

/** Opens a dialog listing the members of an entity type tag. */
async function showEntityTag(id) {
  const members = await loadEntityTag(id);
  openViewer(
    `#${prettify(id)}`,
    members
      ? h("ul", { class: "list" }, ...[...members].map((value) => entry("", pill("item", entityLabel(value), value))))
      : h("p", { class: "entry-note", text: tr("tag.baseMod") }),
  );
}

/** A player-built home rather than a character's, which no character config names. */
const CUSTOM_STRUCTURE = "gensokyolegacy:custom_structure";

/**
 * Who lives in the structure a `visit_structure` condition names.
 *
 * Every player-built home shares one id (`StructureKey.CUSTOM`), so a condition naming
 * it is about any of them and has no character to show. A structure with no character
 * behind it falls back to its own prettified id, which is still the truth about it.
 */
function hostOfStructure(structure) {
  if (structure === CUSTOM_STRUCTURE) return h("span", { text: tr("cond.visiting.custom") });
  const host = store.structureHosts.get(structure);
  return host ? characterPill(host) : pill("item", prettify(structure));
}

export function conditionNode(condition, onQuestLink) {
  switch (kindOf(condition)) {
    case "has_quest_completed": {
      const quest = store.quests.get(condition.quest);
      const text = quest?.title ? label(quest.title) : condition.quest;
      return entry(
        tr("cond.quest"),
        // A link is only useful where a quest list is on screen to link to.
        onQuestLink && quest?.title
          ? focusLink(text, () => onQuestLink(condition.quest), condition.quest)
          : h("span", { title: condition.quest, text }),
      );
    }
    case "has_advancement":
      return entry(
        condition.invert ? tr("cond.notYet") : tr("cond.advancement"),
        h("span", { text: advancementLabel(condition.advancement) }),
        h("div", { class: "entry-note" }, code(condition.advancement)),
      );
    case "has_item":
      return entry(tr("cond.items"), ingredientList(condition.ingredients));
    case "timer":
      return entry(
        condition.invert ? tr("cond.ready") : tr("cond.cooldown"),
        code(condition.key),
        condition.invert ? null : h("span", { class: "entry-note", text: tr("cond.elapsed") }),
      );
    case "self_reputation":
      return entry(
        tr("cond.reputation"),
        h("span", {
          text: condition.invert
            ? tr("cond.reputation.below", condition.reputation)
            : tr("cond.reputation.atLeast", condition.reputation),
        }),
        h("span", { class: "entry-note", text: tr("cond.reputation.withCharacter") }),
      );
    case "other_reputation":
      return entry(
        tr("cond.reputation"),
        h("span", { text: tr("cond.reputation.atLeast", condition.reputation) }),
        h("span", { class: "entry-note", text: tr("cond.reputation.with", characterLabel(condition.character)) }),
      );
    case "any":
      return h(
        "li",
        {},
        h("div", { class: "entry" }, h("span", { class: "entry-kind", text: tr("cond.anyOf") })),
        h("ul", { class: "nested" }, ...(condition.conditions ?? []).map((node) => conditionNode(node, onQuestLink))),
      );
    case "home_bound":
      // Whether the character is at their own home, which is what separates content
      // said to the resident from content said to a guest - `invert` asks for the guest.
      return entry(
        tr("cond.home"),
        h("span", { text: condition.invert ? tr("cond.home.visiting") : tr("cond.home.own") }),
      );
    case "visit_structure":
      // A guest says different things at different houses, so this names the host
      // rather than the structure: `CharacterConfig` says which home is whose.
      return entry(
        tr("cond.visiting"),
        hostOfStructure(condition.structure),
        h("div", { class: "entry-note" }, code(condition.structure)),
      );
    default:
      return entry(tr("cond.generic"), code(condition.type));
  }
}

function conditionRows(conditions, onQuestLink) {
  return (conditions ?? []).map((condition) => conditionNode(condition, onQuestLink));
}

/** Conditions as a collapsible block, for the cards. */
export function conditionsBlock(conditions, onQuestLink) {
  return collapsibleSection(tr("section.conditions"), ...conditionRows(conditions, onQuestLink));
}

/** Conditions laid out inline, for a dialog option, which is already a small block. */
export function conditionsNode(conditions, onQuestLink) {
  return section(tr("section.conditions"), ...conditionRows(conditions, onQuestLink));
}

// ---------------------------------------------------------------------------
// requirements
// ---------------------------------------------------------------------------

export function requirementNode(key, requirement) {
  switch (kindOf(requirement)) {
    case "submit_item":
      return entry(key || tr("req.submit"), ingredientList(requirement.ingredients));
    case "has_item":
      return entry(key || tr("req.carry"), ingredientList(requirement.ingredients));
    case "kill_mob":
      // The text is the objective as the player sees it ("Exterminate skeletons"),
      // so the entity predicate is shown alongside it as the target list.
      return entry(
        key || tr("req.kill"),
        h("span", { text: requirement.text ? label(requirement.text) : tr("req.defeat") }),
        h("span", { class: "n", text: ` x${requirement.count}` }),
        " ",
        entityTarget(requirement.target),
      );
    case "kill_enemy":
      return entry(
        key || tr("req.kill"),
        h("span", { text: requirement.text ? label(requirement.text) : tr("req.defeatEnemies") }),
        h("span", { class: "n", text: ` x${requirement.count}` }),
      );
    case "raid_victory":
      return entry(
        key || tr("req.raid"),
        h("span", { text: requirement.text ? label(requirement.text) : tr("req.winRaid") }),
        h("span", { class: "n", text: ` x${requirement.count}` }),
      );
    case "roll_item":
      return h(
        "li",
        {},
        h("div", { class: "entry" }, h("span", { class: "entry-kind", text: key || tr("req.randomLoot") })),
        lootNode(requirement.table),
      );
    case "koishi_hat":
      // KoishiHatRequirement#getDesc returns nothing, so this objective is never
      // shown in game: it completes as a side effect of picking up the hat.
      return entry(
        key || tr("req.hidden"),
        h("span", { text: tr("req.koishiHat", itemLabel("gensokyolegacy:koishi_hat")) }),
        h("div", { class: "entry-note", text: tr("req.hiddenNote") }),
      );
    default:
      return entry(key || tr("req.generic"), code(requirement.type));
  }
}

export function requirementsNode(requirements) {
  const entries = Object.entries(requirements ?? {});
  return collapsibleSection(
    tr("section.requirements"),
    ...entries.map(([key, value]) => requirementNode(key, value)),
  );
}

// ---------------------------------------------------------------------------
// rewards
// ---------------------------------------------------------------------------

export function rewardNode(reward) {
  switch (kindOf(reward)) {
    case "exp":
      return entry(tr("reward.exp"), h("span", { text: tr("reward.expValue", reward.point) }));
    case "reputation":
      return entry(
        tr("reward.reputation"),
        h("span", { text: `+${reward.reputation}` }),
        h("span", {
          class: "entry-note",
          text: tr("reward.reputationDetail", reward.soft_cap, reward.cap_increase, reward.max_cap),
        }),
      );
    case "loot_table":
      return h(
        "li",
        {},
        h("div", { class: "entry" }, h("span", { class: "entry-kind", text: tr("reward.loot") })),
        lootNode(reward.table),
      );
    default:
      return entry(tr("reward.generic"), code(reward.type));
  }
}

export function rewardsNode(rewards) {
  return collapsibleSection(tr("section.rewards"), ...(rewards ?? []).map(rewardNode));
}

// ---------------------------------------------------------------------------
// dialog options
// ---------------------------------------------------------------------------

function actionsNode(actions) {
  if (!actions?.length) return null;
  return h(
    "div",
    { class: "pill-stack" },
    ...actions.map((action) => {
      switch (kindOf(action)) {
        case "start_quest":
          return pill("reward", tr("action.startQuest"));
        case "complete_quest":
          return pill("reward", tr("action.completeQuest"));
        case "give_mob_effect": {
          const amplifier = action.amplifier ? ` ${"I".repeat(action.amplifier + 1)}` : "";
          return pill(
            "condition",
            `${effectLabel(action.effect)} ${formatTicks(action.duration)}${amplifier}`,
            action.effect,
          );
        }
        case "set_timer":
          return pill("condition", `${action.key} ${formatTicks(action.delay)}`);
        default:
          return pill("condition", action.type);
      }
    }),
  );
}

/** One dialog option. `onNext` follows the option's `next` link. */
function optionNode(option, onNext) {
  const group = kindOf(option) === "group" ? label(option.group) : null;
  const next = typeof option.next === "string" ? option.next : null;
  const continueButton = () =>
    h("button", { class: "linkish", type: "button", text: tr("option.continue"), onclick: () => onNext(next) });

  return h(
    "div",
    { class: "option" },
    h(
      "div",
      { style: "flex:1;min-width:0" },
      group ? h("div", { class: "option-group", text: group }) : null,
      h("div", { class: "option-text", text: label(option.text) }),
      h(
        "div",
        { class: "option-meta" },
        option.conditions?.length ? pill("condition", tr("option.conditions", option.conditions.length)) : null,
        option.actions?.length ? pill("reward", tr("option.actions", option.actions.length)) : null,
      ),
      conditionsNode(option.conditions, null),
      actionsNode(option.actions),
      kindOf(option) === "random"
        ? h(
            "ul",
            { class: "list weights" },
            ...(option.entries ?? []).map((entry) =>
              h(
                "li",
                { class: "starter-row" },
                pill("requirement", tr("option.weight", entry.weight)),
                actionsNode(entry.actions),
                typeof entry.next === "string"
                  ? h("button", { class: "linkish", type: "button", text: tr("option.continue"), onclick: () => onNext(entry.next) })
                  : h("span", { class: "entry-note", text: tr("option.endsHere") }),
              ),
            ),
          )
        : null,
    ),
    next ? continueButton() : null,
  );
}

// ---------------------------------------------------------------------------
// modal viewer
// ---------------------------------------------------------------------------

/**
 * The dialog element, created if the page did not provide one. Resolving it
 * lazily keeps this module usable on its own: an import-time failure here would
 * take every view down with it.
 */
function viewerElement() {
  let element = document.querySelector("#viewer");
  if (element) return element;
  element = h("dialog", { id: "viewer", class: "viewer", "aria-label": tr("a11y.detail") });
  document.body.append(element);
  return element;
}

const viewerTitle = h("h2", {});
const viewerBody = h("div", { class: "viewer-body" });
let trail = [];

function openViewer(title, ...content) {
  const element = viewerElement();
  viewerTitle.textContent = title;
  append(clear(viewerBody), content);
  trail = [];
  if (!element.open) element.showModal();
}

export function closeViewer() {
  const element = viewerElement();
  if (element.open) element.close();
  trail = [];
}

/** Builds the dialog chrome once, on first use. */
function mountViewer() {
  const element = viewerElement();
  if (element.dataset.mounted) return element;
  element.dataset.mounted = "true";
  element.append(
    h(
      "div",
      { class: "viewer-head" },
      viewerTitle,
      h(
        "div",
        { class: "option-meta" },
        // `data-i18n` keeps the chrome translated if the language changes while
        // the viewer is open, since the head is only built once.
        h("button", {
          class: "linkish",
          type: "button",
          "data-i18n": "viewer.back",
          text: tr("viewer.back"),
          onclick: () => (trail.length > 1 ? renderTrail() : closeViewer()),
        }),
        h("button", {
          class: "linkish",
          type: "button",
          "data-i18n": "viewer.close",
          text: tr("viewer.close"),
          onclick: closeViewer,
        }),
      ),
    ),
    viewerBody,
  );
  return element;
}

/** Walks the dialog graph from `startId`, keeping a trail for the back button. */
export function openDialogViewer(startId) {
  const element = mountViewer();
  trail = [startId];
  if (!element.open) element.showModal();
  renderTrail();
}

function renderTrail() {
  const id = trail.at(-1);
  viewerTitle.textContent = prettify(id.split("/").pop());
  clear(viewerBody);

  loadDialog(id).then((dialog) => {
    if (trail.at(-1) !== id) return; // navigated away while loading
    if (!dialog) {
      viewerBody.append(h("p", { class: "empty", text: tr("dialog.failed", id) }));
      return;
    }

    const go = (next) => {
      trail.push(next);
      renderTrail();
    };

    append(viewerBody, [
      h("p", { class: "dialog-line", text: label(dialog.text) }),
      h("p", { class: "card-id mono", text: id }),
      dialog.animations?.length
        ? h("div", { class: "pill-stack" }, ...dialog.animations.map((animation) => pill("condition", animation)))
        : null,
      dialog.options?.length
        ? h("div", { class: "option-list" }, ...dialog.options.map((option) => optionNode(option, go)))
        : h("p", { class: "entry-note", text: tr("dialog.end") }),
    ]);
  });
}

/** Opens the members of an item tag. */
export async function showItemTag(id) {
  const members = await loadItemTag(id);
  openViewer(
    `#${prettify(id)}`,
    members
      ? h(
          "ul",
          { class: "list" },
          ...[...members].map((value) =>
            entry(
              "",
              pill("item", itemLabel(value), value),
              members.size > 1 ? h("span", { class: "entry-note", text: tr("tag.others", members.size - 1) }) : null,
            ),
          ),
        )
      : h("p", { class: "entry-note", text: tr("tag.baseMod") }),
  );
}

// ---------------------------------------------------------------------------
// cards
// ---------------------------------------------------------------------------

export function questCard(entryData, quest, onQuestLink) {
  const points = [
    [tr("quest.offer"), quest.initialDialog],
    [tr("quest.followUp"), quest.followUpDialog],
    [tr("quest.handIn"), quest.completionDialog],
  ].filter(([, option]) => option);

  return h(
    "article",
    { class: "card" },
    cardHead(quest.title ? label(quest.title) : entryData.id, entryData.id, [
      quest.recurrence
        ? pill("requirement", tr("quest.cooldown", formatTicks(quest.recurrence.cooldown)))
        : pill("condition", tr("quest.oneTime")),
      characterPill(quest.character),
    ]),
    quest.description ? h("p", { class: "card-desc", text: label(quest.description) }) : null,
    conditionsBlock(quest.conditions, onQuestLink),
    requirementsNode(quest.requirements),
    rewardsNode(quest.rewards),
    points.length
      ? section(
          tr("section.conversation"),
          ...points.map(([name, option]) =>
            entry(
              name,
              h("span", { text: label(option.text) }),
              typeof option.next === "string"
                ? h("button", {
                    class: "linkish",
                    type: "button",
                    text: tr("quest.openDialog"),
                    onclick: () => openDialogViewer(option.next),
                  })
                : null,
            ),
          ),
        )
      : null,
    rawJson(entryData.file, quest),
  );
}

/**
 * Classifies an offer the way the trade screen does.
 *
 * `TradeOffer#isSellOffer` answers "does this hand out a non-currency item?", and
 * `TradeScreen#actionText` then splits that into three cases:
 *   - not a sell offer                      -> the player hands over the ingredients
 *   - sell offer, an ingredient is currency  -> the player pays currency
 *   - sell offer, otherwise                  -> the character makes it
 */
export function tradeKind(trade) {
  // `loadCurrencyTag` leaves a set here even when the tag itself could not be read.
  const currency = store.tags.get("gensokyolegacy:currency");
  const isCurrency = (id) => Boolean(currency?.has(id));

  const resultIsCurrency = isCurrency(trade.result?.id);
  const single = (trade.ingredients?.length ?? 0) === 1 ? trade.ingredients[0] : null;
  const ingredientIdOfSingle = ingredientId(single);

  // TradeOffer#isSellOffer(): "does this hand out something that is not currency?"
  const isSellOffer =
    !resultIsCurrency || !single
      ? true
      : isCurrency(ingredientIdOfSingle) && single.count > trade.result.count;

  if (!isSellOffer) return "sell";
  return (trade.ingredients ?? []).some((ingredient) => isCurrency(ingredientId(ingredient))) ? "buy" : "craft";
}

// The card title for each kind of offer, taking the item the trade is about.
// Resolved on every render so that a language switch is picked up without
// rebuilding the card.
const TRADE_TITLES = {
  sell: (item) => tr("trade.title.sell", item),
  buy: (item) => tr("trade.title.buy", item),
  craft: (item) => tr("trade.title.craft", item),
};

/** Section heading for a kind of offer; used to group the cards. */
export function tradeTitle(kind) {
  return tr(`trade.group.${kind}`);
}

/**
 * The item a card is about. Selling hands the ingredients over, so the interesting
 * item is the one going in; buying and crafting are about what comes out. Note that
 * a result is spelled `{id}`, unlike an ingredient's `{item}`.
 */
function tradeItemOfInterest(trade, kind) {
  if (kind === "sell") return ingredientName(trade.ingredients?.[0]);
  return trade.result?.text ?? itemLabel(trade.result?.id);
}

export function tradeCard(entryData, trade) {
  const kind = tradeKind(trade);
  const stock = trade.recurrence?.maxStock;
  const restock = trade.recurrence?.restockTime;

  return h(
    "article",
    { class: "card" },
    cardHead(TRADE_TITLES[kind](tradeItemOfInterest(trade, kind)), entryData.id, [
      characterPill(trade.character),
      stock ? pill("requirement", tr("trade.stock", stock)) : null,
      restock ? pill("condition", tr("trade.restock", formatTicks(restock))) : null,
    ]),
    h(
      "div",
      { class: "trade-flow" },
      ingredientList(trade.ingredients),
      h("span", { class: "arrow", text: "->" }),
      pill("reward", itemLabel(trade.result?.id), trade.result?.id),
      h("span", { class: "n", text: `x${trade.result?.count ?? 1}` }),
    ),
    conditionsBlock(trade.conditions, null),
    rawJson(entryData.file, trade),
  );
}

/**
 * Rinnosuke's shelves as cards, for the trade tab beside the offers.
 *
 * A shelf is not an offer: the player hands nothing over and asks for nothing, and he
 * rolls the price and the stock himself when he restocks. So it is a group of its own
 * rather than a fourth kind of trade, and it belongs where he is - his own character, or
 * all of them. Sorted by name, since the shop has no order of its own to keep.
 */
export function shelfCards(offers) {
  return [...offers]
    .sort(([a], [b]) => itemLabel(a).localeCompare(itemLabel(b)))
    .map(([id, offer]) =>
      h(
        "article",
        { class: "card" },
        cardHead(tr("trade.title.shelf", itemLabel(id)), id, [
          characterPill(SHOPKEEPER),
          pill("requirement", tr("item.shelfPrice", countRange(offer.minPrice, offer.maxPrice))),
          pill("condition", tr("item.shelfStock", countRange(offer.minStock, offer.maxStock))),
        ]),
        h("p", { class: "entry-note", text: tr("item.shelfNote") }),
      ),
    );
}

export function starterCard(entryData, starter) {
  return h(
    "article",
    { class: "card" },
    cardHead(label(starter.text), entryData.id, [
      characterPill(starter.character),
      starter.weight !== undefined ? pill("requirement", tr("option.weight", starter.weight)) : null,
    ]),
    h(
      "div",
      { class: "starter-row" },
      typeof starter.dialog === "string"
        ? h("button", {
            class: "linkish",
            type: "button",
            text: tr("dialog.startConversation"),
            onclick: () => openDialogViewer(starter.dialog),
          })
        : null,
    ),
    conditionsBlock(starter.conditions, null),
    rawJson(entryData.file, starter),
  );
}

// ---------------------------------------------------------------------------
// the item section
// ---------------------------------------------------------------------------

/** A fluid as it appears in the alchemy pot, which is not yet an item. */
function fluidPill(id) {
  return pill("fluid", fluidLabel(id), id);
}

/** How many ways there are to get an item, as one number. */
function sourceCount(item) {
  return item.recipes.length + item.trades.length + item.drops.length + item.gifts.length + (item.shelf ? 1 : 0);
}

/**
 * One row of the item list. The detail is a page away rather than inline, since there
 * are hundreds of items and only one of them is being read.
 */
export function itemRow(item, onOpen) {
  const ways = sourceCount(item);
  return h(
    "li",
    { class: "starter-row" },
    h("button", { class: "linkish", type: "button", text: itemLabel(item.id), title: item.id, onclick: onOpen }),
    h("span", { class: "card-id mono", text: item.id }),
    ways ? h("span", { class: "entry-note", text: trPlural("item.ways", ways, ways) }) : null,
  );
}

/** The name of the guide category an entry sits in, which the book spells out. */
export function guideCategoryName(guide) {
  return categoryName(guide.book, guide.category);
}

/** A category's own name, read from the book's category file. */
export function categoryName(book, id) {
  return guideLocale(book).categories.get(id)?.data?.name ?? prettify(id);
}

/**
 * The guide's own name for a group of items: the title of the spotlight that named them,
 * which is translated. A tag id is not translated, so it is only a fallback, and one is
 * needed because a group may be named by ids - the subject is then the id itself.
 */
export function guideGroupName(guide) {
  const data = guideEntry(guide)?.data;
  return guideSubjects(data).entries.get(guide.subject)?.pages[0]?.title ?? prettify(guide.tag ?? guide.subject);
}

/** A category's position in the book, which is the order the sidebar entries follow. */
export function guideSortnum(book, id) {
  return guideLocale(book).categories.get(id)?.data?.sortnum ?? Infinity;
}

/**
 * An entry's page in the active language. The files are per locale, so the text is
 * looked up rather than kept, and an entry a translation has not caught up with falls
 * back to the English one instead of disappearing.
 */
function guideEntry(guide) {
  return guideEntryOf(guide.book, guide.id);
}

/** The entry's own title, which the book spells out per locale. */
export function guideEntryName(guide) {
  return guideEntry(guide)?.data?.name ?? prettify(guide.id);
}

/**
 * The item page: the guide entry that documents it, then every way to get one. The
 * links come from the caller, since jumping to a quest or an offer is a navigation
 * the panels own rather than something this module can do on its own.
 */
export function openItemViewer(id, links = {}) {
  const item = store.items.get(id);
  if (!item) return;
  mountViewer();
  openViewer(
    itemLabel(id),
    h("p", { class: "card-id mono", text: id }),
    item.guide ? guideSection(item) : h("p", { class: "entry-note", text: tr("item.noGuide") }),
    sourcesSection(item, links),
    usageSection(item, links),
  );
}

function guideSection(item) {
  const { book, id, subject, tag } = item.guide;
  const page = guideEntry(item.guide);
  const data = page?.data ?? {};
  // Resolved here rather than stored, so the prose follows the language toggle.
  const { shared, entries } = guideSubjects(data);
  const pages = [...shared, ...(entries.get(subject)?.pages ?? [])];
  return h(
    "section",
    { class: "guide" },
    h("p", { class: "section-label", text: tr("item.category") }),
    h("p", { class: "entry-note", text: guideCategoryName(item.guide) }),
    // A tag spotlight documents every member at once, so the item's page says which
    // group it was documented under rather than implying the page is only about it.
    tag
      ? h(
          "p",
          { class: "entry-note" },
          tr("item.guideTag"),
          pill("item tag", `#${prettify(tag)}`, tag),
          focusLink(tr("tag.showMembers"), () => showItemTag(tag), tag),
        )
      : null,
    data.advancement
      ? h("p", { class: "entry-note" }, `${tr("item.advancement")}: ${advancementLabel(data.advancement)}`)
      : null,
    // The prose folds away: it is the longest thing on the page, and the sources
    // below it are what a reader usually came for.
    collapsibleBlock(tr("item.guide"), ...pages.map((block) => guideBlock(block, item.id))),
    rawJson(page?.file, data),
    h("p", { class: "entry-note" }, `${label(book.definition?.name)} · ${id}`),
  );
}

/** A spotlight introduces an item with a title; a text page is just prose. */
function guideBlock(page, itemId) {
  if (page.type !== "patchouli:spotlight") return guideText(page.text, itemId);
  return h(
    "div",
    { class: "guide-spotlight" },
    guideText(page.text, page.item ?? itemId),
    page.title ? h("p", { class: "guide-title", text: page.title }) : null,
  );
}

/** Splits on a capturing group, so odd indices are the macro names. */
const MACRO = /\$\(([a-z0-9_]*)\)/i;

/**
 * A guide page's text. Patchouli's macros are inline commands rather than markup:
 * `$(bold)` turns bold on and the `$()` after it turns bold off again, `$(br)` and
 * `$(br2)` break the line. Anything unrecognised is left exactly as written, so a
 * macro this renderer does not know shows up rather than silently disappearing.
 */
function guideText(text, itemId) {
  const node = h("p", { class: "guide-text" });
  const styles = []; // the open <b> elements, innermost last; text lands in the last
  const write = (value) => (styles.at(-1) ?? node).append(document.createTextNode(value));
  const here = () => styles.at(-1) ?? node;

  for (const [index, part] of String(text ?? "").split(MACRO).entries()) {
    if (index % 2 === 0) {
      if (part) write(part);
      continue;
    }
    switch (part.toLowerCase()) {
      case "bold":
        styles.push(h("b", {}));
        node.append(styles.at(-1));
        break;
      case "":
        styles.pop();
        break;
      case "br":
        here().append(h("br"));
        break;
      case "br2":
        here().append(h("br"), h("br"));
        break;
      case "item":
      case "thing":
        write(itemLabel(itemId));
        break;
      default:
        write(`$(${part})`);
    }
  }
  return node;
}

/**
 * What the item is an ingredient for: the same recipes, read backwards.
 *
 * The mirror of the sources section, and built the same way from the recipe index, so
 * the two never disagree about what a recipe makes. A recipe naming a tag is not
 * counted, since a tag is a group rather than an ingredient of each of its members - the
 * recipe that takes `#gensokyolegacy:cushions` is not listed here for a particular
 * cushion. A brew counts, since the game fills a bottle from the fluid and the bottle is
 * what the player carries.
 */
function usageSection(item, links) {
  if (!item.usedIn.length) return null;
  return section(
    tr("item.usedIn"),
    ...item.usedIn.map((usage) =>
      entry(
        tr(`recipe.type.${kindOf(usage.recipe)}`),
        usageOutput(usage),
        links.item ? focusLink(tr("item.openItem"), () => links.item(usage.output), usage.output) : null,
      ),
    ),
  );
}

/** The item a recipe makes, which for a brew is the bottle the game fills from the fluid. */
function usageOutput(usage) {
  const count = usage.recipe.result?.count;
  const node = pill("reward", itemLabel(usage.output), usage.output);
  if (count > 1) node.append(h("span", { class: "n", text: ` x${count}` }));
  return node;
}

/** Every way to get the item, one collapsible section per kind of source. */
function sourcesSection(item, links) {
  const sections = [
    [tr("item.source.recipe"), item.recipes.map(recipeRow)],
    [tr("item.source.trade"), item.trades.map((source) => tradeSourceRow(source, links))],
    [tr("item.source.quest"), item.drops.map((drop) => dropSourceRow(drop, links))],
    [tr("item.source.gift"), item.gifts.map((source) => giftSourceRow(source, links))],
    // Rinnosuke's shelves: a tag of what he may stock, so there is no price or stock
    // to show - only that his shop can have it.
    item.shelf ? [tr("item.source.shelf"), [shelfSourceRow(item.shelf)]] : null,
  ].filter((section) => section?.[1]?.length);

  return section(
    tr("item.sources"),
    ...(sections.length
      ? sections.map(([name, rows]) => collapsibleSection(name, ...rows))
      : [entry("", h("span", { class: "entry-note", text: tr("item.source.none") }))]),
  );
}

/** One recipe: what it takes, what it makes, and how long a brew takes. */
function recipeRow(source) {
  const recipe = source.recipe;
  return entry(
    tr(`recipe.type.${kindOf(recipe)}`),
    h(
      "div",
      { class: "trade-flow" },
      recipeInputs(recipe),
      h("span", { class: "arrow", text: "->" }),
      recipeOutput(recipe),
    ),
    recipe.time ? h("span", { class: "entry-note", text: tr("item.perBrew", formatTicks(recipe.time)) }) : null,
    rawJson(source.file, recipe),
  );
}

// The sewing machine's recipe types, which carry a thread and a prototype beside the
// grid. The shaped ones nest the vanilla `{pattern, key}` under `pattern`.
const SEWING_SHAPED = new Set(["sewing_shaped", "doll_sewing", "backpack_copy"]);
const SEWING = new Set([...SEWING_SHAPED, "sewing_shapeless", "doll_repair"]);

/**
 * What a recipe consumes. A shaped recipe is drawn as its grid, since the layout is
 * part of the recipe; everything else is listed as it is written, which is the order
 * the recipe book shows. Fluids are pills of their own - the alchemy pot and the
 * brewing stand work in fluid, not in items.
 */
function recipeInputs(recipe) {
  const kind = kindOf(recipe);
  if (kind === "crafting_shaped") return shapedGrid(recipe);
  // A sewing grid is drawn like a crafting one, with the thread and the prototype
  // beside it - neither fits in a 3x3 pattern.
  if (SEWING_SHAPED.has(kind)) {
    const extras = [h("div", { class: "pill-stack" }, ...sewingExtras(recipe))];
    return shapedGrid(recipe, extras);
  }

  const inputs = h("div", { class: "pill-stack" });
  const add = (value) => {
    if (!value || typeof value !== "object") return;
    if (typeof value.fluid === "string") inputs.append(fluidPill(value.fluid));
    else inputs.append(itemPill(value));
  };
  const addAll = (value) => (Array.isArray(value) ? value : [value]).filter(Boolean).forEach(add);
  // `inputFluid` is a list in one recipe type and a single fluid in the others.
  const addFluid = (value) => addAll(Array.isArray(value) ? value : value?.fluid ? [value] : []);

  switch (kind) {
    case "crafting_shapeless":
      addAll(recipe.ingredients);
      break;
    case "stonecutting":
      add(recipe.ingredient);
      break;
    case "unordered_alchemy":
      addFluid(recipe.inputFluid);
      addAll(recipe.input);
      break;
    case "witch_enhance":
      addFluid(recipe.inputFluid);
      addAll(recipe.extra);
      break;
    case "witch_merge":
      addFluid(recipe.inputFluid);
      addAll(recipe.extra);
      if (recipe.potionIngredient) add({ ...recipe.potionIngredient, count: recipe.potionCount });
      break;
    default:
      addFluid(recipe.inputFluid);
      addAll(recipe.ingredients);
  }
  if (SEWING.has(kind)) append(inputs, sewingExtras(recipe));
  return inputs;
}

/**
 * The thread and the prototype of a sewing recipe, which cannot be drawn in its grid: the
 * thread is consumed in the count the recipe names, and the prototype is only a sample
 * the machine tests against and hands back.
 */
function sewingExtras(recipe) {
  const extras = [];
  const count = recipe?.threadCount ?? 0;
  if (count > 0 && ingredientId(recipe?.thread)) extras.push(itemPill({ ...recipe.thread, count }));
  if (ingredientId(recipe?.prototype)) {
    extras.push(
      h(
        "span",
        { class: "recipe-key" },
        itemPill(recipe.prototype),
        h("span", { class: "entry-note", text: tr("item.sewingPrototype") }),
      ),
    );
  }
  return extras;
}

/**
 * A shaped recipe as the crafting grid shows it: the pattern as symbols, with a key
 * beneath naming what each one stands for. A grid of full ingredient names would be
 * unreadable at three columns, and the layout is the part of the recipe that matters.
 *
 * A sewing recipe nests the same vanilla `{pattern, key}` under `pattern`, since that is
 * the codec it stores, while `crafting_shaped` keeps both at the top. Whatever the grid
 * cannot hold - its thread and its prototype - is drawn beside it.
 */
function shapedGrid(recipe, extras = []) {
  const shaped = Array.isArray(recipe.pattern)
    ? { rows: recipe.pattern, key: recipe.key ?? {} }
    : { rows: recipe.pattern?.pattern ?? [], key: recipe.pattern?.key ?? {} };
  const rows = shaped.rows;
  const width = Math.max(1, ...rows.map((row) => row.length));
  const grid = h("div", { class: "recipe-grid", style: `grid-template-columns:repeat(${width},22px)` });
  for (const row of rows) {
    for (let column = 0; column < width; column += 1) {
      grid.append(h("span", { class: "cell", text: row[column] ?? " " }));
    }
  }

  const key = h("div", { class: "pill-stack" });
  for (const [symbol, ingredient] of Object.entries(shaped.key)) {
    key.append(h("span", { class: "recipe-key" }, h("code", { class: "mono", text: symbol }), itemPill(ingredient)));
  }
  return h("div", { class: "recipe-shaped" }, grid, key, ...extras);
}

/** What a recipe makes: an item for the crafting types, a fluid for the brewing ones. */
function recipeOutput(recipe) {
  if (recipe.result?.id) {
    const node = pill("reward", itemLabel(recipe.result.id), recipe.result.id);
    if (recipe.result.count > 1) node.append(h("span", { class: "n", text: ` x${recipe.result.count}` }));
    return node;
  }
  if (recipe.resultFluid?.id) return pill("reward fluid", fluidLabel(recipe.resultFluid.id), recipe.resultFluid.id);
  return pill("condition", prettify(recipe.type));
}

/** A shelf Rinnosuke may stock it on, with the price and stock he rolls for it. */
function shelfSourceRow(offer) {
  return entry(
    tr("item.shelfPrice", countRange(offer.minPrice, offer.maxPrice)),
    h("span", { class: "entry-note", text: tr("item.shelfStock", countRange(offer.minStock, offer.maxStock)) }),
    h("span", { class: "entry-note", text: tr("item.shelfNote") }),
  );
}

/** A range of numbers, written as one when there is no range to speak of. */
function countRange(min, max) {
  return min === max ? String(min) : `${min}-${max}`;
}

/** An offer that hands the item over, with what the player has to pay. */
function tradeSourceRow(source, links) {
  const trade = source.trade;
  const kind = tradeKind(trade);
  return entry(
    characterLabel(trade.character),
    h(
      "div",
      { class: "trade-flow" },
      h("span", { class: "entry-note", text: tr("item.pay") }),
      ingredientList(trade.ingredients),
      h("span", { class: "arrow", text: "->" }),
      pill("reward", itemLabel(trade.result?.id), trade.result?.id),
    ),
    trade.recurrence?.maxStock ? pill("requirement", tr("item.stock", trade.recurrence.maxStock)) : null,
    trade.recurrence?.restockTime ? pill("condition", tr("item.restock", formatTicks(trade.recurrence.restockTime))) : null,
    links.trade
      ? focusLink(TRADE_TITLES[kind](tradeItemOfInterest(trade, kind)), () => links.trade(source.id), source.id)
      : null,
  );
}

/** A quest whose reward table can drop the item. */
function dropSourceRow(drop, links) {
  const quest = store.quests.get(drop.questId);
  const range = dropCount(drop.entry);
  const node = pill("item", itemLabel(drop.item), drop.item);
  if (range) node.append(h("span", { class: "n", text: ` x${range}` }));
  return entry(
    quest?.title ? label(quest.title) : drop.questId,
    node,
    h("span", { class: "entry-note", text: tr("loot.rolls", Math.round(drop.rolls)) }),
    links.quest ? focusLink(tr("item.openQuest"), () => links.quest(drop.questId), drop.questId) : null,
  );
}

/**
 * A guest who leaves the item behind when she goes.
 *
 * Her ladder is her own page read from the item's side: the band of appeal that reaches
 * this rung, and the item's share of the one roll that rung makes. She is named rather
 * than the table, since who leaves something behind is the part a reader wants.
 */
function giftSourceRow(source, links) {
  const node = pill("item", itemLabel(source.item), `${source.item} · ${tr("loot.weight", source.weight)}`);
  const chance = share(source.weight, poolDrops(source.pool).total);
  if (chance) node.append(h("span", { class: "n", text: ` ${chance}` }));
  return entry(
    characterLabel(source.entity),
    node,
    h("span", { class: "entry-note", text: tr("char.gift.rung", appealBand(source.pool)) }),
    links.character ? focusLink(tr("item.openCharacter"), () => links.character(source.entity), source.entity) : null,
  );
}

// ---------------------------------------------------------------------------
// the character section
// ---------------------------------------------------------------------------

/** The condition a gift rung answers for, read as a band of appeal rather than a pool. */
const APPEAL_CONSUMED = "gensokyolegacy:appeal_consumed";

/** A multiplier as the page writes it: `2` rather than `2.0`, `1.5` kept as it is. */
function factor(value) {
  return String(Number((value ?? 0).toFixed(2)));
}

/** A chance as a percentage: `0.05` -> `5`. */
function percent(value) {
  return String(Math.round((value ?? 0) * 100));
}

/**
 * One loot entry's share of the pool it sits in, which is what a weight means to the
 * player: the table rolls one entry, and the weights only say how the roll is spread.
 * A third is 33.3%, a lone entry is 100%.
 */
function share(weight, total) {
  if (!total) return null;
  return `${Math.round(((weight ?? 0) / total) * 1000) / 10}%`;
}

/** An item name as a pill, opening the item's own page when the index has one. */
function itemNode(id, links, suffix, title) {
  const node =
    links.item && store.items.has(id)
      ? focusLink(itemLabel(id), () => links.item(id), title ?? id)
      : pill("item", itemLabel(id), title ?? id);
  return suffix ? append(node, [h("span", { class: "n", text: ` ${suffix}` })]) : node;
}

/**
 * What to say about a field no data map answered.
 *
 * A map that says nothing about a character is a fact about her - no home, no visits -
 * and a map that could not be read is a fact about the page. Telling the two apart is
 * the whole reason `dataMapValues` distinguishes a missing file from an empty one, so
 * the note goes where a blank field would otherwise be read as a denial.
 */
function unreadMap(name) {
  return store.dataMaps.has(name) ? null : tr("char.mapMissing", name);
}

/**
 * The character tab: what a character's own data says about her, rather than what she
 * has to say. Where she lives and who she visits, what sort of party she attends, what
 * she is glad to be given and what she leaves behind afterwards.
 *
 * Nothing here is read from her quests or her dialogs, so a character with none still
 * appears - which is the point: she is a person in the world before she is a quest
 * giver. The `links` are the item page's, since a gift is an item and its page is
 * where what it is worth is spelled out.
 */
export function characterProfileCard(profile, links = {}) {
  const home = profile.config?.structure;

  return h(
    "article",
    { class: "card" },
    cardHead(entityLabel(profile.entity), profile.entity, [
      profile.taste ? pill("reward", tr("char.badge.party")) : null,
      home ? pill("condition", tr("char.badge.home")) : null,
      profile.gifts ? pill("requirement", tr("char.badge.gifts")) : null,
    ]),
    whereaboutsSection(profile),
    partySection(profile),
    // A character with no taste row is not party-eligible at all - `PartyTaste.of`
    // returns null rather than a default - so she neither draws nor leaves a gift.
    profile.taste ? giftLadderSection(profile, links) : null,
    profile.gifts ? giftPreferenceSection(profile, links) : null,
    behaviourSection(profile),
  );
}

/**
 * Where she is: the home she lives in, and the homes she turns up at.
 *
 * A visitor is a temporary clone spawned inside someone else's house on a daytime
 * window (`doc/design/structure/character_visit.md`), so a character with no home of
 * her own is still findable - which is the whole reason this row is here rather than a
 * note that she is homeless.
 */
function whereaboutsSection(profile) {
  const home = profile.config?.structure;
  const none = (map, text) => h("span", { class: "entry-note", text: unreadMap(map) ?? text });

  return collapsibleSection(
    tr("char.whereabouts"),
    entry(
      tr("char.home"),
      home ? pill("item", prettify(home), home) : none("character_config", tr("char.home.none")),
      home ? h("div", { class: "entry-note" }, code(home)) : null,
    ),
    profile.visits.length
      ? entry(tr("char.visits"), h("ul", { class: "nested" }, ...profile.visits.map(visitNode)))
      : entry(tr("char.visits"), none("structure_config", tr("char.visits.none"))),
  );
}

/** One house she may turn up at, with how often and for how long. */
function visitNode(visit) {
  return h(
    "li",
    {},
    h(
      "div",
      { class: "entry" },
      pill("item", prettify(visit.structure), visit.structure),
      h(
        "div",
        { class: "entry-body" },
        h("span", { text: tr("char.visitChance", percent(visit.chance)) }),
        h("span", { class: "entry-note", text: ` · ${tr("char.visitStay", formatTicks(visit.minStay), formatTicks(visit.maxStay))}` }),
        h("div", { class: "entry-note" }, code(visit.structure)),
      ),
    ),
  );
}

/**
 * What sort of party she attends, in the terms `PartyTaste` uses: how likely she is to
 * be drawn, what her reputation has to be for that to happen, how much spread appeal
 * the food has to carry to interest her, and what she does once she is at the table.
 */
function partySection(profile) {
  const taste = profile.taste;
  if (!taste) {
    const note = unreadMap("party_taste") ?? tr("char.party.none");
    return collapsibleSection(tr("char.party"), entry("", h("span", { class: "entry-note", text: note })));
  }

  return collapsibleSection(
    tr("char.party"),
    entry(
      tr("char.party.weight"),
      h("span", { text: String(taste.weight) }),
      h("span", { class: "entry-note", text: tr("char.party.weightNote") }),
    ),
    entry(
      tr("char.party.reputation"),
      h("span", { text: tr("char.party.reputationRange", taste.minReputation, taste.maxReputation) }),
      h("span", { class: "entry-note", text: tr("char.party.repBonus", factor(1 + (taste.repBonus ?? 0))) }),
    ),
    entry(tr("char.party.appeal"), h("span", { text: tr("char.party.appealRange", taste.minAppeal, taste.maxAppeal) })),
    entry(tr("char.party.fulfillment"), h("span", { text: tr("char.party.fulfillmentValue", taste.fulfillment) })),
    entry(
      tr("char.party.sitting"),
      h("span", { text: tr("char.party.sittingValue", formatTicks(taste.hungrySeat), formatTicks(taste.fullSeat)) }),
    ),
    entry(tr("char.party.leave"), h("span", { text: tr("char.party.leaveValue", percent(taste.leaveChance)) })),
    entry(tr("char.party.repGain"), h("span", { text: tr("char.party.repGainValue", percent(taste.repGain)) })),
  );
}

/**
 * The item entries of a pool and the weight they share, which is what one rung of a gift
 * ladder is: the pool rolls exactly one entry, and the weights only say how that roll is
 * spread between them.
 */
function poolDrops(pool) {
  const gifts = (pool.entries ?? []).filter((drop) => drop.type === "minecraft:item" && drop.name);
  const total = gifts.reduce((sum, drop) => sum + (drop.weight ?? 0), 0);
  return { gifts, total };
}

/**
 * The ladder she draws a gift from, one rung per generosity step.
 *
 * Each pool is gated by a band of appeal rather than a probability, so a reader wants
 * the band far more than the rolls: `min` opens a rung and `max` closes it, with zero
 * or less meaning it never closes. The band is written as the appeal a guest actually
 * lands on, hence the exclusive top being shown one lower.
 *
 * Within a rung the pool rolls exactly one entry, so the weights are only how that one
 * roll is spread - which is why each item carries its share of the rung rather than the
 * raw weight. The weight itself stays in the tooltip, since it is what the JSON says.
 *
 * The table arrives after the card is drawn, so the rows are filled in when it lands -
 * the same trade every other loot table on the page makes.
 */
function giftLadderSection(profile, links) {
  const list = h("ul", { class: "list" }, h("li", { class: "entry-note", text: tr("loot.loading") }));

  loadGiftTable(profile.entity).then(({ table, own }) => {
    clear(list);
    if (!table) {
      list.append(h("li", { class: "entry-note", text: tr("loot.failed", profile.entity) }));
      return;
    }
    if (!own) list.append(h("li", { class: "entry-note", text: tr("char.gift.default") }));

    for (const pool of table.pools ?? []) {
      const { gifts, total } = poolDrops(pool);
      list.append(
        entry(
          tr("char.gift.rung", appealBand(pool)),
          h(
            "div",
            { class: "pill-stack" },
            ...gifts.map((drop) =>
              itemNode(drop.name, links, share(drop.weight, total), `${drop.name} · ${tr("loot.weight", drop.weight ?? 0)}`),
            ),
          ),
        ),
      );
    }
    list.append(h("li", { class: "entry-note", text: tr("char.gift.note") }));
  });

  return h("details", { class: "section", open: true }, collapsibleHead(tr("char.gift.ladder")), list);
}

/** The appeal a pool answers for, written as the band of appeal values it covers. */
function appealBand(pool) {
  const gate = (pool.conditions ?? []).find((condition) => condition?.condition === APPEAL_CONSUMED);
  if (!gate) return tr("char.gift.bandAny");
  const min = gate.min ?? 0;
  const max = gate.max ?? 0;
  return max > 0 ? tr("char.gift.band", min, max - 1) : tr("char.gift.bandOpen", min);
}

/**
 * What she is glad to be given, and what each of those gifts is actually worth to her.
 *
 * The multiplier is per category and applies to whatever the item itself is worth, so a
 * preference row reads as a list of the items it buys rather than as a bare number: a
 * Drink preference of 2.0 makes the sake worth 10 rather than 5. An `override` names
 * one item instead of a category, and is listed apart, since it is the item that is
 * singled out rather than everything of its kind.
 */
function giftPreferenceSection(profile, links) {
  const preference = profile.gifts?.preference ?? {};
  const override = profile.gifts?.override ?? {};
  const byType = giftItemsByType();
  const rows = [];

  for (const [type, multiplier] of Object.entries(preference)) {
    const gifts = byType.get(type) ?? [];
    rows.push(
      entry(
        giftTypeLabel(type),
        h("span", { class: "n", text: `x${factor(multiplier)}` }),
        h(
          "div",
          { class: "pill-stack" },
          ...gifts.map((gift) =>
            itemNode(gift.item, links, `+${Math.floor(multiplier * gift.favor)}`),
          ),
        ),
        h("span", { class: "entry-note", text: tr("char.gifts.favor") }),
      ),
    );
  }

  for (const [item, multiplier] of Object.entries(override)) {
    const gift = store.giftItems.get(item);
    rows.push(
      entry(
        giftTypeLabel(gift?.type),
        h("span", { class: "n", text: `x${factor(multiplier)}` }),
        itemNode(item, links),
        h("span", { class: "entry-note", text: tr("char.gifts.override") }),
      ),
    );
  }

  if (!rows.length) rows.push(entry("", h("span", { class: "entry-note", text: tr("char.gifts.none") })));
  return collapsibleSection(tr("char.gifts"), ...rows);
}

/** A gift category, named by the game: `gensokyolegacy.gift.type.drink` is "Drink". */
function giftTypeLabel(type) {
  if (!type) return null;
  const key = `${store.manifest?.namespace ?? "gensokyolegacy"}.gift.type.${String(type).toLowerCase()}`;
  return t(key) ?? prettify(type);
}

/**
 * The numbers that decide when she is around at all: how long until a lost character is
 * written off, how long until she comes back, how far she ranges from her home, and how
 * long she lasts with no player in sight. All four are the `character_config` row, and
 * every one of them is in ticks or blocks rather than in words.
 */
function behaviourSection(profile) {
  const config = profile.config;
  if (!config) return null;

  const rows = [
    [tr("char.behaviour.respawn"), config.respawnTime],
    [tr("char.behaviour.vanish"), config.noPlayerVanishTime],
    [tr("char.behaviour.discard"), config.discardTime],
  ].filter(([, value]) => typeof value === "number");

  return collapsibleSection(
    tr("char.behaviour"),
    ...rows.map(([name, value]) => entry(name, ticks(value))),
    typeof config.wanderRadius === "number"
      ? entry(tr("char.behaviour.wander"), h("span", { text: tr("char.behaviour.blocks", config.wanderRadius) }))
      : null,
  );
}

// ---------------------------------------------------------------------------
// the guide book
// ---------------------------------------------------------------------------

/**
 * One entry of the guide book, as the book writes it: every page in the order the book
 * puts them in, the spotlights naming what they document. The item page reads the same
 * prose from the item's side, so this is the view for a reader who came for the entry.
 *
 * It is a modal rather than a panel, since the panel is reached by a category and lists
 * the entries under it: an entry is picked from there and read here, exactly as an item
 * is picked from a category and read in the item viewer.
 */
export function openGuideEntryViewer(entry, links = {}) {
  const data = entry.page?.data ?? {};
  const pages = data.pages ?? [];

  mountViewer();
  openViewer(
    guideEntryName(entry),
    h("p", { class: "card-id mono", text: entry.id }),
    h(
      "p",
      { class: "entry-note" },
      // The category the book files it under, named as the book names it, and how much
      // of the entry there is: a page being the unit the book is written in.
      data.category ? categoryName(entry.book, data.category) : null,
      trPlural("guide.pages", pages.length, pages.length),
      data.advancement ? ` · ${tr("item.advancement")}: ${advancementLabel(data.advancement)}` : null,
    ),
    ...pages.map((page) => guidePage(page, links)),
    rawJson(entry.page?.file, data),
  );
}

/** One row of a category's entry list: its name, its id, and how long it is. */
export function guideEntryRow(entry, onOpen) {
  const pages = entry.page?.data?.pages ?? [];
  return h(
    "li",
    { class: "starter-row" },
    h("button", { class: "linkish", type: "button", text: guideEntryName(entry), title: entry.id, onclick: onOpen }),
    h("span", { class: "card-id mono", text: entry.id }),
    h("span", { class: "entry-note", text: trPlural("guide.pages", pages.length, pages.length) }),
  );
}

/**
 * One page of the book. A spotlight introduces what it documents, so its title comes
 * first and the subjects it names sit above the prose; a text page is prose alone, with
 * whatever heading the text itself carries. The item page puts the title last, since
 * there the page is one of several and the item is the subject.
 */
function guidePage(page, links = {}) {
  const subjects = page.type === "patchouli:spotlight" ? spotlightSubjects(page.item) : [];
  const node = h("div", { class: subjects.length ? "guide-spotlight" : null });
  if (subjects.length) node.append(guideSubjectsNode(subjects, links));
  if (page.title) node.append(h("p", { class: "guide-title", text: page.title }));
  // `$(item)` names the thing the page is about, so the macro needs one of the
  // subjects - a tag names a group rather than an item and cannot stand in for it.
  node.append(guideText(page.text, subjects.find((subject) => !subject.tag)?.id));
  return node;
}

/** What a spotlight names: one item or tag, or several of either under one title. */
function spotlightSubjects(item) {
  return (Array.isArray(item) ? item : [item])
    .filter((subject) => typeof subject === "string")
    .map((subject) => (subject.startsWith("tag:") ? { id: subject.slice(4), tag: true } : { id: subject, tag: false }));
}

/**
 * The subjects of a spotlight as pills. An item opens its own page, which is where its
 * ways to get one are; a tag is a group rather than an item, so what a spotlight naming
 * one is really about is the members behind it. An item the index does not hold has no
 * page to open, so it is named and left alone.
 */
function guideSubjectsNode(subjects, links) {
  const node = h("div", { class: "pill-stack" });
  const tags = [];

  for (const subject of subjects) {
    if (subject.tag) {
      node.append(pill("item tag", `#${prettify(subject.id)}`, subject.id));
      tags.push(subject.id);
    } else {
      node.append(
        links.item && store.items.has(subject.id)
          ? focusLink(itemLabel(subject.id), () => links.item(subject.id), subject.id)
          : pill("item", itemLabel(subject.id), subject.id),
      );
    }
  }
  for (const id of tags) node.append(focusLink(tr("tag.showMembers"), () => showItemTag(id), id));

  return node;
}

