package com.planetgallium.kitpvp.util;

import java.util.HashMap;
import java.util.Map;

public class PlayerData {
   private final Map<String, Integer> data = new HashMap<>();
   private final Map<String, Long> kitCooldowns = new HashMap<>();

   public PlayerData(int kills, int deaths, int experience, int level) {
      this.data.put("kills", kills);
      this.data.put("deaths", deaths);
      this.data.put("experience", experience);
      this.data.put("level", level);
   }

   public void setData(String identifier, int value) {
      this.data.put(identifier, value);
   }

   public void addKitCooldown(String kitName, long timeKitLastUsed) {
      this.kitCooldowns.put(kitName, timeKitLastUsed);
   }

   public int getData(String identifier) {
      return this.data.get(identifier);
   }

   public long getTimeKitLastUsed(String kitName) {
      return this.kitCooldowns.get(kitName);
   }

   public Map<String, Long> getKitCooldowns() {
      return this.kitCooldowns;
   }

   public Map<String, Integer> getData() {
      return this.data;
   }
}
