package ltd.pulsar.kitpvp;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import ltd.pulsar.kitpvp.api.EventListener;
import ltd.pulsar.kitpvp.command.AliasCommand;
import ltd.pulsar.kitpvp.command.MainCommand;
import ltd.pulsar.kitpvp.economy.Bounties;
import ltd.pulsar.kitpvp.economy.KitUnlocks;
import ltd.pulsar.kitpvp.game.Arena;
import ltd.pulsar.kitpvp.game.Infobase;
import ltd.pulsar.kitpvp.game.TemporaryEntityManager;
import ltd.pulsar.kitpvp.listener.AbilityListener;
import ltd.pulsar.kitpvp.listener.ArenaListener;
import ltd.pulsar.kitpvp.listener.ArrowListener;
import ltd.pulsar.kitpvp.listener.AttackListener;
import ltd.pulsar.kitpvp.listener.ChatListener;
import ltd.pulsar.kitpvp.listener.DeathListener;
import ltd.pulsar.kitpvp.listener.HitListener;
import ltd.pulsar.kitpvp.listener.ItemListener;
import ltd.pulsar.kitpvp.listener.JoinListener;
import ltd.pulsar.kitpvp.listener.LeaveListener;
import ltd.pulsar.kitpvp.listener.MenuListener;
import ltd.pulsar.kitpvp.listener.SignListener;
import ltd.pulsar.kitpvp.listener.SoupListener;
import ltd.pulsar.kitpvp.listener.TrackerListener;
import ltd.pulsar.kitpvp.sumo.SumoCommand;
import ltd.pulsar.kitpvp.sumo.SumoEventManager;
import ltd.pulsar.kitpvp.sumo.SumoListener;
import ltd.pulsar.kitpvp.util.CacheManager;
import ltd.pulsar.kitpvp.util.Metrics;
import ltd.pulsar.kitpvp.util.Placeholders;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import ltd.pulsar.kitpvp.util.Updater;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

public class Game extends JavaPlugin implements Listener {
   private static Game instance;
   private static String prefix = "None";
   private Arena arena;
   private SumoEventManager sumoEventManager;
   private TemporaryEntityManager temporaryEntityManager;
   private Infobase database;
   private KitUnlocks kitUnlocks;
   private Bounties bounties;
   private Resources resources;
   private String updateVersion = "Error";
   private boolean needsUpdate = false;
   private boolean hasPlaceholderAPI = false;
   private boolean hasWorldGuard = false;

   public void onEnable() {
      Toolkit.printToConsole("&7[&b&lKIT-PVP&7] &7Enabling &bKitPvP &7version &b" + this.getDescription().getVersion() + "&7...");
      instance = this;
      this.resources = new Resources(this);
      prefix = this.resources.getMessages().fetchString("Messages.General.Prefix");
      this.database = new Infobase(this);
      this.kitUnlocks = new KitUnlocks(this);
      this.arena = new Arena(this, this.resources);
      this.bounties = new Bounties(this);
      this.sumoEventManager = new SumoEventManager(this);
      this.temporaryEntityManager = new TemporaryEntityManager(this);
      PluginManager pm = Bukkit.getPluginManager();
      pm.registerEvents(this, this);
      pm.registerEvents(new EventListener(this), this);
      pm.registerEvents(new ArenaListener(this), this);
      pm.registerEvents(new JoinListener(this), this);
      pm.registerEvents(new LeaveListener(this), this);
      pm.registerEvents(new ArrowListener(this), this);
      pm.registerEvents(new DeathListener(this), this);
      pm.registerEvents(new HitListener(this), this);
      pm.registerEvents(new AttackListener(this), this);
      pm.registerEvents(new ItemListener(this), this);
      pm.registerEvents(new SoupListener(this), this);
      pm.registerEvents(new ChatListener(this), this);
      pm.registerEvents(new SignListener(this), this);
      pm.registerEvents(new AliasCommand(this), this);
      pm.registerEvents(new AbilityListener(this), this);
      pm.registerEvents(new TrackerListener(this), this);
      pm.registerEvents(new MenuListener(this), this);
      pm.registerEvents(new SumoListener(this, this.sumoEventManager), this);
      pm.registerEvents(this.temporaryEntityManager, this);
      pm.registerEvents(this.kitUnlocks, this);
      pm.registerEvents(this.bounties, this);
      pm.registerEvents(this.getArena().getKillStreaks(), this);
      this.getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
      MainCommand mainCommand = new MainCommand(this);
      this.getCommand("kitpvp").setExecutor(mainCommand);
      this.getCommand("kitpvp").setTabCompleter(mainCommand);
      SumoCommand sumoCommand = new SumoCommand(this, this.sumoEventManager);
      this.getCommand("sumo").setExecutor(sumoCommand);
      this.getCommand("sumo").setTabCompleter(sumoCommand);
      new Metrics(this);
      (new BukkitRunnable() {
         public void run() {
            Game.this.checkUpdate();
         }
      }).runTaskAsynchronously(this);
      if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
         Bukkit.getConsoleSender().sendMessage(Toolkit.translate("[&b&lKIT-PVP&7] &7Hooking into &bPlaceholderAPI&7..."));
         new Placeholders(this).register();
         this.hasPlaceholderAPI = true;
      }

      if (Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) {
         Bukkit.getConsoleSender().sendMessage(Toolkit.translate("[&b&lKIT-PVP&7] &7Hooking into &bWorldGuard&7..."));
         this.hasWorldGuard = true;
      }

      this.populateUUIDCacheForOnlinePlayers();
      Toolkit.printToConsole("&7[&b&lKIT-PVP&7] &aDone!");
   }

   private void populateUUIDCacheForOnlinePlayers() {
      if (Bukkit.getOnlinePlayers().size() > 0) {
         for (Player player : Bukkit.getOnlinePlayers()) {
            CacheManager.getUUIDCache().put(player.getName(), player.getUniqueId().toString());
         }
      }
   }

   private void checkUpdate() {
      Updater.of(this)
         .resourceId(27107)
         .handleResponse(
            (versionResponse, version) -> {
               switch (versionResponse) {
                  case FOUND_NEW:
                     Bukkit.getConsoleSender()
                        .sendMessage(Toolkit.translate("&7[&b&lKIT-PVP&7] &aNew version found! Please update to v" + version + " on the Spigot page."));
                     this.needsUpdate = true;
                     this.updateVersion = version;
                     break;
                  case UNAVAILABLE:
                     Bukkit.getConsoleSender().sendMessage(Toolkit.translate("&7[&b&lKIT-PVP&7] &cUnable to perform an update check."));
               }
            }
         )
         .check();
   }

   @EventHandler
   public void onInteract(PlayerInteractEvent e) {
      Player p = e.getPlayer();
      if (this.resources.getConfig().contains("Items.Leave")) {
         if (Toolkit.matchesConfigItem(Toolkit.getHandItemForInteraction(e), this.resources.getConfig(), "Items.Leave")
            && this.resources.getConfig().getBoolean("Items.Leave.Enabled")
            && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            if (this.resources.getConfig().getBoolean("Items.Leave.BungeeCord.Enabled")) {
               ByteArrayDataOutput out = ByteStreams.newDataOutput();
               out.writeUTF("Connect");
               String server = this.resources.getConfig().fetchString("Items.Leave.BungeeCord.Server");
               out.writeUTF(server);
               p.sendPluginMessage(this, "BungeeCord", out.toByteArray());
            }

            e.setCancelled(true);
         }
      }
   }

   public void onDisable() {
      if (this.sumoEventManager != null) {
         this.sumoEventManager.shutdown();
      }
      if (this.temporaryEntityManager != null) {
         this.temporaryEntityManager.despawnAll();
      }
      if (this.bounties != null) {
         this.bounties.shutdown();
      }
   }

   public KitUnlocks getKitUnlocks() {
      return this.kitUnlocks;
   }

   public Bounties getBounties() {
      return this.bounties;
   }

   public boolean hasPlaceholderAPI() {
      return this.hasPlaceholderAPI;
   }

   public boolean hasWorldGuard() {
      return this.hasWorldGuard;
   }

   public boolean needsUpdate() {
      return this.needsUpdate;
   }

   public String getUpdateVersion() {
      return this.updateVersion;
   }

   public static Game getInstance() {
      return instance;
   }

   public Arena getArena() {
      return this.arena;
   }

   public SumoEventManager getSumoEventManager() {
      return this.sumoEventManager;
   }

   public TemporaryEntityManager getTemporaryEntityManager() {
      return this.temporaryEntityManager;
   }

   public Infobase getDatabase() {
      return this.database;
   }

   public static String getPrefix() {
      return prefix;
   }

   public Resources getResources() {
      return this.resources;
   }
}
