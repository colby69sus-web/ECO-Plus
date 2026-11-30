# ECO+

**A client-side Minecraft economy companion for public ECO servers.**

ECO+ helps players understand markets, compare prices, calculate costs and track their own economy data. It is designed to run on the player's client without requiring server installation.

> **Development status:** Early development. The initial development baseline is Minecraft Java 1.21.11 with Fabric. Other Minecraft 1.21.x releases will be added as separately tested compatibility builds.

## Goals

- Client-side Fabric mod; no mandatory server plugin.
- Server-specific price profiles because economy rules differ between servers.
- Transparent, player-controlled price data.
- Accurate bulk, stack, cost and profit calculations.
- Lightweight GUI and optional HUD.
- Local-first storage with import/export.
- No automated trading, gameplay automation, exploits or server-rule bypasses.

## Planned features

- Market: manually recorded prices, comparisons and price history.
- Calculator: buy/sell totals, bulk quantities, fees and profit margins.
- Portfolio: player-maintained item records and estimated values.
- Database: searchable Minecraft item catalogue.
- HUD: configurable economy widgets.
- Profiles: separate data for each server.

ECO+ cannot magically read every server's private shop database. Price information must come from player-entered records, permitted visible game information, or an official server-provided integration.

## Development environment

- Java Development Kit 21
- Gradle
- Fabric Loom
- Minecraft Java Edition 1.21.11
- Fabric Loader and Fabric API versions declared in `gradle.properties`

Open the repository in IntelliJ IDEA or another Java IDE with Gradle support. The Gradle wrapper will be added with the first local build setup.

## Repository layout

```text
ECO-Plus/
├── docs/                   # Architecture, roadmap and compatibility policy
├── src/main/java/          # Fabric client entrypoint and application code
├── src/main/resources/     # Fabric metadata and assets
├── src/test/java/          # Unit tests for Minecraft-independent logic
├── build.gradle
├── gradle.properties
└── settings.gradle
```

## Build

After the Gradle wrapper has been generated, run:

**Windows**
```powershell
.\gradlew.bat build
```

**macOS / Linux**
```bash
./gradlew build
```

The remapped mod JAR will be produced in `build/libs/`.

## Compatibility policy

ECO+ targets the Minecraft 1.21.x family, but compatibility is only claimed for versions with a dedicated build and successful testing. See [the compatibility matrix](docs/COMPATIBILITY.md).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Bug reports should include the ECO+ version, Minecraft version, Fabric Loader version, other installed mods, and a relevant log excerpt.

## License

ECO+ is distributed under the MIT License. See [LICENSE](LICENSE).
