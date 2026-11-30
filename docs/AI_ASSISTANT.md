# ECO+ AI Assistant

## User experience

Press the configurable J keybind to open the in-game assistant. Press Esc to close it. Pressing J while the assistant is open does not close it or steal typed text. The key appears under Options → Controls → Key Binds → ECO+ Assistant. The screen is non-pausing and provides chat, provider status and a game-context snapshot.

## Implemented code

- Asynchronous AI calls using Java HttpClient; calls do not block the Minecraft client tick/render thread.
- Local Ollama chat provider.
- OpenAI-compatible Chat Completions provider.
- In-game settings screen for provider, endpoint, model, environment-variable names, server profile and remote context-sharing opt-in.
- Local-only conversation history saved to config/ecoplus-history.json, with a clear-history control.
- API keys read from environment variables, not written into ECO+ config.
- Up to 12 recent user/assistant turns sent to the provider when conversation context sharing is enabled.
- Local game snapshot: player, server address, vitals, inventory/equipment, dimension, biome, coordinates, nearby entities, nearby blocks and open container item names/counts plus visible tooltip/lore text.
- Visible client chat and server game-message capture.
- Bounded local store of recently issued economy commands and following server text.
- Official DonutSMP read-only Auction House API client with search/sort and a five-page request cap.
- Official DonutSMP player stats and money leaderboard API readers for balance and /baltop questions.
- Deterministic BigDecimal calculations for totals, unit prices, listing averages, weighted averages and inventory valuation.
- No command execution or transaction actions.

## Provider and privacy configuration

Open the assistant and select Settings. Configure:
- provider: ollama or openai-compatible
- endpoint and model
- environment-variable names for AI and DonutSMP API keys (not the actual key contents)
- serverProfile: auto, generic or donutsmp
- allowOnlineGameContext: off by default

Only an Ollama endpoint resolving to localhost or loopback is treated as local. OpenAI-compatible endpoints must use HTTPS for remote hosts because ECO+ sends the API key in an Authorization header; plain HTTP is allowed only for localhost/loopback. A remote Ollama host and all OpenAI-compatible providers require explicit game-context opt-in. When remote context sharing is disabled, only the current user question is sent; previous assistant replies are withheld to prevent local game information from being forwarded indirectly.

Conversation messages are stored locally in config/ecoplus-history.json. This file can be cleared in Assistant Settings. Live game-state snapshots are not written to this history file.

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
- Auto profile detection checks whether the server address contains "donut"; otherwise the generic profile is used. The profile can be forced manually in settings.
- The five-page cap means very large Auction Houses may not be fully scanned for averages/highest listings.
- API listings are current asking prices, not completed-sale prices.
- Screenshot-based visual understanding is not implemented; direct client state is the primary source.
- Persistent history is local to the Minecraft config directory and is not synchronized between computers.
