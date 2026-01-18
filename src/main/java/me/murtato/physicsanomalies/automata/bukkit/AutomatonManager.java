package me.murtato.physicsanomalies.bukkit;

import me.murtato.physicsanomalies.automata.core.Automaton;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.command.CommandSender;
import org.bukkit.ChatColor;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.util.Vector;
// Bukkit / Paper inventory & items
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Inventory;
import org.bukkit.block.Chest;

// Java collections / utils
import java.util.List;
import java.util.HashMap;
import java.util.concurrent.ThreadLocalRandom;



public class AutomatonManager {

    private final Plugin plugin;
    private Automaton automaton;
    private Location origin;
    private int tickCount = 0;
    private boolean boundaryDetected = false;
    // =========================
    // REWARDS CONFIG
    // =========================
    private static final int REWARD_INTERVAL = 2000;
    private static final int CHEST_OFFSET_Y = -1; // chest under origin




    public AutomatonManager(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Spawns a new 16x16x16 automaton with its origin at the given location.
     * The origin is the lower NW corner of the cube.
     */
    public void spawnAutomaton(Location location) {
        this.origin = location.getBlock().getLocation();
        this.automaton = new Automaton();
        this.tickCount = 0;
        this.boundaryDetected = false;
    
        buildRandomGlassCube();
    
        new BukkitRunnable() {
            @Override
            public void run() {
                tick();
            }
        }.runTaskTimer(plugin, 0L, 5L);
        plugin.getConfig().set("automaton.world", origin.getWorld().getName());
        plugin.getConfig().set("automaton.x", origin.getBlockX());
        plugin.getConfig().set("automaton.y", origin.getBlockY());
        plugin.getConfig().set("automaton.z", origin.getBlockZ());
        plugin.saveConfig();
        

    }

    private int[] inwardNeighbor(int x, int y, int z) {
        if (x == 0)  return new int[]{1, y, z};
        if (x == 15) return new int[]{14, y, z};
        if (y == 0)  return new int[]{x, 1, z};
        if (y == 15) return new int[]{x, 14, z};
        if (z == 0)  return new int[]{x, y, 1};
        if (z == 15) return new int[]{x, y, 14};
        return null;
    }
    

    // =========================
    // VISUALIZATION HELPERS
    // =========================
    private void spawnExcitationParticle(World world, Location loc, int E) {
        if (E <= 0) return;
    
        // --- normalize ---
        float En = Math.min(1.0f, E / 12.0f);
    
        // --- nonlinear visual scaling ---
        float gamma = 2.2f; // 🔥 exaggerates differences
        float scale = (float)Math.pow(En, gamma);
    
        float size = 0.15f + scale * 2.5f;   // 🔥 HUGE range
    
        // --- color also nonlinear ---
        Color cold = Color.fromRGB(40, 40, 255);
        Color hot  = Color.fromRGB(255, 60, 60);
    
        Color c = Color.fromRGB(
            (int)(cold.getRed()   + scale * (hot.getRed()   - cold.getRed())),
            (int)(cold.getGreen() + scale * (hot.getGreen() - cold.getGreen())),
            (int)(cold.getBlue()  + scale * (hot.getBlue()  - cold.getBlue()))
        );
    
        Particle.DustTransition dust =
            new Particle.DustTransition(cold, c, size);
    
        world.spawnParticle(
            Particle.DUST_COLOR_TRANSITION,
            loc.clone().add(0.5, 0.5, 0.5),
            1 + (int)(scale * 4),   // count also scales
            0.15, 0.15, 0.15,
            0,
            dust
        );
    }
    
    

    private void spawnFlowParticle(
        World world,
        Location from,
        Location to,
        int strength
) {
    float s = Math.min(1.0f, strength / 6.0f);
    float scale = (float)Math.pow(s, 1.3f);

    Vector dir = to.toVector().subtract(from.toVector());
    if (dir.lengthSquared() < 1e-6) return;
    dir.normalize();

    // REQUIRED for BLOCK_MARKER
    BlockData data = Material.WHITE_CONCRETE.createBlockData();

    world.spawnParticle(
        Particle.BLOCK_MARKER,
        from.clone().add(0.5, 0.5, 0.5),
        1 + (int)(scale * 6),
        dir.getX() * (0.1 + scale * 0.5),
        dir.getY() * (0.1 + scale * 0.5),
        dir.getZ() * (0.1 + scale * 0.5),
        0.0,
        data
    );
}


    
    
    

    private void spawnDecayParticles(World world, Location loc, int decay) {
        if (decay <= 1) return;
    
        float s = Math.min(1.0f, decay / 6.0f);
        float scale = (float)Math.pow(s, 1.6);
    
        world.spawnParticle(
            Particle.SPORE_BLOSSOM_AIR,
            loc.clone().add(0.5, 0.5, 0.5),
            1 + (int)(scale * 6),
            0.1 + scale * 0.6,
            0.1 + scale * 0.6,
            0.1 + scale * 0.6,
            0.01
        );
    }

    private ItemStack randomFrom(List<ItemStack> pool) {
        int i = ThreadLocalRandom.current().nextInt(pool.size());
        return pool.get(i).clone();
    }
    

    private void spawnPersistenceMarker(World world, Location loc, int A) {
        if (A < 10) return;

        world.spawnParticle(
            Particle.END_ROD,
            loc.clone().add(0.5, 0.5, 0.5),
            1,
            0, 0, 0,
            0
        );
    }

    public void restartAutomaton(CommandSender sender) {
        if (origin == null) {
            sender.sendMessage(ChatColor.RED + "No automaton to restart.");
            return;
        }
    
        stopAutomaton();
        spawnAutomaton(origin);
    
        sender.sendMessage(ChatColor.GREEN + "Automaton restarted.");
    }

    public void stopAutomaton() {
        automaton = null;
        tickCount = 0;
        boundaryDetected = false;
    }
    
    

    

    /** One simulation tick */
    private void tick() {
        if (automaton == null || origin == null) return;
    
        World world = origin.getWorld();
        if (world == null) return;
    
        // visualize BEFORE update
        visualizeAutomaton(world);
    
        readBoundary();
        automaton.step();
    
        // visualize AFTER update
        visualizeAutomaton(world);
    
        tickCount++;
    
        if (tickCount % 20 == 0) {
            logSummary();
        }

        if (tickCount % REWARD_INTERVAL == 0) {
            generateReward();
        }
    }
    

    private void visualizeAutomaton(World world) {
        for (int x = 1; x < 15; x++) {
            for (int y = 1; y < 15; y++) {
                for (int z = 1; z < 15; z++) {
    
                    Location cellLoc = origin.clone().add(x, y, z);
                    var cell = automaton.cell(x, y, z);
    
                    // Core excitation field
                    spawnExcitationParticle(world, cellLoc, cell.E());
    
                    // Persistence / memory
                    spawnPersistenceMarker(world, cellLoc, cell.A());
    
                    // Neighbor flow (causality)
                    if (cell.E() > 0) {
                        spawnNeighborFlows(world, x, y, z, cellLoc);
                    }
    
                    // Nonlinear decay hint (approximate)
                    int decay = 1 + cell.E() / 6;
                    spawnDecayParticles(world, cellLoc, decay);

                    world.spawnParticle(
                        Particle.TOTEM_OF_UNDYING,
                        origin.clone().add(8, 8, 8),
                        1,
                        0, 0, 0,
                        0
                    );
                    
                }
            }
        }
    }

    private void spawnNeighborFlows(World world, int x, int y, int z, Location cellLoc) {
        int[][] dirs = {
            { 1, 0, 0 }, { -1, 0, 0 },
            { 0, 1, 0 }, { 0, -1, 0 },
            { 0, 0, 1 }, { 0, 0, -1 }
        };
    
        for (int[] d : dirs) {
            int nx = x + d[0];
            int ny = y + d[1];
            int nz = z + d[2];
    
            if (nx < 1 || nx > 14 || ny < 1 || ny > 14 || nz < 1 || nz > 14)
                continue;
    
            int dE = automaton.cell(nx, ny, nz).E() - automaton.cell(x, y, z).E();
                if (dE > 0) {
                    Location neighborLoc = origin.clone().add(nx, ny, nz);
                    spawnFlowParticle(world, neighborLoc, cellLoc, dE);
                }

        }
    }

    private void generateReward() {
        int total = automaton.totalActivity();
        int active = automaton.activeCellCount();
        int flux  = automaton.activityFlux();
    
        // --- composite score (tuneable) ---
        double score =
                0.6 * total +
                1.2 * active +
                0.8 * flux;
    
        plugin.getLogger().info(
            String.format(
                "[Automaton] Reward check: total=%d active=%d flux=%d score=%.1f",
                total, active, flux, score
            )
        );
    
        ItemStack reward = chooseReward(score);
        if (reward == null) return;
    
        depositReward(reward);
    }
    
    
    
    

    private void logSummary() {
        int total = automaton.totalActivity();
        int active = automaton.activeCellCount();
        int flux = automaton.activityFlux();
    
        plugin.getLogger().info(
            String.format(
                "[Automaton] tick=%d total=%d active=%d flux=%d",
                tickCount, total, active, flux
            )
        );
    }

    private ItemStack chooseReward(double score) {

        if (score < 200) {
            return null; // no reward
        }
    
        // -------------------------
        // Tier 1 — weak / unstable
        // -------------------------
        if (score < 500) {
            return randomFrom(List.of(
                new ItemStack(Material.REDSTONE, 4),
                new ItemStack(Material.GLOWSTONE_DUST, 3),
                new ItemStack(Material.QUARTZ, 3),
                new ItemStack(Material.GUNPOWDER, 2),
                new ItemStack(Material.STRING, 4)
            ));
        }
    
        // -------------------------
        // Tier 2 — sustained activity
        // -------------------------
        if (score < 1000) {
            return randomFrom(List.of(
                new ItemStack(Material.AMETHYST_SHARD, 2),
                new ItemStack(Material.ENDER_PEARL, 1),
                new ItemStack(Material.BLAZE_POWDER, 2),
                new ItemStack(Material.PHANTOM_MEMBRANE, 1),
                new ItemStack(Material.GLOWSTONE_DUST, 6),
                new ItemStack(Material.QUARTZ, 6)
            ));
        }
    
        // -------------------------
        // Tier 3 — structured dynamics
        // -------------------------
        if (score < 2000) {
            return randomFrom(List.of(
                new ItemStack(Material.ENDER_PEARL, 2),
                new ItemStack(Material.BLAZE_ROD, 1),
                new ItemStack(Material.AMETHYST_SHARD, 6),
                new ItemStack(Material.ECHO_SHARD, 1),
                new ItemStack(Material.NAUTILUS_SHELL, 1)
            ));
        }
    
        // -------------------------
        // Tier 4 — high flux / chaos
        // -------------------------
        if (score < 4000) {
            return randomFrom(List.of(
                new ItemStack(Material.BLAZE_ROD, 2),
                new ItemStack(Material.ENDER_PEARL, 4),
                new ItemStack(Material.NETHERITE_SCRAP, 1),
                new ItemStack(Material.ECHO_SHARD, 2),
                new ItemStack(Material.SHULKER_SHELL, 1)
            ));
        }
    
        // -------------------------
        // Tier 5 — extreme resonance
        // -------------------------
        return randomFrom(List.of(
            new ItemStack(Material.NETHER_STAR, 1),
            new ItemStack(Material.DRAGON_BREATH, 4),
            new ItemStack(Material.END_CRYSTAL, 1),
            new ItemStack(Material.TOTEM_OF_UNDYING, 1),
            new ItemStack(Material.NETHERITE_INGOT, 1)
        ));
    }
    
    

    private void depositReward(ItemStack item) {
        Location chestLoc = origin.clone().add(0, CHEST_OFFSET_Y, 0);
        Block block = chestLoc.getBlock();
    
        if (!(block.getState() instanceof Chest chest)) {
            plugin.getLogger().warning(
                "[Automaton] No chest found for reward at " + chestLoc
            );
            return;
        }
    
        Inventory inv = chest.getBlockInventory();
        HashMap<Integer, ItemStack> leftover = inv.addItem(item);
    
        if (!leftover.isEmpty()) {
            plugin.getLogger().warning(
                "[Automaton] Chest full, reward lost: " + item.getType()
            );
        } else {
            plugin.getLogger().info(
                "[Automaton] Reward deposited: " +
                item.getAmount() + "x " + item.getType()
            );
    
            // optional feedback
            chestLoc.getWorld().playSound(
                chestLoc,
                Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                1.0f,
                1.2f
            );
        }
    }
    
    
    

    private void readBoundary() {
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
    
                    if (!isBoundary(x, y, z)) continue;
    
                    Block block = origin.clone().add(x, y, z).getBlock();
                    Material type = block.getType();
                    if (!type.name().endsWith("_STAINED_GLASS")) continue;
    
                    int[] in = inwardNeighbor(x, y, z);
                    if (in == null) continue;
    
                    applyGlassOperator(
                        type,
                        in[0], in[1], in[2],
                        x, y, z
                    );
                }
            }
        }
    }

    private void applyGlassOperator(
            Material glass,
            int ix, int iy, int iz,
            int bx, int by, int bz
    ) {
        var cell = automaton.cell(ix, iy, iz);

        int E = cell.E();
        int A = cell.A();
        int P = cell.P();

        switch (glass) {

            // WHITE — constant energy pump (baseline)
            case WHITE_STAINED_GLASS -> {
                automaton.inject(ix, iy, iz, 2);
            }

            // RED — instability amplifier (chaos driver)
            case RED_STAINED_GLASS -> {
                if (E > 0) automaton.inject(ix, iy, iz, E);
            }

            // BLUE — damping mirror (cooling boundary)
            case BLUE_STAINED_GLASS -> {
                automaton.inject(ix, iy, iz, -Math.max(1, E / 2));
            }

            // GREEN — memory feedback (slow structures)
            case GREEN_STAINED_GLASS -> {
                automaton.inject(ix, iy, iz, A / 3);
            }

            // PURPLE — phase inverter (wave reflection)
            case PURPLE_STAINED_GLASS -> {
                automaton.inject(ix, iy, iz, -E);
            }

            // CYAN — oscillator (time-dependent forcing)
            case CYAN_STAINED_GLASS -> {
                int osc = (int)(3 * Math.sin(tickCount * 0.2));
                automaton.inject(ix, iy, iz, osc);
            }

            // YELLOW — threshold trigger (bursts)
            case YELLOW_STAINED_GLASS -> {
                if (E < 2) automaton.inject(ix, iy, iz, 5);
            }

            // BLACK — absorber (kills structure)
            case BLACK_STAINED_GLASS -> {
                automaton.inject(ix, iy, iz, -10);
            }

            // ORANGE — stochastic noise
            case ORANGE_STAINED_GLASS -> {
                automaton.inject(ix, iy, iz, (int)(Math.random() * 4 - 2));
            }

            // DEFAULT — weak bias
            default -> {
                automaton.inject(ix, iy, iz, 1);
            }
        }
    }

    

    private void buildRandomGlassCube() {
        World world = origin.getWorld();
        if (world == null) return;
    
        Material[] glassTypes = {
            Material.WHITE_STAINED_GLASS,
            Material.ORANGE_STAINED_GLASS,
            Material.MAGENTA_STAINED_GLASS,
            Material.LIGHT_BLUE_STAINED_GLASS,
            Material.YELLOW_STAINED_GLASS,
            Material.LIME_STAINED_GLASS,
            Material.PINK_STAINED_GLASS,
            Material.GRAY_STAINED_GLASS,
            Material.LIGHT_GRAY_STAINED_GLASS,
            Material.CYAN_STAINED_GLASS,
            Material.PURPLE_STAINED_GLASS,
            Material.BLUE_STAINED_GLASS,
            Material.BROWN_STAINED_GLASS,
            Material.GREEN_STAINED_GLASS,
            Material.RED_STAINED_GLASS,
            Material.BLACK_STAINED_GLASS
        };
    
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
    
                    boolean boundary =
                        x == 0 || x == 15 ||
                        y == 0 || y == 15 ||
                        z == 0 || z == 15;
    
                    Location loc = origin.clone().add(x, y, z);
    
                    if (boundary) {
                        Material glass = glassTypes[(int)(Math.random() * glassTypes.length)];
                        loc.getBlock().setType(glass, false);
                    } else {
                        loc.getBlock().setType(Material.AIR, false);
                    }
                }
            }
        }
    }
    

    


    private boolean isBoundary(int x, int y, int z) {
        return x == 0 || x == 15
            || y == 0 || y == 15
            || z == 0 || z == 15;
    }
}
