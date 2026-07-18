package com.laughschool.money.commands;

import com.laughschool.money.MoneyPlugin;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/** /balance [player] — shows a balance. */
public final class BalanceCommand implements CommandExecutor, TabCompleter {

    private final MoneyPlugin plugin;

    public BalanceCommand(MoneyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length >= 1) {
            OfflinePlayer target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                target = Bukkit.getOfflinePlayerIfCached(args[0]);
            }
            if (target == null || (!target.isOnline() && !target.hasPlayedBefore())) {
                sender.sendMessage(Component.text("Player '" + args[0] + "' was not found.", NamedTextColor.RED));
                return true;
            }
            String name = target.getName() != null ? target.getName() : args[0];
            sender.sendMessage(Component.text(name + "'s balance: "
                    + plugin.formatMoney(plugin.economy().getBalance(target.getUniqueId())), NamedTextColor.GOLD));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Usage: /balance <player>", NamedTextColor.RED));
            return true;
        }
        player.sendMessage(Component.text("Your balance: "
                + plugin.formatMoney(plugin.economy().getBalance(player.getUniqueId())), NamedTextColor.GOLD));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}
