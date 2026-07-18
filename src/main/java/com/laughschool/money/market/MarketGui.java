package com.laughschool.money.market;

import com.laughschool.money.MoneyPlugin;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * The chest GUI shown by /market. Slots 0-44 show listings; the bottom row is
 * navigation. Each open inventory carries a {@link Holder} that maps slots
 * back to listing ids.
 */
public final class MarketGui {

    public static final int PAGE_SIZE = 45;
    public static final int SLOT_PREV = 45;
    public static final int SLOT_INFO = 49;
    public static final int SLOT_NEXT = 53;

    /** Identifies our GUI and remembers which listing sits in which slot. */
    public static final class Holder implements InventoryHolder {
        private final int page;
        private final Map<Integer, Integer> slotToListingId = new HashMap<>();
        private Inventory inventory;

        private Holder(int page) {
            this.page = page;
        }

        public int page() {
            return page;
        }

        public Integer listingIdAt(int slot) {
            return slotToListingId.get(slot);
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private MarketGui() {
    }

    public static void open(MoneyPlugin plugin, Player player, int page) {
        List<Listing> all = plugin.market().listings();
        int totalPages = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.clamp(page, 1, totalPages);

        Holder holder = new Holder(page);
        Inventory inv = Bukkit.createInventory(holder, 54,
                Component.text("Market ", NamedTextColor.DARK_GREEN)
                        .append(Component.text("(page " + page + "/" + totalPages + ")", NamedTextColor.GRAY)));
        holder.inventory = inv;

        int start = (page - 1) * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && start + i < all.size(); i++) {
            Listing listing = all.get(start + i);
            inv.setItem(i, displayItem(plugin, listing, player));
            holder.slotToListingId.put(i, listing.id());
        }

        ItemStack filler = named(Material.GRAY_STAINED_GLASS_PANE, Component.text(" "));
        for (int slot = 45; slot < 54; slot++) {
            inv.setItem(slot, filler);
        }
        if (page > 1) {
            inv.setItem(SLOT_PREV, named(Material.ARROW,
                    Component.text("Previous page", NamedTextColor.YELLOW)));
        }
        if (page < totalPages) {
            inv.setItem(SLOT_NEXT, named(Material.ARROW,
                    Component.text("Next page", NamedTextColor.YELLOW)));
        }
        ItemStack info = named(Material.BOOK, Component.text("Your balance: ", NamedTextColor.AQUA)
                .append(Component.text(plugin.formatMoney(plugin.economy().getBalance(player.getUniqueId())),
                        NamedTextColor.GOLD)));
        setLore(info, List.of(
                line("Click a listing to buy 1.", NamedTextColor.GRAY),
                line("Shift-click to buy the whole listing.", NamedTextColor.GRAY),
                line("Shift-right-click your own listing to cancel it.", NamedTextColor.GRAY)));
        inv.setItem(SLOT_INFO, info);

        player.openInventory(inv);
    }

    private static ItemStack displayItem(MoneyPlugin plugin, Listing listing, Player viewer) {
        ItemStack display = listing.item();
        display.setAmount(Math.clamp(listing.quantity(), 1, display.getMaxStackSize()));

        List<Component> lore = new ArrayList<>();
        var existing = display.lore();
        if (existing != null) {
            lore.addAll(existing);
        }
        lore.add(line("", NamedTextColor.GRAY));
        lore.add(line("Price: " + plugin.formatMoney(listing.priceEach()) + " each", NamedTextColor.GOLD));
        lore.add(line("In stock: " + listing.quantity(), NamedTextColor.AQUA));
        lore.add(line("Seller: " + listing.sellerName(), NamedTextColor.GRAY));
        lore.add(line("", NamedTextColor.GRAY));
        lore.add(line("Click: buy 1", NamedTextColor.GREEN));
        lore.add(line("Shift-click: buy all (" + listing.quantity() + " for "
                + plugin.formatMoney(listing.quantity() * listing.priceEach()) + ")", NamedTextColor.GREEN));
        if (viewer.getUniqueId().equals(listing.seller())) {
            lore.add(line("Shift-right-click: cancel your listing", NamedTextColor.RED));
        }
        setLore(display, lore);
        return display;
    }

    private static Component line(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static ItemStack named(Material material, Component name) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> meta.displayName(name.decoration(TextDecoration.ITALIC, false)));
        return item;
    }

    private static void setLore(ItemStack item, List<Component> lore) {
        item.editMeta(meta -> meta.lore(lore));
    }
}
