# Kitted

A Minecraft mod that gives the player inventory armor, clothing and accessory slots, with a choice of what the character
shows.

**In development.** Accessory slot definitions load and merge and plugins are found, and equipped items are stored; there is no screen yet.
See `PLAN.md`.

Build: NeoForge for Minecraft 26.2 (Java 25).

```
cd neoforge-26.2
./gradlew build
```

Headless self test (passes when the log says `SELFTEST DONE failures=0`; the exit code is not zero):

```
./gradlew runGameTestServer -PdevTools
```

The build writes the mod jar and `kitted-api` to `neoforge-26.2/build/libs/`.

MIT license.
