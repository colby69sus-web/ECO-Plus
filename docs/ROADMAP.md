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
- [ ] Add persistent conversation history.
- [ ] Add a dedicated in-game provider/settings screen.
- [ ] Review the GUI in a real Minecraft window at multiple resolutions.

## Phase 2 — AI providers and privacy
- [x] Add local Ollama provider.
- [x] Add OpenAI-compatible Chat Completions provider.
- [x] Read remote API keys from environment variables.
- [x] Keep online game-context sharing disabled by default.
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
- [ ] Add a dedicated privacy/context selection UI.
- [ ] Validate inventory/menu extraction in a live modded client.

## Phase 4 — Economy core and adapters
- [x] Add exact BigDecimal bulk totals, averages and differences.
- [x] Add unit tests for calculation and numeric-candidate parsing.
- [x] Add bounded local evidence storage for manually issued economy commands and following visible server text.
- [x] Add generic and DonutSMP command-family adapters.
- [x] Add basic DonutSMP profile auto-detection from server address.
- [ ] Validate actual command availability and response formats on DonutSMP.
- [ ] Normalize /worth responses into verified item prices.
- [ ] Parse Auction House listing prices and calculate cheapest/average/highest listings from verified data.
- [ ] Add server-specific parser fixtures and tests.
- [ ] Add price history, inventory valuation and configurable transaction fees.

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

A task is marked complete only when its acceptance check passes. In particular, DonutSMP price/Auction House integration is not considered complete until tested with real server output.
