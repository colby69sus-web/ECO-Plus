# Feature Expansion — Streamer, Chat, Extras and Farming

This document records the first implementation batch for the four requested ECO+ feature groups. It describes code that exists today and deliberately separates it from UI or server integration work that is not complete.

## Implemented foundations

### Extras
- `CalculatorEngine` uses `BigDecimal` for exact multiplication, division and stack totals.
- `TodoItem` is an immutable task model with optional due time and none/daily/hourly repeat metadata.

Not yet complete: persistent task storage, reminder scheduling, calculator screen, inventory shortcut and command-hotkey UI.

### Chat and safety
- `ChatFilterEngine` classifies visible text as normal, advertisement or custom-word match.
- `ChatSafetyGuard` identifies payment and teleport commands and provides a warning message.

These classes do not hide messages, intercept commands or execute anything. Not yet complete: settings UI, persistent filter lists, client chat overlay and confirmation integration.

### Farming
- `FarmingSessionStats` tracks supplied payout events, item counts, session revenue, active runtime and rolling hourly revenue.
- Server-specific chat parsing is intentionally kept outside the tracker.

Not yet complete: DonutSMP/HugoSMP payout fixtures, verified payout parser, history persistence, minute-test UI, multiplier projection UI and live session integration. No automatic selling or clicking macro is included.

### Streamer tools
- `StreamerAuctionTracker` records manually verified bids and rejects bids that do not exceed the current bid.
- `GiveawayRoster` stores unique free-entry participants.

These are local data models only. They do not send payments or commands. The giveaway roster does not collect entry payments or sell chances. Not yet complete: auction dashboard, countdown, donation alert UI, participant import, export and host-controlled winner workflow.

## Integration and release status

The new classes are not yet wired into the main ECO+ menu or live Minecraft events. They must not be advertised as fully usable in-game features yet.

The next implementation steps are:
1. Add a unified ECO+ feature hub and per-feature enable/disable settings.
2. Add local persistence for tasks, chat rules and streamer/farming session history.
3. Connect only well-defined client-visible events to the trackers.
4. Add server-specific payout fixtures before interpreting chat amounts as revenue.
5. Add the in-game screens and configurable keybindings.
6. Run Gradle tests/build and validate the resulting JAR in a real Minecraft 1.21.11 client.

## Safety and compatibility

- Read-only by default.
- No automatic buying, selling, transferring or item discarding.
- No automated command execution or gameplay macros.
- No paid giveaway entries or paid chances.
- Server-provided chat and menu text is untrusted and must not be treated as verified prices or payments without a matching parser.
- Features must report when a server adapter is unsupported or data is unavailable.
