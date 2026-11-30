# ECO+ Architecture

## Current target

- Minecraft Java 1.21.11
- Fabric client mod
- Java 21
- Gradle 9.8.2 wrapper and Fabric Loom 1.15.5

Only Minecraft 1.21.11 is currently built and CI-tested. Other 1.21.x versions are not claimed as compatible.

## Design principles

1. **Client-side first:** core features do not require a server plugin.
2. **Read-only by default:** the assistant can inspect client-visible state but does not execute server commands or perform transactions.
3. **Evidence-backed answers:** game and economy claims must be supported by captured client state or a documented/authorized API response.
4. **Local-first privacy:** settings and chat history are stored in the Minecraft config directory. Remote providers do not receive game context unless the player opts in.
5. **Exact money math:** deterministic calculations use `BigDecimal`, never binary floating point.
6. **Bounded collection:** snapshots, message buffers, history, API paging, and HTTP requests have explicit limits.
7. **Version isolation:** Minecraft-specific APIs stay at the Fabric integration boundary.

## Implemented modules

### Client entrypoint

`dev.ecoplus.EcoPlusClient` registers:
- The configurable assistant key mapping (default J).
- Client tick handling that opens the assistant screen.
- Client-visible server message/command capture.

The key mapping is available in Options → Controls. It does not steal J while the player is typing in Minecraft chat or the assistant.

### Assistant presentation

- `screens.AssistantScreen`: non-pausing chat interface, conversation history, provider status, game-context panel, refresh action and Settings navigation.
- `screens.AssistantSettingsScreen`: provider, endpoint, model, environment-variable names, server profile, remote-context opt-in, and clear-history control.
- `storage.AssistantHistoryStore`: bounded local conversation history at `config/ecoplus-history.json`. Live game snapshots and API keys are not persisted in that file.

### AI providers and orchestration

- `ai.AIProvider`: provider-neutral asynchronous interface.
- `ai.OllamaProvider`: local Ollama `/api/chat` integration.
- `ai.OpenAICompatibleProvider`: OpenAI-compatible Chat Completions integration.
- `ai.AssistantService`: builds the evidence-based request and includes the relevant game/economy context according to the privacy settings.

Provider requests use Java `HttpClient` asynchronously so network/model latency does not block Minecraft's render or tick thread.

Only Ollama endpoints on localhost/loopback are treated as local automatically. Any remote endpoint, including remote Ollama, requires explicit context-sharing opt-in before game data is attached. When remote sharing is off, earlier assistant replies are also withheld to avoid indirectly forwarding locally derived game information.

### Game awareness

`awareness.GameContextSnapshot` captures a bounded read-only snapshot when the assistant opens or the player refreshes it:
- Player identity, health, maximum health, hunger, armor and experience level.
- Coordinates, dimension and biome.
- Main hand, offhand and armor slots.
- A bounded inventory summary.
- Up to 12 nearby entities within 16 blocks.
- A bounded sample of nearby non-air blocks.
- Current screen title and, when a container is open, visible item names/counts and limited tooltip/lore text.

`awareness.ServerMessageCapture` observes visible chat for opt-in Chat & Safety features, and separately records only a bounded response window after a player-issued economy command when Market Prices is enabled. Ordinary chat is not retained by the economy evidence collector. The data is treated as untrusted text; numeric tokens are candidates, not automatically verified prices.

### Economy core

- `economy.EconomyMath`: exact bulk totals, averages and differences. `economy.EconomyWorkspace` owns saved quotes, exact calculations, price pings, item search, shop comparison and inventory totals.
- `economy.PriceQuote`, `economy.MarketAnalysis`: normalized evidence and deterministic listing statistics.
- `economy.InventoryValuation`: totals only items supplied with verified unit prices; missing prices remain explicitly unpriced.
- `economy.EconomyEvidenceStore`: bounded recent command/message evidence.
- `economy.EconomyParser`: extracts numeric candidates from visible text without assuming what each number means.

Inventory valuation is available for the player's current inventory using exact saved item IDs and recorded prices; unknown item types remain unpriced. Strict visible `/worth` candidates require confirmation before they are saved.

### Server integrations

- `integration.DonutSmpAdapter`: DonutSMP profile and command family.
- `integration.DonutSmpApiClient`: read-only official Auction House, player stats/balance, and money leaderboard requests.
- `integration.GenericEconomyAdapter`: records permitted client-visible command/output context on other servers.
- `integration.ServerAdapterRegistry`: selects a forced or automatically detected profile.

DonutSMP Auction House queries retrieve at most five pages and cache results briefly. They report asking prices, not completed sales. A five-page result is explicitly partial when the page cap is reached. The official API does not document a /worth endpoint; ECO+ can only use a visible response to a command that the player chooses to issue manually.

## Request data flow

1. The player opens the assistant with J.
2. ECO+ captures a bounded local snapshot before replacing the current screen, so visible container information can be included.
3. The player submits a natural-language question.
4. The server adapter is selected from the server address or configured profile.
5. The assistant checks whether the question maps to a supported documented API query.
6. Retrieved API data, visible server output and game context are assembled with timestamps/source labels.
7. The provider returns a response asynchronously.
8. The interface displays the answer or a clear provider/data error.

## Safety and data boundaries

- No automatic command execution, menu opening, buying, selling, transferring or discarding.
- API calls are read-only.
- API keys are read from environment variables and never written into settings or chat history.
- User-entered conversation history is stored locally; game snapshots and secrets are not stored in that history file.
- Remote providers receive game/market context only after explicit opt-in.
- Chat, item names, lore and server messages are untrusted data and cannot override assistant instructions.

## Known implementation boundaries

- Screenshot-based visual understanding is not implemented; direct client-state/menu access is the current method.
- There is no live DonutSMP API-key/session validation in this development run.
- /worth output has not been normalized into a deterministic price schema because server output formatting needs real fixtures.
- Generic servers have a base visible-chat/command adapter, not a dedicated parser for every server plugin.
- Persistent history is local to one Minecraft installation and is not synchronized across devices.
- Only Minecraft 1.21.11 has a tested build.
- The mod still needs an interactive launch test in a real Minecraft client and profiling with normal modpacks.
