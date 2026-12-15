# Kitted: plan

Mod id `kitted`, public API `kitted-api`, MIT. First target: NeoForge 26.2. Other versions and Forge follow once the API is
agreed. No blocks or entities, so no SMWTI or Jade integration.

## Layout

| Folder | Holds | May use |
|---|---|---|
| `kitted-api/common` | `SlotDefinition`, `MergePolicy` | Java only |
| `kitted-api/version-26.2` | plugin, item, helper, tag and renderer interfaces | Minecraft (no loader, no mod internals) |
| `common` | visual-mode mask and later the slot merge rules | Java only |
| `neoforge-26.2` | the mod: loading, storage, sync, screen, render hooks, `ServiceLoader` discovery | everything |

The API is its own Gradle source set, so it cannot see the mod's classes; `checkApiBoundary` also rejects loader imports.

## Order of work

1. Scaffold, API draft, slot schema, visual-mode mask. **Review here.**
2. Slot loading and merging, tags, plugin discovery (each plugin in `try/catch`).
3. Storage (data attachments), death and `keepInventory`, sync, attribute modifiers, headless self test.
4. Equipment screen, then Accessories and Crafting tabs.
5. Render hooks: visual mode and accessory layer.
6. ModJS, then KubeJS; BEI, JEI, REI and EMI.

## Design notes

- Armor stays in the vanilla equipment slots. Only clothing and accessories are Kitted's own storage.
- In 26.2 armor is drawn from the render state (`headEquipment` and so on), so visual mode should swap those fields when the
  state is extracted instead of patching `HumanoidArmorLayer`. That one hook also reaches the other layers that read them
  (elytra wings, for example).
- Accessory renderers get the render state, not the entity.

## Open questions

1. What may go in a clothing slot: only items in `kitted:slots/clothing_*`, or also any armor of that body part (transmog)?
2. Do hidden or clothed chest slots also hide a worn elytra?
3. Does Kitted ship default accessory slots (ring, neck, back, belt, wrist, charm, cape), or only the four clothing slots?
4. Global button: it switches shown parts between armor and clothing and leaves hidden parts hidden. Is that right?
5. Merging: when definitions disagree on `max_size`, take the highest, or the one from the highest-priority source?
6. Require Barely Core for the screen (widgets and glyphs), or keep Kitted standalone?
