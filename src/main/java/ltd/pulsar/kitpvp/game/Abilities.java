package ltd.pulsar.kitpvp.game;

import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.api.Ability;
import ltd.pulsar.kitpvp.util.Cooldown;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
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

      if (resource.contains("Mount")) {
         String type = resource.fetchString("Mount.Type");
         int duration = resource.contains("Mount.Duration") ? resource.getInt("Mount.Duration") : 15;
         String armor = resource.contains("Mount.Armor") ? resource.fetchString("Mount.Armor") : null;
         double speed = resource.contains("Mount.Speed") ? resource.getDouble("Mount.Speed") : 0.0;
         double jump = resource.contains("Mount.Jump") ? resource.getDouble("Mount.Jump") : 0.0;
         double health = resource.contains("Mount.Health") ? resource.getDouble("Mount.Health") : 0.0;
         String customName = resource.contains("Mount.Name") ? resource.fetchString("Mount.Name") : null;
         ability.setMount(new Ability.MountConfig(type, duration, armor, speed, jump, health, customName));
      }

      if (resource.contains("Summon")) {
         String type = resource.fetchString("Summon.Type");
         int count = resource.contains("Summon.Count") ? Math.max(1, resource.getInt("Summon.Count")) : 1;
         int duration = resource.contains("Summon.Duration") ? resource.getInt("Summon.Duration") : 12;
         double health = resource.contains("Summon.Health") ? resource.getDouble("Summon.Health") : 0.0;
         String customName = resource.contains("Summon.Name") ? resource.fetchString("Summon.Name") : null;
         int speedAmp = resource.contains("Summon.Speed") ? resource.getInt("Summon.Speed") : 0;
         int strengthAmp = resource.contains("Summon.Strength") ? resource.getInt("Summon.Strength") : 0;
         boolean baby = resource.contains("Summon.Baby") && resource.getBoolean("Summon.Baby");
         ability.setSummon(new Ability.SummonConfig(type, count, duration, health, customName, speedAmp, strengthAmp, baby));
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
