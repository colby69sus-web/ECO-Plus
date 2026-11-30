# Feature Expansion — Streamer, Chat, Extras and Farming

The four requested feature groups now have a shared in-game hub, local persistence and initial live client-event integration. Open the hub with **O**. The AI Assistant remains on **J**.

## Shared UI and storage

- `FeatureHubScreen` provides Overview, Streamer, Chat & Safety, Extras and Farming pages.
- Dark, restrained panel styling, consistent spacing, compact navigation and a direct Assistant shortcut.
- Each module has an enable/disable preference.
- `FeatureDataStore` stores preferences and local records in `config/ecoplus-features.json`.
- The hub does not pause the game.

## Streamer tools

Implemented:
- Local auction tracker with item, starting bid, manually verified bidder and bid amount.
- Rejects bids that do not exceed the current bid.
- Free-entry giveaway roster with unique participants and a winner selection after the roster is closed.
- Local test-alert composer and bounded recent alert history.

Not implemented:
- OBS browser-source overlay, external donation-provider OAuth/webhooks, live donation ingestion or chat-driven automatic bid parsing.
- Auction countdown and export/import.

The giveaway has no paid entry, paid chances or payment handling.

## Chat and safety

Implemented:
- Optional client-visible message classification for built-in advertisement phrases and custom local word/phrase rules.
- Recent local alert history in the hub.
- Warnings recorded when outgoing payment or teleport commands are sent.

The feature does not hide messages, modify server chat, block commands or execute commands. It cannot identify every scam or impersonation. Custom rules are local heuristics, not a server moderation system.

## Extras

Implemented:
- Persistent local task list with complete-first and clear controls.
- Exact decimal multiplication using `BigDecimal`.

Not implemented:
- Scheduled desktop/game notifications, recurring reminder scheduler, command macros or an inventory calculator screen.
- The existing calculator engine also supports division and stack totals for future UI integration.

## Farming

Implemented:
- Start/stop session timer, including clean stop on multiplayer disconnect.
- Manual entry of verified payout amount and item count.
- Session revenue, item count, payout count, elapsed time and revenue-per-hour display.
- Local persistence.

Payouts are deliberately manual. Arbitrary server messages are not treated as proof of a sale. Automatic farming, clicking and selling are not implemented.

## Verification and remaining work

- Unit tests cover calculator arithmetic, chat classification/safety, farming calculations, auction bid ordering and giveaway roster uniqueness.
- GitHub Actions runs the Gradle build and tests on Java 21 and produces a remapped JAR on success.
- A successful CI build was observed on an intermediate feature-hub revision. The latest UI refinements and disconnect integration still require a fresh successful CI run.
- Real Minecraft GUI review at multiple resolutions and live server testing are still required.

## Safety and compatibility

- Read-only by default.
- No automated buying, selling, transferring or item discarding.
- No automated command execution or gameplay macros.
- No paid giveaway entries or paid chances.
- Server-provided text is untrusted; ECO+ only records heuristic alerts.
- No screenshot transmission or remote sharing is added by this feature expansion.
