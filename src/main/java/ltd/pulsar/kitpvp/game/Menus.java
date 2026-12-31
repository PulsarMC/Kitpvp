package ltd.pulsar.kitpvp.game;

import ltd.pulsar.kitpvp.menu.KitMenu;
import ltd.pulsar.kitpvp.menu.PreviewMenu;
import ltd.pulsar.kitpvp.menu.RefillMenu;
import ltd.pulsar.kitpvp.menu.UnlockMenu;
import ltd.pulsar.kitpvp.util.Resources;

public class Menus {
   private final KitMenu kitMenu;
   private final PreviewMenu previewMenu;
   private final RefillMenu refillMenu;
   private final UnlockMenu unlockMenu;

   public Menus(Resources resources) {
      this.kitMenu = new KitMenu(resources);
      this.previewMenu = new PreviewMenu();
      this.refillMenu = new RefillMenu(resources);
      this.unlockMenu = new UnlockMenu();
   }

   public KitMenu getKitMenu() {
      return this.kitMenu;
   }

   public PreviewMenu getPreviewMenu() {
      return this.previewMenu;
   }

   public UnlockMenu getUnlockMenu() {
      return this.unlockMenu;
   }

   public RefillMenu getRefillMenu() {
      return this.refillMenu;
   }
}
