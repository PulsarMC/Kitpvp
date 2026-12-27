package ltd.pulsar.kitpvp.listener;

import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.game.Kits;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

public class AttackListener implements Listener {
   private final Resources resources;
   private final Kits kits;

   public AttackListener(Game plugin) {
      this.resources = plugin.getResources();
      this.kits = plugin.getArena().getKits();
   }

   @EventHandler
   public void onDamageDealt(EntityDamageByEntityEvent e) {
      if (e.getEntity() instanceof Player && e.getDamager() instanceof Player) {
         Player damagedPlayer = (Player)e.getEntity();
         Player damager = (Player)e.getDamager();
         if (Toolkit.inArena(damagedPlayer) && !damagedPlayer.hasMetadata("NPC") && this.resources.getConfig().getBoolean("Arena.NoKitProtection")) {
            if (!this.kits.playerHasKit(damagedPlayer.getName())) {
               damager.sendMessage(this.resources.getMessages().fetchString("Messages.Error.Invincible"));
               e.setCancelled(true);
            }

            if (this.kits.playerHasKit(damagedPlayer.getName()) && !this.kits.playerHasKit(damager.getName())) {
               damager.sendMessage(this.resources.getMessages().fetchString("Messages.Error.Kit"));
               e.setCancelled(true);
            }
         }
      }
   }

   @EventHandler
   public void onDamage(EntityDamageEvent e) {
      if (e.getEntity() instanceof Player) {
         Player damagedPlayer = (Player)e.getEntity();
         if (Toolkit.inArena(damagedPlayer)
            && this.resources.getConfig().getBoolean("Arena.NoKitProtection")
            && !this.kits.playerHasKit(damagedPlayer.getName())
            && e.getCause() != DamageCause.VOID) {
            e.setCancelled(true);
         }
      }
   }
}
