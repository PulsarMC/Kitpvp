package ltd.pulsar.kitpvp.util;

import ltd.pulsar.database.TopEntry;
import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.economy.Credits;
import ltd.pulsar.kitpvp.game.Arena;
import java.util.HashMap;
import java.util.Map;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class Placeholders extends PlaceholderExpansion {
   private final Game plugin;
   private final Arena arena;
   private final Map<String, String> placeholderAPItoBuiltIn;

   public Placeholders(Game plugin) {
      this.plugin = plugin;
      this.arena = plugin.getArena();
      this.placeholderAPItoBuiltIn = new HashMap<>();
      this.placeholderAPItoBuiltIn.put("stats_kills", "%kills%");
      this.placeholderAPItoBuiltIn.put("stats_deaths", "%deaths%");
      this.placeholderAPItoBuiltIn.put("stats_kd", "%kd%");
      this.placeholderAPItoBuiltIn.put("stats_experience", "%xp%");
      this.placeholderAPItoBuiltIn.put("stats_level", "%level%");
      this.placeholderAPItoBuiltIn.put("player_killstreak", "%streak%");
      this.placeholderAPItoBuiltIn.put("player_kit", "%kit%");
      this.placeholderAPItoBuiltIn.put("max_level", "%max_level%");
      this.placeholderAPItoBuiltIn.put("max_xp", "%max_xp%");
      this.placeholderAPItoBuiltIn.put("level_prefix", "%level_prefix%");
   }

   public String onPlaceholderRequest(Player p, @NotNull String identifier) {
      if (p != null && identifier.equals("bounty")) {
         return String.valueOf(this.plugin.getBounties().getBounty(p));
      } else if (p != null && identifier.equals("credits")) {
         return Credits.format(Math.floor(Credits.getBalance(p)));
      } else if (identifier.contains("top")) {
         return this.handleLeaderboardPlaceholder(identifier);
      } else {
         return p != null ? this.translatePlaceholderAPIPlaceholders(identifier, p.getName()) : null;
      }
   }

   private String handleLeaderboardPlaceholder(String identifier) {
      String[] queries = identifier.split("_");
      String topType = queries[1];
      String topIdentifier = queries[2];
      String possibleTopValue = queries[3];
      int topValue = 1;
      if (possibleTopValue != null && !possibleTopValue.isEmpty() && possibleTopValue.chars().allMatch(Character::isDigit)) {
         topValue = Integer.parseInt(possibleTopValue);
      } else {
         Toolkit.printToConsole("%prefix% &cFailed to properly parse placeholder, expected number but received: " + possibleTopValue);
      }

      TopEntry entry = this.arena.getLeaderboards().getTopN(topType, topValue);
      boolean isUsernamePlaceholder = topIdentifier.equals("player");
      return isUsernamePlaceholder ? entry.getIdentifier() : String.valueOf(entry.getValue());
   }

   public String translatePlaceholderAPIPlaceholders(String placeholderAPIIdentifier, String username) {
      if (this.placeholderAPItoBuiltIn.containsKey(placeholderAPIIdentifier)) {
         String toBuiltInPlaceholder = this.placeholderAPItoBuiltIn.get(placeholderAPIIdentifier);
         return this.arena.getUtilities().replaceBuiltInPlaceholdersIfPresent(toBuiltInPlaceholder, username);
      } else {
         Toolkit.printToConsole(String.format("&7[&b&lKIT-PVP&7] &cUnknown placeholder identifier [%s]. Please see plugin page.", placeholderAPIIdentifier));
         return "invalid-placeholder";
      }
   }

   public boolean canRegister() {
      return true;
   }

   @NotNull
   public String getAuthor() {
      return "Cervinakuy";
   }

   @NotNull
   public String getIdentifier() {
      return "kitpvp";
   }

   @NotNull
   public String getVersion() {
      return "1.0.0";
   }
}
