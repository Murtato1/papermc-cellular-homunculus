package me.murtato.physicsanomalies.bukkit;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class AutomataCommand implements CommandExecutor {

    private final AutomatonManager manager;

    public AutomataCommand(AutomatonManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be run by a player.");
            return true;
        }

        // Default behavior: /automata
        if (args.length == 0) {
            sender.sendMessage(ChatColor.YELLOW + "Usage:");
            sender.sendMessage(ChatColor.GRAY + "/automata spawn");
            sender.sendMessage(ChatColor.GRAY + "/automata restart");
            sender.sendMessage(ChatColor.GRAY + "/automata stop");
            return true;
        }

        switch (args[0].toLowerCase()) {

            case "spawn" -> {
                manager.spawnAutomaton(player.getLocation());
                player.sendMessage(ChatColor.GREEN + "Automaton spawned at your location.");
            }

            case "restart" -> {
                manager.restartAutomaton(player);
            }

            case "stop" -> {
                manager.stopAutomaton();
                player.sendMessage(ChatColor.RED + "Automaton stopped.");
            }

            default -> {
                player.sendMessage(ChatColor.RED + "Unknown subcommand.");
                player.sendMessage(ChatColor.GRAY + "Use: /automata spawn | restart | stop");
            }
        }

        return true;
    }
}
