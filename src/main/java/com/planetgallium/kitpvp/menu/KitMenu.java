package com.planetgallium.kitpvp.menu;

import com.planetgallium.kitpvp.util.Menu;
import com.planetgallium.kitpvp.util.Resources;
import com.planetgallium.kitpvp.util.Toolkit;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class KitMenu {
   private Menu menu;
   private final Resources resources;

   public KitMenu(Resources resources) {
      this.resources = resources;
   }

   private void create() {
      this.menu = new Menu(this.resources.getMenu().fetchString("Menu.General.Title"), new KitHolder(), this.resources.getMenu().getInt("Menu.General.Size"));
      ConfigurationSection section = this.resources.getMenu().getConfigurationSection("Menu.Items");

      for (String slot : section.getKeys(false)) {
         String itemPath = "Menu.Items." + slot;
         String name = this.resources.getMenu().fetchString(itemPath + ".Name");
         Material material = Toolkit.safeMaterial(this.resources.getMenu().fetchString(itemPath + ".Material"));
         List<String> lore = this.resources.getMenu().getStringList(itemPath + ".Lore");
         this.menu.addItem(name, material, lore, Integer.parseInt(slot));
      }
   }

   public void open(Player p) {
      this.create();
      this.menu.openMenu(p);
   }
}
