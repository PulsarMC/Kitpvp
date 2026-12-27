package com.planetgallium.kitpvp.game;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.util.Resources;
import com.planetgallium.kitpvp.util.WorldGuardAPI;
import com.planetgallium.kitpvp.util.WorldGuardFlag;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.entity.Player;

public class Utilities {
   private final Game plugin;
   private final Arena arena;
   private final Resources resources;

   public Utilities(Game plugin, Arena arena) {
      this.plugin = plugin;
      this.arena = arena;
      this.resources = plugin.getResources();
   }

   public String getPlayerLevelPrefix(String username) {
      String playerLevel = String.valueOf(this.arena.getStats().getStat("level", username));
      return this.resources.getLevels().fetchString("Levels.Levels." + playerLevel + ".Prefix").replace("%level%", playerLevel);
   }

   public String addPlaceholdersIfPossible(Player p, String text) {
      if (this.plugin.hasPlaceholderAPI()) {
         text = PlaceholderAPI.setPlaceholders(p, text);
      }

      return this.replaceBuiltInPlaceholdersIfPresent(text, p.getName());
   }

   public String replaceBuiltInPlaceholdersIfPresent(String s, String username) {
      if (s.contains("%streak%")) {
         s = s.replace("%streak%", String.valueOf(this.arena.getKillStreaks().getStreak(username)));
      }

      if (s.contains("%player%")) {
         s = s.replace("%player%", username);
      }

      if (s.contains("%xp%")) {
         s = s.replace("%xp%", String.valueOf(this.arena.getStats().getStat("experience", username)));
      }

      if (s.contains("%level%")) {
         s = s.replace("%level%", String.valueOf(this.arena.getStats().getStat("level", username)));
      }

      if (s.contains("%level_prefix%")) {
         String levelPrefix = this.getPlayerLevelPrefix(username);
         s = s.replace("%level_prefix%", levelPrefix);
      }

      if (s.contains("%max_xp%")) {
         s = s.replace("%max_xp%", String.valueOf(this.arena.getStats().getRegularOrRelativeNeededExperience(username)));
      }

      if (s.contains("%max_level%")) {
         s = s.replace("%max_level%", String.valueOf(this.resources.getLevels().getInt("Levels.Options.Maximum-Level")));
      }

      if (s.contains("%kd%")) {
         s = s.replace("%kd%", String.valueOf(this.arena.getStats().getKDRatio(username)));
      }

      if (s.contains("%kills%")) {
         s = s.replace("%kills%", String.valueOf(this.arena.getStats().getStat("kills", username)));
      }

      if (s.contains("%deaths%")) {
         s = s.replace("%deaths%", String.valueOf(this.arena.getStats().getStat("deaths", username)));
      }

      if (s.contains("%kit%")) {
         if (this.arena.getKits().getKitOfPlayer(username) != null) {
            s = s.replace("%kit%", this.arena.getKits().getKitOfPlayer(username).getName());
         } else {
            s = s.replace("%kit%", "None");
         }
      }

      return s;
   }

   public boolean isCombatActionPermittedInRegion(Player p) {
      if (this.plugin.hasWorldGuard()) {
         if (WorldGuardAPI.getInstance().allows(p, WorldGuardFlag.PVP.getFlag())) {
            return true;
         }

         p.sendMessage(this.resources.getMessages().fetchString("Messages.Error.PVP"));
         return false;
      } else {
         return true;
      }
   }
}
