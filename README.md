# Mindustry PvP Match Manager

A Java 17 Mindustry server plugin project. The JAR is built by GitHub Actions; no local Java or Gradle installation is required.

## Target setup

- Mindustry v160.x dedicated server on Ubuntu
- Java 17
- Maximum 4 connected players
- PvP rules with teams defined by the selected map
- Victory detection: one team remains with a live core
- 30-second intermission after a win or manual match end
- Random custom-map rotation; a map is not repeated within a rotation cycle
- Maps stored in the server's `config/maps/` directory

## Build on GitHub

1. Open the repository's **Actions** tab.
2. Select **Build Mindustry PvP Match Manager**.
3. Wait for the workflow to finish successfully.
4. Open the run and download the `pvp-match-manager` artifact.
5. Extract `pvp-match-manager.jar`.

## Install on Ubuntu VPS

Stop the Mindustry server, then copy the JAR into its mods directory:

```bash
mkdir -p config/mods
cp pvp-match-manager.jar config/mods/
```

Restart the server. Confirm the log contains `[PvP Match Manager] loaded`.

## Server commands

Run these from the Mindustry server console:

- `pvp-status` — current match, map, player count and remaining maps in the cycle.
- `pvp-start` — start a match if one is not running.
- `pvp-next` — end the current match and start the next after 30 seconds.

## Map requirements

Put custom `.msav` maps in `config/maps/`. Each map must be valid for Mindustry's PvP mode (at least two teams). Map-specific team/rule data is retained by applying the PvP preset to the map's own rules.

Each new match loads the selected map again from its original map file, rather than continuing the modified world from the previous match.

## Implementation notes / limitations

- The no-repeat rotation bag currently lives in memory. Restarting the server starts a fresh rotation cycle.
- Newly added maps are picked up when the next rotation cycle begins; deleted maps are removed from the current pending pool.
- The player limit is enforced when a player finishes joining; excess connections are kicked.
- A green GitHub Actions build confirms compilation against the configured Mindustry v160.9 API. A live dedicated-server test with the actual maps is still required before production use.
