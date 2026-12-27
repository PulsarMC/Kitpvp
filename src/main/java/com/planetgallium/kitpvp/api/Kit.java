package com.planetgallium.kitpvp.api;

import com.planetgallium.kitpvp.item.AttributeWriter;
import com.planetgallium.kitpvp.util.AdvancedEnchantmentsHook;
import com.planetgallium.kitpvp.util.Cooldown;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Toolkit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class Kit {
   private final String name;
   private String permission;
   private Cooldown cooldown;
   private int level;
   private int maxHealth;
   private final Map<String, Object> options;
   private final Map<Integer, ItemStack> inventory;
   private final List<PotionEffect> effects;
   private ItemStack kitHelmet;
   private ItemStack kitChestplate;
   private ItemStack kitLeggings;
   private ItemStack kitBoots;
   private ItemStack offhand;
   private ItemStack fill;

   public Kit(String name) {
      this.name = name;
      this.options = new HashMap<>();
      this.inventory = new HashMap<>();
      this.effects = new ArrayList<>();
   }

   public void setPermission(String permission) {
      this.permission = permission;
   }

   public void setCooldown(Cooldown cooldown) {
      this.cooldown = cooldown;
   }

   public void setLevel(int level) {
      this.level = level;
   }

   public void setMaxHealth(int health) {
      this.maxHealth = health;
   }

   public void setOption(String key, Object value) {
      this.options.put(key, value);
   }

   public void setInventoryItem(int slot, ItemStack item) {
      this.inventory.put(slot, item);
   }

   public void addEffect(PotionEffectType type, int amplifierNonZeroBased, int durationSeconds) {
      PotionEffect effect = new PotionEffect(type, Toolkit.parsePotionEffectDuration(durationSeconds), amplifierNonZeroBased - 1);
      this.effects.add(effect);
   }

   public void setHelmet(ItemStack helmet) {
      this.kitHelmet = helmet;
   }

   public void setChestplate(ItemStack chestplate) {
      this.kitChestplate = chestplate;
   }

   public void setLeggings(ItemStack leggings) {
      this.kitLeggings = leggings;
   }

   public void setBoots(ItemStack boots) {
      this.kitBoots = boots;
   }

   public void setOffhand(ItemStack offhand) {
      this.offhand = offhand;
   }

   public void setFill(ItemStack fill) {
      this.fill = fill;
   }

   private static boolean isEmpty(ItemStack item) {
      return item == null || item.getType().isAir();
   }

   public void apply(Player player) {
      List<ItemStack> overflowItems = new ArrayList<>();
      boolean addOverflowItems = (Boolean)this.options.get("AddOverflowItemsOnKit");
      if (this.kitHelmet != null) {
         if (isEmpty(player.getInventory().getHelmet())) {
            player.getInventory().setHelmet(this.kitHelmet.clone());
         } else {
            overflowItems.add(this.kitHelmet.clone());
         }
      }

      if (this.kitChestplate != null) {
         if (isEmpty(player.getInventory().getChestplate())) {
            player.getInventory().setChestplate(this.kitChestplate.clone());
         } else {
            overflowItems.add(this.kitChestplate.clone());
         }
      }

      if (this.kitLeggings != null) {
         if (isEmpty(player.getInventory().getLeggings())) {
            player.getInventory().setLeggings(this.kitLeggings.clone());
         } else {
            overflowItems.add(this.kitLeggings.clone());
         }
      }

      if (this.kitBoots != null) {
         if (isEmpty(player.getInventory().getBoots())) {
            player.getInventory().setBoots(this.kitBoots.clone());
         } else {
            overflowItems.add(this.kitBoots.clone());
         }
      }

      Toolkit.setMaxHealth(player, this.maxHealth);

      for (int i = 0; i < 36; i++) {
         if (addOverflowItems && this.inventory.containsKey(i) && !isEmpty(player.getInventory().getItem(i))) {
            overflowItems.add(this.inventory.get(i).clone());
         } else if (this.inventory.get(i) != null) {
            player.getInventory().setItem(i, this.inventory.get(i).clone());
         }
      }

      if (this.offhand != null && Toolkit.versionToNumber() >= 19) {
         player.getInventory().setItemInOffHand(this.offhand.clone());
      }

      if (addOverflowItems) {
         this.giveOverflowItems(player, overflowItems);
      }

      if (this.fill != null) {
         for (int i = 0; i < 36; i++) {
            if (isEmpty(player.getInventory().getItem(i))) {
               player.getInventory().setItem(i, this.fill.clone());
            }
         }
      }

      this.effects.stream().forEach(effect -> player.addPotionEffect(effect));
      player.updateInventory();
      AdvancedEnchantmentsHook.reapplyArmor(player);
   }

   private void giveOverflowItems(Player p, List<ItemStack> overflowItems) {
      for (int i = 0; i < 36; i++) {
         if (isEmpty(p.getInventory().getItem(i))) {
            if (overflowItems.size() < 1) {
               return;
            }

            p.getInventory().setItem(i, overflowItems.get(0));
            overflowItems.remove(0);
         }
      }

      boolean dropRemainingOverflowItems = (Boolean)this.options.get("DropRemainingOverflowItemsOnKit");
      if (dropRemainingOverflowItems) {
         for (ItemStack remainingOverflowItem : overflowItems) {
            p.getWorld().dropItem(p.getLocation(), remainingOverflowItem);
         }

         String overflowItemsDropMessage = (String)this.options.get("Message-OverflowItemsDropped");
         p.sendMessage(overflowItemsDropMessage.replace("%number%", String.valueOf(overflowItems.size())));
      } else {
         String overflowItemsLostMessage = (String)this.options.get("Message-OverflowItemsLost");
         p.sendMessage(overflowItemsLostMessage.replace("%number%", String.valueOf(overflowItems.size())));
      }
   }

   public void toResource(Resource resource) {
      resource.set("Kit.Permission", this.permission != null ? this.permission : "kp.kit." + this.name);
      resource.set("Kit.Cooldown", this.cooldown != null ? this.cooldown.formatted(true) : 0);
      resource.set("Kit.Level", this.level);
      resource.set("Kit.Health", this.maxHealth);
      resource.save();
      AttributeWriter.itemStackToResource(resource, "Inventory.Armor.Helmet", this.kitHelmet);
      AttributeWriter.itemStackToResource(resource, "Inventory.Armor.Chestplate", this.kitChestplate);
      AttributeWriter.itemStackToResource(resource, "Inventory.Armor.Leggings", this.kitLeggings);
      AttributeWriter.itemStackToResource(resource, "Inventory.Armor.Boots", this.kitBoots);

      for (Integer slot : this.inventory.keySet()) {
         AttributeWriter.itemStackToResource(resource, "Inventory.Items." + slot, this.inventory.get(slot));
      }

      AttributeWriter.itemStackToResource(resource, "Inventory.Items.Offhand", this.offhand);
      AttributeWriter.itemStackToResource(resource, "Inventory.Items.Fill", this.fill);

      for (PotionEffect effect : this.effects) {
         AttributeWriter.potionEffectToResource(resource, "Effects", effect);
      }

      resource.save();
   }

   public String getName() {
      return this.name;
   }

   public String getPermission() {
      return this.permission;
   }

   public Cooldown getCooldown() {
      return this.cooldown;
   }

   public int getLevel() {
      return this.level;
   }

   public int getMaxHealth() {
      return this.maxHealth;
   }

   public Map<Integer, ItemStack> getInventory() {
      return this.inventory;
   }

   public List<PotionEffect> getEffects() {
      return this.effects;
   }

   public ItemStack getHelmet() {
      return this.kitHelmet;
   }

   public ItemStack getChestplate() {
      return this.kitChestplate;
   }

   public ItemStack getLeggings() {
      return this.kitLeggings;
   }

   public ItemStack getBoots() {
      return this.kitBoots;
   }

   public ItemStack getFill() {
      return this.fill;
   }
}
