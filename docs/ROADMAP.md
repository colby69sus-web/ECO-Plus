# ECO+ Development Roadmap

## Supported build target
- [x] Fabric client mod for Minecraft Java 1.21.11 / Java 21.
- [x] Configurable keybinds: J for AI Assistant, O for searchable module directory.
- [x] Automated Gradle build and unit tests in GitHub Actions.
- [ ] Launch and interactively test the mod in a real Minecraft client.

## Assistant and privacy
- [x] In-game assistant chat screen, persistent local history and settings.
- [x] Local Ollama and OpenAI-compatible provider support.
- [x] Bounded read-only player, inventory, container, nearby entity and block context.
- [x] API keys read from environment variables.
- [x] Remote game-context sharing off by default.
- [ ] Verify providers with a real local Ollama service and configured online account.
- [ ] Validate context extraction across modded inventories and custom containers.
- [ ] Optional screenshot understanding with explicit sharing consent.

## Economy workspace
- [x] Persistent sourced price quotes with timestamps and quantities.
- [x] Searchable item records and latest quote per item.
- [x] Latest-per-shop price comparison.
- [x] Recorded market history chart and measured seven-day change when enough history exists.
- [x] Exact profit, fees and margin; four-operation quick calculator; separate stack/bulk totals.
- [x] Inventory valuation with unpriced items kept separate.
- [x] Configurable price-ceiling alerts and local notifications on newly saved quotes (no background polling).
- [x] Read-only DonutSMP Auction House query integration.
- [x] Strict generic /worth candidate parsing with player confirmation before saving.
- [x] Optional read-only custom economy HUD.
- [ ] Validate DonutSMP API access with a user-generated key and a live test session.
- [ ] Add generic-server parser fixtures based on real, user-supplied examples.
- [ ] Validate custom-item matching against server-specific item IDs and metadata.
- [ ] Add transaction fee presets by server after verifying their rules.

## Searchable feature directory and utilities
- [x] Search-first grouped tile directory with adaptive columns and scrolling.
- [x] Per-tile ON/OFF state and right-click toggle interaction, including independent calculator pages.
- [x] Streamer auction tracker and free-entry giveaway roster.
- [x] Local stream-alert composer and manual donation ledger.
- [x] Phrase alerts, opt-in phrase hiding, local second-chat history and sensitive-command warnings.
- [x] Text-format preview/copy helper.
- [x] Local task list, one-time/daily reminders and exact calculator.
- [x] Farming session timer, manual verified payout log, hourly totals and 60-second sample.
- [x] Sound-category controls and optional durability warnings.
- [x] Private local waypoints and coordinate copy.
- [ ] OBS overlay and external donation integration with explicit provider authorization.
- [ ] A fully separate second-chat overlay, not just local captured history.
- [ ] Texture/resource-pack mixer and cosmetic preview studios.
- [ ] RTP map after identifying a trusted server-specific data source.
- [ ] Broader spawner and generic-server price sources.

## Final quality checks
- [x] Add automated tests for economy arithmetic, parsing, market analysis and inventory valuation.
- [x] Add automated tests for chat safety, assistant privacy, farming and streamer roster logic.
- [ ] Complete a clean CI build on the final release commit.
- [ ] Test at 854×480, 1280×720 and 1920×1080 in an actual Minecraft client.
- [ ] Test DonutSMP live data with the user's own API key.
- [ ] Test generic-server worth formats using samples from supported servers.
- [ ] Profile memory and tick cost in a live client.
- [ ] Publish a tagged release after manual testing and compatibility review.

## Explicit boundaries
- No automated purchasing, selling, transferring, item dropping or command execution.
- No anti-cheat bypass, restricted-data extraction or paid giveaway chances.
- Unknown prices remain unknown; asking prices are not represented as completed sales.
- Client-side features do not require a server plugin unless a future integration explicitly says otherwise.
