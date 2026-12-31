package ltd.pulsar.kitpvp.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class UnlockHolder implements InventoryHolder {
   private final String kitName;

   public UnlockHolder(String kitName) {
      this.kitName = kitName;
   }

   public String getKitName() {
      return this.kitName;
   }

   public Inventory getInventory() {
      return null;
   }
}
