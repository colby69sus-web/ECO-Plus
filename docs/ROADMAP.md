# ECO+ Development Roadmap

## Phase 0 — Foundation
- [x] Create public repository and project identity.
- [x] Add Fabric 1.21.11 client project structure.
- [x] Add Gradle 9.8.2 wrapper.
- [x] Run CI build and unit tests on Java 21.
- [ ] Launch and interactively test the mod in a local Minecraft client.

## Phase 1 — Assistant and UI
- [x] Add configurable assistant key mapping (default J).
- [x] Add non-pausing in-game assistant chat screen.
- [x] Add message input, Send button, Enter-to-submit and session history.
- [x] Add asynchronous AI requests and provider status/error display.
- [x] Add persistent local conversation history and clear control.
- [x] Add in-game provider/server settings screen.
- [ ] Review the GUI in a real Minecraft window at multiple resolutions.

## Phase 2 — AI providers and privacy
- [x] Add local Ollama provider.
- [x] Add OpenAI-compatible Chat Completions provider.
- [x] Read remote AI and DonutSMP API keys from environment variables.
- [x] Keep remote game-context sharing disabled by default.
- [x] Treat remote Ollama hosts as remote endpoints requiring opt-in.
- [x] With remote context sharing off, withhold previous assistant replies.
- [x] Bound conversation context and provider request timeouts.
- [ ] Add provider cancellation and explicit per-request context controls.
- [ ] Verify provider behavior against a real local Ollama service and a configured online account.

## Phase 3 — Game awareness
- [x] Read player identity, health, hunger, armor, XP and coordinates.
- [x] Read dimension and biome.
- [x] Read main-hand, offhand and armor equipment.
- [x] Read a bounded inventory summary.
- [x] Read bounded nearby entity and block context.
- [x] Read open container item names/counts and visible tooltip/lore text.
- [x] Capture visible client chat and game messages.
- [ ] Add a dedicated per-request context selection UI.
- [ ] Validate inventory/menu extraction in a live modded client.
- [ ] Add optional screenshot understanding with explicit sharing consent.

## Phase 4 — Economy core and adapters
- [x] Add exact BigDecimal bulk totals, averages and differences.
- [x] Add verified price quote and market-analysis data models.
- [x] Add deterministic inventory valuation for items with verified unit prices.
- [x] Add unit tests for calculation, parser, market analysis and inventory valuation.
- [x] Add bounded local evidence storage for manually issued economy commands and following visible server text.
- [x] Add generic and DonutSMP command-family adapters.
- [x] Add basic DonutSMP profile auto-detection from server address.
- [x] Add official read-only DonutSMP Auction House API client with search/sort and a five-page request cap.
- [x] Add official read-only DonutSMP player stats and money leaderboard API parsing.
- [ ] Validate API access with a user-generated key and live DonutSMP response.
- [ ] Normalize /worth responses into verified item prices.
- [ ] Add server-specific parser fixtures for /worth and other economy command formats.
- [ ] Add price history and configurable transaction fees.

## Phase 5 — Compatibility and optimization
- [x] Establish Minecraft 1.21.11 / Fabric / Java 21 baseline.
- [x] Add automated build and test workflow.
- [ ] Add dedicated builds for other 1.21.x releases.
- [ ] Profile performance and memory in a live client.
- [ ] Test with common client mod combinations.

## Phase 6 — Public release
- [x] Upload the CI-built mod JAR as a workflow artifact.
- [ ] Prepare release notes and installation guide.
- [ ] Publish a tagged release after client and server validation.
- [ ] Prepare Modrinth project page after release quality checks.

A task is marked complete only when its acceptance check passes. API parsers are validated against documented schema examples and unit fixtures; live access still requires a user-generated key and a DonutSMP test session.

## Phase 7 — Feature Hub expansion
- [x] Add a unified Feature Hub with Overview, Streamer, Chat & Safety, Extras and Farming pages.
- [x] Add O keybinding for the Feature Hub; retain J for the AI Assistant.
- [x] Add local persistent module preferences and feature data.
- [x] Add local tasks and exact multiplication calculator UI.
- [x] Add optional visible-chat advertisement/custom-word alerts and outgoing payment/teleport command warnings.
- [x] Add farming session timer, manually verified payout/item totals and revenue-per-hour display.
- [x] Add manually verified auction bid tracking and free-entry giveaway roster/winner selection.
- [x] Add local stream alert composer and bounded alert history.
- [x] Stop active farming session timing on multiplayer disconnect.
- [ ] Run CI successfully on the final feature-hub commit after all UI refinements.
- [ ] Review the interface in a real Minecraft client at 854×480, 1280×720 and 1920×1080.
- [ ] Validate chat event handling and farming data entry on live supported servers.
- [ ] Add OBS/donation-provider integration only after provider requirements and authorization are established.
- [ ] Add configurable scheduled reminders and a reminder notification surface.
