package com.laughschool.money.commands;

import com.laughschool.money.EconomyManager;
import com.laughschool.money.MoneyPlugin;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/** /pay &lt;player&gt; &lt;amount&gt; — sends money to another player. */
public final class PayCommand implements CommandExecutor, TabCompleter {

    private final MoneyPlugin plugin;

    public PayCommand(MoneyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can pay other players.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            player.sendMessage(Component.text("Usage: /pay <player> <amount>", NamedTextColor.RED));
            return true;
        }

        OfflinePlayer target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(args[0]);
            if (cached != null && cached.hasPlayedBefore()) {
                target = cached;
            }
        }
        if (target == null) {
            player.sendMessage(Component.text("Player '" + args[0] + "' was not found.", NamedTextColor.RED));
            return true;
        }
        UUID targetId = target.getUniqueId();
        if (targetId.equals(player.getUniqueId())) {
            player.sendMessage(Component.text("You cannot pay yourself.", NamedTextColor.RED));
            return true;
        }

        double amount;
        try {
            amount = EconomyManager.round(Double.parseDouble(args[1]));
        } catch (NumberFormatException e) {
            player.sendMessage(Component.text("'" + args[1] + "' is not a valid amount.", NamedTextColor.RED));
            return true;
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            player.sendMessage(Component.text("The amount must be greater than 0.", NamedTextColor.RED));
            return true;
        }

        EconomyManager economy = plugin.economy();
        if (!economy.withdraw(player.getUniqueId(), amount)) {
            player.sendMessage(Component.text("You only have "
                    + plugin.formatMoney(economy.getBalance(player.getUniqueId())) + ".", NamedTextColor.RED));
            return true;
        }
        economy.deposit(targetId, amount);

        String targetName = target.getName() != null ? target.getName() : args[0];
        player.sendMessage(Component.text("Paid " + plugin.formatMoney(amount) + " to " + targetName
                + ". Your balance: " + plugin.formatMoney(economy.getBalance(player.getUniqueId())),
                NamedTextColor.GREEN));
        if (target instanceof Player online) {
            online.sendMessage(Component.text(player.getName() + " paid you " + plugin.formatMoney(amount)
                    + "! Your balance: " + plugin.formatMoney(economy.getBalance(targetId)),
                    NamedTextColor.GREEN));
        }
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
        if (args.length == 2) {
            return List.of("10", "100");
        }
        return List.of();
    }
}
