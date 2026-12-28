package ltd.pulsar.kitpvp.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.api.Ability;
import ltd.pulsar.kitpvp.util.Toolkit;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.PiglinAbstract;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Steerable;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class TemporaryEntityManager implements Listener {
   private final Game plugin;
   private final Map<UUID, UUID> entityToOwner = new HashMap<>();
   private final Map<UUID, Set<UUID>> ownerToEntities = new HashMap<>();
   private final Map<UUID, UUID> ownerActiveMount = new HashMap<>();
   private final Set<UUID> activeMounts = new HashSet<>();
   private final Set<UUID> activeSummons = new HashSet<>();
   private BukkitTask aiTask;

   public TemporaryEntityManager(Game plugin) {
      this.plugin = plugin;
      this.startTargetTask();
   }

   private void startTargetTask() {
      this.aiTask = (new BukkitRunnable() {
         public void run() {
            Iterator<UUID> it = TemporaryEntityManager.this.activeSummons.iterator();
            while (it.hasNext()) {
               UUID entityId = it.next();
               Entity entity = Bukkit.getEntity(entityId);
               if (entity == null || !entity.isValid() || entity.isDead()) {
                  it.remove();
                  TemporaryEntityManager.this.untrack(entityId);
                  continue;
               }
               UUID ownerId = TemporaryEntityManager.this.entityToOwner.get(entityId);
               if (ownerId == null) {
                  continue;
               }
               if (entity instanceof Mob) {
                  Mob mob = (Mob)entity;
                  LivingEntity current = mob.getTarget();
                  if (current == null || !current.isValid() || current.isDead()
                     || current.getUniqueId().equals(ownerId)
                     || ownerId.equals(TemporaryEntityManager.this.entityToOwner.get(current.getUniqueId()))) {
                     Player nearest = TemporaryEntityManager.this.findNearestEnemy(mob, ownerId);
                     mob.setTarget(nearest);
                  }
               }
               if (entity instanceof Bee) {
                  ((Bee)entity).setAnger(200);
               }
            }
         }
      }).runTaskTimer(this.plugin, 10L, 10L);
   }

   private Player findNearestEnemy(Entity source, UUID ownerId) {
      Player best = null;
      double bestDistSq = 28.0 * 28.0;
      Location srcLoc = source.getLocation();
      boolean noKitProtection = this.plugin.getResources().getConfig().getBoolean("Arena.NoKitProtection");

      for (Player p : source.getWorld().getPlayers()) {
         if (p.getUniqueId().equals(ownerId)) {
            continue;
         }
         if (p.isDead() || p.getGameMode() == GameMode.SPECTATOR || p.getGameMode() == GameMode.CREATIVE || p.hasMetadata("NPC")) {
            continue;
         }
         if (noKitProtection && !this.plugin.getArena().getKits().playerHasKit(p.getName())) {
            continue;
         }
         double distSq = p.getLocation().distanceSquared(srcLoc);
         if (distSq < bestDistSq) {
            bestDistSq = distSq;
            best = p;
         }
      }
      return best;
   }

   public void spawnMount(Player owner, Ability.MountConfig cfg) {
      EntityType type = parseEntityType(cfg.type);
      if (type == null) {
         Toolkit.printToConsole("&7[&b&lKIT-PVP&7] &cInvalid mount EntityType: " + cfg.type);
         return;
      }

      // Despawn owner's previous mount if still active
      UUID prevMountId = this.ownerActiveMount.remove(owner.getUniqueId());
      if (prevMountId != null) {
         this.despawnEntity(prevMountId);
      }

      Location spawnLoc = owner.getLocation();
      Entity spawned = owner.getWorld().spawnEntity(spawnLoc, type);
      if (!(spawned instanceof LivingEntity)) {
         spawned.remove();
         return;
      }

      LivingEntity mount = (LivingEntity)spawned;
      mount.setRemoveWhenFarAway(false);
      mount.setPersistent(false);

      if (mount instanceof Ageable) {
         ((Ageable)mount).setAdult();
      }
      if (mount instanceof Tameable) {
         Tameable t = (Tameable)mount;
         t.setTamed(true);
         t.setOwner(owner);
      }
      if (mount instanceof AbstractHorse) {
         AbstractHorse horse = (AbstractHorse)mount;
         horse.setTamed(true);
         horse.setOwner(owner);
         horse.getInventory().setSaddle(new ItemStack(Material.SADDLE));
      }
      if (mount instanceof Steerable) {
         ((Steerable)mount).setSaddle(true);
      }

      EntityEquipment equip = mount.getEquipment();
      if (equip != null) {
         try {
            if (!(mount instanceof AbstractHorse) && !(mount instanceof Steerable)) {
               equip.setItem(EquipmentSlot.SADDLE, new ItemStack(Material.SADDLE));
            }
         } catch (Throwable ignored) {
         }
         if (cfg.armorMaterial != null && !cfg.armorMaterial.isEmpty()) {
            Material armorMat = Toolkit.safeMaterial(cfg.armorMaterial);
            try {
               equip.setItem(EquipmentSlot.BODY, new ItemStack(armorMat));
            } catch (Throwable ignored) {
            }
         }
      }

      if (cfg.health > 0.0) {
         AttributeInstance maxHp = mount.getAttribute(Attribute.MAX_HEALTH);
         if (maxHp != null) {
            maxHp.setBaseValue(cfg.health);
            mount.setHealth(cfg.health);
         }
      }
      if (cfg.speed > 0.0) {
         AttributeInstance spd = mount.getAttribute(Attribute.MOVEMENT_SPEED);
         if (spd != null) {
            spd.setBaseValue(cfg.speed);
         }
         AttributeInstance fly = mount.getAttribute(Attribute.FLYING_SPEED);
         if (fly != null) {
            fly.setBaseValue(cfg.speed);
         }
      }
      if (cfg.jumpStrength > 0.0) {
         AttributeInstance jmp = mount.getAttribute(Attribute.JUMP_STRENGTH);
         if (jmp != null) {
            jmp.setBaseValue(cfg.jumpStrength);
         }
      }

      if (cfg.customName != null && !cfg.customName.isEmpty()) {
         mount.setCustomName(Toolkit.translate(cfg.customName.replace("%player%", owner.getName())));
         mount.setCustomNameVisible(true);
      }

      UUID mountId = mount.getUniqueId();
      this.track(owner.getUniqueId(), mountId, true);
      this.ownerActiveMount.put(owner.getUniqueId(), mountId);
      mount.addPassenger(owner);
      spawnLoc.getWorld().spawnParticle(Particle.CLOUD, spawnLoc.clone().add(0, 1.0, 0), 18, 0.5, 0.4, 0.5, 0.04);

      int durationTicks = Math.max(20, cfg.durationSeconds * 20);
      (new BukkitRunnable() {
         public void run() {
            TemporaryEntityManager.this.despawnEntity(mountId);
         }
      }).runTaskLater(this.plugin, durationTicks);
   }

   public void spawnSummon(Player owner, Ability.SummonConfig cfg) {
      EntityType type = parseEntityType(cfg.type);
      if (type == null) {
         Toolkit.printToConsole("&7[&b&lKIT-PVP&7] &cInvalid summon EntityType: " + cfg.type);
         return;
      }

      Location baseLoc = owner.getLocation();
      List<UUID> spawnedIds = new ArrayList<>();
      int count = Math.max(1, cfg.count);

      for (int i = 0; i < count; i++) {
         double angle = (2.0 * Math.PI * i) / count;
         double radius = count == 1 ? 1.5 : 2.0;
         Location loc = baseLoc.clone().add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius);
         Entity entity = owner.getWorld().spawnEntity(loc, type);
         if (!(entity instanceof LivingEntity)) {
            entity.remove();
            continue;
         }
         LivingEntity living = (LivingEntity)entity;
         living.setRemoveWhenFarAway(false);
         living.setPersistent(false);

         if (living instanceof Ageable) {
            if (cfg.baby) {
               ((Ageable)living).setBaby();
            } else {
               ((Ageable)living).setAdult();
            }
         }
         if (living instanceof Tameable) {
            Tameable t = (Tameable)living;
            t.setTamed(true);
            t.setOwner(owner);
         }
         if (living instanceof Wolf) {
            ((Wolf)living).setAngry(true);
         }
         if (living instanceof Bee) {
            ((Bee)living).setAnger(cfg.durationSeconds * 20 + 100);
         }
         if (living instanceof Slime) {
            ((Slime)living).setSize(2);
         }
         if (living instanceof PiglinAbstract) {
            ((PiglinAbstract)living).setImmuneToZombification(true);
         }

         if (cfg.health > 0.0) {
            AttributeInstance maxHp = living.getAttribute(Attribute.MAX_HEALTH);
            if (maxHp != null) {
               maxHp.setBaseValue(cfg.health);
               living.setHealth(cfg.health);
            }
         }

         int durTicks = Math.max(20, cfg.durationSeconds * 20);
         if (cfg.speedAmplifier > 0) {
            living.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, durTicks + 40, cfg.speedAmplifier - 1, false, false));
         }
         if (cfg.strengthAmplifier > 0) {
            living.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, durTicks + 40, cfg.strengthAmplifier - 1, false, false));
         }

         if (cfg.customName != null && !cfg.customName.isEmpty()) {
            living.setCustomName(Toolkit.translate(cfg.customName.replace("%player%", owner.getName())));
            living.setCustomNameVisible(true);
         }

         UUID eid = living.getUniqueId();
         this.track(owner.getUniqueId(), eid, false);
         spawnedIds.add(eid);

         if (living instanceof Mob) {
            Player nearest = this.findNearestEnemy(living, owner.getUniqueId());
            if (nearest != null) {
               ((Mob)living).setTarget(nearest);
            }
         }
         loc.getWorld().spawnParticle(Particle.POOF, loc.clone().add(0, 0.6, 0), 8, 0.3, 0.3, 0.3, 0.02);
      }

      int durationTicks = Math.max(20, cfg.durationSeconds * 20);
      (new BukkitRunnable() {
         public void run() {
            for (UUID eid : spawnedIds) {
               TemporaryEntityManager.this.despawnEntity(eid);
            }
         }
      }).runTaskLater(this.plugin, durationTicks);
   }

   private void track(UUID ownerId, UUID entityId, boolean isMount) {
      this.entityToOwner.put(entityId, ownerId);
      this.ownerToEntities.computeIfAbsent(ownerId, k -> new HashSet<>()).add(entityId);
      if (isMount) {
         this.activeMounts.add(entityId);
      } else {
         this.activeSummons.add(entityId);
      }
   }

   private void untrack(UUID entityId) {
      UUID ownerId = this.entityToOwner.remove(entityId);
      this.activeMounts.remove(entityId);
      this.activeSummons.remove(entityId);
      if (ownerId != null) {
         Set<UUID> set = this.ownerToEntities.get(ownerId);
         if (set != null) {
            set.remove(entityId);
            if (set.isEmpty()) {
               this.ownerToEntities.remove(ownerId);
            }
         }
         if (entityId.equals(this.ownerActiveMount.get(ownerId))) {
            this.ownerActiveMount.remove(ownerId);
         }
      }
   }

   public void despawnEntity(UUID entityId) {
      this.untrack(entityId);
      Entity entity = Bukkit.getEntity(entityId);
      if (entity != null && entity.isValid()) {
         Location loc = entity.getLocation();
         entity.eject();
         entity.remove();
         if (loc.getWorld() != null) {
            loc.getWorld().spawnParticle(Particle.CLOUD, loc.clone().add(0, 0.7, 0), 10, 0.3, 0.3, 0.3, 0.02);
         }
      }
   }

   public void despawnAll(UUID ownerId) {
      Set<UUID> owned = this.ownerToEntities.remove(ownerId);
      this.ownerActiveMount.remove(ownerId);
      if (owned == null) {
         return;
      }
      for (UUID eid : new ArrayList<>(owned)) {
         this.despawnEntity(eid);
      }
   }

   public void despawnAll() {
      if (this.aiTask != null) {
         this.aiTask.cancel();
         this.aiTask = null;
      }
      for (UUID eid : new ArrayList<>(this.entityToOwner.keySet())) {
         this.despawnEntity(eid);
      }
      this.entityToOwner.clear();
      this.ownerToEntities.clear();
      this.ownerActiveMount.clear();
      this.activeMounts.clear();
      this.activeSummons.clear();
   }

   private static EntityType parseEntityType(String name) {
      if (name == null || name.isEmpty()) {
         return null;
      }
      try {
         return EntityType.valueOf(name.trim().toUpperCase());
      } catch (IllegalArgumentException ex) {
         return null;
      }
   }

   @EventHandler(priority = EventPriority.HIGH)
   public void onTarget(EntityTargetLivingEntityEvent e) {
      UUID ownerId = this.entityToOwner.get(e.getEntity().getUniqueId());
      if (ownerId == null || e.getTarget() == null) {
         return;
      }
      UUID targetId = e.getTarget().getUniqueId();
      if (ownerId.equals(targetId) || ownerId.equals(this.entityToOwner.get(targetId))) {
         e.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.HIGH)
   public void onDamage(EntityDamageByEntityEvent e) {
      Entity damager = e.getDamager();
      if (damager instanceof Projectile && ((Projectile)damager).getShooter() instanceof Entity) {
         damager = (Entity)((Projectile)damager).getShooter();
      }
      UUID damagerOwner = this.entityToOwner.get(damager.getUniqueId());
      UUID victimOwner = this.entityToOwner.get(e.getEntity().getUniqueId());

      // Prevent summons from hurting their owner or allied summons/mounts
      if (damagerOwner != null) {
         if (damagerOwner.equals(e.getEntity().getUniqueId()) || damagerOwner.equals(victimOwner)) {
            e.setCancelled(true);
            return;
         }
         // Credit summon damage to owner for KitPvP kill tracking
         if (e.getEntity() instanceof Player) {
            Player owner = Bukkit.getPlayer(damagerOwner);
            if (owner != null) {
               this.plugin.getArena().getHitCache().put(e.getEntity().getName(), owner.getName());
            }
         }
      }

      // Prevent owner from accidentally hurting their own mount or summon
      if (victimOwner != null && victimOwner.equals(damager.getUniqueId())) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void onDeath(EntityDeathEvent e) {
      UUID eid = e.getEntity().getUniqueId();
      if (this.entityToOwner.containsKey(eid)) {
         e.getDrops().clear();
         e.setDroppedExp(0);
         this.untrack(eid);
      }
   }

   @EventHandler
   public void onInventoryOpen(InventoryOpenEvent e) {
      if (e.getInventory().getHolder() instanceof Entity) {
         Entity holder = (Entity)e.getInventory().getHolder();
         if (this.activeMounts.contains(holder.getUniqueId())) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent e) {
      this.despawnAll(e.getPlayer().getUniqueId());
   }
}
