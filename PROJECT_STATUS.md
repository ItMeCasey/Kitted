# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-14
Summary: Accessory, armor and clothing slot mod; NeoForge 26.2 has slots, plugins, storage, sync and modifiers; the screen is next.
Spend: none

## Foundation
- [x] Project layout with NeoForge 26.2 module and kitted-api artifact (w:2)
- [x] Public API draft (w:3)
- [x] Visual-mode mask with unit tests (w:1)
- [x] Accessory slot JSON schema and sample datapack (w:1)

## Core
- [x] Datapack slot loading and deterministic merging (w:3)
- [x] ServiceLoader plugin discovery with per-plugin error isolation (w:2)
- [x] Clothing and accessory storage, respawn and keepInventory (w:4)
- [~] Networking and sync, not yet seen on a real client (w:4)
- [x] Attribute modifiers, equip events and ticking (w:3)
- [~] Headless self test, to grow with each feature (w:2)

## Screen and rendering
- [ ] Equipment tab with eye toggles and global toggle (w:5)
- [ ] Accessories and Crafting tabs (w:4)
- [ ] Armor, clothing and hidden render hook (w:4)
- [ ] Accessory render layer (w:3)

## Compatibility and scripting
- [ ] ModJS global, events and docs (w:3)
- [ ] KubeJS bridge (w:2)
- [ ] BEI, JEI, REI and EMI (screen areas and information pages) (w:3)

## Release
- [ ] GitHub repository, CI and issue templates (w:2)
- [ ] Branding, CurseForge description and project (w:3)
- [ ] Wiki with Compatibility and Scripting pages (w:3)
- [ ] Command Center entry (w:1)
- [ ] Forge and other Minecraft versions (w:5)
