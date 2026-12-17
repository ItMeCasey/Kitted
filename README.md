# Kitted

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/XWuJDrFDYs)

A Minecraft mod that adds clothing and accessory slots to the player inventory, and a choice of what the character shows:
armor, clothing or nothing. The vanilla inventory screen stays as it is; a small glyph on the player view opens a popover
beside it.

NeoForge 1.21.1 to 26.3, Forge and Fabric 1.20.1 to 26.3 ([list](docs/compatibility.md)). Requires Barely Core 2026.12.8 (from the private Maven: set `IMC_MAVEN_USER` and
`IMC_MAVEN_PASSWORD` to build).

## Build and test

```
cd neoforge-26.2                                  # or any other <loader>-<version> folder; the commands are the same
./gradlew build                                   # unit tests; the jar and kitted-api land in build/libs
./gradlew runGameTestServer -PdevTools            # server self test; passes when the log says SELFTEST DONE failures=0
./gradlew runGameTestServer -PdevTools -PmodjsJar=<ModJS jar>
python ../scripts/client_tour.py neoforge-26.2    # client test with screenshots; add --mods jei, rei or bei
python ../scripts/client_tour.py forge-26.2 --playtest   # a scripted play session: dress, die, quit, reopen, reload
```

The server test exits with a non-zero code even when it passes; read the log. On the studio PC run Gradle through the
slot wrapper.

## Docs

[For mod and pack makers](docs/api.md) · [Scripting](docs/scripting.md) · [Compatibility](docs/compatibility.md) ·
[Testing](docs/testing.md) · [Plan and design](PLAN.md)

MIT license.
