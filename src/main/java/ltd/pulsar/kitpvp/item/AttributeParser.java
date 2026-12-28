package ltd.pulsar.kitpvp.item;

import ltd.pulsar.kitpvp.Game;
import com.cryptomorin.xseries.XEnchantment;
import com.cryptomorin.xseries.XMaterial;
import com.cryptomorin.xseries.XPotion;
import ltd.pulsar.kitpvp.util.AdvancedEnchantmentsHook;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Toolkit;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

public class AttributeParser {
   private static final PotionEffectType FALLBACK_EFFECT_TYPE = PotionEffectType.NAUSEA;
   private static final int FALLBACK_EFFECT_DURATION_SECONDS = 10;
   private static final int FALLBACK_EFFECT_AMPLIFIER_NON_ZERO_BASED = 1;
   private static final Material FALLBACK_ITEM_MATERIAL = Material.BEDROCK;
   private static final int FALLBACK_ITEM_AMOUNT = 1;
   private static final Enchantment FALLBACK_ITEM_ENCHANTMENT = Enchantment.THORNS;
   private static final int FALLBACK_ITEM_ENCHANTMENT_AMPLIFIER = 1;

   public static List<PotionEffect> getEffectsFromPath(Resource resource, String path) {
      List<PotionEffect> effects = new ArrayList<>();
      ConfigurationSection effectsSection = resource.getConfigurationSection(path);
      if (effectsSection != null) {
         for (String effectName : effectsSection.getKeys(false)) {
            PotionEffectType type = XPotion.matchXPotion(effectName).map(XPotion::getPotionEffectType).orElse(FALLBACK_EFFECT_TYPE);
            int amplifier = resource.getInt(path + "." + effectName + ".Amplifier");
            int duration = resource.getInt(path + "." + effectName + ".Duration");
            effects.add(new PotionEffect(type != null ? type : FALLBACK_EFFECT_TYPE, duration != 0 ? duration : 10, amplifier != 0 ? amplifier : 1));
         }
      }

      return effects;
   }

   public static ItemStack getItemStackFromPath(Resource resource, String path) throws IllegalAccessException, NoSuchMethodException, InvocationTargetException {
      if (!resource.contains(path)) {
         return null;
      }

      Material material = FALLBACK_ITEM_MATERIAL;
      if (resource.contains(path + ".Material")) {
         String materialName = resource.fetchString(path + ".Material");
         material = Toolkit.safeMaterial(materialName);
      }

      int amount = resource.contains(path + ".Amount") ? resource.getInt(path + ".Amount") : 1;
      ItemStack item = new ItemStack(material, Math.max(1, amount));
      ItemMeta meta = item.getItemMeta();
      if (meta != null) {
         if (resource.contains(path + ".Name")) {
            meta.setDisplayName(resource.fetchString(path + ".Name"));
         }

         if (resource.contains(path + ".Lore")) {
            meta.setLore(resource.getStringList(path + ".Lore"));
         }

         item.setItemMeta(meta);
      }
      if (resource.contains(path + ".Effects")) {
         item = setEffectsFromPath(item, resource, path);
      }

      if (Game.getInstance().getResources().getConfig().getBoolean("Arena.PreventItemDurabilityDamage")) {
         setUnbreakable(item);
      }

      if (resource.contains(path + ".Dye")) {
         dyeItem(item, Toolkit.getColorFromConfig(resource, path + ".Dye"));
      }

      if (resource.contains(path + ".Skull")) {
         setSkull(item, resource.fetchString(path + ".Skull"));
      }

      if (resource.contains(path + ".Durability")) {
         setCustomDurability(item, resource.getInt(path + ".Durability"));
      }

      if (resource.contains(path + ".Enchantments")) {
         Map<Enchantment, Integer> enchantments = new HashMap<>();
         Map<String, Integer> customEnchantments = new HashMap<>();
         ConfigurationSection section = resource.getConfigurationSection(path + ".Enchantments");

         for (String enchantmentName : section.getKeys(false)) {
            int amplifier = resource.getInt(path + ".Enchantments." + enchantmentName);
            int level = amplifier != 0 ? amplifier : 1;
            Optional<XEnchantment> enchantmentFromConfig = XEnchantment.matchXEnchantment(enchantmentName.toUpperCase());
            Enchantment resolvedVanilla = enchantmentFromConfig.map(XEnchantment::getEnchant).orElse(null);
            if (resolvedVanilla == null) {
               resolvedVanilla = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(enchantmentName.toLowerCase()));
            }
            if (resolvedVanilla != null) {
               enchantments.put(resolvedVanilla, level);
            } else if (AdvancedEnchantmentsHook.isCustomEnchantment(enchantmentName)) {
               customEnchantments.put(enchantmentName, level);
            } else {
               Toolkit.printToConsole(String.format("&7[&b&lKIT-PVP&7] &cUnknown enchantment [%s], defaulting to [THORNS].", enchantmentName));
               enchantments.put(FALLBACK_ITEM_ENCHANTMENT, level);
            }
         }

         if (!enchantments.isEmpty()) {
            item.addUnsafeEnchantments(enchantments);
         }
         for (Map.Entry<String, Integer> entry : customEnchantments.entrySet()) {
            item = AdvancedEnchantmentsHook.applyEnchant(item, entry.getKey(), entry.getValue());
         }
      }

      if (resource.contains(path + ".CustomEnchantments")) {
         ConfigurationSection customSection = resource.getConfigurationSection(path + ".CustomEnchantments");
         if (customSection != null) {
            for (String customEnchantName : customSection.getKeys(false)) {
               int amplifier = resource.getInt(path + ".CustomEnchantments." + customEnchantName);
               item = AdvancedEnchantmentsHook.applyEnchant(item, customEnchantName, amplifier != 0 ? amplifier : 1);
            }
         }
      }

      return item;
   }

   private static void setCustomDurability(ItemStack item, int damageAmount) {
      if (Toolkit.versionToNumber() < 113) {
         item.setDurability((short)damageAmount);
      } else if (Toolkit.versionToNumber() >= 113) {
         ItemMeta meta = item.getItemMeta();
         if (meta instanceof Damageable) {
            ((Damageable)meta).setDamage(damageAmount);
            item.setItemMeta(meta);
         }
      }
   }

   private static void setSkull(ItemStack item, String skullOwner) {
      item.setType(XMaterial.PLAYER_HEAD.parseMaterial());
      SkullMeta skullMeta = (SkullMeta)item.getItemMeta();
      skullMeta.setOwner(skullOwner);
      item.setItemMeta(skullMeta);
   }

   private static void dyeItem(ItemStack item, Color color) {
      if (Toolkit.hasMatchingMaterial(item, "LEATHER_HELMET")
         || Toolkit.hasMatchingMaterial(item, "LEATHER_CHESTPLATE")
         || Toolkit.hasMatchingMaterial(item, "LEATHER_LEGGINGS")
         || Toolkit.hasMatchingMaterial(item, "LEATHER_BOOTS")) {
         LeatherArmorMeta dyedMeta = (LeatherArmorMeta)item.getItemMeta();
         dyedMeta.setColor(color);
         item.setItemMeta(dyedMeta);
      }
   }

   private static void setUnbreakable(ItemStack item) throws InvocationTargetException, IllegalAccessException, NoSuchMethodException {
      ItemMeta meta = item.getItemMeta();
      if (meta != null) {
         meta.setUnbreakable(true);
         item.setItemMeta(meta);
      }
   }

   private static ItemStack setEffectsFromPath(ItemStack item, Resource resource, String path) {
      String effectsPath = path + ".Effects";
      String firstChildEffectName = resource.getConfigurationSection(effectsPath).getKeys(false).toArray()[0].toString();
      String firstChildPath = path + ".Effects." + firstChildEffectName;
      boolean isCustom = resource.contains(firstChildPath + ".Duration");
      if (Toolkit.versionToNumber() == 18 && !isCustom) {
         return setVanillaEffectsFromPath(item, resource, effectsPath);
      }

      if (isCustom) {
         setCustomEffectsFromPath(item, resource, effectsPath);
      } else {
         setVanillaEffectsFromPath(item, resource, effectsPath);
      }

      return item;
   }

   private static ItemStack setVanillaEffectsFromPath(ItemStack item, Resource resource, String path) {
      PotionMeta potionMeta = (PotionMeta)item.getItemMeta();
      String firstChildEffectName = resource.getConfigurationSection(path).getKeys(false).toArray()[0].toString();
      String firstChildPath = path + "." + firstChildEffectName;
      PotionType potionType = XPotion.matchXPotion(firstChildEffectName).map(XPotion::getPotionType).orElse(null);
      boolean isUpgraded = resource.getBoolean(firstChildPath + ".Upgraded");
      boolean isExtended = resource.getBoolean(firstChildPath + ".Extended");
      if (potionMeta != null && potionType != null) {
         PotionType resolved = potionType;
         if (isUpgraded) {
            try {
               resolved = PotionType.valueOf("STRONG_" + potionType.name());
            } catch (IllegalArgumentException ignored) {
            }
         } else if (isExtended) {
            try {
               resolved = PotionType.valueOf("LONG_" + potionType.name());
            } catch (IllegalArgumentException ignored) {
            }
         }
         potionMeta.setBasePotionType(resolved);
         item.setItemMeta(potionMeta);
      }
      return item;
   }

   private static void setCustomEffectsFromPath(ItemStack item, Resource resource, String path) {
      PotionMeta potionMeta = (PotionMeta)item.getItemMeta();
      if (potionMeta == null) {
         return;
      }

      for (String effectName : resource.getConfigurationSection(path).getKeys(false)) {
         String specificPath = path + "." + effectName;
         PotionEffectType effectType = Toolkit.safePotionEffectType(effectName);
         int duration = Toolkit.parsePotionEffectDuration(resource.getInt(specificPath + ".Duration"));
         int amplifier = Math.max(0, resource.getInt(specificPath + ".Amplifier") - 1);
         potionMeta.addCustomEffect(new PotionEffect(effectType, duration, amplifier), true);
      }

      item.setItemMeta(potionMeta);
   }
}
