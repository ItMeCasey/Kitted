# Kitted: plan

Mod id `kitted`, public API `kitted-api`, MIT. First target: NeoForge 26.2, then Forge 26.2. Other versions follow. No blocks or entities, so no SMWTI or Jade integration.

## Layout

| Folder | Holds | May use |
|---|---|---|
| `kitted-api/common` | `SlotDefinition`, `MergePolicy` | Java only |
| `kitted-api/version-26.2` | plugin, item, helper, tag and renderer interfaces | Minecraft (no loader, no mod internals) |
| `common` | visual-mode mask, slot merge rules, the default slot files | Java only |
| `version-26.2` | slot loading, plugin discovery, self test | Minecraft, no loader |
| `neoforge-26.2` | the mod on NeoForge: loading, storage (data attachment), sync, the inventory menu mixin, popover wiring, render hooks | everything |
| `forge-26.2` | the mod on Forge: the same wiring, storage in saved data keyed by player (Forge has no attachments), its own channel, render hooks by mixin | everything |

The API is its own Gradle source set, so it cannot see the mod's classes; `checkApiBoundary` also rejects loader imports.

## Order of work

1. Done on NeoForge 26.2: API, slots, plugins, storage, sync, popover, rendering, scripting, recipe viewers, tests.
2. Next: play it, then release setup (icon, GitHub, CI, CurseForge, wiki).
3. Forge 26.2 is done (same server, client and play session checks). Other Minecraft versions follow.

## Screen

- Casey (2026-12-14): do not redraw the main inventory, people get angry. The vanilla screen stays; a glyph in the upper
  left of the player view opens a popover.
- The popover is drawn over the live vanilla screen, beside the panel on the left; when the left is taken (recipe book, a small window) under the panel, else above, else on the right, else over its edge. It holds the four clothing places with an eye button each, the accessory grid (scrolls) and the
  global Armor / Clothing button. Armor stays in vanilla's slots.
- Our slots are added to the vanilla `InventoryMenu` by a mixin, after its 46, so no vanilla slot number changes. There
  are 64 (4 clothing, 60 accessory places), fixed because the menu is made once per player; what each one stands for
  follows the slots that exist. The same mixin makes shift click aware of them and keeps double click from taking out
  of them. Forge uses the same mixin through its own mixin setup (`MixinConfigs` in the jar manifest).
- Shift click from the inventory goes to a clothing or accessory place only while the popover is open (the client tells the
  server), and armor with a free armor slot stays vanilla.
- Survival only. Creative and spectator have their own menus and no Kitted slots.
- Casey (2026-12-15): use only Barely Core's own glyphs, none drawn by us. The eye buttons show Core's `eye` (armor),
  `mirror` (clothing) and `mode_blocked` (hidden); the opener is `menu`. An empty place is blank (a sprite shows if a
  pack provides one at the slot's icon id) and shows its name on hover.

## Design notes

- Armor stays in the vanilla equipment slots. Only clothing and accessories are Kitted's own storage.
- In 26.2 armor is drawn from the render state (`headEquipment` and so on), so visual mode swaps those fields in a
  NeoForge render state modifier; there is no mixin. A worn elytra is kept aside and its wings drawn by our layer.
- Accessory renderers get the render state, not the entity.

## Decisions (2026-12-14)

- Slot ids are namespaced: `data/<ns>/accessory_slots/<name>.json` is the slot `<ns>:<name>`, and its items are in the tag
  `<ns>:slots/<name>`. Slots of different namespaces never merge.
- Clothing slots take only items tagged for them (`kitted:slots/clothing_*`).
- Visual mode on the chest does not hide a worn elytra.
- Kitted ships ring, neck, back, belt, wrist, charm and cape. A slot shows only once an item is tagged for it.
- The global button leaves hidden parts hidden.
- The screen requires Barely Core, for its widgets and glyphs.

## Storage

- One data attachment per player holds clothing, accessories and the visual mode mask. Armor stays in vanilla slots.
- A death without keepInventory moves the stacks into the death drops (gravestone mods see them); Curse of Vanishing
  destroys. The visual mode always carries over.
- On login and datapack reload, a stack whose slot is gone or smaller, or whose item left the slot's tag, goes back to
  the player's inventory.

## Events, modifiers and sync

- Each server tick the tracker compares what is worn with the last tick. Replacing a stack runs unequip and equip; a
  stack changing itself (damage, components) does not. Login and respawn apply modifiers without events.
- Modifier ids are `kitted:accessory/<slot>/<index>/<item>/<name>`, added as transient modifiers.
- Stacks and the visual mode use the attachment's sync (login, respawn, tracking, change). The mask travels with the
  stacks. Forge sends the same messages over its own channel (`kitted:main`), and keeps the equipment in saved data in the overworld, one entry per player UUID, since it has no attachments. The slot list and the toggle request are payloads now.

The player's health is saved beside the equipment and given back on the first tick after a login, because the game
reads it before the accessory modifiers are back. Untested areas are listed in `docs/testing.md`.

## Merging

Every pack's copy of `data/<ns>/accessory_slots/<name>.json` is read, so mods and datapacks add to a slot; they do not
replace it. Plugin definitions join the same merge.

- The winner is the highest priority, ties broken by source (pack id) alphabetically.
- Size: the highest size asked for, plus every `"merge_policy": "add"` size, limited to `max_size`.
- `icon` and `max_size`: from the first definition, in winner order, that sets one (`max_size` defaults to 16).
- The clothing slot ids are reserved.
