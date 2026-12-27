package com.planetgallium.kitpvp.game;

import com.cryptomorin.xseries.messages.Titles;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Resources;
import com.planetgallium.kitpvp.util.Toolkit;
import java.util.HashMap;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class KillStreaks implements Listener {
   private final Resources resources;
   private final Resource killConfig;
   private final HashMap<String, Integer> kills;

   public KillStreaks(Resources resources) {
      this.resources = resources;
      this.killConfig = resources.getKillStreaks();
      this.kills = new HashMap<>();
   }

   @EventHandler
   public void onKill(PlayerDeathEvent e) {
      if (Toolkit.inArena(e.getEntity())) {
         Player damager = e.getEntity().getKiller();
         Player damagedPlayer = e.getEntity();
         if (damager != null && !damager.getName().equals(damagedPlayer.getName())) {
            this.kills.put(damager.getName(), this.getStreak(damager.getName()) + 1);
            this.runStreakCase("KillStreaks", damager);
            this.runStreakCase("EndStreaks", damagedPlayer);
            this.kills.put(damagedPlayer.getName(), 0);
         } else {
            this.kills.put(damagedPlayer.getName(), 0);
            this.runStreakCase("EndStreaks", damagedPlayer);
         }
      }
   }

   @EventHandler
   public void createStreak(PlayerJoinEvent e) {
      Player p = e.getPlayer();
      if (!this.kills.containsKey(p.getName())) {
         this.kills.put(e.getPlayer().getName(), 0);
      }
   }

   @EventHandler
   public void removeStreak(PlayerQuitEvent e) {
      if (this.resources.getConfig().getBoolean("Arena.ResetKillStreakOnLeave")) {
         this.kills.put(e.getPlayer().getName(), 0);
      }
   }

   public void runStreakCase(String streakType, Player p) {
      String username = p.getName();
      int streakNumber = this.getStreak(username);
      World world = p.getWorld();
      String pathPrefix = streakType + "." + streakNumber;
      if (this.killConfig.contains(pathPrefix)) {
         if (this.killConfig.contains(pathPrefix + ".Title")) {
            String title = this.killConfig
               .fetchString(pathPrefix + ".Title.Title")
               .replace("%player%", username)
               .replace("%streak%", String.valueOf(streakNumber));
            String subtitle = this.killConfig
               .fetchString(pathPrefix + ".Title.Subtitle")
               .replace("%player%", username)
               .replace("%streak%", String.valueOf(streakNumber));

            for (Player local : world.getPlayers()) {
               Titles.sendTitle(local, 20, 60, 20, title, subtitle);
            }
         }

         if (this.killConfig.contains(pathPrefix + ".Sound")) {
            Sound sound = Toolkit.safeSound(this.killConfig.fetchString(pathPrefix + ".Sound.Sound"));
            int pitch = this.killConfig.getInt(pathPrefix + ".Sound.Pitch");

            for (Player local : world.getPlayers()) {
               local.playSound(local.getLocation(), sound, 1.0F, pitch);
            }
         }

         if (this.killConfig.contains(pathPrefix + ".Message")) {
            String message = this.killConfig
               .fetchString(pathPrefix + ".Message.Message")
               .replace("%streak%", String.valueOf(streakNumber))
               .replace("%player%", username);

            for (Player local : world.getPlayers()) {
               local.sendMessage(message);
            }
         }

         if (this.killConfig.contains(pathPrefix + ".Commands")) {
            Toolkit.runCommands(p, this.killConfig.getStringList(pathPrefix + ".Commands"), "none", "none");
         }
      }
   }

   public int getStreak(String username) {
      if (!this.kills.containsKey(username)) {
         this.kills.put(username, 0);
      }

      return this.kills.get(username);
   }

   public void resetStreak(Player p) {
      if (this.kills.containsKey(p.getName())) {
         this.runStreakCase("EndStreaks", p);
         this.kills.put(p.getName(), 0);
      }
   }

   public void setStreak(Player p, int streak) {
      this.kills.put(p.getName(), streak);
   }
}
