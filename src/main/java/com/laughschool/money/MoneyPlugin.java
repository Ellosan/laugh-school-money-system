package com.laughschool.money;

import com.laughschool.money.commands.BalanceCommand;
import com.laughschool.money.commands.BuyCommand;
import com.laughschool.money.commands.MarketCommand;
import com.laughschool.money.commands.PayCommand;
import com.laughschool.money.commands.SellCommand;
import com.laughschool.money.market.Market;
import com.laughschool.money.market.MarketListener;
import org.bukkit.plugin.java.JavaPlugin;

public final class MoneyPlugin extends JavaPlugin {

    private EconomyManager economy;
    private Market market;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.economy = new EconomyManager(this);
        this.market = new Market(this);
        economy.load();
        market.load();

        registerCommand("sell", new SellCommand(this));
        registerCommand("pay", new PayCommand(this));
        registerCommand("market", new MarketCommand(this));
        registerCommand("buy", new BuyCommand(this));
        registerCommand("balance", new BalanceCommand(this));

        getServer().getPluginManager().registerEvents(new MarketListener(this), this);

        getLogger().info("LaughSchoolMoney enabled with " + market.listings().size() + " market listing(s).");
    }

    @Override
    public void onDisable() {
        if (economy != null) {
            economy.save();
        }
        if (market != null) {
            market.save();
        }
    }

    private <T extends org.bukkit.command.CommandExecutor & org.bukkit.command.TabCompleter> void registerCommand(String name, T handler) {
        var command = getCommand(name);
        if (command == null) {
            getLogger().severe("Command '" + name + "' is missing from plugin.yml");
            return;
        }
        command.setExecutor(handler);
        command.setTabCompleter(handler);
    }

    public EconomyManager economy() {
        return economy;
    }

    public Market market() {
        return market;
    }

    public String formatMoney(double amount) {
        return getConfig().getString("currency-symbol", "$") + String.format("%,.2f", amount);
    }
}
