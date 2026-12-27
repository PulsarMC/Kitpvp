package com.planetgallium.kitpvp.listener;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.game.Arena;
import com.planetgallium.kitpvp.menu.KitHolder;
import com.planetgallium.kitpvp.menu.PreviewHolder;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Toolkit;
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
            && (clickedInventory.getHolder() instanceof KitHolder || clickedInventory.getHolder() instanceof PreviewHolder)) {
            e.setCancelled(true);
            return;
         }

         if (e.getClickedInventory().getHolder() instanceof KitHolder) {
            Inventory openMenu = e.getClickedInventory();
            final String itemPath = "Menu.Items." + e.getSlot();
            if (this.menuConfig.contains(itemPath) && openMenu.getItem(e.getSlot()) != null) {
               e.setCancelled(true);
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
         } else if (e.getClickedInventory().getHolder() instanceof PreviewHolder) {
            if (e.getSlot() == 8) {
               p.closeInventory();
               (new BukkitRunnable() {
                  public void run() {
                     Toolkit.runCommands(p, MenuListener.this.config.getStringList("PreviewMenuBackArrowCommands"), "none", "none");
                  }
               }).runTaskLater(this.plugin, 1L);
            } else {
               e.setCancelled(true);
            }
         }
      }
   }
}
