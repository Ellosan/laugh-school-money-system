# LaughSchoolMoney - Old open-source system (Read-only, we dont accept pull requests anymore)

A money system plugin for **Paper 1.21.11** with a public player-driven market.
Every player starts with a configurable balance, can sell the item they are
holding on a shared market, and money from sales goes **straight to the
seller** — even if they are offline.

## Commands

| Command | What it does |
| --- | --- |
| `/sell <price each> [amount]` | Lists the item you are **holding** on the public market. `amount` defaults to the stack in your hand; bigger amounts pull matching items from the rest of your inventory. |
| `/pay <player> <amount>` | Sends money to another player (works for offline players too). |
| `/market [page]` (alias `/shop`) | Opens the market GUI. **Click** a listing to buy 1, **shift-click** to buy as many as you can afford, **shift-right-click your own listing** to cancel it and get the items back. |
| `/buy <item> <amount\|all>` | Buys items by name without opening the GUI, always taking the **cheapest** listings first. `all` buys everything on sale (or as much as you can afford). |
| `/balance [player]` (aliases `/bal`, `/money`) | Shows your balance, or someone else's. |

## Behaviour

- The market is **public**: everything anyone lists shows up in `/market` for all players.
- On purchase, the money is transferred instantly from the buyer to the seller's balance; online sellers get a chat notification.
- Bought items go into the buyer's inventory; anything that doesn't fit drops at their feet.
- Item metadata (enchantments, names, lore, etc.) is preserved on listed items.
- Balances (`balances.yml`) and market listings (`market.yml`) are saved in the plugin folder and survive restarts.

## Configuration (`config.yml`)

```yaml
starting-balance: 100.0   # balance new players start with
currency-symbol: "$"      # shown in front of amounts
```

## Building

Requires Java 21 and Maven:

```bash
mvn package
```

The plugin jar is written to `target/LaughSchoolMoney-1.0.0.jar`. Drop it into
your Paper 1.21.11 server's `plugins/` folder and restart.

## Laugh School SMP now uses EcoSTG. Check it out! [EcoSTG on CurseForge](https://www.curseforge.com/minecraft/bukkit-plugins/ecostg)
