package com.planetgallium.kitpvp.util;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;

public final class AdvancedEnchantmentsHook {
   private static boolean initialized = false;
   private static boolean available = false;
   private static Method isAnEnchantmentMethod;
   private static Method applyEnchantMethod;
   private static Method getEnchantmentsOnItemMethod;

   private static boolean armorReapplyInit = false;
   private static Method getArmorContentsMethod;
   private static Constructor<?> armorEquipEventCtor;
   private static Object equipMethodCommand;
   private static Method getHoldItemTriggerMethod;
   private static Method holdItemUpdateAllMethod;

   private AdvancedEnchantmentsHook() {
   }

   private static void ensureInit() {
      if (initialized) {
         return;
      }
      if (!Bukkit.getPluginManager().isPluginEnabled("AdvancedEnchantments")) {
         return;
      }
      initialized = true;
      try {
         Class<?> aeApi = Class.forName("net.advancedplugins.ae.api.AEAPI");
         isAnEnchantmentMethod = aeApi.getMethod("isAnEnchantment", String.class);
         applyEnchantMethod = aeApi.getMethod("applyEnchant", String.class, int.class, ItemStack.class);
         getEnchantmentsOnItemMethod = aeApi.getMethod("getEnchantmentsOnItem", ItemStack.class);
         available = true;
         Toolkit.printToConsole("&7[&b&lKIT-PVP&7] &7Hooking into &bAdvancedEnchantments&7...");
      } catch (Throwable t) {
         available = false;
         Toolkit.printToConsole("&7[&b&lKIT-PVP&7] &cFailed to hook into AdvancedEnchantments: " + t.getMessage());
      }
   }

   private static void ensureArmorReapplyInit() {
      if (armorReapplyInit || !isAvailable()) {
         return;
      }
      armorReapplyInit = true;
      try {
         Class<?> armorTypeCls = Class.forName("net.advancedplugins.ae.impl.effects.armorutils.ArmorType");
         Class<?> equipEventCls = Class.forName("net.advancedplugins.ae.impl.effects.armorutils.ArmorEquipEvent");
         Class<?> equipMethodCls = Class.forName("net.advancedplugins.ae.impl.effects.armorutils.ArmorEquipEvent$EquipMethod");
         Class<?> holdTriggerCls = Class.forName("net.advancedplugins.ae.impl.effects.effects.mechanics.triggers.internal.HoldItemTrigger");

         getArmorContentsMethod = armorTypeCls.getMethod("getArmorContents", LivingEntity.class);
         armorEquipEventCtor = equipEventCls.getConstructor(
            Player.class, equipMethodCls, armorTypeCls, ItemStack.class, ItemStack.class, boolean.class
         );
         equipMethodCommand = Enum.valueOf(equipMethodCls.asSubclass(Enum.class), "COMMAND");
         getHoldItemTriggerMethod = holdTriggerCls.getMethod("getHoldItemTrigger");
         holdItemUpdateAllMethod = holdTriggerCls.getMethod("updateAll", LivingEntity.class);
      } catch (Throwable ignored) {
      }
   }

   public static boolean isAvailable() {
      ensureInit();
      return available;
   }

   public static boolean isCustomEnchantment(String name) {
      if (name == null || !isAvailable()) {
         return false;
      }
      try {
         return Boolean.TRUE.equals(isAnEnchantmentMethod.invoke(null, name.toLowerCase()));
      } catch (Throwable t) {
         return false;
      }
   }

   public static ItemStack applyEnchant(ItemStack item, String name, int level) {
      if (item == null || name == null || !isAvailable()) {
         return item;
      }
      String key = name.toLowerCase();
      try {
         if (!Boolean.TRUE.equals(isAnEnchantmentMethod.invoke(null, key))) {
            Toolkit.printToConsole(String.format("&7[&b&lKIT-PVP&7] &cUnknown custom enchantment [%s].", name));
            return item;
         }
         Object result = applyEnchantMethod.invoke(null, key, Math.max(1, level), item);
         return result instanceof ItemStack ? (ItemStack) result : item;
      } catch (Throwable t) {
         Toolkit.printToConsole(String.format("&7[&b&lKIT-PVP&7] &cFailed to apply custom enchantment [%s %d]: %s", name, level, t.getMessage()));
         return item;
      }
   }

   @SuppressWarnings("unchecked")
   public static Map<String, Integer> getEnchantments(ItemStack item) {
      if (item == null || !isAvailable()) {
         return Collections.emptyMap();
      }
      try {
         Object result = getEnchantmentsOnItemMethod.invoke(null, item);
         return result instanceof Map ? (Map<String, Integer>) result : Collections.emptyMap();
      } catch (Throwable t) {
         return Collections.emptyMap();
      }
   }

   @SuppressWarnings("unchecked")
   public static void reapplyArmor(Player player) {
      if (player == null || !isAvailable()) {
         return;
      }
      ensureArmorReapplyInit();
      if (getArmorContentsMethod == null || armorEquipEventCtor == null) {
         return;
      }
      try {
         Map<Object, ItemStack> armorMap = (Map<Object, ItemStack>) getArmorContentsMethod.invoke(null, player);
         if (armorMap != null) {
            for (Map.Entry<Object, ItemStack> entry : armorMap.entrySet()) {
               ItemStack piece = entry.getValue();
               Event event = (Event) armorEquipEventCtor.newInstance(
                  player, equipMethodCommand, entry.getKey(), null, piece, false
               );
               Bukkit.getPluginManager().callEvent(event);
            }
         }
         if (getHoldItemTriggerMethod != null && holdItemUpdateAllMethod != null) {
            Object trigger = getHoldItemTriggerMethod.invoke(null);
            if (trigger != null) {
               holdItemUpdateAllMethod.invoke(trigger, player);
            }
         }
      } catch (Throwable ignored) {
      }
   }
}
