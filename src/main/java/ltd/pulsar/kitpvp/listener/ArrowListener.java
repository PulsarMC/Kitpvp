package ltd.pulsar.kitpvp.listener;

import ltd.pulsar.kitpvp.Game;
import com.cryptomorin.xseries.XMaterial;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Toolkit;
import org.bukkit.Material;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.LivingEntity;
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
      if (e.isCancelled() || !Toolkit.inArena(e.getEntity()) || !(e.getDamager() instanceof Arrow)) {
         return;
      }

      Arrow arrow = (Arrow)e.getDamager();
      if (e.getEntity() instanceof LivingEntity && arrow.getFireTicks() > 0) {
         LivingEntity target = (LivingEntity)e.getEntity();
         if (!(target instanceof Player)
            || !this.config.getBoolean("Arena.NoKitProtection")
            || this.plugin.getArena().getKits().playerHasKit(target.getName())) {
            target.setFireTicks(Math.max(target.getFireTicks(), 100));
         }
      }

      if (e.getEntity() instanceof Player) {
         Player damagedPlayer = (Player)e.getEntity();
         if (arrow.getShooter() != null && arrow.getShooter() instanceof Player) {
            Player shooter = (Player)arrow.getShooter();
            if (!damagedPlayer.getName().equals(shooter.getName())) {
               this.plugin.getArena().getHitCache().put(damagedPlayer.getName(), shooter.getName());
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
