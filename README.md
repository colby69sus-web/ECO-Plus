# ECO+

**A client-side Minecraft economy companion and game-aware assistant for public ECO servers.**

ECO+ helps players understand markets, compare prices, calculate costs and inspect their own in-game context. It is designed to run on the player's client without requiring server installation.

> **Development status:** Early development. Minecraft Java 1.21.11 with Fabric is the current verified build baseline. Other Minecraft 1.21.x releases require separate compatibility builds and tests.

## Assistant

Press **J** to open the ECO+ assistant. Rebind it under **Options → Controls → Key Binds → ECO+ Assistant**.

The assistant includes an in-game chat UI, bounded read-only game context, and asynchronous AI provider calls. Local Ollama is the default provider. An OpenAI-compatible Chat Completions provider can be selected by editing config/ecoplus.json and supplying an API key through an environment variable.

## AI provider configuration

ECO+ creates config/ecoplus.json after first launch.

Default local configuration:

    {
      "provider": "ollama",
      "endpoint": "http://localhost:11434",
      "model": "qwen2.5:1.5b",
      "apiKeyEnvironmentVariable": "OPENAI_API_KEY",
      "serverProfile": "generic",
      "allowOnlineGameContext": false,
      "requestTimeoutSeconds": 90
    }

To use an OpenAI-compatible provider, set provider to openai-compatible, endpoint to https://api.openai.com/v1, choose a model supported by your API account, set the OPENAI_API_KEY environment variable, and restart Minecraft. Other compatible endpoints may be configured the same way.

API keys are read from the configured environment variable; ECO+ does not write them into its config. Keep your key private. Online providers receive the conversation you type. Game context and captured server text are omitted for online providers unless allowOnlineGameContext is deliberately set to true.

The assistant runs requests asynchronously. Failed provider requests produce an in-game error instead of freezing Minecraft.

## Game awareness

The local snapshot currently includes:
- Player name, health, maximum health, hunger, armor and XP level.
- Coordinates, dimension and biome.
- Main hand, offhand and armor equipment.
- A bounded inventory item summary.
- Up to 12 nearby entities within 16 blocks.
- A bounded sample of nearby non-air blocks.
- The screen title and visible item names/counts from an open container menu when the assistant is opened.

This data is read from the Minecraft client. It is not uploaded to online providers unless the user opts in.

## Economy awareness

ECO+ captures client-visible chat/game messages and remembers recently issued economy commands such as worth, ah, bal and baltop. It retains a bounded local buffer and extracts number candidates from raw server text.

The DonutSMP profile recognizes the command family requested for this project; it does not assume a private API, fixed message format, or fixed Auction House layout. Generic servers can use the generic profile.

Important limitations:
- ECO+ does not issue economy commands automatically.
- The player must run a command or open a server menu manually.
- Server responses are raw observations. Numeric candidates are not automatically treated as verified prices.
- Auction House menu item names/counts can be read when the menu is open, but listing-price lore formats are not yet normalized.
- No automated purchasing, selling, transferring or discarding is implemented.

## Economy calculations

Money calculations use BigDecimal to avoid floating-point rounding. The reusable calculation layer supports exact totals, averages and differences.

## Build

The Gradle wrapper is not committed yet. Install Gradle 9.8.2 and Java 21, then run:

**Windows PowerShell**

    gradle build

The mod JAR is produced in build/libs/.

## Compatibility

Minecraft 1.21.11 / Fabric is the current build target. No other Minecraft 1.21.x release is claimed as supported until separately built and tested.

## Safety and privacy

- Read-only information gathering is the default.
- Online game-context sharing is off by default.
- API keys are read from environment variables and never logged.
- Commands and transactions are never run by the assistant.
- Game/server text is treated as untrusted context.
- No anti-cheat bypasses or restricted-data extraction.

See docs/AI_ASSISTANT.md and docs/COMPATIBILITY.md.
