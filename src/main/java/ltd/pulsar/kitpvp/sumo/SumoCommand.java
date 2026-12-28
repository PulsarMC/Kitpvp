package ltd.pulsar.kitpvp.sumo;

import java.util.ArrayList;
import java.util.List;
import ltd.pulsar.kitpvp.Game;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class SumoCommand implements CommandExecutor, TabCompleter {
   private final Game plugin;
   private final SumoEventManager sumo;

   public SumoCommand(Game plugin, SumoEventManager sumo) {
      this.plugin = plugin;
      this.sumo = sumo;
   }

   private boolean canHost(CommandSender sender) {
      return sender.isOp() || sender.hasPermission("kp.sumo.host") || sender.hasPermission("kp.sumo.admin");
   }

   private boolean isAdmin(CommandSender sender) {
      return sender.isOp() || sender.hasPermission("kp.sumo.admin");
   }

   public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
      if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
         this.sendHelp(sender);
         return true;
      }

      String sub = args[0].toLowerCase();
      switch (sub) {
         case "join":
            if (!(sender instanceof Player)) {
               this.sumo.send(sender, "&cOnly players can join the Sumo event.");
               return true;
            }
            this.sumo.join((Player)sender);
            return true;

         case "leave":
            if (!(sender instanceof Player)) {
               this.sumo.send(sender, "&cOnly players can leave the Sumo event.");
               return true;
            }
            this.sumo.leave((Player)sender);
            return true;

         case "spectate":
         case "spec":
            if (!(sender instanceof Player)) {
               this.sumo.send(sender, "&cOnly players can spectate the Sumo event.");
               return true;
            }
            this.sumo.spectate((Player)sender);
            return true;

         case "status":
         case "info":
            this.sendStatus(sender);
            return true;

         case "host":
         case "start":
            if (!this.canHost(sender)) {
               this.sumo.send(sender, "&cYou don't have permission to host a Sumo event.");
               return true;
            }
            this.sumo.hostEvent(sender);
            return true;

         case "forcestart":
            if (!this.isAdmin(sender)) {
               this.sumo.send(sender, "&cYou don't have permission to force-start Sumo.");
               return true;
            }
            this.sumo.forceStart(sender);
            return true;

         case "stop":
         case "forcestop":
         case "cancel":
            if (!this.isAdmin(sender)) {
               this.sumo.send(sender, "&cYou don't have permission to stop Sumo.");
               return true;
            }
            this.sumo.stopEvent(sender);
            return true;

         case "setlobby":
            return this.handleSetLocation(sender, "Lobby", "Sumo lobby");

         case "setspawn1":
            return this.handleSetLocation(sender, "Spawn1", "Sumo spawn 1");

         case "setspawn2":
            return this.handleSetLocation(sender, "Spawn2", "Sumo spawn 2");

         case "setexit":
            return this.handleSetLocation(sender, "Exit", "Sumo exit");

         case "sety":
            if (!this.isAdmin(sender)) {
               this.sumo.send(sender, "&cYou don't have permission to configure Sumo.");
               return true;
            }
            double targetY;
            if (args.length >= 2) {
               try {
                  targetY = Double.parseDouble(args[1]);
               } catch (NumberFormatException ex) {
                  this.sumo.send(sender, "&cUsage: &f/sumo sety <y>");
                  return true;
               }
            } else if (sender instanceof Player) {
               targetY = ((Player)sender).getLocation().getY() - 0.5;
            } else {
               this.sumo.send(sender, "&cUsage: &f/sumo sety <y>");
               return true;
            }
            this.sumo.setEliminateY(targetY);
            this.sumo.send(sender, "&#60A5FASumo elimination Y set to &f" + (Math.round(targetY * 100.0) / 100.0) + "&#60A5FA.");
            return true;

         case "reload":
            if (!this.isAdmin(sender)) {
               this.sumo.send(sender, "&cYou don't have permission to reload Sumo.");
               return true;
            }
            this.plugin.getResources().getSumo().load();
            this.sumo.send(sender, "&#60A5FAReloaded &fsumo.yml&#60A5FA.");
            return true;

         default:
            this.sendHelp(sender);
            return true;
      }
   }

   private boolean handleSetLocation(CommandSender sender, String key, String label) {
      if (!this.isAdmin(sender)) {
         this.sumo.send(sender, "&cYou don't have permission to configure Sumo.");
         return true;
      }
      if (!(sender instanceof Player)) {
         this.sumo.send(sender, "&cOnly players can set Sumo locations.");
         return true;
      }
      Player p = (Player)sender;
      this.sumo.saveLocation(key, p.getLocation());
      this.sumo.send(
         sender,
         "&#60A5FA" + label + " set to &f"
            + p.getWorld().getName() + " ("
            + String.format("%.1f, %.1f, %.1f", p.getLocation().getX(), p.getLocation().getY(), p.getLocation().getZ())
            + ")&#60A5FA."
      );
      return true;
   }

   private void sendStatus(CommandSender sender) {
      this.sumo.sendRaw(sender, "&#3B82F6&m          &#FFFFFF &#3B82F6&lS&#70A8F9&lU&#C084FC&lM&#9333EA&lO &f&lSTATUS &#9333EA&m          ");
      this.sumo.sendRaw(sender, "&#BFDBFEState: &f" + this.sumo.getState().name());
      this.sumo.sendRaw(sender, "&#BFDBFEFighters: &f" + this.sumo.getParticipantCount() + "/" + this.sumo.getMaxPlayers() + " &7(Spectators: " + this.sumo.getSpectatorCount() + ")");
      if (this.sumo.getState() == SumoEventManager.State.WAITING) {
         this.sumo.sendRaw(sender, "&#E0E7FFStarting in: &f" + this.sumo.getJoinTimeLeft() + "s");
      } else if (this.sumo.getState() == SumoEventManager.State.FIGHTING || this.sumo.getState() == SumoEventManager.State.MATCH_COUNTDOWN) {
         this.sumo.sendRaw(sender, "&#E0E7FFRound: &f" + this.sumo.getRoundNumber());
         this.sumo.sendRaw(sender, "&#E9D5FFCurrent Match: &f" + this.sumo.getCurrentMatchLabel());
      }
      this.sumo.sendRaw(sender, "&#3B82F6&m                                       ");
   }

   private void sendHelp(CommandSender sender) {
      this.sumo.sendRaw(sender, "&#3B82F6&m          &#FFFFFF &#3B82F6&lS&#70A8F9&lU&#C084FC&lM&#9333EA&lO &f&lCOMMANDS &#9333EA&m          ");
      this.sumo.sendRaw(sender, "&#60A5FA/sumo join &7- &fJoin the active Sumo event");
      this.sumo.sendRaw(sender, "&#60A5FA/sumo leave &7- &fLeave or stop spectating Sumo");
      this.sumo.sendRaw(sender, "&#60A5FA/sumo spectate &7- &fSpectate an active Sumo event");
      this.sumo.sendRaw(sender, "&#60A5FA/sumo status &7- &fView current event & match status");
      if (this.canHost(sender)) {
         this.sumo.sendRaw(sender, "&#A5B4FC/sumo host &7- &fStart a new Sumo tournament");
      }
      if (this.isAdmin(sender)) {
         this.sumo.sendRaw(sender, "&#C084FC/sumo forcestart &7- &fStart immediately without waiting");
         this.sumo.sendRaw(sender, "&#C084FC/sumo stop &7- &fCancel the active Sumo event");
         this.sumo.sendRaw(sender, "&#C084FC/sumo setlobby &7- &fSet Sumo waiting/spectator lobby");
         this.sumo.sendRaw(sender, "&#C084FC/sumo setspawn1 &7- &fSet fighter spawn point 1");
         this.sumo.sendRaw(sender, "&#C084FC/sumo setspawn2 &7- &fSet fighter spawn point 2");
         this.sumo.sendRaw(sender, "&#C084FC/sumo setexit &7- &fSet post-event exit spawn");
         this.sumo.sendRaw(sender, "&#C084FC/sumo sety [y] &7- &fSet elimination Y threshold");
         this.sumo.sendRaw(sender, "&#C084FC/sumo reload &7- &fReload sumo.yml");
      }
      this.sumo.sendRaw(sender, "&#3B82F6&m                                       ");
   }

   public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
      List<String> completions = new ArrayList<>();
      if (args.length == 1) {
         List<String> subs = new ArrayList<>();
         subs.add("help");
         subs.add("join");
         subs.add("leave");
         subs.add("spectate");
         subs.add("status");
         if (this.canHost(sender)) {
            subs.add("host");
            subs.add("start");
         }
         if (this.isAdmin(sender)) {
            subs.add("forcestart");
            subs.add("stop");
            subs.add("setlobby");
            subs.add("setspawn1");
            subs.add("setspawn2");
            subs.add("setexit");
            subs.add("sety");
            subs.add("reload");
         }
         String prefix = args[0].toLowerCase();
         for (String s : subs) {
            if (s.startsWith(prefix)) {
               completions.add(s);
            }
         }
      }
      return completions;
   }
}
