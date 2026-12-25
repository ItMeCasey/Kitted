# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-25
Summary: Code is finished on all 14 loader and version builds and passes server, client and play-session tests on each; 2026.12.2 is released as a beta and waits for CurseForge approval.
Spend: none

## Foundation
- [x] Project layout with 14 loader and version modules and kitted-api artifacts (w:2)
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
- [x] KubeJS bridge, run on NeoForge 1.21.1 (w:2)
- [x] JEI, REI and EMI plugins, each run with the client test where listed in docs/testing.md (w:3)

## Release
- [x] Scripted play session, passing on all 14 builds (w:2)
- [ ] Play test by Casey (w:2)
- [x] GitHub repository (w:1)
- [x] CI build workflow, green on GitHub (w:1)
- [x] Issue templates (w:1)
- [x] Branding, CurseForge description and project 1878932 with links, gallery, dependency and donation (w:3)
- [x] Wiki with Compatibility and Scripting pages, live (w:3)
- [x] Release workflow and first release; 2026.12.2 is the current beta on GitHub and CurseForge (w:3)
- [ ] CurseForge moderator approval (w:1)
- [x] Command Center entry (w:1)
- [x] Forge 26.2 build: storage in saved data, channel, mixins, tests (w:4)
- [x] All other loader and version builds, including Fabric (w:5)

## 2026.12.7 checks (6 builds)
- [x] NeoForge: mixin configuration error at startup fixed (w:2)
- [x] Code review by an independent reviewer, findings fixed (w:1)
- [x] Jar check and server start with the log read, on 6 builds (w:1)
- [x] Client start and joining a server with the log read, on 6 builds (w:2)
- [x] Released as 2026.12.7 (w:1)
