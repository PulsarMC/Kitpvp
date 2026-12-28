package ltd.pulsar.kitpvp.game;

import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.util.CacheManager;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scoreboard.Scoreboard;

public class Arena {
   private final Game plugin;
   private final Random random;
   private final Resources resources;
   private final Resource config;
   private final Map<String, String> hitCache;
   private final Utilities utilties;
   private final Leaderboards leaderboards;
   private final Stats stats;
   private final Kits kits;
   private final Abilities abilities;
   private final KillStreaks killstreaks;
   private final Cooldowns cooldowns;
   private final Menus menus;

   public Arena(Game plugin, Resources resources) {
      this.plugin = plugin;
      this.random = new Random();
      this.resources = resources;
      this.config = resources.getConfig();
      this.hitCache = new HashMap<>();
      this.utilties = new Utilities(plugin, this);
      this.leaderboards = new Leaderboards(plugin);
      this.stats = new Stats(plugin, this);
      this.kits = new Kits(plugin, this);
      this.abilities = new Abilities(plugin);
      this.killstreaks = new KillStreaks(resources);
      this.cooldowns = new Cooldowns(plugin, this);
      this.menus = new Menus(resources);
   }

   public void addPlayer(Player p, boolean toSpawn, boolean giveItems) {
      this.cooldowns.clearPlayerAbilityCooldowns(p.getName());
      this.kits.resetPlayerKit(p.getName());
      if (this.config.getBoolean("Arena.ResetKillStreakOnLeave")) {
         this.killstreaks.setStreak(p, 0);
      }

      if (this.config.getBoolean("Arena.ClearPotionEffectsOnJoin")) {
         for (PotionEffect effect : p.getActivePotionEffects()) {
            p.removePotionEffect(effect.getType());
         }
      }

      if (p.getFireTicks() > 0) {
         p.setFireTicks(0);
      }

      p.setGameMode(GameMode.ADVENTURE);
      if (this.config.getBoolean("Arena.ResetMaxHealthOnDeath")) {
         Toolkit.setMaxHealth(p, 20);
      }

      if (this.config.getBoolean("Arena.FancyDeath")) {
         p.setHealth(Toolkit.getMaxHealth(p));
      }

      p.setExp(0.0F);
      p.setFoodLevel(20);
      if (giveItems) {
         this.giveArenaItems(p);
      }

      if (toSpawn) {
         this.toSpawn(p, p.getWorld().getName());
      }

      if (this.resources.getScoreboard().getBoolean("Scoreboard.General.Enabled")) {
         this.updateScoreboards(p, false);
      }
   }

   public void removePlayer(Player p) {
      CacheManager.getPlayerAbilityCooldowns(p.getName()).clear();
      CacheManager.getPotionSwitcherUsers().remove(p.getName());
      if (this.plugin.getTemporaryEntityManager() != null) {
         this.plugin.getTemporaryEntityManager().despawnAll(p.getUniqueId());
      }

      for (PotionEffect effect : p.getActivePotionEffects()) {
         p.removePotionEffect(effect.getType());
      }

      this.kits.resetPlayerKit(p.getName());
      if (this.config.getBoolean("Arena.ResetKillStreakOnLeave")) {
         this.getKillStreaks().resetStreak(p);
      }

      p.setExp(0.0F);
      p.setFoodLevel(20);
      if (this.resources.getScoreboard().getBoolean("Scoreboard.General.Enabled")) {
         this.updateScoreboards(p, true);
      }

      this.stats.pushCachedStatsToDatabase(p.getName(), false);
      this.hitCache.remove(p.getName());
   }

   public void deletePlayer(Player p) {
      if (this.config.getBoolean("Arena.ClearInventoryOnLeave")) {
         p.getInventory().clear();
         p.getInventory().setArmorContents(null);
      }

      CacheManager.getPlayerAbilityCooldowns(p.getName()).clear();
      this.hitCache.remove(p.getName());
      this.stats.pushCachedStatsToDatabase(p.getName(), true);
   }

   public void giveArenaItems(Player p) {
      ConfigurationSection items = this.config.getConfigurationSection("Items");

      for (String identifier : items.getKeys(false)) {
         String itemPath = "Items." + identifier;
         if (this.config.getBoolean(itemPath + ".Enabled")) {
            ItemStack item = Toolkit.safeItemStack(this.config.fetchString(itemPath + ".Material"));
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(this.config.fetchString(itemPath + ".Name"));
            meta.setLore(this.config.getStringList(itemPath + ".Lore"));
            item.setItemMeta(meta);
            p.getInventory().setItem(this.config.getInt(itemPath + ".Slot"), item);
         }
      }
   }

   public void toSpawn(Player p, String arenaName) {
      if (this.config.contains("Arenas." + arenaName)) {
         p.teleport(Toolkit.getLocationFromResource(this.config, "Arenas." + arenaName + "." + this.generateRandomArenaSpawn(arenaName)));
      } else {
         p.sendMessage(this.resources.getMessages().fetchString("Messages.Error.Arena").replace("%arena%", arenaName));
      }
   }

   public void updateScoreboards(Player p, boolean hide) {
      Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
      String scoreboardTitle = this.utilties.addPlaceholdersIfPossible(p, this.resources.getScoreboard().fetchString("Scoreboard.General.Title"));
      Infoboard scoreboard = new Infoboard(board, scoreboardTitle);
      if (!hide) {
         for (String line : this.resources.getScoreboard().getStringList("Scoreboard.Lines")) {
            scoreboard.add(this.utilties.addPlaceholdersIfPossible(p, line));
         }
      } else {
         scoreboard.hide();
      }

      scoreboard.update(p);
   }

   public String generateRandomArenaSpawn(String arenaName) {
      ConfigurationSection section = this.config.getConfigurationSection("Arenas." + arenaName);
      List<String> spawnKeys = new ArrayList<>(section.getKeys(false));
      return spawnKeys.get(this.random.nextInt(spawnKeys.size()));
   }

   public Map<String, String> getHitCache() {
      return this.hitCache;
   }

   public Stats getStats() {
      return this.stats;
   }

   public Utilities getUtilities() {
      return this.utilties;
   }

   public Leaderboards getLeaderboards() {
      return this.leaderboards;
   }

   public Kits getKits() {
      return this.kits;
   }

   public Abilities getAbilities() {
      return this.abilities;
   }

   public KillStreaks getKillStreaks() {
      return this.killstreaks;
   }

   public Cooldowns getCooldowns() {
      return this.cooldowns;
   }

   public Menus getMenus() {
      return this.menus;
   }
}
