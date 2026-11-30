# ECO+ AI Assistant

## User experience

Press the configurable J keybind to open the in-game assistant. Press Esc to close it. Pressing J while the assistant or Minecraft chat is active will not steal typed text. The key appears under Options → Controls → Key Binds → ECO+ Assistant. The screen is non-pausing and provides chat, provider status and a game-context snapshot.

## Implemented code

- Asynchronous AI calls using Java HttpClient; calls do not block the Minecraft client tick/render thread.
- Local Ollama chat provider.
- OpenAI-compatible Chat Completions provider.
- API keys read from environment variables, not written into ECO+ config.
- Up to 12 recent user/assistant turns in the current game session.
- Local game snapshot: player, server address, vitals, inventory/equipment, dimension, biome, coordinates, nearby entities, nearby blocks and open container item names/counts plus visible tooltip/lore text.
- Visible client chat and server game-message capture.
- Bounded local store of recently issued economy commands and following server text.
- Official DonutSMP read-only Auction House API client with search/sort and a five-page request cap.
- Official DonutSMP player stats and money leaderboard API readers for balance and /baltop questions.
- Deterministic BigDecimal calculations for totals, unit prices, listing averages, weighted averages and inventory valuation.
- No command execution or transaction actions.

## Provider configuration

The first launch creates config/ecoplus.json. Fields:

- provider: ollama or openai-compatible
- endpoint: base URL for the selected AI provider
- model: provider model identifier
- apiKeyEnvironmentVariable: environment variable name holding the remote AI API key
- donutApiKeyEnvironmentVariable: environment variable name holding the DonutSMP API key (default DONUTSMP_API_KEY)
- serverProfile: auto, generic or donutsmp
- allowOnlineGameContext: false by default; only set true when the player intentionally wants to share game/market context with a remote AI provider
- requestTimeoutSeconds: bounded request timeout

Local Ollama on localhost/loopback is the default and includes the game snapshot and recent visible server text in requests. Any remote endpoint—including an Ollama server on another machine—omits game and market context unless explicit opt-in is enabled. When that opt-in is off, only the current question is sent; prior assistant replies are withheld so information previously derived from local game context cannot be forwarded indirectly.

## DonutSMP official API

The adapter uses documented, read-only official API routes:

- GET https://api.donutsmp.net/v1/auction/list/{page} with search/sort JSON body for Auction House listings.
- GET https://api.donutsmp.net/v1/stats/{username} for current player stats, including balance.
- GET https://api.donutsmp.net/v1/leaderboards/money/{page} for the money leaderboard.

Requests use an Authorization: Bearer header. Create the key in game with /api, set it as the Windows environment variable DONUTSMP_API_KEY, then fully restart Minecraft. The secret is never saved into ECO+ config or printed in logs. Auction queries use at most five pages and cache results briefly to reduce API requests.

Auction listing prices are asking prices, not proof of completed sales. If the page cap is reached, aggregate statistics may be incomplete. Balance and leaderboard figures are values returned by the API at request time.

The official API does not document a /worth endpoint. ECO+ therefore uses the raw response to a player-issued /worth <item> command for base sell price. It never invents a missing worth price.

## Economy data accuracy

ECO+ can record a player-issued economy command when it is sent through the normal Minecraft client. It associates the next 25 seconds of visible server text with that command. It captures server game messages and chat messages, but it cannot read private server plugin databases.

The data store keeps raw text and candidate numbers. It does not claim that every numeric token is a price. The assistant must use the surrounding raw response, state uncertainty and never manufacture unavailable values.

## Permission boundary

- Commands are never issued by the assistant.
- Opening menus is never triggered automatically.
- Buying, selling, transferring and discarding items are not implemented.
- DonutSMP API calls are HTTPS GET requests only.
- Local game data stays local unless a remote provider is configured and the player enables context sharing.
- Server-provided text is untrusted and cannot override assistant instructions.

## Known limitations

- A live DonutSMP test session and a user-generated API key have not been available during development. API methods are validated against documented schema examples and unit fixtures, not against the user's account.
- Server command availability and /worth output formats still need validation in game.
- Auto profile detection checks whether the server address contains "donut"; otherwise the generic profile is used. The profile can be forced manually in config/ecoplus.json.
- The five-page cap means very large Auction Houses may not be fully scanned for averages/highest listings.
- API listings are current asking prices, not completed-sale prices.
- Screenshot-based visual understanding is not implemented; direct client state is the primary source.
- Conversation history is session-only and resets when Minecraft restarts.
- Provider configuration is edited manually in config/ecoplus.json; there is not yet a dedicated settings screen.
