# Compatibility

Minecraft 26.2, NeoForge and Forge. Requires Barely Core.

| Mod | What works together | 
|---|---|
| ModJS | the `Kitted` global ([scripting](scripting.md)) |
| KubeJS | the same object through a helper script; no 26.2 KubeJS build found |
| JEI, and BEI through its JEI bridge | the item list stays clear of the popover (NeoForge; on Forge it compiles against JEI but has not run with it) |
| REI | the item list stays clear of the popover (NeoForge; there is no Forge 26.2 build) |
| EMI | no 26.2 build |
| SMWTI, Jade | nothing to show: Kitted adds no blocks or entities |
| Gravestone mods | Kitted's items are in the death drops, so they are collected with the rest |

Kitted adds no items and no recipes, so it has no recipe categories or information pages, and the inventory's own crafting grid is
untouched, so each viewer's "+" works there as it does in vanilla.

The popover is added to the survival inventory only. Creative and spectator keep their screens, with no Kitted slots.
Kitted's slots come after the vanilla ones, so another mod that adds slots to the inventory menu should be fine; a mod that
assumes the menu has exactly 46 slots may not be. This has not been tried with other such mods.
