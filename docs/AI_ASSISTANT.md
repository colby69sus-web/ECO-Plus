# ECO+ AI Assistant

## User experience

Press the configurable J keybind to open or close the in-game assistant. The key appears under Options → Controls → Key Binds → ECO+ Assistant. The screen is non-pausing and provides chat, provider status and a game-context snapshot.

## Implemented code

- Asynchronous AI calls using Java HttpClient; calls do not block the Minecraft client tick/render thread.
- Local Ollama chat provider.
- OpenAI-compatible Chat Completions provider.
- API keys read from environment variables, not written into ECO+ config.
- Up to 12 recent user/assistant turns in the current game session.
- Local game snapshot: player, server address, vitals, inventory/equipment, dimension, biome, coordinates, nearby entities, nearby blocks and open container item names/counts plus visible tooltip/lore text.
- Visible client chat and server game-message capture.
- Bounded local store of recently issued economy commands and following server text.
- Official DonutSMP read-only Auction House API client, with server-side item search/sort and a five-page request cap.
- Structured Auction House listings include item id/name/count, total price, seller and raw time-left value.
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

Local Ollama is the default and includes the game snapshot and recent visible server text in requests. For remote providers, game and market context is omitted unless explicit opt-in is enabled. The typed conversation itself is sent to the selected AI provider to receive an answer.

## DonutSMP official API

DonutSMP documents a public read-only Auction House endpoint:

- GET https://api.donutsmp.net/v1/auction/list/{page}
- Optional JSON body with search and sort fields (for example sort = lowest_price or highest_price).
- Authorization header: Bearer YOUR_API_KEY.
- Response includes item id, display name, count, lore, listing price, seller and time_left.
- Official documentation states a 250 request/minute per-key limit.

Create your key in game with /api. Set it as a Windows environment variable named DONUTSMP_API_KEY, then fully restart Minecraft so the game process inherits it. The secret is never written into the ECO+ config or printed in logs. ECO+ uses at most five API pages for a single market query.

The API data is used only for read-only listings. Listing price is an asking price, not proof of a completed sale. If ECO+ reaches the page cap, its averages/highest/cheapest figures describe only the returned pages and are explicitly marked potentially incomplete.

The official Auction House API does not document an endpoint for /worth. ECO+ therefore continues to use the raw response to a player-issued /worth <item> command for base sell price. It never invents a missing worth price.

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

- A live DonutSMP test session and a user-generated API key have not been available during development. The API client is verified against the documented schema and test fixtures, not against the user's account.
- Server command availability and /worth output formats still need validation in game.
- Auto profile detection checks whether the server address contains "donut"; otherwise the generic profile is used. The profile can be forced manually in config/ecoplus.json.
- The five-page cap means very large Auction Houses may not be fully scanned for averages/highest listings.
- API listings are current asking prices, not completed-sale prices.
- Screenshot-based visual understanding is not implemented; direct client state is the primary source.
- Conversation history is session-only and resets when Minecraft restarts.
- Provider configuration is edited manually in config/ecoplus.json; there is not yet a dedicated settings screen.
