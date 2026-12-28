package ltd.pulsar.kitpvp.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class KitHolder implements InventoryHolder {
   private final int page;

   public KitHolder() {
      this(1);
   }

   public KitHolder(int page) {
      this.page = Math.max(1, page);
   }

   public int getPage() {
      return this.page;
   }

   public Inventory getInventory() {
      return null;
   }
}
