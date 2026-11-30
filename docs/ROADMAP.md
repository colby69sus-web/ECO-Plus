# ECO+ Development Roadmap

## Phase 0 — Foundation
- [x] Create public repository.
- [x] Establish project identity and scope.
- [x] Add initial Fabric client project structure.
- [ ] Generate and commit the Gradle wrapper.
- [ ] Run the first local Gradle build.
- [ ] Launch the client from the development environment.

## Phase 1 — Assistant and UI foundation
- [x] Add a configurable assistant key mapping (default J).
- [x] Add the in-game assistant screen and chat input.
- [x] Add a read-only local player-context preview.
- [ ] Add persistent conversation history.
- [ ] Add navigation and reusable UI components.
- [ ] Add search and empty/loading/error states.
- [ ] Add settings and theme configuration.
- [ ] Review visual quality before expanding the UI.

## Phase 2 — Game awareness
- [x] Establish the first local player-context snapshot.
- [ ] Add equipped-item and complete inventory summaries.
- [ ] Add nearby entity and block context with strict scan limits.
- [ ] Add visible screen/menu context.
- [ ] Add chat and server-announcement context.
- [ ] Add explicit context selection and privacy controls.

## Phase 3 — Economy domain
- [ ] Add exact currency and quantity value objects.
- [ ] Add buy, sell, bulk and stack calculations.
- [ ] Add configurable fees and taxes.
- [ ] Add comprehensive unit tests.

## Phase 4 — Market data and server adapters
- [ ] Add item catalogue search.
- [ ] Add manual price observations.
- [ ] Add server-specific profiles.
- [ ] Add DonutSMP adapter for verified, client-visible economy responses.
- [ ] Add generic configurable economy adapters.
- [ ] Add price comparison, history and validated import/export.

## Phase 5 — AI providers
- [ ] Define provider interface and request/response models.
- [ ] Add optional local AI provider.
- [ ] Add opt-in online provider support.
- [ ] Add context assembly and prompt-injection-resistant data handling.
- [ ] Keep AI answers grounded in retrieved game/economy observations.
- [ ] Add cancellation, timeout, error and offline states.

## Phase 6 — In-game convenience and compatibility
- [ ] Add configurable HUD widgets.
- [ ] Add inventory and shop screen helpers where technically and server-rule compatible.
- [ ] Build a compatibility matrix for Minecraft 1.21.x.
- [ ] Add version-specific build modules where APIs differ.
- [ ] Profile startup, memory use and rendering overhead.
- [ ] Test with common client mod combinations.

## Phase 7 — Public release
- [ ] Prepare release notes and installation guide.
- [ ] Publish tested artifacts.
- [ ] Add issue templates and support documentation.
- [ ] Prepare Modrinth project page after release quality checks.

A phase is complete only after its acceptance checks pass. Planned features are not advertised as implemented.
