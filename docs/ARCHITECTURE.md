# ECO+ Architecture

## Design principles

1. **Client-side first:** the mod must not require a server plugin for its core features.
2. **Local-first data:** price records and profiles are stored locally by default.
3. **Server-aware, not server-dependent:** each server can have a separate profile, but the core calculator works offline.
4. **Version isolation:** Minecraft-specific APIs stay at the Fabric integration boundary.
5. **Accurate money math:** use `BigDecimal` or integer minor units for currency; never binary floating point.
6. **Player-controlled data:** no silent collection or upload of server/player information.

## Planned layers

### Fabric client boundary

Responsibilities:
- Client entrypoint and lifecycle.
- Key mappings and screen registration.
- HUD rendering.
- Reading permitted client-visible information.
- Adapting Minecraft item identifiers to ECO+ domain models.

### Presentation

Planned packages:
- `screens`: dashboard, market, calculator, portfolio and settings screens.
- `hud`: optional movable economy widgets.
- `components`: reusable buttons, fields, tables and chart primitives.
- `theme`: colors, spacing, typography and UI configuration.

### Domain core

Planned packages:
- `economy`: currency amounts, quantities, fees and profit calculations.
- `market`: listings, quotes, price observations and comparisons.
- `portfolio`: player-maintained item holdings and valuations.
- `catalog`: item identifiers and searchable item metadata.
- `profiles`: server identity and profile selection.

Domain classes should not import Fabric or Minecraft classes. This keeps calculations testable without launching Minecraft.

### Data and integrations

Planned packages:
- `storage`: schema-versioned local persistence and backups.
- `importexport`: validated JSON/CSV import and export.
- `integration`: optional adapters for official server data or permitted visible client information.

External data must be treated as untrusted input and validated before storage.

## Data flow

1. A player selects or creates a server profile.
2. The profile loads its local price observations.
3. The market layer exposes normalized quotes to the domain core.
4. The calculator derives totals and margins using exact arithmetic.
5. The presentation layer displays results.
6. Changes are persisted asynchronously, without blocking the Minecraft client thread.

## Initial implementation boundary

The first build only establishes the Fabric client entrypoint. The first functional milestone will add the independent economy domain model and unit tests before adding complex GUI behavior.
