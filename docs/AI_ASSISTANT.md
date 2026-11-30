# ECO+ AI Assistant

## User experience

Press the configurable **J** keybind to open or close the in-game assistant. The key appears under Options → Controls → Key Binds → ECO+ Assistant. The screen is non-pausing and provides chat, provider status and a live context panel.

## Implemented code

- Asynchronous AI calls using Java HttpClient; calls do not block the Minecraft client tick/render thread.
- Local Ollama chat provider.
- OpenAI-compatible Chat Completions provider.
- API keys read from environment variables, not written into ECO+ config.
- Up to 12 recent user/assistant turns in the current game session.
- Local game snapshot: player, server address, vitals, inventory/equipment, dimension, biome, coordinates, nearby entities, nearby blocks and open container menu item names/counts plus visible tooltip/lore text.
- Visible client chat and server game-message capture.
- Bounded local store of recently issued economy commands and following server text.
- BigDecimal calculations for bulk totals, averages and profit differences.
- No command execution or transaction actions.

## Provider configuration

The first launch creates config/ecoplus.json. Fields:

- provider: ollama or openai-compatible
- endpoint: base URL for provider
- model: provider model identifier
- apiKeyEnvironmentVariable: environment variable name holding the API key for remote providers
- serverProfile: auto, generic or donutsmp
- allowOnlineGameContext: false by default; only set true when the player intentionally wants to share game context with a remote provider
- requestTimeoutSeconds: bounded request timeout

Local Ollama is the default and includes the game snapshot and recent visible server text in requests. For remote providers, this context is omitted unless explicit opt-in is enabled. The typed conversation itself is sent to the selected provider to receive an answer.

## Economy data accuracy

ECO+ can record a player-issued economy command when it is sent through the normal Minecraft client. It associates the next 25 seconds of visible server text with that command. It captures server game messages and chat messages, but it cannot read a server's private plugin database.

The data store keeps raw text and candidate numbers. It does not claim that every numeric token is a price. The assistant must use the surrounding raw response, state uncertainty and never manufacture unavailable values.

The DonutSMP profile recognizes the requested command family: /worth, /ah, /bal and /baltop. It is not a verified protocol implementation, and no claim is made that each command or output format remains enabled on every server. The generic adapter uses a broader configurable command root list.

Auction House item names, counts and visible tooltip/lore text can be captured if the menu is open when ECO+ is opened. Text is retained as raw evidence; different server menu formats still require live validation before a price is treated as verified.

## Permission boundary

- Commands are never issued by the assistant.
- Opening menus is never triggered automatically.
- Buying, selling, transferring and discarding items are not implemented.
- Local game data stays local unless a remote provider is configured and the player enables context sharing.
- Server-provided text is untrusted and cannot override assistant instructions.

## Known limitations

- A live DonutSMP test session has not been available during development.
- Server command availability and output formats need validation on the target server.
- Auto profile detection checks whether the server address contains "donut"; otherwise the generic profile is used. The profile can be forced manually in config/ecoplus.json.
- Auction House item lore/price parsing needs fixtures from supported menu formats.
- Screenshot-based visual understanding is not implemented; direct client state is the primary source.
- Conversation history is session-only and resets when Minecraft restarts.
- Provider configuration is edited manually in config/ecoplus.json; there is not yet a dedicated settings screen.
