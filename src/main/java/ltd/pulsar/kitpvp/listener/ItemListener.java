package ltd.pulsar.kitpvp.listener;

import ltd.pulsar.kitpvp.Game;
import com.cryptomorin.xseries.XMaterial;
import ltd.pulsar.kitpvp.api.Kit;
import ltd.pulsar.kitpvp.game.Arena;
import ltd.pulsar.kitpvp.game.Utilities;
import ltd.pulsar.kitpvp.util.CacheManager;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Egg;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

public class ItemListener implements Listener {
   private final Game plugin;
   private final Arena arena;
   private final Utilities utilities;
   private final Resources resources;
   private final Resource config;
   private final Resource abilities;

   public ItemListener(Game plugin) {
      this.plugin = plugin;
      this.arena = plugin.getArena();
      this.utilities = plugin.getArena().getUtilities();
      this.resources = plugin.getResources();
      this.config = this.resources.getConfig();
      this.abilities = this.resources.getAbilities();
   }

   @EventHandler
   public void onInteract(PlayerInteractEvent e) {
      Player p = e.getPlayer();
      if (Toolkit.inArena(p) && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK)) {
         ItemStack interactedItem = Toolkit.getHandItemForInteraction(e);
         ItemMeta interactedItemMeta = interactedItem.getItemMeta();
         if (this.isAbility(p, interactedItem, "Kangaroo", "SADDLE")) {
            this.kangarooAbility(e, p, interactedItem);
         } else if (this.isAbility(p, interactedItem, "Soldier", "IRON_HOE")) {
            this.soldierAbility(e, p, interactedItem);
         } else if (this.isAbility(p, interactedItem, "Warper", "ENDER_EYE")) {
            this.warperAbility(e, p, interactedItem);
         } else if (this.isAbility(p, interactedItem, "Ninja", "NETHER_STAR")) {
            this.ninjaAbility(e, p, interactedItem);
         } else if (this.isAbility(p, interactedItem, "Bomber", "COAL")) {
            this.bomberAbility(e, p, interactedItem);
         } else if (this.isAbility(p, interactedItem, "Witch", "GLASS_BOTTLE")) {
            e.setCancelled(true);
            CacheManager.getPotionSwitcherUsers().add(p.getName());
            Toolkit.setHandItemForInteraction(e, this.createWitchPotion());
         } else if (this.isSplashPotion(interactedItem)) {
            this.witchAbility(e, p, interactedItem, interactedItemMeta);
         } else if ((Toolkit.hasMatchingMaterial(interactedItem, "SLIME_BALL") || Toolkit.hasMatchingMaterial(interactedItem, "MAGMA_CREAM"))
            && interactedItem.hasItemMeta()) {
            this.archerAbility(e, p, interactedItem, interactedItemMeta);
         } else if (Toolkit.hasMatchingMaterial(interactedItem, "TNT")) {
            this.specialTNT(e, p, interactedItem);
         }

         if (this.config.contains("Items.Kits") && Toolkit.hasMatchingMaterial(interactedItem, this.config.fetchString("Items.Kits.Material"))) {
            if (Toolkit.hasMatchingDisplayName(interactedItem, this.config.fetchString("Items.Kits.Name"))) {
               Toolkit.runCommands(p, this.config.getStringList("Items.Kits.Commands"), "none", "none");
               if (this.config.getBoolean("Items.Kits.Menu")) {
                  this.arena.getMenus().getKitMenu().open(p);
               }

               e.setCancelled(true);
            }
         } else if (interactedItem.hasItemMeta()) {
            ConfigurationSection items = this.config.getConfigurationSection("Items");

            for (String identifier : items.getKeys(false)) {
               String itemPath = "Items." + identifier;
               if (!this.config.getBoolean(itemPath + ".Enabled")) {
                  return;
               }

               String itemMaterialName = this.config.fetchString(itemPath + ".Material");
               if (Toolkit.hasMatchingMaterial(interactedItem, itemMaterialName)
                  && Toolkit.hasMatchingDisplayName(interactedItem, this.config.fetchString(itemPath + ".Name"))) {
                  Toolkit.runCommands(p, this.config.getStringList(itemPath + ".Commands"), "none", "none");
                  e.setCancelled(true);
               }
            }
         }
      }
   }

   public boolean isAbility(Player p, ItemStack interactedItem, String kitName, String abilityMaterialName) {
      return interactedItem.getType() == Toolkit.safeMaterial(abilityMaterialName) && this.isBuiltInAbilityItem(p, kitName, interactedItem);
   }

   @EventHandler
   public void onInteract(PlayerInteractEntityEvent e) {
      Player damager = e.getPlayer();
      if (Toolkit.inArena(damager) && e.getRightClicked().getType() == EntityType.PLAYER) {
         ItemStack interactedItem = Toolkit.getHandItemForInteraction(e);
         Player damagedPlayer = (Player)e.getRightClicked();
         if (this.config.getBoolean("Arena.NoKitProtection") && !this.arena.getKits().playerHasKit(damagedPlayer.getName())) {
            return;
         }

         if (this.isAbility(damager, interactedItem, "Thunderbolt", "BLAZE_ROD")) {
            this.thunderboltAbility(e, damager, damagedPlayer, interactedItem);
         } else if (this.isAbility(damager, interactedItem, "Vampire", "GHAST_TEAR")) {
            this.vampireAbliity(e, damager, damagedPlayer, interactedItem);
         }
      }
   }

   private boolean isBuiltInAbilityItem(Player p, String kitName, ItemStack interactedItem) {
      if (Toolkit.hasMatchingDisplayName(interactedItem, this.abilities.fetchString("Abilities." + kitName + ".Item.Name"))) {
         String abilityPermission = "kp.ability." + kitName.toLowerCase();
         if (p.hasPermission(abilityPermission)) {
            if (this.config.getBoolean("Arena.AbilitiesRequireKit") && !this.arena.getKits().playerHasKit(p.getName())) {
               p.sendMessage(this.resources.getMessages().fetchString("Messages.Error.Kit"));
               return false;
            }

            return this.utilities.isCombatActionPermittedInRegion(p);
         }

         p.sendMessage(this.resources.getMessages().fetchString("Messages.General.Permission").replace("%permission%", abilityPermission));
      }

      return false;
   }

   private void useBuiltInAbilityItem(Event e, Player p, Player clicked, ItemStack abilityItem, String kitName) {
      String abilityPrefix = "Abilities." + kitName;
      if (this.abilities.getBoolean(abilityPrefix + ".Message.Enabled")) {
         String abilityMessage = this.abilities.fetchString(abilityPrefix + ".Message.Message");
         if (clicked != null) {
            abilityMessage = abilityMessage.replace("%player%", clicked.getName());
         }

         p.sendMessage(abilityMessage);
      }

      abilityItem.setAmount(abilityItem.getAmount() - 1);
      Toolkit.setHandItemForInteraction(e, abilityItem);
      if (this.abilities.getBoolean(abilityPrefix + ".Sound.Enabled")) {
         Toolkit.playSoundToPlayer(p, this.abilities.fetchString(abilityPrefix + ".Sound.Sound"), this.abilities.getInt(abilityPrefix + ".Sound.Pitch"));
      }
   }

   private void kangarooAbility(PlayerInteractEvent e, Player p, ItemStack abilityItem) {
      p.setVelocity(new Vector(0, 2, 0));
      p.setFallDistance(this.config.getBoolean("Arena.PreventFallDamage") ? -1000000.0F : -30.0F);
      this.useBuiltInAbilityItem(e, p, p, abilityItem, "Kangaroo");
   }

   private void soldierAbility(PlayerInteractEvent e, Player p, ItemStack abilityItem) {
      Snowball ammo = (Snowball)p.launchProjectile(Snowball.class);
      ammo.setCustomName("bullet");
      ammo.setVelocity(p.getLocation().getDirection().multiply(2.5));
      this.useBuiltInAbilityItem(e, p, p, abilityItem, "Soldier");
   }

   private void specialTNT(PlayerInteractEvent e, Player p, ItemStack abilityItem) {
      if (this.config.getBoolean("TNT.Enabled") && Toolkit.hasMatchingDisplayName(abilityItem, this.config.fetchString("TNT.Name"))) {
         if (!this.utilities.isCombatActionPermittedInRegion(p)) {
            return;
         }

         Location handLocation = p.getLocation();
         handLocation.setY(handLocation.getY() + 1.0);
         Vector direction = handLocation.getDirection();
         Entity entity = p.getWorld().spawn(handLocation, TNTPrimed.class);
         entity.setVelocity(direction.multiply(1.5));
         entity.setCustomName(p.getName());
         e.setCancelled(true);
         this.useBuiltInAbilityItem(e, p, p, abilityItem, "none");
      }
   }

   private void warperAbility(PlayerInteractEvent e, final Player p, ItemStack abilityItem) {
      e.setCancelled(true);
      String[] nearestData = Toolkit.getNearestPlayer(p, this.config.getInt("PlayerTracker.TrackBelowY"));
      if (Bukkit.getServer().getOnlinePlayers().size() > 1 && nearestData != null) {
         String nearestPlayerUsername = nearestData[0];
         final Location nearestPlayerLocation = Bukkit.getPlayer(nearestPlayerUsername).getLocation();
         if (this.arena.getKits().playerHasKit(nearestPlayerUsername)) {
            (new BukkitRunnable() {
               public void run() {
                  p.teleport(nearestPlayerLocation);
               }
            }).runTaskLater(this.plugin, 5L);
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 5));
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 80, 5));
            this.useBuiltInAbilityItem(e, p, p, abilityItem, "Warper");
         } else {
            p.sendMessage(this.resources.getMessages().fetchString("Messages.Other.Players"));
         }
      } else {
         p.sendMessage(this.resources.getMessages().fetchString("Messages.Other.Players"));
      }
   }

   private void ninjaAbility(PlayerInteractEvent e, final Player p, ItemStack abilityItem) {
      final ItemStack previousHelmet = p.getInventory().getHelmet();
      final ItemStack previousChestplate = p.getInventory().getChestplate();
      final ItemStack previousLeggings = p.getInventory().getLeggings();
      final ItemStack previousBoots = p.getInventory().getBoots();
      p.getInventory().setArmorContents(null);

      for (Entity entity : p.getNearbyEntities(3.0, 3.0, 3.0)) {
         if (entity instanceof Player) {
            Player nearby = (Player)entity;
            nearby.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 100, 0));
            nearby.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 0));
         }
      }

      p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 100, 2));
      p.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 100, 0));
      p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 100, 0));
      this.useBuiltInAbilityItem(e, p, p, abilityItem, "Ninja");
      (new BukkitRunnable() {
         public void run() {
            if (ItemListener.this.arena.getKits().playerHasKit(p.getName())) {
               p.getInventory().setHelmet(previousHelmet);
               p.getInventory().setChestplate(previousChestplate);
               p.getInventory().setLeggings(previousLeggings);
               p.getInventory().setBoots(previousBoots);
            }
         }
      }).runTaskLater(this.plugin, 100L);
   }

   private void bomberAbility(PlayerInteractEvent e, final Player p, ItemStack abilityItem) {
      p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 100, 2));
      (new BukkitRunnable() {
            public int t = 5;

            public void run() {
               if (this.t != 0 && p.getGameMode() != GameMode.SPECTATOR && ItemListener.this.arena.getKits().playerHasKit(p.getName())) {
                  Entity entity = p.getWorld().spawn(p.getLocation(), TNTPrimed.class);
                  entity.setCustomName(p.getName());
                  Toolkit.playSoundToPlayer(
                     p,
                     ItemListener.this.abilities.fetchString("Abilities.Bomber.Sound.Sound"),
                     ItemListener.this.abilities.getInt("Abilities.Bomber.Sound.Pitch")
                  );
                  this.t--;
               } else {
                  this.cancel();
               }
            }
         })
         .runTaskTimer(this.plugin, 0L, 20L);
      this.useBuiltInAbilityItem(e, p, null, abilityItem, "Bomber");
   }

   private void archerAbility(PlayerInteractEvent e, Player p, ItemStack abilityItem, ItemMeta abilityItemMeta) {
      boolean shouldToggleOn = Toolkit.hasMatchingMaterial(abilityItem, "SLIME_BALL");
      String firePath = shouldToggleOn ? "Fire" : "NoFire";
      String fireItem = shouldToggleOn ? "MAGMA_CREAM" : "SLIME_BALL";
      if (Toolkit.hasMatchingDisplayName(abilityItem, this.abilities.fetchString("Abilities.Archer.Item.Fire"))
         || Toolkit.hasMatchingDisplayName(abilityItem, this.abilities.fetchString("Abilities.Archer.Item.NoFire"))) {
         abilityItem.setType(((XMaterial)XMaterial.matchXMaterial(fireItem).get()).parseMaterial());
         abilityItemMeta.setDisplayName(this.abilities.fetchString("Abilities.Archer.Item." + firePath));
         abilityItem.setItemMeta(abilityItemMeta);
         Toolkit.setHandItemForInteraction(e, abilityItem);
         if (this.abilities.getBoolean("Abilities.Archer.Message.Enabled")) {
            p.sendMessage(this.abilities.fetchString("Abilities.Archer.Message." + firePath));
         }

         Toolkit.playSoundToPlayer(p, "UI_BUTTON_CLICK", 1);
      }
   }

   private void witchAbility(PlayerInteractEvent e, final Player p, ItemStack potionItem, ItemMeta abilityItemMeta) {
      if (potionItem.hasItemMeta() && abilityItemMeta.hasLore() && Toolkit.singleLineLoreMatches(potionItem, "X")) {
         final Toolkit.SlotWrapper slotUsed = Toolkit.getSlotUsedForInteraction(e);
         final ItemStack randomizedWitchPotion = this.createWitchPotion();
         (new BukkitRunnable() {
               public void run() {
                  Kit playerKit = ItemListener.this.arena.getKits().getKitOfPlayer(p.getName());
                  if (playerKit != null && CacheManager.getPotionSwitcherUsers().contains(p.getName())) {
                     slotUsed.placeItemInSlot(p, randomizedWitchPotion);
                     if (ItemListener.this.abilities.getBoolean("Abilities.Witch.Message.Enabled")) {
                        p.sendMessage(ItemListener.this.abilities.fetchString("Abilities.Witch.Message.Message"));
                     }

                     Toolkit.playSoundToPlayer(
                        p,
                        ItemListener.this.abilities.fetchString("Abilities.Witch.Sound.Sound"),
                        ItemListener.this.abilities.getInt("Abliities.Witch.Sound.Pitch")
                     );
                     CacheManager.getPotionSwitcherUsers().add(p.getName());
                  }
               }
            })
            .runTaskLater(this.plugin, 100L);
      }
   }

   private void thunderboltAbility(PlayerInteractEntityEvent e, Player damager, Player damagedPlayer, ItemStack abilityItem) {
      damager.getWorld().strikeLightningEffect(e.getRightClicked().getLocation());
      damagedPlayer.damage(4.0);
      damagedPlayer.setFireTicks(100);
      this.useBuiltInAbilityItem(e, damager, damagedPlayer, abilityItem, "Thunderbolt");
   }

   private void vampireAbliity(PlayerInteractEntityEvent e, Player damager, Player damagedPlayer, ItemStack abilityItem) {
      damagedPlayer.damage(4.0);
      Toolkit.playSoundToPlayer(damagedPlayer, "ENTITY_GENERIC_DRINK", -1);
      if (damager.getHealth() <= 16.0) {
         damager.setHealth(damager.getHealth() + 4.0);
         damager.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 1));
      }

      this.useBuiltInAbilityItem(e, damager, damagedPlayer, abilityItem, "Vampire");
   }

   @EventHandler
   public void onProjectileHitsEntity(EntityDamageByEntityEvent e) {
      if (e.isCancelled() || e.getCause() != DamageCause.PROJECTILE) {
         return;
      }

      if (e.getDamager() instanceof Snowball && e.getEntity() instanceof LivingEntity) {
         LivingEntity target = (LivingEntity)e.getEntity();
         Snowball snowball = (Snowball)e.getDamager();
         this.hitBySnowball(e, target, snowball);
      } else if (e.getDamager() instanceof Egg && e.getEntity() instanceof Player) {
         Player damagedPlayer = (Player)e.getEntity();
         Egg egg = (Egg)e.getDamager();
         this.hitByEgg(damagedPlayer, egg);
      }
   }

   private void hitBySnowball(EntityDamageByEntityEvent e, LivingEntity target, Snowball snowball) {
      if (!Toolkit.inArena(target)) {
         return;
      }

      if (target instanceof Player) {
         Player damagedPlayer = (Player)target;
         if (this.config.getBoolean("Arena.NoKitProtection") && !this.arena.getKits().playerHasKit(damagedPlayer.getName())) {
            e.setCancelled(true);
            return;
         }

         if (snowball.getShooter() instanceof Player) {
            Player shooter = (Player)snowball.getShooter();
            if (!damagedPlayer.getName().equals(shooter.getName())) {
               this.arena.getHitCache().put(damagedPlayer.getName(), shooter.getName());
            }
         }
      }

      if (snowball.getCustomName() != null && snowball.getCustomName().equals("bullet")) {
         e.setDamage(4.5);
      } else if (snowball.getItem() != null
         && snowball.getItem().hasItemMeta()
         && snowball.getItem().getItemMeta().hasDisplayName()
         && snowball.getItem().getItemMeta().getDisplayName().contains("Frost Snowballs")) {
         e.setDamage(2.5);
         target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 1));
         target.setFreezeTicks(Math.max(target.getFreezeTicks(), 80));
      } else if (snowball.getShooter() instanceof Player) {
         e.setDamage(1.5);
      }
   }

   private void hitByEgg(Player damagedPlayer, Egg egg) {
      if (Toolkit.hasMatchingDisplayName(egg.getItem(), this.abilities.fetchString("Abilities.Trickster.Item.Name"))
         && Toolkit.inArena(damagedPlayer)
         && this.arena.getKits().playerHasKit(damagedPlayer.getName())
         && egg.getShooter() instanceof Player) {
         Player shooter = (Player)egg.getShooter();
         Location shooterLocation = shooter.getLocation();
         if (!this.utilities.isCombatActionPermittedInRegion(damagedPlayer)) {
            shooter.sendMessage(this.resources.getMessages().fetchString("Messages.Error.PVP"));
            return;
         }

         shooter.teleport(damagedPlayer);
         damagedPlayer.teleport(shooterLocation);
         if (this.abilities.getBoolean("Abilities.Trickster.Message.Enabled")) {
            shooter.sendMessage(this.abilities.fetchString("Abilities.Trickster.Message.Message").replace("%player%", damagedPlayer.getName()));
         }

         if (this.abilities.getBoolean("Abilities.Trickster.Sound.Enabled")) {
            Toolkit.playSoundToPlayer(
               shooter, this.abilities.fetchString("Abilities.Trickster.Sound.Sound"), this.abilities.getInt("Abilities.Trickster.Sound.Pitch")
            );
            Toolkit.playSoundToPlayer(
               damagedPlayer, this.abilities.fetchString("Abilities.Trickster.Sound.Sound"), this.abilities.getInt("Abilities.Trickster.Sound.Pitch")
            );
         }
      }
   }

   @EventHandler
   public void onBowShot(EntityShootBowEvent e) {
      if (e.getEntity() instanceof Player && Toolkit.inArena(e.getEntity())) {
         Player p = (Player)e.getEntity();
         if (!p.hasPermission("kp.ability.archer")) {
            return;
         }

         int ammoSlot = this.getItemByMeta(Material.MAGMA_CREAM, this.abilities.fetchString("Abilities.Archer.Item.Fire"), p);
         if (ammoSlot != -1) {
            ItemStack ammo = p.getInventory().getItem(ammoSlot);
            e.getProjectile().setFireTicks(1000);
            Toolkit.playSoundToPlayer(p, this.abilities.fetchString("Abilities.Archer.Sound.Sound"), this.abilities.getInt("Abilities.Archer.Sound.Pitch"));
            if (ammo.getAmount() == 1) {
               p.getInventory().setItem(ammoSlot, new ItemStack(Material.AIR));
            } else {
               ammo.setAmount(ammo.getAmount() - 1);
            }
         }
      }
   }

   private int getItemByMeta(Material type, String displayName, Player p) {
      int inventorySize = p.getInventory().getSize();

      for (int i = 0; i < inventorySize; i++) {
         ItemStack item = p.getInventory().getItem(i);
         if (item != null && item.getType() == type && Toolkit.hasMatchingDisplayName(item, displayName)) {
            return i;
         }
      }

      return -1;
   }

   private ItemStack createWitchPotion() {
      PotionType randomPotionType = this.randomPotionType();
      ItemStack potionStack = new ItemStack(Material.SPLASH_POTION);
      Toolkit.appendToLore(potionStack, "X");
      PotionMeta potionMeta = (PotionMeta)potionStack.getItemMeta();
      if (potionMeta != null) {
         potionMeta.setBasePotionType(randomPotionType);
         potionStack.setItemMeta(potionMeta);
      }

      return potionStack;
   }

   private PotionType randomPotionType() {
      PotionType potion = PotionType.SLOWNESS;
      Random ran = new Random();
      int chance = ran.nextInt(100);
      if (chance < 10) {
         potion = PotionType.HARMING;
      } else if (chance < 20) {
         potion = PotionType.HEALING;
      } else if (chance < 40) {
         potion = PotionType.POISON;
      } else if (chance < 60) {
         potion = PotionType.REGENERATION;
      } else if (chance < 80) {
         potion = PotionType.SWIFTNESS;
      } else if (chance < 100) {
         potion = PotionType.SLOWNESS;
      }

      return potion;
   }

   public boolean isSplashPotion(ItemStack item) {
      int serverVersion = Toolkit.versionToNumber();
      return Toolkit.hasMatchingMaterial(item, serverVersion == 18 ? "POTION" : "SPLASH_POTION");
   }
}
