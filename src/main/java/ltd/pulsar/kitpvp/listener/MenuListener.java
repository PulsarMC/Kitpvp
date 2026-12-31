package ltd.pulsar.kitpvp.listener;

import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.game.Arena;
import ltd.pulsar.kitpvp.menu.KitHolder;
import ltd.pulsar.kitpvp.menu.KitMenu;
import ltd.pulsar.kitpvp.menu.PreviewHolder;
import ltd.pulsar.kitpvp.menu.UnlockHolder;
import ltd.pulsar.kitpvp.menu.UnlockMenu;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Toolkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.scheduler.BukkitRunnable;

public class MenuListener implements Listener {
   private final Game plugin;
   private final Arena arena;
   private final Resource config;
   private final Resource menuConfig;

   public MenuListener(Game plugin) {
      this.plugin = plugin;
      this.arena = plugin.getArena();
      this.config = plugin.getResources().getConfig();
      this.menuConfig = plugin.getResources().getMenu();
   }

   @EventHandler
   public void onClick(InventoryClickEvent e) {
      if (e.getClickedInventory() != null) {
         final Player p = (Player)e.getWhoClicked();
         Inventory originInventory = e.getClickedInventory();
         Inventory clickedInventory = e.getInventory();
         if (originInventory.getType() == InventoryType.PLAYER
            && clickedInventory.getType() == InventoryType.CHEST
            && (clickedInventory.getHolder() instanceof KitHolder || clickedInventory.getHolder() instanceof PreviewHolder || clickedInventory.getHolder() instanceof UnlockHolder)) {
            e.setCancelled(true);
            return;
         }

         if (e.getClickedInventory().getHolder() instanceof KitHolder) {
            e.setCancelled(true);
            KitHolder holder = (KitHolder)e.getClickedInventory().getHolder();
            int page = holder.getPage();
            KitMenu kitMenu = this.arena.getMenus().getKitMenu();
            int slot = e.getSlot();

            if (slot == KitMenu.PREV_PAGE_SLOT && page > 1) {
               p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.7F, 1.1F);
               kitMenu.open(p, page - 1);
               return;
            }
            if (slot == KitMenu.NEXT_PAGE_SLOT && page < kitMenu.getTotalPages()) {
               p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.7F, 1.1F);
               kitMenu.open(p, page + 1);
               return;
            }
            if (slot == KitMenu.CLOSE_SLOT) {
               p.closeInventory();
               return;
            }

            Inventory openMenu = e.getClickedInventory();
            String itemsPath = kitMenu.getItemsPathForPage(page);
            final String itemPath = itemsPath + "." + slot;
            if (this.menuConfig.contains(itemPath) && openMenu.getItem(slot) != null) {
               p.closeInventory();
               final String clickType = e.getClick() == ClickType.LEFT ? "Left-Click" : "Right-Click";
               if (this.menuConfig.contains(itemPath + ".Commands")) {
                  (new BukkitRunnable() {
                     public void run() {
                        Toolkit.runCommands(p, MenuListener.this.menuConfig.getStringList(itemPath + ".Commands." + clickType), "none", "none");
                     }
                  }).runTaskLater(this.plugin, 1L);
               }
            }
         } else if (e.getClickedInventory().getHolder() instanceof UnlockHolder) {
            e.setCancelled(true);
            String kitName = ((UnlockHolder)e.getClickedInventory().getHolder()).getKitName();
            if (e.getSlot() == UnlockMenu.CONFIRM_SLOT) {
               this.plugin.getKitUnlocks().purchase(p, kitName);
            }

            if (e.getSlot() == UnlockMenu.CONFIRM_SLOT || e.getSlot() == UnlockMenu.CANCEL_SLOT) {
               p.closeInventory();
               (new BukkitRunnable() {
                  public void run() {
                     KitMenu kitMenu = MenuListener.this.arena.getMenus().getKitMenu();
                     kitMenu.open(p, kitMenu.getLastPage(p));
                  }
               }).runTaskLater(this.plugin, 1L);
            }
         } else if (e.getClickedInventory().getHolder() instanceof PreviewHolder) {
            e.setCancelled(true);
            if (e.getSlot() == 8) {
               p.closeInventory();
               (new BukkitRunnable() {
                  public void run() {
                     KitMenu kitMenu = MenuListener.this.arena.getMenus().getKitMenu();
                     kitMenu.open(p, kitMenu.getLastPage(p));
                  }
               }).runTaskLater(this.plugin, 1L);
            }
         }
      }
   }
}
