package com.planetgallium.kitpvp.listener;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.game.Arena;
import com.planetgallium.kitpvp.util.AdvancedEnchantmentsHook;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

public class JoinListener implements Listener {
   private final Game plugin;
   private final Arena arena;
   private final Resource config;

   public JoinListener(Game plugin) {
      this.plugin = plugin;
      this.arena = plugin.getArena();
      this.config = plugin.getResources().getConfig();
   }

   private void clearPlayerInventory(Player p) {
      p.getInventory().clear();
      p.getInventory().setArmorContents(new ItemStack[4]);
      p.getInventory().setItemInOffHand(null);
      p.setItemOnCursor(null);
      p.updateInventory();
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void onJoin(PlayerJoinEvent e) {
      Player p = e.getPlayer();
      if (this.plugin.needsUpdate() && p.isOp()) {
         p.sendMessage(
            Toolkit.translate("&7[&b&lKIT-PVP&7] &aAn update was found: v" + this.plugin.getUpdateVersion() + " https://www.spigotmc.org/resources/27107/")
         );
      }

      this.arena.getStats().createPlayer(p);
      if (p.getName().equals("cervinakuy")) {
         e.setJoinMessage(Toolkit.translate("&7[&b&lKIT-PVP&7] &7The Developer of &bKitPvP &7has joined the server."));
      }

      if (this.config.getBoolean("Arena.ClearInventoryOnJoin")) {
         this.clearPlayerInventory(p);
         this.arena.getKits().resetPlayerKit(p.getName());
         if (this.config.getBoolean("Arena.ClearPotionEffectsOnJoin")) {
            for (PotionEffect effect : p.getActivePotionEffects()) {
               p.removePotionEffect(effect.getType());
            }
         }
         Toolkit.setMaxHealth(p, 20);
         AdvancedEnchantmentsHook.reapplyArmor(p);
      }

      if (Toolkit.inArena(p)) {
         this.arena.addPlayer(p, this.config.getBoolean("Arena.ToSpawnOnJoin"), this.config.getBoolean("Arena.GiveItemsOnJoin"));
      }
   }

   @EventHandler
   public void onWorldChange(PlayerChangedWorldEvent e) {
      Player p = e.getPlayer();
      if (Toolkit.inArena(p)) {
         if (this.config.getBoolean("Arena.ClearInventoryOnJoin")) {
            this.clearPlayerInventory(p);
         }

         this.arena.addPlayer(p, true, this.config.getBoolean("Arena.GiveItemsOnRespawn"));
      }
   }
}
