package com.planetgallium.kitpvp.game;

import com.planetgallium.kitpvp.Game;
import com.planetgallium.kitpvp.api.Ability;
import com.planetgallium.kitpvp.util.Cooldown;
import com.planetgallium.kitpvp.util.Resource;
import com.planetgallium.kitpvp.util.Resources;
import com.planetgallium.kitpvp.util.Toolkit;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffectType;

public class Abilities {
   private final Resources resources;
   private final Map<Abilities.AbilityActivatorMetaData, Ability> activatorDataToAbility;

   public Abilities(Game plugin) {
      this.resources = plugin.getResources();
      this.activatorDataToAbility = new HashMap<>();
      this.rebuildCache();
   }

   public void rebuildCache() {
      for (Resource abilityResource : this.resources.getAbilityResources()) {
         Ability ability = this.getAbilityFromResource(abilityResource);
         Abilities.AbilityActivatorMetaData activatorMetaData = new Abilities.AbilityActivatorMetaData(ability.getActivator());
         this.activatorDataToAbility.put(activatorMetaData, ability);
      }
   }

   public Ability getAbilityByActivator(ItemStack potentialActivator) {
      return this.activatorDataToAbility.get(new Abilities.AbilityActivatorMetaData(potentialActivator));
   }

   private Ability getAbilityFromResource(Resource resource) {
      Ability ability = new Ability(resource.getName());
      ItemStack activator = Toolkit.safeItemStack(resource.fetchString("Activator.Material"));
      ItemMeta activatorMeta = activator.getItemMeta();
      activatorMeta.setDisplayName(resource.fetchString("Activator.Name"));
      activator.setItemMeta(activatorMeta);
      ability.setActivator(activator);
      if (resource.contains("Cooldown")) {
         String formattedCooldown = resource.fetchString("Cooldown.Cooldown");
         ability.setCooldown(new Cooldown(formattedCooldown));
      }

      if (resource.contains("Message")) {
         ability.setMessage(resource.fetchString("Message.Message"));
      }

      if (resource.contains("Sound")) {
         Sound abilitySound = Toolkit.safeSound(resource.fetchString("Sound.Sound"));
         int abilitySoundPitch = resource.getInt("Sound.Pitch");
         int abilitySoundVolume = resource.getInt("Sound.Volume");
         ability.setSound(abilitySound, abilitySoundPitch, abilitySoundVolume);
      }

      if (resource.contains("Effects")) {
         ConfigurationSection effectSection = resource.getConfigurationSection("Effects");

         for (String effectName : effectSection.getKeys(false)) {
            PotionEffectType effectType = Toolkit.safePotionEffectType(effectName);
            int amplifier = resource.contains("Effects." + effectName + ".Amplifier")
               ? resource.getInt("Effects." + effectName + ".Amplifier")
               : resource.getInt("Effects." + effectName + ".Level");
            int duration = resource.getInt("Effects." + effectName + ".Duration");
            ability.addEffect(effectType, amplifier, duration);
         }
      }

      if (resource.contains("Commands")) {
         for (String command : resource.getStringList("Commands")) {
            ability.addCommand(command);
         }
      }

      return ability;
   }

   public class AbilityActivatorMetaData {
      private final String materialName;
      private String displayName;

      public AbilityActivatorMetaData(ItemStack buildFromItem) {
         this.materialName = buildFromItem.getType().toString();
         if (buildFromItem.hasItemMeta()) {
            ItemMeta itemMeta = buildFromItem.getItemMeta();
            if (itemMeta.hasDisplayName()) {
               this.displayName = itemMeta.getDisplayName();
            }
         }
      }

      @Override
      public boolean equals(Object otherObject) {
         if (!(otherObject instanceof Abilities.AbilityActivatorMetaData)) {
            return false;
         }

         Abilities.AbilityActivatorMetaData otherAbilityData = (Abilities.AbilityActivatorMetaData)otherObject;
         return Objects.equals(this.displayName, otherAbilityData.getDisplayName()) && Objects.equals(this.materialName, otherAbilityData.getMaterialName());
      }

      @Override
      public int hashCode() {
         return Objects.hash(this.displayName, this.materialName);
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public String getMaterialName() {
         return this.materialName;
      }
   }
}
