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
   private final Resource credits;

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
      this.credits = new Resource(plugin, "credits.yml");
      if (!plugin.getDataFolder().exists()) {
         this.kitToResource.put("Alchemist.yml", new Resource(plugin, "kits/Alchemist.yml"));
         this.kitToResource.put("Arachnid.yml", new Resource(plugin, "kits/Arachnid.yml"));
         this.kitToResource.put("Archer.yml", new Resource(plugin, "kits/Archer.yml"));
         this.kitToResource.put("Assassin.yml", new Resource(plugin, "kits/Assassin.yml"));
         this.kitToResource.put("Beastmaster.yml", new Resource(plugin, "kits/Beastmaster.yml"));
         this.kitToResource.put("Beekeeper.yml", new Resource(plugin, "kits/Beekeeper.yml"));
         this.kitToResource.put("Berserker.yml", new Resource(plugin, "kits/Berserker.yml"));
         this.kitToResource.put("Bomber.yml", new Resource(plugin, "kits/Bomber.yml"));
         this.kitToResource.put("Brawler.yml", new Resource(plugin, "kits/Brawler.yml"));
         this.kitToResource.put("Cavalier.yml", new Resource(plugin, "kits/Cavalier.yml"));
         this.kitToResource.put("Chronomancer.yml", new Resource(plugin, "kits/Chronomancer.yml"));
         this.kitToResource.put("Copperguard.yml", new Resource(plugin, "kits/Copperguard.yml"));
         this.kitToResource.put("DeathKnight.yml", new Resource(plugin, "kits/DeathKnight.yml"));
         this.kitToResource.put("Dragoon.yml", new Resource(plugin, "kits/Dragoon.yml"));
         this.kitToResource.put("Evoker.yml", new Resource(plugin, "kits/Evoker.yml"));
         this.kitToResource.put("Example.yml", new Resource(plugin, "kits/Example.yml"));
         this.kitToResource.put("Fighter.yml", new Resource(plugin, "kits/Fighter.yml"));
         this.kitToResource.put("Frostbite.yml", new Resource(plugin, "kits/Frostbite.yml"));
         this.kitToResource.put("Frostcaller.yml", new Resource(plugin, "kits/Frostcaller.yml"));
         this.kitToResource.put("Gladiator.yml", new Resource(plugin, "kits/Gladiator.yml"));
         this.kitToResource.put("Golemist.yml", new Resource(plugin, "kits/Golemist.yml"));
         this.kitToResource.put("HoglinTamer.yml", new Resource(plugin, "kits/HoglinTamer.yml"));
         this.kitToResource.put("Hoplite.yml", new Resource(plugin, "kits/Hoplite.yml"));
         this.kitToResource.put("Joust.yml", new Resource(plugin, "kits/Joust.yml"));
         this.kitToResource.put("Kangaroo.yml", new Resource(plugin, "kits/Kangaroo.yml"));
         this.kitToResource.put("Lancer.yml", new Resource(plugin, "kits/Lancer.yml"));
         this.kitToResource.put("MagmaLord.yml", new Resource(plugin, "kits/MagmaLord.yml"));
         this.kitToResource.put("Marksman.yml", new Resource(plugin, "kits/Marksman.yml"));
         this.kitToResource.put("Necromancer.yml", new Resource(plugin, "kits/Necromancer.yml"));
         this.kitToResource.put("NetherRider.yml", new Resource(plugin, "kits/NetherRider.yml"));
         this.kitToResource.put("Nightmare.yml", new Resource(plugin, "kits/Nightmare.yml"));
         this.kitToResource.put("Ninja.yml", new Resource(plugin, "kits/Ninja.yml"));
         this.kitToResource.put("Nomad.yml", new Resource(plugin, "kits/Nomad.yml"));
         this.kitToResource.put("Outrider.yml", new Resource(plugin, "kits/Outrider.yml"));
         this.kitToResource.put("Paladin.yml", new Resource(plugin, "kits/Paladin.yml"));
         this.kitToResource.put("PaleStalker.yml", new Resource(plugin, "kits/PaleStalker.yml"));
         this.kitToResource.put("Phantom.yml", new Resource(plugin, "kits/Phantom.yml"));
         this.kitToResource.put("PiglinBrute.yml", new Resource(plugin, "kits/PiglinBrute.yml"));
         this.kitToResource.put("PlagueRider.yml", new Resource(plugin, "kits/PlagueRider.yml"));
         this.kitToResource.put("Poseidon.yml", new Resource(plugin, "kits/Poseidon.yml"));
         this.kitToResource.put("PyroSummoner.yml", new Resource(plugin, "kits/PyroSummoner.yml"));
         this.kitToResource.put("Pyromancer.yml", new Resource(plugin, "kits/Pyromancer.yml"));
         this.kitToResource.put("RavagerKnight.yml", new Resource(plugin, "kits/RavagerKnight.yml"));
         this.kitToResource.put("Rhino.yml", new Resource(plugin, "kits/Rhino.yml"));
         this.kitToResource.put("RoyalGuard.yml", new Resource(plugin, "kits/RoyalGuard.yml"));
         this.kitToResource.put("SkyRider.yml", new Resource(plugin, "kits/SkyRider.yml"));
         this.kitToResource.put("SlimeKing.yml", new Resource(plugin, "kits/SlimeKing.yml"));
         this.kitToResource.put("Sniper.yml", new Resource(plugin, "kits/Sniper.yml"));
         this.kitToResource.put("Soldier.yml", new Resource(plugin, "kits/Soldier.yml"));
         this.kitToResource.put("Spartan.yml", new Resource(plugin, "kits/Spartan.yml"));
         this.kitToResource.put("SwampWitch.yml", new Resource(plugin, "kits/SwampWitch.yml"));
         this.kitToResource.put("SwarmLord.yml", new Resource(plugin, "kits/SwarmLord.yml"));
         this.kitToResource.put("Tank.yml", new Resource(plugin, "kits/Tank.yml"));
         this.kitToResource.put("Tempest.yml", new Resource(plugin, "kits/Tempest.yml"));
         this.kitToResource.put("Thunderbolt.yml", new Resource(plugin, "kits/Thunderbolt.yml"));
         this.kitToResource.put("TideRider.yml", new Resource(plugin, "kits/TideRider.yml"));
         this.kitToResource.put("Trickster.yml", new Resource(plugin, "kits/Trickster.yml"));
         this.kitToResource.put("Valkyrie.yml", new Resource(plugin, "kits/Valkyrie.yml"));
         this.kitToResource.put("Vampire.yml", new Resource(plugin, "kits/Vampire.yml"));
         this.kitToResource.put("Warlock.yml", new Resource(plugin, "kits/Warlock.yml"));
         this.kitToResource.put("Warper.yml", new Resource(plugin, "kits/Warper.yml"));
         this.kitToResource.put("Windcaller.yml", new Resource(plugin, "kits/Windcaller.yml"));
         this.kitToResource.put("Witch.yml", new Resource(plugin, "kits/Witch.yml"));
         this.kitToResource.put("Witherborn.yml", new Resource(plugin, "kits/Witherborn.yml"));
         this.abilityToResource.put("AbyssalNautilus.yml", new Resource(plugin, "abilities/AbyssalNautilus.yml"));
         this.abilityToResource.put("Adrenaline.yml", new Resource(plugin, "abilities/Adrenaline.yml"));
         this.abilityToResource.put("AngrySwarm.yml", new Resource(plugin, "abilities/AngrySwarm.yml"));
         this.abilityToResource.put("BattleCry.yml", new Resource(plugin, "abilities/BattleCry.yml"));
         this.abilityToResource.put("BlazeGuard.yml", new Resource(plugin, "abilities/BlazeGuard.yml"));
         this.abilityToResource.put("Bloodlust.yml", new Resource(plugin, "abilities/Bloodlust.yml"));
         this.abilityToResource.put("BoggedArchers.yml", new Resource(plugin, "abilities/BoggedArchers.yml"));
         this.abilityToResource.put("BreezeSpirits.yml", new Resource(plugin, "abilities/BreezeSpirits.yml"));
         this.abilityToResource.put("CavalierMount.yml", new Resource(plugin, "abilities/CavalierMount.yml"));
         this.abilityToResource.put("CopperAutomaton.yml", new Resource(plugin, "abilities/CopperAutomaton.yml"));
         this.abilityToResource.put("CreakingTerror.yml", new Resource(plugin, "abilities/CreakingTerror.yml"));
         this.abilityToResource.put("CrimsonBoars.yml", new Resource(plugin, "abilities/CrimsonBoars.yml"));
         this.abilityToResource.put("DeathSteed.yml", new Resource(plugin, "abilities/DeathSteed.yml"));
         this.abilityToResource.put("DesertCamel.yml", new Resource(plugin, "abilities/DesertCamel.yml"));
         this.abilityToResource.put("DivineShield.yml", new Resource(plugin, "abilities/DivineShield.yml"));
         this.abilityToResource.put("DragonRoar.yml", new Resource(plugin, "abilities/DragonRoar.yml"));
         this.abilityToResource.put("EagleEye.yml", new Resource(plugin, "abilities/EagleEye.yml"));
         this.abilityToResource.put("EagleSight.yml", new Resource(plugin, "abilities/EagleSight.yml"));
         this.abilityToResource.put("ElixirBrew.yml", new Resource(plugin, "abilities/ElixirBrew.yml"));
         this.abilityToResource.put("ExampleAbility.yml", new Resource(plugin, "abilities/ExampleAbility.yml"));
         this.abilityToResource.put("ExampleAbility2.yml", new Resource(plugin, "abilities/ExampleAbility2.yml"));
         this.abilityToResource.put("FrostNova.yml", new Resource(plugin, "abilities/FrostNova.yml"));
         this.abilityToResource.put("FrozenArchers.yml", new Resource(plugin, "abilities/FrozenArchers.yml"));
         this.abilityToResource.put("GlacialArmor.yml", new Resource(plugin, "abilities/GlacialArmor.yml"));
         this.abilityToResource.put("HealthPack.yml", new Resource(plugin, "abilities/HealthPack.yml"));
         this.abilityToResource.put("HexCurse.yml", new Resource(plugin, "abilities/HexCurse.yml"));
         this.abilityToResource.put("HopliteFury.yml", new Resource(plugin, "abilities/HopliteFury.yml"));
         this.abilityToResource.put("HuntersMark.yml", new Resource(plugin, "abilities/HuntersMark.yml"));
         this.abilityToResource.put("InfernoNova.yml", new Resource(plugin, "abilities/InfernoNova.yml"));
         this.abilityToResource.put("IronKnuckles.yml", new Resource(plugin, "abilities/IronKnuckles.yml"));
         this.abilityToResource.put("IronSentinel.yml", new Resource(plugin, "abilities/IronSentinel.yml"));
         this.abilityToResource.put("JoustCharger.yml", new Resource(plugin, "abilities/JoustCharger.yml"));
         this.abilityToResource.put("LancerSteed.yml", new Resource(plugin, "abilities/LancerSteed.yml"));
         this.abilityToResource.put("MagmaPack.yml", new Resource(plugin, "abilities/MagmaPack.yml"));
         this.abilityToResource.put("NetheriteCharger.yml", new Resource(plugin, "abilities/NetheriteCharger.yml"));
         this.abilityToResource.put("PhalanxRally.yml", new Resource(plugin, "abilities/PhalanxRally.yml"));
         this.abilityToResource.put("PhantomFlock.yml", new Resource(plugin, "abilities/PhantomFlock.yml"));
         this.abilityToResource.put("PiglinRaid.yml", new Resource(plugin, "abilities/PiglinRaid.yml"));
         this.abilityToResource.put("PlagueSteed.yml", new Resource(plugin, "abilities/PlagueSteed.yml"));
         this.abilityToResource.put("PolarGuardian.yml", new Resource(plugin, "abilities/PolarGuardian.yml"));
         this.abilityToResource.put("SandRevenants.yml", new Resource(plugin, "abilities/SandRevenants.yml"));
         this.abilityToResource.put("SecondWind.yml", new Resource(plugin, "abilities/SecondWind.yml"));
         this.abilityToResource.put("SeismicSlam.yml", new Resource(plugin, "abilities/SeismicSlam.yml"));
         this.abilityToResource.put("ShadowCloak.yml", new Resource(plugin, "abilities/ShadowCloak.yml"));
         this.abilityToResource.put("ShadowDash.yml", new Resource(plugin, "abilities/ShadowDash.yml"));
         this.abilityToResource.put("SilverfishSurge.yml", new Resource(plugin, "abilities/SilverfishSurge.yml"));
         this.abilityToResource.put("SkyGhast.yml", new Resource(plugin, "abilities/SkyGhast.yml"));
         this.abilityToResource.put("SlimeSquad.yml", new Resource(plugin, "abilities/SlimeSquad.yml"));
         this.abilityToResource.put("SmokeScreen.yml", new Resource(plugin, "abilities/SmokeScreen.yml"));
         this.abilityToResource.put("SoulSurge.yml", new Resource(plugin, "abilities/SoulSurge.yml"));
         this.abilityToResource.put("SpeedBoost.yml", new Resource(plugin, "abilities/SpeedBoost.yml"));
         this.abilityToResource.put("SpiderBrood.yml", new Resource(plugin, "abilities/SpiderBrood.yml"));
         this.abilityToResource.put("Stampede.yml", new Resource(plugin, "abilities/Stampede.yml"));
         this.abilityToResource.put("StoneSkin.yml", new Resource(plugin, "abilities/StoneSkin.yml"));
         this.abilityToResource.put("StormSurge.yml", new Resource(plugin, "abilities/StormSurge.yml"));
         this.abilityToResource.put("SwiftMustang.yml", new Resource(plugin, "abilities/SwiftMustang.yml"));
         this.abilityToResource.put("TidalSurge.yml", new Resource(plugin, "abilities/TidalSurge.yml"));
         this.abilityToResource.put("TimeWarp.yml", new Resource(plugin, "abilities/TimeWarp.yml"));
         this.abilityToResource.put("UndeadHorde.yml", new Resource(plugin, "abilities/UndeadHorde.yml"));
         this.abilityToResource.put("Updraft.yml", new Resource(plugin, "abilities/Updraft.yml"));
         this.abilityToResource.put("ValkyrieLeap.yml", new Resource(plugin, "abilities/ValkyrieLeap.yml"));
         this.abilityToResource.put("VenomCloud.yml", new Resource(plugin, "abilities/VenomCloud.yml"));
         this.abilityToResource.put("VexSwarm.yml", new Resource(plugin, "abilities/VexSwarm.yml"));
         this.abilityToResource.put("WarRavager.yml", new Resource(plugin, "abilities/WarRavager.yml"));
         this.abilityToResource.put("WarStrider.yml", new Resource(plugin, "abilities/WarStrider.yml"));
         this.abilityToResource.put("WitherGuard.yml", new Resource(plugin, "abilities/WitherGuard.yml"));
         this.abilityToResource.put("WolfPack.yml", new Resource(plugin, "abilities/WolfPack.yml"));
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
      this.credits.load();
      this.messages.addCopyDefaultExemption("Messages.Stats.Message");
      this.messages.copyDefaults();
      this.menu.addCopyDefaultExemption("Menu.Items");
      this.menu.addCopyDefaultExemption("Menu.Pages");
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
      this.credits.addCopyDefaultExemption("Unlocks.Prices");
      this.credits.copyDefaults();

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

   public Resource getCredits() {
      return this.credits;
   }

   public Collection<Resource> getAbilityResources() {
      return this.abilityToResource.values();
   }
}
