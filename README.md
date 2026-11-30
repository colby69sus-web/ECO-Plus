# ECO+

A client-side Minecraft economy companion and game-aware assistant for public ECO servers.

ECO+ helps players understand markets, compare prices, calculate costs and inspect their own in-game context. It is designed to run on the player's client without requiring a server installation.

Development status: Early development. Minecraft Java 1.21.11 with Fabric is the current build target. Other Minecraft 1.21.x releases require separate compatibility builds and tests.

## Assistant

Press J to open the ECO+ assistant. Press Esc to close it. Rebind J under Options → Controls → Key Binds → ECO+ Assistant.

The assistant provides an in-game chat UI, bounded read-only game context, and asynchronous AI provider calls. Local Ollama is the default provider. An OpenAI-compatible Chat Completions provider can be selected in config/ecoplus.json with an API key supplied through an environment variable.

## AI provider configuration

ECO+ creates config/ecoplus.json after first launch. Default local configuration:

    {
      "provider": "ollama",
      "endpoint": "http://localhost:11434",
      "model": "qwen2.5:1.5b",
      "apiKeyEnvironmentVariable": "OPENAI_API_KEY",
      "donutApiKeyEnvironmentVariable": "DONUTSMP_API_KEY",
      "serverProfile": "auto",
      "allowOnlineGameContext": false,
      "requestTimeoutSeconds": 90
    }

To use an OpenAI-compatible provider, set provider to openai-compatible, endpoint to https://api.openai.com/v1, choose a model supported by the API account, set OPENAI_API_KEY and restart Minecraft.

API keys are read from environment variables; ECO+ does not write them into its config or logs. When remote game-context sharing is off, only the current question is sent; previous assistant replies are withheld to prevent earlier local game information from being forwarded indirectly. Set allowOnlineGameContext to true only when you explicitly want the remote provider to receive the selected game and market context.

## DonutSMP integration

ECO+ supports documented, read-only DonutSMP API endpoints for Auction House listings, player stats/balance and the money leaderboard. Create a key in game with /api, then set it as the Windows environment variable DONUTSMP_API_KEY and restart Minecraft.

Auction House searches retrieve structured listings and calculate per-item prices, cheapest/highest/average and quantity-weighted averages from returned listings. Up to five pages are fetched per query. If the page cap is reached, statistics may be incomplete. The player stats route provides current balance; the money leaderboard route provides /baltop data.

The API does not document a /worth endpoint. To get the base sell price, the player must run /worth <item> normally; ECO+ captures the visible response. It does not execute commands or make transactions.

## Game awareness

The local snapshot currently includes:
- Player name, health, maximum health, hunger, armor and XP level.
- Coordinates, dimension and biome.
- Main hand, offhand and armor equipment.
- A bounded inventory item summary.
- Up to 12 nearby entities within 16 blocks.
- A bounded sample of nearby non-air blocks.
- The screen title and visible item names/counts plus bounded tooltip/lore lines from an open container menu when the assistant is opened.

Game data is read from the Minecraft client. It is not sent to an online AI provider unless the user opts in.

## Generic economy awareness

ECO+ captures client-visible chat/game messages and remembers recently issued economy commands such as worth, ah, bal and baltop. It retains a bounded local buffer and extracts numeric candidates from raw server text. Generic servers can use the generic profile.

No automated purchasing, selling, transferring or discarding is implemented.

## Build

Install a Java 21 JDK, then run from the repository root:

Windows PowerShell:
    .\gradlew.bat build

macOS / Linux:
    ./gradlew build

The first run downloads Gradle 9.8.2 automatically. The mod JAR is produced in build/libs/. CI also uploads the remapped mod JAR as an artifact on successful builds.

## Compatibility and privacy

Minecraft 1.21.11 / Fabric is the current build target. Other Minecraft 1.21.x releases are not claimed as supported until separately built and tested.

- Read-only information gathering is the default.
- Online game-context sharing is off by default.
- API keys are read from environment variables and never logged.
- All DonutSMP API requests are read-only.
- No anti-cheat bypasses or restricted-data extraction.

See docs/AI_ASSISTANT.md and docs/COMPATIBILITY.md.
