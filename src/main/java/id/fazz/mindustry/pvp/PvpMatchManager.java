package id.fazz.mindustry.pvp;

import arc.util.CommandHandler;
import arc.util.Log;
import arc.util.Time;
import mindustry.Vars;
import mindustry.game.EventType.PlayerJoin;
import mindustry.game.EventType.RulesLoadEvent;
import mindustry.game.EventType.ServerLoadEvent;
import mindustry.game.EventType.Trigger;
import mindustry.game.Gamemode;
import mindustry.game.Team;
import mindustry.gen.Groups;
import mindustry.maps.Map;
import mindustry.mod.Plugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * PvP match lifecycle controller.
 *
 * Maps are loaded from their original .msav file on every match start,
 * so changes made during a previous match are not carried into the next one.
 */
public final class PvpMatchManager extends Plugin {
    private static final int MAX_PLAYERS = 4;
    private static final float INTERMISSION_SECONDS = 30f;

    private final List<Map> remainingMaps = new ArrayList<>();
    private Map currentMap;
    private boolean matchActive;
    private boolean intermission;
    private float updateAccumulator;
    private String lastResult = "No match has finished yet.";

    @Override
    public void init() {
        arc.Events.on(ServerLoadEvent.class, event -> {
            // Give the dedicated server time to finish loading its map and network.
            Time.runTask(60f, () -> {
                if (!matchActive && !intermission) startNextMatch();
            });
        });

        arc.Events.on(PlayerJoin.class, event -> {
            if (Groups.player.size() > MAX_PLAYERS && event.player.con != null) {
                event.player.con.kick("This server is limited to " + MAX_PLAYERS + " players.");
            }
        });

        arc.Events.run(Trigger.update, () -> {
            if (!matchActive || !Vars.state.isGame() || !Vars.state.rules.pvp) return;
            updateAccumulator += Time.delta;
            if (updateAccumulator >= 30f) {
                updateAccumulator = 0f;
                checkVictory();
            }
        });

        Log.info("[PvP Match Manager] loaded. Player cap: @; intermission: @s.",
            MAX_PLAYERS, INTERMISSION_SECONDS);
    }

    @Override
    public void registerServerCommands(CommandHandler handler) {
        handler.register("pvp-status", "Show PvP match status.", args -> {
            String mapName = currentMap == null ? "none" : currentMap.plainName();
            Log.info("[PvP] status=@, map=@, players=@/@, maps-left-in-cycle=@, result=@",
                matchActive ? "running" : (intermission ? "intermission" : "idle"),
                mapName, Groups.player.size(), MAX_PLAYERS, remainingMaps.size(), lastResult);
        });

        handler.register("pvp-start", "Start a PvP match if none is running.", args -> {
            if (matchActive) {
                Log.info("[PvP] A match is already running.");
                return;
            }
            intermission = false;
            startNextMatch();
        });

        handler.register("pvp-next", "End the current match and start the next after 30 seconds.", args -> {
            if (!matchActive) {
                Log.info("[PvP] No active match; starting the next map.");
                intermission = false;
                startNextMatch();
                return;
            }
            finishMatch("Match ended by server command.");
        });
    }

    private void startNextMatch() {
        if (matchActive) return;

        List<Map> pool = new ArrayList<>();
        for (Map map : Vars.maps.customMaps()) {
            if (map != null && map.file != null && map.file.exists()) {
                pool.add(map);
            }
        }

        if (pool.isEmpty()) {
            Log.err("[PvP] No custom map files found in the loaded map pool. Run `maps custom` and `reloadmaps` to verify the server map index.");
            intermission = false;
            return;
        }

        // Refill only after every eligible map has been selected once.
        if (remainingMaps.isEmpty()) {
            remainingMaps.addAll(pool);
            Collections.shuffle(remainingMaps);
            if (remainingMaps.size() > 1 && currentMap != null
                && remainingMaps.get(remainingMaps.size() - 1).file.equals(currentMap.file)) {
                Collections.swap(remainingMaps, 0, remainingMaps.size() - 1);
            }
        } else {
            // Remove maps deleted since the previous cycle was created.
            remainingMaps.removeIf(map -> !pool.contains(map));
            for (Map map : pool) {
                if (!remainingMaps.contains(map) && (currentMap == null || !map.file.equals(currentMap.file))) {
                    // Do not add maps already played in the current cycle.
                }
            }
            if (remainingMaps.isEmpty()) {
                remainingMaps.addAll(pool);
                Collections.shuffle(remainingMaps);
                if (remainingMaps.size() > 1 && currentMap != null
                    && remainingMaps.get(remainingMaps.size() - 1).file.equals(currentMap.file)) {
                    Collections.swap(remainingMaps, 0, remainingMaps.size() - 1);
                }
            }
        }

        Map selected = remainingMaps.remove(0);
        try {
            Log.info("[PvP] Loading map '@'...", selected.plainName());
            Vars.logic.reset();
            Vars.world.loadMap(selected, selected.applyRules(Gamemode.pvp));
            Vars.state.rules = selected.applyRules(Gamemode.pvp);
            Vars.state.rules.pvp = true;
            Vars.state.rules.attackMode = true;
            arc.Events.fire(new RulesLoadEvent(Vars.state.rules));
            Vars.logic.play();
            // Loading a world and starting logic does not open the multiplayer socket.
            // Match the dedicated server `host <map> pvp` lifecycle.
            Vars.netServer.openServer();

            currentMap = selected;
            matchActive = true;
            intermission = false;
            updateAccumulator = 0f;
            Log.info("[PvP] Match started on '@'.", selected.plainName());
        } catch (Throwable error) {
            matchActive = false;
            Log.err("[PvP] Failed to load map '@'.", selected.plainName());
            Log.err(error);
        }
    }

    private void checkVictory() {
        if (Vars.state.teams == null || Vars.state.teams.active.size < 2) return;

        Team winner = null;
        int livingTeams = 0;

        for (var data : Vars.state.teams.active) {
            if (data.team == Team.derelict || data.team == Team.neoplastic) continue;
            if (data.hasCore()) {
                livingTeams++;
                winner = data.team;
            }
        }

        if (livingTeams == 1 && winner != null) {
            finishMatch("Team " + winner.name + " wins: all enemy cores destroyed.");
        } else if (livingTeams == 0) {
            finishMatch("Draw: no team has a surviving core.");
        }
    }

    private void finishMatch(String result) {
        if (!matchActive) return;
        matchActive = false;
        intermission = true;
        lastResult = result;
        Groups.player.each(player -> player.sendMessage("[accent][PvP][] " + result));
        Log.info("[PvP] @", result);

        Time.runTask(INTERMISSION_SECONDS * 60f, () -> {
            if (intermission && !matchActive) {
                intermission = false;
                startNextMatch();
            }
        });
    }
}
