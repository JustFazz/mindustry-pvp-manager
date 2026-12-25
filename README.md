# Mindustry PvP Match Manager

A Mindustry Java plugin project built through GitHub Actions.

## Target configuration

- Ubuntu headless dedicated server
- Java 17
- Maximum 4 players
- PvP matches; map-defined teams
- Victory: destroy the opposing core
- 30-second intermission
- Random map rotation without repeats until the map pool is exhausted
- Maps are expected in the server's `config/maps/` directory

## Build on GitHub (no local Java/Gradle required)

1. Open the repository's **Actions** tab.
2. Select **Build Mindustry PvP Match Manager**.
3. Run **workflow_dispatch**, or push a commit to `main`.
4. Open the successful workflow run and download the `pvp-match-manager` artifact.
5. The JAR is intended to be installed in the Mindustry server's `config/mods/` directory, then restart the server.

## Current implementation status

This repository scaffold establishes the plugin entry point and automated build pipeline. The full match controller (map discovery, pristine map restoration, team enforcement, core-destruction win detection, player cap, and persistent no-repeat rotation) must be implemented and validated against the exact Mindustry server build before production use.

Do not deploy this scaffold as a completed match manager.
