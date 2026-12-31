package ltd.pulsar.kitpvp.game;

import ltd.pulsar.kitpvp.Game;
import com.cryptomorin.xseries.XMaterial;
import com.cryptomorin.xseries.XPotion;
import com.cryptomorin.xseries.XSound;
import ltd.pulsar.kitpvp.api.Ability;
import ltd.pulsar.kitpvp.api.Kit;
import ltd.pulsar.kitpvp.api.PlayerSelectKitEvent;
import ltd.pulsar.kitpvp.item.AttributeParser;
import ltd.pulsar.kitpvp.util.CacheManager;
import ltd.pulsar.kitpvp.util.Cooldown;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class Kits {
   private final Game plugin;
   private final Arena arena;
   private final Resources resources;
   private final Resource messages;
   private final Map<String, String> playerKits;

   public Kits(Game plugin, Arena arena) {
      this.arena = arena;
      this.plugin = plugin;
      this.resources = plugin.getResources();
      this.messages = this.resources.getMessages();
      this.playerKits = new HashMap<>();
   }

   public void createKit(Player fromPlayer, String kitName) {
      Kit kitToCreate = this.createKitFromPlayer(fromPlayer, kitName);
      Resource kitResource = new Resource(this.plugin, "kits/" + kitToCreate.getName() + ".yml");
      kitToCreate.toResource(kitResource);
      this.resources.addResource(kitToCreate.getName() + ".yml", kitResource);
      this.plugin.getDatabase().addKitCooldownTable(kitName);
      this.automaticallyAddKitToMenu(fromPlayer, kitToCreate);
   }

   private void automaticallyAddKitToMenu(Player fromPlayer, Kit kitToCreate) {
      if (this.plugin.getConfig().getBoolean("Other.AutomaticallyAddKitToMenu")) {
         int nextAvailableMenuSlot = Toolkit.getNextAvailable(
            this.resources.getMenu(), "Menu.Items", this.resources.getMenu().getInt("Menu.General.Size") - 1, true, -1
         );
         if (nextAvailableMenuSlot != -1) {
            Resource menuConfig = this.resources.getMenu();
            String pathPrefix = "Menu.Items." + nextAvailableMenuSlot;
            menuConfig.set(pathPrefix + ".Name", "&a&l" + kitToCreate.getName() + " Kit");
            menuConfig.set(pathPrefix + ".Material", "BEDROCK");
            menuConfig.set(
               pathPrefix + ".Lore",
               new String[]{
                  "&7This information can be modified in the",
                  "&7menu.yml file. To disable automatic adding to the",
                  "&7menu, disable AutomaticallyAddKitToMenu in the",
                  "&7config.yml.",
                  " ",
                  "&e&eLeft-click to select.",
                  "&eRight-click to preview."
               }
            );
            menuConfig.set(pathPrefix + ".Commands.Left-Click", new String[]{"player: kp kit " + kitToCreate.getName()});
            menuConfig.set(pathPrefix + ".Commands.Right-Click", new String[]{"player: kp preview " + kitToCreate.getName()});
            menuConfig.save();
            menuConfig.load();
         } else {
            fromPlayer.sendMessage(this.messages.fetchString("Messages.Error.Menu"));
         }
      }
   }

   public Kit createKitFromPlayer(Player player, String name) {
      Player p = player;
      Kit kit = new Kit(name);
      kit.setHelmet(p.getInventory().getHelmet());
      kit.setChestplate(p.getInventory().getChestplate());
      kit.setLeggings(p.getInventory().getLeggings());
      kit.setBoots(p.getInventory().getBoots());
      kit.setMaxHealth(Toolkit.getMaxHealth(p));

      for (PotionEffect effect : p.getActivePotionEffects()) {
         PotionEffectType type = effect.getType();
         int amplifier = effect.getAmplifier();
         int duration = effect.getDuration();
         int amplifierNonZeroBased = amplifier + 1;
         int durationSeconds = duration / 20;
         kit.addEffect(type, amplifierNonZeroBased, durationSeconds);
      }

      for (int i = 0; i < 36; i++) {
         ItemStack item = p.getInventory().getItem(i);
         if (item != null) {
            if (Toolkit.hasMatchingMaterial(item, "MUSHROOM_STEW")) {
               ItemMeta itemMeta = item.getItemMeta();
               itemMeta.setDisplayName(this.resources.getConfig().fetchString("Soups.Name"));
               itemMeta.setLore(Toolkit.colorizeList(this.resources.getConfig().getStringList("Soups.Lore")));
               item.setItemMeta(itemMeta);
            }

            kit.setInventoryItem(i, item);
         }
      }

      if (Toolkit.versionToNumber() >= 19) {
         ItemStack offhandItem = p.getInventory().getItemInOffHand();
         if (offhandItem != null) {
            kit.setOffhand(offhandItem);
         }
      }

      Ability sampleAbility = new Ability(kit.getName() + "-Blank");
      ItemStack activator = XMaterial.EMERALD.parseItem();
      ItemMeta activatorMeta = activator.getItemMeta();
      activatorMeta.setDisplayName(Toolkit.translate("&aBlank Kit Ability &7(Right Click)"));
      activator.setItemMeta(activatorMeta);
      sampleAbility.setActivator(activator);
      sampleAbility.setMessage("%prefix% &7You have used your ability.");
      sampleAbility.setSound(XSound.BLOCK_NOTE_BLOCK_PLING.parseSound(), 1, 1);
      sampleAbility.addEffect(XPotion.SPEED.getPotionEffectType(), 1, 10);
      sampleAbility.addCommand("console: This command is run from the console, you can use %player%");
      sampleAbility.addCommand("player: This command is run from the player, you can use %player%");
      this.resources.addAbilityResource(sampleAbility);
      return kit;
   }

   private Kit createKitFromResource(Resource resource) throws IllegalAccessException, NoSuchMethodException, InvocationTargetException {
      Kit kit = new Kit(this.trimName(resource.getName()));
      kit.setPermission(resource.fetchString("Kit.Permission"));
      kit.setLevel(resource.getInt("Kit.Level"));
      kit.setCooldown(new Cooldown(resource.fetchString("Kit.Cooldown")));
      kit.setMaxHealth(resource.contains("Kit.Health") ? resource.getInt("Kit.Health") : 20);
      kit.setHelmet(AttributeParser.getItemStackFromPath(resource, "Inventory.Armor.Helmet"));
      kit.setChestplate(AttributeParser.getItemStackFromPath(resource, "Inventory.Armor.Chestplate"));
      kit.setLeggings(AttributeParser.getItemStackFromPath(resource, "Inventory.Armor.Leggings"));
      kit.setBoots(AttributeParser.getItemStackFromPath(resource, "Inventory.Armor.Boots"));

      for (PotionEffect effect : AttributeParser.getEffectsFromPath(resource, "Effects")) {
         kit.addEffect(effect.getType(), effect.getAmplifier(), effect.getDuration());
      }

      for (int i = 0; i < 36; i++) {
         if (resource.contains("Inventory.Items." + i)) {
            kit.setInventoryItem(i, AttributeParser.getItemStackFromPath(resource, "Inventory.Items." + i));
         }
      }

      kit.setFill(AttributeParser.getItemStackFromPath(resource, "Inventory.Items.Fill"));
      kit.setOffhand(AttributeParser.getItemStackFromPath(resource, "Inventory.Items.Offhand"));
      kit.setOption("AddOverflowItemsOnKit", this.resources.getConfig().getBoolean("Arena.AddOverflowItemsOnKit"));
      kit.setOption("DropRemainingOverflowItemsOnKit", this.resources.getConfig().getBoolean("Arena.DropRemainingOverflowItemsOnKit"));
      kit.setOption("Message-OverflowItemsLost", this.resources.getMessages().fetchString("Messages.Error.OverflowItemsLost"));
      kit.setOption("Message-OverflowItemsDropped", this.resources.getMessages().fetchString("Messages.Other.OverflowItemsDropped"));
      return kit;
   }

   public void attemptToGiveKitToPlayer(Player player, Kit kit) {
      Player p = player;
      if (kit == null) {
         p.sendMessage(this.messages.fetchString("Messages.Error.Lost"));
      } else if (!this.plugin.getKitUnlocks().canUse(p, kit.getName())) {
         this.arena.getMenus().getUnlockMenu().open(p, kit.getName(), this.plugin.getKitUnlocks().getPrice(kit.getName()));
      } else if (!this.plugin.getKitUnlocks().requiresUnlock(kit.getName()) && !p.hasPermission(kit.getPermission())) {
         p.sendMessage(this.messages.fetchString("Messages.General.Permission").replace("%permission%", kit.getPermission()));
      } else if (Toolkit.getPermissionAmount(p, "kp.levelbypass.", 0) < kit.getLevel() && this.arena.getStats().getStat("level", p.getName()) < kit.getLevel()) {
         p.sendMessage(this.messages.fetchString("Messages.Other.Needed").replace("%level%", String.valueOf(kit.getLevel())));
      } else {
         Cooldown cooldownRemaining = this.arena.getCooldowns().getRemainingCooldown(p, kit);
         if (!p.hasPermission("kp.cooldownbypass") && cooldownRemaining.toSeconds() > 0) {
            p.sendMessage(this.messages.fetchString("Messages.Error.CooldownKit").replace("%cooldown%", cooldownRemaining.formatted(false)));
         } else if (this.playerHasKit(player.getName())) {
            p.sendMessage(this.messages.fetchString("Messages.Error.Selected"));
            Toolkit.playSoundToPlayer(p, "ENTITY_ENDER_DRAGON_HURT", 1);
         } else {
            if (this.resources.getConfig().getBoolean("Arena.ClearInventoryOnKit")) {
               p.getInventory().clear();
               p.getInventory().setArmorContents(new ItemStack[4]);
               p.getInventory().setItemInOffHand(null);
            }

            kit.apply(p);
            p.sendMessage(this.messages.fetchString("Messages.Commands.Kit").replace("%kit%", kit.getName()));
            Toolkit.playSoundToPlayer(p, "ENTITY_HORSE_ARMOR", 1);
            Bukkit.getPluginManager().callEvent(new PlayerSelectKitEvent(player, kit));
            this.setPlayerKit(p.getName(), kit.getName());
            Cooldown kitCooldown = kit.getCooldown();
            if (kitCooldown != null && kitCooldown.toSeconds() > 0 && !p.hasPermission("kp.cooldownbypass")) {
               this.arena.getCooldowns().setKitCooldown(p.getName(), kit.getName());
            }

            Resource kitResource = this.resources.getKit(kit.getName());
            if (kitResource != null && kitResource.contains("Commands")) {
               Toolkit.runCommands(p, kitResource.getStringList("Commands"), "none", "none");
            }
         }
      }
   }

   private Kit loadKitFromCacheOrCreate(String kitName) {
      if (!CacheManager.getKitCache().containsKey(kitName)) {
         if (this.isKit(kitName)) {
            Resource kit = this.resources.getKit(kitName);

            try {
               CacheManager.getKitCache().put(kitName, this.createKitFromResource(kit));
            } catch (IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
               e.printStackTrace();
            }
         } else {
            Toolkit.printToConsole("&7[&b&lKIT-PVP&7] &cNo kit with name " + kitName + " found in the kits folder. Try reloading the server.");
         }
      }

      return CacheManager.getKitCache().get(kitName);
   }

   public Kit getKitByName(String kitName) {
      return this.loadKitFromCacheOrCreate(kitName);
   }

   public Kit getKitOfPlayer(String playerName) {
      String kitName = this.playerKits.get(playerName);
      return kitName == null ? null : this.loadKitFromCacheOrCreate(kitName);
   }

   public boolean isKit(String kitName) {
      return this.resources.getPluginDirectoryFiles("kits", false).contains(kitName);
   }

   public void deleteKit(String kitName) {
      this.resources.removeResource(kitName + ".yml");
      this.plugin.getDatabase().deleteKitCooldownTable(kitName);
      CacheManager.getKitCache().remove(kitName);
   }

   public void setPlayerKit(String playerName, String kitName) {
      this.playerKits.put(playerName, kitName);
   }

   public boolean playerHasKit(String playerName) {
      return this.playerKits.containsKey(playerName);
   }

   public void resetPlayerKit(String playerName) {
      this.playerKits.remove(playerName);
      Player p = Bukkit.getPlayerExact(playerName);
      if (p != null && this.plugin.getTemporaryEntityManager() != null) {
         this.plugin.getTemporaryEntityManager().despawnAll(p.getUniqueId());
      }
   }

   private String trimName(String kitNameWithFileEnding) {
      String[] splitName = kitNameWithFileEnding.split(".yml");
      return splitName[0];
   }
}
