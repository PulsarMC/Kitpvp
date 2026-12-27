package com.planetgallium.kitpvp.api;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.game.Arena;
import com.planetgallium.kitpvp.util.Resources;
import com.planetgallium.kitpvp.util.Toolkit;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class EventListener implements Listener {
   private final Resources resources;
   private final Arena arena;

   public EventListener(Game plugin) {
      this.resources = plugin.getResources();
      this.arena = plugin.getArena();
   }

   @EventHandler
   public void onAbility(PlayerInteractEvent e) {
      if ((e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK) && Toolkit.inArena(e.getPlayer())) {
         Player p = e.getPlayer();
         ItemStack currentItem = Toolkit.getHandItemForInteraction(e);
         if (this.resources.getConfig().getBoolean("Arena.AbilitiesRequireKit") && !this.arena.getKits().playerHasKit(p.getName())) {
            return;
         }

         if (currentItem.hasItemMeta() && currentItem.getItemMeta().hasDisplayName()) {
            Ability abilityResult = this.arena.getAbilities().getAbilityByActivator(currentItem);
            if (abilityResult != null) {
               Bukkit.getPluginManager().callEvent(new PlayerAbilityEvent(p, abilityResult, e));
               e.setCancelled(true);
            }
         }
      }
   }
}
