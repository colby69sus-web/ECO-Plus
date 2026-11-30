# ECO+

**A client-side Minecraft economy companion and game-aware assistant for public ECO servers.**

ECO+ helps players understand markets, compare prices, calculate costs and inspect their own in-game context. It is designed to run on the player's client without requiring server installation.

> **Development status:** Early development. The initial development baseline is Minecraft Java 1.21.11 with Fabric. Other Minecraft 1.21.x releases will be added as separately tested compatibility builds.

## Goals

- Client-side Fabric mod; no mandatory server plugin.
- Server-specific price profiles because economy rules differ between servers.
- Transparent, player-controlled price data.
- Accurate bulk, stack, cost and profit calculations.
- A configurable in-game AI assistant keybind and chat screen.
- Read-only game awareness, with explicit permission before information is sent to an online AI.
- Lightweight GUI and optional HUD.
- Local-first storage with import/export.
- No automated trading, gameplay automation, exploits or server-rule bypasses.

## Assistant

Press **J** to open the ECO+ assistant. The key can be changed in **Options → Controls → Key Binds → ECO+ Assistant**.

The first assistant milestone includes the in-game chat UI and a local preview of selected player state. An AI provider is not connected yet, so messages are not transmitted and no AI answers are fabricated. See the assistant design in docs/AI_ASSISTANT.md.

## Planned features

- Market: manually recorded prices, comparisons and price history.
- Calculator: buy/sell totals, bulk quantities, fees and profit margins.
- Portfolio: player-maintained item records and estimated values.
- Database: searchable Minecraft item catalogue.
- HUD: configurable economy widgets.
- Profiles: separate data for each server.
- Game awareness: inventory, equipment, player state, world, visible entities, screens and chat.
- AI providers: online and optional local providers behind one interface.

ECO+ cannot magically read every server's private shop database. Price information must come from player-entered records, permitted visible game information, or an official server-provided integration.

## Development environment

- Java Development Kit 21
- Gradle
- Fabric Loom
- Minecraft Java Edition 1.21.11
- Fabric Loader and Fabric API versions declared in gradle.properties

Open the repository in IntelliJ IDEA or another Java IDE with Gradle support.

## Repository layout

    ECO-Plus/
    ├── docs/                   # Architecture, roadmap, compatibility and assistant design
    ├── src/main/java/          # Fabric client entrypoint and application code
    ├── src/main/resources/     # Fabric metadata, translations and assets
    ├── src/test/java/          # Unit tests for Minecraft-independent logic
    ├── build.gradle
    ├── gradle.properties
    └── settings.gradle

## Build

The Gradle wrapper is not committed yet. Install Gradle 9.8.2, then run from the repository root:

**Windows PowerShell**
    
    gradle build

The remapped mod JAR will be produced in build/libs/. GitHub Actions provisions Gradle 9.8.2 automatically for CI builds.

## Compatibility policy

ECO+ targets the Minecraft 1.21.x family, but compatibility is only claimed for versions with a dedicated build and successful testing. See docs/COMPATIBILITY.md.

## Contributing

See CONTRIBUTING.md. Bug reports should include the ECO+ version, Minecraft version, Fabric Loader version, other installed mods, and a relevant log excerpt.

## License

ECO+ is distributed under the MIT License. See LICENSE.
