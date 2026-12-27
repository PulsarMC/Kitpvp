package com.planetgallium.kitpvp.listener;

import com.planetgallium.kitpvp.Game;
import com.cryptomorin.xseries.XMaterial;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.Material;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

public class ArrowListener implements Listener {
   private final Game plugin;
   private final Resource config;

   public ArrowListener(Game plugin) {
      this.plugin = plugin;
      this.config = plugin.getResources().getConfig();
   }

   @EventHandler
   public void onArrowHit(EntityDamageByEntityEvent e) {
      if (Toolkit.inArena(e.getEntity()) && e.getEntity() instanceof Player && e.getDamager() instanceof Arrow) {
         Player damagedPlayer = (Player)e.getEntity();
         Arrow arrow = (Arrow)e.getDamager();
         if (arrow.getShooter() != null && arrow.getShooter() instanceof Player) {
            Player shooter = (Player)arrow.getShooter();
            if (!damagedPlayer.getName().equals(shooter.getName())) {
               this.doArrowHitMessageIfEnabled(shooter, damagedPlayer);
               this.doArrowReturnIfEnabled(shooter, damagedPlayer);
            }
         }
      }
   }

   private void doArrowHitMessageIfEnabled(final Player shooter, final Player damagedPlayer) {
      if (this.config.getBoolean("Combat.ArrowHit.Enabled")) {
         (new BukkitRunnable() {
               public void run() {
                  double health = Math.round(damagedPlayer.getHealth() * 10.0) / 10.0;
                  if (shooter.hasPermission("kp.arrowmessage") && health != 20.0) {
                     shooter.sendMessage(
                        ArrowListener.this.config
                           .fetchString("Combat.ArrowHit.Message")
                           .replace("%player%", damagedPlayer.getName())
                           .replace("%health%", String.valueOf(health))
                     );
                  }
               }
            })
            .runTaskLater(this.plugin, 2L);
      }
   }

   private void doArrowReturnIfEnabled(Player shooter, Player damagedPlayer) {
      if (this.config.getBoolean("Combat.ArrowReturn.Enabled")) {
         if (this.config.getBoolean("Arena.NoKitProtection") && !this.plugin.getArena().getKits().playerHasKit(damagedPlayer.getName())) {
            return;
         }

         ItemStack arrowToAdd = new ItemStack(Material.ARROW, this.config.getInt("Combat.ArrowReturn.Count"));

         for (ItemStack items : shooter.getInventory().getContents()) {
            if (items != null && items.getType() == XMaterial.ARROW.parseMaterial() && items.getAmount() < 64 && shooter.hasPermission("kp.arrowreturn")) {
               shooter.getInventory().addItem(new ItemStack[]{arrowToAdd});
               return;
            }
         }

         if (shooter.getInventory().firstEmpty() == -1) {
            shooter.sendMessage(this.config.fetchString("Combat.ArrowReturn.NoSpace"));
         } else {
            shooter.getInventory().addItem(new ItemStack[]{arrowToAdd});
         }
      }
   }
}
