package ltd.pulsar.kitpvp.api;

import ltd.pulsar.kitpvp.util.Cooldown;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Toolkit;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Sound;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class Ability {
   private final String name;
   private ItemStack activator;
   private Cooldown cooldown;
   private String message;
   private Sound sound;
   private int soundPitch;
   private int soundVolume;
   private final List<PotionEffect> effects;
   private final List<String> commands;
   private MountConfig mount;
   private SummonConfig summon;

   public Ability(String name) {
      this.name = name;
      this.effects = new ArrayList<>();
      this.commands = new ArrayList<>();
   }

   public void setActivator(ItemStack activator) {
      this.activator = activator;
   }

   public void setCooldown(Cooldown cooldown) {
      this.cooldown = cooldown;
   }

   public void setMessage(String message) {
      this.message = message;
   }

   public void setSound(Sound sound, int pitch, int volume) {
      this.sound = sound;
      this.soundPitch = pitch;
      this.soundVolume = volume;
   }

   public void addEffect(PotionEffectType type, int amplifierNonZeroBased, int durationSeconds) {
      PotionEffect effect = new PotionEffect(type, Toolkit.parsePotionEffectDuration(durationSeconds), amplifierNonZeroBased - 1);
      this.effects.add(effect);
   }

   public void addCommand(String command) {
      this.commands.add(command);
   }

   public void toResource(Resource resource) {
      resource.set("Activator.Name", Toolkit.toNormalColorCodes(this.activator.getItemMeta().getDisplayName()));
      resource.set("Activator.Material", this.activator.getType().toString());
      if (this.cooldown != null) {
         resource.set("Cooldown.Cooldown", this.cooldown.formatted(true));
      }

      resource.set("Message.Message", this.message);
      resource.set("Sound.Sound", this.sound.toString());
      resource.set("Sound.Pitch", this.soundPitch != 0 ? this.soundPitch : null);
      resource.set("Sound.Volume", this.soundVolume != 0 ? this.soundVolume : null);

      for (PotionEffect effect : this.effects) {
         String type = effect.getType().getName();
         int amplifierNonZeroBased = effect.getAmplifier() + 1;
         int durationSeconds = effect.getDuration() / 20;
         resource.set("Effects." + type + ".Amplifier", amplifierNonZeroBased);
         resource.set("Effects." + type + ".Duration", durationSeconds);
      }

      resource.set("Commands", this.commands.toArray());
      resource.save();
   }

   public String getName() {
      return this.name;
   }

   public ItemStack getActivator() {
      return this.activator;
   }

   public Cooldown getCooldown() {
      return this.cooldown;
   }

   public String getMessage() {
      return this.message;
   }

   public Sound getSound() {
      return this.sound;
   }

   public int getSoundPitch() {
      return this.soundPitch;
   }

   public int getSoundVolume() {
      return this.soundVolume;
   }

   public List<PotionEffect> getEffects() {
      return this.effects;
   }

   public List<String> getCommands() {
      return this.commands;
   }

   public MountConfig getMount() {
      return this.mount;
   }

   public void setMount(MountConfig mount) {
      this.mount = mount;
   }

   public SummonConfig getSummon() {
      return this.summon;
   }

   public void setSummon(SummonConfig summon) {
      this.summon = summon;
   }

   public static class MountConfig {
      public final String type;
      public final int durationSeconds;
      public final String armorMaterial;
      public final double speed;
      public final double jumpStrength;
      public final double health;
      public final String customName;

      public MountConfig(String type, int durationSeconds, String armorMaterial, double speed, double jumpStrength, double health, String customName) {
         this.type = type;
         this.durationSeconds = durationSeconds;
         this.armorMaterial = armorMaterial;
         this.speed = speed;
         this.jumpStrength = jumpStrength;
         this.health = health;
         this.customName = customName;
      }
   }

   public static class SummonConfig {
      public final String type;
      public final int count;
      public final int durationSeconds;
      public final double health;
      public final String customName;
      public final int speedAmplifier;
      public final int strengthAmplifier;
      public final boolean baby;

      public SummonConfig(String type, int count, int durationSeconds, double health, String customName, int speedAmplifier, int strengthAmplifier, boolean baby) {
         this.type = type;
         this.count = count;
         this.durationSeconds = durationSeconds;
         this.health = health;
         this.customName = customName;
         this.speedAmplifier = speedAmplifier;
         this.strengthAmplifier = strengthAmplifier;
         this.baby = baby;
      }
   }
}
