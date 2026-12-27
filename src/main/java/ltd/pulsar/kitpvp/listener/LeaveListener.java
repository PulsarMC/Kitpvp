package ltd.pulsar.kitpvp.listener;

import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.game.Arena;
import ltd.pulsar.kitpvp.util.AdvancedEnchantmentsHook;
import ltd.pulsar.kitpvp.util.Toolkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

public class LeaveListener implements Listener {
   private final Game plugin;
   private final Arena arena;

   public LeaveListener(Game plugin) {
      this.plugin = plugin;
      this.arena = plugin.getArena();
   }

   @EventHandler
   public void onLeave(PlayerQuitEvent e) {
      Player p = e.getPlayer();
      if (Toolkit.inArena(p)) {
         this.arena.deletePlayer(p);
      }
   }

   @EventHandler
   public void onWorldChange(PlayerChangedWorldEvent e) {
      if (Toolkit.inArena(e.getFrom())) {
         Player p = e.getPlayer();
         if (this.plugin.getResources().getConfig().getBoolean("Arena.ClearInventoryOnLeave")) {
            p.getInventory().clear();
            p.getInventory().setArmorContents(new ItemStack[4]);
            p.getInventory().setItemInOffHand(null);
            p.setItemOnCursor(null);
            p.updateInventory();
            Toolkit.setMaxHealth(p, 20);
            AdvancedEnchantmentsHook.reapplyArmor(p);
         }

         this.arena.removePlayer(p);
      }
   }
}
