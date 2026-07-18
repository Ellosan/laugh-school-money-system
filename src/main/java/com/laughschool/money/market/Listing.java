package com.laughschool.money.market;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;

/**
 * One market listing: {@code quantity} copies of {@code item} (always stored
 * with stack size 1) sold by {@code seller} for {@code priceEach} per item.
 */
public final class Listing {

    private final int id;
    private final UUID seller;
    private final String sellerName;
    private final ItemStack item;
    private int quantity;
    private final double priceEach;

    public Listing(int id, UUID seller, String sellerName, ItemStack item, int quantity, double priceEach) {
        this.id = id;
        this.seller = seller;
        this.sellerName = sellerName;
        this.item = item.clone();
        this.item.setAmount(1);
        this.quantity = quantity;
        this.priceEach = priceEach;
    }

    public int id() {
        return id;
    }

    public UUID seller() {
        return seller;
    }

    public String sellerName() {
        return sellerName;
    }

    /** A copy of the sold item with stack size 1. */
    public ItemStack item() {
        return item.clone();
    }

    public int quantity() {
        return quantity;
    }

    public void reduceQuantity(int bought) {
        this.quantity -= bought;
    }

    public double priceEach() {
        return priceEach;
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("seller", seller.toString());
        map.put("seller-name", sellerName);
        map.put("item", item);
        map.put("quantity", quantity);
        map.put("price-each", priceEach);
        return map;
    }
}
