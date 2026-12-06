# Create: Chronos Anchor

**ALL ARTWORKS AND ALL CODE ARE MADE BY HAND WITHOUT AI** (I did use chatbots to help me understand the create mod api)

A Create addon for kinetic chunk loading on Minecraft 1.21.1 (NeoForge 21.1.265+).

Designed for servers: loaders need power and player-applied charge, pause when nobody is online, and share configurable slots between owners rather than rewarding more loaders.

Configure the slot limit and wake probes in `config/createchronoschunkloader-common.toml`; durations are in server ticks (20 per second).

To release, set `mod_version` in `gradle.properties` and push a matching tag (for example, `v1.0.0`). GitHub Actions builds, tests, and attaches the jar to a GitHub release.

**Work in progress:** registered loaders are periodically probed to resume after unloading or restart. A probe temporarily ticks the loader's chunk even if it remains paused. Wake-up needs live testing; pressure control and other safeguards are unfinished. Do not use for unattended production servers yet.
