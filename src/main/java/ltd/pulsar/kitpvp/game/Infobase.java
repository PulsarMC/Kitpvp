package ltd.pulsar.kitpvp.game;

import ltd.pulsar.database.DataType;
import ltd.pulsar.database.Database;
import ltd.pulsar.database.Field;
import ltd.pulsar.database.Record;
import ltd.pulsar.database.Table;
import ltd.pulsar.database.TopEntry;
import ltd.pulsar.kitpvp.Game;
import ltd.pulsar.kitpvp.util.CacheManager;
import ltd.pulsar.kitpvp.util.PlayerData;
import ltd.pulsar.kitpvp.util.Resource;
import ltd.pulsar.kitpvp.util.Resources;
import ltd.pulsar.kitpvp.util.Toolkit;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class Infobase {
   private final Game plugin;
   private final Resources resources;
   private final Database database;
   private final Table statsTable;
   private final Table unlocksTable;
   private static final int KIT_NAME_MAX_CHARACTERS = 64;
   private static final int UNLOCK_ID_MAX_CHARACTERS = 101;
   private static final int UUID_MAX_CHARACTERS = 36;
   private static final int USERNAME_MAX_CHARACTERS = 16;

   public Infobase(Game plugin) {
      this.plugin = plugin;
      this.resources = plugin.getResources();
      this.database = this.setupDatabase(this.resources.getConfig());
      this.statsTable = this.database
         .createTable(
            "stats",
            new Record(
               new Field("uuid", DataType.FIXED_STRING, 36),
               new Field("username", DataType.STRING, 16),
               new Field("kills", DataType.INTEGER),
               new Field("deaths", DataType.INTEGER),
               new Field("experience", DataType.INTEGER),
               new Field("level", DataType.INTEGER)
            )
         );

      this.unlocksTable = this.database
         .createTable(
            "kit_unlocks",
            new Record(
               new Field("id", DataType.STRING, UNLOCK_ID_MAX_CHARACTERS),
               new Field("uuid", DataType.FIXED_STRING, 36),
               new Field("kit", DataType.STRING, KIT_NAME_MAX_CHARACTERS)
            )
         );

      for (String kitName : this.resources.getPluginDirectoryFiles("kits", false)) {
         if (!kitName.startsWith(".")) {
            this.addKitCooldownTable(kitName);
         }
      }
   }

   private Database setupDatabase(Resource config) {
      Toolkit.printToConsole("&7[&b&lKIT-PVP&7] Establishing database connection...");
      if (config.fetchString("Storage.Type").equalsIgnoreCase("mysql")) {
         String host = config.fetchString("Storage.MySQL.Host");
         int port = config.getInt("Storage.MySQL.Port");
         String databaseName = config.fetchString("Storage.MySQL.Database");
         String username = config.fetchString("Storage.MySQL.Username");
         String password = config.fetchString("Storage.MySQL.Password");
         return new Database(host, port, databaseName, username, password);
      } else {
         return new Database("plugins/KitPvP/storage.db");
      }
   }

   public boolean isPlayerRegistered(String username) {
      String uuid = this.usernameToUUID(username);
      return uuid != null && this.tableContainsUUID("stats", uuid);
   }

   public void registerPlayerStats(Player p) {
      if (this.verifyTableExists("stats")) {
         Field uuidField = this.uuidField("uuid", p.getUniqueId().toString());
         Record playerRecord = this.statsTable.getRecord(uuidField);
         if (playerRecord == null) {
            Record statsRecord = new Record(
               uuidField,
               new Field("username", DataType.STRING, p.getName(), 16),
               new Field("kills", DataType.INTEGER, 0),
               new Field("deaths", DataType.INTEGER, 0),
               new Field("experience", DataType.INTEGER, 0),
               new Field("level", DataType.INTEGER, this.resources.getLevels().getInt("Levels.Options.Minimum-Level"))
            );
            this.statsTable.insertRecord(statsRecord);
         } else {
            String storedUsername = (String)playerRecord.getFieldValue("username");
            String currentUsername = p.getName();
            if (!storedUsername.equals(currentUsername)) {
               Field updatedUsernameField = new Field("username", DataType.STRING, p.getName(), 16);
               this.statsTable.updateRecord(uuidField, updatedUsernameField);
            }
         }

         playerRecord = this.statsTable.getRecord(this.uuidField("uuid", p.getUniqueId().toString()));
         CacheManager.getStatsCache().put(p.getName(), this.recordToPlayerData(playerRecord));
      }
   }

   public List<String> getUnlockedKits(String uuid) {
      List<String> kits = new ArrayList<>();
      for (Record record : this.unlocksTable.searchRecords(this.uuidField("uuid", uuid))) {
         kits.add((String)record.getFieldValue("kit"));
      }

      return kits;
   }

   /** Saves that a player owns a kit. Returns whether it is really stored, as the table only logs its errors. */
   public boolean addUnlockedKit(String uuid, String kitName) {
      Field idField = new Field("id", DataType.STRING, uuid + ":" + kitName, UNLOCK_ID_MAX_CHARACTERS);
      if (this.unlocksTable.getRecord(idField) == null) {
         this.unlocksTable.insertRecord(new Record(idField, this.uuidField("uuid", uuid), new Field("kit", DataType.STRING, kitName, KIT_NAME_MAX_CHARACTERS)));
      }

      return this.unlocksTable.getRecord(idField) != null;
   }

   public void exportStats() {
      Resource statsResource = new Resource(this.plugin, "stats.yml");
      statsResource.load();
      ConfigurationSection statsSection = statsResource.getConfigurationSection("Stats.Players");

      for (String uuid : statsSection.getKeys(false)) {
         ConfigurationSection playerSection = statsSection.getConfigurationSection(uuid);
         Field uuidField = this.uuidField("uuid", uuid);
         Field usernameField = new Field("username", DataType.STRING, playerSection.getString("Username"), 16);
         Field killsField = new Field("kills", DataType.INTEGER, playerSection.getInt("Kills"));
         Field deathsField = new Field("deaths", DataType.INTEGER, playerSection.getInt("Deaths"));
         Field experienceField = new Field("experience", DataType.INTEGER, playerSection.getInt("Experience"));
         Field levelField = new Field("level", DataType.INTEGER, playerSection.getInt("Level"));
         Record playerStatsRecord = new Record(uuidField, usernameField, killsField, deathsField, experienceField, levelField);
         this.statsTable.updateOrInsertRecord(playerStatsRecord);
      }

      File renamedStatsFile = new File("old_stats.yml");
      if (!statsResource.getFile().renameTo(renamedStatsFile)) {
         Toolkit.printToConsole("&7[&b&lKIT-PVP&7] &cThere was a problem renaming stats.yml to old_stats.yml.");
      }
   }

   public String usernameToUUID(String username) {
      String cachedUUID = CacheManager.getUUIDCache().get(username);
      if (cachedUUID != null) {
         return cachedUUID;
      }

      if (this.verifyTableExists("stats")) {
         Table stats = this.database.getTable("stats");
         List<Record> matchingRecords = stats.searchRecords(this.usernameField(username));
         if (matchingRecords.size() == 1) {
            Record matchingRecord = matchingRecords.get(0);
            String uuid = (String)matchingRecord.getFieldValue("uuid");
            if (uuid != null) {
               CacheManager.getUUIDCache().put(username, uuid);
            }

            return uuid;
         }
      }

      return null;
   }

   private boolean tableContainsUUID(String tableName, String uuid) {
      if (this.verifyTableExists(tableName)) {
         Table table = this.database.getTable(tableName);
         return table.getRecord(this.uuidField("uuid", uuid)) != null;
      } else {
         return false;
      }
   }

   public List<TopEntry> getTopNStats(String identifier, int n) {
      if (this.verifyTableExists("stats")) {
         Table table = this.database.getTable("stats");
         return table.getTopN(new Field(identifier, DataType.INTEGER), new Field("username", DataType.FIXED_STRING, 16), n);
      } else {
         return new ArrayList<>();
      }
   }

   public void addKitCooldownTable(String kitName) {
      this.database.createTable(kitName + "_cooldowns", new Record(new Field("uuid", DataType.FIXED_STRING, 36), new Field("last_used", DataType.INTEGER)));
   }

   public void deleteKitCooldownTable(String kitName) {
      String kitCooldownTableName = kitName + "_cooldowns";
      if (this.verifyTableExists(kitCooldownTableName)) {
         this.database.deleteTable(kitCooldownTableName);
      }

      this.cleanupUnusedKitCooldownTables();
   }

   public void cleanupUnusedKitCooldownTables() {
      for (String tableName : this.database.getTables().keySet()) {
         if (tableName.contains("_cooldowns")) {
            String kitName = tableName.split("_cooldowns")[0];
            if (!this.plugin.getArena().getKits().isKit(kitName)) {
               this.database.deleteTable(tableName);
            }
         }
      }
   }

   public void setData(String tableName, String identifier, Object data, DataType type, String username) {
      if (this.verifyTableExists(tableName)) {
         Table table = this.database.getTable(tableName);
         Field uuidField = this.uuidField("username", username);
         Record record = table.getRecord(uuidField);
         Field fieldToUpdate = new Field(identifier, type, data);
         if (record != null) {
            table.updateRecord(uuidField, fieldToUpdate);
         } else {
            System.out.printf("[Database] Failed to set data; database does not contain player %s\n", username);
         }
      }
   }

   public void setStatsData(String username, PlayerData playerData) {
      if (this.verifyTableExists("stats")) {
         Table statsTable = this.database.getTable("stats");
         Field uuidField = this.uuidField("username", username);
         List<Field> fieldsToUpdate = new ArrayList<>();

         for (String statIdentifier : playerData.getData().keySet()) {
            Field statField = new Field(statIdentifier, DataType.INTEGER, playerData.getData(statIdentifier));
            fieldsToUpdate.add(statField);
         }

         statsTable.updateRecord(uuidField, fieldsToUpdate.toArray(new Field[0]));
      }

      if (playerData.getKitCooldowns().size() > 0) {
         for (Entry<String, Long> entry : playerData.getKitCooldowns().entrySet()) {
            String kitNameWithCooldown = entry.getKey();
            long timeKitLastUsed = entry.getValue();
            String kitCooldownTableName = "{kit_name}_cooldowns".replace("{kit_name}", kitNameWithCooldown);
            if (this.verifyTableExists(kitCooldownTableName)) {
               Table kitCooldownTable = this.database.getTable(kitCooldownTableName);
               Record cooldownRecord = new Record(this.uuidField("username", username), new Field("last_used", DataType.INTEGER, timeKitLastUsed));
               kitCooldownTable.updateOrInsertRecord(cooldownRecord);
            }
         }
      }
   }

   public Object getData(String tableName, String identifier, String username) {
      if (this.verifyTableExists(tableName)) {
         Table table = this.database.getTable(tableName);
         Record record = table.getRecord(this.uuidField("username", username));
         if (record != null) {
            return record.getFieldValue(identifier);
         }
      }

      return null;
   }

   public PlayerData recordToPlayerData(Record playerRecord) {
      PlayerData playerData = new PlayerData(-1, -1, -1, -1);

      for (String statIdentifier : playerData.getData().keySet()) {
         playerData.setData(statIdentifier, (Integer)playerRecord.getFieldValue(statIdentifier));
      }

      return playerData;
   }

   public PlayerData getStatsData(String username) {
      PlayerData playerData = new PlayerData(-1, -1, -1, -1);
      if (this.verifyTableExists("stats")) {
         Table statsTable = this.database.getTable("stats");
         Record playerRecord = statsTable.getRecord(this.uuidField("username", username));
         return this.recordToPlayerData(playerRecord);
      } else {
         return playerData;
      }
   }

   private boolean verifyTableExists(String tableName) {
      if (this.database.getTable(tableName) != null) {
         return true;
      }

      System.out.printf("[Database] Failed to perform action; table %s does not exist\n", tableName);
      return false;
   }

   private Field uuidField(String flag, String value) {
      if (flag.equalsIgnoreCase("username")) {
         return new Field("uuid", DataType.FIXED_STRING, this.usernameToUUID(value), 36);
      } else {
         return flag.equalsIgnoreCase("uuid") ? new Field("uuid", DataType.FIXED_STRING, value, 36) : null;
      }
   }

   private Field usernameField(String value) {
      return new Field("username", DataType.STRING, value, 16);
   }
}
