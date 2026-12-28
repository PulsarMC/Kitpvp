package ltd.pulsar.kitpvp.sumo;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Toolkit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class SumoEventManager {
   public enum State {
      IDLE,
      WAITING,
      MATCH_COUNTDOWN,
      FIGHTING,
      ENDING
   }

   private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.builder()
      .character('&')
      .hexColors()
      .useUnusualXRepeatedCharacterHexFormat()
      .build();

   public static final String LEAVE_ITEM_KEY = "Leave Sumo";

   private final Game plugin;
   private State state = State.IDLE;
   private final Set<UUID> participants = new LinkedHashSet<>();
   private final Set<UUID> spectators = new HashSet<>();
   private final List<UUID> roundQueue = new ArrayList<>();
   private final List<UUID> nextRound = new ArrayList<>();
   private UUID activeFighter1;
   private UUID activeFighter2;
   private int roundNumber = 0;
   private int joinTimeLeft = 0;
   private int matchTimeLeft = 0;
   private BukkitTask activeTask;
   private BukkitTask monitorTask;
   private boolean internalTeleport = false;

   public SumoEventManager(Game plugin) {
      this.plugin = plugin;
   }

   public Resource getConfig() {
      return this.plugin.getResources().getSumo();
   }

   public State getState() {
      return this.state;
   }

   public boolean isRunning() {
      return this.state != State.IDLE;
   }

   public boolean isInSumo(UUID uuid) {
      return this.participants.contains(uuid) || this.spectators.contains(uuid);
   }

   public boolean isParticipant(UUID uuid) {
      return this.participants.contains(uuid);
   }

   public boolean isSpectator(UUID uuid) {
      return this.spectators.contains(uuid);
   }

   public boolean isActiveFighter(UUID uuid) {
      return uuid != null && (uuid.equals(this.activeFighter1) || uuid.equals(this.activeFighter2));
   }

   public boolean areActiveFighters(UUID a, UUID b) {
      if (this.state != State.FIGHTING || a == null || b == null || a.equals(b)) {
         return false;
      }
      return (a.equals(this.activeFighter1) && b.equals(this.activeFighter2))
         || (a.equals(this.activeFighter2) && b.equals(this.activeFighter1));
   }

   public boolean isInternalTeleport() {
      return this.internalTeleport;
   }

   public int getParticipantCount() {
      return this.participants.size();
   }

   public int getSpectatorCount() {
      return this.spectators.size();
   }

   public int getMaxPlayers() {
      return Math.max(2, this.getConfig().getInt("Sumo.MaxPlayers"));
   }

   public int getMinPlayers() {
      return Math.max(2, this.getConfig().getInt("Sumo.MinPlayers"));
   }

   public double getEliminateY() {
      return this.getConfig().getDouble("Sumo.EliminateY");
   }

   public double getKnockbackMultiplier() {
      double mult = this.getConfig().getDouble("Sumo.KnockbackMultiplier");
      return mult <= 0.0 ? 1.0 : mult;
   }

   public int getRoundNumber() {
      return this.roundNumber;
   }

   public int getJoinTimeLeft() {
      return this.joinTimeLeft;
   }

   public String getCurrentMatchLabel() {
      if (this.activeFighter1 == null || this.activeFighter2 == null) {
         return "None";
      }
      Player p1 = Bukkit.getPlayer(this.activeFighter1);
      Player p2 = Bukkit.getPlayer(this.activeFighter2);
      String n1 = p1 != null ? p1.getName() : "Unknown";
      String n2 = p2 != null ? p2.getName() : "Unknown";
      return n1 + " vs " + n2;
   }

   public String getSumoWorldName() {
      String world = this.getConfig().getString("Sumo.Locations.Lobby.World");
      return world != null ? world : "sumo";
   }

   public Location getLocation(String key) {
      String base = "Sumo.Locations." + key;
      String worldName = this.getConfig().getString(base + ".World");
      if (worldName == null || worldName.isEmpty()) {
         return null;
      }
      World world = Bukkit.getWorld(worldName);
      if (world == null) {
         return null;
      }
      return new Location(
         world,
         this.getConfig().getDouble(base + ".X"),
         this.getConfig().getDouble(base + ".Y"),
         this.getConfig().getDouble(base + ".Z"),
         (float)this.getConfig().getDouble(base + ".Yaw"),
         (float)this.getConfig().getDouble(base + ".Pitch")
      );
   }

   public void saveLocation(String key, Location loc) {
      String base = "Sumo.Locations." + key;
      Resource cfg = this.getConfig();
      cfg.set(base + ".World", loc.getWorld().getName());
      cfg.set(base + ".X", Math.round(loc.getX() * 100.0) / 100.0);
      cfg.set(base + ".Y", Math.round(loc.getY() * 100.0) / 100.0);
      cfg.set(base + ".Z", Math.round(loc.getZ() * 100.0) / 100.0);
      cfg.set(base + ".Yaw", Math.round(loc.getYaw() * 10.0) / 10.0);
      cfg.set(base + ".Pitch", Math.round(loc.getPitch() * 10.0) / 10.0);
      cfg.save();
   }

   public void setEliminateY(double y) {
      Resource cfg = this.getConfig();
      cfg.set("Sumo.EliminateY", Math.round(y * 100.0) / 100.0);
      cfg.save();
   }

   private boolean validateLocations(org.bukkit.command.CommandSender feedback) {
      if (this.getLocation("Lobby") == null) {
         this.send(feedback, "&cSumo lobby location is not configured or world is not loaded. Use &f/sumo setlobby&c.");
         return false;
      }
      if (this.getLocation("Spawn1") == null) {
         this.send(feedback, "&cSumo Spawn1 is not configured or world is not loaded. Use &f/sumo setspawn1&c.");
         return false;
      }
      if (this.getLocation("Spawn2") == null) {
         this.send(feedback, "&cSumo Spawn2 is not configured or world is not loaded. Use &f/sumo setspawn2&c.");
         return false;
      }
      return true;
   }

   public boolean hostEvent(org.bukkit.command.CommandSender host) {
      if (this.state != State.IDLE) {
         this.send(host, "&cA Sumo event is already active! Use &f/sumo status &cor &f/sumo stop&c.");
         return false;
      }
      if (!this.validateLocations(host)) {
         return false;
      }

      this.clearStateData();
      this.state = State.WAITING;
      this.joinTimeLeft = Math.max(5, this.getConfig().getInt("Sumo.JoinCountdown"));

      String hostName = host instanceof Player ? host.getName() : "Console";
      this.broadcastJoinBanner(hostName + " started a Sumo event! Starting in &f" + this.joinTimeLeft + "s&#BFDBFE.");

      if (host instanceof Player) {
         this.join((Player)host);
      }

      this.activeTask = (new BukkitRunnable() {
         public void run() {
            if (SumoEventManager.this.state != State.WAITING) {
               this.cancel();
               return;
            }
            SumoEventManager.this.joinTimeLeft--;
            int left = SumoEventManager.this.joinTimeLeft;
            if (left == 20 || left == 10 || left == 5) {
               SumoEventManager.this.broadcastJoinBanner(
                  "Sumo event starting in &f" + left + "s&#BFDBFE! (&f"
                     + SumoEventManager.this.participants.size() + "/" + SumoEventManager.this.getMaxPlayers() + "&#BFDBFE)"
               );
            } else if (left > 0 && left <= 3) {
               SumoEventManager.this.broadcastToSumo("&#E0E7FFEvent starting in &#C084FC&l" + left + "&#E0E7FF...");
               SumoEventManager.this.playSoundToSumo(Sound.UI_BUTTON_CLICK, 1.0F, 1.2F);
            } else if (left <= 0) {
               this.cancel();
               SumoEventManager.this.startTournament();
            }
         }
      }).runTaskTimer(this.plugin, 20L, 20L);
      return true;
   }

   public boolean forceStart(org.bukkit.command.CommandSender sender) {
      if (this.state != State.WAITING) {
         this.send(sender, "&cThere is no Sumo event waiting to start.");
         return false;
      }
      this.pruneOfflinePlayers();
      if (this.participants.size() < this.getMinPlayers()) {
         this.send(sender, "&cAt least &f" + this.getMinPlayers() + " &cplayers are required to start Sumo.");
         return false;
      }
      this.cancelActiveTask();
      this.broadcastToSumo("&#60A5FA&lEvent force-started!");
      this.startTournament();
      return true;
   }

   public boolean stopEvent(org.bukkit.command.CommandSender sender) {
      if (this.state == State.IDLE) {
         this.send(sender, "&cThere is no active Sumo event to stop.");
         return false;
      }
      this.broadcastGlobal("&cThe Sumo event was stopped by &f" + sender.getName() + "&c.");
      this.returnAllPlayersAndReset();
      return true;
   }

   public void shutdown() {
      if (this.state != State.IDLE) {
         this.returnAllPlayersAndReset();
      } else {
         this.cancelTasks();
      }
   }

   public boolean join(Player player) {
      UUID uuid = player.getUniqueId();
      if (this.state == State.IDLE) {
         if (player.hasPermission("kp.sumo.host") || player.hasPermission("kp.sumo.admin") || player.isOp()) {
            this.send(player, "&cNo Sumo event is running. Start one with &f/sumo host&c.");
         } else {
            this.send(player, "&cNo Sumo event is currently running.");
         }
         return false;
      }
      if (this.participants.contains(uuid)) {
         this.send(player, "&cYou are already in the Sumo event!");
         return false;
      }
      if (this.state != State.WAITING) {
         this.send(player, "&cThe Sumo event has already started! Use &f/sumo spectate &cto watch.");
         return false;
      }
      if (this.participants.size() >= this.getMaxPlayers()) {
         this.send(player, "&cThe Sumo event is full (&f" + this.getMaxPlayers() + "/" + this.getMaxPlayers() + "&c). Use &f/sumo spectate &cto watch.");
         return false;
      }

      Location lobby = this.getLocation("Lobby");
      if (lobby == null) {
         this.send(player, "&cSumo lobby location is not configured.");
         return false;
      }

      this.spectators.remove(uuid);
      this.preparePlayerForSumo(player);
      this.participants.add(uuid);
      this.safeTeleport(player, lobby);
      this.giveLeaveItem(player);
      this.broadcastToSumo(
         "&#60A5FA" + player.getName() + " &#E0E7FFjoined Sumo! &7(&f" + this.participants.size() + "&7/&f" + this.getMaxPlayers() + "&7)"
      );
      player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8F, 1.2F);
      return true;
   }

   public boolean spectate(Player player) {
      UUID uuid = player.getUniqueId();
      if (this.state == State.IDLE) {
         this.send(player, "&cNo Sumo event is currently running.");
         return false;
      }
      if (this.participants.contains(uuid)) {
         this.send(player, "&cYou are already competing in the Sumo event! Use &f/sumo leave &cfirst.");
         return false;
      }
      if (this.spectators.contains(uuid)) {
         this.send(player, "&cYou are already spectating the Sumo event.");
         return false;
      }
      Location lobby = this.getLocation("Lobby");
      if (lobby == null) {
         this.send(player, "&cSumo lobby location is not configured.");
         return false;
      }

      this.preparePlayerForSumo(player);
      this.spectators.add(uuid);
      this.safeTeleport(player, lobby);
      this.giveLeaveItem(player);
      this.send(player, "&#BFDBFEYou are now spectating the Sumo event. Use &f/sumo leave &#BFDBFEto exit.");
      return true;
   }

   public boolean leave(Player player) {
      UUID uuid = player.getUniqueId();
      if (!this.isInSumo(uuid)) {
         this.send(player, "&cYou are not in the Sumo event.");
         return false;
      }

      boolean wasFighting = this.isActiveFighter(uuid);
      if (wasFighting) {
         this.eliminateFighter(uuid, "forfeited");
      }

      this.participants.remove(uuid);
      this.spectators.remove(uuid);
      this.roundQueue.remove(uuid);
      this.nextRound.remove(uuid);

      this.cleanupPlayer(player);
      this.teleportToExit(player);
      this.send(player, "&#E0E7FFYou left the Sumo event.");

      if (!wasFighting && this.state == State.WAITING) {
         this.broadcastToSumo(
            "&7" + player.getName() + " left Sumo. &7(&f" + this.participants.size() + "&7/&f" + this.getMaxPlayers() + "&7)"
         );
      } else if (!wasFighting && (this.state == State.FIGHTING || this.state == State.MATCH_COUNTDOWN)) {
         this.checkForSingleSurvivor();
      }
      return true;
   }

   public void handleDisconnectOrWorldExit(Player player, boolean teleportBack) {
      UUID uuid = player.getUniqueId();
      if (!this.isInSumo(uuid)) {
         return;
      }
      boolean wasFighting = this.isActiveFighter(uuid);
      if (wasFighting) {
         this.eliminateFighter(uuid, "disconnected");
      }
      this.participants.remove(uuid);
      this.spectators.remove(uuid);
      this.roundQueue.remove(uuid);
      this.nextRound.remove(uuid);
      if (teleportBack && player.isOnline()) {
         this.cleanupPlayer(player);
         this.teleportToExit(player);
      }
      if (!wasFighting && this.state != State.IDLE && this.state != State.WAITING && this.state != State.ENDING) {
         this.checkForSingleSurvivor();
      }
   }

   private void startTournament() {
      this.pruneOfflinePlayers();
      if (this.participants.size() < this.getMinPlayers()) {
         this.broadcastGlobal("&cSumo event cancelled — not enough players joined (&f" + this.participants.size() + "/" + this.getMinPlayers() + "&c).");
         this.returnAllPlayersAndReset();
         return;
      }

      this.roundQueue.clear();
      this.nextRound.clear();
      this.roundQueue.addAll(this.participants);
      Collections.shuffle(this.roundQueue);
      this.roundNumber = 1;

      this.broadcastGlobal(
         "&#60A5FA&lSumo Tournament &#FFFFFFstarted with &#C084FC" + this.participants.size() + " &#FFFFFFfighters!"
      );
      this.startNextMatch();
   }

   private void startNextMatch() {
      this.cancelTasks();
      this.pruneOfflinePlayers();

      if (this.participants.size() <= 1) {
         UUID champ = this.participants.isEmpty() ? null : this.participants.iterator().next();
         this.finishEvent(champ);
         return;
      }

      if (this.roundQueue.size() == 1) {
         UUID bye = this.roundQueue.remove(0);
         if (this.participants.contains(bye)) {
            this.nextRound.add(bye);
            Player byePlayer = Bukkit.getPlayer(bye);
            if (byePlayer != null) {
               this.broadcastToSumo("&#A5B4FC" + byePlayer.getName() + " &#E0E7FFreceives a bye to Round " + (this.roundNumber + 1) + "!");
            }
         }
      }

      if (this.roundQueue.isEmpty()) {
         if (this.nextRound.size() <= 1) {
            UUID champ = this.nextRound.isEmpty() ? null : this.nextRound.get(0);
            this.finishEvent(champ);
            return;
         }
         this.roundNumber++;
         this.roundQueue.addAll(this.nextRound);
         this.nextRound.clear();
         Collections.shuffle(this.roundQueue);
         this.broadcastToSumo(
            "&#3B82F6&lRound " + this.roundNumber + " &#E0E7FF— &f" + this.roundQueue.size() + " &#E0E7FFfighters remaining!"
         );
      }

      UUID u1 = this.roundQueue.remove(0);
      UUID u2 = this.roundQueue.remove(0);
      Player p1 = Bukkit.getPlayer(u1);
      Player p2 = Bukkit.getPlayer(u2);
      if (p1 == null || !p1.isOnline()) {
         this.participants.remove(u1);
         if (p2 != null && p2.isOnline()) {
            this.nextRound.add(u2);
         }
         this.startNextMatch();
         return;
      }
      if (p2 == null || !p2.isOnline()) {
         this.participants.remove(u2);
         this.nextRound.add(u1);
         this.startNextMatch();
         return;
      }

      this.beginMatch(p1, p2);
   }

   private void beginMatch(Player p1, Player p2) {
      Location s1 = this.getLocation("Spawn1");
      Location s2 = this.getLocation("Spawn2");
      if (s1 == null || s2 == null) {
         this.broadcastGlobal("&cSumo spawns are missing — stopping event.");
         this.returnAllPlayersAndReset();
         return;
      }

      this.state = State.MATCH_COUNTDOWN;
      this.activeFighter1 = p1.getUniqueId();
      this.activeFighter2 = p2.getUniqueId();

      this.prepFighter(p1, s1);
      this.prepFighter(p2, s2);

      this.broadcastToSumo(
         "&#60A5FA&lRound " + this.roundNumber + ": &f" + p1.getName() + " &#C084FCvs &f" + p2.getName()
      );

      final int startSeconds = Math.max(1, this.getConfig().getInt("Sumo.MatchCountdown"));
      this.activeTask = (new BukkitRunnable() {
         int seconds = startSeconds;

         public void run() {
            if (SumoEventManager.this.state != State.MATCH_COUNTDOWN) {
               this.cancel();
               return;
            }
            Player f1 = Bukkit.getPlayer(SumoEventManager.this.activeFighter1);
            Player f2 = Bukkit.getPlayer(SumoEventManager.this.activeFighter2);
            if (f1 == null || !f1.isOnline()) {
               this.cancel();
               SumoEventManager.this.eliminateFighter(SumoEventManager.this.activeFighter1, "disconnected");
               return;
            }
            if (f2 == null || !f2.isOnline()) {
               this.cancel();
               SumoEventManager.this.eliminateFighter(SumoEventManager.this.activeFighter2, "disconnected");
               return;
            }

            if (this.seconds > 0) {
               String subtitle = "&f" + f1.getName() + " &#C084FCvs &f" + f2.getName();
               SumoEventManager.this.sendTitle(f1, "&#60A5FA&l" + this.seconds, subtitle, 0, 22, 5);
               SumoEventManager.this.sendTitle(f2, "&#60A5FA&l" + this.seconds, subtitle, 0, 22, 5);
               f1.playSound(f1.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0F, 1.0F);
               f2.playSound(f2.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0F, 1.0F);
               this.seconds--;
            } else {
               this.cancel();
               SumoEventManager.this.startFightingPhase(f1, f2);
            }
         }
      }).runTaskTimer(this.plugin, 0L, 20L);
   }

   private void startFightingPhase(Player f1, Player f2) {
      this.state = State.FIGHTING;
      this.sendTitle(f1, "&#3B82F6&lF&#85B8FA&lI&#FFFFFF&lG&#C084FC&lH&#9333EA&lT!", "&#E0E7FFKnock your opponent off the platform!", 0, 20, 10);
      this.sendTitle(f2, "&#3B82F6&lF&#85B8FA&lI&#FFFFFF&lG&#C084FC&lH&#9333EA&lT!", "&#E0E7FFKnock your opponent off the platform!", 0, 20, 10);
      f1.playSound(f1.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7F, 1.4F);
      f2.playSound(f2.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7F, 1.4F);

      this.matchTimeLeft = Math.max(15, this.getConfig().getInt("Sumo.MatchTimeout"));
      this.activeTask = (new BukkitRunnable() {
         public void run() {
            if (SumoEventManager.this.state != State.FIGHTING) {
               this.cancel();
               return;
            }
            SumoEventManager.this.matchTimeLeft--;
            if (SumoEventManager.this.matchTimeLeft == 30 || SumoEventManager.this.matchTimeLeft == 10) {
               SumoEventManager.this.broadcastToSumo("&eMatch timeout in &f" + SumoEventManager.this.matchTimeLeft + "s&e!");
            } else if (SumoEventManager.this.matchTimeLeft <= 0) {
               this.cancel();
               SumoEventManager.this.handleMatchTimeout();
            }
         }
      }).runTaskTimer(this.plugin, 20L, 20L);

      // Periodic safety monitor in case a falling player lags or touches liquid
      this.monitorTask = (new BukkitRunnable() {
         public void run() {
            if (SumoEventManager.this.state != State.FIGHTING) {
               this.cancel();
               return;
            }
            double elimY = SumoEventManager.this.getEliminateY();
            for (UUID uid : new UUID[]{SumoEventManager.this.activeFighter1, SumoEventManager.this.activeFighter2}) {
               if (uid == null) continue;
               Player p = Bukkit.getPlayer(uid);
               if (p == null || !p.isOnline()) {
                  SumoEventManager.this.eliminateFighter(uid, "disconnected");
                  return;
               }
               Location loc = p.getLocation();
               if (loc.getY() <= elimY || loc.getBlock().isLiquid()) {
                  SumoEventManager.this.eliminateFighter(uid, "knocked off");
                  return;
               }
            }
         }
      }).runTaskTimer(this.plugin, 2L, 2L);
   }

   private void handleMatchTimeout() {
      if (this.state != State.FIGHTING || this.activeFighter1 == null || this.activeFighter2 == null) {
         return;
      }
      Player f1 = Bukkit.getPlayer(this.activeFighter1);
      Player f2 = Bukkit.getPlayer(this.activeFighter2);
      Location s1 = this.getLocation("Spawn1");
      Location s2 = this.getLocation("Spawn2");
      if (f1 != null && f2 != null && s1 != null && s2 != null) {
         Location center = s1.clone().add(s2).multiply(0.5);
         double d1 = f1.getLocation().distanceSquared(center);
         double d2 = f2.getLocation().distanceSquared(center);
         UUID loser = d1 > d2 ? this.activeFighter1 : this.activeFighter2;
         this.broadcastToSumo("&eTime expired! Closest to center wins the tie-breaker!");
         this.eliminateFighter(loser, "timed out");
      } else {
         this.eliminateFighter(this.activeFighter2, "timed out");
      }
   }

   public void eliminateFighter(UUID loserUuid, String reason) {
      if ((this.state != State.FIGHTING && this.state != State.MATCH_COUNTDOWN) || !this.isActiveFighter(loserUuid)) {
         return;
      }

      UUID winnerUuid = loserUuid.equals(this.activeFighter1) ? this.activeFighter2 : this.activeFighter1;
      this.activeFighter1 = null;
      this.activeFighter2 = null;
      this.cancelTasks();

      this.participants.remove(loserUuid);
      Player loser = Bukkit.getPlayer(loserUuid);
      Player winner = Bukkit.getPlayer(winnerUuid);
      String loserName = loser != null ? loser.getName() : "Player";
      String winnerName = winner != null ? winner.getName() : "Player";

      Location lobby = this.getLocation("Lobby");
      if (loser != null && loser.isOnline()) {
         this.spectators.add(loserUuid);
         this.resetVitals(loser);
         if (lobby != null) {
            this.safeTeleport(loser, lobby);
         }
         this.giveLeaveItem(loser);
         this.sendTitle(loser, "&c&lELIMINATED!", "&#E0E7FFDefeated by &f" + winnerName, 5, 40, 10);
         loser.playSound(loser.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9F, 0.9F);
      }

      if (winner != null && winner.isOnline() && this.participants.contains(winnerUuid)) {
         this.nextRound.add(winnerUuid);
         this.resetVitals(winner);
         if (lobby != null) {
            this.safeTeleport(winner, lobby);
         }
         this.giveLeaveItem(winner);
         this.sendTitle(winner, "&#60A5FA&lROUND WON!", "&#E0E7FFYou knocked out &f" + loserName, 5, 35, 10);
         winner.playSound(winner.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.9F, 1.2F);
      }

      this.broadcastToSumo(
         "&#C084FC" + winnerName + " &#E0E7FFeliminated &f" + loserName + " &7(" + reason + ")! &7[" + this.participants.size() + " left]"
      );

      if (this.participants.size() <= 1) {
         UUID champ = this.participants.isEmpty() ? winnerUuid : this.participants.iterator().next();
         this.activeTask = (new BukkitRunnable() {
            public void run() {
               SumoEventManager.this.finishEvent(champ);
            }
         }).runTaskLater(this.plugin, 20L);
      } else {
         this.activeTask = (new BukkitRunnable() {
            public void run() {
               SumoEventManager.this.startNextMatch();
            }
         }).runTaskLater(this.plugin, 60L);
      }
   }

   private void checkForSingleSurvivor() {
      this.pruneOfflinePlayers();
      if (this.participants.size() <= 1 && this.state != State.ENDING && this.state != State.IDLE) {
         UUID champ = this.participants.isEmpty() ? null : this.participants.iterator().next();
         this.finishEvent(champ);
      }
   }

   private void finishEvent(UUID winnerUuid) {
      this.cancelTasks();
      this.state = State.ENDING;
      this.activeFighter1 = null;
      this.activeFighter2 = null;

      Player winner = winnerUuid != null ? Bukkit.getPlayer(winnerUuid) : null;
      if (winner != null && winner.isOnline()) {
         this.broadcastGlobal(
            "&#3B82F6&l" + winner.getName() + " &#FFFFFFwon the &#C084FC&lSumo Event&#FFFFFF!"
         );
         this.sendTitle(winner, "&#3B82F6&lV&#70A8F9&lI&#BFD8FD&lC&#FFFFFF&lT&#C084FC&lO&#9333EA&lRY!", "&#E0E7FFYou won the Sumo tournament!", 5, 70, 15);
         this.playSoundToSumo(Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9F, 1.0F);
         this.spawnCelebrationFirework(winner.getLocation());

         List<String> rewards = this.getConfig().getStringList("Sumo.WinRewardCommands");
         if (rewards != null && !rewards.isEmpty()) {
            Toolkit.runCommands(winner, rewards, "%winner%", winner.getName());
         }
      } else {
         this.broadcastGlobal("&#E0E7FFThe Sumo event has ended!");
      }

      this.broadcastToSumo("&7Returning everyone to spawn in &f5s&7...");
      this.activeTask = (new BukkitRunnable() {
         public void run() {
            SumoEventManager.this.returnAllPlayersAndReset();
         }
      }).runTaskLater(this.plugin, 100L);
   }

   private void spawnCelebrationFirework(Location loc) {
      if (loc == null || loc.getWorld() == null) {
         return;
      }
      Firework fw = loc.getWorld().spawn(loc.clone().add(0.0, 1.0, 0.0), Firework.class);
      FireworkMeta meta = fw.getFireworkMeta();
      meta.addEffect(
         FireworkEffect.builder()
            .with(FireworkEffect.Type.STAR)
            .withColor(Color.fromRGB(0x3B82F6), Color.WHITE, Color.fromRGB(0x9333EA))
            .withFade(Color.fromRGB(0xC084FC))
            .flicker(true)
            .trail(true)
            .build()
      );
      meta.setPower(1);
      fw.setFireworkMeta(meta);
   }

   private void returnAllPlayersAndReset() {
      this.cancelTasks();
      Set<UUID> all = new HashSet<>();
      all.addAll(this.participants);
      all.addAll(this.spectators);
      this.clearStateData();
      this.state = State.IDLE;

      for (UUID uuid : all) {
         Player p = Bukkit.getPlayer(uuid);
         if (p != null && p.isOnline()) {
            this.cleanupPlayer(p);
            this.teleportToExit(p);
         }
      }
   }

   private void clearStateData() {
      this.participants.clear();
      this.spectators.clear();
      this.roundQueue.clear();
      this.nextRound.clear();
      this.activeFighter1 = null;
      this.activeFighter2 = null;
      this.roundNumber = 0;
      this.joinTimeLeft = 0;
      this.matchTimeLeft = 0;
   }

   private void cancelTasks() {
      this.cancelActiveTask();
      if (this.monitorTask != null) {
         this.monitorTask.cancel();
         this.monitorTask = null;
      }
   }

   private void cancelActiveTask() {
      if (this.activeTask != null) {
         this.activeTask.cancel();
         this.activeTask = null;
      }
   }

   private void pruneOfflinePlayers() {
      this.participants.removeIf(u -> Bukkit.getPlayer(u) == null || !Bukkit.getPlayer(u).isOnline());
      this.spectators.removeIf(u -> Bukkit.getPlayer(u) == null || !Bukkit.getPlayer(u).isOnline());
      this.roundQueue.removeIf(u -> !this.participants.contains(u));
      this.nextRound.removeIf(u -> !this.participants.contains(u));
   }

   private void preparePlayerForSumo(Player p) {
      if (Toolkit.inArena(p) || this.plugin.getArena().getKits().playerHasKit(p.getName())) {
         this.plugin.getArena().removePlayer(p);
      }
      this.cleanupPlayer(p);
   }

   private void prepFighter(Player p, Location spawn) {
      this.cleanupPlayer(p);
      this.safeTeleport(p, spawn);
   }

   private void cleanupPlayer(Player p) {
      p.getInventory().clear();
      p.getInventory().setArmorContents(null);
      p.getInventory().setItemInOffHand(null);
      p.updateInventory();
      this.resetVitals(p);
   }

   private void resetVitals(Player p) {
      for (PotionEffect effect : p.getActivePotionEffects()) {
         p.removePotionEffect(effect.getType());
      }
      p.setFireTicks(0);
      p.setFallDistance(0.0F);
      Toolkit.setMaxHealth(p, 20);
      p.setHealth(20.0);
      p.setFoodLevel(20);
      p.setSaturation(20.0F);
      p.setGameMode(GameMode.ADVENTURE);
      p.setAllowFlight(false);
      p.setFlying(false);
   }

   private void giveLeaveItem(Player p) {
      ItemStack leave = new ItemStack(Material.RED_BED);
      ItemMeta meta = leave.getItemMeta();
      if (meta != null) {
         meta.displayName(deserialize("&c&lLeave Sumo &7(Right Click)"));
         leave.setItemMeta(meta);
      }
      p.getInventory().clear();
      p.getInventory().setItem(8, leave);
      p.updateInventory();
   }

   public boolean isLeaveItem(ItemStack item) {
      if (item == null || item.getType() != Material.RED_BED || !item.hasItemMeta()) {
         return false;
      }
      ItemMeta meta = item.getItemMeta();
      return meta.hasDisplayName() && meta.getDisplayName().contains(LEAVE_ITEM_KEY);
   }

   private void safeTeleport(Player p, Location target) {
      this.internalTeleport = true;
      try {
         p.teleport(target);
      } finally {
         this.internalTeleport = false;
      }
   }

   private void teleportToExit(Player p) {
      Location exit = this.getLocation("Exit");
      if (exit != null) {
         this.safeTeleport(p, exit);
      } else {
         Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "spawn " + p.getName());
      }
   }

   public String getPrefix() {
      String p = this.getConfig().getString("Sumo.Prefix");
      return p != null ? p : "&7[&#3B82F6&lS&#70A8F9&lU&#C084FC&lM&#9333EA&lO&7] ";
   }

   public static Component deserialize(String text) {
      if (text == null || text.isEmpty()) {
         return Component.empty();
      }
      return SERIALIZER.deserialize(text.replace('§', '&'));
   }

   public void send(org.bukkit.command.CommandSender sender, String message) {
      sender.sendMessage(deserialize(this.getPrefix() + message));
   }

   public void sendRaw(org.bukkit.command.CommandSender sender, String message) {
      sender.sendMessage(deserialize(message));
   }

   private void sendTitle(Player p, String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
      Title t = Title.title(
         deserialize(title),
         deserialize(subtitle),
         Title.Times.times(Duration.ofMillis(fadeInTicks * 50L), Duration.ofMillis(stayTicks * 50L), Duration.ofMillis(fadeOutTicks * 50L))
      );
      p.showTitle(t);
   }

   private void broadcastGlobal(String message) {
      Component comp = deserialize(this.getPrefix() + message);
      for (Player p : Bukkit.getOnlinePlayers()) {
         p.sendMessage(comp);
      }
      Bukkit.getConsoleSender().sendMessage(comp);
   }

   private void broadcastJoinBanner(String message) {
      Component base = deserialize(this.getPrefix() + "&#BFDBFE" + message + " ");
      Component button = deserialize("&#60A5FA&l[CLICK TO JOIN]")
         .clickEvent(ClickEvent.runCommand("/sumo join"))
         .hoverEvent(HoverEvent.showText(deserialize("&#E0E7FFClick to run &f/sumo join")));
      Component full = base.append(button);
      for (Player p : Bukkit.getOnlinePlayers()) {
         p.sendMessage(full);
      }
      Bukkit.getConsoleSender().sendMessage(full);
   }

   private void broadcastToSumo(String message) {
      Component comp = deserialize(this.getPrefix() + message);
      Set<UUID> all = new HashSet<>();
      all.addAll(this.participants);
      all.addAll(this.spectators);
      for (UUID uuid : all) {
         Player p = Bukkit.getPlayer(uuid);
         if (p != null && p.isOnline()) {
            p.sendMessage(comp);
         }
      }
   }

   private void playSoundToSumo(Sound sound, float volume, float pitch) {
      Set<UUID> all = new HashSet<>();
      all.addAll(this.participants);
      all.addAll(this.spectators);
      for (UUID uuid : all) {
         Player p = Bukkit.getPlayer(uuid);
         if (p != null && p.isOnline()) {
            p.playSound(p.getLocation(), sound, volume, pitch);
         }
      }
   }
}
