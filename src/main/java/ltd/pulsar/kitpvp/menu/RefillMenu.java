package ltd.pulsar.kitpvp.menu;

import ltd.pulsar.kitpvp.util.Menu;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import org.bukkit.entity.Player;

public class RefillMenu {
   private final Resources resources;
   private Menu menu;

   public RefillMenu(Resources resources) {
      this.resources = resources;
   }

   private void create() {
      this.menu = new Menu("Refill", null, 54);

      for (int i = 0; i < this.menu.getSize(); i++) {
         this.menu
            .addItem(
               this.resources.getConfig().fetchString("Soups.Name"),
               Toolkit.safeMaterial("MUSHROOM_STEW"),
               this.resources.getConfig().getStringList("Soups.Lore"),
               i
            );
      }
   }

   public void open(Player p) {
      this.create();
      this.menu.openMenu(p);
   }
}
