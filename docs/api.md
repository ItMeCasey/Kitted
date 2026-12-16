# For mod and pack makers

## Datapack slots

`data/<namespace>/accessory_slots/<name>.json` defines the slot `<namespace>:<name>`
([schema](accessory_slot.schema.json), [example pack](examples/datapack)).

| Field | Default | Meaning |
|---|---|---|
| `id` | from the path | |
| `size` | 1 | places asked for |
| `icon` | none | GUI sprite id for an empty place |
| `priority` | 0 | orders slots on screen and decides which definition wins |
| `merge_policy` | `highest` | `add` puts this size on top of the others |
| `max_size` | 16 | limit of the merged size |

Every pack's copy of a file is read, so mods add to a slot instead of replacing it. The highest size wins, `add` sizes are
added, and `icon` and `max_size` come from the highest priority definition that sets them (ties: pack id, alphabetically).

Items fit a slot when they are in the tag `<namespace>:slots/<name>` (the file is under `tags/item/`, and under
`tags/items/` on 1.20.1). Kitted ships `kitted:ring`, `neck`, `back`, `belt`,
`wrist`, `charm` and `cape`; a slot shows once an item is tagged for it. The clothing slots take items tagged
`kitted:slots/clothing_head`, `clothing_chest`, `clothing_legs` and `clothing_feet`.

## Java (`kitted-api`)

- Plugin: implement `IAccessoryPlugin` and list it in `META-INF/services/com.itmecasey.kitted.api.IAccessoryPlugin`.
  It can add slots and give behavior to items or tags.
- Behavior: `IAccessoryItem` (`onEquip`, `onUnequip`, `accessoryTick`, `getAttributeModifiers`, `canEquip`), all optional.
- Reading: `AccessoryHelper.getEquipped(wearer, slotId)`.
- Models: from `registerClient()`, `AccessoryRendererRegistry.register(item, renderer)`. The renderer works from the
  player's render state; apply a body part's transform from the model to follow it.

### Differences by Minecraft version

The classes and method names are the same on every build. The Minecraft types in them are not:

| | 26.1.2, 26.2, 26.3 | 1.21.1 | 1.20.1 |
|---|---|---|---|
| Java | 25 | 21 | 17 |
| Slot ids | `Identifier` | `ResourceLocation` | `ResourceLocation` |
| `AccessoryModifier.attribute` | `Holder<Attribute>` | `Holder<Attribute>` | `Attribute` |
| `IAccessoryRenderer` | `submit(stack, slotId, index, poseStack, SubmitNodeCollector, light, HumanoidRenderState, model)` | `render(stack, slotId, index, poseStack, MultiBufferSource, light, LivingEntity, model, partialTick)` | as 1.21.1 |

Compile against the `kitted-api-<loader>-mc<version>` jar of the version you target; the mod jar contains the same classes.
