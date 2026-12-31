package ltd.pulsar.kitpvp.economy;

import java.net.InetSocketAddress;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Toolkit;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;

/**
 * Pays credits for kills, and puts a growing bounty on players who are on a streak. The streak is counted here and not taken
 * from KillStreaks: that one is already reset when a kill is credited, and it also counts farmed kills.
 */
public class Bounties implements Listener {
   private final Game plugin;
   // Read off the main thread by placeholders
   private final Map<UUID, Integer> streaks = new ConcurrentHashMap<>();
   private final Map<UUID, TextDisplay> displays = new HashMap<>();
   private final Map<UUID, Map<UUID, Deque<Long>>> recentKills = new HashMap<>();

   public Bounties(Game plugin) {
      this.plugin = plugin;
      Bukkit.getScheduler().runTaskTimer(plugin, this::updateDisplays, 20L, 1L);
   }

   private Resource config() {
      return this.plugin.getResources().getCredits();
   }

   public int getBounty(Player p) {
      return this.bountyFor(this.streaks.getOrDefault(p.getUniqueId(), 0));
   }

   private int bountyFor(int streak) {
      Resource config = this.config();
      int minimumStreak = Math.max(1, config.getInt("Bounty.Minimum-Streak"));
      if (!config.getBoolean("Bounty.Enabled") || streak < minimumStreak) {
         return 0;
      }

      long bounty = config.getInt("Bounty.Base") + (long)config.getInt("Bounty.Per-Extra-Kill") * (streak - minimumStreak);
      return (int)Math.max(0, Math.min(bounty, config.getInt("Bounty.Maximum")));
   }

   /** Pays the killer, including the victim's bounty, and raises the killer's own. */
   public void handleKill(Player victim, Player killer) {
      Resource config = this.config();
      if (!config.getBoolean("Kill.Enabled")) {
         return;
      }

      double share = this.getShare(victim, killer);
      int victimStreak = this.streaks.getOrDefault(victim.getUniqueId(), 0);
      int bounty = this.bountyFor(victimStreak);
      long reward = Math.round(config.getInt("Kill.Credits") * share);
      long bountyReward = Math.round(bounty * share);
      long total = reward + bountyReward;
      if (total > 0 && Credits.deposit(killer, total)) {
         killer.sendMessage(
            this.parse(bountyReward > 0 ? "Messages.Kill-Bounty" : "Messages.Kill", killer, victim, reward, bountyReward, victimStreak)
         );
         if (bountyReward > 0) {
            this.announce("Bounty.Announce.Claimed", killer, victim, reward, bountyReward, victimStreak);
         }
      }

      if (share >= 0.5) {
         int streak = this.streaks.merge(killer.getUniqueId(), 1, Integer::sum);
         int newBounty = this.bountyFor(streak);
         int minimumStreak = Math.max(1, config.getInt("Bounty.Minimum-Streak"));
         int every = config.getInt("Bounty.Announce.Raised-Every");
         if (newBounty > 0) {
            if (streak == minimumStreak) {
               this.announce("Bounty.Announce.Placed", killer, killer, 0, newBounty, streak);
            } else if (every > 0 && streak % every == 0) {
               this.announce("Bounty.Announce.Raised", killer, killer, 0, newBounty, streak);
            }
         }
      }
   }

   /** Ends a player's bounty, whether or not somebody was paid for it. */
   public void clear(Player p) {
      this.streaks.remove(p.getUniqueId());
      this.removeDisplay(p.getUniqueId());
   }

   /** How much of the credits a kill is worth: less for killing the same player over and over, nothing for one's own alt. */
   private double getShare(Player victim, Player killer) {
      Resource config = this.config();
      if (config.getBoolean("Kill.Anti-Farm.Block-Same-IP") && sameAddress(victim, killer)) {
         return 0.0;
      }

      long now = System.currentTimeMillis();
      long oldest = now - config.getInt("Kill.Anti-Farm.Window-Minutes") * 60000L;
      Deque<Long> kills = this.recentKills.computeIfAbsent(killer.getUniqueId(), k -> new HashMap<>())
         .computeIfAbsent(victim.getUniqueId(), k -> new ArrayDeque<>());
      while (!kills.isEmpty() && kills.peekFirst() < oldest) {
         kills.removeFirst();
      }

      int before = kills.size();
      kills.addLast(now);
      int full = config.getInt("Kill.Anti-Farm.Full-Kills");
      if (before < full) {
         return 1.0;
      }

      return before < full + config.getInt("Kill.Anti-Farm.Half-Kills") ? 0.5 : 0.1;
   }

   private static boolean sameAddress(Player a, Player b) {
      InetSocketAddress first = a.getAddress();
      InetSocketAddress second = b.getAddress();
      return first != null && second != null && first.getAddress() != null && first.getAddress().equals(second.getAddress());
   }

   private Component parse(String path, Player player, Player victim, long reward, long bounty, int streak) {
      String text = this.config().getRawString(path);
      return MiniMessage.miniMessage().deserialize(
         text,
         TagResolver.resolver(
            Placeholder.unparsed("player", player.getName()),
            Placeholder.unparsed("victim", victim.getName()),
            Placeholder.unparsed("credits", Credits.format(reward)),
            Placeholder.unparsed("bounty", Credits.format(bounty)),
            Placeholder.unparsed("total", Credits.format(reward + bounty)),
            Placeholder.unparsed("streak", String.valueOf(streak))
         )
      );
   }

   private void announce(String path, Player player, Player victim, long reward, long bounty, int streak) {
      if (this.config().getBoolean("Bounty.Announce.Enabled")) {
         Bukkit.broadcast(this.parse(path, player, victim, reward, bounty, streak));
         for (Player all : player.getWorld().getPlayers()) {
            Toolkit.playSoundToPlayer(all, "BLOCK_BELL_USE", 1);
         }
      }
   }

   private void updateDisplays() {
      if (this.streaks.isEmpty() && this.displays.isEmpty()) {
         return;
      }

      for (UUID id : new HashSet<>(this.displays.keySet())) {
         Player p = Bukkit.getPlayer(id);
         if (p == null || !this.shouldShow(p)) {
            this.removeDisplay(id);
         }
      }

      for (UUID id : this.streaks.keySet()) {
         Player p = Bukkit.getPlayer(id);
         if (p != null && this.shouldShow(p)) {
            this.updateDisplay(p);
         }
      }
   }

   /** Hidden players keep their bounty, but it must not give away where they are. */
   private boolean shouldShow(Player p) {
      return this.config().getBoolean("Bounty.Display.Enabled")
         && this.getBounty(p) > 0
         && !p.isDead()
         && p.getGameMode() != GameMode.SPECTATOR
         && !p.hasPotionEffect(PotionEffectType.INVISIBILITY)
         && !p.isInvisible()
         && p.getMetadata("vanished").stream().noneMatch(value -> value.asBoolean());
   }

   private void updateDisplay(Player p) {
      Location location = p.getLocation().add(0.0, p.getHeight() + 0.8, 0.0);
      location.setYaw(0.0F);
      location.setPitch(0.0F);
      TextDisplay display = this.displays.get(p.getUniqueId());
      if (display != null && (!display.isValid() || !display.getWorld().equals(p.getWorld()))) {
         this.removeDisplay(p.getUniqueId());
         display = null;
      }

      Component text = this.parse("Bounty.Display.Text", p, p, 0, this.getBounty(p), this.streaks.getOrDefault(p.getUniqueId(), 0));
      if (display == null) {
         display = p.getWorld().spawn(location, TextDisplay.class, spawned -> {
            spawned.setPersistent(false);
            spawned.setBillboard(Display.Billboard.CENTER);
            spawned.setTeleportDuration(2);
            spawned.setShadowed(true);
            spawned.text(text);
         });
         // The player would otherwise see the text in front of the camera when looking up
         p.hideEntity(this.plugin, display);
         this.displays.put(p.getUniqueId(), display);
      } else {
         // Follows the player instead of riding, as a player who carries a passenger cannot be teleported
         display.teleport(location);
         if (!text.equals(display.text())) {
            display.text(text);
         }
      }
   }

   private void removeDisplay(UUID id) {
      TextDisplay display = this.displays.remove(id);
      if (display != null) {
         display.remove();
      }
   }

   public void shutdown() {
      for (UUID id : new HashSet<>(this.displays.keySet())) {
         this.removeDisplay(id);
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onQuit(PlayerQuitEvent e) {
      this.clear(e.getPlayer());
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onWorldChange(PlayerChangedWorldEvent e) {
      if (!Toolkit.inArena(e.getPlayer())) {
         this.clear(e.getPlayer());
      }
   }
}
