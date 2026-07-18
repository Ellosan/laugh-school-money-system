package com.laughschool.money.commands;

import com.laughschool.money.MoneyPlugin;
import com.laughschool.money.market.MarketGui;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/** /market [page] — opens the public market GUI. */
public final class MarketCommand implements CommandExecutor, TabCompleter {

    private final MoneyPlugin plugin;

    public MarketCommand(MoneyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can open the market.", NamedTextColor.RED));
            return true;
        }
        int page = 1;
        if (args.length >= 1) {
            try {
                page = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                player.sendMessage(Component.text("'" + args[0] + "' is not a valid page number.",
                        NamedTextColor.RED));
                return true;
            }
        }
        if (plugin.market().listings().isEmpty()) {
            player.sendMessage(Component.text("The market is empty. Hold an item and use "
                    + "/sell <price each> [amount] to list something!", NamedTextColor.YELLOW));
            return true;
        }
        MarketGui.open(plugin, player, page);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        return List.of();
    }
}
