package id.fazz.mindustry.pvp;

import arc.util.CommandHandler;
import arc.util.Log;
import mindustry.mod.Plugin;

/**
 * Initial plugin entry point. Match rotation and map-reset implementation
 * will be added against the exact Mindustry server API version used in CI.
 */
public final class PvpMatchManager extends Plugin {

    @Override
    public void init() {
        Log.info("[PvP Match Manager] loaded.");
    }

    @Override
    public void registerServerCommands(CommandHandler handler) {
        handler.register("pvp-status", "Show PvP Match Manager status.", args ->
            Log.info("[PvP Match Manager] Plugin loaded; match controller is initializing.")
        );
    }
}
