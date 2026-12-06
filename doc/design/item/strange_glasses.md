# Strange Glasses (`strange_glasses`)

A head-slot or curios item. `StrangeGlassesItem.isWearing` is the single check every client-side
reveal uses, so both slots behave the same.

## 1. What wearing reveals

| Reveal | Implementation |
|---|---|
| Area effect walls | `EffectData.getClientVisual` returns the effect's visual only when the viewer wears the glasses or holds the effect's item. |
| Area effect owner blocks | `AreaEffectRenderer.renderOwnerHighlight` boxes every tracked entry's `ownerPos`, independent of whether its payload draws anything. |
| Entity glow | `ClientGlowManager` whites out every entity while the viewer wears them. |
| Hovered character | Reputation, and party appeal for a guest, through `DebugCharacterTooltip.addBrief`. |

## 2. The brief character readout

Reputation and a guest's appeal are server state, so the readout cannot be answered client-side. It
reuses the existing `CharacterRequestToServer` / `CharacterInfoToClient` exchange rather than adding
a packet, and `CharacterInfoToClient` carries a third `brief` list beside the full `info` and
`advanced` lines. The brief list is the reputation line plus the party appeal line, and the full
list keeps everything.

Both lists travel in one response on purpose: the debug wand (full) and the strange glasses (brief)
can be active in the same frame, and a response carrying both lets them share the one 10-tick cache
instead of resetting it as they alternate. The overlay order is the same as the debug tools — a
wand's lines win, and the brief readout fills the empty case.
