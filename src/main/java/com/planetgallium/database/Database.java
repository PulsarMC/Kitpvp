package com.planetgallium.database;

import com.mysql.jdbc.jdbc2.optional.MysqlConnectionPoolDataSource;
import com.mysql.jdbc.jdbc2.optional.MysqlDataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.sqlite.SQLiteDataSource;

public class Database {
   private DataSource dataSource;
   private final Map<String, Table> tables = new HashMap<>();

   public Database(String localDatabaseFileName) {
      this("none", -1, localDatabaseFileName, "none", "none");
   }

   public Database(String host, int port, String database, String username, String password) {
      if (!host.equals("none")) {
         this.setupMySQL(host, port, database, username, password);
      } else {
         this.setupSQLite(database);
      }
   }

   private void setupMySQL(String host, int port, String database, String username, String password) {
      try {
         MysqlDataSource dataSource = new MysqlConnectionPoolDataSource();
         dataSource.setServerName(host);
         dataSource.setPortNumber(port);
         dataSource.setCreateDatabaseIfNotExist(true);
         dataSource.setDatabaseName(database);
         dataSource.setUser(username);
         dataSource.setPassword(password);
         this.dataSource = dataSource;
         this.testDatabaseConnection();
      } catch (SQLException exception) {
         exception.printStackTrace();
         System.out.println("[Database] Connection to MySQL database failed. Using SQLite instead...");
         this.setupSQLite("storage.db");
      }
   }

   private void setupSQLite(String databaseFileName) {
      SQLiteDataSource sqLiteDataSource = new SQLiteDataSource();
      sqLiteDataSource.setUrl("jdbc:sqlite:" + databaseFileName);
      this.dataSource = sqLiteDataSource;
   }

   private void testDatabaseConnection() throws SQLException {
      Connection connection = this.dataSource.getConnection();

      try {
         if (!connection.isValid(1)) {
            throw new SQLException("Could not establish database connection");
         }
      } catch (Throwable var5) {
         if (connection != null) {
            try {
               connection.close();
            } catch (Throwable var4) {
               var5.addSuppressed(var4);
            }
         }

         throw var5;
      }

      if (connection != null) {
         connection.close();
      }
   }

   public Table createTable(String tableName, Record masterRecord) {
      Table table = new Table(this.dataSource, tableName, masterRecord);
      this.tables.put(tableName, table);
      return table;
   }

   public void deleteTable(String tableName) {
      Table table = this.tables.get(tableName);
      if (table == null) {
         System.out.printf("[Database] Failed to delete table %s; table not found\n", tableName);
      } else {
         String deleteTableQuery = "DROP TABLE IF EXISTS {table_name};".replace("{table_name}", tableName);

         try {
            Connection connection = this.dataSource.getConnection();

            try {
               PreparedStatement statement = connection.prepareStatement(deleteTableQuery);

               try {
                  statement.executeUpdate();
               } catch (Throwable var10) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var9) {
                        var10.addSuppressed(var9);
                     }
                  }

                  throw var10;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (Throwable var11) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var8) {
                     var11.addSuppressed(var8);
                  }
               }

               throw var11;
            }

            if (connection != null) {
               connection.close();
            }
         } catch (SQLException exception) {
            exception.printStackTrace();
         }
      }
   }

   public Table getTable(String tableName) {
      return this.tables.get(tableName);
   }

   public Map<String, Table> getTables() {
      return this.tables;
   }
}
