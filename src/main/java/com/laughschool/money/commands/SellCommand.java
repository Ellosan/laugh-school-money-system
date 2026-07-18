package com.laughschool.money.commands;

import com.laughschool.money.EconomyManager;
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
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * /sell &lt;price each&gt; [amount] — lists the item you are holding on the
 * market. Amount defaults to the held stack; larger amounts pull matching
 * items from the rest of your inventory.
 */
public final class SellCommand implements CommandExecutor, TabCompleter {

    private static final double MAX_PRICE = 1_000_000_000d;

    private final MoneyPlugin plugin;

    public SellCommand(MoneyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can sell items.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 1) {
            player.sendMessage(Component.text("Hold the item you want to sell, then use /sell <price each> [amount]",
                    NamedTextColor.RED));
            return true;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR || hand.getType().isAir()) {
            player.sendMessage(Component.text("You must hold the item you want to sell.", NamedTextColor.RED));
            return true;
        }

        double price;
        try {
            price = EconomyManager.round(Double.parseDouble(args[0]));
        } catch (NumberFormatException e) {
            player.sendMessage(Component.text("'" + args[0] + "' is not a valid price.", NamedTextColor.RED));
            return true;
        }
        if (!Double.isFinite(price) || price <= 0 || price > MAX_PRICE) {
            player.sendMessage(Component.text("The price must be between 0.01 and "
                    + plugin.formatMoney(MAX_PRICE) + ".", NamedTextColor.RED));
            return true;
        }

        int amount = hand.getAmount();
        if (args.length >= 2) {
            try {
                amount = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                player.sendMessage(Component.text("'" + args[1] + "' is not a valid amount.", NamedTextColor.RED));
                return true;
            }
            if (amount <= 0) {
                player.sendMessage(Component.text("The amount must be at least 1.", NamedTextColor.RED));
                return true;
            }
        }

        int available = countMatching(player.getInventory(), hand);
        if (amount > available) {
            player.sendMessage(Component.text("You only have " + available + "x "
                    + Market.itemName(hand) + " to sell.", NamedTextColor.RED));
            return true;
        }

        ItemStack sold = hand.clone();
        removeMatching(player.getInventory(), sold, amount);
        Listing listing = plugin.market().addListing(player, sold, amount, price);

        player.sendMessage(Component.text("Listed " + amount + "x " + Market.itemName(sold)
                        + " on the market for " + plugin.formatMoney(price) + " each (listing #"
                        + listing.id() + ").", NamedTextColor.GREEN));
        player.sendMessage(Component.text("Money goes straight to you when someone buys it. "
                + "Cancel any time via /market (shift-right-click your listing).", NamedTextColor.GRAY));
        return true;
    }

    private static int countMatching(PlayerInventory inventory, ItemStack sample) {
        int total = 0;
        for (ItemStack item : inventory.getStorageContents()) {
            if (item != null && item.isSimilar(sample)) {
                total += item.getAmount();
            }
        }
        return total;
    }

    private static void removeMatching(PlayerInventory inventory, ItemStack sample, int amount) {
        ItemStack[] contents = inventory.getStorageContents();
        // Take from the held slot first so selling "the stack in hand" feels natural.
        int held = inventory.getHeldItemSlot();
        int[] order = new int[contents.length];
        order[0] = held;
        for (int i = 0, next = 1; i < contents.length; i++) {
            if (i != held) {
                order[next++] = i;
            }
        }
        for (int slot : order) {
            if (amount <= 0) {
                break;
            }
            ItemStack item = contents[slot];
            if (item == null || !item.isSimilar(sample)) {
                continue;
            }
            int take = Math.min(amount, item.getAmount());
            amount -= take;
            if (take >= item.getAmount()) {
                inventory.setItem(slot, null);
            } else {
                item.setAmount(item.getAmount() - take);
                inventory.setItem(slot, item);
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            return List.of("1", "10", "100");
        }
        if (args.length == 2 && sender instanceof Player player) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (!hand.getType().isAir()) {
                return List.of(String.valueOf(hand.getAmount()),
                        String.valueOf(countMatching(player.getInventory(), hand)));
            }
        }
        return List.of();
    }
}
