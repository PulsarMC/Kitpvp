package ltd.pulsar.kitpvp.economy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Toolkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Which kits have to be bought with credits, what they cost, and who owns them. */
public class KitUnlocks implements Listener {
   public static final String BYPASS_PERMISSION = "kp.unlock.bypass";
   private static final String SELECT_COMMAND = "kp kit ";

   private final Game plugin;
   private final Map<UUID, Set<String>> owned = new ConcurrentHashMap<>();
   private Map<String, Integer> prices;

   public KitUnlocks(Game plugin) {
      this.plugin = plugin;
   }

   /** Forgets the prices, so they are read again from the configuration. */
   public void reload() {
      this.prices = null;
   }

   private Map<String, Integer> getPrices() {
      if (this.prices == null) {
         this.prices = this.loadPrices();
      }

      return this.prices;
   }

   private Map<String, Integer> loadPrices() {
      Map<String, Integer> result = new HashMap<>();
      Resource config = this.plugin.getResources().getCredits();
      if (!config.getBoolean("Unlocks.Enabled")) {
         return result;
      }

      Resource menu = this.plugin.getResources().getMenu();
      int defaultPrice = config.getInt("Unlocks.Default-Price");
      for (int page : config.getIntegerList("Unlocks.Locked-Pages")) {
         String itemsPath = "Menu.Pages." + page + ".Items";
         ConfigurationSection items = menu.getConfigurationSection(itemsPath);
         if (items == null) {
            continue;
         }

         for (String slot : items.getKeys(false)) {
            String kitName = getKitOfMenuItem(menu, itemsPath + "." + slot);
            if (kitName != null) {
               String pricePath = "Unlocks.Prices." + kitName;
               result.put(kitName, Math.max(0, config.contains(pricePath) ? config.getInt(pricePath) : defaultPrice));
            }
         }
      }

      return result;
   }

   /** The kit that left-clicking a menu item selects, or null if it does something else. */
   public static String getKitOfMenuItem(Resource menu, String itemPath) {
      List<String> commands = menu.getStringList(itemPath + ".Commands.Left-Click");
      for (String command : commands) {
         int index = command.indexOf(SELECT_COMMAND);
         if (index != -1) {
            return command.substring(index + SELECT_COMMAND.length()).trim();
         }
      }

      return null;
   }

   /** Whether the kit is one that has to be unlocked, no matter who asks. */
   public boolean requiresUnlock(String kitName) {
      return this.getPrices().containsKey(kitName);
   }

   public int getPrice(String kitName) {
      return this.getPrices().getOrDefault(kitName, 0);
   }

   public boolean hasBypass(Player p) {
      return p.hasPermission(BYPASS_PERMISSION);
   }

   public boolean canUse(Player p, String kitName) {
      return !this.requiresUnlock(kitName) || this.hasBypass(p) || this.getOwned(p).contains(kitName);
   }

   private Set<String> getOwned(Player p) {
      return this.owned.computeIfAbsent(p.getUniqueId(), uuid -> {
         Set<String> kits = ConcurrentHashMap.newKeySet();
         kits.addAll(this.plugin.getDatabase().getUnlockedKits(uuid.toString()));
         return kits;
      });
   }

   /** Buys a kit. Credits are given back if the purchase cannot be saved. */
   public void purchase(Player p, String kitName) {
      Resource config = this.plugin.getResources().getCredits();
      // Read again from the database, so that a kit is never paid for twice
      this.owned.remove(p.getUniqueId());
      if (this.canUse(p, kitName)) {
         return;
      }

      if (!Credits.isAvailable()) {
         p.sendMessage(config.fetchString("Messages.Unavailable"));
         return;
      }

      int price = this.getPrice(kitName);
      double balance = Credits.getBalance(p);
      if (balance < price || !Credits.withdraw(p, price)) {
         p.sendMessage(
            config.fetchString("Messages.Not-Enough")
               .replace("%kit%", kitName)
               .replace("%price%", Credits.format(price))
               .replace("%missing%", Credits.format(Math.max(0, Math.ceil(price - balance))))
         );
         Toolkit.playSoundToPlayer(p, "ENTITY_VILLAGER_NO", 1);
         return;
      }

      if (!this.plugin.getDatabase().addUnlockedKit(p.getUniqueId().toString(), kitName)) {
         boolean refunded = Credits.deposit(p, price);
         this.plugin.getLogger().severe("Could not save the unlock of " + kitName + " for " + p.getName() + "; refund of " + price + (refunded ? " paid" : " FAILED"));
         p.sendMessage(config.fetchString("Messages.Unavailable"));
         return;
      }

      this.getOwned(p).add(kitName);
      p.sendMessage(
         config.fetchString("Messages.Unlocked")
            .replace("%kit%", kitName)
            .replace("%price%", Credits.format(price))
            .replace("%balance%", Credits.format(Credits.getBalance(p)))
      );
      Toolkit.playSoundToPlayer(p, "UI_TOAST_CHALLENGE_COMPLETE", 1);
   }

   @EventHandler(priority = EventPriority.LOW)
   public void onJoin(PlayerJoinEvent e) {
      this.getOwned(e.getPlayer());
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onQuit(PlayerQuitEvent e) {
      this.owned.remove(e.getPlayer().getUniqueId());
   }
}
