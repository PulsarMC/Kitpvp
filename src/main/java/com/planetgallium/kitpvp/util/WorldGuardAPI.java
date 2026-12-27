package com.planetgallium.kitpvp.util;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class WorldGuardAPI {
   private static WorldGuardAPI instance;
   protected byte version;

   public static WorldGuardAPI getInstance() {
      if (instance == null) {
         instance = new WorldGuardAPI();
         Plugin worldGuardPlugin = Bukkit.getPluginManager().getPlugin("WorldGuard");
         String version = worldGuardPlugin != null && worldGuardPlugin.isEnabled() ? worldGuardPlugin.getDescription().getVersion() : null;
         instance.version = (byte)(version != null ? 7 : -1);
      }

      return instance;
   }

   public boolean allows(Player player, StateFlag... flags) {
      if (this.version == -1) {
         return true;
      }
      Location location = player.getLocation();
      return this.allowsWg7(player, location, flags);
   }

   private boolean allowsWg7(Player player, Location location, StateFlag... flags) {
      RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
      RegionQuery query = container.createQuery();
      ApplicableRegionSet regionSet = query.getApplicableRegions(BukkitAdapter.adapt(location));
      return regionSet.testState(WorldGuardPlugin.inst().wrapPlayer(player), flags);
   }
}
