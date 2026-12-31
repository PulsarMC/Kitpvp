package ltd.pulsar.kitpvp.menu;

import java.util.Arrays;
import java.util.Collections;
import ltd.pulsar.kitpvp.economy.Credits;
import ltd.pulsar.kitpvp.util.Menu;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Asks a player to confirm buying a kit. */
public class UnlockMenu {
   public static final int CONFIRM_SLOT = 11;
   public static final int INFO_SLOT = 13;
   public static final int CANCEL_SLOT = 15;

   public void open(Player p, String kitName, int price) {
      Menu menu = new Menu("&6&lUnlock " + kitName + "?", new UnlockHolder(kitName), 27);
      double balance = Credits.getBalance(p);
      boolean affordable = balance >= price;
      menu.addItem(
         "&6&l" + kitName + " Kit",
         Material.GOLD_INGOT,
         Arrays.asList("&7Price: &6" + Credits.format(price) + " credits", "&7Your balance: &e" + Credits.format(Math.floor(balance)) + " credits"),
         INFO_SLOT
      );
      if (affordable) {
         menu.addItem("&a&lUnlock", Material.LIME_CONCRETE, Arrays.asList("&7Unlocks this kit forever for", "&6" + Credits.format(price) + " credits&7."), CONFIRM_SLOT);
      } else {
         menu.addItem(
            "&c&lNot enough credits",
            Material.GRAY_CONCRETE,
            Arrays.asList("&7You need &6" + Credits.format(Math.ceil(price - balance)) + " &7more.", "&7Kill players and claim bounties to earn them."),
            CONFIRM_SLOT
         );
      }

      menu.addItem("&c&lBack", Material.RED_CONCRETE, Collections.singletonList("&7Return to the kits."), CANCEL_SLOT);
      menu.openMenu(p);
   }
}
