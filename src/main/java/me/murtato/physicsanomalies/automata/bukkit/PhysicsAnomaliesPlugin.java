package me.murtato.physicsanomalies.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

public class PhysicsAnomaliesPlugin extends JavaPlugin {

    private AutomatonManager automatonManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        automatonManager = new AutomatonManager(this);

        // Restore automaton if saved
        if (getConfig().contains("automaton.world")) {
            World world = Bukkit.getWorld(getConfig().getString("automaton.world"));
            if (world != null) {
                int x = getConfig().getInt("automaton.x");
                int y = getConfig().getInt("automaton.y");
                int z = getConfig().getInt("automaton.z");

                Location origin = new Location(world, x, y, z);
                automatonManager.spawnAutomaton(origin);

                getLogger().info("Automaton restored at " + origin);
            }
        }

        getCommand("automata").setExecutor(new AutomataCommand(automatonManager));
    }

    @Override
    public void onDisable() {
        getLogger().info("PhysicsAnomalies shutting down.");
    }
}
