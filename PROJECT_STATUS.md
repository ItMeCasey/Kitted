# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-15
Summary: Code is finished on NeoForge 26.2 and Forge 26.2 as a popover on the vanilla inventory and passes server, client and play-session tests on both; it has not been played or released.
Spend: none

## Foundation
- [x] Project layout with NeoForge 26.2 and Forge 26.2 modules and kitted-api artifact (w:2)
- [x] Public API (w:3)
- [x] Visual-mode mask with unit tests (w:1)
- [x] Accessory slot JSON schema and sample datapack (w:1)

## Core
- [x] Datapack slot loading and deterministic merging (w:3)
- [x] ServiceLoader plugin discovery with per-plugin error isolation (w:2)
- [x] Clothing and accessory storage, respawn and keepInventory (w:4)
- [~] Networking and sync, seen in singleplayer only (w:4)
- [x] Attribute modifiers, equip events and ticking (w:3)
- [x] Server self test and client test (w:3)

## Screen and rendering
- [x] Slots added to the vanilla inventory menu by a mixin (w:4)
- [x] Popover with glyph, eye buttons, global button and scrolling grid, built from Barely Core widgets (w:5)
- [x] Armor, clothing and hidden rendering (w:4)
- [x] Accessory render layer (w:3)
- [x] Eye, clothing and accessory slot icons: only Barely Core's own glyphs (w:2)

## Compatibility and scripting
- [x] ModJS global, events, types and docs (w:3)
- [~] KubeJS bridge, no 26.2 KubeJS to test against (w:2)
- [~] JEI, REI and BEI loaded and tested; the "+" button not pressed (w:3)

## Release
- [x] Scripted play session, 33 checks, run by Claude on NeoForge and Forge (w:2)
- [ ] Play test by Casey (w:2)
- [x] GitHub repository (w:1)
- [x] CI build workflow, green on GitHub (w:1)
- [x] Issue templates (w:1)
- [~] Branding, CurseForge description and project (w:3)
- [ ] Wiki with Compatibility and Scripting pages (w:3)
- [x] Command Center entry (w:1)
- [x] Forge 26.2 build: storage in saved data, channel, mixins, tests (w:4)
- [ ] Other Minecraft versions: NeoForge and Forge 26.3, 26.1.2, 1.21.1, 1.20.1 (w:5)
