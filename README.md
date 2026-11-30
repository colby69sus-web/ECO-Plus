# ECO+

A client-side Minecraft economy companion and game-aware assistant for public ECO servers.

ECO+ helps players understand markets, compare prices, calculate costs and inspect their own in-game context. It is designed to run on the player's client without requiring a server installation.

Development status: Early development. Minecraft Java 1.21.11 with Fabric is the current build target. Other Minecraft 1.21.x releases require separate compatibility builds and tests.

## Assistant

Press J to open the ECO+ assistant. Press O to open the ECO+ Feature Hub. Press Esc to close either screen. Both keybinds can be changed under Options → Controls → Key Binds → ECO+.

The assistant provides an in-game chat UI, bounded read-only game context, and asynchronous AI provider calls. Local Ollama is the default provider. An OpenAI-compatible Chat Completions provider can be selected in the in-game Settings screen.

Chat history is saved locally in config/ecoplus-history.json and can be cleared from Assistant Settings. Game context snapshots and API keys are not saved in conversation history.

## Feature Hub (O)\n\nThe Feature Hub provides a compact dark interface with separate Streamer, Chat & Safety, Extras and Farming pages. Feature preferences and records are saved locally in config/ecoplus-features.json.\n\n- Streamer: manually verified auction tracking, free-entry giveaway participant roster and winner selection, plus locally composed test alerts. No external donation/OBS service is connected.\n- Chat & Safety: optional local ad/custom-word alerts for visible messages, plus warnings recorded when payment or teleport commands are sent. Messages are not hidden and commands are never blocked or executed by ECO+.\n- Extras: local task list and exact decimal multiplication calculator. Tasks are local notes; scheduled notifications and command macros are not implemented.\n- Farming: session timer, manually verified payout/item totals and revenue-per-hour calculation. ECO+ does not infer payouts from arbitrary chat or automate selling.\n\nThese tools are client-side and do not require server installation. Server-specific parsing, live OBS/donation integrations and visual screenshot analysis remain separate future work.\n\n## AI and server settings

Open the assistant, then select Settings. Configure:
- provider: ollama or openai-compatible
- endpoint and model
- environment-variable names for AI and DonutSMP API keys (the actual keys are never entered into ECO+ or stored in its config)
- server profile: auto, generic or donutsmp
- optional remote game-context sharing

Default local Ollama configuration uses http://localhost:11434 and qwen2.5:1.5b. For an OpenAI-compatible provider, choose a model supported by the account, set the API key in the configured Windows environment variable, and restart Minecraft.

The typed conversation is sent to the selected AI provider. Game-context sharing with remote providers is off by default. OpenAI-compatible remote endpoints must use HTTPS so API keys are not sent over an unencrypted connection; HTTP is accepted only for localhost/loopback. Any Ollama endpoint outside localhost/loopback is treated as remote and requires opt-in. When remote context sharing is off, only the current question is sent; prior assistant replies are withheld to prevent earlier local game information from being forwarded indirectly.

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

Game data is read from the Minecraft client. It is not sent to a remote AI provider unless the user opts in.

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
- Remote game-context sharing is off by default.
- API keys are read from environment variables and never logged.
- All DonutSMP API requests are read-only.
- No anti-cheat bypasses or restricted-data extraction.

See docs/AI_ASSISTANT.md and docs/COMPATIBILITY.md.
