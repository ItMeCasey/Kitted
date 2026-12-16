# Scripting

With [ModJS](https://github.com/ItMeCasey/ModJS) installed, server and startup scripts have a global named `Kitted`.
Types for editors are in [kitted.d.ts](kitted.d.ts). Without ModJS the mod works the same.

Slot ids are strings such as `'kitted:ring'`. Which items fit a slot is decided by item tags, so use a datapack (or your
script mod's tag events) for that: `data/<namespace>/tags/item/slots/<name>.json` (`tags/items/` on 1.20.1).

## Events

`Kitted.on(name, event => { ... })`. An error in a listener is logged and the game goes on.

| Event | When | Note |
|---|---|---|
| `equip` | a stack was put into a slot | not on login or respawn |
| `unequip` | a stack left a slot | |
| `tick` | every server tick, for every worn stack | |
| `can_equip` | the game asks whether a stack may go into a slot | call `event.cancel()` to refuse |
| `visual` | a player changed what a body part shows | `event.slot()` is the clothing slot |

The event has `player()`, `slot()`, `index()`, `stack()` and `item()` (the item id).

## Reading and changing

```js
Kitted.slots()                                  // ids of all accessory slots
Kitted.slotSize('kitted:ring')
Kitted.equipped(player, 'kitted:ring')          // one stack per place
Kitted.isEquipped(player, 'minecraft:lead')     // in any Kitted slot
Kitted.setEquipped(player, 'kitted:ring', 0, stack)
Kitted.visualMode(player, 'head')               // 'armor', 'clothing' or 'hidden'
Kitted.setVisualMode(player, 'chest', 'hidden') // head, chest, legs, feet
```

## Adding content

```js
// Two places in a new slot; adds to the slot if it already exists.
Kitted.addSlot('mypack:trinket', 2)
Kitted.addSlot('mypack:trinket', 1, 50)         // with a priority, which orders slots on screen

// An attribute bonus while the item is worn in any Kitted slot.
Kitted.addModifier('minecraft:blaze_rod', 'minecraft:max_health', 'blaze', 4, 'add_value')
```

On 1.20.1 and 1.21.1 vanilla attribute ids have a prefix: `minecraft:generic.max_health`.

Operations: `add_value`, `add_multiplied_base`, `add_multiplied_total`. Everything a script registered is dropped and
registered again when its scripts reload (`/modjs reload`). Players see new slots after they reopen the inventory.

## KubeJS

When KubeJS is installed, Kitted writes `kubejs/startup_scripts/kitted.js` once, which puts the same object in
`global.Kitted`. KubeJS does not tell Kitted when it reloads: call `global.Kitted.clear()` before registering again.
This has been run against KubeJS 2101.7.2 on NeoForge 1.21.1.
