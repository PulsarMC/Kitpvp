package ltd.pulsar.kitpvp.util;

import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.api.Ability;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Resources {
   private final Game plugin;
   private final Map<String, Resource> kitToResource;
   private final Map<String, Resource> abilityToResource;
   private final Resource config;
   private final Resource abilities;
   private final Resource killstreaks;
   private final Resource levels;
   private final Resource menu;
   private final Resource messages;
   private final Resource scoreboard;
   private final Resource signs;
   private final Resource sumo;

   public Resources(Game plugin) {
      this.plugin = plugin;
      this.kitToResource = new HashMap<>();
      this.abilityToResource = new HashMap<>();
      Toolkit.printToConsole("&7[&b&lKIT-PVP&7] &7Loading configuration files...");
      this.config = new Resource(plugin, "config.yml");
      this.abilities = new Resource(plugin, "abilities.yml");
      this.killstreaks = new Resource(plugin, "killstreaks.yml");
      this.levels = new Resource(plugin, "levels.yml");
      this.menu = new Resource(plugin, "menu.yml");
      this.messages = new Resource(plugin, "messages.yml");
      this.scoreboard = new Resource(plugin, "scoreboard.yml");
      this.signs = new Resource(plugin, "signs.yml");
      this.sumo = new Resource(plugin, "sumo.yml");
      if (!plugin.getDataFolder().exists()) {
         this.kitToResource.put("Archer.yml", new Resource(plugin, "kits/Archer.yml"));
         this.kitToResource.put("Berserker.yml", new Resource(plugin, "kits/Berserker.yml"));
         this.kitToResource.put("Bomber.yml", new Resource(plugin, "kits/Bomber.yml"));
         this.kitToResource.put("Example.yml", new Resource(plugin, "kits/Example.yml"));
         this.kitToResource.put("Fighter.yml", new Resource(plugin, "kits/Fighter.yml"));
         this.kitToResource.put("Frostbite.yml", new Resource(plugin, "kits/Frostbite.yml"));
         this.kitToResource.put("Kangaroo.yml", new Resource(plugin, "kits/Kangaroo.yml"));
         this.kitToResource.put("Marksman.yml", new Resource(plugin, "kits/Marksman.yml"));
         this.kitToResource.put("Ninja.yml", new Resource(plugin, "kits/Ninja.yml"));
         this.kitToResource.put("Paladin.yml", new Resource(plugin, "kits/Paladin.yml"));
         this.kitToResource.put("Phantom.yml", new Resource(plugin, "kits/Phantom.yml"));
         this.kitToResource.put("Poseidon.yml", new Resource(plugin, "kits/Poseidon.yml"));
         this.kitToResource.put("Pyromancer.yml", new Resource(plugin, "kits/Pyromancer.yml"));
         this.kitToResource.put("Rhino.yml", new Resource(plugin, "kits/Rhino.yml"));
         this.kitToResource.put("Soldier.yml", new Resource(plugin, "kits/Soldier.yml"));
         this.kitToResource.put("Tank.yml", new Resource(plugin, "kits/Tank.yml"));
         this.kitToResource.put("Thunderbolt.yml", new Resource(plugin, "kits/Thunderbolt.yml"));
         this.kitToResource.put("Trickster.yml", new Resource(plugin, "kits/Trickster.yml"));
         this.kitToResource.put("Vampire.yml", new Resource(plugin, "kits/Vampire.yml"));
         this.kitToResource.put("Warlock.yml", new Resource(plugin, "kits/Warlock.yml"));
         this.kitToResource.put("Warper.yml", new Resource(plugin, "kits/Warper.yml"));
         this.kitToResource.put("Witch.yml", new Resource(plugin, "kits/Witch.yml"));
         this.abilityToResource.put("Bloodlust.yml", new Resource(plugin, "abilities/Bloodlust.yml"));
         this.abilityToResource.put("DivineShield.yml", new Resource(plugin, "abilities/DivineShield.yml"));
         this.abilityToResource.put("EagleEye.yml", new Resource(plugin, "abilities/EagleEye.yml"));
         this.abilityToResource.put("ExampleAbility.yml", new Resource(plugin, "abilities/ExampleAbility.yml"));
         this.abilityToResource.put("ExampleAbility2.yml", new Resource(plugin, "abilities/ExampleAbility2.yml"));
         this.abilityToResource.put("GlacialArmor.yml", new Resource(plugin, "abilities/GlacialArmor.yml"));
         this.abilityToResource.put("HealthPack.yml", new Resource(plugin, "abilities/HealthPack.yml"));
         this.abilityToResource.put("InfernoNova.yml", new Resource(plugin, "abilities/InfernoNova.yml"));
         this.abilityToResource.put("ShadowDash.yml", new Resource(plugin, "abilities/ShadowDash.yml"));
         this.abilityToResource.put("SoulSurge.yml", new Resource(plugin, "abilities/SoulSurge.yml"));
         this.abilityToResource.put("SpeedBoost.yml", new Resource(plugin, "abilities/SpeedBoost.yml"));
         this.abilityToResource.put("Stampede.yml", new Resource(plugin, "abilities/Stampede.yml"));
         this.abilityToResource.put("TidalSurge.yml", new Resource(plugin, "abilities/TidalSurge.yml"));
      }

      Toolkit.printToConsole("&7[&b&lKIT-PVP&7] &7Loading kit files...");
      this.load();
   }

   public void load() {
      this.config.load();
      this.abilities.load();
      this.killstreaks.load();
      this.levels.load();
      this.menu.load();
      this.messages.load();
      this.scoreboard.load();
      this.signs.load();
      this.sumo.load();
      this.messages.addCopyDefaultExemption("Messages.Stats.Message");
      this.messages.copyDefaults();
      this.menu.addCopyDefaultExemption("Menu.Items");
      this.menu.copyDefaults();
      this.levels.addCopyDefaultExemption("Levels.Levels.10.Commands");
      this.levels.addCopyDefaultExemption("Levels.Levels.10.Experience-To-Level-Up");
      this.levels.copyDefaults();
      this.scoreboard.addCopyDefaultExemption("Scoreboard.Lines");
      this.scoreboard.copyDefaults();
      this.config.addCopyDefaultExemption("Items.Kits.Commands");
      this.config.addCopyDefaultExemption("Items.Leave.Commands");
      this.config.addCopyDefaultExemption("Arenas");
      this.config.copyDefaults();
      this.abilities.copyDefaults();
      this.signs.copyDefaults();
      this.sumo.addCopyDefaultExemption("Sumo.WinRewardCommands");
      this.sumo.copyDefaults();

      for (String fileName : this.getPluginDirectoryFiles("kits", true)) {
         if (!this.kitToResource.containsKey(fileName) && !fileName.startsWith(".")) {
            this.kitToResource.put(fileName, new Resource(this.plugin, "kits/" + fileName));
         }
      }

      for (String fileName : this.getPluginDirectoryFiles("abilities", true)) {
         if (!this.abilityToResource.containsKey(fileName) && !fileName.startsWith(".")) {
            this.abilityToResource.put(fileName, new Resource(this.plugin, "abilities/" + fileName));
         }
      }

      this.kitToResource.values().forEach(Resource::load);
      this.abilityToResource.values().forEach(Resource::load);
   }

   public void reload() {
      this.load();
   }

   public void addResource(String fileName, Resource resource) {
      this.kitToResource.put(fileName, resource);
      this.kitToResource.get(fileName).load();
   }

   public void removeResource(String fileName) {
      this.kitToResource.get(fileName).getFile().delete();
      this.kitToResource.remove(fileName);
   }

   public void addAbilityResource(Ability ability) {
      String abilityName = ability.getName();
      Resource abilityResource = new Resource(this.plugin, "abilities/" + abilityName + ".yml");
      ability.toResource(abilityResource);
      this.abilityToResource.put(abilityName, abilityResource);
      this.abilityToResource.get(abilityName).load();
   }

   public Resource getKit(String kitName) {
      return this.kitToResource.containsKey(kitName + ".yml") ? this.kitToResource.get(kitName + ".yml") : null;
   }

   public List<String> getPluginDirectoryFiles(String directoryName, boolean withFileEndings) {
      File folder = new File(this.plugin.getDataFolder().getAbsolutePath() + "/" + directoryName);
      List<String> fileList = new ArrayList<>();
      if (folder.exists() && folder.list() != null) {
         for (String fileName : folder.list()) {
            fileList.add(withFileEndings ? fileName : fileName.split(".yml")[0]);
         }
      }

      return fileList;
   }

   public Resource getConfig() {
      return this.config;
   }

   public Resource getAbilities() {
      return this.abilities;
   }

   public Resource getKillStreaks() {
      return this.killstreaks;
   }

   public Resource getLevels() {
      return this.levels;
   }

   public Resource getMenu() {
      return this.menu;
   }

   public Resource getMessages() {
      return this.messages;
   }

   public Resource getScoreboard() {
      return this.scoreboard;
   }

   public Resource getSigns() {
      return this.signs;
   }

   public Resource getSumo() {
      return this.sumo;
   }

   public Collection<Resource> getAbilityResources() {
      return this.abilityToResource.values();
   }
}
