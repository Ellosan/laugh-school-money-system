package com.laughschool.money.market;

import com.laughschool.money.EconomyManager;
import com.laughschool.money.MoneyPlugin;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The public market: every listing from every player, persisted to market.yml.
 */
public final class Market {

    /** Outcome of a purchase attempt. */
    public record PurchaseResult(boolean success, int bought, double paid, String error) {
        static PurchaseResult fail(String error) {
            return new PurchaseResult(false, 0, 0, error);
        }
    }

    private final MoneyPlugin plugin;
    private final Map<Integer, Listing> listings = new LinkedHashMap<>();
    private final File file;
    private int nextId = 1;

    public Market(MoneyPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "market.yml");
    }

    public List<Listing> listings() {
        return new ArrayList<>(listings.values());
    }

    public Listing getListing(int id) {
        return listings.get(id);
    }

    /** Listings of the given material, cheapest first. */
    public List<Listing> listingsOf(Material material) {
        return listings.values().stream()
                .filter(l -> l.item().getType() == material)
                .sorted(Comparator.comparingDouble(Listing::priceEach))
                .toList();
    }

    public Listing addListing(Player seller, ItemStack item, int quantity, double priceEach) {
        Listing listing = new Listing(nextId++, seller.getUniqueId(), seller.getName(), item, quantity, priceEach);
        listings.put(listing.id(), listing);
        save();
        return listing;
    }

    /**
     * Buys up to {@code amount} items from a listing. Takes the buyer's money,
     * pays the seller (online or not), and hands the items to the buyer
     * (overflow drops at their feet).
     */
    public PurchaseResult buy(Player buyer, Listing listing, int amount) {
        if (listings.get(listing.id()) == null || listing.quantity() <= 0) {
            return PurchaseResult.fail("That listing is no longer available.");
        }
        int toBuy = Math.min(amount, listing.quantity());
        double cost = EconomyManager.round(toBuy * listing.priceEach());
        EconomyManager economy = plugin.economy();
        if (!economy.withdraw(buyer.getUniqueId(), cost)) {
            return PurchaseResult.fail("You need " + plugin.formatMoney(cost) + " but only have "
                    + plugin.formatMoney(economy.getBalance(buyer.getUniqueId())) + ".");
        }
        economy.deposit(listing.seller(), cost);

        giveItems(buyer, listing.item(), toBuy);

        listing.reduceQuantity(toBuy);
        if (listing.quantity() <= 0) {
            listings.remove(listing.id());
        }
        save();

        Player seller = Bukkit.getPlayer(listing.seller());
        if (seller != null && !seller.getUniqueId().equals(buyer.getUniqueId())) {
            seller.sendMessage(Component.text(buyer.getName() + " bought " + toBuy + "x "
                            + itemName(listing.item()) + " from you for " + plugin.formatMoney(cost) + "!",
                    NamedTextColor.GREEN));
        }
        return new PurchaseResult(true, toBuy, cost, null);
    }

    /** Removes a listing and returns its items to the owner. */
    public void cancelListing(Player owner, Listing listing) {
        listings.remove(listing.id());
        save();
        giveItems(owner, listing.item(), listing.quantity());
    }

    private void giveItems(Player player, ItemStack item, int amount) {
        List<ItemStack> stacks = new ArrayList<>();
        int max = Math.max(1, item.getMaxStackSize());
        while (amount > 0) {
            ItemStack stack = item.clone();
            stack.setAmount(Math.min(max, amount));
            stacks.add(stack);
            amount -= stack.getAmount();
        }
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(stacks.toArray(ItemStack[]::new));
        for (ItemStack drop : overflow.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }
    }

    public static String itemName(ItemStack item) {
        return item.getType().name().toLowerCase().replace('_', ' ');
    }

    public void load() {
        listings.clear();
        nextId = 1;
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        nextId = yaml.getInt("next-id", 1);
        ConfigurationSection section = yaml.getConfigurationSection("listings");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            try {
                int id = Integer.parseInt(key);
                ConfigurationSection entry = section.getConfigurationSection(key);
                ItemStack item = entry.getItemStack("item");
                if (item == null) {
                    throw new IllegalArgumentException("missing item");
                }
                Listing listing = new Listing(id,
                        UUID.fromString(entry.getString("seller", "")),
                        entry.getString("seller-name", "unknown"),
                        item,
                        entry.getInt("quantity"),
                        entry.getDouble("price-each"));
                if (listing.quantity() > 0) {
                    listings.put(id, listing);
                    nextId = Math.max(nextId, id + 1);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("Skipping corrupt market listing '" + key + "': " + e.getMessage());
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("next-id", nextId);
        for (Listing listing : listings.values()) {
            String path = "listings." + listing.id();
            for (Map.Entry<String, Object> entry : listing.serialize().entrySet()) {
                yaml.set(path + "." + entry.getKey(), entry.getValue());
            }
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save market.yml: " + e.getMessage());
        }
    }
}
