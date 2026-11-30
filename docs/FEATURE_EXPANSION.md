# ECO+ Feature Expansion — Economy, Streamer, Chat, QoL and Farming

This document describes the current implementation on the ECO+ 0.4.0 feature branch. The project remains a draft and requires in-game review at multiple resolutions and live-server validation.

## Module directory

- Search-first grouped tile directory opened with **O**.
- Adaptive one-to-four-column layout, text fitting and mouse-wheel scrolling.
- Left-click opens a module; right-click saves its ON/OFF state.
- Disabled tiles cannot be opened. Background chat, reminder, durability and HUD services respect their related feature toggles. Economy calculator pages also check their individual feature switches.
- Individual module screens are opened from the relevant tiles rather than cramming every control into one long page.

## Economy workspace

Implemented:
- Persistent dated quotes including item ID, display name, quantity, total price, source/shop and provenance.
- Latest quote per item and searchable item records derived from saved quotes.
- Latest-per-shop comparison and a simple chart from recorded market observations.
- Seven-day percentage change only when a quote at/before the comparison date exists.
- Exact BigDecimal profit, fee and margin; a four-operation calculator; and a separate 64-item stack/bulk calculator.
- Inventory value from saved unit prices, with unknown item types shown separately.
- Per-item price-ceiling alerts; a new saved quote from a manual entry or market refresh can trigger a local chat notification. Alerts do not poll the server continuously in the background.
- Optional economy HUD for watched price / quote count and verified farming revenue.
- Read-only DonutSMP Auction House fetch with a configured `DONUTSMP_API_KEY`.

Important limits:
- DonutSMP Auction House values are asking prices, not completed-sale prices.
- Market history starts when records are captured; no older history is invented.
- Generic `/worth` parsing recognizes only strict single-line formats. Candidates remain unverified until individually confirmed.
- Non-vanilla server items are saved under a server namespace instead of being falsely matched to vanilla inventory items.
- A universal live data source for every server's shop, spawner, balance and Auction House is not available.

## Streamer tools

Implemented:
- Local auction tracker with item, starting bid, manually verified bidder and bid amount.
- Free-entry giveaway roster, unique participant names, close-roster step and local winner draw.
- Local stream-alert composer and bounded alert history.
- Donation ledger for manually verified donor/amount/note entries.

Not implemented:
- OBS browser-source overlay, external donation-provider OAuth/webhooks or live donation ingestion.
- Automated bid parsing from server chat.
- Paid entries, paid chances or any payment handling for giveaways.

## Chat and safety

Implemented:
- Optional classification/alerts for visible messages and player-defined phrases.
- Opt-in local hiding for custom phrase matches; off by default.
- Local second-chat message history, enabled separately; it is not a separate live chat overlay.
- Warnings for outgoing payment/teleport commands.
- Color-code preview and copy helper.

Limits:
- Second chat is a local history screen, not a fully separate live chat overlay.
- Custom phrase matching is a local heuristic, not a scam detector or moderation engine.
- Chat lines are never altered on the server; phrase hiding affects only this client.

## Farming and extras

Implemented:
- Farming session timer; timer stops cleanly on multiplayer disconnect.
- Manual verified payouts, items sold, payout count, revenue/hour and lifetime revenue.
- 60-second sample that calculates only from manually verified payout entries.
- Local task list and exact calculator.
- One-time and daily local reminders delivered through in-game chat.

No automatic farming, clicking, inventory selling, server command macros or automated command execution is included.

## Client quality of life and world tools

Implemented:
- Per-category local sound controls using Minecraft's sound options.
- Optional low-durability warnings with a configurable threshold.
- Local waypoint saving, dimension display and coordinate copying.

Remaining/reference-only:
- Resource-pack texture mixer, totem visual studio and armour-trim planner remain in development.
- RTP map requires a trustworthy server-specific landing-point source.
- Other reference features are shown as limited, in development, source needed or not included rather than represented as complete.

## Verification

- GitHub Actions runs Gradle build and unit tests on Java 21 and uploads a remapped JAR on success.
- Unit coverage exists for core economy math/parser/market analysis/inventory valuation, assistant privacy, chat safety, farming stats, streamer bid ordering and giveaway roster logic.
- A passing build is required for the current branch revision before packaging.
- No actual Minecraft GUI render or live-server interaction has been performed by the automated build. The next manual test should cover short-window and standard 1080p layouts, then DonutSMP with a user-generated API key.
