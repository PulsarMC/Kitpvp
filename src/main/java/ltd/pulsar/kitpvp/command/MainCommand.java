package ltd.pulsar.kitpvp.command;

import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.api.Kit;
import ltd.pulsar.kitpvp.game.Arena;
import ltd.pulsar.kitpvp.util.CacheManager;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;

public class MainCommand implements CommandExecutor, TabCompleter {
   private final List<String> spawnUsers = new ArrayList<>();
   private final Game plugin;
   private final Arena arena;
   private final Resources resources;
   private final Resource config;
   private final Resource messages;

   public MainCommand(Game game) {
      this.plugin = game;
      this.arena = game.getArena();
      this.resources = game.getResources();
      this.config = this.resources.getConfig();
      this.messages = this.resources.getMessages();
   }

   public boolean onCommand(CommandSender sender, Command command, String alias, String[] args) {
      if (args.length == 0) {
         this.executeInfoCommand(sender);
         return true;
      }

      if (args.length == 1) {
         if (this.isCommand(args, sender, "help", null)) {
            this.executeHelpCommand(sender);
            return true;
         }

         if (this.isCommand(args, sender, "reload", "kp.command.reload")) {
            this.executeReloadCommand(sender);
            return true;
         }

         if (this.isCommand(args, sender, "debug", "kp.command.debug")) {
            this.executeDebugCommand(sender);
            return true;
         }

         if (this.isCommand(args, sender, "kits", "kp.command.kits")) {
            this.executeKitsCommand(sender);
            return true;
         }
      } else if (args.length == 2) {
         if (this.isCommand(args, sender, "clear", "kp.command.clear.other")) {
            this.executeClearCommandOther(sender, args);
            return true;
         }

         if (this.isCommand(args, sender, "delete", "kp.command.delete")) {
            this.executeDeleteKitCommand(sender, args);
            return true;
         }

         if (this.isCommand(args, sender, "stats", "kp.command.stats.other")) {
            this.executeStatsCommandOther(sender, args);
            return true;
         }
      } else if (args.length == 3) {
         if (this.isCommand(args, sender, "kit", "kp.command.kit.other")) {
            this.executeKitCommand(sender, args);
            return true;
         }
      } else if (args.length == 4 && this.isCommand(args, sender, "setstats", "kp.command.setstats")) {
         this.executeSetStatsCommand(sender, args);
         return true;
      }

      if (sender instanceof Player) {
         Player p = (Player)sender;
         if (args.length == 1) {
            if (this.isCommand(args, sender, "stats", "kp.command.stats")) {
               this.executeStatsCommandSelf(p);
               return true;
            } else if (this.isCommand(args, sender, "menu", "kp.command.menu")) {
               this.executeMenuCommand(p);
               return true;
            } else if (this.isCommand(args, sender, "spawn", "kp.command.spawn")) {
               this.executeSpawnCommand(p);
               return true;
            } else if (this.isCommand(args, sender, "clear", "kp.command.clear")) {
               this.executeClearCommandSelf(p);
               return true;
            } else if (this.isCommand(args, sender, "addspawn", "kp.command.addspawn")) {
               this.executeAddSpawnCommand(p);
               return true;
            } else if (this.isCommand(args, sender, "delarena", "kp.command.delarena")) {
               this.executeDeleteArenaCommand(p);
               return true;
            } else {
               this.sendUnknownCommand(sender, alias, args);
               return true;
            }
         } else if (args.length == 2) {
            if (this.isCommand(args, sender, "arena", "kp.command.spawn")) {
               this.executeArenaCommand(p, args);
               return true;
            } else if (this.isCommand(args, sender, "preview", "kp.command.preview")) {
               this.executePreviewCommand(p, args);
               return true;
            } else if (this.isCommand(args, sender, "create", "kp.command.create")) {
               this.executeCreateKitCommand(p, args);
               return true;
            } else if (this.isCommand(args, sender, "kit", null)) {
               this.executeKitCommandSelf(p, args);
               return true;
            } else {
               this.sendUnknownCommand(sender, alias, args);
               return true;
            }
         } else {
            this.sendUnknownCommand(sender, alias, args);
            return true;
         }
      } else {
         sender.sendMessage(this.messages.fetchString("Messages.General.Player"));
         return true;
      }
   }

   private void executeInfoCommand(CommandSender sender) {
      sender.sendMessage(Toolkit.translate("&7[&b&lKIT-PVP&7]"));
      sender.sendMessage(Toolkit.translate("&7Version: &b" + this.plugin.getDescription().getVersion()));
      sender.sendMessage(Toolkit.translate("&7Developer: &bCervinakuy"));
      sender.sendMessage(Toolkit.translate("&7Commands: &b/kp help"));
      sender.sendMessage(Toolkit.translate("&7Download: &bbit.ly/KP-Download"));
   }

   private void executeHelpCommand(CommandSender sender) {
      sender.sendMessage(Toolkit.translate("&3&m           &r &b&lKIT-PVP &3Created by Cervinakuy &3&m             "));
      sender.sendMessage(Toolkit.translate(" "));
      sender.sendMessage(Toolkit.translate("&7- &b/kp &7Displays information about KitPvP."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp help &7Displays the help message."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp reload &7Reloads the configuration files."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp debug &7Prints debug information."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp addspawn &7Adds a spawn to an arena."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp arena <arena> &7Teleports you to a different arena."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp delarena &7Removes an arena."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp spawn &7Teleports you to the local arena spawn."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp create <kitName> &7Creates a kit from your inventory."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp delete <kitName> &7Deletes an existing kit."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp preview <kitName> &7Preview the contents of a kit."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp kits &7Lists all available kits."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp kit <kitName> &7Select a kit."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp kit <kitName> <player> &7Attempts to select a kit for a player."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp clear &7Clears your current kit."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp clear <player> &7Clears a kit for a player."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp stats &7View your stats."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp stats <player> &7View the stats of another player."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp menu &7Displays the kits menu."));
      sender.sendMessage(Toolkit.translate("&7- &b/kp setstats <player> <type> <amount> &7Change stats of a player."));
      sender.sendMessage(Toolkit.translate(" "));
      sender.sendMessage(Toolkit.translate("&3&m                                                                               "));
   }

   private void executeReloadCommand(CommandSender sender) {
      this.resources.reload();
      CacheManager.clearCaches();
      this.arena.getAbilities().rebuildCache();
      this.plugin.getKitUnlocks().reload();
      sender.sendMessage(this.messages.fetchString("Messages.Commands.Reload"));
   }

   private void executeDebugCommand(CommandSender sender) {
      List<String> specialPlugins = Arrays.asList("PerWorldPlugins", "AuthMe");
      StringBuilder names = new StringBuilder();

      for (Plugin plugin : Bukkit.getPluginManager().getPlugins()) {
         String pluginName = plugin.getName();
         if (specialPlugins.contains(pluginName) || pluginName.toLowerCase().contains("auth")) {
            names.append("&c");
         }

         names.append(plugin.getName()).append(" ");
      }

      String serverVersion = Bukkit.getBukkitVersion() + " " + (Bukkit.getVersion().contains("Spigot") ? "(Spigot)" : "(Other)");
      String pluginVersion = this.plugin.getDescription().getVersion() + " " + (this.plugin.needsUpdate() ? "&c(Requires Update)" : "&e(Latest Version)");
      String isSpawnSet = this.config.contains("Arenas") ? "&eConfigured" : "&cUnconfigured";
      sender.sendMessage(Toolkit.translate("&7[&b&lKIT-PVP&7] &aServer Version: &7" + serverVersion));
      sender.sendMessage(Toolkit.translate("&7[&b&lKIT-PVP&7] &aPlugin Version: &7" + pluginVersion));
      sender.sendMessage(Toolkit.translate("&7[&b&lKIT-PVP&7] &aSpawn Set: " + isSpawnSet));
      sender.sendMessage(Toolkit.translate("&7[&b&lKIT-PVP&7] &aPlugin List: &7" + names));
   }

   private void executeKitsCommand(CommandSender sender) {
      String message = "";

      for (String kitName : this.resources.getPluginDirectoryFiles("kits", false)) {
         String[] fileName = kitName.split(".yml", 2);
         message = message + fileName[0] + ", ";
      }

      message = message.substring(0, message.length() - 2);
      sender.sendMessage(this.messages.fetchString("Messages.Commands.Kits").replace("%kits%", message));
   }

   private void executeClearCommandOther(CommandSender sender, String[] args) {
      String playerName = args[1];
      Player target = Bukkit.getPlayer(playerName);
      if (target != null && Toolkit.inArena(target)) {
         this.clearKit(target);
         target.sendMessage(this.messages.fetchString("Messages.Commands.Cleared"));
         sender.sendMessage(this.messages.fetchString("Messages.Commands.ClearedOther").replace("%player%", target.getName()));
      } else {
         sender.sendMessage(this.messages.fetchString("Messages.Error.Offline"));
      }
   }

   private void executeDeleteKitCommand(CommandSender sender, String[] args) {
      String kitName = args[1];
      if (this.arena.getKits().isKit(kitName)) {
         this.arena.getKits().deleteKit(kitName);
         sender.sendMessage(this.messages.fetchString("Messages.Commands.Delete").replace("%kit%", kitName));
      } else {
         sender.sendMessage(this.messages.fetchString("Messages.Error.Lost"));
      }
   }

   private void executeStatsCommandOther(CommandSender sender, String[] args) {
      String targetName = args[1];
      if (this.plugin.getDatabase().isPlayerRegistered(targetName)) {
         this.sendStatsMessage(sender, targetName);
      } else {
         sender.sendMessage(this.messages.fetchString("Messages.Error.Offline"));
      }
   }

   private void executeKitCommand(CommandSender sender, String[] args) {
      String kitName = args[1];
      String playerName = args[2];
      Player target = Bukkit.getPlayer(playerName);
      if (target != null && Toolkit.inArena(target)) {
         Kit kitToGive = this.arena.getKits().getKitByName(kitName);
         sender.sendMessage(this.messages.fetchString("Messages.Commands.KitOther").replace("%player%", playerName).replace("%kit%", kitName));
         this.arena.getKits().attemptToGiveKitToPlayer(target, kitToGive);
      } else {
         sender.sendMessage(this.messages.fetchString("Messages.Error.Offline"));
      }
   }

   private void executeSetStatsCommand(CommandSender sender, String[] args) {
      String playerName = args[1];
      String statsIdentifier = args[2];
      String possibleAmount = args[3];
      if (this.isValidStatIdentifier(statsIdentifier, true)) {
         if (possibleAmount == null || possibleAmount.isEmpty() || !possibleAmount.chars().allMatch(Character::isDigit)) {
            sender.sendMessage(this.resources.getMessages().fetchString("Messages.Error.InvalidNumber").replace("%number%", possibleAmount));
            return;
         }

         String playerUUID = this.plugin.getDatabase().usernameToUUID(playerName);
         if (playerUUID == null) {
            sender.sendMessage(this.resources.getMessages().fetchString("Messages.Error.Offline"));
            return;
         }

         int amount = Integer.parseInt(possibleAmount);
         this.arena.getStats().setStat(statsIdentifier, playerName, amount);
         this.arena.getStats().pushCachedStatsToDatabase(playerName, false);
         sender.sendMessage(
            this.resources
               .getMessages()
               .fetchString("Messages.Commands.SetStats")
               .replace("%player%", playerName)
               .replace("%amount%", String.valueOf(amount))
               .replace("%type%", statsIdentifier)
         );
      } else {
         sender.sendMessage(
            this.resources
               .getMessages()
               .fetchString("Messages.Error.InvalidType")
               .replace("%type%", statsIdentifier)
               .replace("%types%", "kills, deaths, level, experience")
         );
      }
   }

   private void executeStatsCommandSelf(Player p) {
      this.sendStatsMessage(p, p.getName());
   }

   private void executeMenuCommand(Player p) {
      this.arena.getMenus().getKitMenu().open(p);
   }

   private void executeSpawnCommand(final Player p) {
      if (!this.config.contains("Arenas." + p.getWorld().getName())) {
         p.sendMessage(this.messages.fetchString("Messages.Error.Arena").replace("%arena%", p.getWorld().getName()));
      } else if (!this.spawnUsers.contains(p.getName())) {
         p.sendMessage(this.messages.fetchString("Messages.Commands.Teleporting"));
         this.spawnUsers.add(p.getName());
         Toolkit.playSoundToPlayer(p, "ENTITY_ITEM_PICKUP", -1);
         final Location beforeLocation = p.getLocation();
         (new BukkitRunnable() {
               public int time = MainCommand.this.config.getInt("Spawn.Time") + 1;

               public void run() {
                  this.time--;
                  if (this.time != 0) {
                     if (p.getGameMode() != GameMode.SPECTATOR) {
                        p.sendMessage(MainCommand.this.messages.fetchString("Messages.Commands.Time").replace("%time%", String.valueOf(this.time)));
                        Toolkit.playSoundToPlayer(p, "BLOCK_NOTE_BLOCK_SNARE", 1);
                        if (beforeLocation.getBlockX() != p.getLocation().getBlockX()
                           || beforeLocation.getBlockY() != p.getLocation().getBlockY()
                           || beforeLocation.getBlockZ() != p.getLocation().getBlockZ()) {
                           p.sendMessage(MainCommand.this.messages.fetchString("Messages.Error.Moved"));
                           MainCommand.this.spawnUsers.remove(p.getName());
                           this.cancel();
                        }
                     } else {
                        MainCommand.this.spawnUsers.remove(p.getName());
                        this.cancel();
                     }
                  } else {
                     p.sendMessage(MainCommand.this.messages.fetchString("Messages.Commands.Teleport"));
                     MainCommand.this.arena.toSpawn(p, p.getWorld().getName());
                     if (MainCommand.this.config.getBoolean("Arena.ClearKitOnCommandSpawn")) {
                        MainCommand.this.clearKit(p);
                     }

                     MainCommand.this.spawnUsers.remove(p.getName());
                     Toolkit.playSoundToPlayer(p, "ENTITY_ENDERMAN_TELEPORT", 1);
                     this.cancel();
                  }
               }
            })
            .runTaskTimer(this.plugin, 0L, 20L);
      }
   }

   private void executeClearCommandSelf(Player p) {
      this.clearKit(p);
      p.sendMessage(this.messages.fetchString("Messages.Commands.Cleared"));
   }

   private void executeAddSpawnCommand(Player p) {
      String arenaName = p.getWorld().getName();
      int spawnNumber = Toolkit.getNextAvailable(this.config, "Arenas." + arenaName, 1000, false, 1);
      Toolkit.saveLocationToResource(this.config, "Arenas." + arenaName + "." + spawnNumber, p.getLocation());
      p.sendMessage(this.messages.fetchString("Messages.Commands.Added").replace("%number%", String.valueOf(spawnNumber)).replace("%arena%", arenaName));
      Toolkit.playSoundToPlayer(p, "ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR", 1);
   }

   private void executeDeleteArenaCommand(Player p) {
      String arenaName = p.getWorld().getName();
      if (this.config.contains("Arenas." + arenaName)) {
         this.config.set("Arenas." + arenaName, null);
         this.plugin.saveConfig();
         p.sendMessage(this.messages.fetchString("Messages.Commands.Removed").replace("%arena%", arenaName));
         Toolkit.playSoundToPlayer(p, "ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR", 1);
      } else {
         p.sendMessage(this.messages.fetchString("Messages.Error.Arena"));
      }
   }

   private void executeArenaCommand(Player p, String[] args) {
      String arenaName = args[1];
      if (this.resources.getConfig().getBoolean("Arena.PreventArenaSignUseWithKit") && this.arena.getKits().playerHasKit(p.getName())) {
         p.sendMessage(this.messages.fetchString("Messages.Error.KitInvalid"));
      } else {
         this.arena.toSpawn(p, arenaName);
      }
   }

   private void executePreviewCommand(Player p, String[] args) {
      String kitName = args[1];
      if (this.arena.getKits().isKit(kitName)) {
         Kit kitToPreview = this.arena.getKits().getKitByName(kitName);
         this.arena.getMenus().getPreviewMenu().open(p, kitToPreview, this.resources);
      } else {
         p.sendMessage(this.messages.fetchString("Messages.Error.Lost"));
      }
   }

   private void executeCreateKitCommand(Player p, String[] args) {
      String kitName = args[1];
      if (!this.validateKitName(kitName)) {
         p.sendMessage(this.messages.fetchString("Messages.Error.InvalidKitName"));
      } else {
         if (!this.arena.getKits().isKit(kitName)) {
            this.arena.getKits().createKit(p, kitName);
            p.sendMessage(this.messages.fetchString("Messages.Commands.Create").replace("%kit%", kitName));
         } else {
            p.sendMessage(this.messages.fetchString("Messages.Error.Exists"));
         }
      }
   }

   private void executeKitCommandSelf(Player p, String[] args) {
      if (Toolkit.inArena(p)) {
         String kitName = args[1];
         Kit kitToGive = this.arena.getKits().getKitByName(kitName);
         this.arena.getKits().attemptToGiveKitToPlayer(p, kitToGive);
      } else {
         p.sendMessage(this.messages.fetchString("Messages.Error.Location"));
      }
   }

   private boolean hasPermission(CommandSender sender, String permission) {
      if (sender.hasPermission(permission)) {
         return true;
      }

      sender.sendMessage(this.messages.fetchString("Messages.General.Permission").replace("%permission%", permission));
      return false;
   }

   private void clearKit(Player p) {
      CacheManager.getPotionSwitcherUsers().remove(p.getName());
      p.getInventory().setArmorContents(null);
      p.getInventory().clear();
      Toolkit.setMaxHealth(p, 20);
      p.setHealth(20.0);

      for (PotionEffect effect : p.getActivePotionEffects()) {
         p.removePotionEffect(effect.getType());
      }

      if (this.config.getBoolean("Arena.GiveItemsOnClear")) {
         this.arena.giveArenaItems(p);
      }

      this.arena.getKits().resetPlayerKit(p.getName());
   }

   private void sendStatsMessage(CommandSender receiver, String username) {
      for (String line : this.messages.getStringList("Messages.Stats.Message")) {
         receiver.sendMessage(this.arena.getUtilities().replaceBuiltInPlaceholdersIfPresent(line, username));
      }
   }

   private boolean validateKitName(String possibleKitName) {
      return !possibleKitName.contains("-") && !possibleKitName.contains("+");
   }

   private boolean isCommand(String[] args, CommandSender sender, String arg0, String permission) {
      return !args[0].equalsIgnoreCase(arg0) ? false : permission == null || this.hasPermission(sender, permission);
   }

   private void sendUnknownCommand(CommandSender sender, String alias, String[] args) {
      StringBuilder unknownCommand = new StringBuilder();

      for (String arg : args) {
         unknownCommand.append(arg).append(" ");
      }

      sender.sendMessage(Toolkit.translate("%prefix% &cUnknown command: /" + alias + " " + unknownCommand));
   }

   private boolean isValidStatIdentifier(String identifierToValidate, boolean includeExperience) {
      return identifierToValidate.equalsIgnoreCase("kills")
         || identifierToValidate.equalsIgnoreCase("deaths")
         || identifierToValidate.equalsIgnoreCase("level")
         || includeExperience && identifierToValidate.equalsIgnoreCase("experience");
   }

   @Override
   public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
      List<String> suggestions = new ArrayList<>();
      if (args.length == 1) {
         suggestions.add("help");
         suggestions.add("kit");
         if (sender.hasPermission("kp.command.kits")) suggestions.add("kits");
         if (sender.hasPermission("kp.command.menu")) suggestions.add("menu");
         if (sender.hasPermission("kp.command.preview")) suggestions.add("preview");
         if (sender.hasPermission("kp.command.spawn")) {
            suggestions.add("arena");
            suggestions.add("spawn");
         }
         if (sender.hasPermission("kp.command.stats") || sender.hasPermission("kp.command.stats.other")) suggestions.add("stats");
         if (sender.hasPermission("kp.command.clear") || sender.hasPermission("kp.command.clear.other")) suggestions.add("clear");
         if (sender.hasPermission("kp.command.reload")) suggestions.add("reload");
         if (sender.hasPermission("kp.command.debug")) suggestions.add("debug");
         if (sender.hasPermission("kp.command.create")) suggestions.add("create");
         if (sender.hasPermission("kp.command.delete")) suggestions.add("delete");
         if (sender.hasPermission("kp.command.addspawn")) suggestions.add("addspawn");
         if (sender.hasPermission("kp.command.delarena")) suggestions.add("delarena");
         if (sender.hasPermission("kp.command.setstats")) suggestions.add("setstats");
         return filterPrefix(suggestions, args[0]);
      }

      String sub = args[0].toLowerCase();
      if (args.length == 2) {
         switch (sub) {
            case "arena":
               if (sender.hasPermission("kp.command.spawn") && this.config.contains("Arenas")) {
                  ConfigurationSection arenas = this.config.getConfigurationSection("Arenas");
                  if (arenas != null) {
                     suggestions.addAll(arenas.getKeys(false));
                  }
               }
               break;
            case "kit":
               for (String kitName : this.resources.getPluginDirectoryFiles("kits", false)) {
                  Resource kitRes = this.resources.getKit(kitName);
                  String perm = kitRes != null ? kitRes.fetchString("Kit.Permission") : null;
                  if (perm == null || perm.isEmpty() || sender.hasPermission(perm) || this.plugin.getKitUnlocks().requiresUnlock(kitName)) {
                     suggestions.add(kitName);
                  }
               }
               break;
            case "preview":
               if (sender.hasPermission("kp.command.preview")) {
                  suggestions.addAll(this.resources.getPluginDirectoryFiles("kits", false));
               }
               break;
            case "delete":
               if (sender.hasPermission("kp.command.delete")) {
                  suggestions.addAll(this.resources.getPluginDirectoryFiles("kits", false));
               }
               break;
            case "clear":
               if (sender.hasPermission("kp.command.clear.other")) {
                  addOnlinePlayers(suggestions);
               }
               break;
            case "stats":
               if (sender.hasPermission("kp.command.stats.other")) {
                  addOnlinePlayers(suggestions);
               }
               break;
            case "setstats":
               if (sender.hasPermission("kp.command.setstats")) {
                  addOnlinePlayers(suggestions);
               }
               break;
            default:
               break;
         }
         return filterPrefix(suggestions, args[1]);
      }

      if (args.length == 3) {
         if (sub.equals("kit") && sender.hasPermission("kp.command.kit.other")) {
            addOnlinePlayers(suggestions);
         } else if (sub.equals("setstats") && sender.hasPermission("kp.command.setstats")) {
            suggestions.addAll(Arrays.asList("kills", "deaths", "level", "experience"));
         }
         return filterPrefix(suggestions, args[2]);
      }

      return Collections.emptyList();
   }

   private static void addOnlinePlayers(List<String> target) {
      for (Player p : Bukkit.getOnlinePlayers()) {
         target.add(p.getName());
      }
   }

   private static List<String> filterPrefix(List<String> candidates, String input) {
      String lower = input == null ? "" : input.toLowerCase();
      List<String> matches = new ArrayList<>();
      for (String candidate : candidates) {
         if (candidate.toLowerCase().startsWith(lower)) {
            matches.add(candidate);
         }
      }
      Collections.sort(matches, String.CASE_INSENSITIVE_ORDER);
      return matches;
   }
}
