package ltd.pulsar.kitpvp.util;

import ltd.pulsar.kitpvp.Game;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UnsupportedEncodingException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.ChatColor;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

public class Resource extends YamlConfiguration {
   private final String name;
   private final File file;
   private final List<String> copyDefaultExemptions;
   private final Plugin plugin;
   private final String path;

   public Resource(Plugin plugin, String path) {
      this.plugin = plugin;
      this.path = path;
      this.file = new File(plugin.getDataFolder() + "/" + Paths.get(path));
      this.name = Paths.get(path).getFileName().toString();
      this.copyDefaultExemptions = new ArrayList<>();
   }

   public void load() {
      if (!this.file.getParentFile().exists()) {
         this.file.getParentFile().mkdirs();
      }

      if (!this.file.exists()) {
         if (this.plugin.getResource(this.path) == null) {
            try {
               this.file.createNewFile();
            } catch (IOException e) {
               e.printStackTrace();
            }
         } else {
            this.plugin.saveResource(this.path, true);
         }
      }

      try {
         super.load(this.file);
      } catch (IOException | InvalidConfigurationException e) {
         e.printStackTrace();
      }
   }

   public void copyDefaults() {
      Reader defaultConfigSearchResult = null;
      if (this.plugin.getResource(this.path) != null) {
         try {
            defaultConfigSearchResult = new InputStreamReader(this.plugin.getResource(this.path), "UTF8");
         } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
         }
      }

      if (defaultConfigSearchResult != null) {
         YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(defaultConfigSearchResult);

         for (String valuePath : defaultConfig.getValues(true).keySet()) {
            if (!this.contains(valuePath) && !Toolkit.containsAnyThatStartWith(this.copyDefaultExemptions, valuePath)) {
               this.set(valuePath, defaultConfig.get(valuePath));
            }
         }

         this.save();
      }
   }

   public void addCopyDefaultExemption(String path) {
      this.copyDefaultExemptions.add(path);
   }

   public void save() {
      try {
         super.save(this.file);
      } catch (IOException e) {
         e.printStackTrace();
      }
   }

   public String getString(String path) {
      Toolkit.printToConsole("%prefix% &cNote: Do not use legacy resource.getString, use resource.fetchString instead");
      return super.getString(path);
   }

   public String fetchString(String path) {
      String string = super.getString(path);
      if (string != null) {
         string = ChatColor.translateAlternateColorCodes('&', string.replace("%prefix%", Game.getPrefix() == null ? "" : Game.getPrefix()));
      } else {
         string = "String not found";
         Toolkit.printToConsole(String.format("&7[&b&lKIT-PVP&7] &cString with path %s was not found.", path));
      }

      return string;
   }

   /** The string as it is written, without color codes translated: for MiniMessage. */
   public String getRawString(String path) {
      String string = super.getString(path);
      return string != null ? string : "";
   }

   public List<String> getStringList(String path) {
      return Toolkit.colorizeList(super.getStringList(path));
   }

   public String getName() {
      return this.name;
   }

   public File getFile() {
      return this.file;
   }
}
