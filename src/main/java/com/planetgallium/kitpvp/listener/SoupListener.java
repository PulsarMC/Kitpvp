package com.planetgallium.kitpvp.listener;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

public class SoupListener implements Listener {
   private final Game plugin;
   private final Resource config;

   public SoupListener(Game plugin) {
      this.plugin = plugin;
      this.config = plugin.getResources().getConfig();
   }

   @EventHandler
   public void onPlayerDeath(PlayerDeathEvent e) {
      Player victim = e.getEntity();
      if (Toolkit.inArena(victim)) {
         if (victim.getKiller() != null && this.config.getBoolean("Kill.SoupReward.Enabled")) {
            final Player killer = victim.getKiller();
            if (!killer.hasPermission("kp.soupreturn")) {
               return;
            }

            (new BukkitRunnable() {
               public void run() {
                  if (killer.isOnline()) {
                     SoupListener.this.insertSoupRewardToInventory(killer);
                  }
               }
            }).runTaskLater(this.plugin, this.config.getInt("Kill.SoupReward.Delay") * 20L);
         }
      }
   }

   private void insertSoupRewardToInventory(Player killer) {
      for (int i = this.config.getInt("Kill.SoupReward.Amount"); i > 0; i--) {
         if (killer.getInventory().firstEmpty() == -1) {
            killer.sendMessage(this.config.fetchString("Kill.SoupReward.NoSpace").replace("%amount%", String.valueOf(i)));
            break;
         }

         killer.getInventory().addItem(new ItemStack[]{this.buildSoup()});
      }
   }

   @EventHandler
   public void onSoupUse(PlayerInteractEvent e) {
      if (this.config.getBoolean("Soups.Enabled")) {
         Player p = e.getPlayer();
         if (Toolkit.inArena(p)
            && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK)
            && Toolkit.hasMatchingMaterial(Toolkit.getHandItemForInteraction(e), "MUSHROOM_STEW")) {
            e.setCancelled(true);
            if (p.getHealth() < 20.0) {
               int soupBoost = this.plugin.getConfig().getInt("Soups.RegenAmount");
               p.setHealth(Math.min(p.getHealth() + soupBoost, 20.0));
               Toolkit.playSoundToPlayer(p, this.config.fetchString("Soups.Sound"), this.config.getInt("Soups.Pitch"));
               Toolkit.setHandItemForInteraction(
                  e, this.config.getBoolean("Soups.RemoveAfterUse") ? Toolkit.safeItemStack("AIR") : Toolkit.safeItemStack("BOWL")
               );
            }
         }
      }
   }

   private ItemStack buildSoup() {
      ItemStack soup = Toolkit.safeItemStack("MUSHROOM_STEW");
      ItemMeta soupMeta = soup.getItemMeta();
      soupMeta.setDisplayName(this.config.fetchString("Soups.Name"));
      soupMeta.setLore(this.config.getStringList("Soups.Lore"));
      soup.setItemMeta(soupMeta);
      return soup;
   }
}
