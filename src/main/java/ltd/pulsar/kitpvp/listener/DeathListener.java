package ltd.pulsar.kitpvp.listener;

import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.game.Arena;
import com.cryptomorin.xseries.messages.Titles;
import ltd.pulsar.kitpvp.util.CacheManager;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import java.util.List;
import org.bukkit.Effect;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

public class DeathListener implements Listener {
   private final Game plugin;
   private final Arena arena;
   private final Resources resources;
   private final Resource config;

   public DeathListener(Game plugin) {
      this.plugin = plugin;
      this.arena = plugin.getArena();
      this.resources = plugin.getResources();
      this.config = this.resources.getConfig();
   }

   @EventHandler
   public void onDeath(PlayerDeathEvent e) {
      if (Toolkit.inArena(e.getEntity())) {
         Player victim = e.getEntity();
         e.setDeathMessage("");
         if (this.config.getBoolean("Arena.PreventDeathDrops")) {
            e.getDrops().clear();
         }

         CacheManager.getPotionSwitcherUsers().remove(victim.getName());
         this.respawnPlayer(victim);
         this.setDeathMessage(victim);
         this.plugin.getBounties().clear(victim);
         this.arena.getStats().addToStat("deaths", victim.getName(), 1);
         this.arena.getStats().removeExperience(victim.getName(), this.resources.getLevels().getInt("Levels.Options.Experience-Taken-On-Death"));
         if (this.config.getBoolean("Arena.DeathParticle")) {
            victim.getWorld().playEffect(victim.getLocation().add(0.0, 1.0, 0.0), Effect.STEP_SOUND, 152);
         }

         Toolkit.runCommands(victim, this.config.getStringList("Death.Commands"), "%victim%", victim.getName());
         this.broadcast(victim.getWorld(), this.config.fetchString("Death.Sound.Sound"), this.config.getInt("Death.Sound.Pitch"));
      }
   }

   @EventHandler
   public void onRespawn(PlayerRespawnEvent e) {
      if (Toolkit.inArena(e.getPlayer()) && !this.config.getBoolean("Arena.FancyDeath")) {
         final Player p = e.getPlayer();
         (new BukkitRunnable() {
            public void run() {
               DeathListener.this.arena.toSpawn(p, p.getWorld().getName());
            }
         }).runTaskLater(this.plugin, 1L);
      }
   }

   private void respawnPlayer(final Player victim) {
      if (victim.isOnline()) {
         if (this.config.getBoolean("Arena.FancyDeath")) {
            final Location deathLocation = victim.getLocation();
            (new BukkitRunnable() {
               public void run() {
                  victim.spigot().respawn();
                  victim.teleport(deathLocation);
                  victim.setGameMode(GameMode.SPECTATOR);
               }
            }).runTaskLater(this.plugin, 1L);
            this.arena.removePlayer(victim);
            (new BukkitRunnable() {
                  int time = DeathListener.this.config.getInt("Death.Title.Time");

                  public void run() {
                     if (this.time != 0) {
                        Titles.sendTitle(
                           victim,
                           0,
                           21,
                           0,
                           DeathListener.this.config.fetchString("Death.Title.Title"),
                           DeathListener.this.config.fetchString("Death.Title.Subtitle").replace("%seconds%", String.valueOf(this.time))
                        );
                        Toolkit.playSoundToPlayer(victim, "UI_BUTTON_CLICK", 1);
                        this.time--;
                     } else {
                        DeathListener.this.doClearInventoryOnRespawnIfEnabled(victim);
                        DeathListener.this.arena.addPlayer(victim, true, DeathListener.this.config.getBoolean("Arena.GiveItemsOnRespawn"));
                        victim.sendMessage(DeathListener.this.config.fetchString("Death.Title.Message"));
                        victim.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 30, 0));
                        Toolkit.playSoundToPlayer(victim, "ENTITY_EXPERIENCE_ORB_PICKUP", 1);
                        Toolkit.runCommands(victim, DeathListener.this.config.getStringList("Respawn.Commands"), "none", "none");
                        this.cancel();
                     }
                  }
               })
               .runTaskTimer(this.plugin, 0L, 20L);
         } else {
            this.arena.removePlayer(victim);
            this.doClearInventoryOnRespawnIfEnabled(victim);
            (new BukkitRunnable() {
               public void run() {
                  DeathListener.this.arena.addPlayer(victim, true, DeathListener.this.config.getBoolean("Arena.GiveItemsOnRespawn"));
                  Toolkit.runCommands(victim, DeathListener.this.config.getStringList("Respawn.Commands"), "none", "none");
               }
            }).runTaskLater(this.plugin, 1L);
         }
      }
   }

   private void doClearInventoryOnRespawnIfEnabled(Player victim) {
      if (this.config.getBoolean("Arena.ClearInventoryOnRespawn")) {
         victim.getInventory().clear();
         victim.getInventory().setArmorContents(null);
         victim.setItemOnCursor(null);
         victim.getOpenInventory().getTopInventory().clear();
      }
   }

   private void setDeathMessage(Player victim) {
      if (victim.getLastDamageCause() == null) {
         this.broadcast(victim.getWorld(), this.getDeathMessage(victim, null, "Unknown"));
      } else {
         DamageCause cause = victim.getLastDamageCause().getCause();
         if (cause == DamageCause.PROJECTILE && this.getShooter(victim.getLastDamageCause()).getType() == EntityType.PLAYER) {
            Player killer = (Player)this.getShooter(victim.getLastDamageCause());
            this.broadcast(victim.getWorld(), this.getDeathMessage(victim, killer, "Shot"));
            this.creditWithKill(victim, killer);
         } else if (victim.getKiller() != null) {
            Player killer = victim.getKiller();
            this.broadcast(victim.getWorld(), this.getDeathMessage(victim, killer, "Player"));
            this.creditWithKill(victim, killer);
         } else if (this.arena.getHitCache().get(victim.getName()) != null) {
            String killerName = this.arena.getHitCache().get(victim.getName());
            Player killer = Toolkit.getPlayer(victim.getWorld(), killerName);
            this.broadcast(victim.getWorld(), this.getDeathMessage(victim, killer, "Player"));
            this.creditWithKill(victim, killer);
         } else if ((cause == DamageCause.BLOCK_EXPLOSION || cause == DamageCause.ENTITY_EXPLOSION)
            && this.getExplodedEntity(victim.getLastDamageCause()).getType() == EntityType.TNT) {
            String bomberName = this.getExplodedEntity(victim.getLastDamageCause()).getCustomName();
            Player killer = Toolkit.getPlayer(victim.getWorld(), bomberName);
            this.broadcast(victim.getWorld(), this.getDeathMessage(victim, killer, "Player"));
            this.creditWithKill(victim, killer);
         } else if (cause == DamageCause.VOID) {
            this.broadcast(victim.getWorld(), this.getDeathMessage(victim, null, "Void"));
         } else if (cause == DamageCause.FALL) {
            this.broadcast(victim.getWorld(), this.getDeathMessage(victim, null, "Fall"));
         } else if (cause == DamageCause.FIRE || cause == DamageCause.FIRE_TICK || cause == DamageCause.LAVA) {
            this.broadcast(victim.getWorld(), this.getDeathMessage(victim, null, "Fire"));
         } else if (cause != DamageCause.BLOCK_EXPLOSION && cause != DamageCause.ENTITY_EXPLOSION) {
            this.broadcast(victim.getWorld(), this.getDeathMessage(victim, null, "Unknown"));
         } else {
            this.broadcast(victim.getWorld(), this.getDeathMessage(victim, null, "Explosion"));
         }
      }
   }

   private Entity getShooter(EntityDamageEvent e) {
      EntityDamageByEntityEvent shotEvent = (EntityDamageByEntityEvent)e;
      Projectile damager = (Projectile)shotEvent.getDamager();
      return (Entity)damager.getShooter();
   }

   private Entity getExplodedEntity(EntityDamageEvent e) {
      EntityDamageByEntityEvent blownUpEvent = (EntityDamageByEntityEvent)e;
      return blownUpEvent.getDamager();
   }

   private void creditWithKill(Player victim, final Player killer) {
      if (victim != null && killer != null && !victim.getName().equals(killer.getName())) {
         this.arena.getStats().addToStat("kills", killer.getName(), 1);
         this.plugin.getBounties().handleKill(victim, killer);
         this.arena.getStats().addExperience(killer, this.resources.getLevels().getInt("Levels.Options.Experience-Given-On-Kill"));
         List<String> killCommands = this.config.getStringList("Kill.Commands");
         killCommands = Toolkit.replaceInList(killCommands, "%victim%", victim.getName());
         Toolkit.runCommands(killer, killCommands, "%killer%", killer.getName());
         if (this.resources.getScoreboard().getBoolean("Scoreboard.General.Enabled")) {
            (new BukkitRunnable() {
               public void run() {
                  DeathListener.this.arena.updateScoreboards(killer, false);
               }
            }).runTaskLater(this.plugin, 20L);
         }
      }
   }

   private String getDeathMessage(Player victim, Player killer, String type) {
      String deathMessage = this.config.fetchString("Death.Messages." + type);
      if (victim != null && killer != null && victim.getName().equals(killer.getName())) {
         deathMessage = this.config.fetchString("Death.Messages.Suicide");
      }

      if (killer != null) {
         deathMessage = deathMessage.replace("%killer%", killer.getName()).replace("%killer_health%", String.valueOf(Toolkit.round(killer.getHealth(), 2)));
      } else {
         deathMessage = this.config.fetchString("Death.Messages.Unknown");
      }

      if (victim != null) {
         deathMessage = deathMessage.replace("%victim%", victim.getName());
      }

      return deathMessage;
   }

   private void broadcast(World world, String message) {
      if (this.config.getBoolean("Death.Messages.Enabled")) {
         for (Player all : world.getPlayers()) {
            all.sendMessage(Toolkit.translate(message));
         }
      }
   }

   private void broadcast(World world, String soundName, int pitch) {
      if (this.config.getBoolean("Death.Sound.Enabled")) {
         for (Player all : world.getPlayers()) {
            Toolkit.playSoundToPlayer(all, soundName, pitch);
         }
      }
   }
}
