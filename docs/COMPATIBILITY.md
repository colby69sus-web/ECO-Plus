# Minecraft Compatibility

ECO+ targets the Minecraft Java 1.21.x family.

## Current build baseline

| Minecraft version | Build status | Release status |
|---|---|---|
| 1.21.11 | Initial development baseline | Not released |

## Planned compatibility coverage

The 1.21.x family contains multiple releases with changing Minecraft and Fabric APIs. ECO+ will use a shared economy core and separate version-specific Fabric build configurations when needed.

A version is marked supported only after:
1. Its dependency set resolves.
2. The mod compiles and remaps successfully.
3. The client launches with ECO+ installed.
4. Core screens and calculations pass tests.
5. No known release-blocking compatibility issue remains.

Do not assume that a JAR built for one 1.21.x release works on every other 1.21.x release.
