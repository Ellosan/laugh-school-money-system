package com.laughschool.money;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Simple UUID-keyed balance store persisted to balances.yml. All access is on
 * the main server thread. Deposits work for offline players too, which is how
 * sellers get paid even when they are not online.
 */
public final class EconomyManager {

    private final MoneyPlugin plugin;
    private final Map<UUID, Double> balances = new HashMap<>();
    private final File file;

    public EconomyManager(MoneyPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "balances.yml");
    }

    public double getBalance(UUID player) {
        return balances.computeIfAbsent(player,
                uuid -> plugin.getConfig().getDouble("starting-balance", 100.0));
    }

    public boolean has(UUID player, double amount) {
        return getBalance(player) + 1e-9 >= amount;
    }

    public void deposit(UUID player, double amount) {
        balances.put(player, round(getBalance(player) + amount));
        save();
    }

    /** Returns false (and changes nothing) if the player cannot afford it. */
    public boolean withdraw(UUID player, double amount) {
        if (!has(player, amount)) {
            return false;
        }
        balances.put(player, round(Math.max(0, getBalance(player) - amount)));
        save();
        return true;
    }

    public static double round(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }

    public void load() {
        balances.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : yaml.getKeys(false)) {
            try {
                balances.put(UUID.fromString(key), yaml.getDouble(key));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipping invalid UUID in balances.yml: " + key);
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, Double> entry : balances.entrySet()) {
            yaml.set(entry.getKey().toString(), entry.getValue());
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save balances.yml: " + e.getMessage());
        }
    }
}
