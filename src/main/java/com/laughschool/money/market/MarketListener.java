package com.laughschool.money.market;

import com.laughschool.money.MoneyPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Handles clicks inside the /market GUI. */
public final class MarketListener implements Listener {

    private final MoneyPlugin plugin;

    public MarketListener(MoneyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof MarketGui.Holder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MarketGui.Holder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() != event.getInventory()) {
            return; // click in the player's own inventory
        }

        int slot = event.getSlot();
        if (slot == MarketGui.SLOT_PREV) {
            MarketGui.open(plugin, player, holder.page() - 1);
            return;
        }
        if (slot == MarketGui.SLOT_NEXT) {
            MarketGui.open(plugin, player, holder.page() + 1);
            return;
        }

        Integer listingId = holder.listingIdAt(slot);
        if (listingId == null) {
            return;
        }
        Listing listing = plugin.market().getListing(listingId);
        if (listing == null) {
            player.sendMessage(Component.text("That listing was just sold out.", NamedTextColor.RED));
            MarketGui.open(plugin, player, holder.page());
            return;
        }

        if (event.getClick().isShiftClick() && event.getClick().isRightClick()
                && player.getUniqueId().equals(listing.seller())) {
            plugin.market().cancelListing(player, listing);
            player.sendMessage(Component.text("Listing cancelled — your items are back in your inventory.",
                    NamedTextColor.YELLOW));
            MarketGui.open(plugin, player, holder.page());
            return;
        }

        int amount = 1;
        if (event.getClick().isShiftClick()) {
            // Buy the whole listing, or as much of it as the player can afford.
            double balance = plugin.economy().getBalance(player.getUniqueId());
            int affordable = (int) Math.floor((balance + 1e-9) / listing.priceEach());
            amount = Math.max(1, Math.min(listing.quantity(), affordable));
        }
        Market.PurchaseResult result = plugin.market().buy(player, listing, amount);
        if (result.success()) {
            player.sendMessage(Component.text("Bought " + result.bought() + "x " + Market.itemName(listing.item())
                            + " for " + plugin.formatMoney(result.paid()) + ".", NamedTextColor.GREEN));
        } else {
            player.sendMessage(Component.text(result.error(), NamedTextColor.RED));
        }
        MarketGui.open(plugin, player, holder.page());
    }
}
