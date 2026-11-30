# ECO+ AI Assistant

## Product behavior

The assistant is an in-game chat screen opened with a configurable key mapping. The initial default is **J**. Players can change it under **Options → Controls → Key Binds → ECO+ Assistant**.

The assistant is designed to use structured client-side game state first, with screenshot understanding as an optional fallback. It must not infer or invent server prices.

## Current implementation

The first UI milestone provides:

- A key mapping to open and close the assistant screen.
- A chat-style message history and text input.
- Enter-to-submit and a Send button.
- A local game-context preview for dimension, coordinates, health, hunger, XP level, inventory occupancy and a small inventory preview.
- A refresh control for the context preview.
- An explicit disconnected state while no AI provider is configured.

**Important:** submitted messages are not sent to an AI service in this milestone. The current screen is a UI and local-context foundation, not a working chatbot.

## Planned context pipeline

1. Read permitted client-visible state through small snapshot providers.
2. Normalize game state into Minecraft-independent context models.
3. Add server adapters for known command responses, menus and visible chat.
4. Attach only the context needed to answer each user request.
5. Require explicit consent before any game information or screenshot is sent to an online provider.
6. Keep a local provider option behind the same provider interface.

## Economy retrieval rules

- /worth, /bal, /baltop, and Auction House data are server-specific.
- Only values actually received from the server or an authorized API may be called verified.
- Store the source, server profile and retrieval time with each observation.
- Mark missing, stale, partial or ambiguous data clearly.
- Never invent listings, prices, balances, average prices or profits.
- Calculations use the economy domain layer and exact arithmetic, not AI-generated arithmetic.

## Permission boundary

- Read-only game awareness is the default.
- Sending context to a provider requires opt-in.
- Executing a command requires a separate explicit permission.
- Transactions and destructive inventory actions are not automatic.
- No anti-cheat bypass, restricted-data extraction or server-rule evasion.
