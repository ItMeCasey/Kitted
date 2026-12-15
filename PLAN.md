# Kitted: plan

Mod id `kitted`, public API `kitted-api`, MIT. First target: NeoForge 26.2. Other versions and Forge follow once the API is
agreed. No blocks or entities, so no SMWTI or Jade integration.

## Layout

| Folder | Holds | May use |
|---|---|---|
| `kitted-api/common` | `SlotDefinition`, `MergePolicy` | Java only |
| `kitted-api/version-26.2` | plugin, item, helper, tag and renderer interfaces | Minecraft (no loader, no mod internals) |
| `common` | visual-mode mask, slot merge rules, the default slot files | Java only |
| `version-26.2` | slot loading, plugin discovery, self test | Minecraft, no loader |
| `neoforge-26.2` | the mod: loading, storage, sync, screen, render hooks, `ServiceLoader` discovery | everything |

The API is its own Gradle source set, so it cannot see the mod's classes; `checkApiBoundary` also rejects loader imports.

## Order of work

1. Done on NeoForge 26.2: API, slots, plugins, storage, sync, screen, rendering, scripting, recipe viewers, tests.
2. Next: play it, then release setup (icon, GitHub, CI, CurseForge, wiki).
3. Then Forge and other Minecraft versions.

## Screen

- Our own menu, opened by the server in place of the survival inventory; creative gets a button. The recipe book stays.
- The Crafting tab is the same 2x2 grid with room for the recipe book; it is not a 3x3 grid.
- Barely Core 2026.12.1 has no eye, shirt or accessory glyphs. The buttons use stand-ins (ring arrows: armor, box:
  clothing, barred circle: hidden), and empty accessory places are blank with the slot's name on hover. Replace them
  when Core's atlas has the icons.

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
  stacks. A Forge build will need its own payloads for this. The slot list and the toggle request are payloads now.

The player's health is saved beside the equipment and given back on the first tick after a login, because the game
reads it before the accessory modifiers are back. Untested areas are listed in `docs/testing.md`.

## Merging

Every pack's copy of `data/<ns>/accessory_slots/<name>.json` is read, so mods and datapacks add to a slot; they do not
replace it. Plugin definitions join the same merge.

- The winner is the highest priority, ties broken by source (pack id) alphabetically.
- Size: the highest size asked for, plus every `"merge_policy": "add"` size, limited to `max_size`.
- `icon` and `max_size`: from the first definition, in winner order, that sets one (`max_size` defaults to 16).
- The clothing slot ids are reserved.
