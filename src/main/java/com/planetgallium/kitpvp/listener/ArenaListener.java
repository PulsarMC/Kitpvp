package com.planetgallium.kitpvp.listener;

import com.planetgallium.kitpvp.Game;
import com.cryptomorin.xseries.XMaterial;
import com.planetgallium.kitpvp.game.Arena;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.GameMode;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingBreakEvent.RemoveCause;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.weather.WeatherChangeEvent;

public class ArenaListener implements Listener {
   private final Arena arena;
   private final Resource config;

   public ArenaListener(Game plugin) {
      this.arena = plugin.getArena();
      this.config = plugin.getResources().getConfig();
   }

   @EventHandler
   public void onBreak(BlockBreakEvent e) {
      Player p = e.getPlayer();
      if (Toolkit.inArena(p) && this.config.getBoolean("Arena.PreventBlockBreaking") && !p.hasPermission("kp.arena.blockbreaking")) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onPlace(BlockPlaceEvent e) {
      Player p = e.getPlayer();
      if (Toolkit.inArena(p) && this.config.getBoolean("Arena.PreventBlockPlacing") && !p.hasPermission("kp.arena.blockplacing")) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onItemDamage(PlayerItemDamageEvent e) {
      if (Toolkit.inArena(e.getPlayer()) && this.config.getBoolean("Arena.PreventItemDurabilityDamage")) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onDrop(PlayerDropItemEvent e) {
      Player p = e.getPlayer();
      if (Toolkit.inArena(p) && this.config.getBoolean("Arena.PreventItemDropping") && !p.hasPermission("kp.arena.itemdropping")) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onHunger(FoodLevelChangeEvent e) {
      Player p = (Player)e.getEntity();
      if (Toolkit.inArena(p) && this.config.getBoolean("Arena.PreventHunger")) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onExplode(EntityExplodeEvent e) {
      if (Toolkit.inArena(e.getEntity()) && this.config.getBoolean("Arena.PreventBlockBreaking")) {
         if (e.getEntityType() == EntityType.TNT) {
            e.blockList().clear();
            e.setCancelled(false);
            return;
         }

         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onEntityDamage(EntityDamageByEntityEvent e) {
      if (Toolkit.inArena(e.getEntity())) {
         if (e.getEntity() instanceof Player && e.getDamager() instanceof Projectile) {
            Player damagedPlayer = (Player)e.getEntity();
            if (this.config.getBoolean("Arena.NoKitProtection") && !this.arena.getKits().playerHasKit(damagedPlayer.getName())) {
               e.setCancelled(true);
            }
         } else if (e.getEntity() instanceof Damageable
            && e.getDamager().getType() == EntityType.TNT
            && (e.getEntity() instanceof ArmorStand || !(e.getEntity() instanceof LivingEntity))) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler
   public void onWeatherChange(WeatherChangeEvent e) {
      if (Toolkit.inArena(e.getWorld()) && this.config.getBoolean("Arena.KeepWeatherAtSunny") && e.toWeatherState()) {
         e.setCancelled(true);
         e.getWorld().setStorm(false);
         e.getWorld().setThundering(false);
         e.getWorld().setWeatherDuration(0);
      }
   }

   @EventHandler
   public void onExplosion(EntityDamageEvent e) {
      if (e.getEntity() instanceof Player) {
         Player damagedPlayer = (Player)e.getEntity();
         if (Toolkit.inArena(damagedPlayer)) {
            if (e.getCause() != DamageCause.BLOCK_EXPLOSION
               && e.getCause() != DamageCause.ENTITY_EXPLOSION
               && e.getCause() != DamageCause.FIRE
               && e.getCause() != DamageCause.FIRE_TICK) {
               if (e.getCause() == DamageCause.FALL) {
                  if (this.config.getBoolean("Arena.PreventFallDamage")) {
                     e.setCancelled(true);
                  }
               } else if (damagedPlayer.getGameMode() == GameMode.SPECTATOR) {
                  e.setCancelled(true);
               }
            } else if (this.config.getBoolean("Arena.NoKitProtection") && !this.arena.getKits().playerHasKit(damagedPlayer.getName())) {
               e.setCancelled(true);
            }
         }
      }
   }

   @EventHandler
   public void onInteract(PlayerInteractEvent e) {
      Player p = e.getPlayer();
      if (Toolkit.inArena(p)
         && e.getClickedBlock() != null
         && e.getClickedBlock().getType() == XMaterial.CHEST.parseMaterial()
         && e.getAction() == Action.RIGHT_CLICK_BLOCK
         && this.config.getBoolean("Arena.PreventChestOpen")) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onHangingEntityBreakByTNT(HangingBreakEvent e) {
      if (Toolkit.inArena(e.getEntity()) && e.getCause() == RemoveCause.EXPLOSION) {
         e.setCancelled(true);
      }
   }
}
