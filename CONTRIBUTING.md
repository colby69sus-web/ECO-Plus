# Contributing to ECO+

Thanks for helping improve ECO+.

## Development rules

- Keep economy logic independent from Minecraft APIs wherever possible.
- Use exact decimal arithmetic for currency values; do not use `float` or `double` for money.
- Keep server-specific behavior behind explicit profile or integration interfaces.
- Never add automated trading, gameplay automation, exploit behavior, or server-rule bypasses.
- Do not claim a Minecraft version is supported until its build and client tests pass.
- Keep UI rendering lightweight and avoid blocking the client thread with file or network operations.

## Pull requests

1. Explain the problem and intended change.
2. Include tests for calculation or data-model changes.
3. Include the Minecraft and Fabric versions tested.
4. Include screenshots for visible UI changes.
5. Keep changes focused and update relevant documentation.

## Bug reports

Include ECO+ version, Minecraft version, Fabric Loader version, operating system, other installed mods, reproduction steps, and a relevant log excerpt. Remove personal information from logs before posting.
