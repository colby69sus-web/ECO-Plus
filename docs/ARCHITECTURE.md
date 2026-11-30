# ECO+ Architecture

## Design principles

1. **Client-side first:** the mod must not require a server plugin for its core features.
2. **Local-first data:** price records and profiles are stored locally by default.
3. **Server-aware, not server-dependent:** each server can have a separate profile, but the core calculator works offline.
4. **Version isolation:** Minecraft-specific APIs stay at the Fabric integration boundary.
5. **Accurate money math:** use BigDecimal or integer minor units for currency; never binary floating point.
6. **Player-controlled data:** no silent collection or upload of server/player information.
7. **Evidence-backed AI:** the AI explains retrieved observations; it does not manufacture missing game or market data.

## Planned layers

### Fabric client boundary

Responsibilities:
- Client entrypoint, lifecycle and key mappings.
- Screen registration and HUD rendering.
- Reading permitted client-visible information.
- Adapting Minecraft item identifiers to ECO+ domain models.

### Assistant

Planned packages:
- assistant: conversation orchestration and request lifecycle.
- awareness: normalized local snapshots for player, inventory, world, entities, screens and chat.
- ai: provider interface, local/online providers and context assembly.
- permissions: context sharing and action permissions.

The assistant UI is opened through a configurable key mapping. The first milestone includes the screen and a local player-context preview; it does not yet connect to an AI provider.

### Presentation

Planned packages:
- screens: assistant, dashboard, market, calculator, portfolio and settings screens.
- hud: optional movable economy widgets.
- components: reusable buttons, fields, tables and chart primitives.
- theme: colors, spacing, typography and UI configuration.

### Domain core

Planned packages:
- economy: currency amounts, quantities, fees and profit calculations.
- market: listings, quotes, price observations and comparisons.
- portfolio: player-maintained item holdings and valuations.
- catalog: item identifiers and searchable item metadata.
- profiles: server identity and profile selection.

Domain classes should not import Fabric or Minecraft classes. This keeps calculations testable without launching Minecraft.

### Data and integrations

Planned packages:
- storage: schema-versioned local persistence and backups.
- importexport: validated JSON/CSV import and export.
- integration: server adapters for official data or permitted visible client information.

External data must be treated as untrusted input and validated before storage.

## Data flow

1. A player selects or creates a server profile.
2. Read-only awareness providers collect permitted client-visible state.
3. Snapshots are normalized into Minecraft-independent context models.
4. A request selects only the context relevant to the player's question.
5. The permission manager controls whether selected context may leave the client.
6. Server adapters expose verified market observations to the economy domain.
7. The calculator derives totals and margins using exact arithmetic.
8. The assistant presents sourced results and identifies missing or stale data.

## Initial implementation boundary

The initial build establishes the Fabric client entrypoint, assistant key mapping, assistant screen and a local read-only snapshot of selected player state. The AI provider, economy retrieval and persistent storage are separate future milestones.
