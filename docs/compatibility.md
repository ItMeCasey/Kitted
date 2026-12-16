# Compatibility

NeoForge 1.21.1, 26.1.2, 26.2, 26.3; Forge 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3; Fabric 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3.
The Forge 1.20.1 jar is also the NeoForge 1.20.1 jar. Requires Barely Core.

| Mod | What works together |
|---|---|
| ModJS | the `Kitted` global ([scripting](scripting.md)) on every Forge and NeoForge build; ModJS has no Fabric build |
| KubeJS | the same object through a helper script, where KubeJS has a build |
| JEI, and BEI through its JEI bridge | the item list stays clear of the popover |
| REI | the item list stays clear of the popover, where REI has a build |
| EMI | the item list stays clear of the popover on 1.20.1 and 1.21.1 |
| SMWTI, Jade | nothing to show: Kitted adds no blocks or entities |
| Gravestone mods | Kitted's items are in the death drops, so they are collected with the rest |

Which of these have been run, on which build, is in [testing](testing.md).

Kitted adds no items and no recipes, so it has no recipe categories or information pages, and the inventory's own crafting grid is
untouched, so each viewer's "+" works there as it does in vanilla.

The popover is added to the survival inventory only. Creative and spectator keep their screens, with no Kitted slots.
Kitted's slots come after the vanilla ones, so another mod that adds slots to the inventory menu should be fine; a mod that
assumes the menu has exactly 46 slots may not be. This has not been tried with other such mods.
