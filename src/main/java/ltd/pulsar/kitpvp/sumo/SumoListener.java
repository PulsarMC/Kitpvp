package ltd.pulsar.kitpvp.sumo;

import ltd.pulsar.kitpvp.Game;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.util.Vector;

public class SumoListener implements Listener {
   private final Game plugin;
   private final SumoEventManager sumo;

   public SumoListener(Game plugin, SumoEventManager sumo) {
      this.plugin = plugin;
      this.sumo = sumo;
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void onEntityDamageByEntity(EntityDamageByEntityEvent e) {
      if (!(e.getEntity() instanceof Player)) {
         return;
      }
      Player victim = (Player)e.getEntity();
      Player attacker = e.getDamager() instanceof Player ? (Player)e.getDamager() : null;

      boolean victimInSumo = this.sumo.isInSumo(victim.getUniqueId());
      boolean attackerInSumo = attacker != null && this.sumo.isInSumo(attacker.getUniqueId());
      if (!victimInSumo && !attackerInSumo) {
         return;
      }

      if (attacker != null && this.sumo.areActiveFighters(victim.getUniqueId(), attacker.getUniqueId())) {
         e.setCancelled(false);
         e.setDamage(0.0);
         double mult = this.sumo.getKnockbackMultiplier();
         if (Math.abs(mult - 1.0) > 0.01) {
            Bukkit.getScheduler().runTask(this.plugin, () -> {
               if (victim.isOnline()) {
                  Vector v = victim.getVelocity();
                  victim.setVelocity(new Vector(v.getX() * mult, v.getY(), v.getZ() * mult));
               }
            });
         }
      } else {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGH)
   public void onEntityDamage(EntityDamageEvent e) {
      if (!(e.getEntity() instanceof Player)) {
         return;
      }
      if (e instanceof EntityDamageByEntityEvent) {
         return;
      }
      Player player = (Player)e.getEntity();
      if (this.sumo.isInSumo(player.getUniqueId())) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onPlayerMove(PlayerMoveEvent e) {
      Player player = e.getPlayer();
      if (!this.sumo.isActiveFighter(player.getUniqueId())) {
         return;
      }

      Location from = e.getFrom();
      Location to = e.getTo();
      if (to == null) {
         return;
      }

      if (this.sumo.getState() == SumoEventManager.State.MATCH_COUNTDOWN) {
         if (from.getX() != to.getX() || from.getZ() != to.getZ() || to.getY() > from.getY() + 0.05) {
            Location locked = from.clone();
            locked.setYaw(to.getYaw());
            locked.setPitch(to.getPitch());
            e.setTo(locked);
         }
         return;
      }

      if (this.sumo.getState() == SumoEventManager.State.FIGHTING) {
         if (to.getY() <= this.sumo.getEliminateY() || to.getBlock().isLiquid()) {
            this.sumo.eliminateFighter(player.getUniqueId(), "knocked off");
         }
      }
   }

   @EventHandler
   public void onInteract(PlayerInteractEvent e) {
      Player player = e.getPlayer();
      if (!this.sumo.isInSumo(player.getUniqueId())) {
         return;
      }
      if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) {
         return;
      }
      if (this.sumo.isLeaveItem(e.getItem())) {
         e.setCancelled(true);
         this.sumo.leave(player);
      }
   }

   @EventHandler
   public void onHunger(FoodLevelChangeEvent e) {
      if (e.getEntity() instanceof Player && this.sumo.isInSumo(e.getEntity().getUniqueId())) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onDrop(PlayerDropItemEvent e) {
      if (this.sumo.isInSumo(e.getPlayer().getUniqueId())) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onInventoryClick(InventoryClickEvent e) {
      if (e.getWhoClicked() instanceof Player && this.sumo.isInSumo(e.getWhoClicked().getUniqueId())) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onSwapHand(PlayerSwapHandItemsEvent e) {
      if (this.sumo.isInSumo(e.getPlayer().getUniqueId())) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent e) {
      if (this.sumo.isInSumo(e.getPlayer().getUniqueId())) {
         this.sumo.handleDisconnectOrWorldExit(e.getPlayer(), false);
      }
   }

   @EventHandler
   public void onWorldChange(PlayerChangedWorldEvent e) {
      if (this.sumo.isInternalTeleport()) {
         return;
      }
      Player player = e.getPlayer();
      if (this.sumo.isInSumo(player.getUniqueId()) && !player.getWorld().getName().equals(this.sumo.getSumoWorldName())) {
         this.sumo.handleDisconnectOrWorldExit(player, false);
      }
   }
}
