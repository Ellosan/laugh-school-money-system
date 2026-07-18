package com.laughschool.money.commands;

import com.laughschool.money.MoneyPlugin;
import com.laughschool.money.market.Listing;
import com.laughschool.money.market.Market;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/**
 * /buy &lt;item&gt; &lt;amount|all&gt; — buys items from the market by name,
 * always taking the cheapest listings first. "all" buys as much as you can
 * afford of everything on sale for that item.
 */
public final class BuyCommand implements CommandExecutor, TabCompleter {

    private final MoneyPlugin plugin;

    public BuyCommand(MoneyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can buy items.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 1) {
            player.sendMessage(Component.text("Usage: /buy <item> <amount|all>", NamedTextColor.RED));
            return true;
        }

        Material material = Material.matchMaterial(args[0]);
        if (material == null) {
            player.sendMessage(Component.text("Unknown item '" + args[0] + "'.", NamedTextColor.RED));
            return true;
        }

        List<Listing> listings = plugin.market().listingsOf(material);
        if (listings.isEmpty()) {
            player.sendMessage(Component.text("Nobody is selling " + material.name().toLowerCase().replace('_', ' ')
                    + " right now. Check /market for what's available.", NamedTextColor.RED));
            return true;
        }
        int availableTotal = listings.stream().mapToInt(Listing::quantity).sum();

        boolean buyAll = args.length < 2 || args[1].equalsIgnoreCase("all");
        int wanted;
        if (buyAll) {
            wanted = availableTotal;
        } else {
            try {
                wanted = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                player.sendMessage(Component.text("'" + args[1] + "' is not a valid amount (use a number or \"all\").",
                        NamedTextColor.RED));
                return true;
            }
            if (wanted <= 0) {
                player.sendMessage(Component.text("The amount must be at least 1.", NamedTextColor.RED));
                return true;
            }
            if (wanted > availableTotal) {
                player.sendMessage(Component.text("Only " + availableTotal + " are for sale right now.",
                        NamedTextColor.RED));
                return true;
            }
        }

        int boughtTotal = 0;
        double paidTotal = 0;
        String stoppedReason = null;
        for (Listing listing : listings) {
            if (boughtTotal >= wanted) {
                break;
            }
            double balance = plugin.economy().getBalance(player.getUniqueId());
            int affordable = (int) Math.floor((balance + 1e-9) / listing.priceEach());
            int chunk = Math.min(wanted - boughtTotal, Math.min(listing.quantity(), affordable));
            if (chunk <= 0) {
                stoppedReason = "You ran out of money (balance: " + plugin.formatMoney(balance)
                        + ", next listing costs " + plugin.formatMoney(listing.priceEach()) + " each).";
                break;
            }
            Market.PurchaseResult result = plugin.market().buy(player, listing, chunk);
            if (!result.success()) {
                stoppedReason = result.error();
                break;
            }
            boughtTotal += result.bought();
            paidTotal += result.paid();
        }

        if (boughtTotal > 0) {
            player.sendMessage(Component.text("Bought " + boughtTotal + "x "
                    + material.name().toLowerCase().replace('_', ' ') + " for " + plugin.formatMoney(paidTotal)
                    + ". Balance: " + plugin.formatMoney(plugin.economy().getBalance(player.getUniqueId())),
                    NamedTextColor.GREEN));
        }
        if (stoppedReason != null) {
            player.sendMessage(Component.text(stoppedReason, NamedTextColor.RED));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            return plugin.market().listings().stream()
                    .map(listing -> listing.item().getType().name().toLowerCase())
                    .distinct()
                    .filter(name -> name.startsWith(prefix))
                    .toList();
        }
        if (args.length == 2) {
            return List.of("all", "1", "16", "64");
        }
        return List.of();
    }
}
