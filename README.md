# ECO+

A client-side Minecraft economy companion and game-aware assistant for Java 1.21.11 with Fabric. ECO+ is designed to work without a server-side plugin. Server-specific functionality is shown with its source and limitations rather than treated as universal.

**Current development build:** 0.4.0 (draft PR; not yet a public release). Real Minecraft GUI testing and live-server validation are still required.

## Open the interface

- Press **O** to open the searchable ECO+ module directory.
- Press **J** to open the AI Assistant.
- Press **Esc** to close a screen.
- Both keybinds can be changed in Options → Controls → Key Binds → ECO+.

The module directory follows a search-first, grouped tile layout. Left-click a tile to open it. Right-click a supported tile to enable or disable it; its ON/OFF preference is saved locally. Scroll the directory on shorter screens.

## Economy workspace

The economy workspace is the main feature of ECO+.

- **Price tracker:** save dated price quotes with their item, quantity, shop/source and provenance. Fetch structured DonutSMP Auction House listings with a configured API key. Other servers can use manual records until a real source/adapter is available.
- **Profit calculator:** calculate buy cost, sell revenue, fees, profit and margin with exact decimal arithmetic.
- **Shop comparison:** compare the latest saved quote from each recorded source for an exact item ID or display name; partial names are not mixed into one comparison.
- **Item database:** search the items for which ECO+ has saved quotes and see the latest quote per item.
- **Market history:** inspect saved quotes and a price-history chart. A seven-day percentage change is shown only when a quote exists at or before the seven-day comparison point.
- **Inventory value:** value the player's current inventory using saved prices. Unpriced items are excluded from the total and listed separately; Ender Chests and open containers are not included.
- **Quick calculator:** exact decimal addition, subtraction, multiplication and division. **Stack & bulk calculator** separately totals 64-item stacks plus extra items.
- **Custom economy HUD:** optional, initially disabled read-only overlay for a watched saved price or quote count and verified farming revenue. Top-left position and watched item are configurable.

All prices in the local database are sourced records, not guaranteed live market prices. Manual entries are labelled as user-entered. DonutSMP listings are current asking prices, not proof of completed sales. Market history begins when ECO+ records observations; it is not a backfilled price feed.

### DonutSMP data

The read-only DonutSMP API integration supports Auction House listings, player stats/balance and the money leaderboard. The in-game economy screen can fetch Auction House listings using the user's own `DONUTSMP_API_KEY` Windows environment variable. Create a key in game using the server's `/api` flow and restart Minecraft after setting the environment variable.

The API does not document a `/worth` endpoint. ECO+ therefore observes visible `/worth` output and only recognizes a narrow set of simple single-line item/quantity/price formats. Parsed lines appear as **unverified candidates** in Worth Import. The player must confirm each candidate before it is saved. Server-specific item names are not automatically treated as vanilla Minecraft items.

### Other servers

ECO+ captures client-visible economy messages and recently issued economy commands. Command names and output formats differ between servers. The generic parser is deliberately conservative; only visible responses inside a short window after an economy command are captured as economy evidence. Ordinary chat is not retained by the economy evidence collector, and unknown formats are not silently turned into prices. There is no universal source for other servers' shop, spawner or Auction House prices.

## FWM-inspired client tools

ECO+ uses its own UI and implementation, taking inspiration from the searchable tile directory and dedicated tool screens in FWM. Available modules include:

- **Streamer:** manually verified auction tracker, free-entry giveaway roster, local stream-alert composer and manually verified donation ledger. OBS overlays and external donation-provider integrations are not connected.
- **Chat & Safety:** optional phrase alerts, opt-in local phrase hiding, a second local message history, warnings for sensitive outgoing commands, and a color-code preview/copy helper. It is not a complete moderation or scam-detection system.
- **Farming:** session timer, manually verified payout/item log, revenue-per-hour, lifetime revenue and a 60-second payout sample. ECO+ does not automate farming, clicking or selling.
- **Extras:** local to-do list, one-time/daily reminders and exact calculator.
- **Client quality of life:** local sound-category controls and opt-in low-durability warnings.
- **World tools:** private local waypoints with coordinate copy.

Some reference-style features remain visibly marked **IN DEVELOPMENT**, **LIMITED** or **SOURCE NEEDED** in the directory: resource-pack/texture studios, totem and armour-trim studios, RTP mapping, a fully separate second-chat overlay and universal spawner-price coverage. Automated selling macros and automatic command hotkeys are not included.

## Assistant

The assistant provides an in-game chat UI, bounded read-only game context and asynchronous AI provider calls. Local Ollama is the default provider. An OpenAI-compatible Chat Completions provider can be selected in Assistant Settings.

Game context includes player health, hunger, armour, XP, coordinates, dimension, biome, equipment, a bounded inventory summary, nearby entities/blocks and visible container information. Context sharing with remote providers is off by default. Conversation history is saved locally in `config/ecoplus-history.json` and can be cleared from Assistant Settings.

API keys are read from environment variables and are not stored in ECO+ config files or logs. Remote Ollama hosts and non-local OpenAI-compatible endpoints require explicit remote-context consent. OpenAI-compatible remote endpoints must use HTTPS; HTTP is accepted only for localhost/loopback.

## Local data

- Economy quotes and price pings: `config/ecoplus-economy.json`
- Feature preferences and local records: `config/ecoplus-features.json`
- Assistant history: `config/ecoplus-history.json`

These files remain on the client. ECO+ does not upload them automatically.

## Build and install

Requirements: Java 21, Minecraft Java 1.21.11, Fabric Loader 0.20.1 or newer, and Fabric API.

Build from the repository root:

Windows PowerShell:
```powershell
.\gradlew.bat build
```

macOS / Linux:
```bash
./gradlew build
```

The remapped mod JAR is produced in `build/libs/`. Successful GitHub Actions runs also upload a build artifact. Put the JAR in `%appdata%\.minecraft\mods` with Fabric API installed.

## Compatibility, privacy and boundaries

- Minecraft 1.21.11 / Fabric / Java 21 is the supported build target. Other 1.21.x versions are not claimed as compatible until built and tested separately.
- Read-only information gathering is the default.
- No automated purchasing, selling, transferring, item dropping or command execution.
- No anti-cheat bypass or restricted-data extraction.
- Price data includes its source and timestamp. Unknown or unverified data is not presented as a fact.
- Client-only utilities do not require a server plugin.

See `docs/AI_ASSISTANT.md`, `docs/COMPATIBILITY.md`, `docs/FEATURE_EXPANSION.md` and `docs/ROADMAP.md`.
