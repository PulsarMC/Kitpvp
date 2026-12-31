package ltd.pulsar.kitpvp.economy;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

/** Access to the server's credits through Vault. The provider is looked up on use, as it may enable after this plugin. */
public final class Credits {
   private Credits() {
   }

   public static boolean isAvailable() {
      return Bukkit.getPluginManager().isPluginEnabled("Vault") && VaultBridge.economy() != null;
   }

   public static double getBalance(OfflinePlayer player) {
      return isAvailable() ? VaultBridge.economy().getBalance(player) : 0.0;
   }

   public static boolean withdraw(OfflinePlayer player, double amount) {
      return isAvailable() && VaultBridge.economy().withdrawPlayer(player, amount).transactionSuccess();
   }

   public static boolean deposit(OfflinePlayer player, double amount) {
      return isAvailable() && VaultBridge.economy().depositPlayer(player, amount).transactionSuccess();
   }

   public static String format(double amount) {
      return String.format("%,d", Math.round(amount));
   }

   /** Kept apart so that Vault's classes are only loaded when Vault is installed. */
   private static final class VaultBridge {
      private static Economy economy() {
         RegisteredServiceProvider<Economy> provider = Bukkit.getServicesManager().getRegistration(Economy.class);
         return provider == null ? null : provider.getProvider();
      }
   }
}
