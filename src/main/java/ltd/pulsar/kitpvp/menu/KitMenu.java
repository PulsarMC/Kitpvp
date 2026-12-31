package ltd.pulsar.kitpvp.menu;

import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.economy.Credits;
import ltd.pulsar.kitpvp.economy.KitUnlocks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ltd.pulsar.kitpvp.util.Menu;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class KitMenu {
   public static final int PREV_PAGE_SLOT = 48;
   public static final int CLOSE_SLOT = 49;
   public static final int NEXT_PAGE_SLOT = 50;

   private final Resources resources;
   private final Map<UUID, Integer> lastPage = new HashMap<>();

   public KitMenu(Resources resources) {
      this.resources = resources;
   }

   public int getTotalPages() {
      Resource cfg = this.resources.getMenu();
      ConfigurationSection pages = cfg.getConfigurationSection("Menu.Pages");
      if (pages != null && !pages.getKeys(false).isEmpty()) {
         int max = 1;
         for (String key : pages.getKeys(false)) {
            try {
               max = Math.max(max, Integer.parseInt(key));
            } catch (NumberFormatException ignored) {
            }
         }
         return max;
      }
      return 1;
   }

   public String getItemsPathForPage(int page) {
      Resource cfg = this.resources.getMenu();
      String pagedPath = "Menu.Pages." + page + ".Items";
      if (cfg.contains(pagedPath)) {
         return pagedPath;
      }
      return page == 1 ? "Menu.Items" : pagedPath;
   }

   public int getLastPage(Player p) {
      return this.lastPage.getOrDefault(p.getUniqueId(), 1);
   }

   /** Shows on a kit's menu item whether the player owns it, or what it costs. */
   private List<String> addUnlockInfo(Player p, String kitName, List<String> lore) {
      KitUnlocks unlocks = Game.getInstance().getKitUnlocks();
      List<String> result = new ArrayList<>(lore);
      if (unlocks.canUse(p, kitName)) {
         result.add(" ");
         result.add(unlocks.hasBypass(p) ? "&a&lUNLOCKED &7(Bypass)" : "&a&lUNLOCKED");
         return result;
      }

      result.removeIf(line -> line.contains("Left-click") || line.contains("Right-click"));
      result.add("&c&lLOCKED");
      result.add("&7Price: &6" + Credits.format(unlocks.getPrice(kitName)) + " credits");
      result.add("&7Your balance: &e" + Credits.format(Math.floor(Credits.getBalance(p))) + " credits");
      result.add(" ");
      result.add("&eLeft-click to unlock.");
      result.add("&eRight-click to preview.");
      return result;
   }

   private Menu create(Player p, int requestedPage) {
      Resource cfg = this.resources.getMenu();
      int totalPages = this.getTotalPages();
      int page = Math.max(1, Math.min(requestedPage, totalPages));
      int size = cfg.getInt("Menu.General.Size");
      if (size <= 0) {
         size = 54;
      }

      String baseTitle = cfg.fetchString("Menu.General.Title");
      String pageTitle = cfg.contains("Menu.Pages." + page + ".Title")
         ? cfg.fetchString("Menu.Pages." + page + ".Title")
         : (totalPages > 1 ? baseTitle + " §8(Page " + page + "/" + totalPages + ")" : baseTitle);

      Menu menu = new Menu(pageTitle, new KitHolder(page), size);
      String itemsPath = this.getItemsPathForPage(page);
      ConfigurationSection section = cfg.getConfigurationSection(itemsPath);

      if (section != null) {
         for (String slot : section.getKeys(false)) {
            String itemPath = itemsPath + "." + slot;
            String name = cfg.fetchString(itemPath + ".Name");
            Material material = Toolkit.safeMaterial(cfg.fetchString(itemPath + ".Material"));
            List<String> lore = cfg.getStringList(itemPath + ".Lore");
            String kitName = KitUnlocks.getKitOfMenuItem(cfg, itemPath);
            if (kitName != null && Game.getInstance().getKitUnlocks().requiresUnlock(kitName)) {
               lore = this.addUnlockInfo(p, kitName, lore);
            }

            menu.addItem(name, material, lore, Integer.parseInt(slot));
         }
      }

      if (size >= 54) {
         // Subtle decorative border along top and bottom navigation bar for empty slots
         for (int s : new int[]{45, 46, 47, 51, 52, 53}) {
            if (menu.getSlot(s) == null) {
               Material pane = (s == 45 || s == 46 || s == 47) ? Material.BLUE_STAINED_GLASS_PANE : Material.PURPLE_STAINED_GLASS_PANE;
               menu.addItem(" ", pane, Collections.emptyList(), s);
            }
         }

         if (menu.getSlot(CLOSE_SLOT) == null) {
            menu.addItem("&c&lClose", Material.BARRIER, Arrays.asList("&7Click to close the Kit Menu."), CLOSE_SLOT);
         }

         if (totalPages > 1) {
            if (page > 1) {
               menu.addItem(
                  "&b&l« Previous Page",
                  Material.ARROW,
                  Arrays.asList("&7Go to Page &f" + (page - 1) + "&7/" + totalPages),
                  PREV_PAGE_SLOT
               );
            } else if (menu.getSlot(PREV_PAGE_SLOT) == null) {
               menu.addItem(" ", Material.GRAY_STAINED_GLASS_PANE, Collections.emptyList(), PREV_PAGE_SLOT);
            }

            if (page < totalPages) {
               menu.addItem(
                  "&d&lNext Page »",
                  Material.ARROW,
                  Arrays.asList("&7Go to Page &f" + (page + 1) + "&7/" + totalPages),
                  NEXT_PAGE_SLOT
               );
            } else if (menu.getSlot(NEXT_PAGE_SLOT) == null) {
               menu.addItem(" ", Material.GRAY_STAINED_GLASS_PANE, Collections.emptyList(), NEXT_PAGE_SLOT);
            }
         }
      }

      return menu;
   }

   public void open(Player p) {
      this.open(p, 1);
   }

   public void open(Player p, int page) {
      int totalPages = this.getTotalPages();
      int clamped = Math.max(1, Math.min(page, totalPages));
      this.lastPage.put(p.getUniqueId(), clamped);
      Menu menu = this.create(p, clamped);
      menu.openMenu(p);
   }
}
