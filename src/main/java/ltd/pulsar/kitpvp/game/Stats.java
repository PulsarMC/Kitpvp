package ltd.pulsar.kitpvp.game;

import ltd.pulsar.database.TopEntry;
import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.api.PlayerLevelUpEvent;
import ltd.pulsar.kitpvp.util.CacheManager;
import ltd.pulsar.kitpvp.util.PlayerData;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class Stats {
   private final Game plugin;
   private final Infobase database;
   private final Resources resources;
   private final Resource levels;
   private final Leaderboards leaderboards;

   public Stats(Game plugin, Arena arena) {
      this.plugin = plugin;
      this.database = plugin.getDatabase();
      this.resources = plugin.getResources();
      this.levels = plugin.getResources().getLevels();
      this.leaderboards = arena.getLeaderboards();
   }

   public void createPlayer(Player p) {
      CacheManager.getUUIDCache().put(p.getName(), p.getUniqueId().toString());
      this.database.registerPlayerStats(p);
   }

   private boolean isPlayerRegistered(String username) {
      return CacheManager.getStatsCache().containsKey(username) ? true : this.database.isPlayerRegistered(username);
   }

   public double getKDRatio(String username) {
      int deaths = this.getStat("deaths", username);
      if (deaths > 0) {
         double divided = (double)this.getStat("kills", username) / deaths;
         return Toolkit.round(divided, 2);
      } else {
         return 0.0;
      }
   }

   public void removeExperience(String username, int amount) {
      if (this.levels.getBoolean("Levels.Levels.Enabled")) {
         int currentExperience = this.getStat("experience", username);
         this.setStat("experience", username, currentExperience >= amount ? currentExperience - amount : 0);
      }
   }

   public void addExperience(Player p, int experienceToAdd) {
      if (this.levels.getBoolean("Levels.Levels.Enabled")) {
         int currentExperience = this.getStat("experience", p.getName());
         int newExperience = this.applyPossibleXPMultiplier(p, currentExperience + experienceToAdd);
         this.setStat("experience", p.getName(), newExperience);
         if (this.getStat("experience", p.getName()) >= this.getRegularOrRelativeNeededExperience(p.getName())) {
            this.levelUp(p);
            Bukkit.getPluginManager().callEvent(new PlayerLevelUpEvent(p, this.getStat("level", p.getName())));
         }
      }
   }

   private int applyPossibleXPMultiplier(Player p, int experience) {
      double xpMultiplier = Toolkit.getPermissionAmountDouble(p, "kp.xpmultiplier.", 1.0);
      return (int)(experience * xpMultiplier);
   }

   public void levelUp(Player p) {
      String username = p.getName();
      if (this.getStat("level", username) < this.levels.getInt("Levels.Options.Maximum-Level")) {
         int newLevel = this.getStat("level", username) + 1;
         this.setStat("level", username, newLevel);
         this.setStat("experience", username, 0);
         List<String> levelUpCommands = this.levels.getStringList("Levels.Commands-On-Level-Up");
         Toolkit.runCommands(p, levelUpCommands, "%level%", String.valueOf(newLevel));
         if (this.levels.contains("Levels.Levels." + newLevel + ".Commands")) {
            List<String> commandsList = this.levels.getStringList("Levels.Levels." + newLevel + ".Commands");
            Toolkit.runCommands(p, commandsList, "%level%", String.valueOf(newLevel));
         }

         p.sendMessage(this.resources.getMessages().fetchString("Messages.Other.Level").replace("%level%", String.valueOf(newLevel)));
         Toolkit.playSoundToPlayer(p, "ENTITY_PLAYER_LEVELUP", 1);
      } else {
         this.setStat("experience", username, 0);
      }
   }

   public void addToStat(String identifier, String username, int amount) {
      int updatedAmount = this.getStat(identifier, username) + amount;
      this.setStat(identifier, username, updatedAmount);
   }

   public void setStat(String identifier, String username, int data) {
      if (this.isPlayerRegistered(username)) {
         this.getOrCreateStatsCache(username).setData(identifier, data);
         this.leaderboards.updateRankings(identifier, new TopEntry(username, data));
      }
   }

   public void pushCachedStatsToDatabase(final String username, final boolean removeFromCacheAfter) {
      (new BukkitRunnable() {
         public void run() {
            if (CacheManager.getStatsCache().containsKey(username)) {
               Stats.this.database.setStatsData(username, Stats.this.getOrCreateStatsCache(username));
               if (removeFromCacheAfter) {
                  CacheManager.getStatsCache().remove(username);
               }
            }
         }
      }).runTaskAsynchronously(this.plugin);
   }

   public int getStat(String identifier, String username) {
      return !this.isPlayerRegistered(username) ? -1 : this.getOrCreateStatsCache(username).getData(identifier);
   }

   /** Stat value for display; players without a stats record yet are shown their starting value. */
   public int getDisplayStat(String identifier, String username) {
      int value = this.getStat(identifier, username);
      if (value >= 0) {
         return value;
      }

      return identifier.equals("level") ? this.levels.getInt("Levels.Options.Minimum-Level") : 0;
   }

   public PlayerData getOrCreateStatsCache(String username) {
      PlayerData cached = CacheManager.getStatsCache().get(username);
      if (cached != null) {
         return cached;
      }

      if (!this.database.isPlayerRegistered(username)) {
         return new PlayerData(-1, -1, -1, -1);
      }

      // Placeholders are requested off the main thread, so never overwrite an entry added meanwhile
      PlayerData loaded = this.database.getStatsData(username);
      PlayerData existing = CacheManager.getStatsCache().putIfAbsent(username, loaded);
      return existing != null ? existing : loaded;
   }

   public int getRegularOrRelativeNeededExperience(String username) {
      int level = this.getStat("level", username);
      return this.levels.contains("Levels.Levels." + level + ".Experience-To-Level-Up")
         ? this.levels.getInt("Levels.Levels." + level + ".Experience-To-Level-Up")
         : this.levels.getInt("Levels.Options.Experience-To-Level-Up");
   }
}
