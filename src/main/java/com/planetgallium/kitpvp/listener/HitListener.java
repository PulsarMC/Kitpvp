package com.planetgallium.kitpvp.listener;

import com.planetgallium.kitpvp.Game;
import com.cryptomorin.xseries.XSound;
import com.cryptomorin.xseries.XSound.Record;
import com.planetgallium.kitpvp.game.Arena;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class HitListener implements Listener {
   private final Arena arena;
   private final Resource config;
   private final Record hitSound;

   public HitListener(Game plugin) {
      this.arena = plugin.getArena();
      this.config = plugin.getResources().getConfig();
      String soundString = this.config.fetchString("Combat.HitSound.Sound") + ", 1, " + this.config.getInt("Combat.HitSound.Pitch");
      this.hitSound = XSound.parse(soundString);
   }

   @EventHandler
   public void onHit(EntityDamageByEntityEvent e) {
      if (e.getEntity() instanceof Player && e.getDamager() instanceof Player) {
         Player damager = (Player)e.getDamager();
         Player damagedPlayer = (Player)e.getEntity();
         if (Toolkit.inArena(damagedPlayer)) {
            this.arena.getHitCache().put(damagedPlayer.getName(), damager.getName());
            if (this.config.getBoolean("Combat.HitSound.Enabled")) {
               this.hitSound.soundPlayer().forPlayers(new Player[]{damagedPlayer, damager});
            }
         }
      }
   }
}
